package config;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.DriverManager;

public class ConnectionFactory {
    private static final String URL         = readEnv("DB_URL", "jdbc:mysql://127.0.0.1:3306/peydey");
    private static final String USER        = readEnv("DB_USER", "root");
    private static final String PASSWORD    = readEnv("DB_PASSWORD", "root");

    private static String readEnv(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public static Connection openConnection() throws SQLException{
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
