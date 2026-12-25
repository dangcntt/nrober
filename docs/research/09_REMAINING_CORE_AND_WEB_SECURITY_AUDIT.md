# 09 — Remaining Core Java & Web PHP Security Audit (Second-Pass)

> **Scope:** Deep second-pass bug & security audit of core Java and Web PHP modules **not** covered in [`06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md`](file:///d:/Game/SRCGAME/docs/research/06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md) (`TD-01`–`TD-40`) or Wave 1/2 cross-audit `#124`:
> - **Java:** `src/services_func/UseItem.java`, `src/services/GiftCodeService.java`, `src/services_func/Input.java`, `src/services_func/TransactionService.java`, `src/services_func/Trade.java`, `src/network/*`, `src/server/Manager.java`, `src/server/Controller.java`, `src/server/ServerManager.java`, `src/services/Service.java`, `src/services/InventoryService.java`, `src/database/*` (plus `src/data/DataGame.java:528-545` traced from `Controller.java:425`).
> - **Web PHP:** `web/*.php`, `web/includes/*.php`, `web/config/*.php`, `web/admin/*.php`, `web/admin/assets/*.js`, `web/noel/`, `web/matkhau/`, `web/mod/`, and `.htaccess` files.
>
> **Verification Standard:** Every finding below was directly inspected line-by-line in the live source before inclusion. Zero speculative hits, zero duplicates of `06_` or `#124`. Failure/theoretical exploit scenarios are framed defensively to motivate remediation.
>
> **Totals (Net-New Verified Findings):** **30 bugs** — **8 CRITICAL · 10 HIGH · 8 MEDIUM · 4 LOW**

---

## Executive Severity Summary Table

| ID | Severity | Category | File & Line(s) | Summary |
|---|---|---|---|---|
| `SEC-01` | **CRITICAL** | Economy / Overflow | `src/services_func/Input.java:461-481` | `FIND_PLAYER_GIFT_RUBY` 32-bit `int` overflow on `soGem + phi` turns deduction negative (**infinite gem creation**) |
| `SEC-02` | **CRITICAL** | Path Traversal | `src/server/Controller.java:424-426`, `src/data/DataGame.java:528-545` | Unauthenticated `cmd 66` passes raw UTF `imgName` and `zoomLevel` straight to `FileIO.readFile()` (**arbitrary `.png` read**) |
| `SEC-03` | **CRITICAL** | Missing AuthZ / Leak | `src/services_func/Input.java:495-505,515` | `CHANGE_NAME` omits `player.isAdmin()` and name validation; `:498,515` leak `LocalResultSet` |
| `SEC-04` | **CRITICAL** | Race / Balance Guard | `src/database/PlayerDAO.java:1091-1128` | `subvnd()` & `MuaThanhVien()` lack SQL `AND vnd >= ?`, lack `num > 0`, and leak `PreparedStatement` |
| `SEC-05` | **CRITICAL** | Broken Core Flow | `web/bai-viet.php:35-37`, `web/dien-dan.php:22-24` | Both check `!$rl['allowed']`, but `rate_limit_check()` returns `'blocked'` — **100% of forum posts & comments blocked** |
| `SEC-06` | **CRITICAL** | Trade Dupe / Race | `src/services_func/Trade.java:63-64,106-119,124-164,470-471` | Stale bag snapshot overwrite duplicates items; no server `locked` flag or accept reset on gold edit; `570` lacks `return` |
| `SEC-07` | **CRITICAL** | IP Spoofing / Bypass | `web/includes/security.php:129-147` | `get_client_ip()` trusts `CF-Connecting-IP`/`X-Real-IP`/`X-Forwarded-For` before `REMOTE_ADDR` without proxy allowlist |
| `SEC-08` | **CRITICAL** | Weak Auth / Crypto | `src/database/beardev.java:65`, `src/services/Service.java:1795-1802`, `src/network/MySession.java:122-123`, `web/config/config.php:116` | Plaintext password auth/storage & RAM retention; breaks all game logins if web switches to bcrypt/argon2 |
| `SEC-09` | **HIGH** | Packet Corruption | `src/network/MessageSendCollect.java:86-90`, `src/services_func/Trade.java:279-289` | `doSendMessage()` XORs `msg.getData()` in-place, corrupting shared/broadcast `Message` instances for 2nd+ recipients |
| `SEC-10` | **HIGH** | DoS / OOM / Race | `src/network/Sender.java:31,70-76`, `src/network/Session.java:23-24,159-161`, `src/network/MySession.java:29` | Unbounded outbound queue (slow-client OOM), non-`volatile` `connected`/`sentKey`, shadowed `MySession.sentKey` |
| `SEC-11` | **HIGH** | Concurrency / Leaks | `src/services_func/TransactionService.java:31,45-50,75,149-160`, `src/network/MySession.java:25,95-99`, `src/network/Session.java:17-19` | Unsynchronized `PLAYER_TRADE`/`ANTILOGIN` `HashMap`s, un-shutdown executor, maintenance `trade` NPE, non-atomic `ID_INIT++` |
| `SEC-12` | **HIGH** | Negative Qty Bypass | `src/services/InventoryService.java:201-213`, `src/services_func/Input.java:595-614` | `subQuantityItem()` allows negative `quantity`; `Math.abs(Integer.MIN_VALUE)` stays negative in `BANSLL` |
| `SEC-13` | **HIGH** | Lost Item / Desync | `src/services/GiftCodeService.java:53-86` | Item `457` branch skips `addItemBag()` (silently drops Thỏi vàng); missing empty-bag check & `sendMoney()` |
| `SEC-14` | **HIGH** | Default Credentials | `web/config/config.php:57-58,71-72` | Production profile defaults to `DB_USER = 'root'` and empty `DB_PASS = ''` when secret file/env omitted |
| `SEC-15` | **HIGH** | JDBC Resource Leaks | `src/database/beardev.java:65,104`, `src/database/SuperRankDAO.java:25,34,48,56`, `src/database/ShopDAO.java:23-127`, `src/server/Manager.java:328-695` | `rs` overwritten every login, 4 unclosed `LocalResultSet`s in `SuperRankDAO`, unsafe closes in `ShopDAO`, `32` `ps=` vs `4` closes in `Manager` |
| `SEC-16` | **HIGH** | Race Condition | `web/includes/security.php:435-490,546-556` | Non-atomic read-modify-write JSON state in `web_ddos_guard()` & `rate_limit_hit()` loses bans/attempts under concurrency |
| `SEC-17` | **HIGH** | Unauth NPE / Guards | `src/server/Controller.java:179,434,642,692-693,829` | `cmd -76` lacks `player != null` check; 4 handlers dereference `player.zone` without null checks |
| `SEC-18` | **HIGH** | Thread Leak / Freeze | `src/services/Service.java:2400`, `src/services_func/UseItem.java:2458` | Un-shutdown `SingleThreadExecutor` per Mabư eat; `Thread.sleep(5000)` stalls client `Collector` thread |
| `SEC-19` | **MEDIUM** | Broken Persistence | `src/database/SuperRankDAO.java:119,171,234-238,267-271` | Double-encoded JSON history strings cause silent `ClassCastException` on every read; wrong timestamp in `insertData()` |
| `SEC-20` | **MEDIUM** | State Machine Gap | `web/admin/api_ops.php:1511-1534` | `ops_napthe_action` (`approve`) only rejects `status === 1`, allowing previously rejected (`status = 2`) cards to be credited |
| `SEC-21` | **MEDIUM** | Perf / Memory DoS | `web/includes/rankings.php:66-105` | `get_top_power()` loads every unbanned `player` row (full JSON columns) into PHP RAM with no SQL `LIMIT` |
| `SEC-22` | **MEDIUM** | Weak CSP Header | `web/includes/security.php:37-46` | CSP allows `'unsafe-inline' 'unsafe-eval'` in `script-src`, removing defense-in-depth alongside 162 `innerHTML` sinks in `admin*.js` |
| `SEC-23` | **MEDIUM** | Protocol Desync / NPE | `src/services_func/Trade.java:333,350,369` | `lockTran()` checks sender's client version instead of recipient's; `finally` dereferences `player2.isBot` without null guard |
| `SEC-24` | **MEDIUM** | Validation Bypass | `src/server/Controller.java:896-916` | `createChar()` runs case-sensitive DB lookup & `IGNORE_NAME.equals()` before lowercasing `name.toLowerCase()` |
| `SEC-25` | **MEDIUM** | Input Bounds | `src/services_func/Input.java:299-350,371-425` | `SEND_ITEM_OP`/`GIVE_IT`/`GET_IT` lack `text.length`, `NumberFormatException`, and positive-amount guards; `GET_IT` parses before `isAdmin()` |
| `SEC-26` | **MEDIUM** | Bounds / NPE | `src/services/InventoryService.java:461-462,474-478` | `itemPetBodyToBag()` lacks `player.pet != null` & bounds check; `itemBoxToBodyOrBag()` lacks upper bound on `index` |
| `SEC-27` | **LOW** | Session Key Mismatch | `web/matkhau/index.php:9` vs `web/includes/auth.php:101` | Checks `$_SESSION['user_id']` instead of `$_SESSION['account_id']`; logged-in redirect never fires |
| `SEC-28` | **LOW** | Crypto / Socket Hygiene | `src/network/Session.java:22,117`, `src/network/MessageSendCollect.java:97` | Hardcoded 3-byte pre-handshake XOR key `"NRO"`; swallowed `IOException` leaves dead sockets open until timeout |
| `SEC-29` | **LOW** | Web Config Hygiene | `web/.htaccess:10` | `FilesMatch` blocks `.sql/.log/.ini/.bak/.env/.properties/.py` but omits `jsonl|json|sh|bat|md` (defense-in-depth) |
| `SEC-30` | **LOW** | Thread / Exec / Null | `src/services_func/Input.java:119,137,155,178`, `src/server/ServerManager.java:296,453`, `src/database/beardev.java:70-85` | Raw `new Thread()` for bot spawning; relative `cmd /c start restart_server.bat`; unchecked `getTimestamp()` calls in login |

---

## Detailed Verified Findings & Fix Blueprints

### CRITICAL (8)

#### `SEC-01` — `src/services_func/Input.java:461-481` (`FIND_PLAYER_GIFT_RUBY`)
- **Verified Snippet:**
  ```java
  int phi = (int) (soGem * 0.1); // Tính phí 10%         (:461)
  int tongGem = soGem + phi;     // Tổng cần trừ         (:462)
  if (player.inventory.gem < tongGem) { ... return; }  // (:464)
  player.inventory.gem -= tongGem;                      // (:475)
  int gemThucNhan = (int) (gemNhan * 0.9);              // (:480)
  target.inventory.gem += gemThucNhan;                  // (:481)
  ```
- **Failure / Impact Scenario:** There is no upper bound on `soGem` and no `target != player` check. A large positive `soGem` causes `soGem + phi` to overflow signed 32-bit `int` to a negative value. That bypasses `player.inventory.gem < tongGem`, turns `player.inventory.gem -= tongGem` into a massive credit on the sender, and also credits `gemThucNhan` to the target (unlimited gem duplication, plus overflowing `target.inventory.gem` past `Integer.MAX_VALUE`).
- **Fix Blueprint:**
  ```java
  if (target.id == player.id || soGem <= 0 || soGem > 1_000_000) return;
  long phi = Math.max(1L, soGem / 10L);
  long tongGem = (long) soGem + phi;
  if ((long) player.inventory.gem < tongGem) return;
  player.inventory.gem -= (int) tongGem;
  target.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) target.inventory.gem + (soGem - phi));
  ```

#### `SEC-02` — `src/server/Controller.java:424-426` & `src/data/DataGame.java:528-545`
- **Verified Snippet:**
  ```java
  // Controller.java:424-426 (no player != null auth check!)
  case 66:
      DataGame.sendImageByName(_session, _msg.reader().readUTF());
      break;
  // DataGame.java:528-535
  public static void sendImageByName(MySession session, String imgName) {
      ...
      final byte[] data = FileIO.readFile("data/img_by_name/x" + session.zoomLevel + "/" + imgName + ".png");
  ```
- **Failure / Impact Scenario:** Any unauthenticated TCP client can invoke `cmd 66` with path-traversal segments in `imgName` (or an unvalidated `session.zoomLevel` outside `1..4`) to escape `data/img_by_name/` and read arbitrary `.png` files accessible to the server OS user, exposing private images or server assets and allowing disk I/O probing.
- **Fix Blueprint:**
  ```java
  if (session == null || imgName == null || !imgName.matches("[A-Za-z0-9_.-]{1,64}") || imgName.contains("..")) return;
  int zoom = Math.max(1, Math.min(4, session.zoomLevel));
  Path base = Paths.get("data", "img_by_name", "x" + zoom).toAbsolutePath().normalize();
  Path target = base.resolve(imgName + ".png").normalize();
  if (!target.startsWith(base)) return;
  ```

#### `SEC-03` — `src/services_func/Input.java:495-505,515` (`CHANGE_NAME`)
- **Verified Snippet:**
  ```java
  case CHANGE_NAME -> {
      Player plChanged = (Player) PLAYER_ID_OBJECT.get((int) player.id);
      if (plChanged != null) {
          if (LocalManager.executeQuery("select * from player where name = ?", text[0]).next()) { // :498 leak
              ...
          } else {
              plChanged.name = text[0]; // no isAdmin(), no length/charset check!
              LocalManager.executeUpdate("update player set name = ? where id = ?", plChanged.name, plChanged.id);
  ```
- **Failure / Impact Scenario:** Unlike `BOTITEM`/`GIVE_IT`/`SEND_ITEM_OP`, `CHANGE_NAME` omits `player.isAdmin()` authorization and omits name length/special-character validation (`text[0]` written straight to DB and RAM, risking impersonation or broken client rendering). Both `:498` and `:515` also call `.next()` directly on an unclosed `LocalResultSet`, leaking JDBC connections/statements on every rename attempt.
- **Fix Blueprint:**
  ```java
  if (!player.isAdmin() || text.length < 1 || !text[0].matches("[a-zA-Z0-9]{5,10}")) return;
  LocalResultSet rs = null;
  try {
      rs = LocalManager.executeQuery("select id from player where name = ? limit 1", text[0]);
      if (rs.first()) { Service.gI().sendThongBao(player, "Tên nhân vật đã tồn tại"); return; }
  } finally { if (rs != null) rs.dispose(); }
  ```

#### `SEC-04` — `src/database/PlayerDAO.java:1091-1128` (`subvnd` & `MuaThanhVien`)
- **Verified Snippet:**
  ```java
  public static boolean subvnd(Player player, int num) {
      PreparedStatement ps = null;
      try (Connection con = LocalManager.getConnection();) {
          if (player.getSession().vnd >= num) { } else { return false; }
          ps = con.prepareStatement("update account set vnd = vnd - ? where id = ?");
          ps.setInt(1, num);
          ps.setInt(2, player.getSession().userId);
          ps.executeUpdate();
          player.getSession().vnd -= num;
  ```
- **Failure / Impact Scenario:** Same flaws appear in `MuaThanhVien()` (`:1111-1128`): (1) balance is validated only against stale RAM `session.vnd` with no SQL `AND vnd >= ?` atomic guard — two concurrent requests (or multi-tab/packet race) double-spend `account.vnd` below zero; (2) no `num > 0` guard — a negative `num` credits VND instead of debiting; (3) `ps` is never in `try-with-resources`, leaking a `PreparedStatement` per call.
- **Fix Blueprint:**
  ```java
  if (num <= 0 || player == null || player.getSession() == null) return false;
  try (Connection con = LocalManager.getConnection();
       PreparedStatement ps = con.prepareStatement("UPDATE account SET vnd = vnd - ? WHERE id = ? AND vnd >= ?")) {
      ps.setInt(1, num); ps.setInt(2, player.getSession().userId); ps.setInt(3, num);
      if (ps.executeUpdate() != 1) return false;
      player.getSession().vnd -= num;
      return true;
  }
  ```

#### `SEC-05` — `web/bai-viet.php:35-37` & `web/dien-dan.php:22-24`
- **Verified Snippet:**
  ```php
  // web/bai-viet.php:35-37 (identical bug in web/dien-dan.php:22-24)
  $rl = rate_limit_check('forum_comment', (string)$currentUser['id']);
  if (!$rl['allowed']) {
      $errorMsg = 'Bạn bình luận hơi nhanh! Chờ ' . max(1, (int)$rl['retry_after']) . ' giây nhé.';
  }
  // web/includes/security.php:523,537,539
  return ['blocked' => false, 'remaining' => RATE_LIMIT_MAX_ATTEMPTS, 'retry_after' => 0];
  ```
- **Failure / Impact Scenario:** `rate_limit_check()` returns `'blocked'`, `'remaining'`, and `'retry_after'` — it never defines an `'allowed'` key. In PHP, `!$rl['allowed']` evaluates to `!null === true` (plus emits an undefined-array-key warning in logs). As a result, **100% of logged-in users (including Admins) are permanently blocked from creating forum posts or posting comments**.
- **Fix Blueprint:**
  ```php
  // web/bai-viet.php:36 & web/dien-dan.php:23
  $rl = rate_limit_check('forum_comment', (string)$currentUser['id']); // or 'forum_post'
  if (!empty($rl['blocked'])) {
      $errorMsg = 'Bạn thao tác hơi nhanh! Chờ ' . max(1, (int)$rl['retry_after']) . ' giây nhé.';
  }
  ```

#### `SEC-06` — `src/services_func/Trade.java:63-64,106-119,124-164,470-471`
- **Verified Snippet:**
  ```java
  // Trade():63-64
  this.itemsBag1 = InventoryService.gI().copyItemsBag(player1);
  this.itemsBag2 = InventoryService.gI().copyItemsBag(player2);
  // addItemTrade():106-119 (NOT synchronized, no locked flag, no accept reset, no index bounds!)
  if (pl.equals(this.player1)) { goldTrade1 = quantity; } else { goldTrade2 = quantity; }
  // ...
  item = itemsBag1.get(index); // IOOBE if index < 0 or >= size
  if (item.template.id == 570) { Service.gI().sendThongBao(pl, "Không thể giao dịch Rương Gỗ"); } // NO return!
  // startTrade():470-471
  player1.inventory.itemsBag = itemsBag1; // overwrites real live bag with stale snapshot!
  player2.inventory.itemsBag = itemsBag2;
  ```
- **Failure / Impact Scenario:** Three compounding trade defects: (a) `addItemTrade()` has no server-side `locked` state, does not reset `accept1`/`accept2`, and lacks `synchronized`, allowing a player to modify offered gold/items right as the partner accepts (bait-and-switch); (b) `startTrade()` replaces live `itemsBag` with the copy taken at trade open (`:63-64`), allowing duplication of any item consumed/dropped/transferred while the 180s trade window was open; (c) item `570` (`Rương Gỗ`) warns without returning, and out-of-range `index` throws `IndexOutOfBoundsException`.
- **Fix Blueprint:**
  ```java
  public synchronized void addItemTrade(Player pl, byte index, int quantity) {
      if (this.finished || isLocked(pl) || this.accept1 || this.accept2) return;
      List<Item> bag = pl.equals(this.player1) ? itemsBag1 : itemsBag2;
      if (index != -1 && (index < 0 || index >= bag.size() || !bag.get(index).isNotNullItem())) return;
      if (index != -1 && bag.get(index).template.id == 570) { removeItemTrade(pl, index); return; }
      // On startTrade(): mutate live player.inventory.itemsBag after re-verifying exact items & quantities exist.
  }
  ```

#### `SEC-07` — `web/includes/security.php:129-147` (`get_client_ip`)
- **Verified Snippet:**
  ```php
  function get_client_ip(): string
  {
      $candidates = [];
      if (!empty($_SERVER['HTTP_CF_CONNECTING_IP'])) { $candidates[] = trim((string)$_SERVER['HTTP_CF_CONNECTING_IP']); }
      if (!empty($_SERVER['HTTP_X_REAL_IP']))       { $candidates[] = trim((string)$_SERVER['HTTP_X_REAL_IP']); }
      if (!empty($_SERVER['HTTP_X_FORWARDED_FOR']))  { $parts = explode(',', ...); $candidates[] = trim($parts[0]); }
      if (!empty($_SERVER['REMOTE_ADDR']))           { $candidates[] = trim((string)$_SERVER['REMOTE_ADDR']); }
  ```
- **Failure / Impact Scenario:** Client-controllable forwarding headers are trusted **before** `REMOTE_ADDR` with zero trusted-proxy allowlist. If the origin server is reachable directly (or behind a proxy that forwards client-supplied headers), any client can rotate forged IP headers to bypass `rate_limit_check()` (login/register brute force), evade `web_ddos_guard()`, pollute `admin_audit_log`, or trigger auto-bans against third-party/admin IPs.
- **Fix Blueprint:**
  ```php
  $remote = trim((string)($_SERVER['REMOTE_ADDR'] ?? '127.0.0.1'));
  $trustedProxies = defined('TRUSTED_PROXY_IPS') ? TRUSTED_PROXY_IPS : ['127.0.0.1', '::1'];
  if (in_array($remote, $trustedProxies, true)) {
      // Only then inspect CF-Connecting-IP / X-Real-IP / right-most untrusted X-Forwarded-For hop
  }
  return filter_var($remote, FILTER_VALIDATE_IP) ? $remote : '127.0.0.1';
  ```

#### `SEC-08` — `src/database/beardev.java:65`, `src/services/Service.java:1795-1802`, `src/network/MySession.java:122-123`, `web/config/config.php:116`
- **Verified Snippet:**
  ```java
  // beardev.java:65
  rs = LocalManager.executeQuery("select * from account where username = ? and password = ?", session.uu, session.pp);
  // Service.java:1796-1802
  if (player.getSession().pp.equals(oldPass)) {
      ...
      LocalManager.executeUpdate("update account set password = ? where id = ? and username = ?",
              rePass, player.getSession().userId, player.getSession().uu);
  ```
  ```php
  // web/config/config.php:116
  define('GAME_COMPAT_PLAINTEXT_PASSWORD', true);
  ```
- **Failure / Impact Scenario:** All account passwords are stored and compared in plaintext across both Java and PHP (`web/includes/auth.php:12` supports bcrypt/argon2, yet `config.php:116` disables hashing for Java compatibility). Any database dump or backup leak immediately compromises every account (including admin accounts). Additionally, `MySession` holds plaintext `pp` in heap memory for the entire session, and `Service.changePassword()` lacks `pp != null` and max-length checks.
- **Fix Blueprint:**
  ```java
  // Add jBCrypt/argon2 to Java server; fetch `password` hash by username only:
  // rs = LocalManager.executeQuery("SELECT * FROM account WHERE username = ? LIMIT 1", session.uu);
  // Verify via BCrypt.checkpw(session.pp, storedHash) (with legacy plaintext auto-upgrade on login),
  // clear session.pp = null immediately after login, then set GAME_COMPAT_PLAINTEXT_PASSWORD = false on web.
  ```

---

### HIGH (10)

#### `SEC-09` — `src/network/MessageSendCollect.java:86-90` (compounded by `Trade.java:279-289`)
- **Verified Snippet:**
  ```java
  // MessageSendCollect.java:86-90
  if (session.sentKey()) {
      for (int i = 0; i < data.length; ++i) {
          data[i] = this.writeKey(session, data[i]);
      }
  }
  ```
- **Failure / Impact Scenario:** `doSendMessage()` mutates the caller's `byte[] data` array directly in-place during XOR encryption. When any caller reuses a single `Message` across multiple players (e.g., `Trade.closeTab()` at `Trade.java:279-289`, or `Clan.sendMessageClan()` noted in `TD-39`), the 2nd+ player receives bytes encrypted with the previous player's key stream as well as their own — causing corrupted packets, garbled UI, or disconnects.
- **Fix Blueprint:**
  ```java
  byte[] out = data;
  if (session.sentKey()) {
      out = new byte[data.length];
      for (int i = 0; i < data.length; ++i) out[i] = this.writeKey(session, data[i]);
  }
  dos.write(out);
  ```

#### `SEC-10` — `src/network/Sender.java:31,70-76`, `src/network/Session.java:23-24,159-161`, `src/network/MySession.java:29`
- **Verified Snippet:**
  ```java
  // Sender.java:31,70-76
  this.messages = new LinkedBlockingDeque<Message>(); // unbounded!
  public void sendMessage(Message msg) {
      if (this.session.isConnected()) { this.messages.add(msg); }
  }
  // Session.java:23-24 vs MySession.java:29
  private boolean sentKey;     // NOT volatile (Session.java:23)
  private boolean connected;   // NOT volatile (Session.java:24)
  public boolean sentKey;      // shadows Session.sentKey! (MySession.java:29)
  ```
- **Failure / Impact Scenario:** A slow or stalled client stops reading TCP while game events continue queuing outbound `Message` objects indefinitely into `Sender.messages`, exhausting server JVM heap (OOM DoS). Non-`volatile` `connected`/`sentKey` flags cause cross-thread visibility hazards (and `getNumMessages()` vs `dispose()` NPE race). `MySession.sentKey` silently shadows `Session.sentKey`, so `sendSessionKey()` updates a field that `MessageSendCollect` never reads.
- **Fix Blueprint:**
  ```java
  private static final int MAX_OUTBOUND_QUEUE = 1024;
  this.messages = new LinkedBlockingDeque<>(MAX_OUTBOUND_QUEUE);
  // In sendMessage(): if (!this.messages.offer(msg)) { msg.cleanup(); session.disconnect(); }
  // Make Session.connected and Session.sentKey `volatile`; delete shadowing MySession.sentKey field.
  ```

#### `SEC-11` — `src/services_func/TransactionService.java:31,45-50,75,149-160`, `src/network/MySession.java:25,95-99`, `src/network/Session.java:17-19`
- **Verified Snippet:**
  ```java
  // TransactionService.java:31,45-50,149-150,158-159
  static final Map<Player, Trade> PLAYER_TRADE = new HashMap<>(); // unsynchronized!
  public static TransactionService gI() {
      if (i == null) { i = new TransactionService(); Executors.newSingleThreadExecutor().submit(i); }
      return i;
  }
  // LOCK_TRADE (:149) / ACCEPT (:158): if (Maintenance.isRunning) { trade.cancelTrade(); break; } // no null check!
  // MySession.java:25: private static final Map<String, AntiLogin> ANTILOGIN = new HashMap<>(); // unbounded + unsync!
  // Session.java:17,19: private static int ID_INIT; private final int id = ID_INIT++; // non-atomic!
  ```
- **Failure / Impact Scenario:** Concurrent `HashMap` mutations on `PLAYER_TRADE` (between `Collector` threads and `TransactionService.run()`) and `ANTILOGIN` (every incoming login thread) cause `ConcurrentModificationException`, corrupted buckets, or unbounded memory growth (unique IPs are never evicted from `ANTILOGIN`). `TransactionService.gI()` can spawn duplicate un-shutdown executors under startup contention. Triggering `LOCK_TRADE` or `ACCEPT` during maintenance with no active trade throws `NullPointerException`; `:75` also lacks `pl.zone != null`.
- **Fix Blueprint:**
  ```java
  static final Map<Player, Trade> PLAYER_TRADE = new ConcurrentHashMap<>();
  private static final Map<String, AntiLogin> ANTILOGIN = new ConcurrentHashMap<>(); // + periodic TTL eviction
  private static final AtomicInteger ID_INIT = new AtomicInteger(1); // id = ID_INIT.getAndIncrement()
  // In LOCK_TRADE/ACCEPT: if (trade != null) trade.cancelTrade(); make TransactionService.gI() synchronized & daemon thread.
  ```

#### `SEC-12` — `src/services/InventoryService.java:201-213` & `src/services_func/Input.java:595-614`
- **Verified Snippet:**
  ```java
  // InventoryService.java:201-208
  public void subQuantityItem(List<Item> items, Item item, int quantity) {
      if (item != null) {
          for (Item it : items) {
              if (item.equals(it)) {
                  it.quantity -= quantity; // no quantity <= 0 guard!
  // Input.java:595-596 (BANSLL)
  int sltv = Math.abs(Integer.parseInt(text[0])); // Math.abs(Integer.MIN_VALUE) == -2147483648!
  long cost = (long) sltv * 37000000;
  ```
- **Failure / Impact Scenario:** In Java two's complement, `Math.abs(Integer.MIN_VALUE)` remains negative (`-2147483648`). Passing it to `BANSLL` produces a negative `cost`, bypassing both `ThoiVang.quantity < sltv` and `player.inventory.gold + cost > Inventory.LIMIT_GOLD`. Calling `subQuantityItem(..., Integer.MIN_VALUE)` then wraps `it.quantity` via signed overflow while adding negative `cost` corrupts `player.inventory.gold`.
- **Fix Blueprint:**
  ```java
  // InventoryService.subQuantityItem():
  if (item == null || quantity <= 0) return;
  // Input.BANSLL:
  int sltv = Integer.parseInt(text[0]);
  if (sltv <= 0 || sltv > 1000) { Service.gI().sendThongBao(player, "Số lượng không hợp lệ"); break; }
  ```

#### `SEC-13` — `src/services/GiftCodeService.java:53-86`
- **Verified Snippet:**
  ```java
  case -1 -> { player.inventory.gold = Math.min(player.inventory.gold + (long) quantity, 2000000000L); ... }
  // ... (no Service.gI().sendMoney(player) after -1/-2/-3!)
  Item itemGiftTemplate = ItemService.gI().createNewItem((short) idItem); // wasted lookup!
  if (itemGiftTemplate != null) {
      Item itemGift = new Item((short) idItem);
      if (itemGift.template.type == 0 || ... || itemGift.template.type == 5) {
          if (itemGift.template.id == 457) {
              itemGift.itemOptions.add(new Item.ItemOption(30, 0)); // NEVER calls addItemBag()!
          } else { ... InventoryService.gI().addItemBag(player, itemGift); }
      }
  ```
- **Failure / Impact Scenario:** If a gift code includes item `457` (if matched inside the `type 0..5` branch) it adds option `30` without calling `addItemBag()`, silently losing the item while announcing receipt. More broadly, `GiftCodeService` never checks `getCountEmptyBag(player)` before granting items (silent loss when bag is full), never calls `Service.gI().sendMoney(player)` after crediting gold/gem/ruby (stale client UI), and never validates `quantity > 0`.
- **Fix Blueprint:**
  ```java
  // Require empty bag slots >= non-currency item count before consuming code.
  if (quantity <= 0) continue;
  Item itemGift = ItemService.gI().createNewItem((short) idItem, quantity);
  if (itemGift.template.id == 457) itemGift.itemOptions.add(new Item.ItemOption(30, 0));
  else itemGift.itemOptions = cloneOptions(giftcode.option.get(key));
  InventoryService.gI().addItemBag(player, itemGift);
  // After loop: Service.gI().sendMoney(player); InventoryService.gI().sendItemBags(player);
  ```

#### `SEC-14` — `web/config/config.php:57-58,71-72`
- **Verified Snippet:**
  ```php
  'local' => [ ... 'DB_USER' => 'root', 'DB_PASS' => '', ... ],
  'prod'  => [ ... 'DB_USER' => 'root', 'DB_PASS' => '', ... ],
  ```
- **Failure / Impact Scenario:** Both `local` and `prod` profiles default to MySQL `root` with an empty password. If a production deployment forgets `config.secret.php` or environment variables, the web portal runs over a superuser account with no password — amplifying any SQL injection or host compromise into full database/server takeover.
- **Fix Blueprint:**
  ```php
  'prod' => [
      'DB_USER' => '', // Require explicit env var or config.secret.php (least-privilege user)
      'DB_PASS' => '',
      // Fail closed after profile load if APP_ENV === 'prod' && (DB_USER === 'root' || DB_PASS === '')
  ],
  ```

#### `SEC-15` — `src/database/beardev.java:65,104`, `src/database/SuperRankDAO.java:25,34,48,56`, `src/database/ShopDAO.java:23-127`, `src/server/Manager.java:328-695`
- **Verified Snippet:**
  ```java
  // beardev.java:65 & :104 — overwrites `rs` without disposing first result set on EVERY login!
  rs = LocalManager.executeQuery("select * from account where username = ? and password = ?", session.uu, session.pp);
  ...
  rs = LocalManager.executeQuery("select * from player where account_id = ? limit 1", session.userId);
  // SuperRankDAO.java:25,34,48,56 — missing finally { if (rs != null) rs.dispose(); }
  ```
- **Failure / Impact Scenario:** Every successful login leaks the `account` query's `LocalResultSet` and underlying connection/statement handle. `SuperRankDAO`'s `getPlayerListInRankRange()` and `getPlayerListInRank()` leak 4 `LocalResultSet`s per call. `ShopDAO` closes `rs`/`ps` inside the `try` block instead of `finally`/`try-with-resources`, leaking on any SQL error. `Manager.java` assigns `ps =` **32 times** with only **4** `rs.close()`/`ps.close()` pairs during startup/reload.
- **Fix Blueprint:**
  ```java
  // Dispose previous `rs` before reassignment in beardev.login() (or use two separate try-with-resources blocks).
  // Wrap all SuperRankDAO queries in `try { rs = ...; } finally { if (rs != null) rs.dispose(); }`.
  // Convert ShopDAO and Manager loaders to `try (PreparedStatement ps = ...; ResultSet rs = ps.executeQuery())`.
  ```

#### `SEC-16` — `web/includes/security.php:435-490,546-556`
- **Verified Snippet:**
  ```php
  // web_ddos_guard():452-471 & rate_limit_hit():546-556
  $loaded = json_decode((string)@file_get_contents($rlFile), true); // unlocked read!
  ...
  @file_put_contents($rlFile, json_encode($state), LOCK_EX);          // locked write only!
  ```
- **Failure / Impact Scenario:** Both `web_ddos_guard()` (global `bans` & per-IP rate window) and `rate_limit_hit()` (auth attempt counter) perform an unlocked read, modify the array in memory, and write back with `LOCK_EX`. Concurrent requests race and overwrite each other's increments/bans, allowing parallel brute-force attempts or HTTP bursts to bypass configured limits and lose ban entries.
- **Fix Blueprint:**
  ```php
  $fp = @fopen($file, 'c+');
  if ($fp && flock($fp, LOCK_EX)) {
      $raw = stream_get_contents($fp);
      $data = json_decode($raw ?: '[]', true) ?: [];
      // mutate $data here, then ftruncate($fp, 0); rewind($fp); fwrite($fp, json_encode($data));
      flock($fp, LOCK_UN); fclose($fp);
  }
  ```

#### `SEC-17` — `src/server/Controller.java:179,434,642,692-693,829`
- **Verified Snippet:**
  ```java
  case -76:
      AchievementService.gI().confirmAchievement(player, _msg.reader().readByte()); // :693 no player != null!
      break;
  // Also unchecked player.zone dereferences:
  // :179 isMapHanhTinhThucVat(player.zone.map.mapId)
  // :434 int shenronType = player.zone.shenronType;   (guarded only at :431? verify!)
  // :642 isMapMaBu(player.zone.map.mapId)
  // :829 player.zone.mapInfo(player);
  ```
- **Failure / Impact Scenario:** Sending `cmd -76` before logging in throws a `NullPointerException` (and pollutes controller error counters). Note `:431` guards `player.zone == null` inside `case -66` (verified), whereas `:179` (`case -105`), `:642` (`case -15`), and `:829` (`messageNotMap` `case 13`) dereference `player.zone` directly with no null check during map transitions/disconnects.
- **Fix Blueprint:**
  ```java
  case -76:
      if (player != null) { AchievementService.gI().confirmAchievement(player, _msg.reader().readByte()); }
      break;
  // Guard :179, :642, :829 with `if (player.zone == null || player.zone.map == null) break;`.
  ```
  *(Note: line `434` inside `case -66` IS preceded by `if (player.zone == null) break;` at `:431`; `:179, :642, :693, :829` are the unguarded sites.)*

#### `SEC-18` — `src/services/Service.java:2400` & `src/services_func/UseItem.java:2458`
- **Verified Snippet:**
  ```java
  // Service.java:2400 (sendMabuEat)
  Executors.newSingleThreadExecutor().submit(() -> { ... Functions.sleep(3000); ... });
  // UseItem.java:2458
  try { Thread.sleep(5000); } catch (Exception e) { e.printStackTrace(); }
  ```
- **Failure / Impact Scenario:** `sendMabuEat()` creates a brand-new `SingleThreadExecutor` per Mabư eat event and never calls `.shutdown()`, permanently leaking an OS thread every time (until `OutOfMemoryError`). Meanwhile, `UseItem.java:2458` sleeps 5,000 ms synchronously on the player's `Collector` socket thread, freezing all incoming packets/movement/chat for that session for 5 seconds.
- **Fix Blueprint:**
  ```java
  private static final ScheduledExecutorService DELAY_SCHED = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread t = new Thread(r, "gameplay-delay"); t.setDaemon(true); return t;
  });
  // Replace both with DELAY_SCHED.schedule(() -> { ... }, delayMs, TimeUnit.MILLISECONDS);
  ```

---

### MEDIUM (8)

#### `SEC-19` — `src/database/SuperRankDAO.java:119,171,234-238,267-271`
- **Verified Snippet:**
  ```java
  historyList.add(history.toJSONString()); // :237 & :270 stores JSON Strings, NOT JSONObjects!
  history.put("timestamp", player.superRank.lastPKTime); // :236 wrong timestamp in insertData()
  // readData():119 & loadData():171
  JSONObject history = (JSONObject) obj; // ClassCastException silently swallowed!
  ```
- **Failure / Impact Scenario:** `SuperRank` history is serialized as a JSON array of escaped strings instead of objects. Every load throws `ClassCastException` inside an empty `catch`, silently wiping battle history in both RAM and UI. `insertData()` also saves `lastPKTime` for every historical record instead of `lastTime.get(i)`.
- **Fix Blueprint:**
  ```java
  history.put("event", player.superRank.history.get(i));
  history.put("timestamp", player.superRank.lastTime.get(i));
  historyList.add(history); // store JSONObject directly, not .toJSONString()
  ```

#### `SEC-20` — `web/admin/api_ops.php:1511-1534` (`ops_napthe_action`)
- **Verified Snippet:**
  ```php
  if ((int)$card['status'] === 1) {
      $pdo->rollBack();
      admin_json_response(['ok' => false, 'message' => "Đơn thẻ #{$id} đã được duyệt trước đó."], 422);
  }
  ```
- **Failure / Impact Scenario:** Row locking (`FOR UPDATE`) properly prevents double-approval concurrency races, **however** checking only `status === 1` permits an already-rejected card (`status = 2`) to be later approved and credited via API, violating the terminal rejection state.
- **Fix Blueprint:**
  ```php
  if ((int)$card['status'] !== 0) {
      $pdo->rollBack();
      admin_json_response(['ok' => false, 'message' => "Chỉ có thể duyệt đơn thẻ ở trạng thái chờ duyệt (status=0)."], 422);
  }
  ```

#### `SEC-21` — `web/includes/rankings.php:66-105` (`get_top_power`)
- **Verified Snippet:**
  ```php
  $sql = 'SELECT p.id, p.name, p.gender, p.head, p.clan_id, p.data_point, p.data_inventory, c.NAME AS clan_name ' .
         'FROM player p LEFT JOIN account a ON a.id = p.account_id ... WHERE (a.ban IS NULL OR a.ban = 0)';
  // No LIMIT! Fetches every player row, json_decode()s all rows in PHP, usort()s, then array_slice(..., 0, $limit)
  ```
- **Failure / Impact Scenario:** Unauthenticated traffic hitting `bang-xep-hang.php` forces a full-table scan with large JSON columns loaded into PHP memory on every request, creating severe memory/CPU exhaustion risk as player count grows.
- **Fix Blueprint:**
  ```sql
  -- Add a generated/indexed column `power_cached BIGINT UNSIGNED` (or JSON_EXTRACT virtual index) on `player`, then:
  SELECT p.id, p.name, p.gender, p.power_cached, c.NAME AS clan_name
  FROM player p LEFT JOIN account a ON a.id = p.account_id LEFT JOIN clan c ON c.id = p.clan_id AND p.clan_id >= 0
  WHERE (a.ban IS NULL OR a.ban = 0) ORDER BY p.power_cached DESC LIMIT ?;
  ```
  *(Plus add a 30–60s file/APCu cache for public leaderboard views.)*

#### `SEC-22` — `web/includes/security.php:37-46`
- **Verified Snippet:**
  ```php
  header(
      "Content-Security-Policy: default-src 'self'; " .
      "script-src 'self' 'unsafe-inline' 'unsafe-eval'; " .
  ```
- **Failure / Impact Scenario:** Including both `'unsafe-inline'` and `'unsafe-eval'` in `script-src` neutralizes CSP's protection against reflected/stored/DOM XSS. This matters most on the Admin panel (`web/admin/assets/admin.js`, `admin_data.js`, `admin_ops.js` contain 162 `innerHTML` assignments), where any future escaping slip immediately escalates to full admin session takeover.
- **Fix Blueprint:**
  ```php
  // Migrate inline config/scripts to external files or per-request nonces:
  $nonce = base64_encode(random_bytes(16));
  header("Content-Security-Policy: default-src 'self'; script-src 'self' 'nonce-{$nonce}'; object-src 'none'; base-uri 'self';");
  ```

#### `SEC-23` — `src/services_func/Trade.java:333,350,369`
- **Verified Snippet:**
  ```java
  // Sending itemsTrade1 to player2 (:333) checks player1's version!
  if (player1.getSession().version < 222) { ... }
  // Sending itemsTrade2 to player1 (:350) checks player2's version!
  if (player2.getSession().version < 222) { ... }
  // finally (:369): no null check if dispose() ran concurrently!
  if (player2.isBot) { ... }
  ```
- **Failure / Impact Scenario:** Mixed-version clients (`< 222` vs `>= 222`) decode the wrong integer width (`byte` vs `int`) for item quantity, desynchronizing or crashing the trade preview packet. A concurrent `cancelTrade()`/`dispose()` triggers an NPE in the `finally` block at `:369`.
- **Fix Blueprint:**
  ```java
  // Check recipient's version (`player2` at :333, `player1` at :350) with null-safe helper:
  boolean legacy = recipient != null && recipient.getSession() != null && recipient.getSession().version < 222;
  // In finally: Player p1 = this.player1, p2 = this.player2; if (p2 != null && p2.isBot && pl.equals(p1)) ...
  ```

#### `SEC-24` — `src/server/Controller.java:896-916` (`createChar`)
- **Verified Snippet:**
  ```java
  rs = LocalManager.executeQuery("select * from player where name = ?", name); // :900
  ...
  for (String n : ConstIgnoreName.IGNORE_NAME) {
      if (name.equals(n)) { ... } // :909 case-sensitive!
  }
  if (isNotIgnoreName) {
      created = PlayerDAO.createNewPlayer(session.userId, name.toLowerCase(), (byte) gender, hair); // :916
  }
  ```
- **Failure / Impact Scenario:** Reserved/blocked names stored lowercase in `ConstIgnoreName.IGNORE_NAME` can be bypassed using uppercase or mixed-case input, because `.toLowerCase()` is applied **after** the equality check.
- **Fix Blueprint:**
  ```java
  String normName = name.trim().toLowerCase(Locale.ROOT);
  // Use normName for DB duplicate check, IGNORE_NAME comparison (`name.equalsIgnoreCase(n)`), and createNewPlayer().
  ```

#### `SEC-25` — `src/services_func/Input.java:299-350,371-425`
- **Verified Snippet:**
  ```java
  case SEND_ITEM_OP -> {
      if (player.isAdmin()) {
          int idItemBuff = Integer.parseInt(text[1]); // no text.length / NumberFormatException / >0 check!
          ...
          pBuffItem.inventory.gold = Math.min(pBuffItem.inventory.gold + (long) slItemBuff, Inventory.LIMIT_GOLD);
  case GET_IT -> {
      int id = Integer.parseInt(text[0]); // parses text[0..3] BEFORE checking player.isAdmin()!
  ```
- **Failure / Impact Scenario:** Malformed or negative admin inputs throw uncaught `ArrayIndexOutOfBoundsException`/`NumberFormatException` or subtract gold/gem/ruby and corrupt stacks. Non-admins sending malformed `GET_IT` input trigger parsing exceptions before authorization is checked.
- **Fix Blueprint:**
  ```java
  if (!player.isAdmin()) { Service.gI().sendThongBao(player, "Không đủ quyền hạn!"); break; }
  if (text.length < 5) break;
  try { /* parse + enforce slItemBuff >= 1 && slItemBuff <= 99999 */ }
  catch (NumberFormatException e) { Service.gI().sendThongBao(player, "Dữ liệu số không hợp lệ!"); }
  ```

#### `SEC-26` — `src/services/InventoryService.java:461-462,474-478`
- **Verified Snippet:**
  ```java
  public void itemPetBodyToBag(Player player, int index) {
      Item item = player.pet.inventory.itemsBody.get(index); // no pet/index check!
  }
  public void itemBoxToBodyOrBag(Player player, int index) {
      if (index < 0) { ... return; }
      Item item = player.inventory.itemsBox.get(index); // no upper bound check!
  ```
- **Failure / Impact Scenario:** Crafted or desynced inventory packets with invalid slot indices (or calling `itemPetBodyToBag` with no pet) throw `IndexOutOfBoundsException` or `NullPointerException`.
- **Fix Blueprint:**
  ```java
  if (player == null || player.pet == null || index < 0 || index >= player.pet.inventory.itemsBody.size()) return;
  if (index < 0 || index >= player.inventory.itemsBox.size()) return;
  ```

---

### LOW (4)

#### `SEC-27` — `web/matkhau/index.php:9`
- **Verified:** Checks `if (!empty($_SESSION['user_id']))`, whereas `web/includes/auth.php:101` sets `$_SESSION['account_id']`. Logged-in users are never redirected to `/tai-khoan.php`.
- **Fix:** Replace `$_SESSION['user_id']` with `$_SESSION['account_id']` (and reuse `includes/bootstrap.php` for consistent session hardening).

#### `SEC-28` — `src/network/Session.java:22,117` & `src/network/MessageSendCollect.java:97`
- **Verified:** Pre-handshake XOR key defaults to the static 3-byte literal `"NRO"` (`Session.java:22`); `doSendMessage()` silently catches `IOException` (`MessageSendCollect.java:97`), leaving half-open sockets alive until idle timeout.
- **Fix:** Generate session keys with `SecureRandom` and call `session.disconnect()` inside `doSendMessage()`'s `IOException` catch block (note: changing handshake framing requires client compatibility).

#### `SEC-29` — `web/.htaccess:10`
- **Verified:** `<FilesMatch "\.(sql|log|ini|bak|env|properties|py)$">` omits `jsonl`, `sh`, `bat`, `md`, and dot-files (note `web/admin/logs/.htaccess` already denies all directly, so this is defense-in-depth).
- **Fix:** Extend pattern to `\.(sql|log|jsonl|ini|bak|env|properties|py|sh|bat|md|git.*)$` and ensure Nginx equivalents are deployed if not running Apache.

#### `SEC-30` — `src/services_func/Input.java:119,137,155,178`, `src/server/ServerManager.java:296,453`, `src/database/beardev.java:70-85`
- **Verified:** Admin bot commands spawn raw `new Thread()` instances without a bounded pool; `ServerManager.close()` runs relative `cmd /c start restart_server.bat` (depends on cwd/PATH); `beardev.login()` calls `.getTime()` on `last_time_login`/`last_time_logout`/`create_time` without null checks.
- **Fix:** Reuse a bounded `ExecutorService` for bot spawning, resolve absolute `restart_server.bat` path, and wrap timestamp reads in a null-safe helper defaulting to `0L`.

---

## Verified-Clean Controls (Checked & Excluded — Zero False Positives)

- **`web/admin/api_ops.php:1503-1535` (`ops_napthe_action`):** Properly uses `SELECT ... FOR UPDATE` inside a DB transaction (only `status !== 0` check was missing, logged as `SEC-20`).
- **`web/admin/api_ops.php:1975` (`account_quick_balance`):** Properly clamps via `GREATEST(0, vnd + ?)`.
- **`web/admin/_guard.php:43-58` (`admin_require_api`):** Enforces login, `ban === 0`, `is_admin === 1`, and CSRF token check on `POST`.
- **`web/includes/forum_service.php:370-405` (`forum_render_rich_content`):** Calls `htmlspecialchars()` first and restricts `[GIF:...]`/`[BANNER:...]` embeds to a hardcoded `$mediaMap`.
- **`web/includes/security.php:585-616` (`safe_redirect_target`):** Strict allowlist prevents open redirects on `dang-nhap.php` and `logout.php`.
- **`web/admin/assets/admin.js:1665,1732,1754`:** Uses `.textContent` (safe DOM sink) for modal titles containing usernames/names.
- **`src/database/EventDAO.java`, `TraningDAO.java`, `BossEndgameLogDAO.java`:** Use parameterized queries and `try-with-resources` cleanly (daemon thread in `BossEndgameLogDAO`).
- **`src/server/ServerManager.java:71` (`CLIENTS`) & `src/network/SessionManager.java:12` (`sessions`):** Properly backed by `ConcurrentHashMap` and `CopyOnWriteArrayList`.
- **`src/server/Controller.java:431`:** Properly guards `if (player.zone == null) break;` inside `case -66` *(correction verified before reporting `SEC-17`)*.

---

## Recommended Fix Sequence

1. **Emergency Hotfix (`<1 hr`):** `SEC-01` (infinite gem), `SEC-02` (unauth path traversal), `SEC-03` (`CHANGE_NAME` missing auth), `SEC-04` (`subvnd` race/negative), `SEC-05` (forum 100% broken by `'allowed'` key).
2. **High-Risk Stability & Economy (`half day`):** `SEC-06` (trade dupe/snapshot), `SEC-07` (IP spoofing), `SEC-09` (in-place XOR corruption), `SEC-10` (unbounded `Sender` + shadowed `sentKey`), `SEC-11` (concurrency/NPE), `SEC-12` (`BANSLL` `MIN_VALUE`), `SEC-13` (`GiftCodeService` item `457`/bag/money), `SEC-14` (`prod` root empty pass), `SEC-15` (JDBC leaks), `SEC-16` (locked rate-limit files), `SEC-17` (`cmd -76` & `zone` NPEs), `SEC-18` (thread leak + `Collector` sleep).
3. **Auth Migration & Hardening (`1–2 days`):** `SEC-08` (BCrypt/Argon2 cross-stack migration), `SEC-19`–`SEC-30`.

---

## Deduplication Appendix (`06_` & `#124` Exclusions)

To guarantee zero duplicates, the following previously reported items are **excluded** from the 30 net-new findings above:

- **All 40 `TD-01`–`TD-40` findings** in [`06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md`](file:///d:/Game/SRCGAME/docs/research/06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md) (`ChuyenHoaTrangBi_*`, `CheTaoTrangBiThienSu`, `TrainingService`, `TraThu`, `Boss.java`, `Pet.java`, `ConsignShopManager`, `Zone.java`, `SuperDivineWaterService`, `Mob.java`, `Clan.java`, `WorldMartialArtsTournamentManager`, `TaskService`, `CheTaoTrangBiDaiThienSu`, `Odo`, `BossManager`, etc.).
- **`Input.java:596,603`** (`37M` vs `500M` Thỏi vàng arbitrage) & **`ShopService.java:519,1032-1099`** — reported in `#120`/`#124`. *(Net-new `SEC-12` covers the distinct `Math.abs(Integer.MIN_VALUE)` overflow + `InventoryService.subQuantityItem()` negative qty bug.)*
- **`Input.java:623-630`** (`TANG_NGOC_HONG` checks `ruby`, calls `subGem`, credits `ruby`, no null check on `2002`) — reported in `#120`/`#124`.
- **`src/services_func/Trade.java:456`** (`!player2.isBot` skipping bag add/check) — reported in `#119`/`#124`. *(Net-new `SEC-06` and `SEC-23` cover stale snapshot overwrite, missing lock/accept reset, `570` fallthrough, swapped version checks, and `finally` NPE.)*
- **`src/database/HistoryTransactionDAO.java:88-89,95`** (SQL string concat + unguarded `ps.close()` in `finally`) — reported in `#119`/`#124`.
- **`src/services/PlayerService.java:254`** (`ban = 0` unbans instead of banning) — reported in `#119`/`#124`.
- **`web/config/config.php:63,75` & `WebAdminServer.java:43`** (hardcoded `JAVA_BRIDGE_SECRET`) — reported in `#117`/`#124`. *(Net-new `SEC-14` covers empty-password `root` DB defaults.)*
- **`web/admin/api.php:1631-1656`** (`live_op` mismatch vs `WebAdminApiHandler.java`) — reported in `#117`/`#124`.
- **`src/services/InventoryService.java:753-759`** (Chibi double gold without `2*qty` cap) — reported in `#124`.
- **`src/services_func/UseItem.java:1910-1916`** (`usePorata4()` calling `usePorata3(pl)`) — reported in `#120`/`#124`.
- **`src/server/Manager.java:419-423`** (clan loading bug alongside `Clan.java:408-420`) — reported in `#118`/`#124`.
