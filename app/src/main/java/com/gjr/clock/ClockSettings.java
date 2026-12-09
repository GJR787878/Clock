package com.gjr.clock;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/**
 * 设置持久化。所有改动即时写入 SharedPreferences，主界面 onResume 重读后整体应用。
 * 注意：屏幕常亮是硬性要求，不提供关闭项，因此这里没有任何 keepScreenOn 键。
 */
public final class ClockSettings {

    /** 主题：跟随时间自动切换 */
    public static final int THEME_AUTO = 0;
    /** 主题：强制日间 */
    public static final int THEME_DAY = 1;
    /** 主题：强制夜间 */
    public static final int THEME_NIGHT = 2;

    public static final int FONT_MIN_SP = 24;
    public static final int FONT_MAX_SP = 120;
    private static final int FONT_DEFAULT_SP = 72;

    /** 亮度：0 表示跟随系统 */
    public static final int BRIGHTNESS_SYSTEM = 0;

    private static final int AUTO_NIGHT_START_HOUR = 21;
    private static final int AUTO_NIGHT_END_HOUR = 7;

    private static final String SP_NAME = "clock_settings";
    private static final String KEY_24H = "is_24h";
    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_FONT = "font_size_sp";
    private static final String KEY_BRIGHTNESS = "brightness_percent";
    private static final String KEY_SHOW_SECONDS = "show_seconds";
    private static final String KEY_ANTI_BURN = "anti_burn_in";

    private final SharedPreferences sp;

    public ClockSettings(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
    }

    public boolean is24Hour() {
        return sp.getBoolean(KEY_24H, true);
    }

    public void set24Hour(boolean value) {
        sp.edit().putBoolean(KEY_24H, value).apply();
    }

    public int getThemeMode() {
        return sp.getInt(KEY_THEME, THEME_NIGHT);
    }

    public void setThemeMode(int mode) {
        sp.edit().putInt(KEY_THEME, mode).apply();
    }

    public int getFontSize() {
        int size = sp.getInt(KEY_FONT, FONT_DEFAULT_SP);
        if (size < FONT_MIN_SP) return FONT_MIN_SP;
        if (size > FONT_MAX_SP) return FONT_MAX_SP;
        return size;
    }

    public void setFontSize(int sizeSp) {
        sp.edit().putInt(KEY_FONT, sizeSp).apply();
    }

    /** 亮度百分比：0 = 跟随系统，10~100 = 固定比例 */
    public int getBrightnessPercent() {
        int value = sp.getInt(KEY_BRIGHTNESS, BRIGHTNESS_SYSTEM);
        if (value < 0) return BRIGHTNESS_SYSTEM;
        if (value > 100) return 100;
        return value;
    }

    public void setBrightnessPercent(int percent) {
        sp.edit().putInt(KEY_BRIGHTNESS, percent).apply();
    }

    /** 窗口亮度：-1 跟随系统，否则 0.1~1.0 */
    public float getScreenBrightness() {
        int percent = getBrightnessPercent();
        if (percent <= 0) return android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        float value = percent / 100f;
        return Math.max(0.1f, Math.min(1f, value));
    }

    public boolean isShowSeconds() {
        return sp.getBoolean(KEY_SHOW_SECONDS, true);
    }

    public void setShowSeconds(boolean value) {
        sp.edit().putBoolean(KEY_SHOW_SECONDS, value).apply();
    }

    public boolean isAntiBurnIn() {
        return sp.getBoolean(KEY_ANTI_BURN, true);
    }

    public void setAntiBurnIn(boolean value) {
        sp.edit().putBoolean(KEY_ANTI_BURN, value).apply();
    }

    /** 当前是否应该用夜间配色（THEME_AUTO 时按 21:00~07:00 判断） */
    public boolean resolveNight() {
        int mode = getThemeMode();
        if (mode == THEME_DAY) return false;
        if (mode == THEME_NIGHT) return true;
        return isNightHour(Calendar.getInstance());
    }

    public static boolean isNightHour(Calendar calendar) {
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        return hour >= AUTO_NIGHT_START_HOUR || hour < AUTO_NIGHT_END_HOUR;
    }
}
