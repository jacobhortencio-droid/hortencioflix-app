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
| HF-01-06, HF-08-04 | Workerd local via Miniflare 5.20261208.1, armazenamento KV local persistente | POST Android e Roku convergiram, dois tokens ficaram isolados e o histórico manteve-se após reinício. A desativação da rota legada devolveu 404, com os mesmos dados ainda disponíveis por Bearer. Deploy, latência e consistência da Cloudflare em produção continuam pendentes. |
| HF-01-19, HF-01-20 | [Platform CI da base](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48865399797), [Curador CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48936361120) | SDK 34, build e testes Android validados. Curador testado com Node e mocks. Limites do plano Cloudflare e deploy continuam por validar. |
| HF-01-22, HF-16-10, HF-16-11, HF-19-15 | `0610c55`, [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/workflows/platform-ci.yml) | BrighterScript fixado com lockfile npm. CI oferece APK debug e ZIP sideload com SHA-256 e manifesto de evidências. Cópias assinadas para release e teste Roku real pendentes. |
| HF-03-01, HF-03-09, HF-03-10, HF-04-02 | `669df65`, `ae8ae63`, `ParsersTest` | Origem, credenciais e portas da conta preservadas nos URLs VOD, live e EPG. O seletor cancela pedidos anteriores de catálogo. Conta Xtream real e paridade Roku por validar. |
| HF-01-15, HF-08-04, HF-08-05 | `624c7b6`, `a0bd0b4`, `node curador/test.mjs` | Ida e volta do histórico de 502 episódios. Intervalos invertidos ou parcialmente numéricos são ignorados. No Android, a admissão de pedidos e a criação inicial do token são atómicas no processo. Escritas concorrentes em KV e concordância de relógios continuam por validar. |
| HF-16-01, HF-16-05, HF-16-06 | `d287039`, build Android | O atualizador verifica package ID, versionCode e o conjunto de assinantes da instalação. O APK só fica disponível após a validação. Testes com atualização de release e manifesto autenticado pendentes. |
| HF-12-18, HF-16-06 | `origin/apk` em `92d4f5a`, `aapt` e `apksigner` do SDK 34 | O APK publicado é `com.hortencioflix.tv` 1.9.135, código 135, com certificado SHA-256 `16b673df3cac3770318df805a696998849419e876b0b3ed5c90c705f13b43e67`. O APK publicado e o APK debug local não contêm bibliotecas `.so`. Falta validação em loja e em dispositivos. |
| HF-19-01, HF-19-06, HF-19-13 | `6c8ab7d`, Gradle 8.7, Java 17, SDK 34, npm audit | 34 testes Android em 9 suites. O lint passou de 20 para zero erros, com 261 avisos. O npm audit do compilador Roku não reportou vulnerabilidades na instalação consultada. O Curador continua a ter cobertura local e CI com mocks. |
| HF-19-10 | Workflow Platform CI, matriz mobile e TV | O workflow instala o mesmo APK debug cujo SHA-256 foi verificado, confirma a atividade anunciada por cada launcher e regista arranque, crash log e captura do ecrã. Os emuladores Cloud por software não completaram o arranque. O log do executor GitHub revelou uma divergência no diretório do AVD. Foi definido um diretório comum ao `avdmanager` e ao `emulator`, reconhecido no teste local de configuração. |

O [Platform CI de `8acf61d`](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48938662479)
confirmou instalação e arranque no Android 14 em mobile (1080 × 2340) e Android TV
(1920 × 1080). O teste de TV enviou comandos D-pad e confirmou que a atividade
principal se manteve em primeiro plano. As capturas mostraram que o APK debug
consultava o canal de produção, cujo APK usa outro certificado. O verificador de
atualizações foi limitado à edição de produção. Os testes completos de reprodução,
guias, acessibilidade e hardware permanecem pendentes.

## Artefactos verificados do commit `a7b495c`

- O APK debug 1.9.116 foi descarregado novamente do CI. Confirmei SHA-256,
  alinhamento, certificado de teste, package ID `com.hortencioflix.tv` e as
  entradas dos launchers Android e Android TV. [Descarregar APK debug](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48937746922/artifacts/16600044003)
- O ZIP Roku 0.22.2 foi descarregado novamente do CI. Confirmei SHA-256,
  integridade, os scripts referenciados pelos 27 componentes e igualdade com o
  pacote gerado localmente a partir do mesmo commit. [Descarregar ZIP Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48937746922/artifacts/16601505115)

## Limites para distribuição na validação histórica

O APK debug tem o mesmo applicationId mas um certificado de teste. Para validar
uma atualização de produção é necessário um candidato assinado com o certificado
da instalação de referência. O ZIP é para instalação manual no modo de programador,
com análise do código e da estrutura do pacote. A evidência em hardware Roku,
D-pad, reprodução, EPG, fornecedores autorizados, desempenho e sincronização entre
equipamentos continua por recolher. A publicação e o rollout devem respeitar a
ordem do handover, incluindo a atualização do servidor antes de desativar a rota
legada.

A lista completa e o estado de cada tarefa estão no [Master Roadmap](../MASTER_ROADMAP.md).

## Versionamento e integração do lote seguinte

A verificação leu os manifestos Android dos 34 APK anexados às releases públicas deste repositório. O máximo observado foi **135**. O APK de `v1.9.135` também coincide byte a byte com a cópia do ramo `apk` em `92d4f5a`. [Releases públicas](https://github.com/jacobhortencio-droid/hortencioflix-app/releases)

| IDs | Código e critérios | Evidência e limites |
|---|---|---|
| HF-16-02/03/05/06/07/08/09/10/11/12/13 | `release/versions.properties`, `release/`, `scripts/release.py`, Gradle, `ReleaseManifest`, `ReleaseStaging`, `Updater` e `RokuUpdater`. Distribuir com código crescente, autenticidade do manifesto e validação de identidade, ficheiro e canal. | 34 APK históricos medidos e oito testes Python, incluindo assinatura com chaves de teste, rejeição de código regressivo, APK com identidade incorreta e ZIP alterado com a mesma versão. Atualizador Android testado com fixture RSA e recuperação de staging em JVM. Ainda é preciso publicar o primeiro manifesto assinado com a chave real e validar migração em aparelhos. |
| HF-01-03/10/19, HF-05-10, HF-08-05 | Curador reserva subpedidos iniciais e limita a expansão de históricos compactos. | Testes Node incluem respostas parciais fora da cache e estado KV intacto após HTTP 413. Limites globais, DNS rebinding, autenticação individual, revogação e escrita distribuída permanecem por validar ou implementar. |
| HF-02-03/04/19, HF-05-15 | Android e Roku usam o tamanho indicado pela fonte, com fallback para a descrição. | Testes unitários Android, análise Roku e fixture BrightScript. Resultados de bitrate e fallback em reprodução real continuam pendentes. |
| HF-03-01/02/09/11/12 | Isolamento do guia por lista e publicação atómica de XMLTV no Android. | Regressões de offset e DST, lacunas e sobreposições, mais associação de lista/guia. Catch-up, fornecedor real e Roku estão por validar. |
| HF-10-09, HF-11-01/08/12/13/14 | Estados explícitos no catálogo mobile, destaque acessível, redução de movimento e insets. | Testes do estado do catálogo e validação Android. Redesign completo e QA visual multiplataforma continuam pendentes. |

O relatório de lint de `34857d0` tinha 262 avisos e zero erros. A classificação por categoria é internacionalização (120), correção (65), desempenho (40), acessibilidade (23) e usabilidade (14). Os avisos de dependências desatualizadas indicam trabalho de verificação de dependências. Os dois possíveis leaks, os cinco avisos de interação acessível e os oito usos de locale merecem verificação com testes focados.

## Evidência do commit `e1388b399549fca20dbc4ac6bc7fc8a0bbd54619`

O Platform CI executou 48 testes Android em 12 suites sem falhas e oito testes do pipeline de distribuição. O lint do CI produziu zero erros e 266 avisos. Face a `34857d0`, surgiram seis avisos de atributos de atalhos debug usados a partir da API 25, um de overdraw e um de hierarquia redundante. Foram eliminados dois avisos de descrição de conteúdo, um de invalidação de adaptador e um de texto fixo. [Relatórios Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48972298337/artifacts/16615931844)

A compilação e os testes JVM da variante release também passaram localmente com `-PhfChannel=stable` e `-PhfChannel=beta`, sem recorrer a credenciais de produção.

| Artefacto | Versão e assinatura | SHA-256 |
|---|---|---|
| [APK Android de teste](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48972298337/artifacts/16615358120) | 1.9.137-debug, code 1, assinatura debug. O pacote `com.hortencioflix.tv.debug` instala em paralelo com a aplicação principal. | `c801e9c7babb67c2a0607d8a935104dfbbf10d291a705834d78714b97ebcea5c` |
| [ZIP Roku para sideload](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48972298337/artifacts/16615966707) | 0.22.3, sideload sem assinatura. BrighterScript sem diagnósticos. | `91f260b2cedb525cd543c6bb1d9d56318b6cbd830e8a477a90759fd6502b37c6` |

Os artefactos foram descarregados e verificados de novo. A assinatura e o alinhamento do APK passaram. O ZIP passou a verificação de integridade e é idêntico ao recriado localmente a partir do mesmo commit. Ambos incluem um manifesto de evidências com a versão, o SHA, a branch, o canal e as limitações.

Em `e1388b3`, um teste de integração em repositório Git bare local interrompeu o upload de uma release de teste após dois ficheiros. O script retomou a publicação do mesmo bundle mesmo após o avanço de `main`, preservou o commit do feed e rejeitou a substituição de um manifesto com bytes diferentes. O teste usou referências Git reais locais e uma interface simulada do GitHub Releases. A assinatura e a publicação de produção continuam pendentes. [Execução Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48972298337)

Os dois emuladores Android 14 instalaram o APK do CI e mantiveram a atividade de arranque em primeiro plano sem entradas no registo de falhas. O teste Android TV também enviou comandos direita e esquerda do D-pad. A captura mobile mostrou a barra de navegação acima dos gestos do sistema. Alguns cartazes ainda exibiam o título em vez da imagem no momento da captura. O destaque também mostrava «Ver» num catálogo de metadados antes de confirmar a disponibilidade. O próximo teste de HF-04 deve abrir a aplicação com uma fonte apenas de metadados e confirmar que o destaque não anuncia reprodução. Repetir com uma fonte configurada e confirmar acesso aos títulos que disponibiliza. [Captura mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48972298337/artifacts/16615887191) · [Captura Android TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48972298337/artifacts/16616187335)

## Próximo lote de implementação

| IDs | Critério implementado e revisão | Evidências e limites |
|---|---|---|
| HF-16-05/06/08/09/10/13, HF-19-15 | `83f8a9c`, `732cc6d`, `3f0227b`, `9c0f9f0`, `5836586`. O workflow de candidato na branch de recuperação veda a publicação. O manifesto, assinante, versões e hashes são revalidados antes da escrita no feed. Existe um ensaio de instalação sobre a referência publicada. | A reserva beta → stable, a regressão de código, os ficheiros adulterados e a retoma passaram nos 12 testes de distribuição. O Git e a assinatura temporária foram reais. A interface GitHub e os metadados APK da suíte foram simulados. O primeiro ensaio parou por indisponibilidade da palavra-passe. O ensaio posterior do candidato assinado e a migração passaram, conforme registado abaixo. [Execução candidata](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48973371860) |
| HF-01-02/05/10/15, HF-05-06/07, HF-08-05 | `4aed1e4`, `60cb8dc`. O worker preserva KV inválido e elimina reescrita após replay sem alteração. Respeita o primeiro 429 de TorBox e recusa links de reprodução fora da política HTTPS. | Node e workerd com KV local. Persistência transacional, limites por identidade, DNS rebinding e serviço TorBox real por verificar. |
| HF-02-01/04/07/08, HF-18-01/03 | `34183fb`, `59651d6`, `9285a02`. Seleção de alternativas isolada, recuperação de candidatos ultrapassados, posição preservada em Roku e reconexão cancelável com intervalos crescentes em Android. O log local identifica a primeira imagem renderizada por tentativa. | Testes JVM de ordem, backoff e associação do fotograma à tentativa. Dez cenários de fallback correram no intérprete BrightScript. A medição de primeira imagem começa ao entregar a fonte ao Media3. Faltam comparações de desempenho e resultados em Roku real. |
| HF-04-03/03a/13 | `cfb2450`, `06fdd07`, `9e6ef88`, `19775a7`. Home e pesquisa encaminham títulos de metadados para detalhes. Os detalhes distinguem consulta incompleta, em curso, fonte elegível e ausência de fontes. A cache Android inclui a configuração das fontes. | Testes JVM de estados e isolamento da cache. Cinco cenários de disponibilidade correram no intérprete BrightScript. O hardware Roku e os catálogos reais ainda exigem ensaio. |
| HF-03-05/19 | `3f4985f`. Android guarda o filtro de tipo por lista e repõe o país depois de carregar canais. Mantém leitura da preferência antiga e a lista de favoritos à parte. | A aceitação requer reabrir duas listas, alternar país e tipo e verificar a restauração sem afetar XMLTV. |
| HF-10-02/03/04/05/06/07/08/09/10/11, HF-12-01/02/04/19 | `a69025c`, `f775f77`, `c4ffcdc`. Identidade, ícones, aberturas e foco direcional Roku. Android lê as preferências de movimento e usa a abertura estática quando o aparelho não autoriza essa leitura. | Regeneração de assets verificada e BrighterScript sem diagnósticos. A inspeção de assets não substitui ensaios de navegação, imagem e áudio em Roku. [Identidade e licenças](BRAND_IDENTITY.md) |
| HF-19-06 | `b01c02c`. Recursos de atalhos para API 25 e hierarquia do aviso simplificada. | Zero erros e 252 avisos no teste local isolado do ajuste. [Triagem de lint](AUDIT.md#triagem-de-android-lint-no-lote-seguinte) |

A verificação intermédia de `c4ffcdc` executou 62 testes Android em 15 suites, com zero falhas e zero erros de lint. As capturas Android 14 confirmaram a identidade nova no Início de mobile e TV. No mobile só aparece «Ver detalhes» no destaque de metadados. A barra inferior mantém-se acima dos gestos do sistema e alguns cartazes continuam com texto de fallback enquanto as imagens estão indisponíveis. Na TV, os comandos D-pad mantiveram a app em primeiro plano. [Mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48974158817/artifacts/16617055529) · [Android TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48974158817/artifacts/16616034591)

O ZIP Roku 0.22.4 de `607911f` passou o BrighterScript, a integridade do ZIP e uma comparação byte a byte com o pacote recriado localmente. SHA-256 `37bca074440af850892b9f1a7e8a7c92049d0d0f2398f974adfca68cd2ce9f6e`. [ZIP Roku para sideload](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48974552953/artifacts/16616802152)

O ensaio histórico passou em Android 14 no commit `607911f`. Os APK publicados 1.9.134 e 1.9.135 tinham o mesmo certificado original. O Package Manager atualizou a instalação existente e conservou UID/GID, preferências, pesquisa, histórico e progresso de dois perfis. Depois da atualização, recusou reinstalar a 1.9.134 como downgrade. Antes da atualização, recusou a compilação com certificado de teste. Dois erros do próprio verificador na seleção do launcher e na escrita do relatório foram corrigidos. [Relatório de migração histórica](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48974552961/artifacts/16616792601)

A compilação Android de `607911fb0c6fc0af82e6bb604654083784ff1811` passou 62 testes JVM, 21 testes Python de distribuição/migração e lint com zero erros e 244 avisos. O APK de teste é 1.9.137-debug, código 1, `com.hortencioflix.tv.debug` e assinatura debug. A validação independente do ficheiro descarregado confirmou assinatura, alinhamento e SHA-256 `e3b4d425a9dc98d253d0e9c71bd44e158680354017c4322587ebd36536a75202`. [APK Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48974552953/artifacts/16617240428) · [Relatórios](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48974552953/artifacts/16617070790)

## Retoma em 7fdbb4f

O HEAD remoto de início era `7fdbb4f`. Foram recuperadas as alterações de documentação preservadas localmente e mantidos os três commits remotos encontrados após `607911f`. A execução `48978556781` assinou 1.9.137 Stable sem publicar. A descarga e a revalidação independente confirmaram manifesto RSA, APK e ZIP, versões e hashes. A migração confirmou o certificado original, a recusa de assinatura alheia e de downgrade e a conservação das preferências sintéticas de dois perfis. O proprietário reportou a instalação em aparelho físico. [Candidato histórico](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48978556781/artifacts/16618621164) · [Migração](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48978556781/artifacts/16618348677)

A captura `catalog/last-player.png` do run `48981816191` já mostrava o vídeo. A mensagem do Android «Viewing full screen» cobria a superfície e escurecia o verde abaixo do limiar. O teste passa a confirmar previamente o tutorial no AVD e repõe a definição ao sair. O limiar de cor manteve-se. [Captura anterior](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48981816191/artifacts/16620830045)

O Android TV ganhou destaque panorâmico com foco explícito e o mesmo destino de detalhes, sem apresentar o título como reproduzível. A direção utiliza a marca e capturas anteriores do próprio projeto. Não foram recuperados modelos visuais externos do proprietário para esta comparação. [Design e licenças](BRAND_IDENTITY.md)

| IDs | Alterações da retoma | Critério e limites |
|---|---|---|
| HF-03-07/08 | `89d422d` dá acesso ao último canal a partir do leitor Android ou Roku. Android cancela decisões de sintonia anteriores e só aceita a atualização EPG da tentativa vigente. | A alternância não grava um canal intermédio quando o mesmo canal é repetido. Medições de zapping e validação com fontes reais continuam pendentes. |
| HF-11-01, HF-12-01/02/03 | `0d1ef3c` introduz destaque próprio para Android TV. Usa o destino de detalhes existente e conserva o menu e filas já configuradas. | Requer verificar foco por comando, largura, legibilidade e contraste em condições reais. |
| HF-16-02/03/05/06/08/09/13 | `84505e1`, `89d422d` e `65abb82` rejeitam beta no workflow público, reservam códigos acima da 137 instalada e tornam o download retomável por intervalo HTTP. | HTTP 206 exige o intervalo completo esperado. HTTP 200 reinicia a transferência. O hash é validado sobre o ficheiro inteiro antes de preparar a instalação e o APK anteriormente verificado é preservado. A beta necessita de serviço de distribuição com acesso privado efetivo. |

HF-04-03a passou em Android 14 no run `49005503875`. O cenário confirmou o destaque com ação «Ver detalhes», ausência de fontes, resposta HTTP 503 como consulta inconclusiva e renderização efetiva do H.264 autorizado. A prova usa os pixels da superfície de reprodução, com o mesmo limiar original. Android TV passou o ensaio de arranque na mesma execução. A fase de catálogo permanece parcial nas restantes tarefas e plataformas. [Capturas e relatórios da fixture](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49005503875/artifacts/16629787969)

A nova retoma de APK passou cinco testes JVM direcionados, incluindo três cenários HTTP simulados com OkHttp e dois cenários de manifesto/staging. O sideload Roku 0.22.5 passou BrighterScript e a verificação de integridade. O ZIP do PR tem SHA-256 `ac17bd21bc27ed8a455cefc09477bcc03f9154ed2e2488c540004138779e582d` e é idêntico ao recompilado localmente. [ZIP Roku 0.22.5](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006007476/artifacts/16630232605)

A captura direcional Android TV em `0d1ef3c` mostra que o foco passou do menu ao destaque com o D-pad, com título, sinopse, ação e arte visíveis. A composição ocupa quase toda a largura quando focada. A margem de segurança em TVs com overscan e o desempenho em hardware de entrada continuam por testar. [Captura Android TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49005816087/artifacts/16630865759)

O pacote candidato Stable 1.9.139 do commit `65abb8202650cec7a4df9ba11aca07e4ff39a724` foi descarregado e revalidado com o certificado público original, o manifesto autenticado, os metadados do APK e os SHA-256. O APK tem código 139 e SHA-256 `00df7e4ed44544fe98638d1513f4c8aa77e6683f7a01f650b57954d22c042690`. O ZIP incluído coincide com o sideload 0.22.5 validado estaticamente. [Candidato Stable](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006031770/artifacts/16630401811)

O Platform CI do PR (`ea583ad`, merge de teste para `65abb82`) passou 65 testes JVM em 16 suites, 21 testes de ferramentas de distribuição/migração e lint com zero erros e 245 avisos. Face aos 244 avisos anteriores, entrou o aviso de overdraw do fundo escuro do destaque, usado enquanto a imagem está indisponível. O APK debug é 1.9.139-debug, código 1, com SHA-256 `409cbec0d3c9104ef6620f9b27d3f3986b76114508640b930dc393f8d4445615`. [APK debug](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006007476/artifacts/16630407395) · [Relatórios](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006007476/artifacts/16630536719)

A migração Stable de `65abb82` passou em Android 14. O candidato atualizou o APK público 1.9.135 para 1.9.139, preservou UID/GID, preferências e histórico dos dois perfis de teste, recusou certificado distinto e recusou downgrade. O job `publish` foi ignorado. [Relatório de migração](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006031770/artifacts/16630866225)

Depois do primeiro ensaio verde, uma execução em `0d1ef3c` mostrou uma mensagem de aplicação sem resposta ao abrir Detalhes. Sem stack desse ANR, a causa não ficou confirmada. Em `cae19a5`, trailers passaram a criar a WebView apenas quando há pré-visualização a mostrar, com libertação no fim da atividade. O smoke passou a recolher o estado do último ANR e os eventos do Android mesmo se falhar antes de abrir o leitor. Este ajuste é posterior ao candidato assinado. [Captura da falha intermédia](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49005816087/artifacts/16629843352) · [CI do ajuste](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006852466)

O run completo do PR para `65abb82` também passou os emuladores mobile e TV. O teste Roku da seleção de canais foi executado separadamente num intérprete BrightScript com canais sintéticos. Verificou passagem do primeiro ao último canal, regresso ao canal sintonizado antes, seleção repetida e índice anterior inválido. O intérprete não testa descodificação nem receção num aparelho. [Emulador mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006007476/artifacts/16630632163) · [Emulador Android TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49006007476/artifacts/16630656340)

## Stable 141 e acesso beta privado

A compilação Stable 1.9.141, código 141, refere-se a `60c4baf841fefdc7eaf414771945964ef4fc56c3` e inclui a WebView diferida. O bundle descarregado foi verificado com `release.py validate`: identidade original do APK, certificado, manifesto, versões, SHA-256 e ZIP 0.22.5. SHA-256 do APK `8ecb45cb768825c16074821a40a8be3268e40924559fd12b2032ff0de2270b1c`. HF-16-02, HF-16-05 e HF-16-11 foram encerradas com esta evidência. [Candidato assinado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49010029364/artifacts/16632386859)

A inspeção de código para HF-16-12 encontrou apenas o nome de uma chave legada nas preferências Android. Nenhum cliente envia PAT para o GitHub. O código beta posterior, `f361dc2` e `903eedc`, cifra apenas a credencial individual com uma chave do Android Keystore e guarda-a fora das cópias de segurança e envia-a à origem HTTPS privada fixada no build. O fluxo está preparado para HTTP 206. Passaram testes de Worker, um ensaio workerd com binding R2 local e os testes JVM direcionados da variante beta. Falta provisionar a infraestrutura e ensaiar uma instalação beta assinada em aparelho. [Contrato beta](../beta/README.md)

HF-16-07 preserva agora o arquivo legado e dá acesso individual às notas de cada versão conhecida através de uma ação nas Definições. O relatório de `60c4baf` confirmou 65 testes JVM e zero erros de lint. Os avisos caíram de 245 para 242, com a remoção comprovada dos dois avisos `StaticFieldLeak` de Prefs e do acesso HEVC fora da API mínima. [Relatórios Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49010034662/artifacts/16632202134)

A migração 1.9.135 → 1.9.141 passou em Android 14, com `com.hortencioflix.tv`, assinatura original e preferências de dois perfis preservadas. O emulador recusou troca de assinante e downgrade. HF-16-06 foi encerrada. O commit candidato passou também o cenário audiovisual no emulador Android mobile e o ensaio de navegação Android TV. [Migração](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49010029364/artifacts/16631993207) · [Platform CI do candidato](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49010034662)

O workflow legado do Curador usa segredos de deploy Cloudflare no GitHub. A integração recebeu HTTP 403 ao consultar os nomes dos segredos. O ambiente local não ofereceu uma credencial Cloudflare, uma rota beta ou confirmação de permissão R2. Nenhum deploy, mudança ao Curador existente ou rotação de chaves foi feito.

### Atualizador Stable no GitHub, histórico e leitores 1.9.143

| IDs HF | Verificação | Resultado e limite |
|---|---|---|
| HF-16-03/09/13, HF-19-09 | `2b3315f` usa a etiqueta do commit dos artefactos. O publicador grava-a atomicamente com o feed e as reservas. | 13 testes de distribuição passaram com Git local, chave temporária e interface GitHub simulada. Sete testes JVM Android direcionados passaram, incluindo retoma no fallback legado 404, recusa de 403, intervalo incorreto, hash incorreto e preservação do staging autenticado. |
| HF-16-03, HF-19-09 | GitHub público, ramo `apk` em `92d4f5a`. | `version.txt` respondeu 200 com 1.9.135; `release.json` respondeu 404; o APK respondeu 206 a `Range: bytes=0-3` com `Content-Range: bytes 0-3/7490958`. A descoberta, transferência e instalação no canal público autenticado continuam dependentes do primeiro manifesto publicado. |
| HF-16-07 | `2a45bb2` reconstrói as notas pela primeira ocorrência de cada texto nas cópias de `WhatsNew.kt` nas etiquetas das 34 publicações até 135. | 13 entradas têm notas individuais, incluindo o registo de distribuição de 135. As restantes identificam a ausência de notas individuais. O arquivo guarda as 35 notas já presentes na primeira etiqueta, sem atribuir uma data de introdução sem evidência. A verificação comparou os textos com todas as etiquetas e preservou as notas completas da aplicação antiga. |
| HF-12-06, HF-19-12 | Roku 0.22.6, nova composição do OSD e miniguia. | BrighterScript e integridade ZIP passaram. A cópia descarregada é idêntica à produzida localmente, SHA-256 `a4b88b3af113c764732166beb9c303137f66b58970ccb7ebc72288533ac8e0a8`. A lógica do guia passou num interpretador com nós simulados, cobrindo emissão e vizinhos, zapping circular, fecho e fonte de canal único. Falta a revisão visual em Roku físico. [ZIP de teste](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49013450713/artifacts/16633328893) |

O Platform CI compilou o commit de integração `1979461`, cuja árvore Git é idêntica à de `2a45bb2`. A execução de distribuição foi pedida no commit `2a45bb2` com `channel=stable` e `publish=false`.

O Android 1.9.143-debug passou 67 testes JVM em 16 suites. O APK descarregado, código 1 e `com.hortencioflix.tv.debug`, contém as 42 entradas por versão e o arquivo com 35 notas. SHA-256 `21d1279633d40bfc9aece136102d0761a0719996c44662cc79a80dabfa417a81`. Lint registou zero erros e 234 avisos, face a 242 no candidato 141. Por impacto são 104 de internacionalização, 57 de correção/compatibilidade, 40 de desempenho, 20 de acessibilidade e 13 de usabilidade. Os oito avisos removidos incluem uma descrição de acessibilidade em falta e sete casos de texto fixo. Continuam em aberto o foco por teclado e os gestos sem `performClick`, a orientação bloqueada de algumas atividades, o target API e as atualizações integrais de listas. [APK debug](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49013450713/artifacts/16633019408) · [Relatórios Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49013450713/artifacts/16633239898)

O bundle assinado Stable de `2a45bb237cf91aaf7d3816f161e069d0984716b6` foi revalidado após transferência. `release.py validate` autenticou o manifesto e conferiu SHA do código, versão e checksums. O APK manteve `com.hortencioflix.tv` e o certificado originais, passou `apksigner` e `zipalign` e declara ambos os launchers. Versão 1.9.143, código 143, SHA-256 `b4cc4109737dcb4763d4d355804826b4678d17e6773aeacc6ebbd813344147db`. O ZIP é idêntico ao pacote Roku validado. [Bundle assinado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49013472365/artifacts/16633288720)

O cenário Android TV passou em emulador 1920 × 1080. Ao deslocar o foco com o D-pad, a borda superior âmbar do mesmo destaque passou de x=0–1865 para x=112–1751. A margem esquerda fica alinhada com as restantes filas e a moldura inteira permanece visível. A revisão usou as capturas reais antes e depois. Os modelos externos indicados pelo proprietário não estavam disponíveis. [Capturas Android TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49013450713/artifacts/16633507707)

A migração em Android 14 atualizou 1.9.135 para o APK Stable 1.9.143 validado acima e confirmou UID/GID, perfil ativo, preferências, pesquisa, vistos e progresso sintéticos de dois perfis. O Package Manager rejeitou um APK com outro certificado e a reinstalação da versão inferior. O job `publish` foi ignorado. Esta evidência cobre instalação e migração pelo Package Manager em emulador. [Relatório de migração](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49013472365/artifacts/16633502760)

O primeiro smoke mobile confirmou as três condições de catálogo e o primeiro fotograma H.264. O ensaio novo da barra terminou antes de recolher a sua captura: `wm size` devolveu a orientação natural (1080 × 2340), enquanto a captura do leitor tinha 2340 × 1080. O gesto programado ficou fora da área visível. Foi corrigida a conversão no script de teste; o APK assinado e os ficheiros da aplicação permanecem iguais. [Primeira execução mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49013450713/artifacts/16633906741)
