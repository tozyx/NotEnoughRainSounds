package com.tozyx.notenoughrainsounds.client.mixin;

import com.tozyx.notenoughrainsounds.client.NotEnoughRainSoundsClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Channel;
import com.tozyx.notenoughrainsounds.client.audio.RainFilterChannel;
import com.tozyx.notenoughrainsounds.client.weather.FilteredRainVoice;
import java.util.function.Consumer;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    // The common module sees vanilla's play(); NeoForge configures the channel in playWithoutEvent().
    @SuppressWarnings("UnresolvedMixinReference")
    @WrapOperation(
            method = {
                    "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
                    //NeoForge method
                    "playWithoutEvent(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;"
            },
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/ChannelAccess$ChannelHandle;execute(Ljava/util/function/Consumer;)V"),
            require = 1)
    private void notenoughrainsounds$bindFilter(ChannelAccess.ChannelHandle handle, Consumer<Channel> action,
            Operation<Void> original, SoundInstance instance) {
        if (instance instanceof FilteredRainVoice rain) {
            original.call(handle, (Consumer<Channel>) channel -> {
                ((RainFilterChannel) channel).notenoughrainsounds$bindRainFilter(rain.rainOcclusion());
                action.accept(channel);
            });
        } else {
            original.call(handle, action);
        }
    }

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void notenoughrainsounds$weather(SoundInstance instance, CallbackInfoReturnable<SoundEngine.PlayResult> callback) {
        SoundEngine.PlayResult result = NotEnoughRainSoundsClient.replaceWeatherSound(instance);
        if (result == null) result = NotEnoughRainSoundsClient.replaceFireworkSound(instance);
        if (result != null) callback.setReturnValue(result);
    }
}
