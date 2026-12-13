' Em roku/, com @rokucommunity/brs 0.47.6:
' brs --root "$PWD" components/utils/Http.brs components/utils/AddonTask.brs tests/XtreamGuideTest.brs
sub main()
    print "XTREAM_GUIDE epoch and text normalization"
    if xtreamEpoch("1798779631") <> 1798779631 or xtreamEpoch("2200000000") <> 2200000000&
        print "FAIL_XTREAM_GUIDE exact integer epoch"
        return
    end if
    if b64("Rmlyc3Q=") <> "First" or b64("AAAA") <> "AAAA" or b64("AB==") <> "AB=="
        print "FAIL_XTREAM_GUIDE base64 validation"
        return
    end if
    print "XTREAM_GUIDE listings, sort and dedup"
    reply = parseXtreamEpg({ epg_listings: [
        { start_timestamp: "1798779631", stop_timestamp: "1798780001", title: "TGF0ZQ==" },
        { start_timestamp: 1798779601, stop_timestamp: 1798779631, title: "Rmlyc3Q=" },
        { start_timestamp: 1798779601, stop_timestamp: 1798779601, title: "WmVybw==" },
        { start_timestamp: [], stop_timestamp: 1798779631, title: "SW52YWxpZA==" },
        "bad-listing"
    ] })
    if not reply.ok or reply.items.Count() <> 2
        print "FAIL_XTREAM_GUIDE assertion 1"
        return
    end if
    if reply.items[0].s <> 1798779601 or reply.items[1].s <> 1798779631
        print "FAIL_XTREAM_GUIDE assertion 2"
        return
    end if
    if reply.items[0].t <> "First" or reply.items[1].t <> "Late"
        print "FAIL_XTREAM_GUIDE assertion 3"
        return
    end if
    if parseXtreamEpg(invalid).ok or parseXtreamEpg({ epg_listings: "not an array" }).ok
        print "FAIL_XTREAM_GUIDE assertion 4"
        return
    end if
    if not parseXtreamEpg({ epg_listings: [] }).ok
        print "FAIL_XTREAM_GUIDE assertion 5"
        return
    end if
    if xtreamEpoch("1798779631junk") <> 0 or xtreamEpoch("9999999999") <> 0 or xtreamEpoch("1.5") <> 0
        print "FAIL_XTREAM_GUIDE assertion 6"
        return
    end if
    if xtreamEpoch("0") <> 0 or xtreamEpoch(-1) <> 0
        print "FAIL_XTREAM_GUIDE assertion 7"
        return
    end if
    if b64("TV ao vivo") <> "TV ao vivo" or b64("AAAA") <> "AAAA"
        print "FAIL_XTREAM_GUIDE assertion 8"
        return
    end if
    rows = []
    for i = 20 to 1 step -1
        rows.Push({ start_timestamp: i * 10, stop_timestamp: i * 10 + 9, title: "TV ao vivo" })
    end for
    rows.Push(rows[19])
    ordered = parseXtreamEpg({ epg_listings: rows }, 20)
    if not ordered.ok or ordered.items.Count() <> 8 or ordered.items[0].s <> 20
        print "FAIL_XTREAM_GUIDE assertion 9"
        return
    end if
    huge = []
    for i = 0 to 256
        huge.Push({ start_timestamp: 100, stop_timestamp: 200, title: "TV ao vivo" })
    end for
    if parseXtreamEpg({ epg_listings: huge }).ok
        print "FAIL_XTREAM_GUIDE assertion 10"
        return
    end if
    print "PASS_XTREAM_GUIDE"
end sub
