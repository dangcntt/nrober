# 10 — Phase 0 Critical Hotfix Playbook (Trước Khi Bật Sprint 6–8)

> **Mục đích:** Sổ tay vá lỗi khẩn cấp **nguyên tử, copy-paste-ready** cho toàn bộ lỗ hổng **CRITICAL / HIGH** đã xác minh trên source thực tế (`src/`, `web/`, `scripts/`, `data/`), chia thành **4 PR Batch độc lập, rủi ro thấp** để dev thực thi lần lượt **TRƯỚC KHI** bật bất kỳ tính năng Sprint 6–8 nào.
>
> **Nguồn đối chiếu đã xác minh:**
> - [`ver-architect #124`](file:///d:/Game/SRCGAME/docs/research/) (cross-audit `#117`–`#121`)
> - [`06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md`](file:///d:/Game/SRCGAME/docs/research/06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md) (`TD-01`–`TD-40`)
> - [`09_REMAINING_CORE_AND_WEB_SECURITY_AUDIT.md`](file:///d:/Game/SRCGAME/docs/research/09_REMAINING_CORE_AND_WEB_SECURITY_AUDIT.md) (`SEC-01`–`SEC-30`)
>
> **Quy tắc vận hành:** Mọi đoạn code *Trước / Sau* bên dưới đã được đọc trực tiếp từ file thật trên ổ đĩa (đã hiệu chỉnh các sai lệch đường dẫn và số dòng: `src/shop/ShopService.java`, `src/server/webadmin/WebAdminApiHandler.java`, `src/server/webadmin/WebAdminServer.java:44`, `src/map/phoban/DestronGas.java:84`, `src/services_func/Trade.java:456`, `web/config/config.php:64,78`). Mọi lệnh shell dùng **Windows PowerShell 5.1** (`;`, không dùng `&&`/`||`).

---

## Tổng Quan 4 PR Batch & Thứ Tự Triển Khai

| Batch | Phạm vi | Số lỗi/hạng mục | Effort ước tính | Downtime khuyến nghị | Phụ thuộc |
|---|---|---:|---:|---|---|
| **Batch 0A** | Chặn dupe tiền / ngọc / item & exploit vô hạn | 13 | **3.5–4.5 giờ** | Restart Java Server | Không |
| **Batch 0B** | Ổn định server, rò rỉ thread, CPU spin, auth & path traversal | 10 | **3.0–4.0 giờ** | Restart Java Server | Sau 0A (tránh conflict `Input.java`) |
| **Batch 0C** | Web PHP, bảo mật Bridge & khôi phục Forum đang chết 100% | 6 | **2.0–3.0 giờ** (+ Phase 2 `SEC-08`: 1–2 ngày) | PHP hot-reload + Restart Java (Bridge/Auth) | Nên đổi `JAVA_BRIDGE_SECRET` cùng lúc 2 đầu |
| **Batch 0D** | Parity toán combat/SKH/drop & đồng bộ DB/asset tiên quyết | 8 | **2.5–3.0 giờ** | Backup DB + SQL patch + Restart Java | Chạy xong trước Sprint 6–8 |

### Pre-flight Chung (Chạy 1 lần trước Batch 0A)

```powershell
# 1. Tạo nhánh hotfix riêng (không sửa thẳng trên main)
git checkout -b hotfix/phase0-critical-batches

# 2. Backup DB trước khi động vào schema/data (thay user/port theo môi trường)
mysqldump -h 127.0.0.1 -P 3307 -u root --single-transaction --routines --triggers nro > "backup_nro_pre_phase0_$(Get-Date -Format 'yyyyMMdd_HHmmss').sql"

# 3. Backup file assets sẽ đồng bộ ở Batch 0D (tạo snapshot nhanh)
New-Item -ItemType Directory -Force -Path "d:\Game\SRCGAME\_backup_phase0" | Out-Null
```

> [!IMPORTANT]
> **Thứ tự Merge bắt buộc:** `PR-0A` → `PR-0B` → `PR-0C` → `PR-0D`. Không gộp 4 batch vào 1 commit để rollback độc lập từng mảng trong `< 2 phút` nếu phát sinh regression.

---

## Batch 0A — Money/Gem/Item Dupe & Infinite-Exploit Blockers

- **Effort ước tính:** **3.5–4.5 giờ** (code 2.5–3h + smoke-test 1–1.5h)
- **Mức rủi ro:** Thấp–Trung bình (chỉ thắt chặt kiểm tra hợp lệ, chặn overflow/race/mismatch tiền tệ)

### Danh sách file cần sửa (Batch 0A)

| # | File | Ref Audit | Lỗi chính |
|---|---|---|---|
| A1 | [`src/shop_ky_gui/ConsignShopService.java`](file:///d:/Game/SRCGAME/src/shop_ky_gui/ConsignShopService.java) | `#120`/`#124` | Vàng → Thỏi vàng `457`, trừ phí trước validate, thiếu bounds `id`, 5 Ngọc vs 2 TV, `(byte)(page*20)`, giả mạo bag index ID |
| A2 | [`src/shop/ShopService.java`](file:///d:/Game/SRCGAME/src/shop/ShopService.java) | `#120`/`#124` | `:519` check `gem` thay `ruby`; `:1032-1046,1088-1102` chênh giá TV `37M` vs `500M` + `int` overflow + bounds `index` |
| A3 | [`src/services_func/Input.java`](file:///d:/Game/SRCGAME/src/services_func/Input.java) | `SEC-01`, `SEC-12`, `#120`/`#124` | `FIND_PLAYER_GIFT_RUBY` overflow `int`; `BANSLL` `Math.abs(Integer.MIN_VALUE)`; `TANG_NGOC_HONG` sai ví + null `2002` |
| A4 | [`src/services/InventoryService.java`](file:///d:/Game/SRCGAME/src/services/InventoryService.java) | `SEC-12`, `#124` | `subQuantityItem()` nhận số âm; Chibi `:753-759` x2 vàng không kiểm trần `2*qty` |
| A5 | [`src/combine/ChuyenHoaTrangBi_Ngoc.java`](file:///d:/Game/SRCGAME/src/combine/ChuyenHoaTrangBi_Ngoc.java) | `TD-01` | Menu ghi `5000 ngọc`, code trừ `2B vàng` không kiểm số dư/ô trống/size/options |
| A6 | [`src/combine/ChuyenHoaTrangBi_Vang.java`](file:///d:/Game/SRCGAME/src/combine/ChuyenHoaTrangBi_Vang.java) | `TD-02` | Không kiểm `gold`, ô trống, `size == 2`, `itemOptions.isEmpty()` |
| A7 | [`src/combine/CheTaoTrangBiThienSu.java`](file:///d:/Game/SRCGAME/src/combine/CheTaoTrangBiThienSu.java) | `TD-03`, `#120`/`#124` | `else if` chết khiến `daNC`/`daMM` dùng vô hạn; `:154,163` check `>=5` nhưng trừ `99` |
| A8 | [`src/database/PlayerDAO.java`](file:///d:/Game/SRCGAME/src/database/PlayerDAO.java) | `SEC-04` | `subvnd()` & `MuaThanhVien()` thiếu `AND vnd >= ?`, thiếu `num > 0`, leak `PreparedStatement` |
| A9 | [`src/services_func/Trade.java`](file:///d:/Game/SRCGAME/src/services_func/Trade.java) | `SEC-06`, `#119`/`#124` | Stale snapshot overwrite, thiếu lock/reset accept, `570` thiếu `return`, bounds `index`, `:456` `!player2.isBot` |
| A10 | [`src/map/Zone.java`](file:///d:/Game/SRCGAME/src/map/Zone.java) | `TD-09` | `picked` luôn `false` tại `:364`, `isPickedUp` không bao giờ bật `true` |
| A11 | [`src/matches/ThachDau.java`](file:///d:/Game/SRCGAME/src/matches/ThachDau.java) | `#118`/`#124` | Trừ vàng 2 lần (`start()` + `sendResult()`), `goldThachDau / 100 * 80` mất phần lẻ |

---

### Blueprint Code Chi Tiết (Batch 0A)

#### A1. `src/shop_ky_gui/ConsignShopService.java` (`:37-48, :137-139, :198, :249-258, :321-323, :347, :395-415, :478, :506`)

**Lỗi thực tế đã xác minh:**
- `:137-139` trừ `gold` (đơn vị vàng thường) khi mua, nhưng `:321-323` lại phát `item 457` (Thỏi vàng — mỗi thỏi đáng 37M–500M!) theo `it.goldSell` → **biến vàng thường thành núi thỏi vàng**.
- `:249` thông báo `"Yêu cầu 5 Ngọc Xanh."` nhưng `:254` gọi `SubThoiVang(pl, 2)`.
- `:37, :198, :506` ép `(byte) (page * 20)` tràn số âm khi `page >= 7`.
- `:347` dùng `InventoryService.gI().getIndexBag(pl, it)` làm ID giả, trùng với `ConsignItem.id` thật ở `:478`.
- `:395` trừ phí `1 TV` trước khi kiểm tra `id` out-of-bounds (`:400`), option `30`, `money`, `quantity`.

**Before (`:37-48` & `:198` & `:506`):**
```java
private List<ConsignItem> getItemKyGui2(Player pl, byte tab, byte to, byte max) {
    ...
    for (int i = to; i <= max && i < filtered.size(); i++) {
        result.add(filtered.get(i));
    }
    return result;
}
// :198
List<ConsignItem> itemsSend = getItemKyGui2(pl, index, (byte) (page * 20), (byte) (page * 20 + 20));
// :506
List<ConsignItem> itemsSend = getItemKyGui2(pl, i, (byte) 0, (byte) 20);
```

**After:**
```java
private List<ConsignItem> getItemKyGui2(Player pl, byte tab, int to, int max) {
    List<ConsignItem> filtered = ConsignShopManager.gI().listItem.stream()
            .filter(it -> it != null && it.tab == tab && !it.isBuy)
            .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
            .collect(Collectors.toList());

    List<ConsignItem> result = new ArrayList<>();
    int start = Math.max(0, to);
    int end = Math.min(max, filtered.size());
    for (int i = start; i < end; i++) {
        result.add(filtered.get(i));
    }
    return result;
}
// :198 (chặn page âm / overflow)
int safePage = Math.max(0, page);
List<ConsignItem> itemsSend = getItemKyGui2(pl, index, safePage * 20, safePage * 20 + 20);
// :506
List<ConsignItem> itemsSend = getItemKyGui2(pl, i, 0, 20);
```

**Before (`:137-146` & `:321-325`):**
```java
// :137-146 (mua bằng pl.inventory.gold!)
if (it.goldSell > 0) {
    if (pl.inventory.gold >= it.goldSell) {
        pl.inventory.gold -= it.goldSell;
        isBuy = true;
    } else { ... }
}
// :321-325 (nhận tiền bằng Thỏi Vàng 457!)
if (it.goldSell > 0) {
    Item tvAdd = ItemService.gI().createNewItem((short) 457);
    tvAdd.quantity = (int) ((long) it.goldSell - (long) it.goldSell * 10L / 100L);
    InventoryService.gI().addItemBag(pl, tvAdd);
    InventoryService.gI().sendItemBags(pl);
}
```

**After (đồng nhất đơn vị tiền tệ = THỎI VÀNG `457` cả 2 chiều mua & nhận, khớp với thông báo ký gửi `:425`):**
```java
// :137-146
if (it.goldSell > 0) {
    if (SubThoiVang(pl, it.goldSell)) {
        isBuy = true;
    } else {
        Service.gI().sendThongBao(pl, "Bạn không đủ " + it.goldSell + " Thỏi vàng để mua vật phẩm");
        isBuy = false;
    }
}
// :321-325 (kiểm tra >= 1 TV sau thuế 10%)
if (it.goldSell > 0) {
    int netTv = (int) Math.max(1L, (long) it.goldSell - ((long) it.goldSell * 10L / 100L));
    Item tvAdd = ItemService.gI().createNewItem((short) 457);
    tvAdd.quantity = netTv;
    if (!InventoryService.gI().addItemBag(pl, tvAdd)) {
        Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
        return;
    }
    InventoryService.gI().sendItemBags(pl);
}
```
> *Lưu ý:* Nếu muốn giao dịch bằng vàng thường thay vì Thỏi vàng, thì ở `:321-325` phải cộng `pl.inventory.gold` (có cap `LIMIT_GOLD`) thay vì tạo `457`. Phương án trên giữ nguyên thiết kế `"không thể ký gửi quá 100000 thỏi vàng"` ở `:425`.

**Before (`:249` & `:254`):**
```java
// :249: "...\nYêu cầu 5 Ngọc Xanh."
// :254:
if (!SubThoiVang(pl, 2)) {
    Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 2 thỏi vàng đưa vật phẩm lên trang đầu");
    return;
}
```

**After (khớp menu 5 Ngọc Xanh):**
```java
if (pl.inventory.gem < 5) {
    Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 5 Ngọc Xanh để đưa vật phẩm lên trang đầu");
    return;
}
pl.inventory.subGem(5);
Service.gI().sendMoney(pl);
```

**Before (`:347` & `:478` — chống giả mạo ID):**
```java
// :347
its.add(new ConsignItem(InventoryService.gI().getIndexBag(pl, it), ...));
// :478
if (getItemBuy(pl, itk.id) == null) {
```

**After (dùng `itk.tab == 4` phân biệt item trong túi với item đã đăng bán):**
```java
// :478 — item ở túi luôn có tab == 4, item đang ký gửi có tab 0..3
if (itk.tab == 4 || getItemBuy(pl, itk.id) == null) {
    msg.writer().writeByte(0); // buy type: chưa đăng bán
} else if (itk.isBuy) {
    msg.writer().writeByte(2); // đã bán, chờ nhận tiền
} else {
    msg.writer().writeByte(1); // đang đăng bán
}
```

**Before (`:395-415` — trừ phí trước validate + thiếu bounds):**
```java
if (!SubThoiVang(pl, 1)) {
    Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 1 thỏi vàng để làm phí đăng bán");
    return;
}
Item it = ItemService.gI().copyItem(pl.inventory.itemsBag.get(id));
for (Item.ItemOption daubuoi : it.itemOptions) { ... }
if (money <= 0 || quantity > it.quantity) { ... }
```

**After (validate TOÀN BỘ trước, trừ phí sau cùng):**
```java
if (id < 0 || id >= pl.inventory.itemsBag.size()) {
    Service.gI().sendThongBao(pl, "Ô hành trang không hợp lệ");
    return;
}
Item bagItem = pl.inventory.itemsBag.get(id);
if (bagItem == null || !bagItem.isNotNullItem() || !itemCanConsign(bagItem)) {
    Service.gI().sendThongBao(pl, "Vật phẩm không thể ký gửi");
    openShopKyGui(pl);
    return;
}
for (Item.ItemOption opt : bagItem.itemOptions) {
    if (opt.optionTemplate.id == 30) {
        Service.gI().sendThongBao(pl, "Vật phẩm không thể ký gửi");
        openShopKyGui(pl);
        return;
    }
}
if (money <= 0 || quantity <= 0 || quantity > 99 || quantity > bagItem.quantity) {
    Service.gI().sendThongBao(pl, "Số lượng hoặc giá bán không hợp lệ (tối đa x99)");
    openShopKyGui(pl);
    return;
}
if ((moneyType == 0 && money > 100_000) || (moneyType == 1 && money > 1_000_000) || (moneyType != 0 && moneyType != 1)) {
    Service.gI().sendThongBao(pl, "Giá ký gửi vượt giới hạn cho phép");
    openShopKyGui(pl);
    return;
}
Item it = ItemService.gI().copyItem(bagItem);
if (!SubThoiVang(pl, 1)) {
    Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 1 thỏi vàng để làm phí đăng bán");
    return;
}
// Sau dòng trên mới subQuantityItemsBag(pl, bagItem, quantity) và listItem.add(...)
```
*(Nhớ đổi `pl.inventory.itemsBag.get(id)` ở 2 nhánh `case 0` / `case 1` thành `bagItem` để không bị lệch index nếu `SubThoiVang` xóa 1 stack phí trong túi!)*

---

#### A2. `src/shop/ShopService.java` (`:519, :1019-1046, :1076-1102`)

**Before (`:519-521`):**
```java
        } else if (player.inventory.gem < ruby) {
            Service.gI().sendThongBao(player, "Bạn không có đủ ngọc");
            return false;
```

**After:**
```java
        } else if (player.inventory.ruby < ruby) {
            Service.gI().sendThongBao(player, "Bạn không có đủ hồng ngọc");
            return false;
```

**Before (`:1019-1046` — `showConfirmSellItem` & `:1076-1102` — `sellItem`):**
```java
// :1019-1024 (thiếu upper/lower bounds)
if (where == 0) {
    if (index < 0) { ... return; }
    item = pl.inventory.itemsBody.get(index);
} else {
    if (pl.getSession().version < 220) { index -= (pl.inventory.itemsBody.size() - 7); }
    item = pl.inventory.itemsBag.get(index);
}
// :1032-1045 (int overflow + không đồng bộ giá TV 37M của Input.BANSLL!)
int quantity = item.quantity;
int cost = item.template.gold;
if (item.template.id == 457) {
    if (quantity >= 1) { Input.gI().createFormBanSLL(pl); return; }
    quantity = 1;
} else { cost /= 4; }
if (cost == 0) { cost = 1; }
cost *= quantity;

// :1088-1102 (sellItem() bán 1 TV theo item.template.gold = 500M trong khi BANSLL chỉ trả 37M!)
int quantity = item.quantity;
int cost = item.template.gold;
if (item.template.id == 457) {
    quantity = 1;
} else { cost /= 4; }
if (cost == 0) { cost = 1; }
cost *= quantity;
if (pl.inventory.gold + cost > Inventory.LIMIT_GOLD) { ... return; }
pl.inventory.gold += cost;
```

**After (thống nhất hằng giá `GOLD_PER_THOI_VANG = 37_000_000L` hoặc quyết định 1 giá duy nhất `500M` nếu server định giá vậy — dưới đây dùng `37_000_000L` khớp `Input.java:596`, đồng thời dùng `long` chặn overflow và thêm bounds check):**
```java
// Hằng số chung ở đầu ShopService.java (hoặc đọc cùng 1 nguồn với Input.BANSLL)
public static final long GOLD_PER_THOI_VANG = 37_000_000L;

// Trong showConfirmSellItem():
List<Item> src = (where == 0) ? pl.inventory.itemsBody : pl.inventory.itemsBag;
if (where != 0 && pl.getSession().version < 220) {
    index -= (pl.inventory.itemsBody.size() - 7);
}
if (index < 0 || index >= src.size()) {
    Service.gI().sendThongBao(pl, "Không thể thực hiện");
    return;
}
item = src.get(index);
// ...
int quantity = Math.max(0, item.quantity);
long unitCost;
if (item.template.id == 457) {
    if (quantity >= 1) {
        Input.gI().createFormBanSLL(pl);
        return;
    }
    quantity = 1;
    unitCost = GOLD_PER_THOI_VANG;
} else {
    unitCost = Math.max(1L, item.template.gold / 4L);
}
long cost = unitCost * quantity;

// Trong sellItem() (thêm bounds cho where/index):
List<Item> src = (where == 0) ? pl.inventory.itemsBody : pl.inventory.itemsBag;
if (index < 0 || index >= src.size()) {
    Service.gI().sendThongBao(pl, "Không thể thực hiện");
    return;
}
item = src.get(index);
// ...
int quantity = Math.max(0, item.quantity);
long unitCost;
if (item.template.id == 457) {
    quantity = 1;
    unitCost = GOLD_PER_THOI_VANG;
} else {
    unitCost = Math.max(1L, item.template.gold / 4L);
}
long cost = unitCost * quantity;
if (pl.inventory.gold + cost > Inventory.LIMIT_GOLD) {
    Service.gI().sendThongBao(pl, "Vàng sau khi bán vượt quá giới hạn");
    return;
}
pl.inventory.gold += cost;
```

---

#### A3. `src/services_func/Input.java` (`SEC-01` `:455-487`, `SEC-12` `:595-621`, `TANG_NGOC_HONG` `:622-641`)

**Before (`:455-483` — `FIND_PLAYER_GIFT_RUBY`):**
```java
int soGem = Integer.parseInt(text[0]);
if (soGem <= 0) { ... return; }
int phi = (int) (soGem * 0.1); // Tính phí 10%
int tongGem = soGem + phi;     // TRÀN INT -> ÂM!
if (player.inventory.gem < tongGem) { ... return; }
...
player.inventory.gem -= tongGem; // TRỪ SỐ ÂM = CỘNG GEM VÔ HẠN!
int gemNhan = soGem;
int gemThucNhan = (int) (gemNhan * 0.9);
target.inventory.gem += gemThucNhan;
```

**After:**
```java
if (target.id == player.id) {
    Service.gI().sendThongBao(player, "Không thể tự tặng ngọc cho chính mình");
    return;
}
int soGem = Integer.parseInt(text[0]);
if (soGem <= 0 || soGem > 1_000_000) {
    Service.gI().sendThongBao(player, "Số ngọc xanh không hợp lệ (1 - 1.000.000)");
    return;
}
long phi = Math.max(1L, soGem / 10L);
long tongGem = (long) soGem + phi;
if ((long) player.inventory.gem < tongGem) {
    Service.gI().sendThongBao(player, "Bạn cần " + tongGem + " ngọc xanh để tặng (bao gồm phí 10%)");
    return;
}
Item item718 = InventoryService.gI().findItemBag(player, 718);
if (item718 == null || item718.quantity < 1) {
    Service.gI().sendThongBao(player, "Bạn cần 1 vé để tặng ngọc xanh");
    return;
}
player.inventory.gem -= (int) tongGem;
InventoryService.gI().subQuantityItemsBag(player, item718, 1);
InventoryService.gI().sendItemBags(player);
int gemThucNhan = (int) ((long) soGem - phi);
target.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) target.inventory.gem + gemThucNhan);
```

**Before (`:595-614` — `BANSLL`, `SEC-12`):**
```java
case BANSLL -> {
    int sltv = Math.abs(Integer.parseInt(text[0])); // Math.abs(Integer.MIN_VALUE) == -2147483648!
    long cost = (long) sltv * 37000000;
```

**After:**
```java
case BANSLL -> {
    int sltv;
    try {
        sltv = Integer.parseInt(text[0].trim());
    } catch (NumberFormatException e) {
        Service.gI().sendThongBao(player, "Số lượng không hợp lệ");
        return;
    }
    if (sltv <= 0 || sltv > 1000) {
        Service.gI().sendThongBao(player, "Số lượng trong khoảng 1 tới 1000");
        return;
    }
    long cost = (long) sltv * shop.ShopService.GOLD_PER_THOI_VANG;
```

**Before (`:622-641` — `TANG_NGOC_HONG`):**
```java
case TANG_NGOC_HONG -> {
    Player pl = Client.gI().getPlayer(text[0]);
    int numruby = Integer.parseInt((text[1]));
    if (pl != null) {
        if (numruby > 0 && player.inventory.ruby >= numruby) {
            Item item = InventoryService.gI().findItemBag(player, 2002);
            player.inventory.subGem(numruby); // SAI VÍ!
            PlayerService.gI().sendInfoHpMpMoney(player);
            pl.inventory.ruby += numruby;     // CÓ THỂ OVERFLOW INT!
            ...
            InventoryService.gI().subQuantityItemsBag(player, item, 1); // NẾU item == null -> tặng free!
```

**After:**
```java
case TANG_NGOC_HONG -> {
    if (text.length < 2) {
        Service.gI().sendThongBao(player, "Dữ liệu không hợp lệ");
        return;
    }
    Player pl = Client.gI().getPlayer(text[0]);
    int numruby;
    try {
        numruby = Integer.parseInt(text[1].trim());
    } catch (NumberFormatException e) {
        Service.gI().sendThongBao(player, "Số lượng hồng ngọc không hợp lệ");
        return;
    }
    if (pl == null || pl.id == player.id) {
        Service.gI().sendThongBao(player, "Người chơi không tồn tại, offline hoặc không hợp lệ");
        return;
    }
    if (numruby <= 0 || numruby > 1_000_000 || player.inventory.ruby < numruby) {
        Service.gI().sendThongBao(player, "Không đủ hồng ngọc để tặng hoặc số lượng vượt giới hạn");
        return;
    }
    Item item2002 = InventoryService.gI().findItemBag(player, 2002);
    if (item2002 == null || item2002.quantity < 1) {
        Service.gI().sendThongBao(player, "Bạn cần có 1 vật phẩm tặng hồng ngọc (#2002)");
        return;
    }
    player.inventory.subRuby(numruby); // Nếu chưa có hàm subRuby thì: player.inventory.ruby -= numruby;
    pl.inventory.ruby = (int) Math.min(Integer.MAX_VALUE, (long) pl.inventory.ruby + numruby);
    InventoryService.gI().subQuantityItemsBag(player, item2002, 1);
    InventoryService.gI().sendItemBags(player);
    PlayerService.gI().sendInfoHpMpMoney(player);
    PlayerService.gI().sendInfoHpMpMoney(pl);
    Service.gI().sendThongBao(player, "Tặng hồng ngọc thành công");
    Service.gI().sendThongBao(pl, "Bạn được " + player.name + " tặng " + numruby + " hồng ngọc");
}
```

---

#### A4. `src/services/InventoryService.java` (`SEC-12` `:201-213`, Chibi `:753-759`)

**Before (`:201-213`):**
```java
    public void subQuantityItem(List<Item> items, Item item, int quantity) {
        if (item != null) {
            for (Item it : items) {
                if (item.equals(it)) {
                    it.quantity -= quantity;
```

**After:**
```java
    public void subQuantityItem(List<Item> items, Item item, int quantity) {
        if (item != null && quantity > 0) {
            for (Item it : items) {
                if (item.equals(it)) {
                    it.quantity -= quantity;
                    if (it.quantity <= 0) {
                        this.removeItem(items, item);
                    }
                    break;
                }
            }
        }
    }
```

**Before (`:752-763` — Chibi x2 gold không kiểm `2 * qty` vượt `LIMIT_GOLD`):**
```java
            case 9:
                if (player.inventory.gold + item.quantity <= Inventory.LIMIT_GOLD) {
                    if (player.effectSkill.isChibi && player.typeChibi == 0) {
                        player.inventory.gold += item.quantity;
                    }
                    player.inventory.gold += item.quantity;
                    Service.gI().sendMoney(player);
                    return true;
                }
```

**After:**
```java
            case 9:
                long gain = item.quantity;
                if (player.effectSkill != null && player.effectSkill.isChibi && player.typeChibi == 0) {
                    gain *= 2L;
                }
                if (player.inventory.gold + gain <= Inventory.LIMIT_GOLD) {
                    player.inventory.gold += gain;
                    Service.gI().sendMoney(player);
                    return true;
                } else {
                    Service.gI().sendThongBao(player, "Vàng sau khi nhặt quá giới hạn cho phép");
                    return false;
                }
```

---

#### A5 & A6. `src/combine/ChuyenHoaTrangBi_Ngoc.java` (`TD-01`) & `ChuyenHoaTrangBi_Vang.java` (`TD-02`)

**Before (`ChuyenHoaTrangBi_Ngoc.java:91, 98-143` — copy nhầm từ `_Vang`):**
```java
// :91 npcSay.append("|2|Cần 5000 ngọc");
public static void thucHienChuyenHoa(Player player) {
    Item trangBiGoc = player.combineNew.itemsCombine.get(0);
    Item trangBiCanChuyenHoa = player.combineNew.itemsCombine.get(1);
    int goldChuyenHoa = 2_000_000_000;
    ...
    int chisogoc = trangBiCanChuyenHoa.itemOptions.get(0).param;
    chisogoc = (int) (chisogoc * Math.pow(1.1, levelTrangBi) * Math.pow(0.9, soLanRotCap));
    ...
    player.inventory.gold -= goldChuyenHoa;
    Service.gI().sendMoney(player);
    InventoryService.gI().addItemBag(player, newItem);
```

**After (`ChuyenHoaTrangBi_Ngoc.java`):**
```java
public static void thucHienChuyenHoa(Player player) {
    if (player.combineNew.itemsCombine.size() != 2) {
        Service.gI().sendThongBao(player, "Cần đúng 2 trang bị để chuyển hóa");
        return;
    }
    if (InventoryService.gI().getCountEmptyBag(player) < 1) {
        Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống");
        return;
    }
    final int gemChuyenHoa = 5000;
    if (player.inventory.getGem() < gemChuyenHoa) {
        Service.gI().sendThongBao(player, "Không đủ 5000 ngọc để chuyển hóa");
        return;
    }
    Item trangBiGoc = player.combineNew.itemsCombine.get(0);
    Item trangBiCanChuyenHoa = player.combineNew.itemsCombine.get(1);
    if (trangBiGoc == null || trangBiCanChuyenHoa == null || trangBiCanChuyenHoa.itemOptions.isEmpty()) {
        Service.gI().sendThongBao(player, "Trang bị không hợp lệ");
        return;
    }
    int levelTrangBi = 0, soLanRotCap = 0;
    for (ItemOption io : trangBiGoc.itemOptions) {
        if (io.optionTemplate.id == 72) levelTrangBi = io.param;
        else if (io.optionTemplate.id == 209) soLanRotCap += io.param;
    }
    long rawChiSo = Math.round(trangBiCanChuyenHoa.itemOptions.get(0).param * Math.pow(1.1, levelTrangBi) * Math.pow(0.9, soLanRotCap));
    int chisogoc = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, rawChiSo));
    Item newItem = ItemService.gI().createNewItem(trangBiCanChuyenHoa.template.id);
    // ... giữ nguyên vòng lặp add option (bỏ nhánh if (id == 72) trùng nhau) ...
    if (!InventoryService.gI().addItemBag(player, newItem)) {
        Service.gI().sendThongBao(player, "Hành trang đã đầy");
        return;
    }
    player.inventory.subGem(gemChuyenHoa);
    InventoryService.gI().subQuantityItemsBag(player, trangBiGoc, 1);
    InventoryService.gI().subQuantityItemsBag(player, trangBiCanChuyenHoa, 1);
    Service.gI().sendMoney(player);
    InventoryService.gI().sendItemBags(player);
    CombineService.gI().reOpenItemCombine(player);
    CombineService.gI().sendEffectSuccessCombine(player);
}
```

**After (`ChuyenHoaTrangBi_Vang.java:98-142` — tương tự nhưng kiểm và trừ vàng):**
```java
final long goldChuyenHoa = 2_000_000_000L;
if (player.combineNew.itemsCombine.size() != 2 || InventoryService.gI().getCountEmptyBag(player) < 1) {
    Service.gI().sendThongBao(player, "Cần đúng 2 trang bị và ít nhất 1 ô trống hành trang");
    return;
}
if (player.inventory.gold < goldChuyenHoa) {
    Service.gI().sendThongBao(player, "Không đủ 2 tỷ vàng để chuyển hóa");
    return;
}
// Kiểm tra trangBiGoc != null, trangBiCanChuyenHoa != null, !itemOptions.isEmpty(), clamp chisogoc long -> int
if (!InventoryService.gI().addItemBag(player, newItem)) {
    Service.gI().sendThongBao(player, "Hành trang đã đầy");
    return;
}
player.inventory.gold -= goldChuyenHoa;
// ... subQuantityItemsBag, sendMoney, sendItemBags, reOpenItemCombine, sendEffectSuccessCombine
```

---

#### A7. `src/combine/CheTaoTrangBiThienSu.java` (`TD-03` `:112-128` + `:154,163`)

**Before (`:112-128` — `else if (CtVip != null && mTS != null)` nuốt luôn 2 nhánh dưới!):**
```java
if (mTS != null && daMM != null && daNC != null && CtVip != null) {
    InventoryService.gI().subQuantityItemsBag(player, CtVip, 1);
    InventoryService.gI().subQuantityItemsBag(player, daNC, 1);
    InventoryService.gI().subQuantityItemsBag(player, mTS, 999);
    InventoryService.gI().subQuantityItemsBag(player, daMM, 1);
} else if (CtVip != null && mTS != null) {
    InventoryService.gI().subQuantityItemsBag(player, CtVip, 1);
    InventoryService.gI().subQuantityItemsBag(player, mTS, 999);
} else if (CtVip != null && mTS != null && daNC != null) { ... }
  else if (CtVip != null && mTS != null && daMM != null) { ... }
```

**After (trừ độc lập từng nguyên liệu hiện diện):**
```java
if (CtVip != null) InventoryService.gI().subQuantityItemsBag(player, CtVip, 1);
if (mTS != null)   InventoryService.gI().subQuantityItemsBag(player, mTS, 999);
if (daNC != null)  InventoryService.gI().subQuantityItemsBag(player, daNC, 1);
if (daMM != null)  InventoryService.gI().subQuantityItemsBag(player, daMM, 1);
```

**Before (`:153-163` — `CheTaoTS()` check `>= 5` nhưng trừ `99`):**
```java
Item itemTL = player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.isDHD()).findFirst().get();
Item itemManh = player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.isManhTS() && item.quantity >= 5).findFirst().get();
...
InventoryService.gI().subQuantityItemsBag(player, itemManh, 99);
```

**After (đồng bộ ngưỡng `99` và bỏ `.get()` trần):**
```java
Item itemTL = player.combineNew.itemsCombine.stream()
        .filter(item -> item.isNotNullItem() && item.isDHD()).findFirst().orElse(null);
Item itemManh = player.combineNew.itemsCombine.stream()
        .filter(item -> item.isNotNullItem() && item.isManhTS() && item.quantity >= 99).findFirst().orElse(null);
if (itemTL == null || itemManh == null) {
    Service.gI().sendThongBao(player, "Cần 1 trang bị Hủy Diệt và đủ 99 mảnh Thiên Sứ");
    return;
}
```
*(Ghi chú: Kiểm tra `TD-31` ở Batch 0D hoặc kèm luôn tại đây nếu muốn bỏ `tilemacdinh = 100;` hardcoded ở `:76` và đổi `opt 15` → `opt 41` ở `:97`.)*

---

#### A8. `src/database/PlayerDAO.java` (`SEC-04` `:1091-1128`)

**Before (`:1091-1128`):**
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
        } ...
    }
```

**After (atomic SQL guard + `num > 0` + `try-with-resources` cho cả `subvnd` và `MuaThanhVien`):**
```java
    public static boolean subvnd(Player player, int num) {
        if (num <= 0 || player == null || player.getSession() == null) {
            return false;
        }
        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE account SET vnd = vnd - ? WHERE id = ? AND vnd >= ?")) {
            ps.setInt(1, num);
            ps.setInt(2, player.getSession().userId);
            ps.setInt(3, num);
            if (ps.executeUpdate() != 1) {
                return false;
            }
            player.getSession().vnd = Math.max(0, player.getSession().vnd - num);
            return true;
        } catch (Exception e) {
            Logger.logException(PlayerDAO.class, e, "Lỗi update vnd " + player.name);
            return false;
        }
    }

    public static boolean MuaThanhVien(Player player, int num) {
        if (num <= 0 || player == null || player.getSession() == null) {
            return false;
        }
        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE account SET vnd = vnd - ?, active = ? WHERE id = ? AND vnd >= ?")) {
            ps.setInt(1, num);
            ps.setInt(2, player.getSession().actived ? 1 : 0);
            ps.setInt(3, player.getSession().userId);
            ps.setInt(4, num);
            if (ps.executeUpdate() != 1) {
                return false;
            }
            player.getSession().vnd = Math.max(0, player.getSession().vnd - num);
            return true;
        } catch (Exception e) {
            Logger.logException(PlayerDAO.class, e, "Lỗi update mua thành viên " + player.name);
            return false;
        }
    }
```

---

#### A9. `src/services_func/Trade.java` (`SEC-06` `:44-49, :96-125, :318-375, :442-480` + `:456`)

**Thay đổi thiết yếu:**
1. Thêm field `private boolean locked1; private boolean locked2;` (khởi tạo `false`).
2. `synchronized` cho `addItemTrade()`, `lockTran()` — chặn sửa vàng/item sau khi đã khóa hoặc đã accept.
3. Bound check `index` và thêm `return;` sau cảnh báo Rương Gỗ `570`.
4. Chặn `startTrade()` ghi đè `player.inventory.itemsBag = itemsBag1` bằng snapshot cũ (phải re-validate đối chiếu live bag khi commit, hoặc **chặn dùng item / drop / bán / ký gửi trong lúc `TransactionService.PLAYER_TRADE.containsKey(pl)`** — ngắn gọn nhất cho hotfix Phase 0 là kết hợp cả kiểm tra live bag khớp `bagBefore` + chặn `lock`).
5. Sửa `:456` và `:464`: kiểm tra `!player1.isBot` / `!player2.isBot` cho đúng người nhận (`itemsTrade1` → túi `player2`, `itemsTrade2` → túi `player1`).

**Before (`:96-124`):**
```java
    public void addItemTrade(Player pl, byte index, int quantity) {
        if (this.finished || this.player1 == null || this.player2 == null) { return; }
        ...
        if (pl.equals(this.player1)) { goldTrade1 = quantity; } else { goldTrade2 = quantity; }
        ...
        item = itemsBag1.get(index);
        if (item.template.id == 570) {
            Service.gI().sendThongBao(pl, "Không thể giao dịch Rương Gỗ");
        }
```

**After (`addItemTrade` & `lockTran` & `startTrade`):**
```java
    // Thêm 2 field trong class Trade:
    private boolean locked1;
    private boolean locked2;

    public synchronized void addItemTrade(Player pl, byte index, int quantity) {
        if (this.finished || this.player1 == null || this.player2 == null) {
            return;
        }
        boolean isP1 = pl.equals(this.player1);
        if ((isP1 && this.locked1) || (!isP1 && this.locked2) || this.accept1 || this.accept2) {
            return;
        }
        if (pl.getSession() == null || !pl.getSession().actived) { ... return; }
        if (index == -1) {
            if (quantity > MAX_GOLD_TRADE_PER_TIME || quantity < 0 || quantity > pl.inventory.gold) {
                Service.gI().sendThongBao(pl, "Số vàng giao dịch không hợp lệ.");
                sendUpdateGoldTrade(pl);
                return;
            }
            if (isP1) goldTrade1 = quantity; else goldTrade2 = quantity;
            return;
        }
        List<Item> bag = isP1 ? itemsBag1 : itemsBag2;
        if (index < 0 || index >= bag.size()) {
            return;
        }
        Item item = bag.get(index);
        if (item == null || !item.isNotNullItem()) {
            return;
        }
        if (item.template.id == 570) {
            Service.gI().sendThongBao(pl, "Không thể giao dịch Rương Gỗ");
            removeItemTrade(pl, index);
            return;
        }
        if (quantity <= 0 || quantity > item.quantity) {
            return;
        }
        // ... phần còn lại giữ nguyên ...
    }

    // Trong lockTran(Player pl): thêm synchronized + bật locked1/locked2 = true + kiểm null player2 khi finally
    public synchronized void lockTran(Player pl) {
        if (this.finished || this.player1 == null || this.player2 == null) {
            return;
        }
        if (pl.equals(this.player1)) this.locked1 = true;
        else if (pl.equals(this.player2)) this.locked2 = true;
        else return;
        // ... gửi packet -86 sub 6 (tiện tay kiểm version người NHẬN: player2 ở nhánh p1, player1 ở nhánh p2 - SEC-23) ...
        // finally:
        Player p1 = this.player1, p2 = this.player2;
        if (p2 != null && p2.isBot && p1 != null && pl.equals(p1)) {
            ((Bot) p2).shop.CheckTraDe(itemsTrade1);
        }
    }

    // Trong startTrade():
    // 1. Bắt buộc cả 2 đã lock:
    if (!this.locked1 || !this.locked2) { return; }
    // 2. Xác minh túi live CHƯA bị thay đổi kể từ lúc mở trade (chặn stale snapshot dupe!):
    if (!isBagSnapshotEqual(player1.inventory.itemsBag, bag1Before)
            || !isBagSnapshotEqual(player2.inventory.itemsBag, bag2Before)) {
        Service.gI().sendThongBao(player1, "Hành trang đã thay đổi, giao dịch bị hủy.");
        Service.gI().sendThongBao(player2, "Hành trang đã thay đổi, giao dịch bị hủy.");
        cancelTrade();
        return;
    }
    // 3. Sửa :456 & :464:
    for (Item item : itemsTrade1) {
        if (!player2.isBot) {
            if (!InventoryService.gI().addItemList(itemsBag2, item)) {
                tradeStatus = FAIL_NOT_ENOUGH_BAG_P1;
                break;
            }
        }
    }
    // :464 kiểm tra !player1.isBot thay vì !player2.isBot
    for (Item item : itemsTrade2) {
        if (!player1.isBot) {
            if (!InventoryService.gI().addItemList(itemsBag1, item)) {
                tradeStatus = FAIL_NOT_ENOUGH_BAG_P2;
                break;
            }
        }
    }

    private static boolean isBagSnapshotEqual(List<Item> live, List<Item> snap) {
        if (live == null || snap == null || live.size() != snap.size()) return false;
        for (int i = 0; i < live.size(); i++) {
            Item a = live.get(i), b = snap.get(i);
            boolean aNull = (a == null || !a.isNotNullItem());
            boolean bNull = (b == null || !b.isNotNullItem());
            if (aNull != bNull) return false;
            if (!aNull && (a.template.id != b.template.id || a.quantity != b.quantity)) return false;
        }
        return true;
    }
```

---

#### A10. `src/map/Zone.java` (`TD-09` `:334, :364-391`)

**Before (`:334, :383-391, :408`):**
```java
boolean picked = false; // :334
if (InventoryService.gI().addItemBag(player, item)) {
    ...
    // :383-388 LUÔN FALSE vì picked = true nằm ở :408!
    if (picked) {
        if (itemMap.itemTemplate.id != 74) {
            itemMap.isPickedUp = true;
        }
    }
```

**After:**
```java
if (InventoryService.gI().addItemBag(player, item)) {
    // Đánh dấu ĐÃ NHẶT ngay sau khi addItemBag thành công (trong synchronized(itemMap))
    if (itemMap.itemTemplate.id != 74 && itemMap.itemTemplate.id != 78) {
        itemMap.isPickedUp = true;
    }
    int itemType = item.template.type;
    Message msg;
    try {
        // ... gửi msg -20 như cũ, bỏ khối `if (picked)` thừa ...
        if (!(this.map.mapId >= 21 && this.map.mapId <= 23
                && itemMap.itemTemplate != null && itemMap.itemTemplate.id == 74
                || this.map.mapId >= 42 && this.map.mapId <= 44
                && itemMap.itemTemplate != null && itemMap.itemTemplate.id == 78)) {
            removeItemMap(itemMap);
        }
    } catch (Exception e) {
        Logger.logException(Zone.class, e);
    }
}
```

---

#### A11. `src/matches/ThachDau.java` (`:17-68`)

**Before (`:20, :24-28, :47-49, :61-68`):**
```java
this.goldReward = goldThachDau / 100 * 80; // mất phần lẻ & có thể 0 nếu < 100
// start():
this.p1.inventory.gold -= this.goldThachDau;
this.p2.inventory.gold -= this.goldThachDau;
// reward():
plWin.inventory.gold += this.goldReward; // Thắng: -1x + 0.8x = -0.2x!
// sendResult():
(p1.equals(plLose) ? p1 : p2).inventory.gold -= this.goldThachDau; // Thua: -2x!
```

**After (escrow 2x tổng pot tại `start()`, thắng nhận `2x * 80% = 1.6x` lãi `+0.6x` hoặc `1.8x` lãi `+0.8x` tuỳ phí nhà cái 10%–20%, KHÔNG trừ lần 2 ở `sendResult()`):**
```java
public ThachDau(Player p1, Player p2, int goldThachDau) {
    super(TYPE_PVP.THACH_DAU, p1, p2);
    this.goldThachDau = Math.max(0, goldThachDau);
    // Tổng tiền cược 2 bên = 2 * goldThachDau; thu phí 10% -> người thắng nhận 180% tiền cược 1 bên (lãi +80%)
    this.goldReward = ((long) this.goldThachDau * 2L * 90L) / 100L;
}

@Override
public void start() {
    if (this.p1.inventory.gold < this.goldThachDau || this.p2.inventory.gold < this.goldThachDau) {
        Service.gI().sendThongBao(this.p1, "Một trong hai bên không đủ vàng thách đấu");
        Service.gI().sendThongBao(this.p2, "Một trong hai bên không đủ vàng thách đấu");
        this.dispose();
        return;
    }
    this.p1.inventory.gold -= this.goldThachDau;
    this.p2.inventory.gold -= this.goldThachDau;
    Service.gI().sendMoney(this.p1);
    Service.gI().sendMoney(this.p2);
    super.start();
}

@Override
public void reward(Player plWin) {
    plWin.inventory.gold = Math.min(Inventory.LIMIT_GOLD, plWin.inventory.gold + this.goldReward);
    Service.gI().sendMoney(plWin);
}

@Override
public void sendResult(Player plLose, TYPE_LOSE_PVP typeLose) {
    // XÓA 2 dòng `inventory.gold -= this.goldThachDau;` (đã trừ ở start()!)
    if (typeLose == TYPE_LOSE_PVP.RUNS_AWAY) {
        Player plL = Client.gI().getPlayer(plLose.id);
        Player plWin = p1.equals(plLose) ? p2 : p1;
        Service.gI().sendThongBao(plWin, (plL == null ? "Đối thủ rời game" : "Đối thủ sợ quá bỏ chạy")
                + ", bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
        Service.gI().sendThongBao(plLose, "Bạn bị xử thua vì đã bỏ chạy");
    } else if (typeLose == TYPE_LOSE_PVP.DEAD) {
        Player plWin = p1.equals(plLose) ? p2 : p1;
        Service.gI().sendThongBao(plWin, "Đối thủ đã kiệt sức, bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
        Service.gI().sendThongBao(plLose, "Bạn đã thua vì đã kiệt sức");
    }
    Service.gI().sendMoney(plLose);
    if (!p1.equals(plLose)) {
        AchievementService.gI().checkDoneTask(p1, ConstAchievement.TRAM_TRAN_TRAM_THANG);
    }
}
```
*(Ghi chú: Nhớ `import player.Inventory;` ở đầu `ThachDau.java`. Tùy chọn ride-along cho Batch 0A+ nếu còn dư thời gian: `SEC-13` `GiftCodeService.java` item `457` + `TD-12` `TaiTaoCapsuleKichHoat.java` bag check.)*

---

### Checklist Tái Hiện Exploit & Smoke-Test (Batch 0A)

| Test Case | Cách tái hiện TRƯỚC khi vá | Kết quả bắt buộc SAU khi vá |
|---|---|---|
| Ký gửi vàng→`457` | Đăng bán 1 item với giá `100` vàng/TV, acc khác mua | Cả người mua & người bán đều dùng **Thỏi vàng `457`**; người mua bị trừ đúng `100 TV`, người bán nhận `90 TV`. |
| Ký gửi up-top & fee order | Ký gửi index `999` khi có `1 TV` trong túi | Báo `"Ô hành trang không hợp lệ"`, **KHÔNG** bị mất `1 TV`. Up-top trừ đúng `5 Ngọc`. |
| `ShopService` ruby & TV | Mua item bán bằng `ruby` khi `gem = 0, ruby = 100`; bán 1 TV từ shop vs `BANSLL` | Mua `ruby` thành công khi `gem = 0`; bán TV cả 2 nơi trả đúng `37,000,000` vàng/TV; `quantity` lớn không bị âm. |
| `SEC-01` Gift Ruby | Gửi `soGem = 2000000000` qua `FIND_PLAYER_GIFT_RUBY` | Bị chặn `"Số ngọc xanh không hợp lệ (1 - 1.000.000)"`, gem 2 bên giữ nguyên. |
| `SEC-12` `BANSLL` | Gửi `-2147483648` qua form bán TV số lượng lớn | Bị chặn `"Số lượng trong khoảng 1 tới 1000"`. |
| `TANG_NGOC_HONG` | Gửi tặng khi `ruby = 100, gem = 0`, không có item `2002` | Báo thiếu `#2002`; khi có `#2002` thì trừ `ruby` (KHÔNG trừ `gem`), cộng `ruby` cho người nhận. |
| `TD-01` / `TD-02` Chuyển hóa | Chuyển hóa với `0` vàng / `0` ngọc hoặc túi đầy | Bị từ chối; không xuất hiện số dư âm. Chuyển hóa ngọc trừ đúng `5000 ngọc`. |
| `TD-03` Chế tạo TS | Cung cấp `CtVip + 999 mảnh + 1 daNC` (không có `daMM`) | `daNC` bị trừ đúng `1` sau lần chế tạo. `CheTaoTS` yêu cầu đủ `99` mảnh. |
| `SEC-04` `subvnd` race | Gửi 2 lệnh mua đồng thời khi `vnd == giá 1 lần` | Chỉ 1 lệnh `executeUpdate() == 1` thành công; `account.vnd >= 0` trong DB. |
| `SEC-06` Trade | (1) Dùng/vứt item lúc mở trade rồi accept; (2) đổi vàng sau lock; (3) bỏ Rương Gỗ `570` | (1) Giao dịch tự hủy `"Hành trang đã thay đổi"`; (2) không sửa được offer sau lock; (3) `570` bị loại ra. |
| `TD-09` Pick race | 2 player bấm nhặt cùng `itemMapId` liên tục | Chỉ 1 player nhận item (`isPickedUp == true`). |
| `ThachDau` | Cược `10,000,000` vàng, P1 thắng | P1 lãi `+8,000,000` (nhận `18M`), P2 lỗ đúng `-10,000,000` (không còn `-20M`). |
| Chibi x2 gold | Bật Chibi `typeChibi=0`, nhặt vàng khi `gold = LIMIT_GOLD - 5000` với drop `4000` | Báo quá giới hạn (không vượt `LIMIT_GOLD`). |

### Rollback Plan (Batch 0A)
- Revert merge commit PR-0A (`git revert -m 1 <merge_sha_0A>`), build lại jar Java và restart game server.
- Batch 0A **không** thay đổi schema SQL nên không cần rollback database.

---

## Batch 0B — Server Stability, Thread Leaks, CPU Spins & Auth/Path Traversal

- **Effort ước tính:** **3.0–4.0 giờ** (code 2–2.5h + load/smoke-test 1–1.5h)
- **Mức rủi ro:** Thấp (giảm tải CPU/thread ngay lập tức, đóng cửa lỗ hổng path traversal & unauth rename)

### Danh sách file cần sửa (Batch 0B)

| # | File | Ref Audit | Lỗi chính |
|---|---|---|---|
| B1 | [`src/server/Controller.java`](file:///d:/Game/SRCGAME/src/server/Controller.java) + [`src/data/DataGame.java`](file:///d:/Game/SRCGAME/src/data/DataGame.java) | `SEC-02` | `cmd 66` không auth, path traversal đọc `.png` tùy ý qua `imgName` / `zoomLevel` |
| B2 | [`src/services_func/Input.java`](file:///d:/Game/SRCGAME/src/services_func/Input.java) | `SEC-03` | `CHANGE_NAME` thiếu `isAdmin()`, thiếu regex tên, leak `LocalResultSet` tại `:498,515` |
| B3 | [`src/services/PlayerService.java`](file:///d:/Game/SRCGAME/src/services/PlayerService.java) | `#119`/`#124` | `:254` `ban = 0` (mở khóa thay vì khóa tài khoản!) |
| B4 | [`src/services_dungeon/TrainingService.java`](file:///d:/Game/SRCGAME/src/services_dungeon/TrainingService.java) | `TD-04` | `Executors.newSingleThreadExecutor()` leak vĩnh viễn + trừ gem trước check `zone` |
| B5 | [`src/matches/TraThu.java`](file:///d:/Game/SRCGAME/src/matches/TraThu.java) | `TD-05` | `Executors.newSingleThreadExecutor()` leak vĩnh viễn + thiếu null check `zone` |
| B6 | [`src/boss/Boss.java`](file:///d:/Game/SRCGAME/src/boss/Boss.java) | `TD-06` | `while (prepareBom)` busy-wait 100% CPU suốt 2.5s |
| B7 | [`src/player/Pet.java`](file:///d:/Game/SRCGAME/src/player/Pet.java) | `TD-07` | `PROTECT` pet `HAKAI` giết xuyên map bỏ qua range/PK/KI/cooldown |
| B8 | [`src/shop_ky_gui/ConsignShopManager.java`](file:///d:/Game/SRCGAME/src/shop_ky_gui/ConsignShopManager.java) | `TD-08`, `#120`/`#124` | `TRUNCATE` + CME xóa sạch ký gửi + SQLi `String.format` + leak `Statement` |
| B9 | [`src/matches/dai_hoi_vo_thuat/SuperRank.java`](file:///d:/Game/SRCGAME/src/matches/dai_hoi_vo_thuat/SuperRank.java) | `#118`/`#124` | `newFixedThreadPool(1)`, `getGem() > 0` trước `subGem(3)`/`subGem(2)`, thiếu `sendMoney` |
| B10 | [`src/boss/MajinBuu_12h/Mabu.java`](file:///d:/Game/SRCGAME/src/boss/MajinBuu_12h/Mabu.java) | `TD-15` | Chia 0 khi `secondsRest == 3`, null `zoneFinal` & `plAtt` |

---

### Blueprint Code Chi Tiết (Batch 0B)

#### B1. `src/server/Controller.java:424-426` & `src/data/DataGame.java:528-545` (`SEC-02`)

**Before (`Controller.java:424-426`):**
```java
case 66:
    DataGame.sendImageByName(_session, _msg.reader().readUTF());
    break;
```

**After (`DataGame.java:528-545` — whitelist + canonical path check + clamp zoom `1..4`):**
```java
    public static void sendImageByName(MySession session, String imgName) {
        if (session == null || imgName == null
                || !imgName.matches("[A-Za-z0-9_.-]{1,64}") || imgName.contains("..")) {
            return;
        }
        int zoom = Math.max(1, Math.min(4, session.zoomLevel));
        java.nio.file.Path base = java.nio.file.Paths.get("data", "img_by_name", "x" + zoom).toAbsolutePath().normalize();
        java.nio.file.Path target = base.resolve(imgName + ".png").normalize();
        if (!target.startsWith(base)) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(66);
            msg.writer().writeUTF(imgName);
            msg.writer().writeByte(Manager.getNFrameImageByName(imgName));
            final byte[] data = FileIO.readFile(target.toString());
            if (data == null) {
                msg.writer().writeInt(0);
            } else {
                msg.writer().writeInt(data.length);
                msg.writer().write(data);
            }
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
```
*(Ghi chú: Client tải ảnh UI trước khi tạo nhân vật nên giữ `cmd 66` không chặn `player == null`, nhưng khóa chặt traversal + `zoomLevel` + length `<= 64`.)*

---

#### B2. `src/services_func/Input.java:495-520` (`SEC-03` — `CHANGE_NAME` + đóng `LocalResultSet`)

**Before (`:495-516`):**
```java
case CHANGE_NAME -> {
    Player plChanged = (Player) PLAYER_ID_OBJECT.get((int) player.id);
    if (plChanged != null) {
        if (LocalManager.executeQuery("select * from player where name = ?", text[0]).next()) {
            ...
        } else {
            plChanged.name = text[0]; // KHÔNG check isAdmin(), KHÔNG regex, LEAK rs!
            LocalManager.executeUpdate("update player set name = ? where id = ?", plChanged.name, plChanged.id);
```

**After:**
```java
case CHANGE_NAME -> {
    if (!player.isAdmin()) {
        Service.gI().sendThongBao(player, "Bạn không có quyền thực hiện thao tác này");
        return;
    }
    if (text.length < 1 || text[0] == null || !text[0].matches("[a-zA-Z0-9]{5,10}")) {
        Service.gI().sendThongBao(player, "Tên chỉ gồm a-z, 0-9 và dài 5–10 ký tự");
        return;
    }
    Player plChanged = (Player) PLAYER_ID_OBJECT.get((int) player.id);
    if (plChanged == null) return;
    boolean exists = false;
    LocalResultSet rs = null;
    try {
        rs = LocalManager.executeQuery("SELECT id FROM player WHERE name = ? LIMIT 1", text[0]);
        exists = rs != null && rs.first();
    } finally {
        if (rs != null) rs.dispose();
    }
    if (exists) {
        Service.gI().sendThongBao(player, "Tên nhân vật đã tồn tại");
    } else {
        plChanged.name = text[0].toLowerCase(java.util.Locale.ROOT);
        LocalManager.executeUpdate("UPDATE player SET name = ? WHERE id = ?", plChanged.name, plChanged.id);
        Service.gI().player(plChanged);
        Service.gI().Send_Caitrang(plChanged);
        Service.gI().sendFlagBag(plChanged);
        Zone zone = plChanged.zone;
        if (zone != null) {
            ChangeMapService.gI().changeMap(plChanged, zone, plChanged.location.x, plChanged.location.y);
        }
        Service.gI().sendThongBao(plChanged, "Chúc mừng bạn đã có cái tên mới");
        Service.gI().sendThongBao(player, "Đổi tên người chơi thành công");
    }
}
```
*(Áp dụng mẫu `try { rs = ...; } finally { if (rs != null) rs.dispose(); }` tương tự cho dòng `:515` trong `CHANGE_NAME_BY_ITEM`!)*

---

#### B3. `src/services/PlayerService.java:253-263`

**Before (`:253-257`):**
```java
    public void banPlayer(Player playerBaned) {
        try {
            LocalManager.executeUpdate("update account set ban = 0 where id = ? and username = ?",
                    playerBaned.getSession().userId, playerBaned.getSession().uu);
        } catch (Exception e) {
        }
```

**After:**
```java
    public void banPlayer(Player playerBaned) {
        if (playerBaned == null || playerBaned.getSession() == null) {
            return;
        }
        try {
            LocalManager.executeUpdate("UPDATE account SET ban = 1 WHERE id = ? AND username = ?",
                    playerBaned.getSession().userId, playerBaned.getSession().uu);
        } catch (Exception e) {
            Logger.logException(PlayerService.class, e);
        }
        Service.gI().sendThongBao(playerBaned,
                "Tài khoản của bạn đã bị khóa\nGame sẽ mất kết nối sau 5 giây...");
        playerBaned.idMark.setLastTimeBan(System.currentTimeMillis());
        playerBaned.idMark.setBan(true);
    }
```

---

#### B4. `src/services_dungeon/TrainingService.java:145-177` (`TD-04`)

**Before (`:154-171`):**
```java
Executors.newSingleThreadExecutor().submit(() -> {
    try {
        player.inventory.subGem(1);
        Thread.sleep(1000);
        if (player.zone == null) { return; }
        ...
    } catch (InterruptedException e) {}
}, "Luyện Tập");
```

**After (dùng 1 shared daemon `ScheduledExecutorService`, kiểm `zone` & `getGem() >= 1` trước khi trừ):**
```java
private static final ScheduledExecutorService TRAIN_SCHED = Executors.newSingleThreadScheduledExecutor(r -> {
    Thread t = new Thread(r, "TrainingService-Sched");
    t.setDaemon(true);
    return t;
});
// Trong tnsmLuyenTapUp():
if (player.zone == null || player.zone.map == null) {
    return;
}
// ... nhánh auto-train:
if (player.inventory.getGem() >= 1) {
    player.inventory.subGem(1);
    Service.gI().sendMoney(player);
    final long gainTnsm = tnsm;
    final int mins = time / 60;
    TRAIN_SCHED.schedule(() -> {
        try {
            if (player.zone == null || player.beforeDispose) {
                return;
            }
            player.lastMapOffline = player.zone.map.mapId;
            player.lastZoneOffline = player.zone.zoneId;
            player.lastXOffline = player.location.x;
            Service.gI().addSMTN(player, (byte) 2, gainTnsm, false);
            player.teleTapTuDong = true;
            player.thongBaoTapTuDong = "Bạn tăng được " + Util.numberToMoney(gainTnsm)
                    + " sức mạnh trong thời gian " + mins + " phút tập luyện Offline, -1 ngọc (phí đăng ký tập tự động)";
            ChangeMapService.gI().changeMapBySpaceShip(player, player.mapIdDangTapTuDong, 0, Util.nextInt(200, 400));
        } catch (Exception e) {
            Logger.logException(TrainingService.class, e);
        }
    }, 1, TimeUnit.SECONDS);
}
```

---

#### B5. `src/matches/TraThu.java:18-35` (`TD-05`)

**Before (`:20-34`):**
```java
if (!p1.zone.equals(p2.zone)) { ... }
Executors.newSingleThreadExecutor().submit(() -> {
    try { Thread.sleep(3000); } catch (InterruptedException e) {}
    super.start();
});
```

**After:**
```java
private static final java.util.concurrent.ScheduledExecutorService TRATHU_SCHED =
        java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "TraThu-Sched");
            t.setDaemon(true);
            return t;
        });

@Override
public void start() {
    if (p1 == null || p2 == null || p1.zone == null || p2.zone == null) {
        return;
    }
    if (!p1.zone.equals(p2.zone)) {
        p1.changeMapVIP = true;
        ChangeMapService.gI().changeMap(p1,
                p2.zone,
                p2.location.x + Util.nextInt(-5, 5), p2.location.y);
    }
    Service.gI().sendThongBao(p2, "Có người đang đến tìm bạn để trả thù");
    Service.gI().chat(p1, "Mày tới số rồi con ạ!");
    TRATHU_SCHED.schedule(() -> {
        try {
            super.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }, 3, java.util.concurrent.TimeUnit.SECONDS);
}
```

---

#### B6. `src/boss/Boss.java:900-922` (`TD-06`)

**Before (`:900-922` — spin 100% CPU suốt 2.5s):**
```java
while (prepareBom) {
    if (Util.canDoWithTime(lastTime, 2500)) {
        setDie(this);
        die(plAtt);
        long dame = Boss.this.nPoint.hpMax;
        for (Mob mob : Boss.this.zone.mobs) { ... }
        List<Player> playersMap = Boss.this.zone.getNotBosses();
        ...
        prepareBom = false;
    }
}
```

**After (lập lịch trên `ScheduledExecutorService` chung, không block thread):**
```java
// Khai báo static field trong Boss.java:
private static final java.util.concurrent.ScheduledExecutorService BOM_SCHED =
        java.util.concurrent.Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r, "Boss-Bom-Sched");
            t.setDaemon(true);
            return t;
        });

// Thay toàn bộ vòng while (prepareBom) bằng:
BOM_SCHED.schedule(() -> {
    try {
        if (!prepareBom) {
            return;
        }
        Zone z = Boss.this.zone;
        setDie(Boss.this);
        die(plAtt);
        if (z != null && z.map != null) {
            long dame = Boss.this.nPoint.hpMax;
            for (Mob mob : new java.util.ArrayList<>(z.mobs)) {
                if (mob != null && !mob.isDie()) {
                    mob.injured(Boss.this, dame, true);
                }
            }
            if (!MapService.gI().isMapOffline(z.map.mapId)) {
                for (Player pl : new java.util.ArrayList<>(z.getNotBosses())) {
                    if (pl != null && !Boss.this.equals(pl)) {
                        pl.injured(Boss.this, dame, false, false);
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        Service.gI().Send_Info_NV(pl);
                    }
                }
            }
        }
    } catch (Exception e) {
        Logger.logException(Boss.class, e);
    } finally {
        prepareBom = false;
    }
}, 2500, java.util.concurrent.TimeUnit.MILLISECONDS);
```

---

#### B7. `src/player/Pet.java:377-387` (`TD-07`)

**Before (`:377-387` — `HAKAI` xuyên map không check range/PK/KI/cooldown):**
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

**After (kiểm cùng map, đúng range, còn sống, đúng cooldown & tỷ lệ hợp lý + không xuyên PK/bất tử):**
```java
int disToPlayer = Util.getDistance(this, playerAttack);
if ((this.typePet == 2 || this.typePet == 4 || this.typePet == 5)
        && disToPlayer <= ARANGE_ATT_SKILL1
        && playerAttack.zone == this.zone
        && !playerAttack.isDie()
        && canAttack()
        && SkillService.gI().canUseSkillWithCooldown(this)
        && SkillService.gI().canUseSkillWithMana(this)
        && Util.isTrue(1, 20)
        && playerAttack.nPoint.hp < playerAttack.nPoint.hpMax / 5
        && !playerAttack.nPoint.islinhthuydanhbac
        && !playerAttack.isBoss) {
    playerAttack.setDie(this);
    Service.gI().chat(this, "HAKAI " + playerAttack.name + "!");
    Service.gI().sendThongBao(playerAttack, "Bạn đã bị Hakai!");
} else {
    petSay(playerAttack);
}
```
*(Nhớ xóa dòng khai báo trùng `int disToPlayer = Util.getDistance(this, playerAttack);` ngay phía dưới `:389`!)*

---

#### B8. `src/shop_ky_gui/ConsignShopManager.java:31-46` (`TD-08` + SQLi `#120`/`#124`)

**Before (`:31-46` — `TRUNCATE` + CME + `String.format` SQLi + leak `Statement`):**
```java
public List<ConsignItem> listItem = new ArrayList<>();

public void save() {
    try (Connection con = LocalManager.getConnection();) {
        Statement s = con.createStatement();
        s.execute("TRUNCATE shop_ky_gui");
        for (ConsignItem it : this.listItem) {
            if (it != null) {
                s.execute(String.format("INSERT INTO `shop_ky_gui` ... VALUES ('%s',...)", ...));
            }
        }
    } catch (Exception e) { e.printStackTrace(); }
}
```

**After (snapshot thread-safe + transaction `DELETE` + batched `PreparedStatement` + rollback khi lỗi):**
```java
public final List<ConsignItem> listItem = java.util.Collections.synchronizedList(new ArrayList<>());

public void save() {
    List<ConsignItem> snapshot;
    synchronized (this.listItem) {
        snapshot = new ArrayList<>(this.listItem);
    }
    final String insertSql = "INSERT INTO `shop_ky_gui` "
            + "(`id`,`player_id`,`tab`,`item_id`,`gold`,`gem`,`quantity`,`itemOption`,`isUpTop`,`isBuy`) "
            + "VALUES (?,?,?,?,?,?,?,?,?,?)";
    try (Connection con = LocalManager.getConnection()) {
        boolean oldAuto = con.getAutoCommit();
        con.setAutoCommit(false);
        try (Statement del = con.createStatement();
             java.sql.PreparedStatement ps = con.prepareStatement(insertSql)) {
            del.executeUpdate("DELETE FROM `shop_ky_gui`");
            for (ConsignItem it : snapshot) {
                if (it == null) continue;
                String optJson = JSONValue.toJSONString(it.options);
                if (optJson == null || "null".equals(optJson)) optJson = "[]";
                ps.setInt(1, it.id);
                ps.setInt(2, it.player_sell);
                ps.setInt(3, it.tab);
                ps.setShort(4, it.itemId);
                ps.setInt(5, it.goldSell);
                ps.setInt(6, it.gemSell);
                ps.setInt(7, it.quantity);
                ps.setString(8, optJson);
                ps.setInt(9, it.isUpTop);
                ps.setInt(10, it.isBuy ? 1 : 0);
                ps.addBatch();
            }
            ps.executeBatch();
            con.commit();
        } catch (Exception ex) {
            con.rollback();
            throw ex;
        } finally {
            con.setAutoCommit(oldAuto);
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
}
```

---

#### B9. `src/matches/dai_hoi_vo_thuat/SuperRank.java:34, :174-196`

**Before (`:34` & `:181-188`):**
```java
private static final ExecutorService threadPool = Executors.newFixedThreadPool(1); // nghẽn 1 trận/lần!
// :181-188
if (!playerWon && loser.superRank.ticket > 0) {
    loser.superRank.ticket--;
} else if (!playerWon && loser.inventory.getGem() > 0) {
    loser.inventory.subGem(3); // gem=1..2 -> ÂM!
    Service.gI().sendMoney(loser);
} else if (playerWon && winner.superRank.ticket == 0 && winner.inventory.getGem() > 0) {
    winner.inventory.subGem(2); // gem=1 -> ÂM + thiếu sendMoney!
}
```

**After:**
```java
// :34 — mở rộng pool có giới hạn + daemon thread
private static final ExecutorService threadPool = Executors.newFixedThreadPool(
        Math.max(4, Runtime.getRuntime().availableProcessors()),
        r -> { Thread t = new Thread(r, "SuperRank-Worker"); t.setDaemon(true); return t; }
);

// :181-188 — kiểm đúng >= 3 / >= 2 + sendMoney cả 2 nhánh
if (!playerWon) {
    if (loser.superRank.ticket > 0) {
        loser.superRank.ticket--;
    } else if (loser.inventory.getGem() >= 3) {
        loser.inventory.subGem(3);
        Service.gI().sendMoney(loser);
    }
} else if (winner.superRank.ticket == 0 && winner.inventory.getGem() >= 2) {
    winner.inventory.subGem(2);
    Service.gI().sendMoney(winner);
}
```
*(Ghi chú thêm từ `#124`: ở `:174-175` kiểm tra nếu `playerId` đang online thì lấy từ `Client.gI().getPlayer(playerId)` trước khi fallback `SuperRankService.gI().loadPlayer()`, tránh ghi đè dữ liệu cũ.)*

---

#### B10. `src/boss/MajinBuu_12h/Mabu.java:174-189` (`TD-15`)

**Before (`:174-177, :188`):**
```java
this.percent = (int) (elapsedTime * 100 / ((secondsRest - 3) * 1000));
if (percent <= 100) {
    Service.gI().SendMabu(this.zoneFinal, this.percent);
}
// :188
if (plAtt.isPl() && Util.isTrue(1, 5)) {
```

**After:**
```java
long denom = Math.max(1000L, (long) (secondsRest - 3) * 1000L);
this.percent = (int) Math.max(0L, Math.min(100L, (elapsedTime * 100L) / denom));
if (this.zoneFinal != null) {
    Service.gI().SendMabu(this.zoneFinal, this.percent);
}
// :188
if (plAtt != null && plAtt.isPl() && Util.isTrue(1, 5)) {
```

---

### Checklist Tái Hiện & Smoke-Test (Batch 0B)

| Test Case | Cách tái hiện TRƯỚC khi vá | Kết quả bắt buộc SAU khi vá |
|---|---|---|
| `SEC-02` Traversal | Gửi TCP `cmd 66` với `imgName = "../../../../etc/passwd"` hoặc `zoomLevel = 99` | Server bỏ qua packet, không đọc file ngoài `data/img_by_name/x{1..4}/`. |
| `SEC-03` `CHANGE_NAME` | Acc thường gửi `CHANGE_NAME` với `"Admin<script>"` | Bị từ chối quyền hạn; không mở leak connection trong HikariCP/pool. |
| `banPlayer` | Gọi ban 1 acc test | Trong DB `account.ban = 1` (trước đây = `0`). |
| `TD-04` / `TD-05` Threads | Kích hoạt 10 lần auto-train & trả thù, kiểm `jstack` / thread count | Số thread giữ phẳng (`TrainingService-Sched`, `TraThu-Sched`), không tăng tuyến tính. |
| `TD-06` Boss Bom | Cho Saibamen / Boss tự sát | CPU không spike 100% 2.5s; nổ đúng sau 2.5s, không block `BossManager`. |
| `TD-07` Pet `HAKAI` | Đứng xa > `ARANGE_ATT_SKILL1` với pet type 2/4/5 chế độ `PROTECT` | Pet không còn HAKAI xuyên map; chỉ kích hoạt khi vào tầm đánh & đủ cooldown. |
| `TD-08` Ký gửi Save | Mua/đăng ký gửi liên tục đồng thời gọi `ConsignShopManager.save()` | Không còn CME, không mất bản ghi `shop_ky_gui` trong MySQL kể cả khi force exception. |
| `SuperRank` | 2 cặp đấu đồng thời; đấu khi `gem = 1` | Cả 2 trận chạy song song; gem không xuống âm. |
| `Mabu` div-0 | Đặt `secondsRest = 3` / gây damage với `plAtt = null` | Không crash `ArithmeticException` / `NPE`. |

### Rollback Plan (Batch 0B)
- `git revert -m 1 <merge_sha_0B>`, rebuild jar & restart Java server. Không có thay đổi DB schema.

---

## Batch 0C — Web PHP, Bridge Security & Forum Outage

- **Effort ước tính:** **2.0–3.0 giờ** (C1–C5) + **1–2 ngày** riêng cho Phase 2 của `SEC-08` (BCrypt/Argon2 cross-stack)
- **Mức rủi ro:** Thấp (C1–C5), Cao nếu làm vội (C6 `SEC-08` nên tách PR riêng 2 giai đoạn!)

### Danh sách file cần sửa (Batch 0C)

| # | File | Ref Audit | Lỗi chính |
|---|---|---|---|
| C1 | [`web/bai-viet.php`](file:///d:/Game/SRCGAME/web/bai-viet.php) + [`web/dien-dan.php`](file:///d:/Game/SRCGAME/web/dien-dan.php) | `SEC-05` | Check `!$rl['allowed']` nhưng hàm trả `'blocked'` → **chết 100% đăng bài & bình luận!** |
| C2 | [`web/admin/api.php`](file:///d:/Game/SRCGAME/web/admin/api.php) | `#117`/`#124` | `live_op` gọi action không tồn tại trên Java (`server_runtime_action` / `cmd` / `text`) |
| C3 | [`src/server/webadmin/WebAdminApiHandler.java`](file:///d:/Game/SRCGAME/src/server/webadmin/WebAdminApiHandler.java) | `#117`/`#124` | `player_buff_item` sửa túi `onlinePl` không lock + `catch` fallback ghi đè DB |
| C4 | [`web/config/config.php`](file:///d:/Game/SRCGAME/web/config/config.php) + [`src/server/webadmin/WebAdminServer.java`](file:///d:/Game/SRCGAME/src/server/webadmin/WebAdminServer.java) | `#117`/`#124`, `SEC-14` | Hardcoded `JAVA_BRIDGE_SECRET` (`config.php:64,78` & `WebAdminServer.java:44`); `prod` default `root` rỗng pass |
| C5 | [`web/includes/security.php`](file:///d:/Game/SRCGAME/web/includes/security.php) | `SEC-07` | `get_client_ip()` tin `CF-Connecting-IP`/`X-Real-IP`/`X-Forwarded-For` trước `REMOTE_ADDR` không allowlist proxy |
| C6 | [`src/database/beardev.java`](file:///d:/Game/SRCGAME/src/database/beardev.java) + [`src/services/Service.java`](file:///d:/Game/SRCGAME/src/services/Service.java) + [`web/config/config.php`](file:///d:/Game/SRCGAME/web/config/config.php) | `SEC-08` | Chiến lược migrate mật khẩu plaintext → BCrypt zero-downtime |

---

### Blueprint Code Chi Tiết (Batch 0C)

#### C1. `web/bai-viet.php:35-37` & `web/dien-dan.php:22-24` (`SEC-05` — Khôi phục Forum ngay lập tức!)

**Before (`web/bai-viet.php:35-37`):**
```php
$rl = rate_limit_check('forum_comment', (string)$currentUser['id']);
if (!$rl['allowed']) {
    $errorMsg = 'Bạn bình luận hơi nhanh! Chờ ' . max(1, (int)$rl['retry_after']) . ' giây nhé.';
```

**After (`web/bai-viet.php:35-37`):**
```php
$rl = rate_limit_check('forum_comment', (string)$currentUser['id']);
if (!empty($rl['blocked'])) {
    $errorMsg = 'Bạn bình luận hơi nhanh! Chờ ' . max(1, (int)$rl['retry_after']) . ' giây nhé.';
```

**Before (`web/dien-dan.php:22-24`):**
```php
$rl = rate_limit_check('forum_post', (string)$currentUser['id']);
if (!$rl['allowed']) {
    $flashError = 'Bạn đăng bài hơi nhanh! Vui lòng chờ ' . max(1, (int)$rl['retry_after']) . ' giây.';
```

**After (`web/dien-dan.php:22-24`):**
```php
$rl = rate_limit_check('forum_post', (string)$currentUser['id']);
if (!empty($rl['blocked'])) {
    $flashError = 'Bạn đăng bài hơi nhanh! Vui lòng chờ ' . max(1, (int)$rl['retry_after']) . ' giây.';
```

---

#### C2. `web/admin/api.php:1631-1656` (`live_op` → khớp `WebAdminApiHandler.java:517-576`)

**Before (`web/admin/api.php:1640-1650`):**
```php
$payload = [];
if ($op === 'broadcast_notify') {
    $payload['message'] = trim((string)($in['message'] ?? ''));
    if ($payload['message'] === '') {
        admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập nội dung thông báo.'], 422);
    }
}
if ($op === 'start_maintenance') {
    $payload['seconds'] = max(5, min(300, (int)($in['seconds'] ?? 30)));
}
$br = admin_bridge_call($op, $payload, 'POST', $currentUser);
```

**After (gọi đúng `server_runtime_action` với `cmd` và `text` mà Java đang lắng nghe tại `:517-576`):**
```php
$payload = ['cmd' => $op];
if ($op === 'broadcast_notify') {
    $payload['text'] = trim((string)($in['message'] ?? ''));
    if ($payload['text'] === '') {
        admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập nội dung thông báo.'], 422);
    }
}
if ($op === 'start_maintenance') {
    $payload['seconds'] = max(10, min(3600, (int)($in['seconds'] ?? 60)));
}
$br = admin_bridge_call('server_runtime_action', $payload, 'POST', $currentUser);
```

---

#### C3. `src/server/webadmin/WebAdminApiHandler.java:1399-1434` (`player_buff_item`)

**Before (`:1400-1432` — không lock `onlinePl` + `catch` âm thầm rơi xuống ghi đè DB stale!):**
```java
Player onlinePl = findOnlinePlayer(pid);
if (onlinePl != null) {
    try {
        Item liveItem = ItemService.gI().createNewItem((short) itemId);
        ...
        boolean added = toBox ? InventoryService.gI().addItemBox(onlinePl, liveItem)
                              : InventoryService.gI().addItemBag(onlinePl, liveItem);
        ...
        PlayerDAO.updatePlayer(onlinePl);
        return ok("Đã trao trực tiếp...");
    } catch (Exception liveEx) {
        // Fallback to DB write below if live creation fails
    }
}
```

**After (synchronize trên `onlinePl.inventory` và **trả lỗi ngay** thay vì ghi đè DB lúc nhân vật đang Online!):**
```java
Player onlinePl = findOnlinePlayer(pid);
if (onlinePl != null) {
    try {
        Item liveItem = ItemService.gI().createNewItem((short) itemId);
        liveItem.quantity = qty;
        liveItem.itemOptions.clear();
        for (int i = 0; i < options.size(); i++) {
            JsonObject o = options.get(i).getAsJsonObject();
            int oid = WebAdminCodec.getInt(o, "id", -1);
            int prm = WebAdminCodec.getInt(o, "param", 0);
            if (oid >= 0) {
                liveItem.itemOptions.add(new ItemOption(oid, prm));
            }
        }
        boolean added;
        synchronized (onlinePl.inventory) {
            added = toBox
                    ? InventoryService.gI().addItemBox(onlinePl, liveItem)
                    : InventoryService.gI().addItemBag(onlinePl, liveItem);
        }
        if (!added) {
            return err(422, boxLabel + " của nhân vật " + pname + " (đang Online) đã đầy, không còn ô trống!");
        }
        if (toBox) {
            InventoryService.gI().sendItemBox(onlinePl);
        } else {
            InventoryService.gI().sendItemBags(onlinePl);
        }
        Service.gI().sendThongBao(onlinePl, "Bạn nhận được x" + qty + " " + itemName + " từ Admin!");
        PlayerDAO.updatePlayer(onlinePl);
        WebAdminCodec.appendLog(actor, "players", "Buff Live Online x" + qty + " " + itemName + " (#" + itemId + ") vào " + boxLabel + " của " + pname + " (#" + pid + ")");
        return ok("Đã trao trực tiếp x" + qty + " [" + itemName + "] vào " + boxLabel + " của " + pname + " ngay trong game!");
    } catch (Exception liveEx) {
        return err(500, "Lỗi trao vật phẩm Live Online (đã hủy để tránh ghi đè DB): " + liveEx.getMessage());
    }
}
```

---

#### C4. Xoay vòng `JAVA_BRIDGE_SECRET` & Khóa mặc định `root` (`web/config/config.php:64,71-72,78` & `src/server/webadmin/WebAdminServer.java:44,104-106`, `SEC-14`)

1. **Sinh secret mới (PowerShell 5.1):**
```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[System.BitConverter]::ToString($bytes).Replace('-', '').ToLower()
```
2. **Đặt vào cấu hình ngoài Git:**
   - Java (`data/config/config.properties` hoặc file properties mà `WebAdminServer.loadConfig()` đọc): `webadmin.bridge.secret=<SECRET_MOI>`
   - PHP (`web/config/config.secret.php` — KHÔNG commit):
     ```php
     <?php
     define('JAVA_BRIDGE_SECRET', '<SECRET_MOI>');
     define('DB_USER', 'nro_web_app');   // tài khoản MySQL ít quyền
     define('DB_PASS', '<MAT_KHAU_MANH>');
     ```
3. **Sửa default hardcode trong code:**
   - `src/server/webadmin/WebAdminServer.java:44`:
     ```java
     // Before: private String bridgeSecret = "NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4";
     // After (fail-closed nếu chưa cấu hình):
     private String bridgeSecret = System.getenv("JAVA_BRIDGE_SECRET") != null
             ? System.getenv("JAVA_BRIDGE_SECRET").trim() : "";
     ```
   - `web/config/config.php:64,71-72,78`:
     ```php
     // 'local' & 'prod': xóa chuỗi 'NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4' -> ''
     // 'prod': 'DB_USER' => '', 'DB_PASS' => '',
     // Ngay sau vòng foreach nạp profile (sau dòng 104):
     if (APP_ENV === 'prod' && (DB_USER === '' || DB_USER === 'root' || DB_PASS === '')) {
         http_response_code(500);
         exit('Database credentials must be configured via config.secret.php or environment.');
     }
     ```
   - *(Đảm bảo `web/config/config.secret.php` có trong `.gitignore`.)*

---

#### C5. `web/includes/security.php:129-151` (`SEC-07` — Chặn IP Spoofing)

**Before (`:129-151`):**
```php
function get_client_ip(): string
{
    $candidates = [];
    if (!empty($_SERVER['HTTP_CF_CONNECTING_IP'])) { $candidates[] = ...; }
    if (!empty($_SERVER['HTTP_X_REAL_IP']))       { $candidates[] = ...; }
    if (!empty($_SERVER['HTTP_X_FORWARDED_FOR']))  { $parts = ...; $candidates[] = trim($parts[0]); }
    if (!empty($_SERVER['REMOTE_ADDR']))           { $candidates[] = ...; }
```

**After (chỉ tin forwarding header khi `REMOTE_ADDR` nằm trong danh sách proxy tin cậy):**
```php
function get_client_ip(): string
{
    $remote = trim((string)($_SERVER['REMOTE_ADDR'] ?? '127.0.0.1'));
    $trustedProxies = defined('TRUSTED_PROXY_IPS') ? TRUSTED_PROXY_IPS : ['127.0.0.1', '::1'];
    if (in_array($remote, $trustedProxies, true)) {
        $proxyCandidates = [];
        if (!empty($_SERVER['HTTP_CF_CONNECTING_IP'])) {
            $proxyCandidates[] = trim((string)$_SERVER['HTTP_CF_CONNECTING_IP']);
        }
        if (!empty($_SERVER['HTTP_X_REAL_IP'])) {
            $proxyCandidates[] = trim((string)$_SERVER['HTTP_X_REAL_IP']);
        }
        if (!empty($_SERVER['HTTP_X_FORWARDED_FOR'])) {
            $parts = array_reverse(array_map('trim', explode(',', (string)$_SERVER['HTTP_X_FORWARDED_FOR'])));
            foreach ($parts as $hop) {
                if (!in_array($hop, $trustedProxies, true)) {
                    $proxyCandidates[] = $hop;
                    break;
                }
            }
        }
        foreach ($proxyCandidates as $cand) {
            if (filter_var($cand, FILTER_VALIDATE_IP) !== false) {
                return substr($cand, 0, 45);
            }
        }
    }
    return filter_var($remote, FILTER_VALIDATE_IP) !== false ? substr($remote, 0, 45) : '127.0.0.1';
}
```
*(Nếu VPS chạy sau Cloudflare, định nghĩa thêm `TRUSTED_PROXY_IPS` trong `web/config/config.secret.php` chứa dải/IP Reverse Proxy thực tế.)*

---

#### C6. Chiến Lược Di Trú `SEC-08` (Plaintext Password → BCrypt, Zero-Downtime 2 Giai Đoạn)

> [!WARNING]
> **KHÔNG** đặt `GAME_COMPAT_PLAINTEXT_PASSWORD = false` trên PHP trước khi Java server hỗ trợ BCrypt! Nếu làm ngược lại, **100% tài khoản mới/đổi mật khẩu trên web sẽ không đăng nhập được vào game**.

- **Bước 1 (Dual-read + Auto-upgrade ở Java — Deploy trong PR riêng `0C-auth`):**
  1. Thêm thư viện `jBCrypt` (`org.mindrot:jbcrypt`) vào `lib/`.
  2. Trong [`src/database/beardev.java:65`](file:///d:/Game/SRCGAME/src/database/beardev.java#L65): đổi truy vấn sang chỉ lọc theo `username` (đồng thời đóng `rs` trước khi reassign ở `:104` để xử lý kèm `SEC-15`!):
     ```java
     rs = LocalManager.executeQuery("SELECT * FROM account WHERE username = ? LIMIT 1", session.uu);
     if (!rs.first()) { /* báo sai tài khoản/mật khẩu */ return null; }
     String storedPass = rs.getString("password");
     boolean okPass = (storedPass != null && (storedPass.startsWith("$2a$") || storedPass.startsWith("$2b$") || storedPass.startsWith("$2y$")))
             ? org.mindrot.jbcrypt.BCrypt.checkpw(session.pp, storedPass.replaceFirst("^\\$2y\\$", "\\$2a\\$"))
             : (storedPass != null && java.security.MessageDigest.isEqual(
                     storedPass.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                     (session.pp == null ? "" : session.pp).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
     if (!okPass) { /* sai mật khẩu */ return null; }
     // Tự nâng cấp sang BCrypt ngay khi đăng nhập bằng plaintext cũ:
     if (!storedPass.startsWith("$2")) {
         String newHash = org.mindrot.jbcrypt.BCrypt.hashpw(session.pp, org.mindrot.jbcrypt.BCrypt.gensalt(10));
         LocalManager.executeUpdate("UPDATE account SET password = ? WHERE id = ?", newHash, rs.getInt("account.id"));
     }
     session.pp = null; // Xóa plaintext khỏi Heap RAM ngay sau khi auth xong!
     ```
  3. Trong [`src/services/Service.java:1795-1806`](file:///d:/Game/SRCGAME/src/services/Service.java#L1795-L1806): đổi `changePassword()` sang đọc `password` hash từ DB rồi `BCrypt.checkpw(oldPass, ...)` và lưu `BCrypt.hashpw(newPass, BCrypt.gensalt(10))` (không còn dùng `player.getSession().pp`).
- **Bước 2 (Khóa cửa Web & backfill hash sau khi Java đã chạy ổn 48h):**
  1. Đổi `GAME_COMPAT_PLAINTEXT_PASSWORD` thành `false` trong `web/config/config.php:116`.
  2. Chạy script PHP one-off batch-hash toàn bộ row `WHERE password NOT LIKE '$2%'` sau khi backup bảng `account`.

---

### Checklist Tái Hiện & Smoke-Test (Batch 0C)

| Test Case | Cách tái hiện TRƯỚC khi vá | Kết quả bắt buộc SAU khi vá |
|---|---|---|
| `SEC-05` Forum | Đăng nhập web, tạo bài viết ở `dien-dan.php` & bình luận ở `bai-viet.php` | Đăng bài & bình luận thành công (không còn `"bình luận hơi nhanh!"` giả). |
| `live_op` Bridge | Trên Web Admin chạy `broadcast_notify`, `reload_shop`, `gc_ram` | Java bridge trả `200 success` (thông báo hiện trong game thật). |
| `player_buff_item` | Gọi buff item cho player online khi ép lỗi tạo item (vd: `itemId = 99999`) | Trả HTTP `500` báo lỗi rõ ràng, **KHÔNG** ghi đè DB stale. |
| Bridge Secret | Gọi `POST http://127.0.0.1:18080/health` với secret cũ `NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4` | Trả `403 Unauthorized bridge secret`; secret mới trả `200 OK`. |
| `SEC-07` IP Spoof | `curl -H "CF-Connecting-IP: 1.2.3.4" http://127.0.0.1:8080/...` trực tiếp | Rate-limit vẫn tính theo `REMOTE_ADDR`, không bị đổi IP giả. |
| `SEC-14` Prod DB | Start với `APP_ENV=prod` khi không có `config.secret.php` | Fail-closed HTTP 500, từ chối chạy với `root`/mật khẩu rỗng. |

### Rollback Plan (Batch 0C)
- PHP: `git revert` PR-0C; nếu đã rotate `JAVA_BRIDGE_SECRET`, giữ đồng bộ cùng 1 secret ở cả `config.secret.php` và Java properties.
- Riêng `SEC-08`: **backup bảng `account` trước Bước 2**, vì BCrypt là hash 1 chiều không revert ngược thành plaintext.

---

## Batch 0D — Combat/SKH/Drop-Math Parity & DB Sync Prerequisites

- **Effort ước tính:** **2.5–3.0 giờ** (code 1.5–2h + SQL/asset sync & verify 1h)
- **Mức rủi ro:** Thấp (sửa sai số toán học, lỗi cột DB, lỗi tràn số & bổ sung dữ liệu Sprint 5 còn thiếu)

### Danh sách file / tài nguyên cần sửa (Batch 0D)

| # | File / Tài nguyên | Ref Audit | Lỗi chính |
|---|---|---|---|
| D1 | [`src/services/ItemService.java`](file:///d:/Game/SRCGAME/src/services/ItemService.java) | `#125` | `randTempItemKichHoat()` `:721-737` lệch xác suất `4.11×` (Áo/Giày/Găng) |
| D2 | [`src/mob/Mob.java`](file:///d:/Game/SRCGAME/src/mob/Mob.java) | `TD-11`, `TD-26`, `TD-27`, `#125` | `:149` super-mob damage = `0`; 6 phép `(int)(base * 1.15)` mất bonus Cỏ 4 lá; null check `setClothes` |
| D3 | [`src/player/NPoint.java`](file:///d:/Game/SRCGAME/src/player/NPoint.java) | `#120`/`#124` | `tlSexyDame` `:1227-1230` cộng 2 lần; `setMpMax()` `:968` dùng `this.mpMax` cũ; `tlGold` write-only |
| D4 | [`src/npc_list/Whis.java`](file:///d:/Game/SRCGAME/src/npc_list/Whis.java) | `#124` | `:35` `FALLBACK_EFFECT_KE_PHA_NGUC_TU = 217` lệch DB (`230`) |
| D5 | [`src/clan/Clan.java`](file:///d:/Game/SRCGAME/src/clan/Clan.java) | `#118`/`#124`, `TD-18` | `tops = "cc"`, `updateThongTinLeader` ghi nhầm `thanhTichBDKB`, JSON thiếu nháy `name`, double `ps.close()` |
| D6 | [`src/map/phoban/DestronGas.java`](file:///d:/Game/SRCGAME/src/map/phoban/DestronGas.java) | `#118`/`#124` | `:84` `15000000 * level` tràn `int` từ `level >= 144` |
| D7 | [`src/database/HistoryTransactionDAO.java`](file:///d:/Game/SRCGAME/src/database/HistoryTransactionDAO.java) | `#119`/`#124` | `:88-89` nối chuỗi SQL, `:95` `ps.close()` không null-check |
| D8 | `scripts/sprint5_expansion_all.sql` Section 3 + `tile_map_data/{193,195,196}` | `#124` | 26 `item_template` Sprint 5 chưa có trong `nro_dev_latest.sql`; `New/data/map/tile_map_data/` thiếu `193, 195, 196` |

---

### Blueprint Code Chi Tiết (Batch 0D)

#### D1. `src/services/ItemService.java:721-737` (`4.11×` SKH skew)

**Before (`:721-737` — chuỗi `if / else if` độc lập làm xác suất tích lũy: Găng `20.7%`, Quần `15.9%`, Áo `12.3%`, Giày `41.1%`!):**
```java
        int type;
        if (Util.isTrue(10, 100)) {
            type = 4; // rada
        } else if (Util.isTrue(23, 100)) {
            type = 3; // gang
        } else if (Util.isTrue(23, 100)) {
            type = 1; // quan
        } else if (Util.isTrue(23, 100)) {
            type = 0; // ao
        } else {
            type = 2; // giay
        }
```

**After (1 lần roll `Util.nextInt(100)` — đúng phân phối: Rada 10%, Áo 22%, Quần 23%, Găng 22%, Giày 23%):**
```java
        int rand = Util.nextInt(100);
        int type;
        if (rand < 10) {
            type = 4; // rada  (10%)
        } else if (rand < 32) {
            type = 0; // ao    (22%)
        } else if (rand < 55) {
            type = 1; // quan  (23%)
        } else if (rand < 77) {
            type = 3; // gang  (22%)
        } else {
            type = 2; // giay  (23%)
        }
```

---

#### D2. `src/mob/Mob.java:149, :813-848, :929, :951-962, :1046, :1078-1122` (`TD-11`, `TD-26`, `TD-27`, `#125`)

**Before (`:149` — typo `2` thay `20_000_000` gây `0` damage!):**
```java
damage = (int) ((this.point.maxHp <= 20_000_000 ? this.point.maxHp * 1 : 2) * (10.0 / 100));
```

**After (`:149`):**
```java
long baseCap = Math.min(this.point.maxHp, 20_000_000L);
damage = (int) Math.max(1L, baseCap / 10L);
```

**After (6 phép cắt cụt `(int)(base * 1.15)` của Cỏ 4 lá — nhân tử/mẫu nguyên `* 115 / (denom * 100)` để giữ chính xác +15%!):**
```java
// :813-823 (isMapUpSKH, item 1634, base=1, denom=9999)
int num = player.itemTime.isUseCoBonLa ? 115 : 100;
int den = 9999 * 100;
if (Util.isTrue(num, den)) {
    list.add(new ItemMap(zone, 1634, 1, x, yEnd, player.id));
}

// :838-848 (isMapRiengTu, item 1634, base=1, denom=19999)
if (Util.isTrue(player.itemTime.isUseCoBonLa ? 115 : 100, 19999 * 100)) {
    list.add(new ItemMap(zone, 1634, 1, x, yEnd, player.id));
}

// :929 (SKH drop — giữ độ chính xác double)
if (Util.isTrue((int) Math.round(tileDrop * 100), 9999 * 100)) {

// :951-960 (Đồ Sao, base=1, denom=19999)
if (Util.isTrue(player.itemTime.isUseCoBonLa ? 115 : 100, 19999 * 100)) {

// :1078-1088 (NRO 19-20, base=10, denom=200)
if (Util.isTrue(player.itemTime.isUseCoBonLa ? 1150 : 1000, 200 * 100) || (player.isActive() && Util.isTrue(1, 100))) {

// :1104-1112 (NRO 17-20, base=1, denom=100)
if (Util.isTrue(player.itemTime.isUseCoBonLa ? 115 : 100, 100 * 100)) {

// :1115-1122 (SPL 441-447, base=10, denom=100)
if (Util.isTrue(player.itemTime.isUseCoBonLa ? 1150 : 1000, 100 * 100)) {
```

**Before (`:1046, :1083, :1088` — thiếu null guard `player.setClothes`):**
```java
if (player.setClothes.checkSetGod()) { ... }
if (player.setClothes.checkSetDes() && MapService.gI().isMapNgucTu(mapid)) { ... }
```
**After:** thêm `player.setClothes != null &&` ở cả 3 vị trí (`:1046`, `:1083`, `:1088`).

---

#### D3. `src/player/NPoint.java:968, :1227-1231` (và ghi chú `tlGold`)

**Before (`:967-969` — dùng `this.mpMax` cũ của tick trước thay vì biến cục bộ `mpMax`!):**
```java
        // Xử lý set worldcup
        if (this.player.setClothes.worldcup == 2) {
            mpMax += (this.mpMax * 10 / 100L);
        }
```
**After:**
```java
        // Xử lý set worldcup
        if (this.player.setClothes != null && this.player.setClothes.worldcup == 2) {
            mpMax += (mpMax * 10L / 100L);
        }
```

**Before (`:1227-1231` — cộng `tlSexyDame` 2 lần liên tiếp!):**
```java
        dame += (dame * tlSexyDame / 100L);

        //Sức đánh đẹp
        dame += (dame * tlSexyDame / 100L);
```
**After (xóa dòng lặp đầu tiên):**
```java
        // Sức đánh đẹp (chỉ áp dụng 1 lần)
        dame += (dame * tlSexyDame / 100L);
```

> [!NOTE]
> **`tlGold` (`NPoint.java:145,360,399,586,628,1146,1341`):** Hiện 100% write-only (được cộng vào `player.nPoint.tlGold` nhưng không nơi nào đọc). Để bật đúng hiệu ứng tăng vàng rơi từ quái tại [`src/mob/Mob.java:656-682`](file:///d:/Game/SRCGAME/src/mob/Mob.java#L656-L682), thêm helper dùng chung trước khi gọi `new ItemMap(zone, 76|188|189|190, vang, ...)`:
> ```java
> int bonusGoldPct = (player.nPoint != null) ? Math.max(0, player.nPoint.tlGold) : 0;
> vang = (int) Math.min(2_000_000_000L, (long) vang * (100L + bonusGoldPct) / 100L);
> ```

---

#### D4. `src/npc_list/Whis.java:35`

**Before (`:35`):**
```java
private static final int FALLBACK_EFFECT_KE_PHA_NGUC_TU = 217;
```
**After (khớp `data_badges #19` trong `nro_dev_latest.sql`, `sprint2_db_patch.sql`, `sprint4a_preflight_patch.sql`):**
```java
private static final int FALLBACK_EFFECT_KE_PHA_NGUC_TU = 230;
```

---

#### D5. `src/clan/Clan.java:402-433, :494-503` (`#118`/`#124` + `TD-18`)

**Before (`:402-433` — `tops = "cc"`, JSON sai cú pháp vì `name` thiếu ngoặc kép, double `ps.close()` gây NPE):**
```java
String thongTinLeader = "[" + getLeader().id + "," + getLeader().name + "," + getLeader().head + "," + getLeader().body + "," + getLeader().leg + "]";
...
PreparedStatement ps = null;
try (Connection con = LocalManager.getConnection();) {
    ps = con.prepareStatement("update clan set ..., tops = ?, thanhTichBDKB = ?, thongTinLeader = ? where id = ? limit 1");
    ...
    ps.setString(9, "cc");
    ...
    ps.close();
} finally { ps.close(); }
```

**After:**
```java
private String buildLeaderJson() {
    ClanMember l = getLeader();
    if (l == null) return "[]";
    org.json.simple.JSONArray arr = new org.json.simple.JSONArray();
    arr.add(l.id);
    arr.add(l.name);
    arr.add(l.head);
    arr.add(l.body);
    arr.add(l.leg);
    return arr.toJSONString();
}
// Trong save() (dòng 402-433):
String thongTinLeader = buildLeaderJson();
try (Connection con = LocalManager.getConnection();
     PreparedStatement ps = con.prepareStatement(
             "UPDATE clan SET slogan = ?, img_id = ?, power_point = ?, max_member = ?, clan_point = ?, "
             + "level = ?, members = ?, name_2 = ?, thanhTichBDKB = ?, thongTinLeader = ? WHERE id = ? LIMIT 1")) {
    ps.setString(1, this.slogan);
    ps.setInt(2, this.imgId);
    ps.setLong(3, this.powerPoint);
    ps.setByte(4, this.maxMember);
    ps.setInt(5, this.capsuleClan);
    ps.setInt(6, this.level);
    ps.setString(7, member);
    ps.setString(8, this.name2);
    ps.setString(9, topBanDoKhoBau);
    ps.setString(10, thongTinLeader);
    ps.setInt(11, this.id);
    ps.executeUpdate();
} catch (Exception e) {
    Logger.logException(Clan.class, e, "Có lỗi khi save clan vào db");
}

// Trong updateThongTinLeader() (:494-503 — sửa cột ghi nhầm thanhTichBDKB -> thongTinLeader!):
public void updateThongTinLeader(int clanId) {
    String thongTinLeader = buildLeaderJson();
    try (Connection con = LocalManager.gI().getConnection();
         PreparedStatement ps = con.prepareStatement("UPDATE clan SET thongTinLeader = ? WHERE id = ? LIMIT 1")) {
        ps.setString(1, thongTinLeader);
        ps.setInt(2, clanId);
        ps.executeUpdate();
    } catch (Exception e) {
        e.printStackTrace();
    }
}
```
*(Ghi chú: Đã bỏ ghi đè `tops = "cc"` để giữ nguyên dữ liệu bảng xếp hạng bang hội hiện có trong DB.)*

---

#### D6. `src/map/phoban/DestronGas.java:83-86`

**Before (`:83-86` — tràn `int` khi `level >= 144`!):**
```java
long bossDamage = (1000 * level);
long bossMaxHealth = (15000000 * level);
bossDamage = Math.min(bossDamage, 200000000L);
bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
```
**After:**
```java
long bossDamage = 1000L * level;
long bossMaxHealth = 15_000_000L * level;
bossDamage = Math.min(bossDamage, 200_000_000L);
bossMaxHealth = Math.min(bossMaxHealth, 2_000_000_000L);
```

---

#### D7. `src/database/HistoryTransactionDAO.java:85-99`

**Before (`:85-99` — nối chuỗi SQL + `ps.close()` không null-check):**
```java
    public static void deleteHistory() {
        PreparedStatement ps = null;
        try (Connection con = LocalManager.getConnection();) {
            ps = con.prepareStatement("delete from history_transaction where time_tran < '"
                    + TimeUtil.getTimeBeforeCurrent(3 * 24 * 60 * 60 * 1000, "yyyy-MM-dd") + "'");
            ps.executeUpdate();
            ps.close();
        } catch (Exception e) {
        } finally {
            try {
                ps.close();
            } catch (SQLException ex) {
            }
        }
    }
```

**After:**
```java
    public static void deleteHistory() {
        String cutoff = TimeUtil.getTimeBeforeCurrent(3L * 24 * 60 * 60 * 1000, "yyyy-MM-dd");
        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM history_transaction WHERE time_tran < ?")) {
            ps.setString(1, cutoff);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(HistoryTransactionDAO.class, e);
        }
    }
```

---

#### D8. Đồng Bộ DB & Asset Tiên Quyết (Sprint 5 Section 3 + `tile_map_data/{193,195,196}`)

1. **Chạy lại Section 3 của [`scripts/sprint5_expansion_all.sql`](file:///d:/Game/SRCGAME/scripts/sprint5_expansion_all.sql#L22-L48)** (an toàn, dùng `ON DUPLICATE KEY UPDATE`, nạp lại đủ 26 `item_template`: `1896–1898`, `1930–1932`, `1940–1959`):
```powershell
# Trích riêng dòng 22..48 vào file tạm rồi import (không chạy lại các section khác nếu đã tồn tại)
Get-Content "d:\Game\SRCGAME\scripts\sprint5_expansion_all.sql" | Select-Object -Skip 21 -First 27 | Set-Content -Encoding UTF8 "d:\Game\SRCGAME\_backup_phase0\s5_section3.sql"
mysql -h 127.0.0.1 -P 3307 -u root nro -e "source d:/Game/SRCGAME/_backup_phase0/s5_section3.sql"

# Kiểm tra đủ 26 dòng item_template
mysql -h 127.0.0.1 -P 3307 -u root nro -e "SELECT COUNT(*) AS cnt FROM item_template WHERE id IN (1896,1897,1898,1930,1931,1932) OR id BETWEEN 1940 AND 1959;"
# Kết quả bắt buộc: cnt = 26
```

2. **Đồng bộ `tile_map_data/{193,195,196}` từ `data/` sang `New/data/`:**
*(Đã xác minh trên đĩa: cả 3 tồn tại ở `data\map\tile_map_data\` = `True`, thiếu ở `New\data\map\tile_map_data\` = `False`.)*
```powershell
Copy-Item "d:\Game\SRCGAME\data\map\tile_map_data\193","d:\Game\SRCGAME\data\map\tile_map_data\195","d:\Game\SRCGAME\data\map\tile_map_data\196" -Destination "d:\Game\SRCGAME\New\data\map\tile_map_data\" -Force
Test-Path "d:\Game\SRCGAME\New\data\map\tile_map_data\193","d:\Game\SRCGAME\New\data\map\tile_map_data\195","d:\Game\SRCGAME\New\data\map\tile_map_data\196"
# Kết quả bắt buộc: True, True, True
```

---

### Checklist Tái Hiện & Smoke-Test (Batch 0D)

| Test Case | Cách kiểm tra | Kết quả bắt buộc |
|---|---|---|
| SKH distribution | Roll `randTempItemKichHoat(0)` 100,000 lần trong unit test nhanh | Rada ~10%, Áo ~22%, Quần ~23%, Găng ~22%, Giày ~23% (hết lệch `4.11×`). |
| `TD-11` Super-mob | Đánh mob `lvMob > 0`, `maxHp = 50,000,000` không bùa `tdOaiHung` | Gây `2,000,000` damage/hit (không còn `0`!). |
| `TD-26` Cỏ 4 lá | So sánh xác suất drop với `isUseCoBonLa = true` vs `false` | Đúng `+15%` trên cả 6 nhánh (`1634`, Đồ Sao, NRO `17–20`, SPL). |
| `NPoint` | Kiểm damage với đồ `opt 117` (Sức đánh đẹp) và set `worldcup == 2` | `tlSexyDame` chỉ tăng 1 lần; `mpMax` ổn định không tăng/giật theo tick cũ. |
| `Whis` badge `#19` | Mở menu Ngục Tù tại Whis (map 154) khi chưa load DB badge | Hiển thị `effectId = 230` (khớp DB). |
| `Clan` save | Tạo bang, save & đổi leader, đọc cột `tops`, `thanhTichBDKB`, `thongTinLeader` | `tops` không bị ghi `"cc"`; `thanhTichBDKB` không bị ghi JSON leader; `thongTinLeader` parse JSON hợp lệ. |
| `DestronGas` | Mở Khí Gas `level = 150` | `bossMaxHealth = 2,000,000,000` (không tràn âm). |
| `HistoryTransactionDAO` | Gọi `deleteHistory()` khi DB lỗi hoặc bình thường | Không crash NPE ở `finally`, không nối chuỗi SQL. |
| Sprint 5 DB + tile | Chạy query `COUNT(*)` và `Test-Path` ở D8 | `cnt = 26` và 3× `True`. |

### Rollback Plan (Batch 0D)
- Code Java: `git revert -m 1 <merge_sha_0D>`, rebuild jar & restart.
- DB: Khôi phục từ file `backup_nro_pre_phase0_*.sql` nếu cần hoàn tác `s5_section3.sql` (thực tế `item_template` Sprint 5 là dữ liệu đúng cần giữ lại).
- Tile assets: Xóa `193, 195, 196` khỏi `New/data/map/tile_map_data/` nếu cần.

---

## Cổng Xác Nhận Hoàn Thành Phase 0 (Gate Trước Khi Mở Sprint 6–8)

- [ ] **Batch 0A** merged, smoke-test toàn bộ 13 hạng mục dupe/exploit = **PASS**
- [ ] **Batch 0B** merged, thread count & CPU ổn định qua 24h soak-test = **PASS**
- [ ] **Batch 0C** (C1–C5) merged, Forum đăng bài/bình luận hoạt động 100%, `live_op` thông, Bridge secret đã xoay vòng = **PASS**
- [ ] **Batch 0D** merged, `item_template` Sprint 5 đủ 26 dòng, `New/data/map/tile_map_data/{193,195,196}` đã đồng bộ = **PASS**
- [ ] **Follow-up Sprint 6 Parallel** (không block Phase 0 nhưng lên lịch ngay sau): `SEC-08` Phase 1–2 (BCrypt), `SEC-09` (in-place XOR copy), `SEC-10` (bounded `Sender` queue + volatile `sentKey`), `SEC-11` (`PLAYER_TRADE`/`ANTILOGIN` `ConcurrentHashMap`), `SEC-15` (JDBC leaks), `SEC-16` (`flock` rate-limit JSON), `TD-17`–`TD-25` (concurrency & thread pool), `TD-10` (`SuperDivineWaterService` swap HP/dame).
