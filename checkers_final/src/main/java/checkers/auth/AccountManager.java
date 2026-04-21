package checkers.auth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class AccountManager {
    private static final String DELIMITER = "::";
    private final Path storageFile;

    public AccountManager() {
        this.storageFile = Path.of(System.getProperty("user.home"), ".pixel-checkers", "accounts.txt");
        ensureStorage();
    }

    public synchronized boolean createAccount(String username, String password) {
        validateCredentials(username, password);
        List<AccountRecord> accounts = readAccounts();
        if (findAccount(accounts, username).isPresent()) {
            return false;
        }

        accounts.add(new AccountRecord(username.trim(), hashPassword(password)));
        writeAccounts(accounts);
        return true;
    }

    public synchronized boolean authenticate(String username, String password) {
        validateCredentials(username, password);
        return findAccount(readAccounts(), username)
                .map(record -> record.passwordHash().equals(hashPassword(password)))
                .orElse(false);
    }

    public synchronized boolean renameUser(String currentUsername, String newUsername) {
        validateUsername(newUsername);
        List<AccountRecord> accounts = readAccounts();
        if (findAccount(accounts, newUsername).isPresent()) {
            return false;
        }

        Optional<AccountRecord> target = findAccount(accounts, currentUsername);
        if (target.isEmpty()) {
            return false;
        }

        List<AccountRecord> updated = new ArrayList<>();
        for (AccountRecord record : accounts) {
            if (record.username().equalsIgnoreCase(currentUsername.trim())) {
                updated.add(new AccountRecord(newUsername.trim(), record.passwordHash()));
            } else {
                updated.add(record);
            }
        }
        writeAccounts(updated);
        return true;
    }

    private void validateCredentials(String username, String password) {
        validateUsername(username);
        if (password == null || password.trim().length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters long.");
        }
    }

    private void validateUsername(String username) {
        if (username == null || username.trim().length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters long.");
        }
    }

    private void ensureStorage() {
        try {
            Files.createDirectories(storageFile.getParent());
            if (!Files.exists(storageFile)) {
                Files.writeString(storageFile, "", StandardCharsets.UTF_8);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to initialize account storage.", exception);
        }
    }

    private List<AccountRecord> readAccounts() {
        try {
            if (!Files.exists(storageFile)) {
                return new ArrayList<>();
            }

            List<AccountRecord> accounts = new ArrayList<>();
            for (String line : Files.readAllLines(storageFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split(DELIMITER);
                if (parts.length == 2) {
                    accounts.add(new AccountRecord(parts[0], parts[1]));
                }
            }
            accounts.sort(Comparator.comparing(AccountRecord::username, String.CASE_INSENSITIVE_ORDER));
            return accounts;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read account data.", exception);
        }
    }

    private void writeAccounts(List<AccountRecord> accounts) {
        List<String> lines = accounts.stream()
                .sorted(Comparator.comparing(AccountRecord::username, String.CASE_INSENSITIVE_ORDER))
                .map(record -> record.username() + DELIMITER + record.passwordHash())
                .toList();
        try {
            Files.write(storageFile, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to persist account data.", exception);
        }
    }

    private Optional<AccountRecord> findAccount(List<AccountRecord> accounts, String username) {
        return accounts.stream()
                .filter(record -> record.username().equalsIgnoreCase(username.trim()))
                .findFirst();
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(bytes);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Password hashing is unavailable.", exception);
        }
    }

    private record AccountRecord(String username, String passwordHash) {
    }
}
