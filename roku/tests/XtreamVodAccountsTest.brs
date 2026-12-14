' Real Roku Xtream catalogue orchestration with an entirely offline provider fixture.
sub main()
    m.requests = []
    a = { srv: "https://alpha.invalid", u: "fixtureA", p: "sample", api: "https://alpha.invalid/player_api.php?username=fixtureA&password=sample" }
    b = { srv: "https://beta.invalid", u: "fixtureB", p: "sample", api: "https://beta.invalid/player_api.php?username=fixtureB&password=sample" }
    aResult = loadDirectXtreamAccount(a, a.srv + "/get.php", fetchFixture)
    if not aResult.ok or not aResult.partial or aResult.total <> 2 then stop
    if aResult.groups[0].title <> "Filmes · Seleção" or aResult.groups[1].title <> "Séries · Seleção" then stop
    if aResult.groups[0].channels[0].name <> "Filme Alpha" then stop
    if aResult.groups[0].channels[0].url <> a.srv + "/movie/fixtureA/sample/91.mp4" then stop
    if aResult.groups[1].channels[0].seriesId <> "72" then stop
    if aResult.groups[1].channels[0].url <> "" then stop
    bResult = loadDirectXtreamAccount(b, b.srv + "/get.php", fetchFixture)
    if not bResult.ok or bResult.partial or bResult.total <> 2 then stop
    if bResult.groups[0].channels[0].url <> b.srv + "/movie/fixtureB/sample/91.mp4" then stop
    if bResult.groups[1].channels[0].name <> "Série Beta" then stop
    seenFallbackA = false
    for each call in m.requests
        if Instr(1, call.url, a.srv + "/") = 1 and Instr(1, call.url, "&category_id=") > 0
            seenFallbackA = true
            if call.timeout <> 6500 then stop
        end if
        if Instr(1, call.url, b.srv + "/") = 1 and Instr(1, call.url, "&category_id=") > 0 then stop
    end for
    if not seenFallbackA then stop
    expired = { srv: "https://expired.invalid", u: "fixture", p: "sample", api: "https://expired.invalid/player_api.php?username=fixture&password=sample" }
    count = m.requests.Count()
    authResult = loadDirectXtreamAccount(expired, expired.srv + "/get.php", fetchFixture)
    if authResult.ok or m.requests.Count() <> count + 1 then stop
    revoked = { srv: "https://revoked.invalid", u: "fixture", p: "sample", api: "https://revoked.invalid/player_api.php?username=fixture&password=sample" }
    deniedAfterFilm = loadDirectXtreamAccount(revoked, revoked.srv + "/get.php", fetchFixture)
    if deniedAfterFilm.ok or deniedAfterFilm.groups <> invalid then stop
    crowded = { srv: "https://crowded.invalid", u: "fixture", p: "sample", api: "https://crowded.invalid/player_api.php?username=fixture&password=sample" }
    count = m.requests.Count()
    large = loadDirectXtreamType(crowded, crowded.srv + "/get.php", "movie", fetchFixture)
    if not large.partial or m.requests.Count() <> count + 6 or large.count <> 1 then stop

    first = { id: 81, episode_num: 1, title: "Primeiro" }
    second = { id: 82, episode: 2, season: 2, title: "Segundo" }
    grouped = directXtreamEpisodes(a, { "0": [first] })
    flat = directXtreamEpisodes(b, [second, first, second, { id: "x", episode: 1 }])
    if not grouped.ok or not flat.ok or flat.channels.Count() <> 2 then stop
    if grouped.channels[0].marker <> "T0E1" or flat.channels[0].marker <> "T1E1" or flat.channels[1].marker <> "T2E2" then stop
    if grouped.channels[0].url <> a.srv + "/series/fixtureA/sample/81.mp4" then stop
    if flat.channels[0].url <> b.srv + "/series/fixtureB/sample/81.mp4" then stop
    if directXtreamEpisodes(a, invalid).ok or directXtreamEpisodes(a, []).ok then stop
    print "PASS_XTREAM_VOD_ACCOUNTS"
end sub

function sOr(value as dynamic) as string
    if type(value) = "roString" or type(value) = "String" then return value
    return ""
end function

function fetchFixture(account as object, listUrl as string, action as string, timeout as integer, attempts as integer) as object
    url = account.api + "&action=" + action
    m.requests.Push({ url: url, timeout: timeout })
    if Instr(1, url, "expired.invalid") > 0 then return { ok: false, forbidden: true, error: "Conta expirada." }
    if Instr(1, url, "revoked.invalid") > 0 and action = "get_series" then return { ok: false, forbidden: true, error: "Conta revogada." }
    if Instr(1, url, "crowded.invalid") > 0 and action = "get_vod_streams" then return { ok: false, oversized: true }
    categories = [{ category_id: 31, category_name: "Seleção" }]
    if Instr(1, url, "alpha.invalid") > 0 then categories.Push({ category_id: 32, category_name: "Indisponível" })
    if Instr(1, url, "crowded.invalid") > 0
        for i = 33 to 38
            categories.Push({ category_id: i, category_name: "Categoria " + i.ToStr() })
        end for
    end if
    if Instr(1, url, "_categories") > 0 then return { ok: true, data: categories }
    if Instr(1, url, "&category_id=32") > 0 then return { ok: false }
    label = "Alpha"
    if Instr(1, url, "beta.invalid") > 0 or Instr(1, url, "revoked.invalid") > 0 then label = "Beta"
    if label = "Alpha" and Instr(1, url, "&category_id=") = 0 then return { ok: true, data: [] }
    if Instr(1, url, "get_vod_streams") > 0 then return { ok: true, data: [{ stream_id: 91, name: "Filme " + label }] }
    return { ok: true, data: [{ series_id: 72, name: "Série " + label }] }
end function
