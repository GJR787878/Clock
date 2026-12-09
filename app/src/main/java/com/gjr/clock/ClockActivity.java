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

/**
 * 主界面：全屏沉浸的时钟。
 *
 * 竖屏时表盘与数字时间上下排布，中间的交换箭头把两者位置对调（横屏就是把左右对调）。
 *
 * 字号不在设置页里：点一下时间，时间下方浮出字号滑块，拖完 5 秒自动收起。
 * 原因是 120sp 的预览文字会把平板侧拉面板的浮动窗口撑宽。
 */
public class ClockActivity extends AppCompatActivity {

    /** 每 60 秒挪一次像素，减轻 OLED 长时间静止显示的残影 */
    private static final int BURN_IN_SHIFT_INTERVAL_TICKS = 60;

    /** 字号条：停止操作这么久之后自动收起 */
    private static final long FONT_PANEL_HIDE_DELAY_MS = 5000L;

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

    /** 表盘与时间的互换按钮：竖屏上下换，横屏左右换 */
    private ImageButton btnSwap;
    /** 数字时间那一块（时间 + 上午下午 + 日期 + 字号条），互换时整体搬动 */
    private View timeBlock;

    /** 点时间后浮出的字号条 */
    private View fontPanel;
    private SeekBar seekFontInline;
    private TextView tvFontInlineValue;

    private final Runnable hideFontPanelTask = new Runnable() {
        @Override
        public void run() {
            if (fontPanel != null) {
                fontPanel.setVisibility(View.GONE);
            }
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
            });
        }

        wireFontPanel();

        rebuildFormatter();
        registerTimeReceiver();
        hideSystemBars();
    }

    // ==================== 点时间调字号 ====================

    private void wireFontPanel() {
        if (fontPanel == null) {
            return;
        }
        seekFontInline = fontPanel.findViewById(R.id.seekFontInline);
        tvFontInlineValue = fontPanel.findViewById(R.id.tvFontInlineValue);

        tvTime.setOnClickListener(v -> {
            if (fontPanel.getVisibility() == View.VISIBLE) {
                hideFontPanelNow();
            } else {
                showFontPanel();
            }
        });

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
                scheduleFontPanelHide();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                // 正在拖，别收
                handler.removeCallbacks(hideFontPanelTask);
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                scheduleFontPanelHide();
            }
        });
    }

    private void showFontPanel() {
        if (fontPanel == null) {
            return;
        }
        int sizeSp = settings.getFontSize();
        if (seekFontInline != null) {
            // 这次 setProgress 会回调 onProgressChanged(fromUser=false)，上面已忽略
            seekFontInline.setProgress(sizeSp - ClockSettings.FONT_MIN_SP);
        }
        updateFontInlineLabel(sizeSp);
        fontPanel.setVisibility(View.VISIBLE);
        scheduleFontPanelHide();
    }

    private void hideFontPanelNow() {
        handler.removeCallbacks(hideFontPanelTask);
        if (fontPanel != null) {
            fontPanel.setVisibility(View.GONE);
        }
    }

    private void scheduleFontPanelHide() {
        handler.removeCallbacks(hideFontPanelTask);
        handler.postDelayed(hideFontPanelTask, FONT_PANEL_HIDE_DELAY_MS);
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
        hideFontPanelNow();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTicker();
        hideFontPanelNow();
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

        btnMenu.setImageTintList(ColorStateList.valueOf(palette.textSecondary));
        btnMenu.setAlpha(palette.onLight ? 0.85f : 0.75f);
        if (btnSwap != null) {
            btnSwap.setImageTintList(ColorStateList.valueOf(palette.textSecondary));
            btnSwap.setAlpha(palette.onLight ? 0.75f : 0.55f);
        }

        applyFontPanelStyle();

        ClockTheme.applyWindow(this, palette);

        rebuildFormatter();
        applyClockOrder();
        refresh();
    }

    /** 字号条也用组件库的玻璃底，和设置页的胶囊保持同一套视觉 */
    private void applyFontPanelStyle() {
        if (fontPanel == null) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        GlassButtonDrawable background =
                new GlassButtonDrawable(28f * density, 1f * density, false);
        background.setOnLight(palette.onLight);
        fontPanel.setBackground(background);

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

    /**
     * 字号严格按滑块值渲染，宽度放不下时只压窄字宽（见 {@link TimeTextFitter}）。
     * 之前的 autosize 是等比缩小，上限被屏幕宽度卡在 ~80sp，滑块后半程全是死区。
     */
    private void applyFontSize(int sizeSp) {
        TimeTextFitter.apply(tvTime, sizeSp);
        tvAmPm.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(12f, sizeSp * 0.18f));
        tvDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(16f, sizeSp * 0.20f));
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
        formatter = new TimeFormatter(settings.is24Hour(), settings.isShowSeconds());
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