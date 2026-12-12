package com.hortencioflix.tv.ui

import com.hortencioflix.tv.data.SourcePicker
import com.hortencioflix.tv.data.StreamItem

/** O catálogo descreve o título. A disponibilidade depende das fontes do vídeo selecionado. */
internal enum class TitleAvailability {
    UNVERIFIED, CHECKING, READY, OPTIONS, NO_SOURCES;

    companion object {
        fun forVideo(videoId: String, checkedVideo: String, checkingVideo: String?, streams: List<StreamItem>): TitleAvailability = when {
            checkingVideo == videoId -> CHECKING
            checkedVideo.isEmpty() || checkedVideo != videoId -> UNVERIFIED
            SourcePicker.hasReady(streams) -> READY
            streams.isNotEmpty() -> OPTIONS
            else -> NO_SOURCES
        }
    }
}
