package fintrack.model;

import java.math.BigDecimal;

public class CurrentAccount extends Account {
    private static final long serialVersionUID = 1L;
    private static final BigDecimal OVERDRAFT_LIMIT = new BigDecimal("5000.00");

    public CurrentAccount(String number, Customer customer, String pinHash, BigDecimal balance) {
        super(number, customer, pinHash, balance);
    }
    @Override public String getAccountType() { return "Current"; }
    @Override public BigDecimal getMinimumAllowedBalance() { return OVERDRAFT_LIMIT.negate(); }
    @Override public BigDecimal getAnnualInterestRate() { return BigDecimal.ZERO; }
}
