package ru.snowmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.Random;

/** Тихие «асмр» звуки из стандартных звуков игры со случайной высотой. */
final class Sounds {
    static boolean enabled = true;
    private static final Random RANDOM = new Random();

    private static void play(SoundEvent sound, float pitch, float volume) {
        if (!enabled) return;
        float shifted = pitch + (RANDOM.nextFloat() - 0.5f) * 0.3f;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, shifted, volume));
    }

    static void sweep()  { play(SoundEvents.SNOW_STEP, 1.3f, 0.35f); }
    static void freeze() { play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.9f); play(SoundEvents.GLASS_HIT, 0.6f, 0.6f); }
    static void hammer() { play(SoundEvents.GLASS_HIT, 1.1f, 0.8f); play(SoundEvents.SNOW_BREAK, 1.4f, 0.4f); }
    static void shatter() { play(SoundEvents.GLASS_BREAK, 1.0f, 0.9f); play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.8f); }
    static void ignite() { play(SoundEvents.FLINTANDSTEEL_USE, 1.0f, 0.7f); }
    static void flame()  { play(SoundEvents.FIRE_AMBIENT, 1.2f, 0.6f); }
    static void brush()   { play(SoundEvents.BRUSH_GENERIC, 1.0f, 0.8f); }
    static void crystal() { play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 0.5f); }
    static void place()   { play(SoundEvents.SNOW_BREAK, 1.6f, 0.5f); }
    static void sizzle() { play(SoundEvents.FIRE_EXTINGUISH, 1.7f, 0.15f); }
}
