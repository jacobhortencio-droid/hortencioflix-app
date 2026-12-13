' Keep only the current programme and its next transitions with the player.
function liveGuideSlice(programmes as dynamic, now as longinteger) as object
    out = []
    if programmes = invalid then return out
    for each p in programmes
        if p.e > now and p.e > p.s
            out.Push({ s: p.s, e: p.e, t: strOr(p.t) })
            if out.Count() = 3 then exit for
        end if
    end for
    return out
end function

function liveGuideAt(programmes as dynamic, now as longinteger) as object
    out = { current: invalid, following: invalid, progress: 0.0 }
    if programmes = invalid then return out
    for each p in programmes
        if p.s <= now and p.e > now
            out.current = p
            out.progress = CDbl(now - p.s) / (p.e - p.s)
        else if p.s > now
            out.following = p
            exit for
        end if
    end for
    return out
end function
