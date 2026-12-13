#!/usr/bin/env bash
set -euo pipefail
# Only publishable mobile config belongs here. Never use a Supabase service key.
set -a
url=${SUPABASE_URL:-}
key=${SUPABASE_ANON_KEY:-}
source ci/public.env
if [[ -n $url || -n $key ]]; then
  : "${key:?Configure both Supabase variables}" "${url:?Configure both Supabase variables}"
  SUPABASE_URL=$url
  SUPABASE_ANON_KEY=$key
fi
set +a
python3 - <<'PY'
import base64, json, os, pathlib
key = os.environ["SUPABASE_ANON_KEY"]
if not key.startswith("sb_publishable_"):
    assert json.loads(base64.urlsafe_b64decode(key.split('.')[1] + "==="))['role'] == 'anon', "Use a public client key"
assert os.environ["SUPABASE_URL"].startswith("https://")
settings = {k: os.environ.get(k) or "UNCONFIGURED" for k in ("SUPABASE_URL", "SUPABASE_ANON_KEY", "ROUTING_API_URL")}
assert all(not any(c in v for c in "\r\n") for v in settings.values())
pathlib.Path(".env").write_text("".join(f"{k}={v}\n" for k,v in settings.items()))
encoded = os.getenv("FIREBASE_GOOGLE_SERVICES_JSON_B64")
raw = base64.b64decode(encoded) if encoded else pathlib.Path("ci/firebase-android.json").read_bytes()
clients = {c['client_info']['android_client_info']['package_name'] for c in json.loads(raw)['client']}
for module, suffix in [('app','customer'),('partner','partner'),('admin','admin')]:
    assert f'in.bwrcart.app.{suffix}' in clients, f'Missing Firebase Android client for {module}'
    pathlib.Path(module, 'google-services.json').write_bytes(raw)
PY
