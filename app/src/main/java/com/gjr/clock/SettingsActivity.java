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
 * 全部选项即时写入 SharedPreferences，主界面 onResume 重读后整体应用。
 */
public class SettingsActivity extends AppCompatActivity {

    private ClockSettings settings;
    private ClockPalette palette;

    private final List<GlassCapsuleButton> capsules = new ArrayList<>();

    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvPreview;
    private TextView tvFontValue;
    private TextView tvBrightValue;
    private final List<TextView> secondaryTexts = new ArrayList<>();

    private SeekBar seekFont;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureWindow();

        settings = new ClockSettings(this);
        palette = ClockPalette.of(settings.resolveNight());

        setContentView(R.layout.activity_settings);

        bindViews();
        applyPalette();
        loadConfig();
        wireListeners();

        // 进页面就把窗口亮度对齐到当前设置，否则从主界面（可能是自定义 40%）跳进来会突然变亮
        applyBrightness();
    }

    /**
     * 平板把本页变成右侧滑入面板：宽度固定不超过 400dp、高满屏、后面压暗。
     * 这些都是窗口级属性，必须先于 setContentView 设置才生效。
     */
    private void configureWindow() {
        if (!getResources().getBoolean(R.bool.is_tablet)) {
            return;
        }
        Window window = getWindow();
        window.setGravity(Gravity.END);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

        int panelWidth = Math.min(
                Math.round(getResources().getDisplayMetrics().widthPixels * 0.42f), dp(400));

        WindowManager.LayoutParams params = window.getAttributes();
        params.width = panelWidth;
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
        tvPreview = findViewById(R.id.tvPreview);
        tvFontValue = findViewById(R.id.tvFontValue);
        tvBrightValue = findViewById(R.id.tvBrightValue);

        secondaryTexts.add(tvSubtitle);
        secondaryTexts.add(findViewById(R.id.tvLabelTheme));
        secondaryTexts.add(findViewById(R.id.tvLabelFormat));
        secondaryTexts.add(findViewById(R.id.tvLabelPreview));
        secondaryTexts.add(findViewById(R.id.tvLabelFont));
        secondaryTexts.add(findViewById(R.id.tvLabelBrightnessFollow));
        secondaryTexts.add(findViewById(R.id.tvLabelBrightnessCustom));
        secondaryTexts.add(findViewById(R.id.tvLabelSeconds));
        secondaryTexts.add(findViewById(R.id.tvLabelBurn));
        secondaryTexts.add(tvFontValue);
        secondaryTexts.add(tvBrightValue);

        seekFont = findViewById(R.id.seekFont);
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

        // 预览字号同样按「压窄不缩字号」的规则渲染，否则设置页看到的和主界面不一致
        tvPreview.addOnLayoutChangeListener(
                (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                        TimeTextFitter.applyScale(tvPreview));
    }

    /** 页面内所有颜色都跟着当前主题走（夜间纯黑底，与主界面一致） */
    private void applyPalette() {
        tvTitle.setTextColor(palette.textPrimary);
        tvPreview.setTextColor(palette.textPrimary);
        for (TextView tv : secondaryTexts) {
            tv.setTextColor(palette.textSecondary);
        }

        for (GlassCapsuleButton button : capsules) {
            button.setGlassOnLight(palette.onLight);
        }

        ColorStateList accent = ColorStateList.valueOf(palette.accent);
        ColorStateList track = ColorStateList.valueOf(palette.track);
        for (SeekBar bar : new SeekBar[]{seekFont, seekBright}) {
            bar.setProgressTintList(accent);
            bar.setThumbTintList(accent);
            bar.setProgressBackgroundTintList(track);
        }

        ClockTheme.applyWindow(this, palette);
    }

    private void loadConfig() {
        seekFont.setMax(ClockSettings.FONT_MAX_SP - ClockSettings.FONT_MIN_SP);
        seekFont.setProgress(settings.getFontSize() - ClockSettings.FONT_MIN_SP);

        followSystemBrightness = settings.isFollowSystemBrightness();
        seekBright.setMax(ClockSettings.BRIGHTNESS_MAX - ClockSettings.BRIGHTNESS_MIN);
        seekBright.setProgress(settings.getBrightnessPercent() - ClockSettings.BRIGHTNESS_MIN);

        updateThemeSelection();
        updateFormatSelection();
        updateSecondsRow();
        updateBurnRow();
        updateFontUi(settings.getFontSize());
        updateBrightnessUi();
        updatePreview();
    }

    private void wireListeners() {
        btnThemeAuto.setOnClickListener(v -> changeTheme(ClockSettings.THEME_AUTO));
        btnThemeDay.setOnClickListener(v -> changeTheme(ClockSettings.THEME_DAY));
        btnThemeNight.setOnClickListener(v -> changeTheme(ClockSettings.THEME_NIGHT));

        btnFormat24.setOnClickListener(v -> changeFormat(true));
        btnFormat12.setOnClickListener(v -> changeFormat(false));

        seekFont.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                updateFontUi(ClockSettings.FONT_MIN_SP + progress);
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                settings.setFontSize(ClockSettings.FONT_MIN_SP + bar.getProgress());
            }
        });

        btnFollowBright.setOnClickListener(v -> {
            followSystemBrightness = !followSystemBrightness;
            settings.setFollowSystemBrightness(followSystemBrightness);
            updateBrightnessUi();
            // 开关一动就改窗口亮度，不用等退出设置页
            applyBrightness();
        });

        seekBright.setOnSeekBarChangeListener(new SimpleSeekListener() {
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
        updatePreview();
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

    private void updateFontUi(int sizeSp) {
        tvFontValue.setText(getString(R.string.value_sp, sizeSp));
        TimeTextFitter.apply(tvPreview, sizeSp);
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

    private void updatePreview() {
        // 固定用最宽的一行做预览：秒数最多、字宽最大，能反映最拥挤的情况
        tvPreview.setText("23:59:59");
        TimeTextFitter.applyScale(tvPreview);
    }

    /** 把亮度应用到本页窗口：拖动滑块时即时可见 */
    private void applyBrightness() {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.screenBrightness = followSystemBrightness
                ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                : Math.max(0.1f, Math.min(1f,
                settings.getBrightnessPercent() / 100f));
        getWindow().setAttributes(params);
    }


    @Override
    protected void onPause() {
        super.onPause();
        // 字号是松手才写的，拖到一半直接退出的兜底；亮度已经在拖动时实时写入
        settings.setFontSize(ClockSettings.FONT_MIN_SP + seekFont.getProgress());
    }

    /** 只实现需要的回调，避免每处都写三个空方法 */
    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }
}