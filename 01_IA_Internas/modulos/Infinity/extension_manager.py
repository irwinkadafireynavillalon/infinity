"""Descubrimiento, asignación y activación segura de extensiones de Infinity.

Los manifiestos describen módulos; descubrirlos nunca importa ni ejecuta su código.
"""
from __future__ import annotations
import json, os, re, socket, tempfile
from pathlib import Path
from typing import Any
from modulos.Infinity.registry import MODULES_ROOT, REGISTRY

EXTENSIONS_DIR=MODULES_ROOT/"Infinity"/"extensions"
CATALOG_FILE=EXTENSIONS_DIR/"catalog.json"
MANIFESTS_DIR=EXTENSIONS_DIR/"modules"
CONFIG_DIR=Path(os.getenv("INFINITY_CONFIG_DIR",Path.home()/".config"/"infinity")).expanduser()
OVERLAY_FILE=CONFIG_DIR/"extensions.json"
SLUG_RE=re.compile(r"^[a-z][a-z0-9_-]{1,47}$")
APP_RE=re.compile(r"^[A-Za-z_][A-Za-z0-9_.]*:[A-Za-z_][A-Za-z0-9_]*$")


def _read_json(path:Path,default:Any)->Any:
    try:return json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:return default
    except (OSError,json.JSONDecodeError) as exc:raise RuntimeError(f"No se pudo leer configuración Infinity: {path.name}: {exc}") from exc


def _write_json(path:Path,value:dict[str,Any])->None:
    path.parent.mkdir(parents=True,exist_ok=True)
    try:path.parent.chmod(0o700)
    except OSError:pass
    fd,tmp=tempfile.mkstemp(prefix=path.name+".",suffix=".tmp",dir=str(path.parent))
    try:
        with os.fdopen(fd,"w",encoding="utf-8") as stream:
            json.dump(value,stream,ensure_ascii=False,indent=2);stream.write("\n");stream.flush();os.fsync(stream.fileno())
        try:os.chmod(tmp,0o600)
        except OSError:pass
        os.replace(tmp,path)
    finally:
        try:os.unlink(tmp)
        except FileNotFoundError:pass


def _base()->dict[str,Any]:
    return _read_json(CATALOG_FILE,{"schema_version":1,"modules":[],"port_pool":{"start":4460,"end":4499}})


def _overlay()->dict[str,Any]:
    return _read_json(OVERLAY_FILE,{"revision":0,"capability_bindings":{},"active_modules":[],"ports":{}})


def _safe_root(raw:str)->Path:
    candidate=(MODULES_ROOT/raw).resolve();root=MODULES_ROOT.resolve()
    if candidate!=root and root not in candidate.parents:raise ValueError("La ruta sale de la raíz modular permitida.")
    return candidate


def _builtins()->dict[str,dict[str,Any]]:
    out={}
    for item in _base().get("modules",[]):
        mid=str(item.get("id",""))
        if not SLUG_RE.fullmatch(mid):continue
        sid=item.get("service_id");service=REGISTRY.get("services",{}).get(sid,{}) if sid else {}
        try:exists=_safe_root(str(item.get("root",""))).exists()
        except ValueError:exists=False
        out[mid]={**item,"core":True,"exists":exists,"service":service,"port":service.get("port"),"status":"core" if exists else "missing"}
    return out


def _discover()->tuple[dict[str,dict[str,Any]],list[dict[str,str]]]:
    out={};warnings=[];declared_ports=set()
    base_ports={int(item["port"]) for item in REGISTRY.get("services",{}).values() if item.get("port")}
    assigned_ports=_overlay().get("ports",{})
    if not MANIFESTS_DIR.is_dir():return out,warnings
    for file in sorted(MANIFESTS_DIR.glob("*/module.json")):
        try:
            raw=json.loads(file.read_text(encoding="utf-8"));mid=str(raw.get("id",""))
            if not SLUG_RE.fullmatch(mid):raise ValueError("id debe ser un identificador corto en minúsculas.")
            if mid in out or mid in _builtins():raise ValueError(f"El id {mid} ya está registrado.")
            root=str(raw.get("root") or file.parent.relative_to(MODULES_ROOT).as_posix())
            if not _safe_root(root).is_dir():raise ValueError(f"No existe la raíz declarada: {root}")
            service=raw.get("service") or {};app=service.get("app")
            if app and not APP_RE.fullmatch(str(app)):raise ValueError("service.app debe tener formato paquete.modulo:app.")
            port=service.get("port")
            pool=_base().get("port_pool",{})
            if port is not None:
                port=int(port)
                if not int(pool.get("start",4460))<=port<=int(pool.get("end",4499)):
                    raise ValueError("Los módulos nuevos solo pueden usar el bloque de puertos reservado.")
                if port in base_ports or port in declared_ports:
                    raise ValueError(f"El puerto {port} ya está ocupado o reservado por otro servicio.")
                if any(other_id!=mid and int(other_port)==port for other_id,other_port in assigned_ports.items()):
                    raise ValueError(f"El puerto {port} ya fue asignado a otra extensión.")
            caps=raw.get("capabilities",[])
            if not isinstance(caps,list):raise ValueError("capabilities debe ser una lista.")
            for cap in caps:
                if not isinstance(cap,dict) or not SLUG_RE.fullmatch(str(cap.get("id",""))):raise ValueError("Cada capacidad nueva necesita un id válido.")
                if cap.get("kind") not in ("models","service","code","agent"):raise ValueError("Tipo de capacidad no permitido.")
                if cap.get("path"):_safe_root(str(cap["path"]))
            routes=raw.get("routes",[])
            if not isinstance(routes,list):raise ValueError("routes debe ser una lista.")
            known_capabilities=set(REGISTRY.get("capabilities",{})) | {str(item.get("id")) for item in caps}
            for route in routes:
                if not isinstance(route,dict):
                    raise ValueError("Cada ruta debe ser un objeto.")
                route_capability=str(route.get("capability",""))
                keywords=route.get("keywords")
                if route_capability not in known_capabilities:
                    raise ValueError(f"La ruta referencia una capacidad desconocida: {route_capability}")
                if not isinstance(keywords,list) or not keywords or any(not isinstance(word,str) or not word.strip() or len(word)>100 for word in keywords):
                    raise ValueError(f"Las palabras clave de {route_capability} deben ser una lista de textos no vacíos.")
            if port is not None:
                declared_ports.add(port)
            out[mid]={"id":mid,"label":str(raw.get("label") or mid),"version":str(raw.get("version") or "0.0.0"),
                "description":str(raw.get("description") or ""),"root":root,"core":False,"exists":True,
                "status":"active" if mid in _overlay().get("active_modules",[]) else "discovered",
                "service":service,"port":service.get("port"),"capabilities":caps,"routes":routes}
        except Exception as exc:warnings.append({"file":str(file.relative_to(MODULES_ROOT)),"error":str(exc)})
    return out,warnings


def _modules()->tuple[dict[str,dict[str,Any]],list[dict[str,str]]]:
    out=_builtins();found,warnings=_discover();out.update(found);overlay=_overlay()
    for mid,item in out.items():
        if not item.get("core"):
            item["port"]=overlay.get("ports",{}).get(mid,item.get("port"))
            item["status"]="active" if mid in overlay.get("active_modules",[]) else "discovered"
    return out,warnings


def capability_definitions()->dict[str,dict[str,Any]]:
    out={k:dict(v) for k,v in REGISTRY.get("capabilities",{}).items()}
    modules,_=_modules()
    for module in modules.values():
        for item in module.get("capabilities",[]):
            # Los módulos integrados declaran capacidades por ID (strings);
            # las extensiones pueden declarar objetos completos en sus manifiestos.
            if isinstance(item, str):
                capability_id = item
                definition = REGISTRY.get("capabilities", {}).get(capability_id)
                if not isinstance(definition, dict):
                    continue
                spec = dict(definition)
            elif isinstance(item, dict):
                capability_id = str(item.get("id", ""))
                spec = dict(item)
            else:
                continue
            if not capability_id:
                continue
            if capability_id not in out:
                out[capability_id] = spec
                out[capability_id].setdefault("owner", module["id"])
    return out


def _default_owner(spec:dict[str,Any])->str:
    if spec.get("owner") or spec.get("module"):return str(spec.get("owner") or spec.get("module"))
    if spec.get("kind")=="service":return str(spec.get("service") or "infinity")
    path=str(spec.get("path") or "")
    for prefix,owner in (("Memoria","memory"),("Seguridad","security"),("Sistema","system"),("Studio","studio"),("Taller","taller"),("Media","media")):
        if path.startswith(prefix):return owner
    return "infinity"


def capability_owner(capability_id:str)->str:
    spec=capability_definitions().get(capability_id,{})
    return str(_overlay().get("capability_bindings",{}).get(capability_id,_default_owner(spec)))


def module_supports_capability(module_id:str,capability_id:str)->bool:
    """True solo cuando el módulo es dueño canónico o declara la capacidad en su manifiesto."""
    modules,_=_modules()
    module=modules.get(module_id)
    if not module:
        return False
    spec=capability_definitions().get(capability_id,{})
    if module_id==_default_owner(spec):
        return True
    return any(
        (item == capability_id if isinstance(item, str)
         else isinstance(item, dict) and str(item.get("id", "")) == capability_id)
        for item in module.get("capabilities", [])
    )


def all_routes()->list[dict[str,Any]]:
    routes=list(REGISTRY.get("routes",[]));modules,_=_modules()
    for module in modules.values():routes.extend(module.get("routes",[]))
    return routes


def _revision(overlay:dict[str,Any])->int:return int(overlay.get("revision",0))


def port_pool_status()->dict[str,Any]:
    pool=_base().get("port_pool",{"start":4460,"end":4499})
    start,end=int(pool.get("start",4460)),int(pool.get("end",4499))
    overlay=_overlay()
    used={int(spec["port"]) for spec in REGISTRY.get("services",{}).values() if spec.get("port")}
    modules,_=_modules()
    for mid,module in modules.items():
        if module.get("core"):
            continue
        service=module.get("service") or {}
        assigned=overlay.get("ports",{}).get(mid) or service.get("port")
        if assigned:
            used.add(int(assigned))
    free=[];occupied=[]
    for port in range(start,end+1):
        if port in used:occupied.append(port);continue
        sock=socket.socket(socket.AF_INET,socket.SOCK_STREAM)
        try:sock.bind(("127.0.0.1",port));free.append(port)
        except OSError:occupied.append(port)
        finally:sock.close()
    return {"host":"127.0.0.1","range":[start,end],"available":free,"occupied_or_assigned":occupied}


def extension_catalog()->dict[str,Any]:
    modules,warnings=_modules();definitions=capability_definitions()
    caps=[{"id":k,"label":v.get("label",k),"kind":v.get("kind","code"),
        "module":capability_owner(k),"implemented":module_supports_capability(capability_owner(k),k)}
        for k,v in definitions.items()]
    pool=_base().get("port_pool",{"host":"127.0.0.1","start":4460,"end":4499})
    rows=[{"id":k,"label":v.get("label",k),"version":v.get("version","core"),"status":v.get("status","core"),
        "core":v.get("core",False),"port":v.get("port"),"has_service":bool(v.get("service",{}).get("app")),
        "description":v.get("description","")} for k,v in modules.items()]
    return {"product":"Infinity","revision":_revision(_overlay()),"modules":sorted(rows,key=lambda x:(not x["core"],x["label"].lower())),
        "capabilities":caps,"port_pool":{**pool,"host":"127.0.0.1","available":len(port_pool_status()["available"])},
        "warnings":warnings,"policy":{"discovery_executes_code":False,"new_module_requires_explicit_activation":True,
        "loopback_only":True,"port_binding":"only_when_service_is_started"}}


def sync_extensions()->dict[str,Any]:return extension_catalog()


def reassign_capability(capability_id:str,module_id:str,confirm:bool,expected_revision:int|None=None)->dict[str,Any]:
    if confirm is not True:raise ValueError("La reasignación requiere confirmación explícita.")
    modules,_=_modules()
    if capability_id not in capability_definitions():raise ValueError(f"Capacidad desconocida: {capability_id}")
    if module_id not in modules:raise ValueError(f"Módulo destino no registrado: {module_id}")
    overlay=_overlay()
    if expected_revision is not None and int(expected_revision)!=_revision(overlay):raise ValueError("El catálogo cambió; sincroniza y vuelve a revisar.")
    overlay.setdefault("capability_bindings",{})[capability_id]=module_id;overlay["revision"]=_revision(overlay)+1
    _write_json(OVERLAY_FILE,overlay)
    return {"status":"reassigned","capability":capability_id,"module":module_id,
            "implemented":module_supports_capability(module_id,capability_id),"revision":overlay["revision"]}


def allocate_port(module_id:str,confirm:bool)->dict[str,Any]:
    if confirm is not True:raise ValueError("Asignar un puerto requiere confirmación explícita.")
    modules,_=_modules()
    if module_id not in modules or modules[module_id].get("core"):raise ValueError("Solo se asignan puertos a extensiones registradas.")
    overlay=_overlay();existing=overlay.setdefault("ports",{}).get(module_id)
    if existing:return {"status":"already_assigned","module":module_id,"port":int(existing),"host":"127.0.0.1"}
    free=port_pool_status()["available"]
    if not free:raise RuntimeError("No quedan puertos libres en el bloque reservado.")
    port=free[0];overlay["ports"][module_id]=port;overlay["revision"]=_revision(overlay)+1;_write_json(OVERLAY_FILE,overlay)
    return {"status":"assigned","module":module_id,"port":port,"host":"127.0.0.1","note":"Asignación lógica; el puerto no escucha hasta iniciar el servicio."}


def activate_module(module_id:str,confirm:bool)->dict[str,Any]:
    if confirm is not True:raise ValueError("Activar un módulo requiere confirmación explícita.")
    modules,_=_modules();module=modules.get(module_id)
    if not module:raise ValueError(f"Módulo no registrado: {module_id}")
    if module.get("core"):return {"status":"already_core","module":module_id}
    service=module.get("service") or {}
    if service.get("app") and not (_overlay().get("ports",{}).get(module_id) or service.get("port")):raise ValueError("Asigna primero un puerto reservado.")
    overlay=_overlay();active=set(overlay.get("active_modules",[]));active.add(module_id)
    overlay["active_modules"]=sorted(active);overlay["revision"]=_revision(overlay)+1;_write_json(OVERLAY_FILE,overlay)
    return {"status":"activated","module":module_id,"revision":overlay["revision"]}


def service_definitions()->dict[str,dict[str,Any]]:
    modules,_=_modules();overlay=_overlay();out={}
    for mid,module in modules.items():
        if module.get("core") or mid not in overlay.get("active_modules",[]):continue
        service=module.get("service") or {};app=service.get("app");port=overlay.get("ports",{}).get(mid) or service.get("port")
        if app and port:out["extension_"+mid]={"label":module.get("label",mid),"port":int(port),"kind":"asgi",
            "app":app,"health":service.get("health","/health"),"autostart":False,"extension_module":mid}
    return out
