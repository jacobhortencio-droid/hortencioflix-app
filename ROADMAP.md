# Hortêncioflix — lista de afazeres

Atualizada a 14/11/2026 (Android 1.9.134 · Roku 0.22.2 · servidor 1.5.1).

## Reprodução
- [ ] **Descarregar conteúdos para ver sem Internet** (filmes e episódios): botão «Descarregar» na página do título e na
      lista de fontes; ecrã «Transferências» com progresso, pausa e apagar; reprodução do ficheiro guardado com as
      legendas; só por Wi-Fi (opção); limite de espaço; continua em segundo plano.
- [ ] Preparar a fonte ao abrir a página do título, para o «Ver» arrancar mais depressa.
- [ ] Saltar introdução e créditos aprendido pelo uso, quando o add-on não dá os tempos.
- [ ] «Continuar na TV»: passar para a Roku o ponto exato e a mesma fonte.
- [ ] Roku: usar o link final do debrid e escolher legendas pelo nome do ficheiro.
- [ ] Roku: áudio e legendas guardados por título.

## TV ao vivo
- [ ] Roku: filtros por tipo de conteúdo e por país, e versões do mesmo canal juntas (depois de confirmar que a lista
      Xtream abre na TV com a 0.22.2).
- [ ] Guia de programação em grelha a partir da conta Xtream, sem o ficheiro de guia completo.
- [ ] Catch-up (programas já emitidos) nas contas que o suportam.
- [ ] Preferência de qualidade por canal (hoje é escolhida pela velocidade medida da Internet).

## Design
- [ ] Início: destaque com sinopse e géneros em português.
- [ ] Página do título: elenco com fotografias, temporadas em separadores, classificação etária.
- [ ] Transição animada da capa para a página do título.
- [ ] Tablet e telemóvel deitado: layouts próprios em vez do layout de TV.
- [ ] Emojis que restam nos menus do leitor e nas listas de opções.

## Funcionalidades
- [ ] Perfis com limite de idade e PIN por perfil.
- [ ] Avisos de episódios novos das séries seguidas.
- [ ] Cópia de segurança automática na nuvem.
- [ ] Lista «Ver mais tarde» separada da Biblioteca.
- [ ] Pesquisa por voz na Android TV e por ator ou realizador.

## Código
- [ ] Partir o leitor (quase 2000 linhas) em partes testáveis.
- [ ] Listas que só redesenham o que mudou em todos os ecrãs.
- [ ] Testes automáticos de interface.

## Feito recentemente
- [x] TV ao vivo por tipo de conteúdo e por país, mosaico, nomes limpos, versões do mesmo canal juntas com reserva.
- [x] Definições redesenhadas, barra de navegação única, e-mails mascarados.
- [x] Áudio e legendas por título (Android).
- [x] Roku 0.22.2: contas Xtream pela conta, categoria a categoria se a lista inteira falhar.

## Continuidade de engenharia

O [Master Roadmap](MASTER_ROADMAP.md) acompanha os IDs HF e os estados de trabalho.
As verificações por plataforma e os artefactos estão no [registo de validação](docs/VALIDATION.md).

A separação dos canais e os resultados de cada frente estão registados nos [critérios de validação do lote](docs/VALIDATION.md#versionamento-e-integração-do-lote-seguinte). As funções de produção continuam sujeitas a ensaios com o certificado original e em aparelhos.

O novo lote integrou a validação de publicação e migração, a recuperação dos leitores, os estados de disponibilidade do catálogo e a primeira direção visual. As evidências e os bloqueios constam do [registo de validação](docs/VALIDATION.md).


### Continuação Lote 7 (base 13d0c3e)

Motor Xtream Roku e contrato Cinema Glass: PARCIAL. CI do Lote 6.1 aprovado; Frente A Lote 6.2 reconciliada do patch cumulativo, CI e integração funcional pendentes. Prioridades: integração Home/Details/Player, seleção exclusiva efetiva, retoma, paridade de conta em runtime, desempenho e Roku física. Ver MASTER_ROADMAP.md.

### Lote 9 (parcial)

Fichas e OSD Cinema Glass: integração visual e revisão de limites da grelha; CI, inspeção visual e funcionalidades comportamentais do leitor ainda pendentes.

### Lote 9.3 — estabilização Roku física

Prioridade P0: recuperar arranque e diagnosticar API Xtream; só considerar concluído após teste TCL. Redesign funcional suspenso para esta intervenção.
