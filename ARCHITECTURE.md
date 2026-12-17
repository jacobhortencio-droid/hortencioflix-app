# Arquitetura — baseline e evolução proposta

## Descoberta e continuidade 0.22.46

Android: XtreamSearchSession mantém estado imutável da consulta; expansão explícita até três categorias por ação, 80 correspondências por categoria, 300 no agregado, 20 mil registos examinados por categoria e resposta limitada. XtreamCatalog filtra durante a leitura JSON, não contamina a cache do catálogo e interrompe perante rejeição/limitação. O scope e a geração/token controlam publicação; cancelar um lote mantém a última seleção publicada. Roku usa âncora de identidade de título e evita reconstruções sem novas correspondências. As fichas separam seleção de reprodução; XtreamMovieSheet não altera a fonte. Timers delimitam aquisição Home/ficha Roku; o histórico atualiza a vista sem nova consulta de catálogo. Sincronização mantém protocolo LAN existente e corrige reativação após ocultação e interseção com listas retidas.


## Histórico Xtream interoperável v1 (Roku 0.22.45 / Android debug)

`XtreamHistory` e as políticas Roku em `Config.brs` partilham uma gramática ASCII conservadora: endpoint normalizado (scheme/host minúsculos, portas padrão omitidas, caminho literal) + LF + username, prefixados por `hf-xtream-history-v1:` e SHA-256. A palavra-passe não participa na identidade. IDs de fornecedor numéricos, extensão minúscula, tipo filme/série e último vídeo, segundos/duração, timestamp, estado r/d/h e nome limitado compõem o registo. O limite é 12 títulos; estado mais recente ganha, empate prioriza remoção/conclusão/retoma. Apenas contas já configuradas nos dois dispositivos são reconciliadas. O journal tem projeções locais e não aceita URLs de reprodução remotos. O protocolo LAN v2 negoceia `xtreamHistoryV:1`, inclui o journal na lease/revisão e exige confirmação do receptor; clientes anteriores não escrevem a extensão. M3U, URLs ambíguas/credenciais codificadas e perfis não principais mantêm história local. O registo Roku é pequeno e pode limitar persistência; não há transação distribuída entre dispositivos.


## Pesquisa Xtream incremental (0.22.44)

IptvScreen mantém plano, cursor, deduplicação, resultados e cobertura apenas na sessão de pesquisa. A expansão por categorias é explícita (* → Pesquisar mais categorias), com até três pedidos sequenciais por ação, um Task ativo, timeout de 20 s, limite de 80 resultados por categoria/300 agregados e filtragem no worker (até 20 000 registos examinados por resposta). A identidade de fonte, perfil, geração, consulta, filtro e bloqueio parental condiciona cada callback. O diretório incompleto, erros, truncagem e categorias não verificadas são apresentados como cobertura parcial; resultados não são persistidos no cache global.


## Evolução integrada Cinema

DirectTitleHistoryPresentation é uma política pura por identidade (fonte, título e vídeo); o painel de ficha usa apenas o histórico existente, sem pedidos adicionais. Reinício é um sinal de despacho de uso único no leitor. IptvScreen transporta query/filter/generation/profile quando o utilizador pede índice geral; callbacks e fonte ativa continuam validados. A Home anima apenas labels do viewport. Android dimensiona pedidos Coil pelos slots reservados e pelo limite de 1080 px; SyncMerge aplica o filtro de compatibilidade antes do limite específico Roku.

## Home editorial e âncoras de secção

HomeScreen guarda até três âncoras voláteis (scope, shelfKey, título de fila, tipo, ID), restauradas por cinemaHomeAnchorPosition e limpas na alteração de âmbito. Tabs internas atualizam activeIndex; destinos diretos continuam no catálogo existente. O painel de comando é informativo, não duplica controladores de foco ou reprodução. Antevisões mantêm limites existentes e não carregam recursos adicionais além dos posters já pedidos.

## Home Roku: contexto de navegação

CinemaGlassNeighborIndices e cinemaGlassPeek são políticas puras sobre contagens e seleção; o viewport continua limitado a três vizinhos e sete previews, sem pedidos adicionais. O destaque compacto representa o destino previsto, não o foco atual. Seeds transportam directoryId/mediaType para chave de fila estável; agrupamento legado por nome mantém-se quando o ID não existe.

## Home Xtream: seleção progressiva

HomeScreen reutiliza directcategories/directcategory via directhomecategory, com máximo 4 categorias (2 por tipo) e uma tarefa em sequência. O worker limita a transferência para SceneGraph a 20 itens normais + 12 do histórico correspondente. A seleção local não é guardada em vodLast nem apresentada como índice completo. directHomeIncludeHistory indexa correspondências reais na resposta existente; directHomeContinue deriva apenas progresso incompleto da fonte/perfil. CinemaGlassPreview compacto usa textura 68×102, mantendo poster inteiro.

## Guia temporal no leitor Roku

PlayerScreen reutiliza LiveGuide/GuideSearch, janela de 7×6 células prealocadas. LiveGuideGridBlocks recorta intervalos reais de 90 min e sobreposições apenas para desenho. EPG Xtream de canal focado usa API da origem do URL, debounce 650 ms, uma tarefa, cache por índice/URL e perfil de até 24 entradas; invalidação em mudança de media/fecho. Não introduz decoder adicional nem prefetch de todos os canais.

## Xtream: diretório e seleção de categoria

AddonTask directcategories pede só get_vod_categories/get_series_categories (máximo 1.000 por tipo); directcategory pede apenas o ID numérico selecionado, valida categoria/tipo e reutiliza normalizador e chaves do índice agregado. IptvScreen conserva no máximo 2 categorias/6.000 títulos e seed parcial até 4.500; o índice geral é explícito, sem fingir pesquisa global. Cancelamento e timeout de 20 s para categoria; guards por task, geração, fonte, perfil, categoria e tipo. O fluxo agregado existente permanece para M3U, cache completa e fallback sem diretório. MainScene despacha títulos da Home e catálogo pelo mesmo DirectTitleScreen; o seletor de temporadas mapeia índices da lista original, sem alterar playlist. Metadados de séries reutilizam get_series_info.

## Roku: navegação e catálogo após QA físico

CinemaGlassNav usa seis slots de largura explícita e D-pad, sem padding nativo. CinemaBrowseEditorial separa poster vertical de backdrop. A cache VOD única continua scoped por perfil/revisão e em memória: TTL 300/120 s e até 12.000 entradas sob estimativa de 10.000.000 unidades (estimativa conservadora, não medição real de heap). O worker calcula custo ao indexar, inclui episódios M3U; não aumenta caps de aquisição. directfilmmeta consulta apenas a API da conta e o ID já conhecido, com timeout 6 s/uma tentativa, valida URI e devolve só sinopse/backdrop. Home espera 600 ms, cancela trabalho antigo e desativa pedidos extra após recusa/limitação; ficha respeita o âmbito e ciclo de vida.

## Cinema Glass: superfícies comuns Roku

Os painéis e estados de foco reutilizam os quatro 9-patches gerados em render_assets.py. cinemaOwnGlass preserva o contraste dos oito ecrãs migrados quando uiStyle=glass, sem modificar os ecrãs legados. PosterItem e VodCinemaPoster preservam proporções, reagem ao carregamento e rejeitam URI antiga; o leitor mantém o número limitado de linhas de guia e a lógica de reprodução.

## Roku Home Glass

HomeScreen conserva o ContentNode e RowList como antevisão; CinemaGlassHome mantém a seleção lógica [fila,coluna] e a superfície focada. CinemaGlassPreview tem no máximo três vizinhos e sete antevisões; CinemaProjection limita textura a 1280×720 ou 420×630 e mantém uma imagem pronta e uma pendente. Os 9-patches originais são reproduzíveis via render_assets.py; efeito glass simulado, não blur dinâmico. O despacho reutiliza DetailsScreen/DirectTitle e valida o âmbito antes de selecionar.

## Ficha Xtream: seleção de episódios

XtreamEpisodePicker reutiliza EpisodePresentation (24 itens/página) e o snapshot local de progresso. O catálogo continua responsável por conta, perfil, cancelamento e reprodução. O callback confirma geração e âmbito atuais antes de abrir o leitor; o painel não contém credenciais nem URLs de reprodução.

## Home Cinema: geometria de foco

Os presenters de Home TV e o componente CinemaHomeCard Roku reservam o maior slot antes da seleção; somente a superfície interna varia com foco. O catálogo não muda de largura/ordem em cada tecla. O formato panorâmico é atribuído à fila de retoma por identidade, não por posição. Reutilizam o pipeline de artwork, detalhes e perfis existentes; sem dependências ou novos serviços.

## Modelo de episódios Roku

EpisodeDetails.brs normaliza episódios já recebidos, mantém IDs originais, separa temporadas regulares de extras e calcula histórico apenas se encontrar o ID de referência. DetailsScreen reutiliza um painel de texto/progresso no foco; não pede arte ou fontes adicionais por movimento. Respostas assíncronas de tradução e coleção são aceites apenas da tarefa atual.

## Temporadas e episódios Android

EpisodePresentation é um modelo puro de ordenação, filtro, paginação e estado de linha; DetailsActivity calcula o snapshot a partir do perfil e entrega até 24 linhas ao ListAdapter com DiffUtil. O filtro não muda videoId. A ficha direta Xtream mantém o seu caminho próprio.

## Painel temporal Roku

Três grupos SceneGraph reutilizáveis apresentam a programação fornecida pelo snapshot do canal destacado. Não carregam nova agenda, não selecionam a fonte nem criam um segundo Video. A atualização segue o temporizador existente e o foco permanece no guia.

## Apresentação e guia Android

PlaybackPresentation contém funções puras para estado, resolução, intervalo EPG e seek. PlayerActivity atualiza a apresentação quando visível e mantém Media3 como transporte. GlassChannelPicker mantém IDs originais, filtra em Dispatchers.Default com cancelamento por geração, devolve apenas a seleção explícita e encerra trabalho no dismiss.

## Destinos Cinema Android

HomeDestinationPolicy usa VodPolicy para resolver fontes elegíveis sem fallback silencioso; o menu híbrido reconfirma o âmbito antes de abrir o catálogo. CatalogActivity invalida pedidos por geração e âmbito e usa paginação append-only. Home TV evita reconstruir um snapshot idêntico.

## Pesquisa do guia Roku

O leitor mantém uma janela de sete nós; só uma pesquisa explícita cria a lista de índices dos resultados, nunca um nó por canal. GuideSearch usa SearchPolicy para normalização e mapeia a seleção para o índice de origem antes de zap. O MenuPanel mantém o contrato de seleção existente.

## Apresentação do leitor Roku

PlayerPresentation.brs calcula rótulos e progresso VOD a partir do estado e das propriedades do Video; LiveGuide.brs fornece os intervalos locais da programação. OSD e guia usam nós reutilizados e não adicionam pedidos, descodificadores ou ações de reprodução. O estado/progresso é atualizado apenas enquanto o OSD está visível. O Video mantém os controlos nativos.

## Guia lateral do leitor Roku

PlayerScreen mantém uma seleção de navegação independente de `media.chIndex`. A janela limitada a sete linhas usa o array de canais e as amostras EPG já disponíveis, com funções de índice/janela em LiveGuide.brs. Não efetua pedidos adicionais nem cria vídeos de pré-visualização; a confirmação usa o zapping existente. O temporizador é parado ao mudar media, minimizar, suspender ou fechar.

## Contratos confirmados na branch de trabalho

- O Curador aceita `/sync` por Bearer. O preflight de sincronização anuncia
  `Authorization`, `Content-Type`, GET e POST. A rota legada permanece disponível
  na configuração atual, para permitir migração coordenada.
- A interface SceneGraph carrega os scripts externos pelos URI `pkg:/components/…`.
  A ordem original dos imports e as declarações de callbacks permanecem iguais.
- A validação das plataformas produz um APK debug comum a Android e Android TV
  e um ZIP de instalação manual para Roku. A verificação inclui identidade,
  assinatura do APK, estrutura do ZIP e SHA-256. O workflow de distribuição
  continua separado.

## Identidade das filas da Home Roku (HF-12-03)

O Task de catálogos associa à fila uma chave opaca derivada do endpoint. A Home mantém essa chave no cache e no ContentNode, separada do rótulo traduzido. A reposição procura a fila pela chave e o cartaz pelo par tipo/ID. Em cache antigo, ou sem chave, só aceita uma correspondência inequívoca por rótulo e cartaz. As preferências de ordem e visibilidade continuam por rótulo; a mudança não as migra.

A identidade visual do destaque é independente do identificador usado para atualizar os seus dados. A atualização das filas invalida os dados, não o estado do movimento; a troca de título ou a limpeza efetiva do destaque atualiza esse estado. Não se alteram os pedidos nem o cache de progresso.

## Pesquisa Roku: pedido, apresentação e regresso

O Task valida a capacidade do catálogo e reporta se uma consulta está completa, parcial, sem add-ons ou sem suporte. O ecrã mantém um snapshot dos resultados e filtra-o localmente; a preferência de tipo é guardada por perfil. Substituir a consulta ou fechar o ecrã desliga o observador e solicita a paragem do Task. A callback também exige identidade do Task atual. O ecrã na pilha conserva os resultados e o foco quando se abre Detalhes. O regresso após reiniciar a app não restaura o resultado ou o cartaz.

## Android · catálogo Xtream por conta

A resolução começa no endpoint da secção (filmes ou séries), com filtro explícito quando aplicável. Só uma lista agregada validamente vazia autoriza a recuperação por categoria; um erro permanente não desencadeia esse caminho. A recuperação partilha a conta, elimina duplicados, não substitui um catálogo completo e devolve um sinal de resultado parcial. Cada categoria é limitada em tempo, bytes e número de itens. Home, pesquisa e ecrã de catálogo chamam a mesma resolução. O ecrã guarda pesquisa e categoria por tipo sob a identidade de conta/perfil na recriação, e rejeita respostas obsoletas por geração de pedido.

O retorno do leitor usa âncora opaca por título e valida consulta, tipo e categoria antes de restaurar posição; após recriação, também valida a conta e o perfil. Episódios são resolvidos dentro da conta de origem, independentemente do formato agrupado ou plano usado pelo fornecedor. O arranque serializa pedidos de episódio, e uma mudança de pesquisa ou catálogo cancela a ação de reprodução pendente.

## Roku · filmes e séries Xtream

O adaptador recupera a secção por categoria quando o catálogo agregado está vazio ou excede o limite de descodificação. As listas e URLs de reprodução pertencem à mesma conta que produziu o resultado. O agregador deduplica por tipo/ID dentro da conta e marca limites/falhas como parciais; uma recusa de autenticação interrompe a consulta. A interface mantém a página e o índice da série quando apresenta os episódios e deixa de observar tarefas de uma seleção abandonada.

## Catálogo por fonte; legendas independentes

O modo do catálogo é uma preferência do perfil. Android aplica a política antes de consultar fontes de vídeo e ao apresentar snapshots do Início e Pesquisa; filmes e séries podem ser configurados juntos ou separadamente. Uma conta Xtream fixada é validada pelo identificador da conta, inclusive na abertura do título. No Roku, a seleção de lista VOD é separada do Direto; o Início usa apenas amostras do catálogo atual, sem persistir URLs de reprodução. A Pesquisa dos modos diretos consulta o catálogo da mesma lista e aceita filtro de tipo. A resolução de legendas continua a usar os adaptadores de legendas, sem incluir os catálogos ou vídeos desses add-ons.

A política de legendas distingue o alvo do utilizador das alternativas disponíveis. A consulta de reserva é feita uma vez quando o alvo não foi encontrado. As respostas são combinadas e ordenadas por variante, sem tocar na fonte de vídeo. No Roku, o ID da conta selecionada deriva de esquema, origem, caminho e utilizador; a impressão da ligação distingue configurações duplicadas da mesma conta. Um resultado ambíguo ou uma conta removida requer escolha explícita.

## Invalidação da fonte de catálogo

Android incrementa uma revisão em alterações de conta, perfil ou política, guarda a revisão e o âmbito no pedido e volta a validá-los antes de aplicar a resposta; a interface visível recarrega ou limpa resultados. Trocar A → B → A não ressuscita a primeira consulta. Roku compara perfil e URL da ligação ativa sem divulgar a ligação, confirmando a pertença à seleção e à lista instalada. A verificação periódica do ecrã visível é local, sem repetir pedidos de rede. A reprodução que já começou não é interrompida automaticamente por esta mudança.

## Contrato de sincronização em desenvolvimento

LAN: GET v2 obtém revisão no perfil principal; POST v2 confirma a mesma revisão e estado; respostas sem revisão correspondente não são aplicadas. Android mantém o snapshot de dados/preferências e uma geração de perfil até ao compare-and-commit local. Cloud: a resposta Android é aplicada apenas se o snapshot ainda coincide; na Roku só o Task atual e o estado original podem atualizar o perfil principal. A leitura v1 não autoriza escrita. O contrato ainda precisa de ensaio de concorrência entre dispositivos e não oferece atomicidade distribuída.

## Guia de programação em desenvolvimento

O guia curto Xtream Android usa `XtreamGuide` para normalização e `XtreamNow` para três workers, fila de 24, cache LRU de 512 entradas, limite de resposta de 256 KiB, timeout de 12 s e TTL curto para falhas. O OSD reaproveita XMLTV e preenche lacunas com o guia curto. Na Roku, a normalização e seleção atual/seguinte preservam horários explícitos e limitam a lista após ordenação. A resposta Roku é limitada após o GET; não equivale a limite de bytes antes da transferência. Não se assume timezone de fornecedor nem disponibilidade de arquivo.

## Atual (observação histórica a reconfirmar)
O Android distingue descoberta SSDP, controlo ECP na porta 8060, sincronização Hortêncioflix na 8889 e instalador de programador na 80. A página Web da Roku na porta 8888 usa um código temporário mostrado na televisão. A cópia Android v2 inclui ficheiros de preferências de perfis secundários. As cópias Android e Roku têm formatos próprios.

Android Kotlin/XML/Views/Leanback, Media3/OkHttp, WorkManager; Roku SceneGraph/BrightScript, Tasks de rede e nó Video; Curador Cloudflare Worker JavaScript, Cache API e KV SYNC. Clientes mantêm estado e integrações locais; Worker agrega fontes e sincronização. Não pressupor que toda a IPTV passa pelo Worker. Android usa sincronização LAN Roku porta 8889 e cloud; ECP é outra interface e não deve ser confundida. PlayerActivity e PlayerScreen concentram responsabilidades; contêm seleção, race, timeout, failover, legendas e prefetch já parcialmente implementados.

## Alvo incremental
```
Android mobile / Android TV / Roku
  | contratos de capacidade e fonte, sessão, progresso, erros
  +-- adaptadores nativos de UI e reprodução
  +-- domínio local: biblioteca, perfis, cache e preferências
  +-- API Curador (quando necessário)
       +-- Source / Catalog / LiveTV / Subtitle
       +-- Sync / Device / Security
       +-- Discovery / QoE / Operations
       +-- Cache/KV (dados tolerantes a eventual consistency)
       +-- D1 ou Durable Objects (só com ADR e necessidade comprovada)
```
Estes são limites conceptuais, não serviços existentes ou obrigação de microserviços. Evitar duplicar estado e lógica. Manter contratos versionados e fixtures partilhados. Não enviar credenciais de um fornecedor a outro. Fontes são objetos normalizados com identidade de conteúdo/edição, protocolo, atributos conhecidos/desconhecidos, expiração, requisitos de codec/áudio, headers autorizados e diagnósticos redigidos. Negociação de capacidades não deve assumir que codec isolado garante reprodução.

## ADRs iniciais
- ADR-01: preservar arquitetura nativa e modernizar incrementalmente. Compose for TV é opção avaliada por ecrã, não migração mandatória; AndroidView pode ser legítimo se justificado.
- ADR-02: seleção de fontes determinística primeiro; ranking QoE opcional após métricas. Não trocar edições incompatíveis nem retomar no ponto errado. Fallback limitado e cancelável.
- ADR-03: autenticação Bearer transitória com mesmo segredo de casa, migrar para identidade de conta/dispositivo, não permitir claim inseguro de ID existente. Rollout compatível e revogação depois de migração.
- ADR-04: KV para cache e estado tolerante; avaliar consistência, custos e migração antes de D1/DO. Não prometer consistência forte a KV nem custo zero a DO.
- ADR-05: prebuffer só com orçamento, intenção e capacidade; cancelar em mudança de foco. Nunca descarregar automaticamente fontes não autorizadas.
- ADR-06: manter release CI separado da validação; artefactos debug não substituem instalação principal.
- ADR-07: não impor uma janela catch-up por defeito sem evidência do fornecedor. Tratar unidade, timezone, DST, lacunas e duração zero como dados ambíguos.
- ADR-08: metadata e discovery distinguem disponibilidade real de sugestões externas. Não prometer reprodução sem fonte.
- ADR-09. Usar `apk/release-v2.json` para a descoberta autenticada Stable. Os clientes 141 e 143 podem falhar ao inicializar o parser quando o endereço anterior devolve um envelope. O endereço anterior permanece indisponível, e as releases continuam a incluir o envelope assinado para ferramentas e auditoria.

## Contratos e testes
Documentar esquemas efetivos por versão após inspeção; criar testes de contrato com fixtures de Android/Roku/Worker. Isolar parsers, ranking, playback state machine, políticas de retry, sincronização, armazenamento, telemetria e UI. Migrar em etapas com testes de regressão e feature flags onde úteis.

## Versões e distribuição

`release/versions.properties` fornece versões ao Gradle e à ferramenta de distribuição. Beta e stable partilham o applicationId e o certificado distribuído, e reservam códigos no mesmo espaço. Debug usa `com.hortencioflix.tv.debug` e uma chave de teste para instalação independente. Roku mantém a própria sequência e recusa reutilizar uma versão se o conteúdo do ZIP mudou. CI associa os artefactos ao SHA efetivamente compilado.

A execução manual no ramo principal valida um candidato assinado. A publicação usa avanço normal do ramo `apk` e reserva as etiquetas do código, da versão e dos artefactos no mesmo push atómico. O APK e ZIP, os ficheiros de versão legados, as notas e o envelope autenticado são registados no mesmo commit do feed. A etiqueta `hf-stable-artifact-<SHA do código>` aponta para esse commit dos artefactos. O Android descobre versões pelo manifesto `release-v2.json` do ramo `apk` e usa a etiqueta para transferir ou retomar o APK selecionado. O cliente só recorre ao ficheiro do ramo se a etiqueta devolver HTTP 404 e verifica sempre o tamanho e o checksum autenticados. A publicação pode retomar com o mesmo candidato validado se a criação da release GitHub tiver sido interrompida.

O workflow permite gerar um candidato sem publicar na branch de recuperação. Um ensaio separado sem acesso ao keystore instala o APK sobre uma referência com o certificado original e verifica os dados de dois perfis, a recusa de uma assinatura de teste e a rejeição de downgrade. O job de publicação em `main` requer também a migração pelo fluxo da própria aplicação para um APK de teste assinado. Esse ensaio usa um emulador offline e simula uma transferência interrompida antes de abrir o instalador Android. A verificação histórica 134 para 135 tem um job próprio sem segredos.

O catálogo distingue os metadados da disponibilidade da fonte. Home e pesquisa encaminham para os detalhes. O ecrã de detalhes pode indicar uma consulta em curso, uma fonte elegível ou um resultado inconclusivo ou vazio. Os leitores mantêm a ordem dos candidatos e recuperam também fontes que ficaram antes do índice atual.

Os filtros e a ordem da biblioteca Android são preferências locais por perfil. A biblioteca continua a usar o catálogo da conta configurada e o progresso do perfil ativo.

A pesquisa Android usa os catálogos configurados que declaram suporte a pesquisa. Uma edição cancela a consulta anterior e limpa os seus resultados da interface. O identificador do vídeo e a fonte ativa delimitam cada ajuste de legendas. Os ficheiros ajustados ficam numa pasta temporária por operação, substituída após preparar as novas faixas.


### Sondagem de reprodução (HF-02-03/04/07/08/22)

A corrida Android pertence à coroutine da sessão; as chamadas OkHttp são canceladas com o ciclo de vida e a escolha. O resultado conserva a indicação HLS validada por prefixo e tipo. A Roku usa HEAD como sinal preliminar, sem armazenar o corpo do vídeo. Respostas inconclusivas não provam indisponibilidade; o leitor continua a ser a verificação efetiva. A heurística de tamanho só se aplica a fontes debrid. A equivalência de edições e a medição de primeira imagem continuam sujeitas a validação própria.


## Navegação editorial Cinema

A ficha Android usa links para conteúdo real com scroll nativo e preferência de movimento. Episódios cancelam prefetch de holders destacados/reciclados. Biblioteca mobile limpa listas ao detetar mudança de perfil e cancela carregamento ao destruir a view. Roku conserva nós SceneGraph e ações existentes. Sem novas dependências ou formato de dados.


## Cinema: adaptação e geometria

`CinemaHeroLayout` decide a variante editorial com largura, altura, orientação e escala tipográfica, sem dependência de views. `EpgGridGeometry` recorta intervalos no horizonte de três horas, preserva os tempos originais para reprodução, elimina sobreposições visuais e limita coordenadas à largura. A barra mobile tem recursos `layout-land` e consulta o inset do IME quando disponível. O guia Roku reutiliza descoberta, endereço, código e diagnóstico existentes, sem novo protocolo. Cartazes cancelam carregamentos ao reciclar; animações editoriais respeitam poupança de energia e acessibilidade.


O portal de configuração Roku mantém as rotas POST e o código de sessão, usando CSS local e secções sem dependências. O carrossel mobile resolve o holder pelo índice atual e reaplica a seleção ao anexar o holder.


## Cinema — snapshots de Home

HomeAdapter representa as filas por snapshots de tipo, identidade e conteúdo, com DiffUtil; o destaque tem atualização própria por posição e seleção explícita no bind. Evita reconstruir todos os holders ao enriquecer catálogo e remove a animação global que deslocava a lista interativa. O carrossel é manual por padrão, com rotação opcional e interrupção ao tocar. A política pura CinemaHeroLayout tem variante de retrato compacto. CI distingue SHA para preservar resultados de cada revisão.


A Home usa scrollToPositionWithOffset(0, 0) após inserir pela primeira vez a linha de destaque acima dos atalhos, apenas quando a lista ainda se encontra no topo. DiffUtil mantém as restantes atualizações seletivas; não é um scroll global em cada refresh.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


Os recursos locais Android de marca e as duas faixas TV mantêm geometria e dimensões e passam a usar o tratamento Cinema; não alteram a lógica de abertura ou reprodução.


`tools/brand/render_assets.py` renderiza a geometria de referência com Poppins e aplica a paleta Cinema determinística aos pixels RGB/RGBA, preservando o alfa. O vetor usa diretamente os valores Cinema. `--check` exige dimensões, modo e todos os pixels idênticos para PNG, e bytes idênticos para vetores e som. A compressão PNG pode variar. O job brand-assets usa Pillow 12.3.0 apenas no ambiente de desenvolvimento; nenhum custo ou dependência de runtime.


A política pura CinemaMotionPolicy concentra os gates da animação editorial (preferência local, acessibilidade, energia e escala) e da revelação opcional. Android evita overlay duplicado e permite dispensar a abertura pelo toque; Roku anexa o nó e regista o observador antes de iniciar a animação, arma o timer primeiro e sinaliza done após libertação de recursos. Transições Roku respeitam reduceMotion. Sem alteração a sincronização ou protocolo.

## Regresso ao catálogo · Cinema

A Home mobile conserva por chave de fila a identidade do primeiro cartaz visível e o deslocamento em píxeis. Limpa as posições quando muda a origem. A posição vertical continua a cargo do RecyclerView exterior e do DiffUtil. Na TV o Leanback repõe fila e título após a consulta de progresso. A Roku resolve a coluna dentro da fila original por nome, tipo e ID antes de substituir o ContentNode. Títulos repetidos em filas homónimas e recriação do processo ainda exigem testes.

Voltar em vídeo a pedido passa pelo encerramento normal e guarda progresso. Os controlos visíveis podem consumir a primeira tecla. O direto conserva o mini-leitor. A ação de minimizar permanece no menu Roku e a saída por Início continua a respeitar a opção PiP Android.

### Âmbito visível do catálogo

A faixa Android usa a mesma política e conta de Início/Pesquisa, apenas com o nome
apresentável da conta. O atalho abre a secção Conteúdo das Definições, preservando
a autenticação e o perfil. No Roku, cada item do menu associa rótulo e destino no
mesmo modelo; o catálogo direto mantém estados próprios de fonte ausente,
carregamento, resposta vazia e recuperação parcial.

A Pesquisa Android guarda apenas a opção do filtro na preferência do perfil.
A posição temporária contém a identidade do título e o âmbito da consulta,
não um índice ambiguamente aplicável a outro catálogo. A Pesquisa do catálogo
Roku direto corre sobre o conteúdo local da mesma fonte, sem consultas externas.

O catálogo direto Roku consulta metadados e resultados gerais em lotes de até
dois pedidos em paralelo. Respostas inválidas acionam recuperação por categoria.
Início e Catálogo podem partilhar um único snapshot em memória, ligado à
revisão da ligação e ao perfil, com vida útil menor quando parcial.

A Home Roku usa MarkupList para o menu lateral e RowList para cartazes; o foco
e a posição do cartaz são independentes da expansão do menu. Recursos locais do
palco são renderizados com `tools/brand/render_roku_cinema.py`; arte de títulos
continua a pertencer ao catálogo selecionado.

O catálogo direto apresenta a mesma vista filtrada do controlador IPTV com
uma grelha paginada de filmes/séries no Roku. A ficha mantém só a chave, página
e revisão da seleção; episódios e reprodução continuam nos fluxos existentes.
A arte, o ano e a sinopse, quando disponíveis, vêm da própria lista.

Os atalhos Filmes/Séries passam um tipo fechado ao catálogo direto; categorias,
histórico e pesquisa usam esse mesmo âmbito. Em híbrido, o filtro é uma projeção
das filas existentes no Início. Na TV ao vivo, o painel de foco reutiliza o
guia existente e não abre um segundo stream.

A Home Roku mantém um índice volátil dos títulos efetivamente renderizados,
separado dos nós dos cartazes. Uma seleção de fonte direta resolve tipo e chave
nesse índice e dispara a ficha do título ou o leitor, não o navegador integral.
A ficha consulta episódios só quando faltam no título; a rota é distinta de
abrir deliberadamente o catálogo.

A projeção da Home guarda uma imagem pronta e no máximo uma imagem em trânsito.
Carregamento e animação são independentes da seleção navegável. A confirmação
exige que o título em foco, URI e âmbito ainda coincidam; a troca de fonte
limpa ambas as camadas. A imagem de referência pode falhar sem bloquear o comando.
