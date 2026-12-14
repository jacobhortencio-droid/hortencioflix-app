sub main()
    provider = "https://sub-provider.invalid"
    m.manifests = {}
    m.manifests[provider] = { resources: ["subtitles"], types: ["movie"] }
    m.requests = []
    m.mode = "english"
    result = loadSubtitles([provider], "movie", "tt0000042", ["pt-pt", "por", "eng"], ["pt-pt"])
    if m.requests.Count() <> 2 or result.subtitles.Count() <> 2 then stop
    if result.subtitles[0].lang <> "pt-pt" or result.subtitles[1].lang <> "eng" then stop

    m.requests = []
    m.mode = "neutral"
    result = loadSubtitles([provider], "movie", "tt0000042", ["pt-pt", "por", "eng"], ["pt-pt"])
    if m.requests.Count() <> 2 or result.subtitles[0].lang <> "pt-pt" then stop

    m.requests = []
    m.mode = "missing"
    result = loadSubtitles([provider], "movie", "tt0000042", ["por", "eng"], ["por"])
    if m.requests.Count() <> 2 or result.subtitles.Count() <> 1 or result.subtitles[0].lang <> "eng" then stop

    m.requests = []
    result = loadSubtitles([provider], "movie", "tt0000042", ["eng"], ["eng"])
    if m.requests.Count() <> 1 or result.subtitles[0].lang <> "eng" then stop
    print "PASS_PREFERRED_SUBTITLE_FALLBACK"
end sub

function httpJsonMany(urls as object, timeoutMs as integer, maxParallel as integer) as object
    m.requests.Append(urls)
    if Instr(1, urls[0], "opensubtitles-v3.strem.io") > 0
        if m.mode = "missing" then return [invalid]
        return [{subtitles:[{lang:"pt-pt",url:"https://fixture.invalid/exact.srt"}]}]
    end if
    if m.mode = "neutral" then return [{subtitles:[{lang:"por",url:"https://fixture.invalid/neutral.srt"}]}]
    return [{subtitles:[{lang:"eng",url:"https://fixture.invalid/en.srt"}]}]
end function

function isStr(v as dynamic) as boolean
    return type(v) = "roString" or type(v) = "String"
end function

function sOr(v as dynamic) as string
    if isStr(v) then return v
    return ""
end function
