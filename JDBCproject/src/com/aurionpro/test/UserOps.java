package com.aurionpro.test;

import java.sql.*;
import java.util.Scanner;

public class UserOps {

    public static void checkBalance(Connection conn, int id) {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT balance FROM accounts WHERE account_id = ?");
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                System.out.printf("Balance: ₹%.0f\n", rs.getDouble("balance"));
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    public static void deposit(Connection conn, Scanner sc, int id) {
        try {
            double amt = -1;
            while (amt <= 0 || amt != Math.floor(amt)) {
                System.out.print("Amount to deposit (₹): ");
                try {
                    amt = Double.parseDouble(sc.nextLine());
                    if (amt <= 0 || amt != Math.floor(amt)) {
                        System.out.println("❌ Invalid amount. Must be a positive whole number.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("❌ Enter a valid numeric amount.");
                }
            }

            PreparedStatement ps = conn.prepareStatement("UPDATE accounts SET balance = balance + ? WHERE account_id = ?");
            ps.setDouble(1, amt);
            ps.setInt(2, id);
            int updated = ps.executeUpdate();

            if (updated > 0) {
                recordTransaction(conn, id, "Deposit", amt, "Success", "Amount deposited");
                System.out.println("✅ Deposited successfully.");
            } else {
                recordTransaction(conn, id, "Deposit", amt, "Failed", "Account not found");
                System.out.println("❌ Account not found.");
            }

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage());
            recordTransaction(conn, id, "Deposit", 0, "Failed", e.getMessage());
        }
    }

    public static void withdraw(Connection conn, Scanner sc, int id) {
        while (true) {
            try {
                System.out.print("Enter amount to withdraw (₹): ");
                double amt = Double.parseDouble(sc.nextLine());

                if (amt <= 0 || amt != Math.floor(amt)) {
                    System.out.println("❌ Invalid amount. Use a positive whole number.");
                    continue;
                }

                double currentBalance = getBalance(conn, id);
                if (currentBalance - amt < 1000) {
                    System.out.println("❌ Insufficient balance. Maintain minimum ₹1000.");
                    recordTransaction(conn, id, "Withdraw", amt, "Failed", "Insufficient balance");
                } else {
                    PreparedStatement ps = conn.prepareStatement("UPDATE accounts SET balance = balance - ? WHERE account_id = ?");
                    ps.setDouble(1, amt);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                    recordTransaction(conn, id, "Withdraw", amt, "Success", "Amount withdrawn");
                    System.out.println("✅ Withdrawal successful.");
                }
                break;

            } catch (NumberFormatException e) {
                System.out.println("❌ Enter a valid number.");
            } catch (Exception e) {
                System.out.println("❌ Error: " + e.getMessage());
                break;
            }
        }
    }

    public static void transfer(Connection conn, Scanner sc, int senderId) {
        int receiverId = -1;
        double amt = 0.0;

        while (true) {
            try {
                System.out.print("Enter Receiver ID: ");
                receiverId = Integer.parseInt(sc.nextLine());

                if (senderId == receiverId) {
                    System.out.println("Cannot transfer to the same account.");
                    continue;
                }

                PreparedStatement checkReceiver = conn.prepareStatement("SELECT * FROM accounts WHERE account_id = ?");
                checkReceiver.setInt(1, receiverId);
                ResultSet rs = checkReceiver.executeQuery();
                if (!rs.next()) {
                    System.out.println("Receiver not found. Try again.");
                    continue;
                }

                break;

            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Try again.");
            } catch (SQLException e) {
                System.out.println("Error: " + e.getMessage());
                return;
            }
        }

        while (true) {
            try {
                System.out.print("Enter amount to transfer (₹): ");
                amt = Double.parseDouble(sc.nextLine());
                if (amt <= 0 || amt != Math.floor(amt)) {
                    System.out.println("Amount must be a positive whole number.");
                    continue;
                }
                break;
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount. Try again.");
            }
        }

        try {
            double senderBal = getBalance(conn, senderId);
            if (senderBal - amt < 1000) {
                System.out.println("Maintain minimum ₹1000. Transfer cancelled.");
                logTransaction(conn, senderId, receiverId, amt, "Transfer", "Failed", "Minimum balance required");
                return;
            }

            conn.setAutoCommit(false);

            PreparedStatement ps1 = conn.prepareStatement("UPDATE accounts SET balance = balance - ? WHERE account_id = ?");
            ps1.setDouble(1, amt);
            ps1.setInt(2, senderId);
            ps1.executeUpdate();

            PreparedStatement ps2 = conn.prepareStatement("UPDATE accounts SET balance = balance + ? WHERE account_id = ?");
            ps2.setDouble(1, amt);
            ps2.setInt(2, receiverId);
            ps2.executeUpdate();

            logTransaction(conn, senderId, receiverId, amt, "Transfer", "Success", "Amount transferred");
            logTransaction(conn, receiverId, senderId, amt, "Receive", "Success", "Amount received");

            conn.commit();
            System.out.println("✅ Transfer successful.");

        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                System.out.println("Rollback failed.");
            }
            logTransaction(conn, senderId, receiverId, amt, "Transfer", "Failed", e.getMessage());
            System.out.println("❌ Transfer failed: " + e.getMessage());
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException e) {
                System.out.println("AutoCommit reset failed.");
            }
        }
    }

    public static void showTransaction(Connection conn, Scanner sc, int accountId) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM transaction_history WHERE sender_id = ? OR receiver_id = ? ORDER BY timestamp DESC");
            ps.setInt(1, accountId);
            ps.setInt(2, accountId);

            ResultSet rs = ps.executeQuery();
            boolean found = false;
            System.out.println("\n--- Transaction History ---");
            while (rs.next()) {
                found = true;
                System.out.println("Type     : " + rs.getString("transaction_type"));
                System.out.println("Amount   : ₹" + rs.getDouble("amount"));
                System.out.println("Status   : " + rs.getString("status"));
                System.out.println("Reason   : " + rs.getString("reason"));
                System.out.println("Time     : " + rs.getTimestamp("timestamp"));
                System.out.println("-----------------------------");
            }

            if (!found) {
                System.out.println("No transactions found.");
            }

        } catch (SQLException e) {
            System.out.println("❌ Error fetching transaction history: " + e.getMessage());
        }
    }

    public static double getBalance(Connection conn, int accountId) {
        double balance = -1;
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT balance FROM accounts WHERE account_id = ?");
            ps.setInt(1, accountId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                balance = rs.getDouble("balance");
            } else {
                System.out.println("❌ Account not found.");
            }
        } catch (SQLException e) {
            System.out.println("❌ Error fetching balance: " + e.getMessage());
        }
        return balance;
    }

    // Use for Transfers
    private static void logTransaction(Connection conn, int senderId, int receiverId, double amount, String type, String status, String reason) {
        String sql = "INSERT INTO transaction_history (sender_id, receiver_id, amount, transaction_type, status, reason) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            ps.setDouble(3, amount);
            ps.setString(4, type);
            ps.setString(5, status);
            ps.setString(6, reason);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error logging transaction: " + e.getMessage());
        }
    }

    // Use for Deposits and Withdrawals
    public static void recordTransaction(Connection conn, int accountId, String type, double amount, String status, String remarks) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO transaction_history (account_id, transaction_type, amount, status, reason) VALUES (?, ?, ?, ?, ?)");
            ps.setInt(1, accountId);
            ps.setString(2, type);
            ps.setDouble(3, amount);
            ps.setString(4, status);
            ps.setString(5, remarks);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("❌ Error recording transaction: " + e.getMessage());
        }
    }
}
