sub init_x()
    m.g = m.top.findNode("g")
    m.focusStroke = m.top.findNode("focusStroke")
    m.pendingArt = ""
    m.ph = m.top.findNode("ph")
    m.poster = m.top.findNode("poster")
    m.label = m.top.findNode("label")
    m.barBg = m.top.findNode("barBg")
    m.bar = m.top.findNode("bar")
    m.fade = m.top.findNode("fade")
    m.poster.observeField("loadStatus", "onLoad")
    m.reduceMotion = cfgRead("reduceMotion", "0") = "1"
    m.progress = 0.0
    accent = "0xFFC16BFF"
    if m.global.hasField("accent") and m.global.accent <> invalid and m.global.accent <> "" then accent = m.global.accent
    m.bar.color = accent
    layout()
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("PosterItem.init", e)
    end try
end sub

sub layout_x()
    w = m.top.width
    h = m.top.height
    if w <= 0 then w = 180
    if h <= 0 then h = 270
    m.focusStroke.translation = [-3, -3]
    m.focusStroke.width = w + 6
    m.focusStroke.height = h + 6
    m.ph.width = w
    m.ph.height = h
    m.poster.width = w
    m.poster.height = h
    m.label.width = w - 20
    m.label.height = h - 20
    m.barBg.translation = [4, h - 14]
    m.barBg.width = w - 8
    m.g.scaleRotateCenter = [w / 2, h / 2]
    m.barWidth = w - 8
    m.bar.width = Int(m.barWidth * m.progress)
end sub
sub layout()
    try
        layout_x()
    catch e
        reportCrash("PosterItem.layout", e)
    end try
end sub

sub onContent_x()
    c = m.top.itemContent
    m.reduceMotion = cfgRead("reduceMotion", "0") = "1"
    m.fade.control = "stop"
    m.pendingArt = ""
    m.label.visible = true
    if c = invalid
        m.poster.opacity = 0
        m.poster.uri = ""
        m.label.text = ""
        m.progress = 0.0
        m.barBg.visible = false
        m.bar.width = 0
        m.focusStroke.opacity = 0
        m.g.scale = [1,1]
        return
    end if
    m.label.text = c.title
    m.pendingArt = strOr(c.HDPosterUrl)
    if m.pendingArt <> "" and m.poster.uri = m.pendingArt and m.poster.loadStatus = "ready"
        m.poster.opacity = 1
        m.label.visible = false
    else
        m.poster.opacity = 0
        m.poster.uri = m.pendingArt
    end if
    p = 0.0
    if c.hasField("progress") then p = c.progress
    m.progress = 0.0
    if p > 0.01
        if p > 1 then p = 1
        m.progress = p
        m.barBg.visible = true
    else
        m.barBg.visible = false
    end if
    m.bar.width = Int(m.barWidth * m.progress)
    onFocus_x()
end sub
sub onContent()
    try
        onContent_x()
    catch e
        reportCrash("PosterItem.onContent", e)
    end try
end sub

sub onLoad_x()
    if m.pendingArt = "" or m.poster.uri <> m.pendingArt then return
    if m.poster.loadStatus = "ready"
        m.label.visible = false
        if m.reduceMotion
            m.poster.opacity = 1
        else
            m.fade.control = "start"
        end if
    else if m.poster.loadStatus = "failed"
        m.poster.opacity = 0
        m.label.visible = true
    end if
end sub
sub onLoad()
    try
        onLoad_x()
    catch e
        reportCrash("PosterItem.onLoad", e)
    end try
end sub

sub onFocus_x()
    f = m.top.focusPercent
    if m.top.itemContent = invalid or (not m.top.rowListHasFocus and not m.top.gridHasFocus) then f = 0
    s = 1.0
    if not m.reduceMotion then s = 1.0 + 0.040 * f
    m.g.scale = [s, s]
    if m.reduceMotion
        m.focusStroke.opacity = 0
        if f >= 0.5 then m.focusStroke.opacity = 1
    else
        m.focusStroke.opacity = f
    end if
end sub
sub onFocus()
    try
        onFocus_x()
    catch e
        reportCrash("PosterItem.onFocus", e)
    end try
end sub
