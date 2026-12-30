package tech.dynami.offlinerating;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Handles chart ZIP import (with safe __rena_index_2 UUID merging), single-file import, and OfflineRating ZIP backup
 * via Android Storage Access Framework (SAF) for seamless operation on Android 11 / 12 / 13 / 14 / 15 / 16+.
 */
public final class ChartDataImporter {
    private ChartDataImporter() {}

    public static String queryDisplayName(ContentResolver cr, Uri uri) {
        Cursor c = null;
        try {
            c = cr.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && !n.isEmpty()) return n;
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) c.close();
        }
        String p = uri.getLastPathSegment();
        if (p == null) return "file";
        int sl = p.lastIndexOf('/');
        return sl >= 0 ? p.substring(sl + 1) : p;
    }

    public static String importZipPack(ContentResolver cr, Uri uri, File filesDir) throws IOException {
        int extractedFiles = 0;
        int mergedSongs = 0;
        byte[] pendingIndexBytes = null;

        // Detect if the ZIP has a single top-level wrapper folder (e.g. "files/..." or "Documents/...")
        InputStream in = cr.openInputStream(uri);
        if (in == null) throw new IOException("Không thể mở file ZIP · Cannot open ZIP stream");
        ZipInputStream zis = new ZipInputStream(in);
        try {
            byte[] buf = new byte[32768];
            ZipEntry ze;
            while ((ze = zis.getNextEntry()) != null) {
                if (ze.isDirectory()) {
                    zis.closeEntry();
                    continue;
                }
                String rel = normalizeZipEntryPath(ze.getName());
                if (rel == null || rel.isEmpty()) {
                    zis.closeEntry();
                    continue;
                }
                if ("__rena_index_2".equals(rel) || rel.endsWith("/__rena_index_2")) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    int r;
                    while ((r = zis.read(buf)) > 0) bos.write(buf, 0, r);
                    if (pendingIndexBytes == null) {
                        pendingIndexBytes = bos.toByteArray();
                    } else {
                        String combined = mergeIndexText(
                            new String(pendingIndexBytes, StandardCharsets.UTF_8),
                            new String(bos.toByteArray(), StandardCharsets.UTF_8)
                        );
                        pendingIndexBytes = combined.getBytes(StandardCharsets.UTF_8);
                    }
                    zis.closeEntry();
                    continue;
                }
                File outFile = new File(filesDir, rel);
                String canonBase = filesDir.getCanonicalPath() + File.separator;
                String canonOut = outFile.getCanonicalPath();
                if (!canonOut.startsWith(canonBase)) {
                    zis.closeEntry();
                    continue; // zip-slip guard
                }
                File parent = outFile.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fos = new FileOutputStream(outFile);
                try {
                    int r;
                    while ((r = zis.read(buf)) > 0) fos.write(buf, 0, r);
                } finally {
                    fos.close();
                }
                extractedFiles++;
                zis.closeEntry();
            }
        } finally {
            zis.close();
        }

        if (pendingIndexBytes != null) {
            mergedSongs = mergeAndWriteIndex(filesDir, new String(pendingIndexBytes, StandardCharsets.UTF_8));
        }

        NativeBridge.clearCoverFailures();
        String reloadMsg = NativeBridge.nativeReloadAll();
        return "Đã giải nén " + extractedFiles + " file"
            + (mergedSongs > 0 ? (", gộp chỉ mục " + mergedSongs + " bài") : "")
            + ". " + reloadMsg;
    }

    private static String normalizeZipEntryPath(String raw) {
        if (raw == null) return null;
        String p = raw.replace('\\', '/');
        while (p.startsWith("/")) p = p.substring(1);
        if (p.startsWith("__MACOSX/") || p.endsWith(".DS_Store")) return null;
        // Strip GitHub archive root wrapper like "dynamite-charts-repository-main/"
        int firstSlash = p.indexOf('/');
        if (firstSlash > 0) {
            String firstSeg = p.substring(0, firstSlash);
            if (firstSeg.startsWith("dynamite-charts-repository") || firstSeg.startsWith("Dynamite-Charts-Archive")) {
                p = p.substring(firstSlash + 1);
            }
        }
        // Strip common wrapper prefixes used in Dynamite community packs (including Charts/)
        String[] prefixes = {
            "Android/data/tech.dynami.dynamite/files/",
            "tech.dynami.dynamite/files/",
            "Documents/",
            "files/",
            "Charts/"
        };
        for (String pre : prefixes) {
            if (p.startsWith(pre)) {
                p = p.substring(pre.length());
                break;
            }
        }
        if (p.contains("..")) return null;
        return p;
    }

    public static String importSingleFile(ContentResolver cr, Uri uri, File filesDir) throws IOException {
        String name = queryDisplayName(cr, uri);
        String lower = name.toLowerCase();
        if (lower.endsWith(".zip")) {
            return importZipPack(cr, uri, filesDir);
        }

        File dataDir = new File(filesDir, "OfflineRating");
        if (!dataDir.exists()) dataDir.mkdirs();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        InputStream in = cr.openInputStream(uri);
        if (in == null) throw new IOException("Không thể đọc file đã chọn");
        try {
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) > 0) bos.write(buf, 0, r);
        } finally {
            in.close();
        }
        byte[] content = bos.toByteArray();

        if (name.contains("__rena_index_2") || isIndexFormat(content)) {
            int total = mergeAndWriteIndex(filesDir, new String(content, StandardCharsets.UTF_8));
            NativeBridge.clearCoverFailures();
            String msg = NativeBridge.nativeReloadAll();
            return "Đã sao lưu & gộp __rena_index_2 (" + total + " bài). " + msg;
        }

        File dst;
        if (lower.contains("seed_clear")) {
            dst = new File(dataDir, "seed_clear.txt");
        } else if (lower.contains("seed")) {
            dst = new File(dataDir, "seed.csv");
        } else if (lower.contains("constant") || lower.endsWith(".csv")) {
            dst = new File(dataDir, "constants.csv");
        } else if (lower.endsWith(".sqlite3") || lower.endsWith(".db")) {
            dst = new File(dataDir, "ratings.sqlite3");
        } else {
            dst = new File(filesDir, name);
        }

        FileOutputStream fos = new FileOutputStream(dst);
        try {
            fos.write(content);
        } finally {
            fos.close();
        }

        String msg = NativeBridge.nativeReloadAll();
        return "Đã nhập '" + dst.getName() + "'. " + msg;
    }

    private static boolean isIndexFormat(byte[] data) {
        int n = Math.min(data.length, 512);
        String head = new String(data, 0, n, StandardCharsets.UTF_8);
        return head.contains("B.") && head.contains("\nN?");
    }

    private static int mergeAndWriteIndex(File filesDir, String incomingText) throws IOException {
        File idxFile = new File(filesDir, "__rena_index_2");
        String existingText = "";
        if (idxFile.exists() && idxFile.length() > 0) {
            File bak = new File(filesDir, "__rena_index_2.bak");
            copyFile(idxFile, bak);
            existingText = readUtf8(idxFile);
        }
        Map<String, String> blocks = parseIndexBlocks(existingText);
        Map<String, String> added = parseIndexBlocks(incomingText);
        for (Map.Entry<String, String> e : added.entrySet()) {
            blocks.put(e.getKey(), e.getValue());
        }
        if (blocks.isEmpty() && !incomingText.trim().isEmpty()) {
            writeUtf8(idxFile, incomingText);
            return 0;
        }
        StringBuilder sb = new StringBuilder();
        for (String block : blocks.values()) {
            sb.append(block);
            if (!block.endsWith("\n")) sb.append('\n');
        }
        writeUtf8(idxFile, sb.toString());
        return blocks.size();
    }

    private static String mergeIndexText(String a, String b) {
        Map<String, String> blocks = parseIndexBlocks(a);
        blocks.putAll(parseIndexBlocks(b));
        StringBuilder sb = new StringBuilder();
        for (String block : blocks.values()) {
            sb.append(block).append('\n');
        }
        return sb.toString();
    }

    private static Map<String, String> parseIndexBlocks(String text) {
        Map<String, String> map = new LinkedHashMap<String, String>();
        if (text == null || text.isEmpty()) return map;
        String[] lines = text.split("\n");
        String curUuid = null;
        StringBuilder curBlock = null;
        for (String raw : lines) {
            String l = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (l.startsWith("\uFEFF")) l = l.substring(1);
            if (l.startsWith("B.")) {
                curUuid = l.substring(2).trim();
                curBlock = new StringBuilder();
                curBlock.append(l).append('\n');
            } else if (curBlock != null) {
                curBlock.append(l).append('\n');
                if ("E.".equals(l.trim())) {
                    if (curUuid != null && !curUuid.isEmpty()) {
                        map.put(curUuid, curBlock.toString());
                    }
                    curUuid = null;
                    curBlock = null;
                }
            }
        }
        return map;
    }

    public static int exportBackupZip(ContentResolver cr, Uri outUri, File filesDir) throws IOException {
        File dataDir = new File(filesDir, "OfflineRating");
        OutputStream os = cr.openOutputStream(outUri);
        if (os == null) throw new IOException("Không thể tạo file sao lưu");
        int count = 0;
        ZipOutputStream zos = new ZipOutputStream(os);
        try {
            if (dataDir.exists()) {
                count += zipDirectoryRecursive(zos, dataDir, "OfflineRating");
            }
            File idx = new File(filesDir, "__rena_index_2");
            if (idx.exists()) {
                zipSingleFile(zos, idx, "__rena_index_2");
                count++;
            }
        } finally {
            zos.close();
        }
        return count;
    }

    private static int zipDirectoryRecursive(ZipOutputStream zos, File dir, String prefix) throws IOException {
        int n = 0;
        File[] children = dir.listFiles();
        if (children == null) return 0;
        for (File f : children) {
            String entryName = prefix + "/" + f.getName();
            if (f.isDirectory()) {
                n += zipDirectoryRecursive(zos, f, entryName);
            } else {
                zipSingleFile(zos, f, entryName);
                n++;
            }
        }
        return n;
    }

    private static void zipSingleFile(ZipOutputStream zos, File file, String entryName) throws IOException {
        ZipEntry ze = new ZipEntry(entryName);
        ze.setTime(file.lastModified());
        zos.putNextEntry(ze);
        FileInputStream fis = new FileInputStream(file);
        try {
            byte[] buf = new byte[16384];
            int r;
            while ((r = fis.read(buf)) > 0) zos.write(buf, 0, r);
        } finally {
            fis.close();
        }
        zos.closeEntry();
    }

    private static void copyFile(File src, File dst) throws IOException {
        FileInputStream in = new FileInputStream(src);
        try {
            FileOutputStream out = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[16384];
                int r;
                while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
    }

    private static String readUtf8(File f) throws IOException {
        StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8));
        try {
            char[] buf = new char[8192];
            int r;
            while ((r = br.read(buf)) > 0) sb.append(buf, 0, r);
        } finally {
            br.close();
        }
        return sb.toString();
    }

    private static void writeUtf8(File f, String s) throws IOException {
        FileOutputStream fos = new FileOutputStream(f);
        try {
            fos.write(s.getBytes(StandardCharsets.UTF_8));
        } finally {
            fos.close();
        }
    }
}
