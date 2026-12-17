sub main()
    if catalogueSearchText("  Matrix   ") <> "Matrix" then stop
    if Len(catalogueSearchText(String(160, "a"))) <> 100 then stop
    if catalogueSearchFilter(0) <> "all" or catalogueSearchFilter(1) <> "movie" or catalogueSearchFilter(2) <> "series" then stop
    if catalogueSearchScope(0, 0, 0, false) <> "unconfigured" then stop
    if catalogueSearchScope(3, 0, 0, false) <> "unsupported" then stop
    if catalogueSearchScope(3, 0, 0, true) <> "partial" then stop
    if catalogueSearchScope(3, 2, 1, false) <> "partial" then stop
    if catalogueSearchScope(3, 2, 2, true) <> "partial" then stop
    if catalogueSearchScope(3, 2, 2, false) <> "complete" then stop

    if not catalogueAllowsSearch({id:"a", type:"movie", extra:[{name:"search", isRequired:true}]}) then stop
    if not catalogueAllowsSearch({id:"a", type:"series", extraRequired:["search"]}) then stop
    if not catalogueAllowsSearch({id:"a", type:"series", extraSupported:["search"], extra:[{name:"year", isRequired:false}]}) then stop
    if catalogueAllowsSearch({id:"a", type:"movie", extraSupported:["search"], extraRequired:["genre"]}) then stop
    if catalogueAllowsSearch({id:"a", type:"movie", extra:[{name:"search"},{name:"genre",isRequired:true}]}) then stop
    if catalogueAllowsSearch({id:"a", type:"tv", extraSupported:["search"]}) then stop
    if catalogueAllowsSearch({id:"", type:"movie", extraSupported:["search"]}) then stop
    if catalogueAllowsSearch(invalid) then stop
    if catalogueAllowsSearch({id:"a", type:"movie", extra:[1, invalid]}) then stop

    movie = { id: "42", type: "movie" }
    series = { id: "42", type: "series" }
    response = { rows: [{ title: "Mixed", items: [movie, series, invalid] }, { title: "Cinema", items: [movie] }, invalid] }
    a = catalogueSearchRows(response, "all")
    f = catalogueSearchRows(response, "series")
    if a.total <> 3 or a.count <> 3 or a.rows.Count() <> 2 then stop
    if f.total <> 3 or f.count <> 1 or f.rows.Count() <> 1 then stop
    if f.rows[0].title <> "Mixed" or f.rows[0].items[0].type <> "series" then stop
    if response.rows[0].items.Count() <> 3 then stop
    if catalogueSearchRows(invalid, "all").count <> 0 then stop

    if catalogueSearchState("unconfigured", true, false, 0, 0) <> "unconfigured" then stop
    if catalogueSearchState("unsupported", true, false, 0, 0) <> "unsupported" then stop
    if catalogueSearchState("partial", false, true, 0, 0) <> "retry" then stop
    if catalogueSearchState("complete", true, false, 0, 0) <> "empty" then stop
    if catalogueSearchState("complete", true, false, 2, 0) <> "filtered" then stop
    if catalogueSearchState("partial", true, true, 2, 1) <> "partial-results" then stop
    if catalogueSearchState("complete", true, false, 2, 1) <> "results" then stop
    if directVodSearchText("  ÁGUA À NOITE – CORAÇÃO  ") <> "agua a noite – coracao" then stop
    if directVodSearchText("Série Açúcar – Ação") <> "serie acucar – acao" then stop
    if not directVodSearchMatches("CORAÇÃO e Água", ["agua", "coracao"]) then stop
    if directVodSearchMatches("Coração e Água", ["agua", "deserto"]) then stop
    if not directVodSearchMatches("Something Searchable", ["search"], CreateObject("roRegex", "[^ -~]", "")) then stop
    if not directVodSearchMatches("Coração e Água", ["coracao"], CreateObject("roRegex", "[^ -~]", "")) then stop
    if not directVodSearchMatches("Qualquer título", [""]) then stop
    if directVodSearchIdentity("movie", "42") = directVodSearchIdentity("series", "42") then stop
    if directVodSearchIdentity("channel", "42") <> "" or directVodSearchIdentity("series", "") <> "" then stop
    carried = directVodSearchCarry({query:"  Matrix  ",filter:"movie"}, 7, "main")
    if carried = invalid then stop
    if carried.query <> "Matrix" or carried.filter <> "movie" then stop
    if not directVodSearchCarryCurrent(carried,7,"main") then stop
    if directVodSearchCarryCurrent(carried,8,"main") or directVodSearchCarryCurrent(carried,7,"other") then stop
    if directVodSearchCarry({query:" ",filter:"all"},7,"main") <> invalid then stop
    if directVodSearchCarry({query:"Série",filter:"bad"},7,"main").filter <> "all" then stop
    titles = [{mediaType:"movie",directKey:"2"},{mediaType:"series",directKey:"1"}]
    if directVodSearchAnchor(titles, "series:1", 0) <> 1 then stop
    if directVodSearchAnchor(titles, "movie:missing", 9) <> 1 then stop
    if directVodSearchAnchor([], "", 0) <> -1 then stop
    print "PASS_CATALOGUE_SEARCH"
end sub
