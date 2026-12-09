package com.gjr.clock;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.WindowManager;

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

    /** 自定义亮度的下限：再低屏幕基本看不见，没有实用价值 */
    public static final int BRIGHTNESS_MIN = 10;
    public static final int BRIGHTNESS_MAX = 100;
    private static final int BRIGHTNESS_DEFAULT = 80;

    private static final int AUTO_NIGHT_START_HOUR = 21;
    private static final int AUTO_NIGHT_END_HOUR = 7;

    private static final String SP_NAME = "clock_settings";
    private static final String KEY_24H = "is_24h";
    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_FONT = "font_size_sp";
    private static final String KEY_BRIGHTNESS = "brightness_percent";
    private static final String KEY_FOLLOW_BRIGHTNESS = "follow_system_brightness";
    private static final String KEY_SHOW_SECONDS = "show_seconds";
    private static final String KEY_ANTI_BURN = "anti_burn_in";
    private static final String KEY_TIME_FIRST = "time_block_first";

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

    /**
     * 是否跟随系统亮度。旧版本用「亮度 = 0」隐式表示跟随，
     * 这里做了迁移：升级后第一次读会得到等效的布尔值，然后写成显式键。
     */
    public boolean isFollowSystemBrightness() {
        if (sp.contains(KEY_FOLLOW_BRIGHTNESS)) {
            return sp.getBoolean(KEY_FOLLOW_BRIGHTNESS, true);
        }
        boolean follow = sp.getInt(KEY_BRIGHTNESS, 0) <= 0;
        sp.edit().putBoolean(KEY_FOLLOW_BRIGHTNESS, follow).apply();
        return follow;
    }

    public void setFollowSystemBrightness(boolean follow) {
        sp.edit().putBoolean(KEY_FOLLOW_BRIGHTNESS, follow).apply();
    }

    /** 自定义亮度百分比：BRIGHTNESS_MIN ~ BRIGHTNESS_MAX，仅在「不跟随系统」时生效 */
    public int getBrightnessPercent() {
        int value = sp.getInt(KEY_BRIGHTNESS, BRIGHTNESS_DEFAULT);
        if (value < BRIGHTNESS_MIN) return BRIGHTNESS_DEFAULT;
        if (value > BRIGHTNESS_MAX) return BRIGHTNESS_MAX;
        return value;
    }

    public void setBrightnessPercent(int percent) {
        sp.edit().putInt(KEY_BRIGHTNESS, percent).apply();
    }

    /** 窗口亮度：跟随系统时 -1，否则 0.1~1.0 */
    public float getScreenBrightness() {
        if (isFollowSystemBrightness()) {
            return WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        }
        return Math.max(0.1f, Math.min(1f, getBrightnessPercent() / 100f));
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

    /** 竖屏时数字时间是否在上、表盘在下（用交换箭头翻转） */
    public boolean isTimeFirst() {
        return sp.getBoolean(KEY_TIME_FIRST, false);
    }

    public void setTimeFirst(boolean timeFirst) {
        sp.edit().putBoolean(KEY_TIME_FIRST, timeFirst).apply();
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