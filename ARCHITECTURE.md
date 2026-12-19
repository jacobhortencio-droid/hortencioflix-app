# Arquitetura — baseline e evolução proposta

## Contratos confirmados na branch de trabalho

- O Curador aceita `/sync` por Bearer. O preflight de sincronização anuncia
  `Authorization`, `Content-Type`, GET e POST. A rota legada permanece disponível
  na configuração atual, para permitir migração coordenada.
- A interface SceneGraph carrega os scripts externos pelos URI `pkg:/components/…`.
  A ordem original dos imports e as declarações de callbacks permanecem iguais.
- A validação das plataformas produz um APK debug comum a Android e Android TV
  e um ZIP de instalação manual para Roku. A verificação inclui identidade,
  assinatura do APK, estrutura do ZIP e SHA-256. O workflow de distribuição
  continua separado.

## Atual (observação histórica a reconfirmar)
Android Kotlin/XML/Views/Leanback, Media3/OkHttp, WorkManager; Roku SceneGraph/BrightScript, Tasks de rede e nó Video; Curador Cloudflare Worker JavaScript, Cache API e KV SYNC. Clientes mantêm estado e integrações locais; Worker agrega fontes e sincronização. Não pressupor que toda a IPTV passa pelo Worker. Android usa sincronização LAN Roku porta 8889 e cloud; ECP é outra interface e não deve ser confundida. PlayerActivity e PlayerScreen concentram responsabilidades; contêm seleção, race, timeout, failover, legendas e prefetch já parcialmente implementados.

## Alvo incremental
```
Android mobile / Android TV / Roku
  | contratos de capacidade e fonte, sessão, progresso, erros
  +-- adaptadores nativos de UI e reprodução
  +-- domínio local: biblioteca, perfis, cache e preferências
  +-- API Curador (quando necessário)
       +-- Source / Catalog / LiveTV / Subtitle
       +-- Sync / Device / Security
       +-- Discovery / QoE / Operations
       +-- Cache/KV (dados tolerantes a eventual consistency)
       +-- D1 ou Durable Objects (só com ADR e necessidade comprovada)
```
Estes são limites conceptuais, não serviços existentes ou obrigação de microserviços. Evitar duplicar estado e lógica. Manter contratos versionados e fixtures partilhados. Não enviar credenciais de um fornecedor a outro. Fontes são objetos normalizados com identidade de conteúdo/edição, protocolo, atributos conhecidos/desconhecidos, expiração, requisitos de codec/áudio, headers autorizados e diagnósticos redigidos. Negociação de capacidades não deve assumir que codec isolado garante reprodução.

## ADRs iniciais
- ADR-01: preservar arquitetura nativa e modernizar incrementalmente. Compose for TV é opção avaliada por ecrã, não migração mandatória; AndroidView pode ser legítimo se justificado.
- ADR-02: seleção de fontes determinística primeiro; ranking QoE opcional após métricas. Não trocar edições incompatíveis nem retomar no ponto errado. Fallback limitado e cancelável.
- ADR-03: autenticação Bearer transitória com mesmo segredo de casa, migrar para identidade de conta/dispositivo, não permitir claim inseguro de ID existente. Rollout compatível e revogação depois de migração.
- ADR-04: KV para cache e estado tolerante; avaliar consistência, custos e migração antes de D1/DO. Não prometer consistência forte a KV nem custo zero a DO.
- ADR-05: prebuffer só com orçamento, intenção e capacidade; cancelar em mudança de foco. Nunca descarregar automaticamente fontes não autorizadas.
- ADR-06: manter release CI separado da validação; artefactos debug não substituem instalação principal.
- ADR-07: não impor uma janela catch-up por defeito sem evidência do fornecedor. Tratar unidade, timezone, DST, lacunas e duração zero como dados ambíguos.
- ADR-08: metadata e discovery distinguem disponibilidade real de sugestões externas. Não prometer reprodução sem fonte.

## Contratos e testes
Documentar esquemas efetivos por versão após inspeção; criar testes de contrato com fixtures de Android/Roku/Worker. Isolar parsers, ranking, playback state machine, políticas de retry, sincronização, armazenamento, telemetria e UI. Migrar em etapas com testes de regressão e feature flags onde úteis.

## Versões e distribuição

`release/versions.properties` fornece versões ao Gradle e à ferramenta de distribuição. Beta e stable partilham o applicationId e o certificado distribuído, e reservam códigos no mesmo espaço. Debug usa `com.hortencioflix.tv.debug` e uma chave de teste para instalação independente. Roku mantém a própria sequência e recusa reutilizar uma versão se o conteúdo do ZIP mudou. CI associa os artefactos ao SHA efetivamente compilado.

A execução manual no ramo principal valida um candidato assinado. A publicação usa avanço normal do ramo `apk` e reserva as etiquetas do código, da versão e dos artefactos no mesmo push atómico. O APK e ZIP, os ficheiros de versão legados, as notas e o envelope autenticado são registados no mesmo commit do feed. A etiqueta `hf-stable-artifact-<SHA do código>` aponta para esse commit dos artefactos. O Android descobre versões pelo manifesto do ramo `apk` e usa a etiqueta para transferir ou retomar o APK selecionado. O cliente só recorre ao ficheiro do ramo se a etiqueta devolver HTTP 404 e verifica sempre o tamanho e o checksum autenticados. A publicação pode retomar com o mesmo candidato validado se a criação da release GitHub tiver sido interrompida.

O workflow permite gerar um candidato sem publicar na branch de recuperação. Um ensaio separado sem acesso ao keystore instala o APK sobre uma referência com o certificado original e verifica os dados de dois perfis, a recusa de uma assinatura de teste e a rejeição de downgrade. Só depois do ensaio o job de publicação fica elegível em `main`. A verificação histórica 134 para 135 tem um job próprio sem segredos.

O catálogo distingue os metadados da disponibilidade da fonte. Home e pesquisa encaminham para os detalhes. O ecrã de detalhes pode indicar uma consulta em curso, uma fonte elegível ou um resultado inconclusivo ou vazio. Os leitores mantêm a ordem dos candidatos e recuperam também fontes que ficaram antes do índice atual.


### Lote 7 — Motor Xtream Roku (parcial)

Config resolve contas e guarda seleção por perfil; AddonTask expõe categorias, janela de filmes/séries, episódios e resolução explícita xtstream. A identidade mantém o formato de Xtream.accountKey Android. O catálogo não recebe URL de reprodução com credenciais. Falta ligar Home/Details/Player e garantir isolamento de pedidos e seleção efetiva, cache/indexação e retoma. Ver docs/CINEMA_GLASS_CONTRACT.md.

### Lote 9 — camada visual

Layouts existentes preservam IDs e timers. A ficha Android usa atributos temáticos; o OSD de vídeo usa fundo escuro independente do tema para contraste. Roku mantém a lista de sugestões existente e uma grelha de cinco colunas visíveis. Cache e resolução Xtream inalteradas.

### Lote 9.3 — diagnóstico Roku

A recuperação de navegação é opcional e o marcador vazio evita dependência de roFileSystem na cena. O I/O de navegação ainda deve migrar para uma Task dedicada. O motor Xtream devolve códigos de diagnóstico estruturados; o UI traduz localmente sem usar mensagens do fornecedor. Cache e resolver preservados.
