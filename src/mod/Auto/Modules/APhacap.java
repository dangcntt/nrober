package mod.Auto.Modules;

import mod.UtilsGame.StringUtils;
import nro.GameScr;
import nro.MobCapcha;
import nro.Service;
import nro.mSystem;
import javax.microedition.lcdui.Image;
import javax.microedition.io.Connector;
import javax.microedition.io.HttpConnection;
import java.io.*;
import java.util.Random;

public class APhacap {

   public static boolean khoa = true;
   private static Random random = new Random();

   public static void phacap() {
      try {
         if (GameScr.gI().mobCapcha != null && !MobCapcha.explode) {
            String captchaText = null;
            long startTime = mSystem.currentTimeMillis();

            try {
               if (GameScr.imgCapcha == null) return;

               String base64 = imageToBase64(GameScr.imgCapcha);
               if (StringUtils.isEmpty(base64)) {
                  GameScr.info1.addInfo("Không thể giải mã hình ảnh!", 0);
                  return;
               }

               GameScr.info1.addInfo("Đang giải mã hình ảnh...", 0);

               String apiUrl = MainMod.API_URL;
               if (StringUtils.isEmpty(apiUrl)) {
                  GameScr.info1.addInfo("Không tìm thấy API URL!", 0);
                  return;
               }

               captchaText = sendCaptchaRequest("image=" + urlEncode(base64), apiUrl);

               if (!StringUtils.isEmpty(captchaText)) {
                  do {
                     GameScr.info1.addInfo("Captcha: " + captchaText, 0);

                     int delay = (int)(mSystem.currentTimeMillis() - startTime);
                     if (delay < 5000) Thread.sleep(5000 - delay);

                     GameScr.gI().keyInput = captchaText;

                     if (captchaText.length() >= 4 && captchaText.length() <= 7) {
                        for (int i = 0; i < captchaText.length(); i++) {
                           Service.gI().mobCapcha(captchaText.charAt(i));
                           Thread.sleep(500 + random.nextInt(1000));
                        }
                     }

                     Thread.sleep(3000);
                  }
                  while (GameScr.gI().keyInput.equals(captchaText) && GameScr.gI().mobCapcha != null);
               } else {
                  GameScr.info1.addInfo("API không trả về kết quả!", 0);
               }

            } catch (Exception e) {
               e.printStackTrace();
               Thread.sleep(3000);
               new Thread(new Runnable() {
                  public void run() {
                     phacap();
                  }
               }).start();
            }
         }

         if (GameScr.gI().mobCapcha != null) {
            Thread.sleep(30000);
         }

      } catch (Throwable t) {
         t.printStackTrace();
      } finally {
         khoa = true;
      }
   }

   public static String imageToBase64(Image image) {
      ByteArrayOutputStream pngStream = null;

      try {
         if (image == null) {
            return null;
         }

         int width = image.getWidth();
         int height = image.getHeight();

         if (width * height > 50000) {
            System.out.println("Image too large: " + width + "x" + height);
            return null;
         }

         byte[] pngBytes = createPNG(image, width, height);
         if (pngBytes == null) {
            return null;
         }

         return encodeBase64(pngBytes);

      } catch (OutOfMemoryError e) {
         System.out.println("OutOfMemory in imageToBase64");
         e.printStackTrace();
         return null;
      } catch (Exception e) {
         e.printStackTrace();
         return null;
      } finally {
         if (pngStream != null) {
            try {
               pngStream.close();
            } catch (IOException e) {
               e.printStackTrace();
            }
         }
      }
   }

   private static byte[] createPNG(Image image, int width, int height) {
      ByteArrayOutputStream png = null;
      ByteArrayOutputStream imageData = null;

      try {
         int[] rgbData = new int[width * height];
         image.getRGB(rgbData, 0, width, 0, 0, width, height);

         png = new ByteArrayOutputStream();
         png.write(new byte[]{(byte)0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});

         ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
         writeInt(ihdr, width);
         writeInt(ihdr, height);
         ihdr.write(8);
         ihdr.write(2);
         ihdr.write(0);
         ihdr.write(0);
         ihdr.write(0);
         writeChunk(png, "IHDR", ihdr.toByteArray());

         imageData = new ByteArrayOutputStream();
         for (int y = 0; y < height; y++) {
            imageData.write(0);
            for (int x = 0; x < width; x++) {
               int pixel = rgbData[y * width + x];
               imageData.write((pixel >> 16) & 0xFF);
               imageData.write((pixel >> 8) & 0xFF);
               imageData.write(pixel & 0xFF);
            }
         }

         byte[] rawData = imageData.toByteArray();
         byte[] compressed = deflateUncompressed(rawData);

         if (compressed == null) {
            System.out.println("Deflate failed");
            return null;
         }

         writeChunk(png, "IDAT", compressed);

         writeChunk(png, "IEND", new byte[0]);

         rgbData = null;
         System.gc();

         return png.toByteArray();

      } catch (Exception e) {
         e.printStackTrace();
         return null;
      } finally {
         try {
            if (imageData != null) imageData.close();
            if (png != null) png.close();
         } catch (IOException e) {
            e.printStackTrace();
         }
      }
   }

   private static byte[] deflateUncompressed(byte[] data) {
      try {
         ByteArrayOutputStream baos = new ByteArrayOutputStream();

         baos.write(0x78);
         baos.write(0x01);

         int blockSize = 32768;
         int offset = 0;

         while (offset < data.length) {
            int len = Math.min(blockSize, data.length - offset);
            boolean isLast = (offset + len >= data.length);

            baos.write(isLast ? 0x01 : 0x00);

            baos.write(len & 0xFF);
            baos.write((len >> 8) & 0xFF);

            baos.write((~len) & 0xFF);
            baos.write(((~len) >> 8) & 0xFF);

            baos.write(data, offset, len);

            offset += len;
         }

         int adler = calculateAdler32(data);
         writeInt(baos, adler);

         return baos.toByteArray();

      } catch (Exception e) {
         e.printStackTrace();
         return null;
      }
   }

   private static int calculateAdler32(byte[] data) {
      int s1 = 1;
      int s2 = 0;

      for (int i = 0; i < data.length; i++) {
         s1 = (s1 + (data[i] & 0xFF)) % 65521;
         s2 = (s2 + s1) % 65521;
      }

      return (s2 << 16) | s1;
   }

   private static void writeChunk(ByteArrayOutputStream png, String type, byte[] data) throws IOException {

      writeInt(png, data.length);

      byte[] typeBytes = type.getBytes("ISO-8859-1");
      png.write(typeBytes);

      png.write(data);

      int crc = calculateCRC32(typeBytes, data);
      writeInt(png, crc);
   }

   private static int calculateCRC32(byte[] type, byte[] data) {
      int crc = 0xFFFFFFFF;

      for (int i = 0; i < type.length; i++) {
         crc ^= (type[i] & 0xFF);
         for (int j = 0; j < 8; j++) {
            if ((crc & 1) != 0) {
               crc = (crc >>> 1) ^ 0xEDB88320;
            } else {
               crc = crc >>> 1;
            }
         }
      }

      for (int i = 0; i < data.length; i++) {
         crc ^= (data[i] & 0xFF);
         for (int j = 0; j < 8; j++) {
            if ((crc & 1) != 0) {
               crc = (crc >>> 1) ^ 0xEDB88320;
            } else {
               crc = crc >>> 1;
            }
         }
      }

      return crc ^ 0xFFFFFFFF;
   }

   private static void writeInt(ByteArrayOutputStream baos, int value) throws IOException {
      baos.write((value >> 24) & 0xFF);
      baos.write((value >> 16) & 0xFF);
      baos.write((value >> 8) & 0xFF);
      baos.write(value & 0xFF);
   }

   private static String encodeBase64(byte[] data) {
      if (data == null || data.length == 0) {
         return null;
      }

      String base64chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
      StringBuffer result = new StringBuffer((data.length * 4 / 3) + 4);

      try {
         int i;
         for (i = 0; i < data.length; i += 3) {
            int byte1 = data[i] & 0xFF;
            int byte2 = (i + 1 < data.length) ? (data[i + 1] & 0xFF) : 0;
            int byte3 = (i + 2 < data.length) ? (data[i + 2] & 0xFF) : 0;

            int value = (byte1 << 16) | (byte2 << 8) | byte3;

            result.append(base64chars.charAt((value >> 18) & 0x3F));
            result.append(base64chars.charAt((value >> 12) & 0x3F));

            if (i + 1 < data.length) {
               result.append(base64chars.charAt((value >> 6) & 0x3F));
            } else {
               result.append('=');
            }

            if (i + 2 < data.length) {
               result.append(base64chars.charAt(value & 0x3F));
            } else {
               result.append('=');
            }
         }

         return result.toString();
      } catch (OutOfMemoryError e) {
         System.out.println("OutOfMemory in encodeBase64");
         return null;
      }
   }

   private static String urlEncode(String s) {
      if (s == null) return "";

      StringBuffer sb = new StringBuffer();
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_' || c == '.' || c == '~') {
            sb.append(c);
         } else {
            sb.append('%');
            String hex = Integer.toHexString(c).toUpperCase();
            if (hex.length() == 1) sb.append('0');
            sb.append(hex);
         }
      }
      return sb.toString();
   }

   private static String sendCaptchaRequest(String postData, String apiUrl) {
      HttpConnection connection = null;
      InputStream inputStream = null;
      OutputStream os = null;

      try {
         connection = (HttpConnection) Connector.open(apiUrl);
         connection.setRequestMethod(HttpConnection.POST);
         connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
         connection.setRequestProperty("Content-Length", String.valueOf(postData.length()));

         os = connection.openOutputStream();
         os.write(postData.getBytes("UTF-8"));
         os.flush();

         int responseCode = connection.getResponseCode();
         if (responseCode != HttpConnection.HTTP_OK) {
            System.out.println("HTTP Error: " + responseCode);
            return null;
         }

         inputStream = connection.openInputStream();
         StringBuffer response = new StringBuffer();
         int ch;
         while ((ch = inputStream.read()) != -1) {
            response.append((char) ch);
         }

         return extractCaptchaFromJSON(response.toString());

      } catch (Exception e) {
         e.printStackTrace();
         return null;
      } finally {
         try {
            if (inputStream != null) inputStream.close();
            if (os != null) os.close();
            if (connection != null) connection.close();
         } catch (Exception e) {
            e.printStackTrace();
         }
      }
   }

   private static String extractCaptchaFromJSON(String jsonResponse) {
      if (jsonResponse == null || jsonResponse.length() == 0) {
         return null;
      }

      try {
         if (StringUtils.contains(jsonResponse, "\"error\"")) {
            return null;
         }

         String[] fieldNames = {"captcha", "text", "result", "code", "answer"};
         for (int i = 0; i < fieldNames.length; i++) {
            String captchaText = extractFieldValue(jsonResponse, fieldNames[i]);
            if (captchaText != null) {
               return captchaText;
            }
         }

         return extractCaptchaLikeText(jsonResponse);

      } catch (Exception e) {
         e.printStackTrace();
      }

      return null;
   }

   private static String extractFieldValue(String jsonResponse, String fieldName) {
      try {
         String searchPattern = "\"" + fieldName + "\":";

         if (!StringUtils.contains(jsonResponse, searchPattern)) {
            return null;
         }

         int fieldIndex = jsonResponse.indexOf(searchPattern);
         int valueStart = fieldIndex + searchPattern.length();

         while (valueStart < jsonResponse.length() && (jsonResponse.charAt(valueStart) == ' ' || jsonResponse.charAt(valueStart) == '\t')) {
            valueStart++;
         }

         if (valueStart >= jsonResponse.length()) {
            return null;
         }

         char firstChar = jsonResponse.charAt(valueStart);

         if (firstChar == '"') {
            int quoteStart = valueStart + 1;
            int quoteEnd = jsonResponse.indexOf('"', quoteStart);
            if (quoteEnd > quoteStart) {
               return jsonResponse.substring(quoteStart, quoteEnd);
            }
         }
         else if (Character.isDigit(firstChar)) {
            int valueEnd = valueStart;
            while (valueEnd < jsonResponse.length() && Character.isDigit(jsonResponse.charAt(valueEnd))) {
               valueEnd++;
            }
            return jsonResponse.substring(valueStart, valueEnd);
         }

      } catch (Exception e) {
         e.printStackTrace();
      }

      return null;
   }

   private static String extractCaptchaLikeText(String jsonResponse) {
      try {
         String cleaned = jsonResponse;
         char[] removeChars = {'{', '}', '"', '[', ']', ',', ':'};

         for (int i = 0; i < removeChars.length; i++) {
            cleaned = cleaned.replace(removeChars[i], ' ');
         }

         int start = 0;
         while (start < cleaned.length()) {
            while (start < cleaned.length() && cleaned.charAt(start) == ' ') {
               start++;
            }
            if (start >= cleaned.length()) break;

            int end = start;
            while (end < cleaned.length() && cleaned.charAt(end) != ' ') {
               end++;
            }

            String word = cleaned.substring(start, end).trim();

            if (word.length() >= 4 && word.length() <= 7 && isAlphanumeric(word)) {
               return word;
            }

            start = end;
         }

      } catch (Exception e) {
         e.printStackTrace();
      }

      return null;
   }

   private static boolean isAlphanumeric(String str) {
      for (int i = 0; i < str.length(); i++) {
         char c = str.charAt(i);
         if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9'))) {
            return false;
         }
      }
      return true;
   }

   public static boolean isCaptcha() {
      return GameScr.gI().mobCapcha != null && !MobCapcha.explode;
   }
}