package com.sashafiesta.ccterminals.client;

import com.sashafiesta.ccterminals.CCTerminals;
import com.sashafiesta.ccterminals.network.InputType;
import com.sashafiesta.ccterminals.network.TerminalInputPacket;
import dan200.computercraft.core.input.ComputerInput;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * Client-side ComputerInput that sends input events as packets to the server.
 * Used for advanced terminals where the GUI forwards all input.
 */
public class TerminalInputHandler implements ComputerInput {
    private final int containerId;

    public TerminalInputHandler(int containerId) {
        this.containerId = containerId;
    }

    private void send(InputType type, int arg1, int arg2, int arg3) {
        CCTerminals.sendToServer.accept(new TerminalInputPacket(containerId, type, arg1, arg2, arg3));
    }

    private void send(InputType type, int arg1, int arg2, int arg3, String text) {
        CCTerminals.sendToServer.accept(new TerminalInputPacket(containerId, type, arg1, arg2, arg3, text));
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
        send(InputType.PASTE, 0, 0, 0, text);
    }

    @Override
    public void mouseClick(int button, int x, int y) {
        send(InputType.MOUSE_CLICK, button, x, y);
    }

    @Override
    public void mouseUp(int button, int x, int y) {
        send(InputType.MOUSE_UP, button, x, y);
    }

    @Override
    public void mouseDrag(int button, int x, int y) {
        send(InputType.MOUSE_DRAG, button, x, y);
    }

    @Override
    public void mouseScroll(int direction, int x, int y) {
        send(InputType.MOUSE_SCROLL, direction, x, y);
    }
}
