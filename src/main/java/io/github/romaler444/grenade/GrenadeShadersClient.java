// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade;

import io.github.romaler444.grenade.compat.McoptIntegration;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class GrenadeShadersClient implements ClientModInitializer {
    private static final System.Logger LOGGER = System.getLogger("Grenade Shaders");

    @Override
    public void onInitializeClient() {
        var version = FabricLoader.getInstance().getModContainer(McoptIntegration.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString());
        var status = McoptIntegration.inspect(version);
        LOGGER.log(System.Logger.Level.INFO,
                "[Grenade Shaders] Fabric client initialized. mcopt: {0}. Metal passes inactive.",
                status);
    }
}
