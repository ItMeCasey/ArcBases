"""Generate Arc Bases models, beveled painted atlases, animated ribbon glass, blockstates, recipes, loot tables, tags, and lang.

Follows the Arc model style (dark gunmetal, trim, copper, hazard bands, glowing cyan, PPU=4 beveled patches).
Includes 6 dedicated roof materials plus rounded auto-connecting hull, catwalks, ribbon glass, electric doors, and defenses.
Run from repo root: python scripts/generate_assets.py
"""
import itertools
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

MODID = "arcbases"
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "common" / "src" / "main" / "resources"
ASSETS = RES / "assets" / MODID
DATA = RES / "data" / MODID
MC_TAGS = RES / "data" / "minecraft" / "tags" / "block"

PPU = 4
FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}

MATERIALS = {
    "metal": ((58, 61, 70), 5, "bevel", True),
    "hull": ((62, 66, 76), 4, "bevel", True),
    "hull_rib": ((74, 79, 92), 4, "bevel", True),
    "roof_slate": ((48, 52, 62), 4, "bevel", True),
    "roof_rib": ((80, 86, 98), 4, "bevel", False),
    "solar": ((30, 58, 108), 5, "bevel", False),
    "trim": ((104, 109, 122), 5, "bevel", True),
    "steel": ((142, 148, 160), 6, "bevel", False),
    "flat": ((54, 57, 66), 4, None, False),
    "dark": ((38, 40, 48), 3, "bevel", False),
    "black": ((20, 21, 27), 2, "soft", False),
    "concrete": ((124, 128, 132), 8, "bevel", False),
    "concrete_dark": ((82, 85, 92), 6, "bevel", False),
    "bronze": ((86, 66, 56), 6, "bevel", True),
    "copper": ((200, 108, 64), 9, "bevel", False),
    "gold": ((226, 176, 58), 9, "bevel", False),
    "hazard": ((232, 184, 56), 5, "bevel", False),
    "vent": ((66, 69, 78), 4, "bevel", False),
    "cyan": ((46, 196, 214), 8, "soft", False),
    "cyan_bright": ((148, 244, 255), 6, "soft", False),
    "green": ((59, 227, 122), 8, "soft", False),
    "amber": ((245, 181, 61), 8, "soft", False),
    "red": ((250, 62, 96), 10, "soft", False),
    "sandbag": ((178, 152, 112), 10, "soft", False),
    "sandbag_alt": ((164, 139, 101), 9, "soft", False),
    "sandbag_seam": ((112, 92, 64), 6, "soft", False),
    "wire": ((172, 180, 192), 8, "soft", False),
    "glass_tint": ((120, 214, 236), 4, "soft", False),
}


def box(start, end, material="metal", glows=False, rotate=None):
    return {"from": start, "to": end, "material": material, "glows": glows, "rotate": rotate}


def shade(color, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in color[:3])


def patch(material, width, height, rng):
    base, grain, edge, rivets = MATERIALS[material]
    image = Image.new("RGBA", (width, height))
    alpha = 180 if material == "glass_tint" else 255
    for y in range(height):
        for x in range(width):
            image.putpixel((x, y), shade(base, rng.randint(-grain, grain)) + (alpha,))
    d = ImageDraw.Draw(image)
    if material == "hazard":
        for y in range(height):
            for x in range(width):
                if (x + y) // 5 % 2:
                    image.putpixel((x, y), shade((30, 28, 28), rng.randint(-3, 3)) + (255,))
    if material == "solar":
        # High-contrast sapphire photovoltaic cell grid with crisp silver busbars
        for x in range(0, width, 10):
            d.line([x, 0, x, height - 1], fill=(162, 194, 232, 255))
        for y in range(0, height, 8):
            d.line([0, y, width - 1, y], fill=(108, 148, 202, 255))
        if width > 8 and height > 8:
            d.line([2, height - 4, width - 3, 3], fill=(138, 188, 248, 130))
            d.line([5, height - 3, width - 2, 6], fill=(164, 212, 255, 80))
    if material == "roof_slate" and width >= 12 and height >= 12:
        # Standing-seam roof corrugation ridges
        for x in range(6, width - 2, 8):
            d.line([x, 0, x, height - 1], fill=shade(base, -22) + (255,))
            if x + 1 < width:
                d.line([x + 1, 0, x + 1, height - 1], fill=shade(base, 24) + (255,))
    if material == "vent" and width > 6 and height > 6:
        for x in range(3, max(4, width - 3), 5):
            x1 = min(width - 2, x + 2)
            if x1 >= x:
                d.rectangle([x, 2, x1, height - 3], fill=(18, 19, 24, 255))
            if x + 3 < width - 1:
                d.line([x + 3, 2, x + 3, height - 3], fill=shade(base, 36) + (255,))
    if material in ("cyan", "cyan_bright", "green", "amber", "red") and min(width, height) >= 3:
        inset = max(1, min(width, height) // 4)
        if width - 1 - inset > inset and height - 1 - inset > inset:
            d.rectangle([inset, inset, width - 1 - inset, height - 1 - inset], fill=shade(base, 65) + (255,))
    if material == "cyan_bright" and width >= 18 and height >= 10:
        # Subtle UI scanlines & telemetry grid so console screens & beacons feel alive
        for y in range(2, height - 2, 4):
            d.line([2, y, width - 3, y], fill=shade(base, -28) + (255,))
        d.line([2, height // 2, width - 3, height // 2], fill=(235, 255, 255, 255))
        if width >= 20:
            for x in range(4, width - 4, 6):
                bar_h = max(2, (x * 7) % max(3, height - 6))
                d.rectangle([x, height - 3 - bar_h, x + 2, height - 3], fill=(220, 255, 255, 255))
    if material == "copper" and min(width, height) >= 6:
        d.line([1, height // 2, width - 2, height // 2], fill=shade(base, 38) + (255,))
    if material in ("sandbag", "sandbag_alt") and height >= 6:
        # Woven burlap cross-hatch + subtle shaded pillow belly
        for y in range(0, height, 4):
            d.line([0, y, width - 1, y], fill=shade(base, -14) + (255,))
        for x in range(0, width, 6):
            d.line([x, 0, x, height - 1], fill=shade(base, -10) + (255,))
        # Darkened bottom fold for plump rounded look
        d.line([0, height - 1, width - 1, height - 1], fill=shade(base, -34) + (255,))
        d.line([0, 0, width - 1, 0], fill=shade(base, 22) + (255,))
    # Seamless brushed Arc aesthetic: NO dark outline box around every tiny sub-part!
    # Apply only a very subtle micro-bevel on large primary plates (min side >= 32 px).
    if edge and min(width, height) >= 32:
        strength = 0.35 if edge == "bevel" else 0.2
        d.line([0, 0, width - 1, 0], fill=shade(base, 28 * strength) + (alpha,))
        d.line([0, 0, 0, height - 1], fill=shade(base, 18 * strength) + (alpha,))
        d.line([0, height - 1, width - 1, height - 1], fill=shade(base, -22 * strength) + (alpha,))
        d.line([width - 1, 0, width - 1, height - 1], fill=shade(base, -14 * strength) + (alpha,))
    if rivets and width >= 16 and height >= 16:
        for x in (4, width - 6):
            for y in (4, height - 6):
                d.rectangle([x, y, x + 1, y + 1], fill=shade(base, -34) + (255,))
                d.point((x, y), fill=shade(base, 62) + (255,))
    for _ in range(width * height // 200 if material in ("metal", "hull", "hull_rib", "trim", "concrete", "roof_slate") else 0):
        x, y = rng.randint(2, max(2, width - 3)), rng.randint(2, max(2, height - 3))
        if x < width and y < height:
            stain = 18 if rng.random() < 0.6 else -16
            image.putpixel((x, y), shade(base, stain) + (255,))
    return image


def face_size(element, face):
    a, b = FACES[face]
    return tuple(max(1, int(math.ceil((element["to"][i] - element["from"][i]) * PPU - 1e-6))) for i in (a, b))


def bake(models, atlas_name="arcbases_atlas"):
    keys = sorted(
        {(e["material"], *face_size(e, f)) for elements in models.values() for e in elements for f in FACES},
        key=lambda k: (-k[2], -k[1], k[0]),
    )
    size = 128
    while True:
        spots, x, y, row = {}, 0, 0, 0
        ok = True
        for key in keys:
            _, w, h = key
            if w > size or h > size:
                ok = False
                break
            if x + w > size:
                x, y, row = 0, y + row, 0
            spots[key] = (x, y)
            x, row = x + w, max(row, h)
        if ok and y + row <= size:
            break
        size *= 2
    atlas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for key, spot in spots.items():
        material, w, h = key
        atlas.paste(patch(material, w, h, random.Random(f"{material}_{w}x{h}")), spot)
    unit = 16.0 / size
    result = {}
    for name, elements in models.items():
        out = []
        for e in elements:
            faces = {}
            for f in FACES:
                w, h = face_size(e, f)
                x, y = spots[(e["material"], w, h)]
                face_entry = {"uv": [x * unit, y * unit, (x + w) * unit, (y + h) * unit], "texture": "#atlas"}
                if e["material"] in ("cyan", "cyan_bright") or name.startswith("arc_hull_"):
                    face_entry["tintindex"] = 0
                faces[f] = face_entry
            el = {"from": [round(v, 3) for v in e["from"]], "to": [round(v, 3) for v in e["to"]], "faces": faces}
            if e["glows"]:
                el["light_emission"] = 15
            if e["rotate"]:
                el["rotation"] = e["rotate"]
            out.append(el)
        result[name] = out
    return atlas, result, f"{MODID}:block/{atlas_name}"


def check_zfight(models):
    def faces_of(b):
        lo, hi = b["from"], b["to"]
        for axis in range(3):
            yield axis, +1, hi[axis]
            yield axis, -1, lo[axis]

    def clash(a, b):
        for ax, s, p in faces_of(a):
            for ax2, s2, p2 in faces_of(b):
                if ax != ax2 or s != s2 or abs(p - p2) > 1e-5:
                    continue
                area = 1.0
                for o in range(3):
                    if o == ax:
                        continue
                    lo = max(a["from"][o], b["from"][o])
                    hi = min(a["to"][o], b["to"][o])
                    if hi - lo <= 1e-5:
                        area = 0.0
                        break
                    area *= hi - lo
                if area > 1e-5:
                    return ax, s, p, area
        return None

    bad = 0
    for name, elems in models.items():
        boxes = [e for e in elems if not e.get("rotate")]
        hits = []
        for a, b in itertools.combinations(boxes, 2):
            hit = clash(a, b)
            if hit:
                hits.append((a, b, hit))
        if hits:
            bad += len(hits)
            print(f"ZFIGHT {name}: {len(hits)}")
            for a, b, (ax, s, p, area) in hits[:6]:
                print(f"  {'xyz'[ax]}{'+' if s > 0 else '-'}@{p}: {a['material']} {a['from']}-{a['to']} vs {b['material']} {b['from']}-{b['to']}")
    return bad


def make_ribbon_glass_texture(path):
    """Creates a 64x64x16-frame animated translucent glass texture with smooth waving cyan ribbons and micro-bevel frame."""
    w, h, frames = 64, 64, 16
    sheet = Image.new("RGBA", (w, h * frames), (0, 0, 0, 0))
    for f in range(frames):
        phase = (f / frames) * math.tau
        img = Image.new("RGBA", (w, h), (112, 198, 228, 96))
        px = img.load()
        for y in range(h):
            for x in range(w):
                sheen = 22 if ((x + y + f * 4) % 64) < 6 else 0
                r, g, b, a = 110 + sheen, 196 + sheen, 228 + sheen, 96 + sheen * 2
                for idx, (base_y, amp, freq, spd, thick) in enumerate((
                    (17.0, 5.5, 2.0, 1.0, 3.2),
                    (32.0, 7.2, 1.0, -1.0, 4.2),
                    (47.0, 4.8, 2.0, 1.0, 2.8),
                )):
                    cy = base_y + math.sin((x / w) * math.tau * freq + phase * spd + idx * 1.3) * amp
                    dist = abs(y - cy)
                    if dist < thick + 4.0:
                        core = max(0.0, 1.0 - dist / thick)
                        halo = max(0.0, 1.0 - dist / (thick + 4.0))
                        a = min(255, int(a + halo * 135 + core * 140))
                        r = min(255, int(r * (1 - halo * 0.65) + (46 + core * 185) * halo * 0.65))
                        g = min(255, int(g * (1 - halo * 0.5) + (212 + core * 43) * halo * 0.5))
                        b = min(255, int(b * (1 - halo * 0.4) + (240 + core * 15) * halo * 0.4))
                # Subtle dark-gunmetal micro-bevel frame so glass seats tightly against Arc Hull
                if x in (0, w - 1) or y in (0, h - 1):
                    r, g, b, a = 54, 72, 90, 225
                elif x in (1, w - 2) or y in (1, h - 2):
                    r, g, b, a = 104, 210, 232, 165
                px[x, y] = (r, g, b, a)
        sheet.paste(img, (0, f * h))
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(path)
    meta = {"animation": {"frametime": 2, "interpolate": True}}
    path.with_suffix(".png.mcmeta").write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")


# ---- Hull (seamless auto-connect, inset 0.08px behind face plates so ZERO z-fighting AND zero sky slits!) ----
def m_hull_core():
    return [box([0.08, 0.08, 0.08], [15.92, 15.92, 15.92], "hull")]


def m_hull_face_north():
    return [
        box([1.6, 1.6, 0.0], [14.4, 14.4, 0.5], "hull"),
        box([0.5, 1.6, 0.1], [1.6, 14.4, 0.5], "trim"),
        box([14.4, 1.6, 0.1], [15.5, 14.4, 0.5], "trim"),
        box([1.6, 0.5, 0.1], [14.4, 1.6, 0.5], "trim"),
        box([1.6, 14.4, 0.1], [14.4, 15.5, 0.5], "trim"),
    ]


def m_hull_face_south():
    return [
        box([1.6, 1.6, 15.5], [14.4, 14.4, 16.0], "hull"),
        box([0.5, 1.6, 15.5], [1.6, 14.4, 15.9], "trim"),
        box([14.4, 1.6, 15.5], [15.5, 14.4, 15.9], "trim"),
        box([1.6, 0.5, 15.5], [14.4, 1.6, 15.9], "trim"),
        box([1.6, 14.4, 15.5], [14.4, 15.5, 15.9], "trim"),
    ]


def m_hull_face_west():
    return [
        box([0.0, 1.6, 1.6], [0.5, 14.4, 14.4], "hull"),
        box([0.1, 1.6, 0.5], [0.5, 14.4, 1.6], "trim"),
        box([0.1, 1.6, 14.4], [0.5, 14.4, 15.5], "trim"),
        box([0.1, 0.5, 1.6], [0.5, 1.6, 14.4], "trim"),
        box([0.1, 14.4, 1.6], [0.5, 15.5, 14.4], "trim"),
    ]


def m_hull_face_east():
    return [
        box([15.5, 1.6, 1.6], [16.0, 14.4, 14.4], "hull"),
        box([15.5, 1.6, 0.5], [15.9, 14.4, 1.6], "trim"),
        box([15.5, 1.6, 14.4], [15.9, 14.4, 15.5], "trim"),
        box([15.5, 0.5, 1.6], [15.9, 1.6, 14.4], "trim"),
        box([15.5, 14.4, 1.6], [15.9, 15.5, 14.4], "trim"),
    ]


def m_hull_face_up():
    return [
        box([1.6, 15.5, 1.6], [14.4, 16.0, 14.4], "hull"),
        box([0.5, 15.5, 1.6], [1.6, 15.9, 14.4], "trim"),
        box([14.4, 15.5, 1.6], [15.5, 15.9, 14.4], "trim"),
        box([1.6, 15.5, 0.5], [14.4, 15.9, 1.6], "trim"),
        box([1.6, 15.5, 14.4], [14.4, 15.9, 15.5], "trim"),
    ]


def m_hull_face_down():
    return [
        box([1.6, 0.0, 1.6], [14.4, 0.5, 14.4], "hull"),
        box([0.5, 0.1, 1.6], [1.6, 0.5, 14.4], "trim"),
        box([14.4, 0.1, 1.6], [15.5, 0.5, 14.4], "trim"),
        box([1.6, 0.1, 0.5], [14.4, 0.5, 1.6], "trim"),
        box([1.6, 0.1, 14.4], [14.4, 0.5, 15.5], "trim"),
    ]


def m_hull_full_item():
    e = [box([0.5, 0.5, 0.5], [15.5, 15.5, 15.5], "hull")]
    for f in (m_hull_face_north, m_hull_face_south, m_hull_face_west, m_hull_face_east, m_hull_face_up, m_hull_face_down):
        e += f()
    # Symmetric copper belt & cyan micro-bars integrated on all 4 horizontal faces
    e += [
        box([3.2, 7.6, 15.98], [12.8, 8.4, 16.16], "copper"),
        box([3.2, 7.6, -0.16], [12.8, 8.4, 0.02], "copper"),
        box([15.98, 7.6, 3.2], [16.16, 8.4, 12.8], "copper"),
        box([-0.16, 7.6, 3.2], [0.02, 8.4, 12.8], "copper"),
        box([4.4, 12.2, 15.98], [11.6, 12.9, 16.18], "cyan_bright", True),
        box([4.4, 12.2, -0.18], [11.6, 12.9, 0.02], "cyan_bright", True),
        box([15.98, 12.2, 4.4], [16.18, 12.9, 11.6], "cyan_bright", True),
        box([-0.18, 12.2, 4.4], [0.02, 12.9, 11.6], "cyan_bright", True),
    ]
    return e


# ---- Clean Seamless Sloped Ramp (NO fake stair-step slabs poking through!) ----
def m_ramp():
    return [
        # Clean solid base toe & rear support column (tucked strictly BELOW the 45° diagonal y <= z)
        box([0.0, 0.0, 0.0], [16.0, 1.6, 16.0], "dark"),
        box([0.0, 1.6, 14.4], [16.0, 14.6, 16.0], "trim"),
        # Solid underside wedge brace (stays strictly under the 45° deck!)
        box([0.2, 1.6, 6.0], [15.8, 5.4, 14.4], "hull"),
        box([0.2, 5.4, 10.2], [15.8, 9.8, 14.4], "hull"),
        box([0.2, 9.8, 13.0], [15.8, 14.2, 14.4], "hull"),
        # Single continuous 45° anti-slip deck plate (NO protruding steps!)
        box([1.62, 6.2, -3.2], [14.38, 8.2, 19.2], "vent",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        # Two crisp continuous 45° beveled side cheek curbs framing the ramp
        box([0.0, 5.8, -3.2], [1.6, 8.8, 19.2], "trim",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        box([14.4, 5.8, -3.2], [16.0, 8.8, 19.2], "trim",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        # Clean hazard toe lip & copper top rear cap
        box([1.6, 0.3, -0.1], [14.4, 1.5, 0.35], "hazard"),
        box([0.0, 14.6, 14.0], [16.0, 16.0, 16.0], "copper"),
        box([3.2, 14.9, 15.92], [12.8, 15.7, 16.12], "cyan_bright", True),
    ]


# ---- Clean Seamless Roof Suite (single smooth 45° planes — ZERO wedding-cake slabs!) ----
def m_roof_panel():
    """Sleek continuous 45° standing-seam Arc roof panel with clean fascia toe & ridge cap."""
    return [
        # Solid base eave & rear support strictly BELOW the 45° slope (never pokes through!)
        box([0.1, 0.0, 0.0], [15.9, 1.6, 16.0], "dark"),
        box([0.1, 1.6, 14.4], [15.9, 14.8, 16.0], "trim"),
        box([0.2, 1.6, 6.2], [15.8, 5.6, 14.4], "hull"),
        box([0.2, 5.6, 10.6], [15.8, 9.8, 14.4], "hull"),
        # Single continuous 45° standing-seam roof sheathing plate
        box([0.0, 6.4, -3.2], [16.0, 8.6, 19.2], "roof_slate",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        # Crisp standing-seam metal ribs running cleanly down the smooth slope
        box([2.2, 8.6, -2.8], [3.6, 9.3, 18.8], "roof_rib",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        box([7.3, 8.6, -2.8], [8.7, 9.4, 18.8], "copper",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        box([12.4, 8.6, -2.8], [13.8, 9.3, 18.8], "roof_rib",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        # Top copper ridge flashing & clean fascia drip
        box([0.0, 14.8, 14.0], [16.0, 16.0, 16.0], "copper"),
        box([2.0, 0.4, -0.1], [14.0, 1.3, 0.2], "copper"),
    ]


def m_roof_ridge():
    """Sleek low-profile dual-pitched Arc roof ridge cap with copper channel & recessed cyan slit."""
    return [
        box([0.1, 0.0, 0.0], [15.9, 2.2, 16.0], "dark"),
        box([0.2, 2.2, 2.6], [15.8, 4.8, 13.4], "roof_slate"),
        # Dual-pitched standing-seam wings tucked cleanly inside footprint (staggered X to eliminate coplanar z-fighting)
        box([0.04, 5.2, 0.0], [15.96, 6.8, 8.2], "roof_slate",
            rotate={"origin": [8, 8.0, 8], "axis": "x", "angle": -22.5}),
        box([0.06, 5.2, 7.8], [15.94, 6.8, 16.0], "roof_slate",
            rotate={"origin": [8, 8.0, 8], "axis": "x", "angle": 22.5}),
        # Wider chamfered gunmetal & copper channel crown
        box([0.0, 6.8, 6.0], [16.0, 8.4, 10.0], "trim"),
        box([0.02, 8.4, 6.4], [15.98, 9.4, 9.6], "copper"),
        # Thin recessed glowing cyan apex slit seated cleanly inside channel
        box([0.02, 9.4, 7.5], [15.98, 9.68, 8.5], "cyan_bright", True),
    ]


def m_roof_corner():
    """Sleek angled chamfered hip-roof corner (NO wedding-cake steps!) matching Roof Panel slope."""
    return [
        # Solid square eave base & crisp gunmetal corner fascia
        box([0.0, 0.0, 0.0], [16.0, 2.0, 16.0], "dark"),
        box([0.0, 2.0, 0.0], [16.0, 2.8, 16.0], "trim"),
        # Back high corner parapet tying seamlessly into adjacent Roof Panels on +X and +Z
        box([13.2, 2.8, 13.2], [16.0, 14.8, 16.0], "roof_slate"),
        box([13.0, 14.8, 13.0], [16.0, 16.0, 16.0], "copper"),
        # Two smooth meeting 45° sloped roof wings forming a crisp modern hip corner
        box([0.04, 6.2, -2.8], [15.96, 8.2, 18.8], "roof_slate",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        box([-2.8, 6.1, 0.04], [18.8, 8.1, 15.96], "roof_slate",
            rotate={"origin": [8, 8, 8], "axis": "z", "angle": 45}),
        # Clean copper ridge spine seam running up the hip crest
        box([7.1, 7.6, -1.6], [8.9, 9.2, 17.6], "copper",
            rotate={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
        box([2.4, 0.5, -0.08], [15.4, 1.3, 0.08], "copper"),
        box([-0.08, 0.5, 2.4], [0.08, 1.3, 15.4], "copper"),
    ]


def m_roof_eave():
    """Finished Arc roof eave/fascia overhang with copper drip gutter, soffit glow & gusset brackets."""
    return [
        # Rear armored wall backing with horizontal copper trim on ALL exposed sides
        box([0.0, 0.0, 8.4], [16.0, 10.0, 16.0], "hull"),
        box([-0.04, 5.6, 8.3], [16.04, 7.0, 16.1], "copper"),
        # Full-width overhanging roof deck & trim soffit
        box([0.0, 12.2, 0.0], [16.0, 16.0, 16.0], "roof_slate"),
        box([0.0, 10.0, 0.0], [16.0, 12.2, 16.0], "trim"),
        # Continuous copper front drip gutter & top coping rail
        box([-0.04, 11.0, -0.45], [16.04, 13.8, 0.0], "copper"),
        box([-0.04, 13.8, -0.45], [16.04, 15.6, 0.0], "trim"),
        # Glowing cyan soffit under-light strip
        box([2.8, 9.4, 2.6], [13.2, 9.94, 4.8], "cyan_bright", True),
        # Symmetrical solid gusset brackets tying soffit to wall
        box([1.4, 3.6, 4.2], [3.2, 9.96, 8.4], "metal"),
        box([12.8, 3.6, 4.2], [14.6, 9.96, 8.4], "metal"),
    ]


def m_roof_skylight():
    """Thick beveled gunmetal skylight curb with steel/copper mullions & glowing cyan glass."""
    return [
        box([0.0, 9.6, 0.0], [16.0, 16.0, 2.2], "trim"),
        box([0.0, 9.6, 13.8], [16.0, 16.0, 16.0], "trim"),
        box([0.0, 9.6, 2.2], [2.2, 16.0, 13.8], "trim"),
        box([13.8, 9.6, 2.2], [16.0, 16.0, 13.8], "trim"),
        # Copper corner anchor plates
        box([-0.06, 14.0, -0.06], [2.4, 16.08, 2.4], "copper"),
        box([13.6, 14.0, -0.06], [16.06, 16.08, 2.4], "copper"),
        box([-0.06, 14.0, 13.6], [2.4, 16.08, 16.06], "copper"),
        box([13.6, 14.0, 13.6], [16.06, 16.08, 16.06], "copper"),
        # Matched steel cross-mullions with thin copper cap strips
        box([7.2, 11.4, 2.2], [8.8, 15.6, 13.8], "metal"),
        box([2.2, 11.4, 7.2], [7.2, 15.6, 8.8], "metal"),
        box([8.8, 11.4, 7.2], [13.8, 15.6, 8.8], "metal"),
        box([7.5, 15.6, 2.2], [8.5, 16.0, 13.8], "copper"),
        box([2.2, 15.6, 7.5], [7.2, 16.0, 8.5], "copper"),
        box([8.8, 15.6, 7.5], [13.8, 16.0, 8.5], "copper"),
        # Rich cyan ribbon glass panes inside frame
        box([2.2, 12.6, 2.2], [7.2, 14.2, 7.2], "glass_tint", True),
        box([8.8, 12.6, 2.2], [13.8, 14.2, 7.2], "glass_tint", True),
        box([2.2, 12.6, 8.8], [7.2, 14.2, 13.8], "glass_tint", True),
        box([8.8, 12.6, 8.8], [13.8, 14.2, 13.8], "glass_tint", True),
    ]


def m_solar_roof():
    """High-contrast Arc photovoltaic solar roof slab with beveled frame, sleek busbar, and power strip."""
    return [
        box([0.0, 0.0, 0.0], [16.0, 4.0, 16.0], "dark"),
        box([0.2, 4.0, 0.2], [15.8, 7.6, 15.8], "hull"),
        box([0.0, 7.6, 0.0], [16.0, 9.6, 1.5], "trim"),
        box([0.0, 7.6, 14.5], [16.0, 9.6, 16.0], "trim"),
        box([0.0, 7.6, 1.5], [1.5, 9.6, 14.5], "trim"),
        box([14.5, 7.6, 1.5], [16.0, 9.6, 14.5], "trim"),
        box([1.5, 7.6, 1.5], [14.5, 9.1, 14.5], "solar"),
        # Sleek symmetrical junction rails & corner clamp box
        box([7.7, 9.1, 1.5], [8.3, 9.4, 14.5], "copper"),
        box([1.5, 9.1, 7.7], [7.7, 9.4, 8.3], "steel"),
        box([8.3, 9.1, 7.7], [14.5, 9.4, 8.3], "steel"),
        box([12.2, 9.1, 12.2], [14.4, 9.7, 14.4], "copper"),
        # Glowing cyan status bars on front & back aprons
        box([4.2, 5.2, -0.1], [11.8, 6.2, 0.18], "cyan_bright", True),
        box([4.2, 5.2, 15.82], [11.8, 6.2, 16.1], "cyan_bright", True),
    ]


# ---- Catwalk, Pillar, Hatch, Grate, Light Strip ----
def m_catwalk_deck():
    return [
        box([0.1, 0, 0.1], [15.9, 1.48, 15.9], "dark"),
        box([0.2, 1.5, 0.2], [15.8, 2.2, 15.8], "vent"),
        box([0, 1.48, 0], [16, 2.25, 1.0], "trim"),
        box([0, 1.48, 15], [16, 2.25, 16], "trim"),
        box([0, 1.48, 1.0], [1.0, 2.25, 15], "trim"),
        box([15, 1.48, 1.0], [16, 2.25, 15], "trim"),
    ]


def m_catwalk_rail_n():
    return [
        box([0.5, 2.25, 0.4], [1.6, 15.2, 1.5], "steel"),
        box([14.4, 2.25, 0.4], [15.5, 15.2, 1.5], "steel"),
        box([0, 15.2, 0.2], [16, 16.0, 1.7], "trim"),
        box([1.6, 8.2, 0.6], [14.4, 9.2, 1.3], "copper"),
    ]


def m_catwalk_item():
    e = m_catwalk_deck()
    e += [
        # Thickened corner stanchions with mid-rail & kickplate
        box([0.4, 2.25, 0.3], [1.8, 14.6, 1.7], "steel"),
        box([14.2, 2.25, 0.3], [15.6, 14.6, 1.7], "steel"),
        box([0.0, 14.6, 0.1], [16.0, 15.6, 1.9], "trim"),
        box([1.8, 8.2, 0.6], [14.2, 9.2, 1.4], "copper"),
        box([1.8, 2.25, 0.6], [14.2, 3.6, 1.3], "dark"),
        box([0.4, 2.25, 14.3], [1.8, 14.6, 15.7], "steel"),
        box([14.2, 2.25, 14.3], [15.6, 14.6, 15.7], "steel"),
        box([0.0, 14.6, 14.1], [16.0, 15.6, 15.9], "trim"),
        box([1.8, 8.2, 14.6], [14.2, 9.2, 15.4], "copper"),
        box([1.8, 2.25, 14.7], [14.2, 3.6, 15.4], "dark"),
    ]
    return e


def m_pillar_core():
    return [
        # Solid base plinth and capital
        box([3.2, 0.0, 3.2], [12.8, 1.8, 12.8], "trim"),
        box([3.2, 14.2, 3.2], [12.8, 16.0, 12.8], "trim"),
        # Clean centered octagonal core shaft
        box([4.4, 1.8, 4.4], [11.6, 14.2, 11.6], "metal"),
        # Chamfered corner trim ribs
        box([4.1, 1.82, 4.1], [5.2, 14.18, 5.2], "steel"),
        box([10.8, 1.82, 4.1], [11.9, 14.18, 5.2], "steel"),
        box([4.1, 1.82, 10.8], [5.2, 14.18, 11.9], "steel"),
        box([10.8, 1.82, 10.8], [11.9, 14.18, 11.9], "steel"),
        # Full-wrap copper collar & glowing cyan status ring
        box([3.9, 7.1, 3.9], [12.1, 8.9, 12.1], "copper"),
        box([4.15, 11.0, 4.15], [11.85, 12.0, 11.85], "cyan_bright", True),
    ]


def m_pillar_arm_n():
    return [
        box([5.2, 5.2, 0], [10.8, 10.8, 4.2], "metal"),
        box([4.8, 4.8, 0.5], [11.2, 11.2, 1.6], "trim"),
    ]


def m_floor_hatch(opened=False):
    frame = [
        box([0, 0, 0], [16, 2.8, 2.2], "trim"),
        box([0, 0, 13.8], [16, 2.8, 16], "trim"),
        box([0, 0, 2.2], [2.2, 2.8, 13.8], "trim"),
        box([13.8, 0, 2.2], [16, 2.8, 13.8], "trim"),
    ]
    if not opened:
        frame += [
            box([2.2, 0.5, 2.2], [13.8, 2.4, 13.8], "hull"),
            box([3.2, 2.4, 3.2], [12.8, 2.9, 12.8], "dark"),
            box([5.6, 2.92, 4.2], [10.4, 3.5, 5.6], "copper"),
            box([4.6, 2.92, 11.4], [11.4, 3.35, 12.6], "hazard"),
            box([3.6, 2.92, 7.4], [12.4, 3.35, 8.6], "cyan_bright", True),
            # Rear heavy hinges
            box([3.4, 2.8, 13.0], [5.4, 3.6, 14.2], "steel"),
            box([10.6, 2.8, 13.0], [12.6, 3.6, 14.2], "steel"),
        ]
    else:
        frame += [
            box([2.2, 2.8, 13.2], [13.8, 15.5, 15.6], "hull"),
            box([3.2, 3.8, 12.8], [12.8, 14.5, 13.2], "dark"),
            box([6.0, 12.0, 12.4], [10.0, 13.2, 12.8], "copper"),
        ]
    return frame


def m_grate():
    e = [
        box([0, 13.0, 0], [16, 16, 1.6], "trim"),
        box([0, 13.0, 14.4], [16, 16, 16], "trim"),
        box([0, 13.0, 1.6], [1.6, 16, 14.4], "trim"),
        box([14.4, 13.0, 1.6], [16, 16, 14.4], "trim"),
    ]
    for z in (2.8, 5.2, 7.6, 10.0, 12.4):
        e.append(box([1.6, 13.4, z], [14.4, 15.6, z + 1.0], "steel"))
    for x in (4.8, 10.6):
        e.append(box([x, 13.1, 1.6], [x + 0.6, 13.4, 14.4], "dark"))
    return e


def m_light_strip():
    # Ceiling-mounted default (Blockstate rotates for all 6 faces)
    return [
        box([1.5, 14.2, 5.5], [14.5, 16.0, 10.5], "trim"),
        box([2.2, 13.8, 6.2], [13.8, 14.2, 9.8], "dark"),
        box([2.8, 13.5, 6.8], [13.2, 13.8, 9.2], "cyan_bright", True),
        box([1.0, 14.6, 6.0], [1.5, 15.8, 10.0], "copper"),
        box([14.5, 14.6, 6.0], [15.0, 15.8, 10.0], "copper"),
    ]


def m_light_strip_item():
    # Face-up item icon so the glowing cyan lens pops brightly in the inventory & previews!
    return [
        box([1.5, 6.0, 5.5], [14.5, 7.8, 10.5], "trim"),
        box([2.2, 7.8, 6.2], [13.8, 8.2, 9.8], "dark"),
        box([2.6, 8.2, 6.6], [13.4, 8.7, 9.4], "cyan_bright", True),
        box([0.9, 6.2, 5.8], [1.5, 7.6, 10.2], "copper"),
        box([14.5, 6.2, 5.8], [15.1, 7.6, 10.2], "copper"),
    ]


# ---- Electric Doors (with open & closed visual states + hydraulic accents) ----
def m_door_frame(is_shutter=False, opened=False):
    mat_accent = "hazard" if is_shutter else "copper"
    e = [
        box([0, 0, 5.2], [2.4, 16, 10.8], "metal"),
        box([13.6, 0, 5.2], [16, 16, 10.8], "metal"),
        box([-0.1, 0.04, 4.6], [2.6, 1.8, 11.4], "trim"),
        box([13.4, 0.04, 4.6], [16.1, 1.8, 11.4], "trim"),
        box([2.4, 0.02, 6.2], [13.6, 0.8, 9.8], "dark"),
        # Wrap-around solid jamb collars (no floating side tabs!)
        box([-0.08, 9.8, 4.8], [2.48, 12.8, 11.2], mat_accent),
        box([13.52, 9.8, 4.8], [16.08, 12.8, 11.2], mat_accent),
        box([0.2, 13.4, 4.7], [2.2, 14.6, 5.2], "cyan_bright", True),
        box([13.8, 13.4, 4.7], [15.8, 14.6, 5.2], "cyan_bright", True),
    ]
    if not opened:
        if not is_shutter:
            e += [
                box([2.42, 0.8, 6.6], [8.0, 15.98, 9.4], "hull"),
                box([8.0, 0.8, 6.6], [13.58, 15.98, 9.4], "hull"),
                box([7.0, 3.6, 6.18], [7.92, 12.4, 6.58], "trim"),
                box([8.08, 3.6, 6.18], [9.0, 12.4, 6.58], "trim"),
                box([3.2, 5.0, 6.3], [7.0, 6.0, 6.6], "dark"),
                box([9.0, 5.0, 6.3], [12.8, 6.0, 6.6], "dark"),
                box([3.6, 12.6, 6.2], [6.6, 13.8, 6.58], "cyan_bright", True),
                box([9.4, 12.6, 6.2], [12.4, 13.8, 6.58], "cyan_bright", True),
            ]
        else:
            for i in range(4):
                y0 = 0.82 + i * 3.78
                e.append(box([2.42, y0, 6.7], [13.58, y0 + 3.74, 9.3], "metal" if i % 2 == 0 else "dark"))
            e.append(box([2.42, 0.82, 6.34], [13.58, 2.5, 6.68], "hazard"))
            e.append(box([2.42, 12.2, 6.34], [13.58, 13.4, 6.68], "copper"))
    else:
        if not is_shutter:
            e += [
                box([2.42, 0.82, 6.6], [3.6, 15.98, 9.4], "hull"),
                box([12.4, 0.82, 6.6], [13.58, 15.98, 9.4], "hull"),
            ]
        else:
            # Distinct hazard caution floor tracks for open blast shutter
            e += [
                box([2.42, 0.08, 6.0], [3.6, 0.9, 10.0], "hazard"),
                box([12.4, 0.08, 6.0], [13.58, 0.9, 10.0], "hazard"),
            ]
    return e


def m_door_frame_upper(is_shutter=False, opened=False):
    mat_accent = "hazard" if is_shutter else "copper"
    # Thin 2px top header (y=14..16) so the doorway is a full, tall walk-through opening!
    e = [
        box([0, 0, 5.2], [2.4, 14.0, 10.8], "metal"),
        box([13.6, 0, 5.2], [16, 14.0, 10.8], "metal"),
        box([0, 14.0, 4.8], [16, 16, 11.2], "trim"),
        box([2.4, 13.6, 5.6], [13.6, 14.0, 10.4], "dark"),
        box([4.2, 14.5, 4.5], [11.8, 15.5, 4.8], "cyan_bright", True),
        box([4.2, 14.5, 11.2], [11.8, 15.5, 11.5], "cyan_bright", True),
        box([0.6, 3.0, 4.7], [1.9, 6.5, 5.2], mat_accent),
        box([14.1, 3.0, 4.7], [15.4, 6.5, 5.2], mat_accent),
        box([0.6, 3.0, 10.8], [1.9, 6.5, 11.3], mat_accent),
        box([14.1, 3.0, 10.8], [15.4, 6.5, 11.3], mat_accent),
    ]
    if not opened:
        if not is_shutter:
            e += [
                box([2.42, 0.02, 6.6], [8.0, 13.58, 9.4], "hull"),
                box([8.0, 0.02, 6.6], [13.58, 13.58, 9.4], "hull"),
                box([4.2, 9.0, 6.18], [11.8, 10.2, 6.58], "cyan_bright", True),
                box([4.2, 9.0, 9.42], [11.8, 10.2, 9.82], "cyan_bright", True),
            ]
        else:
            for i in range(4):
                y0 = 0.04 + i * 3.38
                e.append(box([2.42, y0, 6.7], [13.58, y0 + 3.34, 9.3], "metal" if i % 2 == 0 else "dark"))
    else:
        if not is_shutter:
            e += [
                box([2.42, 0.02, 6.6], [3.5, 13.58, 9.4], "hull"),
                box([12.5, 0.02, 6.6], [13.58, 13.58, 9.4], "hull"),
            ]
        else:
            # Roll-up shutter cleanly tucked UP into the thin header (just a 1px hazard bottom lip!)
            e += [
                box([2.42, 12.8, 6.7], [13.58, 13.6, 9.3], "hazard"),
            ]
    return e


def m_door_item(is_shutter=False):
    return m_door_frame(is_shutter, False)


# ---- Upgraded Plump Rounded Sandbags ----
def _bag_row(y0, z_center, x0, x1, mat, angle=0.0):
    """Builds one plump rounded burlap sandbag with tapered ends and organic crown."""
    rot = {"origin": [(x0 + x1) / 2, y0 + 2.0, z_center], "axis": "y", "angle": angle} if angle else None
    return [
        box([x0 + 0.8, y0, z_center - 2.7], [x1 - 0.8, y0 + 3.5, z_center + 2.7], mat, rotate=rot),
        box([x0, y0 + 0.6, z_center - 1.9], [x0 + 0.8, y0 + 2.9, z_center + 1.9], "sandbag_seam", rotate=rot),
        box([x1 - 0.8, y0 + 0.6, z_center - 1.9], [x1, y0 + 2.9, z_center + 1.9], "sandbag_seam", rotate=rot),
        box([x0 + 1.8, y0 + 3.5, z_center - 1.9], [x1 - 1.8, y0 + 4.0, z_center + 1.9], mat, rotate=rot),
    ]


def m_sandbag_core(stacked=False):
    e = []
    e += _bag_row(0.0, 5.2, 2.0, 14.0, "sandbag", angle=-3.5)
    e += _bag_row(0.02, 10.8, 2.4, 13.6, "sandbag_alt", angle=2.5)
    e += _bag_row(4.0, 8.0, 2.7, 13.3, "sandbag", angle=-2.0)
    if stacked:
        # Staggered slight inset + deeper seam contrast so the tall stack feels softly sagged
        e += _bag_row(8.0, 5.5, 2.5, 13.5, "sandbag_alt", angle=4.0)
        e += _bag_row(8.02, 10.5, 2.2, 13.8, "sandbag", angle=-3.5)
        e += _bag_row(12.02, 8.0, 3.2, 12.8, "sandbag_alt", angle=3.0)
    return e


def m_sandbag_arm_n(stacked=False):
    e = [
        box([3.2, 0.0, 0.0], [12.8, 3.6, 2.8], "sandbag"),
        box([3.8, 3.6, 0.2], [12.2, 7.2, 3.2], "sandbag_alt"),
    ]
    if stacked:
        e += [
            box([3.2, 8.0, 0.0], [12.8, 11.6, 2.8], "sandbag_alt"),
            box([3.8, 11.6, 0.2], [12.2, 15.2, 3.2], "sandbag"),
        ]
    return e


# ---- Defenses (thin glowing wire coils ONLY on Shock, SOLID trapezoid Jersey Barrier, crisp Cover Barricade!) ----
def m_barbed_wire(powered=False):
    coil_mat = "cyan_bright" if powered else "wire"
    e = [
        # Structural dark-gunmetal corner stakes & copper insulators (NEVER neon plastic!)
        box([1.3, 0.9, 1.3], [2.2, 10.2, 2.2], "steel"),
        box([13.8, 0.9, 1.3], [14.7, 10.2, 2.2], "steel"),
        box([1.3, 0.9, 13.8], [2.2, 10.2, 14.7], "steel"),
        box([13.8, 0.9, 13.8], [14.7, 10.2, 14.7], "steel"),
        box([1.0, 0.0, 1.0], [2.5, 0.9, 2.5], "dark"),
        box([13.5, 0.0, 1.0], [15.0, 0.9, 2.5], "dark"),
        box([1.0, 0.0, 13.5], [2.5, 0.9, 15.0], "dark"),
        box([13.5, 0.0, 13.5], [15.0, 0.9, 15.0], "dark"),
        box([1.1, 10.2, 1.1], [2.4, 11.1, 2.4], "copper" if powered else "trim"),
        box([13.6, 10.2, 1.1], [14.9, 11.1, 2.4], "copper" if powered else "trim"),
        box([1.1, 10.2, 13.6], [2.4, 11.1, 14.9], "copper" if powered else "trim"),
        box([13.6, 10.2, 13.6], [14.9, 11.1, 14.9], "copper" if powered else "trim"),
        # Dark rigid perimeter tie-rails (always steel/dark, grounded!)
        box([2.2, 1.8, 1.6], [13.8, 2.3, 2.0], "dark"),
        box([2.2, 1.8, 14.0], [13.8, 2.3, 14.4], "dark"),
        box([1.6, 1.8, 2.2], [2.0, 2.3, 13.8], "dark"),
        box([14.0, 1.8, 2.2], [14.4, 2.3, 13.8], "dark"),
        # Thin crossed concertina razor wire strands (staggered slightly so zero coplanar z-fighting!)
        box([1.6, 5.2, 2.1], [14.4, 5.65, 2.55], coil_mat, powered,
            rotate={"origin": [8, 5.4, 2.3], "axis": "z", "angle": 22.5}),
        box([1.6, 5.2, 2.18], [14.4, 5.65, 2.63], coil_mat, powered,
            rotate={"origin": [8, 5.4, 2.4], "axis": "z", "angle": -22.5}),
        box([1.6, 5.2, 13.45], [14.4, 5.65, 13.9], coil_mat, powered,
            rotate={"origin": [8, 5.4, 13.7], "axis": "z", "angle": 22.5}),
        box([1.6, 5.2, 13.37], [14.4, 5.65, 13.82], coil_mat, powered,
            rotate={"origin": [8, 5.4, 13.6], "axis": "z", "angle": -22.5}),
        box([2.1, 5.2, 1.6], [2.55, 5.65, 14.4], coil_mat, powered,
            rotate={"origin": [2.3, 5.4, 8], "axis": "x", "angle": 22.5}),
        box([13.45, 5.2, 1.6], [13.9, 5.65, 14.4], coil_mat, powered,
            rotate={"origin": [13.7, 5.4, 8], "axis": "x", "angle": -22.5}),
        # Thin sharp barb ticks (staggered Y)
        box([1.8, 7.2, 7.8], [14.2, 7.6, 8.2], coil_mat, powered,
            rotate={"origin": [8, 7.4, 8], "axis": "y", "angle": 45}),
        box([1.8, 7.28, 7.8], [14.2, 7.68, 8.2], coil_mat, powered,
            rotate={"origin": [8, 7.48, 8], "axis": "y", "angle": -45}),
    ]
    return e


def m_jersey_barrier_core():
    """Symmetric concrete & gunmetal Jersey barrier hub with sloped angled cheeks (NO wedding-cake steps!)."""
    return [
        # Heavy concrete base plinth & crisp narrow upper rail (x=3..13, z=3..13 symmetric!)
        box([3.0, 0.0, 3.0], [13.0, 2.8, 13.0], "concrete_dark"),
        box([4.2, 2.8, 4.2], [11.8, 14.0, 11.8], "concrete"),
        box([4.0, 14.0, 4.0], [12.0, 15.5, 12.0], "trim"),
        # Sloped 22.5° tapered Jersey side flanks on all 4 sides
        box([4.2, 2.2, 2.6], [11.8, 10.6, 4.8], "concrete",
            rotate={"origin": [8, 2.8, 3.4], "axis": "x", "angle": -22.5}),
        box([4.2, 2.2, 11.2], [11.8, 10.6, 13.4], "concrete",
            rotate={"origin": [8, 2.8, 12.6], "axis": "x", "angle": 22.5}),
        box([2.6, 2.2, 4.2], [4.8, 10.6, 11.8], "concrete",
            rotate={"origin": [3.4, 2.8, 8], "axis": "z", "angle": 22.5}),
        box([11.2, 2.2, 4.2], [13.4, 10.6, 11.8], "concrete",
            rotate={"origin": [12.6, 2.8, 8], "axis": "z", "angle": -22.5}),
        # Crisp hazard reflector bands & copper cap accent
        box([5.2, 11.8, 3.95], [10.8, 13.3, 4.22], "hazard"),
        box([5.2, 11.8, 11.78], [10.8, 13.3, 12.05], "hazard"),
        box([3.95, 11.8, 5.2], [4.22, 13.3, 10.8], "hazard"),
        box([11.78, 11.8, 5.2], [12.05, 13.3, 10.8], "hazard"),
    ]


def m_jersey_barrier_arm_n():
    """Matching proportional sloped Jersey barrier arm connecting cleanly on N/E/S/W."""
    return [
        box([3.02, 0.0, 0.0], [12.98, 2.8, 4.2], "concrete_dark"),
        box([4.22, 2.8, 0.0], [11.78, 14.0, 4.4], "concrete"),
        box([4.02, 14.0, 0.0], [11.98, 15.5, 4.2], "trim"),
        # Matching sloped 22.5° Jersey concrete flanks along the arm
        box([2.62, 2.2, 0.0], [4.82, 10.6, 4.2], "concrete",
            rotate={"origin": [3.4, 2.8, 2.0], "axis": "z", "angle": 22.5}),
        box([11.18, 2.2, 0.0], [13.38, 10.6, 4.2], "concrete",
            rotate={"origin": [12.6, 2.8, 2.0], "axis": "z", "angle": -22.5}),
    ]


# ---- Fortified Walls & Watchtower Suite (Pass 5: monolithic pilasters & crisp embrasures!) ----
def m_fortress_wall_core():
    """Heavy reinforced Arc perimeter wall with corner pilasters, copper sill/lintel & cyan embrasure."""
    return [
        box([0.0, 0.0, 1.0], [16.0, 3.6, 15.0], "dark"),
        box([0.0, 3.6, 2.4], [16.0, 13.4, 13.6], "hull"),
        # Vertical armored corner pilasters
        box([-0.04, 3.62, 1.9], [2.2, 13.38, 14.1], "metal"),
        box([13.8, 3.62, 1.9], [16.04, 13.38, 14.1], "metal"),
        # Recessed armored firing/view embrasure slit framed in copper
        box([3.2, 9.4, 2.1], [12.8, 11.4, 2.4], "black"),
        box([3.2, 9.4, 13.6], [12.8, 11.4, 13.9], "black"),
        box([3.8, 10.0, 13.9], [12.2, 10.8, 14.1], "cyan_bright", True),
        box([3.8, 10.0, 1.9], [12.2, 10.8, 2.1], "cyan_bright", True),
        # Horizontal copper reinforcement belts (sill & mid-band)
        box([2.2, 6.2, 2.1], [13.8, 7.6, 2.4], "copper"),
        box([2.2, 6.2, 13.6], [13.8, 7.6, 13.9], "copper"),
        # Heavy beveled cap & glowing cyan tactical trim
        box([0.0, 13.4, 1.8], [16.0, 16.0, 14.2], "trim"),
        box([2.8, 14.4, 1.5], [13.2, 15.2, 1.8], "cyan_bright", True),
        box([2.8, 14.4, 14.2], [13.2, 15.2, 14.5], "cyan_bright", True),
    ]


def m_wall_battlement():
    """Monolithic symmetric Arc parapet/battlement merlons with pilasters & copper belt."""
    return [
        # Full-width solid armored parapet wall base + copper belt
        box([0.0, 0.0, 0.0], [16.0, 7.4, 16.0], "hull"),
        box([-0.04, 4.2, -0.04], [16.04, 5.4, 16.04], "copper"),
        box([0.0, 7.4, 0.0], [16.0, 8.8, 16.0], "trim"),
        # Carried vertical pilasters down onto the base block
        box([-0.08, 0.02, 15.5], [5.2, 7.38, 16.2], "metal"),
        box([10.8, 0.02, 15.5], [16.08, 7.38, 16.2], "metal"),
        # Symmetric beveled merlons along front edge (flush hazard bands inside!)
        box([0.0, 8.8, 0.0], [5.2, 14.4, 6.4], "metal"),
        box([10.8, 8.8, 0.0], [16.0, 14.4, 6.4], "metal"),
        box([0.0, 14.4, -0.2], [5.2, 16.0, 6.6], "trim"),
        box([10.8, 14.4, -0.2], [16.0, 16.0, 6.6], "trim"),
        # Flush recessed hazard stripes on outer front face
        box([0.5, 10.2, 6.4], [4.7, 11.6, 6.65], "hazard"),
        box([11.3, 10.2, 6.4], [15.5, 11.6, 6.65], "hazard"),
        # Center embrasure copper tie-rail & cyan marker
        box([5.2, 9.0, 2.2], [10.8, 10.0, 4.2], "copper"),
        box([5.8, 10.0, 2.6], [10.2, 10.6, 3.8], "cyan_bright", True),
    ]


def m_tower_base():
    """Heavy reinforced watchtower shaft with splayed armored corner legs, copper conduits & security lights."""
    return [
        # Massive armored plinth base
        box([0.0, 0.0, 0.0], [16.0, 2.4, 16.0], "dark"),
        box([1.8, 2.4, 1.8], [14.2, 13.6, 14.2], "hull"),
        box([0.6, 13.6, 0.6], [15.4, 16.0, 15.4], "trim"),
        # Splayed reinforced corner buttress legs
        box([0.2, 2.42, 0.2], [3.2, 13.58, 3.2], "metal"),
        box([12.8, 2.42, 0.2], [15.8, 13.58, 3.2], "metal"),
        box([0.2, 2.42, 12.8], [3.2, 13.58, 15.8], "metal"),
        box([12.8, 2.42, 12.8], [15.8, 13.58, 15.8], "metal"),
        # Vertical copper power conduits on all 4 sides
        box([7.1, 2.4, 1.3], [8.9, 13.6, 1.8], "copper"),
        box([7.1, 2.4, 14.2], [8.9, 13.6, 14.7], "copper"),
        box([1.3, 2.4, 7.1], [1.8, 13.6, 8.9], "copper"),
        box([14.2, 2.4, 7.1], [14.7, 13.6, 8.9], "copper"),
        # Glowing cyan perimeter beacons
        box([5.4, 14.4, 0.3], [10.6, 15.2, 0.6], "cyan_bright", True),
        box([5.4, 14.4, 15.4], [10.6, 15.2, 15.7], "cyan_bright", True),
        box([0.3, 14.4, 5.4], [0.6, 15.2, 10.6], "cyan_bright", True),
        box([15.4, 14.4, 5.4], [15.7, 15.2, 10.6], "cyan_bright", True),
    ]


def m_tower_deck():
    """Cantilevered watchtower observation cupola with armored visor roof & wrap-around cyan ribbon glass."""
    return [
        # Flared cantilevered armored floor
        box([1.0, 0.0, 1.0], [15.0, 2.0, 15.0], "dark"),
        box([0.0, 2.0, 0.0], [16.0, 4.4, 16.0], "trim"),
        # Lower armored bulkhead knee-wall
        box([1.2, 4.4, 1.2], [14.8, 7.2, 14.8], "hull"),
        # Corner steel window mullions
        box([1.2, 7.2, 1.2], [3.0, 12.2, 3.0], "metal"),
        box([13.0, 7.2, 1.2], [14.8, 12.2, 3.0], "metal"),
        box([1.2, 7.2, 13.0], [3.0, 12.2, 14.8], "metal"),
        box([13.0, 7.2, 13.0], [14.8, 12.2, 14.8], "metal"),
        # Wrap-around translucent cyan ribbon observation glass
        box([3.0, 7.2, 1.5], [13.0, 12.2, 14.5], "glass_tint", True),
        # Overhanging armored visor roof with copper trim & glowing top beacon ring
        box([0.0, 12.2, 0.0], [16.0, 14.4, 16.0], "roof_slate"),
        box([1.4, 14.4, 1.4], [14.6, 15.8, 14.6], "copper"),
        # Framed glowing beacon hatch cupola on top (crosshair grid prevents flat blown-out cyan!)
        box([3.8, 15.8, 3.8], [12.2, 16.4, 12.2], "cyan_bright", True),
        box([7.2, 16.4, 3.6], [8.8, 16.72, 12.4], "trim"),
        box([3.6, 16.4, 7.2], [7.2, 16.68, 8.8], "trim"),
        box([8.8, 16.4, 7.2], [12.4, 16.68, 8.8], "trim"),
        # Lower hazard warning trim
        box([3.2, 2.6, -0.15], [12.8, 3.8, 0.05], "hazard"),
        box([3.2, 2.6, 15.95], [12.8, 3.8, 16.15], "hazard"),
    ]


def m_cover_barricade_core():
    """4-way symmetric armored crouch cover hub matching N/E/S/W arms cleanly."""
    return [
        box([2.6, 0.0, 2.6], [13.4, 1.8, 13.4], "dark"),
        box([3.0, 1.8, 3.0], [13.0, 10.4, 13.0], "metal"),
        box([2.6, 10.4, 2.6], [13.4, 12.0, 13.4], "trim"),
        # Symmetric cyan edge lighting + hazard kickplates + copper plates on all 4 sides
        box([4.2, 11.1, 2.42], [11.8, 11.8, 2.64], "cyan_bright", True),
        box([4.2, 11.1, 13.36], [11.8, 11.8, 13.58], "cyan_bright", True),
        box([2.42, 11.1, 4.2], [2.64, 11.8, 11.8], "cyan_bright", True),
        box([13.36, 11.1, 4.2], [13.58, 11.8, 11.8], "cyan_bright", True),
        box([4.0, 2.6, 2.82], [12.0, 4.0, 3.04], "hazard"),
        box([4.0, 2.6, 12.96], [12.0, 4.0, 13.18], "hazard"),
        box([2.82, 2.6, 4.0], [3.04, 4.0, 12.0], "hazard"),
        box([12.96, 2.6, 4.0], [13.18, 4.0, 12.0], "hazard"),
        box([4.4, 6.2, 2.82], [11.6, 8.0, 3.04], "copper"),
        box([4.4, 6.2, 12.96], [11.6, 8.0, 13.18], "copper"),
        box([2.82, 6.2, 4.4], [3.04, 8.0, 11.6], "copper"),
        box([12.96, 6.2, 4.4], [13.18, 8.0, 11.6], "copper"),
    ]


def m_cover_barricade_arm_n():
    return [
        box([2.62, 0.0, 0.0], [13.38, 1.8, 2.8], "dark"),
        box([3.02, 1.8, 0.0], [12.98, 10.4, 3.1], "metal"),
        box([2.62, 10.4, 0.0], [13.38, 12.0, 2.8], "trim"),
        box([3.0, 11.1, 0.15], [13.0, 11.8, 0.45], "cyan_bright", True),
    ]


# ---- 4 Bonus Base-Building Blocks (Total: 25 blocks!) ----
def m_hull_trim():
    """Armored horizontal belt/trim hull block with uniformly inset copper channel & corner brackets."""
    return [
        box([0.2, 0.0, 0.2], [15.8, 5.2, 15.8], "hull"),
        box([0.0, 5.2, 0.0], [16.0, 10.8, 16.0], "trim"),
        box([0.2, 10.8, 0.2], [15.8, 16.0, 15.8], "hull"),
        # Uniformly recessed copper waist band on all 4 sides
        box([0.1, 6.9, 0.1], [15.9, 9.1, 15.9], "copper"),
        # Clean non-clipping corner bolted brackets
        box([-0.08, 6.0, -0.08], [1.6, 10.0, 1.6], "dark"),
        box([14.4, 6.0, -0.08], [16.08, 10.0, 1.6], "dark"),
        box([-0.08, 6.0, 14.4], [1.6, 10.0, 16.08], "dark"),
        box([14.4, 6.0, 14.4], [16.08, 10.0, 16.08], "dark"),
        # Glowing cyan seam strips on all 4 sides
        box([3.2, 7.6, 15.92], [12.8, 8.4, 16.16], "cyan_bright", True),
        box([3.2, 7.6, -0.16], [12.8, 8.4, 0.08], "cyan_bright", True),
        box([15.92, 7.6, 3.2], [16.16, 8.4, 12.8], "cyan_bright", True),
        box([-0.16, 7.6, 3.2], [0.08, 8.4, 12.8], "cyan_bright", True),
    ]


def m_curved_wall():
    """Sleek seamless 45° chamfered corner hull wall (ZERO stair-stepping or dark zebra lines!)."""
    return [
        # Two clean orthogonal outer walls meeting at the back corner (+X/+Z) so curve faces North (-Z) toward player!
        box([0.0, 1.6, 8.0], [16.0, 14.4, 16.0], "hull"),
        box([8.0, 1.6, 0.0], [16.0, 14.4, 8.0], "hull"),
        # Single continuous full-height 45° angled chamfered armor face (NO stepped staircase!)
        box([1.8, 1.6, 2.6], [14.2, 14.4, 13.4], "hull",
            rotate={"origin": [8.0, 8.0, 8.0], "axis": "y", "angle": 45}),
        # Crisp matching top/bottom gunmetal trim caps with the exact same clean 45° sweep
        box([0.0, 14.4, 8.0], [16.0, 16.0, 16.0], "trim"),
        box([8.0, 14.4, 0.0], [16.0, 16.0, 8.0], "trim"),
        box([1.7, 14.4, 2.5], [14.3, 16.0, 13.5], "trim",
            rotate={"origin": [8.0, 15.2, 8.0], "axis": "y", "angle": 45}),
        box([0.0, 0.0, 8.0], [16.0, 1.6, 16.0], "dark"),
        box([8.0, 0.0, 0.0], [16.0, 1.6, 8.0], "dark"),
        box([1.7, 0.0, 2.5], [14.3, 1.6, 13.5], "dark",
            rotate={"origin": [8.0, 0.8, 8.0], "axis": "y", "angle": 45}),
        # Vertical copper spine & recessed cyan seam accent running down the angled outer chamfer
        box([1.3, 1.6, 6.8], [2.4, 14.4, 9.2], "copper",
            rotate={"origin": [8.0, 8.0, 8.0], "axis": "y", "angle": 45}),
        box([1.1, 5.4, 7.45], [2.0, 10.6, 8.55], "cyan_bright", True,
            rotate={"origin": [8.0, 8.0, 8.0], "axis": "y", "angle": 45}),
    ]


def m_vent_duct():
    """Industrial Arc ventilation ductwork block with real recessed intake collar and louver blades."""
    return [
        box([1.2, 1.2, 1.6], [14.8, 14.8, 14.4], "metal"),
        # Real hollow 4-bar flange collars front & back
        box([0.6, 0.6, 0.0], [15.4, 2.2, 1.6], "trim"),
        box([0.6, 13.8, 0.0], [15.4, 15.4, 1.6], "trim"),
        box([0.6, 2.2, 0.0], [2.2, 13.8, 1.6], "trim"),
        box([13.8, 2.2, 0.0], [15.4, 13.8, 1.6], "trim"),
        box([0.6, 0.6, 14.4], [15.4, 2.2, 16.0], "trim"),
        box([0.6, 13.8, 14.4], [15.4, 15.4, 16.0], "trim"),
        box([0.6, 2.2, 14.4], [2.2, 13.8, 16.0], "trim"),
        box([13.8, 2.2, 14.4], [15.4, 13.8, 16.0], "trim"),
        # Copper collar rings seated cleanly behind flanges
        box([0.9, 0.9, 1.62], [15.1, 15.1, 2.5], "copper"),
        box([0.9, 0.9, 13.5], [15.1, 15.1, 14.38], "copper"),
        # Recessed dark intake core + louver blades on front/back
        box([2.2, 2.2, 0.6], [13.8, 13.8, 1.55], "black"),
        box([2.2, 2.2, 14.45], [13.8, 13.8, 15.4], "black"),
        box([2.6, 4.4, 14.9], [13.4, 5.4, 15.6], "steel"),
        box([2.6, 7.5, 14.9], [13.4, 8.5, 15.6], "steel"),
        box([2.6, 10.6, 14.9], [13.4, 11.6, 15.6], "steel"),
        # Top & side vents + glowing airflow bar
        box([2.6, 14.8, 3.2], [13.4, 15.3, 12.8], "vent"),
        box([14.8, 2.8, 3.2], [15.3, 13.2, 12.8], "vent"),
        box([5.0, 14.1, 15.8], [11.0, 14.9, 16.18], "cyan_bright", True),
    ]


def m_console():
    """Continuous solid Arc base control console with tilted dual cyan monitor hood & hazard kickplate."""
    return [
        # Solid base plinth + pedestal spine (NO air gap!)
        box([1.2, 0.0, 2.0], [14.8, 1.8, 14.4], "dark"),
        box([1.6, 1.8, 2.6], [14.4, 9.0, 13.2], "metal"),
        box([2.0, 2.4, 13.2], [14.0, 4.0, 13.6], "hazard"),
        # Full-depth continuous desk chassis
        box([1.0, 9.0, 2.4], [15.0, 10.6, 15.2], "trim"),
        box([2.2, 10.6, 10.8], [13.8, 11.0, 14.4], "dark"),
        box([3.0, 11.0, 11.6], [6.8, 11.3, 13.0], "cyan_bright", True),
        box([9.2, 11.0, 11.6], [13.0, 11.3, 13.0], "amber", True),
        # Solid angled upper monitor hood (-22.5 deg ergonomic tilt!)
        box([1.2, 10.6, 2.6], [14.8, 16.2, 9.6], "metal",
            rotate={"origin": [8, 10.6, 6.0], "axis": "x", "angle": -22.5}),
        box([1.0, 16.2, 2.4], [15.0, 17.0, 9.9], "trim",
            rotate={"origin": [8, 10.6, 6.0], "axis": "x", "angle": -22.5}),
        box([2.2, 11.5, 9.5], [7.6, 15.2, 9.9], "cyan_bright", True,
            rotate={"origin": [8, 10.6, 6.0], "axis": "x", "angle": -22.5}),
        box([8.4, 11.5, 9.5], [13.8, 15.2, 9.9], "cyan", True,
            rotate={"origin": [8, 10.6, 6.0], "axis": "x", "angle": -22.5}),
        # Seated copper side heat sinks
        box([0.7, 10.8, 3.8], [1.2, 14.8, 8.2], "copper",
            rotate={"origin": [8, 10.6, 6.0], "axis": "x", "angle": -22.5}),
        box([14.8, 10.8, 3.8], [15.3, 14.8, 8.2], "copper",
            rotate={"origin": [8, 10.6, 6.0], "axis": "x", "angle": -22.5}),
    ]


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")


def write_model(name, elements, atlas_tex, parent=None, render_type=None):
    obj = {"textures": {"atlas": atlas_tex, "particle": atlas_tex}, "elements": elements}
    if parent:
        obj["parent"] = parent
    if render_type:
        obj["render_type"] = render_type
    write_json(ASSETS / "models" / "block" / f"{name}.json", obj)


def write_item_model_and_def(name, block_model_name):
    write_json(ASSETS / "items" / f"{name}.json", {
        "model": {"type": "minecraft:model", "model": f"{MODID}:block/{block_model_name}"}
    })


def main():
    models = {
        "arc_hull_core": m_hull_core(),
        "arc_hull_face_n": m_hull_face_north(),
        "arc_hull_face_s": m_hull_face_south(),
        "arc_hull_face_w": m_hull_face_west(),
        "arc_hull_face_e": m_hull_face_east(),
        "arc_hull_face_u": m_hull_face_up(),
        "arc_hull_face_d": m_hull_face_down(),
        "arc_hull_item": m_hull_full_item(),
        "arc_ramp": m_ramp(),
        "arc_roof_panel": m_roof_panel(),
        "arc_roof_ridge": m_roof_ridge(),
        "arc_roof_corner": m_roof_corner(),
        "arc_roof_eave": m_roof_eave(),
        "arc_roof_skylight": m_roof_skylight(),
        "arc_solar_roof": m_solar_roof(),
        "arc_catwalk_deck": m_catwalk_deck(),
        "arc_catwalk_rail_n": m_catwalk_rail_n(),
        "arc_catwalk_item": m_catwalk_item(),
        "arc_pillar_core": m_pillar_core(),
        "arc_pillar_arm_n": m_pillar_arm_n(),
        "arc_floor_hatch_closed": m_floor_hatch(False),
        "arc_floor_hatch_open": m_floor_hatch(True),
        "arc_grate": m_grate(),
        "arc_light_strip": m_light_strip(),
        "arc_light_strip_item": m_light_strip_item(),
        "arc_bulkhead_door_lower": m_door_frame(False, False),
        "arc_bulkhead_door_lower_open": m_door_frame(False, True),
        "arc_bulkhead_door_upper": m_door_frame_upper(False, False),
        "arc_bulkhead_door_upper_open": m_door_frame_upper(False, True),
        "arc_bulkhead_door_item": m_door_item(False),
        "arc_blast_shutter_lower": m_door_frame(True, False),
        "arc_blast_shutter_lower_open": m_door_frame(True, True),
        "arc_blast_shutter_upper": m_door_frame_upper(True, False),
        "arc_blast_shutter_upper_open": m_door_frame_upper(True, True),
        "arc_blast_shutter_item": m_door_item(True),
        "arc_sandbag_core": m_sandbag_core(False),
        "arc_sandbag_arm_n": m_sandbag_arm_n(False),
        "arc_sandbag_core_tall": m_sandbag_core(True),
        "arc_sandbag_arm_n_tall": m_sandbag_arm_n(True),
        "arc_barbed_wire": m_barbed_wire(False),
        "arc_barbed_wire_powered": m_barbed_wire(True),
        "arc_jersey_barrier_core": m_jersey_barrier_core(),
        "arc_jersey_barrier_arm_n": m_jersey_barrier_arm_n(),
        "arc_cover_barricade_core": m_cover_barricade_core(),
        "arc_cover_barricade_arm_n": m_cover_barricade_arm_n(),
        "arc_hull_trim": m_hull_trim(),
        "arc_curved_wall": m_curved_wall(),
        "arc_vent_duct": m_vent_duct(),
        "arc_console": m_console(),
        "arc_fortress_wall": m_fortress_wall_core(),
        "arc_wall_battlement": m_wall_battlement(),
        "arc_tower_base": m_tower_base(),
        "arc_tower_deck": m_tower_deck(),
    }

    bad = check_zfight(models)
    if bad:
        print(f"ERROR: {bad} overlapping coplanar faces found!")
        sys.exit(1)
    print("z-fight check: 0 hits")

    atlas, baked, atlas_tex = bake(models)
    atlas_path = ASSETS / "textures" / "block" / "arcbases_atlas.png"
    atlas_path.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(atlas_path)
    print(f"Saved atlas {atlas.size} -> {atlas_path}")

    make_ribbon_glass_texture(ASSETS / "textures" / "block" / "arc_ribbon_glass.png")

    item_parent_models = {
        "arc_hull_item", "arc_ramp", "arc_roof_panel", "arc_roof_ridge", "arc_roof_corner",
        "arc_roof_eave", "arc_roof_skylight", "arc_solar_roof", "arc_catwalk_item",
        "arc_pillar_core", "arc_floor_hatch_closed", "arc_grate", "arc_light_strip_item",
        "arc_bulkhead_door_item", "arc_blast_shutter_item",
        "arc_sandbag_core", "arc_barbed_wire", "arc_jersey_barrier_core", "arc_cover_barricade_core",
        "arc_hull_trim", "arc_curved_wall", "arc_vent_duct", "arc_console",
        "arc_fortress_wall", "arc_wall_battlement", "arc_tower_base", "arc_tower_deck",
    }
    for name, elems in baked.items():
        rt = "minecraft:translucent" if name in ("arc_roof_skylight", "arc_tower_deck") else None
        write_model(name, elems, atlas_tex, parent="minecraft:block/block" if name in item_parent_models else None, render_type=rt)

    # Ribbon glass block & pane models
    write_json(ASSETS / "models" / "block" / "arc_ribbon_glass.json", {
        "parent": "minecraft:block/cube_all",
        "render_type": "minecraft:translucent",
        "textures": {"all": f"{MODID}:block/arc_ribbon_glass"},
    })
    for pname, tmpl in (
        ("arc_ribbon_pane_post", "template_glass_pane_post"),
        ("arc_ribbon_pane_side", "template_glass_pane_side"),
        ("arc_ribbon_pane_side_alt", "template_glass_pane_side_alt"),
        ("arc_ribbon_pane_noside", "template_glass_pane_noside"),
        ("arc_ribbon_pane_noside_alt", "template_glass_pane_noside_alt"),
    ):
        tex = {"pane": f"{MODID}:block/arc_ribbon_glass"}
        if "noside" not in pname:
            tex["edge"] = f"{MODID}:block/arc_ribbon_glass"
        write_json(ASSETS / "models" / "block" / f"{pname}.json", {
            "parent": f"minecraft:block/{tmpl}",
            "render_type": "minecraft:translucent",
            "textures": tex,
        })
    write_json(ASSETS / "models" / "block" / "arc_ribbon_pane_item.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"{MODID}:block/arc_ribbon_glass"},
    })

    # ---- Blockstates ----
    write_json(ASSETS / "blockstates" / "arc_hull.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_hull_core"}},
            {"when": {"north": "false"}, "apply": {"model": f"{MODID}:block/arc_hull_face_n"}},
            {"when": {"south": "false"}, "apply": {"model": f"{MODID}:block/arc_hull_face_s"}},
            {"when": {"west": "false"}, "apply": {"model": f"{MODID}:block/arc_hull_face_w"}},
            {"when": {"east": "false"}, "apply": {"model": f"{MODID}:block/arc_hull_face_e"}},
            {"when": {"up": "false"}, "apply": {"model": f"{MODID}:block/arc_hull_face_u"}},
            {"when": {"down": "false"}, "apply": {"model": f"{MODID}:block/arc_hull_face_d"}},
        ]
    })

    for rot_block in ("arc_ramp", "arc_roof_panel", "arc_roof_ridge", "arc_roof_corner", "arc_roof_eave", "arc_curved_wall", "arc_vent_duct", "arc_fortress_wall", "arc_wall_battlement"):
        write_json(ASSETS / "blockstates" / f"{rot_block}.json", {
            "multipart": [
                {"when": {"facing": "north"}, "apply": {"model": f"{MODID}:block/{rot_block}"}},
                {"when": {"facing": "east"}, "apply": {"model": f"{MODID}:block/{rot_block}", "y": 90}},
                {"when": {"facing": "south"}, "apply": {"model": f"{MODID}:block/{rot_block}", "y": 180}},
                {"when": {"facing": "west"}, "apply": {"model": f"{MODID}:block/{rot_block}", "y": 270}},
            ]
        })

    # Console model front faces +Z (south), so rotate blockstate +180° so screens always face the player!
    write_json(ASSETS / "blockstates" / "arc_console.json", {
        "multipart": [
            {"when": {"facing": "north"}, "apply": {"model": f"{MODID}:block/arc_console", "y": 180}},
            {"when": {"facing": "east"}, "apply": {"model": f"{MODID}:block/arc_console", "y": 270}},
            {"when": {"facing": "south"}, "apply": {"model": f"{MODID}:block/arc_console", "y": 0}},
            {"when": {"facing": "west"}, "apply": {"model": f"{MODID}:block/arc_console", "y": 90}},
        ]
    })

    for simple_block in ("arc_roof_skylight", "arc_solar_roof", "arc_grate", "arc_ribbon_glass", "arc_hull_trim", "arc_tower_base", "arc_tower_deck"):
        write_json(ASSETS / "blockstates" / f"{simple_block}.json", {
            "variants": {"": {"model": f"{MODID}:block/{simple_block}"}}
        })

    write_json(ASSETS / "blockstates" / "arc_catwalk.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_catwalk_deck"}},
            {"when": {"north": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n"}},
            {"when": {"east": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n", "y": 90}},
            {"when": {"south": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n", "y": 180}},
            {"when": {"west": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n", "y": 270}},
        ]
    })

    write_json(ASSETS / "blockstates" / "arc_pillar.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_pillar_core"}},
            {"when": {"north": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n"}},
            {"when": {"east": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n", "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n", "y": 180}},
            {"when": {"west": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n", "y": 270}},
        ]
    })

    hatch_variants = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        hatch_variants[f"facing={facing},open=false"] = {"model": f"{MODID}:block/arc_floor_hatch_closed", "y": y}
        hatch_variants[f"facing={facing},open=true"] = {"model": f"{MODID}:block/arc_floor_hatch_open", "y": y}
    write_json(ASSETS / "blockstates" / "arc_floor_hatch.json", {"variants": hatch_variants})

    write_json(ASSETS / "blockstates" / "arc_light_strip.json", {
        "multipart": [
            {"when": {"facing": "down"}, "apply": {"model": f"{MODID}:block/arc_light_strip"}},
            {"when": {"facing": "up"}, "apply": {"model": f"{MODID}:block/arc_light_strip", "x": 180}},
            {"when": {"facing": "north"}, "apply": {"model": f"{MODID}:block/arc_light_strip", "x": 90, "y": 180}},
            {"when": {"facing": "south"}, "apply": {"model": f"{MODID}:block/arc_light_strip", "x": 90}},
            {"when": {"facing": "west"}, "apply": {"model": f"{MODID}:block/arc_light_strip", "x": 90, "y": 90}},
            {"when": {"facing": "east"}, "apply": {"model": f"{MODID}:block/arc_light_strip", "x": 90, "y": 270}},
        ]
    })

    write_json(ASSETS / "blockstates" / "arc_ribbon_pane.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_ribbon_pane_post"}},
            {"when": {"north": "true"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_side"}},
            {"when": {"east": "true"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_side", "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_side_alt"}},
            {"when": {"west": "true"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_side_alt", "y": 90}},
            {"when": {"north": "false"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_noside"}},
            {"when": {"east": "false"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_noside_alt"}},
            {"when": {"south": "false"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_noside_alt", "y": 90}},
            {"when": {"west": "false"}, "apply": {"model": f"{MODID}:block/arc_ribbon_pane_noside", "y": 270}},
        ]
    })

    for door in ("arc_bulkhead_door", "arc_blast_shutter"):
        dv = {}
        for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            dv[f"facing={facing},half=lower,open=false"] = {"model": f"{MODID}:block/{door}_lower", "y": y}
            dv[f"facing={facing},half=lower,open=true"] = {"model": f"{MODID}:block/{door}_lower_open", "y": y}
            dv[f"facing={facing},half=upper,open=false"] = {"model": f"{MODID}:block/{door}_upper", "y": y}
            dv[f"facing={facing},half=upper,open=true"] = {"model": f"{MODID}:block/{door}_upper_open", "y": y}
        write_json(ASSETS / "blockstates" / f"{door}.json", {"variants": dv})

    write_json(ASSETS / "blockstates" / "arc_sandbag.json", {
        "multipart": [
            {"when": {"stacked": "false"}, "apply": {"model": f"{MODID}:block/arc_sandbag_core"}},
            {"when": {"stacked": "true"}, "apply": {"model": f"{MODID}:block/arc_sandbag_core_tall"}},
            {"when": {"north": "true", "stacked": "false"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n"}},
            {"when": {"east": "true", "stacked": "false"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n", "y": 90}},
            {"when": {"south": "true", "stacked": "false"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n", "y": 180}},
            {"when": {"west": "true", "stacked": "false"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n", "y": 270}},
            {"when": {"north": "true", "stacked": "true"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n_tall"}},
            {"when": {"east": "true", "stacked": "true"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n_tall", "y": 90}},
            {"when": {"south": "true", "stacked": "true"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n_tall", "y": 180}},
            {"when": {"west": "true", "stacked": "true"}, "apply": {"model": f"{MODID}:block/arc_sandbag_arm_n_tall", "y": 270}},
        ]
    })

    write_json(ASSETS / "blockstates" / "arc_barbed_wire.json", {
        "variants": {
            "powered=false": {"model": f"{MODID}:block/arc_barbed_wire"},
            "powered=true": {"model": f"{MODID}:block/arc_barbed_wire_powered"},
        }
    })

    for wall in ("arc_jersey_barrier", "arc_cover_barricade"):
        write_json(ASSETS / "blockstates" / f"{wall}.json", {
            "multipart": [
                {"apply": {"model": f"{MODID}:block/{wall}_core"}},
                {"when": {"north": "true"}, "apply": {"model": f"{MODID}:block/{wall}_arm_n"}},
                {"when": {"east": "true"}, "apply": {"model": f"{MODID}:block/{wall}_arm_n", "y": 90}},
                {"when": {"south": "true"}, "apply": {"model": f"{MODID}:block/{wall}_arm_n", "y": 180}},
                {"when": {"west": "true"}, "apply": {"model": f"{MODID}:block/{wall}_arm_n", "y": 270}},
            ]
        })

    # ---- Item definitions ----
    item_models = {
        "arc_hull": "arc_hull_item",
        "arc_ramp": "arc_ramp",
        "arc_roof_panel": "arc_roof_panel",
        "arc_roof_ridge": "arc_roof_ridge",
        "arc_roof_corner": "arc_roof_corner",
        "arc_roof_eave": "arc_roof_eave",
        "arc_roof_skylight": "arc_roof_skylight",
        "arc_solar_roof": "arc_solar_roof",
        "arc_catwalk": "arc_catwalk_item",
        "arc_pillar": "arc_pillar_core",
        "arc_floor_hatch": "arc_floor_hatch_closed",
        "arc_grate": "arc_grate",
        "arc_light_strip": "arc_light_strip_item",
        "arc_ribbon_glass": "arc_ribbon_glass",
        "arc_ribbon_pane": "arc_ribbon_pane_item",
        "arc_bulkhead_door": "arc_bulkhead_door_item",
        "arc_blast_shutter": "arc_blast_shutter_item",
        "arc_sandbag": "arc_sandbag_core",
        "arc_barbed_wire": "arc_barbed_wire",
        "arc_jersey_barrier": "arc_jersey_barrier_core",
        "arc_cover_barricade": "arc_cover_barricade_core",
        "arc_hull_trim": "arc_hull_trim",
        "arc_curved_wall": "arc_curved_wall",
        "arc_vent_duct": "arc_vent_duct",
        "arc_console": "arc_console",
        "arc_fortress_wall": "arc_fortress_wall",
        "arc_wall_battlement": "arc_wall_battlement",
        "arc_tower_base": "arc_tower_base",
        "arc_tower_deck": "arc_tower_deck",
    }
    for name, mname in item_models.items():
        write_item_model_and_def(name, mname)

    # ---- Loot tables ----
    for block in item_models:
        if block in ("arc_bulkhead_door", "arc_blast_shutter"):
            write_json(DATA / "loot_table" / "blocks" / f"{block}.json", {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{
                        "type": "minecraft:item",
                        "name": f"{MODID}:{block}",
                        "conditions": [{
                            "condition": "minecraft:block_state_property",
                            "block": f"{MODID}:{block}",
                            "properties": {"half": "lower"},
                        }],
                    }],
                    "conditions": [{"condition": "minecraft:survives_explosion"}],
                }],
            })
        elif block == "arc_sandbag":
            write_json(DATA / "loot_table" / "blocks" / f"{block}.json", {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{
                        "type": "minecraft:item",
                        "name": f"{MODID}:{block}",
                        "functions": [{
                            "function": "minecraft:set_count",
                            "count": 2,
                            "conditions": [{
                                "condition": "minecraft:block_state_property",
                                "block": f"{MODID}:{block}",
                                "properties": {"stacked": "true"},
                            }],
                        }],
                    }],
                    "conditions": [{"condition": "minecraft:survives_explosion"}],
                }],
            })
        else:
            write_json(DATA / "loot_table" / "blocks" / f"{block}.json", {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{"type": "minecraft:item", "name": f"{MODID}:{block}"}],
                    "conditions": [{"condition": "minecraft:survives_explosion"}],
                }],
            })

    # ---- Mineable tags ----
    pickaxe = [f"{MODID}:{b}" for b in item_models if b != "arc_sandbag"]
    write_json(MC_TAGS / "mineable" / "pickaxe.json", {"replace": False, "values": pickaxe})
    write_json(MC_TAGS / "mineable" / "shovel.json", {"replace": False, "values": [f"{MODID}:arc_sandbag"]})
    write_json(MC_TAGS / "needs_stone_tool.json", {"replace": False, "values": [
        f"{MODID}:arc_hull", f"{MODID}:arc_roof_panel", f"{MODID}:arc_roof_ridge",
        f"{MODID}:arc_roof_corner", f"{MODID}:arc_roof_eave", f"{MODID}:arc_solar_roof",
        f"{MODID}:arc_bulkhead_door", f"{MODID}:arc_blast_shutter", f"{MODID}:arc_jersey_barrier",
    ]})

    # ---- Recipes ----
    recipes = {
        "arc_hull": (["SIS", "ICI", "SIS"], {"S": "minecraft:stone", "I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot"}, 8),
        "arc_ramp": (["  H", " HH", "HHH"], {"H": f"{MODID}:arc_hull"}, 6),
        "arc_roof_panel": (["  I", " CH", "HHH"], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "H": f"{MODID}:arc_hull"}, 6),
        "arc_roof_ridge": ([" C ", "IHI"], {"C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot", "H": f"{MODID}:arc_hull"}, 6),
        "arc_roof_corner": (["  C", " HH", "HHH"], {"C": "minecraft:copper_ingot", "H": f"{MODID}:arc_hull"}, 6),
        "arc_roof_eave": (["HHH", " C "], {"C": "minecraft:copper_ingot", "H": f"{MODID}:arc_hull"}, 6),
        "arc_roof_skylight": (["IGI", "GCG", "IGI"], {"I": "minecraft:iron_ingot", "G": f"{MODID}:arc_ribbon_glass", "C": "minecraft:copper_ingot"}, 4),
        "arc_solar_roof": (["GGG", "CRC", "HHH"], {"G": "minecraft:blue_stained_glass", "C": "minecraft:copper_ingot", "R": "minecraft:redstone", "H": f"{MODID}:arc_hull"}, 2),
        "arc_catwalk": (["I I", "SSS", "   "], {"I": "minecraft:iron_nugget", "S": "minecraft:iron_bars"}, 6),
        "arc_pillar": ([" I ", " C ", " I "], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot"}, 4),
        "arc_floor_hatch": (["IHI", " H "], {"I": "minecraft:iron_ingot", "H": f"{MODID}:arc_hull"}, 2),
        "arc_grate": (["III", "I I", "III"], {"I": "minecraft:iron_nugget"}, 4),
        "arc_light_strip": (["CCC", "GGG", "IRI"], {"C": "minecraft:copper_ingot", "G": "minecraft:glass", "I": "minecraft:iron_nugget", "R": "minecraft:redstone"}, 4),
        "arc_ribbon_glass": (["GCG", "GRG", "GCG"], {"G": "minecraft:glass", "C": "minecraft:cyan_dye", "R": "minecraft:redstone"}, 8),
        "arc_ribbon_pane": (["GGG", "GGG"], {"G": f"{MODID}:arc_ribbon_glass"}, 16),
        "arc_bulkhead_door": (["IHI", "IRI", "ICI"], {"I": "minecraft:iron_ingot", "H": f"{MODID}:arc_hull", "R": "minecraft:redstone", "C": "minecraft:copper_ingot"}, 1),
        "arc_blast_shutter": (["III", "HRH", "ICI"], {"I": "minecraft:iron_ingot", "H": f"{MODID}:arc_hull", "R": "minecraft:redstone", "C": "minecraft:copper_ingot"}, 1),
        "arc_sandbag": (["SSS", "WWW"], {"S": "minecraft:sand", "W": "minecraft:wheat"}, 6),
        "arc_barbed_wire": (["N N", " I ", "N N"], {"N": "minecraft:iron_nugget", "I": "minecraft:iron_bars"}, 4),
        "arc_jersey_barrier": ([" S ", "SSS", "III"], {"S": "minecraft:smooth_stone", "I": "minecraft:iron_nugget"}, 4),
        "arc_cover_barricade": (["CRC", "IHI"], {"C": "minecraft:copper_ingot", "R": "minecraft:redstone", "I": "minecraft:iron_ingot", "H": f"{MODID}:arc_hull"}, 4),
        "arc_hull_trim": (["CCC", "HHH"], {"C": "minecraft:copper_ingot", "H": f"{MODID}:arc_hull"}, 6),
        "arc_curved_wall": (["HH ", "H  "], {"H": f"{MODID}:arc_hull"}, 4),
        "arc_vent_duct": (["ICI", "C C", "ICI"], {"I": "minecraft:iron_bars", "C": "minecraft:copper_ingot"}, 4),
        "arc_console": (["GCG", "IRI", " H "], {"G": f"{MODID}:arc_ribbon_glass", "C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot", "R": "minecraft:redstone", "H": f"{MODID}:arc_hull"}, 1),
        "arc_fortress_wall": (["HHH", "CCC", "HHH"], {"H": f"{MODID}:arc_hull", "C": "minecraft:copper_ingot"}, 6),
        "arc_wall_battlement": (["H H", "HHH"], {"H": f"{MODID}:arc_hull"}, 6),
        "arc_tower_base": (["IHI", "HCH", "IHI"], {"I": "minecraft:iron_ingot", "H": f"{MODID}:arc_hull", "C": "minecraft:copper_ingot"}, 4),
        "arc_tower_deck": (["CCC", "GGG", "HHH"], {"C": "minecraft:copper_ingot", "G": f"{MODID}:arc_ribbon_glass", "H": f"{MODID}:arc_hull"}, 2),
    }
    for name, (pattern, key, count) in recipes.items():
        write_json(DATA / "recipe" / f"{name}.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": pattern,
            "key": key,
            "result": {"id": f"{MODID}:{name}", "count": count},
        })

    # ---- Lang ----
    write_json(ASSETS / "lang" / "en_us.json", {
        "itemGroup.arcbases": "Arc Bases",
        "block.arcbases.arc_hull": "Arc Hull Block",
        "block.arcbases.arc_ramp": "Arc Ramp",
        "block.arcbases.arc_roof_panel": "Arc Roof Panel",
        "block.arcbases.arc_roof_ridge": "Arc Roof Ridge",
        "block.arcbases.arc_roof_corner": "Arc Roof Corner",
        "block.arcbases.arc_roof_eave": "Arc Roof Eave",
        "block.arcbases.arc_roof_skylight": "Arc Roof Skylight",
        "block.arcbases.arc_solar_roof": "Arc Solar Roof",
        "block.arcbases.arc_catwalk": "Arc Catwalk",
        "block.arcbases.arc_pillar": "Arc Pillar",
        "block.arcbases.arc_floor_hatch": "Arc Floor Hatch",
        "block.arcbases.arc_grate": "Arc Grate",
        "block.arcbases.arc_light_strip": "Arc Light Strip",
        "block.arcbases.arc_ribbon_glass": "Arc Ribbon Glass",
        "block.arcbases.arc_ribbon_pane": "Arc Ribbon Glass Pane",
        "block.arcbases.arc_bulkhead_door": "Arc Bulkhead Door",
        "block.arcbases.arc_blast_shutter": "Arc Blast Shutter",
        "block.arcbases.arc_sandbag": "Arc Sandbag Wall",
        "block.arcbases.arc_barbed_wire": "Arc Barbed Wire",
        "block.arcbases.arc_jersey_barrier": "Arc Jersey Barrier",
        "block.arcbases.arc_cover_barricade": "Arc Cover Barricade",
        "block.arcbases.arc_hull_trim": "Arc Hull Trim",
        "block.arcbases.arc_curved_wall": "Arc Curved Wall",
        "block.arcbases.arc_vent_duct": "Arc Vent Duct",
        "block.arcbases.arc_console": "Arc Control Console",
        "block.arcbases.arc_fortress_wall": "Arc Fortress Wall",
        "block.arcbases.arc_wall_battlement": "Arc Wall Battlement",
        "block.arcbases.arc_tower_base": "Arc Tower Base",
        "block.arcbases.arc_tower_deck": "Arc Tower Observation Deck",
        "message.arcbases.door_mode": "Door mode: %s",
        "message.arcbases.door_locked": "Door locked (no power or owner-only)",
        "message.arcbases.door_color": "Glow color: %s",
        "message.arcbases.not_owner": "Only the owner can change this door.",
    })
    print(f"Generated {len(item_models)} blocks/items, models, blockstates, recipes, loot tables, tags, and lang.")


if __name__ == "__main__":
    main()
