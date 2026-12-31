package utils;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author By beardev
 * 
 */

public class FileIO {

    private static final long MAX_CACHE_BYTES = 128L * 1024L * 1024L;
    private static final int MAX_SINGLE_FILE_BYTES = 4 * 1024 * 1024;
    private static final Object CACHE_LOCK = new Object();
    private static final Map<String, byte[]> READ_CACHE = new LinkedHashMap<>(2048, 0.75f, true);
    private static long currentCacheBytes = 0L;

    public static byte[] readFile(String url) {
        try {
            return Files.readAllBytes(Paths.get(url));
        } catch (IOException e) {
            Logger.error("FileIO.readFile failed for " + url + ": " + e.getMessage() + "\n");
        }
        return null;
    }

    public static byte[] readFileCached(String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }
        String key = url.replace('\\', '/');
        synchronized (CACHE_LOCK) {
            byte[] hit = READ_CACHE.get(key);
            if (hit != null) {
                return hit;
            }
        }
        byte[] bytes = readFile(url);
        if (bytes != null && bytes.length <= MAX_SINGLE_FILE_BYTES) {
            synchronized (CACHE_LOCK) {
                byte[] prev = READ_CACHE.put(key, bytes);
                if (prev != null) {
                    currentCacheBytes -= prev.length;
                }
                currentCacheBytes += bytes.length;
                if (currentCacheBytes > MAX_CACHE_BYTES) {
                    Iterator<Map.Entry<String, byte[]>> it = READ_CACHE.entrySet().iterator();
                    while (it.hasNext() && currentCacheBytes > MAX_CACHE_BYTES) {
                        Map.Entry<String, byte[]> oldest = it.next();
                        currentCacheBytes -= oldest.getValue().length;
                        it.remove();
                    }
                }
            }
        }
        return bytes;
    }

    public static void invalidateCache(String url) {
        if (url == null || url.isEmpty()) {
            return;
        }
        String key = url.replace('\\', '/');
        synchronized (CACHE_LOCK) {
            byte[] removed = READ_CACHE.remove(key);
            if (removed != null) {
                currentCacheBytes -= removed.length;
            }
        }
    }

    public static void clearReadCache() {
        synchronized (CACHE_LOCK) {
            READ_CACHE.clear();
            currentCacheBytes = 0L;
        }
    }

    public static ByteArrayOutputStream loadFile(String url) {
        try (FileInputStream openFileInput = new FileInputStream(url)) {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[1024];
            int read;
            while ((read = openFileInput.read(bArr)) != -1) {
                byteArrayOutputStream.write(bArr, 0, read);
            }
            byteArrayOutputStream.flush();
            return byteArrayOutputStream;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void writeFile(String url, byte[] ab) {
        if (url == null || ab == null) {
            return;
        }
        Path tmp = null;
        try {
            File f = new File(url);
            File parentDir = f.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }
            Path target = f.toPath();
            Path dir = parentDir != null ? parentDir.toPath() : Paths.get(".");
            tmp = Files.createTempFile(dir, ".tmp_", ".part");
            Files.write(tmp, ab);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            tmp = null;
            invalidateCache(url);
        } catch (IOException e) {
            Logger.error("FileIO.writeFile failed for " + url + ": " + e.getMessage() + "\n");
        } finally {
            if (tmp != null) {
                try {
                    Files.deleteIfExists(tmp);
                } catch (IOException ignored) {
                }
            }
        }
    }

    public static void writeFile(String url, String content) {
        if (url == null || content == null) {
            return;
        }
        writeFile(url, content.getBytes(StandardCharsets.UTF_8));
    }

    public static List<File> getFiles(String folderPath) {
        List<File> fileList = new ArrayList<>();
        File folder = new File(folderPath);

        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();

            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        fileList.add(file);
                    }
                }
            }
        }

        return fileList;
    }
}
