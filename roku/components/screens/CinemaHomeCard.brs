sub init()
    for each id in ["tile", "stroke", "surface", "fallback", "art", "caption", "title", "info", "track", "progress"]
        m[id] = m.top.findNode(id)
    end for
    m.wide = false
    m.reduced = true
    m.pending = ""
    m.backup = ""
    m.fraction = 0.0
    m.art.observeField("loadStatus", "onCinemaCardArt")
end sub

sub onCinemaCard()
    item = m.top.itemContent
    m.pending = ""
    m.backup = ""
    m.art.opacity = 0
    m.fallback.visible = true
    m.fraction = 0.0
    m.title.text = ""
    m.fallback.text = ""
    m.info.text = ""
    m.wide = false
    m.reduced = cfgRead("reduceMotion", "0") = "1"
    if item = invalid
        m.art.uri = ""
        onCinemaCardFocus()
        return
    end if
    if item.hasField("cinemaWide") then m.wide = item.cinemaWide
    name = item.title
    if Left(item.metaId, 2) <> "tt" then name = sessionDisplayTitle(name)
    if name = "" then name = "Sem título"
    m.title.text = name
    m.fallback.text = name
    kind = "TÍTULO"
    if item.metaType = "movie" then kind = "FILME"
    if item.metaType = "series" then kind = "SÉRIE"
    m.fraction = item.progress
    if m.fraction < 0 then m.fraction = 0
    if m.fraction > 1 then m.fraction = 1
    m.info.text = kind
    if m.fraction > 0 then m.info.text = kind + " · " + Int(100*m.fraction).ToStr() + "% visto"
    if m.wide then m.fallback.text = kind
    art = sessionTitleArt(item.bg, item.HDPosterUrl)
    m.pending = art.portrait
    m.art.loadDisplayMode = "scaleToFit"
    if m.wide and art.wide <> ""
        m.pending = art.wide
        m.backup = art.portrait
        m.art.loadDisplayMode = "scaleToZoom"
    end if
    frame = cinemaHomeCardFrame(m.wide, 1.0)
    m.art.loadWidth = frame.slotWidth - 6
    m.art.loadHeight = frame.artHeight - 6
    if m.pending <> "" and m.art.uri = m.pending and m.art.loadStatus = "ready"
        m.art.opacity = 1
        m.fallback.visible = false
    else
        m.fallback.visible = true
        m.art.uri = m.pending
    end if
    onCinemaCardFocus()
end sub

sub onCinemaCardArt()
    if m.pending = "" or m.art.uri <> m.pending then return
    if m.art.loadStatus = "ready"
        m.art.opacity = 1
        m.fallback.visible = false
    else if m.art.loadStatus = "failed"
        m.art.opacity = 0
        m.fallback.visible = true
        if m.backup <> "" and m.backup <> m.pending
            m.pending = m.backup
            m.backup = ""
            m.art.loadDisplayMode = "scaleToFit"
            m.art.uri = m.pending
        end if
    end if
    onCinemaCardFocus()
end sub

sub onCinemaCardFocus()
    amount = 0.0
    if m.top.itemContent <> invalid and m.top.rowListHasFocus
        amount = m.top.focusPercent
        if m.reduced
            amount = 0.0
            if m.top.itemHasFocus then amount = 1.0
        end if
    end if
    frame = cinemaHomeCardFrame(m.wide, amount)
    m.tile.translation = [frame.left, 0]
    m.stroke.width = frame.width
    m.stroke.opacity = amount
    ' A recycled empty slot must not show old artwork or a progress track.
    m.tile.visible = m.top.itemContent <> invalid
    m.surface.width = frame.width - 6
    m.art.width = frame.width - 6
    m.art.height = frame.artHeight - 6
    m.fallback.width = frame.width - 24
    m.fallback.height = frame.artHeight - 80
    m.caption.width = frame.width - 6
    m.title.width = frame.width - 24
    m.info.width = frame.width - 24
    m.track.width = frame.width - 6
    m.track.visible = m.fraction > 0
    m.progress.width = Int((frame.width - 6)*m.fraction)
    if m.wide
        m.caption.translation = [3,194]
        m.caption.height = 103
        m.title.translation = [12,204]
        m.info.translation = [12,268]
        m.caption.opacity = 1
        m.title.opacity = 1
        m.info.opacity = 1
    else
        m.caption.translation = [3,218]
        m.caption.height = 79
        m.title.translation = [12,220]
        m.info.translation = [12,274]
        caption = amount
        if m.art.opacity = 0 then caption = 0
        m.caption.opacity = caption
        m.title.opacity = caption
        m.info.opacity = caption
    end if
end sub
