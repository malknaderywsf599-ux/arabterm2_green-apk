#!/usr/bin/env python3
"""Applies ArabTerm changes to a checked-out termux-app tree. Usage: patch.py <termux-app-dir>
Every step is fail-soft: if upstream changed, the build still produces a plain working Termux APK."""
import pathlib, re, shutil, sys

root = pathlib.Path(sys.argv[1]).resolve()
here = pathlib.Path(__file__).resolve().parent
main = root / "app" / "src" / "main"
problems = []

def ok(m): print("OK   ", m)
def warn(m):
    problems.append(m); print("WARN ", m)
    print(f"::warning::{m}")

# 1) bundled files -> APK assets, plus the extractor class
try:
    dst = main / "assets" / "arabterm"
    dst.mkdir(parents=True, exist_ok=True)
    for f in (here / "assets").iterdir():
        shutil.copy2(f, dst / f.name)
    jdir = main / "java" / "com" / "termux" / "app"
    if not jdir.is_dir(): raise FileNotFoundError(str(jdir))
    shutil.copy2(here / "ArabTermFirstRun.java", jdir / "ArabTermFirstRun.java")
    ok("assets + ArabTermFirstRun.java copied")
except Exception as e:
    warn(f"could not add assets/extractor: {e}")

# 2) call the extractor from TermuxActivity.onCreate (first super.onCreate only)
try:
    act = main / "java" / "com" / "termux" / "app" / "TermuxActivity.java"
    s = act.read_text(encoding="utf-8")
    anchor = "super.onCreate(savedInstanceState);"
    call = "\n        try { ArabTermFirstRun.run(this); } catch (Throwable ignored) { }"
    if "ArabTermFirstRun.run" in s:
        ok("hook already present")
    elif anchor in s:
        act.write_text(s.replace(anchor, anchor + call, 1), encoding="utf-8")
        ok("hook inserted in TermuxActivity.onCreate")
    else:
        warn("anchor 'super.onCreate(savedInstanceState);' not found; first-run setup will not auto-start (use the one-line setup from the README)")
except Exception as e:
    warn(f"could not patch TermuxActivity: {e}")

# 3) app name shown on the launcher
try:
    changed = 0
    for sx in (main / "res").glob("values*/strings.xml"):
        t = sx.read_text(encoding="utf-8")
        n = re.sub(r'(<string name="application_name"[^>]*>)Termux(</string>)', r"\1عرب تيرم\2", t)
        if n != t:
            sx.write_text(n, encoding="utf-8"); changed += 1
    ok("app name set to عرب تيرم") if changed else warn("application_name string not found; app keeps the name Termux")
except Exception as e:
    warn(f"could not rename app: {e}")

print(f"\nDone with {len(problems)} warning(s).")
