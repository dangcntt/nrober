# Hướng Dẫn Sử Dụng Toàn Bộ Mod — Trả Thù Tuổi Thơ

> **Phiên bản áp dụng:** `client-unity` (`v2.4.5+`, có đầy đủ Auto Hồi Sinh, Auto Nhặt toàn map, 25 phím tắt trực tiếp và 12 tính năng QoL mới).  
> **Mở / đóng Menu Mod:** nhấn phím **`X`** hoặc bấm vào thanh trạng thái `FPS · K · X bật · Menu [X]` ở đỉnh màn hình. Đóng nhanh bằng **`ESC`**, **`X`** hoặc bấm ra vùng tối bên ngoài.

---

## 1. Tổng Quan 9 Tab Trong Menu Mod (`X`)

| Tab | Chức năng chính |
|---|---|
| **Tàn sát** | Tàn sát quái (`T`), Auto Nhặt toàn map (`N`), Tự đánh (`A`), dịch tới quái, né siêu quái, vượt địa hình, lọc đồ/quái |
| **Up đệ & Auto** | Auto Hồi Sinh (`E`), Auto Nhặt, Auto Nạp/Dùng Skill, Auto Buff, Auto Mở Hộp, Auto Đập Đồ, Auto Oxy Map 197, Auto Chat, Điều khiển Đệ tử, Né người lạ/PK, Auto up đệ, Tự quay lại (`O`), Auto up SS, Bán đồ rác, Tự đăng nhập lại |
| **Đậu thần** | Auto ăn đậu theo % HP/KI, Auto cho đệ tử ăn đậu, ngưỡng % HP/KI, Xin/Cho đậu bang hội, Vặt đậu (`P`) |
| **Xmap & Bay** | Menu Xmap (`V`), Dịch chuyển (`Z`), Chuyển khu vắng nhất, bỏ qua tàu vũ trụ, Capsule thường/VIP, A*, tốc độ chạy |
| **Săn Boss** | Thông báo Boss (`H`), Kẻ đường tới Boss, Tự trỏ Boss (`D`), Auto KS Boss 1-Hit (`Q`, `active = 1`), Auto dò khu Boss, Khóa mục tiêu |
| **Hiển thị & FPS** | Chế độ Treo Siêu Nhẹ AFK, hiện giây hồi chiêu skill, hiện HP rút gọn trên đầu Boss/Người, VSync, FPS, tốc độ game, giảm đồ họa, ẩn UI (`I`), nền tùy chỉnh, video mở đầu, danh sách nhân vật |
| **Phím tắt** | Danh sách toàn bộ **25 phím tắt trực tiếp** (có thể bấm trực tiếp vào thẻ để chạy) |
| **Hệ thống** | Thông tin phiên chơi, link web động, nút Đổi Link Web (Admin), tiện ích nhanh, công cụ xuất JSON |
| **Hướng dẫn** | Tóm tắt nhanh các nhóm phím, combo treo máy và lưu ý ngay trong game |

---

## 2. Bảng 25 Phím Tắt Trực Tiếp (Không Cần Mở Menu `X`)

> Mọi phím tắt đều hỗ trợ **CapsLock**, tự động khóa khi đang giữ `Ctrl`/`Alt`, đang mở khung chat, menu NPC, hoặc đang mở Menu **`X`** (tránh gõ nhầm khi tìm kiếm/nhập số).

| Phím | Chức năng | Ghi chú |
| :---: |---|---|---|
| **`A`** | Bật / tắt **Tự đánh** | Tự tắt Tàn sát khi bật để tránh xung đột |
| **`N`** | Bật / tắt **Auto Nhặt** (toàn map) | Chạy độc lập cả khi không Tàn sát; tự bỏ qua Vệ tinh |
| **`T`** | Bật / tắt **Tàn sát quái** | Tự tắt Tự đánh khi bật; khóa khi đang up SS |
| **`E`** | Bật / tắt **Tự hồi sinh bằng ngọc** | Tốn 1 ngọc; tự bỏ qua ĐHVT / nhà / khi hết ngọc |
| **`Q`** | Bật / tắt **Auto KS Boss (1-Hit)** | Yêu cầu tài khoản đã kích hoạt (`active = 1`) hoặc Admin |
| **`H`** | Bật / tắt **Thông báo Boss** | Bảng nổi góc trên-phải, bấm Boss để Xmap/tele |
| **`D`** | Bật / tắt **Tự trỏ mục tiêu Boss** | Tự khóa khi Boss vào cùng khu |
| **`O`** | Đổi chế độ **Tự quay lại khi chết** | Tắt → Về chỗ chết → Về tọa độ cố định |
| **`P`** | Bật / tắt **Auto vặt đậu thần** | Không cần bang hội |
| **`I`** | Bật / tắt **Ẩn giao diện game** | Gọn màn hình khi treo máy |
| **`U`** | Mở **Tele NPC** trong map | Dịch chuyển nhanh tới NPC bất kỳ trong map |
| **`W` / `S`** | **Khinh công** / **Độn thổ** (`50px`) | Vượt địa hình nhanh |
| **`X`** | Mở / đóng **Menu Mod tổng** | Cũng có thể bấm thanh trạng thái ở đỉnh màn hình |
| **`V`** | Mở / hủy **Xmap dẫn đường** | Hỗ trợ đầy đủ map mới `193–200`, `160–163`, `167–173` |
| **`Z`** | Mở **Menu Dịch chuyển nhanh** | Lưu tọa độ / nhân vật |
| **`M`** | Mở bảng **Đổi khu vực** | — |
| **`C`** | Dùng **Capsule bay nhanh** | Tự ưu tiên Capsule thường/VIP theo cài đặt |
| **`F`** | Dùng **Bông tai Porata** | Tự ưu tiên `BT5 → BT4 → BT3 → BT2 → BT1` |
| **`G`** | Gửi lời mời **Giao dịch** | Với nhân vật đang chọn |
| **`B`** | **Tự trị thương** (Namek) | — |
| **`J` / `K` / `L`** | Chuyển map **Trái / Giữa (NRSD) / Phải** | — |
| **`` ` ``** | Mở menu **Set đồ** | *(Đang phát triển)* |

### Phím tắt Set đồ & Phím game gốc
- **`Shift + 1..9`**: Mặc nhanh Set đồ bản thân.
- **`Ctrl + Shift + 1..9`**: Mặc nhanh Set đồ đệ tử.
- **`0–9`**: Chọn chiêu thức trên thanh skill.
- **`Space`**: Ăn đậu thần thủ công.
- **`Y`**: Đồng ý popup nhanh.
- **`R`**: Mở khung chat.

---

## 3. Bảng Toàn Bộ Lệnh Chat Nhanh

*(Gõ trực tiếp trong khung chat `R`, có hoặc không có dấu `/` ở đầu đều được.)*

### Nhóm Auto & QoL mới
| Lệnh chat | Chức năng |
|---|---|
| `/ahs` hoặc `/hoisinh` | Bật / tắt **Tự hồi sinh bằng ngọc** (giống phím `E`) |
| `/askill` | Mở menu **Cấu hình Auto Skill** (chọn từng skill tự dùng + lưu/nạp thanh skill) |
| `/saveskill` | **Lưu** bố cục 10 ô thanh skill hiện tại theo nhân vật |
| `/loadskill` | **Nạp** lại bố cục 10 ô thanh skill đã lưu (hoặc mặc định) |
| `/andau` | Bật / tắt **Auto ăn đậu theo % HP/KI** |
| `/abuff` | Mở menu **Cấu hình Auto Buff** (Cuồng nộ, Bổ huyết, Bổ khí, Giáp xên, Ẩn danh, Máy dò) |
| `/mohop` | Mở menu **Auto Mở Hộp / Capsule / Rương** (mở liên tục đến hết hoặc đầy túi) |
| `/khuvang` | Chuyển ngay sang **khu ít người nhất** trong map |
| `/doboss` | Bật / tắt **Auto dò khu Boss** (quét lần lượt từng khu, thấy Boss là dừng & trỏ mục tiêu) |
| `/khoa` | **Khóa / mở khóa mục tiêu** Boss hoặc người chơi đang chọn |
| `/detu` | Mở menu **Điều khiển nhanh Đệ tử** (Đi theo / Bảo vệ / Tấn công / Về nhà / Hợp thể) |
| `/dt0` .. `/dt4` | Đặt nhanh trạng thái Đệ tử (`0` Đi theo, `1` Bảo vệ, `2` Tấn công, `3` Về nhà, `4` Hợp thể) |
| `/dapdo` | Bật / tắt **Auto Đập Đồ / Ép Sao** (khi đang mở bảng Bà Hạt Mít) |
| `/aoxy` | Bật / tắt **Auto Bình Oxy (`#1993`)** tại Map `197` (Vực Băng) |
| `/achat` | Mở menu **Auto Chat / Rao bán** (sửa nội dung & thời gian lặp ≥ 5s) |
| `/afk` | Bật / tắt **Chế độ Treo Siêu Nhẹ** (`15 FPS`, tắt VSync, Giảm đồ họa 3, Ẩn UI) |
| `/ksboss` | Bật / tắt **Auto KS Boss (1-Hit)** *(yêu cầu `active = 1`)* |

### Nhóm Tàn sát / Nhặt đồ / Di chuyển
| Lệnh chat | Chức năng |
|---|---|
| `/ts` | Bật / tắt Tàn sát quái (`T`) |
| `/dtts` | Bật / tắt Dịch thẳng tới quái khi tàn sát |
| `/anhat` | Bật / tắt Auto Nhặt toàn map (`N`) |
| `/vdh` | Bật / tắt Vượt địa hình |
| `/nsq` | Bật / tắt Né siêu quái |
| `/itm` | Bật / tắt Chỉ nhặt đồ của bản thân |
| `/sln` `[số]` | Bật / tắt hoặc đặt giới hạn số lần nhặt 1 món |
| `/add` / `/addm` / `/addi` | Thêm / xóa quái hoặc vật phẩm đang chọn vào danh sách |
| `/addt` / `/addtm` / `/addti` | Thêm / xóa **loại** quái hoặc vật phẩm đang chọn |
| `/clrm` / `/clri` | Xóa danh sách quái / đặt lại bộ lọc nhặt đồ mặc định |
| `/cnn` | Cấu hình chỉ nhặt **Ngọc** (`#77`, `#861`) |
| `/skill` `[1..n]` | Thêm / xóa skill dùng khi Tàn sát |
| `/hsme` hoặc `/buffme` | Tự trị thương (Namek) |
| `/csb` | Dùng Capsule bay |
| `/xmp` | Mở / hủy Xmap |
| `/tele` | Mở Menu Dịch chuyển |

---

## 4. Hướng Dẫn Chi Tiết Các Tính Năng Hỗ Trợ Mới

### 4.1. Auto Load Skill & Auto Dùng Skill (`/askill`)
- **Auto nạp thanh skill:** mặc định **BẬT**. Khi bạn đăng nhập vào nhân vật, mod tự động nạp lại bố cục 10 ô skill đã lưu bằng `/saveskill` (lưu riêng theo từng `charID`). Nếu chưa từng lưu, mod tự điền các ô trống từ danh sách chiêu thức đã học.
- **Auto dùng skill hỗ trợ / combo:** mở `/askill` để tích chọn từng chiêu (*Tái tạo năng lượng, Khiên năng lượng, Biến khỉ, Huýt sáo, Đẻ trứng...* hoặc skill tấn công). Khi chiêu hết cooldown và đủ KI, mod tự chuyển chiêu, kích hoạt rồi trả lại chiêu cũ ngay sau đó (khoảng nghỉ tối thiểu `1s` giữa 2 lần tung chiêu).

### 4.2. Auto Hồi Sinh Bằng Ngọc (`E` / `/ahs`)
- Tự gửi lệnh hồi sinh tại chỗ sau `0.8s` kể từ lúc chết (chống xung đột packet).
- **Khớp logic máy chủ:**
  - Map thường: cần **≥ 1 ngọc**.
  - Map NRSD (`85–91`): cần **≥ 50.000 vàng**.
  - Tự bỏ qua map **`51` (ĐHVT)** và map **Nhà (`21/22/23`)**.
- Nếu hết ngọc/vàng hoặc bị server chặn 3 lần liên tiếp, mod tự nhường lại cho **Tự quay lại khi chết (`O`)**.

### 4.3. Auto Nhặt Độc Lập Toàn Map (`N` / `/anhat`)
- Trước đây chỉ nhặt khi đứng gần `< 60px` hoặc đang Tàn sát; nay **tự nhặt vật phẩm hợp lệ ở mọi vị trí trong map** cả khi không bật Tàn sát.
- Nhịp chờ `1050ms` khi đứng độc lập (khớp cooldown server `1000ms` khi không dùng Bùa Thu Hút) và tự bỏ qua **Vệ tinh (`type == 22`)**.

### 4.4. Auto Ăn Đậu Theo % HP/KI & Nuôi Đệ (`/andau`)
- Vào **Menu `X` → Đậu thần**:
  - Bật **Auto ăn đậu theo % HP/KI**, đặt ngưỡng `% HP` (mặc định `30%`) và `% KI` (mặc định `20%`).
  - Bật **Auto cho đệ tử ăn đậu** để tự ăn đậu khi thể lực đệ `≤ 10` hoặc HP đệ `≤ 30%`.

### 4.5. Auto Dùng Vật Phẩm Buff (`/abuff`)
- Tự theo dõi thời gian hiệu lực (`ItemTime`) và chỉ dùng lại khi **hết hạn** (không lãng phí đồ).
- Hỗ trợ 6 nhóm: **Cuồng nộ (`#381/#1150`)**, **Bổ huyết (`#382/#1152`)**, **Bổ khí (`#383/#1151`)**, **Giáp xên (`#384/#1153`)**, **Ẩn danh (`#385/#1154`)**, **Máy dò Capsule (`#379`)**. Tự ưu tiên bản **cấp 2** nếu có trong túi.

### 4.6. Auto Mở Hộp / Capsule / Rương (`/mohop`)
- Mở `/mohop` → chọn bất kỳ vật phẩm nào đang có trong hành trang → mod tự mở liên tục (`450ms/lần`) và **tự dừng** khi đã mở hết hoặc khi hành trang không còn ô trống.

### 4.7. Auto Dò Khu Boss, Khu Vắng & Né Người Lạ / PK
- **`/khuvang`:** tìm và nhảy ngay tới khu ít người nhất (chưa đầy).
- **`/doboss`:** quét tuần tự qua từng khu trong map (`2.2s/khu`); ngay khi thấy Boss còn sống sẽ **tự dừng, khóa mục tiêu vào Boss và báo tên + khu**.
- **Né người lạ / PK** (*Menu `X` → Up đệ & Auto*): có 3 mức (`Đang tắt`, `Né người bật cờ`, `Né mọi người lạ`), tự động nhảy khu vắng khi có người xâm nhập bãi train.

### 4.8. Khóa Mục Tiêu (`/khoa`)
- Chọn 1 Boss hoặc người chơi → gõ `/khoa` (hoặc bật trong tab **Săn Boss**) để giữ cứng mục tiêu, không bị nhảy sang quái con. Tự mở khóa khi mục tiêu chết, đổi map hoặc mất dấu quá `3s`.

### 4.9. Điều Khiển Nhanh Đệ Tử (`/detu` & `/dt0..4`)
- `/dt0` Đi theo · `/dt1` Bảo vệ · `/dt2` Tấn công · `/dt3` Về nhà · `/dt4` Hợp thể (Porata).

### 4.10. Auto Đập Đồ / Ép Sao Pha Lê (`/dapdo`)
- Mở bảng nâng cấp tại **Bà Hạt Mít**, bỏ sẵn đồ + đá/sao vào ô → chỉnh **Số sao mục tiêu** trong tab *Up đệ & Auto* (`0` = đập liên tục, `1–10` = dừng khi đạt đúng số sao pha lê `option 107`) → gõ `/dapdo` (chỉ hoạt động khi bảng nâng cấp đang mở).

### 4.11. Auto Bình Oxy Map 197 (`/aoxy`)
- Mặc định **BẬT**. Khi đứng ở **Vực Băng Ma Giới (`Map 197`)**, chưa có buff Oxy và thanh Oxy tụt xuống `≤ 25%`, mod tự sử dụng **Bình Oxy (`#1993`)** trong túi.

### 4.12. Auto Chat / Rao Bán (`/achat`)
- Đã sửa sạch tiền tố rác `mcdXX:` — gửi đúng nguyên văn nội dung bạn nhập (tối thiểu `5000ms` giữa 2 lần gửi).

### 4.13. Chế Độ Treo Siêu Nhẹ AFK (`/afk`)
- Chỉ **1 nút** bật đồng thời: tắt VSync, khóa **`15 FPS`**, **Giảm đồ họa mức 3**, **Ẩn giao diện game**. Khi tắt sẽ tự khôi phục đúng cấu hình cũ trước đó.

### 4.14. Hiển Thị Giây Cooldown Skill & HP Trên Đầu
- **Giây hồi chiêu skill:** hiện số giây đếm ngược trực tiếp trên ô skill (dưới `10s` hiện 1 số thập phân như `4.2`, từ `10s` trở lên hiện số nguyên).
- **HP trên đầu:** hiện HP rút gọn (`450K`, `12.5M`, `1.2B`) ngay phía trên tên Boss (màu đỏ) và người chơi khác (màu xanh lá). Cả 2 có thể bật/tắt trong tab **Hiển thị & FPS**.

---

## 5. 4 Combo Cấu Hình Gợi Ý

1. **Treo farm quái qua đêm (an toàn tối đa):**
   - Bật **Tàn sát (`T`)** + **Auto Nhặt (`N`)** + **Chỉ nhặt đồ mình (`/itm`)** + **Auto hồi sinh (`E`)** + **Tự quay lại (`O` → Về chỗ chết)** + **Auto ăn đậu (`/andau`, HP 30% / KI 20%)** + **Auto nạp thanh skill** + **Tự đăng nhập lại**.
2. **Săn Boss 1-Hit chuyên nghiệp:**
   - Bật **Thông báo Boss (`H`)** + **Tự trỏ Boss (`D`)** + **Auto KS Boss (`Q`, `active = 1`)** + **Auto Buff (`/abuff`)** + **Khóa mục tiêu (`/khoa`)**; nếu không thấy zoneId dùng thêm **`/doboss`**.
3. **Up Đệ tử yên tĩnh:**
   - Tắt Tàn sát, bật **Auto up đệ (né siêu quái)** + **Auto cho đệ ăn đậu** + **Né người lạ / PK** (chọn *Né người bật cờ* hoặc *Né mọi người lạ*), bấm **`/khuvang`** để vào khu trống. Namek bật thêm **Auto trị thương (chỉ đệ bản thân)**.
4. **Treo nhiều cửa sổ siêu nhẹ (Multi-acc):**
   - Bấm **`/afk`** (`15 FPS`, tắt VSync, Giảm đồ họa 3, Ẩn UI) + **Bỏ qua tàu vũ trụ**.

---

## 6. Lưu Ý & Câu Hỏi Thường Gặp

- **Tại sao bấm phím `A`/`N`/`T`/`E` không ăn?** Kiểm tra xem bạn có đang giữ `Ctrl`/`Alt`, mở khung chat, mở NPC hay đang mở Menu **`X`** không (hệ thống cố tình khóa phím tắt trong các trường hợp đó để tránh bấm nhầm).
- **Auto KS Boss báo cần `active = 1`?** Tính năng này chỉ mở cho tài khoản đã kích hoạt hoặc Admin; sau khi kích hoạt server tự đồng bộ ngay mà không cần đăng nhập lại.
- **Auto Mở Hộp / Đập Đồ dừng giữa chừng?** Kiểm tra ô trống hành trang (Auto Mở Hộp tự dừng khi đầy túi), kiểm tra đã mở bảng Bà Hạt Mít và đạt **Số sao mục tiêu** chưa.
- **Dữ liệu cài đặt lưu ở đâu?** Toàn bộ toggle, ngưỡng % HP/KI, bố cục thanh skill và danh sách skill tự dùng được lưu tự động vào RMS cục bộ trên máy (riêng theo từng nhân vật với preset skill).
