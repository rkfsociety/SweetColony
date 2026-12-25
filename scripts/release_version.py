#!/usr/bin/env python3
"""Выбирает следующую монотонную версию без изменения исходного дерева."""
import argparse
import json
import re
from pathlib import Path

def parse_version(value):
    if not isinstance(value, str) or not re.fullmatch(r"(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)", value):
        raise ValueError("version must be X.Y.Z")
    return tuple(map(int, value.split(".")))

def next_version(base_name, base_code, previous=None, requested=""):
    base = parse_version(base_name)
    if type(base_code) is not int or not 1 <= base_code < 2_100_000_000:
        raise ValueError("invalid base version code")
    old = base
    old_code = base_code
    if previous is not None:
        old = parse_version(previous["version"])
        old_code = previous["version_code"]
        if type(old_code) is not int or not 1 <= old_code < 2_100_000_000:
            raise ValueError("invalid previous version code")
    floor = max(base, old)
    selected = parse_version(requested) if requested else (floor[0], floor[1], floor[2] + 1)
    if selected <= old or selected < base:
        raise ValueError("release version must increase")
    code = max(base_code, old_code) + 1
    return ".".join(map(str, selected)), code

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", type=Path, default=Path("version.properties"))
    parser.add_argument("--previous", type=Path)
    parser.add_argument("--requested", default="")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    base = dict(line.split("=", 1) for line in args.base.read_text().splitlines() if "=" in line and not line.startswith("#"))
    previous = json.loads(args.previous.read_text()) if args.previous else None
    version, code = next_version(base["versionName"], int(base["versionCode"]), previous, args.requested)
    with args.output.open("a", encoding="utf-8") as out:
        out.write(f"version={version}\nversion_code={code}\n")

if __name__ == "__main__":
    main()
