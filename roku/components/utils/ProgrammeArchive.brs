' The provider has to declare a complete archive template on the M3U channel.
function programmeArchive(mode as string, retention as string, template as string) as dynamic
    if LCase(mode.Trim()) <> "default" then return invalid
    digits = CreateObject("roRegex", "^[0-9]{1,10}$", "")
    if not digits.IsMatch(retention) then return invalid
    days = Val(retention)
    if days <= 0 or days > 2147483647 then return invalid
    if Instr(1, template, "{utc}") = 0 then return invalid
    if Instr(1, template, "{duration}") = 0 and Instr(1, template, "{utcend}") = 0 then return invalid
    origin = CreateObject("roRegex", "^https?://(\[[0-9a-f:.]+\]|[a-z0-9.-]+)(:[0-9]{1,5})?[/?]", "i")
    if not origin.IsMatch(template) then return invalid
    archive = { days: days, template: template }
    if programmeArchiveUrl(archive, 1800, 3600, 3600) = "" then return invalid
    return archive
end function

function programmeArchiveUrl(archive as dynamic, startTime as longinteger, endTime as longinteger, now as longinteger) as string
    if archive = invalid or startTime <= 0 or endTime <= startTime or endTime > now then return ""
    if now - startTime > archive.days * 86400.0# then return ""
    duration = endTime - startTime
    url = archive.template.Replace("{utc}", startTime.ToStr()).Replace("{utcend}", endTime.ToStr()).Replace("{duration}", duration.ToStr())
    invalidCharacter = CreateObject("roRegex", "[{}\x00-\x20\x7f]", "")
    if invalidCharacter.IsMatch(url) then return ""
    return url
end function
