package com.deathfrog.salvationmod;

import com.deathfrog.salvationmod.core.worldgen.CorruptedWaterFreezeFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures
{
    @SuppressWarnings("null")
    public static final DeferredRegister<Feature<?>> FEATURES =
        DeferredRegister.create(Registries.FEATURE, SalvationMod.MODID);

    public static final DeferredHolder<Feature<?>, CorruptedWaterFreezeFeature> CORRUPTED_WATER_FREEZE =
        FEATURES.register("corrupted_water_freeze",
            () -> new CorruptedWaterFreezeFeature(NoneFeatureConfiguration.CODEC));

    private ModFeatures()
    {
    }
}
