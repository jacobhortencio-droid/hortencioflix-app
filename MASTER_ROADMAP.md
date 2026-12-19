# Hortêncioflix — Master Roadmap de Engenharia e Produto

**Baseline documental:** 11/12/2026. **Repositório:** `jacobhortencio-droid/hortencioflix-app`. **Branch de continuidade:** `security/phase-01-worker-hardening`.

Este documento é um backlog consolidado, não um inventário certificado de funcionalidades ausentes. Antes de desenvolver cada tarefa, confrontar com o código e o ROADMAP.md existente. Não substituir o roadmap original automaticamente. A auditoria Gemini original encontra-se em `docs/research/`; as suas afirmações sobre versões, APIs e limites exigem confirmação oficial atual.


**Atualização de 12/12/2026** · A branch de continuidade atual é `security/hortencioflix-recovery`. O [registo de validação](docs/VALIDATION.md) liga os resultados aos IDs e explicita as verificações em falta. Foram fechadas 10 tarefas e há 73 em estado parcial. Os restantes IDs mantêm a evidência ou a pendência indicada no respetivo estado.

## Execução

P0 crítico; P1 essencial; P2 avançado; P3 experimental. Prioridade da fase é default, mas segurança, perda de dados e reprodução bloqueada são sempre P0. Fases são áreas de trabalho, não uma sequência rígida: 04 e 05 podem avançar em paralelo e QA é transversal. A fase 08 fornece a base de isolamento de perfis necessária a 07. Não bloquear design e prototipagem por toda a segurança do backend; não distribuir antes dos gates relevantes.

Estados: `A-VALIDAR` (inventariar antes de implementar), `PARCIAL`, `IMPLEMENTADO-NÃO-VALIDADO`, `TESTADO-SERVIDOR` (Node/mock apenas), `BLOQUEADO`, `CONCLUÍDO` (DoD e evidência), `N/A` (justificação). Nenhum checkbox equivale a aprovação de release. Cada tarefa tem ID estável; subdividir em sufixos se necessário e registar dependências concretas, responsável, evidência e critérios específicos no PR.

## Definition of Done

Código integrado sem duplicar funcionalidades; testes positivos e negativos; validação de segurança, lifecycle, acessibilidade e desempenho conforme aplicável; documentação, diff, versão e evidências; compatibilidade de dados; nenhuma funcionalidade simulada; limitações de hardware explícitas. Testes estáticos, mocks, emuladores e hardware real são categorias separadas. Sem merge/deploy ou alteração de assinatura por mera passagem de testes unitários.


## Fase 00 — Recuperação e auditoria

Prioridade base: **P0**. Dependências de fase: —.

**Gate de aceitação:** Inventário verificável por commit e plataforma; nenhum estado presumido.

- [x] **HF-00-01** · `CONCLUÍDO` · Confirmar repositório, branch, HEAD e diff com main.
- [ ] **HF-00-02** · `PARCIAL` · Recuperar operação interrompida de externalização Roku.
- [ ] **HF-00-03** · `PARCIAL` · Inventariar ecrãs, serviços, APIs, modelos, dependências e licenças.
- [ ] **HF-00-04** · `PARCIAL` · Cruzar ROADMAP.md original com matriz de funcionalidades.
- [ ] **HF-00-05** · `A-VALIDAR` · Detetar código morto, duplicado, simulado e regressões.
- [ ] **HF-00-06** · `A-VALIDAR` · Reproduzir bugs reportados com fixtures autorizadas.
- [ ] **HF-00-07** · `A-VALIDAR` · Medir baseline de arranque, memória, rede, reprodução e navegação.
- [ ] **HF-00-08** · `PARCIAL` · Registar decisões arquiteturais e evidências.
- [x] **HF-00-09** · `CONCLUÍDO` · Consolidar relatórios de investigação e referências.

## Fase 01 — Segurança e infraestrutura

Prioridade base: **P0**. Dependências de fase: 00.

**Gate de aceitação:** Testes de abuso, falhas e migração passam; sem perda de dados nem exposição de segredos.

- [ ] **HF-01-01** · `TESTADO-SERVIDOR` · Respostas HTTP genéricas e no-store.
- [ ] **HF-01-02** · `PARCIAL` · Validação de URLs e redirecionamentos SSRF.
- [ ] **HF-01-03** · `PARCIAL` · Limites de bytes e concorrência por pedido.
- [ ] **HF-01-04** · `PARCIAL` · Isolamento de chaves de cache por configuração.
- [ ] **HF-01-05** · `TESTADO-SERVIDOR` · Falhas KV fail-closed e validação de métodos.
- [ ] **HF-01-06** · `TESTADO-SERVIDOR` · Endpoint Bearer e compatibilidade legada.
- [ ] **HF-01-07** · `PARCIAL` · Migração Bearer Android e Roku.
- [ ] **HF-01-08** · `PARCIAL` · Validar redirecionamentos Roku e CORS Authorization.
- [ ] **HF-01-09** · `A-VALIDAR` · Proteção DNS rebinding com política de saída verificável.
- [ ] **HF-01-10** · `PARCIAL` · Rate limiting e orçamentos globais por origem e utilizador.
- [ ] **HF-01-11** · `A-VALIDAR` · Remover credenciais TorBox dos URLs públicos e logs.
- [ ] **HF-01-12** · `A-VALIDAR` · Autorização independente por dispositivo.
- [ ] **HF-01-13** · `A-VALIDAR` · Revogação e rotação de tokens.
- [ ] **HF-01-14** · `A-VALIDAR` · Emparelhamento seguro e proteção contra brute force.
- [ ] **HF-01-15** · `PARCIAL` · Consistência de escritas concorrentes e idempotência.
- [ ] **HF-01-16** · `A-VALIDAR` · Cifragem de segredos e proteção de backups.
- [ ] **HF-01-17** · `A-VALIDAR` · Auditoria OWASP, dependências, exportação e eliminação de dados.
- [ ] **HF-01-18** · `A-VALIDAR` · Desativar endpoint legado após migração comprovada.
- [ ] **HF-01-19** · `PARCIAL` · Validar CI Curador e limites reais do plano Cloudflare.
- [x] **HF-01-20** · `CONCLUÍDO` · Desbloquear SDK Android e CI independente.
- [ ] **HF-01-21** · `PARCIAL` · Externalizar scripts Roku afetados e validar callbacks.
- [ ] **HF-01-22** · `PARCIAL` · Fixar ferramentas CI e dependências, sem ignorar erros.

## Fase 02 — Smart Playback Engine

Prioridade base: **P1**. Dependências de fase: 00,01.

**Gate de aceitação:** Fixtures de reprodução e falhas demonstram seleção correta, recuperação limitada e preservação da posição.

- [ ] **HF-02-01** · `PARCIAL` · Refatorar PlayerActivity e PlayerScreen em módulos testáveis.
- [ ] **HF-02-02** · `A-VALIDAR` · Inventariar seleção, race, prefetch, retry, skip e failover existentes.
- [ ] **HF-02-03** · `PARCIAL` · Normalizar candidatos e identificar edição exata do conteúdo.
- [ ] **HF-02-04** · `PARCIAL` · Ranking por codec, contentor, áudio, idioma, HDR, rede, latência e fiabilidade.
- [ ] **HF-02-05** · `A-VALIDAR` · Perfis de capacidade por modelo e versão OS.
- [ ] **HF-02-06** · `A-VALIDAR` · Seleção de resolução e qualidade manual persistente.
- [ ] **HF-02-07** · `PARCIAL` · Fallback entre fontes equivalentes com posição preservada.
- [ ] **HF-02-08** · `PARCIAL` · Reconexão e retry com backoff e cancelamento.
- [ ] **HF-02-09** · `A-VALIDAR` · Prebuffer adaptativo com orçamento de rede e memória.
- [ ] **HF-02-10** · `A-VALIDAR` · Preparar fonte na página de detalhes sem reprodução prematura.
- [ ] **HF-02-11** · `A-VALIDAR` · Pré-carregar próximo episódio.
- [ ] **HF-02-12** · `A-VALIDAR` · Autoplay e reprodução contínua configuráveis.
- [ ] **HF-02-13** · `A-VALIDAR` · Saltar introdução e créditos; aprendizagem local opcional.
- [ ] **HF-02-14** · `A-VALIDAR` · Velocidade e proporção de imagem.
- [ ] **HF-02-15** · `A-VALIDAR` · HDR e frequência de atualização onde suportados.
- [ ] **HF-02-16** · `A-VALIDAR` · PiP Android e Cast quando disponíveis.
- [ ] **HF-02-17** · `A-VALIDAR` · Gestos, bloqueio de controlos e OSD.
- [ ] **HF-02-18** · `A-VALIDAR` · Sincronização áudio/legendas.
- [ ] **HF-02-19** · `PARCIAL` · Modo poupança de dados e rede instável.
- [ ] **HF-02-20** · `A-VALIDAR` · Histórico de fiabilidade e classificação de erros.
- [ ] **HF-02-21** · `A-VALIDAR` · Renovação de links expirados.
- [ ] **HF-02-22** · `PARCIAL` · Reduzir tempo até ao primeiro fotograma.
- [ ] **HF-02-23** · `A-VALIDAR` · Trick play e miniaturas quando fornecidas.
- [ ] **HF-02-24** · `A-VALIDAR` · MediaSession e controlos do sistema Android.
- [ ] **HF-02-25** · `A-VALIDAR` · Garantir libertação do player, áudio focus e lifecycle.
- [ ] **HF-02-26** · `A-VALIDAR` · DRM apenas com licença e suporte comprovados.

## Fase 03 — Live TV Pro

Prioridade base: **P1**. Dependências de fase: 00,01,02.

**Gate de aceitação:** Listas autorizadas carregam; canais, EPG e catch-up corretos com filtros persistentes e sem sessões órfãs.

- [ ] **HF-03-01** · `PARCIAL` · Importar M3U/M3U8 e Xtream.
- [ ] **HF-03-02** · `PARCIAL` · Múltiplas listas e atualização incremental.
- [ ] **HF-03-03** · `A-VALIDAR` · Normalizar nomes e deduplicar canais.
- [ ] **HF-03-04** · `A-VALIDAR` · Agrupar versões equivalentes e fallback.
- [ ] **HF-03-05** · `A-VALIDAR` · Filtros país, categoria, idioma, resolução e tipo.
- [ ] **HF-03-06** · `A-VALIDAR` · Pesquisa instantânea, favoritos e histórico.
- [ ] **HF-03-07** · `PARCIAL` · Último canal e retoma.
- [ ] **HF-03-08** · `PARCIAL` · Zapping e mudança dentro do leitor.
- [ ] **HF-03-09** · `PARCIAL` · EPG em grelha e XMLTV.
- [ ] **HF-03-10** · `PARCIAL` · EPG Xtream short e simple_data_table.
- [ ] **HF-03-11** · `PARCIAL` · Normalizar Base64, timezone, DST e lacunas.
- [ ] **HF-03-12** · `PARCIAL` · Programa atual e seguinte.
- [ ] **HF-03-13** · `A-VALIDAR` · Catch-up por capacidade real do fornecedor.
- [ ] **HF-03-14** · `A-VALIDAR` · Lembretes de programação.
- [ ] **HF-03-15** · `A-VALIDAR` · Preferência de qualidade por canal.
- [ ] **HF-03-16** · `A-VALIDAR` · Mini-player.
- [ ] **HF-03-17** · `A-VALIDAR` · Multiview condicionado a hardware e sessões permitidas.
- [ ] **HF-03-18** · `A-VALIDAR` · Gravação apenas autorizada.
- [ ] **HF-03-19** · `PARCIAL` · Ordenação e filtros persistentes.
- [ ] **HF-03-20** · `A-VALIDAR` · Canais indisponíveis e diagnóstico.
- [ ] **HF-03-21** · `A-VALIDAR` · Modos desporto e notícias.
- [ ] **HF-03-22** · `A-VALIDAR` · TimeGrid Roku com janelas paginadas.

## Fase 04 — Catálogo e metadados

Prioridade base: **P1**. Dependências de fase: 00,01,05.

**Gate de aceitação:** Home e detalhe refletem fontes reais; títulos sem disponibilidade não são apresentados como reproduzíveis.

- [ ] **HF-04-01** · `A-VALIDAR` · Unificar catálogos configurados IPTV, Xtream, Stremio e Debrid quando suportado.
- [ ] **HF-04-02** · `PARCIAL` · Importar filmes e séries Xtream existentes.
- [ ] **HF-04-03** · `PARCIAL` · Eliminar catálogo padrão enganador; distinguir descoberta de disponibilidade.
  - **HF-04-03a** · P1 · `CONCLUÍDO` · Corrigir o destaque mobile de catálogos exclusivamente de metadados. A captura do APK de `e1388b3` mostrava «Ver» antes de verificar fontes. A ação passou a abrir os detalhes em `06fdd07`. Depende da distinção entre metadados e fontes de reprodução em HF-04-01. O emulador confirmou catálogo de metadados, erro de fornecedor e reprodução de um ficheiro H.264. [Evidência](docs/VALIDATION.md)
- [ ] **HF-04-04** · `A-VALIDAR` · Deduplicar IDs e metadados sem fundir edições incompatíveis.
- [ ] **HF-04-05** · `A-VALIDAR` · Enriquecer metadados por APIs licenciadas.
- [ ] **HF-04-06** · `A-VALIDAR` · Sinopses e géneros em português.
- [ ] **HF-04-07** · `A-VALIDAR` · Elenco com fotografias e filmografia.
- [ ] **HF-04-08** · `A-VALIDAR` · Pesquisa por ator, realizador, género, ano, idioma e classificação.
- [ ] **HF-04-09** · `A-VALIDAR` · Temporadas em separadores e episódios.
- [ ] **HF-04-10** · `A-VALIDAR` · Trailers autorizados.
- [ ] **HF-04-11** · `A-VALIDAR` · Coleções e franquias.
- [ ] **HF-04-12** · `A-VALIDAR` · Semelhantes, recentes e calendário.
- [ ] **HF-04-13** · `PARCIAL` · Indicadores de disponibilidade.
- [ ] **HF-04-14** · `A-VALIDAR` · Cache e paginação incremental.
- [ ] **HF-04-15** · `A-VALIDAR` · Classificação etária e atribuições de metadados.

## Fase 05 — Source Engine e integrações

Prioridade base: **P1**. Dependências de fase: 00,01.

**Gate de aceitação:** Contratos testados com mocks e contas autorizadas; falhas de fornecedor não bloqueiam a aplicação.

- [ ] **HF-05-01** · `A-VALIDAR` · Adaptadores de fornecedores com contrato comum.
- [ ] **HF-05-02** · `A-VALIDAR` · Gestão de add-ons Stremio compatíveis e importação.
- [ ] **HF-05-03** · `A-VALIDAR` · Corrigir sincronização Stremio e diagnosticar falhas.
- [ ] **HF-05-04** · `A-VALIDAR` · TorBox: checkcached em lote e gestão de quota.
- [ ] **HF-05-05** · `A-VALIDAR` · TorBox: add_only_if_cached e erros de plano quando suportado.
- [ ] **HF-05-06** · `A-VALIDAR` · TorBox: resolver e renovar links finais sem expor token.
- [ ] **HF-05-07** · `A-VALIDAR` · Tratar ACTIVE_LIMIT, DOWNLOAD_TOO_LARGE, 429 e cache de mylist.
- [ ] **HF-05-08** · `A-VALIDAR` · Outros Debrid apenas via APIs autorizadas.
- [ ] **HF-05-09** · `A-VALIDAR` · Verificar fontes sem sondagens excessivas.
- [ ] **HF-05-10** · `PARCIAL` · Limites, cache, timeout e circuit breaker.
- [ ] **HF-05-11** · `A-VALIDAR` · Retry com jitter e backoff.
- [ ] **HF-05-12** · `A-VALIDAR` · Prioridades, ativação, desativação e teste de ligação.
- [ ] **HF-05-13** · `A-VALIDAR` · Relatório de estado de fornecedores.
- [ ] **HF-05-14** · `A-VALIDAR` · Credenciais por fornecedor e isolamento de contas.
- [ ] **HF-05-15** · `PARCIAL` · Stremio behaviorHints filename e bytes.
- [ ] **HF-05-16** · `A-VALIDAR` · Validar manifest, stream, meta, catalog, subtitles e negociação de capacidades.
- [ ] **HF-05-17** · `A-VALIDAR` · Configurações customizadas de add-ons sem regressão por URLs parametrizados.

## Fase 06 — Smart Subtitles e áudio

Prioridade base: **P1**. Dependências de fase: 02,05.

**Gate de aceitação:** Faixas e legendas correspondem à versão, respeitam preferências e recuperam de incompatibilidades.

- [ ] **HF-06-01** · `A-VALIDAR` · Pesquisa automática por ID, nome e versão.
- [ ] **HF-06-02** · `A-VALIDAR` · Legendas incorporadas e externas.
- [ ] **HF-06-03** · `A-VALIDAR` · SRT, WebVTT e formatos adicionais por plataforma.
- [ ] **HF-06-04** · `A-VALIDAR` · Normalizar encoding, idioma e variante.
- [ ] **HF-06-05** · `A-VALIDAR` · Atraso, tamanho, cor, fundo e posição.
- [ ] **HF-06-06** · `A-VALIDAR` · Preferências áudio/legendas por título em Roku e Android.
- [ ] **HF-06-07** · `A-VALIDAR` · Seleção automática de faixas e dobragem.
- [ ] **HF-06-08** · `A-VALIDAR` · AAC estéreo de recurso quando disponível.
- [ ] **HF-06-09** · `A-VALIDAR` · Detetar ausência de áudio compatível sem prometer transcodificação.
- [ ] **HF-06-10** · `A-VALIDAR` · Normalização de volume e modo noturno condicionais.
- [ ] **HF-06-11** · `A-VALIDAR` · Legendas acessíveis e preferência do sistema Roku.
- [ ] **HF-06-12** · `A-VALIDAR` · Avaliar tradução automática opcional com privacidade e custos.

## Fase 07 — Biblioteca pessoal

Prioridade base: **P1**. Dependências de fase: 04,08.

**Gate de aceitação:** Operações de biblioteca persistem e sincronizam sem duplicação, respeitando perfil e exclusões.

- [ ] **HF-07-01** · `A-VALIDAR` · Favoritos.
- [ ] **HF-07-02** · `A-VALIDAR` · Ver mais tarde separado da Biblioteca.
- [ ] **HF-07-03** · `A-VALIDAR` · Continuar a ver.
- [ ] **HF-07-04** · `A-VALIDAR` · Histórico completo e limpeza seletiva.
- [ ] **HF-07-05** · `A-VALIDAR` · Marcação de filmes, episódios e temporadas vistos.
- [ ] **HF-07-06** · `A-VALIDAR` · Coleções e listas personalizadas.
- [ ] **HF-07-07** · `A-VALIDAR` · Estatísticas locais.
- [ ] **HF-07-08** · `A-VALIDAR` · Ocultar títulos e impedir ressurreição de removidos.
- [ ] **HF-07-09** · `A-VALIDAR` · Importação, exportação, backup e restauro.

## Fase 08 — Perfis e sincronização

Prioridade base: **P2**. Dependências de fase: 01.

**Gate de aceitação:** Dois dispositivos e perfis distintos preservam dados durante conflitos, revogação e falha de rede.

- [ ] **HF-08-01** · `A-VALIDAR` · Múltiplos perfis e avatares.
- [ ] **HF-08-02** · `A-VALIDAR` · Perfis infantis, PIN e restrições etárias.
- [ ] **HF-08-03** · `A-VALIDAR` · Preferências, histórico e favoritos separados.
- [ ] **HF-08-04** · `PARCIAL` · Sincronização incremental Android/Roku.
- [ ] **HF-08-05** · `PARCIAL` · Conflitos, tombstones, relógios e idempotência.
- [ ] **HF-08-06** · `A-VALIDAR` · Recuperação offline e fila de operações.
- [ ] **HF-08-07** · `A-VALIDAR` · Gestão e revogação de dispositivos.
- [ ] **HF-08-08** · `A-VALIDAR` · Continuidade de reprodução com fonte e posição.
- [ ] **HF-08-09** · `A-VALIDAR` · Backup automático cifrado e restauro.
- [ ] **HF-08-10** · `A-VALIDAR` · Separar identidade de perfil e credencial de dispositivo.
- [ ] **HF-08-11** · `A-VALIDAR` · Migração KV para D1 ou Durable Objects se testes de consistência justificarem.
- [ ] **HF-08-12** · `A-VALIDAR` · Política de retenção e eliminação.

## Fase 09 — Reprodução offline

Prioridade base: **P2**. Dependências de fase: 02,05,06.

**Gate de aceitação:** Android reproduz downloads autorizados em modo avião, com legendas e integridade verificadas.

- [ ] **HF-09-01** · `A-VALIDAR` · Download de filmes e episódios autorizados.
- [ ] **HF-09-02** · `A-VALIDAR` · Fila, progresso, pausa e retoma.
- [ ] **HF-09-03** · `A-VALIDAR` · Serviço em segundo plano e notificações.
- [ ] **HF-09-04** · `A-VALIDAR` · Seleção de qualidade e Wi-Fi only.
- [ ] **HF-09-05** · `A-VALIDAR` · Limites e gestão de armazenamento.
- [ ] **HF-09-06** · `A-VALIDAR` · Legendas offline e seleção de áudio.
- [ ] **HF-09-07** · `A-VALIDAR` · Leitor local e catálogo de transferências.
- [ ] **HF-09-08** · `A-VALIDAR` · Eliminação manual e automática configurável.
- [ ] **HF-09-09** · `A-VALIDAR` · Recuperar interrupções e verificar integridade.
- [ ] **HF-09-10** · `A-VALIDAR` · Respeitar expiração, licenças e DRM; não contornar restrições.
- [ ] **HF-09-11** · `A-VALIDAR` · Avaliar Media3 DownloadService e cache; Roku não presumida compatível.

## Fase 10 — Identidade visual

Prioridade base: **P1**. Dependências de fase: 00.

**Gate de aceitação:** Sistema de marca original, aprovado por revisão visual, com assets funcionais e acessíveis nas três plataformas.

- [ ] **HF-10-01** · `A-VALIDAR` · Estratégia de marca e naming.
- [ ] **HF-10-02** · `PARCIAL` · Logotipo original e variantes.
- [ ] **HF-10-03** · `PARCIAL` · Ícone adaptativo Android e ícone Roku.
- [ ] **HF-10-04** · `PARCIAL` · Animação de logotipo e splash.
- [ ] **HF-10-05** · `PARCIAL` · Paleta, tipografia e iconografia.
- [ ] **HF-10-06** · `PARCIAL` · Design tokens e componentes reutilizáveis.
- [ ] **HF-10-07** · `PARCIAL` · Temas premium e contrastes.
- [ ] **HF-10-08** · `PARCIAL` · Identidade sonora opcional licenciada.
- [ ] **HF-10-09** · `PARCIAL` · Motion guidelines e reduced motion.
- [ ] **HF-10-10** · `PARCIAL` · Assets 4K/TV, banner e tamanhos exigidos pela plataforma.
- [ ] **HF-10-11** · `PARCIAL` · Documentar design system e licenças dos assets.
- [ ] **HF-10-12** · `A-VALIDAR` · Auditar referências visuais fornecidas sem copiar indiscriminadamente.

## Fase 11 — UI/UX Android mobile e tablet

Prioridade base: **P1**. Dependências de fase: 04,10.

**Gate de aceitação:** Fluxos principais testados em ecrãs pequenos, grandes, landscape e acessibilidade, sem sobreposição do sistema.

- [ ] **HF-11-01** · `PARCIAL` · Home cinematográfica com fontes reais e destaque em português.
- [ ] **HF-11-02** · `A-VALIDAR` · Carrosséis inteligentes e transição cartaz-detalhe.
- [ ] **HF-11-03** · `A-VALIDAR` · Detalhes filmes, séries e temporadas.
- [ ] **HF-11-04** · `PARCIAL` · Redesign TV ao vivo e leitor.
- [ ] **HF-11-05** · `A-VALIDAR` · Pesquisa, biblioteca e transferências.
- [ ] **HF-11-06** · `A-VALIDAR` · Definições e gestão de fontes.
- [ ] **HF-11-07** · `A-VALIDAR` · Onboarding e emparelhamento.
- [ ] **HF-11-08** · `PARCIAL` · Estados vazios, loading, skeleton e erros recuperáveis.
- [ ] **HF-11-09** · `A-VALIDAR` · Microinterações, feedback háptico e animações.
- [ ] **HF-11-10** · `A-VALIDAR` · Profundidade e efeitos 3D seletivos.
- [ ] **HF-11-11** · `A-VALIDAR` · Layouts tablet e landscape próprios.
- [ ] **HF-11-12** · `PARCIAL` · Edge-to-edge e insets corretos.
- [ ] **HF-11-13** · `PARCIAL` · Navegação acessível, TalkBack e fontes grandes.
- [ ] **HF-11-14** · `PARCIAL` · Reduced motion e desempenho em equipamentos modestos.
- [ ] **HF-11-15** · `A-VALIDAR` · Listas com diff incremental e estado restaurável.

## Fase 12 — Android TV e Roku Next Generation

Prioridade base: **P1**. Dependências de fase: 02,04,10.

**Gate de aceitação:** D-pad percorre todos os fluxos, foco recupera corretamente e não há cortes nem regressões no hardware-alvo.

- [ ] **HF-12-01** · `PARCIAL` · Layout próprio de TV, overscan e 4K assets.
- [ ] **HF-12-02** · `PARCIAL` · D-pad completo, foco e animações de foco.
- [ ] **HF-12-03** · `PARCIAL` · Memorizar posição e filtros ao regressar.
- [ ] **HF-12-04** · `PARCIAL` · Carrosséis e menu lateral.
- [ ] **HF-12-05** · `A-VALIDAR` · Detalhe, temporadas e leitor para comando.
- [ ] **HF-12-06** · `PARCIAL` · Zapping e OSD.
- [ ] **HF-12-07** · `A-VALIDAR` · Pesquisa por voz e deep links quando suportados.
- [ ] **HF-12-08** · `A-VALIDAR` · Android TV Watch Next/Engage quando elegível.
- [ ] **HF-12-09** · `A-VALIDAR` · Roku roInput persistente e Direct to Play quando suportado.
- [ ] **HF-12-10** · `A-VALIDAR` · Modo ambiente e burn-in.
- [ ] **HF-12-11** · `A-VALIDAR` · Texturas, memória, SceneGraph e rendezvous.
- [ ] **HF-12-12** · `A-VALIDAR` · Compatibilidade de sticks e modelos antigos.
- [ ] **HF-12-13** · `PARCIAL` · Externalizar scripts XML afetados.
- [x] **HF-12-14** · `CONCLUÍDO` · Validação BrighterScript sem supressões genéricas.
- [ ] **HF-12-15** · `A-VALIDAR` · Trick play, TimeGrid e legendas do sistema.
- [ ] **HF-12-16** · `A-VALIDAR` · Baseline Profiles Android quando vantajoso.
- [ ] **HF-12-17** · `A-VALIDAR` · Avaliar Compose for TV incremental, não reescrita obrigatória.
- [ ] **HF-12-18** · `PARCIAL` · Requisitos de loja, AAB, ABIs e alinhamento nativo se aplicáveis.
- [ ] **HF-12-19** · `PARCIAL` · Roku manifest, splash HD/FHD e certificação quando aplicável.

## Fase 13 — Discovery Engine

Prioridade base: **P3**. Dependências de fase: 04,07,08.

**Gate de aceitação:** Sugestões úteis e explicáveis; respeitam perfis, disponibilidade, privacidade e orçamento.

- [ ] **HF-13-01** · `A-VALIDAR` · Recomendações por histórico e género.
- [ ] **HF-13-02** · `A-VALIDAR` · Descoberta por ator e realizador.
- [ ] **HF-13-03** · `A-VALIDAR` · Filtros por duração, humor e contexto.
- [ ] **HF-13-04** · `A-VALIDAR` · Recomendações familiares.
- [ ] **HF-13-05** · `A-VALIDAR` · Coleções inteligentes.
- [ ] **HF-13-06** · `A-VALIDAR` · Excluir vistos e proteger spoilers.
- [ ] **HF-13-07** · `A-VALIDAR` · Sugestões explicáveis e controlos de privacidade.
- [ ] **HF-13-08** · `A-VALIDAR` · Pesquisa semântica e linguagem natural opcionais.
- [ ] **HF-13-09** · `A-VALIDAR` · Comparar algoritmo local com IA; medir custo e qualidade.

## Fase 14 — Companion e ecossistema

Prioridade base: **P2**. Dependências de fase: 01,02,08.

**Gate de aceitação:** Emparelhamento autenticado, comandos autorizados, confirmação de entrega e retoma coerente.

- [ ] **HF-14-01** · `A-VALIDAR` · Emparelhamento local seguro e QR se viável.
- [ ] **HF-14-02** · `A-VALIDAR` · Comando remoto complementar.
- [ ] **HF-14-03** · `A-VALIDAR` · Pesquisa e teclado no telemóvel.
- [ ] **HF-14-04** · `A-VALIDAR` · Enviar título e continuar na TV.
- [ ] **HF-14-05** · `A-VALIDAR` · Transferir posição e fonte quando equivalente.
- [ ] **HF-14-06** · `A-VALIDAR` · Gestão remota de listas e preferências com consentimento.
- [ ] **HF-14-07** · `A-VALIDAR` · Descoberta de dispositivos e validação ECP por firmware.
- [ ] **HF-14-08** · `A-VALIDAR` · Avaliar Engage REST Roku para Google TV com aprovação.
- [ ] **HF-14-09** · `A-VALIDAR` · Avaliar Watch Party com autenticação, sincronização e custo.
- [ ] **HF-14-10** · `A-VALIDAR` · Avaliar assistentes de voz sem assumir APIs disponíveis.

## Fase 15 — Notificações e automações

Prioridade base: **P2**. Dependências de fase: 04,07,08.

**Gate de aceitação:** Alertas relevantes, opt-in e deduplicados, respeitam preferências e horários.

- [ ] **HF-15-01** · `A-VALIDAR` · Novos episódios e filmes seguidos.
- [ ] **HF-15-02** · `A-VALIDAR` · Lembretes EPG.
- [ ] **HF-15-03** · `A-VALIDAR` · Downloads concluídos.
- [ ] **HF-15-04** · `A-VALIDAR` · Fontes indisponíveis.
- [ ] **HF-15-05** · `A-VALIDAR` · Atualizações disponíveis.
- [ ] **HF-15-06** · `A-VALIDAR` · Preferências, permissões e horários silenciosos.
- [ ] **HF-15-07** · `A-VALIDAR` · Deduplicação, limites e cancelamento.
- [ ] **HF-15-08** · `A-VALIDAR` · Testar WorkManager e comportamento offline.

## Fase 16 — Atualizações e distribuição

Prioridade base: **P0**. Dependências de fase: 01.

**Gate de aceitação:** Artefactos identificados por SHA, assinatura e versão; nenhuma atualização destrutiva ou publicação não validada.

- [x] **HF-16-01** · `CONCLUÍDO` · Auditar UpdateWorker e atualizador existente.
- [x] **HF-16-02** · `CONCLUÍDO` · Manifesto de versões autenticado e verificável.
- [ ] **HF-16-03** · `PARCIAL` · Atualização Android via canal permitido e confirmação do utilizador.
- [ ] **HF-16-04** · `A-VALIDAR` · Atualização Roku por mecanismo suportado; distinguir ZIP de sideload e loja.
- [x] **HF-16-05** · `CONCLUÍDO` · Verificação de checksum e certificado.
- [x] **HF-16-06** · `CONCLUÍDO` · Preservar applicationId e assinatura original.
- [x] **HF-16-07** · `CONCLUÍDO` · Histórico de alterações dentro da app.
- [ ] **HF-16-08** · `PARCIAL` · Notas de versão e canais teste/estável.
- [ ] **HF-16-09** · `PARCIAL` · Recuperação de falhas e rollback compatível.
- [ ] **HF-16-10** · `PARCIAL` · Build reproduzível e dependências fixadas.
- [x] **HF-16-11** · `CONCLUÍDO` · Gerar APK e ZIP com manifesto de evidências.
- [x] **HF-16-12** · `CONCLUÍDO` · Não expor token GitHub privado na aplicação.
- [ ] **HF-16-13** · `PARCIAL` · Validar versionCode monotónico em pipelines independentes.

## Fase 17 — Performance Engineering

Prioridade base: **P1**. Dependências de fase: 00,02,11,12.

**Gate de aceitação:** Comparação antes/depois com o mesmo fixture e hardware; sem regressão de UX, memória ou consumo.

- [ ] **HF-17-01** · `A-VALIDAR` · Medir e otimizar arranque.
- [ ] **HF-17-02** · `A-VALIDAR` · CPU, memória, rede e energia.
- [ ] **HF-17-03** · `A-VALIDAR` · Cache de imagens e pedidos redundantes.
- [ ] **HF-17-04** · `A-VALIDAR` · Lazy loading e virtualização.
- [ ] **HF-17-05** · `A-VALIDAR` · Prefetch limitado e cancelável.
- [ ] **HF-17-06** · `A-VALIDAR` · Remover trabalho pesado da thread UI.
- [ ] **HF-17-07** · `A-VALIDAR` · Memory leaks, lifecycle e libertação de recursos.
- [ ] **HF-17-08** · `A-VALIDAR` · Otimizar animações e texturas.
- [ ] **HF-17-09** · `A-VALIDAR` · Benchmarks Android e Roku.
- [ ] **HF-17-10** · `A-VALIDAR` · Roku chanperf, sgrendezvous e loaded_textures quando disponíveis.
- [ ] **HF-17-11** · `A-VALIDAR` · Testar baixa RAM, rede lenta e longas sessões.
- [ ] **HF-17-12** · `A-VALIDAR` · Definir budgets após baseline e registar percentis.

## Fase 18 — Observabilidade e operações

Prioridade base: **P1**. Dependências de fase: 01,02.

**Gate de aceitação:** Métricas correlacionáveis e anonimizadas, sem segredos e com retenção controlada.

- [ ] **HF-18-01** · `PARCIAL` · QoE: startup time, rebuffer ratio, bitrate, stalls e falhas.
- [ ] **HF-18-02** · `A-VALIDAR` · Taxa de recuperação e latência por fornecedor.
- [ ] **HF-18-03** · `PARCIAL` · Media3 analytics e eventos Roku Video suportados.
- [ ] **HF-18-04** · `A-VALIDAR` · Relatórios de crashes e logs estruturados.
- [ ] **HF-18-05** · `A-VALIDAR` · Diagnóstico dentro da app e exportação redigida.
- [ ] **HF-18-06** · `A-VALIDAR` · Dashboard operacional com custos e quotas.
- [ ] **HF-18-07** · `A-VALIDAR` · Feature flags com defaults seguros.
- [ ] **HF-18-08** · `A-VALIDAR` · Monitorização Curador e alarmes.
- [ ] **HF-18-09** · `A-VALIDAR` · Consentimento, minimização, retenção e eliminação.
- [ ] **HF-18-10** · `A-VALIDAR` · Ranking de fontes por QoE sem penalizar regiões com poucos dados.

## Fase 19 — QA e auditoria final

Prioridade base: **P0**. Dependências de fase: 00–18 conforme lote.

**Gate de aceitação:** Todos os critérios relevantes têm evidência, bloqueios explícitos e artefactos seguros.

- [ ] **HF-19-01** · `PARCIAL` · Testes unitários, integração e contratos.
- [ ] **HF-19-02** · `A-VALIDAR` · E2E e regressão de fluxos principais.
- [ ] **HF-19-03** · `A-VALIDAR` · Testes UI e acessibilidade.
- [ ] **HF-19-04** · `A-VALIDAR` · Rede instável, offline e recuperação.
- [ ] **HF-19-05** · `A-VALIDAR` · Concorrência e carga.
- [ ] **HF-19-06** · `PARCIAL` · Segurança e dependências.
- [ ] **HF-19-07** · `A-VALIDAR` · Licenças e direitos de conteúdos.
- [ ] **HF-19-08** · `A-VALIDAR` · Migração de dados, backup e restauro.
- [ ] **HF-19-09** · `A-VALIDAR` · Atualizações e assinatura.
- [ ] **HF-19-10** · `PARCIAL` · Emulador Android mobile e TV.
- [ ] **HF-19-11** · `A-VALIDAR` · Android real de várias capacidades.
- [ ] **HF-19-12** · `BLOQUEADO` · Roku real de diferentes modelos.
- [ ] **HF-19-13** · `PARCIAL` · Auditoria final de código e experiência visual.
- [ ] **HF-19-14** · `PARCIAL` · Validar critérios e entregar APK/ZIP.
- [ ] **HF-19-15** · `PARCIAL` · Registar SHA, versões, certificados, checksums e limites dos testes.

## Registo de evidência por tarefa

Em cada PR, indicar IDs HF, SHA, ficheiros, comportamento anterior/novo, teste executado e resultado, dispositivos, riscos, rollback e dependências. O gate de fase não substitui critérios de aceitação individuais; escrevê-los antes de implementar. Ver `docs/QA.md`, `docs/HANDOVER.md` e `docs/FEATURE_MATRIX.md`.

- **HF-16-03/09/13** (P0 por prioridade do lote). O publicador e o transporte Stable associam agora a retoma a uma etiqueta específica do candidato. A validação pública depende do primeiro manifesto autenticado em `apk`; o ramo existente continua na versão 135. Ver [validação](docs/VALIDATION.md).
- **HF-11-04/12/13, HF-12-01/02/06**. Cabeçalho do leitor Android, foco do destaque na TV e miniguia Roku revistos. Validar toque e D-pad, escalas de letra, diferentes resoluções e Roku físico antes de fechar os gates de plataforma. Ver [handover](docs/HANDOVER.md).

- **Auditoria Lotes 1–3 (branch local `audit/hf-source-to-playback-evolution`, commits `66a4577`, `824f54f`, e Lote 3)** · `IMPLEMENTADO-NÃO-VALIDADO` (sem Android SDK/Gradle, `bsc`, Roku física ou push GitHub neste ambiente). Cobertura: HF-01-16 (`isSecretKey` para `iptvLists` e `iptvVod:*` em `init`/`str`/`put`/`exportAll`/`importAll`), HF-04-02/03 (`Xtream.kt` sem `.take(1500)`, `accountKey` por conta, `FetchResult` erro vs vazio, `XtreamActivity.kt` com paginação progressiva de 120 itens e `requestSeq`), HF-06-06 (guardas de legendas desligadas em `PlayerActivity.kt` e `PlayerScreen.brs`), HF-08-02/03 (guarda de perfil infantil e cache Roku isolada por perfil/modo/fontes com descarte de respostas atrasadas), HF-12-03 (restauro por título de fila em `HomeFragment.kt`) e teste unitário `XtreamIsolationTest.kt` (não executado neste VM). Pendente: push para CI (`platform-ci.yml`), testes em emulador/aparelho real, pesquisa/filtros internos na `XtreamActivity`, e integração completa do catálogo Xtream VOD na Home Roku.

- **Auditoria Lote 4 (Frente A + Frente B, branch local `audit/hf-source-to-playback-evolution`)** · `IMPLEMENTADO-NÃO-VALIDADO`. Frente A: assinatura opaca SHA-256 (`roEVPDigest`) das fontes efetivas na cache Roku (`HomeScreen.brs`, `AmbientView.brs`) + geração monotónica `m.loadGen`/`m.activeLoadGen` para corridas A→B→A; `stableRowId` determinístico em `HomeFragment.kt` com fallback para título/índice. Frente B: barra de pesquisa em tempo real sobre toda a categoria em `XtreamActivity.kt` (para além da janela de 120 itens), contador `filtrados/total`, skip de `SubFinder` quando `subLang == off` e redução de espera máxima (7s → 3.5s) em `XtreamActivity.kt` e `IptvVod.kt`, alinhamento de tokens `bg` (`#0F1014`) e `gold` (`#FFC55A`) em `colors.xml` com `brand_palette.xml`, e resumo de fontes ativas em `HomeScreen.brs`. Pendente: push para CI (`platform-ci.yml`), testes em emulador/aparelho real, indexação/importação incremental fora da RAM para listas >50k, migração automática de histórico legado Xtream ambíguo, e integração completa de VOD Xtream na Home Roku.

### Lote 6 — Contrato `MediaId`, `watchedV2`, Migração Xtream e Keystore (`IMPLEMENTADO-NÃO-VALIDADO`)

Branch isolada: `feat/lote6-mediaid-watchedv2-keystore` (sobre `1c7486c` / `2596376`).

- **Contrato `MediaId` tipado** (`MediaId.kt` e embutido em `roku/components/utils/Config.brs`): classifica `stremio_movie`, `stremio_episode`, `xtream_movie` (legado/scoped), `xtream_series`, `xtream_episode` e `m3u`, eliminando o parsing posicional por `:` em `RokuSync.kt`, `SyncMerge.kt`, `HomeData.kt`, `RokuRemote.kt`, `WatchNext.kt`, `Trakt.kt` e `Config.brs`.
- **Sincronização `watchedV2` retrocompatível** (`SyncMerge.kt`, `RokuSync.kt`, `ServerTask.brs`, `Config.brs`): preserva `watched` legado apenas para episódios Stremio/IMDb; adiciona `syncCaps: ["watchedV2"]` e `watchedV2`; clientes Roku antigos sem `watchedV2` não limpam o histórico v2 local.
- **Filmes Xtream concluídos** (`RokuSync.kt`): substitui `!id.contains(':')` por `SyncMerge.isFinishedId(id)`.
- **Migração idempotente e sem ambiguidade** (`MediaId.migrateLegacyXtream`): migra apenas quando existe exatamente 1 conta Xtream ativa e rejeita como `Ambiguous` quando há 0 ou 2+ contas.
- **Recuperação segura do Keystore** (`Secrets.kt`, `Prefs.kt`): adiciona estados explícitos (`Ok`, `Unavailable`, `CryptoError`), `putSecretSafe`, `secretHealth()` e `applyEncryptPolicy`, preservando o texto cifrado existente e impedindo gravações silenciosas em texto simples.
- **Smoke test Android** (`scripts/android-catalog-smoke.py`): tolera `CalledProcessError` transitório ao consultar `shared_prefs/hortencioflix.xml` dentro do ciclo de 45 s (troca atómica de `apply()`), mantendo falha estrita no timeout.
- **Testes adicionados**: `MediaIdTest.kt`, `SyncMergeV2Test.kt`, `SecretsPolicyTest.kt`, `scripts/fixtures/media_id_cases.json` e `scripts/tests/test_media_id_contract.py`.
- **Validação pendente**: Gradle/lint/testes JVM novos, `bsc` no CI, emuladores Android Mobile/TV e Roku física.

### Lote 6.1 — Consolidação P0/P1 sobre `0b7aa17` (`IMPLEMENTADO-NÃO-VALIDADO`)

Branch isolada: `feat/lote6-mediaid-watchedv2-keystore`.

- **Negociação de protocolo RokuSync corrigida** (`RokuSync.parseSnapshot()`): aceita `v: 1` e `v: 2` (rejeita `0`, `3+`, `app` errado e arrays ausentes).
- **M3U opaco e suporte a `iptv:<hex>`** (`MediaId.kt`, `Config.brs`): URLs M3U/IPTV nunca são exportadas em claro no `watchedV2` — são convertidas em digest SHA-256 opaco de 16 hex (`h`), evitando fuga de credenciais.
- **Fusão aditiva de `watchedV2` na Roku** (`Config.brs`): `setWatchedV2()` funde entradas recebidas com o histórico local da Roku (limite 500, sem apagar registos exclusivos da TV).
- **Migração conservadora com prova de proveniência** (`MediaId.migrateLegacyXtream`, `Prefs.auditWatchedHistory`): nunca assume que uma única conta ativa é proprietária de histórico legado; preserva registos sem prova como `UnprovenOrigin`.
- **Interface de recuperação do Keystore** (`SettingsActivity.kt`): linha «Recuperar cofre de credenciais» em *Segurança e dados* quando `!Prefs.secretHealth().ok`, com diálogo para restaurar backup cifrado (`BackupCrypto`).
- **Smoke test ADB** (`scripts/android-catalog-smoke.py`): preserva `stderr` e distingue ficheiro ausente transitório de erro permanente de ADB.
- **Critérios objetivos pendentes para encerrar o Lote 6**: Gradle/lint + todos os testes JVM verdes no PR #9 (`MediaIdTest`, `SyncMergeV2Test`, `SecretsPolicyTest`, `XtreamIsolationTest`), `bsc` no CI, emuladores Android Mobile/TV e Roku física.

### Lote 6.2 — Frente A (`PARCIAL`)

- A correção de compilação em `SyncMerge.kt` já está no commit `13d0c3e`. O CI do PR #9 (50455977661, 50455977660, 50455977658) aprovou todos os jobs incluindo os emuladores Mobile/TV.
- Frente A reconciliada do patch cumulativo SHA-256 `6466b5ec8d48936f2135eb48d9235c63042b92fb641978b0c262175785673958` sobre `b544382`: `Prefs.putChecked`, auditoria de watched no arranque, resolução Xtream estrita opt-in e retenção Roku equilibrada 250+250/500. Helper de recorte local a Config.brs; teste de contrato ajustado. CI do novo candidato pendente. Não confundir auditoria sem prova de proveniência com migração efetiva, nem helpers com proteção já integrada nas interfaces. Falta ligar chamadores reais e validar persistência/compatibilidade.

### Lote 7 — Motor Xtream VOD Roku e contrato Cinema Glass (`PARCIAL`)

- **Roku `Config.brs`**: seleção persistente e exclusiva de fonte ativa por perfil (`getActiveSourceKey`, `setActiveSourceKey` via `pkey("activeSource")`) e `getXtreamAccounts()` usando digest SHA-256 sem palavra-passe na chave.
- **Roku `AddonTask.brs`**: endpoints nativos Xtream VOD (`xtvodcats`, `xtseriescats`, `xtvod`, `xtseries`, `xtseriesinfo`) com IDs scoped opacos (`xtv:`, `xts:`, `xte:`), pesquisa por categoria e paginação progressiva (`offset`/`limit`).
- **Contrato visual multiplataforma**: criado `docs/CINEMA_GLASS_CONTRACT.md` (paleta oficial, proporções 2:3 e 16:9, anel de foco TV/Roku, tempos de transição, estados de carregamento/vazio/erro e modo infantil).
- **Validação pendente**: Gradle/lint/JVM no PR, `bsc` no CI, emuladores Android Mobile/TV e Roku física.

- Integração independente do patch `hortencioflix-lote7-only.patch` sobre `13d0c3e`; `Config.brs` reaplicado pelo contexto; retenção do Lote 6.2 reconciliada posteriormente, preservando os helpers Xtream revistos. Não inclui ainda a ligação da Home, fichas, leitor ou seleção exclusiva efetiva no UI.

- **Revisão de integração do motor Roku (HF-04/HF-08, sobre 13d0c3e)**: corrige argumento de cfgRead e usa urlEscape disponível na Task; IDs numéricos aceites e validados; chave de conta segue o contrato Android sem alterar IDs existentes; URLs de reprodução resolvidas apenas por xtstream com validação de conta; janela de resultados calculada numa única passagem. URLs de catálogo ainda monolíticas, sem cache/indexação incremental. Normalização limitada a HTTP(S) DNS/IPv4 e caminhos suportados; outras autoridades exigem revisão, não associação por aproximação. Testes de contrato estáticos e vetores JVM adicionados; paridade em runtime Roku e ligação UI ainda pendentes.

### Lote 7.1 — Home Roku e chamadores Android (PARCIAL)

- Reconciliado o patch SHA-256 18ead095f8eed8292b722b2f3413b8ae874d223f211c6d6269a03eb11cf3854c sobre 3c8958d. Helpers e testes de retenção anteriores preservados; não duplicados.
- Android: resolução Xtream estrita em XtreamActivity e confirmação de gravação TorBox em SettingsActivity. Roku: seletor de fonte, filas iniciais Xtream e tokens da Home. Revisão de isolamento, integração de fichas, categorias, pesquisa, reprodução, retoma e CI pendentes.

### Lote 7.2 — Isolamento Home e fichas Xtream Roku (PARCIAL)

- Patch recebido SHA-256 52e6a6cff49db92aaae62835494cd185b4ed8404d56ea3b82382eb4efe6ff2a1. Reconciliado sobre 5ff73bd; preservado o motor AddonTask revisto em b544382 e os testes adicionais. A integração exige alinhar a resposta xtstream com streamUrl e o contrato PlayerScreen, revalidar contexto/perfil no callback, impedir fallback e tornar os episódios efetivamente navegáveis. CI, hardware e catálogos/pesquisa completos pendentes.

- Revisão: contrato streamUrl/VOD, revalidação no callback, temporadas e episódios existentes, botão Fontes e conclusão de filmes Xtream. CI e validação física pendentes; pesquisa e navegação exclusiva fora da Home ainda abertas.

- CI PR #10 (3c8958d): Platform, Curador e Android Roku backup runtime aprovados, incluindo emuladores Mobile/TV. CI PR #11 (d1df999): Android, emuladores, Curador e backup aprovados; Roku falhou BS1104 em HomeScreen.brs:138 por colisão da variável local srcKey com função de Config.brs. Corrigido o nome local para selectedHomeSourceKey, sem alteração de comportamento. Revalidação Roku pendente; não equivale a teste em hardware.

### Lotes 8–8.2 — Cinema Glass e exploração Xtream (PARCIAL)

- Base 24339d7: PR #11 aprovado nos três workflows. Lotes 8/8.1 reconciliados em dc696ca: seis layouts Android, recursos temáticos, Home/Details Roku, pesquisa e exploração exclusiva com guardas de contexto. CI e revisão visual do novo candidato pendentes.
- Lote 8.2: revisão do patch SHA-256 6578cdcbc10fa17b09ee796f7a27451adbe6923d612fdaf25e4ba0012c8e66d4. Alternativa conservadora: snapshot normalizado único por ecrã/categoria de Explorar, TTL 180 s, até 600 registos e orçamento conservador de 512 KiB de serialização. Reutiliza páginas sem nova Task; não usa escrita concorrente em m.global. Invalidação ao mudar categoria/contexto. Mantém validação de IDs numéricos e resolver de reprodução. Catálogos maiores e pesquisas repetidas ainda requerem pedidos de rede. Limites de heap e desempenho físico não medidos. Não equivale à cache global proposta nem a validação funcional completa.

### Lote 9 — Fichas e OSD Cinema Glass (PARCIAL; CI pendente)

- Patch SHA-256 2aaee421439d50781bb13cf30aa68428d2a0618e9f19e19503c171d382e85dfd reconciliado sobre 60c95a8 (PR #12: Android, Roku, Curador e backup aprovados; emuladores em execução na consulta).
- Aplicação visual nas fichas e leitor Android/Roku; corrigida a grelha A seguir de 6 para 5 colunas visíveis 176x264, mantendo os seis itens e permitindo subir da segunda fila pelo comportamento nativo. OSD de carregamento escuro com opacidade reforçada, margem horizontal, barra editorial temática e superfícies de recuperação coerentes com os quatro temas. Preservados IDs, timers, cache, motor Xtream e callback de reprodução. Testes de contrato/limites adicionados; não demonstram renderização ou comportamento em hardware.
- Pendentes: lista premium de episódios, diagnóstico/velocidade, seleção exclusiva Android, validação real de navegação e visibilidade em Roku e emuladores. Não declarar redesign funcional completo nem versão publicada.

### Lote 9.3 — P0 inicialização TCL e diagnóstico Xtream (IMPLEMENTADO-NÃO-VALIDADO)

- Evidência física: vídeo VID_20261219_112103.mp4 (51,6 s). Modal MainScene.init / clearNav, linha 1084; Home geral apresenta cartazes, seletor e Voltar funcionam; Home Xtream falha, Explorar sem filmes/séries, Direto em carregamento durante a observação. Build instalada não comprovada. Pesquisa e reprodução não demonstradas.
- Base remota PR #13 5bc3c9f: três workflows aprovados. clearNav evita roFileSystem, usa marcador vazio com tratamento de falha; recuperação opcional não deve interromper init_x. Guarda da chamada activeProfile inexistente. Não se declara a causa de falha do servidor Xtream sem HTTP/JSON real.
- AddonTask distingue rede/tempo limite, HTTP/autorização, limite, erro do servidor, HTML, corpo vazio, JSON inválido, estrutura/itens incompatíveis; códigos fixos em Home, Explorar, Pesquisa e episódios. Sem URLs/credenciais/corpos nos novos diagnósticos. Timeout VOD 60 s, categorias/episódios 30 s. Explorar permite repetir categoria falhada. Preservados resolver, callback de reprodução e limites do snapshot 180 s/600/512 KiB. Não corrige ainda o percurso Direto, nem elimina I/O de navegação da render thread. CI e nova instalação TCL pendentes.
