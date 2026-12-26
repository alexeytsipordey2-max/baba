package lv;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Отрисовка стеклянных панелей. */
public class Glass {
    public static int argb(int a, int rgb) { return (a << 24) | (rgb & 0xFFFFFF); }

    public static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    public static void rect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2) * 4;
        int x1 = x * 4, y1 = y * 4, x2 = (x + w) * 4, y2 = (y + h) * 4;
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(0.25f, 0.25f);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5, edge = r - Math.sqrt(r * r - d * d);
            int in = (int) edge;
            int soft = (int) ((color >>> 24) * (1 - (edge - in))) << 24 | color & 0xFFFFFF;
            for (int row : new int[]{y1 + i, y2 - 1 - i}) {
                c.fill(x1 + in + 1, row, x2 - in - 1, row + 1, color);
                c.fill(x1 + in, row, x1 + in + 1, row + 1, soft);
                c.fill(x2 - in - 1, row, x2 - in, row + 1, soft);
            }
        }
        c.fill(x1, y1 + r, x2, y2 - r, color);
        c.getMatrices().popMatrix();
    }

    /** Тень, светлая кромка, тёмное тело и блик сверху. */
    public static void panel(DrawContext c, int x, int y, int w, int h, int r, int accent) {
        rect(c, x - 2, y - 1, w + 4, h + 4, r + 2, 0x22000000);
        rect(c, x, y, w, h, r, argb(70, mix(0xFFFFFF, accent, 0.4f)));
        rect(c, x + 1, y + 1, w - 2, h - 2, r - 1, 0xA0101420);
        c.fillGradient(x + r, y + 1, x + w - r, y + Math.min(h / 2, 14), 0x30FFFFFF, 0x00FFFFFF);
        c.fill(x + r, y + 1, x + w - r, y + 2, 0x50FFFFFF);
    }

    public static void gradientText(DrawContext c, TextRenderer f, String s, int x, int y, int rgb) {
        float t = (System.currentTimeMillis() % 3000) / 3000f;
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            float k = (float) (Math.sin((t * 2 - i * 0.08f) * Math.PI) * 0.5 + 0.5);
            c.drawText(f, ch, x, y, argb(255, mix(rgb, 0xFFFFFF, k)), true);
            x += f.getWidth(ch);
        }
    }
}
