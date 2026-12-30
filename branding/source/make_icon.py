"""Arc Bases logo in the Arc Driller style: the real 3D Watchtower (base + observation deck) rendered large
from its own generated model JSON and painted bevel atlas, outlined with a dark rim on the studio's stepped night tile.

Run from the repository root after scripts/generate_assets.py: python branding/source/make_icon.py
Writes branding/icon/tower.png, icon_<size>.png, arcbases_logo.png, and the jar's icon.png.
"""
import json
import math
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "common/src/main/resources/assets/arcbases"
OUT = ROOT / "branding/icon"

FACES = {
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)),
    "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)),
    "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
    "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)),
    "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
}
LIGHT = (-0.35, 0.75, 0.56)


def turn(point, axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    p = list(point)
    i, j = [(1, 2), (2, 0), (0, 1)][axis]
    p[i], p[j] = c * point[i] - s * point[j], s * point[i] + c * point[j]
    return p


def render_stack(size, model_entries, turned=(26, 38, 0), texture="textures/block/arcbases_atlas.png"):
    """Renders one or more block models (list of (model_path, y_offset)) at high resolution with true z-buffer."""
    atlas = Image.open(ASSETS / texture).convert("RGBA")
    rx, ry, rz = turned

    def view(p):
        return turn(turn(turn(p, 2, rz), 1, ry), 0, rx)

    quads = []
    # Compute vertical center for clean framing
    all_y = [off for _, off in model_entries]
    y_center = (min(all_y) + max(all_y) + 16.0) / 2.0

    for rel_path, y_off in model_entries:
        model = json.loads((ASSETS / rel_path).read_text(encoding="utf-8"))
        for element in model["elements"]:
            ends = (element["from"], element["to"])
            own = element.get("rotation")
            glows = element.get("light_emission", 0) > 0
            for name, face in element["faces"].items():
                points = []
                for corner in FACES[name]:
                    p = [ends[corner[k]][k] for k in range(3)]
                    if own:
                        o = own["origin"]
                        p = turn([p[k] - o[k] for k in range(3)], "xyz".index(own["axis"]), own["angle"])
                        p = [p[k] + o[k] for k in range(3)]
                    points.append(view([p[0] - 8.0, p[1] + y_off - y_center, p[2] - 8.0]))
                tl, tr, bl = points
                across = [tr[k] - tl[k] for k in range(3)]
                down = [bl[k] - tl[k] for k in range(3)]
                normal = [
                    down[1] * across[2] - down[2] * across[1],
                    down[2] * across[0] - down[0] * across[2],
                    down[0] * across[1] - down[1] * across[0],
                ]
                length = math.sqrt(sum(v * v for v in normal)) or 1.0
                normal = [v / length for v in normal]
                if normal[2] > 1e-6:
                    # Bright Arc Turrets-style studio lighting: lift dark gunmetal so it pops off the night tile!
                    lambert = max(0.0, sum(normal[k] * LIGHT[k] for k in range(3)))
                    shade = 1.15 if glows else (0.88 + 0.62 * lambert)
                    quads.append((tl, across, down, face["uv"], shade, glows))

    corners = [
        (tl[0] + a * across[0] + b * down[0], tl[1] + a * across[1] + b * down[1])
        for tl, across, down, _, _, _ in quads for a in (0, 1) for b in (0, 1)
    ]
    xs, ys = [c[0] for c in corners], [c[1] for c in corners]
    scale = (size * 0.94) / max(max(xs) - min(xs), max(ys) - min(ys))
    left = size / 2 - scale * (max(xs) + min(xs)) / 2
    top = size / 2 + scale * (max(ys) + min(ys)) / 2

    image = Image.new("RGBA", (size, size))
    out, texels = image.load(), atlas.load()
    depth = [[-1e9] * size for _ in range(size)]
    glass = []
    for tl, across, down, uv, shade, glows in quads:
        ox, oy = left + scale * tl[0], top - scale * tl[1]
        ax, ay, bx, by = scale * across[0], -scale * across[1], scale * down[0], -scale * down[1]
        det = ax * by - ay * bx
        if abs(det) < 1e-9:
            continue
        px = [ox, ox + ax, ox + bx, ox + ax + bx]
        py = [oy, oy + ay, oy + by, oy + ay + by]
        for y in range(max(0, int(min(py))), min(size, int(max(py)) + 2)):
            for x in range(max(0, int(min(px))), min(size, int(max(px)) + 2)):
                dx, dy = x + 0.5 - ox, y + 0.5 - oy
                a, b = (dx * by - dy * bx) / det, (dy * ax - dx * ay) / det
                if not (-0.001 <= a <= 1.001 and -0.001 <= b <= 1.001):
                    continue
                z = tl[2] + a * across[2] + b * down[2]
                if z <= depth[y][x]:
                    continue
                u = (uv[0] + (uv[2] - uv[0]) * min(max(a, 0.001), 0.999)) / 16 * atlas.width
                v = (uv[1] + (uv[3] - uv[1]) * min(max(b, 0.001), 0.999)) / 16 * atlas.height
                r, g, bl_, alpha = texels[min(atlas.width - 1, int(u)), min(atlas.height - 1, int(v))]
                if glows:
                    color = (min(255, int(r * 1.15)), min(255, int(g * 1.15)), min(255, int(bl_ * 1.15)))
                else:
                    # Subtle cool-steel lift so dark gunmetal reads as bright brushed metal like Arc Turrets
                    lift = 14 if max(r, g, bl_) < 110 else 0
                    color = (
                        min(255, int(r * shade + lift)),
                        min(255, int(g * shade + lift)),
                        min(255, int(bl_ * shade + lift + 4)),
                    )
                if alpha == 255:
                    depth[y][x] = z
                    out[x, y] = color + (255,)
                elif alpha:
                    glass.append((z, x, y, color, alpha / 255))
    for z, x, y, color, share in sorted(glass):
        if z > depth[y][x]:
            under = out[x, y]
            out[x, y] = tuple(int(color[k] * share + under[k] * (1 - share)) for k in range(3)) + (
                int(255 * share + under[3] * (1 - share)),
            )
    return image


def tile(size):
    """The studio's exact stepped-corner night tile with cyan glow toward the top-right."""
    n = 32
    small = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            cx, cy = min(max(x, 3.5), n - 4.5), min(max(y, 3.5), n - 4.5)
            if math.hypot(x - cx, y - cy) > 4:
                continue
            glow = max(0.0, 1.0 - math.hypot(x - 22, y - 9) / 17)
            small.putpixel((x, y), tuple(int(a + (b - a) * glow) for a, b in zip((24, 22, 38), (34, 74, 104))) + (255,))
    edge = small.copy()
    for y in range(n):
        for x in range(n):
            if small.getpixel((x, y))[3] and any(
                not (0 <= x + dx < n and 0 <= y + dy < n) or not small.getpixel((x + dx, y + dy))[3]
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
            ):
                edge.putpixel((x, y), (58, 54, 88, 255) if y < n // 2 else (46, 42, 70, 255))
    return edge.resize((size, size), Image.NEAREST)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    # Render stacked Arc Watchtower (base + observation deck) — iconic Arc Bases hero silhouette!
    tower = render_stack(
        1024,
        [
            ("models/block/arc_tower_base.json", 0.0),
            ("models/block/arc_tower_deck.json", 16.0),
        ],
        turned=(24, 38, 0),
    )
    tower = tower.crop(tower.getbbox())
    square = Image.new("RGBA", (max(tower.size),) * 2)
    square.paste(tower, ((square.width - tower.width) // 2, (square.height - tower.height) // 2))
    square.save(OUT / "tower.png", optimize=True)

    icon = tile(1024)
    art = tower.copy()
    art.thumbnail((880, 880), Image.LANCZOS)
    at = ((1024 - art.width) // 2, (1024 - art.height) // 2)
    mask = Image.new("L", (1024, 1024))
    mask.paste(art.getchannel("A"), at)
    # Signature thick dark ink rim so the 3D hero pops off the stepped night tile
    rim = mask.filter(ImageFilter.MaxFilter(17))
    icon.paste(Image.new("RGBA", icon.size, (8, 7, 14, 255)), (0, 0), ImageChops.multiply(rim, icon.getchannel("A")))
    icon.alpha_composite(art, at)

    for size in (32, 64, 128, 256, 512, 1024):
        icon.resize((size, size), Image.LANCZOS).save(OUT / f"icon_{size}.png", optimize=True)
    icon.resize((512, 512), Image.LANCZOS).save(OUT / "arcbases_logo.png", optimize=True)
    icon.resize((128, 128), Image.LANCZOS).save(OUT / "icon.png", optimize=True)
    icon.resize((128, 128), Image.LANCZOS).save(ROOT / "common/src/main/resources/icon.png", optimize=True)
    print(f"Wrote Arc Driller-style logo and all sizes -> {OUT}")


if __name__ == "__main__":
    main()
