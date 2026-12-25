package server;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bộ giới hạn tần suất (token bucket) theo từng session.id và command/sub.
 * Tránh khóa nhầm các người chơi chung IP (quán net / NAT).
 * Theo bảng đặc tả 08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md mục 4.2.
 */
public final class CommandRateLimiter {

    private static final int CMD120_SUB_BUCKET_BASE = 12000;
    private static final long CLEANUP_INTERVAL_MS = 120_000L;
    private static final long STALE_SESSION_MS = 600_000L;
    private static final int CLEANUP_SIZE_THRESHOLD = 1024;

    private static final CommandRateLimiter INSTANCE = new CommandRateLimiter();

    private final ConcurrentHashMap<Long, SessionBuckets> sessions = new ConcurrentHashMap<>();
    private volatile long lastCleanupMs = System.currentTimeMillis();

    private CommandRateLimiter() {
    }

    public static CommandRateLimiter gI() {
        return INSTANCE;
    }

    private static final class TokenBucket {
        private final double refillPerSec;
        private final double capacity;
        private double tokens;
        private long lastRefillNs;

        TokenBucket(double refillPerSec, double capacity, long nowNs) {
            this.refillPerSec = refillPerSec;
            this.capacity = capacity;
            this.tokens = capacity;
            this.lastRefillNs = nowNs;
        }

        synchronized boolean tryConsume(long nowNs) {
            double elapsedSec = Math.max(0.0, (nowNs - lastRefillNs) / 1_000_000_000.0);
            if (elapsedSec > 0.0) {
                tokens = Math.min(capacity, tokens + elapsedSec * refillPerSec);
                lastRefillNs = nowNs;
            }
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return true;
            }
            return false;
        }
    }

    private static final class SessionBuckets {
        final ConcurrentHashMap<Integer, TokenBucket> buckets = new ConcurrentHashMap<>();
        volatile long lastSeenMs = System.currentTimeMillis();
    }

    public boolean allow(long sessionId, int cmd) {
        return allow(sessionId, cmd, -1);
    }

    public boolean allow(long sessionId, int cmd, int sub) {
        double[] rule = ruleFor(cmd);
        if (rule == null) {
            return true;
        }
        int bucketKey = (cmd == 120 && sub >= 0) ? (CMD120_SUB_BUCKET_BASE + (sub & 0xFF)) : cmd;
        long nowMs = System.currentTimeMillis();
        maybeCleanup(nowMs);

        SessionBuckets sb = sessions.computeIfAbsent(sessionId, k -> new SessionBuckets());
        sb.lastSeenMs = nowMs;

        final long nowNs = System.nanoTime();
        TokenBucket bucket = sb.buckets.computeIfAbsent(bucketKey,
                k -> new TokenBucket(rule[0], rule[1], nowNs));
        return bucket.tryConsume(nowNs);
    }

    public void clearSession(long sessionId) {
        sessions.remove(sessionId);
    }

    public void cleanupStale(long maxIdleMs) {
        long nowMs = System.currentTimeMillis();
        long cutoff = Math.max(60_000L, maxIdleMs);
        Iterator<Map.Entry<Long, SessionBuckets>> it = sessions.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, SessionBuckets> e = it.next();
            if (nowMs - e.getValue().lastSeenMs > cutoff) {
                it.remove();
            }
        }
        lastCleanupMs = nowMs;
    }

    private void maybeCleanup(long nowMs) {
        if (sessions.size() > CLEANUP_SIZE_THRESHOLD && (nowMs - lastCleanupMs) > CLEANUP_INTERVAL_MS) {
            cleanupStale(STALE_SESSION_MS);
        }
    }

    /**
     * Trả về {refillPerSec, burstCapacity} cho từng command, null nếu không giới hạn.
     */
    private static double[] ruleFor(int cmd) {
        switch (cmd) {
            case -7: // Di chuyển
                return new double[]{20.0, 30.0};
            case 54:  // Đánh quái
            case -60: // PvP
            case -45: // Dùng skill
                return new double[]{12.0, 20.0};
            case -20: // Nhặt đồ
                return new double[]{10.0, 15.0};
            case -86:  // Trade
            case -100: // Consign
            case -81:  // Combine
            case 6:    // Shop buy
            case 7:    // Shop sell
            case -43:  // Use/drop item
                return new double[]{4.0, 6.0};
            case 44:  // Chat thường
                return new double[]{2.0, 4.0};
            case -71: // Chat thế giới
                return new double[]{0.2, 1.0};
            case 120: // System cmd 120
                return new double[]{0.5, 2.0};
            default:
                return null;
        }
    }
}
