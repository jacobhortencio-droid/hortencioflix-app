sub init()
    m.tile = m.top.findNode("tile")
    m.stroke = m.top.findNode("stroke")
    m.name = m.top.findNode("name")
    m.kind = m.top.findNode("type")
    m.image = m.top.findNode("image")
    m.progress = m.top.findNode("progress")
    m.image.observeField("loadStatus", "onSessionCardArt")
    m.pending = ""
    m.captionShade = m.top.findNode("captionShade")
    m.focusTitle = m.top.findNode("focusTitle")
    m.reduced = true
end sub

sub onSessionCard()
    item = m.top.itemContent
    m.reduced = cfgRead("reduceMotion", "0") = "1"
    m.progress.width = 0
    m.name.text = ""
    m.kind.text = ""
    m.focusTitle.text = ""
    m.focusTitle.opacity = 0
    m.captionShade.opacity = 0
    m.pending = ""
    if item = invalid
        m.image.opacity = 0
        m.image.uri = ""
        return
    end if
    m.name.text = item.title
    if Left(item.metaId, 2) <> "tt" then m.name.text = sessionDisplayTitle(item.title)
    m.focusTitle.text = m.name.text
    if item.metaType = "movie" then m.kind.text = "FILME"
    if item.metaType = "series" then m.kind.text = "SÉRIE"
    if item.progress > 0.01
        p = item.progress
        if p > 1 then p = 1
        m.progress.width = Int(202*p)
    end if
    m.pending = sessionProviderArt(item.HDPosterUrl)
    m.image.opacity = 0
    if m.pending <> "" and m.image.uri = m.pending and m.image.loadStatus = "ready"
        m.image.opacity = 1
    else if m.pending <> m.image.uri
        m.image.uri = m.pending
    end if
    onSessionCardFocus()
end sub

sub onSessionCardArt()
    if m.pending = "" or m.image.uri <> m.pending then return
    m.image.opacity = 0
    if m.image.loadStatus = "ready" then m.image.opacity = 1
    onSessionCardFocus()
end sub

sub onSessionCardFocus()
    amount = 0
    if m.top.rowListHasFocus
        amount = m.top.focusPercent
        if m.reduced
            amount = 0
            if m.top.itemHasFocus then amount = 1
        end if
    end if
    s = 1.0
    if not m.reduced then s = 1.0 + 0.045*amount
    m.tile.scale = [s,s]
    m.stroke.opacity = amount
    caption = amount
    if m.image.opacity = 0 then caption = 0
    m.captionShade.opacity = caption
    m.focusTitle.opacity = caption
end sub
