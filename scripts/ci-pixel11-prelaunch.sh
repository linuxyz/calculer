#!/usr/bin/env bash
# Force Pixel 11 panel geometry and gesture navigation on the CI AVD.
set -euo pipefail

AVD_NAME="${AVD_NAME:-test}"
CONFIG="${HOME}/.android/avd/${AVD_NAME}.avd/config.ini"
test -f "$CONFIG"

python3 - "$CONFIG" <<'PY'
from pathlib import Path
import sys

path = Path(sys.argv[1])
wanted = {
    "hw.lcd.width": "1080",
    "hw.lcd.height": "2424",
    "hw.lcd.density": "420",
    "hw.lcd.depth": "32",
    "hw.keyboard": "yes",
    "hw.mainKeys": "no",
    "hw.dPad": "no",
    "hw.gpu.enabled": "yes",
    "hw.gpu.mode": "swiftshader_indirect",
    "showDeviceFrame": "no",
}
lines = path.read_text().splitlines()
seen = set()
out = []
for line in lines:
    if "=" not in line or line.lstrip().startswith("#"):
        out.append(line)
        continue
    key = line.split("=", 1)[0].strip()
    if key in wanted:
        out.append(f"{key}={wanted[key]}")
        seen.add(key)
    else:
        out.append(line)
for key, value in wanted.items():
    if key not in seen:
        out.append(f"{key}={value}")
path.write_text("\n".join(out) + "\n")
print(path.read_text())
PY

echo "Pixel 11 AVD config applied to $CONFIG"
