# Notas del proyecto

Detalles técnicos de PizzeriaApp tal como está hoy, que no caben en el README: dependencias, arquitectura MVVM (capas, flujo de datos, inmutabilidad, decisiones, SOLID, KISS y DRY, y pruebas), componentes de Android, intents, decisiones técnicas, carga, navegación y animaciones, interfaz, manejo de errores, reglas de negocio, adaptaciones para Android, limitaciones y mejoras futuras. Lo que se hizo en cada semana está en `docs/HISTORIAL.md`.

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
| `androidx.compose.runtime:runtime-livedata` | BOM de Compose | `:ui` | `observeAsState`, para observar los `LiveData` desde las rutas de `Rutas.kt`. |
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
| `androidx.core:core-ktx` | 1.17.0 | `:app` | `NotificationCompat`, `NotificationManagerCompat` y `NotificationChannelCompat` para las notificaciones de reparto; `ServiceCompat` para poner `EntregaService` en primer plano; `ContextCompat` e `IntentCompat` para iniciar el servicio, revisar permisos, registrar el receptor y leer los extras del intent. |
| `androidx.test.espresso:espresso-intents` | 3.7.0 | `:app` (pruebas de interfaz) | Capturar y responder los intents en `app/src/androidTest`, para revisar los intents explícitos de la navegación y el intent implícito de compartir sin abrir la Activity de destino ni el selector. |
| `androidx.test.ext:junit` | 1.3.0 | `:app`, `:ui` (pruebas de interfaz) | Correr pruebas JUnit 4 en el emulador. La subimos junto con espresso-core por el mismo problema. |

## Arquitectura MVVM

### Capas

| Capa | Clases | Responsabilidad |
|------|--------|-----------------|
| Model | Entidades de `data/.../model` (`Cliente`, `Producto` y sus subclases, `Pedido`, `ItemPedido`, `EstadoPedido`, `Repartidor`, `ResumenDia`, `CalculoTotales`); repositorios de `data/.../data` (interfaces `ProductoRepository`, `InventarioRepository`, `RepartidorRepository`, `ClienteRepository`, `PedidoRepository` y sus implementaciones CSV o en memoria); servicios de `data/.../service` (`ClienteService`, `InventarioService`, `PedidoService`, `AsignacionRepartidorService`, `RegistroPedidoService`) | Guardar y entregar los datos (repositorios) y aplicar las reglas de negocio (servicios). No sabe nada de Android ni de la pantalla. |
| ViewModel | `MainViewModel`, `RegistroViewModel`, `ConsultaViewModel`, `PedidosViewModel`, la clase `RepartidorEnVista` y los enums `EtapaCarga` y `Pantalla` (`ui/.../ui/viewmodel`) | Estado y eventos de presentación. Exponen `LiveData` y delegan las reglas a los servicios. No tienen referencias a la interfaz. |
| View | Pantallas de `ui/.../ui/view` (`PantallaInicio`, `PantallaNuevoPedido` con `FormularioPedido`, `PantallaPedidos` con `TarjetaPedido`, `PantallaClientes`, `PantallaRepartidores`, `PantallaProductos`, `IndicadorCarga` y otros), `MarcoPantalla` y las rutas de `Rutas.kt` | Mostrar el estado que reciben y avisar los eventos. `MarcoPantalla` pone la barra, el menú y la flecha comunes; cada ruta conecta su pantalla con su ViewModel. |
| Inyección y Activities | `PizzeriaApplication`, `ContenedorDependencias`, `FabricasViewModel.kt` y una Activity por sección (`:app`) | `PizzeriaApplication` crea el contenedor; `ContenedorDependencias` crea una sola instancia de cada repositorio y servicio; cada Activity crea solo los ViewModels que usa, con las fábricas y esas instancias. |

Qué atiende cada ViewModel:
- `MainViewModel`: Inicio y la carga inicial en dos etapas.
- `RegistroViewModel`: el formulario de Nuevo pedido (validar cliente, registrar y último resultado).
- `PedidosViewModel`: la sección Pedidos. Avanza y cancela con `PedidoService`, publica el resultado del último cambio, el pedido destacado por un enlace y el pedido cuyo reparto falta iniciar.
- `ConsultaViewModel`: Productos, Clientes y Repartidores, solo consulta. Para Repartidores arma una lista de `RepartidorEnVista`: cada repartidor con el id del pedido En camino que lleva. Se arma en el ViewModel porque el repartidor no guarda qué pedido lleva; eso sale de los pedidos, con `PedidoService.pedidoEnRepartoDe`.

### Flujo de datos

1. Los repositorios guardan los datos en un `MutableStateFlow` privado y los exponen como `StateFlow` de solo lectura.
2. Los ViewModels los convierten con `asLiveData`. Cuando necesitan combinar dos fuentes usan `combine`: productos e inventario para la disponibilidad, y repartidores y pedidos para `RepartidorEnVista`.
3. Las rutas de `Rutas.kt` los observan con `observeAsState` y pasan los valores a cada pantalla.

Todos los ViewModels reciben los mismos repositorios. Por ejemplo:
- Cuando `RegistroViewModel` registra un pedido, `RegistroPedidoService` agrega el cliente y el pedido y descuenta el inventario. Se actualizan solos el resumen de Inicio, la lista de Pedidos, Clientes y la disponibilidad de Productos.
- Cuando `PedidosViewModel` envía un pedido a reparto, `PedidoService` cambia el pedido y la disponibilidad del repartidor. Se actualiza sola la sección Repartidores, que muestra al repartidor "En reparto" con el número del pedido.
- Cuando `EntregaService` entrega el pedido, el cambio llega igual a todas las pantallas, aunque lo haya hecho un servicio y no un ViewModel.

Ningún ViewModel avisa a otro.

### Inmutabilidad de Pedido y Repartidor

- `Pedido` y `Repartidor` no se modifican después de creados. Cada cambio (estado, repartidor asignado, disponibilidad) crea una copia con `copiar`, y el repositorio reemplaza la anterior con `reemplazar` o `cambiarDisponibilidad`.
- **Por qué:** un `StateFlow` solo emite cuando el valor nuevo es distinto del anterior. Si se modificara el mismo objeto dentro de la lista, la lista "nueva" sería igual a la anterior, el `StateFlow` no emitiría y las pantallas no se actualizarían.
- `Repartidor.entregarPedido` también retorna una copia del pedido en Entregado, sin cambiar la disponibilidad del repartidor: eso lo hace `PedidoService` a través del repositorio.
- El repartidor guardado en un pedido es una foto de quién lo lleva o lo entregó. Su disponibilidad vigente se lee del repositorio de repartidores, no del pedido.

### Decisiones

- **`StateFlow` en los repositorios y `LiveData` en los ViewModels.**
  - `:data` es una librería Kotlin JVM y no puede usar `LiveData`, que es de Android. `StateFlow` es de coroutines y sí funciona ahí.
  - Los ViewModels convierten a `LiveData`, que la interfaz ya observaba desde la semana 5. Así la vista no tuvo que cambiar su forma de observar.
- **Contenedor en la Application.** `ContenedorDependencias` lo crea `PizzeriaApplication`, que vive mientras vive el proceso y sobrevive a la rotación. Si lo creara una Activity, cada rotación armaría repositorios nuevos y cada sección tendría datos distintos.
- **Carga explícita con `cargar()`.**
  - Los repositorios CSV están vacíos hasta que alguien llama a `cargar()`. La llaman `PizzeriaApplication` al iniciar y `MainViewModel` al abrir Inicio (ver Carga desde la Application).
  - Llamarla de nuevo no vuelve a leer los archivos.
  - Es `@Synchronized` porque corre en hilos de fondo y así el archivo nunca se lee dos veces.
- **Los repositorios solo guardan; los servicios validan y calculan.**
  - El inventario se cambia solo con `actualizar(nuevasCantidades)`.
  - `InventarioService` valida y calcula los cambios: `descontar` revisa todo antes de guardar, `devolver` repone los ingredientes de un pedido cancelado, y `reabastecer` calcula el nuevo stock con `Math.addExact` y después llama a `actualizar`.
  - Así la regla está en un solo lugar y el repositorio no necesita saber qué es un stock válido.
- **`PedidoService` es `@Synchronized` al registrar, avanzar y cancelar.** Esas operaciones leen y escriben pedidos, inventario y repartidores en varios pasos, y `EntregaService` cambia estados mientras el operador usa la app. Así ninguna ve ni deja un estado a medias.
- **`ConsultaViewModel` cubre tres secciones.** Productos, Clientes y Repartidores solo muestran datos, sin acciones propias. Un ViewModel por sección repetiría la misma conversión de repositorios a `LiveData`. Pedidos tiene su propio ViewModel porque sí tiene acciones (avanzar, cancelar, destacar e iniciar repartos).
- **`RegistroViewModel` no bloquea el registro durante la carga.** La carga la inicia la Application al abrir la app y es muy rápida. Mientras los productos no llegan, el formulario no tiene pizzas que elegir, así que no se puede armar un pedido válido. Un bloqueo en el ViewModel sería código sin uso.
- **Las rutas conectan cada pantalla con su ViewModel.** Las pantallas reciben datos y funciones, no ViewModels ni Activities. Así se pueden mostrar en vistas previas y probar con datos fijos.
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
  - Una Activity por sección con intents explícitos, sin Navigation Compose.
  - Contenedor manual en vez de una librería de inyección.
  - Datos en memoria.
  - Un ViewModel para las tres secciones de consulta.
- **DRY:**
  - `opcionesMenu` es la única fuente de títulos e íconos.
  - `MarcoPantalla` es la única barra superior, con el menú y la flecha, para todas las secciones.
  - `abrirPantalla` es el único lugar que asocia cada sección con su Activity.
  - `esCantidadValida` define el límite de pizzas para `RegistroPedidoService`, `PedidoService` y `Pedido.plus`.
  - `FormatoMoneda` es el único formato de precios.
  - `InventarioService.disponibilidad` es el único cálculo de disponibilidad.
  - Las fábricas de `FabricasViewModel.kt` se usan en todas las Activities que crean el mismo ViewModel.
  - Los repositorios falsos se definen una sola vez por módulo.

### Validaciones de interfaz en el formulario

`FormularioPedido` tiene tres ayudas que guían al operador:
- deshabilita el botón + cuando el total llega a 100 pizzas;
- descarta las pizzas que dejaron de estar disponibles;
- marca con ★ las pizzas promocionables.

No reemplazan a las reglas de negocio: al registrar, `RegistroPedidoService` y `PedidoService` vuelven a validar las cantidades, y el stock se revisa en `InventarioService`. La validación en tiempo real de los datos del cliente se explica en Interfaz.

### Pruebas

- **Unitarias**, sin emulador:
  - `:data`: entidades, repositorios y servicios.
  - `:util`: validaciones, formato de moneda, teléfono y distancia, y lectura del enlace de pedido.
  - `:ui`: ViewModels y funciones de las pantallas. Los ViewModels se prueban con `InstantTaskExecutorRule`, `StandardTestDispatcher` y observadores activos, porque los `LiveData` creados con `asLiveData` solo emiten con un observador.
  - `:app`: `ClasificarConexionTest`, sobre `clasificarConexion`, que es una función pura sin Android.
- **De integración**, sin emulador: `IntegracionViewModelsTest` arma los ViewModels con servicios reales y los mismos repositorios, igual que `ContenedorDependencias`. Tiene 8 escenarios:
  - la carga de Main llega a Consulta y Registro;
  - un pedido se refleja en Main y Consulta;
  - un pedido registrado aparece en Pedidos y, al cancelarlo, vuelve la disponibilidad;
  - enviar a reparto desde Pedidos muestra al repartidor en reparto en Consulta;
  - un segundo pedido deja al cliente como frecuente;
  - un cliente nuevo sin stock queda registrado sin pedido;
  - los datos inválidos no cambian nada;
  - con la capacidad del día llena, el siguiente registro sale sin capacidad.
- **Instrumentadas de `:ui`**, en el emulador (`ui/src/androidTest`): prueban pantallas sueltas con datos fijos (Inicio, el marco con el menú, el formulario, Pedidos, Repartidores, Productos y el texto para compartir).
- **Instrumentadas de `:app`**, en el emulador (`app/src/androidTest`). Usan las Activities, el Service, el Provider y el Receiver reales con el contenedor de `PizzeriaApplication` y los CSV de `assets`:
  - `NavegacionTest`: los botones de Inicio, la flecha y el menú envían el intent explícito correcto con `FLAG_ACTIVITY_REORDER_TO_FRONT`.
  - `FlujoEntreActivitiesTest`: de punta a punta. Registra un pedido en Nuevo pedido y lo busca en Pedidos y en el resumen de Inicio.
  - `CompartirTest`, `EnlacePedidoTest`, `EntregaServiceTest`, `PedidosProviderTest` y `ReceptorConexionTest`: un componente cada una. `EntregaServiceTest` también consulta el pedido entregado por el Provider.
- **Decisiones de las pruebas instrumentadas de `:app`:**
  - `AyudasPrueba.kt` reúne lo común: `esperarHasta` (revisa una condición cada 250 ms hasta un tiempo máximo, en vez de una espera fija), `concederNotificaciones`, `nombreUnico` y `registrarPedido`.
  - El contenedor vive mientras vive el proceso y lo comparten todas las pruebas. Por eso cada prueba usa un nombre de cliente único, y los totales se comparan contra los que había antes de la prueba.
  - Espresso-Intents responde a todo intent con un resultado vacío. Así la Activity de destino o el selector para compartir no se abren, y la prueba solo revisa el intent enviado.
  - El permiso de notificaciones se concede en `@Before`, para que el diálogo que pide Inicio no tape la pantalla y `EntregaService` pueda publicar sus notificaciones.
  - `ReceptorConexionTest` apaga y prende el Wi-Fi con `cmd wifi set-wifi-enabled` (desde API 30; antes, `svc wifi`). En `@After` siempre lo deja encendido, aunque la prueba falle.
  - Las pruebas se desplazan hasta cada campo o botón antes de tocarlo (`performScrollTo`), y cierran el teclado antes de "Continuar". En pantallas chicas esos elementos pueden quedar fuera de la vista, y `performClick` no desplaza la lista.
  - `FlujoEntreActivitiesTest.productosActivityAbiertaDirectamenteMuestraLosProductosDelCsv` comprueba que se ven Pepperoni y Cuatro Quesos sin desplazar la lista. Funciona porque son las dos primeras filas de `pizzas.csv`: si cambia el orden del archivo, podría fallar en una pantalla chica.
- Los repositorios falsos se definen una sola vez por módulo, en `RepositoriosFalsos.kt` de `data/src/test` y de `ui/src/test`.

Las pruebas que tenía el `PedidosViewModelTest` de la semana 6 (distinto del `PedidosViewModelTest` actual) quedaron así:

| Prueba anterior | Dónde se cubre hoy |
|-----------------|--------------------|
| `cargaTerminaConProductosYResumenVacio` | `MainViewModelTest.alTerminarLaCargaElResumenEstaEnCeroYSinUltimoCliente` y `ConsultaViewModelTest.productosMuestraLosProductosDelRepositorio` |
| `registrarPedidoMientrasCargaNoRegistraNada` | Sin equivalente: el bloqueo durante la carga se quitó a propósito (ver Decisiones) |
| `pedidoValidoTrasLaCargaQuedaRegistrado` | `RegistroViewModelTest.pedidoValidoQuedaRegistradoConSuClienteEnLosRepositorios` y `MainViewModelTest.resumenSeActualizaAlAgregarClienteOPedidoEnLosRepositorios` |
| `datosInvalidosTrasLaCargaNoCambianElResumen` | `RegistroViewModelTest.datosInvalidosNoAgreganClienteNiPedido` |
| `trasLaCargaHayDisponibilidadParaCadaProducto` | `ConsultaViewModelTest.disponibilidadMarcaTrueElProductoQueAlcanzaYFalseElQueNo` |
| `pedidoQueAgotaUnIngredienteDejaSuProductoNoDisponible` | La misma prueba en `RegistroViewModelTest`, y `ConsultaViewModelTest.agotarUnIngredienteEnElRepositorioDejaSuProductoNoDisponible` |
| `etapaParteEnCargandoDatos...` | `MainViewModelTest.etapaParteEnCargandoDatosYAvanzaHastaListaTrasCadaDuracionMinima` |
| `pantallaActualParteEnInicio...` | Sin equivalente: desde la semana 8 cada sección es una Activity y la navegación se prueba en `NavegacionTest` |
| `mientrasLaEtapaNoEsListaCargandoSigueEnTrue` | Sin equivalente: `cargando` se eliminó |
| `pedidoValidoAgregaAlClienteALosClientes` | `RegistroViewModelTest.pedidoValidoQuedaRegistradoConSuClienteEnLosRepositorios` y `ConsultaViewModelTest.pedidosYClientesAgregadosEnLosRepositoriosSeMuestranEnOrdenDeRegistro` |
| `clienteNuevoSinStockIgualApareceEnClientes` | `RegistroViewModelTest.clienteNuevoSinStockQuedaEnElRepositorioDeClientes` |

### Ajuste encontrado al probar en el Small Phone

- **El problema:** en el Small Phone (API 30), el teclado tapaba el campo que se estaba escribiendo en Nuevo pedido.
- **La causa:** la app usa `enableEdgeToEdge()`, y con edge-to-edge la ventana ya no se achica al abrir el teclado: `adjustResize` no cambia el tamaño del contenido.
- **El ajuste:** en `MarcoPantalla`, el contenido del `Scaffold` aplica `consumeWindowInsets(innerPadding)` y después `imePadding()`. Así reserva el espacio del teclado sin contar dos veces el borde que ya cubre el `Scaffold`, y el formulario puede mostrar el campo activo.

## Componentes de Android

### Activities

- Cada sección es una Activity: `MainActivity` (Inicio, la de entrada de la app), `NuevoPedidoActivity`, `PedidosActivity`, `ClientesActivity`, `RepartidoresActivity` y `ProductosActivity`. Cada una crea solo los ViewModels que usa, con las fábricas de `FabricasViewModel.kt`, y muestra su ruta de `Rutas.kt`.
- Solo `MainActivity` y `PedidosActivity` están exportadas: la primera porque la abre el launcher, y la segunda por el enlace (ver Intents). Las demás solo se abren desde la propia app.
- **`FLAG_ACTIVITY_REORDER_TO_FRONT`:** al navegar, si la Activity de la sección ya está abierta, Android la trae al frente en vez de crear otra.
  - Así no se apilan secciones duplicadas al navegar varias veces entre ellas.
  - Y cada sección conserva su estado, por ejemplo el borrador del formulario de Nuevo pedido, porque es la misma Activity y no una nueva.
- La flecha y el botón Atrás de cada sección abren Inicio con el mismo flag, sin cerrar la sección, para no perder su estado. En Inicio, Atrás llama a `finishAffinity`, que cierra todas las Activities de la app aunque haya secciones abiertas detrás.
- En API 33+, `MainActivity` pide el permiso de notificaciones al abrirse, solo si `savedInstanceState` es null, para no repetir el diálogo al girar. Si se rechaza, un Toast avisa que las notificaciones están desactivadas; los repartos se completan igual.

### Carga desde la Application

- `PizzeriaApplication` crea el contenedor y lanza en segundo plano la carga de productos, inventario y repartidores, en un scope propio con `SupervisorJob` y `Dispatchers.IO`.
- **Por qué:** Android puede abrir la app directamente en una sección distinta de Inicio, por ejemplo al restaurar la que estaba al frente o al abrir un enlace. Ahí `MainViewModel` no se crea, y sin esta carga los datos no existirían.
- Cuando sí se abre Inicio, `MainViewModel` también llama a `cargar()` para mostrar sus etapas. No hay doble lectura porque `cargar()` es `@Synchronized` y no vuelve a leer los archivos.
- La Application también crea el canal de notificaciones de repartos y registra `MonitorConexion`.

### EntregaService

- Simula el reparto: cuando un pedido sale a reparto, publica "en camino", espera 30 segundos (`DURACION_REPARTO_MILLIS`), lo avanza a Entregado con `PedidoService.avanzarEstado` (su repartidor vuelve a quedar disponible) y publica "entregado". Puede llevar varios repartos a la vez; si un pedido ya tiene un reparto activo, no se crea otro.
- Lo inicia `PedidosActivity` con `ContextCompat.startForegroundService` cuando `PedidosViewModel.repartoPorIniciar` publica un id. Después llama a `repartoIniciado`, para que el reparto no se inicie de nuevo al girar la pantalla.
- **En primer plano (foreground):** para que el reparto siga aunque el operador salga de la app. Un servicio en segundo plano común puede ser detenido por el sistema en cualquier momento. A cambio, Android exige mostrar una notificación fija mientras corre, que indica cuántos repartos hay en curso.
- **Tipo `dataSync`:** desde Android 14 todo servicio en primer plano declara un tipo. Este solo actualiza datos de la app (el estado de los pedidos), sin ubicación, cámara ni otro recurso con un tipo propio.
- **`START_NOT_STICKY`:** los pedidos viven solo en memoria. Si el sistema mata el proceso se pierden los pedidos y los repartos pendientes, así que no tiene sentido que Android reinicie el servicio.
- **Dependencias desde la Application:** Android crea el servicio con su constructor vacío, así que no puede recibir dependencias por constructor. Igual que las Activities, toma `PedidoService` del contenedor de `PizzeriaApplication`.
- **Id de la notificación fija:** es `Int.MAX_VALUE`. Las notificaciones de cada pedido usan el id del pedido (1 a 100, y desde 1001 los combinados), así que nunca se repiten con la fija. La fija es silenciosa y se actualiza con `startForeground`, que no depende del permiso de notificaciones.
- Al tocar la notificación de un pedido se abre ese pedido con el enlace `pizzeria://pedido/{id}`. Si en API 33+ falta el permiso de notificaciones, no se publican, pero el reparto se completa igual.
- Las esperas corren en un scope propio con `Dispatchers.Main`: `delay` no bloquea el hilo, y los cambios de estado se hacen en el hilo principal, igual que desde la interfaz. El scope se cancela en `onDestroy`.
- **Canal de importancia alta:** para que los avisos de pedido floten sobre la pantalla (heads-up) y el operador los vea aunque esté en otra app. Un canal ya creado conserva su importancia, así que para ver este cambio en un equipo donde el canal ya existía hay que desinstalar y reinstalar la app.

### PedidosProvider

- Content Provider que comparte los pedidos del día con otras apps de la pizzería. Responde `content://cl.duoc.pmy2201.pizzeria.provider/pedidos` (todos) y `/pedidos/{id}` (uno; cursor vacío si no existe).
- **Solo lectura:** `insert`, `update` y `delete` lanzan `UnsupportedOperationException`. Los pedidos se crean y cambian solo con los servicios de la app, que aplican las reglas de negocio.
- **Permiso `signature`:** está exportado con el permiso de lectura `LEER_PEDIDOS`, de nivel `signature`, porque entrega teléfonos de clientes. Solo lo obtienen las apps firmadas con la misma llave que esta. No entrega el correo.
- **Creado antes que la Application:** Android crea los providers antes de llamar a `PizzeriaApplication.onCreate`. Por eso `onCreate` del provider retorna `true` sin tocar el contenedor, y el contenedor se obtiene recién en `query`.
- **Contrato:** `ContratoPedidos` reúne lo que necesita una app externa: autoridad, `CONTENT_URI`, columnas (`_id`, `cliente`, `telefono`, `direccion_entrega`, `estado`, `total`), tipos MIME y el permiso. Los valores van sin formato para que la otra app los procese: el estado es el nombre del enum (por ejemplo `EN_CAMINO`) y el total es un número, no `$11.990`.
- `selection`, `selectionArgs` y `sortOrder` se ignoran: los pedidos se entregan completos y en orden de registro. Las columnas pedidas se validan antes de leer los pedidos, para que una columna inexistente falle siempre, aunque no haya filas.

### ReceptorConexion y MonitorConexion

- `ReceptorConexion` es el Broadcast Receiver: con cada cambio de red decide si hay Wi-Fi y si hay datos móviles, y lo clasifica con `clasificarConexion` en `WIFI`, `DATOS_MOVILES` o `SIN_CONEXION`.
- `MonitorConexion` lo registra y muestra el aviso con un Toast: con Wi-Fi, la cantidad de pedidos del día; con datos móviles o sin conexión, el aviso que corresponde. Solo avisa cuando el tipo cambia, así un mismo cambio que llega por varias acciones o a varios receptores no se repite.
- **Registro dinámico:** desde Android 7, `CONNECTIVITY_ACTION` ya no llega a los receptores declarados en el manifest, solo a los registrados con `registerReceiver`. `MonitorConexion` es un callback del ciclo de vida de las Activities, registrado en la Application: cada Activity registra su receptor al hacerse visible (`onActivityStarted`) y lo quita al dejar de verse (`onActivityStopped`). Así la app escucha la red solo cuando hay una pantalla donde mostrar el aviso. Se registra como no exportado: otras apps no pueden enviarle broadcasts, pero los del sistema sí llegan.
- **Broadcast inicial:** las acciones son sticky, y Android las entrega apenas se registra el receptor, con el estado actual. Eso no es un cambio, y como cada Activity registra su receptor al hacerse visible, avisarlo repetiría el mismo mensaje en cada pantalla. Por eso se ignora (`isInitialStickyBroadcast`).
- **Tres acciones**, porque ninguna basta sola:
  - `CONNECTIVITY_ACTION`: cualquier cambio de la red activa, en las versiones que aún la entregan. En Android 17 (API 37) ya no llega.
  - `WIFI_STATE_CHANGED_ACTION`: el Wi-Fi se enciende o se apaga.
  - `NETWORK_STATE_CHANGED_ACTION`: el Wi-Fi se conecta o se desconecta de una red. Hace falta porque, al encenderlo, la conexión llega después del encendido.
- **Lectura desde el intent:** las acciones de Wi-Fi se resuelven con los datos del propio intent, no con la red activa, por una carrera de tiempos. Al encender el Wi-Fi, `NETWORK_STATE_CHANGED_ACTION` llega antes de que el sistema cambie la red activa, que en ese momento sigue siendo la de datos móviles. En API 37 tampoco llega después `CONNECTIVITY_ACTION` que lo corrija, así que leer la red activa dejaría el aviso pegado en datos móviles.
- Los datos móviles se deciden igual en todos los casos: si alguna red disponible tiene transporte celular.
- `NetworkInfo`, `CONNECTIVITY_ACTION` y `allNetworks` están deprecados, pero siguen funcionando y son la forma de leer estos datos desde un broadcast. La alternativa a futuro es `NetworkCallback` (ver Mejoras futuras).

## Intents

### Explícitos

- Navegar entre secciones usa intents explícitos, que nombran la Activity de destino. Todos están en `abrirPantalla` (`Navegacion.kt`), el único lugar que crea intents explícitos entre secciones.
- Cada sección se asocia con su Activity en un solo `when` exhaustivo: si se agrega una `Pantalla`, el compilador obliga a indicar su Activity.
- Las pantallas no conocen las Activities: solo avisan a qué sección ir con `onNavegar`.

### Implícito

- Compartir un pedido usa un intent implícito (`compartirTexto`, en `Compartir.kt`): `ACTION_SEND` de tipo `text/plain`, con el texto en `EXTRA_TEXT` y la primera línea (el título con el número del pedido) como asunto en `EXTRA_SUBJECT`.
- No nombra quién lo atiende: Android busca las apps instaladas que aceptan texto (correo, mensajería, notas). Se envuelve en `Intent.createChooser` para que el operador elija la app cada vez.
- No hace falta revisar antes con `resolveActivity`: lo que se lanza es el selector, que es parte del sistema y siempre existe. Si ninguna app acepta el envío, el mismo selector lo informa.
- El texto lo arma `textoCompartirPedido` en `:ui`, con los textos de `strings.xml`. No incluye el teléfono ni el correo del cliente, porque sale de la app.
- Desde Android 10, el selector del sistema ignora el título que se le pasa ("Compartir pedido con"), así que en el Pixel 4 no se ve.

### Intent filter

- `PedidosActivity` declara un intent filter con la acción `VIEW`, las categorías `DEFAULT` y `BROWSABLE`, y los datos `pizzeria://pedido`. Así un enlace `pizzeria://pedido/{id}` abre la app en Pedidos con ese pedido destacado.
- **Por qué está exportada:** para recibir el enlace desde otras apps (y desde adb). Las demás secciones no lo necesitan.
- El id se lee con `idPedidoDesdeEnlace` (`:util`), que usa `java.net.URI` porque ese módulo no depende de Android. Solo acepta un entero mayor que 0 en un único segmento. `PedidosViewModel.destacar` destaca el pedido o, si no existe o el enlace no es válido, publica "Pedido no encontrado".
- El intent se revisa en dos lugares:
  - `onCreate`, solo si `savedInstanceState` es null: al girar, la Activity se recrea con el mismo intent, y el pedido destacado ya está en el ViewModel. Así no se repite el mensaje.
  - `onNewIntent`, cuando la Activity ya existe y recibe otro intent. `setIntent` lo guarda como el actual.
- Los intents de la navegación interna no tienen acción `VIEW`, así que no destacan nada.
- Las notificaciones de `EntregaService` usan el mismo enlace, con el paquete de la app, para que se resuelva solo dentro de ella.

## Decisiones técnicas

- Separamos el proyecto en `:app`, `:ui`, `:data` y `:util`. `:data` y `:util` son librerías Kotlin JVM sin nada de Android. Así la lógica no depende de la pantalla, se puede reutilizar (por ejemplo, en el proyecto de consola) y sus pruebas corren rápido en el computador. Mantuvimos los nombres de paquete al mover los archivos.
- Usamos coroutines para la carga y para las esperas del reparto. Leer los CSV es entrada/salida y puede tardar, así que se hace en `Dispatchers.IO` sin bloquear la pantalla. En `MainViewModel` el dispatcher se recibe por parámetro para poder cambiarlo en las pruebas.
- Registrar, avanzar y cancelar pedidos trabaja con datos en memoria, así que lo hacemos en el hilo principal, también desde `EntregaService`.
- Los ViewModels exponen `LiveData` de solo lectura (con `MutableLiveData` privados o convertidos desde los repositorios con `asLiveData`), y Compose los observa con `observeAsState`. Cuando un valor cambia, la pantalla se vuelve a dibujar.
- Los ViewModels sobreviven a la rotación, así que el último resultado del formulario, el pedido destacado y el mensaje pendiente no se pierden al girar. Los clientes, pedidos, inventario y repartidores del día tampoco, porque están en repositorios que viven en la Application (ver Arquitectura MVVM).
- Los CSV se leen desde los assets en `ContenedorDependencias`, que `PizzeriaApplication` crea con `applicationContext.assets`. El `LectorCsv` queda guardado dentro de los repositorios, que viven tanto como la app; si usáramos los assets de una Activity, quedaría retenida la Activity anterior después de una rotación.
- Usamos un tema propio, la paleta "albahaca y masa", sin color dinámico ni modo oscuro. Así la app y sus estados (disponible, no disponible, seleccionada) se ven igual en todos los equipos, sin depender del fondo de pantalla ni del modo del sistema.
- El formulario tiene dos pasos: primero validamos los datos del cliente y después se eligen las pizzas. Lo escrito, las pizzas elegidas y el paso actual se guardan con `rememberSaveable`, así que se conservan al girar la pantalla.

## Carga, navegación y animaciones

### Carga en dos etapas

- La carga inicial pasa por las etapas de `EtapaCarga`: `CARGANDO_DATOS` (lectura de productos, inventario y repartidores), `GENERANDO_RESUMEN` y `LISTA`. `MainViewModel` la expone en `etapaCarga`, e `IndicadorCarga` muestra el mensaje de cada etapa con `mensajeDe`.
- Solo Inicio muestra la carga. Las rutas de las demás secciones pasan `LISTA` a `MarcoPantalla`, porque los datos ya los carga la Application (ver Carga desde la Application).
- Hoy `GENERANDO_RESUMEN` solo mantiene su duración mínima: el resumen y la disponibilidad no se calculan en la carga, sino que salen solos de los repositorios (ver Arquitectura MVVM).
- Cada etapa queda visible al menos `duracionMinimaEtapaMillis` (1 segundo por defecto). Con CSV chicos la carga termina casi al instante, y sin ese mínimo el indicador aparecería y desaparecería como un parpadeo.
- La espera no se suma al trabajo, sino que corre en paralelo: el trabajo se lanza con `async` en el dispatcher de carga, se espera con `delay` en el scope del ViewModel y después se hace `await`. Si el trabajo tarda más que el mínimo, no se agrega espera.
- La duración es un parámetro del constructor para que las pruebas la controlen. `MainViewModelTest` usa `advanceTimeBy` y `runCurrent` para comprobar cada cambio de etapa sin esperar tiempo real.
- Mientras la etapa no es `LISTA`, Inicio muestra el indicador en vez del contenido y el menú queda deshabilitado.

### Navegación

- Cada sección es una Activity y se abre con un intent explícito desde `abrirPantalla` (ver Componentes de Android e Intents). El enum `Pantalla` (`INICIO`, `NUEVO_PEDIDO`, `PEDIDOS`, `CLIENTES`, `REPARTIDORES`, `PRODUCTOS`) solo identifica la sección: ya no se guarda en un ViewModel.
- Fuera de Inicio, la barra muestra una flecha que vuelve a Inicio. El botón Atrás del sistema hace lo mismo con `BackHandler`, en `MarcoPantalla`. En Inicio, Atrás cierra la app.
- El estado de cada sección (por ejemplo, el borrador del formulario) se conserva porque su Activity sigue viva detrás y `FLAG_ACTIVITY_REORDER_TO_FRONT` la trae de vuelta en vez de crear otra. Si Android cierra el proceso en segundo plano, los datos en memoria se pierden.
- No usamos Navigation Compose: con una Activity por sección, cada una muestra una sola ruta.

### Menú y accesos directos

- El menú ⋮ de la barra es un `DropdownMenu` con un `DropdownMenuItem` por sección, cada uno con su ícono (`leadingIcon`). Al elegir una opción, el menú se cierra y se abre esa sección.
- `opcionesMenu` (`OpcionesMenu.kt`) es la única fuente de títulos e íconos: la usan el menú, el título de la barra (`tituloDe`) y los botones de Inicio (`accesosDirectos`, que excluye Inicio). Así no se repiten textos ni íconos.
- Los botones de Inicio se arman con filas de 2, porque son pocas opciones fijas. Los de una misma fila quedan del mismo alto aunque un título ocupe más líneas. El ícono de cada botón es decorativo (sin descripción), porque el título ya está escrito al lado.

### Animaciones

- `MarcoPantalla` apila en un `Box` el indicador y el contenido de la sección, cada uno en su propio `AnimatedVisibility` con `fadeIn` y `fadeOut` de 400 ms (`DURACION_FADE_MILLIS`).
- La entrada espera a que termine la salida: `fadeIn` usa `delayMillis = DURACION_FADE_MILLIS`. Al terminar la carga, primero se desvanece el indicador y después aparece Inicio. Así nunca se ven dos vistas superpuestas.
- Elegimos 400 ms porque es lo bastante largo para que se note la transición y lo bastante corto para no demorar al operador.
- Durante el fade-out del indicador la etapa ya es `LISTA` y `mensajeDe` retorna `null`. Por eso `IndicadorCarga` recuerda el último mensaje y lo sigue mostrando, para que el texto se desvanezca junto con la rueda.

### Módulos :ui y :app

- `:ui` es una librería Android (`com.android.library`) con Compose. Tiene tres paquetes:
  - `cl.duoc.pmy2201.pizzeria.ui.view`: pantallas, `MarcoPantalla`, `Rutas.kt`, `opcionesMenu` e `IndicadorCarga`.
  - `cl.duoc.pmy2201.pizzeria.ui.viewmodel`: los cuatro ViewModels, `RepartidorEnVista`, `EtapaCarga` y `Pantalla`.
  - `cl.duoc.pmy2201.pizzeria.ui.theme`: el tema.
- `strings.xml` de `:ui` tiene todos los textos de la interfaz, también los de las notificaciones y los avisos de red que usa `:app`. Sus pruebas unitarias están en `ui/src/test` y las instrumentadas en `ui/src/androidTest`.
- Su namespace es `cl.duoc.pmy2201.pizzeria.ui`, así que su clase de recursos es `cl.duoc.pmy2201.pizzeria.ui.R`. En `:app` se importa como `UiR` cuando el archivo también usa la `R` de `:app`.
- `:app` tiene `PizzeriaApplication`, `ContenedorDependencias`, las Activities, `Navegacion.kt`, `Compartir.kt`, `FabricasViewModel.kt`, `EntregaService`, `PedidosProvider` con `ContratoPedidos`, `ReceptorConexion`, `MonitorConexion` y `TipoConexion`, el manifest, los CSV en `assets`, los íconos (también el de las notificaciones) y los recursos XML que usa el manifest: `strings.xml` con `app_name` y la etiqueta y descripción del permiso del Provider, `themes.xml` con el tema de la ventana, y `backup_rules.xml` y `data_extraction_rules.xml` con las reglas de respaldo.
- `:ui` declara sus dependencias con `implementation`, que no las expone a quien usa el módulo. Por eso `:app` declara lo que usa directamente:
  - activity-compose: `ComponentActivity`, `setContent`, `viewModels` y el pedido de permisos.
  - core-ktx: `NotificationCompat`, `NotificationManagerCompat`, `ServiceCompat`, `ContextCompat` e `IntentCompat`.
  - lifecycle-viewmodel-ktx: `ViewModel`, `viewModelFactory` e `initializer`.
  - El BOM de Compose y compose-ui: `:app` aplica el plugin de Compose y `setContent` recibe un contenido `@Composable`.

## Interfaz

- **Inicio adaptable:** `PantallaInicio` usa `BoxWithConstraints`. Con 600 dp de ancho o más, o cuando el espacio es más ancho que alto, muestra dos columnas: a la izquierda el logo y el lema, a la derecha el resumen, los botones y los avisos. En los demás casos usa una sola columna. 600 dp es el corte de Material entre ancho "compacto" y "mediano"; la segunda condición cubre los teléfonos chicos en horizontal, como el Small Phone, cuyo ancho útil queda bajo 600 dp pero con muy poco alto.
- **Color de error:** el tema usa como color de error el rojo del logo de La Nonna (`RojoNonna`), para que los errores y los estados cancelados combinen con la marca.
- **Validación en tiempo real:** cada campo del cliente queda "tocado" cuando pierde el foco por primera vez, y todos al tocar "Continuar". Un campo tocado muestra su error mientras su valor sea inválido, recalculado en cada cambio con `validarCliente`, así el error aparece o desaparece sin esperar a "Continuar". Antes de tocarlo no se marca error, para no mostrarlo al escribir la primera letra. Las reglas no se repiten en la pantalla: siempre se consulta al ViewModel, que las delega a `RegistroPedidoService`.
- **Listas con `items` y `key`:** Pedidos y Repartidores usan `LazyColumn` con `items` y una clave por elemento (el id del pedido o del repartidor). Así Compose reconoce cada tarjeta aunque la lista cambie y solo vuelve a dibujar la que cambió. En Pedidos, la lista se desplaza con animación hasta el pedido destacado.
- **Pedidos:** cada tarjeta muestra los botones que admite su estado. Cancelar pide confirmación en un diálogo, que indica si los ingredientes vuelven o no al inventario y se conserva al girar. Los cambios que no se aplican ("No hay repartidores disponibles", "El pedido ya no admite ese cambio", "Pedido no encontrado") se muestran en un Snackbar.

## Manejo de errores

Evitamos que un dato mal escrito o un CSV con problemas cierre la app. Para eso usamos tres formas:

- Validaciones que no lanzan excepciones. Las funciones de `util/.../util/Validaciones.kt` retornan `false` o `null` cuando el dato no sirve: `esNombreValido`, `esDireccionValida`, `esCorreoValido` y `esCantidadValida` retornan `false`, y `normalizarTelefono` retorna `null`. `RegistroPedidoService` junta todos los campos inválidos en un `Set<CampoPedido>` y la pantalla muestra el error bajo cada campo.
- Errores de carga que se acumulan. `LectorCsv` no lanza excepciones: si un archivo no existe o no se puede leer, retorna un `ResultadoLectura` con las filas que pudo leer y una lista de errores. Los repositorios CSV agregan a esa lista las filas inválidas, repetidas o sin receta, y siguen con el resto. `MainViewModel` junta los errores de productos, inventario y repartidores, y la pantalla de Inicio los muestra en Avisos de carga.
- Resultados como sealed classes. Registrar o cambiar un pedido no lanza excepciones; retorna un resultado que la pantalla revisa con `when`:
  - `ResultadoSolicitud` (`service/ResultadoSolicitud.kt`): `DatosInvalidos`, `Registrado`, `SinStock` y `SinCapacidad`.
  - `ResultadoRegistro` (`service/ResultadoRegistro.kt`): `Registrado`, `Rechazado` y `SinCapacidad`.
  - `ResultadoVerificacion` (`service/ResultadoVerificacion.kt`): `Disponible` e `Insuficiente`, con los ingredientes que faltan.
  - `ResultadoCambioEstado` (`service/ResultadoCambioEstado.kt`): `Actualizado`, `SinRepartidor`, `NoPermitido` y `NoEncontrado`.

Las excepciones quedan solo para errores de programación, por ejemplo combinar pedidos de clientes distintos o descontar más stock del que hay. En esos casos usamos `require`.

## Reglas de negocio agregadas o ajustadas

Estas reglas no vienen de la pauta. Las agregamos para que el flujo de la pantalla tenga sentido.

- Igualdad de Cliente sin correo: dos clientes son el mismo si tienen el mismo nombre y el mismo correo. Si no tienen correo, se comparan por nombre y teléfono normalizado (`+56 9 3171 7552` y `931717552` son el mismo teléfono).
- Un cliente nuevo queda registrado aunque su pedido no se registre por falta de stock o de capacidad, y el mensaje lo dice.
- Mostramos "Cliente frecuente" cuando el cliente ya tenía al menos un pedido registrado en el día.
- Cada pedido guarda su propia dirección de entrega, y el cliente conserva la de su registro. Dos pedidos solo se pueden combinar (`+`) si tienen la misma dirección de entrega, sin distinguir mayúsculas ni espacios en los extremos.
- Una pizza está disponible si el inventario alcanza para preparar al menos 1 unidad. Lo recalculamos cada vez que cambia el inventario.
- Un pedido puede tener varias pizzas. Cada pizza lleva de 1 a 100 unidades, y el total del pedido también debe estar entre 1 y 100.
- **Estados:** Recepcionado → En preparación → En camino → Entregado. Se avanza de a un estado. Además hay dos estados finales de cancelación: Cancelado en recepción y Cancelado en preparación.
- **Cancelación:** solo en Recepcionado (los ingredientes vuelven al inventario, porque todavía no se usaron) o en En preparación (no vuelven, porque ya se usaron). Desde En camino no se puede cancelar.
- **Repartidor:** se asigna al pasar a En camino, y es el disponible más cercano. Si no hay ninguno, el pedido no avanza y la pantalla muestra "Esperando repartidor". Al entregarse el pedido, el repartidor vuelve a quedar disponible.
- **Cancelados y capacidad:** los pedidos cancelados siguen guardados, así que siguen contando para el límite de 100 pedidos por día.

## Adaptaciones para Android

- SDK mínimo API 23: la versión de Android Studio que usamos no ofrece API 21 en la plantilla Empty Activity (la lista empieza en API 23). Las instrucciones permiten "API 21 o superior", así que elegimos la mínima disponible.
- Core library desugaring: lo activamos porque `java.time.LocalDate` (fechas de la promoción) solo existe desde API 26.
- CSV en assets: `LectorCsv` recibe por parámetro cómo abrir cada archivo. La app lee desde assets y las pruebas de `:data` desde el classpath. Los recursos de prueba de `:data` se configuran en `data/build.gradle.kts`, apuntando a `app/src/main/assets`.
- FormatoMoneda: usamos `Locale.forLanguageTag("es-CL")` en lugar de `Locale.of`, que solo existe desde API 36.
- Dependencias agregadas: `kotlin-reflect` (anotación `@Promocionable` y análisis de clases) y `kotlin-test-junit` (pruebas).
- Textos de la pantalla: están en `res/values/strings.xml` del módulo `:ui`.

## Limitaciones

- Los datos están solo en memoria. Eso también vale para el Provider y los repartos: si el proceso arrancó solo para atender una consulta, el Provider entrega la lista vacía, y si el sistema cierra el proceso, los repartos pendientes se pierden y no se reanudan.
- La promoción depende de la fecha del equipo.
- Las recetas se asocian a cada pizza por nombre exacto.
- Un cliente que una vez da correo y otra no queda registrado dos veces.
- Dos personas con el mismo nombre y teléfono, sin correo, cuentan como el mismo cliente.
- Los teléfonos internacionales solo aceptan códigos de país de 2 dígitos.
- El cliente conserva la dirección de su primer registro.
- `ClienteRepositoryEnMemoria` no está pensado para usarse desde varios hilos: revisar si un cliente existe y agregarlo no es una operación atómica. Hoy no es un problema porque todo registro ocurre en el hilo principal.
- La capacidad de 100 pedidos está en dos lugares: en `PedidoService.CAPACIDAD_PEDIDOS_DIA` y como tamaño del arreglo de `PedidoRepositoryEnMemoria`. Se mantienen iguales porque el repositorio se crea en un solo lugar, `ContenedorDependencias`, con esa misma constante.
- En Android 17, con el Wi-Fi apagado, cambiar solo los datos móviles no genera aviso: no llega `CONNECTIVITY_ACTION` y ninguna de las acciones de Wi-Fi se emite.
- Desde Android 10 el selector para compartir no muestra su título ("Compartir pedido con").
- El permiso del Provider es `signature`: solo pueden leerlo las apps firmadas con la misma llave. Una app de otro desarrollador, o adb, recibe `Permission Denial`.
- Si la app estaba cerrada, un enlace `pizzeria://pedido/{id}` no puede destacar el pedido: al abrirse no hay pedidos en memoria y se muestra "Pedido no encontrado".

## Mejoras futuras

- Guardar los datos.
- Un botón para descartar el borrador del pedido.
- Más contenido en Inicio, por ejemplo los pedidos en curso agrupados por estado.
- Buscar clientes por teléfono con autocompletado.
- Direcciones guardadas por cliente, con opción de agregar una nueva.
- Pantalla de inventario (stock y reabastecimiento).
- Cancelación con cobro, por ejemplo cuando los ingredientes ya se usaron.
- Distancia de entrega calculada según la dirección, en vez de la distancia fija del CSV.
- `ConnectivityManager.NetworkCallback` en vez de broadcasts para seguir los cambios de red.
- Login y roles.
- GPS de repartidores.
- Bebidas e ingredientes adicionales.
- Tamaños de pizza.
- Modo oscuro.
