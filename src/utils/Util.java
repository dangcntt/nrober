package utils;

import item.Item;
import boss.Boss_Manager.BossManager;
import java.text.NumberFormat;
import java.util.*;
import mob.Mob;
import npc.Npc;
import player.Player;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang.ArrayUtils;
import java.time.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import map.ItemMap;
import map.Zone;
import services.Service;

/**
 *
 * @author By beardev
 *
 */
public class Util {

    private static final Random rand;
    private static final TimeZone VIETNAM_TZ = TimeZone.getTimeZone(TimeUtil.VIETNAM_ZONE);
    private static final ThreadLocal<SimpleDateFormat> dateFormat = ThreadLocal.withInitial(() -> {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sdf.setTimeZone(VIETNAM_TZ);
        return sdf;
    });
    private static final ThreadLocal<SimpleDateFormat> dateFormatDay = ThreadLocal.withInitial(() -> {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        sdf.setTimeZone(VIETNAM_TZ);
        return sdf;
    });
    private static final Locale locale = new Locale("vi", "VN");
    private static final ThreadLocal<NumberFormat> num = ThreadLocal.withInitial(() -> NumberFormat.getInstance(locale));
    private static final AtomicInteger TASK_THREAD_SEQ = new AtomicInteger(1);
    private static final AtomicInteger TIMEOUT_THREAD_SEQ = new AtomicInteger(1);
    private static final ExecutorService SHARED_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "util-task-" + TASK_THREAD_SEQ.getAndIncrement());
        t.setDaemon(true);
        return t;
    });
    private static final ScheduledExecutorService SHARED_SCHEDULER = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "util-timeout-" + TIMEOUT_THREAD_SEQ.getAndIncrement());
        t.setDaemon(true);
        return t;
    });

    static {
        rand = new Random();
    }

    public static int createIdBossClone(int idPlayer) {
        return -idPlayer - 1_000_000_000;
    }

    public static boolean contains(String[] arr, String key) {
        if (arr == null) {
            return false;
        }
        for (String item : arr) {
            if (Objects.equals(item, key)) {
                return true;
            }
        }
        return false;
    }

    public static String numberToMoney(long power) {
        Locale locale = new Locale("vi", "VN");
        NumberFormat num = NumberFormat.getInstance(locale);
        num.setMaximumFractionDigits(1);
        if (power >= 1000000000) {
            return num.format((double) power / 1000000000) + " Tỷ";
        } else if (power >= 1000000) {
            return num.format((double) power / 1000000) + " Tr";
        } else if (power >= 1000) {
            return num.format((double) power / 1000) + " k";
        } else {
            return num.format(power);
        }
    }

    public static String convertSecondsToTime(long totalSeconds) {
        if (totalSeconds < 60) {
            return totalSeconds + "s trước";
        } else if (totalSeconds < 3600) {
            long minutes = totalSeconds / 60;
            return minutes + "p" + " trước";
        } else if (totalSeconds < 86400) {
            long hours = totalSeconds / 3600;
            return hours + "g" + " trước";
        } else {
            long days = totalSeconds / 86400;
            return days + "n" + " trước";
        }
    }

    public static String convertMilliseconds(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;

        return minutes + " m " + seconds + " s";
    }

    public static byte getHead(byte gender) {
        return switch (gender) {
            case 2 ->
                28;
            case 1 ->
                32;
            default ->
                64;
        };
    }

    public static String msToThang(long ms) {
        ms = ms - System.currentTimeMillis();
        if (ms < 0) {
            ms = 0;
        }
        long mm;
        long ss;
        long hh;
        long hhd;
        long dd;
        ss = (ms / 1000);
        mm = (ss / 60);
        ss = ss % 60;
        hh = (mm / 60);
        hhd = hh % 24;
        mm = mm % 60;
        dd = hh / 24;
        String ssString = String.valueOf(ss);
        String mmString = String.valueOf(mm);
        String hhString = String.valueOf(hh);
        String hhdString = String.valueOf(hhd);
        String ddString = String.valueOf(dd);
        String time;
        if (dd != 0) {
            time = ddString + " Ngày (" + hhdString + "H, " + mmString + "M, " + ssString + "s)";
        } else if (hh != 0) {
            time = " (" + hhString + "H, " + mmString + "M, " + ssString + "s)";
        } else if (mm != 0) {
            time = " (" + mmString + "M, " + ssString + "s)";
        } else if (ss != 0) {
            time = ssString + " giây";
        } else {
            time = "Hết hạn";
        }
        return time;
    }

    public static String powerToString(long power) {
        Locale locale = new Locale("vi", "VN");
        NumberFormat num = NumberFormat.getInstance(locale);
        num.setMaximumFractionDigits(1);
        if (power >= 1000000000) {
            return num.format((double) power / 1000000000) + " Tỷ";
        } else if (power >= 1000000) {
            return num.format((double) power / 1000000) + " Tr";
        } else if (power >= 1000) {
            return num.format((double) power / 1000) + " k";
        } else {
            return num.format(power);
        }
    }

    public static int getDistance(int x1, int y1, int x2, int y2) {
        return (int) Math.sqrt(Math.pow(x1 - x2, 2) + Math.pow(y1 - y2, 2));
    }

    public static int getDistance(Player pl1, Player pl2) {
        return getDistance(pl1.location.x, pl1.location.y, pl2.location.x, pl2.location.y);
    }

    public static int getDistance(Player pl, Npc npc) {
        return getDistance(pl.location.x, pl.location.y, npc.cx, npc.cy);
    }

    public static int getDistance(Player pl, Mob mob) {
        return getDistance(pl.location.x, pl.location.y, mob.location.x, mob.location.y);
    }

    public static int getDistance(Mob mob1, Mob mob2) {
        return getDistance(mob1.location.x, mob1.location.y, mob2.location.x, mob2.location.y);
    }

    public static int nextInt(int from, int to) {
        if (from > to) {
            int tmp = from;
            from = to;
            to = tmp;
        }
        if (from == to) {
            return from;
        }
        long span = (long) to - (long) from + 1L;
        if (span <= Integer.MAX_VALUE) {
            return from + rand.nextInt((int) span);
        }
        return (int) (from + rand.nextLong(span));
    }

    public static int nextInt(int max) {
        return rand.nextInt(max);
    }

    public static long nextLong(long from, long to) {
        if (from > to) {
            long tmp = from;
            from = to;
            to = tmp;
        }
        if (from == to) {
            return from;
        }
        long diff = to - from;
        if (diff >= 0 && diff < Long.MAX_VALUE) {
            return from + rand.nextLong(diff + 1L);
        }
        while (true) {
            long candidate = rand.nextLong();
            if (candidate >= from && candidate <= to) {
                return candidate;
            }
        }
    }

    public static long nextLong(long max) {
        return rand.nextLong(max);
    }

    public static int nextInt(int[] percen) {
        if (percen == null || percen.length == 0) {
            return -1;
        }
        int next = nextInt(1000);
        for (int i = 0; i < percen.length; i++) {
            if (next < percen[i]) {
                return i;
            }
            next -= percen[i];
        }
        return percen.length - 1;
    }

    public static int getOne(int n1, int n2) {
        return rand.nextInt() % 2 == 0 ? n1 : n2;
    }

    public static String replace(String text, String regex, String replacement) {
        return text.replace(regex, replacement);
    }

    public static boolean isTrue(long ratioPercentage, long totalPercentage) {
        if (totalPercentage <= 0 || ratioPercentage <= 0) {
            return false;
        }
        if (ratioPercentage >= totalPercentage) {
            return true;
        }
        return Util.nextLong(totalPercentage) < ratioPercentage;
    }

    public static boolean isTrue(float ratioPercentage, long totalPercentage) {
        if (totalPercentage <= 0 || Float.isNaN(ratioPercentage) || ratioPercentage <= 0f) {
            return false;
        }
        if (ratioPercentage >= totalPercentage) {
            return true;
        }
        return rand.nextDouble() < ((double) ratioPercentage / (double) totalPercentage);
    }

    public static boolean isTrue(long ratioPercentage, long totalPercentage, int accuracy) {
        if (totalPercentage <= 0 || accuracy <= 0 || ratioPercentage <= 0) {
            return false;
        }
        if (totalPercentage > Long.MAX_VALUE / accuracy) {
            return rand.nextDouble() < ((double) ratioPercentage / totalPercentage) / accuracy
                    && Util.nextInt(accuracy) == 0;
        }
        long bound = totalPercentage * (long) accuracy;
        return Util.nextLong(bound) < ratioPercentage && Util.nextInt(accuracy) == 0;
    }

    public static int highlightsItem(boolean highlights, int value) {
        double highlightsNumber = 1.1;
        return highlights ? (int) (value * highlightsNumber) : value;
    }

    public static boolean isTrue(float ratioPercentage, long totalPercentage, int accuracy) {
        if (totalPercentage <= 0 || accuracy <= 0 || Float.isNaN(ratioPercentage) || ratioPercentage <= 0f) {
            return false;
        }
        double chance = ((double) ratioPercentage / (double) totalPercentage) / accuracy;
        return rand.nextDouble() < chance && Util.nextInt(accuracy) == 0;
    }

    public static String tinhgio(long ms) {
        ms = ms - System.currentTimeMillis();
        if (ms < 0) {
            ms = 0;
        }
        long mm;
        long ss;
        long hh;
        ss = ms / 1000;
        mm = (long) (ss / 60);
        ss = ss % 60;
        hh = (long) (mm / 60);
        mm = mm % 60;
        String ssString = String.valueOf(ss);
        String mmString = String.valueOf(mm);
        String hhString = String.valueOf(hh);
        String time;
        if (hh != 0) {
            time = hhString + " giờ, " + mmString + " phút, " + ssString + " giây";
        } else if (mm != 0) {
            time = mmString + " phút, " + ssString + "giây";
        } else if (ss != 0) {
            time = ssString + " giây";
        } else {
            time = ssString + " giây";
        }
        return time;
    }

    public static String format(double power) {
        return num.get().format(power);
    }

    public static boolean haveSpecialCharacter(String text) {
        Pattern p = Pattern.compile("[^a-z0-9 ]", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(text);
        boolean b = m.find();
        return b || text.contains(" ");
    }

    public static boolean canDoWithTime(long lastTime, long miniTimeTarget) {
        return System.currentTimeMillis() - lastTime > miniTimeTarget;
    }

    private static final char[] SOURCE_CHARACTERS = {'À', 'Á', 'Â', 'Ã', 'È', 'É',
        'Ê', 'Ì', 'Í', 'Ò', 'Ó', 'Ô', 'Õ', 'Ù', 'Ú', 'Ý', 'à', 'á', 'â',
        'ã', 'è', 'é', 'ê', 'ì', 'í', 'ò', 'ó', 'ô', 'õ', 'ù', 'ú', 'ý',
        'Ă', 'ă', 'Đ', 'đ', 'Ĩ', 'ĩ', 'Ũ', 'ũ', 'Ơ', 'ơ', 'Ư', 'ư', 'Ạ',
        'ạ', 'Ả', 'ả', 'Ấ', 'ấ', 'Ầ', 'ầ', 'Ẩ', 'ẩ', 'Ẫ', 'ẫ', 'Ậ', 'ậ',
        'Ắ', 'ắ', 'Ằ', 'ằ', 'Ẳ', 'ẳ', 'Ẵ', 'ẵ', 'Ặ', 'ặ', 'Ẹ', 'ẹ', 'Ẻ',
        'ẻ', 'Ẽ', 'ẽ', 'Ế', 'ế', 'Ề', 'ề', 'Ể', 'ể', 'Ễ', 'ễ', 'Ệ', 'ệ',
        'Ỉ', 'ỉ', 'Ị', 'ị', 'Ọ', 'ọ', 'Ỏ', 'ỏ', 'Ố', 'ố', 'Ồ', 'ồ', 'Ổ',
        'ổ', 'Ỗ', 'ỗ', 'Ộ', 'ộ', 'Ớ', 'ớ', 'Ờ', 'ờ', 'Ở', 'ở', 'Ỡ', 'ỡ',
        'Ợ', 'ợ', 'Ụ', 'ụ', 'Ủ', 'ủ', 'Ứ', 'ứ', 'Ừ', 'ừ', 'Ử', 'ử', 'Ữ',
        'ữ', 'Ự', 'ự',};

    private static final char[] DESTINATION_CHARACTERS = {'A', 'A', 'A', 'A', 'E',
        'E', 'E', 'I', 'I', 'O', 'O', 'O', 'O', 'U', 'U', 'Y', 'a', 'a',
        'a', 'a', 'e', 'e', 'e', 'i', 'i', 'o', 'o', 'o', 'o', 'u', 'u',
        'y', 'A', 'a', 'D', 'd', 'I', 'i', 'U', 'u', 'O', 'o', 'U', 'u',
        'A', 'a', 'A', 'a', 'A', 'a', 'A', 'a', 'A', 'a', 'A', 'a', 'A',
        'a', 'A', 'a', 'A', 'a', 'A', 'a', 'A', 'a', 'A', 'a', 'E', 'e',
        'E', 'e', 'E', 'e', 'E', 'e', 'E', 'e', 'E', 'e', 'E', 'e', 'E',
        'e', 'I', 'i', 'I', 'i', 'O', 'o', 'O', 'o', 'O', 'o', 'O', 'o',
        'O', 'o', 'O', 'o', 'O', 'o', 'O', 'o', 'O', 'o', 'O', 'o', 'O',
        'o', 'O', 'o', 'U', 'u', 'U', 'u', 'U', 'u', 'U', 'u', 'U', 'u',
        'U', 'u', 'U', 'u',};

    public static char removeAccent(char ch) {
        int index = Arrays.binarySearch(SOURCE_CHARACTERS, ch);
        if (index >= 0) {
            ch = DESTINATION_CHARACTERS[index];
        }
        return ch;
    }

    public static String removeAccent(String str) {
        StringBuilder sb = new StringBuilder(str);
        for (int i = 0; i < sb.length(); i++) {
            sb.setCharAt(i, removeAccent(sb.charAt(i)));
        }
        return sb.toString();
    }

    public static Object[] addArray(Object[]... arrays) {
        if (arrays == null || arrays.length == 0) {
            return null;
        }
        if (arrays.length == 1) {
            return arrays[0];
        }
        Object[] arr0 = arrays[0];
        for (int i = 1; i < arrays.length; i++) {
            arr0 = ArrayUtils.addAll(arr0, arrays[i]);
        }
        return arr0;
    }

    public static int randomBossId() {
        int bossId = Util.nextInt(-1000000, -100000);
        while (BossManager.gI().getBossById(bossId) != null) {
            bossId = Util.nextInt(-1000000, -100000);
        }
        return bossId;
    }

    public static boolean isAfterMidnight(long currenttimemillis) {
        LocalDate otherDate = Instant.ofEpochMilli(currenttimemillis).atZone(TimeUtil.VIETNAM_ZONE).toLocalDate();
        LocalDate currentDate = LocalDate.now(TimeUtil.VIETNAM_ZONE);
        return currentDate.isAfter(otherDate);
    }

    public static boolean isTimeDifferenceGreaterThanNDays(long setTime, int nDays) {
        long currentTime = System.currentTimeMillis();
        long timeDifference = currentTime - setTime;
        long daysDifference = timeDifference / 86400000;
        return daysDifference >= nDays;
    }

    public static String formatNumber(long j) {
        if (j < 0) {
            return j == Long.MIN_VALUE ? "-9.223.372.036.854.775.808" : "-" + formatNumber(-j);
        }
        long j2 = (j / 1000) + 1;
        String str = "";
        int i = 0;
        while (((long) i) < j2) {
            if (j >= 1000) {
                long j3 = j % 1000;
                if (j3 == 0) {
                    StringBuilder stringBuilder = new StringBuilder();
                    stringBuilder.append(".000");
                    stringBuilder.append(str);
                    str = stringBuilder.toString();
                } else {
                    StringBuilder stringBuilder2;
                    String str2;
                    if (j3 < 10) {
                        stringBuilder2 = new StringBuilder();
                        str2 = ".00";
                    } else if (j3 < 100) {
                        stringBuilder2 = new StringBuilder();
                        str2 = ".0";
                    } else {
                        stringBuilder2 = new StringBuilder();
                        str2 = ".";
                    }
                    stringBuilder2.append(str2);
                    stringBuilder2.append(j3);
                    stringBuilder2.append(str);
                    str = stringBuilder2.toString();
                }
                j /= 1000;
                i++;
            } else {
                StringBuilder stringBuilder3 = new StringBuilder();
                stringBuilder3.append(j);
                stringBuilder3.append(str);
                return stringBuilder3.toString();
            }
        }
        return str;
    }

    public static void threadPool(Runnable task) {
        if (task == null) {
            return;
        }
        SHARED_EXECUTOR.submit(() -> {
            try {
                task.run();
            } catch (Exception e) {
                Logger.error(e + "\n");
            }
        });
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " bytes";
        } else if (bytes < 1024 * 1024) {
            return bytes / 1024 + " KB";
        } else if (bytes < 1024 * 1024 * 1024) {
            return bytes / (1024 * 1024) + " MB";
        } else {
            return bytes / (1024 * 1024 * 1024) + " GB";
        }
    }

    public static void setTimeout(Runnable runnable, int delay) {
        if (runnable == null) {
            return;
        }
        SHARED_SCHEDULER.schedule(() -> {
            try {
                runnable.run();
            } catch (Exception e) {
                Logger.error(e + "\n");
            }
        }, Math.max(0, delay), TimeUnit.MILLISECONDS);
    }

    public static String addSlashes(String input) {
        if (input == null) {
            return null;
        }
        input = input.replace("\\", "\\\\");
        input = input.replace("'", "\\'");
        input = input.replace("\"", "\\\"");
        input = input.replace("\b", "\\b");
        input = input.replace("\n", "\\n");
        input = input.replace("\r", "\\r");
        input = input.replace("\t", "\\t");

        return input;
    }

    public static boolean isNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        try {
            Long.valueOf(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static String roundToTwoDecimals(double num) {
        double roundedNumber = Math.round(num * 100.0) / 100.0;
        DecimalFormat decimalFormat = new DecimalFormat("#,##0.00");
        return decimalFormat.format(roundedNumber);
    }

    public static String dvp(long j) {
        return formatNumber(j);
    }

    public static String dvp2(double n) {
        if (n >= 1000) {
            String[] suffixes = {"", "k", "m", "b"};
            int index = 0;
            while (n >= 1000 && index < suffixes.length - 1) {
                index++;
                n /= 1000.0;
            }
            return String.format("%.2f%s", n, suffixes[index]);
        }
        return String.valueOf((int) n);
    }

    public static boolean compareDay(Date now, Date when) {
        try {
            SimpleDateFormat formatter = Util.dateFormatDay.get();
            Date date1 = formatter.parse(formatter.format(now));
            Date date2 = formatter.parse(formatter.format(when));
            return !date1.equals(date2) && !date1.before(date2);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static String mumberToBlue(long number) {
        DecimalFormat decimalFormat = new DecimalFormat("#,###");
        return decimalFormat.format(number).replace(',', '.');
    }

    public static String toDateString(Date date) {
        SimpleDateFormat formatter = Util.dateFormat.get();
        try {
            String a = formatter.format(date);
            return a;
        } catch (Exception e) {
            e.printStackTrace();
            Date now = new Date();
            return formatter.format(now);
        }
    }

    public static String mumberTo(long number) {
        DecimalFormat decimalFormat = new DecimalFormat("#,###");
        return decimalFormat.format(number).replace(',', '.');
    }

    public static String numberFormat(long number) {
        DecimalFormat decimalFormat = new DecimalFormat("#,###");
        return decimalFormat.format(number).replace(',', '.');
    }

    public static ItemMap spl(Zone zone, int tempId, int quantity, int x, int y, long playerId) {
        ItemMap it = new ItemMap(zone, tempId, quantity, x, y, playerId);
        int spl = 441;
        int spl1 = 442;
        int spl2 = 443;
        int spl3 = 444;
        int spl4 = 445;
        int spl5 = 446;
        int spl6 = 447;
        if (spl == tempId) {
            it.options.add(new Item.ItemOption(95, 5));
        }
        if (spl1 == tempId) {
            it.options.add(new Item.ItemOption(96, 5));
        }
        if (spl2 == tempId) {
            it.options.add(new Item.ItemOption(97, 5));
        }
        if (spl3 == tempId) {
            it.options.add(new Item.ItemOption(99, 3));
        }
        if (spl4 == tempId) {
            it.options.add(new Item.ItemOption(98, 3));
        }
        if (spl5 == tempId) {
            it.options.add(new Item.ItemOption(100, 5));
        }
        if (spl6 == tempId) {
            it.options.add(new Item.ItemOption(101, 5));
        }
        return it;
    }

    public static boolean isSameDay(long time1, long time2) {
        LocalDate d1 = Instant.ofEpochMilli(time1).atZone(TimeUtil.VIETNAM_ZONE).toLocalDate();
        LocalDate d2 = Instant.ofEpochMilli(time2).atZone(TimeUtil.VIETNAM_ZONE).toLocalDate();
        return d1.equals(d2);
    }

}
