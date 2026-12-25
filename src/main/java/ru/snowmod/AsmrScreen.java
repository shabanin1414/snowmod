package ru.snowmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** АСМР-комната: ставим кнопки, морозим, отбиваем, топим и чистим. */
final class AsmrScreen extends Screen {
    private static final int MAX_BUTTONS = 12;
    private static final int WIDTH = 100;
    private static final Tools.Tool[] BAR = Tools.Tool.values();

    private final Screen parent;
    private final Tools tools = new Tools();
    private final SnowLayer snow = new SnowLayer();
    private final List<Frost> frosts = new ArrayList<>();
    private int number;

    AsmrScreen(Screen parent) {
        super(Component.literal("АСМР"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        // при изменении размера окна игра убирает кнопки, возвращаем их
        for (Frost frost : frosts) addRenderableWidget(frost.button);
        if (frosts.isEmpty()) {
            place(width / 2, height / 2 - 20);
            frosts.get(0).freezeAll();
            tools.tool = Tools.Tool.HAMMER;
        }
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> onClose()).bounds(4, 4, 60, 20).build());
    }

    private void place(double mx, double my) {
        if (frosts.size() >= MAX_BUTTONS) return;
        int x = Math.max(2, Math.min(width - WIDTH - 2, (int) mx - WIDTH / 2));
        int y = Math.max(30, Math.min(height - 60, (int) my - 10));
        Button button = Button.builder(Component.literal("Кнопка " + ++number), b -> {
        }).bounds(x, y, WIDTH, 20).build();
        addRenderableWidget(button);
        frosts.add(new Frost(button));
        Sounds.place();
    }

    private int barX(int i) {
        return width / 2 - BAR.length * (Tools.SLOT + 6) / 2 + i * (Tools.SLOT + 6);
    }

    private int barY() {
        return height - Tools.SLOT - 8;
    }

    boolean press(double mx, double my, int mouseButton) {
        if (mouseButton == 0) {
            for (int i = 0; i < BAR.length; i++) {
                if (tools.overSlot(barX(i), barY(), mx, my)) {
                    tools.tool = BAR[i];
                    Sounds.place();
                    return true;
                }
            }
        }
        // правая кнопка убирает поставленную кнопку
        if (mouseButton == 1) {
            for (Frost frost : frosts) {
                if (frost.segment(mx, my) < 0) continue;
                removeWidget(frost.button);
                snow.clearPile(frost.button);
                frosts.remove(frost);
                Sounds.shatter();
                return true;
            }
            return false;
        }
        if (mouseButton != 0 || (mx < 70 && my < 28)) return false;
        if (tools.tool == Tools.Tool.PLACE) {
            if (my < barY() - 4) place(mx, my);
            return true;
        }
        return tools.press(mx, my, frosts);
    }

    void release() {
        tools.release();
    }

    private List<AbstractWidget> buttons() {
        List<AbstractWidget> list = new ArrayList<>();
        for (Frost frost : frosts) list.add(frost.button);
        return list;
    }

    @Override
    public void tick() {
        snow.tick(width, height, buttons());
        tools.tick(frosts, snow);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF0B1230, 0xFF1F3A63);
        long time = System.currentTimeMillis() / 300;
        for (int i = 0; i < 60; i++) {
            int x = (i * 97 + 13) % Math.max(1, width);
            int y = (i * 53 + 7) % Math.max(1, height * 2 / 3);
            g.fill(x, y, x + 1, y + 1, (time + i) % 11 == 0 ? 0xFFFFFFFF : 0x80BFD4FF);
        }
        g.fillGradient(0, height - 45, width, height, 0x00FFFFFF, 0x90E8F4FF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        tools.mouse(mouseX, mouseY);
        List<AbstractWidget> list = buttons();
        snow.sweep(mouseX, mouseY, list);
        snow.render(g, delta, list);
        for (Frost frost : frosts) {
            frost.button.active = !frost.frozen();
            frost.render(g);
        }
        for (int i = 0; i < BAR.length; i++) tools.renderSlot(g, barX(i), barY(), BAR[i]);
        g.drawCenteredString(font, tools.tool.title, width / 2, barY() - 12, 0xFFBFE6FF);
        g.drawCenteredString(font, "Правая кнопка мыши убирает кнопку", width / 2, 20, 0x90BFD4FF);
        NewYearTimer.render(g, font, width);
        tools.renderParticles(g);
        tools.renderCursor(g);
    }

    @Override
    public void onClose() {
        tools.reset();
        minecraft.setScreen(parent);
    }
}
