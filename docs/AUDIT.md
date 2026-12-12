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
