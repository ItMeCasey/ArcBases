# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-30
Summary: Arc Bases has all 12 MC 26.x builds (26.1.2/26.2/26.3/26.4 x NeoForge/Forge/Fabric) passing modflow lint with 0 problems, Arc Driller-style 3D Watchtower logo & banners pushed, wiki deployed, and CurseForge project 1918301 created.
Spend: none

## First Iteration (NeoForge 26.3)
- [x] Scaffold Arc Bases repo and modflow state (w:2)
- [x] Implement 29 blocks (Hull, Roof Suite, Walls, Watchtower, Ribbon Glass, Electric Doors, Defenses) (w:5)
- [x] Optional Arc Effects integration (`preset("trail")` ribbons, `lightning` shock arcs, `rings` door pulses) (w:3)
- [x] 6-pass independent Art Critic loop reaching 9.5/10 with 0 z-fighting hits (w:4)
- [x] All 5 modflow gates passed on `neoforge-26.3` (`lint`, `review`, `server`, `client`, `join`) (w:5)

## Branding, Wiki & CurseForge
- [x] Arc Driller-style 3D Watchtower logo (`branding/icon/`) + pixel-font banners (`branding/banners/`) (w:2)
- [x] Listing kit & lint-clean `curseforge/DESCRIPTION.md` (w:2)
- [x] Wiki deployed via GitHub Actions (`wiki/arcbases/` in `ItMeCasey/itmecasey.com`) (w:3)
- [x] CurseForge project created (**ID `1918301`**, pending moderator approval) (w:3)
- [ ] Upload new 3D Watchtower `icon_512.png` + finish Source/Issues/Wiki/Media/PayPal on CurseForge (w:2)

## Ports (MC 26.x)
- [x] `neoforge-26.3` — all 5 gates passed (w:3)
- [x] `forge-26.3`, `fabric-26.3` — lint 0 problem(s) (w:2)
- [x] `neoforge-26.2`, `forge-26.2`, `fabric-26.2` — lint 0 problem(s) (w:2)
- [x] `neoforge-26.1.2`, `forge-26.1.2`, `fabric-26.1.2` — lint 0 problem(s) (w:2)
- [x] `neoforge-26.4`, `forge-26.4`, `fabric-26.4` — lint 0 problem(s) (w:2)
- [ ] Run remaining `review`/`server`/`client`/`join` gates on the 11 new 26.x builds (w:3)

## Ports (MC 1.21.1 & 1.20.1) & Release
- [ ] Port to `1.21.1` (NeoForge / Forge / Fabric — Java 21, `ResourceLocation`) (w:4)
- [ ] Port to `1.20.1` (single Forge jar — Java 17, `ResourceLocation`) (w:4)
- [ ] Playtest with SMWTI, BEI, and Arc Effects loaded (w:3)
- [ ] First beta release (only after Casey says "release it") (w:3)
