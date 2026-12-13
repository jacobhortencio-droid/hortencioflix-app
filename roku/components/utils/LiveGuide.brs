' Keep only the current programme and its next transitions with the player.
function liveGuideValid(p as dynamic) as boolean
    if type(p) <> "roAssociativeArray" then return false
    if not isNum(p.s) or not isNum(p.e) then return false
    return p.s < p.e and strOr(p.t) <> ""
end function

function liveGuideSlice(programmes as dynamic, now as longinteger) as object
    out = []
    if type(programmes) <> "roArray" then return out
    ordered = []
    for each p in programmes
        if liveGuideValid(p)
            if p.e > now then ordered.Push({ s: p.s, e: p.e, t: strOr(p.t) })
        end if
    end for
    ordered.SortBy("s")
    for each p in ordered
        out.Push(p)
        if out.Count() = 3 then exit for
    end for
    return out
end function

function liveGuideAt(programmes as dynamic, now as longinteger) as object
    out = { current: invalid, following: invalid, progress: 0.0 }
    if type(programmes) <> "roArray" then return out
    for each p in programmes
        if liveGuideValid(p)
            if p.s <= now and p.e > now
                if out.current = invalid
                    out.current = p
                else if p.s < out.current.s
                    out.current = p
                end if
            else if p.s > now
                if out.following = invalid
                    out.following = p
                else if p.s < out.following.s
                    out.following = p
                end if
            end if
        end if
    end for
    if out.current <> invalid
        out.progress = CDbl(now - out.current.s) / (out.current.e - out.current.s)
    end if
    return out
end function
