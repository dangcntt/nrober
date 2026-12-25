# 06 — Deep Bug, Overflow, Concurrency & Tech Debt Audit (Wave 2 Pass)

> **Scope:** Fresh second-pass static + manual source-verified audit of `d:\Game\SRCGAME\src\` areas **not** covered in Wave 1/2 (`#117`–`#125`), targeting:
> `src/services_dungeon/`, `src/matches/` (beyond `ThachDau`/`SuperRank`), `src/clan/`, `src/shop_ky_gui/`, `src/player/Pet.java`, `src/services/TaskService.java`, `src/map/Zone.java`, `src/map/Map.java`, `src/mob/Mob.java` (outside `817/930`), `src/boss/Boss.java`, `src/boss/Boss_Manager/` & boss subclasses, `src/combine/`, and `item_option_template` vs live code.
>
> **Verification standard:** Every finding below was scanned via Python regex scripts and **manually inspected line-by-line** in the live `.java` source before inclusion. Zero false positives.
>
> **Totals (Net-New Verified Findings):** **40 bugs** — **9 CRITICAL · 12 HIGH · 14 MEDIUM · 5 LOW**

---

## Executive Severity Summary Table

| ID | Severity | Category | File & Line(s) | Summary |
|---|---|---|---|---|
| `TD-01` | **CRITICAL** | Currency / Guard | `src/combine/ChuyenHoaTrangBi_Ngoc.java:91,101,114,136` | Menu asks `5,000 ngọc`, code deducts `2B vàng` with **zero balance/bag/size check** (infinite negative gold) |
| `TD-02` | **CRITICAL** | Currency / Guard | `src/combine/ChuyenHoaTrangBi_Vang.java:98-142` | **Zero gold/bag/size/empty-options check** -> infinite negative gold & IOOBE |
| `TD-03` | **CRITICAL** | Exploit / Dead Code | `src/combine/CheTaoTrangBiThienSu.java:112-128` | Unreachable `else if` branches let `daNC` / `daMM` be **reused infinitely without consumption** |
| `TD-04` | **CRITICAL** | Thread Leak | `src/services_dungeon/TrainingService.java:154-169` | `Executors.newSingleThreadExecutor()` never shut down -> permanent OS thread leak per auto-train login |
| `TD-05` | **CRITICAL** | Thread Leak | `src/matches/TraThu.java:20,28-34` | `Executors.newSingleThreadExecutor()` never shut down -> permanent OS thread leak per revenge duel |
| `TD-06` | **CRITICAL** | CPU / Freeze | `src/boss/Boss.java:900-922` | `while (prepareBom)` busy-wait spin loop burns **100% CPU for 2.5s** with zero sleep |
| `TD-07` | **CRITICAL** | Combat Exploit | `src/player/Pet.java:377-385` | `PROTECT`-mode pet `HAKAI` unconditionally executes (`setDie`) players `<1B HP` ignoring range, PK, KI, cooldown |
| `TD-08` | **CRITICAL** | Concurrency / Data Loss | `src/shop_ky_gui/ConsignShopManager.java:31,34-46` | Unsynchronized `listItem` CME **after `TRUNCATE`** + no txn + unclosed `Statement` -> **total consignment wipe** |
| `TD-09` | **CRITICAL** | Dupe / Race | `src/map/Zone.java:334,364-370,391` | `picked` flag always `false` inside `synchronized(itemMap)` -> item-duplication race window |
| `TD-10` | **HIGH** | Logic / Stats | `src/services_dungeon/SuperDivineWaterService.java:78-91` | `mob.point.dame` assigned `totalHp` and `mob.point.maxHp` assigned `totalDamage` (swapped in all 3 cases) |
| `TD-11` | **HIGH** | Int Truncation | `src/mob/Mob.java:149` | `lvMob > 0` cap formula produces **`0` damage** whenever `maxHp > 20,000,000` |
| `TD-12` | **HIGH** | Bag Guard | `src/combine/TaiTaoCapsuleKichHoat.java:96-116` | Deducts `2B` gold + materials without `getCountEmptyBag()` check; stacked inputs cause silent item loss |
| `TD-13` | **HIGH** | NPE / Overflow | `src/combine/NangCapVatPham.java:248,250,267,269,271` | Missing null checks on `option`/`optionLevel` (after gold deducted) + `int` overflow on `param * 10 / 100` |
| `TD-14` | **HIGH** | Int Overflow | `src/boss/vo_dai_hat_mit/DeathOrAliveArena.java:97` | `hpMax / 100 * (100 + |id| - 82)` overflows signed `int` when `playerAtt.nPoint.hpMax >= 1,867,377,090` |
| `TD-15` | **HIGH** | Div-by-Zero / NPE | `src/boss/MajinBuu_12h/Mabu.java:174,188` | `/ ((secondsRest - 3) * 1000)` divides by zero if `secondsRest == 3`; null `plAtt` & `zoneFinal` |
| `TD-16` | **HIGH** | Logic Tautology | `src/boss/Boss.java:635-637` | De Morgan bug (`||` instead of `&&`) makes boss-die map filter **always true** |
| `TD-17` | **HIGH** | Loop / Packet | `src/boss/Boss_Manager/BossManager.java:458-460,507-513` | `try` outside `for` aborts remaining bosses on 1 error (swallowed); 2-pass `-96` count/list mismatch |
| `TD-18` | **HIGH** | Invalid JSON / Leak | `src/clan/Clan.java:343,348-375,402,407-432,437-444,495` | `thongTinLeader` omits quotes around `name` (invalid JSON); double `ps.close()` w/ null-NPE; `deleteDB` leaks `ps` |
| `TD-19` | **HIGH** | Concurrency | `src/clan/Clan.java:31,185,193-198,214,224,232,240-265,303,318,383` | Unsynchronized `members`/`membersInGame`/`clanMessages` CME/IOOBE + non-atomic `NEXT_ID++` |
| `TD-20` | **HIGH** | Concurrency / Tick | `src/map/Zone.java:222-267` | Unsynchronized zone lists + `udPlayer()` lacks bounds guard & try-catch (IOOBE aborts zone tick) |
| `TD-21` | **HIGH** | Concurrency / IOOBE | `src/matches/giai_dau/WorldMartialArtsTournamentManager.java:23-25,45,100,118,161-165,213,248-255` | Unsynchronized `ArrayList`s, `chatText.clear()` race, null zone/player, `tournamentNames[-1]` crash |
| `TD-22` | **MEDIUM** | Thread / Tick | `src/map/Map.java:57-59,187-196` | Unclosed per-`Map` `ScheduledExecutorService`, `5000ms` vs `1s` comment drift, unsynchronized `bots`/`players` |
| `TD-23` | **MEDIUM** | Concurrency / NPE | `src/matches/giai_dau/DeathOrAliveArenaManager.java:15,39-44,57` & `The23rdMartialArtCongressManager.java:17,41-46,61,69` | Unsynchronized static `ArrayList`s + `plCheck()` null-player NPE |
| `TD-24` | **MEDIUM** | Threads / NPE | `src/matches/dai_hoi_vo_thuat/WorldMartialArtsTournament.java:47` & `The23rdMartialArtCongressService.java:48,71-74` | Raw `new Thread` per match + unchecked `getMapWithRandZone()` null dereference |
| `TD-25` | **MEDIUM** | Thread / NPE | `src/player/Pet.java:102-116` | Raw `new Thread` on `goHome()` + unchecked `this.zone` NPE after 2s sleep |
| `TD-26` | **MEDIUM** | Int Truncation | `src/mob/Mob.java:841,956,1081,1106,1117` | 5 more `(int)(base * 1.15)` Cỏ 4 lá truncations (`0%` bonus when `base=1`, `+10%` vs `+15%` when `base=10`) |
| `TD-27` | **MEDIUM** | Dead Code / NPE | `src/mob/Mob.java:1038-1052,1046,1083` | `rate = (int)(1 * 0.85) == 0` & `rate1 = 115` computed then ignored; unguarded `player.setClothes` |
| `TD-28` | **MEDIUM** | Overflow / Perf | `src/mob/Mob.java:192-194,240,246` | Double `getTiemNangForPlayer()` call, dead `realDamage`, and `(int) calSucManhTiemNang(...)` `long->int` truncation |
| `TD-29` | **MEDIUM** | Int Truncation | `src/boss/khi_gas/DrLychee.java:63` & `src/boss/khi_gas/Hatchiyack.java:62` | `damage -= damage / 100 * (level / 10 \| 5)` gives `0%` DR at low level; unclamped if `level` high |
| `TD-30` | **MEDIUM** | Int Division / NPE | `src/boss/Tau_PayPay/TaoPaiPai.java:36,41` | `damage <= 100` then `/ Util.nextInt(500, 1000)` always yields `0`; unchecked `plAtt` |
| `TD-31` | **MEDIUM** | Wrong Option / Crash | `src/combine/CheTaoTrangBiThienSu.java:70-72,78-86,97,153-154` | Lucky roll adds `opt 15` instead of `41`; hardcoded `tilemacdinh = 100` (+100% unclamped); raw `.findFirst().get()` |
| `TD-32` | **MEDIUM** | Desync / Tooltip | `src/combine/DoiSachTuyetKy.java:43,91-118,136-148` & `CheTaoCuonSachCu.java:86-109` | Missing `sendItemBags(player)`; `"X5 tỷ lệ"` tooltip contradicts code (`13.33%` effective vs `0%`) |
| `TD-33` | **MEDIUM** | Desync / NPE | `src/combine/HocTuyetKy.java:84-90` | Missing `sendMoney(player)` after subtracting `99` gem & `10M` gold; unchecked `findSkillTemplate` |
| `TD-34` | **MEDIUM** | Dead Item Options | `Baby.java:52`, `ItemService.java:876+`, `CheTaoTrangBiThienSu.java:97` | Live-dropped options **`204`**, **`206`**, **`207`**, **`15`** have **zero combat/drop readers** in `src/` |
| `TD-35` | **MEDIUM** | Concurrency / NPE | `src/services/TaskService.java:617,654` | Unchecked `player.zone.getPlayers()` + live unsynchronized list iteration during mob kills |
| `TD-36` | **LOW** | Bag Guard | `src/combine/CheTaoTrangBiDaiThienSu.java:101-104` | No explicit `getCountEmptyBag()` or `addItemBag()` boolean check before consuming materials |
| `TD-37` | **LOW** | Packet Order | `src/boss/Boss_mini/Odo.java:94-96` | Sends `sendInfoHpMpMoney(pl)` *before* applying `pl.injured(null, subHp, true, false)` |
| `TD-38` | **LOW** | NPE Guard | `src/boss/Boss_Manager/BossManager.java:496` | `findBossClone()` calls `player.zone.getBosses()` without null-checking `player.zone` |
| `TD-39` | **LOW** | NPE / Shared Msg | `src/clan/Clan.java:148-159,185-188` | `addSMTNClan()` lacks `plOri.zone != null`; `sendMessageClan()` shares 1 `Message` across players & no `pl != null` |
| `TD-40` | **LOW** | Tech Debt / Clamp | `ChuyenHoaTrangBi_*.java:66,115,128-133`, `Zone.java:169`, `SuperDivineWaterService.java:101`, `TrainingService.java:149` | Unclamped `Math.pow(1.1, lv)` `(int)` cast, dead `if (id==72)` branch, `System.err.println` in tick loop, unguarded `player.zone` |

---

## Detailed Verified Findings & Fix Blueprints

### CRITICAL (9)

#### `TD-01` — `src/combine/ChuyenHoaTrangBi_Ngoc.java:91,101,114,136`
- **Verified Snippet:**
  ```java
  npcSay.append("|2|Cần 5000 ngọc"); // :91
  // ...
  public static void thucHienChuyenHoa(Player player) {
      Item trangBiGoc = player.combineNew.itemsCombine.get(0);
      Item trangBiCanChuyenHoa = player.combineNew.itemsCombine.get(1);
      int goldChuyenHoa = 2_000_000_000; // :101
      // ...
      int chisogoc = trangBiCanChuyenHoa.itemOptions.get(0).param; // :114
      // ...
      player.inventory.gold -= goldChuyenHoa; // :136 (NO balance or bag check!)
  ```
- **Root Cause:** Copy-pasted from `ChuyenHoaTrangBi_Vang` without switching currency to gem or adding validation in `thucHienChuyenHoa()`.
- **Impact:** Players advertised a 5,000-gem transfer instead get charged `2B` gold — and with `0` gold their balance goes arbitrarily negative (`-2B`, `-4B`, ...). Empty `itemsCombine` or `itemOptions` throws IOOBE.
- **Fix Blueprint:**
  ```java
  if (player.combineNew.itemsCombine.size() != 2 || InventoryService.gI().getCountEmptyBag(player) < 1) return;
  if (player.inventory.getGem() < 5000) { Service.gI().sendThongBao(player, "Không đủ 5000 ngọc"); return; }
  if (trangBiCanChuyenHoa.itemOptions.isEmpty()) return;
  player.inventory.subGem(5000); // replace gold -= goldChuyenHoa
  // clamp chisogoc with Math.min(Integer.MAX_VALUE, ...)
  ```

#### `TD-02` — `src/combine/ChuyenHoaTrangBi_Vang.java:98-142`
- **Verified Snippet:**
  ```java
  public static void thucHienChuyenHoa(Player player) {
      Item trangBiGoc = player.combineNew.itemsCombine.get(0);
      Item trangBiCanChuyenHoa = player.combineNew.itemsCombine.get(1);
      int goldChuyenHoa = 2_000_000_000;
      // ...
      player.inventory.gold -= goldChuyenHoa; // :136 (NO check!)
  ```
- **Root Cause:** Same missing guards as `TD-01` — `showInfoCombine()` isn't re-validated during execution.
- **Impact:** Free gear transfers with `0` gold (negative gold exploit), silent bag overflow loss, IOOBE on empty lists.
- **Fix Blueprint:**
  ```java
  if (player.combineNew.itemsCombine.size() != 2 || InventoryService.gI().getCountEmptyBag(player) < 1) return;
  if (player.inventory.gold < goldChuyenHoa) { Service.gI().sendThongBao(player, "Không đủ vàng"); return; }
  if (trangBiCanChuyenHoa.itemOptions.isEmpty()) return;
  if (!InventoryService.gI().addItemBag(player, newItem)) return;
  player.inventory.gold -= goldChuyenHoa;
  ```

#### `TD-03` — `src/combine/CheTaoTrangBiThienSu.java:112-128`
- **Verified Snippet:**
  ```java
  if (mTS != null && daMM != null && daNC != null && CtVip != null) {
      // sub CtVip, daNC, mTS, daMM
  } else if (CtVip != null && mTS != null) {              // <--- ALWAYS MATCHES FIRST!
      // sub CtVip, mTS ONLY
  } else if (CtVip != null && mTS != null && daNC != null) { // <--- UNREACHABLE!
      // sub CtVip, mTS, daNC
  } else if (CtVip != null && mTS != null && daMM != null) { // <--- UNREACHABLE!
      // sub CtVip, mTS, daMM
  }
  ```
- **Root Cause:** The weaker 2-item condition (`CtVip != null && mTS != null`) precedes the 3-item conditions in the `else if` chain.
- **Impact:** Supplying `daNC` (upgrade stone) OR `daMM` (luck stone) individually grants its full bonus **without ever consuming the stone** — infinite free reuse.
- **Fix Blueprint:**
  ```java
  if (CtVip != null) InventoryService.gI().subQuantityItemsBag(player, CtVip, 1);
  if (mTS != null)   InventoryService.gI().subQuantityItemsBag(player, mTS, 999);
  if (daNC != null)  InventoryService.gI().subQuantityItemsBag(player, daNC, 1);
  if (daMM != null)  InventoryService.gI().subQuantityItemsBag(player, daMM, 1);
  ```

#### `TD-04` — `src/services_dungeon/TrainingService.java:154-169`
- **Verified Snippet:**
  ```java
  Executors.newSingleThreadExecutor().submit(() -> {
      try {
          player.inventory.subGem(1);
          Thread.sleep(1000);
          if (player.zone == null) { return; }
          // ...
      } catch (InterruptedException e) {}
  }, "Luyện Tập");
  ```
- **Root Cause:** Creates an unbounded new single-thread `ExecutorService` on every auto-train login and **never calls `.shutdown()`**. Also deducts gem *before* checking `player.zone == null` and never calls `sendMoney` on early return.
- **Impact:** Every qualifying login leaks 1 permanent OS thread until `OutOfMemoryError: unable to create native thread`.
- **Fix Blueprint:**
  ```java
  private static final ScheduledExecutorService TRAIN_SCHED = Executors.newSingleThreadScheduledExecutor();
  // inside tnsmLuyenTapUp():
  if (player.zone == null) return;
  player.inventory.subGem(1);
  TRAIN_SCHED.schedule(() -> applyOfflineTrain(player, tnsm, time), 1, TimeUnit.SECONDS);
  ```

#### `TD-05` — `src/matches/TraThu.java:20,28-34`
- **Verified Snippet:**
  ```java
  if (!p1.zone.equals(p2.zone)) { ... } // :20 no null check
  Executors.newSingleThreadExecutor().submit(() -> {
      try { Thread.sleep(3000); } catch (InterruptedException e) {}
      super.start();
  });
  ```
- **Root Cause:** Spawns an un-shutdown `SingleThreadExecutor` per revenge duel.
- **Impact:** Permanent OS thread leak on every `TraThu` start; NPE if `p1.zone` or `p2.zone` is null.
- **Fix Blueprint:**
  ```java
  private static final ScheduledExecutorService TRATHU_SCHED = Executors.newSingleThreadScheduledExecutor();
  if (p1 == null || p2 == null || p1.zone == null || p2.zone == null) return;
  TRATHU_SCHED.schedule(() -> super.start(), 3, TimeUnit.SECONDS);
  ```

#### `TD-06` — `src/boss/Boss.java:900-922`
- **Verified Snippet:**
  ```java
  while (prepareBom) {
      if (Util.canDoWithTime(lastTime, 2500)) {
          setDie(this);
          die(plAtt);
          // ... damage mobs & players
          prepareBom = false;
      }
  }
  ```
- **Root Cause:** Busy-wait polling loop with no `Thread.sleep` or scheduled callback.
- **Impact:** Pins 1 CPU core at **100% for 2,500 ms** on every boss self-destruct and freezes the calling thread (blocking the entire `BossManager` or combat worker for 2.5s).
- **Fix Blueprint:**
  ```java
  // Schedule explosion on a shared ScheduledExecutorService instead of spinning:
  BOM_SCHEDULER.schedule(() -> {
      try { explodeBom(plAtt); } finally { prepareBom = false; }
  }, 2500, TimeUnit.MILLISECONDS);
  ```

#### `TD-07` — `src/player/Pet.java:377-385`
- **Verified Snippet:**
  ```java
  if ((this.typePet == 2 || this.typePet == 4 || this.typePet == 5)
          && Util.isTrue(1, 5)
          && playerAttack.nPoint.hp < 1_000_000_000
          && !playerAttack.nPoint.islinhthuydanhbac
          && !playerAttack.isBoss) {
      playerAttack.setDie(this);
      Service.gI().chat(this, "HAKAI " + playerAttack.name + "!");
      Service.gI().sendThongBao(playerAttack, "Bạn đã bị Hakai!");
  }
  ```
- **Root Cause:** Placed *before* range (`disToPlayer <= ARANGE_ATT_SKILL1`), cooldown, KI, PK-mode, and `isDie()` checks inside `Pet.update()` (`PROTECT` branch).
- **Impact:** Any `typePet` 2/4/5 pet in `PROTECT` mode has a 20%-per-tick cross-map instant execution against players below `1B HP` — bypassing HP, defense, shields, and skill cooldowns.
- **Fix Blueprint:**
  ```java
  if (disToPlayer <= ARANGE_ATT_SKILL1 && !playerAttack.isDie()
          && playerAttack.zone == this.zone && canAttack()
          && SkillService.gI().canUseSkillWithCooldown(this)
          && this.typePet == 2 && Util.isTrue(1, 20) && playerAttack.nPoint.hp < playerAttack.nPoint.hpMax / 5) {
      // apply bounded damage or Hakai only with explicit cooldown + PK check
  }
  ```

#### `TD-08` — `src/shop_ky_gui/ConsignShopManager.java:31,34-46`
- **Verified Snippet:**
  ```java
  public List<ConsignItem> listItem = new ArrayList<>(); // :31
  public void save() {
      try (Connection con = LocalManager.getConnection();) {
          Statement s = con.createStatement(); // :35 NOT in try-with-resources!
          s.execute("TRUNCATE shop_ky_gui");
          for (ConsignItem it : this.listItem) { ... } // :37 CME if mutated concurrently!
  ```
- **Root Cause:** Wave 1 (`#124`) flagged `TRUNCATE` + `String.format` SQLi; **net-new root compounding hazard**: `listItem` is an unsynchronized `ArrayList` iterated during `save()` with **no transaction** and an **unclosed `Statement`**.
- **Impact:** If any player buys/lists/cancels while `save()` runs right after `TRUNCATE`, `ConcurrentModificationException` aborts mid-loop — **permanently erasing every remaining consigned item in MySQL** and leaking `Statement`.
- **Fix Blueprint:**
  ```java
  List<ConsignItem> snapshot;
  synchronized (this.listItem) { snapshot = new ArrayList<>(this.listItem); }
  try (Connection con = LocalManager.getConnection()) {
      con.setAutoCommit(false);
      // DELETE + batched PreparedStatement INSERT from snapshot, then con.commit();
  }
  ```

#### `TD-09` — `src/map/Zone.java:334,364-370,391`
- **Verified Snippet:**
  ```java
  boolean picked = false; // :334
  // ... (addItemBag succeeds, sendMessage succeeds)
  if (picked) { // :364 — ALWAYS FALSE!
      if (itemMap.itemTemplate.id != 74) {
          itemMap.isPickedUp = true;
      }
  }
  // ...
  picked = true; // :391 — TOO LATE!
  ```
- **Root Cause:** `picked = true` is placed *after* the `if (picked)` block and after releasing `synchronized (itemMap)` (and `getItemMapByItemMapId()` at `:324` is unsynchronized).
- **Impact:** `itemMap.isPickedUp` is **never set to `true`**. Two concurrent threads grabbing the same `itemMap` reference before `removeItemMap()` can sequentially enter `synchronized (itemMap)` and duplicate the item (always repeatable on persistent ground items `74`/`78`).
- **Fix Blueprint:**
  ```java
  if (InventoryService.gI().addItemBag(player, item)) {
      if (itemMap.itemTemplate.id != 74) {
          itemMap.isPickedUp = true;
      }
      // send packet + removeItemMap(itemMap)
  }
  ```

---

### HIGH (12)

#### `TD-10` — `src/services_dungeon/SuperDivineWaterService.java:78-91`
- **Verified Snippet:**
  ```java
  case 26:
      mob.point.dame = (int) Math.min(totalHp * 150 / 100, 2_147_483_647L);
      mob.point.maxHp = (int) Math.min(totalDamage * 150 / 100, 2_147_483_647L);
      break; // Same swap in case 25 and default!
  ```
- **Root Cause:** `totalHp` and `totalDamage` are swapped across all 3 `switch` branches.
- **Impact:** Super Divine Water mobs deal massive `hpMax/2` damage (one-shotting players) and die in 1 hit (`dame/2` HP).
- **Fix Blueprint:**
  ```java
  mob.point.maxHp = (int) Math.min(totalHp * 150 / 100, 2_147_483_647L);
  mob.point.dame  = (int) Math.min(totalDamage * 150 / 100, 2_147_483_647L);
  // apply identically to case 25 and default
  ```

#### `TD-11` — `src/mob/Mob.java:149`
- **Verified Snippet:**
  ```java
  if (!dieWhenHpFull && !isBigBoss() && !MapService.gI().isMapPhoBan(this.zone.map.mapId)
          && this.lvMob > 0 && plAtt != null && plAtt.charms.tdOaiHung < System.currentTimeMillis()) {
      damage = (int) ((this.point.maxHp <= 20_000_000 ? this.point.maxHp * 1 : 2) * (10.0 / 100));
  ```
- **Root Cause:** Typo in ternary fallback (`2` instead of `20_000_000`).
- **Impact:** For any super-mob (`lvMob > 0`) with `maxHp > 20,000,000`, `(int)(2 * 0.1) == 0` — players without `tdOaiHung` charm deal **0 damage** permanently.
- **Fix Blueprint:**
  ```java
  long baseCap = Math.min(this.point.maxHp, 20_000_000L);
  damage = (int) Math.max(1L, baseCap / 10L);
  ```

#### `TD-12` — `src/combine/TaiTaoCapsuleKichHoat.java:96-116`
- **Verified Snippet:**
  ```java
  player.inventory.gold -= GOLD_TAI_TAO;
  removeItem(player, KHOANG_TAI_CHE_ID, REQUIRED_KHOANG);
  removeItem(player, CAPSULE_ID, REQUIRED_CAPSULE);
  // ...
  InventoryService.gI().addItemBag(player, newItem); // return value ignored!
  ```
- **Root Cause:** Never checks `getCountEmptyBag(player)` before consuming gold & materials. If a player has stacked inputs (`>3` Khoáng / `>1` Capsule), removing 3+1 does **not** free any bag slot.
- **Impact:** Full-bag players lose `2B` gold + materials and receive nothing.
- **Fix Blueprint:**
  ```java
  if (InventoryService.gI().getCountEmptyBag(player) < 1) {
      Service.gI().sendThongBao(player, "Cần ít nhất 1 ô trống hành trang!");
      return;
  }
  ```

#### `TD-13` — `src/combine/NangCapVatPham.java:248,250,267,269,271`
- **Verified Snippet:**
  ```java
  if (Util.isTrue(player.combineNew.ratioCombine, 100)) {
      option.param += (option.param * 10 / 100) < 1 ? 1 : (option.param * 10 / 100);
      if (option2 != null) {
          option2.param += (option2.param * 10 / 100) < 1 ? 1 : (option2.param * 10 / 100);
      }
  ```
- **Root Cause:** `option` is never null-checked (unlike `option2`), and `option.param * 10` multiplies in `int` before dividing by `100`. Same on downgrade (`:267-271`, `optionLevel.param--`).
- **Impact:** NPE **after** `player.inventory.gold -= gold` (`:230`) on items without base opts `{0,6,7,14,22,23,47}`; signed `int` overflow if `param > 214,748,364`.
- **Fix Blueprint:**
  ```java
  if (option == null) { Service.gI().sendThongBao(player, "Vật phẩm không hợp lệ!"); return; }
  long delta = Math.max(1L, (long) option.param * 10L / 100L);
  option.param = (int) Math.min(Integer.MAX_VALUE, (long) option.param + delta);
  ```

#### `TD-14` — `src/boss/vo_dai_hat_mit/DeathOrAliveArena.java:97`
- **Verified Snippet:**
  ```java
  this.nPoint.hpMax = playerAtt.nPoint.hpMax / 100 * (100 + ((int) Math.abs(this.id) - 82));
  ```
- **Root Cause:** `nPoint.hpMax` is `int` (`NPoint.java:70`). With `BossID` values `-93`..`-97` (`DRACULA`..`THO_DAU_BAC`), multiplier is `111`..`115`.
- **Impact:** Overflows signed `int` at `hpMax >= 1,867,377,090` (endgame HP cap), wrapping boss HP negative.
- **Fix Blueprint:**
  ```java
  long mult = 100L + (Math.abs(this.id) - 82L);
  this.nPoint.hpMax = (int) Math.min(2_147_483_647L, (long) playerAtt.nPoint.hpMax * mult / 100L);
  ```

#### `TD-15` — `src/boss/MajinBuu_12h/Mabu.java:174,188`
- **Verified Snippet:**
  ```java
  this.percent = (int) (elapsedTime * 100 / ((secondsRest - 3) * 1000)); // :174
  if (percent <= 100) { Service.gI().SendMabu(this.zoneFinal, this.percent); }
  // ...
  if (plAtt.isPl() && Util.isTrue(1, 5)) { ... } // :188 no null check
  ```
- **Root Cause:** Unchecked denominator `(secondsRest - 3) * 1000` (also `int` math); missing null checks on `zoneFinal` and `plAtt`.
- **Impact:** `ArithmeticException: / by zero` if `secondsRest == 3`; NPE on DoT/env damage or null `zoneFinal`.
- **Fix Blueprint:**
  ```java
  long denom = Math.max(1000L, (long) (secondsRest - 3) * 1000L);
  this.percent = (int) Math.min(100L, elapsedTime * 100L / denom);
  if (this.zoneFinal != null) Service.gI().SendMabu(this.zoneFinal, this.percent);
  if (plAtt != null && plAtt.isPl() && Util.isTrue(1, 5)) { ... }
  ```

#### `TD-16` — `src/boss/Boss.java:635-637`
- **Verified Snippet:**
  ```java
  if (plKill != null
          && (this.zone.map.mapId != 140 || !MapService.gI().isMapMaBu(this.zone.map.mapId)
          || !MapService.gI().isMapDoanhTrai(this.zone.map.mapId)
          || !MapService.gI().isMapBanDoKhoBau(this.zone.map.mapId))) {
  ```
- **Root Cause:** De Morgan error — using `||` instead of `&&` across negated predicates.
- **Impact:** Condition is **always `true`** for every map, spamming global kill notifications even for dungeon/MaBu/map 140 bosses.
- **Fix Blueprint:**
  ```java
  int mapId = this.zone != null && this.zone.map != null ? this.zone.map.mapId : -1;
  if (plKill != null && mapId != 140 && !MapService.gI().isMapMaBu(mapId)
          && !MapService.gI().isMapDoanhTrai(mapId) && !MapService.gI().isMapBanDoKhoBau(mapId)) {
  ```

#### `TD-17` — `src/boss/Boss_Manager/BossManager.java:458-460,507-513`
- **Verified Snippet:**
  ```java
  msg.writer().writeByte((int) bosses.stream().filter(...).count()); // :458
  for (int i = 0; i < bosses.size(); i++) { ... }                    // :459 (separate pass!)
  // ...
  try {
      for (Boss boss : this.bosses) { boss.update(); } // :507-510 (try OUTSIDE for!)
  } catch (Exception ignored) {}
  ```
- **Root Cause:** (a) One boss throwing in `update()` aborts the loop for all subsequent bosses and hides the stack trace (`GasDestroyManager.java:24-37` already wraps per-boss); (b) `showListBoss` computes header count and body in 2 separate reads.
- **Impact:** Silent boss freezes across the server + malformed `-96` client packets during concurrent boss spawn/despawn.
- **Fix Blueprint:**
  ```java
  for (Boss boss : this.bosses) {
      try { boss.update(); } catch (Exception e) { Logger.logException(BossManager.class, e); }
  }
  // In showListBoss(): filter once into List<Boss> visible = ..., writeByte(visible.size()), iterate visible.
  ```

#### `TD-18` — `src/clan/Clan.java:343,348-375,402,407-432,437-444,495`
- **Verified Snippet:**
  ```java
  String thongTinLeader = "[" + getLeader().id + "," + getLeader().name + "," + ... + "]"; // :343,402,495
  // ...
  ps.close(); // :365 / :423
  } finally {
      ps.close(); // :370 / :428 — NPE if prepareStatement threw!
  }
  ```
- **Root Cause:** Unquoted `getLeader().name` breaks JSON syntax (distinct from `#124`'s `thanhTichBDKB` column bug); `ps` is double-closed without null-check; `deleteDB()` (`:437-444`) leaks `ps` on exception.
- **Impact:** Any JSON parser reading `clan.thongTinLeader` throws parse error; connection pool statements leak on SQL errors; `finally` NPE masks root DB exceptions.
- **Fix Blueprint:**
  ```java
  JSONArray leaderArr = new JSONArray();
  ClanMember l = getLeader();
  leaderArr.add(l.id); leaderArr.add(l.name); leaderArr.add(l.head); leaderArr.add(l.body); leaderArr.add(l.leg);
  String thongTinLeader = leaderArr.toJSONString();
  // Use try (Connection con = ...; PreparedStatement ps = ...) everywhere (remove manual finally ps.close()).
  ```

#### `TD-19` — `src/clan/Clan.java:31,185,193-198,214,224,232,240-265,303,318,383`
- **Verified Snippet:**
  ```java
  public static int NEXT_ID = 0; // :31 — non-atomic NEXT_ID++ in constructor
  this.members = new ArrayList<>();        // :94
  this.membersInGame = new ArrayList<>();  // :95
  this.clanMessages = new ArrayList<>();   // :96
  ```
- **Root Cause:** All three clan lists are unsynchronized `ArrayList`s mutated across packet threads while iterated via `for-each` and indexed loops (`getCurrClanMessages()` `:214` copies `0..19` while `addClanMessage()` `:193-198` inserts at `0` and removes tail).
- **Impact:** `ConcurrentModificationException` / `IndexOutOfBoundsException` on clan chat/join/leave/save; duplicate clan IDs on simultaneous clan creation.
- **Fix Blueprint:**
  ```java
  public static final AtomicInteger NEXT_ID = new AtomicInteger(0);
  this.members = new CopyOnWriteArrayList<>();
  this.membersInGame = new CopyOnWriteArrayList<>();
  this.clanMessages = Collections.synchronizedList(new ArrayList<>());
  ```

#### `TD-20` — `src/map/Zone.java:222-267`
- **Verified Snippet:**
  ```java
  private void udPlayer() {
      for (int i = this.notBosses.size() - 1; i >= 0; i--) {
          Player pl = this.notBosses.get(i); // :253 — NO i < size() or try/catch!
          if (!pl.isPet && !pl.isBot && !pl.isNewPet) {
              this.notBosses.get(i).update(); // :255 — re-fetches index!
          }
      }
  }
  ```
- **Root Cause:** `addPlayer()` / `removePlayer()` mutate 6 unsynchronized `ArrayList`s (`humanoids`, `nonInteractiveNPCs`, `notBosses`, `players`, `bosses`, `pets`) while `udPlayer()`, `getItemMapByItemMapId()`, `getPlayerInMap()`, and `getRandomPlayerInMap()` iterate without locks.
- **Impact:** Player logout/map-change mid-tick triggers `IndexOutOfBoundsException`, aborting updates for all remaining players and NPCs in that zone.
- **Fix Blueprint:**
  ```java
  List<Player> snapshot = new ArrayList<>(this.notBosses); // after making lists CopyOnWriteArrayList
  for (Player pl : snapshot) {
      if (pl != null && !pl.isPet && !pl.isBot && !pl.isNewPet) {
          try { pl.update(); } catch (Exception e) { Logger.logException(Zone.class, e); }
      }
  }
  ```

#### `TD-21` — `src/matches/giai_dau/WorldMartialArtsTournamentManager.java:23-25,45,100,118,161-165,213,248-255`
- **Verified Snippet:**
  ```java
  public ArrayList<Long> listReg = new ArrayList<>();   // :23
  public ArrayList<Long> listWait = new ArrayList<>();  // :24
  public ArrayList<String> listChamp = new ArrayList<>(); // :25
  // ...
  chatText.clear(); // :100 (every 1s while NPC readers iterate!)
  // ...
  WorldMartialArtsTournament wmat = new WorldMartialArtsTournament(p1, p2, z); // :163 (z/p1/p2 unchecked!)
  // ...
  ConstTournament.tournamentNames[WorldMartialArtsTournamentService.getTournament()] // :213 (-1 -> AIOOBE!)
  ```
- **Root Cause:** All shared tournament collections are unsynchronized; `chatText` is cleared in-place every second; `reward()` assumes `getTournament() >= 0`; `getZoneTournament()` can return `null`.
- **Impact:** CME during registration/bracket ticks, NPE if zone full or player disconnects between lines `142` and `161`, `ArrayIndexOutOfBoundsException` if tournament ends on the reward tick.
- **Fix Blueprint:**
  ```java
  // Use CopyOnWriteArrayList for listReg/listWait/listChamp/listTournaments; replace chatText reference atomically.
  if (p1 == null || p2 == null || z == null) continue;
  int tourIdx = WorldMartialArtsTournamentService.getTournament();
  String tourName = (tourIdx >= 0 && tourIdx < ConstTournament.tournamentNames.length) ? ConstTournament.tournamentNames[tourIdx] : "";
  ```

---

### MEDIUM (14)

#### `TD-22` — `src/map/Map.java:57-59,187-196`
- **Broken Snippet:** `private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);` (0 `shutdown()` refs) and `scheduler.scheduleAtFixedRate(..., 0, 5000, TimeUnit.MILLISECONDS); // Cập nhật mỗi 1 giây`. Plus unsynchronized `bots`/`players` `ArrayList`s (`:58-59`).
- **Root Cause:** Dedicated executor per `Map` instance (never closed); comment/interval drift (`5000ms` vs `1s`).
- **Impact:** Massive redundant thread pool allocation (if `run()` is invoked for ~175 maps, 175+ threads sit idle); slow 5s zone tick if activated.
- **Fix Blueprint:** Share a single static `ScheduledExecutorService` sized to CPU cores and call `scheduler.shutdownNow()` on server stop; document actual tick period (`1000ms` or `5000ms`) explicitly.

#### `TD-23` — `src/matches/giai_dau/DeathOrAliveArenaManager.java:15,39-44,57` & `The23rdMartialArtCongressManager.java:17,41-46,61,69`
- **Broken Snippet:** `private static final List<...> list = new ArrayList<>();` mutated from player threads and ticked by manager thread; `The23rdMartialArtCongressManager.java:69` does `mc.getPlayer().id == player.id` with no null check.
- **Root Cause:** Missing thread-safe collection and null check on `mc.getPlayer()`.
- **Impact:** `ConcurrentModificationException` on arena join/leave; NPE in `plCheck()`.
- **Fix Blueprint:** Replace `ArrayList` with `CopyOnWriteArrayList`; guard `if (mc != null && mc.getPlayer() != null && mc.getPlayer().id == player.id)`.

#### `TD-24` — `src/matches/dai_hoi_vo_thuat/WorldMartialArtsTournament.java:47` & `The23rdMartialArtCongressService.java:48,71-74`
- **Broken Snippet:** `new Thread(this).start();` per tournament match; `The23rdMartialArtCongressService.getMapChallenge()`: `Zone map = MapService.gI().getMapWithRandZone(mapId); if (map.getNumOfBosses() < 1)` (no `map != null` check) + `new Thread(() -> ...)` timeout (`:48`).
- **Root Cause:** Unbounded raw thread creation and unchecked null zone return.
- **Impact:** Thread spikes under concurrent tournament play; NPE if map `129` has no available zones.
- **Fix Blueprint:** Guard `if (map != null && map.getNumOfBosses() < 1)`; move match ticks & timeouts onto a bounded `ScheduledExecutorService`.

#### `TD-25` — `src/player/Pet.java:102-116`
- **Broken Snippet:** `new Thread(() -> { Thread.sleep(2000); ... this.zone.load_Me_To_Another(this); }).start();`
- **Root Cause:** Raw thread spawn per `goHome()`; after 2s sleep `this.zone` or `master` may be null/disposed.
- **Impact:** Unbounded thread creation and swallowed/uncaught NPE (`goingHome` stuck `true` forever if thrown!).
- **Fix Blueprint:** Use a shared scheduler; wrap `if (this.zone != null) this.zone.load_Me_To_Another(this);` and reset `goingHome = false` inside `finally`.

#### `TD-26` — `src/mob/Mob.java:841,956,1081,1106,1117` *(Net-New beyond `#125`'s `:817,930`)*
- **Broken Snippet:**
  - `:841` (`isMapRiengTu`, item `1634`): `tileDrop = (int) (1 * 1.15);` -> **`1`** (`0%` bonus!)
  - `:956` (`isMapUpSKH`, Đồ Sao): `baseDropRate = (int) (1 * (1 + 15 / 100.0));` -> **`1`** (`0%` bonus!)
  - `:1106` (NRO `17–20`): `dropRate = (int) (1 * 1.15);` -> **`1`** (`0%` bonus!)
  - `:1081` (NRO `19–20`) & `:1117` (SPL `441–447`): `dropRate = (int) (10 * 1.15);` -> **`11`** (`+10%`, loses `-5%`!)
- **Root Cause:** Truncating `(int)(base * 1.15)` destroys fractional bonus from Cỏ 4 lá.
- **Impact:** Paid/buffed `isUseCoBonLa` item yields **zero** bonus on 3 additional drop tables and reduced bonus on 2 others.
- **Fix Blueprint:** Multiply denominator down or use `Util.isTrue(base * 115, denom * 100)` (e.g., `double mult = isUseCoBonLa ? 1.15 : 1.0; Util.nextInt(denom) < base * mult`).

#### `TD-27` — `src/mob/Mob.java:1038-1052,1046,1083`
- **Broken Snippet:** `int rate = 1; if (isUseCoBonLa) rate = (int)(rate * 0.85);` (`0`), then `if (Util.isTrue(1, 50000))`; and `int rate1 = 100; if (isUseCoBonLa) rate1 = (int)(rate1 * 1.15);` (`115`), then `if (Util.isTrue(3, 333))`. Also `player.setClothes.checkSetGod()` (`:1046`) and `checkSetDes()` (`:1083`) lack null checks (unlike `:925`).
- **Root Cause:** Dead leftover refactor variables + inconsistent null guards.
- **Impact:** Misleading drop logic (`rate = 0` would even break drops if ever wired!); NPE risk if `player.setClothes == null`.
- **Fix Blueprint:** Delete dead `rate`/`rate1` vars (or wire `isUseCoBonLa` properly using `double` probability) and guard `if (player.setClothes != null && ...)`.

#### `TD-28` — `src/mob/Mob.java:192-194,240,246`
- **Broken Snippet:** `getTiemNangForPlayer(plAtt, damage)` called twice (`:189-190`); `long realDamage = ...; damage = ...;` (`:192-194`, dead writes); `tiemNang = (int) pl.nPoint.calSucManhTiemNang(tiemNang);` (`:246`).
- **Root Cause:** Redundant call + unnecessary narrowing cast `(int)` on a `long` TNSM value.
- **Impact:** Overflow/negative TNSM if single-hit EXP exceeds `2,147,483,647`; wasted CPU on every mob hit.
- **Fix Blueprint:** Cache `long tn = getTiemNangForPlayer(plAtt, damage);`, remove dead lines `192-194`, and drop the `(int)` cast at `:246`.

#### `TD-29` — `src/boss/khi_gas/DrLychee.java:63` & `src/boss/khi_gas/Hatchiyack.java:62`
- **Broken Snippet:** `damage -= damage / 100 * (this.level / 10);` (`DrLychee`), `damage -= damage / 100 * (this.level / 5);` (`Hatchiyack`).
- **Root Cause:** Integer division before multiplication + unclamped DR percentage.
- **Impact:** `0%` DR for levels `<10` (`DrLychee`) or `<5` (`Hatchiyack`); negative damage (heals boss!) if ever scaled past `level 1000` / `500`.
- **Fix Blueprint:** `long drPct = Math.min(80L, Math.max(0L, this.level / 10L)); damage = Math.max(1L, damage * (100L - drPct) / 100L);`

#### `TD-30` — `src/boss/Tau_PayPay/TaoPaiPai.java:36,41`
- **Broken Snippet:** `if (damage >= 100) damage = 100; this.nPoint.dame = (int) damage / Util.nextInt(500, 1000);` (`:36`); `if (plAtt.nPoint.power >= 1_500_000)` (`:41`).
- **Root Cause:** Integer division of `<= 100` by `500..1000` always truncates to `0`; missing `plAtt != null` guard.
- **Impact:** `TaoPaiPai` damage resets to `0` on every hit; NPE if `plAtt == null`.
- **Fix Blueprint:** Remove the erroneous division or clamp `Math.max(1, ...)`; add `if (plAtt != null && plAtt.nPoint != null && plAtt.nPoint.power >= 1_500_000)`.

#### `TD-31` — `src/combine/CheTaoTrangBiThienSu.java:70-72,78-86,97,153-154`
- **Broken Snippet:**
  - `:70,72,153,154`: `.findFirst().get()` without `isPresent()` check.
  - `:78-86`: `tilemacdinh = 100;` overwrites stone bonus and doubles all stats (`param += param * 100 / 100`, unclamped `int`).
  - `:97`: `itemTS.itemOptions.add(new ItemOption(15, tileLucky));` (`opt 15` = `"Phản đòn cận chiến+#"`, whereas `opt 41` = `"Chỉ số thưởng +#: "`).
- **Root Cause:** Hardcoded debug/test value (`100`) + wrong option template ID + unsafe `Optional.get()`.
- **Impact:** Every Thiên Sứ craft doubles base stats regardless of `daNC`, displays wrong/dead option `15`, and throws `NoSuchElementException` on desynced combine bags.
- **Fix Blueprint:** Use `.orElse(null)` + null check; replace `opt 15` with `opt 41`; clamp scaled params with `long` promotion and `Math.min(Integer.MAX_VALUE, ...)`.

#### `TD-32` — `src/combine/DoiSachTuyetKy.java:43,91-118,136-148` & `CheTaoCuonSachCu.java:86-109`
- **Broken Snippet:** Verified `CombineService.sendEffSuccessVip()` / `sendEffFailVip()` do **not** call `InventoryService.gI().sendItemBags(player)`, and neither combine class calls it. In `DoiSachTuyetKy.java:43`, tooltip claims `"X5 tỷ lệ ra thêm dòng cho sách"`, yet `useConDau == false` gives **0%** extra lines (`:147`) and `useConDau == true` rolls `20%` for `1..3` lines (where rolling `1` adds no extra line -> `13.33%` effective).
- **Root Cause:** Missing inventory sync call + mismatched tooltip/RNG logic.
- **Impact:** Client bag UI appears stale until relog/next bag action; players mislead about `conDau` bonus odds.
- **Fix Blueprint:** Add `InventoryService.gI().sendItemBags(player);` at the end of both `processSuccess()` and `processFailure()`, and use `Util.nextInt(2, 3)` when the `EXTRA_OPTION_CHANCE` check succeeds (or fix tooltip).

#### `TD-33` — `src/combine/HocTuyetKy.java:84-90`
- **Broken Snippet:** Deducts `requiredGem` (`99`) and `requiredGold` (`10M`) and calls `sendItemBags(player)` — **omits `Service.gI().sendMoney(player)`**; `SkillUtil.findSkillTemplate(skillId)` is unchecked.
- **Root Cause:** Missing money sync packet after currency deduction.
- **Impact:** Client shows stale gold/gem until relog or next transaction; NPE if skill template missing.
- **Fix Blueprint:** Add `if (skillTemplate == null) return;` before deducting currency, and call `Service.gI().sendMoney(player);` alongside `sendItemBags(player)`.

#### `TD-34` — Dead/Unimplemented `item_option_template` Options Generated on Live Items
- **Verified Live Producers (0 Combat/Drop Readers in `src/`):**
  - **`opt 204`** (`Tấn công+#% lên Boss`): Dropped in `src/boss/Baby/Baby.java:52` (`10–20%`), **0 readers** in `NPoint`/`Boss`.
  - **`opt 206`** (`Vật phẩm hiếm rơi từ quái (+#%)`) & **`opt 207`** (`Vật phẩm hiếm rơi từ boss (+#%)`): Generated at **24 call sites** in `src/services/ItemService.java:876+`, **0 readers** in `Mob`/`Boss`.
  - **`opt 15`** (`Phản đòn cận chiến+#`): Added in `src/combine/CheTaoTrangBiThienSu.java:97`, **0 readers** in `NPoint`/combat.
- **Root Cause:** Template/drop hooks exist without wiring into `NPoint.calPercent` / `Mob.getItemMobReward` / `Boss.injured`.
- **Impact:** Players equip stats advertised on live drops that provide **0% real gameplay effect**.
- **Fix Blueprint:** Wire `204` into `Boss.injured()`, `206`/`207` into `Mob`/`Boss` drop-rate multipliers (using `double`), and replace `15` with `41` (`TD-31`) — or remove dead labels from drops.

#### `TD-35` — `src/services/TaskService.java:617,654`
- **Broken Snippet:** `List<Player> playersMap = player.zone.getPlayers(); for (Player pl : playersMap)` (in both `HEO_RUNG` and `BULON` kill-task branches).
- **Root Cause:** Unchecked `player.zone` and direct iteration over live unsynchronized `Zone.players`.
- **Impact:** `ConcurrentModificationException` if another player enters/leaves the zone during a mob kill; NPE if killer changed map.
- **Fix Blueprint:** `if (player.zone == null) break; for (Player pl : new ArrayList<>(player.zone.getPlayers())) { ... }` (and switch `Zone.players` to `CopyOnWriteArrayList`, `TD-20`).

---

### LOW (5)

#### `TD-36` — `src/combine/CheTaoTrangBiDaiThienSu.java:101-104`
- **Finding:** Consumes `tsItem` (1), `manh` (999), `tv` (10) and calls `addItemBag(player, dts)` without checking `getCountEmptyBag()` or `addItemBag()`'s boolean return. Currently usually safe because `tsItem` is non-stackable gear freeing 1 slot, but risky if bag state mutates concurrently.
- **Fix:** Capture `if (!InventoryService.gI().addItemBag(player, dts))` before subtracting, or reserve a slot check.

#### `TD-37` — `src/boss/Boss_mini/Odo.java:94-96`
- **Finding:** Calls `PlayerService.gI().sendInfoHpMpMoney(pl)` (`:95`) **before** `pl.injured(null, subHp, true, false)` (`:96`), sending stale pre-damage HP.
- **Fix:** Swap lines `95` and `96`.

#### `TD-38` — `src/boss/Boss_Manager/BossManager.java:496`
- **Finding:** `findBossClone(Player player)` dereferences `player.zone.getBosses()` without checking `player != null && player.zone != null`.
- **Fix:** Add `if (player == null || player.zone == null) return null;` at top.

#### `TD-39` — `src/clan/Clan.java:148-159,185-188`
- **Finding:** `addSMTNClan()` calls `plOri.zone.equals(pl.zone)` without checking `plOri.zone != null`. `sendMessageClan()` reuses one `Message` object across all players without null-checking `pl` before calling `msg.cleanup()`.
- **Fix:** Guard `plOri.zone != null` and `if (pl != null)`; prefer cloning/safe send helper if socket writer sends asynchronously.

#### `TD-40` — Minor Tech Debt & Unchecked `player.zone` Guards
- `src/combine/ChuyenHoaTrangBi_Ngoc.java:66,115,128-133` & `ChuyenHoaTrangBi_Vang.java:66,115,128-133`: `chisogoc = (int)(chisogoc * Math.pow(1.1, levelTrangBi) * Math.pow(0.9, soLanRotCap))` lacks `Integer.MAX_VALUE` clamp; `if (id == 72)` and `else` execute identical lines.
- `src/map/Zone.java:169`: Stray `System.err.println("Remove item " + i);` inside the per-tick item loop (`udItem()`).
- `src/services_dungeon/SuperDivineWaterService.java:101` & `src/services_dungeon/TrainingService.java:149`: Dereference `player.zone.map.mapId` without `player.zone != null`.

---

## Recommended Fix Sequence (Risk vs Effort)

1. **Immediate Hotfix Batch (Exploits & Crashes — `<1 hr`):** `TD-01`, `TD-02`, `TD-03`, `TD-07`, `TD-08`, `TD-09`, `TD-10`, `TD-11`.
2. **Stability & Leak Batch (Threads / CPU / Concurrency — `half day`):** `TD-04`, `TD-05`, `TD-06`, `TD-17`, `TD-19`, `TD-20`, `TD-21`, `TD-22`, `TD-23`, `TD-24`, `TD-25`.
3. **Correctness & Polish Batch (`half day`):** `TD-12`–`TD-16`, `TD-18`, `TD-26`–`TD-40`.

---

## Appendix — Previously Reported (Wave 1/2 Cross-Reference, Deduplicated)

To avoid duplicating Wave 1/2 audit findings (`#118`, `#120`, `#124`, `#125`), the following already-reported bugs are **excluded** from the 40 net-new counts above:

- **`Clan.java:408-420`** (`tops = "cc"`) & **`:494-496`** (`updateThongTinLeader` writes to `thanhTichBDKB`) & **`Manager.java:419-423`** — reported in `#118` / `#124`.
- **`ConsignShopService.java`** (gold->`457` exploit, fee-before-validate, 5 Gem vs 2 TV, `(byte)(page*20)`, fake bag-idx ID) & **`ConsignShopManager.java:36-40`** (`TRUNCATE` + `String.format` SQLi) — reported in `#120` / `#124`. *(Net-new `TD-08` documents the compounding CME wipe + unclosed `Statement`.)*
- **`ThachDau.java:25-26,48,61-65`** (double-deduct gold + `goldThachDau/100*80`) — reported in `#118` / `#124`.
- **`SuperRank.java:34,174-196`**, **`SuperRankService.java:63-67`**, **`boss/sieu_hang/SuperRank.java:114-126`**, **`player/SuperRank.java:35-56`** — reported in `#118` / `#124`.
- **`DestronGas.java:84`** (`15000000 * level` `int` overflow at `level >= 144`) — reported in `#118` / `#124`. *(Note: `RedRibbonHQ.java:346-349` was refuted in `#124` as already clamped.)*
- **`ClanService.java:173-206`** (`clanDonate` shared `itemOptions` ref + offline mutation) — reported in `#118` / `#124`.
- **`CheTaoTrangBiThienSu.java:154,163`** (`quantity >= 5` vs `sub 99`) — reported in `#120` / `#124`. *(Net-new `TD-03` & `TD-31` cover `:112-128`, `:70-97`, `:153-154`.)*
- **`Mob.java:817,930`** (`(int)(1 * 1.15)` for item `1634` in `isMapUpSKH` & `(int) tileDrop` SKH truncation) — reported in `#125`. *(Net-new `TD-26` adds the 5 remaining `Mob.java` truncations: `:841,956,1081,1106,1117`.)*
- **`ItemService.randTempItemKichHoat()` (`:721-737`)** (skewed cascading `isTrue(23,100)`) — reported in `#125`.
- **`ShopService.java:519,1032-1099`**, **`Input.java:596,623-630`**, **`NPoint.java:1227-1230`**, **`UseItem.java:1910-1916`**, **`PlayerService.java:254`**, **`Trade.java:456`**, **`HistoryTransactionDAO.java:88-89,95`** — reported in `#119` / `#120` / `#124`.
