' Test the presentation lifecycle with simple node substitutes.
sub resetIntroFixture()
    m.top = { done: false }
    m.duration = {
        control: ""
        observeField: sub(field as string, callback as string)
            m.observedField = field
            m.observedCallback = callback
        end sub
    }
    m.reveal = { control: "" }
    m.sound = { control: "" }
    m.started = false
    m.closing = false
end sub

sub main()
    resetIntroFixture()
    beginIntro()
    if m.top.done or m.duration.control <> "start" or m.reveal.control <> "start" or m.sound.control <> "play" then stop
    if m.duration.observedField <> "fire" or m.duration.observedCallback <> "dismiss" then stop
    dismiss()
    if not m.top.done or m.duration.control <> "stop" or m.reveal.control <> "stop" or m.sound.control <> "stop" then stop
    beginIntro()
    dismiss()
    if m.reveal.control <> "stop" or not m.top.done then stop

    resetIntroFixture()
    m.duration = invalid
    beginIntro()
    if not m.top.done or m.reveal.control <> "stop" or m.sound.control <> "stop" then stop

    resetIntroFixture()
    m.sound = invalid
    beginIntro()
    if m.top.done or m.reveal.control <> "start" then stop
    dismiss()
    if not m.top.done then stop
    print "PASS_INTRO_LIFECYCLE"
end sub
