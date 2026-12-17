' The foyer keeps one ready frame and, at most, one incoming frame.
' This is visual only: title selection/player routing never wait for it.
sub initCinemaProjection()
    m.projectStable = m.top.findNode("projectionStable")
    m.projectIncoming = m.top.findNode("projectionIncoming")
    m.projectLight = m.top.findNode("projectionLight")
    m.projectFade = m.top.findNode("projectionFade")
    m.projectLimit = m.top.findNode("projectionLimit")
    m.projectFade.observeField("state", "onProjectionAnimation")
    m.projectLimit.observeField("fire", "onProjectionTimeout")
    m.projectFrame = invalid
    m.projectPending = invalid
    m.projectRequest = invalid
    m.projectFading = false
end sub

sub clearProjection()
    m.projectRequest = invalid
    m.projectFading = false
    m.projectFade.control = "stop"
    m.projectLimit.control = "stop"
    dropProjectionPending()
    dropProjectionFrame()
    m.projectStable.opacity = 1
    m.projectIncoming.opacity = 0
    m.projectIncoming.translation = [0,0]
    m.projectLight.opacity = 0.11
end sub

sub dropProjectionPending()
    if m.projectPending = invalid then return
    node = m.projectPending
    m.projectPending = invalid
    node.unobserveField("loadStatus")
    node.uri = ""
    m.projectIncoming.removeChild(node)
end sub

sub dropProjectionFrame()
    if m.projectFrame = invalid then return
    node = m.projectFrame
    m.projectFrame = invalid
    node.uri = ""
    m.projectStable.removeChild(node)
end sub

sub settleProjection()
    if not m.projectFading or m.projectPending = invalid then return
    m.projectFading = false
    m.projectFade.control = "stop"
    m.projectLimit.control = "stop"
    node = m.projectPending
    m.projectPending = invalid
    node.unobserveField("loadStatus")
    dropProjectionFrame()
    m.projectIncoming.removeChild(node)
    m.projectStable.appendChild(node)
    m.projectFrame = node
    m.projectStable.opacity = 1
    m.projectIncoming.opacity = 0
    m.projectIncoming.translation = [0,0]
    m.projectLight.opacity = 0.22
end sub

sub requestProjection(key as string, main as string, fallback as string)
    if m.projectRequest <> invalid
        if m.projectRequest.key = key and m.projectRequest.main = main and m.projectRequest.fallback = fallback then return
    end if
    ' If a new selection interrupts a blend, retain the ready frame, not a half-visible layer.
    previousKey = ""
    if m.projectRequest <> invalid then previousKey = strOr(m.projectRequest.key)
    if m.projectFading then settleProjection()
    ' Never leave a neighbouring film recognisable under the new editorial title.
    if previousKey <> key then dropProjectionFrame()
    dropProjectionPending()
    m.projectLimit.control = "stop"
    m.projectRequest = { key: key, scope: m.scopeKey, main: main, fallback: fallback, active: "" }
    if main = ""
        dropProjectionFrame()
        m.projectLight.opacity = 0.11
        return
    end if
    queueProjection(main)
end sub

sub queueProjection(uri as string)
    m.projectRequest.active = uri
    reduction = cfgRead("reduceMotion", "0") = "1"
    if m.projectFrame <> invalid and m.projectFrame.uri = uri
        m.projectStable.opacity = 1
        return
    end if
    ' While the new title is loading, keep a dimmed previous frame as atmosphere only.
    if reduction
        dropProjectionFrame()
    else if m.projectFrame <> invalid
        m.projectStable.opacity = 0.76
    end if
    portrait = uri = m.projectRequest.fallback
    if m.browseMode then layoutGlassEditorial(portrait)
    layout = cinemaGlassStage(portrait, m.browseMode)
    art = CreateObject("roSGNode", "Poster")
    art.translation = layout.xy
    art.width = layout.width
    art.height = layout.height
    ' Limit decoded textures regardless of the display mode; 16:9 art is never stretched.
    art.loadWidth = 1280
    art.loadHeight = 720
    if portrait
        art.loadWidth = 420
        art.loadHeight = 630
    end if
    art.loadDisplayMode = layout.mode
    m.projectIncoming.opacity = 0
    m.projectIncoming.translation = [0,0]
    m.projectIncoming.appendChild(art)
    m.projectPending = art
    art.observeField("loadStatus", "onProjectionLoad")
    m.projectLimit.control = "start"
    art.uri = uri
end sub

function projectionContextCurrent() as boolean
    if m.projectRequest = invalid then return false
    return m.scopeKey = homeSourceScope() and cinemaProjectionAccepts(m.projectRequest, m.heroVisualKey, m.scopeKey, strOr(m.projectRequest.active))
end function

sub projectionFailed()
    if not projectionContextCurrent() then return
    fallback = m.projectRequest.fallback
    attempt = m.projectRequest.active
    dropProjectionPending()
    m.projectLimit.control = "stop"
    if fallback <> "" and fallback <> attempt
        queueProjection(fallback)
    else
        ' Never substitute another film permanently for missing artwork.
        dropProjectionFrame()
        m.projectStable.opacity = 1
        m.projectLight.opacity = 0.11
    end if
end sub

sub onProjectionLoad(event as object)
    try
        node = event.getRoSGNode()
        if m.projectPending = invalid or not node.isSameNode(m.projectPending) or m.projectFading then return
        if not projectionContextCurrent() or not cinemaProjectionAccepts(m.projectRequest, m.heroVisualKey, m.scopeKey, node.uri) then return
        state = strOr(event.getData())
        if state = "failed"
            projectionFailed()
        else if state = "ready" and node.loadStatus = "ready"
            m.projectLimit.control = "stop"
            how = cinemaProjectionTransition(cfgRead("reduceMotion", "0") = "1", screenIsActive(), m.projectFrame <> invalid)
            m.projectFading = true
            if how = "instant"
                settleProjection()
            else
                m.projectFade.duration = 0.32
                if how = "reveal" then m.projectFade.duration = 0.23
                m.projectFade.control = "start"
            end if
        end if
    catch e
        reportCrash("HomeScreen.onProjectionLoad", e)
    end try
end sub

sub onProjectionAnimation(event as object)
    try
        if event.getData() <> "stopped" or m.projectFade.state <> "stopped" or not m.projectFading then return
        if projectionContextCurrent() then settleProjection() else clearProjection()
    catch e
        reportCrash("HomeScreen.onProjectionAnimation", e)
    end try
end sub

sub onProjectionTimeout()
    try
        if m.projectPending <> invalid and not m.projectFading then projectionFailed()
    catch e
        reportCrash("HomeScreen.onProjectionTimeout", e)
    end try
end sub
