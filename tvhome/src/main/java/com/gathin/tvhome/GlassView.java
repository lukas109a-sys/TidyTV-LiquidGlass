package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * A translucent glass slab: soft sheen fill, bright top specular, crisp rim and a faint outer glow.
 * One instance floats over the grid and is moved with spring animations between tiles.
 */
public class GlassView extends View {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint specular = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;
    private float radius;
    /** Glow colour as 0xRRGGBB: white normally, a festival's accent (diya gold) while a festive skin is on. */
    private int glowRgb = 0xFFFFFF;
    /** Glow strength: the white glow stays faint, a coloured one needs more alpha to read as warm light. */
    private int glowAlpha = 0x30;
    /** glass_style rim or halo: no sheen and no fill, only the crisp rim (and, for halo, a lighter outer glow). */
    private boolean flat;
    private boolean halo;
    /** glass_style liquid: Apple iOS 26 / tvOS 26 Liquid Glass optical focus lens. */
    private boolean liquid;
    /** glass_style nova1: Minimalist light studio dark-charcoal focus ring + soft drop glow. */
    private boolean nova1;
    /** glass_style nova2: Curvas de Luz glowing violet-blue neon glass focus lens. */
    private boolean nova2;
    private final Paint caustic = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerHairline = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GlassView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        radius = 20f * density;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(1.5f * density);
        rim.setColor(0xCCFFFFFF);
        innerHairline.setStyle(Paint.Style.STROKE);
        innerHairline.setStrokeWidth(0.9f * density);
        innerHairline.setColor(0x45FFFFFF);
        glow.setStyle(Paint.Style.STROKE);
        // Cache the slab as a texture. The spring only changes translation, so the GPU can
        // move it without replaying clipPath and the glow on every frame. That path is
        // software-rendered on the MT5895 and is what makes the highlight crawl.
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    /** Tints the rim and the outer glow; 0 restores the plain white glass. */
    void setAccent(int argb) {
        if (nova1) {
            glowRgb = 0x0F172A;
            glowAlpha = 0x28;
            rim.setColor(0xD91E293B);
        } else if (argb == 0) {
            glowRgb = nova2 ? 0xA855F7 : 0xFFFFFF;
            glowAlpha = nova2 ? 0x6E : liquid ? 0x48 : 0x30;
            rim.setColor(0xCCFFFFFF);
        } else {
            glowRgb = argb & 0xFFFFFF;
            glowAlpha = (liquid || nova2) ? 0x82 : 0x70;
            // The rim is the accent lifted towards white, so the edge still reads as glass, not paint.
            int r = (((glowRgb >> 16) & 0xFF) + 255 * 2) / 3, g = (((glowRgb >> 8) & 0xFF) + 255 * 2) / 3,
                    b = ((glowRgb & 0xFF) + 255 * 2) / 3;
            rim.setColor(0xE6000000 | (r << 16) | (g << 8) | b);
        }
        updateShaders(getWidth(), getHeight());
        invalidate();
    }

    /** One of Config's GLASS_* styles. */
    void setStyle(String style) {
        liquid = Config.GLASS_LIQUID.equals(style);
        nova1 = Config.GLASS_NOVA1.equals(style);
        nova2 = Config.GLASS_NOVA2.equals(style);
        flat = Config.GLASS_RIM.equals(style) || Config.GLASS_HALO.equals(style);
        halo = Config.GLASS_HALO.equals(style);
        rim.setStrokeWidth((liquid || nova2 ? 2.2f : nova1 ? 2.4f : flat ? 2f : 1.5f) * density);
        if (nova1) {
            glowRgb = 0x0F172A;
            glowAlpha = 0x28;
            rim.setColor(0xD91E293B);
        } else if (nova2) {
            glowRgb = 0xA855F7;
            glowAlpha = 0x6E;
        }
        updateShaders(getWidth(), getHeight());
        invalidate();
    }

    void setRadius(float px) {
        radius = px;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateShaders(w, h);
    }

    private void updateShaders(int w, int h) {
        if (w <= 0 || h <= 0) return;
        if (liquid) {
            fill.setShader(new LinearGradient(0, 0, w * 0.4f, h,
                    new int[]{0x4DFFFFFF, 0x10FFFFFF, 0x29FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            specular.setShader(new LinearGradient(0, 0, w * 0.25f, h * 0.48f,
                    0x80FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            caustic.setShader(new LinearGradient(w * 0.4f, h * 0.62f, w, h,
                    0x00FFFFFF, 0x45FFFFFF, Shader.TileMode.CLAMP));
            rim.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xFFFFFFFF, 0x52FFFFFF, 0x48FFFFFF, 0xE6FFFFFF},
                    new float[]{0f, 0.30f, 0.70f, 1f}, Shader.TileMode.CLAMP));
        } else if (nova1) {
            rim.setShader(null);
            fill.setShader(new LinearGradient(0, 0, 0, h, 0x16FFFFFF, 0x060F172A, Shader.TileMode.CLAMP));
            specular.setShader(new LinearGradient(0, 0, 0, h * 0.36f, 0x33FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        } else if (nova2) {
            fill.setShader(new LinearGradient(0, 0, w * 0.4f, h,
                    new int[]{0x3EE9D5FF, 0x10A855F7, 0x2260A5FA},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            specular.setShader(new LinearGradient(0, 0, w * 0.28f, h * 0.46f,
                    0x70F5F3FF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            caustic.setShader(new LinearGradient(w * 0.35f, h * 0.60f, w, h,
                    0x00FFFFFF, 0x48C084FC, Shader.TileMode.CLAMP));
            rim.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xFFFFFFFF, 0xC8C084FC, 0xB860A5FA, 0xF5FFFFFF},
                    new float[]{0f, 0.33f, 0.68f, 1f}, Shader.TileMode.CLAMP));
        } else {
            rim.setShader(null);
            fill.setShader(new LinearGradient(0, 0, 0, h, 0x3DFFFFFF, 0x12FFFFFF, Shader.TileMode.CLAMP));
            specular.setShader(new LinearGradient(0, 0, 0, h * 0.45f, 0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float inset = 6f * density;   // room for the glow
        rect.set(inset, inset, getWidth() - inset, getHeight() - inset);

        // Outer glow: thin rings across the inset, each a little fainter, so it fades out smoothly.
        if (!flat || halo) {
            int rings = 12;
            float step = inset / rings;
            int alpha = flat ? glowAlpha / 2 : glowAlpha;
            glow.setStrokeWidth(step + 0.5f);
            for (int i = 0; i < rings; i++) {
                float o = step * (i + 0.5f);
                float t = 1f - (float) i / rings;
                glow.setColor(Math.round(alpha * t * t) << 24 | glowRgb);
                canvas.drawRoundRect(rect.left - o, rect.top - o, rect.right + o, rect.bottom + o, radius + o, radius + o, glow);
            }
        }
        if (flat) {
            canvas.drawRoundRect(rect, radius, radius, rim);
            return;
        }

        canvas.drawRoundRect(rect, radius, radius, fill);

        // Sheen across the top 45%: clipRect stays on the GPU.
        canvas.save();
        canvas.clipRect(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.45f);
        canvas.drawRoundRect(rect, radius, radius, specular);
        canvas.restore();

        if (liquid || nova2) {
            // Bottom-right caustic light bounce + inner refraction hairline
            canvas.save();
            canvas.clipRect(rect.left, rect.top + rect.height() * 0.58f, rect.right, rect.bottom);
            canvas.drawRoundRect(rect, radius, radius, caustic);
            canvas.restore();
            float hIn = 2.0f * density;
            cDrawInnerHairline(canvas, hIn);
        }

        canvas.drawRoundRect(rect, radius, radius, rim);
    }

    private void cDrawInnerHairline(Canvas canvas, float hIn) {
        canvas.drawRoundRect(rect.left + hIn, rect.top + hIn, rect.right - hIn, rect.bottom - hIn,
                Math.max(0f, radius - hIn), Math.max(0f, radius - hIn), innerHairline);
    }
}
