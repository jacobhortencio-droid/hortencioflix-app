' Search once per query, not on each D-pad press. Keep only source indices.
function liveGuideSearchIndices(channels as dynamic, query as string) as object
    out = []
    if type(channels) <> "roArray" then return out
    q = catalogueSearchText(query)
    normalized = directVodSearchText(q)
    tokens = normalized.Tokenize(" ")
    nonAscii = CreateObject("roRegex", "[^ -~]", "")
    for i = 0 to channels.Count() - 1
        ch = channels[i]
        if type(ch) = "roAssociativeArray"
            if q = (i + 1).ToStr() or directVodSearchMatches(strOr(ch.name), tokens, nonAscii) then out.Push(i)
        end if
    end for
    return out
end function

function liveGuideSearchSelection(results as object, current as integer) as integer
    if results.Count() = 0 then return -1
    for i = 0 to results.Count() - 1
        if results[i] = current then return i
    end for
    return 0
end function

' An unfiltered guide needs no mapping allocation.
function liveGuideResultIndex(count as integer, results as dynamic, index as integer) as integer
    if index < 0 or count < 1 then return -1
    target = index
    if type(results) = "roArray"
        if index >= results.Count() then return -1
        target = results[index]
    end if
    if target < 0 or target >= count then return -1
    return target
end function
