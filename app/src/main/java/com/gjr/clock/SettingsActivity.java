package com.gjr.clock;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.gjr.glassbutton.GlassButtonDrawable;
import com.gjr.glassbutton.GlassCapsuleButton;
import com.gjr.glassbutton.GlassLiquidSurfaceDrawable;
import com.gjr.glassbutton.GlassRadioButton;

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
 *
 * 结构上用组件库的两样东西：
 *   1. 每个分组套一层圆角玻璃卡（{@link GlassButtonDrawable} 拉大圆角当底板）；
 *   2. 主题 / 时间格式这类「多选一」用 {@link RadioGroup} + {@link GlassRadioButton}，
 *      选中态由组件库画（加粗描边 + 强调色文字），不再手工维护选中样式。
 */
public class SettingsActivity extends AppCompatActivity {

    private ClockSettings settings;
    private ClockPalette palette;

    private final List<GlassCapsuleButton> capsules = new ArrayList<>();
    private final List<GlassRadioButton> radios = new ArrayList<>();
    private final List<View> cards = new ArrayList<>();

    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvBrightValue;
    private final List<TextView> secondaryTexts = new ArrayList<>();

    private SeekBar seekBright;

    private RadioGroup rgTheme;
    private RadioGroup rgFormat;

    private GlassRadioButton btnThemeAuto;
    private GlassRadioButton btnThemeDay;
    private GlassRadioButton btnThemeNight;
    private GlassRadioButton btnFormat24;
    private GlassRadioButton btnFormat12;

    private GlassCapsuleButton btnFollowBright;
    private GlassCapsuleButton btnSeconds;
    private GlassCapsuleButton btnBurn;

    /** 代码回填选中态时置位，避免 onCheckedChanged 再反过来触发写入与重建 */
    private boolean suppressGroupCallback;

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

        rgTheme = findViewById(R.id.rgTheme);
        rgFormat = findViewById(R.id.rgFormat);

        btnThemeAuto = findViewById(R.id.btnThemeAuto);
        btnThemeDay = findViewById(R.id.btnThemeDay);
        btnThemeNight = findViewById(R.id.btnThemeNight);
        btnFormat24 = findViewById(R.id.btnFormat24);
        btnFormat12 = findViewById(R.id.btnFormat12);
        btnFollowBright = findViewById(R.id.btnFollowBright);
        btnSeconds = findViewById(R.id.btnSeconds);
        btnBurn = findViewById(R.id.btnBurn);
        GlassCapsuleButton btnBack = findViewById(R.id.btnBack);

        radios.add(btnThemeAuto);
        radios.add(btnThemeDay);
        radios.add(btnThemeNight);
        radios.add(btnFormat24);
        radios.add(btnFormat12);

        capsules.add(btnFollowBright);
        capsules.add(btnSeconds);
        capsules.add(btnBurn);
        capsules.add(btnBack);

        cards.add(findViewById(R.id.cardAppearance));
        cards.add(findViewById(R.id.cardFormat));
        cards.add(findViewById(R.id.cardBrightness));
        cards.add(findViewById(R.id.cardDisplay));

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
        for (GlassRadioButton radio : radios) {
            radio.setGlassOnLight(palette.onLight);
        }

        // 分组卡片：拉大圆角的玻璃底，和胶囊同一套配色，只是更淡
        float density = getResources().getDisplayMetrics().density;
        for (View card : cards) {
            card.setBackground(createCardBackground(density));
            card.setPadding(dp(16), dp(16), dp(16), dp(16));
        }

        ColorStateList accent = ColorStateList.valueOf(palette.accent);
        seekBright.setProgressTintList(accent);
        seekBright.setThumbTintList(accent);
        seekBright.setProgressBackgroundTintList(ColorStateList.valueOf(palette.track));

        ClockTheme.applyWindow(this, palette);
    }

    /**
     * 分组卡片底板。
     *
     * 夜间走组件库的液态玻璃表面：渐变玻璃 + 顶部受光 + 底部内阴影 + 斜向亮边，
     * 比单层半透明填色更像一块真正的玻璃；日间仍用浅色胶囊底（液态玻璃那套亮边
     * 是按深色底设计的，白底上会看不见，所以不硬套）。
     */
    private android.graphics.drawable.Drawable createCardBackground(float density) {
        if (!palette.onLight) {
            GlassLiquidSurfaceDrawable surface = new GlassLiquidSurfaceDrawable(20f * density);
            surface.setGradientColors(0xE04A4A52, 0x882C2C30);
            surface.setTintColor(0x33FFFFFF);
            surface.setTranslucency(1f);
            surface.setAccentColor(palette.accent);
            // 卡片背后是纯色，采样模糊没有信息量，只会白白多一次离屏绘制
            surface.setLensEnabled(false);
            return surface;
        }
        GlassButtonDrawable background = new GlassButtonDrawable(20f * density, 1f * density, false);
        background.setOnLight(true);
        return background;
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
        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (suppressGroupCallback) {
                return;
            }
            if (checkedId == R.id.btnThemeAuto) {
                changeTheme(ClockSettings.THEME_AUTO);
            } else if (checkedId == R.id.btnThemeDay) {
                changeTheme(ClockSettings.THEME_DAY);
            } else if (checkedId == R.id.btnThemeNight) {
                changeTheme(ClockSettings.THEME_NIGHT);
            }
        });

        rgFormat.setOnCheckedChangeListener((group, checkedId) -> {
            if (suppressGroupCallback) {
                return;
            }
            if (checkedId == R.id.btnFormat24) {
                changeFormat(true);
            } else if (checkedId == R.id.btnFormat12) {
                changeFormat(false);
            }
        });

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
        suppressGroupCallback = true;
        rgTheme.check(mode == ClockSettings.THEME_NIGHT
                ? R.id.btnThemeNight
                : (mode == ClockSettings.THEME_DAY ? R.id.btnThemeDay : R.id.btnThemeAuto));
        suppressGroupCallback = false;
    }

    private void updateFormatSelection() {
        suppressGroupCallback = true;
        rgFormat.check(settings.is24Hour() ? R.id.btnFormat24 : R.id.btnFormat12);
        suppressGroupCallback = false;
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
