sub init()
    m.art = m.top.findNode("art")
    m.fallback = m.top.findNode("fallback")
    m.progress = m.top.findNode("progress")
    m.pending = ""
    m.top.visible = false
    m.art.observeField("loadStatus", "onGlassPreviewArt")
end sub

sub bindGlassPreviewItem()
    if m.art = invalid then return
    item = m.top.itemContent
    m.top.visible = item <> invalid
    m.pending = ""
    m.art.opacity = 0
    m.fallback.visible = true
    m.fallback.text = ""
    m.progress.width = 0
    if item = invalid
        m.art.uri = ""
        return
    end if
    name = item.title
    if Left(item.metaId, 2) <> "tt" then name = sessionDisplayTitle(name)
    m.fallback.text = name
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
    m.fallback.visible = not ready
end sub
