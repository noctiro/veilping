// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping.platform;

import com.noctiro.veilping.VeilPingRuntime;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;

import java.nio.file.Path;

public final class VelocityEntrypoint {
    private final VeilPingRuntime runtime = new VeilPingRuntime();
    private final Path configDirectory;

    @Inject
    public VelocityEntrypoint(@DataDirectory Path configDirectory) {
        this.configDirectory = configDirectory;
    }

    // PacketEvents initializes and terminates at normal priority.
    @Subscribe(priority = Short.MIN_VALUE)
    public void onInitialize(ProxyInitializeEvent event) {
        runtime.start(configDirectory);
    }

    @Subscribe(priority = Short.MAX_VALUE)
    public void onShutdown(ProxyShutdownEvent event) {
        runtime.stop();
    }
}
