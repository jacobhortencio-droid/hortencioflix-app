' Restore within the original shelf, even when playback inserts a new row.
function cinemaShelfPosition(rows as object, label as string, kind as string, mediaId as string) as dynamic
    if mediaId = "" then return invalid
    rowIndex = 0
    for each shelf in rows
        if shelf.title = label and shelf.items <> invalid
            column = 0
            for each entry in shelf.items
                if entry.id = mediaId and entry.type = kind then return [rowIndex, column]
                column = column + 1
            end for
        end if
        rowIndex = rowIndex + 1
    end for
    return invalid
end function
