sub main()
    movie = { id: "42", type: "movie" }
    series = { id: "42", type: "series" }
    rows = [{ title: "Resume", items: [movie] }, { title: "Films", items: [series, movie] }]
    result = cinemaShelfPosition(rows, "Films", "movie", "42")
    if result = invalid then stop
    if result[0] <> 1 or result[1] <> 1 then stop
    if cinemaShelfPosition(rows, "Films", "movie", "gone") <> invalid then stop
    if cinemaShelfPosition([], "Films", "movie", "42") <> invalid then stop
    print "PASS_CINEMA_SHELF"
end sub
