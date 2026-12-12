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

---

> [!IMPORTANT]
> **Versión Desplegada:**  
> Estos cambios se encuentran integrados en la rama **`JuanDavidClaude`** y están activos en la versión web para pruebas y operación.
