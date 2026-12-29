package io.github.krysteq.neobank.fx;

import io.github.krysteq.neobank.accounts.AccountResponse;
import io.github.krysteq.neobank.accounts.AccountService;
import io.github.krysteq.neobank.fx.domain.Exchange;
import io.github.krysteq.neobank.fx.domain.ExchangeRate;
import io.github.krysteq.neobank.fx.domain.ExchangeRateRepository;
import io.github.krysteq.neobank.fx.domain.ExchangeRepository;
import io.github.krysteq.neobank.ledger.EntryRequest;
import io.github.krysteq.neobank.ledger.LedgerService;
import io.github.krysteq.neobank.ledger.TransactionType;
import io.github.krysteq.neobank.transfers.IdempotencyKeyReusedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ExchangeService {

    private final AccountService accountService;

    private final ExchangeRateRepository exchangeRateRepository;

    private final LedgerService ledgerService;

    private final ExchangeRepository exchangeRepository;

    public ExchangeService(
            AccountService accountService,
            ExchangeRateRepository exchangeRateRepository,
            LedgerService ledgerService,
            ExchangeRepository exchangeRepository
    ) {
        this.accountService = accountService;
        this.exchangeRateRepository = exchangeRateRepository;
        this.ledgerService = ledgerService;
        this.exchangeRepository = exchangeRepository;
    }

    @Transactional
    public ExchangeResponse exchange(UUID userId, ExchangeRequest request, String idempotencyKey) {

        Optional<Exchange> existing = exchangeRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            Exchange e = existing.get();
            boolean sameRequest = e.getFromAccountId().equals(request.fromAccountId())
                    && e.getToAccountId().equals(request.toAccountId())
                    && e.getFromAmount().compareTo(request.amount()) == 0;
            if (!sameRequest) throw new IdempotencyKeyReusedException();
            return new ExchangeResponse(e.getFromAmount(), e.getFromCurrency(),
                    e.getToAmount(), e.getToCurrency(), e.getRate());
        }

        AccountResponse sender = accountService.getOwnedAccount(
                userId, request.fromAccountId()
        );

        AccountResponse receiver = accountService.getOwnedAccount(
                userId, request.toAccountId()
        );

        if (sender.currency().equals(receiver.currency())) {
            throw new SameCurrencyExchangeException();
        }

        ExchangeRate foundRate = exchangeRateRepository
                .findByBaseCurrencyAndQuoteCurrency(
                        sender.currency(), receiver.currency()
                ).orElseThrow(() -> new ExchangeRateNotFoundException());

        BigDecimal toAmount = request.amount()
                .multiply(foundRate.getRate())
                .setScale(2, RoundingMode.HALF_UP);

        if (toAmount.signum() == 0) {
            throw new ExchangeAmountTooSmallException();
        }

        UUID systemAccountIdSender = accountService.getSystemAccountId(sender.currency());
        UUID systemAccountIdReceiver = accountService.getSystemAccountId(receiver.currency());

        List<EntryRequest> entries = List.of(
                new EntryRequest (sender.id(), request.amount().negate(), sender.currency()),
                new EntryRequest (systemAccountIdSender, request.amount(), sender.currency()),
                new EntryRequest (systemAccountIdReceiver, toAmount.negate(), receiver.currency()),
                new EntryRequest (receiver.id(), toAmount, receiver.currency())
        );

        UUID transactionId = ledgerService.postTransaction(TransactionType.EXCHANGE, entries);

        exchangeRepository.save(
                new Exchange(
                        userId,
                        sender.id(),
                        receiver.id(),
                        request.amount(),
                        sender.currency(),
                        toAmount,
                        receiver.currency(),
                        foundRate.getRate(),
                        transactionId,
                        idempotencyKey
                )
        );

        return new ExchangeResponse(
                request.amount(),
                sender.currency(),
                toAmount,
                receiver.currency(),
                foundRate.getRate()
        );




    }
}
