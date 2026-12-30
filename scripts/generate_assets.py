"""Generate Arc Bases models, beveled painted atlases, animated ribbon glass, blockstates, recipes, loot tables, tags, and lang.

Follows the Arc model style (dark gunmetal, trim, copper, hazard bands, glowing cyan, PPU=4 beveled patches).
Run from repo root: python scripts/generate_assets.py
"""
import itertools
import json
import math
import os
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
    "trim": ((104, 109, 122), 5, "bevel", True),
    "steel": ((142, 148, 160), 6, "bevel", False),
    "flat": ((54, 57, 66), 4, None, False),
    "dark": ((38, 40, 48), 3, "bevel", False),
    "black": ((20, 21, 27), 2, "soft", False),
    "concrete": ((118, 122, 126), 8, "bevel", False),
    "concrete_dark": ((82, 85, 92), 6, "bevel", False),
    "bronze": ((86, 66, 56), 6, "bevel", True),
    "copper": ((200, 108, 64), 9, "bevel", False),
    "gold": ((226, 176, 58), 9, "bevel", False),
    "hazard": ((232, 184, 56), 5, "bevel", False),
    "vent": ((66, 69, 78), 4, "bevel", False),
    "cyan": ((46, 196, 214), 8, "soft", False),
    "green": ((59, 227, 122), 8, "soft", False),
    "amber": ((245, 181, 61), 8, "soft", False),
    "red": ((250, 62, 96), 10, "soft", False),
    "sandbag": ((176, 152, 114), 10, "soft", False),
    "sandbag_seam": ((124, 104, 74), 6, "soft", False),
    "wire": ((166, 174, 184), 8, "soft", False),
    "glass_frame": ((78, 86, 100), 4, "bevel", False),
}


def box(start, end, material="metal", glows=False, rotate=None):
    return {"from": start, "to": end, "material": material, "glows": glows, "rotate": rotate}


def shade(color, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in color[:3])


def patch(material, width, height, rng):
    base, grain, edge, rivets = MATERIALS[material]
    image = Image.new("RGBA", (width, height))
    for y in range(height):
        for x in range(width):
            image.putpixel((x, y), shade(base, rng.randint(-grain, grain)) + (255,))
    d = ImageDraw.Draw(image)
    if material == "hazard":
        for y in range(height):
            for x in range(width):
                if (x + y) // 5 % 2:
                    image.putpixel((x, y), shade((34, 32, 30), rng.randint(-3, 3)) + (255,))
    if material == "vent" and height > 6:
        for x in range(3, max(4, width - 3), 5):
            d.rectangle([x, 2, min(width - 2, x + 2), height - 3], fill=(18, 19, 24, 255))
            if x + 3 < width - 1:
                d.line([x + 3, 2, x + 3, height - 3], fill=shade(base, 36) + (255,))
    if material in ("cyan", "green", "amber", "red") and min(width, height) >= 3:
        inset = max(1, min(width, height) // 4)
        if width - 1 - inset > inset and height - 1 - inset > inset:
            d.rectangle([inset, inset, width - 1 - inset, height - 1 - inset], fill=shade(base, 65) + (255,))
    if material == "copper" and min(width, height) >= 6:
        d.line([1, height // 2, width - 2, height // 2], fill=shade(base, 34) + (255,))
    if material == "sandbag" and height >= 8:
        # subtle woven burlap cross-hatch
        for y in range(0, height, 4):
            d.line([0, y, width - 1, y], fill=shade(base, -14) + (255,))
        for x in range(0, width, 6):
            d.line([x, 0, x, height - 1], fill=shade(base, -10) + (255,))
    if edge and width > 2 and height > 2:
        strength = 1.0 if edge == "bevel" else 0.5
        d.line([1, 1, width - 2, 1], fill=shade(base, 38 * strength) + (255,))
        d.line([1, 1, 1, height - 2], fill=shade(base, 24 * strength) + (255,))
        d.line([1, height - 2, width - 2, height - 2], fill=shade(base, -26 * strength) + (255,))
        d.line([width - 2, 1, width - 2, height - 2], fill=shade(base, -18 * strength) + (255,))
        d.rectangle([0, 0, width - 1, height - 1], outline=shade(base, -44 * strength) + (255,))
    if rivets and width >= 18 and height >= 18:
        for x in (4, width - 6):
            for y in (4, height - 6):
                d.rectangle([x, y, x + 1, y + 1], fill=shade(base, -34) + (255,))
                d.point((x, y), fill=shade(base, 56) + (255,))
    for _ in range(width * height // 220 if material in ("metal", "hull", "trim", "concrete") else 0):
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
                faces[f] = {"uv": [x * unit, y * unit, (x + w) * unit, (y + h) * unit], "texture": "#atlas"}
            el = {"from": [round(v, 3) for v in e["from"]], "to": [round(v, 3) for v in e["to"]], "faces": faces}
            if e["glows"]:
                el["light_emission"] = 15
            if e["rotate"]:
                el["rotation"] = e["rotate"]
            out.append(el)
        result[name] = out
    return atlas, result, f"{MODID}:block/{atlas_name}"


# ---- Check z-fighting on non-rotated boxes ----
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


# ---- Animated Waving Ribbon Glass texture ----
def make_ribbon_glass_texture(path):
    """Creates a 64x64x16-frame animated translucent glass texture with smooth waving cyan ribbons."""
    w, h, frames = 64, 64, 16
    sheet = Image.new("RGBA", (w, h * frames), (0, 0, 0, 0))
    for f in range(frames):
        phase = (f / frames) * math.tau
        img = Image.new("RGBA", (w, h), (168, 224, 240, 56))
        px = img.load()
        for y in range(h):
            for x in range(w):
                # Subtle diagonal frosted sheen
                sheen = 12 if ((x + y + f * 4) % 64) < 3 else 0
                r, g, b, a = 152 + sheen, 214 + sheen, 234 + sheen, 48 + sheen * 2
                # Three flowing sinusoidal energy ribbons
                for idx, (base_y, amp, freq, spd, thick) in enumerate((
                    (18.0, 5.5, 2.0, 1.0, 2.8),
                    (33.0, 7.0, 1.0, -1.0, 3.6),
                    (48.0, 4.5, 2.0, 1.0, 2.2),
                )):
                    cy = base_y + math.sin((x / w) * math.tau * freq + phase * spd + idx * 1.3) * amp
                    dist = abs(y - cy)
                    if dist < thick + 2.5:
                        core = max(0.0, 1.0 - dist / thick)
                        halo = max(0.0, 1.0 - dist / (thick + 2.5))
                        a = min(255, int(a + halo * 120 + core * 125))
                        r = min(255, int(r * (1 - halo * 0.65) + (46 + core * 160) * halo * 0.65))
                        g = min(255, int(g * (1 - halo * 0.5) + (210 + core * 45) * halo * 0.5))
                        b = min(255, int(b * (1 - halo * 0.4) + (235 + core * 20) * halo * 0.4))
                # Delicate inner edge tint (no thick opaque border so blocks tile seamlessly!)
                if x in (0, w - 1) or y in (0, h - 1):
                    a = min(255, max(a, 92))
                    r, g, b = 122, 198, 224
                px[x, y] = (r, g, b, a)
        sheet.paste(img, (0, f * h))
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(path)
    meta = {"animation": {"frametime": 2, "interpolate": True}}
    path.with_suffix(".png.mcmeta").write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")


# ---- Models ----
def m_hull_core():
    return [box([0.5, 0.5, 0.5], [15.5, 15.5, 15.5], "hull")]


def m_hull_face_north():
    # Raised rounded-feel outer plate with subtle seam & trim corners
    return [
        box([1.5, 1.5, 0.0], [14.5, 14.5, 0.5], "hull"),
        box([0.5, 1.5, 0.08], [1.5, 14.5, 0.5], "trim"),
        box([14.5, 1.5, 0.08], [15.5, 14.5, 0.5], "trim"),
        box([1.5, 0.5, 0.08], [14.5, 1.5, 0.5], "trim"),
        box([1.5, 14.5, 0.08], [14.5, 15.5, 0.5], "trim"),
    ]


def m_hull_face_south():
    return [
        box([1.5, 1.5, 15.5], [14.5, 14.5, 16.0], "hull"),
        box([0.5, 1.5, 15.5], [1.5, 14.5, 15.92], "trim"),
        box([14.5, 1.5, 15.5], [15.5, 14.5, 15.92], "trim"),
        box([1.5, 0.5, 15.5], [14.5, 1.5, 15.92], "trim"),
        box([1.5, 14.5, 15.5], [14.5, 15.5, 15.92], "trim"),
    ]


def m_hull_face_west():
    return [
        box([0.0, 1.5, 1.5], [0.5, 14.5, 14.5], "hull"),
        box([0.08, 1.5, 0.5], [0.5, 14.5, 1.5], "trim"),
        box([0.08, 1.5, 14.5], [0.5, 14.5, 15.5], "trim"),
        box([0.08, 0.5, 1.5], [0.5, 1.5, 14.5], "trim"),
        box([0.08, 14.5, 1.5], [0.5, 15.5, 14.5], "trim"),
    ]


def m_hull_face_east():
    return [
        box([15.5, 1.5, 1.5], [16.0, 14.5, 14.5], "hull"),
        box([15.5, 1.5, 0.5], [15.92, 14.5, 1.5], "trim"),
        box([15.5, 1.5, 14.5], [15.92, 14.5, 15.5], "trim"),
        box([15.5, 0.5, 1.5], [15.92, 1.5, 14.5], "trim"),
        box([15.5, 14.5, 1.5], [15.92, 15.5, 14.5], "trim"),
    ]


def m_hull_face_up():
    return [
        box([1.5, 15.5, 1.5], [14.5, 16.0, 14.5], "hull"),
        box([0.5, 15.5, 1.5], [1.5, 15.92, 14.5], "trim"),
        box([14.5, 15.5, 1.5], [15.5, 15.92, 14.5], "trim"),
        box([1.5, 15.5, 0.5], [14.5, 15.92, 1.5], "trim"),
        box([1.5, 15.5, 14.5], [14.5, 15.92, 15.5], "trim"),
    ]


def m_hull_face_down():
    return [
        box([1.5, 0.0, 1.5], [14.5, 0.5, 14.5], "hull"),
        box([0.5, 0.08, 1.5], [1.5, 0.5, 14.5], "trim"),
        box([14.5, 0.08, 1.5], [15.5, 0.5, 14.5], "trim"),
        box([1.5, 0.08, 0.5], [14.5, 0.5, 1.5], "trim"),
        box([1.5, 0.08, 14.5], [14.5, 0.5, 15.5], "trim"),
    ]


def m_hull_full_item():
    # Distinct rounded beveled cube for inventory icon
    e = [box([0.5, 0.5, 0.5], [15.5, 15.5, 15.5], "hull")]
    for f in (m_hull_face_north, m_hull_face_south, m_hull_face_west, m_hull_face_east, m_hull_face_up, m_hull_face_down):
        e += f()
    # Recessed copper seam strip on front/back accents
    e += [
        box([5.0, 14.9, 14.9], [11.0, 15.1, 15.1], "cyan", True),
    ]
    return e


def m_ramp():
    # Stepped base fill + sloped trim cap (facing north = rises toward south)
    e = [
        box([0, 0, 0], [16, 2, 16], "dark"),
        box([0, 2, 2], [16, 4, 16], "hull"),
        box([0, 4, 4], [16, 6, 16], "hull"),
        box([0, 6, 6], [16, 8, 16], "hull"),
        box([0, 8, 8], [16, 10, 16], "hull"),
        box([0, 10, 10], [16, 12, 16], "hull"),
        box([0, 12, 12], [16, 14, 16], "hull"),
        box([0, 14, 14], [16, 16, 16], "trim"),
        # Side trim rails
        box([0, 2.02, 0.1], [0.8, 3.2, 2.0], "trim"),
        box([15.2, 2.02, 0.1], [16, 3.2, 2.0], "trim"),
        box([1.0, 15.0, 15.2], [15.0, 16.02, 16.02], "copper"),
    ]
    return e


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


def m_pillar_core():
    # Octagonal rounded pillar core (crossed slabs with slight inset to avoid z-fighting)
    return [
        box([4.2, 0, 5.4], [11.8, 16, 10.6], "metal"),
        box([5.4, 0.02, 4.2], [10.6, 15.98, 11.8], "metal"),
        box([4.8, 0.5, 4.8], [11.2, 1.8, 11.2], "trim"),
        box([4.8, 14.2, 4.8], [11.2, 15.5, 11.2], "trim"),
        box([4.6, 7.2, 4.6], [11.4, 8.8, 11.4], "copper"),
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
            box([2.2, 0.5, 2.2], [13.8, 2.5, 13.8], "hull"),
            box([3.2, 2.5, 3.2], [12.8, 3.0, 12.8], "dark"),
            box([6.0, 3.0, 4.5], [10.0, 3.4, 5.7], "copper"),
            box([5.0, 2.52, 11.8], [11.0, 3.02, 12.76], "hazard"),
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
        box([2.8, 13.5, 6.8], [13.2, 13.8, 9.2], "cyan", True),
        box([1.0, 14.6, 6.0], [1.5, 15.8, 10.0], "copper"),
        box([14.5, 14.6, 6.0], [15.0, 15.8, 10.0], "copper"),
    ]


def m_door_frame(is_shutter=False, opened=False):
    # Static heavy bulkhead frame (lower half; upper half mirrors cleanly via blockstate)
    mat_accent = "hazard" if is_shutter else "copper"
    e = [
        box([0, 0, 5.2], [2.4, 16, 10.8], "metal"),
        box([13.6, 0, 5.2], [16, 16, 10.8], "metal"),
        box([0.2, 0.04, 4.6], [2.6, 1.5, 11.4], "trim"),
        box([13.4, 0.04, 4.6], [15.8, 1.5, 11.4], "trim"),
        box([2.4, 0.02, 6.2], [13.6, 0.8, 9.8], "dark"),
        box([0.6, 10.0, 4.7], [1.9, 13.5, 5.2], mat_accent),
        box([14.1, 10.0, 4.7], [15.4, 13.5, 5.2], mat_accent),
        box([0.6, 10.0, 10.8], [1.9, 13.5, 11.3], mat_accent),
        box([14.1, 10.0, 10.8], [15.4, 13.5, 11.3], mat_accent),
    ]
    if not opened:
        if not is_shutter:
            # Closed sliding double leaves
            e += [
                box([2.4, 0.82, 6.6], [7.9, 15.98, 9.4], "hull"),
                box([8.1, 0.82, 6.6], [13.6, 15.98, 9.4], "hull"),
                box([7.2, 4.0, 6.2], [7.88, 12.0, 6.58], "trim"),
                box([8.12, 4.0, 6.2], [8.8, 12.0, 6.58], "trim"),
            ]
        else:
            # Closed ribbed blast shutter slats
            for i in range(4):
                y0 = 0.82 + i * 3.78
                e.append(box([2.42, y0, 6.7], [13.58, y0 + 3.2, 9.3], "metal" if i % 2 == 0 else "dark"))
            e.append(box([2.42, 0.82, 6.38], [13.58, 2.4, 6.68], "hazard"))
    else:
        if not is_shutter:
            # Retracted leaf edges tucked into the jambs
            e += [
                box([2.42, 0.82, 6.6], [3.5, 15.98, 9.4], "hull"),
                box([12.5, 0.82, 6.6], [13.58, 15.98, 9.4], "hull"),
            ]
    return e


def m_door_frame_upper(is_shutter=False, opened=False):
    mat_accent = "hazard" if is_shutter else "copper"
    e = [
        box([0, 0, 5.2], [2.4, 12.6, 10.8], "metal"),
        box([13.6, 0, 5.2], [16, 12.6, 10.8], "metal"),
        box([0, 12.6, 4.8], [16, 16, 11.2], "trim"),
        box([2.4, 11.4, 5.8], [13.6, 12.6, 10.2], "dark"),
        box([4.2, 13.2, 4.5], [11.8, 14.4, 4.8], "cyan", True),
        box([4.2, 13.2, 11.2], [11.8, 14.4, 11.5], "cyan", True),
        box([0.6, 3.0, 4.7], [1.9, 6.5, 5.2], mat_accent),
        box([14.1, 3.0, 4.7], [15.4, 6.5, 5.2], mat_accent),
    ]
    if not opened:
        if not is_shutter:
            e += [
                box([2.4, 0.02, 6.6], [7.9, 11.38, 9.4], "hull"),
                box([8.1, 0.02, 6.6], [13.6, 11.38, 9.4], "hull"),
                box([4.2, 7.6, 6.18], [11.8, 8.8, 6.58], "cyan", True),
            ]
        else:
            for i in range(3):
                y0 = 0.02 + i * 3.78
                e.append(box([2.42, y0, 6.7], [13.58, y0 + 3.2, 9.3], "metal" if i % 2 == 0 else "dark"))
    else:
        if not is_shutter:
            e += [
                box([2.42, 0.02, 6.6], [3.5, 11.38, 9.4], "hull"),
                box([12.5, 0.02, 6.6], [13.58, 11.38, 9.4], "hull"),
            ]
        else:
            # Rolled shutter bottom lip peeking under the header
            e.append(box([2.42, 9.8, 6.38], [13.58, 11.38, 6.68], "hazard"))
    return e


def m_door_item(is_shutter=False):
    return m_door_frame(is_shutter, False)


def m_sandbag_core(stacked=False):
    e = [
        box([3.2, 0, 3.5], [12.8, 4.0, 12.5], "sandbag"),
        box([3.8, 4.0, 4.0], [12.2, 7.6, 12.0], "sandbag"),
        box([4.6, 3.6, 3.3], [11.4, 4.3, 3.5], "sandbag_seam"),
        box([4.6, 3.6, 12.5], [11.4, 4.3, 12.7], "sandbag_seam"),
    ]
    if stacked:
        e += [
            box([3.2, 7.6, 3.5], [12.8, 11.6, 12.5], "sandbag"),
            box([3.8, 11.6, 4.0], [12.2, 15.2, 12.0], "sandbag"),
            box([4.6, 11.2, 3.3], [11.4, 11.9, 3.5], "sandbag_seam"),
            box([4.6, 11.2, 12.5], [11.4, 11.9, 12.7], "sandbag_seam"),
        ]
    return e


def m_sandbag_arm_n(stacked=False):
    e = [
        box([3.5, 0, 0], [12.5, 3.8, 3.5], "sandbag"),
        box([4.0, 3.8, 0.2], [12.0, 7.3, 4.0], "sandbag"),
    ]
    if stacked:
        e += [
            box([3.5, 7.6, 0], [12.5, 11.4, 3.5], "sandbag"),
            box([4.0, 11.4, 0.2], [12.0, 14.9, 4.0], "sandbag"),
        ]
    return e


def m_barbed_wire(powered=False):
    coil_mat = "cyan" if powered else "wire"
    e = [
        # Two crossed corner steel stakes
        box([1.2, 0, 1.2], [2.4, 10.5, 2.4], "steel"),
        box([13.6, 0, 1.2], [14.8, 10.5, 2.4], "steel"),
        box([1.2, 0, 13.6], [2.4, 10.5, 14.8], "steel"),
        box([13.6, 0, 13.6], [14.8, 10.5, 14.8], "steel"),
        # Coiled wire bands
        box([1.8, 2.2, 2.0], [14.2, 3.0, 2.8], coil_mat, powered),
        box([1.8, 6.2, 2.0], [14.2, 7.0, 2.8], coil_mat, powered),
        box([1.8, 2.2, 13.2], [14.2, 3.0, 14.0], coil_mat, powered),
        box([1.8, 6.2, 13.2], [14.2, 7.0, 14.0], coil_mat, powered),
        box([2.0, 4.2, 2.4], [2.8, 5.0, 13.6], coil_mat, powered),
        box([13.2, 4.2, 2.4], [14.0, 5.0, 13.6], coil_mat, powered),
        # Center cross barb ring
        box([4.0, 4.0, 7.4], [12.0, 4.8, 8.6], "wire"),
        box([7.4, 1.4, 4.0], [8.6, 8.6, 4.8], "wire"),
        box([7.4, 1.4, 11.2], [8.6, 8.6, 12.0], "wire"),
    ]
    return e


def m_jersey_barrier_core():
    return [
        box([2.5, 0, 2.5], [13.5, 4.5, 13.5], "concrete_dark"),
        box([4.0, 4.5, 4.0], [12.0, 10.5, 12.0], "concrete"),
        box([5.2, 10.5, 5.2], [10.8, 15.0, 10.8], "concrete"),
        box([5.0, 13.2, 4.9], [11.0, 14.6, 5.2], "hazard"),
        box([5.0, 13.2, 10.8], [11.0, 14.6, 11.1], "hazard"),
    ]


def m_jersey_barrier_arm_n():
    return [
        box([2.8, 0, 0], [13.2, 4.2, 2.5], "concrete_dark"),
        box([4.3, 4.2, 0], [11.7, 10.2, 4.0], "concrete"),
        box([5.5, 10.2, 0], [10.5, 14.8, 5.2], "concrete"),
    ]


def m_cover_barricade_core():
    return [
        box([2.8, 0, 2.8], [13.2, 2.0, 13.2], "dark"),
        box([3.4, 2.0, 3.4], [12.6, 10.5, 12.6], "metal"),
        box([3.0, 10.5, 3.0], [13.0, 12.0, 13.0], "trim"),
        box([3.4, 11.1, 2.75], [12.6, 11.9, 3.0], "cyan", True),
        box([3.4, 11.1, 13.0], [12.6, 11.9, 13.25], "cyan", True),
        box([4.0, 3.2, 3.1], [12.0, 4.4, 3.4], "hazard"),
        box([4.0, 3.2, 12.6], [12.0, 4.4, 12.9], "hazard"),
    ]


def m_cover_barricade_arm_n():
    return [
        box([3.0, 0, 0], [13.0, 1.8, 2.8], "dark"),
        box([3.6, 1.8, 0], [12.4, 10.3, 3.4], "metal"),
        box([3.2, 10.3, 0], [12.8, 11.8, 3.0], "trim"),
        box([3.5, 10.9, 0.2], [12.5, 11.7, 0.5], "cyan", True),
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
        "arc_catwalk_deck": m_catwalk_deck(),
        "arc_catwalk_rail_n": m_catwalk_rail_n(),
        "arc_pillar_core": m_pillar_core(),
        "arc_pillar_arm_n": m_pillar_arm_n(),
        "arc_floor_hatch_closed": m_floor_hatch(False),
        "arc_floor_hatch_open": m_floor_hatch(True),
        "arc_grate": m_grate(),
        "arc_light_strip": m_light_strip(),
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

    # Animated waving ribbon glass texture
    make_ribbon_glass_texture(ASSETS / "textures" / "block" / "arc_ribbon_glass.png")

    item_parent_models = {
        "arc_hull_item", "arc_ramp", "arc_catwalk_deck", "arc_pillar_core",
        "arc_floor_hatch_closed", "arc_grate", "arc_light_strip",
        "arc_bulkhead_door_item", "arc_blast_shutter_item",
        "arc_sandbag_core", "arc_barbed_wire", "arc_jersey_barrier_core", "arc_cover_barricade_core",
    }
    for name, elems in baked.items():
        write_model(name, elems, atlas_tex, parent="minecraft:block/block" if name in item_parent_models else None)

    # Ribbon glass block & pane models (translucent animated ribbon texture)
    write_json(ASSETS / "models" / "block" / "arc_ribbon_glass.json", {
        "parent": "minecraft:block/cube_all",
        "render_type": "minecraft:translucent",
        "textures": {"all": f"{MODID}:block/arc_ribbon_glass"},
    })
    write_json(ASSETS / "models" / "block" / "arc_ribbon_pane_post.json", {
        "parent": "minecraft:block/template_glass_pane_post",
        "render_type": "minecraft:translucent",
        "textures": {"pane": f"{MODID}:block/arc_ribbon_glass", "edge": f"{MODID}:block/arc_ribbon_glass"},
    })
    write_json(ASSETS / "models" / "block" / "arc_ribbon_pane_side.json", {
        "parent": "minecraft:block/template_glass_pane_side",
        "render_type": "minecraft:translucent",
        "textures": {"pane": f"{MODID}:block/arc_ribbon_glass", "edge": f"{MODID}:block/arc_ribbon_glass"},
    })
    write_json(ASSETS / "models" / "block" / "arc_ribbon_pane_side_alt.json", {
        "parent": "minecraft:block/template_glass_pane_side_alt",
        "render_type": "minecraft:translucent",
        "textures": {"pane": f"{MODID}:block/arc_ribbon_glass", "edge": f"{MODID}:block/arc_ribbon_glass"},
    })
    write_json(ASSETS / "models" / "block" / "arc_ribbon_pane_noside.json", {
        "parent": "minecraft:block/template_glass_pane_noside",
        "render_type": "minecraft:translucent",
        "textures": {"pane": f"{MODID}:block/arc_ribbon_glass"},
    })
    write_json(ASSETS / "models" / "block" / "arc_ribbon_pane_noside_alt.json", {
        "parent": "minecraft:block/template_glass_pane_noside_alt",
        "render_type": "minecraft:translucent",
        "textures": {"pane": f"{MODID}:block/arc_ribbon_glass"},
    })
    write_json(ASSETS / "models" / "block" / "arc_ribbon_pane_item.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"{MODID}:block/arc_ribbon_glass"},
    })

    # ---- Blockstates ----
    # 1. arc_hull: multipart rounded faces when NOT connected on that side!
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

    # 2. arc_ramp
    write_json(ASSETS / "blockstates" / "arc_ramp.json", {
        "variants": {
            "facing=north": {"model": f"{MODID}:block/arc_ramp"},
            "facing=east": {"model": f"{MODID}:block/arc_ramp", "y": 90},
            "facing=south": {"model": f"{MODID}:block/arc_ramp", "y": 180},
            "facing=west": {"model": f"{MODID}:block/arc_ramp", "y": 270},
        }
    })

    # 3. arc_catwalk (railings appear on open sides)
    write_json(ASSETS / "blockstates" / "arc_catwalk.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_catwalk_deck"}},
            {"when": {"north": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n"}},
            {"when": {"east": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n", "y": 90}},
            {"when": {"south": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n", "y": 180}},
            {"when": {"west": "false"}, "apply": {"model": f"{MODID}:block/arc_catwalk_rail_n", "y": 270}},
        ]
    })

    # 4. arc_pillar
    write_json(ASSETS / "blockstates" / "arc_pillar.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_pillar_core"}},
            {"when": {"north": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n"}},
            {"when": {"east": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n", "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n", "y": 180}},
            {"when": {"west": "true"}, "apply": {"model": f"{MODID}:block/arc_pillar_arm_n", "y": 270}},
        ]
    })

    # 5. arc_floor_hatch
    hatch_variants = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        hatch_variants[f"facing={facing},open=false"] = {"model": f"{MODID}:block/arc_floor_hatch_closed", "y": y}
        hatch_variants[f"facing={facing},open=true"] = {"model": f"{MODID}:block/arc_floor_hatch_open", "y": y}
    write_json(ASSETS / "blockstates" / "arc_floor_hatch.json", {"variants": hatch_variants})

    # 6. arc_grate
    write_json(ASSETS / "blockstates" / "arc_grate.json", {
        "variants": {"": {"model": f"{MODID}:block/arc_grate"}}
    })

    # 7. arc_light_strip (rotates for all 6 attached faces)
    write_json(ASSETS / "blockstates" / "arc_light_strip.json", {
        "variants": {
            "facing=down": {"model": f"{MODID}:block/arc_light_strip"},
            "facing=up": {"model": f"{MODID}:block/arc_light_strip", "x": 180},
            "facing=north": {"model": f"{MODID}:block/arc_light_strip", "x": 90, "y": 180},
            "facing=south": {"model": f"{MODID}:block/arc_light_strip", "x": 90},
            "facing=west": {"model": f"{MODID}:block/arc_light_strip", "x": 90, "y": 90},
            "facing=east": {"model": f"{MODID}:block/arc_light_strip", "x": 90, "y": 270},
        }
    })

    # 8. arc_ribbon_glass & pane
    write_json(ASSETS / "blockstates" / "arc_ribbon_glass.json", {
        "variants": {"": {"model": f"{MODID}:block/arc_ribbon_glass"}}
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

    # 9. Electric doors (with open & closed visual states!)
    for door in ("arc_bulkhead_door", "arc_blast_shutter"):
        dv = {}
        for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            dv[f"facing={facing},half=lower,open=false"] = {"model": f"{MODID}:block/{door}_lower", "y": y}
            dv[f"facing={facing},half=lower,open=true"] = {"model": f"{MODID}:block/{door}_lower_open", "y": y}
            dv[f"facing={facing},half=upper,open=false"] = {"model": f"{MODID}:block/{door}_upper", "y": y}
            dv[f"facing={facing},half=upper,open=true"] = {"model": f"{MODID}:block/{door}_upper_open", "y": y}
        write_json(ASSETS / "blockstates" / f"{door}.json", {"variants": dv})

    # 10. arc_sandbag (stackable + auto-connect)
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

    # 11. arc_barbed_wire
    write_json(ASSETS / "blockstates" / "arc_barbed_wire.json", {
        "variants": {
            "powered=false": {"model": f"{MODID}:block/arc_barbed_wire"},
            "powered=true": {"model": f"{MODID}:block/arc_barbed_wire_powered"},
        }
    })

    # 12. arc_jersey_barrier
    write_json(ASSETS / "blockstates" / "arc_jersey_barrier.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_jersey_barrier_core"}},
            {"when": {"north": "true"}, "apply": {"model": f"{MODID}:block/arc_jersey_barrier_arm_n"}},
            {"when": {"east": "true"}, "apply": {"model": f"{MODID}:block/arc_jersey_barrier_arm_n", "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": f"{MODID}:block/arc_jersey_barrier_arm_n", "y": 180}},
            {"when": {"west": "true"}, "apply": {"model": f"{MODID}:block/arc_jersey_barrier_arm_n", "y": 270}},
        ]
    })

    # 13. arc_cover_barricade
    write_json(ASSETS / "blockstates" / "arc_cover_barricade.json", {
        "multipart": [
            {"apply": {"model": f"{MODID}:block/arc_cover_barricade_core"}},
            {"when": {"north": "true"}, "apply": {"model": f"{MODID}:block/arc_cover_barricade_arm_n"}},
            {"when": {"east": "true"}, "apply": {"model": f"{MODID}:block/arc_cover_barricade_arm_n", "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": f"{MODID}:block/arc_cover_barricade_arm_n", "y": 180}},
            {"when": {"west": "true"}, "apply": {"model": f"{MODID}:block/arc_cover_barricade_arm_n", "y": 270}},
        ]
    })

    # ---- Item definitions ----
    item_models = {
        "arc_hull": "arc_hull_item",
        "arc_ramp": "arc_ramp",
        "arc_catwalk": "arc_catwalk_deck",
        "arc_pillar": "arc_pillar_core",
        "arc_floor_hatch": "arc_floor_hatch_closed",
        "arc_grate": "arc_grate",
        "arc_light_strip": "arc_light_strip",
        "arc_ribbon_glass": "arc_ribbon_glass",
        "arc_ribbon_pane": "arc_ribbon_pane_item",
        "arc_bulkhead_door": "arc_bulkhead_door_item",
        "arc_blast_shutter": "arc_blast_shutter_item",
        "arc_sandbag": "arc_sandbag_core",
        "arc_barbed_wire": "arc_barbed_wire",
        "arc_jersey_barrier": "arc_jersey_barrier_core",
        "arc_cover_barricade": "arc_cover_barricade_core",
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
        f"{MODID}:arc_hull", f"{MODID}:arc_bulkhead_door", f"{MODID}:arc_blast_shutter", f"{MODID}:arc_jersey_barrier"
    ]})

    # ---- Recipes (affordable survival recipes from iron, copper, stone, glass, sand) ----
    recipes = {
        "arc_hull": (["SIS", "ICI", "SIS"], {"S": "minecraft:stone", "I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot"}, 8),
        "arc_ramp": (["  H", " HH", "HHH"], {"H": f"{MODID}:arc_hull"}, 6),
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
        "message.arcbases.door_mode": "Door mode: %s",
        "message.arcbases.door_locked": "Door locked (no power or owner-only)",
        "message.arcbases.door_color": "Glow color: %s",
        "message.arcbases.not_owner": "Only the owner can change this door.",
    })
    print(f"Generated {len(item_models)} blocks/items, models, blockstates, recipes, loot tables, tags, and lang.")


if __name__ == "__main__":
    main()
