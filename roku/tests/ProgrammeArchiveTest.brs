' Run from roku/ with the BrightScript interpreter.
sub Main()
    archive = programmeArchive("default", "1", "https://media.example/archive/{utc}?seconds={duration}")
    expect(archive <> invalid, "explicit M3U archive")
    expect(programmeArchiveUrl(archive, 86400, 88200, 88200) = "https://media.example/archive/86400?seconds=1800", "completed")
    expect(programmeArchiveUrl(archive, 86400, 88200, 88199) = "", "still live")
    expect(programmeArchiveUrl(archive, 86400, 86400, 86400) = "", "zero duration")
    expect(programmeArchiveUrl(archive, 86400, 88200, 172800) <> "", "retention boundary")
    expect(programmeArchiveUrl(archive, 86400, 88200, 172801) = "", "expired")
    endTemplate = programmeArchive("DEFAULT", "5", "https://media.example/{utc}/{utcend}?q=tv%20news")
    expect(programmeArchiveUrl(endTemplate, 86400, 88200, 88200) = "https://media.example/86400/88200?q=tv%20news", "end time")
    expect(programmeArchive("append", "1", "https://media.example/{utc}/{utcend}") = invalid, "unimplemented mode")
    expect(programmeArchive("default", "0", "https://media.example/{utc}/{duration}") = invalid, "retention required")
    expect(programmeArchive("default", "3", "https://media.example/{utc}") = invalid, "duration or end missing")
    expect(programmeArchive("default", "3", "https://media.example/{utc}/{utcend}/{unsupported}") = invalid, "unknown token")
    expect(programmeArchive("default", "3", "https://name@media.example/{utc}/{duration}") = invalid, "URL user info")
    expect(programmeArchive("default", "3", "https://{utc}/archive/{duration}") = invalid, "dynamic authority")
    expect(programmeArchive("default", "3", "file:///tmp/{utc}/{duration}") = invalid, "unsupported scheme")
    now = xmltvTime("20261213130000 +0000")
    body = programme("archive", "20261213115500", "20261213124000", "recent")
    body += programme("archive", "20261213090000", "20261213100000", "too old")
    body += programme("live", "20261213115500", "20261213124000", "no archive")
    body += programme("live", "20261213125500", "20261213140000", "on air")
    body += programme("unrequested", "20261213125500", "20261213140000", "another channel")
    guide = parseXmlGuide(body, ["archive", "live"], { archive: true }, now)
    expect(guide.archive.Count() = 1 and guide.archive[0].t = "recent", "bounded archive history")
    expect(guide.live.Count() = 1 and guide.live[0].t = "on air", "normal guide retains live only")
    expect(not guide.DoesExist("unrequested"), "guide stays scoped to requested IDs")
    print "PASS_PROGRAMME_ARCHIVE"
end sub

function programme(channel as string, startTime as string, endTime as string, name as string) as string
    q = Chr(34)
    return "<programme channel=" + q + channel + q + " start=" + q + startTime + " +0000" + q + " stop=" + q + endTime + " +0000" + q + "><title>" + name + "</title></programme>"
end function

sub expect(condition as boolean, name as string)
    if not condition
        print "FAIL_PROGRAMME_ARCHIVE " + name
        stop
    end if
end sub
