#!/usr/bin/env python3
"""Original procedural launcher icon (cartoon stone tower + pepperoni pizza slice emblem
on fiery sunset sky) for all Android mipmap densities. Pure Python (zero external deps/assets).
usage: make_icon.py <res dir>"""
import math, os, struct, sys, zlib

def write_png(path, w, h, rgba):
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF)
    raw = bytearray()
    row = w * 4
    for y in range(h):
        raw.append(0)
        raw.extend(rgba[y * row:(y + 1) * row])
    png = b'\x89PNG\r\n\x1a\n'
    png += chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
    png += chunk(b'IDAT', zlib.compress(bytes(raw), 9))
    png += chunk(b'IEND', b'')
    os.makedirs(os.path.dirname(path) or '.', exist_ok=True)
    with open(path, 'wb') as f:
        f.write(png)

def render(size):
    out = bytearray(size * size * 4)
    s = size / 512.0
    peps = [(256, 225, 22), (222, 286, 20), (294, 294, 21), (255, 345, 22)]
    for y in range(size):
        for x in range(size):
            px, py = (x + 0.5) / s, (y + 0.5) / s
            bx = max(16 + 108 - px, px - (496 - 108), 0.0)
            by = max(16 + 108 - py, py - (496 - 108), 0.0)
            if bx * bx + by * by > 108 * 108:
                continue
            # Fiery cartoon red-orange sky
            t = max(0.0, min(1.0, py / 512.0))
            r = int(218 - 42 * t)
            g = int(52 + 40 * t)
            b = int(24 + 18 * t)
            a = 255

            # Distant purple-slate tower silhouette behind slice
            in_tower = False
            if 176 <= px <= 336 and 112 <= py <= 496:
                in_tower = True
            if 158 <= px <= 354 and 72 <= py <= 118:
                # Battlements
                if px < 200 or (230 <= px <= 282) or px > 312 or py > 98:
                    in_tower = True
            if in_tower:
                r, g, b = 78, 56, 108
                if abs(px - 176) < 8 or abs(px - 336) < 8 or (py <= 118 and abs(py - 72) < 6):
                    r, g, b = 34, 22, 48
                # Dark stone arches
                if 236 <= px <= 276 and 126 <= py <= 168:
                    r, g, b = 26, 18, 36

            # Bold golden pizza slice triangle pointing down-center (tip at 256, 446; crust arc at top ~160)
            tip_x, tip_y = 256.0, 446.0
            top_y = 160.0
            if top_y - 24 <= py <= tip_y + 10:
                u = (py - top_y) / (tip_y - top_y)
                half_w = (1.0 - max(0.0, u)) * 144.0
                dx = abs(px - tip_x)
                # Curved crust top
                crust_top = top_y - 22.0 * math.cos(min(1.5, dx / 150.0))
                crust_bot = crust_top + 34.0
                if py >= crust_top and dx <= half_w + 10.0:
                    if dx >= half_w - 2.0 or py <= crust_top + 9.0 or py >= tip_y - 4.0:
                        r, g, b = 28, 18, 22  # thick comic outline
                    elif py < crust_bot:
                        r, g, b = 228, 146, 56  # golden crust
                        if py > crust_bot - 6.0:
                            r, g, b = 186, 104, 34
                    else:
                        r, g, b = 252, 214, 72  # melted cheese
                        for cx, cy, cr in peps:
                            d = math.hypot(px - cx, py - cy)
                            if d < cr:
                                r, g, b = (196, 38, 42) if d < cr - 4.0 else (120, 20, 26)
                            if math.hypot(px - (cx - 5), py - (cy - 5)) < 4.5:
                                r, g, b = 238, 118, 98

            idx = (y * size + x) * 4
            out[idx:idx + 4] = bytes((r, g, b, a))
    return out

def main():
    res = sys.argv[1]
    sizes = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}
    for k, sz in sizes.items():
        write_png(f'{res}/mipmap-{k}/ic_launcher.png', sz, sz, render(sz))
    write_png('docs/icon_512.png', 512, 512, render(512))

if __name__ == '__main__':
    main()
