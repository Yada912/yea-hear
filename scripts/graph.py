"""Rebuilds graphify-out, links D*/R* notes and backticked symbols, then exports HTML + Wiki.

graphify already extracts Markdown heading nodes and links some code references. This script
reuses those existing heading nodes to add deterministic `affects` links between D*/R* entries
and `documents` links from doc sections to backticked code symbols.

Run from anywhere: py -3 scripts/graph.py
"""
import json
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GRAPH = ROOT / "graphify-out" / "graph.json"
DOCS_TO_PARSE = ("DECISIONS.md", "RESEARCH.md", "ARCHITECTURE.md", "DESIGN_SYSTEM.md")


def graphify(*args: str) -> None:
    env = {**os.environ, "PYTHONIOENCODING": "utf-8"}
    subprocess.run([sys.executable, "-m", "graphify", *args], cwd=ROOT, env=env, check=True)


def main() -> None:
    graphify("update", ".", "--force")
    graph = json.loads(GRAPH.read_text(encoding="utf-8"))

    # Index existing code/doc symbols by exact and short label.
    nodes_by_label: dict[str, list[str]] = {}
    doc_nodes: dict[tuple[str, str], str] = {}
    notes: dict[str, str] = {}
    for n in graph.get("nodes", []):
        label = (n.get("label") or "").strip()
        src_file = (n.get("source_file") or "").replace("\\", "/")
        if label:
            nodes_by_label.setdefault(label, []).append(n["id"])
            short = label.split(".")[-1].split("(")[0].strip()
            if short and short != label:
                nodes_by_label.setdefault(short, []).append(n["id"])
        if src_file.startswith("docs/") and src_file.endswith(".md") and label:
            doc_name = src_file.split("/", 1)[1]
            doc_nodes[(doc_name, label)] = n["id"]
            if doc_name in ("DECISIONS.md", "RESEARCH.md"):
                match = re.match(r"([DR]\d+)\b", label)
                if match:
                    notes[match[1]] = n["id"]

    existing_links = {(l["source"], l["target"]) for l in graph.get("links", [])}
    added_links = 0

    def add_link(src: str, dst: str, relation: str, source_file: str) -> None:
        nonlocal added_links
        if src == dst or (src, dst) in existing_links:
            return
        graph["links"].append({
            "source": src,
            "target": dst,
            "relation": relation,
            "confidence": "EXTRACTED",
            "confidence_score": 1,
            "source_file": source_file,
            "weight": 1,
            "_origin": "notes",
        })
        existing_links.add((src, dst))
        added_links += 1

    for doc_name in DOCS_TO_PARSE:
        path = ROOT / "docs" / doc_name
        if not path.exists():
            continue
        text = path.read_text(encoding="utf-8")
        for chunk in re.split(r"^## ", text, flags=re.M)[1:]:
            lines = chunk.splitlines()
            if not lines:
                continue
            heading = lines[0].strip()
            body = "\n".join(lines[1:])
            src_id = doc_nodes.get((doc_name, heading))
            if not src_id:
                continue
            self_key = None
            if doc_name in ("DECISIONS.md", "RESEARCH.md"):
                m = re.match(r"([DR]\d+)\b", heading)
                self_key = m[1] if m else None
            for target_key in set(re.findall(r"\b[DR]\d+\b", body)):
                if target_key != self_key and target_key in notes:
                    add_link(src_id, notes[target_key], "affects", f"docs/{doc_name}")
            for sym in set(re.findall(r"`([A-Z][A-Za-z0-9_]+)`", body)):
                for target_id in nodes_by_label.get(sym, []):
                    add_link(src_id, target_id, "documents", f"docs/{doc_name}")

    GRAPH.write_text(json.dumps(graph, ensure_ascii=False, indent=1), encoding="utf-8")
    graphify("cluster-only", ".", "--no-label")
    graphify("export", "html")
    graphify("export", "wiki")
    print(f"Added {added_links} doc/decision/research/symbol links across {len(notes)} D*/R* notes.")


if __name__ == "__main__":
    main()
