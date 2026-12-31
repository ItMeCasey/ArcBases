package com.itmecasey.arcbases;

/**
 * Energy forcefield visual presets matching Arc Effects {@code ForcefieldConfig.Style}.
 */
public enum ArcForcefieldStyle {
    AURORA_VEIL("AURORA_VEIL", "Aurora Veil"),
    HEX_LATTICE("HEX_LATTICE", "Hex Lattice"),
    PRISMATIC_SHIMMER("PRISMATIC_SHIMMER", "Prismatic"),
    PARTICLE_MATRIX("PARTICLE_MATRIX", "Matrix");

    private final String enumName;
    private final String label;

    ArcForcefieldStyle(String enumName, String label) {
        this.enumName = enumName;
        this.label = label;
    }

    public String enumName() {
        return enumName;
    }

    public String label() {
        return label;
    }

    public static ArcForcefieldStyle fromName(String name) {
        if (name != null) {
            for (ArcForcefieldStyle s : values()) {
                if (s.name().equalsIgnoreCase(name) || s.enumName.equalsIgnoreCase(name)) {
                    return s;
                }
            }
        }
        return AURORA_VEIL;
    }

    public static ArcForcefieldStyle fromOrdinal(int ordinal) {
        ArcForcefieldStyle[] vals = values();
        return ordinal >= 0 && ordinal < vals.length ? vals[ordinal] : AURORA_VEIL;
    }
}
