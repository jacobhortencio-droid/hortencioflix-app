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
