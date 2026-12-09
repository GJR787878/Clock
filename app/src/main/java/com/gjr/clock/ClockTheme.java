package com.gjr.clock;

import android.app.Activity;
import android.view.Window;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.gjr.glassbutton.GlassButtonStyle;

/**
 * 把配色应用到窗口层（状态栏 / 导航栏图标明暗 / 组件库强调色）。
 * 视图层的颜色由各自 Activity 直接设置。
 */
final class ClockTheme {

    private ClockTheme() {
    }

    static void applyWindow(Activity activity, ClockPalette palette) {
        Window window = activity.getWindow();
        window.setStatusBarColor(palette.background);
        window.setNavigationBarColor(palette.background);

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(palette.onLight);
        controller.setAppearanceLightNavigationBars(palette.onLight);

        // 组件库的强调色是全局静态的，日间必须换成深蓝，否则白底上选中态看不清
        GlassButtonStyle.setAccentColor(palette.accent);
    }
}
