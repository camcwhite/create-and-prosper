"""Liquid nitrogen textures (fork): animated still and flowing fluid (frames stacked vertically), and the bucket.
still() and flow() also draw Titan's methane (titan_textures.py), with its own colours.

Usage: python3 -I tools/designs/nitrogen_textures.py <vanilla_folder>   (writes tools/designs/nitrogen)
"""
import math
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import amber_textures as AT  # noqa: E402

T = 16
OUT = os.path.join(HERE, "nitrogen")


STILL_FRAMES = 32
FLOW_FRAMES = 16
RAMP = AT.ramp((132, 184, 214), (206, 234, 246), 6)
BUBBLE, BUBBLE_RIM = (246, 252, 255), (222, 241, 250)


def waves(rng, count, max_k, turns):
    """Random waves that tile over 16 px and repeat after one animation loop: (kx, ky, turns per loop, phase, weight)."""
    out = []
    while len(out) < count:
        kx, ky = rng.randint(-max_k, max_k), rng.randint(-max_k, max_k)
        if kx or ky:
            out.append((kx, ky, rng.choice(turns), rng.random() * math.tau, 1 / math.hypot(kx, ky)))
    return out


def level(ws, x, y, t):
    """Height of the waves, 0..1; t is the position in the loop, 0..1."""
    v = sum(w * math.sin(math.tau * ((kx * x + ky * y) / T + n * t) + ph) for kx, ky, n, ph, w in ws)
    return max(0.0, min(1.0, 0.5 + 0.8 * v / sum(w for *_, w in ws)))


def colour(ramp, v):
    return AT.rgba(ramp[min(len(ramp) - 1, int(v * len(ramp)))])


def still(rng, ramp=RAMP, bright=BUBBLE, dim=BUBBLE_RIM, boils=True):
    """A slow ripple, with small bubbles that rise, open into a ring and burst, or only glints if it doesn't boil."""
    ws = waves(rng, 9, 3, (-1, 1))
    bubbles = [(rng.randrange(T), rng.randrange(T), i * STILL_FRAMES // 9) for i in range(9)]
    sheet = Image.new("RGBA", (T, T * STILL_FRAMES))
    px = sheet.load()
    ring = ((1, 0), (-1, 0), (0, 1), (0, -1))
    for f in range(STILL_FRAMES):
        for y in range(T):
            for x in range(T):
                px[x, f * T + y] = colour(ramp, level(ws, x, y, f / STILL_FRAMES))
        for bx, by, start in bubbles:
            age = (f - start) % STILL_FRAMES
            if age < 4:
                px[bx, f * T + by] = AT.rgba(bright if age >= 2 else dim)
            elif boils and age < 7:
                for dx, dy in ring:
                    px[(bx + dx) % T, f * T + (by + dy) % T] = AT.rgba(bright if age < 6 else dim)
    return sheet


def flow(rng, ramp=RAMP, bright=BUBBLE, dim=BUBBLE_RIM):
    """Streaks running down. Minecraft shows one 16 px quarter of this 32 px texture on each side face, so it tiles over 16."""
    ws = [(rng.choice((-3, -2, 2, 3)), rng.choice((-1, 1)), 0, rng.random() * math.tau, 1.0) for _ in range(5)]
    foam = [(rng.randrange(T), rng.randrange(T), rng.randint(2, 4)) for _ in range(6)]
    sheet = Image.new("RGBA", (2 * T, 2 * T * FLOW_FRAMES))
    px = sheet.load()
    for f in range(FLOW_FRAMES):
        tile = [[colour(ramp, level(ws, x, y - f, 0)) for x in range(T)] for y in range(T)]
        for x, y, length in foam:  # falls twice as fast as the rest
            for k in range(length):
                tile[(y + k + 2 * f) % T][x] = AT.rgba(bright if k == length - 1 else dim)
        for y in range(2 * T):
            for x in range(2 * T):
                px[x, f * 2 * T + y] = tile[y % T][x % T]
    return sheet


def bucket(vanilla):
    """Minecraft's water bucket with the water recoloured."""
    img = Image.open(os.path.join(vanilla, "assets/minecraft/textures/item/water_bucket.png")).convert("RGBA")
    px = img.load()
    ramp = AT.ramp((128, 180, 212), (226, 244, 252), 5)
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a and b > r + 40 and b > g - 10:
                px[x, y] = AT.rgba(ramp[max(0, min(4, int((r + g + b) / 3 / 255 * 6)))])
    return img


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    still(random.Random(7714)).save(os.path.join(OUT, "liquid_nitrogen_still.png"))
    flow(random.Random(7715)).save(os.path.join(OUT, "liquid_nitrogen_flow.png"))
    bucket(sys.argv[1]).save(os.path.join(OUT, "liquid_nitrogen_bucket.png"))
