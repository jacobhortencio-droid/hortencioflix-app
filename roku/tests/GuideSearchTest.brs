sub Main()
    channels = [{ name: "Rádio Angola" }, { name: "Notícias 24" }, { name: "Angola Desporto" }, { name: "Cinema" }]
    matches = liveGuideSearchIndices(channels, "RADIO angola")
    searchExpect(matches.Count() = 1 and matches[0] = 0, "accent insensitive multiword search")
    matches = liveGuideSearchIndices(channels, "angola")
    searchExpect(matches.Count() = 2 and matches[1] = 2, "source indices retained")
    searchExpect(liveGuideSearchSelection(matches, 2) = 1, "selected live channel")
    searchExpect(liveGuideSearchSelection(matches, 1) = 0, "first match fallback")
    searchExpect(liveGuideResultIndex(4, matches, 1) = 2, "filtered index maps to original channel")
    searchExpect(liveGuideResultIndex(4, matches, 2) = -1, "invalid result index")
    searchExpect(liveGuideResultIndex(4, invalid, 3) = 3, "unfiltered zero allocation")
    matches = liveGuideSearchIndices(channels, "2")
    searchExpect(matches.Count() = 1 and matches[0] = 1, "channel number")
    matches = liveGuideSearchIndices(channels, "missing")
    searchExpect(matches.Count() = 0 and liveGuideSearchSelection(matches, 0) = -1, "empty result does not tune")
    print "PASS_GUIDE_SEARCH"
end sub

sub searchExpect(condition as boolean, label as string)
    if not condition
        print "FAIL_GUIDE_SEARCH " + label
        stop
    end if
end sub
