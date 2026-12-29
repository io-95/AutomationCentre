"""Creates app/src/main/assets/cities.tsv, the offline list for the dialog "Stadt wählen".

Usage: python3 make_cities.py cities15000.json ne_10m_populated_places.dbf cities.tsv

- cities15000.json: GeoNames places above 15,000 inhabitants (CC BY 4.0),
  from the PyPI package geonamescache 3.0.2 (geonamescache/data/).
- ne_10m_populated_places.dbf: Natural Earth 1:10m populated places (public domain), for German names,
  https://naturalearth.s3.amazonaws.com/10m_cultural/ne_10m_populated_places.zip

Columns: name, other name, country code, next big city (only if the name exists twice in the country),
latitude, longitude. Sorted by population, largest first.
"""

import collections
import json
import math
import struct
import sys


def read_dbf(path):
    data = open(path, "rb").read()
    count, header_size, record_size = struct.unpack("<IHH", data[4:12])
    fields, offset, position = [], 32, 1
    while data[offset] != 0x0D:
        name = data[offset : offset + 11].split(b"\0")[0].decode()
        length = data[offset + 16]
        fields.append((name, position, length))
        position += length
        offset += 32
    for i in range(count):
        record = data[header_size + i * record_size :]
        yield {n: record[p : p + length].decode("utf-8", "replace").strip(" \0") for n, p, length in fields}


def distance(a, b):
    longitude = (a["longitude"] - b["longitude"] + 180) % 360 - 180
    return math.hypot(a["latitude"] - b["latitude"], longitude * math.cos(math.radians(a["latitude"])))


def main(geonames, natural_earth, target):
    cities = sorted(json.load(open(geonames)).values(), key=lambda c: -c["population"])
    german = {r["GEONAMESID"].split(".")[0]: r["NAME_DE"] for r in read_dbf(natural_earth) if r["NAME_DE"]}

    for city in cities:
        name = german.get(str(city["geonameid"]), "")
        # Only names GeoNames knows too, and never "Frankfurt" instead of "Frankfurt am Main"
        known = name in city["alternatenames"] and not city["name"].startswith(name)
        city["shown"], city["other"] = (name, city["name"]) if known else (city["name"], "")

    count = collections.Counter((c["shown"], c["countrycode"]) for c in cities)
    big = [c for c in cities if c["population"] >= 100_000]
    with open(target, "w", encoding="utf-8", newline="\n") as out:
        for city in cities:
            near = ""
            if count[city["shown"], city["countrycode"]] > 1:
                others = [b for b in big if b["shown"] != city["shown"] and b["countrycode"] == city["countrycode"]]
                near = min(others, key=lambda b: distance(city, b))["shown"] if others else ""
            columns = [city["shown"], city["other"], city["countrycode"], near]
            columns += [f"{city['latitude']:.2f}", f"{city['longitude']:.2f}"]
            assert not any("\t" in c or "\n" in c for c in columns)
            out.write("\t".join(columns) + "\n")


if __name__ == "__main__":
    main(*sys.argv[1:])
