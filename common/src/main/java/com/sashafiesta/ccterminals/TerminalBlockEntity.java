package com.sashafiesta.ccterminals;

import com.sashafiesta.ccterminals.compat.GraphicsCompat;
import com.sashafiesta.ccterminals.network.InputType;
import com.sashafiesta.ccterminals.network.TerminalStatePacket;
import dan200.computercraft.shared.ModRegistry;
import dan200.computercraft.shared.computer.core.TerminalSize;
import dan200.computercraft.shared.computer.terminal.NetworkedTerminal;
import dan200.computercraft.shared.computer.terminal.TerminalState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public class TerminalBlockEntity extends BlockEntity implements MenuProvider {
    private static final String NBT_WIDTH = "TermWidth";
    private static final String NBT_HEIGHT = "TermHeight";

    private final boolean colour;
    private NetworkedTerminal terminal;
    private @Nullable TerminalPeripheral peripheral;
    private final AtomicBoolean terminalChanged = new AtomicBoolean(false);
    private final Set<ServerPlayer> viewers = new HashSet<>();

    private int termWidth = CCTerminalsConfig.terminalWidth();
    private int termHeight = CCTerminalsConfig.terminalHeight();

    public TerminalBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean colour) {
        super(type, pos, state);
        this.colour = colour;
        this.terminal = new NetworkedTerminal(CCTerminalsConfig.terminalWidth(), CCTerminalsConfig.terminalHeight(), colour, () -> terminalChanged.set(true));
    }

    public boolean isColour() {
        return colour;
    }

    public int getTermWidth() {
        return termWidth;
    }

    public int getTermHeight() {
        return termHeight;
    }

    public NetworkedTerminal getTerminal() {
        return terminal;
    }

    private void resizeTerminal(int width, int height) {
        if (width == termWidth && height == termHeight) return;
        termWidth = width;
        termHeight = height;
        terminal = new NetworkedTerminal(termWidth, termHeight, colour, () -> terminalChanged.set(true));
        terminalChanged.set(true);
        // The size is persisted too, and a resize can happen outside serverTick - notably
        // when the block is placed from an item carrying a terminal_size component.
        // setChanged() is a no-op while level is null, so the loadAdditional call is free.
        setChanged();
    }

    public TerminalPeripheral peripheral() {
        if (peripheral == null) {
            peripheral = new TerminalPeripheral(this);
        }
        return peripheral;
    }


    public void addViewer(ServerPlayer player) {
        viewers.add(player);
    }

    public void removeViewer(ServerPlayer player) {
        viewers.remove(player);
    }


    public void serverTick() {
        viewers.removeIf(p -> p.hasDisconnected() || !(p.containerMenu instanceof TerminalMenu));

        if (terminalChanged.getAndSet(false)) {
            // saveAdditional persists the terminal, so a content change has to dirty the
            // chunk: ChunkMap.save early-returns on a chunk that is not marked unsaved, and
            // an unload then drops this block entity and re-reads the stale NBT on re-entry.
            // The change callback fires from the Lua ComputerThread and setChanged() touches
            // the level, so the flag is only ever consumed here, on the server thread. Doing
            // it per change rather than per tick keeps the dirty-tracking optimisation.
            setChanged();

            if (!viewers.isEmpty()) {
                // Marked as a broadcast so CC: Graphics, if present, diff-encodes and
                // rate-limits this frame instead of treating it as a viewer joining.
                TerminalState state;
                GraphicsCompat.beginBroadcast();
                try {
                    state = TerminalState.create(terminal);
                } finally {
                    GraphicsCompat.endBroadcast();
                }
                if (state != null) {
                    for (var viewer : viewers) {
                        if (viewer.containerMenu instanceof TerminalMenu menu) {
                            var p = new TerminalStatePacket(menu.containerId, state);
                            CCTerminals.sendToPlayer.accept(viewer, p);
                        }
                    }
                }
            }
        }

        var desiredState = terminal.getCursorBlink()
            ? TerminalDisplayState.BLINKING : TerminalDisplayState.ON;
        if (getBlockState().getValue(TerminalBlock.STATE) != desiredState) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(TerminalBlock.STATE, desiredState));
        }
    }


    public void handleInput(InputType type, int arg1, int arg2, int arg3, String textArg) {
        var periph = peripheral();
        switch (type) {
            case MOUSE_CLICK -> { if (colour) periph.fireEventWithSide("terminal_mouse_click", arg1, arg2, arg3); }
            case MOUSE_DRAG -> { if (colour) periph.fireEventWithSide("terminal_mouse_drag", arg1, arg2, arg3); }
            case MOUSE_UP -> { if (colour) periph.fireEventWithSide("terminal_mouse_up", arg1, arg2, arg3); }
            case MOUSE_SCROLL -> { if (colour) periph.fireEventWithSide("terminal_mouse_scroll", arg1, arg2, arg3); }
            case KEY_DOWN -> periph.fireEventWithSide("terminal_key", arg1, arg2 != 0);
            case KEY_UP -> periph.fireEventWithSide("terminal_key_up", arg1);
            case CHAR -> periph.fireEventWithSide("terminal_char", String.valueOf((char) arg1));
            case PASTE -> periph.fireEventWithSide("terminal_paste", textArg);
            case TERMINATE -> {}
        }
    }


    @Override
    public Component getDisplayName() {
        return Component.translatable(colour
            ? "block.ccterminals.terminal_advanced"
            : "block.ccterminals.terminal_normal");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        return new TerminalMenu(containerId, playerInv, this);
    }


    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        var size = componentInput.get(ModRegistry.DataComponents.TERMINAL_SIZE.get());
        if (size != null) {
            resizeTerminal(size.width(), size.height());
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        var defaultSize = new TerminalSize(CCTerminalsConfig.terminalWidth(), CCTerminalsConfig.terminalHeight());
        var currentSize = new TerminalSize(termWidth, termHeight);
        if (!currentSize.equals(defaultSize)) {
            builder.set(ModRegistry.DataComponents.TERMINAL_SIZE.get(), currentSize);
        }
    }


    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(NBT_WIDTH, termWidth);
        tag.putInt(NBT_HEIGHT, termHeight);
        terminal.writeToNBT(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(NBT_WIDTH) && tag.contains(NBT_HEIGHT)) {
            resizeTerminal(tag.getInt(NBT_WIDTH), tag.getInt(NBT_HEIGHT));
        }
        terminal.readFromNBT(tag);
    }
}
