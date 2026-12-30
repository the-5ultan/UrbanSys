#!/usr/bin/env python3
"""Render the original UrbanSys intersection icon as a 256px RGBA PNG."""
import math
import pathlib
import struct
import zlib

SIZE = 256
pixels = bytearray(SIZE * SIZE * 4)

def put(x, y, color):
    if 0 <= x < SIZE and 0 <= y < SIZE:
        k = (y * SIZE + x) * 4
        pixels[k:k + 4] = bytes(color)

def rounded_background(x, y):
    cx = min(max(x, 34), 222)
    cy = min(max(y, 34), 222)
    return (x - cx) ** 2 + (y - cy) ** 2 <= 34 ** 2

def line(a, b, width, color):
    x1, y1 = a; x2, y2 = b
    dx, dy = x2 - x1, y2 - y1
    length = dx * dx + dy * dy
    for y in range(max(0, min(y1, y2) - width), min(SIZE, max(y1, y2) + width + 1)):
        for x in range(max(0, min(x1, x2) - width), min(SIZE, max(x1, x2) + width + 1)):
            t = 0 if length == 0 else max(0, min(1, ((x-x1)*dx + (y-y1)*dy) / length))
            if (x - (x1 + t * dx)) ** 2 + (y - (y1 + t * dy)) ** 2 <= width * width:
                put(x, y, color)

def circle(cx, cy, radius, color):
    for y in range(cy-radius, cy+radius+1):
        for x in range(cx-radius, cx+radius+1):
            if (x-cx)**2 + (y-cy)**2 <= radius**2:
                put(x, y, color)

for y in range(SIZE):
    for x in range(SIZE):
        if rounded_background(x, y): put(x, y, (11, 17, 27, 255))

road = (34, 51, 69, 255)
teal = (87, 213, 206, 255)
blue = (75, 147, 235, 255)
white = (224, 242, 250, 255)
line((128, 225), (128, 80), 18, road)
line((54, 154), (202, 154), 18, road)
line((128, 218), (128, 82), 3, teal)
line((58, 154), (198, 154), 3, blue)
line((82, 198), (112, 168), 7, road)
line((174, 110), (145, 139), 7, road)
line((82, 198), (112, 168), 2, teal)
line((174, 110), (145, 139), 2, teal)
circle(128, 154, 26, (21, 31, 46, 255))
circle(128, 154, 17, teal)
circle(128, 154, 7, (11, 17, 27, 255))
circle(128, 67, 10, blue)
circle(128, 67, 4, white)
circle(75, 154, 6, teal)
circle(181, 154, 6, teal)

raw = b"".join(b"\0" + bytes(pixels[y*SIZE*4:(y+1)*SIZE*4]) for y in range(SIZE))
def chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xffffffff)
png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
target = pathlib.Path(__file__).resolve().parents[1] / "packaging" / "urbansys.png"
target.parent.mkdir(parents=True, exist_ok=True)
target.write_bytes(png)
print(target)
