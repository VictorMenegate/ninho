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
```

Guarde uma cópia da chave e da senha. Sem elas, atualizar o app exige desinstalar.

## 3. App Android

No console, adicione um app Android com o pacote `com.victormenegate.ninho` e as duas impressões digitais, SHA-1 e SHA-256. Baixe `google-services.json` para `app/`.

## 4. Servidor

```bash
cd functions && npm ci && cd ..
functions/node_modules/.bin/firebase login
functions/node_modules/.bin/firebase deploy --project <id-do-projeto>
```

## 5. Instalar

```bash
./gradlew :app:assembleRelease
adb install app/build/outputs/apk/release/app-release.apk
```

Ou mande o APK para os celulares e abra. O Android vai pedir para liberar a instalação por aquele aplicativo.

Em cada celular, depois de conectar: em Ajustes, ponha os widgets e toque em Avisos até aparecer “Ligado”. O segundo toque é o da bateria: sem ele, alguns fabricantes atrasam o desenho.
