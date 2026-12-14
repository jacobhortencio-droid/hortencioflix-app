' An editorial guide panel bound to the focused live channel. No autoplay or new stream requests.
sub initLiveCinema()
    m.liveCinema = m.top.findNode("liveCinema")
    m.livePreview = m.top.findNode("livePreview")
    m.liveLogo = m.top.findNode("livePreviewLogo")
    m.liveName = m.top.findNode("livePreviewName")
    m.liveNow = m.top.findNode("livePreviewNow")
    m.liveTime = m.top.findNode("livePreviewTime")
    m.liveNext = m.top.findNode("livePreviewNext")
    m.liveCaption = m.top.findNode("livePreviewCaption")
    m.liveProgressTrack = m.top.findNode("liveProgressTrack")
    m.liveProgressFill = m.top.findNode("liveProgressFill")
end sub

sub activateLiveCinema()
    m.liveCinema.visible = true
    m.top.findNode("liveBackdrop").visible = false
    m.top.findNode("liveMarker").visible = false
    m.top.findNode("liveLeftPanel").visible = false
    m.top.findNode("liveCategoryRule").visible = false
    m.top.findNode("liveRightPanel").visible = false
    m.top.findNode("liveEpgBackground").visible = false
    m.top.findNode("liveEpgRule").visible = false
    m.epgLabel.visible = false
    m.header.font = m.liveName.font
    m.header.color = "0xF5F2EDFF"
    m.header.translation = [294,68]
    m.header.width = 1522
    m.header.height = 51
    m.summary.translation = [294,126]
    m.summary.width = 1522
    m.summary.font = m.liveTime.font
    m.summary.color = "0xE6D7DEFF"
    m.top.findNode("categoryHeading").translation = [118,178]
    m.top.findNode("categoryHeading").width = 324
    m.groupsList.translation = [108,233]
    m.groupsList.itemSize = [332,54]
    m.groupsList.itemSpacing = [0,8]
    m.groupsList.font = m.liveTime.font
    m.groupsList.focusedFont = m.liveTime.font
    m.viewHeading.translation = [501,178]
    m.viewHeading.width = 661
    m.viewHeading.color = "0xF4C6C4FF"
    m.channelsList.translation = [491,233]
    m.channelsList.itemSize = [676,64]
    m.channelsList.itemSpacing = [0,6]
    m.channelsList.numRows = 10
    m.status.translation = [522,425]
    m.status.width = 615
    m.top.findNode("hint").translation = [494,990]
    m.top.findNode("hint").width = 1300
    m.top.findNode("hint").text = "OK  Ver canal   ·   *  Guia e opções   ·   Esquerda  Categorias"
    m.livePreview.visible = false
    m.liveLogo.uri = ""
end sub

sub drawLiveCinema(channel as dynamic)
    if m.top.catalogOnly or not m.liveCinema.visible or m.vodMode then return
    m.livePreview.visible = channel <> invalid
    if channel = invalid
        m.liveLogo.uri = ""
        return
    end if

    url = strOr(channel.logo)
    if m.liveLogo.uri <> url then m.liveLogo.uri = url
    m.liveLogo.visible = url <> ""
    m.liveName.text = cleanText(channel.name)
    model = liveGuideAt(programmesFor(channel), nowEpoch())
    m.liveNow.text = "Sem informação neste guia"
    m.liveTime.text = ""
    m.liveProgressTrack.visible = model.current <> invalid
    m.liveProgressFill.visible = model.current <> invalid
    m.liveProgressFill.width = cinemaLiveProgressWidth(model.progress, 480)
    m.liveNext.text = "O fornecedor não indicou o programa seguinte."
    m.liveCaption.text = "Seleciona o canal para ver em direto."
    if model.current <> invalid
        m.liveNow.text = cleanText(model.current.t)
        m.liveTime.text = hhmm(model.current.s) + "  –  " + hhmm(model.current.e)
    end if
    if model.following <> invalid
        m.liveNext.text = hhmm(model.following.s) + "   " + cleanText(model.following.t)
    end if
end sub
