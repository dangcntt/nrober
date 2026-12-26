package models;

public class AntiLogin {

    private static final byte MAX_WRONG = 15;
    private static final int TIME_ANTI = 900000;

    private long lastTimeLogin = -1;
    private int timeCanLogin;

    public byte wrongLogin;

    public synchronized boolean canLogin() {
        if (wrongLogin >= MAX_WRONG) {
            if (lastTimeLogin > 0 && System.currentTimeMillis() - lastTimeLogin < timeCanLogin) {
                return false;
            }
            reset();
        }
        return true;
    }

    public synchronized void wrong() {
        if (wrongLogin < Byte.MAX_VALUE) {
            wrongLogin++;
        }
        if (wrongLogin >= MAX_WRONG) {
            this.lastTimeLogin = System.currentTimeMillis();
            this.timeCanLogin = TIME_ANTI;
        }
    }

    public synchronized void reset() {
        this.wrongLogin = 0;
        this.lastTimeLogin = -1;
        this.timeCanLogin = 0;
    }

    public String getNotifyCannotLogin() {
        return "Bạn đã đăng nhập tài khoản sai quá nhiều lần. Vui lòng thử lại sau ít phút";
    }

}
