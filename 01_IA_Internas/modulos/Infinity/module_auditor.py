"""Auditor estático de integración para los módulos de Infinity.

No importa ni ejecuta código de los módulos: valida registro, catálogo,
rutas de entrada, carpetas y asignación de puertos de forma segura.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any


def _module_file(app_ref: str, modules_root: Path) -> Path | None:
    if not isinstance(app_ref, str) or ":" not in app_ref:
        return None
    module_name, attribute = app_ref.split(":", 1)
    if not module_name.startswith("modulos.") or not attribute.isidentifier():
        return None
    relative = module_name.removeprefix("modulos.").replace(".", "/")
    candidate = (modules_root / (relative + ".py")).resolve()
    root = modules_root.resolve()
    if root not in candidate.parents:
        return None
    return candidate


def audit(registry: dict[str, Any], catalog: dict[str, Any], modules_root: Path) -> dict[str, Any]:
    errors: list[dict[str, str]] = []
    warnings: list[dict[str, str]] = []
    services = registry.get("services", {})
    capabilities = registry.get("capabilities", {})
    modules = catalog.get("modules", [])
    ports: dict[int, str] = {}

    if registry.get("product") != "Infinity" or catalog.get("product") != "Infinity":
        errors.append({"scope": "identity", "detail": "El registro y el catálogo deben pertenecer a Infinity."})

    for service_id, service in services.items():
        port = service.get("port")
        if port is not None:
            try:
                numeric_port = int(port)
                if not 1 <= numeric_port <= 65535:
                    raise ValueError
                if numeric_port in ports:
                    errors.append({"scope": f"service:{service_id}", "detail": f"Puerto duplicado {numeric_port} con {ports[numeric_port]}."})
                else:
                    ports[numeric_port] = service_id
            except (TypeError, ValueError):
                errors.append({"scope": f"service:{service_id}", "detail": f"Puerto inválido: {port!r}."})
        app_ref = service.get("app")
        if app_ref:
            source = _module_file(app_ref, modules_root)
            if source is None:
                errors.append({"scope": f"service:{service_id}", "detail": f"Referencia ASGI inválida: {app_ref!r}."})
            elif not source.is_file():
                errors.append({"scope": f"service:{service_id}", "detail": f"No existe el punto de entrada {source.relative_to(modules_root.resolve())}."})
        else:
            warnings.append({"scope": f"service:{service_id}", "detail": "Servicio registrado sin interfaz/servidor implementado."})

    seen_modules: set[str] = set()
    for item in modules:
        module_id = str(item.get("id", ""))
        if not module_id or module_id in seen_modules:
            errors.append({"scope": "catalog", "detail": f"ID de módulo vacío o duplicado: {module_id!r}."})
            continue
        seen_modules.add(module_id)
        root_value = item.get("root")
        if not isinstance(root_value, str) or not root_value:
            errors.append({"scope": f"module:{module_id}", "detail": "Falta la ruta raíz del módulo."})
        else:
            module_path = (modules_root / root_value).resolve()
            if modules_root.resolve() not in module_path.parents and module_path != modules_root.resolve():
                errors.append({"scope": f"module:{module_id}", "detail": "La ruta del módulo sale de la raíz permitida."})
            elif not module_path.is_dir():
                errors.append({"scope": f"module:{module_id}", "detail": f"No existe la carpeta {root_value}."})
        service_id = item.get("service_id")
        if service_id and service_id not in services:
            errors.append({"scope": f"module:{module_id}", "detail": f"Servicio no registrado: {service_id}."})
        for capability in item.get("capabilities", []):
            if capability not in capabilities:
                errors.append({"scope": f"module:{module_id}", "detail": f"Capacidad no registrada: {capability}."})

    for capability_id, definition in capabilities.items():
        owner = definition.get("owner")
        if owner and owner not in services and owner not in seen_modules:
            errors.append({"scope": f"capability:{capability_id}", "detail": f"Propietario no registrado: {owner}."})
        relative = definition.get("path")
        if relative:
            target = (modules_root / relative).resolve()
            if modules_root.resolve() not in target.parents and target != modules_root.resolve():
                errors.append({"scope": f"capability:{capability_id}", "detail": "La ruta de capacidad sale de la raíz modular."})
            elif not target.exists():
                errors.append({"scope": f"capability:{capability_id}", "detail": f"No existe la ruta declarada: {relative}."})

    return {
        "ok": not errors,
        "services_checked": len(services),
        "modules_checked": len(modules),
        "capabilities_checked": len(capabilities),
        "errors": errors,
        "warnings": warnings,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Auditor estático de módulos Infinity")
    parser.add_argument("--modules-root", type=Path, required=True, help="Ruta a la carpeta modulos/")
    parser.add_argument("--registry", type=Path, help="JSON del registro; por defecto Infinity/registry.json")
    parser.add_argument("--catalog", type=Path, help="JSON del catálogo; por defecto Infinity/extensions/catalog.json")
    args = parser.parse_args()
    root = args.modules_root.expanduser().resolve()
    registry_path = args.registry or root / "Infinity" / "registry.json"
    catalog_path = args.catalog or root / "Infinity" / "extensions" / "catalog.json"
    try:
        registry = json.loads(registry_path.read_text(encoding="utf-8"))
        catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
        report = audit(registry, catalog, root)
    except (OSError, json.JSONDecodeError) as exc:
        print(json.dumps({"ok": False, "error": str(exc)}, ensure_ascii=False, indent=2))
        return 2
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0 if report["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
