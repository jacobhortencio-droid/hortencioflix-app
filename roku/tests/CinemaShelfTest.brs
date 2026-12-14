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
    print "PASS_CINEMA_SHELF"
end sub
