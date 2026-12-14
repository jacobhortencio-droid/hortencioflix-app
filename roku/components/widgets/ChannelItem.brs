sub init_x()
    m.logo = m.top.findNode("logo")
    m.logoBack = m.top.findNode("logoBack")
    m.name = m.top.findNode("name")
    m.fav = m.top.findNode("fav")
    m.now = m.top.findNode("now")
    m.off = m.top.findNode("off")
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("ChannelItem.init", e)
    end try
end sub

sub onContent_x()
    c = m.top.itemContent
    if c = invalid then return
    m.name.text = c.title
    m.logo.uri = c.HDPosterUrl
    m.fav.visible = (c.shortDescriptionLine2 = "fav")
    m.off.visible = (c.shortDescriptionLine1 = "off")
    m.now.text = c.description
    compact = c.hasField("cinemaCompact") and c.cinemaCompact = true
    textX = 136
    textWidth = 814
    logoWidth = 100
    logoBackWidth = 104
    if compact
        textX = 108
        textWidth = 450
        logoWidth = 76
        logoBackWidth = 80
    end if
    m.logo.width = logoWidth
    m.logoBack.width = logoBackWidth
    m.name.width = textWidth
    m.now.width = textWidth
    m.now.translation = [textX, 36]
    m.fav.translation = [1052, 20]
    m.off.translation = [962, 20]
    m.fav.opacity = 1
    if compact
        m.fav.translation = [578, 18]
        m.off.translation = [578, 18]
        if m.off.visible then m.fav.opacity = 0
    end if
    if c.description <> ""
        m.name.translation = [textX, 3]
        m.name.height = 34
    else
        m.name.translation = [textX, 0]
        m.name.height = 64
    end if
    onFocus()
end sub
sub onContent()
    try
        onContent_x()
    catch e
        reportCrash("ChannelItem.onContent", e)
    end try
end sub

sub onFocus_x()
    if m.top.focusPercent > 0.5 and m.top.listHasFocus
        m.name.color = "0x0B1019FF"
        m.now.color = "0x273647FF"
    else
        m.name.color = "0xE6E7EAFF"
        m.now.color = "0xB8C5D3FF"
    end if
end sub
sub onFocus()
    try
        onFocus_x()
    catch e
        reportCrash("ChannelItem.onFocus", e)
    end try
end sub
