# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-31
Summary: Forcefield windows (SavedData persistence, BarelyCorePayloads sync, ArcWindowConfigScreen GUI, 4 styles, opacity, pass-through, break lock), dyeable blocks, SMWTI plugin, and ModJS/KubeJS scripting ported across all 16 builds (26.4/26.3/26.2/26.1.2/1.21.1 x NeoForge/Forge/Fabric + Forge 1.20.1).
Spend: none

## Core Mod (29 Blocks, Forcefield Windows & Doors)
- [x] Scaffold Arc Bases repo and modflow state (w:2)
- [x] Implement 29 blocks (Hull, Roof Suite, Walls, Watchtower, Forcefield Windows, Electric Doors, Defenses) (w:5)
- [x] Forcefield Windows (`ArcRibbonGlassBlock`, standalone 16x16x2 `ArcRibbonPaneBlock` X/Z/Y, `ArcWindowConfigScreen`, per-dimension `SavedData`, `BarelyCorePayloads` sync) (w:5)
- [x] Optional Arc Effects, SMWTI, BEI/JEI/REI/EMI, ModJS, and KubeJS integrations (w:3)
- [x] 6-pass independent Art Critic loop reaching 9.5/10 with 0 z-fighting hits (w:4)

## Branding, Wiki & CurseForge
- [x] Arc Driller-style 3D Watchtower logo (`branding/icon/`) + pixel-font banners (`branding/banners/`) (w:2)
- [x] Listing kit & lint-clean `curseforge/DESCRIPTION.md` (w:2)
- [x] Wiki pages & 3D block/recipe visuals deployed (`wiki/arcbases/` in `ItMeCasey/itmecasey.com`) (w:3)
- [x] CurseForge project created & configured (**ID `1918301`**, pending moderator approval) (w:3)

## Ports & Modflow Gates (All 16 Builds)
- [x] Port forcefield windows, `SavedData` persistence, `BarelyCorePayloads` sync, `ArcWindowConfigScreen`, dyeable block tints, and `SelfTest` across all 16 builds (w:4)
- [x] Run all 5 `modflow` gates (`lint`, `review`, `server`, `client`, `join`) across all 16 builds (w:4)

## Release
- [x] Playtest approved by Casey with SMWTI, BEI, and Arc Effects loaded (w:3)
- [ ] First beta release (`v2026.12.1`) live on GitHub, Maven, and CurseForge (w:3)
