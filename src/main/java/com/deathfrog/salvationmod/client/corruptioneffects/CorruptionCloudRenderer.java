package com.deathfrog.salvationmod.client.corruptioneffects;

import java.io.IOException;
import java.io.InputStream;

import javax.annotation.Nonnull;

import org.joml.Matrix4f;

import com.deathfrog.salvationmod.ClientConfig;
import com.deathfrog.salvationmod.SalvationMod;
import com.deathfrog.salvationmod.core.engine.ChunkCorruptionSystem;
import com.deathfrog.salvationmod.network.ClientChunkCorruptionState;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Renders the stage-dependent corruption cloud layer and maintains its smoothed client state. */
@EventBusSubscriber(modid = SalvationMod.MODID, value = Dist.CLIENT)
public final class CorruptionCloudRenderer
{
    @SuppressWarnings("null")
    private static final @Nonnull ResourceLocation CLOUD_MASK_TEXTURE =
        ResourceLocation.fromNamespaceAndPath(SalvationMod.MODID, "textures/gui/corruption_cloudlayer.png");

    @SuppressWarnings("null")
    private static final @Nonnull ResourceLocation WHITE_TEXTURE =
        ResourceLocation.fromNamespaceAndPath("neoforge", "textures/white.png");

    @SuppressWarnings("null")
    private static final @Nonnull RenderType CLOUD_RENDER_TYPE = RenderType.entityTranslucent(WHITE_TEXTURE);
    private static final float CLOUD_CELL_SIZE = 12.0F;
    private static final float CLOUD_THICKNESS = 4.0F;
    private static final int CLOUD_RADIUS_CELLS = 28;
    private static final int CLOUD_ALPHA_THRESHOLD = 30;
    private static final float SECOND_LAYER_OFFSET = 12.0F;
    private static final float SECOND_LAYER_OPACITY_MULTIPLIER = 0.35F;
    private static final float DENSITY_EPSILON = 0.001F;
    private static final float DENSITY_SMOOTHING = 1.0F / 200.0F;
    private static final float HEIGHT_SMOOTHING = 1.0F / 800.0F;
    private static final float COLOR_SMOOTHING = 1.0F / 300.0F;

    private static final CloudProfile[] PROFILES = {
        new CloudProfile(175.0F, 0.0F, 0.50F, 0.55F, 0.50F, false),
        new CloudProfile(175.0F, 0.0F, 0.50F, 0.55F, 0.50F, false),
        new CloudProfile(175.0F, 0.07F, 0.43F, 0.50F, 0.39F, false),
        new CloudProfile(155.0F, 0.13F, 0.43F, 0.40F, 0.39F, false),
        new CloudProfile(130.0F, 0.20F, 0.39F, 0.31F, 0.38F, true),
        new CloudProfile(105.0F, 0.29F, 0.35F, 0.28F, 0.37F, true),
        new CloudProfile(85.0F, 0.38F, 0.29F, 0.21F, 0.32F, true)
    };

    private static float density;
    private static float height = PROFILES[0].height();
    private static float red = PROFILES[0].red();
    private static float green = PROFILES[0].green();
    private static float blue = PROFILES[0].blue();
    private static boolean secondLayer;
    private static ResourceKey<net.minecraft.world.level.Level> previousDimension;
    private static byte[] cloudMask;
    private static int cloudMaskWidth;
    private static int cloudMaskHeight;
    private static boolean cloudMaskLoadAttempted;

    private CorruptionCloudRenderer()
    {
    }

    static void clientTick(final Minecraft minecraft)
    {
        final ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || !ClientConfig.corruptionCloudsEnabled.get()
            || !ClientChunkCorruptionState.isCorruptionCloudsDimension())
        {
            density = approach(density, 0.0F, DENSITY_SMOOTHING);
            secondLayer = false;
            return;
        }

        final int stageOrdinal = Mth.clamp(ClientChunkCorruptionState.getStageOrd(), 0, PROFILES.length - 1);
        final CloudProfile profile = PROFILES[stageOrdinal];
        final float localCorruption = Mth.clamp(
            ClientChunkCorruptionState.getSmoothedCorruption() / (float) ChunkCorruptionSystem.BIOME_CONVERSION_THRESHOLD,
            0.0F,
            1.0F);
        final float localMultiplier = Mth.lerp(localCorruption, 0.55F, 1.0F);
        final float weatherMultiplier = 1.0F + level.getRainLevel(1.0F) * 0.12F + level.getThunderLevel(1.0F) * 0.10F;
        final float targetDensity = Mth.clamp(profile.opacity() * localMultiplier * weatherMultiplier, 0.0F, 0.62F);

        if (!level.dimension().equals(previousDimension))
        {
            previousDimension = level.dimension();
            density = 0.0F;
            height = profile.height();
            red = profile.red();
            green = profile.green();
            blue = profile.blue();
        }

        density = approach(density, targetDensity, DENSITY_SMOOTHING);
        height = approach(height, profile.height(), HEIGHT_SMOOTHING);
        red = approach(red, profile.red(), COLOR_SMOOTHING);
        green = approach(green, profile.green(), COLOR_SMOOTHING);
        blue = approach(blue, profile.blue(), COLOR_SMOOTHING);
        secondLayer = profile.secondLayer();
    }

    static float getAtmosphericDensity()
    {
        return ClientConfig.corruptionCloudsEnabled.get() ? density : 0.0F;
    }

    /**
     * Renders corruption clouds after world particles and before vanilla clouds, independently of Minecraft's vanilla cloud option.
     *
     * @param event the level render-stage event
     */
    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event)
    {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || density <= DENSITY_EPSILON || !ClientConfig.corruptionCloudsEnabled.get())
        {
            return;
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null || !ClientChunkCorruptionState.isCorruptionCloudsDimension())
        {
            return;
        }

        final Camera camera = event.getCamera();
        final double cameraY = camera.getPosition().y;
        final float proximity = Mth.clamp((float) Math.abs(cameraY - height) / 16.0F, 0.20F, 1.0F);
        final float aboveMultiplier = cameraY > height ? 0.82F : 1.0F;
        final float visibleDensity = density * proximity * aboveMultiplier;
        if (visibleDensity <= DENSITY_EPSILON)
        {
            return;
        }

        final float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final float time = (level.getGameTime() + partialTick) / 20.0F;
        if (!ensureCloudMask(minecraft))
        {
            return;
        }
        final PoseStack poseStack = event.getPoseStack();
        final MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        final VertexConsumer vertices = buffers.getBuffer(CLOUD_RENDER_TYPE);

        poseStack.pushPose();
        poseStack.translate(-camera.getPosition().x, -cameraY, -camera.getPosition().z);
        renderVolume(vertices, poseStack.last(), camera, height, time * 0.75F, time * 0.30F,
            visibleDensity, red, green, blue, 0, 0);
        if (secondLayer)
        {
            renderVolume(vertices, poseStack.last(), camera, height + SECOND_LAYER_OFFSET, -time * 0.42F, time * 0.58F,
                visibleDensity * SECOND_LAYER_OPACITY_MULTIPLIER, red * 0.88F, green * 0.88F, blue * 0.92F, 73, 131);
        }
        poseStack.popPose();
        buffers.endBatch(CLOUD_RENDER_TYPE);
    }

    @SuppressWarnings("null")
    private static void renderVolume(final VertexConsumer vertices,
        final PoseStack.Pose pose,
        final Camera camera,
        final float bottomY,
        final float motionX,
        final float motionZ,
        final float opacity,
        final float colorRed,
        final float colorGreen,
        final float colorBlue,
        final int sampleOffsetX,
        final int sampleOffsetZ)
    {
        final int centerCellX = Mth.floor((camera.getPosition().x + motionX) / CLOUD_CELL_SIZE);
        final int centerCellZ = Mth.floor((camera.getPosition().z + motionZ) / CLOUD_CELL_SIZE);
        final int topColor = color(colorRed, colorGreen, colorBlue, opacity);
        final int bottomColor = color(colorRed * 0.68F, colorGreen * 0.68F, colorBlue * 0.72F, opacity);
        final int xSideColor = color(colorRed * 0.84F, colorGreen * 0.84F, colorBlue * 0.88F, opacity);
        final int zSideColor = color(colorRed * 0.76F, colorGreen * 0.76F, colorBlue * 0.82F, opacity);

        for (int cellZ = centerCellZ - CLOUD_RADIUS_CELLS; cellZ <= centerCellZ + CLOUD_RADIUS_CELLS; cellZ++)
        {
            for (int cellX = centerCellX - CLOUD_RADIUS_CELLS; cellX <= centerCellX + CLOUD_RADIUS_CELLS; cellX++)
            {
                if (!isOccupied(cellX, cellZ, sampleOffsetX, sampleOffsetZ))
                {
                    continue;
                }

                final float minimumX = cellX * CLOUD_CELL_SIZE - motionX;
                final float maximumX = minimumX + CLOUD_CELL_SIZE;
                final float minimumZ = cellZ * CLOUD_CELL_SIZE - motionZ;
                final float maximumZ = minimumZ + CLOUD_CELL_SIZE;
                final float topY = bottomY + CLOUD_THICKNESS;
                final float u = (Math.floorMod(cellX + sampleOffsetX, cloudMaskWidth) + 0.5F) / cloudMaskWidth;
                final float v = (Math.floorMod(cellZ + sampleOffsetZ, cloudMaskHeight) + 0.5F) / cloudMaskHeight;
                final Matrix4f matrix = pose.pose();

                addHorizontalFace(vertices, matrix, minimumX, maximumX, topY, minimumZ, maximumZ, u, v, topColor, true);
                addHorizontalFace(vertices, matrix, minimumX, maximumX, bottomY, minimumZ, maximumZ, u, v, bottomColor, false);
                if (!isOccupied(cellX - 1, cellZ, sampleOffsetX, sampleOffsetZ))
                {
                    addXFace(vertices, matrix, minimumX, bottomY, topY, minimumZ, maximumZ, u, v, xSideColor, false);
                }
                if (!isOccupied(cellX + 1, cellZ, sampleOffsetX, sampleOffsetZ))
                {
                    addXFace(vertices, matrix, maximumX, bottomY, topY, minimumZ, maximumZ, u, v, xSideColor, true);
                }
                if (!isOccupied(cellX, cellZ - 1, sampleOffsetX, sampleOffsetZ))
                {
                    addZFace(vertices, matrix, minimumX, maximumX, bottomY, topY, minimumZ, u, v, zSideColor, false);
                }
                if (!isOccupied(cellX, cellZ + 1, sampleOffsetX, sampleOffsetZ))
                {
                    addZFace(vertices, matrix, minimumX, maximumX, bottomY, topY, maximumZ, u, v, zSideColor, true);
                }
            }
        }
    }

    private static void addHorizontalFace(final VertexConsumer vertices,
        final @Nonnull Matrix4f pose,
        final float minimumX,
        final float maximumX,
        final float y,
        final float minimumZ,
        final float maximumZ,
        final float u,
        final float v,
        final int packedColor,
        final boolean top)
    {
        final float normalY = top ? 1.0F : -1.0F;
        if (top)
        {
            addVertex(vertices, pose, minimumX, y, maximumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
            addVertex(vertices, pose, maximumX, y, maximumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
            addVertex(vertices, pose, maximumX, y, minimumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
            addVertex(vertices, pose, minimumX, y, minimumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
        }
        else
        {
            addVertex(vertices, pose, minimumX, y, minimumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
            addVertex(vertices, pose, maximumX, y, minimumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
            addVertex(vertices, pose, maximumX, y, maximumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
            addVertex(vertices, pose, minimumX, y, maximumZ, u, v, packedColor, 0.0F, normalY, 0.0F);
        }
    }

    private static void addXFace(final VertexConsumer vertices,
        final @Nonnull Matrix4f pose,
        final float x,
        final float bottomY,
        final float topY,
        final float minimumZ,
        final float maximumZ,
        final float u,
        final float v,
        final int packedColor,
        final boolean east)
    {
        final float normalX = east ? 1.0F : -1.0F;
        if (east)
        {
            addVertex(vertices, pose, x, bottomY, minimumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
            addVertex(vertices, pose, x, topY, minimumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
            addVertex(vertices, pose, x, topY, maximumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
            addVertex(vertices, pose, x, bottomY, maximumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
        }
        else
        {
            addVertex(vertices, pose, x, bottomY, maximumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
            addVertex(vertices, pose, x, topY, maximumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
            addVertex(vertices, pose, x, topY, minimumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
            addVertex(vertices, pose, x, bottomY, minimumZ, u, v, packedColor, normalX, 0.0F, 0.0F);
        }
    }

    private static void addZFace(final VertexConsumer vertices,
        final @Nonnull Matrix4f pose,
        final float minimumX,
        final float maximumX,
        final float bottomY,
        final float topY,
        final float z,
        final float u,
        final float v,
        final int packedColor,
        final boolean south)
    {
        final float normalZ = south ? 1.0F : -1.0F;
        if (south)
        {
            addVertex(vertices, pose, maximumX, bottomY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
            addVertex(vertices, pose, maximumX, topY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
            addVertex(vertices, pose, minimumX, topY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
            addVertex(vertices, pose, minimumX, bottomY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
        }
        else
        {
            addVertex(vertices, pose, minimumX, bottomY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
            addVertex(vertices, pose, minimumX, topY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
            addVertex(vertices, pose, maximumX, topY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
            addVertex(vertices, pose, maximumX, bottomY, z, u, v, packedColor, 0.0F, 0.0F, normalZ);
        }
    }

    private static void addVertex(final VertexConsumer vertices,
        final @Nonnull Matrix4f pose,
        final float x,
        final float y,
        final float z,
        final float u,
        final float v,
        final int packedColor,
        final float normalX,
        final float normalY,
        final float normalZ)
    {
        vertices.addVertex(pose, x, y, z)
            .setColor(packedColor)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(normalX, normalY, normalZ);
    }

    private static boolean isOccupied(final int cellX, final int cellZ, final int sampleOffsetX, final int sampleOffsetZ)
    {
        final int sampleX = Math.floorMod(cellX + sampleOffsetX, cloudMaskWidth);
        final int sampleZ = Math.floorMod(cellZ + sampleOffsetZ, cloudMaskHeight);
        return Byte.toUnsignedInt(cloudMask[sampleX + sampleZ * cloudMaskWidth]) >= CLOUD_ALPHA_THRESHOLD;
    }

    @SuppressWarnings("null")
    private static boolean ensureCloudMask(final Minecraft minecraft)
    {
        if (cloudMask != null)
        {
            return true;
        }
        if (cloudMaskLoadAttempted)
        {
            return false;
        }

        cloudMaskLoadAttempted = true;
        final Resource resource = minecraft.getResourceManager().getResource(CLOUD_MASK_TEXTURE).orElse(null);
        if (resource == null)
        {
            SalvationMod.LOGGER.error("Unable to load corruption cloud mask {}", CLOUD_MASK_TEXTURE);
            return false;
        }

        try (InputStream stream = resource.open(); NativeImage image = NativeImage.read(stream))
        {
            cloudMaskWidth = image.getWidth();
            cloudMaskHeight = image.getHeight();
            cloudMask = new byte[cloudMaskWidth * cloudMaskHeight];
            for (int y = 0; y < cloudMaskHeight; y++)
            {
                for (int x = 0; x < cloudMaskWidth; x++)
                {
                    cloudMask[x + y * cloudMaskWidth] = image.getLuminanceOrAlpha(x, y);
                }
            }
            return true;
        }
        catch (IOException exception)
        {
            SalvationMod.LOGGER.error("Unable to read corruption cloud mask {}", CLOUD_MASK_TEXTURE, exception);
            return false;
        }
    }

    private static float approach(final float current, final float target, final float step)
    {
        return Mth.lerp(step, current, target);
    }

    private static int color(final float colorRed, final float colorGreen, final float colorBlue, final float alpha)
    {
        final int redChannel = Mth.clamp((int) (colorRed * 255.0F), 0, 255);
        final int greenChannel = Mth.clamp((int) (colorGreen * 255.0F), 0, 255);
        final int blueChannel = Mth.clamp((int) (colorBlue * 255.0F), 0, 255);
        final int alphaChannel = Mth.clamp((int) (alpha * 255.0F), 0, 255);
        return alphaChannel << 24 | redChannel << 16 | greenChannel << 8 | blueChannel;
    }

    private record CloudProfile(float height, float opacity, float red, float green, float blue, boolean secondLayer)
    {
    }
}
