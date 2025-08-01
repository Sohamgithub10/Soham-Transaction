package com.aurionpro.test;

import java.sql.*;
import java.util.Scanner;

public class BankingSystem {
    private final String URL = "jdbc:mysql://localhost:3306/org";
    private final String USER = "root";
    private final String PASS = "Chavan#3491";

    private Connection connectDB() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    public void start(Scanner sc) {
        try (Connection conn = connectDB()) {
            while (true) {
                System.out.println("\n===== BANK LOGIN =====");
                System.out.println("1. Login");
                System.out.println("2. Forgot PIN");
                System.out.println("3. Exit");
                System.out.print("Choose: ");
                String choice = sc.nextLine();

                switch (choice) {
                    case "1":
                        login(conn, sc);
                        break;
                    case "2":
                        forgotPin(conn, sc);
                        break;
                    case "3":
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void login(Connection conn, Scanner sc) {
        try {
            System.out.print("Enter username: ");
            String username = sc.nextLine();
            System.out.print("Enter PIN: ");
            String pin = sc.nextLine();

            PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE username = ?");
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();

            if (!rs.next()) {
                System.out.println("Username not found.");
                return;
            }

            if (rs.getBoolean("is_locked")) {
                System.out.println("Account is locked due to multiple invalid attempts.");
                return;
            }

            if (!pin.equals(rs.getString("pin"))) {
                int attempts = rs.getInt("attempts") + 1;
                boolean lock = attempts >= 3;
                PreparedStatement update = conn.prepareStatement("UPDATE accounts SET attempts=?, is_locked=? WHERE username=?");
                update.setInt(1, attempts);
                update.setBoolean(2, lock);
                update.setString(3, username);
                update.executeUpdate();
                System.out.println("Invalid PIN. Attempts: " + attempts + (lock ? " (Account Locked)" : ""));
                return;
            }

            // Reset attempts
            PreparedStatement reset = conn.prepareStatement("UPDATE accounts SET attempts=0 WHERE username=?");
            reset.setString(1, username);
            reset.executeUpdate();

            String role = rs.getString("role");
            int accountId = rs.getInt("account_id");

            if (role.equalsIgnoreCase("admin")) adminMenu(conn, sc);
            else userMenu(conn, sc, accountId);

        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
        }
    }

    private void forgotPin(Connection conn, Scanner sc) {
        try {
            System.out.print("Enter registered mobile: ");
            String input = sc.nextLine();

            PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE mobile=? OR email=?");
            ps.setString(1, input);
            ps.setString(2, input);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                System.out.println("Username: " + rs.getString("username"));
                System.out.println("PIN: " + rs.getString("pin"));
            } else {
                System.out.println("No matching account found.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void adminMenu(Connection conn, Scanner sc) {
        while (true) {
            System.out.println("\n--- Admin Panel ---");
            System.out.println("1. View All Accounts");
            System.out.println("2. Delete Account");
            System.out.println("3. Add Account");
            System.out.println("4. Logout");
            System.out.print("Choose: ");
            String ch = sc.nextLine();

            switch (ch) {
                case "1": AdminOps.displayAllAccounts(conn); break;
                case "2": AdminOps.deleteAccount(conn, sc); break;
                case "3": AdminOps.addAccount(conn, sc); break;
                case "4": return;
                default: System.out.println("Invalid.");
            }
        }
    }

    private void userMenu(Connection conn, Scanner sc, int accId) {
        while (true) {
            System.out.println("\n--- User Panel ---");
            System.out.println("1. Check Balance");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Transfer");
            System.out.println("5. View Transaction History");
            System.out.println("6. Logout");
            System.out.print("Choose: ");
            String ch = sc.nextLine();

            switch (ch) {
                case "1": UserOps.checkBalance(conn, accId); break;
                case "2": UserOps.deposit(conn, sc, accId); break;
                case "3": UserOps.withdraw(conn, sc, accId); break;
                case "4": UserOps.transfer(conn, sc, accId); break;
                case "5":UserOps.showTransaction(conn, sc, accId);break;

                case "6": return;
                default: System.out.println("Invalid.");
            }
        }
    }
}

