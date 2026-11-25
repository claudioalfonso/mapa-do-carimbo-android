# Mapa do Carimbó — aplicativo Android

Este projeto encapsula o Mapa do Carimbó em um aplicativo Android e acrescenta alertas nativos de proximidade. A interface e as fichas continuam sendo publicadas no Joomla em `https://mestredamasceno.com.br/mapa/`.

## O que o app faz

- abre o Mapa do Carimbó como aplicativo Android;
- lê os Lugares e Celebrações publicados no mapa;
- registra até 100 geofences com raio de 1 km;
- avisa ao entrar na área, inclusive com o aplicativo minimizado ou fechado;
- usa a coordenada pública do mapa, preservando fichas de localização aproximada;
- exige consentimento explícito para localização precisa, localização em segundo plano e notificações.

## Compilação

1. Abra esta pasta no Android Studio (JDK 17 e Android SDK 35).
2. Aguarde a sincronização do Gradle.
3. Conecte um Android físico e use **Run**, ou escolha **Build > Build APK(s)**.
4. Para distribuição pública, gere uma chave própria em **Build > Generate Signed Bundle / APK**. A assinatura não deve ser compartilhada.

### Compilar pelo GitHub Actions

O workflow em `.github/workflows/build-apk.yml` compila o APK automaticamente ao enviar alterações, abrir ou atualizar um pull request, ou iniciar manualmente uma execução.

1. Envie o conteúdo desta pasta para um repositório GitHub.
2. Abra a aba **Actions** e selecione **Compilar APK Android**.
3. Depois que a execução terminar com sucesso, baixe `mapa-do-carimbo-apk-debug` na seção **Artifacts** da execução.

O arquivo gerado é `app-debug.apk`, um APK de depuração. Para publicar na Play Store ou distribuir uma versão de produção, será necessário configurar assinatura com uma chave privada.

## Limites conhecidos

- Os alertas dependem de Google Play Services e das permissões do Android.
- Em Android 11 ou superior, a pessoa precisa selecionar manualmente “Permitir o tempo todo” nas configurações do aplicativo.
- A lista de geofences é atualizada quando o app abre o mapa; o Android aceita até 100 áreas simultâneas por aplicativo.
- O site precisa continuar em HTTPS.
