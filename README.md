# Dynamite : Revival

> **Game gốc: _Dynamite_ — nhà phát triển gốc: [Tuner Games](https://tunergames.com)**
> Dynamite : Revival là dự án fan-made phi thương mại, không liên kết chính thức với Tuner Games. Mọi quyền đối với tên game, nhân vật, âm nhạc và tài sản gốc thuộc về **Tuner Games** và các chủ sở hữu tương ứng.

**Phiên bản hiện tại:** Alpha-Test v02

## Giới thiệu

Dynamite là game nhịp điệu 3 cạnh (đáy + hai thanh bên) với note dạng Tap, Chain (trượt) và Hold. **Dynamite : Revival** là bản dựng lại chạy native 64-bit (`arm64-v8a`, Android 15 / SDK 35) với giao diện và hệ thống chơi offline được làm mới.

## Tính năng nổi bật

- **Đồng bộ nhạc – note chính xác**: giải mã PCM 16-bit độ trễ thấp, Offset chung + Offset riêng từng bài (lưu trong menu Tạm dừng), Wizard đo Offset "3 nhịp dẫn – 1 nhịp bấm".
- **Potential (PTT 0.00)**: chỉ tăng từ bài Ranked (trung bình Top 20), kèm bảng 3 danh sách **Ranked / Unranked / Total 50** và xuất ảnh `.PNG`.
- **Character Hub**: sưu tập nhân vật, thêm nhân vật `.PNG` tùy ý (kiểm tra định dạng & tỉ lệ), đặt tên, cày Level/EXP khi hoàn thành bài.
- **Màn chọn bài mượt** với thư viện hàng nghìn bài: ảnh bìa, lọc theo loại/Level (1–18, 18+), nghe thử không giật.
- **Tùy biến**: độ rộng playzone, 5 bảng màu note, độ dày & ánh sáng note, Music Equalizer hai bên màn hình, bật/tắt thống kê realtime và hiệu ứng.
- Màn hình Kết quả với thanh tổng hợp FAST / LATE, hiệu ứng chuyển cảnh mượt.

## Nội dung kho mã nguồn

Kho này chỉ công khai **một phần** mã nguồn (giao diện, cài đặt, hệ thống nhân vật, bảng Potential/xuất ảnh, Wizard offset) phục vụ tham khảo. Các thành phần lõi (engine gameplay, đồng bộ âm thanh, bộ phân tích chart, mã native, dữ liệu chart) **không** được công khai. Kho này không thể tự biên dịch thành game hoàn chỉnh.

```
src/tech/dynami/game/          UI components, settings, character roster, offset wizard
src/tech/dynami/offlinerating/ Potential board cards, PNG poster exporter, app class
```

Không có bản phát hành (Release) hay Tag nào được cung cấp tại kho này.

## Bản quyền & Giấy phép

- Game, tên gọi, nhân vật và âm nhạc gốc: © **Tuner Games**. Dự án này không đại diện cho Tuner Games.
- Mã nguồn công khai trong kho này theo giấy phép GPL v2 (xem [LICENSE](LICENSE)); giấy phép này **không** áp dụng cho tài sản của Tuner Games.
- Nếu bạn là đại diện Tuner Games và muốn gỡ nội dung, vui lòng mở issue để được xử lý ngay.
