package com.sashafiesta.ccterminals.forge;

import com.sashafiesta.ccterminals.*;
import com.sashafiesta.ccterminals.client.TerminalScreen;
import com.sashafiesta.ccterminals.network.TerminalInputPacket;
import com.sashafiesta.ccterminals.network.TerminalStatePacket;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dan200.computercraft.shared.network.container.ContainerData;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CCTerminals.MOD_ID)
public class CCTerminalsForge {
    private static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(Registries.BLOCK, CCTerminals.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CCTerminals.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(Registries.ITEM, CCTerminals.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, CCTerminals.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CCTerminals.MOD_ID);

    private static final DeferredHolder<Block, TerminalBlock> TERMINAL_NORMAL = BLOCKS.register(
        "terminal_normal",
        () -> new TerminalBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f),
            CCTerminalsForge::getNormalBEType, false
        )
    );

    private static final DeferredHolder<Block, TerminalBlock> TERMINAL_ADVANCED = BLOCKS.register(
        "terminal_advanced",
        () -> new TerminalBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.0f),
            CCTerminalsForge::getAdvancedBEType, true
        )
    );

    @SuppressWarnings("ConstantConditions")
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TerminalBlockEntity>> TERMINAL_NORMAL_BE =
        BLOCK_ENTITIES.register("terminal_normal",
            () -> BlockEntityType.Builder.of(
                (pos, state) -> new TerminalBlockEntity(getNormalBEType(), pos, state, false),
                TERMINAL_NORMAL.get()
            ).build(null)
        );

    @SuppressWarnings("ConstantConditions")
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TerminalBlockEntity>> TERMINAL_ADVANCED_BE =
        BLOCK_ENTITIES.register("terminal_advanced",
            () -> BlockEntityType.Builder.of(
                (pos, state) -> new TerminalBlockEntity(getAdvancedBEType(), pos, state, true),
                TERMINAL_ADVANCED.get()
            ).build(null)
        );

    private static BlockEntityType<TerminalBlockEntity> getNormalBEType() {
        return TERMINAL_NORMAL_BE.get();
    }

    private static BlockEntityType<TerminalBlockEntity> getAdvancedBEType() {
        return TERMINAL_ADVANCED_BE.get();
    }

    private static final DeferredHolder<Item, BlockItem> TERMINAL_NORMAL_ITEM = ITEMS.register(
        "terminal_normal",
        () -> new BlockItem(TERMINAL_NORMAL.get(), new Item.Properties())
    );

    private static final DeferredHolder<Item, BlockItem> TERMINAL_ADVANCED_ITEM = ITEMS.register(
        "terminal_advanced",
        () -> new BlockItem(TERMINAL_ADVANCED.get(), new Item.Properties())
    );

    private static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<TerminalMenu>> TERMINAL_MENU =
        MENUS.register("terminal",
            () -> {
                var type = ContainerData.toType(TerminalContainerData.STREAM_CODEC, TerminalMenu::new);
                TerminalMenu.TYPE = type;
                return type;
            }
        );

    private static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register(
        "tab",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ccterminals"))
            .icon(() -> new ItemStack(TERMINAL_ADVANCED_ITEM.get()))
            .displayItems((params, output) -> {
                output.accept(TERMINAL_NORMAL_ITEM.get());
                output.accept(TERMINAL_ADVANCED_ITEM.get());
            })
            .build()
    );

    private static ModConfigSpec.IntValue terminalWidth;
    private static ModConfigSpec.IntValue terminalHeight;

    public CCTerminalsForge(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        TABS.register(modBus);

        var builder = new ModConfigSpec.Builder();
        builder.push("term_sizes").push("terminal");
        terminalWidth = builder
            .comment("Width of terminal")
            .defineInRange("width", 51, 1, 255);
        terminalHeight = builder
            .comment("Height of terminal")
            .defineInRange("height", 19, 1, 255);
        builder.pop(2);
        var spec = builder.build();

        container.registerConfig(ModConfig.Type.SERVER, spec);
        modBus.addListener(CCTerminalsForge::onConfigEvent);

        modBus.addListener(CCTerminalsForge::registerCapabilities);
        modBus.addListener(CCTerminalsForge::registerPayloads);
        modBus.addListener(CCTerminalsForge::registerScreens);

        CCTerminals.sendToPlayer = (player, packet) ->
            PacketDistributor.sendToPlayer(player, packet);
        CCTerminals.sendToServer = PacketDistributor::sendToServer;
    }

    private static void onConfigEvent(ModConfigEvent event) {
        if (event instanceof ModConfigEvent.Unloading) return;
        CCTerminalsConfig.setTerminalWidth(terminalWidth.get());
        CCTerminalsConfig.setTerminalHeight(terminalHeight.get());
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            PeripheralCapability.get(),
            TERMINAL_NORMAL_BE.get(),
            (be, direction) -> be.peripheral()
        );
        event.registerBlockEntity(
            PeripheralCapability.get(),
            TERMINAL_ADVANCED_BE.get(),
            (be, direction) -> be.peripheral()
        );
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(CCTerminals.MOD_ID);

        registrar.playToClient(
            TerminalStatePacket.TYPE,
            TerminalStatePacket.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(payload::handleClient)
        );

        registrar.playToServer(
            TerminalInputPacket.TYPE,
            TerminalInputPacket.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(
                () -> payload.handleServer((net.minecraft.server.level.ServerPlayer) context.player())
            )
        );
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(TERMINAL_MENU.get(), TerminalScreen::new);
    }
}
