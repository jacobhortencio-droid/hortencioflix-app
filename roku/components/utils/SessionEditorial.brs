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

' Only strip a deliberately recognised provider prefix. IDs, search and parental checks keep the original.
function sessionTitleLanguage(raw as string) as string
    if Len(raw) < 6 or Mid(raw, 3, 3) <> " - " then return ""
    tags = { en: "Inglês", es: "Espanhol", pt: "Português", fr: "Francês", de: "Alemão", it: "Italiano", ko: "Coreano", ja: "Japonês", ar: "Árabe", ru: "Russo", tr: "Turco", zh: "Chinês" }
    code = LCase(Left(raw, 2))
    if tags.DoesExist(code) then return tags[code]
    return ""
end function

function sessionDisplayTitle(raw as string) as string
    title = raw.Trim()
    if sessionTitleLanguage(title) <> "" then title = Mid(title, 6).Trim()
    return title
end function

function sessionShelfLabel(raw as string, key as string) as string
    if key = "" then return raw
    kind = key.Split(":")[0]
    if kind <> "movie" and kind <> "series" then return raw
    section = "Filmes"
    if kind = "series" then section = "Séries"
    title = CreateObject("roRegex", "^\s*(filmes|s[ée]ries)\s*·\s*", "i").Replace(raw, "")
    title = CreateObject("roRegex", "^\s*(VOD|SRS)\s*[-:|]\s*", "i").Replace(title, "")
    title = CreateObject("roRegex", "\s*\[[A-Za-z]{2,3}\]\s*$", "").Replace(title, "").Trim()
    lower = LCase(title)
    replacements = { "new added": "Adicionados recentemente", "recently added": "Adicionados recentemente", "spain": "Espanha", "portugal": "Portugal", "brazil": "Brasil", "france": "França" }
    if replacements.DoesExist(lower) then title = replacements[lower]
    if title = "" or LCase(title) = LCase(section) then return section
    if Len(title) > 62 then title = Left(title, 59).Trim() + "…"
    return section + " · " + title
end function

function sessionEpisodeLabel(raw as string, marker as string, showName as string) as object
    name = raw.Trim()
    badge = marker.Trim()
    if not CreateObject("roRegex", "^T[0-9]{1,3}E[0-9]{1,4}$", "i").IsMatch(badge) then return { badge: "", title: name }
    if LCase(Left(name, Len(badge) + 3)) = LCase(badge + " · ") then name = Mid(name, Len(badge) + 4)
    name = sessionDisplayTitle(name)
    show = sessionDisplayTitle(showName)
    name = CreateObject("roRegex", "\s*[-–—·]?\s*[ST][0-9]{1,3}[ ._-]*E[0-9]{1,4}(\s*[-–—·:]\s*|\s+|$)", "i").Replace(name, " ").Trim()
    if show <> "" and LCase(Left(name, Len(show))) = LCase(show)
        tail = Mid(name, Len(show) + 1)
        if tail = "" or Left(tail, 1) = " " or Left(tail, 1) = ":" or Left(tail, 1) = "-"
            name = CreateObject("roRegex", "^[\s:·–—-]+", "").Replace(tail, "").Trim()
        end if
    end if
    ep = CreateObject("roRegex", "E([0-9]+)$", "i").Match(badge)
    if name = "" then name = "Episódio " + Int(Val(ep[1])).ToStr()
    return { badge: UCase(badge), title: name }
end function
