package com.deathfrog.salvationmod.network;

import com.deathfrog.salvationmod.SalvationMod;
import com.ldtteam.common.network.AbstractClientPlayMessage;
import com.ldtteam.common.network.PlayMessageType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ChunkCorruptionSyncMessage extends AbstractClientPlayMessage
{
    public static final PlayMessageType<?> TYPE = PlayMessageType.forClient(SalvationMod.MODID, "chunk_corruption", ChunkCorruptionSyncMessage::new);

    private final long chunkKey;   // ChunkPos#toLong()
    private final int corruption;  // 0..CORRUPTION_HARD_MAX
    private final byte stageOrd;   // optional, but handy for client tuning
    private final boolean biomeMutated;
    private final boolean corruptionCloudsDimension;

    /**
     * Creates a server-to-client corruption-state update.
     *
     * @param chunkKey the packed current chunk position
     * @param corruption the current chunk corruption value
     * @param stageOrd the current dimension corruption-stage ordinal
     * @param biomeMutated whether the current chunk has undergone corrupted-biome mutation
     * @param corruptionCloudsDimension whether the current dimension is tagged for corruption clouds
     */
    public ChunkCorruptionSyncMessage(final long chunkKey,
        final int corruption,
        final byte stageOrd,
        final boolean biomeMutated,
        final boolean corruptionCloudsDimension)
    {
        super(TYPE);
        this.chunkKey = chunkKey;
        this.corruption = corruption;
        this.stageOrd = stageOrd;
        this.biomeMutated = biomeMutated;
        this.corruptionCloudsDimension = corruptionCloudsDimension;
    }

    /**
     * Decodes a corruption-state update from the network.
     *
     * @param buf the packet buffer to read
     * @param type the registered play-message type supplied by the network framework
     */
    public ChunkCorruptionSyncMessage(final RegistryFriendlyByteBuf buf, final PlayMessageType<?> type)
    {
        super(buf, TYPE);
        this.chunkKey = buf.readLong();
        this.corruption = buf.readVarInt();
        this.stageOrd = buf.readByte();
        this.biomeMutated = buf.readBoolean();
        this.corruptionCloudsDimension = buf.readBoolean();
    }

    /** {@inheritDoc} */
    @Override
    public void toBytes(final RegistryFriendlyByteBuf buf)
    {
        buf.writeLong(chunkKey);
        buf.writeVarInt(corruption);
        buf.writeByte(stageOrd);
        buf.writeBoolean(biomeMutated);
        buf.writeBoolean(corruptionCloudsDimension);
    }

    /** {@inheritDoc} */
    @Override
    protected void onExecute(IPayloadContext arg0, Player arg1)
    {
        // Always run on client thread
        ClientChunkCorruptionState.update(chunkKey, corruption, stageOrd, biomeMutated, corruptionCloudsDimension);
    }
}
