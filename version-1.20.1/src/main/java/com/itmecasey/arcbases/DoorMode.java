package com.itmecasey.arcbases;

/** Access and trigger modes for Arc electric doors (bulkheads and blast shutters). */
public enum DoorMode {
    PROXIMITY("proximity", "Proximity"),
    REDSTONE("redstone", "Redstone"),
    LOCKED("locked", "Locked");

    private final String id;
    private final String label;

    DoorMode(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    public DoorMode next() {
        DoorMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static DoorMode fromId(String id) {
        for (DoorMode mode : values()) {
            if (mode.id.equalsIgnoreCase(id)) {
                return mode;
            }
        }
        return PROXIMITY;
    }
}
