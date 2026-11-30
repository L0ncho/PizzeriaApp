# PizzeriaApp

App Android de uso interno para gestionar los pedidos de una pizzería, hecha en Kotlin con Jetpack Compose y Material 3. Partió del proyecto de consola [GestionPedidosPizzeria](https://github.com/L0ncho/GestionPedidosPizzeria) de las semanas 1 a 3.
La forma B de las instrucciones habla de una veterinaria (mascotas, dueños, consultas); en este proyecto eso equivale a productos, clientes y pedidos de la pizzería.

## Qué trae la semana 6

- La app ya no es una sola pantalla: hay Inicio, Nuevo pedido, Pedidos, Clientes y Productos. Se llega a cada una desde el menú ⋮ de la barra superior o desde los accesos directos de Inicio.
- Al cambiar de pantalla, la anterior se desvanece y la nueva aparece (Fade In/Out).
- Al abrir la app se ve un indicador de progreso con mensajes: "Cargando datos..." y luego "Generando resumen...".
- La interfaz quedó en su propio módulo, `:ui`.

## Estructura

- `:app`: arranca la app. Tiene `MainActivity`, el manifest, los CSV en `assets`, los íconos y algunos recursos XML (el nombre de la app, el tema de la ventana y las reglas de respaldo). Usa `:ui`, `:data` y `:util`.
- `:ui`: las pantallas, el ViewModel, el tema y los textos. Usa `:data` y `:util`.
- `:data`: entidades, lectura de los CSV y servicios de clientes, inventario y pedidos. Usa `:util`.
- `:util`: validaciones, formato de moneda y teléfono, y reflection. No usa ningún otro módulo.

## Requisitos y cómo ejecutar

- Android Studio 2026.2.2 con el SDK de API 37 y un AVD Pixel 4 con imagen API 37.
- `compileSdk` y `targetSdk` 37, `minSdk` 23.

Abrir la carpeta `PizzeriaApp`, esperar la sincronización de Gradle, elegir el Pixel 4 y presionar Run.

## Cómo correr las pruebas

Clic derecho en la carpeta `src/test/java` de cada módulo y Run. Todas corren sin emulador.
Son 125 pruebas: 25 en `:ui`, 85 en `:data` y 15 en `:util` (`:app` solo tiene la prueba de ejemplo de la plantilla).

## Cómo probar la app en el emulador

Con la app recién abierta, en orden:

1. Se ve "Cargando datos..." y luego "Generando resumen...", con el menú ⋮ deshabilitado. Después aparece Inicio con el resumen en 0 y los accesos directos.
2. Tocar ⋮: aparecen las cinco secciones con su ícono. Elegir Productos para ver la carta con precios y si cada pizza está disponible.
3. Volver con la flecha de la barra o con el botón Atrás del teléfono: siempre se vuelve a Inicio.
4. Entrar a Nuevo pedido desde los accesos directos. Escribir nombre `A`, teléfono `123` y dirección `Av 1`, y tocar Continuar: aparece un error bajo cada campo.
5. Escribir `Ana Pérez`, `+56 9 3171 7552`, correo vacío y `Av. Siempre Viva 123`, continuar, tocar + una vez en Pepperoni y registrar: aparece "Pedido #1 registrado para Ana Pérez. Total: $11.990".
6. Revisar el resultado en las demás pantallas: el pedido en Pedidos, Ana Pérez en Clientes, la disponibilidad en Productos, y 1 cliente, 1 pedido y "Ana Pérez" en Inicio.
7. En Nuevo pedido, escribir algunos datos sin registrar, ir a otra pantalla y volver: lo escrito sigue ahí.
8. Registrar a `Pedro Soto`, `+56 9 8765 4321`, `Calle Falsa 456`, con 3 Cuatro Quesos: aparece "Cliente agregado, sin pedido: faltan ingredientes (Queso azul)" y Pedro Soto igual aparece en Clientes.

Los datos están en memoria: al cerrar la app todo vuelve a 0.

## Pruebas en el emulador y ajustes realizados

| Qué probamos | Qué pasó | Ajuste |
|--------------|----------|--------|
| Escribir en Nuevo pedido, ir a otra pantalla y volver | El formulario quedaba vacío | Cada pantalla guarda su estado con `SaveableStateProvider`; ahora lo escrito se conserva |
| Fin de la carga | El texto del indicador desaparecía de golpe mientras la rueda se desvanecía | El indicador recuerda el último mensaje, y el texto se desvanece junto con la rueda |
| Compilar después de separar `:ui` | Faltaba la dependencia `activity-compose`, que se necesita para el botón Atrás (`BackHandler`) | Se agregó a `ui/build.gradle.kts` |
| Pantalla de Inicio | Quedaba mucho espacio vacío | Se agregaron accesos directos a las demás secciones |

## Requisitos de la semana 6

| Criterio | Dónde está | Cómo verlo |
|----------|------------|------------|
| Animaciones con `AnimatedVisibility` | `ui/.../ui/PantallaPrincipal.kt` | Cambiar de pantalla o esperar el fin de la carga: hay Fade In/Out |
| Menú con `DropdownMenu` e íconos | `ui/.../ui/PantallaPrincipal.kt`, `ui/.../ui/OpcionesMenu.kt` | Tocar ⋮ en la barra superior |
| Indicador de progreso con mensajes | `ui/.../ui/IndicadorCarga.kt`, `ui/.../ui/PedidosViewModel.kt` | Abrir la app |
| Integración | `app/.../MainActivity.kt`, `ui/build.gradle.kts`, `settings.gradle.kts` | Seguir los pasos de "Cómo probar la app en el emulador" |
| Pruebas | `ui/src/test` (`PedidosViewModelTest`, `OpcionesMenuTest`, `IndicadorCargaTest`) y las de `:data` y `:util` | Correr las 125 pruebas |
| Entrega | Tag `semana-6` del repositorio y ZIP con el documento de evidencias | Repositorio y ZIP |

## Semanas anteriores

- Semana 4: proyecto creado en Android Studio con la lógica del proyecto de consola y la bienvenida en pantalla.
- Semana 5: separación en módulos, ViewModel con LiveData y coroutines, formulario de pedido en dos pasos y resumen del día.

Limitaciones, mejoras futuras y detalles técnicos en `docs/NOTAS.md`.
