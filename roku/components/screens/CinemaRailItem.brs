sub init()
    m.fill = m.top.findNode("focusFill")
    m.marker = m.top.findNode("marker")
    m.glyph = m.top.findNode("glyph")
    m.caption = m.top.findNode("caption")
    m.home = false
    m.instant = false
    paint()
end sub

sub bind()
    item = m.top.itemContent
    if item = invalid
        m.glyph.uri = ""
        m.caption.text = ""
        m.home = false
    else
        m.glyph.uri = item.HDPosterUrl
        m.caption.text = item.title
        m.home = item.railAction = "home"
        m.instant = item.railInstant = true
    end if
    paint()
end sub

sub paint()
    m.caption.visible = m.top.listHasFocus
    amount = 0
    if m.top.listHasFocus
        amount = m.top.focusPercent
        if m.instant
            amount = 0
            if m.top.itemHasFocus then amount = 1
        end if
    end if
    m.fill.width = 70
    if not m.instant and m.top.listHasFocus then m.fill.width = 70 + Int(216 * amount)
    if m.instant and m.top.listHasFocus then m.fill.width = 286
    m.fill.opacity = amount
    m.marker.visible = amount > 0.2 or (m.home and not m.top.listHasFocus)
    m.glyph.opacity = 0.80
    if m.home or amount > 0.2 then m.glyph.opacity = 1
end sub
