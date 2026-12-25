package ru.snowmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Падающие снежинки и сугробы на кнопках. */
final class SnowLayer {
    private static final int MAX_FLAKES = 350;
    private static final int MAX_DEPTH = 6;
    private static final int RADIUS = 7;

    private static final class Flake {
        float x, y, vx, vy;
        int size;
    }

    private final Random random = new Random();
    private final List<Flake> flakes = new ArrayList<>();
    /** Высота снега в каждом столбике пикселей над кнопкой. */
    private final Map<AbstractWidget, int[]> piles = new HashMap<>();
    private int lastMouseX = -1;

    private int[] pile(AbstractWidget w) {
        int[] p = piles.get(w);
        if (p == null || p.length != w.getWidth()) {
            p = new int[w.getWidth()];
            piles.put(w, p);
        }
        return p;
    }

    private void spawn(float x, float y, float vx, float vy) {
        if (flakes.size() >= MAX_FLAKES) return;
        Flake f = new Flake();
        f.x = x;
        f.y = y;
        f.vx = vx;
        f.vy = vy;
        f.size = 1 + random.nextInt(2);
        flakes.add(f);
    }

    void tick(int width, int height, List<AbstractWidget> widgets) {
        for (int i = 0; i < 4; i++) {
            spawn(random.nextInt(Math.max(1, width)), -2, random.nextFloat() - 0.5f, 1 + random.nextFloat());
        }
        Iterator<Flake> it = flakes.iterator();
        while (it.hasNext()) {
            Flake f = it.next();
            float oldY = f.y;
            f.vx = Math.max(-2, Math.min(2, f.vx * 0.95f + (random.nextFloat() - 0.5f) * 0.2f));
            f.x += f.vx;
            f.y += f.vy;
            if (f.y > height || f.x < -4 || f.x > width + 4 || land(f, oldY, widgets)) it.remove();
        }
    }

    private boolean land(Flake f, float oldY, List<AbstractWidget> widgets) {
        for (AbstractWidget w : widgets) {
            if (!w.visible) continue;
            int column = (int) f.x - w.getX();
            if (column < 0 || column >= w.getWidth()) continue;
            int[] p = pile(w);
            int surface = w.getY() - p[column];
            if (oldY <= surface && f.y >= surface) {
                for (int c = Math.max(0, column - 1); c <= Math.min(p.length - 1, column + 1); c++) {
                    if (p[c] < MAX_DEPTH && random.nextBoolean()) p[c]++;
                }
                return true;
            }
        }
        return false;
    }

    /** Мышь отодвигает снег в сторону своего движения. */
    void sweep(int mouseX, int mouseY, List<AbstractWidget> widgets) {
        int move = lastMouseX < 0 ? 0 : mouseX - lastMouseX;
        lastMouseX = mouseX;
        if (move == 0) return;
        int direction = Integer.signum(move);

        for (Flake f : flakes) {
            if (Math.abs(f.x - mouseX) < RADIUS * 2 && Math.abs(f.y - mouseY) < RADIUS * 2) {
                f.vx = direction * 2;
            }
        }

        for (AbstractWidget w : widgets) {
            if (!w.visible || mouseY < w.getY() - MAX_DEPTH - 4 || mouseY > w.getY() + 6) continue;
            int center = mouseX - w.getX();
            if (center < -RADIUS || center >= w.getWidth() + RADIUS) continue;
            int[] p = pile(w);
            int carried = 0;
            for (int c = Math.max(0, center - RADIUS); c <= Math.min(p.length - 1, center + RADIUS); c++) {
                carried += p[c];
                p[c] = 0;
            }
            int target = center + direction * (RADIUS + 1);
            while (carried > 0 && target >= 0 && target < p.length) {
                int added = Math.min(carried, MAX_DEPTH - p[target]);
                p[target] += added;
                carried -= added;
                target += direction;
            }
            // всё, что не поместилось на кнопке, осыпается с края
            float edge = direction > 0 ? w.getX() + w.getWidth() + 1 : w.getX() - 2;
            for (int i = 0; i < carried / 2; i++) {
                spawn(edge, w.getY() + random.nextInt(4), direction * random.nextFloat() * 2, 1 + random.nextFloat());
            }
        }
    }

    void render(GuiGraphics graphics, float delta, List<AbstractWidget> widgets) {
        for (AbstractWidget w : widgets) {
            if (!w.visible) continue;
            int[] p = piles.get(w);
            if (p == null) continue;
            for (int c = 0; c < p.length; c++) {
                if (p[c] > 0) {
                    graphics.fill(w.getX() + c, w.getY() - p[c] + 1, w.getX() + c + 1, w.getY() + 1, 0xFFF4F8FF);
                }
            }
        }
        for (Flake f : flakes) {
            int x = (int) (f.x + f.vx * delta);
            int y = (int) (f.y + f.vy * delta);
            graphics.fill(x, y, x + f.size, y + f.size, 0xE0FFFFFF);
        }
    }
}
