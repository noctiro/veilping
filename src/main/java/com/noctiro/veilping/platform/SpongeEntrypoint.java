// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping.platform;

import com.noctiro.veilping.VeilPingRuntime;

import com.google.inject.Inject;
import org.spongepowered.api.Server;
import org.spongepowered.api.config.ConfigDir;
import org.spongepowered.api.event.Listener;
import org.spongepowered.api.event.lifecycle.StartingEngineEvent;
import org.spongepowered.api.event.lifecycle.StoppingEngineEvent;
import org.spongepowered.plugin.builtin.jvm.Plugin;

import java.nio.file.Path;

@Plugin("veilping")
public final class SpongeEntrypoint {
    private final VeilPingRuntime runtime = new VeilPingRuntime();
    private final Path configDirectory;

    @Inject
    public SpongeEntrypoint(@ConfigDir(sharedRoot = false) Path configDirectory) {
        this.configDirectory = configDirectory;
    }

    // PacketEvents starts at EARLY and stops at LATE.
    @Listener
    public void onStarting(StartingEngineEvent<Server> event) {
        runtime.start(configDirectory);
    }

    @Listener
    public void onStopping(StoppingEngineEvent<Server> event) {
        runtime.stop();
    }
}
