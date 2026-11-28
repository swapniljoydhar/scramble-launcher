import sys
sys.path.insert(0, r'C:\Users\Swapnil Joydhar\.config\kilo\skills\graphify')
from graphify.detect import detect
from pathlib import Path

result = detect(Path(r'G:\fs\scramble-launcher'))
import json
Path(r'G:\fs\scramble-launcher\graphify-out').mkdir(exist_ok=True)
Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_detect.json').write_text(json.dumps(result, ensure_ascii=False), encoding='utf-8')
Path(r'G:\fs\scramble-launcher\graphify-out\.graphify_root').write_text(str(Path(r'G:\fs\scramble-launcher').resolve()), encoding='utf-8')
print(f'Detected {result["total_files"]} files')