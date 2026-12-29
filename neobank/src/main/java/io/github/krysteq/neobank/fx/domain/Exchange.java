package io.github.krysteq.neobank.fx.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="exchanges")
public class Exchange {

    @Id
    @GeneratedValue
    private UUID id;

    private UUID userId;

    private UUID fromAccountId;

    private UUID toAccountId;

    private BigDecimal fromAmount;

    private String fromCurrency;

    private BigDecimal toAmount;

    private String toCurrency;

    private BigDecimal rate;

    private UUID ledgerTransactionId;

    private Instant createdAt;

    private String idempotencyKey;

    protected Exchange() {}

    public Exchange(
            UUID userId,
            UUID fromAccountId,
            UUID toAccountId,
            BigDecimal fromAmount,
            String fromCurrency,
            BigDecimal toAmount,
            String toCurrency,
            BigDecimal rate,
            UUID ledgerTransactionId,
            String idempotencyKey
    ) {
        this.userId = userId;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.fromAmount = fromAmount;
        this.fromCurrency = fromCurrency;
        this.toAmount = toAmount;
        this.toCurrency = toCurrency;
        this.rate = rate;
        this.ledgerTransactionId = ledgerTransactionId;
        this.createdAt = Instant.now();
        this.idempotencyKey = idempotencyKey;
    }

    public BigDecimal getToAmount() {
        return toAmount;
    }

    public UUID getFromAccountId() {
        return fromAccountId;
    }

    public UUID getToAccountId() {
        return toAccountId;
    }

    public BigDecimal getFromAmount() {
        return fromAmount;
    }

    public String getToCurrency() {
        return toCurrency;
    }

    public String getFromCurrency() {
        return fromCurrency;
    }

    public BigDecimal getRate() {
        return rate;
    }
}
