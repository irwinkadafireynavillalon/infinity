"""Proveedores externos y bóveda local cifrada; nunca devuelve credenciales."""
from __future__ import annotations
import base64,hashlib,json,os,secrets,tempfile,threading,time
from pathlib import Path
from typing import Any
from urllib.parse import urlencode

VAULT_DIR=Path(os.getenv("INFINITY_VAULT_DIR",Path.home()/".config"/"infinity")).expanduser()
VAULT_FILE=VAULT_DIR/"credentials.enc";KEY_FILE=VAULT_DIR/"vault.key"
_AAD=b"Infinity-Credential-Vault-v1";_LOCK=threading.RLock();_PENDING:dict[str,dict[str,Any]]={}
PROVIDERS=[
 {"id":"google_account","name":"Cuenta Google","auth_method":"oauth_pkce","summary":"Autoriza servicios de Google mediante OAuth.",
  "setup_env":["INFINITY_GOOGLE_CLIENT_ID"],"note":"Google OAuth no habilita Gemini API; requiere una clave Gemini aparte."},
 {"id":"github_account","name":"GitHub","auth_method":"device_oauth","summary":"Vincula GitHub mediante OAuth Device Flow.",
  "setup_env":["INFINITY_GITHUB_CLIENT_ID"],"note":"Empieza con read:user; permisos a repositorios se solicitarán cuando hagan falta."},
 {"id":"openai_api","name":"OpenAI API","auth_method":"api_key","summary":"Clave de proyecto para usar la API de OpenAI.",
  "setup_env":[],"note":"ChatGPT Plus/Pro no entrega saldo API; la API se factura por separado."},
 {"id":"anthropic_api","name":"Anthropic API (Claude)","auth_method":"api_key","summary":"Clave de desarrollador de Claude Console.",
  "setup_env":[],"note":"La suscripción Claude y la API tienen facturación separada."},
 {"id":"gemini_api","name":"Google Gemini API","auth_method":"api_key","summary":"Clave de Google AI Studio.",
  "setup_env":[],"note":"Es independiente del permiso OAuth de Google."},
 {"id":"custom_openai","name":"Otro proveedor compatible","auth_method":"api_key","summary":"Clave de una API compatible con OpenAI.",
  "setup_env":["INFINITY_CUSTOM_API_BASE_URL"],"note":"La URL base se configura en el entorno local."},
 {"id":"supabase","name":"Supabase","auth_method":"environment","summary":"Usa la conexión Supabase ya configurada.",
  "setup_env":["SUPABASE_URL","SUPABASE_KEY"],"note":"No reemplaza ni modifica la conexión existente."}
]


class VaultUnavailable(RuntimeError):pass


def _aesgcm():
    try:
        from cryptography.hazmat.primitives.ciphers.aead import AESGCM
        return AESGCM
    except ImportError as exc:
        raise VaultUnavailable("Falta cryptography. Consulta requirements-integrations.txt; Infinity no guardará claves en texto plano.") from exc


def _key()->bytes:
    VAULT_DIR.mkdir(parents=True,exist_ok=True)
    try:VAULT_DIR.chmod(0o700)
    except OSError:pass
    if KEY_FILE.exists():
        data=KEY_FILE.read_bytes()
        if len(data)!=32:raise VaultUnavailable("La llave local de la bóveda no es válida.")
        return data
    data=secrets.token_bytes(32)
    try:
        fd=os.open(KEY_FILE,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
        with os.fdopen(fd,"wb") as stream:stream.write(data);stream.flush();os.fsync(stream.fileno())
    except FileExistsError:data=KEY_FILE.read_bytes()
    if len(data)!=32:raise VaultUnavailable("No se pudo inicializar la llave local.")
    return data


def _read()->dict[str,Any]:
    if not VAULT_FILE.exists():return {}
    AESGCM=_aesgcm()
    try:
        envelope=json.loads(VAULT_FILE.read_text(encoding="utf-8"))
        plain=AESGCM(_key()).decrypt(base64.b64decode(envelope["nonce"]),base64.b64decode(envelope["ciphertext"]),_AAD)
        value=json.loads(plain.decode("utf-8"));return value if isinstance(value,dict) else {}
    except VaultUnavailable:raise
    except Exception as exc:raise VaultUnavailable("No se pudo descifrar la bóveda; no se sobrescribió.") from exc


def _write(value:dict[str,Any])->None:
    AESGCM=_aesgcm();nonce=secrets.token_bytes(12)
    cipher=AESGCM(_key()).encrypt(nonce,json.dumps(value,ensure_ascii=False).encode("utf-8"),_AAD)
    envelope={"schema_version":1,"algorithm":"AES-256-GCM","nonce":base64.b64encode(nonce).decode(),
              "ciphertext":base64.b64encode(cipher).decode()}
    fd,tmp=tempfile.mkstemp(prefix="credentials.",suffix=".tmp",dir=str(VAULT_DIR))
    try:
        with os.fdopen(fd,"w",encoding="utf-8") as stream:json.dump(envelope,stream);stream.flush();os.fsync(stream.fileno())
        os.chmod(tmp,0o600);os.replace(tmp,VAULT_FILE)
        try:VAULT_FILE.chmod(0o600)
        except OSError:pass
    finally:
        try:os.unlink(tmp)
        except FileNotFoundError:pass


def _provider(pid:str)->dict[str,Any]:
    for item in PROVIDERS:
        if item["id"]==pid:return item
    raise ValueError(f"Proveedor no registrado: {pid}")


def save_credential(pid:str,secret:str,kind:str="api_key")->dict[str,Any]:
    _provider(pid)
    if not isinstance(secret,str) or not secret.strip() or len(secret)>65536:raise ValueError("Credencial vacía o demasiado grande.")
    with _LOCK:
        data=_read();data[pid]={"kind":kind,"secret":secret.strip(),"updated_at":int(time.time())};_write(data)
    return {"provider":pid,"connected":True,"stored":"encrypted_local_vault"}


def get_credential(pid:str)->str|None:
    with _LOCK:
        item=_read().get(pid)
    return item.get("secret") if isinstance(item,dict) else None


def remove_credential(pid:str)->dict[str,Any]:
    _provider(pid)
    with _LOCK:
        data=_read();existed=pid in data;data.pop(pid,None)
        if existed:_write(data)
    return {"provider":pid,"disconnected":existed}


def put_pending(key:str,value:dict[str,Any],expires_at:float)->None:
    with _LOCK:_PENDING[key]={"value":value,"expires_at":expires_at}


def get_pending(key:str)->dict[str,Any]|None:
    with _LOCK:
        item=_PENDING.get(key)
        if not item:return None
        if item["expires_at"]<time.time():_PENDING.pop(key,None);return None
        return dict(item["value"])


def clear_pending(key:str)->None:
    with _LOCK:_PENDING.pop(key,None)


def google_authorization_url()->dict[str,str]:
    client_id=os.getenv("INFINITY_GOOGLE_CLIENT_ID","").strip()
    if not client_id:raise ValueError("Configura INFINITY_GOOGLE_CLIENT_ID localmente.")
    redirect=os.getenv("INFINITY_GOOGLE_REDIRECT_URI","http://127.0.0.1:4445/integrations/google/oauth/callback")
    state=secrets.token_urlsafe(32);verifier=secrets.token_urlsafe(64)
    challenge=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
    put_pending("google:"+state,{"verifier":verifier,"redirect_uri":redirect,"client_id":client_id},time.time()+600)
    query=urlencode({"client_id":client_id,"redirect_uri":redirect,"response_type":"code","scope":"openid email profile",
        "state":state,"code_challenge":challenge,"code_challenge_method":"S256","access_type":"offline",
        "include_granted_scopes":"true","prompt":"consent"})
    return {"authorization_url":"https://accounts.google.com/o/oauth2/v2/auth?"+query,"state":state}


def provider_catalog()->dict[str,Any]:
    vault_available=True
    try:_aesgcm()
    except VaultUnavailable:vault_available=False
    env={"openai_api":bool(os.getenv("OPENAI_API_KEY")),"anthropic_api":bool(os.getenv("ANTHROPIC_API_KEY")),
         "gemini_api":bool(os.getenv("GEMINI_API_KEY") or os.getenv("GOOGLE_API_KEY")),
         "github_account":bool(os.getenv("GITHUB_TOKEN")),"custom_openai":bool(os.getenv("INFINITY_CUSTOM_API_KEY")),
         "supabase":bool(os.getenv("SUPABASE_URL") and (os.getenv("SUPABASE_KEY") or os.getenv("SUPABASE_SECRET_KEY")))}
    try:vault=_read()
    except VaultUnavailable:vault={}
    rows=[]
    for item in PROVIDERS:
        pid=item["id"];connected=pid in vault or env.get(pid,False)
        if pid=="google_account":connected=pid in vault
        rows.append({**item,"connected":connected,"configured":all(bool(os.getenv(k)) for k in item.get("setup_env",[])),
          "vault_available":vault_available if item["auth_method"]!="environment" else True,
          "credential_source":"local_vault" if pid in vault else ("environment" if env.get(pid) else None)})
    return {"providers":rows,"vault":{"available":vault_available,"encrypted":True,"location":str(VAULT_FILE),"secrets_returned":False},
      "security":{"loopback_only":True,"never_store_in_repository":True}}
