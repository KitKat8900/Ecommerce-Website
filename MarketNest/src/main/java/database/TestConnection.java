
package database;

//temporary class to check if the database connection was successful

import java.sql.Connection;

public class TestConnection {

    public static void main(String[] args) {

        Connection connection =
            DatabaseConnection.getConnection();

        if (connection != null) {
            System.out.println("Connection test passed!");

            try {
                connection.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            System.out.println("Connection test failed!");
        }
    }
}
