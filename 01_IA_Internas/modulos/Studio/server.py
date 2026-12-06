from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
import urllib.request
from pathlib import Path

from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel

from .tools.inspeccionar_entorno import inspect_environment
from modulos.Infinity.offline_cache import cache_status, search_cache

app = FastAPI(title="Infinity Studio", version="2.0.0")
WORKSPACE = Path(
    os.getenv("INFINITY_STUDIO_WORKSPACE", Path.home() / ".infinity" / "studio" / "projects")
).expanduser()


class AndroidAppRequest(BaseModel):
    name: str
    package: str = "com.infinity.app"
    kotlin_code: str | None = None
    java_code: str | None = None


class ProjectBuildRequest(BaseModel):
    project: str
    timeout_seconds: int = 300

class ProjectFileRequest(BaseModel):
    project: str
    path: str
    content: str
    confirm: bool = False


class StudioTaskRequest(BaseModel):
    task: str
    project: str = ""



def _project_slug(value: str) -> str:
    slug = re.sub(r"[^A-Za-z0-9_-]+", "-", value.strip()).strip("-_")
    if not slug:
        raise HTTPException(status_code=422, detail="El nombre del proyecto no es válido.")
    return slug[:64]


def _validate_package(value: str) -> str:
    package = value.strip()
    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*){1,8}", package):
        raise HTTPException(status_code=422, detail="El identificador debe tener formato de paquete, por ejemplo com.infinity.miapp.")
    return package


def _validate_source_structure(content: str) -> None:
    """Detecta delimitadores desbalanceados sin afirmar que compila el lenguaje."""
    stack: list[tuple[str, int]] = []
    pairs = {")": "(", "]": "[", "}": "{"}
    i = 0
    state = "code"
    block_depth = 0
    while i < len(content):
        char = content[i]
        nxt = content[i + 1] if i + 1 < len(content) else ""
        if state == "line_comment":
            if char == "\n": state = "code"
            i += 1; continue
        if state == "block_comment":
            if char == "/" and nxt == "*": block_depth += 1; i += 2; continue
            if char == "*" and nxt == "/":
                block_depth -= 1; i += 2
                if block_depth == 0: state = "code"
                continue
            i += 1; continue
        if state in {"string", "char"}:
            if char == "\\": i += 2; continue
            if (state == "string" and char == '"') or (state == "char" and char == "'"):
                state = "code"
            elif char == "\n" and state == "char":
                raise ValueError("literal de carácter sin cerrar")
            i += 1; continue
        if state == "triple_string":
            if content.startswith('"""', i): state = "code"; i += 3; continue
            i += 1; continue
        if char == "/" and nxt == "/": state = "line_comment"; i += 2; continue
        if char == "/" and nxt == "*": state = "block_comment"; block_depth = 1; i += 2; continue
        if content.startswith('"""', i): state = "triple_string"; i += 3; continue
        if char == '"': state = "string"; i += 1; continue
        if char == "'": state = "char"; i += 1; continue
        if char in "([{": stack.append((char, i))
        elif char in ")]}" :
            if not stack or stack[-1][0] != pairs[char]:
                raise ValueError(f"delimitador {char} sin pareja en posición {i}")
            stack.pop()
        i += 1
    if state in {"string", "char", "triple_string", "block_comment"}:
        raise ValueError("cadena o comentario sin cerrar")
    if stack:
        opener, position = stack[-1]
        raise ValueError(f"delimitador {opener} sin cerrar en posición {position}")


def _write_project(req: AndroidAppRequest) -> dict:
    if req.kotlin_code and req.java_code:
        raise HTTPException(status_code=422, detail="Envía Kotlin o Java, no ambos archivos a la vez.")
    source = req.kotlin_code if req.kotlin_code is not None else req.java_code
    if source is not None and len(source) > 250_000:
        raise HTTPException(status_code=413, detail="El archivo fuente supera el límite de 250 KB.")

    slug = _project_slug(req.name)
    package = _validate_package(req.package)
    WORKSPACE.mkdir(parents=True, exist_ok=True)
    project_dir = WORKSPACE / slug
    if project_dir.exists():
        raise HTTPException(status_code=409, detail=f"Ya existe un proyecto con el nombre {slug}.")

    source_dir = project_dir / "app" / "src" / "main" / "java" / Path(*package.split("."))
    source_dir.mkdir(parents=True, exist_ok=False)
    (project_dir / "app" / "src" / "main").mkdir(parents=True, exist_ok=True)

    is_java = req.java_code is not None
    if is_java:
        default_source = (
            f"package {package};\n\n"
            "import android.app.Activity;\n"
            "import android.os.Bundle;\n"
            "import android.widget.TextView;\n\n"
            "public class MainActivity extends Activity {\n"
            "    @Override protected void onCreate(Bundle savedInstanceState) {\n"
            "        super.onCreate(savedInstanceState);\n"
            "        TextView view = new TextView(this);\n"
            "        view.setText(\"Hola desde Infinity Studio\");\n"
            "        view.setTextSize(22f);\n"
            "        setContentView(view);\n"
            "    }\n"
            "}\n"
        )
        source_file = source_dir / "MainActivity.java"
    else:
        default_source = (
            f"package {package}\n\n"
            "import android.app.Activity\n"
            "import android.os.Bundle\n"
            "import android.widget.TextView\n\n"
            "class MainActivity : Activity() {\n"
            "    override fun onCreate(savedInstanceState: Bundle?) {\n"
            "        super.onCreate(savedInstanceState)\n"
            "        setContentView(TextView(this).apply {\n"
            "            text = \"Hola desde Infinity Studio\"\n"
            "            textSize = 22f\n"
            "            setPadding(32, 32, 32, 32)\n"
            "        })\n"
            "    }\n"
            "}\n"
        )
        source_file = source_dir / "MainActivity.kt"

    final_source = (source or default_source).strip() + "\n"
    if not re.search(r"(?m)^\s*package\s+", final_source):
        final_source = f"package {package}\n\n" + final_source
    source_file.write_text(final_source, encoding="utf-8")

    manifest = f'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="true"
        android:label="{slug}"
        android:supportsRtl="true"
        android:theme="@android:style/Theme.Material.Light.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
'''
    (project_dir / "app" / "src" / "main" / "AndroidManifest.xml").write_text(manifest, encoding="utf-8")

    agp = os.getenv("INFINITY_ANDROID_AGP_VERSION", "8.9.1")
    kotlin = os.getenv("INFINITY_KOTLIN_VERSION", "2.1.10")
    compile_sdk = int(os.getenv("INFINITY_ANDROID_COMPILE_SDK", "35"))
    (project_dir / "settings.gradle.kts").write_text(
        'pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }\n'
        'dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }\n'
        f'rootProject.name = "{slug}"\ninclude(":app")\n',
        encoding="utf-8",
    )
    (project_dir / "build.gradle.kts").write_text(
        'plugins {\n'
        f'    id("com.android.application") version "{agp}" apply false\n'
        f'    id("org.jetbrains.kotlin.android") version "{kotlin}" apply false\n'
        '}\n',
        encoding="utf-8",
    )
    (project_dir / "app" / "build.gradle.kts").write_text(
        'plugins {\n    id("com.android.application")\n    id("org.jetbrains.kotlin.android")\n}\n\n'
        'android {\n'
        f'    namespace = "{package}"\n'
        f'    compileSdk = {compile_sdk}\n'
        '    defaultConfig {\n'
        f'        applicationId = "{package}"\n'
        '        minSdk = 23\n'
        f'        targetSdk = {compile_sdk}\n'
        '        versionCode = 1\n'
        '        versionName = "1.0"\n'
        '    }\n'
        '}\n',
        encoding="utf-8",
    )
    (project_dir / "gradle.properties").write_text(
        "org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8\n"
        "android.useAndroidX=true\n"
        "kotlin.code.style=official\n",
        encoding="utf-8",
    )
    metadata = {
        "name": req.name.strip(),
        "slug": slug,
        "package": package,
        "language": "java" if is_java else "kotlin",
        "created_by": "Infinity Studio",
        "build_status": "not_built",
    }
    (project_dir / "infinity-project.json").write_text(
        json.dumps(metadata, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    (project_dir / "README.md").write_text(
        f"# {req.name.strip()}\n\n"
        "Proyecto Android creado por Infinity Studio.\n\n"
        f"- Paquete: {package}\n"
        f"- Lenguaje: {'Java' if is_java else 'Kotlin'}\n"
        "- Estado: estructura creada; compilación no ejecutada.\n"
        "- Requiere JDK, Android SDK y Gradle disponibles en el entorno de compilación.\n",
        encoding="utf-8",
    )
    environment = inspect_environment()
    return {
        "status": "created",
        "name": req.name.strip(),
        "slug": slug,
        "package": package,
        "language": metadata["language"],
        "path": str(project_dir),
        "build_status": "not_built",
        "build_tools_ready": bool(
            shutil.which("java")
            and shutil.which("gradle")
            and environment["android_sdk"]["exists"]
        ),
        "message": "Se creó la estructura y el código fuente. Todavía no se ha compilado ni instalado.",
    }


HTML = r"""<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="theme-color" content="#090a0f"><title>Infinity Studio</title>
<style>
:root{color-scheme:dark;--bg:#090a0f;--panel:#14131c;--panel2:#0f1018;--gold:#e5c158;--gold2:#ffdf73;--silver:#c8cdd6;--muted:#9ba2b2;--purple:#9d4edd;--border:#40354d;--green:#2bd67b;--red:#ff7777}
*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at top right,#26143b 0,#090a0f 42%);color:#f5f4f8;font:15px system-ui,Segoe UI,sans-serif}
header{padding:22px max(16px,calc((100% - 1120px)/2));border-bottom:1px solid var(--border);background:#090a0fd9;position:sticky;top:0;z-index:4;backdrop-filter:blur(12px)}
.brand{font-size:1.35rem;font-weight:850;color:var(--gold2);letter-spacing:.04em}.sub{color:var(--muted);font-size:.88rem;margin-top:4px}
nav{display:flex;gap:8px;flex-wrap:wrap;margin-top:14px}nav a{color:var(--silver);text-decoration:none;padding:8px 11px;border:1px solid var(--border);border-radius:9px}nav a:hover{border-color:var(--gold);color:var(--gold2)}
main{max-width:1120px;margin:22px auto;padding:0 16px 40px}.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}
.card{background:linear-gradient(145deg,#171520,#101018);border:1px solid var(--border);border-radius:16px;padding:18px;box-shadow:0 12px 28px #0005}.wide{grid-column:1/-1}
h1{font-size:1.35rem;margin:0 0 8px;color:var(--gold2)}h2{font-size:1rem;color:var(--silver);margin:0 0 13px}
p{color:var(--muted);line-height:1.5}.tool-groups{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.tool{display:flex;justify-content:space-between;gap:12px;padding:10px 12px;background:var(--panel2);border:1px solid #282433;border-radius:10px;margin-top:7px}
.good{color:var(--green)}.bad{color:var(--red)}.pill{font-size:.78rem;font-weight:700}
label{display:block;color:var(--silver);font-size:.88rem;margin:10px 0 5px}input,textarea,select{width:100%;padding:11px;border:1px solid #4b4058;border-radius:9px;background:#0b0b12;color:#fff;font:inherit}textarea{min-height:140px;resize:vertical}
button{border:1px solid #e3bf56;background:linear-gradient(120deg,#ffdf73,#c6a440);color:#15121a;font-weight:800;padding:11px 15px;border-radius:10px;cursor:pointer;margin-top:12px}button:disabled{opacity:.5;cursor:wait}
.status{background:#0b0b12;border:1px solid #332b40;padding:12px;border-radius:10px;white-space:pre-wrap;overflow-wrap:anywhere;color:var(--silver);min-height:44px}
.project{padding:11px;border:1px solid #30293a;border-radius:10px;margin-top:8px;background:#0e0d15}.project strong{color:var(--gold2)}.small{font-size:.8rem;color:var(--muted)}
.fusion-toolbar{display:flex;gap:8px;flex-wrap:wrap;margin:16px 0}.fusion-filter{margin:0;padding:8px 12px;background:#111019;color:var(--silver);border:1px solid var(--border)}.fusion-filter[aria-pressed=true]{background:var(--gold);color:#15121a}
.fusion-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.fusion-area{border:1px solid #332b40;border-radius:13px;padding:14px;background:#0e0d15}.fusion-area h3{margin:0;color:var(--gold2)}.fusion-area>p{margin:6px 0 12px;font-size:.86rem}.fusion-feature{border-top:1px solid #292431;padding:10px 0}.fusion-feature-head{display:flex;justify-content:space-between;gap:10px;align-items:center}.fusion-feature strong{font-size:.92rem}.fusion-feature p{font-size:.82rem;margin:5px 0}.fusion-badge{font-size:.7rem;text-transform:uppercase;letter-spacing:.04em;border:1px solid #4b4058;border-radius:999px;padding:3px 8px;white-space:nowrap;color:var(--silver)}.fusion-badge.available{color:var(--green);border-color:#286443}.fusion-badge.partial{color:var(--gold2);border-color:#77612c}.fusion-badge.planned{color:#c7a8ff;border-color:#5c4677}.fusion-badge.excluded{color:#a8a4ac}.fusion-phase{border-left:2px solid var(--gold);padding:4px 0 9px 12px;margin:9px 0}.fusion-phase strong{color:var(--gold2)}.fusion-phase ul{margin:7px 0;color:var(--muted);padding-left:20px}.fusion-services{display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:10px;margin-top:12px}.fusion-service{border:1px solid #40354d;border-radius:11px;padding:11px;background:#0e0d15;color:var(--silver);text-decoration:none;display:flex;align-items:center;justify-content:space-between;gap:8px}.fusion-service:hover{border-color:var(--gold);color:var(--gold2)}.fusion-service button,.fusion-service-action{margin:0;padding:7px 10px;border:1px solid var(--gold);border-radius:8px;background:#211b10;color:var(--gold2);font:inherit;font-weight:700;text-decoration:none}.fusion-service button{cursor:pointer}.fusion-service .state{font-size:.76rem;color:var(--muted)}.fusion-constraints{display:grid;gap:6px;color:var(--muted);font-size:.84rem}
@media(max-width:720px){.grid,.tool-groups{grid-template-columns:1fr}.wide{grid-column:auto}header{position:static}}
@media(max-width:720px){.fusion-grid{grid-template-columns:1fr}.fusion-feature-head{align-items:flex-start}}
</style>
<script>document.write('<link rel="stylesheet" href="'+location.protocol+'//'+location.hostname+':4445/static/kdf-theme.css">')</script>
</head>
<body>
<header><div class="brand">∞ INFINITY STUDIO</div><div class="sub">Entorno de creación y desarrollo · Puerto 4443</div>
<nav><a href="#fusion-hub">Plan Fusion</a><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4442/">Taller / Tools</a><a href="http://127.0.0.1:4447/">Media</a><a href="http://127.0.0.1:4450/">Archivos</a><a href="http://127.0.0.1:4451/">MCP · Skills</a><a href="http://127.0.0.1:4454/">Alpha</a></nav></header>
<main><section class="grid">
<div class="card wide"><h1>Studio: desarrollo y creación</h1><p>Comprueba las herramientas instaladas y crea estructuras de proyectos Android. La creación genera archivos fuente; no afirma que la app compile hasta pasar una compilación real.</p><div id="summary" class="status">Leyendo el entorno…</div></div>
<section class="card wide" id="fusion-hub"><h1>Módulos de Infinity</h1><p>Estado en vivo de los servicios registrados. Abre un módulo activo o inícialo con confirmación.</p>
<button id="reloadModules" type="button">Actualizar módulos</button><div id="fusion-services" class="fusion-services"><div class="status">Consultando servicios…</div></div><div id="fusion-constraints" class="fusion-constraints" style="margin-top:12px"></div>
<div id="fusion-filters" class="fusion-toolbar" role="group" aria-label="Filtrar áreas"></div><div id="fusion-areas" class="fusion-grid"><div class="status">Cargando plan de integración…</div></div>
<h2 style="margin-top:22px">Fases de implementación</h2><div id="fusion-phases"></div><p class="small"><a href="/integration-plan" style="color:var(--gold2)">Ver plan en JSON</a> · Detalle: FUSION_PLAN.md</p></section>
<div class="card"><h2>Herramientas del dispositivo</h2><div id="tools" class="tool-groups"></div><button id="refresh" type="button">Actualizar diagnóstico</button></div>
<div class="card"><h2>SDK Android</h2><div id="sdk" class="status">Consultando…</div><p class="small">La instalación de SDKs o dependencias requiere una acción explícita fuera de esta inspección.</p></div>
<div class="card"><h2>Crear proyecto Android</h2><form id="create">
<label for="name">Nombre del proyecto</label><input id="name" required maxlength="64" value="MiProyectoInfinity">
<label for="package">Paquete</label><input id="package" required value="com.infinity.miproyecto">
<label for="language">Lenguaje</label><select id="language"><option value="kotlin">Kotlin</option><option value="java">Java</option></select>
<label for="source">Código de MainActivity (opcional)</label><textarea id="source" placeholder="Deja vacío para generar una pantalla inicial básica."></textarea>
<button id="submit" type="submit">Crear estructura del proyecto</button></form></div>
<div class="card"><h2>Resultado</h2><div id="result" class="status">Todavía no se ha creado ningún proyecto desde esta sesión.</div></div>
<div class="card wide"><h2>Motor Cognitivo de Infinity · GitHub</h2><p>Indexa archivos, símbolos y dependencias; conserva decisiones y revisa GitHub/main cada 5 minutos mientras Studio está abierto. El análisis no sobrescribe el clon local; la actualización local requiere confirmación.</p><div id="cognitiveStatus" class="status">Consultando motor…</div><button id="cognitiveScan" type="button">Analizar repositorio</button><button id="githubSync" type="button">Sincronizar cambios de GitHub</button><button id="githubPull" type="button">Aplicar cambios al clon local</button><div id="githubChanges" class="status" style="margin-top:10px">Cambios recientes pendientes de consulta.</div></div>
<div class="card wide"><h2>Funciones de Studio</h2><p>Acciones disponibles desde este módulo. Algunas requieren SDK o backend local.</p><div id="capabilities" class="status">Cargando funciones…</div><button id="reloadCapabilities" type="button">Actualizar funciones</button></div>
<div class="card wide"><h2>Proyectos de Studio</h2><div id="projects" class="status">Cargando proyectos…</div><div class="small" style="margin-top:12px">Compilación local (offline): requiere JDK, Gradle, Android SDK y dependencias Gradle ya disponibles.</div><label for="buildProject">Proyecto a compilar</label><select id="buildProject"><option value="">Selecciona un proyecto</option></select><button id="buildProjectBtn" type="button">Compilar APK Debug</button><button id="reloadProjects" type="button">Actualizar proyectos</button></div>
<div class="card wide"><h2>Explorador y editor de código</h2><p>Abre archivos de un proyecto generado por Studio. Guardar exige confirmación y crea una copia de respaldo antes de escribir.</p><label for="editorProject">Proyecto</label><select id="editorProject"><option value="">Selecciona un proyecto</option></select><button id="loadProjectFiles" type="button">Cargar archivos</button><label for="editorFile">Archivo</label><select id="editorFile"><option value="">Selecciona un archivo</option></select><textarea id="editorContent" spellcheck="false" placeholder="El contenido del archivo aparecerá aquí."></textarea><button id="readProjectFile" type="button">Abrir archivo</button><button id="saveProjectFile" type="button">Guardar cambios</button><div id="editorStatus" class="status" style="margin-top:10px">Editor listo.</div></div>
<div class="card wide"><h2>Acciones de desarrollo</h2><p>Inspecciona herramientas, revisa la sintaxis del proyecto o consulta su estado Git.</p><label for="taskProject">Proyecto</label><select id="taskProject"><option value="">Selecciona un proyecto</option></select><button id="inspectEnvironment" type="button">Inspeccionar entorno</button><button id="validateProject" type="button">Validar proyecto</button><button id="gitStatus" type="button">Consultar estado Git</button><div id="taskResult" class="status" style="margin-top:10px">Elige una acción.</div></div>
<div class="card wide"><h2>Herramientas conectadas</h2><p>Funciones disponibles mediante los módulos existentes. Las acciones sensibles conservan su confirmación en el módulo responsable.</p><input id="mcpSearch" placeholder="Buscar función"><div id="mcpCatalog" class="status" style="margin-top:10px">Cargando funciones…</div></div></section></main>
<script>
const $=id=>document.getElementById(id);
const fusionStatusLabel={available:"Disponible",partial:"Parcial",planned:"Planeado",excluded:"Fuera de alcance"};
const infinityBase=location.protocol+"//"+location.hostname+":4445";
async function loadFusionServices(){
 const box=$("fusion-services");box.replaceChildren();
 try{
  const r=await fetch(infinityBase+"/modules/catalog");const data=await r.json();if(!r.ok)throw new Error(data.detail||("HTTP "+r.status));
  for(const item of data.modules||[]){
   const card=document.createElement("div");card.className="fusion-service";const meta=document.createElement("div");
   const name=document.createElement("strong");name.textContent=item.label;const state=document.createElement("div");state.className="state";
   const online=item.status==="available"||item.status==="degraded";const detail=item.id==="inference"?(item.backend_available?(item.model_loaded?"Modelo listo":"En línea · sin modelo local"):"Backend no disponible"):online?"En línea · "+item.port:item.status==="port_conflict"?"Puerto ocupado · "+item.port:item.implemented?"Apagado · "+item.port:"Sin interfaz";state.textContent=detail;meta.append(name,state);card.appendChild(meta);
   if(online){const open=document.createElement("a");open.className="fusion-service-action";open.href=item.url;open.textContent="Abrir";card.appendChild(open)}
   else if(item.implemented&&item.status!=="port_conflict"){
    const start=document.createElement("button");start.type="button";start.textContent="Iniciar";start.onclick=async()=>{if(!confirm("¿Iniciar "+item.label+" en el puerto registrado "+item.port+"?"))return;start.disabled=true;start.textContent="Iniciando…";try{const response=await fetch(infinityBase+"/modules/action",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({service:item.id,action:"start",confirm:true})});const result=await response.json();if(!response.ok)throw new Error(result.detail?.detail||result.detail||("HTTP "+response.status));await loadFusionServices()}catch(e){state.textContent="No inició: "+e.message;start.disabled=false;start.textContent="Reintentar"}};card.appendChild(start)
   }
   box.appendChild(card)
  }
  if(!(data.modules||[]).length)box.textContent="Infinity no reportó módulos registrados.";
 }catch(e){box.textContent="No se pudo consultar Infinity: "+e.message}
}
async function loadIntegrationPlan(){
 const r=await fetch("/integration-plan");const plan=await r.json();if(!r.ok)throw new Error(plan.detail||("HTTP "+r.status));
 loadFusionServices();
 const constraints=$("fusion-constraints");constraints.replaceChildren();for(const text of plan.constraints||[]){const line=document.createElement("div");line.textContent="• "+text;constraints.appendChild(line)}
 const filters=$("fusion-filters"),areas=$("fusion-areas");filters.replaceChildren();areas.replaceChildren();const allAreas=[{id:"all",name:"Todas"},...(plan.areas||[])];let selected="all";
 const draw=()=>{areas.replaceChildren();for(const area of (plan.areas||[]).filter(x=>selected==="all"||x.id===selected)){const card=document.createElement("article");card.className="fusion-area";const title=document.createElement("h3");title.textContent=area.name;card.appendChild(title);const summary=document.createElement("p");summary.textContent=area.summary;card.appendChild(summary);for(const feature of area.features||[]){const row=document.createElement("div");row.className="fusion-feature";const head=document.createElement("div");head.className="fusion-feature-head";const name=document.createElement("strong");name.textContent=feature.name;const badge=document.createElement("span");badge.className="fusion-badge "+feature.status;badge.textContent=fusionStatusLabel[feature.status]||feature.status;head.append(name,badge);row.appendChild(head);const detail=document.createElement("p");detail.textContent=feature.detail+" · Prioridad: "+feature.priority;row.appendChild(detail);card.appendChild(row)}areas.appendChild(card)}};
 for(const area of allAreas){const button=document.createElement("button");button.className="fusion-filter";button.type="button";button.textContent=area.name;button.setAttribute("aria-pressed",String(area.id===selected));button.onclick=()=>{selected=area.id;for(const b of filters.children)b.setAttribute("aria-pressed",String(b===button));draw()};filters.appendChild(button)}draw();
 const phases=$("fusion-phases");phases.replaceChildren();for(const phase of plan.phases||[]){const block=document.createElement("div");block.className="fusion-phase";const head=document.createElement("strong");head.textContent="Fase "+phase.id+" · "+phase.name+" · "+(phase.status==="current"?"base":phase.status==="next"?"siguiente":"planeada");block.appendChild(head);const list=document.createElement("ul");for(const item of phase.items||[]){const li=document.createElement("li");li.textContent=item;list.appendChild(li)}block.appendChild(list);phases.appendChild(block)}
}
loadIntegrationPlan().catch(e=>$("fusion-areas").textContent="No se pudo cargar el plan: "+e.message);
async function loadTools(){
 const r=await fetch("/tools");const d=await r.json();
 $("summary").textContent="Plataforma: "+d.platform+" · Arquitectura: "+d.architecture+" · Python: "+d.python+"\nDirectorio: "+d.workspace;
 $("tools").replaceChildren();
 for(const [group,items] of Object.entries(d.tools||{})){
  const box=document.createElement("div");const title=document.createElement("strong");title.textContent=group.replaceAll("_"," ");box.appendChild(title);
  for(const [name,item] of Object.entries(items)){const row=document.createElement("div");row.className="tool";const label=document.createElement("span");label.textContent=name;const state=document.createElement("span");state.className="pill "+(item.available?"good":"bad");state.textContent=item.available?"Disponible":"No instalado";row.append(label,state);box.appendChild(row);}
  $("tools").appendChild(box);
 }
 $("sdk").textContent=JSON.stringify(d.android_sdk,null,2);
}
async function cognitiveRequest(path,method="GET",body=null){
 const base=location.protocol+"//"+location.hostname+":4445";
 const options={method,headers:{"Content-Type":"application/json"}};
 if(body!==null)options.body=JSON.stringify(body);
 const r=await fetch(base+path,options);
 const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));return d;
}
async function loadCognitive(){
 const [s,g,ch]=await Promise.all([cognitiveRequest("/cognitive/status"),cognitiveRequest("/cognitive/github/status"),cognitiveRequest("/cognitive/github/changes?limit=15")]);
 $("cognitiveStatus").textContent=JSON.stringify({engine:s.engine,counts:s.counts,github:g},null,2);
 $("githubChanges").textContent=ch.changes.length?JSON.stringify(ch.changes,null,2):"No hay cambios registrados todavía.";
}
async function autoSyncGithub(){
 try{
  const state=await cognitiveRequest("/cognitive/github/status");
  if(!state.connected)return;
  const result=await cognitiveRequest("/cognitive/github/sync","POST");
  if(result.status==="updated")$("githubChanges").textContent="Cambios nuevos detectados en GitHub/main:\n"+JSON.stringify(result.changes,null,2);
  await loadCognitive();
 }catch(e){
  $("githubChanges").textContent="No se pudo actualizar el seguimiento GitHub: "+e.message;
 }
}
async function loadProjectFilesAction(){
 const project=$("editorProject").value;if(!project)throw new Error("Selecciona un proyecto.");
 const r=await fetch("/project-files/"+encodeURIComponent(project));const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
 const select=$("editorFile");select.replaceChildren(new Option("Selecciona un archivo",""));
 for(const item of d.files||[])select.appendChild(new Option(item.path+" ("+item.size+" bytes)",item.path));
 $("editorStatus").textContent="Archivos disponibles: "+(d.files||[]).length;
}
async function readProjectFileAction(){
 const project=$("editorProject").value,path=$("editorFile").value;if(!project||!path)throw new Error("Selecciona proyecto y archivo.");
 const r=await fetch("/project-file/"+encodeURIComponent(project)+"?path="+encodeURIComponent(path));const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
 $("editorContent").value=d.content;$("editorStatus").textContent="Abierto: "+d.path+" · "+d.size+" bytes";
}
async function saveProjectFileAction(){
 const project=$("editorProject").value,path=$("editorFile").value;if(!project||!path)throw new Error("Selecciona proyecto y archivo.");
 if(!confirm("Se guardará el archivo y se creará una copia de respaldo. ¿Continuar?"))return;
 const r=await fetch("/project-file",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({project,path,content:$("editorContent").value,confirm:true})});
 const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));$("editorStatus").textContent=JSON.stringify(d,null,2);
}
async function loadCapabilities(){
 const r=await fetch("/tool-catalog");const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
 const box=$("capabilities");box.replaceChildren();
 for(const group of (d.groups||[])){
  const section=document.createElement("section");section.style.marginBottom="14px";
  const title=document.createElement("strong");title.textContent=group.name;section.appendChild(title);
  for(const item of (group.items||[])){
   const row=document.createElement("div");row.className="tool";
   const left=document.createElement("span");left.textContent=item.name+" · "+(item.description||"");
   const right=document.createElement("span");right.className="pill "+(item.status==="available"?"good":"");
   right.textContent=item.status_label||item.status;row.append(left,right);section.appendChild(row);
  }
  box.appendChild(section);
 }
}
async function loadProjects(){
 const r=await fetch("/projects");const d=await r.json();$("projects").replaceChildren();
 const select=$("buildProject");select.replaceChildren(new Option("Selecciona un proyecto",""));
 const editorSelect=$("editorProject");editorSelect.replaceChildren(new Option("Selecciona un proyecto",""));
 if(!d.projects||!d.projects.length){$("projects").textContent="Aún no hay proyectos.";return;}
 for(const p of d.projects){
  const el=document.createElement("div");el.className="project";const name=document.createElement("strong");name.textContent=p.name;const meta=document.createElement("div");meta.className="small";meta.textContent=(p.package||"Sin paquete")+" · "+(p.language||"Fuente")+" · "+p.path;el.append(name,meta);$("projects").appendChild(el);
  select.appendChild(new Option(p.name,p.slug));
  $("editorProject").appendChild(new Option(p.name,p.slug));
  $("taskProject").appendChild(new Option(p.name,p.slug));
 }
}
async function loadMcpCatalog(){
 const box=$("mcpCatalog");try{const r=await fetch("/mcp-catalog");const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));const tools=d.tools||[];
 const render=()=>{box.replaceChildren();const q=$("mcpSearch").value.trim().toLowerCase();const matches=tools.filter(x=>[x.name,x.origin,x.description].join(" ").toLowerCase().includes(q));for(const item of matches){const row=document.createElement("div");row.className="tool";const left=document.createElement("span");left.textContent=(item.description||item.name)+" · "+(item.origin||"origen desconocido");const right=document.createElement("span");right.className="pill "+(item.active?"good":"bad");right.textContent=(item.active?"Disponible":"Desactivada")+(item.requires_confirmation?" · pide confirmación":" · consulta");row.append(left,right);box.appendChild(row)}if(!matches.length)box.textContent="No hay funciones que coincidan."};render();$("mcpSearch").oninput=render;
 }catch(e){box.textContent="Catálogo MCP no disponible: "+e.message}}
async function runStudioTask(task){const project=$("taskProject").value;if(["validate_project","git_status"].includes(task)&&!project)throw new Error("Selecciona un proyecto.");const box=$("taskResult");box.textContent="Trabajando…";const r=await fetch("/tasks/run",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({task,project})});const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));if(task==="environment"){const env=d.result||{},available=Object.values(env.tools||{}).flatMap(group=>Object.values(group)).filter(x=>x.available).length;box.textContent="Entorno: "+(env.platform||"desconocido")+" · "+(env.architecture||"")+"\nHerramientas disponibles: "+available+"\nSDK Android: "+(env.android_sdk?.exists?"disponible":"no configurado")}else if(task==="validate_project"){const invalid=(d.files||[]).filter(x=>!x.valid);box.textContent="Archivos revisados: "+d.checked+" · válidos: "+d.valid+" · con errores: "+invalid.length+(invalid.length?"\n"+invalid.map(x=>x.path+": "+x.error).join("\n"):"")}else{box.textContent=d.status||"No se recibió estado Git."}}
$("refresh").onclick=()=>loadTools().catch(e=>$("summary").textContent=e.message);$("reloadModules").onclick=()=>loadFusionServices();loadTools().catch(e=>$("summary").textContent=e.message);
$("reloadProjects").onclick=()=>loadProjects().catch(e=>$("projects").textContent=e.message);
$("loadProjectFiles").onclick=()=>loadProjectFilesAction().catch(e=>$("editorStatus").textContent=e.message);
$("readProjectFile").onclick=()=>readProjectFileAction().catch(e=>$("editorStatus").textContent=e.message);
$("saveProjectFile").onclick=()=>saveProjectFileAction().catch(e=>$("editorStatus").textContent=e.message);
$("inspectEnvironment").onclick=()=>runStudioTask("environment").catch(e=>$("taskResult").textContent=e.message);
$("validateProject").onclick=()=>runStudioTask("validate_project").catch(e=>$("taskResult").textContent=e.message);
$("gitStatus").onclick=()=>runStudioTask("git_status").catch(e=>$("taskResult").textContent=e.message);
$("buildProjectBtn").onclick=async()=>{
 const project=$("buildProject").value;
 if(!project){$("result").textContent="Selecciona primero un proyecto.";return;}
 $("buildProjectBtn").disabled=true;$("result").textContent="Ejecutando Gradle en modo offline…";
 try{
  const r=await fetch("/build",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({project,timeout_seconds:300})});
  const d=await r.json();$("result").textContent=JSON.stringify(d,null,2);
  if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
 }catch(e){$("result").textContent="La compilación no se completó: "+e.message;}
 finally{$("buildProjectBtn").disabled=false;}
};
$("create").onsubmit=async e=>{
 e.preventDefault();$("submit").disabled=true;$("result").textContent="Creando archivos…";
 try{
  const payload={name:$("name").value,package:$("package").value};
  payload[$("language").value+"_code"]=$("source").value;
  const r=await fetch("/create-android-app",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(payload)});
  const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
  $("result").textContent=JSON.stringify(d,null,2);await loadProjects();
 }catch(err){$("result").textContent="No se pudo crear el proyecto: "+err.message;}
 finally{$("submit").disabled=false;}
};
loadMcpCatalog();loadTools().catch(e=>$("summary").textContent=e.message);loadProjects().catch(e=>$("projects").textContent=e.message);$("reloadCapabilities").onclick=()=>loadCapabilities().catch(e=>$("capabilities").textContent=e.message);loadCapabilities().catch(e=>$("capabilities").textContent=e.message);
$("cognitiveScan").onclick=async()=>{ $("cognitiveScan").disabled=true;$("cognitiveStatus").textContent="Analizando archivos y dependencias…";try{const result=await cognitiveRequest("/cognitive/scan","POST");$("cognitiveStatus").textContent=JSON.stringify(result,null,2);await loadCognitive()}catch(e){$("cognitiveStatus").textContent=e.message}finally{$("cognitiveScan").disabled=false}};
$("githubSync").onclick=async()=>{ $("githubSync").disabled=true;$("githubChanges").textContent="Consultando GitHub…";try{const result=await cognitiveRequest("/cognitive/github/sync","POST");$("githubChanges").textContent=JSON.stringify(result,null,2);await loadCognitive()}catch(e){$("githubChanges").textContent=e.message}finally{$("githubSync").disabled=false}};
loadCognitive().catch(e=>$("cognitiveStatus").textContent=e.message);autoSyncGithub();setInterval(autoSyncGithub,300000);
$("githubPull").onclick=async()=>{if(!confirm("Se ejecutará git fetch y git pull --ff-only en main. Solo continuará si el clon está limpio. ¿Actualizar el clon local?"))return;$("githubPull").disabled=true;$("githubChanges").textContent="Actualizando clon local y reconstruyendo el índice…";try{const result=await cognitiveRequest("/cognitive/github/pull","POST",{confirm:true});$("githubChanges").textContent=JSON.stringify(result,null,2);await loadCognitive()}catch(e){$("githubChanges").textContent=e.message}finally{$("githubPull").disabled=false}};
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/kdf-theme.js";document.body.appendChild(s)})();</script>
<script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="studio";s.dataset.label="Studio";document.head.appendChild(s)})();</script>
</body></html>"""


@app.get("/", response_class=HTMLResponse)
def home():
    return HTML


@app.get("/tools")
def list_tools():
    return inspect_environment()


@app.get("/integration-plan")
def integration_plan():
    """Plan de fusión de Studio servido por el servicio existente de este módulo."""
    plan_path = Path(__file__).with_name("fusion_plan.json")
    try:
        return json.loads(plan_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise HTTPException(status_code=500, detail=f"No se pudo cargar el plan Fusion: {exc}") from exc


@app.get("/mcp-catalog")
def mcp_catalog():
    """Lee el catálogo del servidor MCP ya existente; Studio no inicia otro servidor."""
    request = urllib.request.Request("http://127.0.0.1:4451/api/catalog", headers={"Accept": "application/json"})
    try:
        with urllib.request.urlopen(request, timeout=4) as response:
            data = json.loads(response.read(1_000_000).decode("utf-8"))
    except Exception as exc:
        raise HTTPException(status_code=503, detail=f"MCP 4451 no disponible: {exc}") from exc
    return {"tools": data.get("tools", []), "total": data.get("total", 0), "source": "MCP 4451"}


@app.get("/tasks")
def list_studio_tasks():
    return {"tasks": [
        {"id": "environment", "name": "Inspeccionar entorno", "requires_project": False, "read_only": True},
        {"id": "validate_project", "name": "Validar archivos del proyecto", "requires_project": True, "read_only": True},
        {"id": "git_status", "name": "Consultar estado Git", "requires_project": True, "read_only": True},
    ], "accepts_shell": False}


@app.post("/tasks/run")
def run_studio_task(req: StudioTaskRequest):
    if req.task == "environment":
        return {"task": req.task, "result": inspect_environment()}
    slug = _project_slug(req.project)
    project_dir = (WORKSPACE / slug).resolve()
    if project_dir.parent != WORKSPACE.resolve() or not project_dir.is_dir():
        raise HTTPException(status_code=404, detail="No existe ese proyecto.")
    if req.task == "git_status":
        git = shutil.which("git")
        if not git:
            raise HTTPException(status_code=503, detail="Git no está instalado.")
        check = subprocess.run([git, "-C", str(project_dir), "rev-parse", "--show-toplevel"], capture_output=True, text=True, timeout=8, check=False)
        if check.returncode or Path(check.stdout.strip()).resolve() != project_dir:
            raise HTTPException(status_code=400, detail="El proyecto no es la raíz de un repositorio Git.")
        status = subprocess.run([git, "-C", str(project_dir), "status", "--short", "--branch"], capture_output=True, text=True, timeout=8, check=False)
        if status.returncode:
            raise HTTPException(status_code=400, detail="Git no pudo consultar el estado del proyecto.")
        return {"task": req.task, "project": slug, "status": status.stdout.strip() or "working tree limpio"}
    if req.task == "validate_project":
        valid_suffixes = {".json", ".yaml", ".yml", ".py", ".js", ".mjs", ".cjs", ".sh", ".bash", ".xml", ".kt", ".kts", ".java", ".gradle"}
        results = []
        for base, dirs, names in os.walk(project_dir):
            dirs[:] = [d for d in dirs if d not in {".git", ".gradle", "build", ".idea", ".infinity-backups"}]
            for name in sorted(names):
                path = Path(base) / name
                if path.is_symlink() or path.suffix.casefold() not in valid_suffixes:
                    continue
                if len(results) >= 300:
                    break
                relative = path.relative_to(project_dir).as_posix()
                try:
                    content = path.read_text(encoding="utf-8")
                    suffix = path.suffix.casefold()
                    if suffix == ".json":
                        json.loads(content)
                    elif suffix in {".yaml", ".yml"}:
                        import yaml
                        yaml.safe_load(content)
                    elif suffix == ".py":
                        import ast
                        ast.parse(content, filename=relative)
                    elif suffix == ".xml":
                        import xml.etree.ElementTree as ET
                        ET.fromstring(content)
                    elif suffix in {".kt", ".kts", ".java", ".gradle"}:
                        _validate_source_structure(content)
                    elif suffix in {".js", ".mjs", ".cjs"} and shutil.which("node"):
                        check = subprocess.run(["node", "--check", "-"], input=content, text=True, capture_output=True, timeout=10, check=False)
                        if check.returncode:
                            raise ValueError((check.stdout + check.stderr)[-600:])
                    elif suffix in {".sh", ".bash"}:
                        check = subprocess.run(["bash", "-n"], input=content, text=True, capture_output=True, timeout=10, check=False)
                        if check.returncode:
                            raise ValueError((check.stdout + check.stderr)[-600:])
                    results.append({"path": relative, "valid": True})
                except Exception as exc:
                    results.append({"path": relative, "valid": False, "error": str(exc)[:800]})
        return {"task": req.task, "project": slug, "checked": len(results), "valid": sum(1 for x in results if x["valid"]), "files": results}
    raise HTTPException(status_code=404, detail="Tarea no permitida.")


@app.get("/tool-catalog")
def tool_catalog():
    """Catálogo de acciones de usuario respaldadas por rutas reales, nunca de archivos ejecutables."""
    environment = inspect_environment()
    sdk_ready = bool(environment.get("android_sdk", {}).get("exists"))
    build_ready = bool(shutil.which("gradle") and shutil.which("java") and sdk_ready)
    return {"module": "studio", "groups": [{"name": "Acciones de desarrollo", "items": [
        {"name": "Crear proyecto Android", "description": "Genera una estructura Kotlin o Java desde el formulario de proyectos.", "status": "available", "status_label": "Disponible"},
        {"name": "Editar archivos del proyecto", "description": "Abrir, validar y guardar con confirmación y copia de respaldo.", "status": "available", "status_label": "Disponible"},
        {"name": "Validar proyecto", "description": "Comprueba JSON, YAML, Python, JavaScript y shell de forma estática.", "status": "available", "status_label": "Disponible"},
        {"name": "Consultar estado Git", "description": "Muestra cambios de un proyecto que tenga Git en su raíz.", "status": "available", "status_label": "Disponible si el proyecto usa Git"},
        {"name": "Compilar APK Debug", "description": "Compilación local offline.", "status": "available" if build_ready else "blocked", "status_label": "SDK listo" if build_ready else "Requiere JDK, Gradle y Android SDK"},
        {"name": "Ver herramientas MCP conectadas", "description": "Consulta el catálogo del módulo MCP existente.", "status": "available", "status_label": "Disponible"},
    ]}], "policy": {"execute_arbitrary_scripts": False, "build_requires_validation": True}}


@app.get("/projects")
def list_projects():
    WORKSPACE.mkdir(parents=True, exist_ok=True)
    projects = []
    for folder in sorted((p for p in WORKSPACE.iterdir() if p.is_dir()), key=lambda p: p.name.lower()):
        metadata_file = folder / "infinity-project.json"
        metadata = {}
        if metadata_file.is_file():
            try:
                metadata = json.loads(metadata_file.read_text(encoding="utf-8"))
            except (OSError, json.JSONDecodeError):
                metadata = {}
        projects.append({
            "name": metadata.get("name", folder.name),
            "slug": folder.name,
            "package": metadata.get("package"),
            "language": metadata.get("language"),
            "path": str(folder),
        })
    return {"workspace": str(WORKSPACE), "projects": projects}


def _safe_project_file(project: str, relative: str) -> Path:
    slug = _project_slug(project)
    project_dir = (WORKSPACE / slug).resolve()
    if project_dir.parent != WORKSPACE.resolve() or not project_dir.is_dir():
        raise HTTPException(status_code=404, detail="No existe ese proyecto.")
    rel = Path(relative)
    if rel.is_absolute() or not rel.parts or any(part in ("", ".", "..") for part in rel.parts):
        raise HTTPException(status_code=400, detail="Ruta de archivo no permitida.")
    if any(part.casefold() in {".git", ".gradle", "build", ".idea", ".infinity-backups"} or part.casefold().startswith(".env") for part in rel.parts):
        raise HTTPException(status_code=403, detail="Ruta protegida.")
    if rel.suffix.casefold() not in {".py", ".js", ".ts", ".tsx", ".jsx", ".html", ".css", ".json", ".md", ".txt", ".sh", ".bash", ".yml", ".yaml", ".toml", ".xml", ".kt", ".kts", ".java", ".gradle", ".properties", ".sql"}:
        raise HTTPException(status_code=415, detail="Tipo de archivo no permitido.")
    unresolved = project_dir / rel
    if unresolved.is_symlink():
        raise HTTPException(status_code=403, detail="No se permiten enlaces simbólicos.")
    target = unresolved.resolve()
    if target != project_dir and project_dir not in target.parents:
        raise HTTPException(status_code=403, detail="La ruta sale del proyecto.")
    return target


@app.get("/project-files/{project}")
def project_files(project: str):
    slug = _project_slug(project)
    project_dir = (WORKSPACE / slug).resolve()
    if project_dir.parent != WORKSPACE.resolve() or not project_dir.is_dir():
        raise HTTPException(status_code=404, detail="No existe ese proyecto.")
    files = []
    for base, dirs, names in os.walk(project_dir):
        dirs[:] = [d for d in dirs if d not in {".git", ".gradle", "build", ".idea", ".infinity-backups"}]
        for name in sorted(names):
            path = Path(base) / name
            if path.is_symlink() or path.suffix.casefold() not in {".py", ".js", ".ts", ".tsx", ".jsx", ".html", ".css", ".json", ".md", ".txt", ".sh", ".bash", ".yml", ".yaml", ".toml", ".xml", ".kt", ".kts", ".java", ".gradle", ".properties", ".sql"}:
                continue
            files.append({"path": path.relative_to(project_dir).as_posix(), "size": path.stat().st_size})
            if len(files) >= 500:
                return {"project": slug, "files": files, "truncated": True}
    return {"project": slug, "files": files, "truncated": False}


@app.get("/project-file/{project}")
def read_project_file(project: str, path: str):
    target = _safe_project_file(project, path)
    if not target.is_file():
        raise HTTPException(status_code=404, detail="El archivo no existe.")
    size = target.stat().st_size
    if size > 500_000:
        raise HTTPException(status_code=413, detail="El archivo supera 500 KB.")
    try:
        content = target.read_text(encoding="utf-8")
    except UnicodeError as exc:
        raise HTTPException(status_code=415, detail="El archivo no es texto UTF-8.") from exc
    return {"path": path, "size": size, "content": content}


@app.post("/project-file")
def write_project_file(req: ProjectFileRequest):
    if req.confirm is not True:
        raise HTTPException(status_code=400, detail="Confirma explícitamente el guardado.")
    if len(req.content.encode("utf-8")) > 500_000:
        raise HTTPException(status_code=413, detail="El archivo supera 500 KB.")
    target = _safe_project_file(req.project, req.path)
    suffix = target.suffix.casefold()
    try:
        if suffix == ".py":
            import ast
            ast.parse(req.content, filename=req.path)
        elif suffix == ".json":
            json.loads(req.content)
        elif suffix in {".yaml", ".yml"}:
            import yaml
            yaml.safe_load(req.content)
        elif suffix in {".js", ".mjs", ".cjs"} and shutil.which("node"):
            check = subprocess.run(["node", "--check", "-"], input=req.content, text=True,
                                   capture_output=True, timeout=12, check=False)
            if check.returncode:
                raise HTTPException(status_code=400, detail="JavaScript inválido: " + (check.stdout + check.stderr)[-1200:])
        elif suffix in {".sh", ".bash"}:
            check = subprocess.run(["bash", "-n"], input=req.content, text=True,
                                   capture_output=True, timeout=12, check=False)
            if check.returncode:
                raise HTTPException(status_code=400, detail="Shell inválido: " + (check.stdout + check.stderr)[-1200:])
    except json.JSONDecodeError as exc:
        raise HTTPException(status_code=400, detail=f"JSON inválido: {exc}") from exc
    except Exception as exc:
        if target.suffix.casefold() in {".yaml", ".yml"}:
            raise HTTPException(status_code=400, detail=f"YAML inválido: {exc}") from exc
        raise
    target.parent.mkdir(parents=True, exist_ok=True)
    backup = None
    if target.exists():
        backup = WORKSPACE.parent / "backups" / _project_slug(req.project) / Path(req.path)
        backup.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(target, backup)
    target.write_text(req.content, encoding="utf-8")
    return {"status": "saved", "project": _project_slug(req.project), "path": req.path,
            "backup": str(backup) if backup else None,
            "validation": "syntax_checked" if suffix in {".py", ".json", ".js", ".sh", ".bash", ".yaml", ".yml"} else "saved_build_required"}


@app.post("/build")
def build_project(req: ProjectBuildRequest):
    slug = _project_slug(req.project)
    WORKSPACE.mkdir(parents=True, exist_ok=True)
    project_dir = (WORKSPACE / slug).resolve()
    if project_dir.parent != WORKSPACE.resolve() or not project_dir.is_dir():
        raise HTTPException(status_code=404, detail="No existe ese proyecto de Studio.")
    if not (project_dir / "settings.gradle.kts").is_file() or not (project_dir / "app" / "build.gradle.kts").is_file():
        raise HTTPException(status_code=400, detail="El proyecto no tiene la estructura Gradle generada por Studio.")
    gradle = shutil.which("gradle")
    if not gradle:
        raise HTTPException(status_code=503, detail="Gradle no está instalado en este dispositivo.")
    if not shutil.which("java"):
        raise HTTPException(status_code=503, detail="JDK/Java no está instalado en este dispositivo.")
    if not inspect_environment()["android_sdk"]["exists"]:
        raise HTTPException(status_code=503, detail="Configura ANDROID_SDK_ROOT o ANDROID_HOME con un Android SDK válido.")
    timeout = max(60, min(int(req.timeout_seconds), 600))
    try:
        proc = subprocess.run(
            [gradle, "--no-daemon", "--offline", "assembleDebug"],
            cwd=project_dir,
            capture_output=True,
            text=True,
            timeout=timeout,
            check=False,
        )
    except subprocess.TimeoutExpired as exc:
        raise HTTPException(status_code=504, detail=f"Gradle superó el límite de {timeout} segundos.") from exc
    except OSError as exc:
        raise HTTPException(status_code=500, detail=f"No se pudo ejecutar Gradle: {exc}") from exc

    apk = project_dir / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
    log = ((proc.stdout or "") + "\n" + (proc.stderr or ""))[-12000:]
    if proc.returncode != 0 or not apk.is_file() or apk.stat().st_size == 0:
        return {
            "status": "build_failed",
            "exit_code": proc.returncode,
            "apk_created": False,
            "log": log,
            "hint": "El modo offline requiere plugins y dependencias Gradle ya almacenados en caché.",
        }
    return {
        "status": "built",
        "exit_code": proc.returncode,
        "apk_created": True,
        "apk_path": str(apk),
        "apk_size_bytes": apk.stat().st_size,
        "log": log,
    }


@app.post("/create-android-app")
def create_app(req: AndroidAppRequest):
    try:
        return _write_project(req)
    except HTTPException:
        raise
    except OSError as exc:
        raise HTTPException(status_code=500, detail=f"No se pudo escribir el proyecto: {exc}") from exc


@app.get("/health")
def health():
    environment = inspect_environment()
    ready = sum(
        1
        for group in environment["tools"].values()
        for tool in group.values()
        if tool["available"]
    )
    return {
        "status": "ok",
        "service": "studio",
        "tools_available": ready,
        "workspace": str(WORKSPACE),
        "mode": os.getenv("KDF_AI_MODE", "offline"),
    }


@app.get("/offline-cache")
def offline_cache():
    status = cache_status()
    status["modules"] = [item for item in status["modules"] if item["module"] == "studio"]
    status["folders"] = [item for item in status["folders"] if item["module"] == "studio"]
    status["module_count"] = len(status["modules"])
    status["folder_count"] = len(status["folders"])
    status["used_bytes"] = sum(item["used_bytes"] for item in status["modules"])
    return status


@app.get("/offline-cache/search")
def offline_cache_search(q: str, limit: int = 40):
    return search_cache("studio", q, limit=limit)
