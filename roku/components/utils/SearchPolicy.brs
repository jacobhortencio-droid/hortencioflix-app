' Pure policies shared by the catalogue task and the SceneGraph screen.
function catalogueSearchText(text as string) as string
    return Left(text.Trim(), 100)
end function

function catalogueSearchFilter(index as integer) as string
    if index = 1 then return "movie"
    if index = 2 then return "series"
    return "all"
end function

function catalogueSearchScope(configured as integer, planned as integer, answered as integer, uncertain as boolean) as string
    if configured = 0 then return "unconfigured"
    if planned = 0 and not uncertain then return "unsupported"
    if uncertain or answered < planned then return "partial"
    return "complete"
end function

function catalogueSearchRows(result as dynamic, filter as string) as object
    out = { rows: [], count: 0, total: 0 }
    if type(result) <> "roAssociativeArray" or type(result.rows) <> "roArray" then return out
    for each shelf in result.rows
        if type(shelf) = "roAssociativeArray" and type(shelf.items) = "roArray"
            items = []
            for each item in shelf.items
                if type(item) = "roAssociativeArray"
                    out.total = out.total + 1
                    if filter = "all" or item.type = filter then items.Push(item)
                end if
            end for
            if items.Count() > 0
                out.rows.Push({ title: shelf.title, items: items })
                out.count = out.count + items.Count()
            end if
        end if
    end for
    return out
end function

function catalogueSearchState(scope as string, ok as boolean, incomplete as boolean, total as integer, shown as integer) as string
    if shown > 0
        if incomplete then return "partial-results"
        return "results"
    end if
    if scope = "unconfigured" or scope = "unsupported" then return scope
    if total > 0 then return "filtered"
    if not ok or incomplete then return "retry"
    return "empty"
end function

function catalogueAllowsSearch(cat as dynamic) as boolean
    if type(cat) <> "roAssociativeArray" then return false
    if type(cat.id) <> "roString" and type(cat.id) <> "String" then return false
    if cat.id = "" or (cat.type <> "movie" and cat.type <> "series") then return false
    advertised = false
    if type(cat.extra) = "roArray"
        for each extra in cat.extra
            if type(extra) = "roAssociativeArray"
                if extra.name = "search" then advertised = true
                if extra.isRequired = true and extra.name <> "search" then return false
            end if
        end for
    end if
    if type(cat.extraSupported) = "roArray"
        for each name in cat.extraSupported
            if name = "search" then advertised = true
        end for
    end if
    if type(cat.extraRequired) = "roArray"
        for each name in cat.extraRequired
            if name <> "search" then return false
            advertised = true
        end for
    end if
    return advertised
end function

' Direct catalogue search is local. Fold upper- and lowercase accents explicitly:
' LCase on some firmware is ASCII-only.
function directVodSearchText(value as string) as string
    t = value.Trim()
    for each pair in [
        [["á","à","ã","â","ä","Á","À","Ã","Â","Ä"], "a"]
        [["é","è","ê","ë","É","È","Ê","Ë"], "e"]
        [["í","ì","î","ï","Í","Ì","Î","Ï"], "i"]
        [["ó","ò","ô","õ","ö","Ó","Ò","Ô","Õ","Ö"], "o"]
        [["ú","ù","û","ü","Ú","Ù","Û","Ü"], "u"]
        [["ç","Ç"], "c"]
        [["ñ","Ñ"], "n"]
    ]
        for each glyph in pair[0]
            t = t.Replace(glyph, pair[1])
        end for
    end for
    return LCase(t)
end function

function directVodSearchMatches(name as string, tokens as object, nonAscii = invalid as dynamic) as boolean
    if tokens.Count() = 0 or (tokens.Count() = 1 and tokens[0] = "") then return true
    normalized = LCase(name)
    if nonAscii = invalid or nonAscii.IsMatch(name) then normalized = directVodSearchText(name)
    for each token in tokens
        if token <> "" and Instr(1, normalized, token) = 0 then return false
    end for
    return true
end function

function directVodSearchIdentity(kind as string, id as string) as string
    if id = "" or (kind <> "movie" and kind <> "series") then return ""
    return kind + ":" + id
end function

' A deliberate index expansion carries only the search and filter, not credentials.
function directVodSearchCarry(value as dynamic, generation as integer, profile as string) as dynamic
    if type(value) <> "roAssociativeArray" or generation < 0 or profile = "" then return invalid
    if type(value.query) <> "roString" and type(value.query) <> "String" then return invalid
    query = Left(value.query.Trim(), 120)
    if query = "" then return invalid
    filter = value.filter
    if filter <> "movie" and filter <> "series" then filter = "all"
    return { query: query, filter: filter, generation: generation, profile: profile }
end function

function directVodSearchCarryCurrent(anchor as dynamic, generation as integer, profile as string) as boolean
    if type(anchor) <> "roAssociativeArray" or profile = "" then return false
    return anchor.generation = generation and anchor.profile = profile and anchor.query <> ""
end function

' Prefer the focused item identity; never select an invalid page position.
function directVodSearchAnchor(items as object, identity as string, fallback as integer) as integer
    if items.Count() = 0 then return -1
    if identity <> ""
        for i = 0 to items.Count() - 1
            item = items[i]
            if type(item) = "roAssociativeArray"
                if type(item.mediaType) = "roString" or type(item.mediaType) = "String"
                    if type(item.directKey) = "roString" or type(item.directKey) = "String"
                        if directVodSearchIdentity(item.mediaType, item.directKey) = identity then return i
                    end if
                end if
            end if
        end for
    end if
    if fallback < 0 then return 0
    if fallback >= items.Count() then return items.Count() - 1
    return fallback
end function
