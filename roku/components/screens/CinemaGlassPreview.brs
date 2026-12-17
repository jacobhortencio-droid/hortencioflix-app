sub init()
    m.art = m.top.findNode("art")
    m.fallback = m.top.findNode("fallback")
    m.progress = m.top.findNode("progress")
    m.surface = m.top.findNode("surface")
    m.outline = m.top.findNode("outline")
    m.compactTitle = m.top.findNode("compactTitle")
    m.posterTitle = m.top.findNode("posterTitle")
    m.posterKind = m.top.findNode("posterKind")
    m.pending = ""
    layoutGlassPreview()
    styleGlassLanding()
    m.top.visible = false
    m.art.observeField("loadStatus", "onGlassPreviewArt")
end sub

sub bindGlassPreviewItem()
    if m.art = invalid then return
    item = m.top.itemContent
    m.top.visible = item <> invalid
    m.pending = ""
    m.art.opacity = 0
    m.fallback.visible = not m.top.compact
    m.fallback.text = ""
    m.compactTitle.text = ""
    m.posterTitle.text = ""
    m.posterKind.text = ""
    m.progress.width = 0
    layoutGlassPreview()
    if item = invalid
        m.art.uri = ""
        return
    end if
    name = item.title
    if Left(item.metaId, 2) <> "tt" then name = sessionDisplayTitle(name)
    m.fallback.text = name
    m.compactTitle.text = name
    m.posterTitle.text = name
    kind = "TÍTULO"
    if item.metaType = "movie" then kind = "FILME"
    if item.metaType = "series" then kind = "SÉRIE"
    m.posterKind.text = kind
    if item.hasField("progress")
        p = item.progress
        if p < 0 then p = 0
        if p > 1 then p = 1
        m.progress.width = Int(216*p)
    end if
    m.pending = sessionProviderArt(item.HDPosterUrl)
    if m.pending <> "" and m.art.uri = m.pending and m.art.loadStatus = "ready"
        m.art.opacity = 1
        m.fallback.visible = false
    else
        m.art.uri = m.pending
    end if
end sub

sub onGlassPreviewArt()
    if m.pending = "" or m.art.uri <> m.pending then return
    ready = m.art.loadStatus = "ready"
    m.art.opacity = 0
    if ready then m.art.opacity = 1
    m.fallback.visible = not ready and not m.top.compact
end sub

sub layoutGlassPreview()
    if m.surface = invalid then return
    compact = m.top.compact
    h = 354
    w = 236
    if compact
        h = 102
        w = 68
    end if
    m.surface.height = h
    m.outline.height = h
    m.art.width = w
    m.art.height = h
    m.art.loadWidth = w
    m.art.loadHeight = h
    m.compactTitle.visible = compact
    m.posterTitle.visible = not compact
    m.posterKind.visible = not compact
    m.progress.translation = [10,h - 6]
    m.fallback.visible = not compact and m.art.opacity = 0
    styleGlassLanding()
end sub

' The border indicates the predicted vertical destination, not the current focus.
sub styleGlassLanding()
    if m.outline = invalid then return
    uri = "pkg:/images/home_glass_outline.9.png"
    if m.top.compact and m.top.landing then uri = "pkg:/images/home_glass_selected.9.png"
    m.outline.uri = uri
end sub
