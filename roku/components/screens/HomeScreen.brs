' Início: destaque do título focado, "Continuar a ver", biblioteca e catálogos

sub init_x()
    m.menu = m.top.findNode("menu")
    m.rows = m.top.findNode("rows")
    m.status = m.top.findNode("status")
    m.account = m.top.findNode("account")
    m.skeleton = m.top.findNode("skeleton")
    m.heroBg = m.top.findNode("heroBg")
    m.heroLogo = m.top.findNode("heroLogo")
    m.heroLogoOrigin = m.heroLogo.translation
    m.heroLogoSize = [m.heroLogo.width, m.heroLogo.height]
    m.heroTitle = m.top.findNode("heroTitle")
    m.heroInfo = m.top.findNode("heroInfo")
    m.heroDesc = m.top.findNode("heroDesc")
    m.heroTimer = m.top.findNode("heroTimer")
    m.heroFade = m.top.findNode("heroFade")
    m.menu.observeField("buttonSelected", "onMenu")
    m.rows.observeField("rowItemSelected", "onRowSelected")
    m.rows.observeField("rowItemFocused", "onRowFocused")
    m.heroTimer.observeField("fire", "updateHero")
    m.heroBg.observeField("loadStatus", "onHeroBgLoaded")
    m.heroLogo.observeField("loadStatus", "onHeroLogoLoaded")
    m.top.observeField("focusedChild", "onFocusedChild")
    m.focusTarget = m.menu
    m.catalogRows = invalid
    m.calRecent = []
    m.calUpcoming = []
    m.traktRows = []
    m.becauseRow = invalid
    m.newRow = invalid
    m.heroKey = ""
    m.loadGen = 0
    m.activeLoadGen = 0
    m.xtRows = []
    m.xtPending = 0
    m.xtSourceMissing = false
    m.xtFailed = false
    applyCinemaGlassHome()
    ' arranque rápido: mostra os catálogos guardados da última vez enquanto atualiza
    cached = ReadAsciiFile(homeRowsCachePath())
    if cached <> ""
        rows = ParseJson(cached)
        if rows <> invalid and type(rows) = "roArray" and rows.Count() > 0
            m.catalogRows = rows
            render()
        end if
    end if
    load()
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("HomeScreen.init", e)
    end try
end sub

sub applyCinemaGlassHome()
    bg = m.top.findNode("bg")
    if bg <> invalid then bg.color = "0x0F1014FF"
    if m.heroInfo <> invalid then m.heroInfo.color = "0xFFC55AFF"
    if m.heroDesc <> invalid then m.heroDesc.color = "0x9CA3B8FF"
    if m.account <> invalid then m.account.color = "0x9CA3B8FF"
end sub

function findActiveXtreamAccount() as dynamic
    if isKidProfile() then return invalid
    src = getActiveSourceKey()
    if Left(src, 3) <> "xt:" then return invalid
    targetKey = Mid(src, 4)
    for each acct in getXtreamAccounts()
        if strOr(acct.key) = targetKey then return acct
    end for
    return invalid
end function

function activeSourceLabel() as string
    src = getActiveSourceKey()
    if src = "addons" then return "Add-ons"
    acct = findActiveXtreamAccount()
    if acct <> invalid then return strOr(acct.name)
    if Left(src, 3) = "xt:" then return "Xtream indisponível"
    return "Todas"
end function

function homeSourcesSignature() as string
    addons = getAddons()
    iptv = cfgJsonArray("iptvLists")
    parts = ["src:" + getActiveSourceKey()]
    for each a in addons
        parts.Push("a:" + strOr(a))
    end for
    for each l in iptv
        if type(l) = "roAssociativeArray"
            nm = strOr(l.n)
            if nm = "" then nm = strOr(l.name)
            ur = strOr(l.u)
            if ur = "" then ur = strOr(l.url)
            parts.Push("i:" + nm + "|" + ur)
        else
            parts.Push("i:" + strOr(l))
        end if
    end for
    raw = parts.Join(Chr(10))
    d = CreateObject("roEVPDigest")
    d.Setup("sha256")
    ba = CreateObject("roByteArray")
    ba.FromAsciiString(raw)
    hex = d.Process(ba)
    if hex = invalid or hex = "" then return "0"
    return Left(LCase(hex), 12)
end function

function homeRowsCachePath() as string
    prof = strOr(currentProfile().id)
    if prof = "" then prof = "main"
    mode = "std"
    if isKidProfile() then mode = "kids"
    return "cachefs:/home_rows_" + prof + "_" + mode + "_" + homeSourcesSignature() + ".json"
end function

sub load_x()
    updateAccount()
    if m.catalogRows = invalid
        m.skeleton.visible = true
        m.skeleton.active = true
    end if
    if m.global.hasField("syncState") and m.global.syncState = "running"
        return
    end if
    if m.loadGen = invalid then m.loadGen = 0
    m.loadGen = m.loadGen + 1
    m.activeLoadGen = m.loadGen
    m.loadCacheKey = homeRowsCachePath()
    m.xtSourceMissing = false
    m.xtFailed = false
    m.xtFailureText = ""
    selectedHomeSourceKey = getActiveSourceKey()
    if Left(selectedHomeSourceKey, 3) = "xt:"
        activeXt = findActiveXtreamAccount()
        if activeXt = invalid
            ' Nunca faz fallback silencioso para Stremio quando a conta Xtream ativa foi removida ou bloqueada (Infantil).
            m.xtSourceMissing = true
            m.catalogRows = []
            render()
            return
        end if
        ' Modo fonte exclusiva Xtream: nunca mistura filas de outras contas nem de add-ons Stremio.
        m.calRecent = []
        m.calUpcoming = []
        m.traktRows = []
        m.becauseRow = invalid
        m.newRow = invalid
        m.xtRows = []
        m.xtPending = 2
        m.xtVodTask = startAddonTask({ kind: "xtvod", account: activeXt, categoryId: "", query: "", offset: 0, limit: 60, gen: m.activeLoadGen }, "onXtHomeLoaded")
        m.xtSeriesTask = startAddonTask({ kind: "xtseries", account: activeXt, categoryId: "", query: "", offset: 0, limit: 60, gen: m.activeLoadGen }, "onXtHomeLoaded")
        return
    end if
    m.task = startAddonTask({ kind: "home", gen: m.activeLoadGen }, "onHomeLoaded")
    loadExtras()
end sub

sub onXtHomeLoaded_x(event as object)
    node = event.getRoSGNode()
    if node = invalid or node.request = invalid then return
    isVod = false
    isSeries = false
    if m.xtVodTask <> invalid then isVod = node.isSameNode(m.xtVodTask)
    if m.xtSeriesTask <> invalid then isSeries = node.isSameNode(m.xtSeriesTask)
    if not isVod and not isSeries then return
    if findActiveXtreamAccount() = invalid then return
    if node.request.gen <> invalid and m.loadGen <> invalid and node.request.gen <> m.loadGen then return
    if m.loadCacheKey <> invalid and m.loadCacheKey <> homeRowsCachePath() then return
    if isVod then m.xtVodTask = invalid
    if isSeries then m.xtSeriesTask = invalid
    res = event.getData()
    if res = invalid or res.ok <> true or res.failed = true
        m.xtFailed = true
        catalogName = "Filmes"
        if isSeries then catalogName = "Séries"
        diagnosticText = catalogName + ": " + xtCatalogDiagnostic(res)
        if m.xtFailureText = "" then m.xtFailureText = diagnosticText
        logEvent("Início Xtream · " + diagnosticText)
    else if res.items <> invalid and res.items.Count() > 0
        title = "Xtream · Filmes"
        if strOr(res.kind) = "xtseries" then title = "Xtream · Séries"
        m.xtRows.Push({ title: title, items: res.items })
    end if
    m.xtPending = m.xtPending - 1
    if m.xtPending <= 0
        m.catalogRows = m.xtRows
        if m.catalogRows.Count() > 0
            WriteAsciiFile(homeRowsCachePath(), FormatJson(m.catalogRows))
        else if m.xtFailed
            logEvent("Início Xtream: falha de rede/API ao carregar catálogo")
        else
            logEvent("Início Xtream: catálogo vazio")
        end if
        render()
    end if
end sub
sub onXtHomeLoaded(event as object)
    try
        onXtHomeLoaded_x(event)
    catch e
        reportCrash("HomeScreen.onXtHomeLoaded", e)
    end try
end sub

sub openSourceSwitcher()
    labels = ["Todas as fontes", "Apenas Add-ons Stremio"]
    keys = ["", "addons"]
    if not isKidProfile()
        for each acct in getXtreamAccounts()
            labels.Push("Xtream · " + strOr(acct.name))
            keys.Push("xt:" + strOr(acct.key))
        end for
    end if
    cur = getActiveSourceKey()
    dlg = CreateObject("roSGNode", "Dialog")
    dlg.title = "Fonte ativa · atual: " + activeSourceLabel()
    dlg.buttons = labels
    m.sourceKeys = keys
    m.sourceDlg = dlg
    dlg.observeField("buttonSelected", "onSourcePicked")
    m.top.getScene().dialog = dlg
end sub

sub onSourcePicked()
    if m.sourceDlg = invalid or m.sourceKeys = invalid then return
    idx = m.sourceDlg.buttonSelected
    m.sourceDlg.close = true
    if idx >= 0 and idx < m.sourceKeys.Count()
        setActiveSourceKey(m.sourceKeys[idx])
        m.rows.content = invalid
        m.task = invalid
        m.xtVodTask = invalid
        m.xtSeriesTask = invalid
        m.calTask = invalid
        m.newTask = invalid
        m.becauseTask = invalid
        m.traktTask = invalid
        m.heroMetaTask = invalid
        m.ptTask = invalid
        ' Invalida tarefas pendentes, destaques e filas de fontes anteriores.
        m.loadGen = m.loadGen + 1
        m.catalogRows = invalid
        m.xtRows = []
        m.calRecent = []
        m.calUpcoming = []
        m.traktRows = []
        m.becauseRow = invalid
        m.newRow = invalid
        m.xtSourceMissing = false
        m.xtFailed = false
        m.heroKey = ""
        if m.heroTitle <> invalid then m.heroTitle.text = ""
        if m.heroInfo <> invalid then m.heroInfo.text = ""
        if m.heroDesc <> invalid then m.heroDesc.text = ""
        if m.heroBg <> invalid then m.heroBg.uri = ""
        if m.heroLogo <> invalid then m.heroLogo.uri = "" 
        cached = ReadAsciiFile(homeRowsCachePath())
        if cached <> ""
            rows = ParseJson(cached)
            if rows <> invalid and type(rows) = "roArray" and rows.Count() > 0
                m.catalogRows = rows
                render()
            end if
        end if
        load()
    end if
end sub
sub load()
    try
        load_x()
    catch e
        reportCrash("HomeScreen.load", e)
    end try
end sub

sub updateAccount()
    ' avatar: a inicial do perfil sobre uma cor fixa por perfil
    pn = strOr(currentProfile().n)
    av = m.top.findNode("avatar")
    if av <> invalid
        colors = ["0xE50914FF", "0x2563EBFF", "0x16A34AFF", "0x9333EAFF", "0xEA580CFF", "0x0891B2FF", "0xDB2777FF"]
        h = 0
        for i = 1 to Len(pn)
            h = h + Asc(Mid(pn, i, 1))
        end for
        av.color = colors[h mod colors.Count()]
        m.top.findNode("avatarLetter").text = UCase(Left(pn, 1))
    end if
    account = "Perfil: " + pn
    if isKidProfile() then account = account + " (Infantil)"
    account = account + " · Fonte: " + activeSourceLabel()
    iptvCount = cfgJsonArray("iptvLists").Count()
    addonCount = getAddons().Count()
    if iptvCount > 0 and addonCount = 0
        account = account + "   ·   " + iptvCount.ToStr() + " IPTV"
    else if stremioLinked()
        account = account + "   ·   Stremio ligado"
    else if addonCount > 0
        account = account + "   ·   " + addonCount.ToStr() + " fonte(s)"
    end if
    m.account.text = account + "   ·   v" + appVersion()
end sub

' Novos episódios das séries da biblioteca e recomendações Trakt
sub loadExtras()
    if isKidProfile() then return
    series = []
    for each it in libraryRowItems()
        if it.type = "series" and Left(it.id, 2) = "tt" and series.Count() < 25 then series.Push({ id: it.id })
    end for
    if series.Count() > 0 then m.calTask = startAddonTask({ kind: "calendar", items: series }, "onCalendar")
    ' Novidades do ano (os filmes mais vistos deste ano no catálogo)
    yr = CreateObject("roDateTime").GetYear().ToStr()
    m.newTitle = "Novidades de " + yr
    m.newTask = startAddonTask({ kind: "catalogurl", url: cinemetaUrl() + "/catalog/movie/year/genre=" + yr + ".json" }, "onNewRow")
    ' «Porque viste X»: recomendações a partir do último filme/série acabado (ou do que estás a ver)
    src = invalid
    ls = ParseJson(cfgRead(pkey("lastSeen"), ""))
    if ls <> invalid and type(ls) = "roAssociativeArray" and strOr(ls.id) <> "" then src = { id: strOr(ls.id), type: strOr(ls.type), title: "Porque viste " + strOr(ls.name) }
    if src = invalid
        pr = getProgress()
        if pr.Count() > 0 and Left(strOr(pr[0].m), 2) = "tt" then src = { id: strOr(pr[0].m), type: strOr(pr[0].y), title: "Porque estás a ver " + strOr(pr[0].n) }
    end if
    if src <> invalid and (src.type = "movie" or src.type = "series")
        ex = []
        for each x in cfgJsonArray(pkey("doneRecent"))
            ex.Push(strOr(x))
        end for
        m.becauseTitle = src.title
        m.becauseTask = startAddonTask({ kind: "recommend", type: src.type, id: src.id, exclude: ex }, "onBecause")
    end if
    token = cfgRead("traktToken", "")
    if token <> ""
        t = CreateObject("roSGNode", "TraktTask")
        t.request = { kind: "recs", clientId: cfgRead("traktId", ""), token: token }
        t.observeField("result", "onTrakt")
        t.control = "run"
        m.traktTask = t
    end if
end sub

sub onBecause_x(event as object)
    if m.becauseTask = invalid or not event.getRoSGNode().isSameNode(m.becauseTask) then return
    if Left(getActiveSourceKey(), 3) = "xt:" then return
    if m.loadCacheKey <> invalid and m.loadCacheKey <> homeRowsCachePath() then return
    res = event.getData()
    if res = invalid or res.items = invalid or res.items.Count() = 0 then return
    items = []
    for each x in res.items
        items.Push({ id: x.id, type: x.type, name: x.name, poster: x.poster, videoId: "", progress: 0.0, desc: strOr(x.desc), info: strOr(x.info) })
    end for
    m.becauseRow = { title: m.becauseTitle, items: items }
    render()
end sub
sub onBecause(event as object)
    try
        onBecause_x(event)
    catch e
        reportCrash("HomeScreen.onBecause", e)
    end try
end sub

sub onCalendar_x(event as object)
    if m.calTask = invalid or not event.getRoSGNode().isSameNode(m.calTask) then return
    if Left(getActiveSourceKey(), 3) = "xt:" then return
    if m.loadCacheKey <> invalid and m.loadCacheKey <> homeRowsCachePath() then return
    res = event.getData()
    if res.recent <> invalid then m.calRecent = res.recent
    if res.upcoming <> invalid then m.calUpcoming = res.upcoming
    render()
end sub
sub onCalendar(event as object)
    try
        onCalendar_x(event)
    catch e
        reportCrash("HomeScreen.onCalendar", e)
    end try
end sub

sub onTrakt_x(event as object)
    if m.traktTask = invalid or not event.getRoSGNode().isSameNode(m.traktTask) then return
    if Left(getActiveSourceKey(), 3) = "xt:" then return
    if m.loadCacheKey <> invalid and m.loadCacheKey <> homeRowsCachePath() then return
    res = event.getData()
    if res.ok and res.rows <> invalid then m.traktRows = res.rows
    render()
end sub
sub onTrakt(event as object)
    try
        onTrakt_x(event)
    catch e
        reportCrash("HomeScreen.onTrakt", e)
    end try
end sub

sub onHomeLoaded_x(event as object)
    if m.task = invalid or not event.getRoSGNode().isSameNode(m.task) then return
    if m.task.request <> invalid and m.task.request.gen <> invalid and m.loadGen <> invalid and m.task.request.gen <> m.loadGen then return
    if m.activeLoadGen <> invalid and m.loadGen <> invalid and m.activeLoadGen <> m.loadGen then return
    if m.loadCacheKey <> invalid and m.loadCacheKey <> homeRowsCachePath() then return
    res = event.getData()
    storeManifests(res)
    if res.rows <> invalid and res.rows.Count() > 0
        m.catalogRows = res.rows
        WriteAsciiFile(homeRowsCachePath(), FormatJson(res.rows))
    else if m.catalogRows = invalid
        m.catalogRows = []
        logEvent("Início: nenhum catálogo carregou")
    end if
    render()
end sub
sub onHomeLoaded(event as object)
    try
        onHomeLoaded_x(event)
    catch e
        reportCrash("HomeScreen.onHomeLoaded", e)
    end try
end sub

sub render_x()
    if m.catalogRows = invalid then return
    rows = []
    isXtOnly = (Left(getActiveSourceKey(), 3) = "xt:")
    if isXtOnly
        ' Filtra «Continuar a ver» apenas para a conta Xtream ativa.
        acctPrefix = "xtv:" + Mid(getActiveSourceKey(), 4) + ":"
        epPrefix = "xte:" + Mid(getActiveSourceKey(), 4) + ":"
        serPrefix = "xts:" + Mid(getActiveSourceKey(), 4) + ":"
        xtCont = []
        for each ci in continueRowItems()
            cid = strOr(ci.id)
            if findActiveXtreamAccount() <> invalid and (Left(cid, Len(acctPrefix)) = acctPrefix or Left(cid, Len(epPrefix)) = epPrefix or Left(cid, Len(serPrefix)) = serPrefix)
                xtCont.Push(ci)
            end if
        end for
        m.hasContinueRow = xtCont.Count() > 0
        if m.hasContinueRow then rows.Push({ title: "Continuar a ver", items: xtCont })
    else
        cont = continueRowItems()
        m.hasContinueRow = cont.Count() > 0
        if m.hasContinueRow then rows.Push({ title: "Continuar a ver", items: cont })
        if m.calRecent.Count() > 0 then rows.Push({ title: "Novos episódios das tuas séries", items: m.calRecent })
        if m.newRow <> invalid then rows.Push(m.newRow)
        if not isKidProfile()
            lib = libraryRowItems()
            if lib.Count() > 0 then rows.Push({ title: "A minha biblioteca (Stremio)", items: lib })
            rows.Append(m.traktRows)
            if m.becauseRow <> invalid then rows.Push(m.becauseRow)
            rows.Append(listRows())
        end if
        if m.calUpcoming.Count() > 0 then rows.Push({ title: "Em breve nas tuas séries", items: m.calUpcoming })
    end if
    for each r in m.catalogRows
        items = []
        for each item in r.items
            if isXtOnly
                p = mediaIdParse(strOr(item.id))
                if findActiveXtreamAccount() <> invalid and strOr(p.a) = Mid(getActiveSourceKey(), 4) then items.Push(item)
            else
                items.Push(item)
            end if
        end for
        if items.Count() > 0 then rows.Push({ title: ptRowTitle(strOr(r.title)), items: items })
    end for
    ' Início personalizado (Definições › Organizar o Início)
    rows = applyHomeLayout(rows)
    updateAccount()
    m.skeleton.visible = false
    m.skeleton.active = false
    if rows.Count() > 0
        m.status.visible = false
        m.rows.content = buildRowContent(rows)
        m.focusTarget = m.rows
        if m.top.isInFocusChain() and not m.menu.isInFocusChain() then m.rows.setFocus(true)
        m.heroKey = ""
        m.heroTimer.control = "start"
    else
        m.status.visible = true
        hasIptv = (cfgJsonArray("iptvLists").Count() > 0)
        hasAddons = (getAddons().Count() > 0)
        if m.xtSourceMissing = true
            m.status.text = "A conta Xtream selecionada foi removida ou não está disponível neste perfil. Carrega Rewind (⏪) para escolher outra fonte."
        else if Left(getActiveSourceKey(), 3) = "xt:" and m.xtFailed = true
            m.status.text = strOr(m.xtFailureText) + Chr(10) + "Volta a selecionar Fontes para tentar novamente."
        else if Left(getActiveSourceKey(), 3) = "xt:"
            m.status.text = "Esta conta Xtream não devolveu filmes nem séries."
        else if not hasAddons and not hasIptv and not isKidProfile()
            m.status.text = "Nenhuma fonte configurada. Abre Definições para adicionar uma lista ou add-on autorizado."
        else if not hasAddons and hasIptv
            m.status.text = "Tens listas IPTV configuradas. Abre TV ao vivo no menu para navegar nos teus canais e conteúdos."
        else
            m.status.text = "Não foi possível carregar catálogos. Verifica a ligação ou as tuas fontes em Definições."
        end if
        m.rows.content = invalid
        m.focusTarget = m.menu
        if m.top.isInFocusChain() then m.menu.setFocus(true)
    end if
end sub
sub render()
    try
        render_x()
    catch e
        reportCrash("HomeScreen.render", e)
    end try
end sub

' ---------- Destaque ----------

sub onRowFocused_x()
    m.heroTimer.control = "stop"
    m.heroTimer.control = "start"
end sub
sub onRowFocused()
    try
        onRowFocused_x()
    catch e
        reportCrash("HomeScreen.onRowFocused", e)
    end try
end sub

sub updateHero_x()
    ' com outro ecrã por cima (Explorar, Pesquisa…) o destaque não precisa de mudar
    if not m.top.visible then return
    c = focusedContent(m.rows)
    if c = invalid then return
    id = strOr(c.metaId)
    if id = m.heroKey then return
    m.heroKey = id
    bg = strOr(c.bg)
    if bg = "" then bg = metahubBg(id)
    if bg = "" then bg = c.HDPosterUrl
    logo = strOr(c.logo)
    if logo = "" then logo = metahubLogo(id)
    m.heroTitle.text = c.title
    m.heroTitle.visible = true
    m.heroLogo.visible = false
    m.heroLogo.uri = logo
    info = strOr(c.info)
    t = strOr(c.metaType)
    if info = ""
        if t = "movie"
            info = "Filme"
        else if t = "series"
            info = "Série"
        end if
    end if
    setHeroInfo(info, c)
    m.heroDesc.text = cleanText(c.desc)
    ' sinopse em português, quando há chave TMDB ou Trakt
    if ptTranslationsOn() and Left(id, 2) = "tt" and (t = "movie" or t = "series")
        pt = ptCacheGet(id)
        if pt <> invalid
            if strOr(pt.desc) <> "" then m.heroDesc.text = cleanText(pt.desc)
        else
            m.ptFor = id
            m.ptTask = ptTranslateTask(id, t, "onHeroPt")
        end if
    end if
    ' sem sinopse (Continuar a ver, biblioteca, recomendações): vai buscá-la e guarda-a para a próxima vez
    if strOr(c.desc) = "" and (t = "movie" or t = "series") and Left(id, 2) = "tt"
        if m.heroCache = invalid then m.heroCache = {}
        hit = m.heroCache[id]
        if hit <> invalid
            applyHeroMeta(hit, c)
        else
            m.heroMetaFor = id
            m.heroMetaTask = startAddonTask({ kind: "meta", type: t, id: id.Split(":")[0] }, "onHeroMeta")
        end if
    end if
    if bg <> m.heroBg.uri
        m.heroBg.opacity = 0
        m.heroBg.uri = bg
    end if
end sub
sub updateHero()
    try
        updateHero_x()
    catch e
        reportCrash("HomeScreen.updateHero", e)
    end try
end sub

sub onHeroBgLoaded_x()
    if m.heroBg.loadStatus = "ready" then m.heroFade.control = "start"
end sub
sub onHeroBgLoaded()
    try
        onHeroBgLoaded_x()
    catch e
        reportCrash("HomeScreen.onHeroBgLoaded", e)
    end try
end sub

sub onHeroLogoLoaded_x()
    if m.heroLogo.loadStatus = "ready"
        ' ajusta o tamanho mantendo o logótipo alinhado à esquerda
        bw = m.heroLogo.bitmapWidth
        bh = m.heroLogo.bitmapHeight
        if bw > 0 and bh > 0
            sc = m.heroLogoSize[0] / bw
            if m.heroLogoSize[1] / bh < sc then sc = m.heroLogoSize[1] / bh
            m.heroLogo.width = Int(bw * sc)
            m.heroLogo.height = Int(bh * sc)
            y = m.heroLogoOrigin[1] + Int((m.heroLogoSize[1] - m.heroLogo.height) / 2)
            m.heroLogo.translation = [m.heroLogoOrigin[0], y]
        end if
        m.heroLogo.visible = true
        m.heroTitle.visible = false
    else if m.heroLogo.loadStatus = "failed"
        m.heroLogo.visible = false
        m.heroTitle.visible = true
    end if
end sub
sub onHeroLogoLoaded()
    try
        onHeroLogoLoaded_x()
    catch e
        reportCrash("HomeScreen.onHeroLogoLoaded", e)
    end try
end sub

' ---------- Navegação ----------

sub onFocusedChild_x()
    if m.top.hasFocus() then m.focusTarget.setFocus(true)
end sub
sub onFocusedChild()
    try
        onFocusedChild_x()
    catch e
        reportCrash("HomeScreen.onFocusedChild", e)
    end try
end sub

sub onMenu_x()
    names = ["sources", "explore", "search", "iptv", "torbox", "settings"]
    idx = m.menu.buttonSelected
    if idx < 0 or idx >= names.Count() then return
    if names[idx] = "sources"
        openSourceSwitcher()
    else
        m.top.menuSelected = names[idx]
    end if
end sub
sub onMenu()
    try
        onMenu_x()
    catch e
        reportCrash("HomeScreen.onMenu", e)
    end try
end sub

sub onRowSelected_x()
    item = itemFromRowList(m.rows)
    if item <> invalid then m.top.itemSelected = item
end sub
sub onRowSelected()
    try
        onRowSelected_x()
    catch e
        reportCrash("HomeScreen.onRowSelected", e)
    end try
end sub

function onKeyEvent_x(key as string, press as boolean) as boolean
    if not press then return false
    if key = "options"
        m.top.menuSelected = "settings"
        return true
    end if
    if key = "rewind"
        openSourceSwitcher()
        return true
    end if
    if key = "play" and m.rows.hasFocus()
        ' Um cartaz é metadado; as fontes são confirmadas no ecrã de detalhes.
        it = itemFromRowFocus(m.rows)
        if it <> invalid
            if m.hasContinueRow = true and m.rows.rowItemFocused[0] = 0
                it.autoPlay = true
                if strOr(it.videoId) <> "" then it.autoVideo = strOr(it.videoId)
            end if
            m.top.itemSelected = it
            return true
        end if
    end if
    if key = "up" and m.rows.hasFocus()
        m.focusTarget = m.menu
        m.menu.setFocus(true)
        return true
    else if key = "down" and m.menu.isInFocusChain() and m.rows.content <> invalid
        m.focusTarget = m.rows
        m.rows.setFocus(true)
        return true
    end if
    return false
end function
function onKeyEvent(key as string, press as boolean) as boolean
    handled = false
    try
        handled = onKeyEvent_x(key, press)
    catch e
        reportCrash("HomeScreen.onKeyEvent", e)
    end try
    return handled
end function

sub onHeroMeta(event as object)
    try
        if m.heroMetaTask = invalid or not event.getRoSGNode().isSameNode(m.heroMetaTask) then return
        if Left(getActiveSourceKey(), 3) = "xt:" then return
        if m.loadCacheKey <> homeRowsCachePath() then return
        res = event.getData()
        if res = invalid or not res.ok or res.meta = invalid then return
        mt = res.meta
        info = strOr(mt.releaseInfo)
        if strOr(mt.runtime) <> ""
            if info <> "" then info = info + "   ·   "
            info = info + strOr(mt.runtime)
        end if
        if strOr(mt.imdbRating) <> ""
            if info <> "" then info = info + "   ·   "
            info = info + "IMDb " + strOr(mt.imdbRating)
        end if
        if mt.genres <> invalid and type(mt.genres) = "roArray"
            gs = ""
            n = 0
            for each g in mt.genres
                if n < 3
                    if gs <> "" then gs = gs + ", "
                    gs = gs + strOr(g)
                    n = n + 1
                end if
            end for
            if gs <> ""
                if info <> "" then info = info + "   ·   "
                info = info + gs
            end if
        end if
        if strOr(mt.type) = "movie"
            ea = endsAtText(runtimeMinutes(strOr(mt.runtime)), 0.0)
            if ea <> ""
                if info <> "" then info = info + "   ·   "
                info = info + ea
            end if
        end if
        hit = { desc: strOr(mt.description), info: info }
        if m.heroCache = invalid then m.heroCache = {}
        if m.heroCache.Count() > 60 then m.heroCache = {}
        id = strOr(m.heroMetaFor)
        m.heroCache[id] = hit
        c = focusedContent(m.rows)
        if c <> invalid and strOr(c.metaId) = id then applyHeroMeta(hit, c)
    catch e
        reportCrash("HomeScreen.onHeroMeta", e)
    end try
end sub

sub applyHeroMeta(hit as object, c as object)
    pt = invalid
    if ptTranslationsOn() then pt = ptCacheGet(strOr(c.metaId))
    if pt <> invalid and strOr(pt.desc) <> "" then m.heroDesc.text = cleanText(pt.desc) else m.heroDesc.text = cleanText(hit.desc)
    info = hit.info
    if info = "" then return
    setHeroInfo(info, c)
end sub

sub setHeroInfo(info as string, c as object)
    label = "Disponibilidade por confirmar"
    if info <> "" then label = label + "   ·   " + info
    if c.hasField("progress") and c.progress > 0.01 then label = label + "   ·   " + Int(c.progress * 100).ToStr() + "% visto"
    m.heroInfo.text = label
end sub

sub onHeroPt(event as object)
    try
        if m.ptTask = invalid or not event.getRoSGNode().isSameNode(m.ptTask) then return
        if Left(getActiveSourceKey(), 3) = "xt:" then return
        if m.loadCacheKey <> homeRowsCachePath() then return
        res = event.getData()
        id = strOr(m.ptFor)
        if id = "" then return
        if res <> invalid and res.ok = true
            ptCacheSet(id, { name: strOr(res.name), desc: strOr(res.desc), cert: strOr(res.cert) })
            c = focusedContent(m.rows)
            if c <> invalid and strOr(c.metaId) = id then m.heroDesc.text = cleanText(res.desc)
        else
            ptCacheSet(id, { name: "", desc: "" })
        end if
    catch e
        reportCrash("HomeScreen.onHeroPt", e)
    end try
end sub

sub onNewRow(event as object)
    try
        if m.newTask = invalid or not event.getRoSGNode().isSameNode(m.newTask) then return
        if Left(getActiveSourceKey(), 3) = "xt:" then return
        if m.loadCacheKey <> homeRowsCachePath() then return
        res = event.getData()
        if res = invalid or res.items = invalid or res.items.Count() = 0 then return
        m.newRow = { title: m.newTitle, items: res.items }
        render()
    catch e
        reportCrash("HomeScreen.onNewRow", e)
    end try
end sub
