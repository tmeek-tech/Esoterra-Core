#!/usr/bin/env python3
"""Quick test: runs only the GameTests a change touches, instead of all of them.

The GameTests run side by side in one server (a batch at a time, every test of a batch at once), so what each test ran
can't be told apart in a coverage recording the way Esoterra: Depths' unit tests are. A GameTest class is picked by what
it names instead, for the files changed since this branch left dev (or main, for a fix to a release; committed,
staged, unstaged and new):
  - it changed itself, or a helper of src/gametest it names changed (GT, Keys, FlintCount, ...);
  - its compiled code names a changed class of the mod (before a compile: the class's simple name in its source);
  - it names a class of the same package as a changed class: the changed system's tests (a change to
    com/mcremix/kiln/KilnProcessing.java picks every GameTest class that names anything in com.mcremix.kiln);
  - it names a changed resource: its path, or its name as an id ("esoterra_core:kiln_bricks", "block/kiln_bricks").
The plan lists the changed files no GameTest names (client code, Ponder scenes, art): look at those another way, or
name tests with --tests. When tools/gen_assets.py or the resources it owns changed, --gen-check (on by default then)
runs the generator in a scratch copy and lists every file it would write differently: hand edits it would wipe, or a
generator change not yet run.

Usage (from the repo root or anywhere):
  python3 tools/quicktest.py                  pick the GameTests, run them (runGameTestServer -Pgametests=...)
  python3 tools/quicktest.py --plan           only show the pick and why
  python3 tools/quicktest.py --since REF      changes since REF instead of since this branch left dev (or main)
  python3 tools/quicktest.py --files A B      as if A and B had changed (repo-relative paths)
  python3 tools/quicktest.py --tests 'Kiln*' FlintTests.flintKnaps   these (simple class names, Class.method, globs)
  python3 tools/quicktest.py --all            every GameTest (as ./gradlew runGameTestServer)
Options: --companions / --quests / --ae2 (load the companion mods, FTB Quests or Applied Energistics, as -Pcompanions,
  -Pquests and -Pae2 do; the plan says when a picked class checks them), --no-gen-check, --warm (keep a Gradle daemon between runs: about 15 s less each;
  ./gradlew --stop ends it), --gradle-arg ARG (repeatable).
Timing in the cloud (4 cores): two small classes 60 s, KilnTests 92 s, every GameTest 196 s; Gradle and the server's
start are about 50 s of each, the generator check about 70 s (beside the tests).
The tests picked stand on other spots of the test grid than in a whole run, so a test that depends on its spot
(RuinTests across chunk seams) can differ: before a build is handed over, the whole runs still go (docs/BUILD_NOTES.md).
Exit: 0 all passed (or nothing to run), 1 a test or the generator check failed, 2 the tool or the build failed.
"""
import argparse
import fnmatch
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOD_PACKAGE = "com/mcremix/"
MAIN_JAVA, GT_JAVA = "src/main/java/", "src/gametest/java/"
RESOURCES = "src/main/resources/"
GENERATED = ("src/main/resources/assets/", "src/main/resources/data/")   # gen_assets.py and gen_colours.py write here
MAIN_CLASSES = ROOT / "build/classes/java/main"
GT_CLASSES = ROOT / "build/classes/java/gametest"
RUN_LOG = ROOT / "build/quicktest/last-run.log"
BASE_BRANCHES = ("origin/dev", "dev", "origin/main", "main")   # work branches from dev, a fix to a release from main
COMPANION_CLASSES = {"CompanionTests"}       # their generated checks need -Pcompanions
QUEST_CLASSES = {"QuestBookTests"}           # FTB Quests itself is only there with -Pquests
AE2_CLASSES = {"EnergisticsTests"}           # Applied Energistics itself is only there with -Pae2


def say(*a):
    print(*a, flush=True)


def rel(p):
    return Path(p).resolve().relative_to(ROOT).as_posix()


# ---------------------------------------------------------------------------------------------------- git
def git(*args):
    r = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True)
    if r.returncode != 0:
        raise RuntimeError(f"git {' '.join(args)}: {r.stderr.strip()}")
    return r.stdout


def merge_base(ref=None):
    """The commit the changes are counted from, and what it is: REF itself if given, else where this branch left dev,
    or main for a fix to a release: of the merge bases with those branches, the nearest (fewest commits behind HEAD;
    on a tie dev's)."""
    if ref:
        return git("rev-parse", "--verify", ref + "^{commit}").strip(), ref
    best = None
    for b in BASE_BRANCHES:
        r = subprocess.run(["git", "merge-base", "HEAD", b], cwd=ROOT, capture_output=True, text=True)
        if r.returncode != 0:
            continue
        base = r.stdout.strip()
        ahead = int(git("rev-list", "--count", base + "..HEAD").strip())
        if best is None or ahead < best[0]:
            best = (ahead, base, b.split("/")[-1])
    if best is None:
        raise RuntimeError("no dev or main branch to compare with (a shallow clone? git fetch --depth=50 origin dev):"
                           " give --since")
    return best[1], "where this branch left " + best[2]


def changed_files(base):
    out = set(git("diff", "--name-only", "--no-renames", base).split())
    out |= set(git("ls-files", "--others", "--exclude-standard").split())
    return sorted(f for f in out if f)


# ---------------------------------------------------------------------------------------------------- sources
class Source:
    """A source file of src/gametest: its class, whether it holds GameTests, its capitalised words and its strings."""

    def __init__(self, path):
        self.path = path
        self.fqn = path[len(GT_JAVA):-len(".java")].replace("/", ".")
        self.simple = self.fqn.rsplit(".", 1)[-1]
        text = (ROOT / path).read_text(encoding="utf-8", errors="replace")
        code = re.sub(r"/\*.*?\*/|//[^\n]*", " ", text, flags=re.S)
        self.tests = "@GameTestHolder" in code
        self.words = set(re.findall(r"\b[A-Z][A-Za-z0-9_]*\b", code))
        self.strings = re.findall(r'"((?:[^"\\\n]|\\.)*)"', text)


def gametest_sources():
    return {s.fqn: s for s in (Source(rel(p)) for p in sorted((ROOT / GT_JAVA).rglob("*.java")))}


def read_class(data):
    """(this class's VM name, its SourceFile, the mod classes its constant pool names), from a class file's bytes."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        return None
    u2 = lambda i: struct.unpack_from(">H", data, i)[0]
    u4 = lambda i: struct.unpack_from(">I", data, i)[0]
    count, i, idx = u2(8), 10, 1
    utf8, class_ref = {}, {}
    while idx < count:
        tag = data[i]
        if tag == 1:
            n = u2(i + 1)
            utf8[idx] = data[i + 3:i + 3 + n].decode("utf-8", "replace")
            i += 3 + n
        elif tag == 7:
            class_ref[idx] = u2(i + 1)
            i += 3
        elif tag in (8, 16, 19, 20):
            i += 3
        elif tag == 15:
            i += 4
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            i += 5
        elif tag in (5, 6):
            i += 9
            idx += 1
        else:
            return None
        idx += 1
    this = utf8.get(class_ref.get(u2(i + 2)), "")
    i += 6
    i += 2 + 2 * u2(i)
    for _ in range(2):
        n = u2(i)
        i += 2
        for _ in range(n):
            a = u2(i + 6)
            i += 8
            for _ in range(a):
                i += 6 + u4(i + 2)
    source = None
    for _ in range(u2(i)):
        if utf8.get(u2(i + 2)) == "SourceFile":
            source = utf8.get(u2(i + 8))
        i += 6 + u4(i + 4)
    refs = set()
    for s in utf8.values():
        if MOD_PACKAGE in s:
            refs.update(re.findall(r"com/mcremix/[A-Za-z0-9_/$]+", s))
    refs.discard(this)
    return this, source, refs


class ClassIndex:
    """The compiled classes of main and gametest: each class's source file, and the classes each source file names."""

    def __init__(self):
        self.source_of, self.names = {}, {}
        self.ok = MAIN_CLASSES.is_dir() and GT_CLASSES.is_dir()
        for root, java in ((MAIN_CLASSES, MAIN_JAVA), (GT_CLASSES, GT_JAVA)):
            if not root.is_dir():
                continue
            for p in root.rglob("*.class"):
                got = read_class(p.read_bytes())
                if not got:
                    continue
                this, source, refs = got
                pkg = this.rsplit("/", 1)[0] if "/" in this else ""
                src = f"{java}{pkg}/{source}" if source else f"{java}{this.split('$')[0]}.java"
                self.source_of[this] = src
                self.names.setdefault(src, set()).update(refs)

    def file_of(self, vm):
        if vm in self.source_of:
            return self.source_of[vm]
        top = vm.split("$")[0]
        for java in (MAIN_JAVA, GT_JAVA):
            if (ROOT / f"{java}{top}.java").is_file():
                return f"{java}{top}.java"
        return None

    def files_named_by(self, src):
        return {f for f in (self.file_of(c) for c in self.names.get(src, ())) if f and f != src}


def package_of(path):
    """com/mcremix/kiln for src/main/java/com/mcremix/kiln/KilnBlock.java."""
    return path[len(MAIN_JAVA):].rsplit("/", 1)[0]


def resource_hits(src, changed_res):
    """The changed resources a GameTest class names: a path that ends with one of its strings (with a file name before
    the extension), or, for a file under src/main/resources, the file's name (without a numbered variant) as an id or a
    part of one in a string without spaces (messages are not ids)."""
    hits = []
    strings = [t.strip() for t in src.strings if len(t.strip()) >= 4]
    for f in changed_res:
        under = f[len(RESOURCES):] if f.startswith(RESOURCES) else f
        stem = re.sub(r"(_\d+)?(\.png\.mcmeta|\.\w+)$", "", under.rsplit("/", 1)[-1])
        for t in strings:
            named = re.search(r"\w{2,}\.(json|png|py|ogg|nbt|mcmeta|toml|txt|snbt)$", t)
            if named and (f.endswith("/" + t) or under == t or f == t):
                hits.append(f)
                break
            if f.startswith(RESOURCES) and len(stem) >= 4 and " " not in t \
                    and re.search(r"(^|[/:_.])" + re.escape(stem) + r"($|[/:_.])", t):
                hits.append(f)
                break
    return hits


# ---------------------------------------------------------------------------------------------------- picking
class Pick:
    def __init__(self):
        self.why = {}

    def add(self, fqn, reason):
        self.why.setdefault(fqn, [])
        if reason not in self.why[fqn]:
            self.why[fqn].append(reason)


def pick_tests(sources, index, changed):
    pick = Pick()
    tests = {f: s for f, s in sources.items() if s.tests}
    helpers = {s.path: s for s in sources.values() if not s.tests}
    changed_set = set(changed)
    main_java = [f for f in changed if f.startswith(MAIN_JAVA) and f.endswith(".java")]
    changed_helpers = [f for f in changed if f in helpers]
    changed_res = [f for f in changed if not f.endswith(".java")]
    packages = {}
    for f in main_java:
        packages.setdefault(package_of(f), []).append(f)
    named_any = set()
    for fqn, s in tests.items():
        if s.path in changed_set:
            pick.add(fqn, "the test changed")
        if index.ok and s.path in index.names:
            files = index.files_named_by(s.path)
        else:                                               # before a compile: the simple names in its source
            files = {f for f in main_java + changed_helpers if Path(f).stem in s.words}
        direct = sorted(files & set(main_java))
        if direct:
            pick.add(fqn, "names " + ", ".join(Path(f).stem for f in direct[:3]) + (" ..." if len(direct) > 3 else ""))
            named_any.update(direct)
        helper = sorted(files & set(changed_helpers))
        if helper:
            pick.add(fqn, "uses " + ", ".join(Path(f).stem for f in helper))
            named_any.update(helper)
        named_pkgs = {package_of(f) for f in files if f.startswith(MAIN_JAVA)} if index.ok and s.path in index.names \
            else set()
        same = sorted(p for p in named_pkgs if p in packages and not set(packages[p]) <= set(direct))
        if same:
            pick.add(fqn, "names the package of " + ", ".join(Path(f).stem for p in same for f in packages[p]
                                                              if f not in direct)[:80])
            named_any.update(f for p in same for f in packages[p])
        hits = resource_hits(s, changed_res)
        if hits:
            pick.add(fqn, "reads " + ", ".join(Path(f).name for f in hits[:3]) + (" ..." if len(hits) > 3 else ""))
            named_any.update(hits)
    unseen = [f for f in changed if f not in named_any and f not in {s.path for s in tests.values()}
              and (f.startswith((MAIN_JAVA, RESOURCES)) or f in helpers)]
    return pick, unseen


def check_generated(changed):
    """When tools/ or the assets and data changed: run tools/gen_assets.py in a scratch copy (tools/, the resources and
    the Gradle files copied, the Java read where it is: Ponder text comes from the scene classes) and list every file
    under assets/ and data/ it would write differently or remove."""
    gen = ROOT / "tools/gen_assets.py"
    if not gen.is_file() or not any(f.startswith("tools/") or f.startswith(GENERATED) for f in changed):
        return None
    t0 = time.time()
    with tempfile.TemporaryDirectory(prefix="quicktest-gen-") as tmp:
        t = Path(tmp)
        shutil.copytree(ROOT / "tools", t / "tools", ignore=shutil.ignore_patterns("__pycache__"))
        shutil.copytree(ROOT / RESOURCES, t / RESOURCES)
        for f in ("gradle.properties", "build.gradle", "settings.gradle"):
            if (ROOT / f).is_file():
                shutil.copy2(ROOT / f, t / f)
        os.symlink(ROOT / MAIN_JAVA, t / MAIN_JAVA.rstrip("/"))
        r = subprocess.run([sys.executable, str(t / "tools/gen_assets.py")], cwd=t, capture_output=True,
                           text=True)
        if r.returncode != 0:
            return ["gen_assets.py failed:"] + (r.stdout + r.stderr).strip().splitlines()[-12:]
        diffs = []
        for top in GENERATED:
            a, b = ROOT / top, t / top
            names = {p.relative_to(a).as_posix() for p in a.rglob("*") if p.is_file()} if a.is_dir() else set()
            names |= {p.relative_to(b).as_posix() for p in b.rglob("*") if p.is_file()} if b.is_dir() else set()
            for n in sorted(names):
                pa, pb = a / n, b / n
                if not pb.exists():
                    diffs.append(f"removes   {top}{n}")
                elif not pa.exists():
                    diffs.append(f"adds      {top}{n}")
                elif pa.read_bytes() != pb.read_bytes():
                    diffs.append(f"rewrites  {top}{n}")
    say(f"(generator check took {time.time() - t0:.0f} s)")
    return diffs


# ---------------------------------------------------------------------------------------------------- running
INTERESTING = re.compile(r"> Task :(compileJava|compileGametestJava|runGameTestServer)\b|BUILD (SUCCESSFUL|FAILED)|"
                         r"\[quick tests\]|GAME TESTS COMPLETE|required tests (passed|failed)|tests? failed|"
                         r"failed!|Exception in|Error:|error:")
NOISE = re.compile(r"Fernflower could not be loaded|powergridNative")   # harmless in every dev run: not shown


def run_gametests(patterns, args):
    gradlew = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    cmd = [str(gradlew), "--console=plain", "runGameTestServer"]
    if patterns is not None:
        cmd.append("-Pgametests=" + ",".join(patterns))
    if args.companions:
        cmd.append("-Pcompanions")
    if args.quests:
        cmd.append("-Pquests")
    if args.ae2:
        cmd.append("-Pae2")
    if args.warm:
        cmd.append("--daemon")
    cmd += args.gradle_arg
    say("\n$ " + " ".join(c if len(c) < 120 else c[:117] + "..." for c in cmd[1:]) + f"   (full log {rel(RUN_LOG)})")
    RUN_LOG.parent.mkdir(parents=True, exist_ok=True)
    t0 = time.time()
    summary, failures = [], []
    with open(RUN_LOG, "w", encoding="utf-8") as log:
        p = subprocess.Popen([cmd[0]] + cmd[1:], cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
                             errors="replace")
        for line in p.stdout:
            log.write(line)
            s = line.rstrip()
            if INTERESTING.search(s) and not NOISE.search(s):
                say("  " + (s if len(s) < 220 else s[:217] + "..."))
            if "GAME TESTS COMPLETE" in s or "required tests" in s:
                summary.append(s)
            if "failed!" in s:
                failures.append(s)
        rc = p.wait()
    return rc, time.time() - t0, summary, failures


# ---------------------------------------------------------------------------------------------------- main
def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0], formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--plan", action="store_true", help="only show the pick")
    ap.add_argument("--since", metavar="REF", help="changes since REF (default: where this branch left dev or main)")
    ap.add_argument("--files", nargs="+", metavar="PATH", help="as if these files had changed")
    ap.add_argument("--tests", nargs="+", metavar="GLOB", help="these GameTest classes (simple names, Class.method, globs)")
    ap.add_argument("--all", action="store_true", help="every GameTest")
    ap.add_argument("--companions", action="store_true", help="load the companion mods too (-Pcompanions)")
    ap.add_argument("--quests", action="store_true", help="load FTB Quests too (-Pquests)")
    ap.add_argument("--ae2", action="store_true", help="load Applied Energistics too (-Pae2)")
    ap.add_argument("--no-gen-check", action="store_true", help="skip the generator check")
    ap.add_argument("--warm", action="store_true", help="keep a Gradle daemon for the next run (./gradlew --stop ends it)")
    ap.add_argument("--gradle-arg", action="append", default=[], metavar="ARG", help="pass ARG to Gradle")
    args = ap.parse_args(argv)

    sources = gametest_sources()
    tests = {f: s for f, s in sources.items() if s.tests}
    if args.files:
        changed, note = sorted(set(args.files)), f"As if changed ({len(args.files)}):"
    else:
        try:
            base, since = merge_base(args.since)
        except RuntimeError as e:
            say(str(e))
            return 2
        changed = changed_files(base)
        note = f"{len(changed)} files changed since {base[:7]}" + ("" if args.since else f" ({since})") + ":"

    patterns, pick, unseen = None, Pick(), []
    if args.all:
        say("Every GameTest.")
    elif args.tests:
        patterns = list(args.tests)
        classes = sorted(s.simple for s in tests.values())
        missing = [t for t in patterns if not any(fnmatch.fnmatchcase(c, t.rsplit(".", 1)[0]) for c in classes)]
        if missing:                                      # before Gradle starts: the server would stop on no tests
            say(f"No GameTest class matches {', '.join(missing)}: name classes by their simple names, such as "
                + ", ".join(classes[:4]) + f" (all {len(classes)} are in {GT_JAVA}).")
            return 2
        say("GameTests: " + ", ".join(patterns))
    else:
        say(note)
        for f in changed[:25]:
            say("  " + f)
        if len(changed) > 25:
            say(f"  ... and {len(changed) - 25} more")
        index = ClassIndex()
        if not index.ok:
            say("(no compiled classes yet: picking by the names in the sources; ./gradlew compileGametestJava first "
                "picks by what the code really names)")
        pick, unseen = pick_tests(sources, index, changed)
        if pick.why:
            rows = sorted((tests[f].simple, "; ".join(w)) for f, w in pick.why.items())
            width = max(len(r[0]) for r in rows)
            say(f"\nGameTest classes to run ({len(rows)} of {len(tests)}):")
            for simple, why in rows:
                say(f"  {simple.ljust(width)}  {why}")
            patterns = [r[0] for r in rows]
        else:
            say("\nNo GameTest class touches these changes.")
        if unseen:
            say("No GameTest names: " + ", ".join(Path(f).name for f in unseen[:12]) + (" ..." if len(unseen) > 12 else ""))
        picked = {tests[f].simple for f in pick.why}
        if picked & COMPANION_CLASSES and not args.companions:
            say("CompanionTests checks the companion mods only when they are loaded: --companions loads them.")
        if picked & QUEST_CLASSES and not args.quests:
            say("QuestBookTests checks the book against FTB Quests only with --quests.")
        if picked & AE2_CLASSES and not args.ae2:
            say("EnergisticsTests checks Applied Energistics' recipes and meteorites only with --ae2.")
        build = [f for f in changed if f in ("build.gradle", "settings.gradle") or f.startswith("gradle/")]
        if build:
            say(f"Note: the build changed ({', '.join(build)}); a dependency change can touch any test: --all.")

    gen_wanted = not args.no_gen_check and not (args.all or args.tests) and \
        any(f.startswith("tools/") or f.startswith(GENERATED) for f in changed)
    if args.plan:
        if gen_wanted:
            say("\nThe run also checks (about a minute, beside the tests) that tools/gen_assets.py writes exactly the "
                "repo's assets and data.")
        return 0
    gen = []
    worker = threading.Thread(target=lambda: gen.append(check_generated(changed))) if gen_wanted else None
    if worker:
        worker.start()
    rc, summary = 0, ["(no GameTest to run)"]
    if args.all or patterns:
        rc, secs, summary, failures = run_gametests(None if args.all else patterns, args)
        say(f"\nRan in {secs:.0f} s (Gradle and the server's start included).")
        for line in summary[-3:]:
            say("  " + line.split("]: ", 1)[-1])
        if failures:
            say(f"{len(failures)} failed:")
            for line in failures[:20]:
                say("  " + line.split("]: ", 1)[-1][:300])
    failed = False
    if worker:
        worker.join()
        diffs = gen[0] if gen else ["the generator check did not finish"]
        if diffs:
            failed = True
            say(f"\nGenerator check: tools/gen_assets.py would change {len(diffs)} files (hand edits it wipes, or a "
                "generator change not yet run):")
            for line in diffs[:25]:
                say("  " + line)
            if len(diffs) > 25:
                say(f"  ... and {len(diffs) - 25} more")
        else:
            say("\nGenerator check: tools/gen_assets.py writes exactly the repo's assets and data.")
    if rc != 0:
        if not summary:
            say("The run did not finish its tests: see " + rel(RUN_LOG))
            return 2
        return 1
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
