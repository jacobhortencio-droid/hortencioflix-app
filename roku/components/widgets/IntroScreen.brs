sub init()
    try
        m.reveal = m.top.findNode("reveal")
        m.sound = m.top.findNode("sound")
        m.duration = m.top.findNode("duration")
        m.duration.observeField("fire", "dismiss")
        m.reveal.control = "start"
        m.sound.control = "play"
        m.duration.control = "start"
    catch e
        reportCrash("IntroScreen.init", e)
    end try
end sub

sub dismiss()
    try
        if m.top.done then return
        m.reveal.control = "stop"
        m.sound.control = "stop"
        m.duration.control = "stop"
        m.top.done = true
    catch e
        reportCrash("IntroScreen.dismiss", e)
    end try
end sub
