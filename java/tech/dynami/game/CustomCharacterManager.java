package tech.dynami.game;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import tech.dynami.offlinerating.ChartDataImporter;

/**
 * Manages user-imported Custom Character sprites with strict validation:
 * 1. PNG-only format enforcement (filename/MIME check + 8-byte binary PNG magic signature 89 50 4E 47 0D 0A 1A 0A + decoder MIME check).
 * 2. Strict standing-character aspect ratio bounds (0.45 <= width/height <= 1.00, matching original 817x1179 = 0.693 ratio)
 *    and minimum resolution (200x280) to prevent stretching, clipping, or broken layouts.
 */
public final class CustomCharacterManager {
    public static final int SLOT_WIN  = 0;
    public static final int SLOT_FAIL = 1;

    public static final float MIN_ASPECT_RATIO = 0.45f; // e.g. tall standing sprite (~9:20)
    public static final float MAX_ASPECT_RATIO = 1.00f; // up to 1:1 square portrait; rejects >1.0 landscape images
    public static final int   MIN_WIDTH_PX     = 200;
    public static final int   MIN_HEIGHT_PX    = 280;
    private static final int  MAX_FILE_BYTES   = 24 * 1024 * 1024; // 24 MB guard
    private static final int  TARGET_MAX_H     = 1440;

    private static final byte[] PNG_MAGIC = new byte[]{
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    public static final class ValidationResult {
        public final boolean ok;
        public final Bitmap bitmap;
        public final int width;
        public final int height;
        public final String message;

        private ValidationResult(boolean ok, Bitmap bitmap, int width, int height, String message) {
            this.ok = ok;
            this.bitmap = bitmap;
            this.width = width;
            this.height = height;
            this.message = message;
        }

        public static ValidationResult success(Bitmap bmp, int w, int h, String msg) {
            return new ValidationResult(true, bmp, w, h, msg);
        }

        public static ValidationResult error(String msg) {
            return new ValidationResult(false, null, 0, 0, msg);
        }
    }

    private CustomCharacterManager() {}

    public static File getSlotFile(File filesDir, int slot) {
        File dir = new File(filesDir, "OfflineRating");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, slot == SLOT_FAIL ? "custom_char_fail.png" : "custom_char_win.png");
    }

    public static Bitmap loadSavedCharacter(File filesDir, int slot) {
        File f = getSlotFile(filesDir, slot);
        if (!f.exists() || f.length() < 32) return null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean clearSlot(File filesDir, int slot) {
        File f = getSlotFile(filesDir, slot);
        return !f.exists() || f.delete();
    }

    public static boolean copyWinToFail(File filesDir) {
        File src = getSlotFile(filesDir, SLOT_WIN);
        if (!src.exists() || src.length() < 32) return false;
        File dst = getSlotFile(filesDir, SLOT_FAIL);
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(src);
            try {
                FileOutputStream out = new FileOutputStream(dst);
                try {
                    byte[] buf = new byte[32768];
                    int r;
                    while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
                } finally {
                    out.close();
                }
            } finally {
                in.close();
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static ValidationResult validateAndImportPng(ContentResolver cr, Uri uri, File filesDir, int slot, GameSettings settings) {
        // 1. Filename / MIME check
        String displayName = ChartDataImporter.queryDisplayName(cr, uri);
        String mime = cr.getType(uri);
        boolean extPng = displayName != null && displayName.toLowerCase(Locale.US).endsWith(".png");
        boolean mimePng = mime != null && "image/png".equalsIgnoreCase(mime.trim());
        if (!extPng && !mimePng) {
            return ValidationResult.error(settings.tr(
                "Chỉ chấp nhận tệp định dạng .PNG!\nTệp bạn chọn (" + displayName + ") không phải ảnh .PNG.",
                "Only .PNG files are accepted!\nSelected file (" + displayName + ") is not a .PNG image.",
                "仅支持 .PNG 格式图片！\n您选择的文件 (" + displayName + ") 不是 .PNG 格式。"
            ));
        }

        // 2. Read raw bytes with size guard
        byte[] raw;
        try {
            raw = readBytesBounded(cr.openInputStream(uri), MAX_FILE_BYTES);
        } catch (IOException e) {
            return ValidationResult.error(settings.tr(
                "Không thể đọc tệp ảnh (hoặc tệp vượt quá 24 MB): " + e.getMessage(),
                "Cannot read image file (or file exceeds 24 MB): " + e.getMessage(),
                "无法读取图片文件（或文件超过 24 MB）: " + e.getMessage()
            ));
        }

        // 3. Strict 8-byte binary PNG magic signature check (prevents renamed .jpg/.webp!)
        if (!hasValidPngSignature(raw)) {
            return ValidationResult.error(settings.tr(
                "Tệp không có chữ ký .PNG hợp lệ (có thể là ảnh JPG/WebP đổi đuôi).\nVui lòng xuất đúng định dạng .PNG chuẩn!",
                "Invalid binary PNG signature (file may be a renamed JPG/WebP).\nPlease use a genuine .PNG image!",
                "无效的 PNG 文件头（可能是改了后缀名的 JPG/WebP）。\n请使用标准 .PNG 格式图片！"
            ));
        }

        // 4. Decode bounds & verify dimensions + standing aspect ratio
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, bounds);

        int origW = bounds.outWidth;
        int origH = bounds.outHeight;
        if (origW <= 0 || origH <= 0 || (bounds.outMimeType != null && !"image/png".equalsIgnoreCase(bounds.outMimeType))) {
            return ValidationResult.error(settings.tr(
                "Ảnh .PNG bị lỗi hoặc không thể giải mã.",
                "Corrupted or unreadable .PNG image.",
                "PNG 图片损坏或无法解码。"
            ));
        }

        if (origW < MIN_WIDTH_PX || origH < MIN_HEIGHT_PX) {
            return ValidationResult.error(String.format(Locale.US, settings.tr(
                "Kích thước ảnh quá nhỏ (%d × %d px)!\nYêu cầu tối thiểu: %d × %d px để nhân vật hiển thị sắc nét.",
                "Image resolution too small (%d × %d px)!\nMinimum required: %d × %d px.",
                "图片分辨率过小 (%d × %d px)！\n最低要求: %d × %d px。"
            ), origW, origH, MIN_WIDTH_PX, MIN_HEIGHT_PX));
        }

        float ratio = (float) origW / (float) origH;
        if (ratio < MIN_ASPECT_RATIO || ratio > MAX_ASPECT_RATIO) {
            return ValidationResult.error(String.format(Locale.US, settings.tr(
                "Tỉ lệ ảnh không hợp lệ: %d × %d px (Rộng:Cao = %.2f : 1)!\n\n"
                    + "Để tránh méo hoặc vỡ bố cục, hệ thống chỉ chấp nhận ảnh nhân vật dáng dọc có tỉ lệ Rộng:Cao từ %.2f : 1 đến %.2f : 1 "
                    + "(chuẩn đẹp nhất: 2:3 hoặc 3:4, ví dụ 800×1200 hoặc 900×1200 px).",
                "Unsupported aspect ratio: %d × %d px (W:H = %.2f : 1)!\n\n"
                    + "To prevent layout distortion, only portrait/standing character PNGs with W:H ratio between %.2f : 1 and %.2f : 1 "
                    + "(ideal 2:3 or 3:4, e.g. 800×1200 px) are accepted.",
                "图片比例不符合要求: %d × %d px (宽高比 = %.2f : 1)！\n\n"
                    + "为防止画面变形或遮挡，仅支持竖版立绘比例 %.2f : 1 至 %.2f : 1（推荐 2:3 或 3:4，如 800×1200 px）。"
            ), origW, origH, ratio, MIN_ASPECT_RATIO, MAX_ASPECT_RATIO));
        }

        // 5. Decode ARGB_8888 Bitmap (with safe proportional downscaling if ultra-4K+)
        int sample = 1;
        while ((origH / (sample * 2)) >= TARGET_MAX_H) {
            sample *= 2;
        }
        BitmapFactory.Options decOpts = new BitmapFactory.Options();
        decOpts.inSampleSize = sample;
        decOpts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded = BitmapFactory.decodeByteArray(raw, 0, raw.length, decOpts);
        if (decoded == null) {
            return ValidationResult.error(settings.tr(
                "Không thể giải mã bitmap .PNG.",
                "Failed to decode PNG bitmap.",
                "解码 PNG 位图失败。"
            ));
        }

        if (decoded.getHeight() > TARGET_MAX_H) {
            int scaledW = Math.max(1, Math.round(decoded.getWidth() * (TARGET_MAX_H / (float) decoded.getHeight())));
            Bitmap scaled = Bitmap.createScaledBitmap(decoded, scaledW, TARGET_MAX_H, true);
            if (scaled != decoded) {
                decoded.recycle();
                decoded = scaled;
            }
        }

        // 6. Persist clean PNG atomically to OfflineRating/custom_char_*.png
        File outFile = getSlotFile(filesDir, slot);
        File tmpFile = new File(outFile.getParentFile(), outFile.getName() + ".tmp");
        try {
            FileOutputStream fos = new FileOutputStream(tmpFile);
            try {
                if (!decoded.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                    throw new IOException("PNG compress failed");
                }
            } finally {
                fos.close();
            }
            if (outFile.exists()) outFile.delete();
            if (!tmpFile.renameTo(outFile)) {
                throw new IOException("Cannot save character file");
            }
        } catch (IOException e) {
            if (tmpFile.exists()) tmpFile.delete();
            return ValidationResult.error(settings.tr(
                "Lỗi khi lưu ảnh nhân vật: " + e.getMessage(),
                "Failed to save custom character: " + e.getMessage(),
                "保存自定义角色失败: " + e.getMessage()
            ));
        }

        String okMsg = String.format(Locale.US, settings.tr(
            "✓ Đã cập nhật nhân vật Custom (%d × %d px · tỉ lệ %.2f:1)!",
            "✓ Imported custom character PNG (%d × %d px · ratio %.2f:1)!",
            "✓ 已成功导入自定义角色立绘 (%d × %d px · 比例 %.2f:1)！"
        ), origW, origH, ratio);
        return ValidationResult.success(decoded, origW, origH, okMsg);
    }

    private static boolean hasValidPngSignature(byte[] data) {
        if (data == null || data.length < PNG_MAGIC.length) return false;
        for (int i = 0; i < PNG_MAGIC.length; i++) {
            if (data[i] != PNG_MAGIC[i]) return false;
        }
        return true;
    }

    private static byte[] readBytesBounded(InputStream in, int maxBytes) throws IOException {
        if (in == null) throw new IOException("Empty input stream");
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(65536);
            byte[] buf = new byte[32768];
            int total = 0;
            int r;
            while ((r = in.read(buf)) > 0) {
                total += r;
                if (total > maxBytes) {
                    throw new IOException("File > 24 MB");
                }
                bos.write(buf, 0, r);
            }
            return bos.toByteArray();
        } finally {
            in.close();
        }
    }
}
