' A single title already selected from the provider response. Never resolve by display name.
function directTitleIndexKey(kind as string, id as string) as string
    if id = "" or (kind <> "movie" and kind <> "series") then return ""
    return kind + ":" + id
end function

function directTitleAction(kind as string, fromWatchAction as boolean) as string
    if kind = "movie" and fromWatchAction then return "play"
    if kind = "movie" then return "details"
    if kind = "series" then return "episodes"
    return ""
end function

function directTitleScopeMatches(selection as dynamic, mode as string, profile as string, currentUrl as string, kids as boolean, locked as boolean) as boolean
    if type(selection) <> "roAssociativeArray" then return false
    item = selection.item
    if type(item) <> "roAssociativeArray" then return false
    if mode <> "xtream" and mode <> "m3u" then return false
    if selection.mode <> mode or strOr(selection.sourceKey) = "" then return false
    if not rokuDirectRequestCurrent(strOr(selection.profile), profile, strOr(selection.source), currentUrl, kids) then return false
    if locked and (isAdultText(strOr(item.name)) or isAdultText(strOr(selection.group))) then return false
    return directTitleIndexKey(strOr(item.mediaType), strOr(item.directKey)) <> ""
end function

function directTitleCurrent(selection as dynamic) as boolean
    if not rokuDirectOnly() then return false
    active = rokuSelectedVodList()
    if active = invalid then return false
    return directTitleScopeMatches(selection, rokuVodMode(), currentProfileId(), strOr(active.u), isKidProfile(), adultLocked())
end function

function directTitleHttp(url as string) as boolean
    lower = LCase(url)
    return Left(lower, 7) = "http://" or Left(lower, 8) = "https://"
end function

' Same request contract as the catalogue player. The caller validates source/profile before invoking it.
function directTitleMedia(selection as object, video as object, playlist as object, resume as boolean, locked = false as boolean) as dynamic
    item = selection.item
    url = strOr(video.url)
    key = strOr(video.directKey)
    group = strOr(item.directKey)
    kind = strOr(item.mediaType)
    if not directTitleHttp(url) or key = "" or group = "" or strOr(selection.sourceKey) = "" then return invalid
    if kind <> "movie" and kind <> "series" then return invalid
    episodes = []
    epIndex = -1
    name = strOr(item.name)
    title = name
    if kind = "movie"
        if key <> group or url <> strOr(item.url) then return invalid
    else
        for each ep in playlist
            epUrl = strOr(ep.url)
            epKey = strOr(ep.directKey)
            if directTitleHttp(epUrl) and epKey <> ""
                if locked and isAdultText(strOr(ep.name))
                    ' Hidden episodes are not included in next/previous playback.
                else
                    marker = strOr(ep.marker)
                    if epKey = key and epUrl = url then epIndex = episodes.Count()
                    episodes.Push({ url: epUrl, key: epKey, label: marker, title: name + " " + marker })
                end if
            end if
        end for
        if epIndex < 0 then return invalid
        title = episodes[epIndex].title
    end if
    return {
        url: url, title: title, format: guessStreamFormat(url, ""), headers: [],
        kind: "vod", subtitles: [], autoSubFind: true, subQuery: title,
        metaId: "", videoId: "", metaType: kind, metaName: name,
        directVod: true, directSource: strOr(selection.source), directProfile: strOr(selection.profile),
        directSourceKey: strOr(selection.sourceKey), directGroupKey: group, directVideoKey: key,
        xtreamTitleId: strOr(item.seriesId),
        episodes: episodes, epIndex: epIndex, autoResume: resume
    }
end function

function directTitleEpisodeStart(episodes as object, record as dynamic) as integer
    if type(record) <> "roAssociativeArray" then return 0
    for i = 0 to episodes.Count() - 1
        if strOr(episodes[i].directKey) = strOr(record.v)
            if record.done = true and i + 1 < episodes.Count() then return i + 1
            return i
        end if
    end for
    return 0
end function

' Preserve the original playlist indices; selecting a season never changes next/previous playback.
function directTitleSeasons(episodes as object) as object
    groups = {}
    order = []
    rx = CreateObject("roRegex", "^T([0-9]{1,3})E[0-9]{1,4}$", "i")
    for i = 0 to episodes.Count() - 1
        parts = rx.Match(strOr(episodes[i].marker))
        season = -1
        if parts.Count() > 1 then season = Int(Val(parts[1]))
        key = season.ToStr()
        if not groups.DoesExist(key)
            name = "Sem temporada"
            rank = 1001
            if season = 0
                name = "Especiais"
                rank = 1000
            else if season > 0
                name = "Temporada " + key
                rank = season
            end if
            groups[key] = { number: season, rank: rank, title: name, indices: [] }
            order.Push(groups[key])
        end if
        groups[key].indices.Push(i)
    end for
    order.SortBy("rank")
    return order
end function

function directTitleSeasonPosition(seasons as object, originalIndex as integer) as object
    for s = 0 to seasons.Count() - 1
        indices = seasons[s].indices
        for i = 0 to indices.Count() - 1
            if indices[i] = originalIndex then return { season: s, index: i }
        end for
    end for
    return { season: 0, index: 0 }
end function

' Do not infer progress or completion for any other episode, account or title.
function directTitleHistoryPresentation(record as dynamic, source as string, group as string, video as string) as object
    out = { state: "new", fraction: 0.0, percent: 0 }
    if type(record) <> "roAssociativeArray" or source = "" or group = "" or video = "" then return out
    if record.s <> source or record.g <> group or record.v <> video then return out
    if record.done = true
        out.state = "finished"
        out.fraction = 1.0
        out.percent = 100
    else if isNum(record.t) and isNum(record.d)
        if record.d > 0 and record.t > 30 and record.t < record.d
            out.state = "resume"
            out.fraction = CDbl(record.t) / record.d
            out.percent = Int(out.fraction * 100)
        end if
    end if
    return out
end function
