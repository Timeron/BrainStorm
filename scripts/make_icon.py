"""Generates the BrainStorm application icon (space-themed mind map).

Outputs:
  appupdater/brainstorm.ico  – multi-size Windows icon (16…256 px), used for the .exe
  appupdater/brainstorm.png  – 512 px preview
  appupdater/icon.png        – 256 px icon shown by AppUpdater
  src/main/resources/com/timeron/brainstorm/icon.png – 256 px window/taskbar icon

Usage:  python scripts/make_icon.py
"""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
S = 1024  # drawing resolution (downsampled later for smooth edges)

BRANCHES = ["#00d1ff", "#ff5ca8", "#ffc857", "#3ddc97", "#7c5cff"]


def hex_rgb(h, a=255):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def rounded_mask(size, radius):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size - 1, size - 1), radius=radius, fill=255)
    return m


def background():
    bg = Image.new("RGBA", (S, S))
    px = bg.load()
    cx, cy = S * 0.42, S * 0.38
    inner, outer = hex_rgb("#2a1f7a"), hex_rgb("#050816")
    for y in range(S):
        for x in range(S):
            d = min(1.0, math.hypot(x - cx, y - cy) / (S * 0.85))
            t = d ** 0.9
            px[x, y] = tuple(int(inner[i] * (1 - t) + outer[i] * t) for i in range(3)) + (255,)
    # nebula blobs
    neb = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    nd = ImageDraw.Draw(neb)
    nd.ellipse((S * 0.55, S * 0.55, S * 1.15, S * 1.1), fill=hex_rgb("#00d1ff", 60))
    nd.ellipse((-S * 0.15, S * 0.62, S * 0.45, S * 1.15), fill=hex_rgb("#ff5ca8", 45))
    neb = neb.filter(ImageFilter.GaussianBlur(S * 0.09))
    bg = Image.alpha_composite(bg, neb)
    # stars
    rnd = random.Random(7)
    sd = ImageDraw.Draw(bg)
    for _ in range(140):
        x, y = rnd.uniform(0, S), rnd.uniform(0, S)
        r = rnd.choice([1.5, 2, 2.5, 3, 4])
        sd.ellipse((x - r, y - r, x + r, y + r), fill=(255, 255, 255, rnd.randint(90, 230)))
    return bg


def bezier(p0, p1, p2, p3, n=80):
    pts = []
    for i in range(n + 1):
        t = i / n
        a, b, c, d = (1 - t) ** 3, 3 * (1 - t) ** 2 * t, 3 * (1 - t) * t ** 2, t ** 3
        pts.append((a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0], a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1]))
    return pts


def mind_map():
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    c = (S * 0.5, S * 0.52)
    nodes = [  # end point, branch colour, node radius
        ((S * 0.84, S * 0.24), BRANCHES[0], 62),
        ((S * 0.86, S * 0.66), BRANCHES[1], 54),
        ((S * 0.20, S * 0.24), BRANCHES[2], 56),
        ((S * 0.17, S * 0.72), BRANCHES[3], 60),
        ((S * 0.52, S * 0.88), BRANCHES[4], 44),
    ]
    for (end, col, r) in nodes:
        mx = (c[0] + end[0]) / 2
        pts = bezier(c, (mx, c[1]), (mx, end[1]), end, n=400)
        for (x, y) in pts:  # stamped discs give a smooth, stripe-free thick curve
            d.ellipse((x - 15, y - 15, x + 15, y + 15), fill=hex_rgb(col))
    glow = layer.filter(ImageFilter.GaussianBlur(18))
    out = Image.alpha_composite(glow, layer)
    d = ImageDraw.Draw(out)
    shine = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shine)
    for (end, col, r) in nodes:
        x, y = end
        d.ellipse((x - r - 10, y - r - 10, x + r + 10, y + r + 10), fill=hex_rgb("#0b1024"))
        d.ellipse((x - r, y - r, x + r, y + r), fill=hex_rgb(col))
        sd.ellipse((x - r * 0.55, y - r * 0.62, x - r * 0.05, y - r * 0.22), fill=(255, 255, 255, 120))
    return Image.alpha_composite(out, shine.filter(ImageFilter.GaussianBlur(4)))


def central_node():
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy, R = S * 0.5, S * 0.52, S * 0.17
    halo = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(halo).ellipse((cx - R * 1.5, cy - R * 1.5, cx + R * 1.5, cy + R * 1.5), fill=hex_rgb("#8f6bff", 200))
    halo = halo.filter(ImageFilter.GaussianBlur(S * 0.05))
    layer = Image.alpha_composite(layer, halo)
    d = ImageDraw.Draw(layer)
    steps = 60
    a, b = hex_rgb("#9a7bff"), hex_rgb("#2f6bff")
    for i in range(steps):  # diagonal-ish gradient disc
        t = i / (steps - 1)
        r = R * (1 - t * 0.98)
        col = tuple(int(a[k] * (1 - t) + b[k] * t) for k in range(3)) + (255,)
        off = R * 0.25 * t
        d.ellipse((cx - r + off, cy - r + off, cx + r + off, cy + r + off), fill=col)
    d.ellipse((cx - R, cy - R, cx + R, cy + R), outline=hex_rgb("#e0d6ff"), width=12)
    # lightning spark = "brain storm"
    bolt = [(cx + R * 0.10, cy - R * 0.62), (cx - R * 0.32, cy + R * 0.08), (cx - R * 0.02, cy + R * 0.08),
            (cx - R * 0.14, cy + R * 0.64), (cx + R * 0.34, cy - R * 0.12), (cx + R * 0.04, cy - R * 0.12)]
    d.polygon(bolt, fill=hex_rgb("#ffd166"))
    return layer


def main():
    img = background()
    img = Image.alpha_composite(img, mind_map())
    img = Image.alpha_composite(img, central_node())
    mask = rounded_mask(S, int(S * 0.22))
    final = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    final.paste(img, (0, 0), mask)

    out_dir = ROOT / "appupdater"
    out_dir.mkdir(exist_ok=True)
    final.resize((512, 512), Image.LANCZOS).save(out_dir / "brainstorm.png")
    # AppUpdater list icon: 256x256 PNG with transparent corners (appupdater.properties: icon=appupdater/icon.png)
    final.resize((256, 256), Image.LANCZOS).save(out_dir / "icon.png")
    sizes = [(16, 16), (20, 20), (24, 24), (32, 32), (40, 40), (48, 48), (64, 64), (128, 128), (256, 256)]
    final.resize((256, 256), Image.LANCZOS).save(out_dir / "brainstorm.ico", sizes=sizes)
    res = ROOT / "src" / "main" / "resources" / "com" / "timeron" / "brainstorm"
    final.resize((256, 256), Image.LANCZOS).save(res / "icon.png")
    print("Icon written to", out_dir)


if __name__ == "__main__":
    main()
