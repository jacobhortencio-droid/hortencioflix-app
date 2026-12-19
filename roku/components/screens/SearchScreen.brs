' Pesquisa: histórico, teclado (com voz) e resultados dos add-ons.
' Também serve para a "filmografia" de um ator (campo query + TMDB opcional).

sub init_x()
    m.top.findNode("header").color = accentColor()
    m.rows = m.top.findNode("rows")
    m.history = m.top.findNode("history")
    m.status = m.top.findNode("status")
    m.header = m.top.findNode("header")
    m.skeleton = m.top.findNode("skeleton")
    m.focusTitle = m.top.findNode("focusTitle")
    m.rows.observeField("rowItemSelected", "onRowSelected")
    m.rows.observeField("rowItemFocused", "onRowFocused")
    m.history.observeField("itemSelected", "onHistorySelected")
    m.top.observeField("focusedChild", "onFocusedChild")
    m.lastQuery = ""
    m.searchGen = 0
    m.searchContextReady = false
    m.kbd = m.top.findNode("kbd")
    m.histTitle = m.top.findNode("histTitle")
    m.typeTimer = m.top.findNode("typeTimer")
    m.kbd.observeField("text", "onTyping")
    m.typeTimer.observeField("fire", "onTypePause")
    m.focusTarget = m.kbd
end sub

' Pesquisa enquanto escreves: espera 0,7 s sem teclas e procura (2 letras ou mais)
sub onTyping()
    m.typeTimer.control = "stop"
    m.typeTimer.control = "start"
end sub

sub onTypePause()
    try
        t = m.kbd.text.Trim()
        if Len(t) < 2 or t = m.lastQuery then return
        runSearch(t, false)
    catch e
        reportCrash("SearchScreen.onTypePause", e)
    end try
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("SearchScreen.init", e)
    end try
end sub

sub onFocusedChild_x()
    if m.top.hasFocus() then m.focusTarget.setFocus(true)
end sub
sub onFocusedChild()
    try
        onFocusedChild_x()
    catch e
        reportCrash("SearchScreen.onFocusedChild", e)
    end try
end sub

sub onStart_x()
    q = m.top.query
    if q <> ""
        ' página de ator/realizador
        m.header.text = q
        m.top.findNode("hint").text = "Filmografia (com chave TMDB) ou resultados de pesquisa pelo nome"
        m.kbd.visible = false
        m.rows.translation = [80, 210]
        m.skeleton.translation = [80, 210]
        m.focusTitle.translation = [80, 150]
        m.skeleton.visible = true
        m.lastQuery = q
        if Left(getActiveSourceKey(), 3) = "xt:"
            runSearch(q, false)
            return
        end if
        captureSearchContext()
        m.task = startAddonTask({ kind: "person", name: q, tmdbKey: cfgRead("tmdbKey", ""), traktId: cfgRead("traktId", "") }, "onResults")
        return
    end if
    showHistory()
    ' a app voltou a abrir: repete a pesquisa que estava no ecrã
    if strOr(m.top.restoreQuery) <> "" then runSearch(m.top.restoreQuery, false)
end sub
sub onStart()
    try
        onStart_x()
    catch e
        reportCrash("SearchScreen.onStart", e)
    end try
end sub

sub showHistory()
    hist = getSearchHistory()
    m.focusTarget = m.kbd
    m.kbd.setFocus(true)
    if hist.Count() = 0 then return
    labels = []
    for each h in hist
        if labels.Count() < 6 then labels.Push(strOr(h))
    end for
    m.history.content = labelContent(labels)
    m.history.visible = true
    m.histTitle.visible = true
end sub

sub onHistorySelected_x()
    idx = m.history.itemSelected
    hist = getSearchHistory()
    if idx < hist.Count()
        m.kbd.text = strOr(hist[idx])
        runSearch(strOr(hist[idx]), true)
    end if
end sub
sub onHistorySelected()
    try
        onHistorySelected_x()
    catch e
        reportCrash("SearchScreen.onHistorySelected", e)
    end try
end sub

sub openKeyboard()
    dlg = CreateObject("roSGNode", "StandardKeyboardDialog")
    dlg.title = "Pesquisar filmes e séries"
    dlg.text = m.lastQuery
    dlg.buttons = ["Pesquisar", "Cancelar"]
    dlg.observeFieldScoped("buttonSelected", "onKeyboardButton")
    m.dialog = dlg
    m.top.getScene().dialog = dlg
end sub

sub onKeyboardButton_x()
    dlg = m.dialog
    idx = dlg.buttonSelected
    text = dlg.text.Trim()
    dlg.close = true
    if idx = 0 and text <> ""
        m.kbd.text = text
        runSearch(text, true)
    end if
end sub
sub onKeyboardButton()
    try
        onKeyboardButton_x()
    catch e
        reportCrash("SearchScreen.onKeyboardButton", e)
    end try
end sub

sub captureSearchContext()
    m.searchGen = m.searchGen + 1
    m.searchSource = getActiveSourceKey()
    m.searchProfile = currentProfileId()
    m.searchKid = isKidProfile()
    m.searchContextReady = true
    m.searchAccount = invalid
    m.task = invalid
    m.xtVodSearchTask = invalid
    m.xtSeriesSearchTask = invalid
end sub

function searchContextValid() as boolean
    if not m.searchContextReady then return false
    if m.searchSource <> getActiveSourceKey() or m.searchProfile <> currentProfileId() or m.searchKid <> isKidProfile() then return false
    if Left(m.searchSource, 3) = "xt:"
        currentXtSearch = searchActiveXtream()
        if currentXtSearch = invalid or m.searchAccount = invalid then return false
        if currentXtSearch.key <> m.searchAccount.key or currentXtSearch.server <> m.searchAccount.server or currentXtSearch.user <> m.searchAccount.user or currentXtSearch.pass <> m.searchAccount.pass then return false
    end if
    return true
end function

function searchActiveXtream() as dynamic
    src = getActiveSourceKey()
    if Left(src, 3) <> "xt:" or isKidProfile() then return invalid
    return findXtreamAccountByKey(Mid(src, 4))
end function

sub runSearch(text as string, save as boolean)
    m.lastQuery = text
    m.top.lastQuery = text
    if save then addSearchHistory(text)
    captureSearchContext()
    m.rows.visible = true
    m.status.text = ""
    m.status.visible = false
    m.focusTitle.text = ""
    m.skeleton.visible = true
    m.rows.content = invalid
    src = getActiveSourceKey()
    if Left(src, 3) = "xt:"
        acct = searchActiveXtream()
        if acct = invalid
            m.skeleton.visible = false
            m.status.text = "A conta Xtream ativa não está disponível neste perfil."
            m.status.visible = true
            return
        end if
        m.header.text = "Pesquisar (Xtream · " + strOr(acct.name) + "): " + text
        m.searchAccount = acct
        m.xtSearchRows = []
        m.xtSearchPending = 2
        m.xtSearchFailed = false
        m.xtSearchFailureText = ""
        m.xtSearchHasMore = false
        m.xtVodSearchTask = startAddonTask({ kind: "xtvod", account: acct, categoryId: "", query: text, offset: 0, limit: 60, gen: m.searchGen }, "onXtSearchResults")
        m.xtSeriesSearchTask = startAddonTask({ kind: "xtseries", account: acct, categoryId: "", query: text, offset: 0, limit: 60, gen: m.searchGen }, "onXtSearchResults")
        return
    end if
    m.header.text = "Pesquisar: " + text
    m.task = startAddonTask({ kind: "search", query: text, gen: m.searchGen }, "onResults")
end sub

sub onXtSearchResults_x(event as object)
    node = event.getRoSGNode()
    if node = invalid or node.request = invalid then return
    if node.request.gen <> m.searchGen or not searchContextValid() then return
    xtSearchIsMovie = false
    xtSearchIsSeries = false
    if m.xtVodSearchTask <> invalid then xtSearchIsMovie = node.isSameNode(m.xtVodSearchTask)
    if m.xtSeriesSearchTask <> invalid then xtSearchIsSeries = node.isSameNode(m.xtSeriesSearchTask)
    if not xtSearchIsMovie and not xtSearchIsSeries then return
    if xtSearchIsMovie then m.xtVodSearchTask = invalid
    if xtSearchIsSeries then m.xtSeriesSearchTask = invalid
    res = event.getData()
    if res = invalid or res.ok <> true or res.items = invalid
        m.xtSearchFailed = true
        if m.xtSearchFailureText = "" then m.xtSearchFailureText = xtCatalogDiagnostic(res)
        logEvent("Pesquisa Xtream · " + xtCatalogDiagnostic(res))
    else
        if boolOr(res.hasMore) then m.xtSearchHasMore = true
        xtSearchItems = []
        for each entry in res.items
            parsed = mediaIdParse(strOr(entry.id))
            if strOr(parsed.a) = m.searchAccount.key and ((xtSearchIsMovie and parsed.k = "xtream_movie") or (xtSearchIsSeries and parsed.k = "xtream_series")) then xtSearchItems.Push(entry)
        end for
        if xtSearchItems.Count() > 0
            rowTitle = "Xtream · Filmes"
            if xtSearchIsSeries then rowTitle = "Xtream · Séries"
            m.xtSearchRows.Push({ title: rowTitle, items: xtSearchItems })
        end if
    end if
    m.xtSearchPending = m.xtSearchPending - 1
    if m.xtSearchPending <= 0
        m.skeleton.visible = false
        if m.xtSearchRows.Count() = 0
            m.status.text = "Sem resultados na conta Xtream para " + Chr(34) + m.lastQuery + Chr(34) + "."
            if m.xtSearchFailed then m.status.text = m.xtSearchFailureText + Chr(10) + "Tenta novamente."
            m.status.visible = true
            return
        end if
        m.status.visible = false
        m.rows.visible = true
        m.rows.content = buildRowContent(m.xtSearchRows)
        if m.xtSearchFailed then m.header.text = m.header.text + " · resultados parciais"
        if m.xtSearchHasMore then m.top.findNode("hint").text = "Até 60 resultados por tipo. Refina a pesquisa para encontrar outros títulos."
        if not m.kbd.visible or not m.kbd.isInFocusChain()
            m.focusTarget = m.rows
            m.rows.setFocus(true)
        end if
    end if
end sub
sub onXtSearchResults(event as object)
    try
        onXtSearchResults_x(event)
    catch e
        reportCrash("SearchScreen.onXtSearchResults", e)
    end try
end sub

sub onResults_x(event as object)
    if m.task = invalid or not event.getRoSGNode().isSameNode(m.task) then return
    if m.task.request <> invalid and m.task.request.gen <> invalid and m.searchGen <> invalid and m.task.request.gen <> m.searchGen then return
    if not searchContextValid() or Left(getActiveSourceKey(), 3) = "xt:" then return
    res = event.getData()
    m.task = invalid
    if res = invalid
        m.skeleton.visible = false
        m.status.text = "Não foi possível concluir a pesquisa."
        m.status.visible = true
        return
    end if
    storeManifests(res)
    m.skeleton.visible = false
    if res.rows = invalid or res.rows.Count() = 0
        m.status.text = "Sem resultados para " + Chr(34) + m.lastQuery + Chr(34) + "."
        m.status.visible = true
        return
    end if
    m.status.visible = false
    m.rows.visible = true
    m.rows.content = buildRowContent(res.rows)
    ' enquanto se escreve, o foco fica no teclado; só vai para os resultados quando se pede
    if not m.kbd.visible or not m.kbd.isInFocusChain()
        m.focusTarget = m.rows
        m.rows.setFocus(true)
    end if
end sub
sub onResults(event as object)
    try
        onResults_x(event)
    catch e
        reportCrash("SearchScreen.onResults", e)
    end try
end sub

sub onRowSelected_x()
    if not searchContextValid()
        m.rows.content = invalid
        m.status.text = "A fonte ou o perfil mudou. Repete a pesquisa."
        m.status.visible = true
        return
    end if
    item = itemFromRowList(m.rows)
    if item <> invalid and Left(m.searchSource, 3) = "xt:"
        parsed = mediaIdParse(strOr(item.id))
        if strOr(parsed.a) <> m.searchAccount.key then return
    end if
    ' a pesquisa só entra nas recentes quando escolhes um resultado
    if item <> invalid and m.lastQuery <> "" and m.kbd.visible then addSearchHistory(m.lastQuery)
    if item <> invalid then m.top.itemSelected = item
end sub
sub onRowSelected()
    try
        onRowSelected_x()
    catch e
        reportCrash("SearchScreen.onRowSelected", e)
    end try
end sub

sub onRowFocused_x()
    title = focusedTitle(m.rows)
    if title <> "" then title = title + "   ·   Disponibilidade por confirmar"
    m.focusTitle.text = title
end sub
sub onRowFocused()
    try
        onRowFocused_x()
    catch e
        reportCrash("SearchScreen.onRowFocused", e)
    end try
end sub

function onKeyEvent_x(key as string, press as boolean) as boolean
    if not press then return false
    if key = "options"
        openKeyboard()
        return true
    end if
    if not m.kbd.visible then return false
    if key = "right" and m.kbd.isInFocusChain() and m.rows.content <> invalid
        m.focusTarget = m.rows
        m.rows.setFocus(true)
        return true
    else if key = "left" and m.rows.isInFocusChain()
        m.focusTarget = m.kbd
        m.kbd.setFocus(true)
        return true
    else if key = "down" and m.kbd.isInFocusChain() and m.history.visible
        m.focusTarget = m.history
        m.history.setFocus(true)
        return true
    else if key = "up" and m.history.isInFocusChain()
        m.focusTarget = m.kbd
        m.kbd.setFocus(true)
        return true
    else if key = "back" and m.rows.isInFocusChain()
        m.focusTarget = m.kbd
        m.kbd.setFocus(true)
        return true
    end if
    return false
end function
function onKeyEvent(key as string, press as boolean) as boolean
    handled = false
    try
        handled = onKeyEvent_x(key, press)
    catch e
        reportCrash("SearchScreen.onKeyEvent", e)
    end try
    return handled
end function
