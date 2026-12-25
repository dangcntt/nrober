# 22 — Bộ Nội Dung In-Game, Cốt Truyện, Hội Thoại & Văn Bản Sự Kiện Chuẩn Sản Xuất (Vietnamese Copy & Lore Pack)

> **Trạng thái:** Sẵn sàng sao chép triển khai (**Zero-Rebuild 100%** — dán trực tiếp vào chuỗi Java, `BossData.chat*`, `task_main_template`, `task_sub_template`, `item_template`, `web/` banners & `OpsAlertNotifier.java`).
> **Giọng văn chuẩn:** Tôn trọng, hoài niệm tinh thần *Ngọc Rồng / Dragon Ball*, ngắn gọn vừa khung thoại điện thoại & J2ME, **0 từ tục tĩu/NSFW, 0 quảng cáo máy chủ cũ, 0 nội dung giữ chỗ phản cảm** (thay thế hoàn toàn các câu lỗi cũ tại `TaskService.java:904,1078,1096-1149`, `OngGohan.java:34-43`, `Bot.java:268-270`, `BotPemQuai.java:34-36`, `NewBot.java:18`).
> **Tài liệu nguồn đối chiếu:** [`01_ENDGAME_CLAN_TOWER_PVP_SPEC.md`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) · [`04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) · [`07_EVENT_ENGINE_2_AND_6MONTH_CALENDAR.md`](07_EVENT_ENGINE_2_AND_6MONTH_CALENDAR.md) · [`12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md`](12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md) · [`16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md`](16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md) · [`17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md`](17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md).
> **Ràng buộc cột MySQL (đã kiểm chứng trên `sql/nro_dev_latest.sql`):** `item_template.NAME <= 55` ký tự (trần DB `255`), `item_template.description <= 75` ký tự (trần cứng DB `varchar(75)`), `task_main_template.NAME/detail <= 255` ký tự. **Mã hóa:** UTF-8 không BOM.

---

## Mục Lục
1. [Tháp Vô Tận 100 Tầng (`-970..-979`) & Biến Số Tuần](#1-tháp-vô-tận-100-tầng--970-979--biến-số-tuần)
2. [7 Boss Bang Hội Hàng Tuần (`-980..-986`) & Bang Chiến 3 Lãnh Địa (`186–188`, `-987`)](#2-7-boss-bang-hội-hàng-tuần--980-986--bang-chiến-3-lãnh-địa-186188--987)
3. [Smart Bots — Kho Chat Tiếng Việt Tự Nhiên (64 Câu) & Kho Tên](#3-smart-bots--kho-chat-tiếng-việt-tự-nhiên-64-câu--kho-tên)
4. [Tân Thủ 7 Ngày, Hệ Thống Sư Đồ & Hội Thoại Sạch Chính Tuyến `36–45`](#4-tân-thủ-7-ngày-hệ-thống-sư-đồ--hội-thoại-sạch-chính-tuyến-3645)
5. [Battle Pass Mùa 1 ("Vô Cực Hủy Diệt"), VIP Đạo Đức, GiftCode & Mẫu Cảnh Báo Discord/Telegram](#5-battle-pass-mùa-1-vô-cực-hủy-diệt-vip-đạo-đức-giftcode--mẫu-cảnh-báo-discordtelegram)
6. [Tên, Mô Tả (`<=75` Ký Tự) & Tooltip Vật Phẩm Dự Phòng (`1901–1929`, `1964–1989`)](#6-tên-mô-tả-75-ký-tự--tooltip-vật-phẩm-dự-phòng-19011929-19641989)

---

## 1. Tháp Vô Tận 100 Tầng (`-970..-979`) & Biến Số Tuần

### 1.1 Quy ước biến động trong chuỗi
- `|1|`, `|2|`, `|3|` = định dạng thoại gốc `BossData.chatS` / `chatM` / `chatE` của NRO.
- `%s` = tên người chơi / tổ đội, `%d` = số tầng / giây còn lại.
- Đặc biệt tại **`shieldBreakTHD`**: câu thoại riêng khi **đòn phá khiên hoặc đòn xuyên khiên đến từ người mặc đủ 5 món `Set Thần Hủy Diệt` (`option 251–254`, `Boss.hasFullThanHuyDiet`)**.

### 1.2 Banner Biến Số Tầng Xoay Vòng Theo Tuần (`modId 1..5`)

| `modId` | Tên Modifier | Banner HUD / `ItemTimeService.sendTextTime` (`<= 42` ký tự) | Dòng giải thích NPC Whis / Thông báo đầu tầng |
|---:|---|---|---|
| `1` | **Bão Từ** | `Biến số: Bão Từ (Né vùng sét mỗi 8s)` | `[Bão Từ] Sấm sét đánh xuống mỗi 8 giây. Hãy di chuyển khỏi vùng phát sáng để tránh mất 15% HP!` |
| `2` | **Hút Máu** | `Biến số: Hút Máu (Đừng đứng yên >3s)` | `[Hút Máu] Thủ lĩnh hút sinh lực nếu mục tiêu đứng yên quá 3 giây. Giữ nhịp di chuyển liên tục!` |
| `3` | **Vỏ Giáp Kim Cương** | `Biến số: Giáp Kim Cương (-30% đòn thường)` | `[Vỏ Giáp Kim Cương] Đòn không chí mạng bị giảm 30% sát thương. Ưu tiên trang bị tăng Chí mạng!` |
| `4` | **Hắc Hóa** | `Biến số: Hắc Hóa (Địch +15% né đòn)` | `[Hắc Hóa] Kẻ địch phủ màn sương tối, tăng 15% né tránh. Bộ 4 món Thần Hủy Diệt có thể khắc chế!` |
| `5` | **Chạy Đua** | `Biến số: Chạy Đua (-25% giờ, +50% mảnh)` | `[Chạy Đua] Thời gian giảm còn 135s (Boss 180s). Vượt tầng nhận thêm 50% Mảnh phần thưởng!` |

### 1.3 Thông Báo Hệ Thống Chung Của Tháp Vô Tận (`EndlessTowerService.java`)

```java
// Dán trực tiếp vào hằng số chuỗi của EndlessTowerService.java
public static final String MSG_FLOOR_START =
    "Tầng %d/%d bắt đầu! Thời gian: %ds. Hãy tập trung vượt qua thử thách!";
public static final String MSG_BOSS_FLOOR_START =
    "Tầng Boss %d/%d — %s xuất hiện! Giới hạn thời gian: %ds.";
public static final String MSG_SHIELD_ACTIVE =
    "%s đã kích hoạt Khiên Năng Lượng (%d đòn)! Hãy dồn đòn phá vỡ lá chắn!";
public static final String MSG_SHIELD_BREAK_NORMAL =
    "Khiên của %s đã vỡ! Cơ hội dồn sát thương trong %d giây!";
public static final String MSG_SHIELD_BREAK_THD =
    "[Set Thần Hủy Diệt 5p] %s xé toạc khiên của %s! Sát thương khuếch đại trong %d giây!";
public static final String MSG_ENRAGE =
    "%s nổi cuồng nộ! Thời gian đã hết, sức mạnh địch tăng vọt!";
public static final String MSG_CLEAR_NEW_RECORD =
    "Chúc mừng! Bạn lập kỷ lục mới Tầng %d (%s). Hãy tiếp tục chinh phục đỉnh cao!";
public static final String MSG_CHECKPOINT_SKIP =
    "Kích hoạt Mốc Khởi Đầu: Nhảy thẳng tới Tầng %d và nhận bù thưởng các tầng trước!";
public static final String MSG_PARTY_BOT_NOTE =
    "Tổ đội có Đồng đội AI: phần thưởng Xu/Mảnh giảm 15% và không tính vào BXH Tổ đội.";
public static final String MSG_FAIL_TIMEOUT =
    "Hết giờ ở Tầng %d! Hãy nâng cấp trang bị hoặc rủ thêm đồng đội cùng thử lại.";
```

### 1.4 Hội Thoại 10 Boss Tháp Vô Tận (`-970` .. `-979`, Tầng F10 – F100)

| Tầng | `BossID` | Tên Boss | `intro` (`chatS`) | `phaseChange` (Chuyển pha / AoE / Add) | `shieldOn` (Bật khiên) | `shieldBreak` (Thường / **`THD 5p`**) | `enrage` (Cuồng nộ) | `death` (`chatE`) |
|---:|---:|---|---|---|---|---|---|---|
| **F10** | `-970` | **Thủ Vệ Sói Hoang** | `"|1|Dám đặt chân lên tầng 10 của Tháp? Thử xem nanh vuốt của ngươi cứng cỡ nào!"` | `"|2|Grrr! Vùng đất dưới chân ngươi sắp nứt vỡ, né nhanh đi!"` | *(Không khiên)* | *(Không khiên)* | `"|2|Trăng tròn lên rồi, ta sẽ không nương tay nữa!"` | `"|1|Khá lắm, chiến binh... Tầng trên sẽ không dễ dàng đâu."` |
| **F20** | `-971` | **Độc Nhân Hộ Điện** | `"|1|Mùi kẻ mới tới thật nồng! Ở tầng 20 này, không khí đều nhuốm độc khí của ta."` | `"|2|Lũ tiểu yêu, ra đây vây kín kẻ xâm nhập!"` | *(Không khiên)* | *(Không khiên)* | `"|2|Dòng điện quá tải! Không ai thoát khỏi cơn thịnh nộ này!"` | `"|1|Hừ... Không khí lại trở nên trong lành rồi sao..."` |
| **F30** | `-972` | **Thỏ Tướng Bóng Đêm** | `"|1|Đứng yên nào! Để ta thử xem tốc độ của ngươi có nhanh bằng ánh trăng không."` | `"|2|Cẩn thận TRÁI - PHẢI! Bóng tối đang khóa chặt vị trí của ngươi!"` | *(Không khiên)* | *(Không khiên)* | `"|2|Trò đùa kết thúc rồi, nhận lấy đòn dứt điểm!"` | `"|1|Bị bắt kịp rồi... Ngươi xứng đáng đi tiếp tầng 40."` |
| **F40** | `-973` | **Bui Bui Thiết Giáp** | `"|1|Trọng lực nặng như núi ở tầng 40 là mồ chôn của biết bao kẻ kiêu ngạo!"` | `"|2|Lớp giáp thép bật chế độ phản chấn! Đánh mạnh là tự làm đau mình đấy!"` | *(Không khiên)* | *(Không khiên)* | `"|2|Trọng lực cực đại! Ta sẽ nghiền nát cả sàn đấu!"` | `"|1|Lớp giáp của ta... lại bị xuyên thủng bởi một chiến binh như ngươi..."` |
| **F50** | `-974` | **Bạch Hổ Săn Mồi** | `"|1|Chúc mừng vượt nửa chặng Tháp! Từ tầng 50, kẻ thiếu bản lĩnh sẽ phải quay đầu."` | `"|2|Thằn lằn bay, bao vây bầu trời! Không cho chúng một khe hở!"` | `"|2|Khiên Năng Lượng 15 tầng đã mở! Đòn thường chẳng thể làm ta sứt mẻ!"` | Thường: `"|2|Khoan đã... lớp khiên tan rồi sao?"`<br>**`THD 5p`**: `"|2|Khí tức Hủy Diệt!? Năm món ấy thật sự xé rách khiên của ta!"` | `"|2|Thời khắc săn mồi đã điểm! Hãy tan biến đi!"` | `"|1|Thật đáng nể... Đỉnh tháp đang chờ người xứng đáng."` |
| **F60** | `-975` | **Hàn Đế Tầng Sáu** | `"|1|Nghe thấy tiếng băng nứt chứ? Tầng 60 này đóng băng cả thời gian lẫn hy vọng."` | `"|2|Bão Băng song hướng giáng xuống! Chọn sai vị trí là đông cứng ngay!"` | `"|2|Kết giới Hàn Băng 20 lớp! Phá được nó trước khi tay ngươi tê cóng đi!"` | Thường: `"|2|Mùa đông của ta... vừa bị phá vỡ..."`<br>**`THD 5p`**: `"|2|Sức nóng Thần Hủy Diệt! Băng vĩnh cửu cũng phải tan chảy!"` | `"|2|Độ không tuyệt đối! Mọi chuyển động đều vô nghĩa!"` | `"|1|Lửa chiến ý trong ngươi... thật ấm hơn ta tưởng."` |
| **F70** | `-976` | **Ma Thần Quỷ Giới** | `"|1|Vào đến tầng 70 nghĩa là ngươi đã chạm ngưỡng của Quỷ Giới. Chuẩn bị tinh thần đi!"` | `"|2|Quỷ bay xuất trận! Khi chúng còn sống, sát thương của ngươi chỉ như gãi ngứa!"` | `"|2|Ấn Quỷ Giới 25 lớp dựng lên! Hỡi kẻ phàm, thử vượt qua giới hạn đi!"` | Thường: `"|2|Không thể nào... ấn chú nứt vỡ hết rồi!"`<br>**`THD 5p`**: `"|2|Hakai! Luồng lực từ bộ 5 món Thần Hủy Diệt đã nghiền nát Ấn Quỷ Giới!"` | `"|2|Ma khí bùng phát toàn lực! Chịu đựng nổi không?"` | `"|1|Hậu duệ của chiến binh vũ trụ... quỷ giới ghi nhớ tên ngươi."` |
| **F80** | `-977` | **Tà Thần Hỗn Nguyên** | `"|1|Hoàn hảo hơn cả Cell năm xưa... Ta là hợp thể tối thượng trấn giữ tầng 80!"` | `"|2|Chuyển thế! Bây giờ ta là ảo ảnh — đòn đánh thường sẽ lạc vào hư không!"` | `"|2|Lá chắn Hỗn Nguyên khóa chặt sinh mệnh! Vượt qua được hai lần ta mới chịu phục!"` | Thường: `"|2|Cấu trúc năng lượng bị đứt gãy... Ta cần tái tạo!"`<br>**`THD 5p`**: `"|2|Không! Uy áp Thần Hủy Diệt 5 món bỏ qua cả né lẫn xuyên thẳng lõi khiên!"` | `"|2|Lõi năng lượng mất kiểm soát! Toàn bộ tầng 80 sẽ sụp đổ!"` | `"|1|Đúng là kỳ tích... chỉ còn hai cửa ải nữa thôi."` |
| **F90** | `-978` | **Vua Bóng Tối Thời Không** | `"|1|Ta đã quan sát ngươi từ khe nứt thời không. Giờ đến lúc kiểm chứng định mệnh!"` | `"|2|Khe nứt mở ra giữa sàn đấu! Jinai, khóa chặt dòng thời gian của chúng!"` | `"|2|Bức tường Thời Không 30 tầng! Chỉ kẻ đủ bền bỉ mới chạm được tới ta!"` | Thường: `"|2|Dòng thời gian lệch nhịp rồi... Tấn công ngay nếu ngươi đủ nhanh!"`<br>**`THD 5p`**: `"|2|Thứ quyền năng vượt trên thời không... Đúng là Set Thần Hủy Diệt trọn bộ!"` | `"|2|Không gian sụp đổ! Ta sẽ kéo ngươi vào bóng tối vĩnh hằng!"` | `"|1|Định mệnh đã nghiêng về phía ngươi. Bước lên tầng 100 đi, chiến binh!"` |
| **F100** | `-979` | **Đế Vương Vô Cực** | `"|1|Ngươi đã đứng trên đỉnh Tháp Vô Tận! Ta — Đế Vương Vô Cực — sẽ ban cho ngươi trận chiến xứng tầm huyền thoại!"` | `"|2|Bản Năng đổi thế! Kẻ chậm chân sẽ bị Thiên Phạt thiêu rụi ở giữa đấu trường!"` | `"|2|Kết Giới Vô Cực 35 lớp! Bù nhìn ma quái, hãy truyền sinh lực cho ta!"` | Thường: `"|2|Thú vị đấy... Có người thật sự xuyên thủng được Kết Giới Vô Cực!"`<br>**`THD 5p`**: `"|2|Chấn động cả Vũ Trụ! Ý chí của 5 món Thần Hủy Diệt đã bẻ gãy Vô Cực! Đánh hết sức đi!"` | `"|2|Vượt quá giới hạn rồi! Mọi đòn đánh đều mang sức mạnh hủy diệt!"` | `"|1|Huy hoàng lắm, nhà vô địch! Tên tuổi ngươi sẽ khắc mãi trên đỉnh Tháp Vô Tận!"` |

---

## 2. 7 Boss Bang Hội Hàng Tuần (`-980..-986`) & Bang Chiến 3 Lãnh Địa (`186–188`, `-987`)

### 2.1 Thông Báo Xuất Hiện, Chuyển Thanh Máu (Multi-Bar) & Chiến Thắng Chung (`GuildBossService.java`)

```java
// Broadcast kênh Bang Hội (chỉ gửi cho thành viên thuộc bang đang mở instance)
public static final String GUILD_BOSS_SPAWN =
    "[BOSS BANG HỘI] %s (Giai đoạn %d/7 — Tổng %s HP) đã thức tỉnh! Mỗi thành viên có 2 lượt/ngày (120s/lượt).";
public static final String GUILD_BOSS_BAR_SHIFT =
    "[%s] Thanh máu đã vỡ! Còn lại %d/%d thanh — Boss kích hoạt Khiên 25 đòn, anh em dồn lực ngay!";
public static final String GUILD_BOSS_SHIELD_THD =
    "[Set Thần Hủy Diệt 5p] %s giúp cả bang xuyên phá khiên %s nhanh gấp đôi!";
public static final String GUILD_BOSS_STAGE_CLEAR =
    "CHÚC MỪNG BANG [%s]! Đã hạ gục %s (Giai đoạn %d/7)! Giai đoạn kế tiếp sẵn sàng mở khóa.";
public static final String GUILD_BOSS_ALL_CLEAR =
    "[VINH DANH TOÀN SERVER] Bang [%s] đã chinh phục toàn bộ 7 Boss Bang Hội tuần này! Xin chúc mừng!";
public static final String GUILD_BOSS_TURN_END =
    "Hết lượt 120s! Bạn đã gây %s sát thương cho %s. Ghi nhận vào BXH đóng góp Bang.";
public static final String GUILD_BOSS_MIN_CONTRIB =
    "Cần đóng góp tối thiểu 1%% tổng sát thương bang hoặc 50M sát thương (vào bang >= 2 ngày) để mở rương tuần.";
```

### 2.2 Hội Thoại 7 Boss Bang Hội (`-980` .. `-986`)

| Stage | `BossID` | Tên Boss (Tổng HP) | Spawn / Intro (`chatS`) | Chuyển Bar (`Multi-Bar Shift`) | Chiến Bại (`death`) |
|---:|---:|---|---|---|---|
| **1** | `-980` | **Vua Bạch Tuộc Biển Sâu** (`1.0B`) | `"|1|Cả bang các ngươi hợp lực cũng chẳng đủ làm rúng động đại dương của ta!"` | `"|2|Sóng thần trỗi dậy! Đàn bạch tuộc, nhấn chìm chúng đi!"` | `"|1|Thủy triều rút rồi... Bang của các ngươi phối hợp ăn ý lắm."` |
| **2** | `-981` | **Sơn Vương Thần Thú** (`2.0B`) | `"|1|Từ đỉnh núi thiêng, ta xuống khảo nghiệm sức mạnh đoàn kết của bang các ngươi!"` | `"|2|Thanh máu thứ nhất tan rồi? Voi Chín Ngà, Gà Chín Cựa, Ngựa Chín Hồng Mao — xuất trận!"` | `"|1|Đáng khen cho tinh thần đồng đội. Ta trao phần thưởng của núi rừng cho bang!"` |
| **3** | `-982` | **Gấu Tướng Thiết Pháo** (`3.0B`) | `"|1|Pháo đài thép này đã đứng vững trăm năm. Một bang nhỏ như các ngươi định làm gì?"` | `"|2|Khởi động giáp phản chấn và đội cướp! Chuẩn bị đón cơn mưa thép!"` | `"|1|Thành lũy thất thủ... Các ngươi đáng gờm hơn ta tưởng."` |
| **4** | `-983` | **Thánh Thành Cổ Hắc Ám** (`4.5B`) | `"|1|Bóng tối của Thành Cổ sẽ nuốt chửng mọi kẻ yếu lòng dám bước vào đây!"` | `"|2|Thanh máu vỡ — Tà ảnh tái sinh! Tránh đường chém ngang hoặc tan xác!"` | `"|1|Ánh sáng đã xuyên qua Thành Cổ... hãy giữ lấy ngọn lửa ấy cho trận sau."` |
| **5** | `-984` | **Bạo Chúa Hoàng Kim** (`6.0B`) | `"|1|Ho-ho-ho! Thật vinh dự khi cả một bang hội phải quỳ trước ánh hào quang Hoàng Kim của ta!"` | `"|2|Nào, Piano! Tấu khúc hủy diệt và phóng đôi Tia Tử Thần đi!"` | `"|1|Không thể nào... ta lại gục trước lũ sâu kiến đông đúc này sao..."` |
| **6** | `-985` | **Hợp Thể Bóng Đêm** (`10.5B`) | `"|1|Sáu tầng năng lượng cuộn chảy trong cơ thể ta! Nếu tách rời, các ngươi không trụ nổi một giây!"` | `"|2|Đổi thế! Nào hãy thử đánh trúng ta khi lớp sương né tránh phủ kín sàn đấu!"` | `"|1|Quả nhiên... đoàn kết là sức mạnh không chỉ số nào đo đếm được."` |
| **7** | `-986` | **Đại Ma Đế Hủy Diệt** (`20.0B`) | `"|1|Mười thanh sinh mệnh, uy quyền ngang Thần Hủy Diệt! Đem toàn bộ tinh anh của bang ra đây đi!"` | `"|2|Một thanh sụp đổ chỉ khiến ta mạnh hơn! Mười lần thử thách — trụ vững được không hỡi bang hội?"` | `"|1|Kỳ tích thực sự đã xảy ra! Danh hiệu Quán Quân Bang Hội hoàn toàn thuộc về các ngươi!"` |

### 2.3 Bang Chiến Liên Kênh (`186–188`) & Boss Hộ Vệ Lãnh Địa (`-987`)

| Tình huống | Thông báo broadcast (`ClanWarService.java`) |
|---|---|
| **Nhắc trước 15 phút (21:00)** | `[BANG CHIẾN] Còn 15 phút nữa (21:15) sẽ khai mở 3 Lãnh Địa (Trái Đất 186 / Namếc 187 / Xayda 188)! Bang hội chuẩn bị lực lượng!` |
| **Khai chiến (21:15)** | `[BANG CHIẾN BẮT ĐẦU] Cổng Liên Kênh đã mở! Chiếm giữ Tế Đàn (+10 điểm/5s), hạ địch (+5 điểm) và săn Hộ Vệ (-987) để làm chủ Lãnh Địa!` |
| **Chiếm / Đổi chủ Tế Đàn** | `[%s] Bang [%s] đã chiếm giữ Tế Đàn! Điểm lãnh địa đang tăng liên tục!` |
| **Hộ Vệ Lãnh Địa (`-987`) xuất hiện** | `[HỘ VỆ %s] Thần Hộ Vệ Lãnh Địa đã giáng lâm! Bang gây sát thương cao nhất (+60) & đòn kết liễu (+40) sẽ bứt phá điểm số!` |
| **`-987` Boss intro / death** | Intro: `"|1|Kẻ nào dám khuấy động mảnh đất thiêng của Lãnh Địa? Ta sẽ quét sạch toàn bộ!"` · Death: `"|1|Khá lắm... Bang hội mạnh nhất hãy giữ vững cờ hiệu trong 7 ngày tới!"` |
| **Chặn farm PK cùng cặp / IP** | `[BANG CHIẾN] Chưa thể cộng điểm PK từ đối thủ này (đang hồi chiêu 30s hoặc đã đạt giới hạn trận).` |
| **Kết thúc — Bang thắng (22:00)** | `[CHỦ NHÂN %s] Bang [%s] xuất sắc đăng quang với %d điểm! Nhận buff toàn bang +5%% TNSM, +5%% Vàng rơi & thuế lãnh địa trong 7 ngày!` |
| **Kết thúc — Phòng thủ thất bại** | `[%s] Bang [%s] đã đánh mất quyền kiểm soát vào tay [%s]. Hẹn tái đấu vào trận tiếp theo!` |
| **Thưởng thuế Bang Chủ** | `[QUỸ BANG] Đã cộng %s vàng thuế lãnh địa ngày hôm nay vào kho quỹ Bang [%s].` |

---

## 3. Smart Bots — Kho Chat Tiếng Việt Tự Nhiên (64 Câu) & Kho Tên

> **Quy tắc vận hành (`17_`):** `FEATURE_SMART_BOTS = false` mặc định. Chu kỳ chat **`45–120s` / bot**, giới hạn **`<= 1` bóng chat / zone / `15s`**, **TUYỆT ĐỐI KHÔNG dùng `ChatGlobalService`**. Toàn bộ câu dưới đây **0 từ tục, 0 nhắc tên máy chủ/tác giả cũ**.

### 3.1 Nhóm A — Hub / Làng / Siêu Thị (16 câu)
```java
public static final String[] CHAT_HUB = {
    "Lâu rồi mới ghé lại làng cũ, nhạc nền nghe hoài niệm ghê.",
    "Anh em nay đông vui quá, đi đâu cũng gặp người quen.",
    "Đậu thần vừa chín rồi, tranh thủ thu hoạch trước khi đi đánh quái.",
    "Mạng tối nay mượt ghê, bay qua lại giữa các map không khựng chút nào.",
    "Có ai vừa ghé Siêu Thị mua đồ chưa? Đang tính sắm ít bùa luyện tập.",
    "Đi làm cả ngày, tối vào bay quanh làng thư giãn xíu là hết mệt.",
    "Chúc anh em hôm nay săn đồ đỏ tay, mở rương toàn món ngon nhé!",
    "Tân thủ mới vào nhớ ghé Ông Gohan nhận Quà 7 Ngày cho nhanh lên 15 tỷ nha.",
    "Ai đang tuyển thành viên bang vui vẻ, hoạt động đều không?",
    "Vừa đổi xong cải trang mới, nhìn cũng ra dáng chiến binh lắm chứ bộ.",
    "Nhớ giữ sức khỏe, cày vừa đủ thôi anh em ơi.",
    "Tối nay 21h15 có Bang Chiến rồi, bang mình chuẩn bị tập trung sớm đi.",
    "Hôm nay cuối tuần rồi, hình như sắp có sự kiện mini x2 TNSM thì phải.",
    "Nhìn mấy anh em đứng chật Siêu Thị mà nhớ hồi xưa quá trời.",
    "Hành trang lại đầy rồi, qua rương nhà dọn bớt đồ cũ thôi.",
    "Cần tìm sư phụ tốt bụng chỉ đường lên 15 tỷ sức mạnh với ạ!"
};
```

### 3.2 Nhóm B — Farm / Up Đệ & Luyện Quái (16 câu)
```java
public static final String[] CHAT_FARM = {
    "Ai đang up đệ bên khu này không? Cho mình ké đánh chung cho vui.",
    "Quái map này hồi nhanh ghê, luyện chiêu đỡ chán hẳn.",
    "Đệ tử hôm nay chăm đánh phết, chẳng mấy chốc mà đủ sức hợp thể.",
    "Vừa chạm mốc sức mạnh mới xong, cảm giác nhẹ cả người!",
    "Hụt chiêu rồi, canh nhịp hơi lệch tí xíu.",
    "Tự động luyện tập công nhận đỡ mỏi tay thật.",
    "Mỗi ngày làm xong vài nhiệm vụ Bò Mộng cũng kiếm được khối ngọc với điểm.",
    "Ai đủ 1,5 triệu sức mạnh nhớ ghé Uron mua Bông tai Porata dùng thử nha.",
    "Hết đậu thần rồi, chạy về làng nạp đầy túi rồi quay lại chiến tiếp.",
    "Khu này vắng người quá, đổi sang khu khác xem có anh em nào không.",
    "Hôm nay cày đủ chỉ tiêu rồi, chuẩn bị về nhà nghỉ ngơi thôi.",
    "Luyện ở hành tinh này kỷ niệm ùa về thật, hồi nhỏ toàn trốn ngủ đi đánh quái.",
    "Còn thiếu chút xíu tiềm năng nữa là nâng được chiêu tiếp theo rồi!",
    "Nhớ canh bình Oxy nếu chuẩn bị sang map Vực Băng 197 nha anh em.",
    "Hôm nay đánh rơi toàn vật phẩm khóa mà cũng thấy hữu ích quá trời.",
    "Sức mạnh 15 tỷ mở cửa Vũ Trụ 6 với Địa Ngục, cố gắng thêm vài hôm nữa!"
};
```

### 3.3 Nhóm C — Boss / Săn Đồ & Trang Bị SKH (16 câu)
```java
public static final String[] CHAT_BOSS = {
    "Nghe bảo Tháp Vô Tận từ tầng 50 trở lên Boss bắt đầu bật khiên dày lắm.",
    "Đủ 5 món Set Thần Hủy Diệt phá khiên Boss sướng mắt thật sự.",
    "Ai săn Ultimate Hearts ở map 193 nhớ rủ thêm đồng đội hỗ trợ phá khiên nhé.",
    "Boss vừa đổi thế né tránh rồi, anh em chú ý màu cờ sau lưng nha!",
    "Vùng sét dưới chân sắp nổ, tản ra hai bên liền đi mọi người!",
    "Đập đồ lên cao hồi hộp như thi cuối kỳ, nhớ lót đá bảo vệ cho chắc ăn.",
    "Tích mảnh bảo hiểm SKH đổi chọn món thấy yên tâm hơn hẳn quay may rủi.",
    "Boss Bang Hội tuần này dai máu ghê, cả bang hợp sức mỗi ngày 2 lượt là ổn.",
    "Mới làm 1 trận Siêu Hạng căng thẳng thật, suýt nữa thua ở giây cuối.",
    "Ai đi Tháp nhớ để ý biến số tuần nha, gặp Chạy Đua thì hối hả chút!",
    "Nghe nói đánh tầng 100 có cả Boss đổi thế Liên Hoàn, hóng được trải nghiệm quá.",
    "Coi chừng chiêu phản đòn lúc Boss đổi thế, đừng tham dồn đòn một lúc.",
    "Thua một trận không sao, về chỉnh lại phụ kiện với nội tại là quay lại liền.",
    "Hôm nay nhân phẩm tốt ghê, rớt được đúng mảnh mình đang thiếu!",
    "Gặp Boss có triệu hồi quái phụ nhớ dọn phụ trước cho đỡ bị giảm sát thương.",
    "Có ai lập nhóm săn World Boss liên khu tối nay không cho mình một vé?"
};
```

### 3.4 Nhóm D — Party-Fill Companion (Chỉ dùng trong Instance Tháp / Phó bản, 16 câu)
```java
public static final String[] CHAT_PARTY_FILL = {
    "Sẵn sàng rồi! Bạn cứ chỉ huy, mình hỗ trợ phía sau nhé.",
    "Coi chừng vùng nổ! Nhảy sang bên an toàn đi bạn ơi!",
    "Đợi chút, mình đang hồi chiêu trị thương để tiếp máu cho đội.",
    "Khiên Boss bật rồi! Dồn đòn liên tục để mau vỡ lá chắn nào!",
    "Tuyệt vời, khiên vỡ rồi — tranh thủ tung hết tuyệt chiêu đi!",
    "Có quái phụ mới ra, để mình giữ chân chúng giúp bạn tập trung Boss.",
    "Thời gian còn không nhiều đâu, tăng tốc lên chút nhé!",
    "Nhớ giữ khoảng cách khi Boss gồng chiêu lớn ở giữa sân!",
    "Mình bật khiên chắn phía trước rồi, bạn thoải mái xả sát thương đi.",
    "Máu bạn xuống thấp rồi đấy, ăn đậu thần hoặc lùi lại chút cho an toàn!",
    "Quá đỉnh! Phối hợp nhịp nhàng thế này qua tầng gọn ơ luôn!",
    "Boss vừa đổi thế đấy, để ý đừng dồn chiêu mạnh lúc đang phản đòn.",
    "Cố lên một chút nữa thôi, thanh máu Boss gần chạm đáy rồi!",
    "Trận này hơi căng nhưng tụi mình vẫn kiểm soát được. Tiếp tục nào!",
    "Chúc mừng qua tầng nhé! Nghỉ tay tí rồi chiến tầng tiếp theo nào.",
    "Dù có thua cũng đừng nản, về nâng chút chỉ số rồi mình đồng hành lại nhé!"
};
```

### 3.5 Kho Tên Tự Nhiên Gợi Ý (`BotNamePool.java`, thay toàn bộ chuỗi ID cũ)
```java
public static final String[] NAME_PREFIX = {
    "Tieu", "Sieu", "Dai", "Be", "Anh", "Minh", "Hoang", "Khanh",
    "Thien", "Bao", "Gia", "Quang", "Nhat", "Phat", "Long", "Huy"
};
public static final String[] NAME_ROOT = {
    "Goku", "Cadic", "Picolo", "Kame", "Gohan", "Broly", "Zeno", "Whis",
    "BoHung", "Trunks", "Krilin", "Tien", "Vegeta", "Linh", "Phong", "Khai"
};
public static final String[] NAME_SUFFIX = {
    "", "98", "99", "2k", "2k4", "VN", "SG", "HN", "Pro", "MT", "Xanh", "Vang", "77", "86", "No1", "Jr"
};
```
*(Tổ hợp `16 × 16 × 16 = 4,096` tên tự nhiên, `< 4 KB` RAM, lọc trùng tên người chơi thật đang online.)*

---

## 4. Tân Thủ 7 Ngày, Hệ Thống Sư Đồ & Hội Thoại Sạch Chính Tuyến `36–45`

### 4.1 Bảng Thay Thế Toàn Bộ Chuỗi Lỗi / Giữ Chỗ Cũ (`TaskService.java`, `OngGohan.java`, DB)

| Vị trí | Lỗi cũ | Chuỗi thay thế chuẩn (copy-paste-ready) |
|---|---|---|
| `OngGohan.java:34-43` | Quảng cáo nạp ngay màn đầu | `"Chào con! Bắt đầu hành trình tại đây nhé:\n- Nhấn [GiftCode] nhận quà tân thủ.\n- Mở [Quà 7 Ngày] để tăng tốc lên 15 Tỷ SM!\n- Đạt 15 Tỷ SM sẽ mở Vũ Trụ 6 (193) & Địa Ngục (195)."` |
| `OngGohan.java:58-66` | Mô tả hỗ trợ lệch logic | `"Ta hỗ trợ hướng dẫn vượt giai đoạn khó khăn!\nHãy mở [Quà 7 Ngày], dùng Bùa Trí Tuệ hoặc bái Sư Phụ (+25% TNSM) để tiến nhanh hơn!"` |
| `OngGohan.java:75-102` | Lệch `TASK_23_3` & trừ oan 10K | `"Hoàn thành nhiệm vụ Fide cấp 3 (NV 21) sẽ được Mở Thành Viên hoàn toàn miễn phí (0 VNĐ)!"` |
| `TaskService.java:904` (`TASK_7_3`) | Thoại phản cảm cũ *(+ thiếu `break;`)* | `"Con làm tốt lắm! Ghé %8 mua Găng, Giày & Đậu thần nếu cần.\nĐừng quên mở [Quà 7 Ngày] nhận Cân đẩu vân & Bùa hỗ trợ nhé!"` |
| `TaskService.java:968` (`TASK_12_2`) | Sai số thành viên + lỗi gõ | `"Cuối cùng lão ấy cũng đồng ý rồi! Con hãy cùng bạn bè lập 1 bang hội nhé.\nĐi cùng 1 đồng bang (2 người trở lên) tính ×2 tốc độ; đi 1 mình vẫn tính ×1!"` |
| `TaskService.java:975` (`TASK_13_1`) | Sai số thành viên (`3`) | `"Tốt lắm! Con đã có đồng đội kề vai sát cánh. Hãy phối hợp cùng đồng bang (tối thiểu 2 người) hoàn thành thử thách đầu tiên nhé!"` |
| `TaskService.java:990` (`TASK_14_3`) | Sai số thành viên (`3`) | `"Giỏi lắm các con! Có vài chủng quái vật mới đổ bộ. Con có thể tự tiêu diệt (×1) hoặc lập tổ đội cùng đồng bang (×2) cho nhanh hơn!"` |
| `TaskService.java:1078` (`TASK_20_6`) | Chuỗi giữ chỗ cụt tên game | `"Tiểu đội Sát Thủ đã bị đánh bại! Hãy tiếp tục đạt 2 tỷ sức mạnh và tìm diệt Fide đại ca tại hành tinh Xayda."` |
| `TaskService.java:1096` (`TASK_22_0`) | Thoại 1 từ cộc lốc | `"Vừa nhận được tín hiệu khẩn cấp từ tương lai! Hãy tới tìm Ca Lích để nghe toàn bộ sự việc."` |
| `TaskService.java:1102` (`TASK_22_2`) | Thoại vô nghĩa cũ | `"Hành trình vượt thời gian đã mở. Hãy giữ vững tinh thần cảnh giác trước các Rô-bốt Sát Thủ!"` |
| `TaskService.java:1110` (`TASK_22_5`) | Đùa lệch tên nhân vật | `"Đã xác định được tung tích kẻ cầm đầu — hãy nhanh chóng tiêu diệt Dr.Kore để chặn đứng kế hoạch của chúng!"` |
| `TaskService.java:1134` (`TASK_24_4`) | Biểu cảm mạng thiếu nghiêm túc | `"Xuất sắc! Con đã vượt qua thử thách tưởng chừng không thể. Tiếp tục tiến bước nhé!"` |
| `TaskService.java:1149` (`TASK_25_5`) | Thoại thiếu chất Dragon Ball | `"Phong độ của con tiến bộ vượt bậc! Tương lai của các hành tinh đang đặt niềm tin nơi con."` |
| `task_main_template` `id=11` | Đoạn trích cờ bạc phản cảm | `detail = 'Rèn luyện đạt 500K sức mạnh và kết giao đồng đội. Gợi ý: ở 1,5M SM có thể mua Bông tai Porata tại Uron!'` |
| `task_main_template` `id=23` | Sai chính tả | `NAME = 'Chạm trán Xên Bọ Hung'` |
| `task_sub_template` `ducvupro=111` | Ghi nhầm `35K` | `notify = 'Nâng sức đánh gốc lên 10K (mở bảng Tiềm năng nâng Sức đánh)'` |
| `task_sub_template` `ducvupro=164` | Sai map `162` | `map = 163`, `notify = 'Hạ Dark King Fu tại Làng Plant nguyên thủy (map 163)'` |

### 4.2 Bộ Thoại & Menu 6 NPC Trọng Tâm (Zero-Rebuild)

#### A. Ông Gohan (`OngGohan` / `OngMoori` / `OngParagus` — Tân Thủ 7 Ngày)
```java
// Menu chính (ConstNpc 1036..1037)
"Quà Tân Thủ\n7 Ngày", "Nhập\nGiftCode", "Hộp Quà\n(Inbox)", "Hướng Dẫn\n15 Tỷ SM"

// Câu chào Quà Tân Thủ 7 Ngày
"Hành trình 7 Ngày mở trong 14 ngày đầu tiên! Điểm danh & hoàn thành mốc để chạm 15 Tỷ SM nhanh chóng.\nToàn bộ quà khóa giao dịch (opt 30) đảm bảo công bằng cho mọi chiến binh!"

// Thông báo từng tình huống
N7D_CLAIM_OK      = "Đã gửi quà Ngày %d (%s) vào Hộp Quà (Inbox)! Hãy kiểm tra ô trống túi đồ nhé."
N7D_ALREADY_CLAIM = "Con đã nhận phần thưởng này rồi. Hẹn gặp lại vào mốc tiếp theo!"
N7D_NEED_ONLINE   = "Con cần hoạt động thêm %d phút hôm nay để mở khóa điểm danh Ngày %d."
N7D_IP_BLOCKED    = "Tài khoản này vẫn nhận tăng tốc XP bình thường, nhưng quà tài nguyên tạm khóa do vượt giới hạn 3 tài khoản/IP/30 ngày."
N7D_GRADUATED_15B = "Chúc mừng con tốt nghiệp 15 Tỷ SM! Danh hiệu #35 [Tân Thủ Kiến Tạo] & cánh cửa Endgame đã rộng mở!"
```

#### B. Quy Lão Kame (`QuyLaoKame` / `Guru` / `Vua Vegeta` — Sư Đồ & NV 36)
```java
// Menu Sư Đồ (ConstNpc 1038..1039)
"Hệ Thống\nSư Đồ", "Nhận Đệ Tử\n(>=15B SM)", "Bái Sư\n(<1.5B SM)", "Nhiệm Vụ\nTuần Sư Đồ"

// Thoại giới thiệu Sư Đồ
"Tình thầy trò là nét đẹp của võ đạo!\n- Sư Phụ (>=15B SM, mở thành viên): nhận tối đa 3 đệ tử, tích Điểm Ân Sư & danh hiệu #36.\n- Đệ Tử (<1.5B SM): +25% TNSM khi luyện cùng khu với Sư Phụ!"

// Thoại kiểm tra chống lạm dụng
MNT_BLOCK_SELF    = "Không thể tự nhận chính mình hoặc tài khoản cùng IP/thiết bị làm đệ tử!"
MNT_SLOT_FULL     = "Sư phụ đang dẫn dắt đủ 3 đệ tử. Hãy chờ một đệ tử xuất sư trước khi nhận thêm!"
MNT_NEED_TIME     = "Quan hệ Sư Đồ cần gắn bó ít nhất 48 giờ và hoàn thành >= 2 nhiệm vụ tuần trước khi xuất sư."
MNT_GRAD_SUCCESS  = "Lễ xuất sư viên mãn! Cả thầy và trò đều nhận thưởng vào Hộp Quà. Chúc con vươn xa hơn nữa!"

// Thoại NV 36 (Mở màn Tháp Vô Tận)
TASK_36_INTRO = "Con đã đi rất xa từ ngày rời làng! Giờ đây Tháp Vô Tận 100 tầng đã mở ra. Hãy bước vào thử sức tầng 1 và tầng 10 rồi về báo tin cho ta nhé!"
TASK_36_DONE  = "Rất khá! Ngọn tháp ấy mới chỉ là bước đệm đầu tiên. Hãy tìm gặp Whis trên hành tinh Thần Hủy Diệt để khám phá những chiều không gian mới!"
```

#### C. Goku SSJ (`GokuSSJ.java` — Cổng `15B SM` & NV 40)
```java
// Nhãn menu động theo power
(power < 15_000_000_000L) ? "Vũ Trụ 6\n(Cần 15 Tỷ SM)" : "Vũ Trụ 6\n(Map 193)"
(power < 15_000_000_000L) ? "Địa Ngục\n(Cần 15 Tỷ SM)" : "Địa Ngục\n(Map 195)"

// Thông báo chặn cổng 15B SM (kèm %)
"Cần 15 Tỷ SM để vào Map 193/195! Hiện có: %s (%d%%).\nGợi ý: Bật Rookie Boost, nhận Quà 7 Ngày & bái Sư Phụ (+25%% TNSM) để tăng tốc nhé!"

// Thoại chúc mừng vượt 15B SM (phát 1 lần)
"CHÚC MỪNG ĐẠT 15 TỶ SỨC MẠNH! Bạn đã mở khóa Vũ Trụ 6 (193), Địa Ngục (195) & quyền nhận Đệ Tử Sư Đồ!"

// Thoại NV 40 (Địa Ngục Dung Nham)
TASK_40_DONE = "Hơi nóng ở Địa Ngục Dung Nham vẫn chưa hạ nhiệt! Phía đông map 195 có lối dẫn thẳng sang Lâu Đài Ma Vương (Map 196). Cẩn thận nhé!"
```

#### D. Whis (`Whis.java` — Dẫn đường Endgame, Tháp Vô Tận & NV 37–45)
```java
TASK_37_DONE = "Tiềm năng của ngươi thật đáng khen. Hiện Lõi Hủy Diệt ở Vũ Trụ 6 (Map 193) đang chấn động bất thường — hãy đến kiểm tra ngay!"
TASK_38_DONE = "Quả nhiên có kẻ đang thao túng năng lượng trọng lực tại Vũ Trụ 6. Ta e rằng Ultimate Hearts sắp lộ diện..."
TASK_39_DONE = "Đánh bại Ultimate Hearts là chiến công không nhỏ! Mảnh Set Thần Hủy Diệt ngươi cầm sẽ là chìa khóa xuyên phá những lớp khiên mạnh nhất."
TASK_41_DONE = "Kích hoạt 2 món Thần Hủy Diệt rất đúng lúc! Sắp tới ở Vực Băng (Map 197) không khí vô cùng khắc nghiệt, nhớ mang theo Bình Oxy (1898) nhé!"
TASK_42_DONE = "Cả 3 dạng của Broly Super cũng không cản nổi ngươi! Cổng phía đông Map 197 đã mở lối tới Cung Điện Tối Thượng (Map 200)."
TASK_43_DONE = "Gogeta UI-Ego biến đổi khôn lường, nhưng ngươi đã đọc vị được. Hãy cố gắng hoàn thiện 4 món Thần Hủy Diệt trước khi đối đầu Vegito!"
TASK_44_DONE = "Vegito Ultra Ego và tầng 50 Tháp Vô Tận đều đã khuất phục! Một thử thách cuối cùng đang chờ ngươi: đỉnh tầng 100 và trận tái đấu Dark King Fu!"
TASK_45_DONE = "Huyền thoại đã được viết lại! Xin nhận Rương Chọn Set Thần Hủy Diệt. Nếu muốn vươn xa hơn nữa, con đường Chuyển Sinh đang đón chờ ngươi!"
```

#### E. Bà Hạt Mít (`BaHatMit.java` — Pha Lê, Set Thần Hủy Diệt, Đá `+10` & Bảo Hiểm)
```java
"Ta giữ lửa cho mọi lò rèn trong vũ trụ này!\n- Đập trang bị cao nhớ lót Đá bảo vệ để giữ vững công sức.\n- Không may thất bại vẫn tích Mảnh Bảo Hiểm đổi lại trang bị chuẩn!"
"Bộ Set Thần Hủy Diệt (2/4/5 món) tăng mạnh Chí mạng, bỏ qua né Boss và xé đôi khiên ở Tháp 50+ cùng Boss Bang Hội!"
"Bông tai Porata là báu vật gắn kết sức mạnh chủ và đệ tử. Đủ sức mạnh nhớ nâng cấp cẩn trọng nhé!"
```

#### F. Chi Chi (`ChiChi.java` — Gia Đình, Nghỉ Ngơi & Nhắc Sự Kiện)
```java
"Dù bận giải cứu vũ trụ đến đâu, cũng nhớ ăn uống đầy đủ và nghỉ ngơi đúng giờ nhé!"
"Tối nay 21:15 có Bang Chiến Liên Kênh đó, nhớ nhắc anh em trong bang điểm danh sớm nha!"
"Thấy mình mệt mỏi thì ghé về nhà thu hoạch Đậu thần, trò chuyện cùng mọi người — chơi game là để vui mà!"
```

### 4.3 Bộ Tên & Mô Tả Sạch Cho `task_main_template` `36–46` (`NAME/detail <= 255` ký tự)

| ID | `NAME` | `detail` (`<= 255` ký tự) |
|---:|---|---|
| `36` | `Khởi Đầu Tháp Vô Tận` | `Gặp Quy Lão tìm hiểu Tháp Vô Tận, sau đó vượt Tầng 1 và Tầng 10 để chứng minh bản lĩnh!` |
| `37` | `Bậc Thềm 115 Tỷ` | `Đạt 115 tỷ sức mạnh, hạ 1.000 quái Cây Vũ Trụ, vượt Tầng 25 Tháp và tích lũy 100 Xu Danh Dự Tháp.` |
| `38` | `Lõi Hủy Diệt Vũ Trụ 6` | `Tiến vào Lõi Hủy Diệt U6 (Map 193) qua Goku SSJ hoặc Whis, dọn sạch Godzila, Lõi Đỏ và Phù Thủy Hắc Ám.` |
| `39` | `Khối Lập Phương Trọng Lực` | `Phá khiên và hạ Ultimate Hearts tại Map 193 (tính co-op >=5% dmg), thu thập 1 Mảnh Set Hủy Diệt.` |
| `40` | `Địa Ngục Dung Nham` | `Vượt qua thử thách tại Địa Ngục Dung Nham (Map 195): tiêu diệt Toppo/Janemba, Frostbite và Snowy Tangerine.` |
| `41` | `Lâu Đài Ma Vương & Hủy Diệt` | `Tiến vào Map 196, hạ Thây ma Ma Giới cùng MEZ/GOZ và kích hoạt hiệu ứng 2 món Set Thần Hủy Diệt.` |
| `42` | `Vực Băng & Biển Sâu Ma Giới` | `Mang Bình Oxy (1898) vào Map 197, hạ quái băng giá và chinh phục cả 3 dạng Broly Super.` |
| `43` | `Cung Điện Tối Thượng — Vô Cực` | `Đạt 118 tỷ sức mạnh, tiến vào Map 200 hạ Hộ Vệ Quỷ và đánh bại Gogeta UI-Ego.` |
| `44` | `Bản Ngã Tối Thượng` | `Chạm mốc 120 tỷ sức mạnh, kích hoạt 4 món Set Thần Hủy Diệt, vượt Tầng 50 Tháp và hạ Vegito Ultra Ego.` |
| `45` | `Hồi Kết Kỷ Nguyên Vũ Trụ` | `Kích hoạt 5 món Set Thần Hủy Diệt, chinh phục Tầng 100 Tháp Vô Tận và tái chiến Dark King Fu tại Map 163!` |
| `46` | `..` | `Bạn đã chinh phục đỉnh cao kỷ nguyên mới!` |

---

## 5. Battle Pass Mùa 1 ("Vô Cực Hủy Diệt"), VIP Đạo Đức, GiftCode & Mẫu Cảnh Báo Discord/Telegram

### 5.1 Battle Pass Mùa 1 — *"Vô Cực Hủy Diệt"* (30 Ngày, `FEATURE_BATTLE_PASS`)

| Vị trí hiển thị | Nội dung chuẩn (Copy-paste cho `web/ho-chieu.php` & NPC) |
|---|---|
| **Tiêu đề Hero** | `HỘ CHIẾU CHIẾN BINH — MÙA 1: VÔ CỰC HỦY DIỆT` |
| **Phụ đề** | `30 Ngày Rèn Luyện · 30 Mốc Thưởng Minh Bạch · Chơi Đều Tay Là Chạm Đỉnh Lv30` |
| **Cam kết công bằng** | `Nhánh MIỄN PHÍ mở cho 100% người chơi. Nhánh VIP (kích hoạt bằng Vé 1835 hoặc VND) tặng thêm ngoại trang, lượt quay và nguyên liệu khóa giao dịch — KHÔNG bán chỉ số vượt trần F2P.` |
| **Tóm tắt tốc độ** | `Làm điểm danh + nhiệm vụ ngày/tuần (~1.000–1.200 XP/ngày) đạt Lv30 trong 25–28 ngày, dư thời gian nghỉ ngơi.` |
| **Headline Mốc Lv10** | `Bước Chạy Vô Cực: Nhận Vé Vòng Quay Minh Bạch & Ngọc rèn luyện!` |
| **Headline Mốc Lv20** | `Giáp Chiến Thần Tốc: Cải trang mùa 7/30 ngày & nguyên liệu hiếm!` |
| **Headline Mốc Lv25** | `Ấn Ký Hủy Diệt: Rương mảnh chọn SKH & hỗ trợ nâng cấp bảo vệ!` |
| **Headline Mốc Lv30** | `Đỉnh Cao Vô Cực: Huy Hiệu Hộ Chiếu S1 (#23) & Rương Chọn SKH Hủy Diệt!` |
| **Toast lên cấp (`cmd 120 sub 5`)** | `Title`: `Hộ Chiếu Lv%d!` · `Body`: `Bạn vừa mở khóa mốc thưởng mới trên Hộ Chiếu Vô Cực Hủy Diệt!` |
| **Toast mở VIP thành công** | `Đã kích hoạt Hộ Chiếu VIP Mùa 1! Toàn bộ mốc VIP từ Lv1 đến Lv%d đã sẵn sàng nhận trong Hộp Quà.` |
| **Lỗi nhận trùng (`409`)** | `Mốc thưởng này đã được nhận rồi. Vui lòng kiểm tra Hộp Quà (Inbox) trong game nhé!` |
| **Lỗi đầy hành trang** | `Hành trang đã đầy! Quà vẫn nằm an toàn trong Hộp Quà, hãy dọn trống ô rồi mở lại.` |

### 5.2 Mốc VIP Đạo Đức (`FEATURE_VIP_MILESTONES` — `0` Thỏi Vàng `457`, Pure QoL & Cosmetic)

- **Banner chính (`web/tai-khoan.php` / `Tori-Bot`):**
  > **TRI ÂN ĐỒNG HÀNH — MỐC TÍCH LŨY TRỌN ĐỜI (`0` THỎI VÀNG `457` · KHÔNG P2W)**  
  > Mỗi mốc chỉ nhận **1 lần duy nhất**, không reset hàng tháng, không ép nạp lại. Phần thưởng tập trung **tiện ích mở túi, tự động nhặt, hào quang ngoại trang & danh hiệu** — giữ sân chơi công bằng cho anh em cày chay!

| Mốc | Ngưỡng | Câu quảng bá ngắn gọn (Web card / NPC menu) |
|---:|---:|---|
| **VIP 1** | `100.000đ` | `Khởi Hành Hào Quang — Danh hiệu #37 + Rương Hào Quang I + Mở rộng túi +10 ô. (0 TV 457)` |
| **VIP 2** | `200.000đ` | `Tiếp Sức Hành Trang — Tự động nhặt 30 ngày (QoL) + Mở rộng túi +10 ô + Vé Tháp. (0 TV 457)` |
| **VIP 3** | `500.000đ` | `Dấu Ấn Ngân Hà — Danh hiệu #38 + Rương Hào Quang II + Xu Codex & Vé Quay. (0 TV 457)` |
| **VIP 4** | `1.000.000đ` | `Tri Ân Chiến Binh — Danh hiệu #39 + 60 ngày Tự động nhặt + 3 Preset trang bị. (0 TV 457)` |
| **VIP 5** | `2.000.000đ` | `Vệ Thần Vũ Trụ — Rương Hào Quang III + Mở rộng túi chạm trần 120 ô. (0 TV 457)` |
| **VIP 6** | `5.000.000đ` | `Hào Quang Vĩnh Cửu — Danh hiệu #40 + Khung Vinh Danh Web + 90 ngày Tự động nhặt. (0 TV 457)` |

### 5.3 Mẫu Văn Bản Chiến Dịch GiftCode (`FEATURE_GIFTCODE_CAMPAIGN`)

| Chiến dịch / Mã mẫu | Thông báo phát hành (`web/` & Discord) |
|---|---|
| **Tân Thủ (`TANTHU2027`)** | `Chào mừng chiến binh mới! Nhập mã TANTHU2027 nhận gói buff 381-385, Bùa Trí Tuệ 24h, 20 Đậu thần cấp 5 và 200 Ngọc (100% khóa GD — khởi đầu lành mạnh, không lạm phát!).` |
| **Trở Về 7–13 ngày (`COMEBACK7`)** | `Lâu rồi không gặp, chiến binh! Nhập mã để nhận Hộp Trở Về (1972) kèm bùa tăng tốc để bắt nhịp nhanh cùng đồng đội.` |
| **Tái Xuất >=14 ngày (`COMEBACK14`)** | `Huyền thoại tái xuất! Quà chào mừng Hộp Huyền Thoại (1973) đã sẵn sàng — trở lại chiến trường ngay hôm nay!` |
| **Lễ Hội (`TET2027` / `8THANG3` / `HE2027`)** | `Quà tặng tri ân dịp lễ! Nhập mã tại Ông Gohan hoặc Web Portal trước %s để nhận Hộp GiftCode Chiến Dịch (1989) khóa giao dịch.` |
| **Lỗi: Hết hạn / Sai mã** | `Mã GiftCode không tồn tại hoặc đã hết hạn sử dụng. Vui lòng kiểm tra lại chính tả và thời gian chiến dịch.` |
| **Lỗi: Đã dùng / Giới hạn IP** | `Tài khoản này (hoặc IP trong chiến dịch) đã nhận mã rồi. Mỗi chiến binh chỉ được sử dụng 1 lần!` |
| **Lỗi: Chưa đủ điều kiện** | `Mã này chỉ áp dụng cho nhóm %s. Theo dõi trang sự kiện để không bỏ lỡ mã dành riêng cho bạn nhé!` |

### 5.4 Mẫu Payload Cảnh Báo Vận Hành (`OpsAlertNotifier.java` — Discord JSON & Telegram Markdown)

> **Lưu ý:** Dùng placeholder `{{VAR}}` — Java thực hiện JSON-escape an toàn (hoặc dùng `Gson` `JsonObject`) trước khi gửi. Giữ cooldown `60s` / `eventKey` theo đặc tả `04_ §5.3`.

#### A. Discord Webhook JSON Templates

**1) Boss Endgame / World Boss bị hạ & rơi đồ hiếm:**
```json
{
  "username": "NRO Ops Guard",
  "embeds": [
    {
      "title": "⚔️ [BOSS HẠ GỤC] {{BOSS_NAME}}",
      "color": 16098851,
      "description": "Chiến binh **{{PLAYER_NAME}}** vừa kết liễu **{{BOSS_NAME}}** tại **{{MAP_NAME}}** (Map `{{MAP_ID}}`).",
      "fields": [
        { "name": "Thời gian hạ", "value": "{{DURATION_TEXT}}", "inline": true },
        { "name": "Vật phẩm hiếm", "value": "{{DROP_SUMMARY}}", "inline": true },
        { "name": "Set THD 5p", "value": "{{THD_FLAG}}", "inline": true }
      ],
      "footer": { "text": "NRO LiveOps • {{TIMESTAMP_VN}}" }
    }
  ]
}
```

**2) Bắt đầu / Kết thúc Bảo trì:**
```json
{
  "username": "NRO Ops Guard",
  "embeds": [
    {
      "title": "🛠️ [BẢO TRÌ] {{MAINT_STATUS}}",
      "color": 15105570,
      "description": "{{MAINT_MESSAGE}}",
      "fields": [
        { "name": "Đếm ngược / Thời lượng", "value": "{{SECONDS}} giây", "inline": true },
        { "name": "Người thao tác", "value": "{{ACTOR}}", "inline": true }
      ],
      "footer": { "text": "PanelQuanLy • {{TIMESTAMP_VN}}" }
    }
  ]
}
```

**3) Thay đổi cờ `FEATURE_*` (Thủ công hoặc `FeatureFlagScheduler`):**
```json
{
  "username": "NRO Ops Guard",
  "embeds": [
    {
      "title": "🚩 [FEATURE FLAG] {{FLAG_KEY}} -> {{NEW_VALUE}}",
      "color": 3447003,
      "description": "Nguồn kích hoạt: **{{SOURCE}}** ({{ACTOR}}). Bài forum đồng bộ: `#{{POST_ID}}`.",
      "fields": [
        { "name": "Giá trị cũ", "value": "`{{OLD_VALUE}}`", "inline": true },
        { "name": "Giá trị mới", "value": "`{{NEW_VALUE}}`", "inline": true },
        { "name": "Phiên bản", "value": "v{{CONFIG_VERSION}}", "inline": true }
      ],
      "footer": { "text": "Event Engine 2.0 • {{TIMESTAMP_VN}}" }
    }
  ]
}
```

**4) Chặn lỗi gõ nhầm tỷ lệ rơi (`EVENT_VALIDATION_BLOCKED`):**
```json
{
  "username": "NRO Ops Guard",
  "embeds": [
    {
      "title": "🛑 [RATE-CAP BLOCKED] {{EVENT_KEY}}",
      "color": 15158332,
      "description": "`EventConfigValidator` đã **CHẶN** yêu cầu publish từ **{{ACTOR}}** do vi phạm trần an toàn kinh tế.",
      "fields": [
        { "name": "Mã lỗi", "value": "`{{ERROR_CODE}}`", "inline": true },
        { "name": "Chi tiết", "value": "{{DETAIL}}", "inline": false }
      ],
      "footer": { "text": "S2b Economy Guard • {{TIMESTAMP_VN}}" }
    }
  ]
}
```

**5) Bùng phát Web DDoS L7 / Anti-Cheat `HIGH`–`CRITICAL`:**
```json
{
  "username": "NRO Security",
  "embeds": [
    {
      "title": "🚨 [BẢO MẬT {{SEVERITY}}] {{CATEGORY}}",
      "color": 10038562,
      "description": "{{SUMMARY}}",
      "fields": [
        { "name": "Đối tượng", "value": "`{{SUBJECT}}`", "inline": true },
        { "name": "Số lần (5p)", "value": "`{{HIT_COUNT}}`", "inline": true },
        { "name": "Hành động", "value": "{{ACTION_TAKEN}}", "inline": true }
      ],
      "footer": { "text": "OpsAlertNotifier • {{TIMESTAMP_VN}}" }
    }
  ]
}
```

**6) Mở khóa Mốc Tiến Độ Sự Kiện Toàn Máy Chủ (`10/25/50/100%`):**
```json
{
  "username": "NRO LiveOps",
  "embeds": [
    {
      "title": "🎉 [MỐC SERVER {{PCT}}%] {{EVENT_TITLE}}",
      "color": 3066993,
      "description": "Toàn máy chủ đã đạt **{{CURRENT_PTS}}/{{TARGET_PTS}}** điểm, mở khóa **{{MILESTONE_TITLE}}**!",
      "footer": { "text": "Event Engine 2.0 • {{TIMESTAMP_VN}}" }
    }
  ]
}
```

#### B. Telegram Bot API Payloads (`parse_mode: "MarkdownV2"` — Escape ký tự `_*[]()~`>#+-=|{}.!` trước khi gửi)
```text
// 1. Boss Endgame / Rare Drop
*\[BOSS HẠ GỤC\]* {{BOSS\_NAME}}
• Người kết liễu: `{{PLAYER\_NAME}}`
• Bản đồ: {{MAP\_NAME}} \(Map {{MAP\_ID}}\)
• Rơi hiếm: {{DROP\_SUMMARY}}

// 2. Bảo trì / Feature Flag / Rate-Cap Blocked
*\[{{ALERT\_TAG}}\]* `{{TARGET\_KEY}}`
• Trạng thái: {{OLD\_VALUE}} → `{{NEW\_VALUE}}`
• Nguồn: {{ACTOR}} \| {{TIMESTAMP\_VN}}
• Ghi chú: {{DETAIL}}

// 3. Cảnh báo Bảo mật (DDoS L7 / Anti-Cheat / Alt Abuse)
*\[BẢO MẬT {{SEVERITY}}\]* {{CATEGORY}}
• Đối tượng: `{{SUBJECT}}`
• Tần suất 5 phút: `{{HIT\_COUNT}}`
• Xử lý: {{ACTION\_TAKEN}}
```

---

## 6. Tên, Mô Tả (`<=75` Ký Tự) & Tooltip Vật Phẩm Dự Phòng (`1901–1929`, `1964–1989`)

> **Kiểm chứng cứng Schema MySQL:**
> - Toàn bộ `name` dưới đây **<= 55 ký tự** (vừa khung mobile & J2ME, dư xa giới hạn `varchar(255)`).
> - Toàn bộ `description` dưới đây **<= 75 ký tự** (khớp tuyệt đối trần cứng `item_template.description varchar(75)`!).
> - Cột **Tooltip / Web Lore** dùng cho mô tả dài trên `web/` Portal, NPC giới thiệu, hoặc cẩm nang (`<= 115` ký tự).
> - **Cảnh báo đồng bộ ID (từ `12_` & `draft_sprint7b`):** Trước khi bật live, hợp nhất 2 cặp dự phòng: **`1909` vs `1964`** (*Mảnh Set Hủy Diệt / Bảo Hiểm SKH*) và **`1913` vs `1979`** (*Vé Đổi Nội Tại*) để chỉ phát 1 mã duy nhất trong code Java.

### 6.1 Nhóm Battle Pass, Retention, Tháp Vô Tận & Huy Hiệu (`1901–1920`, `20` vật phẩm)

| ID | Icon | `NAME` (`<=55`) | `description` (`<=75`, dán thẳng SQL) | Tooltip Mở Rộng / Web Lore | Khóa GD |
|---:|---:|---|---|---|:---:|
| `1901` | `15623` | `Rương Hộ Chiếu I` | `Mở nhận nguyên liệu Hộ Chiếu cơ bản (khóa GD)` | Phần thưởng khởi đầu nhánh Hộ Chiếu Chiến Binh: bùa hỗ trợ, ngọc rèn luyện và vật phẩm tiện ích. | `opt 30` |
| `1902` | `15624` | `Rương Hộ Chiếu II` | `Mở nhận mảnh nâng cấp Hộ Chiếu hiếm (khóa GD)` | Phần thưởng trung cấp mùa giải, bổ sung đá bảo vệ và mảnh nguyên liệu nâng cấp trang bị. | `opt 30` |
| `1903` | `15625` | `Rương Hộ Chiếu VIP` | `Quà mốc đặc biệt nhánh VIP Mùa 1 (khóa GD)` | Rương danh giá của Hộ Chiếu Vô Cực Hủy Diệt, chứa ngoại trang mùa và tài nguyên giá trị. | `opt 30` |
| `1904` | `15626` | `Thẻ +250 XP Hộ Chiếu` | `Dùng cộng ngay 250 XP Hộ Chiếu mùa hiện tại` | Kích hoạt để đẩy nhanh tiến độ Hộ Chiếu Chiến Binh đang mở (tính thẳng vào mùa hiện hành). | `opt 30` |
| `1905` | `15627` | `Thẻ +1000 XP Hộ Chiếu` | `Dùng cộng ngay 1000 XP Hộ Chiếu mùa hiện tại` | Tăng trọn 1 cấp Hộ Chiếu Chiến Binh, hữu ích khi muốn bắt kịp mốc thưởng cuối mùa. | `opt 30` |
| `1906` | `15628` | `Vé Vòng Quay Minh Bạch` | `Dùng quy đổi +1 lượt quay trên Web Portal` | Mang tới vòng quay công khai tỷ lệ trên Web Portal (có cơ chế bảo hiểm Pity ở lượt 50). | `opt 30` |
| `1907` | `15629` | `Rương Điểm Danh 7 Ngày` | `Thưởng tích lũy điểm danh tuần (khóa GD)` | Tri ân chiến binh kiên trì điểm danh đủ 7 ngày trong tháng trên Web Portal hoặc NPC nhà. | `opt 30` |
| `1908` | `15630` | `Rương Điểm Danh 30 Ngày` | `Thưởng tích lũy điểm danh tháng (khóa GD)` | Kỷ vật của người chơi bền bỉ trọn tháng, gồm vé quay, ngọc và mảnh nguyên liệu quý. | `opt 30` |
| `1909` | `15631` | `Mảnh Set Hủy Diệt` | `Tích 25 mảnh đổi 1 món SKH Thần Hủy Diệt` | Hợp nhất cùng `1964` khi triển khai: gom đủ 25 mảnh đổi chắc chắn 1 món Set Thần Hủy Diệt chọn vị trí. | `opt 30` |
| `1910` | `15632` | `Rương Chọn SKH Hủy Diệt` | `Chọn 1 món Set Thần Hủy Diệt đúng hành tinh` | Mở ra cho phép tự chọn đúng món còn thiếu trong bộ 5 món Thần Hủy Diệt (không sợ lệch món!). | `opt 30` |
| `1911` | `15633` | `Xu Danh Dự Tháp` | `Tiền thưởng Tháp Vô Tận dùng đổi shop danh dự` | Kiếm từ việc vượt tầng Tháp Vô Tận hàng tuần, đổi mảnh nâng cấp, vé tiện ích và danh hiệu. | `opt 30` |
| `1912` | `15634` | `Vé Vào Tháp Vô Tận` | `Cộng thêm 1 lượt vượt Tháp Vô Tận trong ngày` | Bổ sung lượt chinh phục sau khi hết 3 lượt miễn phí mỗi ngày (tối đa mua thêm 2 lượt/ngày). | `opt 30` |
| `1913` | `15635` | `Vé Đổi Nội Tại Miễn Phí` | `Mở lại nội tại tại Whis/Quy Lão miễn phí 1 lần` | Hợp nhất cùng `1979`: cho phép quay lại chỉ số nội tại mà không tốn vàng hay ngọc lần này. | `opt 30` |
| `1914` | `15636` | `Huy Hiệu Chiến Binh Bền Bỉ` | `Kích hoạt danh hiệu #10 (hạn 7 hoặc 30 ngày)` | Tôn vinh tinh thần kiên trì rèn luyện không ngừng nghỉ suốt nhiều ngày liền. | `opt 30` |
| `1915` | `15637` | `Huy Hiệu Tri Kỷ` | `Kích hoạt danh hiệu #11 từ sự kiện mời bạn` | Minh chứng cho tình bạn kề vai sát cánh cùng nhau bước vào thế giới Ngọc Rồng. | `opt 30` |
| `1916` | `15638` | `Huy Hiệu Thợ Săn Tháp` | `Kích hoạt danh hiệu #20 (vượt tầng 50 Tháp)` | Trao cho chiến binh đủ sức phá vỡ lớp khiên đầu tiên ở nửa chặng Tháp Vô Tận. | `opt 30` |
| `1917` | `15639` | `Huy Hiệu Bá Chủ Tháp` | `Kích hoạt danh hiệu #21 (vượt tầng 100 Tháp)` | Đỉnh cao danh vọng dành cho người đánh bại Đế Vương Vô Cực trên nóc tầng 100. | `opt 30` |
| `1918` | `15640` | `Huy Hiệu Sưu Tầm Thẻ` | `Kích hoạt danh hiệu #22 (bộ sưu tập Radar)` | Dành cho nhà sưu tầm miệt mài hoàn thiện các trang thẻ quái và boss trong Sổ Codex. | `opt 30` |
| `1919` | `15641` | `Huy Hiệu Hộ Chiếu S1` | `Kích hoạt danh hiệu #23 (đạt Lv30 Mùa 1)` | Dấu ấn độc quyền của Mùa 1 "Vô Cực Hủy Diệt" — chỉ nhận khi chạm đỉnh Lv30. | `opt 30` |
| `1920` | `15642` | `Huy Hiệu Tiên Phong` | `Kích hoạt danh hiệu #24 (chiến binh mùa đầu)` | Kỷ vật ghi nhớ những người đầu tiên đồng hành và góp sức mở ra kỷ nguyên mới. | `opt 30` |

### 6.2 Nhóm Chợ Đen & Trang Bị Đệ Tử 2.0 (`1921–1929`, `9` vật phẩm)

| ID | Icon | `NAME` (`<=55`) | `description` (`<=75`, dán thẳng SQL) | Tooltip Mở Rộng / Web Lore | Khóa GD |
|---:|---:|---|---|---|:---:|
| `1921` | `15643` | `Hộp Mảnh ĐTS Cuối Tuần` | `Chọn 1 mảnh Đại Thiên Sứ tại Chợ Đen (khóa)` | Vật phẩm hiếm mở bán giới hạn số lượng cuối tuần tại Chợ Đen, giúp hoàn thiện bộ ĐTS. | `opt 30` |
| `1922` | `15644` | `Hộp Bí Kíp Chợ Đen` | `Mở ngẫu nhiên Đá +10, Mảnh BT4, Hồn BT` | Công khai rõ danh sách rơi bên trong; mua bằng vàng dư giúp lưu thông kinh tế lành mạnh. | `opt 30` |
| `1923` | `15645` | `Rương Tiếp Tế Đệ Tử` | `Mở nhận nguyên liệu tiến hóa Đệ Tử 2.0 (khóa)` | Tiếp thêm nguồn năng lượng để đệ tử trung thành bứt phá giới hạn tiến hóa mới. | `opt 30` |
| `1924` | `15646` | `Vòng Cổ Chiến Binh (Sơ)` | `Trang bị ô 7 Đệ Tử: tăng nhẹ HP, KI và SĐ` | Vòng cổ cơ bản rèn từ hợp kim hành tinh, giúp đệ tử vững vàng hơn trên đường luyện tập. | Tự do/Tùy |
| `1925` | `15647` | `Vòng Cổ Thần Long (Trung)` | `Trang bị ô 7 Đệ Tử: tăng khá HP/KI/SĐ (khóa)` | Chạm khắc khí tức Thần Long, nâng cao thể lực và uy lực chiêu thức của đệ tử. | `opt 30` |
| `1926` | `15648` | `Vòng Cổ Hủy Diệt (Cao)` | `Ô 7 Đệ Tử: tối đa +15% HP/KI/SĐ (khóa GD)` | Báu vật đỉnh cấp ô cổ của đệ tử, phát huy mạnh nhất khi đồng hành vượt Tháp cao. | `opt 30` |
| `1927` | `15649` | `Cổ Vật Linh Hồn (Sơ)` | `Ô 8 Đệ Tử: tăng nhẹ chí mạng và duyên phận` | Di vật cổ tỏa ánh sáng ấm áp, hỗ trợ đệ tử tung đòn chuẩn xác và gắn bó với chủ. | Tự do/Tùy |
| `1928` | `15650` | `Cổ Vật Thiên Sứ (Trung)` | `Ô 8 Đệ Tử: +3% chí mạng, giảm hao thể lực` | Thấm đẫm nguồn năng lượng thanh khiết, giúp đệ tử bền bỉ suốt những trận đánh dài. | `opt 30` |
| `1929` | `15651` | `Cổ Vật Tối Thượng (Cao)` | `Ô 8 Đệ Tử: tối đa +5% chí mạng (khóa GD)` | Đỉnh cao trang bị ô 8, kết tinh sức mạnh đồng hành giữa chủ nhân và đệ tử huyền thoại. | `opt 30` |

### 6.3 Nhóm Bảo Hiểm, World Boss, Comeback & Codex (`1964–1979`, `16` vật phẩm)

| ID | Icon | `NAME` (`<=55`) | `description` (`<=75`, dán thẳng SQL) | Tooltip Mở Rộng / Web Lore | Khóa GD |
|---:|---:|---|---|---|:---:|
| `1964` | `15652` | `Mảnh Bảo Hiểm SKH` | `Đổi 25 mảnh lấy rương SKH chọn món (opt 30)` | Mã dự phòng `05_` (đề xuất đồng bộ cùng `1909` trước khi mở live để chỉ còn 1 mã). | `opt 30` |
| `1965` | `15653` | `Mảnh Bảo Hiểm BT4` | `Nhận khi nâng BT4 trượt; đủ 10 đổi bảo hiểm` | Bảo vệ công sức nâng cấp Bông Tai cấp 4 — không bao giờ tay trắng sau lần thất bại. | `opt 30` |
| `1966` | `15654` | `Mảnh Tinh Luyện +10` | `Nhận khi ép +7..+10 trượt; đổi Đá bảo vệ` | Tích góp sau mỗi lần rèn thất bại để đổi Đá +10 hoặc Đá bảo vệ cho lần thử kế tiếp. | `opt 30` |
| `1967` | `15655` | `Mảnh Thiên Sứ Tái Chế` | `Tái chế mảnh ĐTS thừa (1955-1959) đổi 3:1` | Biến những mảnh Đại Thiên Sứ trùng lặp thành đúng mảnh còn thiếu của bạn. | `opt 30` |
| `1968` | `15656` | `Rương Đại Chiến (Đồng)` | `Thưởng Tier 1 World Boss Liên Khu (khóa GD)` | Ghi nhận đóng góp đầu tiên của bạn trong trận chiến World Boss toàn máy chủ. | `opt 30` |
| `1969` | `15657` | `Rương Đại Chiến (Bạc)` | `Thưởng Tier 2 World Boss Liên Khu (khóa GD)` | Phần thưởng xứng đáng cho chiến binh giữ nhịp sát thương ổn định suốt trận World Boss. | `opt 30` |
| `1970` | `15658` | `Rương Đại Chiến (Vàng)` | `Thưởng Tier 3 World Boss Liên Khu (khóa GD)` | Dành cho lực lượng tiên phong gánh phần lớn sát thương và hỗ trợ phá khiên Boss. | `opt 30` |
| `1971` | `15659` | `Rương Đại Chiến (Huyền Thoại)` | `Thưởng Tier 4 / Top 10 World Boss (khóa GD)` | Vinh quang tối thượng của trận Đại Chiến Liên Khu, chứa nguyên liệu hiếm khóa giao dịch. | `opt 30` |
| `1972` | `14449` | `Hộp Trở Về Chiến Binh` | `Quà chào đón nghỉ 7-13 ngày (khóa, opt 30)` | Món quà ấm áp khi bạn trở lại sau một tuần tạm nghỉ — thêm bùa tăng tốc bắt nhịp bạn bè. | `opt 30` |
| `1973` | `14450` | `Hộp Huyền Thoại Tái Xuất` | `Quà chào đón nghỉ >=14 ngày (khóa, opt 30)` | Bộ tiếp sức đặc biệt giúp chiến binh cũ quay lại hành trình mà không bị bỏ lại phía sau. | `opt 30` |
| `1974` | `14451` | `Mồi Câu Vũ Trụ` | `Dùng cho minigame Câu Cá Nhóm thư giãn` | Dụng cụ giải trí cộng đồng phi cờ bạc — rủ bang hội tụ họp câu cá cuối tuần! | `opt 30` |
| `1975` | `14452` | `Vé Học Giả Vũ Trụ` | `Đổi thưởng từ Đố Vui Vũ Trụ / Guild Trivia` | Trao cho người chơi am hiểu cốt truyện Dragon Ball qua các kỳ đố vui giao lưu. | `opt 30` |
| `1976` | `14453` | `Bản Đồ Kho Báu Co-Op` | `Kích hoạt Săn Kho Báu nhóm 2 đến 5 người` | Cùng đồng đội giải mật mã truy tìm điểm rơi kho báu rải rác khắp các hành tinh. | `opt 30` |
| `1977` | `14454` | `Xu Sưu Tập Codex` | `Tiền tệ Sổ Sưu Tập Codex & tách thẻ Radar` | Đổi quà mốc sưu tầm và nguyên liệu hỗ trợ khi hoàn thiện các bộ thẻ trong Codex. | `opt 30` |
| `1978` | `14455` | `Lệnh Bài Tiền Bối` | `Chứng nhận điểm mùa giải đổi Shop Mùa` | Ghi nhận cống hiến của thế hệ đi trước trong các hoạt động mùa giải & cộng đồng. | `opt 30` |
| `1979` | `14456` | `Vé Đổi Nội Tại (Dự Phòng)` | `Mở lại nội tại miễn phí; đồng bộ với 1913` | Mã dự phòng `05_` — cần hợp nhất về `1913` khi hoàn tất script triển khai. | `opt 30` |

### 6.4 Nhóm Tân Thủ 7 Ngày, Sư Đồ, VIP Đạo Đức & GiftCode (`1980–1989`, `10` vật phẩm)

| ID | Icon | `NAME` (`<=55`) | `description` (`<=75`, dán thẳng SQL) | Tooltip Mở Rộng / Web Lore | Khóa GD |
|---:|---:|---|---|---|:---:|
| `1980` | `14457` | `Rương Tân Thủ Ngày 1` | `Quà khởi đầu: Ngọc, Bùa, Đậu cấp 5 (khóa GD)` | Món quà chào đón đầu tiên từ Ông Gohan, giúp bạn vượt nhanh giai đoạn làm quen ở làng. | `opt 30` |
| `1981` | `14458` | `Rương Tốt Nghiệp 15B` | `Chạm mốc 15B: Mảnh HD, Vé Tháp, Bùa Đệ Tử` | Kỷ vật hoàn thành Hành trình 7 Ngày, mở toang cánh cửa Vũ Trụ 6 (193) & Địa Ngục (195). | `opt 30` |
| `1982` | `14459` | `Lệnh Bài Ân Sư` | `Kỷ vật tốt nghiệp đệ tử: +100 Điểm Ân Sư` | Bằng chứng dẫn dắt thành công một đệ tử chạm mốc 15 tỷ sức mạnh — tích để nhận danh hiệu #36. | `opt 30` |
| `1983` | `14460` | `Rương Đệ Tử Xuất Sư` | `Quà xuất sư 15B: Ngọc, Mảnh HD, Bình Oxy` | Món quà trưởng thành cho đệ tử hoàn thành khóa huấn luyện cùng sư phụ suốt >= 48 giờ. | `opt 30` |
| `1984` | `14461` | `Rương Hào Quang VIP I` | `Quà ngoại trang mốc 100K (không giao dịch)` | Ngoại trang tri ân mốc 100K — thuần đẹp mắt, không cộng chỉ số vượt chuẩn F2P. | `opt 30` |
| `1985` | `14462` | `Rương Hào Quang VIP II` | `Quà ngoại trang mốc 500K (không giao dịch)` | Cải trang hoặc thú cưỡi kỷ niệm mốc 500K với hiệu ứng lung linh giữa phố làng. | `opt 30` |
| `1986` | `14463` | `Rương Hào Quang VIP III` | `Quà ngoại trang mốc 2M (không giao dịch)` | Bộ skin giới hạn tri ân mốc 2M dành cho người ủng hộ lâu dài của cộng đồng. | `opt 30` |
| `1987` | `14464` | `Thẻ Mở Rộng Túi (+10 ô)` | `Mở thêm 10 ô hành trang, tối đa 120 ô (QoL)` | Tiện ích mở rộng không gian chứa đồ vĩnh viễn; tự chặn tiêu thụ nếu đã chạm trần 120 ô. | `opt 30` |
| `1988` | `14465` | `Thẻ Tự Động Nhặt (30 ngày)` | `Tự nhặt vật phẩm rơi hợp lệ trong bán kính` | Chỉ nhặt đồ của bạn trong cùng khu khi online; không tăng tỷ lệ rơi và tạm tắt khi có captcha. | `opt 30` |
| `1989` | `14466` | `Hộp GiftCode Chiến Dịch` | `Hộp quà sự kiện & tri ân (không giao dịch)` | Quà phát qua các đợt GiftCode lễ hội, bảo trì hoặc giao lưu cộng đồng — 0 lạm phát TV 457. | `opt 30` |

---

## 7. Checklist Kiểm Duyệt Nhanh Trước Khi Nạp Vào Game / DB
- [x] **UTF-8 không BOM**, tương thích `utf8mb4` (và lưu ý riêng cột `data_badges.NAME` dùng `utf8mb3` không đặt emoji 4-byte!).
- [x] **0 từ tục tĩu / NSFW / nội dung giữ chỗ phản cảm / tên máy chủ cũ.**
- [x] **100% vật phẩm `1901–1929` & `1964–1989`** (`55` dòng) có `NAME <= 55` ký tự và `description <= 75` ký tự (`item_template.description varchar(75)`).
- [x] **64 câu chat Smart Bots** tự nhiên, chia 4 ngữ cảnh rõ ràng, không dùng kênh thế giới.
- [x] **Toàn bộ Boss Tháp (`-970..-979`)** có thoại riêng cho **Set Thần Hủy Diệt 5p** tại các tầng có khiên (`F50..F100`).
- [x] **6 mẫu Discord Embed JSON** hợp lệ cú pháp + **3 mẫu Telegram MarkdownV2** sẵn sàng cho `OpsAlertNotifier.java`.
- [ ] **Trước khi chạy SQL live:** đồng bộ hợp nhất cặp `1909` / `1964` và `1913` / `1979` để không phát sinh 2 item trùng công dụng.
