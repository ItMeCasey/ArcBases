"""Generates 3 pixel-art 32x32 icon options + all export sizes for Arc Bases in the ItMeCasey studio frame."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / "icon"
OUT.mkdir(parents=True, exist_ok=True)

BG = (15, 14, 26, 255)
FRAME = (24, 22, 38, 255)
TOP_BEVEL = (58, 54, 88, 255)
BOT_BEVEL = (46, 42, 70, 255)
METAL = (62, 66, 76, 255)
TRIM = (104, 109, 122, 255)
DARK = (32, 34, 44, 255)
COPPER = (200, 108, 64, 255)
HAZARD = (232, 184, 56, 255)
CYAN = (46, 196, 214, 255)
CYAN_HI = (180, 246, 255, 255)
SANDBAG = (178, 152, 112, 255)


def base_frame():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 0, 29, 31], fill=FRAME)
    d.rectangle([0, 2, 31, 29], fill=FRAME)
    d.rectangle([1, 1, 30, 30], fill=FRAME)
    d.line([(2, 0), (29, 0)], fill=TOP_BEVEL)
    d.line([(0, 2), (0, 29)], fill=TOP_BEVEL)
    d.line([(2, 31), (29, 31)], fill=BOT_BEVEL)
    d.line([(31, 2), (31, 29)], fill=BOT_BEVEL)
    d.rectangle([3, 3, 28, 28], fill=BG)
    return img, d


def option_1_fortress():
    """Iconic Arc Bases silhouette: armored base tower with sloped copper roof & glowing cyan ribbon window."""
    img, d = base_frame()
    # Base plinth
    d.rectangle([5, 23, 26, 26], fill=DARK)
    d.rectangle([6, 13, 25, 23], fill=METAL)
    # Rounded corner trims
    d.rectangle([6, 13, 7, 23], fill=TRIM)
    d.rectangle([24, 13, 25, 23], fill=TRIM)
    # Sloped copper-edged Arc roof
    d.rectangle([5, 11, 26, 13], fill=TRIM)
    d.rectangle([7, 9, 24, 11], fill=METAL)
    d.rectangle([9, 7, 22, 9], fill=COPPER)
    d.rectangle([12, 6, 19, 7], fill=CYAN_HI)
    # Glowing cyan bulkhead doorway
    d.rectangle([13, 18, 18, 23], fill=DARK)
    d.rectangle([14, 19, 17, 23], fill=METAL)
    d.rectangle([14, 17, 17, 18], fill=CYAN_HI)
    # Side glowing ribbon windows
    d.rectangle([8, 15, 11, 17], fill=CYAN)
    d.rectangle([20, 15, 23, 17], fill=CYAN)
    d.point([(9, 16), (21, 16)], fill=CYAN_HI)
    # Copper waist seam
    d.rectangle([6, 21, 12, 21], fill=COPPER)
    d.rectangle([19, 21, 25, 21], fill=COPPER)
    return img


def option_2_hull_cube():
    """Rounded isometric Arc Hull block with copper seam and glowing cyan accent bar."""
    img, d = base_frame()
    # Stepped rounded cube
    d.rectangle([8, 7, 23, 24], fill=TRIM)
    d.rectangle([7, 8, 24, 23], fill=TRIM)
    d.rectangle([9, 9, 22, 22], fill=METAL)
    d.rectangle([10, 10, 21, 15], fill=(74, 79, 92, 255))
    # Copper belt
    d.rectangle([8, 15, 23, 17], fill=COPPER)
    # Glowing cyan bar
    d.rectangle([11, 12, 20, 13], fill=CYAN)
    d.rectangle([12, 12, 19, 12], fill=CYAN_HI)
    d.rectangle([11, 19, 20, 20], fill=CYAN)
    # Corner rivets
    for x, y in ((10, 10), (21, 10), (10, 21), (21, 21)):
        d.point([(x, y)], fill=DARK)
    return img


def option_3_door_and_glass():
    """Sliding Arc bulkhead door framed between waving cyan ribbon glass panes."""
    img, d = base_frame()
    # Glass side panels
    d.rectangle([5, 8, 10, 24], fill=(42, 108, 136, 255))
    d.rectangle([21, 8, 26, 24], fill=(42, 108, 136, 255))
    for y, xoff in ((11, 0), (16, 1), (20, 0)):
        d.line([(6, y), (9, y + xoff)], fill=CYAN_HI)
        d.line([(22, y + xoff), (25, y)], fill=CYAN_HI)
    # Heavy bulkhead frame
    d.rectangle([10, 6, 21, 26], fill=TRIM)
    d.rectangle([11, 8, 20, 25], fill=DARK)
    d.rectangle([12, 9, 15, 24], fill=METAL)
    d.rectangle([16, 9, 19, 24], fill=METAL)
    d.rectangle([12, 6, 19, 7], fill=CYAN_HI)
    d.rectangle([10, 15, 11, 18], fill=COPPER)
    d.rectangle([20, 15, 21, 18], fill=COPPER)
    d.rectangle([12, 24, 19, 25], fill=HAZARD)
    return img


def main():
    opts = {
        "option_1": option_1_fortress(),
        "option_2": option_2_hull_cube(),
        "option_3": option_3_door_and_glass(),
    }
    for name, img in opts.items():
        img.resize((256, 256), Image.NEAREST).save(OUT / f"{name}.png")

    primary = opts["option_1"]
    for size in (32, 128, 256, 512, 1024):
        primary.resize((size, size), Image.NEAREST).save(OUT / f"icon_{size}.png")
    primary.save(OUT / "icon.png")

    # Also save mod jar icon.png (128x128)
    primary.resize((128, 128), Image.NEAREST).save(
        Path(__file__).resolve().parent.parent.parent / "common/src/main/resources/icon.png"
    )

    svg_lines = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges">']
    px = primary.load()
    for y in range(32):
        for x in range(32):
            r, g, b, a = px[x, y]
            if a > 0:
                svg_lines.append(f'<rect x="{x}" y="{y}" width="1" height="1" fill="#{r:02x}{g:02x}{b:02x}"/>')
    svg_lines.append("</svg>")
    (OUT / "icon.svg").write_text("\n".join(svg_lines) + "\n", encoding="utf-8")
    print(f"Generated 3 icon options and all sizes in {OUT}")


if __name__ == "__main__":
    main()
