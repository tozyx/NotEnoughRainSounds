package com.tozyx.notenoughrainsounds.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tozyx.notenoughrainsounds.client.NotEnoughRainSoundsClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FireworkParticles.Starter.class)
public abstract class FireworkParticlesMixin {
    // Both blast and twinkle calls keep their original coordinates, gain, pitch and delay flag.
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"),
            require = 2)
    private void notenoughrainsounds$distanceSound(ClientLevel level, double x, double y, double z,
            SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay,
            Operation<Void> original) {
        original.call(level, x, y, z, NotEnoughRainSoundsClient.fireworkSoundAtDistance(sound, x, y, z),
                source, volume, pitch, distanceDelay);
    }
}
