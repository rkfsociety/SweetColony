#!/usr/bin/env python3
"""Проверяет каноническую версию проекта против последнего опубликованного релиза."""
import argparse
import json
import re
from pathlib import Path

def parse_version(value):
    if not isinstance(value, str) or not re.fullmatch(r"(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)", value):
        raise ValueError("version must be X.Y.Z")
    return tuple(map(int, value.split(".")))

def release_version(name, code, previous=None):
    current = parse_version(name)
    if type(code) is not int or not 1 <= code <= 2_100_000_000:
        raise ValueError("invalid version code")
    if previous is None:
        return name, code, True
    old = parse_version(previous["version"])
    old_code = previous["version_code"]
    if type(old_code) is not int or not 1 <= old_code <= 2_100_000_000:
        raise ValueError("invalid previous version code")
    if current == old and code == old_code:
        return name, code, False
    if current <= old or code <= old_code:
        raise ValueError("both versionName and versionCode must increase")
    return name, code, True

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", type=Path, default=Path("version.properties"))
    parser.add_argument("--previous", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    base = dict(line.split("=", 1) for line in args.base.read_text().splitlines() if "=" in line and not line.startswith("#"))
    previous = json.loads(args.previous.read_text()) if args.previous else None
    version, code, publish = release_version(base["versionName"], int(base["versionCode"]), previous)
    with args.output.open("a", encoding="utf-8") as out:
        out.write(f"version={version}\nversion_code={code}\npublish={str(publish).lower()}\n")

if __name__ == "__main__":
    main()
