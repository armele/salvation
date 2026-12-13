package com.deathfrog.salvationmod.network;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class ClientChunkCorruptionState
{
    private static final AtomicLong currentChunkKey = new AtomicLong(0L);
    private static final AtomicInteger targetCorruption = new AtomicInteger(0);
    private static final AtomicInteger smoothedCorruption = new AtomicInteger(0);
    private static volatile byte stageOrd = 0;
    private static volatile boolean biomeMutated = false;
    private static volatile boolean corruptionCloudsDimension = false;

    /**
     * Applies the latest server-authoritative corruption state for the client's current location.
     *
     * @param chunkKey the packed current chunk position
     * @param corruption the current chunk corruption value
     * @param stage the current dimension corruption-stage ordinal
     * @param mutated whether the current chunk has undergone corrupted-biome mutation
     * @param cloudsDimension whether the current dimension is tagged for corruption clouds
     */
    public static void update(final long chunkKey,
        final int corruption,
        final byte stage,
        final boolean mutated,
        final boolean cloudsDimension)
    {
        currentChunkKey.set(chunkKey);
        targetCorruption.set(corruption);
        stageOrd = stage;
        biomeMutated = mutated;
        corruptionCloudsDimension = cloudsDimension;
    }

    /** Call once per client tick to smooth transitions. */
    public static void clientTick()
    {
        final int t = targetCorruption.get();
        final int s = smoothedCorruption.get();

        // Simple exponential-ish smoothing (fast enough to feel responsive, slow enough to avoid flicker)
        final int next = s + (int) Math.signum(t - s) * Math.max(1, Math.abs(t - s) / 6);
        smoothedCorruption.set(next);
    }

    public static int getSmoothedCorruption()
    {
        return smoothedCorruption.get();
    }

    public static int getTargetCorruption()
    {
        return targetCorruption.get();
    }

    public static byte getStageOrd()
    {
        return stageOrd;
    }

    public static boolean isBiomeMutated()
    {
        return biomeMutated;
    }

    /**
     * Returns whether the server tagged the current dimension for corruption-cloud rendering.
     *
     * @return {@code true} when corruption clouds are allowed in the current dimension
     */
    public static boolean isCorruptionCloudsDimension()
    {
        return corruptionCloudsDimension;
    }
}
