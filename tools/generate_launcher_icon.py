#!/usr/bin/env python3
"""Genererar appens launcher-ikon (golfboll på tee) som Android vector drawables.

Skapar:
  app/src/main/res/drawable/ic_launcher_background.xml   blå gradient (adaptiv bakgrund)
  app/src/main/res/drawable/ic_launcher_foreground.xml   boll + tee (adaptiv förgrund)
  app/src/main/res/drawable/ic_launcher_monochrome.xml   enfärgad variant för temade ikoner (Android 13+)
  app/src/main/res/mipmap/ic_launcher.xml                rund reservikon för Android 7 (API 24–25)
  app/src/main/res/mipmap-anydpi-v26/ic_launcher(.xml|_round.xml)

Kör från projektroten:  python3 tools/generate_launcher_icon.py
"""
from __future__ import annotations

import math
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"

# Appens blå (se ui/theme/Color.kt).
BG_LIGHT = "#FF5A70A8"
BG_DARK = "#FF2F4578"
TEE = "#FFDAE2FF"
DIMPLE = "#FFB9C2DA"

# Geometri i ett 108×108-viewport (adaptiv ikon). Säker zon: cirkel med radie 33 kring (54, 54).
CX = 54.0
BALL_CY = 46.0
BALL_R = 17.5
TEE_TOP = 63.6
TEE_HALF_WIDTH = 10.2
TEE_NECK_HALF = 3.9
TEE_STEM_HALF = 2.3
TEE_NECK_Y = TEE_TOP + 5.5
TEE_STEM_Y = TEE_TOP + 20.5
TEE_TIP_Y = TEE_TOP + 23.8

HEADER = (
    '<?xml version="1.0" encoding="utf-8"?>\n'
    "<!-- Genererad av tools/generate_launcher_icon.py — ändra skriptet i stället för filen. -->\n"
)


def f(v: float) -> str:
    return f"{v:.2f}".rstrip("0").rstrip(".")


def circle_path(x: float, y: float, r: float) -> str:
    return f"M{f(x - r)},{f(y)}a{f(r)},{f(r)} 0,1 0,{f(2 * r)},0a{f(r)},{f(r)} 0,1 0,{f(-2 * r)},0Z"


def dimple_circles() -> list[tuple[float, float, float]]:
    """Hexagonalt mönster av gropar; mindre mot kanten för en sfärisk känsla."""
    step = BALL_R * 0.24
    base_r = BALL_R * 0.075
    out = []
    rows = int(2 * BALL_R / (step * 0.866)) + 2
    for j in range(-rows, rows + 1):
        y = BALL_CY + j * step * 0.866
        offset = step / 2 if j % 2 else 0.0
        for i in range(-rows, rows + 1):
            x = CX + i * step + offset
            d = math.hypot(x - CX, y - BALL_CY)
            if d < BALL_R - base_r * 1.6:
                k = max(0.45, math.sqrt(max(0.0, 1 - (d / BALL_R) ** 2)))
                out.append((x, y, base_r * k))
    return out


def tee_path() -> str:
    return (
        f"M{f(CX - TEE_HALF_WIDTH)},{f(TEE_TOP)}"
        f"L{f(CX + TEE_HALF_WIDTH)},{f(TEE_TOP)}"
        f"L{f(CX + TEE_NECK_HALF)},{f(TEE_NECK_Y)}"
        f"L{f(CX + TEE_STEM_HALF)},{f(TEE_STEM_Y)}"
        f"L{f(CX)},{f(TEE_TIP_Y)}"
        f"L{f(CX - TEE_STEM_HALF)},{f(TEE_STEM_Y)}"
        f"L{f(CX - TEE_NECK_HALF)},{f(TEE_NECK_Y)}Z"
    )


def radial(cx: float, cy: float, radius: float, stops: list[tuple[float, str]]) -> str:
    items = "".join(f'<item android:offset="{o}" android:color="{c}"/>' for o, c in stops)
    return (
        '<aapt:attr name="android:fillColor">'
        f'<gradient android:type="radial" android:centerX="{f(cx)}" android:centerY="{f(cy)}" '
        f'android:gradientRadius="{f(radius)}">{items}</gradient></aapt:attr>'
    )


def ball_and_tee_paths() -> str:
    ball = circle_path(CX, BALL_CY, BALL_R)
    dimples = "".join(circle_path(x, y, r) for x, y, r in dimple_circles())
    hx = CX - BALL_R * 0.24
    hy = BALL_CY - BALL_R * 0.36
    return (
        # Skugga från bollen på teen.
        f'<path android:pathData="{tee_path()}" android:fillColor="{TEE}"/>'
        f'<path android:pathData="{circle_path(CX, TEE_TOP + 0.4, TEE_HALF_WIDTH * 0.75)}" '
        'android:fillColor="#1B2A55" android:fillAlpha="0.18"/>'
        # Bollen med ljusgradient.
        f'<path android:pathData="{ball}">'
        + radial(hx, hy, BALL_R * 1.5, [(0, "#FFFFFFFF"), (0.6, "#FFF1F3FA"), (1, "#FFC3CBE0")])
        + "</path>"
        f'<path android:pathData="{dimples}" android:fillColor="{DIMPLE}"/>'
        # Högdager och kantskugga ovanpå groparna.
        f'<path android:pathData="{ball}">'
        + radial(hx, hy, BALL_R * 1.6, [(0, "#8CFFFFFF"), (0.45, "#00FFFFFF"), (1, "#381B2A55")])
        + "</path>"
    )


def vector(body: str, size: str = "108dp") -> str:
    return (
        HEADER
        + '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    xmlns:aapt="http://schemas.android.com/aapt"\n'
        f'    android:width="{size}" android:height="{size}"\n'
        '    android:viewportWidth="108" android:viewportHeight="108">\n'
        f"    {body}\n"
        "</vector>\n"
    )


def background() -> str:
    return vector(
        '<path android:pathData="M0,0h108v108h-108z">'
        + radial(38, 32, 86, [(0, BG_LIGHT), (1, BG_DARK)])
        + "</path>"
    )


def foreground() -> str:
    return vector(ball_and_tee_paths())


def monochrome() -> str:
    # Bollens siluett med groparna urstansade, plus teen. Systemet färgar ikonen.
    holes = "".join(circle_path(x, y, r) for x, y, r in dimple_circles())
    return vector(
        f'<path android:fillType="evenOdd" android:fillColor="#FF000000" '
        f'android:pathData="{circle_path(CX, BALL_CY, BALL_R)}{holes}"/>'
        f'<path android:fillColor="#FF000000" android:pathData="{tee_path()}"/>'
    )


def legacy() -> str:
    # Rund ikon för Android 7: blå cirkel med förgrunden förstorad så att den fyller ikonen.
    scale = 1.4
    pivot = f'android:pivotX="54" android:pivotY="54" android:scaleX="{scale}" android:scaleY="{scale}"'
    return vector(
        f'<path android:pathData="{circle_path(54, 54, 52)}">'
        + radial(38, 32, 86, [(0, BG_LIGHT), (1, BG_DARK)])
        + "</path>"
        f"<group {pivot}>{ball_and_tee_paths()}</group>",
        size="48dp",
    )


ADAPTIVE = (
    HEADER
    + '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
    '    <background android:drawable="@drawable/ic_launcher_background" />\n'
    '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
    '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
    "</adaptive-icon>\n"
)


def write(rel: str, content: str) -> None:
    path = RES / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")
    print(f"skrev {path.relative_to(ROOT)}")


def main() -> None:
    write("drawable/ic_launcher_background.xml", background())
    write("drawable/ic_launcher_foreground.xml", foreground())
    write("drawable/ic_launcher_monochrome.xml", monochrome())
    write("mipmap/ic_launcher.xml", legacy())
    write("mipmap/ic_launcher_round.xml", legacy())
    write("mipmap-anydpi-v26/ic_launcher.xml", ADAPTIVE)
    write("mipmap-anydpi-v26/ic_launcher_round.xml", ADAPTIVE)


if __name__ == "__main__":
    main()
