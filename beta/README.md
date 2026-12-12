# Distribuição beta privada

Este Worker é independente do Curador. Serve apenas o manifesto beta e o APK do commit pedido por um dispositivo autorizado. O bucket R2 mantém o acesso público desativado. O Worker usa o binding R2 e não precisa de chaves S3. A origem é publicada por HTTPS numa rota dedicada após aprovação da infraestrutura.

## Contrato e acesso

- `GET /beta/release.json` lê `beta/release.json`.
- `GET /beta/Hortencioflix-android.apk?release=<sha-do-commit>` lê `beta/<sha-do-commit>/Hortencioflix-android.apk`. Aceita `Range: bytes=<offset>-` para retomar uma transferência.
- Cada pedido exige `Authorization: Bearer <token>`. Provisione um token aleatório separado de 32 bytes por instalação e represente-o com 64 caracteres hex minúsculos. Transmita-o por canal privado. O secret `BETA_DEVICES` é uma lista de objetos com `digest` (SHA-256 hex calculado sobre os 64 caracteres ASCII) e `expiresAt` (época Unix em milissegundos). Para revogar um dispositivo, retire o registo e aplique o secret atualizado. Tokens expirados são recusados. A lista suporta até 32 dispositivos e 4 KiB para respeitar a capacidade do secret. [Limites Workers](https://developers.cloudflare.com/workers/platform/limits/#environment-variables)
- Em cada distribuição, verifique o envelope com `scripts/release.py validate`, grave o APK na chave nova do commit e atualize o manifesto por último. O certificado original continua a autenticar o manifesto e o cliente deve verificar todo o APK antes da instalação.
- As respostas são privadas e sem cache. Nenhum token deve entrar num URL, report de CI ou registo de reprodução. Cada pedido, incluindo a retoma, revalida o token. Esta versão usa um URL fixo autenticado. URLs S3 pré-assinados seriam credenciais transferíveis até expirarem e exigiriam chaves S3. [URLs pré-assinados do R2](https://developers.cloudflare.com/r2/api/s3/presigned-urls/)

## Provisionamento e custos

É necessário acesso ao projeto Cloudflare para criar um bucket R2 Standard privado e configurar o binding, a rota HTTPS e o secret de dispositivos. A conta de deploy precisa de editar o Worker. A identidade que prepara as releases precisa de escrita no bucket dedicado. O endpoint dos dispositivos só implementa leitura. A pipeline pública mantém o bloqueio beta até existir um destino privado verificado.

A tabela da Cloudflare consultada indica 10 GB-mês de armazenamento Standard, 1 milhão de operações Classe A e 10 milhões Classe B na franquia mensal por conta. Um pedido de retoma usa até duas leituras R2. O R2 não cobra egress neste percurso. O plano Workers gratuito indica 100 mil pedidos por dia, partilhados com o restante tráfego da conta. Confirme o plano e o consumo reais antes de provisionar. [Preços R2](https://developers.cloudflare.com/r2/pricing/) · [Preços Workers](https://developers.cloudflare.com/workers/platform/pricing/)

O cliente Android beta aceita a origem dedicada por `-PhfChannel=beta -PhfBetaOrigin=https://beta.dominio`. A origem faz parte da compilação e não contém segredo. Em **Definições → Acesso beta**, o participante regista o seu token individual. O Android recusa guardar a credencial se o Keystore não conseguir cifrá-la e mantém-na fora da cópia de segurança. O cliente recusa redirects e continua a autenticar o envelope e o APK. Uma pessoa que já instalou Stable 141 precisa de uma beta com código superior.

## Validação

`node --test beta/worker.test.mjs` cobre autorização, expiração e revogação sem leitura do bucket, manifesto e APK, retoma e intervalo inválido. O ensaio workerd local com binding R2 confirmou uma consulta autenticada e HTTP 206 com os bytes esperados. Faltam provisionar a conta real, publicar o primeiro envelope beta privado e ensaiar a inscrição e atualização num aparelho com a assinatura original.
