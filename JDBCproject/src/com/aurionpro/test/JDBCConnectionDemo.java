package com.aurionpro.test;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class JDBCConnectionDemo {
    public static void main(String[] args) throws Exception {
        
        String url = "jdbc:mysql://localhost:3306/jdbc_demo";
        String user = "root";
        String password = "Chavan#3491";

      try {
        Connection connection = DriverManager.getConnection(url, user, password);
        System.out.println("Connected to DB successfully");

       
        String insertQuery = "INSERT INTO students(roll_no, name) VALUES (?, ?)";
        PreparedStatement ps = connection.prepareStatement(insertQuery);

     
     // First row
//        ps.setString(1, "45");
//        ps.setString(2, "Amit");
//        int rows = ps.executeUpdate();
        
//        ps.setInt(1, 54);
//        ps.setString(2, "Hariom");
//        int rows = ps.executeUpdate();

        String rows = null;
		System.out.println(rows + " Row(s) inserted successfully.");
        
        String updateQuery = "UPDATE students SET name = ? WHERE roll_no = ?";
        PreparedStatement ps2 = connection.prepareStatement(updateQuery);
        ps2.setString(1, "Anshika");
        ps2.setInt(2, 54);
        int updatedRows = ps2.executeUpdate();
        System.out.println(updatedRows + " row(s) updated");
        
        String deleteQuery = "DELETE FROM students WHERE roll_no = ?";
        PreparedStatement psDelete = connection.prepareStatement(deleteQuery);
        psDelete.setInt(1, 45);
        int deletedRows = psDelete.executeUpdate();
        System.out.println(deletedRows + " row(s) deleted");

        
        connection.close();
      } catch (SQLException e) {
    	   e.printStackTrace();
        }
    }
}
