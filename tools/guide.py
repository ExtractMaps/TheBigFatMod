"""Writes the pages of the guide tablet from the words of the wiki. resources.py calls this."""
import html
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "wiki"))
sys.dont_write_bytecode = True
import content  # noqa: E402

# Pages about the wiki itself.
SKIPPED = {"progression", "coming-next"}


def plain(text, names):
    text = re.sub(r"\[\[([\w-]+)\]\]", lambda m: names.get(m[1], m[1].replace("_", " ").title()), text)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", "", text))).strip()


def guides(names):
    source = (ROOT / "wiki/src/guides.js").read_text()
    for match in re.finditer(r"\{id: '([^']+)', n: '([^']+)', i: '([^']+)', line: '((?:[^'\\]|\\.)*)', body: `(.*?)`\}", source, re.S):
        id, name, icon, line, body = match.groups()
        if id in SKIPPED:
            continue
        parts = [["p", plain(line, names)]]
        body = re.sub(r"<figure.*?</figure>|\{\{.*?\}\}", "", body, flags=re.S)
        for row in re.finditer(r"<(h2|h3|p|li|tr)\b[^>]*>(.*?)</\1>", body, re.S):
            kind, inner = row.groups()
            if kind == "tr":
                cells = [plain(cell, names) for cell in re.findall(r"<td[^>]*>(.*?)</td>", inner, re.S)]
                if len(cells) > 1:
                    parts.append(["i", f"{cells[0]}: {'. '.join(cells[1:])}"])
            elif words := plain(inner, names):
                parts.append([{"h2": "h", "h3": "h", "p": "p", "li": "i"}[kind], words])
        yield {"id": "guide-" + id, "name": name, "icon": icon, "parts": parts}


def pages(names):
    for group in content.GROUPS:
        for id, (where, line, text, facts, _, _) in content.P.items():
            if where != group:
                continue
            parts = [["p", plain(line, names)], *(["p", plain(t, names)] for t in text)]
            if facts:
                parts += [["h", "Facts"], *(["i", f"{k}: {plain(v, names)}"] for k, v in facts)]
            if id in content.FOUND:
                parts += [["h", "Where to find it"], ["p", plain(content.FOUND[id], names)]]
            yield {"id": id, "icon": id, "parts": parts}


def write(assets, lang):
    names = {key.split(".")[2]: name for key, name in lang.items() if key.startswith(("item.bigfatmod.", "block.bigfatmod.")) and key.count(".") == 2}
    found = [*guides(names), *pages(names)]
    (assets / "guide.json").write_text(json.dumps(found, ensure_ascii=False, separators=(",", ":")).replace('},{"id"', '},\n{"id"') + "\n")
