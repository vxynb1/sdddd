package dev.finishers.mixin;

import dev.finishers.Actor;
import dev.finishers.Hidden;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides the real players while their actors are performing. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void finishers$hide(E entity, Frustum frustum, double x, double y, double z,
                                                   CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Actor) {
            cir.setReturnValue(true); // a lying or flying body reaches outside its hitbox
        } else if (Hidden.is(entity)) {
            cir.setReturnValue(false);
        }
    }
}
