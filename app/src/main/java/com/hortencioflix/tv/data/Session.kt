package com.hortencioflix.tv.data

/** Dados partilhados entre ecrãs (evita passar listas grandes por Intent). */
object Session {
    var meta: MetaItem? = null
    var videoId: String = ""
    var streams: List<StreamItem> = emptyList()
    var streamIndex: Int = 0
    var subtitles: List<SubtitleItem> = emptyList()
    var episodes: List<Episode> = emptyList()
    var channels: List<Channel> = emptyList()
    var channelIndex: Int = 0
    var live: Boolean = false
    var archivedProgramme: Boolean = false
        private set
    /** Outras versões do mesmo canal (HD, SD, cópias): endereço do canal → endereços por ordem de preferência. */
    var liveVariants: Map<String, List<String>> = emptyMap()
    var startAt: Long = 0
    /** Para fontes diretas (Xtream, TorBox): obter a fonte de um episódio sem add-ons. */
    var directStream: ((String) -> StreamItem?)? = null

    fun isDirectId(id: String): Boolean = id.substringBefore(':') in setOf("xtv", "xts", "xte", "iptv", "m3u")
    val isDirectVod: Boolean get() = !live && (archivedProgramme || directStream != null || meta?.id?.let(::isDirectId) == true)

    /** «Ver» carregado antes de as fontes estarem prontas: o leitor abre já e procura-as ele mesmo. */
    var pending: Boolean = false

    /** A app escolhe a fonte (botão «Ver»): o leitor testa as melhores antes de começar. false = escolhida à mão. */
    var autoPick: Boolean = false

    fun prepare(meta: MetaItem, videoId: String, subs: List<SubtitleItem>, episodes: List<Episode>, startAt: Long) {
        vod(meta, videoId, emptyList(), 0, subs, episodes, startAt)
        pending = true
    }

    fun vod(meta: MetaItem, videoId: String, streams: List<StreamItem>, index: Int, subs: List<SubtitleItem>, episodes: List<Episode>, startAt: Long) {
        this.meta = meta; this.videoId = videoId; this.streams = streams; this.streamIndex = index
        this.subtitles = subs; this.episodes = episodes; this.live = false; this.startAt = startAt
        this.channels = emptyList()
        this.liveVariants = emptyMap()
        this.channelIndex = 0
        this.directStream = null
        this.autoPick = false
        this.pending = false
        this.archivedProgramme = false
    }

    fun archive(meta: MetaItem, stream: StreamItem) {
        vod(meta, meta.id, listOf(stream), 0, emptyList(), emptyList(), 0)
        autoPick = false
        archivedProgramme = true
    }

    fun live(channels: List<Channel>, index: Int) {
        this.channels = channels; this.channelIndex = index; this.live = true; this.pending = false
        this.archivedProgramme = false
        this.liveVariants = emptyMap()
        this.directStream = null; this.autoPick = false; this.videoId = ""; this.streamIndex = 0
        this.meta = null; this.streams = emptyList(); this.subtitles = emptyList(); this.episodes = emptyList(); this.startAt = 0
    }
}
