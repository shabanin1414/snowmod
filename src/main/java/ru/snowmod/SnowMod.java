package ru.snowmod;

import com.mojang.logging.LogUtils;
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
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Mod("snowmod")
public final class SnowMod {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Path CONFIG = FMLPaths.CONFIGDIR.get().resolve("snowmod.txt");
    private static boolean enabled = true;

    private Screen title;
    private SnowLayer snow;
    private boolean drawn;

    public SnowMod() {
        load();
        ScreenEvent.Init.Post.BUS.addListener(this::onInit);
        ScreenEvent.Render.Post.BUS.addListener(this::onRender);
        TickEvent.ClientTickEvent.Post.BUS.addListener(this::onTick);
        LOG.info("[snowmod] мод загружен");
    }

    private void onInit(ScreenEvent.Init.Post event) {
        // пишем в лог каждый экран: у некоторых лаунчеров главное меню своё
        String name = event.getScreen().getClass().getName();
        LOG.info("[snowmod] открыт экран {}", name);
        if (!isMainMenu(event.getScreen())) return;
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
        if (!drawn) {
            drawn = true;
            LOG.info("[snowmod] рисую снег, размер экрана {}x{}", screen.width, screen.height);
        }
        if (enabled) {
            List<AbstractWidget> widgets = widgets(screen);
            snow.sweep(event.getMouseX(), event.getMouseY(), widgets);
            snow.render(event.getGuiGraphics(), event.getPartialTick(), widgets);
        }
        NewYearTimer.render(event.getGuiGraphics(), Minecraft.getInstance().font, screen.width);
    }

    private static boolean isMainMenu(Screen screen) {
        String name = screen.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
        return screen instanceof TitleScreen || name.contains("mainmenu") || name.contains("titlescreen");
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
