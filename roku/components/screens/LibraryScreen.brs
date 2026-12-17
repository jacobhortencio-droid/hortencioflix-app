sub init()
    m.shelves = m.top.findNode("shelves")
    m.profile = m.top.findNode("profile")
    m.section = m.top.findNode("section")
    m.title = m.top.findNode("title")
    m.art = m.top.findNode("art")
    m.artReveal = m.top.findNode("artReveal")
    m.track = m.top.findNode("progressTrack")
    m.bar = m.top.findNode("progressBar")
    m.progressCaption = m.top.findNode("progressCaption")
    m.hint = m.top.findNode("hint")
    m.empty = m.top.findNode("empty")
    m.libraryRows = []
    m.art.observeField("loadStatus", "revealLibraryArt")
    m.shelves.observeField("rowItemFocused", "updateLibraryFeature")
    m.shelves.observeField("rowItemSelected", "openLibraryTitle")
    m.top.observeField("focusedChild", "focusLibrary")
    m.global.observeFieldScoped("library", "refreshLibrary")
    m.global.observeFieldScoped("syncState", "refreshLibrary")
    refreshLibrary()
end sub

sub closeLibrary()
    m.global.unobserveFieldScoped("library")
    m.global.unobserveFieldScoped("syncState")
end sub

sub focusLibrary()
    if m.top.hasFocus() and m.shelves.visible then m.shelves.setFocus(true)
end sub

sub refreshLibrary()
    try
        focused = itemFromRowFocus(m.shelves)
        position = [0, 0]
        rows = []
        resumeItems = continueRowItems()
        if resumeItems.Count() > 0 then rows.Push({ title: "Continuar a ver", items: resumeItems, resume: true })
        if not isKidProfile()
            if currentProfileId() = "main"
                saved = libraryRowItems()
                if saved.Count() > 0 then rows.Push({ title: "Guardados no Stremio", items: saved })
            end if
            rows.Append(listRows())
        end if
        if focused <> invalid
            old = m.shelves.rowItemFocused
            if old[0] >= 0 and old[0] < m.libraryRows.Count()
                oldSection = m.libraryRows[old[0]].title
                for r = 0 to rows.Count() - 1
                    if rows[r].title = oldSection
                        for c = 0 to rows[r].items.Count() - 1
                            if rows[r].items[c].id = focused.id then position = [r, c]
                        end for
                        exit for
                    end if
                end for
            end if
        end if
        m.libraryRows = rows
        m.profile.text = "Perfil de " + cleanText(strOr(currentProfile().n))
        m.shelves.content = buildRowContent(rows)
        m.shelves.visible = rows.Count() > 0
        m.empty.visible = not m.shelves.visible
        m.empty.text = "Quando começares a ver um título, podes retomá-lo aqui."
        if currentProfileId() = "main" and strOr(m.global.syncState) = "running" then m.empty.text = "A sincronizar os títulos guardados…"
        if m.shelves.visible
            m.shelves.jumpToRowItem = position
            if m.top.hasFocus() then focusLibrary()
        else if m.top.isInFocusChain()
            m.top.setFocus(true)
        end if
        updateLibraryFeature()
    catch e
        reportCrash("LibraryScreen.refreshLibrary", e)
    end try
end sub

sub updateLibraryFeature()
    position = m.shelves.rowItemFocused
    cell = rowCell(m.shelves, position)
    m.section.text = ""
    m.title.text = "O teu espaço"
    m.hint.text = "Para guardar um título, abre os Detalhes e escolhe uma lista."
    if isKidProfile() then m.hint.text = "Os filmes e séries que começares a ver ficam neste perfil."
    m.track.visible = false
    m.bar.visible = false
    m.progressCaption.visible = false
    m.progressCaption.text = ""
    uri = ""
    if cell <> invalid then uri = strOr(cell.HDPosterUrl)
    if m.art.uri <> uri
        m.artReveal.control = "stop"
        m.art.opacity = 0
        m.art.uri = uri
    end if
    if cell = invalid then return
    if position = invalid or position.Count() < 2 then return
    if position[0] < 0 or position[0] >= m.libraryRows.Count() then return
    row = m.libraryRows[position[0]]
    m.section.text = row.title
    m.title.text = cleanText(cell.title)
    info = strOr(cell.info)
    m.hint.text = "OK para ver detalhes e consultar as fontes."
    if info <> "" then m.hint.text = cleanText(info) + Chr(10) + m.hint.text
    if not boolOr(row.resume) then return
    progress = numOr(cell.progress, 0)
    if progress > 1 then progress = 1
    if progress > 0
        m.track.visible = true
        m.bar.visible = true
        m.bar.width = Int(578 * progress)
        pct = Int(100 * progress)
        m.progressCaption.text = pct.ToStr() + "% visto"
        m.progressCaption.visible = true
    end if
    m.hint.text = "OK para ver detalhes. Usa Play para continuar."
    if info <> "" then m.hint.text = cleanText(info) + Chr(10) + m.hint.text
end sub

sub revealLibraryArt()
    if m.art.loadStatus <> "ready" or m.art.uri = "" then return
    if cfgRead("reduceMotion", "0") = "1"
        m.art.opacity = 1
    else
        m.artReveal.control = "start"
    end if
end sub

sub openLibraryTitle()
    item = itemFromRowList(m.shelves)
    if item <> invalid then m.top.itemSelected = item
end sub

function onKeyEvent(key as string, press as boolean) as boolean
    if not press or key <> "play" or not m.shelves.hasFocus() then return false
    item = itemFromRowFocus(m.shelves)
    if item = invalid then return false
    position = m.shelves.rowItemFocused
    if position = invalid or position.Count() < 2 then return false
    if position[0] < 0 or position[0] >= m.libraryRows.Count() then return false
    row = m.libraryRows[position[0]]
    if boolOr(row.resume)
        item.autoPlay = true
        if item.videoId <> "" then item.autoVideo = item.videoId
    end if
    m.top.itemSelected = item
    return true
end function
