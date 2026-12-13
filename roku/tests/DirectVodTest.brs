' Offline fixtures for the direct VOD engine.
sub main()
    if directVodKind("https://example.invalid/live/user/movie/1.ts", "Live") <> "" then stop
    if directVodKind("https://example.invalid/movie/user/pass/1.mp4", "Film") <> "movie" then stop
    if directVodKind("https://example.invalid/series/user/pass/1.mkv", "Show") <> "series" then stop
    if directVodKind("https://example.invalid/v/1.mp4?token=x", "Show T02 E03") <> "series" then stop
    if directVodKind("https://example.invalid/v/1.mp4", "Film (2024)") <> "movie" then stop
    if directVodKind("https://example.invalid/live.m3u8", "News") <> "" then stop
    ep = directEpisodeParts("Minha.Serie.S02E10.1080p")
    if ep = invalid or ep.name <> "Minha Serie" or ep.season <> 2 or ep.episode <> 10 then stop
    ep = directEpisodeParts("Show 1x2")
    if ep = invalid or ep.episode <> 2 then stop
    if directEpisodeParts("Movie 2025") <> invalid then stop
    parsed = parseMediaTitle("Minha Serie T02 E03")
    if parsed.name <> "Minha Serie" or parsed.season <> 2 or parsed.episode <> 3 then stop
    entries = [
        { name: "Show T01E10", mediaType: "series", logo: "", url: "https://example.invalid/10.mp4" },
        { name: "Show T01E02", mediaType: "series", logo: "", url: "https://example.invalid/2.mp4" },
        { name: "Show T01E02", mediaType: "series", logo: "", url: "https://example.invalid/2.mp4" }
    ]
    grouped = directGroupSeries(entries)
    if grouped.Count() <> 1 then stop
    if grouped[0].directEpisodes.Count() <> 2 then stop
    if grouped[0].directEpisodes[0].marker <> "T1E2" then stop
    print "PASS_DIRECT_VOD"
end sub
