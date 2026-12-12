package com.hortencioflix.tv.ui

import com.hortencioflix.tv.data.Addons.StreamLookup
import com.hortencioflix.tv.data.SourcePicker

/** O catálogo descreve o título. A disponibilidade depende das fontes do vídeo selecionado. */
internal enum class TitleAvailability {
    UNVERIFIED, CHECKING, READY, OPTIONS, NO_SOURCES, LOOKUP_FAILED;

    companion object {
        fun forVideo(videoId: String, checkedVideo: String, checkingVideo: String?, lookup: StreamLookup): TitleAvailability = when {
            checkingVideo == videoId -> CHECKING
            checkedVideo.isEmpty() || checkedVideo != videoId -> UNVERIFIED
            SourcePicker.hasReady(lookup.streams) -> READY
            lookup.streams.isNotEmpty() -> OPTIONS
            lookup.incomplete -> LOOKUP_FAILED
            else -> NO_SOURCES
        }
    }
}
