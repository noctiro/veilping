// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping.platform;

import com.noctiro.veilping.VeilPingRuntime;

import org.bukkit.plugin.java.JavaPlugin;

public final class BukkitEntrypoint extends JavaPlugin {
    private final VeilPingRuntime runtime = new VeilPingRuntime();

    @Override
    public void onEnable() {
        if (!runtime.start(getDataFolder().toPath(), getLogger())) {
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        runtime.stop();
    }
}
