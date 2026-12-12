# Changelog — registo histórico parcial para fusão

## Em revisão — recuperação de 12/12/2026

- Roku: scripts externos para 13 componentes SceneGraph. BrighterScript 0.73.9
  passou de 21 diagnósticos na base para zero após a recuperação.
- Curador: preflight Bearer interoperável e preservação de intervalos de vistos
  de temporadas longas na conversão entre formatos Android e Roku.
- Android: atualização verifica identidade, versão e certificado antes de
  disponibilizar o APK. A compilação debug deixa de consultar o canal de
  produção. Xtream preserva o prefixo da conta e a codificação das
  credenciais e cancela pedidos de catálogo anteriores ao trocar de separador.
- Platform CI: pacote debug Android e pacote sideload Roku com checksums e
  informação de validação, disponibilizados como artefactos.

## Não publicado — branch security/phase-01-worker-hardening
- Curador: redação de erros, cabeçalhos HTTP, validação URL/redirect, limites de corpo e concorrência, cache opaco e respostas privadas, tratamento de falhas KV, endpoint Bearer com compatibilidade legada.
- Android/Roku: migração inicial para cabeçalho Bearer; Android bloqueia redirects automáticos; Roku ativa verificações TLS explícitas. Build/hardware ainda não confirmados.
- CI: validação independente Curador aprovada em mocks; Platform CI Android/Roku adicionado sem publicação. Android SDK em correção; última configuração explícita não validada.
- Roku: entrypoint Task renomeado para executeTask; 8 diagnósticos eliminados (29 → 21). Scripts CDATA restantes aguardam confirmação da operação interrompida.

Ver `docs/HANDOVER.md` para SHAs e runs. Não confundir este registo com release instalada. Sem novo APK/ZIP validado ou deploy confirmado. Fundir com histórico existente sem substituir entradas antigas.

## Em revisão — versionamento e frentes independentes

- Canais debug, beta e stable com configuração comum, identificação por commit e validação da progressão antes de publicar.
- Atualizações autenticadas, transferência interrompida recuperável e histórico por versão nas Definições.
- Limites de pedidos e de expansão de histórico do Curador.
- Tamanho estruturado de fontes usado na seleção Android e Roku, isolamento de XMLTV e estados de catálogo mobile.

## Em revisão — reprodução no emulador mobile

- Platform CI: prepara o modo imersivo no emulador descartável para não ocultar o vídeo de teste, sem alterar o critério visual de reprodução nem o leitor da aplicação.
- TV ao vivo no Android: suspende o filtro de país quando a escolha está indisponível e restaura-a quando o país volta, sem regravar a preferência.
- Platform CI: guarda evidência de app sem resposta na navegação mobile e não confunde ANR com falha de vídeo.
- Platform CI: acrescenta cenário mobile independente para validar filtros por lista após reprodução, arranque a frio e troca de lista.
- Leitor Android em direto: Voltar regressa à lista; mantém-se o gesto explícito de mini-leitor. O botão visível tem descrição acessível e área de toque de 48 dp.
- Catálogo Android: elimina a animação duplicada ao abrir detalhes e aplica a preferência de movimento também no painel de fontes.
- TV ao vivo no Android: remover a lista aberta cancela o carregamento e limpa os dados no ecrã, sem fechar os favoritos nem interromper uma lista diferente.
