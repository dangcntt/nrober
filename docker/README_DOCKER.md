# Docker Build Environment cho `nrober-pk9r` (Unity `2022.3.62f1`)

Bộ Docker này đóng gói sẵn môi trường biên dịch **headless** cho **Windows (`.exe`)**, **Android (`.apk`/`.aab` IL2CPP)** và **iOS Xcode Project (IL2CPP)** — kèm sẵn **Static IL Weaver** (không dùng `MonoHook`).

> **Lưu ý thực tế:**
> - Docker chỉ dùng để **build từ dòng lệnh** (bạn sửa code C# trên máy bằng VS Code / Rider / IDE nhẹ rồi chạy 1 lệnh Docker). Không thay thế cửa sổ Unity Editor GUI để bấm Play xem trực tiếp.
> - **RAM khuyến nghị:** từ **16 GB** trở lên (đặc biệt khi build Android/iOS IL2CPP). Máy chỉ có 8 GB RAM nên chạy trên máy khỏe hơn, VPS Linux build server, hoặc GitHub Actions thay vì cài Docker Desktop nặng máy.
> - **Image Unity CI chính thức** (đã xác minh trên Docker Hub):
>   - `unityci/editor:ubuntu-2022.3.62f1-windows-mono-4` (`~4.84 GB`)
>   - `unityci/editor:ubuntu-2022.3.62f1-android-4` (`~6.42 GB`) — có sẵn Android SDK, NDK, OpenJDK, Gradle
>   - `unityci/editor:ubuntu-2022.3.62f1-ios-4` (`~5.36 GB`) — xuất thư mục Xcode project (`Builds/iOS/`)
> - **Xuất `.ipa` iOS:** vẫn cần bước cuối mở `Builds/iOS/` trên **macOS + Xcode** (hoặc GitHub Actions `macos-latest`) để compile & ký chứng chỉ Apple.

## 1. Chuẩn bị license Unity
1. Sao chép `.env.docker.example` thành `.env.docker`.
2. Chọn 1 trong 2 cách cấp license:
   - **Cách khuyên dùng:** Đặt file `Unity_lic.ulf` vào `docker/license/Unity_lic.ulf`.
   - **Hoặc:** Điền `UNITY_LICENSE` (nội dung XML) hoặc `UNITY_EMAIL` + `UNITY_PASSWORD` (+ `UNITY_SERIAL` nếu có) trong `.env.docker`.

*(File `.env.docker`, `docker/license/*.ulf`, `*.keystore` đều đã nằm trong `.gitignore`.)*

## 2. Lệnh build (chạy tại thư mục gốc `nrober-pk9r`)

```bash
# Build Windows 64-bit (Mono) -> Builds/Win64/DragonBoy.exe
docker compose run --rm build-windows

# Build Android APK (IL2CPP) -> Builds/Android/DragonBoy.apk
docker compose run --rm build-android

# Build iOS Xcode Project (IL2CPP, không MonoHook) -> Builds/iOS/
docker compose run --rm build-ios
```

Mỗi nền tảng có riêng 1 named volume cache (`unity_library_*`) nên từ lần build thứ 2 sẽ nhanh hơn nhiều.
