package com.gjr.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.ViewCompat;

import com.gjr.glassbutton.GlassButtonDrawable;
import com.gjr.glassbutton.GlassLiquidSurfaceDrawable;

import java.util.Locale;

/**
 * 主界面：全屏沉浸的时钟。
 *
 * 平时屏幕上只有表盘和时间。点一下时间（或表盘），时间下方浮出「字号滑块」、
 * 表盘与时间之间浮出「交换箭头」，停手 5 秒后一起淡出。
 *
 * 这两个控件常驻布局、只切换 VISIBLE/INVISIBLE —— INVISIBLE 仍然占位，
 * 所以出现和消失都不会推挤表盘与时间，也不会盖住任何文字。
 */
public class ClockActivity extends AppCompatActivity {

    /** 每 60 秒挪一次像素，减轻 OLED 长时间静止显示的残影 */
    private static final int BURN_IN_SHIFT_INTERVAL_TICKS = 60;

    /** 临时控件：停止操作这么久之后自动收起 */
    private static final long CONTROLS_HIDE_DELAY_MS = 5000L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private ClockSettings settings;
    private TimeFormatter formatter;
    private ClockPalette palette;
    private boolean night;
    private int tickCount;
    private boolean receiverRegistered;

    private View root;
    private LinearLayout content;
    private TextView tvTime;
    private TextView tvDate;
    private TextView tvAmPm;
    private ImageButton btnMenu;
    private GlassClockFaceView clockFace;

    /** 表盘与时间的互换按钮：竖屏上下换，横屏左右换；平时隐藏 */
    private ImageButton btnSwap;
    /** 数字时间那一块（时间 + 上午下午 + 日期 + 字号条），互换时整体搬动 */
    private View timeBlock;

    /** 时间下方的字号条，平时隐藏 */
    private View fontPanel;
    private SeekBar seekFontInline;
    private TextView tvFontInlineValue;

    /** 设置按钮的常态透明度（日间稍高、夜间稍低），呼出/收起都以它为目标值 */
    private float menuBaseAlpha = 0.8f;

    private boolean controlsVisible;

    /** 日期基准字号（px）：按主字号比例算出来，太长时在此基础上等比缩，不换行 */
    private float dateBasePx;

    private final Runnable hideControlsTask = new Runnable() {
        @Override
        public void run() {
            animateHideControls();
        }
    };

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            long now = System.currentTimeMillis();
            // 对齐到下一个整秒，避免秒累计漂移
            handler.postDelayed(this, 1000L - (now % 1000L));
        }
    };

    private final BroadcastReceiver timeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // 系统时间/时区/语言变了，SimpleDateFormat 是创建时固定时区的，必须重建
            rebuildFormatter();
            applyDateFit(settings.getFontSize());
            refresh();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clock);

        root = findViewById(R.id.root);
        content = findViewById(R.id.content);
        tvTime = findViewById(R.id.tvTime);
        tvDate = findViewById(R.id.tvDate);
        tvAmPm = findViewById(R.id.tvAmPm);
        btnMenu = findViewById(R.id.btnMenu);
        clockFace = findViewById(R.id.clockFace);
        btnSwap = findViewById(R.id.btnSwap);
        timeBlock = findViewById(R.id.timeBlock);
        fontPanel = findViewById(R.id.fontPanel);

        settings = new ClockSettings(this);

        // 硬性要求：屏幕常亮。窗口 Flag + 视图 keepScreenOn 双保险，且不提供关闭入口
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root.setKeepScreenOn(true);

        // 等宽数字：秒数在 1 和 8 之间切换时不希望整行宽度跳变
        tvTime.setFontFeatureSettings("tnum");

        // 宽度变化（旋转 / 换布局 / 字号变化）都要重算横向压缩比
        tvTime.addOnLayoutChangeListener(
                (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                        TimeTextFitter.applyScale(tvTime));

        btnMenu.setOnClickListener(v ->
                startActivity(new Intent(ClockActivity.this, SettingsActivity.class)));

        if (btnSwap != null) {
            btnSwap.setOnClickListener(v -> {
                settings.setTimeFirst(!settings.isTimeFirst());
                applyClockOrder();
                // 换完继续显示，重置 5 秒倒计时，方便连着调
                showControls();
            });
        }

        // 点时间或表盘都能呼出这组临时控件
        tvTime.setOnClickListener(v -> toggleControls());
        if (clockFace != null) {
            clockFace.setOnClickListener(v -> toggleControls());
        }

        wireFontPanel();

        rebuildFormatter();
        registerTimeReceiver();
        hideSystemBars();
    }

    // ==================== 临时控件：字号条 + 交换箭头 ====================

    private void wireFontPanel() {
        if (fontPanel == null) {
            return;
        }
        seekFontInline = fontPanel.findViewById(R.id.seekFontInline);
        tvFontInlineValue = fontPanel.findViewById(R.id.tvFontInlineValue);

        if (seekFontInline == null) {
            return;
        }
        seekFontInline.setMax(ClockSettings.FONT_MAX_SP - ClockSettings.FONT_MIN_SP);
        seekFontInline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) {
                    return;
                }
                int sizeSp = ClockSettings.FONT_MIN_SP + progress;
                // 拖动即时生效，同时写盘，下次进来还是这个字号
                settings.setFontSize(sizeSp);
                applyFontSize(sizeSp);
                updateFontInlineLabel(sizeSp);
                scheduleControlsHide();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                // 正在拖，别收
                handler.removeCallbacks(hideControlsTask);
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                scheduleControlsHide();
            }
        });
    }

    private void toggleControls() {
        if (controlsVisible) {
            animateHideControls();
        } else {
            showControls();
        }
    }

    private void showControls() {
        int sizeSp = settings.getFontSize();
        if (seekFontInline != null) {
            // 这次 setProgress 会回调 onProgressChanged(fromUser=false)，上面已忽略
            seekFontInline.setProgress(sizeSp - ClockSettings.FONT_MIN_SP);
        }
        updateFontInlineLabel(sizeSp);

        controlsVisible = true;

        fadeIn(fontPanel, 180, 1f);
        // 设置齿轮和滑块、箭头同一时机出现，平时屏幕上干净得只剩时间
        fadeIn(btnMenu, 160, menuBaseAlpha);
        if (btnSwap != null) {
            // 箭头带一点放大进来，比纯淡入更有指示性
            btnSwap.animate().cancel();
            btnSwap.setAlpha(0f);
            btnSwap.setScaleX(0.72f);
            btnSwap.setScaleY(0.72f);
            btnSwap.setVisibility(View.VISIBLE);
            btnSwap.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(200)
                    .start();
        }

        scheduleControlsHide();
    }

    private void fadeIn(View view, int duration, float targetAlpha) {
        if (view == null) {
            return;
        }
        view.animate().cancel();
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate().alpha(targetAlpha).setDuration(duration).start();
    }

    /** 淡出后切成 INVISIBLE：仍占位，不会因为消失而让时间跳一下 */
    private void animateHideControls() {
        handler.removeCallbacks(hideControlsTask);
        if (!controlsVisible) {
            return;
        }
        controlsVisible = false;

        fadeOut(fontPanel, 140);
        fadeOut(btnSwap, 140);
        fadeOut(btnMenu, 140);
    }

    private void fadeOut(final View view, int duration) {
        if (view == null) {
            return;
        }
        view.animate().cancel();
        view.animate()
                .alpha(0f)
                .setDuration(duration)
                .withEndAction(() -> {
                    view.setVisibility(View.INVISIBLE);
                    view.setAlpha(1f);
                })
                .start();
    }

    private void hideControlsNow() {
        handler.removeCallbacks(hideControlsTask);
        controlsVisible = false;
        View[] views = new View[]{fontPanel, btnSwap, btnMenu};
        for (View view : views) {
            if (view == null) {
                continue;
            }
            view.animate().cancel();
            view.setAlpha(1f);
            view.setScaleX(1f);
            view.setScaleY(1f);
            view.setVisibility(View.INVISIBLE);
        }
        if (btnMenu != null) {
            btnMenu.setAlpha(menuBaseAlpha);
        }
    }

    private void scheduleControlsHide() {
        handler.removeCallbacks(hideControlsTask);
        handler.postDelayed(hideControlsTask, CONTROLS_HIDE_DELAY_MS);
    }

    private void updateFontInlineLabel(int sizeSp) {
        if (tvFontInlineValue != null) {
            tvFontInlineValue.setText(getString(R.string.value_sp, sizeSp));
        }
    }

    // ==================== 生命周期 ====================

    @Override
    protected void onResume() {
        super.onResume();
        applySettings();
        startTicker();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopTicker();
        hideControlsNow();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTicker();
        hideControlsNow();
        if (receiverRegistered) {
            unregisterReceiver(timeReceiver);
            receiverRegistered = false;
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    // ==================== 设置应用 ====================

    private void applySettings() {
        night = settings.resolveNight();
        palette = ClockPalette.of(night);

        root.setBackgroundColor(palette.background);
        tvTime.setTextColor(palette.textPrimary);
        tvDate.setTextColor(palette.textSecondary);
        tvAmPm.setTextColor(palette.textSecondary);

        clockFace.setPalette(palette);
        clockFace.setShowSeconds(settings.isShowSeconds());

        applyFontSize(settings.getFontSize());
        applyBrightness();

        menuBaseAlpha = palette.onLight ? 0.85f : 0.75f;
        btnMenu.setImageTintList(ColorStateList.valueOf(palette.textSecondary));
        btnMenu.animate().cancel();
        btnMenu.setAlpha(menuBaseAlpha);
        if (!controlsVisible) {
            btnMenu.setVisibility(View.INVISIBLE);
        }
        if (btnSwap != null) {
            btnSwap.setImageTintList(ColorStateList.valueOf(palette.textSecondary));
        }

        applyGlassStyles();

        ClockTheme.applyWindow(this, palette);

        rebuildFormatter();
        applyClockOrder();
        refresh();
    }

    /** 字号条与交换箭头都用组件库的玻璃底，和设置页的胶囊保持同一套视觉 */
    private void applyGlassStyles() {
        float density = getResources().getDisplayMetrics().density;

        if (fontPanel != null) {
            fontPanel.setBackground(glassBackground(28f * density, density));
        }

        // 交换箭头与设置齿轮同一套圆形玻璃片：同尺寸、同金属描边、同高光
        applyCircleGlass(btnSwap);
        applyCircleGlass(btnMenu);

        if (seekFontInline != null) {
            ColorStateList accent = ColorStateList.valueOf(palette.accent);
            seekFontInline.setProgressTintList(accent);
            seekFontInline.setThumbTintList(accent);
            seekFontInline.setProgressBackgroundTintList(
                    ColorStateList.valueOf(palette.track));
        }
        if (tvFontInlineValue != null) {
            tvFontInlineValue.setTextColor(palette.textSecondary);
        }
    }

    /** 给圆形按钮贴玻璃底；宽度还没测量出来时先用一个足够大的圆角兜底，量到之后再按真实半径重贴 */
    private void applyCircleGlass(final ImageButton button) {
        if (button == null) {
            return;
        }
        button.setPadding(0, 0, 0, 0);
        drawCircleGlass(button, 0f);
        button.post(() -> drawCircleGlass(button, button.getMeasuredWidth() / 2f));
    }

    private void drawCircleGlass(ImageButton button, float radiusPx) {
        float density = getResources().getDisplayMetrics().density;
        float radius = radiusPx > 0f ? radiusPx : 999f * density;
        button.setBackground(glassBackground(radius, density));
    }

    /**
     * 主界面控件的玻璃底板。
     *
     * 夜间换成组件库的液态玻璃表面（渐变玻璃 + 顶面受光 + 底部内阴影 + 斜向亮边），
     * 和设置页的卡片同一套；日间仍走浅色胶囊底，因为那套亮边是为深色底设计的。
     */
    private android.graphics.drawable.Drawable glassBackground(float radiusPx, float density) {
        if (!palette.onLight) {
            GlassLiquidSurfaceDrawable surface = new GlassLiquidSurfaceDrawable(radiusPx);
            surface.setGradientColors(0xE0555560, 0x88303034);
            surface.setTintColor(0x33FFFFFF);
            surface.setTranslucency(1f);
            surface.setAccentColor(palette.accent);
            surface.setLensEnabled(false);
            return surface;
        }
        GlassButtonDrawable light = new GlassButtonDrawable(radiusPx, 1f * density, false);
        light.setOnLight(true);
        return light;
    }

    /**
     * 字号严格按滑块值渲染，宽度放不下时只压窄字宽（见 {@link TimeTextFitter}）。
     * 之前的 autosize 是等比缩小，上限被屏幕宽度卡在 ~80sp，滑块后半程全是死区。
     */
    private void applyFontSize(int sizeSp) {
        TimeTextFitter.apply(tvTime, sizeSp);
        tvAmPm.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(12f, sizeSp * 0.18f));
        applyDateFit(sizeSp);
    }

    /**
     * 日期跟随系统语言（含星期），并且始终单行、居中、不溢出：
     * 先按主字号比例定基准，若这一行的实际宽度超出可用宽度就等比缩小，
     * 而不是让它换行或被裁掉——换行会把「居中对着时间」破坏掉。
     */
    private void applyDateFit(int sizeSp) {
        if (tvDate == null) {
            return;
        }
        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        dateBasePx = Math.max(16f, sizeSp * 0.20f) * scaledDensity;
        tvDate.setTextSize(TypedValue.COMPLEX_UNIT_PX, dateBasePx);
        shrinkDateIfNeeded();
    }

    /** 日期太长时等比缩小；宽高还没测量出来就等下一次刷新 */
    private void shrinkDateIfNeeded() {
        if (tvDate == null || dateBasePx <= 0f) {
            return;
        }
        int avail = tvDate.getWidth() - tvDate.getPaddingLeft() - tvDate.getPaddingRight();
        if (avail <= 0) {
            return;
        }
        float measured = tvDate.getPaint().measureText(String.valueOf(tvDate.getText()));
        if (measured <= avail) {
            tvDate.setTextSize(TypedValue.COMPLEX_UNIT_PX, dateBasePx);
            return;
        }
        float minPx = 11f * getResources().getDisplayMetrics().scaledDensity;
        tvDate.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                Math.max(minPx, dateBasePx * avail / measured));
    }

    /**
     * 按设置把「表盘 / 交换箭头 / 时间块」重新挂到容器里。
     * 三个子视图的 LayoutParams（含 weight）原样带上，重排不会丢权重。
     * 竖屏容器是 vertical、横屏是 horizontal，箭头方向跟着容器朝向走。
     */
    private void applyClockOrder() {
        if (content == null || btnSwap == null || timeBlock == null || clockFace == null) {
            return;
        }
        if (content.getChildCount() < 3) {
            return;
        }

        ViewGroup.LayoutParams lpClock = clockFace.getLayoutParams();
        ViewGroup.LayoutParams lpSwap = btnSwap.getLayoutParams();
        ViewGroup.LayoutParams lpTime = timeBlock.getLayoutParams();

        boolean timeFirst = settings.isTimeFirst();

        content.removeAllViews();
        if (timeFirst) {
            content.addView(timeBlock, lpTime);
            content.addView(btnSwap, lpSwap);
            content.addView(clockFace, lpClock);
        } else {
            content.addView(clockFace, lpClock);
            content.addView(btnSwap, lpSwap);
            content.addView(timeBlock, lpTime);
        }

        // 横屏里图标先转 90°，再按是否互换翻 180°，暗示再点一次会换回来
        float baseRotation = content.getOrientation() == LinearLayout.HORIZONTAL ? 90f : 0f;
        btnSwap.setRotation(baseRotation + (timeFirst ? 180f : 0f));

        tvTime.post(() -> TimeTextFitter.applyScale(tvTime));
    }

    private void applyBrightness() {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.screenBrightness = settings.getScreenBrightness();
        getWindow().setAttributes(params);
    }

    private void rebuildFormatter() {
        if (settings == null) return;
        // 用资源配置里的首选语言（不是进程级 Locale）：Android 13+ 给应用单独设语言时也能对上
        Locale appLocale = getResources().getConfiguration().getLocales().get(0);
        formatter = new TimeFormatter(settings.is24Hour(), settings.isShowSeconds(), appLocale);
    }

    // ==================== 每秒刷新 ====================

    private void refresh() {
        if (formatter == null || palette == null) {
            return;
        }

        // 自动主题：跨过 21:00 / 07:00 时切一次
        if (settings.getThemeMode() == ClockSettings.THEME_AUTO
                && settings.resolveNight() != night) {
            applySettings();
            return;
        }

        long now = System.currentTimeMillis();
        tvTime.setText(formatter.time(now));
        tvDate.setText(formatter.date(now));
        shrinkDateIfNeeded();

        if (formatter.showsAmPm()) {
            tvAmPm.setVisibility(View.VISIBLE);
            tvAmPm.setText(formatter.amPm(now));
        } else {
            tvAmPm.setVisibility(View.GONE);
        }

        // 秒数开关或 12/24 制变了，文本宽度也变了，重新算一次压缩比
        TimeTextFitter.applyScale(tvTime);

        clockFace.setTime(now);

        tickCount++;
        if (tickCount % BURN_IN_SHIFT_INTERVAL_TICKS == 0) {
            applyBurnInShift();
        }
    }

    private void applyBurnInShift() {
        if (!settings.isAntiBurnIn()) {
            content.setTranslationX(0f);
            content.setTranslationY(0f);
            return;
        }
        float range = 3f * getResources().getDisplayMetrics().density;
        content.setTranslationX((float) ((Math.random() * 2 - 1) * range));
        content.setTranslationY((float) ((Math.random() * 2 - 1) * range));
    }

    // ==================== 生命周期辅助 ====================

    private void startTicker() {
        stopTicker();
        handler.post(ticker);
    }

    private void stopTicker() {
        handler.removeCallbacks(ticker);
    }

    private void registerTimeReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        filter.addAction(Intent.ACTION_LOCALE_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(timeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(timeReceiver, filter);
        }
        receiverRegistered = true;
    }

    private void hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller =
                ViewCompat.getWindowInsetsController(getWindow().getDecorView());
        if (controller == null) {
            return;
        }
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }
}