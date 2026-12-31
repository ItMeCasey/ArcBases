package com.itmecasey.arcbases.block;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;

/**
 * Shared placement rotation state for Arc Bases directional blocks.
 * Client state is updated when pressing R (or Shift+R) and synced to the server per player UUID.
 */
public final class ArcPlacementRotation {
    private static volatile int clientTurns;
    private static final Map<UUID, Integer> SERVER_TURNS = new ConcurrentHashMap<>();

    private ArcPlacementRotation() {
    }

    public static int getTurns() {
        return clientTurns;
    }

    public static int getTurns(Player player) {
        if (player == null) {
            return clientTurns;
        }
        if (player.level().isClientSide()) {
            return clientTurns;
        }
        return SERVER_TURNS.getOrDefault(player.getUUID(), 0);
    }

    public static void setTurns(int value) {
        clientTurns = normalize(value);
    }

    public static int stepClient(int delta) {
        int next = normalize(clientTurns + delta);
        clientTurns = next;
        return next;
    }

    public static void step(int delta) {
        stepClient(delta);
    }

    public static void resetClient() {
        clientTurns = 0;
    }

    public static void setServerTurns(UUID playerId, int value) {
        if (playerId == null) {
            return;
        }
        int norm = normalize(value);
        if (norm == 0) {
            SERVER_TURNS.remove(playerId);
        } else {
            SERVER_TURNS.put(playerId, norm);
        }
    }

    public static void clearServer(UUID playerId) {
        if (playerId != null) {
            SERVER_TURNS.remove(playerId);
        }
    }

    public static Direction apply(Direction base) {
        return applyTurns(base, clientTurns);
    }

    public static Direction apply(Direction base, Player player) {
        return applyTurns(base, getTurns(player));
    }

    private static Direction applyTurns(Direction base, int turns) {
        Direction result = base;
        int n = normalize(turns);
        for (int i = 0; i < n; i++) {
            result = result.getClockWise();
        }
        return result;
    }

    private static int normalize(int value) {
        return ((value % 4) + 4) % 4;
    }
}
