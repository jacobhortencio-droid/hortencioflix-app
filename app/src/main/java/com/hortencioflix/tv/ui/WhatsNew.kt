package com.hortencioflix.tv.ui

import android.app.Activity
import com.hortencioflix.tv.BuildConfig
import com.hortencioflix.tv.data.Prefs
import org.json.JSONArray

/** «O que há de novo» — aparece uma vez depois de cada atualização. */
object WhatsNew {
    private val NOTES = listOf(
        "📺 Canais repetidos juntos: «RTP 1 FHD», «RTP 1 HD» e «RTP 1 SD» passam a ser uma só linha (+2). Abre a melhor versão que a tua Internet aguenta; se falhar, o leitor passa sozinho à seguinte. Mantém premido para escolher a versão",
        "Tipos de conteúdo mais certeiros (menos canais em «Outros»), também para listas em francês, espanhol, inglês, alemão e turco",
        "Saíram da lista os falsos canais que são só separadores do fornecedor («##### CRIANÇAS #####»)",
        "Ícones desenhados em vez de emojis nos botões da página do título e no cadeado do leitor",
        "📺 TV ao vivo por tipo de conteúdo: Desporto, Filmes, Séries, Notícias, Infantil, Documentários, Música… com o número de canais de cada um — a app arruma sozinha os milhares de canais da lista",
        "Filtro por país (Portugal, Brasil, Angola…) quando a lista mistura vários; fica guardado por lista, e a procura passa a ser dentro do tipo e do país escolhidos",
        "Canais em mosaico: um toque no botão ao lado da procura troca a lista por cartões com o logótipo grande",
        "Nomes de canais e de grupos mais limpos: «PT - ZAP VIVA UHD» fica «ZAP VIVA» com os selos PT · 4K, e os grupos deixam de vir em maiúsculas",
        "Tocar num título de «Continuar a ver» abre a página do título em vez de começar logo a reproduzir (muda em Definições › Leitor se preferires retomar logo)",
        "Leitor: a animação de espera já não fica por cima dos botões, a TV ao vivo deixou de mostrar «00:00 · 00:00» e os botões repetidos em baixo saíram",
        "Página do título: o trailer ocupa a janela toda, sem barras pretas nem a tira de imagem por baixo",
        "🎧 Áudio e legendas ficam guardados por título: escolhe uma vez (ex.: japonês com legendas, ou legendas desligadas) e os episódios seguintes abrem igual",
        "Roku 0.22.2: as contas Xtream carregam pela conta (como no telemóvel) mesmo quando o fornecedor bloqueia o ficheiro da lista; a sincronização passa-lhe a identificação que o servidor aceitou aqui",
        "✨ Definições redesenhadas: cartão com o estado de tudo (Stremio, TorBox, Trakt, Roku, nuvem, Internet), categorias com ícones, interruptores a sério e procura que filtra enquanto escreves",
        "Barra de navegação sempre presente no telemóvel — Início, Pesquisa, TV ao vivo, Biblioteca e Definições à distância de um toque, em todos os ecrãs",
        "📺 Canais mais limpos: o nome sem «FHD», «HEVC» ou «|PT|» colados (a qualidade passa para etiquetas), o programa que está a dar com barra de progresso e uma ★ para marcar favoritos com um toque",
        "Listas IPTV grandes (20 000 canais) abrem e pesquisam sem engasgar: a lista só desenha o que está no ecrã e a procura corre em segundo plano",
        "«Continuar a ver» já não mostra títulos «null»: o nome e a capa em falta são recuperados sozinhos (também no que vem da TV)",
        "Privacidade: os e-mails das contas aparecem mascarados (j•••@gmail.com) nas Definições e no Diagnóstico que partilhas",
        "Início: o destaque funde-se com a página em vez de acabar num corte, atalhos com ícones e o teu perfil no canto",
        "Pesquisa: «Limpar» nas pesquisas recentes, e o teclado já não abre sozinho ao entrar",
        "📺 Listas IPTV mais fiáveis: contas Xtream (link get.php ou servidor + utilizador) carregam pela API, como nas outras apps — só os canais ao vivo, muito mais rápido e leve",
        "Se o servidor IPTV recusar a app, ela tenta com a identificação de outros leitores (VLC, IPTV Smarters…) e lembra-se da que funcionou, também para ver os canais",
        "Erros claros ao adicionar listas: palavra-passe errada, conta expirada (com a data), servidor em baixo, link que abre uma página web…",
        "☁ Sincronização na nuvem: o que vês na TV aparece no telemóvel e vice-versa, em qualquer rede e sem a Roku ter de estar ligada (pelo teu servidor de Fontes curadas). Na primeira vez, sincroniza uma vez com a Roku aberta para ela receber o código",
        "↩ Retomar usa a mesma fonte: ao continuar um vídeo, a app tenta primeiro o ficheiro exato que estavas a ver (mesmas legendas e áudio); só muda se ele já não tiver vídeo",
        "Add-ons que falham (ex.: fontes «⚡» de um add-on que dão sempre erro) passam para o fim da lista sozinhos e aparecem no Diagnóstico",
        "Fonte escolhida à mão: é testada antes; se não tiver o vídeo pronto, a app toca logo outra igual",
        "▶ «Ver» muito mais fiável: antes de começar, a app testa as melhores fontes ao mesmo tempo e toca a primeira que é mesmo o filme — as que dão o vídeo de espera do debrid, erro ou não respondem já não chegam ao leitor",
        "Se uma fonte falhar a meio, a seguinte também é testada antes (acabou o «5 fontes falharam»)",
        "Fontes marcadas «download» também entram no teste: muitas já estão prontas no TorBox",
        "Sem fontes à primeira (add-on lento, falha de rede)? A app procura de novo sozinha",
        "🎬 O trailer passa numa janela própria — ao lado do texto na TV, em cima do título no telemóvel — e nunca por trás do texto",
        "🐢 Menos pausas: a app mede a velocidade da tua Internet e põe à frente as cópias que ela aguenta (um Remux 4K precisa de ~60 Mbps). As pesadas demais aparecem com aviso na lista de fontes",
        "Se o vídeo parar várias vezes, a app oferece uma cópia mais leve da mesma qualidade (ex.: 1080p WEB em vez de 1080p Remux) antes de baixar a resolução",
        "Mais reserva no leitor: guarda até 2,5 min à frente e, depois de parar, só retoma com 8 s carregados (acaba o pára-arranca)",
        "Velocidade da Internet no Diagnóstico, com o que dá para ver sem pausas",
        "Sinopses e títulos em português (Trakt; com uma chave TMDB grátis há ainda mais) — Definições › Sinopses em português",
        "Legendas escolhidas pelo nome do ficheiro quando o add-on de legendas o permite (ficam sincronizadas)",
        "⚡ Fontes curadas (opcional): com o teu servidor gratuito, um só pedido junta as fontes de todos os add-ons, sem repetidos, e confirma no TorBox o que está pronto — Definições › Fontes curadas",
        "🖼 Mini-leitor: ao ir para o ecrã inicial com um vídeo a tocar, ele continua numa janela pequena, com botões para pausar, recuar 10 s e avançar 30 s (canal seguinte na TV ao vivo)",
        "Sair e voltar já não recomeça: se saíres da app a meio de um vídeo, ao voltar estás no mesmo ponto (em pausa se estiveste fora mais de 3 min)",
        "Se o Android fechar a app em segundo plano, ao abrir de novo volta ao título que estavas a ver",
        "Retomar sem falhas: depois de uma pausa longa ou de uma queda da Internet, o vídeo volta a abrir sozinho no mesmo ponto",
        "Desenhos animados e anime: as fontes dobradas em português vêm primeiro (Definições › Animação: preferir dobrado)",
        "Rede lenta: a app pergunta antes de baixar a qualidade (Definições: perguntar / mudar sozinha / nunca)",
        "🎬 Trailer no fundo: ao abrir um filme ou série, o trailer começa sem som por trás da página; o botão «Trailer» abre-o em ecrã inteiro, com som, dentro da app",
        "«A seguir» no fim do filme: quando começam os créditos, o vídeo encolhe e aparecem filmes recomendados — o primeiro começa sozinho ao fim de 15 s (Voltar continua os créditos)",
        "📺 Ver na TV: no telemóvel, abre um filme ou episódio e toca em «Ver na TV» — a Roku abre a app e começa a reproduzir",
        "Escrever na TV: usa o teclado do telemóvel para escrever na Roku (Definições › Roku)",
        "Android TV / Google TV: o que estás a ver aparece em «Continuar a ver» no ecrã inicial da TV",
        "Organizar o Início: escolhe que filas aparecem e qual vem primeiro (Definições)",
        "TV ao vivo no Android TV: escreve o número do canal no comando",
        "A sincronização com a Roku passa também o idioma das legendas e as preferências de áudio dobrado e de imagem",
        "O leitor já não volta em silêncio para a página do filme: se a fonte acabar sem imagem tenta a seguinte, e se a ligação cair a meio continua noutra fonte no mesmo ponto",
        "Filtros das fontes mais inteligentes: Dolby Vision, HDR10+, HDR10, HLG, «Qualquer HDR», Remux/Blu-ray/WEB, sem CAM, Atmos e som sem perdas — podes escolher vários do mesmo grupo (ex.: Dolby Vision ou HDR10+)",
        "📌 Fixar filtros: ficam para todos os títulos e o «Ver» começa por uma fonte que os cumpre (se o título não tiver nenhuma, mostra todas)",
        "Aviso ⚠ nas fontes que o teu ecrã não mostra bem (ex.: Dolby Vision «só DV» num ecrã sem DV) e «HDRip» já não é confundido com HDR",
        "Filtros de fontes combináveis: qualidade + imagem (Dolby Vision, HDR10+, HDR, SDR) + áudio (PT-BR, PT-PT, Atmos, 5.1) — toca de novo num filtro para o tirar",
        "Definições › Preferir imagem: Automático escolhe o melhor que o teu ecrã mostra (Dolby Vision › HDR › SDR), sem trocar a qualidade",
        "Sincronização com a Roku inclui agora os add-ons que adicionas à mão",
        "Fontes por áudio: filtros «🇧🇷 Dublado PT-BR» e «🇵🇹 Dobrado PT-PT», e cada fonte mostra a língua do áudio",
        "Definições › Preferir áudio dobrado: as fontes dobradas na variante que escolheres passam à frente (também no «Ver»)",
        "Dois temas novos em Definições › Tema: Claro e Vidro (liquid glass), com fundo colorido, painéis translúcidos e janelas desfocadas",
        "Leitor com menus em vidro («liquid glass»): o vídeo fica desfocado por trás (Android 12 ou mais recente)",
        "Lista de canais nova: procura por nome, número ou grupo, logótipos, o que está a dar agora e filtro de favoritos (manter premido para marcar)",
        "Atualizar a app da Roku: agora fecha sozinha a Hortêncioflix na Roku antes de instalar e mostra o motivo exato se falhar",
        "Sincronização com a Roku: «Continuar a ver», vistos, listas IPTV e favoritos iguais nos dois — Definições › Atualizações › Roku (IP + código que a Roku mostra)",
        "Android TV: o ecrã ajusta-se à frequência do filme (24p sem solavancos) — desliga em Definições se não gostares",
        "Modo de vídeo avançado (tunneling) nas Definições, para 4K mais suave em algumas TVs",
        "Saltos mais rápidos: mantém ◀ ▶ premido e o salto acelera até 2 minutos",
        "Lista de fontes sem repetidos e com filtros «HDR / Dolby Vision» e «Compatíveis» com o teu aparelho",
        "Guia TV em grelha: canais × horas, como numa box de operador (TV ao vivo › Guia TV). OK num programa a dar agora abre o canal",
        "TorBox: a app vê o estado da tua conta (plano, validade, chave) e avisa se houver algum problema",
        "Fontes por descarregar: «Descarregar e avisar-me» — o TorBox descarrega e recebes uma notificação quando estiver pronto",
        "Cópia de segurança encriptada por defeito, ou sem chaves nem contas para poderes partilhar à vontade",
        "Ecrã inteiro a sério: o vídeo ocupa também a zona do entalhe da câmara",
        "HDR: indicação no leitor se o vídeo e o ecrã são HDR10, HLG ou Dolby Vision"
    )

    private data class Entry(val code: Int, val version: String, val changes: List<String>) {
        fun text() = version + "\n" + changes.joinToString("\n") { "•  $it" }
    }

    private fun entries(a: Activity): List<Entry> {
        val data = a.assets.open("history.json").bufferedReader().use { JSONArray(it.readText()) }
        return (0 until data.length()).mapNotNull { index ->
            val item = data.getJSONObject(index)
            val code = item.getInt("versionCode")
            val channel = item.getString("channel")
            val visible = BuildConfig.DEBUG ||
                (code <= BuildConfig.VERSION_CODE && (channel == "stable" || channel == BuildConfig.UPDATE_CHANNEL))
            if (!visible) return@mapNotNull null
            val changes = item.getJSONArray("changes")
            Entry(code, item.getString("version"), (0 until changes.length()).map(changes::getString))
        }.sortedByDescending { it.code }
    }

    fun show(a: Activity) {
        val history = entries(a)
        val labels = history.map { entry ->
            if (entry.code == BuildConfig.VERSION_CODE) "${entry.version} · instalada" else entry.version
        } + "Histórico até 1.9.135"
        a.dialog().setTitle("Histórico de versões")
            .setPositiveButton("Fechar", null)
            .setItems(labels.toTypedArray()) { _, index ->
                val entry = history.getOrNull(index)
                val notes = entry?.changes ?: NOTES
                a.dialog().setTitle(labels[index])
                    .setMessage(notes.joinToString("\n\n") { "•  $it" })
                    .setNeutralButton("Versões") { _, _ -> show(a) }
                    .setPositiveButton("Fechar", null)
                    .show()
            }
            .show()
    }

    fun maybeShow(a: Activity) {
        if (BuildConfig.DEBUG) return
        val last = Prefs.str("seenVersion", "0").toIntOrNull() ?: 0
        val cur = BuildConfig.VERSION_CODE
        if (last >= cur) return
        Prefs.put("seenVersion", cur.toString())
        if (last == 0) return
        val changes = entries(a).filter { it.code > last }
        if (changes.isEmpty()) return
        a.window.decorView.postDelayed({
            if (a.isFinishing) return@postDelayed
            a.dialog().setTitle("Novidades da versão ${BuildConfig.VERSION_NAME}")
                .setMessage(changes.joinToString("\n\n", transform = Entry::text))
                .setPositiveButton("Fixe!", null)
                .show()
        }, 1600)
    }
}
