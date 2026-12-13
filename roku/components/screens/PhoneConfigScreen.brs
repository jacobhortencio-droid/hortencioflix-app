sub init_x()
    m.top.findNode("header").color = accentColor()
    m.url = m.top.findNode("url")
    m.status = m.top.findNode("status")
    codeLabel = m.top.findNode("webCode")
    ip = ""
    addrs = CreateObject("roDeviceInfo").GetIPAddrs()
    for each k in addrs
        address = addrs[k]
        if ip = "" and address <> invalid and Instr(1, address, ".") > 0 and Instr(1, address, ":") = 0 and Left(address, 4) <> "127." then ip = address
    end for
    if ip = ""
        m.status.text = "A Roku não tem endereço de rede — verifica a ligação Wi-Fi/cabo."
        return
    end if
    link = "http://" + ip + ":8888"
    m.url.text = link
    code = (100000 + Rnd(899999)).ToStr()
    codeLabel.text = code
    m.server = CreateObject("roSGNode", "ServerTask")
    m.server.webCode = code
    m.server.observeField("status", "onServerStatus")
    m.server.observeField("changed", "onChanged")
    m.server.control = "run"
    m.log = []
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("PhoneConfigScreen.init", e)
    end try
end sub

sub onServerStatus_x()
    if m.server.status = "running"
        m.status.text = "À espera do telemóvel na rede local."
    else if m.server.status = "error"
        m.status.text = "Não foi possível abrir o servidor na porta 8888."
    end if
end sub
sub onServerStatus()
    try
        onServerStatus_x()
    catch e
        reportCrash("PhoneConfigScreen.onServerStatus", e)
    end try
end sub

sub onChanged_x()
    what = m.server.changed
    names = { torbox: "Chave TorBox", addon: "Add-on", iptv: "Lista IPTV", tmdb: "Chave TMDB", trakt: "App Trakt", restore: "Cópia de segurança restaurada" }
    label = what
    if names.DoesExist(what) then label = names[what]
    m.log.Unshift("Recebido: " + label)
    while m.log.Count() > 6
        m.log.Pop()
    end while
    m.status.text = m.log.Join(Chr(10))
    m.top.changed = true
end sub
sub onChanged()
    try
        onChanged_x()
    catch e
        reportCrash("PhoneConfigScreen.onChanged", e)
    end try
end sub

sub onClosing_x()
    if m.server <> invalid then m.server.cancel = true
end sub
sub onClosing()
    try
        onClosing_x()
    catch e
        reportCrash("PhoneConfigScreen.onClosing", e)
    end try
end sub
