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
    url = "https://Example.test:443/path/get.php?username=alice&password=secret&type=m3u_plus"
    identity = "hf-xtream-history-v1:https://example.test/path" + Chr(10) + "alice"
    if rokuXtreamHistoryIdentity(url) <> identity then stop
    if rokuXtreamHistoryIdentity(url.Replace("secret", "new")) <> identity then stop
    if rokuXtreamHistoryIdentity(url + "&username=bob") <> "" then stop
    if rokuXtreamHistoryIdentity(url.Replace("alice", "al%69ce")) <> "" then stop
    if rokuXtreamHistoryIdentity(url.Replace("443", "0443")) <> "" then stop
    if rokuXtreamHistoryIdentity(url.Replace("Example.test", "127.1")) <> "" then stop
    if rokuXtreamHistoryIdentity(url.Replace("/path", "/../path")) <> "" then stop
    account = String(64, "a")
    resumeRow = { c: account, k: "m", g: "91", v: "91", x: "mp4", t: 80, d: 1000, a: 100, s: "r", n: "Film", url: url }
    doneRow = { c: account, k: "m", g: "91", v: "91", x: "mp4", t: 990, d: 1000, a: 100, s: "d", n: "Film" }
    merged = rokuXtreamHistoryMerge([resumeRow], [doneRow])
    if merged.Count() <> 1 or merged[0].s <> "d" or merged[0].t <> 0 then stop
    if rokuXtreamHistoryMerge([doneRow], [resumeRow])[0].s <> "d" then stop
    hidden = { c: account, k: "m", g: "91", v: "91", x: "mp4", t: 0, d: 1000, a: 101, s: "h", n: "Film" }
    if rokuXtreamHistoryMerge(merged, [hidden])[0].s <> "h" then stop
    resumeRow.a = 102
    if rokuXtreamHistoryMerge([hidden], [resumeRow])[0].s <> "r" then stop
    if rokuXtreamHistoryMerge([resumeRow], [], {}).Count() <> 0 then stop
    resumeRow.n = "https://secret.test/?password=x"
    safe = rokuXtreamHistoryClean(resumeRow)
    if safe.n <> "" or safe.url <> invalid then stop
    resumeRow.t = "80"
    if rokuXtreamHistoryClean(resumeRow) <> invalid then stop
    many = []
    for i = 1 to 20
        many.Push({ c: account, k: "m", g: i.ToStr(), v: i.ToStr(), x: "mp4", t: 40, d: 100, a: i, s: "r", n: "Film" })
    end for
    top = rokuXtreamHistoryMerge(many, [])
    if top.Count() <> 12 or top[0].a <> 20 then stop
    if rokuXtreamNextTimestamp(102, 101) <> 102 then stop
    if rokuXtreamNextTimestamp(100, 101) <> 102 then stop
    if rokuXtreamNextTimestamp(101, 101) <> 102 then stop
    if rokuXtreamNextTimestamp(100, 2147483647) <> 2147483647 then stop
    print "PASS_DIRECT_HISTORY"
end sub
