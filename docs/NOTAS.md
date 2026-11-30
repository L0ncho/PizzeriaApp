# Notas del proyecto

Detalles de PizzeriaApp que no caben en el README: dependencias, decisiones, manejo de errores, reglas de negocio, la navegación y la carga de la semana 6, el estado de la semana 4, limitaciones y mejoras futuras.

## Dependencias agregadas en las semanas 5 y 6

Declaramos las dependencias en `gradle/libs.versions.toml` y las usamos como `libs.*` en cada `build.gradle.kts`. Es lo mismo que escribir `implementation "grupo:artefacto:versión"`, pero con las versiones en un solo archivo. La columna Módulo indica dónde están desde la semana 6, cuando la interfaz pasó a `:ui`.

| Artefacto | Versión | Módulo | Para qué la usamos |
|-----------|---------|--------|--------------------|
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.11.0 | `:ui` | Ciclo de vida. Ya existía; solo unificamos su versión con el resto de lifecycle. |
| `androidx.lifecycle:lifecycle-viewmodel-ktx` | 2.11.0 | `:ui`, `:app` | `ViewModel` y `viewModelScope`. |
| `androidx.lifecycle:lifecycle-livedata-ktx` | 2.11.0 | `:ui`, `:app` | `LiveData` y `MutableLiveData`. |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.11.0 | `:ui` | `viewModelFactory` e `initializer`, para crear el ViewModel con sus repositorios. |
| `androidx.compose.runtime:runtime-livedata` | BOM de Compose | `:ui`, `:app` | `observeAsState`, para observar los `LiveData` desde Compose. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 | `:ui` | Cargar los CSV en segundo plano con `Dispatchers.IO`. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | `:ui` (pruebas) | `StandardTestDispatcher`, `runTest`, `advanceTimeBy` y `Dispatchers.setMain`. |
| `androidx.arch.core:core-testing` | 2.2.0 | `:ui` (pruebas) | `InstantTaskExecutorRule`, para que los `LiveData` se actualicen al instante en las pruebas. |
| Plugin `org.jetbrains.kotlin.jvm` | Versión de Kotlin (2.2.10) | `:data`, `:util` | Compilar estos módulos como librerías Kotlin JVM, sin Android. |
| `androidx.compose.material:material-icons-core` (semana 6) | BOM de Compose | `:ui` | Íconos del menú, de los accesos directos y de la flecha atrás. |
| `androidx.activity:activity-compose` (semana 6, en `:ui`) | 1.8.0 | `:app`, `:ui` | En `:app`, `setContent` y `viewModels`; en `:ui`, `BackHandler`. |
| Plugin `com.android.library` (semana 6) | Versión de AGP (9.5.1) | `:ui` | Compilar `:ui` como librería Android. |

## Decisiones técnicas

- Separamos el proyecto en `:app`, `:data` y `:util`. `:data` y `:util` son librerías Kotlin JVM sin nada de Android. Así la lógica no depende de la pantalla, se puede reutilizar (por ejemplo, en el proyecto de consola) y sus pruebas corren rápido en el computador. Mantuvimos los nombres de paquete al mover los archivos.
- Usamos coroutines solo para la carga. Leer los CSV es entrada/salida y puede tardar, así que lo hacemos en `Dispatchers.IO` sin bloquear la pantalla. El dispatcher se recibe por parámetro para poder cambiarlo en las pruebas.
- Registrar un pedido trabaja con datos en memoria, así que lo hacemos en el hilo principal. Así tampoco puede haber dos registros al mismo tiempo sobre el mismo inventario.
- El ViewModel expone `LiveData` de solo lectura (con `MutableLiveData` privados) y Compose los observa con `observeAsState`. Cuando un valor cambia, la pantalla se vuelve a dibujar.
- El ViewModel sobrevive a la rotación, así que los clientes, pedidos e inventario del día no se pierden al girar la pantalla.
- Usamos `applicationContext.assets` para leer los CSV. El `LectorCsv` queda guardado dentro de los repositorios del ViewModel; si usáramos los assets de la Activity, quedaría retenida la Activity anterior después de una rotación.
- Usamos un tema propio, la paleta "albahaca y masa", sin color dinámico ni modo oscuro. Así la app y sus estados (disponible, no disponible, seleccionada) se ven igual en todos los equipos, sin depender del fondo de pantalla ni del modo del sistema.
- El formulario tiene dos pasos: primero validamos los datos del cliente y después se elige la pizza. Lo escrito, la pizza elegida y el paso actual se guardan con `rememberSaveable`, así que se conservan al girar la pantalla.

## Semana 6: carga, navegación y animaciones

### Carga en dos etapas

- La carga inicial pasa por las etapas de `EtapaCarga`: `CARGANDO_DATOS` (lectura de productos, inventario y repartidores), `GENERANDO_RESUMEN` (disponibilidad de cada pizza y resumen del día) y `LISTA`. El ViewModel la expone en `etapaCarga`, e `IndicadorCarga` muestra el mensaje de cada etapa con `mensajeDe`.
- Cada etapa queda visible al menos `duracionMinimaEtapaMillis` (1 segundo por defecto). Con CSV chicos la carga termina casi al instante, y sin ese mínimo el indicador aparecería y desaparecería como un parpadeo.
- La espera no se suma al trabajo, sino que corre en paralelo: el trabajo se lanza con `async` en el dispatcher de carga, se espera con `delay` en el scope del ViewModel y después se hace `await`. Si el trabajo tarda más que el mínimo, no se agrega espera.
- La duración es un parámetro del constructor para que las pruebas la controlen. `PedidosViewModelTest` usa `advanceTimeBy` y `runCurrent` para comprobar cada cambio de etapa sin esperar tiempo real.
- `cargando` sigue en el ViewModel: `registrarPedido` lo usa para ignorar pedidos mientras la carga no termina.
- Mientras la etapa no es `LISTA`, se muestra el indicador en vez de las pantallas y el menú queda deshabilitado.

### Navegación

- La pantalla actual es el enum `Pantalla` (`INICIO`, `NUEVO_PEDIDO`, `PEDIDOS`, `CLIENTES`, `PRODUCTOS`) y se guarda en el ViewModel (`pantallaActual` y `navegarA`). Así sobrevive a la rotación. No sobrevive a que Android cierre el proceso en segundo plano, porque no usa `SavedStateHandle`: en ese caso la app vuelve a Inicio.
- Fuera de Inicio, la barra muestra una flecha atrás que vuelve a Inicio. El botón Atrás del sistema hace lo mismo con `BackHandler`. En Inicio, Atrás cierra la app como siempre.
- No usamos Navigation Compose: con cinco pantallas fijas y sin argumentos, un enum en el ViewModel alcanza y es fácil de probar.

### Menú y accesos directos

- El menú ⋮ de la barra es un `DropdownMenu` con un `DropdownMenuItem` por sección, cada uno con su ícono (`leadingIcon`). Al elegir una opción, el menú se cierra y se navega.
- `opcionesMenu` (`OpcionesMenu.kt`) es la única fuente de títulos e íconos: la usan el menú, el título de la barra (`tituloDe`) y los accesos directos de Inicio (`accesosDirectos`, que excluye Inicio). Así no se repiten textos ni íconos.
- Los accesos directos se arman con filas de 2 tarjetas, no con una grilla perezosa, porque van dentro del `LazyColumn` de Inicio. El ícono de cada tarjeta es decorativo (sin descripción), porque el título ya está escrito al lado.

### Animaciones y estado de las pantallas

- `PantallaPrincipal` apila en un `Box` el indicador y las cinco pantallas, cada una en su propio `AnimatedVisibility` con `fadeIn` y `fadeOut` de 400 ms (`DURACION_FADE_MILLIS`). Al terminar la carga, el indicador se desvanece mientras aparece Inicio. Al navegar, la pantalla anterior se desvanece mientras aparece la nueva.
- Elegimos 400 ms porque es lo bastante largo para que se note la transición y lo bastante corto para no demorar al operador. Entrada y salida usan la misma duración para que las pantallas se crucen parejo.
- Cuando una pantalla deja de verse, sale de la composición y perdería su estado de `rememberSaveable` (por ejemplo, lo escrito en el formulario). Por eso cada pantalla va dentro de `rememberSaveableStateHolder().SaveableStateProvider(key = pantalla.name)`, que guarda ese estado y lo restaura al volver.
- Durante el fade-out del indicador la etapa ya es `LISTA` y `mensajeDe` retorna `null`. Por eso `IndicadorCarga` recuerda el último mensaje y lo sigue mostrando, para que el texto se desvanezca junto con la rueda.

### Módulo :ui

- Es una librería Android (`com.android.library`) con Compose. Tiene el paquete `cl.duoc.pmy2201.pizzeria.ui`: pantallas, `PedidosViewModel`, `EtapaCarga`, `Pantalla`, `opcionesMenu`, el tema y `strings.xml` con todos los textos de la interfaz. Sus pruebas están en `ui/src/test`.
- Su namespace es `cl.duoc.pmy2201.pizzeria.ui`, así que su clase de recursos es `cl.duoc.pmy2201.pizzeria.ui.R`. Como está en el mismo paquete que las pantallas, no hace falta importarla.
- `:app` quedó con `MainActivity`, el manifest, los CSV en `assets`, los íconos y los recursos XML que usa el manifest: `strings.xml` con `app_name`, `themes.xml` con el tema de la ventana, y `backup_rules.xml` y `data_extraction_rules.xml` con las reglas de respaldo.
- `:ui` declara sus dependencias con `implementation`, que no las expone a quien usa el módulo. `MainActivity` usa directamente tipos de esas librerías: `ViewModel` (por `viewModels`), `LiveData` y `observeAsState`, y `Modifier` en la firma de `PantallaPrincipal`. Por eso `:app` conserva activity-compose, compose-ui, lifecycle-viewmodel-ktx, lifecycle-livedata-ktx y runtime-livedata.

## Manejo de errores

Evitamos que un dato mal escrito o un CSV con problemas cierre la app. Para eso usamos tres formas:

- Validaciones que no lanzan excepciones. Las funciones de `util/.../util/Validaciones.kt` retornan `false` o `null` cuando el dato no sirve: `esNombreValido`, `esDireccionValida`, `esCorreoValido` y `esCantidadValida` retornan `false`, y `normalizarTelefono` retorna `null`. `RegistroPedidoService` junta todos los campos inválidos en un `Set<CampoPedido>` y la pantalla muestra el error bajo cada campo.
- Errores de carga que se acumulan. `LectorCsv` no lanza excepciones: si un archivo no existe o no se puede leer, retorna un `ResultadoLectura` con las filas que pudo leer y una lista de errores. Los repositorios CSV agregan a esa lista las filas inválidas, repetidas o sin receta, y siguen con el resto. El ViewModel junta los errores de productos, inventario y repartidores, y la pantalla los muestra en Avisos de carga.
- Resultados como sealed classes. Registrar un pedido no lanza excepciones; retorna un resultado que la pantalla revisa con `when`:
  - `ResultadoSolicitud` (`service/ResultadoSolicitud.kt`): `DatosInvalidos`, `Registrado`, `SinStock` y `SinCapacidad`.
  - `ResultadoRegistro` (`service/ResultadoRegistro.kt`): `Registrado`, `Rechazado` y `SinCapacidad`.
  - `ResultadoVerificacion` (`service/ResultadoVerificacion.kt`): `Disponible` e `Insuficiente`, con los ingredientes que faltan.

Las excepciones quedan solo para errores de programación, por ejemplo combinar pedidos de clientes distintos o descontar más stock del que hay. En esos casos usamos `require`.

## Reglas de negocio agregadas o ajustadas

Estas reglas no vienen de la pauta. Las agregamos para que el flujo de la pantalla tenga sentido.

- Igualdad de Cliente sin correo: dos clientes son el mismo si tienen el mismo nombre y el mismo correo. Si no tienen correo, se comparan por nombre y teléfono normalizado (`+56 9 3171 7552` y `931717552` son el mismo teléfono).
- Un cliente nuevo queda registrado aunque su pedido no se registre por falta de stock o de capacidad, y el mensaje lo dice.
- Mostramos "Cliente frecuente" cuando el cliente ya tenía al menos un pedido registrado en el día.
- Cada pedido guarda su propia dirección de entrega, y el cliente conserva la de su registro. Dos pedidos solo se pueden combinar (`+`) si tienen la misma dirección de entrega, sin distinguir mayúsculas ni espacios en los extremos.
- Una pizza está disponible si el inventario alcanza para preparar al menos 1 unidad. Lo recalculamos después de cada registro.
- Un pedido puede tener varias pizzas. Cada pizza lleva de 1 a 100 unidades, y el total del pedido también debe estar entre 1 y 100.

## Requisitos de la semana 4

Esta sección describe el estado del tag `semana-4`. Desde la semana 5 la pantalla y la estructura del proyecto cambiaron.

| Paso | Qué se hizo | Dónde verlo |
|------|-------------|-------------|
| Instalación de Android Studio (SDK, emulador y controladores) | Android Studio 2026.2.2 | Capturas de la entrega |
| Configuración inicial y SDK API 31 o superior | API 37 instalada | Capturas de la entrega |
| Proyecto Empty Activity, Kotlin, nombre PizzeriaApp, SDK mínimo | Proyecto creado desde la plantilla, `minSdk = 23` | `app/build.gradle.kts` |
| AVD Pixel 4 con imagen API 31 o superior | Imagen API 37 | Capturas de la entrega |
| Integración de la lógica en paquetes (Producto, Pedido, Usuario y el resto) | Capas del proyecto de consola copiadas y adaptadas | `model`, `data`, `service`, `util` |
| Greeting con "Bienvenidos a la mejor pizzería de la ciudad" | Greeting muestra el texto desde recursos | `MainActivity.kt` (Greeting) y `res/values/strings.xml` (`mensaje_bienvenida`) |
| Ejecución en el emulador con interfaz básica y funcionalidades importadas | Pantalla con bienvenida y carta leída desde los CSV | `MainActivity.kt` y `ui/CartaDisponible.kt` |

## Adaptaciones para Android

- SDK mínimo API 23: la versión de Android Studio que usamos no ofrece API 21 en la plantilla Empty Activity (la lista empieza en API 23). Las instrucciones permiten "API 21 o superior", así que elegimos la mínima disponible.
- Core library desugaring: lo activamos porque `java.time.LocalDate` (fechas de la promoción) solo existe desde API 26.
- CSV en assets: `LectorCsv` recibe por parámetro cómo abrir cada archivo. La app lee desde assets y las pruebas desde el classpath. Los recursos de prueba se configuran en `data/build.gradle.kts`, apuntando a `app/src/main/assets`.
- FormatoMoneda: usamos `Locale.forLanguageTag("es-CL")` en lugar de `Locale.of`, que solo existe desde API 36.
- Dependencias agregadas: `kotlin-reflect` (anotación `@Promocionable` y análisis de clases) y `kotlin-test-junit` (pruebas).
- Textos de la pantalla: están en `res/values/strings.xml` del módulo `:ui` (desde la semana 6).

## Limitaciones

- Los datos están solo en memoria.
- La promoción depende de la fecha del equipo.
- Las recetas se asocian a cada pizza por nombre exacto.
- Un cliente que una vez da correo y otra no queda registrado dos veces.
- Dos personas con el mismo nombre y teléfono, sin correo, cuentan como el mismo cliente.
- Los teléfonos internacionales solo aceptan códigos de país de 2 dígitos.
- El cliente conserva la dirección de su primer registro.

## Mejoras futuras

- Guardar los datos.
- Pruebas de interfaz con Compose. Corren en el emulador, a diferencia de las pruebas unitarias actuales.
- Más contenido en Inicio, por ejemplo los pedidos en curso agrupados por estado.
- Buscar clientes por teléfono con autocompletado.
- Direcciones guardadas por cliente, con opción de agregar una nueva.
- Pantallas para inventario (stock y reabastecimiento), estados de los pedidos y repartidores.
- Estado Cancelado.
- Login y roles.
- GPS de repartidores.
- Bebidas e ingredientes adicionales.
- Tamaños de pizza.
- Modo oscuro.
