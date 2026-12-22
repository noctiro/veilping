// SPDX-License-Identifier: GPL-3.0-or-later

package com.noctiro.veilping;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.netty.buffer.ByteBufHelper;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate.Action;

import java.util.UUID;

final class LatencyFilter extends PacketListenerAbstract {
    private static final WrapperPlayServerPlayerInfo.Action[] LEGACY_ACTIONS =
            WrapperPlayServerPlayerInfo.Action.values();

    private final LatencyPolicy policy;

    LatencyFilter(LatencyPolicy policy) {
        super(PacketListenerPriority.HIGHEST);
        this.policy = policy;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        PacketTypeCommon type = event.getPacketType();
        boolean modern = type == PacketType.Play.Server.PLAYER_INFO_UPDATE;
        if (!modern && type != PacketType.Play.Server.PLAYER_INFO) return;
        if (event.isCancelled()) return;

        PacketWrapper<?> previous = event.getLastUsedWrapper();
        // An earlier listener may have changed the actions without rewriting the buffer yet.
        if (previous == null && !mayCarryLatency(event.getByteBuf(), modern)) return;

        UUID viewer = profileId(event.getUser().getProfile());
        boolean changed;
        if (modern) {
            changed = filterModern(viewer, new WrapperPlayServerPlayerInfoUpdate(event));
        } else {
            changed = filterLegacy(viewer, new WrapperPlayServerPlayerInfo(event));
        }
        if (changed) {
            event.markForReEncode(true);
        } else {
            // Constructing a wrapper replaces the one PacketEvents would encode.
            event.setLastUsedWrapper(previous);
        }
    }

    private static boolean mayCarryLatency(Object buffer, boolean modern) {
        if (!ByteBufHelper.isReadable(buffer)) return false;

        // Peek at the action header without advancing the reader used by PacketEvents.
        int first = ByteBufHelper.getUnsignedByte(buffer, ByteBufHelper.readerIndex(buffer));
        if (modern) {
            // Modern packets encode an EnumSet, one bit per action in ordinal order.
            int bit = Action.UPDATE_LATENCY.ordinal();
            return bit >= Byte.SIZE || (first & (1 << bit)) != 0;
        }

        // Legacy actions are VarInts. Leave unknown or multi-byte IDs to PacketEvents.
        return first >= LEGACY_ACTIONS.length || legacyHasLatency(LEGACY_ACTIONS[first]);
    }

    private static boolean legacyHasLatency(WrapperPlayServerPlayerInfo.Action action) {
        return action == WrapperPlayServerPlayerInfo.Action.ADD_PLAYER
                || action == WrapperPlayServerPlayerInfo.Action.UPDATE_LATENCY;
    }

    private static UUID profileId(UserProfile profile) {
        return profile == null ? null : profile.getUUID();
    }

    private boolean filterModern(UUID viewer, WrapperPlayServerPlayerInfoUpdate packet) {
        if (!packet.getActions().contains(Action.UPDATE_LATENCY)) return false;

        boolean changed = false;
        for (WrapperPlayServerPlayerInfoUpdate.PlayerInfo row : packet.getEntries()) {
            int original = row.getLatency();
            int visible = policy.visibleLatency(viewer, profileId(row.getGameProfile()), original);
            if (visible != original) {
                row.setLatency(visible);
                changed = true;
            }
        }
        return changed;
    }

    private boolean filterLegacy(UUID viewer, WrapperPlayServerPlayerInfo packet) {
        if (!legacyHasLatency(packet.getAction())) return false;

        boolean changed = false;
        for (WrapperPlayServerPlayerInfo.PlayerData row : packet.getPlayerDataList()) {
            int original = row.getPing();
            int visible = policy.visibleLatency(viewer, profileId(row.getUserProfile()), original);
            if (visible != original) {
                row.setPing(visible);
                changed = true;
            }
        }
        return changed;
    }
}
