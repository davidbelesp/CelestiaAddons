package com.celestiaaddons.mixin.client;

import com.celestiaaddons.smp.features.FullBright;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightTexture.class)
public class LightmapTextureManagerMixin {

    @Redirect(
            method = "updateLightTexture",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"
            )
    )
    private Object forceGamma(OptionInstance<Double> instance) {
        if (instance == Minecraft.getInstance().options.gamma()) {
            if (FullBright.fullbright) {
                return 100.0;
            }
        }
        return instance.get();
    }

}
