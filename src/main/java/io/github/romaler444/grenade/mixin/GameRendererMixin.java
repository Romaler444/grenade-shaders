// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.mixin;

import io.github.romaler444.grenade.GrenadeShadersClient;
import io.github.romaler444.grenade.firstpixel.FirstPixel;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Unique
    private FirstPixel grenade$firstPixel;

    @Inject(method = "render3dHud(Lnet/minecraft/client/renderer/state/level/CameraRenderState;"
            + "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;"
            + "Lnet/minecraft/client/renderer/state/OptionsRenderState;Z)V", at = @At("HEAD"), require = 1)
    private void grenade$beforeHud(CallbackInfo callback) {
        if (grenade$firstPixel == null) {
            if (!GrenadeShadersClient.firstPixelArmed()) {
                return;
            }
            grenade$firstPixel = new FirstPixel();
        }
        grenade$firstPixel.draw(((GameRenderer) (Object) this).mainRenderTarget());
    }

    @Inject(method = "close()V", at = @At("HEAD"), require = 1)
    private void grenade$close(CallbackInfo callback) {
        if (grenade$firstPixel != null) {
            grenade$firstPixel.close();
            grenade$firstPixel = null;
        }
    }
}
