package com.tozyx.notenoughrainsounds.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.tozyx.notenoughrainsounds.client.NotEnoughRainSoundsClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class FireworkAttachmentMixin {
    // Reuse the packet handler's entity. Never search the surrounding world for rockets.
    @Inject(method = "handleSetEntityData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/syncher/SynchedEntityData;assignValues(Ljava/util/List;)V",
            shift = At.Shift.AFTER))
    private void notenoughrainsounds$attachment(ClientboundSetEntityDataPacket packet, CallbackInfo ci,
                                                @Local Entity entity) {
        if (!(entity instanceof FireworkRocketEntity rocket) || rocket.tickCount != 0) return;
        var key = FireworkRocketAccessor.notenoughrainsounds$getAttachedTarget();
        var target = rocket.getEntityData().get(key);
        if (target.isEmpty()) return;
        for (var field : packet.packedItems()) {
            if (field.id() == key.id() && rocket.level().getEntity(target.getAsInt()) instanceof Player) {
                NotEnoughRainSoundsClient.recordElytraBoost(rocket);
                return;
            }
        }
    }
}
