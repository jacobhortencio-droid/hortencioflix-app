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

' Clamp navigation without wrapping or allocating the entire channel list.
function liveGuideBrowseIndex(count as integer, selected as integer, delta as integer) as integer
    if count < 1 then return -1
    if selected < 0 then selected = 0
    if selected >= count then selected = count - 1
    target = selected + delta
    if target < 0 then return 0
    if target >= count then return count - 1
    return target
end function

function liveGuideWindowStart(count as integer, selected as integer, rows as integer) as integer
    if count <= rows or rows < 1 then return 0
    selected = liveGuideBrowseIndex(count, selected, 0)
    first = selected - Int(rows / 2)
    if first < 0 then return 0
    if first > count - rows then return count - rows
    return first
end function

' Convert a validated epoch from the schedule into the device's local time.
function liveGuideClock(epoch as longinteger) as string
    begins = CreateObject("roDateTime")
    begins.FromSeconds(epoch)
    begins.ToLocalTime()
    return Right("0" + begins.GetHours().ToStr(), 2) + ":" + Right("0" + begins.GetMinutes().ToStr(), 2)
end function

' Present only validated, nonexpired intervals supplied by the current catalogue.
' A missing schedule remains empty; do not extrapolate programme names or times.
function liveGuideTimeline(programmes as dynamic, now as longinteger) as object
    return liveGuideSlice(programmes, now)
end function

' A 90-minute window, forward in half-hour steps. Epoch arithmetic stays in double/long range.
function liveGuideTimeOffset(offset as integer) as integer
    if offset < 0 then return 0
    if offset > 4 then return 4
    return offset
end function

function liveGuideWindowTime(now as longinteger, offset as integer) as longinteger
    return now - (now mod 1800) + liveGuideTimeOffset(offset) * 1800
end function

' Clip only the visual geometry, preserving real programme times. Never synthesize missing intervals.
function liveGuideGridBlocks(programmes as dynamic, startTime as longinteger, duration as integer, width as integer, limit as integer) as object
    out = []
    if type(programmes) <> "roArray" or duration <= 0 or width < 20 or limit <= 0 then return out
    ordered = []
    for each p in programmes
        if liveGuideValid(p)
            if p.e > startTime and p.s < startTime + duration then ordered.Push(p)
        end if
    end for
    ordered.SortBy("s")
    cursor = 0
    for each p in ordered
        s = p.s
        e = p.e
        if s < startTime then s = startTime
        if e > startTime + duration then e = startTime + duration
        x = Int(CDbl(s - startTime) * width / duration)
        right = Int(CDbl(e - startTime) * width / duration)
        if x < cursor then x = cursor
        w = right - x - 4
        if w >= 20
            out.Push({ x: x, w: w, s: p.s, e: p.e, t: p.t })
            cursor = right
            if out.Count() >= limit then exit for
        end if
    end for
    return out
end function

' Reuse the exact live URL origin; do not accept arbitrary metadata endpoints.
function liveGuideXtreamParts(url as string) as dynamic
    lower = LCase(url)
    if Left(lower, 7) <> "http://" and Left(lower, 8) <> "https://" then return invalid
    at = Instr(1, url, "/live/")
    if at <= 8 then return invalid
    parts = Mid(url, at + 6).Split("/")
    if parts.Count() <> 3 or parts[0] = "" or parts[1] = "" then return invalid
    id = parts[2]
    dot = Instr(1, id, ".")
    if dot > 0 then id = Left(id, dot - 1)
    if not CreateObject("roRegex", "^[0-9]{1,32}$", "").IsMatch(id) then return invalid
    return { server: Left(url, at - 1), user: parts[0], pass: parts[1], id: id }
end function
