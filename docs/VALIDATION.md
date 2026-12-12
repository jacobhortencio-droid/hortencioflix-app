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


## Retoma do Master Roadmap: catálogo, leitor e desenho Roku

A referência auditada foi `7fdbb4f`, na branch `security/hortencioflix-recovery`.
O [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48981816191)
aprovou Android (compilação/testes), pacote Roku e arranque no emulador Android TV.
A [verificação do Curador](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48981816228)
também passou. A validação mobile confirmou os estados apenas metadados e fonte
indisponível, mas falhou na asserção visual do leitor.

| IDs | Implementação identificada | Validação ainda necessária |
|---|---|---|
| HF-02-07/08 | `b5b142f`: recuperação Roku isolada por conteúdo; `9285a02`: reconexão Android limitada, com backoff e cancelamento. | Testar mudança de fonte, retoma e perda de rede em reprodução. |
| HF-03-05 | `3f4985f`: restauração dos filtros IPTV Android por lista. | Voltar do leitor, reabrir a app e trocar de lista; validar paridade Roku. |
| HF-04-03, HF-19-02/10 | `9e6ef88`, `19775a7`, `248db62`: separar falha de fornecedor de resultado vazio, limitar cache à configuração ativa e percorrer o catálogo no emulador. | Aprovar a asserção visual completa numa nova execução e testar uma fonte autorizada real. |
| HF-12-01/02 | `c4ffcdc`: destaque e foco direcional da página inicial Roku; `e4dbde4`: versão 0.22.4. | Verificar navegação por comando e reprodução no Roku físico. |

O [artefacto mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48981816191/artifacts/16620830045)
tem a atividade do leitor em primeiro plano e uma captura com o vídeo verde
escurecido pelo aviso do Android «Viewing full screen». O HTML do CI também
regista os pedidos bem-sucedidos pelo MP4 local. A correção configura e verifica
a confirmação de modo imersivo apenas no emulador descartável e restaura o
valor ao sair, mesmo em caso de falha. O teste continua a exigir o leitor em
primeiro plano e fotogramas verdes com o limiar original. Sem edição do leitor,
sem assinatura ou publicação e sem aceite em hardware nesta etapa.

A [reexecução mobile do commit 7d13e1f](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48985458566)
falhou antes do leitor: o [artefacto](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48985458566/artifacts/16621482381)
mostra o diálogo de app sem resposta no XML, depois de tocar em «Ver detalhes».
A causa do ANR não está determinada. O smoke recolhe agora a captura, log e
último ANR nesse ponto, não aceita o diálogo e prepara modo imersivo só no leitor.

HF-03-05/19, HF-12-03: o Android passa a manter a escolha de país em memória
se o filtro estiver temporariamente indisponível, reaplicando-a assim que o
país voltar. Um resultado antigo do seletor não pode regravar a escolha depois
de os países serem atualizados. Cobertura do seletor ativo em JVM; aceitação do
fluxo completo (voltar, recriar, reabrir e trocar de listas) ainda pendente.


HF-03-19/HF-12-03: acrescentado cenário Android mobile separado do catálogo.
Serve duas M3U locais com Angola e Portugal e dois tipos por país. O cenário
seleciona opções na interface, exige que um canal apresente o fotograma real
de referência, volta pelo botão do leitor, força um arranque a frio e alterna
entre duas listas com escolhas diferentes, verificando país, tipo e canais.
Um cenário falhado não impede a execução do outro; ambos são exigidos no job.
Os testes Python verificam os contratos HTTP/Range, os dados das listas e o
seletor do chip de tipo. O resultado do emulador tem de ser recolhido do CI
deste lote; sem equivalência automática para Android TV ou Roku.

O [run de 7e7b5f3](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48987608205)
confirmou filtros iniciais, carregamento da M3U e fotograma de TV ao vivo. A
captura após a falha mostra vídeo sem comandos sobrepostos. O cenário parou
antes do retorno e do arranque a frio. No catálogo, «Procurar fontes» foi
localizado nos detalhes, mas o ecrã acabou em Início. O registo do sistema
identificou um ANR de mudança de foco em MainActivity. Não permite identificar
a operação que bloqueou a thread principal.

Nesta iteração, a ação Android Voltar em direto fecha o leitor e regressa à
lista, sem abrir implicitamente o mini-leitor. O gesto explícito de minimizar
continua disponível, assim como o comportamento anterior de Voltar em VOD.
O controlo visual recebeu descrição acessível e 48 dp. O teste usa Voltar
real e exige que IptvActivity fique em primeiro plano. O teste de catálogo
não reabre os detalhes por conta própria após falha e passa a recolher eventos
e o histórico de saída do processo. Aceitação mobile continua dependente do CI.

HF-04-03/HF-10-09/HF-11-14: os detalhes aplicavam duas animações de entrada na primeira
abertura: uma atingia títulos e botão «Procurar fontes» de forma individual,
a outra animava em paralelo o fundo e os contentores desses elementos.
Mantém-se uma só transição na primeira abertura, sem a repetir quando a
Activity é recriada. Detalhes e painel de fontes respeitam agora a preferência
de movimento já adotada no Início. Esta revisão reduz trabalho visual na
transição, mas **não prova que as animações causaram o ANR**. Validar navegação
e movimento normal/reduzido; comparar a estabilidade sem rebaixar as asserções.

HF-03-02/19: remover uma M3U enquanto é carregada limpa o ecrã e cancela o
carregamento e o guia. A lista antiga também é desligada do menu de grupos
logo que a troca de lista começa. Remover uma lista diferente não limpa o
ecrã atual, e remover a última lista conhecida não tira o utilizador dos
Favoritos. O teste JVM cobre a decisão de limpar lista e/ou referência
gravada. Acrescentado também o teste do emulador para remover uma lista alternada e depois a lista atual. A sequência de remover durante um carregamento lento ainda precisa
de confirmação no emulador.
