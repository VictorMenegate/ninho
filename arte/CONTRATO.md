# Arte do Ninho

Toda a arte sai do Blender, sem janela, a partir dos scripts desta pasta. As imagens prontas ficam no
app; os scripts ficam aqui para poder refazer qualquer uma.

## O filhote

`app/src/main/assets/filhote/<animação>/00.webp, 01.webp…` e `app/src/main/assets/filhote/<animação>.json`:

```json
{ "quadros": 16, "fps": 12, "volta": true,
  "ancoras": { "cabeca": [[0.50, 0.14, 0, 0.30], …], "rosto": […], "pescoco": […], "boca": […] } }
```

- Quadro de 640 x 640, fundo transparente, sem sombra no chão. As patas pisam a 92% da altura, com o
  corpo centrado em x = 0,5. A câmera e a luz são as mesmas em todas as animações.
- Uma âncora por quadro: `[x, y, graus, largura]`, com x, y e largura em fração do quadro e graus no
  sentido do relógio. `cabeca` é onde pousa um chapéu, `rosto` o meio dos olhos, `pescoco` a coleira,
  `boca` a ponta do focinho.
- `volta: true` fecha o ciclo sem salto. `volta: false` começa e termina na pose do quadro 0 de `parado`.

| Animação | Volta | O que acontece |
| --- | --- | --- |
| parado | sim | sentado de frente, respira, pisca, mexe o rabo |
| feliz | sim | rabo rápido, língua de fora, corpo balança |
| triste | sim | cabeça baixa, orelhas caídas, olha para cima |
| dormindo | sim | enrolado, respiração lenta |
| comendo | sim | cabeça baixa mastigando, orelhas balançam |
| carinho | sim | olhos fechados, cabeça empurra para cima, uma pata treme |
| correndo | sim | galope de perfil, virado para a direita |
| pulo | não | agacha, pula de frente com as quatro patas, cai |
| sacudir | não | sacode a água, orelhas voando |
| sentar | não | levanta e senta de novo |
| pata | não | oferece a pata da frente |
| deitar | não | deita de barriga e volta |
| rolar | não | rola no chão e volta |
| latir | não | dois latidos, a cabeça vai junto |
| puxar | sim | de perfil para a direita, corpo para trás, puxando com a boca |

## O resto

- `res/drawable-nodpi/obj_<nome>.webp`: objeto ou ícone, 320 x 320, fundo transparente, o objeto
  ocupando uns 88% do quadro.
- `res/drawable-nodpi/humor_<id>.webp`: a cara do filhote em cada humor, 320 x 320.
- `res/drawable-nodpi/cenario_<id>.webp`: fundo de 1080 x 2160, com o chão a partir de 70% da altura e o
  meio livre para o filhote.
