package ru.snowmod;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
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
    private final Ice ice = new Ice();
    private AbstractWidget play;
    private final List<Button> menu = new ArrayList<>();
    private long noFreezeUntil;

    public SnowMod() {
        load();
        ScreenEvent.Init.Post.BUS.addListener(this::onInit);
        ScreenEvent.Render.Post.BUS.addListener(this::onRender);
        TickEvent.ClientTickEvent.Post.BUS.addListener(this::onTick);
        ScreenEvent.MouseButtonPressed.Pre.BUS.addListener(this::onPress);
        ScreenEvent.MouseButtonReleased.Pre.BUS.addListener(this::onRelease);
        LOG.info("[snowmod] мод загружен");
    }

    private void onInit(ScreenEvent.Init.Post event) {
        // пишем в лог каждый экран: у некоторых лаунчеров главное меню своё
        String name = event.getScreen().getClass().getName();
        LOG.info("[snowmod] открыт экран {}", name);
        if (!isMainMenu(event.getScreen())) return;
        title = event.getScreen();
        snow = new SnowLayer();
        play = findPlay(title);
        snow.setTarget(play);
        buildMenu(event);
    }

    /** Кнопка «три точки» и выпадающий список под ней. */
    private void buildMenu(ScreenEvent.Init.Post event) {
        menu.clear();
        menu.add(Button.builder(snowLabel(), button -> {
            enabled = !enabled;
            if (!enabled) ice.clear();
            button.setMessage(snowLabel());
            save();
        }).bounds(4, 26, 110, 20).build());
        menu.add(Button.builder(soundLabel(), button -> {
            Sounds.enabled = !Sounds.enabled;
            button.setMessage(soundLabel());
            save();
        }).bounds(4, 48, 110, 20).build());
        menu.add(Button.builder(Component.literal("Заморозить"), button -> {
            if (enabled) ice.freeze();
        }).bounds(4, 70, 110, 20).build());

        event.addListener(Button.builder(Component.literal("⋮"), button -> {
            boolean show = !menu.get(0).visible;
            for (Button item : menu) item.visible = show;
        }).bounds(4, 4, 20, 20).build());
        for (Button item : menu) {
            item.visible = false;
            event.addListener(item);
        }
    }

    private static AbstractWidget findPlay(Screen screen) {
        AbstractWidget widest = null;
        for (AbstractWidget w : widgets(screen)) {
            if (w.getMessage().getContents() instanceof TranslatableContents text
                    && text.getKey().equals("menu.singleplayer")) {
                return w;
            }
            if (w.getWidth() >= 150 && (widest == null || w.getY() < widest.getY())) widest = w;
        }
        return widest;
    }

    private boolean onPress(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getScreen() != title || !enabled || play == null || event.getInfo().button() != 0) return false;
        return ice.press(play, event.getMouseX(), event.getMouseY());
    }

    private boolean onRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        ice.release();
        return false;
    }

    private void onTick(TickEvent.ClientTickEvent.Post event) {
        Screen screen = Minecraft.getInstance().screen;
        if (enabled && screen != null && screen == title) {
            snow.tick(screen.width, screen.height, widgets(screen));
            if (play == null) return;
            ice.tick(play);
            long now = System.currentTimeMillis();
            if (ice.frozen()) {
                noFreezeUntil = now + 30_000;
            } else if (now > noFreezeUntil && snow.coverage(play) > 0.7f) {
                ice.freeze();
            }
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
            if (play != null) {
                // только что разморозили: убираем сугроб с кнопки
                if (!ice.frozen() && !play.active) snow.clearPile(play);
                play.active = !ice.frozen();
                ice.render(event.getGuiGraphics(), Minecraft.getInstance().font, play, event.getMouseX(), event.getMouseY());
            }
        } else if (play != null) {
            play.active = true;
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

    private static Component snowLabel() {
        return Component.literal(enabled ? "Снег: вкл" : "Снег: выкл");
    }

    private static Component soundLabel() {
        return Component.literal(Sounds.enabled ? "Звуки: вкл" : "Звуки: выкл");
    }

    private static void load() {
        try {
            if (Files.exists(CONFIG)) {
                String text = Files.readString(CONFIG);
                enabled = !text.contains("off");
                Sounds.enabled = !text.contains("mute");
            }
        } catch (IOException e) {
            System.err.println("[snowmod] " + e);
        }
    }

    private static void save() {
        try {
            Files.writeString(CONFIG, (enabled ? "on" : "off") + (Sounds.enabled ? "" : " mute"));
        } catch (IOException e) {
            System.err.println("[snowmod] " + e);
        }
    }
}
