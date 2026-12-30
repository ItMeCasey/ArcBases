package com.itmecasey.arcbases;

import java.util.List;

/** Canonical registry names for Arc Bases blocks and items. */
public final class Names {
    public static final String ARC_HULL = "arc_hull";
    public static final String ARC_RAMP = "arc_ramp";
    public static final String ARC_CATWALK = "arc_catwalk";
    public static final String ARC_PILLAR = "arc_pillar";
    public static final String ARC_FLOOR_HATCH = "arc_floor_hatch";
    public static final String ARC_GRATE = "arc_grate";
    public static final String ARC_LIGHT_STRIP = "arc_light_strip";

    public static final String ARC_RIBBON_GLASS = "arc_ribbon_glass";
    public static final String ARC_RIBBON_PANE = "arc_ribbon_pane";

    public static final String ARC_BULKHEAD_DOOR = "arc_bulkhead_door";
    public static final String ARC_BLAST_SHUTTER = "arc_blast_shutter";

    public static final String ARC_SANDBAG = "arc_sandbag";
    public static final String ARC_BARBED_WIRE = "arc_barbed_wire";
    public static final String ARC_JERSEY_BARRIER = "arc_jersey_barrier";
    public static final String ARC_COVER_BARRICADE = "arc_cover_barricade";

    public static final List<String> BLOCKS = List.of(
            ARC_HULL,
            ARC_RAMP,
            ARC_CATWALK,
            ARC_PILLAR,
            ARC_FLOOR_HATCH,
            ARC_GRATE,
            ARC_LIGHT_STRIP,
            ARC_RIBBON_GLASS,
            ARC_RIBBON_PANE,
            ARC_BULKHEAD_DOOR,
            ARC_BLAST_SHUTTER,
            ARC_SANDBAG,
            ARC_BARBED_WIRE,
            ARC_JERSEY_BARRIER,
            ARC_COVER_BARRICADE
    );

    public static final List<String> DOOR_BLOCKS = List.of(
            ARC_BULKHEAD_DOOR,
            ARC_BLAST_SHUTTER
    );

    private Names() {
    }
}
