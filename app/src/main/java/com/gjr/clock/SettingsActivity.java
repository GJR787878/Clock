package com.gjr.clock;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.gjr.glassbutton.GlassCapsuleButton;

import java.util.ArrayList;
import java.util.List;

/**
 * 设置页。
 *
 * 手机：从右上角菜单图标进来的整页二级页（全屏 Activity）。
 * 平板（smallestScreenWidthDp >= 600）：同一个页面走浮动窗口主题，变成从右侧滑入的面板，
 * 主界面时钟留在后面并压暗，点面板外侧即可关闭——即「侧拉菜单」。
 *
 * 这里只放不会改变自身宽度的选项。字号（含预览）已经搬到主界面：点时间就地弹滑块，
 * 因为 120sp 的预览文字会把浮动窗口撑宽。
 */
public class SettingsActivity extends AppCompatActivity {

    private ClockSettings settings;
    private ClockPalette palette;

    private final List<GlassCapsuleButton> capsules = new ArrayList<>();

    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvBrightValue;
    private final List<TextView> secondaryTexts = new ArrayList<>();

    private SeekBar seekBright;

    private GlassCapsuleButton btnThemeAuto;
    private GlassCapsuleButton btnThemeDay;
    private GlassCapsuleButton btnThemeNight;
    private GlassCapsuleButton btnFormat24;
    private GlassCapsuleButton btnFormat12;
    private GlassCapsuleButton btnFollowBright;
    private GlassCapsuleButton btnSeconds;
    private GlassCapsuleButton btnBurn;

    /** 亮度是否跟随系统（对应界面上那枚开关，关掉后才用滑块的自定义亮度） */
    private boolean followSystemBrightness;

    /** 平板上面板的固定像素宽度；0 表示不是平板、不走面板形态 */
    private int panelWidthPx;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureWindow();

        settings = new ClockSettings(this);
        palette = ClockPalette.of(settings.resolveNight());

        setContentView(R.layout.activity_settings);

        // 内容加进来之后再钉一次宽度：浮动窗口默认按内容包裹，
        // 不重复设置的话窗口会跟着内容变宽（之前字号预览就是这么把面板撑开的）
        if (panelWidthPx > 0) {
            getWindow().setLayout(panelWidthPx, WindowManager.LayoutParams.MATCH_PARENT);
        }

        bindViews();
        applyPalette();
        loadConfig();
        wireListeners();

        // 进页面就把窗口亮度对齐到当前设置，否则从主界面（可能是自定义 40%）跳进来会突然变亮
        applyBrightness();
    }

    /**
     * 平板把本页变成右侧滑入面板：宽度固定不超过 400dp、高满屏、后面压暗。
     * 这些是窗口级属性，必须先于 setContentView 设置。
     */
    private void configureWindow() {
        if (!getResources().getBoolean(R.bool.is_tablet)) {
            return;
        }
        panelWidthPx = Math.min(
                Math.round(getResources().getDisplayMetrics().widthPixels * 0.42f), dp(400));

        Window window = getWindow();
        window.setGravity(Gravity.END);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

        WindowManager.LayoutParams params = window.getAttributes();
        params.width = panelWidthPx;
        params.height = WindowManager.LayoutParams.MATCH_PARENT;
        params.dimAmount = 0.55f;
        window.setAttributes(params);

        // 点面板外侧的遮罩区域等同于点主界面
        setFinishOnTouchOutside(true);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void bindViews() {
        tvTitle = findViewById(R.id.tvTitle);
        tvSubtitle = findViewById(R.id.tvSubtitle);
        tvBrightValue = findViewById(R.id.tvBrightValue);

        secondaryTexts.add(tvSubtitle);
        secondaryTexts.add(findViewById(R.id.tvLabelTheme));
        secondaryTexts.add(findViewById(R.id.tvLabelFormat));
        secondaryTexts.add(findViewById(R.id.tvLabelBrightnessFollow));
        secondaryTexts.add(findViewById(R.id.tvLabelBrightnessCustom));
        secondaryTexts.add(findViewById(R.id.tvLabelSeconds));
        secondaryTexts.add(findViewById(R.id.tvLabelBurn));
        secondaryTexts.add(findViewById(R.id.tvFontTip));
        secondaryTexts.add(tvBrightValue);

        seekBright = findViewById(R.id.seekBright);

        btnThemeAuto = findViewById(R.id.btnThemeAuto);
        btnThemeDay = findViewById(R.id.btnThemeDay);
        btnThemeNight = findViewById(R.id.btnThemeNight);
        btnFormat24 = findViewById(R.id.btnFormat24);
        btnFormat12 = findViewById(R.id.btnFormat12);
        btnFollowBright = findViewById(R.id.btnFollowBright);
        btnSeconds = findViewById(R.id.btnSeconds);
        btnBurn = findViewById(R.id.btnBurn);
        GlassCapsuleButton btnBack = findViewById(R.id.btnBack);

        capsules.add(btnThemeAuto);
        capsules.add(btnThemeDay);
        capsules.add(btnThemeNight);
        capsules.add(btnFormat24);
        capsules.add(btnFormat12);
        capsules.add(btnFollowBright);
        capsules.add(btnSeconds);
        capsules.add(btnBurn);
        capsules.add(btnBack);

        findViewById(R.id.root).setBackgroundColor(palette.background);
    }

    /** 页面内所有颜色都跟着当前主题走（夜间纯黑底，与主界面一致） */
    private void applyPalette() {
        tvTitle.setTextColor(palette.textPrimary);
        for (TextView tv : secondaryTexts) {
            tv.setTextColor(palette.textSecondary);
        }

        for (GlassCapsuleButton button : capsules) {
            button.setGlassOnLight(palette.onLight);
        }

        ColorStateList accent = ColorStateList.valueOf(palette.accent);
        seekBright.setProgressTintList(accent);
        seekBright.setThumbTintList(accent);
        seekBright.setProgressBackgroundTintList(ColorStateList.valueOf(palette.track));

        ClockTheme.applyWindow(this, palette);
    }

    private void loadConfig() {
        followSystemBrightness = settings.isFollowSystemBrightness();
        seekBright.setMax(ClockSettings.BRIGHTNESS_MAX - ClockSettings.BRIGHTNESS_MIN);
        seekBright.setProgress(settings.getBrightnessPercent() - ClockSettings.BRIGHTNESS_MIN);

        updateThemeSelection();
        updateFormatSelection();
        updateSecondsRow();
        updateBurnRow();
        updateBrightnessUi();
    }

    private void wireListeners() {
        btnThemeAuto.setOnClickListener(v -> changeTheme(ClockSettings.THEME_AUTO));
        btnThemeDay.setOnClickListener(v -> changeTheme(ClockSettings.THEME_DAY));
        btnThemeNight.setOnClickListener(v -> changeTheme(ClockSettings.THEME_NIGHT));

        btnFormat24.setOnClickListener(v -> changeFormat(true));
        btnFormat12.setOnClickListener(v -> changeFormat(false));

        btnFollowBright.setOnClickListener(v -> {
            followSystemBrightness = !followSystemBrightness;
            settings.setFollowSystemBrightness(followSystemBrightness);
            updateBrightnessUi();
            // 开关一动就改窗口亮度，不用等退出设置页
            applyBrightness();
        });

        seekBright.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) {
                    settings.setBrightnessPercent(ClockSettings.BRIGHTNESS_MIN + progress);
                }
                updateBrightnessValue();
                if (!followSystemBrightness) {
                    // 拖动过程中即时生效，边拖边看
                    applyBrightness();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });

        btnSeconds.setOnClickListener(v -> {
            settings.setShowSeconds(!settings.isShowSeconds());
            updateSecondsRow();
        });

        btnBurn.setOnClickListener(v -> {
            settings.setAntiBurnIn(!settings.isAntiBurnIn());
            updateBurnRow();
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    // ==================== 状态刷新 ====================

    private void changeTheme(int mode) {
        if (settings.getThemeMode() == mode) {
            return;
        }
        settings.setThemeMode(mode);
        // 整页重绘：主题切换会改动背景、文字、胶囊配色、系统栏图标，重建最不容易漏
        recreate();
    }

    private void changeFormat(boolean is24Hour) {
        if (settings.is24Hour() == is24Hour) {
            return;
        }
        settings.set24Hour(is24Hour);
        updateFormatSelection();
    }

    private void updateThemeSelection() {
        int mode = settings.getThemeMode();
        btnThemeAuto.setGlassSelected(mode == ClockSettings.THEME_AUTO);
        btnThemeDay.setGlassSelected(mode == ClockSettings.THEME_DAY);
        btnThemeNight.setGlassSelected(mode == ClockSettings.THEME_NIGHT);
    }

    private void updateFormatSelection() {
        boolean is24Hour = settings.is24Hour();
        btnFormat24.setGlassSelected(is24Hour);
        btnFormat12.setGlassSelected(!is24Hour);
    }

    private void updateSecondsRow() {
        boolean on = settings.isShowSeconds();
        btnSeconds.setGlassSelected(on);
        btnSeconds.setText(on ? R.string.toggle_on : R.string.toggle_off);
    }

    private void updateBurnRow() {
        boolean on = settings.isAntiBurnIn();
        btnBurn.setGlassSelected(on);
        btnBurn.setText(on ? R.string.toggle_on : R.string.toggle_off);
    }

    private void updateBrightnessUi() {
        btnFollowBright.setGlassSelected(followSystemBrightness);
        btnFollowBright.setText(followSystemBrightness ? R.string.toggle_on : R.string.toggle_off);
        // 跟随时滑块不生效，直接禁用并压暗，避免误以为调了没用
        seekBright.setEnabled(!followSystemBrightness);
        seekBright.setAlpha(followSystemBrightness ? 0.35f : 1f);
        updateBrightnessValue();
    }

    private void updateBrightnessValue() {
        tvBrightValue.setAlpha(followSystemBrightness ? 0.5f : 1f);
        tvBrightValue.setText(followSystemBrightness
                ? getString(R.string.brightness_follow)
                : getString(R.string.value_percent,
                ClockSettings.BRIGHTNESS_MIN + seekBright.getProgress()));
    }

    /** 把亮度应用到本页窗口：拖动滑块时即时可见 */
    private void applyBrightness() {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.screenBrightness = followSystemBrightness
                ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                : Math.max(0.1f, Math.min(1f, settings.getBrightnessPercent() / 100f));
        getWindow().setAttributes(params);

        // setAttributes 会把宽度一并带过去，平板上再钉一次，防止被内容带宽
        if (panelWidthPx > 0) {
            getWindow().setLayout(panelWidthPx, WindowManager.LayoutParams.MATCH_PARENT);
        }
    }
}