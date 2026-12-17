# Hortêncioflix — lista de afazeres

## Incremento 0.22.46

- Pesquisa por categorias Android com cobertura e cancelamento explícitos; Roku preserva seleção e só reconstrói quando há novos resultados.
- Home Roku com timeout de aquisição e atualização de histórico; ficha Roku mantém página e atualiza estados de episódio.
- Ficha de filme Xtream Android adaptativa, ação de retomar/recomeçar, temporada preferida, segurança do rótulo da conta.
- Sincronização: reativação de progresso posterior à remoção e interseção com contas retidas. OSD Roku apresenta tempo restante e débito quando disponível; diagnóstico só expõe host validado.
- Verificar CI, hardware físico, cobertura multiorigem, retoma fora da seleção editorial e aceitação visual antes de encerrar as frentes.


## Incremento 0.22.45

- Sincronização Xtream LAN opcional por conta comum, limitada aos 12 títulos mais recentes e ao perfil Principal. Retoma por episódio, conclusão, remoção confirmada e proteção do histórico local. Validar cliente antigo, relógios, conflitos e dispositivos físicos.


## Incremento 0.22.44

- Pesquisa Xtream por categorias com continuação explícita, resultados parciais úteis e sem pedidos em cadeia ilimitados. Validação física e medição em listas reais permanecem obrigatórias.


## Programa integrado · Roku 0.22.43 / Android

- Home Roku: transição da informação selecionada respeita redução de movimento; validar D-pad e fluidez real.
- Xtream: expandir pesquisa mantém consulta/filtro na mesma fonte e geração; testar fornecedor com índice parcial e mudança de perfil.
- Fichas diretas: progresso exato, reinício de filme e painel de episódio; testar retoma após fechar leitor, temporadas e bloqueio.
- Leitor: áudio/legendas no OSD VOD; Definições: seleção de conta/lista já configurada.
- Android: gradiente de cartaz por tema, tipo de conteúdo mobile e dimensionamento de imagens Mobile/TV.
- Sync: evitar que histórico IPTV local ocupe o limite do histórico compatível Roku; continuar desenho de identidade partilhada para histórico direto.
- CI e validação física do candidato pendentes; não promover.

## Roku 0.22.42

Home Cinema Glass com títulos de cartões, comandos/progresso separados, separador ativo e âncoras entre secções. Corrigir regressão de empacotamento por divergência de versão e validar em CI/aparelho.

## Roku 0.22.41

Contexto de navegação na Home, previsão do destino vertical, identidade estável de categorias e invalidação em mudança de bloqueio parental. Validar D-pad, mudança de perfil/PIN, categorias homónimas, captura HD/FHD e CI.

## Roku 0.22.40

Início Xtream progressivo, retoma e fila visível. Testar tempo real de abertura, títulos de retoma e navegação em hardware.

## Roku 0.22.39

EPG temporal dentro do leitor, pesquisa e consulta contextual. Aceitação física e medição de fluidez pendentes.

## Roku 0.22.38 — evolução funcional

Catálogo Xtream a pedido, ficha única para títulos diretos e temporadas com seleção por identidade. Validação física, tempos de abertura, pesquisa global e desempenho ainda pendentes.

## Cinema Glass — revisão de feedback em aparelho real

A versão 0.22.36 passou CI, mas não passou aceitação visual nas fotografias do utilizador. 0.22.37: navegação sem truncamento, fallback editorial por proporção, cache VOD limitada, feedback/retry e metadados Xtream. Não declarar conclusão global.

## Cinema Glass Roku 0.22.36

Home, fichas, pesquisa, biblioteca, definições, TV ao vivo, OSD/guia e opções partilham recursos glass originais. A aceitação visual e física mantém-se pendente. Ver MASTER_ROADMAP HF-10-09 / HF-11-03 / HF-12-03.

## Cinema Glass Roku 0.22.35

Nova composição hero + viewport de navegação, molduras glass portáveis e rail secundário oculto. Testes estáticos e lógica acrescentados; falta certificação em hardware e imagens reais. Ver HF-10-09.

## Cinema Experience — continuidade 17/12/2026

Correção API21, painel de episódios Xtream e navegação superior Roku: implementados, CI do novo commit pendente. HF-10-09 / HF-11-03 permanecem parciais até validação.

## Cinema Experience — progresso 17/12/2026

Expansão de largura interna e fila de retoma panorâmica implementadas na Home Android TV/Roku; validação integral do novo candidato e fidelidade visual ainda pendentes. Referência: MASTER_ROADMAP.md HF-10-09 / HF-12-03.

## 17/12/2026 · Ficha de episódios Roku

HF-12-05b/HF-11-03: painel informativo do episódio e isolamento dos dados de cada título/temporada. [Matriz](docs/VALIDATION.md#ficha-de-episódios-roku-02229).

## 17/12/2026 · Temporadas Cinema Android

HF-11-03a/HF-11-15/HF-12-05: ficha por add-ons com seleção e filtragem independentes da reprodução. [Matriz](docs/VALIDATION.md#temporadas-e-episódios-cinema-android).

## 17/12/2026 · Painel temporal Roku

HF-03-22a: detalhe do horário no guia em reprodução, limitado ao snapshot existente. [Matriz](docs/VALIDATION.md#painel-temporal-roku-02228).

## 17/12/2026 · Player Cinema Android

HF-12-06d/HF-11-04: dados confirmados pelo Media3, guia com pesquisa local e proteção de ciclo de vida. [Validação](docs/VALIDATION.md#player-cinema-e-guia-android).

## 16/12/2026 · Destinos Cinema Android

HF-12-04a/HF-11-05: destinos por tipo Android e proteção de consultas e foco. Validar as combinações de fonte, perfis, dimensões e D-pad em [VALIDATION.md](docs/VALIDATION.md#destinos-cinema-e-catálogos-android).

## 16/12/2026 · Pesquisa do guia e menu Cinema

HF-12-06c/HF-10-06: pesquisa no guia Roku e painel comum de opções. Validar seleção, regressão dos menus e 720p/1080p em [VALIDATION.md](docs/VALIDATION.md#pesquisa-do-guia-e-menu-cinema--roku-02227).

## 16/12/2026 · OSD Cinema Roku

HF-12-06b/HF-10-09: apresentar dados confirmados pelo vídeo ou EPG, não pelo tamanho da lista nem pelo título anterior. Testar movimento reduzido, foco e sobreposição com controlos nativos. [Matriz](docs/VALIDATION.md#osd-cinema-e-guia--roku-02226).

## 16/12/2026 · Guia sobre o leitor Roku

HF-03-08/HF-03-09/HF-12-06a: guia lateral navegável com sete linhas sobre a emissão existente; o canal só muda com confirmação. Ver critérios e limites em [VALIDATION.md](docs/VALIDATION.md#guia-lateral-em-direto--roku-02225). Não é um TimeGrid XMLTV integral.

Atualizada a 14/11/2026 (Android 1.9.134 · Roku 0.22.2 · servidor 1.5.1).

A lista histórica abaixo mantém a referência original. O estado atual de cada tarefa está no [Master Roadmap](MASTER_ROADMAP.md). A distribuição pública Android está na [Stable 1.9.144](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.144).

## Cinema · 14/12/2026

Consultar os IDs HF-10-02 a HF-10-12, HF-11-15 e HF-12-02/03/05 no [Master Roadmap](MASTER_ROADMAP.md). Próxima validação em aparelho com várias filas, texto ampliado, interrupção da abertura e retorno ao mesmo cartaz após guardar progresso.

A reposição de foco em catálogos homónimos Roku está coberta por regressões BrightScript (HF-12-03). O percurso real com comando mantém-se pendente.

Na Home Roku, o movimento do destaque acompanha a mudança de título, não as atualizações passivas. Confirmar em aparelho com movimento normal e reduzido (HF-10-09).

O sideload Roku 0.22.9 inclui o lote Pesquisa → Resultados → Detalhes → Voltar (HF-04-03b, HF-11-05a/b e HF-12-03a). O teste físico e a integração de fontes IPTV/Xtream na pesquisa mantêm-se separados.

No Android, HF-04-02a/b evita perder filmes ou séries só porque o endpoint global está vazio; o ensaio com duas contas e dispositivos reais mantém-se pendente.

O próximo APK de teste acrescenta ao lote Xtream a seleção de episódio, a reposição do cartaz e um cenário de emulador com duas contas (HF-04-09a e HF-12-03b). Não encerrar os IDs principais sem concluir o ensaio físico e as variantes de fornecedor.

O sideload Roku 0.22.10 recupera catálogos Xtream por categoria (HF-04-02c), aceita episódios não agrupados e mantém a posição ao voltar (HF-12-03c). Falta ensaio físico com comando e contas autorizadas.

O lote de catálogo por fonte aplica uma escolha comum de filmes e séries a cada perfil e separa a origem das legendas (HF-04-01a, HF-06-02a). Validar alternância de fonte e remoção de conta antes de promover.

O lote 0.22.12 resolve as regressões identificadas pelo lote de fonte única: prioridade de legendas, categorias mistas Roku e identidade da conta (HF-06-02b, HF-04-01b, HF-05-14a). Manter em aberto o ensaio com uma lista real e comando.

HF-04-01c invalida resultados de contas trocadas ou removidas. O emulador novo retém uma consulta real da fixture até depois de remover a conta; Roku físico ainda precisa de reproduzir a troca e confirmar foco e ausência de resultados antigos.

## Reprodução
- [ ] **Descarregar conteúdos para ver sem Internet** (filmes e episódios): botão «Descarregar» na página do título e na
      lista de fontes; ecrã «Transferências» com progresso, pausa e apagar; reprodução do ficheiro guardado com as
      legendas; só por Wi-Fi (opção); limite de espaço; continua em segundo plano.
- [ ] Preparar a fonte ao abrir a página do título, para o «Ver» arrancar mais depressa.
- [ ] Saltar introdução e créditos aprendido pelo uso, quando o add-on não dá os tempos.
- [ ] «Continuar na TV»: passar para a Roku o ponto exato e a mesma fonte.
- [ ] Roku: usar o link final do debrid e escolher legendas pelo nome do ficheiro.
- [ ] Roku: áudio e legendas guardados por título.

## TV ao vivo
- [ ] Roku: filtros por tipo de conteúdo e por país, e versões do mesmo canal juntas (depois de confirmar que a lista
      Xtream abre na TV com a 0.22.2).
- [ ] Guia de programação em grelha a partir da conta Xtream, sem o ficheiro de guia completo.
- [ ] Catch-up (programas já emitidos) nas contas que o suportam.
- [ ] Preferência de qualidade por canal (hoje é escolhida pela velocidade medida da Internet).

## Design
- [ ] Início: destaque com sinopse e géneros em português.
- [ ] Página do título: elenco com fotografias, temporadas em separadores, classificação etária.
- [ ] Transição animada da capa para a página do título.
- [ ] Tablet e telemóvel deitado: layouts próprios em vez do layout de TV.
- [ ] Emojis que restam nos menus do leitor e nas listas de opções.

## Funcionalidades
- [ ] Perfis com limite de idade e PIN por perfil.
- [ ] Avisos de episódios novos das séries seguidas.
- [ ] Cópia de segurança automática na nuvem.
- [ ] Lista «Ver mais tarde» separada da Biblioteca.
- [ ] Pesquisa por voz na Android TV e por ator ou realizador.

## Código
- [ ] Partir o leitor (quase 2000 linhas) em partes testáveis.
- [ ] Listas que só redesenham o que mudou em todos os ecrãs.
- [ ] Testes automáticos de interface.

## Feito recentemente
- [x] TV ao vivo por tipo de conteúdo e por país, mosaico, nomes limpos, versões do mesmo canal juntas com reserva.
- [x] Definições redesenhadas, barra de navegação única, e-mails mascarados.
- [x] Áudio e legendas por título (Android).
- [x] Roku 0.22.2: contas Xtream pela conta, categoria a categoria se a lista inteira falhar.

## Continuidade de engenharia

O [Master Roadmap](MASTER_ROADMAP.md) acompanha os IDs HF e os estados de trabalho.
As verificações por plataforma e os artefactos estão no [registo de validação](docs/VALIDATION.md).

A separação dos canais e os resultados de cada frente estão registados nos [critérios de validação do lote](docs/VALIDATION.md#versionamento-e-integração-do-lote-seguinte). As funções de produção continuam sujeitas a ensaios com o certificado original e em aparelhos.

O novo lote integrou a validação de publicação e migração, a recuperação dos leitores, os estados de disponibilidade do catálogo e a primeira direção visual. As evidências e os bloqueios constam do [registo de validação](docs/VALIDATION.md).


Lote de integridade de sincronização (HF-08-04/05): escrita LAN v2, isolamento do perfil principal e proteção contra respostas antigas, com regressões adicionadas. Validação CI e hardware pendentes; detalhes no Master Roadmap e Handover.


O lote de sondagem de fontes (HF-02-03/04/07/08/19/22 e HF-05-10) acrescenta cancelamento, limites de rede, classificação HLS e recuperação de resultados inconclusivos em Android/Roku. Validação em CI e dispositivos necessária.


Guia de TV ao vivo (HF-03-09/10/11/12): normalização do guia curto, fila/cache Android limitados, atualização do OSD e tratamento de lacunas e sobreposições Roku. Validação deste lote e ensaios reais pendentes.


Cinema: Detalhes, Pesquisa, Biblioteca e Definições (HF-11-03/05/06/08/13/14, HF-12-02/05). Código e regressões ampliados; aceitação visual e hardware ainda abertos.


Cinema: lote de estabilização visual com Home responsiva, EPG, navegação compacta e guia de ligação Roku. Prioridade de aceitação: confirmar regressões mobile em retrato/paisagem, foco e reprodução de arquivo. Testes locais de lógica passaram; integração e hardware abertos.


Cinema: portal local Roku e estabilidade do carrossel Android; verificar fixtures Web, emuladores e hardware antes de fechar tarefas.


Cinema: estabilizar interação e legibilidade da Home mobile; seleção manual por padrão, rotação opcional, atualizações de filas por diff, CI independente por commit. Gate: smoke mobile completo, capturas e hardware. Nenhuma publicação.


Cinema: corrigir âncora inicial da Home sem remover DiffUtil; validar o smoke mobile antes de encerrar a regressão. Recursos de marca em revisões independentes.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


Cinema: seis PNG Android/TV harmonizados; fechar a migração Roku e o gerador antes da aceitação da marca.


Cinema: completar a migração dos PNG gerados para Android/TV/Roku; manter a regeneração verificável e prosseguir para motion e ensaios de launcher e foco em hardware. CI independente de marca em cada revisão.


Cinema: 30/30 recursos gerados correspondem ao Git; logotipo, ícones e abertura passam a implementado-não-validado, com hardware em aberto. Movimento reduzido local Android e transições Roku; corrigido erro YAML do job de marca. Continuar QA visual, acessibilidade e temas, sem marcar release.

- **HF-04-01d / HF-11-13 / HF-12-03:** validar a indicação da fonte em Início e
  Pesquisa, recuperação após remoção e entrada no catálogo direto Roku sem
  selecionar o serviço errado. Fechar a validação visual apenas com capturas e
  ensaio de comando; não promover a versão pública.

- **HF-11-05c / HF-12-03d:** contagens de Pesquisa e reposição após recriação Android;
  pesquisa por tipo no catálogo direto Roku. Validar regressões de navegação,
  perfil, consulta sem resultados e troca de conta com resposta em curso.

- **HF-04-02d**: repetir na Roku física a lista com resposta incompleta.
  Confirmar categorias tardias, leitura alternativa da mesma fonte, cache recente
  e indicação explícita de recusa ou limitação do fornecedor.

- **HF-12-02a**: ensaio da Home Cinema em Roku real com menu recolhido, expandido,
  D-pad e vários tipos de arte. Próxima superfície visual: TV ao vivo e guia
  integrados com janela do canal.

- **HF-04-02e / HF-11-05 / HF-12-03:** ensaiar Catálogo Cinema na Roku, de
  cartaz a ficha, episódio e regresso; validar fonte alterada e títulos sem arte.
  Depois avançar o guia da TV ao vivo sem alterar a experiência do catálogo.

- **HF-11-04a / HF-12-02b**: testar atalhos principais, separação VOD/Direto e
  painel do guia com a conta real. Depois integrar guia sobre vídeo, zapping e
  retorno ao mesmo canal sem regressão na reprodução ou no EPG.

- **HF-12-05a:** ensaiar a ligação direta Início → ficha/leitor em um catálogo
  grande no Roku; localizar regressões de foco, episódio, ví­deo e conta selecionada.

- **HF-10-09b**: medir transições da Home Cinema em Roku físico, com rede lenta,
  D-pad rápido e movimento reduzido, antes de promover.
