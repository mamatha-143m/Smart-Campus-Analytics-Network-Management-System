package com.smartcampus.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * DatabaseConnection - Singleton pattern for managing MySQL JDBC connections.
 * Provides thread-safe connection handling with automatic reconnection.
 *
 * @author Smart Campus Team
 * @version 1.0
 */
public class DatabaseConnection {

    private static final Logger logger = Logger.getLogger(DatabaseConnection.class.getName());

    // Default connection parameters (overridden by db.properties if found)
    private static final String DEFAULT_URL      = "jdbc:mysql://localhost:3306/smart_campus?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER     = "Mamatha";
    private static final String DEFAULT_PASSWORD = "Suize#@mama:";
    private static final String DRIVER_CLASS     = "com.mysql.cj.jdbc.Driver";

    private static DatabaseConnection instance;
    private Connection connection;

    private String dbUrl;
    private String dbUser;
    private String dbPassword;

    /**
     * Private constructor - loads config and establishes initial connection.
     */
    private DatabaseConnection() {
        loadConfig();
        connect();
    }

    /**
     * Thread-safe singleton accessor.
     *
     * @return DatabaseConnection singleton instance
     */
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Loads DB configuration from db.properties resource; falls back to defaults.
     */
    private void loadConfig() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);
                dbUrl      = props.getProperty("db.url",      DEFAULT_URL);
                dbUser     = props.getProperty("db.user",     DEFAULT_USER);
                dbPassword = props.getProperty("db.password", DEFAULT_PASSWORD);
                logger.info("Database config loaded from db.properties");
            } else {
                dbUrl      = DEFAULT_URL;
                dbUser     = DEFAULT_USER;
                dbPassword = DEFAULT_PASSWORD;
                logger.warning("db.properties not found, using default connection parameters");
            }
        } catch (IOException e) {
            dbUrl      = DEFAULT_URL;
            dbUser     = DEFAULT_USER;
            dbPassword = DEFAULT_PASSWORD;
            logger.warning("Error loading db.properties: " + e.getMessage());
        }
    }

    /**
     * Establishes a MySQL JDBC connection.
     */
    private void connect() {
        try {
            Class.forName(DRIVER_CLASS);
            connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
            logger.info("Database connection established successfully.");
        } catch (ClassNotFoundException e) {
            logger.severe("MySQL JDBC Driver not found: " + e.getMessage());
            throw new RuntimeException("MySQL JDBC Driver not found. Add mysql-connector-j to pom.xml", e);
        } catch (SQLException e) {
            logger.severe("Failed to connect to database: " + e.getMessage());
            throw new RuntimeException("Cannot connect to MySQL. Check credentials and server status.\n" + e.getMessage(), e);
        }
    }

    /**
     * Returns the active connection. Reconnects if connection is closed.
     *
     * @return active JDBC Connection
     */
    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                logger.warning("Connection was closed. Reconnecting...");
                connect();
            }
        } catch (SQLException e) {
            logger.severe("Connection check failed: " + e.getMessage());
            connect();
        }
        return connection;
    }

    /**
     * Tests whether a connection can be established with given credentials.
     *
     * @param url      JDBC URL
     * @param user     username
     * @param password password
     * @return true if connection successful
     */
    public static boolean testConnection(String url, String user, String password) {
        try {
            Class.forName(DRIVER_CLASS);
            Connection testConn = DriverManager.getConnection(url, user, password);
            testConn.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Gracefully closes the database connection.
     */
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed.");
            }
        } catch (SQLException e) {
            logger.warning("Error closing connection: " + e.getMessage());
        }
    }

    /**
     * Reconfigures connection settings (used for dynamic config updates).
     *
     * @param url      new JDBC URL
     * @param user     new username
     * @param password new password
     */
    public void reconfigure(String url, String user, String password) {
        closeConnection();
        this.dbUrl      = url;
        this.dbUser     = user;
        this.dbPassword = password;
        connect();
    }
}
