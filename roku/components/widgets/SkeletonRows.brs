sub init_x()
    m.sk = m.top.findNode("sk")
    m.pulse = m.top.findNode("pulse")
    build()
    onActive_x()
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("SkeletonRows.init", e)
    end try
end sub

sub build_x()
    if m.sk = invalid then return
    while m.sk.getChildCount() > 0
        m.sk.removeChildIndex(0)
    end while
    w = m.top.itemWidth
    h = m.top.itemHeight
    for r = 0 to m.top.rows - 1
        y = r * (h + 90)
        bar = m.sk.createChild("Rectangle")
        bar.translation = [0, y]
        bar.width = 320
        bar.height = 26
        bar.color = "0x26394CFF"
        for i = 0 to m.top.columns - 1
            rc = m.sk.createChild("Rectangle")
            rc.translation = [i * (w + m.top.itemGap), y + 44]
            rc.width = w
            rc.height = h
            rc.color = "0x1D2A3AFF"
        end for
    end for
end sub
sub build()
    try
        build_x()
    catch e
        reportCrash("SkeletonRows.build", e)
    end try
end sub

sub onActive_x()
    if m.top.active
        m.pulse.control = "start"
    else
        m.pulse.control = "stop"
        m.sk.opacity = 1
    end if
end sub
sub onActive()
    try
        onActive_x()
    catch e
        reportCrash("SkeletonRows.onActive", e)
    end try
end sub
