const $=id=>document.getElementById(id);
let workspaceData=null,publishedApps=[];
const esc=s=>String(s??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const empty=t=>'<div class="empty">'+esc(t)+'</div>';
function card(item,type){
 const icon=type==="repo"?"◉":type==="project"?"▣":"📦";
 const href=type==="repo"?(item.github_url||""):type==="app"?(item.download_url||""):"";
 const tag=type==="repo"?(item.remote?.provider||"Git local"):type==="project"?item.type:(item.platforms||[]).join(", ")||item.format;
 const meta=type==="app"?(item.version+" · "+item.size):item.path;
 const action=type==="repo"?"Abrir repositorio ↗":type==="app"?"Descargar e instalar ↓":"Proyecto local";
 return '<a class="card" '+(href?'href="'+esc(href)+'"':"")+(type==="app"?' download':type==="repo"?' target="_blank" rel="noopener"':"")+'>'+
  '<div class="card-head"><span class="icon">'+icon+'</span><strong>'+esc(item.name)+'</strong><span class="tag">'+esc(tag)+'</span></div>'+
  '<div class="meta">'+esc(meta)+'</div>'+(type==="app"&&item.description?'<p class="meta">'+esc(item.description)+'</p>':"")+
  '<span class="open">'+action+'</span></a>';
}
function renderWorkspace(data){
 workspaceData=data;
 $("workspace").textContent="Workspace administrativo: "+data.workspace;
 $("repo-count").textContent=(data.repositories||[]).length;
 $("project-count").textContent=(data.projects||[]).length;
 $("repos").innerHTML=(data.repositories||[]).map(x=>card(x,"repo")).join("")||empty("No se encontraron repositorios Git.");
 $("projects").innerHTML=(data.projects||[]).map(x=>card(x,"project")).join("")||empty("No se detectaron proyectos.");
 const gh=(data.repositories||[]).find(x=>x.github_url);
 if(gh)$("github-link").href=gh.github_url;
}
function renderApps(){
 $("apk-count").textContent=publishedApps.length;
 const q=$("search").value.trim().toLowerCase();
 const rows=publishedApps.filter(x=>(x.name+" "+x.version+" "+x.description+" "+(x.platforms||[]).join(" ")).toLowerCase().includes(q));
 $("apps-grid").innerHTML=rows.map(x=>card(x,"app")).join("")||
  empty(publishedApps.length?"No hay coincidencias.":"Todavía no hay aplicaciones publicadas y verificadas como listas para instalar.");
}
async function refresh(){
 try{
  const results=await Promise.all([
   fetch("/api/catalog").then(r=>{if(!r.ok)throw new Error("Catálogo workspace");return r.json();}),
   fetch("/api/services").then(r=>r.json()),
   fetch("/api/apps").then(r=>r.json())
  ]);
  renderWorkspace(results[0]);publishedApps=results[2].apps||[];renderApps();
  $("services").innerHTML=(results[1].services||[]).map(s=>{
   const status=s.implemented===false?"not_available":s.status;
   const label=status==="not_available"?"Pendiente":status==="online"?"En línea":"Apagado";
   const open=s.implemented!==false&&status==="online"?'<a href="'+esc(s.url)+'" target="_blank" rel="noopener">Abrir</a>':'<span class="sub">'+(s.implemented===false?"Interfaz pendiente":"Servicio apagado")+"</span>";
   return '<div class="service"><span>'+esc(s.name)+' · '+s.port+'</span><span class="'+esc(status)+'">'+label+'</span>'+open+'</div>';
  }).join("");
  $("status").textContent="● Portal en línea";$("status").className="online";
 }catch(e){$("status").textContent="● Error: "+e.message;$("status").className="offline";}
}
$("refresh").addEventListener("click",refresh);
$("search").addEventListener("input",renderApps);
$("support-form").addEventListener("submit",async event=>{
 event.preventDefault();
 const result=$("support-result");result.textContent="Enviando solicitud…";
 const body={
  category:$("support-category").value,
  name:$("support-name").value.trim(),
  contact:$("support-contact").value.trim(),
  subject:$("support-subject").value.trim(),
  message:$("support-message").value.trim()
 };
 try{
  const response=await fetch("/api/support/tickets",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(body)});
  const data=await response.json();if(!response.ok)throw new Error(data.detail||"No se pudo crear la solicitud.");
  result.textContent="Solicitud guardada. Folio: "+data.ticket_id+". "+data.message;
  $("ticket-id").value=data.ticket_id;$("support-subject").value="";$("support-message").value="";
 }catch(error){result.textContent="Error: "+error.message;}
});
$("ticket-check").addEventListener("click",async()=>{
 const id=$("ticket-id").value.trim();if(!id){$("ticket-status").textContent="Escribe el folio de tu solicitud.";return;}
 try{
  const response=await fetch("/api/support/tickets/"+encodeURIComponent(id));const data=await response.json();
  if(!response.ok)throw new Error(data.detail||"Solicitud no encontrada.");
  $("ticket-status").textContent="Folio "+data.ticket_id+" · "+data.status+" · "+data.subject+" · "+data.created_at;
 }catch(error){$("ticket-status").textContent=error.message;}
});
refresh();setInterval(refresh,30000);
