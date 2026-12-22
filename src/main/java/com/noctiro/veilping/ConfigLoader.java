// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping;

import com.noctiro.veilping.LatencyPolicy.Mode;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

final class ConfigLoader {
    private static final int DEFAULT_CONSTANT_VALUE = 50;

    private ConfigLoader() {}

    static LatencyPolicy load(File file, Logger logger) {
        // Bukkit's getConfig() also returns defaults when the file cannot be parsed.
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
        } catch (IOException | InvalidConfigurationException error) {
            logger.log(Level.SEVERE, "Cannot load config.yml. Hiding all latencies.", error);
            return new LatencyPolicy(Mode.CONSTANT, DEFAULT_CONSTANT_VALUE, false);
        }

        Mode mode = readMode(config, logger);
        int constantValue = mode == Mode.CONSTANT
                ? readConstantValue(config, logger)
                : DEFAULT_CONSTANT_VALUE;
        return new LatencyPolicy(mode, constantValue, readExactSelf(config, logger));
    }

    private static Mode readMode(YamlConfiguration config, Logger logger) {
        Object value = config.get("mode", Mode.RANDOMIZED.name());
        if (value instanceof String) {
            String name = ((String) value).trim();
            for (Mode mode : Mode.values()) {
                if (mode.name().equalsIgnoreCase(name)) return mode;
            }
            logger.warning("Unsupported mode '" + name + "'. Using constant.");
        } else {
            logger.warning("mode must be a string. Using constant.");
        }
        return Mode.CONSTANT;
    }

    private static int readConstantValue(YamlConfiguration config, Logger logger) {
        Object value = config.get("constant-value", DEFAULT_CONSTANT_VALUE);
        if (value instanceof Integer) return (Integer) value;
        logger.warning("Expected a 32-bit integer for constant-value. Using "
                + DEFAULT_CONSTANT_VALUE + ".");
        return DEFAULT_CONSTANT_VALUE;
    }

    private static boolean readExactSelf(YamlConfiguration config, Logger logger) {
        Object value = config.get("show-exact-self", true);
        if (value instanceof Boolean) return (Boolean) value;
        logger.warning("show-exact-self must be true or false without quotes. Using false.");
        return false;
    }
}
