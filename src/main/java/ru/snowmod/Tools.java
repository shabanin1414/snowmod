package ru.snowmod;

import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Инструменты, которые двигаются за курсором, и их частицы. */
final class Tools {
    enum Tool {
        NONE("Рука"), PLACE("Поставить кнопку"), FREEZER("Заморозка"),
        HAMMER("Молоток"), LIGHTER("Зажигалка"), BRUSH("Щётка");

        final String title;

        Tool(String title) {
            this.title = title;
        }
    }

    static final int SLOT = 22;

    private static final class Bit {
        float x, y, vx, vy, gravity;
        int life, size, color;
    }

    private final Random random = new Random();
    private final List<Bit> bits = new ArrayList<>();
    Tool tool = Tool.NONE;
    private boolean holding;
    private int mouseX, mouseY, lastX, lastY;
    private int swing;
    private int ticks;

    void reset() {
        tool = Tool.NONE;
        holding = false;
        bits.clear();
    }

    void mouse(int x, int y) {
        mouseX = x;
        mouseY = y;
    }

    void release() {
        holding = false;
    }

    /** true, если клик потрачен на инструмент. */
    boolean press(double mx, double my, List<Frost> targets) {
        if (tool == Tool.BRUSH) {
            holding = true;
            return true;
        }
        for (Frost frost : targets) {
            int s = frost.segment(mx, my);
            if (s < 0) continue;
            if (tool == Tool.HAMMER && frost.frozen()) {
                swing = 4;
                frost.change(s, -0.5f);
                frost.change(s - 1, -0.25f);
                frost.change(s + 1, -0.25f);
                burst((float) mx, (float) my, 14, 0xFFCDEBFF, 0.35f);
                Sounds.hammer();
                if (!frost.frozen()) thawed(frost);
                return true;
            }
            if (tool == Tool.LIGHTER) {
                holding = true;
                Sounds.ignite();
                return true;
            }
            if (tool == Tool.FREEZER) {
                holding = true;
                Sounds.crystal();
                return true;
            }
        }
        return false;
    }

    private void thawed(Frost frost) {
        Sounds.shatter();
        for (int i = 0; i < 40; i++) {
            float x = frost.button.getX() + random.nextInt(Math.max(1, frost.button.getWidth()));
            burst(x, frost.button.getY() + random.nextInt(20), 1, i % 3 == 0 ? 0xFFFFFFFF : 0xFFAEE4FF, 0.2f);
        }
    }

    void tick(List<Frost> targets, SnowLayer snow) {
        ticks++;
        if (swing > 0) swing--;
        Iterator<Bit> it = bits.iterator();
        while (it.hasNext()) {
            Bit b = it.next();
            b.x += b.vx;
            b.y += b.vy;
            b.vy += b.gravity;
            if (--b.life <= 0) it.remove();
        }
        boolean moved = Math.abs(mouseX - lastX) + Math.abs(mouseY - lastY) > 1;
        lastX = mouseX;
        lastY = mouseY;
        if (!holding) return;

        if (tool == Tool.BRUSH) {
            boolean swept = snow.brush(mouseX, mouseY, targets);
            if (!moved && !swept) return;
            if (ticks % 6 == 0) Sounds.brush();
            burst(mouseX, mouseY + 6, 1, 0xFFFFFFFF, 0.1f);
        }
        if (tool == Tool.LIGHTER && ticks % 12 == 0) Sounds.flame();

        for (Frost frost : targets) {
            int s = frost.segment(mouseX, mouseY);
            if (s < 0) continue;
            boolean wasFrozen = frost.frozen();
            if (tool == Tool.LIGHTER && wasFrozen) {
                frost.change(s, -0.06f);
                frost.change(s - 1, -0.02f);
                frost.change(s + 1, -0.02f);
                burst(mouseX + random.nextInt(9) - 4, mouseY + 4, 1, 0xFF6FC3FF, 0.3f);
                if (ticks % 7 == 0) Sounds.sizzle();
            } else if (tool == Tool.BRUSH && wasFrozen && moved) {
                frost.change(s, -0.025f);
            } else if (tool == Tool.FREEZER) {
                frost.change(s, 0.07f);
                frost.change(s - 1, 0.04f);
                frost.change(s + 1, 0.04f);
                burst(mouseX + random.nextInt(17) - 8, mouseY + random.nextInt(9) - 4, 1, 0xFFE8FAFF, -0.02f);
                if (ticks % 9 == 0) Sounds.crystal();
            }
            if (wasFrozen && !frost.frozen()) thawed(frost);
        }
    }

    private void burst(float x, float y, int count, int color, float gravity) {
        for (int i = 0; i < count && bits.size() < 400; i++) {
            Bit b = new Bit();
            b.x = x;
            b.y = y;
            b.vx = random.nextFloat() * 4 - 2;
            b.vy = -random.nextFloat() * 2.5f;
            b.gravity = gravity;
            b.life = 10 + random.nextInt(12);
            b.size = 1 + random.nextInt(2);
            b.color = color;
            bits.add(b);
        }
    }

    void renderParticles(GuiGraphics g) {
        for (Bit b : bits) {
            g.fill((int) b.x, (int) b.y, (int) b.x + b.size, (int) b.y + b.size, b.color);
        }
    }

    boolean overSlot(int x, int y, double mx, double my) {
        return mx >= x && mx < x + SLOT && my >= y && my < y + SLOT;
    }

    void renderSlot(GuiGraphics g, int x, int y, Tool which) {
        boolean selected = tool == which;
        boolean hover = overSlot(x, y, mouseX, mouseY);
        if (hover) y -= 2;
        g.fill(x - 1, y - 1, x + SLOT + 1, y + SLOT + 1, selected ? 0xFFFFD75E : hover ? 0xFFBFE6FF : 0xFF4A5A75);
        g.fillGradient(x, y, x + SLOT, y + SLOT, 0xF0273350, 0xF0121A2C);
        switch (which) {
            case NONE -> drawHand(g, x + 6, y + 4);
            case PLACE -> {
                g.fill(x + 3, y + 7, x + 19, y + 15, 0xFF8C96A8);
                g.fill(x + 10, y + 5, x + 12, y + 17, 0xFF7CF29A);
                g.fill(x + 5, y + 10, x + 17, y + 12, 0xFF7CF29A);
            }
            case FREEZER -> drawFlake(g, x + 11, y + 11);
            case HAMMER -> drawHammer(g, x + 4, y + 4);
            case LIGHTER -> {
                drawLighter(g, x + 6, y + 3);
                if (selected) drawFlame(g, x + 11, y + 8, 6);
            }
            case BRUSH -> drawBrush(g, x + 4, y + 4);
        }
    }

    void renderCursor(GuiGraphics g) {
        int mx = mouseX, my = mouseY;
        switch (tool) {
            case HAMMER -> drawHammer(g, mx - 2, my - 10 + (swing > 0 ? 6 : 0));
            case LIGHTER -> {
                drawLighter(g, mx - 5, my + 2);
                if (holding) drawFlame(g, mx, my + 7, 11 + ticks % 3);
            }
            case BRUSH -> drawBrush(g, mx - 6 + (holding ? ticks % 4 - 2 : 0), my - 8);
            case FREEZER -> drawFlake(g, mx + 8, my + 8);
            default -> {
            }
        }
    }

    private void drawHand(GuiGraphics g, int x, int y) {
        g.fill(x + 3, y, x + 5, y + 8, 0xFFF2C79B);
        g.fill(x + 1, y + 6, x + 10, y + 13, 0xFFF2C79B);
        g.fill(x + 6, y + 4, x + 8, y + 7, 0xFFDCAA7E);
        g.fill(x + 8, y + 5, x + 10, y + 7, 0xFFDCAA7E);
    }

    private void drawFlake(GuiGraphics g, int cx, int cy) {
        g.fill(cx - 7, cy, cx + 8, cy + 1, 0xFFDDF6FF);
        g.fill(cx, cy - 7, cx + 1, cy + 8, 0xFFDDF6FF);
        for (int i = -5; i <= 5; i++) {
            g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, 0xFF9FD8FF);
            g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, 0xFF9FD8FF);
        }
    }

    private void drawHammer(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + 13, y + 6, 0xFF9AA4B2);
        g.fill(x + 1, y, x + 13, y + 2, 0xFFD5DCE6);
        g.fill(x + 6, y + 6, x + 9, y + 14, 0xFF8A5A2B);
        g.fill(x + 6, y + 6, x + 7, y + 14, 0xFFB07B45);
    }

    private void drawBrush(GuiGraphics g, int x, int y) {
        g.fill(x + 5, y, x + 9, y + 7, 0xFFB07B45);
        g.fill(x + 1, y + 7, x + 13, y + 9, 0xFF8C96A8);
        for (int i = 1; i < 13; i += 2) {
            g.fill(x + i, y + 9, x + i + 1, y + 14 + i % 3 / 2, 0xFFF3E3B5);
        }
    }

    private void drawLighter(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y + 8, x + 9, y + 17, 0xFFC0392B);
        g.fill(x + 2, y + 9, x + 4, y + 16, 0xFFE86A5C);
        g.fill(x + 2, y + 5, x + 8, y + 8, 0xFFB8C0CC);
    }

    private void drawFlame(GuiGraphics g, int cx, int bottom, int height) {
        for (int i = 0; i < height; i++) {
            int half = Math.max(0, (height - i) / 3);
            int sway = i > height / 2 ? (ticks / 2 + i) % 3 - 1 : 0;
            g.fill(cx - half + sway, bottom - i - 1, cx + half + 1 + sway, bottom - i, i < height / 2 ? 0xFFFFE27A : 0xFFFF8A2A);
        }
    }
}
