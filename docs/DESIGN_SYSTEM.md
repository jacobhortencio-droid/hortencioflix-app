# Design system — direção proposta, não identidade final

Objetivo: experiência cinematográfica, contemporânea, premium, com personalidade original e movimento funcional. O utilizador rejeitou interfaces genéricas e sem vida. Usar referências e screenshots fornecidos no projeto quando recuperados; não presumir que estão incluídos neste pacote.

## Princípios
Conteúdo é protagonista; disponibilidade real explícita; hierarquia por título, ação primária, metadados e fontes; contraste e legibilidade; navegação previsível; feedback de foco, carregamento, seleção e falha. Evitar menus de emojis e decoração excessiva. Reduzir transparências, blur e 3D onde prejudicam desempenho. Nenhuma identidade final foi aprovada; criar 2–3 propostas originais e avaliar em screenshots de mobile e TV antes de consolidar.

## Tokens iniciais para prototipagem (não obrigatórios)
Espaçamento 4/8/12/16/24/32/48, superfícies escuras com contraste medido, cor de ação própria da marca, tipografia legível e com licenças, escala de elevação, raio, bordas e focus ring. Definir tokens semânticos `surface`, `onSurface`, `accent`, `focus`, `error`, `muted`, `scrim`, `motionDuration`, `motionEasing`; mapear para XML/Views e SceneGraph, não impor framework comum. Validar contraste WCAG aplicável e tamanhos adaptados à distância.

## Motion
Microinterações 120–220 ms e transições 200–350 ms como ponto de partida, não requisito rígido. Movimento deve explicar navegação, seleção e estado. Splash breve sem bloquear arranque; respeitar reduced motion e animações do sistema. Elementos 3D apenas em assets/efeitos com orçamento medido; fallback estático para dispositivos modestos. Não prebuffer vídeo apenas para efeito visual.

## Fluxos e componentes
Home: hero com sinopse/géneros PT, continuar a ver, listas configuradas, disponibilidade e coleção; separar sugestões sem fonte. Detalhes: cartaz, ação Ver, fonte, temporada, elenco, classificação, áudio/legendas e download quando permitido. TV ao vivo: categorias/país, EPG, favoritos, filtros persistentes, zapping. Player: OSD, estado de buffering e fallback, áudio, legendas, qualidade, proporção, velocidade onde suportada, próximo episódio. Definições: fontes, teste de ligação, credenciais mascaradas, perfis, sincronização, diagnóstico, versão e changelog. Onboarding: adicionar fontes legítimas, sem lista fictícia. Estados: vazio, offline, erro, loading e recuperação.

## Plataformas
Mobile: toque, insets, portrait/landscape, tablet, TalkBack e fontes grandes. Android TV/Roku: D-pad, foco visível, retorno ao foco anterior, overscan, 10-foot UI, comando e acessibilidade. Testar foco em todos os fluxos e listas longas. Manter assets HD/FHD/4K conforme requisito real, limitar texturas. Revisão visual com screenshots reais e métricas de frame time/memória, não apenas mockups.

## Identidade implementada

A primeira implementação tem um monograma próprio, marca tipográfica, ícones para os launchers Android e Roku e composições separadas para faixa Android TV e abertura Roku HD/FHD. A abertura Android dura aproximadamente 1,12 s e consulta as definições de movimento, exploração tátil e poupança de energia. Roku permite fechar a abertura pelo comando e mantém o sinal sonoro como opção. Os assets, as licenças e a regeneração estão documentados na [identidade Hortêncioflix](BRAND_IDENTITY.md).

O destaque Android TV usa a imagem disponível da fonte com faixa de leitura escura, título de até duas linhas e ação «Ver detalhes». O contorno âmbar indica foco sem depender de uma mudança de escala. A imagem é carregada apenas para o único título destacado. O mobile mantém uma apresentação própria para toque.

No leitor mobile, título e contexto ocupam a primeira linha. Uma fila até 500 dp alinha as ações com o título e mantém alvos de 48 dp. Em Android TV, o cabeçalho recua dentro da área segura e o comando mantém as ações no menu do leitor. Na Roku, o miniguia põe a emissão atual à esquerda e a navegação pelos canais adjacentes à direita. Em listas de um só canal, mantém apenas a emissão atual.

## Catálogo Roku 0.22.7

A página inicial separa a navegação, o destaque cinematográfico e as filas. O comando pode passar das filas para «Ver detalhes» e continuar até ao menu. «Ver detalhes» abre o título em foco e mantém a confirmação de disponibilidade no ecrã seguinte. Pesquisa trabalha em dois painéis, com teclado e recentes à esquerda e resultados à direita. O painel de resultados indica a posição do foco e ignora respostas de pesquisas substituídas. A filmografia usa a largura disponível sem mostrar a coluna do teclado.

Nos detalhes, o destaque e o grupo de ações cedem lugar a um painel específico quando o espectador escolhe temporadas, episódios ou fontes. A animação introdutória usa um único movimento curto de aproximação. «Reduzir movimento no catálogo» desliga as novas transições e o pulso de carregamento dos ecrãs abrangidos.

O painel de fontes reserva uma área para explicar a falha e posiciona o foco em «Repetir consulta» quando faltam resultados. Nos Detalhes Android, a mesma ação aparece numa superfície de leitura com alvo de toque de 48 dp. O guia Roku identifica «Gravação» no cabeçalho e oferece «Ver gravação» ao abrir um programa terminado elegível.

A Biblioteca usa uma ficha editorial fixa, à esquerda, e filas de cartazes, à direita. O nome e o progresso do título em foco são legíveis a partir do sofá. A capa usa a marca quando falta imagem e entra em 180 ms, com apresentação imediata quando a redução de movimento está ativa. OK abre os Detalhes e Play retoma o episódio na fila de progresso.

A Biblioteca Android TV identifica o perfil no cabeçalho e usa filas Leanback com cartazes. A ficha lateral identifica o título em foco, o tempo restante e o progresso. O título entra em 180 ms quando as preferências permitem movimento. A ação «Voltar» tem foco de comando, e os títulos em curso respeitam a preferência de retoma do utilizador.

A configuração Roku pelo telemóvel mostra o endereço local e o código em dois painéis na televisão. A página Web usa etiquetas fixas e dá acesso direto ao restauro. No leitor Roku, o miniguia apresenta o programa atual sobre a barra de progresso, a hora do próximo programa e os canais vizinhos. Sem horários válidos, a informação de canal permanece disponível.

Os modelos anteriores do proprietário não estavam acessíveis. A documentação Roku devolveu 403 neste ambiente. O exemplo oficial SceneGraph serviu de referência para listas nativas e foco por comando. O layout e os recursos deste lote são do Hortêncioflix. Confirmar margens, navegação e animações em aparelho Roku antes de fechar HF-12-01/02/05. [Roku SceneGraph Master Sample](https://github.com/rokudev/scenegraph-master-sample)

## Guia de televisão

A janela horária e o nome do canal mantêm-se legíveis durante a navegação. O guia Android apresenta os controlos de horário abaixo da janela, independentemente da largura disponível. Em TV, o cabeçalho identifica o programa em foco. No Roku, a linha lateral e o contorno do programa tornam o foco visível sem alterar a posição dos cartões. Mudar de canal preserva o ponto horário. O botão Play abre a emissão; OK usa o programa em foco.

## Início e Detalhes Android

O Início mobile separa a identificação do perfil, a imagem e o texto. Em retrato, a composição é vertical; a partir de 680 dp, a imagem e o painel editorial ficam lado a lado. O monograma ocupa a imagem quando falta uma capa. Fundo vinho, texto marfim e controlos âmbar mantêm legibilidade fora da imagem. Os botões anterior e seguinte têm alvos de 48 dp e conservam o foco. Depois de uma seleção manual, a rotação automática fica suspensa. A mudança de orientação conserva o título selecionado.

Nos Detalhes mobile, um painel opaco sustenta o título e a ação principal. A sinopse abre no próprio ecrã. A abertura e a apresentação das fontes com movimento dependem das preferências Android. Na Android TV, a navegação usa ícones junto das legendas e um contorno de foco âmbar. A biblioteca distingue filtros sem resultados, carregamento e biblioteca vazia.

## Pesquisa Android e Roku

O painel de pesquisa Android usa fundo vinho, texto marfim e ações âmbar. Em mobile, o painel e os filtros ficam acima dos resultados. Em Android TV, o comando percorre uma coluna lateral com campo e filtros, deixando a grelha visível ao lado. A contagem fica acima da grelha e o painel de recuperação apresenta uma ação para limpar, repor o filtro ou repetir. O movimento dos resultados segue as preferências Android.

Na Roku, o painel de resultados mostra a contagem junto ao título. A seta esquerda recua entre os cartazes e regressa ao teclado na primeira posição. Os recentes também dão acesso direto aos resultados pela seta direita.

A Pesquisa mobile em paisagem usa uma composição própria com campo e filtros à esquerda. A grelha e as ações de recuperação ocupam o painel direito. Os painéis podem deslocar conteúdo quando o teclado ou o tamanho de letra reduzem o espaço disponível.


## Cinema — lote Roku 13/12/2026

Referências: Design Blueprint fornecido em 13/12 e conceitos visuais Neon/Cinematográfico. Paleta de interface: noite #0B1019, superfície #131D2B, camada #1D2A3A, foco #FFC16B, coral #DF5356, texto #F5F2ED. O Início agora usa palco panorâmico contínuo de 1920 × 500, imagem real do catálogo e scrims locais, títulos e metadados com áreas maiores, seis botões com largura de 214 px e fila de cartazes 184 × 276. O perfil e as ações existentes são mantidos. O CTA continua «Ver detalhes», pois a disponibilidade só é confirmada na ficha. Sem cartazes, títulos ou selos de qualidade fictícios. O foco dos cartazes permanece visível sem escala/fade quando a preferência de redução de movimento está ativa. Detalhes, Biblioteca, menus e skeleton seguem os novos tons. A identidade dos assets de marca existentes ainda requer consolidação. Validar screenshots, foco, títulos longos, overscan e firmware físico antes de aceitar o redesign.


## Cinema mobile — cabeçalho e adaptação

Cabeçalho persistente com símbolo existente, nome e seletor de perfil, independente da disponibilidade do catálogo. Atalhos acima do destaque, composição com margens, rótulo editorial e botão principal de largura total quando não cabe em linha. Controlos de paginação mantêm alvos de 48 dp; fontes grandes evitam a variante horizontal. A abertura Android tem halo radial nativo e a Roku adapta o fundo e o brilho, sem novos recursos de rede ou dependências. Ícones de distribuição continuam os existentes. Teste smoke exige o perfil na Home; capturas reais e aprovação visual continuam pendentes.


## Cinema — leitor e TV ao vivo

Roku: OSD e miniguia usam superfície noite, texto marfim, acento âmbar e margem segura. A lista IPTV tem duas áreas distintas com categorias e canais, programação numa faixa própria, nove linhas de canais sem sobreposição do rodapé; os selos ficam fora do texto. Android: OSD e botões de leitura com contorno de foco, barra Media3 âmbar, metadados até duas linhas, cartões de canal com foco sem ocultar os textos e alvo de favoritos de 48 dp. Não se substitui o motor de reprodução nem se altera a disponibilidade real dos streams. Validar em capturas mobile/TV e hardware Roku; o comportamento e o contraste do foco nativo Roku devem ser observados em firmware real.


## Cinema — Detalhes, Pesquisa, Biblioteca e Definições

Android: atalhos para secções existentes da ficha (Sinopse, Episódios, Relacionados), visíveis apenas com conteúdo; fluxo TV preservado. Miniaturas de episódio arredondadas, progresso e seleção sem reduzir o contraste da linha. Cartões de fontes e definições com contorno de foco. Biblioteca mostra perfil e contagens após carregamento e limpa listas ao mudar de perfil. Pesquisa harmoniza filtros e estados de recuperação. Roku: pesquisa com margens e skeleton alinhados, painel de fontes ampliado, progresso percentual e Definições com painel de ajuda. Validar capturas reais, escala tipográfica, D-pad e firmware.


## Cinema — layouts de altura limitada

Home: em retrato e paisagem, o destaque antecede os atalhos; os controlos antecedem a sinopse. Em paisagem baixa a composição usa duas colunas quando a largura permite, omite texto secundário e conserva a ação; a barra inferior apresenta ícone e legenda em linha. Escala tipográfica grande força controlos empilhados. EPG Android: blocos de 60/70 dp, contraste âmbar/noite, contornos de foco, geometria sem sobreposições; o marcador corresponde ao instante de atualização. O diálogo de ligação Roku orienta rede, endereço, código e diagnóstico. Validar screenshots de execução; não equivale a aprovação de hardware nem a substituição de recursos gráficos de distribuição.


## Portal local Cinema
Paleta Cinema, cartões responsivos, links de secção, foco acessível, restauração com confirmação explícita e aviso de transporte HTTP. Sem recursos remotos. Cabeçalho Android com nome bicolor; marca raster original preservada. Validar em navegador e Roku física.


## Cinema — interação mobile

A Home manual por padrão permite decidir quando mudar o destaque; a rotação é opt-in e pausa ao interagir. A lista não se desloca por animação de entrada nem troca holders desnecessariamente quando outras filas são carregadas. A imagem é reduzida em retratos de altura comum; CTA e paginação podem ficar lado a lado, mantendo alvos de 48 dp e evitando linha apertada com tipografia ampliada. As animações editoriais mantêm respeito por acessibilidade/poupança de energia. Capturas do CI e aprovação visual pendentes.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


## Cinema — recursos gráficos multiplataforma
Símbolo, wordmark, ícones, banners, splash e fundos nine-patch Android/Roku partilham a paleta atual. As bordas pretas de nine-patch e o canal alfa são preservados; a regeneração tem verificação pixel a pixel no CI. O fundo de foco usa âmbar #FFC16B, texto noite #0B1019, a posição anterior usa #1D2A3A. Motion e ensaios físicos seguem abertos.


## Motion guidelines — Cinema
Transições editoriais funcionais e curtas (normalmente 180–280 ms), sem deslocar controlos durante toque ou troca de catálogo. Abertura 1,12 s Android e 1,16 s Roku no máximo normal, dispensável; sem rede. Android: opção local de redução de movimento e abertura, política partilhada respeita acessibilidade, energia e sistema. Roku: entrada/retorno de ecrãs sem slide/fade em redução de movimento; início da animação após anexar e observar done, timer primeiro. Confirmar foco, ciclo de vida e outras animações em hardware; HF-10-09 continua PARCIAL.

## Cinema · passagem entre catálogo, ficha e vídeo

A Home mantém o título como ponto de referência. Detalhes conserva o cartaz quando não há imagem panorâmica, usa o símbolo sobre o gradiente na ausência de arte e identifica o título por um traço âmbar. Na TV, o símbolo fica à direita para não competir com o texto. A arte que chega depois substitui a anterior em 220 ms ou imediatamente com movimento reduzido. O trailer automático também respeita esta opção. A barra do leitor usa um gradiente mais opaco e o aviso de carregamento Roku tem fundo próprio.

| Texto | Noite #0B1019 | Superfície #131D2B | Elevado #1D2A3A |
|---|---:|---:|---:|
| Marfim | 17,06 | 15,19 | 13,02 |
| Âmbar | 11,88 | 10,57 | 9,06 |
| Secundário | 10,85 | 9,66 | 8,28 |
| Coral | 5,00 | 4,45 | 3,81 |

Reservar coral para a marca e decoração sobre os dois fundos mais claros. Relações calculadas em sRGB para superfícies opacas. Fotografias e vídeo exigem inspeção própria.

Foram consultadas as duas referências do proprietário de 13/12, «Apresentação UI da Hortêncioflix em tons cinematográficos» e «Hortêncioflix: Experiência Cinematográfica Multiplataforma». Coincidem no brilho quente da ação principal, destaque panorâmico e identidade bicolor. O símbolo angular e a paleta Cinema continuam a ser os do produto. Na TV, a estrutura Leanback ainda difere da navegação compacta acima da arte. O vídeo de teste tem fundo verde para verificação de descodificação, pelo que não permite aprovar a composição sobre conteúdos de cinema.
