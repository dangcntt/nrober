package data;

import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.io.FileInputStream;
import java.util.Properties;
import java.sql.SQLException;
import java.sql.Connection;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariConfig;
import data.ResultSetImpl;
import java.io.IOException;
import utils.Logger;
import data.LocalResultSet;

public class LocalManager {

    private static String DRIVER;
    private static String URL;
    private static String DB_HOST;
    private static String DB_PORT;
    private static String DB_NAME;
    private static String DB_USER;
    private static String DB_PASSWORD;
    private static int MIN_CONN;
    private static int MAX_CONN;
    private static long MAX_LIFE_TIME;
    public static boolean LOG_QUERY;
    private static HikariConfig config;
    private static HikariDataSource ds;
    private static LocalManager i;

    static {
        loadProperties();
        config = createConfig("User Management", DB_NAME);
        ds = new HikariDataSource(config);
    }
    
    public static LocalManager gI() {
        if (i == null) {
            i = new LocalManager();
        }
        return i;
    }

    public static Connection getConnection() throws SQLException {
        return LocalManager.ds.getConnection();
    }

    public static String getDbHost() {
        return DB_HOST;
    }

    public static String getDbPort() {
        return DB_PORT;
    }

    public static String getDbName() {
        return DB_NAME;
    }
    
    public void release(Connection con) {
//        this.connPool.free(con);
    }

    public static void close() {
        if (LocalManager.ds != null) {
            LocalManager.ds.close();
        }
    }

    private static void loadProperties() {
        Properties properties = new Properties();
        try (FileInputStream fis = new FileInputStream("Config.properties")) {
            properties.load(fis);
            Object value;
            if ((value = properties.get("database.driver")) != null) {
                LocalManager.DRIVER = String.valueOf(value);
            }
            if ((value = properties.get("database.host")) != null) {
                LocalManager.DB_HOST = String.valueOf(value);
            }
            if ((value = properties.get("database.port")) != null) {
                LocalManager.DB_PORT = String.valueOf(value);
            }
            if ((value = properties.get("database.name")) != null) {
                LocalManager.DB_NAME = String.valueOf(value);
            }
            if ((value = properties.get("database.user")) != null) {
                LocalManager.DB_USER = String.valueOf(value);
            }
            if ((value = properties.get("database.pass")) != null) {
                LocalManager.DB_PASSWORD = String.valueOf(value);
            }
            if ((value = properties.get("database.min")) != null) {
                LocalManager.MIN_CONN = Integer.parseInt(String.valueOf(value));
            }
            if ((value = properties.get("database.max")) != null) {
                LocalManager.MAX_CONN = Integer.parseInt(String.valueOf(value));
            }
            if ((value = properties.get("database.lifetime")) != null) {
                LocalManager.MAX_LIFE_TIME = Long.parseLong(String.valueOf(value));
            }
            if ((value = properties.get("database.log")) != null) {
                LocalManager.LOG_QUERY = Boolean.parseBoolean(String.valueOf(value));
            }
            Logger.log(Logger.GREEN, "Successfully loaded file properties!\n");
        } catch (final IOException | NumberFormatException ex) {
            Logger.error("Không thể load file properties: " + ex.getMessage() + "\n");
            throw new IllegalStateException("Failed to load Config.properties", ex);
        } finally {
            properties.clear();
        }
    }

    public static LocalResultSet executeQuery(final String query) throws Exception {
        try (Connection con = getConnection();
                PreparedStatement ps = con.prepareStatement(query);
                ResultSet rs = ps.executeQuery()) {
            if (LocalManager.LOG_QUERY) {
                Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps.toString() + "\n");
            }
            return new ResultSetImpl(rs) {};
        } catch (Exception ex) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw ex;
        }
    }

    public static LocalResultSet executeQuery(final String query, final Object... objs) throws Exception {
        final Object[] params = objs == null ? new Object[0] : objs;
        try (final Connection con = getConnection(); final PreparedStatement ps = con.prepareStatement(query)) {
            for (int i = 0; i < params.length; ++i) {
                ps.setObject(i + 1, params[i]);
            }
            if (LocalManager.LOG_QUERY) {
                Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps.toString() + "\n");
            }
            return new ResultSetImpl(ps.executeQuery());
        } catch (final Exception ex) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw ex;
        }
    }

    public static int executeUpdate(final String query) throws Exception {
        int rowUpdated = -1;
        try (final Connection con = getConnection(); final PreparedStatement ps = con.prepareStatement(query)) {
            if (LocalManager.LOG_QUERY) {
                Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps.toString() + "\n");
            }
            rowUpdated = ps.executeUpdate();
        } catch (final Exception e) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw e;
        }
        return rowUpdated;
    }

    public static int executeUpdate(String query, final Object... objs) throws Exception {
        final Object[] params = objs == null ? new Object[0] : objs;
        String trimmed = query.trim();
        if (trimmed.regionMatches(true, 0, "insert", 0, 6) && trimmed.endsWith("()")) {
            final StringBuilder sb = new StringBuilder("(");
            for (int i = 0; i < params.length; ++i) {
                sb.append("?");
                if (i < params.length - 1) {
                    sb.append(",");
                }
            }
            sb.append(")");
            int pos = query.lastIndexOf("()");
            query = query.substring(0, pos) + sb.toString() + query.substring(pos + 2);
        }
        try (final Connection con = getConnection(); final PreparedStatement ps = con.prepareStatement(query)) {
            for (int j = 0; j < params.length; ++j) {
                ps.setObject(j + 1, params[j]);
            }
            if (LocalManager.LOG_QUERY) {
                Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps.toString() + "\n");
            }
            return ps.executeUpdate();
        } catch (final Exception ex) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw ex;
        }
    }

    private static String requireConfig(String value, String key) {
        if (value == null || value.isBlank()) {
            Logger.error("Missing required database config key: " + key + "\n");
            throw new IllegalStateException("Missing required database config key: " + key);
        }
        return value;
    }

    private static HikariConfig createConfig(String poolName, String databaseName) {
        String driver = requireConfig(DRIVER, "database.driver");
        String host = requireConfig(DB_HOST, "database.host");
        String port = requireConfig(DB_PORT, "database.port");
        String dbName = requireConfig(databaseName, "database.name");
        String user = requireConfig(DB_USER, "database.user");
        if (DB_PASSWORD == null) {
            Logger.error("Missing required database config key: database.pass\n");
            throw new IllegalStateException("Missing required database config key: database.pass");
        }
        HikariConfig config = new HikariConfig();
        config.setDriverClassName(driver);
        config.setJdbcUrl(server.DBConnecter.ensureVietnamTimezone(
                String.format("jdbc:mysql://%s:%s/%s?useUnicode=yes&characterEncoding=UTF-8",
                        host, port, dbName)));
        config.setUsername(user);
        config.setPassword(DB_PASSWORD);
        config.setMinimumIdle(Math.max(1, MIN_CONN));
        config.setMaximumPoolSize(Math.max(8, MAX_CONN));
        long safeMaxLife = Math.max(30_000L, MAX_LIFE_TIME);
        config.setMaxLifetime(safeMaxLife);
        config.setIdleTimeout(safeMaxLife > 60_000L ? Math.min(600_000L, safeMaxLife / 2L) : 0L);
        config.setPoolName(poolName);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("useLocalSessionState", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");
        config.addDataSourceProperty("cacheResultSetMetadata", "true");
        config.addDataSourceProperty("cacheServerConfiguration", "true");
        config.addDataSourceProperty("elideSetAutoCommits", "true");
        config.addDataSourceProperty("maintainTimeStats", "false");
        return config;
    }
}