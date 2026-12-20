# La Nonna

App Android de la Pizzería La Nonna, hecha en Kotlin con Jetpack Compose y Material 3. Se entra con correo y contraseña, y cada cuenta tiene uno de dos roles:

- **Personal:** gestiona el día desde Inicio (resumen y accesos), Nuevo pedido, Pedidos, Clientes, Repartidores y Productos.
- **Cliente:** entra a Mis pedidos. Ahí ve sus pedidos en curso y los anteriores, el historial de cada uno con "Ver detalle" y la promoción vigente.

## Instalar y primer arranque

1. Instalar `LaNonna.apk`, que está en la raíz del ZIP. En el emulador se puede arrastrar el archivo a la ventana; desde una terminal, con `adb install LaNonna.apk`. Necesita Android 6.0 (API 23) o superior.
2. Abrir La Nonna. En Android 13 o superior aparece el permiso de notificaciones: tocar Permitir.
3. **Configuración inicial:** la primera vez se crea la contraseña de la cuenta del administrador, `administrador@lanonna.cl`. Debe tener al menos 8 caracteres, con una letra y un número. Tocar "Guardar contraseña" y luego ingresar con ese correo y esa contraseña.
4. **Cuenta de cliente:** en el login, tocar "Regístrate", completar nombre, teléfono, correo, dirección y contraseña, y tocar "Crear cuenta". La app entra directo a Mis pedidos. Los correos `@lanonna.cl` son del personal y no se aceptan. El cliente ve los pedidos que el personal registra con su mismo correo.
5. **Contraseña olvidada:** en el login, tocar "¿Olvidaste tu contraseña?" y escribir el correo. El código de 6 dígitos llega como notificación; al tocarla se abre la pantalla para crear la nueva contraseña con el código ya escrito.

## Criterio de la pauta → dónde se ve en la app

| Criterio | Dónde se ve |
|----------|-------------|
| 1. Autenticación | Login con correo y contraseña, configuración inicial del administrador, "Regístrate" para clientes, bloqueo de 5 minutos tras 5 intentos fallidos y "¿Olvidaste tu contraseña?" con código por notificación (vence en 10 minutos). |
| 2. CRUD | Clientes: crear, ver, editar y eliminar, con búsqueda, filtro Todos/Frecuentes y orden por Nombre o Recientes. Pedidos: registrar, avanzar de estado y eliminar los terminados. Productos: filtro por categoría (Clásicas, Especiales, De la casa). |
| 3. Registro y seguimiento | Nuevo pedido con varias pizzas, tamaño y preferencias de entrega. Pedidos con estados, repartidor asignado, búsqueda, filtros (Todos, En curso, Entregados, Cancelados) y "Ver detalle" con ingredientes e historial con la hora. Repartidores en tiempo real. Compartir un pedido. Mis pedidos para el cliente. |
| 4. Notificaciones | En camino, "llega en unos minutos" (a los 20 s) y entregado (a los 30 s); recordatorio al personal si un pedido lleva más de 1 minuto en Recepcionado; promoción al entrar el cliente; código de recuperación. |
| 5. Interfaz | Barra con menú ⋮ y flecha en todas las secciones, Inicio en una o dos columnas según la pantalla, tarjetas, chips, diálogos de confirmación, Snackbars y validación de cada campo mientras se escribe. |
| 6. Animaciones | Fade al terminar la carga de Inicio, entre los pasos de Nuevo pedido, entre el login y la configuración inicial, entre los pasos de la recuperación, entre la lista y el formulario de Clientes, y al abrir "Ver detalle". |
| 7. Errores | Mensajes bajo cada campo inválido, avisos en Snackbar ("No hay repartidores disponibles", "No se pudo actualizar el pedido. Intenta de nuevo."), avisos de carga en Inicio si un archivo trae errores, y repartos que siguen aunque uno falle. |
| 8. Optimización | Datos cargados en segundo plano al abrir la app, contraseñas calculadas fuera del hilo de la pantalla, listas que solo redibujan lo que cambia y APK de release optimizado. |
| 9. Video | Ver video. |
| 10. Entrega | ZIP con código y APK. |

## Pruebas

Son 588 pruebas:

- **Unitarias, sin emulador (462):** 270 en `:data`, 139 en `:ui` (10 de ellas de integración entre ViewModels), 49 en `:util` y 4 en `:app`. Para correrlas: clic derecho en la carpeta `src/test/java` de cada módulo y Run.
- **Instrumentadas, en el emulador (126):** 80 en `:ui` (pantallas con datos fijos) y 46 en `:app` (Activities, cuentas, notificaciones, Service, Provider y Receiver). Para correrlas: clic derecho en `ui/src/androidTest/java` o `app/src/androidTest/java` y Run, con el emulador abierto y visible. Al terminar, Gradle desinstala la app del emulador.

| Dispositivo | Android | Vertical | Horizontal |
|-------------|---------|----------|------------|
| Pixel 4 | 17 (API 37) | Funciona | Funciona |
| Small Phone 4,65" | 11 (API 30) | Funciona | Funciona |

## Limitaciones

- Pedidos, clientes, inventario y repartidores están solo en memoria: al cerrar la app se pierden. Solo las cuentas se guardan.
- El código de recuperación llega como notificación en el mismo teléfono, no por correo.
- El cliente solo consulta: los pedidos los registra el personal, y un pedido sin correo no aparece en Mis pedidos.
- El personal no se registra por la app: la única cuenta del personal es la del administrador.
- La pizza Familiar usa la misma receta que la Mediana para descontar el inventario.
- El límite de 100 pedidos por día se cuenta desde que se abre la app, no por fecha.

Los detalles técnicos están en `docs/NOTAS.md` y lo hecho en las semanas anteriores, en `docs/HISTORIAL.md`.
