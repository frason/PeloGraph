#!/usr/bin/env python3
"""Create a local release identity once. Never print or overwrite credentials."""
import os
from pathlib import Path
import secrets
import subprocess

root = Path(__file__).resolve().parents[1]
private = root / '.release'
private.mkdir(mode=0o700, exist_ok=True)
private.chmod(0o700)
keystore = private / 'pelograph-release.p12'
config = private / 'signing.properties'
if keystore.exists() or config.exists():
    raise SystemExit('Signing material already exists; refusing to overwrite it.')
password = secrets.token_urlsafe(48)
env = os.environ.copy()
env['PELOGRAPH_NEW_KEY_PASSWORD'] = password
subprocess.run([
    'keytool', '-genkeypair', '-keystore', str(keystore), '-storetype', 'PKCS12',
    '-alias', 'pelograph', '-keyalg', 'RSA', '-keysize', '3072', '-validity', '10950',
    '-dname', 'CN=PeloGraph Release', '-storepass:env', 'PELOGRAPH_NEW_KEY_PASSWORD',
    '-keypass:env', 'PELOGRAPH_NEW_KEY_PASSWORD',
], env=env, check=True)
keystore.chmod(0o600)
content = (
    'PELOGRAPH_KEYSTORE=.release/pelograph-release.p12\n'
    f'PELOGRAPH_STORE_PASSWORD={password}\n'
    'PELOGRAPH_KEY_ALIAS=pelograph\n'
    f'PELOGRAPH_KEY_PASSWORD={password}\n'
)
fd = os.open(config, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
with os.fdopen(fd, 'w') as f:
    f.write(content)
print('Release identity created in .release/. Back up both files securely; never commit them.')
