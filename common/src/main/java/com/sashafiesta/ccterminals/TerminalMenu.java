package com.sashafiesta.ccterminals;

import dan200.computercraft.shared.computer.terminal.NetworkedTerminal;
import dan200.computercraft.shared.computer.terminal.TerminalState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class TerminalMenu extends AbstractContainerMenu {
    public static @Nullable MenuType<TerminalMenu> TYPE;

    private final @Nullable TerminalBlockEntity blockEntity;
    private final @Nullable NetworkedTerminal clientTerminal;
    private final boolean colour;

    /**
     * Server constructor.
     */
    public TerminalMenu(int containerId, Inventory playerInv, TerminalBlockEntity blockEntity) {
        super(TYPE, containerId);
        this.blockEntity = blockEntity;
        this.clientTerminal = null;
        this.colour = blockEntity.isColour();

        if (playerInv.player instanceof ServerPlayer sp) {
            blockEntity.addViewer(sp);
        }
    }

    /**
     * Client constructor - called from ContainerData.Factory via MenuType.
     */
    public TerminalMenu(int containerId, Inventory playerInv, TerminalContainerData data) {
        super(TYPE, containerId);
        this.blockEntity = null;
        this.colour = data.colour();
        this.clientTerminal = data.terminal().create();
    }

    public @Nullable TerminalBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public boolean isColour() {
        return colour;
    }

    /**
     * Get the client-side terminal for rendering.
     */
    public NetworkedTerminal getTerminal() {
        if (clientTerminal != null) return clientTerminal;
        if (blockEntity != null) return blockEntity.getTerminal();
        throw new IllegalStateException("No terminal available");
    }

    /**
     * Apply a terminal state update received from the server.
     */
    public void updateTerminal(TerminalState state) {
        if (clientTerminal != null) {
            state.apply(clientTerminal);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity != null && !blockEntity.isRemoved()
            && player.distanceToSqr(Vec3.atCenterOf(blockEntity.getBlockPos())) <= 64.0;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (blockEntity != null && player instanceof ServerPlayer sp) {
            blockEntity.removeViewer(sp);
        }
    }
}
