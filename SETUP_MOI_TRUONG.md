# Hướng dẫn cài đặt môi trường & chạy dự án `nrober`

Tài liệu này liệt kê đầy đủ môi trường cần cài khi kéo repo `https://github.com/dangcntt/nrober.git` về **máy mới** (Windows hoặc Linux) để build & chạy cả **Game Server** và **Web PHP**.

---

## 1. Tổng quan cấu trúc 2 nhánh trong repo

| Nhánh | Nội dung | Stack chính | Cổng |
| :--- | :--- | :--- | :--- |
| **`main`** | Game Server (`MANAGERGAME`) | Java 17 (`server.ServerManager`), 555 file `.java`, OpenJFX 17 Control Panel, HikariCP 5.1.0, `mysql-connector-java8-5.1.23.jar`, SQL `sql/database team2026.sql` (41 bảng) | `14445/tcp` |
| **`web`** | Web PHP (`htdocs`) | PHP 8.2, Apache (`mod_rewrite` cho `.htaccess`), PDO (`pdo_mysql`), `json`, `session` | `80/tcp` (hoặc `443/tcp`) |

---

## 2. Danh sách phần mềm & phiên bản cần cài

| Thành phần | Phiên bản khuyến nghị | Bắt buộc? | Ghi chú |
| :--- | :--- | :---: | :--- |
| **JDK** | **Java 17** (Eclipse Temurin 17 / Oracle JDK 17) | Bắt buộc | `javac.source=17`, `javac.target=17`, OpenJFX 17, HikariCP 5.1.0 (JDK 8/11 sẽ không chạy/build được) |
| **XAMPP** *(Windows)* | **PHP 8.2.x + Apache + MariaDB 10.4.x** | Bắt buộc | Khớp chính xác bản dump SQL (`10.4.32-MariaDB`, `PHP 8.2.12`) |
| **MariaDB** *(nếu cài rời)* | **10.4** hoặc **10.6** | Bắt buộc *(nếu không dùng XAMPP)* | Tương thích driver JDBC cũ `mysql-connector-java8-5.1.23.jar` |
| **Git** | Bản mới nhất (Git for Windows / `git`) | Bắt buộc | Dùng để clone / pull / push repo Private |
| **NetBeans / Ant** | Apache NetBeans 17+ | Tùy chọn | Chỉ cần nếu muốn mở/build theo `build.xml` & `nbproject/` |
| **Docker + Compose** | Docker Desktop (Windows) / Docker Engine (Linux) | Tùy chọn | Nếu chạy server trong container trên Windows cần bật WSL2 (`wsl --install --no-distribution` + restart) |

### Lệnh cài nhanh
- **Windows (PowerShell):**
  ```powershell
  winget install --id EclipseAdoptium.Temurin.17.JDK -e
  winget install --id Git.Git -e
  winget install --id ApacheFriends.Xampp.8.2 -e
  ```
- **Ubuntu / Debian (Linux):**
  ```bash
  sudo apt update
  sudo apt install -y openjdk-17-jdk git mariadb-server apache2 php php-mysql libapache2-mod-php
  sudo a2enmod rewrite && sudo systemctl restart apache2
  ```
- **Docker trên Linux (tùy chọn):**
  ```bash
  curl -fsSL https://get.docker.com | sh
  ```

---

## 3. Kéo code từ GitHub Private về máy mới

Thay `<TOKEN_GH>` bằng GitHub Personal Access Token (quyền `repo`) của bạn.

### Kéo nhánh Game Server (`main`)
- **Clone đầy đủ (bao gồm `data/` ~560 MB):**
  ```bash
  git clone --depth 1 -b main https://dangcntt:<TOKEN_GH>@github.com/dangcntt/nrober.git nro-server
  ```
- **Clone nhẹ (nếu máy mới ĐÃ có sẵn 6 thư mục `data/icon`, `img_by_name`, `res`, `mob`, `item_bg_temp`, `effect`):**
  ```bash
  git clone --depth 1 --filter=blob:none --no-checkout -b main https://dangcntt:<TOKEN_GH>@github.com/dangcntt/nrober.git nro-server
  cd nro-server
  git sparse-checkout init --no-cone
  printf "/*\n!/data/icon/\n!/data/img_by_name/\n!/data/res/\n!/data/mob/\n!/data/item_bg_temp/\n!/data/effect/\n" > .git/info/sparse-checkout
  git checkout main
  ```

### Kéo nhánh Web PHP (`web`)
```bash
git clone --depth 1 -b web https://dangcntt:<TOKEN_GH>@github.com/dangcntt/nrober.git C:/xampp/htdocs
```
*(Trên Linux đổi đường dẫn thành `/var/www/html` hoặc thư mục web của bạn. Lưu ý xóa file mặc định cũ trong `htdocs` trước khi clone nếu thư mục chưa rỗng.)*

---

## 4. Cài đặt Database (`nro`) & cấu hình chạy

### 4.1 Import SQL (đủ 41 bảng)
File `sql/database team2026.sql` không có sẵn lệnh `CREATE DATABASE`/`USE`, nên tạo database `nro` trước:

```sql
CREATE DATABASE IF NOT EXISTS `nro` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

Import bằng dòng lệnh (hoặc qua phpMyAdmin `http://localhost/phpmyadmin`):
```bash
mysql -u root -p nro < "sql/database team2026.sql"
```

### 4.2 Lưu ý tương thích bắt buộc với `mysql-connector-java8-5.1.23.jar`
- Dùng **MariaDB 10.4 / 10.6** với **collation `utf8mb4_general_ci`** (tránh lỗi collation ID > 255 trên MySQL 8+).
- Kiểu xác thực tài khoản DB: **`mysql_native_password`** (tránh lỗi `caching_sha2_password`).
- Tắt strict SQL mode: `sql-mode=NO_ENGINE_SUBSTITUTION`.
- Trên **Linux**, thêm **`lower_case_table_names=1`** vào cấu hình MariaDB để khớp XAMPP Windows.

### 4.3 Chỉnh file cấu hình
1. **`Config.properties` (Game Server):**
   - `server.ip=<IP_MAY_HOAC_127.0.0.1>`
   - `server.sv1=Ngocrong:<IP_MAY_HOAC_127.0.0.1>:14445:0,0,0`
   - `server.port=14445`
   - `database.host=localhost`, `database.port=3306`, `database.name=nro`, `database.user=root`, `database.pass=<MAT_KHAU_DB>`
   - `panel.enable=true` *(trên Windows có màn hình)* hoặc `panel.enable=false` *(trên Linux / headless / Docker)*
2. **`web/config/config.php` và `web/config/db.php` (Web PHP):**
   - Kiểm tra lại host/port/user/password/dbname (`nro`) và đường dẫn/tên miền web khớp môi trường máy mới.

---

## 5. Cách Build & Chạy

### 5.1 Chạy Game Server
- **Chạy ngay từ file jar đã build (Windows):**
  ```bat
  run.bat
  ```
  Hoặc chạy trực tiếp bằng lệnh:
  ```bash
  java -server -Dfile.encoding=UTF-8 -jar dist/vutrunrobear.jar
  ```
- **Trên Linux (không GUI / headless):**
  ```bash
  java -server -Xms512m -Xmx2g -Dfile.encoding=UTF-8 -Djava.awt.headless=true -Duser.timezone=Asia/Ho_Chi_Minh -cp "dist/vutrunrobear.jar:lib/*" server.ServerManager
  ```
- **Build lại từ `src/` (nếu không dùng NetBeans/Ant):**
  - *Windows (PowerShell):*
    ```powershell
    Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName } | Set-Content sources_local.txt -Encoding ASCII
    New-Item -ItemType Directory -Force build/classes | Out-Null
    javac -encoding UTF-8 -source 17 -target 17 -cp "lib/*" -processorpath "lib/*" -d build/classes @sources_local.txt
    jar cfe dist/vutrunrobear.jar server.ServerManager -C build/classes .
    ```
  - *Linux:*
    ```bash
    find src -name '*.java' > /tmp/sources.txt
    mkdir -p build/classes
    javac -encoding UTF-8 -source 17 -target 17 -cp "lib/*" -processorpath "lib/*" -d build/classes @/tmp/sources.txt
    (cd src && find . -type f ! -name '*.java' -exec cp --parents {} ../build/classes/ \;)
    jar cfe dist/vutrunrobear.jar server.ServerManager -C build/classes .
    ```
  *(Lưu ý: Khi chạy trên Windows cần copy tài nguyên `src/icon/bearlogo.png` và `src/manguongame.png` vào `build/classes/` nếu dùng Desktop Control Panel.)*

### 5.2 Chạy Web PHP
- Mở **XAMPP Control Panel** → Start **Apache** và **MySQL**.
- Đảm bảo **Apache `mod_rewrite`** đã bật để `.htaccess` hoạt động đúng (XAMPP mặc định đã bật).
- Truy cập `http://localhost` để kiểm tra.

---

## 6. Bảng cổng & Checklist kiểm tra

| Cổng | Dịch vụ | Mở Firewall ra ngoài? |
| :--- | :--- | :---: |
| `14445/tcp` | Game Server (`ServerManager`) | **Có** (nếu cho người chơi ngoài vào) |
| `80/tcp`, `443/tcp` | Web PHP (Apache) | **Có** (nếu public web) |
| `3306/tcp` | MariaDB / MySQL | **Không** (chỉ để `127.0.0.1` nội bộ) |

### Checklist kiểm tra nhanh trên máy mới
- [ ] `java -version` trả về **17.x**
- [ ] `git --version` hoạt động
- [ ] `php -m` có `pdo_mysql`, `json`, `session`
- [ ] DB `nro` đã import đủ **41 bảng**:
  ```sql
  SELECT COUNT(*) AS total_tables FROM information_schema.tables WHERE table_schema = 'nro';
  ```
- [ ] Game server lắng nghe cổng `14445`:
  - Windows PowerShell: `Test-NetConnection -ComputerName 127.0.0.1 -Port 14445` → `TcpTestSucceeded : True`
  - Linux: `ss -tulpn | grep 14445`
- [ ] Mở `http://localhost` hiển thị trang web bình thường

---

## 7. Lưu ý trong mã nguồn gốc
- Hàm `resetNhanQuaHangNgay()` trong `src/server/ServerManager.java` (dòng 263) đang hardcode `jdbc:mysql://localhost:3306/ngocrong` (không ảnh hưởng khi khởi động server, nhưng cần sửa nếu sử dụng chức năng reset nhận quà hằng ngày).
- **Không commit GitHub Personal Access Token thật** vào file trong repo; chỉ dùng khi gắn `git remote`.
