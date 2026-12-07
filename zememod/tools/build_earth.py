"""Builds the Earth data files the zeme mod reads.

Inputs (not in git, see README in this folder):
  etopo:  ETOPO 2022 60 arc-second surface elevation, NetCDF4 (lat, lon, z)
  koppen: Koeppen-Geiger-ASCII.txt (Kottek et al. 2006, 0.5 degree, columns Lat Lon Cls)

Outputs:
  earth.bin.gz  read by the mod from config/zeme/earth.bin.gz on the server
  preview.png   a quick look at the heights and climate, for checking

World layout: equirectangular, WORLD_W blocks around the whole Earth,
x = lon * WORLD_W / 360, z = -lat * WORLD_W / 360.
"""
import argparse
import gzip
import struct

import h5py
import numpy as np
from PIL import Image

WORLD_W = 10240          # blocks around the Earth (about 3.9 km per block)
STEP = 2                 # blocks per height sample
LAT_N, LAT_S = 85.0, -60.0
KOPPEN = ["", "Af", "Am", "As", "Aw", "BWk", "BWh", "BSk", "BSh",
          "Cfa", "Cfb", "Cfc", "Csa", "Csb", "Csc", "Cwa", "Cwb", "Cwc",
          "Dfa", "Dfb", "Dfc", "Dfd", "Dsa", "Dsb", "Dsc", "Dsd",
          "Dwa", "Dwb", "Dwc", "Dwd", "EF", "ET"]


def load_etopo(path):
    with h5py.File(path, "r") as f:
        lat = f["lat"][:]
        lon = f["lon"][:]
        z = f["z"][:]
    if lat[0] > lat[-1]:
        lat = lat[::-1]
        z = z[::-1]
    return lat, lon, z.astype(np.float32)


def heights(lat, lon, z):
    """Elevation in metres for each STEP x STEP block cell: mixes mean and max so peaks survive."""
    n = WORLD_W // STEP
    deg = 360.0 / n                       # degrees per sample
    rows = int(round((LAT_N - LAT_S) / deg))
    res = (lon[1] - lon[0])               # data cell size in degrees
    per = deg / res                       # data cells per sample (about 4.2)
    out = np.zeros((rows, n), dtype=np.int16)
    # x index ranges of data cells for each sample column
    x0 = np.floor((np.arange(n) * deg) / res).astype(int)
    x1 = np.maximum(x0 + 1, np.floor(((np.arange(n) + 1) * deg) / res).astype(int))
    x1 = np.minimum(x1, len(lon))
    for r in range(rows):
        top = LAT_N - r * deg
        bot = top - deg
        i0 = int(np.searchsorted(lat, bot))
        i1 = max(i0 + 1, int(np.searchsorted(lat, top)))
        strip = z[i0:i1]                  # (k, len(lon))
        cmean = np.concatenate([[0.0], np.cumsum(strip.mean(axis=0, dtype=np.float64))])
        mean = (cmean[x1] - cmean[x0]) / (x1 - x0)
        smax = strip.max(axis=0)
        mx = np.maximum.reduceat(smax, x0)
        h = np.where(mean > 0, 0.6 * mean + 0.4 * np.maximum(mx, 0), mean)
        out[r] = np.clip(np.round(h), -11000, 9000).astype(np.int16)
    _ = per
    return out


def koppen_grid(path):
    """720 x 360 class grid (row 0 = 90N), ocean cells filled from the nearest land cell."""
    idx = {k: i for i, k in enumerate(KOPPEN)}
    g = np.zeros((360, 720), dtype=np.uint8)
    with open(path) as f:
        next(f)
        for line in f:
            la, lo, c = line.split()
            r = int((90.0 - float(la)) / 0.5)
            col = int((float(lo) + 180.0) / 0.5)
            g[r, col] = idx[c]
    from scipy import ndimage
    missing = g == 0
    _, (ri, ci) = ndimage.distance_transform_edt(missing, return_indices=True)
    return g[ri, ci]


def write(path, h, kg):
    rows, cols = h.shape
    x0 = -WORLD_W // 2
    z0 = int(round(-LAT_N * WORLD_W / 360.0))
    with gzip.open(path, "wb", compresslevel=6) as f:
        f.write(b"ZEME")
        f.write(struct.pack(">iiiii", 1, cols, rows, STEP, x0))
        f.write(struct.pack(">i", z0))
        f.write(h.astype(">i2").tobytes())
        f.write(struct.pack(">ii", kg.shape[1], kg.shape[0]))
        f.write(kg.tobytes())
        names = ",".join(KOPPEN).encode()
        f.write(struct.pack(">i", len(names)))
        f.write(names)


def preview(path, h):
    img = np.zeros(h.shape + (3,), dtype=np.uint8)
    land = h > 0
    t = np.clip(h / 4000.0, 0, 1)
    img[land] = np.stack([60 + 180 * t, 140 + 80 * t, 60 + 180 * t], -1)[land]
    d = np.clip(-h / 6000.0, 0, 1)
    img[~land] = np.stack([20 * (1 - d), 60 * (1 - d) + 20, 160 - 80 * d], -1)[~land]
    Image.fromarray(img).save(path)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("etopo")
    ap.add_argument("koppen")
    ap.add_argument("out")
    ap.add_argument("--preview")
    a = ap.parse_args()
    lat, lon, z = load_etopo(a.etopo)
    h = heights(lat, lon, z)
    kg = koppen_grid(a.koppen)
    write(a.out, h, kg)
    if a.preview:
        preview(a.preview, h)
    print("height grid", h.shape, "min", h.min(), "max", h.max())


if __name__ == "__main__":
    main()
