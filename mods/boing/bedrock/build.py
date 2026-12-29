#!/usr/bin/env python3
"""Zips behavior_pack/ into dist/boing.mcaddon. An add-on is just a zip file with a different name."""
import shutil
from pathlib import Path

here = Path(__file__).parent
(here / "dist").mkdir(exist_ok=True)
made = shutil.make_archive(here / "dist" / "boing", "zip", here, "behavior_pack")
print("Built", Path(made).replace(here / "dist" / "boing.mcaddon"))
