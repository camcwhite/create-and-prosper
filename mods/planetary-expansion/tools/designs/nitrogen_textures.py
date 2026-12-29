"""Liquid nitrogen textures (fork): 16x16 still and flowing fluid, and the bucket.

Usage: python3 -I tools/designs/nitrogen_textures.py <vanilla_folder>   (writes tools/designs/nitrogen)
"""
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import amber_textures as AT  # noqa: E402

T = 16
OUT = os.path.join(HERE, "nitrogen")


def still(rng):
    """Very pale blue, with a few white wisps of vapour."""
    img = AT.posterize(AT.pnoise(rng), AT.ramp((132, 184, 214), (206, 234, 246), 6), rng, 0.05)
    px = img.load()
    for _ in range(5):
        x, y = rng.randrange(T), rng.randrange(T)
        px[x, y] = AT.rgba((240, 250, 255))
        px[(x + 1) % T, y] = AT.rgba((224, 242, 250))
    return img


def flow(rng):
    img = still(rng)
    px = img.load()
    for x in range(0, T, 3):
        for y in range(T):
            if (y + x) % 5 < 2:
                r, g, b, _ = px[x, y]
                px[x, y] = AT.rgba(AT.shade((r, g, b), 0.88))
    return img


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
