package ru.snowmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

/** Лёд на одной кнопке: толщина по кускам, 0 нет льда, 1 целый. */
final class Frost {
    static final int SEGMENTS = 12;

    final AbstractWidget button;
    private final float[] ice = new float[SEGMENTS];

    Frost(AbstractWidget button) {
        this.button = button;
    }

    boolean frozen() {
        for (float v : ice) {
            if (v > 0.05f) return true;
        }
        return false;
    }

    void freezeAll() {
        for (int i = 0; i < SEGMENTS; i++) ice[i] = 1;
    }

    void change(int segment, float amount) {
        if (segment < 0 || segment >= SEGMENTS) return;
        ice[segment] = Math.max(0, Math.min(1, ice[segment] + amount));
    }

    float at(int segment) {
        return ice[segment];
    }

    /** Кусок льда под курсором или -1. */
    int segment(double mx, double my) {
        int x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight();
        if (mx < x || mx >= x + w || my < y - 8 || my >= y + h + 6) return -1;
        return Math.min(SEGMENTS - 1, (int) ((mx - x) * SEGMENTS / w));
    }

    void render(GuiGraphics g) {
        int x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight();
        long shine = System.currentTimeMillis() / 12 % (w + 160);
        for (int s = 0; s < SEGMENTS; s++) {
            float v = ice[s];
            if (v <= 0.05f) continue;
            int left = x + s * w / SEGMENTS;
            int right = x + (s + 1) * w / SEGMENTS;
            int alpha = (int) (v * 140) << 24;
            g.fillGradient(left, y - 3, right, y + h + 2, alpha | 0xE3F7FF, alpha | 0x5AA9E6);
            g.fill(left, y - 3, right, y - 1, (int) (v * 255) << 24 | 0xF4FBFF);
            g.fill(left + 2, y + 1, left + 3, y + 6, alpha | 0xFFFFFF);
            // плавный блик, пробегающий по льду
            int glint = x + (int) shine;
            if (glint >= left && glint < right) g.fill(glint, y - 2, glint + 2, y + h + 1, 0x70FFFFFF);
            int length = (int) (v * (4 + (s * 5) % 7));
            for (int i = 0; i < length; i++) {
                int half = Math.max(0, (length - i) / 4);
                int cx = (left + right) / 2;
                g.fill(cx - half, y + h + 2 + i, cx + half + 1, y + h + 3 + i, 0xCCBFE6FF);
            }
            if (v < 0.9f) {
                int cx = left + 3 + (s * 7) % Math.max(1, right - left - 6);
                for (int i = 0; i < h; i += 2) {
                    int off = (i / 2 + s) % 3 - 1;
                    g.fill(cx + off, y + i, cx + off + 1, y + i + 2, 0xE0FFFFFF);
                }
                if (v < 0.5f) g.fill(left + 1, y + h / 2, right - 1, y + h / 2 + 1, 0xE0FFFFFF);
            }
        }
    }
}
