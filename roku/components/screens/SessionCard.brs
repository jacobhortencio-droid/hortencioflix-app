sub init()
    m.tile = m.top.findNode("tile")
    m.stroke = m.top.findNode("stroke")
    m.name = m.top.findNode("name")
    m.kind = m.top.findNode("type")
    m.image = m.top.findNode("image")
    m.progress = m.top.findNode("progress")
    m.image.observeField("loadStatus", "onSessionCardArt")
    m.pending = ""
    m.retryPoster = ""
    m.reduced = true
end sub

sub onSessionCard()
    item = m.top.itemContent
    m.reduced = cfgRead("reduceMotion", "0") = "1"
    m.progress.width = 0
    m.name.text = ""
    m.kind.text = ""
    m.retryPoster = ""
    m.pending = ""
    if item = invalid
        m.image.opacity = 0
        m.image.uri = ""
        return
    end if
    m.name.text = item.title
    if item.metaType = "movie" then m.kind.text = "FILME"
    if item.metaType = "series" then m.kind.text = "SÉRIE"
    if item.progress > 0.01
        p = item.progress
        if p > 1 then p = 1
        m.progress.width = Int(345*p)
    end if
    art = sessionTitleArt(item.bg, item.HDPosterUrl)
    if art.wide <> ""
        m.retryPoster = art.portrait
        sessionCardArt(art.wide, false)
    else
        sessionCardArt(art.portrait, true)
    end if
    onSessionCardFocus()
end sub

sub sessionCardArt(uri as string, portrait as boolean)
    m.pending = uri
    m.image.opacity = 0
    m.image.translation = [0,0]
    m.image.width = 376
    m.image.loadDisplayMode = "scaleToZoom"
    if portrait
        m.image.translation = [157,0]
        m.image.width = 219
        m.image.loadDisplayMode = "scaleToFit"
    end if
    if uri <> "" and m.image.uri = uri and m.image.loadStatus = "ready"
        m.image.opacity = 1
    else if uri <> m.image.uri
        m.image.uri = uri
    end if
end sub

sub onSessionCardArt()
    if m.pending = "" or m.image.uri <> m.pending then return
    if m.image.loadStatus = "ready"
        m.image.opacity = 1
    else if m.image.loadStatus = "failed" and m.retryPoster <> "" and m.retryPoster <> m.pending
        uri = m.retryPoster
        m.retryPoster = ""
        sessionCardArt(uri, true)
    end if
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
    if not m.reduced then s = 1.0 + 0.025*amount
    m.tile.scale = [s,s]
    m.stroke.opacity = amount
end sub
