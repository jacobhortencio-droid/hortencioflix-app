sub main()
    if not syncWriteVersion("2", 2) then stop
    if syncWriteVersion(invalid, 2) then stop
    if syncWriteVersion("2", invalid) then stop
    if syncWriteVersion("1", 2) then stop
    if syncWriteVersion("2", 1) then stop
    if syncWriteVersion("2", "2") then stop
    if not syncRevisionMatches("100-1", 160, "before", "100-1", 101, "before") then stop
    if syncRevisionMatches("100-1", 160, "before", "100-2", 101, "before") then stop
    if syncRevisionMatches("100-1", 160, "before", "100-1", 160, "before") then stop
    if syncRevisionMatches("100-1", 160, "before", "100-1", 101, "changed") then stop
    if syncRevisionMatches("", 160, "before", "", 101, "before") then stop
    if syncRevisionMatches("100-1", 160, "before", invalid, 101, "before") then stop
    account = String(64, "a")
    allowed = {}
    allowed[account] = true
    row = { c: account, k: "s", g: "72", v: "103", x: "mp4", t: 70, d: 1000, a: 100, s: "r", n: "Series" }
    if not syncXtreamHistoryValid([row], allowed) then stop
    if syncXtreamHistoryValid([row], {}) then stop
    if syncXtreamHistoryValid([row, row], allowed) then stop
    row.t = 1001
    if syncXtreamHistoryValid([row], allowed) then stop
    if syncXtreamHistoryValid({}, allowed) then stop
    print "PASS_SYNC_REVISION"
end sub
