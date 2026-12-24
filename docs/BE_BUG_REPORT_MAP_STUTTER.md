# Báo cáo lỗi Backend (BE): Gây bão packet & rớt khung hình khi chuyển map (Nhà ↔ Làng)

- **Ngày kiểm tra:** 2026-12-24
- **Commit BE đối chiếu:** `d997f3123` (`main`)
- **Phạm vi:** Chỉ báo cáo để team BE xử lý — **không chỉnh sửa trực tiếp file `.java` nào từ phía FE**.
- **Lưu ý tương thích:** Phía Client Unity (`client-unity`) đã bổ sung các bản vá phòng thủ (tin cache RMS hợp lệ, chặn vượt biên mảng, giữ LRU `BgItem`, tắt poll `openUIZone` ở map offline) để người chơi trên Production (`163.227.231.243:14445`) không bị giật/rớt khung hình trong lúc chờ BE sửa gốc.

---

## 1. [P0] `DataGame.sendBgItemVersion` gửi `bgItem.id` thay vì `file.length() % 127`

- **File:** `src/data/DataGame.java` (dòng `256–265`)
- **Hiện trạng code BE:**
  ```java
  public static void sendBgItemVersion(MySession session) {
      Message msg;
      try {
          msg = new Message(-93);
          msg.writer().writeShort(Manager.BG_ITEMS.size());
          for (BgItem bgItem : Manager.BG_ITEMS) {
              msg.writer().writeByte(bgItem.id);
          }
          session.sendMessage(msg);
      } catch (Exception e) {
          Logger.logException(DataGame.class, e);
      }
  }
  ```
- **Nguyên nhân gốc & hậu quả:**
  - Giao thức `CMD -93` yêu cầu mỗi phần tử là `(byte) (file.length() % 127)` của ảnh `data/item_bg_temp/x{zoom}/{idImage}.png`, **đánh chỉ số theo `idImage`**.
  - BE đang gửi tuần tự `bgItem.id` (`0, 1, 2, ...`).
  - Client so sánh `array.Length % 127 != BgItem.newSmallVersion[bgItem.idImage]` → **sai lệch gần như 100%**.
  - Mỗi lần chuyển map giữa **Nhà (`21/22/23`, ~13 BgItem)** và **Làng (`0/7/14`, ~34 BgItem)**, client xóa cache RMS và bắn **13–34 gói `CMD -32` (`getBgTemplate`)** qua TCP. Trên mạng Prod có độ trễ, từng PNG dội về main thread gây giải mã + ghi file + `blendImage` liên tục → **rớt khung hình rõ rệt**.
  - Ngoài ra, nếu `idImage >= Manager.BG_ITEMS.size()` thì client cũ dễ dính `IndexOutOfRangeException` và bị đá về màn hình login.
- **Đề xuất sửa BE:**
  - Khi khởi động server, tiền xử lý (precompute) mảng `byte[] bgItemVersionByZoom[zoom]` (với `zoom = 1..4`) có độ dài `maxIdImage + 1`.
  - Với mỗi `idImage` từ `0` đến `maxIdImage`: nếu file `data/item_bg_temp/x{zoom}/{idImage}.png` tồn tại thì lưu `(byte) (file.length() % 127)`, ngược lại lưu `0`.
  - `sendBgItemVersion(MySession session)` gửi đúng mảng theo `session.zoomLevel` (và gọi `msg.cleanup()`).

---

## 2. [P0] `DataGame.sendSmallVersion` gửi toàn bộ số `0` cho cả `32,767` icon

- **File:** `src/data/DataGame.java` (dòng `327–338`)
- **Hiện trạng code BE:**
  ```java
  public static void sendSmallVersion(MySession session) {
      Message msg;
      try {
          msg = new Message(-77);
          msg.writer().writeShort(maxSmallVersion);
          for (int i = 0; i < maxSmallVersion; i++) {
              msg.writer().writeByte(0);
          }
          session.sendMessage(msg);
          msg.cleanup();
      } catch (Exception e) {
          e.printStackTrace();
      }
  }
  ```
- **Nguyên nhân gốc & hậu quả:**
  - Giao thức `CMD -77` dùng để client kiểm tra phiên bản icon đã lưu trong RMS: `array.Length % 127 != newSmallVersion[id]`.
  - Vì BE gửi toàn `0`, khoảng **99.2% (~126/127)** icon hợp lệ đã lưu trên đĩa bị coi là "cũ" → client phải xếp hàng gửi `CMD -67` tải lại icon qua TCP, giải mã PNG và ghi file đồng bộ trên main thread.
- **Đề xuất sửa BE:**
  - Tiền xử lý mảng `byte[maxSmallVersion]` cho từng `zoom` (`x1..x4`) lúc khởi động server: đọc kích thước file `data/icon/x{zoom}/{id}.png`, ghi `(byte) (file.length() % 127)` (nếu không tồn tại ghi `0`).
  - `sendSmallVersion(MySession session)` chỉ việc ghi nguyên mảng `smallVersionByZoom[session.zoomLevel]` ra stream (vừa đúng chuẩn vừa tránh vòng lặp 32,767 lần mỗi khi đăng nhập).

---

## 3. [P1] `Map.readTileMap` và `MapService.readTileMap` đọc thừa 1 byte đầu file

- **File:**
  - `src/map/Map.java` (dòng `490–505`)
  - `src/map/service/MapService.java` (dòng `72–86`)
- **Đối chiếu thực tế dữ liệu binary:**
  - File `data/map/tile_map_data/21` (Nhà Gôhan): `643` bytes, 3 byte đầu là `[32, 20, 39, ...]` → `tmw = 32`, `tmh = 20`, tile đầu tiên = `39`.
  - File `data/map/tile_map_data/0` (Làng Aru): `1250` bytes, 3 byte đầu là `[52, 24, 39, ...]` → `tmw = 52`, `tmh = 24`, tile đầu tiên = `39`.
  - `Manager.readTileMap` (`src/server/Manager.java:1122–1138`) đọc đúng (`w = dis.readByte()`, `h = dis.readByte()`).
- **Hiện trạng bug:**
  - Cả `Map.readTileMap` và `MapService.readTileMap` đều gọi thừa **`dis.readByte();`** trước khi đọc `tmw`/`w` và `tmh`/`h`.
  - Hệ quả: `Nhà Gôhan` bị đọc lệch thành `tmw = 20, tmh = 39`, làm toàn bộ mảng `maps` / `types` và hàm `LastY` / `tileTypeAt` / `moveXY` phía server sai lệch tọa độ.
- **Đề xuất sửa BE:**
  - Bỏ dòng `dis.readByte();` thừa ở cả 2 hàm.
  - Đổi `dis.readByte()` thành `dis.readUnsignedByte()` khi đọc `w`, `h` và các tile ID để tránh giá trị âm khi `>= 128`.

---

## 4. [P2] `MapService.getAllMaps()` gọi đệ quy vô hạn

- **File:** `src/map/service/MapService.java` (dòng `293–295`)
- **Hiện trạng code BE:**
  ```java
  public List<Map> getAllMaps() {
      return this.getAllMaps();
  }
  ```
- **Hậu quả:** Nếu bất kỳ code nào gọi `getAllMaps()` sẽ ném `StackOverflowError` ngay lập tức.
- **Đề xuất sửa BE:** Đổi thành `return Manager.MAPS;`.

---

## Ghi chú phối hợp phía Client Unity (`client-unity`)

Để chặn hoàn toàn giật/rớt khung hình ngay cả khi server Prod chưa cập nhật:
1. Client tự phát hiện mảng version `CMD -93` là tuần tự ID (`0, 1, 2...`) hoặc toàn `0` để tin dùng cache RMS hợp lệ, kèm kiểm tra biên mảng `BgItem.newSmallVersion`.
2. Client bỏ qua kiểm tra invalidate trong `CMD -77` khi `newSmallVersion[id] == 0`.
3. Client giữ LRU cache `BgItem` trong RAM (không xóa sạch mỗi khi chuyển map `Nhà ↔ Làng`).
4. Client tắt gọi đúp `switchToMe()` (`CMD -39`) trong `case -28 sub 10`, bổ sung snap camera `cmx = cmtoX; cmy = cmtoY;`, bỏ `Resources.UnloadUnusedAssets()` / `GC.Collect()` / `mSystem.gcc()` đồng bộ giữa lúc đổi map.
5. Client ngừng poll `openUIZone` (`CMD 29`) mỗi `200–300ms` ở map offline (`Nhà 21/22/23`) và giãn chu kỳ lên `2.5–3.5s` ở map thường.
6. Client chỉnh `Fixed Timestep` về `0.0333333` (`30 Hz`, chia chẵn VSync `60 Hz`), bỏ `Thread.Sleep(5)` khi socket còn dữ liệu sẵn, và căn chỉnh `cmxMin = 0` khi cửa sổ rộng hơn map Nhà (`pxw <= gW`).
