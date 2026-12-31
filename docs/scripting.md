# Arc Bases Scripting (`ModJS` & `KubeJS`)

Arc Bases exposes an optional `ArcBases` global in **ModJS** (`startup_scripts` and `server_scripts`) and writes an optional startup helper in `kubejs/startup_scripts/arcbases.js` (`global.ArcBases`) when **KubeJS** is loaded. All 29 block crafting recipes and loot tables are standard datapack JSON.

## Global `ArcBases` Methods

- `ArcBases.blocks()` — returns all 29 registered block paths.
- `ArcBases.colors()` — returns all 16 dyeable glow accent IDs (`cyan`, `orange`, `red`, etc.).
- `ArcBases.windowStyles()` — returns forcefield shader presets (`AURORA_VEIL`, `HEX_LATTICE`, `PRISMATIC_SHIMMER`, `PARTICLE_MATRIX`).
- `ArcBases.windowAccessModes()` — returns pass-through security modes (`NOBODY`, `PLAYERS_ONLY`, `TEAM_ONLY`, `OWNER_ONLY`, `ANYBODY`).
- `ArcBases.doorAt(level, x, y, z)` — returns a `DoorView` (`isOpen()`, `isPowered()`, `energy()`, `capacity()`, `mode()`, `color()`, `toggle()`, `setMode(id)`, `setColor(dye)`), or `null`.
- `ArcBases.windowAt(level, x, y, z)` — returns a `WindowView` (`style()`, `opacity()`, `access()`, `isLocked()`, `configure(style, opacity, access, locked)`, `setColor(dye)`), or `null`.
- `ArcBases.on(event, callback)` — listens to `"windowConfigure"` or `"doorToggle"`. Listeners registered in `server_scripts` automatically reset on `/reload`.
