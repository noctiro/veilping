// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping;

import com.noctiro.veilping.LatencyPolicy.Mode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.logging.Logger;

final class ConfigLoader {
    private static final String FILE_NAME = "config.properties";
    private static final String MODE_KEY = "mode";
    private static final String CONSTANT_VALUE_KEY = "constant-value";
    private static final String SHOW_EXACT_SELF_KEY = "show-exact-self";
    private static final int DEFAULT_CONSTANT_VALUE = 50;

    private ConfigLoader() {}

    static LatencyPolicy load(Path configDirectory, Logger logger) {
        Path file = configDirectory.resolve(FILE_NAME);
        Properties config;
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(configDirectory);
                writeDefaults(file);
            }
            config = readConfig(file);
        } catch (IOException | IllegalArgumentException error) {
            logger.severe("Cannot load " + file + " (" + error.getMessage() + "). Using "
                    + DEFAULT_CONSTANT_VALUE + " ms for all players.");
            return new LatencyPolicy(Mode.CONSTANT, DEFAULT_CONSTANT_VALUE, false);
        }

        Mode mode = readMode(config, logger);
        int constantValue = mode == Mode.CONSTANT
                ? readConstantValue(config, logger)
                : DEFAULT_CONSTANT_VALUE;
        return new LatencyPolicy(mode, constantValue, readShowExactSelf(config, logger));
    }

    private static void writeDefaults(Path file) throws IOException {
        try (InputStream defaults = ConfigLoader.class.getResourceAsStream(FILE_NAME)) {
            if (defaults == null) throw new IOException("Missing bundled " + FILE_NAME);
            Files.copy(defaults, file);
        }
    }

    private static Properties readConfig(Path file) throws IOException {
        Properties config = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            // Properties treats a UTF-8 byte order mark as part of the first key.
            reader.mark(1);
            if (reader.read() != '\uFEFF') reader.reset();
            config.load(reader);
        }
        for (String key : config.stringPropertyNames()) {
            if (!MODE_KEY.equals(key) && !CONSTANT_VALUE_KEY.equals(key) && !SHOW_EXACT_SELF_KEY.equals(key)) {
                throw new IllegalArgumentException("Unknown key '" + key + "'");
            }
        }
        return config;
    }

    private static Mode readMode(Properties config, Logger logger) {
        String name = config.getProperty(MODE_KEY, Mode.RANDOMIZED.name()).trim();
        for (Mode mode : Mode.values()) {
            if (mode.name().equalsIgnoreCase(name)) return mode;
        }
        logger.warning("mode must be quantized, randomized or constant. Using constant.");
        return Mode.CONSTANT;
    }

    private static int readConstantValue(Properties config, Logger logger) {
        String value = config.getProperty(CONSTANT_VALUE_KEY);
        if (value == null) return DEFAULT_CONSTANT_VALUE;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException error) {
            logger.warning("constant-value must be a signed 32-bit integer. Using " + DEFAULT_CONSTANT_VALUE + ".");
            return DEFAULT_CONSTANT_VALUE;
        }
    }

    private static boolean readShowExactSelf(Properties config, Logger logger) {
        String value = config.getProperty(SHOW_EXACT_SELF_KEY, "true").trim();
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        logger.warning("show-exact-self must be true or false. Using false.");
        return false;
    }
}
