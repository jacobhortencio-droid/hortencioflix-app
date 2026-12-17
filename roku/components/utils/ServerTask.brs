' Servidor HTTP mínimo (só rede local) com uma página para colar chaves, add-ons,
' listas IPTV, Trakt/TMDB e para fazer cópia de segurança / restauro das definições.

sub init_x()
    m.top.functionName = "executeTask"
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("ServerTask.init", e)
    end try
end sub

sub run_x()
    port = CreateObject("roMessagePort")
    addr = CreateObject("roSocketAddress")
    addr.setPort(m.top.port)
    srv = CreateObject("roStreamSocket")
    srv.setMessagePort(port)
    srv.setAddress(addr)
    srv.notifyReadable(true)
    srv.listen(4)
    if not srv.eOK()
        m.top.status = "error"
        return
    end if
    m.top.status = "running"
    conns = {}
    while not m.top.cancel
        msg = wait(1000, port)
        if type(msg) = "roSocketEvent"
            sid = msg.getSocketID()
            if sid = srv.getID()
                if srv.isReadable()
                    c = srv.accept()
                    if c <> invalid
                        if conns.Count() >= 8
                            c.close()
                        else
                            c.setMessagePort(port)
                            c.notifyReadable(true)
                            conns[c.getID().ToStr()] = { s: c, buf: "", at: nowEpoch() }
                        end if
                    end if
                end if
            else
                k = sid.ToStr()
                if conns.DoesExist(k)
                    e = conns[k]
                    c = e.s
                    if c.isReadable()
                        got = c.receiveStr(65536)
                        if got = "" or not c.eOK()
                            c.close()
                            conns.Delete(k)
                        else
                            e.buf = e.buf + got
                            ' pedidos enormes (ou maliciosos) não podem esgotar a memória da Roku
                            if Len(e.buf) > 2000000
                                c.close()
                                conns.Delete(k)
                            else if requestComplete(e.buf)
                                resp = handleRequest(e.buf)
                                sendAll(c, resp)
                                c.close()
                                conns.Delete(k)
                            end if
                        end if
                    end if
                end if
            end if
        end if
        expired = []
        now = nowEpoch()
        for each k in conns
            if now - conns[k].at > 20 then expired.Push(k)
        end for
        for each k in expired
            conns[k].s.close()
            conns.Delete(k)
        end for
    end while
    for each k in conns
        conns[k].s.close()
    end for
    srv.close()
end sub
sub executeTask()
    try
        run_x()
    catch e
        reportCrash("ServerTask.run", e)
    end try
end sub

sub sendAll(c as object, data as string)
    ' envia em blocos (a página tem alguns KB)
    total = Len(data)
    i = 1
    while i <= total
        part = Mid(data, i, 4096)
        c.sendStr(part)
        i = i + 4096
    end while
end sub

function requestComplete(buf as string) as boolean
    he = Instr(1, buf, Chr(13) + Chr(10) + Chr(13) + Chr(10))
    if he = 0 then return false
    headers = LCase(Left(buf, he))
    p = Instr(1, headers, "content-length:")
    if p = 0 then return true
    q = Instr(p, headers, Chr(13))
    n = Int(Val(Mid(headers, p + 15, q - p - 15)))
    return Len(buf) - (he + 3) >= n
end function

function urlDecode(s as string) as string
    t = s.Replace("+", " ")
    if Instr(1, t, "%") = 0 then return t
    return CreateObject("roUrlTransfer").Unescape(t)
end function

function parseQuery(q as string) as object
    out = {}
    for each pair in q.Split("&")
        p = Instr(1, pair, "=")
        if p > 1
            out[urlDecode(Left(pair, p - 1))] = urlDecode(Mid(pair, p + 1))
        end if
    end for
    return out
end function

function htmlEsc(s as string) as string
    return s.Replace("&", "&amp;").Replace("<", "&lt;").Replace(">", "&gt;").Replace(Chr(34), "&quot;")
end function

function httpResponse(code as string, ctype as string, body as string, extra as string) as string
    crlf = Chr(13) + Chr(10)
    ' Len conta caracteres; o corpo pode ter acentos (UTF-8), por isso não enviamos Content-Length
    return "HTTP/1.1 " + code + crlf + "Content-Type: " + ctype + crlf + "Cache-Control: no-store" + crlf + "X-Content-Type-Options: nosniff" + crlf + "Referrer-Policy: no-referrer" + crlf + extra + "Connection: close" + crlf + crlf + body
end function

function handleRequest(buf as string) as string
    lineEnd = Instr(1, buf, Chr(13))
    first = Left(buf, lineEnd - 1)
    parts = first.Split(" ")
    if parts.Count() < 2 then return httpResponse("400 Bad Request", "text/plain", "pedido inválido", "")
    method = parts[0]
    target = parts[1]
    path = target
    query = ""
    qp = Instr(1, target, "?")
    if qp > 0
        path = Left(target, qp - 1)
        query = Mid(target, qp + 1)
    end if
    if path = "/sync.json" or path = "/sync" then return handleSync(method, path, query, buf)
    if m.top.syncOnly then return httpResponse("404 Not Found", "text/plain", "", "")
    if path = "/" and method = "GET" then return webResponse("200 OK", "")
    if path = "/backup-file.js" and method = "GET" then return httpResponse("200 OK", "application/javascript; charset=utf-8", backupFileScript(), "")
    if path <> "/save" and path <> "/restore" and path <> "/backup.json" then return httpResponse("404 Not Found", "text/plain", "", "")
    if method <> "POST" then return httpResponse("405 Method Not Allowed", "text/plain", "", "Allow: POST" + Chr(13) + Chr(10))
    now = nowEpoch()
    if m.webLockUntil <> invalid and now < m.webLockUntil then return webResponse("429 Too Many Requests", "Aguarda um minuto antes de repetir o código.")
    he = Instr(1, buf, Chr(13) + Chr(10) + Chr(13) + Chr(10))
    form = parseQuery(Mid(buf, he + 4))
    if m.top.webCode = "" or form.code <> m.top.webCode
        if m.webFailures = invalid then m.webFailures = 0
        m.webFailures = m.webFailures + 1
        if m.webFailures >= 5
            m.webLockUntil = now + 60
            m.webFailures = 0
        end if
        return webResponse("403 Forbidden", "Confirma o código de seis dígitos que está na TV.")
    end if
    m.webFailures = 0
    if path = "/backup.json"
        return httpResponse("200 OK", "application/json; charset=utf-8", exportSettings(), "Content-Disposition: attachment; filename=hortencioflix-roku-backup.json" + Chr(13) + Chr(10))
    end if
    if path = "/save" then return webResponse("200 OK", applyForm(form))
    result = importSettings(strOr(form.data))
    if result <> ""
        return webResponse("400 Bad Request", result)
    end if
    m.top.changed = "restore"
    return webResponse("200 OK", "Definições restauradas. Reinicia a app na TV para aplicar tudo.")
end function

function webResponse(code as string, message as string) as string
    crlf = Chr(13) + Chr(10)
    headers = "Content-Security-Policy: default-src 'none'; script-src 'self'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'" + crlf
    headers = headers + "Referrer-Policy: no-referrer" + crlf
    return httpResponse(code, "text/html; charset=utf-8", page(message), headers)
end function

function applyForm(f as object) as string
    field = sv(f.f)
    if field = "torbox"
        cfgWrite("torboxKey", sv(f.v))
        m.top.changed = "torbox"
        return "Chave TorBox guardada."
    else if field = "addon"
        u = normalizeAddonUrl(sv(f.v))
        if LCase(Left(u, 4)) <> "http" then return "O endereço do add-on deve começar por https:// ou stremio://"
        list = getUserAddons()
        found = false
        for each a in list
            if a = u then found = true
        end for
        if not found
            list.Push(u)
            setUserAddons(list)
        end if
        m.top.changed = "addon"
        return "Add-on guardado."
    else if field = "m3u"
        u = sv(f.v)
        if LCase(Left(u, 4)) <> "http" then return "O URL da lista deve começar por http:// ou https://"
        name = sv(f.n)
        if name = "" then name = "Lista do telemóvel"
        lists = cfgJsonArray("iptvLists")
        lists.Push({ n: name, u: u, e: sv(f.epg) })
        cfgWrite("iptvLists", FormatJson(lists))
        m.top.changed = "iptv"
        return "Lista IPTV adicionada: " + name
    else if field = "xtream"
        srvUrl = sv(f.s)
        if srvUrl = "" or sv(f.u) = "" then return "Preenche o servidor, utilizador e palavra-passe."
        if LCase(Left(srvUrl, 4)) <> "http" then srvUrl = "http://" + srvUrl
        while Right(srvUrl, 1) = "/"
            srvUrl = Left(srvUrl, Len(srvUrl) - 1)
        end while
        esc = CreateObject("roUrlTransfer")
        u = srvUrl + "/get.php?username=" + esc.Escape(sv(f.u)) + "&password=" + esc.Escape(sv(f.p)) + "&type=m3u_plus&output=m3u8"
        lists = cfgJsonArray("iptvLists")
        lists.Push({ n: "Xtream · " + sv(f.u), u: u, e: "" })
        cfgWrite("iptvLists", FormatJson(lists))
        m.top.changed = "iptv"
        return "Conta Xtream adicionada."
    else if field = "tmdb"
        cfgWrite("tmdbKey", sv(f.v))
        m.top.changed = "tmdb"
        return "Chave TMDB guardada."
    else if field = "trakt"
        cfgWrite("traktId", sv(f.id))
        cfgWrite("traktSecret", sv(f.secret))
        m.top.changed = "trakt"
        return "Dados da app Trakt guardados. Agora, na TV, vai a Definições → Ligar Trakt."
    else if field = "update"
        cfgWrite("updateUrl", sv(f.v))
        return "Endereço de atualizações guardado."
    end if
    return ""
end function

function sv(v as dynamic) as string
    if v = invalid then return ""
    return strOr(v).Trim()
end function

function page(msg as string) as string
    css = ":root{color-scheme:dark;--night:#0b1019;--surface:#131d2b;--raised:#1d2a3a;--text:#f5f2ed;--muted:#b8c5d3;--amber:#ffc16b;--coral:#df5356;--edge:#43566a}"
    css = css + "*{box-sizing:border-box}html{scroll-padding-top:16px}body{font:16px system-ui,-apple-system,Segoe UI,sans-serif;background:var(--night);color:var(--text);margin:0}header,main,footer{max-width:1120px;margin:auto;padding:20px clamp(16px,5vw,44px)}"
    css = css + "header{padding-top:32px;border-top:3px solid var(--amber);background:radial-gradient(ellipse at 90% 0%,#30465d 0%,transparent 54%),linear-gradient(135deg,var(--surface),var(--night));border-radius:0 0 22px 22px}"
    css = css + ".brand{display:flex;align-items:center;gap:10px;font-size:21px;font-weight:800;letter-spacing:-.04em;margin:0;color:var(--text)}.mark{display:grid;place-items:center;width:38px;height:38px;border-radius:12px;background:linear-gradient(150deg,var(--coral),var(--amber));color:var(--night);font-weight:900;flex-shrink:0}.brand strong{color:var(--amber)}.kicker{font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:var(--amber);font-weight:700;margin:28px 0 8px}"
    css = css + "h1{font-size:clamp(28px,6vw,42px);line-height:1.12;letter-spacing:-.035em;margin:0 0 12px}h2{font-size:clamp(21px,4vw,26px);margin:0 0 6px;letter-spacing:-.025em}h3{font-size:18px;margin:0 0 12px}p{color:var(--muted);line-height:1.6;margin:8px 0 14px}nav{display:flex;flex-wrap:wrap;gap:8px;margin:20px 0 0}nav a{display:inline-flex;align-items:center;min-height:44px;border:1px solid var(--edge);border-radius:11px;padding:9px 14px;color:var(--text);text-decoration:none;background:var(--surface)}nav a:hover{border-color:var(--amber)}"
    css = css + "section{margin:0 0 34px;scroll-margin-top:16px}.section-head{margin-bottom:14px}.eyebrow{display:block;font-size:12px;color:var(--amber);font-weight:700;letter-spacing:.11em;margin-bottom:6px}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,320px),1fr));gap:14px;align-items:start}.card{min-width:0;background:var(--surface);border:1px solid var(--edge);border-radius:16px;padding:20px;margin:0}.danger{border-color:var(--coral)}"
    css = css + "input,textarea,button{width:100%;min-height:48px;font:inherit;margin:7px 0;border-radius:10px;padding:11px 12px}input,textarea{border:1px solid #66798d;background:var(--night);color:var(--text)}input::placeholder,textarea::placeholder{color:#a9b6c4}textarea{resize:vertical}label{display:block;margin-top:12px;font-size:14px;font-weight:600}button{background:linear-gradient(105deg,var(--amber),#ff9650);color:var(--night);border:0;font-weight:800;cursor:pointer}button:hover{filter:brightness(1.06)}button.secondary{background:var(--raised);border:1px solid var(--edge);color:var(--text)}button.restore{background:var(--coral);color:var(--night)}a:focus-visible,button:focus-visible,input:focus-visible,textarea:focus-visible{outline:3px solid var(--amber);outline-offset:3px}.msg,.network-note{background:var(--raised);border-left:4px solid var(--amber);border-radius:10px;padding:14px;line-height:1.5;margin:0 0 20px;overflow-wrap:anywhere}.network-note{font-size:14px;color:var(--muted)}.skip{position:absolute;top:0;left:-9999px}.skip:focus{left:16px;z-index:2;background:var(--night);color:var(--amber);padding:12px}footer{border-top:1px solid var(--edge);color:var(--muted);font-size:13px}@media(max-width:480px){.card{padding:16px}nav a{flex:1 1 auto;justify-content:center}}@media(prefers-reduced-motion:reduce){*{scroll-behavior:auto;transition:none;animation:none}}"
    h = "<!doctype html><html lang=pt><head><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><title>Hortêncioflix · Configuração Roku</title><style>" + css + "</style></head><body>"
    h = h + "<a class=skip href=#main>Ir para a configuração</a><header><div class=brand><span class=mark aria-hidden=true>H</span><span>Hortêncio<strong>flix</strong></span></div><p class=kicker>Centro de configuração · Roku</p><h1>A tua televisão, à tua maneira.</h1><p>Adiciona as tuas fontes e serviços autorizados. Usa o código de seis dígitos apresentado na televisão em cada operação.</p><nav aria-label='Secções da configuração'><a href=#sources>Fontes</a><a href=#services>Serviços</a><a href=#maintenance>Atualizações</a><a href=#backup>Cópia e restauro</a></nav></header><main id=main>"
    if msg <> "" then h = h + "<div role=status class=msg>" + htmlEsc(msg) + "</div>"
    h = h + "<div class=network-note><strong>Rede local.</strong> Esta página utiliza HTTP na rede local, não HTTPS. Usa apenas uma rede privada de confiança. A sessão termina quando fechas o ecrã de configuração na Roku.</div>"
    h = h + "<section id=sources><div class=section-head><span class=eyebrow>01 · Catálogo</span><h2>Fontes de conteúdo</h2><p>Adiciona listas e add-ons a que tens acesso autorizado.</p></div><div class=grid>"
    h = h + formBlock("Lista IPTV (M3U)", "m3u", "<label>Nome<input name=n autocomplete=off></label><label>Endereço M3U<input name=v type=url required autocomplete=off spellcheck=false></label><label>Guia XMLTV sem .gz (opcional)<input name=epg type=url autocomplete=off spellcheck=false></label>")
    h = h + formBlock("Conta Xtream Codes", "xtream", "<label>Servidor<input name=s placeholder='http://exemplo.com:8080' required autocomplete=off spellcheck=false></label><label>Utilizador<input name=u required autocomplete=off></label><label>Palavra-passe<input name=p type=password required autocomplete=off></label>")
    h = h + formBlock("Add-on Stremio", "addon", "<label>Endereço do manifesto<input name=v placeholder='https://…/manifest.json ou stremio://…' required autocomplete=off spellcheck=false></label>")
    h = h + "</div></section><section id=services><div class=section-head><span class=eyebrow>02 · Integrações</span><h2>Serviços</h2><p>Configura as credenciais das tuas contas. Os valores guardados não são apresentados nesta página.</p></div><div class=grid>"
    h = h + formBlock("Chave TorBox", "torbox", "<label>Chave API<input name=v type=password autocomplete=off></label>")
    h = h + formBlock("Chave TMDB", "tmdb", "<label>Chave API v3<input name=v type=password autocomplete=off></label>")
    h = h + formBlock("App Trakt", "trakt", "<label>Client ID<input name=id autocomplete=off spellcheck=false></label><label>Client Secret<input name=secret type=password autocomplete=off></label><p>Cria em trakt.tv/oauth/applications (Redirect URI: urn:ietf:wg:oauth:2.0:oob).</p>")
    h = h + "</div></section><section id=maintenance><div class=section-head><span class=eyebrow>03 · Manutenção</span><h2>Atualizações</h2><p>Configuração opcional do endereço de versão.</p></div><div class=grid>"
    h = h + formBlock("Endereço de atualizações", "update", "<label>Endereço do JSON com versão e notas<input name=v type=url autocomplete=off spellcheck=false></label>")
    h = h + "</div></section><section id=backup><div class=section-head><span class=eyebrow>04 · Proteção dos dados</span><h2>Cópia de segurança Roku</h2><p>Exporta antes de restaurar. A cópia pode incluir credenciais: guarda-a num local seguro.</p></div><div class=grid>"
    h = h + "<form class=card method=post action=/backup.json><h3>Exportar configuração</h3><p>Descarrega uma cópia JSON das definições.</p>" + webCodeInput() + "<button class=secondary type=submit>Descarregar cópia</button></form>"
    h = h + "<form class='card danger' id=restore-backup method=post action=/restore><h3>Restaurar configuração</h3><p>O restauro substitui definições. Confirma que tens uma cópia atual.</p><label>Abre um ficheiro JSON da Roku<input id=backup-file type=file accept='.json,application/json'></label><p id=backup-file-status role=status></p><label>Conteúdo da cópia<textarea id=backup-data name=data rows=5 required spellcheck=false></textarea></label><label><input class=confirm-restore type=checkbox required style='width:auto;min-height:0;margin-right:8px'>Confirmo que quero restaurar estas definições</label>" + webCodeInput() + "<button class=restore type=submit>Restaurar na Roku</button></form>"
    h = h + "</div></section></main><footer>Hortêncioflix · Configuração local. Fecha o ecrã na TV quando terminares.</footer><script src='/backup-file.js' defer></script></body></html>"
    return h
end function

function backupFileScript() as string
    js = "const file=document.getElementById('backup-file'),data=document.getElementById('backup-data'),status=document.getElementById('backup-file-status');"
    js = js + "file.addEventListener('change',async()=>{const selected=file.files[0];data.value='';status.textContent='';"
    js = js + "if(!selected)return;if(selected.size>262144){status.textContent='O ficheiro é demasiado grande.';return;}"
    js = js + "try{const text=await selected.text();if(file.files[0]!==selected)return;data.value=text;status.textContent='Ficheiro pronto para restaurar.';}"
    return js + "catch{if(file.files[0]===selected)status.textContent='Não foi possível ler o ficheiro. Podes colar o conteúdo.';}});"
end function

function formBlock(title as string, field as string, inputs as string) as string
    return "<form class=card method=post action=/save><h3>" + title + "</h3><input type=hidden name=f value=" + field + ">" + inputs + webCodeInput() + "<button type=submit>Guardar</button></form>"
end function

function webCodeInput() as string
    return "<label>Código da TV<input name=code type=password inputmode=numeric autocomplete=off required minlength=6 maxlength=6 pattern='[0-9]{6}' spellcheck=false></label>"
end function

' ---------- Sincronização com a app Android (progresso, vistos, listas e favoritos IPTV) ----------

function handleSync(method as string, path as string, query as string, buf as string) as string
    q = parseQuery(query)
    code = cfgRead("syncCode", "")
    ' proteção contra adivinhar o código na rede: 5 tentativas erradas bloqueiam 10 minutos
    now = CreateObject("roDateTime").AsSeconds()
    if m.syncLockUntil <> invalid and now < m.syncLockUntil then return httpResponse("429 Too Many Requests", "application/json", "{" + Chr(34) + "ok" + Chr(34) + ":false}", "")
    if code = "" or q.k = invalid or q.k <> code
        if m.syncBad = invalid then m.syncBad = 0
        m.syncBad = m.syncBad + 1
        if m.syncBad >= 5
            m.syncBad = 0
            m.syncLockUntil = now + 600
        end if
        return httpResponse("403 Forbidden", "application/json", "{" + Chr(34) + "ok" + Chr(34) + ":false}", "")
    end if
    m.syncBad = 0
    if currentProfileId() <> "main" or isKidProfile() then return syncConflict()
    if path = "/sync.json"
        if method <> "GET" then return httpResponse("405 Method Not Allowed", "application/json", "", "Allow: GET" + Chr(13) + Chr(10))
        lists = getIptvLists()
        before = syncState()
        d = { ok: true, v: 1, app: "hortencioflix-roku", version: appVersion(), progress: getProgress(), watched: cfgJsonArray("watched"), done: cfgJsonArray("doneRecent"), iptvLists: getIptvLists(), iptvFav: getFavs(), addons: getUserAddons() }
        if q.v = "2"
            if before <> syncState() or currentProfileId() <> "main" then return syncConflict()
            m.syncRevision = now.ToStr() + "-" + Rnd(1000000000).ToStr()
            m.syncRevisionUntil = now + 60
            m.syncState = before
            d.v = 2
            d.profile = "main"
            d.revision = m.syncRevision
            if rokuVodDigest("hf-xtream-history-v1") <> ""
                d.xtreamHistoryV = 1
                d.xtreamHistory = rokuXtreamHistoryMerge(rokuXtreamHistoryRows(), [], rokuXtreamHistoryAccounts(lists))
            end if
        end if
        return httpResponse("200 OK", "application/json; charset=utf-8", FormatJson(d), "")
    end if
    if method <> "POST" then return httpResponse("405 Method Not Allowed", "text/plain", "", "")
    he = Instr(1, buf, Chr(13) + Chr(10) + Chr(13) + Chr(10))
    d = ParseJson(Mid(buf, he + 4))
    if type(d) <> "roAssociativeArray" then return httpResponse("400 Bad Request", "application/json", "{" + Chr(34) + "ok" + Chr(34) + ":false}", "")
    ' Legacy writes must not bypass the revision contract.
    if not syncWriteVersion(q.v, d.v) then return syncConflict()
    if not syncRevisionMatches(strOr(m.syncRevision), m.syncRevisionUntil, strOr(m.syncState), d.revision, now, syncState()) then return syncConflict()
    for each key in ["progress", "watched", "iptvLists", "iptvFav", "addons"]
        if type(d[key]) <> "roArray" then return httpResponse("400 Bad Request", "application/json", FormatJson({ ok: false }), "")
    end for
    if currentProfileId() <> "main" or isKidProfile() then return syncConflict()
    ' Optional extension; old v2 clients continue without touching the direct journal.
    shared = invalid
    if d.xtreamHistoryV <> invalid or d.xtreamHistory <> invalid
        if not isNum(d.xtreamHistoryV) or d.xtreamHistoryV <> 1 then return httpResponse("400 Bad Request", "application/json", FormatJson({ ok: false }), "")
        allowed = rokuXtreamHistoryAccounts(getIptvLists())
        finalAccounts = rokuXtreamHistoryAccounts(d.iptvLists)
        for each key in allowed.Keys()
            if not finalAccounts.DoesExist(key) then allowed.Delete(key)
        end for
        if not syncXtreamHistoryValid(d.xtreamHistory, allowed, now) then return httpResponse("400 Bad Request", "application/json", FormatJson({ ok: false }), "")
        shared = rokuXtreamHistoryMerge(rokuXtreamHistoryRows(), d.xtreamHistory)
    end if
    if currentProfileId() <> "main" or isKidProfile() or not syncRevisionMatches(strOr(m.syncRevision), m.syncRevisionUntil, strOr(m.syncState), d.revision, now, syncState()) then return syncConflict()
    revision = m.syncRevision
    m.syncRevision = ""
    m.syncState = ""
    if d.progress <> invalid and type(d.progress) = "roArray" then cfgWrite("progress", FormatJson(firstN(d.progress, 12)))
    if d.watched <> invalid and type(d.watched) = "roArray" then cfgWrite("watched", FormatJson(firstN(d.watched, 25)))
    if d.iptvLists <> invalid and type(d.iptvLists) = "roArray" then cfgWrite("iptvLists", FormatJson(firstN(d.iptvLists, 15)))
    if d.iptvFav <> invalid and type(d.iptvFav) = "roArray" then cfgWrite("iptvFav", FormatJson(firstN(d.iptvFav, 20)))
    ' preferências de reprodução vindas do telemóvel (só valores curtos e conhecidos)
    if d.prefs <> invalid and type(d.prefs) = "roAssociativeArray"
        subtitleLang = strOr(d.prefs.subLang)
        if subtitleLang = "por" or subtitleLang = "pt-pt" or subtitleLang = "pt-br" or subtitleLang = "eng" or subtitleLang = "spa" or subtitleLang = "fre" or subtitleLang = "off" then cfgWrite("subLang", subtitleLang)
        for each k in ["dubPref", "rangePref"]
            v = d.prefs[k]
            if v <> invalid and (type(v) = "roString" or type(v) = "String") and Len(v) <= 12 then cfgWrite(k, v)
        end for
        cu = d.prefs.curatorUrl
        if cu <> invalid and (type(cu) = "roString" or type(cu) = "String")
            if cu = ""
                cfgDelete("curatorUrl")
            else if Left(LCase(cu), 8) = "https://" and Len(cu) <= 150
                cfgWrite("curatorUrl", cu)
            end if
        end if
        tk = d.prefs.tmdbKey
        if tk <> invalid and (type(tk) = "roString" or type(tk) = "String") and tk <> "" and Len(tk) <= 64 then cfgWrite("tmdbKey", tk)
        cs = d.prefs.cloudSyncId
        if cs <> invalid and (type(cs) = "roString" or type(cs) = "String") and Len(cs) <= 64
            if cs = "" then cfgDelete("cloudSyncId") else cfgWrite("cloudSyncId", cs)
        end if
        co = d.prefs.curatorOn
        if co <> invalid and (co = "0" or co = "1") then cfgWrite("curatorOn", co)
        ' identificação (User-Agent) que cada servidor IPTV aceitou no telemóvel
        iu = d.prefs.iptvUa
        if iu <> invalid and type(iu) = "roArray"
            sec = CreateObject("roRegistrySection", "streambox")
            n = 0
            for each e in iu
                if e <> invalid and type(e) = "roAssociativeArray" and n < 8
                    h = sv(e.h)
                    ua = sv(e.ua)
                    if h <> "" and Len(h) <= 80 and ua <> "" and Len(ua) <= 140
                        sec.Write("iptvUa_" + LCase(h), ua)
                        n = n + 1
                    end if
                end if
            end for
            if n > 0 then sec.Flush()
        end if
    end if
    if d.addons <> invalid and type(d.addons) = "roArray"
        ' a Roku só tem ~16 KB de registo: links de add-on muito compridos ficam de fora
        keep = []
        total = 0
        for each a in d.addons
            if isStrVal(a) and Left(LCase(a), 4) = "http" and Len(a) <= 700 and total + Len(a) <= 5000
                keep.Push(normalizeAddonUrl(a))
                total = total + Len(a)
            end if
        end for
        if keep.Count() > 0 or d.addons.Count() = 0 then setUserAddons(keep)
    end if
    response = { ok: true, v: 2, revision: revision }
    if shared <> invalid
        merged = shared
        if not rokuXtreamHistoryPersist(merged) then return httpResponse("507 Insufficient Storage", "application/json", FormatJson({ ok: false }), "")
        rokuXtreamPruneLegacy(merged, getIptvLists())
        if cfgRead("xtreamHistory", "") <> FormatJson(merged) then return httpResponse("507 Insufficient Storage", "application/json", FormatJson({ ok: false }), "")
        response.xtreamHistoryV = 1
    end if
    m.top.changed = "sync"
    return httpResponse("200 OK", "application/json", FormatJson(response), "")
end function

function firstN(arr as object, n as integer) as object
    out = []
    for each x in arr
        if out.Count() >= n then exit for
        out.Push(x)
    end for
    return out
end function


' Short-lived compare-and-swap lease, independent of pairing authentication.
function syncState() as string
    values = []
    for each key in ["profile", "syncCode", "progress", "vodProgress", "xtreamHistory", "watched", "doneRecent", "iptvLists", "iptvFav", "addons", "subLang", "dubPref", "rangePref", "curatorUrl", "curatorOn", "tmdbKey", "cloudSyncId"]
        values.Push(cfgRead(key, ""))
    end for
    return FormatJson(values)
end function

function syncWriteVersion(queryVersion as dynamic, bodyVersion as dynamic) as boolean
    if not isStrVal(queryVersion) or not isNum(bodyVersion) then return false
    return queryVersion = "2" and bodyVersion = 2
end function

function syncRevisionMatches(expected as string, expires as dynamic, previous as string, received as dynamic, now as dynamic, current as string) as boolean
    if expected = "" or previous = "" or not isNum(expires) or not isNum(now) then return false
    if now >= expires or not isStrVal(received) then return false
    return received = expected and previous = current
end function

function syncConflict() as string
    return httpResponse("409 Conflict", "application/json", FormatJson({ ok: false }), "")
end function

function syncXtreamHistoryValid(rows as dynamic, allowed as object, now = 0 as integer) as boolean
    if type(rows) <> "roArray" then return false
    if rows.Count() > 12 then return false
    seen = {}
    for each raw in rows
        row = rokuXtreamHistoryClean(raw)
        if row = invalid then return false
        if not allowed.DoesExist(row.c) then return false
        if now > 0 and row.a > now + 300 then return false
        key = rokuXtreamHistoryGroup(row)
        if seen.DoesExist(key) then return false
        seen[key] = true
    end for
    return true
end function
