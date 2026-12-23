package event;

import event_list.TopUp;
import event_list.TrungThu;
import event_list.HungVuong;
import event_list.Christmas;
import event_list.Halloween;
import event_list.LunarNewYear;
import event_list.Default;
import event_list.InternationalWomensDay;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

public class EventManager {

    private static EventManager instance;

    /** File lưu trạng thái bật/tắt sự kiện, đọc lại được mỗi khi server khởi động. */
    public static final String CONFIG_FILE = "event_config.properties";

    public static boolean LUNNAR_NEW_YEAR = true;

    public static boolean INTERNATIONAL_WOMANS_DAY = true;

    public static boolean CHRISTMAS = true;

    public static boolean HALLOWEEN = true;

    public static boolean HUNG_VUONG = true;

    public static boolean TRUNG_THU = true;

    public static boolean TOP_UP = true;

    private final java.util.Set<String> initializedEvents = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static EventManager gI() {
        if (instance == null) {
            instance = new EventManager();
        }
        return instance;
    }

    public void init() {
        load();
        new Default().init();
        ensureActiveEventsInitialized();
    }

    /**
     * Khoi tao live dung 1 lan cho moi su kien dang bat (khong spawn trung Boss/NPC).
     */
    public synchronized void ensureActiveEventsInitialized() {
        if (LUNNAR_NEW_YEAR && initializedEvents.add("LUNNAR_NEW_YEAR")) {
            try {
                new LunarNewYear().init();
            } catch (Exception e) {
                initializedEvents.remove("LUNNAR_NEW_YEAR");
                e.printStackTrace();
            }
        }
        if (INTERNATIONAL_WOMANS_DAY && initializedEvents.add("INTERNATIONAL_WOMANS_DAY")) {
            try {
                new InternationalWomensDay().init();
            } catch (Exception e) {
                initializedEvents.remove("INTERNATIONAL_WOMANS_DAY");
                e.printStackTrace();
            }
        }
        if (HALLOWEEN && initializedEvents.add("HALLOWEEN")) {
            try {
                new Halloween().init();
            } catch (Exception e) {
                initializedEvents.remove("HALLOWEEN");
                e.printStackTrace();
            }
        }
        if (CHRISTMAS && initializedEvents.add("CHRISTMAS")) {
            try {
                new Christmas().init();
            } catch (Exception e) {
                initializedEvents.remove("CHRISTMAS");
                e.printStackTrace();
            }
        }
        if (HUNG_VUONG && initializedEvents.add("HUNG_VUONG")) {
            try {
                new HungVuong().init();
            } catch (Exception e) {
                initializedEvents.remove("HUNG_VUONG");
                e.printStackTrace();
            }
        }
        if (TRUNG_THU && initializedEvents.add("TRUNG_THU")) {
            try {
                new TrungThu().init();
            } catch (Exception e) {
                initializedEvents.remove("TRUNG_THU");
                e.printStackTrace();
            }
        }
        if (TOP_UP && initializedEvents.add("TOP_UP")) {
            try {
                new TopUp().init();
            } catch (Exception e) {
                initializedEvents.remove("TOP_UP");
                e.printStackTrace();
            }
        }
    }

    /** Đọc trạng thái bật/tắt sự kiện từ {@link #CONFIG_FILE} (nếu có). */
    public static synchronized void load() {
        File f = new File(CONFIG_FILE);
        if (!f.exists()) {
            return;
        }
        Properties p = new Properties();
        try (FileInputStream fis = new FileInputStream(f)) {
            p.load(fis);
            LUNNAR_NEW_YEAR = readBool(p, "LUNNAR_NEW_YEAR", LUNNAR_NEW_YEAR);
            INTERNATIONAL_WOMANS_DAY = readBool(p, "INTERNATIONAL_WOMANS_DAY", INTERNATIONAL_WOMANS_DAY);
            CHRISTMAS = readBool(p, "CHRISTMAS", CHRISTMAS);
            HALLOWEEN = readBool(p, "HALLOWEEN", HALLOWEEN);
            HUNG_VUONG = readBool(p, "HUNG_VUONG", HUNG_VUONG);
            TRUNG_THU = readBool(p, "TRUNG_THU", TRUNG_THU);
            TOP_UP = readBool(p, "TOP_UP", TOP_UP);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Ghi trạng thái bật/tắt sự kiện hiện tại xuống {@link #CONFIG_FILE}. */
    public static synchronized void save() {
        Properties p = new Properties();
        p.setProperty("LUNNAR_NEW_YEAR", String.valueOf(LUNNAR_NEW_YEAR));
        p.setProperty("INTERNATIONAL_WOMANS_DAY", String.valueOf(INTERNATIONAL_WOMANS_DAY));
        p.setProperty("CHRISTMAS", String.valueOf(CHRISTMAS));
        p.setProperty("HALLOWEEN", String.valueOf(HALLOWEEN));
        p.setProperty("HUNG_VUONG", String.valueOf(HUNG_VUONG));
        p.setProperty("TRUNG_THU", String.valueOf(TRUNG_THU));
        p.setProperty("TOP_UP", String.valueOf(TOP_UP));
        try (FileOutputStream fos = new FileOutputStream(CONFIG_FILE)) {
            p.store(fos, "Cau hinh bat/tat su kien (Event on/off config)");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean readBool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }
}
