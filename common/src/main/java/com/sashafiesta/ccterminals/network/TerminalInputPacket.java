package com.sashafiesta.ccterminals.network;

import com.sashafiesta.ccterminals.CCTerminals;
import com.sashafiesta.ccterminals.TerminalMenu;
import dan200.computercraft.core.util.StringUtil;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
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

    private static final InputType[] INPUT_TYPES = InputType.values();

    private static final StreamCodec<ByteBuf, InputType> INPUT_TYPE_CODEC =
        ByteBufCodecs.VAR_INT.map(TerminalInputPacket::inputTypeById, Enum::ordinal);

    public static final StreamCodec<ByteBuf, TerminalInputPacket> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalInputPacket::containerId,
            INPUT_TYPE_CODEC, TerminalInputPacket::inputType,
            ByteBufCodecs.VAR_INT, TerminalInputPacket::arg1,
            ByteBufCodecs.VAR_INT, TerminalInputPacket::arg2,
            ByteBufCodecs.VAR_INT, TerminalInputPacket::arg3,
            // The only text this carries is a paste, which the sending client has already
            // run through StringUtil.getClipboardString and so is never longer than
            // MAX_PASTE_LENGTH. Bounding the wire keeps a crafted packet from making the
            // server allocate the 32,767 characters the default string codec would allow.
            ByteBufCodecs.stringUtf8(StringUtil.MAX_PASTE_LENGTH), TerminalInputPacket::textArg,
            TerminalInputPacket::new
        );

    public TerminalInputPacket(int containerId, InputType inputType, int arg1, int arg2, int arg3) {
        this(containerId, inputType, arg1, arg2, arg3, "");
    }

    /**
     * Resolve an {@link InputType} ordinal off the wire.
     * <p>
     * Indexing {@code values()} unchecked turns a crafted ordinal into an
     * {@link ArrayIndexOutOfBoundsException} thrown from inside packet decoding, which the
     * netty pipeline treats as an unhandled fault and drops the sender's connection over.
     * A {@link DecoderException} is the protocol-level failure the pipeline expects, and is
     * what the vanilla codecs raise for malformed input.
     */
    private static InputType inputTypeById(int id) {
        if (id < 0 || id >= INPUT_TYPES.length) {
            throw new DecoderException("Unknown terminal input type: " + id);
        }
        return INPUT_TYPES[id];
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
            // The menu, not the block entity: it holds the server's view of what this viewer
            // has held down, and revalidates the arguments before they reach the peripheral.
            menu.handleInput(inputType, arg1, arg2, arg3, textArg);
        }
    }
}
