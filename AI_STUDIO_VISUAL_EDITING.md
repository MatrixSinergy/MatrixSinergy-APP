# Edicion visual con AI Studio

MatrixSinergy-APP es una aplicacion Android nativa hecha con Kotlin y Jetpack Compose. No es una aplicacion web: no reemplaces el proyecto por React, HTML, una WebView ni un proyecto nuevo generado por AI Studio.

## Alcance permitido

Para cambios de apariencia, limita las modificaciones a estos archivos:

- `app/src/main/java/com/matrixsinergy/app/ui/ChatScreen.kt`
- `app/src/main/java/com/matrixsinergy/app/ui/LiveShellCard.kt`
- `app/src/main/java/com/matrixsinergy/app/ui/MarkdownText.kt`
- `app/src/main/java/com/matrixsinergy/app/ui/MultiAgentSheet.kt`
- `app/src/main/java/com/matrixsinergy/app/ui/theme/Theme.kt`
- Recursos visuales en `app/src/main/res/drawable/`

Prioriza los componentes Compose existentes y los colores/tipografia definidos en `Theme.kt`. Conserva los parametros, callbacks, estado y flujos actuales; la interfaz debe seguir conectada a `ChatViewModel` como antes.

## Archivos fuera de alcance

No edites `app/src/main/cpp/`, `NativeEngine.kt`, ningun archivo Gradle ni `.github/workflows/build-apk.yml`. Tampoco cambies `ci/build-apk.yml`, `MainActivity.kt`, `ChatViewModel.kt`, `engine/`, `service/`, `storage/`, `tools/`, el manifiesto ni scripts de compilacion para un cambio visual.

No elimines pantallas, acciones, permisos, integraciones, estados ni dependencias. No agregues dependencias ni cambies contratos para lograr un efecto visual.

## Instruccion para AI Studio

Pega este alcance junto con la solicitud visual:

> Modifica unicamente los archivos permitidos en `AI_STUDIO_VISUAL_EDITING.md`. Este repositorio es Android nativo con Kotlin y Jetpack Compose: no generes ni migres a una aplicacion web. Mantén las firmas de los composables, callbacks, estado, ViewModel e integraciones existentes. No edites los archivos protegidos ni la configuracion de compilacion. Antes de terminar, enumera los archivos modificados y confirma que todos estan dentro del alcance permitido.

## Antes de integrar los cambios

1. Trabaja en una rama separada y revisa el diff antes de integrarlo.
2. Confirma que los archivos modificados estan dentro del alcance permitido y que `git diff --check` no informa errores.
3. Compila con el flujo Android existente del repositorio. Si el cambio requiere modificar archivos protegidos, no lo integres como un cambio visual: solicita una revision separada.
