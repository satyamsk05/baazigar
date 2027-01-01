package com.baazigar.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;

/**
 * Playful game sticker-style TextView with crisp dark outline behind solid light fill.
 */
public class StickerTextView extends AppCompatTextView {

    private int outlineColor = Color.parseColor("#182032");
    private float outlineWidthPx = 8f;

    public StickerTextView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public StickerTextView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public StickerTextView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        outlineWidthPx = 3.5f * context.getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int savedColor = getCurrentTextColor();
        Paint p = getPaint();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(outlineWidthPx);
        setTextColor(outlineColor);
        super.onDraw(canvas);

        p.setStyle(Paint.Style.FILL);
        setTextColor(savedColor);
        super.onDraw(canvas);
    }
}
