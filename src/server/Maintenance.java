package server;

import java.util.concurrent.Executors;
import services.Service;
import utils.Logger;

/**
 *
 * @author By beardev
 *
 */
public class Maintenance extends Thread {

    private static Maintenance instance;
    private volatile int timeInSeconds;
    public static volatile boolean isRunning = false;
    private volatile int time;
    private Thread activeThread;

    private Maintenance() {
    }

    public static synchronized Maintenance gI() {
        if (instance == null) {
            instance = new Maintenance();
        }
        return instance;
    }

    public synchronized void startCountdown() {
        if (!isRunning) {
            isRunning = true;
            this.timeInSeconds = 60;
            launchCountdownThread();
        }
    }

    public synchronized void start(int min) {
        if (!isRunning) {
            isRunning = true;
            this.time = Math.max(0, min);
            this.timeInSeconds = Math.max(10, min * 60);
            launchCountdownThread();
        }
    }

    public synchronized void startSeconds(int seconds) {
        if (!isRunning) {
            isRunning = true;
            this.timeInSeconds = Math.max(1, seconds);
            launchCountdownThread();
        }
    }

    private void launchCountdownThread() {
        Thread t = new Thread(this::runCountdown, "Maintenance-Countdown");
        t.setDaemon(false);
        this.activeThread = t;
        t.start();
    }

    public synchronized void startImmediately() {
        if (!isRunning) {
            isRunning = true;
            try {
                Logger.log(Logger.YELLOW, "BẮT ĐẦU BẢO TRÌ NGAY\n");
                ServerManager.gI().close();
            } finally {
                isRunning = false;
            }
        }
    }

    @Override
    public void run() {
        runCountdown();
    }

    private void runCountdown() {
        try {
            Logger.log(Logger.YELLOW, "Bắt đầu đếm ngược " + timeInSeconds + "s bảo trì");

            while (timeInSeconds > 0) {
                try {
                    sendRemainingTime();
                    Thread.sleep(1000);
                    timeInSeconds--;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    Logger.log(Logger.YELLOW, "Đếm ngược bảo trì bị gián đoạn.\n");
                    return;
                }
            }

            Logger.log(Logger.YELLOW, "BẢO TRÌ BẮT ĐẦU\n");
            ServerManager.gI().close();
        } finally {
            isRunning = false;
            synchronized (this) {
                if (this.activeThread == Thread.currentThread()) {
                    this.activeThread = null;
                }
            }
        }
    }

    private void sendRemainingTime() {
        String msg = "Hệ thống sẽ bảo trì sau " + timeInSeconds + " giây nữa. Hãy thoát game để tránh mất dữ liệu.";
        Service.gI().sendThongBaoAllPlayer(msg);
        Logger.log(Logger.YELLOW, msg);
    }
}
