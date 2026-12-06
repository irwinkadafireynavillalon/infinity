#!/usr/bin/env python3
"""Radar Infinity. Configuración sensible opcional en ~/.config/infinity/radar.json.
Nunca incluye nombres personales en el código ni los envía salvo consultas que el dueño
haya guardado explícitamente y ejecute con --run.
"""
from __future__ import annotations
import argparse, hashlib, json, socket, subprocess, sys, urllib.parse, urllib.request, xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path

CONFIG = Path.home()/".config"/"infinity"/"radar.json"
STATE = Path.home()/".local/share/infinity/radar/state.json"
LOG = Path.home()/".local/share/infinity/radar/log.jsonl"
CACHE = Path.home()/".cache/infinity/offline/radar/knowledge/latest.json"
DEFAULT = {
 "family_queries": [], "government_queries": [],
 "local_topics": ["San Luis Potosí noticias", "Soledad de Graciano Sánchez noticias", "Ciudad Valles noticias"],
 "zones": [{"name":"San Luis Potosí, SLP","lat":22.1565,"lon":-100.9855}],
 "verified_domains": ["gob.mx","slp.gob.mx","interapas.mx","conagua.gob.mx","pulsoslp.com.mx","elsoldesanluis.com.mx"],
 "ports": [[4444,"Inferencia Infinity"],[4445,"Orquestador Infinity"]]
}
def load_config():
 if not CONFIG.exists(): return DEFAULT
 data=json.loads(CONFIG.read_text(encoding="utf-8")); merged={**DEFAULT,**data}
 CONFIG.chmod(0o600); return merged
def port_ok(port):
 try:
  with socket.create_connection(("127.0.0.1",int(port)),timeout=.5): return True
 except OSError: return False
def fetch_weather(zone):
 q=urllib.parse.urlencode({"latitude":zone["lat"],"longitude":zone["lon"],"current":"temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m","daily":"temperature_2m_max,temperature_2m_min,precipitation_probability_max","timezone":"America/Mexico_City","forecast_days":1})
 try:
  req=urllib.request.Request("https://api.open-meteo.com/v1/forecast?"+q,headers={"User-Agent":"InfinityRadar/5.0"})
  with urllib.request.urlopen(req,timeout=12) as r: data=json.loads(r.read().decode())
  return {"zone":zone["name"],"current":data.get("current",{}),"daily":data.get("daily",{})}
 except Exception as exc: return {"zone":zone["name"],"error":str(exc)}
def rss(query, category, strict, domains, max_items=5):
 url="https://news.google.com/rss/search?"+urllib.parse.urlencode({"q":query,"hl":"es-419","gl":"MX","ceid":"MX:es-419"})
 req=urllib.request.Request(url,headers={"User-Agent":"Mozilla/5.0 (compatible; InfinityRadar/5.0)"})
 out=[]
 try:
  with urllib.request.urlopen(req,timeout=12) as r: root=ET.fromstring(r.read(3*1024*1024))
  for item in root.findall(".//item"):
   title=(item.findtext("title") or "").strip(); link=(item.findtext("link") or "").strip()
   source=item.find("source"); source_name=(source.text or "").strip() if source is not None else ""
   source_url=source.attrib.get("url",link) if source is not None else link
   if strict and not any(domain.lower() in (source_url+" "+source_name).lower() for domain in domains): continue
   out.append({"id":hashlib.sha256(f"{category}|{query}|{title}|{link}".encode()).hexdigest()[:20],"category":category,"query":query,"title":title,"source":source_name,"date":item.findtext("pubDate"),"link":link})
   if len(out)>=max_items: break
 except Exception as exc: return [{"category":category,"query":query,"error":str(exc)}]
 return out
def main():
 p=argparse.ArgumentParser(description="Infinity Radar local/offline cache and opt-in public RSS/weather")
 p.add_argument("--run",action="store_true",help="Autoriza consultas de red definidas en la configuración local")
 p.add_argument("--only-family",action="store_true"); p.add_argument("--only-news",action="store_true"); p.add_argument("--all",action="store_true"); p.add_argument("--quiet",action="store_true")
 args=p.parse_args(); cfg=load_config(); STATE.parent.mkdir(parents=True,exist_ok=True); CACHE.parent.mkdir(parents=True,exist_ok=True)
 try: state=json.loads(STATE.read_text())
 except Exception: state={"seen_ids":[]}
 seen=set(state.get("seen_ids",[])); health={"timestamp":datetime.now(timezone.utc).isoformat(),"python":sys.version.split()[0],"ports":{f"{label} ({port})":port_ok(port) for port,label in cfg["ports"]}}
 weather=[]; items=[]
 if args.run:
  if not args.only_family:
   weather=[fetch_weather(z) for z in cfg["zones"]]
  queries=[]
  if not args.only_news:
   queries += [(q,"FAMILIA",False) for q in cfg["family_queries"]]
   if not args.only_family: queries += [(q,"GOBIERNO_PUBLICO",False) for q in cfg["government_queries"]]
  if not args.only_family: queries += [(q,"ZONAS",True) for q in cfg["local_topics"]]
  for q,cat,strict in queries: items.extend(rss(q,cat,strict,cfg["verified_domains"]))
 else:
  try:
   cached=json.loads(CACHE.read_text()); items=cached.get("news",[]); weather=cached.get("weather",[])
  except Exception: pass
 if args.only_family: items=[item for item in items if item.get("category")=="FAMILIA"]
 if args.only_news: items=[item for item in items if item.get("category")=="ZONAS"]
 new=[]
 for item in items:
  if "id" not in item: continue
  if args.all or item["id"] not in seen: new.append(item)
  seen.add(item["id"])
 state={"seen_ids":list(seen)[-15000:],"last_run":health["timestamp"]}; STATE.write_text(json.dumps(state,ensure_ascii=False,indent=2)); STATE.chmod(0o600)
 cache={"timestamp":health["timestamp"],"weather":weather,"news":items}; CACHE.parent.mkdir(parents=True,exist_ok=True); CACHE.write_text(json.dumps(cache,ensure_ascii=False,indent=2)); CACHE.chmod(0o600)
 with LOG.open("a",encoding="utf-8") as f: f.write(json.dumps({"timestamp":health["timestamp"],"new_items":len(new),"network_enabled":args.run})+"\n")
 if new and subprocess.call(["sh","-c","command -v termux-notification >/dev/null 2>&1"],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)==0:
  first=new[0]
  try: subprocess.run(["termux-notification","--title",f"Infinity Radar: {len(new)} novedad(es)","--content",str(first.get("title",""))[:240],"--id","infinity_radar_alerta"],timeout=5,check=False)
  except Exception: pass
 if not args.quiet: print(json.dumps({"health":health,"weather":weather,"news":new,"network_enabled":args.run},ensure_ascii=False,indent=2))
 return 0
if __name__=="__main__": raise SystemExit(main())
