"""Parametric case: Raspberry Pi 5 + M.2 HAT+ + LCD1602 (I2C) + tactile button.

Run:  python make_case.py   ->  case_base.stl, case_lid.stl (+ preview.png)
All sizes in mm. Tune the PARAMETERS block, then re-run.

Layout (top view, interior coordinates, +x right, +y back):
  front (y=0):  USB-C + 2x micro-HDMI openings
  right (x=max): Ethernet + 4x USB openings
  Pi zone  y ~ 1.5..57.5     LCD zone y ~ 61.5..97.5 (window in the lid)
  button in the lid above the Pi zone (hangs from the lid underside)
"""
import os
import numpy as np
import trimesh
from trimesh.creation import box, cylinder

# ------------------------------------------------------------ PARAMETERS
WALL, FLOOR, LID = 2.4, 3.0, 3.0
INT_X, INT_Y = 100.0, 100.0
INT_Z = 44.0            # inside height: Pi + 16 mm HAT+ + SSD + dupont plugs on the header
STANDOFF = 4.0          # floor -> underside of Pi
PCB_T = 1.6
PI_X, PI_Y = 7.5, 1.5   # Pi board corner inside the box
PI_HOLES = [(3.5, 3.5), (61.5, 3.5), (3.5, 52.5), (61.5, 52.5)]

LCD_W, LCD_H = 80.0, 36.0
LCD_HOLES_DX, LCD_HOLES_DY = 75.0, 31.0   # mounting hole spacing
LCD_Y0 = 61.5                              # front edge of the LCD PCB
LCD_STACK = 9.0         # PCB front face -> front of bezel (test-print the lid and adjust!)
WIN_W, WIN_H = 69.0, 20.0                  # window in the lid

BTN_XY = (50.0, 44.0)   # button centre (interior coords)
BTN_HOLE = 9.5          # hole for the button cap
BTN_BODY = 12.6         # pocket for the 12x12 switch body
BTN_DEPTH = 8.0

SCREW_BOSSES = [(3.4, 3.4), (3.4, INT_Y - 3.4), (INT_X - 3.4, INT_Y - 3.4), (INT_X - 3.4, 59.5)]
LIP_CLEAR = 0.3
# ------------------------------------------------------------------------

OX = OY = WALL                       # interior origin in outer coordinates
OUT_X, OUT_Y = INT_X + 2 * WALL, INT_Y + 2 * WALL
FLOOR_TOP = FLOOR
LID_UNDER = FLOOR + INT_Z            # z of lid underside
PI_TOP = FLOOR + STANDOFF + PCB_T


def bx(x0, x1, y0, y1, z0, z1):
    b = box(extents=[x1 - x0, y1 - y0, z1 - z0])
    b.apply_translation([(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2])
    return b


def cyl(x, y, z0, z1, d, sections=48):
    c = cylinder(radius=d / 2, height=z1 - z0, sections=sections)
    c.apply_translation([x, y, (z0 + z1) / 2])
    return c


def union(parts):
    return trimesh.boolean.union(parts, engine="manifold")


def diff(a, cutters):
    return trimesh.boolean.difference([a] + cutters, engine="manifold")


def I(x, y):  # interior -> outer coords
    return x + OX, y + OY


# ---------------------------------------------------------------- BASE
def make_base():
    h = FLOOR + INT_Z
    shell = bx(0, OUT_X, 0, OUT_Y, 0, h)
    cav = bx(OX, OX + INT_X, OY, OY + INT_Y, FLOOR, h + 1)
    parts = [diff(shell, [cav])]

    # Pi standoffs (screw from below through floor + standoff into the HAT spacers)
    pi_cut = []
    for hx, hy in PI_HOLES:
        x, y = I(PI_X + hx, PI_Y + hy)
        parts.append(cyl(x, y, FLOOR - 0.01, FLOOR + STANDOFF, 6.0))
        pi_cut.append(cyl(x, y, -1, FLOOR + STANDOFF + 1, 2.8))        # M2.5 through hole
        pi_cut.append(cyl(x, y, -1, 2.0, 5.8))                         # screw-head recess

    # lid screw bosses (up to the lid underside)
    boss_cut = []
    for bxp, byp in SCREW_BOSSES:
        x, y = I(bxp, byp)
        parts.append(cyl(x, y, FLOOR - 0.01, h, 7.0))
        boss_cut.append(cyl(x, y, h - 14, h + 1, 2.6))                 # M3 self-tapping pilot
    base = union(parts)

    cuts = pi_cut + boss_cut

    # right wall: Ethernet + USB, pillars every ~17 mm so every opening bridges
    z0, z1 = PI_TOP - 0.6, PI_TOP + 17.5
    for ya, yb in [(2.5, 19.0), (21.0, 37.8), (39.8, 56.5)]:
        cuts.append(bx(OX + INT_X - 0.5, OUT_X + 1, OY + ya, OY + yb, z0, z1))
    # front wall: USB-C + 2x micro-HDMI
    z0, z1 = PI_TOP - 0.4, PI_TOP + 8.5
    for xa, xb in [(12.0, 26.0), (27.5, 40.0), (41.5, 53.0)]:
        cuts.append(bx(OX + xa, OX + xb, -1, OY + 0.5, z0, z1))

    # ventilation slots: left wall and back wall (vertical slots)
    for i in range(10):
        y = OY + 10 + i * 8.5
        cuts.append(bx(-1, OY + 0.5, y, y + 2.4, 14, 40))
    for i in range(9):
        x = OX + 9 + i * 10
        cuts.append(bx(x, x + 2.4, OY + INT_Y - 0.5, OUT_Y + 1, 14, 40))

    return diff(base, cuts)


# ----------------------------------------------------------------- LID
def make_lid():
    z0 = LID_UNDER
    plate = bx(0, OUT_X, 0, OUT_Y, z0, z0 + LID)
    parts = [plate]

    # locating lip (ring inside the walls), notched around the screw bosses
    t, lip_h = 1.2, 2.5
    ring = diff(
        bx(OX + LIP_CLEAR, OX + INT_X - LIP_CLEAR, OY + LIP_CLEAR, OY + INT_Y - LIP_CLEAR, z0 - lip_h, z0 + 0.01),
        [bx(OX + LIP_CLEAR + t, OX + INT_X - LIP_CLEAR - t, OY + LIP_CLEAR + t, OY + INT_Y - LIP_CLEAR - t, z0 - lip_h - 1, z0 + 1)]
        + [cyl(*I(bxp, byp), z0 - lip_h - 1, z0 + 1, 9.0) for bxp, byp in SCREW_BOSSES],
    )
    parts.append(ring)

    # LCD posts hanging from the lid underside
    lcd_cx = INT_X / 2
    lcd_cy = LCD_Y0 + LCD_H / 2
    cuts = []
    for sx in (-1, 1):
        for sy in (-1, 1):
            x, y = I(lcd_cx + sx * LCD_HOLES_DX / 2, lcd_cy + sy * LCD_HOLES_DY / 2)
            parts.append(cyl(x, y, z0 - LCD_STACK, z0 + 0.01, 6.0))
            cuts.append(cyl(x, y, z0 - LCD_STACK - 1, z0 - LCD_STACK + 7, 2.5))   # M3 pilot

    # button pocket
    bxo, byo = I(*BTN_XY)
    pocket = bx(bxo - (BTN_BODY / 2 + 2), bxo + BTN_BODY / 2 + 2, byo - (BTN_BODY / 2 + 2), byo + BTN_BODY / 2 + 2,
                z0 - BTN_DEPTH, z0 + 0.01)
    parts.append(pocket)
    cuts.append(bx(bxo - BTN_BODY / 2, bxo + BTN_BODY / 2, byo - BTN_BODY / 2, byo + BTN_BODY / 2,
                   z0 - BTN_DEPTH - 1, z0))                             # switch body rests against the plate underside
    cuts.append(cyl(bxo, byo, z0 - 1, z0 + LID + 1, BTN_HOLE))

    lid = union(parts)

    # LCD window
    wx, wy = I(lcd_cx, lcd_cy)
    cuts.append(bx(wx - WIN_W / 2, wx + WIN_W / 2, wy - WIN_H / 2, wy + WIN_H / 2, z0 - 1, z0 + LID + 1))
    # lid screw holes, countersunk
    for bxp, byp in SCREW_BOSSES:
        x, y = I(bxp, byp)
        cuts.append(cyl(x, y, z0 - 1, z0 + LID + 1, 3.4))
        cone = trimesh.creation.cone(radius=3.2, height=1.9, sections=32)   # countersink
        cone.apply_transform(trimesh.transformations.rotation_matrix(np.pi, [1, 0, 0]))
        cone.apply_translation([x, y, z0 + LID + 0.01])
        cuts.append(cone)
    # vent slots over the Pi zone
    for i in range(7):
        x = OX + 56 + i * 5.2
        cuts.append(bx(x, x + 2.2, OY + 10, OY + 46, z0 - 1, z0 + LID + 1))

    lid = diff(lid, cuts)

    # flip so the plate lies flat on the print bed
    lid.apply_transform(trimesh.transformations.rotation_matrix(np.pi, [1, 0, 0]))
    lid.apply_translation([0, 0, -lid.bounds[0][2]])
    return lid


def preview(base, lid, path):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    from mpl_toolkits.mplot3d.art3d import Poly3DCollection
    fig = plt.figure(figsize=(14, 6))
    for i, (m, title) in enumerate([(base, "base"), (lid, "lid (print orientation)")]):
        ax = fig.add_subplot(1, 2, i + 1, projection="3d")
        tri = m.vertices[m.faces]
        shade = np.clip(0.55 + 0.45 * m.face_normals[:, 2] * 0.7 + 0.2 * m.face_normals[:, 0], 0.2, 1)
        col = np.stack([shade * 0.35, shade * 0.6, shade * 0.9, np.ones_like(shade)], axis=1)
        ax.add_collection3d(Poly3DCollection(tri, facecolors=col, linewidths=0))
        b = m.bounds
        ax.set_xlim(b[0][0], b[1][0]); ax.set_ylim(b[0][1], b[1][1]); ax.set_zlim(b[0][2], b[1][2])
        ax.set_box_aspect(b[1] - b[0]); ax.set_title(title); ax.view_init(elev=35, azim=-60)
    fig.savefig(path, dpi=110, bbox_inches="tight")


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    base, lid = make_base(), make_lid()
    base.export(os.path.join(here, "case_base.stl"))
    lid.export(os.path.join(here, "case_lid.stl"))
    for n, m in (("base", base), ("lid", lid)):
        print(n, "watertight:", m.is_watertight, "size:", np.round(m.extents, 1))
    preview(base, lid, os.path.join(here, "preview.png"))
