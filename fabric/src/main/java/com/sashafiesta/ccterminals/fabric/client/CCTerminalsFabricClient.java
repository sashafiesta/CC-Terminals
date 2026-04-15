package com.sashafiesta.ccterminals.fabric.client;

import com.sashafiesta.ccterminals.CCTerminals;
import com.sashafiesta.ccterminals.TerminalMenu;
import com.sashafiesta.ccterminals.client.TerminalScreen;
import com.sashafiesta.ccterminals.network.TerminalStatePacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;

public class CCTerminalsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(TerminalMenu.TYPE, TerminalScreen::new);

        ClientPlayNetworking.registerGlobalReceiver(TerminalStatePacket.TYPE,
            (payload, context) -> context.client().execute(payload::handleClient)
        );

        CCTerminals.sendToServer = ClientPlayNetworking::send;
    }
}
