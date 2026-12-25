package ru.snowmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class SnowMod implements ClientModInitializer {
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("snowmod.txt");
    private static boolean enabled = true;

    @Override
    public void onInitializeClient() {
        load();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen)) return;

            Button toggle = Button.builder(label(), button -> {
                enabled = !enabled;
                button.setMessage(label());
                save();
            }).bounds(4, 4, 80, 20).build();
            Screens.getButtons(screen).add(toggle);

            SnowLayer snow = new SnowLayer();
            ScreenEvents.afterTick(screen).register(s -> {
                if (enabled) snow.tick(s.width, s.height, Screens.getButtons(s));
            });
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                if (enabled) {
                    snow.sweep(mouseX, mouseY, Screens.getButtons(s));
                    snow.render(graphics, delta, Screens.getButtons(s));
                }
                NewYearTimer.render(graphics, Screens.getTextRenderer(s), s.width);
            });
        });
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
