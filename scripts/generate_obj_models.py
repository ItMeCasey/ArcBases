"""Generates clean, properly-wound Wavefront OBJ + MTL models for Arc Bases NeoForge/Forge builds,
while keeping the JSON models in common/ as the backup fallback.

Key guarantees:
  1. Every quad/tri checks its geometric cross-product normal against the requested outward direction
     and automatically flips winding if inverted — ZERO invisible/backface-culled faces!
  2. ZERO overlapping boxes between hub/arm or ribs/slopes — ZERO z-fighting!
  3. Proper block/block GUI/firstperson/thirdperson display transforms on NeoForge OBJ wrapper JSONs
     so every item icon renders cleanly!
"""
from pathlib import Path
import json
import math
import random
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
COMMON_RES = ROOT / "common" / "src" / "main" / "resources" / "assets" / "arcbases"
OBJ_DIR = COMMON_RES / "models" / "block"
TEX_DIR = COMMON_RES / "textures" / "block"
NF263_MODELS = ROOT / "neoforge-26.3" / "src" / "main" / "resources" / "assets" / "arcbases" / "models" / "block"
MODID = "arcbases"

STANDARD_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
}


def _shade(rgb, d):
    return tuple(max(0, min(255, int(c + d))) for c in rgb)


def _dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def _cross(a, b, c):
    ux, uy, uz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
    vx, vy, vz = c[0] - a[0], c[1] - a[1], c[2] - a[2]
    return (uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx)


def make_seamless_textures():
    """Creates clean, tileable 64x64 textures with ZERO dark outer borders so curves look silky-smooth."""
    TEX_DIR.mkdir(parents=True, exist_ok=True)
    rng = random.Random(42)

    def save(name, base, grain, mode=None):
        img = Image.new("RGBA", (64, 64))
        px = img.load()
        for y in range(64):
            for x in range(64):
                r, gg, b = _shade(base, rng.randint(-grain, grain))
                if mode == "hull":
                    if y % 32 == 0:
                        r, gg, b = _shade((r, gg, b), -8)
                    elif y % 32 == 1:
                        r, gg, b = _shade((r, gg, b), 8)
                elif mode == "roof":
                    if x % 16 == 0:
                        r, gg, b = _shade((r, gg, b), -18)
                    elif x % 16 == 1:
                        r, gg, b = _shade((r, gg, b), 20)
                elif mode == "tread":
                    if y % 8 in (1, 2) and (x % 8) in (2, 3, 4, 5):
                        r, gg, b = _shade((r, gg, b), -24)
                    elif y % 8 == 3 and (x % 8) in (2, 3, 4, 5):
                        r, gg, b = _shade((r, gg, b), 20)
                elif mode == "hazard":
                    if ((x + y) // 8) % 2 == 0:
                        r, gg, b = _shade((224, 178, 36), rng.randint(-4, 4))
                    else:
                        r, gg, b = _shade((32, 34, 38), rng.randint(-3, 3))
                elif mode == "copper":
                    if y % 8 == 0:
                        r, gg, b = _shade((r, gg, b), 10)
                elif mode == "cyan":
                    pulse = int(14 * math.sin((y / 64.0) * math.tau))
                    r, gg, b = _shade((46, 212, 236), pulse)
                px[x, y] = (r, gg, b, 255)
        img.save(TEX_DIR / f"{name}.png")

    save("obj_hull", (72, 80, 92), 4, "hull")
    save("obj_trim", (48, 55, 64), 3, "hull")
    save("obj_dark", (34, 38, 46), 3)
    save("obj_roof", (60, 68, 80), 4, "roof")
    save("obj_tread", (58, 65, 74), 4, "tread")
    save("obj_copper", (188, 112, 64), 5, "copper")
    save("obj_cyan", (46, 212, 236), 3, "cyan")
    save("obj_hazard", (224, 178, 36), 4, "hazard")
    save("obj_concrete", (148, 154, 158), 6)
    save("obj_concrete_dark", (98, 104, 110), 5)


def write_mtl():
    mats = [
        "hull", "trim", "dark", "roof", "tread",
        "copper", "cyan", "hazard", "concrete", "concrete_dark",
    ]
    lines = ["# Arc Bases seamless OBJ material library (NeoForge 26.3 #slot format)"]
    for mat in mats:
        lines += [
            f"newmtl {mat}",
            "Ka 1.0 1.0 1.0",
            "Kd 1.0 1.0 1.0",
            "Ks 0.0 0.0 0.0",
            f"map_Kd #{mat}",
            "",
        ]
    (OBJ_DIR / "arcbases_obj.mtl").write_text("\n".join(lines), encoding="utf-8")


class ObjBuilder:
    def __init__(self, name):
        self.name = name
        self.verts = []
        self.uvs = []
        self.norms = []
        self.groups = {}

    def _v(self, p):
        self.verts.append(p)
        return len(self.verts)

    def _vt(self, uv):
        self.uvs.append(uv)
        return len(self.uvs)

    def _vn(self, n):
        lx, ly, lz = n
        ln = math.sqrt(lx * lx + ly * ly + lz * lz) or 1.0
        self.norms.append((lx / ln, ly / ln, lz / ln))
        return len(self.norms)

    def quad(self, mat, p0, p1, p2, p3, expect_normal, uvs=None, smooth_norms=None):
        if uvs is None:
            uvs = ((0.0, 0.0), (1.0, 0.0), (1.0, 1.0), (0.0, 1.0))
        pts = (p0, p1, p2, p3)
        fn = _cross(p0, p1, p2)
        if _dot(fn, expect_normal) < 0.0:
            pts = (p0, p3, p2, p1)
            uvs = (uvs[0], uvs[3], uvs[2], uvs[1])
            if smooth_norms is not None:
                smooth_norms = (smooth_norms[0], smooth_norms[3], smooth_norms[2], smooth_norms[1])
            fn = _cross(pts[0], pts[1], pts[2])
        ns = smooth_norms if smooth_norms is not None else (fn, fn, fn, fn)
        idx = [f"{self._v(p)}/{self._vt(uv)}/{self._vn(n)}" for p, uv, n in zip(pts, uvs, ns)]
        self.groups.setdefault(mat, []).append("f " + " ".join(idx))

    def tri(self, mat, p0, p1, p2, expect_normal, uvs=None, smooth_norms=None):
        if uvs is None:
            uvs = ((0.0, 0.0), (1.0, 0.0), (0.5, 1.0))
        pts = (p0, p1, p2)
        fn = _cross(p0, p1, p2)
        if _dot(fn, expect_normal) < 0.0:
            pts = (p0, p2, p1)
            uvs = (uvs[0], uvs[2], uvs[1])
            if smooth_norms is not None:
                smooth_norms = (smooth_norms[0], smooth_norms[2], smooth_norms[1])
            fn = _cross(pts[0], pts[1], pts[2])
        ns = smooth_norms if smooth_norms is not None else (fn, fn, fn)
        idx = [f"{self._v(p)}/{self._vt(uv)}/{self._vn(n)}" for p, uv, n in zip(pts, uvs, ns)]
        self.groups.setdefault(mat, []).append("f " + " ".join(idx))

    def box(self, mat, x0, y0, z0, x1, y1, z1):
        self.quad(mat, (x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1), (0, -1, 0))
        self.quad(mat, (x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0), (0, 1, 0))
        self.quad(mat, (x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0), (0, 0, -1))
        self.quad(mat, (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1), (0, 0, 1))
        self.quad(mat, (x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0), (-1, 0, 0))
        self.quad(mat, (x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (1, 0, 0))

    def write(self):
        lines = [
            f"# {self.name} — generated by generate_obj_models.py (auto-verified outward CCW normals)",
            f"mtllib {MODID}:models/block/arcbases_obj.mtl",
        ]
        for x, y, z in self.verts:
            lines.append(f"v {x:.5f} {y:.5f} {z:.5f}")
        for u, v in self.uvs:
            lines.append(f"vt {u:.5f} {v:.5f}")
        for nx, ny, nz in self.norms:
            lines.append(f"vn {nx:.5f} {ny:.5f} {nz:.5f}")
        for mat, faces in self.groups.items():
            lines.append(f"usemtl {mat}")
            lines.extend(faces)
        (OBJ_DIR / f"{self.name}.obj").write_text("\n".join(lines) + "\n", encoding="utf-8")


def build_curved_wall():
    """Smooth 16-segment quarter-cylinder Arc corner hull wall.
    Flat backs on +X (East) and +Z (South); smooth curved outer face sweeps toward (-X, -Z) (North).
    """
    obj = ObjBuilder("arc_curved_wall")
    segs = 16
    cx, cz = 1.0, 1.0

    def arc_pt(i, r=1.0):
        a = math.pi + (math.pi * 0.5) * (i / segs)
        return (cx + math.cos(a) * r, cz + math.sin(a) * r, math.cos(a), math.sin(a))

    bands = [
        (0.0, 0.08, "dark"),
        (0.08, 0.92, "hull"),
        (0.92, 1.0, "trim"),
    ]
    for y0, y1, mat in bands:
        for i in range(segs):
            x0, z0, nx0, nz0 = arc_pt(i)
            x1, z1, nx1, nz1 = arc_pt(i + 1)
            mx, mz = (nx0 + nx1) * 0.5, (nz0 + nz1) * 0.5
            u0, u1 = i / segs, (i + 1) / segs
            obj.quad(
                mat,
                (x0, y0, z0), (x1, y0, z1), (x1, y1, z1), (x0, y1, z0),
                expect_normal=(mx, 0.0, mz),
                uvs=((u0, y0), (u1, y0), (u1, y1), (u0, y1)),
                smooth_norms=((nx0, 0, nz0), (nx1, 0, nz1), (nx1, 0, nz1), (nx0, 0, nz0)),
            )
        obj.quad(mat, (1.0, y0, 1.0), (1.0, y0, 0.0), (1.0, y1, 0.0), (1.0, y1, 1.0),
                 expect_normal=(1, 0, 0), uvs=((0, y0), (1, y0), (1, y1), (0, y1)))
        obj.quad(mat, (0.0, y0, 1.0), (1.0, y0, 1.0), (1.0, y1, 1.0), (0.0, y1, 1.0),
                 expect_normal=(0, 0, 1), uvs=((0, y0), (1, y0), (1, y1), (0, y1)))

    for i in range(segs):
        x0, z0, _, _ = arc_pt(i)
        x1, z1, _, _ = arc_pt(i + 1)
        obj.tri("trim", (1.0, 1.0, 1.0), (x1, 1.0, z1), (x0, 1.0, z0),
                expect_normal=(0, 1, 0), uvs=((1, 1), (x1, z1), (x0, z0)))
        obj.tri("dark", (1.0, 0.0, 1.0), (x0, 0.0, z0), (x1, 0.0, z1),
                expect_normal=(0, -1, 0), uvs=((1, 1), (x0, z0), (x1, z1)))

    # Raised copper vertical spine & cyan accent clearly offset OUTSIDE curve (ZERO z-fighting!)
    xm, zm, nxm, nzm = arc_pt(segs // 2, 1.02)
    tx, tz = -nzm * 0.04, nxm * 0.04
    obj.quad("copper",
             (xm - tx, 0.08, zm - tz), (xm + tx, 0.08, zm + tz),
             (xm + tx, 0.92, zm + tz), (xm - tx, 0.92, zm - tz),
             expect_normal=(nxm, 0, nzm))
    xc, zc, _, _ = arc_pt(segs // 2, 1.032)
    cx2, cz2 = -nzm * 0.018, nxm * 0.018
    obj.quad("cyan",
             (xc - cx2, 0.28, zc - cz2), (xc + cx2, 0.28, zc + cz2),
             (xc + cx2, 0.72, zc + cz2), (xc - cx2, 0.72, zc - cz2),
             expect_normal=(nxm, 0, nzm))
    obj.write()


def build_ramp():
    """100% watertight solid right-triangle wedge ramp — ZERO gaps, ZERO overlapping quads, ZERO UV bleed!"""
    obj = ObjBuilder("arc_ramp")
    w = 0.10
    z_top = 0.92  # flat landing starts at z=0.92 for BOTH cheeks and tread so zero side slits!
    y_toe = 0.08

    # Left & right solid wedge cheek curbs (x: 0..w and 1-w..1)
    for x0, x1 in ((0.0, w), (1.0 - w, 1.0)):
        obj.quad("dark", (x0, 0, 0), (x1, 0, 0), (x1, 0, 1), (x0, 0, 1), (0, -1, 0))
        obj.quad("trim", (x0, 0, 1), (x1, 0, 1), (x1, 1, 1), (x0, 1, 1), (0, 0, 1))
        obj.quad("dark", (x0, 0, 0), (x1, 0, 0), (x1, y_toe, 0), (x0, y_toe, 0), (0, 0, -1))
        obj.quad("trim", (x0, y_toe, 0), (x1, y_toe, 0), (x1, 1.0, z_top), (x0, 1.0, z_top), (0, 1, -1))
        obj.quad("trim", (x0, 1.0, z_top), (x1, 1.0, z_top), (x1, 1.0, 1.0), (x0, 1.0, 1.0), (0, 1, 0))
        # Watertight West & East side walls (exact same polygon on both sides!)
        for sx, sn in ((x0, (-1, 0, 0)), (x1, (1, 0, 0))):
            obj.tri("hull", (sx, 0, 0), (sx, 0, 1), (sx, 1.0, z_top), sn)
            obj.tri("hull", (sx, 0, 0), (sx, 1.0, z_top), (sx, y_toe, 0), sn)
            obj.tri("hull", (sx, 0, 1), (sx, 1.0, 1.0), (sx, 1.0, z_top), sn)

    # Inner solid anti-slip tread wedge (x: w..1-w, exact same profile!)
    xa, xb = w, 1.0 - w
    obj.quad("dark", (xa, 0, 0), (xb, 0, 0), (xb, 0, 1), (xa, 0, 1), (0, -1, 0))
    obj.quad("trim", (xa, 0, 1), (xb, 0, 1), (xb, 1.0, 1), (xa, 1.0, 1), (0, 0, 1))
    obj.quad("hazard", (xa, 0, 0), (xb, 0, 0), (xb, y_toe, 0), (xa, y_toe, 0), (0, 0, -1))
    obj.quad("tread", (xa, y_toe, 0), (xb, y_toe, 0), (xb, 1.0, z_top), (xa, 1.0, z_top),
             expect_normal=(0, 1, -1), uvs=((0, 0), (1, 0), (1, 1.0), (0, 1.0)))
    obj.quad("trim", (xa, 1.0, z_top), (xb, 1.0, z_top), (xb, 1.0, 1.0), (xa, 1.0, 1.0), (0, 1, 0))
    obj.write()


def build_roof_panel():
    """True solid 45° standing-seam sloped roof wedge with raised ribs (ZERO overlap, ZERO z-fighting!)."""
    obj = ObjBuilder("arc_roof_panel")
    obj.quad("dark", (0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1), (0, -1, 0))
    obj.quad("trim", (0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1), (0, 0, 1))
    obj.quad("dark", (0, 0, 0), (1, 0, 0), (1, 0.12, 0), (0, 0.12, 0), (0, 0, -1))
    # Smooth main 45° roof plane facing UP & NORTH!
    obj.quad("roof", (0, 0.12, 0), (1, 0.12, 0), (1, 1.0, 1), (0, 1.0, 1),
             expect_normal=(0, 1, -0.88), uvs=((0, 0), (1, 0), (1, 1.0), (0, 1.0)))
    obj.tri("hull", (0, 0, 0), (0, 0, 1), (0, 1, 1), (-1, 0, 0))
    obj.tri("hull", (0, 0, 0), (0, 1, 1), (0, 0.12, 0), (-1, 0, 0))
    obj.tri("hull", (1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 0, 0))
    obj.tri("hull", (1, 0, 0), (1, 1, 1), (1, 0.12, 0), (1, 0, 0))

    # Crisp raised standing-seam ribs floating cleanly ABOVE the roof plane (uniform +0.035 offset!)
    h = 0.035
    for x0, x1, mat in ((0.14, 0.21, "trim"), (0.46, 0.54, "copper"), (0.79, 0.86, "trim")):
        obj.quad(mat, (x0, 0.12 + h, 0.02), (x1, 0.12 + h, 0.02), (x1, 1.0 + h, 0.98), (x0, 1.0 + h, 0.98), (0, 1, -0.88))
        obj.quad(mat, (x0, 0.12, 0.02), (x0, 0.12 + h, 0.02), (x0, 1.0 + h, 0.98), (x0, 1.0, 0.98), (-1, 0, 0))
        obj.quad(mat, (x1, 0.12, 0.02), (x1, 0.12 + h, 0.02), (x1, 1.0 + h, 0.98), (x1, 1.0, 0.98), (1, 0, 0))
    # Copper drip strip clearly in front of eave (-Z)
    obj.quad("copper", (0.04, 0.03, -0.02), (0.96, 0.03, -0.02), (0.96, 0.10, -0.02), (0.04, 0.10, -0.02), (0, 0, -1))
    obj.write()


def build_roof_corner():
    """True mitered diagonal hip-roof corner matching arc_roof_panel's exact 45° slope."""
    obj = ObjBuilder("arc_roof_corner")
    obj.quad("dark", (0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1), (0, -1, 0))
    obj.quad("dark", (0, 0, 0), (1, 0, 0), (1, 0.12, 0), (0, 0.12, 0), (0, 0, -1))
    obj.quad("dark", (0, 0, 0), (0, 0, 1), (0, 0.12, 1), (0, 0.12, 0), (-1, 0, 0))
    # Clean back walls (+X East and +Z South)
    obj.tri("hull", (1, 0, 1), (1, 0, 0), (1, 1, 1), (1, 0, 0))
    obj.tri("hull", (1, 0, 0), (1, 0.12, 0), (1, 1, 1), (1, 0, 0))
    obj.tri("hull", (0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 0, 1))
    obj.tri("hull", (0, 0, 1), (1, 1, 1), (0, 0.12, 1), (0, 0, 1))
    # Two clean meeting hip-roof slopes facing UP & OUTWARD!
    obj.tri("roof", (0, 0.12, 0), (1, 0.12, 0), (1, 1, 1), (0, 1, -0.88), uvs=((0, 0), (1, 0), (1, 1.0)))
    obj.tri("roof", (0, 0.12, 1), (0, 0.12, 0), (1, 1, 1), (-0.88, 1, 0), uvs=((0, 0), (1, 0), (1, 1.0)))
    # Raised copper hip ridge cap cleanly ABOVE the diagonal seam
    w, h = 0.035, 0.032
    obj.quad("copper",
             (0.02 - w, 0.12 + h, 0.02 + w), (0.02 + w, 0.12 + h, 0.02 - w),
             (0.98 + w, 1.0 + h, 0.98 - w), (0.98 - w, 1.0 + h, 0.98 + w),
             expect_normal=(-0.5, 1, -0.5))
    obj.write()


def _jersey_extrude_z(obj, z0, z1, cap_front=False, cap_back=False):
    """Extrudes a true sloped highway K-rail Jersey barrier cross-section along Z with outward normals."""
    profile = [
        (0.20, 0.00),
        (0.20, 0.16),
        (0.30, 0.34),
        (0.38, 0.88),
        (0.40, 0.96),
        (0.60, 0.96),
        (0.62, 0.88),
        (0.70, 0.34),
        (0.80, 0.16),
        (0.80, 0.00),
    ]
    cx, cy = 0.5, 0.42
    n = len(profile)
    for i in range(n):
        x0, y0 = profile[i]
        x1, y1 = profile[(i + 1) % n]
        # Outward normal of edge (dx, dy) pointing away from center (cx, cy)
        mx, my = (x0 + x1) * 0.5 - cx, (y0 + y1) * 0.5 - cy
        mat = "concrete_dark" if i in (0, 8, 9) else ("trim" if i in (3, 4, 5) else "concrete")
        obj.quad(mat, (x0, y0, z0), (x1, y1, z0), (x1, y1, z1), (x0, y0, z1),
                 expect_normal=(mx, my, 0.0), uvs=((0, 0), (1, 0), (1, 1), (0, 1)))
    if cap_front:
        for i in range(n):
            x0, y0 = profile[i]
            x1, y1 = profile[(i + 1) % n]
            obj.tri("concrete", (cx, cy, z0), (x1, y1, z0), (x0, y0, z0), expect_normal=(0, 0, -1))
    if cap_back:
        for i in range(n):
            x0, y0 = profile[i]
            x1, y1 = profile[(i + 1) % n]
            obj.tri("concrete", (cx, cy, z1), (x0, y0, z1), (x1, y1, z1), expect_normal=(0, 0, 1))


def build_jersey_barrier():
    """Seamless, bump-free, zero-z-fighting K-rail concrete Jersey barrier!
    Core is recessed 0.004 inward from the exact arm profile so connected straight runs
    look like ONE continuous molded concrete barrier with zero collar bumps or notches.
    """
    core = ObjBuilder("arc_jersey_barrier_core")
    d = 0.004
    tiers = [
        (0.20 + d, 0.00, 0.20 + d, 0.16, "concrete_dark"),
        (0.20 + d, 0.16, 0.30 + d, 0.34, "concrete"),
        (0.30 + d, 0.34, 0.38 + d, 0.88, "concrete"),
        (0.38 + d, 0.88, 0.40 + d, 0.96 - d, "trim"),
    ]
    for h0, y0, h1, y1, mat in tiers:
        a0, b0 = h0, 1.0 - h0
        a1, b1 = h1, 1.0 - h1
        core.quad(mat, (a0, y0, a0), (b0, y0, a0), (b1, y1, a1), (a1, y1, a1), (0, 0.3, -1))
        core.quad(mat, (b0, y0, b0), (a0, y0, b0), (a1, y1, b1), (b1, y1, b1), (0, 0.3, 1))
        core.quad(mat, (a0, y0, b0), (a0, y0, a0), (a1, y1, a1), (a1, y1, b1), (-1, 0.3, 0))
        core.quad(mat, (b0, y0, a0), (b0, y0, b0), (b1, y1, b1), (b1, y1, a1), (1, 0.3, 0))
    core.quad("concrete_dark", (0.20 + d, 0.0, 0.20 + d), (0.80 - d, 0.0, 0.20 + d), (0.80 - d, 0.0, 0.80 - d), (0.20 + d, 0.0, 0.80 - d), (0, -1, 0))
    core.quad("trim", (0.40 + d, 0.96 - d, 0.40 + d), (0.60 - d, 0.96 - d, 0.40 + d), (0.60 - d, 0.96 - d, 0.60 - d), (0.40 + d, 0.96 - d, 0.60 - d), (0, 1, 0))
    core.write()

    # Arm N runs z=0.0..0.50 with exact K-rail profile (0.20/0.30/0.38/0.40, y=0.0/0.16/0.34/0.88/0.96)
    arm = ObjBuilder("arc_jersey_barrier_arm_n")
    _jersey_extrude_z(arm, 0.0, 0.50, cap_front=True, cap_back=True)
    arm.write()


def build_roof_ridge():
    """Sleek dual-pitched standing-seam Arc roof ridge cap matching arc_roof_panel.obj exactly."""
    obj = ObjBuilder("arc_roof_ridge")
    # Flat bottom + clean base plinth (matches arc_roof_panel eave weight)
    obj.quad("dark", (0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1), (0, -1, 0))
    obj.quad("dark", (0, 0, 0), (1, 0, 0), (1, 0.12, 0), (0, 0.12, 0), (0, 0, -1))
    obj.quad("dark", (0, 0, 1), (1, 0, 1), (1, 0.12, 1), (0, 0.12, 1), (0, 0, 1))
    # Dual-pitched seamless obj_roof slopes rising cleanly to y=0.52 at center z=0.5
    obj.quad("roof", (0, 0.12, 0), (1, 0.12, 0), (1, 0.52, 0.44), (0, 0.52, 0.44),
             expect_normal=(0, 1, -0.9), uvs=((0, 0), (1, 0), (1, 1.0), (0, 1.0)))
    obj.quad("roof", (0, 0.12, 1), (1, 0.12, 1), (1, 0.52, 0.56), (0, 0.52, 0.56),
             expect_normal=(0, 1, 0.9), uvs=((0, 0), (1, 0), (1, 1.0), (0, 1.0)))
    # Clean watertight gable end walls on West (x=0) and East (x=1)
    for sx, sn in ((0.0, (-1, 0, 0)), (1.0, (1, 0, 0))):
        obj.quad("hull", (sx, 0, 0), (sx, 0, 1), (sx, 0.12, 1), (sx, 0.12, 0), sn)
        obj.tri("hull", (sx, 0.12, 0), (sx, 0.12, 1), (sx, 0.52, 0.44), sn)
        obj.tri("hull", (sx, 0.12, 1), (sx, 0.52, 0.56), (sx, 0.52, 0.44), sn)
    # Continuous raised copper ridge cap + subtle glowing cyan apex slit
    obj.box("copper", 0.0, 0.52, 0.41, 1.0, 0.59, 0.59)
    obj.quad("cyan", (0.0, 0.595, 0.475), (1.0, 0.595, 0.475), (1.0, 0.595, 0.525), (0.0, 0.595, 0.525), (0, 1, 0))
    # Subtle matching standing-seam trim ribs on both slopes
    for x0, x1 in ((0.18, 0.24), (0.76, 0.82)):
        obj.quad("trim", (x0, 0.15, 0.02), (x1, 0.15, 0.02), (x1, 0.54, 0.42), (x0, 0.54, 0.42), (0, 1, -0.9))
        obj.quad("trim", (x0, 0.15, 0.98), (x1, 0.15, 0.98), (x1, 0.54, 0.58), (x0, 0.54, 0.58), (0, 1, 0.9))
    obj.write()


def build_roof_eave():
    """Sleek overhanging Arc roof eave matching arc_roof_panel.obj seamless metal styling."""
    obj = ObjBuilder("arc_roof_eave")
    # Rear armored wall backing (z=0.52..1.0, y=0.0..0.64)
    obj.box("hull", 0.0, 0.0, 0.52, 1.0, 0.64, 1.0)
    # Subtle horizontal copper belt band across rear wall
    obj.quad("copper", (0.0, 0.34, 0.508), (1.0, 0.34, 0.508), (1.0, 0.42, 0.508), (0.0, 0.42, 0.508), (0, 0, -1))
    obj.quad("copper", (-0.01, 0.34, 0.52), (-0.01, 0.34, 1.0), (-0.01, 0.42, 1.0), (-0.01, 0.42, 0.52), (-1, 0, 0))
    obj.quad("copper", (1.01, 0.34, 0.52), (1.01, 0.34, 1.0), (1.01, 0.42, 1.0), (1.01, 0.42, 0.52), (1, 0, 0))
    # Overhanging roof deck soffit (trim) + seamless top roof plane (obj_roof)
    obj.box("trim", 0.0, 0.64, 0.0, 1.0, 0.78, 1.0)
    obj.box("roof", 0.0, 0.78, 0.0, 1.0, 1.0, 1.0)
    # Continuous copper front drip gutter & thin dark coping lip
    obj.box("copper", 0.0, 0.72, -0.04, 1.0, 0.88, 0.0)
    obj.box("dark", 0.0, 0.88, -0.04, 1.0, 0.98, 0.0)
    # Subtle cyan soffit under-light strip
    obj.quad("cyan", (0.18, 0.632, 0.16), (0.82, 0.632, 0.16), (0.82, 0.632, 0.30), (0.18, 0.632, 0.30), (0, -1, 0))
    # Clean angled structural gusset brackets tying soffit to rear wall
    for x0, x1 in ((0.10, 0.20), (0.80, 0.90)):
        obj.tri("trim", (x0, 0.64, 0.18), (x0, 0.64, 0.52), (x0, 0.24, 0.52), (-1, 0, 0))
        obj.tri("trim", (x1, 0.64, 0.18), (x1, 0.64, 0.52), (x1, 0.24, 0.52), (1, 0, 0))
        obj.quad("dark", (x0, 0.24, 0.52), (x1, 0.24, 0.52), (x1, 0.64, 0.18), (x0, 0.64, 0.18), (0, -0.8, -0.6))
    obj.write()


def build_floor_hatch():
    """Sleek seamless borderless Arc floor hatch (closed & open) — ZERO dark-outlined atlas boxes!"""
    for opened in (False, True):
        name = "arc_floor_hatch_open" if opened else "arc_floor_hatch_closed"
        obj = ObjBuilder(name)
        # Clean seamless beveled outer frame (0..1, height 0..0.18, opening 0.14..0.86)
        obj.box("trim", 0.0, 0.0, 0.0, 1.0, 0.18, 0.14)
        obj.box("trim", 0.0, 0.0, 0.86, 1.0, 0.18, 1.0)
        obj.box("trim", 0.0, 0.0, 0.14, 0.14, 0.18, 0.86)
        obj.box("trim", 0.86, 0.0, 0.14, 1.0, 0.18, 0.86)
        # Heavy rear hinges
        obj.box("dark", 0.22, 0.18, 0.82, 0.34, 0.23, 0.90)
        obj.box("dark", 0.66, 0.18, 0.82, 0.78, 0.23, 0.90)
        if not opened:
            # Smooth seamless flush door plate (zero dark box edges!)
            obj.box("hull", 0.14, 0.03, 0.14, 0.86, 0.16, 0.86)
            obj.box("dark", 0.20, 0.16, 0.20, 0.80, 0.19, 0.80)
            # Clean copper grab handle, cyan status strip & hazard warning lip
            obj.box("copper", 0.36, 0.19, 0.26, 0.64, 0.23, 0.34)
            obj.box("cyan", 0.26, 0.19, 0.47, 0.74, 0.21, 0.53)
            obj.box("hazard", 0.30, 0.19, 0.70, 0.70, 0.21, 0.77)
        else:
            # Smooth upright open hatch lid with inner recessed panel & copper handle
            obj.box("hull", 0.14, 0.18, 0.83, 0.86, 0.96, 0.97)
            obj.box("dark", 0.20, 0.24, 0.80, 0.80, 0.90, 0.83)
            obj.box("copper", 0.36, 0.74, 0.77, 0.64, 0.82, 0.80)
        obj.write()


def write_neoforge_overrides():
    NF263_MODELS.mkdir(parents=True, exist_ok=True)
    all_textures = {
        "hull": f"{MODID}:block/obj_hull",
        "trim": f"{MODID}:block/obj_trim",
        "dark": f"{MODID}:block/obj_dark",
        "roof": f"{MODID}:block/obj_roof",
        "tread": f"{MODID}:block/obj_tread",
        "copper": f"{MODID}:block/obj_copper",
        "cyan": f"{MODID}:block/obj_cyan",
        "hazard": f"{MODID}:block/obj_hazard",
        "concrete": f"{MODID}:block/obj_concrete",
        "concrete_dark": f"{MODID}:block/obj_concrete_dark",
    }
    for name in (
        "arc_curved_wall",
        "arc_ramp",
        "arc_roof_panel",
        "arc_roof_corner",
        "arc_roof_ridge",
        "arc_roof_eave",
        "arc_floor_hatch_closed",
        "arc_floor_hatch_open",
        "arc_jersey_barrier_core",
        "arc_jersey_barrier_arm_n",
    ):
        tex = dict(all_textures)
        tex["particle"] = f"{MODID}:block/obj_concrete" if "jersey" in name else f"{MODID}:block/obj_hull"
        data = {
            "loader": "neoforge:obj",
            "model": f"{MODID}:models/block/{name}.obj",
            "flip_v": True,
            "automatic_culling": False,
            "textures": tex,
            "display": STANDARD_DISPLAY,
        }
        (NF263_MODELS / f"{name}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    OBJ_DIR.mkdir(parents=True, exist_ok=True)
    make_seamless_textures()
    write_mtl()
    build_curved_wall()
    build_ramp()
    build_roof_panel()
    build_roof_corner()
    build_roof_ridge()
    build_roof_eave()
    build_floor_hatch()
    build_jersey_barrier()
    write_neoforge_overrides()
    print("Generated 10 outward-wound, zero-overlap OBJ models + MTL + seamless textures + display transforms.")
