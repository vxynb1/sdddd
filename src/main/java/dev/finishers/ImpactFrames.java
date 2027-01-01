package dev.finishers;

import dev.finishers.mixin.GameRendererInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Black and white impact frames on the biggest hit. */
final class ImpactFrames {
    static boolean flashes = true;
    private static final Identifier NORMAL = Identifier.fromNamespaceAndPath("finishers", "impact_a");
    private static final Identifier INVERTED = Identifier.fromNamespaceAndPath("finishers", "impact_b");
    private static final int LENGTH = 6;
    private static int left;

    static void hit() {
        if (flashes) {
            left = LENGTH;
            show(NORMAL);
        }
    }

    /** Swaps between the two looks every two ticks, then restores the normal view. */
    static void tick() {
        if (left == 0) return;
        left--;
        if (left == 4) show(INVERTED);
        else if (left == 2) show(NORMAL);
        else if (left == 0) Minecraft.getInstance().gameRenderer.clearPostEffect();
    }

    static void clear() {
        if (left > 0) Minecraft.getInstance().gameRenderer.clearPostEffect();
        left = 0;
    }

    private static void show(Identifier id) {
        ((GameRendererInvoker) Minecraft.getInstance().gameRenderer).finishers$setPostEffect(id);
    }

    static void render(GuiGraphics g) {
        // Only the kill banner is drawn, so the view stays open.
        Banner.render(g);
    }
}
