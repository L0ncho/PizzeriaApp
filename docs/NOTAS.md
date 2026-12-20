# Notas del proyecto

Detalles técnicos de La Nonna tal como está hoy, organizados por tema: dependencias, arquitectura, sesión y seguridad, persistencia, componentes de Android, notificaciones, interfaz y animaciones, manejo de errores, optimización, reglas de negocio, adaptaciones para Android, limitaciones y mejoras futuras. Lo que se hizo en cada semana está en `docs/HISTORIAL.md`.

## Dependencias

Declaramos las dependencias en `gradle/libs.versions.toml` y las usamos como `libs.*` en cada `build.gradle.kts`, con las versiones en un solo archivo.

| Artefacto | Versión | Módulo | Para qué la usamos |
|-----------|---------|--------|--------------------|
| `androidx.compose:compose-bom` | 2026.02.01 | `:app`, `:ui` (también en las pruebas de interfaz) | Fija las versiones de las librerías de Compose que dicen "BOM de Compose". |
| `androidx.compose.ui:ui` | BOM de Compose | `:app`, `:ui` | Base de Compose: `Modifier`, diseño y dibujo. En `:app`, para el contenido `@Composable` de `setContent`. |
| `androidx.compose.ui:ui-graphics` | BOM de Compose | `:ui` | `Color` y lo relacionado con el dibujo. |
| `androidx.compose.ui:ui-tooling-preview` | BOM de Compose | `:ui` | La anotación `@Preview`. |
| `androidx.compose.ui:ui-tooling` | BOM de Compose | `:ui` (solo debug) | Mostrar las vistas previas en Android Studio. |
| `androidx.compose.material3:material3` | BOM de Compose | `:ui` | Componentes de Material 3: `Scaffold`, `TopAppBar`, `Card`, `Button`, `FilterChip`, `OutlinedTextField` y el resto. |
| `androidx.compose.material:material-icons-core` | BOM de Compose | `:ui` | Íconos del menú, de los accesos directos, de la búsqueda y de la flecha atrás. |
| `androidx.compose.runtime:runtime-livedata` | BOM de Compose | `:ui` | `observeAsState`, para observar los `LiveData` desde `Rutas.kt`. |
| `androidx.activity:activity-compose` | 1.8.0 | `:app`, `:ui` | En `:app`, `ComponentActivity`, `setContent`, `viewModels` y el pedido de permisos; en `:ui`, `BackHandler`. |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.11.0 | `:ui` | Ciclo de vida. |
| `androidx.lifecycle:lifecycle-viewmodel-ktx` | 2.11.0 | `:ui`, `:app` | En `:ui`, `ViewModel` y `viewModelScope`; en `:app`, `viewModelFactory` e `initializer` para crear los ViewModels con sus dependencias. |
| `androidx.lifecycle:lifecycle-livedata-ktx` | 2.11.0 | `:ui` | `LiveData`, `MutableLiveData` y `asLiveData`. |
| `androidx.core:core-ktx` | 1.17.0 | `:app` | `NotificationCompat`, `NotificationManagerCompat` y `NotificationChannelCompat`; `ServiceCompat` para el servicio en primer plano; `ContextCompat` e `IntentCompat` para iniciar el servicio, revisar permisos, registrar el receptor y leer extras. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.11.0 | `:data` (con `api`) | `StateFlow` y `MutableStateFlow` en los repositorios. Va con `api` porque las interfaces de los repositorios exponen `StateFlow`. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 | `:ui` | El dispatcher principal de Android que usa `viewModelScope`. |
| `org.jetbrains.kotlin:kotlin-reflect` | Versión de Kotlin (2.2.10) | `:data`, `:util` | La anotación `@Promocionable` y `AnalizadorClases`. |
| `com.android.tools:desugar_jdk_libs` | 2.1.5 | `:app`, `:ui` | Core library desugaring, para usar `java.time` con `minSdk` 23. |
| `junit:junit` | 4.13.2 | `:app`, `:ui`, `:data`, `:util` (pruebas) | JUnit 4. |
| `org.jetbrains.kotlin:kotlin-test-junit` | Versión de Kotlin (2.2.10) | `:app`, `:ui`, `:data`, `:util` (pruebas) | `kotlin.test` sobre JUnit 4. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | `:ui` (pruebas) | `StandardTestDispatcher`, `runTest`, `advanceTimeBy` y `Dispatchers.setMain`. |
| `androidx.arch.core:core-testing` | 2.2.0 | `:ui` (pruebas) | `InstantTaskExecutorRule`, para que los `LiveData` se actualicen al instante en las pruebas. |
| `androidx.compose.ui:ui-test-junit4` | BOM de Compose | `:app`, `:ui` (pruebas de interfaz) | `createComposeRule` y las búsquedas, clics y desplazamientos en el emulador. |
| `androidx.compose.ui:ui-test-manifest` | BOM de Compose | `:ui` (solo debug) | La Activity vacía donde `createComposeRule` dibuja cada prueba. |
| `androidx.test.espresso:espresso-core` | 3.7.0 | `:app`, `:ui` (pruebas de interfaz) | Base de las pruebas en el emulador. Las versiones anteriores fallaban en Android 15 o superior al buscar `InputManager.getInstance`. |
| `androidx.test.espresso:espresso-intents` | 3.7.0 | `:app` (pruebas de interfaz) | Capturar y responder intents, para revisar la navegación y el intent de compartir sin abrir el destino. |
| `androidx.test.ext:junit` | 1.3.0 | `:app`, `:ui` (pruebas de interfaz) | Correr JUnit 4 en el emulador. |
| Plugin `com.android.application` | Versión de AGP (9.5.1) | `:app` | Compilar `:app` como aplicación Android. |
| Plugin `com.android.library` | Versión de AGP (9.5.1) | `:ui` | Compilar `:ui` como librería Android. |
| Plugin `org.jetbrains.kotlin.jvm` | Versión de Kotlin (2.2.10) | `:data`, `:util` | Compilar estos módulos como librerías Kotlin JVM, sin Android. |
| Plugin `org.jetbrains.kotlin.plugin.compose` | Versión de Kotlin (2.2.10) | `:app`, `:ui` | Compilador de Compose. |

## Arquitectura

### Módulos

- `:util`: funciones generales: validaciones (también contraseña, correo corporativo y `normalizarBusqueda`), formatos de moneda, teléfono, distancia y hora, lectura del enlace de pedido, `HashContrasena` y `AnalizadorClases`. Librería Kotlin JVM que no usa ningún otro módulo.
- `:data`: el Model. Entidades (`model`), repositorios (`data`) y reglas de negocio (`service`). Librería Kotlin JVM; usa solo `:util`.
- `:ui`: librería Android con Compose. Pantallas (`ui.view`), ViewModels (`ui.viewmodel`), tema (`ui.theme`) y todos los textos en `res/values/strings.xml`. Usa `:data` y `:util`.
- `:app`: la aplicación. `PizzeriaApplication`, `ContenedorDependencias`, las Activities, `Navegacion.kt`, `FabricasViewModel.kt`, `CuentaRepositoryPreferencias`, `EntregaService`, `PedidosProvider`, `ReceptorConexion`, las notificaciones, el manifest, los CSV en `assets` y los recursos XML.
- `:data` y `:util` no usan nada de Android: su lógica no depende de la pantalla y sus pruebas corren rápido en el computador. Cuando una implementación necesita Android (las cuentas en `SharedPreferences`), su interfaz va en `:data` y la implementación en `:app`.

### Capas MVVM

| Capa | Clases | Responsabilidad |
|------|--------|-----------------|
| Model | Entidades (`Cliente`, `Producto` y sus subclases, `Pedido` con su historial de `CambioEstado`, `ItemPedido` con `TamanoPizza`, `Repartidor`, `Cuenta`, `Rol`, `CalculoTotales` y otras); repositorios con interfaz (`ProductoRepository`, `InventarioRepository`, `RepartidorRepository`, `ClienteRepository`, `PedidoRepository`, `SesionRepository`, `CuentaRepository`); servicios (`ClienteService`, `GestionClientesService`, `InventarioService`, `PedidoService`, `AsignacionRepartidorService`, `RegistroPedidoService`, `AutenticacionService`, `CargaDatosService`) | Los repositorios guardan y entregan los datos; los servicios aplican las reglas de negocio. No sabe nada de Android. |
| ViewModel | Los nueve ViewModels de `ui.viewmodel`, sus estados (`EstadoFormulario`, `EstadoClientes`, `EstadoLogin`, `EstadoCrearCuenta`, `EstadoRecuperacion`), `RepartidorEnVista` y los enums `EtapaCarga` y `Pantalla` | Estado y eventos de presentación. Exponen `LiveData` y delegan las reglas a los servicios. Sin referencias a la interfaz. |
| View | Pantallas de `ui.view`, `MarcoPantalla` y las rutas de `Rutas.kt` | Muestran el estado que reciben y avisan los eventos. Cada ruta conecta una pantalla con su ViewModel. |
| Inyección y Activities | `PizzeriaApplication`, `ContenedorDependencias`, `FabricasViewModel.kt` y las Activities | `ContenedorDependencias` crea una sola instancia de cada repositorio y servicio; cada Activity crea solo los ViewModels que usa. |

### ViewModels

- `MainViewModel`: Inicio, la carga inicial en dos etapas con duración mínima y el resumen del día.
- `RegistroViewModel`: el formulario de Nuevo pedido, en dos pasos (datos del cliente y pizzas), con tamaño y preferencias de entrega.
- `ConsultaViewModel`: Productos (con filtro por tipo) y Repartidores. Para Repartidores arma `RepartidorEnVista`, cada repartidor con el pedido En camino que lleva, porque el repartidor no guarda qué pedido lleva: eso sale de `PedidoService.pedidoEnRepartoDe`.
- `ClientesViewModel`: Clientes, con búsqueda, filtro, orden, formulario para crear o editar y eliminación con confirmación.
- `PedidosViewModel`: Pedidos, con filtro y búsqueda; avanza, cancela y elimina, destaca un pedido de un enlace o notificación y publica el reparto por iniciar.
- `LoginViewModel`: configuración inicial del administrador e ingreso.
- `CrearCuentaViewModel`: registro de clientes.
- `RecuperacionViewModel`: pedir el código y restablecer la contraseña.
- `MisPedidosViewModel`: los pedidos del cliente de la sesión, separados en curso y anteriores.

**El estado de cada formulario vive en su ViewModel**, como un único estado inmutable (`EstadoFormulario`, `EstadoClientes` y los de cuenta) con una función por evento. La vista solo lo muestra y avisa; así lo escrito sobrevive a la rotación y a ir a otra sección y volver. En la vista queda solo el estado visual: el diálogo abierto, el detalle desplegado de una tarjeta o si se muestra la contraseña.

### CargaDatosService

- Carga productos, inventario y repartidores y retorna sus errores de carga. La usan `PizzeriaApplication`, al iniciar, en segundo plano, y `MainViewModel`, para mostrar las etapas de Inicio.
- La Application carga porque la app puede abrirse sin pasar por Inicio: el cliente nunca lo ve, y un enlace o una sección restaurada abren otra Activity.
- No hay doble lectura: los repositorios CSV están vacíos hasta `cargar()`, que es `@Synchronized` y no vuelve a leer los archivos.

### Flujo de datos

1. Los repositorios guardan los datos en un `MutableStateFlow` privado y los exponen como `StateFlow` de solo lectura. Son la única fuente de verdad.
2. Los ViewModels los convierten con `asLiveData`, o los recolectan y recalculan su estado (por ejemplo, la lista filtrada de Pedidos). Para combinar fuentes usan `combine`: productos e inventario para la disponibilidad, repartidores y pedidos para `RepartidorEnVista`, clientes y pedidos para la marca de frecuente.
3. Las rutas de `Rutas.kt` los observan con `observeAsState`.

Todos los ViewModels reciben los mismos repositorios, así que un cambio se ve en todas las pantallas sin que un ViewModel avise a otro: un pedido registrado en Nuevo pedido aparece en Inicio, Pedidos, Clientes y en Mis pedidos del cliente, y una entrega que hace `EntregaService` llega igual a todas.

### Inmutabilidad de Pedido y Repartidor

- `Pedido` y `Repartidor` no se modifican después de creados. Cada cambio (estado, historial, repartidor, disponibilidad) crea una copia con `copiar`, y el repositorio reemplaza la anterior.
- **Por qué:** un `StateFlow` solo emite cuando el valor nuevo es distinto del anterior. Si se modificara el mismo objeto dentro de la lista, la lista "nueva" sería igual a la anterior, el `StateFlow` no emitiría y las pantallas no se actualizarían.
- El repartidor guardado en un pedido es una foto de quién lo lleva o lo entregó; su disponibilidad vigente se lee del repositorio de repartidores.

### ClienteRepositoryEnMemoria.reemplazar publica dos veces

- Dos clientes son iguales si tienen el mismo nombre y correo (o, sin correo, el mismo nombre y teléfono). Si al editar solo cambia la dirección o las preferencias, el cliente nuevo es "igual" al anterior, y la lista con el reemplazo también: el `StateFlow` no emitiría y Clientes mostraría los datos viejos.
- Por eso `reemplazar` publica primero la lista sin el cliente anterior y después la lista con el nuevo en la misma posición. Las dos publicaciones son distintas de la anterior, y los observadores reciben la última.

### Decisiones

- **`StateFlow` en los repositorios y `LiveData` en los ViewModels.** `:data` no puede usar `LiveData`, que es de Android; los ViewModels convierten a `LiveData`, que la interfaz observa desde la semana 5.
- **Contenedor en la Application.** `PizzeriaApplication` vive mientras vive el proceso y sobrevive a la rotación. Si el contenedor lo creara una Activity, cada rotación armaría repositorios nuevos.
- **Los repositorios solo guardan; los servicios validan y calculan.** Por ejemplo, el inventario cambia solo con `actualizar(nuevasCantidades)`, y `InventarioService` revisa y calcula cada cambio.
- **`PedidoService` es `@Synchronized` al registrar, avanzar, cancelar y eliminar**, porque esas operaciones tocan pedidos, inventario y repartidores en varios pasos y `EntregaService` cambia estados mientras el personal usa la app.
- **Las rutas conectan cada pantalla con su ViewModel.** Las pantallas reciben datos y funciones, no ViewModels ni Activities, así se prueban con datos fijos.
- **Lo que no usamos, por KISS:** Hilt o Koin (basta un contenedor manual), Room u otra base de datos (todo en memoria salvo las cuentas), un módulo `:domain` (los servicios ya están en `:data`) y `StateFlow` en los ViewModels.

### SOLID y DRY

- **Responsabilidad única:** cada repositorio guarda una entidad, cada servicio tiene una tarea y cada ViewModel atiende su pantalla.
- **Abierto/cerrado:** `Producto` tiene las subclases `PizzaClasica`, `PizzaEspecial` y `PizzaDeLaCasa`, y la promoción se aplica a toda clase con `@Promocionable` sin tocar `CalculoTotales`.
- **Sustitución e inversión de dependencias:** ViewModels y servicios dependen de interfaces recibidas por constructor; solo `ContenedorDependencias` conoce las implementaciones. Por eso las pruebas cambian los repositorios reales por falsos sin tocar el código probado.
- **DRY:** `opcionesMenu` es la única fuente de títulos e íconos; `MarcoPantalla`, la única barra; `abrirPantalla`, el único lugar que asocia cada sección con su Activity; `esCantidadValida`, el único límite de pizzas; `FormatoMoneda`, el único formato de precios; `InventarioService.disponibilidad`, el único cálculo de disponibilidad; los repositorios falsos se definen una vez por módulo.

### Pruebas

Son 599:

| Tipo | Módulo | Cantidad |
|------|--------|----------|
| Unitarias | `:data` | 272 |
| Unitarias | `:ui` (10 de integración) | 146 |
| Unitarias | `:util` | 50 |
| Unitarias | `:app` | 4 |
| Instrumentadas | `:ui` | 81 |
| Instrumentadas | `:app` | 46 |

- **Unitarias**, sin emulador. En `:data`, entidades, repositorios y servicios (incluida la autenticación); en `:util`, validaciones, formatos, enlace y hash; en `:ui`, ViewModels y funciones de las pantallas; en `:app`, `ClasificarConexionTest`. Los ViewModels se prueban con `InstantTaskExecutorRule`, `StandardTestDispatcher` y observadores activos, porque los `LiveData` creados con `asLiveData` solo emiten con un observador.
- **De integración**, sin emulador: `IntegracionViewModelsTest` arma los ViewModels con servicios reales y los mismos repositorios, igual que `ContenedorDependencias`. Sus 10 escenarios:
  - la carga de Main llega a Consulta y Registro;
  - un pedido registrado se refleja en Main, Pedidos, Clientes y Consulta;
  - un pedido aparece en Pedidos y, al cancelarlo, vuelve la disponibilidad;
  - enviar a reparto desde Pedidos muestra al repartidor en reparto en Consulta;
  - un segundo pedido deja al cliente como frecuente;
  - un cliente nuevo sin stock queda en Clientes y en el resumen, sin pedido;
  - los datos inválidos no cambian nada;
  - con la capacidad del día llena, el siguiente registro sale sin capacidad;
  - un cliente creado en Clientes y usado en un pedido no queda duplicado;
  - un pedido con el correo del cliente de la sesión aparece en Mis pedidos.
- Los repositorios falsos se definen una sola vez por módulo, en `RepositoriosFalsos.kt` de `data/src/test` y de `ui/src/test`. `PedidoRepositoryQueFallaFalso` simula un fallo al guardar, para probar que avanzar o cancelar no cierran la app y que cancelar no altera el inventario.
- **Instrumentadas de `:ui`** (`ui/src/androidTest`): pantallas sueltas con datos fijos (login, crear cuenta, recuperación, Mis pedidos, Inicio, marco y menú, formulario, Pedidos, Clientes, Repartidores, Productos y el texto para compartir).
- **Instrumentadas de `:app`** (`app/src/androidTest`), con las Activities, el Service, el Provider y el Receiver reales: `CuentaActivitiesTest` (launcher, apertura según rol, registro, recuperación), `SesionActivitiesTest` (sin sesión o con otro rol se vuelve al login; cerrar sesión), `CuentaRepositoryPreferenciasTest`, `NotificacionesAutomaticasTest` (recordatorio y promoción), `NavegacionTest`, `FlujoEntreActivitiesTest`, `CompartirTest`, `EnlacePedidoTest`, `EntregaServiceTest`, `PedidosProviderTest` y `ReceptorConexionTest`.
- **Decisiones de las instrumentadas de `:app`:**
  - `AyudasPrueba.kt` reúne lo común: `esperarHasta` (revisa una condición cada 250 ms hasta un máximo, en vez de una espera fija), `concederNotificaciones`, el inicio y cierre de sesión de prueba, `nombreUnico`, `registrarPedido` y la búsqueda de notificaciones por texto.
  - El contenedor lo comparten todas las pruebas del proceso. Por eso cada prueba usa un cliente con nombre único y compara contra los totales previos.
  - Espresso-Intents responde a todo intent con un resultado vacío, así la prueba revisa el intent enviado sin abrir el destino.
  - El permiso de notificaciones se concede en `@Before`, para que el diálogo no tape la pantalla.
  - `ReceptorConexionTest` apaga y prende el Wi-Fi con `cmd wifi set-wifi-enabled` (desde API 30; antes, `svc wifi`) y en `@After` siempre lo deja encendido.
  - Las pruebas se desplazan hasta cada campo o botón antes de tocarlo y cierran el teclado antes de continuar, porque en pantallas chicas pueden quedar fuera de la vista.
  - Sus textos se leen de `strings.xml`, nunca escritos a mano.

## Sesión y seguridad

- **Hash de contraseñas:** `HashContrasena` usa PBKDF2 (`PBKDF2WithHmacSHA1`) con 120.000 iteraciones y 256 bits, y lo guarda en hexadecimal. Usamos SHA1 y hexadecimal porque `PBKDF2WithHmacSHA256` y `java.util.Base64` existen recién desde API 26, y el `minSdk` es 23. La verificación compara en tiempo constante (`MessageDigest.isEqual`).
- **Sal:** cada cuenta tiene su propia sal de 16 bytes generada con `SecureRandom`. Así dos cuentas con la misma contraseña tienen hashes distintos. Al restablecer la contraseña se genera una sal nueva.
- **Nunca texto plano:** solo se guardan la sal y el hash; el código de recuperación también se guarda como hash.
- **Hash de relleno en el login:** si el correo no existe, igual se calcula un hash contra una sal y un hash fijos. Así el tiempo de respuesta es el mismo que con una contraseña incorrecta, y los dos casos dan el mismo mensaje ("Correo o contraseña incorrectos").
- **Bloqueo:** al quinto intento fallido seguido, la cuenta queda bloqueada 5 minutos y sus intentos vuelven a 0. Mientras dura no se verifica la contraseña y la pantalla muestra los minutos que faltan.
- **Código de recuperación:** 6 dígitos generados con `SecureRandom`, guardados como hash, válidos por 10 minutos. Cada código incorrecto suma un intento, y al quinto el código se anula. Pedir uno nuevo reemplaza al anterior. Al restablecer se borra el código y se desbloquea la cuenta. La pantalla siempre dice "Si el correo está registrado, recibirás un código…", para no revelar qué correos tienen cuenta.
- **Contraseñas:** mínimo 8 caracteres, con al menos una letra y un número, y confirmación.
- **Rol guardado en la cuenta:** `Rol.PERSONAL` o `Rol.CLIENTE`. El rol no se elige en la pantalla: el registro siempre crea clientes, y los correos `@lanonna.cl` se rechazan (`esCorreoCorporativo`). La única cuenta del personal es `administrador@lanonna.cl`, que se crea en la configuración inicial cuando no existe ninguna cuenta del personal.
- **`exigirRol`:** cada Activity con sesión lo llama al inicio de `onCreate`. Si no hay sesión o es de otro rol, abre el login en una pila nueva y se cierra. Hace falta porque una Activity también se abre sin pasar por el login: un enlace, una notificación o una Activity restaurada.
- **`cerrarSesion`:** cierra la sesión y abre el login limpiando la pila, para que Atrás no vuelva a pantallas con sesión.
- **Respaldo excluido:** el archivo de preferencias `cuentas.xml` está excluido del respaldo en la nube y de la transferencia entre equipos (`backup_rules.xml` para API 23 a 30 y `data_extraction_rules.xml` para API 31+), para que las sales y los hashes no se copien a otro equipo.
- **La sesión vive en memoria** (`SesionRepositoryEnMemoria`): al cerrar el proceso hay que volver a ingresar.

## Persistencia

- Lo único que se guarda entre aperturas de la app son las cuentas. `CuentaRepository` es una interfaz de `:data`, y `CuentaRepositoryPreferencias` (en `:app`) la implementa sobre `SharedPreferences`, en el archivo `cuentas`.
- Cada cuenta se guarda como JSON bajo una clave con su correo: correo, rol, sal, hash, intentos fallidos, bloqueo, hash y vencimiento del código e intentos del código. Los campos nulos no se escriben, y una cuenta con JSON dañado se trata como inexistente.
- Pedidos, clientes, inventario y repartidores siguen solo en memoria.

## Componentes de Android

### Activities

- Cuenta: `LoginActivity` (la de entrada, launcher), `CrearCuentaActivity` y `RecuperacionActivity`.
- Cliente: `ClienteActivity` (Mis pedidos).
- Personal, una por sección: `MainActivity` (Inicio), `NuevoPedidoActivity`, `PedidosActivity`, `ClientesActivity`, `RepartidoresActivity` y `ProductosActivity`.
- Al ingresar, `abrirSegunRol` abre Inicio para el personal y Mis pedidos para el cliente. Si ya hay sesión, el login abre esa pantalla directamente.
- Solo `LoginActivity` y `PedidosActivity` están exportadas: la primera por el launcher y la segunda por el enlace.
- En API 33+, `LoginActivity` pide el permiso de notificaciones al abrirse, solo si `savedInstanceState` es null, para no repetirlo al girar. Si se rechaza, un Toast avisa; los repartos se completan igual.
- **`FLAG_ACTIVITY_REORDER_TO_FRONT`:** al navegar entre secciones, una Activity ya abierta vuelve al frente en vez de duplicarse, y conserva su estado. La flecha y Atrás vuelven a Inicio con el mismo flag; en Inicio, Atrás llama a `finishAffinity`.

### Carga desde la Application

- `PizzeriaApplication` crea el contenedor y lanza la carga con `CargaDatosService` en un scope propio con `SupervisorJob` y `Dispatchers.IO`.
- También crea los cuatro canales de notificaciones, registra `MonitorConexion` e inicia `RecordatorioPedidos`.

### EntregaService

- Simula el reparto: cuando un pedido sale a reparto, publica "en camino"; a los 20 segundos, si sigue En camino, actualiza la misma notificación con "llega en unos minutos"; a los 30 segundos (`DURACION_REPARTO_MILLIS`) lo avanza a Entregado con `PedidoService.avanzarEstado` (su repartidor queda disponible) y publica "entregado". Lleva varios repartos a la vez y no duplica uno activo.
- Lo inicia `PedidosActivity` cuando `PedidosViewModel.repartoPorIniciar` publica un id, y después llama a `repartoIniciado` para no iniciarlo de nuevo al girar.
- **En primer plano**, para que el reparto siga aunque el personal salga de la app; a cambio muestra una notificación fija con los repartos en curso. **Tipo `dataSync`**, porque solo actualiza datos. **`START_NOT_STICKY`**, porque los pedidos viven en memoria y no tiene sentido reiniciarlo si el sistema mata el proceso.
- Toma `PedidoService` del contenedor, porque Android lo crea con su constructor vacío.
- Las esperas corren en un scope con `Dispatchers.Main`, así los cambios de estado ocurren en el hilo principal, igual que desde la interfaz. El scope se cancela en `onDestroy`.
- Cada reparto corre en su propio `try/catch` (ver Manejo de errores).

### PedidosProvider

- Content Provider de solo lectura que comparte los pedidos del día: `content://cl.duoc.pmy2201.pizzeria.provider/pedidos` y `/pedidos/{id}`. `insert`, `update` y `delete` lanzan `UnsupportedOperationException`.
- Exportado con el permiso de lectura `LEER_PEDIDOS`, de nivel `signature`, porque entrega teléfonos: solo lo obtienen las apps firmadas con la misma llave. No entrega el correo.
- Android crea los providers antes que la Application, así que `onCreate` no toca el contenedor; se obtiene recién en `query`.
- `ContratoPedidos` reúne la autoridad, las columnas (`_id`, `cliente`, `telefono`, `direccion_entrega`, `estado`, `total`), los tipos MIME y el permiso. Los valores van sin formato (el estado como nombre del enum y el total como número).

### ReceptorConexion y MonitorConexion

- `ReceptorConexion` clasifica cada cambio de red con `clasificarConexion` en `WIFI`, `DATOS_MOVILES` o `SIN_CONEXION`. `MonitorConexion` lo registra y muestra un Toast solo cuando el tipo cambia; con Wi-Fi indica la cantidad de pedidos del día.
- **Registro dinámico:** desde Android 7, `CONNECTIVITY_ACTION` solo llega a receptores registrados con `registerReceiver`. `MonitorConexion` es un callback del ciclo de vida: cada Activity registra el receptor al hacerse visible y lo quita al dejar de verse. Se registra como no exportado.
- Se ignora el broadcast inicial (sticky), que no es un cambio.
- Escucha tres acciones porque ninguna basta sola: `CONNECTIVITY_ACTION` (en API 37 ya no llega), `WIFI_STATE_CHANGED_ACTION` y `NETWORK_STATE_CHANGED_ACTION`. Las de Wi-Fi se leen desde el propio intent, porque al encender el Wi-Fi la red activa todavía es la de datos móviles.

### Intents

- **Explícitos:** todos los de navegación entre secciones están en `abrirPantalla` (`Navegacion.kt`), con un `when` exhaustivo por `Pantalla`. Los de cuenta (`abrirSegunRol`, `abrirRegistro`, `abrirRecuperacion`, `volverAlLogin`) también están en `Navegacion.kt`.
- **Implícito:** compartir un pedido (`compartirTexto`, en `Compartir.kt`) usa `ACTION_SEND` de tipo `text/plain` dentro de `Intent.createChooser`. El texto no incluye el teléfono ni el correo del cliente.
- **Intent filter:** `PedidosActivity` atiende `pizzeria://pedido/{id}` (acción `VIEW`, categorías `DEFAULT` y `BROWSABLE`). El id se lee con `idPedidoDesdeEnlace` (`:util`) y `PedidosViewModel.destacar` destaca el pedido o muestra "Pedido no encontrado". Se revisa en `onCreate` (solo si `savedInstanceState` es null) y en `onNewIntent`. Las notificaciones de pedido usan el mismo enlace limitado al paquete de la app, con un `PendingIntent` inmutable.

## Notificaciones

| Aviso | Condición | Canal |
|-------|-----------|-------|
| "Pedido #N de cliente: en camino" | El pedido sale a reparto (`EntregaService`) | Repartos (importancia alta) |
| "…: llega en unos minutos" | 20 s después, si sigue En camino; reemplaza al anterior | Repartos |
| "…: entregado" | 30 s después, al quedar Entregado | Repartos |
| "Pedido #N espera pasar a preparación" | Hay una sesión del personal y el pedido lleva más de 1 minuto en Recepcionado. `RecordatorioPedidos` revisa cada 15 s y avisa una sola vez por pedido | Recordatorios |
| "Promoción: 10% de descuento llevando más de 3 pizzas" | El cliente abre Mis pedidos (no al girar) | Promociones |
| "Código para recuperar tu contraseña" | Se pide un código en la recuperación | Cuenta (importancia alta) |

- En API 33+ todas necesitan el permiso de notificaciones (`tienePermisoNotificaciones`). Sin él no se publican, pero el reparto se completa igual; la recuperación avisa con un Toast al abrirse que hay que activarlas.
- Los avisos de pedido y el recordatorio abren ese pedido al tocarlos. El recordatorio usa un tag propio para no reemplazar el aviso de reparto, que tiene el mismo id.
- Los canales de importancia alta hacen que el aviso flote sobre la pantalla. Un canal ya creado conserva su importancia: para ver un cambio hay que reinstalar la app.
- Los tiempos están en `TiemposNotificaciones`.

## Interfaz y animaciones

### Carga en dos etapas

- La carga de Inicio pasa por `CARGANDO_DATOS`, `GENERANDO_RESUMEN` y `LISTA` (`EtapaCarga`). Cada etapa queda visible al menos 1 segundo, para que el indicador no parpadee; la espera corre en paralelo con el trabajo y no se suma si el trabajo tarda más.
- Mientras no es `LISTA`, Inicio muestra el indicador y el menú queda deshabilitado. Las demás secciones no muestran la carga, porque los datos ya los carga la Application.

### Navegación y menú

- Fuera de Inicio, la barra muestra una flecha que vuelve a Inicio; Atrás hace lo mismo con `BackHandler`.
- El menú ⋮ lista todas las secciones con su ícono, más "Cerrar sesión". `opcionesMenu` es la única fuente de títulos e íconos para el menú, la barra y los botones de Inicio.
- No usamos Navigation Compose: cada Activity muestra una sola ruta.

### Animaciones

Todas usan fade de 400 ms (`DURACION_FADE_MILLIS`): lo bastante largo para que se note y lo bastante corto para no demorar.
- `MarcoPantalla`: el indicador de carga y el contenido, cada uno en su `AnimatedVisibility`. La entrada espera a que termine la salida, así nunca se ven dos vistas superpuestas. `IndicadorCarga` recuerda el último mensaje para que el texto se desvanezca junto con la rueda.
- `Crossfade` entre los pasos de Nuevo pedido, entre la configuración inicial y el ingreso, entre los pasos de la recuperación y entre la lista y el formulario de Clientes.
- `AnimatedVisibility` al abrir "Ver detalle" de un pedido, en las secciones de Mis pedidos y en los avisos de las pantallas de cuenta.

### Pantallas

- **Inicio adaptable:** con 600 dp de ancho o más, o cuando la pantalla es más ancha que alta, usa dos columnas (logo y lema a la izquierda; resumen, botones y avisos a la derecha). Si no, una sola columna. Cada columna usa `verticalScroll`: Inicio tiene pocos grupos fijos, así que no necesita una lista perezosa, y en un teléfono chico en horizontal todo sigue alcanzable.
- **`FlowRow` en Pedidos y Productos:** los chips de filtro bajan a la línea siguiente cuando no caben, en vez de cortarse en pantallas angostas.
- **Listas con `key`:** Pedidos, Clientes, Productos y Repartidores usan `LazyColumn` con una clave por elemento, y Mis pedidos usa `key` por pedido. Así Compose reconoce cada tarjeta aunque la lista cambie, redibuja solo la que cambió y el detalle abierto sigue a su pedido. Pedidos se desplaza con animación hasta el pedido destacado.
- **Tarjeta de pedido:** cliente, número y total, estado, pizzas con tamaño, dirección, preferencias de entrega y repartidor; los botones que admite su estado; Eliminar solo en pedidos terminados; Compartir; y "Ver detalle" con los ingredientes de cada pizza y el historial de estados con la hora. En Mis pedidos se muestra de solo lectura.
- **Validación en tiempo real:** cada campo queda "tocado" al perder el foco o al intentar continuar o guardar; desde ahí muestra su error mientras sea inválido, recalculado en cada cambio. Las reglas no se repiten en la pantalla: siempre se consultan al ViewModel, que las delega a los servicios.
- **Confirmaciones:** cancelar un pedido (el diálogo indica si los ingredientes vuelven), eliminar un pedido y eliminar un cliente. Los resultados que no son éxito se muestran en un Snackbar.
- **Teclado:** con `enableEdgeToEdge()` la ventana no se achica al abrir el teclado, así que `MarcoPantalla` aplica `consumeWindowInsets(innerPadding)` y `imePadding()` para que el campo activo no quede tapado.
- **Tema propio** con los colores del logo, sin color dinámico ni modo oscuro, para que se vea igual en todos los equipos. El color de error es el rojo del logo.

## Manejo de errores

Evitamos que un dato mal escrito, un CSV con problemas o un fallo inesperado cierren la app:

- **Validaciones que no lanzan excepciones:** las funciones de `Validaciones.kt` retornan `false` o `null`, y los servicios juntan los campos inválidos en un conjunto que la pantalla muestra bajo cada campo.
- **Errores de carga acumulados:** `LectorCsv` no lanza excepciones; los repositorios CSV agregan las filas inválidas, repetidas o sin receta a su lista de errores y siguen con el resto. Inicio los muestra en "Avisos de carga".
- **Resultados como sealed classes:** registrar, cambiar o eliminar un pedido, guardar un cliente, ingresar o crear una cuenta retornan un resultado (`ResultadoSolicitud`, `ResultadoCambioEstado`, `ResultadoEliminacionPedido`, `ResultadoCliente`, `ResultadoLogin`, `ResultadoCuenta` y otros) que la pantalla revisa con `when`.
- **Repartos:** cada reparto de `EntregaService` corre en su propio `try/catch`. Si falla, se registra con `Log.w`, se da por terminado y el servicio sigue con los demás; cuando no quedan, se detiene normalmente. La cancelación del scope en `onDestroy` se deja pasar, porque no es un error.
- **Avanzar y cancelar:** si `PedidoService` lanza una excepción, `PedidosViewModel` no cierra la app: publica `falloActualizacion` y la pantalla muestra "No se pudo actualizar el pedido. Intenta de nuevo." en el Snackbar.
- **Cancelar sin dejar el inventario alterado:** `PedidoService.cancelar` primero guarda el pedido cancelado y después devuelve los ingredientes. Si guardar falla, el inventario no se tocó; si devolver falla, restaura el pedido anterior y relanza la excepción, así no queda cancelado sin sus ingredientes.
- Las excepciones con `require` quedan para errores de programación, por ejemplo combinar pedidos de clientes distintos o descontar más stock del que hay.

## Optimización

- **Carga en segundo plano:** los CSV se leen en `Dispatchers.IO` desde la Application, sin bloquear la pantalla.
- **Hash fuera del hilo principal:** PBKDF2 con 120.000 iteraciones tarda; `LoginViewModel`, `CrearCuentaViewModel` y `RecuperacionViewModel` llaman al servicio en `Dispatchers.Default` (recibido por parámetro para las pruebas), así la pantalla no se congela al ingresar.
- **Listas con `key`** (ver Pantallas): solo se redibuja lo que cambia.
- **Operaciones en memoria en el hilo principal:** registrar, avanzar y cancelar trabajan con datos en memoria, así que no necesitan otro hilo.
- **Release optimizado con R8:** el APK de release se optimiza entero con `optimization { enable = true }`, que reduce el código y los recursos. El código propio se conserva con una regla keep en `app/src/main/keepRules/rules.keep` (junto con `kotlin.Metadata` y las anotaciones de ejecución), porque `AnalizadorClases` y `esPromocionable` usan reflexión: renombrar o quitar clases y miembros cambiaría lo que reportan y el cálculo de la promoción.

## Reglas de negocio agregadas o ajustadas

- Precios con IVA incluido. 10% de descuento con más de 3 pizzas sobre todo el subtotal, y 15% del 03-11 al 17-11-2026 solo sobre las pizzas con `@Promocionable`.
- Un pedido puede tener varias pizzas: de 1 a 100 por pizza y de 1 a 100 en total. Hasta 100 pedidos por día; los cancelados y eliminados siguen contando.
- **Tamaño:** Mediana (precio de la carta) o Familiar (+$4.000 por pizza), uno para todo el pedido.
- Cada pedido tiene su dirección de entrega y sus preferencias de entrega. Dos pedidos se combinan (`+`) solo si son del mismo cliente, la misma fecha y la misma dirección.
- **Estados:** Recepcionado → En preparación → En camino → Entregado, de a uno, más Cancelado en recepción y Cancelado en preparación. Solo se cancela en Recepcionado (los ingredientes vuelven) o En preparación (no vuelven). Cada cambio queda en el historial con su hora.
- **Repartidor:** se asigna al pasar a En camino, el disponible más cercano; sin ninguno, "Esperando repartidor". Al entregarse vuelve a quedar disponible.
- **Eliminar pedidos:** solo los Entregados o Cancelados. El id no se reutiliza y no se toca el inventario ni los repartidores.
- **Clientes:** dos clientes son el mismo si tienen el mismo nombre y correo; sin correo, el mismo nombre y teléfono normalizado. Al editar, el correo no se cambia si ya tiene uno. No se elimina un cliente con pedidos en curso. En Clientes es "Frecuente" con más de un pedido; al registrar, el mensaje "Cliente frecuente" aparece cuando ya tenía al menos uno. Un cliente nuevo queda registrado aunque su pedido no se registre.
- **Cliente en Nuevo pedido:** al escribir el nombre (desde 2 caracteres) se sugieren hasta 5 clientes registrados que coinciden por nombre, teléfono o correo, sin distinguir mayúsculas, espacios ni tildes. Al elegir uno se copian sus datos tal como están guardados, para que el pedido quede a su nombre y no se cree un cliente duplicado; la dirección se puede cambiar porque es la de ese pedido.
- **Cuentas:** el registro crea un cliente (o usa el existente con los mismos datos) y deja la sesión iniciada. El cliente ve sus pedidos por correo.
- Una pizza está disponible si el inventario alcanza para al menos 1.

## Adaptaciones para Android

- `minSdk` 23: es la mínima que ofrece la plantilla de la versión de Android Studio que usamos.
- Core library desugaring, porque `java.time.LocalDate` (fechas de la promoción) existe desde API 26.
- `LectorCsv` recibe cómo abrir cada archivo: la app lee desde `assets` y las pruebas de `:data` desde el classpath, apuntando a `app/src/main/assets`.
- `FormatoMoneda` usa `Locale.forLanguageTag("es-CL")`, porque `Locale.of` existe recién desde API 36.
- PBKDF2 con SHA1 y hexadecimal en vez de SHA256 y Base64 (ver Sesión y seguridad).
- Los textos de la pantalla, las notificaciones y los avisos de red están en `strings.xml` de `:ui`; en `:app` su clase de recursos se importa como `UiR`.

## Limitaciones

- Pedidos, clientes, inventario y repartidores están solo en memoria: al cerrar la app se pierden. Si el proceso arrancó solo para atender al Provider, entrega la lista vacía, y si el sistema cierra el proceso, los repartos pendientes no se reanudan.
- El código de recuperación llega como notificación local en el mismo teléfono, no por correo.
- La pizza Familiar usa la misma receta que la Mediana para el inventario.
- El límite de 100 pedidos por día se cuenta desde que se abre la app, no por fecha del calendario.
- El bloqueo revela qué correos existen: "Cuenta bloqueada" solo aparece para un correo con cuenta, mientras que uno inexistente siempre dice "Correo o contraseña incorrectos".
- Un pedido registrado sin correo no aparece en Mis pedidos de ningún cliente.
- Un enlace `pizzeria://pedido/{id}` sin sesión lleva al login, y después del ingreso no destaca el pedido. Si la app estaba cerrada, tampoco hay pedidos que destacar.
- La promoción depende de la fecha del equipo, y las recetas se asocian a cada pizza por nombre exacto.
- Un cliente que una vez da correo y otra no queda registrado dos veces.
- En Android 17, con el Wi-Fi apagado, cambiar solo los datos móviles no genera aviso.
- Desde Android 10 el selector para compartir no muestra su título.
- El Provider solo lo pueden leer las apps firmadas con la misma llave; adb recibe `Permission Denial`.

## Mejoras futuras

- Persistencia completa de pedidos, clientes, inventario y repartidores.
- Cuentas del personal creadas por el administrador.
- Retiro en local, además del reparto.
- Envío real del código de recuperación por correo.
- Pedidos hechos desde la app del cliente.
- Pantalla de inventario con stock y reabastecimiento.
- Recetas distintas según el tamaño.
- `ConnectivityManager.NetworkCallback` en vez de broadcasts para seguir los cambios de red.
- Distancia de entrega calculada según la dirección, y GPS de repartidores.
- Modo oscuro.
