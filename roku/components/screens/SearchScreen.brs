' Pesquisa: histórico, teclado (com voz) e resultados dos add-ons.
' Também serve para a "filmografia" de um ator (campo query + TMDB opcional).

sub init_x()
    m.rows = m.top.findNode("rows")
    m.history = m.top.findNode("history")
    m.status = m.top.findNode("status")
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
    if m.kbd.text.Trim() = m.lastQuery then return
    if m.task <> invalid then m.task.unobserveField("result")
    m.task = invalid
    m.lastQuery = ""
    m.top.lastQuery = ""
    m.rows.content = invalid
    m.focusTitle.text = ""
    m.resultCount.text = ""
    if Len(m.kbd.text.Trim()) < 2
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
    if m.top.hasFocus() then focusSearch(m.focusTarget)
end sub

sub focusSearch(node as object)
    m.focusTarget = node
    if node.isSameNode(m.rows)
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
        setSearchLoading(true)
        m.lastQuery = q
        m.task = startAddonTask({ kind: "person", name: q, tmdbKey: cfgRead("tmdbKey", ""), traktId: cfgRead("traktId", "") }, "onResults")
        return
    end if
    showHistory()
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

sub showHistory()
    hist = getSearchHistory()
    focusSearch(m.kbd)
    if hist.Count() = 0
        m.history.content = invalid
        m.history.visible = false
        m.histTitle.visible = false
        return
    end if
    labels = []
    for each h in hist
        if labels.Count() < 5 then labels.Push(strOr(h))
    end for
    m.history.content = labelContent(labels)
    m.history.visible = true
    m.histTitle.visible = true
end sub

sub onHistorySelected_x()
    idx = m.history.itemSelected
    hist = getSearchHistory()
    if idx >= 0 and idx < hist.Count()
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

sub runSearch(text as string, save as boolean)
    if m.task <> invalid then m.task.unobserveField("result")
    m.lastQuery = text
    m.top.lastQuery = text
    if save then addSearchHistory(text)
    m.hint.text = "Resultados para «" + text + "»"
    m.rows.visible = true
    m.status.text = ""
    m.focusTitle.text = ""
    m.resultCount.text = ""
    setSearchLoading(true)
    m.rows.content = invalid
    m.task = startAddonTask({ kind: "search", query: text }, "onResults")
end sub

sub setSearchLoading(active as boolean)
    m.skeleton.visible = active
    m.skeleton.active = active and cfgRead("reduceMotion", "0") <> "1"
    if active
        m.rowsFade.control = "stop"
        m.rows.opacity = 1
        m.status.visible = false
    end if
end sub

sub onResults_x(event as object)
    if m.task = invalid or not event.getRoSGNode().isSameNode(m.task) then return
    res = event.getData()
    storeManifests(res)
    setSearchLoading(false)
    if res.ok = false
        m.status.text = "Pesquisa indisponível. Volta a introduzir o título para tentar novamente."
        m.status.visible = true
        return
    end if
    if res.rows = invalid or res.rows.Count() = 0
        m.status.text = "Sem resultados para " + Chr(34) + m.lastQuery + Chr(34) + "."
        m.status.visible = true
        return
    end if
    m.status.visible = false
    m.rows.visible = true
    total = 0
    for each row in res.rows
        total = total + row.items.Count()
    end for
    if res.incomplete = true
        m.resultCount.text = "Parcial · " + total.ToStr()
    else if total = 1
        m.resultCount.text = "1 resultado"
    else
        m.resultCount.text = total.ToStr() + " resultados"
    end if
    m.rows.content = buildRowContent(res.rows)
    if cfgRead("reduceMotion", "0") <> "1"
        m.rowsFade.control = "stop"
        m.rowsFade.control = "start"
    else
        m.rows.opacity = 1
    end if
    ' enquanto se escreve, o foco fica no teclado; só vai para os resultados quando se pede
    if not m.inputPane.visible or not m.inputPane.isInFocusChain()
        focusSearch(m.rows)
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
    if item <> invalid and m.lastQuery <> "" and m.inputPane.visible then addSearchHistory(m.lastQuery)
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
    if not m.inputPane.visible then return false
    if key = "options"
        openKeyboard()
        return true
    end if
    if key = "right" and (m.kbd.isInFocusChain() or m.history.isInFocusChain()) and m.rows.content <> invalid
        focusSearch(m.rows)
        return true
    else if key = "left" and m.rows.isInFocusChain()
        focused = m.rows.rowItemFocused
        if focused <> invalid and focused.Count() > 1 and focused[1] = 0
            focusSearch(m.kbd)
            return true
        end if
    else if key = "down" and m.kbd.isInFocusChain() and m.history.visible
        focusSearch(m.history)
        return true
    else if key = "up" and m.history.isInFocusChain()
        focusSearch(m.kbd)
        return true
    else if key = "back" and m.rows.isInFocusChain()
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
