package ru.snowmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Mod("snowmod")
public final class SnowMod {
    private static final Path CONFIG = FMLPaths.CONFIGDIR.get().resolve("snowmod.txt");
    private static boolean enabled = true;

    private Screen title;
    private SnowLayer snow;

    public SnowMod() {
        load();
        ScreenEvent.Init.Post.BUS.addListener(this::onInit);
        ScreenEvent.Render.Post.BUS.addListener(this::onRender);
        TickEvent.ClientTickEvent.Post.BUS.addListener(this::onTick);
    }

    private void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen)) return;
        title = event.getScreen();
        snow = new SnowLayer();
        event.addListener(Button.builder(label(), button -> {
            enabled = !enabled;
            button.setMessage(label());
            save();
        }).bounds(4, 4, 80, 20).build());
    }

    private void onTick(TickEvent.ClientTickEvent.Post event) {
        Screen screen = Minecraft.getInstance().screen;
        if (enabled && screen != null && screen == title) {
            snow.tick(screen.width, screen.height, widgets(screen));
        }
    }

    private void onRender(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (screen != title) return;
        if (enabled) {
            List<AbstractWidget> widgets = widgets(screen);
            snow.sweep(event.getMouseX(), event.getMouseY(), widgets);
            snow.render(event.getGuiGraphics(), event.getPartialTick(), widgets);
        }
        NewYearTimer.render(event.getGuiGraphics(), Minecraft.getInstance().font, screen.width);
    }

    private static List<AbstractWidget> widgets(Screen screen) {
        List<AbstractWidget> result = new ArrayList<>();
        for (Object child : screen.children()) {
            if (child instanceof AbstractWidget widget) result.add(widget);
        }
        return result;
    }

    private static Component label() {
        return Component.literal(enabled ? "Снег: вкл" : "Снег: выкл");
    }

    private static void load() {
        try {
            if (Files.exists(CONFIG)) enabled = !Files.readString(CONFIG).trim().equals("off");
        } catch (IOException e) {
            System.err.println("[snowmod] " + e);
        }
    }

    private static void save() {
        try {
            Files.writeString(CONFIG, enabled ? "on" : "off");
        } catch (IOException e) {
            System.err.println("[snowmod] " + e);
        }
    }
}
