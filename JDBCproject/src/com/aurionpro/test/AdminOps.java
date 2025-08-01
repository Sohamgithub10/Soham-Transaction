package com.aurionpro.test;

import java.sql.*;
import java.util.Scanner;

public class AdminOps {

    public static void displayAllAccounts(Connection conn) {
        try {
            ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM accounts");
            while (rs.next()) {
                System.out.printf("ID: %d | Name: %s | Balance: %.2f | Role: %s | Locked: %b\n",
                        rs.getInt("account_id"), rs.getString("name"),
                        rs.getDouble("balance"), rs.getString("role"), rs.getBoolean("is_locked"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching accounts: " + e.getMessage());
        }
    }

    public static void deleteAccount(Connection conn, Scanner sc) {
        try {
            System.out.print("Enter Account ID to delete: ");
            int id = Integer.parseInt(sc.nextLine());
            PreparedStatement ps = conn.prepareStatement("DELETE FROM accounts WHERE account_id=?");
            ps.setInt(1, id);
            int count = ps.executeUpdate();
            System.out.println(count > 0 ? "Deleted successfully." : "Account not found.");
        } catch (Exception e) {
            System.out.println("Error deleting account: " + e.getMessage());
        }
    }

    public static void addAccount(Connection conn, Scanner sc) {
        try {
            String name = "", username = "", pin = "", mobile = "", email = "", role = "";

            while (true) {
                System.out.print("Name: ");
                name = sc.nextLine().trim();
                if (!name.isEmpty()) break;
                System.out.println("Name cannot be empty.");
            }

            while (true) {
                System.out.print("Username: ");
                username = sc.nextLine().trim();
                if (!username.isEmpty() && !isUsernameExists(conn, username)) break;
                System.out.println("Invalid or already taken username.");
            }

            while (true) {
                System.out.print("PIN (4 digits): ");
                pin = sc.nextLine().trim();
                if (pin.matches("\\d{4}") && !isPinExists(conn, pin)) break;
                System.out.println("Invalid or already taken PIN.");
            }

            while (true) {
                System.out.print("Mobile: ");
                mobile = sc.nextLine().trim();
                if (mobile.matches("[987]\\d{9}") && !isMobileExists(conn, mobile)) break;
                System.out.println("Mobile must start with 9,8,7 and be 10 digits");
            }

            while (true) {
                System.out.print("Email: ");
                email = sc.nextLine().trim();
                if (email.matches("[a-z]+@gmail\\.com") && !isEmailExists(conn, email)) break;
                System.out.println("Email must be in lowercase format: name@gmail.com (no duplicates).");
            }

            while (true) {
                System.out.print("Role (admin/user): ");
                role = sc.nextLine().trim().toLowerCase();
                if (role.equals("admin") || role.equals("user")) break;
                System.out.println("Only 'admin' or 'user' allowed.");
            }

            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO accounts (name, username, pin, mobile, email, role, balance, attempts, locked) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 0, 'no')"
            );
            ps.setString(1, name);
            ps.setString(2, username);
            ps.setString(3, pin);
            ps.setString(4, mobile);
            ps.setString(5, email);
            ps.setString(6, role);
            ps.setDouble(7, 1000.0); 

            ps.executeUpdate();
            System.out.println("Account created successfully!");
        } catch (Exception e) {
            System.out.println("Error during account creation: " + e.getMessage());
        }
    }

public static boolean isUsernameExists(Connection conn, String username) throws SQLException {
    PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE username=?");
    ps.setString(1, username);
    return ps.executeQuery().next();
}

public static boolean isPinExists(Connection conn, String pin) throws SQLException {
    PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE pin=?");
    ps.setString(1, pin);
    return ps.executeQuery().next();
}

public static boolean isMobileExists(Connection conn, String mobile) throws SQLException {
    PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE mobile=?");
    ps.setString(1, mobile);
    return ps.executeQuery().next();
}

public static boolean isEmailExists(Connection conn, String email) throws SQLException {
    PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE email=?");
    ps.setString(1, email);
    return ps.executeQuery().next();
}
}


