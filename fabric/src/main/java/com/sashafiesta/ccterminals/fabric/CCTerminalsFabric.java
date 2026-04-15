package com.sashafiesta.ccterminals.fabric;

import com.sashafiesta.ccterminals.*;
import com.sashafiesta.ccterminals.network.TerminalInputPacket;
import com.sashafiesta.ccterminals.network.TerminalStatePacket;
import dan200.computercraft.api.peripheral.PeripheralLookup;
import dan200.computercraft.shared.network.container.ContainerData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class CCTerminalsFabric implements ModInitializer {
    private static final net.minecraft.world.level.storage.LevelResource SERVERCONFIG =
        new net.minecraft.world.level.storage.LevelResource("serverconfig");

    public static Block TERMINAL_NORMAL;
    public static Block TERMINAL_ADVANCED;
    public static BlockEntityType<TerminalBlockEntity> TERMINAL_NORMAL_BE;
    public static BlockEntityType<TerminalBlockEntity> TERMINAL_ADVANCED_BE;
    public static Item TERMINAL_NORMAL_ITEM;
    public static Item TERMINAL_ADVANCED_ITEM;

    @Override
    public void onInitialize() {
        TERMINAL_NORMAL = Registry.register(
            BuiltInRegistries.BLOCK,
            CCTerminals.id("terminal_normal"),
            new TerminalBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f),
                () -> TERMINAL_NORMAL_BE, false
            )
        );

        TERMINAL_ADVANCED = Registry.register(
            BuiltInRegistries.BLOCK,
            CCTerminals.id("terminal_advanced"),
            new TerminalBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.0f),
                () -> TERMINAL_ADVANCED_BE, true
            )
        );

        TERMINAL_NORMAL_BE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            CCTerminals.id("terminal_normal"),
            BlockEntityType.Builder.of(
                (pos, state) -> new TerminalBlockEntity(TERMINAL_NORMAL_BE, pos, state, false),
                TERMINAL_NORMAL
            ).build()
        );

        TERMINAL_ADVANCED_BE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            CCTerminals.id("terminal_advanced"),
            BlockEntityType.Builder.of(
                (pos, state) -> new TerminalBlockEntity(TERMINAL_ADVANCED_BE, pos, state, true),
                TERMINAL_ADVANCED
            ).build()
        );

        TERMINAL_NORMAL_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            CCTerminals.id("terminal_normal"),
            new BlockItem(TERMINAL_NORMAL, new Item.Properties())
        );

        TERMINAL_ADVANCED_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            CCTerminals.id("terminal_advanced"),
            new BlockItem(TERMINAL_ADVANCED, new Item.Properties())
        );

        TerminalMenu.TYPE = Registry.register(
            BuiltInRegistries.MENU,
            CCTerminals.id("terminal"),
            ContainerData.toType(TerminalContainerData.STREAM_CODEC, TerminalMenu::new)
        );

        PeripheralLookup.get().registerForBlocks(
            (world, pos, state, be, direction) ->
                be instanceof TerminalBlockEntity t ? t.peripheral() : null,
            TERMINAL_NORMAL, TERMINAL_ADVANCED
        );

        PayloadTypeRegistry.playS2C().register(TerminalStatePacket.TYPE, TerminalStatePacket.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(TerminalInputPacket.TYPE, TerminalInputPacket.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(TerminalInputPacket.TYPE,
            (payload, context) -> context.server().execute(() -> payload.handleServer(context.player()))
        );

        CCTerminals.sendToPlayer = (player, packet) ->
            ServerPlayNetworking.send(player, packet);
        CCTerminals.sendToServer = packet -> {
            throw new UnsupportedOperationException("sendToServer should only be called on client");
        };

        Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            CCTerminals.id("tab"),
            FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.ccterminals"))
                .icon(() -> new ItemStack(TERMINAL_ADVANCED_ITEM))
                .displayItems((params, output) -> {
                    output.accept(TERMINAL_NORMAL_ITEM);
                    output.accept(TERMINAL_ADVANCED_ITEM);
                })
                .build()
        );

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            CCTerminalsConfig.load(
                server.getWorldPath(SERVERCONFIG).resolve("ccterminals-server.toml"),
                FabricLoader.getInstance().getConfigDir().resolve("ccterminals-server.toml")
            );
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            CCTerminalsConfig.unload();
        });
    }
}
