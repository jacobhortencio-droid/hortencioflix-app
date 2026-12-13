' Select the programme covering the focused time, or the closest slot in a gap.
function guideSlotAt(programmes as object, stamp as longinteger) as integer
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
