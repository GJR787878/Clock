package com.gjr.glassbutton;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.Button;

/**
 * 玻璃拟态胶囊按钮。
 *
 * 视觉效果（参考 iOS 26 Liquid Glass / 深色玻璃按钮）：
 *   - 半透明填充 + 顶部白色高光渐变 + 底部内阴影 + 上亮下暗渐变描边
 *   - 默认态：通透玻璃底、细描边、白色文字
 *   - 选中态（glassSelected=true）：填充加深、描边加粗加亮、蓝色文字（0xFF0A84FF）
 *   - 按压态：填充轻微提亮
 *
 * 浅色背景（日间模式）：
 *   - 调用 {@link #setGlassOnLight(boolean)} 传 true，会切换到浅灰玻璃 + 深色描边 + 深色文字
 *   - 纯白背景上直接用深色玻璃 + 白字，对比度只有 1.2~1.5:1，几乎不可见
 *
 * 用法一（XML）：
 *   <com.gjr.glassbutton.GlassCapsuleButton
 *       android:layout_width="match_parent"
 *       android:layout_height="wrap_content"
 *       android:text="按钮"
 *       app:glassSelected="false"
 *       app:glassCornerRadius="28dp" />
 *
 * 用法二（纯代码）：
 *   GlassCapsuleButton btn = new GlassCapsuleButton(context);
 *   btn.setText("按钮");
 *   btn.setGlassSelected(true);
 */
public class GlassCapsuleButton extends Button {

    private boolean mGlassSelected = false;
    private boolean mOnLight = false;
    private float mCornerRadiusDp = 28f;
    private float mTextSizeSp = 14f;
    private int mPaddingH = 24;
    private int mPaddingV = 14;
    private GlassButtonDrawable mGlassDrawable;

    public GlassCapsuleButton(Context context) {
        this(context, null);
    }

    public GlassCapsuleButton(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GlassCapsuleButton(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.GlassCapsuleButton);
            mGlassSelected = a.getBoolean(R.styleable.GlassCapsuleButton_glassSelected, false);
            float density = context.getResources().getDisplayMetrics().density;
            mCornerRadiusDp = a.getDimension(R.styleable.GlassCapsuleButton_glassCornerRadius,
                    Math.round(28f * density)) / density;
            a.recycle();
        }
        init();
    }

    private void init() {
        setAllCaps(false);
        setTextSize(mTextSizeSp);
        float density = getResources().getDisplayMetrics().density;
        setPadding(Math.round(mPaddingH * density), Math.round(mPaddingV * density),
                Math.round(mPaddingH * density), Math.round(mPaddingV * density));
        applyGlassBackground();
    }

    private void applyGlassBackground() {
        float density = getResources().getDisplayMetrics().density;
        float cornerPx = mCornerRadiusDp * density;
        float borderPx = (mGlassSelected ? 2f : 1f) * density;
        mGlassDrawable = new GlassButtonDrawable(cornerPx, borderPx, mGlassSelected);
        mGlassDrawable.setOnLight(mOnLight);
        setBackground(mGlassDrawable);
        setTextColor(textColorForState());
    }

    private int textColorForState() {
        if (mOnLight) {
            return mGlassSelected ? GlassButtonStyle.getAccentColorOnLight()
                    : GlassButtonStyle.COLOR_ON_LIGHT_TEXT;
        }
        return mGlassSelected ? GlassButtonStyle.getAccentColor() : GlassButtonStyle.COLOR_WHITE;
    }

    /**
     * 切换玻璃选中态：选中 = 蓝色文字 + 加粗加亮描边 + 加深填充。
     */
    public void setGlassSelected(boolean selected) {
        if (mGlassSelected != selected) {
            mGlassSelected = selected;
            applyGlassBackground();
        }
    }

    public boolean isGlassSelected() {
        return mGlassSelected;
    }

    /**
     * 适配浅色（日间）背景。必须在背景为白/浅色时置 true，否则文字与描边不可见。
     */
    public void setGlassOnLight(boolean onLight) {
        if (mOnLight != onLight) {
            mOnLight = onLight;
            applyGlassBackground();
        }
    }

    public boolean isGlassOnLight() {
        return mOnLight;
    }

    /**
     * 设置圆角半径（dp）。
     */
    public void setGlassCornerRadius(float cornerRadiusDp) {
        mCornerRadiusDp = cornerRadiusDp;
        applyGlassBackground();
    }

    public float getGlassCornerRadius() {
        return mCornerRadiusDp;
    }

    /** 设置文字大小（sp）。 */
    public void setGlassTextSize(float textSizeSp) {
        mTextSizeSp = textSizeSp;
        setTextSize(mTextSizeSp);
    }

    public float getGlassTextSize() {
        return mTextSizeSp;
    }

    /** 设置内边距（dp）。 */
    public void setGlassPadding(int horizontalDp, int verticalDp) {
        mPaddingH = horizontalDp;
        mPaddingV = verticalDp;
        float density = getResources().getDisplayMetrics().density;
        setPadding(Math.round(mPaddingH * density), Math.round(mPaddingV * density),
                Math.round(mPaddingH * density), Math.round(mPaddingV * density));
    }
}
