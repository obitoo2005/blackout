#!/usr/bin/env python3
"""Export the bundled seed blocklist to CSV.

Usage:
    python tools/export_csv.py

Reads app/src/main/assets/blocklist.txt and writes blocklist.csv with
one row per domain: domain,category,source
"""

from __future__ import annotations

import csv
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "app" / "src" / "main" / "assets" / "blocklist.txt"
TARGET = ROOT / "blocklist.csv"


def main() -> None:
    category = "uncategorized"
    rows: list[tuple[str, str, str]] = []

    for raw in SOURCE.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line:
            continue
        if line.startswith("#"):
            marker = line.lstrip("#").strip()
            if marker.startswith("---"):
                category = marker.strip("- ").strip()
            continue
        # Hosts-format lines: "0.0.0.0 domain" / "127.0.0.1 domain"
        parts = line.split()
        domain = parts[-1].lower().strip(".")
        if not domain or domain in {"localhost", "localhost.localdomain"}:
            continue
        if not all(ch.isalnum() or ch in ".-_" for ch in domain):
            continue
        rows.append((domain, category, "blackout-seed"))

    rows.sort(key=lambda row: (row[1], row[0]))

    with TARGET.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.writer(handle)
        writer.writerow(["domain", "category", "source"])
        writer.writerows(rows)

    print(f"{len(rows)} rules -> {TARGET.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
