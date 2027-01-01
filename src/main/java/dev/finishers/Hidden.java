package dev.finishers;

import net.minecraft.world.entity.Entity;

public final class Hidden {
    public static boolean is(Entity entity) {
        return !(entity instanceof Actor) && Finisher.hides(entity);
    }
}
