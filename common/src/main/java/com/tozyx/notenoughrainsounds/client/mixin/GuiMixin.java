package com.tozyx.notenoughrainsounds.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tozyx.notenoughrainsounds.client.audio.PauseRequestContext;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @WrapOperation(method = "setScreen", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/SoundManager;resume()V"))
    private void notenoughrainsounds$gameResume(SoundManager sounds, Operation<Void> original) {
        PauseRequestContext.game(() -> original.call(sounds));
    }
}
