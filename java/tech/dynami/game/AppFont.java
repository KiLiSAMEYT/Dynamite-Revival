package tech.dynami.game;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.widget.TextView;

/**
 * Central font provider enforcing the non-bold Eurostile Alternative Regular typeface
 * ("fonts/eurostile_alt_regular.ttf", weight 400, Typeface.NORMAL) across the entire game.
 */
public final class AppFont {
    private static volatile Typeface sRegular;

    private AppFont() {}

    public static Typeface regular(Context ctx) {
        if (sRegular != null) return sRegular;
        synchronized (AppFont.class) {
            if (sRegular == null && ctx != null) {
                try {
                    sRegular = Typeface.createFromAsset(ctx.getAssets(), "fonts/eurostile_alt_regular.ttf");
                } catch (Throwable ignored) {
                    sRegular = Typeface.create("sans-serif", Typeface.NORMAL);
                }
            }
        }
        return sRegular != null ? sRegular : Typeface.DEFAULT;
    }

    public static void apply(TextView tv) {
        if (tv == null) return;
        tv.setTypeface(regular(tv.getContext()), Typeface.NORMAL);
        if (tv.getPaint() != null) {
            tv.getPaint().setFakeBoldText(false);
        }
    }

    public static void applyPaint(Context ctx, Paint p) {
        if (p == null) return;
        p.setTypeface(regular(ctx));
        p.setFakeBoldText(false);
    }
}
