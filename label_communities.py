import sys
import json
from graphify.build import build_from_json
from graphify.cluster import score_all
from graphify.analyze import god_nodes, surprising_connections, suggest_questions
from graphify.report import generate
from graphify.export import to_json
from pathlib import Path

extraction = json.loads(Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_extract.json').read_text(encoding='utf-8'))
detection  = json.loads(Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_detect.json').read_text(encoding='utf-8'))
analysis   = json.loads(Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_analysis.json').read_text(encoding='utf-8'))
INPUT_PATH = Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_root').read_text(encoding='utf-8-sig').strip()

G = build_from_json(extraction, root=INPUT_PATH, directed=False)
communities = {int(k): v for k, v in analysis['communities'].items()}
cohesion = {int(k): v for k, v in analysis['cohesion'].items()}
tokens = {'input': extraction.get('input_tokens', 0), 'output': extraction.get('output_tokens', 0)}

# Labels for each community
labels = {
    0: "Compose UI Screens",
    1: "Gate Log DAO",
    2: "Preferences Repository (Proto DataStore)",
    3: "Notification Metadata DAO",
    3: "Notification Metadata DAO",
    4: "Geometry Engine",
    5: "Cooldown DAO",
    6: "Safe Mode & Widget Host",
    7: "App Repository & Dial Mapping",
    8: "App DAO",
    9: "App Repository Implementation",
    10: "Main Activity & Gate Activity",
    11: "Placement & Geometry Models",
    12: "Placement DAO",
    13: "Gate Bottom Sheet Components",
    14: "Scramble Application Lifecycle",
    15: "Home ViewModel",
    16: "Launcher Apps Callback",
    17: "Anchor Row & App Icon",
    18: "Settings Screen",
    19: "Detection Scripts",
    20: "App Drawer",
    21: "Folder Screen",
    22: "Build Config",
    23: "Gradle Wrapper",
    24: "Root Build Config",
    25: "Settings Gradle",
}

# Regenerate questions with real community labels
questions = suggest_questions(G, communities, labels)

report = generate(G, communities, cohesion, labels, analysis['gods'], analysis['surprises'], detection, tokens, INPUT_PATH, suggested_questions=questions)
Path(r'G:\fs\scramble-launcher\graphify-out\GRAPH_REPORT.md').write_text(report, encoding='utf-8')
Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_labels.json').write_text(json.dumps({str(k): v for k, v in labels.items()}, ensure_ascii=False), encoding='utf-8')
wrote = to_json(G, communities, r'G:\fs\scramble-launcher\graphify-out\graph.json', community_labels=labels)
if not wrote:
    print('ERROR: refused to shrink graphify-out/graph.json')
print('Report updated with community labels')