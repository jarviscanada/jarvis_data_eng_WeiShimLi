package org.jarvisstockquoteapp;

import java.sql.Connection;
import java.sql.SQLException;
import org.jarvisstockquoteapp.util.DatabaseConnectionManager;

public class Main {

    public static void main(String[] args) {
        DatabaseConnectionManager dcm = new DatabaseConnectionManager(
            "localhost", "5432", "stock_quote",
            "postgres", System.getenv("PGPASSWORD"));

        try (Connection connection = dcm.getConnection()) {
            if (connection != null && connection.isValid(5)) {
                System.out.println("Connected to the database!");
            } else {
                System.out.println("No connection yet. Finish the TODOs.");
            }
        } catch (SQLException e) {
            System.err.println("Connection failed: " + e.getMessage());
        }
    }
}
