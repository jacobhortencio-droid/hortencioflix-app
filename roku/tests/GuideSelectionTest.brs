' Em roku/, com @rokucommunity/brs 0.47.6:
' brs --root "$PWD" components/utils/GuideSelection.brs tests/GuideSelectionTest.brs
sub Main()
    programmes = [{ s: 100, e: 109 }, { s: 109, e: 115 }, { s: 126, e: 138 }]
    checkGuideSelection(guideSlotAt([], 100), -1, "no programme")
    checkGuideSelection(guideSlotAt(programmes, 108), 0, "short programme")
    checkGuideSelection(guideSlotAt(programmes, 109), 1, "boundary belongs to the next programme")
    checkGuideSelection(guideSlotAt(programmes, 116), 1, "closest across an empty interval")
    checkGuideSelection(guideSlotAt(programmes, 125), 2, "focus keeps the time when changing channel")
    checkGuideSelection(guideSlotAt(programmes, 140), 2, "when the time falls after the last programme")
    overlapping = [{ s: 100, e: 140, t: "first" }, { s: 100, e: 119, t: "other" }]
    checkGuideSelection(guideSlotAt(overlapping, 101, overlapping[1]), 1, "explicit selection survives overlapping start times")
    checkGuideSelection(guideSlotAt(overlapping, 122, { s: 100, e: 119, t: "gone" }), 0, "expired selection falls back to the clock")
    checkGuideSelection(Int(guideWindow(10800, 11002, 0)), 10800, "return to the current half hour")
    checkGuideSelection(Int(guideWindow(10800, 11002, -3)), 3600, "backward paging respects the available guide")
    checkGuideSelection(Int(guideWindow(21600, 11002, 3)), 25200, "forward paging respects the available guide")
    print "PASS_GUIDE_SELECTION"
end sub

sub checkGuideSelection(actual as integer, expected as integer, label as string)
    if actual <> expected
        print "FAIL_GUIDE_SELECTION " + label
        stop
    end if
end sub
