sub init()
    try
        for i = 0 to 2
            b = m.top.findNode("b" + i.ToStr())
            b.scaleRotateCenter = [14, 45]
        end for
    catch e
        reportCrash("HfLoader.init", e)
    end try
end sub

sub onControl()
    try
        c = m.top.control
        for i = 0 to 2
            a = m.top.findNode("a" + i.ToStr())
            if c = "start" then a.control = "start" else a.control = "stop"
        end for
    catch e
        reportCrash("HfLoader.onControl", e)
    end try
end sub
