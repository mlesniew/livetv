#!/usr/bin/env python3
"""Draws the app icon and banner into res/drawable-xhdpi/. Needs Pillow."""
import pathlib

from PIL import Image, ImageChops, ImageDraw

RES = pathlib.Path(__file__).resolve().parents[2] / "res" / "drawable-xhdpi"
PURPLE = (94, 53, 177)
SHADOW = (77, 43, 145)
WHITE = (248, 248, 248)
K = 4  # supersampling


def tv(draw, x, y, s, fill, screen):
    """Draws the TV, designed on a 512x512 grid, at (x, y) with scale s."""
    def p(a, b):
        return (x + a * s, y + b * s)

    for end_x, end_y in ((188, 92), (324, 92)):
        draw.line([p(256, 172), p(end_x, end_y)], fill=fill, width=int(18 * s))
        draw.ellipse([p(end_x - 15, end_y - 15), p(end_x + 15, end_y + 15)], fill=fill)
    draw.rounded_rectangle([p(92, 156), p(420, 408)], radius=52 * s, fill=fill)
    draw.polygon([p(218, 222), p(218, 342), p(322, 282)], fill=screen)


def art(width, height, x, y, s):
    """Returns the TV with its long shadow, supersampled K times."""
    size = (width * K, height * K)
    shadow = Image.new("L", size, 0)
    tv(ImageDraw.Draw(shadow), x * K, y * K, s * K, 255, 255)
    step = 1
    while step < max(size):
        moved = Image.new("L", size, 0)
        moved.paste(shadow, (step, step))
        shadow = ImageChops.lighter(shadow, moved)
        step *= 2
    image = Image.new("RGB", size, PURPLE)
    image.paste(SHADOW, (0, 0), shadow)
    tv(ImageDraw.Draw(image), x * K, y * K, s * K, WHITE, PURPLE)
    return image


def icon():
    image = art(512, 512, 0, 0, 1).convert("RGBA")
    corners = Image.new("L", image.size, 0)
    ImageDraw.Draw(corners).rounded_rectangle(
        [0, 0, image.width - 1, image.height - 1], radius=40 * K, fill=255)
    image.putalpha(corners)
    return image.resize((96, 96), Image.LANCZOS)


def banner():
    image = art(320, 180, 2, -2, 0.355)
    draw = ImageDraw.Draw(image)
    for stroke in (((188, 66), (238, 66)), ((213, 66), (213, 118)),
                   ((246, 64), (268, 117), (290, 64))):
        draw.line([(a * K, b * K) for a, b in stroke], fill=WHITE, width=6 * K, joint="curve")
    return image.resize((320, 180), Image.LANCZOS)


if __name__ == "__main__":
    small = icon()
    small.save(RES / "ic_tv_app.png", optimize=True)
    small.save(RES / "ic_tv_app_96x96.png", optimize=True)
    banner().save(RES / "live_tv_banner.png", optimize=True)
