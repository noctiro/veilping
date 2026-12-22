// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping.platform;

import com.noctiro.veilping.VeilPingRuntime;

import net.md_5.bungee.api.plugin.Plugin;

public final class BungeeCordEntrypoint extends Plugin {
    private final VeilPingRuntime runtime = new VeilPingRuntime();

    @Override
    public void onEnable() {
        runtime.start(getDataFolder().toPath(), getLogger());
    }

    @Override
    public void onDisable() {
        runtime.stop();
    }
}
