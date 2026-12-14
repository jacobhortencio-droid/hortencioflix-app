' Visual decisions shared by Início and both native title entry points.
function sessionDisplaySize(text as string) as integer
    if text = "" then return 0
    ' The display typeface only includes the Latin editorial subset; preserve Roku's fallback for other scripts.
    if not CreateObject("roRegex", "^[ -ſ -⁯]+$", "").IsMatch(text) then return 0
    if Len(text) <= 22 then return 76
    if Len(text) <= 44 then return 62
    return 0
end function

sub sessionInitType(label as object)
    m.sessionSystem = label.font
    m.sessionTitle = CreateObject("roSGNode", "Font")
    m.sessionTitle.uri = "pkg:/fonts/HFSessionSerif-Regular.ttf"
    m.sessionTitle.size = 76
    m.sessionCompact = CreateObject("roSGNode", "Font")
    m.sessionCompact.uri = m.sessionTitle.uri
    m.sessionCompact.size = 62
end sub

sub sessionSetTitle(label as object, text as string)
    size = sessionDisplaySize(text)
    if size = 76
        label.font = m.sessionTitle
    else if size = 62
        label.font = m.sessionCompact
    else
        label.font = m.sessionSystem
    end if
    label.text = text
end sub

function sessionProviderArt(value as dynamic) as string
    if type(value) <> "String" and type(value) <> "roString" then return ""
    t = value.Trim()
    if Len(t) > 2048 or t = "" then return ""
    ' Artwork must be an explicit absolute HTTP(S) URL, with no userinfo. Never invent a CDN, or accept a VM/ZIP path.
    if not CreateObject("roRegex", "^https?://[^\s/?#@]+(?:/|[?#]|$)[^\s]*$", "i").IsMatch(t) then return ""
    return t
end function

function sessionDirectBackdrop(raw as dynamic) as string
    if type(raw) = "roArray"
        for i = 0 to raw.Count() - 1
            if i >= 4 then exit for
            uri = sessionProviderArt(raw[i])
            if uri <> "" then return uri
        end for
        return ""
    end if
    return sessionProviderArt(raw)
end function

function sessionTitleArt(wide as dynamic, poster as dynamic) as object
    main = sessionProviderArt(wide)
    portrait = sessionProviderArt(poster)
    if main <> "" and main <> portrait then return { wide: main, portrait: portrait }
    return { wide: "", portrait: portrait }
end function
