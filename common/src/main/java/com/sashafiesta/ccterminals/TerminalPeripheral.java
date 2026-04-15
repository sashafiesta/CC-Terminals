package com.sashafiesta.ccterminals;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.AttachedComputerSet;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.core.apis.TermMethods;
import dan200.computercraft.core.terminal.Terminal;
import org.jspecify.annotations.Nullable;

/**
 * Peripheral that exposes a terminal's term API to attached computers.
 * Extends TermMethods to inherit all @LuaFunction methods (write, clear, setCursorPos, etc.).
 */
public class TerminalPeripheral extends TermMethods implements IPeripheral {
    private final TerminalBlockEntity blockEntity;
    private final AttachedComputerSet computers = new AttachedComputerSet();

    public TerminalPeripheral(TerminalBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    @Override
    public String getType() {
        return "terminal";
    }

    @Override
    public Terminal getTerminal() throws LuaException {
        var terminal = blockEntity.getTerminal();
        if (terminal == null) throw new LuaException("Terminal has been removed");
        return terminal;
    }

    @Override
    public void attach(IComputerAccess computer) {
        computers.add(computer);
    }

    @Override
    public void detach(IComputerAccess computer) {
        computers.remove(computer);
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof TerminalPeripheral o && blockEntity == o.blockEntity;
    }

    @Override
    public @Nullable Object getTarget() {
        return blockEntity;
    }

    /**
     * Fire an input event to all attached computers.
     * Called by the block entity when it receives GUI input from a player.
     */
    public void fireEvent(String event, Object... args) {
        computers.queueEvent(event, args);
    }

    /**
     * Fire an input event that includes the attachment side for each computer.
     */
    public void fireEventWithSide(String event, Object... extraArgs) {
        computers.forEach(computer -> {
            var allArgs = new Object[extraArgs.length + 1];
            allArgs[0] = computer.getAttachmentName();
            System.arraycopy(extraArgs, 0, allArgs, 1, extraArgs.length);
            computer.queueEvent(event, allArgs);
        });
    }
}
