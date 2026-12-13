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
    css = ":root{color-scheme:dark}*{box-sizing:border-box}body{font:16px system-ui,-apple-system,Segoe UI,sans-serif;background:#120f17;color:#f7edf4;margin:0}header,main{max-width:700px;margin:auto;padding:20px clamp(16px,5vw,44px)}header{padding-top:32px;background:linear-gradient(125deg,#34202e,#16121d);border-top:4px solid #ffc55a}h1{font-size:clamp(27px,6vw,40px);line-height:1.15;margin:8px 0}h2{font-size:20px;margin:22px 0 10px}p{color:#d6c5d4;line-height:1.55}header p:first-child{color:#ffc55a}form{background:#221a29;border:1px solid #4f3d52;border-radius:14px;padding:16px;margin-bottom:14px}input,textarea,button{width:100%;min-height:44px;font:inherit;margin:7px 0;border-radius:8px;padding:10px 12px}input,textarea{border:1px solid #736177;background:#17121b;color:#fff}textarea{resize:vertical}label{display:block;margin-top:10px}button{background:#ffc55a;color:#221824;border:0;font-weight:700}header a{display:inline-flex;min-height:44px;align-items:center;color:#ffc55a}a:focus-visible,button:focus-visible,input:focus-visible,textarea:focus-visible{outline:3px solid #fff;outline-offset:2px}.msg{background:#3c2939;border-left:4px solid #ffc55a;padding:14px;line-height:1.5}"
    h = "<!doctype html><html lang=" + Chr(34) + "pt" + Chr(34) + "><head><meta charset=" + Chr(34) + "utf-8" + Chr(34) + "><meta name=" + Chr(34) + "viewport" + Chr(34) + " content=" + Chr(34) + "width=device-width,initial-scale=1" + Chr(34) + "><title>Hortêncioflix</title><style>" + css + "</style></head><body>"
    h = h + "<header><p>Hortêncioflix &middot; Roku</p><h1>Configurar a televisão</h1><p>Usa o código que está na TV. A sessão termina quando fechas esse ecrã.</p><a href=#restore-backup>Restaurar uma cópia</a></header><main>"
    if msg <> "" then h = h + "<div role=status class=msg>" + htmlEsc(msg) + "</div>"
    h = h + formBlock("Chave TorBox", "torbox", "<label>Chave API<input name=v type=password autocomplete=off></label>")
    h = h + formBlock("Adicionar add-on Stremio", "addon", "<label>Endereço do manifesto<input name=v placeholder='https://…/manifest.json ou stremio://…'></label>")
    h = h + formBlock("Adicionar lista IPTV (M3U)", "m3u", "<label>Nome<input name=n></label><label>Endereço M3U<input name=v type=url></label><label>Guia XMLTV sem .gz (opcional)<input name=epg type=url></label>")
    h = h + formBlock("Adicionar conta Xtream Codes", "xtream", "<label>Servidor<input name=s placeholder='http://exemplo.com:8080'></label><label>Utilizador<input name=u></label><label>Palavra-passe<input name=p type=password></label>")
    h = h + formBlock("Chave TMDB", "tmdb", "<label>Chave API v3<input name=v type=password autocomplete=off></label>")
    h = h + formBlock("App Trakt", "trakt", "<label>Client ID<input name=id></label><label>Client Secret<input name=secret type=password></label><p>Cria em trakt.tv/oauth/applications (Redirect URI: urn:ietf:wg:oauth:2.0:oob).</p>")
    h = h + formBlock("Endereço de atualizações (opcional)", "update", "<label>Endereço do JSON com versão e notas<input name=v type=url></label>")
    h = h + "<h2>Cópia de segurança Roku</h2><form method=post action=/backup.json><p>Guarda este ficheiro num local seguro. A cópia pode incluir credenciais de serviços.</p>" + webCodeInput() + "<button>Descarregar cópia</button></form>"
    h = h + "<form id=restore-backup method=post action=/restore><label>Abre um ficheiro JSON da Roku<input id=backup-file type=file accept='.json,application/json'></label><p id=backup-file-status role=status></p><label>Conteúdo da cópia<textarea id=backup-data name=data rows=5 required spellcheck=false></textarea></label>" + webCodeInput() + "<button>Restaurar na Roku</button></form>"
    h = h + "</main><script src='/backup-file.js' defer></script></body></html>"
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
    return "<h2>" + title + "</h2><form method=post action=/save><input type=hidden name=f value=" + field + ">" + inputs + webCodeInput() + "<button>Guardar</button></form>"
end function

function webCodeInput() as string
    return "<label>Código da TV<input name=code type=password inputmode=numeric autocomplete=off required minlength=6 maxlength=6 pattern='[0-9]{6}'></label>"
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
    m.top.changed = "sync"
    return httpResponse("200 OK", "application/json", FormatJson({ ok: true, v: 2, revision: revision }), "")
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
    for each key in ["profile", "syncCode", "progress", "watched", "doneRecent", "iptvLists", "iptvFav", "addons", "subLang", "dubPref", "rangePref", "curatorUrl", "curatorOn", "tmdbKey", "cloudSyncId"]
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
