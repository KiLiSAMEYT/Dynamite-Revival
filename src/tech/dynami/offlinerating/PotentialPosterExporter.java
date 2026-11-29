package tech.dynami.offlinerating;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.TextPaint;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import tech.dynami.game.CMapData;
import tech.dynami.game.CharacterRosterManager;

/**
 * Renders a high-resolution (.PNG) summary poster for any of the 3 Potential Board lists:
 * 0 = Ranked (PTT), 1 = Unranked, 2 = Total 50 Song List,
 * complete with Player Name, PTT 0.00, Active Character Portrait + Level, and Jacket Art cards.
 */
public final class PotentialPosterExporter {
    public static final int TAB_RANKED   = 0;
    public static final int TAB_UNRANKED = 1;
    public static final int TAB_TOTAL50  = 2;

    public interface ExportCallback {
        void onExportFinished(boolean ok, String message, Uri savedUri);
    }

    private static final ExecutorService EXPORT_EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private PotentialPosterExporter() {}

    public static void exportListPosterAsync(final Context ctx, final JSONObject snapshot, final int tabMode,
                                             final ExportCallback cb) {
        if (ctx == null || snapshot == null) {
            if (cb != null) cb.onExportFinished(false, "Chưa có dữ liệu bảng để xuất ảnh.", null);
            return;
        }
        EXPORT_EXEC.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    File extDir = ctx.getExternalFilesDir(null);
                    File filesDir = (extDir != null) ? extDir : ctx.getFilesDir();

                    String arrKey = (tabMode == TAB_UNRANKED) ? "unrankedRows"
                        : ((tabMode == TAB_TOTAL50) ? "total50Rows" : "rows");
                    JSONArray rows = snapshot.optJSONArray(arrKey);
                    int count = rows != null ? Math.min(50, rows.length()) : 0;
                    int minSlots = (tabMode == TAB_RANKED) ? Math.max(20, count)
                        : ((tabMode == TAB_TOTAL50) ? Math.max(10, count) : Math.max(6, count));
                    if (minSlots % 2 != 0) minSlots++;

                    // Build cover lookup fallback from cached catalog so custom unranked songs also show jacket art!
                    Map<String, String> uuidCovers = new HashMap<String, String>();
                    Map<String, String> titleCovers = new HashMap<String, String>();
                    try {
                        List<CMapData.SongEntry> cat = CMapData.loadCatalog(ctx, filesDir);
                        for (CMapData.SongEntry s : cat) {
                            if (s.coverPath != null && !s.coverPath.isEmpty()) {
                                if (!s.uuid.isEmpty()) uuidCovers.put(s.uuid, s.coverPath);
                                if (!s.title.isEmpty()) titleCovers.put(s.title.toLowerCase(Locale.US), s.coverPath);
                            }
                        }
                    } catch (Throwable ignored) {}

                    int numRows = minSlots / 2;
                    int posterW = 2160;
                    int padX    = 52;
                    int headerH = 264;
                    int cardH   = 96;
                    int rowGap  = 14;
                    int colGap  = 24;
                    int footerH = 74;
                    int posterH = headerH + numRows * cardH + Math.max(0, numRows - 1) * rowGap + footerH;

                    Bitmap poster = Bitmap.createBitmap(posterW, posterH, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(poster);

                    // 1. Deep cyber-navy gradient background + subtle diagonal light beams
                    Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    bgPaint.setShader(new LinearGradient(
                        0, 0, posterW, posterH,
                        new int[]{Color.rgb(12, 18, 42), Color.rgb(8, 12, 26), Color.rgb(14, 20, 44)},
                        new float[]{0f, 0.55f, 1f},
                        Shader.TileMode.CLAMP
                    ));
                    c.drawRect(0, 0, posterW, posterH, bgPaint);

                    Paint beamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    beamPaint.setColor(Color.argb(18, 61, 214, 255));
                    beamPaint.setStrokeWidth(posterW * 0.11f);
                    c.drawLine(posterW * 0.88f, -100f, posterW * 0.56f, posterH + 100f, beamPaint);
                    beamPaint.setColor(Color.argb(12, 255, 198, 64));
                    beamPaint.setStrokeWidth(posterW * 0.05f);
                    c.drawLine(posterW * 0.24f, -100f, posterW * 0.04f, posterH + 100f, beamPaint);

                    // 2. Top glass header card
                    RectF hdrRect = new RectF(padX, 34f, posterW - padX, headerH - 22f);
                    Paint cardBg = new Paint(Paint.ANTI_ALIAS_FLAG);
                    cardBg.setShader(new LinearGradient(
                        hdrRect.left, hdrRect.top, hdrRect.right, hdrRect.bottom,
                        Color.argb(228, 22, 34, 64), Color.argb(236, 10, 15, 30),
                        Shader.TileMode.CLAMP
                    ));
                    c.drawRoundRect(hdrRect, 26f, 26f, cardBg);
                    Paint borderP = new Paint(Paint.ANTI_ALIAS_FLAG);
                    borderP.setStyle(Paint.Style.STROKE);
                    borderP.setStrokeWidth(2.5f);
                    borderP.setColor(Color.argb(125, 61, 214, 255));
                    c.drawRoundRect(hdrRect, 26f, 26f, borderP);

                    // Active Companion Avatar inside Header
                    CharacterRosterManager.CharacterProfile charProf = CharacterRosterManager.getActiveProfile(filesDir);
                    Bitmap charThumb = CharacterRosterManager.loadThumbnail(ctx, filesDir, charProf, 320);
                    float avLeft = hdrRect.left + 26f;
                    float avTop  = hdrRect.top + 20f;
                    float avBot  = hdrRect.bottom - 20f;
                    float avW    = (avBot - avTop) * 0.82f;
                    RectF avRect = new RectF(avLeft, avTop, avLeft + avW, avBot);
                    Paint avFill = new Paint(Paint.ANTI_ALIAS_FLAG);
                    avFill.setColor(Color.argb(180, 14, 22, 42));
                    c.drawRoundRect(avRect, 18f, 18f, avFill);
                    if (charThumb != null && !charThumb.isRecycled()) {
                        c.save();
                        Path clipP = new Path();
                        clipP.addRoundRect(avRect, 18f, 18f, Path.Direction.CW);
                        c.clipPath(clipP);
                        float sc = Math.max(avRect.width() / charThumb.getWidth(), avRect.height() / charThumb.getHeight());
                        float dw = charThumb.getWidth() * sc;
                        float dh = charThumb.getHeight() * sc;
                        // Anchor near top of standing sprite so character face/upper body frames cleanly
                        RectF dst = new RectF(
                            avRect.centerX() - dw * 0.5f,
                            avRect.top,
                            avRect.centerX() + dw * 0.5f,
                            avRect.top + dh
                        );
                        c.drawBitmap(charThumb, null, dst, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
                        c.restore();
                    }
                    borderP.setColor(Color.argb(145, 255, 208, 84));
                    c.drawRoundRect(avRect, 18f, 18f, borderP);

                    TextPaint tpBold = new TextPaint(Paint.ANTI_ALIAS_FLAG);
                    tpBold.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                    TextPaint tpMono = new TextPaint(Paint.ANTI_ALIAS_FLAG);
                    tpMono.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));

                    String account = snapshot.optString("account", "Offline...");
                    int overallCenti = snapshot.optInt("overall", 0);
                    String pttStr = NativeBridge.formatPtt(overallCenti);

                    float infoX = avRect.right + 28f;
                    tpBold.setTextSize(22f);
                    tpBold.setColor(Best20CardView.COL_ACCENT);
                    c.drawText("DYNAMITE : REVIVAL  (ALPHA-TEST V02)", infoX, hdrRect.top + 48f, tpBold);

                    tpBold.setTextSize(46f);
                    tpBold.setColor(Color.WHITE);
                    c.drawText(account, infoX, hdrRect.top + 104f, tpBold);

                    String tabTitle = (tabMode == TAB_UNRANKED)
                        ? "UNRANKED RECORDS LIST"
                        : ((tabMode == TAB_TOTAL50) ? "TOTAL 50 SONG LIST" : "RANKED POTENTIAL LIST (TOP 20–50)");
                    tpBold.setTextSize(25f);
                    tpBold.setColor(Best20CardView.COL_GOLD);
                    c.drawText(tabTitle + "   ·   Companion: " + charProf.name + " (Lv." + charProf.level + ")",
                        infoX, hdrRect.top + 146f, tpBold);

                    int apCnt = 0, fcCnt = 0;
                    long scoreSum = 0;
                    for (int i = 0; i < count; i++) {
                        JSONObject r = rows.optJSONObject(i);
                        if (r == null) continue;
                        scoreSum += r.optInt("score", 0);
                        int p = r.optInt("perfect", 0), g = r.optInt("good", 0), m = r.optInt("miss", 0);
                        if (m == 0 && g == 0 && p > 0) apCnt++;
                        else if (m == 0 && (p + g) > 0) fcCnt++;
                    }
                    int avgScore = count > 0 ? (int) (scoreSum / count) : 0;
                    String dateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
                    tpMono.setTextSize(21f);
                    tpMono.setColor(Best20CardView.COL_DIM);
                    c.drawText(String.format(Locale.US, "%d songs   ·   Avg %07d   ·   %d AP / %d FC   ·   %s",
                        count, avgScore, apCnt, fcCnt, dateStr), infoX, hdrRect.top + 184f, tpMono);

                    // Right side of Header: Big Glowing PTT 0.00 Badge
                    tpBold.setTextAlign(Paint.Align.RIGHT);
                    tpBold.setTextSize(22f);
                    tpBold.setColor(Best20CardView.COL_DIM);
                    float rightEdge = hdrRect.right - 34f;
                    c.drawText("RANKED POTENTIAL", rightEdge, hdrRect.top + 56f, tpBold);

                    tpMono.setTextAlign(Paint.Align.RIGHT);
                    tpMono.setTextSize(74f);
                    tpMono.setColor(Best20CardView.COL_ACCENT);
                    c.drawText("PTT " + pttStr, rightEdge, hdrRect.top + 138f, tpMono);

                    tpMono.setTextSize(20f);
                    tpMono.setColor(Best20CardView.COL_FAINT);
                    c.drawText("Only Ranked charts increase PTT", rightEdge, hdrRect.top + 178f, tpMono);
                    tpBold.setTextAlign(Paint.Align.LEFT);
                    tpMono.setTextAlign(Paint.Align.LEFT);

                    // 3. Render 2-Column Slanted Song Cards
                    int cardW = (posterW - padX * 2 - colGap) / 2;
                    Best20CardView renderer = new Best20CardView(ctx, 0);
                    for (int i = 0; i < minSlots; i++) {
                        int rowIdx = i / 2;
                        int colIdx = i % 2;
                        float cx = padX + colIdx * (cardW + colGap);
                        float cy = headerH + rowIdx * (cardH + rowGap);

                        if (rows != null && i < count) {
                            JSONObject r = rows.optJSONObject(i);
                            String chartKey = r.optString("chartKey", "");
                            String title = r.optString("title", "");
                            String diff  = r.optString("difficulty", "?");
                            String cover = resolveCoverPath(r.optString("cover", ""), chartKey, title, uuidCovers, titleCovers);
                            double constant = r.optDouble("constant", 0.0);
                            int score = r.optInt("score", 0);
                            int p = r.optInt("perfect", 0);
                            int g = r.optInt("good", 0);
                            int m = r.optInt("miss", 0);
                            double rating = r.optDouble("rating", -1.0);
                            double acc = r.optDouble("accuracy", 0.0);
                            Bitmap covBmp = NativeBridge.decodeCoverBlocking(cover);
                            renderer.bindPlay(i, title, diff, constant, score, p, g, m, rating, acc, cover, covBmp);
                        } else {
                            renderer.setEmpty(i);
                        }

                        c.save();
                        c.translate(cx, cy);
                        renderer.renderCard(c, cardW, cardH);
                        c.restore();
                    }

                    // 4. Footer Watermark
                    tpMono.setTextAlign(Paint.Align.CENTER);
                    tpMono.setTextSize(20f);
                    tpMono.setColor(Best20CardView.COL_FAINT);
                    c.drawText("Generated by Dynamite : Revival (Alpha-Test v02)  ·  Potential & Records System",
                        posterW * 0.5f, posterH - 26f, tpMono);

                    // 5. Save PNG to Pictures/DynamiteRevival via MediaStore (Android 10+) or External Files fallback
                    String tabSlug = (tabMode == TAB_UNRANKED) ? "Unranked"
                        : ((tabMode == TAB_TOTAL50) ? "Total50" : "RankedPTT");
                    String fileStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                    String fileName = "Dynamite_" + tabSlug + "_" + fileStamp + ".png";

                    Uri savedUri = null;
                    String savedWhere = "";
                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentResolver cr = ctx.getContentResolver();
                        ContentValues cv = new ContentValues();
                        cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                        cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                        cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DynamiteRevival");
                        cv.put(MediaStore.Images.Media.IS_PENDING, 1);
                        Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                        if (uri != null) {
                            OutputStream os = cr.openOutputStream(uri);
                            if (os != null) {
                                try {
                                    poster.compress(Bitmap.CompressFormat.PNG, 100, os);
                                } finally {
                                    os.close();
                                }
                                ContentValues done = new ContentValues();
                                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                                cr.update(uri, done, null, null);
                                savedUri = uri;
                                savedWhere = "Pictures/DynamiteRevival/" + fileName;
                            }
                        }
                    }
                    if (savedUri == null) {
                        File expDir = new File(filesDir, "Exports");
                        if (!expDir.exists()) expDir.mkdirs();
                        File outF = new File(expDir, fileName);
                        FileOutputStream fos = new FileOutputStream(outF);
                        try {
                            poster.compress(Bitmap.CompressFormat.PNG, 100, fos);
                        } finally {
                            fos.close();
                        }
                        savedWhere = outF.getAbsolutePath();
                    }
                    poster.recycle();

                    final Uri finalUri = savedUri;
                    final String okMsg = "✓ Đã xuất ảnh danh sách sang: " + savedWhere;
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            if (cb != null) cb.onExportFinished(true, okMsg, finalUri);
                        }
                    });
                } catch (final Throwable t) {
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            if (cb != null) cb.onExportFinished(false, "Lỗi xuất ảnh PNG: " + t.getMessage(), null);
                        }
                    });
                }
            }
        });
    }

    public static String resolveCoverPath(String rawCover, String chartKey, String title,
                                          Map<String, String> uuidCovers, Map<String, String> titleCovers) {
        if (rawCover != null && !rawCover.isEmpty()) return rawCover;
        if (chartKey != null) {
            int bar = chartKey.indexOf('|');
            String u = bar > 0 ? chartKey.substring(0, bar) : chartKey;
            String byU = uuidCovers.get(u);
            if (byU != null && !byU.isEmpty()) return byU;
        }
        if (title != null && !title.isEmpty()) {
            String byT = titleCovers.get(title.toLowerCase(Locale.US));
            if (byT != null && !byT.isEmpty()) return byT;
        }
        return "";
    }
}
