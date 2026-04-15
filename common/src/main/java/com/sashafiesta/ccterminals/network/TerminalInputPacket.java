package com.sashafiesta.ccterminals.network;

import com.sashafiesta.ccterminals.CCTerminals;
import com.sashafiesta.ccterminals.TerminalMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet: sends input events from the terminal GUI.
 */
public record TerminalInputPacket(
    int containerId,
    InputType inputType,
    int arg1,
    int arg2,
    int arg3,
    String textArg
) implements CustomPacketPayload {
    public static final Type<TerminalInputPacket> TYPE =
        new Type<>(CCTerminals.id("terminal_input"));

    private static final StreamCodec<ByteBuf, InputType> INPUT_TYPE_CODEC =
        ByteBufCodecs.VAR_INT.map(i -> InputType.values()[i], Enum::ordinal);

    public static final StreamCodec<ByteBuf, TerminalInputPacket> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalInputPacket::containerId,
            INPUT_TYPE_CODEC, TerminalInputPacket::inputType,
            ByteBufCodecs.VAR_INT, TerminalInputPacket::arg1,
            ByteBufCodecs.VAR_INT, TerminalInputPacket::arg2,
            ByteBufCodecs.VAR_INT, TerminalInputPacket::arg3,
            ByteBufCodecs.STRING_UTF8, TerminalInputPacket::textArg,
            TerminalInputPacket::new
        );

    public TerminalInputPacket(int containerId, InputType inputType, int arg1, int arg2, int arg3) {
        this(containerId, inputType, arg1, arg2, arg3, "");
    }

    @Override
    public Type<TerminalInputPacket> type() {
        return TYPE;
    }

    /**
     * Handle this packet on the server. Called from platform-specific handler.
     */
    public void handleServer(ServerPlayer player) {
        if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == containerId) {
            var be = menu.getBlockEntity();
            if (be != null) {
                be.handleInput(inputType, arg1, arg2, arg3, textArg);
            }
        }
    }
}
