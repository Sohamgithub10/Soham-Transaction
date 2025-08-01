import java.sql.*;
import java.util.Scanner;

public class BankingApp {
    static Scanner sc = new Scanner(System.in);
    static int loggedInAccountId = -1;
    static String role = null;
    static Connection conn;

    public static void main(String[] args) {
        try {
            conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/your_db", "your_user", "your_pass");
            while (true) {
                if (loggedInAccountId == -1) {
                    loginMenu();
                } else {
                    mainMenu();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void loginMenu() {
        System.out.println("\n1. Login\n2. Create Account\n3. Exit");
        System.out.print("Enter choice: ");
        switch (sc.nextLine()) {
            case "1" -> login();
            case "2" -> createAccount();
            case "3" -> System.exit(0);
            default -> System.out.println("Invalid choice");
        }
    }

    static void createAccount() {
        try {
            System.out.print("Enter username: ");
            String user = sc.nextLine();
            System.out.print("Enter password: ");
            String pass = sc.nextLine();
            System.out.print("Enter role (admin/user): ");
            String role = sc.nextLine().toLowerCase();
            System.out.print("Enter opening balance (min ₹1000): ");
            double bal = Double.parseDouble(sc.nextLine());
            if (bal < 1000) {
                System.out.println("Opening balance must be ₹1000 or more.");
                return;
            }

            String sql = "INSERT INTO accounts (username, password, role, balance) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user);
                ps.setString(2, pass);
                ps.setString(3, role);
                ps.setDouble(4, bal);
                ps.executeUpdate();
                System.out.println("Account created successfully!");
            }
        } catch (SQLException e) {
            System.out.println("Username already exists.");
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    static void login() {
        try {
            System.out.print("Enter username: ");
            String user = sc.nextLine();
            System.out.print("Enter password: ");
            String pass = sc.nextLine();

            String sql = "SELECT * FROM accounts WHERE username=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, user);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                if (rs.getBoolean("is_locked")) {
                    System.out.println("Account is locked due to multiple failed attempts.");
                    return;
                }
                if (rs.getString("password").equals(pass)) {
                    loggedInAccountId = rs.getInt("id");
                    role = rs.getString("role");
                    resetAttempts(loggedInAccountId);
                    System.out.println("Login successful as " + role);
                } else {
                    incrementAttempts(rs.getInt("id"), rs.getInt("login_attempts"));
                    System.out.println("Incorrect password.");
                }
            } else {
                System.out.println("Username not found.");
            }
        } catch (Exception e) {
            System.out.println("Login failed.");
        }
    }

    static void incrementAttempts(int id, int attempts) throws SQLException {
        if (++attempts >= 3) {
            conn.prepareStatement("UPDATE accounts SET is_locked=true WHERE id=" + id).executeUpdate();
            System.out.println("Account locked after 3 failed attempts.");
        } else {
            conn.prepareStatement("UPDATE accounts SET login_attempts=" + attempts + " WHERE id=" + id).executeUpdate();
        }
    }

    static void resetAttempts(int id) throws SQLException {
        conn.prepareStatement("UPDATE accounts SET login_attempts=0 WHERE id=" + id).executeUpdate();
    }

    static void mainMenu() {
        System.out.println("\n1. Deposit\n2. Withdraw\n3. Transfer\n4. Show Transaction History");
        System.out.println("5. Check Balance\n6. Logout");
        if (role.equals("admin")) {
            System.out.println("7. Display All Accounts\n8. Add New Account\n9. Delete Account");
        }
        System.out.print("Enter choice: ");
        String choice = sc.nextLine();
        switch (choice) {
            case "1" -> deposit();
            case "2" -> withdraw();
            case "3" -> transfer();
            case "4" -> showTransactionHistory();
            case "5" -> checkBalance();
            case "6" -> logout();
            case "7" -> {
                if (role.equals("admin")) displayAllAccounts();
            }
            case "8" -> {
                if (role.equals("admin")) createAccount();
            }
            case "9" -> {
                if (role.equals("admin")) deleteAccount();
            }
            default -> System.out.println("Invalid choice");
        }
    }

    static void deposit() {
        try {
            System.out.print("Enter amount: ");
            double amt = Double.parseDouble(sc.nextLine());
            if (amt <= 0) return;
            updateBalance(loggedInAccountId, amt, true);
            addTransaction(loggedInAccountId, "DEPOSIT", amt, "Success", null);
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    static void withdraw() {
        try {
            System.out.print("Enter amount: ");
            double amt = Double.parseDouble(sc.nextLine());
            double bal = getBalance(loggedInAccountId);
            if (amt > bal) {
                System.out.println("Insufficient funds.");
                addTransaction(loggedInAccountId, "WITHDRAW", amt, "Failed", null);
            } else {
                updateBalance(loggedInAccountId, amt, false);
                addTransaction(loggedInAccountId, "WITHDRAW", amt, "Success", null);
            }
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    static void transfer() {
        try {
            System.out.print("Enter receiver ID: ");
            int toId = Integer.parseInt(sc.nextLine());
            if (!accountExists(toId)) {
                System.out.println("Receiver not found.");
                return;
            }
            System.out.print("Enter amount: ");
            double amt = Double.parseDouble(sc.nextLine());
            double bal = getBalance(loggedInAccountId);
            if (amt > bal) {
                System.out.println("Insufficient funds.");
                addTransaction(loggedInAccountId, "TRANSFER", amt, "Failed", toId);
            } else {
                updateBalance(loggedInAccountId, amt, false);
                updateBalance(toId, amt, true);
                addTransaction(loggedInAccountId, "TRANSFER", amt, "Success", toId);
            }
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    static void addTransaction(int accId, String type, double amt, String status, Integer target) throws SQLException {
        String sql = "INSERT INTO transaction_history (account_id, type, amount, status, target_account_id) VALUES (?, ?, ?, ?, ?)";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, accId);
        ps.setString(2, type);
        ps.setDouble(3, amt);
        ps.setString(4, status);
        if (target == null) ps.setNull(5, Types.INTEGER);
        else ps.setInt(5, target);
        ps.executeUpdate();
    }

    static void showTransactionHistory() {
        try {
            System.out.print("Enter Account ID to view history: ");
            int id = Integer.parseInt(sc.nextLine());
            if (!accountExists(id)) {
                System.out.println("Account not found.");
                return;
            }
            ResultSet rs = conn.prepareStatement("SELECT * FROM transaction_history WHERE account_id=" + id).executeQuery();
            while (rs.next()) {
                System.out.printf("ID: %d | Type: %s | ₹%.2f | Status: %s | To: %s | Time: %s%n",
                        rs.getInt("id"),
                        rs.getString("type"),
                        rs.getDouble("amount"),
                        rs.getString("status"),
                        rs.getObject("target_account_id"),
                        rs.getTimestamp("timestamp"));
            }
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    static void checkBalance() {
        try {
            double bal = getBalance(loggedInAccountId);
            System.out.println("Your current balance: ₹" + bal);
        } catch (Exception e) {
            System.out.println("Error fetching balance.");
        }
    }

    static void logout() {
        loggedInAccountId = -1;
        role = null;
        System.out.println("Logged out successfully.");
    }

    static void displayAllAccounts() {
        try {
            ResultSet rs = conn.prepareStatement("SELECT id, username, role, balance FROM accounts").executeQuery();
            while (rs.next()) {
                System.out.printf("ID: %d | Username: %s | Role: %s | Balance: ₹%.2f%n",
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("role"),
                        rs.getDouble("balance"));
            }
        } catch (Exception e) {
            System.out.println("Error displaying accounts.");
        }
    }

    static void deleteAccount() {
        try {
            System.out.print("Enter account ID to delete: ");
            int id = Integer.parseInt(sc.nextLine());
            if (!accountExists(id)) {
                System.out.println("Account not found.");
                return;
            }
            conn.prepareStatement("DELETE FROM accounts WHERE id=" + id).executeUpdate();
            System.out.println("Account deleted.");
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    static boolean accountExists(int id) throws SQLException {
        ResultSet rs = conn.prepareStatement("SELECT id FROM accounts WHERE id=" + id).executeQuery();
        return rs.next();
    }

    static void updateBalance(int id, double amt, boolean add) throws SQLException {
        String op = add ? "+" : "-";
        conn.prepareStatement("UPDATE accounts SET balance = balance " + op + " " + amt + " WHERE id=" + id).executeUpdate();
    }

    static double getBalance(int id) throws SQLException {
        ResultSet rs = conn.prepareStatement("SELECT balance FROM accounts WHERE id=" + id).executeQuery();
        if (rs.next()) return rs.getDouble("balance");
        return 0;
    }
}

