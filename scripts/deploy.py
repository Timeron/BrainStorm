"""BrainStorm release builder.

Every run:
  1. bumps the patch version in pom.xml   (1.0.1 -> 1.0.2; use --minor / --major for bigger steps)
  2. builds the application with Maven
  3. creates a self-contained Windows app image with jpackage
     (BrainStorm.exe + bundled Java runtime + all libraries, no installer)
  4. zips it as  <AppName>-<Version>.zip  and puts it into the releases folder
  5. stamps the [Unreleased] section of appupdater/RELEASE_NOTES.md with the version and date
     (a fresh empty [Unreleased] section is added on top); the notes are included in the zip
  6. follows the AppUpdater contract: appupdater.properties (name, version, exe, icon, manual, preserve)
     and appupdater/icon.png + appupdater/instrukcja.md inside the app folder, plus
     <AppName>-<Version>.txt with this version's changes next to the zip

If anything fails, pom.xml and RELEASE_NOTES.md are restored.

Usage:
  python scripts\\deploy.py            bump patch and release
  python scripts\\deploy.py --minor    1.0.7 -> 1.1.0
  python scripts\\deploy.py --major    1.4.2 -> 2.0.0
  python scripts\\deploy.py --no-bump  rebuild the current version
Requirements: JDK 17+ (with jpackage) on PATH or in JAVA_HOME, Maven (mvn) on PATH.
"""
import argparse
import datetime
import os
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
POM = ROOT / "pom.xml"
ICON = ROOT / "appupdater" / "brainstorm.ico"
NOTES = ROOT / "appupdater" / "RELEASE_NOTES.md"
RELEASES = Path(r"C:\__Programowanie\__Projekty\__Releases")
BUILD = ROOT / "target" / "deploy"           # isolated from the dev build in target/
MAIN = "com.timeron.brainstorm/com.timeron.brainstorm.BrainStormApp"
VENDOR = "Timeron"

# the project's own <version>: the first one after </artifactId> at project level (not in <parent>/<dependency>)
VERSION_RE = re.compile(r"(<artifactId>BrainStorm</artifactId>\s*<version>)(\d+)\.(\d+)\.(\d+)(</version>)")
NAME_RE = re.compile(r"<name>([^<]+)</name>")


def log(msg):
    print(f"[deploy] {msg}", flush=True)


def run(cmd, **kw):
    log("> " + " ".join(str(c) for c in cmd))
    subprocess.run([str(c) for c in cmd], check=True, cwd=ROOT, **kw)


def tool(name):
    """Finds a JDK tool (jpackage) in JAVA_HOME or on PATH."""
    home = os.environ.get("JAVA_HOME")
    if home:
        exe = Path(home) / "bin" / (name + ".exe")
        if exe.exists():
            return str(exe)
    found = shutil.which(name)
    if not found:
        sys.exit(f"[deploy] ERROR: '{name}' not found – install a JDK 17+ and set JAVA_HOME.")
    return found


def bump(pom_text, part):
    m = VERSION_RE.search(pom_text)
    if not m:
        sys.exit("[deploy] ERROR: cannot find a MAJOR.MINOR.PATCH <version> for BrainStorm in pom.xml")
    major, minor, patch = int(m.group(2)), int(m.group(3)), int(m.group(4))
    old = f"{major}.{minor}.{patch}"
    if part == "major":
        major, minor, patch = major + 1, 0, 0
    elif part == "minor":
        minor, patch = minor + 1, 0
    elif part == "patch":
        patch += 1
    new = f"{major}.{minor}.{patch}"
    text = pom_text[:m.start()] + m.group(1) + new + m.group(5) + pom_text[m.end():]
    return old, new, text


UNRELEASED_RE = re.compile(r"^## \[Unreleased\][^\n]*\n(.*?)(?=^## \[|\Z)", re.M | re.S)


def stamp_notes(text, version):
    """Turns the [Unreleased] section into '[version] – date' and opens a new empty [Unreleased]."""
    m = UNRELEASED_RE.search(text)
    if not m:
        return text, False
    body = m.group(1).strip()
    if not body:
        return text, False
    date = datetime.date.today().isoformat()
    section = f"## [Unreleased]\n\n## [{version}] – {date}\n\n{body}\n\n"
    return text[:m.start()] + section + text[m.end():], True


def version_notes(text, version):
    """Plain-text changes of one version (for AppUpdater's <AppName>-<Version>.txt)."""
    m = re.search(r"^## \[" + re.escape(version) + r"\][^\n]*\n(.*?)(?=^## \[|\Z)", text, re.M | re.S)
    if not m:
        return ""
    lines = []
    for line in m.group(1).strip().splitlines():
        line = re.sub(r"^#+\s*", "", line)          # '### Nowe' -> 'Nowe'
        line = line.replace("**", "").replace("`", "").replace("*", "")
        lines.append(line)
    return f"{version}\n\n" + "\n".join(lines).strip() + "\n"


def zip_dir(src: Path, dest: Path):
    tmp = dest.with_suffix(".zip.part")
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for f in sorted(src.rglob("*")):
            if f.is_file():
                z.write(f, f.relative_to(src.parent))   # keeps the top folder "BrainStorm/"
    tmp.replace(dest)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    g = ap.add_mutually_exclusive_group()
    g.add_argument("--major", action="store_const", const="major", dest="part")
    g.add_argument("--minor", action="store_const", const="minor", dest="part")
    g.add_argument("--no-bump", action="store_const", const="none", dest="part")
    ap.add_argument("--offline", action="store_true", help="run Maven offline (-o)")
    args = ap.parse_args()
    part = args.part or "patch"

    original = POM.read_text(encoding="utf-8")
    notes_original = NOTES.read_text(encoding="utf-8") if NOTES.exists() else None
    old, version, bumped = bump(original, part)
    name = (NAME_RE.search(original) or [None, "BrainStorm"])[1].strip()
    log(f"{name}: {old} -> {version}" if part != "none" else f"{name}: rebuilding {version}")
    POM.write_text(bumped, encoding="utf-8")
    if notes_original is not None and part != "none":
        stamped, ok = stamp_notes(notes_original, version)
        if ok:
            NOTES.write_text(stamped, encoding="utf-8")
            log(f"release notes: [Unreleased] -> [{version}]")
        else:
            log("WARNING: the [Unreleased] section of RELEASE_NOTES.md is empty – nothing to stamp")

    try:
        mvn = shutil.which("mvn") or shutil.which("mvn.cmd")
        if not mvn:
            sys.exit("[deploy] ERROR: Maven (mvn) not found on PATH.")
        mvn_args = [mvn, "-q", "-B", f"-Dbuild.dir={BUILD}"] + (["-o"] if args.offline else [])

        # 1) compile + jar, 2) copy runtime dependencies (JavaFX for Windows, Gson) next to it
        run(mvn_args + ["clean", "package", "-DskipTests"])
        libs = BUILD / "libs"
        run(mvn_args + ["dependency:copy-dependencies", "-DincludeScope=runtime",
                        f"-DoutputDirectory={libs}"])
        jar = BUILD / f"BrainStorm-{version}.jar"
        if not jar.exists():
            raise RuntimeError(f"missing {jar}")
        shutil.copy2(jar, libs / jar.name)

        # 3) app image: BrainStorm.exe + trimmed Java runtime (jlink) + modules, no installer
        dist = BUILD / "dist"
        shutil.rmtree(dist, ignore_errors=True)
        run([tool("jpackage"),
             "--type", "app-image",
             "--name", name,
             "--app-version", version,
             "--vendor", VENDOR,
             "--description", "Mind-mapping tool with a space theme",
             "--icon", ICON,
             "--module-path", libs,
             "--module", MAIN,
             "--java-options", "-Dfile.encoding=UTF-8",
             "--jlink-options", "--strip-debug --no-header-files --no-man-pages --strip-native-commands",
             "--dest", dist])
        app = dist / name
        exe = app / f"{name}.exe"
        if not exe.exists():
            raise RuntimeError(f"jpackage did not produce {exe}")
        # AppUpdater: list icon + user manual in appupdater/, descriptor in the app root
        au = app / "appupdater"
        au.mkdir(exist_ok=True)
        shutil.copy2(ROOT / "appupdater" / "icon.png", au / "icon.png")
        shutil.copy2(ROOT / "appupdater" / "instrukcja.md", au / "instrukcja.md")
        (app / "appupdater.properties").write_text(
            f"name={name}\nversion={version}\nexe={name}.exe\n"
            "icon=appupdater/icon.png\nmanual=appupdater/instrukcja.md\n"
            "preserve=\n", encoding="utf-8")
        if NOTES.exists():
            shutil.copy2(NOTES, app / "RELEASE_NOTES.md")
        if (ROOT / "INSTRUKCJA.md").exists():
            shutil.copy2(ROOT / "INSTRUKCJA.md", app / "INSTRUKCJA_SZCZEGOLOWA.md")

        # 4) zip into the releases folder
        RELEASES.mkdir(parents=True, exist_ok=True)
        out = RELEASES / f"{name}-{version}.zip"
        log(f"packing {out}")
        zip_dir(app, out)
        changes = version_notes(NOTES.read_text(encoding="utf-8"), version) if NOTES.exists() else ""
        if changes:
            (RELEASES / f"{name}-{version}.txt").write_text(changes, encoding="utf-8")
    except (Exception, SystemExit, KeyboardInterrupt) as ex:
        POM.write_text(original, encoding="utf-8")
        if notes_original is not None:
            NOTES.write_text(notes_original, encoding="utf-8")
        log(f"FAILED – pom.xml and release notes restored ({old}): {ex}")
        sys.exit(1)

    size = out.stat().st_size / (1024 * 1024)
    log(f"DONE  {out}  ({size:.1f} MB)  version {version}")


if __name__ == "__main__":
    main()
