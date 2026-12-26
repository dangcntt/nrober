package network;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import interfaces.ISession;
import server.Manager;
import utils.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * Engine chong DDoS / Flood cong Game (TCP Socket) cho NRO Server.
 * - Pre-accept check truoc khi tao Session/Thread (tiet kiem RAM/CPU).
 * - Gioi han ket noi dong thoi/IP, tong ket noi toan server, toc do ket noi/cua so thoi gian.
 * - Gioi han goi tin/giay/IP va chong goi tin rac/qua lon (co strike de khong ban oan nguoi choi).
 * - Tu dong ban IP tam thoi, whitelist IP Admin, luu cau hinh nong ra ddos_config.properties.
 * - Tuy chon day rule block xuong Windows Firewall (netsh advfirewall).
 */
public final class AntiDdosGuard {

    private static final String CONFIG_FILE = "ddos_config.properties";
    private static final Pattern SAFE_IP_PATTERN = Pattern.compile("^[0-9a-fA-F.:]+$");
    private static final int MAX_EVENTS = 80;
    private static final int MAX_CONNECT_WINDOW_ENTRIES = 8192;
    private static final int MAX_PACKET_WINDOW_ENTRIES = 8192;
    private static final int MAX_PACKET_STRIKE_ENTRIES = 4096;
    private static final int MAX_MALFORMED_STRIKE_ENTRIES = 4096;
    private static final int PACKET_STRIKE_THRESHOLD = 3;
    private static final int MALFORMED_STRIKE_THRESHOLD = 3;

    private static volatile AntiDdosGuard instance;

    private volatile boolean enabled = true;
    private volatile int maxPerIp = 3;
    private volatile int maxGlobalConnections = 1500;
    private volatile int connectWindowSec = 10;
    private volatile int maxConnectsPerWindow = 12;
    private volatile int maxPacketsPerSec = 250;
    private volatile int maxPacketBytes = 16384;
    private volatile int handshakeTimeoutMs = 15000;
    private volatile int idleTimeoutMs = 180000;
    private volatile int autoBanMinutes = 10;
    private volatile boolean osFirewallBlock = false;

    private final Set<String> whitelist = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, BanEntry> bans = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> activeByIp = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RateWindow> connectWindows = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RateWindow> packetWindows = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, StrikeWindow> packetStrikes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, StrikeWindow> malformedStrikes = new ConcurrentHashMap<>();
    private final ConcurrentLinkedDeque<DdosEvent> recentEvents = new ConcurrentLinkedDeque<>();

    private final AtomicInteger totalActiveConnections = new AtomicInteger(0);
    private final AtomicLong totalAccepted = new AtomicLong(0);
    private final AtomicLong totalBlockedConnect = new AtomicLong(0);
    private final AtomicLong totalBlockedPacket = new AtomicLong(0);
    private final AtomicLong totalMalformedPacket = new AtomicLong(0);
    private final AtomicLong totalAutoBans = new AtomicLong(0);
    private final AtomicLong lastCleanupMs = new AtomicLong(0);

    private final ExecutorService fwExecutor = new ThreadPoolExecutor(
            1,
            1,
            0L,
            TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(128),
            r -> {
                Thread t = new Thread(r, "AntiDdos-Firewall");
                t.setDaemon(true);
                return t;
            },
            new ThreadPoolExecutor.DiscardPolicy());

    private static final class RateWindow {
        long windowStartMs;
        int count;

        RateWindow(long now) {
            this.windowStartMs = now;
            this.count = 0;
        }
    }

    private static final class StrikeWindow {
        long windowStartMs;
        int strikes;
        long lastStrikeWindowStartMs = -1L;

        StrikeWindow(long now) {
            this.windowStartMs = now;
            this.strikes = 0;
        }
    }

    private static final class BanEntry {
        final String ip;
        final String reason;
        final long bannedAtMs;
        final long expiresAtMs;
        final boolean permanent;

        BanEntry(String ip, String reason, long bannedAtMs, long expiresAtMs, boolean permanent) {
            this.ip = ip;
            this.reason = reason;
            this.bannedAtMs = bannedAtMs;
            this.expiresAtMs = expiresAtMs;
            this.permanent = permanent;
        }

        boolean isExpired(long now) {
            return !permanent && expiresAtMs > 0 && now >= expiresAtMs;
        }
    }

    private static final class DdosEvent {
        final long ts;
        final String type;
        final String ip;
        final String detail;

        DdosEvent(long ts, String type, String ip, String detail) {
            this.ts = ts;
            this.type = type;
            this.ip = ip;
            this.detail = detail;
        }
    }

    public static AntiDdosGuard gI() {
        AntiDdosGuard local = instance;
        if (local == null) {
            synchronized (AntiDdosGuard.class) {
                local = instance;
                if (local == null) {
                    local = new AntiDdosGuard();
                    instance = local;
                }
            }
        }
        return local;
    }

    private AntiDdosGuard() {
        whitelist.add("127.0.0.1");
        whitelist.add("::1");
        whitelist.add("0:0:0:0:0:0:0:1");
        loadConfig();
    }

    public static String normalizeIp(String raw) {
        if (raw == null) {
            return "";
        }
        String ip = raw.trim();
        if (ip.startsWith("/")) {
            ip = ip.substring(1);
        }
        if (ip.startsWith("[") && ip.contains("]")) {
            ip = ip.substring(1, ip.indexOf(']'));
        } else {
            int firstColon = ip.indexOf(':');
            int lastColon = ip.lastIndexOf(':');
            if (firstColon > 0 && firstColon == lastColon) {
                ip = ip.substring(0, firstColon);
            }
        }
        if (ip.startsWith("::ffff:")) {
            ip = ip.substring(7);
        }
        if (ip.length() > 45 || !SAFE_IP_PATTERN.matcher(ip).matches()) {
            return "";
        }
        return ip;
    }

    private void addEvent(String type, String ip, String detail) {
        recentEvents.addFirst(new DdosEvent(System.currentTimeMillis(), type, ip, detail));
        while (recentEvents.size() > MAX_EVENTS) {
            recentEvents.pollLast();
        }
    }

    public synchronized void loadConfig() {
        File file = new File(CONFIG_FILE);
        if (!file.isFile()) {
            saveConfig();
            return;
        }
        Properties p = new Properties();
        try (FileInputStream fis = new FileInputStream(file)) {
            p.load(fis);
            enabled = parseBool(p.getProperty("ddos.enabled"), enabled);
            maxPerIp = clamp(parseInt(p.getProperty("ddos.max_per_ip"), maxPerIp), 1, 500);
            maxGlobalConnections = clamp(parseInt(p.getProperty("ddos.max_global_connections"), maxGlobalConnections), 20, 50000);
            connectWindowSec = clamp(parseInt(p.getProperty("ddos.connect_window_sec"), connectWindowSec), 1, 300);
            maxConnectsPerWindow = clamp(parseInt(p.getProperty("ddos.max_connects_per_window"), maxConnectsPerWindow), 2, 5000);
            maxPacketsPerSec = clamp(parseInt(p.getProperty("ddos.max_packets_per_sec"), maxPacketsPerSec), 10, 5000);
            maxPacketBytes = clamp(parseInt(p.getProperty("ddos.max_packet_bytes"), maxPacketBytes), 1024, 131072);
            handshakeTimeoutMs = clamp(parseInt(p.getProperty("ddos.handshake_timeout_ms"), handshakeTimeoutMs), 3000, 120000);
            idleTimeoutMs = clamp(parseInt(p.getProperty("ddos.idle_timeout_ms"), idleTimeoutMs), 30000, 1800000);
            autoBanMinutes = clamp(parseInt(p.getProperty("ddos.auto_ban_minutes"), autoBanMinutes), 1, 1440);
            osFirewallBlock = parseBool(p.getProperty("ddos.os_firewall_block"), osFirewallBlock);

            String wlRaw = p.getProperty("ddos.whitelist", "127.0.0.1,::1,0:0:0:0:0:0:0:1");
            whitelist.clear();
            whitelist.add("127.0.0.1");
            whitelist.add("::1");
            whitelist.add("0:0:0:0:0:0:0:1");
            for (String part : wlRaw.split(",")) {
                String nip = normalizeIp(part);
                if (!nip.isEmpty()) {
                    whitelist.add(nip);
                }
            }

            long now = System.currentTimeMillis();
            String permRaw = p.getProperty("ddos.perm_bans", "");
            for (String part : permRaw.split(",")) {
                String nip = normalizeIp(part);
                if (!nip.isEmpty() && !whitelist.contains(nip)) {
                    bans.put(nip, new BanEntry(nip, "Permanent ban (config)", now, 0L, true));
                }
            }
            Manager.MAX_PER_IP = maxPerIp;
        } catch (Exception e) {
            Logger.error("[AntiDDoS] Loi doc " + CONFIG_FILE + ": " + e.getMessage() + "\n");
        }
    }

    public synchronized void saveConfig() {
        Properties p = new Properties();
        p.setProperty("ddos.enabled", String.valueOf(enabled));
        p.setProperty("ddos.max_per_ip", String.valueOf(maxPerIp));
        p.setProperty("ddos.max_global_connections", String.valueOf(maxGlobalConnections));
        p.setProperty("ddos.connect_window_sec", String.valueOf(connectWindowSec));
        p.setProperty("ddos.max_connects_per_window", String.valueOf(maxConnectsPerWindow));
        p.setProperty("ddos.max_packets_per_sec", String.valueOf(maxPacketsPerSec));
        p.setProperty("ddos.max_packet_bytes", String.valueOf(maxPacketBytes));
        p.setProperty("ddos.handshake_timeout_ms", String.valueOf(handshakeTimeoutMs));
        p.setProperty("ddos.idle_timeout_ms", String.valueOf(idleTimeoutMs));
        p.setProperty("ddos.auto_ban_minutes", String.valueOf(autoBanMinutes));
        p.setProperty("ddos.os_firewall_block", String.valueOf(osFirewallBlock));

        List<String> wlSorted = new ArrayList<>(whitelist);
        Collections.sort(wlSorted);
        p.setProperty("ddos.whitelist", joinComma(wlSorted));

        List<String> permSorted = new ArrayList<>();
        for (BanEntry entry : bans.values()) {
            if (entry.permanent) {
                permSorted.add(entry.ip);
            }
        }
        Collections.sort(permSorted);
        p.setProperty("ddos.perm_bans", joinComma(permSorted));

        Path target = new File(CONFIG_FILE).toPath();
        Path tmp = new File(CONFIG_FILE + ".tmp").toPath();
        try {
            try (FileOutputStream fos = new FileOutputStream(tmp.toFile())) {
                p.store(fos, "NRO Anti-DDoS Shield Configuration (Hot-Reloadable via Web Admin)");
                fos.flush();
                fos.getFD().sync();
            }
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (Exception ignored) {
            }
            Logger.error("[AntiDDoS] Loi ghi " + CONFIG_FILE + ": " + e.getMessage() + "\n");
        }
    }

    public int getMaxPacketBytes() {
        return maxPacketBytes;
    }

    public int getHandshakeTimeoutMs() {
        return handshakeTimeoutMs;
    }

    public int getIdleTimeoutMs() {
        return idleTimeoutMs;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isWhitelisted(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty()) {
            return false;
        }
        return whitelist.contains(ip);
    }

    public boolean isBanned(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty() || whitelist.contains(ip)) {
            return false;
        }
        BanEntry entry = bans.get(ip);
        if (entry == null) {
            return false;
        }
        if (entry.isExpired(System.currentTimeMillis())) {
            bans.remove(ip, entry);
            if (osFirewallBlock) {
                applyOsFirewallRuleAsync(ip, false);
            }
            return false;
        }
        return true;
    }

    private void incrementActive(String ip) {
        totalActiveConnections.incrementAndGet();
        if (!ip.isEmpty()) {
            activeByIp.computeIfAbsent(ip, k -> new AtomicInteger(0)).incrementAndGet();
        }
    }

    private boolean tryReserveGlobalConnection(int maxGlobal) {
        int effectiveMax = Math.max(1, maxGlobal);
        while (true) {
            int current = totalActiveConnections.get();
            if (current >= effectiveMax) {
                return false;
            }
            if (totalActiveConnections.compareAndSet(current, current + 1)) {
                return true;
            }
        }
    }

    /**
     * Goi NGAY SAU server.accept() truoc khi tao Session/Thread.
     */
    public boolean allowAccept(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty()) {
            ip = "unknown";
        }
        if (!enabled || whitelist.contains(ip)) {
            incrementActive(ip);
            totalAccepted.incrementAndGet();
            return true;
        }

        if (isBanned(ip)) {
            totalBlockedConnect.incrementAndGet();
            return false;
        }

        if (totalActiveConnections.get() >= maxGlobalConnections) {
            totalBlockedConnect.incrementAndGet();
            addEvent("GLOBAL_CAP", ip, "Vuot gioi han tong socket: " + maxGlobalConnections);
            return false;
        }

        long now = System.currentTimeMillis();
        long windowMs = connectWindowSec * 1000L;
        if (connectWindows.size() >= MAX_CONNECT_WINDOW_ENTRIES && !connectWindows.containsKey(ip)) {
            evictRateMap(connectWindows, now - Math.max(connectWindowSec, 60) * 1000L, MAX_CONNECT_WINDOW_ENTRIES);
        }
        RateWindow cw = connectWindows.computeIfAbsent(ip, k -> new RateWindow(now));
        int connectCount;
        synchronized (cw) {
            if (now - cw.windowStartMs >= windowMs) {
                cw.windowStartMs = now;
                cw.count = 0;
            }
            cw.count++;
            connectCount = cw.count;
        }

        if (connectCount > maxConnectsPerWindow) {
            totalBlockedConnect.incrementAndGet();
            totalAutoBans.incrementAndGet();
            banIp(ip, autoBanMinutes, "Connect flood (" + connectCount + "/" + connectWindowSec + "s)");
            return false;
        }

        int effectiveMax = Math.max(1, maxPerIp);
        boolean[] reserved = new boolean[1];
        activeByIp.compute(ip, (k, counter) -> {
            if (counter == null) {
                counter = new AtomicInteger(0);
            }
            if (counter.get() >= effectiveMax) {
                reserved[0] = false;
                return counter;
            }
            counter.incrementAndGet();
            reserved[0] = true;
            return counter;
        });
        if (!reserved[0]) {
            totalBlockedConnect.incrementAndGet();
            addEvent("MAX_PER_IP", ip, "Vuot " + effectiveMax + " ket noi dong thoi");
            return false;
        }

        if (!tryReserveGlobalConnection(maxGlobalConnections)) {
            activeByIp.computeIfPresent(ip, (k, counter) -> {
                int left = counter.decrementAndGet();
                return left <= 0 ? null : counter;
            });
            totalBlockedConnect.incrementAndGet();
            addEvent("GLOBAL_CAP", ip, "Vuot gioi han tong socket: " + maxGlobalConnections);
            return false;
        }
        totalAccepted.incrementAndGet();
        cleanupPeriodicMapsIfNeeded(now);
        return true;
    }

    public void onConnectionClosed(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty()) {
            ip = "unknown";
        }
        int total = totalActiveConnections.decrementAndGet();
        if (total < 0) {
            totalActiveConnections.set(0);
        }
        activeByIp.computeIfPresent(ip, (k, counter) -> {
            int left = counter.decrementAndGet();
            return left <= 0 ? null : counter;
        });
    }

    /**
     * Kiem tra toc do goi tin moi giay theo IP.
     * Co co che strike (3 giay vuot nguong trong 10s) de tranh kick oan nguoi choi binh thuong.
     */
    public boolean allowPacket(String rawIp, byte cmd) {
        if (!enabled) {
            return true;
        }
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty() || whitelist.contains(ip)) {
            return true;
        }
        if (isBanned(ip)) {
            totalBlockedPacket.incrementAndGet();
            return false;
        }

        long now = System.currentTimeMillis();
        cleanupPeriodicMapsIfNeeded(now);
        if (packetWindows.size() >= MAX_PACKET_WINDOW_ENTRIES && !packetWindows.containsKey(ip)) {
            evictRateMap(packetWindows, now - 30_000L, MAX_PACKET_WINDOW_ENTRIES);
        }
        RateWindow pw = packetWindows.computeIfAbsent(ip, k -> new RateWindow(now));
        int count;
        long packetWindowStartMs;
        synchronized (pw) {
            if (now - pw.windowStartMs >= 1000L) {
                pw.windowStartMs = now;
                pw.count = 0;
            }
            pw.count++;
            count = pw.count;
            packetWindowStartMs = pw.windowStartMs;
        }

        if (count > maxPacketsPerSec) {
            totalBlockedPacket.incrementAndGet();
            if (packetStrikes.size() >= MAX_PACKET_STRIKE_ENTRIES && !packetStrikes.containsKey(ip)) {
                evictStrikeMap(packetStrikes, now - 60_000L, MAX_PACKET_STRIKE_ENTRIES);
            }
            StrikeWindow sw = packetStrikes.computeIfAbsent(ip, k -> new StrikeWindow(now));
            int strikes;
            boolean newStrikeThisSec;
            synchronized (sw) {
                newStrikeThisSec = (sw.lastStrikeWindowStartMs != packetWindowStartMs);
                if (newStrikeThisSec) {
                    if (now - sw.windowStartMs >= 10000L) {
                        sw.windowStartMs = now;
                        sw.strikes = 0;
                    }
                    sw.strikes++;
                    sw.lastStrikeWindowStartMs = packetWindowStartMs;
                }
                strikes = sw.strikes;
            }
            if (newStrikeThisSec) {
                if (strikes >= PACKET_STRIKE_THRESHOLD) {
                    totalAutoBans.incrementAndGet();
                    banIp(ip, autoBanMinutes, "Packet flood (" + count + " msg/s, cmd=" + cmd + ")");
                } else {
                    addEvent("PACKET_LIMIT", ip, count + " msg/s (strike " + strikes + "/" + PACKET_STRIKE_THRESHOLD + ")");
                }
            }
            return false;
        }
        return true;
    }

    public void recordMalformedPacket(String rawIp, String reason) {
        if (!enabled) {
            return;
        }
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty() || whitelist.contains(ip)) {
            return;
        }
        totalMalformedPacket.incrementAndGet();
        long now = System.currentTimeMillis();
        if (malformedStrikes.size() >= MAX_MALFORMED_STRIKE_ENTRIES && !malformedStrikes.containsKey(ip)) {
            evictStrikeMap(malformedStrikes, now - 120_000L, MAX_MALFORMED_STRIKE_ENTRIES);
        }
        StrikeWindow sw = malformedStrikes.computeIfAbsent(ip, k -> new StrikeWindow(now));
        int strikes;
        synchronized (sw) {
            if (now - sw.windowStartMs >= 30000L) {
                sw.windowStartMs = now;
                sw.strikes = 0;
            }
            sw.strikes++;
            strikes = sw.strikes;
        }
        addEvent("MALFORMED", ip, reason + " (strike " + strikes + "/" + MALFORMED_STRIKE_THRESHOLD + ")");
        if (strikes >= MALFORMED_STRIKE_THRESHOLD) {
            totalAutoBans.incrementAndGet();
            banIp(ip, autoBanMinutes, "Malformed packets: " + reason);
        }
    }

    public boolean banIp(String rawIp, int minutes, String reason) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty() || whitelist.contains(ip)) {
            return false;
        }
        boolean permanent = minutes <= 0;
        long now = System.currentTimeMillis();
        long expiresAt = permanent ? 0L : (now + minutes * 60_000L);
        String cleanReason = (reason == null || reason.trim().isEmpty()) ? "Manual ban" : reason.trim();
        bans.put(ip, new BanEntry(ip, cleanReason, now, expiresAt, permanent));
        addEvent(permanent ? "BAN_PERM" : "BAN_TEMP", ip,
                cleanReason + (permanent ? " (vinh vien)" : " (" + minutes + " phut)"));

        if (permanent) {
            saveConfig();
        }
        if (osFirewallBlock) {
            applyOsFirewallRuleAsync(ip, true);
        }
        disconnectSessionsByIp(ip);
        return true;
    }

    public boolean unbanIp(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty()) {
            return false;
        }
        BanEntry removed = bans.remove(ip);
        packetStrikes.remove(ip);
        malformedStrikes.remove(ip);
        connectWindows.remove(ip);
        packetWindows.remove(ip);
        if (removed != null) {
            addEvent("UNBAN", ip, "Da go ban");
            if (removed.permanent) {
                saveConfig();
            }
        }
        if (osFirewallBlock || removed != null) {
            applyOsFirewallRuleAsync(ip, false);
        }
        return removed != null;
    }

    public int clearTempBans() {
        int count = 0;
        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, BanEntry> e : bans.entrySet()) {
            if (!e.getValue().permanent) {
                toRemove.add(e.getKey());
            }
        }
        for (String ip : toRemove) {
            if (bans.remove(ip) != null) {
                count++;
                packetStrikes.remove(ip);
                malformedStrikes.remove(ip);
                connectWindows.remove(ip);
                packetWindows.remove(ip);
                if (osFirewallBlock) {
                    applyOsFirewallRuleAsync(ip, false);
                }
            }
        }
        if (count > 0) {
            addEvent("CLEAR_BANS", "-", "Da xoa " + count + " ban tam");
        }
        return count;
    }

    public int clearAllBans() {
        int count = 0;
        boolean removedPermanent = false;
        List<String> toRemove = new ArrayList<>(bans.keySet());
        for (String ip : toRemove) {
            BanEntry removed = bans.remove(ip);
            if (removed != null) {
                count++;
                if (removed.permanent) {
                    removedPermanent = true;
                }
                packetStrikes.remove(ip);
                malformedStrikes.remove(ip);
                connectWindows.remove(ip);
                packetWindows.remove(ip);
                if (osFirewallBlock) {
                    applyOsFirewallRuleAsync(ip, false);
                }
            }
        }
        if (removedPermanent) {
            saveConfig();
        }
        if (count > 0) {
            addEvent("CLEAR_ALL_BANS", "-", "Da xoa tat ca " + count + " IP bi ban (ke ca vinh vien)");
        }
        return count;
    }

    public boolean addWhitelist(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty()) {
            return false;
        }
        boolean added = whitelist.add(ip);
        bans.remove(ip);
        if (osFirewallBlock) {
            applyOsFirewallRuleAsync(ip, false);
        }
        addEvent("WHITELIST_ADD", ip, "Da them vao whitelist");
        saveConfig();
        return added || whitelist.contains(ip);
    }

    public boolean removeWhitelist(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip.isEmpty() || "127.0.0.1".equals(ip) || "::1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
            return false;
        }
        boolean removed = whitelist.remove(ip);
        if (removed) {
            addEvent("WHITELIST_DEL", ip, "Da xoa khoi whitelist");
            saveConfig();
        }
        return removed;
    }

    public synchronized void updateConfig(JsonObject in) {
        if (in == null) {
            return;
        }
        if (in.has("enabled")) {
            enabled = getJsonBool(in, "enabled", enabled);
        }
        if (in.has("max_per_ip")) {
            maxPerIp = clamp(getJsonInt(in, "max_per_ip", maxPerIp), 1, 500);
            Manager.MAX_PER_IP = maxPerIp;
        }
        if (in.has("max_global_connections")) {
            maxGlobalConnections = clamp(getJsonInt(in, "max_global_connections", maxGlobalConnections), 20, 50000);
        }
        if (in.has("connect_window_sec")) {
            connectWindowSec = clamp(getJsonInt(in, "connect_window_sec", connectWindowSec), 1, 300);
        }
        if (in.has("max_connects_per_window")) {
            maxConnectsPerWindow = clamp(getJsonInt(in, "max_connects_per_window", maxConnectsPerWindow), 2, 5000);
        }
        if (in.has("max_packets_per_sec")) {
            maxPacketsPerSec = clamp(getJsonInt(in, "max_packets_per_sec", maxPacketsPerSec), 10, 5000);
        }
        if (in.has("max_packet_bytes")) {
            maxPacketBytes = clamp(getJsonInt(in, "max_packet_bytes", maxPacketBytes), 1024, 131072);
        }
        if (in.has("handshake_timeout_ms")) {
            handshakeTimeoutMs = clamp(getJsonInt(in, "handshake_timeout_ms", handshakeTimeoutMs), 3000, 120000);
        }
        if (in.has("idle_timeout_ms")) {
            idleTimeoutMs = clamp(getJsonInt(in, "idle_timeout_ms", idleTimeoutMs), 30000, 1800000);
        }
        if (in.has("auto_ban_minutes")) {
            autoBanMinutes = clamp(getJsonInt(in, "auto_ban_minutes", autoBanMinutes), 1, 1440);
        }
        if (in.has("os_firewall_block")) {
            osFirewallBlock = getJsonBool(in, "os_firewall_block", osFirewallBlock);
        }
        addEvent("CONFIG", "-", "Cap nhat cau hinh (enabled=" + enabled + ", maxPerIp=" + maxPerIp
                + ", connWin=" + maxConnectsPerWindow + "/" + connectWindowSec + "s, pkt/s=" + maxPacketsPerSec + ")");
        saveConfig();
    }

    public JsonObject toStatusJson() {
        long now = System.currentTimeMillis();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // Purge expired bans
        for (Map.Entry<String, BanEntry> e : bans.entrySet()) {
            if (e.getValue().isExpired(now)) {
                bans.remove(e.getKey(), e.getValue());
            }
        }

        JsonObject cfg = new JsonObject();
        cfg.addProperty("enabled", enabled);
        cfg.addProperty("max_per_ip", maxPerIp);
        cfg.addProperty("max_global_connections", maxGlobalConnections);
        cfg.addProperty("connect_window_sec", connectWindowSec);
        cfg.addProperty("max_connects_per_window", maxConnectsPerWindow);
        cfg.addProperty("max_packets_per_sec", maxPacketsPerSec);
        cfg.addProperty("max_packet_bytes", maxPacketBytes);
        cfg.addProperty("handshake_timeout_ms", handshakeTimeoutMs);
        cfg.addProperty("idle_timeout_ms", idleTimeoutMs);
        cfg.addProperty("auto_ban_minutes", autoBanMinutes);
        cfg.addProperty("os_firewall_block", osFirewallBlock);

        JsonObject stats = new JsonObject();
        stats.addProperty("active_connections", totalActiveConnections.get());
        stats.addProperty("unique_ips", activeByIp.size());
        stats.addProperty("total_accepted", totalAccepted.get());
        stats.addProperty("blocked_connects", totalBlockedConnect.get());
        stats.addProperty("blocked_packets", totalBlockedPacket.get());
        stats.addProperty("malformed_packets", totalMalformedPacket.get());
        stats.addProperty("auto_bans", totalAutoBans.get());
        stats.addProperty("active_bans_count", bans.size());
        stats.addProperty("whitelist_count", whitelist.size());

        JsonArray bansArr = new JsonArray();
        List<BanEntry> sortedBans = new ArrayList<>(bans.values());
        sortedBans.sort(Comparator.comparingLong((BanEntry b) -> b.bannedAtMs).reversed());
        for (BanEntry b : sortedBans) {
            JsonObject obj = new JsonObject();
            obj.addProperty("ip", b.ip);
            obj.addProperty("reason", b.reason);
            obj.addProperty("permanent", b.permanent);
            obj.addProperty("banned_at", fmt.format(new Date(b.bannedAtMs)));
            obj.addProperty("expires_at", b.permanent ? "Vĩnh viễn" : fmt.format(new Date(b.expiresAtMs)));
            obj.addProperty("remaining_sec", b.permanent ? -1 : Math.max(0L, (b.expiresAtMs - now) / 1000L));
            bansArr.add(obj);
        }

        JsonArray wlArr = new JsonArray();
        List<String> wlSorted = new ArrayList<>(whitelist);
        Collections.sort(wlSorted);
        for (String ip : wlSorted) {
            wlArr.add(ip);
        }

        JsonArray topArr = new JsonArray();
        List<Map.Entry<String, AtomicInteger>> topList = new ArrayList<>(activeByIp.entrySet());
        topList.sort((a, b) -> Integer.compare(b.getValue().get(), a.getValue().get()));
        int cap = Math.min(20, topList.size());
        for (int i = 0; i < cap; i++) {
            Map.Entry<String, AtomicInteger> e = topList.get(i);
            int cnt = e.getValue().get();
            if (cnt <= 0) {
                continue;
            }
            JsonObject row = new JsonObject();
            row.addProperty("ip", e.getKey());
            row.addProperty("connections", cnt);
            row.addProperty("whitelisted", whitelist.contains(e.getKey()));
            topArr.add(row);
        }

        JsonArray evArr = new JsonArray();
        int evCount = 0;
        for (DdosEvent ev : recentEvents) {
            if (evCount >= 50) {
                break;
            }
            JsonObject obj = new JsonObject();
            obj.addProperty("time", fmt.format(new Date(ev.ts)));
            obj.addProperty("type", ev.type);
            obj.addProperty("ip", ev.ip);
            obj.addProperty("detail", ev.detail);
            evArr.add(obj);
            evCount++;
        }

        JsonObject res = new JsonObject();
        res.add("config", cfg);
        res.add("stats", stats);
        res.add("bans", bansArr);
        res.add("whitelist", wlArr);
        res.add("top_ips", topArr);
        res.add("recent_events", evArr);
        return res;
    }

    private void disconnectSessionsByIp(String targetIp) {
        try {
            List<ISession> list = SessionManager.gI().getSessions();
            for (ISession s : list) {
                if (s != null && s.isConnected() && targetIp.equals(normalizeIp(s.getIP()))) {
                    try {
                        s.disconnect();
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void cleanupPeriodicMapsIfNeeded(long now) {
        long prev = lastCleanupMs.get();
        if (now - prev < 5000L || !lastCleanupMs.compareAndSet(prev, now)) {
            return;
        }
        if (connectWindows.size() > 2000) {
            evictRateMap(connectWindows, now - Math.max(connectWindowSec, 60) * 1000L, MAX_CONNECT_WINDOW_ENTRIES);
        }
        if (packetWindows.size() > 2000) {
            evictRateMap(packetWindows, now - 30_000L, MAX_PACKET_WINDOW_ENTRIES);
        }
        if (packetStrikes.size() > 1000) {
            evictStrikeMap(packetStrikes, now - 60_000L, MAX_PACKET_STRIKE_ENTRIES);
        }
        if (malformedStrikes.size() > 1000) {
            evictStrikeMap(malformedStrikes, now - 120_000L, MAX_MALFORMED_STRIKE_ENTRIES);
        }
    }

    private static void evictRateMap(ConcurrentHashMap<String, RateWindow> map, long cutoff, int hardCap) {
        map.entrySet().removeIf(e -> e.getValue().windowStartMs < cutoff);
        if (map.size() < hardCap) {
            return;
        }
        int targetSize = Math.max(1, (hardCap * 3) / 4);
        List<Map.Entry<String, RateWindow>> snapshot = new ArrayList<>(map.entrySet());
        snapshot.sort(Comparator.comparingLong(e -> e.getValue().windowStartMs));
        int toRemove = snapshot.size() - targetSize;
        for (int i = 0; i < toRemove && i < snapshot.size(); i++) {
            Map.Entry<String, RateWindow> e = snapshot.get(i);
            map.remove(e.getKey(), e.getValue());
        }
    }

    private static void evictStrikeMap(ConcurrentHashMap<String, StrikeWindow> map, long cutoff, int hardCap) {
        map.entrySet().removeIf(e -> e.getValue().windowStartMs < cutoff);
        if (map.size() < hardCap) {
            return;
        }
        int targetSize = Math.max(1, (hardCap * 3) / 4);
        List<Map.Entry<String, StrikeWindow>> snapshot = new ArrayList<>(map.entrySet());
        snapshot.sort(Comparator.comparingLong(e -> e.getValue().windowStartMs));
        int toRemove = snapshot.size() - targetSize;
        for (int i = 0; i < toRemove && i < snapshot.size(); i++) {
            Map.Entry<String, StrikeWindow> e = snapshot.get(i);
            map.remove(e.getKey(), e.getValue());
        }
    }

    private void applyOsFirewallRuleAsync(String ip, boolean block) {
        if (fwExecutor == null) {
            return;
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) {
            return;
        }
        String safeIp = normalizeIp(ip);
        if (safeIp.isEmpty() || "127.0.0.1".equals(safeIp) || "::1".equals(safeIp)) {
            return;
        }
        String ruleName = "NRO_DDOS_" + safeIp.replace(':', '_');
        fwExecutor.execute(() -> {
            try {
                // Always delete existing rule with same name first
                new ProcessBuilder("netsh", "advfirewall", "firewall", "delete", "rule", "name=" + ruleName)
                        .redirectErrorStream(true).start().waitFor();
                if (block) {
                    new ProcessBuilder("netsh", "advfirewall", "firewall", "add", "rule",
                            "name=" + ruleName, "dir=in", "action=block", "remoteip=" + safeIp)
                            .redirectErrorStream(true).start().waitFor();
                }
            } catch (Exception ignored) {
            }
        });
    }

    private static String joinComma(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private static int clamp(int val, int min, int max) {
        if (val < min) return min;
        if (val > max) return max;
        return val;
    }

    private static int parseInt(String raw, int def) {
        if (raw == null || raw.trim().isEmpty()) return def;
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static boolean parseBool(String raw, boolean def) {
        if (raw == null || raw.trim().isEmpty()) return def;
        return Boolean.parseBoolean(raw.trim());
    }

    private static int getJsonInt(JsonObject o, String key, int def) {
        try {
            JsonElement el = o.get(key);
            if (el == null || el.isJsonNull()) return def;
            return el.getAsInt();
        } catch (Exception e) {
            return def;
        }
    }

    private static boolean getJsonBool(JsonObject o, String key, boolean def) {
        try {
            JsonElement el = o.get(key);
            if (el == null || el.isJsonNull()) return def;
            if (el.getAsJsonPrimitive().isBoolean()) {
                return el.getAsBoolean();
            }
            String s = el.getAsString().trim().toLowerCase();
            return "1".equals(s) || "true".equals(s) || "yes".equals(s) || "on".equals(s);
        } catch (Exception e) {
            return def;
        }
    }
}
