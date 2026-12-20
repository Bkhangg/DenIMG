# DenIMG

**Tách nền, làm mờ nền & nâng cao ảnh bằng AI — nhỏ gọn, miễn phí, không quảng cáo.**
**Remove backgrounds, blur the background & AI-enhance photos — tiny, free, no ads.**

[![Download APK](https://img.shields.io/badge/⬇_TẢI_APK-v1.11.0-22c55e?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bkhangg/DenIMG/releases/latest/download/DenIMG.apk)
[![Latest release](https://img.shields.io/github/v/release/Bkhangg/DenIMG?style=for-the-badge&label=Release&color=3b82f6)](https://github.com/Bkhangg/DenIMG/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Bkhangg/DenIMG/total?style=for-the-badge&label=Downloads&color=f472b6)](https://github.com/Bkhangg/DenIMG/releases)

[![Android](https://img.shields.io/badge/Android-8.0%2B_%2832%2F64--bit%29-3ddc84?style=flat-square&logo=android&logoColor=white)](#cài-đặt)
[![APK size](https://img.shields.io/badge/APK-~86_KB-8b5cf6?style=flat-square)](#tính-năng)
[![Plain Java](https://img.shields.io/badge/Java-100%25_thuần_%2F_no_AndroidX-ea580c?style=flat-square)](#cấu-trúc-mã-nguồn)
[![No ads](https://img.shields.io/badge/Quảng_cáo-Không_có-ef4444?style=flat-square)](#quyền-riêng-tư)

> **Tiếng Việt** · [English](#english)

---

## Giới thiệu

**DenIMG** là ứng dụng Android nhỏ gọn giúp bạn:

- **Tách nền ảnh** bằng 13 model AI miễn phí trên Hugging Face Spaces (ảnh thật, anime, chân dung, sản phẩm, hoạt hình 3D…), xuất nền trong suốt, trắng, đen, xanh lá (chroma key) hoặc hồng.
- **Làm mờ nền** — chức năng riêng: giữ chủ thể sắc nét, làm mờ chính ảnh gốc phía sau (hiệu ứng xóa phông) với 3 mức Nhẹ / Vừa / Mạnh.
- **Nâng cao ảnh AI 2× / 4× / 6×** bằng Real-ESRGAN (x4 v3 và x4 Plus Anime) để làm nét ảnh cũ, ảnh nhỏ, anime… — và **nâng cao ngay ảnh vừa tách nền** (giữ nguyên nền trong suốt) chỉ bằng một nút.
- **Tùy chọn lưu ảnh**: mặc định vào `Downloads/DenIMG`, có thể chọn thư mục khác trong Cài đặt, và bật **tự động lưu** sau khi tách nền / nâng cao xong.

Không quảng cáo, không theo dõi, không cần đăng ký tài khoản. APK chỉ **~86 KB**, chạy trên **Android 8.0 – 17**, **cả máy 32-bit lẫn 64-bit**.

## Tải APK

[![Download APK](https://img.shields.io/badge/⬇_TẢI_APK_MỚI_NHẤT-v1.11.0_%E2%80%94_DenIMG.apk-22c55e?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bkhangg/DenIMG/releases/latest/download/DenIMG.apk)

Hoặc mở trang [**Releases**](https://github.com/Bkhangg/DenIMG/releases) để tải phiên bản bạn muốn.

### Cài đặt

1. Tải tệp `DenIMG.apk` ở nút trên.
2. Mở tệp vừa tải; nếu máy hỏi, bật **Cài đặt từ nguồn không xác định** cho trình quản lý tệp/trình duyệt.
3. Bấm **Cài đặt**. Yêu cầu: Android 8.0 (API 26) trở lên.
4. Nếu trước đây đã cài bản cũ cùng tên gói `com.bkggds.denimg`, bản mới sẽ được cập nhật đè và giữ nguyên cài đặt.

## Tính năng

### 0. Ba chế độ trên thẻ chính
- **Tách nền** / **Làm mờ nền** / **Nâng cao AI** — chọn bằng thanh 3 mục ngay trên màn hình chính, mỗi chế độ có cài đặt riêng (model tách nền, mức phóng to hoặc độ mạnh làm mờ). Hàng tùy chọn có chiều cao cố định nên khi chuyển chế độ, các thẻ và nút bên dưới **không bị nhảy/đẩy xuống**.
- Khi chạy tách nền, làm mờ nền hoặc nâng cao: khung xem trước có **hiệu ứng quét sáng từ trên xuống** kèm dòng trạng thái nổi (công việc • giai đoạn • số giây) — không che màn hình bằng hộp thoại.

### 1. Tách nền bằng AI
- **13 model** chọn ngay trong ứng dụng:
  - **Tự động – BiRefNet V2** (đa năng, chất lượng cao; tự chuyển sang BRIA RMBG 1.4 nếu GPU hết hạn mức).
  - **Nhanh – BRIA RMBG 1.4** (~10–20 giây, viền nét cho ảnh thật, sản phẩm, chân dung, anime, cartoon).
  - **Anime – ISNet Anime (rembg)** và **Anime – SkyTNT ISNet Anime** (chuyên anime, manga, tranh nhân vật).
  - **Cartoon / 3D – BiRefNet**, **Chân dung – BiRefNet Portrait**, **Chi tiết nhỏ – BiRefNet DIS**, **Nhanh – BiRefNet Lite**.
  - **Ảnh thật – InSPyReNet (GPU)**.
  - **Nhanh – ISNet General**, **Nhẹ – U2Net**, **Người – U2Net Human Seg**, **Siêu nhẹ – Silueta**.
- Tự động thử máy chủ dự phòng nếu Space chính bận, báo lỗi rõ ràng bằng tiếng Việt / English.
- So sánh **Ảnh gốc / Kết quả** ngay trên khung xem trước; khi đã phóng to, chuyển qua lại giữa ảnh gốc và kết quả (hoặc đổi nền xuất) vẫn giữ nguyên vùng đang xem.
- Chưa có ảnh? Chạm thẳng vào khung xem trước (hoặc nút "Chạm để chọn ảnh") để mở trình chọn ảnh.

### 2. Nền xuất (khi tách nền)
5 lựa chọn chỉ bằng một chạm:
- **Trong suốt** (PNG có alpha)
- **Trắng**
- **Đen**
- **Xanh lá (chroma key)** — thuận tiện dựng video
- **Hồng**

### 3. Làm mờ nền (chức năng riêng)
- Chọn chế độ **Làm mờ nền** trên thẻ chính rồi bấm nút **Làm mờ nền**: AI tách chủ thể, sau đó ứng dụng ghép chủ thể sắc nét lên chính ảnh gốc được làm mờ và phủ tối nhẹ.
- 3 mức **Nhẹ / Vừa / Mạnh** ngay trên thẻ chính (lưu lại cho lần sau).
- Hoạt động với cả 13 model tách chủ thể (mặc định Tự động – BiRefNet V2, tự chuyển BRIA RMBG 1.4 khi GPU hết hạn mức).

### 4. Nâng cao ảnh AI 2× / 4× / 6×
- 2 model Real-ESRGAN: **RealESRGAN x4 v3** (ảnh thật, chân dung, sản phẩm, phong cảnh) và **RealESRGAN x4 Plus Anime** (anime, manga, tranh vẽ).
- Chọn mức phóng to **2× / 4× / 6×** ngay trên thẻ chính.
- Ảnh lớn hơn 600 px được thu gọn còn tối đa 600 px trước khi AI phóng to để xử lý nhanh; kết quả tối đa **3600 px** cạnh dài.
- Mức **6×** = AI phóng to 4× rồi nội suy 1,5× trong ứng dụng (6× = 4× × 1,5).
- Hiển thị tiến trình theo giai đoạn ngay trên khung ảnh (chuẩn bị ảnh → tải lên → AI xử lý → tải kết quả), báo thời gian và kích thước ảnh trước/sau.
- **Nâng cao ngay sau khi tách nền**: khi đã có kết quả tách nền, nút **“Nâng cao 4×”** (theo mức phóng to đang chọn) xuất hiện cạnh “Lưu PNG” / “Chia sẻ” — bấm là AI nâng cao chính ảnh đã tách nền và **giữ nguyên vùng trong suốt** (alpha).

### 5. Xem, lưu & chia sẻ
- Khung xem trước có checkerboard trung tính, luôn đọc rõ chữ gợi ý dù chọn nền gì.
- **Chạm đúp**, **chụm 2 ngón** hoặc nút kính lúp để phóng to; nút căn vừa để về mặc định.
- **Lưu PNG** vào `Downloads/DenIMG/denimg_YYYYMMDD_HHMMSS.png` (mặc định), hoặc **thư mục tự chọn** trong Cài đặt (qua trình chọn thư mục của Android).
- **Chia sẻ** ảnh qua bất kỳ ứng dụng nào trên máy.
- **Tự động lưu**: bật trong Cài đặt để ảnh tự lưu vào thư mục đã chọn ngay sau khi tách nền, nâng cao hoặc nâng cao ảnh đã tách nền xong; tắt (mặc định) thì chỉ lưu khi bấm “Lưu PNG”.
- Thông báo trạng thái rõ ràng (thành công / cảnh báo / lỗi) bằng tiếng Việt hoặc English.

### 6. Giao diện & ngôn ngữ
- Ngăn **Cài đặt**: **Ngôn ngữ**, **Giao diện** và mục **LƯU ẢNH** (thư mục lưu mặc định `Downloads/DenIMG` / chọn thư mục khác, bật–tắt tự động lưu) đều dạng **ô chọn (select)** dễ chạm — bấm vào mở bảng chọn có dấu tích.
- Giao diện **Tối dịu mắt / Sáng dịu mắt / Theo hệ thống**; ngôn ngữ **Tiếng Việt / English / Theo hệ thống**.
- Dòng **"Build with ❤️ by BKggDs"** căn giữa dưới màn hình chính.
- Icon nét mảnh rõ ràng, nút lớn dễ chạm, không có màn hình rườm rà.

## Quyền riêng tư

- Không quảng cáo, không analytics, không thu thập dữ liệu.
- Ảnh chỉ được gửi tới các **Hugging Face Spaces công khai** để xử lý và trả kết quả; ứng dụng không có máy chủ riêng.
- Kết quả được lưu hoàn toàn trên máy bạn (`Downloads/DenIMG` hoặc thư mục bạn chọn trong Cài đặt).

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

### v1.11.0 — 20/12/2026
- **Bố cục ổn định khi chuyển chức năng**: gộp hàng nền xuất / mức phóng to / độ mạnh làm mờ vào cùng một ô tùy chọn cố định chiều cao (mô tả model luôn 3 dòng), nên khi chuyển **Tách nền ↔ Làm mờ nền ↔ Nâng cao AI** các nút và trạng thái bên dưới không bị đẩy lên/xuống; hàng nền xuất mờ đi khi không áp dụng.
- **Nâng cao ngay ảnh đã tách nền**: thêm nút **“Nâng cao 4×”** (theo mức 2×/4×/6× đang chọn) ở hàng nút kết quả sau khi tách nền — AI nâng cao chính ảnh đã tách và giữ nguyên nền trong suốt (alpha).
- **Thư mục lưu ảnh**: mặc định chuyển sang `Downloads/DenIMG`; vào **Cài đặt → LƯU ẢNH** để chọn thư mục khác bằng trình chọn thư mục của Android, hoặc quay lại mặc định.
- **Tự động lưu**: tùy chọn **Bật / Tắt** trong Cài đặt — khi bật, ảnh tự lưu vào thư mục đã chọn sau khi tách nền, làm mờ nền, nâng cao hoặc nâng cao ảnh đã tách nền xong (kèm dòng trạng thái “Đã tự động lưu vào …”).
- Giữ lại các thay đổi 1.10.0: so sánh trước/sau giữ nguyên zoom, chạm khung xem trước để chọn ảnh, gỡ dòng ghi công trùng trong ngăn Cài đặt.

### v1.10.0 — 20/12/2026
- **So sánh trước/sau không bị nhảy**: khi đã zoom, chuyển Ảnh gốc ↔ Kết quả, đổi nền xuất hoặc khi kết quả mới hiện ra vẫn giữ nguyên mức zoom và vị trí đang xem; chọn ảnh mới mới đưa về vừa khung.
- **Chạm khung xem trước để thêm ảnh**: khi chưa có ảnh, chạm vào vùng hiển thị ảnh (có gợi ý "Chạm để chọn ảnh") để mở trình chọn ảnh.
- Bỏ dòng **"Build with ❤️ by BKggDs"** trùng lặp trong ngăn Cài đặt (vẫn giữ dòng ghi công căn giữa ở cuối màn hình chính); cập nhật phiên bản trong ngăn Cài đặt thành 1.10.0.

### v1.9.0 — 19/12/2026
- **Hiệu ứng quét (scanning) từ trên xuống** trên khung xem trước khi tách nền, làm mờ nền hoặc nâng cao AI, kèm dòng trạng thái nổi gọn (công việc • giai đoạn • số giây) thay cho hộp thoại chặn.
- **Làm mờ nền trở thành chức năng riêng** (thanh 3 chế độ: Tách nền / Làm mờ nền / Nâng cao AI) với 3 mức Nhẹ / Vừa / Mạnh; hàng nền xuất khi tách nền gọn còn 5 lựa chọn.
- **Ngôn ngữ & Giao diện** trong ngăn Cài đặt được thiết kế lại thành ô chọn (select) dễ chạm, mở bảng chọn có dấu tích.
- Thêm dòng **"Build with ❤️ by BKggDs"** căn giữa dưới màn hình chính (và trong ngăn Cài đặt).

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

**DenIMG** is a tiny, ad-free Android app with three modes — **remove background** (13 free AI models, export transparent / white / black / green-screen / pink), **blur background** (its own mode, with light / medium / strong blur behind the sharp subject), and **AI enhance 2× / 4× / 6×** with Real-ESRGAN (x4 v3 and x4 Plus Anime).

[![Download APK](https://img.shields.io/badge/⬇_DOWNLOAD_APK-v1.11.0-22c55e?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bkhangg/DenIMG/releases/latest/download/DenIMG.apk)

### Highlights
- **Three modes** on the main card: Remove bg / Blur bg / Enhance, each with its own settings. The options area has a fixed height (model description always 3 lines), so switching modes never shifts the buttons/status below; the export-background row dims when it doesn't apply.
- **Scanning animation**: a light sweep runs top-to-bottom over the preview while removing, blurring or enhancing, with a compact progress pill (job • stage • seconds) and no blocking dialog.
- **13 background-removal models**: BiRefNet V2, BRIA RMBG 1.4, ISNet Anime (rembg & SkyTNT), BiRefNet (general / portrait / DIS / lite), InSPyReNet, ISNet General, U2Net, U2Net Human Seg, Silueta.
- **5 export backgrounds** for remove-bg cut-outs: transparent, white, black, green (chroma key) and pink.
- **Blur background** as a separate feature: the AI cuts out the subject, then the app composites it over a softly blurred, slightly dimmed copy of the original photo. Pick Light / Medium / Strong (remembered).
- **AI enhance 2× / 4× / 6×**: RealESRGAN x4 v3 (real photos) and RealESRGAN x4 Plus Anime (anime/illustrations). Photos above 600 px are shrunk to 600 px for speed; results go up to 3600 px. 6× = AI 4× + local 1.5× interpolation.
- **Settings** has language, appearance and a **SAVING** section (save folder, auto-save) as easy-to-tap select fields that open a check-marked picker; centered **“Build with ❤️ by BKggDs”** credit at the bottom of the main screen only.
- **Enhance right after background removal**: once a cut-out result is ready, an **“Enhance 4×”** button (matching the chosen 2×/4×/6× level) appears beside Save PNG / Share and upscales the cut-out while keeping its transparent alpha.
- **Save folder & auto-save**: images default to `Downloads/DenIMG`; pick another folder via Android's folder picker in Settings, and toggle **Auto-save** on to save automatically after removing a background, blurring, enhancing, or enhancing a cut-out.
- **Zoom-preserving before/after comparison**: when zoomed in, toggling Original / Result, changing export background, or getting a new result keeps the same zoom and pan; picking a new image resets to fit.
- **Tap the empty preview** (with the “Tap to choose an image” hint) to open the image picker when no image is loaded.
- Save PNG to `Downloads/DenIMG/denimg_YYYYMMDD_HHMMSS.png` (or your chosen folder), share, compare original/result, pinch/double-tap zoom.
- Vietnamese / English and dark / light / system theme.
- **Android 8.0+ (API 26)**, works on **32-bit and 64-bit** devices, APK ~86 KB, 100 % plain Java + Android framework (no AndroidX, no Kotlin, no Gradle, no native libs), no ads, no tracking.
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
