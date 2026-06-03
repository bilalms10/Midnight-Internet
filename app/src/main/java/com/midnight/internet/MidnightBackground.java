package com.midnight.internet;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.widget.FrameLayout;

public class MidnightBackground extends FrameLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] xs = new float[90];
    private final float[] ys = new float[90];
    private final float[] speeds = new float[90];

    public MidnightBackground(Context context) {
        this(context, null);
    }

    public MidnightBackground(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        for (int i = 0; i < xs.length; i++) {
            xs[i] = (float) Math.random();
            ys[i] = (float) Math.random();
            speeds[i] = 0.35f + (float) Math.random() * 1.1f;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        paint.setShader(new LinearGradient(0, 0, width, height,
                new int[]{0xff05050a, 0xff111827, 0xff05050a},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, paint);
        paint.setShader(null);

        paint.setColor(0x2272f6ff);
        for (int y = 0; y < height; y += 52) {
            canvas.drawLine(0, y, width, y, paint);
        }

        for (int i = 0; i < xs.length; i++) {
            ys[i] += speeds[i] / Math.max(1, height);
            if (ys[i] > 1.05f) {
                ys[i] = -0.02f;
                xs[i] = (float) Math.random();
            }
            paint.setColor(i % 2 == 0 ? 0x9972f6ff : 0x99ff5caf);
            canvas.drawCircle(xs[i] * width, ys[i] * height, 2.5f + (i % 3), paint);
        }
        postInvalidateDelayed(32);
    }
}
