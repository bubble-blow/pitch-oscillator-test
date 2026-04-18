package com.example.pianovisualizer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * 88键钢琴绘制：白键为底层，黑键叠在上层。
 * 视觉统一为黑底白边，通过亮度叠加表现高亮。
 */
public class PianoKeyboardView extends View {

    private static final int TOTAL_KEYS = 88;
    private static final int TOTAL_WHITE_KEYS = 52;
    private static final float BLACK_KEY_HEIGHT_RATIO = 0.62f;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<KeyRect> whiteKeys = new ArrayList<KeyRect>();
    private final List<KeyRect> blackKeys = new ArrayList<KeyRect>();
    private final double[] brightness = new double[TOTAL_KEYS];

    public PianoKeyboardView(Context context) {
        super(context);
        init();
    }

    public PianoKeyboardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PianoKeyboardView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setClickable(false);
        setFocusable(false);

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.BLACK);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1.2f));
        borderPaint.setColor(Color.WHITE);

        glowPaint.setStyle(Paint.Style.FILL);
        glowPaint.setColor(Color.WHITE);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(dp(12f));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWhiteKey = (int) dp(42f);
        int desiredWidth = desiredWhiteKey * TOTAL_WHITE_KEYS;

        int measuredWidth = resolveSize(desiredWidth, widthMeasureSpec);
        int measuredHeight = resolveSize((int) dp(300f), heightMeasureSpec);
        setMeasuredDimension(measuredWidth, measuredHeight);

        rebuildKeyGeometry(measuredWidth, measuredHeight);
    }

    private void rebuildKeyGeometry(int width, int height) {
        whiteKeys.clear();
        blackKeys.clear();

        float whiteKeyWidth = width / (float) TOTAL_WHITE_KEYS;
        float blackKeyWidth = whiteKeyWidth * 0.62f;
        float blackKeyHeight = height * BLACK_KEY_HEIGHT_RATIO;

        int midi = 21; // A0
        float x = 0f;
        int whiteIndex = 0;

        while (midi <= 108) {
            int semitone = midi % 12;
            boolean isBlack = isBlackSemitone(semitone);
            if (!isBlack) {
                KeyRect rect = new KeyRect(midi - 21, midi, x, 0f, x + whiteKeyWidth, height);
                whiteKeys.add(rect);
                x += whiteKeyWidth;
                whiteIndex++;
            } else {
                float centerX = whiteIndex * whiteKeyWidth;
                float left = centerX - blackKeyWidth / 2f;
                float right = centerX + blackKeyWidth / 2f;
                KeyRect rect = new KeyRect(midi - 21, midi, left, 0f, right, blackKeyHeight);
                blackKeys.add(rect);
            }
            midi++;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        for (KeyRect key : whiteKeys) {
            drawKey(canvas, key, true);
        }
        for (KeyRect key : blackKeys) {
            drawKey(canvas, key, false);
        }
    }

    private void drawKey(Canvas canvas, KeyRect key, boolean isWhiteKey) {
        canvas.drawRect(key.left, key.top, key.right, key.bottom, fillPaint);

        double b = clamp(brightness[key.index], 0.0, 1.0);
        int alpha = (int) (b * 200);
        if (alpha > 0) {
            glowPaint.setAlpha(alpha);
            canvas.drawRect(key.left, key.top, key.right, key.bottom, glowPaint);
        }

        canvas.drawRect(key.left, key.top, key.right, key.bottom, borderPaint);
        if (isWhiteKey) {
            String name = getMiddleCOctaveWhiteName(key.midi);
            if (name != null) {
                float y = key.bottom - dp(8f);
                canvas.drawText(name, (key.left + key.right) / 2f, y, textPaint);
            }
        }
    }

    public void setBrightness(double[] values) {
        if (values == null) {
            return;
        }
        int count = Math.min(values.length, brightness.length);
        for (int i = 0; i < count; i++) {
            brightness[i] = clamp(values[i], 0.0, 1.0);
        }
        for (int i = count; i < brightness.length; i++) {
            brightness[i] = 0.0;
        }
        postInvalidateOnAnimation();
    }

    private static String getMiddleCOctaveWhiteName(int midi) {
        if (midi < 60 || midi > 71) {
            return null;
        }
        switch (midi % 12) {
            case 0: return "C";
            case 2: return "D";
            case 4: return "E";
            case 5: return "F";
            case 7: return "G";
            case 9: return "A";
            case 11: return "B";
            default: return null;
        }
    }

    private static boolean isBlackSemitone(int semitone) {
        return semitone == 1 || semitone == 3 || semitone == 6 || semitone == 8 || semitone == 10;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static class KeyRect {
        final int index;
        final int midi;
        final float left;
        final float top;
        final float right;
        final float bottom;

        KeyRect(int index, int midi, float left, float top, float right, float bottom) {
            this.index = index;
            this.midi = midi;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    }
}
