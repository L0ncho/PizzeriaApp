# PizzeriaApp

App Android de uso interno para gestionar los pedidos de una pizzería, hecha en Kotlin con Jetpack Compose y Material 3. Partió del proyecto de consola [GestionPedidosPizzeria](https://github.com/L0ncho/GestionPedidosPizzeria) de las semanas 1 a 3.

## Qué trae la semana 7

- La app se reorganizó con el patrón MVVM: Model (datos y reglas), View (pantallas) y ViewModel (estado de cada pantalla).
- Hay tres ViewModels, uno por tipo de pantalla:
  - `MainViewModel`: Inicio, navegación y carga inicial.
  - `RegistroViewModel`: formulario de nuevo pedido.
  - `ConsultaViewModel`: Productos, Pedidos y Clientes.
- Cada repositorio tiene una interfaz y es la única fuente de los datos. Los tres ViewModels comparten los mismos repositorios, así que un pedido registrado se ve de inmediato en todas las pantallas.
- Hay pruebas de integración entre los ViewModels y pruebas de interfaz que corren en el emulador.
- El teclado ya no tapa los campos del formulario.

## Estructura

- `:app`: arranca la app. Tiene `MainActivity`, `PizzeriaApplication` (crea el contenedor al abrir la app), `ContenedorDependencias` (crea una sola vez los repositorios y servicios y los comparte), el manifest, los CSV en `assets`, los íconos y algunos recursos XML. Usa `:ui`, `:data` y `:util`.
- `:ui`: la interfaz. Usa `:data` y `:util`.
  - `view` (View): las pantallas, el menú, el formulario y el indicador de carga.
  - `viewmodel` (ViewModel): los tres ViewModels y los estados de carga y de pantalla.
  - `theme`: colores, tema y tipografía.
- `:data`: los datos y las reglas del negocio. Usa `:util`.
  - `model` (Model): las entidades, como cliente, producto, pedido y cálculo de totales.
  - `data` (Model): los repositorios, cada uno con su interfaz; leen los CSV o guardan en memoria.
  - `service` (Model): las reglas de negocio, como validar, revisar el stock, asignar repartidor y registrar pedidos.
- `:util`: validaciones, formato de moneda y teléfono, y reflection. No usa ningún otro módulo.

## Requisitos y cómo ejecutar

- Android Studio 2026.2.2 con el SDK de API 37.
- Dos AVD probados: Pixel 4 (API 37) y Small Phone (API 30).
- `compileSdk` y `targetSdk` 37, `minSdk` 23.

Abrir la carpeta `PizzeriaApp`, esperar la sincronización de Gradle, elegir un emulador y presionar Run.

## Cómo correr las pruebas

- **Unitarias, sin emulador:** clic derecho en la carpeta `src/test/java` de cada módulo y Run. Son 159: 107 en `:data`, 33 en `:ui` (6 de ellas de integración) y 19 en `:util`.
- **De interfaz, con un emulador abierto:** clic derecho en `ui/src/androidTest/java` y Run. Son 5, incluida una de punta a punta que registra un pedido desde el formulario.
- `:app` solo tiene las pruebas de ejemplo de la plantilla.

## Cómo probar la app en el emulador

Con la app recién abierta, en orden:

1. Se ve "Cargando datos..." y luego "Generando resumen...", con el menú ⋮ deshabilitado. Después aparece Inicio con el resumen en 0 y los accesos directos.
2. Tocar ⋮: aparecen las cinco secciones con su ícono. Elegir Productos para ver la carta con precios y si cada pizza está disponible.
3. Volver con la flecha de la barra o con el botón Atrás del teléfono: siempre se vuelve a Inicio.
4. Entrar a Nuevo pedido desde los accesos directos. Escribir nombre `A`, teléfono `123` y dirección `Av 1`, y tocar Continuar: aparece un error bajo cada campo.
5. Escribir `Ana Pérez`, `+56 9 3171 7552`, correo vacío y `Av. Siempre Viva 123`, continuar, tocar + una vez en Pepperoni y registrar: aparece "Pedido #1 registrado para Ana Pérez. Total: $11.990".
6. Revisar el resultado en las demás pantallas: el pedido en Pedidos, Ana Pérez en Clientes, la disponibilidad en Productos, y 1 cliente, 1 pedido y "Ana Pérez" en Inicio.
7. En Nuevo pedido, escribir algunos datos sin registrar, ir a otra pantalla y volver: lo escrito sigue ahí. Al continuar, "Cambiar datos" vuelve al paso 1 para corregir. Cuando un pedido se registra bien, el formulario se limpia.
8. Registrar a `Pedro Soto`, `+56 9 8765 4321`, `Calle Falsa 456`, con 3 Cuatro Quesos: aparece "Cliente agregado, sin pedido: faltan ingredientes (Queso azul)" y Pedro Soto igual aparece en Clientes.
9. En Nuevo pedido, escribir algunos datos y girar el teléfono: lo escrito se conserva.

Los datos están en memoria: al cerrar la app todo vuelve a 0.

## Pruebas en el emulador y ajustes realizados

| Qué probamos | Qué pasó | Ajuste |
|--------------|----------|--------|
| Escribir en Nuevo pedido, ir a otra pantalla y volver | El formulario quedaba vacío | Cada pantalla guarda su estado con `SaveableStateProvider`; ahora lo escrito se conserva |
| Fin de la carga | El texto del indicador desaparecía de golpe mientras la rueda se desvanecía | El indicador recuerda el último mensaje, y el texto se desvanece junto con la rueda |
| Compilar después de separar `:ui` | Faltaba la dependencia `activity-compose`, que se necesita para el botón Atrás (`BackHandler`) | Se agregó a `ui/build.gradle.kts` |
| Pantalla de Inicio | Quedaba mucho espacio vacío | Se agregaron accesos directos a las demás secciones |
| Escribir en el formulario en el Small Phone | El teclado tapaba el campo que se estaba escribiendo | La pantalla principal reserva el espacio del teclado |

| Dispositivo | Android | Orientación | Resultado |
|-------------|---------|-------------|-----------|
| Pixel 4 | 17 (API 37) | Vertical | Funciona |
| Pixel 4 | 17 (API 37) | Horizontal | Funciona |
| Small Phone 4,65" | 11 (API 30) | Vertical | Funciona |
| Small Phone 4,65" | 11 (API 30) | Horizontal | Funciona (el contenido se desplaza) |

## Requisitos de la semana 7

| Criterio | Dónde está | Cómo verlo |
|----------|------------|------------|
| Organización MVVM | `data/.../model`, `data/.../data`, `data/.../service` (Model); `ui/.../ui/view` (View); `ui/.../ui/viewmodel` (ViewModel) | Abrir esas carpetas: cada capa está en su paquete |
| Model con repositorios | Interfaces y repositorios en `data/.../data` (por ejemplo `PedidoRepository.kt` y `PedidoRepositoryEnMemoria.kt`); reglas en `data/.../service` | Abrir una interfaz y su implementación; correr las pruebas de `data/src/test` |
| ViewModels | `ui/.../ui/viewmodel/MainViewModel.kt`, `RegistroViewModel.kt`, `ConsultaViewModel.kt` | Correr `MainViewModelTest`, `RegistroViewModelTest` y `ConsultaViewModelTest` en `ui/src/test` |
| Vistas simples | `ui/.../ui/view` (por ejemplo `PantallaPedidos.kt`); `ui/.../ui/view/AppPizzeria.kt` conecta cada pantalla con su ViewModel | Abrir una pantalla: solo recibe datos y avisa eventos |
| SOLID y KISS | `app/.../ContenedorDependencias.kt` y `app/.../MainActivity.kt`: cada clase recibe sus dependencias por constructor | Abrir `ContenedorDependencias.kt`: se crea una sola instancia de cada repositorio y servicio |
| Pruebas de integración | `ui/src/test/.../ui/viewmodel/IntegracionViewModelsTest.kt` y `ui/src/androidTest/.../ui/view/AppPizzeriaTest.kt` | Correr `IntegracionViewModelsTest` sin emulador y `AppPizzeriaTest` con el emulador abierto |
| Documentación y entrega | `README.md` y `docs/NOTAS.md`; tag `semana-7` del repositorio y ZIP con el documento de evidencias | Repositorio y ZIP |

## Semanas anteriores

- Semana 4: proyecto creado en Android Studio con la lógica del proyecto de consola y la bienvenida en pantalla.
- Semana 5: separación en módulos, ViewModel con LiveData y coroutines, formulario de pedido en dos pasos y resumen del día.
- Semana 6: varias pantallas, menú con íconos, animaciones al cambiar de pantalla, indicador de carga y módulo `:ui`.

Limitaciones, mejoras futuras y detalles técnicos en `docs/NOTAS.md`.
