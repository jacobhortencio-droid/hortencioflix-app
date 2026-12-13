' Em roku/, com @rokucommunity/brs 0.47.6:
' brs --root "$PWD" components/utils/Http.brs components/utils/AddonTask.brs tests/XtreamGuideTest.brs
sub main()
    reply = parseXtreamEpg({ epg_listings: [
        { start_timestamp: "1798779631", stop_timestamp: "1798780001", title: "TGF0ZQ==" },
        { start_timestamp: 1798779601, stop_timestamp: 1798779631, title: "Rmlyc3Q=" },
        { start_timestamp: 1798779601, stop_timestamp: 1798779601, title: "WmVybw==" },
        { start_timestamp: [], stop_timestamp: 1798779631, title: "SW52YWxpZA==" },
        "bad-listing"
    ] })
    if not reply.ok or reply.items.Count() <> 2 then stop
    if reply.items[0].s <> 1798779601 or reply.items[1].s <> 1798779631 then stop
    if reply.items[0].t <> "First" or reply.items[1].t <> "Late" then stop
    if parseXtreamEpg(invalid).ok or parseXtreamEpg({ epg_listings: "not an array" }).ok then stop
    if not parseXtreamEpg({ epg_listings: [] }).ok then stop
    if xtreamEpoch("1798779631junk") <> 0 or xtreamEpoch("9999999999") <> 0 or xtreamEpoch("1.5") <> 0 then stop
    if xtreamEpoch("0") <> 0 or xtreamEpoch(-1) <> 0 then stop
    if b64("TV ao vivo") <> "TV ao vivo" or b64("AAAA") <> "AAAA" then stop
    rows = []
    for i = 20 to 1 step -1
        rows.Push({ start_timestamp: i * 10, stop_timestamp: i * 10 + 9, title: "TV ao vivo" })
    end for
    rows.Push(rows[19])
    ordered = parseXtreamEpg({ epg_listings: rows }, 20)
    if not ordered.ok or ordered.items.Count() <> 8 or ordered.items[0].s <> 20 then stop
    huge = []
    for i = 0 to 256
        huge.Push({ start_timestamp: 100, stop_timestamp: 200, title: "TV ao vivo" })
    end for
    if parseXtreamEpg({ epg_listings: huge }).ok then stop
    print "PASS_XTREAM_GUIDE"
end sub
