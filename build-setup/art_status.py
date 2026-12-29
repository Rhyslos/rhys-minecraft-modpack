"""Counts how many placeholder textures have been replaced, and writes ART.md. Run from anywhere: python3 build-setup/art_status.py"""
from pathlib import Path

repo = Path(__file__).resolve().parent.parent
lines = ["# Art progress", "", "Made by `build-setup/art_status.py`. Don't edit it by hand.", ""]
for folder in sorted(repo.glob("*/placeholder-textures")):
    mod = folder.parent
    names = sorted(p.relative_to(folder).as_posix() for p in folder.rglob("*.png"))
    done = [n for n in names if (mod / "textures" / n).exists()]
    lines += [f"## {mod.name}", "", f"**{len(done)} of {len(names)}** placeholder textures replaced.", ""]
    lines += [f"- [{'x' if n in done else ' '}] `{n}`" for n in names] + [""]
(repo / "ART.md").write_text("\n".join(lines))
