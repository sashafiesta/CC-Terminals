package com.sashafiesta.ccterminals.compat;

import com.sashafiesta.ccgraphics.GraphicsSync;

/**
 * Optional CC: Graphics integration.
 * <p>
 * CC: Graphics encodes graphics frames as diffs against the previous frame, but
 * only for callers that identify themselves as the per-tick broadcast; anything
 * else is assumed to be a viewer joining with nothing to diff against and gets a
 * self-contained keyframe. Terminal blocks broadcast from
 * {@code TerminalBlockEntity.serverTick} and open their GUI from
 * {@code TerminalBlock.useWithoutItem}, and CC: Graphics cannot tell those apart
 * on its own - both are plain {@code TerminalState.create} calls.
 * <p>
 * Marking the broadcast restores two things it would otherwise lose: diff
 * encoding, and the bandwidth throttle, which CC: Graphics deliberately bypasses
 * for joins. Leaving it unmarked is still correct, just uncompressed and
 * unmetered.
 * <p>
 * CC: Graphics is an optional dependency, so the marker calls live in a nested
 * holder that is only ever loaded once {@link #PRESENT} has confirmed the class
 * exists. Without it the JVM never resolves the reference.
 */
public final class GraphicsCompat {
    private static final boolean PRESENT = detect();

    private GraphicsCompat() {}

    private static boolean detect() {
        try {
            Class.forName("com.sashafiesta.ccgraphics.GraphicsSync", false, GraphicsCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    public static void beginBroadcast() {
        if (PRESENT) Bridge.push();
    }

    public static void endBroadcast() {
        if (PRESENT) Bridge.pop();
    }

    private static final class Bridge {
        private Bridge() {}

        static void push() {
            GraphicsSync.push();
        }

        static void pop() {
            GraphicsSync.pop();
        }
    }
}
