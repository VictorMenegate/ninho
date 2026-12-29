# Usar de verdade

O Ninho precisa de um projeto do Firebase seu. Para duas pessoas o uso fica dentro da faixa gratuita, mas as Cloud Functions exigem o plano Blaze, que pede um cartão. Ponha um alerta de orçamento baixo.

## 1. Projeto

1. Em [console.firebase.google.com](https://console.firebase.google.com), crie um projeto.
2. Mude para o plano Blaze.
3. **Authentication**: ative o Google.
4. **Firestore Database**: crie em `southamerica-east1`, modo de produção.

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

Se o APK vai ficar num lugar público, diga em `functions/.env` quais contas do Google podem usar o servidor (o Git também ignora esse arquivo). Sem ele, vale qualquer conta.

```
PESSOAS=um@gmail.com,outro@gmail.com
```

```bash
cd functions && npm ci && cd ..
functions/node_modules/.bin/firebase login
functions/node_modules/.bin/firebase deploy --project <id-do-projeto>
```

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
