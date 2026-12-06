"""Sincronización manual de documentación pública hacia caché offline modular."""
from __future__ import annotations
import hashlib, html, re, time, urllib.parse, urllib.request
from html.parser import HTMLParser
from .offline_cache import DEFAULT_QUOTA_BYTES, cache_status, put_bytes
MAX_SOURCE_BYTES = 8 * 1024 * 1024
USER_AGENT = "InfinityOfflineLibrary/1.0 (manual user initiated sync)"
# Documentación oficial; se guardan copias de texto, nunca binarios ni modelos.
SOURCES = {
 "studio": [("android_studio_releases","https://developer.android.com/studio/releases"),("android_build","https://developer.android.com/build/releases/gradle-plugin"),("android_platform_tools","https://developer.android.com/tools/releases/platform-tools"),("pytorch_updates","https://pytorch.org/blog/"),("onnxruntime_docs","https://onnxruntime.ai/docs/")],
 "taller": [("ifixit_repair_guides","https://www.ifixit.com/Guide/"),("ifixit_safety","https://www.ifixit.com/Info/Repair_Guide"),("android_usb_host","https://developer.android.com/develop/connectivity/usb/host"),("android_adb","https://developer.android.com/tools/adb")],
 "chat": [("openai_api_docs","https://platform.openai.com/docs/"),("huggingface_docs","https://huggingface.co/docs"),("ollama_docs","https://docs.ollama.com/"),("llama_cpp_readme","https://github.com/ggml-org/llama.cpp")],
 "terminal": [("termux_docs","https://github.com/termux/termux-packages/wiki/Package-Management"),("termux_packages","https://github.com/termux/termux-packages/wiki"),("python_docs","https://docs.python.org/3/"),("git_docs","https://git-scm.com/docs"),("android_adb","https://developer.android.com/tools/adb")],
}
ALLOWED_REDIRECT_HOSTS = {"platform.openai.com": {"platform.openai.com", "openai.com", "developers.openai.com"}}
class _Text(HTMLParser):
 def __init__(self): super().__init__(convert_charrefs=True); self.parts=[]; self.skip=0
 def handle_starttag(self, tag, attrs):
  if tag in {"script","style","noscript","svg"}: self.skip+=1
  elif tag in {"p","br","li","h1","h2","h3","h4","tr"}: self.parts.append("\n")
 def handle_endtag(self, tag):
  if tag in {"script","style","noscript","svg"} and self.skip: self.skip-=1
  elif tag in {"p","li","h1","h2","h3","h4","tr"}: self.parts.append("\n")
 def handle_data(self, data):
  if not self.skip and data.strip(): self.parts.append(data.strip())
def _fetch(url):
 parsed=urllib.parse.urlparse(url)
 if parsed.scheme!="https" or not parsed.hostname: raise ValueError("Solo se aceptan fuentes HTTPS.")
 req=urllib.request.Request(url,headers={"User-Agent":USER_AGENT,"Accept":"text/html,application/xhtml+xml,text/plain"})
 with urllib.request.urlopen(req,timeout=25) as response:
  final=urllib.parse.urlparse(response.geturl())
  allowed={parsed.hostname, *ALLOWED_REDIRECT_HOSTS.get(parsed.hostname, set())}
  if final.scheme!="https" or final.hostname not in allowed: raise ValueError("Redirección fuera del dominio oficial bloqueada.")
  mime=response.headers.get_content_type()
  if mime not in {"text/html","application/xhtml+xml","text/plain"}: raise ValueError(f"Tipo de contenido no documental: {mime}")
  raw=response.read(MAX_SOURCE_BYTES+1)
 if len(raw)>MAX_SOURCE_BYTES: raise ValueError("Fuente mayor a 8 MiB.")
 parser=_Text(); parser.feed(raw.decode("utf-8","replace"))
 text=re.sub(r"[ \t]+"," ",html.unescape(" ".join(parser.parts)))
 return re.sub(r"\n\s*\n+","\n\n",text).strip().encode("utf-8")
def sync_module(module, *, root=None, quota_bytes=DEFAULT_QUOTA_BYTES):
 key=module.lower().strip()
 if key not in SOURCES: raise ValueError(f"Módulo no admitido: {module}. Usa {', '.join(SOURCES)}.")
 results=[]
 for name,url in SOURCES[key]:
  try:
   body=_fetch(url); stamp=time.strftime("%Y%m%d",time.gmtime())
   saved=put_bytes(key,"knowledge",f"{name}-{stamp}.txt",body,root=root,quota_bytes=quota_bytes)
   results.append({"name":name,"url":url,"status":"cached","bytes":len(body),"sha256":hashlib.sha256(body).hexdigest(),"used_bytes":saved["used_bytes"]})
  except Exception as exc: results.append({"name":name,"url":url,"status":"error","error":str(exc)[:400]})
 return {"module":key,"quota_bytes":quota_bytes,"results":results,"cached":sum(x["status"]=="cached" for x in results),"cache_status":cache_status(root=root,quota_bytes=quota_bytes)}
def sync_all(*,root=None,quota_bytes=DEFAULT_QUOTA_BYTES): return {m:sync_module(m,root=root,quota_bytes=quota_bytes) for m in SOURCES}
