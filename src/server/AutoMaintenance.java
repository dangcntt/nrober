package server;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import services.Service;
import utils.Logger;

/**
 *
 * @author By beardev
 *
 */

public class AutoMaintenance extends Thread {

    private static final Duration MAINTENANCE_WINDOW = Duration.ofMinutes(5);

    public static volatile boolean AutoMaintenance = false;
    public static final int hours = 4;
    public static final int mins = 30;
    private static AutoMaintenance instance;
    public static volatile boolean isRunning;
    private long lastAnnouncementTime = 0;
    private boolean hasResetAfterMaintenance = true;
    private LocalDate lastTriggeredDate = null;

    public static synchronized AutoMaintenance gI() {
        if (instance == null) {
            instance = new AutoMaintenance();
        }
        return instance;
    }

    @Override
    public void run() {
        boolean hasAnnounced = false;
        long announceStartTime = 0L;
        long activeWindowEndMs = 0L;
        LocalDate activeWindowDate = null;

        while (!Thread.currentThread().isInterrupted()) {
            try {
                long nowMs = System.currentTimeMillis();
                if (AutoMaintenance && !PanelQuanLy.MAINTENANCE_SCHEDULE_ENABLED) {
                    ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
                    ZonedDateTime nowZdt = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMs), zone);
                    LocalDate today = nowZdt.toLocalDate();
                    ZonedDateTime windowStartZdt = today.atTime(LocalTime.of(hours, mins)).atZone(zone);
                    ZonedDateTime windowEndZdt = windowStartZdt.plus(MAINTENANCE_WINDOW);
                    long windowStartMs = windowStartZdt.toInstant().toEpochMilli();
                    long windowEndMs = windowEndZdt.toInstant().toEpochMilli();

                    boolean alreadyTriggeredToday = lastTriggeredDate != null && lastTriggeredDate.equals(today);

                    // Nếu thời gian nằm trong khoảng bảo trì [start, start + 5 phút) (dùng epoch để không wrap qua 00:00)
                    if (!hasAnnounced && !alreadyTriggeredToday && nowMs >= windowStartMs && nowMs < windowEndMs) {
                        announceStartTime = nowMs;
                        activeWindowEndMs = windowEndMs;
                        activeWindowDate = today;
                        hasAnnounced = true;
                        hasResetAfterMaintenance = false;
                        Logger.log(Logger.GREEN, "Bắt đầu đếm ngược bảo trì (5 phút)");
                    }

                    if (hasAnnounced) {
                        long elapsed = Math.max(0L, nowMs - announceStartTime);
                        long totalWait = MAINTENANCE_WINDOW.toMillis();
                        long remainingMs = Math.max(0L, totalWait - elapsed);

                        long remainingSeconds = remainingMs / 1000;
                        long minutesLeft = remainingSeconds / 60;
                        long secondsLeft = remainingSeconds % 60;

                        if (lastAnnouncementTime == 0 || nowMs - lastAnnouncementTime >= 15_000) {
                            Service.gI().sendThongBaoAllPlayer(
                                    String.format("Máy chủ sẽ bảo trì trong %d phút %d giây nữa. Vui lòng thoát game để tránh mất dữ liệu.",
                                            minutesLeft, secondsLeft));
                            Logger.log(Logger.GREEN, "Thông báo bảo trì tự động đã gửi.");
                            lastAnnouncementTime = nowMs;
                        }

                        if (elapsed >= totalWait) {
                            if (!Maintenance.isRunning && !isRunning) {
                                Logger.log(Logger.GREEN, "Đang tiến hành quá trình bảo trì tự động...");
                                isRunning = true;
                                AutoMaintenance = false;
                                lastTriggeredDate = activeWindowDate != null ? activeWindowDate : today;
                                hasAnnounced = false;
                                activeWindowEndMs = nowMs;
                                Maintenance.gI().startCountdown();
                            }
                        }
                    }
                }

                // Reset sau bảo trì (đặt ngoài if (AutoMaintenance) để không bị bỏ qua khi đã tắt cờ)
                if (!hasResetAfterMaintenance && activeWindowEndMs > 0L && nowMs >= activeWindowEndMs && !Maintenance.isRunning) {
                    hasAnnounced = false;
                    lastAnnouncementTime = 0;
                    isRunning = false;
                    activeWindowEndMs = 0L;
                    activeWindowDate = null;
                    hasResetAfterMaintenance = true;
                    Logger.log(Logger.GREEN, "Reset AutoMaintenance sau thời gian bảo trì.\n");
                }

                Thread.sleep(1000); // Check mỗi giây
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}
