package com.zapks.nass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/** Draws the document frame and lets the user drag its four corners. */
public class CropOverlayView extends View {

    private static final int NONE = -1;

    private final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handle = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF image = new RectF();
    private final RectF crop = new RectF();
    private int active = NONE;
    private float touchX;
    private float touchY;

    public CropOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dim.setColor(0x99000000);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(dp(2));
        border.setColor(0xFFFFFFFF);
        handle.setColor(0xFF8B8BF0);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    public void setImageBounds(RectF bounds) {
        image.set(bounds);
        if (crop.isEmpty()) {
            float inset = Math.min(bounds.width(), bounds.height()) * 0.07f;
            crop.set(bounds.left + inset, bounds.top + inset,
                    bounds.right - inset, bounds.bottom - inset);
        }
        invalidate();
    }

    public void reset() {
        crop.setEmpty();
        if (!image.isEmpty()) {
            float inset = Math.min(image.width(), image.height()) * 0.07f;
            crop.set(image.left + inset, image.top + inset,
                    image.right - inset, image.bottom - inset);
        }
        invalidate();
    }

    public RectF getCrop() {
        return new RectF(crop);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (image.isEmpty() || crop.isEmpty()) {
            return;
        }
        canvas.drawRect(0, 0, getWidth(), crop.top, dim);
        canvas.drawRect(0, crop.bottom, getWidth(), getHeight(), dim);
        canvas.drawRect(0, crop.top, crop.left, crop.bottom, dim);
        canvas.drawRect(crop.right, crop.top, getWidth(), crop.bottom, dim);
        canvas.drawRect(crop, border);
        float radius = dp(9);
        canvas.drawCircle(crop.left, crop.top, radius, handle);
        canvas.drawCircle(crop.right, crop.top, radius, handle);
        canvas.drawCircle(crop.left, crop.bottom, radius, handle);
        canvas.drawCircle(crop.right, crop.bottom, radius, handle);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (crop.isEmpty()) {
            return false;
        }
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                active = nearestCorner(x, y);
                touchX = x;
                touchY = y;
                return active != NONE;
            case MotionEvent.ACTION_MOVE:
                if (active == NONE) {
                    return false;
                }
                moveCorner(active, x - touchX, y - touchY);
                touchX = x;
                touchY = y;
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                active = NONE;
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                active = NONE;
                return true;
            default:
                return false;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private int nearestCorner(float x, float y) {
        float limit = dp(48);
        float[][] corners = {
                {crop.left, crop.top}, {crop.right, crop.top},
                {crop.left, crop.bottom}, {crop.right, crop.bottom}};
        int best = NONE;
        float bestDistance = limit;
        for (int i = 0; i < corners.length; i++) {
            float distance = (float) Math.hypot(corners[i][0] - x, corners[i][1] - y);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    private void moveCorner(int corner, float dx, float dy) {
        float min = dp(64);
        float left = crop.left;
        float top = crop.top;
        float right = crop.right;
        float bottom = crop.bottom;
        if (corner == 0) {
            left = clamp(left + dx, image.left, right - min);
            top = clamp(top + dy, image.top, bottom - min);
        } else if (corner == 1) {
            right = clamp(right + dx, left + min, image.right);
            top = clamp(top + dy, image.top, bottom - min);
        } else if (corner == 2) {
            left = clamp(left + dx, image.left, right - min);
            bottom = clamp(bottom + dy, top + min, image.bottom);
        } else {
            right = clamp(right + dx, left + min, image.right);
            bottom = clamp(bottom + dy, top + min, image.bottom);
        }
        crop.set(left, top, right, bottom);
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
