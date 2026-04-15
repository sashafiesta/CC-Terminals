package com.sashafiesta.ccterminals;

import dan200.computercraft.shared.computer.terminal.TerminalState;
import dan200.computercraft.shared.network.container.ContainerData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record TerminalContainerData(boolean colour, TerminalState terminal) implements ContainerData {
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalContainerData> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.BOOL, TerminalContainerData::colour,
            TerminalState.STREAM_CODEC.cast(), TerminalContainerData::terminal,
            TerminalContainerData::new
        );

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        STREAM_CODEC.encode(buf, this);
    }
}
