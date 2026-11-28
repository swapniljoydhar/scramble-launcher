import sys
import json
import networkx as nx
from graphify.build import build_from_json
from graphify.export import generate_html
from pathlib import Path

extraction = json.loads(Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_extract.json').read_text(encoding='utf-8'))
INPUT_PATH = Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_root').read_text(encoding='utf-8-sig').strip()

G = build_from_json(extraction, root=INPUT_PATH, directed=False)

labels = json.loads(Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_labels.json').read_text(encoding='utf-8'))
analysis = json.loads(Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_analysis.json').read_text(encoding='utf-8'))
communities = {int(k): v for k, v in analysis['communities'].items()}
community_labels = {int(k): v for k, v in labels.items()}

member_counts = {int(k): len(v) for k, v in communities.items()}

success = generate_html(G, communities, r'G:\fs\scramble-launcher\graphify-out\graph.html', community_labels=community_labels, member_counts=member_counts)
print(f'HTML generated: {success}')