---
name: productos-pos-central
description: Cómo se manejan los productos en el modelo nuevo del central (esquema pos_central, el del Tomador de Pedidos y el Nuevo Motor). Úsalo antes de crear, cambiar, precificar, ocultar o consultar un producto, pregunta, opción, combo, modificador CON/SIN, horario o casilla de menú del central, o al leer el catálogo desde el motor. Va de la mano con el skill hermano productos-tienda-pos del repo ProyectoTiendaAmericanaCliente: lo que se cambia aquí casi siempre debe cambiarse también en las 11 tiendas.
---

# Productos en pos_central (central)

`pos_central` es la base del modelo nuevo de pedido: tiene **la misma forma que la base de una tienda** (`tiendaamericana`), porque el Tomador de Pedidos del Contact Center (`TomaPedidosPOS.html`) y el Nuevo Motor toman el pedido igual que el POS de tienda y lo mandan a la tienda **sin traducir**. Los pedidos legados (`pizzaamericana.producto`, `especialidad`, `excepcion_precio`, `homologacion_*`) siguen vivos mientras el flujo viejo no se apague; **no son el modelo**.

> **Regla madre (Juan David, 14-nov-2026):** "si toca hacer un cambio en estas tablas también deberíamos poder soportarlo en las tiendas". El catálogo de `pos_central` y el de las 11 tiendas deben ser el mismo, salvo diferencias declaradas en `pos_central.excepcion_tienda`. Hermano: `ProyectoTiendaAmericanaCliente/.claude/skills/productos-tienda-pos`. Diccionario de columnas: [referencia-tablas.md](referencia-tablas.md).

## 1. El modelo en una página (igual en tienda y central)

- **Un producto es una fila de `producto`** con su propio `idproducto`. Todo es producto: la pizza por tamaño (`Pizza GD`), cada sabor (`Hawaiana GD`), cada adición, cada bebida, cada modificador "Con/Sin", el domicilio y las promociones (`Combo Insuperable XL`). No hay tablas aparte de especialidad, tamaño ni excepción de precio.
- **Qué es cada cosa lo dice `tipo_producto`:** `P` principal/pizza/combo · `D` especialidad (sabor) · `A` adición · `G` bebida/sabor de bebida · `MC` modificador CON · `MS` modificador SIN · `O` otros (lasagna, deditos, domicilio, empaques…).
- **El precio de la línea principal es `precio1`** (cuando `precio_pila = 1`). **El precio de cada opción hija lo decide la pregunta:** `eleccion_forzada.precio` guarda el *nombre de la columna* (`precio10`, `precio2`…) del **producto opción** que se cobra al elegirla. Una misma especialidad cobra distinto según la pregunta que la ofrece (en la pregunta 2 "Pizza Grande" cobra `precio10` = recargo, casi siempre 0; en la 18 "Combo Doble" cobra `precio4`). No hay significado fijo por columna: **lo da la pregunta**.
- **Las preguntas cuelgan del producto** en `producto.idpreguntaforzada1..10` (0 = sin pregunta). Una `pregunta` tiene sus opciones en `eleccion_forzada` (`idpregunta`, `idproducto` = la opción, `precio`, `estado`).
- **Mitad y mitad:** `pregunta.permite_dividir >= 2` parte la pregunta en dos mitades (cada una `cantidad = 1 / permite_dividir` = 0,5). `1` = pregunta normal. Máximo/mínimo de opciones: `numero_maximo_eleccion` / `numero_minimo_eleccion`.
- **`obliga_eleccion` por sí solo NO obliga a nada**: solo bloquea si `numero_minimo_eleccion` > lo elegido (y casi todas tienen mínimo 0). Medido contra 13.656 pedidos reales.
- **Incluidos (`producto_incluido`):** la fila `(idproductoincluido = Y, idproductoincluye = X)` significa **"al vender Y se agrega X"**. Los nombres suenan al revés: Y es el que se vende, X el que se agrega. `cantidad` y `precio` (nombre de columna, normalmente `precio1`).
- **Modificadores:** `producto_modificador_con/sin (idproducto, idproductocon|idproductosin)` listan qué CON/SIN admite cada producto; son **genéricos por tamaño**, no por receta (19 con / 20 sin en GD, MD y PZ; 18/20 en XL, cuyos modificadores terminan en "XG"). Entran como línea con cantidad 0,5 y precio por `precio_pila`, ligada a la maestra.
- **Líneas del pedido:** maestra + hijas ligadas con `iddetalle_pedido_master`; los modificadores además con `iddetalle_modificador` = la línea que modifican. La cantidad de las hijas es "por unidad" de la maestra (la tienda guarda el total ya multiplicado).
- **Horario por día:** `producto_horario` (una fila por producto; por cada día una bandera `S/N` y `hora_inicial_x`/`hora_final_x` como texto `HH:mm`).
- **Menú:** `configuracion_menu` es una cuadrícula 6×6 por multimenú; `menu` = casilla 1..36 = `fila*6 + columna + 1` (calcúlala, no la escribas a mano). Multimenús (`nombre_multimenu`): 1 Pizzas, 2 Gaseosas, 3 Descuentos, 4 Condimentos Otros, 5 Productos Nuevos, 6 Plataformas.

## 2. Lo que es solo del central

| Pieza | Qué es |
|---|---|
| `configuracion_menu.canal` | `TIENDA` (menú de las tiendas físicas) y `CONTACT` (menú del Contact Center). Llave única `uk_canal_casilla (canal, multimenu, fila, columna)`. `MotorCatalogo` filtra por canal (por defecto `CONTACT`). |
| `producto_horario_canal` | Igual que `producto_horario` + `canal` (`CONTACT`/`C`, `B` bot, `W` web, `T`…). **Sin fila para el canal rige el horario de la tienda**; con fila, manda. Hoy está vacía. `C` y `CONTACT` se tratan como el mismo canal. |
| `equivalencia_producto` | Puente **viejo → nuevo** (`PRODUCTO`, `ESPECIALIDAD`→tipo D, `SABOR`→G, `EXCEPCION`→P) con `idproducto_central`, `idespecialidad_central`, `idsabor_central`, `idexcepcion_central` → `idproducto_pos`. Generada desde `homologacion_producto`. |
| `excepcion_tienda` | Diferencias entre una tienda y el espejo **aprobadas a propósito** (hoy una: Grande Max 436 en Calasanz, horario). Sin declarar aquí, una diferencia es un defecto. |
| `comparacion`, `carga_log` | Resultado del comparador espejo↔11 tiendas y bitácora de cargas (la primera, 5-nov-2026, copió 22 tablas de Manrique Piloto). |
| `sombra_*`, `bak_*` | Auditoría del motor en sombra y respaldos (`bak_<cosa>_<fecha>`). No son catálogo. |
| `tiendaamericana` del central | Es la base de la **Bodega** (tienda 12), no es `pos_central`. Las migraciones estructurales de producto se aplican a las dos (ver `sql/2026_11_12_01_preguntas_forzadas_10_central.sql`). |

**Quién lee el catálogo:** `capaControladorCC/motor/CatalogoPos.cargar(con, esquema)` (productos, preguntas, opciones activas, incluidos, horarios base y por canal, descuentos generales); `MotorPedidoV1` cotiza con él (el mismo motor puede correr contra la base local de una tienda); `capaServicioCC/MotorCatalogo` expone `/MotorCatalogo?accion=menu|producto|tiendas&canal=` al Tomador de Pedidos; `MotorCotizar`, `MotorFinalizarPedido`, los `Traductor*` (BOT, Kuno, DiDi, Rappi), `ArnesSombra`. El modo lo decide `EnrutadorCanalesMotor` con `MODO_MOTOR_GLOBAL` (`LEGACY`/`PARALELO`/`NUEVO`), `MODO_MOTOR_<CANAL>` y `MOTOR_PILOTO_TIENDAS` en `general.parametros`.

**Cómo llega el pedido a la tienda:** `ConectorTiendaPos` envía el pedido cotizado, con ids de `pos_central` sin homologar, por HTTP POST a `FinalizarPedidoPixel` de la tienda. La tienda **vuelve a poner el precio con su propio catálogo** y liquida impuestos, inventario e impresión: por eso el catálogo de la tienda tiene que ser igual al de `pos_central`, o el total que ve el cliente no coincide con el que se cobra (es el primer criterio de la sombra).

**Quién escribe el catálogo: nadie desde código.** Ningún servlet hace INSERT/UPDATE/DELETE sobre las tablas de catálogo de `pos_central` (verificado 9-dic-2026; el código solo escribe pedido y sombra). **Todo cambio de catálogo se hace con un script SQL versionado.** No existe pantalla de administración de `pos_central`; la del POS (`VentProAdminProductos`) solo toca la base de su tienda.

## 3. Cómo se cambia un producto (flujo)

1. **Decide el alcance:** ¿solo central, solo tiendas o ambos? Lo normal es **ambos**. Si es solo del Contact Center, usa `configuracion_menu.canal='CONTACT'` o `producto_horario_canal`; no cambies el producto.
2. **Escribe el script del central** en `sql/AAAA_MM_DD_NN_nombre.sql` (carpeta del repo, no en `D:\tmp`). Idempotente (cada `UPDATE` con su condición actual, `INSERT … WHERE NOT EXISTS`), con la comprobación al final y, si borra o cambia, el cómo deshacerlo (ejemplo: `sql/2026_11_18_01_quitar_adiciones_lasagna_estofadas_central.sql`).
3. **Escribe el script gemelo de tiendas** en el repo del POS (`ProyectoTiendaAmericanaCliente/sql/`, con el mismo nombre y sufijo `_tienda`) y súmalo a su `manifiesto.txt`. Si el cambio es estructural (columna nueva), el POS necesita también la migración y que sus DAOs la entiendan.
4. **Respaldo y bitácora antes de escribir:** copia de las filas a `bak_<cosa>_<fecha>` y reversa a mano en `sql/respaldos/`.
5. **Aplica el central primero, mira, y luego tienda por tienda** (11; Manrique Piloto, id 11, es la tienda de referencia). Antes de escribir en una tienda, dile a Juan David **la lista de cambios en palabras**. Los hosts salen de `pizzaamericana.tienda.hosbd`.
6. **Verifica con el comparador** (`D:\tmp\pos_central\comparador.ps1`) que no quedan diferencias sin explicar entre `pos_central` y las 11 tiendas.
7. **Cierra en git:** commit y push **solo a `JuanDavidClaude`**. Nunca a `JuanDavid`.

## 4. Trampas (cada una costó tiempo)

- **Nunca unir `pizzaamericana.producto` con `pos_central.producto` por id.** Los ids del central viejo se reutilizaron: en 131 de 394 el mismo número es otro producto (334 es "Coca Cola 1.5 (ESP)" en el viejo y "Pollo Champiñon GD" en el nuevo). Todo cruce viejo↔nuevo pasa por `equivalencia_producto`.
- **`precio_pila`, `no_venta`, `control_comercial` son `binary(1)` y guardan el carácter `'0'`/`'1'`** (hex `30`/`31`), no el número. `no_venta = 1` no coincide con nada; usa `= 0x30` / `= 0x31` o `= '1'` (como hace `MotorCatalogo`). Lo mismo al escribir: `CAST('1' AS BINARY)` o literal `'1'`, jamás `1`. `promocion` y `empleado` son `'S'/'N'`.
- **`eleccion_forzada.precio` es TEXTO** (nombre de columna). Siempre entre comillas, `trim`, y mira que no traiga saltos de línea escondidos (`precio1\r\n`; `CatalogoPos.limpiarColumna` los quita al leer). Su `ideleccion_forzada` es autonumérico y **distinto por tienda**: compara y cruza por la clave natural `(idpregunta, idproducto)`, nunca por ese id ni con `CHECKSUM TABLE`.
- **`configuracion_menu` no tiene llave única por casilla en las tiendas** (en `pos_central` sí, por canal). Insertar dos veces la misma casilla deja un botón tapado e invisible: borra la casilla (por fila y columna, no por `menu`) antes de insertarla. El POS **no filtra por canal** al dibujar: nunca metas filas `CONTACT` en una tienda.
- **`producto_incluido`: dirección invertida** (ver sección 1). Revísala dos veces antes de insertar.
- **Una especialidad nueva nace sin modificadores:** hay que cargarle `producto_modificador_con/sin` copiando el juego de otra del mismo tamaño (`sql/2026_10_27_03_modificadores_especialidades_nuevas.sql` en el POS). Sin eso los botones CON/SIN quedan apagados.
- **Un cambio de precio contamina las comparaciones históricas** (el motor se valida contra pedidos pasados). Anota la fecha del cambio.
- **Acentos y `ñ`:** la base tiene codificación mezclada (verás "Champiñon" como `Champi�on`). Filtra por `idproducto`, nunca por nombre; para detectar texto dañado compara en HEX (`HEX(col) LIKE '%C383%'`), no con `LIKE '%Ã%'` (con collation `ai_ci` agarra la A normal). Escribe textos con acentos como literales hex (`CONVERT(0x… USING utf8mb3)`) o evita escribirlos.
- **Producto 411 vs 412 de domicilio:** el catálogo tiene `Domicilio ($3.000)` (411) y `Domicilio PA ($5.000)` (412); lo que realmente se cobra en el 100 % de los pedidos medidos el 6-nov fue el 412. Confirma cuál se quiere antes de tocarlos.
- **Las promociones son productos** (`promocion = 'S'`, `tipo P`), no excepciones. Crear una promoción = crear su producto + preguntas + (si el flujo viejo debe venderla) su mapeo en `equivalencia_producto`/`homologacion_producto`.
- **Horario del producto en el POS:** `validarHorarioProudcto` solo se aplica con `Sesion.biometriaRemota = 'S'` (por aclarar). El motor del central sí lo evalúa (advertencia `FUERA_DE_HORARIO`).
- **Descuentos generales:** el motor documenta tipos P/I/D pero los datos de `descuentos_generales` traen `N`, `R`, `D`. Verifica antes de apoyarte en el tipo.
- **Nunca bloquees `cliente`** ni corras consultas largas en horas pico; los pedidos viven en `pos_central.pedido`/`detalle_pedido` (ver las vistas `pizzaamericana.v_pedido_compatibilidad` y `v_detalle_pedido_compatibilidad`, que dan forma legada al pedido nuevo).

## 5. Pendientes conocidos

- Mapeo de un producto nuevo hacia el flujo viejo (Rappi/DiDi/BOT) cuando el flujo viejo siga vivo: decidir con Juan David quién lo mantiene.
- Un administrador del catálogo en el central (hoy solo scripts). Si se construye, debe escribir en `pos_central` **y** poder replicar a las 11 tiendas, o seguiría habiendo dos verdades.
- Sincronización automática espejo→tiendas: hoy no existe; es manual por script. El comparador existe para detectar el desvío, no para corregirlo.
- Plan de retiro del modelo viejo: `docs/skills/07_Plan_Maestro_Transicion_Desconexion_Legacy_y_Rediseno.md` (matriz de tablas deprecadas). `docs/skills/01_Catalogo_y_Menu_POS.md` es la visión para la tienda virtual; su tabla `tienda_producto_excepcion` es una propuesta, no existe.
