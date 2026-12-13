package com.deathfrog.salvationmod.client.corruptioneffects;

import com.deathfrog.salvationmod.ModTags;
import com.deathfrog.salvationmod.SalvationMod;
import com.mojang.blaze3d.shaders.FogShape;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = SalvationMod.MODID, value = Dist.CLIENT)
public final class CorruptedBiomeFogHandler
{
    private static final float FOG_RED = 0x5A / 255.0F;
    private static final float FOG_GREEN = 0x3F / 255.0F;
    private static final float FOG_BLUE = 0x63 / 255.0F;
    private static final float COLOR_BLEND = 0.55F;

    private CorruptedBiomeFogHandler()
    {
    }

    /**
     * Blends corrupted-biome and enabled corruption-cloud colors into the viewport fog.
     *
     * @param event the fog-color computation event
     */
    @SubscribeEvent
    public static void onComputeFogColor(final ViewportEvent.ComputeFogColor event)
    {
        final float cloudDensity = CorruptionCloudRenderer.getAtmosphericDensity();
        final boolean corruptedBiome = isCorruptedBiome(event.getCamera());
        if (!corruptedBiome && cloudDensity <= 0.001F)
        {
            return;
        }

        final float biomeBlend = corruptedBiome ? COLOR_BLEND : 0.0F;
        final float cloudBlend = cloudDensity * 0.24F;
        final float blend = Mth.clamp(biomeBlend + cloudBlend, 0.0F, 0.68F);
        final float cloudRed = Mth.lerp(cloudDensity, FOG_RED, 0.25F);
        final float cloudGreen = Mth.lerp(cloudDensity, FOG_GREEN, 0.20F);
        final float cloudBlue = Mth.lerp(cloudDensity, FOG_BLUE, 0.28F);

        event.setRed(Mth.lerp(blend, event.getRed(), cloudRed));
        event.setGreen(Mth.lerp(blend, event.getGreen(), cloudGreen));
        event.setBlue(Mth.lerp(blend, event.getBlue(), cloudBlue));
    }

    /**
     * Restricts fog distance for corrupted biomes and enabled corruption-cloud atmosphere.
     *
     * @param event the fog-distance render event
     */
    @SubscribeEvent
    public static void onRenderFog(final ViewportEvent.RenderFog event)
    {
        if (event.getType() != FogType.NONE)
        {
            return;
        }

        final float cloudDensity = CorruptionCloudRenderer.getAtmosphericDensity();
        final boolean corruptedBiome = isCorruptedBiome(event.getCamera());
        if (!corruptedBiome && cloudDensity <= 0.001F)
        {
            return;
        }

        final float farPlane = event.getFarPlaneDistance();
        final boolean skyFog = event.getMode() == FogRenderer.FogMode.FOG_SKY;
        final float biomeMultiplier = corruptedBiome ? (skyFog ? 0.70F : 0.48F) : 1.0F;
        final float cloudMultiplier = Mth.lerp(cloudDensity, 1.0F, skyFog ? 0.78F : 0.84F);
        final float maximumDistance = corruptedBiome ? (skyFog ? 144.0F : 96.0F) : farPlane;
        final float fogEnd = Math.min(farPlane * biomeMultiplier * cloudMultiplier, maximumDistance);

        event.setNearPlaneDistance(skyFog ? 0.0F : Math.min(fogEnd * 0.22F, 18.0F));
        event.setFarPlaneDistance(Math.max(fogEnd, skyFog ? 48.0F : 32.0F));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SuppressWarnings("null")
    private static boolean isCorruptedBiome(final Camera camera)
    {
        final Level level = camera.getEntity().level();
        final BlockPos pos = camera.getBlockPosition();
        return level.getBiome(pos).is(ModTags.Biomes.CORRUPTED_BIOMES);
    }
}
