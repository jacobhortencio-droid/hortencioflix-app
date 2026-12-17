' Display-only model; do not infer playback or duration from catalogue metadata.
function playerPresentationMode(kind as string, metaType as string) as string
    if kind = "live" then return "EM DIRETO"
    if kind = "archive" then return "GRAVAÇÃO"
    if metaType = "series" then return "SÉRIE"
    if metaType = "movie" then return "FILME"
    return "VÍDEO"
end function

function playerPresentationState(state as string, started as boolean) as string
    if state = "error" then return "Erro de reprodução"
    if state = "buffering" then return "A carregar…"
    if not started then return "A preparar…"
    if state = "playing" then return "Em reprodução"
    if state = "paused" then return "Em pausa"
    if state = "finished" then return "Terminado"
    if state = "stopped" then return "Parado"
    return "A preparar…"
end function

function playerPresentationProgress(position as dynamic, duration as dynamic, started as boolean) as object
    out = { known: false, elapsed: 0, total: 0, fraction: 0.0 }
    if not started or not isNum(position) or not isNum(duration) then return out
    if duration <= 0 then return out
    elapsed = position
    if elapsed < 0 then elapsed = 0
    if elapsed > duration then elapsed = duration
    out.known = true
    out.elapsed = Int(elapsed)
    out.total = Int(duration)
    out.fraction = CDbl(elapsed) / duration
    return out
end function

' Diagnostics must not expose the provider URL, userinfo, query or fragment.
function playerPresentationHost(url as string) as string
    rx = CreateObject("roRegex", "^https?://([A-Za-z0-9.-]+)(:[0-9]{1,5})?([/?#]|$)", "i")
    parts = rx.Match(url)
    if parts.Count() < 4 then return "Não apresentado"
    return LCase(parts[1])
end function

function playerPresentationSafeName(name as string) as string
    value = name.Trim()
    if value = "" or Instr(1, value, "://") > 0 or Instr(1, value, "@") > 0 or Instr(1, value, "?") > 0 or Instr(1, value, "=") > 0 then return "Fonte selecionada"
    if CreateObject("roRegex", "[[:cntrl:]]", "").IsMatch(value) then return "Fonte selecionada"
    return Left(value, 64)
end function
