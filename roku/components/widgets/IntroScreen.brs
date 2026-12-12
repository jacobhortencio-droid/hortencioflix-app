sub init_x()
    m.wordTimer = m.top.findNode("wordTimer")
    m.endTimer = m.top.findNode("endTimer")
    m.aOut = m.top.findNode("aOut")
    m.wordTimer.observeField("fire", "onWord")
    m.endTimer.observeField("fire", "onEnd")
    m.aOut.observeField("state", "onOutState")
    m.top.findNode("logo").scaleRotateCenter = [200, 200]
    m.top.findNode("glow").scaleRotateCenter = [350, 350]
    m.top.findNode("aLogo").control = "start"
    m.top.findNode("aGlow").control = "start"
    snd = m.top.findNode("snd")
    snd.control = "play"
    m.wordTimer.control = "start"
    m.endTimer.control = "start"
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("IntroScreen.init", e)
    end try
end sub

sub onWord_x()
    m.top.findNode("aWord").control = "start"
end sub
sub onWord()
    try
        onWord_x()
    catch e
        reportCrash("IntroScreen.onWord", e)
    end try
end sub

sub onEnd_x()
    m.aOut.control = "start"
end sub
sub onEnd()
    try
        onEnd_x()
    catch e
        reportCrash("IntroScreen.onEnd", e)
    end try
end sub

sub onOutState_x()
    if m.aOut.state = "stopped" then m.top.done = true
end sub
sub onOutState()
    try
        onOutState_x()
    catch e
        reportCrash("IntroScreen.onOutState", e)
    end try
end sub
