' Em roku/, com @rokucommunity/brs 0.47.6:
' brs --root "$PWD" components/utils/Config.brs components/utils/PlaybackFallback.brs tests/PlaybackFallbackTest.brs
sub main()
    sample = [
        { url: "https://media.example/first", q: 1080, cached: true, addon: "A" },
        { url: "https://media.example/lower", q: 720, cached: true, addon: "B" },
        { url: "https://media.example/same", q: 1080, cached: true, addon: "A" },
        { url: "https://media.example/waiting", q: 1080, cached: false, addon: "B" },
        { q: 1080, cached: true, addon: "B" },
        { url: "https://media.example/legacy", q: 480, addon: "B" },
        "invalid alternative"
    ]
    expectFallback(2, sample, 0, {}, {}, "mesma resolução")
    expectFallback(5, sample, 2, { "0": true }, {}, "ordem circular depois da resolução")
    expectFallback(1, sample, 5, { "0": true, "2": true }, {}, "alternativa anterior não tentada")
    expectFallback(-1, sample, 1, { "0": true, "2": true, "5": true }, {}, "alternativas esgotadas")
    expectFallback(1, sample, 0, {}, { "A": 2 }, "add-on degradado depois dos saudáveis")
    expectFallback(2, sample, 0, { "1": true, "5": true }, { "A": 2 }, "sem add-ons saudáveis")
    expectFallback(0, sample, -1, {}, {}, "índice anterior inválido")
    expectFallback(0, sample, 50, {}, {}, "índice posterior inválido")
    expectFallback(-1, [], 0, {}, {}, "lista vazia")
    expectFallback(-1, invalid, 0, {}, {}, "lista ausente")
    print "PlaybackFallback: 10 casos passaram"
end sub

sub expectFallback(expected as integer, alts as dynamic, current as integer, attempted as object, addonFails as object, label as string)
    actual = playbackAlternativeIndex(alts, current, attempted, addonFails)
    if actual <> expected
        print "PlaybackFallback FAIL " + label + ": " + actual.ToStr() + " em vez de " + expected.ToStr()
        stop
    end if
end sub
