# Historial del proyecto

Lo que se hizo en cada semana antes de la actual. La app como es hoy se describe en `README.md` y `docs/NOTAS.md`.

## Semanas 1 a 3

La lógica de la pizzería se hizo como proyecto de consola, [GestionPedidosPizzeria](https://github.com/L0ncho/GestionPedidosPizzeria). PizzeriaApp partió de ese proyecto.

## Semana 4

Proyecto creado en Android Studio con la lógica del proyecto de consola y la bienvenida en pantalla.

### Requisitos de la semana 4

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

## Semana 5

Separación en módulos, ViewModel con LiveData y coroutines, formulario de pedido en dos pasos y resumen del día.

## Semana 6

Varias pantallas, menú con íconos, animaciones al cambiar de pantalla, indicador de carga y módulo `:ui`.

### Pruebas en el emulador y ajustes realizados

| Qué probamos | Qué pasó | Ajuste |
|--------------|----------|--------|
| Escribir en Nuevo pedido, ir a otra pantalla y volver | El formulario quedaba vacío | Cada pantalla guarda su estado con `SaveableStateProvider`; ahora lo escrito se conserva |
| Fin de la carga | El texto del indicador desaparecía de golpe mientras la rueda se desvanecía | El indicador recuerda el último mensaje, y el texto se desvanece junto con la rueda |
| Compilar después de separar `:ui` | Faltaba la dependencia `activity-compose`, que se necesita para el botón Atrás (`BackHandler`) | Se agregó a `ui/build.gradle.kts` |
| Pantalla de Inicio | Quedaba mucho espacio vacío | Se agregaron accesos directos a las demás secciones |

## Semana 7

La app se reorganizó con el patrón MVVM y tres ViewModels: `MainViewModel` (Inicio, navegación y carga inicial), `RegistroViewModel` (formulario de nuevo pedido) y `ConsultaViewModel` (Productos, Pedidos y Clientes). Cada repositorio pasó a tener una interfaz y a ser la única fuente de los datos: los tres ViewModels comparten los mismos repositorios, así que un pedido registrado se ve de inmediato en todas las pantallas. Se agregaron pruebas de integración entre los ViewModels y pruebas de interfaz en el emulador, y el teclado dejó de tapar los campos del formulario.

### Pruebas en el emulador y ajustes realizados

| Qué probamos | Qué pasó | Ajuste |
|--------------|----------|--------|
| Escribir en el formulario en el Small Phone | El teclado tapaba el campo que se estaba escribiendo | La pantalla principal reserva el espacio del teclado |

| Dispositivo | Android | Orientación | Resultado |
|-------------|---------|-------------|-----------|
| Pixel 4 | 17 (API 37) | Vertical | Funciona |
| Pixel 4 | 17 (API 37) | Horizontal | Funciona |
| Small Phone 4,65" | 11 (API 30) | Vertical | Funciona |
| Small Phone 4,65" | 11 (API 30) | Horizontal | Funciona (el contenido se desplaza) |
