# Hortêncioflix — Master Roadmap de Engenharia e Produto

## 0.22.46 — lote integrado de continuidade, descoberta e apresentação

| Frente | Entrega deste lote | Gate ainda obrigatório |
| --- | --- | --- |
| Home Roku | Deadline de aquisição, preservação de amostras, atualização do histórico por mudança | Medir hardware, verificar retoma fora da amostra editorial e aceitação visual |
| Catálogo e pesquisa | Android: pesquisa explícita por categorias com três pedidos por ação, parsing seletivo, deduplicação, cobertura; Roku: âncora de identidade e não reconstruir grelha sem novos resultados | Fornecedores reais, catálogos grandes, ausência de quota, navegação e cobertura; global multiorigem integral não certificada |
| Fichas | Filme Xtream Android com ficha glass, retomar/recomeçar; séries Android com página preferida; Roku prazo de episódios e atualização do estado | Ecrãs reais, acessibilidade, ausência de arte, episódios e fontes removidas |
| Sincronização Xtream | Reconciliação de retoma posterior à ocultação, interseção das contas efetivamente retidas, reparação visual sem sobrescrever histórico | Dois aparelhos, relógios, rotação de password, falhas persistência, perfis, limites |
| Leitor / OSD | Tempo restante, débito observado quando disponível, áudio/legendas e ocultação de userinfo/URLs no diagnóstico Roku | Ensaios físicos e redes instáveis, comparação visual |
| Fontes | Etiquetas Android seguras e manutenção da seleção do fornecedor | Validar alternância, contas homónimas/removidas, perfil e definições reais |
| Cinema Glass Android | Ficha direta adaptativa Mobile/TV e guard de âmbito na atualização da Home | Capturas e revisão de acessibilidade/contraste, D-pad, desempenho |

Base 84594ef: todos os cinco jobs do Platform CI 50112093421 aprovados. Candidato novo: CI por SHA e ensaios físicos obrigatórios. Não promover versões estáveis nem fechar frentes sem evidência; nenhum requisito excluído só para eliminar o estado parcial.


## 0.22.45 — continuidade Xtream entre plataformas

- [x] Implementação inicial do histórico Xtream interoperável (extensão LAN v1 ao protocolo v2): conta estável, IDs numéricos, posição, último episódio, conclusão e remoção explícita.
- [x] Projeção para os IDs existentes do Android e da Roku, compatibilidade com clientes antigos, confirmação de remoção e testes unitários/fixtures.
- [ ] Validar CI do novo SHA, ida/volta em aparelhos reais, rotação de palavra-passe, espaço do registo e recuperação após conflitos. Histórico M3U, todos os episódios vistos e URLs Xtream fora da gramática v1 continuam locais. Não marcar HF integralmente concluído.


## Atualização de execução — pesquisa Xtream 0.22.44

- [x] Expansão incremental de uma pesquisa na conta ativa, por categorias e sem importar cada catálogo completo para a interface.
- [x] Deduplicação, filtros, limites, cobertura explícita, cancelamento e testes de normalização/isolamento.
- [ ] Confirmar cobertura, tempo de resposta e comportamento com vários fornecedores autorizados e Roku físico; validação CI deste candidato pendente na criação.
- [ ] Histórico IPTV direto interoperável Android/Roku requer protocolo versionado com identidade de conta estável e reconciliação de posições/conclusões; não inferir equivalências entre IDs locais.


## Roku 0.22.43 / Android — programa integrado de evolução

HF-10-09 / HF-12-03: seleção editorial animada sem deslocar o foco e superfícies de cartaz Android com pedidos de imagem limitados. HF-04-03 / HF-04-09: expansão explícita do índice Xtream conserva consulta/filtro e distingue cobertura carregada de parcial. HF-11-03: ficha direta com painel de progresso do filme/episódio exato e reinício explícito. HF-12-06: OSD Roku mostra áudio e legendas; gestão da fonte ativa em Definições. Sincronização Android/Roku: o limite de 12 entradas compatíveis aplica-se após excluir IDs diretos locais. As oito frentes continuam PARCIAIS até CI, ensaios de fornecedores, aceitação visual e execução em dispositivos físicos; a sincronização de IDs IPTV diretos entre plataformas continua por implementar. Base a93d48d: jobs Roku, Android e marca aprovados na consulta 50103638880. Sem publicação.

## Roku 0.22.42 — Home editorial e continuidade entre secções

HF-10-09 / HF-12-03 PARCIAL: barra de navegação identifica a secção efetiva, posição por Início/Filmes/Séries em memória e por âmbito, cartões adjacentes com nome/tipo e painel glass do comando/progresso; ocultação da régua do hero em browsing. Base f1efe65: contratos BrightScript e geometria aprovados, empacotamento falhou por versão central desatualizada (CI 50102627878). Manifesto e versão central sincronizados e verificação antecipada acrescentada. Novo CI e teste físico pendentes; sem release.

## Roku 0.22.41 — continuidade contextual da Home

HF-10-09 / HF-12-03 / HF-11-03 PARCIAL: vizinhos limitados sem vazio artificial no fim da fila; antevisão vertical corresponde ao destino D-pad (incluindo fila curta e última fila); identidade da categoria Xtream por tipo/ID, independente do nome; âmbito direto inclui estado parental. Base 8048662: Platform CI 50090279460 aprovado. Novo CI e aceitação visual/física pendentes; sem publicação.

## Roku — Início progressivo e retoma (17/12/2026)

HF-10-09 / HF-11-03 / HF-12-03 PARCIAL: Home Xtream progressiva, retoma por identidade no perfil/fonte, geometria e previews compactos. Não declarar cobertura integral da Home nem da pesquisa. CI e validação física da nova versão pendentes.

## Roku — evolução do leitor e EPG (17/12/2026)

PARCIAL: grelha temporal no leitor, consulta EPG de canal selecionado, navegação sem interromper reprodução, cache limitada e OSD VOD inferior. CI novo e desempenho/aparência no equipamento real pendentes; cobertura depende do fornecedor.

## Roku — evolução estrutural do catálogo e das fichas (17/12/2026)

HF-10-09 / HF-11-03 / HF-12-03 PARCIAL: implementada aquisição de categorias Xtream a pedido, separação entre navegação e índice de pesquisa, encaminhamento para ficha única, temporadas e retoma. Não confundir navegação por categorias com índice global completo; fornecedor pode limitar a categoria. Gates: CI, aparelho real, 15.000+ canais e listas VOD grandes, alternância entre fontes e perda de rede. Aceitação visual continua pendente.

## Cinema Glass — feedback físico 17/12/2026

HF-10-09 / HF-11-03 / HF-12-03: PARCIAL, NÃO ACEITE visualmente. Fotografias do utilizador na TCL Roku 0.22.36 mostram texto truncado, poster vertical numa moldura 16:9 vazia, indicação de catálogo parcial, carregamento VOD, ajuda de canal em VOD e definições comprimidas. Não provam falha definitiva da conta nem falta de todos os filmes. Lote 0.22.37 corrige geometria, cache, estados e metadados. Gate: CI, comparar novas imagens e testar catálogo completo, retoma e reprodução na conta real.

## Cinema Glass — integração dos ecrãs, 17/12/2026

HF-10-09 / HF-11-03 / HF-12-03 PARCIAL: linguagem visual integrada nos ecrãs principais Roku, foco do rail corrigido, painéis e poster fallback. Aceitação requer CI do SHA final, verificação dos fluxos reais com D-pad/HD/FHD, vídeo, contas e memória. Não marcar concluído por alterações de XML.

## Cinema Glass Roku — 17/12/2026

HF-10-09 / HF-12-03 PARCIAL: Home de dois modos, navegação superior, viewport panorâmico e superfícies glass implementados. Gate: CI do SHA, D-pad e teste físico FHD/HD, fidelidade visual, fluidez, uso de memória e retorno da ficha. Sem promoção pública.

## Cinema — compatibilidade e ficha Xtream (17/12/2026)

HF-10-09 e HF-11-03: PARCIAL. Corrigido NewApi do cartão TV, painel de episódios Xtream e fallback mobile; Roku com Início explícito e retorno à secção base. Validação nova pendente, sem aprovação de hardware.

## Cinema — cartões adaptativos, 17/12/2026

HF-10-09: PARCIAL, expansão interna de largura implementada na Home TV/Roku e fila de retoma panorâmica. HF-12-03: PARCIAL, verificar foco, navegação entre formatos e identidade após atualização. A base 5023d1b passou os cinco jobs CI; o novo candidato exige CI, capturas e aparelho real.

## Continuidade visual Cinema — 17/12/2026

HF-10-09 e HF-11-03: PARCIAL; Home e ficha partilham linguagem visual, sem aprovação física. Expansão de largura e navegação estrutural continuam pendentes.

## Revisão Cinema Experience — 17/12/2026

HF-10-09 (Home/movimento): `PARCIAL`. A composição adaptativa e os cartões foram revistos; aprovação visual, expansão contextual de largura e testes físicos continuam pendentes. HF-12-03: não alterar estado de aceitação do foco sem ensaio.

**Baseline documental:** 11/12/2026. **Repositório:** `jacobhortencio-droid/hortencioflix-app`. **Branch de continuidade:** `security/hortencioflix-recovery`.

Este documento é um backlog consolidado, não um inventário certificado de funcionalidades ausentes. Antes de desenvolver cada tarefa, confrontar com o código e o ROADMAP.md existente. Não substituir o roadmap original automaticamente. A auditoria Gemini original encontra-se em `docs/research/`; as suas afirmações sobre versões, APIs e limites exigem confirmação oficial atual.


**Atualização de 14/12/2026** · A branch de continuidade é `security/hortencioflix-recovery`. Dos 278 IDs principais, 12 estão concluídos, 86 parciais, 3 implementados e a aguardar validação integral, 173 a validar/inventariar, 3 testados em servidor e 1 bloqueado. O [registo de validação](docs/VALIDATION.md) liga os resultados aos IDs e explicita as verificações em falta.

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
- [ ] **HF-03-13** · `PARCIAL` · Catch-up por capacidade real do fornecedor.
- [ ] **HF-03-14** · `A-VALIDAR` · Lembretes de programação.
- [ ] **HF-03-15** · `A-VALIDAR` · Preferência de qualidade por canal.
- [ ] **HF-03-16** · `A-VALIDAR` · Mini-player.
- [ ] **HF-03-17** · `A-VALIDAR` · Multiview condicionado a hardware e sessões permitidas.
- [ ] **HF-03-18** · `A-VALIDAR` · Gravação apenas autorizada.
- [ ] **HF-03-19** · `PARCIAL` · Ordenação e filtros persistentes.
- [ ] **HF-03-20** · `A-VALIDAR` · Canais indisponíveis e diagnóstico.
- [ ] **HF-03-21** · `A-VALIDAR` · Modos desporto e notícias.
- [ ] **HF-03-22** · `PARCIAL` · TimeGrid Roku com janelas paginadas.
  - **HF-03-22a** · `IMPLEMENTADO-NÃO-VALIDADO` · Painel temporal de até três intervalos existentes sobre a emissão. Não é ainda TimeGrid integral nem carregamento XMLTV paginado. [Matriz](docs/VALIDATION.md#painel-temporal-roku-02228).

## Fase 04 — Catálogo e metadados

Prioridade base: **P1**. Dependências de fase: 00,01,05.

**Gate de aceitação:** Home e detalhe refletem fontes reais; títulos sem disponibilidade não são apresentados como reproduzíveis.

- [ ] **HF-04-01** · `A-VALIDAR` · Unificar catálogos configurados IPTV, Xtream, Stremio e Debrid quando suportado.
  - **HF-04-01a** · `IMPLEMENTADO-NÃO-VALIDADO` integralmente: fonte única no Início/Pesquisa Android, Android TV e Roku, com conta/lista fixada; catálogo, pesquisa e vídeo não herdam a origem das legendas. Falta teste de alternância de fonte, conta removida e validação física.
  - **HF-04-01b** · `CONCLUÍDO` no contrato automatizado Roku: uma categoria M3U mista produz filas distintas por tipo e mantém ambos os conteúdos dentro dos limites; teste BrightScript com filme e série. A disposição e o foco no aparelho continuam por validar.
  - **HF-04-01c** · `CONCLUÍDO` no âmbito dos contratos automatizados: revisão/âmbito do pedido, troca ida-e-volta e verificação de fonte/configuração Roku. O teste de remoção real em emulador e a validação em aparelho continuam separados.
  - **HF-04-01d** · `PARCIAL` · Faixa de fonte e atalho de recuperação Android/TV; Roku separa estados do catálogo e rotas de TV ao vivo e Filmes e séries. CI e aceitação visual/foco por dispositivo continuam em aberto. [Matriz](docs/VALIDATION.md#experiência-da-fonte-do-catálogo)
- [ ] **HF-04-02** · `PARCIAL` · Importar filmes e séries Xtream existentes.
  - **HF-04-02a** · `IMPLEMENTADO-NÃO-VALIDADO` integralmente: recuperação Android por categoria quando «Todas» devolve vazio, com limites, deduplicação e estados parciais. Validar duas contas autorizadas num aparelho.
  - **HF-04-02b** · `IMPLEMENTADO-NÃO-VALIDADO` em aparelho: preservar consulta e categoria por tipo na recriação, ligadas à conta e perfil; recusar resultados de fontes removidas na Home e pesquisa. Faltam rotação, comando e teste de reprodução/retorno.
  - **HF-04-02c** · `IMPLEMENTADO-NÃO-VALIDADO` integralmente: Roku recupera filmes e séries de uma conta por categoria e sinaliza resultados parciais; regressão offline com duas contas aprovada. Falta leitura em aparelho e fornecedor autorizado.
  - **HF-04-02d** · `PARCIAL` · Roku recupera catálogo também após falha/expiração do pedido agregado; consulta categorias adicionais da mesma conta e reutiliza resultados recentes entre Home e catálogo. A validar com a lista real e tempos medidos na Roku. [Matriz](docs/VALIDATION.md#recuperação-do-catálogo-xtream-na-roku)
  - **HF-04-02e** · `PARCIAL` · Roku apresenta fontes diretas numa grelha de cartazes e abre uma ficha de filme/série; episódios mantêm o percurso e regresso ao cartaz. CI e ensaio real do foco/reprodução por concluir. [Ver aceitação](docs/VALIDATION.md#catálogo-cinema-das-listas-roku)
- [ ] **HF-04-03** · `PARCIAL` · Eliminar catálogo padrão enganador; distinguir descoberta de disponibilidade.
  - **HF-04-03a** · P1 · `CONCLUÍDO` · Corrigir o destaque mobile de catálogos exclusivamente de metadados. A captura do APK de `e1388b3` mostrava «Ver» antes de verificar fontes. A ação passou a abrir os detalhes em `06fdd07`. Depende da distinção entre metadados e fontes de reprodução em HF-04-01. O emulador confirmou catálogo de metadados, erro de fornecedor e reprodução de um ficheiro H.264. [Evidência](docs/VALIDATION.md)
  - **HF-04-03b** · `CONCLUÍDO` no âmbito do contrato Roku offline: distinguir falta de add-ons, falta de suporte, resposta parcial e resposta vazia válida. Evidência nas duas suites de pesquisa; a validação com fornecedores reais permanece no gate da fase.
- [ ] **HF-04-04** · `A-VALIDAR` · Deduplicar IDs e metadados sem fundir edições incompatíveis.
- [ ] **HF-04-05** · `A-VALIDAR` · Enriquecer metadados por APIs licenciadas.
- [ ] **HF-04-06** · `A-VALIDAR` · Sinopses e géneros em português.
- [ ] **HF-04-07** · `A-VALIDAR` · Elenco com fotografias e filmografia.
- [ ] **HF-04-08** · `A-VALIDAR` · Pesquisa por ator, realizador, género, ano, idioma e classificação.
- [ ] **HF-04-09** · `A-VALIDAR` · Temporadas em separadores e episódios.
  - **HF-04-09a** · `CONCLUÍDO` no âmbito da normalização de episódios Android: listas agrupadas/planas, ordem, especiais, IDs de conta, resposta inválida versus vazio; testes JVM de contrato executados. Seleção com comando e hardware continua por validar.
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
  - **HF-05-14a** · `CONCLUÍDO` no contrato da seleção Roku: mudança de ordem da query, porta padrão ou rotação de palavra-passe não altera a identidade da conta; utilizador e caminho diferentes são separados. A migração é exata; falta validar a substituição da conta na interface e firmware.
- [ ] **HF-05-15** · `PARCIAL` · Stremio behaviorHints filename e bytes.
- [ ] **HF-05-16** · `A-VALIDAR` · Validar manifest, stream, meta, catalog, subtitles e negociação de capacidades.
- [ ] **HF-05-17** · `A-VALIDAR` · Configurações customizadas de add-ons sem regressão por URLs parametrizados.

## Fase 06 — Smart Subtitles e áudio

Prioridade base: **P1**. Dependências de fase: 02,05.

**Gate de aceitação:** Faixas e legendas correspondem à versão, respeitam preferências e recuperam de incompatibilidades.

- [ ] **HF-06-01** · `A-VALIDAR` · Pesquisa automática por ID, nome e versão.
- [ ] **HF-06-02** · `A-VALIDAR` · Legendas incorporadas e externas.
  - **HF-06-02a** · `IMPLEMENTADO-NÃO-VALIDADO` integralmente: recurso à integração OpenSubtitles quando as fontes configuradas não devolvem legendas adequadas, sem alterar a política do catálogo ou da reprodução. Correspondência real sujeita ao título/episódio e versão.
  - **HF-06-02b** · `CONCLUÍDO` no âmbito automatizado: procurar variante preferida ainda ausente e preservar alternativas existentes; testes Kotlin e BrightScript com PT-PT, português genérico, inglês e falha do recurso. Uso com fornecedores reais e edição/episódio seguem pendentes.
- [ ] **HF-06-03** · `A-VALIDAR` · SRT, WebVTT e formatos adicionais por plataforma.
- [ ] **HF-06-04** · `A-VALIDAR` · Normalizar encoding, idioma e variante.
- [ ] **HF-06-05** · `PARCIAL` · Atraso, tamanho, cor, fundo e posição.
- [ ] **HF-06-06** · `PARCIAL` · Preferências áudio/legendas por título em Roku e Android.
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
- [ ] **HF-07-03** · `PARCIAL` · Continuar a ver.
- [ ] **HF-07-04** · `A-VALIDAR` · Histórico completo e limpeza seletiva.
- [ ] **HF-07-05** · `A-VALIDAR` · Marcação de filmes, episódios e temporadas vistos.
- [ ] **HF-07-06** · `PARCIAL` · Coleções e listas personalizadas.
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
- [ ] **HF-08-09** · `PARCIAL` · Backup automático cifrado e restauro.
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
- [ ] **HF-10-02** · `IMPLEMENTADO-NÃO-VALIDADO` · Logotipo original e variantes.
- [ ] **HF-10-03** · `IMPLEMENTADO-NÃO-VALIDADO` · Ícone adaptativo Android e ícone Roku.
- [ ] **HF-10-04** · `IMPLEMENTADO-NÃO-VALIDADO` · Animação de logotipo e splash.
- [ ] **HF-10-05** · `PARCIAL` · Paleta, tipografia e iconografia.
- [ ] **HF-10-06** · `PARCIAL` · Design tokens e componentes reutilizáveis.
- [ ] **HF-10-07** · `PARCIAL` · Temas premium e contrastes.
- [ ] **HF-10-08** · `PARCIAL` · Identidade sonora opcional licenciada.
- [ ] **HF-10-09** · `PARCIAL` · Motion guidelines e reduced motion.
  - **HF-10-09b** · `PARCIAL` · Sala HJ: duas camadas de arte na Home, dissolução com atraso limitado, menu e ficha animados pelo foco. Contrato rejeita arte atrasada/conta trocada. Medição de fluidez e contraste ainda pendente na Roku física.
  - **HF-10-09c** · `PARCIAL` · Roku: Estúdio de Definições com secções, valores separados, contexto por ação, foco D-pad e arte própria. BrighterScript e contrato local; falta confirmar comandos e tipografia no aparelho.
  - **HF-10-09d** · `PARCIAL` · Sessão da Noite: Início e fichas Roku com arte real, cartões panorâmicos e título editorial; escolha exata de fonte e regresso mantidos. Validação estática aprovada, mas não passou na revisão visual das fotografias do proprietário. Substituída por HF-10-09e.
  - **HF-10-09e** · `PARCIAL` · Início Roku com destaque dividido, filas verticais e nomes de apresentação separados do fornecedor; ficha Xtream com lista exclusiva de episódios. Sem promoção e sem selo visual antes de execução em TV.
  - Home Roku: atualização de progresso e catálogo não reinicia a animação do mesmo título. Política de movimento coberta no interpretador; inspeção da animação em aparelho pendente.
- [ ] **HF-10-10** · `PARCIAL` · Assets 4K/TV, banner e tamanhos exigidos pela plataforma.
- [ ] **HF-10-11** · `PARCIAL` · Documentar design system e licenças dos assets.
- [ ] **HF-10-12** · `PARCIAL` · Auditar referências visuais fornecidas sem copiar indiscriminadamente.

## Fase 11 — UI/UX Android mobile e tablet

Prioridade base: **P1**. Dependências de fase: 04,10.

**Gate de aceitação:** Fluxos principais testados em ecrãs pequenos, grandes, landscape e acessibilidade, sem sobreposição do sistema.

- [ ] **HF-11-01** · `PARCIAL` · Home cinematográfica com fontes reais e destaque em português.
- [ ] **HF-11-02** · `A-VALIDAR` · Carrosséis inteligentes e transição cartaz-detalhe.
- [ ] **HF-11-03** · `PARCIAL` · Detalhes filmes, séries e temporadas.
  - **HF-11-03a** · `IMPLEMENTADO-NÃO-VALIDADO` · Ficha Android de séries por add-ons: filtros, contagem, páginas, estado restaurável e atualização incremental. [Matriz](docs/VALIDATION.md#temporadas-e-episódios-cinema-android).
- [ ] **HF-11-04** · `PARCIAL` · Redesign TV ao vivo e leitor.
  - **HF-11-04a** · `PARCIAL` · Entrada direta «TV ao vivo» e ecrã Cinema com fontes, canais e painel do guia no foco. Zapping/guia com vídeo permanecem critérios separados, sem aceite físico.
- [ ] **HF-11-05** · `PARCIAL` · Pesquisa, biblioteca e transferências.
  - **HF-11-05a** · `CONCLUÍDO` no âmbito do filtro Roku sobre o snapshot: Todos/Filmes/Séries sem novos pedidos e estado vazio distinto, com regressão executada.
  - **HF-11-05b** · `IMPLEMENTADO-NÃO-VALIDADO` em aparelho: ações visíveis de filtro e repetição, recentes associados à lista apresentada e foco explícito entre teclado, barra e cartazes.
  - **HF-11-05c** · `PARCIAL` · Contagens e filtro por perfil no Android; tipo explícito, pesquisa tolerante a acentos e edição/limpeza no catálogo direto Roku. Aguardar CI do lote e experiência Roku em aparelho.
- [ ] **HF-11-06** · `A-VALIDAR` · Definições e gestão de fontes.
- [ ] **HF-11-07** · `A-VALIDAR` · Onboarding e emparelhamento.
- [ ] **HF-11-08** · `PARCIAL` · Estados vazios, loading, skeleton e erros recuperáveis.
- [ ] **HF-11-09** · `PARCIAL` · Microinterações, feedback háptico e animações.
- [ ] **HF-11-10** · `A-VALIDAR` · Profundidade e efeitos 3D seletivos.
- [ ] **HF-11-11** · `PARCIAL` · Layouts tablet e landscape próprios.
- [ ] **HF-11-12** · `PARCIAL` · Edge-to-edge e insets corretos.
- [ ] **HF-11-13** · `PARCIAL` · Navegação acessível, TalkBack e fontes grandes.
- [ ] **HF-11-14** · `PARCIAL` · Reduced motion e desempenho em equipamentos modestos.
- [ ] **HF-11-15** · `PARCIAL` · Listas com diff incremental e estado restaurável.

## Fase 12 — Android TV e Roku Next Generation

Prioridade base: **P1**. Dependências de fase: 02,04,10.

**Gate de aceitação:** D-pad percorre todos os fluxos, foco recupera corretamente e não há cortes nem regressões no hardware-alvo.

- [ ] **HF-12-01** · `PARCIAL` · Layout próprio de TV, overscan e 4K assets.
- [ ] **HF-12-02** · `PARCIAL` · D-pad completo, foco e animações de foco.
  - **HF-12-02a** · `PARCIAL` · Roku Cinema: Home com rail recolhido/expandido, foco explícito por zona, destaque a fundir-se com as filas e distinção de capa vs fundo horizontal. Confirmar dimensões, primeiro foco, retorno e modo sem movimento num televisor. [Ver matriz](docs/VALIDATION.md#home-cinema-roku--rail-e-palco-editorial)
  - **HF-12-02b** · `PARCIAL` · Filmes e Séries no primeiro nível Roku, com filtros por tipo sobre a fonte escolhida, fora das categorias obrigatórias. [Aceitação](docs/VALIDATION.md#filmes-séries-e-tv-ao-vivo-no-primeiro-nível)
- [ ] **HF-12-03** · `PARCIAL` · Memorizar posição e filtros ao regressar.
  - Home Roku: restaurar pelo identificador do catálogo em vez do nome visível e não escolher entre correspondências ambíguas no cache antigo. Os casos de lógica estão em `CinemaShelfTest.brs`; validar SceneGraph e comando em aparelho antes de concluir.
  - **HF-12-03a** · `IMPLEMENTADO-NÃO-VALIDADO` em aparelho: Pesquisa Roku conserva resultado e foco ao voltar dos Detalhes; guarda o filtro por perfil ao reabrir. Falta a matriz com comando real.
  - **HF-12-03b** · `IMPLEMENTADO-NÃO-VALIDADO` integralmente: Android Xtream repõe cartaz e filtros no regresso e na recriação, condicionado à conta e ao perfil; cenário mobile acrescentado ao CI, comando e hardware por verificar.
  - **HF-12-03c** · `IMPLEMENTADO-NÃO-VALIDADO` em aparelho: ao voltar de episódios Roku, recuperar página e índice da série; cancelar consulta quando a seleção é abandonada.
  - **HF-12-03d** · `PARCIAL` · Âncora Android composta por origem, consulta, filtro e identidade do cartaz; testa o contrato e planeia aceitação da posição e foco em catálogos longos.
- [ ] **HF-12-04** · `PARCIAL` · Carrosséis e menu lateral.
  - **HF-12-04a** · `IMPLEMENTADO-NÃO-VALIDADO` · Destinos Filmes/Séries Android TV/mobile respeitam fonte e perfil; Home TV não reconstrói filas idênticas e mantém destaque disponível. Catálogo invalida pedidos anteriores. [Matriz](docs/VALIDATION.md#destinos-cinema-e-catálogos-android).
- [ ] **HF-12-05** · `PARCIAL` · Detalhe, temporadas e leitor para comando.
  - **HF-12-05a** · `PARCIAL` · Roku: cartaz da Home abre a ficha independente do título; Ver/Play usa o filme já carregado. Série consulta só os seus episódios. Não desvia para a grelha nem volta a ler a lista inteira. Contratos e teste físico registados na matriz. [Validação](docs/VALIDATION.md#da-home-diretamente-ao-título-roku)
  - **HF-12-05b** · `IMPLEMENTADO-NÃO-VALIDADO` · Ficha Roku por add-ons: painel do episódio focado, contagem, ordenação, proteção de tradução e histórico inválido. [Validação](docs/VALIDATION.md#ficha-de-episódios-roku-02229).
- [ ] **HF-12-06** · `PARCIAL` · Zapping e OSD.
  - **HF-12-06d** · `IMPLEMENTADO-NÃO-VALIDADO` · Android: apresentação do estado/qualidade real, progresso EPG, guia pesquisável sem novo pedido, seleção segura e saltos limitados. [Matriz](docs/VALIDATION.md#player-cinema-e-guia-android).
  - **HF-12-06a** · `PARCIAL` · Guia lateral Roku sobre a emissão, seleção independente da reprodução, janela de sete linhas e programação atual/seguinte. Job Roku de 58677f0 aprovado; foco em hardware pendente. [Matriz](docs/VALIDATION.md#guia-lateral-em-direto--roku-02225).
  - **HF-12-06b** · `PARCIAL` · OSD Cinema com estado, progresso VOD e EPG atual; detalhe temporal do canal escolhido e acesso pelo menu. Job Roku de b117860 aprovado; falta validação física. [Matriz](docs/VALIDATION.md#osd-cinema-e-guia--roku-02226).
  - **HF-12-06c** · `IMPLEMENTADO-NÃO-VALIDADO` · Pesquisa no guia com seleção por índice original, estado sem resultados e cancelamento de diálogo obsoleto; painel Cinema de opções comum. [Matriz](docs/VALIDATION.md#pesquisa-do-guia-e-menu-cinema--roku-02227).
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

- [ ] **HF-14-01** · `PARCIAL` · Emparelhamento local seguro e QR se viável.
- [ ] **HF-14-02** · `A-VALIDAR` · Comando remoto complementar.
- [ ] **HF-14-03** · `A-VALIDAR` · Pesquisa e teclado no telemóvel.
- [ ] **HF-14-04** · `A-VALIDAR` · Enviar título e continuar na TV.
- [ ] **HF-14-05** · `A-VALIDAR` · Transferir posição e fonte quando equivalente.
- [ ] **HF-14-06** · `A-VALIDAR` · Gestão remota de listas e preferências com consentimento.
- [ ] **HF-14-07** · `PARCIAL` · Descoberta de dispositivos e validação ECP por firmware.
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
- [x] **HF-16-03** · `CONCLUÍDO` · Atualização Android via canal Stable e confirmação do utilizador.
- [ ] **HF-16-04** · `PARCIAL` · Atualização Roku por mecanismo suportado; distinguir ZIP de sideload e loja.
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

## Auditoria de continuidade · 14/12/2026

A branch deste lote deriva de `ef84fa1` (Pesquisa Roku); não funde nem altera a distribuição pública. O [CI do lote anterior](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49342163114) passou as suites Roku mas falhou no empacotamento: manifesto 0.22.9 versus configuração 0.22.8. Corrigida a configuração da branch, com teste de correspondência independente adicionado. Os 278 IDs principais permanecem como no balanço acima; os novos subitens não inflam o total. Consultar a [matriz de aceitação](docs/VALIDATION.md) para separar fixture, CI e aparelho.

## Registo de evidência por tarefa

- **HF-08-04, HF-08-09, HF-14-01, HF-14-07 e HF-16-04** · Regressão P0 relatada após a 1.9.150. A tag publicada antecede a normalização Roku. `d47e2b1`, `8b0aa6f` e `e71835a` recuperam os dados de perfis secundários e distinguem os três serviços da Roku. `ceae3e6` inclui a configuração Web no sideload 0.22.8. A aceitação física e o backup automático continuam pendentes. [PR Android](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/7) · [Validação](docs/VALIDATION.md)
- **HF-08-09, HF-16-03, HF-16-05, HF-16-06, HF-16-08 e HF-16-13** · O Android 14 restaurou uma cópia v1 de teste por colagem e por ficheiro em Definições. A Stable 1.9.152 de `aa58e1a` foi publicada em `a069104` com a assinatura original. A atualização via feed público de 150 para 152 verificou o APK e preservou ambos os perfis de teste. A confirmação em aparelho físico permanece pendente para este lote. [Restauro](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135096286) · [Atualização pública](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135324321)

- **HF-16-03, HF-16-05, HF-16-06 e HF-16-13** · A Stable 1.9.150 de `47d7d36` foi publicada com o código 150 e o certificado original após migração assinada e atualização isolada. O índice e o manifesto públicos foram verificados. Em Android 14, a instalação pela app preservou os dois perfis de teste. A branch de continuidade reserva 151 para Beta e 152 para Stable. [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49120506647) · [Atualização pública](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121845458)
- **HF-04-03, HF-04-03a, HF-11-09 e HF-12-05** · `71142bd` acrescenta uma ação de recuperação nos Detalhes Android e Roku. Na Roku, a classificação de fontes separa opções pendentes, falha de consulta e ausência de fontes. Seis casos de classificação passaram no interpretador. A confirmação de foco e navegação Roku em aparelho continua pendente. [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49117440510)
- **HF-03-13 e HF-12-06** · `7538589` liga o guia Roku à gravação M3U com retenção e URL declaradas. BrighterScript e 17 casos no interpretador passaram, incluindo três verificações XMLTV com histórico recente isolado por canal. A reprodução em Roku e o arquivo Xtream continuam por validar.
- **HF-07-03, HF-07-06 e HF-12-02** · `852a03d` expõe a Biblioteca no menu Roku. As filas mostram progresso do perfil e listas pessoais. Play retoma o título na fila «Continuar a ver» e OK abre os Detalhes. BrighterScript passou. Foco, retoma e regresso após editar listas precisam de Roku físico.
- **HF-07-03, HF-11-11 e HF-12-02** · A Biblioteca Android TV de `7e57607` passou a abertura de Detalhes pelo D-pad e o regresso à ficha do título. A Pesquisa Android em paisagem de `7f048c5` passou a reposição do filtro com a ação visível. Validação em Android 14 por emulador. [Biblioteca](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49122093422) · [Pesquisa](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121245817)

Em cada PR, indicar IDs HF, SHA, ficheiros, comportamento anterior/novo, teste executado e resultado, dispositivos, riscos, rollback e dependências. O gate de fase não substitui critérios de aceitação individuais; escrevê-los antes de implementar. Ver `docs/QA.md`, `docs/HANDOVER.md` e `docs/FEATURE_MATRIX.md`.

- **HF-16-03/09/13** (P0 por prioridade do lote). O publicador e o transporte Stable associam agora a retoma a uma etiqueta específica do candidato. A validação pública depende do primeiro manifesto autenticado em `apk`; o ramo existente continua na versão 135. Ver [validação](docs/VALIDATION.md).
- **HF-11-04/12/13, HF-12-01/02/06**. Cabeçalho do leitor Android, foco do destaque na TV e miniguia Roku revistos. Validar toque e D-pad, escalas de letra, diferentes resoluções e Roku físico antes de fechar os gates de plataforma. Ver [handover](docs/HANDOVER.md).

- **HF-16-03/09**. O feed Stable publica 1.9.143 com manifesto autenticado, ficheiros legados e etiqueta do pacote. Confirmados SHA-256, certificado, resposta HTTP 206 e retoma pela etiqueta. A aceitação pela interface Android usa as referências 135 e 141. [Validação](docs/VALIDATION.md)
- **HF-02-07/08, HF-10, HF-12-01/02/05 e HF-03-09/12**. Nova abertura e catálogo Roku integrados pelo PR #2. A reconexão permanece na fonte certa. Concluídos testes direcionados de retry e guia em simuladores de lógica. Navegação e animações em Roku físico pendentes. [Handover](docs/HANDOVER.md)

- **HF-16-03/05/06/09/13** · P0. O PR #3 preserva o protocolo legado, separa o índice do manifesto corrigido e acrescenta o gate Android com a chave original. O caminho antigo continua suspenso. O percurso Stable mantém-se parcial até validação no emulador e verificação do feed público. [PR #3](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/3)
- **HF-03-09/12/22 e HF-12-02/06** · Grelha Roku orientada ao comando em `31dcbc4`. BrighterScript e seis casos da seleção temporal passaram. O ZIP de teste 0.22.7 passou a verificação de integridade. Capturas, foco e desempenho no aparelho mantêm-se pendentes. [Validação](docs/VALIDATION.md)

- **HF-03-09/12/22** · Lote complementar `045310d`. O guia consulta a programação curta Xtream para o canal focado e mantém respostas e erros isolados por lista. Fixtures e validação estática aprovadas. Catch-up e ensaio com fornecedor e hardware permanecem pendentes.

- **HF-03-09/12/22 e HF-11-04/HF-12-02** · Guia Android `15a9707` e `ef13adc`. A janela horária, os controlos e o programa em foco têm áreas próprias. A versão debug passou compilação e lint. Falta a revisão visual e do comando com dados reais em mobile e Android TV.
- **HF-16-03/09/13** · PR #3 integrado em `3207b8d` após cinco checks aprovados. O ciclo de atualização assinado é condição da publicação. [Execução de distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057479506)

- **HF-16-03/05/06/09/13** · Stable 1.9.144 pública a partir de `3207b8d`, código 144 e certificado original. Em Android 14, o ciclo 144 → 10144 passou com a origem simulada, a instalação pelo sistema e a recusa de downgrade. O feed público anuncia a 144 e mantém o índice anterior indisponível. [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057479506)
- **HF-02-06/08 e HF-06-06** · O leitor Android infere HLS pelo URI resolvido e limita a tentativa alternativa à fonte atual. A escolha de legendas por título prevalece sobre a configuração geral ao preparar a fonte. Nove testes JVM de formato, arranque e reconexão passaram. Reprodução real com legendas externas continua por verificar.

- **HF-16-03** · Aceitação em Android 14. Passaram 135 → 144 no feed público e 144 → 10144 no ambiente isolado. A entrega manual do APK original mantém a migração das versões 141 e 143. O acesso ao canal privado continua em HF-16-08. [Teste legado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49058453606)

- **HF-12-02** · O guia Android TV passou a seleção direcional de um programa da grelha e a verificação do respetivo cabeçalho, com captura em emulador 1080p. Continua parcial para os restantes percursos e hardware. [Evidência](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095/artifacts/16654060617)

- **HF-10-05/06/09, HF-11-01/03/09/11/13/14, HF-12-02/04** · Início editorial Android, Detalhes com sinopse e navegação Android TV implementados. O teste cobre mudança de título, rotação e preservação da seleção. A revisão de capturas e a distribuição integram o PR #4. [PR #4](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/4)
- **HF-11-05 e HF-08** · Biblioteca Android com filtro e ordenação por perfil. Inclui estados de carregamento, falha e ausência de resultados. Ensaio de persistência em emulador preparado.
- **HF-03-09/12/22** · A grelha Roku conserva a seleção explícita onde os horários se sobrepõem, regressa ao horário atual pelo comando e navega por janelas. Onze casos em interpretador passaram. Mantém-se em aberto a aceitação no aparelho e o catch-up do fornecedor.

- **HF-03-13** · Android reconhece gravações M3U com retenção e URL declaradas por canal. Apresenta a ação apenas para programas terminados dentro da janela. Quatro casos de gravação e oito de parsing passaram. O teste de reprodução em Android usa uma gravação sintética. Xtream e Roku continuam pendentes.
- **HF-11-11/13** · A primeira captura em paisagem mostrou os controlos do destaque fora da área visível. O ajuste junta a ação e a mudança de título na mesma fila em ecrãs largos, com alvos de 48 dp. [Diagnóstico](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49080949645/artifacts/16662273134)

- **HF-11-01/03/11/13, HF-12-02/04 e HF-19-10** · PR #4 em `ce273da`. Capturas em Android mobile e Android TV, incluindo paisagem, validação da seleção e foco direcional. Mantêm-se abertas a revisão em aparelhos, as escalas de letra e as restantes superfícies. [Capturas e resultados](docs/VALIDATION.md#lote-editorial-android-e-atalhos-do-guia-roku)

- **HF-11-13 e HF-19-03** · `4daf069` corrigiu rótulos Voltar, alvos de toque, imagens redundantes e textos pequenos. Compilação e lint local aprovados. Os ensaios TalkBack e de letra ampliada mantêm-se abertos.
- **HF-03-13 e HF-11-05** · A reprodução de gravações M3U usa a origem declarada, mantém a URL em memória e apresenta um erro específico do arquivo. Em `6ba2bc2`, o teste da Biblioteca arranca de novo após o ensaio de Definições. [Ensaio Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083144470)

- **HF-06-03/05** · `63073bb` aplica o atraso às marcações SRT e WebVTT sem alterar o texto. Dois testes JVM passaram, incluindo horário curto WebVTT, localidade árabe, preservação de configurações e limite inferior. Falta a captura da faixa externa em reprodução no Android.

- **HF-16-03/05/06/09/13 e HF-19-09/15** · Stable 1.9.146 publicada de `ce273da`. Passaram a migração 144 → 146, o ciclo isolado 146 → 10146 e a instalação 144 → 146 pela aplicação usando o feed público. Os dados dos dois perfis foram preservados. O feed mantém os ficheiros legados. Próximos códigos reservados: Beta 147 e Stable 148. [Evidências](docs/VALIDATION.md#stable-19146-publicada)
- **HF-11-09/14** · `48edcb4` respeita redução de movimento na barra de navegação. A compilação Kotlin passou. Verificação visual, TalkBack e medição de desempenho continuam pendentes.

- **HF-11-05 e HF-08** · Filtro e reposição da Biblioteca passaram em Android mobile após reinício do processo. A aceitação do conjunto inclui ainda diferentes perfis e as outras superfícies. [Evidência do filtro](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083144470/artifacts/16663222953)

- **HF-03-13** · Android 14 reproduziu a gravação M3U do programa, com a janela e o URL declarados pelo fornecedor simulado. O teste inspecionou as preferências e confirmou que não continham a URL resolvida. Mantém-se parcial para fornecedores, arquivo Xtream e Roku. [Evidência](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49084019058/artifacts/16664085063)

- **HF-01-14a** · `PARCIAL` · Prioridade P1. Os QR de ligação Stremio e Trakt são gerados no dispositivo em `360e712`. A compilação Android e o teste de leitura do código passaram. Falta confirmar a leitura e a ligação com contas de teste autorizadas. [Registo de validação](docs/VALIDATION.md#biblioteca-e-gravações-no-android)

- **HF-16-03 e HF-19-11** · O proprietário confirmou a atualização para a Stable 1.9.146 pela própria aplicação num aparelho Android físico. A evidência de campo complementa os ensaios automatizados. A distribuição Stable pelo GitHub passa a ser o fluxo normal das versões aprovadas. [Validação](docs/VALIDATION.md#stable-19146-publicada)

- **HF-04-03, HF-11-05/09/13 e HF-12-01/02** · `6690f52` separa pesquisa, filtros e resultados em composições próprias Android. Distingue falha do fornecedor, filtro vazio e resposta vazia. A revisão Roku ajusta a navegação dentro da fila e apresenta a contagem. A aceitação em emuladores segue no [CI da Pesquisa](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49087413659).
- **HF-06-03/05** · `8b5f3d5` isola o ajuste das legendas à sessão e à fonte, mantém o ponto de reprodução e acrescenta um ensaio Android com faixas SRT e WebVTT autorizadas de teste. [CI de reprodução](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49087413659)

- **HF-06-06 e HF-08** · `5d82cb0` guarda faixa e atraso por perfil. O perfil principal mantém os dados anteriores. A faixa escolhida durante a reprodução deixa a preferência geral do perfil disponível para outros títulos. O teste Android seleciona inglês num título com áudio português por omissão. [PR #5](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/5)
- **HF-02-03/04/07 e HF-06-01** · `5cf4024` cancela a resolução anterior quando o leitor muda de sessão. O resultado de legendas por ficheiro só se aplica ao vídeo e à fonte que o originaram. Falta aceitar a troca rápida no emulador.

- **HF-01-11 e HF-18** · `349763f` elimina credenciais, caminhos e parâmetros de URLs nos diagnósticos de reprodução Android. Dois casos JVM e lint passaram. O tratamento de outros pontos de diagnóstico e a revisão em dispositivo mantêm-se em aberto.

- **HF-06-03/05** · O emulador Android 14 aplicou o ajuste WebVTT e SRT e a captura comprova a faixa WebVTT no vídeo. A seleção de áudio e a revisão SRT em reprodução mantêm-se em validação. [Evidência em emulador](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49090212127/artifacts/16666800274)

- **HF-06-06** · O teste Android 14 selecionou inglês no leitor e verificou que a escolha permanece no título, com português como preferência do perfil. A etapa Roku e a validação com vários perfis permanecem abertas. [Capturas e preferências](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49092291822/artifacts/16666999438)

- **HF-11-05/11/13** · `483f321` corrige o corte da ação de reposição do filtro em paisagem e introduz uma disposição própria para telemóvel na horizontal. [Diagnóstico e capturas](docs/VALIDATION.md#pesquisa-android-e-faixas-de-reprodução)

- **HF-11-05/11/13, HF-12-01/02 e HF-06-03/05/06** · O PR #5 passou em Android mobile e TV. As capturas comprovam a recuperação da Pesquisa em paisagem, foco TV, legenda WebVTT e faixa de áudio escolhida. A integração é `60015b5` e a distribuição assinada segue no run `49113184290`. [Evidência](docs/VALIDATION.md#pesquisa-android-e-faixas-de-reprodução)

- **HF-04-03 e HF-11-05** · `08c92be` conserva resultados disponíveis e indica a resposta parcial quando algumas fontes falham. Se as fontes consultadas não devolverem títulos e outra falhar, a Pesquisa oferece nova tentativa. Compilação e lint Android e validação estática Roku passaram. [Ensaio Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49113549042)

- **HF-16-03/05/06/09/13 e HF-19-09** · A Stable 1.9.148 foi publicada de `60015b5` após migração 146 → 148 e atualização isolada aprovadas. O feed autenticado anuncia 148. A continuidade reserva Beta 149 e Stable 150. [Validação](docs/VALIDATION.md#stable-19148-publicada)

- **HF-16-03 e HF-19-09** · O ensaio 146 → 148 pelo feed público passou em Android 14 e preservou os dados dos dois perfis. A confirmação física do proprietário continua documentada para a 1.9.146. [Evidências](docs/VALIDATION.md#stable-19148-publicada)

- **HF-04-03 e HF-11-05** · O ensaio Android confirmou os estados de pesquisa parcial com títulos e consulta inconclusiva sem títulos. A confirmação do percurso Roku continua por fazer em aparelho. [Capturas Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49114147660/artifacts/16676735628)


### Lote de integridade de sincronização — 13/12/2026

- **HF-08-04/05, HF-01-15, HF-07-03, HF-19-01/10** · Implementação no código: sincronização LAN v2 obrigatória para escritas, captura do perfil principal e geração no Android, recusa de respostas cloud obsoletas nas duas plataformas, identificação cloud inicializada antes da captura LAN e limites no formato de episódios. A fixture antiga que esperava escrita v1 foi substituída por cenários negativos e positivos v2. Estados principais permanecem PARCIAL: validar o CI deste commit, firmware real, alterações concorrentes e tombstones; não contabilizar como concluídos apenas por código gravado.


### Lote de reprodução e resiliência — 13/12/2026

- **HF-08-04/05, HF-01-15, HF-19-01/10** · O commit `de018c8` passou Platform CI (Android compilação/lint/JVM, emulador mobile e TV, Roku estático), runtime Android–Roku/restauro com fixtures e sideload. [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740905) · [Runtime](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740794) · [Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740795). Mantém-se PARCIAL devido a hardware, tombstones e consistência distribuída.
- **HF-02-03/04/07/08/19/22, HF-05-10, HF-19-01** · Novo código limita e cancela sondagens Android, distingue HLS e respostas inconclusivas, reduz o risco de consumo de memória Roku com HEAD e limita o pré-aquecimento Android. Acrescentados testes unitários e fixtures BrightScript. Estados principais continuam PARCIAL até CI, reprodução em aparelhos e restantes critérios.


### Lote de programação TV ao vivo — 13/12/2026

- **HF-02-03/04/07/08/19/22, HF-05-10 e HF-19-01** · O commit `175cef67` passou Platform CI integral (Android JVM/lint/build e emuladores mobile/TV, Roku estático/fixtures) e sideload. [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49167394474) · [Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49167394539). A reprodução HLS/MP4 em equipamento físico ainda não está demonstrada.
- **HF-03-09/10/11/12, HF-11-04/08, HF-12-06, HF-19-01** · Normalização do guia curto Xtream (datas estritas, títulos base64/texto, ordenação, deduplicação, limites), cache/fila/timeout Android, atualização do OSD e indicação atual/seguinte na Roku com lacunas e sobreposições. Testes de regressão Android e Roku incluídos no CI. Estados PARCIAL mantidos até CI deste lote, fornecedor autorizado, XMLTV completo, arquivo e firmware real; o limite do corpo Roku é pós-transferência.


### Redesign Cinema (Roku) — 13/12/2026

HF-10-05/06/09, HF-11-01/03/08/09/14, HF-12-01/02/04/05: palco imersivo, menu de seis ações, tipografia/áreas editoriais, cartazes e foco/movimento, superfícies de detalhes/biblioteca/painel. Fonte: Design Blueprint e imagens do proprietário. Estados mantidos PARCIAL até capturas reais e ensaio físico. Sem alteração das permissões, versões, distribuição ou fonte de reprodução.


### Cinema — catálogo, navegação editorial e gestão (13/12/2026)

HF-11-03/05/06/08/09/13/14, HF-12-02/03/05: navegação de secções Android, estados de episódios, cartões de fontes, Biblioteca com contexto de perfil e progresso, Pesquisa e Definições Android/Roku. Smoke ampliado. Estados principais permanecem PARCIAL até CI e validação visual/física. A base d2de182 passou o job Roku (incluindo Xtream) e sideload.


### Cinema — responsividade, Guia TV e emparelhamento (13/12/2026)

HF-11-01/07/09/11/12/13/14, HF-03-09/10/11, HF-12-01/02/06: Home com controlos antes da sinopse, destaque antes dos atalhos, composição compacta em paisagem, barra de navegação específica; EPG sem blocos sobrepostos e marcação temporal; ligação Roku guiada sem código exposto na lista geral. Testes Kotlin de geometria/layout e smoke de ação real ampliados. Os estados permanecem PARCIAL/A-VALIDAR até CI integral, capturas e ensaios físicos. As falhas mobile anteriores estão documentadas, não omitidas.


### Cinema — configuração Web e estabilidade do destaque
HF-11-06/07/09/11/13/14, HF-10-05/06: portal local Roku responsivo com secções, formulários agrupados e confirmação visual de restauro; atualização do destaque mobile pelo holder atualmente associado e limpeza ao reciclar; nome bicolor. Estados mantidos até testes em execução. Recursos gráficos definitivos ainda pendentes.


### Cinema — interação e validação da Home (13/12/2026)

HF-11-01/09/11/13/14 e HF-10-09: snapshots imutáveis da Home e DiffUtil evitam rebind global ao carregar filas; destaque manual por padrão, rotação opcional nas Definições e pausa durante interação; composição compacta em retrato e controlos em linha quando cabem. CI por SHA evita cancelar a execução de uma revisão por outra. Smoke exige avanço, recuo e novo avanço reais. Base 0bd55cf falhou no smoke mobile; Android TV, JVM, lint e Roku passaram. Estados permanecem PARCIAL até confirmação em execução e capturas.


### Cinema — correção da âncora inicial da Home
HF-11-01/09/11/13: quando o destaque chega depois dos atalhos, manter o topo da lista se o utilizador ainda estiver no topo. Não reposicionar quem já desceu no catálogo. Base fec584f: Android build, JVM, lint, TV e Roku aprovados; mobile falhou na primeira apresentação do destaque. Correção ainda requer smoke em execução; estado PARCIAL.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


### Cinema — recursos de marca Android e TV
HF-10-02/03/04/05/10: símbolo, faces, wordmark e dois banners Android TV migram para Cinema. Seis PNG verificados quanto à geometria e alfa. Restam recursos Roku, verificação de regeneração e hardware; estados PARCIAL mantidos.


### Cinema — marca Roku e regeneração integral
HF-10-02/03/04/05/06/09/10/11: onze PNG Roku (ícones, splash, faces, halo, wordmark, nine-patches) alinhados aos recursos Android. Gerador Cinema com transformação inteira determinística, comparação exata dos pixels descodificados, verificação dos vetores e áudio byte a byte. Novo job de CI executa fixtures e `--check`. A revisão local com Pillow 12.3.0 produziu e verificou 30 recursos e passou quatro testes. A inspeção em equipamento e critérios visuais completos permanecem abertos; estados PARCIAL mantidos até evidência suficiente.


### Cinema — marca verificada e movimento acessível (14/12/2026)
HF-10-02/03/04 passam de PARCIAL para IMPLEMENTADO-NÃO-VALIDADO: os 27 PNG da marca e dois vetores + som (30/30 recursos) coincidiram com a regeneração local por SHA-256 de pixels/bytes no commit 315d06e, com quatro testes de geração aprovados; abertura e controlo de movimento integrados. Ainda faltam CI completo e hardware para CONCLUÍDO. HF-10-09 permanece PARCIAL: Android respeita preferências locais e sistema nos caminhos editoriais partilhados; Roku evita slide/fade de navegação em redução de movimento e abre/fecha intro com deadline e cleanup. 27 verificações Kotlin locais aprovadas (política pura). Fixture Roku prevista no CI. HF-10-10 permanece PARCIAL (sem assets 4K nativos e validação física).

## Cinema · 14/12/2026 · percurso do catálogo ao vídeo

Os 278 IDs mantêm 12 encerrados. Neste lote, dois IDs saíram de inventário para parcial e nenhum atingiu os critérios de conclusão integral. Ver [evidências](docs/VALIDATION.md) e [comparação de referências](docs/DESIGN_SYSTEM.md).

| IDs | Estado | Evidência e limite |
|---|---|---|
| HF-10-02/03 | Implementados, aguardam validação | 30 recursos regenerados, manifestos, camadas adaptativas e 16 PNG conferidos no APK. Faltam máscaras reais e avaliação no televisor. |
| HF-10-04 | Implementado, aguarda validação | Arranque, política de movimento e recuperação com substitutos de nós Roku. Faltam interrupção física, falha injetada na abertura Android e ciclo de vida no firmware Roku. |
| HF-10-05/06/07/09 | Parciais | Cor de arranque, contraste, imagem alternativa e transições. Restam temas, tipografia ampliada, leitores de ecrã e medição de fluidez em hardware. |
| HF-10-11 | Parcial | Fontes Inter e Poppins documentadas com licenças no APK. Falta inventário completo dos outros recursos. |
| HF-10-12 | A validar → parcial | Duas referências comparadas. Falta o conjunto original completo e aprovação visual nas três plataformas. |
| HF-11-15 | A validar → parcial | A fila recupera o primeiro item visível por tipo e ID com deslocamento. Falta ensaiar reciclagem extensa, rotação fora do destaque e recriação do processo. |
| HF-11-01/08/09/11/13/14, HF-12-02/03/05 | Parciais | Preservar os testes de catálogo e validar várias filas, perfis, D-pad e leitor nos equipamentos. |

HF-10-01 continua a validar. HF-10-08 e HF-10-10 permanecem parciais. Não há nova identidade sonora nem arte 4K nativa neste lote.
