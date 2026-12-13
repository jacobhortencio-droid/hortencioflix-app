# Auditoria técnica — achados e dívida

Fontes: inspeções GitHub e resultados Actions registados na conversa; auditoria Gemini original em research/ (sem acesso ao código); propostas de engenharia a validar. Prioridades não são CVSS medido.

| ID | Prioridade | Achado | Estado / remediação |
|---|---|---|---|
| A01 | P0 | Erros internos e redirects podiam revelar detalhes | correção e mocks aprovados; rever produção |
| A02 | P0 | SSRF por URLs de add-ons | filtro sintático e redirects limitados; DNS rebinding ainda aberto |
| A03 | P0 | Respostas grandes e paralelismo | limites de 4 MiB addon/TorBox, 256 KiB manifest, 1 MiB sync e mapLimited=3 observados; medir orçamento total; parsing também consome RAM |
| A04 | P0 | Cache podia incluir configuração sensível no URL | SHA-256 completo na chave interna e private/no-store externo; hash não cifra; conteúdo pode conter segredo |
| A05 | P0 | Falha KV poderia apagar histórico | fail-closed e testes aprovados; concorrência não resolvida |
| A06 | P0 | Segredo sync no URL | Bearer implementado no servidor e clientes; legado disponível; build e rollout pendentes |
| A07 | P0 | Segredo de casa partilhado sem revogação | identidade por dispositivo e migração segura |
| A08 | P0 | LAN HTTP com PIN curto e transferência de segredo/credenciais | proteger emparelhamento, rate limiting, payloads e transporte |
| A09 | P0 | Credenciais TorBox/config Base64 em links | rever contrato upstream e desenhar resolução sem exposição |
| A10 | P0 | CI Android bloqueado | última configuração pacotes explícitos não validada |
| A11 | P0 | CI Roku 21 BS1067 após 8 erros removidos | externalizar scripts CDATA; validar paridade e hardware |
| A12 | P0 | Workflow produção ignora erros Roku e publica main | gates de release; não alterar pipeline sem revisão |
| A13 | P1 | PlayerActivity ~2021 e PlayerScreen ~2489 linhas | extrair componentes com testes sem regressão |
| A14 | P1 | Catálogo sem fonte e Xtream filmes/séries não apresentados (relato histórico) | reproduzir no repo atual com fixture autorizada |
| A15 | P1 | Sincronização Stremio falha (relato histórico) | diagnosticar contrato e mensagens reais |
| A16 | P1 | Filtros, zapping, legendas e navegação TV (feedback histórico) | reproduzir; comparar funcionalidades já presentes |
| A17 | P1 | Identidade/UI rejeitadas e insets mobile (feedback histórico) | revisão visual e design system original |
| A18 | P0 | Atualização pode instalar package/assinatura incorretos | verificar applicationId e certificado de cada artefacto; não misturar repos antigos |
| A19 | P1 | Dependências e APIs desatualizadas (baseline histórico) | verificar releases, licenças, compatibilidade e upgrade incremental |
| A20 | P1 | Capacidade Roku difere por modelo, codec, áudio e OS | matriz de hardware e fixtures reais; não assumir transcoding disponível |
| A21 | P1 | KV eventual consistency e limites de escrita | teste concorrência; ADR armazenamento e migração |
| A22 | P1 | EPG Xtream inconsistente, duração e timezone | normalizar sem inventar sete dias de arquivo |
| A23 | P1 | Ausência de evidência de QoE e budgets | baseline, telemetria consentida e redigida |
| A24 | P0 | Testes reais e compilação final não confirmados | gates QA e relatório de evidências |
| A25 | P1 | Potencial regressão add-ons com query/fragment rejeitados | fixtures de URLs legítimos e política segura |
| A26 | P1 | CORS Authorization e redirects Roku não validados | testes browser/native quando aplicáveis; confirmar APIs Roku |
| A27 | P1 | CloudSync running volátil com check/set não atómico | rever concorrência Android, mutex/atomic e teste |
| A28 | P1 | Versão BrighterScript flutuante e lint não bloqueante | fixar versões comprovadas, validar warnings relevantes |

A auditoria original propõe também conformidade de lojas, upgrades Media3/Compose, Engage, ECP, DO, D1 e Watch Party. Não converter recomendações em defeitos confirmados sem inspeção e critérios aplicáveis.

## Triagem de Android Lint no lote seguinte

A coluna de 266 avisos vem do CI de `e1388b3`. A análise local isolada de `b01c02c` usou o mesmo projeto e filtros. As categorias desta tabela são aplicadas por identificador da regra aos três relatórios.

| Área | `34857d0` CI | `e1388b3` CI | `b01c02c` local | Regras |
|---|---:|---:|---:|---|
| Internacionalização | 123 | 122 | 122 | HardcodedText, SetTextI18n, DefaultLocale |
| Compatibilidade e correção | 63 | 69 | 56 | Autofill, DiscouragedApi, GradleDependency, InlinedApi, ObsoleteSdkInt, OldTargetApi, UnusedAttribute |
| Desempenho e hierarquia | 38 | 39 | 38 | DisableBaselineAlignment, NestedWeights, NotifyDataSetChanged, Overdraw, StaticFieldLeak, UnusedResources, UselessParent |
| Acessibilidade | 23 | 21 | 21 | ClickableViewAccessibility, ContentDescription, KeyboardInaccessibleWidget |
| Apresentação | 15 | 15 | 15 | IconDensities, IconDipSize, IconMissingDensityFolder, InconsistentLayout, RtlSymmetry, SmallSp |
| Total | 262 | 266 | 252 | Zero erros nos três relatórios. |

Entre os dois CI entraram seis avisos de atributos dos atalhos debug, um de overdraw e um de hierarquia redundante. Saíram dois avisos de descrições de conteúdo, um de atualização global de adaptador e um de texto fixo. `b01c02c` colocou os atalhos Android de ambas as variantes em recursos API 25 e eliminou o contentor desnecessário do aviso de catálogo, preservando margens e alvos de toque. A ausência de `OldTargetApi` no relatório local resulta da diferença do ambiente de lint, sem alteração a `targetSdk`. O fundo de cor do destaque continua a ser usado antes do carregamento do cartaz e mantém o contraste do scrim. Priorizar os avisos de foco e gestos, as restrições de API e a revisão de dependências nos lotes dos ecrãs correspondentes. [Relatório CI de referência](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48972298337/artifacts/16615931844)

### Prioridade dos 245 avisos de referência

- **Alta, 8 ocorrências.** Contexto retido por singleton (2), uso de API acima do mínimo (1) e acesso por toque ou comando (5). A compilação Stable 141 tipa o contexto de preferências como Application e condiciona o perfil HEVC HDR à API 24. Os cinco pontos de interação mantêm-se para validação em TalkBack e D-pad.
- **Média, 82 ocorrências.** Desempenho e atualização de listas (30), dependências e target (14), descrição ou legibilidade de controlos (21), autofill (5), uso desencorajado de API (4) e locale implícito (8). Uma sugestão de atualização de dependência, por si só, não demonstra uma falha de segurança.
- **Baixa, 155 ocorrências.** Texto, direção de escrita, recursos e qualificadores de apresentação. A classificação não altera a severidade do Lint. O relatório de referência tem zero erros. [Relatório de referência](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006852466/artifacts/16630956954)
