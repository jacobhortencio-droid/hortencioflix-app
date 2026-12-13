# QA e critérios de aceitação

## Comandos baseline (verificar no clone)
Curador: `node --check curador/worker.js`, `node --check curador/test.mjs`, `node curador/test.mjs` (Node 22). Android: Gradle 8.7, JDK17, SDK34, `gradle :app:testDebugUnitTest :app:assembleDebug --no-daemon --stacktrace`; avaliar `:app:lintDebug`. Roku: BrighterScript com config `rootDir`, `files` e `createPackage:false` conforme Platform CI; fixar versão verificada, executar com exit code real. Não mascarar erros com `|| true`. Confirmar configuração antes de comando; não executar workflow de produção.

## Matriz de testes mínima
| Área | Casos de aceitação |
|---|---|
| Segurança | URLs privadas/redirect, payload grande, credenciais ausentes/erradas, acesso cruzado, rate limit, revogação, logs sem segredos |
| Sincronização | Android e Roku mesmo histórico; falha de leitura não escreve; concorrência, offline, relógios, tombstones, migração e perfis |
| Fontes | Xtream com filmes/séries/canais; add-on lento/inválido; quotas, expiração, ausência de fonte e recuperação |
| Playback | HLS/DASH e contentores suportados; AAC/AC3/EAC3 e codecs por modelo; falha de fonte, troca equivalente, posição, áudio/legendas, fim e próximo episódio |
| Live TV | filtros persistentes, zapping, agrupamento, EPG timezone/DST/UTF-8/Base64 e catch-up por capacidade real |
| Offline | modo avião, pausa/retoma, espaço insuficiente, Wi-Fi, expiração autorizada, integridade |
| UX | ecrãs pequenos/landscape/tablet, insets, D-pad e foco, TalkBack, contraste, fontes grandes, reduced motion, erros e loading |
| Atualização | package ID, assinatura, versionCode, manifesto, hash, falha de rede, migração e preservação dos dados |
| Performance | cold/warm start, VST, rebuffer ratio, p50/p95, memória, CPU, rede, frame time e sessões longas |

## Evidência e release gates
1. Unitários/mocks e contratos aprovados; revisão de diff e segurança.
2. Compilação debug Android e análise Roku aprovadas; reportar warnings e limitações.
3. Emulador Android mobile e Android TV: fluxos principais, screenshots, logs. Não chamar a análise estática Roku de emulador.
4. Hardware real: Android de entrada e moderno, Android TV, Roku de capacidades diferentes. Registar modelo, firmware, rede, versão e caso. Se indisponível, estado NÃO VALIDADO; não inventar resultado.
5. Release candidate: assinatura original, applicationId, versionCode, versão Roku, checksum SHA-256, SHA commit, testes, changelog e compatibilidade com instalação existente. ZIP Roku é pacote sideload quando aplicável, não necessariamente pacote certificado de loja.
6. Rollout coordenado: servidor compatível primeiro, clientes depois; avaliar reversão e migração; não publicar automaticamente devido a sucesso isolado.

## Modelo de registo por tarefa
`HF-ID | SHA | ambiente | dispositivo | comando/caso | esperado | observado | resultado | evidência | risco residual | responsável`. Usar valores reais; não preencher antecipadamente. Baselines de desempenho devem ser medidos antes de definir números-alvo. Repetir medições em condições comparáveis.

## Regressão de versões

O CI executa `python3 -m unittest discover -s scripts/tests -p 'test_release*.py'` e os testes JVM de `ReleaseManifestTest`. Os testes Python usam um certificado temporário. Os testes JVM verificam adulteração, canal errado, código anterior ou repetido e promoção atómica após falha da transferência. O APK debug usa um identificador independente e os testes de arranque instalam esse APK em emuladores novos.

Para publicar, o workflow manual confirma os códigos nos feeds públicos, verifica o APK com o certificado original, mede os pacotes e assina o envelope. A instalação entre versões stable e beta e a atualização local da Roku ainda requerem ensaios em aparelhos, com os certificados e permissões apropriados.

## Migração Android assinada

O job de referência instala 1.9.134 e atualiza para 1.9.135 com os bytes publicados. Corre num AVD novo, sem ligação de rede dentro do aparelho, e injeta preferências sintéticas de dois perfis. Valida a atividade inicial, UID e GID, preferências, histórico e progresso. Confirma que o Package Manager rejeita uma atualização com outro assinante e uma tentativa de downgrade.

O workflow público usa o mesmo teste para o candidato Stable com o APK público anterior. A branch de recuperação só é elegível com `publish=false`. A assinatura lê o keystore e a sua palavra-passe a partir de `KEYSTORE_B64` e `KEYSTORE_PASS`. A migração corre noutro job com permissões de leitura e sem segredos. O job de publicação em `main` exige também `verify-update-cycle`. O teste inicia no candidato assinado e instala uma versão de teste superior no mesmo AVD, por meio do atualizador da aplicação e do instalador Android. Verifica a retoma, o SHA-256, o certificado, a preservação dos dados e a rejeição de downgrade. A versão superior fica no executor. [Evidência Stable 1.9.144](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057479506)

No AVD mobile, a fixture H.264 usa a confirmação de modo imersivo previamente aprovada para medir a cor do fotograma sem o aviso de introdução do sistema. A definição é reposta depois do teste. O ensaio distingue catálogo sem fontes, erro de fornecedor e fonte com vídeo confirmado na superfície.

A regressão do manifesto corre no runtime Android, incluindo o envelope Stable assinado, dados inválidos, assinatura adulterada e canal incompatível. A verificação do feed público confirma `release-v2.json`, a ausência de `release.json` e o protocolo legado da 1.9.135. [Regressão Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49056626809) · [Protocolo legado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49058453606)

## Guia Android

O ensaio de guia usa uma lista M3U e horários XMLTV servidos por um servidor local com dados sintéticos. Em Android mobile e Android TV, abre a TV ao vivo pela navegação normal, confirma o carregamento do guia, captura duas janelas separadas por uma hora e regressa a «Agora». Em TV, a tecla direcional deve passar da barra para um programa e preencher o cabeçalho. A execução guarda a hierarquia acessível e as capturas dos emuladores. [Execução do guia](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059175465)

### Pesquisa e faixas Android

A validação de Pesquisa abre o ecrã pela navegação normal em mobile e Android TV. O fornecedor local devolve respostas distintas para resultados, catálogo vazio e HTTP 503. O ensaio também verifica a recuperação de um filtro vazio e, em TV, o foco ao passar do campo para os filtros com o comando. As capturas são guardadas com as hierarquias Android correspondentes.

A fixture de reprodução tem vídeo H.264, duas faixas AAC e legendas externas SRT e WebVTT. O ensaio verifica o ajuste comandado no leitor, os dois ficheiros temporários e a presença visual de legendas sobre o vídeo. A seleção de inglês tem de ficar no título, conservando português nas preferências do perfil. A série de nove testes JVM do leitor em `5cf4024` passou com lint sem erros. A troca rápida entre títulos requer ainda ensaio em runtime.
