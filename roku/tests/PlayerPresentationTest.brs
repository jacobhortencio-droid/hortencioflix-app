sub Main()
    presentationExpect(playerPresentationMode("live", "movie") = "EM DIRETO", "live takes precedence")
    presentationExpect(playerPresentationMode("archive", "") = "GRAVAÇÃO", "archive distinct from live")
    presentationExpect(playerPresentationMode("", "series") = "SÉRIE", "series")
    presentationExpect(playerPresentationMode("", "movie") = "FILME", "film")
    presentationExpect(playerPresentationMode("", "") = "VÍDEO", "unknown kind")
    presentationExpect(playerPresentationState("playing", false) = "A preparar…", "no stale playback state")
    presentationExpect(playerPresentationState("playing", true) = "Em reprodução", "playing")
    presentationExpect(playerPresentationState("paused", true) = "Em pausa", "paused")
    presentationExpect(playerPresentationState("buffering", true) = "A carregar…", "buffering")
    presentationExpect(playerPresentationState("error", false) = "Erro de reprodução", "error")
    presentationExpect(not playerPresentationProgress(900, 1000, false).known, "do not show previous media")
    presentationExpect(not playerPresentationProgress(10, 0, true).known, "unknown duration")
    presentationExpect(not playerPresentationProgress(invalid, 500, true).known, "missing position")
    p = playerPresentationProgress(50, 200, true)
    presentationExpect(p.known and p.elapsed = 50 and p.total = 200 and Abs(p.fraction - 0.25) < 0.001, "normal progress")
    p = playerPresentationProgress(300, 200, true)
    presentationExpect(p.elapsed = 200 and p.fraction = 1, "clamp over duration")
    p = playerPresentationProgress(-5, 200, true)
    presentationExpect(p.elapsed = 0 and p.fraction = 0, "clamp negative")
    presentationExpect(playerPresentationHost("https://Provider.test:443/get.php?password=secret") = "provider.test", "host only")
    presentationExpect(playerPresentationHost("https://user:secret@provider.test/movie") = "Não apresentado", "userinfo rejected")
    presentationExpect(playerPresentationSafeName("https://provider.test?password=secret") = "Fonte selecionada", "URL not echoed")
    presentationExpect(playerPresentationSafeName("Cinema") = "Cinema", "safe label")
    print "PASS_PLAYER_PRESENTATION"
end sub

sub presentationExpect(condition as boolean, label as string)
    if not condition
        print "FAIL_PLAYER_PRESENTATION " + label
        stop
    end if
end sub
