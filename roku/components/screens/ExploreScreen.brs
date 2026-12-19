sub init_x()
    m.top.findNode("header").color = accentColor()
    m.cats = m.top.findNode("cats")
    m.grid = m.top.findNode("grid")
    m.status = m.top.findNode("status")
    m.skeleton = m.top.findNode("skeleton")
    m.focusTitle = m.top.findNode("focusTitle")
    m.cats.observeField("itemFocused", "onCatFocused")
    m.cats.observeField("itemSelected", "onCatSelected")
    m.grid.observeField("itemFocused", "onGridFocused")
    m.grid.observeField("itemSelected", "onGridSelected")
    m.top.observeField("focusedChild", "onFocusedChild")
    m.focusTarget = m.cats
    m.curCat = -1
    m.items = []
    m.loading = false
    m.hasMore = true
    m.nextOffset = 0
    m.xtSnapshot = invalid
    m.xtSnapshotAt = 0
    buildCategories()
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("ExploreScreen.init", e)
    end try
end sub

sub onFocusedChild_x()
    if m.top.hasFocus() then m.focusTarget.setFocus(true)
end sub
sub onFocusedChild()
    try
        onFocusedChild_x()
    catch e
        reportCrash("ExploreScreen.onFocusedChild", e)
    end try
end sub

function exploreContextValid() as boolean
    if m.exploreSource <> getActiveSourceKey() or m.exploreProfile <> currentProfileId() or m.exploreKid <> isKidProfile() then return false
    if Left(m.exploreSource, 3) = "xt:"
        currentXtExplore = exploreActiveXtream()
        if currentXtExplore = invalid or m.xtAccount = invalid then return false
        if currentXtExplore.key <> m.xtAccount.key or currentXtExplore.server <> m.xtAccount.server or currentXtExplore.user <> m.xtAccount.user or currentXtExplore.pass <> m.xtAccount.pass then return false
    end if
    return true
end function

sub invalidateExploreView()
    m.xtSnapshot = invalid
    m.task = invalid
    m.xtVodCatsTask = invalid
    m.xtSerCatsTask = invalid
    m.items = []
    m.catList = []
    m.curCat = -1
    m.loading = false
    m.hasMore = false
    m.grid.content = invalid
    m.cats.content = labelContent([])
    m.skeleton.visible = false
    m.status.text = "A fonte ou o perfil mudou. Volta a abrir Explorar."
end sub

function exploreActiveXtream() as dynamic
    src = getActiveSourceKey()
    if Left(src, 3) <> "xt:" or isKidProfile() then return invalid
    return findXtreamAccountByKey(Mid(src, 4))
end function

sub onXtCatsLoaded_x(event as object)
    node = event.getRoSGNode()
    if node = invalid or node.request = invalid then return
    if not exploreContextValid() then return
    xtCatsMovie = false
    xtCatsSeries = false
    if m.xtVodCatsTask <> invalid then xtCatsMovie = node.isSameNode(m.xtVodCatsTask)
    if m.xtSerCatsTask <> invalid then xtCatsSeries = node.isSameNode(m.xtSerCatsTask)
    if not xtCatsMovie and not xtCatsSeries then return
    if xtCatsMovie then m.xtVodCatsTask = invalid
    if xtCatsSeries then m.xtSerCatsTask = invalid
    res = event.getData()
    kind = strOr(node.request.kind)
    prefix = "Filmes · "
    mtype = "movie"
    if kind = "xtseriescats"
        prefix = "Séries · "
        mtype = "series"
    end if
    if res <> invalid and res.ok = true and res.items <> invalid
        for each c in res.items
            m.catList.Push({ label: prefix + strOr(c.name), type: mtype, cat: strOr(c.id), genre: "", xtream: true })
        end for
    else
        logEvent("Categorias Xtream · " + prefix + xtCatalogDiagnostic(res))
        if m.curCat < 0 and not m.loading then m.status.text = xtCatalogDiagnostic(res)
    end if
    labels = []
    for each c in m.catList
        labels.Push(c.label)
    end for
    m.cats.content = labelContent(labels)
end sub
sub onXtCatsLoaded(event as object)
    try
        onXtCatsLoaded_x(event)
    catch e
        reportCrash("ExploreScreen.onXtCatsLoaded", e)
    end try
end sub

sub buildCategories()
    m.exploreSource = getActiveSourceKey()
    m.exploreProfile = currentProfileId()
    m.exploreKid = isKidProfile()
    m.xtAccount = invalid
    src = m.exploreSource
    if Left(src, 3) = "xt:"
        acct = exploreActiveXtream()
        m.catList = []
        if acct = invalid
            m.status.text = "A conta Xtream ativa foi removida ou está bloqueada neste perfil."
            m.cats.content = labelContent([])
            return
        end if
        m.xtAccount = acct
        m.top.findNode("header").text = "Explorar · " + strOr(acct.name)
        m.top.findNode("exploreHint").text = "OK: abrir título   ·   Baixo: carregar mais"
        m.catList.Push({ label: "Filmes · Todos", type: "movie", cat: "", genre: "", xtream: true })
        m.catList.Push({ label: "Séries · Todas", type: "series", cat: "", genre: "", xtream: true })
        m.cats.content = labelContent(["Filmes · Todos", "Séries · Todas"])
        m.xtVodCatsTask = startAddonTask({ kind: "xtvodcats", account: acct }, "onXtCatsLoaded")
        m.xtSerCatsTask = startAddonTask({ kind: "xtseriescats", account: acct }, "onXtCatsLoaded")
        return
    end if
    m.xtAccount = invalid
    genres = [["Action", "Ação"], ["Adventure", "Aventura"], ["Animation", "Animação"], ["Comedy", "Comédia"], ["Crime", "Crime"], ["Documentary", "Documentário"], ["Drama", "Drama"], ["Family", "Família"], ["Fantasy", "Fantasia"], ["History", "História"], ["Horror", "Terror"], ["Mystery", "Mistério"], ["Romance", "Romance"], ["Sci-Fi", "Ficção científica"], ["Sport", "Desporto"], ["Thriller", "Suspense"], ["War", "Guerra"], ["Western", "Faroeste"]]
    m.catList = []
    m.catList.Push({ label: "Filmes · Populares", type: "movie", cat: "top", genre: "" })
    m.catList.Push({ label: "Filmes · Em destaque", type: "movie", cat: "imdbRating", genre: "" })
    m.catList.Push({ label: "Séries · Populares", type: "series", cat: "top", genre: "" })
    m.catList.Push({ label: "Séries · Em destaque", type: "series", cat: "imdbRating", genre: "" })
    for each g in genres
        m.catList.Push({ label: "Filmes · " + g[1], type: "movie", cat: "top", genre: g[0] })
    end for
    for each g in genres
        if g[0] <> "Sport" and g[0] <> "War" and g[0] <> "Western"
            m.catList.Push({ label: "Séries · " + g[1], type: "series", cat: "top", genre: g[0] })
        end if
    end for
    ' por ano (os últimos 8)
    yr = CreateObject("roDateTime").GetYear()
    for y = yr to yr - 7 step -1
        m.catList.Push({ label: "Filmes · " + y.ToStr(), type: "movie", cat: "year", genre: y.ToStr() })
    end for
    for y = yr to yr - 4 step -1
        m.catList.Push({ label: "Séries · " + y.ToStr(), type: "series", cat: "year", genre: y.ToStr() })
    end for
    labels = []
    for each c in m.catList
        labels.Push(c.label)
    end for
    m.cats.content = labelContent(labels)
end sub

sub onCatFocused_x()
    loadCategory(m.cats.itemFocused)
end sub
sub onCatFocused()
    try
        onCatFocused_x()
    catch e
        reportCrash("ExploreScreen.onCatFocused", e)
    end try
end sub

sub onCatSelected_x()
    loadCategory(m.cats.itemSelected)
    if m.items.Count() > 0
        m.focusTarget = m.grid
        m.grid.setFocus(true)
    end if
end sub
sub onCatSelected()
    try
        onCatSelected_x()
    catch e
        reportCrash("ExploreScreen.onCatSelected", e)
    end try
end sub

function catUrl(c as object, skip as integer) as string
    extras = []
    if c.genre <> "" then extras.Push("genre=" + urlEnc(c.genre))
    if skip > 0 then extras.Push("skip=" + skip.ToStr())
    u = cinemetaUrl() + "/catalog/" + c.type + "/" + c.cat
    if extras.Count() > 0 then u = u + "/" + extras.Join("&")
    return u + ".json"
end function

sub loadCategory(idx as integer)
    if not exploreContextValid()
        invalidateExploreView()
        return
    end if
    if idx = m.curCat or idx < 0 or idx >= m.catList.Count() then return
    m.curCat = idx
    m.items = []
    m.hasMore = true
    m.grid.content = invalid
    m.skeleton.visible = true
    m.status.text = ""
    m.skipped = 0
    m.nextOffset = 0
    m.xtSnapshot = invalid
    m.xtSnapshotAt = 0
    m.focusTitle.text = m.catList[idx].label
    fetch(0)
end sub

sub fetch(skip as integer)
    if not exploreContextValid()
        invalidateExploreView()
        return
    end if
    if m.curCat < 0 or m.curCat >= m.catList.Count() then return
    m.loading = true
    cat = m.catList[m.curCat]
    if Left(m.exploreSource, 3) = "xt:"
        if not boolOr(cat.xtream) or m.xtAccount = invalid
            invalidateExploreView()
            return
        end if
        xtSnapshotNow = CreateObject("roDateTime").AsSeconds()
        if m.xtSnapshot <> invalid
            xtSnapshotAge = xtSnapshotNow - m.xtSnapshotAt
            if xtSnapshotAge >= 0 and xtSnapshotAge <= 180
                cachedPage = []
                for xtIndex = skip to m.xtSnapshot.Count() - 1
                    if cachedPage.Count() >= 60 then exit for
                    cachedPage.Push(m.xtSnapshot[xtIndex])
                end for
                renderExplorePage({ ok: true, items: cachedPage, offset: skip, hasMore: (skip + cachedPage.Count() < m.xtSnapshot.Count()) })
                return
            end if
            m.xtSnapshot = invalid
        end if
        kind = "xtvod"
        if strOr(cat.type) = "series" then kind = "xtseries"
        m.task = startAddonTask({ kind: kind, account: m.xtAccount, categoryId: strOr(cat.cat), query: "", offset: skip, limit: 60, snapshot: (skip = 0) }, "onLoaded")
        return
    end if
    m.task = startAddonTask({ kind: "catalogurl", url: catUrl(cat, skip), exclude: "" }, "onLoaded")
end sub

sub onLoaded_x(event as object)
    if m.task = invalid or not event.getRoSGNode().isSameNode(m.task) then return
    if not exploreContextValid()
        invalidateExploreView()
        return
    end if
    res = event.getData()
    m.task = invalid
    if Left(m.exploreSource, 3) = "xt:" and res <> invalid and res.snapshot <> invalid
        if type(res.snapshot) = "roArray" and res.snapshot.Count() <= 600
            m.xtSnapshot = res.snapshot
            m.xtSnapshotAt = CreateObject("roDateTime").AsSeconds()
        end if
    end if
    renderExplorePage(res)
end sub

sub renderExplorePage(res as dynamic)
    m.loading = false
    m.skeleton.visible = false
    if res = invalid or (Left(m.exploreSource, 3) = "xt:" and res.ok <> true)
        m.hasMore = false
        if Left(m.exploreSource, 3) = "xt:"
            m.status.text = xtCatalogDiagnostic(res) + Chr(10) + "Seleciona a categoria novamente."
            logEvent("Explorar Xtream · " + xtCatalogDiagnostic(res))
            m.curCat = -1
        else
            m.status.text = "Não foi possível carregar esta categoria. Escolhe outra categoria ou volta a abrir Explorar."
        end if
        return
    end if
    m.status.text = ""
    newItems = res.items
    if newItems = invalid then newItems = []
    xtExploreMode = Left(m.exploreSource, 3) = "xt:"
    if xtExploreMode
        m.nextOffset = Int(numOr(res.offset, m.nextOffset)) + newItems.Count()
        m.hasMore = boolOr(res.hasMore) and newItems.Count() > 0
    end if
    if newItems.Count() = 0
        m.hasMore = false
        if m.items.Count() = 0 then m.status.text = "Sem títulos nesta categoria."
        return
    end if
    seen = {}
    for each it in m.items
        seen[it.id] = true
    end for
    root = m.grid.content
    if root = invalid then root = CreateObject("roSGNode", "ContentNode")
    added = 0
    for each it in newItems
        ' filtro de nota mínima (tecla ✱)
        okRating = m.minRating = invalid or m.minRating <= 0 or numOr(it.rating, 0) >= m.minRating
        xtAllowed = true
        if xtExploreMode
            parsed = mediaIdParse(strOr(it.id))
            xtAllowed = strOr(parsed.a) = m.xtAccount.key and (parsed.k = "xtream_movie" or parsed.k = "xtream_series")
            okRating = true
        end if
        if not seen.DoesExist(it.id) and okRating and xtAllowed
            seen[it.id] = true
            m.items.Push(it)
            c = root.createChild("ContentNode")
            c.title = it.name
            c.HDPosterUrl = it.poster
            c.addFields({ metaId: it.id, metaType: it.type, videoId: "", progress: 0.0, bg: strOr(it.bg), logo: strOr(it.logo) })
            added = added + 1
        end if
    end for
    if not xtExploreMode and added = 0 and (m.minRating = invalid or m.minRating <= 0) then m.hasMore = false
    ' com o filtro de nota, uma página pode não trazer nada: pede a seguinte
    if not xtExploreMode and added = 0 and m.hasMore and m.items.Count() < 12 then
        m.skipped = numOr(m.skipped, 0) + newItems.Count()
        if m.skipped < 400 then fetch(m.items.Count() + m.skipped)
    end if
    if m.grid.content = invalid then m.grid.content = root
end sub
sub onLoaded(event as object)
    try
        onLoaded_x(event)
    catch e
        reportCrash("ExploreScreen.onLoaded", e)
    end try
end sub

sub onGridFocused_x()
    i = m.grid.itemFocused
    if i >= 0 and i < m.items.Count() then m.focusTitle.text = m.items[i].name
    if not m.loading and m.hasMore and i >= m.items.Count() - 12
        if Left(m.exploreSource, 3) = "xt:"
            fetch(m.nextOffset)
        else
            fetch(m.items.Count())
        end if
    end if
end sub
sub onGridFocused()
    try
        onGridFocused_x()
    catch e
        reportCrash("ExploreScreen.onGridFocused", e)
    end try
end sub

sub onGridSelected_x()
    if not exploreContextValid()
        invalidateExploreView()
        return
    end if
    i = m.grid.itemSelected
    if i < 0 or i >= m.items.Count() then return
    it = m.items[i]
    m.top.itemSelected = { id: it.id, type: it.type, name: it.name, poster: it.poster, videoId: "", bg: strOr(it.bg), logo: strOr(it.logo), desc: strOr(it.description), info: strOr(it.info) }
end sub
sub onGridSelected()
    try
        onGridSelected_x()
    catch e
        reportCrash("ExploreScreen.onGridSelected", e)
    end try
end sub

function onKeyEvent_x(key as string, press as boolean) as boolean
    if not press then return false
    if key = "options"
        if Left(m.exploreSource, 3) = "xt:" then return true
        ' nota mínima IMDb: todas → 6+ → 7+ → 8+
        r = numOr(m.minRating, 0)
        if r = 0
            r = 6
        else if r = 6
            r = 7
        else if r = 7
            r = 8
        else
            r = 0
        end if
        m.minRating = r
        h = "Explorar"
        if r > 0 then h = "Explorar  ·  IMDb " + Int(r).ToStr() + "+"
        m.top.findNode("header").text = h
        idx = m.curCat
        m.curCat = -1
        loadCategory(idx)
        return true
    end if
    if key = "right" and m.cats.hasFocus() and m.items.Count() > 0
        m.focusTarget = m.grid
        m.grid.setFocus(true)
        return true
    else if key = "left" and m.grid.hasFocus()
        m.focusTarget = m.cats
        m.cats.setFocus(true)
        m.focusTitle.text = m.catList[m.curCat].label
        return true
    end if
    return false
end function
function onKeyEvent(key as string, press as boolean) as boolean
    handled = false
    try
        handled = onKeyEvent_x(key, press)
    catch e
        reportCrash("ExploreScreen.onKeyEvent", e)
    end try
    return handled
end function
