# Identidade Hortêncioflix

A marca usa um H formado por duas faces que se encontram no centro. As diagonais sugerem o feixe de projeção e mantêm a silhueta reconhecível nos ícones pequenos. O nome usa Poppins Bold, com «Hortêncio» em marfim e «flix» em âmbar. O traço âmbar sob o símbolo repete a composição do ecrã de abertura e da faixa de Android TV.

| Cor | Valor | Utilização |
|---|---|---|
| Tinta | `#0F1014` | Fundo opaco da abertura, faixa e ícones |
| Marfim | `#F6EFE4` | Nome da aplicação |
| Âmbar | `#FFC55A` | Parte direita do símbolo, «flix» e traço |
| Coral | `#FF4D69` | Parte esquerda do símbolo |
| Granada | `#9F2146` | Face secundária do símbolo |

Sobre o fundo sólido, o contraste WCAG do marfim é 16,65:1, o do âmbar é 12,12:1 e o do coral é 5,90:1. A granada é reservada ao detalhe do símbolo. As cores da abertura Android estão em `res/values/brand_palette.xml`.

## Android e Android TV

O Android usa o mesmo símbolo nas densidades mdpi a xxxhdpi, na variante circular e no ícone adaptativo com variante monocromática. A faixa Android TV inclui o nome e está disponível em 320 × 180 e 640 × 360 pixels. O símbolo e o nome são também usados pela interface existente.

A abertura dura 1,12 s com a escala de sistema a 1×. O ecrã apresenta primeiro o símbolo, depois o traço e o nome, antes de revelar a interface. A abertura do sistema fica disponível com as animações desativadas, a exploração por toque ou a poupança de energia. A sequência não recebe foco nem cria trabalho de rede.

## Roku

O manifesto usa ícones de 290 × 218 e 540 × 405 pixels e ecrãs de abertura de 1280 × 720 e 1920 × 1080. A animação dura 1,16 s. A opção **Definições → Animação de abertura** controla a animação e o som. Com a opção desativada, mantém-se o ecrã de abertura estático do sistema. O botão Voltar pode fechar a abertura quando chega à cena principal. Uma ligação de reprodução recebida pela cena também fecha a animação.

## Fonte e regeneração

`tools/brand/render_assets.py` contém a geometria original, o desenho dos recursos PNG e a síntese do som local usado no Roku. Para regeneração idêntica, usar Python 3 com Pillow 13.0.0 e a fonte incluída no repositório.

```sh
python3 tools/brand/render_assets.py
python3 tools/brand/render_assets.py --check
```

As fontes Poppins Bold e Medium já presentes na aplicação incluem o copyright de 2020 dos autores Poppins. O texto da licença SIL Open Font License 1.1 é distribuído no APK em `assets/licenses/poppins-OFL.txt`. [Poppins nos Google Fonts](https://github.com/google/fonts/tree/main/ofl/poppins)

## Verificação visual

O lote cobre os recursos de marca Android, Android TV e Roku, a abertura acessível e a respetiva documentação. A verificação dos recursos pode ser feita com a regeneração, a validação estática Roku e a inspeção da montagem que reúne os PNG de distribuição. O comportamento visual em dispositivo, a leitura por tecnologia de assistência, a intensidade do som na TV e a certificação Roku requerem ensaios de execução.
