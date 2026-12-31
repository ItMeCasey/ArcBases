# Arc Bases

Seamless rounded Arc-style base building blocks, waving ribbon glass, electric bulkhead doors and blast shutters, and perimeter defenses.

- Mod id: `arcbases`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

# Arc Bases Design

## What it does
Arc Bases is the final entry in the Arc series: modular base-building pieces in the Arc style with distinct rounded outer edges that connect seamlessly without manual rotation, waving ribbon-like translucent glass, powered sliding bulkhead and vertical blast shutter electric doors, and stackable sandbags and perimeter defenses.

## Content
- **Seamless Rounded Structural Pieces (no manual rotation):**
  - Arc Hull Block (auto-connecting rounded edges on all 6 faces / 12 edges against matching neighbors)
  - Arc Ramp / Sloped Roof & Wedge Corner (smart-inferred from hit face and neighbor geometry)
  - Arc Stair & Catwalk / Walkway (auto-connecting railings on open edges)
  - Arc Pillar / Beam & Bulkhead Arch (auto-connecting structural frames)
  - Arc Floor Hatch (rounded hinged hatch)
  - Arc Grate / Vent Panel (industrial floor/wall vent)
  - Arc Light Strip (low-profile recessed strip light with dyeable glow)
- **Waving Ribbon Glass:**
  - Arc Ribbon Glass Block & Arc Ribbon Glass Pane (translucent tempered glass with animated wavy glowing ribbons flowing seamlessly across connected glass blocks)
- **Electric Doors:**
  - Arc Bulkhead Door (sliding horizontal electric door, FE or redstone powered)
  - Arc Blast Shutter (vertical rolling/dropping blast shutter, FE or redstone powered)
  - Built-in owner/trusted proximity auto-open mode, redstone override, and status strip (cyan powered/auto, green open, amber redstone/override, red unpowered/locked)
- **Sandbags & Defenses:**
  - Arc Sandbag Wall (stackable, rounded, auto-connecting half/full-height sandbag barriers that absorb blasts)
  - Arc Barbed Wire / Shock Fence (slows and damages mobs; zaps harder when powered)
  - Arc Jersey Barrier / Blast Shield (high blast-resistance concrete/gunmetal cover)
  - Arc Cover Barricade (deployable low crouch cover with glowing dyeable trim)
- **Utility & Customization:**
  - Dyeing any glowing Arc ribbon/trim piece by right-clicking with a vanilla dye (default cyan `#2ec4d6` / Arc cyan) so players can color-code bases and sectors
  - No guide book (SMWTI / BEI provide in-game info)

## How it plays
- **Zero-rotation placement:** Hull blocks, ribbon glass, sandbags, barriers, railings, and arches automatically reshape to match neighbors on placement and neighbor updates. Ramps and stairs smart-infer orientation from the clicked face and surrounding blocks.
- **Power & door behavior:** Bulkhead doors and blast shutters accept FE or redstone. When unpowered, they stay locked closed; the owner can still override them with right-click or a redstone signal. Shift-right-click cycles proximity/redstone/locked mode.
- **Blast resistance:** High blast resistance on hull, bulkheads, blast shutters, and jersey barriers (survive TNT and creepers). Sandbags absorb blast damage. Ribbon glass is tempered (moderate blast resistance).
- **Crafting:** Affordable survival recipes using iron, copper, stone, glass, and sand so players can build full bases without grinding.
- **Controls:** Right-click doors to toggle/override; shift-right-click to cycle door mode; right-click dyeable glow pieces with dye to recolor ribbons/trim. No heavy GUI required.

## First iteration
All four pillars on NeoForge 26.3 with Barely Core:
1. Seamless rounded auto-connecting building pieces (hull, ramp, stair/catwalk, pillar/arch, floor hatch, grate/vent, light strip).
2. Waving ribbon glass (block and pane) with seamless animated ribbon rendering and dyeable glow color.
3. Electric doors (sliding bulkhead door and vertical blast shutter) with FE/redstone power, owner lock/override, proximity auto-open, and status strip.
4. Sandbags and defenses (stackable rounded sandbag walls, barbed/shock wire fence, jersey barrier/blast shield, deployable Arc cover barricade).

## Later
- Port to NeoForge/Forge/Fabric 26.4, 26.2, 26.1.2, and 1.21.1 after playtest.
- Multi-block 2x2 / 3x3 hangar bulkhead doors.
- Optional Arc Energy / Arc Turrets cross-mod integration recipes and wiring polish.
- Optional Arc Wrench for locking custom auto-connect shapes.

## Dependencies
- **Barely Core** (required, from `https://itmecasey.com/maven`)
- **Arc Effects** (optional — richer ribbon shimmer, shock arcs, and particle polish when installed)
- **Compatibility targets:** BEI, REI, JEI, EMI (item/recipe viewers) and SMWTI / Jade (in-world block info)

## Look
- Signature Arc style (`minecraft-model-style`): dark gunmetal (`#3a3d46`), trim (`#686d7a`), copper accents, dark recesses, beveled 64px-per-block painted atlas textures.
- **Dyeable glowing ribbon/trim color** (default Arc cyan `#2ec4d6`) across ribbon glass, light strips, cover barricades, and door status indicators so players can color-code bases and sectors.
- Distinct rounded outer edges built from stepped beveled slabs and corner geometry that disappear seamlessly where neighboring Arc hull blocks touch.

## Questions asked
- Q: Should the GitHub repository for Arc Bases be public or private? A: Public repo.
- Q: Minecraft 26.4 is newer than the default scaffold target (NeoForge 26.3). How should we target it? A: Start on NeoForge 26.3 first, then port to 26.4 and other versions after playtest.
- Q: Which other mods should Arc Bases build on or integrate with? A: Arc Effects (optional — richer particles/ribbons when Arc Effects is installed, still works without it).
- Q: Should Arc Bases include a guide book? A: No guide book — keep it lightweight (SMWTI / BEI cover it).
- Q: Which structural building piece families should be in the first iteration? A: Walls, floors & ceilings (rounded auto-connecting hull blocks), ramps/sloped roofs & wedge corners, stairs/walkways & catwalks with railings, pillars/beams & bulkhead arches, plus bonus base detail pieces (hatch, grate/vent, light strip).
- Q: What should the waving ribbon-like glass look and behave like? A: Translucent energy-ribbon pane — glass with animated wavy glowing cyan ribbons flowing through it (auto-connects like a pane/block).
- Q: How should the electric doors work? A: Both sliding bulkheads and vertical blast shutters, powered by FE/redstone.
- Q: Which sandbag and defense pieces should we include in Arc Bases? A: Auto-connecting sandbag walls, barbed/razor wire & shock fencing, concrete/gunmetal jersey barriers & blast shields, and deployable Arc barricade/cover wall.
- Q: What should electric doors do when they lose power (no FE)? A: Stay locked closed when unpowered; manual override with redstone or right-click only when owner.
- Q: How should the zero-rotation auto-connect feel when placing pieces? A: Full auto-connect on placement; hull edges, glass, sandbags, barriers, railings & arches reshape to neighbors automatically; ramps/stairs smart-infer from hit face + neighbors.
- Q: How should players craft Arc Bases pieces in survival? A: Simple survival crafting from iron/copper/stone/glass/sand — affordable enough to actually build big bases.
- Q: For the Arc Bases look, should we stick to the signature Arc palette or add hull/glow variants? A: Signature Arc palette with dyeable glowing ribbon/trim color (so players can color-code bases/sectors).
- Q: How should players control electric door access and modes? A: Proximity auto-open (owner/trusted) + redstone + right-click, with a clean Arc status strip (green/cyan/amber/red).
- Q: How tough should the building pieces and defenses be against explosions? A: High blast resistance on hull/bulkheads/blast shutters & barriers (survive TNT/creepers); sandbags absorb blasts; glass is tempered.
- Q: Should all four pillars go into the first playable iteration? A: Yes, put all 4 pillars in the first iteration.

## Compatibility (required for the first release)

- [x] BEI, JEI, REI, EMI (all 29 crafting recipes are standard datapack JSON with `+` recipe transfer, plus `BarelyCoreViewers.itemInfo` pages in BEI/JEI)
- [x] SMWTI (`@SmwtiPlugin` showing door mode/open state and forcefield window style/opacity/pass-through/lock across NeoForge and Forge, plus automatic FE energy bar via `BarelyCoreStorages.exposeEnergy`; no SMWTI build on Fabric)
- [x] ModJS global (`ArcBases` via `ModJsBridge`), then the KubeJS bridge (`KubeJsBridge` startup helper) and datapack JSON
