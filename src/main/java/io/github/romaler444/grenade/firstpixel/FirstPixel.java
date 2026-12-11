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
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.Identifier;

public final class FirstPixel implements AutoCloseable {
    private static final System.Logger LOGGER = System.getLogger("Grenade Shaders");
    private static final String RESOURCES = "/assets/grenade_shaders/first_pixel/";
    private static final Identifier LOCATION = Identifier.fromNamespaceAndPath("grenade_shaders", "pipeline/first_pixel");
    private static final GpuFormat FORMAT = GpuFormat.RGBA8_UNORM;

    private Method metalEncoder;
    private Method inRenderPass;
    private CompiledRenderPipeline pipeline;
    private GpuDevice preparedDevice;
    private GpuTexture copy;
    private GpuTextureView copyView;
    private final FirstPixelSession session = new FirstPixelSession();
    private final Set<String> reportedWaits = new HashSet<>();

    public void draw(RenderTarget target) {
        if (!session.canDraw() || !RenderSystem.isOnRenderThread()) {
            return;
        }
        String step = "resolve MetalBridge";
        try {
            if (metalEncoder == null) {
                // Resolve only the audited public API, after the platform and Fabric guards.
                Class<?> bridge = Class.forName("mcopt.metal.MetalBridge", false, FirstPixel.class.getClassLoader());
                inRenderPass = bridge.getMethod("inRenderPass", Object.class);
                metalEncoder = bridge.getMethod("encoder", CommandEncoderBackend.class);
            }
            step = "inspect the active encoder and scene target";
            var device = RenderSystem.tryGetDevice();
            if (device == null || !(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder)) {
                reportWait("no RenderPearl frontend encoder");
                return;
            }
            Object backend = metalEncoder.invoke(null, encoder.backend());
            if (backend == null) {
                reportWait("mcopt Metal backend is inactive");
                return;
            }
            if ((boolean) inRenderPass.invoke(null, backend)) {
                reportWait("a render pass is still open before the HUD");
                return;
            }
            GpuTexture scene = target.getColorTexture();
            GpuTextureView output = target.getColorTextureView();
            if (scene == null || output == null || scene.isClosed() || output.isClosed()
                    || output.texture() != scene || output.baseMipLevel() != 0 || output.mipLevels() != 1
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
            step = "prepare pipeline and scene copy";
            if (preparedDevice != device) {
                releaseResources();
                preparedDevice = device;
            }
            if (pipeline == null) {
                step = "validate the dedicated MSL override";
                FirstPixelOverride.verify(System.getProperty("mcopt.metal.overrideMsl"), resource("probe.metal"));
                step = "compile the First Pixel pipeline";
                pipeline = compile(device);
            }
            step = "prepare the scene copy";
            if (copy == null || copy.getWidth(0) != width || copy.getHeight(0) != height) {
                closeCopy();
                copy = device.createTexture("Grenade First Pixel scene copy",
                        GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, FORMAT, width, height, 1, 1);
                copyView = device.createTextureView(copy);
            }
            var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            step = "record scene copy and draw";
            encoder.copyTextureToTexture(scene, copy, 0, 0, 0, 0, 0, width, height);
            // Load the world image so an aborted draw does not clear the scene.
            try (var pass = encoder.createRenderPass(() -> "Grenade First Pixel", output, Optional.empty())) {
                pass.setPipeline(pipeline);
                pass.setUniform("Scene", copyView, sampler);
                pass.draw(3, 1, 0, 0);
            }
            if (session.recordDraw()) {
                LOGGER.log(System.Logger.Level.INFO, "[Grenade Shaders] First Pixel draw recorded before the HUD.");
            }
        } catch (IOException | ReflectiveOperationException | LinkageError | RuntimeException error) {
            session.stop();
            try {
                releaseResources();
            } catch (RuntimeException | LinkageError cleanupError) {
                error.addSuppressed(cleanupError);
            }
            LOGGER.log(System.Logger.Level.WARNING,
                    "[Grenade Shaders] First Pixel halted during " + step + " for this renderer.", error);
        }
    }

    private void reportWait(String reason) {
        if (reportedWaits.add(reason)) {
            LOGGER.log(System.Logger.Level.INFO, "[Grenade Shaders] First Pixel skipped: " + reason);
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
        var oldView = copyView;
        var oldCopy = copy;
        copyView = null;
        copy = null;
        try {
            if (oldView != null) {
                oldView.close();
            }
        } finally {
            if (oldCopy != null) {
                oldCopy.close();
            }
        }
    }

    private void releaseResources() {
        var oldPipeline = pipeline;
        pipeline = null;
        preparedDevice = null;
        try {
            closeCopy();
        } finally {
            if (oldPipeline != null) {
                oldPipeline.close();
            }
        }
    }

    @Override
    public void close() {
        session.stop();
        try {
            releaseResources();
        } catch (RuntimeException | LinkageError error) {
            LOGGER.log(System.Logger.Level.WARNING, "[Grenade Shaders] First Pixel cleanup failed.", error);
        }
    }
}
