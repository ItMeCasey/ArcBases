# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-30
Summary: Arc Bases is ported to ALL 16 Minecraft builds (26.1.2/26.2/26.3/26.4 x NeoForge/Forge/Fabric + 1.21.1 x NeoForge/Forge/Fabric + 1.20.1 Forge), all 16 pass modflow lint (0 problems) and review, Arc Driller-style 3D Watchtower logo & banners pushed, wiki deployed, and CurseForge project 1918301 created.
Spend: none

## Core Mod (29 Blocks, 9.5/10 Art)
- [x] Scaffold Arc Bases repo and modflow state (w:2)
- [x] Implement 29 blocks (Hull, Roof Suite, Walls, Watchtower, Ribbon Glass, Electric Doors, Defenses) (w:5)
- [x] Optional Arc Effects integration (`preset("trail")` ribbons, `lightning` shock arcs, `rings` door pulses) (w:3)
- [x] 6-pass independent Art Critic loop reaching 9.5/10 with 0 z-fighting hits (w:4)

## Branding, Wiki & CurseForge
- [x] Arc Driller-style 3D Watchtower logo (`branding/icon/`) + pixel-font banners (`branding/banners/`) (w:2)
- [x] Listing kit & lint-clean `curseforge/DESCRIPTION.md` (w:2)
- [x] Wiki deployed via GitHub Actions (`wiki/arcbases/` in `ItMeCasey/itmecasey.com`) (w:3)
- [x] CurseForge project created (**ID `1918301`**, pending moderator approval) (w:3)
- [ ] Upload new 3D Watchtower `icon_512.png` + finish Source/Issues/Wiki/Media/PayPal on CurseForge (w:2)

## Ports & Modflow Gates (All 16 Builds)
- [x] `neoforge-26.3` — all 5 gates passed (`lint`, `review`, `server`, `client`, `join`) (w:3)
- [x] `forge-26.3`, `fabric-26.3` — `lint` 0 problems, `review` recorded (w:2)
- [x] `neoforge-26.2`, `forge-26.2`, `fabric-26.2` — `lint` 0 problems, `review` recorded (w:2)
- [x] `neoforge-26.1.2`, `forge-26.1.2`, `fabric-26.1.2` — `lint` 0 problems, `review` recorded (w:2)
- [x] `neoforge-26.4`, `forge-26.4`, `fabric-26.4` — `lint` 0 problems, `review` recorded (w:2)
- [x] `neoforge-1.21.1`, `forge-1.21.1`, `fabric-1.21.1` — `lint` 0 problems, `review` recorded (w:3)
- [x] `forge-1.20.1` — `lint` 0 problems, `review` recorded (Java 17, `ResourceLocation`, plural `loot_tables/`/`recipes/`/`tags/blocks/`) (w:3)
- [ ] Run `server`/`client`/`join` gates on the 15 newly ported builds (w:3)

## Release
- [ ] Playtest with SMWTI, BEI, and Arc Effects loaded (w:3)
- [ ] First beta release (only after Casey says "release it") (w:3)
