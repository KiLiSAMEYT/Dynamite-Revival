package tech.dynami.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/**
 * Persistent user preferences for Audio, Language, Background Brightness, Audio Offset, Note Speed,
 * Playzone Width, Note Color Theme (Monochrome Black & White default), Note Light/Glow Effect, Note Thickness,
 * Realtime Judge Stats, Hit Effects, DJMAX Mode, SDVX Mode, and Arcaea Perfect Hit Effect customization.
 */
public final class GameSettings {
    public static final int LANG_VI = 0;
    public static final int LANG_EN = 1;
    public static final int LANG_ZH = 2;

    public static final int THEME_CLASSIC    = 0; // Silver-Cyan / White-Blue (Bạc Xanh / Trắng Xanh - Default!)
    public static final int THEME_ORIG_CYAN  = 1; // Classic Dynamite (Cyan / Coral-Pink / Gold)
    public static final int THEME_ICE        = 2; // Pure Ice (Ice White / Electric Blue / Platinum Gold)
    public static final int THEME_VIOLET     = 3; // Neon Violet / Aqua / Rose
    public static final int THEME_EMERALD    = 4; // Emerald Mint / Bright Gold / Sky Blue
    public static final int THEME_MONOCHROME = 5; // Pure Monochrome Black & White
    public static final int THEME_COUNT      = 6;

    public static final int HIT_FX_NORMAL = 0;
    public static final int HIT_FX_ARCAEA = 1;

    private static final String PREFS_NAME = "dynamite_ui1_settings";
    private static final String KEY_MIGRATED_BW_V04 = "migrated_silver_cyan_v04";
    private static final String KEY_MUSIC_VOL       = "music_vol_pct";
    private static final String KEY_SFX_VOL         = "sfx_vol_pct";
    private static final String KEY_BG_BRIGHT       = "bg_bright_pct";
    private static final String KEY_OFFSET_MS       = "audio_offset_ms";
    private static final String KEY_NOTE_SPEED      = "note_speed";
    private static final String KEY_LANGUAGE        = "ui_lang";
    private static final String KEY_PLAYZONE_W      = "playzone_width_pct";
    private static final String KEY_NOTE_THEME      = "note_color_theme";
    private static final String KEY_NOTE_GLOW       = "note_glow_pct";
    private static final String KEY_NOTE_THICK      = "note_thickness_pct";
    private static final String KEY_REALTIME_STATS  = "show_realtime_stats";
    private static final String KEY_HIT_EFFECTS     = "enable_hit_effects";
    private static final String KEY_CHAR_ON_SELECT  = "show_char_on_select";
    private static final String KEY_MUSIC_EQ_ON     = "enable_music_eq";
    private static final String KEY_MUSIC_EQ_SENS   = "music_eq_sens_pct";

    // v04 Gameplay Modes & Arcaea Hit Effect settings
    private static final String KEY_DJMAX_MODE      = "djmax_mode";
    private static final String KEY_SDVX_MODE       = "sdvx_mode";
    private static final String KEY_HIT_FX_STYLE    = "hit_fx_style";
    private static final String KEY_ARCAEA_SIZE     = "arcaea_size_pct";
    private static final String KEY_ARCAEA_R        = "arcaea_r";
    private static final String KEY_ARCAEA_G        = "arcaea_g";
    private static final String KEY_ARCAEA_B        = "arcaea_b";
    private static final String KEY_ARCAEA_BRIGHT   = "arcaea_bright_pct";

    public int musicVolPct;              // 0..100
    public int sfxVolPct;                // 0..100
    public int bgBrightPct;              // 0..100
    public int offsetMs;                 // -500..+500
    public float noteSpeed;              // 1.0..12.0
    public int language;                 // LANG_VI, LANG_EN, LANG_ZH

    public int playzoneWidthPct;         // 64..90 (default 75% ergonomic 20:9 width)
    public int noteColorTheme;           // 0..4 (monochrome shades)
    public int noteGlowPct;              // 0..100 (adjustable light bloom & trail on notes)
    public int noteThicknessPct;         // 50..180 (0.50x .. 1.80x note bar thickness)
    public boolean showRealtimeStats;    // Toggle top realtime PERFECT/GOOD/Acc/MISS/M.combo HUD
    public boolean enableHitEffects;     // Toggle hit flash + white square particle bursts
    public boolean showCharOnSelect;     // Optional standing character display on Song Select screen
    public boolean enableMusicEqualizer; // Toggle real-time stage Music Equalizer visualizer
    public int equalizerSensitivityPct;  // 20..250% sensitivity for Music Equalizer bars

    public boolean djmaxMode;            // Toggle DJMAX combo multiplier gauge mode (x2..x5)
    public boolean sdvxMode;             // Toggle SDVX directional flick note mode (Blue Left / Red Right)
    public int hitEffectStyle;           // HIT_FX_NORMAL (0) or HIT_FX_ARCAEA (1)
    public int arcaeaSizePct;            // 40..220% size scale for Arcaea Perfect hit effect
    public int arcaeaRed;                // 0..255 R channel
    public int arcaeaGreen;              // 0..255 G channel
    public int arcaeaBlue;               // 0..255 B channel
    public int arcaeaBrightnessPct;      // 20..150% brightness for Arcaea Perfect hit effect

    private final SharedPreferences mPrefs;

    public GameSettings(Context ctx) {
        mPrefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        musicVolPct       = clampInt(mPrefs.getInt(KEY_MUSIC_VOL, 85), 0, 100);
        sfxVolPct         = clampInt(mPrefs.getInt(KEY_SFX_VOL, 75), 0, 100);
        bgBrightPct       = clampInt(mPrefs.getInt(KEY_BG_BRIGHT, 20), 0, 100);
        offsetMs          = clampInt(mPrefs.getInt(KEY_OFFSET_MS, 0), -500, 500);
        noteSpeed         = Math.max(1.0f, Math.min(12.0f, mPrefs.getFloat(KEY_NOTE_SPEED, 5.0f)));
        language          = clampInt(mPrefs.getInt(KEY_LANGUAGE, LANG_VI), 0, 2);

        playzoneWidthPct  = clampInt(mPrefs.getInt(KEY_PLAYZONE_W, 75), 64, 90);
        if (!mPrefs.getBoolean(KEY_MIGRATED_BW_V04, false)) {
            noteColorTheme = THEME_CLASSIC;
            mPrefs.edit()
                .putBoolean(KEY_MIGRATED_BW_V04, true)
                .putInt(KEY_NOTE_THEME, THEME_CLASSIC)
                .apply();
        } else {
            noteColorTheme = clampInt(mPrefs.getInt(KEY_NOTE_THEME, THEME_CLASSIC), 0, THEME_COUNT - 1);
        }
        noteGlowPct             = clampInt(mPrefs.getInt(KEY_NOTE_GLOW, 55), 0, 100);
        noteThicknessPct        = clampInt(mPrefs.getInt(KEY_NOTE_THICK, 100), 50, 180);
        showRealtimeStats       = mPrefs.getBoolean(KEY_REALTIME_STATS, true);
        enableHitEffects        = mPrefs.getBoolean(KEY_HIT_EFFECTS, true);
        showCharOnSelect        = mPrefs.getBoolean(KEY_CHAR_ON_SELECT, false);
        enableMusicEqualizer    = mPrefs.getBoolean(KEY_MUSIC_EQ_ON, true);
        equalizerSensitivityPct = clampInt(mPrefs.getInt(KEY_MUSIC_EQ_SENS, 100), 20, 250);

        djmaxMode           = mPrefs.getBoolean(KEY_DJMAX_MODE, false);
        sdvxMode            = mPrefs.getBoolean(KEY_SDVX_MODE, false);
        hitEffectStyle      = clampInt(mPrefs.getInt(KEY_HIT_FX_STYLE, HIT_FX_NORMAL), HIT_FX_NORMAL, HIT_FX_ARCAEA);
        arcaeaSizePct       = clampInt(mPrefs.getInt(KEY_ARCAEA_SIZE, 100), 40, 220);
        arcaeaRed           = clampInt(mPrefs.getInt(KEY_ARCAEA_R, 198), 0, 255);
        arcaeaGreen         = clampInt(mPrefs.getInt(KEY_ARCAEA_G, 96), 0, 255);
        arcaeaBlue          = clampInt(mPrefs.getInt(KEY_ARCAEA_B, 255), 0, 255);
        arcaeaBrightnessPct = clampInt(mPrefs.getInt(KEY_ARCAEA_BRIGHT, 100), 20, 150);
    }

    public void resetDefaults() {
        musicVolPct             = 85;
        sfxVolPct               = 75;
        bgBrightPct             = 20;
        offsetMs                = 0;
        noteSpeed               = 5.0f;
        playzoneWidthPct        = 75;
        noteColorTheme          = THEME_CLASSIC;
        noteGlowPct             = 55;
        noteThicknessPct        = 100;
        showRealtimeStats       = true;
        enableHitEffects        = true;
        showCharOnSelect        = false;
        enableMusicEqualizer    = true;
        equalizerSensitivityPct = 100;
        djmaxMode               = false;
        sdvxMode                = false;
        hitEffectStyle          = HIT_FX_NORMAL;
        arcaeaSizePct           = 100;
        arcaeaRed               = 198;
        arcaeaGreen             = 96;
        arcaeaBlue              = 255;
        arcaeaBrightnessPct     = 100;
        save();
    }

    public void save() {
        mPrefs.edit()
            .putBoolean(KEY_MIGRATED_BW_V04, true)
            .putInt(KEY_MUSIC_VOL, clampInt(musicVolPct, 0, 100))
            .putInt(KEY_SFX_VOL, clampInt(sfxVolPct, 0, 100))
            .putInt(KEY_BG_BRIGHT, clampInt(bgBrightPct, 0, 100))
            .putInt(KEY_OFFSET_MS, clampInt(offsetMs, -500, 500))
            .putFloat(KEY_NOTE_SPEED, Math.max(1.0f, Math.min(12.0f, noteSpeed)))
            .putInt(KEY_LANGUAGE, clampInt(language, 0, 2))
            .putInt(KEY_PLAYZONE_W, clampInt(playzoneWidthPct, 64, 90))
            .putInt(KEY_NOTE_THEME, clampInt(noteColorTheme, 0, THEME_COUNT - 1))
            .putInt(KEY_NOTE_GLOW, clampInt(noteGlowPct, 0, 100))
            .putInt(KEY_NOTE_THICK, clampInt(noteThicknessPct, 50, 180))
            .putBoolean(KEY_REALTIME_STATS, showRealtimeStats)
            .putBoolean(KEY_HIT_EFFECTS, enableHitEffects)
            .putBoolean(KEY_CHAR_ON_SELECT, showCharOnSelect)
            .putBoolean(KEY_MUSIC_EQ_ON, enableMusicEqualizer)
            .putInt(KEY_MUSIC_EQ_SENS, clampInt(equalizerSensitivityPct, 20, 250))
            .putBoolean(KEY_DJMAX_MODE, djmaxMode)
            .putBoolean(KEY_SDVX_MODE, sdvxMode)
            .putInt(KEY_HIT_FX_STYLE, clampInt(hitEffectStyle, HIT_FX_NORMAL, HIT_FX_ARCAEA))
            .putInt(KEY_ARCAEA_SIZE, clampInt(arcaeaSizePct, 40, 220))
            .putInt(KEY_ARCAEA_R, clampInt(arcaeaRed, 0, 255))
            .putInt(KEY_ARCAEA_G, clampInt(arcaeaGreen, 0, 255))
            .putInt(KEY_ARCAEA_B, clampInt(arcaeaBlue, 0, 255))
            .putInt(KEY_ARCAEA_BRIGHT, clampInt(arcaeaBrightnessPct, 20, 150))
            .apply();
    }

    public float musicVolFloat()         { return clampInt(musicVolPct, 0, 100) / 100.0f; }
    public float sfxVolFloat()           { return clampInt(sfxVolPct, 0, 100) / 100.0f; }
    public float bgBrightFloat()         { return clampInt(bgBrightPct, 0, 100) / 100.0f; }
    public float noteGlowFloat()         { return clampInt(noteGlowPct, 0, 100) / 100.0f; }
    public float noteThicknessScale()    { return clampInt(noteThicknessPct, 50, 180) / 100.0f; }
    public float equalizerSensScale()    { return clampInt(equalizerSensitivityPct, 20, 250) / 100.0f; }
    public float arcaeaSizeScale()       { return clampInt(arcaeaSizePct, 40, 220) / 100.0f; }
    public float arcaeaBrightnessFloat() { return clampInt(arcaeaBrightnessPct, 20, 150) / 100.0f; }

    public float selectBackdropAlpha() {
        if (bgBrightPct <= 0) return 0.0f;
        return 0.08f + (bgBrightFloat() * 0.70f);
    }

    public String themeLabel(int themeIdx) {
        switch (themeIdx) {
            case THEME_ORIG_CYAN:  return tr("Cổ Điển", "Classic Cyan", "经典青金");
            case THEME_ICE:        return tr("Băng Trắng", "Pure Ice", "极地冰白");
            case THEME_VIOLET:     return tr("Neon Tím", "Neon Violet", "霓虹紫");
            case THEME_EMERALD:    return tr("Lục Bảo", "Emerald", "翡翠绿");
            case THEME_MONOCHROME: return tr("Trắng Đen", "Monochrome", "纯黑白");
            default:               return tr("Bạc Xanh", "Silver-Blue", "银白冰蓝");
        }
    }

    // ---- Note Palette Lookup Helpers (Default 0 = Silver-Blue / White-Cyan for instant note-type readability!) ----
    public static int normalBodyColor(int theme) {
        switch (theme) {
            case THEME_ORIG_CYAN:  return Color.rgb(18, 216, 248);
            case THEME_ICE:        return Color.rgb(220, 242, 255);
            case THEME_VIOLET:     return Color.rgb(172, 78, 255);
            case THEME_EMERALD:    return Color.rgb(18, 232, 146);
            case THEME_MONOCHROME: return Color.rgb(238, 238, 242);
            default:               return Color.rgb(232, 242, 252); // Silver-White Tap Note
        }
    }

    public static int normalCoreColor(int theme) {
        switch (theme) {
            case THEME_ORIG_CYAN:  return Color.rgb(218, 255, 255);
            case THEME_VIOLET:     return Color.rgb(242, 218, 255);
            case THEME_EMERALD:    return Color.rgb(220, 255, 240);
            default:               return Color.WHITE;
        }
    }

    public static int chainBodyColor(int theme) {
        switch (theme) {
            case THEME_ORIG_CYAN:  return Color.rgb(255, 76, 122);
            case THEME_ICE:        return Color.rgb(66, 152, 255);
            case THEME_VIOLET:     return Color.rgb(34, 218, 242);
            case THEME_EMERALD:    return Color.rgb(255, 208, 52);
            case THEME_MONOCHROME: return Color.rgb(162, 164, 170);
            default:               return Color.rgb(32, 202, 248); // Crisp Cyan-Blue Chain Note
        }
    }

    public static int chainCoreColor(int theme) {
        switch (theme) {
            case THEME_ORIG_CYAN:  return Color.rgb(255, 195, 212);
            case THEME_ICE:        return Color.rgb(215, 236, 255);
            case THEME_VIOLET:     return Color.rgb(210, 252, 255);
            case THEME_EMERALD:    return Color.rgb(255, 246, 198);
            case THEME_MONOCHROME: return Color.rgb(245, 245, 248);
            default:               return Color.rgb(220, 252, 255);
        }
    }

    public static int holdAccentColor(int theme) {
        switch (theme) {
            case THEME_ORIG_CYAN:  return Color.rgb(255, 198, 62);
            case THEME_ICE:        return Color.rgb(255, 220, 82);
            case THEME_VIOLET:     return Color.rgb(255, 92, 152);
            case THEME_EMERALD:    return Color.rgb(56, 198, 255);
            case THEME_MONOCHROME: return Color.rgb(212, 214, 218);
            default:               return Color.rgb(98, 158, 255); // Steel-Azure Hold Note
        }
    }

    public String tr(String vi, String en, String zh) {
        if (language == LANG_EN) return en;
        if (language == LANG_ZH) return zh;
        return vi;
    }

    public static String trStatic(int lang, String vi, String en, String zh) {
        if (lang == LANG_EN) return en;
        if (lang == LANG_ZH) return zh;
        return vi;
    }

    private static int clampInt(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
