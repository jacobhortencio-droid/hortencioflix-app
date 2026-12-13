function streamAvailability(streams as object, queryComplete as boolean, filtered as integer) as string
    for each stream in streams
        if stream.cached = true and stream.risky <> true then return "confirmed"
    end for
    if streams.Count() > 0 or filtered > 0 then return "options"
    if not queryComplete then return "incomplete"
    return "unavailable"
end function

function emptySourceMessage(state as string) as string
    if state = "incomplete" then return "Algumas fontes não responderam. Podes repetir a consulta."
    if state = "options" then return "Os filtros atuais ocultam as fontes encontradas. Podes revê-los em Opções."
    return "As fontes consultadas não devolveram opções para este título."
end function
