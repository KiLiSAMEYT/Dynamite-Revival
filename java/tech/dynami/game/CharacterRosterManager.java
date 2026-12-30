package tech.dynami.game;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tech.dynami.offlinerating.ChartDataImporter;

/**
 * Manages the player's Character Collection, Custom .PNG Character Imports, Naming,
 * Active Companion Selection, and Song-Completion Leveling (Lv. + EXP progression).
 */
public final class CharacterRosterManager {
    public static final String BUILTIN_ID = "builtin_jizici";

    private static final byte[] PNG_MAGIC = new byte[]{
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };
    private static final int MAX_FILE_BYTES = 24 * 1024 * 1024;
    private static final int TARGET_MAX_H   = 1440;

    public static final class CharacterProfile {
        public String id = BUILTIN_ID;
        public String name = "Jizici";
        public boolean isBuiltIn = true;
        public String pngFileName = ""; // inside OfflineRating/chars/
        public int level = 1;
        public int exp = 0;
        public int clears = 0;

        public int expForNextLevel() {
            return expNeededForNextLevel(level);
        }

        public float progress01() {
            int need = Math.max(1, expForNextLevel());
            return Math.max(0f, Math.min(1f, exp / (float) need));
        }

        public CharacterProfile copy() {
            CharacterProfile c = new CharacterProfile();
            c.id = id;
            c.name = name;
            c.isBuiltIn = isBuiltIn;
            c.pngFileName = pngFileName;
            c.level = level;
            c.exp = exp;
            c.clears = clears;
            return c;
        }
    }

    public static final class ExpGainResult {
        public final String charId;
        public final String charName;
        public final int expGained;
        public final int oldLevel;
        public final int newLevel;
        public final int curExp;
        public final int nextExp;

        public ExpGainResult(String charId, String charName, int expGained,
                             int oldLevel, int newLevel, int curExp, int nextExp) {
            this.charId = charId;
            this.charName = charName;
            this.expGained = expGained;
            this.oldLevel = oldLevel;
            this.newLevel = newLevel;
            this.curExp = curExp;
            this.nextExp = nextExp;
        }

        public boolean leveledUp() {
            return newLevel > oldLevel;
        }
    }

    public static final class ImportResult {
        public final boolean ok;
        public final CharacterProfile profile;
        public final String message;

        private ImportResult(boolean ok, CharacterProfile profile, String message) {
            this.ok = ok;
            this.profile = profile;
            this.message = message;
        }

        public static ImportResult success(CharacterProfile p, String msg) {
            return new ImportResult(true, p, msg);
        }

        public static ImportResult error(String msg) {
            return new ImportResult(false, null, msg);
        }
    }

    private static final Object LOCK = new Object();
    private static boolean sLoaded = false;
    private static String sLoadedDir = "";
    private static String sActiveId = BUILTIN_ID;
    private static final List<CharacterProfile> sRoster = new ArrayList<CharacterProfile>();

    private static String sCachedBmpKey = "";
    private static Bitmap sCachedCustomBmp = null;

    private CharacterRosterManager() {}

    public static int expNeededForNextLevel(int level) {
        int lv = Math.max(1, level);
        return 100 + (lv - 1) * 45;
    }

    private static File getRosterFile(File filesDir) {
        File dir = new File(filesDir, "OfflineRating");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "characters_v2.json");
    }

    public static File getCharsDir(File filesDir) {
        File dir = new File(new File(filesDir, "OfflineRating"), "chars");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static void ensureLoadedLocked(File filesDir) {
        String dk = filesDir != null ? filesDir.getAbsolutePath() : "";
        if (sLoaded && dk.equals(sLoadedDir)) return;
        sLoaded = true;
        sLoadedDir = dk;
        sRoster.clear();
        sActiveId = BUILTIN_ID;

        if (filesDir != null) {
            File rf = getRosterFile(filesDir);
            if (rf.exists()) {
                try {
                    String txt = new String(readStream(new FileInputStream(rf)), StandardCharsets.UTF_8);
                    JSONObject root = new JSONObject(txt);
                    sActiveId = root.optString("activeId", BUILTIN_ID);
                    JSONArray arr = root.optJSONArray("characters");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            CharacterProfile p = new CharacterProfile();
                            p.id = o.optString("id", "");
                            p.name = o.optString("name", "Companion");
                            p.isBuiltIn = o.optBoolean("builtIn", BUILTIN_ID.equals(p.id));
                            p.pngFileName = o.optString("png", "");
                            p.level = Math.max(1, o.optInt("level", 1));
                            p.exp = Math.max(0, o.optInt("exp", 0));
                            p.clears = Math.max(0, o.optInt("clears", 0));
                            if (!p.id.isEmpty()) {
                                if (p.isBuiltIn || new File(getCharsDir(filesDir), p.pngFileName).exists()) {
                                    sRoster.add(p);
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }
        }

        // Ensure starter character Jizici always exists at index 0
        boolean hasBuiltIn = false;
        for (CharacterProfile p : sRoster) {
            if (BUILTIN_ID.equals(p.id)) {
                hasBuiltIn = true;
                break;
            }
        }
        if (!hasBuiltIn) {
            CharacterProfile def = new CharacterProfile();
            def.id = BUILTIN_ID;
            def.name = "Jizici";
            def.isBuiltIn = true;
            def.level = 1;
            def.exp = 0;
            sRoster.add(0, def);
        }

        // Migrate v01 legacy custom_char_win.png automatically if present and no custom chars imported yet
        if (filesDir != null && sRoster.size() == 1) {
            File legacyWin = CustomCharacterManager.getSlotFile(filesDir, CustomCharacterManager.SLOT_WIN);
            if (legacyWin.exists() && legacyWin.length() > 64) {
                try {
                    String migId = "char_migrated_v01";
                    String fn = migId + ".png";
                    File dst = new File(getCharsDir(filesDir), fn);
                    copyFile(legacyWin, dst);
                    CharacterProfile mig = new CharacterProfile();
                    mig.id = migId;
                    mig.name = "Custom Companion";
                    mig.isBuiltIn = false;
                    mig.pngFileName = fn;
                    mig.level = 1;
                    sRoster.add(mig);
                    sActiveId = migId;
                    saveLocked(filesDir);
                } catch (Throwable ignored) {}
            }
        }

        // Ensure activeId points to an existing entry
        boolean activeFound = false;
        for (CharacterProfile p : sRoster) {
            if (p.id.equals(sActiveId)) {
                activeFound = true;
                break;
            }
        }
        if (!activeFound) sActiveId = BUILTIN_ID;
    }

    private static void saveLocked(File filesDir) {
        if (filesDir == null) return;
        try {
            JSONObject root = new JSONObject();
            root.put("activeId", sActiveId);
            JSONArray arr = new JSONArray();
            for (CharacterProfile p : sRoster) {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                o.put("builtIn", p.isBuiltIn);
                o.put("png", p.pngFileName);
                o.put("level", p.level);
                o.put("exp", p.exp);
                o.put("clears", p.clears);
                arr.put(o);
            }
            root.put("characters", arr);
            File rf = getRosterFile(filesDir);
            File tmp = new File(rf.getParentFile(), rf.getName() + ".tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            try {
                fos.write(root.toString().getBytes(StandardCharsets.UTF_8));
            } finally {
                fos.close();
            }
            if (rf.exists()) rf.delete();
            tmp.renameTo(rf);
        } catch (Throwable ignored) {}
    }

    public static List<CharacterProfile> getRoster(File filesDir) {
        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            List<CharacterProfile> out = new ArrayList<CharacterProfile>(sRoster.size());
            for (CharacterProfile p : sRoster) out.add(p.copy());
            return out;
        }
    }

    public static CharacterProfile getActiveProfile(File filesDir) {
        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            for (CharacterProfile p : sRoster) {
                if (p.id.equals(sActiveId)) return p.copy();
            }
            return sRoster.get(0).copy();
        }
    }

    public static String getActiveId(File filesDir) {
        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            return sActiveId;
        }
    }

    public static void selectCharacter(File filesDir, String id) {
        if (id == null || id.isEmpty()) return;
        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            for (CharacterProfile p : sRoster) {
                if (p.id.equals(id)) {
                    sActiveId = id;
                    saveLocked(filesDir);
                    return;
                }
            }
        }
    }

    public static boolean renameCharacter(File filesDir, String id, String newName) {
        if (id == null || newName == null) return false;
        String clean = newName.trim();
        if (clean.isEmpty()) return false;
        if (clean.length() > 28) clean = clean.substring(0, 28);
        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            for (CharacterProfile p : sRoster) {
                if (p.id.equals(id)) {
                    p.name = clean;
                    saveLocked(filesDir);
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean deleteCharacter(File filesDir, String id) {
        if (id == null || BUILTIN_ID.equals(id)) return false;
        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            for (int i = 0; i < sRoster.size(); i++) {
                CharacterProfile p = sRoster.get(i);
                if (p.id.equals(id) && !p.isBuiltIn) {
                    sRoster.remove(i);
                    if (!p.pngFileName.isEmpty() && filesDir != null) {
                        new File(getCharsDir(filesDir), p.pngFileName).delete();
                    }
                    if (id.equals(sCachedBmpKey)) {
                        sCachedBmpKey = "";
                        sCachedCustomBmp = null;
                    }
                    if (id.equals(sActiveId)) {
                        sActiveId = BUILTIN_ID;
                    }
                    saveLocked(filesDir);
                    return true;
                }
            }
        }
        return false;
    }

    public static Bitmap loadCharacterBitmap(Context ctx, File filesDir, CharacterProfile p,
                                             boolean happyPose, Bitmap builtInLaugh, Bitmap builtInCry) {
        if (p == null || p.isBuiltIn) {
            if (happyPose && builtInLaugh != null) return builtInLaugh;
            if (!happyPose && builtInCry != null) return builtInCry;
            try {
                InputStream in = ctx.getAssets().open(happyPose ? "Jizici_Laugh.png" : "Jizici_Cry.png");
                try {
                    return BitmapFactory.decodeStream(in);
                } finally {
                    in.close();
                }
            } catch (Throwable ignored) {
                return builtInLaugh;
            }
        }
        synchronized (LOCK) {
            if (p.id.equals(sCachedBmpKey) && sCachedCustomBmp != null && !sCachedCustomBmp.isRecycled()) {
                return sCachedCustomBmp;
            }
        }
        if (filesDir == null || p.pngFileName.isEmpty()) return builtInLaugh;
        File f = new File(getCharsDir(filesDir), p.pngFileName);
        if (!f.exists()) return builtInLaugh;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
            if (bmp != null) {
                synchronized (LOCK) {
                    sCachedBmpKey = p.id;
                    sCachedCustomBmp = bmp;
                }
                return bmp;
            }
        } catch (Throwable ignored) {}
        return builtInLaugh;
    }

    public static Bitmap loadThumbnail(Context ctx, File filesDir, CharacterProfile p, int maxSidePx) {
        if (p == null) return null;
        try {
            if (p.isBuiltIn) {
                InputStream in = ctx.getAssets().open("Jizici_Laugh.png");
                byte[] raw = readStream(in);
                return decodeDownsampled(raw, maxSidePx);
            }
            if (filesDir == null || p.pngFileName.isEmpty()) return null;
            File f = new File(getCharsDir(filesDir), p.pngFileName);
            if (!f.exists()) return null;
            byte[] raw = readStream(new FileInputStream(f));
            return decodeDownsampled(raw, maxSidePx);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Bitmap decodeDownsampled(byte[] raw, int maxSidePx) {
        BitmapFactory.Options b = new BitmapFactory.Options();
        b.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, b);
        if (b.outWidth <= 0 || b.outHeight <= 0) return null;
        int sample = 1;
        while (Math.max(b.outWidth, b.outHeight) / (sample * 2) >= maxSidePx) sample *= 2;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        return BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
    }

    public static ExpGainResult awardSongCompletionExp(File filesDir, int chartLevel, int score,
                                                       boolean fc, boolean ap, boolean alive, boolean autoPlay) {
        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            CharacterProfile active = null;
            for (CharacterProfile p : sRoster) {
                if (p.id.equals(sActiveId)) {
                    active = p;
                    break;
                }
            }
            if (active == null) active = sRoster.get(0);

            int oldLv = active.level;
            int gain = 0;
            if (!autoPlay) {
                int lvFactor = Math.min(22, Math.max(1, chartLevel));
                if (alive) {
                    gain = 50 + lvFactor * 6 + Math.max(0, score / 25000) + (fc ? 24 : 0) + (ap ? 40 : 0);
                    active.clears += 1;
                } else if (score >= 120000) {
                    gain = 14 + lvFactor * 2;
                }
            }
            if (gain > 0) {
                active.exp += gain;
                while (active.exp >= active.expForNextLevel()) {
                    active.exp -= active.expForNextLevel();
                    active.level += 1;
                }
                saveLocked(filesDir);
            }
            return new ExpGainResult(
                active.id, active.name, gain,
                oldLv, active.level, active.exp, active.expForNextLevel()
            );
        }
    }

    public static ImportResult importNewCharacterPng(ContentResolver cr, Uri uri, File filesDir,
                                                     String desiredName, GameSettings settings) {
        String displayName = ChartDataImporter.queryDisplayName(cr, uri);
        String mime = cr.getType(uri);
        boolean extPng = displayName != null && displayName.toLowerCase(Locale.US).endsWith(".png");
        boolean mimePng = mime != null && "image/png".equalsIgnoreCase(mime.trim());
        if (!extPng && !mimePng) {
            return ImportResult.error(settings.tr(
                "Chỉ chấp nhận tệp định dạng .PNG!\nTệp đã chọn (" + displayName + ") không phải ảnh .PNG.",
                "Only .PNG files are accepted!\nSelected file (" + displayName + ") is not a .PNG image.",
                "仅支持 .PNG 格式图片！"
            ));
        }

        byte[] raw;
        try {
            raw = readBytesBounded(cr.openInputStream(uri), MAX_FILE_BYTES);
        } catch (IOException e) {
            return ImportResult.error(settings.tr(
                "Không thể đọc tệp ảnh (hoặc vượt quá 24 MB): " + e.getMessage(),
                "Cannot read image file: " + e.getMessage(),
                "无法读取图片文件: " + e.getMessage()
            ));
        }

        if (!hasValidPngSignature(raw)) {
            return ImportResult.error(settings.tr(
                "Tệp không có chữ ký .PNG hợp lệ (có thể là JPG/WebP đổi đuôi). Vui lòng dùng ảnh .PNG chuẩn!",
                "Invalid binary PNG signature. Please use a genuine .PNG image!",
                "无效的 PNG 文件头，请使用标准 .PNG 图片！"
            ));
        }

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, bounds);
        int origW = bounds.outWidth;
        int origH = bounds.outHeight;
        if (origW <= 0 || origH <= 0 || (bounds.outMimeType != null && !"image/png".equalsIgnoreCase(bounds.outMimeType))) {
            return ImportResult.error(settings.tr(
                "Ảnh .PNG bị lỗi hoặc không thể giải mã.",
                "Corrupted or unreadable .PNG image.",
                "PNG 图片损坏或无法解码。"
            ));
        }
        if (origW < CustomCharacterManager.MIN_WIDTH_PX || origH < CustomCharacterManager.MIN_HEIGHT_PX) {
            return ImportResult.error(String.format(Locale.US, settings.tr(
                "Kích thước ảnh quá nhỏ (%d × %d px)! Yêu cầu tối thiểu %d × %d px.",
                "Image resolution too small (%d × %d px)! Minimum %d × %d px.",
                "图片分辨率过小 (%d × %d px)！"
            ), origW, origH, CustomCharacterManager.MIN_WIDTH_PX, CustomCharacterManager.MIN_HEIGHT_PX));
        }

        float ratio = (float) origW / (float) origH;
        if (ratio < CustomCharacterManager.MIN_ASPECT_RATIO || ratio > CustomCharacterManager.MAX_ASPECT_RATIO) {
            return ImportResult.error(String.format(Locale.US, settings.tr(
                "Tỉ lệ ảnh không hợp lệ: %d × %d px (Rộng:Cao = %.2f : 1)!\n"
                    + "Chỉ chấp nhận ảnh nhân vật dáng dọc có tỉ lệ từ %.2f : 1 đến %.2f : 1 (ví dụ 2:3 hoặc 3:4).",
                "Unsupported aspect ratio: %d × %d px (W:H = %.2f : 1)!\n"
                    + "Only standing character PNGs with W:H ratio %.2f : 1 .. %.2f : 1 are accepted.",
                "图片比例不符合要求 (%.2f : 1)，仅支持竖版立绘比例 %.2f..%.2f！"
            ), origW, origH, ratio, CustomCharacterManager.MIN_ASPECT_RATIO, CustomCharacterManager.MAX_ASPECT_RATIO));
        }

        int sample = 1;
        while ((origH / (sample * 2)) >= TARGET_MAX_H) sample *= 2;
        BitmapFactory.Options decOpts = new BitmapFactory.Options();
        decOpts.inSampleSize = sample;
        decOpts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded = BitmapFactory.decodeByteArray(raw, 0, raw.length, decOpts);
        if (decoded == null) {
            return ImportResult.error(settings.tr("Không thể giải mã bitmap .PNG.", "Failed to decode PNG.", "解码失败。"));
        }
        if (decoded.getHeight() > TARGET_MAX_H) {
            int sw = Math.max(1, Math.round(decoded.getWidth() * (TARGET_MAX_H / (float) decoded.getHeight())));
            Bitmap scaled = Bitmap.createScaledBitmap(decoded, sw, TARGET_MAX_H, true);
            if (scaled != decoded) decoded.recycle();
            decoded = scaled;
        }

        String id = "char_" + System.currentTimeMillis();
        String fn = id + ".png";
        File outFile = new File(getCharsDir(filesDir), fn);
        try {
            FileOutputStream fos = new FileOutputStream(outFile);
            try {
                if (!decoded.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                    throw new IOException("PNG compress failed");
                }
            } finally {
                fos.close();
            }
        } catch (IOException e) {
            return ImportResult.error(settings.tr("Lỗi lưu ảnh nhân vật: " + e.getMessage(), "Save error: " + e.getMessage(), "保存失败"));
        }

        String cleanName = desiredName != null ? desiredName.trim() : "";
        if (cleanName.isEmpty() && displayName != null) {
            int dot = displayName.lastIndexOf('.');
            cleanName = (dot > 0 ? displayName.substring(0, dot) : displayName).trim();
        }
        if (cleanName.isEmpty()) cleanName = "Companion #" + (getRoster(filesDir).size());
        if (cleanName.length() > 28) cleanName = cleanName.substring(0, 28);

        CharacterProfile created = new CharacterProfile();
        created.id = id;
        created.name = cleanName;
        created.isBuiltIn = false;
        created.pngFileName = fn;
        created.level = 1;
        created.exp = 0;

        synchronized (LOCK) {
            ensureLoadedLocked(filesDir);
            sRoster.add(created);
            sActiveId = created.id;
            sCachedBmpKey = created.id;
            sCachedCustomBmp = decoded;
            saveLocked(filesDir);
        }

        String msg = String.format(Locale.US, settings.tr(
            "✓ Đã thêm nhân vật '%s' (Lv.1 · %d×%d px)!",
            "✓ Added character '%s' (Lv.1 · %d×%d px)!",
            "✓ 已添加角色 '%s' (Lv.1 · %d×%d px)！"
        ), cleanName, origW, origH);
        return ImportResult.success(created.copy(), msg);
    }

    private static boolean hasValidPngSignature(byte[] data) {
        if (data == null || data.length < PNG_MAGIC.length) return false;
        for (int i = 0; i < PNG_MAGIC.length; i++) {
            if (data[i] != PNG_MAGIC[i]) return false;
        }
        return true;
    }

    private static void copyFile(File src, File dst) throws IOException {
        FileInputStream in = new FileInputStream(src);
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
    }

    private static byte[] readStream(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) > 0) bos.write(buf, 0, r);
            return bos.toByteArray();
        } finally {
            in.close();
        }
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
                if (total > maxBytes) throw new IOException("File > 24 MB");
                bos.write(buf, 0, r);
            }
            return bos.toByteArray();
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
        }
    }
}
