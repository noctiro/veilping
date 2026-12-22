// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.event.EventManager;

import java.nio.file.Path;
import java.util.logging.Logger;

public final class VeilPingRuntime {
    private Runnable unregisterListener;

    public boolean start(Path configDirectory) {
        return start(configDirectory, Logger.getLogger("VeilPing"));
    }

    public synchronized boolean start(Path configDirectory, Logger logger) {
        if (unregisterListener != null) return true;

        PacketEventsAPI<?> api = PacketEvents.getAPI();
        if (api == null || !api.isInitialized()) {
            logger.severe("PacketEvents failed to initialize. VeilPing is inactive.");
            return false;
        }

        LatencyPolicy policy = ConfigLoader.load(configDirectory, logger);
        EventManager events = api.getEventManager();
        PlayerListLatencyListener listener = new PlayerListLatencyListener(policy);
        events.registerListener(listener);
        unregisterListener = () -> events.unregisterListener(listener);
        logger.info("Player list latency filter enabled: " + policy);
        return true;
    }

    public synchronized void stop() {
        if (unregisterListener == null) return;
        unregisterListener.run();
        unregisterListener = null;
    }
}
