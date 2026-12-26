package utils;

import java.io.IOException;

/**
 *
 * @author By beardev
 * 
 */

public class FileRunner {

    private static final String FORBIDDEN_CHARS = "&|;><\n\r\"";

    public static void runBatchFile(String batchFilePath) throws IOException {
        if (batchFilePath == null || batchFilePath.isBlank()) {
            throw new IllegalArgumentException("batchFilePath must not be null or blank");
        }
        for (int i = 0; i < batchFilePath.length(); i++) {
            if (FORBIDDEN_CHARS.indexOf(batchFilePath.charAt(i)) >= 0) {
                throw new IllegalArgumentException("batchFilePath contains forbidden shell metacharacter");
            }
        }
        ProcessBuilder processBuilder = new ProcessBuilder("cmd", "/c", "start", batchFilePath);
        processBuilder.start();
    }
    
}
