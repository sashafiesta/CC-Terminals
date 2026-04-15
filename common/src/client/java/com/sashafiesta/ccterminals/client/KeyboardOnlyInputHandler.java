package com.sashafiesta.ccterminals.client;

import com.sashafiesta.ccterminals.CCTerminals;
import com.sashafiesta.ccterminals.network.InputType;
import com.sashafiesta.ccterminals.network.TerminalInputPacket;
import dan200.computercraft.core.input.ComputerInput;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * ComputerInput that forwards keyboard events but drops mouse events.
 * Used for normal (non-advanced) terminals.
 */
public final class KeyboardOnlyInputHandler implements ComputerInput {
    private final int containerId;

    public KeyboardOnlyInputHandler(int containerId) {
        this.containerId = containerId;
    }

    private void send(InputType type, int arg1, int arg2, int arg3) {
        CCTerminals.sendToServer.accept(new TerminalInputPacket(containerId, type, arg1, arg2, arg3));
    }

    @Override
    public void keyDown(int key, boolean repeat) {
        send(InputType.KEY_DOWN, key, repeat ? 1 : 0, 0);
    }

    @Override
    public void keyUp(int key) {
        send(InputType.KEY_UP, key, 0, 0);
    }

    @Override
    public void charTyped(byte chr) {
        send(InputType.CHAR, chr & 0xFF, 0, 0);
    }

    @Override
    public void paste(ByteBuffer contents) {
        var bytes = new byte[contents.remaining()];
        contents.get(bytes);
        var text = new String(bytes, StandardCharsets.UTF_8);
        CCTerminals.sendToServer.accept(new TerminalInputPacket(containerId, InputType.PASTE, 0, 0, 0, text));
    }

    @Override public void mouseClick(int button, int x, int y) {}
    @Override public void mouseUp(int button, int x, int y) {}
    @Override public void mouseDrag(int button, int x, int y) {}
    @Override public void mouseScroll(int direction, int x, int y) {}
}
