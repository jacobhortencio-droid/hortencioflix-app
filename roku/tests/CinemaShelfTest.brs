sub main()
    movie = { id: "42", type: "movie" }
    series = { id: "42", type: "series" }
    rows = [{ title: "Resume", items: [movie] }, { title: "Films", items: [series, movie] }]
    result = cinemaShelfPosition(rows, "Films", "movie", "42")
    if result = invalid then stop
    if result[0] <> 1 or result[1] <> 1 then stop
    if cinemaShelfPosition(rows, "Films", "movie", "gone") <> invalid then stop
    if cinemaShelfPosition([], "Films", "movie", "42") <> invalid then stop
    if cinemaMenuAction(-1) <> "" or cinemaMenuAction(7) <> "" then stop
    if cinemaMenuAction(0) <> "home" or cinemaMenuAction(3) <> "iptv" then stop
    if cinemaMenuAction(4) <> "settings" or cinemaMenuAction(6) <> "torbox" then stop
    print "PASS_CINEMA_SHELF"
end sub
