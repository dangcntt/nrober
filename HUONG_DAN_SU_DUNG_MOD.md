# Hướng dẫn sử dụng Mod Client `Trả Thù Tuổi Thơ`

Tài liệu tổng hợp đầy đủ giao diện, phím tắt và toàn bộ chức năng trong client Unity **Trả Thù Tuổi Thơ** (dựa trên kiến trúc `CyberModUI` + Static IL Weaver **105 hooks**).

---

## 1. Tổng quan giao diện `Trả Thù Tuổi Thơ`

- **Màn hình đăng nhập:**
  - Góc **trên-trái**: Huy hiệu `Trả Thù Tuổi Thơ · FPS`.
  - Góc **trên-phải**: Link trang chủ động (nhận từ server qua gói tin **CMD 120**, mặc định `https://trathutuoitho.online`). Bấm trực tiếp vào link để mở trình duyệt.
  - Các nút `Tài khoản`, `Máy chủ`, `Cấu hình` bấm được ngay cả khi đang kiểm tra kết nối server.
- **Thanh trạng thái trong game (đỉnh màn hình, chính giữa):**
  - Hiển thị: Logo `MD` · `FPS` · `Khu hiện tại (K0..)` · `Số tính năng đang bật` · huy hiệu **`ADM`** (chỉ hiện với tài khoản Admin) · nút **`Menu [X]`**.
- **Mở / Đóng Bảng điều khiển tổng:**
  - Mở: Nhấn phím **`X`** hoặc bấm vào thanh trạng thái trên đỉnh.
  - Đóng: Nhấn **`X`** *(khi không đang gõ ô tìm kiếm)*, nhấn **`ESC`**, hoặc bấm ra vùng tối bên ngoài.
  - **Ô tìm kiếm nhanh:** Gõ tên/mô tả tính năng ở góc trên-phải modal để lọc ngay trong tab hiện tại.
  - Mọi thao tác bấm chuột, kéo thanh cuộn và gõ tìm kiếm trong menu đều được chặn xuyên xuống game (không làm nhân vật chạy/đánh lung tung).

---

## 2. Bảng phím tắt đầy đủ (17 phím tắt + tổ hợp Set đồ)

> **Hỗ trợ CapsLock & chống xung đột:** Bật/tắt CapsLock đều nhận phím tắt bình thường. Khi đang giữ `Ctrl` hoặc `Alt`, hoặc đang mở khung chat / captcha / menu NPC, phím tắt sẽ tự tạm khóa để tránh bấm nhầm.

| Phím | Chức năng | Ghi chú |
| :---: | --- | --- |
| **`X`** | Mở / đóng Menu tổng (`CyberModUI`) | Dùng được cả `x` lẫn `X` |
| **`V`** | Mở / hủy **Xmap (Dẫn đường liên map)** | Bấm lần nữa khi đang chạy để hủy |
| **`Z`** | Mở **Menu Dịch chuyển (Teleport)** | Lưu & auto dịch chuyển theo người chơi |
| `` ` `` | Mở **Menu Set đồ** | Hiện đang khóa (đang phát triển) |
| **`M`** | Mở nhanh **Bảng đổi khu vực** | Không cần chạy lại gần NPC |
| **`N`** | Menu **Dịch chuyển tới NPC trong map** | Chọn tên NPC để bay thẳng tới |
| **`C`** | Dùng nhanh **Capsule bay** | Tự tìm item 193 / 194 trong hành trang |
| **`F`** | Dùng nhanh **Bông tai Porata** | Tự tìm item 921 / 454 (hợp thể/tách) |
| **`B`** | **Tự trị thương (Namek)** | Buff skill Trị thương vào bản thân |
| **`G`** | Gửi lời mời **Giao dịch** | Trỏ vào nhân vật mục tiêu trước khi bấm |
| **`J`** | Chuyển map **bên Trái** | Trong map NR Sao Đen sẽ dịch sát mép trái |
| **`K`** | Chuyển map **ở Giữa** / tìm **NRSD** | Tự bay tới NPC trả ngọc hoặc viên NRD |
| **`L`** | Chuyển map **bên Phải** | Trong map NR Sao Đen sẽ dịch sát mép phải |
| **`W`** | **Khinh công** lên trên (`+50px`) | Dịch tức thì |
| **`S`** | **Độn thổ** xuống dưới (`-50px`) | Dịch tức thì |
| **`A`** | Dịch nhanh **sang Trái** (`-50px`) | Dịch tức thì |
| **`D`** | Dịch nhanh **sang Phải** (`+50px`) | Dịch tức thì |
| **`Shift + 1..9`** | Mặc nhanh **Set đồ 1..9** cho bản thân | (Cần tạo sẵn set) |
| **`Ctrl + Shift + 1..9`** | Mặc nhanh **Set đồ 1..9** cho đệ tử | (Cần tạo sẵn set) |

*Phím cứng game gốc giữ nguyên: `0–9` (dùng skill), `Space` (ăn đậu), `Y`/`y` (đồng ý popup), `R`/`r` (mở chat).*

---

## 3. Tab `Bật / Tắt` (26 công tắc)

Gạt công tắc hoặc bấm thẳng vào card để bật/tắt (trạng thái có lưu lại tự động):

### Nhóm chính & Tự động
| Tên chức năng | Công dụng | Lưu ý / Điều kiện |
| --- | --- | --- |
| **VSync** | Giới hạn FPS theo tần số màn hình | Muốn chỉnh FPS thủ công hãy **tắt VSync** |
| **Tàn sát** | Tự tìm và đánh quái trong map | Phải tắt *Tự động up SS* |
| **Tự động nhặt vật phẩm** | Tự nhặt vật phẩm rơi gần nhân vật | Phải tắt *Tự động up SS* |
| **Tự động up SS** | Tự cày tài khoản mới đến nhiệm vụ vào bang | Chỉ dùng cho acc mới (NV ≤ 11) |
| **Tự động bán đồ rác** | Tự bán rác khi đầy túi và cất đồ giá trị | **Dọn sạch đồ quan trọng trước khi bật** |
| **Tự đánh** | Gửi lệnh tấn công mục tiêu đứng yên | Phải tắt *Tàn sát* |
| **Đăng nhập lại khi mất kết nối** | Tự login lại & quay về map/khu/tọa độ cũ | Chờ 30 giây mỗi lần thử kết nối lại |
| **Thông tin đối thủ** | Hiện thời gian NRD, khiên, khỉ, huýt sáo... | Rất tiện khi PK / săn boss |
| **Bỏ qua tàu vũ trụ** | Chuyển map tức thì, bỏ hoạt ảnh tàu | Tiết kiệm thời gian khi Xmap |
| **Auto xin đậu** | Tự gửi tin xin đậu thần vào kênh bang | Yêu cầu đã vào bang hội |
| **Auto cho đậu** | Tự cho đậu khi thành viên bang xin | Yêu cầu đã vào bang hội |
| **Auto vặt đậu** | Tự thu hoạch cây đậu thần ở nhà | Không cần bang hội |
| **Hình nền tùy chỉnh** | Thay ảnh/GIF/MP4 nền game | Cấu hình file tại tab *Chức năng* |
| **Ẩn UI** | Ẩn giao diện game (nút vẫn bấm được) | Hợp khi chụp ảnh / treo nhẹ máy |
| **Video mở đầu** | Phát video intro khi mở client | Cần chọn file video ở tab *Chức năng* |

### Nhóm tùy chỉnh nâng cao (Xmap & Tàn sát)
| Tên chức năng | Công dụng |
| --- | --- |
| **Sử dụng capsule thường khi Xmap** | Cho phép Xmap tiêu thụ capsule thường (tắt nếu muốn tiết kiệm) |
| **Sử dụng capsule đặc biệt khi Xmap** | Dùng capsule đặc biệt để đi xuyên map nhanh |
| **Xmap chạy bộ** | Dùng thuật toán A* chạy bộ thay vì dịch chuyển |
| **Né siêu quái khi tàn sát** | Không đánh quái tinh anh/siêu quái |
| **Vượt địa hình khi tàn sát** | Tự vượt chướng ngại vật để tới quái |
| **Đánh quái không dùng vũ lực** | Gửi packet tấn công thẳng thay vì nhấn vào quái |
| **Không nhặt vật phẩm của người khác** | Chỉ nhặt đồ của mình / đệ tử / đồ tự do |
| **Giới hạn số lần nhặt** | Ngăn bị kẹt khi nhặt lặp lại 1 vật phẩm lỗi |
| **Danh sách nhân vật** / **Hiện đệ tử...** | Hiện danh sách người/đệ trong khu *(đang phát triển)* |
| **Thông báo Boss** | Danh sách thông báo Boss *(đang phát triển)* |

---

## 4. Tab `Điều chỉnh` (13 thông số)

- Các thông số có nút **`Nhập`**: Bấm **`Nhập`** → menu tự đóng và mở ô nhập giá trị trực tiếp ở cạnh dưới màn hình.
- Các thông số dạng lựa chọn **`◀ ... ▶`**: Bấm mũi tên trái/phải hoặc bấm trực tiếp vào ô giữa để chuyển chế độ.

| Thông số | Tác dụng |
| --- | --- |
| **FPS** | Đặt giới hạn khung hình (cần **tắt VSync** trước) |
| **Tốc độ game** | Tăng tốc xử lý game (hỗ trợ số thập phân) |
| **Độ trễ game** | Điều chỉnh delay thao tác game |
| **Giảm đồ họa** | Tắt / Mức 1 / Mức 2 / Mức 3 (giảm tải CPU/RAM khi treo nhiều acc) |
| **Tốc độ nhân vật** | Chỉnh tốc độ di chuyển nhân vật |
| **Tự quay lại khi chết** | Tắt / Về chỗ cũ / Về map–khu–tọa độ cố định |
| **Auto up đệ tử** | Tắt / Up thường / Né siêu quái / Kaioken |
| **Đánh khi đệ kêu** | Đánh quái gần nhất / Đánh đệ tử / Đánh bản thân |
| **Auto trị thương** | Tắt / Mọi người / Bang hội / Chỉ đệ tử / Đệ bản thân *(Namek có skill Trị thương)* |
| **Thời gian chờ xmap** | Thời gian (giây) chờ A* chạy bộ trước khi chuyển sang dịch chuyển |
| **Chế độ vẽ ảnh nền mặc định** | Dãn vừa / Thu nhỏ giữ tỷ lệ / Phóng to vừa màn hình |
| **Thời gian đổi hình nền** | Số giây tự chuyển sang ảnh nền tiếp theo |
| **Âm lượng video mở đầu** | Âm lượng từ `0` đến `100` |

---

## 5. Tab `Chức năng` (9 menu con)

| Menu | Công dụng |
| --- | --- |
| **Đổi Link Web (Admin)** | *(Chỉ mở khóa cho tài khoản Admin)* Đổi link trang chủ động trong game, server lưu vào `Config.properties` và đồng bộ tức thì cho tất cả người chơi online |
| **Menu Xmap (Dẫn đường)** (`V`) | Chọn khu vực/map đích để tự động dẫn đường, kèm cài đặt Capsule & A* |
| **Menu Tàn sát & Nhặt đồ** | Thêm/xóa ID quái, loại quái, kỹ năng đánh, danh sách vật phẩm nhặt / không nhặt |
| **Menu Dịch chuyển** (`Z`) | Thêm nhân vật theo ID, thêm toàn bộ người trong khu, bật/tắt auto dịch chuyển |
| **Menu Hình nền tùy chỉnh** | Chọn ảnh (`*.jpg`, `*.png`), GIF, hoặc video (`*.mp4`), chỉnh tốc độ GIF & tự chuyển ảnh |
| **Menu Video mở đầu** | Chọn tệp video phát khi mở client |
| **Menu gõ tiếng Việt** | Bật/tắt bộ gõ tích hợp (Telex/VNI/Auto), kiểu bỏ dấu (`òa, úy` / `oà, uý`), có nút **Thử gõ tiếng Việt** |
| **Menu Set đồ** | Quản lý bộ trang bị nhanh *(đang phát triển)* |
| **Thêm tài khoản hiện tại vào danh sách** | Lưu tài khoản chơi thử (chưa đăng ký) vào trình quản lý tài khoản |

---

## 6. Tab `Phím tắt` & Tab `Hệ thống`

- **Tab `Phím tắt` (17 phím):** Xem danh sách phím dạng keycap trực quan; có thể **bấm trực tiếp vào card** để chạy chức năng mà không cần gõ phím.
- **Tab `Hệ thống`:**
  - Xem nhanh **Nhân vật**, **Máy chủ**, **Map (ID)**, **Khu**, **FPS** và **Link web hiện tại**.
  - Nút **`Mở Web`**: Mở thẳng link trang chủ bằng trình duyệt.
  - Nút **`Đổi link (ADM)`**: Chỉ hiện với Admin để đổi link ngay.
  - **Trích xuất dữ liệu game (JSON):** Xuất Map, Mẫu NPC, Quái, Vật phẩm, Chỉ số (Option), Kỹ năng, Hệ nhân vật (NClass), Part, Hiệu ứng... hoặc **Xuất tất cả** thẳng vào Clipboard (rất tiện cho dev server/web).

---

## 7. Gợi ý combo cài đặt nhanh

- **Treo farm quái qua đêm:** Bật `Tàn sát` + `Tự động nhặt vật phẩm` + `Không nhặt vật phẩm của người khác` + `Auto vặt đậu` + `Đăng nhập lại khi mất kết nối` + `Tự quay lại khi chết` (quay về chỗ cũ).
- **Treo nhiều acc nhẹ máy:** Tắt `VSync` → đặt `FPS = 30` → bật `Giảm đồ họa = Mức 2 hoặc 3` → bật `Bỏ qua tàu vũ trụ`.
- **Up đệ tử an toàn:** Tắt `Tàn sát` → đặt `Auto up đệ tử = Up đệ né siêu quái` + `Đánh khi đệ kêu = Đánh quái gần nhất` (nếu là Namek có thể bật thêm `Auto trị thương = Chỉ đệ tử của bản thân`).

---

## 8. Lưu ý hiện trạng

- Các lệnh chat cũ (`ts`, `ak`, `xmp`, `tele`...) hiện đang **tắt bộ xử lý chat mặc định** (`ChatCommandHandler`) — hãy dùng **Menu tổng (`X`)** và **17 phím tắt** trực tiếp cho nhanh và tránh xung đột khi chat với người chơi khác.
- Tính năng **Đổi Link Web (Admin)** được kiểm tra quyền cứng tại **Java Server** (`player.isAdmin()`), tài khoản thường không thể giả mạo gói tin để đổi link.
