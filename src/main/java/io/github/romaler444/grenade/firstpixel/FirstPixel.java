// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.firstpixel;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import io.github.romaler444.grenade.compat.McoptIntegration;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public final class FirstPixel implements AutoCloseable {
    private static final System.Logger LOGGER = System.getLogger("Grenade Shaders");
    private static final String RESOURCES = "/assets/grenade_shaders/first_pixel/";
    private static final Identifier LOCATION = Identifier.fromNamespaceAndPath("grenade_shaders", "pipeline/first_pixel");
    private static final String OVERRIDE_FILE = "grenade_shaders_pipeline_first_pixel.fs.metal";
    private static final GpuFormat FORMAT = GpuFormat.RGBA8_UNORM;

    private Method metalEncoder;
    private Method inRenderPass;
    private CompiledRenderPipeline pipeline;
    private GpuDevice preparedDevice;
    private GpuTexture copy;
    private GpuTextureView copyView;
    private boolean disabled;
    private boolean reportedDraw;
    private boolean reportedWait;

    public static boolean requested() {
        if (!Boolean.getBoolean("grenade.firstPixel")
                || !System.getProperty("os.name", "").equals("Mac OS X")
                || !System.getProperty("os.arch", "").equals("aarch64")) {
            return false;
        }
        var version = FabricLoader.getInstance().getModContainer(McoptIntegration.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString());
        return McoptIntegration.inspect(version) == McoptIntegration.Status.TARGET_VERSION_PRESENT;
    }

    public void draw(RenderTarget target) {
        if (disabled || !RenderSystem.isOnRenderThread()) {
            return;
        }
        try {
            if (metalEncoder == null) {
                verifyOverride();
                // Resolve only the audited public API, after the platform and Fabric guards.
                Class<?> bridge = Class.forName("mcopt.metal.MetalBridge", false, FirstPixel.class.getClassLoader());
                inRenderPass = bridge.getMethod("inRenderPass", Object.class);
                metalEncoder = bridge.getMethod("encoder", CommandEncoderBackend.class);
            }
            var device = RenderSystem.tryGetDevice();
            if (device == null || !(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder)) {
                reportWait("no RenderPearl frontend encoder");
                return;
            }
            Object backend = metalEncoder.invoke(null, encoder.backend());
            if (backend == null || (boolean) inRenderPass.invoke(null, backend)) {
                reportWait("no Metal encoder at the pass boundary");
                return;
            }
            GpuTexture scene = target.getColorTexture();
            GpuTextureView output = target.getColorTextureView();
            if (scene == null || output == null || scene.isClosed() || output.isClosed()
                    || output.texture() != scene || output.baseMipLevel() != 0
                    || scene.getFormat() != FORMAT || scene.getDepthOrLayers() != 1
                    || (scene.usage() & GpuTexture.USAGE_COPY_SRC) == 0
                    || (scene.usage() & GpuTexture.USAGE_RENDER_ATTACHMENT) == 0) {
                reportWait("no compatible RGBA8_UNORM scene target");
                return;
            }
            int width = scene.getWidth(0);
            int height = scene.getHeight(0);
            if (width <= 0 || height <= 0 || output.getWidth(0) != width || output.getHeight(0) != height) {
                reportWait("invalid scene size");
                return;
            }
            if (preparedDevice != device) {
                close();
                preparedDevice = device;
            }
            if (pipeline == null) {
                pipeline = compile(device);
            }
            if (copy == null || copy.getWidth(0) != width || copy.getHeight(0) != height) {
                closeCopy();
                copy = device.createTexture("Grenade First Pixel scene copy",
                        GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, FORMAT, width, height, 1, 1);
                copyView = device.createTextureView(copy);
            }
            var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            encoder.copyTextureToTexture(scene, copy, 0, 0, 0, 0, 0, width, height);
            // Load the world image so an aborted draw does not clear the scene.
            try (var pass = encoder.createRenderPass(() -> "Grenade First Pixel", output, Optional.empty())) {
                pass.setPipeline(pipeline);
                pass.setUniform("Scene", copyView, sampler);
                pass.draw(3, 1, 0, 0);
            }
            if (!reportedDraw) {
                reportedDraw = true;
                LOGGER.log(System.Logger.Level.INFO, "[Grenade Shaders] First Pixel draw recorded before the HUD.");
            }
        } catch (IOException | ReflectiveOperationException | LinkageError | RuntimeException error) {
            disabled = true;
            LOGGER.log(System.Logger.Level.WARNING, "[Grenade Shaders] First Pixel disabled for this renderer.", error);
        }
    }

    private void reportWait(String reason) {
        if (!reportedWait) {
            reportedWait = true;
            LOGGER.log(System.Logger.Level.INFO, "[Grenade Shaders] First Pixel skipped: " + reason);
        }
    }

    private static void verifyOverride() throws IOException {
        String directory = System.getProperty("mcopt.metal.overrideMsl");
        if (directory == null || directory.isBlank()) {
            throw new IOException("Set mcopt.metal.overrideMsl to the dedicated First Pixel directory.");
        }
        Path root = Path.of(directory);
        Path override = root.resolve(OVERRIDE_FILE);
        try (var entries = Files.list(root)) {
            if (!entries.toList().equals(List.of(override))
                    || !Files.isRegularFile(override, LinkOption.NOFOLLOW_LINKS)
                    || !Arrays.equals(Files.readAllBytes(override), resource("probe.metal"))) {
                throw new IOException("The override directory must contain only the unmodified " + OVERRIDE_FILE);
            }
        }
    }

    private static byte[] resource(String name) throws IOException {
        try (var stream = FirstPixel.class.getResourceAsStream(RESOURCES + name)) {
            if (stream == null) {
                throw new IOException("Missing First Pixel resource " + name);
            }
            return stream.readAllBytes();
        }
    }

    private static CompiledRenderPipeline compile(GpuDevice device) throws IOException {
        var description = RenderPipeline.builder()
                .withLocation(LOCATION).withVertexShader(LOCATION).withFragmentShader(LOCATION)
                .withBindGroupLayout(BindGroupLayout.builder().withUniform("Scene", UniformType.COMBINED_IMAGE_SAMPLER).build())
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false)
                .withColorTargetState(new ColorTargetState(Optional.empty(), FORMAT, ColorTargetState.WRITE_ALL))
                .build();
        var vertex = new String(resource("probe.vsh"), StandardCharsets.UTF_8);
        var fragment = new String(resource("probe.fsh"), StandardCharsets.UTF_8);
        try (var source = new ShaderSource() {
            @Override
            public String getShader(Identifier id, ShaderType type) {
                if (!LOCATION.equals(id)) {
                    return null;
                }
                return type == ShaderType.VERTEX ? vertex : fragment;
            }

            @Override
            public CachedIncludeSource getInclude(Identifier id) {
                return null;
            }

            @Override
            public void close() {
                // In-memory sources.
            }
        }) {
            var compiled = device.compilePipeline(description, source, Runnable::run).join().finishCompile();
            if (compiled == null) {
                throw new IllegalStateException("RenderPearl did not produce the First Pixel pipeline.");
            }
            return compiled;
        }
    }

    private void closeCopy() {
        if (copyView != null) {
            copyView.close();
            copyView = null;
        }
        if (copy != null) {
            copy.close();
            copy = null;
        }
    }

    @Override
    public void close() {
        closeCopy();
        if (pipeline != null) {
            pipeline.close();
            pipeline = null;
        }
    }
}
