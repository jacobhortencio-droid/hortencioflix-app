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

function cinemaMenuEntries(direct as boolean) as object
    if direct then return [
        { label: "Início", action: "home", icon: "home" }
        { label: "Pesquisar", action: "search", icon: "search" }
        { label: "Catálogo", action: "vod", icon: "vod" }
        { label: "TV ao vivo", action: "iptv", icon: "live" }
        { label: "Definições", action: "settings", icon: "settings" }
    ]
    return [
        { label: "Início", action: "home", icon: "home" }
        { label: "Pesquisar", action: "search", icon: "search" }
        { label: "Biblioteca", action: "library", icon: "library" }
        { label: "TV ao vivo", action: "iptv", icon: "live" }
        { label: "Definições", action: "settings", icon: "settings" }
        { label: "Explorar", action: "explore", icon: "explore" }
        { label: "TorBox", action: "torbox", icon: "downloads" }
    ]
end function

function cinemaMenuAction(index as integer, direct = false as boolean) as string
    entries = cinemaMenuEntries(direct)
    if index < 0 or index >= entries.Count() then return ""
    return entries[index].action
end function

function cinemaRailWidth(expanded as boolean) as integer
    if expanded then return 330
    return 96
end function

' Only the first column hands Left to the sidebar. Preserve navigation between posters.
function cinemaRailEntryAllowed(key as string, fromRows as boolean, column as integer) as boolean
    if key = "back" then return true
    return key = "left" and (not fromRows or column = 0)
end function

' The presentation is a property of a stable shelf key, never of row position or translated title.
function cinemaHomeRowWide(shelfKey as string) as boolean
    return shelfKey = "home:continue"
end function

function cinemaHomeCardFrame(wide as boolean, amount as double) as object
    if amount < 0 then amount = 0
    if amount > 1 then amount = 1
    slotWidth = 264
    idleWidth = 202
    artHeight = 300
    if wide
        slotWidth = 384
        idleWidth = 338
        artHeight = 194
    end if
    width = idleWidth + Int((slotWidth - idleWidth) * amount)
    return { slotWidth: slotWidth, width: width, left: Int((slotWidth - width) / 2), artHeight: artHeight }
end function

' Bounded Netflix-inspired viewport; no mutation of the catalogue on each key.
function cinemaGlassTabs(direct as boolean) as object
    library = "Biblioteca"
    if direct then library = "Catálogo"
    return ["Pesquisar", "Início", "Séries", "Filmes", library, "TV ao vivo"]
end function

function cinemaGlassAction(index as integer, direct as boolean) as string
    library = "library"
    if direct then library = "vod"
    actions = ["search", "home", "series", "films", library, "iptv"]
    if index < 0 or index >= actions.Count() then return ""
    return actions[index]
end function

' Internal editorial tabs only; direct Films/Series open their existing catalogue screen.
function cinemaHomeSectionKey(kind as string) as string
    if kind = "movie" then return "movie"
    if kind = "series" then return "series"
    return "home"
end function

function cinemaHomeTabIndex(kind as string) as integer
    if kind = "series" then return 2
    if kind = "movie" then return 3
    return 1
end function

function cinemaHomeAnchorPosition(rows as object, anchor as dynamic, scope as string) as dynamic
    if type(anchor) <> "roAssociativeArray" or scope = "" then return invalid
    if anchor.scope <> scope then return invalid
    return cinemaShelfPosition(rows, strOr(anchor.label), strOr(anchor.kind), strOr(anchor.id), strOr(anchor.shelfKey))
end function

function cinemaGlassMove(counts as object, position as object, key as string) as dynamic
    if counts.Count() = 0 or position.Count() <> 2 then return invalid
    row = position[0]
    column = position[1]
    if row < 0 or row >= counts.Count() or counts[row] <= 0 then return invalid
    if column < 0 or column >= counts[row] then return invalid
    if key = "left" or key = "right"
        delta = 1
        if key = "left" then delta = -1
        candidate = column + delta
        if candidate >= 0 and candidate < counts[row] then return [row,candidate]
    else if key = "up" or key = "down"
        delta = 1
        if key = "up" then delta = -1
        candidate = row + delta
        while candidate >= 0 and candidate < counts.Count()
            if counts[candidate] > 0
                if column >= counts[candidate] then column = counts[candidate] - 1
                return [candidate,column]
            end if
            candidate = candidate + delta
        end while
    end if
    return position
end function

' Keep context at the end of a shelf without wrapping or duplicating the focused title.
function cinemaGlassNeighborIndices(column as integer, count as integer, limit as integer) as object
    indices = []
    if column < 0 or column >= count or limit <= 0 then return indices
    first = column + 1
    if count - first < limit then first = count - limit - 1
    if first < 0 then first = 0
    for i = first to count - 1
        if i <> column then indices.Push(i)
        if indices.Count() >= limit then exit for
    end for
    return indices
end function

' The compact strip predicts the same destination as D-pad, even in a shorter shelf.
function cinemaGlassPeek(counts as object, position as object, limit as integer) as dynamic
    if limit <= 0 then return invalid
    target = cinemaGlassMove(counts, position, "down")
    if target = invalid then return invalid
    direction = "down"
    if target[0] = position[0]
        target = cinemaGlassMove(counts, position, "up")
        direction = "up"
    end if
    if target = invalid then return invalid
    if target[0] = position[0] then return invalid
    first = target[1]
    if counts[target[0]] - first < limit then first = counts[target[0]] - limit
    if first < 0 then first = 0
    return { position: target, direction: direction, first: first }
end function

function cinemaGlassStage(poster as boolean, browse as boolean) as object
    if browse
        if poster then return { xy: [104,205], width: 342, height: 512, mode: "scaleToFit" }
        return { xy: [104,205], width: 912, height: 512, mode: "scaleToZoom" }
    end if
    if poster then return { xy: [1122,152], width: 336, height: 504, mode: "scaleToFit" }
    return { xy: [440,70], width: 1376, height: 774, mode: "scaleToZoom" }
end function

function cinemaBrowseEditorial(portrait as boolean) as object
    if portrait then return { outlineWidth: 342, title: [472,218], titleHeight: 142, info: [472,370], desc: [472,425], descHeight: 208, descLines: 5, width: 528 }
    return { outlineWidth: 912, title: [132,601], titleHeight: 102, info: [104,730], desc: [104,775], descHeight: 79, descLines: 2, width: 854 }
end function

function cinemaHeroStage(poster as boolean) as object
    if poster then return { xy: [1236,159], width: 313, height: 462, mode: "scaleToFit" }
    return { xy: [970,148], width: 846, height: 476, mode: "scaleToZoom" }
end function

function cinemaDirectState(sourcePresent as boolean, loading as boolean, hasRows as boolean, partial as boolean) as string
    if not sourcePresent then return "source"
    if loading then return "loading"
    if hasRows and partial then return "partial"
    if hasRows then return "ready"
    if partial then return "incomplete"
    return "empty"
end function

function directHomeShelves(groups as object, locked as boolean, targetIndex = invalid as dynamic) as object
    out = []
    seen = {}
    byType = { movie: 0, series: 0 }
    for each group in groups
        label = strOr(group.title)
        if type(group.channels) = "roArray" and (not locked or not isAdultText(label))
            itemsByType = { movie: [], series: [] }
            kindSeen = { movie: false, series: false }
            for each entry in group.channels
                id = strOr(entry.directKey)
                title = strOr(entry.name)
                kind = strOr(entry.mediaType)
                if (kind = "movie" or kind = "series") and id <> "" and title <> "" and (not locked or not isAdultText(title))
                    kindSeen[kind] = true
                    itemKey = kind + ":" + id
                    if byType[kind] < 5 and itemsByType[kind].Count() < 20 and not seen.DoesExist(itemKey)
                        seen[itemKey] = true
                        itemsByType[kind].Push({ id: id, type: kind, name: title, poster: strOr(entry.logo), bg: strOr(entry.backdrop), info: label, desc: strOr(entry.plot) })
                        if targetIndex <> invalid then targetIndex[itemKey] = { item: entry, group: label }
                    end if
                end if
            end for
            for each kind in ["movie", "series"]
                if itemsByType[kind].Count() > 0
                    byType[kind] = byType[kind] + 1
                    title = label
                    if kindSeen.movie and kindSeen.series
                        suffix = "Filmes"
                        if kind = "series" then suffix = "Séries"
                        title = label + " · " + suffix
                    end if
                    shelfKey = kind + ":" + label
                    if strOr(group.directoryId) <> "" and strOr(group.mediaType) = kind
                        shelfKey = kind + ":category:" + strOr(group.directoryId)
                    end if
                    out.Push({ title: title, shelfKey: shelfKey, items: itemsByType[kind] })
                end if
            end for
        end if
    end for
    return out
end function

function cinemaVodPageSize(catalogOnly as boolean, episodes as boolean) as integer
    if catalogOnly and not episodes then return 36
    return 150
end function

function cinemaVodBadge(kind as dynamic, year as string) as string
    title = "FILME"
    if kind = "series" then title = "SÉRIE"
    if Len(year) = 4 and CreateObject("roRegex", "^[0-9]{4}$", "").IsMatch(year) then title = title + "   ·   " + year
    return title + "   ·   DA TUA LISTA"
end function

function cinemaVodPrimaryAction(kind as dynamic, resume as boolean) as string
    if kind = "series" then return "Ver episódios"
    if resume then return "Retomar filme"
    return "Ver filme"
end function

function cinemaVodAnchorValid(anchor as object, generation as integer, page as integer, key as string) as boolean
    return key <> "" and anchor.generation = generation and anchor.page = page and anchor.key = key
end function

function cinemaVodPageIndex(value as string, count as integer, size as integer) as integer
    if not CreateObject("roRegex", "^[0-9]{1,4}$", "").IsMatch(value) or size <= 0 then return -1
    index = Int(Val(value)) - 1
    if index < 0 or index * size >= count then return -1
    return index
end function

function cinemaDestinationKind(name as dynamic) as string
    if name = "films" or name = "movie" then return "movie"
    if name = "series" then return "series"
    return ""
end function

function cinemaDestinationAllows(section as string, kind as dynamic) as boolean
    return section = "" or section = kind
end function

function cinemaDestinationName(section as string) as string
    if section = "movie" then return "Filmes"
    if section = "series" then return "Séries"
    return "Catálogo"
end function

function cinemaPrimaryAction(index as integer) as string
    keys = ["home", "films", "series", "iptv"]
    if index < 0 or index >= keys.Count() then return ""
    return keys[index]
end function

function cinemaTypedShelves(rows as object, section as string) as object
    if section = "" then return rows
    result = []
    for each shelf in rows
        visible = []
        if type(shelf.items) = "roArray"
            for each item in shelf.items
                if item.type = section then visible.Push(item)
            end for
        end if
        if visible.Count() > 0 then result.Push({ title: shelf.title, shelfKey: shelf.shelfKey, items: visible })
    end for
    return result
end function

' Decorative provider prefixes do not belong to the shelf label. Keep regions and names intact.
function cinemaCategoryLabel(title as string) as string
    text = title
    for each prefix in ["Filmes · ", "Séries · ", "VOD - ", "SRS - "]
        size = Len(prefix)
        if LCase(Left(text, size)) = LCase(prefix) and Len(text) > size then text = Mid(text, size + 1).Trim()
    end for
    if text = "" then return title
    return text
end function

function cinemaLiveProgressWidth(fraction as double, width as integer) as integer
    if width <= 0 or fraction <= 0 then return 0
    if fraction >= 1 then return width
    return Int(fraction * width)
end function

function cinemaProjectionTransition(reduce as boolean, visible as boolean, readyBefore as boolean) as string
    if reduce or not visible then return "instant"
    if readyBefore then return "dissolve"
    return "reveal"
end function

function cinemaProjectPosition(column as integer, count as integer) as string
    if count <= 1 or column < 0 or column >= count then return ""
    number = (column + 1).ToStr()
    total = count.ToStr()
    if Len(number) = 1 then number = "0" + number
    if Len(total) = 1 then total = "0" + total
    return number + " / " + total
end function

function cinemaProjectionAccepts(request as dynamic, focusedKey as string, currentScope as string, receivedUri as string) as boolean
    if type(request) <> "roAssociativeArray" then return false
    return focusedKey <> "" and currentScope <> "" and receivedUri <> "" and request.key = focusedKey and request.scope = currentScope and request.active = receivedUri
end function

' Choose a bounded, alternating set of real provider categories. Prefer recently added
' when named by the provider; never infer popularity or change the underlying catalogue.
function directHomeSeedPlan(groups as object, locked as boolean) as object
    byKind = { movie: [], series: [] }
    recent = { movie: [], series: [] }
    seen = {}
    rx = CreateObject("roRegex", "(recent|new added|rec[eé]m|novidades|adicionados)", "i")
    for each g in groups
        kind = strOr(g.mediaType)
        id = strOr(g.directoryId)
        title = strOr(g.title)
        if (kind = "movie" or kind = "series") and id <> "" and title <> "" and (not locked or not isAdultText(title))
            key = kind + ":" + id
            if not seen.DoesExist(key)
                seen[key] = true
                if rx.IsMatch(title)
                    if recent[kind].Count() < 2 then recent[kind].Push(g)
                else
                    if byKind[kind].Count() < 2 then byKind[kind].Push(g)
                end if
            end if
        end if
    end for
    for each kind in ["movie", "series"]
        recent[kind].Append(byKind[kind])
    end for
    out = []
    for i = 0 to 1
        for each kind in ["movie", "series"]
            if i < recent[kind].Count() then out.Push(recent[kind][i])
        end for
    end for
    return out
end function

' Include only history matches that exist in the selected account's actual response.
sub directHomeIncludeHistory(groups as object, history as object, sourceKey as string, locked as boolean, targetIndex as object)
    if sourceKey = "" then return
    wanted = {}
    for each h in history
        if h.s = sourceKey and h.done <> true and strOr(h.g) <> "" then wanted[h.g] = true
    end for
    if wanted.Count() = 0 then return
    for each g in groups
        if type(g.channels) = "roArray" and (not locked or not isAdultText(strOr(g.title)))
            for each entry in g.channels
                id = strOr(entry.directKey)
                key = strOr(entry.mediaType) + ":" + id
                if wanted.DoesExist(id) and (entry.mediaType = "movie" or entry.mediaType = "series") and (not locked or not isAdultText(strOr(entry.name)))
                    if not targetIndex.DoesExist(key) then targetIndex[key] = { item: entry, group: strOr(g.title) }
                end if
            end for
        end if
    end for
end sub

function directHomeContinue(index as object, history as object, sourceKey as string, locked as boolean) as object
    out = []
    if sourceKey = "" then return out
    for each h in history
        if h.s = sourceKey and h.done <> true and isNum(h.t) and isNum(h.d)
            if h.t >= 20 and h.d > h.t and h.d > 0
                for each kind in ["movie", "series"]
                    key = kind + ":" + strOr(h.g)
                    hit = index[key]
                    if hit <> invalid
                        it = hit.item
                        if (not locked or (not isAdultText(strOr(it.name)) and not isAdultText(strOr(hit.group)))) and (kind <> "movie" or h.v = h.g)
                            progress = CDbl(h.t) / h.d
                            out.Push({ id: strOr(it.directKey), type: kind, name: strOr(it.name), poster: strOr(it.logo), bg: strOr(it.backdrop), desc: strOr(it.plot), info: "Retomar · " + Int(progress*100).ToStr() + "%", progress: progress })
                            exit for
                        end if
                    end if
                end for
            end if
        end if
        if out.Count() >= 12 then exit for
    end for
    return out
end function
