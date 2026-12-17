' TV ao vivo: listas M3U/Xtream, bases públicas e add-ons Stremio de TV
' (da conta Stremio ou locais), com favoritos, recentes e pesquisa.

sub init_x()
    m.gridOn = false
    m.vodMode = false
    m.episodeTask = invalid
    m.episodeTitle = ""
    m.episodeGroupKey = ""
    m.episodeXtreamId = ""
    m.episodePending = invalid
    m.directSourceKey = ""
    m.vodProfile = currentProfileId()
    m.vodSearchFilter = "all"
    m.vodSection = ""
    m.vodQuery = ""
    m.pendingCatalogueSearch = invalid
    m.sourceGeneration = 0
    m.searchDialogGeneration = -1
    m.viewHeading = m.top.findNode("viewHeading")
    m.episodeParent = []
    m.episodeParentIndex = 0
    m.vodPage = 0
    m.vodFiltered = []
    m.directoryMode = false
    m.directorySeed = []
    m.directoryTask = invalid
    m.directoryPending = invalid
    m.directoryLoaded = []
    m.directoryDeadline = m.top.findNode("directoryDeadline")
    m.directoryDeadline.observeField("fire", "onDirectoryDeadline")
    m.searchScan = invalid
    m.searchScanTask = invalid
    m.searchScanDeadline = m.top.findNode("searchScanDeadline")
    m.searchScanDeadline.observeField("fire", "onSearchScanDeadline")
    m.directoryPartial = false
    hdr = m.top.findNode("header")
    if hdr <> invalid then hdr.color = accentColor()
    m.header = m.top.findNode("header")
    m.summary = m.top.findNode("summary")
    m.groupsList = m.top.findNode("groups")
    m.channelsList = m.top.findNode("channels")
    m.status = m.top.findNode("status")
    m.menu = m.top.findNode("menu")
    m.groupsList.observeField("itemFocused", "onGroupFocused")
    m.groupsList.observeField("itemSelected", "onGroupSelected")
    m.channelsList.observeField("itemSelected", "onChannelSelected")
    m.channelsList.observeField("itemFocused", "onChannelFocused")
    m.catalogueWatch = m.top.findNode("catalogueWatch")
    m.catalogueWatch.observeField("fire", "onCatalogueWatch")
    m.catalogueDeadline = m.top.findNode("catalogueDeadline")
    m.catalogueDeadline.observeField("fire", "onCatalogueDeadline")
    m.catalogueSkeleton = m.top.findNode("catalogueSkeleton")
    m.epgTimer = m.top.findNode("epgTimer")
    m.epgTimer.observeField("fire", "updateEpg")
    m.epgLabel = m.top.findNode("epg")
    m.menu.observeField("selected", "onMenuSelected")
    m.menu.observeField("cancelled", "closeMenu")
    m.top.observeField("focusedChild", "onFocusedChild")
    m.groups = []
    m.groupMap = []
    m.view = []
    m.sources = []
    m.tvSources = []
    m.cur = -1
    m.curKey = ""
    m.waitingTv = true
    m.pendingKey = ""
    m.loadingGroup = -1
    m.offline = {}
    resetGuide()
    m.focusTarget = m.groupsList
    initVodCinema()
    initLiveCinema()
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("IptvScreen.init", e)
    end try
end sub

sub onFocusedChild_x()
    if m.top.hasFocus() and not m.gridOn
        if m.menu.visible
            m.menu.setFocus(true)
        else
            m.focusTarget.setFocus(true)
        end if
    end if
end sub
sub onFocusedChild()
    try
        onFocusedChild_x()
    catch e
        reportCrash("IptvScreen.onFocusedChild", e)
    end try
end sub

sub focusOn(node as object)
    m.focusTarget = node
    if not m.menu.visible and screenIsActive() then node.setFocus(true)
end sub

' ---------- Fontes (listas M3U + add-ons de TV) ----------

sub onStart_x()
    if m.top.catalogOnly
        m.vodSection = cinemaDestinationKind(m.top.startKind)
        activateVodCinema()
        m.waitingTv = false
        m.vodMode = true
        m.catalogueWatch.control = "start"
        rebuildSources()
        selected = rokuSelectedVodList()
        idx = -1
        if selected <> invalid then idx = sourceIndex(strOr(selected.u))
        if idx >= 0
            selectSource(idx)
        else
            m.header.text = cinemaDestinationName(m.vodSection) + " · " + rokuVodModeLabel()
            renderGroups(0)
            m.status.text = "Abre «Listas» para escolher a fonte. Nenhum outro catálogo será mostrado."
            openListsMenu()
        end if
        return
    end if
    activateLiveCinema()
    m.waitingTv = true
    rebuildSources()
    key = cfgRead("iptvCurKey", "")
    idx = sourceIndex(key)
    if idx >= 0
        selectSource(idx)
    else if Left(key, 6) = "addon:"
        ' a fonte guardada é um add-on: espera pela deteção
        renderGroups(0)
        m.status.text = "A procurar add-ons de TV…"
    else if m.sources.Count() > 0
        selectSource(0)
    else
        renderGroups(0)
        m.status.text = "A procurar add-ons de TV…"
    end if
    scanTvAddons()
end sub
sub onStart()
    try
        onStart_x()
    catch e
        reportCrash("IptvScreen.onStart", e)
    end try
end sub

sub scanTvAddons()
    m.tvTask = startAddonTask({ kind: "tvsources" }, "onTvSources")
end sub

sub onTvSources_x(event as object)
    if m.tvTask = invalid or not event.getRoSGNode().isSameNode(m.tvTask) then return
    res = event.getData()
    storeManifests(res)
    m.waitingTv = false
    m.tvSources = res.sources
    if m.tvSources = invalid then m.tvSources = []
    curKey = ""
    if m.cur >= 0 and m.cur < m.sources.Count() then curKey = m.sources[m.cur].key
    rebuildSources()
    want = cfgRead("iptvCurKey", "")
    if m.pendingKey <> ""
        want = m.pendingKey
        m.pendingKey = ""
    end if
    idx = sourceIndex(want)
    if curKey <> "" and want = curKey and sourceIndex(curKey) >= 0
        m.cur = sourceIndex(curKey)
        updateSummary()
        renderGroups(m.groupsList.itemFocused)
    else if idx >= 0
        selectSource(idx)
    else if m.cur < 0 and m.sources.Count() > 0
        selectSource(0)
    else if m.sources.Count() = 0
        showEmpty()
    end if
end sub
sub onTvSources(event as object)
    try
        onTvSources_x(event)
    catch e
        reportCrash("IptvScreen.onTvSources", e)
    end try
end sub

sub rebuildSources()
    m.sources = []
    for each l in getIptvLists()
        if not m.top.catalogOnly or rokuVodMatches(strOr(l.u), rokuVodMode())
            m.sources.Push({ kind: "m3u", n: strOr(l.n), u: strOr(l.u), e: strOr(l.e), key: strOr(l.u) })
        end if
    end for
    if m.top.catalogOnly then return
    for each t in m.tvSources
        m.sources.Push({ kind: "addon", n: "[Add-on] " + strOr(t.n), base: t.base, groups: t.groups, key: "addon:" + t.base })
    end for
end sub

function sourceIndex(key as string) as integer
    if key = "" then return -1
    for i = 0 to m.sources.Count() - 1
        if m.sources[i].key = key then return i
    end for
    return -1
end function

sub showEmpty()
    resetGuide()
    m.header.text = "TV ao vivo"
    m.summary.text = ""
    m.groups = []
    renderGroups(0)
    m.channelsList.content = invalid
    m.status.text = "Ainda não tens listas nem add-ons de TV." + Chr(10) + Chr(10) + "Carrega OK em «Listas» para escolher uma base pública gratuita, um add-on de TV do Stremio, ou adicionar a tua lista M3U / conta Xtream."
    focusOn(m.groupsList)
end sub

sub selectSource(i as integer, aggregate = false as boolean, searchAgain = invalid as dynamic)
    cancelCatalogueTask()
    m.pendingCatalogueSearch = invalid
    cancelDirectoryCategory()
    m.directoryMode = false
    m.directoryPartial = false
    m.directorySeed = []
    m.directoryLoaded = []
    m.directoryFallback = invalid
    if m.groupTask <> invalid then m.groupTask.unobserveField("result")
    cancelDirectEpisodeLookup()
    m.episodeParent = []
    m.episodeParentIndex = 0
    m.episodeTitle = ""
    m.episodeGroupKey = ""
    m.episodeXtreamId = ""
    m.episodePending = invalid
    m.directSourceKey = ""
    m.vodProfile = currentProfileId()
    if m.top.catalogOnly then resetVodCinema()
    m.task = invalid
    m.groupTask = invalid
    resetGuide()
    if i < 0 or i >= m.sources.Count()
        showEmpty()
        return
    end if
    m.cur = i
    m.sourceGeneration = m.sourceGeneration + 1
    m.vodSearchFilter = "all"
    m.vodQuery = ""
    if aggregate and m.top.catalogOnly
        m.pendingCatalogueSearch = directVodSearchCarry(searchAgain, m.sourceGeneration, currentProfileId())
        if m.pendingCatalogueSearch <> invalid
            m.vodSearchFilter = m.pendingCatalogueSearch.filter
            m.vodQuery = m.pendingCatalogueSearch.query
        end if
    end if
    m.rawView = []
    m.vodFiltered = []
    m.vodPartial = false
    m.summary.text = ""
    src = m.sources[i]
    if m.top.catalogOnly
        rokuRememberVodList(src.u, rokuVodMode())
    else
        cfgWrite("iptvCurKey", src.key)
    end if
    m.groups = []
    m.view = []
    m.curGroupKey = ""
    m.channelsList.content = invalid
    if src.kind = "addon" or isKidProfile() then m.vodMode = false
    m.viewHeading.text = "CANAIS"
    if m.vodMode
        updateVodHeading()
        m.top.findNode("hint").text = "OK  Abrir título   ·   *  Opções do catálogo   ·   Voltar"
    else
        m.top.findNode("hint").text = "OK  Ver canal   ·   *  Guia e opções   ·   Esquerda  Categorias"
    end if
    m.header.text = "TV ao vivo"
    if m.vodMode then m.livePreview.visible = false
    drawLiveCinema(invalid)
    if m.vodMode then m.header.text = "Filmes e séries · " + src.n
    if m.top.catalogOnly
        m.header.text = cinemaDestinationName(m.vodSection)
        if m.vodSection = "" then m.header.text = "Catálogo · Filmes e séries"
    end if
    if src.kind = "addon"
        for each g in src.groups
            m.groups.Push({ title: g.title, url: g.url, channels: invalid })
        end for
        m.status.text = ""
        updateSummary()
        renderGroups(firstGroupIndex())
        showGroupAt(firstGroupIndex())
        focusOn(m.groupsList)
        return
    end if
    m.loadingUrl = src.u
    directory = m.top.catalogOnly and m.vodMode and rokuVodMode() = "xtream" and not aggregate
    if m.vodMode and directSourceCurrent()
        directCache = rokuVodCached(src.u)
        if directCache <> invalid
            if directCache.partial <> true or (not directory and not aggregate)
                onParsed(directCache)
                return
            end if
            if directory then m.directoryFallback = directCache
        end if
    end if
    cache = invalid
    if m.global.hasField("iptvLast") then cache = m.global.iptvLast
    if not m.vodMode and cache <> invalid and strOr(cache.url) = src.u and cache.result <> invalid
        onParsed(cache.result)
        return
    end if
    m.summary.text = ""
    renderGroups(0)
    m.status.text = "A carregar canais…"
    if m.vodMode
        m.status.text = "A consultar o catálogo desta conta…"
        m.summary.text = "A preparar filmes e séries"
    end if
    kind = "m3u"
    if m.vodMode then kind = "directvod"
    if directory
        kind = "directcategories"
        m.status.text = "A obter as categorias da conta…"
        m.summary.text = "Catálogo por categoria"
    end if
    m.loadingKind = kind
    m.task = startAddonTask({ kind: kind, url: m.loadingUrl }, "onLoaded")
    if m.vodMode and m.task <> invalid
        m.catalogueSkeleton.visible = m.top.catalogOnly
        m.catalogueSkeleton.active = m.top.catalogOnly and cfgRead("reduceMotion", "0") <> "1"
        m.catalogueDeadline.control = "start"
    end if
end sub

sub onLoaded_x(event as object)
    if m.task = invalid or not event.getRoSGNode().isSameNode(m.task) then return
    m.task.unobserveField("result")
    m.task = invalid
    m.catalogueDeadline.control = "stop"
    m.catalogueSkeleton.active = false
    m.catalogueSkeleton.visible = false
    res = event.getData()
    if m.vodMode and not directSourceCurrent()
        invalidateDirectView()
        return
    end if
    if type(res) <> "roAssociativeArray" then res = { ok: false, error: "O servidor não devolveu uma resposta válida. Usa * para recarregar." }
    if m.loadingKind = "directcategories"
        if res.ok and type(res.groups) = "roArray"
            m.directoryMode = true
            m.directoryPartial = res.partial = true
            if m.directoryFallback <> invalid
                if m.directoryFallback.total <= 4500 then m.directorySeed = m.directoryFallback.groups
            end if
            m.directoryFallback = invalid
            onParsed(res)
        else if res.forbidden = true or res.limited = true
            m.directoryFallback = invalid
            onParsed(res)
        else if m.directoryFallback <> invalid
            cached = m.directoryFallback
            m.directoryFallback = invalid
            onParsed(cached)
        else
            ' Some Xtream-compatible providers expose only the aggregate endpoint.
            m.loadingKind = "directvod"
            m.status.text = "Categorias indisponíveis. A consultar o índice geral…"
            m.task = startAddonTask({ kind: "directvod", url: m.loadingUrl }, "onLoaded")
            if m.task <> invalid
                m.catalogueSkeleton.visible = true
                m.catalogueSkeleton.active = cfgRead("reduceMotion", "0") <> "1"
                m.catalogueDeadline.control = "start"
            end if
        end if
        return
    end if
    if res.ok and m.vodMode
        rokuVodSaveCache(m.loadingUrl, res)
    else if res.ok
        if not m.global.hasField("iptvLast") then m.global.addField("iptvLast", "assocarray", false)
        m.global.iptvLast = { url: m.loadingUrl, result: res }
    end if
    onParsed(res)
end sub
sub onLoaded(event as object)
    try
        onLoaded_x(event)
    catch e
        reportCrash("IptvScreen.onLoaded", e)
    end try
end sub

sub onParsed(res as object)
    if not res.ok
        m.pendingCatalogueSearch = invalid
        m.groups = []
        renderGroups(0)
        ' a versão ajuda a perceber se a TV já tem a atualização que corrige o problema
        m.status.text = strOr(res.error) + Chr(10) + Chr(10) + "(Hortêncioflix Roku " + appVersion() + ")"
        if m.vodMode and res.partial = true then m.viewHeading.text = "LEITURA INCOMPLETA · * PARA RECARREGAR"
        if m.vodMode and res.forbidden = true then m.viewHeading.text = "ACESSO RECUSADO PELO FORNECEDOR"
        focusOn(m.groupsList)
        return
    end if
    m.status.text = ""
    if type(res.groups) <> "roArray"
        m.status.text = "Resposta de catálogo inválida. Usa * para recarregar."
        renderGroups(0)
        return
    end if
    m.groups = res.groups
    if m.vodMode then m.directSourceKey = strOr(res.sourceKey)
    m.vodPartial = res.partial = true or m.directoryMode
    m.epgUrl = ""
    if m.cur >= 0 and m.cur < m.sources.Count() then m.epgUrl = strOr(m.sources[m.cur].e)
    if m.epgUrl = "" then m.epgUrl = strOr(res.epgUrl)
    if m.vodMode then m.epgUrl = ""
    if LCase(Right(m.epgUrl, 3)) = ".gz" then m.epgUrl = ""
    updateSummary()
    m.curGroupKey = ""
    renderGroups(0)
    pending = m.pendingCatalogueSearch
    m.pendingCatalogueSearch = invalid
    if m.top.catalogOnly and not m.directoryMode and directSourceCurrent() and directVodSearchCarryCurrent(pending, m.sourceGeneration, currentProfileId())
        m.vodSearchFilter = pending.filter
        runSearch(pending.query)
        return
    end if
    first = firstGroupIndex()
    if first > 0 then m.groupsList.jumpToItem = first
    showGroupAt(first, m.directoryMode and not m.top.startSearch)
    if m.top.catalogOnly and m.vodSection <> "" and m.view.Count() > 0
        focusOn(vodResultFocus())
    else
        focusOn(m.groupsList)
    end if
    if m.top.catalogOnly and m.top.startSearch
        m.top.startSearch = false
        openDirectSearchOptions()
    end if
end sub

sub updateSummary()
    if m.cur < 0 or m.cur >= m.sources.Count() then return
    src = m.sources[m.cur]
    total = 0
    for each g in m.groups
        if g.channels <> invalid then total = total + g.channels.Count()
    end for
    txt = ""
    if src.kind = "addon"
        txt = "Add-on Stremio de TV · " + m.groups.Count().ToStr() + " categorias"
    else
        txt = total.ToStr() + " canais em " + m.groups.Count().ToStr() + " categorias"
    end if
    if m.vodMode
        txt = total.ToStr() + " títulos em " + m.groups.Count().ToStr() + " categorias"
        if m.vodPartial = true then txt = txt + " (parcial)"
    end if
    m.summary.text = Left(strOr(src.n), 60) + "   ·   " + txt
    if m.top.catalogOnly
        if m.vodSection <> "" then txt = rokuVodModeLabel() + "   ·   " + cinemaDestinationName(m.vodSection)
        if m.vodSection <> "" and m.vodPartial then txt = txt + "   ·   catálogo parcial"
        m.summary.text = Left(strOr(src.n), 50) + "   ·   " + txt
    end if
    if m.directoryMode
        m.summary.text = cinemaDestinationName(m.vodSection) + "   ·   Categorias a pedido   ·   Pesquisa nos títulos carregados"
    end if
end sub

' ---------- Coluna de categorias ----------

sub renderGroups(focusIdx as integer)
    labels = ["Fontes de TV"]
    if m.top.catalogOnly then labels = ["Listas e conta"]
    m.groupMap = [{ k: "lists" }]
    label = "Pesquisar canal…"
    if m.vodMode then label = "Pesquisar título…"
    if m.directoryMode then label = "Pesquisar carregados…"
    labels.Push(label)
    m.groupMap.Push({ k: "search" })
    if m.vodMode
        labels.Push("Histórico e retoma")
        m.groupMap.Push({ k: "vodHistory" })
        if m.top.catalogOnly
            if cinemaDestinationAllows(m.vodSection, "movie")
                label = "Todos os filmes"
                if m.directoryMode then label = "Filmes carregados"
                labels.Push(label)
                m.groupMap.Push({ k: "vodFilms" })
            end if
            if cinemaDestinationAllows(m.vodSection, "series")
                label = "Todas as séries"
                if m.directoryMode then label = "Séries carregadas"
                labels.Push(label)
                m.groupMap.Push({ k: "vodSeries" })
            end if
        end if
    end if
    favs = getFavs()
    if not m.vodMode and favs.Count() > 0
        labels.Push("Favoritos (" + favs.Count().ToStr() + ")")
        m.groupMap.Push({ k: "fav" })
    end if
    rec = getRecents()
    if not m.vodMode and rec.Count() > 0
        labels.Push("Vistos recentemente")
        m.groupMap.Push({ k: "recent" })
    end if
    locked = adultLocked()
    hidden = 0
    for i = 0 to m.groups.Count() - 1
        g = m.groups[i]
        count = -1
        if type(g.channels) = "roArray"
            if m.top.catalogOnly and m.vodSection <> ""
                count = 0
                for each title in g.channels
                    if cinemaDestinationAllows(m.vodSection, title.mediaType) and (not locked or not isAdultText(strOr(title.name))) then count = count + 1
                end for
            else
                count = g.channels.Count()
            end if
        end if
        allowed = true
        if m.directoryMode then allowed = cinemaDestinationAllows(m.vodSection, g.mediaType)
        if allowed and (count <> 0 or m.directoryMode)
            if locked and isAdultText(strOr(g.title))
                hidden = hidden + 1
            else
                t = cleanText(g.title)
                if m.top.catalogOnly then t = cinemaCategoryLabel(t)
                if count >= 0 then t = t + "  (" + count.ToStr() + ")"
                labels.Push(t)
                m.groupMap.Push({ k: "g", i: i })
            end if
        end if
    end for
    if hidden > 0 and not isKidProfile()
        labels.Push("Conteúdo protegido (" + hidden.ToStr() + " categorias) — PIN")
        m.groupMap.Push({ k: "locked" })
    end if
    m.groupsList.content = labelContent(labels)
    if focusIdx > 0 and focusIdx < labels.Count() then m.groupsList.jumpToItem = focusIdx
end sub

' Primeiro item útil: favoritos, recentes ou a primeira categoria
function firstGroupIndex() as integer
    if m.directoryMode
        for i = 0 to m.groupMap.Count() - 1
            if m.groupMap[i].k = "g" then return i
        end for
        return 0
    end if
    if m.top.catalogOnly and m.vodSection <> ""
        want = "vodFilms"
        if m.vodSection = "series" then want = "vodSeries"
        for i = 0 to m.groupMap.Count() - 1
            if m.groupMap[i].k = want then return i
        end for
        return 0
    end if
    if not m.vodMode and (getFavs().Count() > 0 or getRecents().Count() > 0) then return 2
    for each g in m.groups
        if not adultLocked() or not isAdultText(strOr(g.title))
            if m.top.catalogOnly then return 5
            if m.vodMode then return 3
            return 2
        end if
    end for
    if m.vodMode then return 2
    return 0
end function

function savedChannels(arr as object) as object
    out = []
    for each f in arr
        out.Push({ name: strOr(f.n), url: strOr(f.u), logo: strOr(f.l) })
    end for
    return out
end function

sub showGroupAt(idx as integer, activate = false as boolean)
    if idx < 0 or idx >= m.groupMap.Count() then return
    e = m.groupMap[idx]
    if e.k = "lists" or e.k = "search" or e.k = "locked"
        if m.directoryTask <> invalid
            cancelDirectoryCategory()
            m.status.text = "Escolhe uma categoria para consultar."
        end if
        return
    end if
    key = e.k
    if e.k = "g" then key = "g" + e.i.ToStr()
    if key = m.curGroupKey
        if m.directoryMode and activate and e.k = "g"
            if m.directoryTask <> invalid
                m.directoryPending.enter = true
            else if m.groups[e.i].channels = invalid
                requestDirectoryCategory(e.i)
            end if
        end if
        return
    end if
    resetSearchScan()
    cancelDirectoryCategory()
    cancelDirectEpisodeLookup()
    m.episodeParent = []
    m.episodeTitle = ""
    m.episodeGroupKey = ""
    m.episodeXtreamId = ""
    m.episodePending = invalid
    m.curGroupKey = key
    m.status.text = ""
    if m.top.catalogOnly then updateSummary()
    if e.k = "fav"
        showChannels(savedChannels(getFavs()))
    else if e.k = "recent"
        showChannels(savedChannels(getRecents()))
    else if e.k = "vodHistory"
        showChannels(directHistoryTitles())
        if m.view.Count() = 0 then m.status.text = "Ainda não há histórico desta fonte neste perfil."
    else if e.k = "vodFilms" or e.k = "vodSeries"
        filter = "movie"
        if e.k = "vodSeries" then filter = "series"
        showChannels(vodTitlesInScope("", filter))
        if m.view.Count() = 0
            m.status.text = "Não há títulos deste tipo nesta fonte."
            if m.vodPartial then m.status.text = "A lista está incompleta. Ainda não foi possível confirmar títulos deste tipo."
        end if
    else
        g = m.groups[e.i]
        if g.channels <> invalid
            showChannels(g.channels)
            if m.directoryMode and g.partial = true then m.status.text = "Categoria parcial · * para outras opções."
        else if m.directoryMode
            showChannels([])
            m.status.text = "Carregar «" + cleanText(g.title) + "» com OK ou →."
            if activate then requestDirectoryCategory(e.i)
        else
            ' categoria de add-on: carrega só quando é escolhida
            m.channelsList.content = invalid
            m.view = []
            drawLiveCinema(invalid)
            m.status.text = "A carregar canais de «" + cleanText(g.title) + "»…"
            m.loadingGroup = e.i
            m.groupTask = startAddonTask({ kind: "tvcatalog", url: g.url }, "onGroupLoaded")
        end if
    end if
end sub

sub onGroupLoaded_x(event as object)
    if m.groupTask = invalid or not event.getRoSGNode().isSameNode(m.groupTask) then return
    res = event.getData()
    i = m.loadingGroup
    if i < 0 or i >= m.groups.Count() then return
    g = m.groups[i]
    g.channels = res.channels
    if g.channels = invalid then g.channels = []
    m.groups[i] = g
    if m.curGroupKey = "g" + i.ToStr()
        if g.channels.Count() = 0
            m.status.text = "Esta categoria não tem canais (ou o add-on não respondeu)."
        else
            m.status.text = ""
        end if
        showChannels(g.channels)
    end if
end sub
sub onGroupLoaded(event as object)
    try
        onGroupLoaded_x(event)
    catch e
        reportCrash("IptvScreen.onGroupLoaded", e)
    end try
end sub

sub showChannels(list as object, page = 0 as integer)
    m.rawView = list
    locked = adultLocked()
    hideOff = cfgRead("hideOffline", "0") = "1"
    view = []
    total = 0
    for each ch in list
        ok = true
        if locked and (isAdultText(strOr(ch.name)) or isAdultText(strOr(ch.searchGroup))) then ok = false
        if m.top.catalogOnly and m.episodeTitle = "" and not cinemaDestinationAllows(m.vodSection, ch.mediaType) then ok = false
        if not m.vodMode and hideOff and m.offline.DoesExist(strOr(ch.url)) then ok = false
        if ok
            total = total + 1
            ' listas enormes: desenhar milhares de linhas bloqueia a TV — mostra as primeiras 1500
            if m.vodMode or view.Count() < 1500 then view.Push(ch)
        end if
    end for
    if m.vodMode
        updateVodHeading()
        m.vodFiltered = view
        size = cinemaVodPageSize(m.top.catalogOnly, m.episodeTitle <> "")
        m.vodPage = page
        if m.vodPage < 0 then m.vodPage = 0
        if m.vodPage * size >= view.Count() then m.vodPage = 0
        first = m.vodPage * size
        last = first + size - 1
        if last >= view.Count() then last = view.Count() - 1
        view = []
        if first <= last
            for i = first to last
                view.Push(m.vodFiltered[i])
            end for
        end if
        pages = Int((total + size - 1) / size)
        if pages = 0 then pages = 1
        footer = "Página " + (m.vodPage + 1).ToStr() + "/" + pages.ToStr() + "   ·   " + total.ToStr()
        if m.episodeTitle <> "" then footer = footer + " episódios" else footer = footer + " títulos"
        if pages > 1 then footer = footer + "   ·   << / >> páginas"
        if m.top.catalogOnly then m.top.findNode("hint").text = footer + "   ·   * opções" else m.top.findNode("hint").text = footer + "   ·   * listas"
    else if total > view.Count()
        m.status.text = "A mostrar " + view.Count().ToStr() + " de " + total.ToStr() + " canais — usa «Pesquisar canal…» para os outros."
    end if
    m.view = view
    favSet = {}
    for each f in getFavs()
        favSet[strOr(f.u)] = true
    end for
    root = CreateObject("roSGNode", "ContentNode")
    history = []
    if m.vodMode then history = directHistoryRows()
    instant = cfgRead("reduceMotion", "0") = "1"
    for each ch in view
        c = root.createChild("ContentNode")
        if m.top.catalogOnly then c.addFields({ vodInstant: instant })
        if not m.top.catalogOnly and m.liveCinema.visible then c.addFields({ cinemaCompact: true })
        t = cleanText(ch.name)
        if ch.num <> invalid and ch.num > 0 then t = ch.num.ToStr() + "   " + t
        c.title = t
        c.HDPosterUrl = strOr(ch.logo)
        if m.vodMode
            c.description = "Reprodução direta"
            if ch.seriesId <> invalid or ch.directEpisodes <> invalid then c.description = "Abrir episódios"
            groupKey = strOr(ch.directKey)
            if m.episodeTitle <> "" then groupKey = m.episodeGroupKey
            record = directHistoryFind(history, m.directSourceKey, groupKey)
            if record <> invalid
                if m.episodeTitle = "" or record.v = strOr(ch.directKey)
                    if record.done
                        c.description = "Visto"
                        if ch.seriesId <> invalid or ch.directEpisodes <> invalid then c.description = "Último episódio visto"
                    else
                        c.description = "Retomar · " + formatTime(Int(record.t))
                    end if
                end if
            end if
        else
            c.description = nowText(ch)
        end if
        if favSet.DoesExist(strOr(ch.url)) then c.shortDescriptionLine2 = "fav"
        if m.offline.DoesExist(strOr(ch.url)) then c.shortDescriptionLine1 = "off"
    end for
    if m.top.catalogOnly
        showCinemaResults(root)
    else
        m.channelsList.content = root
    end if
    m.epgLabel.text = ""
    if not m.vodMode
        if m.view.Count() > 0 then drawLiveCinema(m.view[0]) else drawLiveCinema(invalid)
        loadXmlGuideForView()
    end if
end sub

' ---------- Guia de programação (EPG) ----------

function hhmm(secs as longinteger) as string
    d = CreateObject("roDateTime")
    d.FromSeconds(secs)
    d.ToLocalTime()
    h = d.GetHours()
    mi = d.GetMinutes()
    hs = h.ToStr()
    if h < 10 then hs = "0" + hs
    ms = mi.ToStr()
    if mi < 10 then ms = "0" + ms
    return hs + ":" + ms
end function

' Dados Xtream a partir do URL do canal (/live/utilizador/senha/ID.m3u8)
function xtreamInfo(url as string) as dynamic
    return liveGuideXtreamParts(url)
end function

function programmesFor(ch as object) as dynamic
    url = strOr(ch.url)
    tid = strOr(ch.tid)
    if tid <> "" and m.xmlGuide.DoesExist(tid) then return m.xmlGuide[tid]
    entry = m.epgCache[url]
    if entry <> invalid and entry.until > nowEpoch() then return entry.items
    return invalid
end function

function nowText(ch as object) as string
    progs = programmesFor(ch)
    if progs = invalid then return ""
    guide = liveGuideAt(progs, nowEpoch())
    t = ""
    if guide.current <> invalid then t = "Agora: " + cleanText(guide.current.t)
    if guide.following <> invalid
        if t <> "" then t = t + "   ·   "
        t = t + "A seguir: " + hhmm(guide.following.s) + " " + cleanText(guide.following.t)
    end if
    return t
end function

sub resetGuide()
    if m.xmlTask <> invalid then m.xmlTask.unobserveField("result")
    if m.epgTask <> invalid then m.epgTask.unobserveField("result")
    m.xmlTask = invalid
    m.epgTask = invalid
    m.epgCache = {}
    m.epgCache.SetModeCaseSensitive()
    m.epgTimer.control = "stop"
    m.epgUrl = ""
    m.xmlGuide = {}
    m.xmlGuide.SetModeCaseSensitive()
    m.xmlLoaded = {}
    m.xmlLoaded.SetModeCaseSensitive()
    m.xmlRetryAfter = 0
    m.epgLabel.text = ""
end sub

sub loadXmlGuideForView()
    if m.epgUrl = "" or m.curGroupKey = "" or m.xmlTask <> invalid then return
    now = nowEpoch()
    if now < m.xmlRetryAfter then return
    ids = []
    seen = {}
    seen.SetModeCaseSensitive()
    archiveIds = {}
    archiveIds.SetModeCaseSensitive()
    first = m.channelsList.itemFocused
    if m.gridOn then
        first = m.gridTop
    else
        first = first - 10
    end if
    if first < 0 then first = 0
    for i = first to m.view.Count() - 1
        tid = strOr(m.view[i].tid)
        if tid <> "" and not seen.DoesExist(tid) and numOr(m.xmlLoaded[tid], 0) <= now
            ids.Push(tid)
            seen[tid] = true
            if ids.Count() = 300 then exit for
        end if
    end for
    if ids.Count() = 0 then return
    for each channel in m.view
        tid = strOr(channel.tid)
        if channel.archive <> invalid and seen.DoesExist(tid) then archiveIds[tid] = true
    end for
    m.xmlRequestIds = ids
    m.xmlRequestGroup = m.curGroupKey
    m.xmlTask = startAddonTask({ kind: "epgxml", url: m.epgUrl, ids: ids, archiveIds: archiveIds }, "onXmlGuide")
end sub

sub onXmlGuide_x(event as object)
    if m.xmlTask = invalid or not event.getRoSGNode().isSameNode(m.xmlTask) then return
    res = event.getData()
    m.xmlTask = invalid
    if res = invalid or not res.ok
        m.xmlRetryAfter = nowEpoch() + 30
        logEvent("EPG: falhou a consulta XMLTV")
        return
    end if
    expiry = nowEpoch() + 900
    for each id in m.xmlRequestIds
        m.xmlLoaded[id] = expiry
        if res.guide.DoesExist(id)
            m.xmlGuide[id] = res.guide[id]
        else
            m.xmlGuide.Delete(id)
        end if
    end for
    annotateView()
    idx = m.channelsList.itemFocused
    if idx >= 0 and idx < m.view.Count() then showEpgPanel(m.view[idx])
    if m.gridOn then renderGrid()
    if m.xmlRequestGroup <> m.curGroupKey then loadXmlGuideForView()
end sub
sub onXmlGuide(event as object)
    try
        onXmlGuide_x(event)
    catch e
        reportCrash("IptvScreen.onXmlGuide", e)
    end try
end sub

' Atualiza a linha "Agora:" dos canais visíveis sem refazer a lista
sub annotateView()
    root = m.channelsList.content
    if root = invalid then return
    for i = 0 to m.view.Count() - 1
        node = root.getChild(i)
        if node <> invalid then node.description = nowText(m.view[i])
    end for
end sub

sub scheduleGuideRefresh()
    m.epgTimer.control = "stop"
    m.epgTimer.control = "start"
end sub

sub onChannelFocused_x()
    if not m.vodMode
        idx = m.channelsList.itemFocused
        if idx >= 0 and idx < m.view.Count()
            drawLiveCinema(m.view[idx])
        else
            drawLiveCinema(invalid)
        end if
        scheduleGuideRefresh()
    end if
end sub
sub onChannelFocused()
    try
        onChannelFocused_x()
    catch e
        reportCrash("IptvScreen.onChannelFocused", e)
    end try
end sub

function guideChannelIndex() as integer
    if m.gridOn then return m.gridRow
    return m.channelsList.itemFocused
end function

sub updateEpg_x()
    if m.vodMode then return
    idx = guideChannelIndex()
    if idx < 0 or idx >= m.view.Count() then return
    loadXmlGuideForView()
    ch = m.view[idx]
    showEpgPanel(ch)
    if m.epgTask <> invalid or programmesFor(ch) <> invalid then return
    url = strOr(ch.url)
    entry = m.epgCache[url]
    if entry <> invalid and entry.until > nowEpoch() then return
    xi = xtreamInfo(url)
    if xi = invalid then return
    m.epgFor = url
    api = xi.server + "/player_api.php?username=" + urlEnc(xi.user) + "&password=" + urlEnc(xi.pass)
    api = api + "&action=get_short_epg&stream_id=" + urlEnc(xi.id) + "&limit=8"
    m.epgTask = startAddonTask({ kind: "epgxtream", url: api }, "onXtreamEpg")
    if m.gridOn then renderGrid()
end sub
sub updateEpg()
    try
        updateEpg_x()
    catch e
        reportCrash("IptvScreen.updateEpg", e)
    end try
end sub

sub onXtreamEpg_x(event as object)
    if m.epgTask = invalid or not event.getRoSGNode().isSameNode(m.epgTask) then return
    res = event.getData()
    url = m.epgFor
    m.epgTask = invalid
    if res <> invalid and res.ok
        m.epgCache[url] = { items: res.items, until: nowEpoch() + 900 }
        annotateView()
    else
        m.epgCache[url] = { items: invalid, until: nowEpoch() + 30 }
    end if
    idx = guideChannelIndex()
    if idx >= 0 and idx < m.view.Count()
        showEpgPanel(m.view[idx])
        if strOr(m.view[idx].url) <> url then scheduleGuideRefresh()
    end if
    if m.gridOn then renderGrid()
end sub
sub onXtreamEpg(event as object)
    try
        onXtreamEpg_x(event)
    catch e
        reportCrash("IptvScreen.onXtreamEpg", e)
    end try
end sub

sub showEpgPanel(ch as object)
    drawLiveCinema(ch)
    t = nowText(ch)
    if t = ""
        m.epgLabel.text = ""
    else
        m.epgLabel.text = cleanText(ch.name) + "   —   " + t
    end if
end sub

sub openGuideMenu()
    idx = m.channelsList.itemFocused
    if idx < 0 or idx >= m.view.Count() then return
    ch = m.view[idx]
    progs = programmesFor(ch)
    if progs = invalid or progs.Count() = 0
        showMessage(cleanText(ch.name), "Sem guia de programação para este canal. Funciona com contas Xtream e com listas que tenham guia EPG (XMLTV sem .gz) — podes indicar o URL do guia ao adicionar a lista pelo telemóvel.")
        return
    end if
    items = []
    now = nowEpoch()
    for each pr in progs
        if pr.e > now
            mark = ""
            if pr.s <= now then mark = "AGORA  "
            items.Push(mark + hhmm(pr.s) + "–" + hhmm(pr.e) + "   " + cleanText(pr.t))
        end if
    end for
    m.menuActions = []
    for each x in items
        m.menuActions.Push("none")
    end for
    openMenu(m.menu, "guide", "Programação · " + cleanText(ch.name), items, 0)
end sub

sub onGroupFocused_x()
    showGroupAt(m.groupsList.itemFocused)
end sub
sub onGroupFocused()
    try
        onGroupFocused_x()
    catch e
        reportCrash("IptvScreen.onGroupFocused", e)
    end try
end sub

sub onGroupSelected_x()
    idx = m.groupsList.itemSelected
    if idx < 0 or idx >= m.groupMap.Count() then return
    e = m.groupMap[idx]
    if e.k = "lists"
        openListsMenu()
    else if e.k = "locked"
        askPin()
    else if e.k = "search"
        if m.top.catalogOnly
            openDirectSearchOptions()
        else if m.vodMode
            askText("Pesquisar título", "Nome do filme ou série", "", "search")
        else
            askText("Pesquisar canal", "Nome (ou parte do nome) do canal", "", "search")
        end if
    else
        if e.k = "vodHistory" then m.curGroupKey = ""
        showGroupAt(idx, true)
        if m.view.Count() > 0 then focusOn(vodResultFocus())
    end if
end sub
sub onGroupSelected()
    try
        onGroupSelected_x()
    catch e
        reportCrash("IptvScreen.onGroupSelected", e)
    end try
end sub

sub updateVodHeading()
    label = "FILMES E SÉRIES"
    if m.vodSection = "movie" then label = "FILMES"
    if m.vodSection = "series" then label = "SÉRIES"
    if m.episodeTitle <> ""
        label = "EPISÓDIOS · " + cleanText(m.episodeTitle)
    else if m.curGroupKey = "search"
        filterLabel = "Todos"
        if m.vodSearchFilter = "movie" then filterLabel = "Filmes"
        if m.vodSearchFilter = "series" then filterLabel = "Séries"
        label = "PESQUISA · " + filterLabel + " · «" + m.vodQuery + "»"
    else if m.curGroupKey = "vodFilms"
        label = "TODOS OS FILMES"
        if m.directoryMode then label = "FILMES CARREGADOS"
    else if m.curGroupKey = "vodSeries"
        label = "TODAS AS SÉRIES"
        if m.directoryMode then label = "SÉRIES CARREGADAS"
    else if m.curGroupKey = "vodHistory"
        label = "HISTÓRICO DESTA FONTE"
    else if Left(m.curGroupKey, 1) = "g"
        groupIndex = Int(Val(Mid(m.curGroupKey, 2)))
        if groupIndex >= 0 and groupIndex < m.groups.Count() then label = cinemaCategoryLabel(cleanText(m.groups[groupIndex].title))
    end if
    m.viewHeading.text = Left(label, 86)
end sub

sub openDirectSearchOptions()
    if not directSourceCurrent()
        invalidateDirectView()
        return
    end if
    if m.vodSection <> ""
        m.pendingSearchFilter = m.vodSection
        m.searchDialogGeneration = m.sourceGeneration
        askText("Pesquisar " + LCase(cinemaDestinationName(m.vodSection)), "Apenas na fonte selecionada", m.vodQuery, "vodSearch")
        return
    end if
    labels = ["Todos os títulos", "Só filmes", "Só séries"]
    selected = 0
    if m.vodSearchFilter = "movie" then selected = 1
    if m.vodSearchFilter = "series" then selected = 2
    if m.vodQuery <> ""
        labels.Push("Limpar pesquisa")
        if m.directoryMode then labels.Push("Ampliar ao índice geral")
    end if
    openMenu(m.menu, "vodSearch", "Pesquisar nesta fonte", labels, selected)
end sub

function vodTitlesInScope(query as string, filter as string) as object
    matches = []
    seen = {}
    tokens = directVodSearchText(Left(query, 120)).Split(" ")
    nonAscii = CreateObject("roRegex", "[^ -~]", "")
    locked = adultLocked()
    for each group in catalogueSearchGroups()
        if type(group.channels) = "roArray" and (not locked or not isAdultText(strOr(group.title)))
            for each title in group.channels
                kind = strOr(title.mediaType)
                if cinemaDestinationAllows(m.vodSection, kind) and (filter = "all" or kind = filter)
                    id = directVodSearchIdentity(kind, strOr(title.directKey))
                    name = strOr(title.name)
                    if id <> "" and not seen.DoesExist(id) and (not locked or not isAdultText(name)) and directVodSearchMatches(name, tokens, nonAscii)
                        seen[id] = true
                        item = {}
                        for each field in title
                            item[field] = title[field]
                        end for
                        item.searchGroup = strOr(group.title)
                        matches.Push(item)
                    end if
                end if
            end for
        end if
    end for
    return matches
end function

sub runSearch(q as string)
    resetSearchScan()
    cancelDirectoryCategory()
    if m.vodMode and not directSourceCurrent()
        invalidateDirectView()
        return
    end if
    ql = LCase(q)
    found = []
    if m.top.catalogOnly
        m.vodQuery = Left(q, 120)
        found = vodTitlesInScope(m.vodQuery, m.vodSearchFilter)
    else
        for each g in m.groups
            if g.channels <> invalid and (not adultLocked() or not isAdultText(strOr(g.title)))
                for each ch in g.channels
                    if (m.vodMode or found.Count() < 300) and Instr(1, LCase(strOr(ch.name)), ql) > 0 then found.Push(ch)
                end for
            end if
        end for
    end if
    cancelDirectEpisodeLookup()
    m.episodeTitle = ""
    m.episodeGroupKey = ""
    m.episodeXtreamId = ""
    m.episodePending = invalid
    m.curGroupKey = "search"
    showChannels(found)
    if found.Count() = 0
        m.status.text = "Nenhum canal com «" + q + "» nesta fonte."
        if m.vodMode then m.status.text = "Nenhum título com «" + q + "» nesta fonte."
        if m.directoryMode then m.status.text = "Nenhum resultado nos títulos carregados. Usa * para ampliar esta pesquisa ao índice geral."
        if m.vodMode and m.vodPartial and not m.directoryMode then m.status.text = "Nenhum resultado no índice recebido. O fornecedor devolveu um catálogo parcial."
        if m.cur >= 0 and m.sources[m.cur].kind = "addon" then m.status.text = m.status.text + Chr(10) + "(Nos add-ons, só procura nas categorias já abertas.)"
    else
        m.status.text = ""
        unit = " canais encontrados"
        if m.vodMode then unit = " títulos encontrados"
        m.summary.text = found.Count().ToStr() + unit + " para «" + q + "»"
        if m.directoryMode then m.summary.text = m.summary.text + " · apenas categorias carregadas"
        if m.vodMode and m.vodPartial and not m.directoryMode then m.summary.text = m.summary.text + " · índice parcial"
        focusOn(vodResultFocus())
    end if
end sub

sub onChannelSelected_x()
    playChannelAt(m.channelsList.itemSelected)
end sub

sub playChannelAt(idx as integer)
    if idx < 0 or idx >= m.view.Count() then return
    ch = m.view[idx]
    if m.top.catalogOnly and m.episodeTitle = "" and rokuDirectOnly()
        publishVodTitle(idx, true)
        return
    end if
    if m.top.catalogOnly and m.episodeTitle = "" then m.cinemaEpisodeArt = strOr(ch.logo)
    if m.vodMode
        if not directSourceCurrent()
            invalidateDirectView()
            return
        end if
        if adultLocked() and isAdultText(strOr(ch.name)) then return
        if ch.directEpisodes <> invalid and type(ch.directEpisodes) = "roArray"
            m.episodeParent = m.rawView
            m.episodeParentPage = m.vodPage
            m.episodeParentIndex = idx
            m.episodeTitle = strOr(ch.name)
            m.episodeGroupKey = strOr(ch.directKey)
            m.episodeXtreamId = strOr(ch.seriesId)
            showChannels(ch.directEpisodes)
            focusDirectEpisode()
            focusOn(m.channelsList)
        else if ch.seriesId <> invalid
            m.episodeParent = m.rawView
            m.episodeParentPage = m.vodPage
            m.episodeParentIndex = idx
            cancelDirectEpisodeLookup()
            m.episodeTitle = ""
            m.episodeGroupKey = ""
            m.episodeXtreamId = ""
            m.episodePending = { title: strOr(ch.name), key: strOr(ch.directKey), xtreamId: strOr(ch.seriesId) }
            if m.top.catalogOnly
                m.cinemaDesc.text = "A carregar episódios desta série…"
            else
                m.status.text = "A carregar episódios…"
            end if
            m.episodeTask = startAddonTask({ kind: "directepisodes", url: m.sources[m.cur].u, seriesId: ch.seriesId }, "onDirectEpisodes")
        else if strOr(ch.url) <> ""
            cancelDirectEpisodeLookup()
            query = strOr(ch.name)
            if m.episodeTitle <> "" then query = m.episodeTitle + " " + strOr(ch.marker)
            eps = []
            epIndex = -1
            if m.episodeTitle <> ""
                for each item in m.vodFiltered
                    if strOr(item.url) <> ""
                        if item.url = ch.url then epIndex = eps.Count()
                        eps.Push({ url: item.url, key: strOr(item.directKey), label: strOr(item.marker), title: m.episodeTitle + " " + strOr(item.marker) })
                    end if
                end for
            end if
            mediaType = strOr(ch.mediaType)
            if mediaType = "" then mediaType = "movie"
            groupKey = strOr(ch.directKey)
            if m.episodeTitle <> "" then groupKey = m.episodeGroupKey
            m.top.playRequest = { url: ch.url, title: query, format: guessStreamFormat(ch.url, ""), headers: [], kind: "vod", subtitles: [], autoSubFind: true, subQuery: query, metaId: "", videoId: "", metaType: mediaType, metaName: m.episodeTitle, directVod: true, directSource: m.sources[m.cur].u, directProfile: currentProfileId(), directSourceKey: m.directSourceKey, directGroupKey: groupKey, directVideoKey: strOr(ch.directKey), xtreamTitleId: m.episodeXtreamId, episodes: eps, epIndex: epIndex }
        end if
        return
    end if
    addRecent(ch)
    if isVodUrl(strOr(ch.url))
        m.top.playRequest = { url: ch.url, title: ch.name, format: guessStreamFormat(ch.url, ""), headers: [], kind: "vod", subtitles: [], autoSubFind: true, subQuery: ch.name, metaId: "", videoId: "" }
        return
    end if
    m.top.playRequest = {
        url: ch.url,
        title: ch.name,
        format: guessStreamFormat(ch.url, ""),
        headers: [],
        kind: "live",
        channels: playerChannels(m.view, idx),
        chIndex: idx,
        epgNow: nowText(ch)
    }
end sub

function playerChannels(channels as object, selected as integer) as object
    out = []
    now = nowEpoch()
    for each ch in channels
        i = out.Count()
        item = { name: ch.name, url: ch.url }
        if i < 400 or Abs(i - selected) < 12
            guide = liveGuideSlice(programmesFor(ch), now)
            if guide.Count() > 0 then item.guide = guide
        end if
        out.Push(item)
    end for
    return out
end function
sub onChannelSelected()
    try
        onChannelSelected_x()
    catch e
        reportCrash("IptvScreen.onChannelSelected", e)
    end try
end sub

sub toggleFavorite()
    idx = m.channelsList.itemFocused
    if idx < 0 or idx >= m.view.Count() then return
    ch = m.view[idx]
    hadFavs = getFavs().Count() > 0
    isFav = toggleFav(ch)
    hasFavs = getFavs().Count() > 0
    node = m.channelsList.content.getChild(idx)
    if node <> invalid
        if isFav
            node.shortDescriptionLine2 = "fav"
        else
            node.shortDescriptionLine2 = ""
        end if
    end if
    g = m.groupsList.itemFocused
    if hasFavs and not hadFavs and g >= 2 then g = g + 1
    if hadFavs and not hasFavs and g > 2 then g = g - 1
    renderGroups(g)
    if m.curGroupKey = "fav"
        showChannels(savedChannels(getFavs()))
        if m.view.Count() = 0
            m.curGroupKey = ""
            focusOn(m.groupsList)
        end if
    end if
end sub

' ---------- Menus ----------

sub openListsMenu()
    m.menuActions = []
    items = []
    for i = 0 to m.sources.Count() - 1
        mark = "   "
        if i = m.cur then mark = "> "
        items.Push(mark + m.sources[i].n)
        m.menuActions.Push("src" + i.ToStr())
    end for
    if m.top.catalogOnly
        if m.cur >= 0
            if m.directoryMode
                if m.curGroupKey = "search" and Len(m.vodQuery.Trim()) >= 2
                    if m.searchScanTask <> invalid
                        items.Push("Interromper pesquisa por categorias")
                        m.menuActions.Push("scanCancel")
                    else
                        items.Push("Pesquisar mais categorias (até 3)")
                        m.menuActions.Push("scanCategories")
                    end if
                end if
                label = "Consultar índice geral para pesquisa"
                if m.vodQuery <> "" then label = "Ampliar a pesquisa ao índice geral"
                items.Push(label)
                m.menuActions.Push("fullIndex")
            else if m.vodPartial and rokuVodMode() = "xtream"
                items.Push("Navegar por categorias a pedido")
                m.menuActions.Push("directory")
            end if
            if m.vodFiltered.Count() > cinemaVodPageSize(true, m.episodeTitle <> "")
                items.Push("Ir para página…")
                m.menuActions.Push("vodPage")
            end if
            items.Push("Recarregar catálogo")
            m.menuActions.Push("reload")
        end if
        if items.Count() = 0
            items.Push("Adiciona uma lista compatível em TV ao vivo")
            m.menuActions.Push("none")
        end if
        openMenu(m.menu, "lists", "Opções do catálogo", items, 0)
        return
    end if
    if m.waitingTv
        items.Push("   (a procurar add-ons de TV…)")
        m.menuActions.Push("none")
    end if
    if m.cur >= 0 and m.cur < m.sources.Count() and m.sources[m.cur].kind = "m3u" and not isKidProfile()
        label = "Filmes e séries desta lista"
        if m.vodMode then label = "Voltar aos canais ao vivo"
        items.Push(label)
        m.menuActions.Push("toggleVod")
    end if
    items.Push("+ Bases públicas gratuitas (iptv-org, Free-TV)")
    m.menuActions.Push("public")
    items.Push("+ Add-ons de TV do Stremio (diretório)")
    m.menuActions.Push("tvdir")
    items.Push("+ Adicionar lista M3U (URL)")
    m.menuActions.Push("m3u")
    items.Push("+ Adicionar conta Xtream Codes")
    m.menuActions.Push("xtream")
    if m.cur >= 0 and m.cur < m.sources.Count()
        items.Push("- Remover a fonte atual")
        m.menuActions.Push("remove")
        items.Push("Recarregar a fonte atual")
        m.menuActions.Push("reload")
    end if
    start = m.cur
    if start < 0 then start = 0
    openMenu(m.menu, "lists", "Listas e add-ons de TV", items, start)
end sub

sub openPublicMenu()
    m.publicSources = publicIptvSources()
    items = []
    for each s in m.publicSources
        items.Push(s.n)
    end for
    openMenu(m.menu, "public", "Bases públicas (canais gratuitos)", items, 0)
end sub

sub openTvDirMenu()
    m.tvDir = tvAddonDirectory()
    items = []
    for each s in m.tvDir
        items.Push(s.n)
    end for
    items.Push("Outro add-on: colar o URL do manifest.json")
    openMenu(m.menu, "tvdir", "Add-ons de TV do Stremio", items, 0)
end sub

sub closeMenu_x()
    m.menu.visible = false
    m.focusTarget.setFocus(true)
end sub
sub closeMenu()
    try
        closeMenu_x()
    catch e
        reportCrash("IptvScreen.closeMenu", e)
    end try
end sub

sub addM3uList(name as string, url as string)
    lists = getIptvLists()
    found = false
    for each l in lists
        if strOr(l.u) = url then found = true
    end for
    if not found
        lists.Push({ n: name, u: url })
        setIptvLists(lists)
    end if
    rebuildSources()
    selectSource(sourceIndex(url))
end sub

sub addTvAddon(url as string)
    base = normalizeAddonUrl(url)
    list = getUserAddons()
    found = false
    for each a in list
        if a = base then found = true
    end for
    if not found
        list.Push(base)
        setUserAddons(list)
    end if
    m.pendingKey = "addon:" + base
    m.waitingTv = true
    m.status.text = "A ler o add-on…"
    scanTvAddons()
end sub

sub removeCurrent()
    src = m.sources[m.cur]
    if src.kind = "m3u"
        out = []
        for each l in getIptvLists()
            if strOr(l.u) <> src.u then out.Push(l)
        end for
        setIptvLists(out)
    else
        mine = getUserAddons()
        out = []
        wasLocal = false
        for each a in mine
            if a = src.base
                wasLocal = true
            else
                out.Push(a)
            end if
        end for
        if not wasLocal
            showMessage("Add-on da conta Stremio", "Este add-on vem da tua conta Stremio. Remove-o na app ou no site do Stremio e ele desaparece daqui na próxima sincronização.")
            return
        end if
        setUserAddons(out)
        tv = []
        for each t in m.tvSources
            if t.base <> src.base then tv.Push(t)
        end for
        m.tvSources = tv
    end if
    rebuildSources()
    m.cur = -1
    if m.sources.Count() > 0
        selectSource(0)
    else
        showEmpty()
    end if
end sub

sub openChannelMenu()
    idx = m.channelsList.itemFocused
    if idx < 0 or idx >= m.view.Count() then return
    ch = m.view[idx]
    m.menuActions = []
    items = []
    isFav = false
    for each f in getFavs()
        if strOr(f.u) = strOr(ch.url) then isFav = true
    end for
    if m.curGroupKey = "fav"
        items.Push("Mover para cima")
        m.menuActions.Push("favUp")
        items.Push("Mover para baixo")
        m.menuActions.Push("favDown")
        items.Push("Mover para o topo")
        m.menuActions.Push("favTop")
    end if
    if isFav
        items.Push("Remover dos favoritos")
    else
        items.Push("Adicionar aos favoritos")
    end if
    m.menuActions.Push("fav")
    items.Push("Guia TV em grelha (todos os canais)")
    m.menuActions.Push("grid")
    items.Push("Ver programação (guia)")
    m.menuActions.Push("guide")
    items.Push("Ir para o canal n.º…")
    m.menuActions.Push("goto")
    items.Push("Verificar canais desta categoria (online/offline)")
    m.menuActions.Push("check")
    hideOff = "Não"
    if cfgRead("hideOffline", "0") = "1" then hideOff = "Sim"
    items.Push("Esconder canais offline: " + hideOff)
    m.menuActions.Push("hideOff")
    items.Push("Fechar")
    m.menuActions.Push("none")
    openMenu(m.menu, "channel", cleanText(ch.name), items, 0)
end sub

sub checkChannels()
    list = m.rawView
    if list = invalid or list.Count() = 0 then return
    urls = []
    m.checkUrls = []
    for each ch in list
        u = strOr(ch.url)
        if LCase(Left(u, 4)) = "http" and urls.Count() < 400
            urls.Push(u)
            m.checkUrls.Push(u)
        end if
    end for
    if urls.Count() = 0
        showMessage("Verificar canais", "Os canais desta fonte vêm de um add-on e não podem ser verificados antecipadamente.")
        return
    end if
    m.status.text = "A verificar " + urls.Count().ToStr() + " canais… (até 25 s)"
    m.checkTask = startAddonTask({ kind: "alive", urls: urls }, "onChecked")
end sub

sub onChecked_x(event as object)
    res = event.getData()
    dead = 0
    for i = 0 to m.checkUrls.Count() - 1
        if res.alive[i] = true
            if m.offline.DoesExist(m.checkUrls[i]) then m.offline.Delete(m.checkUrls[i])
        else
            m.offline[m.checkUrls[i]] = true
            dead = dead + 1
        end if
    end for
    m.status.text = ""
    showChannels(m.rawView)
    showMessage("Verificar canais", dead.ToStr() + " de " + m.checkUrls.Count().ToStr() + " canais não responderam e foram marcados OFF. Podes escondê-los com «Esconder canais offline» no menu *.")
end sub
sub onChecked(event as object)
    try
        onChecked_x(event)
    catch e
        reportCrash("IptvScreen.onChecked", e)
    end try
end sub

sub gotoNumber(n as integer)
    for each g in m.groups
        if g.channels <> invalid
            for i = 0 to g.channels.Count() - 1
                ch = g.channels[i]
                if ch.num <> invalid and ch.num = n
                    ' o número não pode contornar o PIN dos canais adultos
                    if adultLocked() and (isAdultText(strOr(ch.name)) or isAdultText(strOr(g.title)))
                        showMessage("Canal n.º " + n.ToStr(), "Este canal está protegido pelo PIN parental.")
                        return
                    end if
                    addRecent(ch)
                    m.top.playRequest = { url: ch.url, title: ch.name, format: guessStreamFormat(ch.url, ""), headers: [], kind: "live", channels: playerChannels(g.channels, i), chIndex: i, epgNow: nowText(ch) }
                    return
                end if
            end for
        end if
    end for
    showMessage("Canal n.º " + n.ToStr(), "Não há nenhum canal com esse número nesta lista.")
end sub

sub askPin()
    pin = parentalPin()
    if pin = ""
        showMessage("Controlo parental", "Define primeiro um PIN em Definições → Controlo parental.")
        return
    end if
    dlg = CreateObject("roSGNode", "StandardPinPadDialog")
    dlg.title = "Conteúdo protegido"
    dlg.message = ["Introduz o PIN parental"]
    dlg.buttons = ["OK", "Cancelar"]
    dlg.observeFieldScoped("buttonSelected", "onPinDone")
    m.pinDlg = dlg
    m.top.getScene().dialog = dlg
end sub

sub onPinDone_x()
    dlg = m.pinDlg
    ok = dlg.buttonSelected = 0 and dlg.pin = parentalPin()
    wrong = dlg.buttonSelected = 0 and not ok
    dlg.close = true
    if ok
        if not m.global.hasField("pinOk") then m.global.addField("pinOk", "boolean", false)
        m.global.pinOk = true
        renderGroups(m.groupsList.itemFocused)
    else if wrong
        showMessage("Controlo parental", "PIN errado.")
    end if
end sub
sub onPinDone()
    try
        onPinDone_x()
    catch e
        reportCrash("IptvScreen.onPinDone", e)
    end try
end sub

sub onMenuSelected_x()
    id = m.menu.menuId
    idx = m.menu.selected
    if id = "vodSearch"
        closeMenu()
        if not directSourceCurrent()
            invalidateDirectView()
            return
        end if
        if idx = 4 and m.directoryMode and m.vodQuery <> ""
            selectSource(m.cur, true, { query: m.vodQuery, filter: m.vodSearchFilter })
        else if idx = 3 and m.vodQuery <> ""
            m.vodQuery = ""
            m.vodSearchFilter = "all"
            m.curGroupKey = ""
            first = firstGroupIndex()
            renderGroups(first)
            updateSummary()
            showGroupAt(first)
            focusOn(m.groupsList)
        else if idx >= 0 and idx <= 2
            m.pendingSearchFilter = catalogueSearchFilter(idx)
            m.searchDialogGeneration = m.sourceGeneration
            labels = ["Todos os títulos", "Só filmes", "Só séries"]
            askText("Pesquisar nesta fonte", labels[idx], m.vodQuery, "vodSearch")
        end if
        return
    end if
    if id = "guide"
        closeMenu()
        return
    else if id = "channel"
        action = m.menuActions[idx]
        closeMenu()
        ci = m.channelsList.itemFocused
        if action = "fav"
            toggleFavorite()
        else if action = "favUp" or action = "favDown" or action = "favTop"
            if ci >= 0 and ci < m.view.Count()
                moveFav(strOr(m.view[ci].url), action)
                showChannels(savedChannels(getFavs()))
                nf = ci
                if action = "favUp" and ci > 0 then nf = ci - 1
                if action = "favDown" and ci + 1 < m.view.Count() then nf = ci + 1
                if action = "favTop" then nf = 0
                m.channelsList.jumpToItem = nf
            end if
        else if action = "grid"
            openGrid()
        else if action = "guide"
            openGuideMenu()
        else if action = "goto"
            askText("Ir para o canal", "Número do canal", "", "goto")
        else if action = "check"
            checkChannels()
        else if action = "hideOff"
            if cfgRead("hideOffline", "0") = "1"
                cfgWrite("hideOffline", "0")
            else
                cfgWrite("hideOffline", "1")
            end if
            if m.rawView <> invalid then showChannels(m.rawView)
        end if
        return
    end if
    if id = "lists"
        action = m.menuActions[idx]
        if Left(action, 3) = "src"
            closeMenu()
            selectSource(Int(Val(Mid(action, 4))))
        else if action = "toggleVod"
            closeMenu()
            if not isKidProfile()
                m.vodMode = not m.vodMode
                selectSource(m.cur)
            end if
        else if action = "public"
            openPublicMenu()
        else if action = "tvdir"
            openTvDirMenu()
        else if action = "m3u"
            closeMenu()
            askText("Adicionar lista M3U", "Cola o URL da lista (http://… ou https://…)", "http://", "m3u")
        else if action = "xtream"
            closeMenu()
            askText("Xtream Codes — servidor", "Endereço do servidor, ex.: http://exemplo.com:8080", "http://", "xserver")
        else if action = "remove"
            closeMenu()
            removeCurrent()
        else if action = "vodPage"
            closeMenu()
            if not m.top.catalogOnly or not directSourceCurrent() then return
            size = cinemaVodPageSize(true, m.episodeTitle <> "")
            pages = Int((m.vodFiltered.Count() + size - 1) / size)
            m.cinemaPageAnchor = { generation: m.sourceGeneration, section: m.curGroupKey, episode: m.episodeGroupKey }
            askText("Ir para página", "De 1 a " + pages.ToStr(), (m.vodPage + 1).ToStr(), "vodPage")
        else if action = "scanCategories"
            closeMenu()
            startSearchScan()
        else if action = "scanCancel"
            closeMenu()
            stopSearchScan()
            if m.searchScan <> invalid then paintSearchScan("Pesquisa interrompida")
        else if action = "fullIndex" or action = "directory"
            closeMenu()
            if action = "fullIndex"
                selectSource(m.cur, true, { query: m.vodQuery, filter: m.vodSearchFilter })
            else
                selectSource(m.cur)
            end if
        else if action = "reload"
            closeMenu()
            if m.vodMode then rokuVodForgetCache()
            if m.global.hasField("iptvLast") then m.global.iptvLast = {}
            selectSource(m.cur)
        else
            closeMenu()
        end if
    else if id = "public"
        closeMenu()
        s = m.publicSources[idx]
        addM3uList(s.n, s.u)
    else if id = "tvdir"
        closeMenu()
        if idx < m.tvDir.Count()
            addTvAddon(m.tvDir[idx].u)
        else
            askText("Add-on de TV", "Cola o URL do manifest.json do add-on (https://… ou stremio://…)", "https://", "tvaddon")
        end if
    end if
end sub
sub onMenuSelected()
    try
        onMenuSelected_x()
    catch e
        reportCrash("IptvScreen.onMenuSelected", e)
    end try
end sub

' ---------- Teclado ----------

sub askText(title as string, message as string, text as string, target as string)
    dlg = CreateObject("roSGNode", "StandardKeyboardDialog")
    dlg.title = title
    dlg.message = [message]
    dlg.text = text
    dlg.buttons = ["Continuar", "Cancelar"]
    dlg.observeFieldScoped("buttonSelected", "onAskDone")
    m.askTarget = target
    m.dialog = dlg
    m.top.getScene().dialog = dlg
end sub

sub onAskDone_x()
    dlg = m.dialog
    idx = dlg.buttonSelected
    text = dlg.text.Trim()
    dlg.close = true
    if idx <> 0 or text = "" then return
    t = m.askTarget
    if t = "goto"
        gotoNumber(Int(Val(text)))
    else if t = "vodPage"
        anchor = m.cinemaPageAnchor
        if anchor = invalid or not directSourceCurrent() then return
        if anchor.generation <> m.sourceGeneration or anchor.section <> m.curGroupKey or anchor.episode <> m.episodeGroupKey then return
        size = cinemaVodPageSize(true, m.episodeTitle <> "")
        page = cinemaVodPageIndex(text, m.vodFiltered.Count(), size)
        if page < 0
            showMessage("Página inválida", "Escolhe uma página disponível nesta lista.")
            return
        end if
        showChannels(m.rawView, page)
        focusOn(vodResultFocus())
    else if t = "vodSearch"
        if m.searchDialogGeneration = m.sourceGeneration and directSourceCurrent()
            m.vodSearchFilter = m.pendingSearchFilter
            runSearch(Left(text, 120))
        end if
    else if t = "search"
        runSearch(text)
    else if t = "m3u"
        if LCase(Left(text, 4)) <> "http"
            showMessage("URL inválido", "O endereço deve começar por http:// ou https://")
            return
        end if
        addM3uList("Lista " + (getIptvLists().Count() + 1).ToStr(), text)
    else if t = "tvaddon"
        if LCase(Left(text, 4)) <> "http" and LCase(Left(text, 10)) <> "stremio://"
            showMessage("URL inválido", "O endereço do add-on deve começar por https:// ou stremio://")
            return
        end if
        addTvAddon(text)
    else if t = "xserver"
        if LCase(Left(text, 4)) <> "http" then text = "http://" + text
        while Right(text, 1) = "/"
            text = Left(text, Len(text) - 1)
        end while
        m.xServer = text
        askText("Xtream Codes — utilizador", "Nome de utilizador da tua conta", "", "xuser")
    else if t = "xuser"
        m.xUser = text
        askText("Xtream Codes — palavra-passe", "Palavra-passe da tua conta", "", "xpass")
    else if t = "xpass"
                url = m.xServer + "/get.php?username=" + urlEnc(m.xUser) + "&password=" + urlEnc(text) + "&type=m3u_plus&output=m3u8"
        addM3uList("Xtream · " + m.xUser, url)
    end if
end sub
sub onAskDone()
    try
        onAskDone_x()
    catch e
        reportCrash("IptvScreen.onAskDone", e)
    end try
end sub

function onKeyEvent_x(key as string, press as boolean) as boolean
    if not press then return false
    if m.vodMode and m.cur >= 0 and not directSourceCurrent()
        invalidateDirectView()
        if key <> "back" then return true
    end if
    if m.gridOn = true then return gridKey(key)
    if m.top.catalogOnly and m.cinemaDetail.visible
        if key = "back" or key = "left"
            closeCinemaDetail(true)
        else if key = "play"
            onCinemaDetailAction()
        else if key = "OK"
            return false
        end if
        return true
    end if
    results = vodResultFocus()
    if m.vodMode and results.isInFocusChain()
        if key = "fastforward" or key = "rewind"
            page = m.vodPage + 1
            if key = "rewind" then page = m.vodPage - 1
            size = cinemaVodPageSize(m.top.catalogOnly, m.episodeTitle <> "")
            if page >= 0 and page * size < m.vodFiltered.Count()
                showChannels(m.rawView, page)
                focusOn(vodResultFocus())
            end if
            return true
        end if
        if (key = "back" or (key = "left" and m.top.catalogOnly)) and (m.episodeTitle <> "" or m.episodeTask <> invalid)
            m.episodeTitle = ""
            m.episodeGroupKey = ""
            m.episodeXtreamId = ""
            cancelDirectEpisodeLookup()
            m.status.text = ""
            showChannels(m.episodeParent, m.episodeParentPage)
            if m.episodeParentIndex >= 0 and m.episodeParentIndex < m.view.Count()
                jumpVodResult(m.episodeParentIndex)
            end if
            focusOn(vodResultFocus())
            return true
        end if
    end if
    if key = "options"
        if m.channelsList.hasFocus() and not m.vodMode
            openChannelMenu()
        else
            openListsMenu()
        end if
        return true
    end if
    if key = "right" and m.groupsList.hasFocus()
        if m.directoryMode
            showGroupAt(m.groupsList.itemFocused, true)
            if m.view.Count() > 0 then focusOn(vodResultFocus())
            return true
        else if m.view.Count() > 0
            focusOn(vodResultFocus())
            return true
        end if
    else if key = "left" and results.isInFocusChain()
        if vodCinemaGridMode() and results.itemFocused >= 0 and results.itemFocused mod 6 <> 0 then return false
        focusOn(m.groupsList)
        return true
    else if key = "back" and results.isInFocusChain()
        focusOn(m.groupsList)
        return true
    else if key = "play" and results.isInFocusChain()
        playChannelAt(results.itemFocused)
        return true
    end if
    return false
end function
function onKeyEvent(key as string, press as boolean) as boolean
    handled = false
    try
        handled = onKeyEvent_x(key, press)
    catch e
        reportCrash("IptvScreen.onKeyEvent", e)
    end try
    return handled
end function

' ---------- Guia TV em grelha (canais × horas) ----------

sub openGrid()
    if m.view = invalid or m.view.Count() = 0 then return
    m.gridOn = true
    m.gridRow = m.channelsList.itemFocused
    if m.gridRow < 0 then m.gridRow = 0
    m.gridTop = m.gridRow - 3
    if m.gridTop < 0 then m.gridTop = 0
    now = nowEpoch()
    m.gridStart = guideWindow(now, now, 0)
    m.gridCol = -1
    m.gridSelection = invalid
    m.gridAtTime = now
    if m.grid <> invalid then m.top.removeChild(m.grid)
    m.grid = CreateObject("roSGNode", "Group")
    m.top.appendChild(m.grid)
    renderGrid()
    scheduleGuideRefresh()
    m.top.setFocus(true)
end sub

sub closeGrid()
    m.gridOn = false
    if m.grid <> invalid then m.top.removeChild(m.grid)
    m.grid = invalid
    focusOn(m.channelsList)
end sub

function gridProgs(ch as object) as object
    out = []
    progs = programmesFor(ch)
    if progs = invalid then return out
    wEnd = m.gridStart + 3 * 3600
    for each pr in progs
        if pr.e > m.gridStart and pr.s < wEnd then out.Push(pr)
    end for
    return out
end function

function gridRect(parent as object, x as integer, y as integer, w as integer, h as integer, color as string) as object
    r = parent.createChild("Rectangle")
    r.translation = [x, y]
    r.width = w
    r.height = h
    r.color = color
    return r
end function

function gridLabel(parent as object, x as integer, y as integer, w as integer, h as integer, text as string, color as string, font as string) as object
    l = parent.createChild("Label")
    l.translation = [x, y]
    l.width = w
    l.height = h
    l.text = text
    l.color = color
    l.font = font
    l.wrap = true
    l.maxLines = 2
    l.vertAlign = "center"
    return l
end function

sub renderGrid()
    g = m.grid
    if g = invalid then return
    while g.getChildCount() > 0
        g.removeChildIndex(0)
    end while
    accent = accentColor()
    gridRect(g, 0, 0, 1920, 1080, "0x0B0B11FF")
    gridRect(g, 56, 45, 5, 70, accent)
    gridLabel(g, 76, 49, 260, 54, "Guia TV", "0xF6F3F5FF", "font:LargeBoldSystemFont")
    x0 = 380
    tw = 1480
    rows = 7
    rh = 96
    y0 = 251
    if m.gridRow < m.gridTop then m.gridTop = m.gridRow
    if m.gridRow >= m.gridTop + rows then m.gridTop = m.gridRow - rows + 1
    now = nowEpoch()
    wEnd = m.gridStart + 3 * 3600
    ch = m.view[m.gridRow]
    focused = gridProgs(ch)
    m.gridCol = guideSlotAt(focused, m.gridAtTime, m.gridSelection)
    focusTitle = "Programação indisponível"
    if m.epgTask <> invalid and m.epgFor = strOr(ch.url) then focusTitle = "A consultar a programação…"
    focusTime = ""
    focusInfo = "Prime Play para ver a emissão deste canal."
    if m.gridCol >= 0
        programme = focused[m.gridCol]
        focusTitle = cleanText(programme.t)
        focusTime = hhmm(programme.s) + " – " + hhmm(programme.e)
        if programme.s <= now and programme.e > now
            focusTime = "EM DIRETO   •   " + focusTime
        else if programmeArchiveUrl(ch.archive, programme.s, programme.e, now) <> ""
            focusTime = "GRAVAÇÃO   •   " + focusTime
        end if
        focusInfo = cleanText(strOr(programme.d))
    end if
    gridLabel(g, x0, 44, 1470, 48, focusTitle, "0xF6F3F5FF", "font:LargeBoldSystemFont")
    gridLabel(g, 76, 105, 276, 55, cleanText(ch.name), "0xDAD4DAFF", "font:SmallBoldSystemFont")
    gridLabel(g, x0, 94, 1460, 36, focusTime, "0xE9ADB7FF", "font:SmallBoldSystemFont")
    gridLabel(g, x0, 137, 1460, 51, focusInfo, "0xB9B5BFFF", "font:SmallSystemFont")
    gridRect(g, 56, 199, 1804, 1, "0x4C4350FF")
    for i = 0 to 5
        x = x0 + Int(i * tw / 6)
        gridLabel(g, x, 205, 200, 39, hhmm(m.gridStart + i * 1800), "0xB9B5BFFF", "font:SmallestSystemFont")
        gridRect(g, x, 245, 1, rows * rh, "0x302B38FF")
    end for
    gridLabel(g, 76, 966, 1774, 43, "◀ ▶ Programa     ↑ ↓ Canal     ↶ Agora     OK Detalhes     Play Emissão", "0xB9B5BFFF", "font:SmallSystemFont")
    for r = 0 to rows - 1
        idx = m.gridTop + r
        if idx >= m.view.Count() then exit for
        ch = m.view[idx]
        y = y0 + r * rh
        sel = (idx = m.gridRow)
        nameColor = "0xDBD8E0FF"
        if sel then nameColor = "0xFFFFFFFF"
        rail = "0x191721FF"
        if sel then rail = "0x331C29FF"
        gridRect(g, 56, y, 308, rh - 8, rail)
        if sel then gridRect(g, 56, y, 4, rh - 8, accent)
        gridLabel(g, 76, y, 270, rh - 8, cleanText(ch.name), nameColor, "font:SmallBoldSystemFont")
        progs = gridProgs(ch)
        if progs.Count() = 0
            bg = "0x191721FF"
            if sel then gridRect(g, x0 - 3, y - 3, tw + 6, rh - 2, "0xFFFFFFFF")
            gridRect(g, x0, y, tw, rh - 8, bg)
            gridLabel(g, x0 + 16, y, tw - 32, rh - 8, "Sem guia — OK para ver o canal", "0x9C9CABFF", "font:SmallSystemFont")
        else
            for j = 0 to progs.Count() - 1
                pr = progs[j]
                s = pr.s
                if s < m.gridStart then s = m.gridStart
                e = pr.e
                if e > wEnd then e = wEnd
                bx = x0 + Int((s - m.gridStart) * tw / (3 * 3600))
                bw = Int((e - s) * tw / (3 * 3600)) - 6
                if bw < 8 then bw = 8
                live = pr.s <= now and pr.e > now
                color = "0x211E2BFF"
                if live then color = "0x502431FF"
                if sel and j = m.gridCol
                    color = "0x623746FF"
                    gridRect(g, bx - 3, y - 3, bw + 6, rh - 2, "0xFFF0F4FF")
                end if
                gridRect(g, bx, y, bw, rh - 8, color)
                if bw > 40 then gridLabel(g, bx + 12, y, bw - 20, rh - 8, cleanText(pr.t) + Chr(10) + hhmm(pr.s), "0xF2F2F5FF", "font:SmallestSystemFont")
            end for
        end if
    end for
    if now >= m.gridStart and now < wEnd
        nx = x0 + Int((now - m.gridStart) * tw / (3 * 3600))
        gridRect(g, nx, y0 - 10, 3, rows * rh, accent)
    end if
end sub

function gridKey(key as string) as boolean
    if key = "back" or key = "options"
        closeGrid()
        return true
    end if
    ch = m.view[m.gridRow]
    progs = gridProgs(ch)
    if key = "up" or key = "down"
        row = m.gridRow
        if key = "up" and m.gridRow > 0 then m.gridRow = m.gridRow - 1
        if key = "down" and m.gridRow + 1 < m.view.Count() then m.gridRow = m.gridRow + 1
        if row = m.gridRow then return true
        m.gridSelection = invalid
        renderGrid()
        scheduleGuideRefresh()
        return true
    end if
    if key = "replay"
        changeGuideWindow(0)
        return true
    end if
    if key = "fastforward" or key = "rewind"
        hours = 3
        if key = "rewind" then hours = -3
        changeGuideWindow(hours)
        return true
    end if
    if key = "right" or key = "left"
        direction = 1
        if key = "left" then direction = -1
        idx = m.gridCol + direction
        if idx >= 0 and idx < progs.Count()
            m.gridSelection = progs[idx]
            m.gridAtTime = m.gridSelection.s
            if m.gridAtTime < m.gridStart then m.gridAtTime = m.gridStart
            renderGrid()
        else
            changeGuideWindow(direction)
        end if
        return true
    end if
    if key = "play"
        row = m.gridRow
        closeGrid()
        playChannelAt(row)
        return true
    end if
    if key = "OK"
        now = nowEpoch()
        pr = invalid
        if m.gridCol >= 0 and m.gridCol < progs.Count() then pr = progs[m.gridCol]
        if pr = invalid or (pr.s <= now and pr.e > now)
            row = m.gridRow
            closeGrid()
            playChannelAt(row)
        else
            dlg = CreateObject("roSGNode", "StandardMessageDialog")
            dlg.title = cleanText(pr.t)
            info = cleanText(ch.name) + "   ·   " + hhmm(pr.s) + " – " + hhmm(pr.e)
            if pr.e <= now then info = info + Chr(10) + "Este programa já terminou."
            if strOr(pr.d) <> "" then info = info + Chr(10) + Chr(10) + cleanText(pr.d)
            dlg.message = [info]
            m.gridDlgPr = invalid
            m.gridDlgArchive = invalid
            if pr.s > now
                dlg.buttons = ["Lembrar-me quando começar", "Fechar"]
                m.gridDlgPr = { u: strOr(ch.url), c: cleanText(ch.name), t: cleanText(pr.t), s: pr.s }
            else if programmeArchiveUrl(ch.archive, pr.s, pr.e, now) <> ""
                dlg.buttons = ["Ver gravação", "Fechar"]
                m.gridDlgArchive = { source: ch.archive, s: pr.s, e: pr.e, title: cleanText(pr.t), channel: cleanText(ch.name) }
            else
                dlg.buttons = ["OK"]
            end if
            dlg.observeFieldScoped("buttonSelected", "onGridDialogClose")
            m.top.getScene().dialog = dlg
        end if
        return true
    end if
    return true
end function

sub changeGuideWindow(hours as integer)
    now = nowEpoch()
    startTime = guideWindow(m.gridStart, now, hours)
    if hours <> 0 and startTime = m.gridStart then return
    m.gridStart = startTime
    m.gridSelection = invalid
    m.gridAtTime = startTime
    if hours = 0 then m.gridAtTime = now
    if hours < 0 then m.gridAtTime = startTime + 3 * 3600 - 1
    renderGrid()
end sub

sub onGridDialogClose()
    try
        dlg = m.top.getScene().dialog
        idx = -1
        if dlg <> invalid
            idx = dlg.buttonSelected
            dlg.close = true
        end if
        recording = m.gridDlgArchive
        reminder = m.gridDlgPr
        m.gridDlgArchive = invalid
        m.gridDlgPr = invalid
        if idx = 0 and recording <> invalid
            url = programmeArchiveUrl(recording.source, recording.s, recording.e, nowEpoch())
            if url = ""
                showMessage("Gravação indisponível", "A janela de gravação já terminou.")
            else
                closeGrid()
                m.top.playRequest = { url: url, title: recording.title, format: guessStreamFormat(url, ""), headers: [], kind: "archive", subtitles: [], metaId: "", videoId: "", streamName: recording.channel }
                return
            end if
        else if idx = 0 and reminder <> invalid
            addReminder(reminder)
            showMessage("Lembrete", "Avisamos-te 1 minuto antes, com a Hortêncioflix aberta.")
        end if
        m.top.setFocus(true)
    catch e
        reportCrash("IptvScreen.onGridDialogClose", e)
    end try
end sub


function directSourceCurrent() as boolean
    if m.cur < 0 or m.cur >= m.sources.Count() then return false
    url = strOr(m.sources[m.cur].u)
    liveUrl = ""
    if m.top.catalogOnly
        selected = rokuSelectedVodList()
        if selected <> invalid then liveUrl = strOr(selected.u)
    else
        for each source in getIptvLists()
            if strOr(source.u) = url then liveUrl = url
        end for
    end if
    return rokuDirectRequestCurrent(m.vodProfile, currentProfileId(), url, liveUrl, isKidProfile())
end function

sub onCatalogueWatch()
    try
        if screenIsActive() and m.vodMode and m.cur >= 0 and not directSourceCurrent() then invalidateDirectView()
        if m.searchScan <> invalid
            if not scanContextCurrent()
                resetSearchScan()
                if m.curGroupKey = "search" and directSourceCurrent() then runSearch(m.vodQuery)
            else if m.searchScanTask <> invalid and not screenIsActive()
                stopSearchScan()
            end if
        end if
    catch e
        reportCrash("IptvScreen.onCatalogueWatch", e)
    end try
end sub

sub onCatalogueDeadline()
    if m.task = invalid or not m.vodMode then return
    cancelCatalogueTask()
    m.status.text = "O fornecedor demorou demasiado a responder." + Chr(10) + "Usa * e Atualizar para tentar novamente."
    m.summary.text = "Consulta não concluída"
    if screenIsActive() then focusOn(m.groupsList)
end sub

sub cancelCatalogueTask()
    resetSearchScan()
    cancelDirectoryCategory()
    m.catalogueDeadline.control = "stop"
    m.catalogueSkeleton.active = false
    m.catalogueSkeleton.visible = false
    if m.task <> invalid
        m.task.unobserveField("result")
        m.task.control = "stop"
        m.task = invalid
    end if
end sub

sub invalidateDirectView()
    m.pendingCatalogueSearch = invalid
    m.sourceGeneration = m.sourceGeneration + 1
    m.vodQuery = ""
    m.vodSearchFilter = "all"
    updateVodHeading()
    cancelCatalogueTask()
    cancelDirectEpisodeLookup()
    m.cur = -1
    m.loadingUrl = ""
    m.directSourceKey = ""
    m.curGroupKey = ""
    m.directoryMode = false
    m.directorySeed = []
    m.directoryFallback = invalid
    m.directoryLoaded = []
    m.groups = []
    m.view = []
    m.rawView = []
    m.vodFiltered = []
    m.episodeParent = []
    m.episodeTitle = ""
    m.episodeGroupKey = ""
    m.episodeXtreamId = ""
    if m.top.catalogOnly then resetVodCinema()
    m.channelsList.content = invalid
    m.summary.text = ""
    m.header.text = "Catálogo · Fonte indisponível"
    rebuildSources()
    closeMenu()
    renderGroups(0)
    m.status.text = "A fonte mudou ou foi removida. Abre «Listas» para escolher novamente."
    focusOn(m.groupsList)
end sub

sub onIptvClosing()
    try
        if not m.top.closing then return
        m.catalogueWatch.control = "stop"
        cancelDirectEpisodeLookup()
        cancelCatalogueTask()
        resetGuide()
    catch e
        reportCrash("IptvScreen.onIptvClosing", e)
    end try
end sub

sub cancelDirectEpisodeLookup()
    if m.episodeTask <> invalid
        m.episodeTask.unobserveField("result")
        m.episodeTask.control = "stop"
        m.episodeTask = invalid
    end if
    m.episodePending = invalid
end sub

sub onDirectEpisodes(event as object)
    try
        if m.episodeTask = invalid then return
        node = event.getRoSGNode()
        if not node.isSameNode(m.episodeTask) then return
        node.unobserveField("result")
        m.episodeTask = invalid
        if not m.vodMode then return
        if not directSourceCurrent()
            invalidateDirectView()
            return
        end if
        pending = m.episodePending
        m.episodePending = invalid
        if pending = invalid then return
        result = event.getData()
        if type(result) <> "roAssociativeArray" then return
        if result.ok and type(result.channels) = "roArray"
            m.status.text = ""
            if result.partial = true then m.status.text = "Lista parcial de episódios desta conta."
            m.episodeTitle = pending.title
            m.episodeGroupKey = pending.key
            m.episodeXtreamId = pending.xtreamId
            showChannels(result.channels)
            focusDirectEpisode()
            focusOn(m.channelsList)
        else
            m.episodeTitle = ""
            m.episodeGroupKey = ""
            m.episodeXtreamId = ""
            message = strOr(result.error)
            if message = "" then message = "Não foi possível carregar os episódios."
            if m.top.catalogOnly and m.vodGrid.visible
                m.cinemaDesc.text = message + " Tenta novamente pelo cartaz."
                m.status.text = ""
            else
                m.status.text = message
            end if
        end if
    catch e
        reportCrash("IptvScreen.onDirectEpisodes", e)
    end try
end sub


' Resolve only against the current catalog and parental policy.
function directHistoryTitles() as object
    out = []
    if not directSourceCurrent() or isKidProfile() or m.vodProfile <> currentProfileId() then return out
    rows = directHistoryRows()
    wanted = {}
    for each row in rows
        if row.s = m.directSourceKey then wanted[row.g] = true
    end for
    if wanted.Count() = 0 then return out
    matches = {}
    for each g in catalogueSearchGroups()
        if type(g.channels) = "roArray" and (not adultLocked() or not isAdultText(strOr(g.title)))
            for each ch in g.channels
                key = strOr(ch.directKey)
                if cinemaDestinationAllows(m.vodSection, ch.mediaType) and wanted.DoesExist(key) and (not adultLocked() or not isAdultText(strOr(ch.name))) then matches[key] = ch
            end for
        end if
    end for
    for each row in rows
        if row.s = m.directSourceKey and matches.DoesExist(row.g) then out.Push(matches[row.g])
    end for
    return out
end function

sub focusDirectEpisode()
    record = directHistoryFind(directHistoryRows(), m.directSourceKey, m.episodeGroupKey)
    if record = invalid then return
    for i = 0 to m.vodFiltered.Count() - 1
        if strOr(m.vodFiltered[i].directKey) = record.v
            target = i
            if record.done and i + 1 < m.vodFiltered.Count() then target = i + 1
            size = cinemaVodPageSize(m.top.catalogOnly, true)
            page = Int(target / size)
            if page <> m.vodPage then showChannels(m.rawView, page)
            jumpVodResult(target - page * size)
            return
        end if
    end for
end sub

' Directory snapshots contain no streams until a category is deliberately opened.
function catalogueSearchGroups() as object
    if not m.directoryMode then return m.groups
    out = []
    out.Append(m.directorySeed)
    for each group in m.groups
        if type(group.channels) = "roArray" then out.Push(group)
    end for
    return out
end function

sub requestDirectoryCategory(index as integer)
    if not m.directoryMode or not directSourceCurrent() or m.directSourceKey = "" then return
    if index < 0 or index >= m.groups.Count() then return
    g = m.groups[index]
    if strOr(g.directoryId) = "" or (adultLocked() and isAdultText(strOr(g.title))) then return
    cancelDirectoryCategory()
    m.directoryPending = { index: index, id: g.directoryId, kind: g.mediaType, generation: m.sourceGeneration, enter: true }
    m.status.text = "A carregar «" + cleanText(g.title) + "»…"
    m.directoryTask = startAddonTask({ kind: "directcategory", url: m.loadingUrl, categoryId: g.directoryId, mediaType: g.mediaType, categoryTitle: g.title }, "onDirectoryCategory")
    if m.directoryTask <> invalid
        m.catalogueSkeleton.visible = true
        m.catalogueSkeleton.active = cfgRead("reduceMotion", "0") <> "1"
        m.directoryDeadline.control = "start"
    end if
end sub

sub cancelDirectoryCategory()
    if m.directoryDeadline <> invalid then m.directoryDeadline.control = "stop"
    if m.directoryTask <> invalid
        m.directoryTask.unobserveField("result")
        m.directoryTask.control = "stop"
        m.directoryTask = invalid
        m.catalogueSkeleton.active = false
        m.catalogueSkeleton.visible = false
    end if
    m.directoryPending = invalid
end sub

sub onDirectoryDeadline()
    if m.directoryTask = invalid then return
    cancelDirectoryCategory()
    m.status.text = "A categoria não respondeu. Premir OK para tentar novamente."
end sub

sub onDirectoryCategory(event as object)
    try
        if m.directoryTask = invalid or not event.getRoSGNode().isSameNode(m.directoryTask) then return
        pending = m.directoryPending
        res = event.getData()
        cancelDirectoryCategory()
        if m.top.closing or not m.directoryMode or not directSourceCurrent() or pending = invalid then return
        if pending.generation <> m.sourceGeneration or m.curGroupKey <> "g" + pending.index.ToStr() then return
        if pending.index < 0 or pending.index >= m.groups.Count() then return
        g = m.groups[pending.index]
        if g.directoryId <> pending.id or g.mediaType <> pending.kind or (adultLocked() and isAdultText(strOr(g.title))) then return
        if type(res) <> "roAssociativeArray"
            m.status.text = "Resposta inválida. Premir OK para tentar novamente."
            return
        end if
        if res.ok <> true
            m.status.text = strOr(res.error)
            if m.status.text = "" then m.status.text = "Categoria indisponível. Premir OK para tentar novamente."
            return
        end if
        if res.sourceKey <> m.directSourceKey or res.categoryId <> pending.id or res.mediaType <> pending.kind or type(res.channels) <> "roArray" then return
        ' At most two categories and 6000 titles remain resident (besides a bounded aggregate seed).
        retained = []
        resident = res.channels.Count()
        for each i in m.directoryLoaded
            if i <> pending.index and i >= 0 and i < m.groups.Count()
                oldGroup = m.groups[i]
                if type(oldGroup.channels) = "roArray"
                    if retained.Count() < 1 and resident + oldGroup.channels.Count() <= 6000
                        retained.Push(i)
                        resident = resident + oldGroup.channels.Count()
                    else
                        oldGroup.channels = invalid
                        oldGroup.partial = false
                        m.groups[i] = oldGroup
                    end if
                end if
            end if
        end for
        retained.Push(pending.index)
        m.directoryLoaded = retained
        g.channels = res.channels
        g.partial = res.partial = true
        m.groups[pending.index] = g
        m.status.text = ""
        showChannels(g.channels)
        if m.view.Count() = 0 then m.status.text = "Nenhum título disponível nesta categoria."
        if g.partial then m.status.text = "Categoria parcial: o fornecedor devolveu uma lista limitada."
        if pending.enter and m.view.Count() > 0 and screenIsActive() and m.groupsList.isInFocusChain() then focusOn(vodResultFocus())
    catch e
        reportCrash("IptvScreen.onDirectoryCategory", e)
        m.status.text = "Não foi possível abrir a categoria. Premir OK para tentar novamente."
    end try
end sub

' Explicit, bounded search expansion. At most three sequential requests per user action.
function scanContextCurrent() as boolean
    if m.searchScan = invalid or m.top.closing or not m.directoryMode or m.curGroupKey <> "search" then return false
    if not directSourceCurrent() or m.directSourceKey = "" then return false
    a = m.searchScan
    return a.generation = m.sourceGeneration and a.profile = currentProfileId() and a.sourceKey = m.directSourceKey and a.query = m.vodQuery and a.filter = m.vodSearchFilter and a.locked = adultLocked()
end function

sub stopSearchScan()
    if m.searchScanDeadline <> invalid then m.searchScanDeadline.control = "stop"
    if m.searchScanTask <> invalid
        m.searchScanTask.unobserveField("result")
        m.searchScanTask.control = "stop"
        m.searchScanTask = invalid
    end if
    if m.searchScan <> invalid then m.searchScan.remaining = 0
end sub

sub resetSearchScan()
    stopSearchScan()
    m.searchScan = invalid
end sub

sub startSearchScan()
    if not m.directoryMode or m.curGroupKey <> "search" or Len(m.vodQuery.Trim()) < 2 or m.searchScanTask <> invalid then return
    if not directSourceCurrent() or m.directSourceKey = "" then return
    cancelDirectoryCategory()
    if not scanContextCurrent()
        resetSearchScan()
        locked = adultLocked()
        plan = []
        planned = {}
        for each group in m.groups
            kind = strOr(group.mediaType)
            if strOr(group.directoryId) <> "" and cinemaDestinationAllows(m.vodSection, kind) and (m.vodSearchFilter = "all" or m.vodSearchFilter = kind)
                if not locked or not isAdultText(strOr(group.title))
                    key = kind + ":" + strOr(group.directoryId)
                    if not planned.DoesExist(key)
                        planned[key] = true
                        plan.Push({ id: group.directoryId, title: strOr(group.title), kind: kind })
                    end if
                end if
            end if
        end for
        a = { generation: m.sourceGeneration, profile: currentProfileId(), sourceKey: m.directSourceKey, query: m.vodQuery, filter: m.vodSearchFilter, locked: locked, plan: plan, cursor: 0, covered: 0, remaining: 0, hits: [], seen: {}, partial: m.directoryPartial, blocked: false, paintedCount: -1 }
        m.searchScan = a
        for each item in m.vodFiltered
            addSearchScanHit(item)
        end for
    end if
    a = m.searchScan
    if a.blocked
        paintSearchScan("Fornecedor recusou a consulta. Não será repetida automaticamente.")
        return
    end if
    if a.cursor >= a.plan.Count() or a.hits.Count() >= 300
        paintSearchScan("")
        return
    end if
    a.remaining = 3
    nextSearchScan()
end sub

sub addSearchScanHit(item as object)
    a = m.searchScan
    id = directVodSearchIdentity(strOr(item.mediaType), strOr(item.directKey))
    if id = "" or a.seen.DoesExist(id) then return
    if a.hits.Count() >= 300
        a.partial = true
        return
    end if
    a.seen[id] = true
    a.hits.Push(item)
end sub

sub nextSearchScan()
    if not scanContextCurrent() or not screenIsActive()
        stopSearchScan()
        return
    end if
    a = m.searchScan
    if a.remaining <= 0 or a.cursor >= a.plan.Count() or a.hits.Count() >= 300 or a.blocked
        stopSearchScan()
        paintSearchScan("")
        return
    end if
    g = a.plan[a.cursor]
    terms = []
    if a.locked then terms = adultTextTerms()
    m.searchScanTask = startAddonTask({ kind: "directsearchcategory", url: m.loadingUrl, mediaType: g.kind, categoryId: g.id, categoryTitle: g.title, query: a.query, blockedTerms: terms }, "onSearchScan")
    if m.searchScanTask = invalid
        stopSearchScan()
        paintSearchScan("Não foi possível iniciar a consulta.")
        return
    end if
    m.searchScanDeadline.control = "start"
    paintSearchScan("A consultar categorias…")
end sub

sub paintSearchScan(note as string)
    if not scanContextCurrent() then return
    a = m.searchScan
    if a.paintedCount <> a.hits.Count()
        target = vodResultFocus()
        idx = target.itemFocused
        page = m.vodPage
        anchor = ""
        if idx >= 0 and idx < m.view.Count() then anchor = directVodSearchIdentity(strOr(m.view[idx].mediaType), strOr(m.view[idx].directKey))
        showChannels(a.hits, page)
        anchorIndex = directVodSearchAnchor(m.view, anchor, idx)
        if anchorIndex >= 0 then jumpVodResult(anchorIndex)
        a.paintedCount = a.hits.Count()
    end if
    coverage = a.covered.ToStr() + "/" + a.plan.Count().ToStr() + " categorias verificadas"
    m.summary.text = a.hits.Count().ToStr() + " resultados · " + coverage
    if a.partial or a.cursor < a.plan.Count() or a.hits.Count() >= 300 then m.summary.text = m.summary.text + " · pesquisa parcial"
    if note = ""
        if a.hits.Count() >= 300
            note = "Limite de 300 resultados. Refina a pesquisa."
        else if a.cursor < a.plan.Count()
            note = "Usa * para pesquisar mais categorias."
        else if a.partial
            note = "Pesquisa terminada com respostas incompletas."
        else
            note = "Todas as categorias disponíveis neste filtro foram verificadas."
        end if
    end if
    if a.hits.Count() = 0
        m.status.text = note
    else
        m.status.text = ""
        m.top.findNode("hint").text = Left(note, 110) + " · * opções"
    end if
end sub

sub onSearchScan(event as object)
    try
        if m.searchScanTask = invalid or not event.getRoSGNode().isSameNode(m.searchScanTask) then return
        m.searchScanTask.unobserveField("result")
        m.searchScanTask = invalid
        m.searchScanDeadline.control = "stop"
        if not scanContextCurrent() or not screenIsActive()
            stopSearchScan()
            return
        end if
        a = m.searchScan
        res = event.getData()
        g = a.plan[a.cursor]
        a.remaining = a.remaining - 1
        if type(res) <> "roAssociativeArray"
            a.partial = true
            a.cursor = a.cursor + 1
            stopSearchScan()
            paintSearchScan("Resposta inválida. Usa * para continuar.")
            return
        end if
        if res.forbidden = true or res.limited = true
            a.blocked = true
            a.partial = true
            stopSearchScan()
            paintSearchScan("Fornecedor recusou ou limitou a consulta.")
            return
        end if
        a.cursor = a.cursor + 1
        if res.ok and res.sourceKey = a.sourceKey and res.categoryId = g.id and res.mediaType = g.kind and type(res.channels) = "roArray"
            if res.partial = true
                a.partial = true
            else
                a.covered = a.covered + 1
            end if
            for each item in res.channels
                if not adultLocked() or (not isAdultText(strOr(item.name)) and not isAdultText(strOr(item.searchGroup))) then addSearchScanHit(item)
            end for
        else
            a.partial = true
            stopSearchScan()
            paintSearchScan("Categoria indisponível. Usa * para continuar.")
            return
        end if
        paintSearchScan("A atualizar resultados…")
        nextSearchScan()
    catch e
        stopSearchScan()
        reportCrash("IptvScreen.onSearchScan", e)
    end try
end sub

sub onSearchScanDeadline()
    if m.searchScanTask = invalid then return
    stopSearchScan()
    if scanContextCurrent()
        m.searchScan.partial = true
        m.searchScan.cursor = m.searchScan.cursor + 1
        paintSearchScan("Tempo de consulta excedido. Usa * para continuar.")
    end if
end sub
