/* ═══════════════════════════════════════
   INFINITY — script.js
   Orquestador IA — Chat principal
   ═══════════════════════════════════════ */

document.addEventListener('DOMContentLoaded', async () => {

    // ── DOM refs ──────────────────────────────────────────
    const sidebar        = document.getElementById('sidebar');
    const menuToggle     = document.getElementById('menu-toggle');
    const newChatBtn     = document.getElementById('new-chat-btn');
    const chatBox        = document.getElementById('chat-box');
    const welcomeScreen  = document.getElementById('welcome-screen');
    const userInput      = document.getElementById('user-input');
    const sendBtn        = document.getElementById('send-btn');
    const uploadBtn      = document.getElementById('upload-btn');
    const promptFile     = document.getElementById('prompt-file');
    const attachBar      = document.getElementById('attachment-bar');
    const attachmentList = document.getElementById('attachment-list');
    const removeAttBtn   = document.getElementById('remove-attachment-btn');
    const micBtn         = document.getElementById('mic-btn');
    const settingsToggle = document.getElementById('settings-toggle');
    const closeSettings  = document.getElementById('close-settings-btn');
    const settingsPanel  = document.getElementById('settings-panel');
    const saveSettings   = document.getElementById('save-settings-btn');
    const modeSelect     = document.getElementById('mode-select');
    const modeBadge      = document.getElementById('mode-badge');
    const tempInput      = document.getElementById('temp-input');
    const tokensInput    = document.getElementById('tokens-input');
    const sysPrmpt       = document.getElementById('system-prompt');
    const historyList    = document.getElementById('history-list');
    const statusDot      = document.getElementById('status-dot');
    const constructorToggle = document.getElementById('constructor-mode-toggle');
    const constructorStatus = document.getElementById('constructor-mode-status');
    const chatProviderSelect = document.getElementById('chat-provider');
    const chatModelSelect = document.getElementById('chat-model');

    // ── State ─────────────────────────────────────────────
    let chatHistory      = [];   // [{role, content, ts}]
    let sessions         = JSON.parse(localStorage.getItem('inf_sessions') || '[]');
    let currentSessionId = null;
    let attachedFiles    = [];
    let attachedFile     = null;
    let attachedBase64   = null;
    let attachedExtractedText = null;
    let threadImageB64   = null;
    let isRecording      = false;
    let activeSpeechCancel = null;
    let constructorMode = localStorage.getItem('inf_constructor_mode') === '1';

    const setConstructorMode = (enabled) => {
        constructorMode = Boolean(enabled);
        localStorage.setItem('inf_constructor_mode', constructorMode ? '1' : '0');
        if (constructorToggle) constructorToggle.setAttribute('aria-pressed', String(constructorMode));
        if (constructorStatus) constructorStatus.textContent = constructorMode ? 'Constructor activo' : '';
    };
    setConstructorMode(constructorMode);
    const refreshConstructorStatus = async () => {
        if (!constructorStatus) return;
        try {
            const response = await fetch('/constructor/status', { cache: 'no-store', signal: AbortSignal.timeout(3500) });
            const data = await response.json();
            constructorStatus.textContent = data.ready ? 'Termux · GitHub listo' : 'Constructor · revisar sincronización';
            constructorStatus.title = 'Rama: ' + (data.branch || 'desconocida') + ' · MCP: ' + ((data.mcp_tools || []).filter(x => x.name).length) + ' herramientas disponibles';
        } catch { constructorStatus.textContent = 'Constructor local'; }
    };
    constructorToggle?.addEventListener('click', () => {
        setConstructorMode(!constructorMode);
        if (constructorMode) refreshConstructorStatus();
    });

    // ── Markdown config ───────────────────────────────────
    if (window.marked) {
        marked.setOptions({
            breaks: true,
            gfm: true,
            highlight: (code, lang) => {
                if (window.hljs && lang && hljs.getLanguage(lang)) {
                    try { return hljs.highlight(code, { language: lang }).value; } catch {}
                }
                return window.hljs ? hljs.highlightAuto(code).value : code;
            }
        });
    }
    const renderMd = (text) => {
        if (!text) return '';
        if (window.marked) {
            try { return marked.parse(String(text)); }
            catch { return escHtml(text); }
        }
        return escHtml(text).replace(/\n/g, '<br>');
    };
    const escHtml = s => String(s)
        .replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
        .replace(/"/g,'&quot;').replace(/'/g,'&#39;');

    // ── Timestamps ────────────────────────────────────────
    const now = () => {
        const d = new Date();
        return d.toLocaleDateString('es-MX', { day:'2-digit', month:'short', year:'numeric' })
             + '  ' + d.toLocaleTimeString('es-MX', { hour:'2-digit', minute:'2-digit' });
    };

    // ── Responsive sidebar ────────────────────────────────
    if (window.innerWidth <= 768) sidebar.classList.add('collapsed');
    menuToggle.addEventListener('click', () => sidebar.classList.toggle('collapsed'));
    // Close sidebar when clicking outside on mobile
    document.addEventListener('click', (e) => {
        if (window.innerWidth <= 768 && !sidebar.contains(e.target) && !menuToggle.contains(e.target)) {
            sidebar.classList.add('collapsed');
        }
    });

    // ── Status dot ────────────────────────────────────────
    const checkStatus = async () => {
        try {
            const r = await fetch('/health', { signal: AbortSignal.timeout(2000) });
            statusDot.className = 'status-dot ' + (r.ok ? 'online' : 'offline');
        } catch { statusDot.className = 'status-dot offline'; }
    };
    checkStatus();
    setInterval(checkStatus, 15000);

    // WebSocket same-origin: estado en tiempo real; la captura de micrófono
    // sigue usando las APIs multimedia nativas del navegador con permiso explícito.
    let infinityStatusSocket = null;
    let statusSocketRetry = null;
    const connectInfinityStatusSocket = () => {
        if (infinityStatusSocket && [WebSocket.OPEN, WebSocket.CONNECTING].includes(infinityStatusSocket.readyState)) return;
        const scheme = location.protocol === 'https:' ? 'wss:' : 'ws:';
        infinityStatusSocket = new WebSocket(scheme + '//' + location.host + '/ws/status');
        infinityStatusSocket.onmessage = event => {
            try {
                const data = JSON.parse(event.data);
                if (data.type === 'heartbeat' && statusDot) statusDot.className = 'status-dot online';
            } catch {}
        };
        infinityStatusSocket.onclose = () => {
            if (statusSocketRetry) clearTimeout(statusSocketRetry);
            statusSocketRetry = setTimeout(connectInfinityStatusSocket, 5000);
        };
        infinityStatusSocket.onerror = () => infinityStatusSocket?.close();
    };
    if ('WebSocket' in window) connectInfinityStatusSocket();


    const refreshChatModels = async () => {
        if (!chatModelSelect) return;
        const provider = chatProviderSelect?.value || 'local';
        const endpoint = provider === 'chatgpt_account' ? '/integrations/chatgpt/models' : '/models';
        const previous = chatModelSelect.value;
        chatModelSelect.replaceChildren();
        const automatic = document.createElement('option');
        automatic.value = 'auto';
        automatic.textContent = 'Modelo automático';
        chatModelSelect.appendChild(automatic);
        try {
            const response = await fetch(endpoint, { signal: AbortSignal.timeout(12000) });
            if (!response.ok) throw new Error('HTTP ' + response.status);
            const data = await response.json();
            const items = provider === 'chatgpt_account'
                ? (data.models || []).map(item => ({ value: item.slug, label: item.display_name || item.slug }))
                : (data.models || []).filter(name => name !== 'auto').map(name => ({ value: name, label: name }));
            items.forEach(item => {
                const option = document.createElement('option');
                option.value = item.value;
                option.textContent = item.label;
                chatModelSelect.appendChild(option);
            });
            if ([...chatModelSelect.options].some(option => option.value === previous)) {
                chatModelSelect.value = previous;
            } else {
                chatModelSelect.value = 'auto';
            }
        } catch (error) {
            chatModelSelect.value = 'auto';
            const fallback = document.createElement('option');
            fallback.value = 'unavailable';
            fallback.textContent = 'Modelos no disponibles';
            fallback.disabled = true;
            chatModelSelect.appendChild(fallback);
        }
    };

    const refreshChatProvider = async () => {
        if (!chatProviderSelect) return;
        const option = chatProviderSelect.querySelector('option[value="chatgpt_account"]');
        if (!option) return;
        try {
            const response = await fetch('/integrations/catalog', { signal: AbortSignal.timeout(4000) });
            if (!response.ok) throw new Error('HTTP ' + response.status);
            const data = await response.json();
            const account = (data.providers || []).find(item => item.id === 'chatgpt_account');
            const available = Boolean(account?.connected && account?.direct_enabled);
            option.disabled = !available;
            if (available) {
                option.textContent = account.email
                    ? 'ChatGPT · ' + account.email
                    : 'Plan ChatGPT';
                if (chatProviderSelect.value === 'chatgpt_account') {
                    chatProviderSelect.title = 'Los mensajes seleccionados se procesarán usando el consumo de tu plan ChatGPT.';
                }
            } else if (account?.connected) {
                option.textContent = 'ChatGPT · autoriza uso del plan';
            } else {
                option.textContent = 'ChatGPT · vincula primero';
            }
            if (!available && chatProviderSelect.value === 'chatgpt_account') {
                chatProviderSelect.value = 'local';
            }
        } catch (_) {
            option.disabled = true;
            option.textContent = 'ChatGPT · estado no disponible';
        }
    };
    refreshChatProvider();
    refreshChatModels();
    setInterval(refreshChatProvider, 30000);
    if (chatProviderSelect) {
        chatProviderSelect.addEventListener('change', () => {
            const selected = chatProviderSelect.value;
            if (selected === 'chatgpt_account') {
                const accepted = window.confirm(
                    'Al enviar con ChatGPT, el mensaje y el contexto RAG que Infinity añada se enviarán a OpenAI. ' +
                    'La respuesta consumirá el uso elegible de tu plan. ¿Deseas continuar con ChatGPT?'
                );
                if (!accepted) {
                    chatProviderSelect.value = 'local';
                    refreshChatModels();
                    return;
                }
            }
            refreshChatModels();
        });
    }



    // ── Unified brain capability overview ─────────────────
    const capabilityPanel = document.getElementById('brain-capabilities');
    const readApiJson = async (response) => {
        const raw = await response.text();
        let data;
        try { data = raw ? JSON.parse(raw) : {}; }
        catch { throw new Error('El servidor devolvió una respuesta no JSON (HTTP ' + response.status + '): ' + raw.slice(0, 180)); }
        if (!response.ok) throw new Error(data.detail || data.message || ('HTTP ' + response.status));
        return data;
    };
    const refreshBrainCapabilities = async () => {
        if (!capabilityPanel) return;
        try {
            const response = await fetch('/orchestrator/status', { signal: AbortSignal.timeout(4000) });
            if (!response.ok) throw new Error('HTTP ' + response.status);
            const data = await readApiJson(response);
            capabilityPanel.replaceChildren();
            const heading = document.createElement('strong');
            heading.textContent = 'Estado del cerebro Infinity';
            capabilityPanel.appendChild(heading);
            const summary = document.createElement('p');
            summary.textContent = (data.status === 'degraded' ? 'Diagnóstico parcial · ' : 'Cerebro disponible · ') +
                (data.model_count || 0) + ' modelos locales detectados · ' +
                (data.loaded_model || 'sin modelo cargado') + ' · memoria: ' +
                (data.memory_count ?? '—') + ' documentos';
            if (data.diagnostics && Object.keys(data.diagnostics).length) {
                const diagnostic = document.createElement('p');
                diagnostic.textContent = 'Avisos: ' + Object.entries(data.diagnostics).map(([key, value]) => key + ': ' + value).join(' · ');
                capabilityPanel.appendChild(diagnostic);
            }
            capabilityPanel.appendChild(summary);
            const list = document.createElement('ul');
            list.className = 'capability-list';
            (data.capabilities || []).forEach(item => {
                const row = document.createElement('li');
                const label = document.createElement('span');
                label.textContent = item.name;
                const status = document.createElement('span');
                const names = { available: 'Disponible', degraded: 'Parcial', offline: 'Desconectado', not_available: 'No disponible', not_implemented: 'Pendiente en este módulo' };
                status.textContent = names[item.status] || item.status;
                status.className = 'capability-state ' + item.status;
                row.append(label, status);
                list.appendChild(row);
            });
            capabilityPanel.appendChild(list);
        } catch (error) {
            capabilityPanel.textContent = 'Estado del cerebro parcialmente disponible. ' + String(error.message || error);
        }
    };
    refreshBrainCapabilities();
    setInterval(refreshBrainCapabilities, 15000);

    // ── Dynamic module launcher (core modules + extension services) ──
    const moduleShortcuts = document.getElementById('module-shortcuts');
    const refreshModuleShortcuts = async () => {
        if (!moduleShortcuts) return;
        try {
            const response = await fetch('/modules/catalog', { signal: AbortSignal.timeout(5000) });
            if (!response.ok) throw new Error('HTTP ' + response.status);
            const data = await response.json();
            moduleShortcuts.replaceChildren();
            const modules = (data.modules || []).filter(item => !['infinity', 'inference'].includes(item.id));
            const moduleCount = document.getElementById('module-count');
            if (moduleCount) moduleCount.textContent = String(modules.length);
            modules.forEach(item => {
                const button = document.createElement('button');
                button.type = 'button';
                button.className = 'nav-link-btn module-shortcut';
                const state = item.status === 'available' || item.status === 'degraded' ? 'En línea'
                    : item.status === 'not_implemented' || !item.implemented ? 'Sin implementar'
                    : item.status === 'port_conflict' ? 'Conflicto' : 'Apagado';
                const iconPaths = [
                    ['studio', '<rect x="5" y="2.5" width="14" height="19" rx="2.5"/><path d="M10 18h4"/>'],
                    ['taller', '<path d="m14.7 6.3 3 3L8 19H5v-3z"/><path d="m13 8 3 3M4 4l4 4M4 4l3-2 4 4-2 3z"/>'],
                    ['media', '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m10 9 5 3-5 3z"/>'],
                    ['mcp', '<path d="M9 7V3m6 4V3M7 7h10v5a5 5 0 0 1-10 0V7zm5 10v4m-4 0h8"/>'],
                    ['portal', '<path d="M3 8h18l-2 13H5L3 8Z"/><path d="M8 9V6a4 4 0 0 1 8 0v3"/>'],
                    ['security', '<path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Z"/><path d="m9 12 2 2 4-4"/>'],
                    ['system', '<circle cx="12" cy="12" r="3"/><path d="m19 13 2 1-2 4-2-1-2 1v2h-5v-2l-2-1-2 1-2-4 2-1v-2l-2-1 2-4 2 1 2-1V4h5v2l2 1 2-1 2 4-2 1z"/>'],
                    ['files', '<path d="M3 6a2 2 0 0 1 2-2h5l2 2h7a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>']
                ];
                const moduleType = item.id.includes('studio') ? 'studio' : item.id.includes('taller') ? 'taller'
                    : item.id.includes('media') ? 'media' : item.id.includes('mcp') ? 'mcp'
                    : item.id.includes('portal') ? 'portal' : item.id.includes('security') ? 'security'
                    : item.id.includes('system') ? 'system' : item.id.includes('files') ? 'files' : 'files';
                const iconPath = (iconPaths.find(entry => entry[0] === moduleType) || iconPaths[7])[1];
                const icon = document.createElement('span');
                icon.className = 'module-icon';
                icon.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true">' + iconPath + '</svg>';
                const label = document.createElement('span');
                label.className = 'module-label';
                label.textContent = item.label;
                const statusLabel = document.createElement('span');
                statusLabel.className = 'module-state';
                statusLabel.textContent = state;
                button.append(icon, label, statusLabel);
                button.disabled = !item.implemented;
                button.title = item.implemented ? ('Puerto ' + item.port + ' · ' + state)
                    : 'Pendiente de desarrollo: todavía no tiene servidor/interfaz implementado.';
                button.addEventListener('click', async () => {
                    if (item.status === 'port_conflict') {
                        addMessage('⚠️ El puerto ' + item.port + ' está ocupado por otro proceso. Infinity no lo detendrá ni abrirá ese servicio.', 'bot');
                        return;
                    }
                    if (!item.running) {
                        if (!window.confirm('¿Iniciar ' + item.label + ' en el puerto ' + item.port + '?')) return;
                        button.disabled = true;
                        try {
                            const result = await fetch('/modules/action', {
                                method: 'POST',
                                headers: { 'Content-Type': 'application/json' },
                                body: JSON.stringify({ service: item.id, action: 'start', confirm: true })
                            });
                            const details = await result.json().catch(() => ({}));
                            if (!result.ok) throw new Error(details.detail?.detail || details.detail || 'No se pudo iniciar el módulo.');
                        } catch (error) {
                            addMessage('❌ ' + String(error.message || error), 'bot');
                            button.disabled = false;
                            refreshModuleShortcuts();
                            return;
                        }
                    }
                    window.open(item.url, '_blank', 'noopener');
                    refreshModuleShortcuts();
                });
                moduleShortcuts.appendChild(button);
            });
            if (!modules.length) moduleShortcuts.textContent = 'No hay módulos registrados.';
        } catch (error) {
            moduleShortcuts.textContent = 'No se pudo consultar el catálogo de módulos: ' + String(error.message || error);
        }
    };
    refreshModuleShortcuts();
    setInterval(refreshModuleShortcuts, 15000);

    // ── History sidebar ───────────────────────────────────
    const renderHistory = () => {
        historyList.innerHTML = '';
        [...sessions].reverse().slice(0, 30).forEach((s, i) => {
            const idx = sessions.length - 1 - i;
            const item = document.createElement('div');
            item.className = 'history-item';
            item.innerHTML = `<div class="hist-title">${escHtml(s.title)}</div><div class="hist-time">${s.time}</div>`;
            item.addEventListener('click', () => loadSession(idx));
            historyList.appendChild(item);
        });
    };

    const saveSession = () => {
        if (!chatHistory.length) return;
        const title = chatHistory[0]?.content?.slice(0, 48) + (chatHistory[0]?.content?.length > 48 ? '…' : '') || 'Conversación';
        const existing = sessions.find(s => s.id === currentSessionId);
        if (existing) {
            existing.messages = [...chatHistory]; existing.title = title;
        } else {
            currentSessionId = Date.now();
            sessions.push({ id: currentSessionId, title, time: now(), messages: [...chatHistory] });
        }
        while (sessions.length > 50) sessions.shift();
        localStorage.setItem('inf_sessions', JSON.stringify(sessions));
        renderHistory();
    };

    const loadSession = (idx) => {
        const s = sessions[idx]; if (!s) return;
        currentSessionId = s.id;
        chatHistory = [...s.messages];
        hideWelcome();
        clearChatMessages();
        chatHistory.forEach(m => {
            if (m.role === 'user') addMessage(m.content, 'user', m.mediaData || null, null, m.ts);
            else if (m.role === 'assistant') addMessage(m.content, 'bot', m.mediaData || null, m.meta || null, m.ts);
        });
        if (window.innerWidth <= 768) sidebar.classList.add('collapsed');
    };

    renderHistory();

    // ── Welcome screen ────────────────────────────────────
    const hideWelcome = () => {
        if (welcomeScreen) welcomeScreen.style.display = 'none';
    };
    const showWelcome = () => {
        clearChatMessages();
        if (welcomeScreen) {
            welcomeScreen.style.display = 'flex';
            chatBox.prepend(welcomeScreen);
        }
    };

    // Chips
    document.querySelectorAll('.chip').forEach(chip => {
        chip.addEventListener('click', () => {
            userInput.value = chip.dataset.prompt || '';
            autoResize();
            userInput.focus();
        });
    });

    // ── Chat DOM helpers ──────────────────────────────────
    const clearChatMessages = () => {
        [...chatBox.children].forEach(el => {
            if (el !== welcomeScreen) chatBox.removeChild(el);
        });
    };

    // Add code copy buttons after rendering
    const addCopyButtons = (container) => {
        container.querySelectorAll('pre').forEach(pre => {
            if (pre.parentElement?.classList.contains('code-block-wrap')) return;
            const wrap = document.createElement('div');
            wrap.className = 'code-block-wrap';
            pre.parentNode.insertBefore(wrap, pre);
            wrap.appendChild(pre);
            const btn = document.createElement('button');
            btn.className = 'copy-code-btn';
            btn.textContent = '📋 Copiar';
            btn.onclick = () => {
                navigator.clipboard.writeText(pre.textContent || '');
                btn.textContent = '✔ Copiado';
                setTimeout(() => btn.textContent = '📋 Copiar', 1800);
            };
            wrap.appendChild(btn);
        });
    };

    /**
     * addMessage — agrega un grupo de mensaje al chat
     * @param {string} text        — Texto / markdown a mostrar
     * @param {string} role        — 'user' | 'bot' | 'loading'
     * @param {object} mediaData   — {preview, type, name, result}
     * @param {object} meta        — {selected_model, reason}
     * @param {string} timestamp   — Texto de fecha/hora
     */
    const addMessage = (text, role, mediaData = null, meta = null, timestamp = null) => {
        const group = document.createElement('div');
        group.className = `message-group ${role}`;

        // ── Meta row ──
        const metaRow = document.createElement('div');
        metaRow.className = 'msg-meta';
        const tsSpan = document.createElement('span');
        tsSpan.textContent = timestamp || now();
        metaRow.appendChild(tsSpan);
        if (meta?.selected_model) {
            const badge = document.createElement('span');
            badge.className = 'model-tag';
            const ragInfo = meta.rag_hits ? ` · RAG:${meta.rag_hits}` : '';
            badge.textContent = `🧠 ${meta.selected_model}${ragInfo}`;
            metaRow.appendChild(badge);
        }
        group.appendChild(metaRow);

        // ── Bubble ──
        const bubble = document.createElement('div');
        bubble.className = 'bubble';

        if (role === 'loading') {
            const sp = document.createElement('div'); sp.className = 'spinner';
            const dots = document.createElement('div'); dots.className = 'dot-loader';
            dots.innerHTML = '<span></span><span></span><span></span>';
            const lbl = document.createElement('span'); lbl.textContent = text || 'Infinity está procesando…';
            bubble.appendChild(sp);
            bubble.appendChild(dots);
            bubble.appendChild(lbl);
        } else {
            // Multi-file preview in the user bubble
            if (Array.isArray(mediaData?.attachments) && mediaData.attachments.length) {
                const tray = document.createElement('div');
                tray.className = 'message-attachment-grid';
                mediaData.attachments.forEach(item => {
                    const tile = document.createElement('div');
                    tile.className = 'message-attachment-tile';
                    if (item.preview && item.type?.startsWith('image/')) {
                        const img = document.createElement('img');
                        img.src = item.preview; img.alt = item.name || 'Imagen adjunta';
                        tile.appendChild(img);
                    } else {
                        const icon = document.createElement('span');
                        icon.className = 'message-attachment-icon';
                        icon.textContent = item.type?.startsWith('video/') ? '▶' : '▤';
                        tile.appendChild(icon);
                    }
                    const name = document.createElement('span');
                    name.textContent = item.name || 'Archivo';
                    tile.appendChild(name);
                    tray.appendChild(tile);
                });
                bubble.appendChild(tray);
            } else if (mediaData?.preview) {
                if (mediaData.type === 'image') {
                    const img = document.createElement('img');
                    img.src = mediaData.preview; img.className = 'inline-media';
                    img.alt = 'Imagen adjunta'; bubble.appendChild(img);
                } else if (mediaData.type === 'video') {
                    const vid = document.createElement('video');
                    vid.src = mediaData.preview; vid.controls = true;
                    vid.className = 'inline-media'; bubble.appendChild(vid);
                } else {
                    const lbl = document.createElement('div');
                    lbl.className = 'file-label';
                    lbl.textContent = '📁 ' + (mediaData.name || 'Archivo adjunto');
                    bubble.appendChild(lbl);
                }
            }

            // Text (with Markdown for bot)
            const textDiv = document.createElement('div');
            textDiv.className = 'bubble-text';
            if (role === 'bot') {
                textDiv.innerHTML = renderMd(text);
                // Syntax highlighting
                if (window.hljs) {
                    textDiv.querySelectorAll('pre code').forEach(el => hljs.highlightElement(el));
                }
                addCopyButtons(textDiv);
            } else {
                textDiv.textContent = text;
            }
            bubble.appendChild(textDiv);

            // AI result media (image/video)
            if (mediaData?.result) {
                const rWrap = document.createElement('div'); rWrap.className = 'result-media-wrap';
                if (/\.(mp4|webm|mov)(\?|$)/i.test(mediaData.result)) {
                    const vid = document.createElement('video');
                    vid.src = mediaData.result; vid.controls = true;
                    vid.className = 'inline-media result-img'; rWrap.appendChild(vid);
                } else {
                    const img = document.createElement('img');
                    img.src = mediaData.result; img.className = 'inline-media result-img';
                    img.alt = 'Resultado IA'; rWrap.appendChild(img);
                }
                // Download link
                const dl = document.createElement('a');
                dl.href = mediaData.result; dl.download = '';
                dl.style.cssText = 'font-size:.74rem;color:var(--gold);margin-top:4px;text-decoration:underline;';
                dl.textContent = '⬇ Descargar';
                rWrap.appendChild(dl);
                bubble.appendChild(rWrap);
            }
        }

        group.appendChild(bubble);

        // ── Bot actions ──
        if (role === 'bot') {
            const actions = document.createElement('div'); actions.className = 'msg-actions';
            const copyBtn = document.createElement('button');
            copyBtn.type = 'button';
            copyBtn.className = 'msg-copy-btn';
            const copyIcon = '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><rect x="8" y="8" width="13" height="13" rx="2"/><path d="M16 8V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h3"/></svg>';
            copyBtn.innerHTML = copyIcon + '<span>Copiar</span>';
            copyBtn.onclick = async () => {
                try {
                    await navigator.clipboard.writeText(text);
                    copyBtn.innerHTML = copyIcon + '<span>Copiado</span>';
                } catch {
                    copyBtn.innerHTML = copyIcon + '<span>Sin permiso</span>';
                }
                setTimeout(() => copyBtn.innerHTML = copyIcon + '<span>Copiar</span>', 1800);
            };
            const speakBtn = document.createElement('button');
            speakBtn.type = 'button';
            speakBtn.className = 'msg-speak-btn';
            const playIcon = '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 3v18l15-9z"/></svg>';
            const stopIcon = '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><rect x="5" y="5" width="14" height="14" rx="2"/></svg>';
            const setSpeakButton = (playing) => {
                speakBtn.innerHTML = (playing ? stopIcon : playIcon) + '<span>' + (playing ? 'Detener' : 'Escuchar') + '</span>';
                speakBtn.title = playing ? 'Detener reproducción' : 'Reproducir respuesta';
                speakBtn.setAttribute('aria-label', speakBtn.title);
                speakBtn.classList.toggle('speaking', playing);
            };
            setSpeakButton(false);
            let serverAudio = null;
            let speechWatchdog = null;
            let speechCancelled = false;
            let fallbackStarted = false;
            const resetSpeechButton = () => {
                speechCancelled = true;
                clearTimeout(speechWatchdog);
                if (serverAudio) {
                    serverAudio.pause();
                    serverAudio = null;
                }
                if ('speechSynthesis' in window) window.speechSynthesis.cancel();
                setSpeakButton(false);
                if (activeSpeechCancel === resetSpeechButton) activeSpeechCancel = null;
            };
            const playWithServer = async () => {
                const response = await fetch('/voice/speak', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ text })
                });
                const type = response.headers.get('content-type') || '';
                if (!response.ok) {
                    const error = type.includes('json') ? await response.json().catch(() => ({})) : {};
                    throw new Error(error.detail || 'El motor de voz no está disponible.');
                }
                if (type.includes('audio/')) {
                    const blob = await response.blob();
                    const url = URL.createObjectURL(blob);
                    serverAudio = new Audio(url);
                    serverAudio.onended = () => { URL.revokeObjectURL(url); resetSpeechButton(); };
                    serverAudio.onerror = () => { URL.revokeObjectURL(url); resetSpeechButton(); addMessage('⚠️ El navegador no pudo reproducir el audio generado.', 'bot'); };
                    setSpeakButton(true);
                    await serverAudio.play();
                    return;
                }
                const result = await response.json();
                if (result.played_on_device) addMessage('🔊 ' + (result.message || 'Reproduciendo en el dispositivo.'), 'bot');
                resetSpeechButton();
            };
            speakBtn.onclick = async () => {
                if (speakBtn.classList.contains('speaking')) {
                    resetSpeechButton();
                    return;
                }
                if (activeSpeechCancel) activeSpeechCancel();
                resetSpeechButton();
                speechCancelled = false;
                fallbackStarted = false;
                activeSpeechCancel = resetSpeechButton;
                if ('speechSynthesis' in window && window.SpeechSynthesisUtterance) {
                    try {
                        const voices = window.speechSynthesis.getVoices();
                        if (!voices.length) {
                            await Promise.race([
                                new Promise(resolve => window.speechSynthesis.addEventListener('voiceschanged', resolve, { once: true })),
                                new Promise(resolve => setTimeout(resolve, 900))
                            ]);
                        }
                        const utterance = new SpeechSynthesisUtterance(text);
                        utterance.lang = 'es-MX';
                        utterance.rate = 1;
                        utterance.volume = 1;
                        const available = window.speechSynthesis.getVoices();
                        const spanish = available.find(v => /^es(-|_)/i.test(v.lang) && /mex|españ|spanish/i.test(v.name + ' ' + v.lang))
                            || available.find(v => /^es(-|_)/i.test(v.lang));
                        if (spanish) utterance.voice = spanish;
                        let started = false;
                        let finished = false;
                        utterance.onstart = () => { started = true; setSpeakButton(true); };
                        utterance.onend = () => { finished = true; resetSpeechButton(); };
                        utterance.onerror = () => {
                            finished = true;
                            clearTimeout(speechWatchdog);
                            if (speechCancelled || fallbackStarted) return;
                            fallbackStarted = true;
                            window.speechSynthesis.cancel();
                            playWithServer().catch(error => { resetSpeechButton(); addMessage('⚠️ No se pudo reproducir la voz: ' + error.message, 'bot'); });
                        };
                        window.speechSynthesis.speak(utterance);
                        speechWatchdog = setTimeout(() => {
                            if (!started && !finished && !fallbackStarted && !speechCancelled) {
                                fallbackStarted = true;
                                window.speechSynthesis.cancel();
                                playWithServer().catch(error => { resetSpeechButton(); addMessage('⚠️ No se pudo reproducir la voz: ' + error.message, 'bot'); });
                            }
                        }, 4500);
                        return;
                    } catch (error) {
                        window.speechSynthesis.cancel();
                    }
                }
                try { await playWithServer(); }
                catch (error) { resetSpeechButton(); addMessage('⚠️ No se pudo reproducir la voz: ' + error.message, 'bot'); }
            };
            actions.appendChild(copyBtn); actions.appendChild(speakBtn);
            group.appendChild(actions);
        }

        chatBox.appendChild(group);
        chatBox.scrollTop = chatBox.scrollHeight;
        return group;
    };

    const addLoading = (label) => addMessage(label || 'Infinity está trabajando…', 'loading');
    const removeEl   = el => { try { if (el?.parentNode) el.parentNode.removeChild(el); } catch {} };

    // ── File attachment ───────────────────────────────────
    const syncAttachmentAliases = () => {
        attachedFile = attachedFiles[0]?.file || null;
        attachedBase64 = attachedFiles[0]?.base64 || null;
        attachedExtractedText = attachedFiles
            .filter(item => item.extractedText)
            .map(item => '[Archivo: ' + item.file.name + ']\\n' + item.extractedText)
            .join('\\n\\n');
    };

    const renderAttachmentTray = () => {
        attachmentList.replaceChildren();
        attachedFiles.forEach((item, index) => {
            const card = document.createElement('div');
            card.className = 'attachment-card';
            if (item.file.type.startsWith('image/') && item.base64) {
                const thumb = document.createElement('img');
                thumb.className = 'attachment-card-thumb';
                thumb.src = item.base64;
                thumb.alt = 'Vista previa: ' + item.file.name;
                card.appendChild(thumb);
            } else {
                const icon = document.createElement('span');
                icon.className = 'attachment-card-icon';
                icon.textContent = item.file.type.startsWith('video/') ? '▶' : '▤';
                card.appendChild(icon);
            }
            const meta = document.createElement('span');
            meta.className = 'attachment-card-meta';
            meta.textContent = item.file.name + (item.loading ? ' · leyendo…' : item.error ? ' · no leído' : item.extractedText ? ' · listo' : '');
            card.appendChild(meta);
            const remove = document.createElement('button');
            remove.type = 'button';
            remove.className = 'attachment-card-remove';
            remove.title = 'Quitar ' + item.file.name;
            remove.textContent = '×';
            remove.addEventListener('click', () => {
                attachedFiles.splice(index, 1);
                syncAttachmentAliases();
                renderAttachmentTray();
            });
            card.appendChild(remove);
            attachmentList.appendChild(card);
        });
        attachBar.classList.toggle('hidden', attachedFiles.length === 0);
        removeAttBtn.classList.toggle('hidden', attachedFiles.length === 0);
    };

    const clearAttachment = () => {
        attachedFiles = [];
        syncAttachmentAliases();
        promptFile.value = '';
        renderAttachmentTray();
    };

    uploadBtn.addEventListener('click', () => promptFile.click());
    removeAttBtn.addEventListener('click', clearAttachment);

    promptFile.addEventListener('change', async () => {
        const incoming = Array.from(promptFile.files || []);
        promptFile.value = '';
        if (!incoming.length) return;
        const merged = [...attachedFiles.map(item => item.file), ...incoming];
        const unique = merged.filter((file, index, all) => all.findIndex(other => other.name === file.name && other.size === file.size && other.lastModified === file.lastModified) === index);
        if (unique.length > 10) {
            addMessage('⚠️ Puedes adjuntar como máximo 10 archivos por mensaje.', 'bot');
            return;
        }
        const oversized = unique.find(file => file.size > 15 * 1024 * 1024);
        if (oversized) {
            addMessage('⚠️ "' + oversized.name + '" supera el límite de 15 MiB por archivo.', 'bot');
            return;
        }
        const totalBytes = unique.reduce((sum, file) => sum + file.size, 0);
        if (totalBytes > 50 * 1024 * 1024) {
            addMessage('⚠️ El conjunto de adjuntos no puede superar 50 MiB para proteger la memoria del teléfono.', 'bot');
            return;
        }
        const previous = new Map(attachedFiles.map(item => [item.file.name + ':' + item.file.size + ':' + item.file.lastModified, item]));
        attachedFiles = unique.map(file => previous.get(file.name + ':' + file.size + ':' + file.lastModified) || { file, base64: null, extractedText: '', loading: true, error: '' });
        syncAttachmentAliases();
        renderAttachmentTray();
        for (const item of attachedFiles) {
            if (item.base64 || item.error) continue;
            try {
                item.base64 = await readB64(item.file);
                if (!item.file.type.startsWith('image/') && !item.file.type.startsWith('video/')) {
                    const response = await fetch('/documents/read', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ filename: item.file.name, content_base64: item.base64 })
                    });
                    const result = await response.json();
                    if (!response.ok) throw new Error(result.detail || 'No se pudo leer el documento');
                    item.extractedText = result.text || '';
                    item.truncated = Boolean(result.truncated);
                }
                item.loading = false;
            } catch (error) {
                item.loading = false;
                item.error = String(error.message || error);
                addMessage('⚠️ No pude procesar "' + item.file.name + '": ' + item.error, 'bot');
            }
            syncAttachmentAliases();
            renderAttachmentTray();
        }
    });

    const readB64 = file => new Promise(res => {
        if (!file) return res(null);
        const r = new FileReader();
        r.onload = () => res(r.result);
        r.readAsDataURL(file);
    });

    // ── Voz: grabación con estados explícitos y parada por segunda pulsación ──
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    let recognition = null;
    let recognitionActive = false;
    let recognitionRestart = false;
    let mediaRecorder = null;
    let recordedChunks = [];
    let recordingState = 'idle';
    let cancelRecordingPermission = false;

    const setMicState = (state) => {
        recordingState = state;
        const micIcon = '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="2" width="6" height="13" rx="3"/><path d="M5 10v2a7 7 0 0 0 14 0v-2M12 19v3m-4 0h8"/></svg>';
        const stopIcon = '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2"><rect x="5" y="5" width="14" height="14" rx="2"/></svg>';
        const waitIcon = '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2v4m0 12v4M4.93 4.93l2.83 2.83m8.48 8.48 2.83 2.83M2 12h4m12 0h4M4.93 19.07l2.83-2.83m8.48-8.48 2.83-2.83"/></svg>';
        micBtn.innerHTML = (state === 'recording' || state === 'listening' || state === 'stopping') ? stopIcon
            : (state === 'requesting' || state === 'transcribing') ? waitIcon : micIcon;
        micBtn.classList.toggle('recording', state === 'recording' || state === 'listening');
        micBtn.classList.toggle('processing', state === 'requesting' || state === 'transcribing' || state === 'stopping');
        const labels = {
            idle: 'Grabar voz y convertir a texto',
            requesting: 'Solicitando permiso de micrófono… pulsa otra vez para cancelar',
            recording: 'Grabando… pulsa otra vez para detener y transcribir',
            stopping: 'Deteniendo grabación…',
            transcribing: 'Transcribiendo audio… espera',
            listening: 'Escuchando… pulsa otra vez para detener',
        };
        micBtn.title = labels[state] || labels.idle;
        micBtn.setAttribute('aria-label', micBtn.title);
        micBtn.dataset.recordingState = state;
    };

    const transcribeBlob = async (blob, extension) => {
        if (!blob || !blob.size) throw new Error('La grabación está vacía. Mantén pulsado el micrófono mientras hablas.');
        const voiceLoading = addMessage('🎙️ Transcribiendo audio…', 'loading');
        let socket = null;
        try {
            const scheme = location.protocol === 'https:' ? 'wss:' : 'ws:';
            socket = new WebSocket(scheme + '//' + location.host + '/ws/voice');
            const waitFor = (expected, timeoutMs = 12000) => new Promise((resolve, reject) => {
                const timer = setTimeout(() => {
                    socket.removeEventListener('message', onMessage);
                    reject(new Error('Tiempo de espera agotado en WebSocket de voz.'));
                }, timeoutMs);
                const onMessage = event => {
                    let data;
                    try { data = JSON.parse(event.data); } catch { return; }
                    if (data.type === 'error') {
                        clearTimeout(timer);
                        socket.removeEventListener('message', onMessage);
                        const error = new Error(data.detail || 'Error de voz.');
                        error.serverError = true;
                        reject(error);
                    } else if (expected.includes(data.type)) {
                        clearTimeout(timer);
                        socket.removeEventListener('message', onMessage);
                        resolve(data);
                    }
                };
                socket.addEventListener('message', onMessage);
            });
            await new Promise((resolve, reject) => {
                socket.onopen = resolve;
                socket.onerror = () => reject(new Error('No se pudo abrir el WebSocket de voz.'));
                socket.onclose = () => reject(new Error('El WebSocket de voz se cerró antes de completar la transcripción.'));
            });
            socket.send(JSON.stringify({ type: 'config', extension, language: 'es' }));
            await waitFor(['configured']);
            const chunkSize = 256 * 1024;
            for (let offset = 0; offset < blob.size; offset += chunkSize) {
                const chunk = await blob.slice(offset, Math.min(offset + chunkSize, blob.size)).arrayBuffer();
                socket.send(chunk);
                await waitFor(['ack']);
            }
            socket.send(JSON.stringify({ type: 'finish' }));
            const message = await waitFor(['transcription'], 120000);
            const transcript = String(message.result?.texto || '').trim();
            if (!transcript) throw new Error('No se detectó voz en la grabación.');
            userInput.value = (userInput.value ? userInput.value.trimEnd() + ' ' : '') + transcript;
            autoResize();
            userInput.focus();
        } catch (websocketError) {
            if (websocketError.serverError) throw websocketError;
            if (socket && socket.readyState < WebSocket.CLOSING) socket.close();
            const dataUrl = await new Promise((resolve, reject) => {
                const reader = new FileReader();
                reader.onload = () => resolve(reader.result);
                reader.onerror = () => reject(new Error('No se pudo leer la grabación.'));
                reader.readAsDataURL(blob);
            });
            const response = await fetch('/voice/transcribe', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ audio_base64: dataUrl, extension, language: 'es' })
            });
            const result = await response.json().catch(() => ({}));
            if (!response.ok) throw new Error(result.detail || result.motivo || 'No se pudo transcribir');
            const transcript = String(result.texto || '').trim();
            if (!transcript) throw new Error('No se detectó voz en la grabación.');
            userInput.value = (userInput.value ? userInput.value.trimEnd() + ' ' : '') + transcript;
            autoResize();
            userInput.focus();
        } finally {
            if (socket && socket.readyState < WebSocket.CLOSING) socket.close();
            removeEl(voiceLoading);
        }
    };

    const startBrowserRecognition = () => {
        if (!SR) {
            addMessage('⚠️ Este navegador no admite reconocimiento de voz. Usa Chrome actualizado y concede permiso al micrófono.', 'bot');
            setMicState('idle');
            return;
        }
        if (!recognition) {
            recognition = new SR();
            recognition.lang = 'es-MX';
            recognition.interimResults = true;
            recognition.continuous = true;
            let baseText = '';
            recognition.onstart = () => {
                recognitionActive = true;
                baseText = userInput.value ? userInput.value.trimEnd() + ' ' : '';
                setMicState('listening');
            };
            recognition.onresult = (event) => {
                let transcript = '';
                for (let i = 0; i < event.results.length; i++) transcript += event.results[i][0].transcript;
                userInput.value = baseText + transcript;
                autoResize();
            };
            recognition.onerror = (event) => {
                recognitionActive = false;
                recognitionRestart = false;
                setMicState('idle');
                if (event.error !== 'aborted' && event.error !== 'no-speech') addMessage('⚠️ Error de reconocimiento: ' + event.error, 'bot');
            };
            recognition.onend = () => {
                recognitionActive = false;
                if (recognitionRestart) {
                    recognitionRestart = false;
                    try { recognition.start(); } catch { setMicState('idle'); }
                } else {
                    setMicState('idle');
                }
            };
        }
        setMicState('requesting');
        try { recognition.start(); }
        catch (error) {
            setMicState('idle');
            addMessage('⚠️ No se pudo iniciar el reconocimiento: ' + error.message, 'bot');
        }
    };

    const startMediaRecording = async () => {
        if (SR) {
            startBrowserRecognition();
            return;
        }
        if (!navigator.mediaDevices?.getUserMedia || !window.MediaRecorder) {
            addMessage('⚠️ No hay reconocimiento de voz ni grabador de audio disponible en este navegador.', 'bot');
            setMicState('idle');
            return;
        }
        cancelRecordingPermission = false;
        setMicState('requesting');
        let stream;
        try {
            stream = await navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true, autoGainControl: true } });
            if (cancelRecordingPermission) {
                stream.getTracks().forEach(track => track.stop());
                setMicState('idle');
                return;
            }
            recordedChunks = [];
            const candidates = ['audio/webm;codecs=opus', 'audio/mp4', 'audio/ogg;codecs=opus'];
            const mimeType = candidates.find(type => MediaRecorder.isTypeSupported(type)) || '';
            const recorder = new MediaRecorder(stream, mimeType ? { mimeType } : undefined);
            mediaRecorder = recorder;
            recorder.ondataavailable = event => { if (event.data?.size) recordedChunks.push(event.data); };
            recorder.onerror = event => {
                stream.getTracks().forEach(track => track.stop());
                mediaRecorder = null;
                setMicState('idle');
                addMessage('⚠️ Falló la grabación: ' + (event.error?.message || 'error del micrófono'), 'bot');
            };
            recorder.onstop = async () => {
                stream.getTracks().forEach(track => track.stop());
                mediaRecorder = null;
                setMicState('transcribing');
                const mime = recorder.mimeType || 'audio/webm';
                const extension = mime.includes('mp4') ? 'mp4' : mime.includes('ogg') ? 'ogg' : 'webm';
                try {
                    const blob = new Blob(recordedChunks, { type: mime });
                    await transcribeBlob(blob, extension);
                } catch (error) {
                    addMessage('⚠️ ' + (error.message || 'No se pudo transcribir. Revisa el motor de voz local.'), 'bot');
                } finally {
                    recordedChunks = [];
                    setMicState('idle');
                }
            };
            recorder.start(250);
            setMicState('recording');
        } catch (error) {
            stream?.getTracks().forEach(track => track.stop());
            mediaRecorder = null;
            setMicState('idle');
            addMessage('⚠️ No se pudo acceder al micrófono: ' + (error.message || error) + '. Revisa los permisos del navegador.', 'bot');
        }
    };

    micBtn.addEventListener('click', () => {
        if (recordingState === 'requesting') {
            if (recognition) {
                recognitionRestart = false;
                setMicState('stopping');
                try { recognition.abort(); } catch { setMicState('idle'); }
            } else {
                cancelRecordingPermission = true;
                setMicState('stopping');
            }
            return;
        }
        if (recordingState === 'recording' && mediaRecorder?.state === 'recording') {
            setMicState('stopping');
            mediaRecorder.stop();
            return;
        }
        if (recordingState === 'listening' && recognition) {
            setMicState('stopping');
            recognitionRestart = false;
            try { recognition.stop(); } catch { setMicState('idle'); }
            return;
        }
        if (recordingState === 'stopping') {
            if (recognitionActive) recognitionRestart = true;
            return;
        }
        if (recordingState === 'transcribing') {
            addMessage('⏳ Estoy convirtiendo la grabación anterior a texto. Espera un momento.', 'bot');
            return;
        }
        startMediaRecording();
    });

    // ── Settings ──────────────────────────────────────────
    settingsToggle.addEventListener('click', () => {
        settingsPanel.classList.toggle('hidden');
        hubPanel?.classList.add('hidden');
        if (window.innerWidth <= 768) sidebar.classList.add('collapsed');
    });
    closeSettings.addEventListener('click', () => settingsPanel.classList.add('hidden'));
    saveSettings.addEventListener('click', async () => {
        try {
            await fetch('/settings', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    mode: modeSelect.value,
                    temperature: parseFloat(tempInput.value),
                    max_tokens: parseInt(tokensInput.value, 10),
                    system_prompt: sysPrmpt.value
                })
            });
            modeBadge.textContent = `● Modo: ${modeSelect.value}`;
            settingsPanel.classList.add('hidden');
            addMessage(`✅ Ajustes guardados.\n- Modo: **${modeSelect.value}**\n- Temperatura: ${tempInput.value}\n- Tokens: ${tokensInput.value}`, 'bot');
        } catch { addMessage('❌ Error guardando ajustes.', 'bot'); }
    });

    // Load settings from server
    try {
        const sr = await fetch('/settings');
        if (sr.ok) {
            const s = await sr.json();
            modeSelect.value = s.mode || 'offline';
            modeBadge.textContent = `● Modo: ${modeSelect.value}`;
            if (s.temperature != null) tempInput.value = s.temperature;
            if (s.max_tokens != null) tokensInput.value = s.max_tokens;
            if (s.system_prompt) sysPrmpt.value = s.system_prompt;
        }
    } catch {}

    // ── New chat ──────────────────────────────────────────
    newChatBtn.addEventListener('click', () => {
        saveSession();
        chatHistory = []; currentSessionId = null;
        threadImageB64 = null;
        showWelcome();
        clearAttachment();
        if (window.innerWidth <= 768) sidebar.classList.add('collapsed');
    });

    // ── Intent detection ──────────────────────────────────
    const detectMedia = (text, hasFile, hasThreadImage = false) => {
        const l = (text || '').toLowerCase();
        const isVideo  = /\b(video|animaci[oó]n|clip|reel|gr[aá]bame|grabaci[oó]n|gif animado|animar|an[ií]mala)\b/.test(l);
        const isImage  = /\b(imagen|foto|dibujo|ilustraci[oó]n|logo|wallpaper|retrato|poster|im[aá]gen|thumbnail|banner|diseño|disenar|dibuja|ilustra)\b/.test(l);
        const isCreate = /\b(crea|crear|genera|generar|haz|hazme|dibuja|dise[nñ]a|produce|diseña|genera)\b/.test(l);
        const isEdit   = /\b(edita|editar|modifica|cambia|quita|pon|ponle|agrega|mejora|transforma|convierte|convi[eé]rtela|reemplaza|borra|filtr[ao]|colorea|recorta|redimensiona|a[nñ]ade|mejorar|arregla|ajusta|retoca|enhance|afterglow|atardecer|cinematogr[aá]fic[oa]|estilo|hazla|hazlo)\b/.test(l);

        const isVision = /\b(describe|analiza|explica|qu[eé]\s+(es|hay|ves|dice)|lee|identifica|reconoce|vision)\b/.test(l);

        if (hasFile) {
            if (isVideo) return { endpoint: '/edit-video', label: 'Esperando resultado de video editado...' };
            if (isVision && !isEdit && !isCreate) {
                return { endpoint: '/analyze-image', label: 'Analizando imagen con modelo de visión local (SmolVLM)...' };
            }
            if (isCreate && !isEdit) {
                return { endpoint: '/generate-image', label: 'Esperando resultado de imagen creada con tu imagen...' };
            }
            if (isEdit) return { endpoint: '/edit-image', label: 'Esperando resultado de imagen ya editada...' };
            return { endpoint: '/analyze-image', label: 'Analizando imagen adjunta con visión IA...' };
        }
        if (hasThreadImage && (isEdit || isVideo || isVision)) {
            if (isVideo) return { endpoint: '/edit-video', label: 'Esperando resultado de video con la imagen del hilo...', useThreadImage: true };
            if (isVision && !isEdit) return { endpoint: '/analyze-image', label: 'Analizando imagen del hilo con SmolVLM...', useThreadImage: true };
            return { endpoint: '/edit-image', label: 'Esperando resultado de imagen editada (siguiendo el hilo)...', useThreadImage: true };
        }
        if (isCreate && isVideo) return { endpoint: '/generate-video', label: 'Creando vídeo con Infinity Media...' };
        if (isEdit   && isVideo) return { endpoint: '/edit-video',    label: 'Esperando resultado de video editado...' };
        if (isCreate && isImage) return { endpoint: '/generate-image', label: 'Creando imagen con Infinity Media...' };
        if (isEdit && isImage && hasThreadImage) return { endpoint: '/edit-image', label: 'Editando imagen del hilo...', useThreadImage: true };
        return null;
    };

    // ── SEND ─────────────────────────────────────────────
    const sendMessage = async () => {
        if (isRecording && recognition) recognition.stop();
        const userText = userInput.value.trim();
        if (attachedFiles.some(item => item.loading)) { addMessage('⏳ Estoy preparando los archivos adjuntos. Espera a que todos aparezcan como listos.', 'bot'); return; }
        if (!userText && attachedFiles.length === 0) return;

        const promptText     = userText || 'Procesar archivo adjunto';
        const constructorVerbs = /\b(construye|construir|modifica|modificar|edita|editar|implementa|implementar|corrige|corregir|actualiza|actualizar|programa|programar|crea|crear|agrega|agregar|añade|añadir|quita|quitar|cambia|cambiar|mejora|mejorar|optimiza|optimizar|conecta|conectar|diseña|diseñar|haz)\b/i;
        const constructorTargets = /\b(interfaz|interface|c[oó]digo|archivo|m[oó]dulo|bot[oó]n|botones|html|css|javascript|python|kotlin|servidor|puerto|repositorio|github|termux|script|funci[oó]n|api|aplicaci[oó]n)\b/i;
        const promptIsConstructor = constructorMode || /\b(modo constructor|constructor)\b/i.test(promptText) || (constructorVerbs.test(promptText) && constructorTargets.test(promptText));
        const promptIsConstructorRollback = /\b(revierte|revertir|deshacer|deshaz|rollback)\b/i.test(promptText) && /\b(constructor|(?:ú|u)ltimo cambio|cambio anterior)\b/i.test(promptText);
        const selectedAttachments = attachedFiles.slice();
        const hasFile        = selectedAttachments.length > 0;
        const fileType       = selectedAttachments[0]?.file.type || '';
        const fileName       = selectedAttachments[0]?.file.name || '';
        const currentB64     = selectedAttachments[0]?.base64 || null;
        const firstImageAttachment = selectedAttachments.find(item => item.file.type.startsWith('image/'));
        if (firstImageAttachment?.base64) threadImageB64 = firstImageAttachment.base64;
        const filePreviewType = fileType.startsWith('image/') ? 'image'
                              : fileType.startsWith('video/') ? 'video' : 'file';

        // Show welcome → hide
        hideWelcome();

        // User bubble
        const userMedia = hasFile ? { preview: currentB64, type: filePreviewType, name: attachedFiles.map(item => item.file.name).join(', '), attachments: attachedFiles.map(item => ({name:item.file.name,type:item.file.type,preview:item.file.type.startsWith('image/')?item.base64:null})) } : null;
        addMessage(promptText, 'user', userMedia);
        const extractedAttachments = selectedAttachments.filter(item => item.extractedText).map(item => '[Archivo: ' + item.file.name + ']\n' + item.extractedText).join('\n\n');
        const modelPromptText = extractedAttachments
            ? promptText + '\n\n[CONTENIDO DE LOS DOCUMENTOS ADJUNTOS]\n' + extractedAttachments
            : promptText + (hasFile ? '\n\n[Archivos adjuntos: ' + selectedAttachments.map(item => item.file.name).join(', ') + ']' : '');
        chatHistory.push({ role: 'user', content: modelPromptText, ts: now() });
        userInput.value = ''; autoResize(); clearAttachment();
        sendBtn.disabled = true;

        const firstMediaFile = selectedAttachments.find(item => item.file.type.startsWith('image/') || item.file.type.startsWith('video/'));
        const hasMediaFile = Boolean(firstMediaFile);
        if (promptIsConstructorRollback) {
            const rollbackLoader = addLoading('Constructor: revirtiendo el último cambio…');
            try {
                const response = await fetch('/constructor/rollback', { method: 'POST' });
                const result = await response.json().catch(() => ({}));
                if (!response.ok) throw new Error(result.detail || 'No se pudo revertir');
                const text = (result.github_pushed
                    ? '↩️ Rollback guardado en Termux y publicado en GitHub/main.'
                    : '⚠️ Rollback guardado en Termux; falta sincronizar GitHub/main.')
                    + '\nCommit: ' + result.commit + '\nCambio revertido: ' + result.reverted_commit;
                removeEl(rollbackLoader);
                addMessage(text, 'bot');
                chatHistory.push({ role: 'assistant', content: text, ts: now() });
            } catch (error) {
                removeEl(rollbackLoader);
                addMessage('❌ ' + String(error.message || error), 'bot');
            }
            sendBtn.disabled = false;
            saveSession();
            return;
        }

        const mediaIntent = detectMedia(promptText + (firstMediaFile?.file.type.startsWith('video/') ? ' video' : ''), hasMediaFile, Boolean(threadImageB64));
        const activeImageB64 = firstMediaFile?.base64 || (mediaIntent?.useThreadImage ? threadImageB64 : null);

        if (mediaIntent) {
            const loader = addLoading(mediaIntent.label);
            try {
                const mediaBase = location.protocol + '//' + location.hostname + ':4447';
                const startupResponse = await fetch('/media/ensure', { method: 'POST' });
                const startupData = await startupResponse.json().catch(() => ({}));
                if (!startupResponse.ok) throw new Error(startupData.detail || 'No se pudo iniciar Infinity Media');
                let mediaReady = false;
                for (let attempt = 0; attempt < 24; attempt++) {
                    try {
                        const health = await fetch(mediaBase + '/health', { cache: 'no-store' });
                        if (health.ok) { mediaReady = true; break; }
                    } catch {}
                    await new Promise(resolve => setTimeout(resolve, 500));
                }
                if (!mediaReady) throw new Error('Infinity Media no respondió en el puerto 4447.');
                const imageAttachments = selectedAttachments.filter(item => item.file.type.startsWith('image/') && item.base64);
                if (mediaIntent.endpoint === '/analyze-image' && imageAttachments.length > 1) {
                    const reports = [];
                    for (const item of imageAttachments) {
                        const response = await fetch(mediaBase + '/analyze-image', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ prompt: promptText, image_base64: item.base64 })
                        });
                        const result = await response.json().catch(() => ({}));
                        if (!response.ok) throw new Error(item.file.name + ': ' + (result.detail || 'falló el análisis'));
                        reports.push('### ' + item.file.name + '\n' + (result.analysis || 'No se obtuvo descripción.'));
                    }
                    removeEl(loader);
                    const reportText = '👁️ **Análisis de ' + reports.length + ' imágenes adjuntas:**\n\n' + reports.join('\n\n');
                    addMessage(reportText, 'bot', null, { selected_model: 'Infinity Vision' });
                    chatHistory.push({ role: 'assistant', content: reportText, ts: now() });
                    sendBtn.disabled = false;
                    saveSession();
                    return;
                }
                const resp = await fetch(mediaBase + mediaIntent.endpoint, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ prompt: promptText, image_base64: activeImageB64, video_base64: firstMediaFile?.file.type.startsWith('video/') ? firstMediaFile.base64 : null, video_filename: firstMediaFile?.file.name || '', duration: 5, width: 1024, height: 1024 })
                });
                const rawText = await resp.text();
                let data = {};
                try { data = JSON.parse(rawText); } catch { data = { detail: rawText }; }
                removeEl(loader);
                if (!resp.ok) {
                    const errMsg = data.detail || data.error || `Error ${resp.status}`;
                    addMessage(`❌ ${errMsg}`, 'bot', null, { selected_model: 'Infinity Media' });
                } else if (data.analysis) {
                    const ts = now();
                    const botText = `👁️ **Análisis de imagen (${data.model || 'SmolVLM'}):**\n\n${data.analysis}`;
                    addMessage(botText, 'bot', null, { selected_model: data.model || 'SmolVLM-256M' }, ts);
                    chatHistory.push({ role: 'assistant', content: botText, meta: { selected_model: data.model || 'SmolVLM-256M' }, ts });
                } else if (data.url) {
                    const resultUrl = (String(data.url).startsWith('http://') || String(data.url).startsWith('https://')) ? data.url : mediaBase + (String(data.url).startsWith('/') ? data.url : '/' + data.url);
                    const opsText = Array.isArray(data.operations) && data.operations.length
                        ? `\n- **Cambios aplicados:** ${data.operations.join(', ')}`
                        : '';
                    const mediaLabel = data.type === 'video' ? 'Vídeo' : 'Imagen';
                    const providerNote = data.ai_generated === false ? '\\n\\n_Nota: este resultado se procesó localmente; el motor no confirmó generación con IA._' : '';
                    const botText = `✅ **Listo.** ${mediaLabel} procesada para tu solicitud:\n> ${promptText}${opsText}${providerNote}`;
                    const ts = now();
                    addMessage(
                        botText,
                        'bot',
                        { result: resultUrl },
                        { selected_model: 'Infinity Media' },
                        ts
                    );
                    chatHistory.push({
                        role: 'assistant',
                        content: botText,
                        mediaData: { result: resultUrl },
                        meta: { selected_model: 'Infinity Media' },
                        ts
                    });
                } else if (data.error || data.detail) {
                    addMessage(`❌ Error: ${data.error || data.detail}`, 'bot', null, { selected_model: 'Infinity Media' });
                } else {
                    addMessage(JSON.stringify(data, null, 2), 'bot', null, { selected_model: 'Infinity Media' });
                }
            } catch (e) {
                removeEl(loader);
                addMessage('❌ Error en el servidor Media de Infinity. Verifica que esté activo en el puerto 4447.', 'bot');
            }
            sendBtn.disabled = false;
            saveSession();
            return;
        }

        // ── Chat / text / code ──────────────────────────
        const loader = addLoading(promptIsConstructor ? 'Constructor: analizando el proyecto, Skills y herramientas MCP…' : 'Infinity está pensando… 🧠');
        try {
            let constructorSystemPrompt = sysPrmpt.value;
            if (promptIsConstructor) {
                try {
                    const contextResponse = await fetch('/constructor/context', {
                        method: 'POST', headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ prompt: promptText })
                    });
                    const contextData = await contextResponse.json();
                    if (!contextResponse.ok) throw new Error(contextData.detail || 'No se pudo preparar el contexto');
                    constructorSystemPrompt += `\n\nMODO CONSTRUCTOR DE INFINITY: Actúa como arquitecto y agente de programación. Usa automáticamente las Skills y herramientas MCP del contexto cuando sean pertinentes. No inventes que ejecutaste herramientas. Devuelve ÚNICAMENTE un JSON válido con este esquema: {"kind":"infinity_patch","summary":"resumen corto","changes":[{"path":"ruta/relativa","old":"fragmento exacto","new":"reemplazo"}]}. Para crear archivos nuevos, cada elemento usa {"path":"ruta/nueva","content":"contenido completo"}.. Máximo 12 archivos, rutas relativas al repositorio y solo texto. Para modificar archivos grandes usa un único par old/new con fragmentos literales exactos copiados del contexto; cada fragmento old debe aparecer exactamente una vez. Usa content solo para archivos nuevos o pequeños. No inventes fragmentos ni rutas. No cambies secretos, claves, .env, modelos ni archivos fuera del repositorio. Si no tienes contexto suficiente, devuelve JSON {"kind":"infinity_patch","summary":"No se aplicó ningún cambio","changes":[]} y explica la limitación fuera del JSON solo si no es posible construir. Las pruebas/validaciones no deben ser inventadas. Contexto real descubierto:\n` + JSON.stringify(contextData).slice(0, 6000);
                } catch (contextError) {
                    constructorSystemPrompt += '\n\nMODO CONSTRUCTOR: prepara un parche JSON estructurado con kind=infinity_patch y changes. Contexto MCP/Skills no disponible en este momento; no afirmes haberlo usado.';
                    addMessage('⚠️ El descubrimiento de Skills/MCP no respondió: ' + String(contextError.message || contextError), 'bot');
                }
            }
            const response = await fetch('/chat', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    model: chatModelSelect?.value || 'auto',
                    messages: (promptIsConstructor ? chatHistory.slice(-2) : chatHistory).map(m => ({ role: m.role, content: m.content })),
                    temperature: promptIsConstructor ? Math.min(parseFloat(tempInput.value) || 0.2, 0.3) : (parseFloat(tempInput.value) || 0.7),
                    max_tokens:  promptIsConstructor ? (chatProviderSelect?.value === 'chatgpt_account' ? Math.min(parseInt(tokensInput.value, 10) || 2048, 4096) : Math.min(parseInt(tokensInput.value, 10) || 768, 1024)) : (parseInt(tokensInput.value, 10) || 512),
                    system_prompt: constructorSystemPrompt,
                    constructor_mode: promptIsConstructor,
                    stream: true,
                    provider: chatProviderSelect?.value || 'local'
                })
            });
            removeEl(loader);
            if (!response.ok) {
                const errData = await response.json().catch(() => ({}));
                addMessage(`❌ Error ${response.status}: ${errData.detail || JSON.stringify(errData)}`, 'bot');
                sendBtn.disabled = false;
                return;
            }
            const ts = now();
            let botReply = '';
            const activeProvider = chatProviderSelect?.value || 'local';
            const activeModelLabel = chatModelSelect?.selectedOptions?.[0]?.textContent || 'Modelo automático';
            const msgEl = addMessage('', 'bot', null, { selected_model: (activeProvider === 'chatgpt_account' ? 'ChatGPT · ' : 'Local · ') + activeModelLabel }, ts);
            const contentEl = msgEl ? (msgEl.querySelector('.msg-content, .bubble-text, p') || msgEl) : null;
            const reader = response.body.getReader();
            const decoder = new TextDecoder();
            let buf = '';
            while (true) {
                const { value, done } = await reader.read();
                if (done) break;
                buf += decoder.decode(value, { stream: true });
                const parts = buf.split('\n\n');
                buf = parts.pop() || '';
                for (const part of parts) {
                    const line = part.trim();
                    if (!line.startsWith('data:')) continue;
                    const raw = line.slice(5).trim();
                    if (raw === '[DONE]') continue;
                    try {
                        const j = JSON.parse(raw);
                        if (j.error) { botReply += `\n❌ ${j.error}`; continue; }
                        const delta = j.choices?.[0]?.delta?.content || '';
                        if (delta) {
                            botReply += delta;
                            if (contentEl) contentEl.textContent = botReply;
                        }
                    } catch (_) {}
                }
            }
            if (promptIsConstructor) {
                let patch = null;
                try {
                    const fenced = botReply.match(/```(?:json)?\s*([\s\S]*?)```/i);
                    let rawPatch = fenced?.[1] || '';
                    if (!rawPatch) {
                        const firstBrace = botReply.indexOf('{');
                        const lastBrace = botReply.lastIndexOf('}');
                        if (firstBrace >= 0 && lastBrace > firstBrace) rawPatch = botReply.slice(firstBrace, lastBrace + 1);
                    }
                    if (rawPatch) patch = JSON.parse(rawPatch);
                } catch {}
                if (patch?.kind === 'infinity_patch' && Array.isArray(patch.changes) && patch.changes.length) {
                    if (contentEl) contentEl.textContent = 'Constructor preparó ' + patch.changes.length + ' archivo(s). Guardando en Termux y sincronizando GitHub…';
                    try {
                        const applyResponse = await fetch('/constructor/apply', {
                            method: 'POST', headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ summary: patch.summary || promptText.slice(0, 90), changes: patch.changes })
                        });
                        const applyData = await applyResponse.json().catch(() => ({}));
                        if (!applyResponse.ok) throw new Error(applyData.detail || 'No se pudo aplicar el parche');
                        const statusText = applyData.github_pushed
                            ? '✅ Cambios guardados en Termux y publicados en GitHub/main.'
                            : '⚠️ Cambios guardados en Termux; falta publicar en GitHub/main.';
                        botReply = statusText + '\nCommit: ' + applyData.commit + '\nArchivos: ' + (applyData.files || []).join(', ') + (applyData.detail ? '\n' + applyData.detail : '');
                        if (contentEl) contentEl.textContent = botReply;
                    } catch (applyError) {
                        botReply += '\n\n⚠️ No se guardó el parche: ' + String(applyError.message || applyError);
                        if (contentEl) contentEl.textContent = botReply;
                    }
                } else {
                    botReply += '\n\n⚠️ No se guardaron archivos: el modelo no devolvió un parche JSON válido. No se modificó Termux ni GitHub.';
                    if (contentEl) contentEl.textContent = botReply;
                }
            }
            chatHistory.push({ role: 'assistant', content: botReply, ts });
        } catch (e) {
            removeEl(loader);
            addMessage('❌ No se pudo conectar con el servidor Infinity. Ejecuta `./Infinity` en la terminal para arrancarlo.', 'bot');
        }
        sendBtn.disabled = false;
        saveSession();
    };

    // ── Textarea auto resize ──────────────────────────────
    const autoResize = () => {
        userInput.style.height = 'auto';
        userInput.style.height = Math.min(userInput.scrollHeight, 160) + 'px';
    };

    sendBtn.addEventListener('click', sendMessage);
    userInput.addEventListener('input', autoResize);
    userInput.addEventListener('keydown', ev => {
        if (ev.key === 'Enter' && !ev.shiftKey) { ev.preventDefault(); sendMessage(); }
    });

    // ── Hub Panel (RAG / Memoria / MCP / Observabilidad / Automatización) ──
    const hubToggle = document.getElementById('hub-toggle');
    const hubPanel  = document.getElementById('hub-panel');
    const closeHub  = document.getElementById('close-hub-btn');
    const hubContent = document.getElementById('hub-content');
    let activeHubTab = 'rag';

    const renderHubTab = async (tab) => {
        activeHubTab = tab;
        document.querySelectorAll('.hub-tab').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
        hubContent.innerHTML = '<div class="hub-card">Cargando…</div>';
        try {
            if (tab === 'rag') {
                const st = await readApiJson(await fetch('/rag/stats'));
                hubContent.innerHTML = `
                    <div class="hub-card">
                        <strong>Vectores:</strong> ${st.vector_store.count} · <strong>Dimensiones:</strong> ${(st.vector_store.dimensions || []).join(', ') || '—'} · <strong>Documentos Memoria:</strong> ${st.memory_documents}
                    </div>
                    <div class="hub-row">
                        <input id="rag-id" class="hub-input" placeholder="ID opcional (ej. nota_1)" style="max-width:160px;">
                        <input id="rag-text" class="hub-input" placeholder="Texto o conocimiento a indexar con embeddings locales...">
                        <button id="rag-add-btn" class="btn-gold">➕ Indexar</button>
                    </div>
                    <div class="hub-row">
                        <input id="rag-q" class="hub-input" placeholder="Consultar base vectorial + RAG...">
                        <button id="rag-q-btn" class="btn-silver">🔍 Consultar</button>
                    </div>
                    <div id="rag-out" class="hub-card">Listo para indexar o consultar.</div>
                `;
                document.getElementById('rag-add-btn').onclick = async () => {
                    const text = document.getElementById('rag-text').value.trim();
                    const id = document.getElementById('rag-id').value.trim() || undefined;
                    if (!text) return;
                    const r = await readApiJson(await fetch('/rag/ingest', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ id, text }) }));
                    document.getElementById('rag-out').textContent = `✅ Indexado (${r.id}) con ${r.embedding_model}. Total vectores: ${r.vector_stats.count}`;
                };
                document.getElementById('rag-q-btn').onclick = async () => {
                    const query = document.getElementById('rag-q').value.trim();
                    if (!query) return;
                    const r = await readApiJson(await fetch('/rag/query', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ query }) }));
                    document.getElementById('rag-out').innerHTML = `<strong>Modelo Embeddings:</strong> ${escHtml(r.embedding_model)}<br>`
                        + (r.vector_results || []).map(v => `• [${v.score}] <b>${escHtml(v.id)}</b>: ${escHtml(v.text.slice(0, 140))}`).join('<br>') || 'Sin resultados';
                };
            } else if (tab === 'memory') {
                const mem = await readApiJson(await fetch('/memory/list'));
                hubContent.innerHTML = `
                    <div class="hub-row">
                        <input id="mem-text" class="hub-input" placeholder="Guardar dato en memoria persistente FTS5...">
                        <button id="mem-add-btn" class="btn-gold">💾 Guardar</button>
                    </div>
                    <div class="hub-row">
                        <input id="mem-q" class="hub-input" placeholder="Buscar en memoria...">
                        <button id="mem-q-btn" class="btn-silver">🔍 Buscar</button>
                    </div>
                    <div id="mem-out" class="hub-card">Total en memoria: ${mem.total}<br>${(mem.items || []).slice(0, 5).map(i => `• <b>${escHtml(i.id)}</b>: ${escHtml(i.content.slice(0, 110))}`).join('<br>')}</div>
                `;
                document.getElementById('mem-add-btn').onclick = async () => {
                    const content = document.getElementById('mem-text').value.trim();
                    if (!content) return;
                    await fetch('/memory/add', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ content }) });
                    renderHubTab('memory');
                };
                document.getElementById('mem-q-btn').onclick = async () => {
                    const query = document.getElementById('mem-q').value.trim();
                    if (!query) return;
                    const r = await readApiJson(await fetch('/memory/search', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ query }) }));
                    document.getElementById('mem-out').innerHTML = (r.results || []).map(x => `• <b>${escHtml(x.id)}</b>: ${escHtml(x.snippet || x.content)}`).join('<br>') || 'Sin coincidencias';
                };
            } else if (tab === 'media') {
                const base = 'http://127.0.0.1:4447';
                const profile = await readApiJson(await fetch(base + '/learning/profile'));
                const learning = profile.learning || {};
                hubContent.innerHTML = `
                    <div class="hub-card">
                        <b>Aprendizaje del editor</b><br>
                        Resultados evaluados: ${learning.feedback_count || 0}<br>
                        Estilos preferidos: ${(learning.preferred_styles || []).map(x => escHtml(x[0]) + ' (' + x[1] + ')').join(', ') || 'Aún sin preferencias aprendidas'}<br>
                        Proveedores mejor valorados: ${(learning.provider_successes || []).map(x => escHtml(x[0]) + ' (' + x[1] + ')').join(', ') || 'Aún sin datos'}
                    </div>
                    <div class="hub-card">
                        <b>Enseñarle a Infinity</b>
                        <p>Después de generar o editar, indica el nombre del archivo para guardar tu valoración y correcciones.</p>
                        <input id="media-filename" class="hub-input" placeholder="Nombre del archivo (ej. edit_img_....png)">
                        <select id="media-rating" class="hub-input">
                            <option value="5">5 — Excelente</option><option value="4">4 — Bueno</option>
                            <option value="3">3 — Regular</option><option value="2">2 — Malo</option><option value="1">1 — Muy malo</option>
                        </select>
                        <input id="media-style" class="hub-input" placeholder="Estilo preferido (realista, anime, cinematográfico...)">
                        <textarea id="media-correction" class="hub-input" rows="2" placeholder="¿Qué debe corregir o mantener en próximos resultados?"></textarea>
                        <textarea id="media-notes" class="hub-input" rows="2" placeholder="Notas adicionales"></textarea>
                        <button id="media-feedback-save" class="btn-gold">💾 Guardar aprendizaje</button>
                        <div id="media-feedback-status" class="hub-card">La memoria aprende de tus valoraciones; no modifica pesos del modelo.</div>
                    </div>
                `;
                document.getElementById('media-feedback-save').onclick = async () => {
                    const status = document.getElementById('media-feedback-status');
                    const filename = document.getElementById('media-filename').value.trim();
                    if (!filename) { status.textContent = 'Indica el nombre exacto del archivo generado.'; return; }
                    const response = await fetch(base + '/learning/feedback', {
                        method: 'POST', headers: {'Content-Type':'application/json'},
                        body: JSON.stringify({
                            filename,
                            rating: Number(document.getElementById('media-rating').value),
                            preferred_style: document.getElementById('media-style').value.trim(),
                            correction: document.getElementById('media-correction').value.trim(),
                            notes: document.getElementById('media-notes').value.trim()
                        })
                    });
                    const result = await readApiJson(response);
                    status.textContent = response.ok ? '✅ Aprendizaje guardado. Infinity usará estas preferencias como contexto.' : '❌ ' + (result.detail || 'No se pudo guardar.');
                    if (response.ok) renderHubTab('media');
                };
            } else if (tab === 'mcp') {
                const mcp = await readApiJson(await fetch('/mcp/status'));
                const rows = Object.entries(mcp.services || {}).map(([k, v]) => `
                    <div class="hub-card hub-row" style="justify-content:space-between;">
                        <span><b>${escHtml(v.label)}</b> (:${v.port}) — <span class="${v.status === 'online' ? 'hub-badge-ok' : 'hub-badge-off'}">${v.status}</span></span>
                        <span class="hub-row">
                            <button class="btn-gold mcp-act" data-act="start" data-agent="${k}">▶ Iniciar</button>
                            <button class="btn-silver mcp-act" data-act="stop" data-agent="${k}">■ Detener</button>
                        </span>
                    </div>
                `).join('');
                hubContent.innerHTML = rows;
                hubContent.querySelectorAll('.mcp-act').forEach(btn => {
                    btn.onclick = async () => {
                        btn.disabled = true;
                        await fetch('/mcp/action', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ action: btn.dataset.act, agent: btn.dataset.agent }) });
                        renderHubTab('mcp');
                    };
                });
            } else if (tab === 'obs') {
                const obs = await readApiJson(await fetch('/observability'));
                const events = (obs.recent_events || []).slice(0, 8).map(e => `• [${e.ts}] <b>${escHtml(e.kind)}</b> (${escHtml(e.model || '-')}, ${e.latency_ms ?? '-'}ms): ${escHtml(e.detail)}`).join('<br>');
                hubContent.innerHTML = `
                    <div class="hub-card">
                        <b>Modelo LLM activo:</b> ${escHtml(obs.loaded_model || 'ninguno aún')}<br>
                        <b>Modelo Embeddings:</b> ${escHtml(obs.embedding_model || 'fallback')}<br>
                        <b>Peticiones:</b> ${obs.metrics.total_requests} (Chat: ${obs.metrics.chat_requests}, RAG/Emb: ${obs.metrics.rag_queries}, Media: ${obs.metrics.media_requests}, Errores: ${obs.metrics.errors})<br>
                        <b>Vectores:</b> ${obs.vector_store.count} · <b>Memoria:</b> ${obs.memory_count}
                    </div>
                    <div class="hub-card">${events || 'Sin eventos aún.'}</div>
                `;
            } else if (tab === 'auto') {
                const data = await readApiJson(await fetch('/automation/tasks'));
                hubContent.innerHTML = (data.tasks || []).map(t => `
                    <div class="hub-card hub-row" style="justify-content:space-between;">
                        <div>
                            <b>${escHtml(t.name)}</b><br>
                            <span style="color:var(--text-dim);font-size:.78rem;">${escHtml(t.description)} · Última: ${t.last_run || 'nunca'} (${t.last_status})</span>
                        </div>
                        <button class="btn-gold auto-run" data-id="${t.id}">▶ Ejecutar</button>
                    </div>
                `).join('');
                hubContent.querySelectorAll('.auto-run').forEach(btn => {
                    btn.onclick = async () => {
                        btn.disabled = true; btn.textContent = '⏳...';
                        const approved = btn.dataset.id !== 'cleanup_outputs' || window.confirm('Esta tarea elimina archivos multimedia con más de 24 horas. ¿Confirmas la limpieza?');
                        if (!approved) { btn.disabled = false; btn.textContent = '▶ Ejecutar'; return; }
                        const res = await readApiJson(await fetch('/automation/run', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ task_id: btn.dataset.id, confirm: approved }) }));
                        addMessage(`⚡ Automatización **${btn.dataset.id}** ejecutada:\n\`\`\`json\n${JSON.stringify(res.result, null, 2)}\n\`\`\``, 'bot');
                        renderHubTab('auto');
                    };
                });
            }
        } catch (err) {
            hubContent.innerHTML = `<div class="hub-card">❌ Error cargando panel: ${escHtml(err.message)}</div>`;
        }
    };

    if (hubToggle && hubPanel && closeHub) {
        hubToggle.addEventListener('click', () => {
            hubPanel.classList.toggle('hidden');
            if (!hubPanel.classList.contains('hidden')) renderHubTab(activeHubTab);
            if (window.innerWidth <= 768) sidebar.classList.add('collapsed');
        });
        closeHub.addEventListener('click', () => hubPanel.classList.add('hidden'));
        document.querySelectorAll('.hub-tab').forEach(btn => {
            btn.addEventListener('click', () => renderHubTab(btn.dataset.tab));
        });
    }

    // ── Autoevaluación de capacidades ─────────────────────
    const selfReviewBtn = document.getElementById('self-review-btn');
    const selfReviewStatus = document.getElementById('self-review-status');
    selfReviewBtn?.addEventListener('click', async () => {
        selfReviewBtn.disabled = true;
        if (selfReviewStatus) selfReviewStatus.textContent = 'Analizando capacidades y conexiones…';
        try {
            const response = await fetch('/self-improvement/gaps', { signal: AbortSignal.timeout(15000) });
            const data = await response.json();
            if (!response.ok) throw new Error(data.detail || 'No se pudo analizar Infinity');
            const gaps = data.recommendations || [];
            const lines = gaps.length
                ? gaps.map(item => '- **' + item.name + '** (' + item.status + ', módulo ' + item.module + '): ' + item.suggestion).join('\n')
                : '- No se detectaron carencias en el inventario actual.';
            addMessage(
                '### Autoevaluación de Infinity\n' +
                'Capacidades disponibles: **' + data.capabilities_available + '/' + data.capabilities_total + '**.\n\n' +
                '#### Mejoras sugeridas\n' + lines +
                '\n\nEstas son recomendaciones basadas en el estado detectado. No se instaló ni modificó nada.',
                'bot'
            );
            if (selfReviewStatus) selfReviewStatus.textContent = gaps.length + ' recomendaciones detectadas. Revisa el chat.';
        } catch (error) {
            if (selfReviewStatus) selfReviewStatus.textContent = 'Error: ' + error.message;
        } finally {
            selfReviewBtn.disabled = false;
        }
    });

    // ── Init greeting ─────────────────────────────────────
    // Only show welcome screen (chips), no bot bubble needed
    // The welcome screen already shows in HTML
});
