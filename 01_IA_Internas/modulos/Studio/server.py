from __future__ import annotations

import hashlib
import html
import json
import os
import re
import shutil
import subprocess
import tempfile
import time
import zipfile
from pathlib import Path

from fastapi import FastAPI, HTTPException
from fastapi.responses import FileResponse, HTMLResponse
from starlette.background import BackgroundTask
from pydantic import BaseModel

from .tools.inspeccionar_entorno import inspect_environment
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status

app = FastAPI(title="Infinity Studio", version="2.0.0")
WORKSPACE = Path(
    os.getenv("INFINITY_STUDIO_WORKSPACE", Path.home() / ".infinity" / "studio" / "projects")
).expanduser()


class AndroidAppRequest(BaseModel):
    name: str
    package: str = "com.infinity.app"
    kotlin_code: str | None = None
    java_code: str | None = None


class WebAppRequest(BaseModel):
    name: str
    app_type: str = "pwa"
    description: str = "Aplicación creada con Infinity Studio"

class ProjectBuildRequest(BaseModel):
    project: str
    target: str = "apk"
    timeout_seconds: int = 300

class ProjectFileRequest(BaseModel):
    project: str
    path: str
    content: str
    confirm: bool = False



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
    gradle_properties = [
        "org.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8",
        "org.gradle.daemon=false",
        "android.useAndroidX=true",
        "kotlin.code.style=official",
    ]
    native_aapt2 = shutil.which("aapt2")
    if native_aapt2 and os.getenv("TERMUX_VERSION"):
        gradle_properties.append(f"android.aapt2FromMavenOverride={native_aapt2}")
    (project_dir / "gradle.properties").write_text("\n".join(gradle_properties) + "\n", encoding="utf-8")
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
@media(max-width:720px){.grid,.tool-groups{grid-template-columns:1fr}.wide{grid-column:auto}header{position:static}}
</style>
</head>
<body>
<header><div class="brand">∞ INFINITY STUDIO</div><div class="sub">Entorno de creación y desarrollo · Puerto 4443</div>
<nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4442/">Taller / Tools</a><a href="http://127.0.0.1:4447/">Media</a><a href="http://127.0.0.1:4451/">MCP · Skills</a><a href="http://127.0.0.1:3333/">Catálogo de aplicaciones</a></nav></header>
<main><section class="grid">
<div class="card wide"><h1>Studio: desarrollo y creación</h1><p>Comprueba las herramientas instaladas y crea estructuras de proyectos Android. La creación genera archivos fuente; no afirma que la app compile hasta pasar una compilación real.</p><div id="summary" class="status">Leyendo el entorno…</div></div>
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
<div class="card wide"><h2>Biblioteca de herramientas y motores</h2><p>Funciones conectadas a los endpoints actuales y componentes de referencia identificados en KDF-STUDIO-TOOLS, KDF-Tools y studio-ao-imagen. Una referencia no se presenta como ejecutable hasta integrar y validar su adaptador.</p><div id="capabilities" class="status">Cargando catálogo de funciones…</div><button id="reloadCapabilities" type="button">Actualizar biblioteca</button></div>
<div class="card wide"><h2>Crear Web / PWA</h2><p>Genera un proyecto Vite + React 19 + TypeScript + Tailwind. La opción PWA incluye manifiesto y service worker. La descarga ZIP excluye node_modules, .git, build y archivos .env.</p><label for="webName">Nombre del proyecto</label><input id="webName" placeholder="Mi aplicación"><label for="webType">Tipo</label><select id="webType"><option value="pwa">PWA instalable</option><option value="web">Aplicación web</option></select><button id="createWeb" type="button">Crear proyecto web</button><button id="buildWeb" type="button">Instalar dependencias y compilar</button><div id="webStatus" class="status">Listo para crear.</div></div>
<div class="card wide"><h2>Proyectos de Studio</h2><div id="projects" class="status">Cargando proyectos…</div><div class="small" style="margin-top:12px">Compilación local: Studio resuelve dependencias Gradle automáticamente; en Termux usa AAPT2 nativo y límites de memoria adaptados.</div><label for="buildProject">Proyecto a compilar</label><select id="buildProject"><option value="">Selecciona un proyecto</option></select><select id="buildTarget"><option value="apk">APK Debug</option><option value="aab">AAB Release (sin firma de publicación)</option></select><button id="buildProjectBtn" type="button">Compilar</button><button id="reloadProjects" type="button">Actualizar proyectos</button></div>
<div class="card wide"><h2>Explorador y editor de código</h2><p>Abre archivos de un proyecto generado por Studio. Guardar exige confirmación y crea una copia de respaldo antes de escribir.</p><label for="editorProject">Proyecto</label><select id="editorProject"><option value="">Selecciona un proyecto</option></select><button id="loadProjectFiles" type="button">Cargar archivos</button><label for="editorFile">Archivo</label><select id="editorFile"><option value="">Selecciona un archivo</option></select><textarea id="editorContent" spellcheck="false" placeholder="El contenido del archivo aparecerá aquí."></textarea><button id="readProjectFile" type="button">Abrir archivo</button><button id="saveProjectFile" type="button">Guardar cambios</button><div id="editorStatus" class="status" style="margin-top:10px">Editor listo.</div></div></section></main>
<script>
const $=id=>document.getElementById(id);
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
async function buildWebProject(){
 const name=$("webName").value.trim();if(!name)throw new Error("Escribe el nombre del proyecto.");
 const r=await fetch("/build-web",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({project:name,timeout_seconds:900})});
 const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
 $("webStatus").textContent=JSON.stringify(d,null,2);
}
async function createWebProject(){
 const name=$("webName").value.trim();if(!name)throw new Error("Escribe el nombre del proyecto.");
 const r=await fetch("/create-web-app",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({name,app_type:$("webType").value})});
 const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
 $("webStatus").textContent=JSON.stringify(d,null,2)+"\nExportar ZIP: "+d.export_url;
 await loadProjects();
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
 }
}
$("refresh").onclick=()=>loadTools().catch(e=>$("summary").textContent=e.message);
$("reloadProjects").onclick=()=>loadProjects().catch(e=>$("projects").textContent=e.message);
$("createWeb").onclick=()=>createWebProject().catch(e=>$("webStatus").textContent=e.message);
$("buildWeb").onclick=()=>buildWebProject().catch(e=>$("webStatus").textContent=e.message);
$("loadProjectFiles").onclick=()=>loadProjectFilesAction().catch(e=>$("editorStatus").textContent=e.message);
$("readProjectFile").onclick=()=>readProjectFileAction().catch(e=>$("editorStatus").textContent=e.message);
$("saveProjectFile").onclick=()=>saveProjectFileAction().catch(e=>$("editorStatus").textContent=e.message);
$("buildProjectBtn").onclick=async()=>{
 const project=$("buildProject").value;
 if(!project){$("result").textContent="Selecciona primero un proyecto.";return;}
 $("buildProjectBtn").disabled=true;$("result").textContent="Ejecutando Gradle y resolviendo dependencias…";
 try{
  const r=await fetch("/build",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({project,target:$("buildTarget").value,timeout_seconds:600})});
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
loadTools().catch(e=>$("summary").textContent=e.message);loadProjects().catch(e=>$("projects").textContent=e.message);$("reloadCapabilities").onclick=()=>loadCapabilities().catch(e=>$("capabilities").textContent=e.message);loadCapabilities().catch(e=>$("capabilities").textContent=e.message);
$("cognitiveScan").onclick=async()=>{ $("cognitiveScan").disabled=true;$("cognitiveStatus").textContent="Analizando archivos y dependencias…";try{const result=await cognitiveRequest("/cognitive/scan","POST");$("cognitiveStatus").textContent=JSON.stringify(result,null,2);await loadCognitive()}catch(e){$("cognitiveStatus").textContent=e.message}finally{$("cognitiveScan").disabled=false}};
$("githubSync").onclick=async()=>{ $("githubSync").disabled=true;$("githubChanges").textContent="Consultando GitHub…";try{const result=await cognitiveRequest("/cognitive/github/sync","POST");$("githubChanges").textContent=JSON.stringify(result,null,2);await loadCognitive()}catch(e){$("githubChanges").textContent=e.message}finally{$("githubSync").disabled=false}};
loadCognitive().catch(e=>$("cognitiveStatus").textContent=e.message);autoSyncGithub();setInterval(autoSyncGithub,300000);
$("githubPull").onclick=async()=>{if(!confirm("Se ejecutará git fetch y git pull --ff-only en main. Solo continuará si el clon está limpio. ¿Actualizar el clon local?"))return;$("githubPull").disabled=true;$("githubChanges").textContent="Actualizando clon local y reconstruyendo el índice…";try{const result=await cognitiveRequest("/cognitive/github/pull","POST",{confirm:true});$("githubChanges").textContent=JSON.stringify(result,null,2);await loadCognitive()}catch(e){$("githubChanges").textContent=e.message}finally{$("githubPull").disabled=false}};
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="studio";s.dataset.label="Studio";document.head.appendChild(s)})();</script>
</body></html>"""


@app.get("/", response_class=HTMLResponse)
def home():
    return HTML


@app.get("/tools")
def list_tools():
    return inspect_environment()


@app.get("/tool-catalog")
def tool_catalog():
    """Inventario real de herramientas Studio; distingue código disponible de referencias aún no adaptadas."""
    root = Path(__file__).resolve().parent
    groups = []
    local_tools = []
    for folder in (root / "tools", root / "suite"):
        if folder.is_dir():
            for item in sorted(folder.rglob("*")):
                if item.is_file() and item.suffix.lower() in {".py", ".sh", ".json"}:
                    rel = item.relative_to(root).as_posix()
                    local_tools.append({
                        "name": rel,
                        "description": "Archivo disponible en el repositorio; no se ejecuta automáticamente.",
                        "status": "available",
                        "status_label": "Código disponible · ejecución controlada",
                    })
    groups.append({"name": "Herramientas locales de Studio", "items": local_tools})
    groups.append({"name": "Funciones de KDF-STUDIO-TOOLS / KDF-Tools", "items": [
        {"name": "Constructor de proyectos Android", "description": "Crear estructura Kotlin/Java desde /create-android-app.", "status": "available", "status_label": "API disponible"},
        {"name": "Compilación APK Debug / AAB Release", "description": "Gradle resuelve dependencias, usa AAPT2 nativo en Termux y verifica el artefacto generado.", "status": "available", "status_label": "API disponible · firma de publicación AAB pendiente"},
        {"name": "Constructor Web / PWA", "description": "Genera Vite + React 19 + TypeScript + Tailwind, instala dependencias, compila y exporta ZIP.", "status": "available", "status_label": "API disponible · requiere conexión al instalar dependencias"},
        {"name": "Inspección del entorno", "description": "Git, Python, Node/npm, Java/Kotlin, Gradle, ADB/Fastboot, AAPT/AAPT2/AIDL, firma, multimedia y SDK Android.", "status": "available", "status_label": "API disponible"},
        {"name": "Orquestador de agentes, visor de código y terminal", "description": "Componentes encontrados en el código Android de KDF-STUDIO-TOOLS; falta adaptador web validado.", "status": "reference_only", "status_label": "Referencia · no conectada"},
        {"name": "Antigravity CLI y autocorrección", "description": "Referencias encontradas en Studio APK; no se ejecuta como herramienta Python de Termux.", "status": "reference_only", "status_label": "Referencia · no conectada"},
    ]})
    groups.append({"name": "Funciones de Studio AO Imagen", "items": [
        {"name": "Editor por capas, proyectos, proveedores IA y cola de generación", "description": "Funciones identificadas en studio-ao-imagen; requieren integrar proveedor y almacenamiento al servicio Media.", "status": "reference_only", "status_label": "Pendiente de integración"},
    ]})
    groups.append({"name": "Funciones Android de KDF-STUDIO-TOOLS", "items": [
        {"name": "Preferencias, temas, navegación y categorías", "description": "Estado Compose, categorías de dispositivo, marca, procesador y modo de conexión.", "status": "android_reference", "status_label": "Android · integrar en APK"},
        {"name": "Escaneo de entorno y detección automática de endpoints", "description": "Inicialización de preferencias, descubrimiento multi-link y selección de endpoint.", "status": "reference_only", "status_label": "Adaptador pendiente"},
        {"name": "Selección de modelos IA locales y consulta del orquestador", "description": "Catálogo de modelos, selección de motor local y balanceo de inferencia.", "status": "reference_only", "status_label": "Adaptador pendiente"},
        {"name": "Función 1 · catálogo, diagnóstico USB y órdenes", "description": "Catálogo de servicios, diagnóstico USB, folio y flujo comercial; pagos requieren proveedor seguro.", "status": "reference_only", "status_label": "Referencia · no conectada"},
        {"name": "Función 2 · ejecución de servicio IA", "description": "Enrutamiento de solicitudes de servicio a IA y presentación de resultados.", "status": "reference_only", "status_label": "Adaptador pendiente"},
        {"name": "Función 3 · operaciones de reparación USB", "description": "Selección de plataforma/operación y comandos personalizados; no se habilitan escrituras ni flasheos automáticos.", "status": "restricted", "status_label": "Restringida · diseño seguro pendiente"},
        {"name": "Función 4 · sincronización de cuentas", "description": "Sincronización de cuentas; requiere bóveda criptográfica segura y consentimiento.", "status": "restricted", "status_label": "Seguridad pendiente"},
        {"name": "Función 5 · verificación DNS y AdGuard", "description": "Comprobación de configuración DNS y filtrado.", "status": "reference_only", "status_label": "Adaptador pendiente"},
        {"name": "Agentes ANC Relay y bitácora", "description": "Selección de agente, eventos de misión y consulta de bitácora.", "status": "reference_only", "status_label": "Adaptador pendiente"},
        {"name": "Observabilidad, telemetría y métricas", "description": "Métricas locales de rendimiento, batería, memoria, temperatura y estado.", "status": "partial", "status_label": "Parcial · depende del dispositivo"},
        {"name": "RAG y búsqueda vectorial", "description": "Búsqueda semántica y resultados recuperados desde la base vectorial.", "status": "available", "status_label": "Disponible en núcleo Infinity"},
        {"name": "Voz · reconocimiento, TTS y lectura automática", "description": "Reconocimiento de voz, síntesis y reproducción automática.", "status": "partial", "status_label": "Parcial · permisos Android pendientes"},
        {"name": "Adjuntar archivos y compartir conversación/logs", "description": "Adjuntos, exportación ZIP y exportación de conversaciones y bitácoras.", "status": "reference_only", "status_label": "Adaptador pendiente"},
        {"name": "Compilación APK en Termux", "description": "Compilar proyectos Android con Gradle y verificar artefactos.", "status": "available", "status_label": "API de compilación disponible"},
        {"name": "Preflight de permisos Android", "description": "Revisar permisos requeridos antes de activar funciones USB, voz o segundo plano.", "status": "reference_only", "status_label": "Integración APK pendiente"},
        {"name": "Editor YAML y visor de scripts", "description": "Inspección de configuración y scripts con validación antes de guardar.", "status": "partial", "status_label": "Editor web disponible"},
        {"name": "Servicio Android foreground y notificaciones", "description": "KdfForegroundOrchestratorService para operación persistente visible con notificación.", "status": "android_reference", "status_label": "Código Android · integrar en APK"},
        {"name": "Comandos Cloud Shell y comandos personalizados", "description": "Ejecución arbitraria de comandos en el origen; no se conecta al runtime allowlisted.", "status": "blocked", "status_label": "Bloqueado · no ejecutar comandos arbitrarios"},
        {"name": "Modo seguro, bloqueadores, limpieza y EDL", "description": "Funciones heredadas de reparación con efectos sobre el dispositivo.", "status": "restricted", "status_label": "Solo revisión manual y permisos explícitos"},
        {"name": "StressLab · CPU/RAM/almacenamiento/red y pruebas APK", "description": "Banco de estrés con riesgo de sobrecalentamiento, consumo y bloqueo del dispositivo.", "status": "restricted", "status_label": "Sandbox y límites térmicos pendientes"},
    ]})
    groups.append({"name": "Componentes visuales y modelos KDF Studio", "items": [
        {"name": "KdfStudioCompleteScreen y KdfSuperLuxAoScreens", "description": "Pantallas Compose completas y componentes premium de referencia para la APK.", "status": "android_reference", "status_label": "Referencia visual"},
        {"name": "KdfOrchestratorScreens y KdfScreens", "description": "Pantallas de orquestación, herramientas, diagnóstico y navegación.", "status": "android_reference", "status_label": "Referencia visual"},
        {"name": "KdfViewModel y KdfModels", "description": "Estado de UI, operaciones, modelos de dispositivo, métricas y resultados.", "status": "android_reference", "status_label": "Modelo Android de referencia"},
    ]})
    return {"module": "studio", "groups": groups, "policy": {"auto_execute_discovered_code": False, "build_requires_validation": True}}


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
    target.parent.mkdir(parents=True, exist_ok=True)
    backup = None
    if target.exists():
        backup = WORKSPACE.parent / "backups" / _project_slug(req.project) / Path(req.path)
        backup.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(target, backup)
    target.write_text(req.content, encoding="utf-8")
    return {"status": "saved", "project": _project_slug(req.project), "path": req.path,
            "backup": str(backup) if backup else None,
            "validation": "syntax_checked" if suffix in {".py", ".json", ".js", ".sh", ".bash"} else "saved_build_required"}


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
    build_env = os.environ.copy()
    prefix = build_env.get("PREFIX", "")
    if prefix:
        sdk_default = Path(prefix) / "opt" / "android-sdk"
        java_default = Path(prefix) / "lib" / "jvm" / "java-21-openjdk"
        if not build_env.get("ANDROID_HOME") and sdk_default.is_dir():
            build_env["ANDROID_HOME"] = str(sdk_default)
        build_env.setdefault("ANDROID_SDK_ROOT", build_env.get("ANDROID_HOME", ""))
        if not build_env.get("JAVA_HOME") and java_default.is_dir():
            build_env["JAVA_HOME"] = str(java_default)
    build_env["GRADLE_OPTS"] = (build_env.get("GRADLE_OPTS", "") + " -Dorg.gradle.daemon=false").strip()
    if req.target not in {"apk", "aab"}:
        raise HTTPException(status_code=422, detail="El destino debe ser apk o aab.")
    gradle_task = "assembleDebug" if req.target == "apk" else "bundleRelease"
    gradle_args = [gradle, "--no-daemon", "--stacktrace", gradle_task]
    native_aapt2 = shutil.which("aapt2")
    if native_aapt2 and "TERMUX_VERSION" in build_env:
        gradle_args.insert(1, f"-Pandroid.aapt2FromMavenOverride={native_aapt2}")
    try:
        proc = subprocess.run(
            gradle_args,
            cwd=project_dir,
            capture_output=True,
            text=True,
            timeout=timeout,
            check=False,
            env=build_env,
        )
    except subprocess.TimeoutExpired as exc:
        raise HTTPException(status_code=504, detail=f"Gradle superó el límite de {timeout} segundos.") from exc
    except OSError as exc:
        raise HTTPException(status_code=500, detail=f"No se pudo ejecutar Gradle: {exc}") from exc

    artifact = (
        project_dir / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
        if req.target == "apk"
        else project_dir / "app" / "build" / "outputs" / "bundle" / "release" / "app-release.aab"
    )
    log = ((proc.stdout or "") + "\n" + (proc.stderr or ""))[-12000:]
    if proc.returncode != 0 or not artifact.is_file() or artifact.stat().st_size == 0:
        return {
            "status": "build_failed",
            "target": req.target,
            "exit_code": proc.returncode,
            "artifact_created": False,
            "log": log,
            "hint": "Studio resuelve dependencias automáticamente. Para publicar un AAB release se requiere configurar una firma de publicación.",
        }
    try:
        with zipfile.ZipFile(artifact) as archive:
            corrupt_member = archive.testzip()
        if corrupt_member:
            return {"status": "artifact_invalid", "target": req.target,
                    "artifact_created": True, "artifact_path": str(artifact),
                    "verification": {"archive_valid": False, "corrupt_member": corrupt_member},
                    "log": log}
    except (OSError, zipfile.BadZipFile) as exc:
        return {"status": "artifact_invalid", "target": req.target,
                "artifact_created": True, "artifact_path": str(artifact),
                "verification": {"archive_valid": False, "error": str(exc)[:500]},
                "log": log}

    signature = {"checked": False, "valid": None, "detail": "apksigner no está instalado."}
    if req.target == "apk":
        apksigner = shutil.which("apksigner")
        if apksigner:
            try:
                checked = subprocess.run([apksigner, "verify", "--verbose", str(artifact)],
                                         capture_output=True, text=True, timeout=20, check=False)
                signature = {"checked": True, "valid": checked.returncode == 0,
                             "detail": ((checked.stdout or "") + (checked.stderr or ""))[-2000:]}
                if checked.returncode != 0:
                    return {"status": "artifact_invalid", "target": req.target,
                            "artifact_created": True, "artifact_path": str(artifact),
                            "verification": {"archive_valid": True, "signature": signature},
                            "log": log}
            except (OSError, subprocess.TimeoutExpired) as exc:
                signature = {"checked": True, "valid": None, "detail": str(exc)[:500]}

    digest_builder = hashlib.sha256()
    with artifact.open("rb") as artifact_stream:
        for chunk in iter(lambda: artifact_stream.read(1024 * 1024), b""):
            digest_builder.update(chunk)
    digest = digest_builder.hexdigest()
    return {
        "status": "built",
        "target": req.target,
        "exit_code": proc.returncode,
        "artifact_created": True,
        "artifact_path": str(artifact),
        "artifact_size_bytes": artifact.stat().st_size,
        "sha256": digest,
        "signed": signature["valid"] if req.target == "apk" else False,
        "verification": {"archive_valid": True, "signature": signature},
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


@app.post("/build-web")
def build_web_project(req: ProjectBuildRequest):
    slug = _project_slug(req.project)
    project_dir = (WORKSPACE / slug).resolve()
    if project_dir.parent != WORKSPACE.resolve() or not project_dir.is_dir():
        raise HTTPException(status_code=404, detail="No existe ese proyecto web de Studio.")
    if not (project_dir / "package.json").is_file():
        raise HTTPException(status_code=400, detail="El proyecto no contiene package.json.")
    npm = shutil.which("npm")
    if not npm:
        raise HTTPException(status_code=503, detail="Node.js/npm no está instalado. Ejecuta el instalador de Infinity para preparar el entorno.")
    timeout = max(60, min(int(req.timeout_seconds), 900))
    logs = []
    started = time.monotonic()
    for command in ([npm, "install", "--no-audit", "--no-fund"], [npm, "run", "build"]):
        try:
            proc = subprocess.run(command, cwd=project_dir, capture_output=True, text=True,
                                  timeout=max(30, timeout - int(time.monotonic() - started)), check=False,
                                  env=os.environ.copy())
        except subprocess.TimeoutExpired as exc:
            raise HTTPException(status_code=504, detail="La construcción web superó el tiempo límite.") from exc
        except OSError as exc:
            raise HTTPException(status_code=500, detail=f"No se pudo ejecutar npm: {exc}") from exc
        logs.append("$ " + " ".join(command) + "\n" + (proc.stdout or "") + "\n" + (proc.stderr or ""))
        if proc.returncode != 0:
            return {"status": "build_failed", "exit_code": proc.returncode,
                    "log": "\n".join(logs)[-16000:],
                    "hint": "Studio instaló dependencias y ejecutó el script build declarado en package.json."}
    dist = project_dir / "dist"
    artifacts = [{"path": str(item.relative_to(project_dir)), "size_bytes": item.stat().st_size}
                 for item in dist.rglob("*") if item.is_file()] if dist.is_dir() else []
    return {"status": "built", "project": slug, "artifact_directory": str(dist),
            "artifacts": artifacts, "log": "\n".join(logs)[-16000:]}


@app.post("/create-web-app")
def create_web_app(req: WebAppRequest):
    slug = _project_slug(req.name)
    if req.app_type not in {"web", "pwa"}:
        raise HTTPException(status_code=422, detail="Tipo de aplicación no admitido; usa web o pwa.")
    WORKSPACE.mkdir(parents=True, exist_ok=True)
    project_dir = (WORKSPACE / slug).resolve()
    if project_dir.parent != WORKSPACE.resolve():
        raise HTTPException(status_code=400, detail="Ruta de proyecto no permitida.")
    if project_dir.exists():
        raise HTTPException(status_code=409, detail="Ya existe un proyecto con ese nombre.")
    package_name = re.sub(r"[^a-z0-9-]+", "-", slug.lower()).strip("-") or "infinity-app"
    safe_html_name = html.escape(req.name, quote=True)
    safe_js_name = json.dumps(req.name, ensure_ascii=True)
    safe_js_description = json.dumps(req.description, ensure_ascii=True)
    (project_dir / "src").mkdir(parents=True)
    (project_dir / "public").mkdir()
    files = {
        "package.json": {
            "name": package_name, "private": True, "version": "1.0.0",
            "type": "module", "scripts": {"dev": "vite --host 0.0.0.0", "build": "tsc -b && vite build", "preview": "vite preview --host 0.0.0.0"},
            "dependencies": {"@vitejs/plugin-react": "latest", "vite": "latest", "react": "^19.0.0", "react-dom": "^19.0.0"},
            "devDependencies": {"typescript": "latest", "tailwindcss": "^3.4.17", "postcss": "latest", "autoprefixer": "latest", "@types/react": "latest", "@types/react-dom": "latest"}
        },
        "index.html": "<!doctype html>\n<html lang=\"es\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"><meta name=\"theme-color\" content=\"#120d1c\"><title>" + safe_html_name + "</title><link rel=\"manifest\" href=\"/manifest.webmanifest\"></head><body><div id=\"root\"></div><script type=\"module\" src=\"/src/main.tsx\"></script></body></html>\n",
        "vite.config.ts": "import { defineConfig } from 'vite'\nimport react from '@vitejs/plugin-react'\nexport default defineConfig({ plugins: [react()] })\n",
        "tsconfig.json": json.dumps({"compilerOptions": {"target": "ES2022", "useDefineForClassFields": True, "lib": ["ES2022", "DOM", "DOM.Iterable"], "module": "ESNext", "skipLibCheck": True, "moduleResolution": "Bundler", "allowImportingTsExtensions": True, "resolveJsonModule": True, "isolatedModules": True, "noEmit": True, "jsx": "react-jsx", "strict": True, "noUnusedLocals": True, "noUnusedParameters": True}, "include": ["src"]}, indent=2) + "\n",
        "tailwind.config.js": "export default { content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'], theme: { extend: {} }, plugins: [] }\n",
        "postcss.config.js": "export default { plugins: { tailwindcss: {}, autoprefixer: {} } }\n",
        "src/main.tsx": "import React from 'react'\nimport { createRoot } from 'react-dom/client'\nimport App from './App'\nimport './index.css'\ncreateRoot(document.getElementById('root')!).render(<React.StrictMode><App /></React.StrictMode>)\n",
        "src/App.tsx": "export default function App(){return <main className=\"min-h-screen bg-[#100b18] text-white p-8\"><section className=\"mx-auto max-w-3xl rounded-3xl border border-amber-300/30 bg-[#1a1424] p-8 shadow-2xl\"><p className=\"text-amber-300 tracking-[.3em] text-sm\">INFINITY STUDIO</p><h1 className=\"mt-3 text-4xl font-bold\">{" + safe_js_name + "}</h1><p className=\"mt-4 text-zinc-300\">{" + safe_js_description + "}</p><button className=\"mt-7 rounded-xl bg-amber-300 px-5 py-3 font-bold text-black\" onClick={()=>alert('Tu proyecto Infinity está listo para evolucionar.')}>Comenzar</button></section></main>}\n",
        "src/index.css": "@tailwind base;\n@tailwind components;\n@tailwind utilities;\n:root{font-family:Inter,system-ui,sans-serif;color-scheme:dark}body{margin:0}\n",
        "README.md": "# " + req.name + "\n\n" + req.description + "\n\n## Desarrollo\n\n```bash\nnpm install\nnpm run dev\n```\n\n## Producción\n\n```bash\nnpm run build\n```\n\nProyecto generado por Infinity Studio.\n",
    }
    if req.app_type == "pwa":
        files["public/manifest.webmanifest"] = json.dumps({"name": req.name, "short_name": req.name[:12], "start_url": "/", "display": "standalone", "background_color": "#100b18", "theme_color": "#120d1c", "icons": []}, ensure_ascii=False, indent=2) + "\n"
        files["public/sw.js"] = "const CACHE='infinity-pwa-v1';self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(['/','/manifest.webmanifest']))));self.addEventListener('fetch',e=>{if(e.request.method==='GET')e.respondWith(caches.match(e.request).then(r=>r||fetch(e.request)))})\n"
        files["src/main.tsx"] += "if('serviceWorker' in navigator)window.addEventListener('load',()=>navigator.serviceWorker.register('/sw.js').catch(console.error));\n"
    for relative, value in files.items():
        target = project_dir / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(value if isinstance(value, str) else json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    metadata = {"name": req.name, "slug": slug, "type": req.app_type, "framework": "Vite + React 19 + TypeScript + Tailwind", "created_by": "Infinity Studio", "build_status": "not_built"}
    (project_dir / "infinity-project.json").write_text(json.dumps(metadata, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return {"status": "created", "project": slug, "type": req.app_type, "path": str(project_dir), "build_command": "npm install && npm run build", "export_url": "/export/" + slug}


@app.get("/export/{project}")
def export_project(project: str):
    slug = _project_slug(project)
    project_dir = (WORKSPACE / slug).resolve()
    if project_dir.parent != WORKSPACE.resolve() or not project_dir.is_dir():
        raise HTTPException(status_code=404, detail="No existe el proyecto solicitado.")
    fd, archive_path = tempfile.mkstemp(prefix="infinity-" + slug + "-", suffix=".zip", dir=str(WORKSPACE))
    os.close(fd)
    excluded = {".git", "node_modules", ".gradle", "build", "dist", ".idea", "__pycache__"}
    try:
        with zipfile.ZipFile(archive_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
            for item in project_dir.rglob("*"):
                if not item.is_file() or item.is_symlink():
                    continue
                relative = item.relative_to(project_dir)
                if any(part in excluded or part.casefold().startswith(".env") for part in relative.parts):
                    continue
                archive.write(item, Path(slug) / relative)
        return FileResponse(archive_path, filename=slug + ".zip", media_type="application/zip", background=BackgroundTask(lambda: Path(archive_path).unlink(missing_ok=True)))
    except Exception:
        try:
            os.unlink(archive_path)
        except OSError:
            pass
        raise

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


@app.get("/capabilities")
def capabilities():
    """Inventario de herramientas Studio descubierto sin ejecutar código."""
    items = module_tools("studio")
    return {"module": "studio", "tool_count": len(items), "tools": items,
            "policy": {"discovery_executes_code": False, "execution_requires_permission": True}}


@app.get("/offline-cache")
def offline_cache():
    """Uso de caché offline por carpeta, con cuota predeterminada de 200 MiB."""
    return cache_status()
