// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade;

import io.github.romaler444.grenade.compat.McoptIntegration;
import io.github.romaler444.grenade.firstpixel.FirstPixelActivation;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class GrenadeShadersClient implements ClientModInitializer {
    private static final System.Logger LOGGER = System.getLogger("Grenade Shaders");

    private static FirstPixelActivation firstPixel = FirstPixelActivation.OFF;

    public static boolean firstPixelArmed() {
        return firstPixel == FirstPixelActivation.READY;
    }

    @Override
    public void onInitializeClient() {
        var version = FabricLoader.getInstance().getModContainer(McoptIntegration.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString());
        var status = McoptIntegration.inspect(version);
        LOGGER.log(System.Logger.Level.INFO,
                "[Grenade Shaders] Fabric client initialized. mcopt: {0}. Metal passes inactive.",
                status);
        firstPixel = FirstPixelActivation.evaluate(Boolean.getBoolean("grenade.firstPixel"), status,
                System.getProperty("os.name", ""), System.getProperty("os.arch", ""));
        LOGGER.log(System.Logger.Level.INFO, "[Grenade Shaders] First Pixel {0}. Detected mcopt version: {1}.",
                firstPixel.message(), version.orElse("absent"));
    }
}
