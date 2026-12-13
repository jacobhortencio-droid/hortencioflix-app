sub init()
    try
        m.top.findNode("logo").color = accentColor()
        m.s1 = m.top.findNode("s1")
        m.s2 = m.top.findNode("s2")
        m.s3 = m.top.findNode("s3")
        m.tb = m.top.findNode("tb")
        m.list = m.top.findNode("list")
        m.list.observeField("itemSelected", "onPick")
        m.tbText = ""
        render()
        m.top.observeField("focusedChild", "onFocus")
    catch e
        reportCrash("WelcomeScreen.init", e)
    end try
end sub

sub onFocus()
    if m.top.hasFocus() then m.list.setFocus(true)
end sub

function mark(ok as boolean) as string
    if ok then return "✓  "
    return "○  "
end function

sub render()
    try
        hasTb = cfgRead("torboxKey", "") <> ""
        hasSrc = stremioLinked() or getUserAddons().Count() > 1
        hasTv = getIptvLists().Count() > 0
        m.s1.text = mark(hasTb) + "1.  Serviço debrid (TorBox) — é o que torna os filmes e séries rápidos e em alta qualidade"
        m.s2.text = mark(hasSrc) + "2.  Conta Stremio ou add-ons — os catálogos e as fontes"
        m.s3.text = mark(hasTv) + "3.  TV ao vivo — as tuas listas IPTV (opcional)"
        m.s1.color = pickColor(hasTb)
        m.s2.color = pickColor(hasSrc)
        m.s3.color = pickColor(hasTv)
        c = CreateObject("roSGNode", "ContentNode")
        for each t in ["Configurar pelo telemóvel (código QR) — o mais fácil", "Ligar a conta Stremio", "Verificar a conta TorBox", "Começar a ver"]
            n = c.createChild("ContentNode")
            n.title = t
        end for
        m.list.content = c
        if hasTb and m.tbText = "" then checkTorbox()
    catch e
        reportCrash("WelcomeScreen.render", e)
    end try
end sub

function pickColor(ok as boolean) as string
    if ok then return "0xFFFFFFFF"
    return "0x9A9DA6FF"
end function

sub checkTorbox()
    key = cfgRead("torboxKey", "")
    if key = ""
        m.tb.text = "Ainda não há chave TorBox. Usa «Configurar pelo telemóvel» para a colar."
        return
    end if
    m.tb.text = "A verificar a conta TorBox…"
    m.tbTask = startAddonTask({ kind: "tbme", key: key }, "onTb")
end sub

sub onTb(event as object)
    try
        res = event.getData()
        d = res.data
        if d = invalid or d.success = false or d.data = invalid
            m.tbText = "A chave TorBox não foi aceite. Confirma-a em torbox.app › Definições."
        else
            plan = Int(numOr(d.data.plan, -1))
            exp = strOr(d.data.premium_expires_at)
            if plan = 0
                m.tbText = "Conta TorBox no plano gratuito: muitas fontes não vão tocar."
            else
                m.tbText = "✓  Conta TorBox ativa"
                if Len(exp) >= 10 then m.tbText = m.tbText + " até " + Mid(exp, 9, 2) + "/" + Mid(exp, 6, 2) + "/" + Left(exp, 4)
            end if
        end if
        m.tb.text = m.tbText
    catch e
        reportCrash("WelcomeScreen.onTb", e)
    end try
end sub

sub onPick()
    i = m.list.itemSelected
    if i = 0
        m.top.action = "phone"
    else if i = 1
        m.top.action = "link"
    else if i = 2
        m.tbText = ""
        checkTorbox()
    else
        cfgWrite("onboarded", "1")
        m.top.done = true
    end if
end sub

function onKeyEvent(key as string, press as boolean) as boolean
    if press and key = "back"
        cfgWrite("onboarded", "1")
        m.top.done = true
        return true
    end if
    return false
end function
