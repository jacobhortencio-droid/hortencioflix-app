' Cliente do protocolo de add-ons do Stremio + legendas + listas M3U
' Corre numa thread separada (Task) para não bloquear a interface.

sub init_x()
    m.top.functionName = "executeTask"
end sub
sub init()
    try
        init_x()
    catch e
        reportCrash("AddonTask.init", e)
    end try
end sub

sub run_x()
    req = m.top.request
    m.manifests = {}
    if req.manifests <> invalid then m.manifests = req.manifests
    kind = req.kind
    res = { ok: false }
    if kind = "speedtest"
        res = speedTest()
    else if kind = "home"
        res = loadHome(req.addons)
    else if kind = "meta"
        res = loadMeta(req.addons, req.type, req.id)
    else if kind = "recommend"
        res = loadRecommend(req)
    else if kind = "translate"
        res = loadTranslation(req)
    else if kind = "collection"
        res = loadCollection(req)
    else if kind = "translateSeason"
        res = loadSeasonTranslation(req)
    else if kind = "streams"
        res = loadStreams(req.addons, req.type, req.id, req)
    else if kind = "search"
        res = loadSearch(req.addons, req.query)
    else if kind = "subtitles"
        res = loadSubtitles(req.addons, req.type, req.id, req.langs, req.preferredLangs)
    else if kind = "dlsubs"
        res = downloadSubtitles(req.items)
    else if kind = "m3u"
        res = loadM3u(req.url)
    else if kind = "directvod"
        res = loadM3u(req.url, true)
    else if kind = "directepisodes"
        res = loadDirectEpisodes(req.url, req.seriesId)
    else if kind = "directfilmmeta"
        res = loadDirectFilmMeta(req.url, req.vodId)
    else if kind = "directcategories"
        res = loadDirectDirectory(req.url)
    else if kind = "directcategory" or kind = "directhomecategory"
        res = loadDirectCategory(req.url, req.mediaType, req.categoryId, req.categoryTitle)
    else if kind = "directsearchcategory"
        res = loadDirectSearchCategory(req.url, req.mediaType, req.categoryId, req.categoryTitle, req.query, req.blockedTerms)
    else if kind = "segments"
        res = loadSegments(req.id, req.type)
    else if kind = "probe"
        res = probeUrl(req.url, req.headers)
    else if kind = "cloudsync"
        res = cloudSyncPost(sOr(req.url), sOr(req.body), sOr(req.token))
    else if kind = "race"
        res = raceSources(req.cands, sOr(req.mtype), req.strict = true)
    else if kind = "shiftsub"
        res = shiftSubtitle(req.src, req.ms)
    else if kind = "torbox"
        res = loadTorbox(req.key)
    else if kind = "catalogurl"
        res = loadCatalogUrl(req.url, req.exclude)
    else if kind = "json"
        d = httpJson(req.url)
        res = { ok: d <> invalid, data: d }
    else if kind = "calendar"
        res = loadCalendar(req.items)
    else if kind = "person"
        res = loadPerson(req.name, req.tmdbKey, req.addons)
        if res.source = "search" and sOr(req.traktId) <> ""
            tr = loadPersonTrakt(req.name, sOr(req.traktId))
            if tr.ok then res = tr
        end if
    else if kind = "epgxtream"
        res = loadXtreamEpg(req.url)
    else if kind = "epgxml"
        res = loadXmlEpg(req.url, req.ids, req.archiveIds)
    else if kind = "alive"
        res = { ok: true, alive: httpAliveMany(req.urls, 25000, 12) }
    else if kind = "tvsources"
        res = loadTvSources(req.addons)
    else if kind = "tvcatalog"
        res = loadTvCatalog(req.url)
    else if kind = "tbqueue"
        res = tbQueue(sOr(req.key), sOr(req.hash))
    else if kind = "tbcheck"
        res = tbCheck(sOr(req.key), req.hashes)
    else if kind = "tbme"
        d = httpJsonAuth("https://api.torbox.app/v1/api/user/me?settings=false", { "Authorization": "Bearer " + sOr(req.key) }, 15000)
        res = { ok: d <> invalid, data: d }
    else if kind = "subfind"
        res = findSubsByTitle(req.addons, req.title, req.langs, req.preferredLangs)
    end if
    if kind = "directvod" and res.ok
        res.sourceKey = directTaskKey("source:" + sOr(req.url))
        estimate = 0
        for each g in res.groups
            estimate = estimate + 512 + 2 * Len(sOr(g.title))
            for each item in g.channels
                directIndexCatalogItem(item, sOr(g.title))
                ' Conservative estimate for the single in-memory cache; nested M3U episodes count too.
                estimate = estimate + directCacheUnits(item)
                if type(item.directEpisodes) = "roArray"
                    for each ep in item.directEpisodes
                        estimate = estimate + directCacheUnits(ep)
                        if estimate > 10000000 then exit for
                    end for
                end if
            end for
        end for
        res.cacheEstimate = estimate
    else if kind = "directcategories" and res.ok
        res.sourceKey = directTaskKey("source:" + sOr(req.url))
    else if (kind = "directcategory" or kind = "directhomecategory") and res.ok
        res.sourceKey = directTaskKey("source:" + sOr(req.url))
        for each item in res.channels
            directIndexCatalogItem(item, sOr(req.categoryTitle))
        end for
        if kind = "directhomecategory" then res.channels = directHomeSample(res.channels, req.resumeKeys, req.blockedTerms)
    else if kind = "directsearchcategory" and res.ok
        res.sourceKey = directTaskKey("source:" + sOr(req.url))
        for each item in res.channels
            directIndexCatalogItem(item, sOr(req.categoryTitle))
            item.searchGroup = sOr(req.categoryTitle)
        end for
    else if kind = "directepisodes" and res.ok
        directIndexEpisodes(res.channels)
    end if
    res.kind = kind
    res.manifests = m.manifests
    m.top.result = res
end sub
sub directIndexCatalogItem(item as object, group as string)
    if item.seriesId <> invalid
        item.directKey = directTaskKey("series:" + sOr(item.seriesId))
    else if type(item.directEpisodes) = "roArray"
        item.directKey = directTaskKey("series:" + group + Chr(10) + sOr(item.name))
        directIndexEpisodes(item.directEpisodes)
    else
        item.directKey = directTaskKey("video:" + sOr(item.url))
    end if
end sub

function directCacheUnits(item as object) as integer
    return 512 + 2 * (Len(sOr(item.name)) + Len(sOr(item.url)) + Len(sOr(item.logo)) + Len(sOr(item.backdrop)) + Len(sOr(item.plot)) + Len(sOr(item.directKey)) + Len(sOr(item.seriesId)))
end function

sub executeTask()
    try
        run_x()
    catch e
        reportCrash("AddonTask.run", e)
        ' devolve sempre uma resposta, para quem espera (ex.: o leitor) não ficar preso
        kind = ""
        if m.top.request <> invalid and m.top.request.kind <> invalid then kind = m.top.request.kind
        m.top.result = { ok: false, kind: kind, error: "erro interno", streams: [], subtitles: [], tracks: [] }
    end try
end sub

' Só codifica ids com caracteres problemáticos (mantém "tt123:1:2" como está)
function pathId(id as string) as string
    for each c in [" ", "/", "?", "#", "%", "&"]
        if Instr(1, id, c) > 0 then return urlEscape(id)
    end for
    return id
end function

' ---------- Manifestos ----------

sub ensureManifests(addons as object)
    missing = []
    urls = []
    for each base in addons
        if not m.manifests.DoesExist(base)
            missing.Push(base)
            urls.Push(base + "/manifest.json")
        end if
    end for
    if urls.Count() = 0 then return
    data = httpJsonMany(urls, 15000, 8)
    for i = 0 to missing.Count() - 1
        if data[i] <> invalid then m.manifests[missing[i]] = data[i]
    end for
end sub

function getManifest(base as string) as dynamic
    if m.manifests.DoesExist(base) then return m.manifests[base]
    return invalid
end function

function listMatch(list as dynamic, value as string, isPrefix as boolean) as boolean
    if list = invalid or type(list) <> "roArray" or list.Count() = 0 then return true
    for each p in list
        if isStr(p)
            if isPrefix
                if Left(value, Len(p)) = p then return true
            else if p = value
                return true
            end if
        end if
    end for
    return false
end function

function addonSupports(man as dynamic, resource as string, mtype as string, id as string) as boolean
    if man = invalid or man.resources = invalid then return false
    for each r in man.resources
        name = invalid
        types = man.types
        prefixes = man.idPrefixes
        if isStr(r)
            name = r
        else if type(r) = "roAssociativeArray"
            name = r.name
            if r.types <> invalid then types = r.types
            if r.idPrefixes <> invalid then prefixes = r.idPrefixes
        end if
        if isStr(name) and name = resource
            return listMatch(types, mtype, false) and listMatch(prefixes, id, true)
        end if
    end for
    return false
end function

function supportingAddons(addons as object, resource as string, mtype as string, id as string) as object
    ensureManifests(addons)
    out = []
    for each base in addons
        if addonSupports(getManifest(base), resource, mtype, id) then out.Push(base)
    end for
    return out
end function

function catalogNeedsExtra(cat as object) as boolean
    if cat.extraRequired <> invalid and type(cat.extraRequired) = "roArray" and cat.extraRequired.Count() > 0 then return true
    if cat.extra <> invalid and type(cat.extra) = "roArray"
        for each e in cat.extra
            if type(e) = "roAssociativeArray" and e.isRequired <> invalid
                if type(e.isRequired) = "roBoolean" or type(e.isRequired) = "Boolean"
                    if e.isRequired then return true
                end if
            end if
        end for
    end if
    return false
end function

function typeLabel(t as string) as string
    if t = "movie" then return "Filmes"
    if t = "series" then return "Séries"
    if t = "tv" then return "TV"
    if t = "channel" then return "Canais"
    if t = "other" then return "Outros"
    return t
end function

function metasToItems(data as dynamic, limit as integer) as object
    items = []
    if data = invalid or data.metas = invalid or type(data.metas) <> "roArray" then return items
    for each mt in data.metas
        if items.Count() >= limit then exit for
        if type(mt) = "roAssociativeArray" and isStr(mt.id) and isStr(mt.type)
            info = ""
            if mt.releaseInfo <> invalid then info = mt.releaseInfo.ToStr()
            if mt.imdbRating <> invalid
                if info <> "" then info = info + "   ·   "
                info = info + "IMDb " + mt.imdbRating.ToStr()
            end if
            if mt.genres <> invalid and type(mt.genres) = "roArray"
                gs = ""
                n = 0
                for each g in mt.genres
                    if isStr(g) and n < 3
                        if gs <> "" then gs = gs + ", "
                        gs = gs + g
                        n = n + 1
                    end if
                end for
                if gs <> ""
                    if info <> "" then info = info + "   ·   "
                    info = info + gs
                end if
            end if
            rating = 0.0
            if mt.imdbRating <> invalid then rating = Val(mt.imdbRating.ToStr())
            items.Push({ id: mt.id, type: mt.type, name: sOr(mt.name), poster: sOr(mt.poster), videoId: "", progress: 0.0, bg: sOr(mt.background), logo: sOr(mt.logo), desc: sOr(mt.description), info: info, rating: rating })
        end if
    end for
    return items
end function

' ---------- Catálogos / metadados / pesquisa ----------

function loadHome(addons as object) as object
    ensureManifests(addons)
    jobs = []
    first = true
    for each base in addons
        man = getManifest(base)
        if man <> invalid and man.catalogs <> invalid and type(man.catalogs) = "roArray"
            for each cat in man.catalogs
                if jobs.Count() >= 30 then exit for
                if isStr(cat.type) and isStr(cat.id) and not catalogNeedsExtra(cat)
                    catName = cat.id
                    if isStr(cat.name) then catName = cat.name
                    title = catName + " · " + typeLabel(cat.type)
                    if not first and isStr(man.name) then title = man.name + " — " + title
                    jobs.Push({ title: title, url: base + "/catalog/" + cat.type + "/" + pathId(cat.id) + ".json" })
                end if
            end for
            first = false
        end if
    end for
    urls = []
    for each j in jobs
        urls.Push(j.url)
    end for
    data = httpJsonMany(urls, 25000, 6)
    rows = []
    for i = 0 to jobs.Count() - 1
        items = metasToItems(data[i], 40)
        if items.Count() > 0
            ' Never put the raw URL in home_rows.json: add-on URLs can contain credentials.
            shelfKey = directTaskKey("home-catalog:" + jobs[i].url)
            rows.Push({ title: jobs[i].title, shelfKey: shelfKey, items: items })
        end if
    end for
    return { ok: rows.Count() > 0, rows: rows }
end function

function loadMeta(addons as object, mtype as string, id as string) as object
    bases = supportingAddons(addons, "meta", mtype, id)
    urls = []
    for each b in bases
        urls.Push(b + "/meta/" + mtype + "/" + pathId(id) + ".json")
    end for
    data = httpJsonMany(urls, 20000, 4)
    for each d in data
        if d <> invalid and d.meta <> invalid then return { ok: true, meta: d.meta }
    end for
    return { ok: false }
end function

function loadSearch(addons as object, query as string) as object
    query = catalogueSearchText(query)
    if Len(query) < 2 then return { ok: true, rows: [] }
    selectedAddons = []
    for each addon in addons
        if selectedAddons.Count() >= 12 then exit for
        selectedAddons.Push(addon)
    end for
    ensureManifests(selectedAddons)
    jobs = []
    limited = selectedAddons.Count() < addons.Count()
    uncertain = limited
    q = urlEscape(query)
    for each base in selectedAddons
        if jobs.Count() >= 30
            limited = true
            uncertain = true
            exit for
        end if
        man = getManifest(base)
        if type(man) <> "roAssociativeArray" then uncertain = true
        if type(man) = "roAssociativeArray" and type(man.catalogs) = "roArray"
            for each cat in man.catalogs
                if catalogueAllowsSearch(cat)
                    if jobs.Count() >= 30
                        limited = true
                        uncertain = true
                        exit for
                    end if
                    title = typeLabel(cat.type)
                    if isStr(man.name) then title = title + " · " + man.name
                    jobs.Push({ title: title, url: base + "/catalog/" + cat.type + "/" + pathId(cat.id) + "/search=" + q + ".json" })
                end if
            end for
        end if
    end for
    urls = []
    for each j in jobs
        urls.Push(j.url)
    end for
    data = httpJsonMany(urls, 25000, 6)
    rows = []
    answered = 0
    for i = 0 to jobs.Count() - 1
        response = data[i]
        if type(response) = "roAssociativeArray" and type(response.metas) = "roArray"
            answered = answered + 1
            items = metasToItems(response, 40)
            if items.Count() > 0 then rows.Push({ title: jobs[i].title, items: items })
        end if
    end for
    scope = catalogueSearchScope(addons.Count(), jobs.Count(), answered, uncertain)
    incomplete = scope = "partial"
    return { ok: rows.Count() > 0 or not incomplete, incomplete: incomplete, scope: scope, limited: limited, rows: rows }
end function

' ---------- Fontes (streams) ----------

function streamQuality(s as string) as integer
    t = LCase(s)
    if Instr(1, t, "2160p") > 0 or Instr(1, t, "4k") > 0 or Instr(1, t, "uhd") > 0 then return 2160
    if Instr(1, t, "1440p") > 0 then return 1440
    if Instr(1, t, "1080p") > 0 then return 1080
    if Instr(1, t, "720p") > 0 then return 720
    if Instr(1, t, "576p") > 0 or Instr(1, t, "480p") > 0 then return 480
    return 0
end function

' A fonte cabe nas capacidades desta Roku? (4K, HEVC, Dolby Vision, AV1, DTS, TrueHD)
function compatible(s as string, q as integer, caps as dynamic, rxs as object) as boolean
    if caps = invalid or caps.known <> true then return true
    if q >= 2160 and caps.uhd <> true then return false
    if rxs.hevc.IsMatch(s)
        if caps.hevc <> true then return false
        if rxs.tenbit.IsMatch(s) and caps.hevc10 <> true then return false
    end if
    if rxs.av1.IsMatch(s) and caps.av1 <> true then return false
    if rxs.dv.IsMatch(s) and not rxs.hdr.IsMatch(s) and caps.dv <> true then return false
    if rxs.dts.IsMatch(s) and caps.dts <> true then return false
    if rxs.truehd.IsMatch(s) and caps.truehd <> true then return false
    return true
end function

' Fontes que a Roku muitas vezes não lê: Dolby Vision sem HDR (perfil 5), AV1, 3D
function streamRisky(s as string) as boolean
    t = LCase(s)
    if Instr(1, t, "av1") > 0 or Instr(1, t, " 3d") > 0 or Instr(1, t, ".3d.") > 0 then return true
    dv = Instr(1, t, " dv") > 0 or Instr(1, t, ".dv.") > 0 or Instr(1, t, "dovi") > 0 or Instr(1, t, "dolby vision") > 0 or Instr(1, t, "dolbyvision") > 0
    hdr = Instr(1, t, "hdr") > 0
    return dv and not hdr
end function

function langMatch(s as string, tokens as object) as boolean
    if tokens.Count() = 0 then return false
    t = LCase(s)
    for each tk in tokens
        if Instr(1, t, tk) > 0 then return true
    end for
    return false
end function

function langFirst(list as object) as object
    a = []
    b = []
    for each x in list
        if x.lang
            a.Push(x)
        else
            b.Push(x)
        end if
    end for
    a.Append(b)
    return a
end function

function loadStreams(addons as object, mtype as string, id as string, prefs as object) as object
    bases = supportingAddons(addons, "stream", mtype, id)
    data = invalid
    queryComplete = true
    for each b in addons
        manifest = getManifest(b)
        if manifest = invalid or type(manifest.resources) <> "roArray" then queryComplete = false
    end for
    ' Fontes curadas: um só pedido ao teu servidor junta tudo (e confirma no TorBox o que está pronto);
    ' se falhar ou vier vazio, pede a cada add-on como antes
    cur = sOr(prefs.curator)
    if Left(LCase(cur), 8) = "https://" and bases.Count() > 0
        ' os que falharam no servidor nas últimas 24 h vão diretamente, no mesmo lote que o pedido ao servidor
        skip = curSkipRead()
        viaServer = []
        early = []
        for each b in bases
            if skip.DoesExist(curKey(b)) or isLocalAddon(b) then early.Push(b) else viaServer.Push(b)
        end for
        urls = []
        if viaServer.Count() > 0
            cfg = { a: viaServer }
            if sOr(prefs.tbKey) <> "" then cfg.k = prefs.tbKey
            ba = CreateObject("roByteArray")
            ba.FromAsciiString(FormatJson(cfg))
            enc = ba.ToBase64String().Replace("+", "-").Replace("/", "_").Replace("=", "")
            if Right(cur, 1) = "/" then cur = Left(cur, Len(cur) - 1)
            urls.Push(cur + "/" + enc + "/stream/" + mtype + "/" + pathId(id) + ".json")
        end if
        for each b in early
            urls.Push(b + "/stream/" + mtype + "/" + pathId(id) + ".json")
        end for
        got = httpJsonMany(urls, 30000, 8)
        nb = []
        data = []
        failed = []
        off = 0
        if viaServer.Count() > 0
            off = 1
            d0 = invalid
            if got.Count() > 0 then d0 = got[0]
            if d0 <> invalid and type(d0) = "roAssociativeArray" and d0.streams <> invalid and type(d0.streams) = "roArray"
                st = invalid
                if d0.hf <> invalid and type(d0.hf) = "roAssociativeArray" then st = d0.hf.addons
                if st <> invalid and type(st) = "roArray" and st.Count() = viaServer.Count()
                    for fi = 0 to st.Count() - 1
                        if st[fi] = invalid or st[fi].ok <> true then failed.Push(viaServer[fi])
                    end for
                else if d0.streams.Count() = 0
                    failed = viaServer
                else
                    queryComplete = false
                end if
                if d0.streams.Count() > 0
                    nb.Push("curador")
                    data.Push(d0)
                end if
            else
                failed = viaServer
            end if
        end if
        for i = 0 to early.Count() - 1
            nb.Push(early[i])
            if off + i < got.Count() then data.Push(got[off + i]) else data.Push(invalid)
        end for
        if failed.Count() > 0
            curSkipAdd(skip, failed)
            furls = []
            for each b in failed
                furls.Push(b + "/stream/" + mtype + "/" + pathId(id) + ".json")
                nb.Push(b)
            end for
            data.Append(httpJsonMany(furls, 30000, 8))
        end if
        bases = nb
    end if
    if data = invalid
        urls = []
        for each b in bases
            urls.Push(b + "/stream/" + mtype + "/" + pathId(id) + ".json")
        end for
        data = httpJsonMany(urls, 30000, 8)
    end if
    maxQ = 0
    if prefs.maxQ <> invalid then maxQ = prefs.maxQ
    cachedOnly = (prefs.cachedOnly = true)
    hideRisky = (prefs.hideRisky = true)
    hasDebrid = (prefs.hasDebrid = true)
    if prefs.ignoreMax = true then maxQ = 0
    rxAtmos = CreateObject("roRegex", "atmos", "i")
    rxLossless = CreateObject("roRegex", "truehd|dts[ .-]?hd|dts[ .-]?x\b|dts[ .-]?ma\b|\bflac\b|\blpcm\b|\bpcm\b", "i")
    rxSurround = CreateObject("roRegex", "[57]\.1|\b6ch\b|\b8ch\b|ddp?[ .]?[57]|dd\+[ .]?[57]|e-?ac-?3|atmos|truehd|dts", "i")
    rxDeb = CreateObject("roRegex", "\[(TB|RD|AD|PM|DL|OC|ED|PP)\s*[+\-]?", "")
    caps = prefs.caps
    rxs = {
        hevc: CreateObject("roRegex", "(hevc|x265|h\.?265)", "i"),
        dv: CreateObject("roRegex", "(\bdv\b|dovi|dolby ?vision)", "i"),
        hdr: CreateObject("roRegex", "\bhdr", "i"),
        av1: CreateObject("roRegex", "\bav1\b", "i"),
        dts: CreateObject("roRegex", "\bdts", "i"),
        truehd: CreateObject("roRegex", "truehd", "i"),
        tenbit: CreateObject("roRegex", "(10.?bit|hdr|\bdv\b|dovi)", "i")
    }
    stats = invalid
    if prefs.srcStats <> invalid then stats = ParseJson(prefs.srcStats)
    if stats <> invalid then stats.SetModeCaseSensitive()
    dubPref = ""
    if prefs.dubPref <> invalid then dubPref = prefs.dubPref
    badSet = {}
    if prefs.badSrc <> invalid and type(prefs.badSrc) = "roArray"
        for each bk in prefs.badSrc
            if isStr(bk) then badSet[bk] = true
        end for
    end if
    langTokens = []
    if prefs.langTokens <> invalid then langTokens = prefs.langTokens
    good = []
    riskyList = []
    later = []
    skipped = 0
    filtered = 0
    total = 0
    for i = 0 to bases.Count() - 1
        d = data[i]
        man = getManifest(bases[i])
        addonName = bases[i]
        if man <> invalid and isStr(man.name) then addonName = man.name
        if d <> invalid and d.streams <> invalid and type(d.streams) = "roArray"
            for each s in d.streams
                total = total + 1
                if isStr(s.addon) and s.addon <> "" then addonName = s.addon
                if isStr(s.url) and LCase(Left(s.url, 4)) = "http"
                    filename = ""
                    videoSize = 0#
                    headers = []
                    bh = s.behaviorHints
                    if bh <> invalid and type(bh) = "roAssociativeArray"
                        if isStr(bh.filename) then filename = bh.filename
                        videoSize = fltPositiveByteCount(bh.videoSize)
                        if bh.proxyHeaders <> invalid and type(bh.proxyHeaders) = "roAssociativeArray" and bh.proxyHeaders.request <> invalid
                            for each hk in bh.proxyHeaders.request
                                v = bh.proxyHeaders.request[hk]
                                if v <> invalid then headers.Push(hk + ":" + v.ToStr())
                            end for
                        end if
                    end if
                    label = sOr(s.name)
                    detail = sOr(s.title)
                    if detail = "" then detail = sOr(s.description)
                    q = streamQuality(label + " " + detail + " " + filename)
                    uncached = Instr(1, LCase(label), "download]") > 0
                    risky = streamRisky(label + " " + detail + " " + filename) or not compatible(label + " " + detail + " " + filename, q, caps, rxs)
                    dub = audioDub(label + " " + detail + " " + filename)
                    full = label + " " + detail + " " + filename
                    rng = videoRange(full)
                    if videoSize = 0# then videoSize = fltPositiveByteCount(s.bytes)
                    if videoSize > 0# then gb! = videoSize / 1000000000# else gb! = fltSizeGb(full)
                    item = { heavy: false, addon: addonName, name: label, title: detail, url: s.url, filename: filename, headers: headers, q: q, cached: not uncached, risky: risky, debrid: rxDeb.IsMatch(label), dub: dub, range: rng, src: srcKind(full), atmos: rxAtmos.IsMatch(full), lossless: rxLossless.IsMatch(full), surround: rxSurround.IsMatch(full), gb: gb!, lang: langMatch(full, langTokens) or dubMatches(dub, dubPref) }
                    if maxQ > 0 and q > maxQ
                        filtered = filtered + 1
                    else if cachedOnly and uncached
                        filtered = filtered + 1
                    else if hideRisky and risky
                        filtered = filtered + 1
                    else if uncached or badSet.DoesExist(urlKey(s.url)) or statBad(stats, label, q, filename)
                        ' por descarregar, ou fez a Roku fechar a app numa vez anterior: fica para o fim
                        later.Push(item)
                    else if risky
                        riskyList.Push(item)
                    else
                        good.Push(item)
                    end if
                else
                    skipped = skipped + 1
                end if
            end for
        else
            queryComplete = false
        end if
    end for
    ' add-ons que têm falhado (ex.: «⚡ prontas» que dão sempre erro): as fontes deles vão para depois das outras
    badA = {}
    if prefs.badAddons <> invalid and type(prefs.badAddons) = "roArray"
        for each b in prefs.badAddons
            badA[sOr(b)] = true
        end for
    end if
    if badA.Count() > 0
        gOk = []
        gBad = []
        for each x in good
            if badA.DoesExist(sOr(x.addon)) then gBad.Push(x) else gOk.Push(x)
        end for
        good = gOk
        riskyList.Append(gBad)
    end if
    ' dentro de cada grupo, as fontes no idioma preferido vêm primeiro
    good = preferRange(rankDebrid(good, hasDebrid), wantedRange(prefs))
    ' cópias mais pesadas do que a Internet aguenta (ex.: Remux 4K com 15 Mbps) vão para trás: são as que param
    good = fitOrder(good, Int(numOr0(prefs.netKbps)), mtype)
    ' filtros fixados pelo utilizador (ex.: «só Dolby Vision»): essas fontes vão para a frente
    good = fltPinnedFirst(good, prefs.pinFilters, prefs.caps)
    good.Append(rankDebrid(riskyList, hasDebrid))
    good.Append(rankDebrid(later, hasDebrid))
    return { ok: true, streams: good, skipped: skipped, filtered: filtered, total: total, queryComplete: queryComplete }
end function

function urlKey(url as string) as string
    u = LCase(url)
    p = Instr(1, u, "?")
    if p > 0 then u = Left(u, p - 1)
    ba = CreateObject("roByteArray")
    ba.FromAsciiString(u)
    d = CreateObject("roEVPDigest")
    d.Setup("md5")
    return Left(d.Process(ba), 12)
end function

' Gama de imagem: "dvhdr" (DV com HDR10 por baixo), "dv" (só DV, perfil 5), "hdr10p", "hdr10", "hlg" ou "sdr".
' «HDRip» é um formato de cópia, não HDR — por isso não basta procurar «hdr».
function videoRange(s as string) as string
    rxDv = CreateObject("roRegex", "\bdv\b|dovi|dolby[ .-]?vision", "i")
    rxProf = CreateObject("roRegex", "(?:\bdv|dovi|dolby[ .-]?vision)[ .-]?(?:profile[ .-]?|p)([4578])(?:\.\d)?\b", "i")
    rxP = CreateObject("roRegex", "hdr10\+|hdr10plus|hdr10p\b|hdr\+", "i")
    rxH = CreateObject("roRegex", "\bhdr(?:10)?\b|\bhdr[ .-]|\buhd[ .-]?blu-?ray\b|\bpq\b|bt\.?2020", "i")
    rxL = CreateObject("roRegex", "\bhlg\b", "i")
    if rxDv.IsMatch(s)
        mm = rxProf.Match(s)
        if mm.Count() > 1
            if mm[1] = "5" then return "dv"
            if mm[1] = "7" or mm[1] = "8" then return "dvhdr"
        end if
        if rxP.IsMatch(s) or rxH.IsMatch(s) then return "dvhdr"
        return "dv"
    end if
    if rxP.IsMatch(s) then return "hdr10p"
    if rxH.IsMatch(s) then return "hdr10"
    if rxL.IsMatch(s) then return "hlg"
    return "sdr"
end function

' Origem do ficheiro: "remux", "bluray", "web", "hdtv", "cam" ou ""
function srcKind(s as string) as string
    if CreateObject("roRegex", "\bcam(?:-?rip)?\b|\bhd-?cam\b|\bhd-?ts\b|telesync|\btelecine\b|\bhd-?tc\b|\bscreener\b|\bdvd-?scr\b|[ \[(]ts[ \])]|[ \[(]tc[ \])]", "i").IsMatch(s) then return "cam"
    if CreateObject("roRegex", "\bremux\b|\bbdremux\b", "i").IsMatch(s) then return "remux"
    if CreateObject("roRegex", "blu-?ray|\bbd-?rip\b|\bbr-?rip\b|\bbdmux\b|\buhd[ .-]?bd\b", "i").IsMatch(s) then return "bluray"
    if CreateObject("roRegex", "web[ .-]?dl|web-?rip|\bweb\b|\bamzn\b|\bnf\b|\bdsnp\b|\batvp\b|\bhmax\b|\bpcok\b|\bhulu\b", "i").IsMatch(s) then return "web"
    if CreateObject("roRegex", "\bhdtv\b|\bpdtv\b|\btv-?rip\b", "i").IsMatch(s) then return "hdtv"
    return ""
end function

' A imagem que a preferência pede: "auto" = o melhor que esta TV mostra
function wantedRange(prefs as object) as string
    pref = "auto"
    if prefs.rangePref <> invalid then pref = prefs.rangePref
    if pref = "dv" or pref = "hdr" or pref = "sdr" then return pref
    if pref = "off" then return ""
    caps = prefs.caps
    if caps = invalid or caps.known <> true then return ""
    if caps.dv = true then return "dv"
    if caps.hdr = true then return "hdr"
    return "sdr"
end function

function rangeMatches(r as string, want as string, caps as dynamic) as boolean
    if want = "dv" then return r = "dv" or r = "dvhdr"
    if want = "hdr" then return r = "hdr10" or r = "hdr10p" or r = "hlg" or r = "dvhdr"
    if want = "sdr" then return r = "sdr"
    return false
end function

' Dentro de cada qualidade, as fontes com a imagem desejada passam à frente (não troca 4K por 1080p)
function preferRange(list as object, want as string) as object
    if want = "" or list.Count() < 2 then return list
    byQ = {}
    order = []
    for each x in list
        k = Int(numOr0(x.q)).ToStr()
        if not byQ.DoesExist(k)
            byQ[k] = { a: [], b: [] }
        end if
        if rangeMatches(sOr(x.range), want, invalid)
            byQ[k].a.Push(x)
        else
            byQ[k].b.Push(x)
        end if
        order.Push(k)
    end for
    for each k in byQ
        byQ[k].a.Append(byQ[k].b)
        byQ[k].i = 0
    end for
    out = []
    for each k in order
        g = byQ[k]
        out.Push(g.a[g.i])
        g.i = g.i + 1
    end for
    return out
end function

function numOr0(v as dynamic) as float
    if v = invalid then return 0
    return v
end function

' Língua do áudio: "br" (dublado PT-BR), "pt" (dobrado PT-PT), "por" (português sem variante) ou ""
function audioDub(s as string) as string
    rxBr = CreateObject("roRegex", "dublad|pt-?br|\bbr[ .-]?dub|\bnacional\b|brazil|brasil|\bpob\b|🇧🇷", "i")
    if rxBr.IsMatch(s) then return "br"
    rxPt = CreateObject("roRegex", "pt-?pt\b|\bportugal\b|dobrad|europeu|🇵🇹", "i")
    if rxPt.IsMatch(s) then return "pt"
    rxSubs = CreateObject("roRegex", "(legendad\w*|\bleg\b|subtitles?|\bsubs?\b)[ .:_-]*(pt(-?br|-?pt)?|por\w*|portugu\w*)?", "i")
    rxPor = CreateObject("roRegex", "portugu|\bpor\b|\bpt\b", "i")
    if rxPor.IsMatch(rxSubs.ReplaceAll(s, " ")) then return "por"
    return ""
end function

function dubMatches(dub as string, pref as string) as boolean
    if pref = "" or pref = "off" or dub = "" then return false
    ' «any»: qualquer áudio em português (Portugal ou Brasil)
    if pref = "any" then return true
    return dub = pref or dub = "por"
end function

' Com conta debrid: fontes debrid primeiro; sem conta: ligações diretas primeiro
function rankDebrid(list as object, hasDebrid as boolean) as object
    a = []
    b = []
    for each x in list
        if x.debrid = hasDebrid
            a.Push(x)
        else
            b.Push(x)
        end if
    end for
    out = langFirst(a)
    out.Append(langFirst(b))
    return out
end function

' ---------- Legendas ----------

function langName(code as string) as string
    c = LCase(code)
    names = { por: "Português", pob: "Português (BR)", "pt-br": "Português (BR)", "pt-pt": "Português (PT)", pt: "Português", eng: "Inglês", en: "Inglês", spa: "Espanhol", es: "Espanhol", fre: "Francês", fra: "Francês", fr: "Francês", ita: "Italiano", ger: "Alemão", deu: "Alemão", rus: "Russo", jpn: "Japonês", ara: "Árabe", chi: "Chinês", zho: "Chinês" }
    if names.DoesExist(c) then return names[c]
    return code
end function

function rokuLang(code as string) as string
    c = LCase(code)
    c = c.Replace("_", "-")
    if c = "pob" or c = "pt" or c = "pt-br" or c = "pt-pt" then return "por"
    if c = "en" then return "eng"
    if c = "es" then return "spa"
    if c = "fr" or c = "fra" then return "fre"
    return c
end function

function loadSubtitles(addons as object, mtype as string, id as string, langs as dynamic, preferred = invalid as dynamic) as object
    bases = supportingAddons(addons, "subtitles", mtype, id)
    if bases.Count() = 0 then bases = ["https://opensubtitles-v3.strem.io"]
    urls = []
    for each b in bases
        urls.Push(b + "/subtitles/" + mtype + "/" + pathId(id) + ".json")
    end for
    data = httpJsonMany(urls, 15000, 4)
    all = []
    for each d in data
        if type(d) = "roAssociativeArray" and type(d.subtitles) = "roArray"
            for each item in d.subtitles
                if type(item) = "roAssociativeArray" then all.Push(item)
                if all.Count() >= 1000 then exit for
            end for
        end if
        if all.Count() >= 1000 then exit for
    end for
    picked = selectSubtitleCandidates(all, langs)
    if not rokuSubtitleNeedsFallback(picked, langs, preferred) then return { ok: true, subtitles: picked }
    fallback = "https://opensubtitles-v3.strem.io"
    for each b in bases
        if b = fallback or b = fallback + "/" then return { ok: true, subtitles: picked }
    end for
    fallbackData = httpJsonMany([fallback + "/subtitles/" + mtype + "/" + pathId(id) + ".json"], 6000, 1)[0]
    if type(fallbackData) = "roAssociativeArray" and type(fallbackData.subtitles) = "roArray"
        for i = 0 to fallbackData.subtitles.Count() - 1
            if i >= 500 then exit for
            all.Push(fallbackData.subtitles[i])
        end for
        picked = selectSubtitleCandidates(all, langs)
    end if
    return { ok: true, subtitles: picked }
end function

function rokuSubtitleNeedsFallback(picked as object, langs as dynamic, preferred as dynamic) as boolean
    if picked.Count() = 0 then return true
    if type(preferred) <> "roArray"
        preferred = []
        if type(langs) = "roArray"
            for each lang in langs
                code = LCase(sOr(lang)).Replace("_", "-")
                if rokuLang(code) <> "eng" then preferred.Push(code)
            end for
        end if
    end if
    if preferred.Count() = 0 then return false
    for each item in picked
        for each lang in preferred
            if LCase(sOr(item.lang)).Replace("_", "-") = LCase(sOr(lang)).Replace("_", "-") then return false
        end for
    end for
    return true
end function

function subtitleHttpUrl(value as dynamic) as boolean
    if not isStr(value) then return false
    u = LCase(value)
    return Len(u) <= 4096 and (Left(u, 7) = "http://" or Left(u, 8) = "https://")
end function

function selectSubtitleCandidates(all as object, langs as dynamic) as object
    out = []
    seen = {}
    seen.SetModeCaseSensitive()
    if type(langs) <> "roArray" or langs.Count() = 0 then langs = ["por", "pob", "eng"]
    for each language in langs
        code = LCase(sOr(language)).Replace("_", "-")
        n = 0
        for each item in all
            if out.Count() >= 8 or n >= 3 then exit for
            if type(item) = "roAssociativeArray"
                lang = LCase(sOr(item.lang)).Replace("_", "-")
                if lang = code and subtitleHttpUrl(item.url)
                    if not seen.DoesExist(item.url)
                        seen[item.url] = true
                        n = n + 1
                        out.Push({ url: item.url, lang: lang, label: langName(lang) + " " + n.ToStr() })
                    end if
                end if
            end if
        end for
    end for
    return out
end function

function downloadSubtitles(items as dynamic) as object
    tracks = []
    if type(items) <> "roArray" then return { ok: false, tracks: tracks }
    fs = CreateObject("roFileSystem")
    stamp = CreateObject("roDateTime").AsSeconds().ToStr() + "_" + Rnd(1000000000).ToStr()
    urls = []
    paths = []
    chosen = []
    for each item in items
        if chosen.Count() >= 8 then exit for
        if type(item) = "roAssociativeArray" and subtitleHttpUrl(item.url)
            i = chosen.Count()
            chosen.Push(item)
            urls.Push(item.url)
            paths.Push("tmp:/sub_" + stamp + "_" + i.ToStr() + ".srt")
        end if
    end for
    if chosen.Count() = 0 then return { ok: false, tracks: tracks }
    ok = httpDownloadMany(urls, paths, 12000, 6)
    for i = 0 to chosen.Count() - 1
        path = paths[i]
        subFmt = ""
        if ok[i]
            info = fs.Stat(path)
            if type(info) = "roAssociativeArray" and info.size > 0 and info.size <= 2097152
                subFmt = subtitleTextFormat(ReadAsciiFile(path))
                if subFmt = "vtt"
                    vtt = "tmp:/sub_" + stamp + "_" + i.ToStr() + ".vtt"
                    if fs.Rename(path, vtt) then path = vtt else subFmt = ""
                end if
                if subFmt <> "" then tracks.Push({ Language: rokuLang(sOr(chosen[i].lang)), TrackName: path, Description: sOr(chosen[i].label) })
            end if
        end if
        if subFmt = "" then fs.Delete(path)
    end for
    return { ok: tracks.Count() > 0, tracks: tracks }
end function

function subtitleTextFormat(body as string) as string
    if Instr(1, body, "-->") = 0 then return ""
    if Instr(1, Left(body, 20), "WEBVTT") > 0 then return "vtt"
    timing = CreateObject("roRegex", "[0-9]{1,2}:[0-9]{2}:[0-9]{2},[0-9]{3}[ ]*-->[ ]*[0-9]{1,2}:[0-9]{2}:[0-9]{2},[0-9]{3}", "")
    if timing.IsMatch(body) then return "srt"
    return ""
end function

' ---------- IPTV (M3U) ----------

function m3uAttr(line as string, key as string) as string
    tag = key + "=" + Chr(34)
    p = Instr(1, line, tag)
    if p = 0 then return ""
    startPos = p + Len(tag)
    q = Instr(startPos, line, Chr(34))
    if q = 0 then return ""
    return Mid(line, startPos, q - startPos)
end function

function m3uName(line as string) as string
    lastQuote = 0
    p = Instr(1, line, Chr(34))
    while p > 0
        lastQuote = p
        p = Instr(p + 1, line, Chr(34))
    end while
    c = Instr(lastQuote + 1, line, ",")
    if c = 0 then return ""
    return Mid(line, c + 1).Trim()
end function

function fixIptvUrl(url as string) as string
    ' Servidores Xtream: /live/user/pass/123.ts -> .m3u8 (a Roku prefere HLS)
    if Instr(1, url, "/live/") > 0 and LCase(Right(url, 3)) = ".ts"
        return Left(url, Len(url) - 3) + ".m3u8"
    end if
    return url
end function

function loadM3u(url as string, vodOnly = false as boolean) as object
    apiErr = ""
    ' Conta Xtream (link get.php): pela API, só os canais ao vivo — o «m3u_plus» traz milhares de filmes e séries
    ' (dezenas de MB) e a Roku não o consegue carregar
    lu = LCase(url)
    if Instr(1, lu, "get.php") > 0 and Instr(1, lu, "username=") > 0
        if vodOnly then return loadDirectXtream(url)
        xr = loadXtreamLive(url)
        if xr.ok or xr.fatal = true then return xr
        apiErr = sOr(xr.error)
    end if
    ' alguns servidores IPTV recusam programas que não conhecem: tenta com a identificação de outros leitores
    r = invalid
    usedUa = ""
    lastErr = ""
    for each ua in iptvUaList(url)
        r = httpGetUA(url, ua, 60000)
        if r.ok and Instr(1, r.body, "#EXTINF") > 0
            usedUa = ua
            exit for
        end if
        if r.ok
            b = Left(r.body, 200).Trim()
            if Left(b, 1) = "<" then lastErr = "O link abre uma página web, não uma lista M3U (bloqueado ou link errado)." else lastErr = "O ficheiro não parece ser uma lista M3U (ou está vazio)."
        else
            lastErr = iptvHttpErr(r.code)
            if r.code = 404 then exit for
        end if
        r = invalid
    end for
    if r = invalid
        ' conta Xtream: mostra o que falhou pela API e pelo ficheiro (são dois caminhos diferentes)
        if apiErr <> "" and apiErr <> lastErr then lastErr = "Pela conta: " + apiErr + Chr(10) + "Pelo ficheiro M3U: " + lastErr
        return { ok: false, url: url, error: lastErr }
    end if
    iptvUaRemember(url, usedUa)
    return parseM3uBody(r.body, url, vodOnly)
end function

function parseM3uBody(body as string, url as string, vodOnly as boolean) as object
    epgUrl = ""
    hdrEnd = Instr(1, body, Chr(10))
    if hdrEnd > 0
        hdr = Left(body, hdrEnd)
        epgUrl = m3uAttr(hdr, "url-tvg")
        if epgUrl = "" then epgUrl = m3uAttr(hdr, "x-tvg-url")
        c = Instr(1, epgUrl, ",")
        if c > 0 then epgUrl = Left(epgUrl, c - 1)
    end if
    lines = body.Split(Chr(10))
    body = ""
    groups = {}
    order = []
    total = 0
    pending = invalid
    vodExtension = CreateObject("roRegex", "\.(mp4|mkv|avi|mov|m4v|wmv|webm)$", "i")
    for each raw in lines
        line = raw.Trim()
        if Left(line, 7) = "#EXTINF"
            pending = { name: m3uName(line), logo: m3uAttr(line, "tvg-logo"), group: m3uAttr(line, "group-title"), tid: m3uAttr(line, "tvg-id"), chno: m3uAttr(line, "tvg-chno") }
            if Instr(1, line, "catchup") > 0
                attributes = line.Replace(Chr(9), " ")
                pending.archive = programmeArchive(m3uAttr(attributes, " catchup"), m3uAttr(attributes, " catchup-days"), m3uAttr(attributes, " catchup-source"))
            end if
        else if Left(line, 7) = "#EXTGRP" and pending <> invalid
            pending.group = Mid(line, 9).Trim()
        else if line <> "" and Left(line, 1) <> "#" and pending <> invalid
            media = directVodKind(line, pending.name, vodExtension)
            validUrl = Left(LCase(line), 7) = "http://" or Left(LCase(line), 8) = "https://"
            if (vodOnly and validUrl and media <> "") or (not vodOnly and media = "")
            g = pending.group
            if vodOnly
                prefix = "Filmes"
                if media = "series" then prefix = "Séries"
                if g <> "" then g = prefix + " · " + g else g = prefix
            end if
            if g = "" then g = "Sem categoria"
            ' iptv-org usa "Categoria;Outra" — fica a primeira
            sc = Instr(1, g, ";")
            if sc > 1 then g = Left(g, sc - 1)
            if not groups.DoesExist(g)
                groups[g] = []
                order.Push(g)
            end if
            name = pending.name
            if name = "" then name = "Canal " + (total + 1).ToStr()
            total = total + 1
            num = total
            if pending.chno <> "" then num = Int(Val(pending.chno))
            channel = { name: name, logo: pending.logo, url: fixIptvUrl(line), tid: pending.tid, num: num }
            if vodOnly
                channel.mediaType = media
                channel.url = line
                channel.num = 0
            else if pending.archive <> invalid
                channel.archive = pending.archive
            end if
            groups[g].Push(channel)
            end if
            pending = invalid
            if total >= 15000 then exit for
        end if
    end for
    out = []
    for each g in order
        entries = groups[g]
        if vodOnly then entries = directGroupSeries(entries)
        out.Push({ title: g, channels: entries })
    end for
    message = "A lista não tem canais."
    if vodOnly then message = "A lista não tem filmes ou episódios reconhecidos."
    return { ok: total > 0, empty: total = 0, url: url, groups: out, total: total, epgUrl: epgUrl, partial: total >= 15000, error: message }
end function

' ---------- TV ao vivo via add-ons Stremio ----------

function isTvType(t as dynamic) as boolean
    return isStr(t) and (t = "tv" or t = "channel")
end function

' Devolve os add-ons que têm catálogos de TV, com os grupos (catálogo / género)
function loadTvSources(addons as object) as object
    ensureManifests(addons)
    out = []
    for each base in addons
        man = getManifest(base)
        if man <> invalid and man.catalogs <> invalid and type(man.catalogs) = "roArray"
            groups = []
            for each cat in man.catalogs
                if isTvType(cat.type) and isStr(cat.id)
                    catName = cat.id
                    if isStr(cat.name) then catName = cat.name
                    baseUrl = base + "/catalog/" + cat.type + "/" + pathId(cat.id)
                    genres = []
                    genreRequired = false
                    otherRequired = false
                    if cat.extra <> invalid and type(cat.extra) = "roArray"
                        for each e in cat.extra
                            if type(e) = "roAssociativeArray" and isStr(e.name)
                                req = false
                                if e.isRequired <> invalid and (type(e.isRequired) = "roBoolean" or type(e.isRequired) = "Boolean") then req = e.isRequired
                                if e.name = "genre"
                                    genreRequired = req
                                    if e.options <> invalid and type(e.options) = "roArray" then genres = e.options
                                else if req
                                    otherRequired = true
                                end if
                            end if
                        end for
                    end if
                    if not otherRequired
                        if not genreRequired
                            groups.Push({ title: catName, url: baseUrl + ".json" })
                        end if
                        n = 0
                        for each g in genres
                            if isStr(g) and n < 80
                                n = n + 1
                                groups.Push({ title: catName + " · " + g, url: baseUrl + "/genre=" + urlEscape(g) + ".json" })
                            end if
                        end for
                    end if
                end if
            end for
            if groups.Count() > 0
                name = base
                if isStr(man.name) then name = man.name
                out.Push({ n: name, base: base, groups: groups })
            end if
        end if
    end for
    return { ok: true, sources: out }
end function

' Canais de um catálogo de TV; o URL "stremio:tipo:id" é resolvido no leitor
function loadTvCatalog(url as string) as object
    d = httpJson(url)
    channels = []
    if d <> invalid and d.metas <> invalid and type(d.metas) = "roArray"
        for each mt in d.metas
            if isStr(mt.id) and channels.Count() < 3000
                t = "tv"
                if isStr(mt.type) then t = mt.type
                logo = sOr(mt.logo)
                if logo = "" then logo = sOr(mt.poster)
                channels.Push({ name: sOr(mt.name), logo: logo, url: "stremio:" + t + ":" + mt.id })
            end if
        end for
    end if
    return { ok: d <> invalid, url: url, channels: channels }
end function

' ---------- Introdução / genérico (IntroDB) ----------

function segOf(v as dynamic) as dynamic
    if v = invalid or type(v) <> "roAssociativeArray" then return invalid
    if v.start_sec = invalid or v.end_sec = invalid then return invalid
    return { s: v.start_sec, e: v.end_sec }
end function

function loadSegments(id as string, mtype as string) as object
    parts = id.Split(":")
    if parts.Count() = 0 or Left(parts[0], 2) <> "tt" then return { ok: false }
    url = "https://api.introdb.app/segments?imdb_id=" + parts[0]
    if mtype = "series" and parts.Count() >= 3
        url = url + "&season=" + parts[1] + "&episode=" + parts[2]
    else
        url = url + "&is_movie=true"
    end if
    d = httpJson(url)
    if d = invalid then return { ok: false }
    return { ok: true, intro: segOf(d.intro), recap: segOf(d.recap), outro: segOf(d.outro) }
end function

' ---------- Teste rápido de um link antes de reproduzir ----------

function probeUrl(url as string, headers as dynamic) as object
    r = httpHead(url, headers, 12000)
    code = r.code
    ct = r.contentType
    bad = false
    reason = ""
    ' 405/501: o servidor só não aceita pedidos HEAD — o vídeo pode estar bom
    if code = 404 or code = 410 or (code >= 500 and code < 600 and code <> 501)
        bad = true
        reason = "o servidor respondeu " + code.ToStr()
    else if (code = 200 or code = 206) and (Left(ct, 5) = "text/" or Instr(1, ct, "json") > 0)
        bad = true
        reason = "o link devolveu uma página em vez de vídeo"
    end if
    return { ok: not bad, code: code, reason: reason }
end function

' ---------- Sincronizar legendas (desloca os tempos de um SRT/VTT) ----------

function fmtSubTime(ms as integer, sep as string) as string
    if ms < 0 then ms = 0
    h = Int(ms / 3600000)
    mi = Int((ms - h * 3600000) / 60000)
    sc = Int((ms - h * 3600000 - mi * 60000) / 1000)
    rest = ms - h * 3600000 - mi * 60000 - sc * 1000
    return two(h) + ":" + two(mi) + ":" + two(sc) + sep + three(rest)
end function

function two(n as integer) as string
    if n < 10 then return "0" + n.ToStr()
    return n.ToStr()
end function

function three(n as integer) as string
    if n < 10 then return "00" + n.ToStr()
    if n < 100 then return "0" + n.ToStr()
    return n.ToStr()
end function

function shiftTimes(part as string, re as object, ms as integer) as string
    mt = re.Match(part)
    if mt.Count() < 5 then return part
    h = 0
    if mt[1] <> "" then h = Val(mt[1])
    total = Int(((h * 60 + Val(mt[2])) * 60 + Val(mt[3])) * 1000 + Val(mt[4])) + ms
    sep = ","
    if Instr(1, mt[0], ".") > 0 then sep = "."
    return re.Replace(part, fmtSubTime(total, sep))
end function

function shiftSubtitle(src as string, ms as integer) as object
    body = ReadAsciiFile(src)
    if body = "" then return { ok: false }
    re = CreateObject("roRegex", "(?:(\d+):)?(\d\d):(\d\d)[,.](\d\d\d)", "")
    lines = body.Split(Chr(10))
    out = []
    for each ln in lines
        p = Instr(1, ln, "-->")
        if p > 0
            a = Left(ln, p - 1)
            b = Mid(ln, p + 3)
            out.Push(shiftTimes(a, re, ms) + "-->" + shiftTimes(b, re, ms))
        else
            out.Push(ln)
        end if
    end for
    ext = ".srt"
    if LCase(Right(src, 4)) = ".vtt" then ext = ".vtt"
    dst = "tmp:/subshift_" + CreateObject("roDateTime").AsSeconds().ToStr() + "_" + Rnd(99999).ToStr() + ext
    sep = Chr(10)
    joined = ""
    ' junta em blocos para não ficar lento em ficheiros grandes
    chunk = []
    for each ln in out
        chunk.Push(ln)
        if chunk.Count() >= 200
            joined = joined + chunk.Join(sep) + sep
            chunk = []
        end if
    end for
    if chunk.Count() > 0 then joined = joined + chunk.Join(sep)
    ok = WriteAsciiFile(dst, joined)
    return { ok: ok, path: dst }
end function

' ---------- TorBox ----------

function loadTorbox(key as string) as object
    d = httpJsonAuth("https://api.torbox.app/v1/api/torrents/mylist?bypass_cache=true", { Authorization: "Bearer " + key }, 20000)
    if d = invalid then return { ok: false, error: "Sem resposta do TorBox." }
    if type(d.success) = "roBoolean" and not d.success then return { ok: false, error: sOr(d.detail) }
    items = []
    if d.data <> invalid and type(d.data) = "roArray"
        for each t in d.data
            files = []
            if t.files <> invalid and type(t.files) = "roArray"
                for each f in t.files
                    nm = sOr(f.short_name)
                    if nm = "" then nm = sOr(f.name)
                    ln = LCase(nm)
                    isVideo = Right(ln, 4) = ".mkv" or Right(ln, 4) = ".mp4" or Right(ln, 4) = ".m4v" or Right(ln, 4) = ".avi" or Right(ln, 3) = ".ts" or Right(ln, 5) = ".webm"
                    if isVideo and f.id <> invalid
                        sz = 0.0
                        if f.size <> invalid then sz = f.size
                        files.Push({ id: f.id.ToStr(), name: nm, size: sz })
                    end if
                end for
            end if
            prog = 0.0
            if t.progress <> invalid then prog = t.progress
            sz = 0.0
            if t.size <> invalid then sz = t.size
            done = false
            if t.download_finished <> invalid and type(t.download_finished) = "roBoolean" then done = t.download_finished
            tid = ""
            if t.id <> invalid then tid = t.id.ToStr()
            items.Push({ id: tid, name: sOr(t.name), state: sOr(t.download_state), progress: prog, size: sz, finished: done, files: files })
        end for
    end if
    return { ok: true, items: items }
end function

' ---------- Catálogo por URL (ex.: "Mais como este") ----------

function loadCatalogUrl(url as string, exclude as dynamic) as object
    items = metasToItems(httpJson(url), 30)
    out = []
    for each it in items
        if exclude = invalid or it.id <> exclude then out.Push(it)
    end for
    return { ok: true, items: out }
end function

' ---------- Novos episódios das séries da biblioteca ----------

function isoDate(s as string) as integer
    if s = "" then return 0
    d = CreateObject("roDateTime")
    d.FromISO8601String(s)
    return d.AsSeconds()
end function

function loadCalendar(items as dynamic) as object
    if items = invalid or items.Count() = 0 then return { ok: true, recent: [], upcoming: [] }
    urls = []
    for each it in items
        urls.Push("https://v3-cinemeta.strem.io/meta/series/" + it.id + ".json")
    end for
    data = httpJsonMany(urls, 25000, 8)
    now = CreateObject("roDateTime").AsSeconds()
    recent = []
    upcoming = []
    months = ["jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez"]
    for i = 0 to items.Count() - 1
        d = data[i]
        if d <> invalid and d.meta <> invalid and d.meta.videos <> invalid and type(d.meta.videos) = "roArray"
            best = invalid
            nextUp = invalid
            for each v in d.meta.videos
                t = isoDate(sOr(v.released))
                s = 0
                if v.season <> invalid then s = v.season
                if t > 0 and s > 0
                    if t <= now and now - t <= 14 * 86400
                        if best = invalid or t > best.t then best = { v: v, t: t }
                    else if t > now and t - now <= 21 * 86400
                        if nextUp = invalid or t < nextUp.t then nextUp = { v: v, t: t }
                    end if
                end if
            end for
            for each pick in [best, nextUp]
                if pick <> invalid
                    v = pick.v
                    dt = CreateObject("roDateTime")
                    dt.FromSeconds(pick.t)
                    ep = 0
                    if v.episode <> invalid then ep = v.episode
                    if v.number <> invalid and v.episode = invalid then ep = v.number
                    label = "T" + v.season.ToStr() + " E" + ep.ToStr() + " · " + dt.GetDayOfMonth().ToStr() + " " + months[dt.GetMonth() - 1]
                    entry = { id: items[i].id, type: "series", name: sOr(d.meta.name) + " — " + label, poster: sOr(d.meta.poster), videoId: sOr(v.id), progress: 0.0, bg: sOr(d.meta.background), logo: sOr(d.meta.logo), desc: sOr(v.name), info: label, sk: -pick.t }
                    if pick.t <= now
                        recent.Push(entry)
                    else
                        entry.sk = pick.t
                        upcoming.Push(entry)
                    end if
                end if
            end for
        end if
    end for
    recent.SortBy("sk")
    upcoming.SortBy("sk")
    return { ok: true, recent: recent, upcoming: upcoming }
end function

' ---------- Filmografia de um ator/realizador ----------

function loadPerson(name as string, tmdbKey as dynamic, addons as object) as object
    key = sOr(tmdbKey)
    if key <> ""
        s = httpJson("https://api.themoviedb.org/3/search/person?api_key=" + key + "&language=pt-PT&query=" + urlEscape(name))
        if s <> invalid and s.results <> invalid and s.results.Count() > 0
            pid = s.results[0].id.ToStr()
            cred = httpJson("https://api.themoviedb.org/3/person/" + pid + "/combined_credits?api_key=" + key + "&language=pt-PT")
            if cred <> invalid
                list = []
                for each grp in [cred.cast, cred.crew]
                    if grp <> invalid and type(grp) = "roArray"
                        for each c in grp
                            mt = sOr(c.media_type)
                            if (mt = "movie" or mt = "tv") and c.id <> invalid
                                pop = 0.0
                                if c.popularity <> invalid then pop = c.popularity
                                list.Push({ tid: c.id.ToStr(), mt: mt, pop: -pop })
                            end if
                        end for
                    end if
                end for
                list.SortBy("pop")
                seen = {}
                pick = []
                for each c in list
                    k = c.mt + c.tid
                    if not seen.DoesExist(k) and pick.Count() < 30
                        seen[k] = true
                        pick.Push(c)
                    end if
                end for
                urls = []
                for each c in pick
                    urls.Push("https://api.themoviedb.org/3/" + c.mt + "/" + c.tid + "/external_ids?api_key=" + key)
                end for
                ext = httpJsonMany(urls, 20000, 8)
                items = []
                for i = 0 to pick.Count() - 1
                    e = ext[i]
                    if e <> invalid and isStr(e.imdb_id) and e.imdb_id <> ""
                        t = "movie"
                        if pick[i].mt = "tv" then t = "series"
                        items.Push({ id: e.imdb_id, type: t, name: "", poster: "https://images.metahub.space/poster/medium/" + e.imdb_id + "/img", videoId: "", progress: 0.0 })
                    end if
                end for
                if items.Count() > 0 then return { ok: true, rows: [{ title: "Filmografia de " + name, items: items }], source: "tmdb" }
            end if
        end if
    end if
    ' sem chave TMDB: pesquisa pelo nome nos add-ons (como faz o Stremio)
    res = loadSearch(addons, name)
    res.source = "search"
    return res
end function

' ---------- Guia de programação (EPG) ----------

function b64(s as dynamic) as string
    if not isStr(s) then return ""
    raw = s.Trim()
    if raw = "" or Len(raw) > 8192 then return ""
    encoded = CreateObject("roRegex", "^[A-Za-z0-9+/]+={0,2}$", "")
    if not encoded.IsMatch(raw) then return raw
    ' Validate the final sextet without re-encoding through platform-specific methods.
    core = raw.Replace("=", "")
    n = Len(core)
    tail = n mod 4
    padding = Len(raw) - n
    if tail = 1 then return raw
    if padding > 0 and (Len(raw) mod 4 <> 0 or padding <> (4 - tail) mod 4) then return raw
    alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    lastDigit = Instr(1, alphabet, Right(core, 1)) - 1
    if tail = 2 and lastDigit mod 16 <> 0 then return raw
    if tail = 3 and lastDigit mod 4 <> 0 then return raw
    ba = CreateObject("roByteArray")
    ba.FromBase64String(raw)
    for each byteValue in ba
        if byteValue < 32 and byteValue <> 9 and byteValue <> 10 and byteValue <> 13 then return raw
        if byteValue = 127 then return raw
    end for
    decoded = ba.ToAsciiString().Trim()
    if decoded <> "" then return decoded
    return raw
end function

' Xtream: get_short_epg (titles may be plain text or base64).
function loadXtreamEpg(url as string) as object
    r = httpGet(url, 12000)
    if r.code = 401 or r.code = 403 then return { ok: false, forbidden: true }
    if r.code = 429 then return { ok: false, limited: true }
    if not r.ok or Len(r.body) > 262144 then return { ok: false }
    return parseXtreamEpg(ParseJson(r.body), CreateObject("roDateTime").AsSeconds())
end function

function parseXtreamEpg(d as dynamic, now = 0 as longinteger) as object
    if d = invalid or type(d) <> "roAssociativeArray" then return { ok: false }
    if type(d.epg_listings) <> "roArray" then return { ok: false }
    if d.epg_listings.Count() > 256 then return { ok: false }
    out = []
    ' At most 256 input rows: compare directly rather than using case-insensitive AA keys.
    for each listing in d.epg_listings
        if type(listing) = "roAssociativeArray"
            startTime = xtreamEpoch(listing.start_timestamp)
            endTime = xtreamEpoch(listing.stop_timestamp)
            title = Left(b64(listing.title), 512)
            if startTime > 0 and endTime > startTime and endTime > now and title <> ""
                duplicate = false
                for each previous in out
                    if previous.s = startTime and previous.e = endTime and previous.t = title
                        duplicate = true
                        exit for
                    end if
                end for
                if not duplicate then out.Push({ t: title, s: startTime, e: endTime, d: Left(b64(listing.description), 400) })
            end if
        end if
    end for
    out.SortBy("s")
    result = []
    for each programme in out
        if result.Count() = 8 then exit for
        result.Push(programme)
    end for
    return { ok: true, items: result }
end function

function xtreamEpoch(value as dynamic) as longinteger
    if value = invalid then return 0
    if isStr(value)
        raw = value.Trim()
        if Len(raw) < 1 or Len(raw) > 10 then return 0
        parsed = 0&
        for i = 1 to Len(raw)
            digit = Asc(Mid(raw, i, 1)) - 48
            if digit < 0 or digit > 9 then return 0
            parsed = parsed * 10& + digit
        end for
        if parsed < 1 or parsed > 4102444800& then return 0
        return parsed
    end if
    kind = type(value)
    if kind <> "Integer" and kind <> "roInt" and kind <> "roInteger" and kind <> "LongInteger" and kind <> "roLongInteger" and kind <> "Double" and kind <> "roDouble" then return 0
    if value < 1 or value > 4102444800# then return 0
    ' Val may return a Double for large seconds; reject fractional inputs.
    if kind = "Double" or kind = "roDouble"
        if value <> Fix(value) then return 0
    end if
    return value
end function

function xmltvTime(s as string) as integer
    ' 20261004183000 +0100
    if Len(s) < 14 then return 0
    iso = Mid(s, 1, 4) + "-" + Mid(s, 5, 2) + "-" + Mid(s, 7, 2) + "T" + Mid(s, 9, 2) + ":" + Mid(s, 11, 2) + ":" + Mid(s, 13, 2) + "Z"
    d = CreateObject("roDateTime")
    d.FromISO8601String(iso)
    secs = d.AsSeconds()
    sp = Instr(15, s, " ")
    if sp > 0
        tz = Mid(s, sp + 1, 5)
        if Len(tz) = 5
            off = (Val(Mid(tz, 2, 2)) * 60 + Val(Mid(tz, 4, 2))) * 60
            if Left(tz, 1) = "+" then secs = secs - off else secs = secs + off
        end if
    end if
    return secs
end function

function xmlAttr(tag as string, name as string) as string
    k = name + "=" + Chr(34)
    p = Instr(1, tag, k)
    if p = 0 then return ""
    q = Instr(p + Len(k), tag, Chr(34))
    if q = 0 then return ""
    return Mid(tag, p + Len(k), q - p - Len(k))
end function

function xmlUnescape(s as string) as string
    r = s.Replace("&amp;", "&").Replace("&lt;", "<").Replace("&gt;", ">").Replace("&quot;", Chr(34)).Replace("&apos;", "'").Replace("&#39;", "'")
    return r
end function

' XMLTV simples, sem .gz. Inclui histórico recente para os canais com gravações declaradas.
function loadXmlEpg(url as string, ids as object, archiveIds = invalid as dynamic) as object
    lu = LCase(url)
    if Right(lu, 3) = ".gz" then return { ok: false, error: "O guia está comprimido (.gz) — a Roku não o consegue abrir." }
    r = httpGet(url, 45000)
    if not r.ok then return { ok: false, error: "Não foi possível descarregar o guia." }
    if Len(r.body) > 12000000 then return { ok: false, error: "O guia é demasiado grande para a Roku." }
    return { ok: true, guide: parseXmlGuide(r.body, ids, archiveIds, CreateObject("roDateTime").AsSeconds()) }
end function

function parseXmlGuide(body as string, ids as object, archiveIds as dynamic, now as longinteger) as object
    want = {}
    want.SetModeCaseSensitive()
    for each i in ids
        want[i] = true
    end for
    guide = {}
    guide.SetModeCaseSensitive()
    p = Instr(1, body, "<programme ")
    count = 0
    scanned = 0
    ' só contam os programas dos canais pedidos (num guia grande, os nossos podem estar no fim do ficheiro)
    while p > 0 and count < 20000 and scanned < 400000
        q = Instr(p, body, "</programme>")
        if q = 0 then exit while
        scanned = scanned + 1
        tagEnd = Instr(p, body, ">")
        tag = Mid(body, p, tagEnd - p + 1)
        ch = xmlAttr(tag, "channel")
        block = ""
        if want.DoesExist(ch) then block = Mid(body, p, q - p)
        if block <> ""
            st = xmltvTime(xmlAttr(tag, "start"))
            en = xmltvTime(xmlAttr(tag, "stop"))
            earliest = now
            if archiveIds <> invalid and archiveIds.DoesExist(ch) then earliest = now - 2 * 3600 - 1800
            if st > 0 and en > st and en > earliest and st < now + 6 * 3600
                t1 = Instr(1, block, "<title")
                title = ""
                if t1 > 0
                    t2 = Instr(t1, block, ">")
                    t3 = Instr(t2, block, "</title>")
                    if t2 > 0 and t3 > t2 then title = xmlUnescape(Mid(block, t2 + 1, t3 - t2 - 1))
                end if
                desc = ""
                d1 = Instr(1, block, "<desc")
                if d1 > 0
                    d2 = Instr(d1, block, ">")
                    d3 = Instr(d2, block, "</desc>")
                    if d2 > 0 and d3 > d2 then desc = Left(xmlUnescape(Mid(block, d2 + 1, d3 - d2 - 1)), 300)
                end if
                count = count + 1
                if not guide.DoesExist(ch) then guide[ch] = []
                guide[ch].Push({ t: title, s: st, e: en, d: desc })
            end if
        end if
        p = Instr(q, body, "<programme ")
    end while
    for each channelId in guide
        guide[channelId].SortBy("s")
    end for
    return guide
end function

' ---------- Legendas automáticas por título (IPTV / TorBox) ----------

function isStopWord(w as string) as boolean
    rx = CreateObject("roRegex", "^((19|20)\d\d|s\d{1,2}e\d{1,2}|\d{3,4}p|4k|uhd|bluray|bdrip|brrip|webrip|web-?dl|web|hdtv|hdrip|dvdrip|x26[45]|h\.?26[45]|hevc|dual|multi|remux)$", "i")
    return rx.IsMatch(w)
end function

function parseMediaTitle(raw as string) as object
    episodeInfo = directEpisodeParts(raw)
    s = raw
    if episodeInfo <> invalid then s = episodeInfo.name
    rxExt = CreateObject("roRegex", "\.(mkv|mp4|avi|ts|m4v|mov|wmv|webm)$", "i")
    s = rxExt.ReplaceAll(s, "")
    rxSep = CreateObject("roRegex", "[\._\[\]\(\)\|]", "")
    s = rxSep.ReplaceAll(s, " ")
    rxPre = CreateObject("roRegex", "^\s*[A-Za-z]{2,3}\s*[-:]\s+", "")
    s = rxPre.ReplaceAll(s, "")
    words = s.Split(" ")
    name = ""
    year = 0
    season = 0
    episode = 0
    rxYear = CreateObject("roRegex", "^(19|20)\d\d$", "")
    rxSE = CreateObject("roRegex", "^[sS](\d{1,2})[eE](\d{1,2})$", "")
    stopped = false
    n = 0
    for each w in words
        if w <> ""
            if rxYear.IsMatch(w) and year = 0 and n > 0 then year = Val(w)
            mm = rxSE.Match(w)
            if mm.Count() = 3 and season = 0
                season = Val(mm[1])
                episode = Val(mm[2])
            end if
            if not stopped
                if n > 0 and isStopWord(w)
                    stopped = true
                else
                    if name <> "" then name = name + " "
                    name = name + w
                    n = n + 1
                end if
            end if
        end if
    end for
    if episodeInfo <> invalid
        season = episodeInfo.season
        episode = episodeInfo.episode
    end if
    return { name: name, year: year, season: season, episode: episode }
end function

function findSubsByTitle(addons as object, title as string, langs as dynamic, preferred = invalid as dynamic) as object
    t = parseMediaTitle(title)
    if Len(t.name) < 2 or Len(t.name) > 300 or Instr(1, title, "://") > 0 then return { ok: false, subtitles: [] }
    mtype = "movie"
    if t.episode > 0 then mtype = "series"
    url = "https://v3-cinemeta.strem.io/catalog/" + mtype + "/top/search=" + CreateObject("roUrlTransfer").Escape(t.name) + ".json"
    data = httpJsonMany([url], 8000, 1)
    d = data[0]
    if d = invalid or d.metas = invalid or type(d.metas) <> "roArray" or d.metas.Count() = 0 then return { ok: false, subtitles: [] }
    pick = invalid
    matches = 0
    for each x in d.metas
        if type(x) = "roAssociativeArray"
            if LCase(sOr(x.name).Trim()) = LCase(t.name.Trim())
                yearOk = t.year = 0 or Left(sOr(x.releaseInfo), 4) = Str(t.year).Trim()
                if yearOk
                    pick = x
                    matches = matches + 1
                end if
            end if
        end if
    end for
    if matches <> 1 then return { ok: false, subtitles: [] }
    id = sOr(pick.id)
    if Left(id, 2) <> "tt" then return { ok: false, subtitles: [] }
    if mtype = "series" then id = id + ":" + Str(t.season).Trim() + ":" + Str(t.episode).Trim()
    res = loadSubtitles(addons, mtype, id, langs, preferred)
    res.imdb = id
    return res
end function

' ---------- Aprendizagem de fontes (igual a srcSig em Config.brs) ----------

function statBad(stats as dynamic, name as string, q as integer, filename as string) as boolean
    if stats = invalid or type(stats) <> "roAssociativeArray" then return false
    first = name
    p = Instr(1, first, Chr(10))
    if p > 0 then first = Left(first, p - 1)
    grp = ""
    rx = CreateObject("roRegex", "-([A-Za-z0-9]+)(\.[a-z0-9]{2,4})?\s*$", "")
    mm = rx.Match(filename)
    if mm.Count() > 1 then grp = mm[1]
    ba = CreateObject("roByteArray")
    ba.FromAsciiString(LCase(first + "|" + q.ToStr() + "|" + grp))
    d = CreateObject("roEVPDigest")
    d.Setup("md5")
    k = Left(d.Process(ba), 10)
    if not stats.DoesExist(k) then return false
    return stats[k] <= -3
end function

' ---------- TorBox ----------

function tbQueue(key as string, hash as string) as object
    if key = "" or hash = "" then return { ok: false, msg: "Sem chave TorBox." }
    x = newXfer("https://api.torbox.app/v1/api/torrents/createtorrent")
    x.AddHeader("Authorization", "Bearer " + key)
    x.AddHeader("Content-Type", "application/x-www-form-urlencoded")
    port = CreateObject("roMessagePort")
    x.SetMessagePort(port)
    body = "magnet=" + x.Escape("magnet:?xt=urn:btih:" + hash)
    if not x.AsyncPostFromString(body) then return { ok: false, msg: "Não foi possível contactar o TorBox." }
    msg = wait(20000, port)
    if type(msg) <> "roUrlEvent" then return { ok: false, msg: "O TorBox não respondeu." }
    d = ParseJson(msg.GetString())
    if d = invalid then return { ok: false, msg: "Resposta inválida do TorBox." }
    if d.success = true then return { ok: true, msg: "Adicionado ao TorBox." }
    detail = LCase(sOr(d.detail) + " " + sOr(d.error))
    if Instr(1, detail, "already") > 0 or Instr(1, detail, "exist") > 0 then return { ok: true, msg: "Já estava no TorBox." }
    if Instr(1, detail, "limit") > 0 then return { ok: false, msg: "Atingiste o limite de downloads do teu plano TorBox." }
    return { ok: false, msg: "O TorBox recusou: " + sOr(d.detail) }
end function

function tbCheck(key as string, hashes as dynamic) as object
    ready = []
    if key = "" or hashes = invalid then return { ok: false, ready: ready }
    d = httpJsonAuth("https://api.torbox.app/v1/api/torrents/mylist?bypass_cache=true", { "Authorization": "Bearer " + key }, 20000)
    if d = invalid or d.data = invalid or type(d.data) <> "roArray" then return { ok: false, ready: ready }
    want = {}
    for each h in hashes
        want[LCase(sOr(h))] = true
    end for
    for each t in d.data
        h = LCase(sOr(t.hash))
        if want.DoesExist(h)
            st = LCase(sOr(t.download_state))
            done = (t.download_finished = true) or (t.download_present = true) or Instr(1, st, "cached") > 0 or Instr(1, st, "completed") > 0 or Instr(1, st, "uploading") > 0 or Instr(1, st, "seeding") > 0
            if done then ready.Push(h)
        end if
    end for
    return { ok: true, ready: ready }
end function

' «A seguir» no fim de um filme: títulos dos mesmos géneros (os que partilham os dois primeiros géneros
' vêm primeiro), sem o próprio nem os já vistos (req.exclude)
function loadRecommend(req as object) as object
    t = "movie"
    if req.type = "series" then t = "series"
    base = "https://v3-cinemeta.strem.io"
    meta = httpJson(base + "/meta/" + t + "/" + req.id + ".json")
    if meta = invalid or meta.meta = invalid then return { ok: false, items: [] }
    g = meta.meta.genres
    if g = invalid or type(g) <> "roArray" or g.Count() = 0 then return { ok: false, items: [] }
    skip = {}
    skip[req.id] = true
    if req.exclude <> invalid
        for each x in req.exclude
            skip[sOr(x)] = true
        end for
    end if
    lists = []
    for i = 0 to 1
        if i < g.Count()
            d = httpJson(base + "/catalog/" + t + "/top/genre=" + urlEscape(sOr(g[i])) + ".json")
            arr = []
            if d <> invalid and d.metas <> invalid then arr = d.metas
            lists.Push(arr)
        end if
    end for
    second = {}
    if lists.Count() > 1
        for each x in lists[1]
            if x.id <> invalid then second[sOr(x.id)] = true
        end for
    end if
    both = []
    rest = []
    for each x in lists[0]
        id = sOr(x.id)
        if id <> "" and not skip.DoesExist(id)
            inf = sOr(x.releaseInfo)
            if sOr(x.imdbRating) <> ""
                if inf <> "" then inf = inf + "   ·   "
                inf = inf + "IMDb " + sOr(x.imdbRating)
            end if
            it = { id: id, type: t, name: sOr(x.name), poster: sOr(x.poster), bg: "https://images.metahub.space/background/medium/" + id + "/img", desc: sOr(x.description), info: inf }
            if second.DoesExist(id) then both.Push(it) else rest.Push(it)
        end if
    end for
    ' baralha um pouco, para não sugerir sempre os mesmos
    out = []
    for each lst in [both, rest]
        n = lst.Count()
        for i = n - 1 to 1 step -1
            j = Rnd(i + 1) - 1
            tmp = lst[i]
            lst[i] = lst[j]
            lst[j] = tmp
        end for
        for each x in lst
            if out.Count() < 8 then out.Push(x)
        end for
    end for
    return { ok: out.Count() > 0, items: out }
end function

' Sinopse (e título) em português: TMDB (com chave) e/ou Trakt (com o Client ID da conta ligada).
' Prefere português de Portugal; se não houver, do Brasil. Com Trakt junta a classificação etária.
' Devolve { ok, name, desc, lang, cert }.
function loadTranslation(req as object) as object
    id = sOr(req.id).Split(":")[0]
    if Left(id, 2) <> "tt" then return { ok: false }
    isSeries = sOr(req.type) = "series"
    out = { ok: false, name: "", desc: "", lang: "", cert: "" }
    key = sOr(req.tmdbKey)
    if key <> ""
        for each lang in ["pt-PT", "pt-BR"]
            if not out.ok
                d = httpJson("https://api.themoviedb.org/3/find/" + id + "?api_key=" + key + "&external_source=imdb_id&language=" + lang)
                if d <> invalid
                    r = invalid
                    if isSeries and d.tv_results <> invalid and d.tv_results.Count() > 0 then r = d.tv_results[0]
                    if r = invalid and d.movie_results <> invalid and d.movie_results.Count() > 0 then r = d.movie_results[0]
                    if r = invalid and d.tv_results <> invalid and d.tv_results.Count() > 0 then r = d.tv_results[0]
                    if r <> invalid and sOr(r.overview) <> ""
                        nm = sOr(r.title)
                        if nm = "" then nm = sOr(r.name)
                        out = { ok: true, name: nm, desc: sOr(r.overview), lang: lang, cert: "" }
                    end if
                end if
            end if
        end for
    end if
    cid = sOr(req.traktId)
    if cid <> ""
        kindPath = "movies"
        if isSeries then kindPath = "shows"
        h = { "trakt-api-version": "2", "trakt-api-key": cid, "Content-Type": "application/json" }
        if not out.ok
            arr = httpJsonAuth("https://api.trakt.tv/" + kindPath + "/" + id + "/translations/pt", h, 8000)
            if arr <> invalid and type(arr) = "roArray"
                best = invalid
                for each t in arr
                    if sOr(t.overview) <> ""
                        if LCase(sOr(t.country)) = "pt" then best = t
                        if best = invalid then best = t
                    end if
                end for
                if best <> invalid then out = { ok: true, name: sOr(best.title), desc: sOr(best.overview), lang: "pt-" + UCase(sOr(best.country)), cert: "" }
            end if
        end if
        ' classificação etária (dos EUA, convertida para o estilo português)
        sm = httpJsonAuth("https://api.trakt.tv/" + kindPath + "/" + id + "?extended=full", h, 8000)
        if sm <> invalid and type(sm) = "roAssociativeArray"
            out.cert = ptCert(sOr(sm.certification))
            if out.cert <> "" then out.ok = true
        end if
    end if
    return out
end function

function ptCert(c as string) as string
    u = UCase(c)
    if u = "G" or u = "TV-Y" or u = "TV-G" then return "Todos"
    if u = "TV-Y7" then return "M/6"
    if u = "PG" or u = "TV-PG" then return "M/6"
    if u = "PG-13" then return "M/12"
    if u = "TV-14" then return "M/14"
    if u = "R" then return "M/16"
    if u = "NC-17" or u = "TV-MA" then return "M/18"
    return ""
end function

' Nomes dos episódios de uma temporada em português: { "1": "Nome", "2": … }
function loadSeasonTranslation(req as object) as object
    id = sOr(req.id).Split(":")[0]
    sn = sOr(req.season)
    names = {}
    key = sOr(req.tmdbKey)
    if key <> ""
        f = httpJson("https://api.themoviedb.org/3/find/" + id + "?api_key=" + key + "&external_source=imdb_id")
        if f <> invalid and f.tv_results <> invalid and f.tv_results.Count() > 0
            tid = Int(f.tv_results[0].id).ToStr()
            for each lang in ["pt-PT", "pt-BR"]
                if names.Count() = 0
                    d = httpJson("https://api.themoviedb.org/3/tv/" + tid + "/season/" + sn + "?api_key=" + key + "&language=" + lang)
                    if d <> invalid and d.episodes <> invalid
                        for each e in d.episodes
                            nm = sOr(e.name)
                            ' o TMDB devolve «Episódio 3» quando não há tradução: não serve
                            if nm <> "" and Left(LCase(nm), 8) <> "episódio" and Left(LCase(nm), 8) <> "episodio" then names[Int(e.episode_number).ToStr()] = nm
                        end for
                    end if
                end if
            end for
        end if
    end if
    cid = sOr(req.traktId)
    if names.Count() = 0 and cid <> ""
        h = { "trakt-api-version": "2", "trakt-api-key": cid, "Content-Type": "application/json" }
        arr = httpJsonAuth("https://api.trakt.tv/shows/" + id + "/seasons/" + sn + "?translations=pt", h, 10000)
        if arr <> invalid and type(arr) = "roArray"
            for each e in arr
                best = ""
                if e.translations <> invalid and type(e.translations) = "roArray"
                    for each t in e.translations
                        if sOr(t.title) <> ""
                            if LCase(sOr(t.country)) = "pt" or best = "" then best = sOr(t.title)
                        end if
                    end for
                end if
                if best <> "" and e.number <> invalid then names[Int(e.number).ToStr()] = best
            end for
        end if
    end if
    return { ok: names.Count() > 0, names: names }
end function

' Filmografia pelo Trakt (sem chave TMDB): filmes e séries em que a pessoa entrou, os mais recentes primeiro
function loadPersonTrakt(name as string, cid as string) as object
    h = { "trakt-api-version": "2", "trakt-api-key": cid, "Content-Type": "application/json" }
    s = httpJsonAuth("https://api.trakt.tv/search/person?query=" + urlEscape(name) + "&limit=1", h, 8000)
    if s = invalid or type(s) <> "roArray" or s.Count() = 0 or s[0].person = invalid then return { ok: false }
    p = s[0].person
    slug = ""
    if p.ids <> invalid then slug = sOr(p.ids.slug)
    if slug = "" then return { ok: false }
    items = []
    seen = {}
    for each kindPath in ["movies", "shows"]
        d = httpJsonAuth("https://api.trakt.tv/people/" + slug + "/" + kindPath, h, 10000)
        if d <> invalid and type(d) = "roAssociativeArray"
            list = []
            for each grp in [d.cast, d.crew]
                if grp <> invalid
                    if type(grp) = "roArray"
                        list.Append(grp)
                    else if type(grp) = "roAssociativeArray"
                        for each k in grp
                            if type(grp[k]) = "roArray" then list.Append(grp[k])
                        end for
                    end if
                end if
            end for
            for each c in list
                o = c.movie
                t = "movie"
                if o = invalid
                    o = c.show
                    t = "series"
                end if
                if o <> invalid and o.ids <> invalid
                    imdb = sOr(o.ids.imdb)
                    if imdb <> "" and not seen.DoesExist(imdb)
                        seen[imdb] = true
                        yr = 0
                        if o.year <> invalid then yr = Int(o.year)
                        items.Push({ id: imdb, type: t, name: sOr(o.title), poster: "https://images.metahub.space/poster/medium/" + imdb + "/img", videoId: "", progress: 0.0, sk: -yr })
                    end if
                end if
            end for
        end if
    end for
    if items.Count() = 0 then return { ok: false }
    items.SortBy("sk")
    out = []
    for each it in items
        if out.Count() < 60 then out.Push(it)
    end for
    return { ok: true, rows: [{ title: "Filmografia de " + sOr(p.name), items: out }], source: "trakt" }
end function

' Coleção / saga de um filme (TMDB): as partes por ordem de estreia
function loadCollection(req as object) as object
    key = sOr(req.tmdbKey)
    id = sOr(req.id)
    if key = "" or Left(id, 2) <> "tt" then return { ok: false }
    f = httpJson("https://api.themoviedb.org/3/find/" + id + "?api_key=" + key + "&external_source=imdb_id")
    if f = invalid or f.movie_results = invalid or f.movie_results.Count() = 0 then return { ok: false }
    mv = httpJson("https://api.themoviedb.org/3/movie/" + Int(f.movie_results[0].id).ToStr() + "?api_key=" + key + "&language=pt-PT")
    if mv = invalid or mv.belongs_to_collection = invalid then return { ok: false }
    col = httpJson("https://api.themoviedb.org/3/collection/" + Int(mv.belongs_to_collection.id).ToStr() + "?api_key=" + key + "&language=pt-PT")
    if col = invalid or col.parts = invalid or col.parts.Count() < 2 then return { ok: false }
    parts = []
    for each p in col.parts
        parts.Push({ tid: Int(p.id).ToStr(), d: sOr(p.release_date), name: sOr(p.title) })
    end for
    parts.SortBy("d")
    urls = []
    for each p in parts
        urls.Push("https://api.themoviedb.org/3/movie/" + p.tid + "/external_ids?api_key=" + key)
    end for
    ext = httpJsonMany(urls, 15000, 6)
    items = []
    for i = 0 to parts.Count() - 1
        e = ext[i]
        if e <> invalid and isStr(e.imdb_id) and e.imdb_id <> "" and parts[i].d <> ""
            items.Push({ id: e.imdb_id, type: "movie", name: parts[i].name, poster: "https://images.metahub.space/poster/medium/" + e.imdb_id + "/img", videoId: "", progress: 0.0 })
        end if
    end for
    if items.Count() < 2 then return { ok: false }
    return { ok: true, title: sOr(col.name), items: items }
end function

' ---------- Fontes curadas: add-ons que o servidor não alcança (pedidos diretamente durante 24 h) ----------

function curKey(b as string) as string
    ba = CreateObject("roByteArray")
    ba.FromAsciiString(b)
    d = CreateObject("roEVPDigest")
    d.Setup("md5")
    return Left(d.Process(ba), 8)
end function

function curSkipRead() as object
    sec = CreateObject("roRegistrySection", "streambox")
    out = {}
    if not sec.Exists("curSkip") then return out
    o = ParseJson(sec.Read("curSkip"))
    if o = invalid or type(o) <> "roAssociativeArray" then return out
    now = CreateObject("roDateTime").AsSeconds()
    for each k in o
        if o[k] <> invalid and o[k] > now then out[k] = o[k]
    end for
    return out
end function

sub curSkipAdd(skip as object, failed as object)
    until = CreateObject("roDateTime").AsSeconds() + 24 * 3600
    for each b in failed
        skip[curKey(b)] = until
    end for
    sec = CreateObject("roRegistrySection", "streambox")
    sec.Write("curSkip", FormatJson(skip))
    sec.Flush()
end sub

' Add-on na rede de casa (ou na própria TV): o servidor na Internet nunca o alcança
function isLocalAddon(b as string) as boolean
    rx = CreateObject("roRegex", "^https?://(localhost|127\.|10\.|192\.168\.|172\.(1[6-9]|2[0-9]|3[01])\.|[^/]*\.local[:/])", "i")
    return rx.IsMatch(b)
end function

' ---------- Peso das fontes vs velocidade da Internet ----------

' Bitrate médio (kbit/s) pelo tamanho do ficheiro e duração provável (filme 120 min, episódio 45 min)
function srcKbps(gb as float, mtype as string) as integer
    if gb <= 0.05 then return 0
    mins = 120
    if mtype = "series" or mtype = "anime"
        if gb > 25 then return 0
        mins = 45
    end if
    kbps = gb * 8000000# / (mins * 60)
    if kbps >= 2147483647# then return &h7fffffff
    whole% = kbps
    return whole%
end function

' Mantém a ordem (incluindo o idioma preferido primeiro) mas, dentro de cada idioma, as que cabem na ligação vêm antes
function fitOrder(list as object, net as integer, mtype as string) as object
    if net <= 0 or list.Count() < 2 then return list
    a = []
    b = []
    c = []
    d = []
    for each x in list
        k = srcKbps(numOr0(x.gb), mtype)
        heavy = k > 0 and k > net * 0.75
        x.heavy = heavy
        x.kbps = k
        if x.lang = true
            if heavy then b.Push(x) else a.Push(x)
        else
            if heavy then d.Push(x) else c.Push(x)
        end if
    end for
    a.Append(b)
    a.Append(c)
    a.Append(d)
    return a
end function

' Teste de velocidade: ~8 MB do Cloudflare, cronometrado
function speedTest() as object
    x = CreateObject("roUrlTransfer")
    x.SetCertificatesFile("common:/certs/ca-bundle.crt")
    x.InitClientCertificates()
    x.SetUrl("https://speed.cloudflare.com/__down?bytes=8000000")
    port = CreateObject("roMessagePort")
    x.SetMessagePort(port)
    t = CreateObject("roTimespan")
    if not x.AsyncGetToFile("tmp:/hf_speed.bin") then return { ok: false }
    msg = wait(20000, port)
    ms = t.TotalMilliseconds()
    fs = CreateObject("roFileSystem")
    size = 0
    st = fs.Stat("tmp:/hf_speed.bin")
    if st <> invalid and st.size <> invalid then size = st.size
    fs.Delete("tmp:/hf_speed.bin")
    if type(msg) <> "roUrlEvent" or msg.GetResponseCode() <> 200 or size < 1000000 or ms < 200 then return { ok: false }
    ' desconta ~300 ms de arranque da ligação
    eff = ms - 300
    if eff < 200 then eff = ms
    return { ok: true, kbps: Int(size * 8 / eff) }
end function

' ---------- Corrida de fontes ----------
' HEAD evita que um servidor que ignore Range transfira um filme inteiro para a memória da Task.
' Respostas inconclusivas ficam disponíveis para a tentativa de reprodução; não são falhas confirmadas.

function raceProbeStatus(code as integer, ct as string, total as dynamic, mtype as string, debrid as boolean, url as string) as object
    ct = LCase(ct)
    if code <= 0 or code = 403 or code = 405 or code = 408 or code = 429 or code = 501 or code = 503 or (code >= 300 and code < 400)
        return { ok: false, uncertain: true, why: "sondagem inconclusiva" }
    end if
    if code < 200 or code > 299 or code = 204 then return { ok: false, uncertain: false, why: "HTTP " + code.ToStr() }
    mime = ct
    sep = Instr(1, mime, ";")
    if sep > 0 then mime = Left(mime, sep - 1)
    mime = mime.Trim()
    if mime = "application/vnd.apple.mpegurl" or mime = "application/x-mpegurl" or mime = "audio/mpegurl" or mime = "audio/x-mpegurl"
        return { ok: true, uncertain: false, why: "playlist HLS", size: total }
    end if
    path = LCase(url)
    sep = Instr(1, path, "?")
    if sep > 0 then path = Left(path, sep - 1)
    sep = Instr(1, path, "#")
    if sep > 0 then path = Left(path, sep - 1)
    if Right(path, 5) = ".m3u8" then return { ok: false, uncertain: true, why: "playlist a confirmar" }
    if Left(ct, 5) = "text/" or Instr(1, ct, "json") > 0 or Instr(1, ct, "html") > 0 then return { ok: false, uncertain: false, why: "página de erro" }
    if total = 0 then return { ok: false, uncertain: false, why: "resposta vazia" }
    minB = 0
    if mtype = "movie" then minB = 60 * 1048576
    if mtype = "series" or mtype = "anime" then minB = 30 * 1048576
    if debrid and total > 0 and total < minB then return { ok: false, uncertain: false, why: "vídeo de espera (" + Int(total / 1048576).ToStr() + " MB)" }
    return { ok: true, uncertain: false, why: "ok", size: total }
end function

function raceCheck(msg as object, mtype as string, candidate as object) as object
    code = msg.GetResponseCode()
    ct = ""
    total = -1
    hdrs = msg.GetResponseHeaders()
    if hdrs <> invalid
        for each k in hdrs
            lk = LCase(k)
            if lk = "content-type" then ct = LCase(sOr(hdrs[k]))
            if lk = "content-range"
                cr = sOr(hdrs[k])
                p = Instr(1, cr, "/")
                if p > 0 then total = Val(Mid(cr, p + 1))
            end if
            if lk = "content-length" and code = 200 and total < 0 then total = Val(sOr(hdrs[k]))
        end for
    end if
    return raceProbeStatus(code, ct, total, mtype, candidate.debrid = true, sOr(candidate.url))
end function

function raceSources(cands as dynamic, mtype as string, strict = false as boolean) as object
    out = { ok: true, pick: -1, failed: [], uncertain: [] }
    if cands = invalid or type(cands) <> "roArray" or cands.Count() = 0 then return out
    port = CreateObject("roMessagePort")
    xs = {}
    res = []
    doneAt = []
    t = CreateObject("roTimespan")
    n = cands.Count()
    if n > 6 then n = 6
    for i = 0 to n - 1
        res.Push(invalid)
        doneAt.Push(-1)
        x = newXfer(sOr(cands[i].url))
        x.SetMessagePort(port)
        hs = cands[i].headers
        if hs <> invalid and type(hs) = "roArray"
            for each h in hs
                p = Instr(1, h, ":")
                if p > 1 then x.AddHeader(Left(h, p - 1), Mid(h, p + 1))
            end for
        end if
        if x.AsyncHead()
            xs[x.GetIdentity().ToStr()] = { x: x, i: i }
        else
            res[i] = { ok: false, uncertain: true, why: "não arrancou" }
            doneAt[i] = 0
        end if
    end for
    while t.TotalMilliseconds() < 18000
        msg = wait(100, port)
        if type(msg) = "roUrlEvent"
            k = msg.GetSourceIdentity().ToStr()
            if xs.DoesExist(k)
                i = xs[k].i
                res[i] = raceCheck(msg, mtype, cands[i])
                doneAt[i] = t.TotalMilliseconds()
                xs.Delete(k)
            end if
        end if
        ' a primeira da ordem que passou, com todas as de cima já falhadas
        for i = 0 to n - 1
            if res[i] = invalid then exit for
            if res[i].ok
                out.pick = i
                exit for
            end if
        end for
        if out.pick < 0 and not (strict and res[0] = invalid)
            ' uma boa mais abaixo, à espera há 2,5 s (escolhida à mão: só depois de ela falhar)
            for i = 0 to n - 1
                if res[i] <> invalid and res[i].ok and t.TotalMilliseconds() - doneAt[i] >= 2500
                    out.pick = i
                    exit for
                end if
            end for
        end if
        if out.pick >= 0 or xs.Count() = 0 then exit while
    end while
    for each k in xs
        xs[k].x.AsyncCancel()
    end for
    for i = 0 to n - 1
        if res[i] = invalid
            out.uncertain.Push(i)
        else if not res[i].ok
            if res[i].uncertain = true then out.uncertain.Push(i) else out.failed.Push({ i: i, why: res[i].why })
        end if
    end for
    out.tested = n
    return out
end function

' ---------- Sincronização na nuvem (pelo servidor de Fontes curadas) ----------
function cloudSyncPost(url as string, body as string, token as string) as object
    if Left(LCase(url), 8) <> "https://" or Len(token) < 20 then return { ok: false }
    x = newXfer(url)
    x.EnablePeerVerification(true)
    x.EnableHostVerification(true)
    x.AddHeader("Authorization", "Bearer " + token)
    x.AddHeader("Content-Type", "application/json")
    port = CreateObject("roMessagePort")
    x.SetMessagePort(port)
    if not x.AsyncPostFromString(body) then return { ok: false }
    msg = wait(20000, port)
    if type(msg) <> "roUrlEvent"
        x.AsyncCancel()
        return { ok: false }
    end if
    if msg.GetResponseCode() <> 200 then return { ok: false, code: msg.GetResponseCode() }
    d = ParseJson(msg.GetString())
    if d = invalid or d.ok <> true then return { ok: false }
    return d
end function

' ---------- Listas IPTV: Xtream pela API, identificação aceite pelo servidor, erros claros ----------

function iptvHost(url as string) as string
    p = Instr(1, url, "://")
    if p = 0 then return ""
    rest = Mid(url, p + 3)
    e = Instr(1, rest, "/")
    if e > 0 then rest = Left(rest, e - 1)
    return LCase(rest)
end function

function iptvUaList(url as string) as object
    out = []
    sec = CreateObject("roRegistrySection", "streambox")
    k = "iptvUa_" + iptvHost(url)
    if sec.Exists(k) then out.Push(sec.Read(k))
    for each ua in ["Hortencioflix/0.4 (Roku)", "Hortencioflix-Android/1.0", "VLC/3.0.20 LibVLC/3.0.20", "IPTVSmartersPlayer", "okhttp/4.12.0"]
        dup = false
        for each x in out
            if x = ua then dup = true
        end for
        if not dup then out.Push(ua)
    end for
    return out
end function

sub iptvUaRemember(url as string, ua as string)
    if ua = "" then return
    sec = CreateObject("roRegistrySection", "streambox")
    k = "iptvUa_" + iptvHost(url)
    if ua = "Hortencioflix/0.4 (Roku)"
        if sec.Exists(k) then sec.Delete(k)
    else
        sec.Write(k, ua)
    end if
    sec.Flush()
end sub

function iptvHttpErr(code as integer) as string
    if code = 401 or code = 403 then return "O servidor recusou o acesso (HTTP " + code.ToStr() + "): conta inválida, expirada ou com o máximo de ligações."
    if code = 404 then return "A lista não existe nesse endereço (HTTP 404)."
    if code >= 500 then return "O servidor da lista está com problemas (HTTP " + code.ToStr() + ")."
    if code <= 0 then return "O servidor não respondeu (endereço/porta errados ou servidor em baixo)."
    ' códigos fora do normal (ex.: 884, 456): é o painel do fornecedor a recusar o pedido
    if code >= 400 then return "O servidor recusou o pedido (HTTP " + code.ToStr() + "): o fornecedor bloqueia esta forma de pedir a lista."
    return "O servidor respondeu HTTP " + code.ToStr() + "."
end function

function httpGetUA(url as string, ua as string, timeoutMs as integer) as object
    x = CreateObject("roUrlTransfer")
    x.SetUrl(url)
    x.SetCertificatesFile("common:/certs/ca-bundle.crt")
    x.InitClientCertificates()
    x.EnableEncodings(true)
    x.RetainBodyOnError(true)
    x.AddHeader("User-Agent", ua)
    x.AddHeader("Accept", "*/*")
    port = CreateObject("roMessagePort")
    x.SetMessagePort(port)
    if not x.AsyncGetToString() then return { ok: false, code: 0, body: "" }
    msg = wait(timeoutMs, port)
    if type(msg) <> "roUrlEvent"
        x.AsyncCancel()
        return { ok: false, code: 0, body: "" }
    end if
    code = msg.GetResponseCode()
    return { ok: code >= 200 and code < 300, code: code, body: msg.GetString() }
end function

function qsParam(url as string, name as string) as string
    q = Instr(1, url, "?")
    if q = 0 then return ""
    for each kv in Mid(url, q + 1).Split("&")
        e = Instr(1, kv, "=")
        if e > 1 and LCase(Left(kv, e - 1)) = name
            return CreateObject("roUrlTransfer").Unescape(Mid(kv, e + 1))
        end if
    end for
    return ""
end function

function loadXtreamLive(url as string) as object
    srv = Left(url, Instr(1, LCase(url), "/get.php") - 1)
    user = qsParam(url, "username")
    pass = qsParam(url, "password")
    if srv = "" or user = "" then return { ok: false, fatal: false }
    esc = CreateObject("roUrlTransfer")
    base = srv + "/player_api.php?username=" + esc.Escape(user) + "&password=" + esc.Escape(pass)
    lastErr = "O servidor não respondeu."
    for each ua in iptvUaList(url)
        r = httpGetUA(base, ua, 30000)
        if not r.ok
            lastErr = iptvHttpErr(r.code)
        else
            d = ParseJson(r.body)
            if d = invalid or type(d) <> "roAssociativeArray" or d.user_info = invalid
                if Left(Left(r.body, 200).Trim(), 1) = "<" then lastErr = "O servidor respondeu com uma página web em vez da conta (bloqueado?)." else lastErr = "Resposta inesperada do servidor."
            else
                ui = d.user_info
                if axStr(ui.auth) = "0" then return { ok: false, fatal: true, url: url, error: "Utilizador ou palavra-passe errados." }
                st = LCase(sOr(ui.status))
                if st <> "" and st <> "active"
                    why = "Conta: " + sOr(ui.status)
                    if st = "expired" then why = "A conta expirou"
                    if st = "banned" then why = "A conta foi bloqueada pelo fornecedor"
                    if st = "disabled" then why = "A conta está desativada"
                    return { ok: false, fatal: true, url: url, error: why + "." }
                end if
                iptvUaRemember(url, ua)
                ' formato: m3u8 corre melhor na Roku; senão ts
                ext = "m3u8"
                if ui.allowed_output_formats <> invalid and type(ui.allowed_output_formats) = "roArray" and ui.allowed_output_formats.Count() > 0
                    hasM = false
                    for each f in ui.allowed_output_formats
                        if sOr(f) = "m3u8" then hasM = true
                    end for
                    if not hasM then ext = sOr(ui.allowed_output_formats[0])
                end if
                cats = {}
                catIds = []
                rc = httpGetUA(base + "&action=get_live_categories", ua, 30000)
                if rc.ok
                    ca = ParseJson(rc.body)
                    if ca <> invalid and type(ca) = "roArray"
                        for each c in ca
                            if c <> invalid
                                cid = axStr(c.category_id)
                                if cid <> ""
                                    cats[cid] = sOr(c.category_name)
                                    catIds.Push(cid)
                                end if
                            end if
                        end for
                    end if
                end if
                rc = invalid
                arr = invalid
                why = ""
                rs = httpGetUA(base + "&action=get_live_streams", ua, 90000)
                if rs.ok
                    arr = ParseJson(rs.body)
                    if arr = invalid or type(arr) <> "roArray" then why = "A lista de canais do servidor veio inválida ou grande demais."
                else
                    why = "A conta está ativa mas o servidor não enviou os canais (" + iptvHttpErr(rs.code) + ")"
                end if
                rs = invalid
                if arr = invalid or type(arr) <> "roArray" or arr.Count() = 0
                    ' lista inteira falhou (muito grande ou recusada): pede categoria a categoria
                    arr = []
                    tried = 0
                    misses = 0
                    for each cid in catIds
                        rp = httpGetUA(base + "&action=get_live_streams&category_id=" + esc.Escape(cid), ua, 25000)
                        part = invalid
                        if rp.ok then part = ParseJson(rp.body)
                        rp = invalid
                        if part <> invalid and type(part) = "roArray"
                            arr.Append(part)
                        else
                            misses = misses + 1
                        end if
                        tried = tried + 1
                        ' servidor que recusa tudo: não insiste nas centenas de categorias
                        if (tried >= 4 and misses = tried) or arr.Count() >= 15000 or tried >= 400 then exit for
                    end for
                    if arr.Count() = 0
                        if why = "" then why = "A conta está ativa mas não tem canais ao vivo."
                        return { ok: false, fatal: false, url: url, error: why }
                    end if
                end if
                groups = {}
                order = []
                total = 0
                for each o in arr
                    if o <> invalid
                        id = axStr(o.stream_id)
                        if id <> ""
                            g = "Outros"
                            ck = axStr(o.category_id)
                            if cats.DoesExist(ck) and cats[ck] <> "" then g = cats[ck]
                            if not groups.DoesExist(g)
                                groups[g] = []
                                order.Push(g)
                            end if
                            total = total + 1
                            nm = sOr(o.name)
                            if nm = "" then nm = "Canal " + total.ToStr()
                            num = total
                            nn = Int(Val(axStr(o.num)))
                            if nn > 0 then num = nn
                            groups[g].Push({ name: nm, logo: sOr(o.stream_icon), url: srv + "/live/" + user + "/" + pass + "/" + id + "." + ext, tid: sOr(o.epg_channel_id), num: num })
                            if total >= 15000 then exit for
                        end if
                    end if
                end for
                out = []
                for each g in order
                    out.Push({ title: g, channels: groups[g] })
                end for
                epg = srv + "/xmltv.php?username=" + esc.Escape(user) + "&password=" + esc.Escape(pass)
                return { ok: total > 0, fatal: total = 0, url: url, groups: out, total: total, epgUrl: epg, error: "A conta está ativa mas não tem canais ao vivo." }
            end if
        end if
    end for
    return { ok: false, fatal: false, url: url, error: lastErr }
end function

' número ou texto → texto (as APIs Xtream mandam ids das duas formas)
function axStr(v as dynamic) as string
    if v = invalid then return ""
    t = type(v)
    if t = "roString" or t = "String" then return v
    if t = "roInt" or t = "Integer" or t = "LongInteger" or t = "roLongInteger" then return v.ToStr()
    if t = "roFloat" or t = "Float" or t = "Double" or t = "roDouble" then return Int(v).ToStr()
    return ""
end function


' Direct VOD, separate from live TV. No provider URL is sent to subtitle services.
function directVodKind(url as string, title as string, ext = invalid as dynamic) as string
    lower = LCase(url)
    if Left(lower, 7) <> "http://" and Left(lower, 8) <> "https://" then return ""
    path = LCase(url.Split("?")[0].Split("#")[0])
    slash = Instr(Instr(1, path, "://") + 3, path, "/")
    if slash = 0 then return ""
    path = Mid(path, slash)
    parts = path.Split("/")
    if parts.Count() >= 5
        kind = parts[parts.Count() - 4]
        if kind = "live" then return ""
        if kind = "series" then return "series"
        if kind = "movie" then return "movie"
    end if
    if ext = invalid then ext = CreateObject("roRegex", "\.(mp4|mkv|avi|mov|m4v|wmv|webm)$", "i")
    if not ext.IsMatch(path) then return ""
    if directEpisodeParts(title) <> invalid then return "series"
    return "movie"
end function

function directAccount(url as string) as dynamic
    at = Instr(1, LCase(url), "/get.php?")
    if at <= 1 then return invalid
    srv = Left(url, at - 1)
    if Left(LCase(srv), 7) <> "http://" and Left(LCase(srv), 8) <> "https://" then return invalid
    user = qsParam(url, "username")
    pass = qsParam(url, "password")
    if user = "" or pass = "" then return invalid
    esc = CreateObject("roUrlTransfer")
    u = esc.Escape(user)
    p = esc.Escape(pass)
    return { srv: srv, u: u, p: p, api: srv + "/player_api.php?username=" + u + "&password=" + p }
end function

function directNumericId(value as dynamic, rx = invalid as dynamic) as string
    id = axStr(value)
    if Len(id) = 0 or Len(id) > 32 then return ""
    if rx = invalid then rx = CreateObject("roRegex", "^[0-9]+$", "")
    if not rx.IsMatch(id) then return ""
    return id
end function

function directExtension(value as dynamic, rx = invalid as dynamic) as string
    ext = LCase(axStr(value))
    if rx = invalid then rx = CreateObject("roRegex", "^[a-z0-9]{1,16}$", "")
    if not rx.IsMatch(ext) then return ""
    return ext
end function

function directReply(reply as object) as object
    code = reply.code
    if code = 401 or code = 403 then return { ok: false, forbidden: true, error: "O servidor recusou a conta Xtream." }
    if code = 429 then return { ok: false, limited: true, error: "O fornecedor limitou os pedidos. Tenta mais tarde." }
    if not reply.ok then return { ok: false, error: iptvHttpErr(code) }
    if Len(reply.body) > 12000000 then return { ok: false, oversized: true, error: "Resposta demasiado grande para esta Roku." }
    body = reply.body.Trim()
    first = Left(body, 1)
    if first <> "[" and first <> "{" then return { ok: false, error: "O servidor não devolveu um catálogo Xtream." }
    data = ParseJson(body)
    if type(data) = "roAssociativeArray" and type(data.user_info) = "roAssociativeArray"
        user = data.user_info
        status = LCase(sOr(user.status))
        refused = axStr(user.auth) = "0"
        if type(user.auth) = "Boolean" or type(user.auth) = "roBoolean" then refused = user.auth = false
        if refused or status = "expired" or status = "disabled" or status = "banned"
            return { ok: false, forbidden: true, error: "A conta Xtream está inválida, expirada ou desativada." }
        end if
    end if
    return { ok: data <> invalid, data: data, error: "Resposta Xtream incompleta." }
end function

function directStop(result as object) as boolean
    return result.forbidden = true or result.limited = true
end function

function directGet(account as object, url as string, action as string, timeout = 12000 as integer, attempts = 2 as integer) as object
    tried = 0
    last = { ok: false, error: "Não foi possível carregar o catálogo." }
    for each ua in iptvUaList(url)
        if tried >= attempts then exit for
        tried = tried + 1
        reply = httpGetUA(account.api + "&action=" + action, ua, timeout)
        last = directReply(reply)
        if directStop(last) or last.oversized = true or reply.code = 404 then return last
        if last.ok
            iptvUaRemember(url, ua)
            return last
        end if
    end for
    return last
end function

function directGetBatch(acc as object, url as string, actions as object, timeout as integer) as object
    urls = []
    for each action in actions
        urls.Push(acc.api + "&action=" + action)
    end for
    replies = httpGetMany(urls, timeout, 2, iptvUaList(url)[0])
    out = {}
    for i = 0 to actions.Count() - 1
        out[actions[i]] = directReply(replies[i])
    end for
    return out
end function

function directXtreamPlaylist(url as string) as object
    ' The original configured playlist only. Never switch accounts or repeat after an access refusal.
    response = httpGetUA(url, iptvUaList(url)[0], 11000)
    if response.code = 401 or response.code = 403 or response.code = 429 then return directReply(response)
    if not response.ok or Len(response.body) > 12000000 then return { ok: false }
    if Instr(1, Left(response.body, 256), "#EXTM3U") = 0 then return { ok: false }
    parsed = parseM3uBody(response.body, url, true)
    parsed.partial = true
    return parsed
end function

' Directory-first navigation: no full stream list is requested until explicitly needed.
function loadDirectDirectory(url as string) as object
    acc = directAccount(url)
    if acc = invalid then return { ok: false, error: "Conta Xtream inválida." }
    replies = directGetBatch(acc, url, ["get_vod_categories", "get_series_categories"], 6500)
    return directDirectoryFields(replies)
end function

function directDirectoryFields(replies as object) as object
    groups = []
    partial = false
    for each mt in ["movie", "series"]
        action = "get_vod_categories"
        prefix = "Filmes"
        if mt = "series"
            action = "get_series_categories"
            prefix = "Séries"
        end if
        reply = replies[action]
        if type(reply) <> "roAssociativeArray"
            partial = true
        else
            if directStop(reply) then return reply
            if reply.ok and type(reply.data) = "roArray"
                seen = {}
                for each entry in reply.data
                    if type(entry) = "roAssociativeArray"
                        cid = directNumericId(entry.category_id)
                        name = Left(sOr(entry.category_name).Trim(), 160)
                        if cid <> "" and name <> "" and not seen.DoesExist(cid)
                            if seen.Count() >= 1000
                                partial = true
                                exit for
                            end if
                            seen[cid] = true
                            groups.Push({ title: prefix + " · " + name, directoryId: cid, mediaType: mt, channels: invalid })
                        end if
                    end if
                end for
            else
                partial = true
            end if
        end if
    end for
    return { ok: groups.Count() > 0, directory: true, groups: groups, partial: partial, error: "O fornecedor não devolveu categorias utilizáveis." }
end function

function loadDirectCategory(url as string, mt as dynamic, categoryId as dynamic, categoryTitle as dynamic) as object
    acc = directAccount(url)
    cid = directNumericId(categoryId)
    if acc = invalid or cid = "" or (mt <> "movie" and mt <> "series") then return { ok: false, error: "Categoria inválida." }
    action = "get_vod_streams"
    if mt = "series" then action = "get_series"
    reply = directGet(acc, url, action + "&category_id=" + cid, 12000, 1)
    if not reply.ok then return reply
    return directCategoryFields(reply.data, acc, mt, cid, sOr(categoryTitle))
end function

function directCategoryFields(entries as dynamic, acc as object, mt as string, cid as string, title as string) as object
    if type(entries) <> "roArray" then return { ok: false, error: "Resposta da categoria inválida." }
    if directNumericId(cid) = "" or (mt <> "movie" and mt <> "series") then return { ok: false, error: "Categoria inválida." }
    prefix = "Filmes"
    if mt = "series" then prefix = "Séries"
    cats = {}
    ' The existing normalizer preserves exactly the same IDs and stream construction.
    cats[cid] = title
    selected = []
    partial = false
    for each entry in entries
        if type(entry) = "roAssociativeArray"
            actual = directNumericId(entry.category_id)
            if actual = "" or actual = cid
                selected.Push(entry)
                if selected.Count() >= 6001
                    partial = true
                    exit for
                end if
            else
                ' Some providers ignore category_id and return a global list. Never mix categories silently.
                partial = true
            end if
        end if
    end for
    state = { count: 0, partial: partial, byGroup: {}, order: [], seen: {}, groups: [] }
    appendDirectXtreamItems(state, selected, acc, mt, prefix, cats, cid)
    channels = []
    for each group in state.order
        channels.Append(state.byGroup[group])
    end for
    if entries.Count() > 0 and channels.Count() = 0 then state.partial = true
    return { ok: true, channels: channels, partial: state.partial, categoryId: cid, mediaType: mt }
end function

function loadDirectXtream(url as string) as object
    acc = directAccount(url)
    if acc = invalid then return { ok: false, error: "Conta Xtream inválida." }
    return loadDirectXtreamAccount(acc, url, invalid, directGetBatch, directXtreamPlaylist)
end function

function loadDirectXtreamAccount(acc as object, url as string, fetch = invalid as dynamic, batch = invalid as dynamic, playlist = invalid as dynamic) as object
    out = []
    total = 0
    partial = false
    prefetched = {}
    if batch <> invalid
        categories = batch(acc, url, ["get_vod_categories", "get_series_categories"], 6000)
        for each k in categories
            if directStop(categories[k]) then return categories[k]
            prefetched[k] = categories[k]
        end for
        streams = batch(acc, url, ["get_vod_streams", "get_series"], 8000)
        for each k in streams
            if directStop(streams[k]) then return streams[k]
            prefetched[k] = streams[k]
        end for
    end if
    for each mt in ["movie", "series"]
        result = loadDirectXtreamType(acc, url, mt, fetch, prefetched, batch)
        if directStop(result) then return result
        partial = partial or result.partial
        total = total + result.count
        out.Append(result.groups)
    end for
    if total = 0 and playlist <> invalid
        fallback = playlist(url)
        if fallback.ok or directStop(fallback) then return fallback
    end if
    if total = 0 and partial
        return { ok: false, partial: true, error: "O servidor não concluiu a leitura. Podes recarregar ou abrir a lista." }
    end if
    return { ok: total > 0, empty: total = 0, groups: out, total: total, partial: partial, error: "A conta não devolveu filmes nem séries." }
end function

function loadDirectXtreamType(acc as object, url as string, mt as string, fetch = invalid as dynamic, prefetched = invalid as dynamic, batch = invalid as dynamic) as object
    if fetch = invalid then fetch = directGet
    categoryAction = "get_vod_categories"
    streamAction = "get_vod_streams"
    prefix = "Filmes"
    if mt = "series"
        categoryAction = "get_series_categories"
        streamAction = "get_series"
        prefix = "Séries"
    end if
    state = { count: 0, partial: false, byGroup: {}, order: [], seen: {}, groups: [] }
    if prefetched <> invalid and prefetched.DoesExist(categoryAction)
        rc = prefetched[categoryAction]
    else
        rc = fetch(acc, url, categoryAction, 8000, 1)
    end if
    if directStop(rc) then return rc
    cats = {}
    ids = []
    categoryValid = rc.ok and type(rc.data) = "roArray"
    if categoryValid
        for each entry in rc.data
            if type(entry) = "roAssociativeArray"
                cid = directNumericId(entry.category_id)
                if cid <> "" and not cats.DoesExist(cid)
                    if ids.Count() >= 1000
                        state.partial = true
                        exit for
                    end if
                    cats[cid] = Left(sOr(entry.category_name), 160)
                    ids.Push(cid)
                end if
            end if
        end for
    end if
    if prefetched <> invalid and prefetched.DoesExist(streamAction)
        result = prefetched[streamAction]
    else
        result = fetch(acc, url, streamAction, 12000, 2)
    end if
    if directStop(result) then return result
    aggregateValid = result.ok and type(result.data) = "roArray"
    if aggregateValid and result.data.Count() > 0
        appendDirectXtreamItems(state, result.data, acc, mt, prefix, cats, "")
        if state.count = 0 then state.partial = true
    end if
    ' A timeout, HTTP 5xx, HTML or malformed JSON is not proof that the categories are empty.
    if state.count = 0 and ids.Count() > 0
        if ids.Count() > 12 then state.partial = true
        actions = []
        for i = 0 to ids.Count() - 1
            if i >= 12 then exit for
            actions.Push(streamAction + "&category_id=" + ids[i])
        end for
        pages = invalid
        if batch <> invalid then pages = batch(acc, url, actions, 11000)
        for i = 0 to actions.Count() - 1
            if state.count >= 6000 then exit for
            action = actions[i]
            if pages <> invalid
                page = pages[action]
            else
                page = fetch(acc, url, action, 6500, 1)
            end if
            if directStop(page) then return page
            if page.ok and type(page.data) = "roArray"
                before = state.count
                appendDirectXtreamItems(state, page.data, acc, mt, prefix, cats, ids[i])
                if page.data.Count() > 0 and state.count = before and not aggregateValid then state.partial = true
            else
                state.partial = true
            end if
        end for
        if state.count >= 6000 or (state.count = 0 and not aggregateValid) then state.partial = true
    else if state.count = 0 and (not aggregateValid or not categoryValid)
        state.partial = true
    end if
    for each group in state.order
        state.groups.Push({ title: group, channels: state.byGroup[group] })
    end for
    return state
end function

sub appendDirectXtreamItems(state as object, entries as object, acc as object, mt as string, prefix as string, cats as object, category as string)
    digitRx = CreateObject("roRegex", "^[0-9]+$", "")
    extensionRx = CreateObject("roRegex", "^[a-z0-9]{1,16}$", "")
    for each item in entries
        if state.count >= 6000
            state.partial = true
            return
        end if
        if type(item) = "roAssociativeArray"
            id = directNumericId(item.stream_id, digitRx)
            logo = sOr(item.stream_icon)
            if mt = "series"
                id = directNumericId(item.series_id, digitRx)
                logo = sOr(item.cover)
            end if
            ext = directMediaExtension(item.container_extension, extensionRx)
            title = Left(sOr(item.name).Trim(), 512)
            if id <> "" and title <> "" and not state.seen.DoesExist(id) and (mt = "series" or ext <> "")
                cid = directNumericId(item.category_id, digitRx)
                if cid = "" then cid = category
                group = prefix
                if cats.DoesExist(cid) and cats[cid] <> "" then group = prefix + " · " + cats[cid]
                if not state.byGroup.DoesExist(group)
                    state.byGroup[group] = []
                    state.order.Push(group)
                end if
                ch = { name: title, logo: Left(logo, 2048), mediaType: mt, url: "", num: 0 }
                wide = sessionDirectBackdrop(item.backdrop_path)
                if wide = "" then wide = sessionDirectBackdrop(item.backdrop)
                if wide <> "" then ch.backdrop = wide
                details = Left(sOr(item.plot).Trim(), 360)
                if details <> "" then ch.plot = details
                year = axStr(item.year)
                if year = "" then year = Left(sOr(item.releaseDate), 4)
                if Len(year) = 4 and digitRx.IsMatch(year) then ch.year = year
                if mt = "series"
                    ch.seriesId = id
                else
                    ch.vodId = id
                    ch.url = acc.srv + "/movie/" + acc.u + "/" + acc.p + "/" + id + "." + ext
                end if
                state.seen[id] = true
                state.byGroup[group].Push(ch)
                state.count = state.count + 1
            end if
        end if
    end for
end sub

function directMediaExtension(value as dynamic, rx = invalid as dynamic) as string
    if axStr(value) = "" then return "mp4"
    return directExtension(value, rx)
end function

' Metadata request stays on the configured account, uses a numeric provider ID, and never retries.
function loadDirectFilmMeta(url as string, vodId as dynamic) as object
    acc = directAccount(url)
    id = directNumericId(vodId)
    if acc = invalid or id = "" then return { ok: false }
    res = directGet(acc, url, "get_vod_info&vod_id=" + id, 6000, 1)
    if not res.ok then return { ok: false, forbidden: res.forbidden = true, limited: res.limited = true }
    return directFilmMetaFields(res.data)
end function

function directFilmMetaFields(data as dynamic) as object
    if type(data) <> "roAssociativeArray" then return { ok: false }
    info = data.info
    if type(info) <> "roAssociativeArray" then return { ok: false }
    plot = Left(sOr(info.plot).Trim(), 480)
    if plot = "" then plot = Left(sOr(info.description).Trim(), 480)
    backdrop = sessionDirectBackdrop(info.backdrop_path)
    if backdrop = "" then backdrop = sessionDirectBackdrop(info.backdrop)
    return { ok: plot <> "" or backdrop <> "", plot: plot, backdrop: backdrop }
end function

function loadDirectEpisodes(url as string, seriesId as dynamic) as object
    acc = directAccount(url)
    id = directNumericId(seriesId)
    if acc = invalid or id = "" then return { ok: false, error: "Série indisponível." }
    res = directGet(acc, url, "get_series_info&series_id=" + id)
    if not res.ok or type(res.data) <> "roAssociativeArray" then return { ok: false, error: "Não foi possível carregar os episódios." }
    episodes = directXtreamEpisodes(acc, res.data.episodes)
    episodes.editorial = directFilmMetaFields(res.data)
    return episodes
end function

function directXtreamEpisodes(acc as object, episodes as dynamic) as object
    out = []
    seen = {}
    if type(episodes) = "roAssociativeArray"
        for each key in episodes
            list = episodes[key]
            if type(list) = "roArray" then appendDirectXtreamEpisodes(out, seen, acc, list, directNumericId(key))
            if out.Count() >= 3000 then exit for
        end for
    else if type(episodes) = "roArray"
        appendDirectXtreamEpisodes(out, seen, acc, episodes, "1")
    else
        return { ok: false, error: "Resposta de episódios não reconhecida." }
    end if
    out.SortBy("order")
    return { ok: out.Count() > 0, channels: out, partial: out.Count() >= 3000, error: "Sem episódios disponíveis nesta conta." }
end function

sub appendDirectXtreamEpisodes(out as object, seen as object, acc as object, entries as object, defaultSeason as string)
    for each e in entries
        if out.Count() >= 3000 then return
        if type(e) = "roAssociativeArray"
            eid = directNumericId(e.id)
            ext = directMediaExtension(e.container_extension)
            ep = directNumericId(e.episode_num)
            if ep = "" then ep = directNumericId(e.episode)
            season = defaultSeason
            if e.season <> invalid then season = directNumericId(e.season)
            if eid <> "" and ext <> "" and season <> "" and Len(season) <= 3 and ep <> "" and Len(ep) <= 4 and Val(ep) > 0 and not seen.DoesExist(eid)
                seen[eid] = true
                label = "T" + season + "E" + ep
                out.Push({ name: label + " · " + Left(sOr(e.title), 512), marker: label, order: Int(Val(season)) * 10000 + Int(Val(ep)), mediaType: "series", num: 0, logo: "", url: acc.srv + "/series/" + acc.u + "/" + acc.p + "/" + eid + "." + ext })
            end if
        end if
    end for
end sub


' Parse episode markers without guessing an episode number from a movie title.
function directEpisodeParts(raw as string) as dynamic
    rx = CreateObject("roRegex", "^(.+?)[ ._-]+[st]([0-9]{1,3})[ ._-]*e([0-9]{1,4})([^0-9]|$)", "i")
    parts = rx.Match(raw)
    if parts.Count() < 4
        rx = CreateObject("roRegex", "^(.+?)[ ._-]+([0-9]{1,3})x([0-9]{1,4})([^0-9]|$)", "i")
        parts = rx.Match(raw)
    end if
    if parts.Count() < 4 then return invalid
    name = parts[1].Replace(".", " ").Replace("_", " ").Trim()
    season = Int(Val(parts[2]))
    episode = Int(Val(parts[3]))
    if name = "" or episode < 1 then return invalid
    marker = "T" + season.ToStr() + "E" + episode.ToStr()
    return { name: name, season: season, episode: episode, marker: marker, order: season * 10000 + episode }
end function

function directGroupSeries(entries as object) as object
    out = []
    grouped = {}
    for each ch in entries
        ep = invalid
        if ch.mediaType = "series" then ep = directEpisodeParts(sOr(ch.name))
        if ep = invalid
            out.Push(ch)
        else
            key = LCase(ep.name)
            if not grouped.DoesExist(key)
                group = { name: ep.name, logo: ch.logo, mediaType: "series", url: "", num: 0, directEpisodes: [], seen: {} }
                grouped[key] = group
                out.Push(group)
            end if
            group = grouped[key]
            url = sOr(ch.url)
            if url <> "" and not group.seen.DoesExist(url)
                group.seen[url] = true
                ch.marker = ep.marker
                ch.order = ep.order
                ch.name = ep.marker + " · " + ep.name
                group.directEpisodes.Push(ch)
            end if
        end if
    end for
    for each key in grouped
        group = grouped[key]
        group.directEpisodes.SortBy("order")
        group.Delete("seen")
    end for
    return out
end function


' Opaque identifiers only. Keep the exact URL in memory, never in VOD history.
function directTaskKey(value as string) as string
    if value = "" then return ""
    try
        bytes = CreateObject("roByteArray")
        bytes.FromAsciiString(value)
        digest = CreateObject("roEVPDigest")
        digest.Setup("sha256")
        result = LCase(sOr(digest.Process(bytes)))
        if Len(result) = 64 then return Left(result, 32)
    catch e
        ' Older firmware without a digest must not prevent playback.
    end try
    return ""
end function

sub directIndexEpisodes(entries as object)
    for each item in entries
        item.directKey = directTaskKey("video:" + sOr(item.url))
    end for
end sub

' Sample on the worker side before crossing SceneGraph's task result boundary.
function directHomeSample(channels as object, resumeKeys as dynamic, blockedTerms as dynamic) as object
    out = []
    if type(blockedTerms) <> "roArray" then return out
    wanted = {}
    if type(resumeKeys) = "roArray"
        for each id in resumeKeys
            if wanted.Count() >= 12 then exit for
            if type(id) = "roString" or type(id) = "String" then wanted[id] = true
        end for
    end if
    ordinary = 0
    for each item in channels
        if not directHomeBlocked(sOr(item.name), blockedTerms)
            if ordinary < 20
                out.Push(item)
                ordinary = ordinary + 1
                wanted.Delete(sOr(item.directKey))
            else if wanted.DoesExist(sOr(item.directKey))
                out.Push(item)
                wanted.Delete(sOr(item.directKey))
            end if
        end if
        if ordinary >= 20 and wanted.Count() = 0 then exit for
    end for
    return out
end function

' Terms originate in the existing parental policy; workers do not read the registry.
function directHomeBlocked(name as string, terms as object) as boolean
    value = " " + LCase(name) + " "
    for each term in terms
        if sOr(term) <> "" and Instr(1, value, sOr(term)) > 0 then return true
    end for
    return false
end function

' Search one authorised category in the worker, without transferring its full catalogue.
function loadDirectSearchCategory(url as string, mt as dynamic, categoryId as dynamic, categoryTitle as dynamic, query as dynamic, blockedTerms as dynamic) as object
    acc = directAccount(url)
    cid = directNumericId(categoryId)
    q = Left(sOr(query).Trim(), 120)
    if acc = invalid or cid = "" or (mt <> "movie" and mt <> "series") or Len(q) < 2 then return { ok: false, partial: true }
    if type(blockedTerms) <> "roArray" then return { ok: false, partial: true }
    if directHomeBlocked(sOr(categoryTitle), blockedTerms) then return { ok: false, partial: true }
    action = "get_vod_streams"
    if mt = "series" then action = "get_series"
    reply = directGet(acc, url, action + "&category_id=" + cid, 12000, 1)
    if not reply.ok then return reply
    return directSearchCategoryFields(reply.data, acc, mt, cid, sOr(categoryTitle), q, blockedTerms)
end function

function directSearchCategoryFields(entries as dynamic, acc as object, mt as string, cid as string, title as string, query as string, blockedTerms as dynamic) as object
    if type(entries) <> "roArray" or type(blockedTerms) <> "roArray" then return { ok: false, partial: true }
    if Len(query.Trim()) < 2 or directHomeBlocked(title, blockedTerms) then return { ok: false, partial: true }
    selected = []
    seen = {}
    partial = false
    tokens = directVodSearchText(query).Split(" ")
    nonAscii = CreateObject("roRegex", "[^ -~]", "")
    digits = CreateObject("roRegex", "^[0-9]+$", "")
    examined = 0
    for each entry in entries
        examined = examined + 1
        if examined > 20000
            partial = true
            exit for
        end if
        if type(entry) = "roAssociativeArray"
            actual = directNumericId(entry.category_id, digits)
            if actual <> "" and actual <> cid
                partial = true
            else
                name = sOr(entry.name)
                if not directHomeBlocked(name, blockedTerms) and directVodSearchMatches(name, tokens, nonAscii)
                    id = directNumericId(entry.stream_id, digits)
                    if mt = "series" then id = directNumericId(entry.series_id, digits)
                    if id <> "" and not seen.DoesExist(id)
                        if selected.Count() >= 80
                            partial = true
                            exit for
                        end if
                        seen[id] = true
                        selected.Push(entry)
                    else if id = ""
                        partial = true
                    end if
                end if
            end if
        else
            partial = true
        end if
    end for
    result = directCategoryFields(selected, acc, mt, cid, title)
    if result.ok
        result.partial = partial or result.partial = true
        if result.channels.Count() < selected.Count() then result.partial = true
    end if
    return result
end function
