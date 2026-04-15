package com.sashafiesta.ccterminals.network;

import com.sashafiesta.ccterminals.CCTerminals;
import com.sashafiesta.ccterminals.TerminalMenu;
import dan200.computercraft.shared.computer.terminal.TerminalState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server-to-client packet: sends updated terminal state to GUI viewers.
 */
public record TerminalStatePacket(int containerId, TerminalState terminal) implements CustomPacketPayload {
    public static final Type<TerminalStatePacket> TYPE =
        new Type<>(CCTerminals.id("terminal_state"));

    public static final StreamCodec<FriendlyByteBuf, TerminalStatePacket> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerminalStatePacket::containerId,
            TerminalState.STREAM_CODEC, TerminalStatePacket::terminal,
            TerminalStatePacket::new
        );

    @Override
    public Type<TerminalStatePacket> type() {
        return TYPE;
    }

    /**
     * Handle this packet on the client. Called from platform-specific handler.
     */
    public void handleClient() {
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.containerMenu instanceof TerminalMenu menu
            && menu.containerId == containerId) {
            menu.updateTerminal(terminal);
        }
    }
}
