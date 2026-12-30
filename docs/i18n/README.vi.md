<p align="center">
  <a href="../../README.md">English</a> |
  <strong>Tiếng Việt</strong>
</p>

<p align="center">
  <img src="../../assets/logo.svg" alt="Dynamite : Revival Logo" width="144" />
</p>

<h1 align="center">Dynamite : Revival</h1>

<p align="center">
  <strong>Bản tái dựng 64-bit thuần (<code>arm64-v8a</code>) của game nhịp điệu 3 thanh cho Android hiện đại • Potential Offline • Chế độ tùy biến</strong>
</p>

<p align="center">
  <a href="https://github.com/KiLiSAMEYT/Dynamite-Revival/releases/tag/v0.1"><img src="https://img.shields.io/badge/Release-Dynamite--Revival%200.1-f5f5fa?style=flat-square&amp;labelColor=111116" alt="Release 0.1" /></a>
  <img src="https://img.shields.io/badge/Android-5.0--16%2B%20%7C%20arm64--v8a-3ddc84?style=flat-square&amp;labelColor=111116" alt="Android arm64-v8a" />
  <a href="#install-chart"><img src="https://img.shields.io/badge/Hướng%20dẫn-Install%20Chart%20(.txt)-38bdf8?style=flat-square&amp;labelColor=111116" alt="Install Chart Guide" /></a>
</p>

---

> **Trò chơi gốc:** *Dynamite* — Nhà phát triển gốc: **Tuner Games (TunerGames Ltd.)**  
> **Nền tảng Offline Rating gốc:** **[Jelly-RayTian/dynamite-offline-rating](https://github.com/Jelly-RayTian/dynamite-offline-rating)** — Chỉnh sửa bởi **KiLiSAME**

*Dynamite* là tựa game nhịp điệu 3 thanh (thanh đáy + 2 thanh dọc trái/phải) với các loại note Tap, Chain (vuốt nối) và Hold (giữ). **Dynamite : Revival** là bản tái dựng phi thương mại dành cho cộng đồng, biên dịch thuần **64-bit (`arm64-v8a`)** tương thích Android 15/16 (**chuẩn căn lề 16 KB page-size**), kết hợp đồng bộ âm thanh độ trễ thấp, giao diện Trắng – Đen tối giản, hệ thống Potential (`PTT`) offline và các chế độ chơi mở rộng.

---

## Ảnh xem trước (Preview)

| Single Play — Danh sách bài xếp chéo & Practice Mode | Bảng Potential (`PTT`) & Ranked / Unranked / Total 50 |
| :---: | :---: |
| ![Song Select](../../assets/preview_song_select.jpg) | ![Potential Score Board](../../assets/preview_score_board.jpg) |

| Gameplay 3 thanh — Note giữ, thanh dọc & hiệu ứng Arcaea | Gameplay 3 thanh — Giao diện Trắng – Đen & Perfect Burst |
| :---: | :---: |
| ![Gameplay Hold & Side Rails](../../assets/preview_gameplay_hold.jpg) | ![Gameplay Perfect Burst](../../assets/preview_gameplay_burst.jpg) |

---

## Tính năng nổi bật

| Hệ thống / Tính năng | Chi tiết |
| :--- | :--- |
| **Nhân 64-bit thuần** | `arm64-v8a` (`targetSdk 35`), chuẩn 16 KB page-size (`zipalign -P 16 4`), tích hợp sẵn `DocumentsProvider` (**`Dynamite R`**) truy cập thư mục dữ liệu không cần root trên Android 11–16+ |
| **Đồng bộ Âm thanh & Offset** | Giải mã PCM tuyến tính từ sample 0 (không lệch khi tua MP3 VBR), đồng hồ `CLOCK_MONOTONIC` kết hợp `AudioTimestamp` + bù trễ đầu ra loa/HAL, **Offset riêng từng bài (`±800 ms`)** và **Offset Wizard** 4 chu kỳ |
| **Practice Mode** | Thanh mốc thời gian **`S` / `E`** (kéo **`S`** cập nhật note trực tiếp trên sân khấu, kéo **`E`** không ảnh hưởng note), chỉnh đồng thời tốc độ nhạc + note (`0.50x–1.50x`), dẫn nhạc **3 giây trước S** và tự lặp liên tục |
| **Chế độ Gameplay Kết hợp** | **DJMAX Mode** (thanh tiến trình vuông, nạp nhanh hơn khi PERFECT, nhân combo `x2–x5` kèm hiệu ứng chữ Type-Trail mờ) và **SDVX Mode** (Flick Trái **Xanh lam**, Flick Phải **Đỏ**, dải mũi tên chạy liên tục, tiếng SDVX flick đầy đủ, vệt bay ngang) — bật song song cả hai cùng lúc |
| **Giao diện & Hiệu ứng** | UI **Trắng – Đen (Monochrome)** (giữ nguyên màu độ khó và 3 thanh RGB), skin note mặc định **`Bạc Xanh`**, cuộn mượt điểm số 120 FPS, Equalizer 28 dải ở hai lề màn hình và hiệu ứng Perfect **Normal / Arcaea** tùy chỉnh màu RGB |
| **Potential & Partner Hub** | Tính **Potential (`PTT 0.00`)** chỉ từ bài Ranked với 3 bảng (**Ranked / Unranked / Total 50**), xuất ảnh poster `2160px .PNG`, danh sách bài xếp chéo `/`, bộ lọc Level (`1–18, 18+`), và kho nhân vật **Partner** (`.PNG` tùy chọn + cày Level/EXP) |

---

## Bắt đầu nhanh — Tải về & Cài đặt

1. Tải **`Dynamite-Revival-0.1.apk`** *(và file `INSTALL_CHART.txt` nếu cần)* tại [**Releases → Dynamite-Revival 0.1**](https://github.com/KiLiSAMEYT/Dynamite-Revival/releases/tag/v0.1).
2. Cài đặt APK trên thiết bị Android 64-bit (`arm64-v8a`).
3. Mở game, chọn **Chơi ngay** (hoặc tạo tên tài khoản offline), và hiệu chỉnh độ trễ tại **`Option → Gameplay → Offset Wizard`** nếu cần.
4. Cài thêm gói nhạc / chart theo mục [**Install Chart**](#install-chart) bên dưới.

---

## Install Chart

> **Tài liệu đầy đủ dạng `.txt`:** Xem hoặc tải [`INSTALL_CHART.txt`](../../INSTALL_CHART.txt) (song ngữ **English + Tiếng Việt**).

### Cách 1 — Nhập file `.zip` trực tiếp trong game *(Khuyên dùng)*

1. Mở **Dynamite : Revival** → **`Option`** → **`Others`** → **`Nhập gói bài (.zip)`**.
2. Chọn file `.zip` chứa gói chart từ bộ nhớ máy.
3. Trình nhập `ChartDataImporter` tự động gỡ bỏ thư mục bọc ngoài (`Charts/`, `files/`, `Documents/`, `tech.dynami.dynamite/files/`, `Android/data/tech.dynami.dynamite/files/`), chống zip-slip (`..`), gộp `__rena_index_2` an toàn theo UUID (kèm sao lưu `__rena_index_2.bak`), và tải lại thư viện ngay lập tức.

### Cách 2 — Chép trực tiếp thư mục *(Ứng dụng Tệp / PC / ADB)*

Đặt thư mục bài hát vào:

```text
/storage/emulated/0/Android/data/tech.dynami.dynamite/files/
```

- **Trên Android 11–16+ không cần root:** Mở ứng dụng **Tệp (Files)** hệ thống → Menu bên trái → chọn **`Dynamite R`**.
- **Từ máy tính (ADB):**
  ```bash
  adb push "My Song(Artist)" "/sdcard/Android/data/tech.dynami.dynamite/files/"
  ```

### Cấu trúc thư mục hỗ trợ

- **Dạng A (Tự nhận diện — không cần `__rena_index_2`):**
  ```text
  files/
  └── Ten Bai Hat(Tac Gia hoac Charter)/
      ├── music.mp3          # Bắt buộc (.mp3, .ogg, .wav, .mp3.rnx)
      ├── preview.mp3        # Tùy chọn (tên chứa "preview")
      ├── cover.png          # Tùy chọn (.png/.jpg/.jpeg/.webp/.bmp/.rnx)
      └── MySong_HARD.xml    # Tối thiểu 1 file chart (.xml hoặc .xml.rnx)
  ```
  Độ khó được tự suy từ tên file: `CASUAL` (Lv.5), `NORMAL` (Lv.8), `HARD` (Lv.11), `MEGA` (Lv.13), `GIGA` (Lv.15), `TERA` (Lv.16), khác → `TERA` (Lv.12).

- **Dạng B (Gói nhiều bài kèm `__rena_index_2`):** Xem cấu trúc chi tiết từng thẻ (`B.<uuid>`, `N?`, `W?`, `U?`, `D?`, `C?`, `S?`, `P?`, `R?`, `H?`, `M?`, `E.`) và ví dụ `<CMap>` `.xml` đầy đủ tại [`INSTALL_CHART.txt`](../../INSTALL_CHART.txt).

- **Lưu ý quan trọng về `<CMap>` `.xml`:**
  - `m_barPerMin = BPM / 4.0` (ví dụ `141 BPM` → `35.25`).
  - Note thanh đáy (Bottom) bắt buộc nằm trong **hai thẻ `<m_notes>` lồng nhau**: `<m_notes><m_notes>...</m_notes></m_notes>`.
  - Note `SDVX Flick` được tạo tự động trong game khi bật **SDVX Mode**, không cần thêm thẻ riêng trong XML.

---

## Lưu ý về mã nguồn công khai (Partial Source)

Kho mã nguồn này chỉ công khai **một phần** các mô-đun giao diện, cài đặt, Partner, xuất poster Potential và trình nhập SAF nhằm hạn chế sao chép trái phép. Lõi gameplay, engine âm thanh, mã giải mã chart, thư viện C++ gốc và tài nguyên thuộc bản quyền Tuner Games không được đăng tải.

## Bản quyền

- **Trò chơi gốc, tên gọi, nhân vật và tài nguyên gốc:** © **Tuner Games**. Dự án này không liên kết hay được ủy quyền bởi Tuner Games.
- **Offline Rating gốc:** [Jelly-RayTian/dynamite-offline-rating](https://github.com/Jelly-RayTian/dynamite-offline-rating), chỉnh sửa bởi **KiLiSAME**.
- Nếu bạn là đại diện của Tuner Games và muốn yêu cầu gỡ bỏ nội dung, vui lòng mở GitHub Issue để được xử lý ngay.
