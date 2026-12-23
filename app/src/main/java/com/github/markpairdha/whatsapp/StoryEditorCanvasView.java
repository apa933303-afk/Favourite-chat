package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

public class StoryEditorCanvasView extends View {

    public static class OverlayItem {
        public String text;
        public float x, y;
        public int color;
        public int bgColor;
        public Typeface typeface;
        public float textSize;

        public OverlayItem(String text, float x, float y, int color, int bgColor, Typeface tf, float size) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.color = color;
            this.bgColor = bgColor;
            this.typeface = tf;
            this.textSize = size;
        }
    }

    private static class StrokePath {
        Path path;
        int color;
        float width;
        StrokePath(Path p, int c, float w) { path = p; color = c; width = w; }
    }

    private Bitmap baseBitmap;
    private String activeEffect = "Normal";
    private boolean isDrawingMode = false;
    private int brushColor = 0xFFFFC107;
    private float brushWidth = 14f;

    private final ArrayList<StrokePath> strokes = new ArrayList<>();
    private Path currentPath;

    private final ArrayList<OverlayItem> overlays = new ArrayList<>();
    private OverlayItem draggedItem = null;

    private final Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint drawPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public StoryEditorCanvasView(Context context) {
        super(context);
        drawPaint.setStyle(Paint.Style.STROKE);
        drawPaint.setStrokeCap(Paint.Cap.ROUND);
        drawPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setImageBitmap(Bitmap bmp) {
        this.baseBitmap = bmp;
        invalidate();
    }

    public void setEffect(String effectName) {
        this.activeEffect = effectName;
        invalidate();
    }

    public void setDrawingMode(boolean enabled, int color, float width) {
        this.isDrawingMode = enabled;
        this.brushColor = color;
        this.brushWidth = width;
    }

    public void undoLastStroke() {
        if (!strokes.isEmpty()) {
            strokes.remove(strokes.size() - 1);
            invalidate();
        }
    }

    public void addOverlayText(String text, int color, int bgColor, Typeface tf, float sizeSp) {
        float cx = getWidth() > 0 ? getWidth() / 2f : 400f;
        float cy = (getHeight() > 0 ? getHeight() * 0.28f : 320f) + (overlays.size() * 115f);
        overlays.add(new OverlayItem(text, cx, cy, color, bgColor, tf, sizeSp));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.BLACK);

        int w = getWidth();
        int h = getHeight();

        // 1. Draw Base Photo with Instagram-Style Restyle Filter
        if (baseBitmap != null) {
            imgPaint.reset();
            imgPaint.setAntiAlias(true);
            ColorMatrix cm = new ColorMatrix();

            if (activeEffect.contains("Noir") || activeEffect.contains("Blurry")) {
                cm.setSaturation(0f);
                imgPaint.setColorFilter(new ColorMatrixColorFilter(cm));
            } else if (activeEffect.contains("Super HD")) {
                cm.setSaturation(1.45f);
                imgPaint.setColorFilter(new ColorMatrixColorFilter(cm));
            } else if (activeEffect.contains("Sketch")) {
                cm.setSaturation(0.2f);
                imgPaint.setColorFilter(new ColorMatrixColorFilter(cm));
            }

            float scale = Math.min((float) w / baseBitmap.getWidth(), (float) h / baseBitmap.getHeight());
            float dw = baseBitmap.getWidth() * scale;
            float dh = baseBitmap.getHeight() * scale;
            float left = (w - dw) / 2f;
            float top = (h - dh) / 2f;
            RectF dst = new RectF(left, top, left + dw, top + dh);
            canvas.drawBitmap(baseBitmap, null, dst, imgPaint);

            // Glow / Aura / Rim Light Overlays
            if (activeEffect.contains("Flame")) {
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                glow.setStyle(Paint.Style.STROKE);
                glow.setStrokeWidth(26f);
                glow.setColor(0xCCFF5722);
                canvas.drawRect(dst, glow);
            } else if (activeEffect.contains("Outline") || activeEffect.contains("Sparkle")) {
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                glow.setStyle(Paint.Style.STROKE);
                glow.setStrokeWidth(22f);
                glow.setColor(0xCCFFC107);
                canvas.drawRect(dst, glow);
            } else if (activeEffect.contains("Lofi")) {
                canvas.drawColor(0x33E91E63);
            } else if (activeEffect.contains("Rim")) {
                canvas.drawColor(0x2AFF9800);
            }
        }

        // 2. Draw Freehand Brush & Neon Strokes
        for (StrokePath sp : strokes) {
            drawPaint.setColor(sp.color);
            drawPaint.setStrokeWidth(sp.width);
            canvas.drawPath(sp.path, drawPaint);
        }

        // 3. Draw Draggable Text & Sticker Pills
        for (OverlayItem item : overlays) {
            textPaint.setTypeface(item.typeface != null ? item.typeface : Typeface.DEFAULT_BOLD);
            textPaint.setTextSize(item.textSize);
            textPaint.setTextAlign(Paint.Align.CENTER);

            float tw = textPaint.measureText(item.text);
            float th = item.textSize;

            if (item.bgColor != Color.TRANSPARENT) {
                pillPaint.setColor(item.bgColor);
                RectF r = new RectF(item.x - tw / 2f - 28, item.y - th - 8, item.x + tw / 2f + 28, item.y + 22);
                canvas.drawRoundRect(r, 26f, 26f, pillPaint);
            }

            textPaint.setColor(item.color);
            canvas.drawText(item.text, item.x, item.y, textPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        if (isDrawingMode) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                currentPath = new Path();
                currentPath.moveTo(x, y);
                strokes.add(new StrokePath(currentPath, brushColor, brushWidth));
            } else if (event.getAction() == MotionEvent.ACTION_MOVE && currentPath != null) {
                currentPath.lineTo(x, y);
            }
            invalidate();
            return true;
        }

        // Drag Text / Stickers freely anywhere on photo
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            for (int i = overlays.size() - 1; i >= 0; i--) {
                OverlayItem it = overlays.get(i);
                if (Math.abs(x - it.x) < 180 && Math.abs(y - it.y) < 100) {
                    draggedItem = it;
                    break;
                }
            }
        } else if (event.getAction() == MotionEvent.ACTION_MOVE && draggedItem != null) {
            draggedItem.x = x;
            draggedItem.y = y;
            invalidate();
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            draggedItem = null;
        }
        return true;
    }

    public Bitmap exportFinalBitmap() {
        Bitmap out = Bitmap.createBitmap(Math.max(1, getWidth()), Math.max(1, getHeight()), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        draw(c);
        return out;
    }
}
