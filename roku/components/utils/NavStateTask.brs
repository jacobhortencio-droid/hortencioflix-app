sub init()
    m.top.functionName = "executeTask"
end sub

sub executeTask()
    request = m.top.request
    result = { ok: false }
    try
        path = "cachefs:/nav_state.json"
        if request.op = "read"
            raw = ReadAsciiFile(path)
            if raw <> "" then result.state = ParseJson(raw)
            result.ok = true
        else if request.op = "write"
            result.ok = WriteAsciiFile(path, request.text)
        else if request.op = "clear"
            fs = CreateObject("roFileSystem")
            if fs <> invalid
                result.ok = true
                if fs.Exists(path) then result.ok = fs.Delete(path)
            end if
        end if
    catch e
        result.ok = false
    end try
    m.top.result = result
end sub
