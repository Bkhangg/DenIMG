# DenIMG

**Tách nền, làm mờ nền & nâng cao ảnh bằng AI — nhỏ gọn, miễn phí, không quảng cáo.**
**Remove backgrounds, blur the background & AI-enhance photos — tiny, free, no ads.**

[![Download APK](https://img.shields.io/badge/⬇_TẢI_APK-v1.8.0-22c55e?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bkhangg/DenIMG/releases/latest/download/DenIMG.apk)
[![Latest release](https://img.shields.io/github/v/release/Bkhangg/DenIMG?style=for-the-badge&label=Release&color=3b82f6)](https://github.com/Bkhangg/DenIMG/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Bkhangg/DenIMG/total?style=for-the-badge&label=Downloads&color=f472b6)](https://github.com/Bkhangg/DenIMG/releases)

[![Android](https://img.shields.io/badge/Android-8.0%2B_%2832%2F64--bit%29-3ddc84?style=flat-square&logo=android&logoColor=white)](#cài-đặt)
[![APK size](https://img.shields.io/badge/APK-~84_KB-8b5cf6?style=flat-square)](#tính-năng)
[![Plain Java](https://img.shields.io/badge/Java-100%25_thuần_%2F_no_AndroidX-ea580c?style=flat-square)](#cấu-trúc-mã-nguồn)
[![No ads](https://img.shields.io/badge/Quảng_cáo-Không_có-ef4444?style=flat-square)](#quyền-riêng-tư)

> **Tiếng Việt** · [English](#english)

---

## Giới thiệu

**DenIMG** là ứng dụng Android nhỏ gọn giúp bạn:

- **Tách nền ảnh** bằng 13 model AI miễn phí trên Hugging Face Spaces (ảnh thật, anime, chân dung, sản phẩm, hoạt hình 3D…).
- **Làm mờ nền** phía sau chủ thể (hiệu ứng chân dung xóa phông) hoặc xuất nền trong suốt, trắng, đen, xanh lá (chroma key), hồng.
- **Nâng cao ảnh AI 2× / 4× / 6×** bằng Real-ESRGAN (x4 v3 và x4 Plus Anime) để làm nét ảnh cũ, ảnh nhỏ, anime…

Không quảng cáo, không theo dõi, không cần đăng ký tài khoản. APK chỉ **~84 KB**, chạy trên **Android 8.0 – 17**, **cả máy 32-bit lẫn 64-bit**.

## Tải APK

[![Download APK](https://img.shields.io/badge/⬇_TẢI_APK_MỚI_NHẤT-v1.8.0_%E2%80%94_DenIMG.apk-22c55e?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bkhangg/DenIMG/releases/latest/download/DenIMG.apk)

Hoặc mở trang [**Releases**](https://github.com/Bkhangg/DenIMG/releases) để tải phiên bản bạn muốn.

### Cài đặt

1. Tải tệp `DenIMG.apk` ở nút trên.
2. Mở tệp vừa tải; nếu máy hỏi, bật **Cài đặt từ nguồn không xác định** cho trình quản lý tệp/trình duyệt.
3. Bấm **Cài đặt**. Yêu cầu: Android 8.0 (API 26) trở lên.
4. Nếu trước đây đã cài bản cũ cùng tên gói `com.bkggds.denimg`, bản mới sẽ được cập nhật đè và giữ nguyên cài đặt.

## Tính năng

### 1. Tách nền bằng AI
- **13 model** chọn ngay trong ứng dụng:
  - **Tự động – BiRefNet V2** (đa năng, chất lượng cao; tự chuyển sang BRIA RMBG 1.4 nếu GPU hết hạn mức).
  - **Nhanh – BRIA RMBG 1.4** (~10–20 giây, viền nét cho ảnh thật, sản phẩm, chân dung, anime, cartoon).
  - **Anime – ISNet Anime (rembg)** và **Anime – SkyTNT ISNet Anime** (chuyên anime, manga, tranh nhân vật).
  - **Cartoon / 3D – BiRefNet**, **Chân dung – BiRefNet Portrait**, **Chi tiết nhỏ – BiRefNet DIS**, **Nhanh – BiRefNet Lite**.
  - **Ảnh thật – InSPyReNet (GPU)**.
  - **Nhanh – ISNet General**, **Nhẹ – U2Net**, **Người – U2Net Human Seg**, **Siêu nhẹ – Silueta**.
- Tự động thử máy chủ dự phòng nếu Space chính bận, báo lỗi rõ ràng bằng tiếng Việt / English.
- So sánh **Ảnh gốc / Kết quả** ngay trên khung xem trước.

### 2. Nền xuất (khi tách nền)
6 lựa chọn chỉ bằng một chạm:
- **Trong suốt** (PNG có alpha)
- **Trắng**
- **Đen**
- **Xanh lá (chroma key)** — thuận tiện dựng video
- **Hồng**
- **Làm mờ nền** — giữ chủ thể sắc nét, phía sau là chính bức ảnh gốc được làm mờ và phủ tối nhẹ để chủ thể nổi bật.

### 3. Nâng cao ảnh AI 2× / 4× / 6×
- 2 model Real-ESRGAN: **RealESRGAN x4 v3** (ảnh thật, chân dung, sản phẩm, phong cảnh) và **RealESRGAN x4 Plus Anime** (anime, manga, tranh vẽ).
- Chọn mức phóng to **2× / 4× / 6×** ngay trên thẻ chính.
- Ảnh lớn hơn 600 px được thu gọn còn tối đa 600 px trước khi AI phóng to để xử lý nhanh; kết quả tối đa **3600 px** cạnh dài.
- Mức **6×** = AI phóng to 4× rồi nội suy 1,5× trong ứng dụng (6× = 4× × 1,5).
- Hiển thị tiến trình theo giai đoạn (chuẩn bị ảnh → tải lên → AI xử lý → tải kết quả), báo thời gian và kích thước ảnh trước/sau.

### 4. Xem, lưu & chia sẻ
- Khung xem trước có checkerboard trung tính, luôn đọc rõ chữ gợi ý dù chọn nền gì.
- **Chạm đúp**, **chụm 2 ngón** hoặc nút kính lúp để phóng to; nút căn vừa để về mặc định.
- **Lưu PNG** vào `Pictures/DenIMG/denimg_YYYYMMDD_HHMMSS.png`.
- **Chia sẻ** ảnh qua bất kỳ ứng dụng nào trên máy.
- Thông báo trạng thái rõ ràng (thành công / cảnh báo / lỗi) bằng tiếng Việt hoặc English.

### 5. Giao diện & ngôn ngữ
- Giao diện **Tối dịu mắt / Sáng dịu mắt / Theo hệ thống**.
- **Tiếng Việt / English / Theo hệ thống**.
- Icon nét mảnh rõ ràng, nút lớn dễ chạm, không có màn hình rườm rà.

## Quyền riêng tư

- Không quảng cáo, không analytics, không thu thập dữ liệu.
- Ảnh chỉ được gửi tới các **Hugging Face Spaces công khai** để xử lý và trả kết quả; ứng dụng không có máy chủ riêng.
- Kết quả được lưu hoàn toàn trên máy bạn (`Pictures/DenIMG`).

## Lưu ý khi dùng

- Cần **Internet** để gọi các model AI.
- Các Space miễn phí có thể **bận, ngủ hoặc hết hạn mức GPU** — ứng dụng tự chuyển sang Space/model dự phòng khi có thể; nếu vẫn lỗi, hãy thử lại sau ít phút hoặc chọn model khác.
- **Tốc độ** phụ thuộc hàng đợi của Space (thường 5–40 giây; Anime 4× có thể lâu hơn).
- Ảnh kết quả phụ thuộc chất lượng model gốc; một số ảnh quá phức tạp có thể cần thử model khác.

## Ghi công các AI & dịch vụ sử dụng

DenIMG chỉ là "người gọi" (client) tới các model mã nguồn mở / miễn phí được công khai trên Hugging Face Spaces. Toàn bộ công sức huấn luyện và vận hành model thuộc về các tác giả dưới đây:

### Tách nền (Background Removal)
| Model / Công nghệ | Tác giả / Dự án | Nguồn |
|---|---|---|
| **BiRefNet** (general, portrait, DIS, lite), **BiRefNet V2** | ZhengPeng7 (ViTMatte/BiRefNet) | [github.com/ZhengPeng7/BiRefNet](https://github.com/ZhengPeng7/BiRefNet) · Space [not-lain/background-removal](https://huggingface.co/spaces/not-lain/background-removal) |
| **BRIA RMBG 1.4** | BRIA AI | [huggingface.co/briaai/RMBG-1.4](https://huggingface.co/briaai/RMBG-1.4) · Space [briaai/BRIA-RMBG-1.4](https://huggingface.co/spaces/briaai/BRIA-RMBG-1.4) |
| **rembg** (ISNet Anime, ISNet General, BiRefNet, U2Net, U2Net Human Seg, Silueta) | Daniel Gatis | [github.com/danielgatis/rembg](https://github.com/danielgatis/rembg) · Space [KenjieDec/RemBG](https://huggingface.co/spaces/KenjieDec/RemBG) |
| **anime-segmentation** (ISNet Anime) | SkyTNT | [github.com/SkyTNT/anime-segmentation](https://github.com/SkyTNT/anime-segmentation) · Space [skytnt/anime-remove-background](https://huggingface.co/spaces/skytnt/anime-remove-background) |
| **InSPyReNet** | plemeri (Kim et al.) | [github.com/plemeri/InSPyReNet](https://github.com/plemeri/InSPyReNet) · Space [gokaygokay/InSPyReNet-RemBG](https://huggingface.co/spaces/gokaygokay/InSPyReNet-RemBG) |

### Nâng cao ảnh (Image Upscaling)
| Model / Công nghệ | Tác giả / Dự án | Nguồn |
|---|---|---|
| **Real-ESRGAN x4 v3** (`realesr-general-x4v3`) & **RealESRGAN x4 Plus Anime** (`RealESRGAN_x4plus_anime_6B`) & **RealESRGAN x4plus** | Xintao Wang (xinntao) và cộng sự | [github.com/xinntao/Real-ESRGAN](https://github.com/xinntao/Real-ESRGAN) |
| Space **Image Upscaler** | TheMaisk | [themaisk/themaisk-image-upscaler](https://huggingface.co/spaces/themaisk/themaisk-image-upscaler) |
| Space **Real-ESRGAN Restoration** | ok25020 | [ok25020/real-esrgan-restoration](https://huggingface.co/spaces/ok25020/real-esrgan-restoration) |
| Space **Real-ESRGAN Demo** | guetlzy | [guetlzy/real-esrgan-demo](https://huggingface.co/spaces/guetlzy/real-esrgan-demo) |

### Hạ tầng & công cụ
- **[Hugging Face Spaces](https://huggingface.co/spaces)** & **[Gradio](https://github.com/gradio-app/gradio)** — nền tảng chạy và giao tiếp với các model trên.
- **Android SDK** (aapt2, d8, apksigner) — biên dịch, đóng gói và ký APK.

> DenIMG không sở hữu model, không có liên kết chính thức với các tác giả trên và không bán bất kỳ dịch vụ nào. Nếu bạn là tác giả và muốn điều chỉnh cách ghi công hoặc gỡ liên kết, hãy mở Issue trên repo này.

## Cấu trúc mã nguồn

```
DenIMG/
├── AndroidManifest.xml              # package com.bkggds.denimg, minSdk 26, targetSdk 36
├── app.properties                   # versionCode / versionName
├── java/com/bkggds/denimg/
│   ├── MainActivity.java            # toàn bộ giao diện, xử lý ảnh, xuất PNG, chia sẻ
│   ├── Models.java                  # danh sách 13 model tách nền + lời gọi tương ứng
│   ├── GradioClient.java            # client giao tiếp các Hugging Face Space tách nền
│   ├── EnhanceClient.java           # client nâng cao ảnh Real-ESRGAN (2×/4×/6×)
│   ├── ZoomImageView.java           # khung ảnh zoom / chụm / chạm đúp
│   └── L.java                       # ngôn ngữ & giao diện tối/sáng
└── res/                             # icon vector, theme, màu sắc
```

- **Java thuần + Android framework**, không AndroidX, không Kotlin, không Gradle, không thư viện native → APK cực nhẹ và chạy được trên mọi kiến trúc (32-bit & 64-bit).
- Nếu muốn tự build: dùng Android SDK build-tools (`aapt2`, `javac`, `d8`, `apksigner`) với `android.jar` (API 36), hoặc tạo một dự án Gradle tối giản trỏ tới thư mục `java/` và `res/`.

## Nhật ký thay đổi

### v1.8.0 — 19/12/2026
- Thêm nền **Làm mờ nền** phía sau chủ thể khi tách nền.
- Thêm mức phóng to **2× / 4× / 6×** cho Nâng cao AI (6× = AI 4× + nội suy 1,5×, kết quả tối đa 3600 px).
- Sửa **icon bị thiếu** (menu, đóng, dấu tích, căn khung ảnh…).
- Sửa **màu chữ gợi ý khó đọc** khi chọn nền xanh/hồng — khung chờ luôn dùng checkerboard trung tính; tăng độ tương phản cho cả giao diện tối và sáng.
- APK **universal**, cài được trên thiết bị 32-bit.

### v1.7.1
- Giao diện chính gọn: công tắc chế độ + ô chọn model + nút chính; thêm chế độ **Nâng cao AI** với 2 model Real-ESRGAN.

---

## English

**DenIMG** is a tiny, ad-free Android app that removes image backgrounds with 13 free AI models, exports transparent / white / black / green-screen / pink or **blurred** backgrounds, and upscales photos **2× / 4× / 6×** with Real-ESRGAN (x4 v3 and x4 Plus Anime).

[![Download APK](https://img.shields.io/badge/⬇_DOWNLOAD_APK-v1.8.0-22c55e?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bkhangg/DenIMG/releases/latest/download/DenIMG.apk)

### Highlights
- **13 background-removal models**: BiRefNet V2, BRIA RMBG 1.4, ISNet Anime (rembg & SkyTNT), BiRefNet (general / portrait / DIS / lite), InSPyReNet, ISNet General, U2Net, U2Net Human Seg, Silueta.
- **6 export backgrounds** for cut-outs: transparent, white, black, green (chroma key), pink, and **blur** (the original photo blurred behind the sharp subject).
- **AI enhance 2× / 4× / 6×**: RealESRGAN x4 v3 (real photos) and RealESRGAN x4 Plus Anime (anime/illustrations). Photos above 600 px are shrunk to 600 px for speed; results go up to 3600 px. 6× = AI 4× + local 1.5× interpolation.
- Save PNG to `Pictures/DenIMG/denimg_YYYYMMDD_HHMMSS.png`, share, compare original/result, pinch/double-tap zoom.
- Vietnamese / English and dark / light / system theme.
- **Android 8.0+ (API 26)**, works on **32-bit and 64-bit** devices, APK ~84 KB, 100 % plain Java + Android framework (no AndroidX, no Kotlin, no Gradle, no native libs), no ads, no tracking.
- Requires Internet: processing runs on free public Hugging Face Spaces (may be busy or out of free GPU quota; the app falls back to backup Spaces/models when available).

### Credits
All AI models and Spaces belong to their respective authors:

- **BiRefNet / BiRefNet V2** — ZhengPeng7 ([GitHub](https://github.com/ZhengPeng7/BiRefNet)); Space by not-lain.
- **BRIA RMBG 1.4** — BRIA AI ([GitHub](https://github.com/briaai/BRIA-RMBG-1.4)); Space by briaai.
- **rembg** (ISNet, U2Net, BiRefNet, Silueta) — Daniel Gatis ([GitHub](https://github.com/danielgatis/rembg)); Space by KenjieDec.
- **anime-segmentation** — SkyTNT ([GitHub](https://github.com/SkyTNT/anime-segmentation)); Space by skytnt.
- **InSPyReNet** — plemeri ([GitHub](https://github.com/plemeri/InSPyReNet)); Space by gokaygokay.
- **Real-ESRGAN** (realesr-general-x4v3, RealESRGAN_x4plus_anime_6B, RealESRGAN_x4plus) — Xintao Wang / xinntao ([GitHub](https://github.com/xinntao/Real-ESRGAN)); Spaces by TheMaisk, ok25020 and guetlzy.
- **Hugging Face Spaces** & **Gradio** — hosting and API layer.
- **Android SDK** (aapt2, d8, apksigner) — build & signing tools.

Made with ♥ by **BKggDs** ([@Bkhangg](https://github.com/Bkhangg)). DenIMG is an independent client, not affiliated with or endorsed by the model authors or Space owners.
