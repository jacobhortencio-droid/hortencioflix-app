' Início: destaque do título focado, "Continuar a ver", biblioteca e catálogos

sub init_x()
    m.menu = m.top.findNode("menu")
    m.primaryNav = m.top.findNode("primaryNav")
    m.primaryNav.observeField("buttonSelected", "onPrimaryNav")
    m.homeKind = ""
    m.homeAnchors = {}
    m.railScrim = m.top.findNode("railScrim")
    m.railSurface = m.top.findNode("railSurface")
    m.railEdge = m.top.findNode("railEdge")
    m.railTitle = m.top.findNode("railTitle")
    m.railHelp = m.top.findNode("railHelp")
    m.railTravel = m.top.findNode("railTravel")
    m.railWidthTravel = m.top.findNode("railWidthTravel")
    m.railEdgeTravel = m.top.findNode("railEdgeTravel")
    m.railShadeTravel = m.top.findNode("railShadeTravel")
    m.railExpanded = false
    m.railOrigin = invalid
    m.autoEnterStage = true
    m.rows = m.top.findNode("rows")
    initGlassHome()
    m.homeScopeWatch = m.top.findNode("homeScopeWatch")
    m.homeScopeWatch.observeField("fire", "onHomeScopeWatch")
    m.directDeadline = m.top.findNode("directDeadline")
    m.directDeadline.observeField("fire", "onDirectHomeDeadline")
    m.historyStamp = ""
    m.status = m.top.findNode("status")
    m.directNotice = m.top.findNode("directNotice")
    m.directNoticeHeading = m.top.findNode("directNoticeHeading")
    m.directNoticeBody = m.top.findNode("directNoticeBody")
    m.directNoticeAction = m.top.findNode("directNoticeAction")
    m.directNoticeAction.observeField("buttonSelected", "onDirectNoticeAction")
    m.directPartial = m.top.findNode("directPartial")
    m.directPartialLabel = m.top.findNode("directPartialLabel")
    m.account = m.top.findNode("account")
    m.skeleton = m.top.findNode("skeleton")
    initCinemaProjection()
    m.positionMeter = m.top.findNode("positionMeter")
    m.positionFill = m.top.findNode("positionFill")
    m.positionText = m.top.findNode("positionText")
    m.heroKicker = m.top.findNode("heroKicker")
    m.heroItem = invalid
    m.heroLogo = m.top.findNode("heroLogo")
    m.heroLogoOrigin = m.heroLogo.translation
    m.heroLogoSize = [m.heroLogo.width, m.heroLogo.height]
    m.heroTitle = m.top.findNode("heroTitle")
    ' TV editorial titles use a consistent sans-serif system font.
    m.heroInfo = m.top.findNode("heroInfo")
    m.heroDesc = m.top.findNode("heroDesc")
    m.heroTimer = m.top.findNode("heroTimer")
    m.heroCopy = m.top.findNode("heroCopy")
    m.copyReveal = m.top.findNode("copyReveal")
    m.heroPoster = ""
    m.heroAction = m.top.findNode("heroAction")
    m.heroAction.observeField("buttonSelected", "onHeroAction")
    m.menu.observeField("itemSelected", "onMenu")
    m.menu.observeField("itemFocused", "onRailIndex")
    ' RowList is the preview/model; the dedicated viewport owns D-pad selection.
    m.heroTimer.observeField("fire", "updateHero")
    m.heroLogo.observeField("loadStatus", "onHeroLogoLoaded")
    m.top.observeField("focusedChild", "onFocusedChild")
    m.focusTarget = m.primaryNav
    m.menuIsDirect = invalid
    m.railReducedMotion = invalid
    m.directState = ""
    m.scopeKey = homeSourceScope()
    m.directUrl = ""
    m.directSourceKey = ""
    m.directTitleIndex = {}
    m.directStatus = ""
    m.directLoadKind = ""
    m.directSeedPlan = []
    m.directSeedGroups = []
    m.directSeedCursor = 0
    m.directSeedKey = ""
    m.catalogRows = invalid
    m.calRecent = []
    m.calUpcoming = []
    m.traktRows = []
    m.becauseRow = invalid
    m.newRow = invalid
    m.heroKey = ""
    m.heroVisualKey = ""
    ' arranque rápido: mostra os catálogos guardados da última vez enquanto atualiza
    cached = ReadAsciiFile("cachefs:/home_rows.json")
    if cached <> "" and not rokuDirectOnly()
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

function homeSourceScope() as string
    source = rokuSelectedVodList()
    key = ""
    if source <> invalid then key = rokuVodKey(strOr(source.u))
    policy = "open"
    if rokuDirectOnly() and adultLocked() then policy = "locked"
    return currentProfileId() + ":" + rokuVodMode() + ":" + key + ":" + policy
end function

sub load_x()
    updateAccount()
    newScope = homeSourceScope()
    if m.scopeKey <> newScope
        m.homeKind = ""
        m.homeAnchors = {}
        m.scopeKey = newScope
        m.directMetaCache = {}
        m.directMetaBlocked = false
        m.catalogRows = invalid
        m.rows.content = invalid
        m.calRecent = []
        m.calUpcoming = []
        m.traktRows = []
        m.becauseRow = invalid
        m.newRow = invalid
        clearHero()
    end if
    if m.task <> invalid
        m.task.unobserveField("result")
        m.task.control = "stop"
        m.task = invalid
    end if
    m.directDeadline.control = "stop"
    if m.directTask <> invalid
        m.directTask.unobserveField("result")
        m.directTask.control = "stop"
        m.directTask = invalid
    end if
    direct = rokuDirectOnly()
    m.directLoadKind = ""
    m.directSeedPlan = []
    m.directSeedGroups = []
    m.directSeedCursor = 0
    m.directSeedKey = ""
    m.directTitleIndex = {}
    m.directSourceKey = ""
    updateCinemaMenu(direct)
    if direct
        m.homeScopeWatch.control = "start"
        m.catalogRows = []
        m.directStatus = ""
        source = rokuSelectedVodList()
        m.directState = cinemaDirectState(source <> invalid, true, false, false)
        if source <> invalid
            m.directUrl = strOr(source.u)
            cache = rokuVodCached(m.directUrl)
            if cache <> invalid
                applyDirectHome(cache)
                return
            end if
            m.directStatus = "A preparar a seleção inicial da tua conta."
            m.directLoadKind = "directvod"
            if rokuVodMode() = "xtream" then m.directLoadKind = "directcategories"
            m.directTask = startAddonTask({ kind: m.directLoadKind, url: m.directUrl }, "onDirectHome")
            if m.directTask = invalid
                m.directState = "incomplete"
                m.directStatus = "Não foi possível iniciar a consulta. Tenta novamente."
            else
                m.directDeadline.control = "start"
            end if
        end if
        render()
        return
    end if
    m.homeScopeWatch.control = "stop"
    m.directState = ""
    m.directNotice.visible = false
    m.directPartial.visible = false
    if m.catalogRows = invalid
        m.skeleton.visible = true
        m.skeleton.active = cfgRead("reduceMotion", "0") <> "1"
    end if
    if m.global.hasField("syncState") and m.global.syncState = "running" then return
    m.task = startAddonTask({ kind: "home" }, "onHomeLoaded")
    loadExtras()
end sub

sub updateCinemaMenu(direct as boolean)
    m.primaryNav.activeIndex = cinemaHomeTabIndex(m.homeKind)
    instant = cfgRead("reduceMotion", "0") = "1"
    if m.menuIsDirect = direct and m.railReducedMotion = instant then return
    previous = m.menu.itemFocused
    if m.menuIsDirect <> direct then previous = 0
    content = CreateObject("roSGNode", "ContentNode")
    for each entry in cinemaMenuEntries(direct)
        child = content.createChild("ContentNode")
        child.title = entry.label
        child.addFields({ railAction: entry.action, railInstant: instant })
        child.HDPosterUrl = "pkg:/images/cinema_nav_" + entry.icon + ".png"
    end for
    m.primaryNav.buttons = cinemaGlassTabs(direct)
    m.menuIsDirect = direct
    m.railReducedMotion = instant
    m.menu.content = content
    if previous >= 0 and previous < content.getChildCount() then m.menu.jumpToItem = previous
end sub

sub onRailIndex()
    if m.menu.isInFocusChain() and m.menu.itemFocused > 0 then m.autoEnterStage = false
end sub

sub updateRail()
    expanded = m.menu.isInFocusChain()
    m.railLayer.visible = expanded
    if m.railExpanded = expanded then return
    m.railExpanded = expanded
    width = cinemaRailWidth(expanded)
    opacity = 0.0
    if expanded then opacity = 1.0
    m.railTitle.visible = expanded
    m.railHelp.visible = expanded
    m.railTravel.control = "stop"
    if cfgRead("reduceMotion", "0") = "1" or not screenIsActive()
        m.railSurface.width = width
        m.railEdge.translation = [95 + width, 54]
        m.railScrim.opacity = opacity
        return
    end if
    m.railWidthTravel.keyValue = [m.railSurface.width, width]
    m.railEdgeTravel.keyValue = [m.railEdge.translation, [95 + width, 54]]
    m.railShadeTravel.keyValue = [m.railScrim.opacity, opacity]
    m.railTravel.control = "start"
end sub

sub focusCinema(target as object)
    m.focusTarget = target
    if target.isSameNode(m.rows) then target = m.browseFocus
    if target.isSameNode(m.browseFocus) and homeFocusedContent() = invalid then target = m.primaryNav
    m.focusTarget = target
    m.primaryNav.navFocused = target.isSameNode(m.primaryNav)
    if target.isSameNode(m.menu)
        ' A hidden ancestor cannot reliably accept D-pad focus.
        m.railLayer.visible = true
    else if target.isSameNode(m.browseFocus)
        setGlassBrowse(true)
    else
        setGlassBrowse(false)
    end if
    target.setFocus(true)
    updateRail()
end sub

sub onHomeScopeWatch()
    try
        if not screenIsActive() then return
        if m.scopeKey <> homeSourceScope()
            load()
            return
        end if
        if rokuDirectOnly() and m.catalogRows <> invalid
            stamp = homeDirectHistoryStamp()
            if stamp <> m.historyStamp then render()
        end if
    catch e
        reportCrash("HomeScreen.onHomeScopeWatch", e)
    end try
end sub

function homeDirectHistoryStamp() as string
    stamp = cfgRead(pkey("vodProgress"), "")
    if currentProfileId() = "main" and not isKidProfile() then stamp = stamp + Chr(10) + cfgRead("xtreamHistory", "")
    return stamp
end function

sub onDirectHomeDeadline()
    try
        if m.directTask = invalid then return
        m.directTask.unobserveField("result")
        m.directTask.control = "stop"
        m.directTask = invalid
        m.directLoadKind = ""
        if m.scopeKey <> homeSourceScope() or not rokuDirectOnly() then return
        if m.directSeedGroups.Count() > 0
            m.directState = "partial"
            m.directStatus = "A consulta excedeu o tempo limite. A seleção já recebida foi preservada."
            updateDirectHomeIndicator()
        else
            applyDirectHome({ ok: false, partial: true, error: "Tempo limite da consulta. Tenta novamente ou abre o catálogo." })
        end if
    catch e
        reportCrash("HomeScreen.onDirectHomeDeadline", e)
    end try
end sub

sub onDirectHome(event as object)
    try
        if m.directTask = invalid or not event.getRoSGNode().isSameNode(m.directTask) then return
        m.directDeadline.control = "stop"
        m.directTask.unobserveField("result")
        m.directTask = invalid
        if not rokuDirectOnly() or m.scopeKey <> homeSourceScope()
            if m.top.visible then load()
            return
        end if
        result = event.getData()
        kind = m.directLoadKind
        m.directLoadKind = ""
        if type(result) <> "roAssociativeArray" then result = { ok: false }
        if kind = "directcategories"
            if result.ok = true and type(result.groups) = "roArray" and strOr(result.sourceKey) <> ""
                m.directSeedKey = result.sourceKey
                m.directSeedPlan = directHomeSeedPlan(result.groups, adultLocked())
                m.directSeedCursor = 0
                if m.directSeedPlan.Count() > 0
                    startNextHomeSeed()
                else
                    applyDirectHome({ ok: false, error: "Não há categorias visíveis para este perfil.", partial: true })
                end if
            else if result.forbidden = true or result.limited = true
                applyDirectHome(result)
            else
                m.directLoadKind = "directvod"
                m.directStatus = "A consultar o índice compatível da conta."
                m.directTask = startAddonTask({ kind: "directvod", url: m.directUrl }, "onDirectHome")
                if m.directTask = invalid
                    applyDirectHome({ ok: false, partial: true, error: "Não foi possível iniciar a consulta." })
                else
                    m.directDeadline.control = "start"
                end if
            end if
            return
        else if kind = "directhomecategory"
            receiveHomeSeed(result)
            return
        end if
        if result.ok = true then rokuVodSaveCache(m.directUrl, result)
        applyDirectHome(result)
    catch e
        reportCrash("HomeScreen.onDirectHome", e)
    end try
end sub

sub applyDirectHome(result as dynamic)
    m.catalogRows = []
    m.directTitleIndex = {}
    m.directStatus = "O servidor não devolveu uma resposta utilizável."
    if type(result) <> "roAssociativeArray"
        m.directState = "incomplete"
    else
        m.directStatus = strOr(result.error)
        if result.ok and type(result.groups) = "roArray"
            m.directSourceKey = strOr(result.sourceKey)
            m.catalogRows = directHomeShelves(result.groups, adultLocked(), m.directTitleIndex)
            directHomeIncludeHistory(result.groups, directHistoryRows(), m.directSourceKey, adultLocked(), m.directTitleIndex)
            if m.catalogRows.Count() = 0 then m.directStatus = "Não há títulos visíveis para este perfil."
        end if
        incomplete = result.partial = true or (result.ok <> true and result.empty <> true)
        m.directState = cinemaDirectState(true, false, m.catalogRows.Count() > 0, incomplete)
        if result.forbidden = true or result.limited = true then m.directState = "restricted"
    end if
    render()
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
    ' Keep the account indicator separate from navigation destinations.
    m.account.text = Left(pn, 18)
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
    if rokuDirectOnly() or m.scopeKey <> homeSourceScope() then return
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
    if rokuDirectOnly() or m.scopeKey <> homeSourceScope() then return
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
    if rokuDirectOnly() or m.scopeKey <> homeSourceScope() then return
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
    if rokuDirectOnly() or m.task = invalid or not event.getRoSGNode().isSameNode(m.task) then return
    m.task.unobserveField("result")
    m.task = invalid
    res = event.getData()
    storeManifests(res)
    if res.rows <> invalid and res.rows.Count() > 0
        m.catalogRows = res.rows
        WriteAsciiFile("cachefs:/home_rows.json", FormatJson(res.rows))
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
    if m.scopeKey <> homeSourceScope()
        load()
        return
    end if
    if m.catalogRows = invalid then return
    rows = []
    m.hasContinueRow = false
    if rokuDirectOnly()
        m.historyStamp = homeDirectHistoryStamp()
        cont = directHomeContinue(m.directTitleIndex, directHistoryRows(), m.directSourceKey, adultLocked())
        m.hasContinueRow = cont.Count() > 0
        if m.hasContinueRow then rows.Push({ title: "Continuar a ver", shelfKey: "home:continue", items: cont })
    else
        cont = continueRowItems()
        m.hasContinueRow = cont.Count() > 0
        if m.hasContinueRow then rows.Push({ title: "Continuar a ver", shelfKey: "home:continue", items: cont })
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
        label = ptRowTitle(strOr(r.title))
        if rokuDirectOnly() then label = sessionShelfLabel(label, strOr(r.shelfKey))
        rows.Push({ title: label, shelfKey: strOr(r.shelfKey), items: r.items })
    end for
    ' Início personalizado (Definições › Organizar o Início)
    if not rokuDirectOnly()
        rows = applyHomeLayout(rows)
        rows = cinemaTypedShelves(rows, m.homeKind)
    end if
    updateCinemaMenu(rokuDirectOnly())
    updateAccount()
    loadingPreview = rokuDirectOnly() and rows.Count() = 0 and m.directState = "loading"
    m.skeleton.visible = loadingPreview
    m.skeleton.active = loadingPreview and cfgRead("reduceMotion", "0") <> "1"
    m.directNotice.visible = rokuDirectOnly() and rows.Count() = 0
    m.heroCopy.visible = not m.directNotice.visible and not m.browseMode
    updateDirectHomeIndicator()
    keepMenu = m.menu.isInFocusChain()
    keepPrimary = m.primaryNav.isInFocusChain()
    keepAction = m.heroAction.isInFocusChain()
    m.heroTimer.control = "stop"
    if rows.Count() > 0
        m.status.visible = false
        prior = homeFocusedContent()
        target = invalid
        if prior <> invalid
            rowIndex = m.homePosition[0]
            oldShelf = m.rows.content.getChild(rowIndex)
            shelfKey = ""
            if oldShelf.hasField("shelfKey") then shelfKey = oldShelf.shelfKey
            target = cinemaShelfPosition(rows, oldShelf.title, prior.metaType, prior.metaId, shelfKey)
        else
            anchor = m.homeAnchors[cinemaHomeSectionKey(m.homeKind)]
            target = cinemaHomeAnchorPosition(rows, anchor, m.scopeKey)
        end if
        ' Every item has a reserved slot. Focus only expands its inner surface.
        content = buildRowContent(rows)
        sizes = []
        for i = 0 to rows.Count() - 1
            wide = cinemaHomeRowWide(strOr(rows[i].shelfKey))
            frame = cinemaHomeCardFrame(wide, 0.0)
            sizes.Push([frame.slotWidth, 300])
            shelf = content.getChild(i)
            for j = 0 to shelf.getChildCount() - 1
                shelf.getChild(j).addFields({ cinemaWide: wide })
            end for
        end for
        m.rows.rowItemSize = sizes
        m.rows.content = content
        m.homePosition = [0,0]
        if target <> invalid then m.homePosition = target
        m.rows.jumpToRowItem = m.homePosition
        if target = invalid then clearHero()
        m.heroKey = ""
        updateHero()
        if keepPrimary
            m.focusTarget = m.primaryNav
        else if keepMenu and not m.autoEnterStage
            m.focusTarget = m.menu
        else if keepAction and target <> invalid
            m.focusTarget = m.heroAction
        else if m.autoEnterStage and m.heroAction.visible
            m.focusTarget = m.heroAction
            if m.top.isInFocusChain() then focusCinema(m.heroAction)
        else
            m.focusTarget = m.browseFocus
            if m.top.isInFocusChain() then focusCinema(m.browseFocus)
        end if
        m.autoEnterStage = false
        if m.browseMode
            refreshGlassBrowse()
            syncGlassBrowseCopy()
        end if
        rememberHomeSection()
    else
        m.status.visible = not rokuDirectOnly()
        m.status.text = "Não foi possível carregar catálogos. Verifica a ligação ou os add-ons em Definições."
        if m.homeKind <> "" then m.status.text = "Sem títulos nesta secção das fontes atuais. Pesquisa ou volta ao Início."
        m.rows.content = invalid
        m.homePosition = [0,0]
        setGlassBrowse(false)
        clearHero()
        if rokuDirectOnly() then renderDirectNotice()
        if m.directNotice.visible and m.directNoticeAction.visible and m.autoEnterStage
            m.autoEnterStage = false
            m.focusTarget = m.directNoticeAction
            if m.top.isInFocusChain() then focusCinema(m.directNoticeAction)
        else if not keepPrimary and (not m.directNotice.visible or not m.directNoticeAction.visible or not m.directNoticeAction.isInFocusChain())
            m.focusTarget = m.menu
            if m.top.isInFocusChain() then focusCinema(m.menu)
        end if
    end if
end sub
sub renderDirectNotice()
    m.directNoticeAction.visible = m.directState <> "loading"
    if m.directState = "source"
        m.directNoticeHeading.text = "Escolhe uma fonte"
        m.directNoticeBody.text = "Seleciona uma conta ou lista de filmes e séries."
        m.directNoticeAction.buttons = ["Escolher fonte"]
    else if m.directState = "loading"
        m.directNoticeHeading.text = "A preparar o Início"
        m.directNoticeBody.text = m.directStatus
    else
        title = "Sem títulos nesta lista"
        if m.directState = "incomplete" then title = "Leitura incompleta da lista"
        if m.directState = "restricted" then title = "O fornecedor recusou a leitura"
        m.directNoticeHeading.text = title
        m.directNoticeBody.text = m.directStatus
        if m.directStatus = "" then m.directNoticeBody.text = "Podes recarregar ou abrir a lista."
        if m.directState = "restricted"
            m.directNoticeAction.buttons = ["Abrir lista"]
        else
            m.directNoticeAction.buttons = ["Recarregar", "Abrir lista"]
        end if
    end if
end sub

sub onDirectNoticeAction()
    if not m.directNotice.visible or not m.directNoticeAction.visible then return
    if m.directState = "source" or m.directState = "restricted" or m.directNoticeAction.buttonSelected = 1
        m.top.menuSelected = "vod"
    else if m.directState = "empty" or m.directState = "incomplete"
        rokuVodForgetCache()
        load()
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

sub clearHero()
    m.copyReveal.control = "stop"
    m.heroCopy.translation = [0,0]
    m.heroCopy.opacity = 1
    m.positionMeter.visible = false
    clearGlassPreviews()
    m.heroPoster = ""
    m.heroItem = invalid
    m.heroKey = ""
    m.heroVisualKey = ""
    cancelGlassMetadata()
    clearProjection()
    m.heroLogo.visible = false
    m.heroLogo.uri = ""
    m.heroTitle.visible = true
    m.heroTitle.text = "O teu cinema"
    m.heroKicker.text = "HORTÊNCIOFLIX"
    m.heroInfo.text = ""
    m.heroDesc.text = ""
    m.heroAction.visible = false
end sub

sub updateHero_x()
    ' com outro ecrã por cima (Explorar, Pesquisa…) o destaque não precisa de mudar
    if not m.top.visible then return
    c = homeFocusedContent()
    if c = invalid
        clearHero()
        return
    end if
    id = strOr(c.metaId)
    if id = ""
        clearHero()
        return
    end if
    m.heroItem = homeFocusedItem()
    m.heroAction.visible = m.heroItem <> invalid
    actionText = "Ver detalhes"
    if rokuDirectOnly() and m.heroItem <> invalid
        resume = false
        if m.heroItem.type = "movie"
            key = strOr(m.heroItem.id)
            resume = directHistoryResume(directHistoryRows(), m.directSourceKey, key, key) > 30
        end if
        actionText = cinemaVodPrimaryAction(m.heroItem.type, resume)
    end if
    actions = [actionText]
    if not rokuDirectOnly() and m.heroItem <> invalid
        actionText = "Reproduzir"
        actions = [actionText, "Ver ficha"]
    else if rokuDirectOnly() and m.heroItem <> invalid and m.heroItem.type = "movie"
        actions.Push("Ver ficha")
    end if
    previous = m.heroAction.buttons
    if previous.Count() <> actions.Count() or previous[0] <> actionText then m.heroAction.buttons = actions
    visualKey = cinemaHeroVisualKey(strOr(c.metaType), id)
    reduceMotion = cfgRead("reduceMotion", "0") = "1"
    if m.heroVisualKey <> visualKey then cancelGlassMetadata()
    if m.heroVisualKey <> visualKey or reduceMotion
        m.copyReveal.control = "stop"
        m.heroCopy.translation = [0,0]
        m.heroCopy.opacity = 1
        if cinemaHeroRevealAllowed(m.heroVisualKey, visualKey, reduceMotion) then m.copyReveal.control = "start"
    end if
    m.heroVisualKey = visualKey
    shelf = m.rows.content.getChild(m.homePosition[0])
    m.positionMeter.visible = false
    if shelf <> invalid and not m.browseMode
        count = shelf.getChildCount()
        column = m.homePosition[1]
        label = cinemaProjectPosition(column, count)
        if label <> ""
            m.positionText.text = label
            m.positionFill.width = Int(131 * (column + 1) / count)
            m.positionMeter.visible = true
        end if
    end if
    ' Progress and artwork can refresh without starting another navigation animation.
    key = visualKey + ":" + strOr(c.videoId)
    if key = m.heroKey then return
    m.heroKey = key
    m.heroKicker.text = "EM DESTAQUE"
    if c.metaType = "movie" then m.heroKicker.text = "FILME EM DESTAQUE"
    if c.metaType = "series" then m.heroKicker.text = "SÉRIE EM DESTAQUE"
    m.heroPoster = strOr(c.HDPosterUrl)
    art = sessionTitleArt(c.bg, m.heroPoster)
    if not rokuDirectOnly() and art.wide = "" then art = sessionTitleArt(metahubBg(id), m.heroPoster)
    bg = art.wide
    if bg = "" then bg = art.portrait
    logo = strOr(c.logo)
    if not rokuDirectOnly() and logo = "" then logo = metahubLogo(id)
    titleText = cleanText(c.title)
    if rokuDirectOnly() then titleText = sessionDisplayTitle(titleText)
    m.heroTitle.text = titleText
    m.heroTitle.visible = true
    m.heroLogo.visible = false
    if logo <> "" and m.heroLogo.uri = logo and m.heroLogo.loadStatus = "ready"
        onHeroLogoLoaded_x()
    else
        m.heroLogo.uri = logo
    end if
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
    description = cleanText(c.desc)
    m.heroDesc.text = description
    m.heroDesc.visible = description <> ""
    m.heroAction.translation = [150,450]
    if m.heroDesc.visible then m.heroAction.translation = [150,552]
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
    requestProjection(visualKey, bg, art.portrait)
    if rokuDirectOnly() then scheduleDirectEditorial(c)
    if m.browseMode then syncGlassBrowseCopy()
end sub
sub updateHero()
    try
        updateHero_x()
    catch e
        reportCrash("HomeScreen.updateHero", e)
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
    if m.top.hasFocus() then focusCinema(m.focusTarget)
    updateRail()
end sub
sub onFocusedChild()
    try
        onFocusedChild_x()
    catch e
        reportCrash("HomeScreen.onFocusedChild", e)
    end try
end sub

sub onPrimaryNav()
    try
        m.autoEnterStage = false
        action = cinemaGlassAction(m.primaryNav.buttonSelected, rokuDirectOnly())
        if action = "" then return
        if action = "home"
            enterHomeSection()
            return
        end if
        kind = cinemaDestinationKind(action)
        if kind <> "" and not rokuDirectOnly()
            changeHomeSection(kind)
            if homeFocusedContent() <> invalid then focusCinema(m.rows)
        else
            m.top.menuSelected = action
        end if
    catch e
        reportCrash("HomeScreen.onPrimaryNav", e)
    end try
end sub

' The three editorial destinations keep independent, in-memory anchors.
sub rememberHomeSection()
    if m.scopeKey <> homeSourceScope() then return
    c = homeFocusedContent()
    if c = invalid then return
    shelf = m.rows.content.getChild(m.homePosition[0])
    key = ""
    if shelf.hasField("shelfKey") then key = strOr(shelf.shelfKey)
    m.homeAnchors[cinemaHomeSectionKey(m.homeKind)] = { scope: m.scopeKey, label: shelf.title, shelfKey: key, kind: c.metaType, id: c.metaId }
end sub

sub changeHomeSection(kind as string)
    if m.homeKind = kind then return
    rememberHomeSection()
    m.homeKind = kind
    m.rows.content = invalid
    m.homePosition = [0,0]
    clearHero()
    render()
end sub

sub enterHomeSection()
    changeHomeSection("")
    if homeFocusedContent() <> invalid
        m.rows.jumpToRowItem = m.homePosition
        m.heroKey = ""
        updateHero()
        if m.heroAction.visible then focusCinema(m.heroAction) else focusCinema(m.rows)
    else
        if rokuDirectOnly() then rokuVodForgetCache()
        load()
    end if
end sub

sub onMenu_x()
    m.autoEnterStage = false
    action = cinemaMenuAction(m.menu.itemSelected, m.menuIsDirect)
    if action = "home"
        enterHomeSection()
    else if action <> ""
        m.top.menuSelected = action
    end if
end sub
sub onMenu()
    try
        onMenu_x()
    catch e
        reportCrash("HomeScreen.onMenu", e)
    end try
end sub

sub selectHomeTitle(item as dynamic, watch as boolean)
    if item = invalid then return
    if m.scopeKey <> homeSourceScope()
        load()
        return
    end if
    if not rokuDirectOnly()
        if watch
            item.autoPlay = true
            if strOr(item.videoId) <> "" then item.autoVideo = item.videoId
        end if
        m.top.itemSelected = item
        return
    end if
    if m.scopeKey <> homeSourceScope() or m.directSourceKey = ""
        showMessage("Título indisponível", "A fonte mudou. Volta a selecionar o título quando o catálogo carregar.")
        return
    end if
    indexKey = directTitleIndexKey(strOr(item.type), strOr(item.id))
    if indexKey = "" or not m.directTitleIndex.DoesExist(indexKey)
        showMessage("Título indisponível", "Este título já não está disponível na fonte atual.")
        return
    end if
    entry = m.directTitleIndex[indexKey]
    selection = {
        item: entry.item, group: entry.group, profile: currentProfileId(), source: m.directUrl,
        sourceKey: m.directSourceKey, mode: rokuVodMode(), action: directTitleAction(strOr(item.type), watch)
    }
    if directTitleCurrent(selection)
        if m.directMetaCache.DoesExist(indexKey) then selection.editorial = m.directMetaCache[indexKey]
        m.top.directTitleSelected = selection
    else
        showMessage("Título indisponível", "A conta ou o acesso a este título mudou.")
    end if
end sub

sub onRowSelected_x()
    selectHomeTitle(itemFromRowList(m.rows), false)
end sub

sub onHeroAction()
    try
        if m.heroItem = invalid or not m.heroAction.visible or not m.heroAction.isInFocusChain() then return
        ' A arte reage ao foco com atraso; nunca despachar com base num título anterior.
        current = homeFocusedItem()
        if current = invalid or current.id <> m.heroItem.id or current.type <> m.heroItem.type then return
        watch = m.heroAction.buttonSelected = 0
        selectHomeTitle(current, watch)
    catch e
        reportCrash("HomeScreen.onHeroAction", e)
    end try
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
    if key = "play" and m.browseFocus.isInFocusChain()
        ' Um cartaz é metadado; as fontes são confirmadas no ecrã de detalhes.
        it = homeFocusedItem()
        if it <> invalid
            shelf = m.rows.content.getChild(m.homePosition[0])
            resumeShelf = false
            if shelf <> invalid and shelf.hasField("shelfKey") then resumeShelf = cinemaHomeRowWide(strOr(shelf.shelfKey))
            if resumeShelf
                it.autoPlay = true
                if strOr(it.videoId) <> "" then it.autoVideo = strOr(it.videoId)
            end if
            selectHomeTitle(it, true)
            return true
        end if
    end if
    if m.browseFocus.isInFocusChain()
        if key = "OK" or key = "ok"
            selectHomeTitle(homeFocusedItem(), false)
            return true
        end if
        if key = "back" or (key = "up" and m.homePosition[0] = 0)
            m.heroTimer.control = "stop"
            updateHero()
            if m.heroAction.visible then focusCinema(m.heroAction) else focusCinema(m.primaryNav)
            return true
        end if
        if key = "left" and m.homePosition[1] = 0
            m.railOrigin = m.browseFocus
            focusCinema(m.menu)
            return true
        end if
        if key = "left" or key = "right" or key = "up" or key = "down"
            moveGlassBrowse(key)
            return true
        end if
    end if
    if m.menu.isInFocusChain()
        if key = "right" or key = "back"
            m.autoEnterStage = false
            target = m.railOrigin
            if target <> invalid
                if target.isSameNode(m.browseFocus) and m.rows.content = invalid then target = invalid
            end if
            if target = invalid
                if m.directNotice.visible and m.directNoticeAction.visible
                    target = m.directNoticeAction
                else if m.heroAction.visible
                    target = m.heroAction
                else if m.rows.content <> invalid
                    target = m.rows
                else
                    target = m.primaryNav
                end if
            else if not target.visible
                target = invalid
                if m.rows.content <> invalid then target = m.rows
            end if
            if target = invalid then target = m.primaryNav
            focusCinema(target)
            return true
        end if
        return false
    end if

    inRows = m.browseFocus.isInFocusChain()
    column = m.homePosition[1]
    if cinemaRailEntryAllowed(key, inRows, column)
        m.railOrigin = m.focusTarget
        focusCinema(m.menu)
        return true
    end if
    if key = "up" and m.directNoticeAction.isInFocusChain()
        focusCinema(m.primaryNav)
        return true
    else if key = "up" and inRows and m.homePosition[0] = 0
        m.heroTimer.control = "stop"
        updateHero()
        if m.heroAction.visible then focusCinema(m.heroAction) else focusCinema(m.primaryNav)
        return true
    else if key = "up" and m.heroAction.isInFocusChain()
        focusCinema(m.primaryNav)
        return true
    else if key = "down" and m.primaryNav.isInFocusChain()
        if m.directNotice.visible and m.directNoticeAction.visible
            focusCinema(m.directNoticeAction)
        else if m.heroAction.visible
            focusCinema(m.heroAction)
        else if m.rows.content <> invalid
            focusCinema(m.rows)
        end if
        return true
    else if key = "down" and m.heroAction.isInFocusChain() and m.rows.content <> invalid
        focusCinema(m.rows)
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
        if m.scopeKey <> homeSourceScope() then return
        id = strOr(m.heroMetaFor)
        m.heroCache[id] = hit
        c = homeFocusedContent()
        if c <> invalid and strOr(c.metaId) = id then applyHeroMeta(hit, c)
    catch e
        reportCrash("HomeScreen.onHeroMeta", e)
    end try
end sub

sub applyHeroMeta(hit as object, c as object)
    pt = invalid
    if ptTranslationsOn() then pt = ptCacheGet(strOr(c.metaId))
    if pt <> invalid and strOr(pt.desc) <> "" then m.heroDesc.text = cleanText(pt.desc) else m.heroDesc.text = cleanText(hit.desc)
    m.heroDesc.visible = m.heroDesc.text <> ""
    if m.heroDesc.visible then m.heroAction.translation = [150,552]
    info = hit.info
    if info <> "" then setHeroInfo(info, c)
    if m.browseMode then syncGlassBrowseCopy()
end sub

sub setHeroInfo(info as string, c as object)
    label = "Fontes nos detalhes"
    if rokuDirectOnly()
        label = "Da tua lista"
        info = sessionTitleLanguage(strOr(c.title))
    end if
    if info <> "" then label = label + "   ·   " + info
    if c.hasField("progress") and c.progress > 0.01 then label = label + "   ·   " + Int(c.progress * 100).ToStr() + "% visto"
    m.heroInfo.text = label
end sub

sub onHeroPt(event as object)
    try
        if m.ptTask = invalid or not event.getRoSGNode().isSameNode(m.ptTask) then return
        res = event.getData()
        id = strOr(m.ptFor)
        if id = "" or m.scopeKey <> homeSourceScope() then return
        if res <> invalid and res.ok = true
            ptCacheSet(id, { name: strOr(res.name), desc: strOr(res.desc), cert: strOr(res.cert) })
            c = homeFocusedContent()
            if c <> invalid and strOr(c.metaId) = id and strOr(res.desc) <> ""
                m.heroDesc.text = cleanText(res.desc)
                m.heroDesc.visible = true
                m.heroAction.translation = [150,552]
                if m.browseMode then syncGlassBrowseCopy()
            end if
        else
            ptCacheSet(id, { name: "", desc: "" })
        end if
    catch e
        reportCrash("HomeScreen.onHeroPt", e)
    end try
end sub

sub onNewRow(event as object)
    if rokuDirectOnly() or m.scopeKey <> homeSourceScope() then return
    try
        res = event.getData()
        if res = invalid or res.items = invalid or res.items.Count() = 0 then return
        m.newRow = { title: m.newTitle, items: res.items }
        render()
    catch e
        reportCrash("HomeScreen.onNewRow", e)
    end try
end sub

' Home-only editorial seeds. Never save these samples as the full VOD cache.
sub startNextHomeSeed()
    if m.scopeKey <> homeSourceScope() or not rokuDirectOnly() then return
    while m.directSeedCursor < m.directSeedPlan.Count()
        category = m.directSeedPlan[m.directSeedCursor]
        m.directSeedCursor = m.directSeedCursor + 1
        keys = []
        for each record in directHistoryRows()
            if record.s = m.directSeedKey and not record.done then keys.Push(record.g)
        end for
        terms = []
        if adultLocked() then terms = adultTextTerms()
        m.directLoadKind = "directhomecategory"
        m.directTask = startAddonTask({ kind: "directhomecategory", url: m.directUrl, mediaType: category.mediaType, categoryId: category.directoryId, categoryTitle: category.title, resumeKeys: keys, blockedTerms: terms }, "onDirectHome")
        if m.directTask <> invalid
            m.directDeadline.control = "stop"
            m.directDeadline.control = "start"
            updateDirectHomeIndicator()
            return
        end if
    end while
    m.directLoadKind = ""
    if m.directSeedGroups.Count() = 0
        applyDirectHome({ ok: false, partial: true, error: "A seleção inicial não recebeu títulos. Abre o catálogo por categoria." })
    else
        updateDirectHomeIndicator()
    end if
end sub

sub receiveHomeSeed(result as object)
    if m.directSeedCursor <= 0 or m.directSeedCursor > m.directSeedPlan.Count() then return
    selected = m.directSeedPlan[m.directSeedCursor - 1]
    if result.ok = true and result.sourceKey = m.directSeedKey and result.categoryId = selected.directoryId and result.mediaType = selected.mediaType and type(result.channels) = "roArray"
        if result.channels.Count() > 0
            m.directSeedGroups.Push({ title: selected.title, directoryId: selected.directoryId, mediaType: selected.mediaType, channels: result.channels })
            applyDirectHome({ ok: true, sourceKey: m.directSeedKey, groups: m.directSeedGroups, partial: true })
        end if
    end if
    if result.forbidden = true or result.limited = true
        m.directSeedCursor = m.directSeedPlan.Count()
        if m.directSeedGroups.Count() = 0
            applyDirectHome(result)
        else
            m.directStatus = "O fornecedor limitou a consulta. A seleção recebida foi preservada."
        end if
        updateDirectHomeIndicator()
        return
    end if
    startNextHomeSeed()
end sub

sub updateDirectHomeIndicator()
    m.directPartial.visible = rokuDirectOnly() and m.directState = "partial" and not m.browseMode
    m.directPartialLabel.text = "Explora o Catálogo"
    if m.directLoadKind = "directhomecategory" and m.directTask <> invalid then m.directPartialLabel.text = "A ampliar seleção…"
end sub
