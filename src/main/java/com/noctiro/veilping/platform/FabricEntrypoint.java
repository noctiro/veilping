// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping.platform;

import com.noctiro.veilping.VeilPingRuntime;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricEntrypoint implements DedicatedServerModInitializer {
    private final VeilPingRuntime runtime = new VeilPingRuntime();

    // Fabric runs server entrypoints after PacketEvents' main initializer.
    @Override
    public void onInitializeServer() {
        runtime.start(FabricLoader.getInstance().getConfigDir().resolve("veilping"));
    }
}
