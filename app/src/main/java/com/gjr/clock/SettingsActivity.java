package com.gjr.clock;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.TextViewCompat;

import com.gjr.glassbutton.GlassCapsuleButton;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * 设置页（右上角菜单图标进来的二级页）。
 * 全部选项即时写入 SharedPreferences，主界面 onResume 重读后整体应用。
 */
public class SettingsActivity extends AppCompatActivity {

    private ClockSettings settings;
    private ClockPalette palette;
    private long previewMillis;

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
    private GlassCapsuleButton btnSeconds;
    private GlassCapsuleButton btnBurn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        settings = new ClockSettings(this);
        palette = ClockPalette.of(settings.resolveNight());
        previewMillis = previewMillis();

        bindViews();
        applyPalette();
        loadConfig();
        wireListeners();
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
        secondaryTexts.add(findViewById(R.id.tvLabelBrightness));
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
        btnSeconds = findViewById(R.id.btnSeconds);
        btnBurn = findViewById(R.id.btnBurn);
        GlassCapsuleButton btnBack = findViewById(R.id.btnBack);

        capsules.add(btnThemeAuto);
        capsules.add(btnThemeDay);
        capsules.add(btnThemeNight);
        capsules.add(btnFormat24);
        capsules.add(btnFormat12);
        capsules.add(btnSeconds);
        capsules.add(btnBurn);
        capsules.add(btnBack);

        findViewById(R.id.root).setBackgroundColor(palette.background);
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

        seekBright.setMax(100);
        seekBright.setProgress(settings.getBrightnessPercent());

        updateThemeSelection();
        updateFormatSelection();
        updateSecondsRow();
        updateBurnRow();
        updateFontUi(settings.getFontSize());
        updateBrightnessUi(settings.getBrightnessPercent());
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

        seekBright.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                updateBrightnessUi(progress);
                applyBrightness(progress);
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                settings.setBrightnessPercent(bar.getProgress());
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

    private void updateFontUi(int maxSp) {
        tvFontValue.setText(getString(R.string.value_sp, maxSp));
        int minSp = Math.max(16, Math.round(maxSp * 0.55f));
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                tvPreview, minSp, maxSp, 1, TypedValue.COMPLEX_UNIT_SP);
    }

    private void updateBrightnessUi(int percent) {
        tvBrightValue.setText(percent <= 0
                ? getString(R.string.brightness_follow)
                : getString(R.string.value_percent, percent));
    }

    private void updatePreview() {
        TimeFormatter formatter = new TimeFormatter(settings.is24Hour(), false);
        tvPreview.setText(formatter.time(previewMillis));
    }

    private void applyBrightness(int percent) {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        if (percent <= 0) {
            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        } else {
            params.screenBrightness = Math.max(0.1f, Math.min(1f, percent / 100f));
        }
        getWindow().setAttributes(params);
    }

    private static long previewMillis() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        return calendar.getTimeInMillis();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 拖到一半直接退出的兜底
        settings.setFontSize(ClockSettings.FONT_MIN_SP + seekFont.getProgress());
        settings.setBrightnessPercent(seekBright.getProgress());
    }

    /** 只实现需要的回调，避免每处都写三个空方法 */
    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }
    }
}
