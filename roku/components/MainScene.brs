' Cena principal: navegação, sincronização com o Stremio e envio de progresso

sub init_x()
    m.top.backgroundColor = "0x0B1019FF"
    m.top.backgroundURI = ""
    if glassMode() then m.top.backgroundURI = "pkg:/images/glass_bg_fhd.jpg"
    g = m.global
    if not g.hasField("manifests") then g.addField("manifests", "assocarray", false)
    if not g.hasField("stremioAddons") then g.addField("stremioAddons", "array", false)
    if not g.hasField("library") then g.addField("library", "array", false)
    if not g.hasField("syncState") then g.addField("syncState", "string", false)
    if not g.hasField("iptvLast") then g.addField("iptvLast", "assocarray", false)
    if not g.hasField("vodLast") then g.addField("vodLast", "assocarray", false)
    if not g.hasField("accent") then g.addField("accent", "string", false)
    if not g.hasField("crash") then g.addField("crash", "string", true)
    g.observeField("crash", "onCrash")
    if checkPlayGuard()
        logEvent("A app fechou a meio de uma fonte; essa fonte passa a ficar no fim da lista")
        m.guardTimer = CreateObject("roSGNode", "Timer")
        m.guardTimer.duration = 4
        m.guardTimer.observeField("fire", "onGuardNotice")
        m.top.appendChild(m.guardTimer)
        m.guardTimer.control = "start"
    end if
    g.accent = ""
    g.accent = accentColor()
    g.manifests = {}
    g.stremioAddons = []
    g.library = []
    m.screens = m.top.findNode("screens")
    m.overlay = m.top.findNode("overlay")
    m.player = invalid
    m.syncTask = invalid
    m.navTask = invalid
    m.navPending = invalid
    m.exitAfterNav = false
    m.stack = []
    m.pushTasks = []
    m.settingsChanged = false
    m.focusGuard = CreateObject("roSGNode", "Timer")
    m.focusGuard.duration = 1
    m.focusGuard.repeat = true
    m.focusGuard.observeField("fire", "onFocusGuard")
    m.top.appendChild(m.focusGuard)
    m.focusGuard.control = "start"

    startSync()

    m.home = CreateObject("roSGNode", "HomeScreen")
    m.home.observeField("itemSelected", "onItemSelected")
    m.home.observeField("directTitleSelected", "onDirectTitleSelected")
    m.home.observeField("menuSelected", "onMenuSelected")
    pushScreen(m.home)
    ' primeira utilização: assistente de 3 passos enquanto a app não estiver configurada
    if cfgRead("onboarded", "") <> "1" and cfgRead("torboxKey", "") = "" and getIptvLists().Count() = 0 and not stremioLinked()
        w = CreateObject("roSGNode", "WelcomeScreen")
        w.observeField("action", "onSettingsAction")
        w.observeField("done", "onWelcomeDone")
        pushScreen(w)
    else
        ' A leitura da cache é assíncrona; não bloquear a thread SceneGraph.
        if cfgRead("restoreState", "1") = "1" and not isKidProfile()
            queueNav({ op: "read" })
        else
            clearNav()
        end if
    end if
    m.navReady = true
    refreshTraktToken()
    if cfgRead("updateUrl", "") <> "" then checkUpdate(false)
    startSyncServer()
    ' de 10 em 10 minutos: os downloads pedidos ao TorBox já estão prontos?
    m.tbTimer = CreateObject("roSGNode", "Timer")
    m.tbTimer.duration = 600
    m.tbTimer.repeat = true
    m.tbTimer.observeField("fire", "onTbTimer")
    ' sincronização na nuvem: ao abrir, a cada 10 min (com o temporizador do TorBox) e ao fechar um vídeo
    cloudSync()
    m.top.appendChild(m.tbTimer)
    m.tbTimer.control = "start"
    ' modo ambiente: com a app parada, as imagens dos teus títulos; OK começa a ver o que está a passar
    m.ambTimer = CreateObject("roSGNode", "Timer")
    m.ambTimer.duration = 20
    m.ambTimer.repeat = true
    m.ambTimer.observeField("fire", "onAmbTimer")
    m.top.appendChild(m.ambTimer)
    m.ambTimer.control = "start"
    ' lembretes de programas (TV ao vivo): verifica a cada 30 s
    m.remTimer = CreateObject("roSGNode", "Timer")
    m.remTimer.duration = 30
    m.remTimer.repeat = true
    m.remTimer.observeField("fire", "onRemTimer")
    m.top.appendChild(m.remTimer)
    m.remTimer.control = "start"
    if cfgRead("torboxKey", "") <> "" then m.tbTask = startAddonTask({ kind: "tbme", key: cfgRead("torboxKey", "") }, "onTbMe")
    ' velocidade real da Internet, no máximo de 6 em 6 h: as fontes pesadas demais passam para trás
    if nowEpoch() - Int(Val(cfgRead("netKbpsAt", "0"))) > 6 * 3600 then m.spdTask = startAddonTask({ kind: "speedtest" }, "onSpeedTest")

    ' abertura animada (pode ser desligada nas Definições)
    if cfgRead("introAnim", "1") = "1" and cfgRead("reduceMotion", "0") <> "1" and not boolOr(m.restored)
        m.intro = CreateObject("roSGNode", "IntroScreen")
        if m.intro <> invalid
            m.intro.observeField("done", "onIntroDone")
            m.top.appendChild(m.intro)
            m.intro.callFunc("beginIntro")
        end if
    end if
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("MainScene.init", e)
    end try
end sub

sub onIntroDone_x()
    if m.intro <> invalid
        m.top.removeChild(m.intro)
        m.intro = invalid
    end if
end sub
sub onIntroDone()
    try
        onIntroDone_x()
    catch e
        reportCrash("MainScene.onIntroDone", e)
    end try
end sub

' ---------- Transições ----------

sub animateIn(node as object, slide as boolean)
    if cfgRead("reduceMotion", "0") = "1"
        node.opacity = 1
        return
    end if
    if slide
        anim = makeFade(m.screens, node, 0.0, 1.0, 0.28, [70, 0])
    else
        anim = makeFade(m.screens, node, 0.0, 1.0, 0.22, invalid)
    end if
    anim.observeField("state", "onAnimState")
end sub

sub onAnimState_x(event as object)
    anim = event.getRoSGNode()
    if anim.state = "stopped"
        p = anim.getParent()
        if p <> invalid then p.removeChild(anim)
    end if
end sub
sub onAnimState(event as object)
    try
        onAnimState_x(event)
    catch e
        reportCrash("MainScene.onAnimState", e)
    end try
end sub

' ---------- Sincronização Stremio ----------

sub startSync()
    key = cfgRead("stremioKey", "")
    if m.syncTask <> invalid
        if m.syncTask.hasField("result") then m.syncTask.unobserveField("result")
        m.syncTask.control = "stop"
        m.syncTask = invalid
    end if
    m.syncAuthKey = key
    if key = ""
        m.global.stremioAddons = []
        m.global.library = []
        m.global.syncState = "none"
        return
    end if
    m.global.syncState = "running"
    m.syncTask = CreateObject("roSGNode", "StremioTask")
    m.syncTask.request = { kind: "sync", authKey: key }
    m.syncTask.observeField("result", "onSync")
    m.syncTask.control = "run"
end sub

sub onSync_x(event as object)
    node = event.getRoSGNode()
    if m.syncTask = invalid then return
    if not node.isSameNode(m.syncTask) then return
    node.unobserveField("result")
    m.syncTask = invalid
    if strOr(m.syncAuthKey) <> cfgRead("stremioKey", "") then return
    res = event.getData()
    if type(res) <> "roAssociativeArray"
        m.global.syncState = "done"
        showSyncError("Resposta inválida do servidor.")
        return
    end if
    if res.ok = true and type(res.addons) = "roArray" and type(res.library) = "roArray"
        bases = []
        man = m.global.manifests
        if type(man) <> "roAssociativeArray" then man = {}
        for each a in res.addons
            if type(a) = "roAssociativeArray"
                base = strOr(a.base)
                if base <> ""
                    bases.Push(base)
                    if type(a.manifest) = "roAssociativeArray" then man[base] = a.manifest
                end if
            end if
        end for
        m.global.manifests = man
        m.global.stremioAddons = bases
        m.global.library = res.library
    end if
    m.global.syncState = "done"
    m.home.reloadRequest = true
    if res.ok <> true or type(res.addons) <> "roArray" or type(res.library) <> "roArray"
        logEvent("Stremio: falha de sincronização")
        showSyncError("Não foi possível obter os catálogos da conta.")
    end if
end sub
sub onSync(event as object)
    try
        onSync_x(event)
    catch e
        reportCrash("MainScene.onSync", e)
    end try
end sub

sub showSyncError(msg as string)
    dlg = CreateObject("roSGNode", "StandardMessageDialog")
    dlg.title = "Stremio"
    dlg.message = ["Não foi possível sincronizar a conta: " + msg, "Podes voltar a ligar a conta nas Definições."]
    dlg.buttons = ["OK"]
    dlg.observeFieldScoped("buttonSelected", "onDialogClose")
    m.top.dialog = dlg
end sub

sub onDialogClose_x()
    if m.top.dialog <> invalid then m.top.dialog.close = true
end sub
sub onDialogClose()
    try
        onDialogClose_x()
    catch e
        reportCrash("MainScene.onDialogClose", e)
    end try
end sub

sub onPushJson_x(event as object)
    json = event.getData()
    if json = invalid or json = "" then return
    key = cfgRead("stremioKey", "")
    if key = "" then return
    libApplyLocal(ParseJson(json))
    t = CreateObject("roSGNode", "StremioTask")
    t.request = { kind: "push", authKey: key, itemJson: json }
    t.observeField("result", "onPushDone")
    m.pushTasks.Push(t)
    t.control = "run"
end sub
sub onPushJson(event as object)
    try
        onPushJson_x(event)
    catch e
        reportCrash("MainScene.onPushJson", e)
    end try
end sub

sub onPushDone_x(event as object)
    node = event.getRoSGNode()
    out = []
    for each t in m.pushTasks
        if not t.isSameNode(node) then out.Push(t)
    end for
    m.pushTasks = out
end sub
sub onPushDone(event as object)
    try
        onPushDone_x(event)
    catch e
        reportCrash("MainScene.onPushDone", e)
    end try
end sub

' ---------- Pilha de ecrãs ----------

sub pushScreen(node as object)
    if m.stack.Count() > 0
        m.stack.Peek().visible = false
    end if
    ' Explicit Cinema Glass surfaces retain their designed contrast in either preference.
    if glassMode() and not cinemaOwnGlass(node.subtype()) then glassify(node)
    applyAccent(node, accentColor())
    m.screens.appendChild(node)
    m.stack.Push(node)
    node.visible = true
    m.screens.visible = true
    if m.player <> invalid and m.player.mode = "full" then m.player.mode = "mini"
    node.setFocus(true)
    if m.stack.Count() > 1 then animateIn(node, true)
    saveNav()
end sub

sub popScreen()
    if m.stack.Count() <= 1 then return
    top = m.stack.Pop()
    if top.hasField("closing") then top.closing = true
    m.screens.removeChild(top)
    prev = m.stack.Peek()
    prev.visible = true
    animateIn(prev, false)
    if m.player = invalid or m.player.mode = "mini" then prev.setFocus(true)
    if prev.isSameNode(m.home)
        if m.settingsChanged = true
            m.settingsChanged = false
            m.home.reloadRequest = true
        else
            m.home.refreshLocal = true
        end if
    end if
    if prev.hasField("refresh") then prev.refresh = true
    saveNav()
end sub

sub onItemSelected_x(event as object)
    item = event.getData()
    if item = invalid or item.id = invalid then return
    if rokuDirectOnly() then return
    details = CreateObject("roSGNode", "DetailsScreen")
    details.observeField("playRequest", "onPlayRequest")
    details.observeField("pushJson", "onPushJson")
    details.observeField("itemSelected", "onItemSelected")
    details.observeField("personSelected", "onPersonSelected")
    tagNav(details, { k: "details", item: navItem(item) })
    pushScreen(details)
    details.item = item
end sub
sub onItemSelected(event as object)
    try
        onItemSelected_x(event)
    catch e
        reportCrash("MainScene.onItemSelected", e)
    end try
end sub

sub onDirectTitleSelected(event as object)
    try
        pick = event.getData()
        if pick = invalid then return
        origin = event.getRoSGNode()
        if m.stack.Count() = 0 or not m.stack.Peek().isSameNode(origin) then return
        if not origin.isSameNode(m.home)
            if origin.subtype() <> "IptvScreen" then return
            if not origin.catalogOnly then return
        end if
        origin.directTitleSelected = invalid
        if not directTitleCurrent(pick) then return
        if pick.action = "play" and pick.item.mediaType = "movie"
            request = directTitleMedia(pick, pick.item, [], true)
            if request <> invalid
                startMedia(request)
                return
            end if
        end if
        details = CreateObject("roSGNode", "DirectTitleScreen")
        details.observeField("playRequest", "onPlayRequest")
        details.observeField("closeRequest", "onCloseRequest")
        pushScreen(details)
        details.selection = pick
    catch e
        reportCrash("MainScene.onDirectTitleSelected", e)
    end try
end sub

sub onMenuSelected_x(event as object)
    openMenuScreen(event.getData())
end sub

sub openRokuVodCatalogue(searchFirst as boolean, section = "" as string)
    s = CreateObject("roSGNode", "IptvScreen")
    s.catalogOnly = true
    s.startKind = section
    s.startSearch = searchFirst
    s.observeField("playRequest", "onPlayRequest")
    s.observeField("directTitleSelected", "onDirectTitleSelected")
    pushScreen(s)
    s.start = true
end sub

sub openMenuScreen(name as dynamic)
    if name = invalid then return
    if rokuDirectOnly()
        if name = "search" or name = "vod" or name = "films" or name = "series" or name = "library" or name = "explore"
            kind = ""
            if name = "films" then kind = "movie"
            if name = "series" then kind = "series"
            openRokuVodCatalogue(name = "search", kind)
            return
        end if
        if name = "torbox" then return
    end if
    if name = "explore"
        s = CreateObject("roSGNode", "ExploreScreen")
        s.observeField("itemSelected", "onItemSelected")
        tagNav(s, { k: "menu", n: "explore" })
        pushScreen(s)
    else if name = "search"
        s = CreateObject("roSGNode", "SearchScreen")
        s.observeField("itemSelected", "onItemSelected")
        s.observeField("closeRequest", "onCloseRequest")
        tagNav(s, { k: "menu", n: "search" })
        pushScreen(s)
        s.start = true
    else if name = "library"
        s = CreateObject("roSGNode", "LibraryScreen")
        s.observeField("itemSelected", "onItemSelected")
        tagNav(s, { k: "menu", n: "library" })
        pushScreen(s)
    else if name = "iptv"
        s = CreateObject("roSGNode", "IptvScreen")
        s.observeField("playRequest", "onPlayRequest")
        tagNav(s, { k: "menu", n: "iptv" })
        pushScreen(s)
        s.start = true
    else if name = "torbox"
        s = CreateObject("roSGNode", "TorboxScreen")
        s.observeField("playRequest", "onPlayRequest")
        tagNav(s, { k: "menu", n: "torbox" })
        pushScreen(s)
        s.start = true
    else if name = "settings"
        ' no perfil infantil, as Definições pedem o PIN parental (se existir)
        if isKidProfile() and parentalPin() <> ""
            dlg = CreateObject("roSGNode", "StandardPinPadDialog")
            dlg.title = "Definições"
            dlg.message = ["PIN parental"]
            dlg.buttons = ["OK", "Cancelar"]
            dlg.observeFieldScoped("buttonSelected", "onSettingsPin")
            m.setPinDlg = dlg
            m.top.dialog = dlg
            return
        end if
        openSettings()
    end if
end sub

sub openSettings()
    s = CreateObject("roSGNode", "SettingsScreen")
    s.observeField("changed", "onSettingsChanged")
    s.observeField("action", "onSettingsAction")
    pushScreen(s)
end sub

sub onSettingsPin()
    try
        dlg = m.setPinDlg
        ok = dlg.buttonSelected = 0 and strOr(dlg.pin) = parentalPin()
        bad = dlg.buttonSelected = 0 and not ok
        dlg.close = true
        if ok then openSettings()
        if bad then showInfo("Definições", "PIN errado.")
    catch e
        reportCrash("MainScene.onSettingsPin", e)
    end try
end sub
sub onMenuSelected(event as object)
    try
        onMenuSelected_x(event)
    catch e
        reportCrash("MainScene.onMenuSelected", e)
    end try
end sub

sub onSettingsChanged_x()
    m.settingsChanged = true
    m.global.manifests = {}
end sub
sub onSettingsChanged()
    try
        onSettingsChanged_x()
    catch e
        reportCrash("MainScene.onSettingsChanged", e)
    end try
end sub

sub onSettingsAction_x(event as object)
    action = event.getData()
    if action = "link"
        s = CreateObject("roSGNode", "StremioLinkScreen")
        s.observeField("linked", "onLinked")
        pushScreen(s)
    else if action = "phone"
        s = CreateObject("roSGNode", "PhoneConfigScreen")
        s.observeField("changed", "onSettingsChanged")
        pushScreen(s)
    else if action = "diag"
        pushScreen(CreateObject("roSGNode", "DiagnosticsScreen"))
    else if action = "trakt"
        s = CreateObject("roSGNode", "TraktLinkScreen")
        s.observeField("linked", "onTraktLinked")
        pushScreen(s)
    else if action = "checkUpdate"
        checkUpdate(true)
    else if action = "profile"
        m.settingsChanged = true
    else if action = "sync" or action = "logout"
        m.global.manifests = {}
        m.settingsChanged = false
        startSync()
        m.home.reloadRequest = true
    end if
end sub
sub onSettingsAction(event as object)
    try
        onSettingsAction_x(event)
    catch e
        reportCrash("MainScene.onSettingsAction", e)
    end try
end sub

sub onLinked_x(event as object)
    node = event.getRoSGNode()
    if m.stack.Count() > 1 and node.isSameNode(m.stack.Peek()) then popScreen()
    m.global.manifests = {}
    startSync()
    m.home.reloadRequest = true
end sub
sub onLinked(event as object)
    try
        onLinked_x(event)
    catch e
        reportCrash("MainScene.onLinked", e)
    end try
end sub

' ---------- Leitor (ecrã inteiro / mini) ----------

sub onPlayRequest_x(event as object)
    startMedia(event.getData())
end sub

sub startMedia(req as dynamic)
    if req = invalid or req.url = invalid then return
    if m.player = invalid
        m.player = CreateObject("roSGNode", "PlayerScreen")
        m.player.observeField("finished", "onPlayerFinished")
        m.player.observeField("pushJson", "onPushJson")
        m.player.observeField("scrobble", "onScrobble")
        m.player.observeField("openTitle", "onPlayerOpenTitle")
        m.player.observeField("mode", "onPlayerMode")
        m.overlay.appendChild(m.player)
    end if
    m.player.mode = "full"
    m.player.media = req
    showPlayerFull()
    saveNav()
end sub
sub onPlayRequest(event as object)
    try
        onPlayRequest_x(event)
    catch e
        reportCrash("MainScene.onPlayRequest", e)
    end try
end sub

sub showPlayerFull()
    m.screens.visible = false
    m.player.setFocus(true)
end sub

sub onPlayerMode_x()
    if m.player = invalid then return
    if m.player.mode = "full"
        showPlayerFull()
    else
        m.screens.visible = true
        focusTopScreen()
    end if
end sub
sub onPlayerMode()
    try
        onPlayerMode_x()
    catch e
        reportCrash("MainScene.onPlayerMode", e)
    end try
end sub

sub focusTopScreen()
    top = m.stack.Peek()
    top.setFocus(true)
    if top.isSameNode(m.home) then m.home.refreshLocal = true
    if top.hasField("refresh") then top.refresh = true
end sub

sub onPlayerFinished_x()
    closePlayer()
    ' «A seguir»: abre o título escolhido e começa a reproduzir
    if m.pendingOpen <> invalid
        a = m.pendingOpen
        m.pendingOpen = invalid
        m.top.launchArgs = a
    end if
end sub

sub onPlayerOpenTitle(event as object)
    m.pendingOpen = event.getData()
end sub
sub onPlayerFinished()
    try
        onPlayerFinished_x()
    catch e
        reportCrash("MainScene.onPlayerFinished", e)
    end try
end sub

sub closePlayer()
    if m.player = invalid then return
    p = m.player
    m.player = invalid
    p.closing = true
    m.overlay.removeChild(p)
    m.screens.visible = true
    focusTopScreen()
    saveNav()
    cloudSync()
end sub

function miniActive() as boolean
    return m.player <> invalid and m.player.mode = "mini"
end function

sub onCloseRequest_x(event as object)
    node = event.getRoSGNode()
    if m.stack.Count() > 1 and node.isSameNode(m.stack.Peek()) then popScreen()
end sub
sub onCloseRequest(event as object)
    try
        onCloseRequest_x(event)
    catch e
        reportCrash("MainScene.onCloseRequest", e)
    end try
end sub

function onKeyEvent_x(key as string, press as boolean) as boolean
    if not press then return false
    if m.intro <> invalid
        m.intro.callFunc("dismiss")
        if key = "back" then return true
    end if
    ' teclas do mini-leitor (quando o ecrã atual não as usa)
    if miniActive()
        if key = "replay"
            m.player.mode = "full"
            return true
        else if key = "play"
            m.player.command = "toggle"
            return true
        end if
    end if
    if key = "back"
        if m.top.dialog <> invalid
            m.top.dialog.close = true
            return true
        end if
        if boolOr(m.exitAfterNav) then return true
        if m.stack.Count() > 1
            popScreen()
        else if miniActive()
            closePlayer()
        else
            confirmExit()
        end if
        return true
    end if
    return false
end function
function onKeyEvent(key as string, press as boolean) as boolean
    handled = false
    try
        handled = onKeyEvent_x(key, press)
    catch e
        reportCrash("MainScene.onKeyEvent", e)
        if press and key = "back" then handled = true
    end try
    return handled
end function

sub confirmExit()
    if m.top.dialog <> invalid or boolOr(m.exitAfterNav) then return
    dlg = CreateObject("roSGNode", "StandardMessageDialog")
    dlg.title = "Sair da Hortêncioflix?"
    dlg.buttons = ["Sair", "Cancelar"]
    dlg.observeFieldScoped("buttonSelected", "onExitDialog")
    m.top.dialog = dlg
end sub

sub onExitDialog_x()
    dlg = m.top.dialog
    if dlg = invalid then return
    idx = dlg.buttonSelected
    dlg.close = true
    if idx = 0
        ' saída pedida: da próxima vez começa no Início
        m.exitAfterNav = true
        clearNav()
        if m.navTask = invalid then m.top.exitApp = true
    end if
end sub
sub onExitDialog()
    try
        onExitDialog_x()
    catch e
        reportCrash("MainScene.onExitDialog", e)
    end try
end sub

' ---------- Ator / realizador ----------

sub onPersonSelected_x(event as object)
    name = event.getData()
    if name = invalid or name = "" then return
    s = CreateObject("roSGNode", "SearchScreen")
    s.observeField("itemSelected", "onItemSelected")
    s.observeField("closeRequest", "onCloseRequest")
    tagNav(s, { k: "person", n: name })
    pushScreen(s)
    s.query = name
    s.start = true
end sub
sub onPersonSelected(event as object)
    try
        onPersonSelected_x(event)
    catch e
        reportCrash("MainScene.onPersonSelected", e)
    end try
end sub

' ---------- Trakt ----------

sub onTraktLinked_x(event as object)
    node = event.getRoSGNode()
    if m.stack.Count() > 1 and node.isSameNode(m.stack.Peek()) then popScreen()
    m.settingsChanged = true
end sub
sub onTraktLinked(event as object)
    try
        onTraktLinked_x(event)
    catch e
        reportCrash("MainScene.onTraktLinked", e)
    end try
end sub

sub refreshTraktToken()
    if cfgRead("traktRefresh", "") = "" then return
    expires = Int(Val(cfgRead("traktExpires", "0")))
    if expires > 0 and expires - nowEpoch() > 2 * 86400 then return
    t = CreateObject("roSGNode", "TraktTask")
    t.request = { kind: "refresh", clientId: cfgRead("traktId", ""), clientSecret: cfgRead("traktSecret", ""), refresh: cfgRead("traktRefresh", "") }
    t.observeField("result", "onTraktRefreshed")
    t.control = "run"
    m.traktRefreshTask = t
end sub

sub onTraktRefreshed_x(event as object)
    res = event.getData()
    if res.ok
        cfgWrite("traktToken", res.token)
        cfgWrite("traktRefresh", res.refresh)
        cfgWrite("traktExpires", strOr(res.expires))
    else
        logEvent("Trakt: " + strOr(res.error))
    end if
end sub
sub onTraktRefreshed(event as object)
    try
        onTraktRefreshed_x(event)
    catch e
        reportCrash("MainScene.onTraktRefreshed", e)
    end try
end sub

sub onScrobble_x(event as object)
    d = event.getData()
    token = cfgRead("traktToken", "")
    if d = invalid or token = "" then return
    t = CreateObject("roSGNode", "TraktTask")
    t.request = { kind: "scrobble", clientId: cfgRead("traktId", ""), token: token, videoId: d.videoId, type: d.type, progress: d.progress, action: "stop" }
    t.observeField("result", "onPushDone")
    m.pushTasks.Push(t)
    t.control = "run"
end sub
sub onScrobble(event as object)
    try
        onScrobble_x(event)
    catch e
        reportCrash("MainScene.onScrobble", e)
    end try
end sub

' ---------- Atualizações ----------

function versionNewer(remote as string, mine as string) as boolean
    a = remote.Split(".")
    b = mine.Split(".")
    n = a.Count()
    if b.Count() > n then n = b.Count()
    for i = 0 to n - 1
        x = 0
        y = 0
        if i < a.Count() then x = Int(Val(a[i]))
        if i < b.Count() then y = Int(Val(b[i]))
        if x > y then return true
        if x < y then return false
    end for
    return false
end function

sub checkUpdate(manual as boolean)
    m.updateManual = manual
    m.updateTask = startAddonTask({ kind: "json", url: cfgRead("updateUrl", "") }, "onUpdateInfo")
end sub

sub onUpdateInfo_x(event as object)
    res = event.getData()
    d = res.data
    if d = invalid or strOr(d.version) = ""
        if m.updateManual then showInfo("Atualizações", "Não foi possível ler o endereço de atualizações.")
        return
    end if
    if versionNewer(strOr(d.version), appVersion())
        showInfo("Nova versão disponível: " + strOr(d.version), strOr(d.notes) + Chr(10) + Chr(10) + "Instala-a pelo navegador, no endereço da Roku (modo de programador), com «Replace».")
    else if m.updateManual
        showInfo("Atualizações", "Já tens a versão mais recente (" + appVersion() + ").")
    end if
end sub
sub onUpdateInfo(event as object)
    try
        onUpdateInfo_x(event)
    catch e
        reportCrash("MainScene.onUpdateInfo", e)
    end try
end sub

sub showInfo(title as string, text as string)
    dlg = CreateObject("roSGNode", "StandardMessageDialog")
    dlg.title = title
    dlg.message = [text]
    dlg.buttons = ["OK"]
    dlg.observeFieldScoped("buttonSelected", "onDialogClose")
    m.top.dialog = dlg
end sub

' Mostra o erro apanhado (para me enviares uma foto)
sub onCrash()
    msg = m.global.crash
    if msg = invalid or msg = "" then return
    if m.intro <> invalid then m.intro.callFunc("dismiss")
    if m.crashShown = true then return
    m.crashShown = true
    dlg = CreateObject("roSGNode", "StandardMessageDialog")
    dlg.title = "Ocorreu um erro"
    dlg.message = [msg, "A app continua a funcionar. Tira uma foto deste aviso e envia-ma para eu corrigir."]
    dlg.buttons = ["OK"]
    dlg.observeFieldScoped("buttonSelected", "onDialogClose")
    m.top.dialog = dlg
end sub

' Se o foco se perder (nenhum elemento focado), as teclas deixam de funcionar: recupera-o
sub onFocusGuard()
    try
        lost = not m.top.isInFocusChain() and m.top.dialog = invalid
        if lost
            if m.player <> invalid and m.player.mode = "full"
                m.player.setFocus(true)
            else if m.stack.Count() > 0
                m.stack.Peek().setFocus(true)
            end if
        end if
    catch e
        reportCrash("MainScene.onFocusGuard", e)
    end try
end sub

sub onGuardNotice()
    try
        if m.top.dialog <> invalid then return
        dlg = CreateObject("roSGNode", "StandardMessageDialog")
        dlg.title = "A app fechou da última vez"
        dlg.message = ["A Roku não conseguiu tocar a última fonte e fechou a app (acontece com alguns ficheiros MKV, áudio DTS ou HEVC especial).", "Essa fonte passa a ficar no fim da lista e não volta a ser escolhida automaticamente."]
        dlg.buttons = ["OK"]
        dlg.observeFieldScoped("buttonSelected", "onDialogClose")
        m.top.dialog = dlg
    catch e
        reportCrash("MainScene.onGuardNotice", e)
    end try
end sub

' Estado da conta TorBox: avisa (no máximo uma vez por dia) se a chave falhar ou o plano não servir
sub onTbMe(event as object)
    try
        res = event.getData()
        d = res.data
        if d = invalid then return
        msg = ""
        data = d.data
        if d.success = false or data = invalid
            detail = LCase(strOr(d.detail) + " " + strOr(d.error))
            if Instr(1, detail, "auth") > 0 or Instr(1, detail, "token") > 0 then msg = "A chave do TorBox foi recusada. Volta a introduzi-la em Definições."
        else
            plan = Int(numOr(data.plan, -1))
            expires = 0
            exp = strOr(data.premium_expires_at)
            if exp <> ""
                dt = CreateObject("roDateTime")
                dt.FromISO8601String(Left(exp, 19))
                expires = dt.AsSeconds()
            end if
            now = CreateObject("roDateTime").AsSeconds()
            if plan = 0
                msg = "A tua conta TorBox está no plano gratuito: muitas fontes não tocam ou ficam por descarregar."
            else if expires > 0 and expires < now
                msg = "A tua subscrição TorBox terminou. Renova em torbox.app para as fontes voltarem a funcionar."
            else if expires > 0 and expires - now < 5 * 86400
                msg = "A tua subscrição TorBox termina em " + Int((expires - now) / 86400).ToStr() + " dia(s)."
            end if
        end if
        if msg = "" then return
        day = Int(CreateObject("roDateTime").AsSeconds() / 86400).ToStr()
        if cfgRead("tbWarnDay", "") = day then return
        cfgWrite("tbWarnDay", day)
        showInfo("Conta TorBox", msg)
    catch e
        reportCrash("MainScene.onTbMe", e)
    end try
end sub

' Servidor de sincronização com a app Android (porta 8889, só com o código de 4 dígitos)
sub startSyncServer()
    try
        if cfgRead("syncCode", "") = "" then cfgWrite("syncCode", (1000 + Rnd(8999)).ToStr())
        m.syncServer = CreateObject("roSGNode", "ServerTask")
        m.syncServer.port = 8889
        m.syncServer.syncOnly = true
        m.syncServer.observeField("changed", "onSyncChanged")
        m.syncServer.control = "run"
    catch e
        reportCrash("MainScene.startSyncServer", e)
    end try
end sub

sub onSyncChanged()
    try
        if m.home <> invalid then m.home.refreshLocal = true
        logEvent("Sincronizado com a app Android")
    catch e
        reportCrash("MainScene.onSyncChanged", e)
    end try
end sub

sub onTbTimer()
    try
        cloudSync()
        w = cfgJsonArray("tbWatch")
        if w.Count() = 0 or cfgRead("torboxKey", "") = "" then return
        hashes = []
        for each x in w
            hashes.Push(strOr(x.h))
        end for
        m.tbCheckTask = startAddonTask({ kind: "tbcheck", key: cfgRead("torboxKey", ""), hashes: hashes }, "onTbChecked")
    catch e
        reportCrash("MainScene.onTbTimer", e)
    end try
end sub

sub onTbChecked(event as object)
    try
        res = event.getData()
        if not res.ok then return
        ready = {}
        for each h in res.ready
            ready[h] = true
        end for
        keep = []
        names = []
        now = CreateObject("roDateTime").AsSeconds()
        for each x in cfgJsonArray("tbWatch")
            if ready.DoesExist(strOr(x.h))
                names.Push(strOr(x.t))
            else if now - Int(numOr(x.a, now)) < 2 * 86400
                keep.Push(x)
            end if
        end for
        cfgWrite("tbWatch", FormatJson(keep))
        if names.Count() > 0
            logEvent("TorBox pronto: " + names.Join(", "))
            if m.player = invalid then showInfo("Pronto para ver", names.Join(", ") + Chr(10) + Chr(10) + "O TorBox já descarregou. Abre o título e carrega em «Ver».")
        end if
    catch e
        reportCrash("MainScene.onTbChecked", e)
    end try
end sub

' ---------- «Enviar para a TV»: abrir um título vindo do telemóvel (ECP launch/input) ----------
' contentId = id do título (ex.: tt1234567) ou do episódio (tt1234567:1:2); mediaType = movie | series | episode
sub onLaunchArgs_x()
    a = m.top.launchArgs
    if a = invalid then return
    cid = strOr(a.contentId)
    if cid = "" then return
    if m.intro <> invalid then m.intro.callFunc("dismiss")
    mt = LCase(strOr(a.mediaType))
    parts = cid.Split(":")
    metaId = parts[0]
    t = "movie"
    if mt = "series" or mt = "episode" or mt = "season" or parts.Count() >= 3 then t = "series"
    item = { id: metaId, type: t, name: strOr(a.title), poster: strOr(a.poster), autoPlay: true }
    if parts.Count() >= 3 then item.autoVideo = cid
    ' se já estiver a tocar alguma coisa, fecha primeiro
    if m.player <> invalid and m.player.visible then m.player.command = "close"
    details = CreateObject("roSGNode", "DetailsScreen")
    details.observeField("playRequest", "onPlayRequest")
    details.observeField("pushJson", "onPushJson")
    details.observeField("itemSelected", "onItemSelected")
    details.observeField("personSelected", "onPersonSelected")
    tagNav(details, { k: "details", item: navItem(item) })
    pushScreen(details)
    details.item = item
end sub
sub onLaunchArgs()
    try
        onLaunchArgs_x()
    catch e
        reportCrash("MainScene.onLaunchArgs", e)
    end try
end sub

sub onWelcomeDone()
    try
        popScreen()
        if m.home <> invalid then m.home.refreshLocal = true
    catch e
        reportCrash("MainScene.onWelcomeDone", e)
    end try
end sub

sub onRemTimer()
    try
        ' de 30 em 30 s, com um vídeo aberto: guarda o ponto (se a TV desligar, a app volta aqui)
        if m.player <> invalid
            m.player.command = "save"
            md = m.player.media
            if md <> invalid and strOr(md.kind) <> "archive" and strOr(md.videoId) + strOr(md.url) <> strOr(m.navSig) then saveNav()
        end if
        due = dueReminders()
        if due.Count() = 0 or m.top.dialog <> invalid then return
        r = due[0]
        m.remDue = r
        dlg = CreateObject("roSGNode", "StandardMessageDialog")
        dlg.title = "A começar: " + strOr(r.t)
        dlg.message = ["Em " + strOr(r.c) + "."]
        dlg.buttons = ["Ver agora", "Ignorar"]
        dlg.observeFieldScoped("buttonSelected", "onRemDialog")
        m.top.dialog = dlg
    catch e
        reportCrash("MainScene.onRemTimer", e)
    end try
end sub

sub onRemDialog()
    try
        dlg = m.top.dialog
        idx = -1
        if dlg <> invalid
            idx = dlg.buttonSelected
            dlg.close = true
        end if
        r = m.remDue
        if idx = 0 and r <> invalid
            startMedia({ url: strOr(r.u), title: strOr(r.c), format: guessStreamFormat(strOr(r.u), ""), headers: [], kind: "live", channels: [{ name: strOr(r.c), url: strOr(r.u), e: "Agora: " + strOr(r.t) }], chIndex: 0, epgNow: "Agora: " + strOr(r.t) })
        end if
    catch e
        reportCrash("MainScene.onRemDialog", e)
    end try
end sub

' ---------- Modo ambiente (dentro da app, aceita o comando) ----------

sub onAmbTimer()
    try
        mins = Int(Val(cfgRead("ambientMin", "5")))
        if mins <= 0 or m.ambient <> invalid then return
        if m.player <> invalid then return
        if m.top.dialog <> invalid then return
        idle = CreateObject("roDeviceInfo").TimeSinceLastKeypress()
        if idle < mins * 60 then return
        a = CreateObject("roSGNode", "AmbientView")
        a.interactive = true
        a.observeField("chosen", "onAmbChosen")
        a.observeField("dismiss", "onAmbDismiss")
        m.ambient = a
        m.top.appendChild(a)
        a.setFocus(true)
    catch e
        reportCrash("MainScene.onAmbTimer", e)
    end try
end sub

sub closeAmbient()
    if m.ambient = invalid then return
    m.top.removeChild(m.ambient)
    m.ambient = invalid
    focusTopScreen()
end sub

sub onAmbDismiss()
    try
        closeAmbient()
    catch e
        reportCrash("MainScene.onAmbDismiss", e)
    end try
end sub

sub onAmbChosen(event as object)
    try
        it = event.getData()
        closeAmbient()
        if it = invalid or strOr(it.id) = "" then return
        mt = strOr(it.type)
        if mt = "" then mt = "movie"
        m.top.launchArgs = { contentId: strOr(it.id), mediaType: mt, title: strOr(it.name) }
    catch e
        reportCrash("MainScene.onAmbChosen", e)
    end try
end sub

' ---------- Voltar onde estavas ----------
' Retoma Instantânea (Roku OS mantém a app em memória): customSuspend/customResume.
' Se a Roku fechar a app (pouca memória, TV desligada), o estado guardado em cachefs reabre os mesmos
' ecrãs e o vídeo no mesmo ponto (até 6 h depois).

function navPath() as string
    return "cachefs:/nav_state.json"
end function

sub tagNav(node as object, desc as object)
    if not node.hasField("navState") then node.addField("navState", "assocarray", false)
    node.navState = desc
end sub

function navItem(item as dynamic) as object
    if item = invalid then return {}
    return { id: strOr(item.id), type: strOr(item.type), name: strOr(item.name), poster: strOr(item.poster) }
end function

sub saveNav()
    if boolOr(m.restoring) or not boolOr(m.navReady) or boolOr(m.exitAfterNav) then return
    if cfgRead("restoreState", "1") <> "1" or isKidProfile()
        clearNav()
        return
    end if
    st = { version: 2, t: nowEpoch(), stack: [] }
    for each n in m.stack
        if n.hasField("navState")
            d = n.navState
            if type(d) = "roAssociativeArray"
                if d.k = "details" and type(d.item) = "roAssociativeArray"
                    id = strOr(d.item.id)
                    mt = strOr(d.item.type)
                    if navSafeId(id) and (mt = "movie" or mt = "series")
                        st.stack.Push({ k: "details", item: { id: id, type: mt } })
                    end if
                else if d.k = "menu" and navSafeMenu(strOr(d.n))
                    st.stack.Push({ k: "menu", n: strOr(d.n) })
                end if
            end if
        end if
        if st.stack.Count() >= 12 then exit for
    end for
    m.navSig = ""
    if m.player <> invalid
        md = m.player.media
        if type(md) = "roAssociativeArray"
            m.navSig = strOr(md.videoId) + strOr(md.url)
            id = strOr(md.metaId)
            mt = strOr(md.metaType)
            if navSafeId(id) and (mt = "movie" or mt = "series") and strOr(md.kind) <> "archive" and strOr(md.kind) <> "live"
                duplicate = false
                if st.stack.Count() > 0
                    last = st.stack.Peek()
                    if last.k = "details" and type(last.item) = "roAssociativeArray" then duplicate = last.item.id = id
                end if
                if not duplicate and st.stack.Count() < 12 then st.stack.Push({ k: "details", item: { id: id, type: mt } })
            end if
        end if
    end if
    if st.stack.Count() = 0
        clearNav()
        return
    end if
    js = FormatJson(st)
    if js <> "" and Len(js) <= 65536 then queueNav({ op: "write", text: js })
end sub

function navSafeId(id as string) as boolean
    if Len(id) < 3 or Len(id) > 22 or Left(id, 2) <> "tt" then return false
    for i = 3 to Len(id)
        c = Mid(id, i, 1)
        if Instr(1, "0123456789", c) = 0 then return false
    end for
    return true
end function

function navSafeMenu(name as string) as boolean
    return name = "explore" or name = "library" or name = "iptv" or name = "torbox" or name = "search"
end function

sub clearNav()
    queueNav({ op: "clear" })
end sub

sub queueNav(request as object)
    ' Só uma operação de cache em curso. A última gravação/limpeza prevalece.
    if m.navTask <> invalid
        m.navPending = request
        return
    end if
    task = CreateObject("roSGNode", "NavStateTask")
    if task = invalid then return
    m.navTask = task
    m.navOperation = request.op
    task.request = request
    task.observeField("result", "onNavTaskDone")
    task.control = "run"
end sub

sub onNavTaskDone(event as object)
    task = event.getRoSGNode()
    if m.navTask = invalid or not task.isSameNode(m.navTask) then return
    result = event.getData()
    operation = m.navOperation
    pending = m.navPending
    m.navPending = invalid
    task.unobserveField("result")
    m.navTask = invalid
    if operation = "read" and pending = invalid and not boolOr(m.exitAfterNav)
        ' Não substituir uma navegação que o utilizador já iniciou.
        if m.stack.Count() = 1 and m.player = invalid and m.top.dialog = invalid
            if result <> invalid and result.ok = true and result.state <> invalid
                try
                    m.restored = restoreNav(result.state)
                catch e
                    m.restoring = false
                    reportCrash("MainScene.restoreNav", e)
                end try
                if boolOr(m.restored)
                    if m.intro <> invalid then m.intro.callFunc("dismiss")
                    saveNav()
                else
                    clearNav()
                end if
            end if
        end if
    end if
    if pending <> invalid then queueNav(pending)
    if boolOr(m.exitAfterNav) and m.navTask = invalid then m.top.exitApp = true
end sub

function restoreNav(st as dynamic) as boolean
    if cfgRead("restoreState", "1") <> "1" or isKidProfile() or rokuDirectOnly() then return false
    if type(st) <> "roAssociativeArray" then return false
    if st.version <> 2 then return false
    age = nowEpoch() - Int(numOr(st.t, 0))
    if age < 0 or age > 6 * 3600 then return false
    if type(st.stack) <> "roArray" then return false
    m.restoring = true
    got = false
    depth = 0
    for each d in st.stack
        if depth >= 12 then exit for
        depth = depth + 1
        if type(d) = "roAssociativeArray"
            if d.k = "details" and type(d.item) = "roAssociativeArray"
                id = strOr(d.item.id)
                mt = strOr(d.item.type)
                if navSafeId(id) and (mt = "movie" or mt = "series")
                    it = { id: id, type: mt, name: "", poster: "" }
                    details = CreateObject("roSGNode", "DetailsScreen")
                    details.observeField("playRequest", "onPlayRequest")
                    details.observeField("pushJson", "onPushJson")
                    details.observeField("itemSelected", "onItemSelected")
                    details.observeField("personSelected", "onPersonSelected")
                    tagNav(details, { k: "details", item: it })
                    pushScreen(details)
                    details.item = it
                    got = true
                end if
            else if d.k = "menu" and navSafeMenu(strOr(d.n))
                openMenuScreen(strOr(d.n))
                got = true
            end if
        end if
    end for
    m.restoring = false
    return got
end function

function customSuspend(arg as dynamic)
    try
        if m.player <> invalid then m.player.command = "suspend"
        saveNav()
    catch e
        reportCrash("MainScene.customSuspend", e)
    end try
end function

function customResume(arg as dynamic)
    try
        if m.player <> invalid then m.player.command = "resume"
        if arg <> invalid and arg.launchParams <> invalid
            lp = arg.launchParams
            if lp.contentId <> invalid then m.top.launchArgs = { contentId: lp.contentId, mediaType: lp.mediaType }
        end if
        m.top.signalBeacon("AppResumeComplete")
    catch e
        reportCrash("MainScene.customResume", e)
    end try
end function

sub onSpeedTest(event as object)
    try
        r = event.getData()
        if r <> invalid and r.ok = true and r.kbps <> invalid
            netRecord(Int(r.kbps), 0.5)
            logEvent("Velocidade medida: " + netMbpsText())
        end if
    catch e
        reportCrash("MainScene.onSpeedTest", e)
    end try
end sub

' ---------- Sincronização na nuvem ----------
' «Continuar a ver», vistos e acabados iguais na Roku e no telemóvel, em qualquer rede (pelo servidor de Fontes
' curadas). O código secreto chega do telemóvel na sincronização local (uma vez). Só no perfil principal.
sub cloudSync()
    cur = cfgRead("curatorUrl", "")
    id = cfgRead("cloudSyncId", "")
    if Left(LCase(cur), 8) <> "https://" or Len(id) < 20 or currentProfileId() <> "main" or isKidProfile() then return
    if m.cloudTask <> invalid then return
    if Right(cur, 1) = "/" then cur = Left(cur, Len(cur) - 1)
    body = FormatJson({ device: "roku", progress: getProgress(), watchedRoku: cfgJsonArray(pkey("watched")), done: cfgJsonArray(pkey("doneRecent")) })
    m.cloudSnapshot = cloudLocalState()
    m.cloudTask = startAddonTask({ kind: "cloudsync", url: cur + "/sync?d=roku", body: body, token: id }, "onCloudSync")
end sub

function cloudLocalState() as string
    return FormatJson([currentProfileId(), cfgRead("curatorUrl", ""), cfgRead("cloudSyncId", ""), cfgRead("progress", ""), cfgRead("watched", ""), cfgRead("doneRecent", "")])
end function

sub onCloudSync(event as object)
    try
        node = event.getRoSGNode()
        if m.cloudTask = invalid then return
        if not node.isSameNode(m.cloudTask) then return
        node.unobserveField("result")
        m.cloudTask = invalid
        if currentProfileId() <> "main" or isKidProfile() or strOr(m.cloudSnapshot) <> cloudLocalState() then return
        r = event.getData()
        if r = invalid or r.ok <> true then return
        if r.progress <> invalid and type(r.progress) = "roArray"
            out = []
            for each x in r.progress
                if out.Count() < 12 then out.Push(x)
            end for
            cfgWrite(pkey("progress"), FormatJson(out))
        end if
        if r.watchedRoku <> invalid and type(r.watchedRoku) = "roArray"
            w = []
            for each x in r.watchedRoku
                if w.Count() < 25 then w.Push(x)
            end for
            cfgWrite(pkey("watched"), FormatJson(w))
        end if
        logEvent("Sincronizado na nuvem")
        if m.home <> invalid and m.player = invalid then m.home.refreshLocal = true
    catch e
        reportCrash("MainScene.onCloudSync", e)
    end try
end sub
