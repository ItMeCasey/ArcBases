package com.itmecasey.arcbases;

import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.scores.Team;

/**
 * Security pass-through policy for Arc forcefield glass and panes.
 * Projectiles are always blocked (deflected by {@code onProjectileHit}).
 */
public enum ArcWindowAccess {
    NOBODY("Nobody"),
    PLAYERS_ONLY("Players"),
    TEAM_ONLY("Team"),
    OWNER_ONLY("Me Only"),
    ANYBODY("Anybody");

    private final String label;

    ArcWindowAccess(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public ArcWindowAccess next() {
        ArcWindowAccess[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static ArcWindowAccess fromName(String name) {
        if (name != null) {
            for (ArcWindowAccess a : values()) {
                if (a.name().equalsIgnoreCase(name)) {
                    return a;
                }
            }
        }
        return NOBODY;
    }

    public static ArcWindowAccess fromOrdinal(int ordinal) {
        ArcWindowAccess[] vals = values();
        return ordinal >= 0 && ordinal < vals.length ? vals[ordinal] : NOBODY;
    }

    public boolean canPassThrough(Entity entity, UUID owner) {
        if (entity == null || entity instanceof Projectile) {
            return false;
        }
        return switch (this) {
            case NOBODY -> false;
            case ANYBODY -> true;
            case PLAYERS_ONLY -> entity instanceof Player;
            case OWNER_ONLY -> owner != null && owner.equals(entity.getUUID());
            case TEAM_ONLY -> {
                if (owner == null) {
                    yield false;
                }
                if (owner.equals(entity.getUUID())) {
                    yield true;
                }
                Player ownerPlayer = entity.level().getPlayerByUUID(owner);
                if (ownerPlayer == null) {
                    yield false;
                }
                Team ownerTeam = ownerPlayer.getTeam();
                Team entityTeam = entity.getTeam();
                yield ownerTeam != null && ownerTeam.isAlliedTo(entityTeam);
            }
        };
    }
}
