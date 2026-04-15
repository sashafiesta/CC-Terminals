package com.sashafiesta.ccterminals;

import net.minecraft.util.StringRepresentable;

public enum TerminalDisplayState implements StringRepresentable {
    ON("on"),
    BLINKING("blinking");

    private final String name;

    TerminalDisplayState(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
