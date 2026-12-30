package fintrack.service;

import fintrack.exception.*;
import fintrack.model.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

// Interface: the GUI depends on this contract, not the implementation.
public interface BankService {
    Account createAccount(String name, String phone, String type, String initialDeposit, String pin)
            throws InvalidAmountException, IOException;
    Account login(String accountNumber, String pin) throws AccountNotFoundException, AuthenticationException;
    void deposit(String accountNumber, String amount) throws AccountNotFoundException, InvalidAmountException, IOException;
    void withdraw(String accountNumber, String amount) throws AccountNotFoundException, InvalidAmountException, InsufficientFundsException, IOException;
    void transfer(String from, String to, String amount) throws AccountNotFoundException, InvalidAmountException, InsufficientFundsException, IOException;
    BigDecimal getBalance(String accountNumber) throws AccountNotFoundException;
    List<Transaction> getHistory(String accountNumber) throws AccountNotFoundException;
    void addMonthlyInterest() throws IOException;
    void closeAccount(String accountNumber) throws AccountNotFoundException, InsufficientFundsException, IOException;
    List<Account> getAllAccounts();
}
