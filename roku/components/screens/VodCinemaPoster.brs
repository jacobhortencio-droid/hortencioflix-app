sub init()
    m.art = m.top.findNode("art")
    m.name = m.top.findNode("name")
    m.stroke = m.top.findNode("stroke")
    m.instant = false
    m.pendingArt = ""
    m.art.observeField("loadStatus", "onVodArt")
end sub

sub bind()
    item = m.top.itemContent
    m.pendingArt = ""
    m.art.opacity = 0
    if item = invalid
        m.name.text = ""
        m.art.uri = ""
        m.stroke.opacity = 0
        return
    end if
    m.name.text = item.title
    m.pendingArt = item.HDPosterUrl
    if m.pendingArt <> "" and m.art.uri = m.pendingArt and m.art.loadStatus = "ready"
        m.art.opacity = 1
    else
        m.art.uri = m.pendingArt
    end if
    m.instant = item.vodInstant = true
    paint()
end sub

sub onVodArt()
    if m.pendingArt = "" or m.art.uri <> m.pendingArt then return
    m.art.opacity = 0
    if m.art.loadStatus = "ready" then m.art.opacity = 1
end sub

sub paint()
    if m.top.itemContent = invalid or not m.top.gridHasFocus
        m.stroke.opacity = 0
    else if m.instant
        m.stroke.opacity = 0
        if m.top.itemHasFocus then m.stroke.opacity = 1
    else
        m.stroke.opacity = m.top.focusPercent
    end if
end sub
