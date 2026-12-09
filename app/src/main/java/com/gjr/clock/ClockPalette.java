package com.gjr.clock;

/**
 * 日间 / 夜间两套配色。
 *
 * 夜间不再用纯黑底 + 纯白字（对比 21:1，长时间盯着刺眼，OLED 也更容易留残影），
 * 改成 #000 底 + #E8E8E8 字；日间不用纯白（常亮整屏纯白过亮），改成 #F2F2F2 底 + #141414 字。
 */
public final class ClockPalette {

    /** 是否为浅色（日间）配色，决定毛玻璃胶囊走浅色还是深色方案 */
    public final boolean onLight;
    public final int background;
    public final int textPrimary;
    public final int textSecondary;
    public final int accent;
    public final int track;
    public final int dialRing;
    public final int dialTick;
    public final int dialHour;
    public final int dialMinute;

    private ClockPalette(boolean onLight, int background, int textPrimary, int textSecondary,
                         int accent, int track, int dialRing, int dialTick,
                         int dialHour, int dialMinute) {
        this.onLight = onLight;
        this.background = background;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.accent = accent;
        this.track = track;
        this.dialRing = dialRing;
        this.dialTick = dialTick;
        this.dialHour = dialHour;
        this.dialMinute = dialMinute;
    }

    public static ClockPalette night() {
        return new ClockPalette(false,
                0xFF000000,   // 背景
                0xFFE8E8E8,   // 主文字
                0xFF9A9A9A,   // 次文字
                0xFF0A84FF,   // 强调蓝
                0x33FFFFFF,   // 滑块轨道
                0x59FFFFFF,   // 表盘外圈
                0x8CFFFFFF,   // 刻度
                0xFFEDEDED,   // 时针
                0xFFBFBFBF);  // 分针
    }

    public static ClockPalette day() {
        return new ClockPalette(true,
                0xFFF2F2F2,
                0xFF141414,
                0xFF5F5F5F,
                0xFF0050C8,   // 白底上的深蓝，对比度 ≥4.5:1
                0x26000000,
                0x33000000,
                0x99000000,
                0xFF101010,
                0xFF3A3A3A);
    }

    public static ClockPalette of(boolean night) {
        return night ? night() : day();
    }
}
