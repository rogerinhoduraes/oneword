# OneWord para Android

App nativo (Kotlin + Jetpack Compose), mesmo leitor RSVP do iOS.

## Compilar e testar

```sh
cd android
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Precisa do JDK 17+ e do Android SDK com a plataforma 37.1 (`sdkmanager "platforms;android-37.1"`).
O build de debug usa os IDs de teste do AdMob e o pacote `com.oneword.rsvp.debug`.

## Versão de loja

`bundleRelease` só roda com o arquivo `android/keystore.properties` (fora do Git) contendo:

```properties
ONEWORD_STORE_FILE=/caminho/para/oneword-upload.jks
ONEWORD_STORE_PASSWORD=...
ONEWORD_KEY_ALIAS=...
ONEWORD_KEY_PASSWORD=...
ONEWORD_ADMOB_APP_ID=ca-app-pub-...~...
ONEWORD_ADMOB_BANNER_ID=ca-app-pub-.../...
```

Sem ele, o build de loja falha de propósito, para não publicar com anúncios de teste nem sem assinatura.

No Play Console, crie o produto único `com.oneword.removeads` (remover anúncios).
