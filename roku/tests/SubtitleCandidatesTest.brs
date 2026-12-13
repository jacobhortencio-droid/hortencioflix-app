sub main()
    candidates = [{url:"https://example.invalid/br.srt",lang:"pob"}, {url:"https://example.invalid/pt.srt",lang:"pt_PT"}, {url:"https://example.invalid/pt.srt",lang:"pt-pt"}, {url:"file:///etc/passwd",lang:"pt-pt"}, {url:"https://example.invalid/neutral.srt",lang:"por"}]
    chosen = selectSubtitleCandidates(candidates, ["pt-pt", "por"])
    if chosen.Count() <> 2 or chosen[0].lang <> "pt-pt" or chosen[1].lang <> "por" then stop
    if subtitleTextFormat("1" + Chr(10) + "00:00:01,000 --> 00:00:02,000" + Chr(10) + "Hello") <> "srt" then stop
    if subtitleTextFormat("WEBVTT" + Chr(10) + "00:01.000 --> 00:02.000" + Chr(10) + "Hello") <> "vtt" then stop
    if subtitleTextFormat("<html>Forbidden</html>") <> "" then stop
    print "PASS_SUBTITLE_CANDIDATES"
end sub
