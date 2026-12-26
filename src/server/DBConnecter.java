package server;

import java.sql.Connection;
import java.sql.SQLException;
import data.LocalManager;

public final class DBConnecter {

    private DBConnecter() {
    }

    public static Connection getConnectionServer() throws SQLException {
        return LocalManager.getConnection();
    }

    public static String ensureVietnamTimezone(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isEmpty() || jdbcUrl.contains("serverTimezone=")) {
            return jdbcUrl;
        }
        return jdbcUrl + (jdbcUrl.contains("?") ? "&" : "?") + "serverTimezone=Asia/Ho_Chi_Minh";
    }
}
