sub init()
    m.poster = m.top.findNode("poster")
    m.sessionBackdrop = m.top.findNode("sessionBackdrop")
    m.sessionBackdrop.observeField("loadStatus", "onSessionBackdrop")
    m.poster.observeField("loadStatus", "onSessionPoster")
    m.sessionWide = ""
    m.sessionPortrait = ""
    m.editorial = m.top.findNode("titleEditorial")
    m.titleArrival = m.top.findNode("titleArrival")
    m.title = m.top.findNode("title")
    ' Match the Home editorial typography.'
    m.badge = m.top.findNode("badge")
    m.description = m.top.findNode("description")
    m.status = m.top.findNode("status")
    m.action = m.top.findNode("action")
    m.episodeList = m.top.findNode("episodes")
    m.seasonButtons = m.top.findNode("seasons")
    m.seasonButtons.observeField("buttonSelected", "onSeasonAction")
    m.seasons = []
    m.seasonIndex = 0
    m.episodeIndices = []
    m.episodePartial = false
    m.footer = m.top.findNode("footer")
    m.watcher = m.top.findNode("watchSource")
    m.watcher.observeField("fire", "checkSource")
    m.episodeDeadline = m.top.findNode("episodeDeadline")
    m.episodeDeadline.observeField("fire", "onTitleDeadline")
    m.historySignature = ""
    m.action.observeField("buttonSelected", "onAction")
    m.episodeList.observeField("itemSelected", "onEpisodeSelected")
    m.episodeList.observeField("itemFocused", "onTitleEpisodeFocus")
    m.context = m.top.findNode("titleContext")
    m.contextHeading = m.top.findNode("contextHeading")
    m.contextTitle = m.top.findNode("contextTitle")
    m.contextState = m.top.findNode("contextState")
    m.contextTrack = m.top.findNode("contextTrack")
    m.contextFill = m.top.findNode("contextFill")
    m.top.observeField("focusedChild", "onFocus")
    m.episodes = []
    m.viewPage = 0
    m.target = invalid
    m.task = invalid
    m.phase = ""
    m.uiReady = true
end sub

sub titleFocus(node as dynamic)
    m.target = node
    if node <> invalid and screenIsActive() then node.setFocus(true)
end sub

sub onFocus()
    if m.top.hasFocus() and m.target <> invalid and screenIsActive()
        if m.phase = "film" and directTitleCurrent(m.pick) then refreshTitleFilm()
        if m.phase = "episodes" then refreshTitleHistory()
        m.target.setFocus(true)
    end if
end sub

sub onSelection()
    try
        if not m.uiReady then return
        stopTitleMetadata()
        stopEpisodesForTitle()
        m.seasonButtons.visible = false
        m.episodeList.visible = false
        m.episodeList.content = invalid
        m.context.visible = false
        m.status.text = ""
        m.footer.text = "Voltar · Início"
        m.action.visible = false
        m.pick = m.top.selection
        if not directTitleCurrent(m.pick)
            titleUnavailable()
            return
        end if
        m.titleLocked = adultLocked()
        m.watcher.control = "start"
        title = m.pick.item
        m.title.text = sessionDisplayTitle(cleanText(title.name))
        m.badge.text = cinemaVodBadge(title.mediaType, strOr(title.year))
        m.description.text = cleanText(strOr(title.plot))
        showSessionTitleArt(title)
        if type(m.pick.editorial) = "roAssociativeArray"
            applyTitleEditorial(m.pick.editorial)
        else if title.mediaType = "movie" and strOr(title.vodId) <> "" and (strOr(title.plot) = "" or strOr(title.backdrop) = "")
            m.metaTask = startAddonTask({ kind: "directfilmmeta", url: m.pick.source, vodId: title.vodId }, "onTitleMetadata")
        end if
        m.titleArrival.control = "stop"
        m.editorial.translation = [0,0]
        m.editorial.opacity = 1
        if screenIsActive() and cfgRead("reduceMotion", "0") <> "1" then m.titleArrival.control = "start"
        if title.mediaType = "series"
            loadEpisodesForTitle()
        else if directTitleHttp(strOr(title.url))
            m.phase = "film"
            refreshTitleFilm()
            m.action.visible = true
            titleFocus(m.action)
        else
            titleUnavailable()
        end if
    catch e
        reportCrash("DirectTitle.onSelection", e)
        titleUnavailable()
    end try
end sub

sub clearSessionTitleArt()
    m.sessionWide = ""
    m.sessionPortrait = ""
    m.sessionBackdrop.opacity = 0
    m.poster.opacity = 0
    m.sessionBackdrop.uri = ""
    m.poster.uri = ""
end sub

sub showSessionTitleArt(title as object)
    clearSessionTitleArt()
    plan = sessionTitleArt(title.backdrop, title.logo)
    m.sessionWide = plan.wide
    m.sessionPortrait = plan.portrait
    if m.sessionWide <> ""
        m.sessionBackdrop.uri = m.sessionWide
    else if m.sessionPortrait <> ""
        m.poster.uri = m.sessionPortrait
    end if
end sub

sub onSessionBackdrop()
    if m.top.closing or m.sessionWide = "" or m.sessionBackdrop.uri <> m.sessionWide then return
    if not directTitleCurrent(m.pick) then return
    if m.sessionBackdrop.loadStatus = "ready"
        m.sessionBackdrop.opacity = 1
    else if m.sessionBackdrop.loadStatus = "failed"
        m.sessionWide = ""
        m.sessionBackdrop.opacity = 0
        if m.sessionPortrait <> "" then m.poster.uri = m.sessionPortrait
    end if
end sub

sub onSessionPoster()
    if m.top.closing or m.sessionPortrait = "" or m.poster.uri <> m.sessionPortrait then return
    if directTitleCurrent(m.pick) and m.poster.loadStatus = "ready" then m.poster.opacity = 1
end sub

sub checkSource()
    try
        if m.top.closing or not screenIsActive() or m.phase = "unavailable" then return
        if not directTitleCurrent(m.pick)
            titleUnavailable()
        else if m.titleLocked <> adultLocked()
            m.titleLocked = adultLocked()
            if m.pick.item.mediaType = "series" then loadEpisodesForTitle()
        else if m.phase = "episodes"
            refreshTitleHistory()
        else if m.phase = "film"
            refreshTitleFilm()
        end if
    catch e
        reportCrash("DirectTitle.checkSource", e)
    end try
end sub

sub titleUnavailable()
    stopTitleMetadata()
    stopEpisodesForTitle()
    m.phase = "unavailable"
    m.context.visible = false
    m.episodes = []
    m.titleArrival.control = "stop"
    m.editorial.translation = [0,0]
    m.editorial.opacity = 1
    clearSessionTitleArt()
    m.title.text = "Título indisponível"
    m.badge.text = ""
    m.description.text = ""
    m.status.text = "Volta ao Início e confirma a fonte selecionada."
    m.episodeList.content = invalid
    m.episodeList.visible = false
    m.seasonButtons.visible = false
    m.action.visible = false
    m.target = invalid
    m.watcher.control = "stop"
    if screenIsActive() then m.top.setFocus(true)
end sub

sub loadEpisodesForTitle()
    if not directTitleCurrent(m.pick)
        titleUnavailable()
        return
    end if
    title = m.pick.item
    stopEpisodesForTitle()
    m.phase = "loading"
    m.context.visible = false
    m.seasonButtons.visible = false
    m.episodeList.visible = false
    m.action.visible = false
    titleFocus(invalid)
    if screenIsActive() then m.top.setFocus(true)
    m.status.text = "A carregar os episódios desta série…"
    if type(title.directEpisodes) = "roArray" and title.directEpisodes.Count() > 0
        showTitleEpisodes(title.directEpisodes, false)
        return
    end if
    if strOr(title.seriesId) = ""
        titleEpisodesFailed("A lista não forneceu episódios para esta série.")
        return
    end if
    m.task = startAddonTask({ kind: "directepisodes", url: m.pick.source, seriesId: title.seriesId }, "onTitleEpisodes")
    if m.task = invalid
        titleEpisodesFailed("Não foi possível iniciar a consulta. Tenta novamente.")
    else
        m.episodeDeadline.control = "start"
    end if
end sub

sub onTitleEpisodes(event as object)
    try
        if m.task = invalid or m.top.closing or not event.getRoSGNode().isSameNode(m.task) then return
        m.episodeDeadline.control = "stop"
        job = m.task
        m.task = invalid
        job.unobserveField("result")
        if not directTitleCurrent(m.pick)
            titleUnavailable()
            return
        end if
        res = event.getData()
        if type(res) = "roAssociativeArray" and res.ok = true and type(res.channels) = "roArray"
            if type(res.editorial) = "roAssociativeArray" then applyTitleEditorial(res.editorial)
            showTitleEpisodes(res.channels, res.partial = true)
        else
            why = ""
            if type(res) = "roAssociativeArray" then why = strOr(res.error)
            if why = "" then why = "O fornecedor não devolveu episódios."
            titleEpisodesFailed(why)
        end if
    catch e
        reportCrash("DirectTitle.onTitleEpisodes", e)
        titleEpisodesFailed("Não foi possível carregar os episódios.")
    end try
end sub

sub showTitleEpisodes(episodes as object, partial as boolean)
    m.episodes = []
    for each ep in episodes
        if type(ep) = "roAssociativeArray"
            if strOr(ep.directKey) <> "" and directTitleHttp(strOr(ep.url)) and (not adultLocked() or not isAdultText(strOr(ep.name))) then m.episodes.Push(ep)
        end if
    end for
    if m.episodes.Count() = 0
        titleEpisodesFailed("Não há episódios disponíveis para este perfil.")
        return
    end if
    m.phase = "episodes"
    m.episodePartial = partial
    m.seasons = directTitleSeasons(m.episodes)
    row = directHistoryFind(directHistoryRows(), m.pick.sourceKey, m.pick.item.directKey)
    index = directTitleEpisodeStart(m.episodes, row)
    target = directTitleSeasonPosition(m.seasons, index)
    selectTitleSeason(target.season, target.index, false)
end sub

sub selectTitleSeason(season as integer, index as integer, stayOnSelector as boolean)
    if season < 0 or season >= m.seasons.Count() then return
    m.seasonIndex = season
    selected = m.seasons[season]
    m.episodeIndices = selected.indices
    m.seasonButtons.buttons = ["‹ Anterior", selected.title, "Seguinte ›"]
    m.seasonButtons.visible = m.seasons.Count() > 1
    m.status.text = selected.title + " · " + m.episodeIndices.Count().ToStr() + " de " + m.episodes.Count().ToStr() + " episódios"
    if m.episodePartial then m.status.text = m.status.text + " · lista parcial"
    renderTitleEpisodes(Int(index / 50), index mod 50)
    if stayOnSelector and m.seasonButtons.visible then titleFocus(m.seasonButtons)
end sub

sub onSeasonAction()
    try
        if m.phase <> "episodes" or not m.seasonButtons.isInFocusChain() or not screenIsActive() then return
        if not directTitleCurrent(m.pick)
            titleUnavailable()
            return
        end if
        selected = m.seasonButtons.buttonSelected
        if selected = 0 and m.seasonIndex > 0
            selectTitleSeason(m.seasonIndex - 1, 0, true)
        else if selected = 2 and m.seasonIndex + 1 < m.seasons.Count()
            selectTitleSeason(m.seasonIndex + 1, 0, true)
        else if selected = 1
            titleFocus(m.episodeList)
        end if
    catch e
        reportCrash("DirectTitle.onSeasonAction", e)
    end try
end sub

sub renderTitleEpisodes(page as integer, index as integer, takeFocus = true as boolean)
    m.viewPage = page
    root = CreateObject("roSGNode", "ContentNode")
    first = page * 50
    last = first + 49
    if last >= m.episodeIndices.Count() then last = m.episodeIndices.Count() - 1
    record = directHistoryFind(directHistoryRows(), m.pick.sourceKey, m.pick.item.directKey)
    m.historySignature = titleHistorySignature(record)
    for i = first to last
        item = m.episodes[m.episodeIndices[i]]
        row = root.createChild("ContentNode")
        label = sessionEpisodeLabel(cleanText(item.name), strOr(item.marker), cleanText(m.pick.item.name))
        row.title = label.title
        if record <> invalid and strOr(record.v) = strOr(item.directKey)
            if record.done = true
                row.title = row.title + " · Visto"
            else if numOr(record.t, 0) > 30
                row.title = row.title + " · Retomar"
            end if
        end if
        row.shortDescriptionLine1 = label.badge
    end for
    m.episodeList.content = root
    m.episodeList.visible = true
    m.episodeList.jumpToItem = index
    showTitleEpisodeContext(index)
    m.footer.text = "OK  Ver episódio   ·   ↑ Temporadas   ·   Voltar"
    if not m.seasonButtons.visible then m.footer.text = "OK  Ver episódio   ·   Voltar"
    if m.episodeIndices.Count() > 50
        pages = Int((m.episodeIndices.Count() + 49) / 50)
        m.footer.text = "Página " + (page + 1).ToStr() + "/" + pages.ToStr() + "  ·  << / >> páginas  ·  Voltar"
    end if
    if takeFocus then titleFocus(m.episodeList)
end sub

function titleHistorySignature(record as dynamic) as string
    if record = invalid then return ""
    state = "r"
    if record.done = true then state = "d"
    return strOr(record.v) + ":" + numOr(record.t, 0).ToStr() + ":" + numOr(record.d, 0).ToStr() + ":" + state
end function

sub refreshTitleHistory()
    if m.phase <> "episodes" or not directTitleCurrent(m.pick) then return
    record = directHistoryFind(directHistoryRows(), m.pick.sourceKey, m.pick.item.directKey)
    if titleHistorySignature(record) = m.historySignature then return
    index = m.episodeList.itemFocused
    if index < 0 then index = 0
    renderTitleEpisodes(m.viewPage, index, false)
end sub

sub onTitleDeadline()
    if m.task = invalid then return
    stopEpisodesForTitle()
    if m.top.closing then return
    if not directTitleCurrent(m.pick)
        titleUnavailable()
        return
    end if
    titleEpisodesFailed("O fornecedor demorou demasiado tempo. Tenta novamente.")
end sub

sub titleEpisodesFailed(message as string)
    m.phase = "retry"
    m.context.visible = false
    m.seasonButtons.visible = false
    m.status.text = message
    m.episodeList.content = invalid
    m.episodeList.visible = false
    m.action.buttons = ["Tentar novamente"]
    m.action.visible = true
    titleFocus(m.action)
end sub

sub stopEpisodesForTitle()
    m.episodeDeadline.control = "stop"
    if m.task = invalid then return
    m.task.unobserveField("result")
    m.task.control = "stop"
    m.task = invalid
end sub

sub onClosing()
    if not m.top.closing then return
    stopTitleMetadata()
    stopEpisodesForTitle()
    m.watcher.control = "stop"
    m.episodes = []
    m.seasons = []
    m.episodeIndices = []
    m.pick = invalid
    m.context.visible = false
    clearSessionTitleArt()
end sub

sub playTitleEpisode(index as integer)
    if m.phase <> "episodes" or index < 0 then return
    index = m.viewPage * 50 + index
    if index >= m.episodeIndices.Count() then return
    index = m.episodeIndices[index]
    if index < 0 or index >= m.episodes.Count() then return
    if not directTitleCurrent(m.pick)
        titleUnavailable()
        return
    end if
    req = directTitleMedia(m.pick, m.episodes[index], m.episodes, true, adultLocked())
    if req <> invalid then m.top.playRequest = req
end sub

sub onEpisodeSelected()
    try
        if m.episodeList.isInFocusChain() then playTitleEpisode(m.episodeList.itemSelected)
    catch e
        reportCrash("DirectTitle.onEpisodeSelected", e)
    end try
end sub

sub onAction()
    try
        if not m.action.visible or not screenIsActive() then return
        if not directTitleCurrent(m.pick)
            titleUnavailable()
            return
        end if
        if m.phase = "retry"
            loadEpisodesForTitle()
        else if m.phase = "film"
            playTitleFilm(m.action.buttonSelected = 1)
        end if
    catch e
        reportCrash("DirectTitle.onAction", e)
    end try
end sub

function onKeyEvent(key as string, press as boolean) as boolean
    if not press then return false
    if key = "back"
        m.top.closeRequest = true
        return true
    else if key = "play"
        if m.phase = "film" then playTitleFilm(false)
        if m.phase = "episodes" and m.episodeList.isInFocusChain() then playTitleEpisode(m.episodeList.itemFocused)
        return true
    else if m.phase = "episodes" and key = "up" and m.episodeList.isInFocusChain() and m.episodeList.itemFocused = 0 and m.seasonButtons.visible
        titleFocus(m.seasonButtons)
        return true
    else if m.phase = "episodes" and key = "down" and m.seasonButtons.isInFocusChain()
        titleFocus(m.episodeList)
        return true
    else if m.phase = "episodes" and m.episodeList.isInFocusChain() and (key = "rewind" or key = "fastforward")
        page = m.viewPage + 1
        if key = "rewind" then page = m.viewPage - 1
        if page >= 0 and page * 50 < m.episodeIndices.Count() then renderTitleEpisodes(page, 0)
        return true
    end if
    return false
end function

sub stopTitleMetadata()
    if m.metaTask = invalid then return
    m.metaTask.unobserveField("result")
    m.metaTask.control = "stop"
    m.metaTask = invalid
end sub

sub onTitleMetadata(event as object)
    try
        if m.metaTask = invalid or not event.getRoSGNode().isSameNode(m.metaTask) then return
        m.metaTask.unobserveField("result")
        m.metaTask = invalid
        if m.top.closing or not directTitleCurrent(m.pick) then return
        hit = event.getData()
        if type(hit) = "roAssociativeArray" then applyTitleEditorial(hit)
    catch e
        reportCrash("DirectTitle.metadata", e)
    end try
end sub

sub applyTitleEditorial(hit as object)
    if hit.ok <> true or not directTitleCurrent(m.pick) then return
    title = m.pick.item
    if strOr(title.plot) = "" and strOr(hit.plot) <> "" then m.description.text = cleanText(hit.plot)
    if m.sessionWide = "" and strOr(hit.backdrop) <> ""
        showSessionTitleArt({ backdrop: hit.backdrop, logo: title.logo })
    end if
end sub

sub paintTitleContext(heading as string, name as string, record as dynamic, videoKey as string)
    if not directTitleCurrent(m.pick) then return
    progress = directTitleHistoryPresentation(record, m.pick.sourceKey, strOr(m.pick.item.directKey), videoKey)
    m.contextHeading.text = heading
    m.contextTitle.text = name
    m.contextState.text = "Sem progresso guardado"
    if progress.state = "resume" then m.contextState.text = progress.percent.ToStr() + "% visto · Retomar"
    if progress.state = "finished" then m.contextState.text = "Visto · Podes rever"
    m.contextTrack.visible = progress.state <> "new"
    m.contextFill.width = Int(616 * progress.fraction)
    m.context.visible = true
end sub

sub refreshTitleFilm()
    if not directTitleCurrent(m.pick) then return
    item = m.pick.item
    record = directHistoryFind(directHistoryRows(), m.pick.sourceKey, item.directKey)
    progress = directTitleHistoryPresentation(record, m.pick.sourceKey, item.directKey, item.directKey)
    buttons = ["Ver filme"]
    if progress.state = "resume" then buttons = ["Retomar filme", "Ver do início"]
    if progress.state = "finished" then buttons = ["Rever filme"]
    if m.action.buttons <> invalid
        current = m.action.buttons
        if current.Count() <> buttons.Count() or current[0] <> buttons[0] then m.action.buttons = buttons
    else
        m.action.buttons = buttons
    end if
    m.status.text = "Disponível na fonte selecionada"
    paintTitleContext("CONTINUIDADE", "O teu progresso", record, item.directKey)
end sub

sub playTitleFilm(restart as boolean)
    if m.phase <> "film" or not screenIsActive() or not directTitleCurrent(m.pick) then return
    req = directTitleMedia(m.pick, m.pick.item, [], not restart)
    if req = invalid then return
    req.startFromBeginning = restart
    m.top.playRequest = req
end sub

sub onTitleEpisodeFocus()
    try
        if m.phase = "episodes" and screenIsActive() then showTitleEpisodeContext(m.episodeList.itemFocused)
    catch e
        reportCrash("DirectTitle.episodeFocus", e)
    end try
end sub

sub showTitleEpisodeContext(index as integer)
    if m.phase <> "episodes" or not directTitleCurrent(m.pick) then return
    if index < 0 then return
    i = m.viewPage * 50 + index
    if i >= m.episodeIndices.Count() then return
    i = m.episodeIndices[i]
    if i < 0 or i >= m.episodes.Count() then return
    ep = m.episodes[i]
    if adultLocked() and isAdultText(strOr(ep.name))
        m.context.visible = false
        return
    end if
    label = sessionEpisodeLabel(cleanText(ep.name), strOr(ep.marker), cleanText(m.pick.item.name))
    record = directHistoryFind(directHistoryRows(), m.pick.sourceKey, m.pick.item.directKey)
    heading = "EPISÓDIO"
    if strOr(label.badge) <> "" then heading = label.badge
    paintTitleContext(heading, label.title, record, strOr(ep.directKey))
end sub
