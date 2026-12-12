# Validação da recuperação em 12/12/2026

A recuperação parte de `ebe4e74b13501142e4c1cc17d12ecd8c95fba219`.
O ramo principal observado era `fa47ef077223f9fe1a6f5d9cf533aefb5c882a4a`.
O clone inicial estava limpo. A branch de trabalho é `security/hortencioflix-recovery`.

| IDs | Evidência | Resultado e limite |
|---|---|---|
| HF-00-01 | `git ls-remote`, `git status --short --branch`, `git log`, `git diff --stat origin/main...origin/security/phase-01-worker-hardening` | 23 commits à frente de main na base da recuperação e 10 ficheiros alterados. |
| HF-00-02, HF-01-21, HF-12-13, HF-12-14 | `c35f455`, BrighterScript 0.73.9 executado antes e depois | 21 erros BS1067 na base, zero diagnósticos após extração de 13 scripts. Conteúdo dos scripts equivalente após remoção da indentação XML, interfaces e filhos preservados. Validação em aparelho pendente. |
| HF-00-03, HF-00-04, HF-00-08, HF-00-09 | [Matriz](FEATURE_MATRIX.md), [arquitetura](../ARCHITECTURE.md), [pesquisa](RESEARCH.md), [handover](HANDOVER.md) | Inventário por área, versões de referência e cruzamento com o roadmap original. A pesquisa não tinha acesso ao código. A auditoria completa de licenças e aceite por funcionalidade está pendente. |
| HF-01-08 | `ae17970`, testes Node, Chromium 156 contra Worker local com KV simulado | Preflight OPTIONS, escrita POST com Bearer, leitura GET e 401 sem credencial. Redirecionamentos do cliente Roku em hardware pendentes. |
| HF-01-19, HF-01-20 | [Platform CI da base](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48865399797), [Curador CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48936361120) | SDK 34, build e testes Android validados. Curador testado com Node e mocks. Limites do plano Cloudflare e deploy continuam por validar. |
| HF-01-22, HF-16-10, HF-16-11, HF-19-15 | `0610c55`, [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/workflows/platform-ci.yml) | BrighterScript fixado com lockfile npm. CI oferece APK debug e ZIP sideload com SHA-256 e manifesto de evidências. Cópias assinadas para release e teste Roku real pendentes. |
| HF-03-01, HF-03-09, HF-03-10, HF-04-02 | `669df65`, `ae8ae63`, `ParsersTest` | Origem, credenciais e portas da conta preservadas nos URLs VOD, live e EPG. O seletor cancela pedidos anteriores de catálogo. Conta Xtream real e paridade Roku por validar. |
| HF-08-04, HF-08-05 | `624c7b6`, `node curador/test.mjs` | Ida e volta do histórico de 502 episódios. Intervalos invertidos ou parcialmente numéricos são ignorados. Escritas concorrentes em KV e concordância de relógios continuam por validar. |
| HF-16-01, HF-16-05, HF-16-06 | `d287039`, build Android | O atualizador verifica package ID, versionCode e o conjunto de assinantes da instalação. O APK só fica disponível após a validação. Testes com atualização de release e manifesto autenticado pendentes. |

## Limites para distribuição

O APK debug tem o mesmo applicationId mas um certificado de teste. Para validar
uma atualização de produção é necessário um candidato assinado com o certificado
da instalação de referência. O ZIP é para instalação manual no modo de programador,
com análise do código e da estrutura do pacote. A evidência em hardware Roku,
D-pad, reprodução, EPG, fornecedores autorizados, desempenho e sincronização entre
equipamentos continua por recolher. A publicação e o rollout devem respeitar a
ordem do handover, incluindo a atualização do servidor antes de desativar a rota
legada.

A lista completa e o estado de cada tarefa estão no [Master Roadmap](../MASTER_ROADMAP.md).
