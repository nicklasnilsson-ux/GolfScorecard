#!/usr/bin/env python3
"""Genererar greenpositioner (fram/mitt/bak) för Malmö Burlöv GK från OpenStreetMap.

Hämtar hålens spellinjer (golf=hole) och greener (golf=green) inom banan via Overpass API,
matchar varje hål med greenen där spellinjen slutar och räknar ut greenens fram- och bakkant
längs spelriktningen (sista segmentet av spellinjen genom greenens mittpunkt).

Endast geometrin används; par och index kommer från appens egen bandata (OSM har fel på några hål).

Kör från projektroten:
  python3 tools/generate_course_geo.py                 # hämtar från Overpass
  python3 tools/generate_course_geo.py --input fil.json  # använder sparat Overpass-svar

Data © OpenStreetMap contributors, licens ODbL (https://www.openstreetmap.org/copyright).
"""
from __future__ import annotations

import argparse
import json
import math
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUTPUT = ROOT / "app" / "src" / "main" / "java" / "com" / "nicnil" / "golfscorecard" / "CourseGeo.kt"

COURSE_WAY_ID = 73898411  # leisure=golf_course "Malmö Burlöv Golfklubb"
OVERPASS_URL = "https://overpass-api.de/api/interpreter"
QUERY = f"""[out:json][timeout:90];
way({COURSE_WAY_ID})->.c; .c map_to_area->.a;
(way["golf"="hole"](area.a); way["golf"="green"](area.a););
out tags geom;"""

EARTH_RADIUS = 6371008.8
HOLE_COUNT = 27


def fetch() -> dict:
    data = urllib.parse.urlencode({"data": QUERY}).encode()
    request = urllib.request.Request(OVERPASS_URL, data=data, headers={"User-Agent": "golf-scorecard-course-geo/1.0"})
    with urllib.request.urlopen(request, timeout=120) as response:
        return json.load(response)


class LocalProjection:
    """Platt projektion i meter kring en referenspunkt (tillräckligt exakt inom en golfbana)."""

    def __init__(self, lat0: float, lon0: float):
        self.lat0 = lat0
        self.lon0 = lon0
        self.k = math.pi / 180 * EARTH_RADIUS
        self.cos0 = math.cos(math.radians(lat0))

    def to_xy(self, lat: float, lon: float) -> tuple[float, float]:
        return ((lon - self.lon0) * self.k * self.cos0, (lat - self.lat0) * self.k)

    def to_latlon(self, x: float, y: float) -> tuple[float, float]:
        return (self.lat0 + y / self.k, self.lon0 + x / (self.k * self.cos0))


def polygon_centroid(points: list[tuple[float, float]]) -> tuple[float, float]:
    """Ytviktad mittpunkt för en (sluten) polygon i planet."""
    area = cx = cy = 0.0
    n = len(points)
    for i in range(n):
        x0, y0 = points[i]
        x1, y1 = points[(i + 1) % n]
        cross = x0 * y1 - x1 * y0
        area += cross
        cx += (x0 + x1) * cross
        cy += (y0 + y1) * cross
    area /= 2
    if abs(area) < 1e-9:
        return (sum(p[0] for p in points) / n, sum(p[1] for p in points) / n)
    return (cx / (6 * area), cy / (6 * area))


def line_polygon_extent(points, origin, direction) -> tuple[float, float]:
    """Min/max-parameter t där linjen origin + t*direction skär polygonens kanter."""
    ox, oy = origin
    dx, dy = direction
    ts = []
    n = len(points)
    for i in range(n):
        ax, ay = points[i]
        bx, by = points[(i + 1) % n]
        ex, ey = bx - ax, by - ay
        denom = dx * ey - dy * ex
        if abs(denom) < 1e-12:
            continue
        t = ((ax - ox) * ey - (ay - oy) * ex) / denom
        u = ((ax - ox) * dy - (ay - oy) * dx) / denom
        if 0 <= u <= 1:
            ts.append(t)
    if len(ts) < 2:
        raise ValueError("spelriktningen skär inte greenen")
    return min(ts), max(ts)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", type=Path, help="sparat Overpass-svar (JSON) i stället för att hämta")
    args = parser.parse_args()
    data = json.loads(args.input.read_text()) if args.input else fetch()

    elements = data["elements"]
    holes = [e for e in elements if e["tags"].get("golf") == "hole"]
    greens = [e for e in elements if e["tags"].get("golf") == "green"]

    # Korthålsbanan (sex par 3-hål numrerade 1–6 utan hcp) ligger inom samma område; hoppa över den.
    main_holes: dict[int, dict] = {}
    for hole in holes:
        tags = hole["tags"]
        ref = int(tags["ref"])
        is_short_course = tags.get("par") == "3" and "handicap" not in tags and ref <= 6
        if not is_short_course and 1 <= ref <= HOLE_COUNT:
            if ref in main_holes:
                raise SystemExit(f"hål {ref} förekommer flera gånger")
            main_holes[ref] = hole
    missing = sorted(set(range(1, HOLE_COUNT + 1)) - set(main_holes))
    if missing:
        raise SystemExit(f"saknar spellinjer för hål {missing}")

    green_polygons = [[(p["lat"], p["lon"]) for p in g["geometry"]] for g in greens]

    results = {}
    for ref in range(1, HOLE_COUNT + 1):
        line = [(p["lat"], p["lon"]) for p in main_holes[ref]["geometry"]]
        end = line[-1]
        proj = LocalProjection(*end)
        # Greenen vars mittpunkt ligger närmast spellinjens slut.
        best = None
        for polygon in green_polygons:
            pts = [proj.to_xy(*p) for p in polygon]
            c = polygon_centroid(pts)
            d = math.hypot(*c)
            if best is None or d < best[0]:
                best = (d, pts, c)
        distance, pts, center = best
        if distance > 15:
            raise SystemExit(f"hål {ref}: ingen green inom 15 m från spellinjens slut ({distance:.1f} m)")

        approach_from = proj.to_xy(*line[-2])
        dx, dy = center[0] - approach_from[0], center[1] - approach_from[1]
        length = math.hypot(dx, dy)
        direction = (dx / length, dy / length)
        t_front, t_back = line_polygon_extent(pts, center, direction)
        front = (center[0] + t_front * direction[0], center[1] + t_front * direction[1])
        back = (center[0] + t_back * direction[0], center[1] + t_back * direction[1])
        results[ref] = {
            "front": proj.to_latlon(*front),
            "center": proj.to_latlon(*center),
            "back": proj.to_latlon(*back),
            "depth": t_back - t_front,
        }
        print(f"hål {ref:2}: greendjup {t_back - t_front:4.1f} m")

    def latlng(p: tuple[float, float]) -> str:
        return f"LatLng({p[0]:.7f}, {p[1]:.7f})"

    lines = [
        "package com.nicnil.golfscorecard",
        "",
        "/**",
        " * Greenpositioner för Malmö Burlöv GK:s 27 hål (fysiska hålnummer 1–27).",
        " * Genererad av tools/generate_course_geo.py — ändra inte för hand.",
        " *",
        " * Data © OpenStreetMap contributors, ODbL (https://www.openstreetmap.org/copyright).",
        " */",
        "object CourseGeo {",
        "    val greens: Map<Int, GreenGeo> = mapOf(",
    ]
    for ref in range(1, HOLE_COUNT + 1):
        r = results[ref]
        comma = "," if ref < HOLE_COUNT else ""
        lines.append(
            f"        {ref} to GreenGeo(front = {latlng(r['front'])}, center = {latlng(r['center'])}, "
            f"back = {latlng(r['back'])}){comma}"
        )
    lines += ["    )", "}", ""]
    OUTPUT.write_text("\n".join(lines), encoding="utf-8")
    print(f"skrev {OUTPUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
