# Hortêncioflix · Fontes curadas

Servidor pequeno (Cloudflare Workers, gratuito) que junta as fontes de todos os teus add-ons num só pedido:
pede a todos em paralelo, tira repetidos, confirma no TorBox o que já está pronto e torna jogáveis pelo
TorBox as fontes «só torrent». O resultado fica 10 min em cache.

A configuração legada envia a lista de add-ons e a chave TorBox no endereço do
pedido. Trata esse endereço como uma credencial. Com o binding `SYNC` ativo, o
Curador guarda no Workers KV o progresso, os episódios vistos e os títulos
concluídos ou retirados de «Continuar a ver», por código da casa.

## Publicar (uma vez)
1. Cria uma conta gratuita em https://dash.cloudflare.com
2. *Workers & Pages* → copia o **Account ID** (coluna da direita).
3. *My Profile › API Tokens › Create Token* → modelo **Edit Cloudflare Workers** → *Create* → copia o token.
4. No GitHub (repositório da app): *Settings › Secrets and variables › Actions › New repository secret*:
   - `CLOUDFLARE_API_TOKEN` = o token
   - `CLOUDFLARE_ACCOUNT_ID` = o Account ID
5. *Actions › Curador de fontes › Run workflow*. O endereço fica no ramo `ci-curador`
   (algo como `https://hortencio-fontes.<o-teu-nome>.workers.dev`).

## Ligar nas apps
Android: *Definições › Fontes curadas* → cola o endereço → *Testar agora*. A Roku recebe-o na sincronização
(e pode pausá-lo nas Definições). Se o servidor falhar, as apps voltam a pedir a cada add-on sozinhas.

## Testes
`node curador/test.mjs` (sem rede).

### Sincronização

Android e Roku podem consultar ou enviar um histórico sem alterações sem consumir
uma escrita no KV. O campo `updated` indica a última alteração guardada. Um pedido
com estrutura inválida recebe HTTP 400. Um estado guardado ilegível ou inválido
recebe HTTP 503 e preserva a cópia no KV. A consistência entre escritas concorrentes
continua sujeita ao modelo de consistência eventual do Workers KV.

### Reprodução TorBox

Os redirecionamentos de reprodução exigem um endereço HTTPS que passe a
verificação sintática de URL pública. A verificação aplica-se também aos links
guardados em cache. Quando o TorBox responde com HTTP 429, o Curador termina a
operação e comunica um intervalo de nova tentativa em `Retry-After`. A proteção
na resolução DNS depende de uma política de egress verificável no ambiente.
