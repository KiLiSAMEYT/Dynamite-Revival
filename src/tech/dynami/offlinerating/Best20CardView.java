package tech.dynami.offlinerating;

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
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import java.util.Locale;

/**
 * Renders one slanted parallelogram card on the Best-20 board, faithfully matching ORPCardView in orp_ui.m.
 */
public final class Best20CardView extends View {
    public static final int COL_ACCENT = Color.rgb(61, 214, 255);
    public static final int COL_GOLD   = Color.rgb(255, 204, 64);
    public static final int COL_TEXT   = Color.rgb(240, 246, 255);
    public static final int COL_DIM    = Color.rgb(160, 176, 204);
    public static final int COL_FAINT  = Color.argb(140, 160, 176, 204);

    private int mRank; // 0-based
    private boolean mFilled;
    private boolean mIsRankedPlay;
    private String mTitle = "";
    private String mDiffLabel = "";
    private String mDetail = "";
    private String mScore = "";
    private String mAcc = "";
    private String mRating = "";
    private String mBadge = "";
    private String mCoverPath = "";
    private float mAccNorm;
    private int mDiffColor = COL_DIM;
    private Bitmap mCoverBitmap;

    private final Paint mBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mArtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    private final TextPaint mTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mSubPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mDetailPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mScorePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mAccPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mRatingPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mRankPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mInitialPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mBadgePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    private final Path mCardPath = new Path();
    private final Path mArtPath = new Path();
    private final Path mStripPath = new Path();
    private final Path mTrackPath = new Path();
    private final Path mAccPath = new Path();
    private final RectF mTmpRect = new RectF();
    private final Matrix mBmpMatrix = new Matrix();

    public Best20CardView(Context context, int rank) {
        super(context);
        mRank = rank;
        mBorderPaint.setStyle(Paint.Style.STROKE);
        Typeface sansBold = Typeface.create("sans-serif", Typeface.BOLD);
        Typeface monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);

        mTitlePaint.setTypeface(sansBold);
        mSubPaint.setTypeface(sansBold);
        mDetailPaint.setTypeface(Typeface.MONOSPACE);
        mScorePaint.setTypeface(monoBold);
        mAccPaint.setTypeface(monoBold);
        mRatingPaint.setTypeface(monoBold);
        mRankPaint.setTypeface(monoBold);
        mInitialPaint.setTypeface(sansBold);
        mBadgePaint.setTypeface(sansBold);
    }

    public static int difficultyColor(String label) {
        if (label == null || label.isEmpty()) return COL_DIM;
        int sp = label.indexOf(' ');
        String cls = (sp > 0 ? label.substring(0, sp) : label).toUpperCase(Locale.US);
        if ("CASUAL".equals(cls)) return Color.rgb(96, 214, 140);
        if ("NORMAL".equals(cls)) return Color.rgb(86, 164, 255);
        if ("HARD".equals(cls))   return Color.rgb(255, 150, 72);
        if ("MEGA".equals(cls))   return Color.rgb(214, 104, 255);
        if ("GIGA".equals(cls))   return Color.rgb(190, 200, 218);
        if ("TERA".equals(cls))   return Color.rgb(255, 92, 116);
        // Per Custom_Import_Tutorial_EN.md: custom difficulty names use the TERA layout/color!
        return Color.rgb(255, 92, 116);
    }

    public void setEmpty(int rank) {
        mRank = rank;
        mFilled = false;
        mIsRankedPlay = false;
        mTitle = "—";
        mDiffLabel = "";
        mDetail = "";
        mScore = "";
        mAcc = "";
        mRating = "";
        mBadge = "";
        mCoverPath = "";
        mCoverBitmap = null;
        mAccNorm = 0f;
        mDiffColor = COL_DIM;
        invalidate();
    }

    public void bindPlay(int rank, String title, String difficulty, double constant,
                         int score, int perfect, int good, int miss,
                         double rating, double accuracy, String coverPath, Bitmap cachedCover) {
        mRank = rank;
        mFilled = true;
        mIsRankedPlay = (constant > 0.0 && rating >= 0.0);
        mTitle = title != null ? title : "";
        String diffStr = difficulty != null ? difficulty : "?";
        mDiffLabel = mIsRankedPlay
            ? String.format(Locale.US, "%s  ·  D %.2f", diffStr, constant)
            : String.format(Locale.US, "%s  ·  Unranked", diffStr);
        mDetail = String.format(Locale.US, "P%d  G%d  M%d", perfect, good, miss);
        mScore = String.format(Locale.US, "%07d", score);
        mAcc = String.format(Locale.US, "%.2f%%", accuracy * 100.0);
        mRating = mIsRankedPlay ? String.format(Locale.US, "%.2f", rating) : "UNR";
        if (miss == 0 && good == 0 && perfect > 0) mBadge = "AP";
        else if (miss == 0 && (perfect + good) > 0) mBadge = "FC";
        else mBadge = "";
        mAccNorm = (float) Math.max(0.0, Math.min(1.0, accuracy));
        mDiffColor = difficultyColor(difficulty);
        mCoverPath = coverPath != null ? coverPath : "";
        mCoverBitmap = cachedCover;
        invalidate();
    }

    public String getCoverPath() {
        return mCoverPath;
    }

    public void setCoverBitmap(Bitmap bmp) {
        mCoverBitmap = bmp;
        invalidate();
    }

    private static void makeParallelogram(Path out, float left, float top, float right, float bottom, float skew) {
        out.reset();
        out.moveTo(left + skew, top);
        out.lineTo(right, top);
        out.lineTo(right - skew, bottom);
        out.lineTo(left, bottom);
        out.close();
    }

    private String computeInitial() {
        if (mTitle == null || mTitle.isEmpty()) return "";
        for (int i = 0; i < mTitle.length(); ) {
            int cp = mTitle.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) {
                return new String(Character.toChars(Character.toUpperCase(cp)));
            }
            i += Character.charCount(cp);
        }
        int cp = mTitle.codePointAt(0);
        return new String(Character.toChars(cp));
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        renderCard(c, getWidth(), getHeight());
    }

    public void renderCard(Canvas c, int w, int h) {
        if (w <= 4 || h <= 4) return;

        float sk = h * 0.26f;
        float artW = h * 1.18f;
        float stripW = Math.max(2.5f, h * 0.065f);

        makeParallelogram(mCardPath, 0f, 0f, w, h, sk);

        // 1. Card background gradient
        mBgPaint.setShader(new LinearGradient(
            0, 0, w, h,
            Color.argb(208, 30, 40, 68),
            Color.argb(224, 10, 14, 28),
            Shader.TileMode.CLAMP
        ));
        c.save();
        c.clipPath(mCardPath);
        c.drawPath(mCardPath, mBgPaint);

        // 2. Artwork parallelogram tile
        makeParallelogram(mArtPath, 0f, 0f, artW + sk, h, sk);
        if (mFilled && mCoverBitmap != null && !mCoverBitmap.isRecycled()) {
            c.save();
            c.clipPath(mArtPath);
            float bw = mCoverBitmap.getWidth();
            float bh = mCoverBitmap.getHeight();
            float targetW = artW + sk;
            float scale = Math.max(targetW / bw, (float) h / bh);
            float dx = (targetW - bw * scale) * 0.5f;
            float dy = (h - bh * scale) * 0.5f;
            mBmpMatrix.reset();
            mBmpMatrix.postScale(scale, scale);
            mBmpMatrix.postTranslate(dx, dy);
            c.drawBitmap(mCoverBitmap, mBmpMatrix, mBmpPaint);
            c.restore();
        } else {
            int c1, c2;
            if (mFilled) {
                long hash = 5381;
                for (int i = 0; i < mTitle.length(); i++) hash = hash * 33 + mTitle.charAt(i);
                float hue = (float) (Math.abs(hash) % 360L);
                c1 = Color.HSVToColor(new float[]{hue, 0.42f, 0.72f});
                c2 = Color.HSVToColor(new float[]{(hue + 36f) % 360f, 0.55f, 0.26f});
            } else {
                c1 = Color.rgb(52, 62, 86);
                c2 = Color.rgb(22, 28, 44);
            }
            mArtPaint.setShader(new LinearGradient(0, 0, artW + sk, h, c1, c2, Shader.TileMode.CLAMP));
            c.drawPath(mArtPath, mArtPaint);

            if (mFilled) {
                String init = computeInitial();
                mInitialPaint.setTextSize(h * 0.50f);
                mInitialPaint.setColor(Color.argb(140, 255, 255, 255));
                mInitialPaint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fm = mInitialPaint.getFontMetrics();
                float cx = (artW + sk) * 0.5f;
                float cy = h * 0.5f - (fm.ascent + fm.descent) * 0.5f;
                c.drawText(init, cx, cy, mInitialPaint);
            }
        }

        // 3. Difficulty strip along right slanted edge of artwork
        makeParallelogram(mStripPath, artW - stripW, 0f, artW + sk, h, sk);
        mFillPaint.setColor(mFilled ? mDiffColor : Color.argb(28, 255, 255, 255));
        c.drawPath(mStripPath, mFillPaint);

        // 4. Rank badge (top-left inside slanted corner)
        float rBw = Math.max(h * 0.36f, 18f);
        float rBh = Math.max(h * 0.30f, 15f);
        float rBx = sk * 0.58f + h * 0.06f;
        float rBy = h * 0.08f;
        mTmpRect.set(rBx, rBy, rBx + rBw, rBy + rBh);
        int rankBg;
        int rankFg;
        if (mFilled && mRank < 3) {
            if (mRank == 0) rankBg = COL_GOLD;
            else if (mRank == 1) rankBg = Color.rgb(214, 224, 240);
            else rankBg = Color.rgb(226, 150, 100);
            rankFg = Color.rgb(10, 14, 26);
        } else {
            rankBg = Color.argb(135, 0, 0, 0);
            rankFg = COL_TEXT;
        }
        mFillPaint.setColor(rankBg);
        c.drawRoundRect(mTmpRect, h * 0.07f, h * 0.07f, mFillPaint);
        mRankPaint.setTextSize(rBh * 0.68f);
        mRankPaint.setColor(rankFg);
        mRankPaint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics rfm = mRankPaint.getFontMetrics();
        c.drawText(String.valueOf(mRank + 1), mTmpRect.centerX(),
                   mTmpRect.centerY() - (rfm.ascent + rfm.descent) * 0.5f, mRankPaint);

        // 5. Text layout regions
        float leftX = artW + sk * 0.55f + h * 0.14f;
        float rightPad = sk * 0.55f + h * 0.14f;
        float ratingColW = h * 1.48f;
        float scoreColW = h * 1.72f;
        float ratingRightX = w - rightPad;
        float scoreRightX = ratingRightX - ratingColW;
        float titleMaxW = Math.max(20f, scoreRightX - scoreColW - leftX - h * 0.12f);

        if (mFilled) {
            // Potential PTT 0.00 or UNR (rightmost, vertically centered)
            mRatingPaint.setTextSize(mIsRankedPlay ? h * 0.36f : h * 0.28f);
            mRatingPaint.setColor(!mIsRankedPlay ? COL_FAINT : (mRank < 3 ? COL_GOLD : COL_ACCENT));
            mRatingPaint.setTextAlign(Paint.Align.RIGHT);
            Paint.FontMetrics rtf = mRatingPaint.getFontMetrics();
            c.drawText(mRating, ratingRightX, h * 0.52f - (rtf.ascent + rtf.descent) * 0.5f, mRatingPaint);

            // Score + Accuracy (middle-right column)
            mScorePaint.setTextSize(h * 0.31f);
            mScorePaint.setColor(COL_TEXT);
            mScorePaint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(mScore, scoreRightX, h * 0.43f, mScorePaint);

            mAccPaint.setTextSize(h * 0.20f);
            mAccPaint.setColor(mAccNorm >= 0.95f ? COL_GOLD : COL_DIM);
            mAccPaint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(mAcc, scoreRightX, h * 0.72f, mAccPaint);

            // Song title (top-left of content area)
            mTitlePaint.setTextSize(h * 0.255f);
            mTitlePaint.setColor(COL_TEXT);
            mTitlePaint.setTextAlign(Paint.Align.LEFT);
            CharSequence ellipTitle = TextUtils.ellipsize(mTitle, mTitlePaint, titleMaxW, TextUtils.TruncateAt.END);
            c.drawText(ellipTitle, 0, ellipTitle.length(), leftX, h * 0.34f, mTitlePaint);

            // Difficulty + D constant + FC/AP badge
            mSubPaint.setTextSize(h * 0.195f);
            mSubPaint.setColor(mDiffColor);
            mSubPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText(mDiffLabel, leftX, h * 0.58f, mSubPaint);

            if (!mBadge.isEmpty()) {
                float subW = mSubPaint.measureText(mDiffLabel);
                float bx = leftX + subW + h * 0.12f;
                float bw = h * 0.42f;
                float bh = h * 0.23f;
                float by = h * 0.58f - bh * 0.80f;
                if (bx + bw < scoreRightX - scoreColW) {
                    mTmpRect.set(bx, by, bx + bw, by + bh);
                    boolean ap = "AP".equals(mBadge);
                    mFillPaint.setColor(ap ? COL_GOLD : COL_ACCENT);
                    c.drawRoundRect(mTmpRect, h * 0.05f, h * 0.05f, mFillPaint);
                    mBadgePaint.setTextSize(bh * 0.72f);
                    mBadgePaint.setColor(Color.rgb(10, 14, 26));
                    mBadgePaint.setTextAlign(Paint.Align.CENTER);
                    Paint.FontMetrics bfm = mBadgePaint.getFontMetrics();
                    c.drawText(mBadge, mTmpRect.centerX(),
                               mTmpRect.centerY() - (bfm.ascent + bfm.descent) * 0.5f, mBadgePaint);
                }
            }

            // P/G/M details
            mDetailPaint.setTextSize(h * 0.17f);
            mDetailPaint.setColor(COL_FAINT);
            mDetailPaint.setTextAlign(Paint.Align.LEFT);
            c.drawText(mDetail, leftX, h * 0.80f, mDetailPaint);

            // Bottom accuracy bar
            float barLeft = leftX - sk * 0.18f;
            float barRight = scoreRightX;
            float barW = Math.max(0f, barRight - barLeft);
            float barH = Math.max(2f, h * 0.045f);
            float barTop = h - barH - h * 0.06f;
            float bSkew = barH * 0.3f;
            makeParallelogram(mTrackPath, barLeft, barTop, barRight, barTop + barH, bSkew);
            mFillPaint.setColor(Color.argb(24, 255, 255, 255));
            c.drawPath(mTrackPath, mFillPaint);
            if (mAccNorm > 0f) {
                makeParallelogram(mAccPath, barLeft, barTop, barLeft + barW * mAccNorm, barTop + barH, bSkew);
                mFillPaint.setColor(Color.argb(215, Color.red(mDiffColor), Color.green(mDiffColor), Color.blue(mDiffColor)));
                c.drawPath(mAccPath, mFillPaint);
            }
        } else {
            mTitlePaint.setTextSize(h * 0.25f);
            mTitlePaint.setColor(Color.argb(90, 160, 176, 204));
            mTitlePaint.setTextAlign(Paint.Align.LEFT);
            c.drawText("—", leftX, h * 0.56f, mTitlePaint);
        }

        c.restore();

        // 6. Parallelogram outer border
        mBorderPaint.setStrokeWidth(Math.max(1.5f, h * 0.032f));
        if (mFilled && mRank == 0) {
            mBorderPaint.setColor(Color.argb(220, 255, 204, 64));
        } else if (mFilled) {
            mBorderPaint.setColor(Color.argb(45, 255, 255, 255));
        } else {
            mBorderPaint.setColor(Color.argb(20, 255, 255, 255));
        }
        makeParallelogram(mCardPath, 1f, 1f, w - 1f, h - 1f, sk);
        c.drawPath(mCardPath, mBorderPaint);
    }
}
