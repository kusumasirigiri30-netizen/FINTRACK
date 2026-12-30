package fintrack.storage;

import fintrack.model.Account;
import java.io.*;
import java.nio.file.*;
import java.util.HashMap;

// File handling: the account collection is saved to a local serialized file.
public class BankStorage {
    private final Path file = Paths.get("fintrack-data.ser");

    @SuppressWarnings("unchecked")
    public HashMap<String, Account> load() throws IOException {
        if (!Files.exists(file)) return new HashMap<>();
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(file))) {
            Object data = input.readObject();
            if (!(data instanceof HashMap<?, ?>)) {
                throw new IOException("The saved data file has an invalid format.");
            }
            return (HashMap<String, Account>) data;
        } catch (ClassNotFoundException | ClassCastException ex) {
            throw new IOException("Could not read the saved bank data.", ex);
        }
    }

    public void save(HashMap<String, Account> accounts) throws IOException {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(temporary))) {
            output.writeObject(accounts);
        }
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
