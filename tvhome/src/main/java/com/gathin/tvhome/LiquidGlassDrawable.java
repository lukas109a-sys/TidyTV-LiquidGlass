package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Apple iOS 26 / tvOS 26 Liquid Glass crystal material for app tiles:
 * translucent refractive glass body softly tinted by the app's colour, curved top specular sheen,
 * bottom caustic bounce, and anisotropic diagonal specular rim highlights.
 */
final class LiquidGlassDrawable extends Drawable {

    private final float density;
    private final int tintRgb;
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF boundsF = new RectF();
    private final RectF innerF = new RectF();

    LiquidGlassDrawable(float density, int accentArgb) {
        this.density = density;
        this.tintRgb = accentArgb & 0x00FFFFFF;
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(1.4f * density);
        innerRimPaint.setStyle(Paint.Style.STROKE);
        innerRimPaint.setStrokeWidth(0.8f * density);
        innerRimPaint.setColor(0x28FFFFFF);
    }

    @Override
    protected void onBoundsChange(@NonNull Rect b) {
        super.onBoundsChange(b);
        float w = b.width();
        float h = b.height();
        if (w <= 0 || h <= 0) return;

        // Clear refractive glass fill: bright top refraction -> transparent crystal middle -> soft bottom caustic
        bodyPaint.setShader(new LinearGradient(
                0, 0, w * 0.35f, h,
                new int[]{0x42FFFFFF, 0x1AFFFFFF, 0x26FFFFFF},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP));

        // Adaptive subtle color wash from app icon (keeps Liquid Glass luminous and wallpaper-transparent)
        tintPaint.setShader(new LinearGradient(
                0, 0, w, h,
                new int[]{(0x26 << 24) | tintRgb, (0x14 << 24) | tintRgb, (0x2A << 24) | tintRgb},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));

        // Top curved lens specular highlight
        sheenPaint.setShader(new LinearGradient(
                0, 0, 0, h * 0.48f,
                0x52FFFFFF, 0x00FFFFFF,
                Shader.TileMode.CLAMP));

        // Anisotropic diagonal specular edge (signature iOS 26 Liquid Glass rim: bright TL & BR, delicate sides)
        rimPaint.setShader(new LinearGradient(
                0, 0, w, h,
                new int[]{0xEBFFFFFF, 0x40FFFFFF, 0x33FFFFFF, 0xCCFFFFFF},
                new float[]{0f, 0.32f, 0.68f, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        float r = AppAdapter.cornerRadius(b.width(), density);
        float strokeInset = 0.8f * density;
        boundsF.set(b.left + strokeInset, b.top + strokeInset, b.right - strokeInset, b.bottom - strokeInset);

        // Translucent crystal body + subtle adaptive tint
        canvas.drawRoundRect(boundsF, r, r, tintPaint);
        canvas.drawRoundRect(boundsF, r, r, bodyPaint);

        // Top lens specular crescent
        canvas.save();
        canvas.clipRect(boundsF.left, boundsF.top, boundsF.right, boundsF.top + boundsF.height() * 0.46f);
        canvas.drawRoundRect(boundsF, r, r, sheenPaint);
        canvas.restore();

        // Inner thickness hairline + outer anisotropic specular rim
        innerF.set(boundsF.left + 1.4f * density, boundsF.top + 1.4f * density,
                boundsF.right - 1.4f * density, boundsF.bottom - 1.4f * density);
        canvas.drawRoundRect(innerF, Math.max(0f, r - 1.4f * density), Math.max(0f, r - 1.4f * density), innerRimPaint);
        canvas.drawRoundRect(boundsF, r, r, rimPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        bodyPaint.setAlpha(alpha);
        tintPaint.setAlpha(alpha);
        sheenPaint.setAlpha(alpha);
        rimPaint.setAlpha(alpha);
        innerRimPaint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        bodyPaint.setColorFilter(colorFilter);
        tintPaint.setColorFilter(colorFilter);
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
