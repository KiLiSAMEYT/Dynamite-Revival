package tech.dynami.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Arrays;
import java.util.Locale;

/**
 * Interactive 4-Trial Audio/Touch Offset Calibration Wizard ("3 nhịp thường, 1 nhịp bấm"):
 * Each cycle plays 3 regular guide beats ("1 - 2 - 3") followed by 1 accented TAP beat ("BẤM!"),
 * repeated across 4 valid trials using the exact same AudioTimestamp + touch interrupt clock as gameplay.
 */
public final class OffsetWizardView extends FrameLayout implements Choreographer.FrameCallback {
    public interface Callback {
        void onOffsetApplied(int calibratedOffsetMs);
        void onWizardClosed();
    }

    private static final int BEAT_INTERVAL_MS  = 480; // Steady 125 BPM
    private static final int FIRST_BEAT_MS     = 640;
    private static final int BEATS_PER_MEASURE = 4;   // 1 - 2 - 3 - TAP!
    private static final int TOTAL_MEASURES    = 8;   // Up to 8 cycles so user comfortably records 4 taps

    private static final int STATE_READY   = 0;
    private static final int STATE_RUNNING = 1;
    private static final int STATE_DONE    = 2;

    private final AudioEngine mAudio;
    private final GameSettings mSettings;
    private final Callback mCallback;

    private int mState = STATE_READY;
    private PcmAudioPlayer mPlayer;
    private long mStartNano;
    private boolean mClockAnchored = false;
    private double mSmoothHwOffsetMs = 0.0;

    private final int[] mTrialDeltas = new int[4];
    private int mTrialCount = 0;
    private int mLastTappedMeasureIdx = -999;
    private int mRecommendedOffsetMs = 0;
    private long mLastTapFlashWallMs = 0L;

    private final TextView mStatusBannerTv;
    private final TextView[] mTrialValTvs = new TextView[4];
    private final LinearLayout[] mTrialCards = new LinearLayout[4];
    private final PulseStageView mPulseStage;
    private final TextView mStartRetryBtn;
    private final TextView mApplyBtn;

    public OffsetWizardView(Context ctx, AudioEngine audio, GameSettings settings, Callback callback) {
        super(ctx);
        mAudio = audio;
        mSettings = settings;
        mCallback = callback;
        mRecommendedOffsetMs = settings.offsetMs;

        int sw = ctx.getResources().getDisplayMetrics().widthPixels;
        int sh = ctx.getResources().getDisplayMetrics().heightPixels;

        setBackgroundColor(Color.argb(228, 5, 8, 16));
        setClickable(true);

        int cardW = Math.round(sw * 0.80f);
        int padH  = Math.round(sw * 0.026f);
        int padV  = Math.round(sh * 0.030f);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(padH, padV, padH, padV);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.argb(248, 12, 18, 28));
        cardBg.setCornerRadius(sh * 0.032f);
        cardBg.setStroke(Math.max(2, Math.round(sh * 0.003f)), Color.rgb(61, 224, 242));
        card.setBackground(cardBg);
        card.setClickable(true);

        addView(card, new LayoutParams(cardW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // 1. Header Row (clean typography, no leading icons)
        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(mSettings.tr(
            "WIZARD ĐO OFFSET CHUẨN (3 NHỊP DẪN · 1 NHỊP BẤM)",
            "OFFSET CALIBRATION WIZARD (3 GUIDE · 1 TAP)",
            "音频延迟校准向导（3 拍引导 · 1 拍点击）"
        ));
        titleTv.setTextColor(Color.WHITE);
        titleTv.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_PX, sh * 0.036f);
        hdr.addView(titleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeBtn = makePillButton(ctx, mSettings.tr("Đóng", "Close", "关闭"),
            Color.argb(170, 32, 40, 58), Color.rgb(215, 228, 245), sh, new OnClickListener() {
                @Override
                public void onClick(View v) {
                    stopCalibration();
                    if (mCallback != null) mCallback.onWizardClosed();
                }
            });
        hdr.addView(closeBtn);
        card.addView(hdr, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2. Instruction / Live Status Banner
        mStatusBannerTv = new TextView(ctx);
        mStatusBannerTv.setTextColor(Color.rgb(185, 238, 255));
        mStatusBannerTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mStatusBannerTv.setTextSize(TypedValue.COMPLEX_UNIT_PX, sh * 0.029f);
        mStatusBannerTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        stLp.topMargin = Math.round(sh * 0.015f);
        card.addView(mStatusBannerTv, stLp);

        // 3. Interactive Visual 3-Guide-1-Tap Stage
        mPulseStage = new PulseStageView(ctx);
        LinearLayout.LayoutParams psLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.round(sh * 0.30f)
        );
        psLp.topMargin = Math.round(sh * 0.018f);
        card.addView(mPulseStage, psLp);

        // 4. Four Trial Result Slots (`Lần thử 1` .. `Lần thử 4`)
        LinearLayout trialsRow = new LinearLayout(ctx);
        trialsRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 4; i++) {
            LinearLayout slot = new LinearLayout(ctx);
            slot.setOrientation(LinearLayout.VERTICAL);
            slot.setGravity(Gravity.CENTER);
            int sPadV = Math.round(sh * 0.014f);
            slot.setPadding(8, sPadV, 8, sPadV);
            mTrialCards[i] = slot;

            TextView lbl = new TextView(ctx);
            lbl.setText(mSettings.tr("Lần thử " + (i + 1), "Trial " + (i + 1), "第 " + (i + 1) + " 次"));
            lbl.setTextColor(Color.rgb(175, 195, 222));
            lbl.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_PX, sh * 0.025f);
            lbl.setGravity(Gravity.CENTER);
            slot.addView(lbl);

            TextView val = new TextView(ctx);
            val.setText("— ms");
            val.setTextColor(Color.WHITE);
            val.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            val.setTextSize(TypedValue.COMPLEX_UNIT_PX, sh * 0.036f);
            val.setGravity(Gravity.CENTER);
            mTrialValTvs[i] = val;
            slot.addView(val);

            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) slp.leftMargin = Math.round(sw * 0.012f);
            trialsRow.addView(slot, slp);
        }
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        trLp.topMargin = Math.round(sh * 0.020f);
        card.addView(trialsRow, trLp);

        // 5. Bottom Action Row
        LinearLayout actRow = new LinearLayout(ctx);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        actRow.setGravity(Gravity.CENTER);

        mStartRetryBtn = makePillButton(ctx, "", Color.rgb(28, 128, 168), Color.WHITE, sh, new OnClickListener() {
            @Override
            public void onClick(View v) {
                startCalibration();
            }
        });
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, Math.round(sh * 0.086f), 1f);
        actRow.addView(mStartRetryBtn, b1Lp);

        mApplyBtn = makePillButton(ctx, "", Color.rgb(38, 208, 152), Color.rgb(8, 22, 18), sh, new OnClickListener() {
            @Override
            public void onClick(View v) {
                stopCalibration();
                mSettings.offsetMs = Math.max(-500, Math.min(500, mRecommendedOffsetMs));
                mSettings.save();
                mAudio.playTapSfx();
                if (mCallback != null) mCallback.onOffsetApplied(mSettings.offsetMs);
            }
        });
        LinearLayout.LayoutParams b2Lp = new LinearLayout.LayoutParams(0, Math.round(sh * 0.086f), 1.15f);
        b2Lp.leftMargin = Math.round(sw * 0.016f);
        actRow.addView(mApplyBtn, b2Lp);

        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        actLp.topMargin = Math.round(sh * 0.022f);
        card.addView(actRow, actLp);

        refreshUiState(sh);
    }

    private TextView makePillButton(Context ctx, String text, int fillCol, int fgCol, int sh, OnClickListener onClick) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fgCol);
        tv.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, sh * 0.029f);
        tv.setGravity(Gravity.CENTER);
        int padH = Math.round(sh * 0.036f);
        int padV = Math.round(sh * 0.014f);
        tv.setPadding(padH, padV, padH, padV);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillCol);
        gd.setCornerRadius(sh * 0.045f);
        gd.setStroke(Math.max(1, Math.round(sh * 0.0022f)), Color.argb(120, 255, 255, 255));
        tv.setBackground(gd);
        tv.setOnClickListener(onClick);
        return tv;
    }

    private void refreshUiState(int sh) {
        for (int i = 0; i < 4; i++) {
            boolean filled = (i < mTrialCount);
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(filled ? Color.argb(110, 32, 168, 210) : Color.argb(150, 18, 24, 38));
            gd.setCornerRadius(sh * 0.022f);
            gd.setStroke(Math.max(1, Math.round(sh * 0.0022f)),
                filled ? Color.rgb(61, 224, 242) : Color.argb(65, 255, 255, 255));
            mTrialCards[i].setBackground(gd);

            if (filled) {
                mTrialValTvs[i].setText(String.format(Locale.US, "%+d ms", mTrialDeltas[i]));
                mTrialValTvs[i].setTextColor(Color.rgb(165, 250, 255));
            } else {
                mTrialValTvs[i].setText("— ms");
                mTrialValTvs[i].setTextColor(Color.argb(130, 190, 205, 225));
            }
        }

        if (mState == STATE_READY) {
            mStatusBannerTv.setText(mSettings.tr(
                "Nghe 3 nhịp thường (1 - 2 - 3) rồi CHẠM đúng vào nhịp thứ 4 (BẤM!) — lặp lại đủ 4 chu kỳ",
                "Listen to 3 guide beats (1 - 2 - 3), then TAP on the 4th beat (TAP!) — repeat 4 times",
                "先听 3 拍引导拍 (1 - 2 - 3)，在第 4 拍重音点击 — 共完成 4 轮校准"
            ));
            mStartRetryBtn.setText(mSettings.tr("BẮT ĐẦU ĐO (4 CHU KỲ)", "START CALIBRATION", "开始校准测试"));
            mApplyBtn.setVisibility(View.GONE);
        } else if (mState == STATE_RUNNING) {
            mStartRetryBtn.setText(mSettings.tr("ĐO LẠI TỪ ĐẦU", "RESTART TEST", "重新开始"));
            mApplyBtn.setVisibility(View.GONE);
        } else {
            mStatusBannerTv.setText(String.format(Locale.US,
                mSettings.tr(
                    "Đã hoàn tất 4 chu kỳ! Offset chuẩn đề xuất cho thiết bị của bạn:  %+d ms",
                    "4 cycles complete! Recommended calibrated Offset:  %+d ms",
                    "4 轮校准完成！推荐最佳音频延迟 Offset:  %+d ms"
                ),
                mRecommendedOffsetMs
            ));
            mStartRetryBtn.setText(mSettings.tr("ĐO LẠI 4 CHU KỲ", "TEST AGAIN", "重新校准"));
            mApplyBtn.setVisibility(View.VISIBLE);
            mApplyBtn.setText(String.format(Locale.US,
                mSettings.tr("ÁP DỤNG OFFSET (%+d ms)", "APPLY OFFSET (%+d ms)", "应用延迟 (%+d ms)"),
                mRecommendedOffsetMs
            ));
        }
        mPulseStage.invalidate();
    }

    public void startCalibration() {
        stopCalibration();
        mTrialCount = 0;
        mLastTappedMeasureIdx = -999;
        mClockAnchored = false;
        mSmoothHwOffsetMs = 0.0;

        int sh = getResources().getDisplayMetrics().heightPixels;
        try {
            mPlayer = mAudio.prepareOffsetWizardPlayer(BEAT_INTERVAL_MS, FIRST_BEAT_MS, TOTAL_MEASURES);
            mPlayer.setOnCompletionListener(new PcmAudioPlayer.OnCompletionListener() {
                @Override
                public void onCompletion() {
                    post(new Runnable() {
                        @Override
                        public void run() {
                            if (mState == STATE_RUNNING && mTrialCount < 4) {
                                mState = STATE_READY;
                                mStatusBannerTv.setText(mSettings.tr(
                                    "Chưa đủ 4 lần chạm ở nhịp thứ 4 — hãy bấm Bắt đầu đo để thử lại nhé!",
                                    "Fewer than 4 taps recorded on beat 4 — press Start to try again!",
                                    "未满 4 次第 4 拍有效点击，请重新测试！"
                                ));
                                refreshUiState(getResources().getDisplayMetrics().heightPixels);
                            }
                        }
                    });
                }
            });
            mState = STATE_RUNNING;
            mStartNano = SystemClock.elapsedRealtimeNanos();
            mPlayer.start();
            refreshUiState(sh);
            Choreographer.getInstance().postFrameCallback(this);
        } catch (Throwable t) {
            mState = STATE_READY;
            refreshUiState(sh);
        }
    }

    public void stopCalibration() {
        Choreographer.getInstance().removeFrameCallback(this);
        mAudio.stopWizardAudio();
        mPlayer = null;
        if (mState == STATE_RUNNING) {
            mState = STATE_READY;
        }
    }

    private double currentWizardAudioMsAt(long refNano) {
        double rawMs = (refNano - mStartNano) / 1_000_000.0;
        return rawMs + mSmoothHwOffsetMs;
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (mState != STATE_RUNNING || mPlayer == null) return;
        long nowNano = SystemClock.elapsedRealtimeNanos();
        long refNano = (Math.abs(nowNano - frameTimeNanos) < 50_000_000L)
            ? (frameTimeNanos + 6_000_000L)
            : nowNano;
        double rawMs = (refNano - mStartNano) / 1_000_000.0;

        if (mPlayer.isPlaying()) {
            double spkMs = mPlayer.getSpeakerPositionMs(refNano);
            if (spkMs > 3.0) {
                if (!mClockAnchored) {
                    mSmoothHwOffsetMs = spkMs - rawMs;
                    mClockAnchored = true;
                } else {
                    double drift = spkMs - (rawMs + mSmoothHwOffsetMs);
                    mSmoothHwOffsetMs += drift * (Math.abs(drift) > 65.0 ? 0.55 : 0.12);
                }
            }
        }

        double audioMs = rawMs + mSmoothHwOffsetMs;
        int beatIdx = (int) Math.floor((audioMs - FIRST_BEAT_MS + 90.0) / BEAT_INTERVAL_MS);
        int stepInCycle = (beatIdx < 0) ? 0 : (beatIdx % BEATS_PER_MEASURE);
        if (stepInCycle < 3) {
            mStatusBannerTv.setText(String.format(Locale.US,
                mSettings.tr(
                    "Nhịp dẫn:  %d / 3  —  Chuẩn bị BẤM ở nhịp thứ 4!   (Đã đo: %d / 4)",
                    "Guide beat:  %d / 3  —  Get ready to TAP on beat 4!   (Recorded: %d / 4)",
                    "引导节拍:  %d / 3  —  准备在第 4 拍点击！   (已记录: %d / 4)"
                ), stepInCycle + 1, mTrialCount
            ));
        } else {
            mStatusBannerTv.setText(String.format(Locale.US,
                mSettings.tr(
                    "NHỊP 4: BẤM NGAY!   (Đã ghi nhận: %d / 4 chu kỳ)",
                    "BEAT 4: TAP NOW!   (Recorded: %d / 4 cycles)",
                    "第 4 拍：立即点击！   (已记录: %d / 4 轮)"
                ), mTrialCount
            ));
        }

        mPulseStage.invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    private void handleUserTapOnStage(MotionEvent ev) {
        if (mState == STATE_READY) {
            startCalibration();
            return;
        }
        if (mState != STATE_RUNNING || mTrialCount >= 4) return;

        long nowNano   = SystemClock.elapsedRealtimeNanos();
        long nowUpMs   = SystemClock.uptimeMillis();
        long eventUpMs = ev != null ? ev.getEventTime() : nowUpMs;
        long ageMs     = Math.max(0L, Math.min(45L, nowUpMs - eventUpMs));
        double audioMs = currentWizardAudioMsAt(nowNano - ageMs * 1_000_000L);

        double firstTapTargetMs = FIRST_BEAT_MS + 3.0 * BEAT_INTERVAL_MS;
        double measureSpanMs    = BEATS_PER_MEASURE * (double) BEAT_INTERVAL_MS;
        int measureIdx = (int) Math.round((audioMs - firstTapTargetMs) / measureSpanMs);
        if (measureIdx < 0 || measureIdx >= TOTAL_MEASURES || measureIdx == mLastTappedMeasureIdx) return;

        double targetBeatMs = firstTapTargetMs + measureIdx * measureSpanMs;
        int deltaMs = (int) Math.round(audioMs - targetBeatMs);
        // Only accept taps intended for the 4th beat (within ±260 ms of Beat 4)
        if (Math.abs(deltaMs) > 260) return;

        mLastTappedMeasureIdx = measureIdx;
        mLastTapFlashWallMs = SystemClock.uptimeMillis();
        mTrialDeltas[mTrialCount] = deltaMs;
        mTrialCount++;
        mAudio.playChainSfx();

        int sh = getResources().getDisplayMetrics().heightPixels;
        if (mTrialCount >= 4) {
            int[] sorted = Arrays.copyOf(mTrialDeltas, 4);
            Arrays.sort(sorted);
            double weighted = 0.15 * sorted[0] + 0.35 * sorted[1] + 0.35 * sorted[2] + 0.15 * sorted[3];
            mRecommendedOffsetMs = (int) Math.round(weighted);
            mState = STATE_DONE;
            stopCalibration();
            mState = STATE_DONE;
        }
        refreshUiState(sh);
    }

    @Override
    protected void onDetachedFromWindow() {
        stopCalibration();
        super.onDetachedFromWindow();
    }

    /**
     * Visual 4-step (`1 - 2 - 3 - BẤM!`) beat tracker + converging target ring inside the Offset Wizard.
     */
    private final class PulseStageView extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();

        PulseStageView(Context ctx) {
            super(ctx);
            mText.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            mText.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                handleUserTapOnStage(event);
                return true;
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            mRect.set(2f, 2f, w - 2f, h - 2f);
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(Color.argb(215, 8, 13, 22));
            c.drawRoundRect(mRect, h * 0.10f, h * 0.10f, mPaint);

            long flashAge = SystemClock.uptimeMillis() - mLastTapFlashWallMs;
            float tapFlash = (flashAge >= 0 && flashAge < 230L) ? (1f - flashAge / 230f) : 0f;

            if (tapFlash > 0.01f) {
                mPaint.setColor(Color.argb(Math.round(98f * tapFlash), 68, 240, 192));
                c.drawRoundRect(mRect, h * 0.10f, h * 0.10f, mPaint);
            }

            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(Math.max(2f, h * 0.012f));
            mPaint.setColor(tapFlash > 0.05f ? Color.WHITE : Color.argb(125, 61, 224, 242));
            c.drawRoundRect(mRect, h * 0.10f, h * 0.10f, mPaint);

            float cx = w * 0.5f, cy = h * 0.56f;

            if (mState == STATE_RUNNING) {
                double audioMs = currentWizardAudioMsAt(SystemClock.elapsedRealtimeNanos());
                double relBeats = (audioMs - FIRST_BEAT_MS) / (double) BEAT_INTERVAL_MS;
                int curBeatIdx = (int) Math.floor(relBeats + 0.06);
                int activeStep = (curBeatIdx < 0) ? -1 : (curBeatIdx % 4);
                double frac = relBeats - Math.floor(relBeats);
                float beatPulse = (relBeats >= 0.0 && frac >= 0.0 && frac <= 0.38)
                    ? (float) (1.0 - frac / 0.38)
                    : 0f;

                // Top 4-Beat Sequence Pills (`1` — `2` — `3` — `BẤM!`)
                String tapWord = mSettings.tr("BẤM!", "TAP!", "点击!");
                String[] labels = new String[]{"1", "2", "3", tapWord};
                float stepSpanW = Math.min(w * 0.78f, h * 2.55f);
                float startX = cx - stepSpanW * 0.5f;
                float slotW  = stepSpanW / 4f;
                float pillY  = h * 0.17f;
                float pillH  = h * 0.21f;

                for (int s = 0; s < 4; s++) {
                    boolean isTapStep = (s == 3);
                    boolean isLit = (s == activeStep);
                    float px1 = startX + s * slotW + slotW * 0.08f;
                    float px2 = startX + (s + 1) * slotW - slotW * 0.08f;
                    mRect.set(px1, pillY - pillH * 0.5f, px2, pillY + pillH * 0.5f);

                    mPaint.setStyle(Paint.Style.FILL);
                    if (isLit) {
                        mPaint.setColor(isTapStep ? Color.argb(235, 42, 226, 165) : Color.argb(210, 42, 178, 232));
                    } else {
                        mPaint.setColor(isTapStep ? Color.argb(72, 42, 185, 140) : Color.argb(60, 24, 34, 52));
                    }
                    c.drawRoundRect(mRect, pillH * 0.5f, pillH * 0.5f, mPaint);

                    mPaint.setStyle(Paint.Style.STROKE);
                    mPaint.setStrokeWidth(Math.max(1.5f, h * 0.009f));
                    mPaint.setColor(isLit ? Color.WHITE : (isTapStep ? Color.rgb(72, 232, 178) : Color.argb(90, 180, 205, 235)));
                    c.drawRoundRect(mRect, pillH * 0.5f, pillH * 0.5f, mPaint);

                    mText.setTextSize(pillH * 0.56f);
                    mText.setColor(isLit && isTapStep ? Color.rgb(8, 26, 20) : Color.WHITE);
                    c.drawText(labels[s], (px1 + px2) * 0.5f, pillY + pillH * 0.20f, mText);
                }

                // Approaching Ring converging onto Target Circle right at Beat 4 (`cyclePos == 3.0`)
                double cyclePos = relBeats >= 0.0 ? (relBeats - Math.floor(relBeats / 4.0) * 4.0) : (relBeats + 4.0);
                double beatsUntilTap = 3.0 - cyclePos;
                if (beatsUntilTap < -0.35) beatsUntilTap += 4.0;

                float baseR = h * 0.19f;
                if (beatsUntilTap >= 0.0 && beatsUntilTap <= 1.25) {
                    float approachR = baseR * (1.0f + (float) (beatsUntilTap / 1.25) * 0.92f);
                    mPaint.setStyle(Paint.Style.STROKE);
                    mPaint.setStrokeWidth(Math.max(3f, h * 0.020f));
                    mPaint.setColor(Color.argb(220, 72, 245, 190));
                    c.drawCircle(cx, cy + h * 0.08f, approachR, mPaint);
                }

                boolean onTapBeat = (activeStep == 3);
                mPaint.setStyle(Paint.Style.FILL);
                mPaint.setColor(onTapBeat
                    ? Color.argb(Math.round(75f + 125f * beatPulse), 62, 238, 178)
                    : Color.argb(Math.round(30f + 70f * beatPulse), 61, 224, 248));
                c.drawCircle(cx, cy + h * 0.08f, baseR, mPaint);

                mPaint.setStyle(Paint.Style.STROKE);
                mPaint.setStrokeWidth(Math.max(2.5f, h * 0.018f));
                mPaint.setColor(onTapBeat ? Color.rgb(120, 255, 205) : Color.argb(175, 61, 224, 248));
                c.drawCircle(cx, cy + h * 0.08f, baseR, mPaint);

                mText.setTextSize(h * 0.135f);
                mText.setColor(Color.WHITE);
                c.drawText(mSettings.tr("CHẠM VÀO ĐÂY Ở NHỊP 4 (BẤM!)", "TAP HERE ON BEAT 4 (TAP!)", "在第 4 拍重音点击此处！"),
                    cx, cy + h * 0.125f, mText);
            } else if (mState == STATE_DONE) {
                mText.setTextSize(h * 0.23f);
                mText.setColor(Color.rgb(92, 245, 185));
                c.drawText(String.format(Locale.US, "Offset: %+d ms", mRecommendedOffsetMs), cx, cy - h * 0.06f, mText);

                mText.setTextSize(h * 0.12f);
                mText.setColor(Color.argb(215, 210, 228, 248));
                String detail = String.format(Locale.US, "(%+d ms  ·  %+d ms  ·  %+d ms  ·  %+d ms)",
                    mTrialDeltas[0], mTrialDeltas[1], mTrialDeltas[2], mTrialDeltas[3]);
                c.drawText(detail, cx, cy + h * 0.16f, mText);
            } else {
                mText.setTextSize(h * 0.15f);
                mText.setColor(Color.rgb(175, 242, 255));
                c.drawText(mSettings.tr("CHẠM ĐỂ BẮT ĐẦU (1 - 2 - 3 - BẤM!)", "TAP TO START (1 - 2 - 3 - TAP!)", "点击开始校准 (1 - 2 - 3 - 点击!)"),
                    cx, cy + h * 0.02f, mText);
            }
        }
    }
}
