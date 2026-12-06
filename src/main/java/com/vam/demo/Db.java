package com.vam.demo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Database access for the demo app.
 *
 * Connection settings come from environment variables so the Agentic Assistant
 * (or an operator) can wire up a freshly created database without rebuilding:
 *
 *   DB_URL      jdbc:mysql://HOST:PORT/NAME   (default jdbc:mysql://localhost:3306/vamdemo)
 *   DB_USER     database user                 (default vamdemo)
 *   DB_PASSWORD database password             (default vamdemo)
 */
public final class Db {

    public static final String URL = env("DB_URL", "jdbc:mysql://localhost:3306/vamdemo");
    public static final String USER = env("DB_USER", "vamdemo");
    public static final String PASSWORD = env("DB_PASSWORD", "vamdemo");

    private Db() {
    }

    static {
        // DriverManager's ServiceLoader scan only sees the system classloader;
        // under Tomcat the driver lives in WEB-INF/lib, so register it eagerly.
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {
            // not on the classpath — DriverManager will fail with a clear error
        }
    }

    public static Connection open() throws SQLException {
        return DriverManager.getConnection(normalize(URL), USER, PASSWORD);
    }

    /**
     * MySQL 8 defaults to caching_sha2_password, which the JDBC driver can only
     * use with allowPublicKeyRetrieval; SSL is not needed inside the platform
     * network. Appending the flags here keeps the demo working with any plain
     * DB_URL the assistant or an operator provides.
     */
    static String normalize(String url) {
        if (!url.startsWith("jdbc:mysql:") || url.contains("allowPublicKeyRetrieval")) {
            return url;
        }
        return url + (url.contains("?") ? "&" : "?") + "allowPublicKeyRetrieval=true&useSSL=false";
    }

    /** Creates the demo table on first use. Safe to run repeatedly. */
    public static void ensureSchema() throws SQLException {
        try (Connection c = open(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS notes ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "text VARCHAR(255) NOT NULL,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                    + ")");
        }
    }

    /** Last connection error message; surfaced on /health for diagnosis. */
    public static volatile String lastError = null;

    /** True when the database answers; used by /health and the first page render. */
    public static boolean ping() {
        try (Connection c = open(); Statement s = c.createStatement()) {
            s.execute("SELECT 1");
            lastError = null;
            return true;
        } catch (SQLException e) {
            lastError = e.getMessage();
            return false;
        }
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return (v == null || v.isEmpty()) ? fallback : v;
    }
}
