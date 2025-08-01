package com.aurionpro.test;
import java.sql.*;
import java.util.InputMismatchException;
import java.util.Scanner;

public class TransactionApp {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/jdbc_demo";
        String user = "root";
        String password = "Chavan#3491";

        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            conn.setAutoCommit(false);
            Scanner sc = new Scanner(System.in);

            while (true) {
                try {
                    System.out.println("\n===== Bank Transaction Menu =====");
                    System.out.println("1. Check Account Balance");
                    System.out.println("2. Transfer Money");
                    System.out.println("3. Deposit Money");
                    System.out.println("4. Withdraw Money");
                    System.out.println("5. Add New Account");
                    System.out.println("6. Delete Account");
                    System.out.println("7. Display All Accounts");
                    System.out.println("8. Show All Transaction History");
                    System.out.println("9. Show Transaction History for Specific Account");
                    System.out.println("10.Exit");

                    System.out.print("Enter your choice: ");
                    int choice = sc.nextInt();
                    sc.nextLine();

                    switch (choice) {
                        case 1 -> checkBalance(conn, sc);
                        case 2 -> transferAmount(conn, sc);
                        case 3 -> depositAmount(conn, sc);
                        case 4 -> withdrawAmount(conn, sc);
                        case 5 -> addAccount(conn, sc);
                        case 6 -> deleteAccount(conn, sc);
                        case 7 -> displayAccounts(conn);
                        case 8 -> showAllTransactionHistory(conn);
                        case 9 -> showAccountTransactionHistory(conn, sc);
                        case 10 -> {
                            System.out.println("Exiting Banking System...GoodBye!!");
                            return;
                        }
                        default -> System.out.println("Invalid choice");
                    }
                } catch (InputMismatchException e) {
                    System.out.println("Please enter a valid numeric option");
                    sc.nextLine();
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    static boolean accountExists(Connection conn, int id) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE id = ?");
        ps.setInt(1, id);
        ResultSet rs = ps.executeQuery();
        return rs.next();
    }

    static double getBalance(Connection conn, int id) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT balance FROM accounts WHERE id = ?");
        ps.setInt(1, id);
        ResultSet rs = ps.executeQuery();
        return rs.next() ? rs.getDouble("balance") : -1;
    }

    static void checkBalance(Connection conn, Scanner sc) {
        try {
        	int id;
        	while (true) {
        	    try {
        	        System.out.print("Enter Account ID: ");
        	        id = Integer.parseInt(sc.nextLine());
        	        if (!accountExists(conn, id)) {
        	            System.out.println("Account not found. Please try again");
        	        } else {
        	            break;
        	        }
        	    } catch (NumberFormatException e) {
        	        System.out.println("Invalid input. Please enter a valid numeric account ID");
        	    }
        	}

            PreparedStatement ps = conn.prepareStatement("SELECT name, balance FROM accounts WHERE id = ?");
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                System.out.println("Name: " + rs.getString("name"));
                System.out.println("Balance: Rs" + String.format("%.2f", rs.getDouble("balance")));

            }
        } catch (Exception e) {
            System.out.println("Error checking balance: " + e.getMessage());
            sc.nextLine();
        }
    }

    static void transferAmount(Connection conn, Scanner sc) {
        int fromId = -1, toId = -1;

        while (true) {
            try {
                System.out.print("Enter Sender ID: ");
                fromId = Integer.parseInt(sc.nextLine());
                if (!accountExists(conn, fromId)) {
                    System.out.println("Sender ID not found. Please enter again");
                } else {
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric sender ID");
            } catch (SQLException e) {
                System.out.println("Error checking sender ID: " + e.getMessage());
                return;
            }
        }

        while (true) {
            try {
                System.out.print("Enter Receiver ID: ");
                toId = Integer.parseInt(sc.nextLine());
                if (!accountExists(conn, toId)) {
                    System.out.println("Receiver ID not found. Please enter again");
                } else {
                    if (fromId == toId) {
                        System.out.println("Sender and Receiver IDs cannot be the same. Please enter both IDs again");
                        return; // Or loop back depending on your design
                    }
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric receiver ID");
            } catch (SQLException e) {
                System.out.println("Error checking receiver ID: " + e.getMessage());
                return;
            }
        }

        double amount;
        while (true) {
            try {
                System.out.print("Enter Amount to Transfer: Rs");
                amount = Double.parseDouble(sc.nextLine());

                if (amount < 1) {
                    System.out.println("Transfer amount must be at least Rs1. Please enter again");
                    logTransaction(conn, "Transfer", fromId, toId, amount, "Failed");
                } else {
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric amount");
                logTransaction(conn, "Transfer", fromId, toId, 0, "Failed");
            }
        }

        try {
            double balance = getBalance(conn, fromId);
            double remainingBalance = balance - amount;
            if (remainingBalance < 1000) {
                System.out.println("Transfer failed: Balance after transfer must be at least Rs1000");
                logTransaction(conn, "Transfer", fromId, toId, amount, "Failed");
                return;
            }

            PreparedStatement debit = conn.prepareStatement("UPDATE accounts SET balance = balance - ? WHERE id = ?");
            debit.setDouble(1, amount);
            debit.setInt(2, fromId);
            debit.executeUpdate();

            PreparedStatement credit = conn.prepareStatement("UPDATE accounts SET balance = balance + ? WHERE id = ?");
            credit.setDouble(1, amount);
            credit.setInt(2, toId);
            credit.executeUpdate();

            logTransaction(conn, "Transfer", fromId, toId, amount, "Success");

            System.out.println("Rs" + amount + " transferred from ID " + fromId + " to ID " + toId);
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                System.out.println("Rollback failed");
            }
            System.out.println("Transfer failed: " + e.getMessage());
            logTransaction(conn, "Transfer", fromId, toId, 0, "Failed");
        }
    }



    static void logTransaction(Connection conn, String type, Integer sender, Integer receiver, double amount, String status) {
        try {
            PreparedStatement log = conn.prepareStatement(
                "INSERT INTO transaction_history(type, sender_id, receiver_id, amount, status) VALUES (?, ?, ?, ?, ?)");
            log.setString(1, type);
            if (sender != null) log.setInt(2, sender); else log.setNull(2, java.sql.Types.INTEGER);
            if (receiver != null) log.setInt(3, receiver); else log.setNull(3, java.sql.Types.INTEGER);
            log.setDouble(4, amount);
            log.setString(5, status);
            log.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            System.out.println("Failed to log transaction: " + e.getMessage());
        }
    }


    static void depositAmount(Connection conn, Scanner sc) {
        int id;
        double amount;
        while (true) {
            try {
                System.out.print("Enter Account ID: ");
                id = Integer.parseInt(sc.nextLine());

                if (!accountExists(conn, id)) {
                    System.out.println("Account not found. Please enter again");
                } else {
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric account ID");
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
                return;
            }
        }

       
        while (true) {
            try {
                System.out.print("Enter Amount to Deposit(whole rupees): Rs");
                amount = Double.parseDouble(sc.nextLine());

                if (amount <= 0) {
                    System.out.println("Deposit amount must be positive. Please enter again");
                    logTransaction(conn, "Deposit", null, id, amount, "Failed");
                } else if (amount % 1 != 0) {
                    System.out.println("Please enter whole rupee amount");
                    logTransaction(conn, "Deposit", null, id, amount, "Failed");
                } else {
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric amount");
                logTransaction(conn, "Deposit", null, id, 0, "Failed");
            }
        }

        try {
            PreparedStatement ps = conn.prepareStatement("UPDATE accounts SET balance = balance + ? WHERE id = ?");
            ps.setDouble(1, amount);
            ps.setInt(2, id);
            ps.executeUpdate();

            logTransaction(conn, "Deposit", null, id, amount, "Success");
            conn.commit();
            System.out.println("Rs" + amount + " deposited to ID " + id);
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                System.out.println("Rollback failed");
            }
            System.out.println("Deposit failed: " + e.getMessage());
            logTransaction(conn, "Deposit", null, id, amount, "Failed");
        }
    }


    static void withdrawAmount(Connection conn, Scanner sc) {
        int id = -1;

        
        while (true) {
            try {
                System.out.print("Enter Account ID: ");
                id = Integer.parseInt(sc.nextLine());
                if (!accountExists(conn, id)) {
                    System.out.println("Account not found. Please enter again");
                } else {
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric Account ID");
            } catch (SQLException e) {
                System.out.println("Error checking account: " + e.getMessage());
                return;
            }
        }

       
        int amount;
        while (true) {
            try {
                System.out.print("Enter Amount to Withdraw(whole rupee amount): Rs");
                double tempAmt = Double.parseDouble(sc.nextLine());
                if (tempAmt % 1 != 0) {
                    System.out.println("Please enter whole rupee amount");
                    logTransaction(conn, "Withdraw", id, null, tempAmt, "Failed");
                    continue;
                }
                amount = (int) tempAmt;
                if (amount < 1) {
                    System.out.println("Withdrawal amount must be at least Rs1. Please enter again");
                    logTransaction(conn, "Withdraw", id, null, amount, "Failed");
                } else {
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric amount");
                logTransaction(conn, "Withdraw", id, null, 0, "Failed");
            }
        }

        
        try {
            double currentBalance = getBalance(conn, id);
            double newBalance = currentBalance - amount;

            if (newBalance < 1000) {
                System.out.println("Insufficient balance. Minimum Rs1000 must be maintained after withdrawal");
                logTransaction(conn, "Withdraw", id, null, amount, "Failed");
                return;
            }

            PreparedStatement ps = conn.prepareStatement("UPDATE accounts SET balance = balance - ? WHERE id = ?");
            ps.setDouble(1, amount);
            ps.setInt(2, id);
            ps.executeUpdate();

            logTransaction(conn, "Withdraw", id, null, amount, "Success");
            conn.commit();

            System.out.println("Rs" + amount + " withdrawn from ID " + id);
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                System.out.println("Rollback failed");
            }
            System.out.println("Withdraw failed: " + e.getMessage());
            logTransaction(conn, "Withdraw", id, null, 0, "Failed");
        }
    }


    static void addAccount(Connection conn, Scanner sc) {
        int id;
        String name;
        double bal;

        while (true) {
            try {
            	System.out.print("Enter New Account ID: ");
            	id = Integer.parseInt(sc.nextLine());
            	if (id <= 0) {
            	    System.out.println("Account ID must be a positive non-zero number");
            	    continue;
            	}


                if (accountExists(conn, id)) {
                    System.out.println("Account already exists. Please enter a different ID");
                    continue;
                }

                System.out.print("Enter Name: ");
                name = sc.nextLine().trim();
                if (name.isEmpty()) {
                    System.out.println("Name cannot be empty or spaces. Please enter a valid name");
                    continue;
                }


                while (true) {
                    try {
                        System.out.print("Enter Opening Balance: Rs");
                        bal = Double.parseDouble(sc.nextLine());

                        if (bal < 1000) {
                            System.out.println("Opening balance must be at least Rs1000. Please enter again");
                            continue;
                        }

                        
                        PreparedStatement ps = conn.prepareStatement("INSERT INTO accounts(id, name, balance) VALUES (?, ?, ?)");
                        ps.setInt(1, id);
                        ps.setString(2, name);
                        ps.setDouble(3, bal);
                        ps.executeUpdate();
                        conn.commit();
                        System.out.println("Account created successfully");
                        return;

                    } catch (NumberFormatException e) {
                        System.out.println("Invalid input. Please enter numeric balance");
                    }
                }

            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter numeric account ID");
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    System.out.println("Rollback failed");
                }
                System.out.println("Account creation failed: " + e.getMessage());
            }
        }
    }
    static void deleteAccount(Connection conn, Scanner sc) {
        try {
            System.out.print("Enter Account ID to delete: ");
            int id = sc.nextInt();
            if (!accountExists(conn, id)) {
                System.out.println("Account not found");
                return;
            }

            PreparedStatement ps = conn.prepareStatement("DELETE FROM accounts WHERE id = ?");
            ps.setInt(1, id);
            ps.executeUpdate();
            conn.commit();
            System.out.println("Account deleted successfully");
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                System.out.println("Rollback failed");
            }
            System.out.println("Delete failed: " + e.getMessage());
            sc.nextLine();
        }
    }


    static void displayAccounts(Connection conn) {
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM accounts WHERE id > 0 ORDER BY id");
            
            System.out.printf("%-5s %-15s %-15s%n", "ID", "Name", "Balance");
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                double balance = rs.getDouble("balance");
                System.out.printf("%-5d %-15s Rs%.2f%n", id, name, balance);
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }


    static void showAllTransactionHistory(Connection conn) {
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM transaction_history ORDER BY timestamp DESC");

            System.out.printf("%-10s | %-20s | %-10s | %-8s | %s%n", "Type", "Account(s)", "Amount", "Status", "Time");
            System.out.println("-----------------------------------------------------------------------------------");

            while (rs.next()) {
                String type = rs.getString("type");
                int sender = rs.getInt("sender_id");
                int receiver = rs.getInt("receiver_id");
                double amt = rs.getDouble("amount");
                String status = rs.getString("status");
                String time = rs.getString("timestamp");

                String accountInfo = switch (type) {
                    case "Transfer" -> "ID " + sender + " → ID " + receiver;
                    case "Withdraw" -> "ID " + sender;
                    case "Deposit" -> "ID " + receiver;
                    default -> "-";
                };

                System.out.printf("%-10s | %-20s | Rs%-8.2f | %-8s | %s%n", type, accountInfo, amt, status, time);
            }
        } catch (Exception e) {
            System.out.println("History fetch error: " + e.getMessage());
        }
    }
    static void showAccountTransactionHistory(Connection conn, Scanner sc) {
        try {
            int id;
            while (true) {
                try {
                    System.out.print("Enter Account ID to view history: ");
                    id = Integer.parseInt(sc.nextLine());
                    if (!accountExists(conn, id)) {
                        System.out.println("Account not found. Please try again");
                    } else {
                        break;
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input. Please enter a valid numeric account ID");
                }
            }

            PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM transaction_history WHERE sender_id = ? OR receiver_id = ? ORDER BY timestamp DESC");
            ps.setInt(1, id);
            ps.setInt(2, id);
            ResultSet rs = ps.executeQuery();

            System.out.printf("%-10s | %-20s | %-10s | %-8s | %s%n", "Type", "Account(s)", "Amount", "Status", "Timestamp");
            System.out.println("-----------------------------------------------------------------------------------");

            while (rs.next()) {
                String type = rs.getString("type");
                int sender = rs.getInt("sender_id");
                int receiver = rs.getInt("receiver_id");
                double amt = rs.getDouble("amount");
                String status = rs.getString("status");
                String time = rs.getString("timestamp");

                String accountInfo = switch (type) {
                    case "Transfer" -> "ID " + sender + " → ID " + receiver;
                    case "Withdraw" -> "ID " + sender;
                    case "Deposit" -> "ID " + receiver;
                    default -> "-";
                };

                System.out.printf("%-10s | %-20s | Rs%-8.2f | %-8s | %s%n", type, accountInfo, amt, status, time);
            }
        } catch (Exception e) {
            System.out.println("Error fetching account history: " + e.getMessage());
        }
    }
}

