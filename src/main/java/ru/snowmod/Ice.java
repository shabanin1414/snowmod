package ru.snowmod;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Замёрзшая кнопка «Играть» и инструменты для разморозки. */
final class Ice {
    private enum Tool { NONE, HAMMER, LIGHTER }

    private static final int SEGMENTS = 12;
    private static final int SLOT = 22;

    private static final class Bit {
        float x, y, vx, vy;
        int life, size, color;
    }

    private final Random random = new Random();
    /** Толщина льда по кускам кнопки: 1 целый, 0 растаял. */
    private final float[] ice = new float[SEGMENTS];
    private final List<Bit> bits = new ArrayList<>();
    private Tool tool = Tool.NONE;
    private boolean frozen;
    private boolean holding;
    private int mouseX, mouseY;
    private int swing;
    private int ticks;

    boolean frozen() {
        return frozen;
    }

    void freeze() {
        if (frozen) return;
        frozen = true;
        tool = Tool.NONE;
        for (int i = 0; i < SEGMENTS; i++) ice[i] = 1;
        Sounds.freeze();
    }

    void clear() {
        frozen = false;
        holding = false;
        tool = Tool.NONE;
        bits.clear();
    }

    /** Панель инструментов справа от кнопки. */
    private int slotX(AbstractWidget play, int i) {
        return play.getX() + play.getWidth() + 8 + i * (SLOT + 4);
    }

    private boolean over(int x, int y, int w, int h, double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int segment(AbstractWidget play, double mx, double my) {
        if (!over(play.getX(), play.getY() - 8, play.getWidth(), play.getHeight() + 12, mx, my)) return -1;
        return Math.min(SEGMENTS - 1, (int) ((mx - play.getX()) * SEGMENTS / play.getWidth()));
    }

    /** true, если клик потрачен на инструмент и меню не должно его получить. */
    boolean press(AbstractWidget play, double mx, double my) {
        if (!frozen) return false;
        int y = play.getY() - 1;
        if (over(slotX(play, 0), y, SLOT, SLOT, mx, my)) {
            tool = Tool.HAMMER;
            return true;
        }
        if (over(slotX(play, 1), y, SLOT, SLOT, mx, my)) {
            tool = Tool.LIGHTER;
            return true;
        }
        int s = segment(play, mx, my);
        if (tool == Tool.HAMMER && s >= 0) {
            swing = 4;
            damage(s, 0.5f);
            damage(s - 1, 0.25f);
            damage(s + 1, 0.25f);
            for (int i = 0; i < 14; i++) {
                spawn((float) mx, (float) my, random.nextFloat() * 5 - 2.5f, -random.nextFloat() * 3, 14, 0xFFCDEBFF);
            }
            Sounds.hammer();
            checkThawed();
            return true;
        }
        if (tool == Tool.LIGHTER && s >= 0) {
            holding = true;
            Sounds.ignite();
            return true;
        }
        return false;
    }

    void release() {
        holding = false;
    }

    private void damage(int s, float amount) {
        if (s >= 0 && s < SEGMENTS) ice[s] = Math.max(0, ice[s] - amount);
    }

    private void spawn(float x, float y, float vx, float vy, int life, int color) {
        if (bits.size() > 250) return;
        Bit b = new Bit();
        b.x = x;
        b.y = y;
        b.vx = vx;
        b.vy = vy;
        b.life = life;
        b.size = 1 + random.nextInt(3);
        b.color = color;
        bits.add(b);
    }

    private void checkThawed() {
        for (float v : ice) {
            if (v > 0.05f) return;
        }
        frozen = false;
        holding = false;
        tool = Tool.NONE;
        Sounds.shatter();
    }

    void tick(AbstractWidget play) {
        ticks++;
        if (swing > 0) swing--;
        Iterator<Bit> it = bits.iterator();
        while (it.hasNext()) {
            Bit b = it.next();
            b.x += b.vx;
            b.y += b.vy;
            b.vy += 0.35f;
            if (--b.life <= 0) it.remove();
        }
        if (!frozen || !holding || tool != Tool.LIGHTER) return;
        if (ticks % 12 == 0) Sounds.flame();
        int s = segment(play, mouseX, mouseY);
        if (s < 0) return;
        damage(s, 0.06f);
        damage(s - 1, 0.02f);
        damage(s + 1, 0.02f);
        if (ice[s] > 0) {
            spawn(mouseX + random.nextInt(9) - 4, mouseY + 4, 0, 0.5f, 10, 0xFF6FC3FF);
            if (ticks % 7 == 0) Sounds.sizzle();
        }
        checkThawed();
    }

    void render(GuiGraphics g, Font font, AbstractWidget play, int mx, int my) {
        mouseX = mx;
        mouseY = my;
        if (frozen) {
            drawIce(g, play);
            drawSlots(g, font, play);
        }
        for (Bit b : bits) {
            g.fill((int) b.x, (int) b.y, (int) b.x + b.size, (int) b.y + b.size, b.color);
        }
        if (frozen) drawCursorTool(g, mx, my);
    }

    private void drawIce(GuiGraphics g, AbstractWidget play) {
        int x = play.getX(), y = play.getY(), w = play.getWidth(), h = play.getHeight();
        for (int s = 0; s < SEGMENTS; s++) {
            float v = ice[s];
            if (v <= 0.05f) continue;
            int left = x + s * w / SEGMENTS;
            int right = x + (s + 1) * w / SEGMENTS;
            int alpha = (int) (v * 150) << 24;
            g.fillGradient(left, y - 3, right, y + h + 2, alpha | 0xD6F2FF, alpha | 0x5AA9E6);
            g.fill(left, y - 3, right, y - 1, (int) (v * 255) << 24 | 0xF4FBFF);
            // блики
            g.fill(left + 2, y + 1, left + 3, y + 6, alpha | 0xFFFFFF);
            // сосульки
            int length = (int) (v * (4 + (s * 5) % 7));
            for (int i = 0; i < length; i++) {
                int half = Math.max(0, (length - i) / 4);
                int cx = left + (right - left) / 2;
                g.fill(cx - half, y + h + 2 + i, cx + half + 1, y + h + 3 + i, 0xCCBFE6FF);
            }
            // трещины там, где лёд уже повреждён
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

    private void drawSlots(GuiGraphics g, Font font, AbstractWidget play) {
        int y = play.getY() - 1;
        for (int i = 0; i < 2; i++) {
            int x = slotX(play, i);
            boolean selected = tool == (i == 0 ? Tool.HAMMER : Tool.LIGHTER);
            g.fill(x - 1, y - 1, x + SLOT + 1, y + SLOT + 1, selected ? 0xFFFFD75E : 0xFF6B7C93);
            g.fill(x, y, x + SLOT, y + SLOT, 0xE0182030);
            if (i == 0) drawHammer(g, x + 4, y + 4);
            else drawLighter(g, x + 6, y + 3, selected);
        }
        String hint = tool == Tool.NONE ? "Кнопка замёрзла! Выбери инструмент"
                : tool == Tool.HAMMER ? "Бей молотком по льду" : "Держи зажигалку на льду";
        g.drawCenteredString(font, hint, play.getX() + play.getWidth() / 2, play.getY() - 16, 0xFFBFE6FF);
    }

    private void drawHammer(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + 13, y + 6, 0xFF9AA4B2);
        g.fill(x + 1, y, x + 13, y + 2, 0xFFD5DCE6);
        g.fill(x + 6, y + 6, x + 9, y + 14, 0xFF8A5A2B);
        g.fill(x + 6, y + 6, x + 7, y + 14, 0xFFB07B45);
    }

    private void drawLighter(GuiGraphics g, int x, int y, boolean lit) {
        g.fill(x + 1, y + 8, x + 9, y + 17, 0xFFC0392B);
        g.fill(x + 2, y + 9, x + 4, y + 16, 0xFFE86A5C);
        g.fill(x + 2, y + 5, x + 8, y + 8, 0xFFB8C0CC);
        if (lit) drawFlame(g, x + 5, y + 5, 5);
    }

    private void drawFlame(GuiGraphics g, int cx, int bottom, int height) {
        for (int i = 0; i < height; i++) {
            int half = Math.max(0, (height - i) / 3);
            int sway = i > height / 2 ? (ticks / 2 + i) % 3 - 1 : 0;
            g.fill(cx - half + sway, bottom - i - 1, cx + half + 1 + sway, bottom - i, i < height / 2 ? 0xFFFFE27A : 0xFFFF8A2A);
        }
    }

    private void drawCursorTool(GuiGraphics g, int mx, int my) {
        if (tool == Tool.HAMMER) {
            drawHammer(g, mx - 2, my - 10 + (swing > 0 ? 6 : 0));
        } else if (tool == Tool.LIGHTER) {
            drawLighter(g, mx - 5, my + 2, false);
            if (holding) drawFlame(g, mx, my + 7, 11 + ticks % 3);
        }
    }
}
