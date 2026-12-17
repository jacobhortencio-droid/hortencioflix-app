# Segurança — política proposta e pendências

## Revisão 0.22.46

Pesquisa limitada por lote, categoria, volume, tempo e resultados; não repetir automaticamente respostas 401/403/429. Cancelamento e validação de âmbito protegem contra resultados de conta/perfil desatualizados. SourceDisplay e diagnóstico Roku rejeitam rótulos suspeitos e não mostram URL, userinfo, query ou fragmento; a reparação editorial não grava uma cópia antiga do progresso. Retoma remota posterior só reativa ocultação quando existe registo de remoção anterior e a identidade é comum. Não altera o transporte HTTP LAN nem substitui auditoria de segurança integral. Validar nomes reais, URLs e isolamento no equipamento.


## Extensão de histórico Xtream LAN

Identidade calculada exclusivamente a partir da configuração local; não inferir conta pelo título, não transportar URLs de reprodução nem passwords no novo journal. Esta extensão não altera o transporte LAN v2 já existente (HTTP local e emparelhamento por código); não é uma melhoria de cifragem do canal. Validação de conta, esquema, campos, limites, versão, revisão e timestamps futuros; perfis infantis e não principais excluídos. Remoção exige ação explícita e confirmação nas Definições. O journal não integra a sincronização cloud. A sincronização antiga de listas e progresso mantém as suas regras; testar regressões e avaliar cifragem LAN separadamente.


## Pesquisa incremental por categorias

Apenas a fonte ativa e as categorias autorizadas pelo filtro/perfil são consultadas. O worker valida ID numérico e tipo, filtra títulos e categorias bloqueados, e não devolve a lista completa. Não iniciar novas consultas após resposta de recusa/limitação no plano em curso. A troca de fonte, perfil, consulta ou categoria invalida a pesquisa; não há armazenamento persistente dos resultados nem registo de credenciais.


## Catálogo, ficha e sincronização

A escolha de fonte em Definições limita-se a listas existentes compatíveis, valida perfil, modo e configuração atual; não apresenta o URL da lista. A expansão de pesquisa conserva consulta/filtro apenas na nova geração da mesma seleção. Progresso na ficha exige coincidência de fonte, título e vídeo; episódios bloqueados não devem aparecer no painel. A alteração de política parental recarrega episódios. IDs diretos Android continuam excluídos do protocolo Roku; não se introduz tradução de IDs por nome nem novos campos de credenciais.

## Âncoras locais da Home

Posição por secção é exclusivamente volátil e validada por âmbito; não é sincronizada nem gravada em disco. Alteração de fonte/perfil/estado parental limpa as referências e não muda as verificações de seleção/reprodução existentes.

## Âmbito parental na Home direta

HomeSourceScope inclui estado de bloqueio parental no modo direto para rejeitar respostas de uma política anterior e recarregar a seleção filtrada. A chave de categoria deriva de ID/tipo do diretório já validado; não introduz URLs, segredos, novos dados persistidos ou consultas externas.

## Home progressiva e retoma

Consultas ficam na conta selecionada; perfil/fonte, ID/tipo de categoria e sourceKey são validados antes de aceitar respostas. Adult lock filtra categorias e títulos; histórico de outras fontes e itens concluídos ficam de fora. Nenhum novo armazenamento de credenciais/títulos. Amostras são voláteis, sem prefetch global e sem novos pedidos após 401/403/429 na sequência.

## EPG no leitor

A consulta contextual de EPG deriva apenas da origem HTTP(S) do canal Xtream já selecionado, com ID numérico, sem divulgar credenciais. Respostas de task, URL e perfil antigos são ignoradas. Após 401/403/429 não efetua novas consultas no mesmo media. Sem serviços ou dependências adicionais.

## Diretório Xtream e ficha única (0.22.38)

Consultas de categoria usam apenas conta já selecionada e ID numérico validado; nunca tentam outra conta nem continuam automaticamente após 401/403/429 do diretório. Títulos de categorias diferentes são rejeitados; respostas antigas e perfis alterados não podem entrar na grelha. Ficha valida âmbito antes de tocar. Sem novos serviços, segredos, telemetria ou persistência de listas. Limites de memória e timeouts são políticas, não medição em dispositivo.

## Isolamento da ficha Roku

Limpar estado, traduções e referências de tarefas ao mudar de item evita misturar títulos ou aplicar traduções a outro episódio. O histórico não é inferido para IDs desconhecidos. O painel usa metadados já autorizados, sem URLs de reprodução e sem novos pedidos.

## Ficha de episódios Android

A paginação e os filtros operam no catálogo já recebido. Não executam novas consultas, não expõem URLs ou credenciais, não modificam o fornecedor e não alteram o estado visto salvo nas ações existentes. A ficha verifica perfil no carregamento, seleção e retorno; callbacks de linhas recicladas conferem o ID.

## Intervalos do guia Roku

O painel apresenta somente horários e títulos de intervalos válidos já disponíveis no contexto ativo. Não inclui credenciais nem URLs, não persiste dados novos e não oferece reprodução de gravações sem contrato existente.

## Guia durante reprodução Android

A pesquisa usa o snapshot dos canais ativos, sem pedidos a fornecedores nem registos de URLs. O leitor verifica perfil, identidade da lista, geração do zapping e índice antes de confirmar. O diálogo cancela tarefas ao fechar, suspender ou entrar em PiP. A persistência de favoritos mantém as permissões existentes. O teste de áudio não grava conteúdo do XML em logs.

## Âmbito de catálogo nos destinos Android

Os atalhos Android não contornam a política de tipo, fornecedor, perfil infantil ou conta selecionada. A escolha híbrida revalida o âmbito antes de navegar; a atividade fecha ao perder esse âmbito. Resultados atrasados de outra geração são descartados.

## Pesquisa de canais no leitor

Roku pesquisa apenas nome/número de canal no array ativo, sem URL, novos pedidos ou persistência; fecha o diálogo quando o contexto de reprodução muda. O resultado sem correspondência não autoriza mudança de canal.

## OSD e guia de reprodução Roku

A informação visual usa o estado do vídeo e o EPG do catálogo ativo; nenhuma URL, credencial ou cabeçalho passa para os novos campos. Não persiste novos dados nem consulta fornecedores. O progresso é limitado ao intervalo válido e não se mostra antes do arranque confirmado. Não se altera autorização ou tratamento de DRM.

## Guia lateral Roku

O guia reutiliza a lista de canais do contexto ativo do leitor, não apresenta URLs nem credenciais e não consulta fornecedores novos. A seleção provisória é descartada ao fechar ou trocar media. A janela é limitada a sete linhas; não modifica mecanismos de autorização, fonte, autenticação ou armazenamento.

## Cache da Home Roku

A chave de fila é um identificador de apresentação derivado por digest; não é uma credencial, nem um controlo de acesso. Não se acrescenta ao cache o endpoint do catálogo, que pode conter parâmetros privados.

## Pesquisa de add-ons Roku

A busca limita a consulta a 100 caracteres, 12 add-ons e 30 catálogos; o transporte mantém o limite de seis pedidos de catálogo em paralelo. A interface não mostra URLs de fornecedores em erros. O filtro de tipo é guardado sob a chave do perfil; só a pesquisa confirmada pelo utilizador ou associada a um resultado escolhido entra no histórico existente.

## Limites da recuperação Xtream

A recuperação do catálogo agregado vazio fica limitada a quatro categorias, seis segundos e 12 MiB por pedido de amostra, e 20 mil títulos agregados. A listagem de categorias usa até 2 MiB e oito segundos. Uma amostra truncada ou um catálogo vazio não é gravado como entrada válida na cache de catálogos; as credenciais não são incluídas no estado de navegação. Não se alteram contratos de autenticação, servidor ou assinatura.

A consulta de episódios usa até 8 MiB e 12 segundos e rejeita mais de cinco mil episódios válidos. A consulta inicial de metadados para legendas fica limitada a 512 KiB e quatro segundos, sem repetição. A âncora de catálogo guarda identidade de média e posição, nunca o URL de reprodução.

A recuperação Xtream Roku limita amostras a quatro categorias e seis mil títulos por tipo, com um pedido de 6,5 segundos por categoria. Valida o tamanho da resposta em memória antes de descodificar JSON; o transporte Roku existente pode ainda alocar a resposta completa antes desse limite. Uma recusa HTTP 401/403 não desencadeia novas consultas nem publica resultados parciais dessa conta.

No Início Roku ficam apenas as chaves opacas dos títulos, não URLs de reprodução. As preferências novas guardam identificadores opacos de conta/lista e não copiam palavras-passe. Se a seleção fixa deixar de existir, não se escolhe outra conta por conveniência. A identificação para legendas envia metadados mínimos do título/episódio, não a origem Xtream.

A migração da seleção Xtream Roku usa comparação exata do identificador legado com uma configuração ainda presente. Se as credenciais foram alteradas antes de migrar e não há correspondência, não se troca automaticamente de conta. A escolha e a impressão da ligação permanecem opacas; a seleção não acrescenta URLs ou palavras-passe à navegação.

Mudar perfil, fonte ou modo invalida resultados pendentes do catálogo. Remover a conta selecionada não concede acesso ao catálogo de uma conta diferente. A verificação Roku usa a configuração existente e cancela tarefas obsoletas, sem registar URLs ou introduzir credenciais novas. Não há alterações aos certificados nem à autorização de sincronização.

## Sincronização em desenvolvimento (HF-08-04/05)

A sincronização LAN escreve apenas com protocolo v2 e revisão válida na Roku; a leitura v1 permanece para diagnóstico, mas a escrita antiga é recusada. A sincronização cloud Android usa uma captura do perfil principal e um compare-and-commit; na Roku a callback confirma o Task, o perfil e o estado capturado. O Android usa uma geração de perfil para rejeitar uma resposta após sair e voltar ao Principal. Estes controlos não tornam o transporte LAN HTTP cifrado, não constituem uma transação distribuída e não resolvem tombstones, autorização por dispositivo ou a consistência do servidor. A aplicação antiga não deve perder dados, mas a sincronização bidirecional exige atualização coordenada. Não publicar antes dos ensaios.

## Limites do guia curto de TV (em validação)

O cliente Android limita bytes, timeout, concorrência, fila e cache de pedidos Xtream; não regista URLs das contas. Android e Roku rejeitam formatos de timestamp inválidos, listagens excessivas e intervalos invertidos. Roku recusa corpos excessivos após transferência, mas a API de GET existente ainda pode alocar a resposta antes do limite; manter este risco aberto, bem como limites do XMLTV completo e testes reais de redirecionamentos.

## Configuração e cópias Roku

O ecrã de configuração gera um código de sessão de seis dígitos. A página exige o código por POST e bloqueia novas tentativas durante um minuto após cinco respostas erradas. O transporte do firmware continua HTTP na rede local. A página dispensa serviços de QR e impede armazenamento em cache. O código permanente de sincronização fica excluído da exportação e do restauro de registo Roku. A cópia Roku pode conter credenciais das integrações e deve ser guardada localmente.

## Alterações verificadas na branch de trabalho

- O preflight de sincronização inclui expressamente `Authorization`. O Android
  recusa redirecionamentos no cliente de sincronização. A política efetiva de
  redirecionamento de `roUrlTransfer` continua por confirmar em hardware.
- O atualizador Android compara o pacote, o código da versão e os certificados
  com a app instalada antes de promover a transferência temporária e de sugerir
  um APK previamente guardado. A distribuição de teste usa assinatura debug.
- A validação Roku usa BrighterScript 0.73.9 com dependências npm fixadas por
  lockfile. O ZIP de teste é feito a partir de ficheiros versionados e verificado
  quanto à ausência de `source/seed.json`.

Não tratar este ficheiro como auditoria certificada. Aplicar least privilege, HTTPS com validação de certificado/host, secrets fora de código, logs, URLs e artefactos; tokens por dispositivo, expiração, rotação, revogação, autorização de perfil; validação de entrada e saída, limites e rate limiting; backup cifrado, exportação redigida, retenção e eliminação.

## Modelo de ameaças
Atacantes externos, add-ons hostis, fornecedores comprometidos, dispositivos na LAN, utilizadores com perfil restrito, credenciais vazadas e ações CI comprometidas. Ativos: tokens TorBox/Stremio, listas Xtream com credenciais, segredo cloud, histórico, PIN, perfis, assinatura APK e dados pessoais.

## Controlo e verificação
- SSRF: bloquear hosts privados/reservados, IPs canónicos, esquemas e redirects perigosos; resolver DNS/rebinding com política de egress verificável, incluindo IPv6 e mudanças de resolução. Validar URLs finais antes de uso; não presumir que filtro sintático basta.
- Curador: limites de bytes, paralelismo, timeout e cancelamento; quotas globais por identidade/origem; cache isolado por utilizador/configuração, sem segredos em respostas públicas. Rever `addonName` e cache de URLs parametrizados.
- Sync: bearer atual é segredo de casa, não autenticação por dispositivo. Não implementar claim anónimo de ID. Proteger contra acesso cruzado, revogação, replay, race, falha KV e tombstones. Usar migração versionada sem perda de histórico.
- LAN: código 4 dígitos e HTTP são frágeis; limitar tentativas, usar emparelhamento autenticado, proteger transferência de configurações e segredo. Avaliar suporte TLS/criptografia no hardware.
- TorBox: API upstream pode exigir token em query; manter no limite de confiança do servidor, redigir logs, evitar permalinks com API key ao cliente. Confirmar contrato e alternativa legítima. Não usar a IP do cliente sem necessidade, consentimento/base aplicável e avaliação de privacidade.
- Android/Roku: armazenamento seguro conforme capacidade, componentes exportados mínimos, validação de deep links, evitar WebView insegura, permissões mínimas e sem desativação de TLS. Não confiar em dados do fornecedor.
- CI: sem credenciais de release no workflow de teste, actions e dependências fixadas após verificação, artefactos com hash e assinatura; não modificar signing key nem publicar de branch experimental.
- Direitos: apenas fontes, downloads, gravações, DRM e APIs autorizados; respeitar termos, licenças e limites. Sem proxy/relay de terceiros usando aparelho do utilizador.

## Testes obrigatórios
URLs privadas e redirects, credenciais ausentes/malformadas, abuso de PIN, isolamento de perfis/cache, corpo excessivo, 429/503, corrupção e concorrência de armazenamento, redaction, falhas de rede, token expirado/revogado e migração legado. Testar em ambiente próprio, sem sondar sistemas terceiros não autorizados.

## Autenticidade de atualizações

O feed Stable público `apk` transporta um envelope assinado com RSA-SHA256 e o certificado do APK distribuído originalmente. A Beta requer uma origem privada autenticada e a pipeline pública recusa a sua distribuição. Android fixa esse certificado, valida o canal, associado ao SHA do commit, e mede os bytes e o SHA-256 do pacote antes de o disponibilizar para instalação. O APK também tem de corresponder ao identificador, código da versão e aos signatários instalados. O atualizador Roku verifica o pacote recebido com o mesmo certificado antes da transferência local e exige progressão da versão. O emparelhamento e o transporte LAN de programador continuam a exigir validação separada.

A Stable 1.9.144 consulta `release-v2.json`. O endereço `apk/release.json` permanece indisponível porque o parser de 1.9.141 e 1.9.143 rejeita o envelope no Android. Os ficheiros legados `version.txt` e APK mantêm a atualização da 1.9.135. A instalação manual por cima de 141 ou 143 usa o mesmo identificador e certificado.

No lote seguinte, o Curador passou a devolver HTTP 503 para registos de sincronização estruturalmente inválidos, preservando o KV. Reenvios idênticos deixam de reescrever a data de atualização. O endpoint de reprodução descarta URLs fora da política HTTPS, incluindo ligações em cache, e propaga o primeiro 429 TorBox com `Retry-After` validado. Os testes foram executados com respostas simuladas e com workerd/KV local. Autorização por aparelho, revogação, resolução DNS vinculada a uma política de egress e concorrência entre escritores continuam abertas.

Antes da publicação, o CI autentica o manifesto, verifica os ficheiros e exige a migração e a atualização assinada pela própria app num emulador descartável. A branch de recuperação pode gerar candidatos com `publish=false`. [Distribuição Stable 1.9.144](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/49057479506)

## Códigos QR de ligação de contas

Em Android, os QR de ligação Stremio e Trakt são gerados no dispositivo. O código temporário Stremio que integra a URL deixa de ser enviado a um serviço de geração de imagens. O ecrã conserva a ligação e o código legíveis para introdução manual. A geração local não altera os endpoints do fornecedor.

Os diagnósticos Android de reprodução conservam o domínio de URLs de origem e removem credenciais, caminhos, parâmetros e fragmentos quando gravam novas entradas. URLs completas também são redigidas ao consultar o histórico. A alteração ainda está na branch de continuidade e não limpa conteúdos de diagnósticos já guardados.


### Limites da sondagem de fontes

A corrida Android limita candidatos, concorrência e prefixo de manifesto; cancela chamadas HTTP pendentes. A leitura de pré-aquecimento não excede 256 KiB entregues à aplicação. A sondagem Roku passa a HEAD para evitar que respostas que ignorem Range carreguem ficheiros completos em memória. O código não altera políticas de autenticação dos fornecedores, redirecionamentos ou assinatura de distribuição. Falta validar comportamento dos servidores reais e firmware Roku; não equivale a um limite global de rede.


### Cinema — contexto de catálogo

A Biblioteca mobile limpa resultados do perfil anterior ao detetar mudança de perfil e não aplica resposta cujo perfil deixou de corresponder. As autorizações existentes são preservadas. Sem novas permissões ou telemetria. Validar isolamento em execução.


### Cinema — emparelhamento

A lista geral da Roku deixa de mostrar o código de sincronização; o diálogo explícito continua a apresentá-lo ao proprietário. O guia Android usa o código guardado apenas para aferir configuração e invoca descoberta/diagnóstico existentes. Não altera autenticação, permissões, assinatura ou distribuição; a segurança do protocolo não é ampliada por esta alteração de apresentação. A validação física permanece pendente.


Portal Roku: aviso explícito de HTTP local, confirmação de restauro no cliente (não constitui autorização adicional), CSP e código de sessão preservados. Fixtures verificam a ausência do código no HTML e o escape de mensagens. Não foram alterados os protocolos de autenticação.


### Cinema — interação

A refatoração da Home preserva o filtro de catálogo, contexto de perfil e origens existentes. Sem novas permissões, serviços, credenciais ou alterações à distribuição. CI mantém contents: read; a execução de várias revisões não autoriza publicação. Validar estabilidade e seleção de conteúdo em emulador.


Correção visual da âncora da Home: sem alterações de autorização, fontes, dados de perfil, permissões ou distribuição.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


Migração de seis PNG locais: sem novos dados, permissões, acesso de rede, assinatura ou distribuição. Verificar integridade dos recursos no CI e em hardware.


Recursos de marca locais: validação do formato, dimensões, pixels e integridade; sem novos pedidos de rede, permissões, credenciais, serviços ou mudanças de assinatura. O job de marca tem contents: read, checkout sem credenciais persistentes, sem deploy. Pillow é uma dependência de desenvolvimento fixada, não distribuída nas apps.


Preferências de redução de movimento e abertura Android são locais, sem novos dados ou serviços. Falhas da animação Roku libertam recursos e permitem continuar a aplicação; mensagens de diagnóstico não incluem credenciais. CI mantém permissões apenas de leitura.

## Validação Cinema · 14/12/2026

O ensaio usa um emulador descartável identificado por ADB, substitui temporariamente as preferências e repõe o conteúdo original ao sair. O servidor de teste escuta em loopback e fornece vídeo sintético e arte local. Os ficheiros de comparação incluem apenas capturas selecionadas, sem dumps de preferências. A alteração de manifesto Android associa o ícone redondo. O lote mantém permissões, configuração de assinatura e canais de publicação anteriores.

A indicação do âmbito do catálogo não mostra nem transmite o URL da lista.
O atalho de alteração abre as Definições já protegidas pelo PIN, quando este
está ativo; o perfil infantil não recebe o atalho nem o nome da conta.

Na Pesquisa, mudanças de perfil não reutilizam a consulta exibida por outro
perfil. Trocar a fonte invalida a posição guardada no Android e o teclado
pendente no catálogo direto Roku; consulta e filtro do Roku não saem do aparelho.

A leitura alternativa usa apenas o URL M3U original da conta selecionada.
Recusa (401/403, conta inativa indicada no JSON) e limite do fornecedor (429)
encerram a recuperação sem tentativa alternativa. O novo cache é volátil;
não escreve os URLs ou credenciais do catálogo em disco.

O redesenho da Home Roku não introduz fornecedores, telemetria ou permissões.
O menu limita-se às rotas existentes e a pintura do destaque não muda a
seleção de origem nem a política de reprodução.

A ficha do catálogo não armazena credenciais nem pesquisa metadados fora da
lista. Antes de abrir ou executar a ação da ficha é verificada a fonte atual;
a identidade e a revisão do título são conferidas sem usar a posição como
única referência. Os bloqueios do perfil e da origem continuam a aplicar-se.

Os novos atalhos não alteram a fonte ativa, permissões, restrições parentais
ou credenciais. O painel de TV reaproveita o EPG autorizado e não consulta
serviços externos adicionais, nem faz reprodução automática ao mudar o foco.

O novo percurso Início → título exige correspondência da fonte, do perfil,
do tipo e da identidade; volta a verificar a fonte e a proteção parental antes
da reprodução e ao receber episódios. Os endereços ficam nas referências em
memória e nos pedidos ao leitor, não nas linhas visuais nem no estado de
navegação persistido.

A nova projeção reutiliza a arte da fonte já escolhida. A mudança de conta,
perfil ou origem invalida as camadas pendentes; nenhum URL é escrito em disco
pela animação, e as respostas visuais não desencadeiam reprodução.
