sub main()
    checks = [
        ["profile", 0], ["phone", 0], ["syncInfo", 0], ["stremio", 0], ["link", 0], ["login", 0], ["syncProgress", 0], ["trakt", 0]
        ["vodCatalogMode", 1], ["vodSource", 1], ["homeLayout", 1], ["torbox", 1], ["debridPref", 1], ["cachedOnly", 1], ["ptDesc", 1], ["tmdb", 1], ["curatorOn", 1], ["addAddon", 1], ["listAddons", 1]
        ["maxQ", 2], ["rangePref", 2], ["hideRisky", 2], ["autoSkip", 2], ["qualAuto", 2], ["postPlay", 2]
        ["subLang", 3], ["audioLang", 3], ["animDub", 3], ["dubPref", 3]
        ["theme", 4], ["uiStyle", 4], ["reduceMotion", 4], ["introAnim", 4], ["ambientMin", 4], ["trailerAuto", 4], ["pin", 4], ["adultLock", 4]
        ["restoreState", 5], ["clearProgress", 5], ["diag", 5], ["update", 5], ["reset", 5]
    ]
    for each pair in checks
        if settingsSection(pair[0]) <> pair[1]
            print "FAIL: lost or misplaced option: " + pair[0]
            return
        end if
    end for
    a = settingsParts("subLang", "Idioma das legendas: Português de Portugal")
    b = settingsParts("syncInfo", "Sincronizar com a app Android")
    c = settingsParts("profile", "Perfil: Maria  (mudar / criar)")
    if a.title <> "Idioma das legendas" or a.value <> "Português de Portugal" or b.value <> "" or c.value <> "Maria" or settingsSection("removeAddon") <> -1
        print "FAIL: setting row copy"
        return
    end if
    safe = settingsAddonLabel("https://example.test/secret?token=private#fragment", 2)
    restricted = settingsAddonLabel("https://user:private@example.test/secret", 0)
    if safe <> "Add-on 3 · example.test: Remover" or restricted <> "Add-on 1: Remover" or settingsConfigured("123456789") <> "Configurada"
        print "FAIL: card privacy"
        return
    end if
    if settingsSourceLabel("https://user:secret@example.test/get.php?password=secret",0) <> "Lista 1" then stop
    if settingsSourceLabel("Cinema",1) <> "Lista 2 · Cinema" then stop
    if settingsSourceLabel("user@example.test",2) <> "Lista 3" then stop
    print "PASS settings studio"
end sub
