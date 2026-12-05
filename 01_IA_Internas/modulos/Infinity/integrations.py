"""Proveedores externos y bóveda local cifrada; nunca devuelve credenciales."""
from __future__ import annotations
import base64,json,os,secrets,tempfile,threading,time,uuid
from pathlib import Path
from typing import Any
from urllib.parse import urlencode

MODULES_ROOT = Path(__file__).resolve().parents[1]
LOCAL_ENV_FILES = (
    MODULES_ROOT / "Servidor" / "config" / ".env",
    MODULES_ROOT.parent / ".env",
    MODULES_ROOT.parent.parent / ".env",
    Path.home() / ".env",
)


def _load_local_environment() -> None:
    """Load local-only configuration without overriding the process environment."""
    for env_file in LOCAL_ENV_FILES:
        try:
            lines = env_file.read_text(encoding="utf-8").splitlines()
        except OSError:
            continue
        for line in lines:
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            if line.startswith("export "):
                line = line[7:].lstrip()
            if "=" not in line:
                continue
            name, value = line.split("=", 1)
            name, value = name.strip(), value.strip()
            if value[:1] in ("\"", "'") and value[-1:] == value[:1]:
                value = value[1:-1]
            if name and name.replace("_", "").isalnum():
                os.environ.setdefault(name, value)


_load_local_environment()

VAULT_DIR=Path(os.getenv("INFINITY_VAULT_DIR",Path.home()/".config"/"infinity")).expanduser()
VAULT_FILE=VAULT_DIR/"credentials.enc";KEY_FILE=VAULT_DIR/"vault.key"
_AAD=b"Infinity-Credential-Vault-v1";_LOCK=threading.RLock();_PENDING:dict[str,dict[str,Any]]={}
PROVIDERS=[
 {"id":"google_account","name":"Cuenta Google","auth_method":"device_oauth","summary":"Autoriza una cuenta Google mediante código de dispositivo.",
  "setup_env":["INFINITY_GOOGLE_CLIENT_ID"],"note":"El permiso inicial solo cubre identidad. Drive, Gmail, Calendar y Gemini requieren conectores o permisos separados."},
 {"id":"github_account","name":"GitHub","auth_method":"device_oauth","summary":"Vincula GitHub mediante OAuth Device Flow.",
  "setup_env":["INFINITY_GITHUB_CLIENT_ID"],"note":"Solicita read:user y repo para leer commits, ramas y archivos del repositorio autorizado; no publica cambios por OAuth."},
 {"id":"chatgpt_account","name":"Cuenta ChatGPT","auth_method":"oauth_pkce_plan","summary":"Vincula tu cuenta ChatGPT y, con permiso explícito, permite el uso de tu plan en solicitudes elegibles para cuentas Plus/Pro compatibles.",
  "setup_env":[],"note":"OpenAI autoriza por OAuth y PKCE. El uso del plan requiere chatgpt.tokens.use.direct y no da acceso a tus conversaciones."},
 {"id":"openai_api","name":"OpenAI API","auth_method":"api_key","summary":"Clave de proyecto para usar la API de OpenAI.",
  "setup_env":[],"note":"ChatGPT y API tienen facturación separada. Algunas suscripciones Pro/Business elegibles pueden reclamar créditos para una organización API; este conector requiere una clave de proyecto."},
 {"id":"anthropic_api","name":"Anthropic API (Claude)","auth_method":"api_key","summary":"Clave de desarrollador de Claude Console.",
  "setup_env":[],"note":"Usa una clave de Claude Console; la API autentica y factura por su propia organización/workspace."},
 {"id":"gemini_api","name":"Google Gemini API","auth_method":"api_key","summary":"Clave de Google AI Studio.",
  "setup_env":[],"note":"Es independiente del permiso OAuth de Google."},
 {"id":"custom_openai","name":"Otro proveedor compatible","auth_method":"api_key","summary":"Clave de una API compatible con OpenAI.",
  "setup_env":["INFINITY_CUSTOM_API_BASE_URL"],"note":"La URL base se configura en el entorno local."},
 {"id":"supabase","name":"Supabase","auth_method":"environment","summary":"Usa la conexión Supabase ya configurada.",
  "setup_env":["SUPABASE_URL","SUPABASE_SECRET_KEY"],"note":"No reemplaza ni modifica la conexión existente."}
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
        if pid=="chatgpt_account":connected=pid in vault
        extra={}
        if pid=="chatgpt_account" and pid in vault:
            try:
                profile=json.loads(vault[pid].get("secret","{}"))
                extra={"email":profile.get("email"),"direct_enabled":CHATGPT_DIRECT_SCOPE in profile.get("scopes",[]),
                       "needs_reauthorization":bool(profile.get("needs_reauthorization",False))}
            except Exception:extra={"direct_enabled":False}
        rows.append({**item,"connected":connected,"configured":all(bool(os.getenv(k)) for k in item.get("setup_env",[])),
          "vault_available":vault_available if item["auth_method"]!="environment" else True,
          "credential_source":"local_vault" if pid in vault else ("environment" if env.get(pid) else None),**extra})
    return {"providers":rows,"vault":{"available":vault_available,"encrypted":True,"location":str(VAULT_FILE),"secrets_returned":False},
      "security":{"loopback_only":True,"never_store_in_repository":True}}


CHATGPT_HOST_FILE=VAULT_DIR/"chatgpt_host_id"
CHATGPT_ISSUER="https://auth.openai.com"
CHATGPT_RESOURCE="https://api.openai.com/v1"
CHATGPT_AUTHORIZE_URL=CHATGPT_ISSUER+"/api/accounts/authorize"
CHATGPT_TOKEN_URL=CHATGPT_ISSUER+"/api/accounts/oauth/token"
CHATGPT_JWKS_URL=CHATGPT_ISSUER+"/.well-known/jwks.json"
CHATGPT_DIRECT_SCOPE="chatgpt.tokens.use.direct"


def _chatgpt_host_id()->str:
    VAULT_DIR.mkdir(parents=True,exist_ok=True)
    try:VAULT_DIR.chmod(0o700)
    except OSError:pass
    if CHATGPT_HOST_FILE.exists():
        value=CHATGPT_HOST_FILE.read_text(encoding="utf-8").strip()
        if value.startswith("urn:uuid:"):
            return value
    value="urn:uuid:"+str(uuid.uuid4())
    fd=os.open(CHATGPT_HOST_FILE,os.O_WRONLY|os.O_CREAT|os.O_TRUNC,0o600)
    with os.fdopen(fd,"w",encoding="utf-8") as stream:
        stream.write(value+"\n")
        stream.flush()
        os.fsync(stream.fileno())
    return value


def chatgpt_profile()->dict[str,Any]:
    try:
        raw=get_credential("chatgpt_account")
        profile=json.loads(raw) if raw else {}
    except (ValueError,TypeError,VaultUnavailable):
        profile={}
    scopes=profile.get("scopes",[]) if isinstance(profile,dict) else []
    return {
        "connected":bool(profile.get("client_id") and profile.get("refresh_token")),
        "email":profile.get("email"),
        "direct_enabled":CHATGPT_DIRECT_SCOPE in scopes,
        "scopes":scopes,
        "expires_at":profile.get("expires_at"),
        "needs_reauthorization":bool(profile.get("needs_reauthorization",False)),
        "host_id":_chatgpt_host_id(),
    }


def chatgpt_authorization_url()->dict[str,str]:
    if not _aesgcm():
        # We require encrypted persistent storage before allowing the user to authorize.
        raise VaultUnavailable("Instala cryptography para proteger las credenciales de ChatGPT.")
    existing_raw=get_credential("chatgpt_account")
    existing={}
    try:
        existing=json.loads(existing_raw) if existing_raw else {}
    except (ValueError,TypeError):
        existing={}
    is_new=not bool(existing.get("client_id"))
    client_id="dynamic_agent_client" if is_new else str(existing["client_id"])
    state=secrets.token_urlsafe(32)
    nonce=secrets.token_urlsafe(32)
    verifier=secrets.token_urlsafe(64)
    challenge=base64.urlsafe_b64encode(__import__("hashlib").sha256(verifier.encode("ascii")).digest()).decode("ascii").rstrip("=")
    redirect_uri="http://127.0.0.1:4445/auth/callback"
    params={
        "client_id":client_id,
        "response_type":"code",
        "redirect_uri":redirect_uri,
        "scope":"openid profile email offline_access resource.invoke chatgpt.tokens.use.direct",
        "resource":CHATGPT_RESOURCE,
        "ext_agent_host_id":_chatgpt_host_id(),
        "state":state,
        "nonce":nonce,
        "code_challenge_method":"S256",
        "code_challenge":challenge,
        "prompt":"consent",
    }
    if is_new:
        params["agent_name_hint"]="Infinity"
    else:
        if existing.get("id_token"):
            params["id_token_hint"]=existing["id_token"]
        if existing.get("email"):
            params["login_hint"]=existing["email"]
    put_pending("chatgpt:"+state,{
        "client_id":client_id,
        "is_new":is_new,
        "verifier":verifier,
        "nonce":nonce,
        "redirect_uri":redirect_uri,
        "subject":existing.get("subject"),
        "ext_agent_host_id":_chatgpt_host_id(),
    },time.time()+600)
    return {"authorization_url":CHATGPT_AUTHORIZE_URL+"?"+urlencode(params),"state":state}


def save_chatgpt_profile(profile:dict[str,Any])->dict[str,Any]:
    required=("client_id","subject","id_token","access_token","refresh_token","scopes","expires_at")
    if any(not profile.get(key) for key in required):
        raise ValueError("El perfil de ChatGPT no incluye todos los datos OAuth necesarios.")
    save_credential("chatgpt_account",json.dumps(profile,ensure_ascii=False),kind="chatgpt_oauth_profile")
    return {"provider":"chatgpt_account","connected":True,"direct_enabled":CHATGPT_DIRECT_SCOPE in profile["scopes"]}


def load_chatgpt_profile()->dict[str,Any]:
    raw=get_credential("chatgpt_account")
    if not raw:
        raise ValueError("Primero vincula tu cuenta ChatGPT.")
    try:
        profile=json.loads(raw)
    except (TypeError,ValueError) as exc:
        raise VaultUnavailable("El perfil cifrado de ChatGPT no tiene un formato válido.") from exc
    if not isinstance(profile,dict):
        raise VaultUnavailable("El perfil cifrado de ChatGPT no tiene un formato válido.")
    return profile


def get_chatgpt_access_token()->str:
    """Refreshes and rotates OAuth credentials before they expire."""
    with _LOCK:
        profile=load_chatgpt_profile()
        if CHATGPT_DIRECT_SCOPE not in profile.get("scopes",[]):
            raise PermissionError("La cuenta está vinculada, pero no autorizaste el uso de tu plan ChatGPT.")
        if float(profile.get("expires_at",0))>time.time()+120 and profile.get("access_token"):
            return str(profile["access_token"])
        refresh=str(profile.get("refresh_token") or "")
        client_id=str(profile.get("client_id") or "")
        if not refresh or not client_id:
            raise PermissionError("La sesión ChatGPT requiere volver a vincularse.")
        import urllib.parse
        import urllib.request
        body=urllib.parse.urlencode({
            "grant_type":"refresh_token",
            "client_id":client_id,
            "refresh_token":refresh,
            "resource":CHATGPT_RESOURCE,
        }).encode("utf-8")
        request=urllib.request.Request(CHATGPT_TOKEN_URL,data=body,headers={"Content-Type":"application/x-www-form-urlencoded","Accept":"application/json"},method="POST")
        try:
            with urllib.request.urlopen(request,timeout=20) as response:
                result=json.loads(response.read().decode("utf-8"))
        except Exception as exc:
            raise PermissionError("No se pudo renovar la sesión ChatGPT; vuelve a vincular tu cuenta si el token expiró.") from exc
        replacement=result.get("refresh_token")
        access=result.get("access_token")
        if not access or not replacement:
            raise PermissionError("OpenAI no devolvió tokens renovados. Vuelve a vincular la cuenta ChatGPT.")
        profile["access_token"]=access
        profile["refresh_token"]=replacement
        profile["expires_at"]=time.time()+int(result.get("expires_in",3600))
        profile["scopes"]=str(result.get("scope"," ".join(profile.get("scopes",[])))).split()
        profile["token_type"]=result.get("token_type","Bearer")
        save_chatgpt_profile(profile)
        return str(access)
