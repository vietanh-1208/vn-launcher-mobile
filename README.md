# VN Launcher Mobile (Demo v1.0.0)

Launcher Minecraft: Java Edition cho Android (bản **Demo v1.0.0**), giao diện trắng – xanh lá theo phong cách VN Launcher PC, Việt hóa đầy đủ, kết hợp lõi xử lý **Rust (`vn-core`)** qua JNI và lõi chạy Minecraft Java kế thừa từ mã nguồn mở **Zalith Launcher 2**.

> **Lưu ý:** Đây là bản **Demo v1.0.0** để trải nghiệm sớm trên Android, chưa phải bản hoàn thiện cuối cùng. Mọi lỗi và góp ý sẽ tiếp tục được cập nhật ở các phiên bản sau.

## Nguồn gốc & Minh bạch mã nguồn mở

- **Lõi chạy Minecraft Java trên Android** (JVM, LWJGL, quản lý phiên bản, điều khiển cảm ứng): kế thừa từ mã nguồn mở **[Zalith Launcher 2](https://github.com/ZalithLauncher/ZalithLauncher2)** theo giấy phép **GNU GPLv3**.
- **Đồ họa**: sử dụng **MobileGlues** (GNU LGPL-2.1) để dịch OpenGL sang OpenGL ES cho FPS cao trên Android.
- **Kho nội dung**: tìm kiếm và tải trực tiếp Mod, Resource Pack, Shader từ API công khai của **Modrinth** và **CurseForge**.
- **Phần phát triển riêng cho VN Launcher Mobile**:
  - Giao diện mới bằng **Jetpack Compose** (`ZalithLauncher/src/main/java/vn/launcher/mobile/`) theo phong cách trắng – xanh của bản PC, hỗ trợ chuyển nhanh tiếng Việt / tiếng Anh.
  - Thư viện native **Rust** (`vn-core/`, biên dịch thành `libvn_core.so` cho `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) kết nối qua JNI (`VnCoreNative`).

## Tính năng chính (Demo v1.0.0)

- **Quản lý phiên bản (Instance)**: tải Minecraft Vanilla / Fabric / NeoForge / Forge, chọn phiên bản nhanh, **nút Xoá phiên bản** kèm xác nhận.
- **Tài khoản**: hỗ trợ tạo tài khoản **Offline (Local)** và đăng nhập **Microsoft (Device Code)**, hiển thị danh sách tài khoản trực quan và chuyển đổi nhanh.
- **Mục Server nổi bật**: tải danh sách server (`featured_servers.json`) và tự động đồng bộ vào `servers.dat` khi vào game.
- **Tối ưu 1 chạm**: tự chỉnh RAM phù hợp máy, chọn renderer **MobileGlues**, giảm tỷ lệ độ phân giải 75% (có thanh trượt 50%–100%), tối ưu `options.txt` (6 chunks, tắt bóng/mây, **không khóa FPS**).
- **Kho Mod / Resource Pack / Shader**: tìm kiếm và cài trực tiếp từ Modrinth (ưu tiên bản `release`) và CurseForge.
- **Hỗ trợ thiết bị**: biên dịch đầy đủ 4 kiến trúc `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` (chạy tốt trên cả điện thoại Android và giả lập như LDPlayer / MuMu).

## Hướng dẫn Build

Yêu cầu: Android SDK, NDK, JDK 21, Rust toolchain + `cargo-ndk` (nếu sửa `vn-core`).

```powershell
# 1. (Tuỳ chọn) Build lại lõi Rust vn-core cho 4 ABI Android
cd vn-core
cargo ndk -t arm64-v8a -t armeabi-v7a -t x86 -t x86_64 -o ..\ZalithLauncher\src\main\jniLibs build --release
cd ..

# 2. Build APK Debug
$env:ANDROID_HOME = "C:\Android\Sdk"
.\gradlew.bat :ZalithLauncher:assembleDebug
```

File APK đầu ra: `ZalithLauncher/build/outputs/apk/debug/VNLauncher-Debug-1.0.0.apk`.

## Giấy phép

Dự án này kế thừa mã nguồn từ **Zalith Launcher 2** và được phát hành theo giấy phép **[GNU General Public License v3.0 (GPLv3)](LICENSE)**.
