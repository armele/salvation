package com.deathfrog.salvationmod.core.blocks;

import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.deathfrog.mctradepost.api.util.NullnessBridge;
import com.deathfrog.salvationmod.ModBlocks;
import com.deathfrog.salvationmod.ModFluids;
import com.deathfrog.salvationmod.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

public class CorruptedWaterBlock extends LiquidBlock
{
    public CorruptedWaterBlock(FlowingFluid fluid, Properties properties)
    {
        super(fluid, properties);
    }

    /**
     * Called when a player picks up the block.
     * @param player the player picking up the block, or null if it was not a player
     * @param level the level accessor for the block
     * @param pos the position of the block
     * @param state the block state of the block
     * @return an ItemStack containing the block, or ItemStack.EMPTY if the block should not be picked up
     */
    @Nonnull
    @Override
    public ItemStack pickupBlock(@Nullable Player player, @Nonnull LevelAccessor level, @Nonnull BlockPos pos, @Nonnull BlockState state)
    {
        FluidState fluidState = state.getFluidState();
        if (fluidState.isSource())
        {
            level.setBlock(pos, NullnessBridge.assumeNonnull(Blocks.AIR.defaultBlockState()), 11);
            return new ItemStack(NullnessBridge.assumeNonnull(ModItems.CORRUPTED_WATER_BUCKET.get()));
        }
        return NullnessBridge.assumeNonnull(ItemStack.EMPTY);
    }

    /**
     * Returns the sound event to play when the block is picked up by a player.
     * By default, this is SoundEvents.BUCKET_FILL, matching vanilla water behavior.
     * @return the sound event to play when the block is picked up by a player
     */
    @Override
    public Optional<SoundEvent> getPickupSound() 
    {
        return Optional.of(SoundEvents.BUCKET_FILL);
    }

    /**
     * Limits random block ticks to corrupted-water source blocks.
     *
     * @param state corrupted-water block state
     * @return {@code true} when the state contains a source fluid
     */
    @Override
    protected boolean isRandomlyTicking(final @Nonnull BlockState state)
    {
        return state.getFluidState().isSource();
    }

    /**
     * Freezes source blocks of corrupted water using vanilla's biome, height, light, and edge rules.
     *
     * @param state current corrupted-water block state
     * @param level server level containing the block
     * @param pos block position
     * @param random random source for the tick
     */
    @SuppressWarnings("null")
    @Override
    protected void randomTick(final @Nonnull BlockState state, final @Nonnull ServerLevel level, final @Nonnull BlockPos pos, final @Nonnull RandomSource random)
    {
        if (shouldFreeze(level, pos, true))
        {
            level.setBlockAndUpdate(pos, ModBlocks.CORRUPTED_ICE.get().defaultBlockState());
        }
    }

    /**
     * Tests whether corrupted water may freeze at a position using the same environmental checks as vanilla water.
     *
     * @param level level containing the water
     * @param water water position
     * @param mustBeAtEdge whether a fully surrounded source block must remain liquid
     * @return {@code true} when a corrupted-water source may freeze
     */
    @SuppressWarnings("null")
    public static boolean shouldFreeze(final LevelReader level, final @Nonnull BlockPos water, final boolean mustBeAtEdge)
    {
        if (level.getBiome(water).value().warmEnoughToRain(water))
        {
            return false;
        }

        if (water.getY() < level.getMinBuildHeight()
            || water.getY() >= level.getMaxBuildHeight()
            || level.getBrightness(LightLayer.BLOCK, water) >= 10)
        {
            return false;
        }

        final BlockState blockState = level.getBlockState(water);
        final FluidState fluidState = level.getFluidState(water);
        if (fluidState.getType() != ModFluids.CORRUPTED_WATER_SOURCE.get()
            || !(blockState.getBlock() instanceof LiquidBlock))
        {
            return false;
        }

        if (!mustBeAtEdge)
        {
            return true;
        }

        final boolean surrounded = level.isWaterAt(water.west())
            && level.isWaterAt(water.east())
            && level.isWaterAt(water.north())
            && level.isWaterAt(water.south());
        return !surrounded;
    }
}
