package com.celestiaaddons.smp.features;

import com.celestiaaddons.CelestiaAddons;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.awt.*;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class BoxRenderer {

    // =================================================================================
    // Game Logic & State
    // =================================================================================

    @AllArgsConstructor
    public enum RenderMode {
        NONE(0, new Color(0, 0, 0, 0)),
        COPPER(10, new Color(236, 142, 103)),
        IRON(20, new Color(192, 192, 192)),
        GOLD(35, new Color(255, 230, 118)),
        EMERALD(50, new Color(80, 220, 100)),
        DIAMOND(100, new Color(100, 220, 255)),
        NETHERITE(150, new Color(185, 137, 236));

        @Getter private final int boxRadius;
        @Getter private final Color boxColor;
    }

    @Setter @Getter
    private static BlockPos centerPosition = BlockPos.ZERO;

    @Setter @Getter
    private static RenderMode renderMode = RenderMode.COPPER;

    public static void processClick(Level world, BlockHitResult hitResult) {
        BlockState interacted = world.getBlockState(hitResult.getBlockPos());

        if (getCenterPosition().equals(hitResult.getBlockPos())) {
//            setRenderMode(RenderMode.NONE);
//            setCenterPosition(BlockPos.ZERO);
            return;
        }

        // Note: Using defaultBlockState() in keys is generally okay, but be aware of block properties
        Map<BlockState, RenderMode> blockToRenderMode = Map.of(
                Blocks.RAW_COPPER_BLOCK.defaultBlockState(), RenderMode.COPPER,
                Blocks.RAW_IRON_BLOCK.defaultBlockState(), RenderMode.IRON,
                Blocks.RAW_GOLD_BLOCK.defaultBlockState(), RenderMode.GOLD,
                Blocks.EMERALD_BLOCK.defaultBlockState(), RenderMode.EMERALD,
                Blocks.DIAMOND_BLOCK.defaultBlockState(), RenderMode.DIAMOND,
                Blocks.NETHERITE_BLOCK.defaultBlockState(), RenderMode.NETHERITE
        );

        RenderMode mode = blockToRenderMode.get(interacted);
        if (mode != null) {
            setRenderMode(mode);
            setCenterPosition(hitResult.getBlockPos());
        }
    }

    // =================================================================================
    // Rendering Pipeline & Infrastructure
    // =================================================================================

    @Getter
    private static BoxRenderer instance;

    // Define the Pipeline
    private static final RenderPipeline FILLED = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(ResourceLocation.fromNamespaceAndPath(CelestiaAddons.MOD_ID, "pipeline/debug_filled_box_through_walls"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLE_STRIP)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withCull(false)
            .build()
    );

    private static final ByteBufferBuilder allocator = new ByteBufferBuilder(RenderType.SMALL_BUFFER_SIZE);
    private BufferBuilder buffer;

    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private MappableRingBuffer vertexBuffer;

    public static void onInitializeClient() {
        instance = new BoxRenderer();
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(instance::extractAndDrawWaypoint);
    }

    private void extractAndDrawWaypoint(WorldRenderContext context) {
        if (renderMode != RenderMode.NONE && centerPosition != null) {
            renderWaypoint(context);
            drawFilledThroughWalls(Minecraft.getInstance(), FILLED);
        }
    }

    private void renderWaypoint(WorldRenderContext context) {
        PoseStack matrices = context.matrices();
        Vec3 camera = context.worldState().cameraRenderState.pos;

        assert matrices != null;
        matrices.pushPose();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        if (buffer == null) {
            buffer = new BufferBuilder(allocator, FILLED.getVertexFormatMode(), FILLED.getVertexFormat());
        }

        float x = centerPosition.getX();
        float y = centerPosition.getY();
        float z = centerPosition.getZ();

        int radius = renderMode.getBoxRadius();

        Color c = renderMode.getBoxColor();
        float r = c.getRed() / 255f;
        float g = c.getGreen() / 255f;
        float b = c.getBlue() / 255f;
        float a = 0.3f;

        ShapeRenderer.addChainedFilledBoxVertices(
                matrices, buffer,
                x - radius, y - radius, z - radius,
                x + 1 + radius, y + 1 + radius, z + 1 + radius,
                r, g, b, a
        );

        matrices.popPose();
    }

    private void drawFilledThroughWalls(Minecraft client, @SuppressWarnings("SameParameterValue") RenderPipeline pipeline) {
        if (buffer == null) return;

        // Build the buffer
        MeshData builtBuffer = buffer.buildOrThrow();
        MeshData.DrawState drawParameters = builtBuffer.drawState();
        VertexFormat format = drawParameters.format();

        if (drawParameters.vertexCount() == 0) {
            builtBuffer.close();
            buffer = null;
            return;
        }

        GpuBuffer vertices = upload(drawParameters, format, builtBuffer);

        draw(client, pipeline, builtBuffer, drawParameters, vertices, format);

        vertexBuffer.rotate();
        buffer = null;
    }

    private GpuBuffer upload(MeshData.DrawState drawParameters, VertexFormat format, MeshData builtBuffer) {
        int vertexBufferSize = drawParameters.vertexCount() * format.getVertexSize();

        if (vertexBuffer == null || vertexBuffer.size() < vertexBufferSize) {
            vertexBuffer = new MappableRingBuffer(() -> CelestiaAddons.MOD_ID + " box renderer pipeline", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, vertexBufferSize);
        }

        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();

        try (GpuBuffer.MappedView mappedView = commandEncoder.mapBuffer(vertexBuffer.currentBuffer().slice(0, builtBuffer.vertexBuffer().remaining()), false, true)) {
            MemoryUtil.memCopy(builtBuffer.vertexBuffer(), mappedView.data());
        }

        return vertexBuffer.currentBuffer();
    }

    private static void draw(Minecraft client, RenderPipeline pipeline, MeshData builtBuffer, MeshData.DrawState drawParameters, GpuBuffer vertices, VertexFormat format) {
        GpuBuffer indices;
        VertexFormat.IndexType indexType;

        if (pipeline.getVertexFormatMode() == VertexFormat.Mode.QUADS) {
            builtBuffer.sortQuads(allocator, RenderSystem.getProjectionType().vertexSorting());
            indices = pipeline.getVertexFormat().uploadImmediateIndexBuffer(builtBuffer.indexBuffer());
            indexType = builtBuffer.drawState().indexType();
        } else {
            RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(pipeline.getVertexFormatMode());
            indices = shapeIndexBuffer.getBuffer(drawParameters.indexCount());
            indexType = shapeIndexBuffer.type();
        }

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, new Vector3f(), RenderSystem.getTextureMatrix(), 1f);

        try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(
                        () -> CelestiaAddons.MOD_ID + " box renderer pass",
                        client.getMainRenderTarget().getColorTextureView(),
                        OptionalInt.empty(),
                        client.getMainRenderTarget().getDepthTextureView(),
                        OptionalDouble.empty()
                )
        ) {

            renderPass.setPipeline(pipeline);

            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);

            renderPass.setVertexBuffer(0, vertices);
            renderPass.setIndexBuffer(indices, indexType);

            renderPass.drawIndexed(0 / format.getVertexSize(), 0, drawParameters.indexCount(), 1);
        }

        builtBuffer.close();
    }

    public void close() {
        allocator.close();

        if (vertexBuffer != null) {
            vertexBuffer.close();
            vertexBuffer = null;
        }
    }

}