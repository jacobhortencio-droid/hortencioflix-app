# Segurança — política proposta e pendências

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

Os feeds públicos `apk` e `apk-beta` transportam um envelope assinado com RSA-SHA256 e o certificado do APK distribuído originalmente. Android fixa esse certificado, valida o canal, associado ao SHA do commit, e mede os bytes e o SHA-256 do pacote antes de o disponibilizar para instalação. O APK também tem de corresponder ao identificador, código da versão e aos signatários instalados. O atualizador Roku verifica o pacote recebido com o mesmo certificado antes da transferência local e exige progressão da versão. O emparelhamento e o transporte LAN de programador continuam a exigir validação separada.

A edição anterior pode ler o manifesto antigo de texto durante a transição. A edição nova exige a publicação inicial do envelope assinado e usa a instalação normal do Android, que preserva os dados para a mesma identidade e assinatura.

No lote seguinte, o Curador passou a devolver HTTP 503 para registos de sincronização estruturalmente inválidos, preservando o KV. Reenvios idênticos deixam de reescrever a data de atualização. O endpoint de reprodução descarta URLs fora da política HTTPS, incluindo ligações em cache, e propaga o primeiro 429 TorBox com `Retry-After` validado. Os testes foram executados com respostas simuladas e com workerd/KV local. Autorização por aparelho, revogação, resolução DNS vinculada a uma política de egress e concorrência entre escritores continuam abertas.

A publicação revalida a assinatura do manifesto com o certificado público, verifica os ficheiros e as versões atómicas e exige a prova de migração Android num emulador descartável. A branch de recuperação pode gerar apenas um candidato com `publish=false`. O ensaio de assinatura encontrou `KEYSTORE_PASS` indisponível. [Execução do candidato](https://github.com/jacobhortencio-droid/hortencioflix-app/actions/runs/48973371860)


### Lote 7 — Segurança do motor Xtream (pendente de CI/runtime)

Identificadores de conta sem palavra-passe; rejeição de IDs de outra conta e de IDs legados na resolução xtstream. Credenciais ficam em memória na conta/pedido e só a resposta explícita de reprodução recebe o URL. Não incluir pedidos/respostas sensíveis em logs, cache ou snapshots. getXtreamAccounts oculta contas em perfil infantil; a barreira UI e validação de perfil em cada callback continuam pendentes. O digest não é cifragem e não protege contra enumeração de identidade.

### Lote 9 — revisão de escopo

Alterações de apresentação e navegação do OSD não modificam contas, URLs de reprodução, permissões, cache Xtream ou validação do callback. QA físico e CI do candidato pendentes.

### Lote 9.3 — diagnóstico redigido

Os novos erros Xtream não incluem URL, host, conta, palavra-passe, corpo da resposta ou mensagem arbitrária do servidor. A persistência histórica de media em nav_state.json não foi redesenhada; rever isolamento de perfil e armazenamento de URLs numa intervenção dedicada.
