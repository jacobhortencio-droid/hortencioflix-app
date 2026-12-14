sub init()
    m.surface = m.top.findNode("surface")
    m.marker = m.top.findNode("marker")
    m.number = m.top.findNode("number")
    m.name = m.top.findNode("name")
    m.play = m.top.findNode("play")
end sub

sub bindEpisode()
    item = m.top.itemContent
    m.name.text = ""
    m.number.text = ""
    if item <> invalid
        m.number.text = item.shortDescriptionLine1
        m.name.text = item.title
    end if
    if m.number.text = ""
        m.name.translation = [18,0]
        m.name.width = 850
    else
        m.name.translation = [163,0]
        m.name.width = 705
    end if
    focusEpisode()
end sub

sub focusEpisode()
    active = m.top.listHasFocus and (m.top.itemHasFocus or m.top.focusPercent >= 0.5)
    m.marker.visible = active
    m.play.visible = active
    m.surface.color = "0x241F1DFF"
    if active then m.surface.color = "0x5B422EFF"
end sub
