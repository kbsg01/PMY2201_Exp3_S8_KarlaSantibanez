# PizzeriaApp – Aplicando Android UI (PMY2201, Semana 8)

**Estudiante:** Karla Santibáñez Gutiérrez
**Actividad:** sumativa individual, Experiencia 3, Semana 8

Profesor, en esta entrega completé la PizzeriaApp con los componentes de Android que vimos en la semana:
**Activities** separadas que se abren con intents explícitos, un **Service** que sigue las entregas en segundo
plano, un **Content Provider** con permiso propio para compartir los pedidos, un **Broadcast Receiver** que
sincroniza al conectarse a Wi-Fi, intents **implícitos** para compartir y llamar, y un **intent filter** para abrir
un pedido desde un enlace externo. La UI sigue en Jetpack Compose con Material Theme 3, ahora con la paleta de la
pizzería y un logo propio.

Partí de la estructura MVVM de la semana 7 (módulos `:datos`, `:utilidades` y `:ui`) y la mantuve: los
componentes nuevos usan los mismos repositorios a través de `ContenedorApp`, así que no dupliqué lógica.

![Componentes y flujo](evidencias/semana8/00-componentes-y-flujo.png)

## Cómo cubrí cada criterio de la pauta

| Criterio | Dónde está | Evidencia |
|---|---|---|
| 1. Componentes Android (25) | `actividades/`, `componentes/SeguimientoPedidoService`, `componentes/PedidosProvider` + `ContratoPedidos`, `componentes/ReceptorConectividad`, `PizzeriaApp`, `AndroidManifest.xml` | Capturas 07 a 10, 12, 15b, 17 a 19; pruebas `ComponentesSegundoPlanoTest` y `PedidosProviderTest` |
| 2. UI Compose + Material 3 (25) | `ui/pantallas/`, `ui/theme/`, `res/drawable/logo_pizzeria.xml` | Capturas 02 a 06, 20, 22 a 26; prueba `AdaptabilidadTest` |
| 3. Intents (20) | `actividades/*Activity.companion.intent()`, `actividades/Intents.kt`, intent filter de `DetallePedidoActivity` | Capturas 11 a 16 y 21; pruebas con Espresso-Intents |
| 4. Pruebas (20) | `ui/src/test`, `ui/src/androidTest`, `datos/src/test`, `utilidades/src/test` | `evidencias/semana8/resultado-pruebas.txt` y captura 27: **107/107 OK** en JVM, teléfono y tablet |
| 5. Documentación y evidencias (10) | Este README, comentarios en el código y `evidencias/semana8/` | 27 capturas, un diagrama y dos archivos de resultados |

## Paso 1 · Componentes de Android

### Activities e intents explícitos

Antes la app tenía una sola `MainActivity` con navegación interna. Ahora cada sección es una Activity
(paquete `actividades/`):

| Activity | Qué hace | Cómo se abre |
|---|---|---|
| `MainActivity` | Logo, resumen y botones; pide el permiso de notificaciones | Lanzador (única con `MAIN/LAUNCHER`) |
| `PedidosActivity` | Gestión de pedidos: lista, actualizar, cancelar, compartir | Intent explícito desde el botón «Pedidos» |
| `FormularioPedidoActivity` | Formulario del pedido nuevo | Intent explícito **con resultado** desde el botón flotante de Pedidos; devuelve el número del pedido con `setResult` |
| `DetallePedidoActivity` | Detalle de un pedido y confirmación de entrega | Intent explícito desde la lista o la notificación, o el enlace externo |
| `RepartidoresActivity` | Seguimiento de repartidores: distancia, disponibilidad y pedido que llevan | Intent explícito desde el botón «Repartidores» |
| `ClientesActivity` y `ProductosActivity` | Lo que ya existía desde la semana 6 | Intents explícitos desde la pantalla principal |

Cada Activity expone `companion object { fun intent(context) }`, así quien la abre no arma el intent a mano y
los extras quedan en un solo lugar. Todas menos `MainActivity` y `DetallePedidoActivity` son `exported="false"`.

### Service: `SeguimientoPedidoService`

- Es un **Started Service en primer plano** (tipo `shortService`). Lo inicia `PedidosActivity` (o el detalle) cuando
  un pedido pasa a «En camino».
- Publica la notificación persistente obligatoria («Siguiendo entregas») y otra para el cliente: **«Pedido N° X en
  camino»** con el nombre del repartidor.
- Simula el trayecto con una corrutina (12 s), marca el pedido como **entregado** y cambia la notificación por
  **«Pedido N° X entregado»**. Cuando no quedan entregas, se detiene solo (`stopForeground` + `stopSelf`).
- Sigue funcionando aunque la persona cierre la pantalla o salga de la app, porque corre en primer plano. Lo
  comprueba `elServiceNotificaEnCaminoYLuegoEntregadoAunqueLaActivitySeCierre`, que cierra la Activity y espera la
  entrega.
- `onBind` devuelve `null` y las corrutinas se cancelan en `onDestroy`, como en el ejemplo de la guía.
- Si el pedido ya se confirmó por el enlace externo antes de que termine el trayecto, no lo vuelve a avanzar; solo
  reemplaza el aviso «en camino» por el de entregado (captura 15b).

### Content Provider: `PedidosProvider`

- Autoridad `com.example.pizzeriaapp.pedidos`, URIs `content://…/pedidos` y `content://…/pedidos/{número}`
  (`UriMatcher`), con `getType` para lista e ítem. El contrato público está en `ContratoPedidos`.
- Es de **solo lectura**: `insert`, `update` y `delete` lanzan `UnsupportedOperationException`. Los pedidos solo
  cambian dentro de la app.
- No hay SQL detrás, así que no interpreto la selección: solo acepto la del contrato (`estado = ?`) y las columnas
  del contrato. Cualquier otra se rechaza.
- **Permisos:** declaré el permiso propio `com.example.pizzeriaapp.permission.LEER_PEDIDOS` con
  `protectionLevel="signature"` y lo puse como `readPermission`. Solo otra app firmada con el mismo certificado
  (por ejemplo, una app de cocina de la misma empresa) puede leer. La captura 19 muestra que el shell de Android no
  puede consultarlo (`Permission Denial`).
- Cuando cambia un pedido, `PizzeriaApp` llama a `notifyChange`, así quien observe la URI se entera.
- La misma app lo usa: «Compartir resumen de pedidos» (barra de Pedidos) arma el texto leyendo el provider en un
  hilo de fondo (captura 12).

### Broadcast Receiver: `ReceptorConectividad`

- Escucha `CONNECTIVITY_ACTION` y `WIFI_STATE_CHANGED` con el `IntentFilter` de `ReceptorConectividad.filtro()`.
- Lo registro **en código** al crear la app (`PizzeriaApp.onCreate`) y no en el manifest, porque desde Android 7 el
  sistema ya no entrega `CONNECTIVITY_ACTION` a receptores declarados en el manifest. Uso `RECEIVER_NOT_EXPORTED`
  para que otras apps no puedan mandarle broadcasts falsos.
- Cuando el dispositivo **pasa** de no tener Wi-Fi a tenerlo, sincroniza los pedidos y muestra la notificación
  **«Conectado a Wi-Fi · Se sincronizaron N pedido(s)»**. La pantalla principal muestra la hora de la última
  sincronización. Una misma conexión genera varios broadcasts, por eso la decisión está en `DetectorWifi`, que solo
  avisa en el cambio y tiene sus propias pruebas.
- Usa `goAsync()` para terminar la sincronización fuera de `onReceive` sin que el sistema la corte.

## Paso 2 · UI con Jetpack Compose y Material Theme 3

- **Tema:** paleta propia (rojo tomate, verde albahaca, amarillo queso) en `Color.kt`/`Theme.kt`. Desactivé el color
  dinámico por defecto para que la app mantenga sus colores en Android 12+.
- **Estructura común:** `PantallaBase` arma la `TopAppBar` con la flecha para volver, el `SnackbarHost`, el botón
  flotante y la notificación de progreso de la semana 6. El contenido se centra con un ancho máximo de 840 dp.
- **Pantalla principal (captura 02):** `Image` con el logo (vector propio), `Text` con el resumen y `Button` para
  Pedidos, Clientes, Repartidores y Productos. Uso `Column`, `Row` y `Box`; con más de 600 dp de ancho pasa a dos
  columnas (captura 24).
- **Formulario de pedido (capturas 04 y 05):** `OutlinedTextField` para dirección y notas, con **validación en tiempo
  real**: el `RegistroViewModel` recalcula el error con cada letra (`errorDeDireccion` y `errorDeNotas` en
  `:utilidades`) y la vista lo muestra con `isError` y `supportingText`. El error aparece recién cuando se escribe en
  el campo, no antes. El botón «Confirmar pedido» se habilita con cliente y al menos un producto.
- **Listado de pedidos (capturas 06 y 26):** `LazyColumn` con una tarjeta por pedido: título (cliente), descripción
  (estado, detalle y total) y botones **«Pasar a…»** para actualizar el estado, **«Cancelar»** (solo antes de salir a
  reparto) y **«Compartir»**. Los botones van en un `FlowRow`, así en un teléfono angosto bajan a otra línea en vez de
  cortarse.
- **Accesibilidad:** descripciones en los íconos, títulos marcados como `heading`, botones de al menos 48 dp y
  `liveRegion` en el aviso de progreso. Las pruebas encontraron que el texto del botón flotante extendido no llegaba
  a TalkBack; le agregué una descripción.

## Paso 3 · Intents

| Tipo | Dónde | Detalle |
|---|---|---|
| Explícitos | `MainActivity` → Pedidos, Clientes, Repartidores, Productos; Pedidos → Formulario (con resultado) y Detalle; notificación → Detalle | `Intent(context, Clase::class.java)` |
| Implícito: compartir | «Compartir» en cada pedido y «Compartir resumen» | `ACTION_SEND` con `text/plain` dentro de `Intent.createChooser` (capturas 11 y 12) |
| Implícito: llamar | «Llamar» en Repartidores | `ACTION_DIAL` con `tel:`; abre el marcador sin pedir el permiso `CALL_PHONE` (captura 21) |
| Intent filter | `DetallePedidoActivity` en el manifest | `VIEW` + `DEFAULT` + `BROWSABLE`, esquema `pizzeriaapp`, host `pedido`. El enlace `pizzeriaapp://pedido/2` abre el pedido y permite **confirmar la entrega** (capturas 14 y 15) |

Como el enlace llega desde fuera de la app, `EnlacePedido.numero()` valida la forma exacta y que el número sea
positivo. Cualquier otro enlace muestra «No existe el pedido solicitado» (captura 16).

Para probarlo desde la terminal:

```
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d "pizzeriaapp://pedido/1"
```

## Paso 4 · Pruebas y validación

Corrí todo con `gradlew :utilidades:test :datos:test :ui:testDebugUnitTest :ui:connectedDebugAndroidTest` con dos
emuladores abiertos a la vez: **107 de 107 pruebas OK** (`evidencias/semana8/resultado-pruebas.txt`, captura 27).

**JVM (45 pruebas)**

| Grupo | Qué valida |
|---|---|
| Modelo (`RepositoriosLocalesTest`, `LogicaPizzeriaTest`, `UtilidadesTest`) | Ciclo de estados del pedido, repartidor más cercano asignado y liberado, cancelar solo antes del reparto, sin repartidores disponibles, dirección y notas inválidas |
| ViewModels con repositorios falsos | Validación en tiempo real, resultado del formulario, actualizar y cancelar, aviso para iniciar el Service, refresco cuando otro componente cambia el pedido, confirmación desde el enlace |
| Integración Modelo + ViewModels | Un pedido recorre Clientes → Formulario → Pedidos → Repartidores → Inicio → Productos con los repositorios reales |
| `DetectorWifiTest` y `EnlacePedidoTest` | Cuándo avisa el receptor y qué enlaces externos se aceptan |

**Instrumentadas (31 pruebas en el teléfono y las mismas 31 en la tablet)**

| Clase | Qué valida |
|---|---|
| `PantallaPrincipalTest` | Logo, resumen y botones; cada botón abre su Activity con un intent explícito (Espresso-Intents) |
| `FormularioPedidoTest` | Mensajes de error mientras se escribe; la Activity se cierra con `RESULT_OK` y el número del pedido |
| `PedidosActivityTest` | Título y estado en cada tarjeta, actualizar y cancelar, intents al formulario y al detalle, `ACTION_SEND` en un chooser, lista desplazable con 14 pedidos y **integración Activity → Service → Modelo → lista** |
| `DetallePedidoTest` | El sistema resuelve el enlace hacia `DetallePedidoActivity`; el enlace permite confirmar la entrega; enlaces inválidos |
| `RepartidoresActivityTest` | Quién lleva cada pedido y `ACTION_DIAL` con el número del repartidor |
| `PedidosProviderTest` | Consultas, filtro por estado, tipos MIME, solo lectura, rechazo de selecciones y columnas fuera del contrato, permiso de firma y `notifyChange` |
| `ComponentesSegundoPlanoTest` | Notificaciones del Service con la Activity cerrada, que el Service se detiene solo, el receptor solo actúa al conectarse a Wi-Fi, sincronización y canales |
| `AdaptabilidadTest` | Una columna en teléfono, dos columnas desde 600 dp y el ancho máximo de 840 dp en pantallas grandes |

En la semana 6 me sugirió revisar también en una tablet; por eso esta vez todas las pruebas instrumentadas corren en
**Medium Phone (1080 × 2400)** y en **Medium Tablet (2560 × 1600)**, ambos con Android 17.

**Lo que corregí gracias a las pruebas y a la revisión en el emulador**

| Problema | Corrección |
|---|---|
| La notificación del servicio en primer plano tardaba hasta 10 s en aparecer | `setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)`: el seguimiento se ve apenas empieza |
| Al volver del formulario, el pedido nuevo quedaba arriba, fuera de la vista (la lista conserva la posición por clave) | La lista vuelve al inicio cuando aparece un pedido más reciente |
| El texto del botón flotante «Nuevo pedido» no llegaba a TalkBack | Descripción de contenido en el botón |
| En el emulador el receptor nunca veía Wi-Fi: Android mantenía los datos móviles como red por defecto | `hayWifi()` revisa todas las redes y no solo la activa |
| Si la entrega se confirmaba por el enlace, la notificación «en camino» quedaba fija | El Service la reemplaza por la de entregado |
| Un enlace inválido mostraba «Pedido N° 0» en el título | Título genérico «Detalle del pedido» |
| En las pruebas, `ViewModel` con corrutina en `init` fallaba si se creaba antes de la regla de corrutinas | El ViewModel de la prueba se crea con `by lazy` |

## Paso 5 · Evidencias (`evidencias/semana8/`)

| Archivo | Qué muestra |
|---|---|
| `00-componentes-y-flujo.png` | Activities, ViewModels, componentes de Android y cómo se conectan |
| `01-permiso-notificaciones.png` | Permiso de notificaciones (Android 13+) al abrir la app |
| `02-principal-telefono.png` | Pantalla principal: logo, resumen y botones |
| `03-pedidos-vacio.png` | PedidosActivity sin pedidos y botón flotante |
| `04-formulario-validacion-tiempo-real.png` | Error de la dirección mientras se escribe |
| `05-formulario-valido.png` | Formulario completo listo para confirmar |
| `06-pedido-registrado-lista.png` | Vuelta a la lista con el pedido nuevo y el aviso |
| `07-pedido-en-camino-service.png` | Pedido «En camino» con repartidor asignado |
| `08-notificaciones-service-en-camino.png` | Service en acción: «Siguiendo entregas» y «Pedido N° 1 en camino» |
| `09-notificacion-pedido-entregado.png` | El Service terminó: «Pedido N° 1 entregado» y la notificación persistente ya no está |
| `10-lista-actualizada-por-service.png` | La lista se actualizó sola a «Entregado» |
| `11-intent-implicito-compartir.png` | `ACTION_SEND` de un pedido |
| `12-compartir-resumen-desde-provider.png` | Resumen leído desde el Content Provider |
| `13-detalle-intent-explicito.png` | Detalle abierto desde la lista |
| `14-…`, `15-…`, `15b-…` | Enlace externo: confirmación, entrega confirmada y notificación final |
| `16-deep-link-invalido.png` | Enlace con un número inválido |
| `17-receiver-wifi-notificacion.png` | Broadcast Receiver en acción: notificación al reconectar el Wi-Fi |
| `18-principal-ultima-sincronizacion.png` | Resumen con la hora de la última sincronización |
| `19-provider-permiso-denegado-shell.txt` | El shell no puede leer el provider sin `LEER_PEDIDOS`; permiso `signature` concedido a la app |
| `20-repartidores.png`, `21-intent-implicito-marcador.png` | Repartidores y marcador abierto con `ACTION_DIAL` |
| `22-clientes.png`, `23-productos.png` | Las otras Activities |
| `24-…`, `25-…`, `26-tablet-…` | Tablet: principal en dos columnas, formulario y lista centrados |
| `27-resultado-pruebas.png`, `resultado-pruebas.txt` | Resultado de las 107 pruebas por dispositivo |

Para el Wi-Fi apagué y encendí la red del emulador con `adb shell svc wifi disable` / `enable`.

## Cómo ejecutarlo

1. En Android Studio: **File > Open**, elegir la carpeta `PizzeriaApp` y esperar que Gradle sincronice.
2. Elegir la configuración **ui** y un emulador (usé Medium Phone y Medium Tablet con Android 17), y **Run**.
3. Pruebas unitarias: `gradlew.bat test`.
4. Pruebas instrumentadas, con uno o más emuladores abiertos: `gradlew.bat :ui:connectedDebugAndroidTest`.

Gradle 8.9 necesita un JDK entre 17 y 22. Desde Android Studio no hay que configurar nada; en la terminal dejé
`JAVA_HOME` apuntando al JDK 21.

## Versionamiento

La rama `main` conserva la entrega de la semana 6 y `chore/mvvm-solid-s7` la de la semana 7. Esta semana trabajé en
`feat/android-ui-componentes-s8`, en commits separados: el Modelo, los componentes de Android, las Activities y la
UI, las pruebas, las correcciones que salieron de las pruebas y, al final, la documentación y las evidencias.
