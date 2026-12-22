// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.event.EventManager;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class VeilPing extends JavaPlugin {
    private EventManager manager;
    private LatencyFilter filter;

    @Override
    public void onEnable() {
        PacketEventsAPI<?> api = PacketEvents.getAPI();
        if (api == null || !api.isInitialized()) {
            getLogger().severe("PacketEvents failed to initialize. Disabling VeilPing.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        File file = new File(getDataFolder(), "config.yml");
        LatencyPolicy policy = ConfigLoader.load(file, getLogger());

        manager = api.getEventManager();
        filter = new LatencyFilter(policy);
        manager.registerListener(filter);
        getLogger().info("Player list latency filter enabled: " + policy);
    }

    @Override
    public void onDisable() {
        if (filter != null) manager.unregisterListener(filter);
        filter = null;
        manager = null;
    }
}
