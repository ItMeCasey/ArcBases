import json
from pathlib import Path

root = Path(__file__).resolve().parents[1] / "common" / "src" / "main" / "resources" / "assets" / "arcbases"
models_dir = root / "models" / "block"
bs_dir = root / "blockstates"


def cube_model(name, x1, y1, z1, x2, y2, z2, tex="arcbases:block/obj_trim"):
    dx, dy, dz = max(1, round(x2 - x1)), max(1, round(y2 - y1)), max(1, round(z2 - z1))
    model = {
        "textures": {"frame": tex, "particle": tex},
        "elements": [{
            "from": [x1, y1, z1],
            "to": [x2, y2, z2],
            "faces": {
                "north": {"uv": [0, 0, dx, dy], "texture": "#frame"},
                "south": {"uv": [0, 0, dx, dy], "texture": "#frame"},
                "west":  {"uv": [0, 0, dz, dy], "texture": "#frame"},
                "east":  {"uv": [0, 0, dz, dy], "texture": "#frame"},
                "up":    {"uv": [0, 0, dx, dz], "texture": "#frame"},
                "down":  {"uv": [0, 0, dx, dz], "texture": "#frame"},
            }
        }]
    }
    (models_dir / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")


T = 1.5
edges = [
    # 4 X-axis rails (full 0..16)
    ("arc_ff_edge_un", 0, 16 - T, 0,    16, 16, T,    {"up": "false", "north": "false"}),
    ("arc_ff_edge_us", 0, 16 - T, 16 - T, 16, 16, 16, {"up": "false", "south": "false"}),
    ("arc_ff_edge_dn", 0, 0,      0,    16, T,  T,    {"down": "false", "north": "false"}),
    ("arc_ff_edge_ds", 0, 0,      16 - T, 16, T,  16, {"down": "false", "south": "false"}),
    # 4 Z-axis rails (0.01 inset on Y so corners never z-fight X-rails)
    ("arc_ff_edge_uw", 0,      16 - T - 0.01, 0, T,  16 - 0.01, 16, {"up": "false", "west": "false"}),
    ("arc_ff_edge_ue", 16 - T, 16 - T - 0.01, 0, 16, 16 - 0.01, 16, {"up": "false", "east": "false"}),
    ("arc_ff_edge_dw", 0,      0.01,          0, T,  T + 0.01,  16, {"down": "false", "west": "false"}),
    ("arc_ff_edge_de", 16 - T, 0.01,          0, 16, T + 0.01,  16, {"down": "false", "east": "false"}),
    # 4 Y-axis vertical corner jambs (0.02 inset on X/Z so corners never z-fight)
    ("arc_ff_edge_nw", 0.02,          0, 0.02,          T + 0.02,  16, T + 0.02,  {"north": "false", "west": "false"}),
    ("arc_ff_edge_ne", 16 - T - 0.02, 0, 0.02,          16 - 0.02, 16, T + 0.02,  {"north": "false", "east": "false"}),
    ("arc_ff_edge_sw", 0.02,          0, 16 - T - 0.02, T + 0.02,  16, 16 - 0.02, {"south": "false", "west": "false"}),
    ("arc_ff_edge_se", 16 - T - 0.02, 0, 16 - T - 0.02, 16 - 0.02, 16, 16 - 0.02, {"south": "false", "east": "false"}),
]

mp = []
for name, x1, y1, z1, x2, y2, z2, when in edges:
    cube_model(name, x1, y1, z1, x2, y2, z2)
    mp.append({"when": when, "apply": {"model": f"arcbases:block/{name}"}})

(bs_dir / "arc_ribbon_glass.json").write_text(json.dumps({"multipart": mp}, indent=2) + "\n", encoding="utf-8")

# Standalone full 16x16x2 frame rails for arc_ribbon_pane (NO IronBarsBlock, NO center post fallback!)
# X-axis wall (runs E-W along X, centered at z=7..9, thickness 2px)
cube_model("arc_ff_pane_top_x",   0,    14.5, 7.0, 16,   16,   9.0)
cube_model("arc_ff_pane_bot_x",   0,    0,    7.0, 16,   1.5,  9.0)
cube_model("arc_ff_pane_left_x",  0,    0.01, 7.01, 1.5, 15.99, 8.99)
cube_model("arc_ff_pane_right_x", 14.5, 0.01, 7.01, 16,  15.99, 8.99)
# Z-axis wall (runs N-S along Z, centered at x=7..9, thickness 2px)
cube_model("arc_ff_pane_top_z",   7.0,  14.5, 0,    9.0,  16,   16)
cube_model("arc_ff_pane_bot_z",   7.0,  0,    0,    9.0,  1.5,  16)
cube_model("arc_ff_pane_left_z",  7.01, 0.01, 0,    8.99, 15.99, 1.5)
cube_model("arc_ff_pane_right_z", 7.01, 0.01, 14.5, 8.99, 15.99, 16)

# Y-axis horizontal skylight (centered at y=7..9, thickness 2px)
cube_model("arc_ff_pane_n_y", 0,    7.0,  0,    16,   9.0,  1.5)
cube_model("arc_ff_pane_s_y", 0,    7.0,  14.5, 16,   9.0,  16)
cube_model("arc_ff_pane_w_y", 0,    7.01, 0.01, 1.5,  8.99, 15.99)
cube_model("arc_ff_pane_e_y", 14.5, 7.01, 0.01, 16,   8.99, 15.99)

pane_mp = [
    # X-axis (E-W) outer frame edges — rendered strictly on exposed outer borders!
    {"when": {"axis": "x", "up": "false"},    "apply": {"model": "arcbases:block/arc_ff_pane_top_x"}},
    {"when": {"axis": "x", "down": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_bot_x"}},
    {"when": {"axis": "x", "west": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_left_x"}},
    {"when": {"axis": "x", "east": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_right_x"}},
    # Z-axis (N-S) outer frame edges — rendered strictly on exposed outer borders!
    {"when": {"axis": "z", "up": "false"},    "apply": {"model": "arcbases:block/arc_ff_pane_top_z"}},
    {"when": {"axis": "z", "down": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_bot_z"}},
    {"when": {"axis": "z", "west": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_left_z"}},
    {"when": {"axis": "z", "east": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_right_z"}},
    # Y-axis (horizontal skylight) outer frame edges!
    {"when": {"axis": "y", "up": "false"},    "apply": {"model": "arcbases:block/arc_ff_pane_n_y"}},
    {"when": {"axis": "y", "down": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_s_y"}},
    {"when": {"axis": "y", "west": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_w_y"}},
    {"when": {"axis": "y", "east": "false"},  "apply": {"model": "arcbases:block/arc_ff_pane_e_y"}},
]
(bs_dir / "arc_ribbon_pane.json").write_text(json.dumps({"multipart": pane_mp}, indent=2) + "\n", encoding="utf-8")
print(f"Generated {len(edges)} glass edge models + 12 full 16x16x2 pane frame models (X/Z/Y) + both multipart blockstates!")
