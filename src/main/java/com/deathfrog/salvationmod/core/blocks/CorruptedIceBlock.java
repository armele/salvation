package com.deathfrog.salvationmod.core.blocks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.deathfrog.mctradepost.api.util.NullnessBridge;
import com.deathfrog.salvationmod.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Ice formed from corrupted water. */
public class CorruptedIceBlock extends IceBlock
{
    public static final MapCodec<CorruptedIceBlock> CODEC = simpleCodec(CorruptedIceBlock::new);

    /**
     * Creates corrupted ice with the supplied block properties.
     *
     * @param properties block properties
     */
    public CorruptedIceBlock(final Properties properties)
    {
        super(properties);
    }

    /**
     * Returns the codec used to serialize this block.
     *
     * @return the corrupted ice codec
     */
    @Override
    public MapCodec<? extends CorruptedIceBlock> codec()
    {
        return CODEC;
    }

    /**
     * Applies vanilla ice harvesting behavior while restoring corrupted water when the block is not preserved.
     *
     * @param level level containing the block
     * @param player player harvesting the block
     * @param pos harvested block position
     * @param state harvested block state
     * @param blockEntity optional block entity at the harvested position
     * @param tool harvesting tool
     */
    @SuppressWarnings("null")
    @Override
    public void playerDestroy(final @Nonnull Level level,
        final @Nonnull Player player,
        final @Nonnull BlockPos pos,
        final @Nonnull BlockState state,
        @Nullable final BlockEntity blockEntity,
        final @Nonnull ItemStack tool)
    {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);

        if (level.getBlockState(pos).is(Blocks.WATER))
        {
            level.setBlockAndUpdate(pos, corruptedWater());
        }
    }

    /**
     * Performs the vanilla light-based melting check.
     *
     * @param state current block state
     * @param level server level containing the block
     * @param pos block position
     * @param random random source for the tick
     */
    @Override
    protected void randomTick(final @Nonnull BlockState state, final @Nonnull ServerLevel level, final @Nonnull BlockPos pos, final @Nonnull RandomSource random)
    {
        if (level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) > 11 - state.getLightBlock(level, pos))
        {
            melt(state, level, pos);
        }
    }

    /**
     * Melts this block into corrupted water, or removes it in ultra-warm dimensions.
     *
     * @param state current block state
     * @param level level containing the block
     * @param pos block position
     */
    @SuppressWarnings("null")
    @Override
    protected void melt(final @Nonnull BlockState state, final @Nonnull Level level, final @Nonnull BlockPos pos)
    {
        if (level.dimensionType().ultraWarm())
        {
            level.removeBlock(pos, false);
        }
        else
        {
            final BlockState waterState = corruptedWater();
            level.setBlockAndUpdate(pos, waterState);
            level.neighborChanged(pos, waterState.getBlock(), pos);
        }
    }

    private static @Nonnull BlockState corruptedWater()
    {
        return NullnessBridge.assumeNonnull(ModBlocks.CORRUPTED_WATER_BLOCK.get().defaultBlockState());
    }
}
