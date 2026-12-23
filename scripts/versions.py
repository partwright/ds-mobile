#!/usr/bin/env python3
"""Fail when the builds in projects.toml pin a shared library, plugin or Gradle at different versions."""

import argparse
import re
import sys
import tomllib
from pathlib import Path

HERE = Path(__file__).resolve().parent.parent
CATALOG = Path("gradle/libs.versions.toml")
WRAPPER = Path("gradle/wrapper/gradle-wrapper.properties")
# The wrapper's version, compared like any pin and named so in an override.
GRADLE = "gradle"
DISTRIBUTION = re.compile(r"^distributionUrl=.*/gradle-([^/]+?)-(?:bin|all)\.zip$", re.M)
SELF = "ds-mobile"
# One Compose for every app: a module compiled against another fails at run time, not build time.
UNBENDING = ("androidx.compose", "org.jetbrains.compose")
SKIP = 77


def lab_root() -> Path | None:
    """The lab above this script, or above the app gate that runs it from a vendored copy."""
    cwd = Path.cwd().resolve()
    for d in [HERE, *HERE.parents, cwd, *cwd.parents]:
        if (d / "partlab.example.toml").is_file():
            return d
    return None


def version(entry: dict, versions: dict) -> str | None:
    v = entry.get("version")
    if isinstance(v, dict):
        v = versions.get(v.get("ref")) if "ref" in v else v.get("strictly") or v.get("require")
    return v if v is not None else versions.get(entry.get("version.ref"))


def pins(catalog: Path) -> dict[str, str]:
    """Module or plugin id to version, every alias resolved."""
    data = tomllib.loads(catalog.read_text())
    versions = data.get("versions", {})
    out: dict[str, str] = {}
    for entry in data.get("libraries", {}).values():
        if isinstance(entry, str):
            group, name, *v = entry.split(":")
            coord, ver = f"{group}:{name}", (v[0] if v else None)
        else:
            coord = entry.get("module") or f"{entry.get('group')}:{entry.get('name')}"
            ver = version(entry, versions)
        if ver:
            out[coord] = ver
    for entry in data.get("plugins", {}).values():
        pid, ver = (entry.split(":") + [None])[:2] if isinstance(entry, str) else (entry["id"], version(entry, versions))
        if ver:
            out[pid] = ver
    return out


def gradle(project: Path) -> dict[str, str]:
    """The Gradle version the project's wrapper downloads, if it has one."""
    f = project / WRAPPER
    m = DISTRIBUTION.search(f.read_text()) if f.is_file() else None
    return {GRADLE: m.group(1)} if m else {}


def clashes(members: dict[str, dict[str, str]], overrides: dict[str, dict[str, str]]) -> list[str]:
    """Stale overrides, then every shared pin the members disagree on once overrides step aside."""
    problems = []
    for name, held in overrides.items():
        for coord, want in held.items():
            if coord.startswith(UNBENDING):
                problems.append(f"{name}: override {coord} = {want}, but Compose takes no override")
                continue
            have = members.get(name, {}).get(coord)
            if have != want:
                problems.append(f"{name}: override {coord} = {want}, but its catalog has {have}")
    for coord in sorted({c for m in members.values() for c in m}):
        shared = {n: m[coord] for n, m in members.items() if coord in m}
        bendable = not coord.startswith(UNBENDING)
        agreed = {n: v for n, v in shared.items() if not bendable or overrides.get(n, {}).get(coord) != v}
        if len(shared) > 1 and len(set(agreed.values())) > 1:
            problems.append(f"{coord}: " + ", ".join(f"{n} {v}" for n, v in sorted(agreed.items())))
    return problems


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--app", help="report only what involves this app: its own gate")
    args = ap.parse_args()
    root = lab_root()
    if root is None:
        print("versions: no lab checkout above; the gate needs every app's catalog", file=sys.stderr)
        return SKIP
    config = tomllib.loads((HERE / "projects.toml").read_text()).get("app", {})
    if args.app and args.app not in config:
        print(f"versions: {args.app} is not in projects.toml", file=sys.stderr)
        return 1
    members: dict[str, dict[str, str]] = {}
    problems: list[str] = []
    if (HERE / CATALOG).is_file():
        members[SELF] = pins(HERE / CATALOG) | gradle(HERE)
    for name, app in config.items():
        catalog = root / app["path"] / CATALOG
        if not catalog.is_file():
            problems.append(f"{name}: no {CATALOG} under {app['path']}")
            continue
        members[name] = pins(catalog) | gradle(root / app["path"])
    overrides = {name: app.get("override", {}) for name, app in config.items()}
    problems += clashes(members, overrides)
    if args.app:
        problems = [p for p in problems if args.app in p]
    for p in problems:
        print(f"versions: {p}", file=sys.stderr)
    if not problems:
        print(f"versions: {len(members)} catalogs agree on every shared pin")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
