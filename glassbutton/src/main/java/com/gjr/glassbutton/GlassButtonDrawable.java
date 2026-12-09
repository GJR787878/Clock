package com.gjr.glassbutton;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * 玻璃拟态按钮背景 Drawable。
 *
 * 综合 iOS 26 Liquid Glass 与深色玻璃按钮设计，由以下几层叠加：
 *   1. 半透明填充（玻璃底色）
 *   2. 顶部高光渐变（玻璃顶面反光）
 *   3. 底部内阴影（玻璃厚度感）
 *   4. 顶部细亮线（玻璃边缘反光）
 *   5. 上亮下暗的渐变描边（玻璃边缘折射）
 *
 * 两套配色：
 *   - 默认（深色背景用）：通透深灰玻璃 + 白色描边 + 白色文字
 *   - 浅色背景用（{@link #setOnLight(boolean)} = true）：通透浅灰玻璃 + 深色描边 + 深色文字
 *
 * 背景是纯白时，深色玻璃（20% 黑）叠上去只有 #D2D2D2，白字对比度不足 1.5:1，因此必须切换浅色配色。
 */
public class GlassButtonDrawable extends Drawable {

    // ==================== 深色背景（夜间）配色 ====================
    private static final int D_FILL_NORMAL = 0x331C1C1E;    // 20% 深灰，高通透
    private static final int D_FILL_SELECTED = 0x591C1C1E;  // 35%
    private static final int D_FILL_PRESSED = 0x4C1C1C1E;   // 30%
    private static final int D_HIGHLIGHT_TOP = 0x4DFFFFFF;  // 30% 白
    private static final int D_SHADOW_BOTTOM = 0x40000000;  // 25% 黑
    private static final int D_TOP_GLINT = 0x66FFFFFF;      // 40% 白
    private static final int D_BORDER_TOP_NORMAL = 0x99FFFFFF;
    private static final int D_BORDER_BOTTOM_NORMAL = 0x40FFFFFF;
    private static final int D_BORDER_TOP_SELECTED = 0xFFFFFFFF;
    private static final int D_BORDER_BOTTOM_SELECTED = 0x80FFFFFF;

    // ==================== 浅色背景（日间）配色 ====================
    private static final int L_FILL_NORMAL = 0x12000000;    // 7% 黑，浅灰玻璃
    private static final int L_FILL_SELECTED = 0x26000000;  // 15%
    private static final int L_FILL_PRESSED = 0x1C000000;   // 11%
    private static final int L_HIGHLIGHT_TOP = 0x99FFFFFF;  // 60% 白，顶面反光
    private static final int L_SHADOW_BOTTOM = 0x14000000;  // 8% 黑
    private static final int L_TOP_GLINT = 0x40FFFFFF;
    private static final int L_BORDER_TOP_NORMAL = 0x33000000;
    private static final int L_BORDER_BOTTOM_NORMAL = 0x14000000;
    private static final int L_BORDER_TOP_SELECTED = 0xB3000000;
    private static final int L_BORDER_BOTTOM_SELECTED = 0x4D000000;

    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float mCornerRadiusPx;
    private final float mBorderWidthPx;
    private boolean mSelected = false;
    private boolean mPressed = false;
    private boolean mOnLight = false;

    public GlassButtonDrawable(float cornerRadiusPx, float borderWidthPx, boolean selected) {
        mCornerRadiusPx = cornerRadiusPx;
        mBorderWidthPx = borderWidthPx;
        mSelected = selected;
    }

    public void setGlassSelected(boolean selected) {
        if (mSelected != selected) {
            mSelected = selected;
            invalidateSelf();
        }
    }

    public boolean isGlassSelected() {
        return mSelected;
    }

    /**
     * 切换浅色背景配色。背景为白/浅色（日间模式）时必须置 true，否则文字与描边几乎不可见。
     */
    public void setOnLight(boolean onLight) {
        if (mOnLight != onLight) {
            mOnLight = onLight;
            invalidateSelf();
        }
    }

    public boolean isOnLight() {
        return mOnLight;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean pressed = false;
        if (state != null) {
            for (int s : state) {
                if (s == android.R.attr.state_pressed) {
                    pressed = true;
                    break;
                }
            }
        }
        if (mPressed != pressed) {
            mPressed = pressed;
            invalidateSelf();
            return true;
        }
        return false;
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) return;

        RectF rect = new RectF(b);
        Path clip = new Path();
        clip.addRoundRect(rect, mCornerRadiusPx, mCornerRadiusPx, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(clip);

        // 1. 半透明玻璃填充
        int fillColor;
        if (mPressed) {
            fillColor = mOnLight ? L_FILL_PRESSED : D_FILL_PRESSED;
        } else {
            fillColor = mSelected
                    ? (mOnLight ? L_FILL_SELECTED : D_FILL_SELECTED)
                    : (mOnLight ? L_FILL_NORMAL : D_FILL_NORMAL);
        }
        mFillPaint.setColor(fillColor);
        mFillPaint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(rect, mCornerRadiusPx, mCornerRadiusPx, mFillPaint);

        // 2. 顶部高光渐变（覆盖顶部 45%）
        float highlightBottom = b.top + b.height() * 0.45f;
        LinearGradient highlight = new LinearGradient(
                0, b.top, 0, highlightBottom,
                mOnLight ? L_HIGHLIGHT_TOP : D_HIGHLIGHT_TOP, 0x00FFFFFF, Shader.TileMode.CLAMP);
        mHighlightPaint.setShader(highlight);
        mHighlightPaint.setStyle(Paint.Style.FILL);
        canvas.drawRect(b.left, b.top, b.right, highlightBottom, mHighlightPaint);

        // 3. 底部内阴影（从 55% 处开始）
        float shadowTop = b.top + b.height() * 0.55f;
        LinearGradient shadow = new LinearGradient(
                0, shadowTop, 0, b.bottom,
                0x00000000, mOnLight ? L_SHADOW_BOTTOM : D_SHADOW_BOTTOM, Shader.TileMode.CLAMP);
        mShadowPaint.setShader(shadow);
        mShadowPaint.setStyle(Paint.Style.FILL);
        canvas.drawRect(b.left, shadowTop, b.right, b.bottom, mShadowPaint);

        // 4. 顶部细亮线（玻璃边缘反光，被圆角裁剪后自然呈弧线）
        mGlintPaint.setColor(mOnLight ? L_TOP_GLINT : D_TOP_GLINT);
        mGlintPaint.setStrokeWidth(1.5f);
        mGlintPaint.setStyle(Paint.Style.STROKE);
        float glintInset = mCornerRadiusPx * 0.25f;
        canvas.drawLine(b.left + glintInset, b.top + 1.5f,
                b.right - glintInset, b.top + 1.5f, mGlintPaint);

        canvas.restore();

        // 5. 渐变描边（上亮下暗；浅色背景改成上深下浅）
        int borderTop;
        int borderBottom;
        if (mOnLight) {
            borderTop = mSelected ? L_BORDER_TOP_SELECTED : L_BORDER_TOP_NORMAL;
            borderBottom = mSelected ? L_BORDER_BOTTOM_SELECTED : L_BORDER_BOTTOM_NORMAL;
        } else {
            borderTop = mSelected ? D_BORDER_TOP_SELECTED : D_BORDER_TOP_NORMAL;
            borderBottom = mSelected ? D_BORDER_BOTTOM_SELECTED : D_BORDER_BOTTOM_NORMAL;
        }
        LinearGradient borderGrad = new LinearGradient(
                0, b.top, 0, b.bottom,
                borderTop, borderBottom, Shader.TileMode.CLAMP);
        mBorderPaint.setShader(borderGrad);
        mBorderPaint.setStrokeWidth(mBorderWidthPx);
        mBorderPaint.setStyle(Paint.Style.STROKE);
        // 描边向内缩半个宽度，避免被边界裁剪
        RectF borderRect = new RectF(rect);
        float inset = mBorderWidthPx / 2f;
        borderRect.inset(inset, inset);
        float borderRadius = Math.max(0, mCornerRadiusPx - inset);
        canvas.drawRoundRect(borderRect, borderRadius, borderRadius, mBorderPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        // 玻璃效果由内部多层 alpha 控制，不支持外部统一 alpha
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        // 不支持
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
