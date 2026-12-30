package fintrack.model;

import fintrack.exception.InsufficientFundsException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Abstraction: common account rules are defined here; subclasses supply limits.
public abstract class Account implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String accountNumber;
    private final Customer customer;
    private final String pinHash;
    private BigDecimal balance;
    private final ArrayList<Transaction> transactions = new ArrayList<>();

    protected Account(String accountNumber, Customer customer, String pinHash, BigDecimal balance) {
        this.accountNumber = accountNumber;
        this.customer = customer;
        this.pinHash = pinHash;
        this.balance = balance;
    }

    public abstract String getAccountType();
    public abstract BigDecimal getMinimumAllowedBalance();
    public abstract BigDecimal getAnnualInterestRate();

    public String getAccountNumber() { return accountNumber; }
    public Customer getCustomer() { return customer; }
    public BigDecimal getBalance() { return balance; }
    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }
    public boolean matchesPin(String candidatePin) {
        int separator = pinHash.indexOf(':');
        if (candidatePin == null || separator < 0) return false;
        String salt = pinHash.substring(0, separator);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest((salt + candidatePin).getBytes(StandardCharsets.UTF_8));
            return pinHash.substring(separator + 1).equals(java.util.HexFormat.of().formatHex(result));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }

    public boolean canWithdraw(BigDecimal amount) {
        return balance.subtract(amount).compareTo(getMinimumAllowedBalance()) >= 0;
    }

    public void deposit(BigDecimal amount) {
        balance = balance.add(amount);
    }

    public void withdraw(BigDecimal amount) throws InsufficientFundsException {
        if (!canWithdraw(amount)) {
            throw new InsufficientFundsException("Withdrawal exceeds the available balance or account limit.");
        }
        balance = balance.subtract(amount);
    }

    public void addTransaction(Transaction transaction) { transactions.add(transaction); }
}
