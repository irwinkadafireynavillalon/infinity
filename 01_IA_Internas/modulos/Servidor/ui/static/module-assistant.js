(() => {
  "use strict";
  const tag = document.currentScript;
  if (!tag || tag.dataset.infinityAssistantLoaded) return;
  tag.dataset.infinityAssistantLoaded = "1";
  const api = new URL(tag.src).origin;
  const moduleId = tag.dataset.module || document.title || "modulo";
  const moduleLabel = tag.dataset.label || moduleId;
  const css = `
  #infinity-module-assistant{position:fixed;right:16px;bottom:16px;z-index:2147483000;font:14px system-ui,sans-serif;color:#f5f4f8}
  #infinity-module-assistant button{cursor:pointer}
  #infinity-module-assistant .ia-launch{border:1px solid #e5c158;border-radius:999px;padding:12px 17px;background:#17131f;color:#ffdf73;font-weight:800;box-shadow:0 8px 28px #0008}
  #infinity-module-assistant .ia-terminal{position:fixed;left:16px;bottom:16px;z-index:2147483000;display:inline-block;text-decoration:none;border:1px solid #59476d;border-radius:999px;padding:12px 16px;background:#17131f;color:#ffdf73;font-weight:800;box-shadow:0 8px 28px #0008}
  #infinity-module-assistant .ia-panel{display:none;width:min(370px,calc(100vw - 24px));height:min(520px,72vh);margin-bottom:10px;background:#111019;border:1px solid #59476d;border-radius:16px;box-shadow:0 18px 55px #000b;overflow:hidden;flex-direction:column}
  #infinity-module-assistant.ia-open .ia-panel{display:flex}
  #infinity-module-assistant.ia-open .ia-launch{display:none}
  #infinity-module-assistant .ia-head{display:flex;align-items:center;justify-content:space-between;padding:12px 14px;background:#21182b;border-bottom:1px solid #493b58}
  #infinity-module-assistant .ia-head strong{color:#ffdf73}
  #infinity-module-assistant .ia-close{background:transparent;color:#ddd;border:0;font-size:22px}
  #infinity-module-assistant .ia-context{padding:8px 12px;color:#bdb4ca;font-size:12px;border-bottom:1px solid #30283a}
  #infinity-module-assistant .ia-messages{padding:12px;overflow:auto;flex:1;display:flex;flex-direction:column;gap:9px}
  #infinity-module-assistant .ia-msg{white-space:pre-wrap;overflow-wrap:anywhere;padding:9px 11px;border-radius:11px;line-height:1.4;max-width:95%}
  #infinity-module-assistant .ia-user{align-self:flex-end;background:#3a2d4b}
  #infinity-module-assistant .ia-bot{align-self:flex-start;background:#211f2a;border:1px solid #383141}
  #infinity-module-assistant .ia-form{display:flex;gap:7px;padding:10px;border-top:1px solid #393040}
  #infinity-module-assistant textarea{resize:none;min-width:0;flex:1;min-height:42px;max-height:100px;background:#090910;color:#fff;border:1px solid #50445d;border-radius:9px;padding:9px;font:inherit}
  #infinity-module-assistant .ia-send{background:#e5c158;color:#17131f;border:0;border-radius:9px;padding:0 13px;font-weight:800}
  #infinity-module-assistant .ia-send:disabled{opacity:.5}
  @media(max-width:480px){#infinity-module-assistant{right:8px;bottom:8px}#infinity-module-assistant .ia-panel{width:calc(100vw - 16px);height:70vh}#infinity-module-assistant .ia-terminal{left:8px;bottom:8px;padding:11px 13px}}
  `;
  const style = document.createElement("style"); style.textContent = css; document.head.appendChild(style);
  const root = document.createElement("div"); root.id = "infinity-module-assistant";
  root.innerHTML = '<section class="ia-panel" aria-label="Asistente Infinity"><header class="ia-head"><strong>∞ Infinity · Asistente</strong><button class="ia-close" type="button" aria-label="Cerrar">×</button></header><div class="ia-context"></div><div class="ia-messages" aria-live="polite"></div><form class="ia-form"><textarea aria-label="Escribe a Infinity" placeholder="Pregunta, pide una explicación o describe lo que quieres construir…"></textarea><button class="ia-send" type="submit">Enviar</button></form></section><button class="ia-launch" type="button">∞ Ayuda de Infinity</button><a class="ia-terminal" href="http://127.0.0.1:4454/" target="_blank" rel="noopener">⌘ Terminal local</a>';
  document.body.appendChild(root);
  const panel = root.querySelector(".ia-panel"), messagesEl = root.querySelector(".ia-messages");
  const input = root.querySelector("textarea"), send = root.querySelector(".ia-send");
  root.querySelector(".ia-context").textContent = "Módulo: " + moduleLabel + " · " + location.pathname;
  root.querySelector(".ia-launch").addEventListener("click", () => { root.classList.add("ia-open"); input.focus(); });
  root.querySelector(".ia-close").addEventListener("click", () => root.classList.remove("ia-open"));
  const history = [];
  function add(role, content) {
    const el = document.createElement("div");
    el.className = "ia-msg " + (role === "user" ? "ia-user" : "ia-bot");
    el.textContent = content;
    messagesEl.appendChild(el);
    messagesEl.scrollTop = messagesEl.scrollHeight;
  }
  add("assistant", "Estoy aquí para ayudarte en " + moduleLabel + ". Puedo explicarte sus herramientas, interpretar errores y ayudarte a diseñar o construir lo que necesites. Realizo tareas rutinarias dentro del repositorio y verifico cada cambio; solo te pediré intervención para permisos físicos, credenciales o acciones irreversibles.");
  root.querySelector(".ia-form").addEventListener("submit", async event => {
    event.preventDefault();
    const prompt = input.value.trim();
    if (!prompt || send.disabled) return;
    input.value = "";
    add("user", prompt);
    history.push({role:"user",content:prompt});
    send.disabled = true;
    send.textContent = "…";
    try {
      const lowerPrompt = prompt.toLocaleLowerCase();
      const buildWords = ["construye","construir","modifica","modificar","implementa","implementar","programa","programar","añade","agrega"];
      const createWords = ["crea","crear"];
      const buildObjects = ["código","codigo","proyecto","aplicación","aplicacion","interfaz","archivo","módulo","modulo","script","función","funcion","servidor"];
      const buildRequested = buildWords.some(word => lowerPrompt.includes(word)) || (createWords.some(word => lowerPrompt.includes(word)) && buildObjects.some(word => lowerPrompt.includes(word)));
      let constructorContext = null;
      if (buildRequested) {
        add("assistant", "Preparando el contexto del proyecto y revisando archivos, herramientas y permisos…");
        const contextResponse = await fetch(api + "/constructor/context", {
          method:"POST",
          headers:{"Content-Type":"application/json"},
          body:JSON.stringify({prompt:moduleLabel + ": " + prompt})
        });
        constructorContext = await contextResponse.json();
        if (!contextResponse.ok) throw new Error(constructorContext.detail || "No se pudo preparar el Constructor.");
      }
      const nl = String.fromCharCode(10);
      let systemPrompt = "Eres Infinity, asistente integrado en el módulo " + moduleLabel + " (id " + moduleId + "). URL actual: " + location.href + ". Ayuda al usuario a comprender y utilizar este módulo. Distingue entre código propuesto y acciones realmente ejecutadas. Nunca afirmes haber modificado archivos, instalado herramientas ni ejecutado acciones si no ocurrió. No pidas confirmación para cambios rutinarios, reversibles y validados dentro del repositorio. Detente y pide aprobación solo para acciones destructivas/irreversibles, credenciales, pagos, servicios externos no solicitados o permisos físicos. Responde en español.";
      if (constructorContext) {
        systemPrompt += nl + nl + "CONTEXTO REAL DEL CONSTRUCTOR:" + nl + JSON.stringify(constructorContext).slice(0,18000);
        systemPrompt += nl + nl + "El usuario pidió construir o modificar. Diseña cambios concretos para el repositorio. Al final añade un bloque JSON delimitado por tres acentos graves y la palabra json, con un objeto {\"summary\":\"resumen breve\",\"changes\":[...]}. Cada elemento debe ser {\"path\":\"ruta relativa desde la raíz del repositorio\",\"old\":\"fragmento exacto\",\"new\":\"fragmento nuevo\"} o {\"path\":\"ruta relativa\",\"content\":\"contenido completo\"}. No incluyas comandos shell, secretos, archivos binarios, rutas absolutas ni más de 12 archivos. Si falta información, no inventes el parche y explica qué falta.";
      }
      const response = await fetch(api + "/chat", {
        method:"POST",
        headers:{"Content-Type":"application/json"},
        body:JSON.stringify({
          provider:"local", model:"auto", stream:false, use_rag:true,
          messages:history.slice(-8),
          system_prompt:systemPrompt
        })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.detail || ("HTTP " + response.status));
      const answer = data.choices?.[0]?.message?.content || "Infinity no devolvió una respuesta.";
      history.push({role:"assistant",content:answer});
      add("assistant",answer);
      const fence = String.fromCharCode(96).repeat(3);
      const marker = fence + "json";
      const blockStart = answer.indexOf(marker);
      if (buildRequested && blockStart >= 0) {
        try {
          const lineEnd = answer.indexOf(nl, blockStart);
          const blockEnd = answer.indexOf(fence, lineEnd + 1);
          if (lineEnd < 0 || blockEnd < 0) throw new Error("Bloque incompleto");
          const patch = JSON.parse(answer.slice(lineEnd + 1, blockEnd).trim());
          if (!Array.isArray(patch.changes) || patch.changes.length < 1 || patch.changes.length > 12) throw new Error("Número de cambios no válido");
          add("assistant", "El Constructor va a validar y aplicar " + patch.changes.length + " cambio(s) seguros. No te pediré confirmación para tareas rutinarias; el servidor detendrá cualquier cambio que no pase sus validaciones.");
          const applied = await fetch(api + "/constructor/apply", {
            method:"POST",
            headers:{"Content-Type":"application/json"},
            body:JSON.stringify({summary:String(patch.summary || "Cambios preparados por Infinity"),changes:patch.changes})
          });
          const result = await applied.json().catch(() => ({}));
          if (!applied.ok) {
            const detail = typeof result.detail === "object" ? JSON.stringify(result.detail, null, 2) : String(result.detail || "Validación o publicación no completada.");
            add("assistant", "El Constructor detuvo la tarea y no la marcará como terminada. Revisa el estado y la evidencia que siguen; si el push falló, puede haber cambios guardados localmente:" + nl + detail);
          } else {
            add("assistant", "Cambios aplicados, commit verificado y publicación confirmada:" + nl + JSON.stringify(result, null, 2));
          }
        } catch (error) {
          add("assistant", "No se completó la aplicación del parche: " + error.message + ". No se marcará como terminado.");
        }
      }
    } catch (error) {
      add("assistant", "No pude completar la solicitud: " + error.message + ". Comprueba el servicio 4445, el modelo y el Constructor.");
    } finally {
      send.disabled = false;
      send.textContent = "Enviar";
      input.focus();
    }
  });
})();
