' Logical selection is independent of native RowList rendering. At most 3 adjacent posters and 7 peeks.
sub initGlassHome()
    m.browseMode = false
    m.homePosition = [0,0]
    m.railLayer = m.top.findNode("railLayer")
    m.browseFocus = m.top.findNode("browseFocus")
    m.browseReveal = m.top.findNode("glassBrowseReveal")
    m.browseSurface = m.top.findNode("browseSurface")
    m.heroStage = m.top.findNode("heroStage")
    m.heroFinish = m.top.findNode("heroFinish")
    m.heroControls = m.top.findNode("heroControls")
    m.projectWindow = m.top.findNode("projectionWindow")
    m.browseShelf = m.top.findNode("browseShelf")
    m.browseCount = m.top.findNode("browseCount")
    m.browseTitle = m.top.findNode("browseTitle")
    m.browseInfo = m.top.findNode("browseInfo")
    m.browseDesc = m.top.findNode("browseDesc")
    m.browseNext = m.top.findNode("browseNext")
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
    end for
    m.browseShelf.text = ""
    m.browseCount.text = ""
    m.browseTitle.text = ""
    m.browseInfo.text = ""
    m.browseDesc.text = ""
    m.browseNext.text = ""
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
    for i = 0 to m.browseNeighbors.Count() - 1
        target = column + i + 1
        item = invalid
        if target < shelf.getChildCount() then item = shelf.getChild(target)
        bindGlassPreview(m.browseNeighbors[i], item)
    end for
    nextShelf = invalid
    if row+1 < m.rows.content.getChildCount() then nextShelf = m.rows.content.getChild(row+1)
    m.browseNext.text = ""
    if nextShelf <> invalid then m.browseNext.text = nextShelf.title
    for i = 0 to m.browsePeeks.Count() - 1
        item = invalid
        if nextShelf <> invalid
            if i < nextShelf.getChildCount() then item = nextShelf.getChild(i)
        end if
        bindGlassPreview(m.browsePeeks[i], item)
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
    m.projectLight.visible = not browse
    if browse
        m.projectWindow.clippingRect = [104,205,912,512]
        refreshGlassBrowse()
        syncGlassBrowseCopy()
        if changed and cfgRead("reduceMotion", "0") <> "1" then m.browseReveal.control = "start"
    else
        m.projectWindow.clippingRect = [104,144,1712,620]
        clearGlassPreviews()
        if homeFocusedContent() <> invalid then m.rows.jumpToRowItem = m.homePosition
    end if
    relayoutGlassProjection()
end sub

sub relayoutGlassProjection()
    if m.projectRequest = invalid then return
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
    m.heroTimer.control = "stop"
    m.heroTimer.control = "start"
end sub

' Cancel old title work without waiting for the network; observers reject detached task results.
sub cancelGlassMetadata()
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
