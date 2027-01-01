package dev.finishers.mixin;

import dev.finishers.Actor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses finisher actors. Player models and armour models both pass through here. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    // Models are shared, so undo whatever the last actor did.
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("HEAD"))
    private void finishers$reset(HumanoidRenderState state, CallbackInfo ci) {
        ((Model<?>) (Object) this).root().resetPose();
        finishers$scale(head, 1f);
        finishers$scale(leftArm, 1f);
        finishers$scale(rightArm, 1f);
        finishers$scale(body, 1f);
        finishers$scale(rightLeg, 1f);
        finishers$scale(leftLeg, 1f);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void finishers$pose(HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar)) return;
        Actor actor = Actor.ALL.get(avatar.id);
        if (actor == null) return;

        float age = state.ageInTicks;
        if (actor.limb != 0) {
            finishers$fly((Model<?>) (Object) this, actor.limb, age);
            return;
        }
        float[] p = actor.pose(age);
        float lean = (float) Math.toRadians(p[0]);
        float spin = (float) Math.toRadians(p[1]);
        float pivot = p[5];

        // Rotate the whole body around the pivot, then move it.
        ModelPart root = ((Model<?>) (Object) this).root();
        root.xRot = lean;
        root.yRot = spin;
        float back = pivot * (float) Math.sin(lean);
        root.x = -back * (float) Math.sin(spin) - p[4];
        root.y = pivot - pivot * (float) Math.cos(lean) - p[2];
        root.z = -back * (float) Math.cos(spin) - p[3];

        // The entity has already moved part of the way, so take that off the model.
        Vector3f moved = new Vector3f((float) (state.x - actor.home.x), (float) (state.y - actor.home.y),
                (float) (state.z - actor.home.z))
                .rotateY(-(float) Math.toRadians(180f - actor.facing))
                .mul(16f / 0.9375f);
        root.x += moved.x;
        root.y += moved.y;
        root.z -= moved.z;

        finishers$rotate(head, p[6], 0f);
        finishers$rotate(body, 0f, 0f);
        finishers$rotate(rightArm, p[7], p[8]);
        finishers$rotate(leftArm, p[9], p[10]);
        finishers$rotate(rightLeg, p[11], 0f);
        finishers$rotate(leftLeg, p[12], 0f);

        float[] before = actor.pose(Math.max(0f, age - 1.5f));
        float fling = Math.min(1f, Math.abs(p[1] - before[1]) / 60f);
        rightArm.zRot += fling * 1.1f;
        leftArm.zRot -= fling * 1.1f;
        rightLeg.zRot += fling * 0.3f;
        leftLeg.zRot -= fling * 0.3f;

        if (actor.aiming(age)) { // same arm angles the game uses for a drawn bow
            rightArm.yRot = -0.1f;
            leftArm.yRot = 0.5f;
        }

        if (actor.headGone(age)) finishers$scale(head, 0f);
        if (actor.armGone(age)) finishers$scale(leftArm, 0f);
        if (actor.rightArmGone(age)) finishers$scale(rightArm, 0f);
    }

    /** A severed arm: thrown outward, tumbling, then lying flat on the ground. */
    private void finishers$fly(Model<?> model, int limb, float age) {
        finishers$scale(head, 0f);
        finishers$scale(body, 0f);
        finishers$scale(rightLeg, 0f);
        finishers$scale(leftLeg, 0f);
        finishers$scale(limb == 1 ? leftArm : rightArm, 0f);

        ModelPart arm = limb == 1 ? rightArm : leftArm;
        float side = limb == 1 ? -1f : 1f; // the right arm is on negative x
        float time = Math.min(age, 16f);
        float height = Math.max(0f, 16f + 3.2f * time - 0.26f * time * time); // pixels above the feet
        arm.x = side * (5f + 1.8f * time);
        arm.y = 23f - height;
        arm.z = 0.8f * time;
        boolean landed = age >= 16f || height <= 0f;
        arm.xRot = landed ? (float) Math.PI / 2 : age * 0.9f;
        arm.yRot = landed ? side * 0.8f : 0f;
        arm.zRot = landed ? 0f : side * age * 0.4f;
    }

    private static void finishers$rotate(ModelPart part, float x, float z) {
        part.xRot = x;
        part.yRot = 0f;
        part.zRot = z;
    }

    private static void finishers$scale(ModelPart part, float scale) {
        part.xScale = part.yScale = part.zScale = scale;
    }
}
