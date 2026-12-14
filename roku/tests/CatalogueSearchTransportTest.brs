' Exercise the real loadSearch with deterministic network responses.
sub main()
    m.transportCount = 0
    m.manifests = {}
    res = loadSearch([], "Matrix")
    if res.scope <> "unconfigured" or m.transportCount <> 0 then stop
    res = loadSearch(["https://missing.invalid"], "x")
    if m.transportCount <> 0 or res.rows.Count() <> 0 then stop

    a = "https://first.invalid"
    b = "https://second.invalid"
    m.manifests[a] = { name: "First", catalogs: [{ id: "movies", type: "movie", extraSupported: ["search"] }] }
    m.manifests[b] = { name: "Second", catalogs: [{ id: "series", type: "series", extraSupported: ["search"] }] }
    m.mode = "partial"
    res = loadSearch([a, b], " Matrix ")
    if not res.ok or not res.incomplete or res.scope <> "partial" or res.rows.Count() <> 1 then stop
    if res.rows[0].items[0].name <> "Matrix" or m.lastUrls.Count() <> 2 then stop
    if m.lastUrls[0] <> a + "/catalog/movie/movies/search=Matrix.json" then stop
    if catalogueSearchRows(res, "series").count <> 0 then stop

    m.mode = "empty"
    res = loadSearch([a, b], "Matrix")
    if not res.ok or res.incomplete or res.rows.Count() <> 0 or res.scope <> "complete" then stop
    m.mode = "invalid"
    res = loadSearch([a, b], "Matrix")
    if res.ok or not res.incomplete then stop
    m.manifests[b] = { catalogs: [{ id: "series", type: "series" }] }
    res = loadSearch([b], "Matrix")
    if res.scope <> "unsupported" then stop

    entries = []
    for i = 1 to 33
        entries.Push({ id: i.ToStr(), type: "movie", extraSupported: ["search"] })
    end for
    m.manifests[a] = { catalogs: entries }
    m.mode = "empty"
    res = loadSearch([a], "Matrix")
    if m.lastUrls.Count() <> 30 or res.scope <> "partial" or not res.limited then stop
    addons = []
    for i = 1 to 15
        name = "https://addon" + i.ToStr() + ".invalid"
        addons.Push(name)
        m.manifests[name] = { catalogs: [{ id: "movies", type: "movie", extraSupported: ["search"] }] }
    end for
    res = loadSearch(addons, "Matrix")
    if m.lastUrls.Count() <> 12 or res.scope <> "partial" or not res.limited then stop
    print "PASS_CATALOGUE_SEARCH_TRANSPORT"
end sub

function httpJsonMany(urls as object, timeoutMs as integer, maxParallel as integer) as object
    if urls.Count() > 0 then m.transportCount = m.transportCount + 1
    m.lastUrls = urls
    out = []
    for i = 0 to urls.Count() - 1
        if m.mode = "empty"
            out.Push({ metas: [] })
        else if m.mode = "partial" and i = 0
            out.Push({ metas: [invalid, { id: "42", type: "movie", name: "Matrix" }] })
        else
            out.Push(invalid)
        end if
    end for
    return out
end function

function isStr(value as dynamic) as boolean
    return type(value) = "roString" or type(value) = "String"
end function

function sOr(value as dynamic) as string
    if isStr(value) then return value
    return ""
end function

function urlEscape(value as string) as string
    return value
end function
