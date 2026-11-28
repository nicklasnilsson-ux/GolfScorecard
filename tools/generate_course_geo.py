#!/usr/bin/env python3
"""Genererar bandata för Malmö Burlöv GK från OpenStreetMap.

Hämtar via Overpass API allt inom banans gräns som behövs för avståndsmätning och hålkarta:
  - spellinjer (golf=hole) och greener → CourseGeo.kt (spellinjer + greenens fram/mitt/bak)
  - tee-positioner per tee (61/57/53/48): OSM:s tee-rutor saknar tee-nummer, så varje tee placeras
    i den ruta där avståndet längs spellinjen till greenens mitt bäst stämmer med scorekortets längd
    (tools/hole_lengths.csv) → CourseGeo.kt
  - fairways, tees, bunkrar, greener, vatten, stigar och banans gräns → assets/course_map.txt

Greenens fram- och bakkant räknas längs spelriktningen (sista segmentet av spellinjen genom
greenens mittpunkt). Endast geometrin används; par och index kommer från appens egen bandata
(OSM har fel på några hål).

Kör från projektroten:
  python3 tools/generate_course_geo.py                    # hämtar från Overpass
  python3 tools/generate_course_geo.py --save svar.json   # hämtar och sparar Overpass-svaret
  python3 tools/generate_course_geo.py --input svar.json  # använder sparat Overpass-svar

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
KOTLIN_OUTPUT = ROOT / "app" / "src" / "main" / "java" / "com" / "nicnil" / "golfscorecard" / "CourseGeo.kt"
MAP_OUTPUT = ROOT / "app" / "src" / "main" / "assets" / "course_map.txt"
LENGTHS_INPUT = ROOT / "tools" / "hole_lengths.csv"
TEES = ["61", "57", "53", "48"]
# Varna om en tee inte kan placeras närmare scorekortets längd än så här.
TEE_WARNING_METERS = 15.0

COURSE_WAY_ID = 73898411  # leisure=golf_course "Malmö Burlöv Golfklubb"
OVERPASS_URL = "https://overpass-api.de/api/interpreter"
QUERY = f"""[out:json][timeout:120];
way({COURSE_WAY_ID})->.c; .c map_to_area->.a;
(
  way["golf"](area.a);
  relation["golf"](area.a);
  way["natural"="water"](area.a);
  relation["natural"="water"](area.a);
  way["highway"~"^(track|path|footway)$"](area.a);
  way({COURSE_WAY_ID});
);
out geom;"""

EARTH_RADIUS = 6371008.8
HOLE_COUNT = 27

# Ritordning i kartan: först ytor längst ner, sist linjer.
MAP_KINDS = ["boundary", "water", "fairway", "tee", "bunker", "green", "path"]


def fetch() -> dict:
    data = urllib.parse.urlencode({"data": QUERY}).encode()
    request = urllib.request.Request(OVERPASS_URL, data=data, headers={"User-Agent": "golf-scorecard-course-geo/1.0"})
    with urllib.request.urlopen(request, timeout=180) as response:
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


def join_rings(parts: list[list[tuple[float, float]]]) -> list[list[tuple[float, float]]]:
    """Fogar ihop öppna linjedelar (t.ex. multipolygonens yttre vägar) till slutna ringar."""
    rings = [p for p in parts if p[0] == p[-1]]
    open_parts = [list(p) for p in parts if p[0] != p[-1]]
    while open_parts:
        ring = open_parts.pop(0)
        progress = True
        while ring[0] != ring[-1] and progress:
            progress = False
            for i, part in enumerate(open_parts):
                if part[0] == ring[-1]:
                    ring += part[1:]
                elif part[-1] == ring[-1]:
                    ring += list(reversed(part))[1:]
                elif part[-1] == ring[0]:
                    ring = part[:-1] + ring
                elif part[0] == ring[0]:
                    ring = list(reversed(part))[:-1] + ring
                else:
                    continue
                open_parts.pop(i)
                progress = True
                break
        if ring[0] == ring[-1]:
            rings.append(ring)
        else:
            print(f"varning: kunde inte sluta en ring med {len(ring)} punkter, hoppar över den")
    return rings


def geometry(element: dict) -> list[tuple[float, float]]:
    return [(p["lat"], p["lon"]) for p in element["geometry"]]


def map_kind(element: dict) -> str | None:
    tags = element["tags"]
    if element["type"] == "way" and element["id"] == COURSE_WAY_ID:
        return "boundary"
    golf = tags.get("golf")
    if golf in ("fairway", "tee", "bunker", "green"):
        return golf
    if golf in ("water_hazard", "lateral_water_hazard", "out_of_bounds") or tags.get("natural") == "water":
        return "water"
    if golf == "cartpath" or tags.get("highway") in ("track", "path", "footway"):
        return "path"
    return None


def main_hole_lines(elements: list[dict]) -> dict[int, list[tuple[float, float]]]:
    # Korthålsbanan (sex par 3-hål numrerade 1–6 utan hcp) ligger inom samma område; hoppa över den.
    lines: dict[int, list[tuple[float, float]]] = {}
    for element in elements:
        tags = element["tags"]
        if tags.get("golf") != "hole":
            continue
        ref = int(tags["ref"])
        is_short_course = tags.get("par") == "3" and "handicap" not in tags and ref <= 6
        if not is_short_course and 1 <= ref <= HOLE_COUNT:
            if ref in lines:
                raise SystemExit(f"hål {ref} förekommer flera gånger")
            lines[ref] = geometry(element)
    missing = sorted(set(range(1, HOLE_COUNT + 1)) - set(lines))
    if missing:
        raise SystemExit(f"saknar spellinjer för hål {missing}")
    return lines


def green_positions(lines, green_polygons) -> dict[int, dict]:
    results = {}
    for ref in range(1, HOLE_COUNT + 1):
        line = lines[ref]
        proj = LocalProjection(*line[-1])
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
        results[ref] = {
            "front": proj.to_latlon(center[0] + t_front * direction[0], center[1] + t_front * direction[1]),
            "center": proj.to_latlon(*center),
            "back": proj.to_latlon(center[0] + t_back * direction[0], center[1] + t_back * direction[1]),
        }
        print(f"hål {ref:2}: greendjup {t_back - t_front:4.1f} m, spellinje {len(line)} punkter")
    return results


def read_lengths() -> dict[int, dict[str, int]]:
    rows = [line.strip() for line in LENGTHS_INPUT.read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.startswith("#")]
    header = rows[0].split(",")
    assert header[1:] == TEES, f"oväntade kolumner i {LENGTHS_INPUT.name}: {header}"
    lengths = {}
    for row in rows[1:]:
        values = row.split(",")
        lengths[int(values[0])] = {tee: int(v) for tee, v in zip(TEES, values[1:])}
    missing = sorted(set(range(1, HOLE_COUNT + 1)) - set(lengths))
    if missing:
        raise SystemExit(f"saknar längder för hål {missing}")
    return lengths


def place_tees(lines, greens, tee_polygons, lengths) -> dict[int, dict[str, tuple[float, float]]]:
    """Placerar varje tee i den OSM-tee-ruta där avståndet längs spellinjen matchar scorekortet."""
    result = {}
    for ref in range(1, HOLE_COUNT + 1):
        proj = LocalProjection(*greens[ref]["center"])
        pts = [proj.to_xy(*p) for p in lines[ref]]
        green = (0.0, 0.0)
        # Brytpunkter mellan tee och green; spellinjens sista punkt ersätts av greenens mitt.
        vias = pts[1:-1]
        rest = 0.0
        for a, b in zip(vias, vias[1:] + [green]):
            rest += math.hypot(b[0] - a[0], b[1] - a[1])
        aim = vias[0] if vias else green

        def along(p: tuple[float, float]) -> float:
            return math.hypot(aim[0] - p[0], aim[1] - p[1]) + rest

        start = pts[0]
        ux, uy = aim[0] - start[0], aim[1] - start[1]
        norm = math.hypot(ux, uy)
        u = (ux / norm, uy / norm)

        candidates = []
        for polygon in tee_polygons:
            poly = [proj.to_xy(*p) for p in polygon]
            c = polygon_centroid(poly)
            offset = (c[0] - start[0]) * u[0] + (c[1] - start[1]) * u[1]
            lateral = abs((c[0] - start[0]) * u[1] - (c[1] - start[1]) * u[0])
            # Tee-rutor bakom eller längs första segmentet (främre tees kan ligga långt fram), nära spellinjen.
            if -150 < offset < norm - 30 and lateral < 45:
                try:
                    t_min, t_max = line_polygon_extent(poly, c, u)
                except ValueError:
                    t_min = t_max = 0.0
                candidates.append((c, t_min, t_max))

        placed = {}
        for tee in TEES:
            target = lengths[ref][tee]
            best = None
            for c, t_min, t_max in candidates:
                # Längs rutans axel i spelriktningen minskar avståndet; sök punkten med rätt längd.
                lo, hi = t_min, t_max
                for _ in range(60):
                    mid = (lo + hi) / 2
                    p = (c[0] + mid * u[0], c[1] + mid * u[1])
                    if along(p) > target:
                        lo = mid
                    else:
                        hi = mid
                tau = (lo + hi) / 2
                p = (c[0] + tau * u[0], c[1] + tau * u[1])
                error = abs(along(p) - target)
                if best is None or error < best[0]:
                    best = (error, p)
            if best is None or best[0] > TEE_WARNING_METERS:
                # Ingen tee-ruta i OSM passar (t.ex. bakre tee inte inritad): lägg teen på
                # spellinjens förlängning bakåt, på scorekortets längd.
                reason = "ingen tee-ruta" if best is None else f"närmaste ruta {best[0]:.0f} m fel"
                print(f"obs: hål {ref} tee {tee}: {reason}, placerad på spellinjen")
                d = target - rest
                best = (0.0, (aim[0] - u[0] * d, aim[1] - u[1] * d))
            placed[tee] = proj.to_latlon(*best[1])
        result[ref] = placed
        errors = ", ".join(f"{t}:{abs(along(proj.to_xy(*placed[t])) - lengths[ref][t]):.0f}" for t in TEES)
        print(f"hål {ref:2}: {len(candidates)} tee-rutor, avvikelse (m) {errors}")
    return result


def write_kotlin(lines, greens, tees, lengths) -> None:
    def latlng(p: tuple[float, float]) -> str:
        return f"LatLng({p[0]:.7f}, {p[1]:.7f})"

    out = [
        "package com.nicnil.golfscorecard",
        "",
        "/**",
        " * Spellinjer och greenpositioner för Malmö Burlöv GK:s 27 hål (fysiska hålnummer 1–27).",
        " * Genererad av tools/generate_course_geo.py — ändra inte för hand.",
        " *",
        " * Data © OpenStreetMap contributors, ODbL (https://www.openstreetmap.org/copyright).",
        " */",
        "object CourseGeo {",
        "    /** Greenens fram-, mitt- och bakkant längs spelriktningen. */",
        "    val greens: Map<Int, GreenGeo> = mapOf(",
    ]
    for ref in range(1, HOLE_COUNT + 1):
        r = greens[ref]
        comma = "," if ref < HOLE_COUNT else ""
        out.append(
            f"        {ref} to GreenGeo(front = {latlng(r['front'])}, center = {latlng(r['center'])}, "
            f"back = {latlng(r['back'])}){comma}"
        )
    out += [
        "    )",
        "",
        "    /** Spellinje från bakre tee via eventuella brytpunkter till green. */",
        "    val holeLines: Map<Int, List<LatLng>> = mapOf(",
    ]
    for ref in range(1, HOLE_COUNT + 1):
        comma = "," if ref < HOLE_COUNT else ""
        points = ", ".join(latlng(p) for p in lines[ref])
        out.append(f"        {ref} to listOf({points}){comma}")
    out += [
        "    )",
        "",
        "    /** Tee-position per hål och tee, placerad i OSM:s tee-rutor efter scorekortets längd. */",
        "    val tees: Map<Int, Map<String, LatLng>> = mapOf(",
    ]
    for ref in range(1, HOLE_COUNT + 1):
        comma = "," if ref < HOLE_COUNT else ""
        entries = ", ".join(f'"{t}" to {latlng(tees[ref][t])}' for t in TEES)
        out.append(f"        {ref} to mapOf({entries}){comma}")
    out += [
        "    )",
        "",
        "    /** Hållängd i meter per hål och tee enligt scorekortet (tools/hole_lengths.csv). */",
        "    val teeLengths: Map<Int, Map<String, Int>> = mapOf(",
    ]
    for ref in range(1, HOLE_COUNT + 1):
        comma = "," if ref < HOLE_COUNT else ""
        entries = ", ".join(f'"{t}" to {lengths[ref][t]}' for t in TEES)
        out.append(f"        {ref} to mapOf({entries}){comma}")
    out += ["    )", "}", ""]
    KOTLIN_OUTPUT.write_text("\n".join(out), encoding="utf-8")
    print(f"skrev {KOTLIN_OUTPUT.relative_to(ROOT)}")


def write_map(elements: list[dict]) -> None:
    # Varje objekt är en lista av ringar; första ringen(arna) yttre, resten urklipp (ritas med even-odd).
    features: dict[str, list[list[list[tuple[float, float]]]]] = {kind: [] for kind in MAP_KINDS}
    seen_ways: set[int] = set()
    for element in elements:
        kind = map_kind(element)
        if kind is None:
            continue
        if element["type"] == "way":
            if element["id"] in seen_ways:
                continue
            seen_ways.add(element["id"])
            features[kind].append([geometry(element)])
        elif element["type"] == "relation":
            # Multipolygon: yttre och inre delar fogas ihop till ringar.
            outer, inner = [], []
            for member in element.get("members", []):
                if member.get("type") != "way" or "geometry" not in member:
                    continue
                seen_ways.add(member["ref"])
                pts = [(p["lat"], p["lon"]) for p in member["geometry"]]
                (inner if member.get("role") == "inner" else outer).append(pts)
            rings = join_rings(outer) + join_rings(inner)
            if rings:
                features[kind].append(rings)

    out = [
        "# Kartdata för Malmö Burlöv GK. Genererad av tools/generate_course_geo.py — ändra inte för hand.",
        "# Data © OpenStreetMap contributors, ODbL (https://www.openstreetmap.org/copyright).",
        "# Format: <typ> lat,lon lat,lon ... [| lat,lon ...]  (typ: " + ", ".join(MAP_KINDS) + ")",
        "# Flera ringar separeras med |; ytor ritas med even-odd så att inre ringar blir urklipp.",
    ]
    for kind in MAP_KINDS:
        for rings in features[kind]:
            out.append(kind + " " + " | ".join(
                " ".join(f"{lat:.6f},{lon:.6f}" for lat, lon in ring) for ring in rings
            ))
        print(f"karta: {len(features[kind]):3} {kind}")
    MAP_OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    MAP_OUTPUT.write_text("\n".join(out) + "\n", encoding="utf-8")
    print(f"skrev {MAP_OUTPUT.relative_to(ROOT)} ({MAP_OUTPUT.stat().st_size // 1024} kB)")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", type=Path, help="sparat Overpass-svar (JSON) i stället för att hämta")
    parser.add_argument("--save", type=Path, help="spara det hämtade Overpass-svaret hit")
    args = parser.parse_args()
    data = json.loads(args.input.read_text()) if args.input else fetch()
    if args.save:
        args.save.write_text(json.dumps(data))

    elements = data["elements"]
    lines = main_hole_lines(elements)
    green_polygons = [geometry(e) for e in elements if e["tags"].get("golf") == "green" and e["type"] == "way"]
    greens = green_positions(lines, green_polygons)
    lengths = read_lengths()
    tee_polygons = [geometry(e) for e in elements if e["tags"].get("golf") == "tee" and e["type"] == "way"]
    tees = place_tees(lines, greens, tee_polygons, lengths)
    write_kotlin(lines, greens, tees, lengths)
    write_map(elements)


if __name__ == "__main__":
    main()
