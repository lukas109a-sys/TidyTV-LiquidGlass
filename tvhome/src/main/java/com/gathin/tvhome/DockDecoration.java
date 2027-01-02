package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** Draws the tvOS style lighter band behind the first (dock) row and adds a gap below it. */
public class DockDecoration extends RecyclerView.ItemDecoration {

    private final int dockSize;
    private final float density;
    private final Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF shadowRect = new RectF();

    /** Extra band below the tiles for their names (always_show_names), in px. */
    private final float namesRoom;
    /** Light glass like the top bar's pills (config.xml dock_glass): a white tint that fades downwards. */
    private final boolean lightGlass;
    /** Apple iOS 26 / tvOS 26 Liquid Glass dock capsule: crystal body, top sheen, anisotropic specular rim. */
    private final boolean liquidGlass;
    /** Nova 1 minimalist light studio frosted capsule. */
    private final boolean nova1Glass;
    /** Nova 2 Curvas de Luz translucent violet-indigo neon glass capsule. */
    private final boolean nova2Glass;
    /** Padding all round the tiles equal to the gap between them (config.xml dock_even_padding). */
    private final boolean evenPadding;
    /** The band's top and bottom the glass gradient was made for; it is remade when they move. */
    private float shaderLeft = Float.NaN, shaderRight = Float.NaN, shaderTop = Float.NaN, shaderBottom = Float.NaN;
    /** Draw the band and its edge (config.xml dock_band); false leaves the tiles floating on the wallpaper. */
    private final boolean bandVisible;
    /** single_row: the tiles after the dock share its row, so they take the same offsets to stay level with it. */
    private final boolean singleRow;
    /** dock_band_all: in a single row, the band runs behind every app instead of the dock apps only. */
    private final boolean bandAll;

    DockDecoration(int dockSize, float density, boolean translucent, boolean names, int opacity, boolean lightGlass,
                   boolean evenPadding, boolean bandVisible, boolean singleRow, boolean bandAll) {
        this(dockSize, density, translucent, names, opacity, lightGlass, evenPadding, bandVisible, singleRow, bandAll, Config.GLASS_DEFAULT);
    }

    DockDecoration(int dockSize, float density, boolean translucent, boolean names, int opacity, boolean lightGlass,
                   boolean evenPadding, boolean bandVisible, boolean singleRow, boolean bandAll, boolean liquidGlass) {
        this(dockSize, density, translucent, names, opacity, lightGlass, evenPadding, bandVisible, singleRow, bandAll,
                liquidGlass ? Config.GLASS_LIQUID : Config.GLASS_DEFAULT);
    }

    DockDecoration(int dockSize, float density, boolean translucent, boolean names, int opacity, boolean lightGlass,
                   boolean evenPadding, boolean bandVisible, boolean singleRow, boolean bandAll, String glassStyle) {
        this.dockSize = dockSize;
        this.singleRow = singleRow;
        this.bandAll = singleRow && bandAll;
        this.density = density;
        this.namesRoom = names ? 22 * density : 0;
        this.liquidGlass = Config.GLASS_LIQUID.equals(glassStyle);
        this.nova1Glass = Config.GLASS_NOVA1.equals(glassStyle);
        this.nova2Glass = Config.GLASS_NOVA2.equals(glassStyle);
        this.lightGlass = lightGlass || liquidGlass || nova1Glass || nova2Glass;
        this.evenPadding = evenPadding;
        this.bandVisible = bandVisible;
        band.setColor(translucent ? 0x8C121014 : (Math.round(opacity * 2.55f) << 24) | 0x141416);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth((liquidGlass || nova2Glass ? 1.6f : nova1Glass ? 1.25f : 1.0f) * density);
        edge.setColor(nova1Glass ? 0x4594A3B8 : lightGlass ? 0x38FFFFFF : translucent ? 0x26FFFFFF : 0x1FFFFFFF);
        innerEdge.setStyle(Paint.Style.STROKE);
        innerEdge.setStrokeWidth(0.9f * density);
        innerEdge.setColor(nova2Glass ? 0x3ADDD6FE : 0x2BFFFFFF);
        shadow.setColor(nova1Glass ? 0x1C0F172A : nova2Glass ? 0x45090418 : 0x36000000);
    }

    /** Concentric corners: the band's radius is the tiles' radius plus the band's padding around them. */
    static float radiusPx(float tileRadiusPx, float paddingPx) {
        return tileRadiusPx + paddingPx;
    }

    static float evenPaddingPx(int innerWidthPx, int columns, int tileWidthPx, float roomPx) {
        float gap = columns > 0 ? innerWidthPx / (float) columns - tileWidthPx : 0f;
        return Math.max(0f, Math.min(gap, roomPx));
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent,
                               @NonNull RecyclerView.State state) {
        int pos = parent.getChildAdapterPosition(view);
        if (pos >= 0 && (singleRow || pos < dockSize)) {
            outRect.top = (int) (6 * density);
            outRect.bottom = (int) (12 * density);
        }
    }

    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        if (!bandVisible) return;
        boolean any = false;
        int cardWidth = 0;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            int pos = parent.getChildAdapterPosition(child);
            if (pos < 0 || (!bandAll && pos >= dockSize)) continue;
            RecyclerView.ViewHolder vh = parent.getChildViewHolder(child);
            View card = vh instanceof AppAdapter.Holder ? ((AppAdapter.Holder) vh).card : child.findViewById(R.id.card);
            if (card == null) continue;
            float l = child.getLeft() + card.getLeft();
            float t = child.getTop() + card.getTop() + child.getTranslationY();
            float r = l + card.getWidth();
            float b = t + card.getHeight();
            cardWidth = card.getWidth();
            if (!any) {
                rect.set(l, t, r, b);
                any = true;
            } else {
                rect.union(l, t, r, b);
            }
        }
        if (!any) return;
        float pad = 14 * density;
        float sidePad = 22 * density;
        float side = Math.max(0f, Math.min(sidePad, Math.min(rect.left, parent.getWidth() - rect.right) - density));
        float radius = AppAdapter.cornerRadius(cardWidth, density);
        if (evenPadding) {
            int inner = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
            float room = (singleRow ? rect.top : Math.min(rect.top, Math.min(rect.left, parent.getWidth() - rect.right))) - density;
            float even = evenPaddingPx(inner, dockSize, cardWidth, room);
            rect.inset(-even, -even);
            radius = radiusPx(radius, even);
        } else {
            rect.inset(singleRow ? -sidePad : -side, -pad);
            radius = (liquidGlass || nova2Glass ? 32 : nova1Glass ? 30 : 26) * density;
        }
        if (singleRow) {
            rect.left = Math.max(rect.left, density);
            rect.right = Math.min(rect.right, parent.getWidth() - density);
        }
        rect.bottom += namesRoom;
        boolean boundsChanged = rect.left != shaderLeft || rect.right != shaderRight
                || rect.top != shaderTop || rect.bottom != shaderBottom;
        if (boundsChanged) {
            if (liquidGlass) {
                band.setShader(new LinearGradient(rect.left, rect.top, rect.left, rect.bottom,
                        new int[]{0x3DFFFFFF, 0x16FFFFFF, 0x26FFFFFF},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                sheen.setShader(new LinearGradient(0, rect.top, 0, rect.top + rect.height() * 0.40f,
                        0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                edge.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                        new int[]{0xE6FFFFFF, 0x38FFFFFF, 0x30FFFFFF, 0xCCFFFFFF},
                        new float[]{0f, 0.30f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            } else if (nova1Glass) {
                band.setShader(new LinearGradient(rect.left, rect.top, rect.left, rect.bottom,
                        new int[]{0xF2FFFFFF, 0xE6F8FAFC, 0xDFF1F5F9},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                edge.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                        new int[]{0xFFFFFFFF, 0x5594A3B8, 0x4564748B},
                        new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
            } else if (nova2Glass) {
                band.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                        new int[]{0x82240E58, 0x68141A5C, 0x782C1162},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                sheen.setShader(new LinearGradient(0, rect.top, 0, rect.top + rect.height() * 0.38f,
                        0x42E9D5FF, 0x00E9D5FF, Shader.TileMode.CLAMP));
                edge.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                        new int[]{0xEBF5F3FF, 0x80A855F7, 0x7060A5FA, 0xD8E9D5FF},
                        new float[]{0f, 0.32f, 0.68f, 1f}, Shader.TileMode.CLAMP));
            } else if (lightGlass) {
                band.setShader(new LinearGradient(0, rect.top, 0, rect.bottom, 0x24FFFFFF, 0x0DFFFFFF,
                        Shader.TileMode.CLAMP));
            }
            shaderLeft = rect.left;
            shaderRight = rect.right;
            shaderTop = rect.top;
            shaderBottom = rect.bottom;
        }
        if (liquidGlass || nova1Glass || nova2Glass) {
            shadowRect.set(rect.left + 2f * density, rect.top + 5f * density, rect.right - 2f * density, rect.bottom + 8f * density);
            c.drawRoundRect(shadowRect, radius, radius, shadow);
        }
        c.drawRoundRect(rect, radius, radius, band);
        if (liquidGlass || nova2Glass) {
            c.save();
            c.clipRect(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.40f);
            c.drawRoundRect(rect, radius, radius, sheen);
            c.restore();
            float in = 1.6f * density;
            c.drawRoundRect(rect.left + in, rect.top + in, rect.right - in, rect.bottom - in,
                    Math.max(0f, radius - in), Math.max(0f, radius - in), innerEdge);
        }
        c.drawRoundRect(rect, radius, radius, edge);
    }
}
