sub Main()
    programmes = [
        { s: 20, e: 40, t: "Já terminou" }
        { s: 50, e: 100, t: "Agora" }
        { s: 120, e: 140, t: "A seguir" }
        { s: 140, e: 180, t: "Mais tarde" }
        { s: 180, e: 230, t: "Fora da janela" }
    ]
    kept = liveGuideSlice(programmes, 75)
    guideExpect(kept.Count() = 3 and kept[0].t = "Agora", "bounded snapshot")
    live = liveGuideAt(kept, 75)
    guideExpect(live.current.t = "Agora" and live.following.t = "A seguir", "now and next")
    guideExpect(Abs(live.progress - 0.5) < 0.001, "fraction at midpoint")
    gap = liveGuideAt(kept, 100)
    guideExpect(gap.current = invalid and gap.following.t = "A seguir", "stop is exclusive and gap is kept")
    transition = liveGuideAt(kept, 140)
    guideExpect(transition.current.t = "Mais tarde" and transition.following = invalid and transition.progress = 0, "switch at schedule boundary")
    guideExpect(liveGuideAt(kept, 180).current = invalid, "expired schedules do not linger")
    guideExpect(liveGuideAt(invalid, 75).following = invalid, "missing schedule")
    unordered = [{ s: 140, e: 180, t: "Later" }, { s: 60, e: 90, t: "Overlap" }, invalid,
        { s: 50, e: 100, t: "Current" }, { s: 120, e: 140, t: "Next" }, { s: 75, e: 75, t: "Invalid" }]
    overlap = liveGuideAt(unordered, 75)
    guideExpect(overlap.current.t = "Current" and overlap.following.t = "Next", "unordered overlapping schedule")
    kept = liveGuideSlice(unordered, 75)
    guideExpect(kept.Count() = 3 and kept[0].t = "Current", "sorted bounded slice")
    guideExpect(liveGuideBrowseIndex(0, 0, 1) = -1, "empty channel list")
    guideExpect(liveGuideBrowseIndex(1, 0, 7) = 0, "single channel")
    guideExpect(liveGuideBrowseIndex(10000, 0, -7) = 0, "first page clamp")
    guideExpect(liveGuideBrowseIndex(10000, 9998, 7) = 9999, "last page clamp")
    guideExpect(liveGuideBrowseIndex(20, 6, 7) = 13, "page navigation")
    guideExpect(liveGuideBrowseIndex(20, -1, 0) = 0, "invalid initial selection")
    guideExpect(liveGuideWindowStart(3, 2, 7) = 0, "short list")
    guideExpect(liveGuideWindowStart(10000, 5000, 7) = 4997, "bounded centered window")
    guideExpect(liveGuideWindowStart(10000, 9999, 7) = 9993, "bounded last window")
    timeline = liveGuideTimeline([{s: 50, e: 80, t: "Expired"}, {s: 100, e: 200, t: "Later"}, {s: 80, e: 100, t: "Current"}], 80)
    guideExpect(timeline.Count() = 2 and timeline[0].t = "Current" and timeline[1].t = "Later", "timeline excludes expired and sorts")
    guideExpect(liveGuideTimeline(invalid, 80).Count() = 0, "missing timeline")
    guideExpect(liveGuideTimeOffset(-1) = 0 and liveGuideTimeOffset(5) = 4, "time navigation bounds")
    guideExpect(liveGuideWindowTime(1810, 1) = 3600, "half hour window")
    blocks = liveGuideGridBlocks([{ s: 0, e: 60, t: "Clip left" }, { s: 70, e: 120, t: "Gap" }, { s: 110, e: 180, t: "Overlap" }, { s: 180, e: 250, t: "Clip right" }], 30, 180, 900, 6)
    guideExpect(blocks.Count() = 4, "four clipped blocks")
    guideExpect(blocks[0].x = 0 and blocks[0].s = 0, "retain true start")
    guideExpect(blocks[1].x > blocks[0].x + blocks[0].w, "gap not fabricated")
    guideExpect(blocks[2].x >= blocks[1].x + blocks[1].w, "overlap clipped")
    guideExpect(blocks[3].x + blocks[3].w <= 900 and blocks[3].e = 250, "right edge")
    guideExpect(liveGuideGridBlocks(invalid, 30, 180, 900, 6).Count() = 0, "no fake blocks")
    guideExpect(liveGuideGridBlocks(programmes, 0, 200, 900, 2).Count() = 2, "bounded cell count")
    xi = liveGuideXtreamParts("https://provider.invalid/live/user/pass/123.m3u8")
    guideExpect(xi <> invalid and xi.id = "123" and xi.server = "https://provider.invalid", "valid live origin")
    guideExpect(liveGuideXtreamParts("https://provider.invalid/live/user/pass/bad") = invalid, "reject nonnumeric id")
    guideExpect(liveGuideXtreamParts("file:///live/user/pass/123.ts") = invalid, "reject non-http")
    print "PASS_LIVE_GUIDE"
end sub

sub guideExpect(condition as boolean, label as string)
    if not condition
        print "FAIL_LIVE_GUIDE " + label
        stop
    end if
end sub
