# PizzeriaApp

App Android de uso interno para gestionar los pedidos de una pizzería, hecha en Kotlin con Jetpack Compose y Material 3. Partió del proyecto de consola [GestionPedidosPizzeria](https://github.com/L0ncho/GestionPedidosPizzeria) de las semanas 1 a 3.

## Qué trae la semana 8

- Cada sección es una Activity propia: Inicio (`MainActivity`), Nuevo pedido, Pedidos, Clientes, Repartidores y Productos. Se abren entre sí con intents explícitos, todos en `Navegacion.kt`.
- `EntregaService`: servicio en primer plano que simula el reparto. Cuando un pedido sale a reparto, avisa "en camino", lo entrega a los 30 segundos y avisa "entregado" con notificaciones, aunque el operador esté en otra app.
- `PedidosProvider`: Content Provider de solo lectura que comparte los pedidos del día con otras apps. Lo protege un permiso de nivel `signature`.
- `ReceptorConexion`: Broadcast Receiver que avisa con un mensaje cuando se apaga o se prende el Wi-Fi.
- Inicio con el logo, el lema de La Nonna y botones a cada sección.
- Pedidos muestra el estado de cada pedido y permite avanzarlo, cancelarlo y compartirlo con otra app.
- Nueva sección Repartidores, con su disponibilidad y el pedido que lleva cada uno.
- El formulario valida cada campo en tiempo real.
- Un enlace `pizzeria://pedido/{id}` abre la app en Pedidos con ese pedido destacado.

## Estructura

- `:app`: arranca la app. Usa `:ui`, `:data` y `:util`.
  - `PizzeriaApplication`: crea el contenedor, inicia la carga de datos en segundo plano, crea el canal de notificaciones y registra el monitor de conexión.
  - `ContenedorDependencias`: crea una sola vez los repositorios y servicios y los comparte.
  - Una Activity por sección: `MainActivity` (Inicio), `NuevoPedidoActivity`, `PedidosActivity`, `ClientesActivity`, `RepartidoresActivity` y `ProductosActivity`.
  - `Navegacion.kt` (intents explícitos entre secciones), `Compartir.kt` (intent implícito para compartir) y `FabricasViewModel.kt` (crea los ViewModels).
  - `EntregaService` (reparto simulado y notificaciones).
  - `PedidosProvider` y `ContratoPedidos` (consulta de pedidos desde otras apps).
  - `ReceptorConexion`, `MonitorConexion` y `TipoConexion` (avisos de red).
  - El manifest, los CSV en `assets`, los íconos y algunos recursos XML.
- `:ui`: la interfaz. Usa `:data` y `:util`.
  - `view` (View): las pantallas, `MarcoPantalla` (barra superior, menú y flecha comunes), el formulario, el indicador de carga y `Rutas.kt`, que conecta cada pantalla con su ViewModel.
  - `viewmodel` (ViewModel): `MainViewModel`, `RegistroViewModel`, `ConsultaViewModel` y `PedidosViewModel`, y los estados de carga y de pantalla.
  - `theme`: colores, tema y tipografía.
- `:data`: los datos y las reglas del negocio. Usa `:util`.
  - `model` (Model): las entidades, como cliente, producto, pedido, repartidor y cálculo de totales.
  - `data` (Model): los repositorios, cada uno con su interfaz; leen los CSV o guardan en memoria.
  - `service` (Model): las reglas de negocio, como validar, revisar el stock, registrar pedidos, cambiar su estado y asignar repartidor.
- `:util`: validaciones, formato de moneda, teléfono y distancia, lectura del enlace de pedido y reflection. No usa ningún otro módulo.

## Requisitos y cómo ejecutar

- Android Studio 2026.2.2 con el SDK de API 37.
- Dos AVD probados: Pixel 4 (API 37) y Small Phone (API 30).
- `compileSdk` y `targetSdk` 37, `minSdk` 23.

Abrir la carpeta `PizzeriaApp`, esperar la sincronización de Gradle, elegir un emulador y presionar Run.

## Cómo correr las pruebas

- **Unitarias, sin emulador:** clic derecho en la carpeta `src/test/java` de cada módulo y Run. Son 224:
  - 139 en `:data`;
  - 49 en `:ui` (8 de ellas de integración entre ViewModels);
  - 32 en `:util`;
  - 4 en `:app`.
- **Instrumentadas, en el emulador:** clic derecho en `ui/src/androidTest/java` o en `app/src/androidTest/java` y Run. Son 56:
  - 30 en `:ui`: pantallas sueltas con datos fijos;
  - 26 en `:app`: navegación entre Activities, flujo de punta a punta, compartir, enlace, Service, Provider y Receiver.
- En total son 280 pruebas.
- Las instrumentadas necesitan el emulador abierto y visible en la pantalla, no minimizado.
- Al terminar las instrumentadas, Gradle desinstala la app del emulador. Para volver a usarla hay que ejecutarla de nuevo con Run.

## Cómo probar la app en el emulador

Con la app recién instalada, en orden:

1. Al abrir la app, en el Pixel 4 (API 37) aparece el diálogo del permiso de notificaciones: tocar Permitir. Se ve "Cargando datos..." y luego "Generando resumen...", con el menú ⋮ deshabilitado. Después aparece Inicio con el logo, el lema, el resumen en 0 y los botones de cada sección.
2. **Navegación entre Activities:**
   - Tocar cada botón de Inicio: se abre la Activity de esa sección.
   - En cualquier sección, la flecha de la barra y el botón Atrás del teléfono vuelven a Inicio.
   - Tocar ⋮: aparecen todas las secciones con su ícono, y se puede saltar de una a otra.
   - En Inicio, Atrás cierra la app.
3. **Validación en tiempo real:** en Nuevo pedido, escribir `A` en Nombre y pasar a Teléfono: aparece "Solo letras, mínimo 2". Al completar `Ana Pérez`, el error desaparece sin tocar Continuar. Lo mismo con el teléfono `123` ("Teléfono inválido (ej.: +56 9 1234 5678)"). El correo vacío es válido.
4. **Registrar pedidos:** escribir `Ana Pérez`, `+56 9 3171 7552` y `Av. Siempre Viva 123`, continuar, tocar + una vez en Pepperoni y registrar: aparece "Pedido #1 registrado para Ana Pérez. Total: $11.990". Ese total vale fuera de la promoción del 03-11 al 17-11-2026. Registrar de la misma forma tres pedidos más, con otros nombres, para tener los pedidos #1 a #4. Lo escrito en el formulario se conserva al ir a otra sección y volver, y al girar el teléfono.
5. **Avanzar y "Esperando repartidor":** en Pedidos, tocar "Pasar a preparación" en los pedidos #1, #2 y #3. Tocar "Enviar a reparto" en #1 y en #2: cada uno pasa a En camino con su repartidor (el disponible más cercano). Como solo hay dos repartidores disponibles, el botón del #3 queda deshabilitado con "Esperando repartidor".
6. **Notificaciones del reparto:** al enviar el #1 aparece la notificación "Pedido #1 de Ana Pérez: en camino". Minimizar la app: a los 30 segundos llega "Pedido #1 de Ana Pérez: entregado". Al volver, el #3 ya puede salir a reparto, porque el repartidor del #1 quedó disponible.
7. **Tocar la notificación:** se abre Pedidos con ese pedido destacado con un borde.
8. **Cancelar:**
   - En el #4 (Recepcionado), tocar "Cancelar pedido": el diálogo avisa que los ingredientes vuelven al inventario. Al confirmar queda "Cancelado en recepción".
   - En un pedido En preparación, el diálogo avisa que los ingredientes ya se usaron. Al confirmar queda "Cancelado en preparación".
   - Un pedido En camino muestra "Ya salió a reparto" deshabilitado: ya no se puede cancelar.
9. **Compartir:** tocar Compartir en un pedido: se abre el selector del sistema con las apps que aceptan texto. El texto lleva el número del pedido, el cliente, las pizzas, la dirección de entrega, el estado, el repartidor (si tiene) y el total, sin el teléfono ni el correo del cliente.
10. **Repartidores:** se ven R1 Matías Rojas, R2 Camila Fuentes y R3 Diego Soto con su teléfono y distancia. Los disponibles dicen "Disponible", el que lleva un pedido dice "En reparto" y el número del pedido, y Camila Fuentes, que parte ocupada, dice "No disponible".
11. **Wi-Fi:** con la app abierta, apagar el Wi-Fi desde los ajustes rápidos: aparece "Wi-Fi desconectado: usando datos móviles" (o "Sin conexión a internet" si tampoco hay datos móviles). Al prenderlo aparece "Conectado a Wi-Fi" con la cantidad de pedidos del día.
12. **Enlace:** con la app abierta, ejecutar en una terminal:

    ```
    adb shell am start -W -a android.intent.action.VIEW -d "pizzeria://pedido/1" cl.duoc.pmy2201.pizzeria
    ```

    Se abre Pedidos con el #1 destacado. Con un número que no existe, aparece "Pedido no encontrado".
13. **Provider:** ejecutar en una terminal:

    ```
    adb shell content query --uri content://cl.duoc.pmy2201.pizzeria.provider/pedidos
    ```

    La respuesta es `Permission Denial`: el permiso de lectura es `signature`, y la terminal no está firmada con la misma llave que la app. Así se comprueba que el provider está protegido.

Los datos están en memoria: al cerrar la app todo vuelve a 0.

## Pruebas en el emulador y ajustes realizados

| Qué probamos | Qué pasó | Ajuste |
|--------------|----------|--------|
| Inicio en el Small Phone en horizontal | Se mostraba en una sola columna y había que desplazar mucho | Inicio usa dos columnas también cuando el ancho supera al alto |
| Pruebas instrumentadas en pantalla chica | Las pruebas no alcanzaban los botones que quedaban fuera de la vista | Las pruebas se desplazan hasta cada botón antes de tocarlo |
| Apagar y prender el Wi-Fi en API 37 | No llegaba `CONNECTIVITY_ACTION` y no aparecía el aviso | El receptor escucha también las acciones de Wi-Fi y lee el estado desde el intent |
| Notificaciones de reparto | No flotaban sobre la pantalla | El canal de notificaciones tiene importancia alta |

| Dispositivo | Android | Orientación | Resultado |
|-------------|---------|-------------|-----------|
| Pixel 4 | 17 (API 37) | Vertical | Funciona |
| Pixel 4 | 17 (API 37) | Horizontal | Funciona |
| Small Phone 4,65" | 11 (API 30) | Vertical | Funciona |
| Small Phone 4,65" | 11 (API 30) | Horizontal | Funciona (Inicio en dos columnas) |

## Requisitos de la semana 8

| Criterio | Dónde está | Cómo verlo |
|----------|------------|------------|
| Activities e intents explícitos | Una Activity por sección en `app/.../pizzeria` (por ejemplo `PedidosActivity.kt`); intents en `app/.../Navegacion.kt` | Navegar con los botones, el menú y la flecha (paso 2); correr `NavegacionTest` |
| Service | `app/.../EntregaService.kt`; canal de notificaciones en `PizzeriaApplication.kt` | Enviar un pedido a reparto y minimizar (paso 6); correr `EntregaServiceTest` |
| Content Provider con permisos | `app/.../PedidosProvider.kt` y `ContratoPedidos.kt`; permiso `LEER_PEDIDOS` en `AndroidManifest.xml` | Consulta con adb (paso 13); correr `PedidosProviderTest` |
| Broadcast Receiver con IntentFilter | `app/.../ReceptorConexion.kt`; el `IntentFilter` se arma en `MonitorConexion.kt` | Apagar y prender el Wi-Fi (paso 11); correr `ReceptorConexionTest` |
| Pantalla principal | `ui/.../ui/view/PantallaInicio.kt`, dentro de `MarcoPantalla.kt` | Abrir la app (paso 1), en vertical y en horizontal |
| Formulario | `ui/.../ui/view/FormularioPedido.kt` | Validación en tiempo real y registro (pasos 3 y 4); correr `FormularioPedidoTest` |
| Listado | `ui/.../ui/view/PantallaPedidos.kt` y `PantallaRepartidores.kt` | Pedidos y Repartidores (pasos 5 a 10); correr `PantallaPedidosTest` y `PantallaRepartidoresTest` |
| Intent implícito | `app/.../Compartir.kt` | Tocar Compartir (paso 9); correr `CompartirTest` |
| Intent filter | Filtro de `PedidosActivity` en `AndroidManifest.xml`; el enlace se lee con `util/.../EnlacePedido.kt` | Enlace con adb (paso 12) o tocar una notificación (paso 7); correr `EnlacePedidoTest` de `:app` y de `:util` |
| Pruebas e integración | `app/src/androidTest` (por ejemplo `FlujoEntreActivitiesTest.kt`), `ui/src/androidTest` y las unitarias de cada módulo | Correr las pruebas como se indica en "Cómo correr las pruebas" |
| Documentación y entrega | `README.md`, `docs/NOTAS.md` y `docs/HISTORIAL.md`; tag `semana-8` del repositorio y ZIP con el documento de evidencias | Repositorio y ZIP |

Limitaciones, mejoras futuras y detalles técnicos en `docs/NOTAS.md`.
El historial de las semanas anteriores está en `docs/HISTORIAL.md`.
