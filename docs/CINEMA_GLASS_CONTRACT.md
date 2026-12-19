# Contrato Visual — Cinema Glass (Android Mobile, Android TV e Roku)

Este contrato define a identidade visual partilhada do **Hortêncioflix** para o redesign progressivo (Lotes 7–11), garantindo consistência entre **Android Mobile**, **Android TV** e **Roku** sem forçar layouts idênticos em ecrãs diferentes.

## 1. Paleta Oficial (alinhada com `brand_palette.xml`)

| Token | Hex | Uso |
| --- | --- | --- |
| `bg` | `#0F1014` | Fundo base de ecrãs (sem preto absoluto #000 exceto modo AMOLED opcional) |
| `surface` | `#171922` | Cartões, folhas, painéis laterais e dialogs |
| `surface_elevated` | `#1F2230` | Estado focado/hover, barra de pesquisa e cabeçalhos de secção |
| `glass_border` | `rgba(255,255,255,0.08)` | Borda hairline de 1 px em superfícies elevadas e chips |
| `gold` | `#FFC55A` | Acento primário: anel de foco TV/Roku, CTA principal, barra de progresso e indicador de fonte ativa |
| `text_primary` | `#F4F5F7` | Títulos, navegação ativa e metadados principais |
| `text_secondary` | `#9CA3B8` | Subtítulos, ano, duração, contagem de resultados e mensagens vazias |
| `error` | `#FF6B6B` | Erros de rede/fonte/credenciais (nunca confundir com estado vazio) |

## 2. Proporções, Grelha e Hierarquia

- **Hero cinematográfico:** altura 46% (TV/Roku) e 38% (Mobile), gradiente vertical suave de `transparent` → `bg` com no máximo 3 linhas de metadata (título, ano/duração/fonte, sinopse curta).
- **Cartões de catálogo (Filmes/Séries):** proporção **2:3** (poster-first), canto arredondado `12px` (Mobile/TV) / máscara limpa (Roku). Texto secundário abaixo do cartaz apenas quando relevante (ex.: `T2 E5` ou progresso).
- **«Continuar a ver»:** proporção **16:9** com barra de progresso inferior `3px` em `gold` sobre trilha `rgba(255,255,255,0.22)`.
- **Seletor exclusivo de fonte ativa:** pill persistente no topo da Home indicando a fonte ativa (**Todas**, **Add-ons Stremio** ou conta **Xtream** específica). Quando uma fonte exclusiva está selecionada, nenhuma fila de outra fonte pode aparecer.

## 3. Foco (10-Foot UI: Android TV e Roku) e Movimento

- **Anel de foco:** contorno `2px` em `gold` (`#FFC55A`) + escala `1.04`–`1.06`, sem deslocar cartões vizinhos.
- **Restauração de foco:** ao regressar de ficha ou reprodução, restaurar por `stableRowId` / `prevHeader` + verificação de limites do adapter.
- **Tempos de transição:** `180ms` para foco/chips, `240ms` para abertura de modal/ficha, curva `ease-out`. Sem animações bloqueantes antes da primeira moldura de vídeo.

## 4. Estados de Carregamento, Vazio e Erro

- **Carregamento inicial:** placeholders em `surface` (nunca ecrã preto silencioso).
- **Carregamento progressivo:** blocos de 120 itens em categorias Xtream grandes, com pesquisa em background (debounce `150ms`) sobre toda a categoria.
- **Vazio vs. Erro:**
  - *Sem fontes configuradas:* CTA direto para adicionar fonte.
  - *Fonte exclusiva sem resultados:* mensagem neutra indicando a fonte ativa e atalho para trocar de fonte.
  - *Falha de rede/API:* mensagem em `error` com ação **Tentar novamente** (nunca exibir "Catálogo vazio" numa falha).
- **Modo Infantil (`isKids`):** oculta atalhos Xtream VOD e conteúdos adultos em todas as plataformas e isola a cache de Home por perfil e modo.

## 5. Gate de integração

O contrato visual é uma especificação, não evidência de redesign executado. O motor Xtream em Task recebe conta temporária, não deve gravar credenciais ou URL de reprodução em ContentNode persistido/cache; deve pedir xtstream apenas no início da reprodução após verificar perfil, fonte ativa e geração. A chave é SHA-256 truncado do contrato Android (scheme://host:port/path|user, UTF-8), não um novo hash independente. A janela local não equivale a paginação de servidor. Validar em Roku física as transições, foco e o percurso de reprodução antes de fechar o lote.
