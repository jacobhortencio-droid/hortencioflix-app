# Pesquisa consolidada — fontes, decisões e validação

## Revisão do dossier em 12/12/2026

Foram lidos o relatório original (13 páginas, incluindo as 54 referências), a
transcrição do roadmap, a análise concorrencial e os documentos técnicos. O
relatório original é o PDF fornecido no dossier, com o nome
`Auditoria E Roadmap Hortêncioflix.pdf` e SHA-256
`b948b2f2b6f3d29ea3b60d444f81c0f1dc13659bc89ae339e8403907e525d603`. O relatório contém propostas arquiteturais formuladas sem
acesso ao código. O inventário da branch e a evidência executada estão em
[FEATURE_MATRIX.md](FEATURE_MATRIX.md) e [VALIDATION.md](VALIDATION.md).
As capacidades de fornecedores, hardware e lojas continuam sujeitas às
contas, aos dispositivos e aos canais de distribuição aplicáveis.

### Limites Cloudflare confirmados na documentação oficial

O teto de memória é 128 MB por isolate. O limite de seis ligações por invocação
aplica-se enquanto se aguardam os cabeçalhos de resposta. A documentação indica
50 subpedidos externos por invocação no plano gratuito e 10 000 por defeito no
pago, com cada salto de redirecionamento contabilizado. [Workers Limits](https://developers.cloudflare.com/workers/platform/limits/)

Workers KV limita cada chave a uma escrita por segundo em ambos os planos. O
plano e os limites aplicados ao Worker em produção ainda precisam de confirmação
na conta. [KV Limits](https://developers.cloudflare.com/kv/platform/limits/)

## Proveniência
- Relatório original Gemini: `research/Auditoria E Roadmap Hortêncioflix.pdf`, 13 páginas, recuperado e incluído. O próprio relatório declara que não conseguiu ler o repositório nem o ROADMAP original. Trata-se de auditoria da arquitetura declarada, não do código.
- ROADMAP de 14/11/2026 e inspeções GitHub/Actions anteriores: `research/ROADMAP-baseline.md` e `HANDOVER.md`.
- Pesquisa aprofundada anterior do ChatGPT: conclusões disponíveis na conversa, mas relatórios integrais não recuperados. As propostas neste dossier são consolidação, não reprodução integral nem verificação atual de cada referência.

## Resultados técnicos do relatório e decisão de engenharia
| Tema | Relatório Gemini (páginas aproximadas) | Decisão proposta |
|---|---|---|
| Workers | pp. 2–3: 128 MB, 6 ligações de saída e quotas por plano | confirmar limites atuais e orçamento total; já existe concorrência limitada por grupo, não global |
| KV/D1/DO | pp. 2–3: KV eventual, 1 escrita/s/chave; D1/DO para estado | avaliar consistência, custo, migração e concorrência antes de escolher; não prometer custo zero |
| Stremio | p. 3: behaviorHints.filename/bytes, EPG e recursos do manifesto | validar protocolo e contratos; matching de legendas e catálogo real |
| TorBox | pp. 3–4: checkcached em lote ~100, add_only_if_cached, requestdl, mylist, quotas e erros de plano | confirmar parâmetros e limites atuais; não expor permalinks com token; resolver links legitimamente e tratar expiração |
| Xtream | p. 4: short_epg inconsistente, simple_data_table Base64, timezone e timeshift | normalizar e testar fornecedores; não assumir 7 dias se duração zero |
| Android TV | pp. 4–5: AAB, ABIs 32/64, 16 KB, D-pad, overscan, banners, Engage | confirmar requisitos oficiais por data e canal de distribuição; verificar bibliotecas nativas antes de publicar |
| Media3 e Compose | pp. 4–5, 9–10: versões 1.9.x, Compose for TV e PreloadManager | baseline real anterior Media3 1.3.1; upgrade incremental com changelog e testes; sem proibição universal de AndroidView |
| Roku | pp. 5–8: compatibilidade H.264/HEVC/AV1 DASH, AAC fallback, DRM, TimeGrid, trick play, deep linking | validar por dispositivo, contentor, áudio e firmware; não assumir universalidade de codecs nem transcodificação |
| Pré-buffer | pp. 8,10: seek-to-pause, prebufferDone, pré-carregamento ao foco | testar APIs e latência; orçamento e cancelamento; não pré-carregar a cada foco |
| QoE | p. 9: VST, rebuffer ratio, bitrate, stalls e falhas; Media3 e Roku Video | instrumentar eventos realmente disponíveis, redigir dados e medir antes/depois |
| Engage REST | pp. 10–11: continuação Roku no ecrã Google TV | condicionado a associação de conta, acesso/allowlist e requisitos oficiais |
| Watch Party | pp. 10–11: DO + WebSocket hibernation e roWebSocket | hipótese P3; validar API, custos, direitos, latência, drift, autenticação |
| Companion ECP | p. 11: porta 8060, input/launch/keypress/query | confirmar comandos permitidos e firmware; autenticar a integração própria |
| Ranking QoE | p. 11: reputação regional e fallback | dados mínimos, amostra suficiente, fonte equivalente e circuito de recuperação |

O relatório contém afirmações específicas sobre datas, versões, limites, codecs, DRM, certificação e preços/custos. Não foram verificadas de novo nesta entrega. Consultar referências oficiais antes de as transformar em requisitos bloqueantes.

## Referências primárias para verificação pelo Codex
- Android TV quality: https://developer.android.com/docs/quality-guidelines/tv-app-quality
- Media3: https://developer.android.com/media/media3 ; releases: https://developer.android.com/jetpack/androidx/releases/media3
- Compose TV: https://developer.android.com/training/tv/playback/compose ; Engage: https://developer.android.com/guide/playcore/engage/tv/getting-started
- Android adaptive: https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps
- Roku media metadata: https://developer.roku.com/dev/docs/content-metadata ; HLS/DASH: https://developer.roku.com/dev/docs/hls-and-dash
- Roku performance: https://developer.roku.com/dev/docs/performance-guide ; memory: https://developer.roku.com/dev/docs/memory-management
- Roku TimeGrid: https://developer.roku.com/dev/docs/rsg-sdk-timegrid ; deep linking: https://developer.roku.com/dev/docs/implementing-deep-linking ; manifest: https://developer.roku.com/dev/docs/channel-manifest
- Workers limits: https://developers.cloudflare.com/workers/platform/limits/ ; KV: https://developers.cloudflare.com/kv/platform/limits/ ; storage: https://developers.cloudflare.com/workers/platform/storage-options/
- D1: https://developers.cloudflare.com/d1/platform/limits/ ; DO: https://developers.cloudflare.com/durable-objects/platform/limits/
- Stremio protocol: https://github.com/Stremio/stremio-addon-sdk/blob/master/docs/protocol.md
- TorBox: https://api.torbox.app/docs ; https://api-docs.torbox.app/docs/torrents
- Xtream: documentação comunitária indicada no PDF; não assumir uma especificação oficial uniforme.

## Processo de pesquisa contínua
Antes de adotar biblioteca, API ou código de outro repo, registar URL, data de consulta, versão/commit, licença, manutenção, dependências, compatibilidade, risco, custo e prova de conceito. Não copiar código/arte sem licença. Verificar maturidade em hardware real. Manter ADR para decisões difíceis de reverter. As 54 referências originais permanecem no PDF, pp. 11–13.
