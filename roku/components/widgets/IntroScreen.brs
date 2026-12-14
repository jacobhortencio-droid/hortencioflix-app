sub init()
    m.reveal = m.top.findNode("reveal")
    m.sound = m.top.findNode("sound")
    m.duration = m.top.findNode("duration")
    m.started = false
    m.closing = false
end sub

' Called after the scene has attached the node and registered the done observer.
sub beginIntro()
    if m.started or m.closing or m.top.done then return
    m.started = true
    if m.reveal = invalid or m.duration = invalid
        dismiss()
        return
    end if
    try
        m.duration.observeField("fire", "dismiss")
        ' Arm the deadline before starting any optional media.
        m.duration.control = "start"
        m.reveal.control = "start"
        if m.sound <> invalid then m.sound.control = "play"
    catch e
        print "HORTENCIOFLIX: abertura animada indisponivel"
        dismiss()
    end try
end sub

sub stopIntroNode(node as dynamic)
    if node = invalid then return
    try
        node.control = "stop"
    catch e
        print "HORTENCIOFLIX: falha ao libertar recurso da abertura"
    end try
end sub

sub dismiss()
    if m.top.done or m.closing then return
    m.closing = true
    stopIntroNode(m.duration)
    stopIntroNode(m.reveal)
    stopIntroNode(m.sound)
    ' Optional artwork/audio must never leave the application covered.
    m.top.done = true
end sub
