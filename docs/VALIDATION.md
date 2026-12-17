# Validação da recuperação em 12/12/2026

## Candidato 0.22.46 — gates integrados

Base 84594ef: Roku, Android, assets e smoke Mobile/TV aprovados no CI 50112093421. Novas fixtures: lote e cobertura de pesquisa, deduplicação, resposta recusada, falha temporária, ocultação/retoma, rótulo redigido, âncora de pesquisa e host de diagnóstico. CI do candidato deve confirmar compilação/lint, unitários, fixtures, empacotamento e emuladores.

Aceitação física: selecionar filme/série numa conta autorizada; verificar Home em FHD/HD, D-pad, contraste e ausência de sobreposição; pesquisar categorias até cobertura completa ou informar falha; trocar conta durante pedido; abrir/reiniciar/retomar; devolver foco; testar histórico de ida e volta com mesma conta e remoção/reprodução posterior; alterar senha e perfil; mudar áudio/legendas e confirmar OSD; testar indisponibilidade e pressão de memória/registo. A aprovação de mocks/emuladores não prova desempenho, aparência ou reprodução em TV física.


## Candidato 0.22.45 — journal Xtream

Novas fixtures Kotlin e BrightScript: identidade normalizada, duplicados/credenciais codificadas rejeitados, isolamento por conta, IDs válidos, progressos e estados terminais, limite 12, timestamps e payloads malformados. Testes adicionais de lease e permissões do conjunto de contas. CI e ensaios reais de SHA final pendentes. Verificar paridade do SHA-256 em firmware Roku, ida/volta, mudança de palavra-passe, retomada de episódio, foco e pressão sobre o registo; não inferir aprovação física do runner.


## Candidato Roku 0.22.44

Novos casos em XtreamVodAccountsTest: procura sem acentos, exclusão de categoria divergente, duplicado e conteúdo bloqueado, resposta sem resultados e recusa de categoria bloqueada. CI deve confirmar os testes e o empacotamento. Testar fisicamente continuidade de lotes, cobertura, cancelamento, mudança de conta, consumo de memória e latência; não confundir limites de engenharia com medições reais.


## Programa Cinema 0.22.43

Testes acrescentados: correspondência exata do histórico de título/vídeo, duração inválida; transporte de pesquisa por geração/perfil; rótulos de fonte sem URL; dimensões de arte Android; limite de sincronização depois do filtro; geometria da ficha e OSD. CI novo pendente. Testar TCL Roku HD/FHD e Android/TV reais, fornecedores autorizados, perfis/PIN, carregamento e erros, recuperação de posição e sincronização LAN. Não há benchmarks de memória ou fluidez nem capturas novas nesta alteração.

## Roku 0.22.42 — Home editorial

CI anterior 50102627878: PASS_CINEMA_SHELF, PASS_SESSION_EDITORIAL e PASS native geometry; falha final em release/test-evidence.py por manifesto 0.22.41/configuração 0.22.40. Novo teste de coerência no script geométrico, asserções de não sobreposição e contratos de âncora/âmbito. Novo CI pendente; TV física e screenshots continuam obrigatórios.

## Roku 0.22.41 — navegação contextual

Contratos acrescentados a CinemaShelfTest: vizinhos no início/fim, fila única, índices inválidos, destino vertical em fila curta/vazia, viewport perto do fim, retorno acima e identidade por ID perante categorias homónimas/renomeadas. CI do novo SHA pendente; testar visualmente 720p/1080p, overscan, D-pad, perfis e alteração de PIN durante tarefas. Sem alegação de medição de desempenho.

## Correção de CI 0.22.40

CI 50089889772 identificou a função de controlo parental fora do scope de AddonTask. A lista de termos continua definida em Config e passa explicitamente ao worker; ausência de política válida devolve amostra vazia. Novo teste confirma que uma entrada bloqueada não entra nem por retoma. Novo CI pendente.

## Roku 0.22.40

Novos testes: seleção alternada e recente de categorias, histórico limitado à fonte/título, amostra com retoma, geometria de palco e previews. Hardware pendente: tempo até primeiro conteúdo, conta Xtream real, mudança de fonte/perfil, retoma após player, navegação durante chegada de novas filas, texto/overscan HD/FHD, memória. Não medir desempenho por número de chamadas ou teste estático.

## Correção do CI 0.22.39

CI 50087583297 falhou na validação XML do texto de ajuda (símbolos de retrocesso não escapados); corrigido sem remover os testes. Reforço de isolamento de cache por perfil, atualização periódica sem concorrência e prioridade de mensagem de estado. Novo CI pendente.

## Roku 0.22.39

Testes adicionados: clipping, lacunas, sobreposições, limites de células, janela temporal, origem Xtream e geometria. Validar em TCL Roku: abrir guia com OK, deslocar horário, navegar página, selecionar canal, pesquisa, ausência de EPG, resposta atrasada, 401/403/429, fecho/minimização, reduced motion e OSD VOD. CI novo pendente; não equivale a teste de reprodução real.

## Roku 0.22.38 — critérios de validação

Testes offline: diretório deduplica categorias por tipo/ID, recusa conta, categoria não mistura IDs, identidade do filme, temporadas ordenadas (especiais/desconhecidos), mapeamento de episódio e geometria. Em hardware: abertura Filmes/Séries sem leitura global, OK/→, navegação rápida sem pedidos automáticos por cada foco, erros/timeouts/retry, pesquisa subset/índice geral, conta removida, retoma e próximo episódio, regresso à grelha e foco, consumo de memória e duração de abertura. CI novo pendente; não declarar aceitação física.

## Correção de CI 0.22.37

O CI 50082360553 compilou Roku, mas não concluiu CinemaShelfTest. Elimina-se a conversão float na fronteira do orçamento e acrescentam-se diagnósticos às asserções; mesmos limites e testes. CI do novo SHA ainda por validar.

## Evidência física e correções 0.22.37

0.22.36: aparelho TCL Roku mostra Home, VOD, canais (15.000/269 categorias) e definições; screenshot não comprova reprodução ou conclusão da consulta VOD. UI reprovada por truncamento, hierarquia e discrepância da referência Netflix. Não tratar os 15.000 como contagem total do fornecedor (cap existente). Testes novos: nav bounds, colunas definições, geometria portrait/wide, cache budget/TTL/isolamento, parsing seguro de metadados. Ensaiar 0.22.37 em dispositivo: texto em todos os destinos, navegação Home → filmes → séries, reuso da cache e reload, limites de memória, fornecedor sem sinopse/backdrop/429, mudanças de fonte, recuperação e reprodução. CI novo pendente.

## Cinema Glass integração 0.22.36

CI base 9b1746f: Roku, recursos de marca e Android build aprovados; emuladores em execução. Testes novos incluem política de proteção de superfícies explícitas, referências de assets, contraste de foco, geometria e tipos dos nós dinâmicos do guia. Validar dispositivo real: Home → ficha → voltar, rail, pesquisa/filmografia, biblioteca, VOD direto, canais, EPG, OSD e mini-player, próximos episódios, legendas/áudio, menus, reduced motion, falhas de artwork, conta/perfil, HD/FHD e memória. Não equivale a certificação visual.

## Correção do CI Cinema Glass

O commit 30c1b0c falhou na compilação Roku porque `step` é uma palavra reservada BrightScript. Renomeada para `delta` na política de navegação, sem desativar verificações. Marca aprovada; aguardar CI do SHA corrigido.

## Cinema Glass Roku 0.22.35

Testes incluídos: cinemaGlassMove limites/filas vazias/colunas, destinos direct/add-on, geometria 16:9/fallback e 9-patch transparente. CI novo pendente. Ensaiar D-pad repetido, OK durante carregamento, Up/Back/Left, fonte/perfil removido, títulos longos, poster ausente, reduced motion, overscan HD/FHD, desempenho e memória em aparelho real. Não confundir testes de lógica com renderização SceneGraph.

## Cinema — compatibilidade e episódios diretos

Base 4009544: Lint NewApi bloqueou Android; Roku/marca passaram. Novo lote: executar CI sem suprimir Lint; API21/22, foco/recycle, falha backdrop e poster, episódio longo/paginação, filtros vazios, especiais, conta removida enquanto painel aberto, cancelamento e retoma. D-pad, fontes e screenshots reais pendentes.

## Cinema — expansão de cartões e retoma

Base 5023d1b: cinco jobs aprovados no CI 49993070820. Novo candidato: testes de geometria Kotlin/BrightScript incluídos; executar CI, D-pad esquerda/direita/cima/baixo, retorno da ficha, lista personalizada/reordenada, seleção por perfil/fonte, artwork ausente/falhado, texto grande e redução de movimento. Roku físico e screenshots pendentes.

## Cinema — continuidade Home e ficha

Validar poster ausente/falhado/pronto em foco, títulos longos na ficha direta, texto grande Android e regresso à Home. CI e hardware pendentes.

## Cinema Experience — composição adaptativa

- Testes novos: altura em 360/560 dp e limites do palco Roku. A executar no CI do commit.
- Manual: 360/412 dp, paisagem curta, fonte 200%, poster vertical/ausente, fila Continuar a ver; TV 1080p e Roku físico com foco rápido e redução de movimento. Não marcar aprovado sem capturas reais.

## Correção de integração do lote de episódios

O [CI c95400a](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49987796330) falhou em compileDebugKotlin porque um adaptador público expunha EpisodePresentation interno. Tornou-se privado, mantendo os testes. Acrescentada guarda de IDs da página solicitada durante o diff. Confirmar nova compilação, testes e foco. O job Roku de 9f5a7fa aprovou antes do ajuste de contagem; executar novamente para o SHA exato.

## Ficha de episódios Roku 0.22.29

- EpisodeDetailsTest: ordenação, duplicados, extras, ID explícito, histórico com ID inexistente e progresso limitado. Executar CI do novo SHA.
- Em Roku física, abrir série com várias temporadas, focar episódios rapidamente, verificar sinopse/estado/contagem, fonte do episódio e retorno. Alternar títulos e temporadas enquanto traduções estão pendentes; confirmar que nenhuma resposta antiga contamina a ficha. Testar séries só com extras, título longo, episódio sem sinopse, histórico com ID inválido e 720p/1080p.
- A ficha Xtream direta e TimeGrid integral não são abrangidos. Não declarar aceitação visual antes de capturas reais.

## Temporadas e episódios Cinema Android

- EpisodePresentationTest: ordem, extras, IDs repetidos, páginas de 24 sobre 1001 entradas, filtros e progresso inválido. CI do SHA novo pendente.
- Em mobile e TV: série com mais de 24 episódios, filtros Todos/Por ver/Em curso/Vistos, vazio, extras, contagem, avançar/voltar páginas, rotação e retoma, seleção inicial no episódio em curso. Abrir fontes num episódio e regressar sem selecionar outro; confirmar que filtro não altera reprodução. Alterar perfil e conferir invalidação. Validar foco D-pad, letra ampliada e TalkBack.
- Ficha Xtream direta é independente, não abrangida neste commit. A paginação limita as linhas, não o tamanho da resposta do fornecedor. Não certificar UI sem capturas.

## Painel temporal Roku 0.22.28

- Testes LiveGuideTest: ordem, expiração e ausência de agenda. Executar CI do novo SHA.
- Em Roku física: alternar seleção, verificar nomes e horários locais, programa atual e futuro, progresso, intervalos ausentes e transição no limite; fechar guia sem alterar emissão, pesquisar sem resultados e reabrir. Confirmar legibilidade, foco e vídeo visível em 720p e 1080p.
- Limite explícito: até três intervalos do snapshot; não é EPG integral nem grelha paginada. Nenhuma nova chamada de rede.

## Player Cinema e guia Android

- CI base 2d30877: mobile chegou à reprodução e ao ajuste de legendas, mas falhou em check_audio_preference (run-as exit 1). Não se comprovou causa. Novo smoke tolera falhas transitórias de leitura/parse dentro do mesmo prazo, ainda exige áudio por título e preferência global inalterada.
- PlaybackPresentationTest: estado antes de ready, erros, limites EPG, duração desconhecida/curta e overflow de seek. ChannelPickerPolicyTest: acentos, múltiplas palavras, número e limite de consulta. Executar no novo SHA.
- Em mobile/TV: abrir filme/série/gravação/canal, confirmar título/estado e resolução do vídeo, buffering/pausa, mudança de fonte sem qualidade anterior; confirmar EPG ausente/expirado. Procurar canais e favoritos, consultar próximo programa, alterar consulta rapidamente e selecionar só após os resultados. OK em TV abre o guia quando controlos ocultos; fechar sem trocar emissão. Verificar PiP/suspensão, retorno de foco, TalkBack, fontes grandes e ecrã com cutout.
- Não afirmar qualidade visual ou desempenho sem capturas e medições em hardware. Nenhuma mudança de assinatura ou versão Stable.

## Destinos Cinema e catálogos Android

- HomeDestinationPolicyTest: fontes exclusivas, híbridas, indisponíveis e perfil infantil. CI deve executar as novas asserções e smoke D-pad atualizado.
- Android mobile: com fontes exclusivas Xtream/M3U/add-ons, abrir Filmes e Séries pelo Início (incluindo sem destaque); verificar a origem, tipo e conta. Em híbrido escolher uma fonte, mudar a configuração antes de confirmar e verificar rejeição. Repetir em paisagem pelo menu superior, fonte indisponível e perfil infantil. Alterar rapidamente tipo/catálogo/género com resposta atrasada; não misturar páginas e preservar posição durante paginação.
- Android TV: percorrer os oito destinos por D-pad, regressar ao destaque e verificar foco/captação da arte; alternar toque/comando e movimento reduzido. A verificação de snapshot idêntico não prova a restauração de foco de todas as filas quando os dados mudam.
- Inspecionar capturas e desempenho no aparelho; validar artefactos do SHA exato, sem promoção pública.

## Pesquisa do guia e menu Cinema — Roku 0.22.27

- Base b117860: job Roku aprovado, ZIP 0.22.26 confirmado; não equivale a ensaio físico. Nova suíte GuideSearchTest cobre acentos, palavras, número, seleção e mapeamento; CI novo pendente.
- Em Roku real: abrir guia em canal com vídeo, pesquisar “RADIO angola”, número e consulta inexistente, navegar pelas sete linhas e confirmar o canal original. Repetir com diálogo aberto durante mudança de media, suspensão e minimização. Menu comum: título longo, listas vazias/longas, foco em zero ou índice explícito, Voltar e 720p/1080p. A busca usa EPG existente e não implementa TimeGrid/EPG integral.
- Inspecionar capturas e desempenho no aparelho; validar artefactos do SHA exato, sem promoção pública.

## OSD Cinema e guia — Roku 0.22.26

- Base 58677f0: job Roku concluído com sucesso, ZIP 0.22.25 disponível; ainda sem ensaio de hardware. Novo contrato PlayerPresentationTest cobre tipo, estado, início não confirmado, pausa, buffering, erro, duração ausente, posição negativa e excedente. O CI do novo SHA deve confirmar execução.
- Em hardware com filme/série/gravação, confirmar duração/posição real, troca de título sem progresso anterior, pausa, avanço e retoma; verificar que o OSD não altera o transporte nativo.
- Em canal ao vivo com e sem EPG, confirmar intervalo atual, barra e atualização após mudança de programa. O guia lateral deve mostrar o intervalo do canal selecionado sem trocar a emissão, permitir abrir pelas opções, e não deixar Play/FastForward/Rewind escapar durante a seleção.
- Verificar sobreposições, contraste, texto longo, movimento reduzido, 720p/1080p, retorno do guia e minimização/suspensão/fecho. Sem novos pedidos EPG. Não considerar o teste interpretado como prova de imagem ou foco físico.

## Guia lateral em direto — Roku 0.22.25

- Contratos LiveGuideTest: lista vazia, canal único, início/fim, página de sete, janela central em 10 mil canais. A execução do novo SHA no CI está pendente.
- Em hardware: em emissão IPTV autorizada, abrir OK, percorrer 30 canais sem alterar vídeo/áudio, avançar páginas, observar marcador do canal atual, selecionar um canal diferente e confirmar uma única mudança. Voltar sem confirmação deve manter o canal anterior; OK no mesmo canal não deve reiniciar.
- Confirmar EPG atual/seguinte, ausência e expiração de dados, nome longo, 720p/1080p, comando físico, transição para miniguia, opções e zapping direto. Minimizar, suspender e fechar devem remover a sobreposição e parar o seu temporizador. O guia não carrega programação nova de rede; não se afirma que a cobertura EPG é completa.
- Comparar capturas do aparelho; a prova de compilação/interpretação não certifica o foco, a camada do vídeo, a legibilidade nem a fluidez física.

## Sala HJ · movimento na Roku

- Contratos locais: arte atrasada, URI diferente e mudança de perfil/fonte não podem confirmar uma transição obsoleta; estados com movimento reduzido e Home escondida não animam. Validar alvos, durações e recursos do pacote. O ZIP não contém o GIF demonstrativo.
- Ensaio físico: com o comando, mudar de cartaz rapidamente numa rede lenta; não deve piscar a preto, parar a navegação, reaparecer uma capa de fonte anterior ou abrir outro título. Testar uma arte panorâmica, uma capa vertical, capa indisponível, mover Esquerda/Direita para o rail e regressar da ficha. Repetir com «Reduzir movimento» e em 720p/1080p.
- A validação visual em aparelho, fluidez e memória em modelos Roku mais antigos continuam em aberto. Referências de princípios: [Apple tvOS Human Interface Guidelines](https://developer.apple.com/design/human-interface-guidelines/designing-for-tvos) e [documentação de animação SceneGraph](https://developer.roku.com/dev/docs/animationbase).

## Da Home diretamente ao título Roku

- Em uma lista real grande cujo cache integral não é reutilizado, escolher um filme na Home. OK abre a ficha do mesmo filme; «Ver filme» no destaque e Play no cartaz abrem o leitor diretamente. Nenhum dos três deve mostrar «A carregar a lista», categorias ou uma conta diferente.
- Selecionar uma série com episódios no provedor: a ficha deve consultar apenas o identificador desta série. Para M3U com episódios agrupados já presentes, confirme que nem esse pedido é necessário. Voltar à Home conserva o cartaz; após ver um episódio, voltar à ficha conserva a seleção/página. Retirar a conta durante a consulta não pode iniciar um vídeo nem mostrar dados de outra origem.
- Contrato local: chaves iguais entre filme e série, URL exato do filme, política/conta/perfil distintos, controlo parental, pedido de episódio e posição no progresso. O arquivo e os contratos não comprovam a reprodução física. Em dispositivo, repetir também fonte indisponível, filme sem cartaz e ação em título retomável.

## Filmes, Séries e TV ao vivo no primeiro nível

- Na Roku, utilizar os três atalhos a partir da Home. Com Só Xtream ou Só M3U, Filmes abre apenas filmes e Séries abre apenas séries da conta/lista selecionada, incluindo em grupos mistos, pesquisa e histórico. O modo híbrido filtra apenas o Início já carregado; não inventa fontes de reprodução. «Início» repõe todos os tipos.
- Em TV ao vivo, mudar foco rapidamente entre canais com e sem EPG. A coluna deve trocar logo de canal, nunca preservar o programa do anterior, mostrar horários/progresso quando disponíveis e distinguir ausência de informação. OK abre o leitor; * mantém as opções e o guia preexistentes. Confirmar em aparelho o D-pad, overscan a 720p/1080p e nome longo.
- Os contratos locais validam destinos, categorias e contagem/tipo das filas mistas, e o progresso do programa. Não existe ainda vídeo a correr por baixo deste guia. Nenhum resultado está a ser apresentado como prova em aparelho.

## Catálogo Cinema das listas Roku

- Na mesma fonte, abrir **Catálogo → Todos os filmes**, navegar pelas páginas, usar «Ir para página» nas opções e abrir um título; a capa e os detalhes devem corresponder ao cartaz focado. Comandos: OK abre ficha; Play no cartaz serve de atalho; Voltar fecha ficha no mesmo cartaz.
- Entrar num título direto da Home e confirmar que abre a ficha exata (não apenas uma categoria), incluindo título em página posterior. Em série, entrar nos episódios, reproduzir um episódio autorizado, regressar ao mesmo episódio, depois voltar à mesma página/cartaz da série. Testar 720p/1080p, capas ausentes, fonte a mudar e movimento reduzido.
- Os contratos offline validam limites de paginação, metadados da lista, tipo/ação da ficha e invalidam um cartaz se mudar a revisão, a página ou a chave. Não verificam o desenho nem a navegação em hardware. As versões em que a Pesquisa Android não compilou foram 2f2cb4c e seu descendente dd5eb62; o novo SHA deve provar compilação e emuladores.

## Home Cinema Roku · rail e palco editorial

- Regenerar e comparar 10 recursos; o contrato BrightScript cobre larguras do menu, limites da navegação horizontal e geometria/tipo da arte de destaque. A composição visual ilustrativa é uma referência de layout, não captura de Roku.
- Em Roku real, medir 720p/1080p: iniciar com e sem catálogo; da coluna 0 pressionar Esquerda para abrir menu, Cima/Baixo para escolher e Direita para regressar ao mesmo cartaz. Da coluna 1 pressionar Esquerda deve ir ao cartaz anterior. Testar Voltar, foco após sair de Detalhes, pressão rápida e elenco de atalhos no modo direto e híbrido.
- Verificar cartaz vertical, fundo panorâmico mais claro, título longo, sinopse tardia, modo movimento reduzido e mensagem de leitura incompleta. As referências de TV ao vivo com vídeo e guia vertical continuam para lote independente.

## Recuperação do catálogo Xtream na Roku

A fotografia da versão 0.22.14 mostrava «Consulta Xtream incompleta», não uma lista comprovadamente vazia. No código anterior, HTML, timeout e HTTP 5xx do pedido agregado não acionavam a recuperação por categoria. O limite antigo de quatro categorias podia ainda excluir todo o conteúdo se só as seguintes funcionassem.

As fixtures do interpretador simulam falha das duas consultas gerais e confirmam recuperação de filmes na categoria 7 e séries na 8, isolamento entre contas, M3U da própria conta sem canais ao vivo, bloqueio do fallback após 401/403/429 ou negação dentro de um JSON e expiração do cache. Não medem a rede no televisor. A versão 0.22.16 usa até dois pedidos simultâneos, até 12 categorias por tipo e reutiliza catálogos recentes até 4 500 títulos; não promete leitura de todo o catálogo se ultrapassar os limites. Teste físico: medir primeira leitura, entrada seguinte em Catálogo e recarregar; confirmar filmes, séries, acesso a episódios e nomes/botões completos. Sem usar credenciais nos relatórios.

## Pesquisa e regresso ao cartaz

- Android mobile e TV: verificar contagens Todos/Filmes/Séries, filtro vazio e recuperação, regresso de Detalhes e recriação com cartaz visível. O smoke exige reter o filtro vazio em retrato/paisagem; a precisão visual do regresso num catálogo paginado continua por observar. Trocar de perfil deve limpar o termo anterior na interface.
- Roku: consultar «ÁGUA» e «agua» numa lista de teste, em Todos e em Só séries. A categoria anteriormente visitada não restringe a pesquisa. Voltar de episódios deve recuperar a lista e o item; reabrir a pesquisa pré-preenche o termo; «Limpar pesquisa» volta às categorias. Trocar de conta com o teclado aberto não deve aplicar a consulta antiga. Confirmar no aparelho o foco, o comprimento das etiquetas e o regresso: o interpretador valida texto e identidade, não SceneGraph físico.

## Experiência da fonte do catálogo

- Android: verificar a faixa em Início e Pesquisa para Alpha e Beta, o atalho direto para Conteúdo e aviso quando a conta escolhida desaparece. O smoke mobile captura estes estados. A verificação Android TV captura a Home com conta removida e a secção Conteúdo.
- Roku: o contrato Cinema comprova rótulos, destinos e estados. Em hardware, a partir do menu, descer até «Escolher fonte», abrir uma lista, voltar ao mesmo ecrã, e repetir com erro e recuperação parcial. Verificar 720p/1080p, texto longo, foco e regresso pelo comando. Nada destes testes locais prova layout em hardware.
- Rever as capturas do SHA exato em retrato, Android TV e Roku; ter em conta o tamanho elevado da fonte e a legibilidade de mensagens. Não promover a Stable nem alterar assinaturas.

## Remoção de conta durante pedido de catálogo

Kotlin local: resposta atrasada de A não substitui B; A → B → A exige um novo pedido; mudança de âmbito já invalida resposta antes de receber notificação da preferência. Roku BrightScript verifica coincidência de perfil e fonte, troca, remoção e restrição infantil. Estes são testes de contrato, não medições de UI.

O servidor local de teste segura a resposta da conta A e comprova que só a liberta após o sinal da fixture. O smoke mobile estende a execução com remoção real em **TV ao vivo → Listas → Remover uma lista**, depois volta à Pesquisa e exige mensagem de fonte indisponível sem títulos de A ou B. Antes de concluir HF-04-01a/HF-12-03, verificar job do SHA exato, Android TV por D-pad e Roku físico com troca de perfil e pedido de episódios pendente.

## Regresso da auditoria · legendas, M3U e identificação de conta

Base `b1d10e0`: [Platform CI 49351939538](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49351939538) aprovado 5/5. O teste da interface trocou duas contas por Definições e verificou que Início/Pesquisa apresentavam só a conta atual. Os dados eram sintéticos.

No novo lote, testar uma primeira fonte com inglês e uma fonte de reserva com PT-PT; o resultado deve conservar ambos, na ordem da preferência. Se a reserva falhar, conservar inglês. O Português genérico não serve como prova de PT-PT. Validar uma categoria M3U mista com filme e série em filas separadas, e a identidade de uma conta com query reordenada ou palavra-passe substituída. Revogar a conta selecionada e deixar outra configurada: não mostrar a segunda automaticamente. Se houver duas configurações da mesma conta, conservar a ligação selecionada quando existir e exigir escolha se ficar ambíguo.

Os testes de contrato não são prova do serviço de legendas real, de reprodução específica por episódio nem do comando num Roku. Permanece pendente o cenário de remoção durante um pedido em curso no aparelho.

## Catalogo por fonte e legendas independentes

Testes locais: contrato Kotlin para seleção de fonte e conta, tipo não elegível e perfil infantil; suíte Cinema Roku para classificação URL, filas por tipo, deduplicação, regra parental e ausência de URL de vídeo nas linhas expostas. CI de compilação e ensaio físico são evidências distintas.

O smoke mobile também muda «Só Xtream» pela interface, seleciona A e depois B, e exige que Início e pesquisa por «Filme» apresentem apenas o título da conta escolhida. A fixture continua a validar reprodução, regresso e rotação antes da troca. Este ensaio não prova ausência de resultados em todos os fornecedores; a remoção de conta durante um pedido e a experiência Roku real continuam na matriz manual.

Matriz de aceitação mobile/TV/Roku: partir de um catálogo e histórico híbridos; escolher só Xtream e conta A; confirmar que Home, Pesquisa e retoma não trazem B ou add-ons, incluindo um cartaz sem arte. Alternar para B durante um carregamento e voltar; não restaurar dados de A. Remover B sem escolher substituta e confirmar que nenhum catálogo surge automaticamente. Em Roku escolher Filmes/Séries na coluna, usar pesquisa com e sem acentos e voltar à mesma lista. Abrir um título conhecido, pedir legendas externas sem conta TorBox e verificar o idioma/episódio; nenhum resultado de OpenSubtitles deve aparecer como filme ou fonte de vídeo. Repetir com M3U e com Híbrido. Validar fornecedor real e hardware separadamente.

## Xtream Roku 0.22.10 · aceitação

O interpretador cobre duas contas com os mesmos números de filmes e séries, recuperação de catálogo vazio e demasiado grande, categorias limitadas, falha parcial, recusa após já obter filmes, separação de URL de reprodução e episódios planos/agrupados. BrighterScript valida os componentes. O interpretador não instancia comandos SceneGraph nem reproduz vídeo num Roku.

Ensaio físico: em TV ao vivo, escolher Listas → conta Xtream → Filmes e séries. Selecionar duas contas autorizadas e verificar os títulos e a origem da reprodução. Abrir uma série numa segunda página, premir Voltar e confirmar a série em foco. Repetir saindo antes de a consulta de episódios terminar; não deve reabrir. Confirmar erro de credenciais distinto de consulta incompleta. Não publicar a partir destes testes.

## Percurso Android Xtream: duas contas, reprodução e regresso

Base `a0bf988`, com APK debug e ZIP Roku gerados no [Platform CI 49344459588](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49344459588). O lote seguinte acrescenta 16 verificações Kotlin locais de conta, recuperação e ordenação, e uma verificação HTTP Python da nova fixture.

O CI mobile executa `scripts/android-catalog-smoke.py --xtream`: instala a app debug, seleciona A e B pelo ecrã real de Definições, testa a recuperação de A com falha parcial e B com catálogo agregado, exige o caminho de reprodução da conta selecionada no servidor e verifica frames descodificados, episódios, regresso com filtros e rotação. Os números de filme/série são iguais nas duas contas. A passagem da fixture HTTP local não equivale à passagem do percurso no emulador. A remoção de conta durante uma consulta, a navegação física por comando e fornecedores reais mantêm-se pendentes.

## Xtream Android e empacotamento Roku · 14/12/2026

O CI do lote anterior passou a compilação estática e as regressões Roku, mas recusou o ZIP por versão divergente. O teste Python verifica a configuração e o manifesto rastreados logo no ciclo de testes, sem substituir a conferência do artefacto. Não interpretar o ZIP prévio como aprovado pelo CI.

Os testes Kotlin da recuperação distinguem lista vazia válida, seleção explícita, falha parcial, cancelamento, erro permanente e limites. O teste físico permanece aberto: configurar A/B com títulos ou IDs coincidentes; filtrar uma categoria em A, reproduzir um filme e um episódio, voltar e rodar o ecrã; manter a pesquisa e a categoria. Alternar para B, repetir, remover A durante uma consulta e alternar para perfil infantil. Nenhum resultado de A deve aparecer após a desativação; uma resposta parcial deve continuar navegável. Cobrir Android mobile e D-pad.

## Lote Pesquisa Roku · 14/12/2026

**Código e validação automatizada:** BrighterScript e 13 suites no interpretador local. As duas suites novas verificam os estados visuais da consulta, filtro sobre o snapshot, normalização e limites, e executam o `loadSearch` real com transporte simulado: fonte vazia mas válida, fonte inoperante, consulta parcial, manifesto sem suporte e catálogo com parâmetro adicional. O ZIP de desenvolvimento 0.22.9 é criado com o empacotador do repositório e validado com `unzip -t`. Não é validação física nem de fornecedores reais.

**Roku físico:**
1. Pesquisa → escrever → direita para a barra → escolher Séries → baixo para os cartazes → Detalhes → Voltar. Confirmar mesmo resultado e filtro. Sair da Pesquisa e reabrir no mesmo perfil; confirmar o filtro. Noutro perfil, confirmar independência.
2. Consultar dois add-ons de teste autorizados; interromper um durante a pesquisa. Confirmar que os resultados do outro ficam disponíveis e assinalados como parciais. Depois reativar e escolher Repetir. Comparar com pesquisa sem resultados e configuração sem add-ons pesquisáveis.
3. Introduzir duas pesquisas em sequência quando a primeira estiver lenta; só a última deve aparecer. Fechar enquanto carrega e voltar a abrir; a resposta antiga não deve aterrar no novo ecrã.
4. Abrir Filmografia com e sem integração que confirma elenco. Confirmar que a fallback por nome não se apresenta como filmografia confirmada. Verificar configuração com movimento reduzido, navegação de comando e layout HD/FHD.

## Movimento do destaque na Home Roku · HF-10-09

O interpretador cobre título inicial, mudança de título, mesmo título, tipos distintos com o mesmo ID, destaque vazio e redução de movimento. Não mede frames nem executa SceneGraph.

Ensaio físico pendente: abrir um título, voltar ao mesmo cartaz e aguardar a atualização do catálogo ou do progresso; o texto não deve voltar a deslizar. Mudar para outro cartaz para observar uma transição. Ativar movimento reduzido e repetir; a mudança visual deve ocorrer sem translação ou fade. Com rede lenta, abrir Detalhes antes de a imagem terminar; o carregamento em segundo plano não deve iniciar um fade da Home oculta.

## Regresso ao cartaz na Home Roku · HF-12-03

O teste BrightScript cobre filas homónimas com o mesmo cartaz, fila removida, mudança de nome, entradas com mesmo ID e tipos distintos e fallback inequívoco do cache anterior. A validação BrighterScript inspeciona os componentes SceneGraph, mas não executa um comando num Roku.

Ensaio físico pendente: com duas fontes autorizadas de teste e o mesmo filme nas duas filas, selecionar o segundo catálogo, abrir Detalhes e voltar; confirmar a mesma fila e o mesmo cartaz. Repetir após reprodução que faça aparecer «Continuar a ver» e após um recarregamento que remova a fila; verificar que não é escolhida a fila homónima indiscriminadamente. Registar modelo e versão do Roku OS. Não instalar por cima de outro sideload necessário sem conservar o respetivo ZIP.

## Integridade de sincronização — 13/12/2026

Commit `de018c8`: os quatro jobs do [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740905) passaram, incluindo Android mobile/TV e validação Roku. O [runtime Android–Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740794) e o [sideload](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49165740795) também passaram. São ensaios automatizados e fixtures, não prova de execução em Roku física. A escrita LAN v1 deixou de ser aceite no novo código; requer atualização coordenada.

## Sondagem de reprodução — lote em validação

A base anterior revelou chamadas de corrida fora do ciclo de vida, rejeição de playlists HLS pequenas e risco de transferências Roku quando Range é ignorado. O novo lote inclui regressões JVM e BrightScript para HLS, respostas temporárias, vídeos curtos e limite de leitura. A execução da nova árvore e os ensaios físicos estão por confirmar.

## Compatibilidade Android–Roku e restauro

A comparação da tag `v1.9.150` (`47d7d36`) com o HEAD inicial `3593931` confirmou que os quatro commits de normalização estavam presentes apenas na continuidade. Comparei o handler `handleSync` do código Roku 0.22.2 (`fa47ef0`) com o do ZIP público Roku 0.22.6. É o mesmo código para `/sync.json` e `/sync` na porta 8889, com resposta JSON v1. O ensaio Android usa esse formato, respostas ECP de referência e um instalador Digest simulado. [CI Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49132741745)

O Android agora distingue o registo Roku das preferências Android. A cópia Android v2 inclui perfis secundários. O formato Android v1 continua legível. As definições ausentes na cópia são conservadas. Em Android 14, o PR #7 aprovou uma cópia cifrada com reposição de histórico e progresso, um perfil local mantido fora da cópia, uma sincronização v1 simulada e casos do instalador Digest. Falta verificar o seletor de ficheiros com uma cópia afetada do proprietário. [Ensaio do PR](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49132754770)

HF-08-09. O APK de teste exato do PR #7 também passou no percurso de Definições em emulador Android 14. As ações de colar e escolher um ficheiro pelo seletor de documentos restauraram uma cópia Android v1 de teste, com reposição da preferência de áudio. [Execução](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135096286) · [Capturas](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135096286/artifacts/16685391016)

O HTML real de `ServerTask.brs` foi renderizado em Chromium a 390 × 844. A página final apresenta etiquetas persistentes, ligação direta ao restauro, seleção do JSON e validação do código antes da submissão. O ensaio usou uma cópia de teste no navegador e as verificações de rotas correram no interpretador BrightScript. A gravação no registo, a cena na televisão e a ligação ao dispositivo aguardam hardware. [Antes](evidence/roku-web/before.webp) · [Depois](evidence/roku-web/after.webp) · [Restauro](evidence/roku-web/restore-after.webp)

HF-03-12 e HF-12-06. O painel de TV ao vivo de `821e7ce` usa o horário do programa para mostrar o título, o progresso e a emissão seguinte. O interpretador confirmou a transição, a lacuna entre programas e a expiração do guia. A validação BrighterScript passou. O leitor e a animação por comando aguardam Roku físico. O ZIP 0.22.8 de sideload sem assinatura tem SHA-256 `481d94702ca6a53aa1099846396cac80d099464611a9bce8ada1daa17c2051ac`, confirmado após descarga. [ZIP Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49133104913/artifacts/16683624347)

### Stable 1.9.152 publicada

O PR #7 passou os seis checks e entrou em `aa58e1a` com a mesma árvore. O APK público tem o identificador `com.hortencioflix.tv`, código 152, certificado original e SHA-256 `29ae559ef8e6fe0ff9f3d4cae34add7f6cdb1589038927d6f255f1ee3d2e1f46`. A migração assinada e a atualização isolada passaram. O manifesto público é idêntico ao candidato. O ZIP público manteve os mesmos bytes da Roku 0.22.6. [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49134128198) · [Release](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.152)

HF-16-03, HF-16-05, HF-16-06, HF-16-08 e HF-16-13. O ensaio pós-publicação em Android 14 instalou a Stable 1.9.150, semeou os dados de teste em dois perfis e usou o feed público. A aplicação anunciou a 1.9.152, transferiu o APK com o SHA-256 esperado e abriu o instalador Android. A nova versão arrancou com os dados dos dois perfis preservados. [Execução](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135324321) · [Evidências](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49135324321/artifacts/16685446534)

## Detalhes e gravações Roku 0.22.7

| IDs | Código e verificação | Resultado |
|---|---|---|
| HF-04-03, HF-04-03a, HF-11-09, HF-12-05 | `71142bd`, Platform CI Android e Roku, seis casos BrightScript | Os quatro jobs passaram. O Android 14 mobile recebeu respostas HTTP 503 do fornecedor de teste, apresentou «Repetir consulta» e voltou a consultar. O ensaio TV verificou o guia e o foco de pesquisa com D-pad. BrighterScript passou e o interpretador confirmou a classificação. Foco Roku requer aparelho. [Execução](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49117440510) |
| HF-03-13, HF-12-06 | `7538589`, `roku/tests/ProgrammeArchiveTest.brs`, BrighterScript 0.73.9, ZIP de teste | 17 verificações no interpretador, incluindo retenção, endereços inválidos e três casos XMLTV. `unzip -t` passou. SHA-256 `f05d47349073f292295f777c39e927b646565007aae6635c440e07437982782a`. Teste sem assinatura para instalação em modo de programador. Foco, arranque do vídeo e zapping precisam de Roku físico. |
| HF-07-03, HF-07-06, HF-12-02 | `852a03d`, BrighterScript 0.73.9 e ZIP de teste de `0958085` | Validação estática e teste de integridade passaram. SHA-256 `ba5e84f4e8d95c5dcaf6870595b3b0568a60b46b4e20f6bfaddd69167044e003`. Confirmar em aparelho a navegação, o isolamento de perfis e a retoma. [ZIP 0.22.7](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49118617207/artifacts/16677438579) |

A janela da grelha Roku inclui até duas horas anteriores para canais com arquivo M3U. A retenção do fornecedor continua a determinar se a ação está disponível. O URL de reprodução fica em memória. O arquivo Xtream continua pendente.

A comparação em Android 14, com duas capturas de 1080 × 2340, mostra que o estado anterior deixava a área de fontes vazia sob o título. A nova captura apresenta explicação e botão âmbar visíveis sem fechar o painel. Foram comparadas `catalog/details-unreachable.png` e `catalog/details-recovery.png`. Os modelos originais do proprietário continuam indisponíveis entre os anexos e recursos do projeto consultados. [Antes](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49094666793/artifacts/16668636045) · [Depois](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49117440510/artifacts/16677448494)

O CI de `71142bd` aprovou 81 testes JVM e registou zero erros de lint. Os 201 avisos tinham as mesmas regras, mensagens e ficheiros do CI da 1.9.148 validada. São 93 de internacionalização, 57 de correção, 40 de desempenho, 8 de usabilidade e 3 de acessibilidade. Os avisos de acessibilidade abrangem dois gestos de toque e o painel de fontes. [Relatório 1.9.148](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49094666793/artifacts/16668172551) · [Relatório de 71142bd](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49117440510/artifacts/16677099452)

HF-11-11 e HF-17-02. Na branch de continuidade, os dois painéis em paisagem passam a ser posicionados acima da barra de navegação. O fundo vem do tema Android. `assembleDebug` e `lintDebug` offline passaram, com 185 avisos e zero diagnósticos no layout em paisagem. A comparação das capturas de 2340 × 1080 confirmou os dois painéis e o botão «Ver tudo» com 132 px de altura nas duas imagens. A anterior usou rotação do emulador, e a nova usou uma resolução lógica larga. [Antes](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49094666793/artifacts/16668636045) · [Depois](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121245817/artifacts/16678539356)

O PR #6 em `833f1f5` passou nos quatro jobs e foi integrado em `47d7d36` com a mesma árvore. O teste de áudio passou após a correção da leitura de preferências no ensaio. A distribuição Stable foi acionada para o SHA integrado com a publicação dependente dos gates de assinatura, migração e atualização isolada. [Checks](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49119118427) · [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49120506647)

### Stable 1.9.150 publicada

HF-16-03, HF-16-05, HF-16-06, HF-16-08 e HF-16-13. O candidato, a migração assinada, a atualização isolada e a publicação passaram em `49120506647`. O APK tem package `com.hortencioflix.tv`, versão 1.9.150, código 150, SHA-256 `4472be4b6cdf82d11d8ab34a6600308010d279b0ce3129afcb2caa77d1bac921` e certificado original `16b673df3cac3770318df805a696998849419e876b0b3ed5c90c705f13b43e67`. O manifesto público é idêntico ao candidato autenticado. O ZIP público continua na Roku 0.22.6. [Release](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.150) · [Execução](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49120506647)

O ensaio em Android 14 instalou a Stable 1.9.148 de referência, usou o feed público e confirmou a descoberta da 1.9.150 pela própria aplicação. O APK transferido tinha o SHA-256 do candidato. A instalação preservou os dados de teste dos dois perfis. Falta confirmação num aparelho físico para a 1.9.150. [Evidências](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121845458/artifacts/16679821395)

HF-07-03 e HF-12-02. `622b899` abre a Biblioteca Android TV a partir do Início, em filas para comando. O progresso é lido do perfil atual. A Biblioteca inclui títulos guardados no Stremio e progresso remoto quando está aberto o perfil principal adulto. `assembleDebug` e `lintDebug` offline passaram com 185 avisos e zero erros. O ensaio em Android TV 14 confirmou a entrada na Biblioteca, a abertura dos Detalhes pelo D-pad e o regresso à fila. [Capturas](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121245660/artifacts/16679566731)

A primeira captura da Biblioteca deixava o título longo truncado no cartaz quando a fila tinha um único item. Na captura de 1920 × 1080 de `7e57607`, a ficha lateral mostra o nome completo, quatro minutos restantes e a barra de progresso. O ensaio repetiu o percurso pelo D-pad até aos Detalhes e confirmou o regresso à ficha. A compilação e o lint offline passaram. [Antes](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49121245660/artifacts/16679566731) · [Depois](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49122093422/artifacts/16679756555)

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

A segunda execução voltou a confirmar o catálogo e o primeiro fotograma. O cenário dos controlos ainda terminou por falta da barra na árvore devolvida pelo UiAutomator. O ensaio de `45634a2` tenta pausar a reprodução pelos controlos Media3 antes de obter a árvore, guarda a captura imediatamente após o gesto e preserva a última árvore dos controlos caso falhe. O teste ao histórico é executado mesmo quando a verificação da barra falha. São alterações do teste e da sua instrumentação. [Segunda execução mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49014419760/artifacts/16634490860) · [Execução com diagnóstico dos controlos](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49015343632)

A terceira execução capturou a barra aberta no leitor Android mobile, com título, legendas, áudio, fontes e os ícones nas duas linhas previstas. O teste também abriu «Histórico de versões» nas Definições e confirmou o texto original de 1.9.134. HF-16-07 está concluída. O UiAutomator não escreveu uma árvore durante a reprodução, embora o ecrã tenha mostrado os controlos. O teste da barra usa agora as duas regiões visuais da captura do fixture verde, preservando o ensaio do primeiro fotograma e a navegação no histórico. A verificação revista foi ensaiada contra as capturas reais com e sem a barra. A leitura de acessibilidade durante vídeo, escalas de letra e restantes resoluções continuam pendentes. [Capturas e história no Android mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49015343632/artifacts/16633764233)

### Catálogo Roku e isolamento do guia XMLTV

A frente `design/roku-discovery` compilou `assembleDebug` e passou `lintDebug`. Confirmaram-se dois avisos de foco corrigidos nos favoritos e dois avisos de descrições em imagens que repetiam o nome do canal. A versão local registou 214 avisos e zero erros. Quatorze dos avisos existentes no relatório CI anterior são verificações de versões de dependências e target API ausentes no ensaio offline. A comparação desses avisos exige o mesmo perfil de execução.

O guia Roku associa cada resposta XMLTV à consulta ativa e mantém a cache por fonte e identificador de canal. Uma falha permite tentar de novo, e os horários são ordenados antes de mostrar «Agora / A seguir». Num interpretador com respostas simuladas, passaram a rejeição de uma resposta antiga, a reconsulta após falha, a expiração de uma referência ausente, os identificadores sensíveis à caixa, a ordenação e a rejeição de durações inválidas. O teste excluiu rede e hardware Roku. A revisão física do novo percurso mantém-se em aberto.
## Stable 1.9.143 em produção

O PR #1 foi integrado em `main` em `9fc5d9e`. A árvore Git coincide com a que passou Android mobile, Android TV e Roku. As pipelines antigas de distribuição e do Curador deixaram de ter disparos automáticos. O candidato foi promovido a partir do artefacto Android/Roku assinado de `2a45bb2`, sem nova compilação. [PR #1](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/1)

O token GitHub Actions recusou criar as etiquetas no commit de origem anterior a `main` por causa da permissão `workflows`. A tentativa atómica deixou todas as referências intactas. O mesmo publicador, com a credencial Git já autorizada, entregou os sete ficheiros no commit `6678a5f` de `apk` e fixou as etiquetas do código, versão e pacote. O job repetido concluiu os anexos da release com sucesso a partir do mesmo bundle. [Promoção](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49051618907) · [Release Stable](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.143)

A verificação pública comparou byte a byte APK, ZIP, manifesto, SHA256SUMS, notas e ficheiros de versão. Uma transferência retomada pela etiqueta devolveu HTTP 206 e recompôs o mesmo APK. O pacote tem código 143, `com.hortencioflix.tv`, certificado SHA-256 `16b673df3cac3770318df805a696998849419e876b0b3ed5c90c705f13b43e67` e SHA-256 `b4cc4109737dcb4763d4d355804826b4678d17e6773aeacc6ebbd813344147db`.

O PR #2 passou compilação, testes Android, lint, validação estática Roku e ensaios em Android mobile e TV. A abertura da marca usa camadas locais que mantêm a silhueta ao alinhar, com diferenças de antialiasing nas bordas em menos de 0,1% dos píxeis. O comportamento da animação em Roku físico está por validar. [CI do PR #2](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49051836900)

O lote de reprodução do commit `cec79f6` passa de novo a uma espera inicial apenas depois de oito segundos de reprodução contínua em Android. O teste Roku com vídeo e temporizador simulados confirmou o bloqueio de eventos de rede antigos, a gravação única da posição e uma única retoma quando a ligação volta. [Alteração de reprodução](https://github.com/jacobhortencio-droid/hortencioflix-app/commit/cec79f6)

Os dois primeiros ensaios de atualização pela interface pararam antes da descoberta. As capturas da segunda execução mostram o seletor de perfis a bloquear a navegação, com as referências 135 e 141 efetivamente instaladas. O ensaio foi corrigido para selecionar explicitamente o perfil sem limpar os dados. [Diagnóstico](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49052261392) · [Ensaio revisto](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49052601446)

A árvore de continuidade com a correção de reconexão passou os quatro testes JVM de PlaybackRetry, a verificação de 30 recursos de marca, BrighterScript e a integridade do ZIP de sideload Roku 0.22.7. SHA-256 do ZIP `209acdd61e3178211259a97ffd476cf6e1a7ee7576a298bb48ca6637f0209bdb`.

O ensaio legado Android 1.9.135 → 1.9.143 passou em Android 14. O atualizador antigo descobriu e transferiu o APK, o SHA-256 no cache coincidia com o candidato assinado, e o Package Installer concluiu a atualização. A verificação posterior confirmou a identidade e os dados de dois perfis. [Ensaio legado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49053022233)

O ensaio autenticado 1.9.141 → 1.9.143 identificou um defeito de produção. O motor ICU do Android rejeitou a chaveta de fecho não escapada de `ReleaseManifest` durante a inicialização estática. O mesmo padrão está no APK 143. O feed foi mitigado de forma reversível em `91b7499`: o manifesto assinado da 143 ficou preservado como `release-1.9.143.json` e `apk/release.json` passou a responder HTTP 404. A release e a etiqueta do pacote mantêm os ficheiros originais. O código 143 e a identificação do APK permanecem no protocolo legado. A correção 144, em avaliação, usa um índice diferente para impedir a falha em 141/143. [Diagnóstico Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49053022233/artifacts/16650103347) · [Hotfix](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/3)

### Gate Android do PR #3 e grelha Roku

O PR #3 acrescenta regressão no Android 14 com o manifesto original da 1.9.143, assinatura alterada, envelopes truncados e duplicados e canal incompatível. O gate assinado usa o candidato Stable deste workflow como referência e um APK superior privado com a chave original. O transporte no emulador offline simula a origem GitHub, quebra a transferência e verifica o pedido HTTP Range. O teste conduz o instalador Android, verifica o certificado e a integridade do APK, compara os dados de dois perfis e exige a rejeição de downgrade. A execução deste gate precede a publicação. [PR #3](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/3)

A grelha Roku (`31dcbc4`) passou BrighterScript 0.73.9 e seis casos em BrightScript interpretado, incluindo limites entre programas, intervalos sem programação, slots curtos e grelha vazia. O ZIP local 0.22.7 de sideload passou `unzip -t`, SHA-256 `f4619febbdb885ccbb64a3be0567a02ec2b6b63002362c11e01ce0daf317927e`. Validação em aparelho e capturas continuam pendentes. A grelha conserva o isolamento XMLTV por lista e usa o intervalo visível para iniciar a consulta.

O complemento `045310d` passou BrighterScript e um ensaio com listagens Xtream simuladas no interpretador. Confirmou ordenação, horários inteiros em formato textual e numérico, rejeição de entradas incompletas e distinção entre resposta vazia e resposta inválida. A consulta é limitada a oito programas e a um pedido de cada vez. ZIP de teste Roku 0.22.7 com integridade confirmada, SHA-256 `f79241585d33298f40612a5626542cafc3aa9a4ef9e32fbc47bea49e07f6961a`.

A revisão final do PR #3 em `ec1c366` passou Android, Roku, Android mobile e Android TV, além da regressão no Android 14 com o manifesto original da 143. A árvore de `3207b8d` coincide com a árvore validada. A execução de distribuição do commit exige o ensaio de migração e a atualização da 144 para um APK superior em AVD isolado. [Platform CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49056626795) · [Regressão Android](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49056626809/artifacts/16651494571) · [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057479506)

O guia Android em `ef13adc` passou `assembleDebug` e `lintDebug` locais com Gradle 8.7. O relatório offline tem zero erros e 210 avisos. São 99 de internacionalização, 43 de correção, 39 de desempenho, 16 de acessibilidade e 13 de usabilidade. No guia foram resolvidos dois avisos de atualização integral da lista e um de concatenação de texto, sem supressões. O APK de teste `com.hortencioflix.tv.debug` 1.9.146-debug tem código 1, assinatura debug e SHA-256 `e18faaf037522b07c24340516f806891b9fdd33e0faac3b596734c50f3263f7a`. O SHA de origem foi confirmado no DEX. A validação da interface segue nos ensaios de catálogo e guia dos emuladores.

### Stable 1.9.144 publicada

A execução `49057479506` aprovou o candidato assinado, a migração de referência e o ensaio 1.9.144 → 1.9.10144 no Android 14. O emulador ficou offline durante o ensaio isolado. O transporte simulou uma interrupção no endereço GitHub, comprovou a retoma HTTP 206 e deixou a interface do sistema instalar o APK. Foram verificadas as preferências, o histórico, o progresso e os dados dos dois perfis. O Android recusou reinstalar a versão 144 sobre a de teste. O APK superior ficou no executor, sem publicação. [Ensaio isolado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057479506/artifacts/16652314177)

A publicação atomicamente atualizou `apk` em `6733da4` e fixou a origem `3207b8d`. O manifesto `release-v2.json` público coincide com o manifesto autenticado da release. `apk/release.json` continua HTTP 404. A resposta parcial HTTP 206 da etiqueta do pacote coincidiu com os mesmos bytes do APK descarregado. O Android mantém `com.hortencioflix.tv`, versão 1.9.144, código 144 e certificado SHA-256 `16b673df3cac3770318df805a696998849419e876b0b3ed5c90c705f13b43e67`. O APK tem SHA-256 `d47ff3084bcd97ca3880e65fabb4f13f93dde644ebb051c8c824fa5efa3add8c`. O ZIP Roku 0.22.6 tem SHA-256 `a4b88b3af113c764732166beb9c303137f66b58970ccb7ebc72288533ac8e0a8`. [Release](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.144) · [Ensaio legado 135 → 144](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49058453606)

A validação direcionada do leitor passou nove testes JVM de deteção HLS, primeiro fotograma e reconexão, com compilação do APK de testes. O teste de formato confirma que parâmetros e fragmentos não são usados para identificar a lista HLS. Mantém-se por ensaiar a troca de fontes autenticadas e de legendas em dispositivos.

O protocolo legado passou a atualização pela interface 1.9.135 → 1.9.144. O cliente descobriu a versão publicada, transferiu o APK público e confirmou o SHA-256 antes de abrir o instalador. O Package Manager confirmou código 144 e os dados dos dois perfis permaneceram intactos. [Evidência legado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49058453606/artifacts/16653095566)

Em Android mobile, foi carregada uma lista local M3U com dois canais e um guia XMLTV servido pelo teste. As capturas reais do emulador em 2340 × 1080 mostram a janela 02:30–05:30 e a janela seguinte, 03:30–06:30. A ação «Agora» regressou à programação atual. A primeira execução Android TV parou ao tentar usar root numa imagem de produção. A revisão do teste segue a navegação normal. [Capturas mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057785792/artifacts/16652906545)

A execução com a navegação normal passou em Android mobile e Android TV. A Android TV renderizou o guia a 1920 × 1080 e mudou da janela 02:30–05:30 para 03:30–06:30. A revisão da captura direcional mostrou que uma tecla podia manter o foco na barra superior e deixar o programa do cabeçalho por preencher. O commit `2fc5b6c` encaminha a seta para baixo para o primeiro programa visível e exige essa confirmação no teste. [Capturas Android TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49058568528/artifacts/16652842794) · [Execução de foco](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059175465)

O [ZIP de teste Roku 0.22.7](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057785792/artifacts/16652202232) foi descarregado do CI e o SHA-256 coincide com a compilação local `f79241585d33298f40612a5626542cafc3aa9a4ef9e32fbc47bea49e07f6961a`.

O ensaio do foco em `2fc5b6c` carregou o guia, mas a primeira tecla após o toque simulado apenas reativou o foco Android. A hierarquia mostrou «← 1 h» selecionado e o cabeçalho ainda vazio. O ajuste `34b3800` mantém os programas focáveis em modo tátil na TV e o ensaio envia o comando direcional depois de sair desse modo. [Diagnóstico](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059175465/artifacts/16652913844) · [Revalidação](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095)

As preferências de legendas dos commits `123ca4f` e `512f76b` foram compiladas no Android. Sete casos JVM de idioma, formato e reconexão passaram. A escolha explícita substitui a preferência de legendas do título sem alterar as definições gerais. As respostas de episódios anteriores são descartadas. A validação das legendas escolhidas no leitor permanece pendente.

A execução `49059939095` confirmou a navegação D-pad em Android TV após a mudança de janela. A captura de 1920 × 1080 mostra «Jornal Horizonte» em foco e o cabeçalho correspondente, «Canal Horizonte · 04:00 – 05:00». A hierarquia acessível confirma que o foco está no programa. [Capturas Android TV com foco](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095/artifacts/16654060617)

O Platform CI de `34b3800` passou nos quatro jobs Android, Roku, mobile e TV. O relatório contém 71 testes JVM aprovados e zero erros de lint. Os 224 avisos distribuem-se por 99 de internacionalização, 57 de correção, 39 de desempenho, 16 de acessibilidade e 13 de usabilidade. O APK debug da integração `7667c47`, versão 1.9.146-debug, código 1 e assinatura debug, compilou localmente e contém o SHA de origem. SHA-256 `4fba0940a36d7c61050cb46141fc801dc8922133258287af233e9a87e107e5b9`. [CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095) · [Relatórios](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095/artifacts/16653706442) · [Capturas Android mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49059939095/artifacts/16653911668)

### Lote editorial Android e atalhos do guia Roku

O ponto de partida confirmado no GitHub foi `8a72dac`. As referências acessíveis incluíam capturas Android de compilações anteriores e os recursos de marca do repositório. Os anexos e o dossier acessíveis continham relatórios, pacotes e capturas. Os modelos externos do proprietário não estavam disponíveis nesse conjunto.

O guia Roku em `2e39b3c` passou onze casos de seleção temporal e janelas no interpretador e a validação BrighterScript 0.73.9. O ZIP 0.22.7 passou a verificação de integridade, SHA-256 `23ecfca7d3b95681806e623e88078e2a7d252c2921b0e896ffaa4d10d129c29e`. Comando e dados de fornecedor em aparelho físico permanecem por verificar.

O PR #4 prepara 1.9.146 Android com o mesmo certificado, package e versão Roku publicada. Verificou-se byte a byte que o ZIP Roku do candidato coincide com o pacote público 0.22.6. SHA-256 `a4b88b3af113c764732166beb9c303137f66b58970ccb7ebc72288533ac8e0a8`. [PR #4](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/4)

A primeira captura mobile confirmou a composição vertical e a mudança manual entre títulos. Ao rodar o ecrã, a seleção manteve-se e a hierarquia revelou que os controlos ficavam abaixo da área visível. Em `b8ac52a`, a composição larga usa a mesma fila para «Ver detalhes», anterior, seguinte e posição. A medição das cores do painel dá 15,95:1 para o título, 11,68:1 para a sinopse, 10,94:1 para os metadados e 11,67:1 para o botão. [Captura e diagnóstico](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49080949645/artifacts/16662273134) · [Revalidação](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49081753579)

Os quatro testes de arquivo M3U e oito de parsing passaram em `a5e6512`. Verificam retenção, datas, expansão do endereço expresso pela lista, esquemas inválidos e isolamento de configuração entre canais. O arquivo do guia toca em sessão própria e as preferências de histórico não recebem o endereço resolvido. A execução em Android inclui abertura de um programa passado, verificação de vídeo renderizado e inspeção das preferências. Os resultados deste ensaio e o comportamento com listas de fornecedores continuam por confirmar.

O Platform CI do PR #4 passou nos quatro jobs em `b8ac52a`, com 71 testes JVM aprovados. Android Lint registou zero erros e 223 avisos: 99 de internacionalização, 58 de correção, 38 de desempenho, 15 de acessibilidade e 13 de usabilidade. As capturas revistas confirmam retrato, paisagem, seleção preservada, botão e controlos visíveis em simultâneo, Detalhes com ação coerente com a disponibilidade e destaque de foco da navegação Android TV a 1080p. A comparação usou as capturas anteriores do projeto. Continuam pendentes as escalas de letra maiores e a revisão em aparelhos. [CI e relatórios](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49081753579) · [Mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49081753579/artifacts/16663041068) · [Android TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49081753579/artifacts/16662114985)

O merge `ce273da` foi comparado com a árvore validada do PR #4 sem diferenças. A distribuição manual Stable 1.9.146 ainda depende do candidato assinado, da migração e do ensaio assinado de atualização isolada. [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49082609543)

Em `a5e6512`, o CI passou compilação, testes JVM, Roku e Android TV. O teste mobile passou o catálogo e as capturas editoriais, mas parou antes da Biblioteca: o histórico de versões deixou um diálogo aberto. O commit `6ba2bc2` inicia o cenário da Biblioteca no Início e mantém a reprodução de gravações na origem declarada pelo fornecedor. A compilação, o lint local e os quatro casos de arquivo passaram. O novo ensaio mobile cobre também a reprodução da gravação. [Primeiro ensaio](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49082189488) · [Revalidação](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083144470)

Em `4daf069`, as ações Voltar em listas e catálogos ganharam rótulo e área de 48 dp. Imagens redundantes deixaram de entrar na navegação assistida e os cinco textos inferiores a 11 sp foram corrigidos. A compilação local do lote passou e registou zero erros e 192 avisos, dos quais três de acessibilidade. O relatório local exclui os avisos de atualização de dependências do CI. A experiência com TalkBack e fontes ampliadas continua por validar.

Em `63073bb`, dois testes JVM confirmam o ajuste SRT e WebVTT, incluindo localidade árabe, texto com horas, configurações de WebVTT e limites no início da reprodução. O APK debug compilou e o lint local registou zero erros e 191 avisos. A renderização da faixa externa ajustada no runtime Android continua por verificar.

### Stable 1.9.146 publicada

A execução `49082609543` passou compilação assinada, migração assinada desde a Stable 1.9.144 e atualização na aplicação 146 → 10146 em Android 14 isolado. O teste interrompeu a transferência, retomou por HTTP 206, instalou pela interface Android, confirmou os dados dos dois perfis e recusou o downgrade. A versão 10146 ficou confinada ao executor. [Migração](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49082609543/artifacts/16663291088) · [Atualização isolada](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49082609543/artifacts/16663381116)

A origem da Stable é `ce273da27da4170e12a4260f930af214d97d87ac` em `main`. O ramo `apk` em `378e95d` anuncia 1.9.146 e o `release-v2.json` coincide com o manifesto autenticado da release. A etiqueta do pacote devolveu HTTP 206 e os bytes pedidos coincidem com os do APK público. O endereço legado `release.json` mantém HTTP 404. Preserva-se `com.hortencioflix.tv` e o certificado SHA-256 `16b673df3cac3770318df805a696998849419e876b0b3ed5c90c705f13b43e67`. SHA-256 do APK público `4a2bebe1e38b658bef57d2677cb9504d0a415e26fda7ea785b7e3b9778dc6ed5`. O ZIP público 0.22.6 coincide com o da Stable 1.9.144. [Release](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.146)

O ensaio autenticado 144 → 146 passou em Android 14. A Stable 1.9.144 descobriu a versão nova no feed público, transferiu e instalou o APK assinado pela interface da aplicação. O Package Manager confirmou o código 146 e o teste comparou as preferências, perfis, histórico e progresso antes e depois da instalação. [Ensaio público](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083401982/artifacts/16663711057)

### Biblioteca e gravações no Android

Em `6ba2bc2`, a Biblioteca manteve o filtro Séries após reiniciar o processo no emulador. A captura confirma o estado de filtro vazio e a ação «Ver tudo», que repôs o filtro. O CI passou 75 testes JVM, Android TV e validação estática Roku. Android Lint registou zero erros e 206 avisos, com 99 de internacionalização, 58 de correção, 38 de desempenho, oito de usabilidade e três de acessibilidade. O APK debug 1.9.146-debug tem código 1, assinatura debug e SHA-256 `a8d7d824891352ca48e98b3a9e04cf247442520482e55e5ac309efe916354267`. [Capturas mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083144470/artifacts/16663222953) · [APK debug](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49083144470/artifacts/16663740471)

A hierarquia Android comprovou a ação de gravação para um programa passado. O ensaio aguardava «Ver gravação», mas o diálogo expôs «VER GRAVAÇÃO». Em `aa4a72e`, o teste usa o identificador e o texto reais do botão. A revalidação executa apenas o cenário de reprodução e reutiliza o APK debug já compilado. [Ensaio direcionado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49084019058)

O ensaio direcionado passou em Android 14. O guia abriu o programa passado, pediu a gravação ao fornecedor simulado com o início UTC e a duração declarados e o leitor apresentou um fotograma H.264. A URL da gravação ficou fora das preferências inspecionadas. O ensaio usou o APK de `6ba2bc2`. Fornecedores reais, arquivo Xtream e Roku ainda estão por validar. [Fotograma e diálogo](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49084019058/artifacts/16664085063)

Em `360e712`, a geração local dos QR de ligação passou a compilação e o lint Android debug e um teste JVM de leitura do QR com parâmetros codificados. ZXing Core 3.5.3 é Apache 2.0, sem dependências transitivas de produção declaradas. A consulta OSV desta versão não devolveu avisos. Falta confirmar a leitura por câmara e a autenticação com contas autorizadas.

### Confirmação em aparelho físico

O proprietário confirmou nesta sessão que instalou a Stable 1.9.146 diretamente pelo atualizador da aplicação num aparelho Android físico. A confirmação cobre o sucesso da instalação. A versão de partida, o modelo e o estado dos dados no aparelho não foram especificados. Os ensaios automatizados anteriores mantêm as suas evidências próprias.

### Pesquisa Android e faixas de reprodução

O Platform CI de `8b5f3d5` passou 78 testes JVM, compilação Android e validação estática Roku. O lint de CI registou zero erros e 199 avisos, com três de acessibilidade. O ZIP Roku 0.22.7 tem SHA-256 `ce19b2a9a862cfb4cfcd358b06a12b522bb0eb6792a3caa93c3d7c9dacdbcbfe`, confirmado após descarregar e testar o arquivo. A navegação real com comando continua por validar em Roku. [CI](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49087413659) · [ZIP](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49087413659/artifacts/16664599069)

As primeiras capturas comprovaram a coluna lateral e o filtro vazio na Android TV. Em mobile comprovou-se a composição vertical e a abertura de um resultado até ao leitor. O cenário de erro usava um endereço simulado sem considerar o sufixo `.json`. O ensaio do leitor parou porque o UiAutomator não expôs a barra sobre o vídeo. Em `5d82cb0`, a simulação devolve HTTP 503 e resposta vazia nos endereços corretos e o ensaio confirma visualmente a barra antes de abrir as faixas. O ajuste visual também reforça o foco e a separação dos filtros. [Primeiras capturas TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49087413659/artifacts/16664689596) · [Primeiras capturas mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49087413659/artifacts/16665590502)

Os modelos visuais externos anteriormente enviados continuam indisponíveis nos recursos acessíveis. As capturas anteriores do próprio produto serviram de base. A medição das combinações da Pesquisa dá 16,28:1 para o título, 9,50:1 para a ajuda do campo e 11,37:1 para o texto sobre o botão âmbar. [Base de comparação mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49081753579/artifacts/16663041068)

O PR #5 prepara Android 1.9.148 e conserva o mesmo conteúdo Roku 0.22.6 da distribuição pública. A publicação depende do CI, da revisão das capturas e dos gates assinados. [PR #5](https://github.com/jacobhortencio-droid/hortencioflix-app/pull/5)

O commit de desenvolvimento `5cf4024` passou nove testes JVM direcionados de início de reprodução, reconexão e legendas e lint Android sem erros. A troca de título durante pedidos concorrentes ainda precisa de ser verificada no runtime. O gerador de fixture do PR #5 foi verificado por `ffprobe` e produz H.264 com duas faixas AAC identificadas como português e inglês.

O commit `349763f` passou dois testes JVM de redação de endereços nos diagnósticos de reprodução e lint Android sem erros. Os casos cobrem credenciais embutidas, parâmetros de acesso, fragmentos e ligações sem servidor.

O primeiro CI do PR #5 passou Android, Roku e Android TV. A captura TV de 1920×1080 confirma o foco D-pad em «Tudo», os cartazes do lado direito, o filtro vazio e as respostas 503 e vazia. A captura mobile confirmou o painel e a seleção de um resultado. O vídeo abriu e renderizou, mas o teste não abriu o menu de legendas pela barra temporária. A revalidação usa a tecla Opções já suportada pelo leitor. [TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49088429722/artifacts/16665721248) · [Mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49088429722/artifacts/16665822169) · [Revalidação](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49089393764)

A revalidação `49089393764` abriu o menu Opções, selecionou o ajuste de legendas e descarregou a faixa SRT. Parou porque a configuração da fixture definia `subLang` duas vezes, sendo a segunda «off». Removida a configuração duplicada, o novo ensaio começa com português ativo. Também passou a existir cobertura para fornecedores cujo URL identifica WebVTT apenas nos parâmetros. O run anterior à correção de compatibilidade foi cancelado no início. [Diagnóstico](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49089393764) · [CI atualizado](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49090212127)

O Android 14 em `49090212127` apresentou as faixas portuguesa e inglesa no leitor e aplicou menos um segundo aos ficheiros WebVTT e SRT. A captura `subtitle-candidate.png` mostra a faixa portuguesa sobre o vídeo, depois do ajuste. O verificador falhou porque excluía as últimas linhas do fotograma. A captura contém 25 píxeis da legenda na região entretanto corrigida. O CI completo segue em `49091165402`. [Capturas e árvore de faixas](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49090212127/artifacts/16666800274)

O CI `49091165402` passou a verificação visual da WebVTT após o ajuste e confirmou os ficheiros WebVTT e SRT. O menu apresentou AAC português selecionado e AAC inglês disponível. O ensaio parou ao pedir novamente o menu logo após selecionar inglês. A revalidação aguarda a preferência persistida e o regresso à vista do leitor antes de confirmar a faixa em foco. [Legendas e menu de áudio](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49091165402/artifacts/16666422959) · [Revalidação](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49092291822)

Em `49092291822`, o emulador validou WebVTT visível após o ajuste, ficheiro SRT ajustado e a faixa AAC inglesa selecionada. As preferências de teste confirmam inglês no título e português no perfil. A execução falhou num cenário independente quando o teclado interferiu com a abertura do Histórico de versões. O teste agora percorre a categoria Atualizações em retrato e desloca a lista do diálogo quando procura versões antigas. [Capturas e preferências](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49092291822/artifacts/16666999438) · [Revalidação do PR](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49093452982)

No run `49093452982`, legendas e áudio voltaram a passar. Em paisagem, a Pesquisa mobile cortou a ação «Ver tudo» no estado de filtro vazio. O commit `483f321` usa duas colunas em paisagem e torna o painel de recuperação rolável. O CI atualizado exige uma altura visível de pelo menos 45 dp para o botão no emulador mobile. [Diagnóstico visual](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49093452982/artifacts/16668016958) · [Revalidação](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49094666793)

A revisão `7676390` do PR #5 passou os quatro checks. A captura mobile confirma o botão «Ver tudo» em paisagem. O ensaio verificou também a Pesquisa e os estados de fornecedor, ajuste de legendas, áudio por título, persistência da Biblioteca, gravação M3U e histórico de versões. O merge `60015b5` tem a mesma árvore validada. [Mobile](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49094666793/artifacts/16668636045) · [TV](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49094666793/artifacts/16668148305) · [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49113184290)

O candidato assinado Android 1.9.148 tem código 148, identificador `com.hortencioflix.tv` e o certificado original. A verificação independente do bundle confirmou o manifesto para `60015b5` e o SHA-256 `9e7fa369e0be3e2d5dcf8ab0ca803612ceec0dc48ed194e4e22ffdbdf25c0cae` do APK. O ZIP Roku coincide byte a byte com o da Stable 1.9.146. [Distribuição assinada](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49113184290)

Em `08c92be`, a compilação debug e lint Android e a validação estática Roku passaram. A fixture confirmou uma resposta parcial com títulos e uma consulta inconclusiva sem títulos, ambas com um fornecedor em HTTP 503. O ensaio em runtime Android segue separado da versão 1.9.148. [Ensaio](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49113549042)

### Stable 1.9.148 publicada

O workflow `49113184290` aprovou a migração 146 → 148 e a atualização isolada 148 → 10148 em Android 14. O ensaio isolado verificou autenticação, retoma, instalação e recusa de downgrade. O ramo público `apk` avançou para `613092f` e anuncia a 1.9.148. O APK público é byte a byte igual ao candidato assinado de `60015b5`. A validação confirmou o manifesto autenticado, o certificado original, o identificador `com.hortencioflix.tv`, HTTP 206 e o SHA-256 `9e7fa369e0be3e2d5dcf8ab0ca803612ceec0dc48ed194e4e22ffdbdf25c0cae`. O ZIP público é Roku 0.22.6. [Distribuição](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49113184290) · [Release](https://github.com/jacobhortencio-droid/hortencioflix-app/releases/tag/v1.9.148) · [Ensaio pelo feed público](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49114292683)

O ensaio autenticado do feed público passou em Android 14. A Stable 1.9.146 descobriu, transferiu e instalou a Stable 1.9.148 pela própria aplicação. O Package Manager confirmou o código 148 e o ensaio comparou os dados dos dois perfis antes e depois da instalação. [Evidências](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49114292683/artifacts/16676576805)

O ensaio direcionado da Pesquisa passou em Android 14. Com um fornecedor em HTTP 503 e dois com títulos, a Pesquisa mostrou os títulos e assinalou a resposta parcial. Com um fornecedor em HTTP 503 e os restantes sem títulos, apresentou nova tentativa. O primeiro ensaio isolado parou na verificação de rotação do emulador. A execução final verifica os estados de fonte em retrato, mantendo o critério de paisagem no percurso integral do PR #5. [Capturas](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49114147660/artifacts/16676735628)


## Guia TV ao vivo (lote de desenvolvimento)

Base `175cef67`: [Platform CI integral](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49167394474) e [sideload Roku](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49167394539) aprovados. Novos testes: `XtreamGuideTest.kt`, `XtreamGuideTest.brs` e `LiveGuideTest.brs` (epoch, resposta inválida/excessiva, ordenação, títulos, lacunas e sobreposições). CI do lote ainda não executado; validação física Roku, fornecedor autorizado, XMLTV completo e arquivo continuam necessários.


## Cinema — catálogo e gestão

Base d2de182: job Roku e sideload aprovados. Novos ensaios smoke Android verificam contexto do perfil e salto para Sinopse com captura. Não representam testes executados neste lote. Validar HEAD, capturas mobile/TV, acessibilidade e Roku física.


## Cinema — evidências e regressões de responsividade

- `d2de182`, run 49171794686: compilação/lint/testes JVM e Roku aprovados; mobile falhou em paisagem no CTA `hero_details`.
- `2a65854`, run 49172547995: Android JVM/lint/build e Roku aprovados; mobile falhou após `hero_next`; TV em execução à consulta. Sideload 49172547950 aprovado.
- Novo lote: código de `CinemaHeroLayout.kt` e `EpgGridGeometry.kt` copiado para ambiente Kotlin standalone; hashes Git verificados (204117b4fa9e96b25dd410dba11d2d803fb09bc1 e bf4586ccbddb8cf6a3336280e8e0fdd204c6a718). Harness compilado e executado com um modelo Epg.Prog equivalente: 6 cenários dirigidos e 10 000 janelas de programação com seed 1337 aprovados. Não foi Gradle nem teste da UI. JUnit adicional cobre 1000 janelas; smoke exige navegação acionável, ausência de sobreposição do CTA e abertura de Detalhes em paisagem. A execução CI do novo lote e validações de UI/hardware permanecem pendentes.


## Cinema Web
Base 878dd8c: Roku e sideload aprovados. Evidência do lote 2a65854: XML de acessibilidade do emulador confirma que o primeiro destaque permanecia após o toque. Novo código procura o holder atual; correção ainda requer confirmação em emulador. Fixtures Web ampliadas, ainda por executar no novo commit. Sem aprovação visual ou hardware.


## Cinema — regressão do carrossel e nova validação

Run 49174543020 da base 0bd55cf: android e Roku aprovados, Android TV smoke aprovado, Android mobile falhou em hero_next. Artefacto 16701716551 mostra o título e posição 1/2 antes e depois. Causa não comprovada. Novo smoke testa avanço, recuo e avanço sem rotação automática; mantém ensaios em paisagem. A configuração de CI por SHA não cancela uma revisão quando outra chega. Nenhuma aprovação de hardware nem do novo HEAD até execução dos testes.


## Cinema — primeira apresentação do destaque
Run 49177003993: Android build/JVM/lint, TV e Roku aprovados; mobile falhou na espera de hero_title, antes de testar o carrossel. Correção de âncora inicial preparada; mantém os testes existentes, sem reduzir asserções. Confirmar o resultado da revisão seguinte em emulador.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


Recursos Android/TV: transformação e descodificação dos seis PNG confirmam dimensões, igualdade dos pixels após recodificação e preservação de alfa. CI e comparação com regeneração integral ainda pendentes.


Marca Cinema: testes locais do gerador (quatro cenários) e regeneração seguida de --check (30 recursos) aprovados em árvore local com a fonte Poppins do APK anterior, cujo SHA Git coincide com o repositório. --check compara pixels exatos para PNG e bytes para XML/WAV. As verificações de integração, job brand-assets e testes de emulador ainda requerem resultado do HEAD; não equivalem a aprovação visual em hardware.


Cinema — evidência 14/12: 30/30 recursos de 315d06e correspondem à regeneração local (PNG: SHA-256 dos pixels descodificados, vetores/WAV: SHA-256 dos bytes); quatro testes Python aprovados, gerador e --check executados. O sideload 49246360093 passou. CI 49246357995 não criou jobs; a linha run do pip foi rejeitada por PyYAML com mapping values are not allowed here, corrigida com escalar de bloco. CinemaMotionPolicy compilada com Kotlin standalone e 27 verificações de combinações/bordas aprovadas; não é teste Android. CI de integração e fixture Roku pendentes. Aprovação visual em hardware ainda aberta.

## Cinema · 14/12/2026 · HF-10, HF-11, HF-12

O [CI de partida](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49247187825) de a92eb0e terminou com cinco jobs aprovados, incluindo mobile. A revisão 5b7c5b8 falhou no lint por dispatchKeyEvent restrito. A revisão 48e04a6 corrigiu a abertura. O ensaio TV abriu Pesquisa ao presumir foco no destaque. Em 5782cd3 o teste verificou o foco antes de OK, mas o segundo Voltar acabou no launcher. Em mobile o tutorial de ecrã inteiro alterava os píxeis do vídeo. A revisão b3a523e preserva as filas Leanback intactas e usa a preparação temporária do modo imersivo já existente nos testes. Não foi isolada uma exceção específica na revisão anterior.

[CI 49255135569](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49255135569) · código b3a523e4cea29e9bcea8e4592d54a7040a001c8c · cinco jobs aprovados.

| Plataforma | Resultado observado |
|---|---|
| Android | 127 testes JVM sem falhas ou exclusões. Lint com 0 erros e 219 avisos, contra 220 na base. Verificação de assinatura debug, alinhamento e hash. |
| [Mobile Android 14](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49255135569/artifacts/16735838061) | Destaques, rotação, arte ausente, indisponibilidade e repetição da consulta. No cenário Cinema com abertura desativada e movimento reduzido, mesmo título na Home antes e depois de reproduzir H.264, regressando por Detalhes. |
| [Android TV 14](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49255135569/artifacts/16735449784) | No cenário Cinema com movimento reduzido, D-pad, fonte, vídeo, regresso a Ver, regresso ao destaque e reabertura com OK. O cartão focado antes e depois ocupou [112,366] a [1752,918]. |
| Roku | BrighterScript, empacotamento e 11 cenários BrightScript, incluindo recuperação de posição após inserção de fila, ausência do título, abertura, dispensa e timer ausente. Sem execução gráfica. |
| Marca | Sete testes Python e 30 recursos regenerados. Os 16 PNG de marca extraídos do APK coincidiram por píxel com os da revisão. Referências XML locais, PNG e som conferidos no ZIP Roku. |

O servidor local atrasa a arte em 1,5 s. O exercício não representa perda de pacotes ou um fornecedor real. Os dois emuladores usam vídeo gerado e o cenário Cinema tem um destaque reproduzível. A biblioteca TV inclui um caso de cartaz sem panorama. A comprovação de foco não abrange todas as filas. Não houve medição de tempos de frame, memória, TalkBack, overscan ou ensaio físico. A dispensa e a recuperação de falhas da abertura Android continuam a exigir validação em execução.

| Pacote | SHA-256 |
|---|---|
| Android 1.9.154-debug, com.hortencioflix.tv.debug | `32421d04a5a763cf27772c63c06fb24efa5d72d51cfa9a8dcd683f7fcd8b4ef2` |
| Roku 0.22.8, desenvolvimento | `7c7c76568ce7087bfe28d9dde9341ca63c2dde42f9f54e56b29ab93a77ecb001` |

Certificado debug SHA-256 `b4c2fd5b532dade518c8fc82d25d0646ff039056104c9806c2878121d48f18d1`. Difere do debug de a92eb0e. Usar um perfil ou equipamento de teste compatível. Sem distribuição Stable ou mudança da chave de produção.

### Estúdio de Definições · Roku 0.22.22

Seis secções substituem a lista única. Setas percorrem as secções, Direita/OK entra nas opções, Esquerda/Voltar recua uma coluna. A lista conserva a linha por secção durante a sessão e indica posição/total. Estados aparecem à direita da opção; a faixa inferior dá contexto. A animação local é desligada por «Reduzir movimento». O fundo de íris é original, sem dependências e não carrega nada da rede.

A divisão mantém os 41 casos das opções originais (incluindo ações alternativas conforme o estado), com ramos de perfil e sincronização preservados. Segredos não aparecem nas listas; os add-ons aparecem pelo anfitrião quando seguro, com confirmação de remoção e nova verificação do endereço alvo. Navegação e aspeto ainda requerem o comando e televisor reais: abrir via menu protegido, testar cada secção, voltar dos diálogos, testar glossário, foco e movimento reduzido em 720p e 1080p. A prévia de layout não constitui teste de SceneGraph ou gravação.

### Sessão da Noite · Roku 0.22.23

A Home e as duas fichas nativas usam a mesma composição a partir do protótipo: fundo petróleo, contraste por máscara, tipografia editorial e cartaz em 16:9 com nome e progresso. A lista tem dimensões nativas; com arte vertical o cartaz mantém o enquadramento sem distorção. A ficha usa primeiro a imagem panorâmica que o próprio fornecedor já enviou. Na sua ausência ou falha, usa o cartaz do mesmo título; não faz pesquisa de metadados por nome nem muda a fonte. Títulos longos e escritas fora do subconjunto tipográfico preservam a fonte de sistema. Nenhum título/arte fictícia do protótipo entrou no pacote.

Aceitação automatizada: BrighterScript, geometria XML e 17 suítes BrightScript, incluindo escolha de arte e tipografia, despacho direto e limites de autorização já cobertos. Teste físico pendente: em 720p/1080p, experimentar duas contas com IDs coincidentes, entrar por cartaz / Ver ficha / Ver filme, voltar do leitor, confirmar o cartaz e categoria, testar série com retorno ao episódio e mudança de fonte, desligar/reduzir movimento e provocar capa lenta, ausente ou incompleta. Não certifica leitores, desempenho físico nem plataformas Android neste lote.

## Início Roku 0.22.24 · composição com cartazes

O 0.22.23 não passou na revisão visual das quatro fotos da TV: cartazes apertados em cartões largos, arte ausente no destaque, nomes técnicos e episódios truncados. Não usar o mockup ou CI como prova visual. Referências escolhidas: [FilmRise](https://filmrise.com/), imagens trazidas pelo utilizador; [Hero Grid](https://developer.roku.com/dev/docs/samples), escolha de formatos por fila; [Moonfin Roku](https://github.com/Moonfin-Client/Roku), estados de foco, progresso e ficha; [Episódios Roku](https://developer.roku.com/dev/docs/episodes-screen), seleção e regresso do vídeo. Implementação própria, sem código, marcas ou imagens externas incorporadas.

| Cenário TV | Aceitação física |
|---|---|
| Lista Xtream com cartaz, sem panorama | Mesmo título, cartaz inteiro no destaque; a primeira fila mostra capas verticais; sem caixa azul vazia |
| Panorama válido, lento, falhado, ou sem nenhuma arte | A imagem não cobre título ou botão; em falha tenta o cartaz do mesmo título; nunca herda a identidade anterior |
| Conta com grupos VOD/SRS e idioma | Cabeçalho legível; fonte original, pesquisa, filtro e seleção permanecem inalterados |
| Série com nomes repetidos e episódio sem título | Crachá inequívoco T1E6/T1E10; rótulo «Episódio 10» na ausência de nome; OK toca o episódio certo; Voltar repõe o foco |
| Sem movimento, conta/perfil diferente e leitor | Navegação continua instantânea sem animação quando pedida; conteúdo antigo não reaparece; abrir o mesmo ficheiro de vídeo autorizado |

Testes locais simulam texto, seleção, entrega de arte e geometria do pacote, não a composição física da Roku.
