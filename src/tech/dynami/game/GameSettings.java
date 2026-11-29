package tech.dynami.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/**
 * Persistent user preferences for Audio, Language, Background Brightness, Audio Offset, Note Speed,
 * Playzone Width, Note Color Theme, Note Light/Glow Effect, Note Thickness, Realtime Judge Stats, and Hit Effects.
 */
public final class GameSettings {
    public static final int LANG_VI = 0;
    public static final int LANG_EN = 1;
    public static final int LANG_ZH = 2;

    public static final int THEME_CLASSIC = 0; // Cyan / Coral-Pink / Gold
    public static final int THEME_VIOLET  = 1; // Neon Violet / Aqua / Rose
    public static final int THEME_EMERALD = 2; // Emerald Mint / Bright Gold / Sky Blue
    public static final int THEME_ICE     = 3; // Pure Ice White / Electric Blue / Platinum Gold
    public static final int THEME_SAKURA  = 4; // Sakura Pink / Lavender / Warm Peach
    public static final int THEME_COUNT   = 5;

    private static final String PREFS_NAME = "dynamite_ui1_settings";
    private static final String KEY_MUSIC_VOL      = "music_vol_pct";
    private static final String KEY_SFX_VOL        = "sfx_vol_pct";
    private static final String KEY_BG_BRIGHT      = "bg_bright_pct";
    private static final String KEY_OFFSET_MS      = "audio_offset_ms";
    private static final String KEY_NOTE_SPEED     = "note_speed";
    private static final String KEY_LANGUAGE       = "ui_lang";
    private static final String KEY_PLAYZONE_W     = "playzone_width_pct";
    private static final String KEY_NOTE_THEME     = "note_color_theme";
    private static final String KEY_NOTE_GLOW      = "note_glow_pct";
    private static final String KEY_NOTE_THICK     = "note_thickness_pct";
    private static final String KEY_REALTIME_STATS = "show_realtime_stats";
    private static final String KEY_HIT_EFFECTS    = "enable_hit_effects";
    private static final String KEY_CHAR_ON_SELECT = "show_char_on_select";
    private static final String KEY_MUSIC_EQ_ON    = "enable_music_eq";
    private static final String KEY_MUSIC_EQ_SENS  = "music_eq_sens_pct";

    public int musicVolPct;              // 0..100
    public int sfxVolPct;                // 0..100
    public int bgBrightPct;              // 0..100
    public int offsetMs;                 // -500..+500
    public float noteSpeed;              // 1.0..12.0
    public int language;                 // LANG_VI, LANG_EN, LANG_ZH

    public int playzoneWidthPct;         // 64..90 (default 75% ergonomic 20:9 width)
    public int noteColorTheme;           // 0..4
    public int noteGlowPct;              // 0..100 (adjustable light bloom & trail on notes)
    public int noteThicknessPct;         // 50..180 (0.50x .. 1.80x note bar thickness)
    public boolean showRealtimeStats;    // Toggle top realtime PERFECT/GOOD/Acc/MISS/M.combo HUD
    public boolean enableHitEffects;     // Toggle hit flash + white square particle bursts
    public boolean showCharOnSelect;     // Optional standing character display on Song Select screen
    public boolean enableMusicEqualizer; // Toggle real-time stage Music Equalizer visualizer
    public int equalizerSensitivityPct;  // 20..250% sensitivity for Music Equalizer bars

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
        noteColorTheme    = clampInt(mPrefs.getInt(KEY_NOTE_THEME, THEME_CLASSIC), 0, THEME_COUNT - 1);
        noteGlowPct       = clampInt(mPrefs.getInt(KEY_NOTE_GLOW, 55), 0, 100);
        noteThicknessPct  = clampInt(mPrefs.getInt(KEY_NOTE_THICK, 100), 50, 180);
        showRealtimeStats       = mPrefs.getBoolean(KEY_REALTIME_STATS, true);
        enableHitEffects        = mPrefs.getBoolean(KEY_HIT_EFFECTS, true);
        showCharOnSelect        = mPrefs.getBoolean(KEY_CHAR_ON_SELECT, false);
        enableMusicEqualizer    = mPrefs.getBoolean(KEY_MUSIC_EQ_ON, true);
        equalizerSensitivityPct = clampInt(mPrefs.getInt(KEY_MUSIC_EQ_SENS, 100), 20, 250);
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
        save();
    }

    public void save() {
        mPrefs.edit()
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
            .apply();
    }

    public float musicVolFloat()        { return clampInt(musicVolPct, 0, 100) / 100.0f; }
    public float sfxVolFloat()          { return clampInt(sfxVolPct, 0, 100) / 100.0f; }
    public float bgBrightFloat()        { return clampInt(bgBrightPct, 0, 100) / 100.0f; }
    public float noteGlowFloat()        { return clampInt(noteGlowPct, 0, 100) / 100.0f; }
    public float noteThicknessScale()   { return clampInt(noteThicknessPct, 50, 180) / 100.0f; }
    public float equalizerSensScale()   { return clampInt(equalizerSensitivityPct, 20, 250) / 100.0f; }

    public float selectBackdropAlpha() {
        if (bgBrightPct <= 0) return 0.0f;
        return 0.08f + (bgBrightFloat() * 0.70f);
    }

    public String themeLabel(int themeIdx) {
        switch (themeIdx) {
            case THEME_VIOLET:  return tr("Neon Tím", "Neon Violet", "霓虹紫");
            case THEME_EMERALD: return tr("Lục Bảo", "Emerald", "翡翠绿");
            case THEME_ICE:     return tr("Băng Trắng", "Pure Ice", "极地冰白");
            case THEME_SAKURA:  return tr("Anh Đào", "Sakura", "樱花粉");
            default:            return tr("Mặc định", "Classic", "默认青金");
        }
    }

    // ---- Note Palette Lookup Helpers ----
    public static int normalBodyColor(int theme) {
        switch (theme) {
            case THEME_VIOLET:  return Color.rgb(172, 78, 255);
            case THEME_EMERALD: return Color.rgb(18, 232, 146);
            case THEME_ICE:     return Color.rgb(215, 242, 255);
            case THEME_SAKURA:  return Color.rgb(255, 118, 178);
            default:            return Color.rgb(18, 216, 248);
        }
    }

    public static int normalCoreColor(int theme) {
        switch (theme) {
            case THEME_VIOLET:  return Color.rgb(242, 218, 255);
            case THEME_EMERALD: return Color.rgb(220, 255, 240);
            case THEME_ICE:     return Color.rgb(255, 255, 255);
            case THEME_SAKURA:  return Color.rgb(255, 232, 244);
            default:            return Color.rgb(218, 255, 255);
        }
    }

    public static int chainBodyColor(int theme) {
        switch (theme) {
            case THEME_VIOLET:  return Color.rgb(34, 218, 242);
            case THEME_EMERALD: return Color.rgb(255, 208, 52);
            case THEME_ICE:     return Color.rgb(66, 152, 255);
            case THEME_SAKURA:  return Color.rgb(192, 122, 255);
            default:            return Color.rgb(255, 76, 122);
        }
    }

    public static int chainCoreColor(int theme) {
        switch (theme) {
            case THEME_VIOLET:  return Color.rgb(210, 252, 255);
            case THEME_EMERALD: return Color.rgb(255, 246, 198);
            case THEME_ICE:     return Color.rgb(215, 236, 255);
            case THEME_SAKURA:  return Color.rgb(242, 220, 255);
            default:            return Color.rgb(255, 195, 212);
        }
    }

    public static int holdAccentColor(int theme) {
        switch (theme) {
            case THEME_VIOLET:  return Color.rgb(255, 92, 152);
            case THEME_EMERALD: return Color.rgb(56, 198, 255);
            case THEME_ICE:     return Color.rgb(255, 220, 82);
            case THEME_SAKURA:  return Color.rgb(255, 178, 96);
            default:            return Color.rgb(255, 198, 62);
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
