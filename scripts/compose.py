#!/usr/bin/env python3
"""Fail when any module of a build resolves Compose at another version than this half's catalog pins."""

import argparse
import os
import re
import subprocess
import sys
import tomllib
from collections import defaultdict
from pathlib import Path

from versions import CATALOG, SELF, SKIP, lab_root

HERE = Path(__file__).resolve().parent.parent
INIT = HERE / "scripts/compose-versions.gradle"
LINE = re.compile(r"^compose-version (\S+) (\S+) (\S+):(\S+) (\S+)$", re.M)
# The groups Compose releases in lockstep; Material and the tooling version on their own.
ANDROIDX = ("androidx.compose.runtime", "androidx.compose.ui", "androidx.compose.foundation", "androidx.compose.animation")
MULTIPLATFORM = tuple(g.replace("androidx.compose", "org.jetbrains.compose") for g in ANDROIDX) + (
    "org.jetbrains.compose.components",
)
# Desktop and shared-source classpaths: there Compose Multiplatform picks androidx.compose's version.
DESKTOP = ("jvm", "metadata", "composeHotReload")
SHOWN = 3


def family(group: str, config: str) -> str | None:
    """Which pin a module's group answers to on this classpath, or None outside the lockstep groups."""
    if group in ANDROIDX:
        return "compose-multiplatform" if config.startswith(DESKTOP) else "androidx-compose"
    if group in MULTIPLATFORM:
        return "compose-multiplatform"
    return None


def problems(output: str, want: dict[str, str]) -> list[str]:
    """Every resolved Compose version off its pin, with a few of the classpaths that hold it."""
    seen: dict[tuple[str, str], list[str]] = defaultdict(list)
    for project, config, group, name, version in LINE.findall(output):
        fam = family(group, config)
        if fam and version != want[fam]:
            seen[(fam, version)].append(f"{project} {config} {group}:{name}")
    out = []
    for (fam, version), where in sorted(seen.items()):
        more = f" and {len(where) - SHOWN} more" if len(where) > SHOWN else ""
        out.append(f"{fam} {version} where {want[fam]} is pinned: " + "; ".join(where[:SHOWN]) + more)
    return out


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--app", help="the app in projects.toml to check; this half itself without it")
    args = ap.parse_args()
    versions = tomllib.loads((HERE / CATALOG).read_text())["versions"]
    want = {fam: versions[fam] for fam in ("androidx-compose", "compose-multiplatform")}
    build = HERE
    if args.app:
        root = lab_root()
        if root is None:
            print("compose: no lab checkout above; the gate needs the app's path", file=sys.stderr)
            return SKIP
        app = tomllib.loads((HERE / "projects.toml").read_text()).get("app", {}).get(args.app)
        if app is None:
            print(f"compose: {args.app} is not in projects.toml", file=sys.stderr)
            return 1
        build = root / app["path"]
    cmd = ["./gradlew", "-q", "--console=plain", "--no-configuration-cache", "--init-script", str(INIT), "composeVersions"]
    run = subprocess.run(cmd, cwd=build, capture_output=True, text=True, env=os.environ)
    if run.returncode != 0:
        print(run.stdout[-4000:] + run.stderr[-4000:], file=sys.stderr)
        print(f"compose: Gradle failed in {build}", file=sys.stderr)
        return 1
    found = problems(run.stdout, want)
    name = args.app or SELF
    for p in found:
        print(f"compose: {name}: {p}", file=sys.stderr)
    if not found:
        count = len(LINE.findall(run.stdout))
        print(f"compose: {name}: {count} resolved Compose modules at androidx {want['androidx-compose']}, "
              f"multiplatform {want['compose-multiplatform']}")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())
