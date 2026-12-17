sub init()
    m.labels = []
    m.fills = []
    m.lines = []
    m.index = 1
    for i = 0 to 5
        m.labels.Push(m.top.findNode("navLabel" + i.ToStr()))
        m.fills.Push(m.top.findNode("navFill" + i.ToStr()))
        m.lines.Push(m.top.findNode("navLine" + i.ToStr()))
    end for
    paintNav()
end sub

sub paintNav()
    if m.labels = invalid then return
    buttons = m.top.buttons
    if buttons = invalid then return
    count = buttons.Count()
    if count > 6 then count = 6
    if m.index < 0 or m.index >= count then m.index = 0
    for i = 0 to 5
        label = ""
        if i < count then label = buttons[i]
        m.labels[i].text = label
        m.fills[i].visible = m.top.navFocused and i = m.index and i < count
        m.lines[i].visible = i = m.top.activeIndex and i < count
        m.labels[i].color = "0xD4DCE5FF"
        if m.fills[i].visible or m.lines[i].visible then m.labels[i].color = "0xFFFFFFFF"
    end for
end sub

sub onNavFocus()
    if m.labels = invalid then return
    if m.top.navFocused then m.index = m.top.activeIndex
    paintNav()
end sub

function onKeyEvent(key as string, press as boolean) as boolean
    if not press or not m.top.hasFocus() then return false
    if m.top.buttons = invalid then return false
    count = m.top.buttons.Count()
    if count > 6 then count = 6
    if count = 0 then return false
    if key = "left" and m.index > 0
        m.index = m.index - 1
    else if key = "right"
        if m.index + 1 < count then m.index = m.index + 1
    else if key = "OK" or key = "ok"
        if m.index >= 0 and m.index < count then m.top.buttonSelected = m.index
        return true
    else
        return false
    end if
    paintNav()
    return true
end function
