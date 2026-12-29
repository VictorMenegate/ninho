# Arte do Ninho

O filhote é desenho vetorial feito em código e animado no próprio aparelho. Objetos e cenários são
modelos 3D renderizados no Blender, sem janela. Os scripts de tudo ficam nesta pasta.

## O filhote

`arte/filhote/` desenha sete corpos. Seis dividem a mesma cabeça, a de `cabeca.py`: sentado de frente, de perfil, deitado, de
pé vindo para cá (`vindo`), com o focinho no chão (`rastro`) e de barriga para cima, visto de lado (`barriga`). De costas só há a
nuca e as orelhas. **A cara é uma só:** corpo novo usa `cabeca()` e nunca desenha outro rosto, senão parece outro cachorro.
De frente ela olha reto e tudo nela e no corpo é espelhado: desenhe um lado e use `par`, `espelhar` ou `inteiro`. No perfil e
no `rastro` ela está em três quartos; no `rastro`, abaixada e de boca fechada: `rosto` e `nariz` descem um pouco, mas a mandíbula
continua inteira, senão o focinho parece cortado. O `nariz` tem osso próprio, para cheirar sem levar a cara junto.
As pernas e o peito do sentado e do de pé estão em `corpo.py`; as pernas de duas partes, o rabo e as tintas dos de lado, em
`de_lado.py`.
`python3 arte/filhote/publicar.py` grava cada um em `app/src/main/assets/filhote/<corpo>.json`:

- `ossos`: nome, eixo de giro e osso de cima. Girar o `tronco` leva junto `cabeca`, `orelha_e`, `rabo`…
  A `base` é um deslocamento, giro e escala fixos: o corpo encolhe em volta das patas e a cabeça cresce
  um pouco, porque filhote é cabeçudo.
  `base` gira também o deslocamento: para pôr uma cabeça girada num lugar, prenda-a a um osso `apoio` que só anda.
- `formas`: caminhos SVG na ordem de pintura, cada um preso a um osso, com cor, gradiente ou traço.
- `solas`: osso, meio e largura do que encosta no chão. É daí que sai a sombra: uma larga e fraca do corpo e uma escura
  colada em cada pata, que some quando ela sobe. Pata sem sola parece solta no ar.

O pelo segue três regras, todas em `cabeca.py`:

1. **Um degradê só por corpo** (`pelagem`): caramelo no meio, creme nas pontas. Nenhuma parte tem tinta
   própria, então perna, peito e tronco não emendam. No corpo, `SOMBRA` escurece só os tons que já são sombra, até a
   cor das orelhas: a luz fica como está.
2. **Luz e sombra são véus**: um degradê recortado na peça, nunca linhas umas sobre as outras.
3. **Mecha só no contorno**, deitada para fora, do mesmo tamanho na tela em qualquer parte, com outra
   quase branca atrás. Por dentro ele é liso, com poucos riscos no rumo do pelo.

No app, `Boneco` pinta, `Pose` guarda giro, deslocamento, escala e transparência de cada osso e
`Encenacao.kt` diz como a pose muda com o tempo. Não há quadro gravado: a mesma animação sai lisa em
qualquer tamanho e taxa de atualização, e a roupa acompanha o osso em que está presa.

Refazer traço, degradê e recorte a cada quadro pesa, então `Boneco.figurar` pinta cada peça (as formas
seguidas do mesmo osso) uma vez, ao abrir o app, e a tela só gira as figuras. Widget, aviso e figurinha
continuam saindo dos traços. `BonecoTest` confere que os dois jeitos dão o mesmo desenho.

- As patas pisam a 92% da altura do quadro, que é quadrado (`CHAO`).
- Animação que não se repete começa e termina na pose de `parado`; há teste para isso. Só
  `sentar-de-pe` foge à regra: começa de pé, para emendar em `em-pe`.
- **O que é mole vai atrás** (`Molas.kt`): orelhas, rabo, focinho e língua são pesos presos por mola ao osso de cima. A
  encenação move a cabeça e o tronco; o atraso, o balanço que passa do ponto e o assentar saem da conta, então não
  desenhe à mão o eco de uma orelha. As molas só existem na tela: widget, aviso e foto são a pose pura. Os tufos do
  peito e da cabeça não têm osso próprio e não balançam.
- **Pata erguida é outro desenho** (`patinha_e` e `patinha_d`, iguais), de sola para cá: girada, a perna sumiria atrás da coxa.
  `erguerPata` e `abanarPata` trocam o `braco` por ela com a pata ainda embaixo, onde os dois se parecem. A de trás com que ele
  se coça (`perna_erguida` e `pe_erguido`) toma o lugar da `coxa_d` do mesmo jeito, com `erguerPerna`; o pé passa por cima da orelha.
  Perna nova assim entra em `ERGUIDAS`, para não sumir no ar quando outra animação o interrompe.
- **De lado, a pata pisa** (`apoiar`, em `Encenacao.kt`): incline o tronco com `inclinar` e apoie cada perna depois; joelho e
  tornozelo dobram o que for preciso para a pata ficar chata no chão. As medidas em `APOIOS` são as das juntas de `de_lado.py`
  (perna, `_canela` e `_pata`): mudou uma, mude a outra.
- **Trocar de corpo é virar** (`Virada.kt`): o que sai se estreita e abaixa, o que entra se abre do mesmo tamanho, com as
  patas da frente no mesmo ponto do chão, o meio da cabeça no mesmo lugar e uma piscada na hora da troca. Vale entre duas
  animações e dentro de uma: basta declarar as trocas em `Corpos`. `ViradaTest` mede quanto a cabeça pula. Para o de
  barriga para cima ele tomba, e de lá para o de lado sai agachado. Corpo novo precisa das medidas dele em `porte`, em
  `RABO` (`Molas.kt`) e em `NO_PESCOCO`.
- **Olho que muda de desenho passa pela pálpebra**: use `olhos(qual, quanto)`, que fecha e abre. Pálpebra parada a meio
  caminho deixa ele bravo; se for de sono, ela pende para fora.
- `python3 arte/filhote/folha.py <saida.png>` monta uma folha com as poses e `python3 arte/filhote/rostos.py` refaz as
  caras de humor e o ícone. Os dois usam o ImageMagick.
- Mudou o formato dele? `BOCA`, `ALTO_DELE`, `CABECA_DELE` e `NO_PESCOCO` ficam em `FilhoteAnimado.kt`. As
  prévias dos widgets saem de `WidgetFotos`: copie `app/build/fotos/previa_*.webp` para `res/drawable-nodpi`.

| Animação | Volta | O que acontece |
| --- | --- | --- |
| parado | sim | dez segundos: respira, passa o peso de um lado para o outro, o rabo varre e para, às vezes pisca duas vezes. Entre uma coisa e outra ele retoma de onde estava |
| feliz | sim | a traseira inteira rebola com o rabo, a cabeça fica no lugar e as patas da frente sapateiam, uma de cada vez |
| triste | sim | cabeça baixa; um suspiro levanta os ombros e o deixa mais murcho; pede com os olhos, o rabo tenta e desiste |
| dormindo | sim | a cabeça caída no travesseiro da pata; três fôlegos fundos por volta, o do meio um suspiro; uma vez a orelha espanta o nada, outra as patas correm no sonho |
| comendo | sim | três vezes o focinho mergulha, abocanha e ergue de um tranco, um lado da boca de cada vez; mastiga, engole levantando a cabeça; o rabo fica baixo e contente |
| carinho | sim | empurra a cabeça na mão, escorrega para o outro lado e empurra de novo; a perna de trás treme sozinha |
| correndo | sim | galope de perfil, virado para a direita |
| pulo | não | agacha e segura, estica, voa com as patas abertas, cai e afunda |
| sacudir | não | fica de pé, finca as patas abertas e se sacode: começa na cabeça, passa pelo tronco e acaba na ponta do rabo, com as orelhas voando; senta de novo |
| sentar | não | levanta e senta de lado: a traseira desce primeiro, com as patas da frente no lugar e as de trás entrando debaixo dele; vira para nós e abana esperando o elogio |
| pata | não | passa o peso para o outro lado, ergue a pata e acena com o punho |
| deitar | não | as patas da frente escorregam, uma e depois a outra, e o peito desce por último; abana deitado e levanta |
| rolar | não | deita, procura o chão com a bochecha e tomba; de costas, se esfrega de um lado para o outro, para olhando para nós, rola por cima, sai agachado, estica as pernas, se sacode e senta |
| latir | não | dois latidos: enche o peito, e o tranco joga a frente para cima, com as patas da frente saindo do chão e a anca parada |
| puxar | sim | de perfil para a direita, o peso todo na traseira e as patas da frente freando: puxa de uma vez, segura sacudindo a cabeça de um lado para o outro e cede devagar |
| em-pe | sim | de pé, esperando a ordem no treino: abana, para, abana de novo |
| sentar-de-pe | não | de pé, senta como em `sentar` e fica sentado |
| farejando | sim | anda para a direita com o nariz rente ao chão, de um lado ao outro do rastro: puxa o ar em rajadas, para e puxa de novo |
| indo | sim | galope visto de trás: a sola aparece quando a perna deixa o chão |
| vindo | sim | galope visto de frente |

As manias, em `Manias.kt`, são o que ele faz sozinho quando ninguém mexe com ele. `AToa.kt` sorteia uma a cada
poucos segundos, sem repetir as três últimas, e em casa a chance muda com o que ele está sentindo. Nenhuma volta:

| Mania | O que acontece |
| --- | --- |
| espiar | ouve um barulho: fecha a boca, o rabo para, procura dos dois lados |
| inclinar | cabeça caída para um lado e depois para o outro |
| bocejar | boca toda aberta, treme no fim e mastiga o sono |
| cocar | a orelha treme, o peso cai para um lado e a perna de trás sobe até a orelha: seis patadas, para de pé no ar para sentir, coça de novo e sacode a cabeça |
| lamber | língua no focinho, de um lado ao outro |
| linguinha | esquece a língua para fora |
| fungar | focinho para o alto, seguindo um cheiro |
| espreguicar | levanta e faz a reverência: peito no chão, traseira no alto, patas esticadas e um bocejo; depois o peso vai para a frente e uma perna de trás se estica |
| espirrar | ah, ah... e a cabeça desce de uma vez |
| rodar | duas voltas atrás do rabo, e senta tonto |
| orelha | a orelha espanta uma mosca |
| descansar | deita, pesca duas vezes, cochila, confere com um olho e volta a sentar |
| ofegar | língua para fora e fôlego curto |
| sapatear | uma pata, a outra, uma pata, a outra |

As dos jogos, em `Danca.kt`:

| Animação | Volta? | O que acontece |
| --- | --- | --- |
| dancar | sim | um compasso de quatro tempos: pisa e joga o corpo para o outro lado a cada um |
| passo-e, passo-d | não | uma pata para o alto, para o lado dela |
| passo-alto | não | pula com as duas |
| careta | não | azedo: olhos apertados, língua para fora, cabeça sacudindo |

As comemorações, em `Festejos.kt`. Desligadas as animações do celular, cada uma mostra o ponto que a resume (`parada`):

| Animação | Volta? | O que acontece |
| --- | --- | --- |
| festa | sim | nível novo: agacha tremendo, salta dando uma volta inteira, cai amassado, sapateia, joga uma pata para cada lado e senta de peito estufado. Só o final se repete (`refrao`) |
| vitoria | não | jogo ganho: um pulo com as duas patas para o alto |
| desfilar | não | roupa nova: uma volta no lugar, e posa piscando um olho |
| beijo | não | o rosto chega perto da tela e dá duas lambidas; também é truque |
| chegada | não | entra galopando de fora da tela, freia derrapando e senta abanando |

Os truques que não estão acima, em `Truques.kt`. `poseDoTruque` diz qual animação é de qual truque e o melhor instante para o retrato
dele, na lista, no show e no álbum:

| Animação | Volta? | O que acontece |
| --- | --- | --- |
| reverencia | não | vira de lado, peito no chão e traseira no alto, com o rabo a mil e os olhos em nós |
| toca | não | a pata sobe até a altura do focinho, com a sola para cá, bate e espera um instante lá em cima |
| bailar | não | um compasso e meio do gingado de `dancar` e o pulo de `passo-alto` |
| passarela | não | sai de lado, dá meia volta de costas, vem até o meio, posa e pisca |

Com o parâmetro `tempo` do `FilhoteAnimado`, quem diz o ponto da volta é quem chama: na dança é a música.

Quando a animação muda, a pose antiga vira a nova em dois décimos de segundo (`Pose.vir`), ou vira de corpo, então ele
pode ser interrompido em qualquer ponto. Depois do carinho a volta é mais lenta. Com `atencao`, de 0 a 1, ele percebe
alguém por cima do que estiver fazendo: em casa, é o que acontece assim que o dedo encosta.

## O resto

- `res/drawable-nodpi/obj_<nome>.webp`: objeto ou ícone, 320 x 320, fundo transparente, o objeto
  ocupando uns 88% do quadro. Os esconderijos, o baú, o buraco e a pedra aparecem grandes no jogo: 480 x 480.
  O que se junta no ninho sai de `ninho_<lugar>.py`: 480, ou 720 para o que é maior que ele, sempre com o pé encostado embaixo do
  quadro. O varal de luzes passa da largura da tela e tem 960.
  O que enfeita as semanas de festa sai de `datas.py`. Três figuras pendem do varal, no alto da casa, e uma fica no chão, à
  esquerda dele: esta também tem 480, com o pé encostado embaixo do quadro (`pe=1` no `publicar.sh`).
- `res/drawable-nodpi/humor_<id>.webp`: a cara do filhote em cada humor, 320 x 320.
- `res/drawable-nodpi/cenario_<id>.webp`: fundo de 1080 x 2160, com o meio livre para o filhote. O chão
  encontra o fundo a 64% da altura e o filhote pisa por volta de 75% (é onde estão o tapete e a toalha).
  `cenario_jardim` é o quintal sem a casinha e a árvore, que no esconde-esconde são peças soltas.

### Um cenário novo

Uma função em `arte/cenarios/` (`dentro`, `fora`, `estacoes`, `festa` ou `espaco`), o nome dela em `CENAS`, no `render.py`, e o item em
`servidor/src/contrato/filhote.json`: casa, cuidados, foto, widget e álbum leem dali. O servidor precisa receber o contrato novo
antes do app, porque é ele que aceita a compra, a mudança e a foto. Cada cenário com preço vira uma figurinha, e a parede do álbum só
fecha com grupos múltiplos de três.

Prova em poucos segundos com `--parte 0.35 --amostras 12 <nome>`; o `publicar.sh` aceita a pasta com um PNG só. Ao longe, `morro` e
`plantar` põem cada árvore no morro certo, e `semear` espalha folha, flor e confete numa malha só.

O que cada tela mostra, em fração da imagem (u para a direita, v para baixo):

- Casa: o alto some até v .06, e até .22 em tela de 360 x 640. O desenho cobre u .10 a .36 e o calendário u .68 a .95, os dois de v .15 a
  .31 (.32 a .43 na tela baixa). Ele cobre u .17 a .80 e v .43 a .75: atrás da cabeça, nada laranja nem caramelo. Livre de verdade é
  u .38 a .66, v .07 a .40. No chão, à frente das patas, ficam a pá do tesouro (à esquerda) e o álbum (à direita).
- Loja: o palco mostra v .40 a .77, e a miniatura só v .56 a .79. É ali que o lugar precisa ser reconhecido.
- Widget: v .40 a .80. Foto do casal: v .27 a .82. Figurinha: v .32 a .82.

O que se mexe na casa está em `filhote/casa/VidaNoCenario.kt`, em fração da imagem. Mudou de lugar a roda-gigante, a fogueira ou a
janela com chuva? Mude lá também.

### O ninho

Quatro fundos, de `ninho.py` (`cenario_ninho_<lugar>`; o do jardim é o `cenario_jardim`), nascem vazios, e cada peça é um objeto solto por
cima. `VAGAS`, em `filhote/ninho/Lar.kt`, diz onde cada uma pisa, o tamanho e de onde até onde ela encosta no chão, que é de onde sai a
sombra. A ordem da lista é a de pintura, do fundo para a frente, e o meio fica livre: é onde ele se senta. Casa, foto, widget e
figurinha montam o lugar por `abrirLar`, então mudar uma vaga muda em todos. Peça nova: a função em `ninho_<lugar>.py`, o nome em
`render.py`, o tamanho em `publicar.sh`, a vaga e o item em `ninho`, no `filhote.json`. `NinhoFotos` fotografa os quatro cheios.

### Uma roupa nova

Uma função em `roupas.py` ou `guarda_roupa.py`, vista bem de frente, e o item no `filhote.json`: com `preco` ela vai para a loja, com
`nivel` só a partir dele, e com `premio` vem de presente. Chapéu também entra em `ALTOS` (`FilhoteAnimado.kt`), que o encolhe para caber no
retrato, e em `ALTURAS` (`foto/Cena.kt`), que é quanto espaço a foto guarda acima da cabeça. Um teste mede e acusa a altura errada.

### O passeio

Quatro camadas que rolam para o lado, cada uma no seu passo, e emendam nelas mesmas. Todas na mesma
escala: 1080 px de imagem são a largura da tela.

| Arquivo | Tamanho | Onde vai |
| --- | --- | --- |
| `passeio_ceu` | 1080 x 2160 | tela cheia |
| `passeio_longe` | 2160 x 700, transparente | a base encosta no topo do chão |
| `passeio_perto` | 2160 x 700, transparente | por cima do chão, entrando 40 px nele: a base se desmancha na grama |
| `passeio_chao` | 2160 x 640 | embaixo; a calçada vai de 17% a 62% da altura dele, e o filhote pisa a uns 36% |

### Refazer

Os objetos e, embaixo, os cenários e o passeio. Sem nome, saem todos; a pasta é de passagem.

```
blender -b -P arte/objetos/render.py -- <pasta> [nome ...]
arte/objetos/publicar.sh <pasta>

blender -b -P arte/cenarios/render.py -- <pasta> --amostras 64 [nome ...]
arte/cenarios/publicar.sh <pasta>
```

Os sons: `python3 arte/sons/gerar.py`, com numpy e ffmpeg. As músicas: `python3 arte/sons/musicas.py <pasta> [nome ...]`.

### As músicas

`musicas.py` compõe e grava cinco faixas, sem nenhuma amostra pronta: a partitura está no código, em notas como `c5:2`
(nota e quantas colcheias dura), e os instrumentos são síntese. Cada faixa mora num anel do tamanho exato dela: o que
passa do fim cai no começo, então ela se repete sem emenda.

| Faixa | Onde toca | Como é |
| --- | --- | --- |
| `casa` | casa, loja, álbum, comida e banho | 78 por minuto, ukulele dedilhado e kalimba |
| `brincar` | jogos | 118 por minuto, xilofone e palmas |
| `passeio` | passeio | 104 por minuto, assobio e ukulele |
| `dormir` | enquanto ele dorme | caixinha de música, em três tempos |
| `danca` | jogo de dança | 120 por minuto; toca uma vez, e o jogo conta o tempo por ela |
