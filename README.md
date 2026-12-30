# Ninho

Um app Android só para duas pessoas: um filhote de golden que o casal cria junto, desenhos que aparecem na tela inicial do outro, humor do dia, datas especiais e pedidos que rendem ossinhos.

Feito com Kotlin, Jetpack Compose, Glance, Firebase (Auth, Firestore e FCM), servidor em TypeScript, arte e animação por código, testes automatizados e integração contínua.

![Casa, a semana do Natal, desenhar, foto e hora de dormir](docs/inicio.webp)

## O que faz

- **Filhote**: os dois cuidam do mesmo. Dar comida na boca, dar banho com espuma e chuveiro, pôr para dormir, fazer carinho. Ele sente fome, sono e saudade com o passar das horas, e nunca morre. São cinquenta níveis, e cada um traz alguma coisa: um truque, uma roupa, um lugar ou ossinhos. Quando ninguém mexe com ele, ele se vira: boceja, se coça, espia um barulho, corre atrás do rabo. Ele não fala: o que quer aparece em figuras. Se o dia passa sem ninguém cuidar, ele chama uma vez, no começo da noite.
- **Casa**: ele no meio da tela, e em volta só o que tem motivo para aparecer. O que ele precisa surge na hora em que precisa, no máximo duas coisas de cada vez, e todo cuidado continua a dois toques, na ficha que abre pelo nível. Os recados e novidades vêm num balão por vez. São onze cenários, cada um com um movimento discreto: pétalas, folhas, fogueira, roda-gigante.
- **Festas**: na semana do Carnaval, Páscoa, Dia dos Namorados, São João, Dia das Crianças, Halloween, Natal e Ano-Novo, a casa ganha varal, um enfeite ao lado dele e algo no ar, e luzinhas correm pela barra de abas. O aniversário do namoro também enfeita. E ele comemora: dança quando sobe de nível, pula de vitória no fim de um jogo, se exibe com roupa nova e entra correndo quando alguém volta.
- **Brincar**: bolinha, cabo de guerra, esconde-esconde no jardim, passeio com pulos e poças, chuva de petiscos, copinhos, bolhas de sabão e dança no ritmo da música, com três estrelas para buscar e o recorde de cada um. Dá para jogar quantas vezes quiser, mas cada brincadeira rende ossinho uma vez por dia. E doze truques, ensinados por gestos, com um show de memória para quem já sabe dois.
- **Ninho**: o lugar que os dois constroem, de um quintal vazio a um balão sob as estrelas. São 24 peças em quatro lugares, e cada uma é uma vaquinha: os dois vão pondo ossinhos até ela ficar pronta. Ele pode morar em qualquer um dos lugares, com tudo o que já está lá. Completar leva meses.
- **Tesouro do dia**: ele fareja, desenterra umas coisas que não eram o tesouro, e você cava. Um só para os dois, sorteado no servidor, e quem chega depois vê quem achou e o quê.
- **Álbum**: 105 figurinhas que se colam sozinhas conforme o casal cuida, brinca e se escreve. A que falta diz o que fazer.
- **Mandar**: desenho, recado ou foto, numa aba só, e trocar de um para outro não perde o que estava no meio. O desenho vai para o widget do outro na hora. O recado, o filhote entrega na boca. A foto é uma polaroide dele, com pose, moldura e legenda, que também dá para guardar na galeria ou mandar por outro app.
- **Pedidos**: um pede, o outro faz e os ossinhos caem: no pequeno, na hora; nos maiores, quando quem pediu confirma. O que é de sempre volta sozinho, todo dia ou toda semana, e quem deixou passar um dia não acumula. Eles compram comida, roupas e cenários para o filhote, peças do ninho ou vales que um oferece ao outro ("massagem", "escolher o filme"). O que está em aberto fica numa notificação fixa, que abre a lista.
- **Nosso**: humor do dia dos dois, contado com um toque, contagem para as datas especiais com lembrete, e uma lista de coisas para fazer juntos. Na dúvida, “Escolhe pra gente”: ele fareja e volta com um dos planos na boca, sem repetir até acabarem. Um programa feito por dia rende ossinhos para os dois.
- **Mercado**: a lista de compras dos dois. Escreveu, confirmou, entrou, e o teclado continua aberto. Tocar risca e manda para o carrinho, na cor de quem pegou.
- **Widgets**: desenho do outro, filhote com um botão para o que ele pede, e humor com a próxima data.
- **Cor de cada um**: o app inteiro fica azul para uma pessoa e roxo para a outra. O que é do outro aparece sempre na cor do outro.

![Dar comida, banho, show de truques, tesouro do dia e álbum](docs/cuidar.webp)

![Esconde-esconde, passeio, cabo de guerra, chuva de petiscos e dança](docs/brincar.webp)

![Pedidos, nosso, mercado, sorteio do programa e loja](docs/casal.webp)

![Pondo ossinhos no jardim, o jardim pronto, o lago, a pracinha e a noite](docs/ninho.webp)

![Widgets](docs/widgets.webp)

## Como rodar

Para usar, baixe o APK no [último release](https://github.com/VictorMenegate/ninho/releases/latest): serve para qualquer casal, a partir do Android 8.

Para mexer no código não precisa de conta nenhuma: o app compila sem `google-services.json` e, nesse caso, conversa com os emuladores do Firebase e troca o login do Google por dois botões, “Sou Ana” e “Sou Beto”.

Precisa de JDK 17 para o app, JDK 21 ou mais novo para os emuladores, Node 22 e o SDK do Android.

```bash
cd servidor && npm ci && npm run emuladores    # o banco, o login e o servidor
```

Em outro terminal, com um aparelho ou emulador ligado:

```bash
adb reverse tcp:9099 tcp:9099 && adb reverse tcp:8080 tcp:8080
./gradlew :app:installDebug
```

Com um celular só, um script faz o papel da outra pessoa: `node servidor/scripts/parceiro.mjs aceitar 123456`, `desenhar`, `pedir`, `fazer`, `recado`. Sem nada depois do nome, ele lista as ações. O emulador não entrega push; lá o widget se atualiza ao abrir e fechar o app.

Para pôr no ar com o seu próprio Firebase e o seu servidor, veja [docs/instalar.md](docs/instalar.md).

## Decisões técnicas

**O filhote é um boneco, não um vídeo.** Cada posição (sentado, de perfil, deitado, indo, vindo, farejando e de barriga para cima) é um desenho vetorial com ossos, gerado por scripts em `arte/filhote`. Uma animação é uma função do tempo que gira e estica ossos. Por isso ela sai lisa em qualquer tamanho, as roupas acompanham a cabeça e o pescoço, os olhos seguem o dedo e ele carrega na boca o que for preciso, em 400 KB de JSON no lugar de centenas de imagens. Cada peça é pintada uma vez ao abrir o app, e a cada quadro a tela só gira umas 30 figuras: refazer mais de cem traços com degradê e recorte pesaria num celular simples.

**O que é mole vai atrás.** Orelhas, rabo, focinho e língua são pesos presos por mola: a animação move a cabeça e o tronco, e o balanço sai da conta. Quando ele muda de posição, o desenho que sai e o que entra se encontram no mesmo quadro, com o meio da cabeça no mesmo ponto e uma piscada na hora da troca. Um teste mede quanto ela pula.

**Fome sem relógio no servidor.** Nenhuma tarefa agendada baixa a barriga dele. O banco guarda o valor e a hora da última mudança, e quem lê calcula quanto caiu. O app e o servidor fazem a mesma conta a partir do mesmo `filhote.json`, que também tem preços, efeitos, truques, níveis e as peças do ninho.

**Ossinho só muda no servidor.** Cuidar, comprar, pôr na vaquinha, confirmar um pedido, fazer um programa a dois e trocar um vale passam pelo servidor, em transação. Dois toques ao mesmo tempo, um em cada celular, pagam uma vez só. Quem cuida, compra ou cava e fica sem resposta tenta de novo com o mesmo identificador, e o servidor devolve a resposta da primeira vez em vez de cobrar outra. Pedido e vale nem precisam disso: cada passo só vale a partir do estado anterior. No pedido que se repete, a mesma transação que paga abre o próximo, então não há como pagar sem abrir nem abrir dois. O que não vale ponto (datas, humor, afazeres, mercado, desenhos) é escrito direto no Firestore, funciona sem internet e é conferido pelas regras.

**O tamanho do jogo é uma conta com teste.** `ritmo.test.ts` joga centenas de dias em milissegundos, com um casal que faz tudo e outro que aparece um pouco por dia, a partir dos mesmos números que o servidor usa. Se alguém mexe num preço e o jogo acaba cedo, a primeira peça sai do primeiro dia ou sobram níveis sem novidade, o teste acusa.

**Um servidor sem porta.** O app nunca chama o servidor. Ele deixa a chamada num documento do Firestore, e um processo em Node, que só escuta essa fila, escreve a resposta no mesmo lugar. Não há endereço, certificado nem porta aberta para cuidar, qualquer máquina com internet serve, e o que chega enquanto ele reinicia continua lá. Chamada com mais de quinze segundos é largada, porque quem pediu já viu o erro. Uma conexão também pode morrer calada, e o Firestore leva quase um minuto para notar: com 4 segundos sem resposta, o app fecha o soquete ele mesmo, a conexão se refaz na hora e a chamada chega. E o projeto inteiro cabe no plano gratuito do Firebase, sem cartão.

**Desenho na hora, com rede de segurança.** O desenho é guardado como traços, não como imagem, e cabe em um documento. A notícia de que ele existe entra na fila no mesmo lote, então ou vão os dois ou nenhum, e sem internet esperam juntos. O servidor avisa o outro celular por push de alta prioridade, o app baixa o desenho e redesenha o widget sem abrir. Como o Android pode segurar o push para economizar bateria, uma busca de hora em hora cobre o que se perder.

**A foto viaja como descrição.** A polaroide que vai num recado não é imagem: são a pose, o lugar, as roupas, a moldura e a legenda, e o outro celular a revela igual. O projeto não precisa guardar arquivo nenhum na nuvem.

**Conectar por código.** Seis números que valem um dia e um uso, e oito erros travam quem chuta por uma hora. O app conta o prazo a partir da chegada do código, e não pela hora do celular, que pode estar errada. O identificador do casal só é gravado pelo servidor: se o app pudesse gravá-lo, qualquer pessoa entraria em qualquer casal. Dali em diante, as regras do Firestore conferem em cada leitura e escrita que quem pede é um dos dois.

**Sair precisa ser tão fácil quanto entrar.** Qualquer um dos dois desconecta sozinho, sem o outro concordar, e na mesma hora ninguém mais lê o ninho: as regras olham um único campo do casal. Ele fica guardado por trinta dias, para o caso de os dois voltarem, e depois uma faxina do servidor o apaga. Apagar a conta leva tudo na hora, no app ou [pela internet](https://victormenegate.github.io/ninho/apagar/), que manda a mesma chamada pela mesma fila. E dá para denunciar, também depois de separados, sem que a outra pessoa saiba.

**Versão nova sem loja.** `scripts/lancar.sh` compila, assina e publica um release aqui no GitHub, com o APK e um `versao.json`. O app olha esse arquivo de tempos em tempos, baixa a versão nova e, do Android 12 em diante, se troca sozinho quando ninguém o está usando. O número da versão é a quantidade de commits, então não há como esquecer de aumentá-lo. A Play Store não aceita app que se atualiza sozinho: para ela, `scripts/loja.sh` gera o mesmo app sem essa parte, com a mesma chave e o mesmo número, e confere que as permissões recusadas não voltaram.

**Objetos e cenários por script.** As comidas, roupas e lugares são modelos 3D construídos em Python no Blender (`arte/objetos/render.py` e `arte/cenarios/render.py`), sem arquivo de modelo no repositório. Os comandos que refazem cada imagem estão em [arte/CONTRATO.md](arte/CONTRATO.md).

**Sons por script, com regra de quando calar.** Os efeitos são síntese pura (`arte/sons/gerar.py`): nenhum arquivo gravado. No app eles só confirmam o que a mão fez. O que se repete tem intervalo mínimo e muda um pouco de tom, o quique da bolinha segue a força da batida, e nada toca com o app atrás, na abertura ou pelo que a outra pessoa fez. Os testes mexem nas telas e conferem a lista do que tocaria.

**Música também por script, e a dança segue a música.** As cinco faixas são compostas em `arte/sons/musicas.py`, nota por nota, e emendam o fim no começo sem buraco. Elas se calam no silencioso e quando já há outra música tocando. No jogo de dança o relógio é o ponto em que a faixa está, e não o tempo da tela: se o som atrasa, as notas esperam por ele, e sem som o jogo anda sozinho.

**Cabe na tela que houver.** Celular fica em pé; tablet e dobrável giram à vontade. Dobrar, abrir ou dividir a tela não recria nada: um teste muda o tamanho no meio de cada jogo, de um desenho e de um recado, e o que estava na mão continua.

Ainda não há versão para iPhone: ela vem depois da Play Store. E o ninho é sempre de duas pessoas.

## Estrutura

```
app/                     o app, um pacote por assunto
  filhote/arte           boneco, poses e encenações
  filhote/casa           a tela principal
  filhote/brincar        cuidados e brincadeiras; a física e os gestos são funções puras
  filhote/ninho          os lugares e as peças que os dois juntam
  album                  as figurinhas do casal
  mandar                 a aba que junta os pacotes desenho, recados e foto
  widget, aviso          o que chega na tela inicial e na gaveta do outro
  pedidos, nosso, humor, datas, afazeres, mercado, loja
  tela                   tema, entrada, navegação e as peças que todas as telas usam
  ajustes                nome, cores, widgets, avisos, sons e a conta
  versao                 procura, baixa e instala a versão nova
  nuvem                  a conversa com o Firebase: sessão, leituras e chamadas
servidor/                o processo que atende a fila: em cada pasta, `index.ts` confere a entrada e o arquivo ao lado tem a regra
arte/                    scripts que geram tudo o que é imagem e som
scripts/                 publicar uma versão, no GitHub ou para a Play Store
docs/                    o site, com os termos, a privacidade e a página de apagar a conta
firestore.rules          quem lê e escreve o quê
```

## Testes

```bash
./gradlew :app:testDebugUnitTest      # regras, gestos, física e fotos das telas em app/build/fotos
cd servidor && npm run conferir       # tipos, regras do Firestore e servidor, no emulador
```

As fotos das telas saem do Robolectric, sem aparelho, nas duas cores e nos estados que importam (vazio, cheio, tela baixa, texto comprido). Elas são geradas para olhar, não comparadas com uma referência.

A fonte é a [Baloo 2](https://github.com/EkType/Baloo2), sob a licença OFL.
