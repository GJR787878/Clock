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
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;

/**
 * 主界面：全屏沉浸的时钟。
 * 所有可调项（主题 / 格式 / 字号 / 亮度 / 秒 / 防烧屏）都收在右上角菜单图标后的设置页。
 */
public class ClockActivity extends AppCompatActivity {

    /** 每 60 秒挪一次像素，减轻 OLED 长时间静止显示的残影 */
    private static final int BURN_IN_SHIFT_INTERVAL_TICKS = 60;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private ClockSettings settings;
    private TimeFormatter formatter;
    private ClockPalette palette;
    private boolean night;
    private int tickCount;
    private boolean receiverRegistered;

    private View root;
    private View content;
    private TextView tvTime;
    private TextView tvDate;
    private TextView tvAmPm;
    private ImageButton btnMenu;
    private GlassClockFaceView clockFace;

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

        settings = new ClockSettings(this);

        // 硬性要求：屏幕常亮。窗口 Flag + 视图 keepScreenOn 双保险，且不提供关闭入口
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root.setKeepScreenOn(true);

        // 等宽数字：否则秒数在 1 和 8 之间切换时，autoSize 会重算字号导致整行跳动
        tvTime.setFontFeatureSettings("tnum");

        btnMenu.setOnClickListener(v ->
                startActivity(new Intent(ClockActivity.this, SettingsActivity.class)));

        rebuildFormatter();
        registerTimeReceiver();
        hideSystemBars();
    }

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
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTicker();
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

        ClockTheme.applyWindow(this, palette);

        rebuildFormatter();
        refresh();
    }

    /**
     * 滑块是「目标字号上限」，实际字号取「不超过该值」且「宽度放得下」的较大值。
     * min 跟着 max 走（0.55 倍），否则大屏上滑块大半行程无效。
     */
    private void applyFontSize(int maxSp) {
        int minSp = Math.max(16, Math.round(maxSp * 0.55f));
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                tvTime, minSp, maxSp, 1, TypedValue.COMPLEX_UNIT_SP);
        tvAmPm.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(12f, maxSp * 0.18f));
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
