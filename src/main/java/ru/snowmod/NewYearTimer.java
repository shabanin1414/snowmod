package ru.snowmod;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.time.Duration;
import java.time.LocalDateTime;

/** Отсчёт до ближайшего 1 января по часам компьютера. */
final class NewYearTimer {
    static void render(GuiGraphics graphics, Font font, int screenWidth) {
        LocalDateTime now = LocalDateTime.now();
        String text;
        if (now.getMonthValue() == 1 && now.getDayOfMonth() == 1) {
            text = "С Новым " + now.getYear() + " годом!";
        } else {
            Duration left = Duration.between(now, LocalDateTime.of(now.getYear() + 1, 1, 1, 0, 0));
            text = String.format("До Нового года: %d дн. %02d:%02d:%02d",
                    left.toDays(), left.toHoursPart(), left.toMinutesPart(), left.toSecondsPart());
        }
        graphics.drawCenteredString(font, text, screenWidth / 2, 8, 0xFFFFD75E);
    }
}
