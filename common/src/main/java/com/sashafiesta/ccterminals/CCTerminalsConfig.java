package com.sashafiesta.ccterminals;

import com.electronwill.nightconfig.core.ConfigSpec;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileNotFoundAction;
import com.electronwill.nightconfig.core.file.FileWatcher;
import com.electronwill.nightconfig.core.io.WritingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class CCTerminalsConfig {
    private static final Logger LOG = LoggerFactory.getLogger(CCTerminalsConfig.class);

    private static final ConfigSpec SPEC = new ConfigSpec();

    static {
        SPEC.defineInRange("term_sizes.terminal.width", 51, 1, 255);
        SPEC.defineInRange("term_sizes.terminal.height", 19, 1, 255);
    }

    private static int terminalWidth = 51;
    private static int terminalHeight = 19;
    private static CommentedFileConfig config;

    private CCTerminalsConfig() {}

    public static int terminalWidth() {
        return terminalWidth;
    }

    public static int terminalHeight() {
        return terminalHeight;
    }

    public static void setTerminalWidth(int value) {
        terminalWidth = value;
    }

    public static void setTerminalHeight(int value) {
        terminalHeight = value;
    }

    /**
     * Load config using NightConfig. Used by Fabric; NeoForge uses its own config system.
     */
    public static synchronized void load(Path... paths) {
        if (paths.length == 0) return;
        unload();

        var path = Arrays.stream(paths).filter(Files::exists).findFirst().orElseGet(() -> paths[paths.length - 1]);

        config = CommentedFileConfig.builder(path).sync()
            .onFileNotFound(FileNotFoundAction.READ_NOTHING)
            .writingMode(WritingMode.REPLACE)
            .build();

        try {
            Files.createDirectories(path.getParent());
            FileWatcher.defaultInstance().addWatch(config.getNioPath(), CCTerminalsConfig::reload);
        } catch (IOException e) {
            LOG.error("Failed to watch config at {}.", path, e);
        }

        if (reload()) config.save();
    }

    public static synchronized void unload() {
        if (config == null) return;
        config.close();
        FileWatcher.defaultInstance().removeWatch(config.getNioPath());
        config = null;
        terminalWidth = 51;
        terminalHeight = 19;
    }

    private static synchronized boolean reload() {
        if (config == null) return false;

        LOG.info("Loading ccterminals config from {}", config.getNioPath());
        config.load();

        var isNew = config.isEmpty();
        config.setComment("term_sizes",
            " Terminal size configuration.");
        config.setComment("term_sizes.terminal",
            " Terminal size of terminal peripherals.");
        config.setComment("term_sizes.terminal.width",
            " Width of terminal\n Default: 51\n Range: 1 ~ 255");
        config.setComment("term_sizes.terminal.height",
            " Height of terminal\n Default: 19\n Range: 1 ~ 255");

        var corrected = isNew ? SPEC.correct(config) : SPEC.correct(config, (action, entryPath, oldValue, newValue) ->
            LOG.warn("Corrected config key {} from {} to {}", String.join(".", entryPath), oldValue, newValue));

        terminalWidth = config.getIntOrElse("term_sizes.terminal.width", 51);
        terminalHeight = config.getIntOrElse("term_sizes.terminal.height", 19);

        return corrected > 0;
    }
}
