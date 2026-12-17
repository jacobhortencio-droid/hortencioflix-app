# Handover do Hortêncioflix

## Roku 0.22.46 / Android debug

Base 84594ef validada pelos cinco jobs do [CI 50112093421](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/50112093421). Candidato novo: pesquisar com dois caracteres ou mais em Xtream e escolher «Pesquisar mais categorias»; confirmar cancelamento, recusa e cobertura. Testar filme pelo catálogo e «Continuar a ver» (retomar/recomeçar), séries por temporada, regresso do leitor, troca de fonte, ocultar/reproduzir em dois aparelhos e diagnóstico sem credenciais. Comparar capturas Mobile/TV/Roku. Não publicar nem alterar assinatura. Ainda não certifica cobertura de todas as fontes, retoma fora das amostras Home, cifragem LAN nem hardware real.


## Roku 0.22.45 / Android debug

Base 0.22.44: jobs Roku, Android, marca e emulador TV aprovados na consulta; Mobile pendente. Nova extensão exige os dois clientes atualizados, perfil Principal e mesma conta Xtream configurada. Testar Android → Roku e Roku → Android, filmes/episódios, conclusão, reinício, remoção confirmada, senha alterada, conflitos, conta removida, falta de espaço e clientes antigos. Não publicar nem substituir assinatura. Limites: 12 títulos, último episódio, URLs ASCII não ambíguas, LAN existente; M3U permanece local.


## Roku 0.22.44

Pesquisa Xtream no diretório: pesquisar um título, premir * e escolher «Pesquisar mais categorias (até 3)». Repetir a ação para continuar até ao fim do plano; usar «Interromper pesquisa por categorias» para cancelar. Índice geral continua opção independente. Verificar pesquisa parcial, foco, paginação, PIN, troca de fonte, recusa e timeout no equipamento. O Android não muda neste incremento.


## Roku 0.22.43 / Android

Base a93d48d: jobs Roku (incluindo ZIP), Android e marca aprovados no CI 50103638880; emuladores em execução na consulta. Novo candidato integra Home, pesquisa explícita, ficha, OSD, Definições, arte Android e orçamento da sincronização. Validar compilação do SHA final, retomada/reinício/fecho, episódios e PIN, consultas vazias/parciais, troca de fonte/perfil, áudio/legendas, imagens Android e sincronização real. Não declarar sincronização IPTV direta nem aceitação física.

## Roku 0.22.42

Base f1efe65: suites BrightScript e geometria passaram; empacotamento falhou em 50102627878 por versões divergentes. Manifesto e release/versions.properties passam a 0.22.42; novo gate de coerência. Validar foco e retorno entre Início/Filmes/Séries, mudança de fonte/perfil/PIN, textos e margens em HD/FHD, painel do comando e retoma. Sem publicação.

## Roku 0.22.41

Base 8048662: [Platform CI aprovado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/50090279460). Novo candidato: validar previsão do destino em filas curtas/última, categorias iguais e renomeadas, bloqueio/desbloqueio PIN durante carregamento, recarga e navegação em TCL Roku. Sem publicação.

## Roku 0.22.40

Base a362d6b: Roku 0.22.39 e marca aprovados (50087896338). Novo candidato Home progressiva, fila Continuar a ver e composição com fila inteira. Testar cache fria/quente, recusa, fornecedor sem categorias, M3U, retomada de filme/série, scope e foco. Sem release.

## Roku 0.22.39

Base d38ec80: Roku 0.22.38 e marca aprovados no CI 50085955703. Novo lote introduz grelha temporal, EPG selecionado e OSD inferior. Validar canal sem programação, timeouts/recusas, mudança de perfil, saída do guia, zapping e memória em hardware. Sem publicação.

## Roku 0.22.38

Base 0197c35 CI 50082761703: Roku, marca e build Android aprovados na consulta. Novo candidato: diretório Xtream com seleção a pedido; índice geral explícito; ficha única Home/grelha/pesquisa, temporadas e metadados de séries. Verificar cache/sem cache, retorno à mesma posição, perfil/conta removida, fallback, lista muito grande, pesquisa parcial, episódios especiais e retoma. Sem release.

## QA físico Roku 0.22.36 → 0.22.37

Base d69825a: CI 50071976176 aprovado 5/5. Fotografias do utilizador em TCL Roku a 17/12 mostram versão instalada 0.22.36 e ecrãs acessíveis, mas regressões de UI e catálogo em carregamento. Não guardar fotos privadas no repositório. Novo candidato: testar navegação, cache por conta/perfil, timeout, fallback de arte/sinopse, fluxo filmes/séries e legibilidade. Sem publicação.

## Cinema Glass Roku 0.22.36

Base 9b1746f: Roku, marca e compilação Android aprovados no CI 50070680319; emuladores pendentes na consulta. ZIP base em artifact 17124224866 (0.22.35). Novo candidato integra superfícies glass, focus rail, poster e estado contextual. Sem publicação. Verificar todos os ecrãs, contraste, retoma, mini-player e perfis antes de promover.

## Correção do CI Cinema Glass

O commit 30c1b0c falhou na compilação Roku porque `step` é uma palavra reservada BrightScript. Renomeada para `delta` na política de navegação, sem desativar verificações. Marca aprovada; aguardar CI do SHA corrigido.

## Cinema Glass Roku 0.22.35

Base 16f548e: Android, Roku, marca e emulador TV aprovados no CI 50067124927; mobile ainda em execução na consulta. Novo candidato altera apenas Roku/recursos e testes/documentação. Validar Home hero/viewport, navegação horizontal/vertical, conta removida, retoma e retorno das fichas, menu e áudio guia. Sem publicação.

## Cinema — painel de episódios Xtream e correção API 21

Base 4009544: [CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/50064725135) falhou em lintDebug NewApi (View.setForeground API23). Roku/marca aprovados. Novo candidato Roku 0.22.34: testar foco, nova navegação e regressão do painel Xtream. Não publicar.

## Cinema — cartões expansíveis

Base 5023d1b: [CI integral aprovado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49993070820). Novo candidato Roku 0.22.33: validar expansão dentro do slot, mudança de fila panorâmica/vertical, fallback, progresso, retoma após reordenação e reduced motion. Android sem mudança de applicationId/assinatura. Sem publicação.

## Cinema — continuidade Home e ficha

Base `245b2c9`: Roku, marca e Android aprovados; emuladores em execução. Candidato 0.22.32: validar fallback sem duplicação, foco, títulos longos e retorno da ficha. Sem publicação.

## Cinema Experience — composição adaptativa

Base `916023b`: Roku e marca aprovados no CI 49991622595; Android ainda em execução à consulta. Novo candidato 0.22.31: validar política de altura, posters verticais, texto grande e margens do palco. Sem promoção pública.

## Correção de integração

Primeira revisão Android c95400a teve erro de visibilidade Kotlin. Corrigido no código; não considerar compilação aprovada até novo CI. Roku 9f5a7fa passou o job Roku; otimizada contagem no foco e nova validação pendente.

## Ficha de episódios Roku 0.22.29

Base Android `c95400a`, Roku 0.22.28. Painel de episódio por foco, contratos de catálogo e proteção de respostas antigas. [Matriz](VALIDATION.md#ficha-de-episódios-roku-02229). CI e revisão física necessários, sem promoção pública.

## Temporadas e episódios Cinema Android

Base `a74e1e3` (Roku 0.22.28 CI aprovado; Android anterior compilado, emuladores ainda em execução à consulta). A revisão acrescenta filtros, paginação e estado nas séries por add-ons, sem mexer em Xtream direto. [Matriz](VALIDATION.md#temporadas-e-episódios-cinema-android).

## Painel temporal Roku 0.22.28

Base Android `c013ab7`, Roku 0.22.27. Novo painel de três intervalos por seleção; conservar teste de hardware e CI do SHA exato. [Matriz](VALIDATION.md#painel-temporal-roku-02228).

## Player Cinema e guia Android

Base `2d30877`: [CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49912870725) aprovou Android build, TV, Roku e marca; mobile falhou em run-as durante leitura XML após teste WebVTT/SRT. Não declarar aprovação integral. A nova revisão acrescenta testes e mantém a asserção de áudio com leitura resiliente. [Matriz](VALIDATION.md#player-cinema-e-guia-android).

## Destinos Cinema e catálogos Android

Base `77f0bad` (Roku 0.22.27). A revisão seguinte inclui mudanças Android mobile/TV e mantém o número de versão e assinatura existentes. [Matriz](VALIDATION.md#destinos-cinema-e-catálogos-android). Aguardar novo CI; não entregar APK antigo como candidato novo.

## Pesquisa do guia e menu Cinema · Roku 0.22.27

Base `b117860`: [ZIP 0.22.26 validado no job Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49911380080/artifacts/17052360504); Android ainda em execução à consulta. A revisão seguinte inclui pesquisa do guia e menu Roku. [Matriz](VALIDATION.md#pesquisa-do-guia-e-menu-cinema--roku-02227). Aguardar novo CI.

## OSD Cinema e guia · Roku 0.22.26

Base `58677f0`: [job Roku aprovado e ZIP 0.22.25](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49910773653/artifacts/17051546081); CI integral da base ainda em execução na consulta. O próximo candidato integra os contratos de apresentação no CI e melhora o painel temporal. [Matriz](VALIDATION.md#osd-cinema-e-guia--roku-02226). Não promover Stable nem reutilizar o ZIP anterior.

## Guia lateral em direto · Roku 0.22.25

Base `6ee307a` (Platform CI 49390967009 aprovado), branch `security/jacob-roku-live-guide`. O candidato acrescenta seleção e EPG sem mudar a emissão até OK; validar o novo SHA, não reutilizar o ZIP 0.22.24 como evidência. [Matriz](VALIDATION.md#guia-lateral-em-direto--roku-02225). Sem promoção pública.

## Sala HJ · movimento (Roku 0.22.21)

Base `e856ca2`. A direção usa a arte disponível do título, luz âmbar e movimento curto no foco. Implementação nativa usando [Roku SceneGraph](https://developer.roku.com/dev/docs/animation-nodes) e princípios de [design tvOS](https://developer.apple.com/design/human-interface-guidelines/designing-for-tvos); não incorpora código ou arte de outras plataformas. Ver [validação](VALIDATION.md#sala-hj--movimento-na-roku). O GIF é um protótipo visual, não uma captura nativa.

## Home → Título · Roku 0.22.20

Base `35ffad2`. A fotografia do proprietário mostra que a seleção de um cartaz voltava a abrir o catálogo completo mesmo quando já se conhecia o título. A Home agora guarda a referência exata de até 200 cartazes apresentados, valida perfil/conta e abre a ficha independente ou o vídeo solicitado. [Aceitação física](VALIDATION.md#da-home-diretamente-ao-título-roku).

## Navegação por destinos · Roku 0.22.19

Base `a0ac2bf`. A referência do proprietário mostra que o menu recolhido não torna Filmes e Séries descobríveis; os três atalhos ficam visíveis na Home. Confirmar D-pad, tipologia da lista, canais e precisão do EPG. [Matriz](VALIDATION.md#filmes-séries-e-tv-ao-vivo-no-primeiro-nível).

## Catálogo Cinema · Roku 0.22.18

Base `330fdb2`. A fotografia da 0.22.16 confirma 7.378 títulos recuperados (parcial) e uma apresentação de VOD que ainda reutilizava a lista de canais. Este lote troca a superfície sem substituir a leitura, vídeo, legendas ou seleção da conta. Inclui correção de compilação da Pesquisa Android; não entregar APK novo antes do CI. [Ensaio](VALIDATION.md#catálogo-cinema-das-listas-roku).

## Home Cinema · Roku 0.22.17

Base `dd5eb62`. A referência do proprietário é FilmRise: menu lateral que se abre, fundo integrado com o texto e o catálogo, contraste e hierarquia vistos a partir do sofá. A implementação é própria; nenhum fotograma, logótipo ou cartaz da referência está no pacote. A prévia gráfica não é uma captura nativa. Testar [matriz](VALIDATION.md#home-cinema-roku--rail-e-palco-editorial) antes de declarar fidelidade em hardware.

## Recuperação do catálogo Xtream · Roku 0.22.16

Base `2f2cb4c`. A versão da fotografia era 0.22.14. Novo teste offline recupera os títulos depois de falhar o agregado e protege o limite de acesso do fornecedor. Ensaio real: instalar o ZIP de teste, comparar Início, Catálogo e pesquisa com a mesma lista e medir a carga inicial/seguinte. Não alterar a Stable.

## Pesquisa e regresso · Roku 0.22.15

Base `a81c9f1`. Testar HF-11-05c e HF-12-03d pela [matriz](VALIDATION.md#pesquisa-e-regresso-ao-cartaz). Confirmar o run do SHA correto. Em Roku a consulta atual é local à sessão e à fonte; no Android guarda-se a preferência de tipo por perfil. Nenhuma promoção para Stable.

## Experiência do catálogo · Roku 0.22.14

Base `5b67c99`. O novo lote torna visível o âmbito no Android, isola os atalhos da Home direta e dá ao Roku um painel Cinema dedicado. Acompanhar evidência do SHA exato e aceitar o desenho só após ver as capturas/ensaios descritos em [validação](VALIDATION.md). Não promover os artefactos de teste.

## Invalidação do catálogo · Roku 0.22.13

Base `25855c0`. Ver [validação](VALIDATION.md): os contratos passam offline; o cenário novo de remoção com pedido aberto só pode ser marcado como executado quando o job mobile do SHA exato terminar. Não republicar Stable nem interromper reprodução já iniciada por uma mudança de catálogo.

## Correções do catálogo e das legendas · Roku 0.22.12

Base `b1d10e0`: [CI emulador da troca de conta](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49351939538) passou em todos os jobs, incluindo Início e Pesquisa por conta no emulador mobile. Lote seguinte: regressões de legenda e categorias mistas, identidade da conta Roku, e indicação da fonte selecionada. Ver [registo](VALIDATION.md) e não promover as distribuições públicas sem validação do lote novo.

## Catálogo por fonte · Android e Roku 0.22.11

Branch derivada de `5f1fa87`. Confirmar [matriz](VALIDATION.md#catalogo-por-fonte-e-legendas-independentes) e CI do novo SHA. No Android, **Definições → Conteúdo → Fonte do catálogo** seleciona ambos os tipos, com escolha de conta para Xtream. No Roku, **Definições → Fonte do catálogo** muda o modo; nos modos diretos, **Filmes e séries → Listas** seleciona a conta. Legendas externas não reativam os catálogos de add-ons. Não promover as versões públicas.

## Lote Xtream Roku 0.22.10

Base `9eaf335`, sem alterações Android no novo delta. Ver HF-04-02c, HF-12-03c e a matriz de [validação Xtream Roku](VALIDATION.md). Preservam-se a versão pública e os gates de sincronização. Instalar apenas como sideload de teste.

## Retoma: percurso Android Xtream

O lote deriva de `a0bf988`, integra seleção de episódio e regresso ao cartaz e acrescenta o cenário de duas contas ao Platform CI. Conferir os resultados exatos do novo SHA antes de associar um APK aos testes. O APK do run anterior não contém este lote. Não promover para Stable nem substituir o ZIP Roku por esta alteração exclusivamente Android.

## Lote Xtream Android e integridade do pacote Roku

Base `ef84fa1`. Consultar HF-04-02a/b e os [critérios de validação](VALIDATION.md). A recuperação por categoria é limitada, indica estado parcial e não usa outra conta. Alinhar manifesto com release/versions.properties antes de empacotar Roku; o CI anterior recusou uma divergência real. Manter Android e Roku públicos intactos.

## Lote de pesquisa Roku 0.22.9

A partir de `e70791f` (Platform CI 49332760988 aprovado). Ver [matriz de aceitação da Pesquisa](VALIDATION.md#lote-pesquisa-roku--14122026) e os subitens HF-04-03b, HF-11-05a/b e HF-12-03a. Os limites e estados da consulta são testáveis offline; o novo mapa do comando, a persistência e o regresso ao cartaz continuam sujeitos a ensaio em Roku real. Android e publicação não fazem parte do lote. Prossiga para integração com fontes diretas e para o ensaio de dois Xtream; a pesquisa deste lote é de add-ons.

## Lote Cinema — destaque Roku

Base `830d6d2`. O proprietário confirmou o percurso anterior de regresso ao cartaz. Este lote distingue atualização passiva do destaque de mudança de título para efeitos de movimento. Validar em aparelho segundo o [cenário de animação](VALIDATION.md#movimento-do-destaque-na-home-roku--hf-10-09). Não foi alterada a distribuição nem o Android.

## Próxima validação do lote Cinema — Home Roku

A partir de `30bf4b7`, o foco é restaurado pela identidade da fila e do cartaz, inclusive quando a Home insere «Continuar a ver». No [ensaio de foco](VALIDATION.md#regresso-ao-cartaz-na-home-roku--hf-12-03), testar com dois catálogos autorizados homónimos, usando o ZIP sideload. Não inferir comportamento em aparelho a partir do interpretador. Não há alterações Android nem nova Stable.

## Cinema · 14/12/2026

Código b3a523e na branch security/hortencioflix-recovery. [Platform CI 49255135569](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49255135569) aprovado em todos os jobs. Os [resultados por plataforma](VALIDATION.md) incluem hashes, limites da validação e certificado debug. Próximo ensaio em Android, Android TV e Roku reais com rotação, listas longas, cartazes repetidos, retorno após inserir progresso, interrupção da abertura e movimento reduzido. Guardar capturas por aparelho e medir tempos de frame antes de encerrar os IDs. Nenhuma Stable nova.

## Histórico — Redesign Cinema (13/12/2026)

Lotes `875482a` e `8ee76d5` introduziram a nova paleta e composição Roku/Android. Próximo incremento: masthead persistente, atalhos antes do destaque, adaptação de controlos e abertura Cinema. O sideload Roku de `875482a` passou; Platform CI foi cancelado ao avançar a branch e o de `8ee76d5` estava em execução na última consulta. Validar HEAD atual e capturas antes de qualquer publicação.

Aplicar as referências fornecidas pelo proprietário (Design Blueprint, Neon e Experiência Cinematográfica). Primeiro lote Roku: Home, navegação, poster, detalhes e biblioteca; verificar o CI, 720p/1080p/4K, menu e foco real. Android mobile/TV a seguir no mesmo esforço. Não publicar até validação. O fluxo do leitor, credenciais e sincronização não foi alterado.

## Lote de guia TV ao vivo — 13/12/2026 (em validação)

`175cef67` passou [Platform CI integral](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49167394474) e [sideload Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49167394539). O lote seguinte normaliza o guia curto Xtream, limita fila/cache/respostas Android, atualiza o OSD e corrige o atual/seguinte da Roku. Confirmar novos testes, emulador e fornecedor autorizado. Não publicar nem alterar certificado.

## Lote de sondagem de fontes — 13/12/2026 (validação automatizada aprovada)

O commit anterior `de018c8` passou [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740905), [runtime Android–Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740794) e [sideload](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740795). O novo lote corrige cancelamento de chamadas concorrentes Android, classificação HLS, aquecimento limitado e sondagem Roku via HEAD. Validar os novos testes e reprodução HLS/MP4 em hardware antes de publicar. Não substituir a Stable 1.9.152 nem o ZIP público.

## Lote de integridade 13/12/2026 (validação automatizada aprovada)

Base `9d0e744`: Platform CI e sideload passaram, mas o [runtime Android–Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49163437358) falhou em RokuBackupRuntime.exerciseLegacySync porque a fixture esperava escrita v1. O lote substitui essa expectativa por v2, protege respostas LAN/cloud contra alterações locais, rejeita escritas v1 na Roku e limita a expansão de episódios. Validar o novo CI e o ensaio em Roku física; não publicar nem alterar assinatura.

## Retoma em 13/12/2026

### P0 Android–Roku

A Stable 1.9.152 de `aa58e1a` está publicada em `a069104` no ramo `apk`. Contém as alterações de `03dad3a`, `007eaef`, `b616fd0` e `4373ed3`, ausentes na 1.9.150. A migração e a atualização isolada passaram com o certificado original. Em Android 14, a atualização 150 → 152 pelo feed público passou e preservou os dados dos dois perfis de teste. O piso passou a 152 e os próximos códigos reservados são 153 Beta e 154 Stable. [APK](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/download/v1.9.152/Hortencioflix-android.apk) · [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49134128198) · [Ensaio público](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135324321)

O ecrã Android de Definições restaurou uma cópia v1 de teste por colagem e pelo seletor de documentos. O ensaio verificou a reposição da preferência de áudio. A cópia afetada do proprietário permanece por verificar. [Capturas do emulador](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135096286/artifacts/16685391016)

O ZIP público continua 0.22.6. O sideload Roku 0.22.8 contém a configuração Web com código da sessão, o restauro por ficheiro e o miniguia de TV ao vivo. O próximo ensaio em aparelho deve verificar SSDP, ECP, sincronização com o canal anterior, confirmação da versão depois de instalar e restauro de uma cópia própria desde a página local. [ZIP Roku de teste](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49133104913/artifacts/16683624347)

A Stable 1.9.150 de `47d7d36` está publicada. O PR #6 passou nos quatro checks e o workflow de distribuição aprovou a migração e a atualização isolada com o certificado original. A branch `apk` em `dd86b59` anuncia o código 150. A continuidade reserva os códigos 151 Beta e 152 Stable. [APK](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/download/v1.9.150/Hortencioflix-android.apk) · [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49120506647)

O ensaio pelo feed público passou em Android 14. A aplicação instalada descobriu e transferiu a 1.9.150, conferiu o APK e instalou-o com os dados de teste dos dois perfis preservados. Para retomar, agrupar as melhorias de Pesquisa em paisagem, Biblioteca Android TV e o próximo lote do leitor. [Atualização pública](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121845458)

Na branch `security/hortencioflix-recovery`, `71142bd` acrescenta recuperação de fontes Roku, `7538589` liga gravações M3U ao guia e `852a03d` abre a Biblioteca 0.22.7. O workflow `roku-sideload.yml` aprovou e empacotou o ZIP de `0958085` sem iniciar nova compilação Android. Em aparelho, testar a gravação com uma lista autorizada, a Biblioteca com dois perfis e a retoma pelo comando. [ZIP de teste](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49118617207/artifacts/16677438579)

A Pesquisa Android em paisagem passou o ensaio a 2340 × 1080. A Biblioteca Android TV em `7e57607` passou o percurso pelo D-pad até aos Detalhes e o regresso à ficha de título e progresso. Estes ecrãs pertencem ao lote posterior à Stable 1.9.150. [Pesquisa em paisagem](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121245817/artifacts/16678539356) · [Biblioteca com ficha de progresso](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49122093422/artifacts/16679756555)

## Continuidade em 12/12/2026

O texto abaixo preserva o handover histórico. A abertura do dossier foi cruzada com
o código em `main` (`fa47ef0`) e a base de segurança (`ebe4e74`). A branch de
trabalho é `security/hortencioflix-recovery`. Não existia uma cópia local da
operação interrompida. O trabalho foi reconstruído a partir do commit remoto e dos
diagnósticos. O arranque de `CODEX_START.md` e as indicações de
`README-HANDOVER.md` estão incorporados nesta secção e em [QA](QA.md).

A validação da base no GitHub, [run 48865399797](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48865399797),
confirmou compilação e testes Android. O job Roku reproduziu 21 diagnósticos.
Na branch de continuidade, a recuperação inclui os dez componentes indicados e
Diagnósticos, Introdução e Proteção de ecrã, sem alterar corpos ou ordem de scripts.
As alterações por plataforma, os testes e os riscos residuais constam do
[registo de validação](VALIDATION.md). O [roadmap original](../ROADMAP.md)
mantém o seu histórico e o [Master Roadmap](../MASTER_ROADMAP.md) acompanha os 278 IDs.

## Identidade e baseline
Repo `jacobhortencio-droid/hortencioflix-app`; branch `security/phase-01-worker-hardening`; main observado anteriormente `fa47ef077223f9fe1a6f5d9cf533aefb5c882a4a`. ROADMAP de 14/11/2026 declarava Android 1.9.134, Roku 0.22.2, Curador 1.5.1. Confirmar versões e assinatura atuais no ambiente; não usar identificadores de projetos antigos. Gradle Kotlin DSL observado: namespace e applicationId `com.hortencioflix.tv`, compile/target 34, minSdk 21, AGP 8.5.2, Kotlin 1.9.24, Media3 1.3.1, Java 17, Gradle 8.7, OkHttp 4.12.0. Não inferir que o APK instalado pelo utilizador tem a mesma assinatura.

## Commits conhecidos na branch (abreviados, confirmar git log)
| SHA | Alteração | Evidência |
|---|---|---|
| 31ad79b | Redação de erros e cabeçalhos HTTP | CI posterior passou |
| b27bd31 | Testes de cabeçalhos | CI posterior passou |
| a731ffd | CI Curador isolado | run 48765832683 sucesso |
| 5cccce9, 7e3efe4 | Validação de URL e redirects, testes | run 48837604148 sucesso |
| 99a4b2c, cd68bb4 | Limites de bytes e concorrência, testes | run 48841386199 sucesso |
| aae8691, d66d421 | Cache opaco SHA-256, no-store, testes | run 48842190382 sucesso |
| da3140d, 87f23dc | Métodos e falhas KV fail-closed | run 48848423661 sucesso |
| ec05109, 224517f | Bearer e opção SYNC_LEGACY_DISABLED | run 48860848997 sucesso |
| e41b40b | Android CloudSync Bearer e redirects off | código gravado; build não confirmado |
| 2aa90e6, b6fd74b | Roku Bearer e TLS | código gravado; hardware não testado |
| 140240f | Platform CI | primeiro run falhou |
| 97caa93 | setup-android | pacote tools obsoleto falhou |
| eda3cb6, 8017bc1, ed0f131, 5b0c63c | Task entrypoint executeTask | 8 diagnósticos eliminados |
| ebe4e74 | Pacotes SDK explícitos | último commit confirmado; validar CI atual |

URL base de commits: https://github.com/jacobhortencio-droid/hortencioflix-app/commit/ ; Actions: https://github.com/jacobhortencio-droid/hortencioflix-app/actions

## Retomar sem duplicar
1. `git status`, `git fetch`, `git log -15 --oneline`, `git diff main...HEAD --stat` (adaptar refs reais). O último lote atómico de externalização de 10 scripts XML para 10 BRS foi interrompido pelo conector; não assumir que foi aplicado. Verificar presença e conteúdo dos ficheiros, URI e callbacks antes de repetir.
2. Consultar CI do commit ebe4e74 ou posterior. Run 48864315343 (5b0c63c) falhou Android por pacote SDK `tools` e Roku com 21 erros BS1067; antes eram 29. A correção de nomes Task já reduziu 8. Não ignorar erros.
3. Roku: externalizar scripts CDATA dos componentes screens/PhoneConfigScreen (1), PosterItem (6), TraktLinkScreen (1), WelcomeScreen (1), widgets/AmbientView (1), ChannelItem (3), HfLoader (1), MenuPanel (2), SkeletonRows (2), StreamItem (3). Confirmar nomes de funções, imports, URI `pkg:/components/...`, encoding, ordem de scripts, callbacks e paridade de comportamento; preservar código. Validar todos os scripts XML restantes; não limitar auditoria aos 21 erros. Se novo .brs já existir, reconciliar sem sobrescrever.
4. Android: `app/build.gradle.kts`, `build.gradle.kts`; validar SDK packages e JDK; `gradle :app:testDebugUnitTest :app:assembleDebug --no-daemon --stacktrace` com Gradle 8.7; não usar release secrets para teste. Verificar lint e relatórios. Pipeline antiga de produção ignora falhas Roku e publica em main; não disparar.
5. Curador: `node --check curador/worker.js`, `node --check curador/test.mjs`, `node curador/test.mjs` (Node 22). CI aprovou mocks, não tráfego real. Rever CORS Authorization, validação de headers, redirecionamentos Roku, migração legada e compatibilidade de clientes com servidor ainda antigo.
6. Abrir PR de trabalho após revisão e testes; coordenar rollout servidor primeiro com compatibilidade, depois clientes, só desativar legado com evidência. Não há merge/deploy confirmado.

## Código observado
`app/src/main/java/com/hortencioflix/tv/ui/PlayerActivity.kt` (2021 linhas na revisão anterior), `roku/components/screens/PlayerScreen.brs` (2489 linhas), `curador/worker.js` (~548 linhas antes dos últimos commits), `curador/test.mjs`, `curador/wrangler.toml`, `app/src/main/java/com/hortencioflix/tv/data/CloudSync.kt`, `RokuSync.kt`, `SyncMerge.kt`, `roku/components/MainScene.brs`, `roku/components/utils/AddonTask.brs`, `ServerTask.brs`, `Http.brs`. Android tem EpisodeWorker, TorboxWatchWorker, UpdateWorker e nove suites unitárias identificadas (AudioLang, ChannelName, Crypto, Parsers, SourceFilters, SourcePicker, SyncMerge, Torbox, VideoRange). Inventário não exaustivo.

## Riscos residuais
Bearer usa segredo partilhado de 28 caracteres gerado por SecureRandom no Android, não autorização por dispositivo. A rota antiga continua disponível por defeito. LAN Roku usa HTTP e código de quatro dígitos; transporta configurações e segredo cloud. KV ainda sofre concorrência. Cache hash não é cifragem. Credenciais TorBox e configurações Base64 ainda podem estar em URLs. DNS rebinding e quotas globais não resolvidos. Ver AUDIT.md e SECURITY.md.

Sem APK/ZIP novo validado, sem testes em emulador/hardware real confirmados e sem publicação de produção. A preparação do dossier não altera a branch.

## Continuação do versionamento

O máximo público confirmado é Android 135. A configuração reserva 136 para beta, 137 para stable e mantém Roku em sequência própria. O debug instala em paralelo à aplicação principal. O workflow de distribuição é manual no ramo principal e fica em modo candidato por omissão. O primeiro envelope autenticado necessita da chave de assinatura já usada na distribuição. O PR #1 mantém-se em rascunho. [PR #1](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/1)

Os artefactos de teste, os checksums e o âmbito de cada validação estão no [registo de validação](VALIDATION.md). Para retomar o P0, preparar um candidato de produção sem publicação e validar, numa instalação de referência com o certificado original, a migração de preferências, histórico e perfis. Validar também a atualização Roku em modo de programador num aparelho dedicado. Manter HF-16-13 parcial até completar essas verificações.

Os lotes Curador, XMLTV, reprodução e catálogo mobile já foram integrados. Os limites por pedido do Curador estão cobertos em testes locais e CI. DNS rebinding, credenciais por aparelho, revogação e concorrência distribuída continuam abertos. A grelha de TV e o redesenho Android TV e Roku também permanecem por implementar. Os estados atuais por ID estão no [Master Roadmap](../MASTER_ROADMAP.md).

## Continuidade do próximo lote

O candidato stable 1.9.137 (código 137) foi assinado com o certificado original em `a7996aa`. A migração 1.9.135 → 1.9.137 passou em Android 14. O proprietário também reportou instalação em aparelho físico. A publicação ficou ignorada. O máximo público auditado é 135 e o piso operacional passou a 137. As próximas reservas são beta 138 e stable 139. [Execução assinada](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48978556781)

A branch de recuperação aceita candidaturas stable com `publish=false`. Selecionar explicitamente o ref de recuperação, pois em `main` ainda está o workflow legado. Beta mantém-se a escolha predefinida e exige alojamento privado. O workflow público rejeita a operação antes da assinatura ou do envio de artefactos.

```sh
gh workflow run build.yml --ref security/hortencioflix-recovery -f channel=stable -f publish=false
```

Consulte as verificações e os commits em [validação](VALIDATION.md#próximo-lote-de-implementação). Mantêm-se independentes os próximos testes de EPG e catch-up, a validação de dispositivos Roku, o desenho dos restantes ecrãs e a adversidade de rede nos leitores.

A última subtarefa encerrada é HF-04-03a. O run `49005503875` comprova a distinção da disponibilidade e o vídeo H.264 renderizado. A seguir pode ser feito o ensaio a partir da instalação 1.9.137 do proprietário para 1.9.139. Para Live TV, validar a alternância entre dois canais da mesma lista e a margem de foco em Android TV ou Roku físico. O ensaio de catch-up precisa de uma fonte autorizada que anuncie explicitamente o arquivo e a sua janela de retenção.

## Retoma de dc01525

O candidato Stable 141 foi preparado a partir de `60c4baf`, com WebView diferida, histórico por versão, correções de compatibilidade e o certificado original. O candidato 139 ficou como piso operacional por ter sido disponibilizado para teste. O ensaio 141 é candidato apenas. [Execução 141](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49010029364)

A beta privada tem Worker/R2 e cliente Android para credencial individual. Os quatro testes Node e o binding R2 local verificaram autorização e HTTP 206. O pipeline público continua fechado. Faltam uma conta Cloudflare com permissões de deploy e armazenamento, a inscrição de um participante de teste e a transferência assinada num aparelho. [Contrato e custos](../beta/README.md)

### Stable no GitHub e leitores 1.9.143

O PR #1 partiu de `b3dd828`. O feed público `apk` em `92d4f5a` continua a entregar Android 1.9.135 e `release.json` devolve HTTP 404. O publicador passa a gravar a etiqueta do pacote no mesmo push atómico do feed. O APK remoto selecionado pode ser retomado mesmo quando o ramo muda. O candidato Stable 143 está reservado acima do 141 partilhado. Roku usa 0.22.6.

O próximo gate do atualizador é a primeira publicação Stable autenticada e autorizada através do workflow seguro em `main` após revisão do PR. Em seguida, confirmar o fluxo legado 135 → Stable e usar uma referência Android que já tenha o atualizador autenticado para validar descobrir → retomar → instalar na aplicação. O ambiente local não expõe KVM nem hardware Roku. As capturas Android anteriores são a base visual disponível. Os modelos originais mencionados pelo proprietário não foram encontrados nos recursos acessíveis.

A compilação Stable 143 de `2a45bb2` manteve o certificado original e passou migração sobre o APK público 135 em emulador. O histórico por versão foi recuperado a partir das etiquetas públicas. Ver [validação](VALIDATION.md). O ZIP Roku passou validação estática e o miniguia passou os ensaios de lógica. O foco Android TV passou em emulador. A correção seguinte ajusta apenas as coordenadas do ensaio mobile às dimensões após a rotação do leitor.

Em Android mobile, as capturas reais confirmam a barra revista e a consulta da nota histórica de 1.9.134 nas Definições. HF-16-07 passou. A verificação da barra foi ajustada para usar a captura real após o UiAutomator não produzir uma árvore durante a reprodução. Os ficheiros compilados para Android e Roku correspondem a `2a45bb2`; as revisões seguintes são de QA e documentação. Para o próximo candidato partilhado, reserve um código superior a 143.

### Primeira publicação Stable 143

Promover o APK já assinado e validado no run 49013472365. O PR #1 originalmente compara com `security/phase-01-worker-hardening`; para integrar em `main`, preservar a ancestralidade de `2a45bb2` por merge commit. O workflow legado em `main` publicava a cada push e fazia force-push do feed. Integrar a substituição manual no mesmo merge. A implantação do Curador passa a manual para que esta integração também não cause uma implantação Cloudflare.

O workflow **Promover Stable 1.9.143** em `main` pode verificar com `publish=false`. Após autorização de produção, `publish=true` promove exatamente os artefactos existentes, com hashes fixos, assinatura original, comprovação de migração e referência pública 135. Regista os ficheiros legados, manifesto e etiqueta do pacote no mesmo avanço. A instalação em emulador de 135 → 143 já passou pelo Package Manager. Depois de disponibilizar o feed, ensaiar separadamente a descoberta na app 135 pelo protocolo legado e na app 141 pelo manifesto autenticado, incluindo instalação sobre dados previamente criados. Beta permanece privada e independente.

### Continuidade visual Roku

A frente `design/roku-discovery` mantém separados a publicação do candidato 143 e os novos ecrãs do Roku 0.22.7. Implementa o percurso Início → Pesquisa → Detalhes, com navegação por comando, seleção de episódio/fonte e redução de movimento no catálogo. Esta frente inclui a correção de foco e de nomes de acessibilidade dos favoritos Android. Não reutilizar o código 143 para distribuir estas alterações.

### Stable pública e próximos lotes

O PR #1 integrou `main` em `9fc5d9e`. A branch `apk` anuncia 1.9.143 a partir de `6678a5f` e a release pública distribui exatamente o bundle assinado de `2a45bb2`, com o certificado e o identificador Android anteriores. O publicador integrou o feed e as etiquetas numa única operação atómica. O workflow terminou os anexos ao retomar, sem nova compilação. Os ensaios da própria aplicação e a evidência de rede estão em [validação](VALIDATION.md). [Release Stable](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.143)

O PR #2 integrou o catálogo, o guia XMLTV e a nova abertura na branch de continuidade. Android mobile e TV passaram em emulador e o Roku passou validação estática. HF-12 mantém pendente a revisão em hardware. O lote seguinte usa Roku 0.22.7 e reserva Android 145 Beta e 146 Stable. Em Android VOD, o intervalo de reconexão só reinicia após oito segundos de reprodução contínua. No Roku, a espera de rede é cancelada ao mudar de fonte e um callback antigo não retoma a emissão seguinte.

O ensaio legado 135 → 143 passou. O ensaio 141 revelou uma incompatibilidade do regex com Android, presente também na 143. O feed suspendeu o índice antigo no commit `91b7499` e mantém o APK e os restantes ficheiros. A correção 144 está no PR #3 com um teste de autenticação do manifesto no runtime Android. Depois da aceitação, instalações 141 e 143 passam para a correção por instalação do APK com o mesmo certificado. A 135 conserva a atualização pelo protocolo legado. [Validação](VALIDATION.md)

### Compatibilidade do atualizador Stable em Android

O ensaio de produção demonstrou que a expressão regular do manifesto usa uma chaveta de fecho sem escape, aceite no JVM dos testes e rejeitada pelo ICU de Android. Está presente nos candidatos 141 e 143. O commit `91b7499` de `apk` suspende o índice antigo por renomeação para `release-1.9.143.json`. Os artefactos e a etiqueta 143 continuam disponíveis. A próxima Stable consulta `release-v2.json`; as releases continuam a distribuir o manifesto assinado com o nome `release.json`. Manter o caminho público antigo indisponível para proteger instalações 141/143. Essas instalações passam para a correção pelo APK oficial com o mesmo certificado. A 135 continua a consultar `version.txt` e o APK legado.

Gate de publicação da correção: o APK de teste Android deve autenticar no próprio sistema o manifesto Stable assinado, rejeitar o mesmo envelope no canal errado e rejeitar a assinatura alterada. A atualização assinada deve preservar os dados numa instalação 143. Validar o SHA-256 e a disponibilidade do novo índice publicado.

### Próxima publicação Stable e grelha Roku

O PR #3 integra o gate de atualização da Stable num AVD offline. Consultar os checks Android do PR e a execução de distribuição antes de atualizar este estado. O workflow em `main` exige o candidato, a migração assinada e o ciclo de atualização pela aplicação. Preservar HTTP 404 em `apk/release.json`. Depois de publicada a 144, confirmar `version.txt`, `release-v2.json` e o APK público. Executar o ensaio 135 → 144 pelo protocolo legado. As instalações 141 e 143 usam o APK oficial assinado para este salto.

O lote Roku `31dcbc4` redesenhou a grelha e corrigiu a retenção do foco e a seleção temporal. Passou o compilador e os casos de seleção em interpretador. O próximo ensaio usa um aparelho Roku com listas XMLTV autorizadas para rever o foco do comando, a disposição do texto, os horários e o acesso direto à emissão. [Evidências](VALIDATION.md)

O complemento `045310d` liga o guia ao EPG Xtream quando o canal não tem dados XMLTV. Usa uma consulta do canal em foco, retém os resultados por quinze minutos e limita a repetição após falha. Usar o ZIP de teste deste commit para o próximo ensaio Roku com fornecedor autorizado.

O PR #3 foi integrado em `main` em `3207b8d` com os checks aprovados. A distribuição Stable 144 foi iniciada e só publica após os dois ensaios assinados. O ensaio legado 135 → 144 está guardado em `test/stable-144-postflight-prepared` (`8842a03`). Depois de o APK oficial estar disponível, enviar esse commit para `test/stable-144-in-app` para executar o teste de rede e instalação. [Execução de distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057479506)

O guia Android inclui cabeçalho próprio de TV, controlos que mantêm espaço em mobile e recuperação da janela temporal em mudanças de configuração. O APK debug do commit `ef13adc` compilou e passou lint. Na revisão visual, verificar canais sem guia, foco inicial, mudança de janela e tamanho de letra.

A Stable 1.9.144 está publicada e verificada. A descoberta autenticada usa `release-v2.json`; é necessário manter `release.json` indisponível no ramo `apk` para proteger 141 e 143. Nessas versões pode-se instalar o APK oficial por cima da instalação atual. A maior versão pública verificada é 144. A recuperação reserva 145 Beta e 146 Stable. [APK assinado](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/download/v1.9.144/Hortencioflix-android.apk)

O teste legado 135 → 144 passou em `49058453606`, incluindo instalação pela interface e confirmação dos dois perfis. O próximo lote de QA tem a validação do guia Android com um fornecedor XMLTV simulado em `security/guide-android-validation`. O primeiro teste de TV revelou que a imagem de CI não permite `adb root`. O novo ensaio abre o guia pela navegação normal em ambas as plataformas. A revisão Roku física e a Beta privada permanecem pendentes. [Teste legacy](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49058453606) · [Capturas Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49058568528)

O guia Android mobile foi validado em emulador na horizontal. A captura comprova a mudança da janela de três horas. Para a próxima revisão, usar a execução Android TV do teste sem root, verificar também foco D-pad e captar tamanhos de letra maiores. [Capturas mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057785792/artifacts/16652906545)

O CI `49058568528` passou em mobile e Android TV. A revisão em TV levou ao ajuste de foco D-pad em `34b3800`. A execução `49059939095` confirmou o foco no programa e o preenchimento do cabeçalho a 1080p. O lote de legendas Android está na branch de continuidade e pede um ensaio com faixas externas autorizadas. [Execução de foco](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095)

A execução final do guia passou Android, Roku, mobile e TV. A integração está em `7667c47` e o APK debug correspondente foi compilado. O próximo ensaio de aceitação conjunta usa uma Roku física para verificar D-pad, horários e EPG Xtream com fornecedor autorizado. No Android, verificar as legendas escolhidas no leitor com uma faixa externa autorizada. [CI final](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095) · [ZIP de teste Roku 0.22.7](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095/artifacts/16653640383)

### Lote editorial e Stable 1.9.146

O Início mobile, os Detalhes e a navegação Android TV foram renovados. O PR #4 reúne a entrega Android para a Stable 1.9.146 e conserva o ZIP público Roku 0.22.6. O roteiro da Beta privada continua independente. O desenvolvimento inclui também a biblioteca com filtros por perfil e o guia Roku 0.22.7 com atalhos. O ZIP novo requer ensaio Roku físico. [PR #4](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/4)

O PR #4 inclui a correção de paisagem em `b8ac52a`. A primeira revisão mostrou que o seletor ficava fora do ecrã; o Platform CI do PR confirma a nova composição antes do workflow assinado. O lote de desenvolvimento seguinte em `a5e6512` acrescenta gravações M3U declaradas no guia Android. Os testes JVM passaram. O pacote com Biblioteca e catch-up é validado separadamente na branch `security/library-editorial-validation`.

O PR #4 passou os quatro jobs e foi integrado em `ce273da`. As capturas confirmam os controlos em paisagem e o foco Android TV. A distribuição Stable 1.9.146 segue no run `49082609543`. Após publicação, confirmar o feed e executar o ensaio 144 → 146 preparado em `test/stable-146-postflight-prepared` (`42b8175`). [CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49081753579) · [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49082609543)

O ensaio mobile da Biblioteca e do arquivo foi relançado em `6ba2bc2` depois de corrigir o isolamento do cenário. O trabalho de acessibilidade `4daf069` já compilou e passou lint local. Rever as capturas e a persistência do filtro, a apresentação do primeiro fotograma da gravação e a presença da ação apenas em canais com arquivo. [Ensaio de desenvolvimento](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083144470) · [ZIP Roku de teste](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49082189488/artifacts/16663075420)

A correção de tempo das legendas `63073bb` passou dois testes JVM, lint e compilação. Para a aceitação HF-06, reproduzir uma faixa externa SRT e outra WebVTT e confirmar o resultado ao ajustar o atraso durante a reprodução.

Stable 1.9.146 publicada de `ce273da` após os gates assinados. O feed `apk` em `378e95d` anuncia código 146 e o manifesto e APK públicos foram verificados. O ensaio autenticado 144 → 146 passou pela aplicação em Android 14 com os dados dos dois perfis preservados. O novo piso é 146. As próximas reservas nesta branch são Beta 147 e Stable 148. [APK assinado](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/download/v1.9.146/Hortencioflix-android.apk) · [Ensaio público](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083401982)

Na branch de continuidade, a navegação Android em `48edcb4` usa a redução de movimento dos ecrãs editoriais e termina a animação anterior ao mudar rapidamente de separador. A compilação Kotlin passou. Rever em Android com escalas de animação desativadas e em navegação assistida.

A Biblioteca Android manteve o filtro após reiniciar e permitiu repô-lo no emulador. O ensaio direcionado `49084019058` renderizou a gravação M3U em Android 14 com o mesmo APK e verificou que o endereço não passou para as preferências. A próxima confirmação de arquivo usa um fornecedor autorizado, com os horários e a retenção reais. [Capturas](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083144470/artifacts/16663222953) · [Arquivo em emulador](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49084019058)

Os QR Stremio e Trakt são gerados localmente desde `360e712`. A compilação debug e o teste JVM de leitura passaram. Verificar o fluxo completo com contas de teste autorizadas e a leitura por câmara.

O proprietário confirmou a atualização para a Stable 1.9.146 pela aplicação num aparelho físico. Manter o GitHub como distribuição Stable normal, com os gates assinados e as regressões existentes.

A Pesquisa Android em `6690f52` tem composições mobile e TV e distingue falha do fornecedor, filtro vazio e resultados vazios. A revisão da Roku altera o foco na fila. `8b5f3d5` isola os ficheiros de legendas ajustadas e acrescenta o ensaio SRT/WebVTT. [CI do lote](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49087413659)

O PR #5 prepara a Stable Android 1.9.148. O ZIP público Roku mantém 0.22.6. A frente Roku passa a incluir contagem e regresso ao teclado no primeiro cartaz, com ZIP 0.22.7 de teste validado estaticamente. O ensaio público 146 → 148 está preparado em `b498e4e` e deve correr após a publicação. [PR #5](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/5)

A mudança de sessão Android cancela a procura anterior de fontes e a associação de legendas por ficheiro em `5cf4024`. Este commit segue na branch de continuidade. A revisão em emulador deve verificar a troca de título enquanto a fonte está em resolução.

A Pesquisa do PR #5 passou em Android TV a 1080p, incluindo foco D-pad, filtro e falha de fornecedor. A produção continua na Stable 1.9.146 enquanto a revalidação mobile do menu de faixas segue no run `49089393764`. A mudança de protocolo de ensaio em `9063e9b` usa a tecla Opções do leitor.

O ensaio mobile chegou ao ajuste de legendas pela tecla Opções. O problema seguinte foi isolado à fixture, que desligava as legendas depois de definir português. A correção e a compatibilidade de URLs WebVTT seguem em `49090212127`. Confirmar esta execução antes de integrar o PR #5.

A revalidação de legendas confirmou os ficheiros WebVTT e SRT ajustados e fotografou a faixa WebVTT no vídeo. O teste detetava amarelo acima da posição efetiva do texto, corrigida em `12075d1`. O próximo gate é `49091165402`, que também seleciona áudio inglês e compara a preferência do perfil.

O ensaio de legendas passou em `49091165402`. Para concluir a aceitação do PR #5, aguardar a revalidação de áudio `49092291822`, que verifica a persistência do inglês no título, a preferência portuguesa do perfil e a faixa selecionada no leitor. A produção continua na 1.9.146.

O menu de áudio e as preferências em `49092291822` confirmaram inglês no título e português no perfil. A execução parou no Histórico de versões por interferência do teclado. O run `49093452982` testa o histórico pela categoria Atualizações em retrato, após a Pesquisa, Biblioteca e gravação.

A Pesquisa mobile revelou um botão de recuperação cortado em paisagem. A revisão `483f321` dá um painel próprio aos resultados, e o teste exige que «Ver tudo» fique visível. O HEAD de validação do PR #5 está em `7676390`, run `49094666793`.

Os quatro checks do PR #5 passaram e o merge `60015b5` preserva a árvore validada. O workflow de distribuição `49113184290` exige migração e atualização assinadas antes de publicar. Depois da publicação, o ensaio 146 → 148 preparado em `b498e4e` usa o feed público.

A continuação após o PR #5 inclui respostas parciais da Pesquisa em `08c92be`. O ensaio direcionado `49113549042` valida separadamente a combinação de fornecedores saudáveis e HTTP 503. A Stable 148 usa a árvore de `60015b5`.

A Stable 1.9.148 está publicada com o certificado original. A migração assinada e a atualização isolada passaram. A confirmação 146 → 148 pela aplicação e pelo feed público segue no run `49114292683`. [APK](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/download/v1.9.148/Hortencioflix-android.apk)

O ensaio 146 → 148 pelo feed público passou em Android 14 com os dados dos dois perfis preservados. A instalação da 1.9.148 num aparelho físico ainda não foi reportada. [Evidências](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49114292683)

Os estados de Pesquisa parcial passaram no ensaio Android `49114147660`. O lote está na branch de continuidade para a próxima Stable. A confirmação de foco e pesquisa em Roku 0.22.7 permanece pendente em aparelho.


## Retoma do lote Cinema — catálogo e gestão

Base d2de182: [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49171794686) com job Roku aprovado, incluindo Xtream; [sideload](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49171794566) aprovado. Android em execução na consulta inicial. Novo lote cobre Detalhes, Biblioteca, Pesquisa e Definições. Verificar HEAD, CI e capturas; não publicar nem mudar assinatura.


## Retoma Cinema — responsividade, Guia TV, ligação Roku

Base `2a65854`: [Platform CI 49172547995](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49172547995), Android JVM/lint/build e Roku aprovados, mobile falhou ao mudar para o segundo destaque; TV ainda em execução na última consulta. [Sideload 49172547950](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49172547950) aprovado. Base `d2de182`: mobile falhou no botão Ver detalhes em paisagem (run 49171794686). Este lote corrige disposição e reforça smoke sem suprimir falhas, melhora EPG e guia Roku. Duas classes Kotlin verificadas localmente com hashes iguais aos blobs e harness independente: 6 cenários, 10 000 janelas aleatórias; modelo Epg.Prog isolado, não Android/Gradle. Verificar HEAD, CI, capturas e hardware. Não publicar nem mudar assinatura.


## Retoma Cinema Web
Base 878dd8c: Roku CI e sideload aprovados; Android em execução à consulta. Lote seguinte: portal local, fixtures de segurança e estabilidade do carrossel. Revisar CI e capturas antes de publicação. Não mudar assinatura.


## Retoma Cinema — Home e CI

Base `0bd55cf`: [Platform CI 49174543020](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49174543020). Android build/JVM/lint, TV smoke, Roku e sideload aprovados; mobile falhou no segundo destaque após toque em hero_next. Artefacto android-smoke-mobile 16701716551: captura e XML antes/depois mostram botão visível e título 1/2 inalterado. Não prova a causa exata. Novo lote: snapshots/DiffUtil, sem animação global ou troca automática por padrão, opção em Definições, layout compacto, teste manual mais forte e concorrência CI por SHA. Confirmar build e UI no HEAD antes de fechar. Sem publicar, sem alterar assinatura.


## Retoma Cinema — âncora inicial
Base `fec584f`: [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49177003993), Roku, build/JVM/lint Android e TV aprovados; mobile falhou antes do primeiro toque, ao aguardar hero_title (linha 602). O artefacto 16703031660 mostra a fila de atalhos visível e o destaque fora da área inicial. Correção isolada da âncora quando a lista está no topo; não fechar antes do smoke. Marca em commits separados. Sem publicar ou alterar assinatura.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


## Cinema — marca Android/TV
Base 5db91de: compilação Android e validação Roku aprovadas na consulta; emuladores em execução (run 49243794832). Seis PNG de marca Android e TV integrados na revisão seguinte, sem mudança de geometria. Prosseguir Roku e gerador. Não publicar ou alterar assinatura.


## Retoma Cinema — marca multiplataforma
49b7ff2 integrou seis PNG Android/TV. Revisão seguinte integra os onze PNG Roku e a verificação integral do gerador. Fonte Poppins do APK anterior verificada pelo Git SHA 69a271028a83ddc2aefe605994a317645ff20806. Gerador e quatro testes executados localmente em Python 3.13/Pillow 12.3.0, com regeneração e --check de 30 recursos na árvore local. Confirmar igualdade dos ficheiros integrados e CI; hardware, motion e comparação com referências continuam abertos. Não publicar nem alterar assinatura.


## Retoma — marca verificada, movimento e CI (14/12/2026)
49b7ff2 integrou seis PNG Android/TV; 315d06e integrou onze PNG Roku e gerador. Todos os 30 recursos do Git foram comparados com a regeneração local: 27 hashes SHA-256 de pixels e três hashes de bytes coincidiram. Gerador e testes locais com SHAs 1a2386cffd69ef55d18e981827de32f1c4aaad65 e 4f905f6a1c60ceb2fc2e1cb14d761b3ac26d0ad4. Sideload 49246360093 aprovado; Platform CI 49246357995 falhou antes de criar jobs, reproduzido erro YAML no --only-binary=:all: sem bloco. Corrigido nesta revisão. Política CinemaMotionPolicy (SHA 0996d6f6cf5ebdc6d7b54dd3bc87976de2df141a) compilada localmente com 27 verificações; JUnit e fixture Roku no CI. Confirmar HEAD e hardware. Não publicar nem mudar assinatura.

## Estúdio de Definições da Roku
Retoma em `security/jacob-roku-settings-studio`: 0.22.22 agrupa opções mantendo as ações, mostra valores separados, preserva seleção nas secções e evita expor chaves. Validar na Roku física, sobretudo retorno de diálogos e seleção com movimento reduzido. Próximo ecrã visual: ficha do título e sua continuidade com o catálogo; não publicar.

## Sessão da Noite · Roku 0.22.23
Branch `security/jacob-roku-sessao-noite` retoma o Estúdio de Definições (árvore `8768003`). O protótipo HTML e a arte fictícia não são dependências do pacote. O ZIP inclui a fonte editorial própria derivada de Liberation Serif, com licença OFL, e máscaras geradas por `tools/brand/render_roku_session.py`. As duas fichas nativas partilham a linguagem da Home. O passo seguinte é integrar o guia em cima do vídeo mantendo um único stream, sem promover Stable. Ver matriz física em VALIDATION.md.

## Roku 0.22.24 · Substituição do Início da Sessão da Noite

A TV do proprietário rejeitou a versão anterior visualmente. O novo Início tem cartazes verticais e destaque desenhado para um catálogo com poucas imagens panorâmicas. A ficha Xtream ganha lista própria de episódios; detalhe de add-ons, leitor, Android e Stable não fazem parte deste lote. Critérios em [validação](VALIDATION.md#início-roku-02224--composição-com-cartazes).
