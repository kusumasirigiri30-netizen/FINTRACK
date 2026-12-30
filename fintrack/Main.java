package fintrack;

import fintrack.storage.BankStorage;
import fintrack.service.BankService;
import fintrack.service.BankServiceImpl;
import fintrack.ui.BankingFrame;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        BankService service = new BankServiceImpl(new BankStorage());
        SwingUtilities.invokeLater(() -> new BankingFrame(service).setVisible(true));
    }
}
