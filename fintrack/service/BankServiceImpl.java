package fintrack.service;

import fintrack.exception.*;
import fintrack.model.*;
import fintrack.storage.BankStorage;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.*;

// Collections: HashMap gives quick account lookup; ArrayList is used for results/history.
// Custom exceptions report invalid amounts, missing accounts, authentication, and funds errors.
public class BankServiceImpl implements BankService {
    private final BankStorage storage;
    private final HashMap<String, Account> accounts;
    private int nextNumber = 10000001;
    private final SecureRandom random = new SecureRandom();

    public BankServiceImpl(BankStorage storage) {
        this.storage = storage;
        try {
            accounts = storage.load();
            for (String number : accounts.keySet()) {
                try { nextNumber = Math.max(nextNumber, Integer.parseInt(number) + 1); }
                catch (NumberFormatException ignored) { }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to load fintrack-data.ser: " + ex.getMessage(), ex);
        }
    }

    private BigDecimal amount(String text) throws InvalidAmountException {
        try {
            BigDecimal value = new BigDecimal(text.trim()).setScale(2, RoundingMode.UNNECESSARY);
            if (value.compareTo(BigDecimal.ZERO) <= 0) throw new InvalidAmountException("Amount must be greater than zero.");
            return value;
        } catch (NumberFormatException | ArithmeticException | NullPointerException ex) {
            throw new InvalidAmountException("Enter a valid amount with no more than two decimal places.");
        }
    }

    private String hashPin(String pin, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest((salt + pin).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(result);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }

    private Account find(String number) throws AccountNotFoundException {
        Account account = accounts.get(number);
        if (account == null) throw new AccountNotFoundException("Account number was not found.");
        return account;
    }

    private void save() throws IOException { storage.save(accounts); }

    @Override public Account createAccount(String name, String phone, String type, String initialDeposit, String pin)
            throws InvalidAmountException, IOException {
        if (name == null || name.trim().isEmpty() || phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Name and phone are required.");
        }
        if (pin == null || !pin.matches("\\d{4}")) throw new IllegalArgumentException("PIN must contain exactly four digits.");
        BigDecimal opening = amount(initialDeposit);
        boolean savings = "Savings".equalsIgnoreCase(type);
        if (!savings && !"Current".equalsIgnoreCase(type)) throw new IllegalArgumentException("Choose Savings or Current.");
        if (savings && opening.compareTo(new BigDecimal("500.00")) < 0) {
            throw new InvalidAmountException("Savings accounts require an opening balance of at least 500.00.");
        }
        String number = String.valueOf(nextNumber++);
        String salt = Long.toHexString(random.nextLong());
        // PIN storage: only a salted one-way hash is kept in the account object.
        String encodedHash = salt + ":" + hashPin(pin, salt);
        Account account = savings
                ? new SavingsAccount(number, new Customer(name.trim(), phone.trim()), encodedHash, opening)
                : new CurrentAccount(number, new Customer(name.trim(), phone.trim()), encodedHash, opening);
        account.addTransaction(new Transaction(TransactionType.DEPOSIT, opening, "Opening deposit"));
        accounts.put(number, account);
        save();
        return account;
    }

    @Override public Account login(String accountNumber, String pin)
            throws AccountNotFoundException, AuthenticationException {
        Account account = find(accountNumber);
        if (!account.matchesPin(pin)) throw new AuthenticationException("Incorrect PIN.");
        return account;
    }

    @Override public void deposit(String number, String text) throws AccountNotFoundException, InvalidAmountException, IOException {
        Account account = find(number);
        BigDecimal value = amount(text);
        account.deposit(value);
        account.addTransaction(new Transaction(TransactionType.DEPOSIT, value, "Cash deposit"));
        save();
    }

    @Override public void withdraw(String number, String text) throws AccountNotFoundException, InvalidAmountException, InsufficientFundsException, IOException {
        Account account = find(number);
        BigDecimal value = amount(text);
        account.withdraw(value);
        account.addTransaction(new Transaction(TransactionType.WITHDRAWAL, value, "Cash withdrawal"));
        save();
    }

    @Override public void transfer(String from, String to, String text)
            throws AccountNotFoundException, InvalidAmountException, InsufficientFundsException, IOException {
        if (from.equals(to)) throw new IllegalArgumentException("Cannot transfer to the same account.");
        Account source = find(from);
        Account destination = find(to);
        BigDecimal value = amount(text);
        if (!source.canWithdraw(value)) throw new InsufficientFundsException("Transfer exceeds the available balance or account limit.");
        // Both account lookups and balance checks happen before either side is changed.
        source.withdraw(value);
        destination.deposit(value);
        source.addTransaction(new Transaction(TransactionType.TRANSFER_OUT, value, "Transfer to " + to));
        destination.addTransaction(new Transaction(TransactionType.TRANSFER_IN, value, "Transfer from " + from));
        save();
    }

    @Override public BigDecimal getBalance(String number) throws AccountNotFoundException { return find(number).getBalance(); }
    @Override public List<Transaction> getHistory(String number) throws AccountNotFoundException {
        return new ArrayList<>(find(number).getTransactions());
    }

    @Override public void addMonthlyInterest() throws IOException {
        for (Account account : accounts.values()) {
            // Polymorphism: each account subtype provides its own annual interest rate.
            BigDecimal rate = account.getAnnualInterestRate();
            if (rate.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal interest = account.getBalance().multiply(rate).divide(new BigDecimal("12"), 2, RoundingMode.HALF_UP);
                if (interest.compareTo(BigDecimal.ZERO) > 0) {
                    account.deposit(interest);
                    account.addTransaction(new Transaction(TransactionType.INTEREST, interest, "Monthly savings interest"));
                }
            }
        }
        save();
    }

    @Override public void closeAccount(String number) throws AccountNotFoundException, InsufficientFundsException, IOException {
        Account account = find(number);
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new InsufficientFundsException("Account can only be closed when its balance is exactly zero.");
        }
        accounts.remove(number);
        save();
    }

    @Override public List<Account> getAllAccounts() { return new ArrayList<>(accounts.values()); }
}
