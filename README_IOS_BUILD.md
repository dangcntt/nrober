# `nrober-pk9r` — Dragonboy CommunityMod (Static IL Weaving, hỗ trợ iOS + Android IL2CPP + PC)

Project tách riêng khỏi server (`d:\MinhDangDev\nrober`).
Nguồn gốc: `https://github.com/pk9r/Dragonboy` (giấy phép **GNU AGPLv3**).

## 1. Nâng cấp chính đã thực hiện để build được iOS & Android IL2CPP
- **Gỡ bỏ hoàn toàn phụ thuộc runtime `MonoHook` ở bản build Player** (vì iOS cấm sửa mã máy lúc chạy / W^X AOT):
  - `Assets/MonoHook/MisakaMikotoTech.MonoHook.asmdef`: chỉ biên dịch trong **Unity Editor** (`includePlatforms: ["Editor"]`).
  - 3 constructor hook (`Panel`, `GamePad`, `BackgroudEffect`): chuyển sang gọi trực tiếp ở cuối constructor (`Mod.GameEventHook.On*Constructed`).
  - 128 method hook còn lại: nâng cấp `Assets/Plugins/PipelineBuild.cs` thành **Static IL Weaver** (dùng `Mono.Cecil` chạy ngay trước bước IL2CPP/Mono), tự động clone thân IL gốc sang `<Method>__orig_<idx>` và ghi lệnh `call` tĩnh trực tiếp — **0 overhead, tương thích 100% iOS / Android IL2CPP / PC**.
  - Unity Editor Play Mode vẫn dùng `MonoHook` như cũ để test nhanh không cần build.
- **Cấu hình Player Settings:**
  - `applicationIdentifier`: `com.nrober.dragonboy` (PC / Android / iOS).
  - `scriptingBackend.Standalone = 0` (**Mono**) để build PC nhanh trên máy không cài C++ Build Tools.
  - `scriptingBackend.Android = 1` (**IL2CPP**) & iOS mặc định **IL2CPP ARM64**.

## 2. Cấu hình IP Server
Hiện đã trỏ sẵn về server local **`127.0.0.1:14445`**:
- `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/Mod/R/Strings.cs` → `DEFAULT_IP_SERVERS`
- `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/GameMidlet.cs` → `IP`, `PORT`
- `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/ServerListScreen.cs` → `smartPhoneVN`, `javaVN`, `linkGetHost`, `linkweb`

> Khi build APK/IPA test trên điện thoại thật, đổi `127.0.0.1` sang **IP LAN** của PC hoặc **IP VPS**.

## 3. Build Android (`.apk`) & iOS (`.ipa`) qua GitHub Actions
File workflow đã tạo sẵn tại `ci/build-ios-android.yml`.
1. Tạo repo GitHub riêng của bạn và push thư mục `d:\MinhDangDev\nrober-pk9r` lên.
2. Vào **GitHub Repo → Settings → Secrets and variables → Actions**, thêm 3 secret:
   - `UNITY_LICENSE` (nội dung file license Unity Personal)
   - `UNITY_EMAIL`
   - `UNITY_PASSWORD`
3. Khi push code (hoặc bấm **Run workflow**), GitHub tự build song song:
   - **Android APK (IL2CPP ARM64/ARMv7)** → tải ở mục **Artifacts**
   - **iOS Xcode Project (IL2CPP ARM64)** → mở trên macOS/Xcode hoặc thêm bước archive/codesign để xuất `.ipa` cài bằng chứng chỉ Apple / AltStore / Sideloadly / ESign.
