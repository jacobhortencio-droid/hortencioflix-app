sub Main()
    data = episodeDetailsBuild([{id:"special",season:0,episode:1},{id:"b",season:2,episode:1},{id:"a2",season:1,episode:2,overview:"Synopsis"},{id:"a1",season:1,episode:1},{id:"a1",season:3,episode:1},{id:"",season:1,episode:3},{id:"bad",season:-1,episode:1}])
    episodeExpect(data.seasons.Count() = 3 and data.all.Count() = 4, "valid unique episodes")
    episodeExpect(data.regular.Count() = 3 and data.regular[0].id = "a1" and data.regular[1].id = "a2", "numbered season order")
    episodeExpect(data.all[3].id = "special", "special last")
    episodeExpect(data.regular[1].overview = "Synopsis", "preserve synopsis")
    episodeExpect(episodeDetailsFind(data.all, "special") = 3, "explicit special selection")
    episodeExpect(episodeDetailsFind(data.all, "missing") = -1, "unknown id")
    episodeExpect(episodeDetailsHistory(data.regular, "missing", true).Count() = 0, "unknown library id never watches all")
    episodeExpect(episodeDetailsHistory(data.regular, "a2", false).Count() = 1, "only previous watched")
    episodeExpect(episodeDetailsHistory(data.regular, "a2", true).Count() = 2, "finished includes current")
    extras = episodeDetailsBuild([{id:"s",season:0,episode:1}])
    episodeExpect(extras.regular.Count() = 0 and extras.all.Count() = 1, "extras-only catalogue")
    episodeExpect(episodeDetailsBuild(invalid).all.Count() = 0, "absent catalogue")
    episodeExpect(episodeDetailsProgress(50, 100) = 50, "progress")
    episodeExpect(episodeDetailsProgress(500, 100) = 100, "clamped progress")
    episodeExpect(episodeDetailsProgress(-1, 100) = 0 and episodeDetailsProgress(10, 0) = 0, "invalid progress")
    print "PASS_EPISODE_DETAILS"
end sub

sub episodeExpect(condition as boolean, label as string)
    if not condition
        print "FAIL_EPISODE_DETAILS " + label
        stop
    end if
end sub
