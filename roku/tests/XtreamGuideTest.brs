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
    print "PASS_XTREAM_GUIDE"
end sub
