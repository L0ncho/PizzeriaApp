# Notas del proyecto

Detalles técnicos de PizzeriaApp tal como está hoy, que no caben en el README: dependencias, arquitectura MVVM (capas, flujo de datos, decisiones, SOLID, KISS y DRY, y pruebas), decisiones técnicas, carga, navegación y animaciones, manejo de errores, reglas de negocio, adaptaciones para Android, limitaciones y mejoras futuras. Lo que se hizo en cada semana está en `docs/HISTORIAL.md`.

## Dependencias

Declaramos las dependencias en `gradle/libs.versions.toml` y las usamos como `libs.*` en cada `build.gradle.kts`. Es lo mismo que escribir `implementation "grupo:artefacto:versión"`, pero con las versiones en un solo archivo. La columna Módulo indica dónde están hoy.

| Artefacto | Versión | Módulo | Para qué la usamos |
|-----------|---------|--------|--------------------|
| `androidx.compose:compose-bom` | 2026.02.01 | `:app`, `:ui` (también en las pruebas de interfaz) | Fija las versiones de todas las librerías de Compose que dicen "BOM de Compose". |
| `androidx.compose.ui:ui` | BOM de Compose | `:app`, `:ui` | Base de Compose: `Modifier`, diseño y dibujo. En `:app`, para el contenido `@Composable` de `setContent`. |
| `androidx.compose.ui:ui-graphics` | BOM de Compose | `:ui` | `Color` y lo relacionado con el dibujo. |
| `androidx.compose.ui:ui-tooling-preview` | BOM de Compose | `:ui` | La anotación `@Preview` de las vistas previas. |
| `androidx.compose.ui:ui-tooling` | BOM de Compose | `:ui` (solo debug) | Mostrar las vistas previas en Android Studio. |
| `androidx.compose.material3:material3` | BOM de Compose | `:ui` | Componentes de Material 3: `Scaffold`, `TopAppBar`, `Card`, `Button`, `OutlinedTextField` y el resto. |
| `com.android.tools:desugar_jdk_libs` | 2.1.5 | `:app`, `:ui` | Core library desugaring, para usar `java.time.LocalDate` con `minSdk` 23 (ver Adaptaciones para Android). |
| `org.jetbrains.kotlin:kotlin-reflect` | Versión de Kotlin (2.2.10) | `:data`, `:util` | La anotación `@Promocionable` y `AnalizadorClases`. |
| `junit:junit` | 4.13.2 | `:app`, `:ui`, `:data`, `:util` (pruebas) | JUnit 4, base de las pruebas unitarias. |
| `org.jetbrains.kotlin:kotlin-test-junit` | Versión de Kotlin (2.2.10) | `:ui`, `:data`, `:util` (pruebas) | `kotlin.test` sobre JUnit 4. |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.11.0 | `:ui` | Ciclo de vida. Ya existía; solo unificamos su versión con el resto de lifecycle. |
| `androidx.lifecycle:lifecycle-viewmodel-ktx` | 2.11.0 | `:ui`, `:app` | En `:ui`, `ViewModel` y `viewModelScope`; en `:app`, `viewModelFactory` e `initializer`, para crear los ViewModels con sus dependencias. |
| `androidx.lifecycle:lifecycle-livedata-ktx` | 2.11.0 | `:ui` | `LiveData`, `MutableLiveData` y `asLiveData`, para convertir los flujos de los repositorios. |
| `androidx.compose.runtime:runtime-livedata` | BOM de Compose | `:ui` | `observeAsState`, para observar los `LiveData` desde `AppPizzeria`. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.11.0 | `:data` (con `api`) | `StateFlow` y `MutableStateFlow` en los repositorios. Va con `api` porque las interfaces de los repositorios exponen `StateFlow`: así `:ui` y `:app` ven ese tipo sin declararlo. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 | `:ui` | El dispatcher principal de Android, que usa `viewModelScope`. La carga corre en `Dispatchers.IO`. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | `:ui` (pruebas) | `StandardTestDispatcher`, `runTest`, `advanceTimeBy` y `Dispatchers.setMain`. |
| `androidx.arch.core:core-testing` | 2.2.0 | `:ui` (pruebas) | `InstantTaskExecutorRule`, para que los `LiveData` se actualicen al instante en las pruebas. |
| Plugin `org.jetbrains.kotlin.jvm` | Versión de Kotlin (2.2.10) | `:data`, `:util` | Compilar estos módulos como librerías Kotlin JVM, sin Android. |
| `androidx.compose.material:material-icons-core` | BOM de Compose | `:ui` | Íconos del menú, de los accesos directos y de la flecha atrás. |
| `androidx.activity:activity-compose` | 1.8.0 | `:app`, `:ui` | En `:app`, `ComponentActivity`, `setContent` y `viewModels`; en `:ui`, `BackHandler`. |
| Plugin `com.android.library` | Versión de AGP (9.5.1) | `:ui` | Compilar `:ui` como librería Android. |
| Plugin `com.android.application` | Versión de AGP (9.5.1) | `:app` | Compilar `:app` como aplicación Android. |
| Plugin `org.jetbrains.kotlin.plugin.compose` | Versión de Kotlin (2.2.10) | `:app`, `:ui` | Compilador de Compose para las funciones `@Composable`. |
| `androidx.compose.ui:ui-test-junit4` | BOM de Compose | `:ui` (pruebas de interfaz) | `createComposeRule`, buscar nodos, hacer clic, escribir y desplazar en las pruebas de `ui/src/androidTest`. |
| `androidx.compose.ui:ui-test-manifest` | BOM de Compose | `:ui` (solo debug) | Declara la Activity vacía donde `createComposeRule` dibuja cada prueba. |
| `androidx.test.espresso:espresso-core` | 3.7.0 | `:app`, `:ui` (pruebas de interfaz) | Base de las pruebas en el emulador. La subimos porque las versiones anteriores fallaban en Android 15 o superior al buscar `InputManager.getInstance`. |
| `androidx.test.ext:junit` | 1.3.0 | `:app`, `:ui` (pruebas de interfaz) | Correr pruebas JUnit 4 en el emulador. La subimos junto con espresso-core por el mismo problema. |

## Arquitectura MVVM

### Capas

| Capa | Clases | Responsabilidad |
|------|--------|-----------------|
| Model | Entidades de `data/.../model` (`Cliente`, `Producto` y sus subclases, `Pedido`, `ItemPedido`, `Repartidor`, `ResumenDia`, `CalculoTotales`); repositorios de `data/.../data` (interfaces `ProductoRepository`, `InventarioRepository`, `RepartidorRepository`, `ClienteRepository`, `PedidoRepository` y sus implementaciones CSV o en memoria); servicios de `data/.../service` (`ClienteService`, `InventarioService`, `PedidoService`, `AsignacionRepartidorService`, `RegistroPedidoService`) | Guardar y entregar los datos (repositorios) y aplicar las reglas de negocio (servicios). No sabe nada de Android ni de la pantalla. |
| ViewModel | `MainViewModel`, `RegistroViewModel`, `ConsultaViewModel`, y los enums `EtapaCarga` y `Pantalla` (`ui/.../ui/viewmodel`) | Estado y eventos de presentación. Exponen `LiveData` y delegan las reglas a los servicios. No tienen referencias a la interfaz. |
| View | Pantallas de `ui/.../ui/view` (`PantallaPrincipal`, `PantallaInicio`, `PantallaNuevoPedido` con `FormularioPedido`, `PantallaPedidos`, `PantallaClientes`, `PantallaProductos`, `IndicadorCarga` y otros) y `AppPizzeria` | Mostrar el estado que reciben y avisar los eventos. `AppPizzeria` conecta cada pantalla con su ViewModel. |
| Inyección | `PizzeriaApplication`, `ContenedorDependencias`, `MainActivity` (`:app`) | `PizzeriaApplication` crea el contenedor; `ContenedorDependencias` crea una sola instancia de cada repositorio y servicio; `MainActivity` crea los tres ViewModels con esas instancias. |

### Flujo de datos

1. Los repositorios guardan los datos en un `MutableStateFlow` privado y los exponen como `StateFlow` de solo lectura.
2. Los ViewModels los convierten con `asLiveData`. Cuando necesitan combinar dos fuentes, por ejemplo productos e inventario, usan `combine`.
3. `AppPizzeria` los observa con `observeAsState` y pasa los valores a cada pantalla.

Los tres ViewModels reciben los mismos repositorios. Cuando `RegistroViewModel` registra un pedido, `RegistroPedidoService` agrega el cliente y el pedido y descuenta el inventario en esos repositorios. Sus `StateFlow` emiten el valor nuevo, y por eso se actualizan solos:
- el resumen de Inicio, en `MainViewModel`;
- Pedidos, Clientes y la disponibilidad de Productos, en `ConsultaViewModel`.

Ningún ViewModel avisa a otro.

### Decisiones

- **`StateFlow` en los repositorios y `LiveData` en los ViewModels.**
  - `:data` es una librería Kotlin JVM y no puede usar `LiveData`, que es de Android. `StateFlow` es de coroutines y sí funciona ahí.
  - Los ViewModels convierten a `LiveData`, que la interfaz ya observaba desde la semana 5. Así la vista no tuvo que cambiar su forma de observar.
- **Contenedor en la Application.** `ContenedorDependencias` lo crea `PizzeriaApplication`, que vive mientras vive el proceso y sobrevive a la rotación. Si lo creara la Activity, cada rotación armaría repositorios nuevos y los ViewModels quedarían con datos distintos.
- **Carga explícita con `cargar()`.**
  - Los repositorios CSV están vacíos hasta que alguien llama a `cargar()`, y solo `MainViewModel` lo hace. Así se decide cuándo leer y en qué hilo.
  - Llamarla de nuevo no vuelve a leer los archivos.
  - Es `@Synchronized` porque corre en un hilo de fondo y así el archivo nunca se lee dos veces.
- **Los repositorios solo guardan; los servicios validan y calculan.**
  - El inventario se cambia solo con `actualizar(nuevasCantidades)`.
  - `InventarioService` valida y calcula los cambios: `descontar` revisa todo antes de guardar, y `reabastecer` calcula el nuevo stock con `Math.addExact` y después llama a `actualizar`.
  - Así la regla está en un solo lugar y el repositorio no necesita saber qué es un stock válido.
- **`ConsultaViewModel` cubre tres pantallas.** Productos, Pedidos y Clientes solo muestran datos, sin acciones ni cálculos propios. Un ViewModel por pantalla repetiría la misma conversión de repositorios a `LiveData` tres veces.
- **`RegistroViewModel` no bloquea el registro durante la carga.** Mientras la carga no termina, la interfaz muestra el indicador en vez de las pantallas, así que el formulario no es accesible. Un bloqueo en el ViewModel sería código sin uso.
- **`AppPizzeria` conecta cada pantalla con su ViewModel.** Las pantallas reciben datos y funciones, no ViewModels. Así se pueden mostrar en vistas previas y probar con datos fijos.
- **La disponibilidad se arma en dos ViewModels, pero se calcula en un solo lugar.**
  - `RegistroViewModel` y `ConsultaViewModel` combinan productos e inventario.
  - El cálculo lo hace siempre `InventarioService.disponibilidad`.
- **Lo que no usamos, por KISS:**
  - Hilt o Koin: con un contenedor manual de una sola clase basta.
  - Room u otra persistencia: los datos siguen solo en memoria.
  - Un módulo `:domain`: los servicios ya están en `:data`.
  - `StateFlow` en los ViewModels: se mantiene `LiveData`.

### SOLID, KISS y DRY

- **Responsabilidad única:**
  - Cada repositorio guarda una sola entidad.
  - Cada servicio tiene una sola tarea: inventario, pedidos, asignar repartidor o registrar una solicitud completa.
  - Cada ViewModel atiende un tipo de pantalla.
  - `ContenedorDependencias` solo arma el grafo.
- **Abierto/cerrado:**
  - `Producto` es `open` y tiene las subclases `PizzaClasica`, `PizzaEspecial` y `PizzaDeLaCasa`.
  - La promoción se aplica a toda clase con `@Promocionable` (ver `esPromocionable`), así que una pizza nueva puede entrar en la promoción sin tocar `CalculoTotales`.
- **Sustitución de Liskov:**
  - Los ViewModels y servicios funcionan igual con `InventarioRepositoryCsv` que con `InventarioRepositoryFalso`, y con `RepartidorRepositoryCsv` que con `RepartidorRepositoryFalso`.
  - Por eso las pruebas pueden cambiar las implementaciones reales por los falsos sin tocar el código probado.
- **Segregación de interfaces:**
  - Las interfaces de repositorio son pequeñas.
  - Cada ViewModel recibe solo los repositorios y servicios que usa. Por ejemplo, `RegistroViewModel` no recibe los repositorios de clientes ni de pedidos.
- **Inversión de dependencias:**
  - Los ViewModels y servicios dependen de interfaces y las reciben por constructor.
  - Solo `ContenedorDependencias` conoce las implementaciones concretas.
- **KISS:**
  - Navegación con un enum en vez de Navigation Compose.
  - Contenedor manual en vez de una librería de inyección.
  - Datos en memoria.
  - Un ViewModel para las tres pantallas de consulta.
- **DRY:**
  - `opcionesMenu` es la única fuente de títulos e íconos.
  - `esCantidadValida` define el límite de pizzas para `RegistroPedidoService`, `PedidoService` y `Pedido.plus`.
  - `FormatoMoneda` es el único formato de precios.
  - `InventarioService.disponibilidad` es el único cálculo de disponibilidad.
  - Los repositorios falsos se definen una sola vez por módulo.

### Validaciones de interfaz en el formulario

`FormularioPedido` tiene tres ayudas que guían al operador:
- deshabilita el botón + cuando el total llega a 100 pizzas;
- descarta las pizzas que dejaron de estar disponibles;
- marca con ★ las pizzas promocionables.

No reemplazan a las reglas de negocio: al registrar, `RegistroPedidoService` y `PedidoService` vuelven a validar las cantidades, y el stock se revisa en `InventarioService`.

### Pruebas

- **Unitarias**, sin emulador: entidades, repositorios y servicios en `:data`; validaciones y formato en `:util`; ViewModels y funciones de las pantallas en `:ui`. Los ViewModels se prueban con `InstantTaskExecutorRule`, `StandardTestDispatcher` y observadores activos, porque los `LiveData` creados con `asLiveData` solo emiten con un observador.
- **De integración**, sin emulador: `IntegracionViewModelsTest` arma los tres ViewModels con servicios reales y los mismos repositorios, igual que `ContenedorDependencias`. Tiene 6 escenarios:
  - la carga de Main llega a Consulta y Registro;
  - un pedido se refleja en Main y Consulta;
  - un segundo pedido deja al cliente como frecuente;
  - un cliente nuevo sin stock queda registrado sin pedido;
  - los datos inválidos no cambian nada;
  - con la capacidad del día llena, el siguiente registro sale sin capacidad.
- **De interfaz**, en el emulador (`ui/src/androidTest`):
  - `AppPizzeriaTest` es de punta a punta. Usa `AppPizzeria` con los tres ViewModels, servicios y repositorios reales, sin repositorios falsos. Los CSV están escritos en la misma prueba y se entregan a través de `LectorCsv`. Registra un pedido desde el formulario y comprueba que aparece en Inicio y en Pedidos.
  - Las demás pruebas de interfaz prueban pantallas sueltas con datos fijos.
- Los repositorios falsos se definen una sola vez por módulo, en `RepositoriosFalsos.kt` de `data/src/test` y de `ui/src/test`.

Las pruebas que tenía `PedidosViewModelTest` (semana 6) quedaron así:

| Prueba anterior | Dónde se cubre hoy |
|-----------------|--------------------|
| `cargaTerminaConProductosYResumenVacio` | `MainViewModelTest.alTerminarLaCargaElResumenEstaEnCeroYSinUltimoCliente` y `ConsultaViewModelTest.productosMuestraLosProductosDelRepositorio` |
| `registrarPedidoMientrasCargaNoRegistraNada` | Sin equivalente: el bloqueo durante la carga se quitó a propósito (ver Decisiones) |
| `pedidoValidoTrasLaCargaQuedaRegistrado` | `RegistroViewModelTest.pedidoValidoQuedaRegistradoConSuClienteEnLosRepositorios` y `MainViewModelTest.resumenSeActualizaAlAgregarClienteOPedidoEnLosRepositorios` |
| `datosInvalidosTrasLaCargaNoCambianElResumen` | `RegistroViewModelTest.datosInvalidosNoAgreganClienteNiPedido` |
| `trasLaCargaHayDisponibilidadParaCadaProducto` | `ConsultaViewModelTest.disponibilidadMarcaTrueElProductoQueAlcanzaYFalseElQueNo` |
| `pedidoQueAgotaUnIngredienteDejaSuProductoNoDisponible` | La misma prueba en `RegistroViewModelTest`, y `ConsultaViewModelTest.agotarUnIngredienteEnElRepositorioDejaSuProductoNoDisponible` |
| `etapaParteEnCargandoDatos...` | `MainViewModelTest.etapaParteEnCargandoDatosYAvanzaHastaListaTrasCadaDuracionMinima` |
| `pantallaActualParteEnInicio...` | `MainViewModelTest.pantallaActualParteEnInicioYNavegarALaCambia` |
| `mientrasLaEtapaNoEsListaCargandoSigueEnTrue` | Sin equivalente: `cargando` se eliminó |
| `pedidoValidoAgregaAlClienteALosClientes` | `RegistroViewModelTest.pedidoValidoQuedaRegistradoConSuClienteEnLosRepositorios` y `ConsultaViewModelTest.pedidosYClientesAgregadosEnLosRepositoriosSeMuestranEnOrdenDeRegistro` |
| `clienteNuevoSinStockIgualApareceEnClientes` | `RegistroViewModelTest.clienteNuevoSinStockQuedaEnElRepositorioDeClientes` |

### Ajuste encontrado al probar en el Small Phone

- **El problema:** en el Small Phone (API 30), el teclado tapaba el campo que se estaba escribiendo en Nuevo pedido.
- **La causa:** la app usa `enableEdgeToEdge()`, y con edge-to-edge la ventana ya no se achica al abrir el teclado: `adjustResize` no cambia el tamaño del contenido.
- **El ajuste:** en `PantallaPrincipal`, el contenido del `Scaffold` aplica `consumeWindowInsets(innerPadding)` y después `imePadding()`. Así reserva el espacio del teclado sin contar dos veces el borde que ya cubre el `Scaffold`, y el `LazyColumn` del formulario puede mostrar el campo activo.

## Decisiones técnicas

- Separamos el proyecto en `:app`, `:data` y `:util`. `:data` y `:util` son librerías Kotlin JVM sin nada de Android. Así la lógica no depende de la pantalla, se puede reutilizar (por ejemplo, en el proyecto de consola) y sus pruebas corren rápido en el computador. Mantuvimos los nombres de paquete al mover los archivos.
- Usamos coroutines solo para la carga. Leer los CSV es entrada/salida y puede tardar, así que `MainViewModel` lo hace en `Dispatchers.IO` sin bloquear la pantalla. El dispatcher se recibe por parámetro para poder cambiarlo en las pruebas.
- Registrar un pedido trabaja con datos en memoria, así que lo hacemos en el hilo principal. Así tampoco puede haber dos registros al mismo tiempo sobre el mismo inventario.
- Los ViewModels exponen `LiveData` de solo lectura (con `MutableLiveData` privados o convertidos desde los repositorios con `asLiveData`), y Compose los observa con `observeAsState`. Cuando un valor cambia, la pantalla se vuelve a dibujar.
- Los ViewModels sobreviven a la rotación, así que la pantalla actual y el último resultado del formulario no se pierden al girar. Los clientes, pedidos e inventario del día tampoco, porque están en repositorios que viven en la Application (ver Arquitectura MVVM).
- Los CSV se leen desde los assets en `ContenedorDependencias`, que `PizzeriaApplication` crea con `applicationContext.assets`. El `LectorCsv` queda guardado dentro de los repositorios, que viven tanto como la app; si usáramos los assets de la Activity, quedaría retenida la Activity anterior después de una rotación.
- Usamos un tema propio, la paleta "albahaca y masa", sin color dinámico ni modo oscuro. Así la app y sus estados (disponible, no disponible, seleccionada) se ven igual en todos los equipos, sin depender del fondo de pantalla ni del modo del sistema.
- El formulario tiene dos pasos: primero validamos los datos del cliente y después se eligen las pizzas. Lo escrito, las pizzas elegidas y el paso actual se guardan con `rememberSaveable`, así que se conservan al girar la pantalla.

## Carga, navegación y animaciones

### Carga en dos etapas

- La carga inicial pasa por las etapas de `EtapaCarga`: `CARGANDO_DATOS` (lectura de productos, inventario y repartidores), `GENERANDO_RESUMEN` y `LISTA`. `MainViewModel` la expone en `etapaCarga`, e `IndicadorCarga` muestra el mensaje de cada etapa con `mensajeDe`.
- Hoy `GENERANDO_RESUMEN` solo mantiene su duración mínima: el resumen y la disponibilidad ya no se calculan en la carga, sino que salen solos de los repositorios (ver Arquitectura MVVM).
- Cada etapa queda visible al menos `duracionMinimaEtapaMillis` (1 segundo por defecto). Con CSV chicos la carga termina casi al instante, y sin ese mínimo el indicador aparecería y desaparecería como un parpadeo.
- La espera no se suma al trabajo, sino que corre en paralelo: el trabajo se lanza con `async` en el dispatcher de carga, se espera con `delay` en el scope del ViewModel y después se hace `await`. Si el trabajo tarda más que el mínimo, no se agrega espera.
- La duración es un parámetro del constructor para que las pruebas la controlen. `MainViewModelTest` usa `advanceTimeBy` y `runCurrent` para comprobar cada cambio de etapa sin esperar tiempo real.
- Mientras la etapa no es `LISTA`, se muestra el indicador en vez de las pantallas y el menú queda deshabilitado. La interfaz usa solo `etapaCarga`; no hay otro indicador de "cargando".

### Navegación

- La pantalla actual es el enum `Pantalla` (`INICIO`, `NUEVO_PEDIDO`, `PEDIDOS`, `CLIENTES`, `PRODUCTOS`) y se guarda en `MainViewModel` (`pantallaActual` y `navegarA`). Así sobrevive a la rotación. No sobrevive a que Android cierre el proceso en segundo plano, porque no usa `SavedStateHandle`: en ese caso la app vuelve a Inicio.
- Fuera de Inicio, la barra muestra una flecha atrás que vuelve a Inicio. El botón Atrás del sistema hace lo mismo con `BackHandler`. En Inicio, Atrás cierra la app como siempre.
- No usamos Navigation Compose: con cinco pantallas fijas y sin argumentos, un enum en el ViewModel alcanza y es fácil de probar.

### Menú y accesos directos

- El menú ⋮ de la barra es un `DropdownMenu` con un `DropdownMenuItem` por sección, cada uno con su ícono (`leadingIcon`). Al elegir una opción, el menú se cierra y se navega.
- `opcionesMenu` (`OpcionesMenu.kt`) es la única fuente de títulos e íconos: la usan el menú, el título de la barra (`tituloDe`) y los accesos directos de Inicio (`accesosDirectos`, que excluye Inicio). Así no se repiten textos ni íconos.
- Los accesos directos se arman con filas de 2 tarjetas, no con una grilla perezosa, porque van dentro del `LazyColumn` de Inicio. El ícono de cada tarjeta es decorativo (sin descripción), porque el título ya está escrito al lado.

### Animaciones y estado de las pantallas

- `PantallaPrincipal` apila en un `Box` el indicador y las cinco pantallas, cada una en su propio `AnimatedVisibility` con `fadeIn` y `fadeOut` de 400 ms (`DURACION_FADE_MILLIS`).
- La entrada espera a que termine la salida: `fadeIn` usa `delayMillis = DURACION_FADE_MILLIS`. Al terminar la carga, primero se desvanece el indicador y después aparece Inicio; al navegar, primero se desvanece la pantalla anterior y después aparece la nueva. Así nunca se ven dos vistas superpuestas.
- Elegimos 400 ms porque es lo bastante largo para que se note la transición y lo bastante corto para no demorar al operador.
- Cuando una pantalla deja de verse, sale de la composición y perdería su estado de `rememberSaveable` (por ejemplo, lo escrito en el formulario). Por eso cada pantalla va dentro de `rememberSaveableStateHolder().SaveableStateProvider(key = pantalla.name)`, que guarda ese estado y lo restaura al volver.
- Durante el fade-out del indicador la etapa ya es `LISTA` y `mensajeDe` retorna `null`. Por eso `IndicadorCarga` recuerda el último mensaje y lo sigue mostrando, para que el texto se desvanezca junto con la rueda.

### Módulo :ui

- Es una librería Android (`com.android.library`) con Compose. Tiene tres paquetes:
  - `cl.duoc.pmy2201.pizzeria.ui.view`: pantallas, `AppPizzeria`, `opcionesMenu` e `IndicadorCarga`.
  - `cl.duoc.pmy2201.pizzeria.ui.viewmodel`: los tres ViewModels, `EtapaCarga` y `Pantalla`.
  - `cl.duoc.pmy2201.pizzeria.ui.theme`: el tema.
- `strings.xml` tiene todos los textos de la interfaz. Sus pruebas unitarias están en `ui/src/test` y las de interfaz en `ui/src/androidTest`.
- Su namespace es `cl.duoc.pmy2201.pizzeria.ui`, así que su clase de recursos es `cl.duoc.pmy2201.pizzeria.ui.R`. Como las pantallas están en el subpaquete `view`, sus archivos importan `cl.duoc.pmy2201.pizzeria.ui.R`.
- `:app` quedó con `PizzeriaApplication`, `ContenedorDependencias`, `MainActivity`, el manifest, los CSV en `assets`, los íconos y los recursos XML que usa el manifest: `strings.xml` con `app_name`, `themes.xml` con el tema de la ventana, y `backup_rules.xml` y `data_extraction_rules.xml` con las reglas de respaldo.
- `:ui` declara sus dependencias con `implementation`, que no las expone a quien usa el módulo. Por eso `:app` conserva solo lo que usa directamente:
  - activity-compose: `ComponentActivity`, `setContent` y `viewModels`.
  - lifecycle-viewmodel-ktx: `ViewModel`, `viewModelFactory` e `initializer`.
  - El BOM de Compose y compose-ui: `:app` aplica el plugin de Compose y `setContent` recibe un contenido `@Composable`.
- `:app` no observa `LiveData`, así que no declara lifecycle-livedata-ktx ni runtime-livedata.

## Manejo de errores

Evitamos que un dato mal escrito o un CSV con problemas cierre la app. Para eso usamos tres formas:

- Validaciones que no lanzan excepciones. Las funciones de `util/.../util/Validaciones.kt` retornan `false` o `null` cuando el dato no sirve: `esNombreValido`, `esDireccionValida`, `esCorreoValido` y `esCantidadValida` retornan `false`, y `normalizarTelefono` retorna `null`. `RegistroPedidoService` junta todos los campos inválidos en un `Set<CampoPedido>` y la pantalla muestra el error bajo cada campo.
- Errores de carga que se acumulan. `LectorCsv` no lanza excepciones: si un archivo no existe o no se puede leer, retorna un `ResultadoLectura` con las filas que pudo leer y una lista de errores. Los repositorios CSV agregan a esa lista las filas inválidas, repetidas o sin receta, y siguen con el resto. `MainViewModel` junta los errores de productos, inventario y repartidores, y la pantalla de Inicio los muestra en Avisos de carga.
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
- Una pizza está disponible si el inventario alcanza para preparar al menos 1 unidad. Lo recalculamos cada vez que cambia el inventario.
- Un pedido puede tener varias pizzas. Cada pizza lleva de 1 a 100 unidades, y el total del pedido también debe estar entre 1 y 100.

## Adaptaciones para Android

- SDK mínimo API 23: la versión de Android Studio que usamos no ofrece API 21 en la plantilla Empty Activity (la lista empieza en API 23). Las instrucciones permiten "API 21 o superior", así que elegimos la mínima disponible.
- Core library desugaring: lo activamos porque `java.time.LocalDate` (fechas de la promoción) solo existe desde API 26.
- CSV en assets: `LectorCsv` recibe por parámetro cómo abrir cada archivo. La app lee desde assets, las pruebas de `:data` desde el classpath y `AppPizzeriaTest` desde texto escrito en la prueba. Los recursos de prueba de `:data` se configuran en `data/build.gradle.kts`, apuntando a `app/src/main/assets`.
- FormatoMoneda: usamos `Locale.forLanguageTag("es-CL")` en lugar de `Locale.of`, que solo existe desde API 36.
- Dependencias agregadas: `kotlin-reflect` (anotación `@Promocionable` y análisis de clases) y `kotlin-test-junit` (pruebas).
- Textos de la pantalla: están en `res/values/strings.xml` del módulo `:ui`.

## Limitaciones

- Los datos están solo en memoria.
- La promoción depende de la fecha del equipo.
- Las recetas se asocian a cada pizza por nombre exacto.
- Un cliente que una vez da correo y otra no queda registrado dos veces.
- Dos personas con el mismo nombre y teléfono, sin correo, cuentan como el mismo cliente.
- Los teléfonos internacionales solo aceptan códigos de país de 2 dígitos.
- El cliente conserva la dirección de su primer registro.
- `ClienteRepositoryEnMemoria` no está pensado para usarse desde varios hilos: revisar si un cliente existe y agregarlo no es una operación atómica. Hoy no es un problema porque todo registro ocurre en el hilo principal.
- La capacidad de 100 pedidos está en dos lugares: en `PedidoService.CAPACIDAD_PEDIDOS_DIA` y como tamaño del arreglo de `PedidoRepositoryEnMemoria`. Se mantienen iguales porque el repositorio se crea en un solo lugar, `ContenedorDependencias`, con esa misma constante.
- `Repartidor.entregarPedido` (semana 2) cambia la disponibilidad del repartidor directamente, sin pasar por el repositorio.
- Los repartidores no se observan: su repositorio no expone un `StateFlow`, porque no se muestran en ninguna pantalla.

## Mejoras futuras

- Guardar los datos.
- Un botón para descartar el borrador del pedido.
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
