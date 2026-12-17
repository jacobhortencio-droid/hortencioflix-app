' Catalogue-only episode model. IDs are kept unchanged for source dispatch.
function episodeDetailsBuild(videos as dynamic) as object
    result = { seasons: [], regular: [], all: [] }
    if type(videos) <> "roArray" then return result
    groups = {}
    seen = {}
    order = []
    for each v in videos
        if type(v) = "roAssociativeArray"
            id = strOr(v.id)
            s = Int(numOr(v.season, 0))
            e = Int(numOr(v.episode, numOr(v.number, 0)))
            if id <> "" and s >= 0 and e >= 0 and not seen.DoesExist(id)
                seen[id] = true
                key = s.ToStr()
                if not groups.DoesExist(key)
                    groups[key] = []
                    order.Push({ s: s, sk: s })
                end if
                name = strOr(v.name)
                if name = "" then name = strOr(v.title)
                overview = strOr(v.overview)
                if overview = "" then overview = strOr(v.description)
                groups[key].Push({ id: id, s: s, e: e, sk: e, label: "T" + s.ToStr() + " E" + e.ToStr(), name: name, overview: overview, released: strOr(v.released) })
            end if
        end if
    end for
    order.SortBy("sk")
    ' Specials follow all numbered seasons, even with unusually high season numbers.
    for pass = 0 to 1
        for each o in order
            if (pass = 0 and o.s > 0) or (pass = 1 and o.s = 0)
                eps = groups[o.s.ToStr()]
                eps.SortBy("sk")
                title = "Temporada " + o.s.ToStr()
                if o.s = 0 then title = "Especiais"
                result.seasons.Push({ s: o.s, title: title, eps: eps })
                result.all.Append(eps)
                if o.s > 0 then result.regular.Append(eps)
            end if
        end for
    end for
    return result
end function

function episodeDetailsFind(episodes as object, id as string) as integer
    if id = "" then return -1
    for i = 0 to episodes.Count() - 1
        if episodes[i].id = id then return i
    end for
    return -1
end function

' An unknown library video must never mark the entire season as watched.
function episodeDetailsHistory(episodes as object, id as string, finished as boolean) as object
    result = {}
    index = episodeDetailsFind(episodes, id)
    if index < 0 then return result
    last = index - 1
    if finished then last = index
    for i = 0 to last
        ep = episodes[i]
        result[ep.s.ToStr() + ":" + ep.e.ToStr()] = true
    end for
    return result
end function

function episodeDetailsProgress(position as dynamic, duration as dynamic) as integer
    if not isNum(position) or not isNum(duration) then return 0
    if duration <= 0 or position <= 0 then return 0
    if position >= duration then return 100
    return Int(100 * CDbl(position) / duration)
end function
