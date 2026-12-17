' Pesquisa: histórico, teclado (com voz) e resultados dos add-ons.
' Também serve para a "filmografia" de um ator (campo query + TMDB opcional).

sub init_x()
    m.rows = m.top.findNode("rows")
    m.history = m.top.findNode("history")
    m.status = m.top.findNode("status")
    m.tools = m.top.findNode("tools")
    m.filterCaption = m.top.findNode("filterCaption")
    m.tools.observeField("buttonSelected", "onSearchTool")
    m.filter = "all"
    m.result = invalid
    m.loading = false
    m.preferResults = false
    m.historySnapshot = []
    m.header = m.top.findNode("header")
    m.skeleton = m.top.findNode("skeleton")
    m.focusTitle = m.top.findNode("focusTitle")
    m.resultCount = m.top.findNode("resultCount")
    m.hint = m.top.findNode("hint")
    m.inputPane = m.top.findNode("inputPane")
    m.resultsPane = m.top.findNode("resultsPane")
    m.inputRail = m.top.findNode("inputRail")
    m.resultsRail = m.top.findNode("resultsRail")
    m.rowsFade = m.top.findNode("rowsFade")
    m.rows.observeField("rowItemSelected", "onRowSelected")
    m.rows.observeField("rowItemFocused", "onRowFocused")
    m.history.observeField("itemSelected", "onHistorySelected")
    m.top.observeField("focusedChild", "onFocusedChild")
    m.lastQuery = ""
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
    if m.top.closing then return
    query = catalogueSearchText(m.kbd.text)
    if query = m.lastQuery then return
    cancelSearchTask()
    m.lastQuery = ""
    m.top.lastQuery = ""
    m.result = invalid
    m.preferResults = false
    clearSearchRows()
    if Len(query) < 2
        m.hint.text = "Resultados"
        m.status.text = "Escreve pelo menos duas letras."
        m.status.visible = true
        setSearchLoading(false)
        return
    end if
    m.hint.text = "A pesquisar…"
    setSearchLoading(true)
    m.typeTimer.control = "start"
end sub

sub onTypePause()
    try
        t = catalogueSearchText(m.kbd.text)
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
    if m.top.hasFocus() then focusSearch(m.focusTarget)
end sub

sub focusSearch(node as object)
    m.focusTarget = node
    if node.isSameNode(m.rows) or node.isSameNode(m.tools)
        m.inputRail.color = &h30465DFF
        m.resultsRail.color = &hFFC16BFF
    else
        m.inputRail.color = &hFFC16BFF
        m.resultsRail.color = &h30465DFF
    end if
    node.setFocus(true)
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
        m.hint.text = "Filmografia"
        m.inputPane.visible = false
        m.resultsPane.translation = [96, 154]
        m.rows.itemSize = [1728, 334]
        m.resultsRail.width = 1728
        m.resultCount.translation = [1508, 22]
        m.skeleton.columns = 9
        focusSearch(m.tools)
        runFilmography(q)
        return
    end if
    storedFilter = cfgRead(pkey("searchType"), "all")
    if storedFilter = "movie" or storedFilter = "series" then m.filter = storedFilter
    refreshFilterCaption()
    showHistory(true)
    ' a app voltou a abrir: repete a pesquisa que estava no ecrã
    if strOr(m.top.restoreQuery) <> ""
        m.kbd.text = m.top.restoreQuery
        runSearch(m.top.restoreQuery, false)
    end if
end sub
sub onStart()
    try
        onStart_x()
    catch e
        reportCrash("SearchScreen.onStart", e)
    end try
end sub

sub showHistory(focusInput as boolean)
    hist = getSearchHistory()
    if focusInput then focusSearch(m.kbd)
    m.historySnapshot = []
    if hist.Count() = 0
        m.history.content = invalid
        m.history.visible = false
        m.histTitle.visible = false
        return
    end if
    for each h in hist
        if m.historySnapshot.Count() < 5 then m.historySnapshot.Push(strOr(h))
    end for
    m.history.content = labelContent(m.historySnapshot)
    m.history.visible = true
    m.histTitle.visible = true
end sub

sub onHistorySelected_x()
    idx = m.history.itemSelected
    if idx >= 0 and idx < m.historySnapshot.Count()
        query = m.historySnapshot[idx]
        m.kbd.text = query
        runSearch(query, true)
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
    dlg.text = catalogueSearchText(m.kbd.text)
    dlg.buttons = ["Pesquisar", "Cancelar"]
    dlg.observeFieldScoped("buttonSelected", "onKeyboardButton")
    m.dialog = dlg
    m.top.getScene().dialog = dlg
end sub

sub onKeyboardButton_x()
    dlg = m.dialog
    idx = dlg.buttonSelected
    text = catalogueSearchText(dlg.text)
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

sub cancelSearchTask()
    if m.task <> invalid
        m.task.unobserveField("result")
        m.task.control = "stop"
        m.task = invalid
    end if
end sub

sub onClosing()
    if not m.top.closing then return
    m.typeTimer.control = "stop"
    m.rowsFade.control = "stop"
    cancelSearchTask()
    setSearchLoading(false)
end sub

sub clearSearchRows()
    m.rows.visible = false
    m.rows.content = invalid
    m.focusTitle.text = ""
    m.resultCount.text = ""
end sub

sub runSearch(text as string, save as boolean)
    if m.top.closing then return
    text = catalogueSearchText(text)
    m.typeTimer.control = "stop"
    if Len(text) < 2 then return
    cancelSearchTask()
    m.lastQuery = text
    m.top.lastQuery = text
    if save
        addSearchHistory(text)
        showHistory(false)
    end if
    m.preferResults = save
    m.hint.text = "Resultados para «" + text + "»"
    beginSearch({ kind: "search", query: text })
end sub

sub runFilmography(person as string)
    cancelSearchTask()
    m.lastQuery = person
    m.preferResults = true
    m.hint.text = "Filmografia"
    beginSearch({ kind: "person", name: person, tmdbKey: cfgRead("tmdbKey", ""), traktId: cfgRead("traktId", "") })
end sub

sub beginSearch(request as object)
    if m.rows.isInFocusChain() then focusSearch(m.tools)
    m.result = invalid
    clearSearchRows()
    setSearchLoading(true)
    m.task = startAddonTask(request, "onResults")
end sub

sub setSearchLoading(active as boolean)
    m.loading = active
    m.skeleton.visible = active
    m.skeleton.active = active and cfgRead("reduceMotion", "0") <> "1"
    if active
        m.rowsFade.control = "stop"
        m.rows.opacity = 1
        m.status.visible = false
    end if
end sub

sub onSearchTool()
    try
        idx = m.tools.buttonSelected
        if idx = 3
            if m.loading then return
            if m.top.query <> ""
                runFilmography(m.top.query)
            else
                query = catalogueSearchText(m.kbd.text)
                if Len(query) >= 2
                    runSearch(query, false)
                else
                    focusSearch(m.kbd)
                end if
            end if
            return
        end if
        if idx < 0 or idx > 2 then return
        filter = catalogueSearchFilter(idx)
        if filter = m.filter then return
        m.filter = filter
        if m.inputPane.visible then cfgWrite(pkey("searchType"), m.filter)
        refreshFilterCaption()
        if m.result <> invalid and not m.loading then renderSearchResult(false)
    catch e
        reportCrash("SearchScreen.onSearchTool", e)
    end try
end sub

sub refreshFilterCaption()
    label = "Todos"
    if m.filter = "movie" then label = "Filmes"
    if m.filter = "series" then label = "Séries"
    m.filterCaption.text = "A mostrar: " + label
end sub

sub onResults_x(event as object)
    if m.top.closing or m.task = invalid or not event.getRoSGNode().isSameNode(m.task) then return
    m.task.unobserveField("result")
    m.task = invalid
    res = event.getData()
    if type(res) <> "roAssociativeArray" then res = { ok: false }
    storeManifests(res)
    m.result = res
    setSearchLoading(false)
    if m.top.query <> "" and res.source = "search" then m.hint.text = "Pesquisa pelo nome · Filmografia não confirmada"
    renderSearchResult(true)
    if m.preferResults and m.top.isInFocusChain()
        target = m.tools
        if m.rows.content <> invalid then target = m.rows
        focusSearch(target)
    end if
    m.preferResults = false
end sub

sub renderSearchResult(animate as boolean)
    res = m.result
    filtered = catalogueSearchRows(res, m.filter)
    state = catalogueSearchState(strOr(res.scope), res.ok = true, res.incomplete = true, filtered.total, filtered.count)
    if m.rows.isInFocusChain() and filtered.count = 0 then focusSearch(m.tools)
    clearSearchRows()
    m.status.visible = (filtered.count = 0)
    if state = "unconfigured"
        m.status.text = "Nenhum add-on configurado. Liga uma fonte compatível nas Definições."
    else if state = "unsupported"
        m.status.text = "Os add-ons ligados não oferecem pesquisa. Podes navegar os catálogos no Início."
    else if state = "filtered"
        m.status.text = "Nenhum resultado neste filtro. Escolhe «Todos» para ver os restantes títulos."
        if res.incomplete = true then m.status.text = "Consulta parcial. Muda de filtro ou escolhe «Repetir»."
    else if state = "retry"
        m.status.text = "Não foi possível confirmar resultados. Escolhe «Repetir» para consultar as fontes novamente."
        if res.limited = true then m.status.text = "Pesquisa parcial: foi atingido o limite de add-ons ou catálogos. Também podes explorar cada fonte no Início."
    else if state = "empty"
        m.status.text = "Sem resultados para «" + m.lastQuery + "»."
    else
        total = filtered.count.ToStr() + " resultados"
        if filtered.count = 1 then total = "1 resultado"
        if state = "partial-results" then total = "Parcial · " + total
        m.resultCount.text = total
        m.rows.content = buildRowContent(filtered.rows)
        m.rows.visible = true
        m.rowsFade.control = "stop"
        m.rows.opacity = 1
        if animate and m.top.visible and cfgRead("reduceMotion", "0") <> "1" then m.rowsFade.control = "start"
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
    item = itemFromRowList(m.rows)
    ' a pesquisa só entra nas recentes quando escolhes um resultado
    if item <> invalid and m.lastQuery <> "" and m.inputPane.visible
        addSearchHistory(m.lastQuery)
        showHistory(false)
    end if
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
    cell = focusedContent(m.rows)
    m.focusTitle.text = ""
    if cell = invalid then return
    title = cleanText(cell.title)
    kind = "Filme"
    if cell.metaType = "series" then kind = "Série"
    if title <> "" then m.focusTitle.text = title + "   ·   " + kind + "   ·   Fontes na ficha"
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
    if key = "options" and m.inputPane.visible
        openKeyboard()
        return true
    end if
    if key = "right" and m.inputPane.visible and (m.kbd.isInFocusChain() or m.history.isInFocusChain())
        focusSearch(m.tools)
        return true
    else if key = "down" and m.tools.isInFocusChain() and m.rows.content <> invalid
        focusSearch(m.rows)
        return true
    else if key = "up" and m.rows.isInFocusChain()
        position = m.rows.rowItemFocused
        if position <> invalid and position.Count() > 0 and position[0] = 0
            focusSearch(m.tools)
            return true
        end if
    else if key = "left" and m.tools.isInFocusChain() and m.inputPane.visible
        focusSearch(m.kbd)
        return true
    else if key = "left" and m.rows.isInFocusChain() and m.inputPane.visible
        position = m.rows.rowItemFocused
        if position <> invalid and position.Count() > 1 and position[1] = 0
            focusSearch(m.kbd)
            return true
        end if
    else if key = "down" and m.kbd.isInFocusChain() and m.history.visible
        focusSearch(m.history)
        return true
    else if key = "up" and m.history.isInFocusChain()
        focusSearch(m.kbd)
        return true
    else if key = "back" and m.inputPane.visible and (m.tools.isInFocusChain() or m.rows.isInFocusChain())
        focusSearch(m.kbd)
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
