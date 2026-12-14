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
    if sessionDisplayTitle("EN - The Secret Agent (2025)") <> "The Secret Agent (2025)" or sessionTitleLanguage("ES - Agente Kim reactivado") <> "Espanhol"
        print "FAIL provider title language"
        return
    end if
    if sessionDisplayTitle("IT Crowd") <> "IT Crowd" or sessionDisplayTitle("XX - Film") <> "XX - Film" or sessionDisplayTitle("Ma") <> "Ma"
        print "FAIL preserving genuine titles"
        return
    end if
    if sessionShelfLabel("VOD - NEW ADDED [EN]", "movie:raw") <> "Filmes · Adicionados recentemente" or sessionShelfLabel("SRS - SPAIN [ES]", "series:raw") <> "Séries · Espanha"
        print "FAIL shelf names from physical TV"
        return
    end if
    if sessionShelfLabel("Continuar a ver", "") <> "Continuar a ver" or sessionShelfLabel("Originais da Bahia", "movie:raw") <> "Filmes · Originais da Bahia"
        print "FAIL non-provider or custom shelf names"
        return
    end if
    e = sessionEpisodeLabel("T1E10 · ES - Agente Kim reactivado (2026) (KR) - S01E10", "T1E10", "ES - Agente Kim reactivado (2026) (KR)")
    named = sessionEpisodeLabel("T2E6 · S02E06 - A segunda noite", "T2E6", "A série")
    unknown = sessionEpisodeLabel("Piloto", "", "A série")
    if e.badge <> "T1E10" or e.title <> "Episódio 10" or named.badge <> "T2E6" or named.title <> "A segunda noite" or unknown.badge <> "" or unknown.title <> "Piloto"
        print "FAIL identifiable episode labels"
        return
    end if
    print "PASS_SESSION_EDITORIAL"
end sub
