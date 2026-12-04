#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ ! -f .release/signing.properties ]] && [[ -z "${PELOGRAPH_KEYSTORE:-}" || -z "${PELOGRAPH_STORE_PASSWORD:-}" || -z "${PELOGRAPH_KEY_ALIAS:-}" || -z "${PELOGRAPH_KEY_PASSWORD:-}" ]]; then
  echo 'Configure release signing before building; see docs/RELEASING.md.' >&2
  exit 1
fi
./scripts/test-core.sh
# Never package a signed APK left behind by a previous build.
rm -f app/build/outputs/apk/release/app-release.apk
./gradlew --no-daemon :app:assembleRelease :app:lintRelease
release_apk=app/build/outputs/apk/release/app-release.apk
if [[ ! -f "$release_apk" ]]; then
  echo 'No signed release APK. Configure signing first; see docs/RELEASING.md.' >&2
  exit 1
fi
mkdir -p dist
cp "$release_apk" dist/PeloGraph-0.1.0-beta.2.apk
python3 - <<'PY'
from pathlib import Path
import hashlib
p=Path('dist/PeloGraph-0.1.0-beta.2.apk')
Path('dist/SHA256SUMS').write_text(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.name+'\n')
PY
printf 'Release output: dist/PeloGraph-0.1.0-beta.2.apk\n'
