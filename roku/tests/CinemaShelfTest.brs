sub main()
    movie = { id: "42", type: "movie" }
    series = { id: "42", type: "series" }
    rows = [{ title: "Resume", items: [movie] }, { title: "Films", items: [series, movie] }]
    result = cinemaShelfPosition(rows, "Films", "movie", "42")
    if result = invalid then stop
    if result[0] <> 1 or result[1] <> 1 then stop
    if cinemaShelfPosition(rows, "Films", "movie", "gone") <> invalid then stop
    if cinemaShelfPosition([], "Films", "movie", "42") <> invalid then stop
    ' Dois add-ons podem mostrar a mesma fila e o mesmo título.
    duplicate = [
        { title: "Continuar a ver", items: [movie] }
        { title: "Filmes populares", shelfKey: "catalog:a", items: [movie] }
        { title: "Filmes populares", shelfKey: "catalog:b", items: [series, movie] }
    ]
    result = cinemaShelfPosition(duplicate, "Filmes populares", "movie", "42", "catalog:b")
    if result = invalid then stop
    if result[0] <> 2 or result[1] <> 1 then stop
    if cinemaShelfPosition(duplicate, "Filmes populares", "movie", "42", "catalog:removed") <> invalid then stop
    if cinemaShelfPosition(duplicate, "Filmes populares", "movie", "42") <> invalid then stop
    duplicate[2].title = "Filmes mais vistos"
    result = cinemaShelfPosition(duplicate, "Filmes populares", "movie", "42", "catalog:b")
    if result = invalid then stop
    if result[0] <> 2 or result[1] <> 1 then stop
    result = cinemaShelfPosition(duplicate, "Filmes populares", "movie", "42")
    if result = invalid then stop
    if result[0] <> 1 or result[1] <> 0 then stop
    if cinemaMenuAction(-1) <> "" or cinemaMenuAction(7) <> "" then stop
    if cinemaMenuAction(0) <> "home" or cinemaMenuAction(3) <> "iptv" then stop
    if cinemaMenuAction(4) <> "settings" or cinemaMenuAction(6) <> "torbox" then stop
    directEntries = cinemaMenuEntries(true)
    if directEntries.Count() <> 5 or directEntries[2].label <> "Catálogo" then stop
    if cinemaMenuAction(2, true) <> "vod" or cinemaMenuAction(3, true) <> "iptv" then stop
    if cinemaMenuAction(4, true) <> "settings" or cinemaMenuAction(5, true) <> "" then stop
    if cinemaDirectState(false, true, false, false) <> "source" then stop
    if cinemaDirectState(true, true, false, false) <> "loading" then stop
    if cinemaDirectState(true, false, true, true) <> "partial" then stop
    if cinemaDirectState(true, false, true, false) <> "ready" then stop
    if cinemaDirectState(true, false, false, true) <> "incomplete" then stop
    if cinemaDirectState(true, false, false, false) <> "empty" then stop
    cache = { revision: "a", profile: "main", at: 100, result: { ok: true, partial: false } }
    if not rokuVodCacheMatches(cache, "a", "main", 200) then
        print "FAIL_CINEMA_CACHE_1"
        stop
    end if
    if rokuVodCacheMatches(cache, "b", "main", 200) or rokuVodCacheMatches(cache, "a", "other", 200) then
        print "FAIL_CINEMA_CACHE_2"
        stop
    end if
    if rokuVodCacheMatches(cache, "a", "main", 400) or rokuVodCacheMatches(cache, "a", "main", 90) then
        print "FAIL_CINEMA_CACHE_3"
        stop
    end if
    cache.result.partial = true
    if rokuVodCacheMatches(cache, "a", "main", 220) or not rokuVodCacheMatches(cache, "a", "main", 219) then
        print "FAIL_CINEMA_CACHE_5"
        stop
    end if
    if not rokuVodCacheBudget(12000, 10000000) or rokuVodCacheBudget(12001, 10000000) then
        print "FAIL_CINEMA_CACHE_6"
        stop
    end if
    if rokuVodCacheBudget(9000, 10000001) or rokuVodCacheBudget(0, 1) then
        print "FAIL_CINEMA_CACHE_7"
        stop
    end if
    if not rokuVodCacheBudget(4500, invalid) or rokuVodCacheBudget(4501, invalid) then
        print "FAIL_CINEMA_CACHE_8"
        stop
    end if
    for each screen in ["HomeScreen", "DetailsScreen", "DirectTitleScreen", "SearchScreen", "LibraryScreen", "IptvScreen", "SettingsScreen", "PlayerScreen"]
        if not cinemaOwnGlass(screen) then stop
    end for
    if cinemaOwnGlass("DiagnosticsScreen") or cinemaOwnGlass("") then stop
    if cinemaRailWidth(false) <> 96 or cinemaRailWidth(true) <> 330 then stop
    if not cinemaRailEntryAllowed("left", true, 0) or cinemaRailEntryAllowed("left", true, 1) then stop
    if not cinemaRailEntryAllowed("left", false, 1) or not cinemaRailEntryAllowed("back", true, 5) then stop
    if cinemaRailEntryAllowed("right", true, 0) or cinemaRailEntryAllowed("up", false, 0) then stop
    if not cinemaHomeRowWide("home:continue") or cinemaHomeRowWide("catalog:continue") or cinemaHomeRowWide("") then stop
    for each panoramic in [false, true]
        rest = cinemaHomeCardFrame(panoramic, 0.0)
        focus = cinemaHomeCardFrame(panoramic, 1.0)
        mid = cinemaHomeCardFrame(panoramic, 0.5)
        if rest.width >= mid.width or mid.width >= focus.width then stop
        if focus.width <> focus.slotWidth or focus.left <> 0 then stop
        if rest.left < 0 or rest.left + rest.width > rest.slotWidth then stop
        if mid.left < 0 or mid.left + mid.width > mid.slotWidth then stop
        if cinemaHomeCardFrame(panoramic, -0.2).width <> rest.width then stop
        if cinemaHomeCardFrame(panoramic, 1.5).width <> focus.width then stop
    end for
    if cinemaGlassAction(0,false) <> "search" or cinemaGlassAction(1,false) <> "home" then stop
    if cinemaGlassAction(4,true) <> "vod" or cinemaGlassAction(4,false) <> "library" then stop
    if cinemaGlassAction(5,true) <> "iptv" or cinemaGlassAction(-1,false) <> "" or cinemaGlassAction(6,false) <> "" then stop
    if cinemaGlassTabs(true)[4] <> "Catálogo" or cinemaGlassTabs(false)[4] <> "Biblioteca" then stop
    if cinemaHomeTabIndex("") <> 1 or cinemaHomeTabIndex("series") <> 2 or cinemaHomeTabIndex("movie") <> 3 then stop
    if cinemaHomeSectionKey("") <> "home" or cinemaHomeSectionKey("movie") <> "movie" or cinemaHomeSectionKey("series") <> "series" then stop
    sectionAnchor = {scope:"p:source:open",label:"Filmes populares",shelfKey:"catalog:b",kind:"movie",id:"42"}
    restoredSection = cinemaHomeAnchorPosition(duplicate,sectionAnchor,"p:source:open")
    if restoredSection = invalid then stop
    if restoredSection[0] <> 2 or restoredSection[1] <> 1 then stop
    if cinemaHomeAnchorPosition(duplicate,sectionAnchor,"other:source:open") <> invalid then stop
    if cinemaHomeAnchorPosition(duplicate,sectionAnchor,"p:source:locked") <> invalid then stop
    if cinemaHomeAnchorPosition(duplicate,invalid,"p:source:open") <> invalid then stop
    counts = [5,0,2,8]
    moved = cinemaGlassMove(counts,[0,4],"down")
    if moved[0] <> 2 or moved[1] <> 1 then stop
    moved = cinemaGlassMove(counts,moved,"left")
    if moved[0] <> 2 or moved[1] <> 0 then stop
    moved = cinemaGlassMove(counts,moved,"up")
    if moved[0] <> 0 or moved[1] <> 0 then stop
    moved = cinemaGlassMove(counts,moved,"left")
    if moved[0] <> 0 or moved[1] <> 0 then stop
    moved = cinemaGlassMove(counts,[3,7],"right")
    if moved[0] <> 3 or moved[1] <> 7 then stop
    if cinemaGlassMove([], [0,0],"right") <> invalid then stop
    if cinemaGlassMove(counts,[1,0],"down") <> invalid then stop
    neighbors = cinemaGlassNeighborIndices(0,10,3)
    if neighbors.Count() <> 3 or neighbors[0] <> 1 or neighbors[2] <> 3 then stop
    neighbors = cinemaGlassNeighborIndices(9,10,3)
    if neighbors.Count() <> 3 or neighbors[0] <> 6 or neighbors[2] <> 8 then stop
    neighbors = cinemaGlassNeighborIndices(8,10,3)
    if neighbors.Count() <> 3 or neighbors[0] <> 6 or neighbors[2] <> 9 then stop
    if cinemaGlassNeighborIndices(0,1,3).Count() <> 0 or cinemaGlassNeighborIndices(-1,10,3).Count() <> 0 then stop
    peek = cinemaGlassPeek([20,0,3,20],[0,17],7)
    if peek.position[0] <> 2 or peek.position[1] <> 2 or peek.first <> 0 or peek.direction <> "down" then stop
    peek = cinemaGlassPeek([20,20],[0,18],7)
    if peek.position[1] <> 18 or peek.first <> 13 then stop
    peek = cinemaGlassPeek([20,20],[1,18],7)
    if peek.position[0] <> 0 or peek.direction <> "up" then stop
    if cinemaGlassPeek([20],[0,5],7) <> invalid then stop
    if cinemaGlassPeek([20,20],[0,5],0) <> invalid then stop
    initialPortrait = cinemaGlassStage(true,false)
    if initialPortrait.xy[1]+initialPortrait.height > 664 or initialPortrait.height <> 504 then stop
    active = cinemaGlassStage(false,true)
    if active.xy[0] <> 104 or active.width <> 912 or active.height <> 512 then stop
    portraitActive = cinemaGlassStage(true,true)
    if portraitActive.xy[0] <> 104 or portraitActive.xy[0]+portraitActive.width > 1016 or portraitActive.mode <> "scaleToFit" then stop
    portraitEditorial = cinemaBrowseEditorial(true)
    if portraitEditorial.title[0] < portraitActive.xy[0]+portraitActive.width or portraitEditorial.title[0]+portraitEditorial.width > 1016 then stop
    if portraitEditorial.desc[1]+portraitEditorial.descHeight > 717 then stop
    if cinemaBrowseEditorial(false).outlineWidth <> active.width then stop
    wide = cinemaHeroStage(false)
    portrait = cinemaHeroStage(true)
    if wide.width <= wide.height or wide.mode <> "scaleToZoom" then stop
    if wide.xy[0] + wide.width > 1816 or wide.xy[1] + wide.height > 632 then stop
    if portrait.xy[0] + portrait.width > 1816 or portrait.xy[1] + portrait.height > 632 then stop
    if portrait.width >= portrait.height or portrait.mode <> "scaleToFit" then stop
    if directEntries[2].icon <> "vod" or cinemaMenuEntries(false)[2].icon <> "library" then stop
    if cinemaVodPageSize(true, false) <> 36 or cinemaVodPageSize(true, true) <> 150 then stop
    if cinemaVodPageSize(false, false) <> 150 then stop
    if cinemaVodPageIndex("205", 7378, 36) <> 204 or cinemaVodPageIndex("206", 7378, 36) <> -1 then stop
    if cinemaVodPageIndex("0", 7378, 36) <> -1 or cinemaVodPageIndex("1e2", 7378, 36) <> -1 then stop
    if cinemaVodPageIndex("1", 0, 36) <> -1 then stop
    if cinemaVodBadge("series", "2026") <> "SÉRIE   ·   2026   ·   DA TUA LISTA" then stop
    if cinemaVodBadge("movie", "test") <> "FILME   ·   DA TUA LISTA" then stop
    if cinemaVodPrimaryAction("series", true) <> "Ver episódios" or cinemaVodPrimaryAction("movie", true) <> "Retomar filme" then stop
    if cinemaVodPrimaryAction("movie", false) <> "Ver filme" then stop
    anchor = { key: "confirmed", page: 11, generation: 5 }
    if not cinemaVodAnchorValid(anchor, 5, 11, "confirmed") then stop
    if cinemaVodAnchorValid(anchor, 6, 11, "confirmed") or cinemaVodAnchorValid(anchor, 5, 12, "confirmed") then stop
    if cinemaVodAnchorValid(anchor, 5, 11, "other") or cinemaVodAnchorValid(anchor, 5, 11, "") then stop
    if cinemaPrimaryAction(0) <> "home" or cinemaPrimaryAction(1) <> "films" then stop
    if cinemaPrimaryAction(2) <> "series" or cinemaPrimaryAction(3) <> "iptv" then stop
    if cinemaPrimaryAction(-1) <> "" or cinemaPrimaryAction(4) <> "" then stop
    if cinemaDestinationKind("films") <> "movie" or cinemaDestinationKind("series") <> "series" or cinemaDestinationKind("iptv") <> "" then stop
    if cinemaDestinationName("movie") <> "Filmes" or cinemaDestinationName("series") <> "Séries" then stop
    if cinemaDestinationAllows("movie", "series") or cinemaDestinationAllows("series", "movie") then stop
    if not cinemaDestinationAllows("", "series") or not cinemaDestinationAllows("movie", "movie") then stop
    two = [{title:"Mistura", shelfKey:"p", items:[{id:"9",type:"movie"},{id:"9",type:"series"}]},{title:"Vazio",items:[]}]
    onlyFilms = cinemaTypedShelves(two, "movie")
    onlySeries = cinemaTypedShelves(two, "series")
    if onlyFilms.Count() <> 1 or onlyFilms[0].items.Count() <> 1 or onlyFilms[0].items[0].type <> "movie" then stop
    if onlySeries.Count() <> 1 or onlySeries[0].shelfKey <> "p" or onlySeries[0].items[0].type <> "series" then stop
    if two[0].items.Count() <> 2 then stop
    if cinemaCategoryLabel("Séries · SRS - Spain [ES]") <> "Spain [ES]" then stop
    if cinemaCategoryLabel("Filmes · VOD - Novo [PT]") <> "Novo [PT]" then stop
    if cinemaCategoryLabel("Clássicos VOD - Lisboa") <> "Clássicos VOD - Lisboa" then stop
    if cinemaLiveProgressWidth(-0.1, 480) <> 0 or cinemaLiveProgressWidth(1.2, 480) <> 480 then stop
    if cinemaLiveProgressWidth(0.25, 480) <> 120 or cinemaLiveProgressWidth(0.5, 0) <> 0 then stop
    if directTitleAction("movie", true) <> "play" or directTitleAction("movie", false) <> "details" then stop
    if directTitleAction("series", true) <> "episodes" or directTitleAction("channel", true) <> "" then stop
    rec = {s:"a",g:"title",v:"episode",t:50,d:100,done:false}
    presentation = directTitleHistoryPresentation(rec,"a","title","episode")
    if presentation.state <> "resume" or presentation.percent <> 50 or presentation.fraction <> 0.5 then stop
    if directTitleHistoryPresentation(rec,"b","title","episode").state <> "new" then stop
    if directTitleHistoryPresentation(rec,"a","title","other").state <> "new" then stop
    if directTitleHistoryPresentation(rec,"a","other","episode").state <> "new" then stop
    rec.done = true
    if directTitleHistoryPresentation(rec,"a","title","episode").percent <> 100 then stop
    rec.done = false
    rec.d = 0
    if directTitleHistoryPresentation(rec,"a","title","episode").state <> "new" then stop
    if directTitleIndexKey("movie", "same") = directTitleIndexKey("series", "same") then stop
    film = { mediaType: "movie", directKey: "same", name: "A noite", url: "https://alpha.invalid/movie/u/p/42.mp4" }
    serie = { mediaType: "series", directKey: "same", name: "Fronteira", seriesId: "42" }
    group = [{ title: "Seleção", channels: [film, serie] }]
    index = {}
    shelves = directHomeShelves(group, false, index)
    if shelves.Count() <> 2 or index.Count() <> 2 then stop
    if shelves[0].items[0].url <> invalid or shelves[1].items[0].seriesId <> invalid then stop
    if index["movie:same"].item.url <> film.url or index["series:same"].item.seriesId <> "42" then stop
    plan = directHomeSeedPlan([{ title:"Filmes · Drama", mediaType:"movie", directoryId:"1" }, {title:"Filmes · New added",mediaType:"movie",directoryId:"2"}, {title:"Séries · Recent",mediaType:"series",directoryId:"2"}, {title:"XXX",mediaType:"series",directoryId:"3"}], true)
    if plan.Count() <> 3 or plan[0].directoryId <> "2" or plan[0].mediaType <> "movie" or plan[1].mediaType <> "series" or plan[2].directoryId <> "1" then stop
    history = [{s:"a",g:"same",v:"same",t:50,d:100,done:false}, {s:"other",g:"same",v:"same",t:30,d:100,done:false}]
    resume = directHomeContinue(index, history, "a", false)
    if resume.Count() <> 1 or resume[0].type <> "movie" or resume[0].progress <> 0.5 then stop
    history[0].done = true
    if directHomeContinue(index, history, "a", false).Count() <> 0 then stop
    history[0].done = false
    extra = {mediaType:"movie",directKey:"extra",name:"Outro"}
    extraIndex = {}
    directHomeIncludeHistory([{title:"Drama",channels:[extra]}],[{s:"a",g:"extra",done:false}],"a",false,extraIndex)
    if not extraIndex.DoesExist("movie:extra") then stop
    if directHomeContinue(extraIndex, history, "a", false).Count() <> 0 then stop
    selection = { item: film, group: "Seleção", mode: "xtream", profile: "main", source: "https://alpha.invalid/get.php", sourceKey: "a" }
    if not directTitleScopeMatches(selection, "xtream", "main", selection.source, false, false) then stop
    if directTitleScopeMatches(selection, "m3u", "main", selection.source, false, false) then stop
    if directTitleScopeMatches(selection, "xtream", "other", selection.source, false, false) then stop
    if directTitleScopeMatches(selection, "xtream", "main", selection.source, true, false) then stop
    if directTitleScopeMatches(selection, "xtream", "main", "https://beta.invalid/get.php", false, false) then stop
    selection.group = "XXX"
    if directTitleScopeMatches(selection, "xtream", "main", selection.source, false, true) then stop
    selection.group = "Seleção"
    request = directTitleMedia(selection, film, [], true)
    if request = invalid or request.url <> film.url or request.format <> "mp4" or request.directGroupKey <> film.directKey then stop
    if request.directSource <> selection.source or request.directProfile <> "main" or not request.autoResume then stop
    if directTitleMedia(selection, { directKey: "same", url: "https://beta.invalid/movie/not-the-film.mp4" }, [], false) <> invalid then stop
    ep1 = { directKey: "ep1", marker: "T1E1", name: "Primeiro", url: "https://alpha.invalid/series/u/p/1.mp4" }
    ep2 = { directKey: "ep2", marker: "T1E2", name: "Segundo", url: "https://alpha.invalid/series/u/p/2.mp4" }
    selection.item = serie
    request = directTitleMedia(selection, ep2, [ep1, ep2], false)
    if request = invalid or request.url <> ep2.url or request.epIndex <> 1 or request.episodes.Count() <> 2 then stop
    if request.directGroupKey <> serie.directKey or request.directVideoKey <> ep2.directKey or request.title <> "Fronteira T1E2" then stop
    if directTitleMedia(selection, ep2, [ep1], false) <> invalid then stop
    if directTitleEpisodeStart([ep1, ep2], { v: "ep1", done: true }) <> 1 then stop
    if directTitleEpisodeStart([ep1, ep2], { v: "ep2", done: false }) <> 1 then stop
    seasons = directTitleSeasons([{ marker: "T2E1" }, { marker: "T1E1" }, { marker: "T2E2" }, { marker: "T0E1" }, { marker: "" }])
    if seasons.Count() <> 4 or seasons[0].number <> 1 or seasons[1].number <> 2 or seasons[2].number <> 0 or seasons[3].number <> -1 then stop
    if seasons[1].indices.Count() <> 2 or seasons[1].indices[1] <> 2 then stop
    seasonPosition = directTitleSeasonPosition(seasons, 2)
    if seasonPosition.season <> 1 or seasonPosition.index <> 1 then stop
    if directTitleSeasons([]).Count() <> 0 then stop
    if cinemaProjectionTransition(true, true, true) <> "instant" then stop
    if cinemaProjectionTransition(false, false, true) <> "instant" then stop
    if cinemaProjectionTransition(false, true, false) <> "reveal" or cinemaProjectionTransition(false, true, true) <> "dissolve" then stop
    if cinemaProjectPosition(0, 1) <> "" or cinemaProjectPosition(-1, 9) <> "" or cinemaProjectPosition(9, 9) <> "" then stop
    if cinemaProjectPosition(1, 9) <> "02 / 09" or cinemaProjectPosition(12, 18) <> "13 / 18" then stop
    projection = { key: "movie:one", scope: "profile:source-a", active: "https://images.invalid/one.jpg" }
    if not cinemaProjectionAccepts(projection, "movie:one", "profile:source-a", projection.active) then stop
    if cinemaProjectionAccepts(projection, "movie:two", "profile:source-a", projection.active) then stop
    if cinemaProjectionAccepts(projection, "movie:one", "profile:source-b", projection.active) then stop
    if cinemaProjectionAccepts(projection, "movie:one", "profile:source-a", "https://images.invalid/stale.jpg") then stop
    if cinemaProjectionAccepts(invalid, "movie:one", "profile:source-a", projection.active) then stop
    selected = cinemaHeroVisualKey("series", "42")
    if selected = cinemaHeroVisualKey("movie", "42") then stop
    if cinemaHeroVisualKey("series", "") <> "" then stop
    if not cinemaHeroRevealAllowed("", selected, false) then stop
    if not cinemaHeroRevealAllowed(cinemaHeroVisualKey("series", "41"), selected, false) then stop
    if cinemaHeroRevealAllowed(selected, selected, false) then stop
    if cinemaHeroRevealAllowed("", selected, true) then stop
    if cinemaHeroRevealAllowed(selected, "", false) then stop
    if not rokuVodMatches("https://provider.invalid/get.php?username=u&password=p", "xtream") then stop
    if rokuVodMatches("https://provider.invalid/get.php?username=u&password=p", "m3u") then stop
    if rokuVodMatches("https://provider.invalid/movies.m3u", "xtream") then stop
    if not rokuVodMatches("https://provider.invalid/movies.m3u", "m3u") then stop
    if rokuVodMatches("ftp://provider.invalid/movies.m3u", "m3u") then stop
    vod = [{ title: "Seleção", channels: [{directKey:"a", name:"Filme 1", mediaType:"movie", url:"https://provider.invalid/private"}, {directKey:"x", name:"Adulto", mediaType:"movie"}] },
           { title: "Séries", channels: [{directKey:"b", name:"Série", mediaType:"series"}] },
           { title: "Filmes repetidos", channels: [{directKey:"a", name:"Mesmo filme", mediaType:"movie"}] }]
    shelves = directHomeShelves(vod, true)
    if shelves.Count() <> 2 or shelves[0].items.Count() <> 1 then stop
    if shelves[0].items[0].id <> "a" or shelves[1].items[0].id <> "b" then stop
    if shelves[0].items[0].url <> invalid then stop
    named = [{title:"Drama",directoryId:"7",mediaType:"movie",channels:[{directKey:"one",name:"Um",mediaType:"movie"}]}, {title:"Drama",directoryId:"8",mediaType:"movie",channels:[{directKey:"two",name:"Dois",mediaType:"movie"}]}]
    stable = directHomeShelves(named,false)
    if stable.Count() <> 2 or stable[0].shelfKey = stable[1].shelfKey then stop
    named[1].title = "Drama renovado"
    stable = directHomeShelves(named,false)
    restored = cinemaShelfPosition(stable,"Drama","movie","two","movie:category:8")
    if restored = invalid then stop
    if restored[0] <> 1 or restored[1] <> 0 then stop
    mixed = [{ title: "Categoria mista", channels: [{directKey:"film", name:"Filme", mediaType:"movie"}, {directKey:"show", name:"Série", mediaType:"series"}] }]
    classified = directHomeShelves(mixed, false)
    if classified.Count() <> 2 then stop
    if classified[0].title <> "Categoria mista · Filmes" or classified[0].items[0].id <> "film" then stop
    if classified[1].title <> "Categoria mista · Séries" or classified[1].items[0].id <> "show" then stop
    original = "https://TV.invalid/Target/get.php?username=ContaA&password=old"
    rotated = "https://tv.invalid/Target/get.php?output=mpegts&password=new&username=ContaA"
    other = "https://tv.invalid/Target/get.php?username=ContaB&password=new"
    if rokuXtreamIdentity(original) = "" or rokuXtreamIdentity(original) <> rokuXtreamIdentity(rotated) then stop
    if rokuXtreamIdentity(rotated) = rokuXtreamIdentity(other) then stop
    if rokuXtreamIdentity(rotated) <> rokuXtreamIdentity("https://tv.invalid:443/Target/get.php?username=ContaA&password=new") then stop
    if rokuXtreamIdentity(rotated) = rokuXtreamIdentity("https://tv.invalid/target/get.php?username=ContaA&password=new") then stop
    if rokuXtreamIdentity("https://tv.invalid/get.php?xusername=ContaA&password=a") <> "" then stop
    if not rokuVodKeyMatch("old", "opaque", "old") then stop
    if not rokuVodKeyMatch("opaque", "opaque", "other") then stop
    if rokuVodKeyMatch("removed", "other", "else") then stop
    if not rokuDirectRequestCurrent("main", "main", "sourceA", "sourceA", false) then stop
    if rokuDirectRequestCurrent("main", "main", "sourceA", "sourceB", false) then stop
    if rokuDirectRequestCurrent("main", "main", "sourceA", "", false) then stop
    if rokuDirectRequestCurrent("main", "secondary", "sourceA", "sourceA", false) then stop
    if rokuDirectRequestCurrent("main", "main", "sourceA", "sourceA", true) then stop
    print "PASS_CINEMA_SHELF"
end sub
