package dev.finishers;

import com.mojang.math.Transformation;
import dev.finishers.mixin.DisplayInvoker;
import dev.finishers.mixin.ItemDisplayInvoker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A weapon buried in the victim's chest that moves with the body. */
final class StuckWeapon {
    private final Display.ItemDisplay display;
    private final Vector3f blade; // which way the item's tip points before rotating

    StuckWeapon(ClientLevel level, ItemStack stack, int id) {
        boolean trident = stack.getItem().toString().endsWith("trident");
        display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        display.setId(id);
        ItemDisplayInvoker item = (ItemDisplayInvoker) display;
        item.finishers$setItemStack(stack.copy());
        // The trident only has a flat sprite in some views; FIXED mirrors it.
        item.finishers$setItemTransform(trident ? ItemDisplayContext.FIXED : ItemDisplayContext.NONE);
        blade = new Vector3f(trident ? 1f : -1f, 1f, 0f).normalize();
        level.addEntity(display);
    }

    /** Places the weapon on the body for the given pose. */
    void follow(Vec3 feet, float yaw, float[] p) {
        float lean = (float) Math.toRadians(p[0]);
        float spin = (float) Math.toRadians(p[1]);
        float pivot = p[5];
        float back = pivot * (float) Math.sin(lean);
        float turn = (float) Math.toRadians(180f - yaw);

        // Same transform as the model: chest is 6 pixels below the neck.
        Vector3f chest = new Vector3f(0f, 6f, 0f).rotateX(lean).rotateY(spin).add(
                -back * (float) Math.sin(spin) - p[4],
                pivot - pivot * (float) Math.cos(lean) - p[2],
                -back * (float) Math.cos(spin) - p[3]);
        Vector3f at = new Vector3f(-chest.x, 24f - chest.y, chest.z).mul(0.9375f / 16f).rotateY(turn);
        Vector3f in = new Vector3f(0f, 0f, 1f).rotateX(lean).rotateY(spin);
        Vector3f dir = new Vector3f(-in.x, -in.y, in.z).rotateY(turn);

        display.setPos(feet.x + at.x - dir.x * 0.15, feet.y + at.y - dir.y * 0.15, feet.z + at.z - dir.z * 0.15);
        ((DisplayInvoker) display).finishers$setTransformation(new Transformation(
                new Vector3f(), new Quaternionf().rotationTo(blade, dir), new Vector3f(1f, 1f, 1f), new Quaternionf()));
    }

    void remove(ClientLevel level) {
        level.removeEntity(display.getId(), Entity.RemovalReason.DISCARDED);
    }
}
