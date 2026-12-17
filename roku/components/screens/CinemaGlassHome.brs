' Logical selection is independent of native RowList rendering. At most 3 adjacent posters and 7 peeks.
sub initGlassHome()
    m.browseMode = false
    m.homePosition = [0,0]
    m.directMetaCache = {}
    m.directMetaBlocked = false
    m.directMetaTask = invalid
    m.directMetaFor = ""
    m.directMetaDelay = m.top.findNode("directMetaDelay")
    m.directMetaDelay.observeField("fire", "onDirectEditorialDelay")
    m.railLayer = m.top.findNode("railLayer")
    m.browseFocus = m.top.findNode("browseFocus")
    m.browseReveal = m.top.findNode("glassBrowseReveal")
    m.browseSelectionReveal = m.top.findNode("browseSelectionReveal")
    m.browseSurface = m.top.findNode("browseSurface")
    m.heroStage = m.top.findNode("heroStage")
    m.heroFinish = m.top.findNode("heroFinish")
    m.heroControls = m.top.findNode("heroControls")
    m.projectWindow = m.top.findNode("projectionWindow")
    m.browseShelf = m.top.findNode("browseShelf")
    m.browseCount = m.top.findNode("browseCount")
    m.browseNeighborLabel = m.top.findNode("browseNeighborLabel")
    m.browseTitle = m.top.findNode("browseTitle")
    m.browseOutline = m.top.findNode("browseOutline")
    m.browseShade = m.top.findNode("browseShade")
    m.browseInfo = m.top.findNode("browseInfo")
    m.browseDesc = m.top.findNode("browseDesc")
    m.browseNext = m.top.findNode("browseNext")
    m.browseProgress = m.top.findNode("browseProgress")
    m.browseProgressText = m.top.findNode("browseProgressText")
    m.browseProgressFill = m.top.findNode("browseProgressFill")
    m.browseActionHint = m.top.findNode("browseActionHint")
    m.browseContext = m.top.findNode("browseContext")
    m.browseNeighbors = []
    m.browsePeeks = []
    for i = 0 to 2
        m.browseNeighbors.Push(m.top.findNode("glassNeighbor" + i.ToStr()))
    end for
    for i = 0 to 6
        m.browsePeeks.Push(m.top.findNode("glassPeek" + i.ToStr()))
    end for
end sub

function homeFocusedContent() as dynamic
    return rowCell(m.rows, m.homePosition)
end function

function homeFocusedItem() as dynamic
    c = homeFocusedContent()
    if c = invalid then return invalid
    return { id: c.metaId, type: c.metaType, name: c.title, poster: c.HDPosterUrl, videoId: c.videoId, bg: c.bg, logo: c.logo }
end function

sub bindGlassPreview(tile as object, content as dynamic)
    previous = tile.itemContent
    if previous = invalid and content = invalid then return
    if previous <> invalid and content <> invalid
        if previous.isSameNode(content) then return
    end if
    tile.itemContent = content
end sub

sub clearGlassPreviews()
    for each tile in m.browseNeighbors
        bindGlassPreview(tile, invalid)
    end for
    for each tile in m.browsePeeks
        bindGlassPreview(tile, invalid)
        tile.landing = false
    end for
    m.browseShelf.text = ""
    m.browseCount.text = ""
    m.browseNeighborLabel.text = ""
    m.browseTitle.text = ""
    m.browseInfo.text = ""
    m.browseDesc.text = ""
    m.browseNext.text = ""
    m.browseContext.text = ""
    m.browseActionHint.text = ""
    m.browseProgress.visible = false
end sub

sub refreshGlassBrowse()
    if not m.browseMode then return
    c = homeFocusedContent()
    if c = invalid
        clearGlassPreviews()
        return
    end if
    row = m.homePosition[0]
    column = m.homePosition[1]
    shelf = m.rows.content.getChild(row)
    m.browseShelf.text = shelf.title
    m.browseCount.text = cinemaProjectPosition(column, shelf.getChildCount())
    name = cleanText(c.title)
    if rokuDirectOnly() then name = sessionDisplayTitle(name)
    m.browseTitle.text = name
    info = strOr(c.info)
    if info = ""
        info = "Filme"
        if c.metaType = "series" then info = "Série"
    end if
    m.browseInfo.text = info
    m.browseDesc.text = cleanText(c.desc)
    fraction = CDbl(c.progress)
    if fraction < 0 then fraction = 0
    if fraction > 1 then fraction = 1
    m.browseProgress.visible = fraction > 0 and fraction < 1
    m.browseProgressFill.width = Int(728*fraction)
    m.browseProgressText.text = "Visto: " + Int(fraction*100).ToStr() + "%"
    m.browseActionHint.text = "OK  Ver ficha   ·   Play  Abrir"
    m.browseContext.text = "As fontes de reprodução são verificadas ao abrir."
    if rokuDirectOnly()
        m.browseContext.text = "Título da conta selecionada."
        if c.metaType = "movie" then m.browseActionHint.text = "OK  Ver ficha   ·   Play  Reproduzir"
        if c.metaType = "series" then m.browseActionHint.text = "OK / Play  Ver episódios"
    end if
    if m.browseProgress.visible and c.metaType = "movie" then m.browseActionHint.text = "OK  Ver ficha   ·   Play  Retomar"
    m.browseContext.visible = not m.browseProgress.visible
    art = sessionTitleArt(c.bg, c.HDPosterUrl)
    portrait = art.wide = ""
    if m.projectRequest <> invalid
        if m.projectRequest.key = cinemaHeroVisualKey(strOr(c.metaType), strOr(c.metaId))
            portrait = m.projectRequest.active = m.projectRequest.fallback
        end if
    end if
    layoutGlassEditorial(portrait)
    neighbors = cinemaGlassNeighborIndices(column, shelf.getChildCount(), m.browseNeighbors.Count())
    m.browseNeighborLabel.text = "Na mesma fila"
    if neighbors.Count() = 0 then m.browseNeighborLabel.text = "Título único"
    for i = 0 to m.browseNeighbors.Count() - 1
        item = invalid
        if i < neighbors.Count() then item = shelf.getChild(neighbors[i])
        bindGlassPreview(m.browseNeighbors[i], item)
    end for
    counts = []
    for i = 0 to m.rows.content.getChildCount() - 1
        counts.Push(m.rows.content.getChild(i).getChildCount())
    end for
    peek = cinemaGlassPeek(counts, m.homePosition, m.browsePeeks.Count())
    nextShelf = invalid
    m.browseNext.text = ""
    if peek <> invalid
        nextShelf = m.rows.content.getChild(peek.position[0])
        prefix = "↓  "
        if peek.direction = "up" then prefix = "↑  "
        m.browseNext.text = prefix + nextShelf.title
    end if
    for i = 0 to m.browsePeeks.Count() - 1
        item = invalid
        landing = false
        if nextShelf <> invalid
            target = peek.first + i
            if target < nextShelf.getChildCount()
                item = nextShelf.getChild(target)
                landing = target = peek.position[1]
            end if
        end if
        bindGlassPreview(m.browsePeeks[i], item)
        m.browsePeeks[i].landing = landing
    end for
end sub

sub syncGlassBrowseCopy()
    c = homeFocusedContent()
    if c = invalid or not m.browseMode then return
    if cinemaHeroVisualKey(strOr(c.metaType), strOr(c.metaId)) <> m.heroVisualKey then return
    m.browseInfo.text = m.heroInfo.text
    m.browseDesc.text = m.heroDesc.text
end sub

sub setGlassBrowse(browse as boolean)
    browse = browse and homeFocusedContent() <> invalid
    changed = m.browseMode <> browse
    if changed
        m.browseSelectionReveal.control = "stop"
        m.browseTitle.opacity = 1
        m.browseInfo.opacity = 1
        m.browseReveal.control = "stop"
        m.browseFocus.opacity = 1
        m.browseFocus.translation = [0,0]
    end if
    m.browseMode = browse
    m.browseFocus.visible = browse
    m.browseSurface.visible = browse
    m.heroStage.visible = not browse
    m.heroFinish.visible = not browse
    m.heroControls.visible = not browse
    m.heroCopy.visible = not browse and not m.directNotice.visible
    m.rows.visible = not browse
    m.positionMeter.visible = false
    updateDirectHomeIndicator()
    m.projectLight.visible = not browse
    if browse
        m.projectWindow.clippingRect = [104,205,912,512]
        refreshGlassBrowse()
        syncGlassBrowseCopy()
        if changed and cfgRead("reduceMotion", "0") <> "1" then m.browseReveal.control = "start"
    else
        m.projectWindow.clippingRect = [104,144,1712,520]
        clearGlassPreviews()
        if homeFocusedContent() <> invalid then m.rows.jumpToRowItem = m.homePosition
    end if
    relayoutGlassProjection()
end sub

sub relayoutGlassProjection()
    if m.projectRequest = invalid then return
    if m.browseMode then layoutGlassEditorial(m.projectRequest.active = m.projectRequest.fallback)
    for each art in [m.projectFrame, m.projectPending]
        if art <> invalid
            layout = cinemaGlassStage(art.uri = m.projectRequest.fallback, m.browseMode)
            art.translation = layout.xy
            art.width = layout.width
            art.height = layout.height
        end if
    end for
end sub

sub moveGlassBrowse(key as string)
    if m.rows.content = invalid then return
    counts = []
    for i = 0 to m.rows.content.getChildCount() - 1
        counts.Push(m.rows.content.getChild(i).getChildCount())
    end for
    target = cinemaGlassMove(counts, m.homePosition, key)
    if target = invalid then return
    if target[0] = m.homePosition[0] and target[1] = m.homePosition[1] then return
    m.homePosition = target
    c = homeFocusedContent()
    if c = invalid then return
    if cinemaHeroVisualKey(strOr(c.metaType), strOr(c.metaId)) <> m.heroVisualKey
        ' Show the new local title immediately; never leave old art under it.
        cancelGlassMetadata()
        clearProjection()
        m.heroKey = ""
    end if
    refreshGlassBrowse()
    m.browseSelectionReveal.control = "stop"
    m.browseTitle.opacity = 1
    m.browseInfo.opacity = 1
    if cfgRead("reduceMotion", "0") <> "1" and screenIsActive() then m.browseSelectionReveal.control = "start"
    m.heroTimer.control = "stop"
    m.heroTimer.control = "start"
end sub

' Cancel old title work without waiting for the network; observers reject detached task results.
sub cancelGlassMetadata()
    m.directMetaDelay.control = "stop"
    if m.directMetaTask <> invalid
        m.directMetaTask.unobserveField("result")
        m.directMetaTask.control = "stop"
        m.directMetaTask = invalid
    end if
    if m.heroMetaTask <> invalid
        m.heroMetaTask.unobserveField("result")
        m.heroMetaTask.control = "stop"
        m.heroMetaTask = invalid
    end if
    if m.ptTask <> invalid
        m.ptTask.unobserveField("result")
        m.ptTask.control = "stop"
        m.ptTask = invalid
    end if
end sub

' Portrait artwork has its own editorial column rather than a letterboxed widescreen tile.
sub layoutGlassEditorial(portrait as boolean)
    frame = cinemaBrowseEditorial(portrait)
    m.browseOutline.width = frame.outlineWidth
    m.browseSurface.width = frame.outlineWidth
    m.browseShade.visible = not portrait
    m.browseTitle.translation = frame.title
    m.browseTitle.width = frame.width
    m.browseTitle.height = frame.titleHeight
    m.browseTitle.vertAlign = "center"
    m.browseInfo.translation = frame.info
    m.browseInfo.width = frame.width
    m.browseDesc.translation = frame.desc
    m.browseDesc.width = frame.width
    m.browseDesc.height = frame.descHeight
    m.browseDesc.maxLines = frame.descLines
end sub

' Only the currently selected provider's movie is enriched, after D-pad settles.
sub scheduleDirectEditorial(c as object)
    key = directTitleIndexKey(strOr(c.metaType), strOr(c.metaId))
    if key = "" or not m.directTitleIndex.DoesExist(key) then return
    if m.directMetaCache.DoesExist(key)
        applyDirectEditorial(m.directMetaCache[key], c)
        return
    end if
    if m.directMetaBlocked or strOr(c.metaType) <> "movie" then return
    item = m.directTitleIndex[key].item
    if strOr(item.vodId) = "" then return
    if strOr(item.plot) <> "" and strOr(item.backdrop) <> "" then return
    m.directMetaFor = key
    m.directMetaDelay.control = "stop"
    m.directMetaDelay.control = "start"
end sub

sub onDirectEditorialDelay()
    try
        if m.directMetaBlocked or not screenIsActive() or not rokuDirectOnly() or m.scopeKey <> homeSourceScope() then return
        c = homeFocusedContent()
        if c = invalid then return
        key = directTitleIndexKey(strOr(c.metaType), strOr(c.metaId))
        if key <> m.directMetaFor or not m.directTitleIndex.DoesExist(key) then return
        if m.directMetaTask <> invalid or m.directMetaCache.DoesExist(key) then return
        item = m.directTitleIndex[key].item
        m.directMetaTask = startAddonTask({ kind: "directfilmmeta", url: m.directUrl, vodId: item.vodId }, "onDirectEditorial")
    catch e
        reportCrash("HomeScreen.directEditorialDelay", e)
    end try
end sub

sub onDirectEditorial(event as object)
    try
        if m.directMetaTask = invalid or not event.getRoSGNode().isSameNode(m.directMetaTask) then return
        m.directMetaTask.unobserveField("result")
        m.directMetaTask = invalid
        if not rokuDirectOnly() or m.scopeKey <> homeSourceScope() then return
        hit = event.getData()
        if type(hit) <> "roAssociativeArray" then hit = { ok: false }
        if hit.forbidden = true or hit.limited = true then m.directMetaBlocked = true
        key = m.directMetaFor
        if m.directMetaCache.Count() >= 40 then m.directMetaCache = {}
        m.directMetaCache[key] = hit
        c = homeFocusedContent()
        if c = invalid then return
        if key = directTitleIndexKey(strOr(c.metaType), strOr(c.metaId)) then applyDirectEditorial(hit, c)
    catch e
        reportCrash("HomeScreen.directEditorial", e)
    end try
end sub

sub applyDirectEditorial(hit as object, c as object)
    if hit.ok <> true then return
    if strOr(c.desc) = "" and strOr(hit.plot) <> ""
        m.heroDesc.text = cleanText(hit.plot)
        m.heroDesc.visible = true
        m.heroAction.translation = [150,552]
    end if
    art = sessionTitleArt(c.bg, c.HDPosterUrl)
    if art.wide = "" and strOr(hit.backdrop) <> ""
        requestProjection(cinemaHeroVisualKey(strOr(c.metaType), strOr(c.metaId)), hit.backdrop, art.portrait)
    end if
    if m.browseMode then syncGlassBrowseCopy()
end sub
