"""Bloqueo y respaldo verificable del registro central de Infinity."""
from __future__ import annotations
import hashlib, json, os, getpass, shutil, time
from pathlib import Path
from . import registry
GUARD_DIR = Path.home()/".config"/"infinity"
BACKUP_DIR = GUARD_DIR/"protected-backups"
LOCK_FILE = GUARD_DIR/"orchestrator-lock.json"
PROTECTED = (
 registry.REGISTRY_PATH,
 registry.INFINITY_DIR/"registry.py",
 registry.INFINITY_DIR/"registry.json",
 registry.INFINITY_DIR/"orchestrator.py",
 registry.INFINITY_DIR/"service_manager.py",
 registry.INFINITY_DIR/"agent_runtime.py",
 registry.INFINITY_DIR/"model_registry.py",
 registry.INFINITY_DIR/"config_guard.py",
 registry.INFINITY_DIR/"cli.py",
)
def _digest(path): return hashlib.sha256(path.read_bytes()).hexdigest()
def verify():
 if not LOCK_FILE.is_file(): return {"locked":False,"valid":True,"detail":"Aún no se ha creado el sello de integridad."}
 try: manifest=json.loads(LOCK_FILE.read_text(encoding="utf-8"))
 except Exception as exc: return {"locked":True,"valid":False,"error":f"Sello ilegible: {exc}"}
 errors=[]
 for item in manifest.get("files",[]):
  path=Path(item["path"])
  if not path.is_file(): errors.append(f"Falta archivo protegido: {path}")
  elif _digest(path)!=item["sha256"]: errors.append(f"Integridad alterada: {path}")
 return {"locked":True,"valid":not errors,"files":len(manifest.get("files",[])),"errors":errors,"owner":manifest.get("owner")}
def lock():
 GUARD_DIR.mkdir(parents=True,exist_ok=True); GUARD_DIR.chmod(0o700); BACKUP_DIR.mkdir(parents=True,exist_ok=True); BACKUP_DIR.chmod(0o700)
 files=[]
 for path in PROTECTED:
  if not path.is_file(): raise FileNotFoundError(path)
  backup=BACKUP_DIR/(path.name+".protected-backup")
  if backup.exists(): backup.chmod(0o600)
  shutil.copy2(path,backup); backup.chmod(0o400)
  files.append({"path":str(path),"sha256":_digest(path),"backup":str(backup),"backup_sha256":_digest(backup)})
 temp=LOCK_FILE.with_suffix(".tmp")
 temp.write_text(json.dumps({"owner":getpass.getuser(),"created_at":time.time(),"files":files},indent=2)+"\n",encoding="utf-8")
 temp.chmod(0o600); os.replace(temp,LOCK_FILE); LOCK_FILE.chmod(0o400)
 for path in PROTECTED: path.chmod(0o400)
 for directory in {path.parent for path in PROTECTED}: directory.chmod(0o500)
 return verify()
def restore():
 if not LOCK_FILE.is_file(): raise RuntimeError("No hay sello; nada que restaurar.")
 manifest=json.loads(LOCK_FILE.read_text(encoding="utf-8"))
 restored=[]
 for item in manifest.get("files",[]):
  backup=Path(item["backup"]); target=Path(item["path"])
  target.parent.chmod(0o700)
  if not backup.is_file() or _digest(backup)!=item["backup_sha256"]: raise RuntimeError(f"Respaldo no válido: {backup}")
  target.parent.chmod(0o700)
  temp=target.with_suffix(target.suffix+".restore")
  shutil.copyfile(backup,temp); temp.chmod(0o400); os.replace(temp,target); restored.append(str(target))
 result=verify()
 if not result["valid"]: raise RuntimeError("La restauración no pasó la verificación SHA-256.")
 return {**result,"restored":restored}
def unlock():
 result=verify()
 if not result.get("valid"): raise RuntimeError("No se desbloquea: ejecuta `infinity protect restore` para recuperar la copia verificada.")
 for path in PROTECTED: path.chmod(0o600)
 for directory in {path.parent for path in PROTECTED}: directory.chmod(0o700)
 LOCK_FILE.chmod(0o600); LOCK_FILE.unlink(missing_ok=True)
 return {"locked":False,"valid":True,"unlocked_by":getpass.getuser()}
