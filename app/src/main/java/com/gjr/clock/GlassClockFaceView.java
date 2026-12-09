package com.gjr.clock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;

/**
 * 指针表盘。
 *
 * 刻度端点与圆心在 onSizeChanged 里算一次并缓存，onDraw 里不再做三角函数
 * （这个 App 是 24 小时常亮运行，每秒重绘一次，能省则省）。
 */
public class GlassClockFaceView extends View {

    private static final int TICK_COUNT = 12;

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hourPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minutePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint secondPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float density;
    private final Calendar calendar = Calendar.getInstance();

    private final float[] tickStartX = new float[TICK_COUNT];
    private final float[] tickStartY = new float[TICK_COUNT];
    private final float[] tickEndX = new float[TICK_COUNT];
    private final float[] tickEndY = new float[TICK_COUNT];

    private float centerX;
    private float centerY;
    private float radius;
    private boolean showSeconds = true;

    public GlassClockFaceView(Context context) {
        this(context, null);
    }

    public GlassClockFaceView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GlassClockFaceView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        initPaints();
    }

    private void initPaints() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2f * density);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);

        hourPaint.setStyle(Paint.Style.STROKE);
        hourPaint.setStrokeCap(Paint.Cap.ROUND);
        hourPaint.setStrokeWidth(5f * density);

        minutePaint.setStyle(Paint.Style.STROKE);
        minutePaint.setStrokeCap(Paint.Cap.ROUND);
        minutePaint.setStrokeWidth(3f * density);

        secondPaint.setStyle(Paint.Style.STROKE);
        secondPaint.setStrokeCap(Paint.Cap.ROUND);
        secondPaint.setStrokeWidth(1.5f * density);

        dotPaint.setStyle(Paint.Style.FILL);
    }

    public void setPalette(ClockPalette palette) {
        ringPaint.setColor(palette.dialRing);
        tickPaint.setColor(palette.dialTick);
        hourPaint.setColor(palette.dialHour);
        minutePaint.setColor(palette.dialMinute);
        secondPaint.setColor(palette.accent);
        dotPaint.setColor(palette.accent);
        invalidate();
    }

    public void setShowSeconds(boolean show) {
        if (showSeconds != show) {
            showSeconds = show;
            invalidate();
        }
    }

    /** 更新时间并重绘（每次整秒调用一次） */
    public void setTime(long millis) {
        calendar.setTimeInMillis(millis);
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float availW = w - getPaddingLeft() - getPaddingRight();
        float availH = h - getPaddingTop() - getPaddingBottom();
        centerX = getPaddingLeft() + availW / 2f;
        centerY = getPaddingTop() + availH / 2f;
        radius = Math.min(availW, availH) / 2f - 10f * density;
        if (radius < 0f) {
            radius = 0f;
        }

        for (int i = 0; i < TICK_COUNT; i++) {
            double rad = Math.toRadians(i * 30 - 90);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            boolean major = (i % 3 == 0);
            float inner = radius * (major ? 0.78f : 0.88f);
            float outer = radius * 0.94f;
            tickStartX[i] = centerX + cos * inner;
            tickStartY[i] = centerY + sin * inner;
            tickEndX[i] = centerX + cos * outer;
            tickEndY[i] = centerY + sin * outer;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (radius < 8f * density) {
            return;
        }

        canvas.drawCircle(centerX, centerY, radius, ringPaint);

        tickPaint.setStrokeWidth((radius > 140f * density ? 2.5f : 2f) * density);
        for (int i = 0; i < TICK_COUNT; i++) {
            canvas.drawLine(tickStartX[i], tickStartY[i], tickEndX[i], tickEndY[i], tickPaint);
        }

        int hour = calendar.get(Calendar.HOUR);       // 0~11
        int minute = calendar.get(Calendar.MINUTE);
        int second = calendar.get(Calendar.SECOND);

        float hourAngle = (hour + minute / 60f + second / 3600f) * 30f;
        float minuteAngle = (minute + second / 60f) * 6f;
        float secondAngle = second * 6f;

        drawHand(canvas, hourAngle, radius * 0.50f, hourPaint);
        drawHand(canvas, minuteAngle, radius * 0.70f, minutePaint);
        if (showSeconds) {
            drawHand(canvas, secondAngle, radius * 0.80f, secondPaint);
        }

        canvas.drawCircle(centerX, centerY, 4f * density, dotPaint);
    }

    private void drawHand(Canvas canvas, float angle, float length, Paint paint) {
        double rad = Math.toRadians(angle - 90);
        float x = centerX + (float) (Math.cos(rad) * length);
        float y = centerY + (float) (Math.sin(rad) * length);
        canvas.drawLine(centerX, centerY, x, y, paint);
    }
}
