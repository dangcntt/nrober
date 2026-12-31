# Kế Hoạch: Chuẩn Hóa Toàn Bộ Boss Đánh Theo `% hpMax` Người Chơi

> **Ngày ghi chú:** 30/12/2026 (`main @ c029447ad`)  
> **Trạng thái:** ✅ **ĐÃ TRIỂN KHAI (31/12/2026)** tại `src/services/SkillService.java` + dọn 7 boss sự kiện (`BiMa`, `Doi`, `MaTroi`, `SonTinh`, `ThuyTinh`, `NguyetThan`, `NhatThan`).

---

## 1. Hiện trạng kiểm toán (181 file trong `src/boss/`)

- **~10 Boss sự kiện / mini** đang tự tính `% hpMax` cục bộ:
  - Halloween (`BiMa`, `Doi`, `MaTroi`): `pl.nPoint.hpMax / Util.nextInt(30, 50)` (`2% – 3.3%`).
  - Hùng Vương (`SonTinh`, `ThuyTinh`) & Trung Thu (`NguyetThan`, `NhatThan`): `pl.nPoint.hpMax / 30` (`3.3%`).
  - `Yardart`: `1% – 10% hpMax`; `Odo`: `% hpMax` theo `param`.
  - `XenBoHung`: tự sát kéo chết `pl.nPoint.hpMax`.
- **~170 Boss còn lại** (Fide, Xên, Android, Black Goku, Cooler, Broly Super, Cell Max, Baby, Cumber, Gogeta UI-Ego, Vegito Ultra Ego, Thần Hủy Diệt, World Boss, Tháp Vô Tận...) đều dùng `BossData.dame` cố định (`10.000 → 500.000`):
  - Acc mạnh (`20M – 50M HP`) bị đánh mất **`< 1%` máu**.
  - Acc tân thủ (`100k – 500k HP`) lại bị **1-hit chết ngay**.

---

## 2. Thiết kế đề xuất (tập trung 1 chỗ — phủ 100% Boss)

Áp dụng ngay trong **`src/services/SkillService.java` → `playerAttackPlayer(Player plAtt, Player plInjure, boolean miss, Skill skillOverride)`** thông qua helper `calculateBossPercentHpDamage(Player boss, Player target, Skill usedSkill)`:

### Bảng 4 tầng `% hpMax` mục tiêu (chia tự động theo `boss.nPoint.hpMax`)

| Tầng Boss (`boss.nPoint.hpMax`) | Ví dụ Boss | Đòn thường (`% hpMax` người chơi) | Chiêu đặc biệt (`QCKK`, `Laze`, `Super Kame`, `LHC`, `Dịch chuyển`) |
|---|---|---:|---:|
| **Tầng 1 — Đầu game** (`< 20M`) | Kuku, Mập Đầu Đinh, Rambo, Tiểu Đội Sát Thủ... | **`4% – 6%`** | `×1.5` (tối đa **`12%`**) |
| **Tầng 2 — Trung cấp** (`20M – 150M`) | Fide, Android, Xên, Ma Bư, Pic/Poc... | **`7% – 10%`** | `×1.5` (tối đa **`18%`**) |
| **Tầng 3 — Cao cấp** (`150M – 1B`) | Black Goku, Cooler, Broly Super, Cumber, Cell Max... | **`10% – 14%`** | `×1.5` (tối đa **`25%`**) |
| **Tầng 4 — Endgame** (`>= 1B`) | Baby, Gogeta UI-Ego, Vegito Ultra Ego, Hearts, Thần Hủy Diệt, World Boss... | **`15% – 20%`** | `×1.5` (tối đa **`35%`**) |

### Quy tắc phòng thủ & loại trừ
- **Giữ nguyên giá trị đồ thủ:** Vẫn đi qua `Player.injured()` → **Né đòn (`tlNeDon`)**, **Khiên năng lượng (`isShielding`)**, **Giáp Xên 1/2**, **`% Giáp` (`tlGiap`)**, và **Phản sát thương (`tlPST`)** hoạt động đầy đủ.
- **Loại trừ tự động (giữ sát thương gốc):**
  - Boss không gây sát thương (`boss.nPoint.dameg <= 10`): `AnTrom`, `OngGiaNoel`, `LanCon`, `RongNhi`...
  - Đối thủ đấu đài / PvP clone: `SuperRank`, `Rival`, `The23rdMartialArtCongress`, `DeathOrAliveArena`.
- **Dọn trùng lặp khi triển khai:**
  - Xóa/bỏ các dòng hardcode `this.nPoint.dame = pl.nPoint.hpMax / ...` tại:
    - `src/boss/event/Halloween/{BiMa,Doi,MaTroi}.java`
    - `src/boss/event_hung_vuong/{SonTinh,ThuyTinh}.java`
    - `src/boss/event_trung_thu/{NguyetThan,NhatThan}.java`
  - Rà soát riêng `src/boss/yardrat/Yardart.java` và `src/boss/Boss_mini/Odo.java` xem giữ cơ chế riêng hay gộp chung.

---

## 3. Các điểm cần chốt trước khi code ngày mai

1. **Mức `% hpMax` 4 tầng:** giữ `4–6% / 7–10% / 10–14% / 15–20%` hay tăng/giảm?
2. **Giáp cố định (`def`):** bỏ qua trừ `def` cố định để acc full set vẫn thấm theo `%` (chỉ giảm bởi `% Giáp` + Giáp Xên + Khiên + Né)?
3. **Đánh vào Đệ tử (`target.isPet`):** giữ **`0.7×`** (dễ nuôi đệ) hay **`1.0×`**?
4. **Xuyên Khiên:** Boss Endgame (Tầng 4) có được xuyên Khiên năng lượng một phần hay Khiên vẫn chặn bình thường?

---

## 4. Nhắc việc khác đã xong hôm nay (30/12/2026)

- **BE (`origin/main @ c029447ad`):** Đã vá xong toàn bộ skill (`QCKK 10`, `Laze 11`, `Tự Sát 14`, `Super Kame 24`, `LHC 25`, `Ma Phong Ba 26`, `TTNL 8`, `Biến Khỉ 13`, `Huýt Sáo 21`, `Khiên 19`, `Masenko 3`), fix `typePaint` (`status 20/21`), chống spam log `FileIO.readFile failed`, fix chập chờn `0` dame, và chốt note FE **H13 / H14 / H15**.
- **FE (`origin/client-unity @ 6889f5e08`):** Đã tải & đè `TraThuTuoiTho-Win64.zip` mới nhất vào `Client\TraThuTuoiTho-Win64-v2.4.3\`. Còn gửi FE làm **H14** (xóa hộp đen mờ sau số HP/KI) & **H15** (hiện `Username` trong Quản Lý Tài Khoản + sửa sync `"unknown"`).
- **Nhắc VPS:** Sau khi kéo `c029447ad` nhớ build lại `dist\vutrunrobear.jar` (bằng NetBeans `Shift+F11` → `F6` hoặc lệnh `javac` + `jar.exe`) để ăn bản fix chập chờn `a61ca8b36`.
