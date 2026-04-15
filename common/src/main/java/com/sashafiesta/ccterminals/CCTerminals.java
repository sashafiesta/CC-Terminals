package com.sashafiesta.ccterminals;

import com.sashafiesta.ccterminals.network.TerminalInputPacket;
import com.sashafiesta.ccterminals.network.TerminalStatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class CCTerminals {
    public static final String MOD_ID = "ccterminals";
    public static final int DEFAULT_TERMINAL_WIDTH = 51;
    public static final int DEFAULT_TERMINAL_HEIGHT = 19;

    public static BiConsumer<ServerPlayer, TerminalStatePacket> sendToPlayer;
    public static Consumer<TerminalInputPacket> sendToServer;

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private CCTerminals() {}
}
