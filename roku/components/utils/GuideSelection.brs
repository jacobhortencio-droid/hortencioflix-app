' Select the programme covering the focused time, or the closest slot in a gap.
function guideSlotAt(programmes as object, stamp as longinteger, selected = invalid as dynamic) as integer
    if selected <> invalid
        for i = 0 to programmes.Count() - 1
            slot = programmes[i]
            if slot.s = selected.s and slot.e = selected.e and slot.t = selected.t then return i
        end for
    end if
    best = -1
    distance = 0
    for i = 0 to programmes.Count() - 1
        slot = programmes[i]
        if slot.s <= stamp and slot.e > stamp then return i
        if slot.s >= stamp
            gap = slot.s - stamp
        else
            gap = stamp - slot.e
        end if
        if best = -1 or gap <= distance
            best = i
            distance = gap
        end if
    end for
    return best
end function

' Keep the same number of hours available on either side of the present window.
function guideWindow(startTime as longinteger, now as longinteger, hours as integer) as longinteger
    present = now - (now mod 1800)
    if hours = 0 then return present
    requested = startTime + hours * 3600
    if requested < present - 2 * 3600 then return present - 2 * 3600
    if requested > present + 4 * 3600 then return present + 4 * 3600
    return requested
end function
