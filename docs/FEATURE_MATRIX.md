# Matriz de funcionalidades por plataforma

Legenda: **O** observado no código/roadmap histórico (pode estar incompleto); **I** implementação recente não validada; **P** proposta ou pendência conhecida; **V** verificar estado real; **C** condicionado a capacidade/licença/loja; **—** não é prioridade para essa plataforma. Não inferir equivalência entre Android mobile e TV.

| Capacidade | Android mobile | Android TV | Roku | Curador |
|---|---|---|---|---|
| Reprodução nativa e seleção de fontes | O | O/V | O | O |
| Race, timeout, fallback, próxima reprodução | O | O/V | O | V |
| Prebuffer na página detalhe | P | P | P | C |
| HDR, codecs e áudio por modelo | O/V | O/V | O/V | P |
| Preferências de áudio/legendas por título | O | O/V | P | V |
| Legendas matching e atraso | O/V | O/V | O/P | O/V |
| Live TV e listas M3U/Xtream | O | O/V | O/V | V |
| Filtros país/tipo e agrupamento canal | O | O/V | P | V |
| EPG em grelha | Android 14 emulador | Android TV 1080p emulador | Validação estática e fixtures interpretadas | C |
| Catch-up com capacidade confirmada da fonte | P | P | P | C |
| Zapping e qualidade por canal | O/P | O/P | V/P | — |
| Catálogo real de fontes e dedup | O/V | O/V | O/V | O/V |
| Stremio e TorBox | O/V | O/V | O/V | O |
| Biblioteca e vistos | O | O/V | O | O |
| Sync cloud Bearer | I | I/V | I | testado mock |
| Sync LAN e emparelhamento | O | V | O | — |
| Perfis/PIN/controlo parental | O/V/P | O/V/P | O/V/P | P |
| Downloads offline | P | C | — | C |
| PiP e Cast | C/P | C/P | — | — |
| Watch Next/Engage | — | C/P | — | C/P |
| ECP, deep links e voz | C/P | C/P | C/P | — |
| Design premium e motion | P | P | P | — |
| Atualização Stable na aplicação e histórico de versões | Stable 1.9.144 publicada, instalação pela app em Android 14 | O/V | O/V/P | C |
| QoE e diagnóstico | O/V/P | O/V/P | O/V/P | P |
| Watch Party e discovery semântico | C/P | C/P | C/P | C/P |

Para cada linha, o Codex deve adicionar caminhos, funções, SHA, estado, testes, limitações e IDs HF. Esta matriz inicial não é prova de que uma funcionalidade funciona em todos os dispositivos.

## Inventário de código em 12/12/2026

A presença destes pontos de entrada foi confirmada na base `ebe4e74` e cruzada com
o [roadmap original](../ROADMAP.md). O estado dos testes consta do [registo de validação](VALIDATION.md).

| Área | Código observado | Limites por validar |
|---|---|---|
| Reprodução e legendas (02, 06) | Android `PlayerActivity`, `SourceRace`, `TrackMemory`, `Subs`. Roku `PlayerScreen` e `AddonTask`. | Equivalência das fontes, posição, áudio de recurso e matriz de codecs por equipamento. |
| TV ao vivo (03) | Android `IptvActivity`, `IptvLoader`, `EpgGridActivity`, `XtreamNow`. Roku `IptvScreen` e `AddonTask` com M3U, Xtream e EPG. | Catch-up, dados fornecidos, filtros, sessões e D-pad em aparelhos. |
| Catálogo e integrações (04, 05) | Android `XtreamActivity` abre a partir do menu TV ao vivo; `Addons` e `HomeData` tratam catálogos e continue. Roku `HomeScreen`, `DetailsScreen` e `AddonTask` tratam catálogos e recomendações. Curador tem manifesto, listas e resolução. | Unificação de catálogos, disponibilidade real e validação de contas. |
| Biblioteca, perfis e sync (07, 08) | Android `Prefs`, `Profiles`, `CloudSync`, `RokuSync`, `SyncMerge`; Roku `Config` e `MainScene`; Curador `syncMerge` e Workers KV. | Isolamento remoto por perfil, conflitos de escrita, tombstones, revogação e migração. |
| Offline e atualização (09, 16) | Android `UpdateWorker`, `Updater` e `RokuUpdater` para atualizações. `ROADMAP.md` mantém a transferência de títulos como pendência. | Offline de títulos, confirmação de atualização e continuidade com assinatura de release. |
| Marca e UX (10–12) | Android Views/XML, Leanback, `MobileNav` e recursos de tema. Roku SceneGraph, widgets de foco e modo ambiente, `main.brs` com `roInput`. | Validação visual, acessibilidade, foco, margens e compatibilidade em hardware. |
| Descoberta, Companion e alertas (13–15) | Recomendações em `Addons`/Roku `HomeScreen`, envio para TV em `RokuRemote`, `EpisodeWorker` e `TorboxWatchWorker`. | Consentimento, controlo autenticado, custo e cobertura dos cenários. |
| Desempenho e operações (17–19) | Android `DiagnosticsActivity`, `PlayLog`, `SourceStats`; Roku `DiagnosticsScreen` e `Crash`; Curador tem testes Node e workflows independentes. | Métricas comparáveis, carga, cobertura E2E e QA nas três plataformas. |

A atualização Stable passou nos percursos 1.9.135 → 1.9.144 pelo feed público e 1.9.144 → 1.9.10144 em emulador isolado. O Roku 0.22.7 consulta o guia curto Xtream quando não há dados XMLTV, com validação estática e de parsing. O aparelho Roku e o fornecedor real continuam a ser condições de aceitação do guia. [Validação](VALIDATION.md)
