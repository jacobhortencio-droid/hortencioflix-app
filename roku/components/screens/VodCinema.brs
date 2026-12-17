' Cinema presentation only: account selection, eligibility, streams and episodes
' remain owned by IptvScreen and its existing playback functions.
sub initVodCinema()
    m.cinemaStage = m.top.findNode("cinemaStage")
    m.vodGrid = m.top.findNode("vodGrid")
    m.cinemaTitle = m.top.findNode("cinemaTitle")
    m.cinemaMeta = m.top.findNode("cinemaMeta")
    m.cinemaDesc = m.top.findNode("cinemaDesc")
    m.cinemaArt = m.top.findNode("cinemaArt")
    m.cinemaDetail = m.top.findNode("cinemaDetail")
    m.cinemaDetailButton = m.top.findNode("cinemaDetailButton")
    m.cinemaDetailButton.observeField("buttonSelected", "onCinemaDetailAction")
    m.vodGrid.observeField("itemFocused", "onCinemaPosterFocused")
    m.vodGrid.observeField("itemSelected", "onCinemaPosterSelected")
    m.cinemaDetailAnchor = invalid
    m.cinemaEpisodeArt = ""
end sub

function vodCinemaGridMode() as boolean
    return m.top.catalogOnly and m.episodeTitle = ""
end function

function vodResultFocus() as object
    if vodCinemaGridMode() then return m.vodGrid
    return m.channelsList
end function

sub jumpVodResult(index as integer)
    if index < 0 or index >= m.view.Count() then return
    target = vodResultFocus()
    target.jumpToItem = index
    if vodCinemaGridMode() then paintCinemaTitle(index)
end sub

sub activateVodCinema()
    m.cinemaStage.visible = true
    m.top.findNode("liveBackdrop").visible = false
    m.top.findNode("liveMarker").visible = false
    m.top.findNode("liveLeftPanel").visible = false
    m.top.findNode("liveCategoryRule").visible = false
    m.top.findNode("liveRightPanel").visible = false
    m.top.findNode("liveEpgBackground").visible = false
    m.top.findNode("liveEpgRule").visible = false
    m.epgLabel.visible = false
    m.header.font = m.cinemaTitle.font
    m.header.color = "0xF5F2EDFF"
    m.header.translation = [294,69]
    m.header.width = 1518
    m.header.height = 54
    m.summary.translation = [294,126]
    m.summary.width = 1518
    m.summary.font = m.cinemaMeta.font
    m.summary.color = "0xE6D7DEFF"
    m.top.findNode("categoryHeading").translation = [120,200]
    m.groupsList.translation = [110,251]
    m.groupsList.itemSize = [340,54]
    m.groupsList.itemSpacing = [0,7]
    m.groupsList.font = m.cinemaMeta.font
    m.groupsList.focusedFont = m.cinemaMeta.font
    m.viewHeading.translation = [512,172]
    m.viewHeading.width = 1030
    m.viewHeading.color = "0xF5F2EDFF"
    m.channelsList.translation = [510,421]
    m.channelsList.itemSize = [1162,58]
    m.channelsList.numRows = 9
    m.status.translation = [520,449]
    m.status.width = 1188
    m.status.height = 90
    m.top.findNode("hint").translation = [512,989]
    m.top.findNode("hint").width = 1296
    m.vodGrid.visible = false
    m.channelsList.visible = false
    resetVodCinema()
end sub

sub resetVodCinema()
    m.cinemaDetail.visible = false
    m.cinemaDetailAnchor = invalid
    m.cinemaEpisodeArt = ""
    m.vodGrid.content = invalid
    m.vodGrid.visible = false
    m.top.findNode("cinemaArtFrame").visible = false
    m.top.findNode("cinemaDetailArt").uri = ""
    m.top.findNode("cinemaDetailTitle").text = ""
    m.top.findNode("cinemaDetailMeta").text = ""
    m.top.findNode("cinemaDetailDesc").text = ""
    m.top.findNode("cinemaDetailProgress").text = ""
    if m.top.catalogOnly
        m.channelsList.visible = false
        m.cinemaTitle.text = ""
        m.cinemaMeta.text = ""
        m.cinemaDesc.text = ""
        m.cinemaArt.uri = ""
        m.cinemaArt.visible = false
    end if
end sub

sub showCinemaResults(content as object)
    if vodCinemaGridMode()
        m.channelsList.visible = false
        m.channelsList.content = invalid
        m.vodGrid.content = content
        m.vodGrid.visible = m.view.Count() > 0
        m.top.findNode("cinemaArtFrame").visible = m.view.Count() > 0
        if m.view.Count() > 0 then m.vodGrid.jumpToItem = 0
        paintCinemaTitle(0)
    else
        m.vodGrid.visible = false
        m.vodGrid.content = invalid
        m.channelsList.visible = true
        m.channelsList.content = content
        m.top.findNode("cinemaArtFrame").visible = true
        m.cinemaTitle.text = cleanText(m.episodeTitle)
        m.cinemaMeta.text = "SÉRIE DA LISTA   ·   ESCOLHER EPISÓDIO"
        m.cinemaDesc.text = "Usa Voltar para regressar à série e à mesma posição no catálogo."
        m.cinemaArt.uri = m.cinemaEpisodeArt
        m.cinemaArt.visible = m.cinemaEpisodeArt <> ""
    end if
end sub

sub paintCinemaTitle(index as integer)
    if not vodCinemaGridMode() then return
    if index < 0 or index >= m.view.Count() or not directSourceCurrent()
        m.cinemaTitle.text = ""
        m.cinemaMeta.text = ""
        m.cinemaDesc.text = ""
        m.cinemaArt.uri = ""
        m.cinemaArt.visible = false
        return
    end if
    item = m.view[index]
    m.cinemaTitle.text = sessionDisplayTitle(cleanText(item.name))
    m.cinemaMeta.text = cinemaVodBadge(item.mediaType, strOr(item.year))
    m.cinemaDesc.text = cleanText(strOr(item.plot))
    if m.cinemaDesc.text = "" then m.cinemaDesc.text = "Premir OK para ver os detalhes."
    m.cinemaArt.visible = strOr(item.logo) <> ""
    if m.cinemaArt.uri <> strOr(item.logo) then m.cinemaArt.uri = strOr(item.logo)
end sub

sub onCinemaPosterFocused()
    try
        if m.vodGrid.visible then paintCinemaTitle(m.vodGrid.itemFocused)
    catch e
        reportCrash("IptvScreen.onCinemaPosterFocused", e)
    end try
end sub

sub onCinemaPosterSelected()
    try
        if m.vodGrid.visible and m.vodGrid.isInFocusChain()
            if rokuDirectOnly()
                publishVodTitle(m.vodGrid.itemSelected, false)
            else
                openCinemaDetail(m.vodGrid.itemSelected)
            end if
        end if
    catch e
        reportCrash("IptvScreen.onCinemaPosterSelected", e)
    end try
end sub

sub openCinemaDetail(index as integer)
    if not vodCinemaGridMode() or index < 0 or index >= m.view.Count() then return
    if not directSourceCurrent()
        invalidateDirectView()
        return
    end if
    item = m.view[index]
    id = strOr(item.directKey)
    if id = "" or (adultLocked() and isAdultText(strOr(item.name))) then return

    m.cinemaDetailAnchor = { key: id, index: index, page: m.vodPage, generation: m.sourceGeneration }
    m.top.findNode("cinemaDetailTitle").text = cleanText(item.name)
    m.top.findNode("cinemaDetailMeta").text = cinemaVodBadge(item.mediaType, strOr(item.year))
    desc = cleanText(strOr(item.plot))
    if desc = "" then desc = "Este título veio da lista selecionada. O fornecedor não disponibilizou uma sinopse."
    m.top.findNode("cinemaDetailDesc").text = desc
    art = m.top.findNode("cinemaDetailArt")
    art.uri = strOr(item.logo)
    art.visible = art.uri <> ""
    record = directHistoryFind(directHistoryRows(), m.directSourceKey, id)
    progress = ""
    hasResume = false
    if record <> invalid
        if record.done = true
            progress = "Já visto neste perfil"
            if item.mediaType = "series" then progress = "Com episódios vistos neste perfil"
        else if record.t <> invalid and record.t > 0
            hasResume = true
            progress = "Progresso neste perfil · " + formatTime(Int(record.t))
        end if
    end if
    m.top.findNode("cinemaDetailProgress").text = progress
    m.cinemaDetailButton.buttons = [cinemaVodPrimaryAction(item.mediaType, hasResume)]
    m.cinemaDetail.visible = true
    focusOn(m.cinemaDetailButton)
end sub

sub closeCinemaDetail(restore as boolean)
    anchor = m.cinemaDetailAnchor
    m.cinemaDetail.visible = false
    m.cinemaDetailAnchor = invalid
    m.top.findNode("cinemaDetailArt").uri = ""
    if not restore then return
    if not directSourceCurrent()
        invalidateDirectView()
        return
    end if
    focusOn(vodResultFocus())
    if anchor <> invalid and anchor.index >= 0 and anchor.index < m.view.Count()
        if cinemaVodAnchorValid(anchor, m.sourceGeneration, m.vodPage, strOr(m.view[anchor.index].directKey)) then jumpVodResult(anchor.index)
    end if
end sub

sub onCinemaDetailAction()
    try
        if not m.cinemaDetail.visible or m.cinemaDetailAnchor = invalid then return
        if not directSourceCurrent()
            invalidateDirectView()
            return
        end if
        anchor = m.cinemaDetailAnchor
        if anchor.index < 0 or anchor.index >= m.view.Count() then return
        item = m.view[anchor.index]
        if not cinemaVodAnchorValid(anchor, m.sourceGeneration, m.vodPage, strOr(item.directKey)) then return
        closeCinemaDetail(true)
        playChannelAt(anchor.index)
    catch e
        reportCrash("IptvScreen.onCinemaDetailAction", e)
    end try
end sub

sub onVodReturn()
    try
        if not m.top.catalogOnly or not m.vodMode or m.cur < 0 then return
        if not directSourceCurrent()
            invalidateDirectView()
            return
        end if
        if m.rawView = invalid or m.view.Count() = 0 or m.cinemaDetail.visible or m.episodeTask <> invalid then return
        focusBefore = vodResultFocus()
        if not focusBefore.isInFocusChain() then return
        index = focusBefore.itemFocused
        if index < 0 or index >= m.view.Count() then return
        id = strOr(m.view[index].directKey)
        showChannels(m.rawView, m.vodPage)
        if index < m.view.Count() and strOr(m.view[index].directKey) = id then jumpVodResult(index)
        focusOn(vodResultFocus())
    catch e
        reportCrash("IptvScreen.onVodReturn", e)
    end try
end sub

' The catalogue and Home use the same title screen, identity and playback contract.
sub publishVodTitle(index as integer, watch as boolean)
    if not vodCinemaGridMode() or index < 0 or index >= m.view.Count() then return
    if not directSourceCurrent()
        invalidateDirectView()
        return
    end if
    item = m.view[index]
    group = strOr(item.searchGroup)
    if Left(m.curGroupKey, 1) = "g"
        i = Int(Val(Mid(m.curGroupKey, 2)))
        if i >= 0 and i < m.groups.Count() then group = strOr(m.groups[i].title)
    end if
    selection = { item: item, group: group, profile: currentProfileId(), source: m.loadingUrl, sourceKey: m.directSourceKey, mode: rokuVodMode(), action: directTitleAction(strOr(item.mediaType), watch) }
    if directTitleCurrent(selection)
        stopSearchScan()
        m.top.directTitleSelected = selection
    else
        m.status.text = "O título ou a fonte já não está disponível."
    end if
end sub
