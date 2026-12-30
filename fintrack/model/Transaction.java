package fintrack.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;
    private final LocalDateTime dateTime;
    private final TransactionType type;
    private final BigDecimal amount;
    private final String details;

    public Transaction(TransactionType type, BigDecimal amount, String details) {
        this.dateTime = LocalDateTime.now();
        this.type = type;
        this.amount = amount;
        this.details = details;
    }

    public String getDateTime() {
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
    public TransactionType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getDetails() { return details; }
}
