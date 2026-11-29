package tech.dynami.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;

import java.util.Locale;

/**
 * Custom hardware-accelerated Canvas components matching the exact visual language of
 * original Dynamite Song Select (Image 1) and Result Screen (Image 2).
 */
public final class Ui1Components {
    private Ui1Components() {}

    /** Exact Dynamite difficulty capsule palette (matching MEGA 14 purple & GIGA 15 gunmetal-silver!). */
    public static int difficultyPillColor(String diffClass) {
        if (diffClass == null) return Color.rgb(122, 128, 138);
        String u = diffClass.trim().toUpperCase(Locale.US);
        if ("CASUAL".equals(u)) return Color.rgb(30, 158, 84);
        if ("NORMAL".equals(u)) return Color.rgb(36, 116, 200);
        if ("HARD".equals(u))   return Color.rgb(201, 42, 62);
        if ("MEGA".equals(u))   return Color.rgb(110, 36, 181);  // Vibrant purple in Image 1!
        if ("GIGA".equals(u))   return Color.rgb(124, 130, 138); // Gunmetal silver-gray in Image 2!
        if ("TERA".equals(u))   return Color.rgb(208, 142, 28);
        return Color.rgb(124, 130, 138);
    }

    /**
     * Clean, borderless subtle edge vignette (diagonal stripe bars completely removed per user request
     * so full-bleed artwork extends cleanly to the top & bottom edges of the screen!).
     */
    public static final class DiagonalStripeEdgeView extends View {
        private final Paint mBandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public DiagonalStripeEdgeView(Context ctx) {
            super(ctx);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float topBandH = h * 0.14f;
            float botBandH = h * 0.14f;

            // Gentle stripe-free atmospheric shade so top/bottom white typography stays crisp
            mBandPaint.setShader(new LinearGradient(
                0, 0, 0, topBandH,
                Color.argb(95, 6, 8, 14), Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            ));
            c.drawRect(0, 0, w, topBandH, mBandPaint);

            mBandPaint.setShader(new LinearGradient(
                0, h - botBandH, 0, h,
                Color.TRANSPARENT, Color.argb(95, 6, 8, 14),
                Shader.TileMode.CLAMP
            ));
            c.drawRect(0, h - botBandH, w, h, mBandPaint);
            mBandPaint.setShader(null);
        }
    }

    /**
     * Clean vector Funnel icon (`FunnelIconView`) used for the Song Select Filter button.
     * Lights up in glowing Cyan when a category or level filter is active.
     */
    public static final class FunnelIconView extends View {
        private final Paint mFillPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path  mPath        = new Path();
        private boolean mActive = false;

        public FunnelIconView(Context ctx) {
            super(ctx);
            mFillPaint.setStyle(Paint.Style.FILL);
            mStrokePaint.setStyle(Paint.Style.STROKE);
            mStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            mStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        }

        public void setFilterActive(boolean active) {
            if (mActive != active) {
                mActive = active;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float l = w * 0.16f, r = w * 0.84f;
            float top = h * 0.20f;
            float neckY = h * 0.54f;
            float neckL = w * 0.42f, neckR = w * 0.58f;
            float botL  = h * 0.80f, botR  = h * 0.73f;

            mPath.reset();
            mPath.moveTo(l, top);
            mPath.lineTo(r, top);
            mPath.lineTo(neckR, neckY);
            mPath.lineTo(neckR, botR);
            mPath.lineTo(neckL, botL);
            mPath.lineTo(neckL, neckY);
            mPath.close();

            if (mActive) {
                mFillPaint.setColor(Color.argb(115, 61, 224, 245));
                c.drawPath(mPath, mFillPaint);
                mStrokePaint.setColor(Color.rgb(98, 240, 255));
            } else {
                mFillPaint.setColor(Color.argb(55, 215, 228, 246));
                c.drawPath(mPath, mFillPaint);
                mStrokePaint.setColor(Color.rgb(232, 240, 252));
            }
            mStrokePaint.setStrokeWidth(Math.max(2.2f, Math.min(w, h) * 0.082f));
            c.drawPath(mPath, mStrokePaint);
        }
    }

    /**
     * Bold white angled Chevron `>` view used for:
     * - Large glowing Play Chevron next to the selected song in Song Select (Image 1),
     * - `Back >` and `Retry >` action buttons in Song Select & Result Screen (Image 1 & 2).
     */
    public static final class ChevronIconView extends View {
        private final Paint mGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mMainPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path  mPath      = new Path();
        private final boolean mGlow;

        public ChevronIconView(Context ctx, boolean glow) {
            super(ctx);
            mGlow = glow;
            mGlowPaint.setStyle(Paint.Style.STROKE);
            mGlowPaint.setStrokeCap(Paint.Cap.ROUND);
            mGlowPaint.setStrokeJoin(Paint.Join.ROUND);

            mMainPaint.setStyle(Paint.Style.STROKE);
            mMainPaint.setStrokeCap(Paint.Cap.ROUND);
            mMainPaint.setStrokeJoin(Paint.Join.ROUND);
            mMainPaint.setColor(Color.WHITE);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float padX = w * 0.26f;
            float padY = h * 0.18f;
            mPath.reset();
            mPath.moveTo(padX, padY);
            mPath.lineTo(w - padX, h * 0.5f);
            mPath.lineTo(padX, h - padY);

            float sw = Math.max(4f, Math.min(w, h) * 0.18f);
            if (mGlow) {
                mGlowPaint.setStrokeWidth(sw * 2.1f);
                mGlowPaint.setColor(Color.argb(58, 140, 235, 255));
                c.drawPath(mPath, mGlowPaint);
                mGlowPaint.setStrokeWidth(sw * 1.45f);
                mGlowPaint.setColor(Color.argb(95, 200, 245, 255));
                c.drawPath(mPath, mGlowPaint);
            }
            mMainPaint.setStrokeWidth(sw);
            c.drawPath(mPath, mMainPaint);
        }
    }

    /**
     * Iconic slanted white U-shaped Dynamite stage emblem shown at bottom-right of Image 1 (`0000000  [U]`).
     */
    public static final class DynamiteEmblemView extends View {
        private final Paint mShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path  mPath        = new Path();

        public DynamiteEmblemView(Context ctx) {
            super(ctx);
            mShadowPaint.setStyle(Paint.Style.STROKE);
            mShadowPaint.setStrokeCap(Paint.Cap.ROUND);
            mShadowPaint.setStrokeJoin(Paint.Join.ROUND);

            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeCap(Paint.Cap.ROUND);
            mPaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float sw = Math.max(5f, Math.min(w, h) * 0.165f);
            // Slanted U-frame geometry matching bottom-right emblem in Image 1
            mPath.reset();
            mPath.moveTo(w * 0.30f, h * 0.14f);
            mPath.lineTo(w * 0.16f, h * 0.84f);
            mPath.lineTo(w * 0.78f, h * 0.84f);
            mPath.lineTo(w * 0.86f, h * 0.22f);

            mShadowPaint.setStrokeWidth(sw * 1.45f);
            mShadowPaint.setColor(Color.argb(120, 0, 0, 0));
            c.drawPath(mPath, mShadowPaint);

            mPaint.setStrokeWidth(sw);
            mPaint.setShader(new LinearGradient(
                0, 0, 0, h,
                Color.rgb(250, 252, 255), Color.rgb(192, 198, 208),
                Shader.TileMode.CLAMP
            ));
            c.drawPath(mPath, mPaint);
            mPaint.setShader(null);
        }
    }

    /**
     * Giant slanted Grade Emblem (`Ω`, `S`, `A`, `B`, `C`, `D`, `F`) overlapping the right side
     * of the Score capsule on the Result Screen (exact match to the glowing tilted `F` in Image 2!).
     */
    public static final class SlantedGradeView extends View {
        private final String mGrade;
        private final int mRimColor;
        private final int mInnerColor;
        private final TextPaint mGlow1  = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mGlow2  = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mStroke = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mFill   = new TextPaint(Paint.ANTI_ALIAS_FLAG);

        public SlantedGradeView(Context ctx, String grade, boolean failed) {
            super(ctx);
            mGrade = grade;
            Typeface tf = Typeface.create("sans-serif-black", Typeface.BOLD);
            for (TextPaint tp : new TextPaint[]{mGlow1, mGlow2, mStroke, mFill}) {
                tp.setTypeface(tf);
                tp.setTextAlign(Paint.Align.CENTER);
                tp.setTextSkewX(-0.21f); // Authentic forward italic slant!
            }
            mGlow1.setStyle(Paint.Style.STROKE);
            mGlow2.setStyle(Paint.Style.STROKE);
            mStroke.setStyle(Paint.Style.STROKE);
            mFill.setStyle(Paint.Style.FILL);
            mGlow1.setStrokeJoin(Paint.Join.ROUND);
            mGlow2.setStrokeJoin(Paint.Join.ROUND);
            mStroke.setStrokeJoin(Paint.Join.ROUND);

            if (failed || "F".equals(grade)) {
                mRimColor   = Color.rgb(242, 34, 52);
                mInnerColor = Color.rgb(32, 6, 10);
            } else if ("Ω".equals(grade)) {
                mRimColor   = Color.rgb(255, 210, 62);
                mInnerColor = Color.rgb(52, 36, 8);
            } else if ("SSS".equals(grade) || "EX".equals(grade) || "S".equals(grade)) {
                mRimColor   = Color.rgb(61, 224, 245);
                mInnerColor = Color.rgb(12, 34, 48);
            } else if ("A".equals(grade)) {
                mRimColor   = Color.rgb(52, 232, 138);
                mInnerColor = Color.rgb(10, 38, 24);
            } else if ("B".equals(grade)) {
                mRimColor   = Color.rgb(78, 162, 255);
                mInnerColor = Color.rgb(12, 26, 48);
            } else {
                mRimColor   = Color.rgb(218, 148, 255);
                mInnerColor = Color.rgb(30, 16, 42);
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float textSize = h * ("SSS".equals(mGrade) ? 0.56f : ("EX".equals(mGrade) ? 0.66f : 0.80f));
            for (TextPaint tp : new TextPaint[]{mGlow1, mGlow2, mStroke, mFill}) {
                tp.setTextSize(textSize);
            }

            float cx = w * 0.50f;
            float cy = h * 0.78f;

            // Layered neon halo matching the red outer aura on `F` in Image 2!
            mGlow1.setStrokeWidth(h * 0.13f);
            mGlow1.setColor(Color.argb(46, Color.red(mRimColor), Color.green(mRimColor), Color.blue(mRimColor)));
            c.drawText(mGrade, cx, cy, mGlow1);

            mGlow2.setStrokeWidth(h * 0.08f);
            mGlow2.setColor(Color.argb(105, Color.red(mRimColor), Color.green(mRimColor), Color.blue(mRimColor)));
            c.drawText(mGrade, cx, cy, mGlow2);

            mStroke.setStrokeWidth(Math.max(4f, h * 0.042f));
            mStroke.setColor(mRimColor);
            c.drawText(mGrade, cx, cy, mStroke);

            mFill.setColor(mInnerColor);
            c.drawText(mGrade, cx, cy, mFill);
        }
    }

    /**
     * Rounded Result stat capsule (`Perfect 266`, `Combo 266`, `Good 0`, `Miss 1265`)
     * with the exact glowing colored horizontal bottom underline seen in Image 2!
     */
    public static final class UnderlinedStatPillView extends View {
        private final String mLabel;
        private final String mValue;
        private final int mAccentColor;
        private final Paint mBgPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mLblPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mValPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();
        private final Path  mClip = new Path();

        public UnderlinedStatPillView(Context ctx, String label, int value, int accentColor) {
            super(ctx);
            mLabel = label;
            mValue = String.valueOf(value);
            mAccentColor = accentColor;
            mLblPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            mValPaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float r = h * 0.5f;
            mRect.set(0, 0, w, h);

            c.save();
            mClip.reset();
            mClip.addRoundRect(mRect, r, r, Path.Direction.CW);
            c.clipPath(mClip);

            // Subtle tinted dark gradient body matching Image 2
            int tintTop = Color.argb(168,
                (18 + Color.red(mAccentColor) / 5),
                (22 + Color.green(mAccentColor) / 5),
                (28 + Color.blue(mAccentColor) / 5));
            int tintBot = Color.argb(205, 10, 12, 16);
            mBgPaint.setShader(new LinearGradient(0, 0, 0, h, tintTop, tintBot, Shader.TileMode.CLAMP));
            c.drawRect(mRect, mBgPaint);
            mBgPaint.setShader(null);

            // Soft upward glow from bottom underline
            float glowH = h * 0.34f;
            mLinePaint.setShader(new LinearGradient(
                0, h - glowH, 0, h,
                Color.argb(0, Color.red(mAccentColor), Color.green(mAccentColor), Color.blue(mAccentColor)),
                Color.argb(115, Color.red(mAccentColor), Color.green(mAccentColor), Color.blue(mAccentColor)),
                Shader.TileMode.CLAMP
            ));
            c.drawRect(0, h - glowH, w, h, mLinePaint);
            mLinePaint.setShader(null);

            // Crisp bright bottom underline bar
            float barH = Math.max(3f, h * 0.11f);
            mLinePaint.setColor(mAccentColor);
            c.drawRect(r * 0.35f, h - barH, w - r * 0.35f, h, mLinePaint);
            c.restore();

            // Left label & Right value
            float padX = h * 0.48f;
            float baseY = h * 0.62f;

            mLblPaint.setTextSize(h * 0.42f);
            mLblPaint.setColor(Color.argb(240, 245, 248, 255));
            mLblPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText(mLabel, padX, baseY, mLblPaint);

            mValPaint.setTextSize(h * 0.46f);
            mValPaint.setColor(Color.WHITE);
            mValPaint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(mValue, w - padX, baseY, mValPaint);
        }
    }

    /**
     * Intuitive Fast / Late timing summary bar (`FAST <n>   Avg ±X.X ms   <n> LATE` + dual-color proportion bar)
     * positioned above `Offline Ranking   offline` on the Result Screen.
     */
    public static final class FastLateBarView extends View {
        private final int mFast;
        private final int mLate;
        private final float mAvgMs;
        private final boolean mAutoPlay;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mLeftTp  = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mMidTp   = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mRightTp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();
        private final Path  mClip = new Path();

        public FastLateBarView(Context ctx, int fastCount, int lateCount, float avgSignedMs, boolean autoPlay) {
            super(ctx);
            mFast = Math.max(0, fastCount);
            mLate = Math.max(0, lateCount);
            mAvgMs = avgSignedMs;
            mAutoPlay = autoPlay;

            Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
            Typeface med  = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            mLeftTp.setTypeface(bold);
            mLeftTp.setTextAlign(Paint.Align.LEFT);
            mMidTp.setTypeface(med);
            mMidTp.setTextAlign(Paint.Align.CENTER);
            mRightTp.setTypeface(bold);
            mRightTp.setTextAlign(Paint.Align.RIGHT);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            int fastCol = Color.rgb(56, 206, 255);  // Crisp Cyan-Blue for FAST
            int lateCol = Color.rgb(255, 148, 66);  // Warm Coral-Amber for LATE

            float labelY = h * 0.42f;
            float fontPx = h * 0.37f;
            mLeftTp.setTextSize(fontPx);
            mRightTp.setTextSize(fontPx);
            mMidTp.setTextSize(h * 0.32f);

            mLeftTp.setColor(fastCol);
            c.drawText("FAST  " + mFast, 0f, labelY, mLeftTp);

            mRightTp.setColor(lateCol);
            c.drawText(mLate + "  LATE", w, labelY, mRightTp);

            mMidTp.setColor(Color.argb(225, 226, 236, 250));
            String midTxt = mAutoPlay
                ? "AUTO SYNC"
                : String.format(Locale.US, "Avg %+.1f ms", mAvgMs);
            c.drawText(midTxt, w * 0.5f, labelY, mMidTp);

            // Proportional Dual-Sided Capsule Bar
            float barTop = h * 0.62f;
            float barBot = h * 0.88f;
            float barH   = Math.max(4f, barBot - barTop);
            float r      = barH * 0.5f;

            mRect.set(0f, barTop, w, barBot);
            c.save();
            mClip.reset();
            mClip.addRoundRect(mRect, r, r, Path.Direction.CW);
            c.clipPath(mClip);

            int total = mFast + mLate;
            if (total <= 0) {
                // Clean All-Exact / Auto gradient bar
                mPaint.setShader(new LinearGradient(
                    0f, barTop, w, barTop,
                    new int[]{Color.argb(185, 56, 206, 255), Color.argb(215, 120, 242, 195), Color.argb(185, 255, 196, 82)},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP
                ));
                c.drawRect(mRect, mPaint);
                mPaint.setShader(null);
            } else {
                float fastRatio = (float) mFast / (float) total;
                // Clamp visual split subtly within [8% .. 92%] when both > 0 so neither side disappears
                if (mFast > 0 && mLate > 0) {
                    fastRatio = Math.max(0.08f, Math.min(0.92f, fastRatio));
                }
                float splitX = w * fastRatio;

                if (splitX > 0.5f) {
                    mPaint.setColor(fastCol);
                    c.drawRect(0f, barTop, splitX, barBot, mPaint);
                }
                if (splitX < w - 0.5f) {
                    mPaint.setColor(lateCol);
                    c.drawRect(splitX, barTop, w, barBot, mPaint);
                }
            }
            c.restore();

            // Crisp center 50% reference tick so user immediately sees balance left vs right
            float cx = w * 0.5f;
            float tickW = Math.max(2.2f, h * 0.055f);
            mPaint.setColor(Color.WHITE);
            mRect.set(cx - tickW * 0.5f, barTop - barH * 0.32f, cx + tickW * 0.5f, barBot + barH * 0.32f);
            c.drawRoundRect(mRect, tickW * 0.5f, tickW * 0.5f, mPaint);
        }
    }

    public static int dp(Context ctx, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics()));
    }
}
