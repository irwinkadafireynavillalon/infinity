/* KDF Global Theme Controller — persisted centrally by Infinity */
(() => {
  const root=document.documentElement;
  const THEMES=[["gold_silver","Oro Imperial & Plata"],["platinum_diamond","Platino & Diamante"],["rose_gold","Oro Rosa & Champagne"],["emerald_gold","Esmeralda & Oro"],["sapphire_silver","Zafiro & Plata"],["ruby_bronze","Rubí & Bronce"],["oled_noir","OLED Noir"],["cyberpunk","Cyberpunk"],["neon_violet","Neón Violeta"],["fire_red","Fuego Rojo"],["ocean_blue","Océano Azul"],["sunset_orange","Atardecer"],["royal_purple","Púrpura Real"],["deep_mint","Menta Profunda"]];
  const defaults={theme:"gold_silver",background:"aurora",background_url:"",background_opacity:.78};
  const key="infinity.kdf.global-theme.v1";
  const api=()=>location.protocol+"//"+location.hostname+":4445/ui/theme";
  let state={...defaults},channel=null;
  try{channel=new BroadcastChannel("infinity-kdf-theme");}catch{}
  function safeUrl(value){if(!value)return "";try{const u=new URL(value,location.href);if(u.pathname==="/ui/theme/background")return api()+"/background";return u.protocol==="https:"?u.href:"";}catch{return "";}}
  function apply(next){
    state={...defaults,...next};
    if(!THEMES.some(t=>t[0]===state.theme))state.theme=defaults.theme;
    if(!["aurora","nebula","grid","plain","custom"].includes(state.background))state.background=defaults.background;
    root.dataset.kdfTheme=state.theme;root.dataset.kdfBackground=state.background;
    root.style.setProperty("--kdf-overlay","rgba(7,7,11,"+Math.max(.12,Math.min(.92,Number(state.background_opacity)||.78))+")");
    const image=state.background==="custom"?safeUrl(state.background_url):"";
    if(image)root.style.setProperty("--theme-background-image",'url("'+image.replace(/["\\)]/g,"")+'")');else root.style.removeProperty("--theme-background-image");
    document.querySelectorAll("[data-kdf-theme-select]").forEach(el=>el.value=state.theme);
    document.querySelectorAll("[data-kdf-background-select]").forEach(el=>el.value=state.background);
    document.querySelectorAll("[data-kdf-background-url]").forEach(el=>el.value=state.background_url||"");
    document.querySelectorAll("[data-kdf-background-opacity]").forEach(el=>el.value=state.background_opacity);
  }
  async function pull(){try{const response=await fetch(api(),{cache:"no-store",signal:AbortSignal.timeout(2500)});if(!response.ok)return;const remote=await response.json();apply(remote);localStorage.setItem(key,JSON.stringify(state));}catch{}}
  async function save(next){
    apply(next);localStorage.setItem(key,JSON.stringify(state));
    try{const response=await fetch(api(),{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(state),signal:AbortSignal.timeout(8000)});if(!response.ok){const d=await response.json().catch(()=>({}));throw new Error(d.detail||"No se pudo sincronizar el tema");}const saved=await response.json();apply(saved);localStorage.setItem(key,JSON.stringify(state));channel?.postMessage(state);window.dispatchEvent(new CustomEvent("infinity-theme-changed",{detail:state}));return true;}
    catch(error){const status=document.querySelector("[data-kdf-theme-status]");if(status)status.textContent="No se pudo sincronizar: "+error.message;return false;}
  }
  function mount(){
    let saved={};try{saved=JSON.parse(localStorage.getItem(key)||"{}");}catch{}
    apply({...defaults,...saved});
    const theme=document.querySelector("[data-kdf-theme-select]");if(theme&&!theme.dataset.ready){theme.dataset.ready="1";theme.addEventListener("change",()=>save({...state,theme:theme.value}));}
    const bg=document.querySelector("[data-kdf-background-select]");if(bg&&!bg.dataset.ready){bg.dataset.ready="1";bg.addEventListener("change",()=>save({...state,background:bg.value}));}
    const url=document.querySelector("[data-kdf-background-url]");if(url&&!url.dataset.ready){url.dataset.ready="1";url.addEventListener("change",()=>save({...state,background:"custom",background_url:url.value.trim()}));}
    const opacity=document.querySelector("[data-kdf-background-opacity]");if(opacity&&!opacity.dataset.ready){opacity.dataset.ready="1";opacity.addEventListener("input",()=>{state.background_opacity=Number(opacity.value);apply(state);});opacity.addEventListener("change",()=>save({...state,background_opacity:Number(opacity.value)}));}
    const file=document.querySelector("[data-kdf-background-file]");if(file&&!file.dataset.ready){file.dataset.ready="1";file.addEventListener("change",async()=>{const image=file.files?.[0];if(!image)return;if(image.size>3*1024*1024){alert("El fondo no puede superar 3 MiB.");file.value="";return;}const base64=await new Promise((resolve,reject)=>{const reader=new FileReader();reader.onload=()=>resolve(reader.result);reader.onerror=reject;reader.readAsDataURL(image);});const status=document.querySelector("[data-kdf-theme-status]");if(status)status.textContent="Guardando fondo global…";try{const response=await fetch(api(),{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({...state,background:"custom",background_image_base64:base64,background_filename:image.name})});const result=await response.json();if(!response.ok)throw new Error(result.detail||"No se pudo guardar el fondo");apply(result);localStorage.setItem(key,JSON.stringify(state));if(status)status.textContent="Fondo sincronizado con todas las interfaces.";channel?.postMessage(state);}catch(error){if(status)status.textContent=error.message;}file.value="";});}
    document.querySelectorAll("[data-kdf-theme-reset]").forEach(btn=>{if(!btn.dataset.ready){btn.dataset.ready="1";btn.addEventListener("click",()=>save(defaults));}});
  }
  channel?.addEventListener("message",event=>apply(event.data));
  window.addEventListener("storage",event=>{if(event.key===key&&event.newValue){try{apply(JSON.parse(event.newValue));}catch{}}});
  window.InfinityKdfTheme={themes:THEMES,apply,save,get:()=>({...state})};
  if(document.readyState==="loading")document.addEventListener("DOMContentLoaded",()=>{mount();pull();});else{mount();pull();}
  setInterval(pull,20000);
})();