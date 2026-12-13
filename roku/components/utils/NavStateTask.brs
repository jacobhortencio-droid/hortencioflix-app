sub init()
    m.top.functionName = "executeTask"
end sub

' Keep only the navigation schema. Reconstruct rather than persist arbitrary fields.
function sanitizeNav(state as dynamic) as dynamic
    if type(state) <> "roAssociativeArray" then return invalid
    if state.version <> 2 or type(state.stack) <> "roArray" then return invalid
    if type(state.t) <> "Integer" and type(state.t) <> "LongInteger" and type(state.t) <> "Float" and type(state.t) <> "Double" then return invalid
    clean = { version: 2, t: state.t, stack: [] }
    for each d in state.stack
        if clean.stack.Count() >= 12 then exit for
        if type(d) = "roAssociativeArray"
            if d.k = "menu"
                n = d.n
                if n = "explore" or n = "library" or n = "iptv" or n = "torbox" or n = "search"
                    clean.stack.Push({ k: "menu", n: n })
                end if
            else if d.k = "details" and type(d.item) = "roAssociativeArray"
                id = d.item.id
                mt = d.item.type
                if type(id) = "String" or type(id) = "roString"
                    valid = Len(id) >= 3 and Len(id) <= 22 and Left(id, 2) = "tt"
                    if valid
                        for i = 3 to Len(id)
                            if Instr(1, "0123456789", Mid(id, i, 1)) = 0 then valid = false
                        end for
                    end if
                    if valid and (mt = "movie" or mt = "series")
                        clean.stack.Push({ k: "details", item: { id: id, type: mt } })
                    end if
                end if
            end if
        end if
    end for
    return clean
end function

sub executeTask()
    request = m.top.request
    result = { ok: false }
    try
        path = "cachefs:/nav_state_v2.json"
        legacy = "cachefs:/nav_state.json"
        fs = CreateObject("roFileSystem")
        if fs <> invalid and type(request) = "roAssociativeArray"
            migrated = true
            if fs.Exists(legacy) then migrated = fs.Delete(legacy)
            if migrated
                if request.op = "read"
                    result.ok = true
                    if fs.Exists(path)
                        info = fs.Stat(path)
                        if info <> invalid and info.size <= 65536
                            raw = ReadAsciiFile(path)
                            if Len(raw) <= 65536 then result.state = sanitizeNav(ParseJson(raw))
                        end if
                        if result.state = invalid then result.ok = fs.Delete(path)
                    end if
                else if request.op = "write"
                    raw = request.text
                    if type(raw) = "String" or type(raw) = "roString"
                        if Len(raw) > 0 and Len(raw) <= 65536
                            clean = sanitizeNav(ParseJson(raw))
                            if clean <> invalid
                                if clean.stack.Count() = 0
                                    result.ok = true
                                    if fs.Exists(path) then result.ok = fs.Delete(path)
                                else
                                    result.ok = WriteAsciiFile(path, FormatJson(clean))
                                end if
                            end if
                        end if
                    end if
                else if request.op = "clear"
                    result.ok = true
                    if fs.Exists(path) then result.ok = fs.Delete(path)
                end if
            end if
        end if
    catch e
        result.ok = false
    end try
    m.top.result = result
end sub
