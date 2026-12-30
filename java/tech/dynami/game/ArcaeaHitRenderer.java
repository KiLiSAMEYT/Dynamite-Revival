package tech.dynami.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.text.TextPaint;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Hardware-accelerated 30-frame (5x6) Arcaea-style Perfect Hit Effect renderer & live Settings preview widget:
 * - Uses pre-decomposed RGBA spritesheets (`assets/fx/arcaea_perfect_sheet.png` + `arcaea_perfect_core.png`)
 *   derived from the 30-frame shockwave ring + horizontal diamond flare + crystal shards animation.
 * - Supports zero-allocation real-time customization of Effect Size (40..220%), R/G/B (0..255), and Brightness (20..150%).
 */
public final class ArcaeaHitRenderer {
    private static final int COLS         = 5;
    private static final int ROWS         = 6;
    private static final int TOTAL_FRAMES = COLS * ROWS; // 30 frames
    private static final int BURST_DUR_MS = 450;         // 15ms/frame -> crisp 30-frame crystal shockwave

    private static Bitmap sTintSheet;
    private static Bitmap sCoreSheet;
    private static boolean sLoadAttempted = false;

    private static final class Burst {
        float cx;
        float cy;
        float rotDeg;
        float sizePx;
        long bornWallMs;
    }

    private final List<Burst> mBursts = new ArrayList<Burst>(48);
    private final Paint mTintPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint mCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint mFallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect mSrcTint = new Rect();
    private final Rect mSrcCore = new Rect();
    private final RectF mDstRect = new RectF();

    private int mCachedR = -1;
    private int mCachedG = -1;
    private int mCachedB = -1;
    private int mCachedBrightPct = -1;

    public ArcaeaHitRenderer(Context ctx) {
        ensureLoaded(ctx);
    }

    public static synchronized void ensureLoaded(Context ctx) {
        if (sLoadAttempted && sTintSheet != null && !sTintSheet.isRecycled()) return;
        sLoadAttempted = true;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        opts.inScaled = false;
        try {
            InputStream in1 = ctx.getAssets().open("fx/arcaea_perfect_sheet.png");
            try {
                sTintSheet = BitmapFactory.decodeStream(in1, null, opts);
            } finally {
                in1.close();
            }
        } catch (Throwable ignored) {}
        try {
            InputStream in2 = ctx.getAssets().open("fx/arcaea_perfect_core.png");
            try {
                sCoreSheet = BitmapFactory.decodeStream(in2, null, opts);
            } finally {
                in2.close();
            }
        } catch (Throwable ignored) {}
    }

    private void syncColorFilter(int r, int g, int b, int brightPct) {
        int cr = Math.max(0, Math.min(255, r));
        int cg = Math.max(0, Math.min(255, g));
        int cb = Math.max(0, Math.min(255, b));
        int br = Math.max(20, Math.min(150, brightPct));
        if (cr == mCachedR && cg == mCachedG && cb == mCachedB && br == mCachedBrightPct) {
            return;
        }
        mCachedR = cr;
        mCachedG = cg;
        mCachedB = cb;
        mCachedBrightPct = br;

        float brt = br / 100.0f;
        float rf = (cr / 255.0f) * brt * 1.18f;
        float gf = (cg / 255.0f) * brt * 1.18f;
        float bf = (cb / 255.0f) * brt * 1.18f;
        float af = Math.min(1.0f, 0.38f + 0.68f * brt);

        ColorMatrix cm = new ColorMatrix(new float[]{
            rf, 0f, 0f, 0f, 0f,
            0f, gf, 0f, 0f, 0f,
            0f, 0f, bf, 0f, 0f,
            0f, 0f, 0f, af, 0f
        });
        mTintPaint.setColorFilter(new ColorMatrixColorFilter(cm));
        mCorePaint.setAlpha(Math.max(24, Math.min(255, Math.round(238f * Math.min(1.08f, brt)))));
    }

    public void clear() {
        mBursts.clear();
    }

    public void spawnBurst(float cx, float cy, float rotDeg, float baseStageHeightPx, float sizeScale, long nowWallMs) {
        if (mBursts.size() >= 44) {
            mBursts.remove(0);
        }
        Burst b = new Burst();
        b.cx = cx;
        b.cy = cy;
        b.rotDeg = rotDeg;
        b.sizePx = Math.max(48f, baseStageHeightPx * 0.35f * Math.max(0.40f, Math.min(2.20f, sizeScale)));
        b.bornWallMs = nowWallMs;
        mBursts.add(b);
    }

    public void drawBursts(Canvas c, int r, int g, int b, int brightPct, long nowWallMs, float stageAlpha) {
        if (mBursts.isEmpty() || stageAlpha <= 0.01f) return;
        syncColorFilter(r, g, b, brightPct);

        Bitmap tintBmp = sTintSheet;
        Bitmap coreBmp = sCoreSheet;
        int tintCellW = (tintBmp != null) ? (tintBmp.getWidth() / COLS) : 0;
        int tintCellH = (tintBmp != null) ? (tintBmp.getHeight() / ROWS) : 0;
        int coreCellW = (coreBmp != null) ? (coreBmp.getWidth() / COLS) : 0;
        int coreCellH = (coreBmp != null) ? (coreBmp.getHeight() / ROWS) : 0;

        int baseTintAlpha = Math.max(0, Math.min(255, Math.round(255f * stageAlpha)));
        mTintPaint.setAlpha(baseTintAlpha);
        int baseCoreAlpha = Math.max(0, Math.min(255,
            Math.round(238f * Math.min(1.08f, Math.max(0.20f, brightPct / 100.0f)) * stageAlpha)));
        mCorePaint.setAlpha(baseCoreAlpha);

        Iterator<Burst> it = mBursts.iterator();
        while (it.hasNext()) {
            Burst burst = it.next();
            long age = nowWallMs - burst.bornWallMs;
            if (age < 0L) age = 0L;
            if (age >= BURST_DUR_MS) {
                it.remove();
                continue;
            }
            int frameIdx = Math.min(TOTAL_FRAMES - 1, (int) ((age * TOTAL_FRAMES) / BURST_DUR_MS));
            int col = frameIdx % COLS;
            int row = frameIdx / COLS;
            float half = burst.sizePx * 0.5f;

            c.save();
            c.translate(burst.cx, burst.cy);
            if (Math.abs(burst.rotDeg) > 0.1f) {
                c.rotate(burst.rotDeg);
            }
            mDstRect.set(-half, -half, half, half);

            if (tintBmp != null && tintCellW > 0 && tintCellH > 0) {
                mSrcTint.set(col * tintCellW, row * tintCellH, (col + 1) * tintCellW, (row + 1) * tintCellH);
                c.drawBitmap(tintBmp, mSrcTint, mDstRect, mTintPaint);
                if (coreBmp != null && coreCellW > 0 && coreCellH > 0 && frameIdx < 24) {
                    mSrcCore.set(col * coreCellW, row * coreCellH, (col + 1) * coreCellW, (row + 1) * coreCellH);
                    c.drawBitmap(coreBmp, mSrcCore, mDstRect, mCorePaint);
                }
            } else {
                // Procedural fallback ring if asset ever failed to decode
                float p = age / (float) BURST_DUR_MS;
                float ringR = half * (0.28f + 0.55f * p);
                mFallbackPaint.setStyle(Paint.Style.STROKE);
                mFallbackPaint.setStrokeWidth(Math.max(2f, half * 0.06f * (1f - p)));
                mFallbackPaint.setColor(Color.argb(Math.round(230f * (1f - p) * stageAlpha), mCachedR, mCachedG, mCachedB));
                c.drawCircle(0f, 0f, ringR, mFallbackPaint);
            }
            c.restore();
        }
    }

    /**
     * Live interactive note-hit preview stage displayed inside the dedicated `Arcaea` Settings tab!
     * Loops a falling monochrome note hitting Perfect every 820ms and also triggers an extra burst on tap.
     */
    public static final class ArcaeaPreviewView extends View implements Choreographer.FrameCallback {
        private static final long CYCLE_MS = 820L;

        private final GameSettings mSettings;
        private final ArcaeaHitRenderer mRenderer;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mLabelTp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();
        private boolean mAttached = false;
        private long mStartWallMs = 0L;
        private long mLastCycleIdx = -1L;

        public ArcaeaPreviewView(Context ctx, GameSettings settings) {
            super(ctx);
            mSettings = settings;
            mRenderer = new ArcaeaHitRenderer(ctx);
            AppFont.applyPaint(ctx, mLabelTp);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            mAttached = true;
            mStartWallMs = SystemClock.uptimeMillis();
            mLastCycleIdx = -1L;
            Choreographer.getInstance().postFrameCallback(this);
        }

        @Override
        protected void onDetachedFromWindow() {
            mAttached = false;
            Choreographer.getInstance().removeFrameCallback(this);
            mRenderer.clear();
            super.onDetachedFromWindow();
        }

        @Override
        public void doFrame(long frameTimeNanos) {
            if (!mAttached) return;
            invalidate();
            Choreographer.getInstance().postFrameCallback(this);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                int w = getWidth(), h = getHeight();
                if (w > 0 && h > 0) {
                    int idx = ev.getActionIndex();
                    float tx = Math.max(w * 0.16f, Math.min(w * 0.84f, ev.getX(idx)));
                    float judgeY = h * 0.72f;
                    mRenderer.spawnBurst(tx, judgeY, 0f, h * 1.55f, mSettings.arcaeaSizeScale(), SystemClock.uptimeMillis());
                    invalidate();
                }
                return true;
            }
            return super.onTouchEvent(ev);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 4 || h <= 4) return;

            long now = SystemClock.uptimeMillis();
            long elapsed = Math.max(0L, now - mStartWallMs);
            long cycleIdx = elapsed / CYCLE_MS;
            float phase = (elapsed % CYCLE_MS) / (float) CYCLE_MS; // 0..1

            float rad = h * 0.08f;
            mRect.set(2f, 2f, w - 2f, h - 2f);
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                Color.rgb(10, 10, 12), Color.rgb(18, 18, 22),
                Shader.TileMode.CLAMP
            ));
            c.drawRoundRect(mRect, rad, rad, mPaint);
            mPaint.setShader(null);

            float judgeY = h * 0.72f;
            float stageL = w * 0.08f;
            float stageR = w * 0.92f;
            float cx = w * 0.50f;

            // Subtle lane guide lines + crisp monochrome bottom judgment line
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(1.2f);
            mPaint.setColor(Color.argb(38, 255, 255, 255));
            c.drawLine(w * 0.32f, h * 0.08f, w * 0.32f, judgeY, mPaint);
            c.drawLine(w * 0.68f, h * 0.08f, w * 0.68f, judgeY, mPaint);

            mPaint.setStrokeWidth(Math.max(2.4f, h * 0.011f));
            mPaint.setColor(Color.argb(235, 245, 245, 250));
            c.drawLine(stageL, judgeY, stageR, judgeY, mPaint);

            // Falling note during [0.00 .. 0.52] of cycle; triggers Perfect Arcaea burst right at phase >= 0.52!
            float hitPhase = 0.52f;
            float noteW = Math.min(w * 0.24f, h * 0.72f);
            float noteThick = Math.max(8f, h * 0.055f);
            if (phase < hitPhase) {
                float fallT = phase / hitPhase;
                float startY = h * 0.08f;
                float ny = startY + fallT * (judgeY - startY);

                // Monochrome wake glow
                float wakeH = h * 0.16f;
                mPaint.setStyle(Paint.Style.FILL);
                mPaint.setShader(new LinearGradient(
                    0f, ny, 0f, ny - wakeH,
                    Color.argb(72, 240, 240, 245), Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                ));
                c.drawRect(cx - noteW * 0.48f, Math.max(0f, ny - wakeH), cx + noteW * 0.48f, ny, mPaint);
                mPaint.setShader(null);

                mPaint.setColor(Color.rgb(238, 238, 242));
                mRect.set(cx - noteW * 0.5f, ny - noteThick * 0.5f, cx + noteW * 0.5f, ny + noteThick * 0.5f);
                c.drawRoundRect(mRect, 4f, 4f, mPaint);
                mPaint.setColor(Color.WHITE);
                mRect.set(cx - noteW * 0.46f, ny - noteThick * 0.18f, cx + noteW * 0.46f, ny + noteThick * 0.18f);
                c.drawRect(mRect, mPaint);
            } else if (cycleIdx != mLastCycleIdx) {
                mLastCycleIdx = cycleIdx;
                mRenderer.spawnBurst(cx, judgeY, 0f, h * 1.55f, mSettings.arcaeaSizeScale(), now);
            }

            // Render active Arcaea Perfect bursts with live RGB, Size & Brightness settings
            mRenderer.drawBursts(
                c,
                mSettings.arcaeaRed,
                mSettings.arcaeaGreen,
                mSettings.arcaeaBlue,
                mSettings.arcaeaBrightnessPct,
                now,
                1.0f
            );

            // Subtle "PERFECT" indicator & tap hint
            if (phase >= hitPhase && phase <= hitPhase + 0.36f) {
                float pf = 1.0f - ((phase - hitPhase) / 0.36f);
                mLabelTp.setTextSize(h * 0.088f);
                mLabelTp.setTextAlign(Paint.Align.CENTER);
                mLabelTp.setColor(Color.argb(Math.round(235f * pf), 255, 255, 255));
                c.drawText("PERFECT", cx, judgeY + h * 0.16f, mLabelTp);
            }

            mLabelTp.setTextSize(h * 0.072f);
            mLabelTp.setTextAlign(Paint.Align.LEFT);
            mLabelTp.setColor(Color.argb(175, 210, 210, 216));
            c.drawText(mSettings.tr(
                "Xem trước hiệu ứng Perfect (Chạm vào khung để thử thêm)",
                "Live Perfect Hit Preview (Tap stage to trigger)",
                "Perfect 打击特效实时预览（点击舞台可触发）"
            ), w * 0.035f, h * 0.115f, mLabelTp);

            // Crisp monochrome border
            mRect.set(2f, 2f, w - 2f, h - 2f);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(1.6f);
            mPaint.setColor(Color.argb(95, 255, 255, 255));
            c.drawRoundRect(mRect, rad, rad, mPaint);
        }
    }
}
