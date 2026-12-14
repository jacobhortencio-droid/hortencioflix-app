' Restore the same shelf and media after a content refresh. Older cached shelves have only a title.
function cinemaShelfPosition(rows as object, label as string, kind as string, mediaId as string, shelfKey = "" as string) as dynamic
    if mediaId = "" then return invalid
    rowIndex = 0
    position = invalid
    for each shelf in rows
        sameShelf = shelf.title = label
        if shelfKey <> "" then sameShelf = shelf.shelfKey = shelfKey
        if sameShelf and shelf.items <> invalid
            column = 0
            for each entry in shelf.items
                if entry.id = mediaId and entry.type = kind
                    ' A legacy title can identify more than one shelf. Do not jump to the wrong one.
                    if position <> invalid then return invalid
                    position = [rowIndex, column]
                    exit for
                end if
                column = column + 1
            end for
        end if
        rowIndex = rowIndex + 1
    end for
    return position
end function

function cinemaHeroVisualKey(kind as string, mediaId as string) as string
    if mediaId = "" then return ""
    return kind + ":" + mediaId
end function

function cinemaHeroRevealAllowed(previousKey as string, nextKey as string, reduceMotion as boolean) as boolean
    return nextKey <> "" and previousKey <> nextKey and not reduceMotion
end function

function cinemaMenuAction(index as integer) as string
    names = ["home", "search", "library", "iptv", "settings", "explore", "torbox"]
    if index < 0 or index >= names.Count() then return ""
    return names[index]
end function


function directHomeShelves(groups as object, locked as boolean) as object
    out = []
    seen = {}
    byType = { movie: 0, series: 0 }
    for each group in groups
        label = strOr(group.title)
        if type(group.channels) = "roArray" and (not locked or not isAdultText(label))
            items = []
            shelfKind = ""
            for each entry in group.channels
                id = strOr(entry.directKey)
                title = strOr(entry.name)
                kind = strOr(entry.mediaType)
                if kind = "movie" or kind = "series"
                    if byType[kind] < 5 and (shelfKind = "" or shelfKind = kind) and id <> "" and title <> "" and not seen.DoesExist(id)
                        if not locked or not isAdultText(title)
                            shelfKind = kind
                            seen[id] = true
                            items.Push({ id: id, type: kind, name: title, poster: strOr(entry.logo), info: label })
                            if items.Count() >= 20 then exit for
                        end if
                    end if
                end if
            end for
            if items.Count() > 0
                byType[shelfKind] = byType[shelfKind] + 1
                out.Push({ title: label, shelfKey: shelfKind + ":" + label, items: items })
            end if
        end if
    end for
    return out
end function
