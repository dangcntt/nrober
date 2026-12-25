# 11 — Kiểm Toán Hiệu Năng Server Java, JVM/GC, `PlayerDAO` & Chỉ Mục MySQL (`100 / 500 / 1.500 CCU`)

> **Tài liệu:** Kiểm toán chỉ đọc (Read-only Performance, GC & Database Audit) cho dự án `NROBEAR / SRCGAME`.  
> **Phạm vi kiểm tra thực tế:** `src/server/`, `src/map/`, `src/player/`, `src/mob/`, `src/mob_bigboss/`, `src/boss/`, `src/database/`, `src/data/`, `src/network/`, `src/services/`, `web/`, `sql/nro_dev_latest.sql`, `sql/database team2026.sql`, `lib/`, `Config.properties`, `Config.docker.properties`, `run.bat`, `Dockerfile`, `docker-compose.yml`.  
> **Chính sách an toàn:** Không chỉnh sửa mã nguồn production. Các đoạn SQL `ALTER TABLE ... ADD INDEX` ở Mục 3 được viết theo mẫu **`INFORMATION_SCHEMA`-guarded (idempotent)** để **`sql-drafter-2`** đóng gói vào `docs/research/sql_drafts/draft_sprint9_*` và chạy thử trên staging trước khi áp dụng production.

---

## Tóm tắt Điều hành (Executive Summary)

Qua kiểm toán toàn diện mã nguồn Java, PHP và lược đồ **43 bảng** trong `sql/nro_dev_latest.sql`, hệ thống hiện tại đang đụng **3 trần mở rộng cứng (hard scaling ceilings)** khiến máy chủ **chưa thể đạt 500 CCU ổn định** chứ chưa nói đến **1.500 CCU**:

| Trần nút thắt | Ngưỡng sập ước tính | Nguyên nhân gốc (`file:line` đã xác minh) | Mức độ |
| :--- | :--- | :--- | :--- |
| **1. Nghẽn cổ chai JDBC / DB Lockup** | **< 50–100 CCU** | `Mob.java:190` → `Service.java:2710-2722` chạy **`UPDATE player SET total_damage_maydam = ?` đồng bộ trên MỌI đòn đánh quái** (+ leak `PreparedStatement`) vào HikariCP chỉ có **10 kết nối** (`Config.properties:24`). | **P0 — Cực kỳ nghiêm trọng** |
| **2. Bùng nổ & rò rỉ OS Thread** | **~300–500 CCU** | Mỗi người chơi chiếm **3 OS thread riêng**: `tSender` + `tCollector` (`Session.java:57-58`) + **1 `Executors.newSingleThreadExecutor()` rò rỉ vĩnh viễn** (`Player.java:477`, không bao giờ `.shutdown()`!). Kèm `Sender.java:49-60` busy-poll `sleep(10ms)` thức giấc **100 lần/giây/người**! | **P0 — Cực kỳ nghiêm trọng** |
| **3. Full-Table Scan & OOM Web PHP** | **~10K+ tài khoản** | **31/43 bảng không có secondary index**; `player` có **70 cột (35 cột `TEXT`)**; `web/includes/rankings.php:66-109` (`get_top_power`) kéo **TOÀN BỘ bảng `player`** vào RAM PHP không `LIMIT` để `json_decode` + `usort`. | **P0 — Cực kỳ nghiêm trọng** |

### Thông số nền tảng đã xác minh (Verified Baseline)

- **JVM & Build:** `eclipse-temurin:17-jre` (`Dockerfile:10`); `run.bat:3` **không có `-Xms/-Xmx`, không có cờ GC**; `Dockerfile:17` chỉ đặt `-Xms512m -Xmx2g`, **không có cờ GC, không có GC log, không có HeapDump**.
- **Thư viện (`lib/`):** `HikariCP-5.1.0.jar` (mới), nhưng driver DB là **`mysql-connector-java8-5.1.23.jar`** (bản 2013 đội tên, không hỗ trợ `com.mysql.cj.jdbc.Driver` / `caching_sha2_password` của MySQL 8), cùng `gson-2.8.2.jar` (2017), `json-simple-1.1.jar` (2009), `log4j-1.2.17.jar` (EOL).
- **Database Runtime:** `docker-compose.yml:3` dùng `mariadb:10.6` **không có bất kỳ cờ tuning InnoDB nào**. Đồng thời `docker-compose.yml:19` đang mount **`sql/database team2026.sql` (41 bảng, 15 `KEY`)** thay vì **`sql/nro_dev_latest.sql` (43 bảng, 17 `KEY`)** — thiếu hẳn **`boss_endgame_logs`** và **`web_event_state`**.
- **Connection Pool:** `Config.properties:17-25` và `Config.docker.properties:17-25`: `database.driver=com.mysql.jdbc.Driver`, `database.min=1`, `database.max=10`, `database.lifetime=120000` (2 phút — quay vòng connection quá gắt!).
- **Auto-Save:** **KHÔNG tồn tại periodic auto-save!** `PlayerDAO.updatePlayer()` chỉ chạy khi đăng xuất (`Client.java:126`) và 9 điểm gọi cục bộ khác (`Whis.java:104`, `BlackBallWar.java:132`, `ClanService.java:203,401`, `SummonDragonNamek.java:164,218,258`, `WebAdminApiHandler.java:1190,1426`). Server crash = mất toàn bộ tiến trình online kể từ lúc đăng nhập!

---

## 1. Kiểm Toán CPU, Thread Model & Tick-Loop (`100 / 500 / 1.500 CCU`)

### 1.1 Bảng 12 Nút Thắt Hiệu Năng Đã Xác Minh (`file:line`)

| Mã | Mức | Vị trí (`file:line`) | Hiện trạng lỗi | Tác động ở 100 / 500 / 1.500 CCU | Hướng khắc phục |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`PERF-01`** | **P0** | `src/mob/Mob.java:190`<br>`src/services/Service.java:2710-2735`<br>`src/mob_bigboss/MayDoSucManh.java:87,91` | Mỗi đòn đánh quái gọi `Service.updatePlayerTotalDamage()` chạy **SQL `UPDATE player` đồng bộ** và **không đóng `PreparedStatement`**. `MayDoSucManh` còn gọi cả `updatePlayerPointMayDam()` + `updatePlayerTotalDamage()` trên mỗi hit. | ~150 / ~750 / **~2.250+ `UPDATE/s`** đập vào pool 10 kết nối → nghẽn toàn bộ login/trade/save, cạn cursor DB. | Chuyển sang **in-memory aggregator** (`ConcurrentHashMap<Long, LongAdder>`) + flush batch mỗi 15–30s (xem Mục 2.4). Đóng `ps` bằng try-with-resources. |
| **`PERF-02`** | **P0** | `src/player/Player.java:476-478`<br>`src/server/Controller.java:968` | `player.start()` gọi `Executors.newSingleThreadExecutor().submit(this, "Update player " + this.name)`. **Không lưu reference, không gọi `.shutdown()`** khi logout → **rò rỉ 1 OS thread vĩnh viễn cho mỗi lượt đăng nhập!** Thêm lỗi overload: chuỗi `"Update player ..."` là *return value* của `Future`, không phải tên thread (tất cả đều tên `pool-N-thread-1`). | +100 / +500 / **+1.500 thread sống song song** và **tăng vô hạn** theo số lượt relogin cho đến khi JVM văng `OutOfMemoryError: unable to create native thread`. | **Xóa hẳn** executor riêng trên mỗi `Player`. Gom tick người chơi vào chung `ScheduledExecutorService` phân shard (4–8 thread) của `Manager`. |
| **`PERF-03`** | **P0** | `src/network/Sender.java:31,49-60` | Vòng lặp gửi gói dùng `while (!messages.isEmpty())` rồi `TimeUnit.MILLISECONDS.sleep(10L)`. Hàng đợi `LinkedBlockingDeque<>()` **không giới hạn dung lượng**. | **10.000 / 50.000 / 150.000 thread wakeups/s** trên Windows chỉ cho player đứng yên! Client mạng yếu gây OOM do queue phình không trần. | Đổi sang `messages.take()` (ngủ 0% CPU khi rảnh) + giới hạn capacity (`new LinkedBlockingDeque<>(2048)` + `offer` + ngắt kết nối nếu tràn). |
| **`PERF-04`** | **P0** | `src/network/Session.java:57-58`<br>`src/network/Network.java:47-146`<br>`src/network/MySession.java:76` | `Network` chỉ dùng NIO `Selector` cho `OP_ACCEPT`, sau đó tách **2 thread blocking I/O (`tSender` + `tCollector`) cho mỗi socket**. | **200 / 1.000 / 3.000 socket thread**. Với mặc định `-Xss1m` trên 64-bit Windows, riêng stack RAM chiếm **~200MB / ~1GB / ~3GB+**. | Ngắn hạn: thêm `-Xss512k` (giảm 50% stack RAM). Trung/dài hạn: chuyển I/O sang **Netty** hoặc NIO non-blocking Selector pool (4–8 I/O thread xử lý 5.000+ socket). |
| **`PERF-05`** | **P1** | `src/boss/Boss.java:900-922` | `setBom()` chạy vòng lặp **`while (prepareBom)` không `sleep`** chờ đủ `2500ms` (trùng `TD-06` trong `06_`). | Mỗi lần Boss tự sát đốt **100% 1 lõi CPU suốt 2,5 giây** và chặn thread `BossManager` tương ứng. | Đổi sang timestamp state machine (`bomStartTime`) kiểm tra trong `boss.update()` hoặc schedule 1 lần trên shared scheduler. |
| **`PERF-06`** | **P1** | `src/server/Manager.java:199-239`<br>`src/map/Zone.java:186-191,252-259`<br>`src/player/Player.java:467-481` | **Double-tick race condition:** `player.update()` vừa được gọi bởi thread riêng của `Player` (1s/lần) vừa được gọi bởi `Zone.udPlayer()` qua `Manager.scheduler` (1s/lần)! `Zone` lại dùng `ArrayList` không thread-safe (`players`, `notBosses`, `humanoids`, `mobs`, `items`). | Tần suất tick gấp đôi, `ConcurrentModificationException` và nhân đôi cooldown/buff/chibi dưới tải cao; 100/500/1.500 CCU càng dễ đụng race. | Sau khi xóa `PERF-02`, **chỉ để 1 chủ sở hữu duy nhất gọi `player.update()`** (trong `Zone.update()`), và đổi các list trong `Zone` sang `CopyOnWriteArrayList` hoặc synchronized snapshot khi duyệt. |
| **`PERF-07`** | **P1** | `src/map/Map.java:57,187-196`<br>`src/server/Manager.java:83`<br>`src/database/PlayerDAO.java:33`<br>`src/mob/Mob.java:257-360` | 3 executor chết (không submit task): **175 `Map` instance** đều khởi tạo `Executors.newScheduledThreadPool(1)` thừa (`map.run()` không bao giờ được gọi; comment ghi 1s nhưng code ghi 5000ms), `Manager.mapUpdater` thừa, `PlayerDAO.scheduler` thừa. Trong khi đó `Mob.update()` vẫn chạy mỗi 1s trên **mọi zone rỗng** của 175 map! | Chi phí bộ nhớ thừa + quét vô ích hàng nghìn mob ở zone có `players.isEmpty()` mỗi giây (nhất là giờ cao điểm nhiều khu). | Xóa 3 field executor chết. Trong `Zone.update()`: skip `udMob()` / `udItem()` khi `players.isEmpty() && bots.isEmpty() && bosses.isEmpty()` (chỉ đánh dấu hồi sinh lazy hoặc check mỗi 5–10s). |
| **`PERF-08`** | **P1** | `src/server/ServerManager.java:131-165` | Khởi tạo **~27 thread dịch vụ nền**, gồm 15 thread `BossManager` riêng biệt (6 manager như `OtherBossManager.java:39`, `GasDestroyManager.java:37` sleep `150ms` dù không có boss!). Nghiêm trọng hơn: **`AutoMaintenance` bị start 2 lần** ở dòng **`136` và `138`**! | Lãng phí ~27 thread + polling 6,6 Hz×6 khi rỗng + nguy cơ 2 luồng `AutoMaintenance` cùng gửi thông báo/trigger bảo trì. | Xóa dòng `136` (chỉ giữ `AutoMaintenance.gI().start()` hoặc 1 thread duy nhất). Gộp 15 `BossManager` rảnh vào 1–2 `ScheduledExecutorService` chung (chỉ tick manager có boss alive). |
| **`PERF-09`** | **P1** | `BanDoKhoBau.java:210`, `BlackBallWar.java:58`, `DestronGas.java:194`, `MajinBuu14H.java:29`, `RedRibbonHQ.java:209`, `SnakeWay.java:199`, `TraThu.java:28`, `Pet.java:102`, `SieuBoHung.java:28`, `MayDoSucManh.java:27` | 7 nơi gọi **`Executors.newSingleThreadExecutor().submit(...)` không `.shutdown()`** (rò rỉ thread mỗi lượt đi phó bản / trả thù — trùng `TD-05`). `Pet.goHome()` tạo `new Thread()` thô. `SieuBoHung` tạo riêng pool 10 thread cho 1 boss! | Sau 1 ngày chạy nhiều phó bản/PvP, hàng trăm thread zombie tích tụ. | Thay bằng 1 `ScheduledExecutorService` dùng chung toàn server (`GameScheduler`, 4–8 daemon thread). |
| **`PERF-10`** | **P1** | `src/server/Client.java:36-40,43,56,59,175` | `players_id`, `players_userId`, `players_name` là **`HashMap` thường**, `players` là **`ArrayList` thường** (không thread-safe). `put()` gọi `containsValue()` **O(N)**; `getPlayerByID()` duyệt tuyến tính **O(N)**; dòng `43` tạo `Executors.newSingleThreadExecutor()` không lưu reference. | Rủi ro `ConcurrentModificationException` khi login/logout đồng thời ở 500–1.500 CCU; `getPlayerByID()` chậm tuyến tính khi broadcast/tìm người chơi. | Đổi sang `ConcurrentHashMap` cho 3 map và `CopyOnWriteArrayList` (hoặc `players_id.values()`) cho danh sách online; `putIfAbsent`/`containsKey` O(1); `getPlayerByID(int id)` trả `players_id.get((long) id)`. |
| **`PERF-11`** | **P2** | `src/player/Player.java:547` | Gọi `Calendar.getInstance()` **mỗi giây cho mỗi player** chỉ để phục vụ một khối `if` đã bị comment out (dòng `549-552`). | **100 / 500 / 1.500 heap allocation/s** rác vô nghĩa cho Young GC (`Calendar` nặng ~400–600 bytes/object). | Xóa hẳn đoạn code chết dòng `547-552`. |
| **`PERF-12`** | **P2** | `src/server/ServerManager.java:173-220`<br>`src/server/Manager.java:116-120` | `topUpdater` chạy mỗi **3 giây**, thực thi tới **5 query `ORDER BY ... DESC LIMIT 100`** không có index trên bảng `player` mỗi khi bất kỳ `isTop*Changed` nào bật (và cờ `boolean` không `volatile`). | Full-table scan + filesort 5× mỗi 3s ngay trong giờ sự kiện đông người → vọt CPU MySQL. | Thêm index composite ở Mục 3.4 + nâng chu kỳ refresh lên `30–60s` + dùng `AtomicBoolean`. |

> *Ghi chú phát hiện phụ về Thread/CPU:* `src/server/Manager.java:199-239` submit batch 10 zone rồi dùng `completionService.take()` chờ xong hết mới tick tiếp. Khi có 1 zone dính `PERF-01` (chờ DB) hoặc `Boss.java:900` (spin 2,5s), **toàn bộ tick 175 map bị stall theo**. Tách I/O DB ra khỏi tick-loop là bắt buộc!

### 1.2 Dự toán Tài nguyên Thread & Stack RAM (Trước vs Sau Tối ưu)

| Quy mô | Mô hình hiện tại (`tSender` + `tCollector` + `Player` leak + ~27 nền + 10 pool `SieuBoHung` + zombie) | Sau Wave W1 (`PERF-02` + `PERF-03` + `PERF-08/09`, `-Xss512k`) | Sau Wave W3 (Netty / NIO Selector) |
| :--- | :--- | :--- | :--- |
| **100 CCU** | ~340+ thread *(tăng theo relogin)* · ~340MB stack | ~220 thread (cố định) · ~110MB stack | **~25–35 thread** · < 20MB stack |
| **500 CCU** | ~1.540+ thread *(nguy cơ stall Windows)* · ~1,5GB stack | ~1.020 thread (cố định) · ~510MB stack | **~30–40 thread** · < 25MB stack |
| **1.500 CCU** | **~4.540+ thread** *(OOM / thrashing)* · **~4,5GB+ stack** | ~3.020 thread *(đòi hỏi VPS ≥ 16GB RAM)* · ~1,5GB stack | **~35–48 thread** · < 30MB stack |

### 1.3 Bản mẫu Sửa Nhanh `Sender.java` (Loại bỏ 150.000 wakeups/s)

```java
// Thay thế LinkedBlockingDeque<>() (dòng 31) và vòng run() (dòng 49-60)
private static final int MAX_QUEUE_SIZE = 2048;
private final BlockingDeque<Message> messages = new LinkedBlockingDeque<>(MAX_QUEUE_SIZE);

@Override
public void run() {
    try {
        while (this.session != null && this.session.isConnected()) {
            // Blocking 0% CPU cho đến khi thực sự có gói tin cần gửi
            Message message = this.messages.take();
            this.doSendMessage(message);
            message.cleanup();
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    } catch (Exception ignored) {
    }
}

public void sendMessage(Message msg) {
    if (this.session != null && this.session.isConnected() && msg != null) {
        if (!this.messages.offer(msg)) {
            // Client treo/chậm bất thường: dọn gói và ngắt thay vì OOM server
            msg.cleanup();
            this.session.disconnect();
        }
    }
}
```

---

## 2. Tối Ưu JDBC, HikariCP Pool & `PlayerDAO` Auto-Save

### 2.1 Kiểm toán `src/data/LocalManager.java` & `ResultSetImpl.java`

| Vị trí (`file:line`) | Vấn đề hiện tại | Hậu quả | Giải pháp |
| :--- | :--- | :--- | :--- |
| `Config.properties:17`<br>`Config.docker.properties:17` | `database.driver=com.mysql.jdbc.Driver` + `lib/mysql-connector-java8-5.1.23.jar` | Driver **2013** lỗi thời; không tương thích mặc định TLS/auth MySQL 8.0 (`caching_sha2_password`), thiếu tối ưu batch hiện đại. | Nâng lên **`mysql-connector-j-8.4.x.jar`** (`com.mysql.cj.jdbc.Driver`) hoặc **`mariadb-java-client-3.4.x.jar`** (nếu chạy MariaDB 10.6). |
| `Config.properties:23-25`<br>`LocalManager.java:198-200` | `min=1`, `max=10`, `lifetime=120000` (2 phút!). Không đặt `connectionTimeout`, `idleTimeout`, `keepaliveTime`, `leakDetectionThreshold`. | Pool quá bé (10 kết nối), quay vòng connection mỗi 2 phút gây tốn handshake TCP/MySQL liên tục; không phát hiện được connection leak. | Cấu hình theo bảng 2.2 bên dưới; `maxLifetime=1700000` (28 phút, nhỏ hơn MySQL `wait_timeout=1800`s). |
| `LocalManager.java:195-196` | URL JDBC thiếu `rewriteBatchedStatements=true`, `cacheResultSetMetadata=true`, `elideSetAutoCommits=true`, `maintainTimeStats=false`, `useSSL=false` (nội bộ), `serverTimezone=Asia/Ho_Chi_Minh`. | Batch insert/update chạy từng round-trip mạng riêng thay vì gộp gói → chậm **5–15×** khi save hàng loạt. | Bổ sung đầy đủ query params vào JDBC URL. |
| `LocalManager.java:113-147` | `executeQuery` gói toàn bộ kết quả qua `new ResultSetImpl(rs)`. | Xem dòng dưới — overhead gấp đôi RAM. | Dùng try-with-resources trực tiếp (`Connection`, `PreparedStatement`, `ResultSet`) cho mọi query mới/hot-path. |
| `src/data/ResultSetImpl.java:18-48` | Gọi `rs.last()` → `rs.beforeFirst()` rồi **copy toàn bộ dữ liệu vào CẢ `HashMap<String,Object>[] data` (2 key mỗi cột: `col` và `table.col`!) LẪN `Object[][] values`**. | Tốn **~3–5× bộ nhớ** và sinh hàng nghìn `String.toLowerCase()` mỗi query! | Chỉ giữ 1 cấu trúc map tên cột → chỉ số (`Map<String, Integer> colIndex`) + `Object[][] values` duy nhất, giảm ~75% RAM. |
| `PlayerDAO.java:1069,1098,1118`<br>`HistoryTransactionDAO.java:88-96` | **`PreparedStatement` không nằm trong `try-with-resources`** → rò rỉ statement/cursor (`SEC-04`). `HistoryTransactionDAO:88` nối chuỗi ngày trực tiếp thay vì `?`. | Rò rỉ server-side prepared statement (`useServerPrepStmts=true` đang bật ở `LocalManager.java:205`!) → có thể chạm **`max_prepared_stmt_count=16382`** và làm sập toàn bộ query! | Bắt buộc dùng `try (Connection con = ...; PreparedStatement ps = ...)` trên 100% DAO. |

### 2.2 Cấu hình HikariCP Đề xuất theo Quy mô CCU

| Tham số `Config.properties` / `HikariConfig` | Hiện tại | **100 CCU** | **500 CCU** | **1.500 CCU** | Lý do |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `database.min` (`minimumIdle`) | `1` | `4` | `8` | `12` | Giữ sẵn connection ấm, tránh spike đăng nhập giờ cao điểm |
| `database.max` (`maximumPoolSize`) | `10` | `12` | `20` | `30` *(không nên > 40)* | Theo công thức Hikari `cores × 2 + spindles`; lớn quá gây lock contention InnoDB |
| `database.lifetime` (`maxLifetime`) | `120000` | `1500000` | `1500000` | `1500000` | 25 phút (< `wait_timeout=1800`s) — giảm churn TCP |
| `connectionTimeout` | *(mặc định 30s)* | `5000` | `5000` | `5000` | Fail-fast sau 5s thay vì treo thread game 30s |
| `idleTimeout` | *(mặc định 10m)* | `300000` | `300000` | `300000` | 5 phút |
| `keepaliveTime` | *(tắt)* | `120000` | `120000` | `120000` | Ngăn Windows/NAT drop connection nhàn rỗi |
| `leakDetectionThreshold` | *(tắt)* | `10000` | `10000` | `10000` | Bắt ngay log stacktrace mọi nơi giữ connection > 10s |
| JDBC URL extras | *không có* | `rewriteBatchedStatements=true&maintainTimeStats=false&cacheResultSetMetadata=true&serverTimezone=Asia/Ho_Chi_Minh` | như trên | như trên | Tăng tốc batch 5–15×, giảm CPU driver |

> **Lưu ý Driver:** Nếu giữ `mysql-connector-java8-5.1.23.jar`, tạm tắt `useServerPrepStmts=false` cho đến khi sửa xong toàn bộ lỗi rò rỉ `PreparedStatement` ở `Service.java:2712,2726` và `PlayerDAO.java:1098,1118`. Sau khi nâng cấp driver `8.4.x` và vá try-with-resources mới bật lại `useServerPrepStmts=true`.

### 2.3 Kiểm toán Nút Thắt `PlayerDAO.updatePlayer()` (`src/database/PlayerDAO.java:352-1055`)

1. **Double-Encoded JSON bloat:** Toàn bộ `items_body` (11), `items_bag` (30+), `items_box` (30+), `items_box_lucky_round` (110), `items_daban` (110), `pet`, `skills`, `friends`, `enemies` đều gọi **`opt.toJSONString()` lồng trong `options.toJSONString()` lồng trong `dataItem.toJSONString()` lồng trong `dataArray.toJSONString()`**! Mỗi lần lưu 1 người chơi cấp phát hàng trăm `JSONArray` + `String` trung gian (double-escape `\"`), tạo áp lực cực lớn lên Young GC và phình cột `TEXT` gấp ~1,4× kích thước thật.
2. **Viết đè 61 cột vô điều kiện:** Ngay cả khi người chơi chỉ đổi vị trí hoặc AFK, `UPDATE player SET ...` vẫn ghi lại **toàn bộ ~61 cột** (bao gồm 290+ slot rương/hành trang/vòng quay/đồ đã bán!), kích hoạt ghi nặng InnoDB redo log + undo log + doublewrite buffer.
3. **Cấp phát `new Gson()` mỗi lần lưu:** `PlayerDAO.java:326` (`createNewPlayer`) và `PlayerDAO.java:941` (`updatePlayer`). Nên dùng 1 hằng số `private static final Gson GSON = new Gson();` tái sử dụng (thread-safe).
4. **Gọi đồng bộ 2 query / 2 connection mỗi lần lưu:** Dòng `1044` gọi `SuperRankDAO.updateData(player)` ngay sau `LocalManager.executeUpdate(query, ...)`, mượn thêm kết nối thứ 2 từ pool và lại in log riêng (`SuperRankDAO.java:286`).
5. **Khóa `System.out` trên Windows Console:** Dòng `1051` gọi `Logger.success(... "save successfully! Xms")` và `SuperRankDAO.java:286` gọi `Logger.successln(...)`. `PrintStream.println()` có **`synchronized`** lock — trên Windows CMD (QuickEdit Mode!) có thể **treo đứng toàn bộ luồng save nếu ai đó lỡ click chuột vào cửa sổ console!**
6. **Chặn luồng Disconnect & Shutdown:** `Client.java:126` gọi `PlayerDAO.updatePlayer(player)` đồng bộ. Khi bảo trì (`Client.java:152-158`) kick 1.000 người chơi tuần tự (1.000 × ~40ms = **40 giây đứng im**), chưa kể `UPDATE account SET last_time_logout` (`Client.java:77`) chạy thêm 1 query đồng bộ nữa!
7. **Không có Auto-Save định kỳ:** Sập nguồn / JVM crash = mất 100% tiến trình từ lúc đăng nhập.

### 2.4 Kiến trúc Mục tiêu: Dirty-Flag + Async Coalescing `PlayerSaveService` + `MayDamDamageAggregator`

```java
// 1. Gắn bitmask dirty trên Player (thread-safe)
public static final long DIRTY_LOCATION  = 1L << 0;
public static final long DIRTY_POINT     = 1L << 1;
public static final long DIRTY_INVENTORY = 1L << 2; // gold/gem/ruby/items_*
public static final long DIRTY_PET       = 1L << 3;
public static final long DIRTY_TASK      = 1L << 4;
public static final long DIRTY_SOCIAL    = 1L << 5; // friends/enemies/clan
public static final long DIRTY_SUPER_RANK = 1L << 6;
public static final long DIRTY_EVENT     = 1L << 7; // point_sukien*, thachdauwhis, maydam
public static final long DIRTY_ALL       = ~0L;
private final AtomicLong dirtyMask = new AtomicLong(0);

public void markDirty(long flag) { dirtyMask.getAndAccumulate(flag, (cur, f) -> cur | f); }
```

- **Chụp Snapshot bất biến & Coalescing Queue (`PlayerSaveService`):**
  - Thread game gọi `saveAsync(player, reason)` → chụp `SaveSnapshot` (chỉ các nhóm cột có `dirtyMask` bật!) rồi đặt vào `ConcurrentHashMap<Long, SaveSnapshot> pending` (gộp nhiều lần save liên tiếp của cùng 1 player thành **1 lần ghi duy nhất**!).
  - Pool riêng **`player-save-pool`** (4 daemon thread cho 500 CCU, 8 thread cho 1.500 CCU) drain queue theo lô **25–50 snapshot / transaction** bằng `PreparedStatement.addBatch()` + `executeBatch()` (tận dụng `rewriteBatchedStatements=true`).
  - **Chống race khi Logout → Relogin nhanh (Save Fence):** Lưu `ConcurrentHashMap<Integer, CompletableFuture<Void>> activeSaves` theo `account_id`. Khi `Client.remove()` logout: gọi `saveAsync(player, LOGOUT)` (trả về ngay < 1ms, không kẹt network thread!). Khi player **relogin** (`beardev.java:60`): chờ `activeSaves.get(accountId)` hoàn tất tối đa `3000ms` trước khi `SELECT * FROM player`, **triệt tiêu hoàn toàn nguy cơ đọc dữ liệu cũ / dupe đồ khi relogin!**
  - **Staggered Periodic Auto-Save:** Chia player theo bucket `player.id % 120` → mỗi giây chỉ save ~`CCU / 120` người chơi có `dirtyMask != 0` (**không bao giờ thundering herd**!). Ở 1.500 CCU ≈ chỉ **~12 player/giây**!
  - **Graceful Shutdown (`ServerManager.close()`):** Đặt `isRunning = false`, đẩy toàn bộ online snapshot vào queue, gọi `drainAll()` với `awaitTermination(30, SECONDS)` chạy song song trên 8 thread → lưu 1.500 người chơi trong **< 2–3 giây** thay vì 60+ giây!
- **`MayDamDamageAggregator` (triệt tiêu `PERF-01`):**
  - Thay `Service.updatePlayerTotalDamage()` và `updatePlayerPointMayDam()` bằng `ConcurrentHashMap<Long, LongAdder> pendingDame` (và `pendingPoint`).
  - `ScheduledExecutorService` flush mỗi **15 giây**: gộp thành **1 batch `UPDATE player SET total_damage_maydam = ? WHERE id = ?`**. Giảm từ **~2.250 `UPDATE/s` xuống ~1 batch/15s (> 99,9% giảm tải ghi DB!)**.
- **Sửa `HistoryTransactionDAO.deleteHistory()` (`HistoryTransactionDAO.java:88-96`):**
  - Dùng PreparedStatement parameter `?` (không nối chuỗi ngày), bọc try-with-resources, và xóa theo lô `DELETE FROM history_transaction WHERE time_tran < ? LIMIT 5000` lặp tới khi `affected < 5000` để không khóa undo log InnoDB lúc khởi động.

---

## 3. Kiểm Toán Toàn Diện 43 Bảng MySQL, Index & Charset (`sql/nro_dev_latest.sql`)

### 3.1 Tổng quan 43 Bảng

| Chỉ số kiểm toán | Kết quả thực tế (`sql/nro_dev_latest.sql`) | Ghi chú |
| :--- | :--- | :--- |
| Tổng số bảng | **43** (`41` trong `database team2026.sql`) | `docker-compose.yml:19` thiếu `boss_endgame_logs`, `web_event_state`! |
| Storage Engine | **43/43 `InnoDB`** | Tốt (không còn `MyISAM`). |
| Row Format | **42 `DYNAMIC`**, 1 `DEFAULT` (`boss_endgame_logs`) | `DYNAMIC` tốt cho `TEXT`/`utf8mb4` (off-page overflow & max index key 3.072 bytes). |
| Bảng **không có `PRIMARY KEY`** | **5 bảng**: `adminpanel`, `intrinsic`, `part`, `radar`, `settings` | InnoDB tự sinh hidden 6-byte `DB_ROW_ID` gây contention mutex toàn cục khi ghi đồng thời. |
| Bảng **không có bất kỳ Secondary Index nào** | **31 / 43 bảng** | Bao gồm cả bảng cực nóng: `super_rank`, `clan`, `history_transaction`, `shop_ky_gui`, `posts`, `napthe`, `phongchat`, `giftcode`, `notify`! |
| Bảng lệch charset **không phải `utf8mb4`** | **5 bảng**: `shop_ky_gui` (`utf8mb3`), `data_badges` (`latin1` + cột `NAME` `utf8mb3`), `giftcode` (`latin1`), `notify` (`latin1` + 2 cột `utf8mb3`), `task_badges_template` (`latin1` + cột `NAME` `utf8mb3`) | Lỗi emoji/ký tự Việt mở rộng + convert ngầm khi JOIN với `utf8mb4` gây mất index. |
| Cột `utf8mb3` trong bảng `utf8mb4` | **`player`**: `notify`, `baovetaikhoan` (`utf8mb3_unicode_ci`) | Cần chuẩn hóa về `utf8mb4`. |
| Lệch collation trong `utf8mb4` | **33 bảng** `utf8mb4_general_ci` vs **5 bảng** `utf8mb4_unicode_ci` (`achievement_template`, `boss_endgame_logs`, `radar`, `super_rank`, `web_event_state`) | JOIN chuỗi giữa `super_rank.name` và `player.name` có nguy cơ `Illegal mix of collations` hoặc mất index. |
| Các secondary index **đã tồn tại** (17 `KEY`) | `account` (`UNIQUE username`), `bank_transfers` (`UNIQUE transaction_id`, `username`, `status`), `boss_endgame_logs` (`idx_boss_player`, `idx_boss_time`), `comments` (`post_id`), `img_by_name` (`UNIQUE NAME`), `item_shop` (`tab_id`, `temp_id`), `item_shop_option` (`item_shop_id`, `option_id`), `payments` (`UNIQUE refNo`), `player` (`UNIQUE account_id`), `shop` (`npc_id`), `tab_shop` (`shop_id`), `task_sub_template` (`task_main_id`) | **0 trùng lặp** với danh sách đề xuất ở Mục 3.4! (`sql_drafts/` hiện có 0 `ADD INDEX`). |

### 3.2 Kiểm toán Query → Index (Java & Web PHP)

| Bảng | Truy vấn nóng (`file:line`) | Trạng thái hiện tại | Nguy cơ | Index đề xuất |
| :--- | :--- | :--- | :--- | :--- |
| `player` | `SELECT * FROM player WHERE name = ?` (`Controller.java:900`) | Không index `name` | Full-table scan khi tạo nhân vật / admin tìm | `idx_player_name (name)` |
| `player` | `ORDER BY point_maydam DESC LIMIT 100` (`Manager.java:116`, `rankings.php:176`) | Không index | Full-table scan 70 cột + `filesort` mỗi 3s | `idx_player_top_maydam (point_maydam DESC, total_damage_maydam DESC)`* |
| `player` | `ORDER BY point_sukien DESC ... LIMIT 100` (`Manager.java:120`, `rankings.php:214`, `noel/dua-top.php:17`) | Không index | Full-table scan + `filesort` mỗi 3s & web | `idx_player_top_sukien (point_sukien, point_sukien1, point_sukien2)` |
| `player` | `ORDER BY point_sukien1 DESC LIMIT 100` (`Manager.java:117`) | Không index | Full-table scan + `filesort` | `idx_player_top_sukien1 (point_sukien1)` |
| `player` | `ORDER BY point_sukien2 DESC LIMIT 100` (`Manager.java:118`) | Không index | Full-table scan + `filesort` | `idx_player_top_sukien2 (point_sukien2)` |
| `player` | `ORDER BY thachdauwhis DESC LIMIT 100` (`Manager.java:119`, `rankings.php:196`) | Không index | Full-table scan + `filesort` | `idx_player_top_whis (thachdauwhis)` |
| `player` | Lọc theo bang / hành tinh (`rankings.php:76`) | Không index `clan_id`, `gender` | Full-table scan | `idx_player_clan (clan_id)`, `idx_player_gender_id (gender, id)` |
| **`player`** | **`get_top_power()` (`rankings.php:66-109`, `noel/dua-top.php:34`)** | **KHÔNG `LIMIT`, kéo cả bảng + `json_decode` + `usort` PHP!** | **Sập OOM PHP-FPM / MySQL I/O spike** | **Thêm cột `power_cached BIGINT`, `tiem_nang_cached BIGINT` + index `(gender, power_cached, tiem_nang_cached)`!** |
| `super_rank` | `WHERE player_id = ?` (`SuperRankDAO.java:159,196`) | Không index | Full-table scan (1.346+ dòng, tăng mãi) | `idx_super_rank_player (player_id)` |
| `super_rank` | `WHERE rank > 0 ORDER BY rank ASC/DESC LIMIT ?` (`SuperRankDAO.java:25,34,48,56,212`, `rankings.php:123`) | Không index | Full-table scan + `filesort` | `idx_super_rank_rank_win (rank, win)` |
| `account` | `WHERE ban = 0 ... ORDER BY tongnap DESC, vnd DESC, thoi_vang DESC LIMIT ?` (`rankings.php:154`) | Không index | Full-table scan + `filesort` | `idx_account_top_nap (ban, tongnap, vnd, thoi_vang)` |
| `account` | `WHERE active = 1 AND ban = 0` (`WebAdminApiHandler.java:671-672`) | Không index | Full-table scan | `idx_account_active_ban (active, ban)` |
| `account` | Tra cứu clone/IP | Không index `ip_address` | Full-table scan | `idx_account_ip (ip_address)` |
| `clan` | `ORDER BY power_point DESC, LEVEL DESC, clan_point DESC LIMIT ?` (`rankings.php:236`) | Không index | Full-table scan + `filesort` | `idx_clan_ranking (power_point, LEVEL, clan_point)` |
| `history_transaction` | `DELETE ... WHERE time_tran < ?` (`HistoryTransactionDAO.java:88`, `WebAdminGameOps.java:1499`) | Không index | Full-table scan khóa bảng khi dọn log | `idx_hist_tran_time (time_tran)` |
| `shop_ky_gui` | `WHERE isBuy = 0` / `DELETE ... WHERE isBuy = 1` (`WebAdminApiHandler.java:677`, `api_ops.php:1130`) | Không index | Full-table scan | `idx_kygui_buy_tab_id (isBuy, tab, id)` |
| `posts` | `WHERE trangthai = 0 [AND theloai = ?] ORDER BY ghimbai DESC, id DESC` (`forum_service.php:45,51,94,104`, `WebAdminApiHandler.java:750`) | Không index | Full-table scan + `filesort` | `idx_posts_list (trangthai, ghimbai, id)`, `idx_posts_cat_status (trangthai, theloai, ghimbai, id)` |
| `comments` | `WHERE post_id = ? ORDER BY created_at ASC, id ASC` (`forum_service.php:181`) | Chỉ có `KEY(post_id)` | Thêm `filesort` cho post nhiều bình luận | `idx_comments_post_time (post_id, created_at, id)` |
| `napthe` | Danh sách / lọc trạng thái / user nạp (`WebAdminGameOps.java:1569`, `api_ops.php:1273`) | Không index | Full-table scan | `idx_napthe_status_id (status, id)`, `idx_napthe_user_id (user_nap, id)` |
| `boss_endgame_logs` | `WHERE rare_drop <> '' ORDER BY id DESC LIMIT 20` (`bang-xep-hang.php:32`) | Chỉ có `idx_boss_player`, `idx_boss_time` | Full-table scan | `idx_boss_rare_id (rare_drop, id)` |
| `item_shop` | `WHERE is_sell = 1 AND tab_id = ? ORDER BY create_time DESC` (`ShopDAO.java:78`) | Chỉ có `KEY(tab_id)` | Quét lại + `filesort` | `idx_item_shop_tab_sell_time (tab_id, is_sell, create_time)` |
| `phongchat` | Load chat mới nhất theo thời gian | Không index | Full-table scan | `idx_phongchat_time (ngaytao, id)` |

> *Ghi chú cú pháp MySQL 8 / MariaDB 10.6:* Trong SQL chuẩn dưới đây **không dùng từ khóa `DESC` trong definition index** (vì MariaDB 10.6 chấp nhận syntax nhưng bỏ qua thứ tự giảm dần, trong khi B-Tree thuận chiều vẫn hỗ trợ backward index scan cho `ORDER BY col1 DESC, col2 DESC` cực nhanh khi cả 2 cột cùng chiều!).

### 3.3 Kiểm toán Phình Dòng Nóng (`TEXT` / `MEDIUMTEXT` / `LONGTEXT` Hot-Row Bloat)

| Bảng | Số cột lớn (`TEXT`/`LONGTEXT`/`VARCHAR ≥ 1000`) | Tác động hiệu năng | Khuyến nghị cấu trúc (Wave W3) |
| :--- | :--- | :--- | :--- |
| **`player`** (70 cột) | **35 cột `TEXT`** (`items_body`, `items_bag`, `items_box`, `items_box_lucky_round`, `items_daban`, `pet`, `friends`, `enemies`, `skills`, `data_point`, ...) + **`data_card VARCHAR(10000)`** + 4 cột `VARCHAR(1000)` | Mỗi trang Buffer Pool 16KB chỉ chứa được rất ít row `player`; **mọi query `SELECT *` hoặc `ORDER BY` bảng xếp hạng** phải đụng bảng rộng khổng lồ! | **Tách dọc (Vertical Split):** (1) `player_core` (chỉ số số học, tên, clan, `power_cached`, điểm sự kiện), (2) `player_inventory_blob` (`items_*`, `pet`, `data_card`), (3) `player_social_meta` (`friends`, `enemies`, `achievement`, `giftcode`). |
| **`account`** (35 cột) | `email LONGTEXT`, `reward LONGTEXT`, `token TEXT`, `xsrf_token TEXT`, `newpass TEXT` | `LONGTEXT` cho `email` (!) + `token` không thể index trực tiếp. | Thu gọn `email VARCHAR(191)`, `token VARCHAR(128)`, `xsrf_token VARCHAR(128)`, `newpass VARCHAR(100)`. |
| **`super_rank`** (11 cột) | `name TEXT`, `history TEXT`, `info TEXT` | `name` không thể index/sort chuẩn; `history` tăng vô hạn theo thời gian! | Đổi `name VARCHAR(32)`; **cắt giới hạn tối đa 20 bản ghi `history`** trong `SuperRankDAO.updateData()` (tránh phình vô hạn). |
| **`history_transaction`** (10 cột) | 6 cột `TEXT` (`item_player_*`, `bag_*_before/after_tran`) | Phình nhanh hàng GB/tháng nếu đông người trade. | Giữ cron prune 3–7 ngày bằng batch `DELETE ... LIMIT 5000`; nén hoặc tách bảng archive nếu cần giữ 30 ngày. |
| **`giftcode`** (6 cột) | `code TEXT`, `detail TEXT` (`latin1`) | **`code` kiểu `TEXT` không tạo được `UNIQUE INDEX`** chuẩn (`WebAdminApiHandler.java:2020`). | Đổi `code VARCHAR(64)` + `UNIQUE KEY uk_giftcode_code (code)` + chuyển `utf8mb4`. |
| **`adminpanel`** (19 cột) | **10 cột `TEXT`** (URL/title/API key...) | Bảng cấu hình 1 dòng, không PK. | Thêm `id INT PRIMARY KEY` + đổi các cột ngắn sang `VARCHAR(255)`. |

### 3.4 Bản Nháp SQL `INFORMATION_SCHEMA`-Guarded (24 Index — Zero Duplicate — Sẵn sàng cho `sql-drafter-2`)

> **Tương thích cả MySQL 8.0 và MariaDB 10.6:** Không dùng `ADD INDEX IF NOT EXISTS` (chỉ MariaDB hỗ trợ, MySQL 8.0 lỗi cú pháp). Dùng stored procedure tạm kiểm tra `INFORMATION_SCHEMA.STATISTICS` → **chạy lại bao nhiêu lần cũng an toàn (100% idempotent)**.

```sql
-- ============================================================================
-- DRAFT FOR sql-drafter-2 -> docs/research/sql_drafts/draft_sprint9_perf_indexes.sql
-- Verified against sql/nro_dev_latest.sql (43 tables, 17 existing KEYs): ZERO duplicates.
-- Compatible: MySQL 8.0+ & MariaDB 10.6+
-- Backup DB trước khi chạy trên production. Trên MySQL 8/InnoDB có thể thêm ALGORITHM=INPLACE, LOCK=NONE.
-- ============================================================================

DELIMITER $$
DROP PROCEDURE IF EXISTS `_nro_add_index_if_missing`$$
CREATE PROCEDURE `_nro_add_index_if_missing`(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_cols  VARCHAR(512)
)
BEGIN
    DECLARE v_table_exists INT DEFAULT 0;
    DECLARE v_index_exists INT DEFAULT 0;

    SELECT COUNT(*) INTO v_table_exists
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table;

    IF v_table_exists > 0 THEN
        SELECT COUNT(*) INTO v_index_exists
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND INDEX_NAME = p_index;

        IF v_index_exists = 0 THEN
            SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD INDEX `', p_index, '` (', p_cols, ')');
            PREPARE stmt FROM @ddl;
            EXECUTE stmt;
            DEALLOCATE PREPARE stmt;
        END IF;
    END IF;
END$$
DELIMITER ;

-- [1..8] player (hot table — ranking & lookup)
CALL `_nro_add_index_if_missing`('player', 'idx_player_name',         '`name`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_clan',         '`clan_id`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_gender_id',    '`gender`, `id`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_maydam',   '`point_maydam`, `total_damage_maydam`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_sukien',   '`point_sukien`, `point_sukien1`, `point_sukien2`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_sukien1',  '`point_sukien1`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_sukien2',  '`point_sukien2`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_whis',     '`thachdauwhis`');

-- [9..10] super_rank (trước khi nâng player_id lên UNIQUE, kiểm tra không có bản ghi trùng!)
-- Kiểm tra trùng: SELECT player_id, COUNT(*) c FROM super_rank GROUP BY player_id HAVING c > 1;
CALL `_nro_add_index_if_missing`('super_rank', 'idx_super_rank_player',   '`player_id`');
CALL `_nro_add_index_if_missing`('super_rank', 'idx_super_rank_rank_win', '`rank`, `win`');

-- [11..13] account
CALL `_nro_add_index_if_missing`('account', 'idx_account_top_nap',    '`ban`, `tongnap`, `vnd`, `thoi_vang`');
CALL `_nro_add_index_if_missing`('account', 'idx_account_active_ban', '`active`, `ban`');
CALL `_nro_add_index_if_missing`('account', 'idx_account_ip',         '`ip_address`');

-- [14] clan
CALL `_nro_add_index_if_missing`('clan', 'idx_clan_ranking', '`power_point`, `LEVEL`, `clan_point`');

-- [15] history_transaction
CALL `_nro_add_index_if_missing`('history_transaction', 'idx_hist_tran_time', '`time_tran`');

-- [16] shop_ky_gui
CALL `_nro_add_index_if_missing`('shop_ky_gui', 'idx_kygui_buy_tab_id', '`isBuy`, `tab`, `id`');

-- [17..19] forum (posts + comments)
CALL `_nro_add_index_if_missing`('posts',    'idx_posts_list',         '`trangthai`, `ghimbai`, `id`');
CALL `_nro_add_index_if_missing`('posts',    'idx_posts_cat_status',   '`trangthai`, `theloai`, `ghimbai`, `id`');
CALL `_nro_add_index_if_missing`('comments', 'idx_comments_post_time', '`post_id`, `created_at`, `id`');

-- [20..21] napthe
CALL `_nro_add_index_if_missing`('napthe', 'idx_napthe_status_id', '`status`, `id`');
CALL `_nro_add_index_if_missing`('napthe', 'idx_napthe_user_id',   '`user_nap`, `id`');

-- [22] boss_endgame_logs (rare_drop VARCHAR(160) utf8mb4 = max 640B < 3072B limit)
CALL `_nro_add_index_if_missing`('boss_endgame_logs', 'idx_boss_rare_id', '`rare_drop`, `id`');

-- [23] item_shop
CALL `_nro_add_index_if_missing`('item_shop', 'idx_item_shop_tab_sell_time', '`tab_id`, `is_sell`, `create_time`');

-- [24] phongchat
CALL `_nro_add_index_if_missing`('phongchat', 'idx_phongchat_time', '`ngaytao`, `id`');

DROP PROCEDURE IF EXISTS `_nro_add_index_if_missing`;

-- ============================================================================
-- TÙY CHỌN WAVE W2 — Cột cache sức mạnh để khai tử OOM trên web/includes/rankings.php:66-109
-- ============================================================================
-- ALTER TABLE `player`
--   ADD COLUMN `power_cached` BIGINT NOT NULL DEFAULT 0 AFTER `rank`,
--   ADD COLUMN `tiem_nang_cached` BIGINT NOT NULL DEFAULT 0 AFTER `power_cached`;
-- Backfill 1 lần (MySQL 8.0 / MariaDB 10.6 hỗ trợ JSON_EXTRACT):
-- UPDATE `player` SET
--   `power_cached`     = COALESCE(CAST(JSON_UNQUOTE(JSON_EXTRACT(`data_point`, '$[1]')) AS UNSIGNED), 0),
--   `tiem_nang_cached` = COALESCE(CAST(JSON_UNQUOTE(JSON_EXTRACT(`data_point`, '$[2]')) AS UNSIGNED), 0)
-- WHERE JSON_VALID(`data_point`);
-- Sau đó thêm index: `idx_player_power_cached` (`gender`, `power_cached`, `tiem_nang_cached`)
-- và cập nhật rankings.php:66-109 sang SQL ORDER BY power_cached DESC, tiem_nang_cached DESC LIMIT ?.

-- ============================================================================
-- TÙY CHỌN WAVE W2 — Chuẩn hóa utf8mb4 & sửa 5 bảng thiếu PRIMARY KEY (TEST STAGING TRƯỚC!)
-- ============================================================================
-- ALTER TABLE `shop_ky_gui`          CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
-- ALTER TABLE `data_badges`          CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
-- ALTER TABLE `giftcode`             CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
-- ALTER TABLE `notify`               CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
-- ALTER TABLE `task_badges_template` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
-- ALTER TABLE `player`
--   MODIFY `notify`        TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci,
--   MODIFY `baovetaikhoan` VARCHAR(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '[]';
-- Chuẩn hóa 5 bảng không PK (kiểm tra id trùng trước khi chạy!):
-- ALTER TABLE `intrinsic` ADD PRIMARY KEY (`id`);
-- ALTER TABLE `part`      ADD PRIMARY KEY (`id`);
-- ALTER TABLE `radar`     ADD PRIMARY KEY (`id`);
-- adminpanel / settings: bảng 1 dòng -> thêm cột `id INT NOT NULL PRIMARY KEY DEFAULT 1 FIRST` nếu cần.
```

> **Lưu ý kiểm chứng trước khi `sql-drafter-2` chốt file:** Luôn kiểm tra `SELECT id, COUNT(*) FROM <table> GROUP BY id HAVING COUNT(*) > 1` trước khi thêm PK lên `intrinsic`/`part`/`radar`, và kiểm tra `SELECT ...` trên `super_rank.player_id` trước khi nâng thành `UNIQUE`. Kiểm chứng sau khi áp dụng bằng `EXPLAIN` trên 5 query top trong `Manager.java:116-120` và `rankings.php` (kỳ vọng `type: index` / `range` / `ref`, không còn `type: ALL` + `Using filesort`!).

---

## 4. Tuning MySQL / MariaDB `my.ini` Cho Windows VPS (`4GB / 8GB / 16GB RAM`)

> **Cảnh báo chia RAM:** Khi **Java Game Server + MySQL + PHP/Nginx/Apache** chạy chung **1 Windows VPS**, phải chừa tối thiểu **25–30% RAM cho OS Windows & page cache** — **tuyệt đối không** cấp `innodb_buffer_pool_size = 70% RAM` cho MySQL trên VPS all-in-one!

### 4.1 Bảng Phân Bổ RAM & Tham Số Chính (All-in-One Windows VPS)

| Tham số `my.ini` | **4 GB RAM VPS**<br>*(≤ 150 CCU · JVM 1GB)* | **8 GB RAM VPS**<br>*(≤ 500 CCU · JVM 2,5–3GB)* | **16 GB RAM VPS**<br>*(≤ 1.500 CCU · JVM 4–6GB)* | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| `innodb_buffer_pool_size` | `1G` | `2G` | `5G` | Đủ chứa toàn bộ working set `player`, `super_rank`, `account`, `shop`, `item_*` trong RAM |
| `innodb_buffer_pool_instances` | `1` | `2` | `5` | 1 instance / 1GB (bỏ qua nếu dùng MariaDB 10.5+) |
| `innodb_log_file_size` *(MariaDB / MySQL ≤ 8.0.29)* | `256M` | `512M` | `1G` | Giảm checkpoint thrashing khi auto-save theo batch |
| `innodb_redo_log_capacity` *(MySQL ≥ 8.0.30)* | `512M` | `1G` | `2G` | Thay thế `innodb_log_file_size` × 2 trên MySQL 8.0.30+ |
| `innodb_log_buffer_size` | `16M` | `32M` | `64M` | Chứa batch transaction save player |
| `innodb_flush_log_at_trx_commit` | **`2`** *(cân nhắc `1`)* | **`2`** | **`2`** *(hoặc `1` nếu DB nạp riêng)* | `2`: ghi OS cache mỗi commit, fsync 1s/lần — nhanh **5–10×** trên SSD Windows VPS, rủi ro tối đa mất 1s khi cúp điện. **Nếu tách riêng DB nạp tiền/bank thì DB đó phải giữ `1`!** |
| `innodb_io_capacity` / `_max` | `400` / `800` | `1000` / `2000` | `2000` / `4000` | Phù hợp NVMe/SSD VPS hiện đại (mặc định 200 quá thấp) |
| `innodb_flush_method` | *(bỏ trống / mặc định)* | *(bỏ trống / mặc định)* | `unbuffered` *(test I/O trước)* | Trên Windows, `O_DIRECT` không tồn tại; MySQL tự dùng `async_unbuffered` mặc định ổn định |
| `max_connections` | `120` | `200` | `350` | Đủ cho Hikari (12–30) + PHP-FPM + Admin + backup |
| `table_open_cache` | `1000` | `2000` | `4000` | Tránh mở/đóng `.ibd` liên tục |
| `tmp_table_size` = `max_heap_table_size` | `32M` | `64M` | `128M` | Giảm tràn temporary table xuống đĩa |
| `sort_buffer_size` / `join_buffer_size` | `1M` / `1M` | `2M` / `2M` | `2M` / `2M` | Per-connection — **không đặt quá lớn** kẻo OOM! |
| `thread_cache_size` | `16` | `32` | `64` | Cache thread cho kết nối ngắn từ Web PHP |
| `wait_timeout` / `interactive_timeout` | `1800` | `1800` | `1800` | > Hikari `maxLifetime=1500s` |
| `slow_query_log` / `long_query_time` | `ON` / `0.5` | `ON` / `0.5` | `ON` / `0.25` | Bắt ngay mọi query > 250–500ms |

### 4.2 File Mẫu `my.ini` (Windows VPS — profile 8GB RAM, ghi chú thay số cho 4GB/16GB)

```ini
[mysqld]
# --- Network & Charset ---
bind-address = 127.0.0.1
port = 3306
character-set-server = utf8mb4
collation-server = utf8mb4_general_ci
lower_case_table_names = 1
sql_mode = NO_ENGINE_SUBSTITUTION
skip-name-resolve = 1
max_allowed_packet = 64M

# --- InnoDB Tuning (Mặc định profile 8GB RAM; thay theo bảng 4.1 cho 4GB / 16GB) ---
innodb_buffer_pool_size = 2G
innodb_buffer_pool_instances = 2
# MySQL 8.0.30+: dùng innodb_redo_log_capacity = 1G (bỏ comment dòng dưới, comment innodb_log_file_size)
innodb_redo_log_capacity = 1G
# MariaDB 10.6 / MySQL <= 8.0.29: dùng innodb_log_file_size = 512M
# innodb_log_file_size = 512M
innodb_log_buffer_size = 32M
innodb_flush_log_at_trx_commit = 2
innodb_io_capacity = 1000
innodb_io_capacity_max = 2000
innodb_file_per_table = 1
innodb_buffer_pool_dump_at_shutdown = 1
innodb_buffer_pool_load_at_startup = 1

# --- Connections & Memory ---
max_connections = 200
max_connect_errors = 1000
thread_cache_size = 32
table_open_cache = 2000
tmp_table_size = 64M
max_heap_table_size = 64M
sort_buffer_size = 2M
join_buffer_size = 2M
wait_timeout = 1800
interactive_timeout = 1800
max_prepared_stmt_count = 32768

# --- Slow Query Log & Observability ---
slow_query_log = 1
slow_query_log_file = "C:/mysql_logs/mysql-slow.log"
long_query_time = 0.5
# Chỉ bật = 1 trên staging để rà quét toàn bảng; production giữ = 0 tránh đầy đĩa!
log_queries_not_using_indexes = 0
```

> **Bản tương đương cho `docker-compose.yml` (`mariadb:10.6`):** Bổ sung vào `services.db.command:` các cờ `--innodb-buffer-pool-size=2G`, `--innodb-log-file-size=512M`, `--innodb-flush-log-at-trx-commit=2`, `--innodb-io-capacity=1000`, `--max-connections=200`, `--wait-timeout=1800`, `--slow-query-log=1`, `--long-query-time=0.5`, `--skip-name-resolve=1` và **đổi dòng `19` từ `./sql/database team2026.sql` → `./sql/nro_dev_latest.sql`** (cho môi trường tạo mới).

---

## 5. JDK 17 JVM & GC Tuning (`G1GC` vs `ZGC`)

### 5.1 So sánh `G1GC` vs `ZGC` trên **JDK 17**

> **Lưu ý cực quan trọng về phiên bản JDK:** **`-XX:+ZGenerational` (Generational ZGC) CHỈ CÓ TỪ JDK 21+!** Trên **JDK 17** (`eclipse-temurin:17-jre`), ZGC là **single-generation non-generational** nên phù hợp heap lớn (≥ 6–8GB) & nhiều lõi CPU (≥ 6–8 vCPU), nhưng tốn thêm **~15–25% RAM overhead** và throughput cao tần allocation kém hơn G1GC nếu VPS nhỏ!

| Tiêu chí | **`G1GC` (Khuyến nghị mặc định cho JDK 17)** | **`ZGC` (Tùy chọn khi ≥ 16GB RAM, ≥ 6 vCPU, ≥ 1.000 CCU)** |
| :--- | :--- | :--- |
| Pause time (STW) | 10–40ms (p99 mượt với `MaxGCPauseMillis=30–50`) | **< 1–5ms** (cực mượt cho PvP / Boss) |
| Throughput dưới allocation JSON/packet cao | **Rất tốt** (có young generation riêng) | Kém hơn ~5–15% trên JDK 17 (chưa có generational!) |
| RAM overhead | Thấp (~5–10%) | Cao (~15–25% + cần headroom cho allocation rate) |
| CPU overhead | Thấp (chạy tốt trên 2–4 vCPU) | Trung bình-cao (concurrent marking liên tục) |
| Khuyến nghị nâng cấp | Giữ **JDK 17 + G1GC** cho 100–1.000 CCU | Hoặc nâng lên **JDK 21 LTS + Generational ZGC** (`-XX:+UseZGC -XX:+ZGenerational`) cho 1.500+ CCU! |

### 5.2 Lệnh Khởi Động Chuẩn (`run.bat` / `Dockerfile`) theo Quy mô

Tạo sẵn thư mục `logs` trước khi chạy (`if not exist logs mkdir logs`). **Đặt `-Xms` = `-Xmx`** để tránh JVM pause resize heap khi có burst đăng nhập.

#### Mức 100 CCU (VPS 4GB RAM — `G1GC`, Heap `1G`)
```bat
@ECHO OFF
chcp 65001 >nul
if not exist logs mkdir logs
java -server ^
  -Xms1g -Xmx1g -Xss512k ^
  -XX:+UseG1GC -XX:MaxGCPauseMillis=40 -XX:+ParallelRefProcEnabled -XX:+UseStringDeduplication ^
  -XX:+AlwaysPreTouch -XX:+DisableExplicitGC ^
  -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs/ ^
  -Xlog:gc*,safepoint=info:file=logs/gc.log:time,uptime,level,tags:filecount=5,filesize=10m ^
  -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Ho_Chi_Minh ^
  -jar dist/vutrunrobear.jar
PAUSE
```

#### Mức 500 CCU (VPS 8GB RAM — `G1GC`, Heap `3G`)
```bat
java -server ^
  -Xms3g -Xmx3g -Xss512k ^
  -XX:+UseG1GC -XX:MaxGCPauseMillis=30 -XX:G1HeapRegionSize=4m ^
  -XX:InitiatingHeapOccupancyPercent=35 -XX:+ParallelRefProcEnabled -XX:+UseStringDeduplication ^
  -XX:+AlwaysPreTouch -XX:+DisableExplicitGC ^
  -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs/ ^
  -Xlog:gc*,gc+heap=info,safepoint=info:file=logs/gc.log:time,uptime,level,tags:filecount=5,filesize=20m ^
  -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Ho_Chi_Minh -Djava.awt.headless=true ^
  -jar dist/vutrunrobear.jar
```

#### Mức 1.500 CCU (VPS 16GB RAM — `G1GC` ưu tiên, hoặc `ZGC` nếu ≥ 6 vCPU & đã bỏ `PERF-02/03`)
- **Phương án A — JDK 17 `G1GC` (Heap `6G`, an toàn nhất):**
```bat
java -server ^
  -Xms6g -Xmx6g -Xss512k ^
  -XX:+UseG1GC -XX:MaxGCPauseMillis=25 -XX:G1HeapRegionSize=8m ^
  -XX:InitiatingHeapOccupancyPercent=35 -XX:G1ReservePercent=15 ^
  -XX:+ParallelRefProcEnabled -XX:+UseStringDeduplication ^
  -XX:+AlwaysPreTouch -XX:+DisableExplicitGC ^
  -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs/ ^
  -Xlog:gc*,gc+heap=info,safepoint=info:file=logs/gc.log:time,uptime,level,tags:filecount=10,filesize=20m ^
  -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Ho_Chi_Minh -Djava.awt.headless=true ^
  -jar dist/vutrunrobear.jar
```
- **Phương án B — JDK 17 `ZGC` (Heap `8G`, yêu cầu VPS ≥ 16GB RAM & ≥ 6 vCPU, nên test stress 24h trước):**
```bat
java -server ^
  -Xms8g -Xmx8g -Xss512k ^
  -XX:+UseZGC -XX:+AlwaysPreTouch -XX:+DisableExplicitGC ^
  -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs/ ^
  -Xlog:gc*,safepoint=info:file=logs/gc.log:time,uptime,level,tags:filecount=10,filesize=20m ^
  -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Ho_Chi_Minh -Djava.awt.headless=true ^
  -jar dist/vutrunrobear.jar
```
*(Nếu chạy Docker: thay `ENTRYPOINT` ở `Dockerfile:17` bằng mảng JSON tương ứng, nhớ thêm `-XX:MaxRAMPercentage=60.0` nếu dùng container memory limit thay cho `-Xms/-Xmx` cố định.)*

### 5.3 Checklist Khẩn Cấp (JFR / Thread Dump / Heap Dump khi Lag hoặc Đầy RAM)

Chạy từ PowerShell/CMD trên Windows VPS khi thấy CPU > 90%, lag tick hoặc RAM tăng bất thường:

```powershell
# 1. Tìm PID tiến trình Java
jcmd

# 2. Chụp Thread Dump để bắt deadlock / thread leak (pool-N-thread-1) / Boss.setBom spin
jcmd <PID> Thread.print > logs\threaddump_$(Get-Date -f yyyyMMdd_HHmmss).txt

# 3. Đếm số lượng thread đang chạy (nếu tăng đều theo thời gian => dính PERF-02 / PERF-09!)
(Select-String -Path logs\threaddump_*.txt -Pattern "java.lang.Thread.State:").Count

# 4. Quay Java Flight Recorder (JFR) 60 giây ít tốn tải (< 1-2% CPU) để mở bằng JDK Mission Control
jcmd <PID> JFR.start name=lag60 settings=profile duration=60s filename=logs\lag60.jfr

# 5. Xem top class ngốn RAM nhất (histogram trực tiếp, không dump cả GB ra đĩa)
jcmd <PID> GC.class_histogram | Select-Object -First 35

# 6. CHỈ chạy khi nghi memory leak nặng (tạm dừng JVM vài giây): Heap Dump ra file .hprof
jcmd <PID> GC.heap_dump logs\heapdump.hprof
```

> **Kiểm tra GC log nhanh:** mở `logs\gc.log`, tìm `Pause Full` (bắt buộc = `0`) và `Pause Young` > `100ms`. Tìm `Allocation Stall` nếu dùng `ZGC` (dấu hiệu heap quá chật hoặc thiếu CPU concurrent marking).

---

## 6. Lộ Trình Thực Thi Ưu Tiên (Quick Wins → Structural Scaling)

| Wave | Thời gian ước tính | Hạng mục triển khai | KPI / Cổng kiểm chứng |
| :--- | :--- | :--- | :--- |
| **W0 — Quick Wins (Zero-Risk Ops & Hotfix)** | **1–2 ngày** | 1. Áp dụng **24 index `INFORMATION_SCHEMA`-guarded** (Mục 3.4) qua `sql-drafter-2` → `draft_sprint9_perf_indexes.sql`.<br>2. Bật `my.ini` tuning theo RAM VPS (Mục 4) + `slow_query_log`.<br>3. Bật cờ `G1GC` + GC log + HeapDump + `-Xss512k` trong `run.bat`/`Dockerfile` (Mục 5).<br>4. Vá `PERF-01` (**tắt ghi DB trên từng đòn đánh** → `MayDamDamageAggregator`), `PERF-03` (`Sender.take()` + bounded queue), `PERF-08` (xóa start kép `AutoMaintenance`), `PERF-11` (xóa `Calendar.getInstance()`).<br>5. Sửa `docker-compose.yml:19` trỏ `sql/nro_dev_latest.sql`. | `EXPLAIN` 0 full-scan trên 5 query Top.<br>DB QPS khi đánh quái giảm **> 95%**.<br>CPU idle ở 100 CCU giảm **30–50%**.<br>`Pause Full` = `0`. |
| **W1 — Ổn định Thread & Pool (Đạt mốc 500 CCU)** | **3–5 ngày** | 1. Vá `PERF-02` (xóa executor riêng mỗi `Player`, gom về `Zone.update()` — hết double-tick `PERF-06`!).<br>2. Vá `PERF-09` (shared `GameScheduler` cho phó bản/`TraThu`/`Pet.goHome`/`SieuBoHung`).<br>3. Vá `PERF-05` (bỏ spin `while (prepareBom)` trong `Boss.java:900-922`).<br>4. Vá `PERF-10` (`ConcurrentHashMap` trong `Client.java`, O(1) `getPlayerByID`).<br>5. Nâng driver `mysql-connector-j-8.4.x` + chỉnh HikariCP (Mục 2.2) + sửa toàn bộ `PreparedStatement` leak (`PlayerDAO`, `Service`, `HistoryTransactionDAO`).<br>6. Bỏ `Logger.success` đồng bộ mỗi lần save & `new Gson()` trong `PlayerDAO`. | Số thread **phẳng ổn định** sau 1.000 lượt login/logout.<br>Stress test **500 bot CCU / 2h**: heap sawtooth đều, p99 GC pause < 40ms, 0 `HikariPool` timeout. |
| **W2 — Async `PlayerDAO` & Cache Web Rankings (Đạt mốc 1.000+ CCU)** | **1–2 tuần** | 1. Triển khai **`PlayerSaveService`** (dirty-flag bitmask, coalescing queue, save-on-logout async + save-fence chống relogin dupe, staggered auto-save 120s, batch `executeBatch()`).<br>2. Thêm `power_cached` / `tiem_nang_cached` + viết lại `web/includes/rankings.php:66-109` (`LIMIT`, SQL `ORDER BY`, cache file/APCu 60s).<br>3. Chuẩn hóa 5 bảng `latin1`/`utf8mb3` → `utf8mb4` + thêm PK cho 5 bảng thiếu PK + chuyển `giftcode.code` sang `VARCHAR(64) UNIQUE`.<br>4. Skip `Mob.update()` trên zone rỗng (`PERF-07`) + tăng `topUpdater` lên 30–60s (`PERF-12`). | Shutdown 1.000 CCU **< 3 giây**.<br>Không mất dữ liệu khi `kill -9` (mất tối đa < 2 phút thay vì 100% session).<br>Trang Top Power PHP < 30ms & < 10MB RAM. |
| **W3 — Mở rộng Cấu trúc (1.500–3.000+ CCU)** | **3–4+ tuần** | 1. Chuyển tầng mạng `src/network/` sang **Netty** (hoặc NIO Selector pool 4–8 thread, giảm 3.000 socket thread → < 16 thread!).<br>2. Tối ưu `ResultSetImpl.java` bỏ nhân đôi `HashMap[]` + `Object[][]`.<br>3. Tách dọc bảng `player` (`player_core` / `player_inventory_blob` / `player_social_meta`).<br>4. Nâng cấp **JDK 21 LTS + Generational ZGC** (`-XX:+UseZGC -XX:+ZGenerational`).<br>5. Tách DB riêng cho Web/Payment nếu lưu lượng nạp & forum lớn. | **1.500 CCU ổn định**: < 50 OS thread, p99 tick < 50ms, p99 GC pause < 5ms, CPU VPS < 60%. |

---

## Phụ Lục Kiểm Chứng Tính Toàn Vẹn Tài Liệu

- **Độc lập & không trùng lặp:** Toàn bộ 24 index tại Mục 3.4 đã được đối chiếu tự động bằng Python trên `sql/nro_dev_latest.sql` (43 bảng, 17 `KEY` sẵn có) và `docs/research/sql_drafts/` (0 `ADD INDEX` sẵn có) → **0 trùng lặp**.
- **Cross-references:** `TD-05` (`TraThu.java:28`), `TD-06` (`Boss.java:900-922`), `SEC-04` (`PlayerDAO.java:1091-1128`) đã ghi nhận trong `06_`, `09_`, `10_`. Tài liệu này bổ sung góc nhìn **tải CPU/Thread/DB/GC** và **các phát hiện mới chưa từng nêu** (`PERF-01` `Mob.java:190` + `MayDoSucManh.java:87,91` sync UPDATE, `PERF-02` `Player.java:477` leaked executor, `PERF-03` `Sender.java:49-60` 10ms busy-poll, `PERF-06` double-tick race, `PERF-08` double-start `AutoMaintenance`, `rankings.php:66-109` full-table PHP OOM, `docker-compose.yml:19` schema drift 41 vs 43 bảng, `mysql-connector-java8-5.1.23.jar`).
