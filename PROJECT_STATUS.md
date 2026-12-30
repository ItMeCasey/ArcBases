# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-29
Summary: Arc Bases first iteration (29 blocks, 9.5/10 art critique, all 5 modflow gates passed on NeoForge 26.3), branding pushed, wiki deployed, and CurseForge project 1918301 created.
Spend: none

## First Iteration (NeoForge 26.3)
- [x] Scaffold Arc Bases repo and modflow state (w:2)
- [x] Implement 29 blocks (Hull, Roof Suite, Walls, Watchtower, Ribbon Glass, Electric Doors, Defenses) (w:5)
- [x] Optional Arc Effects integration (`preset("trail")` ribbons, `lightning` shock arcs, `rings` door pulses) (w:3)
- [x] 6-pass independent Art Critic loop reaching 9.5/10 with 0 z-fighting hits (w:4)
- [x] All 5 modflow gates passed (`lint`, `review`, `server`, `client`, `join`) (w:5)

## Branding, Wiki & CurseForge
- [x] 3 pixel-art icon options + full icon export sizes (`branding/icon/`) (w:2)
- [x] Pixel-font `banner.png` + `h_*.png` headers (`branding/banners/`) (w:2)
- [x] Listing kit & lint-clean `curseforge/DESCRIPTION.md` (w:2)
- [x] Wiki deployed via GitHub Actions (`wiki/arcbases/` in `ItMeCasey/itmecasey.com`) (w:3)
- [x] CurseForge project created (**ID `1918301`**, pending moderator approval) (w:3)
- [ ] Finish CurseForge Source/Issues/Wiki/Media/PayPal settings & upload `gallery/blocks_overview.png` (w:2)
- [ ] Run `modflow.py smoke` + `played` + `branded` + `curseforge` + `ci` stages (w:3)

## Ports & Release
- [ ] Port to `26.4`, `26.2`, `26.1.2`, `1.21.1` (Java 21, `ResourceLocation`), and `1.20.1` (single Forge jar, Java 17, `ResourceLocation`) (w:4)
- [ ] Playtest with SMWTI, BEI, and Arc Effects loaded (w:3)
- [ ] First beta release (only after Casey says "release it") (w:3)
