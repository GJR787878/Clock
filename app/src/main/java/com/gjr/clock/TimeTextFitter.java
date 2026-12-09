package com.gjr.clock;

import android.text.TextPaint;
import android.util.TypedValue;
import android.widget.TextView;

/**
 * 时间文本的「按用户字号渲染 + 宽度放不下时压窄」。
 *
 * 为什么不用 TextViewCompat 的 autosize：
 * autosize 是等比缩小，上限被容器宽度卡死。手机竖屏可用宽约 312dp，
 * "23:59:59" 约 3.86em，等比缩放下最大只能到 80sp 左右——
 * 滑块从 80 拖到 120 完全没反应，用户感知为「字号到 75 就不动了」。
 *
 * 这里改成：字号严格按用户设定渲染（字高真实变大），宽度不够时只用
 * setTextScaleX 做横向压缩（字宽变窄），因此 24~120sp 全程都有效果。
 */
final class TimeTextFitter {

    /** 与当前值差异小于这个量就不再改，避免 requestLayout 与布局回调互相触发 */
    private static final float EPSILON = 0.003f;

    private TimeTextFitter() {
    }

    /** 设置字号并立即适配宽度 */
    static void apply(TextView view, float sizeSp) {
        if (view == null) {
            return;
        }
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        applyScale(view);
    }

    /**
     * 按当前字号与文本重算横向压缩比。文本变了（秒数增减）、视图宽变了（旋转/换布局）、
     * 字号变了都要调一次。
     */
    static void applyScale(TextView view) {
        if (view == null) {
            return;
        }
        int available = view.getWidth() - view.getPaddingLeft() - view.getPaddingRight();
        CharSequence text = view.getText();
        if (available <= 0 || text == null || text.length() == 0) {
            setScale(view, 1f);
            return;
        }

        // 用副本量未压缩时的宽度：直接改 view 的 paint 会把「当前压缩比」读成 1，
        // 后续比较永远成立 → 每次布局都 requestLayout，形成死循环
        TextPaint measurePaint = new TextPaint(view.getPaint());
        measurePaint.setTextScaleX(1f);
        float naturalWidth = measurePaint.measureText(text, 0, text.length());

        float scale = naturalWidth > available ? available / naturalWidth : 1f;
        setScale(view, scale);
    }

    private static void setScale(TextView view, float scale) {
        if (Math.abs(view.getTextScaleX() - scale) < EPSILON) {
            return;
        }
        view.setTextScaleX(scale);
    }
}