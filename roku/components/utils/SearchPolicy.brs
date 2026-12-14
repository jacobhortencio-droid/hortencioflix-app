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
