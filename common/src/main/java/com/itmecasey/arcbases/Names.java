package com.itmecasey.arcbases;

import java.util.List;

/** Canonical registry names for Arc Bases blocks and items (25 total). */
public final class Names {
    public static final String ARC_HULL = "arc_hull";
    public static final String ARC_HULL_TRIM = "arc_hull_trim";
    public static final String ARC_CURVED_WALL = "arc_curved_wall";
    public static final String ARC_RAMP = "arc_ramp";
    public static final String ARC_CATWALK = "arc_catwalk";
    public static final String ARC_PILLAR = "arc_pillar";
    public static final String ARC_FLOOR_HATCH = "arc_floor_hatch";
    public static final String ARC_GRATE = "arc_grate";
    public static final String ARC_VENT_DUCT = "arc_vent_duct";
    public static final String ARC_LIGHT_STRIP = "arc_light_strip";
    public static final String ARC_CONSOLE = "arc_console";

    public static final String ARC_ROOF_PANEL = "arc_roof_panel";
    public static final String ARC_ROOF_RIDGE = "arc_roof_ridge";
    public static final String ARC_ROOF_CORNER = "arc_roof_corner";
    public static final String ARC_ROOF_EAVE = "arc_roof_eave";
    public static final String ARC_ROOF_SKYLIGHT = "arc_roof_skylight";
    public static final String ARC_SOLAR_ROOF = "arc_solar_roof";

    public static final String ARC_RIBBON_GLASS = "arc_ribbon_glass";
    public static final String ARC_RIBBON_PANE = "arc_ribbon_pane";

    public static final String ARC_BULKHEAD_DOOR = "arc_bulkhead_door";
    public static final String ARC_BLAST_SHUTTER = "arc_blast_shutter";

    public static final String ARC_SANDBAG = "arc_sandbag";
    public static final String ARC_BARBED_WIRE = "arc_barbed_wire";
    public static final String ARC_JERSEY_BARRIER = "arc_jersey_barrier";
    public static final String ARC_COVER_BARRICADE = "arc_cover_barricade";
    public static final String ARC_FORTRESS_WALL = "arc_fortress_wall";
    public static final String ARC_WALL_BATTLEMENT = "arc_wall_battlement";
    public static final String ARC_TOWER_BASE = "arc_tower_base";
    public static final String ARC_TOWER_DECK = "arc_tower_deck";

    public static final List<String> BLOCKS = List.of(
            ARC_HULL,
            ARC_HULL_TRIM,
            ARC_CURVED_WALL,
            ARC_RAMP,
            ARC_ROOF_PANEL,
            ARC_ROOF_RIDGE,
            ARC_ROOF_CORNER,
            ARC_ROOF_EAVE,
            ARC_ROOF_SKYLIGHT,
            ARC_SOLAR_ROOF,
            ARC_CATWALK,
            ARC_PILLAR,
            ARC_FLOOR_HATCH,
            ARC_GRATE,
            ARC_VENT_DUCT,
            ARC_LIGHT_STRIP,
            ARC_CONSOLE,
            ARC_RIBBON_GLASS,
            ARC_RIBBON_PANE,
            ARC_BULKHEAD_DOOR,
            ARC_BLAST_SHUTTER,
            ARC_SANDBAG,
            ARC_BARBED_WIRE,
            ARC_JERSEY_BARRIER,
            ARC_COVER_BARRICADE,
            ARC_FORTRESS_WALL,
            ARC_WALL_BATTLEMENT,
            ARC_TOWER_BASE,
            ARC_TOWER_DECK
    );

    public static final List<String> DOOR_BLOCKS = List.of(
            ARC_BULKHEAD_DOOR,
            ARC_BLAST_SHUTTER
    );

    private Names() {
    }
}
