#!/usr/bin/env python3
"""Static safety and completeness checks for the HÉCATE PET storefront/demo."""
from pathlib import Path
from html.parser import HTMLParser
import re
import json

ROOT = Path(__file__).resolve().parents[1]
STORE = ROOT / "storefront"

class MarkupCheck(HTMLParser):
    def __init__(self):
        super().__init__()
        self.ids = set()
        self.scripts = []
        self.links = []
    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if "id" in attrs:
            if attrs["id"] in self.ids:
                raise AssertionError(f"Duplicate HTML id: {attrs['id']}")
            self.ids.add(attrs["id"])
        if tag == "script" and attrs.get("src"):
            self.scripts.append(attrs["src"])
        if tag == "link" and attrs.get("href"):
            self.links.append(attrs["href"])

def main():
    for name in ("index.html", "jugar.html", "styles.css", "app.js"):
        path = STORE / name
        assert path.is_file() and path.stat().st_size > 100, f"Missing/empty {path}"
    html = (STORE / "index.html").read_text(encoding="utf-8")
    parser = MarkupCheck()
    parser.feed(html)
    assert "cartDrawer" in parser.ids and "progressDemo" in parser.ids
    assert any(Path(src).name == "app.js" for src in parser.scripts) and any(Path(href).name == "styles.css" for href in parser.links)

    js = (STORE / "app.js").read_text(encoding="utf-8")
    assert '"pass-premium": ""' in js, "Premium checkout must remain disabled until a real provider is configured"
    assert "Pago desactivado" in js, "Unconfigured checkout must show a safe message"
    assert "setCart" in js and "renderCart" in js and "renderRewards" in js
    assert "renderDiamondRoster" in js and "../data/diamond-gods-deck.json" in js
    assert "textContent=god.name" in js, "God names must be inserted as text, not executable HTML"
    assert "diamondRoster" in parser.ids, "Missing Diamond Gods roster mount point"
    catalog_path = ROOT / "data" / "diamond-gods-deck.json"
    catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
    assert catalog["deckId"] == "gods-diamond"
    assert catalog["acquisition"]["channel"] == "store-only"
    assert catalog["acquisition"]["freeDrops"] is False
    assert len(catalog["gods"]) == 13
    assert all(g["form"] in ("dragon", "wolf") and [e["requiredLevel"] for e in g["evolutions"]] == [30, 60, 90] for g in catalog["gods"])
    assert "pvp=0" in js, "Store rewards must not grant competitive PvP points"

    arena = (STORE / "jugar.html").read_text(encoding="utf-8")
    arena_parser = MarkupCheck()
    arena_parser.feed(arena)
    for element in ("team0", "team1", "attack", "skill", "guard", "switch", "reset", "handoff", "finished"):
        assert element in arena_parser.ids, f"Missing local arena control: {element}"
    assert "Dos personas comparten el dispositivo" in arena
    assert "no es PvP online" in arena
    assert re.search(r"function\s+render\s*\(", arena)
    assert "function normalizeActive(player)" in arena
    assert "normalizeActive(0);normalizeActive(1)" in arena
    assert "if(!target||target.current<=0)return 0" in arena
    print("OK: storefront, 13-god Diamond catalog, three evolutions each, local 3v3 arena and payment safety verified.")

if __name__ == "__main__":
    main()
