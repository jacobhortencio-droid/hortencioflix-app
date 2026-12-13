sub main()
    tracks = [{ Language: "por", Description: "Português (BR) 1" }, { Language: "por", Description: "Português (PT) 1" }, { Language: "por", Description: "Português 1" }]
    if preferredSubtitleTrack(tracks, subLangCodes("pt-pt")) <> 1 then stop
    if preferredSubtitleTrack(tracks, subLangCodes("pt-br")) <> 0 then stop
    if preferredSubtitleTrack([tracks[0]], subLangCodes("pt-pt")) <> -1 then stop
    if preferredSubtitleTrack([tracks[2]], subLangCodes("pt-pt")) <> 0 then stop
    if subLangCodes("off").Count() <> 0 then stop
    print "PASS_SUBTITLE_PREFERENCES"
end sub
