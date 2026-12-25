package server;

import com.google.gson.JsonObject;
import event.EventManager;
import server.webadmin.WebAdminCodec;
import utils.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * Bộ lập lịch bật/tắt cờ FEATURE_* định kỳ dựa trên bảng feature_flag_schedule.
 * Chạy trên single-thread daemon ScheduledExecutorService mỗi 30 giây.
 * Hoàn toàn bị tắt khi EventManager.FEATURE_FLAG_SCHEDULER == false.
 */
public final class FeatureFlagScheduler {

    private static final long POLL_INTERVAL_SEC = 30L;
    private static final Pattern FLAG_KEY_PATTERN = Pattern.compile("^[A-Z0-9_]{2,64}$");

    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);
    private static final Object POLL_LOCK = new Object();
    private static volatile ScheduledExecutorService scheduler;

    private FeatureFlagScheduler() {
    }

    public static final class ScheduledFlag {
        public final int id;
        public final String flagKey;
        public final boolean targetValue;
        public final Timestamp runAt;
        public final String repeatRule;
        public final boolean enabled;
        public final Timestamp lastRunAt;
        public final String createdBy;
        public final String note;

        public ScheduledFlag(int id, String flagKey, boolean targetValue, Timestamp runAt,
                String repeatRule, boolean enabled, Timestamp lastRunAt, String createdBy, String note) {
            this.id = id;
            this.flagKey = flagKey;
            this.targetValue = targetValue;
            this.runAt = runAt;
            this.repeatRule = repeatRule;
            this.enabled = enabled;
            this.lastRunAt = lastRunAt;
            this.createdBy = createdBy;
            this.note = note;
        }
    }

    public static synchronized void startScheduler() {
        if (RUNNING.get()) {
            return;
        }
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "feature-flag-scheduler");
            t.setDaemon(true);
            return t;
        });
        scheduler = exec;
        RUNNING.set(true);
        exec.scheduleAtFixedRate(FeatureFlagScheduler::pollSafely, POLL_INTERVAL_SEC, POLL_INTERVAL_SEC, TimeUnit.SECONDS);
        Logger.successln("[FeatureFlagScheduler] Started (poll interval " + POLL_INTERVAL_SEC + "s)");
    }

    public static synchronized void stopScheduler() {
        RUNNING.set(false);
        ScheduledExecutorService exec = scheduler;
        scheduler = null;
        if (exec != null) {
            exec.shutdownNow();
        }
    }

    public static boolean isRunning() {
        return RUNNING.get();
    }

    public static void runDueNow() {
        pollSafely();
    }

    private static void pollSafely() {
        if (!EventManager.FEATURE_FLAG_SCHEDULER) {
            return;
        }
        synchronized (POLL_LOCK) {
            List<ScheduledFlag> due = fetchDueSchedules(20);
            if (due.isEmpty()) {
                return;
            }
            long nowMs = System.currentTimeMillis();
            for (ScheduledFlag row : due) {
                if (!isValidFlagKey(row.flagKey)) {
                    Logger.warning("[FeatureFlagScheduler] Skipping invalid flag_key id=" + row.id + "\n");
                    disableRow(row.id);
                    continue;
                }
                try {
                    JsonObject patch = new JsonObject();
                    patch.addProperty(row.flagKey, row.targetValue);
                    List<String> changes = WebAdminCodec.applyAndSaveEventConfig(patch);
                    syncWebEventStateFlag(row.flagKey, row.targetValue);

                    if ("DAILY".equals(row.repeatRule) || "WEEKLY".equals(row.repeatRule)) {
                        Timestamp nextRun = computeNextRun(row.runAt, row.repeatRule, nowMs);
                        updateRecurringRun(row.id, nextRun);
                    } else {
                        markOneShotDone(row.id);
                    }

                    String summary = row.flagKey + " -> " + (row.targetValue ? "ON" : "OFF")
                            + (changes.isEmpty() ? " (no change)" : " (" + String.join(", ", changes) + ")");
                    WebAdminCodec.appendLog("Scheduler", "FLAG_SCHEDULER",
                            "#" + row.id + " " + summary + (row.note.isEmpty() ? "" : " | " + row.note));
                    OpsAlertNotifier.notifyFlagChange("Scheduler", summary);
                } catch (Exception e) {
                    Logger.error("[FeatureFlagScheduler] Error executing id=" + row.id + ": " + e.getMessage() + "\n");
                }
            }
        }
    }

    private static List<ScheduledFlag> fetchDueSchedules(int limit) {
        List<ScheduledFlag> out = new ArrayList<>();
        int safeLimit = Math.max(1, Math.min(100, limit));
        final String sql = "SELECT id, flag_key, target_value, run_at, repeat_rule, enabled, last_run_at, created_by, note "
                + "FROM feature_flag_schedule WHERE enabled = 1 AND run_at <= NOW() "
                + "ORDER BY run_at ASC, id ASC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(readRow(rs));
                }
            }
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] fetchDueSchedules error: " + e.getMessage() + "\n");
        }
        return out;
    }

    public static List<ScheduledFlag> listSchedules(int limit) {
        List<ScheduledFlag> out = new ArrayList<>();
        int safeLimit = Math.max(1, Math.min(200, limit));
        final String sql = "SELECT id, flag_key, target_value, run_at, repeat_rule, enabled, last_run_at, created_by, note "
                + "FROM feature_flag_schedule ORDER BY enabled DESC, run_at ASC, id DESC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(readRow(rs));
                }
            }
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] listSchedules error: " + e.getMessage() + "\n");
        }
        return out;
    }

    public static long saveSchedule(String flagKey, boolean targetValue, Timestamp runAt,
            String repeatRule, boolean enabled, String createdBy, String note) {
        if (!isValidFlagKey(flagKey) || runAt == null) {
            return -1L;
        }
        String rule = normalizeRepeatRule(repeatRule);
        String actor = truncate(createdBy == null || createdBy.trim().isEmpty() ? "Admin" : createdBy.trim(), 32);
        String safeNote = truncate(note == null ? "" : note.trim(), 255);
        final String sql = "INSERT INTO feature_flag_schedule "
                + "(flag_key, target_value, run_at, repeat_rule, enabled, created_by, note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, flagKey.trim());
            ps.setInt(2, targetValue ? 1 : 0);
            ps.setTimestamp(3, runAt);
            ps.setString(4, rule);
            ps.setInt(5, enabled ? 1 : 0);
            ps.setString(6, actor);
            ps.setString(7, safeNote);
            if (ps.executeUpdate() == 1) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getLong(1);
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] saveSchedule error: " + e.getMessage() + "\n");
        }
        return -1L;
    }

    public static boolean toggleSchedule(int id, boolean enabled) {
        if (id <= 0) {
            return false;
        }
        final String sql = "UPDATE feature_flag_schedule SET enabled = ? WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, enabled ? 1 : 0);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] toggleSchedule error: " + e.getMessage() + "\n");
            return false;
        }
    }

    public static boolean deleteSchedule(int id) {
        if (id <= 0) {
            return false;
        }
        final String sql = "DELETE FROM feature_flag_schedule WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] deleteSchedule error: " + e.getMessage() + "\n");
            return false;
        }
    }

    private static void syncWebEventStateFlag(String flagKey, boolean targetValue) {
        if (!isValidFlagKey(flagKey)) {
            return;
        }
        final String sql = "UPDATE web_event_state "
                + "SET events_json = JSON_SET(COALESCE(events_json, JSON_OBJECT()), ?, CAST(? AS JSON)), "
                + "source = 'java_flag_scheduler', updated_at = NOW() WHERE id = 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "$." + flagKey);
            ps.setString(2, targetValue ? "true" : "false");
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.warning("[FeatureFlagScheduler] syncWebEventStateFlag skipped: " + e.getMessage() + "\n");
        }
    }

    private static void markOneShotDone(int id) {
        final String sql = "UPDATE feature_flag_schedule SET last_run_at = NOW(), enabled = 0 WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] markOneShotDone error: " + e.getMessage() + "\n");
        }
    }

    private static void disableRow(int id) {
        final String sql = "UPDATE feature_flag_schedule SET enabled = 0 WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] disableRow error: " + e.getMessage() + "\n");
        }
    }

    private static void updateRecurringRun(int id, Timestamp nextRun) {
        final String sql = "UPDATE feature_flag_schedule SET last_run_at = NOW(), run_at = ? WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, nextRun);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("[FeatureFlagScheduler] updateRecurringRun error: " + e.getMessage() + "\n");
        }
    }

    private static Timestamp computeNextRun(Timestamp previousRun, String repeatRule, long nowMs) {
        int days = "WEEKLY".equals(repeatRule) ? 7 : 1;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(previousRun != null ? previousRun.getTime() : nowMs);
        int guard = 0;
        do {
            cal.add(Calendar.DAY_OF_MONTH, days);
            guard++;
        } while (cal.getTimeInMillis() <= nowMs && guard < 400);
        if (cal.getTimeInMillis() <= nowMs) {
            cal.setTimeInMillis(nowMs);
            cal.add(Calendar.DAY_OF_MONTH, days);
        }
        return new Timestamp(cal.getTimeInMillis());
    }

    private static ScheduledFlag readRow(ResultSet rs) throws Exception {
        String note = rs.getString("note");
        String createdBy = rs.getString("created_by");
        String rule = rs.getString("repeat_rule");
        return new ScheduledFlag(
                rs.getInt("id"),
                rs.getString("flag_key"),
                rs.getInt("target_value") != 0,
                rs.getTimestamp("run_at"),
                normalizeRepeatRule(rule),
                rs.getInt("enabled") != 0,
                rs.getTimestamp("last_run_at"),
                createdBy == null ? "Admin" : createdBy,
                note == null ? "" : note
        );
    }

    private static boolean isValidFlagKey(String key) {
        return key != null && FLAG_KEY_PATTERN.matcher(key.trim()).matches();
    }

    private static String normalizeRepeatRule(String rule) {
        if (rule == null) {
            return "NONE";
        }
        String up = rule.trim().toUpperCase();
        if ("DAILY".equals(up) || "WEEKLY".equals(up)) {
            return up;
        }
        return "NONE";
    }

    private static String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
