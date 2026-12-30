package fintrack.ui;

import fintrack.exception.*;
import fintrack.model.*;
import fintrack.service.BankService;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

// Swing screens are kept in one small frame to make the lab flow easy to follow.
public class BankingFrame extends JFrame {
    private final BankService service;
    private Account loggedIn;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    public BankingFrame(BankService service) {
        this.service = service;
        setTitle("FinTrack: Modular Banking Operations Simulator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(760, 500);
        setLocationRelativeTo(null);
        root.add(loginPanel(), "login");
        add(root);
    }

    private JPanel loginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        JPanel box = new JPanel(new GridLayout(0, 1, 8, 8));
        box.setBorder(BorderFactory.createTitledBorder("FinTrack Login"));
        JTextField number = new JTextField(18);
        JPasswordField pin = new JPasswordField(18);
        JButton login = new JButton("Login");
        JButton create = new JButton("Create Account");
        JButton admin = new JButton("Admin");
        box.add(new JLabel("Account number:")); box.add(number);
        box.add(new JLabel("4-digit PIN:")); box.add(pin);
        box.add(login); box.add(create); box.add(admin);
        panel.add(box);
        login.addActionListener(e -> run(() -> {
            loggedIn = service.login(number.getText().trim(), new String(pin.getPassword()));
            showHome();
        }));
        create.addActionListener(e -> createAccountDialog());
        admin.addActionListener(e -> adminLogin());
        return panel;
    }

    private void showHome() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JLabel heading = new JLabel("Welcome, " + loggedIn.getCustomer().getName()
                + "  |  " + loggedIn.getAccountType() + "  |  Account " + loggedIn.getAccountNumber());
        heading.setBorder(BorderFactory.createEmptyBorder(15, 15, 5, 5));
        panel.add(heading, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new GridLayout(0, 2, 10, 10));
        buttons.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));
        addButton(buttons, "Check Balance", () -> showMessage("Balance: " + money(service.getBalance(loggedIn.getAccountNumber()))));
        addButton(buttons, "Deposit", () -> amountDialog("Deposit", false));
        addButton(buttons, "Withdraw", () -> amountDialog("Withdraw", false));
        addButton(buttons, "Transfer", () -> amountDialog("Transfer", true));
        addButton(buttons, "Transaction History", this::showHistory);
        addButton(buttons, "Close Account", this::closeAccount);
        addButton(buttons, "Logout", () -> { loggedIn = null; cards.show(root, "login"); });
        if (loggedIn instanceof SavingsAccount) addButton(buttons, "Apply Monthly Interest (Demo)", this::applyInterest);
        panel.add(buttons, BorderLayout.CENTER);
        if (root.getComponentCount() > 1) root.remove(1);
        root.add(panel, "home");
        cards.show(root, "home");
    }

    private void addButton(JPanel panel, String label, CheckedAction action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> run(action));
        panel.add(button);
    }

    private void createAccountDialog() {
        JTextField name = new JTextField();
        JTextField phone = new JTextField();
        JComboBox<String> type = new JComboBox<>(new String[]{"Savings", "Current"});
        JTextField deposit = new JTextField();
        JPasswordField pin = new JPasswordField();
        Object[] fields = {"Name:", name, "Phone:", phone, "Account type:", type,
                "Initial deposit:", deposit, "4-digit PIN:", pin};
        if (JOptionPane.showConfirmDialog(this, fields, "Create Account", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        run(() -> {
            Account account = service.createAccount(name.getText(), phone.getText(), (String) type.getSelectedItem(),
                    deposit.getText(), new String(pin.getPassword()));
            showMessage("Account created. Account number: " + account.getAccountNumber());
        });
    }

    private void amountDialog(String action, boolean transfer) {
        JTextField target = new JTextField();
        JTextField amount = new JTextField();
        Object[] fields = transfer
                ? new Object[]{"Destination account number:", target, "Amount:", amount}
                : new Object[]{"Amount:", amount};
        if (JOptionPane.showConfirmDialog(this, fields, action, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        run(() -> {
            String account = loggedIn.getAccountNumber();
            if (transfer) service.transfer(account, target.getText().trim(), amount.getText());
            else if (action.equals("Deposit")) service.deposit(account, amount.getText());
            else service.withdraw(account, amount.getText());
            showMessage(action + " completed successfully.");
        });
    }

    private void showHistory() throws Exception {
        List<Transaction> rows = service.getHistory(loggedIn.getAccountNumber());
        DefaultTableModel model = new DefaultTableModel(new Object[]{"Date/time", "Type", "Amount", "Details"}, 0);
        for (Transaction transaction : rows) {
            model.addRow(new Object[]{transaction.getDateTime(), transaction.getType(), money(transaction.getAmount()), transaction.getDetails()});
        }
        showTable("Transaction History", model);
    }

    private void applyInterest() throws Exception {
        service.addMonthlyInterest();
        showMessage("Monthly interest applied to all savings accounts.");
    }

    private void closeAccount() throws Exception {
        if (JOptionPane.showConfirmDialog(this, "Close this account? This cannot be undone.",
                "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            service.closeAccount(loggedIn.getAccountNumber());
            loggedIn = null;
            cards.show(root, "login");
            showMessage("Account closed.");
        }
    }

    private void adminLogin() {
        JTextField user = new JTextField();
        JPasswordField password = new JPasswordField();
        Object[] fields = {"Username:", user, "Password:", password};
        if (JOptionPane.showConfirmDialog(this, fields, "Admin Login", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        if ("admin".equals(user.getText()) && "admin123".equals(new String(password.getPassword()))) showAdmin();
        else showMessage("Invalid admin credentials.");
    }

    private void showAdmin() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JTextField search = new JTextField();
        DefaultTableModel model = new DefaultTableModel(new Object[]{"Account", "Name", "Phone", "Type", "Balance"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        Runnable refresh = () -> {
            model.setRowCount(0);
            String query = search.getText().trim().toLowerCase();
            for (Account account : service.getAllAccounts()) {
                String searchable = (account.getAccountNumber() + " " + account.getCustomer().getName() + " "
                        + account.getCustomer().getPhone()).toLowerCase();
                if (searchable.contains(query)) model.addRow(new Object[]{account.getAccountNumber(),
                        account.getCustomer().getName(), account.getCustomer().getPhone(),
                        account.getAccountType(), money(account.getBalance())});
            }
        };
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
        });
        refresh.run();
        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.add(new JLabel("Search account number, customer, or phone:"), BorderLayout.WEST);
        searchRow.add(search, BorderLayout.CENTER);
        panel.add(searchRow, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(700, 400));
        JOptionPane.showMessageDialog(this, panel, "Admin - All Accounts", JOptionPane.PLAIN_MESSAGE);
    }

    private void showTable(String title, DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        JOptionPane.showMessageDialog(this, new JScrollPane(table), title, JOptionPane.INFORMATION_MESSAGE);
    }

    private String money(BigDecimal value) { return value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(); }
    private void showMessage(String message) { JOptionPane.showMessageDialog(this, message); }

    private void run(CheckedAction action) {
        try { action.run(); }
        catch (Exception ex) { showMessage(ex.getMessage() == null ? "Operation failed." : ex.getMessage()); }
    }

    @FunctionalInterface private interface CheckedAction { void run() throws Exception; }
}
