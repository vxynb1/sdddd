package dev.finishers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Kill banner with the victim's name and a streak counter. */
final class Banner {
    static boolean enabled = true;
    private static final int STREAK_TICKS = 300;
    private static String title = "", sub = "";
    private static int left, streak, streakLeft, total;

    static void kill(String victim, String finisher) {
        total++;
        streak = streakLeft > 0 ? streak + 1 : 1;
        streakLeft = STREAK_TICKS;
        title = switch (streak) {
            case 1 -> "FINISHED " + victim;
            case 2 -> "DOUBLE KILL";
            case 3 -> "TRIPLE KILL";
            case 4 -> "RAMPAGE";
            default -> "UNSTOPPABLE x" + streak;
        };
        sub = finisher.toUpperCase() + "  |  kills: " + total;
        left = 60;
    }

    static void tick() {
        if (left > 0) left--;
        if (streakLeft > 0) streakLeft--;
    }

    static void clear() {
        left = streak = streakLeft = 0;
    }

    static void render(GuiGraphics g) {
        if (!enabled || left == 0) return;
        var font = Minecraft.getInstance().font;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 5;
        g.drawCenteredString(font, title, x, y, streak > 1 ? 0xFFFFC020 : 0xFFFF3030);
        g.drawCenteredString(font, sub, x, y + 12, 0xFFFFFFFF);
    }
}
