' Ordena as alternativas prontas ainda não tentadas sem depender do estado do SceneGraph.
' Mantém a preferência pelo add-on saudável, depois pela mesma resolução e pela ordem circular.
function playbackAlternativeIndex(alts as dynamic, current as integer, attempted as object, addonFails as object) as integer
    if type(alts) <> "roArray" then return -1
    count = alts.Count()
    if count = 0 then return -1
    if current < 0 or current >= count then current = -1

    quality = 0
    if current >= 0 and type(alts[current]) = "roAssociativeArray" then quality = Int(numOr(alts[current].q, 0))
    best = -1
    bestRank = 4
    for offset = 1 to count
        idx = (current + offset) mod count
        if idx <> current and not attempted.DoesExist(idx.ToStr())
            alt = alts[idx]
            if playbackAlternativeReady(alt)
                rank = 0
                addon = strOr(alt.addon)
                if addon <> "" and numOr(addonFails[addon], 0) >= 2 then rank = 2
                if quality <= 0 or numOr(alt.q, 0) <> quality then rank = rank + 1
                if rank < bestRank
                    bestRank = rank
                    best = idx
                end if
                if bestRank = 0 then return best
            end if
        end if
    end for
    return best
end function

function playbackAlternativeReady(alt as object) as boolean
    if type(alt) <> "roAssociativeArray" then return false
    if GetInterface(alt.url, "ifString") = invalid or alt.url = "" then return false
    ' Em listas antigas, cached ausente indicava um link direto.
    return alt.cached = invalid or boolOr(alt.cached)
end function
