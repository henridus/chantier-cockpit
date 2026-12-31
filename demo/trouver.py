"""Finds an element of the screen by its text (uiautomator dump) and prints the "x y" of its centre."""
import re, sys, xml.etree.ElementTree as ET
t = ET.parse(sys.argv[1]); cible = sys.argv[2]; exact = len(sys.argv) < 4
for n in t.iter("node"):
    txt = (n.get("text") or "") + "|" + (n.get("content-desc") or "")
    if (exact and cible in txt.split("|")) or (not exact and cible in txt):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        print((x1 + x2) // 2, (y1 + y2) // 2); break
