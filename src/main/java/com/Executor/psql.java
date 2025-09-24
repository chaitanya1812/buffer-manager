package com.Executor;

import java.io.File;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;

public class psql {
        public static class psqlExec {
        public static int psqlExe(String startRange, String endRange) {

        String url = "jdbc:postgresql://localhost:5432/lab3_clean";
        String user = "chaitanya";
        String password = "chaitanya1234";

        String query = "SELECT Movies.title, People.name\n" + //
                        "FROM Movies,WorkedOn,People\n" + //
                        "WHERE title >= ? AND title <= ? AND category = 'director' AND Movies.movieId = WorkedOn.movieId AND WorkedOn.personId = People.personID;";

        String outputFile = "psql_result.csv";
        int rowCount = 0;
        try (Connection conn = DriverManager.getConnection(url, user, password); 
            // System.out.println("Connected to PostgreSQL lab3_large database!");
            PreparedStatement stmt = conn.prepareStatement(query)) {
            
            
            stmt.setString(1, startRange);
            stmt.setString(2, endRange);
            ResultSet rs = stmt.executeQuery();
            PrintWriter writer = new PrintWriter(new File(outputFile));

            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();

            // Write header
            for (int i=1; i<=columnCount; i++) {
                writer.print(meta.getColumnName(i));
                if (i < columnCount) {
                    writer.print(",");
                }
            }
            writer.println();

            // Write rows
            while (rs.next()) {
                for (int i = 1; i <= columnCount; i++) {
                    writer.print(rs.getString(i));
                    if (i < columnCount) writer.print(",");
                }
                writer.println();
                rowCount++;
            }
            System.out.println("Exported query result to CSV successfully.");
            writer.close();
        // }
        // System.out.println("Exported query result to CSV successfully.");
        } catch (Exception e) {
            System.out.println("Connection failed!");
            e.printStackTrace();
        }
        return rowCount;
    }

    public static int  countMoviesInRange(String startRange, String endRange) {

        String url = "jdbc:postgresql://localhost:5432/Lab3_clean_50k";
        String user = "postgres";
        String password = "vijitha1503";

        String query = "SELECT COUNT(*)\n" + //
                        "FROM Movies\n" + //
                        "WHERE title >= ? AND title <= ?;";

        int rowCount = 0;
        try (Connection conn = DriverManager.getConnection(url, user, password); 
            // System.out.println("Connected to PostgreSQL lab3_large database!");
            PreparedStatement stmt = conn.prepareStatement(query)) {
            
            
            stmt.setString(1, startRange);
            stmt.setString(2, endRange);
            ResultSet rs = stmt.executeQuery();
            if(rs.next()) {
                rowCount = rs.getInt(1);
            }
        } catch (Exception e) {
            System.out.println("Connection failed!");
            e.printStackTrace();
        }
        return rowCount;
    }

}
    public static void main(String[] args) {
        String url = "jdbc:postgresql://localhost:5432/lab3_large";
        String user = "postgres";
        String password = "vijitha1503";

        String query = "SELECT Movies.title, People.name\n" + //
                        "FROM Movies,WorkedOn,People\n" + //
                        "WHERE title >= 'A' AND title <= 'B' AND category = 'director' AND Movies.movieId = WorkedOn.movieId AND WorkedOn.personId = People.personID;";
        
        String outputFile = "psql_result.csv";

        try (Connection conn = DriverManager.getConnection(url, user, password); 
            // System.out.println("Connected to PostgreSQL lab3_large database!");
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);
            PrintWriter writer = new PrintWriter(new File(outputFile))) {

            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();

            // Write header
            for (int i=1; i<=columnCount; i++) {
                writer.print(meta.getColumnName(i));
                if (i < columnCount) {
                    writer.print(",");
                }
            }
            writer.println();

            // Write rows
            while (rs.next()) {
                for (int i = 1; i <= columnCount; i++) {
                    writer.print(rs.getString(i));
                    if (i < columnCount) writer.print(",");
                }
                writer.println();
            }
        // }
        // System.out.println("Exported query result to CSV successfully.");
        } catch (Exception e) {
            System.out.println("Connection failed!");
            e.printStackTrace();
        }
    }
}
