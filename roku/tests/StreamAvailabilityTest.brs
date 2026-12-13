' Run from roku/ with the BrightScript interpreter.
sub Main()
    checkAvailability([], true, 0, "unavailable")
    checkAvailability([], false, 0, "incomplete")
    checkAvailability([], true, 2, "options")
    checkAvailability([{ cached: false, risky: false }], true, 0, "options")
    checkAvailability([{ cached: true, risky: true }], true, 0, "options")
    checkAvailability([{ cached: true, risky: false }], false, 0, "confirmed")
    print "PASS_STREAM_AVAILABILITY"
end sub

sub checkAvailability(streams as object, queryComplete as boolean, filtered as integer, expected as string)
    if streamAvailability(streams, queryComplete, filtered) <> expected
        print "FAIL_STREAM_AVAILABILITY " + expected
        stop
    end if
end sub
