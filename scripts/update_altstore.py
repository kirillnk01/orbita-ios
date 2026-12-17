#!/usr/bin/env python3
"""Обновляет altstore-source.json для AltStore / SideStore.

Использование:
  python3 scripts/update_altstore.py <version> <tag> <ipa_size_bytes> <download_url>
"""
import json
import os
import sys
from datetime import datetime, timezone


def main():
    if len(sys.argv) < 5:
        raise SystemExit("usage: update_altstore.py <version> <tag> <size> <download_url>")
    version, tag, size, download_url = sys.argv[1:5]
    path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "altstore-source.json")
    with open(path, encoding="utf-8") as fh:
        source = json.load(fh)

    apps = source.setdefault("apps", [])
    if not apps:
        apps.append({"name": "Орбита", "bundleIdentifier": "ru.orbdiary.ios"})
    app = apps[0]
    app.setdefault("bundleIdentifier", "ru.orbdiary.ios")
    app.setdefault("name", "Орбита")
    app.setdefault("developerName", "kirillnk01")
    app.setdefault("subtitle", "Электронный дневник ЦШО")
    app.setdefault(
        "localizedDescription",
        "Электронный дневник ЦШО: оценки, расписание, домашние задания, итоговый табель и темы Material You 3.",
    )
    app.setdefault(
        "iconURL",
        "https://raw.githubusercontent.com/kirillnk01/orbita-ios/main/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/icon-1024.png",
    )
    app.setdefault("tintColor", "#B57BFF")
    app.setdefault("category", "education")

    entry = {
        "version": version,
        "date": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "localizedDescription": f"Орбита {version} для iOS",
        "downloadURL": download_url,
        "size": int(size),
        "minOSVersion": "16.0",
    }
    versions = [v for v in app.get("versions", []) if v.get("version") != version]
    versions.insert(0, entry)
    app["versions"] = versions

    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(source, fh, ensure_ascii=False, indent=2)
        fh.write("\n")
    print(f"altstore-source.json updated: {version} ({size} bytes) {download_url}")


if __name__ == "__main__":
    main()
