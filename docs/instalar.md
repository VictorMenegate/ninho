# Usar de verdade

Para só usar o app, baixe o APK no [último release](https://github.com/VictorMenegate/ninho/releases/latest). Este guia é para quem quer o próprio Ninho: um projeto do Firebase, no plano gratuito e sem cartão, e uma máquina com Docker que fique ligada.

## 1. Projeto

1. Em [console.firebase.google.com](https://console.firebase.google.com), crie um projeto.
2. **Authentication**: ative o Google.
3. **Firestore Database**: crie em modo de produção, na região mais perto da máquina do servidor. É ele quem faz mais idas e voltas ao banco, e a região não dá para trocar depois.

## 2. Chave do app

A mesma chave assina o app nos dois celulares e identifica o login.

```bash
keytool -genkeypair -v -keystore ninho.jks -alias ninho -keyalg RSA -keysize 4096 -validity 20000
keytool -list -v -keystore ninho.jks -alias ninho | grep -E "SHA1|SHA256"
```

Crie `keystore.properties` na raiz (o Git já ignora os dois arquivos):

```
arquivo=/caminho/para/ninho.jks
apelido=ninho
senha=...
versoes=https://github.com/<dono>/<repositorio>/releases/latest/download
```

`versoes` é onde o app procura a versão nova. Sem essa linha ele funciona igual, só não se atualiza sozinho.

Guarde uma cópia da chave e da senha. Sem elas, atualizar o app exige desinstalar.

## 3. App Android

No console, adicione um app Android com o pacote `com.victormenegate.ninho` e as duas impressões digitais, SHA-1 e SHA-256. Baixe `google-services.json` para `app/`.

## 4. Servidor

Primeiro as regras e os índices do banco:

```bash
cd servidor && npm ci
npx firebase login
npx firebase deploy --only firestore --project <id-do-projeto>
```

Depois o servidor. No console, em Configurações do projeto, Contas de serviço, gere uma chave privada. Quem tem esse arquivo manda no banco inteiro: ele não entra no Git nem na imagem.

```bash
docker build -t ninho servidor
docker run -d --restart unless-stopped --name ninho -e CHAVE_DO_FIREBASE="$(base64 -w0 chave.json)" ninho
docker logs ninho            # "atendendo"
```

Ele só faz conexões de saída, então não há porta para abrir nem domínio para apontar. Rode um só.

## 5. Publicar e instalar

Com o repositório no GitHub, tudo commitado e enviado:

```bash
scripts/lancar.sh            # ou scripts/lancar.sh notas.md
```

Ele compila, assina e cria o release com o APK. Em cada celular, abra o release no navegador, baixe o APK e toque nele. O Android vai pedir para liberar a instalação por aquele aplicativo.

Sem release, `./gradlew :app:assembleRelease` deixa o APK em `app/build/outputs/apk/release/`.

Em cada celular, depois de conectar, em Ajustes:

1. Ponha os widgets.
2. Toque em Avisos até aparecer “Ligado”. O segundo toque é o da bateria: sem ele, alguns fabricantes atrasam o desenho.
3. Toque em “Atualizar sozinho” e deixe. Daí em diante, cada release chega sem ninguém fazer nada. Em Android 11 ou mais antigo, chega um aviso e é preciso confirmar.

Nas próximas versões, publique o servidor e as regras antes do app: a versão nova pode depender deles, e a antiga continua funcionando com eles.

## 6. Se for abrir para outras pessoas

O servidor aceita mais duas variáveis. `DONO` é o identificador da conta que recebe um aviso a cada denúncia. `LIMITE_DE_CASAIS` segura a entrada de gente nova: no plano gratuito, o banco para para todos depois de 50 mil leituras no dia.

```bash
cd servidor
CHAVE=chave.json node scripts/denuncias.mjs    # as denúncias que esperam; no arquivo está o que mais ele faz
```

Os termos, a privacidade e a página de apagar a conta ficam em `docs/`, e os endereços deles, em `ajustes/Conta.kt`. Troque os dois, e a configuração do Firebase em `docs/apagar/apagar.js`: do jeito que estão, apontam para o Ninho daqui.
