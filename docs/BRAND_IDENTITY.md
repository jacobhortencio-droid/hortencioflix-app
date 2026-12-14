# Identidade Hortêncioflix

A marca usa um H formado por duas faces que se encontram no centro. As diagonais sugerem o feixe de projeção e mantêm a silhueta reconhecível nos ícones pequenos. O nome usa Poppins Bold, com «Hortêncio» em marfim e «flix» em âmbar. O traço âmbar sob o símbolo repete a composição do ecrã de abertura e da faixa de Android TV.

| Cor | Valor | Utilização |
|---|---|---|
| Tinta | `#0B1019` | Fundo opaco da abertura, faixa e ícones |
| Marfim | `#F5F2ED` | Nome da aplicação |
| Âmbar | `#FFC16B` | Parte direita do símbolo, «flix» e traço |
| Coral | `#DF5356` | Parte esquerda do símbolo |
| Granada | `#8D2937` | Face secundária do símbolo |

Sobre o fundo sólido, o contraste WCAG do marfim é 17,06:1, o do âmbar é 11,88:1 e o do coral é 5,00:1. A granada é reservada ao detalhe do símbolo. As cores da abertura Android estão em `res/values/brand_palette.xml`.

## Android e Android TV

O Android usa o mesmo símbolo nas densidades mdpi a xxxhdpi, na variante circular e no ícone adaptativo com variante monocromática. A faixa Android TV inclui o nome e está disponível em 320 × 180 e 640 × 360 pixels. O símbolo e o nome são também usados pela interface existente.

A abertura dura 1,12 s com a escala de sistema a 1×. O ecrã apresenta primeiro o símbolo, depois o traço e o nome, antes de revelar a interface. A abertura do sistema fica disponível com as animações desativadas, a exploração por toque ou a poupança de energia. A sequência não recebe foco nem cria trabalho de rede.

## Roku

O manifesto usa ícones de 290 × 218 e 540 × 405 pixels e ecrãs de abertura de 1280 × 720 e 1920 × 1080. A animação dura 1,16 s. A opção **Definições → Animação de abertura** controla a animação e o som. Com a opção desativada, mantém-se o ecrã de abertura estático do sistema. O botão Voltar pode fechar a abertura quando chega à cena principal. Uma ligação de reprodução recebida pela cena também fecha a animação.

## Início em Roku

A navegação ocupa o cabeçalho, com a marca à esquerda e o perfil à direita. O destaque reserva espaço para o título ou logótipo e a sinopse à esquerda. A imagem panorâmica ocupa a faixa editorial com scrims que preservam o contraste do texto e a leitura dos cartazes. A composição respeita uma margem de 5% para os elementos prioritários no referencial Full HD usado pela aplicação.

O menu usa um fundo âmbar e texto escuro no foco ativo, com um fundo discreto na posição que manterá ao regressar. Os cartazes têm uma moldura âmbar e contorno escuro que se distinguem de imagens claras e escuras. A grelha aproxima a dimensão dos cartões fantasma da dimensão dos cartazes apresentados. O início mantém visíveis o nome do perfil, a versão e o estado de ligação da conta.

## Fonte e regeneração

`tools/brand/render_assets.py` contém a geometria original, o desenho dos recursos PNG e a síntese do som local usado no Roku. Para regeneração idêntica, usar Python 3.13 com Pillow 12.3.0 e a fonte incluída no repositório.

```sh
python3 -m pip install -r tools/brand/requirements.txt
python3 tools/brand/render_assets.py
python3 tools/brand/render_assets.py --check
python3 -m unittest discover -s tools/brand/tests -v
```

As fontes Poppins Bold e Medium já presentes na aplicação incluem o copyright de 2020 dos autores Poppins. O texto da licença SIL Open Font License 1.1 é distribuído no APK em `assets/licenses/poppins-OFL.txt`. [Poppins nos Google Fonts](https://github.com/google/fonts/tree/main/ofl/poppins)

## Verificação visual

O lote cobre os recursos de marca Android, Android TV e Roku, a abertura acessível e a respetiva documentação. A verificação dos recursos pode ser feita com a regeneração, a validação estática Roku e a inspeção da montagem que reúne os PNG de distribuição. O comportamento visual em dispositivo, a leitura por tecnologia de assistência, a intensidade do som na TV e a certificação Roku requerem ensaios de execução.

## Revelação das faces no próximo lote

A abertura usa a geometria original do H em duas camadas. As faces coral e âmbar aproximam-se em diagonais opostas, compõem o símbolo e só depois dão lugar ao traço de projeção e ao nome. A composição de Android TV fica maior que a do telefone, limitada pela altura disponível. No Roku, a opção de reduzir movimento desativa também a abertura animada, mantendo o ecrã estático do sistema. As camadas são recursos locais gerados pelo mesmo script e mantêm o orçamento temporal de 1,12 s no Android e 1,16 s no Roku.


### Cinema — ícone adaptativo Android
HF-10-03/05: vetor de primeiro plano e fundo adaptativo alinhados à paleta Cinema (#0B1019, #DF5356, #8D2937, #FFC16B). Geometria e variante monocromática preservadas. Os PNG de marca/TV/Roku e a fonte de regeneração continuam pendentes; o conector rejeitou um blob raster na criação da árvore. Sem mudança de assinatura, permissões, dependências ou distribuição. CI e inspeção das máscaras do launcher em hardware ainda necessários; tarefas PARCIAL mantidas.


## Estado da migração Cinema — Android e TV
O símbolo e suas duas faces, wordmark Android e banners 320 × 180 / 640 × 360 foram migrados para a paleta Cinema. A geometria e a fonte Poppins são preservadas. Nesse momento ainda faltavam os recursos Roku e a verificação integral; o commit 315d06e completou essa migração.


## Cinema — paleta e geração de recursos
A paleta em vigor substitui a referência histórica: noite #0B1019, marfim #F5F2ED, âmbar #FFC16B, coral #DF5356 e granada #8D2937. Os 27 PNG do gerador (16 Android/TV e 11 Roku), dois vetores e som original são validados por `python tools/brand/render_assets.py --check`. O script renderiza na paleta de referência para preservar antialiasing e aplica a transformação determinística Cinema; a comparação é exata por pixel, não por compressão. Ambiente testado: Python 3.13 e Pillow 12.3.0, instalado com `python -m pip install -r tools/brand/requirements.txt`. A camada monocromática, as geometrias e a licença Poppins mantêm-se. Sobre #0B1019, contraste: marfim 17,06:1, âmbar 11,88:1, coral 5,00:1, granada 2,27:1 (apenas face decorativa, não texto ou foco). Roku mantém HD/FHD exigidos pelo manifesto; não declarar suporte de assets 4K nativos sem necessidade de plataforma e ensaio físico.


## Movimento e abertura — Cinema
A opção local de redução de movimento Android afeta os caminhos editoriais que consultam a política partilhada e suprime a abertura; a animação também pode ser desligada separadamente. Em Roku a redução de movimento evita a abertura e as transições principais. A abertura não deve bloquear a aplicação: deadline, limpeza idempotente e dispensa por toque Android/tecla Roku. Não equivale a auditoria de todas as animações de todos os componentes. A identidade sonora original permanece inalterada.

## Cinema · 14 de dezembro de 2026

O launcher normal e o redondo usam os PNG por densidade e as variantes adaptativas, com fundo noite. O banner de TV e o splash Roku partilham o mesmo desenho. O manifesto Roku usa #0B1019 no intervalo antes da imagem. A abertura Android aceita toque, confirmação por comando e Voltar. A proteção de 1,5 s remove a camada se a animação não terminar enquanto a fila da interface responde.

| Recurso | Origem e distribuição |
|---|---|
| Títulos e marca | Poppins Medium/Bold. O APK inclui assets/licenses/poppins-OFL.txt. |
| Corpo | Inter Regular/SemiBold/Bold. Os três ficheiros indicam versão 4.000, git-a52131595. O APK inclui assets/licenses/inter-OFL.txt, obtido do [projeto Inter v4.0](https://github.com/rsms/inter/blob/v4.0/LICENSE.txt). |
| Símbolo, faces, halo, fundo e som | Geração local em tools/brand/render_assets.py. A composição do nome depende de Poppins Bold. |
| Imagens de catálogo | Os serviços configurados fornecem a arte em execução. As referências do proprietário servem para comparação visual e não são incorporadas no pacote. |

O teste de contratos verifica a ligação do launcher aos recursos, as duas variantes adaptativas, as referências da abertura Roku e o contraste em fundos sólidos. A validação de máscaras, tamanhos aparentes e overscan continua dependente dos aparelhos.
