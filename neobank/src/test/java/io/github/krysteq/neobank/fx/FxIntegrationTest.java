package io.github.krysteq.neobank.fx;

import io.github.krysteq.neobank.AbstractIntegrationTest;
import io.github.krysteq.neobank.accounts.AccountResponse;
import io.github.krysteq.neobank.accounts.AccountService;
import io.github.krysteq.neobank.accounts.AddAccountDTO;
import io.github.krysteq.neobank.ledger.LedgerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class FxIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private ExchangeService exchangeService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void checkIfExchangeCurrencyIsCorrect() {

        initializationDTO user = initializeUser();

        AccountResponse accountEUR = accountService.addAccountToLoggedUser(
                user.userId(),
                new AddAccountDTO("EUR")
        );

        ledgerService.deposit(
                user.userId(),
                user.accountId(),
                new BigDecimal("1000")
        );

        exchangeService.exchange(
                user.userId(),
                new ExchangeRequest(
                        user.accountId(),
                        accountEUR.id(),
                        new BigDecimal("100")
                ),
                UUID.randomUUID().toString()
        );

        BigDecimal newBalance = accountService.getOwnedAccount(user.userId(), accountEUR.id()).balance();

        assertEquals(0, new BigDecimal("22").compareTo(newBalance));

        List<BigDecimal> sums = jdbc.queryForList(
                "SELECT SUM(balance) FROM accounts GROUP BY currency", BigDecimal.class);
        for (BigDecimal sum : sums) {
            assertEquals(0, BigDecimal.ZERO.compareTo(sum));
        }
    }

    @Test
    void checkIfSameCurrencyExchangeException() {

        initializationDTO user = initializeUser();

        AccountResponse newAccount = accountService.addAccountToLoggedUser(
                user.userId(),
                new AddAccountDTO("PLN")
        );

        assertThrows(SameCurrencyExchangeException.class, () ->
                exchangeService.exchange(
                        user.userId(),
                        new ExchangeRequest(
                                user.accountId(),
                                newAccount.id(),
                                new BigDecimal("100")
                        ),
                        UUID.randomUUID().toString()
                )
        );

    }

    @Test
    void checkIfExchangeAmountTooSmallException() {

        initializationDTO user = initializeUser();

        AccountResponse newAccount = accountService.addAccountToLoggedUser(
                user.userId(),
                new AddAccountDTO("EUR")
        );

        assertThrows(ExchangeAmountTooSmallException.class, () ->
                exchangeService.exchange(
                        user.userId(),
                        new ExchangeRequest(
                                user.accountId(),
                                newAccount.id(),
                                new BigDecimal("0.01")
                        ),
                        UUID.randomUUID().toString()
                )
        );

    }

    @Test
    void exchangeToUsdWorks() {
        initializationDTO user = initializeUser();
        AccountResponse usd = accountService.addAccountToLoggedUser(user.userId(), new AddAccountDTO("USD"));
        ledgerService.deposit(user.userId(), user.accountId(), new BigDecimal("1000"));

        exchangeService.exchange(user.userId(),
                new ExchangeRequest(user.accountId(), usd.id(), new BigDecimal("100")), UUID.randomUUID().toString());

        BigDecimal balance = accountService.getOwnedAccount(user.userId(), usd.id()).balance();
        assertEquals(0, new BigDecimal("25").compareTo(balance));
    }


}
