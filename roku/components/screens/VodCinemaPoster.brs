sub init()
    m.art = m.top.findNode("art")
    m.name = m.top.findNode("name")
    m.stroke = m.top.findNode("stroke")
    m.instant = false
end sub

sub bind()
    item = m.top.itemContent
    if item = invalid
        m.name.text = ""
        m.art.uri = ""
        return
    end if
    m.name.text = item.title
    m.art.uri = item.HDPosterUrl
    m.instant = item.vodInstant = true
    paint()
end sub

sub paint()
    if not m.top.gridHasFocus
        m.stroke.opacity = 0
    else if m.instant
        m.stroke.opacity = 0
        if m.top.itemHasFocus then m.stroke.opacity = 1
    else
        m.stroke.opacity = m.top.focusPercent
    end if
end sub
