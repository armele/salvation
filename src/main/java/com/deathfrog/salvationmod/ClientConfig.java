package com.deathfrog.salvationmod;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ClientConfig
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.ConfigValue<Boolean> corruptionDarknessOverlayEnabled;
    public static final ModConfigSpec.ConfigValue<Boolean> corruptionCloudsEnabled;

    static
    {
        BUILDER.push("accessibility");

        corruptionDarknessOverlayEnabled = BUILDER
            .comment("Enable the animated corruption darkness overlay. Disable this if the vignette, breathing pulse, or smoke motion causes discomfort.")
            .define("corruptionDarknessOverlayEnabled", true);

        corruptionCloudsEnabled = BUILDER
            .comment("Enable corruption cloud layers and their related atmospheric fog. This is independent of Minecraft's cloud graphics setting.")
            .define("corruptionCloudsEnabled", true);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }
}
