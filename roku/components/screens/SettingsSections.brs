function settingsSection(action as string) as integer
    groups = [
        ["profile", "phone", "syncInfo", "stremio", "link", "login", "syncProgress", "trakt"]
        ["vodCatalogMode", "vodSource", "homeLayout", "torbox", "debridPref", "cachedOnly", "ptDesc", "tmdb", "curatorOn", "addAddon", "listAddons"]
        ["maxQ", "rangePref", "hideRisky", "autoSkip", "qualAuto", "postPlay"]
        ["subLang", "audioLang", "animDub", "dubPref"]
        ["theme", "uiStyle", "reduceMotion", "introAnim", "ambientMin", "trailerAuto", "pin", "adultLock"]
        ["restoreState", "clearProgress", "diag", "update", "reset"]
    ]
    for i = 0 to groups.Count() - 1
        for each key in groups[i]
            if key = action then return i
        end for
    end for
    return -1
end function

function settingsParts(action as string, text as string) as object
    title = text
    value = ""
    split = Instr(1, text, ": ")
    if split > 0
        title = Left(text, split - 1)
        value = Mid(text, split + 2)
    end if
    if action = "maxQ" then title = "Qualidade máxima"
    if action = "syncInfo" then title = "Sincronizar com Android"
    if action = "phone" then title = "Configurar pelo telemóvel"
    if action = "hideRisky" then title = "Ocultar formatos incompatíveis"
    if action = "debridPref" then title = "Dar prioridade a debrid"
    if action = "cachedOnly" then title = "Só fontes em cache no TorBox"
    if action = "tmdb" then title = "Chave TMDB"
    if action = "postPlay" then title = "Sugestões nos créditos"
    if action = "ambientMin" then title = "Modo ambiente"
    if action = "reduceMotion" then title = "Reduzir movimento"
    if action = "trailerAuto" then title = "Fundo animado nos títulos"
    if action = "animDub" then title = "Dobragem em filmes de animação"
    if action = "link" then title = "Ligar conta Stremio por código"
    if action = "login" then title = "Entrar no Stremio por e-mail"
    if action = "ptDesc" and Len(value) > 20 then value = "Requer configuração"
    if action = "profile"
        cut = Len(value) - Len("  (mudar / criar)")
        if cut > 0 then value = Left(value, cut)
    end if
    return { title: title, value: value }
end function

function settingsAddonLabel(raw as string, index as integer) as string
    ' Preserva um nome reconhecível sem mostrar caminho, query, fragmento ou userinfo.
    label = "Add-on " + (index + 1).ToStr()
    re = CreateObject("roRegex", "^https?://([a-zA-Z0-9.-]+)(:[0-9]+)?([/?#]|$)", "i")
    parts = re.Match(raw)
    if parts.Count() > 1 then label = label + " · " + Left(parts[1], 64)
    return label + ": Remover"

end function

function settingsHint(action as string, fallback as string) as string
    hints = {
        vodCatalogMode: "Escolhe entre Xtream, M3U, add-ons ou catálogo combinado. A preferência é por perfil."
        vodSource: "Seleciona uma lista já configurada para o catálogo deste perfil. Não altera credenciais nem listas."
        reduceMotion: "Desliga transições decorativas na abertura, no catálogo e nestas Definições."
        subLang: "Escolhe, por exemplo, Português de Portugal ou do Brasil. Podes mudar durante a reprodução."
        phone: "Abre o QR para escrever e gerir as ligações no telemóvel."
        autoSkip: "Quando houver marcação de abertura, passa diretamente para o episódio."
        hideRisky: "Esconde fontes AV1, 3D e Dolby Vision sem alternativa HDR."
        reset: "A reposição apaga os dados locais desta Roku. Requer confirmação."
        clearProgress: "Remove o progresso local e marca a remoção Xtream para a próxima sincronização. O histórico Stremio mantém-se."
        listAddons: "Abre a lista de add-ons guardados nesta Roku. A conta Stremio é gerida à parte."
        update: "Consulta as instruções ou verifica se há uma atualização disponível."
    }
    if hints.DoesExist(action) then return hints[action]
    return fallback
end function

function settingsConfigured(secret as string) as string
    if secret <> "" then return "Configurada"
    return "Por configurar"
end function

' Never use a source URL or its query string as the displayed name.
function settingsSourceLabel(raw as string, index as integer) as string
    label = "Lista " + (index + 1).ToStr()
    name = raw.Trim()
    if name = "" or Instr(1, name, "://") > 0 or Instr(1, name, "?") > 0 or Instr(1, name, "=") > 0 or Instr(1, name, "@") > 0 then return label
    return label + " · " + Left(name, 32)
end function
