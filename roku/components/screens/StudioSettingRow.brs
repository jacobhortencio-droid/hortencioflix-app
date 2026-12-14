sub init()
    m.fill = m.top.findNode("focusFill")
    m.marker = m.top.findNode("marker")
    m.name = m.top.findNode("name")
    m.value = m.top.findNode("value")
end sub

sub bind()
    m.name.text = ""
    m.value.text = ""
    if m.top.itemContent <> invalid
        m.name.text = m.top.itemContent.title
        m.value.text = m.top.itemContent.description
    end if
    paint()
end sub

sub paint()
    focused = m.top.listHasFocus and m.top.itemHasFocus
    m.fill.visible = focused
    m.marker.visible = focused
end sub
