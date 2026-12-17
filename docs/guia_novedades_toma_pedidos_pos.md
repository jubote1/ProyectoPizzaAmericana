# Guía Operativa: Novedades en el Sistema de Toma de Pedidos Web POS
**Pizza Americana — Actualización Operativa y Técnica**  
*Fecha: Diciembre 2026 | Versión: 2.2 (Alineación con Tiendas, Pagos y Puntos)*

---

## 1. Propósito de esta Actualización

Para garantizar que el nuevo sistema web de toma de pedidos (**`TomaPedidosPOS.html`**) funcione con la misma agilidad, lógica y reglas que las pantallas táctiles de las tiendas físicas, se realizaron seis (6) mejoras operativas directas basadas en las pruebas de los asesores.

Este documento explica cómo funciona cada mejora tanto a nivel de **operación del asesor** como a nivel de **comportamiento del sistema**.

---

## 2. Detalle de las Novedades Implementadas

```mermaid
flowchart TD
    A["Toma de Pedidos Web POS"] --> B["1. Entrada Numérica Manual (Teclado 1-99)"]
    A --> C["2. Especialidades en Orden Alfabético (A-Z)"]
    A --> D["3. Botón Directo: Todos los Condimentos"]
    A --> E["4. Arma tu Pizza (Ingredientes Incluidos $0)"]
    A --> F["5. Modificadores CON y SIN (Estilo Tienda)"]
    A --> G["6. Trazabilidad de Estados (Día Activo vs Histórico)"]
```

---

### Novedad 1: Consulta de Estados en Tienda (Día Activo vs. Histórico)

> [!NOTE]
> **¿Qué ocurría?**  
> Cuando un asesor consultaba un pedido tomado el día anterior en la pantalla de *Estados Pedidos Tienda*, el sistema indicaba que no había registros coincidentes, a pesar de que el pedido había llegado e impreso correctamente en la tienda.

* **Explicación para el personal:**  
  La pantalla **`Estados Pedidos Tienda`** funciona como un **radar en vivo del día contable activo**. Al finalizar la jornada, las tiendas ejecutan su proceso de cierre diario (*Close of Day*). Una vez cerrada la jornada, los pedidos del día anterior pasan al archivo histórico.
* **Dónde consultarlo:**  
  * **Pedidos del día en curso (en preparación / despacho):** Pantalla *Estados Pedidos Tienda*.
  * **Pedidos de días anteriores:** Pantalla **`EstadosHistorialPedido.html`** (o seleccionando el filtro de fechas en el historial central).

---

### Novedad 2: Botón "Todos los Condimentos" en Menú

* **Cómo operaba antes:**  
  El asesor debía seleccionar salsa de tomate, orégano, ají y servilletas uno por uno, aumentando el tiempo de atención telefónica o por WhatsApp.
* **Cómo opera ahora:**  
  * En la categoría **`Condimentos Otros`**, ahora aparece directamente la tarjeta **"Todos los Condimentos"** ($0).
  * El sistema ya cuenta con el producto homologado (`idproducto = 554`) en las **13 tiendas de la cadena**.
  * Al hacer un solo clic, se envía la instrucción completa a la comanda de la tienda.

---

### Novedad 3: Especialidades e Ingredientes en Orden Alfabético (A - Z)

* **Beneficio operativo:**  
  Antes los sabores aparecían según el orden de creación interna en la base de datos, lo que obligaba al asesor a buscar visualmente en toda la cuadrícula.
* **Comportamiento actual:**  
  * Todas las especialidades (Americana, BBQ, Carnes, Criolla, Hawaiana, Pollo Champiñón, etc.) y los ingredientes se listan en **estricto orden alfabético**.
  * Aplica tanto para la pizza completa (100%) como para las columnas de Mitad 1 y Mitad 2.

---

### Novedad 4: Entrada Numérica Manual en Cantidades (Vasos, Porcioneros, etc.)

> [!TIP]
> **Aceleración en pedidos grandes:**  
> Si un cliente solicita 15 porcioneros de salsa o 20 vasos, el asesor ya no tiene que hacer 20 clics repetitivos en el botón `+`.

* **Cómo usarlo:**  
  * El asesor hace clic en la casilla de cantidad.
  * Digita el número con el teclado numérico (ejemplo: `15`, `25`, `50`).
  * El sistema valida automáticamente un rango seguro de **1 a 99 unidades**.
  * Si prefiere, puede seguir utilizando los botones `+` y `-` para ajustes rápidos.

---

### Novedad 5: "Arma tu Pizza" con Ingredientes Incluidos ($0)

* **Flujo en Tienda replicado en Web:**  
  En las tiendas, cuando un cliente pide "Arma tu Pizza", el sistema exige seleccionar hasta **3 ingredientes incluidos** en el precio base.
* **Cómo opera ahora en el Contact Center:**  
  1. Al seleccionar la especialidad **"Arma tu Pizza"** (en tamaño XL, Grande, Mediana o Personal), se abre automáticamente el panel amarillo:  
     `🍕 Ingredientes Arma tu Pizza: 0/3 (Elige hasta 3 incluidos)`.
  2. El asesor hace clic en los ingredientes que el cliente elija (ej: *Tocineta*, *Maíz*, *Champiñón*).
  3. Los ingredientes seleccionados se marcan en verde y **no suman costo extra ($0)**.
  4. Si el pedido es Mitad y Mitad y el asesor presiona el botón **`Toda la Pizza`**, los ingredientes elegidos en la Mitad 1 se copian automáticamente a la Mitad 2.
  5. El sistema no permite agregar la pizza a la comanda sin haber elegido al menos un ingrediente.

---

### Novedad 6: Modificadores "PRODUCTO CON" y "PRODUCTO SIN" (Estilo Tienda)

Para atender requerimientos especiales de cocina (clientes alérgicos o preferencias de preparación) sin recurrir a notas manuales propensas a errores:

````carousel
```markdown
<!-- slide -->
### 1. Panel de Modificadores en el Modal de Pizza
Debajo de la selección de sabor aparecen los botones:
• [ 👍 PRODUCTO CON ]: Abre ingredientes adicionales disponibles.
• [ 👎 PRODUCTO SIN ]: Abre los ingredientes de la receta para retirar.
```
<!-- slide -->
```markdown
### 2. Ejemplo de Selección "PRODUCTO SIN"
El cliente pide Pizza Hawaiana pero no desea cebolla:
• Clic en [ 👎 PRODUCTO SIN ]
• Clic en el botón "SIN Cebolla" ($0)
• El botón se resalta en rojo con check.
```
<!-- slide -->
```markdown
### 3. Visualización en la Comanda y Despacho a Tienda
En la comanda lateral y en la comanda de cocina de la tienda se imprime:
• Pizza Hawaiana XL
  └─ [ 👎 SIN ] Cebolla ($0)
  └─ [ 👍 CON ] Extra Queso (+$5.000)
```
````

* **Integración con la tienda:**  
  Estos modificadores no viajan como texto plano suelto; viajan con su identificador técnico (`idmodificador`), imprimiéndose en la comanda de cocina de la tienda en el formato oficial de PixelPOS.

---

## 3. Resumen Rápido para Capacitación de Asesores

| Situación del Cliente | Acción del Asesor en el Nuevo POS | Resultado en Comanda / Tienda |
| :--- | :--- | :--- |
| **"Quiero todos los condimentos"** | Clic en submenú *Condimentos* -> Tarjeta *Todos los Condimentos*. | Sale como 1 ítem a $0 directo a tienda. |
| **"Deseo 12 porcioneros de ajo"** | Clic en *Porcionero Ajo* -> Escribir `12` en el campo cantidad con el teclado. | Carga 12 unidades sin dar 12 clics. |
| **"Quiero Arma tu Pizza XL"** | Seleccionar *Arma tu Pizza XL* -> Seleccionar hasta 3 ingredientes del panel interactivo. | Se incluyen a $0 y viajan a cocina. |
| **"Una pizza pero sin cebolla"** | Seleccionar sabor -> Clic en `[ 👎 PRODUCTO SIN ]` -> Seleccionar ingrediente. | Se añade badge rojo `SIN` a la comanda. |
| **"Quiero saber el estado de un pedido de ayer"** | Abrir la pantalla de *Historial de Pedidos*, no la de monitoreo activo del día. | Muestra el estado final cerrado. |
| **"Toda la pizza de un sabor"** | Doble clic en el sabor de Mitad 1 o clic en el botón **«Toda la Pizza»**. | Asigna 100% ese sabor en 1-2 clics. |
| **"Adición solo en una mitad"** | Elegir `Mitad 1 (0.5)` o `Mitad 2 (0.5)` en adiciones divisibles. | Cobra el 50% e imprime `(1/2)` en comanda. |
| **"Pago con Wompi o en Efectivo con devuelta"** | Wompi fija pago completo ($0 devuelta); Efectivo exige `Paga con >= Total`. | Controla liquidación exacta o cambio. |
| **"Cliente con varias direcciones"** | Digitar el teléfono del cliente. | Lista primero la dirección del pedido más reciente. |

---

## 4. Novedades Adicionales (Versión 2.2 — Diciembre 2026)

### Novedad 7: Selección Rápida de Pizza Entera (1–2 Clics)
* **Botón «Toda la Pizza» y Doble Clic:** Al elegir un sabor en *Mitad 1*, el asesor puede hacer doble clic sobre el sabor o presionar **«Toda la Pizza»** para copiarlo automáticamente a *Mitad 2* con sincronización bidireccional entre el modo Entera y Mitad y Mitad.

### Novedad 8: Adiciones Divisibles (Entera o por Mitad al 50%)
* Para adiciones configuradas como divisibles (`permiteDividir >= 2`), el asesor puede elegir **Toda (1.0)**, **Mitad 1 (0.5)** o **Mitad 2 (0.5)**. Cuando se selecciona una mitad, el sistema liquida automáticamente el **50%** del precio y registra `(1/2)` en la comanda y detalle enviado a tienda.

### Novedad 9: Política de Datos, Liquidación Bidireccional y Control de Pago
* **Política de Datos (Habeas Data):** Casilla visible en la cabecera del cliente (`chkPoliticaDatos`), persistida en `pizzaamericana.cliente.politica_datos` y obligatoria para pagos virtuales.
* **Liquidación bidireccional en Efectivo:** Permite alternar entre **Paga Exacto** y **Con Devuelta**, digitando libremente `Paga con` o `Devuelta a llevar`, además de botones rápidos (`$20k`, `$50k`, `$100k`, `Redondear`, y devueltas de `$10k`, `$20k`, `$50k`).
* **Validaciones de pago:**
  * **Pago Virtual / Wompi (y formas no-efectivo):** Se fijan automáticamente en **Pago Completo** por el total exacto y devuelta `$0`.
  * **Efectivo (Con Devuelta):** Bloquea la confirmación y el despacho si el valor en `Paga con` es menor al total del pedido.

### Novedad 10: Municipios Paramétricos y Ordenamiento de Direcciones
* **Municipios desde BD:** Los selectores de municipio (`#cliMunicipio` y `#mapaBusqMunicipio`) cargan dinámicamente desde `CRUDMunicipio?idoperacion=5` (incluyendo *San Antonio de Prado* / *San Antonio Prado*).
* **Direcciones ordenadas por último pedido:** `GetClienteTodos` ordena los registros del cliente de arriba hacia abajo según su pedido más reciente (`MAX(idpedido) DESC`), autoseleccionando la dirección más reciente.

### Novedad 11: Redención Segura de Puntos Pizza
* Al incluir productos canjeables por puntos, el sistema exige redención con código OTP antes de despachar y limpia las referencias de redención al confirmarse el despacho exitoso, evitando reversas automáticas posteriores al limpiar la pantalla.

### Novedad 12: Pedidos Para Llevar en Tienda (`4 - Virtual Recoger`)
* **Tipo de pedido paramétrico (`CRUDTipoPedido`):** El selector superior `Tipo` carga desde `pizzaamericana.tipo_pedido` las opciones `1 - Domicilio` y `4 - Virtual Recoger`.
* **Formulario Light:** Al elegir `4 - Virtual Recoger`, se ocultan los campos de dirección, municipio, barrio y mapa, exigiendo únicamente **Teléfono celular** y **Nombre del cliente** (más Política de Datos para el envío del link).
* **Regla de formas de pago:** Para `1 - Domicilio` (`tipopago = T`) se muestran todas las formas de pago activas; para `4 - Virtual Recoger` (`tipopago = PV`) se filtra automáticamente mostrando **únicamente Link de Pago Wompi (`4 - Pago Virtual`)**, llegando homologado a todas las tiendas con `idtipopedido = 4` y `idformapago = 4`.

### Novedad 13: Modificadores `CON` y `SIN` con Selección Exacta de Mitad o Toda la Pizza
* **Selector de objetivo en Mitad y Mitad:** Antes de marcar `PRODUCTO CON` o `PRODUCTO SIN`, el asesor elige explícitamente si aplica a **Toda la Pizza** (`mitad = 0`, se divide 0.5 en cada mitad al enviar a tienda), **Mitad 1** (`mitad = 1`, amarrado a `D1`) o **Mitad 2** (`mitad = 2`, amarrado a `D2`).
* **Sin pérdida al cambiar de mitad:** Se pueden combinar modificadores distintos en Mitad 1, Mitad 2 y Toda la Pizza dentro del mismo pedido, visualizando un resumen con etiquetas claras en el modal y en la comanda (`Mitad 1`, `Mitad 2`, `Toda`).
* **Trazabilidad en Motor y POS de Tienda:** `MotorSolicitud.Modificador.mitad`, `MotorPedidoV1`, `ConectorTiendaPos.normalizarLineasParaPos` y `ProyectorPedidoLegacy` respetan la mitad exacta para que la comanda de cocina en tienda siempre imprima el `CON` / `SIN` debajo de la especialidad correcta.

### Novedad 14: Autoselección y Persistencia de Facturación Electrónica (DIAN)
* **Carga automática al elegir cliente (`GetClienteTodos`):** `ClienteDAO.obtenerClienteTodos` y `ClienteCtrl.obtenerClienteTodos` ahora devuelven `clientesiniden` (`facturar_sin`), `identificacion`, `idtipopersona` y `emailfact`. Si el cliente tiene marcada facturación electrónica (`facturar_sin = 'N'` o una identificación distinta de `222222222222`), `TomaPedidosPOS` desmarca automáticamente *Consumidor Final*, activa la casilla de **Factura Electrónica (DIAN)** y precarga sus datos fiscales.
* **Persistencia al despachar:** `MotorFinalizarPedido` actualiza `facturar_sin`, `email_facturacion`, `idtipopersona` e `identificacion` en `pizzaamericana.cliente` para recordar la preferencia del cliente en futuros pedidos.

### Novedad 15: Reemplazo Validado de Pago Virtual (Tienda Errada / Traslado)
* **Para evitar links duplicados y falsas alertas:** Cuando un pedido ya fue pagado vía Wompi en otra tienda (ej. tienda equivocada) y se debe recrear por el mismo valor exacto en la tienda correcta, al elegir **Pago Virtual** se habilita la casilla **`¿Ya pagado en otro pedido? (Tienda errada / Reemplazo)`**.
* **Validación en línea y trazabilidad 1:1:** El asesor digita el **N° de pedido origen**, el servidor (`ValidarReemplazoPagoVirtual` / `ReemplazoPagoVirtualDAO`) verifica que tenga pago aprobado en Wompi, monto exacto y que no haya sido reutilizado antes. Al confirmar, **no genera un nuevo link Wompi**, despacha directo a la tienda correcta como `PAG-VIRTUAL`, registra la marca/nota en el pedido origen y concilia automáticamente en el informe diario.

### Novedad 15: Pedidos Fuera de Polígono en Áreas Permitidas
* **Comportamiento anterior:** Cuando `ValidacionCobertura` devolvía `idtienda == 0` (fuera del límite exacto del polígono), el botón **«Confirmar Ubicación y Habilitar Pedido»** permanecía bloqueado e impedía continuar con el pedido.
* **Comportamiento actual (igual al tomador anterior):**
  * Si la coordenada (geocodificada o ubicada con clic/arrastre del marcador en Leaflet) se encuentra dentro del **área metropolitana permitida** (`lat 5.9..6.6`, `lng -75.9..-75.2`), el mapa muestra el aviso **`FUERA DE ZONA · PERMITIDO`**, habilita el selector **`Tienda que despachará este pedido`** (con sugerencia automática de la tienda más cercana según distancia) y permite **confirmar la ubicación y avanzar con el pedido** sin disparar falsas alertas de discrepancia de polígono.

### Novedad 16: Dirección Estructurada con Desplegable de Nomenclaturas (`Tipo de vía`)
* En `#filaDireccionEntrega` (`TomaPedidosPOS.html`) se incorporó el constructor estructurado con lista desplegable cargada desde `GetNomenclaturasDireccion` (*Calle, Carrera, Avenida, Diagonal, Transversal, etc.*), más los campos `Nro # Cruce - Placa`, manteniendo además la casilla **«Por Nomenclatura (Calle / Carrera)»** para alternar a **Dirección Libre** cuando se requiera.
* Al seleccionar un cliente histórico desde `GetClienteTodos` se precargan sus campos `idnomenclatura`, `numnomenclatura1`, `numnomenclatura2` y `num3`, y los cambios quedan persistidos tanto en `ActualizarClienteDireccion` como al confirmar el despacho en `MotorFinalizarPedido`.

### Novedad 17: Mapa con Colores Oficiales de Zonas, Límites y Tiendas
* El mapa Leaflet del modal de cobertura (`tomapedidospos.js`) ahora dibuja los **polígonos de cobertura de cada tienda con sus colores oficiales** (Bello, Niquía, Calasanz, La Mota, América, Envigado, Pilarica, San Antonio, Itagüí, Piloto, Manrique y Poblado — incluyendo el contorno de Zona Roja Bello), leyenda inferior, marcadores de las tiendas (`tiendas.json`) y selector entre **Mapa Calles** y **Vista Satélite** (consultando ArcGIS FeatureServer con respaldo local en `poligonos2.json`).

### Novedad 18: Toma y Edición Ágil de Gaseosas (`$8.000` / `$6.000`) y Edición en Comanda sin Eliminar el Producto
* **Gaseosas `$8.000` y `$6.000` en menú (`MotorCatalogo` + `MotorPedidoV1` + `tomapedidospos.js`):**
  * La pestaña **Gaseosas** (`multimenu = 2`) de `CONTACT` ahora sincroniza automáticamente las bebidas activas de las tiendas (`sql/2026_12_13_01_sincronizar_gaseosas_menu_contact.sql` y respaldo en `MotorCatalogo.obtenerMenuCompleto`) para mostrar todas las gaseosas de carta como `$8.000` (`precio1`), junto con su tarifa especial con pizza `$6.000` (`precio2`) visible en la tarjeta y seleccionable dentro del modal (**Tarifa de Gaseosa**).
  * `MotorSolicitud.Linea.columnaPrecio` + `MotorPedidoV1` validan y liquidan en vivo tanto `precio1` (`$8.000`) como `precio2` (`$6.000`).
* **Edición directa y atajo `🥤 + Gaseosa $6k` en comanda:**
  * Cada ítem de la comanda incluye ahora el botón **`✏️ Editar`**, que reabre `#modalProductoConfig` con todas las selecciones previas precargadas (entera/mitades, sabores, ingredientes de *Arma tu Pizza*, adiciones divisibles, modificadores `CON`/`SIN`, gaseosa, tarifa `$8.000 ↔ $6.000` y cantidad) y guarda los cambios **sin eliminar ni volver a crear el producto**.
  * En pizzas y combos que incluyen pregunta de gaseosa aparece adicionalmente el botón rápido **`🥤 + Gaseosa $6k`** (o **`🥤 Gaseosa`**) que abre el modal y desplaza/resalta directamente la pregunta de gaseosa en un clic.

### Novedad 19: Bloqueo de Productos por Tienda, CON/SIN por Mitad Real, Hawaiana Artesanal y Estofadas Enteras (`2026-12-14`)
* **Modificadores `PRODUCTO CON` / `PRODUCTO SIN` por mitad (`tomapedidospos.js` + `MotorPedidoV1`):**
  * Se corrigió `obtenerContextoSaboresModal()` (antes buscaba `.pregunta-box` en vez de `.pregunta-seccion`) para que la barra **«¿Para cuál parte de la pizza aplica el CON / SIN?»** (**Toda la Pizza**, **Mitad 1**, **Mitad 2**) aparezca siempre en pizzas mitad y mitad — tanto al crear como al editar — y cargue correctamente los ingredientes disponibles de Mitad 1, Mitad 2 o combinados para Toda la Pizza (y en sabores simples como Estofadas).
  * Se corrigió también la duplicación de prefijos (`SIN Sin...` / `CON Con...`) en `MotorPedidoV1`, garantizando textos limpios hacia `pizzaamericana.detalle_pedido` y el POS de tienda.
* **Conexión del bloqueador de productos por tienda (`MotorCatalogo` + `tomapedidospos.js`):**
  * `MotorCatalogo` acepta `idtienda` en `accion=menu` y `accion=producto`, consultando `pizzaamericana.producto_no_existente` mapeado vía `pos_central.equivalencia_producto` y nombre normalizado de catálogo (`Sprite Zero 1.5 Lts`, `Agua Brisa Limón 1.5 Lts`, `Fresh Mandarina P400`, `Pizza GD Estofada` en Niquía, etc.).
  * Al asignar o cambiar la tienda en `TomaPedidosPOS`, se recarga el catálogo y las preguntas forzadas filtradas para esa tienda y se alerta si ya existía algún producto bloqueado en la comanda.
* **Hawaiana Artesanal única y Estofadas de 1 sabor (`sql/2026_12_14_01_estofadas_enteras_y_hawaiana_artesanal.sql`):**
  * Se aseguró la presencia de **Hawaiana Artesanal** (`585 XL`, `586 GD`, `587 MD`, `588 PZ`) en todas las preguntas forzadas y se desactivó `Hawaiana` clásica (`303`, `330`, `357`, `384`, `estado = 0` en `pos_central.eleccion_forzada`).
  * Se configuraron las preguntas de **Estofadas** (`idpregunta` `43` MD y `44` GD) con `permite_dividir = 1` para permitir únicamente 1 sabor completo (sin mitad y mitad).

### Novedad 20: Trazabilidad de Fallos a Tienda y Consistencia al Buscar / Actualizar Dirección (`2026-12-14`)
* **Traza en BD ante fallo de envío a tienda (`ConectorTiendaPos`):** Cuando una petición `FinalizarPedidoPixel` falla o vence por timeout dejando el pedido en `enviadopixel = 0` (`En curso`), `ConectorTiendaPos.registrarFalloDespacho` registra automáticamente en `pizzaamericana.log_uso_servicio` (`servicio = 'ConectorTiendaPos-FALLO'`) el ID del pedido, tienda, código HTTP y motivo exacto.
* **Historial, último pedido y selección de dirección (`PedidoDAO`, `ClienteCtrl`, `tomapedidospos.js`):**
  * `PedidoDAO.ConsultaUltimosPedidosCliente` ordena ahora por `fechapedido DESC, idpedido DESC` para priorizar siempre el pedido más reciente aun con múltiples pedidos en el mismo día.
  * `ClienteCtrl.obtenerClienteTodos` devuelve también `idtienda` junto a `tienda`; la tabla de direcciones resalta la dirección marcada activa y distingue la del `Último pedido`; y tanto la comanda como el modal de historial muestran la dirección de entrega con botón directo **«Usar esta dirección»**.
* **Actualización fiel al cambiar dirección (`MotorFinalizarPedido`, `ClienteDAO`, `tomapedidospos.js`):**
  * Editar cualquier campo de dirección o municipio en domicilio limpia las coordenadas previas (`clienteUbicado = false`) para exigir validación en el mapa hacia la tienda correcta; `confirmarUbicacionDesdeMapa` limpia nomenclatura obsoleta si se usa dirección libre/estandarizada y persiste por `POST` hacia `ActualizarClienteDireccion` (ahora con `PreparedStatement`).
  * `MotorFinalizarPedido` actualiza correctamente `direccion`, `idtienda`, `idmunicipio`, `zona`, `observacion` y limpia `idnomenclatura / num_nomencla1..2 / num3` cuando se cambia a dirección libre para que no reaparezca la dirección anterior en la siguiente consulta.

---

> [!IMPORTANT]
> **Versión Desplegada:**  
> Estos cambios se encuentran integrados en la rama **`JuanDavidClaude`** y están activos en la versión web para pruebas y operación.
