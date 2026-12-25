# 15 — Đặc Tả Cân Bằng 3 Hành Tinh (Trái Đất · Namek · Xayda): Kỹ Năng, SKH, Boss Endgame, PvP 1v1 & Tái Thiết Kế Nội Tại

> **Trạng thái:** Wave 4 — Báo cáo Audit & Mô phỏng Định lượng (chưa sửa code sản phẩm)
> **Cơ sở kiểm chứng:** Audit read-only trực tiếp trên `src/player/NPoint.java`, `src/player/SetClothes.java`, `src/player/Player.java`, `src/services/SkillService.java`, `src/services/EffectSkillService.java`, `src/services/IntrinsicService.java`, `src/services/Service.java`, `src/skill/`, `src/intrinsic/`, `src/mob/MobMe.java`, `src/mob/Mob.java`, `src/boss/Boss.java`, `src/boss/cay_vu_tru/DarkKingFu.java`, `src/boss/expansion/{UltimateHearts,VegitoUltraEgoBoss,GogetaUIEgoBoss}.java`, `src/utils/SkillUtil.java`, `src/server/Manager.java`, `sql/nro_dev_latest.sql` (`intrinsic`, `skill_template`, `item_option_template`).
> **Mô phỏng:** Seeded RNG (`SEED = 20261225`) tại `sim_class_balance.py` → `sim_class_balance.json` (`42,161 bytes`, 300s PvE × 17 build × 3 mức HP quái; 50 run × 11 build × 5 Boss; 1,000 trận PvP/ô × 9 cặp × 4 chế độ = **36,000 trận**).
> **Tham chiếu chéo:** `docs/research/01_ENDGAME_CLAN_TOWER_PVP_SPEC.md` (luật Tháp Vô Tận F100 & Siêu Hạng 2.0).

---

## Mục Lục
1. [Tóm Tắt Điều Hành & 9 Lỗ Hổng Cân Bằng Nghiêm Trọng (`file:line`)](#1-tóm-tắt-điều-hành--9-lỗ-hổng-cân-bằng-nghiêm-trọng)
2. [Kiểm Kê Kỹ Năng & Bộ Trang Bị SKH 3 Hành Tinh](#2-kiểm-kê-kỹ-năng--bộ-trang-bị-skh-3-hành-tinh)
3. [Kết Quả Mô Phỏng 1: PvE Farming (3 Mức HP Quái)](#3-kết-quả-mô-phỏng-1-pve-farming)
4. [Kết Quả Mô Phỏng 2: Endgame Bossing (5 Boss × SKH vs THD 5p)](#4-kết-quả-mô-phỏng-2-endgame-bossing)
5. [Kết Quả Mô Phỏng 3: Ma Trận PvP 1v1 (3×3) — Open World vs Siêu Hạng 2.0](#5-kết-quả-mô-phỏng-3-ma-trận-pvp-1v1-33)
6. [Audit Toàn Bộ 26 Dòng `intrinsic` & Đề Xuất Overhaul 3 Tier/Hành Tinh](#6-audit-toàn-bộ-26-dòng-intrinsic--đề-xuất-overhaul-3-tier)
7. [Bảng Tinh Chỉnh Chuẩn (Skill CD, Multiplier, SKH Cap, PvP CC DR)](#7-bảng-tinh-chỉnh-chuẩn)
8. [Lộ Trình Rollout An Toàn & Checklist Kiểm Thử](#8-lộ-trình-rollout-an-toàn--checklist-kiểm-thử)

---

## 1. Tóm Tắt Điều Hành & 9 Lỗ Hổng Cân Bằng Nghiêm Trọng

Cả 3 hành tinh đang bị lệch meta **không phải do thiết kế gốc**, mà chủ yếu do **9 lỗi thực thi nghiêm trọng** trong mã nguồn Java và SQL dump:

| Mã | Mức | Vị trí `file:line` | Mô tả lỗi thực tế trên đĩa | Tác động cân bằng |
|---|---|---|---|---|
| **BAL-01** | **P0** | `src/services/Service.java:1531` + `src/services/EffectSkillService.java:267-271` | `releaseCooldownSkill(pl, skill)` (gọi khi hết CD giảm bởi Nội tại hoặc `Set Nail 4p/5p`) **tự hồi `100% mpMax` miễn phí** (`pl.nPoint.setMp(pl.nPoint.mpMax)`). | Namek dùng `Nail 4p/5p` hồi đầy cây KI mỗi `0.175s–0.56s`; `Makankosappo` sau khi rút 100% KI cũng được refill miễn phí. |
| **BAL-02** | **P0** | `sql/nro_dev_latest.sql:520` + `src/server/Manager.java:530-541` + `src/services/IntrinsicService.java:102,119` | Bảng `intrinsic` không có `PRIMARY KEY`, chứa **208 dòng = 8 bản sao của ID `0..25`**. `INTRINSIC_TD/NM/XD` bị phình `88` phần tử; hàm roll `nextInt(1, size-1)` chỉ bỏ index `0`, để lọt **7 bản sao `id=0`**. | Người chơi có **`7/87 = 8.05%` xác suất quay trúng `"Chưa kích hoạt nội tại"`** (lãng phí trung bình `~1,287M` vàng / 100 lần quay ở nấc giữa). |
| **BAL-03** | **P0** | `src/player/NPoint.java:1480-1486,1587` + `src/services/SkillService.java:1169-1180` | `MASENKO` cộng `percentXDame` (`80%` Nail 5p + tối đa `25%` Nội tại 9 = `105%`) **vào thẳng `skillSelect.damage`** (`160+105=265%`) RỒI lại nhân `(1+percentXDame/100)` **lần 2** (`265%×2.05 = 543.25%`!), đồng thời giảm CD tối đa `75%` (`700ms→175ms`). | DPS lý thuyết của `NM Nail 5p + I9 max` đạt **`33.09M/s`** — gấp **`30×`** `TD Kame I2` (`1.10M/s`) và nhanh hơn cả **`XD THD 5p`** trên `DarkKingFu` (`-10.8%`). |
| **BAL-04** | **P0** | `src/player/NPoint.java:1409-1424` | `setIsCrit()` đọc `this.intrinsic` (dòng `1410`) **TRƯỚC KHI** `getDameAttack()` gán `intrinsic = player.playerIntrinsic.intrinsic` (dòng `1424`). | Nội tại `id=25` (chí mạng 100% khi HP thấp) bị `null`/cũ ở đòn đánh đầu tiên sau login hoặc đổi nội tại; `calSucManhTiemNang()` (`NPoint.java:1690`) cũng dùng field trễ này. |
| **BAL-05** | **P1** | `src/player/NPoint.java:1135-1136` vs `sql/nro_dev_latest.sql` (`opt 238`) | `Set Nail >= 2` chỉ `this.tlDameCrit.add(10);` — **quên `this.tlSDCM += 10;`** (trong khi `getDameAttack()` dòng `1584` chỉ đọc `tlSDCM`, list `tlDameCrit` không bao giờ được đọc để tính sát thương!). | Mốc **2 món Set Nail hoàn toàn vô tác dụng (`+0%` STCM thực tế)**. |
| **BAL-06** | **P1** | `src/player/NPoint.java:1224-1231,968` + `src/player/SetClothes.java:23,29,35` | (a) `tlSexyDame` bị cộng **2 lần liên tiếp** (`NPoint.java:1228,1231`). (b) `worldcup == 2` trong `setMpMax()` (`NPoint.java:968`) nhân **`this.mpMax` cũ** thay vì biến cục bộ `mpMax`. (c) 3 field `kaioken`, `lienHoan`, `giamSatThuong` trong `SetClothes.java` không bao giờ được tăng trong `setupSKT()`. | Lạm phát sát thương đội hình đẹp; `worldcup 2p` sai KI sau đổi đồ; `Service.java:2068` check aura `kaioken>=5` chết. |
| **BAL-07** | **P1** | `src/services/SkillService.java:159,401-404,685,771,1049-1055` + `src/player/NPoint.java:1428-1551` + `src/mob/Mob.java:874,924` | (a) `MA_PHONG_BA` (`SkillService.java:159`) có **`2%` (`1/50`) tự sát người chơi**; `SUPER_KAME` (`24`) & `LIEN_HOAN_CHUONG` (`25`) **không có `case` trong `getDameAttack()`** nên bắn ở `100%` base thay vì `550%–1000%`! (b) `KAIOKEN` (`SkillService.java:1049-1055`) luôn đòi `hp > 10% hpMax` & tốn `27,000 MP` phẳng kể cả khi mặc `Kaio 4p/5p` (mô tả `opt 247/248` ghi giảm cả HP lẫn KI). (c) `HUYT_SAO` (`SkillService.java:685`) rút **`10% hpMax`** của đồng đội Namek cùng cờ! (d) `TU_SAT` (`SkillService.java:771`) ghi đè biến `dame` ngay trong vòng lặp `for (Player pl)` khiến mục tiêu thứ 2 trở đi bị chia đôi tiếp! (e) `Gohan 5p` (`Mob.java:874,924`) chỉ nhân `tileDrop *= 1.50` (`+50%` may mắn), trái với `opt 234` (`+150%` may mắn). | Tuyệt kỹ 24/25 bị phế; Namek bị đồng đội Xayda phá máu; Tự Sát lỗi đa mục tiêu; Kaio 5p cạn KI khi farm quái thấp; Gohan 5p hụt 100% may mắn quảng cáo. |
| **BAL-08** | **P1** | `sql/nro_dev_latest.sql:520` + grep toàn bộ `src/` | Nội tại `id=23` (`+25..300%` vàng rơi) **không có handler nào trong `src/`** (0 tham chiếu). Nội tại `id=3` (TDHS `-p2..p3% KI`) **`param2` hoàn toàn không được dùng**. | Người chơi tốn tiền quay trúng nội tại rác vô dụng; không gian nội tại bị thu hẹp nghiêm trọng. |
| **BAL-09** | **P2** | `src/mob/MobMe.java:57` + `src/mob/MobEffectSkill.java:43` + `src/services/SkillService.java:1188` | (a) `MobMe.attack()` kiểm tra `mob.point.gethp() > this.point.dame` nên **đệ trứng không thể kết liễu quái** dù dame rất lớn. (b) `MobEffectSkill.java:43` đọc `playerUseMafuba.effectSkill.typeBinh` (field người cast) thay vì của quái. (c) `effectSkill.isIntrinsic` chỉ có **1 slot duy nhất**, dùng kỹ năng thứ 2 sẽ ghi đè timer giảm CD của kỹ năng trước. | `Pikkoro 5p` gây sát thương khổng lồ (`171.6 kpm` @800K) nhưng `1-shot = 50%` @200K; mất hiệu ứng giảm CD khi xoay skill. |

### Kết luận định lượng nhanh
1. **PvE Farming:** Namek thống trị nhờ attack cadence (`Liên Hoàn 0.33s`) & `Pikkoro 5p` (`Đẻ Trứng ×4`, đạt **`171.6 kpm`** @800K / **`70.6 kpm`** @2.5M), theo sau là Xayda `Ca Đíc 5p` (`109.2 kpm` @800K, `100%` 1-shot nhờ Khỉ `100%` crit). Trái Đất tụt hậu nặng ở farm đơn mục tiêu (`Songoku 5p` chỉ **`55.2 kpm`** @800K) do `Kamejoko` CD `5.0s`, còn `Kaio 5p` bị âm KI **`-11,027 MP/s`** trên quái thấp.
2. **Endgame Bossing:** Khi chưa sửa lỗi, **`NM Nail 5p` đánh `DarkKingFu` nhanh hơn cả `XD THD 5p` (`129.7s` vs `145.4s`, `-10.8%`)**. Trên `Tower F100` (`def 45%`, `dodge 25%`, `cap 6M`), **không một Signature SKH nào solo kịp timer `240s`** (`>= 448.7s`), và ngay cả `THD 5p` ở mức baseline `dame 650K` cũng cần `314.0s` (Xayda) / `341.0s` (Namek) / `445.0s` (Trái Đất) — khẳng định thiết kế **Party 2–4** hoặc gear cực cao của Spec 01.
3. **PvP 1v1:** Trong **Open World**, **Trái Đất thắng `99.1%–99.8%` trong `0.6–0.8s`** (`85–88%` one-shot!) nhờ combo `DCTT (choáng 4s + crit 100% + isCritTele)` → `Kamejoko 450%`. **Siêu Hạng 2.0** xóa sạch one-shot (`0.0%`, TTK `4.7–19.0s`), **nhưng Trái Đất vẫn thắng `69.8%–88.6%`** vì chuỗi khống chế `4s DCTT + 9s TDHS = 13s` chưa có cơ chế Diminishing Returns (DR) / phá CC.

---

## 2. Kiểm Kê Kỹ Năng & Bộ Trang Bị SKH 3 Hành Tinh

### 2.1 Thông số kỹ năng gốc (`sql/nro_dev_latest.sql:1269` — `skill_template`, 27 dòng)

| Hành tinh | ID | Tên kỹ năng | Loại (`type`) | MP Type | L7 DMG% | L7 CD (ms) | L7 MP | Dx/Dy (L7) | Ghi chú đặc biệt (`src/`) |
|---|---:|---|---:|---:|---:|---:|---:|---|---|
| **Trái Đất** | 0 | Chiêu đấm Dragon | 1 | 0 (phẳng) | 160 | 500 | 70 | 44/18 | Cận chiến `RANGE_ATTACK_CHIEU_DAM=100` |
| **Trái Đất** | 1 | Chiêu Kamejoko | 1 | 0 | 450 | 5,000 | 1,280 | 220/220 | CD quá dài để farm/DPS liên tục |
| **Trái Đất** | 6 | Thái Dương Hạ San | 3 | 1 (%) | 9,000 ms | 30,000 | 15% | 330/330 | `Thiên Xin Hăng 5p`: ×2 (`18s` stun!) |
| **Trái Đất** | 9 | Kaioken | 1 | 0 | 220 | 500 | 27,000 | 32/32 | Tốn thêm `10% hpMax` (`Kaio 4p:5% / 5p:3%`) |
| **Trái Đất** | 10 | Quả cầu kênh khi | 1 | 1 | 1,100 | 300,000 | 80% | 900/900 | `NPoint.java:1534`: `(ΣHPmob+ΣHPpl)*10% + dame*10`, không crit |
| **Trái Đất** | 20 | Dịch chuyển tức thời | 1 | 0 | 4,000 ms | 14,000 | 30,000 | 5,000 | `NPoint.java:1505`: **Crit 100% + `isCritTele` (đòn kế Crit 100%)** |
| **Trái Đất** | 22 | Thôi miên | 1 | 0 | 11 s | 42,000 | 10,000 | 200/200 | Ru ngủ đơn mục tiêu |
| **Trái Đất** | 24 | Super Kamejoko | 4 | 1 | 850 (L10:1000) | 110,000 (80s) | 50% (35%) | 290/55 | **BUG:** Thiếu `case` trong `NPoint.getDameAttack()` → `100%` base! |
| **Namek** | 2 | Chiêu đấm Demon | 1 | 0 | 155 | 400 | 70 | 36/18 | Nhanh hơn Dragon/Galick `20%` |
| **Namek** | 3 | Chiêu Masenko | 1 | 0 | 160 | 700 | 512 | 200/200 | **BUG:** Double-dip `Nail 5p + I9` + refill full MP |
| **Namek** | 7 | Trị thương | 2 | 1 | 80% | 44,000 | 10% | 130/130 | Hồi HP/MP cho bản thân & đồng đội ≤300px |
| **Namek** | 11 | Makankosappo | 1 | 2 (100% MP) | 130% | 300,000 | 100% | 20,000 | `NPoint.java:1512`: **`mpMax * 130%`**, piercing, không crit |
| **Namek** | 12 | Đẻ trứng | 3 | 1 | 80% | 540,000 | 80% | 200/200 | `MobMe.java:22`: L7 = `90%`; `Pikkoro 5p` ×4 & bất tử |
| **Namek** | 17 | Liên hoàn | 1 | 0 | 190 | 330 | 700 | 60/60 | Cadence nhanh nhất game (**3.0 hit/s**) |
| **Namek** | 18 | Biến Sôcôla | 1 | 1 | 27 | 24,000 | 10% | 500/500 | `SkillUtil.getTimeSocola() = 30,000ms` cố định |
| **Namek** | 26 | Ma phong ba | 4 | 1 | 850 (L10:1000) | 110,000 (80s) | 50% (35%) | 154/154 | DoT 500ms `hpMax * point * (1|2)%`; **BUG 2% tự sát** |
| **Xayda** | 4 | Chiêu đấm Galick | 1 | 0 | 170 | 500 | 70 | 42/18 | Cơ bản mạnh nhất nhóm đấm (`+10%` vs Dragon) |
| **Xayda** | 5 | Chiêu Antomic | 1 | 0 | 290 | 2,200 | 1,026 | 210/210 | Chưởng tầm trung cân bằng nhất về CD/DMG |
| **Xayda** | 8 | Tái tạo năng lượng | 3 | 1 | 10%/s | 25,000 | 0 | 0/0 | Hồi tối đa 10 tick (`NPoint.java:2085`) |
| **Xayda** | 13 | Biến hình | 3 | 1 | 100 | 360,000 | 10% | 200/200 | `SkillUtil`: `+100% HP`, `+10% dmg`, **`crit=110` (100%!)**, `120s` |
| **Xayda** | 14 | Tự phát nổ | 3 | 1 | 130 | 120,000 | 50% | 900/900 | `SkillService.java:748`: dùng **`nPoint.hp`**, không phải `getDameAttack()` |
| **Xayda** | 21 | Huýt sáo | 3 | 0 | 100% | 180,000 | 20 | 500/500 | **BUG:** Hút `10% hpMax` đồng đội Namek cùng cờ |
| **Xayda** | 23 | Trói | 1 | 0 | 35 s | 45,000 | 32,000 | 150/150 | `anTroi` khiến đòn đánh vào mục tiêu thành `isCrit100=true` |
| **Xayda** | 25 | Cađíc liên hoàn chưởng | 4 | 1 | 850 (L10:1000) | 110,000 (80s) | 50% (35%) | 180/180 | **BUG:** Thiếu `case` trong `NPoint.getDameAttack()` → `100%` base! |
| **Chung** | 19 | Khiên năng lượng | 3 | 1 | 45 s | 105,000 | 33% | 0/0 | Chặn về `1 dmg` (vỡ nếu single hit > `hpMax`) |

### 2.2 Đối chiếu Set Kích Hoạt (SKH) thực tế vs mô tả (`SetClothes.java` & `NPoint.java`)

| Set SKH | Opt ID | Mô tả SQL | Hiệu ứng Java THỰC TẾ | Đánh giá |
|---|---|---|---|---|
| **Songoku** (TD) | 129/141 | 5p `+100%` Kamejoko | `NPoint.java:1445`: `percentXDame=100` (Kame CD `5s`) | Yếu khi farm/boss dài |
| **Thiên Xin Hăng** (TD) | 127/139 | 5p ×2 choáng TDHS | `SkillService.java:605`: `9s → 18s` stun! | Độc hại trong PvP |
| **Kirin** (TD) | 128/140 | 5p `+100%` QCKK | `NPoint.java:1536`: `dameqckk *= 2` (CD `300s`) | Kém hiệu quả farm liên tục |
| **Gohan** (TD) | 233/234 | 5p `+150%` may mắn, `+30%` vàng | `Mob.java:874,924`: **`tileDrop *= 1.50` (`+50%`!)**; `NPoint.java:1145`: `tlGold+=30` | **Lệch mô tả (-100% luck)** |
| **Thần Vũ Trụ Kaio** (TD) | 245–248 | 2p crit, 4p giảm HP/KI, 5p tăng ST + giảm HP/KI | `NPoint.java:1305`: `+15% crit`; `SkillService.java:401-404`: HP `5%/3%`; `NPoint.java:1500`: `+30% xdame`. **KI `27,000` không giảm!** | **Thiếu giảm KI + check HP 10%** |
| **Ốc Tiêu** (NM) | 131/143 | 5p `+100%` Liên Hoàn | `NPoint.java:1494`: `percentXDame=100` (LH `0.33s`) | **Rất mạnh** (tốt nhất Classic) |
| **Picolo** (NM) | 130/142 | 5p `+100%` Makankosappo | `NPoint.java:1513`: `dameSkill *= 2` (`260% mpMax`, CD `300s`) | Chỉ hợp burst opener |
| **Pikkoro Daimao** (NM) | 132/144 | 5p `+100%` ST & bất tử đệ | `NPoint.java:1546`: **`dameAttack *= 4`** (`+300%` thực tế!), `MobMe.java:32` bất tử | **OP khi farm** (sai mô tả) |
| **Nail** (NM) | 237–240 | 2p STCM, 4p giảm CD, 5p tăng ST + giảm mạnh CD | **2p DEAD** (`tlDameCrit` không cộng `tlSDCM`); 4p/5p `-20%/-50%` CD + **MP refill bug**; 5p **double-dip `percentXDame`**! | **Broken OP (phải fix P0)** |
| **Kakarot** (XD) | 133/136 | 5p `+100%` Galick | `NPoint.java:1454`: `percentXDame=100` | Mạnh khi kết hợp Khỉ |
| **Ca Đíc** (XD) | 134/137 | 5p ×5 thời gian khỉ | `EffectSkillService.java:227`: `120s → 600s` (gần như vĩnh viễn!) | **Tuyệt vời** để farm/boss |
| **Nappa** (XD) | 135/138 | 5p `+80% HP` | `NPoint.java:790`: `hpMax *= 1.80` | Tank / Bom tốt |
| **Cađic M** (XD) | 241–244 | 2p HP + range bom, 4p/5p ST bom | `NPoint.java:794`: `+20% HP`; `SkillService.java:745-751`: `+200` range, bom `+20%/+50% hpMax` | Kém bossing; `NPoint:1466` dead |
| **Thần Hủy Diệt** (All) | 251–254 | 2p `+5% crit/+15% STCM`, 4p `+25% STCM + bỏ né Boss`, 5p `xuyên 50% khiên, phá ×2, +35% ST Boss` | `NPoint.java:1138-1144,1308-1310` + `Boss.java:697-723` | **Chuẩn mực Endgame** |
| **Dead Fields** | — | — | `SetClothes.java:23,29,35`: `kaioken`, `lienHoan`, `giamSatThuong` | Chưa bao giờ được gán |

---

## 3. Kết Quả Mô Phỏng 1: PvE Farming

**Tham số baseline (`sim_class_balance.py`):** `dame=180,000`, `hpMax=1,200,000`, `mpMax=1,000,000`, `crit=25%`, `tlSDCM=40%`, `tlHutMp=10%`, `mpHoi/30s=50,000`, cụm `6` quái, respawn `2.0s`, thời lượng `300s` (5 phút), `SEED=20261225`.

### 3.1 Mức Quái Trung (`800,000 HP` — Cold / Mabu, `35,000` vàng/kill)

| Hành tinh | Build | Kills/phút | DPS hiệu dụng | 1-Shot % | Overkill % | Net MP/s | Tự hồi/chết | Vàng/phút |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Trái Đất | Base (Kamejoko L7) | 54.2 | 724,520 | 21.4% | 26.7% | +73,735 | 0 | 1,897,000 |
| Trái Đất | Songoku 5p (Kame ×2) | 55.2 | 738,923 | 25.0% | 40.1% | +75,175 | 0 | 1,932,000 |
| Trái Đất | Kirin 5p (QCKK ×2) | 46.6 | 621,333 | 18.9% | 26.9% | +59,407 | 0 | 1,631,000 |
| Trái Đất | **Gohan 5p** (actual +50% luck) | 52.8 | 706,803 | 19.3% | 30.6% | +71,963 | 0 | **2,402,400** |
| Trái Đất | Kaio 5p (KI gốc 27K) | 67.0 | 893,333 | 37.6% | 44.4% | +42,039 | 17 | 2,345,000 |
| Trái Đất | Kaio 5p (Fixed KI -50%) | 68.2 | 911,103 | 40.8% | 43.8% | +68,296 | 17 | 2,387,000 |
| Namek | Base (Liên Hoàn L7) | 71.4 | 959,949 | 21.3% | 30.2% | +95,658 | 0 | 2,499,000 |
| Namek | **Ốc Tiêu 5p (LH ×2)** | **99.6** | **1,330,204** | 27.9% | 54.2% | +132,684 | 0 | 3,486,000 |
| Namek | Nail 5p (**HIỆN TẠI — BUG**) | 92.6 | 1,237,289 | 38.2% | 55.1% | +124,136 | 0 | 3,241,000 |
| Namek | Nail 5p (FIXED, +10% STCM) | 67.4 | 900,417 | 22.3% | 39.6% | +90,684 | 0 | 2,359,000 |
| Namek | **Pikkoro 5p (Đẻ Trứng ×4)** | **171.6** | **2,288,000** | 24.5% | 18.6% | +129,114 | 0 | **6,006,000** |
| Namek | Picolo 5p (Laze ×2 + LH) | 73.8 | 988,646 | 26.6% | 30.0% | +94,949 | 0 | 2,583,000 |
| Xayda | Base (Galick L7) | 48.8 | 654,762 | 27.9% | 22.0% | +67,015 | 0 | 1,708,000 |
| Xayda | Kakarot 5p (Galick ×2) | 62.4 | 836,059 | 25.6% | 48.7% | +85,144 | 0 | 2,184,000 |
| Xayda | **Ca Đíc 5p (Khỉ ×5 + Galick)** | **109.2** | **1,456,000** | **100.0%** | **15.0%** | +147,139 | 0 | **3,822,000** |
| Xayda | Nappa 5p (+80% HP + Bom) | 48.8 | 654,703 | 31.1% | 27.5% | +58,210 | 3 | 1,708,000 |
| Xayda | CadicM 5p (Bom 1.5× + Galick) | 50.0 | 672,892 | 31.2% | 27.7% | +60,478 | 3 | 1,750,000 |

### 3.2 So sánh Quái Thấp (`200K HP`) & Quái Cao (`2.5M HP`)

| Build (tiêu biểu) | KPM @200K | Overkill @200K | Net MP/s @200K | KPM @2.5M | DPS @2.5M | Vàng/phút @2.5M |
|---|---:|---:|---:|---:|---:|---:|
| TD Songoku 5p (Kame ×2) | 121.0 | 66.1% | +41,617 | 20.8 | 877,871 | 1,560,000 |
| TD Gohan 5p | 121.0 | 58.0% | +41,617 | 20.0 | 845,438 | 1,950,000 |
| **TD Kaio 5p (KI gốc 27K)** | 108.8 | 77.2% | **-11,027** (cạn KI!) | 31.6 | 1,325,220 | 2,370,000 |
| **TD Kaio 5p (Fixed KI -50%)** | 108.8 | 77.4% | **+13,453** | 31.2 | 1,307,024 | 2,340,000 |
| NM Ốc Tiêu 5p (LH ×2) | 171.6 | 79.6% | +56,865 | 57.0 | 2,382,011 | 4,275,000 |
| NM Nail 5p (BUG) | 150.0 | 82.1% | +50,387 | 50.0 | 2,090,514 | 3,750,000 |
| NM Nail 5p (FIXED) | 120.0 | 72.7% | +40,643 | 32.0 | 1,340,444 | 2,400,000 |
| **NM Pikkoro 5p (Đẻ Trứng ×4)** | **180.0** | 65.5% | +30,617 | **70.6** | **2,950,404** | **5,295,000** |
| XD Kakarot 5p (Galick ×2) | 109.2 | 76.8% | +37,939 | 29.6 | 1,253,639 | 2,220,000 |
| XD Ca Đíc 5p (Khỉ ×5) | 109.2 | 78.8% | +37,939 | 36.4 | 1,516,667 | 2,730,000 |
| XD CadicM 5p (Bom 1.5×) | 109.2 | 56.9% | +35,874 | 17.4 | 751,585 | 1,305,000 |

**Phát hiện PvE:**
- **Ngưỡng `Kaio 5p` lỗ KI:** Trên quái thấp (`200K`), `hút MP 10%` chỉ hồi `~20K/hit` trong khi Kaioken đốt `27K MP/hit` → **âm `-11,027 MP/s`**. Chỉ cần thực thi đúng mô tả `opt 247/248` (`-30%/-50%` KI) là đổi sang dương `+13,453 MP/s`.
- **`Songoku 5p` & `Kirin 5p` tụt hậu:** `Kamejoko` CD `5s` khiến `Songoku 5p` chỉ hơn `TD Base` `+1.0 kpm` (`+1.8%`) trên quái `800K`! `Gohan 5p` có vàng/phút cao hơn `Songoku 5p` `+24.3%`, nhưng luck thực tế cần sửa `1.50 → 2.50` nếu giữ mô tả `+150%`.
- **`Pikkoro 5p` vượt chuẩn:** Đạt **`2.4×–3.4×`** `TD Songoku 5p` nhờ `dameAttack *= 4` (thay vì `×2` như mô tả `opt 144`). Nên điều chỉnh về đúng `×2` (`2.0×`) nhưng **bỏ khóa last-hit ở `MobMe.java:57`** để UX mượt mà hơn.

---

## 4. Kết Quả Mô Phỏng 2: Endgame Bossing

**Tham số baseline endgame:** `dame=650,000`, `hpMax=3,500,000`, `mpMax=2,500,000`, `crit=40%`, `tlSDCM=60%`, 50 run/ô, `SEED=20261225`.
**Cơ chế Boss (đối chiếu code):**
- `DarkKingFu` (`2.0B`, không cap, 3 khiên ×30 hits giảm 80%, vỡ khiên `10s ×2`)
- `UltimateHearts` (`1.8B`, `MAX_RAW=4.0M`, 1 khiên 40 hits giảm 75%, vỡ `10s ×1.5`)
- `VegitoUltraEgoBoss` (`2.1B`, `MAX_RAW=4.5M`, 1 khiên 35 hits giảm 70%)
- `GogetaUIEgoBoss` (`2.0B`, `MAX_RAW=4.5M`, né UI `25%` luân phiên 20s/20s — `THD 4p+` bỏ qua)
- `Tower F100` (`2.05B`, `MAX_RAW=6.0M`, `def 45%`, `dodge 25%`, 2 khiên ×35 hits giảm 75%)

### 4.1 Bảng TTK (giây) & % Chênh lệch so với `THD 5p` nhanh nhất (`XD THD 5p`)

| Build | `DarkKingFu` (no cap) | `UltimateHearts` (`4.0M`) | `VegitoUltraEgo` (`4.5M`) | `GogetaUIEgo` (`4.5M`+UI) | `Tower F100` (`6.0M`+Def45%) |
|---|---:|---:|---:|---:|---:|
| TD Songoku 5p (Kame+Dragon) | 360.6s (`+148.0%`) | 426.9s (`+157.2%`) | 489.3s (`+174.1%`) | 512.7s (`+207.0%`) | 1,039.8s (`+231.1%`) |
| TD Kaio 5p (Kaioken) | 251.3s (`+72.8%`) | 308.0s (`+85.5%`) | 330.6s (`+85.2%`) | 346.8s (`+107.7%`) | 644.5s (`+105.3%`) |
| **TD THD 5p (Kaioken)** | **215.6s** (`+48.3%`) | **257.9s** (`+55.4%`) | **280.2s** (`+57.0%`) | **263.7s** (`+57.9%`) | **445.0s** (`+41.7%`) |
| NM Ốc Tiêu 5p (LH `3.0/s`) | 138.6s (`-4.7%`) | 199.7s (`+20.3%`) | 221.5s (`+24.1%`) | 233.6s (`+39.9%`) | 450.6s (`+43.5%`) |
| NM Nail 5p (**BUG**) | **129.7s (`-10.8%`!)** | 198.4s (`+19.5%`) | 220.3s (`+23.4%`) | 231.2s (`+38.4%`) | 452.0s (`+43.9%`) |
| NM Nail 5p (FIXED) | 249.0s (`+71.3%`) | 307.0s (`+84.9%`) | 333.9s (`+87.1%`) | 351.8s (`+110.7%`) | 666.5s (`+112.3%`) |
| NM Picolo 5p (Laze+LH) | 282.0s (`+93.9%`) | 266.6s (`+60.6%`) | 308.4s (`+72.8%`) | 328.3s (`+96.6%`) | 734.5s (`+133.9%`) |
| **NM THD 5p (LH `3.0/s`)** | **158.5s** (`+9.0%`) | **177.3s** (`+6.8%`) | **195.6s** (`+9.6%`) | **183.6s** (`+9.9%`) | **341.0s** (`+8.6%`) |
| XD Kakarot 5p (Galick+Khỉ) | 136.3s (`-6.3%`) | 235.5s (`+41.9%`) | 246.0s (`+37.8%`) | 255.8s (`+53.2%`) | 448.7s (`+42.9%`) |
| XD CadicM 5p (Galick+Bom) | 488.1s (`+235.7%`) | 442.6s (`+166.6%`) | 516.1s (`+189.1%`) | 551.6s (`+230.3%`) | 1,218.0s (`+287.9%`) |
| **XD THD 5p (Galick+Khỉ)** | **145.4s** (`0.0%`) | **166.0s** (`0.0%`) | **178.5s** (`0.0%`) | **167.0s** (`0.0%`) | **314.0s** (`0.0%`) |

### 4.2 Tỷ lệ hit chạm trần `MAX_RAW_DAMAGE`

| Build | `UltimateHearts` (`4.0M`) | `VegitoUltraEgo` (`4.5M`) | `GogetaUIEgo` (`4.5M`) | `Tower F100` (`6.0M`) |
|---|---:|---:|---:|---:|
| TD Kaio 5p | 54.5% | 54.7% | 55.3% | 22.8% |
| TD THD 5p | 44.7% | 45.0% | 45.1% | 0.0% |
| NM Ốc Tiêu 5p / Nail 5p | 39.5%–40.2% | 40.0%–40.3% | 40.0%–40.5% | 40.1%–40.2% |
| **XD Kakarot 5p** | **100.0%** | **100.0%** | **100.0%** | **100.0%** |
| **XD THD 5p** | **100.0%** | 49.7% | 49.2% | 0.0% |

**Nhận định Bossing cốt lõi:**
- **Sự nghịch lý trên `DarkKingFu` (không có `MAX_RAW_DAMAGE`):** `NM Nail 5p BUG` (`129.7s`), `XD Kakarot 5p` (`136.3s`) và `NM Ốc Tiêu 5p` (`138.6s`) **đều vượt `XD THD 5p` (`145.4s`)**! Lý do: `DarkKingFu` không có né và không có cap sát thương đơn đòn, nên buff `×2` trực tiếp của Signature SKH lớn hơn `×1.35` của THD 5p khi xuyên khiên. Thêm `MAX_RAW_DAMAGE = 5.5M–6.0M` cho `DarkKingFu` (hoặc giảm double-dip Nail) sẽ khôi phục trật tự progression.
- **Lạm phát crit trên `TD THD 5p`:** Dù cùng mặc `THD 5p`, `TD` luôn chậm hơn `XD` **`+41.7%` → `+57.9%`** vì Xayda có **100% crit từ `Biến Khỉ`** còn Namek có tốc đánh **`3.0 hit/s`** (`Liên Hoàn`), trong khi `TD` chỉ `45%` crit & `2.0 hit/s`.
- **`XD Kakarot 5p` chạm cap `100%`:** Mọi đòn crit của Kakarot đều vượt `6.0M` raw trên 4 boss endgame → lãng phí `2–3M` damage/hit.

---

## 5. Kết Quả Mô Phỏng 3: Ma Trận PvP 1v1 (3×3)

**Tham số:** `dame=600K`, `hpMax=4.0M`, `mpMax=2.5M`, `crit=40%`, `tlSDCM=60%`, `giap=30%`, `dodge=15%`, `1,000` trận/ô (`N = 36,000` trận), `SEED=20261225`.
**Ký hiệu ô:** `Win% (TTK trung bình | One-shot%)` của **hàng thắng cột**.

### 5.1 Signature SKH — Open World (`eatPea 5s`, max 10, không cap damage)

| Hàng \ Cột | TD (Kaio 5p) | NM (Nail 5p BUG) | XD (CadicM 5p) |
|---|---|---|---|
| **TD** | 48.8% (0.5s \| **86.8%**) | **99.8%** (0.6s \| **87.9%**) | **99.1%** (0.8s \| **85.8%**) |
| **NM** | 0.3% (0.6s \| 87.5%) | 47.9% (0.8s \| 48.4%) | **99.1%** (1.1s \| 40.7%) |
| **XD** | 1.2% (0.8s \| 83.5%) | 1.6% (1.1s \| 38.2%) | 52.1% (17.2s \| 0.4%) |

### 5.2 Signature SKH — **Siêu Hạng 2.0** (`50%` THD crit-dmg, `25% hpMax` cap, `eatPea 10s/max 3`)

| Hàng \ Cột | TD (Kaio 5p) | NM (Nail 5p BUG) | XD (CadicM 5p) |
|---|---|---|---|
| **TD** | 50.1% (4.7s \| **0.0%**) | **79.6%** (5.6s \| **0.0%**) | **88.6%** (8.5s \| **0.0%**) |
| **NM** | 21.5% (5.7s \| 0.0%) | 50.9% (7.7s \| 0.0%) | 48.7% (18.6s \| 0.0%) |
| **XD** | 12.0% (8.9s \| 0.0%) | 50.6% (18.6s \| 0.0%) | 47.1% (19.0s \| 0.0%) |

### 5.3 `THD 5p` Meta — Open World (`+25% tlSDCM`, `+5% crit`, không cap)

| Hàng \ Cột | TD (THD 5p) | NM (THD 5p) | XD (THD 5p) |
|---|---|---|---|
| **TD** | 52.8% (0.6s \| **85.6%**) | **99.8%** (0.8s \| **84.5%**) | **99.1%** (0.8s \| **84.8%**) |
| **NM** | 0.1% (0.8s \| 84.5%) | 50.0% (1.5s \| 0.0%) | **67.3%** (7.2s \| 19.3%) |
| **XD** | 1.4% (0.9s \| 85.5%) | 31.3% (7.0s \| 17.9%) | 50.5% (16.9s \| 0.0%) |

### 5.4 `THD 5p` Meta — **Siêu Hạng 2.0** (`+12% tlSDCM`, `25% hpMax` cap, `eatPea 10s/max 3`)

| Hàng \ Cột | TD (THD 5p) | NM (THD 5p) | XD (THD 5p) |
|---|---|---|---|
| **TD** | 52.3% (6.0s \| **0.0%**) | **73.2%** (8.9s \| **0.0%**) | **69.8%** (9.6s \| **0.0%**) |
| **NM** | 26.6% (8.8s \| 0.0%) | 50.4% (17.8s \| 0.0%) | **26.3%** (19.0s \| 0.0%) |
| **XD** | 28.6% (9.3s \| 0.0%) | **76.0%** (19.0s \| 0.0%) | 50.0% (18.4s \| 0.0%) |

**Phân tích PvP quyết định:**
1. **Siêu Hạng 2.0 thành công lớn ở TTK & chống One-Shot:** `one-shot%` rơi thẳng từ **`84.5%–87.9%` → `0.0%`**, TTK tăng từ **`0.5–1.5s` → `4.7–19.0s`**.
2. **Tại sao `TD` vẫn phá vỡ cân bằng (`69.8%–88.6%` winrate)?** Không phải do sát thương nữa mà do **chuỗi CC `DCTT (4s blind)` + `TDHS (9s stun)` = `13s` bất động hoàn toàn**! Đối thủ chỉ có `~6–9s` hiệu dụng trong trận `10–19s`.
3. **Kéo–búa–bao bị lệch trong `THD 5p Meta`:** Khi `NM` mất bug double-dip Nail, `XD` (`Biến Khỉ ×2 HP + 100% crit + Huýt Sáo`) nghiền `NM` **`76.0%`** vì `NM` thiếu burst/khống chế cứng (`Sôcôla` chỉ giảm 25% DMG thay vì chặn skill).
4. **Mục tiêu cân bằng cần đạt (dải `42%–58%` cho mọi kèo):**
   - Áp dụng **CC Diminishing Returns (DR) trong PvP** (map `113`, `186–188`): CC thứ 2 trong vòng `15s` giảm **`50%` thời lượng** (`TDHS` max `4.5s` trên `map 113`; `DCTT` blind `4s → 2.0s`, **không** tự kèm `isCritTele` lên người đang bị choáng!).
   - Tăng nhẹ giá trị phòng ngự của `NM`: `Sôcôla` giảm tốc đánh hoặc `Makankosappo` phá Khiên (`piercing` đang có sẵn) + hồi `30% MP` sau cast trong PvP để không bị cạn MP giữa trận.

---

## 6. Audit Toàn Bộ 26 Dòng `intrinsic` & Đề Xuất Overhaul 3 Tier

### 6.1 Audit 26 ID gốc (`sql/nro_dev_latest.sql:520` — thực tế bị nhân bản **8 lần = 208 dòng!**)

| ID | Tộc | Mô tả SQL | Range `p1` / `p2` | Handler Java xác minh | Trạng thái | Vấn đề cụ thể |
|---:|---|---|---|---|---|---|
| 0 | All | Chưa kích hoạt nội tại | 0 / 0 | — | **BUG (SQL)** | Nhân bản 8× → **7 bản sao lọt vào pool quay (`8.05%` dead roll!)** |
| 1 | TD | Dragon +`p0..p1%` ST | 5..25 / 0 | `NPoint.java:1435` | WEAK | Kỹ năng cơ bản, ít dùng ở endgame |
| 2 | TD | Kamejoko +`p0..p1%` ST | 5..25 / 0 | `NPoint.java:1441` | WEAK | CD `5s` → DPS trung bình chỉ **`1.10M/s`** |
| 3 | TD | TDHS +`p0..p1%` tốc độ, -`p2..p3%` KI | 10..35 / **10..35** | `SkillService.java:1138` | **BUG** | **`param2` (giảm KI) 0 tham chiếu**; kích hoạt **`Service.java:1531` full MP refill** |
| 4 | TD | QCKK +`p0..p1%` hồi phục | 15..55 / 0 | `SkillService.java:1143` | OK/BUG | Dính full MP refill sau CD `135s–255s` |
| 5 | TD | Khiên +`p0..p1%` hồi phục | 15..55 / 0 | `SkillService.java:1148` | OK/BUG | Dính full MP refill; hữu ích nhất cho TD |
| 6 | TD | DCTT +`p0..p1%` ST đòn kế | 50..150 / 0 | `SkillService.java:1082` | **OP (PvP)** | Cộng dồn với `isCritTele` (guaranteed crit) → 1-shot Open World |
| 7 | TD | Thôi miên +`p0..p1%` ST đòn kế | 50..150 / 0 | `SkillService.java:1087` | OK | Tốt cho combo PvP đơn mục tiêu |
| 8 | NM | Demon +`p0..p1%` ST | 5..25 / 0 | `NPoint.java:1473` | WEAK | Bị thay thế hoàn toàn bởi Liên Hoàn |
| 9 | NM | Masenko +`p0..p1%` ST | **2..25** / 0 | `NPoint.java:1479` + `SkillService.java:1169` | **BROKEN OP** | **Double-dip ST** + **giảm CD trái mô tả** + **full MP refill `0.175s`!** |
| 10 | NM | Trị thương +`p0..p1%` hồi phục | 15..65 / 0 | `SkillService.java:1133` | OK/BUG | Tốt cho support; dính full MP refill |
| 11 | NM | Makankosappo +`p0..p1%` hồi phục | 15..55 / 0 | `SkillService.java:1153` | OK/BUG | Dính full MP refill sau khi rút 100% MP |
| 12 | NM | Đẻ trứng +`p0..p1%` hồi phục | 15..65 / 0 | `SkillService.java:1158` | WEAK | Vô dụng khi mặc `Pikkoro 5p` (trứng đã bất tử) |
| 13 | NM | Liên hoàn +`p0..p1%` ST | 5..25 / 0 | `NPoint.java:1490` | **META** | DPS tốt nhất chuẩn (`7.06M/s` @15%) |
| 14 | NM | Sôcôla +`p0..p1%` ST đòn kế | 50..150 / 0 | `SkillService.java:1092` | OK | Khá hữu ích cho mở giao tranh |
| 15 | NM | Khiên +`p0..p1%` hồi phục | 15..55 / 0 | `SkillService.java:1148` | OK/BUG | Trùng logic id=5/20; dính full MP refill |
| 16 | XD | Galick +`p0..p1%` ST | 5..25 / 0 | `NPoint.java:1450` | OK | Ổn định (`4.17M/s`, `6.61M/s` với Khỉ) |
| 17 | XD | Antomic +`p0..p1%` ST | 5..25 / 0 | `NPoint.java:1459` | WEAK | CD `2.2s`, ít dùng ở endgame |
| 18 | XD | Biến hình +`p0..p1%` ST | 5..25 / 0 | `NPoint.java:1555` | **META** | Hoạt động với mọi kỹ năng khi hóa Khỉ |
| 19 | XD | Tự phát nổ +`p0..p1%` hồi phục | 15..65 / 0 | `SkillService.java:1163` | OK/BUG | Tốt với Nappa/CadicM; dính full MP refill |
| 20 | XD | Khiên +`p0..p1%` hồi phục | 15..55 / 0 | `SkillService.java:1148` | OK/BUG | Trùng logic id=5/15; dính full MP refill |
| 21 | XD | Huýt sáo +`p0..p1%` hồi phục | 15..65 / 0 | `SkillService.java:1168` | OK/BUG | Khá mạnh trong Boss/PvP; dính full MP refill |
| 22 | XD | Trói +`p0..p1%` ST đòn kế | 50..150 / 0 | `SkillService.java:1097` | WEAK | Trói tự khóa mình → chỉ dùng khi đi Party |
| 23 | All | Vàng rơi +`p0..p1%` | 25..300 / 0 | **Không tồn tại** | **DEAD** | **0 tham chiếu trong `src/`!** |
| 24 | All | TNSM đánh quái +`p0..p1%` | 5..35 / 0 | `NPoint.java:1690` | OK (bug nhẹ) | Đọc field `this.intrinsic` trễ từ `getDameAttack()` |
| 25 | All | Crit 100% khi HP < `p0..p1%` | 20..50 / 0 | `NPoint.java:1410` | **BUG (Order)** | Chạy trước khi gán `this.intrinsic` → sai hit đầu |

### 6.2 Thiết kế Overhaul: 3 Tier × 3 Hành Tinh (Zero Power-Creep Explosion)

> **Nguyên tắc:** Giữ nguyên cấu trúc DB (`id`, `name`, `param_from_1..to_2`, `gender`), **xóa sạch bản sao trùng** (chỉ 26+ dòng duy nhất, thêm `PRIMARY KEY (id)`), **XÓA dòng `pl.nPoint.setMp(pl.nPoint.mpMax)` tại `Service.java:1531`**, phân phối trọng số quay theo Tier (**T1 Thường 60% · T2 Hiếm 30% · T3 Thần Thoại 10%**) hoặc nâng cấp dần theo `countOpen` (pity sau 15 lần đảm bảo >= T2).

| Tier | Trái Đất (TD) | Namek (NM) | Xayda (XD) | Dùng chung (All) |
|---|---|---|---|---|
| **T1 — Thường (60%)** | `I1`: Dragon `+8..18%` ST<br>`I2`: Kamejoko `+10..22%` ST (giảm CD `10%`) | `I8`: Demon `+8..18%` ST<br>`I12`: Đẻ Trứng `+20..40%` hồi + `+10%` ST đệ | `I16`: Galick `+6..15%` ST<br>`I17`: Antomic `+10..22%` ST | `I23` (**FIXED**): `+25..120%` `tlGold` từ quái<br>`I24`: `+10..30%` TNSM đánh quái |
| **T2 — Hiếm (30%)** | `I3` (**FIXED**): TDHS `-15..30%` CD & **`-15..30%` KI**<br>`I4`: QCKK `-20..45%` CD<br>`I7`: Thôi Miên `+40..90%` ST đòn kế | `I10`: Trị Thương `-20..50%` CD<br>`I11`: Makankosappo `-20..45%` CD<br>`I14`: Sôcôla `+40..90%` ST đòn kế | `I19`: Tự Phát Nổ `-20..50%` CD<br>`I21`: Huýt Sáo `-20..50%` CD<br>`I22`: Trói `+40..90%` ST đòn kế (cả đồng đội gần) | `I25` (**FIXED order**): HP ≤ `20..40%` chắc chắn crit (cap `25% hpMax` PvP) |
| **T3 — Thần Thoại (10%)** | `I5`: Khiên `-20..45%` CD<br>`I6` (**Capped**): DCTT `+35..75%` ST đòn kế (**cap `60%` PvP**)<br>*(New `I26`)*: **Kaioken `+8..15%` ST & `-20..35%` KI/HP hao** | `I9` (**FIXED**): Masenko **`+8..18%` ST & `-15..35%` CD** (bỏ double-dip & bỏ refill MP!)<br>`I13`: Liên Hoàn `+8..20%` ST<br>`I15`: Khiên `-20..45%` CD | `I18`: Biến Khỉ `+8..18%` ST (khi hóa khỉ)<br>`I20`: Khiên `-20..45%` CD<br>*(New `I27`)*: **Cađíc Chưởng (25) `+10..20%` ST & `-15..25%` CD** | — |

### 6.3 Kết quả mô phỏng Before vs After (endgame baseline `650K` dame, `crit 40%`, `tlSDCM 60%`)

| Chỉ số | TRƯỚC Overhaul (`sim_class_balance.json`) | SAU Overhaul (T3 Chuẩn) | Độ chênh lệch Max/Min |
|---|---:|---:|---:|
| TD yếu nhất (`Kame I2 avg`) | **1.10M DPS** | **7.83M DPS** (`TD_T3_Kaioken`) | **Trước:** `33.09 / 1.10` = **`30.08×`** |
| TD dead (`I23 gold`) | 4.69M DPS (nội tại vô dụng) | +25..120% `tlGold` thực tế | |
| NM mạnh nhất (`Masenko I9 max BUG`) | **33.09M DPS** | **7.95M DPS** (`NM_T3_Masenko_Fixed`) | **Sau:** `7.95 / 6.61` = **`1.20×`** |
| NM ổn định (`LienHoan I13`) | 7.06M DPS | **7.24M DPS** (`NM_T3_LienHoan`) | *(không nổ power-creep!)* |
| XD (`Galick I16` / `Monkey I18`) | 4.17M / 6.61M DPS | **6.61M DPS** (`XD_T3_Galick_Monkey`) | |

---

## 7. Bảng Tinh Chỉnh Chuẩn

### 7.1 Kỹ năng & Hệ số sát thương

| Thành phần | Hiện tại | Đề xuất chuẩn | File sửa |
|---|---|---|---|
| `Service.releaseCooldownSkill(pl, skill)` | `pl.nPoint.setMp(pl.nPoint.mpMax)` | **Xóa dòng `1531`** (chỉ release CD, không hồi đầy MP!) | `src/services/Service.java:1531` |
| `MASENKO` + `Nail 5p` + `I9` | Double-dip (`543.25%`) + CD `175ms` | Chuyển `I9` sang `percentDameIntrinsic`, `Nail 5p` chỉ nhân **1 lần** (`160%×1.80=288%`); sàn CD `>= 380ms` | `src/player/NPoint.java:1479-1486`, `src/services/SkillService.java:1169-1180` |
| `Nail 2p` | `tlDameCrit.add(10)` (DEAD) | Thêm `this.tlSDCM += 10;` | `src/player/NPoint.java:1136` |
| `Kaio 4p/5p` (`Kaioken`) | KI `27,000` phẳng; gate HP `10%` | Giảm KI `4p: -30% (18.9K)`, `5p: -50% (13.5K)`; sửa `canUseSkillWithMana()` kiểm `5%/3%` HP tương ứng | `src/services/SkillService.java:401-404,1049-1055` |
| `Gohan 5p` | `tileDrop *= 1.50` (+50%) | Chỉnh `tileDrop *= 2.50` (+150%) **hoặc** sửa mô tả `opt 234` về `+50%` (khuyến nghị `2.00` để bảo toàn kinh tế SKH) | `src/mob/Mob.java:874,924` |
| `Pikkoro Daimao 5p` | `dameAttack *= 4` (+300%) | Hạ về **`dameAttack *= 2`** (+100% đúng `opt 144`) + **cho phép `MobMe` last-hit quái** | `src/player/NPoint.java:1546`, `src/mob/MobMe.java:57` |
| `SUPER_KAME` (24) & `LIEN_HOAN_CHUONG` (25) | Thiếu `case` → `100%` base | Thêm `case` dùng `skillSelect.damage / 4` (vì beam đánh nhiều tick trong `2s`!) | `src/player/NPoint.java:1550` |
| `MA_PHONG_BA` (26) | `2%` tự sát (`1/50`) | **Xóa logic tự sát**; sửa `MobEffectSkill.java:43` đọc `this.typeBinh` | `src/services/SkillService.java:159`, `src/mob/MobEffectSkill.java:43` |
| `KAMEJOKO` L7 (`skill_template`) | CD `5,000ms` (quá dài) | Giảm nhẹ CD `5,000ms → 3,200ms` để `Songoku 5p` cạnh tranh sòng phẳng farm `800K/2.5M` | `sql/nro_dev_latest.sql:1269` |
| `HUYT_SAO` | Trừ `10% hpMax` Namek cùng cờ | Bỏ penalty trừ máu đồng đội Namek | `src/services/SkillService.java:685` |
| `TU_SAT` loop | Ghi đè `dame` trong vòng lặp | Dùng biến cục bộ `long dmgTarget = dame;` mỗi vòng lặp | `src/services/SkillService.java:771` |
| `tlSexyDame` & `worldcup 2p` | Double-apply; stale `this.mpMax` | Xóa dòng trùng `1231`; đổi `this.mpMax → mpMax` ở dòng `968` | `src/player/NPoint.java:968,1231` |
| `DarkKingFu` | Không có `MAX_RAW_DAMAGE` | Thêm `MAX_RAW_DAMAGE = 6_000_000L` (khớp `Tower F100`) để `THD 5p` giữ đúng vị thế endgame | `src/boss/cay_vu_tru/DarkKingFu.java` |

### 7.2 Quy tắc cân bằng PvP (áp dụng cho `map 113` & `map 186–188` — **không ảnh hưởng PvE**)

1. **Giữ nguyên 3 khóa Siêu Hạng 2.0 (Spec 01):** `50%` crit-dmg cap từ `THD`, `25% hpMax` single-hit cap, `eatPea` `10s` CD / tối đa `3` đậu.
2. **Bổ sung CC Diminishing Returns (DR):** Khi một player chịu hiệu ứng cứng (`Stun TDHS`, `Blind DCTT`, `Sleep Thôi Miên`, `Hold Trói`) lần thứ 2 trong `15s`, thời lượng giảm **`50%`**, lần 3 **miễn nhiễm `5s`**. Riêng `Thiên Xin Hăng 5p` trong PvP tối đa `×1.25` (không `×2` thành `18s`!).
3. **Bổ sung `DCTT` PvP adjustment:** Trên `map 113 / 186–188`, `DCTT` vẫn choáng `2.0s–2.5s` và crit đòn bản thân, **không** kích hoạt `isCritTele` sang đòn Kamejoko kế tiếp lên cùng mục tiêu bị choáng.
4. **Hồi `30% mpMax` cho `Makankosappo` trong PvP:** Cho phép Namek giữ vai trò phá Khiên (`piercing`) mà không bị chết lửng sau 1 phát bắn.

---

## 8. Lộ Trình Rollout An Toàn & Checklist Kiểm Thử

| Pha | Hạng mục triển khai | Client Build? | Rủi ro | Tiêu chí PASS |
|---|---|---|---|---|
| **Wave A (Hotfix P0)** | Xóa `Service.java:1531` MP refill; deduplicate SQL `intrinsic` (giữ 26 dòng + `ADD PRIMARY KEY (id)`); sửa `IntrinsicService` lọc `id > 0`; sửa thứ tự gán `intrinsic` ở `NPoint.java:1422`; sửa `tlSexyDame` & `worldcup` | **Không** | Thấp | `0%` dead roll `id=0`; `INTRINSIC_TD/NM/XD` đúng `10/11/10` dòng; KI không tự hồi full sau CD |
| **Wave B (Class & SKH)** | Fix `MASENKO` double-dip + sàn CD `380ms`; fix `Nail 2p` `tlSDCM += 10`; fix `Kaio 4p/5p` KI & HP gate; fix `SUPER_KAME/LIEN_HOAN_CHUONG` case; xóa tự sát `MA_PHONG_BA`; fix `TU_SAT` loop & `HUYT_SAO` đồng đội; `Pikkoro 5p` `×2` + `MobMe` last-hit; `Gohan 5p` quyết định `×2.0` hay sửa text | **Không** | Trung bình (thông báo trước cho player Nail/Pikkoro) | Sim Boss `DarkKingFu`: chênh lệch 3 tộc `<= 25%`; không có lỗi 1-shot ngoài ý muốn |
| **Wave C (PvP 2.0 & Overhaul)** | Áp dụng CC DR trên `map 113 / 186–188` (gating bởi `FEATURE_SEASONAL_PVP`); triển khai `Intrinsic` 3 Tier + `I23` `tlGold` + `I3` giảm KI + `I26/I27`; chạy bù `Kamejoko` CD `3.2s` | **Không** (trừ khi thêm icon mới cho `I26/I27` → dùng icon sẵn `569/5222`) | Trung bình | PvP 1v1 Siêu Hạng 2.0: **mọi ô ma trận 3×3 nằm trong `42%–58%`**, `one-shot% = 0.0%` |

### Ghi chú Migration SQL `intrinsic` (mẫu idempotent, không tự chạy)
```sql
-- Backup trước khi deduplicate
CREATE TABLE IF NOT EXISTS `intrinsic_backup_20261225` AS SELECT * FROM `intrinsic`;

-- Giữ 1 dòng duy nhất cho mỗi id (0..25) và thêm PRIMARY KEY
CREATE TABLE `intrinsic_dedup` LIKE `intrinsic`;
INSERT INTO `intrinsic_dedup`
SELECT id, MIN(name), MIN(param_from_1), MAX(param_to_1), MIN(param_from_2), MAX(param_to_2), MIN(icon), MIN(gender)
FROM `intrinsic`
GROUP BY id
ORDER BY id;
TRUNCATE TABLE `intrinsic`;
INSERT INTO `intrinsic` SELECT * FROM `intrinsic_dedup`;
DROP TABLE `intrinsic_dedup`;
ALTER TABLE `intrinsic` ADD PRIMARY KEY (`id`);
```

### Checklist kiểm thử khói (Smoke Test) sau khi áp patch
- [ ] Quay Nội tại `100` lần trên acc test: `0` lần ra `id=0`, `showAllIntrinsic()` hiển thị đúng `10/11/10` mục (không nhân bản 8×).
- [ ] Namek mặc `Nail 5p` spam `Masenko` khi MP còn `20%`: MP **giảm dần đúng**, không nhảy lên `100%` mỗi `0.35s`; dmg không double-dip.
- [ ] Namek mặc `Nail 2p`: chỉ số `tlSDCM` tăng thực tế `+10%`.
- [ ] Trái Đất mặc `Kaio 5p` ở HP `5%`: vẫn thi triển được `Kaioken`, KI hao đúng `13,500`.
- [ ] Namek cast `Ma Phong Ba` `200` lần: `0` lần tự chết; `Super Kamejoko` & `Cađíc Liên Hoàn Chưởng` gây đúng dmg scale theo `skillSelect.damage`.
- [ ] Xayda dùng `Huýt Sáo` cạnh Namek cùng cờ: HP Namek **không** bị trừ `10%`.
- [ ] Xayda dùng `Tự Sát` giữa 2 Boss/2 player: cả 2 mục tiêu nhận sát thương nhất quán (không bị giảm một nửa ở mục tiêu 2).
- [ ] Siêu Hạng 2.0 (`map 113`): đòn đánh bị chặn ở `25% hpMax`, `TDHS` lần 2 trong `15s` bị giảm `50%` thời lượng, `eatPea` khóa `10s`/tối đa `3` đậu.

---

*Dữ liệu gốc JSON (`sim_class_balance.json`) và mã mô phỏng (`sim_class_balance.py`, `SEED = 20261225`) được lưu tại thư mục scratch phiên làm việc; không sửa đổi bất kỳ file sản phẩm nào trong `src/`, `web/`, `sql/`, `scripts/`, `data/`, `Client/`, `IconNew/`.*
