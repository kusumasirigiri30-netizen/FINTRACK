package fintrack.model;

import java.math.BigDecimal;

// Inheritance: savings accounts specialize the shared Account abstraction.
public class SavingsAccount extends Account {
    private static final long serialVersionUID = 1L;
    private static final BigDecimal MINIMUM_BALANCE = new BigDecimal("500.00");
    private static final BigDecimal ANNUAL_RATE = new BigDecimal("0.04");

    public SavingsAccount(String number, Customer customer, String pinHash, BigDecimal balance) {
        super(number, customer, pinHash, balance);
    }
    @Override public String getAccountType() { return "Savings"; }
    @Override public BigDecimal getMinimumAllowedBalance() { return MINIMUM_BALANCE; }
    @Override public BigDecimal getAnnualInterestRate() { return ANNUAL_RATE; }
}
