sub Main()
    old = { app: "hortencioflix", version: "0.22.6", pairs: [{ k: "theme", v: "" }, { k: "syncCode", v: "1234" }] }
    entries = backupRegistryPairs(old)
    expectWeb(entries.Count() = 1 and entries.theme = "", "legacy Roku backup with empty value")
    expectWeb(backupRegistryPairs({ app: "hortencioflix", prefs: {} }) = invalid, "Android document cannot write Roku registry")
    expectWeb(backupRegistryPairs({ app: "hortencioflix", pairs: [{ k: "a", v: 7 }] }) = invalid, "reject malformed entry")
    expectWeb(backupRegistryPairs({ app: "hortencioflix", pairs: [{ k: "a", v: "" }, { k: "a", v: "x" }] }) = invalid, "reject duplicate entries")
    m.top = { syncOnly: false, webCode: "642975" }
    expectWeb(Left(handleRequest(webRequest("GET", "/backup.json", "")), 12) = "HTTP/1.1 405", "backup requires POST")
    expectWeb(Left(handleRequest(webRequest("POST", "/backup.json", "code=111111")), 12) = "HTTP/1.1 403", "backup requires session code")
    expectWeb(Left(handleRequest(webRequest("POST", "/restore", "code=642975&data=invalid")), 12) = "HTTP/1.1 400", "payload checked after correct code")
    pageHtml = handleRequest(webRequest("GET", "/", ""))
    expectWeb(Instr(1, pageHtml, "Content-Security-Policy") > 0 and Instr(1, pageHtml, "642975") = 0, "session code excluded from the page")
    expectWeb(Instr(1, handleRequest(webRequest("GET", "/backup-file.js", "")), "selected.text()") > 0, "local file script available during configuration")
    m.top.syncOnly = true
    expectWeb(Left(handleRequest(webRequest("GET", "/", "")), 12) = "HTTP/1.1 404", "sync listener has no Web configuration")
    print "PASS_BACKUP_WEB"
end sub

function webRequest(method as string, path as string, body as string) as string
    crlf = Chr(13) + Chr(10)
    return method + " " + path + " HTTP/1.1" + crlf + "Content-Length: " + Len(body).ToStr() + crlf + crlf + body
end function

sub expectWeb(check as boolean, label as string)
    if not check
        print "FAIL_BACKUP_WEB " + label
        stop
    end if
end sub
