"""Generates every PNG used by the mod. Run: python3 tools/make_textures.py"""
import random, os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'chargeloader', 'textures')
random.seed(11)

STEEL = (96, 103, 114); STEEL_D = (58, 63, 72); STEEL_L = (138, 146, 158)
BRASS = (196, 150, 60); BRASS_L = (236, 200, 108); BRASS_D = (128, 90, 34)
HOLE = (34, 30, 28)
HAZ_Y = (232, 190, 40); HAZ_K = (36, 34, 32)

def n(c, a=5):
    return tuple(max(0, min(255, v + random.randint(-a, a))) for v in c)

def fill(img, box, col, noise=5):
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            img.putpixel((x, y), n(col, noise) + (255,))

def bevel(img, box, light, dark):
    x0, y0, x1, y1 = box
    for x in range(x0, x1):
        img.putpixel((x, y0), light + (255,)); img.putpixel((x, y1 - 1), dark + (255,))
    for y in range(y0, y1):
        img.putpixel((x0, y), light + (255,)); img.putpixel((x1 - 1, y), dark + (255,))

def rivet(img, x, y, col=BRASS_L, shade=BRASS_D):
    img.putpixel((x, y), col + (255,))
    if x + 1 < img.width: img.putpixel((x + 1, y), shade + (255,))
    if y + 1 < img.height: img.putpixel((x, y + 1), shade + (255,))

# ------------------------------------------------------------------ loader block
def side():
    im = Image.new('RGBA', (16, 16)); fill(im, (0, 0, 16, 16), STEEL)
    bevel(im, (0, 0, 16, 16), STEEL_D, STEEL_D)
    bevel(im, (1, 1, 15, 15), STEEL_L, STEEL_D)
    for p in ((2, 2), (12, 2), (2, 12), (12, 12)): rivet(im, *p)
    fill(im, (6, 6, 10, 12), BRASS, 4)
    for x in range(6, 10): im.putpixel((x, 6), BRASS_L + (255,))
    for y in range(6, 12): im.putpixel((9, y), BRASS_D + (255,))
    fill(im, (7, 4, 9, 6), BRASS_D, 3)
    im.putpixel((7, 4), BRASS + (255,))
    fill(im, (5, 12, 11, 13), BRASS_D, 3)
    return im

def end():
    im = Image.new('RGBA', (16, 16)); fill(im, (0, 0, 16, 16), BRASS)
    bevel(im, (0, 0, 16, 16), BRASS_D, BRASS_D)
    bevel(im, (1, 1, 15, 15), BRASS_L, BRASS_D)
    for p in ((2, 2), (12, 2), (2, 12), (12, 12)): rivet(im, *p, col=STEEL_L, shade=STEEL_D)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= 3.3: im.putpixel((x, y), HOLE + (255,))
            elif d <= 4.6: im.putpixel((x, y), (BRASS_D if (x + y) % 2 else BRASS_L) + (255,))
    return im

def band():
    im = Image.new('RGBA', (16, 16)); fill(im, (0, 0, 16, 16), BRASS, 4)
    for x in range(16):
        im.putpixel((x, 0), BRASS_L + (255,)); im.putpixel((x, 1), BRASS_D + (255,))
    for p in ((1, 7), (7, 7), (13, 7), (4, 12), (10, 12)): rivet(im, *p)
    return im

def shaft():
    im = Image.new('RGBA', (16, 16))
    for x in range(16):
        base = (118, 104, 88) if x % 4 in (0, 1) else (104, 92, 78)
        if x % 5 == 3: base = (88, 78, 66)
        for y in range(16): im.putpixel((x, y), n(base, 4) + (255,))
    return im

# ------------------------------------------------------------------ rack block
def rack_side():
    im = Image.new('RGBA', (16, 16)); fill(im, (0, 0, 16, 16), (74, 80, 90), 4)
    bevel(im, (0, 0, 16, 16), STEEL_D, STEEL_D)
    # vertical brass straps on both edges
    for x0 in (1, 12):
        fill(im, (x0, 1, x0 + 3, 15), BRASS, 4)
        for y in range(1, 15):
            im.putpixel((x0, y), BRASS_L + (255,)); im.putpixel((x0 + 2, y), BRASS_D + (255,))
        rivet(im, x0 + 1, 3); rivet(im, x0 + 1, 11)
    # hazard band
    for y in range(6, 10):
        for x in range(4, 12):
            im.putpixel((x, y), (HAZ_Y if ((x + y) // 2) % 2 == 0 else HAZ_K) + (255,))
    for x in range(4, 12):
        im.putpixel((x, 5), STEEL_D + (255,)); im.putpixel((x, 10), STEEL_D + (255,))
    # small cartridge stencils above and below
    for (cx, cy) in ((7, 2), (7, 12)):
        fill(im, (cx, cy, cx + 2, cy + 3), STEEL_L, 2)
    return im

def rack_top():
    im = Image.new('RGBA', (16, 16)); fill(im, (0, 0, 16, 16), STEEL, 4)
    bevel(im, (0, 0, 16, 16), BRASS_L, BRASS_D)
    bevel(im, (1, 1, 15, 15), BRASS, BRASS_D)
    bevel(im, (2, 2, 14, 14), STEEL_D, STEEL_L)
    fill(im, (5, 7, 11, 9), BRASS, 3)                       # handle
    for x in range(5, 11): im.putpixel((x, 7), BRASS_L + (255,)); im.putpixel((x, 8), BRASS_D + (255,))
    for p in ((3, 3), (12, 3), (3, 12), (12, 12)): rivet(im, *p, col=STEEL_L, shade=STEEL_D)
    return im

def rack_bottom():
    im = Image.new('RGBA', (16, 16)); fill(im, (0, 0, 16, 16), (60, 65, 74), 4)
    bevel(im, (0, 0, 16, 16), STEEL_D, STEEL_D)
    for p in ((2, 2), (12, 2), (2, 12), (12, 12)): rivet(im, *p, col=STEEL, shade=STEEL_D)
    return im

# ------------------------------------------------------------------ GUIs
def panel(im, w, h):
    fill(im, (0, 0, w, h), (172, 176, 184), 2)
    bevel(im, (0, 0, w, h), (40, 44, 52), (40, 44, 52))
    bevel(im, (1, 1, w - 1, h - 1), (226, 230, 238), (112, 116, 126))
    fill(im, (3, 3, w - 3, 16), (150, 118, 58), 2)
    bevel(im, (3, 3, w - 3, 16), BRASS_L, BRASS_D)

def slot(im, x, y):
    fill(im, (x - 1, y - 1, x + 17, y + 17), (139, 139, 150), 0)
    bevel(im, (x - 1, y - 1, x + 17, y + 17), (60, 60, 70), (244, 244, 250))

def gui_loader():
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    W, H = 176, 104
    panel(im, W, H)
    # progress bar frame
    fill(im, (10, 53, 166, 59), (46, 50, 58), 0)
    bevel(im, (10, 53, 166, 59), (30, 33, 40), (150, 154, 164))
    # status readout
    fill(im, (10, 74, 166, 98), (142, 147, 158), 0)
    bevel(im, (10, 74, 166, 98), (96, 100, 110), (226, 230, 238))
    # bar fill sprite (154 wide) at v=190
    for x in range(154):
        t = x / 153.0
        col = (int(190 + 40 * t), int(140 + 60 * t), int(50 + 50 * t))
        for y in range(4): im.putpixel((x, 190 + y), col + (255,))
    return im

def gui_rack():
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    W, H = 176, 168
    panel(im, W, H)
    for r in range(3):
        for c in range(9): slot(im, 8 + 18 * c, 18 + 18 * r)
    for r in range(3):
        for c in range(9): slot(im, 8 + 18 * c, 85 + 18 * r)
    for c in range(9): slot(im, 8 + 18 * c, 143)
    return im

for sub in ('block', 'gui'):
    os.makedirs(os.path.join(OUT, sub), exist_ok=True)
for name, img in (('block/loader_side', side()), ('block/loader_end', end()), ('block/loader_band', band()),
                  ('block/loader_shaft', shaft()), ('block/rack_side', rack_side()), ('block/rack_top', rack_top()),
                  ('block/rack_bottom', rack_bottom()), ('gui/charge_loader', gui_loader()), ('gui/charge_rack', gui_rack())):
    img.save(os.path.join(OUT, name + '.png'))
print('textures written')
