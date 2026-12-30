import re
import sys
import xml.etree.ElementTree as ET

# Prints the centre of the first node whose text (or content description) matches,
# so the CI script can tap a real UI element instead of guessing coordinates.
if len(sys.argv) < 3:
    sys.exit(0)
path, want = sys.argv[1], sys.argv[2]
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(0)
for node in root.iter('node'):
    text = (node.get('text') or '').strip()
    desc = (node.get('content-desc') or '').strip()
    if text == want or desc == want or (want and want in text) or (want and want in desc):
        bounds = re.findall(r'\d+', node.get('bounds', ''))
        if len(bounds) == 4:
            print((int(bounds[0]) + int(bounds[2])) // 2, (int(bounds[1]) + int(bounds[3])) // 2)
            break
