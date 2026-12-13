sub main()
    r = raceProbeStatus(200, "Application/Vnd.Apple.Mpegurl; charset=utf-8", 200, "movie", true, "https://example.invalid/play")
    if not r.ok then stop
    r = raceProbeStatus(200, "text/plain", 200, "movie", true, "https://example.invalid/a.m3u8?token=x")
    if r.ok or not r.uncertain then stop
    r = raceProbeStatus(200, "video/mp4", 1024, "movie", false, "https://example.invalid/direct")
    if not r.ok then stop
    r = raceProbeStatus(200, "video/mp4", 1024, "movie", true, "https://example.invalid/debrid")
    if r.ok or r.uncertain then stop
    r = raceProbeStatus(405, "", -1, "movie", false, "https://example.invalid/a")
    if r.ok or not r.uncertain then stop
    r = raceProbeStatus(429, "", -1, "movie", false, "https://example.invalid/a")
    if r.ok or not r.uncertain then stop
    r = raceProbeStatus(404, "", -1, "movie", false, "https://example.invalid/a")
    if r.ok or r.uncertain then stop
    r = raceProbeStatus(200, "application/json", 100, "movie", false, "https://example.invalid/a")
    if r.ok or r.uncertain then stop
    print "PASS_SOURCE_PROBE"
end sub
