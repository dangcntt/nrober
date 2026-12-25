package server;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import event.EventManager;
import utils.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gửi cảnh báo vận hành (Discord Webhook / Telegram Bot) bất đồng bộ trên daemon thread.
 * Bị chặn bởi cờ EventManager.FEATURE_OPS_WEBHOOK và cấu hình ops.alert.enable trong Config.properties.
 * Tuyệt đối không ghi log URL webhook hoặc bot token.
 */
public final class OpsAlertNotifier {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 3000;
    private static final long DEFAULT_COOLDOWN_MS = 60_000L;
    private static final int MAX_COOLDOWN_ENTRIES = 2048;

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ops-alert-notifier");
        t.setDaemon(true);
        return t;
    });

    private static final ConcurrentHashMap<String, Long> COOLDOWNS = new ConcurrentHashMap<>();

    private static volatile boolean configLoaded = false;
    private static volatile boolean alertEnabled = false;
    private static volatile String discordWebhookUrl = "";
    private static volatile String telegramBotToken = "";
    private static volatile String telegramChatId = "";
    private static volatile long defaultCooldownMs = DEFAULT_COOLDOWN_MS;

    private OpsAlertNotifier() {
    }

    private static synchronized void ensureConfigLoaded() {
        if (!configLoaded) {
            reloadConfig();
        }
    }

    public static synchronized void reloadConfig() {
        Properties props = new Properties();
        File cfgFile = new File("Config.properties");
        if (cfgFile.isFile()) {
            try (FileInputStream fis = new FileInputStream(cfgFile)) {
                props.load(fis);
            } catch (Exception e) {
                Logger.warning("[OpsAlertNotifier] Cannot read Config.properties: " + e.getMessage() + "\n");
            }
        }
        String en = getSetting(props, "ops.alert.enable", "OPS_ALERT_ENABLE", "false");
        alertEnabled = "true".equalsIgnoreCase(en) || "1".equals(en);
        discordWebhookUrl = getSetting(props, "ops.alert.discord.webhook", "OPS_ALERT_DISCORD_WEBHOOK", "");
        telegramBotToken = getSetting(props, "ops.alert.telegram.bot_token", "OPS_ALERT_TELEGRAM_BOT_TOKEN", "");
        telegramChatId = getSetting(props, "ops.alert.telegram.chat_id", "OPS_ALERT_TELEGRAM_CHAT_ID", "");
        String cdStr = getSetting(props, "ops.alert.cooldown_ms", "OPS_ALERT_COOLDOWN_MS",
                String.valueOf(DEFAULT_COOLDOWN_MS));
        try {
            long parsed = Long.parseLong(cdStr);
            defaultCooldownMs = Math.max(5_000L, Math.min(3_600_000L, parsed));
        } catch (NumberFormatException ignored) {
            defaultCooldownMs = DEFAULT_COOLDOWN_MS;
        }
        configLoaded = true;
    }

    public static boolean isConfigured() {
        ensureConfigLoaded();
        boolean hasDiscord = !discordWebhookUrl.isEmpty();
        boolean hasTelegram = !telegramBotToken.isEmpty() && !telegramChatId.isEmpty();
        return alertEnabled && (hasDiscord || hasTelegram);
    }

    public static void notifyAsync(String eventKey, String severity, String title, String message) {
        notifyAsync(eventKey, severity, title, message, -1L);
    }

    public static void notifyAsync(String eventKey, String severity, String title, String message, long cooldownMs) {
        if (!EventManager.FEATURE_OPS_WEBHOOK) {
            return;
        }
        ensureConfigLoaded();
        if (!isConfigured()) {
            return;
        }
        String key = (eventKey == null || eventKey.trim().isEmpty()) ? "general" : eventKey.trim();
        long cd = cooldownMs >= 0L ? cooldownMs : defaultCooldownMs;
        if (cd > 0L && !tryAcquireCooldown(key, cd)) {
            return;
        }
        final String safeSev = normalizeSeverity(severity);
        final String safeTitle = truncate(title == null ? "Ops Alert" : title, 120);
        final String safeMsg = truncate(message == null ? "" : message, 1500);
        final String webhook = discordWebhookUrl;
        final String tgToken = telegramBotToken;
        final String tgChat = telegramChatId;

        EXEC.submit(() -> dispatch(webhook, tgToken, tgChat, safeSev, safeTitle, safeMsg));
    }

    public static boolean sendTestAlert(String actor) {
        if (!EventManager.FEATURE_OPS_WEBHOOK) {
            return false;
        }
        reloadConfig();
        if (!isConfigured()) {
            return false;
        }
        String who = (actor == null || actor.trim().isEmpty()) ? "Admin" : actor.trim();
        return dispatch(discordWebhookUrl, telegramBotToken, telegramChatId,
                "INFO", "OpsAlertNotifier Test", "Webhook test triggered by " + who + ".");
    }

    public static void notifyBossEvent(String bossName, String action, String detail) {
        String key = "boss:" + (bossName == null ? "unknown" : bossName.trim().toLowerCase());
        String msg = "Boss: " + (bossName == null ? "Unknown" : bossName)
                + " | Action: " + (action == null ? "EVENT" : action)
                + (detail != null && !detail.isEmpty() ? "\n" + detail : "");
        notifyAsync(key, "INFO", "Super Boss Update", msg);
    }

    public static void notifyMaintenance(String action, int seconds) {
        notifyAsync("maintenance:" + (action == null ? "state" : action),
                "WARN", "Server Maintenance",
                "Action: " + (action == null ? "update" : action) + " | Seconds: " + Math.max(0, seconds),
                10_000L);
    }

    public static void notifyFlagChange(String actor, String summary) {
        notifyAsync("flag_change", "INFO", "Feature Flag Updated",
                "Actor: " + (actor == null ? "System" : actor) + "\n" + (summary == null ? "" : summary),
                5_000L);
    }

    public static void notifySecurityAlert(String category, String severity, String detail) {
        String key = "sec:" + (category == null ? "general" : category.trim().toLowerCase());
        notifyAsync(key, severity, "Security Alert [" + (category == null ? "SEC" : category) + "]", detail, 60_000L);
    }

    public static void shutdown() {
        EXEC.shutdownNow();
    }

    private static boolean tryAcquireCooldown(String key, long cooldownMs) {
        long now = System.currentTimeMillis();
        if (COOLDOWNS.size() > MAX_COOLDOWN_ENTRIES) {
            pruneExpiredCooldowns(now, defaultCooldownMs);
        }
        Long prev = COOLDOWNS.get(key);
        if (prev != null && (now - prev) < cooldownMs) {
            return false;
        }
        COOLDOWNS.put(key, now);
        return true;
    }

    private static void pruneExpiredCooldowns(long now, long maxAgeMs) {
        long cutoff = Math.max(maxAgeMs * 2L, 300_000L);
        Iterator<Map.Entry<String, Long>> it = COOLDOWNS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> e = it.next();
            if (now - e.getValue() > cutoff) {
                it.remove();
            }
        }
    }

    private static boolean dispatch(String webhook, String tgToken, String tgChat,
            String severity, String title, String message) {
        boolean anyOk = false;
        if (webhook != null && !webhook.isEmpty()) {
            JsonObject embed = new JsonObject();
            embed.addProperty("title", "[" + severity + "] " + title);
            embed.addProperty("description", message);
            embed.addProperty("color", colorForSeverity(severity));
            JsonArray embeds = new JsonArray();
            embeds.add(embed);
            JsonObject payload = new JsonObject();
            payload.add("embeds", embeds);
            if (postJsonWithRetry(webhook, payload.toString())) {
                anyOk = true;
            }
        }
        if (tgToken != null && !tgToken.isEmpty() && tgChat != null && !tgChat.isEmpty()) {
            String url = "https://api.telegram.org/bot" + tgToken + "/sendMessage";
            JsonObject payload = new JsonObject();
            payload.addProperty("chat_id", tgChat);
            payload.addProperty("text", "[" + severity + "] " + title + "\n" + message);
            payload.addProperty("disable_web_page_preview", true);
            if (postJsonWithRetry(url, payload.toString())) {
                anyOk = true;
            }
        }
        return anyOk;
    }

    private static boolean postJsonWithRetry(String targetUrl, String jsonBody) {
        if (!isValidHttpsOrHttp(targetUrl)) {
            return false;
        }
        for (int attempt = 0; attempt < 2; attempt++) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(targetUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(READ_TIMEOUT_MS);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bodyBytes = jsonBody.getBytes(StandardCharsets.UTF_8);
                conn.setFixedLengthStreamingMode(bodyBytes.length);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bodyBytes);
                }
                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    return true;
                }
                if (code >= 500 && code < 600 && attempt == 0) {
                    continue;
                }
                Logger.warning("[OpsAlertNotifier] Webhook returned HTTP " + code + "\n");
                return false;
            } catch (Exception e) {
                if (attempt == 1) {
                    Logger.warning("[OpsAlertNotifier] Webhook delivery failed: " + e.getClass().getSimpleName() + "\n");
                }
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }
        return false;
    }

    private static boolean isValidHttpsOrHttp(String raw) {
        String lower = raw.trim().toLowerCase();
        return lower.startsWith("https://") || lower.startsWith("http://");
    }

    private static String getSetting(Properties props, String propKey, String envKey, String fallback) {
        String val = props.getProperty(propKey);
        if (val == null || val.trim().isEmpty()) {
            val = System.getenv(envKey);
        }
        return val == null ? fallback : val.trim();
    }

    private static String normalizeSeverity(String severity) {
        if (severity == null) {
            return "INFO";
        }
        String up = severity.trim().toUpperCase();
        switch (up) {
            case "WARN":
            case "HIGH":
            case "CRITICAL":
            case "INFO":
                return up;
            default:
                return "INFO";
        }
    }

    private static int colorForSeverity(String severity) {
        switch (severity) {
            case "CRITICAL":
                return 0xDC2626;
            case "HIGH":
                return 0xEA580C;
            case "WARN":
                return 0xD97706;
            default:
                return 0x2563EB;
        }
    }

    private static String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
