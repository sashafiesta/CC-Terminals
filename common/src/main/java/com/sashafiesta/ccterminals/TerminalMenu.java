package com.sashafiesta.ccterminals;

import com.sashafiesta.ccgraphics.duck.IGraphicsTerminal;
import com.sashafiesta.ccterminals.network.InputType;
import dan200.computercraft.core.terminal.Terminal;
import dan200.computercraft.core.util.StringUtil;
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

import java.util.HashSet;
import java.util.Set;

public class TerminalMenu extends AbstractContainerMenu {
    public static @Nullable MenuType<TerminalMenu> TYPE;

    /**
     * Whether CC: Graphics is installed. Guards {@link GraphicsBridge}, which is the only
     * code here that touches its duck interface - see {@code compat.GraphicsCompat} for the
     * same pattern. Without this the JVM would never resolve the reference.
     */
    private static final boolean GRAPHICS_PRESENT = detectGraphics();

    private final @Nullable TerminalBlockEntity blockEntity;
    private final @Nullable NetworkedTerminal clientTerminal;
    private final @Nullable ServerInput input;
    private final boolean colour;

    /**
     * Server constructor.
     */
    public TerminalMenu(int containerId, Inventory playerInv, TerminalBlockEntity blockEntity) {
        super(TYPE, containerId);
        this.blockEntity = blockEntity;
        this.clientTerminal = null;
        this.colour = blockEntity.isColour();
        this.input = new ServerInput(blockEntity);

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
        this.input = null;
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

    /**
     * Handle an input event sent by this menu's viewer.
     * <p>
     * The client is trusted with none of these values, so they are revalidated before
     * reaching the peripheral - see {@link ServerInput}.
     */
    public void handleInput(InputType type, int arg1, int arg2, int arg3, String textArg) {
        if (input != null) input.handle(type, arg1, arg2, arg3, textArg);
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
        // Releasing held inputs has to happen here rather than on the screen: closing the
        // GUI runs on key-down, and AbstractContainerScreen.onClose() closes the container
        // before the screen goes away, so a client-sent key-up would be rejected by
        // TerminalInputPacket's containerMenu guard anyway. Mirrors CC: Tweaked's
        // AbstractComputerMenu.removed() -> ServerInputState.close().
        if (input != null) input.close();
    }

    private static boolean detectGraphics() {
        try {
            Class.forName("com.sashafiesta.ccgraphics.duck.IGraphicsTerminal", false, TerminalMenu.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /**
     * The inclusive coordinate range a mouse event may address, as
     * {@code min <= x <= maxX} and {@code min <= y <= maxY}.
     */
    private record MouseBounds(int min, int maxX, int maxY) {
        int clampX(int x) {
            return Math.min(Math.max(x, min), maxX);
        }

        int clampY(int y) {
            return Math.min(Math.max(y, min), maxY);
        }
    }

    /**
     * The server's view of what this menu's viewer is currently holding down.
     * <p>
     * Mirrors CC: Tweaked's {@code ServerInputState} plus the validation half of
     * {@code UserComputerInput}: the client already runs {@code UserComputerInput} locally,
     * but nothing stops a modified one from skipping it, so every event is checked again
     * here. Tracking what is held is also what makes {@link #close()} possible.
     */
    private static final class ServerInput {
        /**
         * A modified client can hold down arbitrarily many distinct keys and never release
         * them, so the set they accumulate in needs a ceiling. No real keyboard comes close.
         */
        private static final int MAX_KEYS_DOWN = 256;

        private final TerminalBlockEntity blockEntity;
        private final boolean mouseSupport;
        private final Set<Integer> keysDown = new HashSet<>(4);

        private int lastMouseX;
        private int lastMouseY;
        private int lastMouseDown = -1;

        ServerInput(TerminalBlockEntity blockEntity) {
            this.blockEntity = blockEntity;
            this.mouseSupport = blockEntity.isColour();
        }

        void handle(InputType type, int arg1, int arg2, int arg3, String textArg) {
            switch (type) {
                case KEY_DOWN -> keyDown(arg1, arg2 != 0);
                case KEY_UP -> keyUp(arg1);
                case CHAR -> charTyped(arg1);
                case PASTE -> paste(textArg);
                case MOUSE_CLICK -> mouseClick(arg1, arg2, arg3);
                case MOUSE_UP -> mouseUp(arg1, arg2, arg3);
                case MOUSE_DRAG -> mouseDrag(arg1, arg2, arg3);
                case MOUSE_SCROLL -> mouseScroll(arg1, arg2, arg3);
                case TERMINATE -> blockEntity.handleInput(InputType.TERMINATE, 0, 0, 0, "");
            }
        }

        private void keyDown(int key, boolean repeat) {
            if (key < 0) return;
            // Past the cap the event is dropped rather than forwarded untracked. Forwarding
            // it would queue a terminal_key that close() has no record of and so can never
            // release - precisely the stuck-input bug this class exists to prevent. A repeat
            // of a key already held still passes, since it is already accounted for.
            if (keysDown.size() >= MAX_KEYS_DOWN && !keysDown.contains(key)) return;

            keysDown.add(key);
            blockEntity.handleInput(InputType.KEY_DOWN, key, repeat ? 1 : 0, 0, "");
        }

        private void keyUp(int key) {
            if (key < 0) return;

            keysDown.remove(key);
            blockEntity.handleInput(InputType.KEY_UP, key, 0, 0, "");
        }

        private void charTyped(int chr) {
            // handleInput casts this straight to a char, so anything untypable - NUL, CR and
            // LF included - has to be dropped before it reaches a terminal_char event.
            if (StringUtil.isTypableChar(chr)) blockEntity.handleInput(InputType.CHAR, chr, 0, 0, "");
        }

        private void paste(String contents) {
            // Enforce the same rules as StringUtil.getClipboardString - MAX_PASTE_LENGTH cap,
            // nothing outside the terminal charset, stop at the first untypable character -
            // but by validating in place rather than calling it. The client already ran the
            // clipboard through it, so this text is terminal charset, not Unicode; feeding it
            // back through unicodeToTerminal would re-map every symbol the client had put in
            // 1..31 and destroy it.
            var length = Math.min(contents.length(), StringUtil.MAX_PASTE_LENGTH);
            var out = new StringBuilder(length);
            for (var i = 0; i < length; i++) {
                var c = contents.charAt(i);
                // Skipped rather than passed to isTypableChar, which would report false and
                // truncate the whole paste at the first unconvertible character.
                if (c > 255) continue;
                if (!StringUtil.isTypableChar(c)) break;
                out.append(c);
            }
            if (out.isEmpty()) return;

            blockEntity.handleInput(InputType.PASTE, 0, 0, 0, out.toString());
        }

        private void mouseClick(int button, int x, int y) {
            if (!mouseSupport || button < 1 || button > 3) return;

            var bounds = mouseBounds();
            lastMouseX = bounds.clampX(x);
            lastMouseY = bounds.clampY(y);
            blockEntity.handleInput(InputType.MOUSE_CLICK, button, lastMouseX, lastMouseY, "");
            lastMouseDown = button;
        }

        private void mouseUp(int button, int x, int y) {
            if (!mouseSupport || button < 1 || button > 3) return;

            var bounds = mouseBounds();
            lastMouseX = bounds.clampX(x);
            lastMouseY = bounds.clampY(y);
            if (lastMouseDown == button) {
                blockEntity.handleInput(InputType.MOUSE_UP, button, lastMouseX, lastMouseY, "");
                lastMouseDown = -1;
            }
        }

        private void mouseDrag(int button, int x, int y) {
            if (!mouseSupport || button < 1 || button > 3) return;

            var bounds = mouseBounds();
            var clampedX = bounds.clampX(x);
            var clampedY = bounds.clampY(y);
            if (button == lastMouseDown && (clampedX != lastMouseX || clampedY != lastMouseY)) {
                blockEntity.handleInput(InputType.MOUSE_DRAG, button, clampedX, clampedY, "");
                lastMouseX = clampedX;
                lastMouseY = clampedY;
            }
        }

        private void mouseScroll(int direction, int x, int y) {
            if (!mouseSupport || direction == 0) return;

            var bounds = mouseBounds();
            lastMouseX = bounds.clampX(x);
            lastMouseY = bounds.clampY(y);
            blockEntity.handleInput(InputType.MOUSE_SCROLL, direction, lastMouseX, lastMouseY, "");
        }

        /**
         * Read the bounds fresh on every event: the terminal can be resized underneath us,
         * and a computer can enter or leave graphics mode at any time.
         */
        private MouseBounds mouseBounds() {
            var terminal = blockEntity.getTerminal();
            if (GRAPHICS_PRESENT) {
                var graphics = GraphicsBridge.bounds(terminal);
                if (graphics != null) return graphics;
            }
            return new MouseBounds(1, terminal.getWidth(), terminal.getHeight());
        }

        /**
         * Release everything still held. The GUI can go away without the client ever sending
         * the matching release - it closes on key-down, and disconnecting, breaking the block
         * or walking out of range skip the client entirely - which would otherwise leave a
         * program that tracks held state stuck forever.
         */
        void close() {
            for (var key : keysDown) blockEntity.handleInput(InputType.KEY_UP, key, 0, 0, "");
            keysDown.clear();

            if (lastMouseDown != -1) {
                blockEntity.handleInput(InputType.MOUSE_UP, lastMouseDown, lastMouseX, lastMouseY, "");
                lastMouseDown = -1;
            }
        }
    }

    /**
     * Holder for the one cast to CC: Graphics' duck interface. Only ever reached once
     * {@link #GRAPHICS_PRESENT} has confirmed the class is loadable.
     */
    private static final class GraphicsBridge {
        private GraphicsBridge() {}

        static @Nullable MouseBounds bounds(Terminal terminal) {
            if (!(terminal instanceof IGraphicsTerminal gfx) || gfx.ccgraphics$getGraphicsMode() <= 0) return null;

            // CC: Graphics deliberately bypasses the character-grid clamp in graphics mode,
            // because pixel coordinates legitimately run past it. Its widget sends them
            // zero-based and one short of the buffer extent, so match that range exactly
            // rather than letting anything through unchecked.
            return new MouseBounds(0, gfx.ccgraphics$getGraphicsWidth() - 1, gfx.ccgraphics$getGraphicsHeight() - 1);
        }
    }
}
