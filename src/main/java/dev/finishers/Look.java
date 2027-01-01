package dev.finishers;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;

/**
 * A player's avatar: skin and gear. Saved while they are alive, because by the
 * time they die the server may have cleared their items or removed them.
 */
record Look(GameProfile profile, PlayerSkin skin, Map<EquipmentSlot, ItemStack> gear) {
    static final Map<Integer, Look> REMEMBERED = new HashMap<>();

    static Look of(AbstractClientPlayer player) {
        Map<EquipmentSlot, ItemStack> gear = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            gear.put(slot, player.getItemBySlot(slot).copy());
        }
        return new Look(player.getGameProfile(), player.getSkin(), gear);
    }
}
