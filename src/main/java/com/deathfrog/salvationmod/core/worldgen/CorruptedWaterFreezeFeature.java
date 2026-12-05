package com.deathfrog.salvationmod.core.worldgen;

import javax.annotation.Nonnull;

import com.deathfrog.salvationmod.ModBlocks;
import com.deathfrog.salvationmod.core.blocks.CorruptedWaterBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Freezes exposed corrupted water during top-layer world generation. */
public class CorruptedWaterFreezeFeature extends Feature<NoneFeatureConfiguration>
{
    /**
     * Creates the corrupted-water freezing feature.
     *
     * @param codec codec for the feature configuration
     */
    public CorruptedWaterFreezeFeature(final Codec<NoneFeatureConfiguration> codec)
    {
        super(codec);
    }

    /**
     * Applies vanilla-like freezing checks to the top fluid block in every column of a generated chunk.
     *
     * @param context feature placement context
     * @return {@code true} after all columns have been checked
     */
    @SuppressWarnings("null")
    @Override
    public boolean place(final @Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context)
    {
        final WorldGenLevel level = context.level();
        final BlockPos origin = context.origin();
        final BlockPos.MutableBlockPos waterPos = new BlockPos.MutableBlockPos();

        for (int xOffset = 0; xOffset < 16; xOffset++)
        {
            for (int zOffset = 0; zOffset < 16; zOffset++)
            {
                final int x = origin.getX() + xOffset;
                final int z = origin.getZ() + zOffset;
                final int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                waterPos.set(x, surfaceY, z).move(Direction.DOWN);

                if (CorruptedWaterBlock.shouldFreeze(level, waterPos, false))
                {
                    level.setBlock(waterPos, ModBlocks.CORRUPTED_ICE.get().defaultBlockState(), 2);
                }
            }
        }

        return true;
    }
}
