# Changelog — registo histórico parcial para fusão

## Roku 0.22.46 / Android debug — descoberta e continuidade

- Android: expansão de pesquisa Xtream por categorias em lotes, cobertura e deduplicação; cancelamento por geração/token.
- Ficha glass para filmes Xtream (reproduzir, retomar, rever do início), seleção preferencial de temporada/episódio, conta redigida.
- Roku: Home com tempo limite e atualização do histórico; ficha com timeout e estados atuais; pesquisa preserva âncora e evita reconstruções desnecessárias.
- OSD Roku com tempo restante e débito observado; diagnóstico sem URL de reprodução; correções de ocultação/retoma na sincronização e atualização visual sem escrita concorrente.
- Candidato de desenvolvimento, CI e validação de equipamento obrigatórios.


## Roku 0.22.45 / Android debug — continuidade Xtream

- Extensão de sincronização LAN para a posição e último episódio de uma conta Xtream comum, com conclusão e remoção.
- Histórico projetado em «Continuar a ver» e na seleção de episódios sem transferir links de vídeo; fallback local para formatos não suportados.
- Confirmação antes de remover progresso, indicação de compatibilidade e proteção contra gravações atribuídas ao título/perfil errado.
- Testes de identidade, isolamento, reconciliação, limites e payload. Candidato sem publicação.


## Roku 0.22.44 — pesquisa Xtream progressiva

- A pesquisa em diretório pode consultar categorias adicionais em lotes explícitos de até três, com resultados acumulados, deduplicados e cobertura indicada.
- Normalização de acentos, limites de memória, cancelamento, controlo parental por categoria/título e interrupção perante recusa/limitação do fornecedor.
- O índice geral continua disponível; pesquisa parcial nunca é apresentada como catálogo global completo.


## Roku 0.22.43 — ficha, catálogo e integração Cinema

- Início: animação curta da informação editorial apenas ao navegar, respeitando movimento reduzido.
- Xtream: opção explícita de ampliar pesquisa ao índice geral mantém consulta e filtro; resultados distinguem categorias carregadas e índice parcial.
- Ficha de filme: progresso da fonte/título exatos, retomar/rever/reiniciar sem apagar histórico antecipadamente; ficha de série: contexto do episódio focado.
- Leitor: áudio e legendas atuais no OSD VOD.
- Definições: cartão de catálogo ativo e seleção de listas compatíveis já configuradas por perfil.

## Android — continuidade Cinema e sincronização (candidato)

- Cartazes com gradiente dependente do tema, tipo de conteúdo no mobile e pedido de arte limitado a 1080 px na maior dimensão; expansão TV evita animação redundante.
- Sync Roku filtra IDs diretos locais antes do limite de 12 títulos compatíveis, evitando que o histórico IPTV recente elimine entradas compatíveis.
- Versão/assinatura Android mantidas; CI e validação visual/física pendentes.

## Roku 0.22.42 — Home editorial

- Cartazes adjacentes com nome e tipo legíveis; cabeçalho da fila e contagem com zonas independentes.
- Painel Cinema Glass do comando e progresso, com textos distintos para títulos diretos e descoberta por add-ons; régua do destaque não invade browsing.
- Barra superior indica a secção efetiva; navegação conserva seleção de Início/Filmes/Séries por âmbito e restaura identidade de fila/título.
- Corrigida divergência de versão do lote 0.22.41 no empacotamento, com teste antecipado de coerência; preservados os controlos de evidência.

## Roku 0.22.41 — navegação contextual

- Fim de fila mantém até três títulos adjacentes sem duplicar o selecionado; o texto distingue fila de título único.
- Faixa compacta antecipa o destino real acima/abaixo, com moldura do destino, mesmo em filas curtas ou na última fila.
- Categorias progressivas Xtream mantêm chave por tipo/ID, não pelo nome apresentado; âmbito direto considera bloqueio parental.
- Testes de contrato para limites, filas vazias/curtas, última fila, nomes iguais e renomeação. Sem dependências ou novas consultas por movimento.

## Roku 0.22.40 — Início progressivo e continuidade

- Home Xtream sem índice em cache obtém diretório e até quatro categorias alternadas, priorizando designações recentes do próprio fornecedor; apresenta resultados logo após cada resposta. Amostra limitada no worker a 20 títulos + até 12 correspondências de retoma por categoria; nunca substitui o índice geral.
- Fila Continuar a ver para títulos diretos que correspondem ao histórico do perfil e à fonte atualmente selecionada, incluindo títulos fora dos primeiros 20 quando disponíveis. Sem inventar títulos, sem histórico de outras contas.
- Palco inicial mais baixo para deixar uma fila completa visível em 1080p; poster sem distorção, antevisões compactas com nome legível e progresso contextual no cartão selecionado.
- Guardas de origem, categoria/tipo, cancelamento e limite de pedidos. Não insistir após recusa/limitação. M3U e índice em cache preservados; sem dependências novas.

## Roku 0.22.39 — guia temporal dentro do leitor

- Grelha de sete canais com blocos de programação proporcionais aos horários reais, linha de hora atual, janela de 90 minutos e deslocação em passos de 30 minutos.
- Consulta contextual Xtream para canal selecionado após 650 ms, uma tarefa, cache de 24 entradas, timeout existente e bloqueio após recusa/limitação. Sem segunda reprodução.
- Navegação por canal/página/horário e confirmação de mudança de emissão com OK; dados inexistentes não geram programas fictícios.
- OSD VOD pode apresentar-se na zona inferior durante reprodução, sem sobrepor estado de erro ou ações de próximo episódio. Testes offline de geometria, intervalos, limites e origem.

## Roku 0.22.38 — catálogo a pedido e ficha cinematográfica única

- Xtream: se não houver índice completo em cache, consulta primeiro as categorias, depois só a escolhida por OK/→. O índice geral continua disponível explicitamente; fallback para fornecedores sem endpoint de categorias, exceto recusas/limitação.
- Mantém no máximo duas categorias/6.000 títulos carregados por sessão, com seed agregado parcial até 4.500 títulos. Pesquisa e histórico no subconjunto carregado são identificados; não afirmar cobertura completa.
- Home, grelha de filmes e séries e pesquisa direta passam pela mesma ficha DirectTitleScreen; Play de filme mantém atalho existente. Guardas de identidade, fonte/perfil, categoria e geração.
- Ficha com backdrop cinematográfico, seletor de temporadas, especiais, paginação por temporada, retoma do episódio e playlist original. Metadados das séries reutilizam a resposta de episódios; sem nova chamada.
- Testes offline de diretório, categoria e temporadas, geometria e recursos. Base 0.22.37 Roku, Android build e marca aprovados; novo CI pendente.

## Cinema Glass — correções de fotografias físicas Roku 0.22.37

- Navegação superior própria com seis labels sem padding de ButtonGroup, perfil separado e indicador de Início; layout de poster vertical com editorial ao lado, alternativa 16:9, molduras discretas e títulos sans-serif.
- Reutilização de catálogo Xtream por perfil/fonte com TTL 5 min (2 min parcial), limite 12.000 entradas e estimativa conservadora de memória; não aumenta o limite de leitura nem persiste dados de conta.
- Estados de carregamento VOD, skeleton, limite de espera de 150 s, reconsulta explícita e rótulos próprios de Filmes/Séries. Definições com largura de categorias corrigida e menos textura.
- Metadados de filmes obtidos da conta selecionada após estabilizar o foco, por ID numérico, sem pesquisa por nome, sem repetição nem serviço novo; fallback mantém poster quando não há backdrop. Testes offline incluídos.
- Base 0.22.36 CI 5/5 mas reprovação visual comunicada pelo utilizador em TCL Roku; novo CI e validação física pendentes.

## Cinema Glass — integração Roku 0.22.36

- Aplica superfícies arredondadas reutilizáveis às fichas Xtream/add-ons, pesquisa, biblioteca, definições, TV ao vivo, OSD, guia, próximo episódio e menu de opções.
- Foco claro com contorno, texto de alto contraste e cartões de poster sem distorção; estados de artwork reciclado/falhado; metadados contextuais e verificação de seleção na biblioteca.
- Corrige abertura/fecho e restauro do foco no rail oculto. Protege os painéis novos contra a antiga tintura recursiva de vidro.
- Sem novas dependências nem alteração de fontes, assinaturas ou publicação. Validação CI do candidato pendente; base 0.22.35 Roku, marca e Android build aprovados.

## Cinema Glass — Roku 0.22.35

- Redesign da Home inspirado no vídeo de referência: barra superior de seis destinos, rail oculto, hero cinematográfico e viewport de catálogo com título selecionado em 16:9, três posters vizinhos e antevisão da próxima fila.
- Superfícies 9-patch originais com transparência, molduras, reflexos e cantos; sem blur em tempo real nem shaders obrigatórios.
- D-pad explícito, seleção por identidade, restauro após atualização, duas ações no hero e proteção de âmbito. Cancelamento de arte/metadados antigos; fallback vertical, reduced motion e texturas limitadas.
- Testes de navegação, geometria e recursos incluídos. Roku físico e novo CI pendentes.

## Cinema Experience — compatibilidade, temporadas Xtream e navegação (Roku 0.22.34)

- Corrige o NewApi em CinemaTvCardPresenter com FrameLayout foreground compatível com API 21; sem suprimir Lint.
- Painel Xtream com temporadas, filtros, progresso, paginação e seleção por identidade; preserva retoma automática e verifica âmbito da conta/perfil.
- Mobile: fallback de imagem panorâmica para poster, com geração de bind/recycle para rejeitar callbacks antigos.
- Roku: Início na navegação superior, reset partilhado com rail, estados de cartão reciclado e alinhamento visual de pesquisa/biblioteca.
- Base 4009544: Roku e marca passaram; Android falhou no Lint NewApi (compilação concluída). Novo CI pendente.

## Cinema Experience — cartões com expansão contextual (Roku 0.22.33)

- Home Android TV e Roku: espaços reservados, expansão de largura interna ao foco, contorno e títulos; fila Continuar a ver panorâmica, progresso e fallback de poster.
- Roku: identifica a fila de retoma por chave estável, não posição; mantém seleção após reconstrução e adapta skeleton.
- Mobile: percentagem de progresso quando falta metadado e poster panorâmico sem título sobreposto.
- Base 5023d1b: CI 49993070820 aprovado nos cinco jobs. Candidato novo ainda não certificado.

## Cinema Experience — continuidade Home e ficha (Roku 0.22.32)

- Harmoniza superfícies Home/fichas diretas e add-ons; corrige duplicação do título de fallback no foco Roku, limita texto direto à coluna editorial e melhora tipografia Android. CI pendente.

## Cinema Experience — composição adaptativa (Roku 0.22.31)

- Mobile: política real de altura do destaque revista, poster vertical preservado no destaque e nas filas panorâmicas; fallback textual e tipografia de cartões. TV: palco editorial mais alto. Roku: arte panorâmica ocupa o palco até à margem segura, com asserções de geometria.
- CI e revisão visual pendentes; sem expansão de largura de cartões ou alteração de rotas.

## Cinema Experience — primeira revisão visual (Roku 0.22.30)

- Home mobile: palco maior, tipografia editorial e contraste ajustado. TV: destaque e hierarquia tipográfica. Roku: palco neutro, navegação menos ornamental, resposta de foco mais rápida e título contextual sobre poster focado, respeitando redução de movimento.
- Mantém IDs, fontes, seleção e reprodução. Expansão de largura de cartões e validação visual física ainda pendentes. CI pendente.

### Correções de integração do lote de episódios

- Kotlin: adaptador privado preserva o modelo interno (erro de compilação do SHA c95400a). Rejeita cliques/prefetch da página anterior durante DiffUtil e confirma perfil na reprodução.
- Roku: contagem de episódios vistos calculada ao preencher temporada, não a cada movimento de foco. Novo SHA deve repetir CI.

## Roku 0.22.29 (candidato de teste)

- Ficha de séries por add-ons com painel de sinopse, estado e progresso do episódio focado, contagem da temporada e nomes ordenados; extras no fim e seleção explícita também em séries só com extras.
- Corrige respostas tardias de tradução, coleção e temporada; limpa estado anterior ao mudar de título e evita marcar todos como vistos quando o ID da biblioteca não existe na lista.
- Retorno do seletor de fontes ao episódio e seleção por ID exato. Não altera a ficha Xtream direta, resolução de fontes nem distribuição. CI e aparelho pendentes.

## Desenvolvimento Android · temporadas e episódios Cinema

- Ficha de séries por add-ons: temporadas ordenadas, extras no fim, IDs duplicados/ inválidos descartados, filtros Todos/Por ver/Em curso/Vistos, contagem e páginas de 24.
- Estado de temporada, filtro e página restaurável; seleção inicial no episódio em curso. Linhas incrementais com DiffUtil e progressos limitados, sem nova consulta de rede ao filtrar.
- Fontes abertas de um episódio mantêm a identidade e tentam restaurar o foco ao regressar; mudança de perfil invalida a ficha. Não altera a ficha direta Xtream nem a lógica de resolução de fontes. CI e hardware pendentes.

## Roku 0.22.28 (candidato de teste)

- Painel temporal do guia lateral: apresenta até três intervalos confirmados do canal selecionado, horários locais e progresso do programa atual, preservando a emissão visível e sem novos pedidos.
- Estado explícito de ausência de programação; sem inferir horários, programas ou disponibilidade de gravações.
- Mantém pesquisa e confirmação de canal, fecha o painel com o guia. CI e teste físico pendentes.

## Desenvolvimento Android · Player Cinema e guia

- Cabeçalho de reprodução com tipo, estado e resolução do vídeo ativo (não a qualidade anunciada); indicador temporal EPG só quando conhecido. Preserva o transporte Media3.
- Seleção de canais com pesquisa local assíncrona, acentos e palavras, favoritos, agora/a seguir, progresso, cancelamento do trabalho e imagens recicladas. OK no comando abre guia; canal atual não é reiniciado.
- Proteções de seleção obsoleta, suspensão, PiP e saltos em vídeos muito curtos. Smoke de áudio repete apenas leitura transitória do XML mantendo as asserções.
- Base 2d30877: compilação, Roku e TV aprovados; smoke mobile falhou durante leitura de preferências após legendas. Causa exata do ADB não confirmada. Novo CI pendente.

## Desenvolvimento Android · destinos Cinema (candidato de teste)

- Android mobile e TV: destinos Filmes/Séries partilhados, roteamento por fonte selecionada (add-ons, Xtream ou M3U), escolha explícita quando há várias fontes híbridas. Tabs mobile independentes do destaque; em paisagem acesso pelo menu superior.
- Catálogo Android: rejeita resultados de consultas antigas, cancela ao alterar o âmbito, mantém cartazes durante paginação e oculta tipos não autorizados; Home TV evita reconstrução idêntica e conserva a identidade do destaque. Protege a animação contra callbacks de arte reciclada.
- Novos testes e emuladores pendentes; versão/assinatura Android e distribuições públicas inalteradas.

## Roku 0.22.27 (candidato de teste)

- Pesquisa de canais por nome, palavras, acentos e número dentro do guia de sete linhas; confirmação conserva o índice original; pesquisa sem resultados não muda a emissão. Diálogo invalidado quando muda media ou estado do leitor.
- Menu Cinema comum Roku com margem de segurança, contador e retorno ao primeiro item ao abrir novas opções; preserva comandos e ações existentes.
- Base Roku 0.22.26 aprovada no job Roku. Novo CI e validação física pendentes; distribuições públicas inalteradas.

## Roku 0.22.26 (candidato de teste)

- OSD Cinema com tipo de conteúdo, estado do vídeo, duração e progresso real de VOD, ou horário/progresso EPG no canal atual. Não apresenta duração antiga antes de começar.
- Guia de canais com horário atual e barra de progresso do programa selecionado; acesso também pelas opções, sem materializar toda a lista. Teclas de transporte bloqueadas durante a exploração.
- Dissolução breve do OSD respeita movimento reduzido. Sobreposições e temporizadores são limpos na mudança de media, opções, minimização, suspensão e fecho.
- Conserva o transporte nativo e não altera Android, publicação, assinatura ou origem do conteúdo. CI e validação física pendentes.

## Roku 0.22.25 (candidato de teste)

- Guia lateral sobre o vídeo em direto: OK abre, Cima/Baixo percorrem canais sem interromper a emissão, Esquerda/Direita avançam por sete posições; OK confirma a mudança e Voltar fecha sem mudar de canal.
- Sete linhas reutilizadas, posição no catálogo, canal em direto, programa atual e próximo do canal selecionado. Atualização local a cada 30 segundos, sem novas consultas de rede.
- Sem alteração de Android, credenciais, assinaturas ou distribuição pública. CI e ensaio físico pendentes.

## Roku 0.22.24 (candidato de teste)

- Substituição do Início azul: destaque com texto e arte em áreas próprias, filas 2:3 e rótulos de catálogo mais claros. Quando só há cartaz, não é escondido atrás do degradê. A lista mantém os identificadores e filtros originais.
- Ficha Xtream: fundo neutro, arte afastada da sinopse e episódios com número próprio e título legível. O comando conserva o episódio/capa da mesma fonte.
- Ensaios de código e empacotamento; falta executar em televisor. Sem alterações Android, menu de áudio/legendas ou publicação.

## Roku 0.22.23 (candidato de teste)

- Sessão da Noite no Início e nas fichas; capas panorâmicas quando disponíveis, alternativa vertical, dois atalhos explícitos para filme e navegação sem trocar de fonte.
- Não publicado; falta ensaio em televisor físico.

## Desenvolvimento · Sala HJ (Roku 0.22.21)

- A Home mantém a arte anterior enquanto chega a nova e faz a dissolução com ligeiro movimento e luz de palco. Escolhas rápidas descartam a arte em trânsito; erros tentam só a capa do mesmo título. Novo indicador da posição na fila.
- O menu lateral e a entrada da ficha respondem ao comando sem animações em ciclo. «Reduzir movimento» mantém as transições imediatas. O acesso direto ao filme e à série da 0.22.20 não é alterado.

## Desenvolvimento · título direto da Home (Roku 0.22.20)

- Filmes já presentes na Home passam a abrir a própria ficha com OK e a reproduzir com «Ver filme»/Play sem recarregar o catálogo. Séries abrem a ficha e só consultam os episódios daquela série.
- Não há desvio para «Listas e conta» nem troca de fornecedor quando a origem muda. A alteração não elimina a entrada explícita em Filmes, Séries, Catálogo ou TV ao vivo.

## Desenvolvimento · Filmes, Séries e Direto (Roku 0.22.19)

- Primeira linha da Home: Filmes, Séries e TV ao vivo. No modo direto, cada botão de VOD abre todos os títulos disponíveis do seu tipo na fonte escolhida. Categorias e pesquisa permanecem dentro da secção. No modo híbrido, os botões filtram os catálogos já carregados na Home.
- Ecrã TV ao vivo Cinema com fontes/categorias, lista de canais e informação «No ar / A seguir» vinculada ao foco. A pré-visualização de vídeo dentro do guia ainda não integra este lote.

## Desenvolvimento · Catálogo Cinema (Roku 0.22.18)

- Filmes e séries de listas diretas deixam de usar a lista visual de canais. Grelha de cartazes com salto para uma página, área editorial que acompanha o foco e ficha do título com a ação de ver filme/episódios.
- A Home abre a ficha do mesmo título no catálogo; voltar dos episódios restaura a página e o cartaz. O guia de TV ao vivo permanece separado.
- Android: corrigida uma referência inválida no estado de conta removida da Pesquisa que bloqueava a compilação dos lotes anteriores.

## Desenvolvimento · Home Cinema (Roku 0.22.17)

- Novo menu lateral por comando: recolhe enquanto navegas pelos cartazes e expande com rótulos e foco visível. A fila conserva o cartaz ao passar pelo menu.
- Palco cinematográfico contínuo, composição diferente para fundo horizontal e cartaz vertical, duas zonas de leitura e filas mais visíveis. O erro da lista usa o mesmo sistema visual. Mantém a recuperação Xtream e o isolamento de fontes de 0.22.16.

## Desenvolvimento · recuperação de listas Xtream (Roku 0.22.16)

- Consultar categorias quando a resposta geral falha, expira ou não é utilizável. Pedidos independentes em pares e leitura alternativa da M3U da mesma conta, sem tentar outra origem.
- Reutilizar resultados limitados por conta e perfil entre Início e Catálogo. O painel distingue lista vazia, leitura incompleta e recusa do fornecedor; botões encurtados e alargados no modo direto.

## Desenvolvimento · pesquisa e regresso (Roku 0.22.15)

- Android e Android TV: contagens por filtro durante a pesquisa, seleção guardada por perfil e tentativa de reposição do cartaz/posição após recriação, desde que pesquisa, filtro e fonte sejam os mesmos.
- Roku: pesquisa de catálogo direto com filtro declarado, pré-preenchimento e limpar pesquisa. Título da coluna identifica a categoria, pesquisa ou episódios; as pesquisas preservam filmes e séries mesmo com IDs iguais e são insensíveis a acentos comuns.

## Desenvolvimento · experiência por fonte (Roku 0.22.14)

- Android e Android TV: a fonte selecionada fica visível no Início e na Pesquisa. «Alterar» abre Conteúdo; uma conta removida tem mensagem e ação próprias. O Início direto não mostra o atalho genérico de Explorar.
- Roku: no modo direto, Filmes e séries, TV ao vivo e Definições têm as suas rotas explícitas. Novo painel com escolha de fonte, tentativa de novo carregamento e aviso parcial sem esconder os títulos disponíveis.

## Desenvolvimento · invalidação do catálogo (Roku 0.22.13)

- Android e Android TV: Início, Pesquisa e catálogo Xtream descartam respostas da seleção anterior, inclusive A → B → A, e esvaziam os resultados se a conta fixada for removida.
- Roku: Início e listas VOD verificam periodicamente a fonte visível. A conta removida/trocada limpa resultados, cancela pedidos e mantém a escolha com o utilizador. Um episódio pendente não pode reaparecer de outra conta.
- O cenário em emulador mobile estende o teste de duas contas: retém a consulta à conta A, remove A no menu real e verifica que a resposta antiga não repõe A nem revela B.

## Desenvolvimento · correções auditadas (Roku 0.22.12)

- Android, Android TV e Roku: o fornecedor de reserva para legendas é consultado se faltar o idioma ou a variante preferida, mesmo que exista uma alternativa em inglês. Se o fornecedor de reserva falhar, preservam-se as faixas existentes. Android expõe PT-PT e PT-BR em Definições.
- Roku: separar cartazes de filmes e séries dentro de categorias mistas. A seleção Xtream usa identidade estável de servidor/utilizador e aceita rotação de palavra-passe sem mudar de conta.
- Mostrar o âmbito e a conta escolhidos nas Definições Android e junto do perfil no Início Roku.

## Desenvolvimento · catálogo por fonte (Roku 0.22.11)

- Android e Android TV: uma escolha configura filmes e séries de uma vez. O modo Xtream pode fixar uma conta por perfil; a Home e a Pesquisa não mostram cache de outras contas e títulos sem cartaz também são navegáveis.
- Roku: fonte de catálogo no perfil, com Início, Pesquisa e categorias limitados à lista escolhida nos modos Xtream/M3U. TV ao vivo mantém a seleção independente. Híbrido continua disponível.
- Legendas: se não houver resultado adequado nas fontes configuradas, tentar a integração OpenSubtitles sem alterar o fornecedor do vídeo. Não garante legenda quando faltam dados para identificar a edição.

## Roku 0.22.10 · sideload de desenvolvimento

- Recuperar filmes e séries por categoria quando a conta devolve uma lista global vazia ou demasiado grande. Resultados parciais são identificados, sem cruzar contas nem tentar outra origem quando as credenciais são recusadas.
- Processar episódios em listas planas ou agrupadas. Voltar dos episódios repõe a série na página original. Ao mudar de fonte ou sair antes de carregar, o pedido abandonado não pode reabrir a lista.

## Desenvolvimento · percurso de reprodução Xtream

- Android: restaurar o cartaz, a pesquisa e a categoria ao voltar do leitor ou recriar o catálogo; pedidos de reprodução pendentes são cancelados quando se muda de filtro.
- Séries: aceitar episódios agrupados por temporada ou em lista, com ordenação, validação e separação por conta. Resposta inválida não é tratada como série sem episódios.
- CI mobile: novo percurso com duas contas sintéticas, IDs coincidentes, catálogo parcial, ficheiro H.264, regresso e rotação. Este cenário não substitui um fornecedor ou aparelho real.

## Desenvolvimento · recuperação e estado Xtream

- Android: quando «Todas» devolve uma lista vazia, consulta até quatro categorias da mesma conta; preserva títulos encontrados se só algumas categorias responderem, sem apresentar a amostra como catálogo completo.
- Android: pesquisa e categoria por tipo mantidas durante a recriação do ecrã, apenas na mesma conta e perfil. Home e pesquisa voltam a verificar a fonte e o perfil antes de mostrar títulos.
- Roku: manifesto e configuração de evidências voltam a concordar em 0.22.9. O teste de distribuição passa a detetar desvios antes de empacotar.

## Roku 0.22.9 · sideload de desenvolvimento

- Pesquisa: filtros Todos, Filmes e Séries; a escolha é guardada por perfil. Repetir a consulta sem voltar a escrever, com estados distintos para falta de add-ons, indisponibilidade, resultado vazio e resposta parcial.
- Comando: navegação entre teclado, filtros e cartazes; a abertura de Detalhes conserva os resultados e o filtro no ecrã anterior. Filmografia sem confirmação é apresentada como pesquisa pelo nome.
- Consultas antigas deixam de preencher o ecrã; pesquisas usam apenas catálogos de filmes e séries que declaram suporte a pesquisa sem parâmetros obrigatórios adicionais.

## Em desenvolvimento — movimento na Home Roku

- O destaque não volta a deslizar por causa de uma atualização de progresso ou catálogo no mesmo título. A mudança explícita de título continua animada, salvo com movimento reduzido. Uma imagem que termine de carregar com a Home oculta não inicia uma animação.

## Em desenvolvimento — foco na Home Roku

- Restaurar o cartaz na fila certa após atualizar a Home, mesmo quando dois catálogos têm o mesmo nome ou «Continuar a ver» muda a ordem das filas. Android e versões públicas não mudam.

## Em desenvolvimento — guia de TV ao vivo

- Android: guia Xtream curto com até três pedidos simultâneos, fila limitada, cache de 512 entradas, resposta até 256 KiB e timeout; conserva a programação seguinte e atualiza o leitor em canais ao vivo.
- Android/Roku: rejeição de datas e intervalos inválidos; títulos em texto/base64, remoção de duplicados, ordenação antes do limite. Roku: programa atual e seguinte corretos com lacunas e sobreposições, mesmo no miniguia.
- Fixtures JVM/BrightScript e execução do guia no Platform CI. Não é uma nova Stable; a confirmação em fornecedor e hardware continua aberta.

## Em desenvolvimento — recuperação e sondagem de fontes

- Android: pedidos HTTP da corrida cancelados ao terminar a sessão, ao atingir o orçamento ou ao escolher a fonte. Limite de três chamadas por corrida e de oito candidatos.
- Android: distinguir manifestos HLS de vídeos de espera, conservar a indicação HLS em URLs sem extensão e não marcar respostas temporárias como falhas definitivas. Pré-aquecimento limitado a 256 KiB.
- Roku: sondagem HEAD sem transferir corpos completos para memória, classificação HLS e recuperação de sondagens inconclusivas. Novos casos unitários Android e BrightScript.
- Código em validação: não representa nova Stable nem ensaio em aparelho Roku.

## Em desenvolvimento — sincronização e integridade de histórico

- Android: snapshot do perfil principal para LAN e cloud; não aplicar respostas após mudança de perfil ou edição concorrente; gerar identificador cloud antes da captura LAN.
- Roku: escritas LAN exigem protocolo v2 e revisão; respostas cloud antigas ou de outro estado são descartadas. Android antigo e Roku antiga precisam de atualização coordenada para sincronizar; não são publicados neste lote.
- Intervalos de episódios malformados, invertidos ou excessivos são rejeitados; conjuntos longos válidos são divididos em blocos e a expansão é limitada.
- Novos casos de regressão para negociação v1/v2, revisão incorreta, HTTP 409, edição local antes/depois do POST, perfil secundário, mudança de perfil e intervalos. CI e aparelho real ainda por validar.

## Stable 1.9.152

- Android. Descoberta de Roku na rede local e diagnóstico separado da versão instalada, da sincronização e do instalador.
- Android. O restauro recupera dados de perfis secundários, aceita cópias Android antigas e distingue ficheiros da Roku.
- Android TV. Nova Biblioteca com progresso e navegação por comando. Pesquisa Android com layout dedicado em paisagem.

## Sideload Roku 0.22.8

- Roku. A configuração pelo telemóvel tem código da sessão, campos identificados e seleção de um ficheiro JSON para restaurar.
- Roku. O leitor de TV ao vivo mostra o progresso do programa atual e a hora da emissão seguinte quando o guia fornece horários.

## Stable 1.9.150

- A Pesquisa Android conserva os resultados dos fornecedores que responderam.
- Nos Detalhes, a ação «Repetir consulta» fica acessível sem sair do painel de fontes.
- O leitor cancela pedidos da sessão anterior e remove dados de acesso dos diagnósticos.
- A atualização preserva o certificado original. O ZIP público Roku mantém a versão 0.22.6.

## Stable 1.9.148

- Pesquisa Android com layouts próprios em retrato, paisagem e TV, incluindo recuperação de erros de fonte e reposição do filtro.
- Biblioteca com filtro por perfil e gravações no guia quando a lista M3U declara o arquivo.
- Ajuste WebVTT e SRT durante a reprodução. A escolha de faixa do título respeita a preferência de áudio do perfil.
- Códigos QR de ligação Stremio e Trakt gerados no dispositivo.

## Stable 1.9.146

- Android mobile. O Início dá espaço próprio à imagem e conserva o título escolhido ao mudar de orientação. Os Detalhes ganham sinopse expansível, regresso dedicado e um painel de leitura separado da imagem.
- Android TV. A navegação usa ícones e texto, com contorno de foco visível.
- Android. Esta versão reúne também a nova abertura, a grelha de TV e as melhorias de recuperação de reprodução e de legendas dos lotes anteriores.

## Em desenvolvimento — Biblioteca, reprodução e guia Roku

- Pesquisa Android e Roku. Os resultados disponíveis mantêm-se à vista quando só parte das fontes responde.
- Detalhes Android e Roku. O painel explica o resultado da consulta e permite repetir a pesquisa de fontes sem sair do título.
- Guia Roku 0.22.7. Os programas terminados podem abrir uma gravação quando a lista M3U declara a retenção e o endereço do arquivo. O cabeçalho identifica a gravação antes de abrir o leitor.
- Biblioteca Roku 0.22.7. Um ecrã próprio reúne o progresso, as listas do perfil e os títulos guardados no Stremio do perfil principal. O botão Play permite retomar na fila «Continuar a ver».
- Biblioteca Android TV. Abre a partir da navegação do Início e organiza o progresso do perfil e os títulos Stremio em filas para comando.


- Pesquisa Android. Painel por plataforma e ações específicas para filtro vazio, falha de fornecedor e ausência de resultados.
- Pesquisa Roku. A contagem acompanha os resultados e o comando navega para trás na fila antes de voltar ao teclado.
- Legendas Android. O ajuste de tempo fica na reprodução a que pertence e não substitui as faixas de outro título.


- Biblioteca Android. Filtros e ordenação são lembrados por perfil. O ecrã indica quando falta ligação, quando o filtro está vazio e como voltar a tentar.
- Android. O guia permite ver programas terminados se a lista M3U indicar o endereço e a retenção da gravação.
- Android. O ajuste de tempo das legendas SRT e WebVTT preserva o diálogo e funciona independentemente do idioma do dispositivo. As ações Voltar em catálogos e listas são anunciadas pelo leitor de ecrã.
- Definições Android. Os códigos QR de ligação Stremio e Trakt são gerados no dispositivo.
- Roku. A grelha mantém a seleção em programas sobrepostos. As teclas de avanço e recuo navegam por janelas e a repetição regressa ao horário atual.

## Stable 1.9.144

- Android. Corrige o parser do manifesto no runtime Android e muda a descoberta Stable para `release-v2.json`. Mantém o APK e os ficheiros usados pelos clientes legados.
- Distribuição. A publicação passa pelo ensaio de atualização na aplicação num emulador isolado, com transferência interrompida, validação do certificado e verificação dos dados após a instalação.

## Em desenvolvimento — guia Android e Roku 0.22.7

- Android. O guia separa a janela horária dos controlos. Em Android TV, o comando passa da barra de horário para os programas. O cabeçalho acompanha o programa, o canal e a hora em foco. O guia conserva a janela e o filtro após mudanças de configuração.
- TV ao vivo. A grelha destaca o canal e o programa selecionados, apresenta a sinopse e a hora no cabeçalho e conserva o horário ao mudar de canal. O botão Play abre a emissão diretamente. A grelha retém o foco até o utilizador regressar à lista. Quando falta programação XMLTV para o canal, consulta o guia curto da conta Xtream quando disponível.

- Reprodução Android. O leitor deteta HLS pelo endereço resolvido. Uma tentativa HLS num canal não altera o formato da fonte seguinte. As escolhas de legendas por título continuam a aplicar-se ao mudar de fonte. Escolher uma legenda externa ativa-a no título atual e as pesquisas de episódios anteriores deixam de aparecer.

## Candidato Stable 1.9.143 e Roku 0.22.6

- Stable no GitHub. O manifesto continua no ramo `apk`, com os ficheiros legados. A etiqueta do pacote versionado mantém a transferência e a retoma associadas ao APK escolhido.
- Histórico Android. As notas preservadas no código original passam a estar consultáveis por versão publicada. As entradas sem notas identificáveis informam disso.
- Android. O leitor mobile passa a ter uma fila própria para legendas, áudio e fontes, com botões identificáveis pelo leitor de ecrã. Na Android TV, o título tem margem de segurança e o destaque mantém o foco sem ampliar o cartão.
- Roku. O OSD agrupa o título e os comandos disponíveis. Na televisão em direto, o miniguia separa a emissão atual dos canais adjacentes.

## Em revisão — recuperação de 12/12/2026

- Roku: scripts externos para 13 componentes SceneGraph. BrighterScript 0.73.9
  passou de 21 diagnósticos na base para zero após a recuperação.
- Curador: preflight Bearer interoperável e preservação de intervalos de vistos
  de temporadas longas na conversão entre formatos Android e Roku.
- Android: atualização verifica identidade, versão e certificado antes de
  disponibilizar o APK. A compilação debug deixa de consultar o canal de
  produção. Xtream preserva o prefixo da conta e a codificação das
  credenciais e cancela pedidos de catálogo anteriores ao trocar de separador.
- Platform CI: pacote debug Android e pacote sideload Roku com checksums e
  informação de validação, disponibilizados como artefactos.

## Não publicado — branch security/phase-01-worker-hardening
- Curador: redação de erros, cabeçalhos HTTP, validação URL/redirect, limites de corpo e concorrência, cache opaco e respostas privadas, tratamento de falhas KV, endpoint Bearer com compatibilidade legada.
- Android/Roku: migração inicial para cabeçalho Bearer; Android bloqueia redirects automáticos; Roku ativa verificações TLS explícitas. Build/hardware ainda não confirmados.
- CI: validação independente Curador aprovada em mocks; Platform CI Android/Roku adicionado sem publicação. Android SDK em correção; última configuração explícita não validada.
- Roku: entrypoint Task renomeado para executeTask; 8 diagnósticos eliminados (29 → 21). Scripts CDATA restantes aguardam confirmação da operação interrompida.

Ver `docs/HANDOVER.md` para SHAs e runs. Não confundir este registo com release instalada. Sem novo APK/ZIP validado ou deploy confirmado. Fundir com histórico existente sem substituir entradas antigas.

## Em revisão — versionamento e frentes independentes

- Canais debug, beta e stable com configuração comum, identificação por commit e validação da progressão antes de publicar.
- Atualizações autenticadas, transferência interrompida recuperável e histórico por versão nas Definições.
- Limites de pedidos e de expansão de histórico do Curador.
- Tamanho estruturado de fontes usado na seleção Android e Roku, isolamento de XMLTV e estados de catálogo mobile.

## Em revisão — segurança, recuperação, catálogo e identidade

- Curador preserva o KV em caso de dados inválidos, evita escritas redundantes e respeita respostas de limite de pedidos TorBox.
- O pipeline verifica o manifesto antes de mover os feeds e acrescenta a migração Android em emulador ao gate de publicação.
- Os leitores recuperam fontes elegíveis já ultrapassadas. Roku preserva a posição ao mudar para uma alternativa.
- A Home e a pesquisa distinguem a descoberta de títulos da reprodução. Os detalhes mostram o estado da consulta de fontes.
- Nova identidade Hortêncioflix com ícones Android e Roku e abertura adaptada à acessibilidade.

## Em revisão — Android 1.9.139 e Roku 0.22.5

- Home Android TV com destaque panorâmico, ação direta para os detalhes e contorno visível quando recebe foco.
- O menu do leitor em direto alterna entre o canal atual e o último sintonizado nesta sessão. Android cancela consultas antigas ao avançar rapidamente.
- A atualização Android retoma transferências interrompidas se a origem aceitar o intervalo. O APK completo mantém a verificação de integridade, versão e assinante.


### Desenvolvimento — Cinema Roku
- Home: palco panorâmico contínuo, navegação com largura explícita, metadados e sinopse ampliados, cartazes maiores e estado vazio sem destaque antigo. A ação corresponde ao título apresentado, não a outro título focado durante debounce.
- Cartazes: foco âmbar, redução de movimento, limpeza de itens reciclados e progresso recalculado. Detalhes, biblioteca, menu e skeleton partilham a paleta Cinema. Validação de firmware e capturas pendente.


### Desenvolvimento — Cinema mobile e abertura
- Masthead persistente, acesso ao perfil mesmo sem catálogo, atalhos antes do destaque, cartazes com cantos de 12 dp e paginação adaptada à largura e escala tipográfica.
- Halo radial na abertura Android, tons Cinema e brilho moderado na Roku; duração e preferências de acessibilidade preservadas. Não substitui os ícones publicados.


### Desenvolvimento — Cinema Live e leitor
- Roku: nova composição de TV ao vivo, painel de categorias, canais e programação separados; cores Cinema no OSD/miniguia, foco e selos de canais.
- Android: cartões de canal com contorno de foco, alvos de 48 dp, controlos de reprodução e timeline Media3 em âmbar, OSD e legendas de contexto com leitura ampliada.
- Guia Xtream: validação de base64 sem re-encode, parsing de epoch inteiro, deduplicação limitada e mensagens explícitas das fixtures. O CI anterior terminava com «Not implemented»; a causa exata e a aprovação da nova execução ainda precisam de confirmação.


### Desenvolvimento — Cinema Detalhes e catálogo
- Android: links funcionais de secção, cartões de episódios/fontes, cancelamento de imagens e prefetch obsoleto, Biblioteca com contexto e contagens, Pesquisa e Definições harmonizadas.
- Roku: Pesquisa e histórico, foco de episódios/fontes, progresso percentual na Biblioteca e Definições com painel contextual.
- Smoke ampliado para Biblioteca e Sinopse. CI integral e capturas físicas pendentes; sem publicação Stable.


### Desenvolvimento — Cinema, responsividade e Guia TV
- Home: destaque antes dos atalhos e controlos antes da sinopse, variante compacta em paisagem, preservação da seleção; navegação inferior horizontal de 52 dp em paisagem e deteção de IME via insets.
- EPG Android: tipografia, foco e contraste, emissão atual em âmbar, recorte geométrico sem interseções de alvos e sem alterar horários originais.
- Ligação Android–Roku em passos, código ocultado no menu geral Roku; cartazes e movimento com reciclagem e poupança de energia.
- Testes: lógica pura verificada localmente em Kotlin (6 cenários e 10 000 janelas aleatórias), casos JUnit e smoke reforçado para verificar o CTA visível e acionável em paisagem. CI e capturas reais do novo lote pendentes. Sem publicação Stable.


### Desenvolvimento — Cinema Web
- Portal Roku responsivo com fontes, serviços, atualizações e cópias de segurança, navegação por secções, foco visível e aviso HTTP.
- Carrossel Android: resolução do holder atual, reaplicação ao anexar e limpeza de imagens ao reciclar. Marca bicolor no cabeçalho.
- Fixtures Web integradas no Platform CI. PNG de distribuição e logotipo definitivo permanecem pendentes.


### Desenvolvimento — Cinema Home e CI
- Home: atualizações seletivas de filas e destaque, sem animação global da lista; imagem e texto animam apenas o título alterado. Seleção manual por padrão, rotação opcional em Definições.
- Retrato compacto: imagem reduzida, CTA/paginação em linha quando há largura, títulos e sinopse proporcionados; títulos de fila com foco consistente.
- CI: concorrência separada por SHA; smoke manual exige avanço/recuo/avanço e preservação em paisagem. Novos testes da política de layout. Correção mobile ainda por confirmar em emulador.


### Desenvolvimento — Cinema, âncora da Home
- Mostrar o primeiro destaque quando chega acima da fila inicialmente visível, sem interferir com quem já percorreu o catálogo. Preservar DiffUtil e seleção manual. Smoke mobile ainda por confirmar.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


### Desenvolvimento — Cinema, recursos Android/TV
- Símbolo completo e faces da abertura (288 × 288), wordmark (611 × 100), banners de 320 × 180 e 640 × 360 recoloridos; dimensões e alfa preservados. Validação integral do gerador e Roku pendentes.


### Desenvolvimento — Cinema, Roku e gerador
- Ícones Roku HD/FHD, splash 720p/1080p, símbolo e faces, halo, wordmark e fundos nine-patch migrados; dimensões e transparência preservadas.
- Gerador harmonizado, verificação pixel a pixel dos PNG, binária para XML/WAV; quatro testes de paleta, alfa, nine-patch, comparação e vetor. CI de marca independente. Geometria e tipografia licenciada preservadas. CI/hardware ainda a validar.


### Desenvolvimento — Cinema, movimento e QA
- Android: controlos locais de redução de movimento e abertura; política comum, prevenção de overlay duplicado e dispensa por toque.
- Roku: deadline armado antes do media, início após observador de done, limpeza idempotente e transições sem movimento quando configurado.
- QA: 30/30 recursos no commit 315d06e coincidem com o gerador local; 27 verificações Kotlin isoladas passaram. Corrigido comando YAML do novo job brand-assets que impedia o arranque do CI (run 49246357995); sideload Roku desse commit passou. Fixture Roku e novo CI ainda por executar. Sem publicação.

## Desenvolvimento · Cinema · 14/12/2026

- Regresso do leitor ao título em filmes e séries, recuperação de foco nas filas e preservação da posição horizontal mobile.
- Fundo alternativo em Detalhes, transição da arte, controlo de movimento no leitor e melhor contraste no carregamento Roku.
- Ícone redondo Android ligado ao manifesto, cor de arranque Roku alinhada, licença Inter e verificações de recursos.
- Ensaio de ida e volta com vídeo local e imagem atrasada em Android e Android TV. Sem promoção para Stable.
