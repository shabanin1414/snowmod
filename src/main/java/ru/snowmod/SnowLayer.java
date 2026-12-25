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
    private long lastSound;
    /** Кнопка «Играть»: над ней снег идёт гуще. */
    private AbstractWidget target;

    void setTarget(AbstractWidget w) {
        target = w;
    }

    /** Насколько кнопка завалена снегом, от 0 до 1. */
    float coverage(AbstractWidget w) {
        int[] p = piles.get(w);
        if (p == null || p.length == 0) return 0;
        int sum = 0;
        for (int v : p) sum += v;
        return sum / (float) (p.length * MAX_DEPTH);
    }

    void clearPile(AbstractWidget w) {
        piles.remove(w);
    }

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
        if (target != null && random.nextInt(3) == 0) {
            spawn(target.getX() + random.nextInt(Math.max(1, target.getWidth())), target.getY() - 40, 0, 1.5f);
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
            // на маленьких кнопках (три точки, значки) снег не копится
            if (!w.visible || w.getWidth() < 40) continue;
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

    /** Щётка сметает снег под собой. true, если что-то убрали. */
    boolean brush(int mouseX, int mouseY, List<Frost> targets) {
        boolean removed = false;
        for (Frost frost : targets) {
            AbstractWidget w = frost.button;
            int[] p = piles.get(w);
            if (p == null || mouseY < w.getY() - 16 || mouseY > w.getY() + 10) continue;
            int center = mouseX - w.getX();
            for (int c = Math.max(0, center - 9); c < Math.min(p.length, center + 10); c++) {
                if (p[c] > 0) {
                    p[c]--;
                    removed = true;
                }
            }
        }
        return removed;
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
            if (carried > 0 && System.currentTimeMillis() - lastSound > 140) {
                lastSound = System.currentTimeMillis();
                Sounds.sweep();
            }
            int column = center + direction * (RADIUS + 1);
            while (carried > 0 && column >= 0 && column < p.length) {
                int added = Math.min(carried, MAX_DEPTH - p[column]);
                p[column] += added;
                carried -= added;
                column += direction;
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
                    int top = w.getY() - p[c] + 1;
                    graphics.fill(w.getX() + c, top, w.getX() + c + 1, w.getY() + 1, 0xFFF4F8FF);
                    // голубая тень снизу и мерцающие искорки
                    graphics.fill(w.getX() + c, w.getY(), w.getX() + c + 1, w.getY() + 1, 0xFFB9D3F0);
                    if ((c * 31 + System.currentTimeMillis() / 180) % 97 == 0) {
                        graphics.fill(w.getX() + c, top, w.getX() + c + 1, top + 1, 0xFF9FE8FF);
                    }
                }
            }
        }
        for (Flake f : flakes) {
            int x = (int) (f.x + f.vx * delta);
            int y = (int) (f.y + f.vy * delta);
            if (f.size > 1) {
                // крупные снежинки крестиком
                graphics.fill(x - 1, y, x + 2, y + 1, 0xD0FFFFFF);
                graphics.fill(x, y - 1, x + 1, y + 2, 0xD0FFFFFF);
            } else {
                graphics.fill(x, y, x + 1, y + 1, 0xA0FFFFFF);
            }
        }
    }
}
