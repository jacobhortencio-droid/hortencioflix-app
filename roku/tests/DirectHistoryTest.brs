sub main()
    source = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
    other = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
    group = "cccccccccccccccccccccccccccccccc"
    first = "dddddddddddddddddddddddddddddddd"
    second = "eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee"
    row = { s: source, g: group, v: first, t: 73, d: 1000, done: false, url: "https://example.invalid/secret", token: "secret" }
    rows = directHistoryMerge([], row)
    if rows.Count() <> 1 then stop
    if rows[0].url <> invalid or rows[0].token <> invalid then stop
    if directHistoryResume(rows, source, group, first) <> 73 then stop
    if directHistoryResume(rows, other, group, first) <> 0 then stop
    if directHistoryResume(rows, source, group, second) <> 0 then stop
    rows = directHistoryMerge(rows, { s: source, g: group, v: first, t: 999, d: 1000, done: true })
    if rows.Count() <> 1 or not rows[0].done or rows[0].t <> 0 then stop
    if directHistoryResume(rows, source, group, first) <> 0 then stop
    rows = directHistoryMerge(rows, { s: source, g: group, v: second, t: 40, d: 500, done: false })
    if rows.Count() <> 1 or directHistoryResume(rows, source, group, second) <> 40 then stop
    rows = directHistoryMerge(rows, { s: "https://bad", g: group, v: first, t: 2, d: 100 })
    if rows.Count() <> 1 then stop
    if directHistoryClean({ s: source, g: group, v: first, t: 101, d: 100 }) <> invalid then stop
    print "PASS_DIRECT_HISTORY"
end sub
