package tech.dynami.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;

import java.util.Locale;

/**
 * Hardware-accelerated Monochrome Black & White UI components using non-bold Eurostile Alternative Regular typography:
 * - DiagonalStripeEdgeView (clean monochrome atmospheric vignette)
 * - FunnelIconView & ChevronIconView
 * - ModeMenuButtonView (Monochrome Mode Select buttons: Single Play, Option, Chart Editor [In Development])
 * - DiagonalSongBannerView (Slanted parallelogram song banners with integrated gradient-blended Jacket Art)
 * - ScoreRankBadgeView & SlantedGradeView (Monochrome Rank Grade emblem next to score)
 * - UnderlinedStatPillView & FastLateBarView
 */
public final class Ui1Components {
    private Ui1Components() {}

    public static int difficultyPillColor(String diffClass) {
        if (diffClass == null) return Color.rgb(122, 128, 138);
        String u = diffClass.trim().toUpperCase(Locale.US);
        if ("CASUAL".equals(u)) return Color.rgb(30, 158, 84);
        if ("NORMAL".equals(u)) return Color.rgb(36, 116, 200);
        if ("HARD".equals(u))   return Color.rgb(201, 42, 62);
        if ("MEGA".equals(u))   return Color.rgb(126, 48, 204);
        if ("GIGA".equals(u))   return Color.rgb(124, 130, 138);
        if ("TERA".equals(u))   return Color.rgb(208, 142, 28);
        return Color.rgb(124, 130, 138);
    }

    public static String gradeFromScore(int score) {
        if (score <= 0)       return "U";
        if (score >= 1000000) return "Ω";
        if (score >= 980000)  return "EX";
        if (score >= 950000)  return "SSS";
        if (score >= 900000)  return "S";
        if (score >= 800000)  return "A";
        if (score >= 700000)  return "B";
        if (score >= 600000)  return "C";
        if (score >= 500000)  return "D";
        return "F";
    }

    public static int gradeAccentColor(String grade) {
        if ("Ω".equals(grade)) return Color.WHITE;
        if ("EX".equals(grade) || "SSS".equals(grade)) return Color.rgb(242, 242, 246);
        if ("S".equals(grade)) return Color.rgb(224, 224, 228);
        if ("A".equals(grade)) return Color.rgb(204, 204, 210);
        if ("B".equals(grade)) return Color.rgb(180, 180, 186);
        if ("C".equals(grade) || "D".equals(grade)) return Color.rgb(152, 152, 158);
        if ("F".equals(grade)) return Color.rgb(118, 118, 124);
        return Color.rgb(172, 172, 178);
    }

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

            mBandPaint.setShader(new LinearGradient(
                0, 0, 0, topBandH,
                Color.argb(115, 0, 0, 0), Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            ));
            c.drawRect(0, 0, w, topBandH, mBandPaint);

            mBandPaint.setShader(new LinearGradient(
                0, h - botBandH, 0, h,
                Color.TRANSPARENT, Color.argb(115, 0, 0, 0),
                Shader.TileMode.CLAMP
            ));
            c.drawRect(0, h - botBandH, w, h, mBandPaint);
            mBandPaint.setShader(null);
        }
    }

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
                mFillPaint.setColor(Color.argb(130, 255, 255, 255));
                c.drawPath(mPath, mFillPaint);
                mStrokePaint.setColor(Color.WHITE);
            } else {
                mFillPaint.setColor(Color.argb(55, 220, 220, 224));
                c.drawPath(mPath, mFillPaint);
                mStrokePaint.setColor(Color.rgb(228, 228, 232));
            }
            mStrokePaint.setStrokeWidth(Math.max(2.2f, Math.min(w, h) * 0.082f));
            c.drawPath(mPath, mStrokePaint);
        }
    }

    public static final class ShuffleIconView extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mPath = new Path();

        public ShuffleIconView(Context ctx) {
            super(ctx);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeCap(Paint.Cap.ROUND);
            mPaint.setStrokeJoin(Paint.Join.ROUND);
            mPaint.setColor(Color.WHITE);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float sw = Math.max(2.4f, Math.min(w, h) * 0.085f);
            mPaint.setStrokeWidth(sw);
            float lx = w * 0.28f, rx = w * 0.72f;
            float y1 = h * 0.38f, y2 = h * 0.62f;
            float ah = Math.min(w, h) * 0.11f;

            mPath.reset();
            mPath.moveTo(lx, y1);
            mPath.lineTo(rx, y1);
            mPath.moveTo(rx - ah, y1 - ah);
            mPath.lineTo(rx, y1);
            mPath.lineTo(rx - ah, y1 + ah);
            mPath.moveTo(rx, y2);
            mPath.lineTo(lx, y2);
            mPath.moveTo(lx + ah, y2 - ah);
            mPath.lineTo(lx, y2);
            mPath.lineTo(lx + ah, y2 + ah);
            c.drawPath(mPath, mPaint);
        }
    }

    public static final class ChevronIconView extends View {
        private final Paint mGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mMainPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path  mPath      = new Path();
        private final boolean mGlow;
        private final boolean mPointLeft;

        public ChevronIconView(Context ctx, boolean glow) {
            this(ctx, glow, false);
        }

        public ChevronIconView(Context ctx, boolean glow, boolean pointLeft) {
            super(ctx);
            mGlow = glow;
            mPointLeft = pointLeft;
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
            if (mPointLeft) {
                mPath.moveTo(w - padX, padY);
                mPath.lineTo(padX, h * 0.5f);
                mPath.lineTo(w - padX, h - padY);
            } else {
                mPath.moveTo(padX, padY);
                mPath.lineTo(w - padX, h * 0.5f);
                mPath.lineTo(padX, h - padY);
            }

            float sw = Math.max(3.5f, Math.min(w, h) * 0.15f);
            if (mGlow) {
                mGlowPaint.setStrokeWidth(sw * 2.1f);
                mGlowPaint.setColor(Color.argb(58, 255, 255, 255));
                c.drawPath(mPath, mGlowPaint);
                mGlowPaint.setStrokeWidth(sw * 1.45f);
                mGlowPaint.setColor(Color.argb(95, 255, 255, 255));
                c.drawPath(mPath, mGlowPaint);
            }
            mMainPaint.setStrokeWidth(sw);
            c.drawPath(mPath, mMainPaint);
        }
    }

    /**
     * Monochrome glossy beveled Mode Select buttons:
     * - Mode 0 = Single Play (Crisp White/Platinum + dark charcoal watermark & text)
     * - Mode 1 = Option (Deep Obsidian Charcoal + white border & sliders watermark)
     * - Mode 2 = Chart Editor (Muted Matte Gray + "In Development" subtitle)
     */
    public static final class ModeMenuButtonView extends View {
        public static final int STYLE_SINGLE_PLAY  = 0;
        public static final int STYLE_OPTION       = 1;
        public static final int STYLE_CHART_EDITOR = 2;

        private final int mStyle;
        private final String mTitle;
        private final String mSubtitle;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mIconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mTitleTp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mSubTp   = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();
        private final Path mClip = new Path();
        private final Path mIconPath = new Path();

        public ModeMenuButtonView(Context ctx, int style, String title, String subtitle) {
            super(ctx);
            mStyle = style;
            mTitle = title != null ? title : "";
            mSubtitle = subtitle != null ? subtitle : "";
            AppFont.applyPaint(ctx, mTitleTp);
            AppFont.applyPaint(ctx, mSubTp);
            mTitleTp.setTextAlign(Paint.Align.RIGHT);
            mSubTp.setTextAlign(Paint.Align.RIGHT);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 4 || h <= 4) return;

            float pad = Math.max(2f, h * 0.04f);
            float rad = h * 0.16f;
            mRect.set(pad, pad, w - pad, h - pad * 1.4f);

            mPaint.setShader(null);
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(Color.argb(130, 0, 0, 0));
            c.drawRoundRect(new RectF(mRect.left, mRect.top + h * 0.05f, mRect.right, mRect.bottom + h * 0.05f), rad, rad, mPaint);

            int topCol, botCol, borderCol;
            if (mStyle == STYLE_SINGLE_PLAY) {
                topCol = Color.rgb(248, 248, 250);
                botCol = Color.rgb(198, 200, 204);
                borderCol = Color.WHITE;
            } else if (mStyle == STYLE_OPTION) {
                topCol = Color.rgb(54, 54, 58);
                botCol = Color.rgb(20, 20, 23);
                borderCol = Color.argb(215, 236, 236, 240);
            } else {
                topCol = Color.rgb(34, 34, 37);
                botCol = Color.rgb(16, 16, 18);
                borderCol = Color.argb(95, 148, 148, 154);
            }

            c.save();
            mClip.reset();
            mClip.addRoundRect(mRect, rad, rad, Path.Direction.CW);
            c.clipPath(mClip);

            mPaint.setShader(new LinearGradient(0, mRect.top, 0, mRect.bottom, topCol, botCol, Shader.TileMode.CLAMP));
            c.drawRect(mRect, mPaint);
            mPaint.setShader(null);

            mPaint.setShader(new LinearGradient(
                0, mRect.top, 0, mRect.top + mRect.height() * 0.48f,
                mStyle == STYLE_SINGLE_PLAY ? Color.argb(110, 255, 255, 255) : Color.argb(42, 255, 255, 255),
                Color.argb(4, 255, 255, 255),
                Shader.TileMode.CLAMP
            ));
            c.drawRect(mRect.left, mRect.top, mRect.right, mRect.top + mRect.height() * 0.48f, mPaint);
            mPaint.setShader(null);

            mIconPaint.setStyle(Paint.Style.FILL);
            if (mStyle == STYLE_SINGLE_PLAY) {
                mIconPaint.setColor(Color.argb(40, 12, 12, 14));
            } else if (mStyle == STYLE_OPTION) {
                mIconPaint.setColor(Color.argb(58, 255, 255, 255));
            } else {
                mIconPaint.setColor(Color.argb(34, 255, 255, 255));
            }
            float cy = mRect.centerY();
            if (mStyle == STYLE_SINGLE_PLAY) {
                for (int k = 0; k < 2; k++) {
                    float ox = mRect.left + h * (0.14f + k * 0.48f);
                    float cw = h * 0.36f;
                    float ch = h * 0.68f;
                    mIconPath.reset();
                    mIconPath.moveTo(ox, cy - ch * 0.5f);
                    mIconPath.lineTo(ox + cw * 0.58f, cy - ch * 0.5f);
                    mIconPath.lineTo(ox + cw, cy);
                    mIconPath.lineTo(ox + cw * 0.58f, cy + ch * 0.5f);
                    mIconPath.lineTo(ox, cy + ch * 0.5f);
                    mIconPath.lineTo(ox + cw * 0.42f, cy);
                    mIconPath.close();
                    c.drawPath(mIconPath, mIconPaint);
                }
            } else if (mStyle == STYLE_OPTION) {
                float lx = mRect.left + h * 0.20f;
                float rx = mRect.left + h * 0.98f;
                float barTh = Math.max(4f, h * 0.09f);
                for (int r = 0; r < 3; r++) {
                    float ry = cy + (r - 1) * (h * 0.24f);
                    c.drawRoundRect(new RectF(lx, ry - barTh * 0.5f, rx, ry + barTh * 0.5f), barTh * 0.5f, barTh * 0.5f, mIconPaint);
                    float kx = lx + (rx - lx) * (r == 0 ? 0.30f : (r == 1 ? 0.72f : 0.46f));
                    c.drawCircle(kx, ry, barTh * 1.05f, mIconPaint);
                }
            } else {
                float bx = mRect.left + h * 0.22f;
                float bs = h * 0.66f;
                float top = cy - bs * 0.5f;
                mIconPaint.setStyle(Paint.Style.STROKE);
                mIconPaint.setStrokeWidth(Math.max(3f, h * 0.065f));
                c.drawRoundRect(new RectF(bx, top, bx + bs, top + bs), h * 0.08f, h * 0.08f, mIconPaint);
                c.drawLine(bx, cy, bx + bs, cy, mIconPaint);
                c.drawLine(bx + bs * 0.5f, top, bx + bs * 0.5f, top + bs, mIconPaint);
            }
            c.restore();

            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(Math.max(1.5f, h * 0.022f));
            mPaint.setColor(borderCol);
            c.drawRoundRect(mRect, rad, rad, mPaint);

            float rightX = mRect.right - h * 0.28f;
            if (mSubtitle.isEmpty()) {
                mTitleTp.setTextSize(h * 0.40f);
                if (mStyle == STYLE_SINGLE_PLAY) {
                    mTitleTp.setColor(Color.rgb(14, 14, 16));
                    mTitleTp.setShadowLayer(2f, 0f, 1f, Color.argb(90, 255, 255, 255));
                } else {
                    mTitleTp.setColor(Color.WHITE);
                    mTitleTp.setShadowLayer(4f, 0f, 2f, Color.argb(135, 0, 0, 0));
                }
                Paint.FontMetrics fm = mTitleTp.getFontMetrics();
                c.drawText(mTitle, rightX, mRect.centerY() - (fm.ascent + fm.descent) * 0.5f, mTitleTp);
            } else {
                mTitleTp.setTextSize(h * 0.34f);
                mTitleTp.setColor(Color.rgb(164, 164, 170));
                mTitleTp.setShadowLayer(3f, 0f, 1.5f, Color.argb(120, 0, 0, 0));
                c.drawText(mTitle, rightX, mRect.top + mRect.height() * 0.52f, mTitleTp);

                mSubTp.setTextSize(h * 0.20f);
                mSubTp.setColor(Color.rgb(122, 122, 128));
                c.drawText(mSubtitle, rightX, mRect.top + mRect.height() * 0.80f, mSubTp);
            }
        }
    }

    /**
     * Slanted Diagonal Song Banner in sleek Monochrome Black, Graphite & White.
     */
    public static final class DiagonalSongBannerView extends View {
        private String mCoverTag = "";
        private Bitmap mJacketBmp;
        private String mTitle = "";
        private String mComposer = "";
        private boolean mRanked;
        private boolean mSelected;
        private String mGrade = "U";
        private String mClearTag = ""; // "AP" / "FC" / ""
        private String mLevelText = "12";
        private int mDiffColor = Color.rgb(82, 82, 88);
        private float mDiagonalIndentPx = 0f;

        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mBmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final TextPaint mTitleTp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mSubTp   = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mBadgeTp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Path mBannerPath = new Path();
        private final Path mArtPath    = new Path();
        private final Path mBadgePath  = new Path();
        private final Path mChevPath   = new Path();
        private final Matrix mBmpMatrix = new Matrix();

        public DiagonalSongBannerView(Context ctx) {
            super(ctx);
            AppFont.applyPaint(ctx, mTitleTp);
            AppFont.applyPaint(ctx, mSubTp);
            AppFont.applyPaint(ctx, mBadgeTp);
        }

        public void setCoverTag(String tag) { mCoverTag = tag != null ? tag : ""; }
        public String getCoverTag() { return mCoverTag; }

        public void setJacketBitmap(Bitmap bmp) {
            mJacketBmp = bmp;
            invalidate();
        }

        public void setDiagonalIndentPx(float indentPx) {
            if (Math.abs(mDiagonalIndentPx - indentPx) > 0.5f) {
                mDiagonalIndentPx = indentPx;
                invalidate();
            }
        }

        public void bind(String title, String composer, boolean ranked, boolean selected,
                         int highScore, boolean fc, boolean ap, String diffClass, int level, Bitmap cachedJacket) {
            mTitle = title != null ? title : "";
            mComposer = composer != null ? composer : "";
            mRanked = ranked;
            mSelected = selected;
            mGrade = gradeFromScore(highScore);
            mClearTag = ap ? "AP" : (fc ? "FC" : "");
            mLevelText = level > 18 ? "18+" : (level > 0 ? String.valueOf(level) : "?");
            mDiffColor = difficultyPillColor(diffClass);
            mJacketBmp = cachedJacket;
            invalidate();
        }

        private static void buildSlantedBox(Path out, float left, float top, float right, float bot, float skew, float rightTip) {
            out.reset();
            out.moveTo(left + skew, top);
            if (rightTip > 0.5f) {
                float midY = (top + bot) * 0.5f;
                out.lineTo(right - rightTip, top);
                out.lineTo(right, midY);
                out.lineTo(right - rightTip, bot);
            } else {
                out.lineTo(right, top);
                out.lineTo(right - skew, bot);
            }
            out.lineTo(left, bot);
            out.close();
        }

        @Override
        protected void onDraw(Canvas c) {
            int fullW = getWidth(), h = getHeight();
            if (fullW <= 10 || h <= 10) return;

            float padV = Math.max(2f, h * 0.04f);
            float top = padV;
            float bot = h - padV;
            float bh  = bot - top;
            float skew = bh * 0.28f;
            float tip  = mSelected ? (bh * 0.30f) : 0f;

            float maxIndent = fullW * 0.22f;
            float leftX = Math.max(dp(getContext(), 4), Math.min(maxIndent, mDiagonalIndentPx));
            float cardW = mSelected ? (fullW * 0.80f) : (fullW * 0.74f);
            float rightX = Math.min(fullW - dp(getContext(), 4), leftX + cardW);

            buildSlantedBox(mBannerPath, leftX, top, rightX, bot, skew, tip);

            if (mSelected) {
                mPaint.setStyle(Paint.Style.STROKE);
                mPaint.setStrokeWidth(Math.max(4f, bh * 0.08f));
                mPaint.setColor(Color.argb(92, 255, 255, 255));
                c.drawPath(mBannerPath, mPaint);
            }

            c.save();
            c.clipPath(mBannerPath);

            // 1. Monochrome base banner fill
            mPaint.setStyle(Paint.Style.FILL);
            if (mSelected) {
                mPaint.setShader(new LinearGradient(
                    leftX, top, rightX, bot,
                    new int[]{Color.rgb(34, 34, 38), Color.rgb(66, 66, 72), Color.rgb(92, 92, 100)},
                    new float[]{0f, 0.62f, 1f},
                    Shader.TileMode.CLAMP
                ));
            } else {
                mPaint.setShader(new LinearGradient(
                    leftX, top, rightX, bot,
                    Color.argb(234, 12, 12, 14), Color.argb(244, 22, 22, 25),
                    Shader.TileMode.CLAMP
                ));
            }
            c.drawRect(leftX, top, rightX, bot, mPaint);
            mPaint.setShader(null);

            // 2. Integrated Left Jacket Art with smooth rightward dissolve into monochrome body
            float artSpanW = (rightX - leftX) * 0.42f;
            float artRight = leftX + artSpanW;
            if (mJacketBmp != null && !mJacketBmp.isRecycled()) {
                mArtPath.reset();
                mArtPath.moveTo(leftX + skew, top);
                mArtPath.lineTo(artRight + skew * 0.4f, top);
                mArtPath.lineTo(artRight - skew * 0.6f, bot);
                mArtPath.lineTo(leftX, bot);
                mArtPath.close();

                c.save();
                c.clipPath(mArtPath);
                float bw = mJacketBmp.getWidth();
                float bhBmp = mJacketBmp.getHeight();
                float targetW = artSpanW + skew;
                float sc = Math.max(targetW / Math.max(1f, bw), bh / Math.max(1f, bhBmp));
                float dx = leftX + (targetW - bw * sc) * 0.5f;
                float dy = top + (bh - bhBmp * sc) * 0.5f;
                mBmpMatrix.reset();
                mBmpMatrix.postScale(sc, sc);
                mBmpMatrix.postTranslate(dx, dy);
                c.drawBitmap(mJacketBmp, mBmpMatrix, mBmpPaint);

                int fadeTarget = mSelected ? Color.rgb(54, 54, 60) : Color.rgb(18, 18, 20);
                mPaint.setShader(new LinearGradient(
                    leftX + artSpanW * 0.36f, top, artRight + skew * 0.4f, top,
                    Color.argb(0, Color.red(fadeTarget), Color.green(fadeTarget), Color.blue(fadeTarget)),
                    fadeTarget,
                    Shader.TileMode.CLAMP
                ));
                c.drawRect(leftX, top, artRight + skew, bot, mPaint);
                mPaint.setShader(null);
                c.restore();
            }

            // 3. Song Title & Monochrome Sub-Badges
            float contentRight = rightX - (mSelected ? (tip + bh * 0.24f) : (skew + bh * 0.14f));
            float textLeftBound = leftX + artSpanW * 0.68f;
            float availTextW = Math.max(40f, contentRight - textLeftBound);

            mTitleTp.setTextSize(bh * (mSelected ? 0.33f : 0.30f));
            mTitleTp.setColor(Color.WHITE);
            mTitleTp.setTextAlign(Paint.Align.RIGHT);
            mTitleTp.setShadowLayer(4f, 0f, 1.5f, Color.argb(190, 0, 0, 0));
            CharSequence ellip = TextUtils.ellipsize(mTitle, mTitleTp, availTextW, TextUtils.TruncateAt.END);
            c.drawText(ellip, 0, ellip.length(), contentRight, top + bh * 0.43f, mTitleTp);

            float badgeBot = bot - bh * 0.08f;
            float badgeTop = badgeBot - bh * 0.33f;
            float bSk = (badgeBot - badgeTop) * 0.28f;
            float curRight = contentRight;

            mBadgeTp.setTextSize((badgeBot - badgeTop) * 0.74f);
            float lvW = Math.max(bh * 0.56f, mBadgeTp.measureText(mLevelText) + bh * 0.24f);
            buildSlantedBox(mBadgePath, curRight - lvW, badgeTop, curRight, badgeBot, bSk, 0f);
            mPaint.setColor(mDiffColor);
            c.drawPath(mBadgePath, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(1.1f);
            mPaint.setColor(Color.argb(135, 255, 255, 255));
            c.drawPath(mBadgePath, mPaint);
            mPaint.setStyle(Paint.Style.FILL);
            mBadgeTp.setColor(Color.WHITE);
            mBadgeTp.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics bfm = mBadgeTp.getFontMetrics();
            c.drawText(mLevelText, curRight - lvW * 0.5f + bSk * 0.2f,
                (badgeTop + badgeBot) * 0.5f - (bfm.ascent + bfm.descent) * 0.5f, mBadgeTp);
            curRight -= (lvW + bh * 0.08f);

            if (!"U".equals(mGrade)) {
                int gc = gradeAccentColor(mGrade);
                float grW = Math.max(bh * 0.50f, mBadgeTp.measureText(mGrade) + bh * 0.22f);
                buildSlantedBox(mBadgePath, curRight - grW, badgeTop, curRight, badgeBot, bSk, 0f);
                mPaint.setColor(Color.argb(205, 10, 10, 12));
                c.drawPath(mBadgePath, mPaint);
                mBadgeTp.setColor(gc);
                c.drawText(mGrade, curRight - grW * 0.5f + bSk * 0.2f,
                    (badgeTop + badgeBot) * 0.5f - (bfm.ascent + bfm.descent) * 0.5f, mBadgeTp);
                curRight -= (grW + bh * 0.08f);
            }

            if (!mClearTag.isEmpty()) {
                boolean isAp = "AP".equals(mClearTag);
                float clW = bh * 0.52f;
                buildSlantedBox(mBadgePath, curRight - clW, badgeTop, curRight, badgeBot, bSk, 0f);
                mPaint.setColor(isAp ? Color.WHITE : Color.rgb(196, 198, 204));
                c.drawPath(mBadgePath, mPaint);
                mBadgeTp.setColor(Color.rgb(10, 10, 12));
                c.drawText(mClearTag, curRight - clW * 0.5f + bSk * 0.2f,
                    (badgeTop + badgeBot) * 0.5f - (bfm.ascent + bfm.descent) * 0.5f, mBadgeTp);
                curRight -= (clW + bh * 0.08f);
            }

            String meta = mRanked ? ("RANKED" + (mComposer.isEmpty() ? "" : " · " + mComposer)) : mComposer;
            if (!meta.isEmpty() && curRight - textLeftBound > bh * 0.6f) {
                mSubTp.setTextSize(bh * 0.20f);
                mSubTp.setColor(mRanked ? Color.WHITE : Color.argb(185, 196, 196, 202));
                mSubTp.setTextAlign(Paint.Align.RIGHT);
                CharSequence mEllip = TextUtils.ellipsize(meta, mSubTp, curRight - textLeftBound, TextUtils.TruncateAt.END);
                c.drawText(mEllip, 0, mEllip.length(), curRight - bh * 0.06f, badgeBot - bh * 0.05f, mSubTp);
            }

            if (mSelected) {
                float cx = rightX - tip * 0.78f;
                float cy = (top + bot) * 0.5f;
                float chH = bh * 0.22f;
                float chW = bh * 0.13f;
                mChevPath.reset();
                mChevPath.moveTo(cx - chW, cy - chH);
                mChevPath.lineTo(cx + chW * 0.4f, cy);
                mChevPath.lineTo(cx - chW, cy + chH);
                mPaint.setStyle(Paint.Style.STROKE);
                mPaint.setStrokeCap(Paint.Cap.ROUND);
                mPaint.setStrokeJoin(Paint.Join.ROUND);
                mPaint.setStrokeWidth(Math.max(2.5f, bh * 0.048f));
                mPaint.setColor(Color.WHITE);
                c.drawPath(mChevPath, mPaint);
            }

            c.restore();

            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(mSelected ? Math.max(2.4f, bh * 0.038f) : Math.max(1.2f, bh * 0.018f));
            mPaint.setColor(mSelected ? Color.WHITE : Color.argb(65, 255, 255, 255));
            c.drawPath(mBannerPath, mPaint);
        }
    }

    public static final class ScoreRankBadgeView extends View {
        private String mGrade = "U";
        private final TextPaint mGlowTp   = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mStrokeTp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mFillTp   = new TextPaint(Paint.ANTI_ALIAS_FLAG);

        public ScoreRankBadgeView(Context ctx) {
            super(ctx);
            for (TextPaint tp : new TextPaint[]{mGlowTp, mStrokeTp, mFillTp}) {
                AppFont.applyPaint(ctx, tp);
                tp.setTextAlign(Paint.Align.CENTER);
                tp.setTextSkewX(-0.18f);
            }
            mGlowTp.setStyle(Paint.Style.STROKE);
            mGlowTp.setStrokeJoin(Paint.Join.ROUND);
            mStrokeTp.setStyle(Paint.Style.STROKE);
            mStrokeTp.setStrokeJoin(Paint.Join.ROUND);
            mFillTp.setStyle(Paint.Style.FILL);
        }

        public void setHighScore(int highScore) {
            String g = gradeFromScore(highScore);
            if (!g.equals(mGrade)) {
                mGrade = g;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            boolean unplayed = "U".equals(mGrade);
            int accent = gradeAccentColor(mGrade);
            float ts = h * ("SSS".equals(mGrade) ? 0.52f : ("EX".equals(mGrade) ? 0.62f : 0.76f));
            for (TextPaint tp : new TextPaint[]{mGlowTp, mStrokeTp, mFillTp}) {
                tp.setTextSize(ts);
            }

            Paint.FontMetrics fm = mFillTp.getFontMetrics();
            float cx = w * 0.50f;
            float cy = h * 0.50f - (fm.ascent + fm.descent) * 0.5f;

            if (!unplayed) {
                mGlowTp.setStrokeWidth(h * 0.11f);
                mGlowTp.setColor(Color.argb(62, Color.red(accent), Color.green(accent), Color.blue(accent)));
                c.drawText(mGrade, cx, cy, mGlowTp);
            }

            mStrokeTp.setStrokeWidth(Math.max(3f, h * 0.042f));
            mStrokeTp.setColor(unplayed ? Color.argb(165, 195, 195, 200) : accent);
            c.drawText(mGrade, cx, cy, mStrokeTp);

            mFillTp.setColor(unplayed ? Color.argb(72, 20, 20, 22) : Color.WHITE);
            c.drawText(mGrade, cx, cy, mFillTp);
        }
    }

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
            for (TextPaint tp : new TextPaint[]{mGlow1, mGlow2, mStroke, mFill}) {
                AppFont.applyPaint(ctx, tp);
                tp.setTextAlign(Paint.Align.CENTER);
                tp.setTextSkewX(-0.18f);
            }
            mGlow1.setStyle(Paint.Style.STROKE);
            mGlow2.setStyle(Paint.Style.STROKE);
            mStroke.setStyle(Paint.Style.STROKE);
            mFill.setStyle(Paint.Style.FILL);
            mGlow1.setStrokeJoin(Paint.Join.ROUND);
            mGlow2.setStrokeJoin(Paint.Join.ROUND);
            mStroke.setStrokeJoin(Paint.Join.ROUND);

            if (failed || "F".equals(grade)) {
                mRimColor   = Color.rgb(122, 122, 128);
                mInnerColor = Color.rgb(14, 14, 16);
            } else if ("Ω".equals(grade)) {
                mRimColor   = Color.WHITE;
                mInnerColor = Color.rgb(34, 34, 38);
            } else if ("SSS".equals(grade) || "EX".equals(grade) || "S".equals(grade)) {
                mRimColor   = Color.rgb(236, 236, 240);
                mInnerColor = Color.rgb(22, 22, 26);
            } else if ("A".equals(grade)) {
                mRimColor   = Color.rgb(206, 206, 212);
                mInnerColor = Color.rgb(18, 18, 22);
            } else {
                mRimColor   = Color.rgb(174, 174, 180);
                mInnerColor = Color.rgb(16, 16, 20);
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
            AppFont.applyPaint(ctx, mLblPaint);
            AppFont.applyPaint(ctx, mValPaint);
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

            int gray = (Color.red(mAccentColor) + Color.green(mAccentColor) + Color.blue(mAccentColor)) / 3;
            int tintTop = Color.argb(180, 18 + gray / 8, 18 + gray / 8, 20 + gray / 8);
            int tintBot = Color.argb(215, 10, 10, 12);
            mBgPaint.setShader(new LinearGradient(0, 0, 0, h, tintTop, tintBot, Shader.TileMode.CLAMP));
            c.drawRect(mRect, mBgPaint);
            mBgPaint.setShader(null);

            float glowH = h * 0.34f;
            mLinePaint.setShader(new LinearGradient(
                0, h - glowH, 0, h,
                Color.argb(0, gray, gray, gray),
                Color.argb(105, gray, gray, gray),
                Shader.TileMode.CLAMP
            ));
            c.drawRect(0, h - glowH, w, h, mLinePaint);
            mLinePaint.setShader(null);

            float barH = Math.max(3f, h * 0.11f);
            mLinePaint.setColor(Color.rgb(gray, gray, gray));
            c.drawRect(r * 0.35f, h - barH, w - r * 0.35f, h, mLinePaint);
            c.restore();

            float padX = h * 0.48f;
            float baseY = h * 0.62f;

            mLblPaint.setTextSize(h * 0.42f);
            mLblPaint.setColor(Color.argb(240, 240, 240, 244));
            mLblPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText(mLabel, padX, baseY, mLblPaint);

            mValPaint.setTextSize(h * 0.46f);
            mValPaint.setColor(Color.WHITE);
            mValPaint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(mValue, w - padX, baseY, mValPaint);
        }
    }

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

            AppFont.applyPaint(ctx, mLeftTp);
            mLeftTp.setTextAlign(Paint.Align.LEFT);
            AppFont.applyPaint(ctx, mMidTp);
            mMidTp.setTextAlign(Paint.Align.CENTER);
            AppFont.applyPaint(ctx, mRightTp);
            mRightTp.setTextAlign(Paint.Align.RIGHT);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            int fastCol = Color.rgb(238, 238, 242);
            int lateCol = Color.rgb(126, 126, 132);

            float labelY = h * 0.42f;
            float fontPx = h * 0.37f;
            mLeftTp.setTextSize(fontPx);
            mRightTp.setTextSize(fontPx);
            mMidTp.setTextSize(h * 0.32f);

            mLeftTp.setColor(fastCol);
            c.drawText("FAST  " + mFast, 0f, labelY, mLeftTp);

            mRightTp.setColor(Color.rgb(186, 186, 192));
            c.drawText(mLate + "  LATE", w, labelY, mRightTp);

            mMidTp.setColor(Color.argb(230, 230, 230, 235));
            String midTxt = mAutoPlay
                ? "AUTO SYNC"
                : String.format(Locale.US, "Avg %+.1f ms", mAvgMs);
            c.drawText(midTxt, w * 0.5f, labelY, mMidTp);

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
                mPaint.setShader(new LinearGradient(
                    0f, barTop, w, barTop,
                    new int[]{Color.argb(185, 230, 230, 235), Color.argb(215, 175, 175, 180), Color.argb(185, 118, 118, 124)},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP
                ));
                c.drawRect(mRect, mPaint);
                mPaint.setShader(null);
            } else {
                float fastRatio = (float) mFast / (float) total;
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
