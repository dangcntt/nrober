package server;

import utils.Logger;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bộ nhắc lịch hoạt động cố định theo múi giờ Việt Nam (Asia/Ho_Chi_Minh).
 * Chạy nhẹ mỗi 30 giây trên 1 daemon thread, mỗi mốc chỉ báo đúng 1 lần/ngày.
 */
public final class ActivityBroadcastScheduler {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Map<String, String> SCHEDULE = new LinkedHashMap<>();

    static {
        SCHEDULE.put("11:55", "[Lịch Hoạt Động] Còn 5 phút nữa (12h00) mở Đại chiến Ma Bư! Mau tập trung chuẩn bị tham chiến.");
        SCHEDULE.put("12:00", "[Lịch Hoạt Động] Đại chiến Ma Bư 12h đã chính thức MỞ! Hãy đến gặp Tapion/Babidi tham gia ngay.");
        SCHEDULE.put("13:55", "[Lịch Hoạt Động] Còn 5 phút nữa (14h00) mở Đại chiến Ma Bư chiều!");
        SCHEDULE.put("14:00", "[Lịch Hoạt Động] Đại chiến Ma Bư 14h đã chính thức MỞ! Vào săn Ma Bư nhận thưởng lớn.");
        SCHEDULE.put("19:55", "[Lịch Hoạt Động] Còn 5 phút nữa (20h00) mở Ngọc Rồng Sao Đen! Tập trung tại Trạm Tàu Vũ Trụ.");
        SCHEDULE.put("20:00", "[Lịch Hoạt Động] Ngọc Rồng Sao Đen đã chính thức MỞ (20h00 - 21h00)! Tranh đoạt sao đen cùng bang hội ngay.");
        SCHEDULE.put("20:55", "[Lịch Hoạt Động] Còn 5 phút nữa kết thúc Ngọc Rồng Sao Đen (21h00)! Giữ vững ngọc đến phút cuối.");
    }

    private static final ActivityBroadcastScheduler INSTANCE = new ActivityBroadcastScheduler();

    private final AtomicBoolean started = new AtomicBoolean(false);
    private final Set<String> firedToday = new HashSet<>();
    private LocalDate currentDay = LocalDate.now(VN_ZONE);
    private ScheduledExecutorService scheduler;

    private ActivityBroadcastScheduler() {
    }

    public static ActivityBroadcastScheduler gI() {
        return INSTANCE;
    }

    public void start() {
        if (!started.compareAndSet(false, true)) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "activity-broadcast-sched");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::tick, 15, 30, TimeUnit.SECONDS);
        Logger.success("[ActivityBroadcastScheduler] Đã bật nhắc lịch hoạt động (12h, 14h, 20h VN).\n");
    }

    private synchronized void tick() {
        try {
            if (Maintenance.isRunning) {
                return;
            }
            ZonedDateTime now = ZonedDateTime.now(VN_ZONE);
            LocalDate today = now.toLocalDate();
            if (!today.equals(currentDay)) {
                currentDay = today;
                firedToday.clear();
            }
            String hhmm = String.format("%02d:%02d", now.getHour(), now.getMinute());
            String msg = SCHEDULE.get(hhmm);
            if (msg == null) {
                return;
            }
            String key = today + "|" + hhmm;
            if (!firedToday.add(key)) {
                return;
            }
            ServerNotify.gI().notify(msg);
        } catch (Exception e) {
            Logger.error("[ActivityBroadcastScheduler] tick error: " + e.getMessage() + "\n");
        }
    }
}
