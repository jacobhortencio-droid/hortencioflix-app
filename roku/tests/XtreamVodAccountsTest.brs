' Real Roku Xtream catalogue orchestration with an entirely offline provider fixture.
sub main()
    m.requests = []
    a = { srv: "https://alpha.invalid", u: "fixtureA", p: "sample", api: "https://alpha.invalid/player_api.php?username=fixtureA&password=sample" }
    b = { srv: "https://beta.invalid", u: "fixtureB", p: "sample", api: "https://beta.invalid/player_api.php?username=fixtureB&password=sample" }
    aResult = loadDirectXtreamAccount(a, a.srv + "/get.php", fetchFixture)
    if not aResult.ok or not aResult.partial or aResult.total <> 2 then stop
    if aResult.groups[0].title <> "Filmes · Seleção" or aResult.groups[1].title <> "Séries · Seleção" then stop
    if aResult.groups[0].channels[0].name <> "Filme Alpha" then stop
    if aResult.groups[0].channels[0].vodId <> "91" then stop
    samples = []
    for i = 0 to 39
        samples.Push({ name: "Title " + i.ToStr(), directKey: i.ToStr() })
    end for
    sampled = directHomeSample(samples, ["37", "39"], [])
    if sampled.Count() <> 22 or sampled[20].directKey <> "37" or sampled[21].directKey <> "39" then stop
    if directHomeSample(samples, [], []).Count() <> 20 then stop
    if directHomeSample(samples, [], invalid).Count() <> 0 then stop
    if directHomeSample([{name:"XXX test",directKey:"x"},{name:"Safe",directKey:"y"}], ["x"], ["xxx"]).Count() <> 1 then stop
    directory = directDirectoryFields({
        get_vod_categories: { ok: true, data: [{ category_id: "7", category_name: "Drama" }, { category_id: "7", category_name: "Duplicate" }, { category_id: "bad", category_name: "Bad" }] },
        get_series_categories: { ok: true, data: [{ category_id: "7", category_name: "Comédia" }] }
    })
    if not directory.ok or directory.partial or directory.groups.Count() <> 2 then stop
    if directory.groups[0].directoryId <> "7" or directory.groups[0].mediaType <> "movie" or directory.groups[0].channels <> invalid then stop
    if directory.groups[1].mediaType <> "series" then stop
    restricted = directDirectoryFields({ get_vod_categories: { ok: false, forbidden: true } })
    if restricted.ok or not restricted.forbidden then stop
    category = directCategoryFields([
        { stream_id: 91, name: "Filme Alpha", category_id: "7", container_extension: "mp4" },
        { stream_id: 92, name: "Wrong category", category_id: "8", container_extension: "mp4" },
        { stream_id: 91, name: "Duplicate", category_id: "7" }
    ], a, "movie", "7", "Drama")
    if not category.ok or not category.partial or category.channels.Count() <> 1 then stop
    if category.channels[0].vodId <> "91" or category.channels[0].url <> a.srv + "/movie/fixtureA/sample/91.mp4" then stop
    if not directCategoryFields([], a, "series", "7", "Comédia").ok then stop
    if directCategoryFields({}, a, "movie", "7", "Drama").ok then stop
    detail = directFilmMetaFields({ info: { plot: "Sinopse do fornecedor", backdrop_path: ["https://example.invalid/art.jpg"] } })
    if not detail.ok or detail.plot <> "Sinopse do fornecedor" or detail.backdrop <> "https://example.invalid/art.jpg" then stop
    if directFilmMetaFields({ info: { backdrop: "file:///tmp/fake" } }).ok then stop
    if directFilmMetaFields({ info: [] }).ok or directFilmMetaFields(invalid).ok then stop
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
    if not large.partial or m.requests.Count() <> count + 14 or large.count <> 1 then stop

    ' Image report: an aggregate may time out even though a later category has titles.
    wrapped = { srv: "https://slow.invalid", u: "fixture", p: "sample", api: "https://slow.invalid/player_api.php?username=fixture&password=sample" }
    m.waves = []
    m.playlistReads = 0
    restored = loadDirectXtreamAccount(wrapped, wrapped.srv + "/get.php", invalid, batchFixture, fallbackFixture)
    if not restored.ok or not restored.partial or restored.total <> 2 then stop
    if restored.groups[0].channels[0].name <> "Filme encontrado" or restored.groups[1].channels[0].name <> "Série encontrada" then stop
    if restored.groups[0].channels[0].year <> "2026" or restored.groups[0].channels[0].plot <> "Sinopse fornecida" then stop
    if restored.groups[1].channels[0].year <> invalid or restored.groups[1].channels[0].plot <> invalid then stop
    if m.waves.Count() <> 4 or m.waves[0].actions.Count() <> 2 or m.waves[1].actions.Count() <> 2 then stop
    if m.waves[0].timeout <> 6000 or m.waves[1].timeout <> 8000 or m.waves[2].timeout <> 11000 then stop
    if m.waves[2].actions.Count() <> 9 or m.playlistReads <> 0 then stop

    missingApi = { srv: "https://playlist.invalid", u: "fixture", p: "sample", api: "https://playlist.invalid/player_api.php?username=fixture&password=sample" }
    playlist = loadDirectXtreamAccount(missingApi, missingApi.srv + "/get.php", invalid, batchFixture, fallbackFixture)
    if not playlist.ok or not playlist.partial or playlist.total <> 2 or m.playlistReads <> 1 then stop
    if playlist.groups[0].channels[0].name <> "Filme M3U" or playlist.groups[1].channels[0].name <> "Série M3U" then stop
    if playlist.groups.Count() <> 2 then stop
    denied = loadDirectXtreamAccount(expired, expired.srv + "/get.php", invalid, batchFixture, fallbackFixture)
    if denied.forbidden <> true or m.playlistReads <> 1 then stop
    limited = { srv: "https://limited.invalid", u: "fixture", p: "sample", api: "https://limited.invalid/player_api.php?username=fixture&password=sample" }
    throttled = loadDirectXtreamAccount(limited, limited.srv + "/get.php", invalid, batchFixture, fallbackFixture)
    if throttled.limited <> true or m.playlistReads <> 1 then stop
    check = directReply({ code: 200, ok: true, body: "{""user_info"":{""auth"":""0"",""status"":""Expired""}}" })
    if not check.forbidden then stop
    check = directReply({ code: 200, ok: true, body: "{""user_info"":{""auth"":false}}" })
    if not check.forbidden then stop
    check = directReply({ code: 200, ok: true, body: "<html>Sem catálogo</html>" })
    if check.ok then stop
    check = directReply({ code: 503, ok: false, body: "" })
    if check.ok or directStop(check) then stop

    first = { id: 81, episode_num: 1, title: "Primeiro" }
    second = { id: 82, episode: 2, season: 2, title: "Segundo" }
    grouped = directXtreamEpisodes(a, { "0": [first] })
    flat = directXtreamEpisodes(b, [second, first, second, { id: "x", episode: 1 }])
    if not grouped.ok or not flat.ok or flat.channels.Count() <> 2 then stop
    if grouped.channels[0].marker <> "T0E1" or flat.channels[0].marker <> "T1E1" or flat.channels[1].marker <> "T2E2" then stop
    if grouped.channels[0].url <> a.srv + "/series/fixtureA/sample/81.mp4" then stop
    if flat.channels[0].url <> b.srv + "/series/fixtureB/sample/81.mp4" then stop
    if directXtreamEpisodes(a, invalid).ok or directXtreamEpisodes(a, []).ok then stop
    hits = directSearchCategoryFields([
        { stream_id: 901, category_id: "7", name: "Coração Azul", container_extension: "mp4" }
        { stream_id: 902, category_id: "7", name: "Outro filme", container_extension: "mp4" }
        { stream_id: 903, category_id: "8", name: "Coração Azul", container_extension: "mp4" }
        { stream_id: 904, category_id: "7", name: "Coração adulto", container_extension: "mp4" }
        { stream_id: 901, category_id: "7", name: "Coração Azul", container_extension: "mp4" }
    ], a, "movie", "7", "Drama", "coracao", ["adulto"])
    if not hits.ok or hits.partial <> true or hits.channels.Count() <> 1 then stop
    if hits.channels[0].vodId <> "901" then stop
    emptyHits = directSearchCategoryFields([{stream_id: 1, category_id:"7", name:"Outro"}], a, "movie", "7", "Drama", "matrix", [])
    if not emptyHits.ok or emptyHits.partial = true or emptyHits.channels.Count() <> 0 then stop
    if directSearchCategoryFields([], a, "movie", "7", "Adulto", "matrix", ["adulto"]).ok then stop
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
        for i = 33 to 49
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

function batchFixture(account as object, listUrl as string, actions as object, timeout as integer) as object
    m.waves.Push({ actions: actions, timeout: timeout })
    out = {}
    for each action in actions
        reply = { ok: false }
        if account.srv = "https://expired.invalid"
            reply = { ok: false, forbidden: true }
        else if account.srv = "https://limited.invalid"
            reply = { ok: false, limited: true }
        else if account.srv = "https://slow.invalid"
            if Instr(1, action, "_categories") > 0
                categories = []
                for i = 1 to 9
                    categories.Push({ category_id: i, category_name: "Categoria " + i.ToStr() })
                end for
                reply = { ok: true, data: categories }
            else if Instr(1, action, "&category_id=") > 0
                reply = { ok: true, data: [] }
                if action = "get_vod_streams&category_id=7" then reply.data = [{ stream_id: 77, name: "Filme encontrado", year: 2026, plot: "Sinopse fornecida" }]
                if action = "get_series&category_id=8" then reply.data = [{ series_id: 88, name: "Série encontrada", year: "fake" }]
                if action = "get_series&category_id=9" then reply = { ok: false }
            end if
        end if
        out[action] = reply
    end for
    return out
end function

function fallbackFixture(url as string) as object
    m.playlistReads = m.playlistReads + 1
    if url <> "https://playlist.invalid/get.php" then return { ok: false }
    lf = Chr(10)
    body = "#EXTM3U" + lf
    body = body + "#EXTINF:-1,Canal ao vivo" + lf + "https://playlist.invalid/live/u/p/1.ts" + lf
    body = body + "#EXTINF:-1,Filme M3U" + lf + "https://playlist.invalid/movie/u/p/2.mp4" + lf
    body = body + "#EXTINF:-1,Série M3U S01E01" + lf + "https://playlist.invalid/series/u/p/3.mp4" + lf
    result = parseM3uBody(body, url, true)
    result.partial = true
    return result
end function
