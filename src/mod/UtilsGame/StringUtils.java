package mod.UtilsGame;

import mod.UtilsGame.CollectionsLib.ArrayList;

public class StringUtils {

    public static int indexOf(String str, String search) {
        return indexOf(str, search, 0);
    }

    public static int indexOf(String str, String search, int fromIndex) {
        if (str == null || search == null) {
            return -1;
        }

        if (search.length() == 0) {
            return fromIndex;
        }

        if (fromIndex < 0) {
            fromIndex = 0;
        }

        if (fromIndex >= str.length()) {
            return -1;
        }

        int maxIndex = str.length() - search.length();
        for (int i = fromIndex; i <= maxIndex; i++) {
            boolean match = true;
            for (int j = 0; j < search.length(); j++) {
                if (str.charAt(i + j) != search.charAt(j)) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return i;
            }
        }

        return -1;
    }

    public static int indexOf(String str, char ch) {
        return indexOf(str, ch, 0);
    }

    public static int indexOf(String str, char ch, int fromIndex) {
        if (str == null) {
            return -1;
        }

        if (fromIndex < 0) {
            fromIndex = 0;
        }

        if (fromIndex >= str.length()) {
            return -1;
        }

        for (int i = fromIndex; i < str.length(); i++) {
            if (str.charAt(i) == ch) {
                return i;
            }
        }

        return -1;
    }

    public static boolean isEmpty(String str) {
        return str == null || str.length() == 0;
    }

    public static boolean contains(String str, String search) {
        if (str == null || search == null) {
            return false;
        }
        return indexOf(str, search) != -1;
    }

    public static String concat(String[] parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    public static ArrayList splitToList(String str, char delimiter) {
        ArrayList result = new ArrayList();

        if (isEmpty(str)) {
            return result;
        }

        int start = 0;
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == delimiter) {
                result.add(str.substring(start, i));
                start = i + 1;
            }
        }
        result.add(str.substring(start));

        return result;
    }

    public static String[] split(String str, char delimiter) {
        if (isEmpty(str)) {
            return new String[0];
        }

        int count = 1;
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == delimiter) {
                count++;
            }
        }

        String[] result = new String[count];
        int start = 0;
        int index = 0;

        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == delimiter) {
                result[index++] = str.substring(start, i);
                start = i + 1;
            }
        }
        result[index] = str.substring(start);

        return result;
    }

    public static String replaceAll(String str, String oldStr, String newStr) {
        if (str == null || oldStr == null || newStr == null) {
            return str;
        }

        if (oldStr.length() == 0) {
            return str;
        }

        StringBuilder sb = new StringBuilder();
        int pos = 0;
        int index = indexOf(str, oldStr, pos);

        while (index >= 0) {
            sb.append(str.substring(pos, index));
            sb.append(newStr);
            pos = index + oldStr.length();
            index = indexOf(str, oldStr, pos);
        }
        sb.append(str.substring(pos));

        return sb.toString();
    }

    public static String formatNumberWithCommas(long number) {
        if (number < 0) {
            return "-" + formatNumberWithCommas(-number);
        }

        if (number < 1000) {
            return String.valueOf(number);
        }

        String numStr = String.valueOf(number);
        StringBuilder result = new StringBuilder();
        int len = numStr.length();
        int count = 0;

        for (int i = len - 1; i >= 0; i--) {
            if (count > 0 && count % 3 == 0) {
                result.insert(0, ",");
            }
            result.insert(0, String.valueOf(numStr.charAt(i)));
            count++;
        }

        return result.toString();
    }

    public static String padLeft(long number, int width) {
        String str = String.valueOf(number);
        while (str.length() < width) {
            str = "0" + str;
        }
        return str;
    }

    public static String formatTime(long hours, long minutes) {
        return padLeft(hours, 2) + ":" + padLeft(minutes, 2);
    }

    public static String trim(String str) {
        if (str == null) {
            return null;
        }
        return str.trim();
    }

    public static String toLowerCase(String str) {
        if (str == null) {
            return null;
        }
        return str.toLowerCase();
    }

    public static String toUpperCase(String str) {
        if (str == null) {
            return null;
        }
        return str.toUpperCase();
    }

    public static boolean equals(String str1, String str2) {
        if (str1 == null && str2 == null) {
            return true;
        }
        if (str1 == null || str2 == null) {
            return false;
        }
        return str1.equals(str2);
    }

    public static boolean equalsIgnoreCase(String str1, String str2) {
        if (str1 == null && str2 == null) {
            return true;
        }
        if (str1 == null || str2 == null) {
            return false;
        }
        return str1.toLowerCase().equals(str2.toLowerCase());
    }

    public static boolean startsWith(String str, String prefix) {
        if (str == null || prefix == null) {
            return false;
        }
        if (prefix.length() > str.length()) {
            return false;
        }
        return str.substring(0, prefix.length()).equals(prefix);
    }

    public static boolean endsWith(String str, String suffix) {
        if (str == null || suffix == null) {
            return false;
        }
        if (suffix.length() > str.length()) {
            return false;
        }
        return str.substring(str.length() - suffix.length()).equals(suffix);
    }

    public static String substring(String str, int start, int end) {
        if (str == null) {
            return null;
        }
        if (start < 0) {
            start = 0;
        }
        if (end > str.length()) {
            end = str.length();
        }
        if (start > end) {
            return "";
        }
        return str.substring(start, end);
    }

    public static String join(String[] parts, String delimiter) {
        if (parts == null || parts.length == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(delimiter);
            }
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    public static String repeat(String str, int count) {
        if (str == null || count <= 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(str);
        }
        return sb.toString();
    }

    public static String reverse(String str) {
        if (str == null) {
            return null;
        }

        StringBuilder sb = new StringBuilder(str);
        return sb.reverse().toString();
    }
}