sub main()
    if sessionDisplaySize("Maré de Vidro") <> 76 or sessionDisplaySize("A Última Estrada do Atlântico") <> 62 or sessionDisplaySize("水") <> 0 or sessionDisplaySize("") <> 0
        print "FAIL session display fonts"
        return
    end if
    if sessionDisplaySize("Uma História Bastante Longa Para Um Só Ecrã de Televisão") <> 0
        print "FAIL long display fallback"
        return
    end if
    wide = "https://media.example.test/assets/wide.jpg"
    portrait = "https://media.example.test/assets/portrait.jpg"
    got = sessionDirectBackdrop(["/missing", "file:///private.jpg", wide])
    if got <> wide or sessionDirectBackdrop([invalid, invalid, invalid, invalid, wide]) <> ""
        print "FAIL provider artwork bounds"
        return
    end if
    if sessionProviderArt("https://user:topsecret@media.example.test/a") <> "" or sessionProviderArt("https://media.example.test/a b") <> "" or sessionProviderArt("https://media.example.test/a?q=p") = "" or sessionProviderArt("pkg:/slate.png") <> ""
        print "FAIL remote-art-only policy"
        return
    end if
    plans = [sessionTitleArt(wide, portrait), sessionTitleArt(portrait, portrait), sessionTitleArt(invalid, portrait), sessionTitleArt("", ""), sessionTitleArt("file://wrong.jpg", portrait)]
    if plans[0].wide <> wide or plans[0].portrait <> portrait or plans[1].wide <> "" or plans[2].portrait <> portrait or plans[3].wide <> "" or plans[4].portrait <> portrait
        print "FAIL correctly preserving title art"
        return
    end if
    print "PASS_SESSION_EDITORIAL"
end sub
