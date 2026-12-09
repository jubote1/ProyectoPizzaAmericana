# Diccionario de las tablas de producto (pos_central = tienda)

Verificado el 9-dic-2026 comparando las columnas de `pos_central` con las de `tiendaamericana` de Manrique Piloto: `producto`, `pregunta`, `eleccion_forzada`, `producto_incluido`, `producto_horario`, `producto_modificador_con`, `configuracion_menu`, `pedido` y `detalle_pedido` son **idénticas**. Este archivo es el mismo en los dos skills (`productos-pos-central` y `productos-tienda-pos`); si cambias uno, cambia el otro.

Las 22 tablas de catálogo (las que copió la carga del 5-nov-2026 y compara el comparador): `producto`, `pregunta`, `eleccion_forzada`, `producto_incluido`, `producto_horario`, `producto_modificador_con`, `producto_modificador_sin`, `producto_pregunta_adicion`, `configuracion_menu`, `nombre_multimenu`, `agrupador_menu`, `impuesto_x_producto`, `impuesto`, `item_inventario`, `item_inventario_x_producto`, `forma_pago`, `tipo_pedido`, `descuentos_generales`, `motivo_descuento`, `motivo_anulacion_pedido`, `horario_dia`, `producto_imagen`.

`[V]` = verificado en datos o código; `[D]` = deducido, sin confirmar.

## producto (PK `idproducto`)

| Columna | Qué es |
|---|---|
| `descripcion` (100), `descripcion_corta` (30), `impresion` (100), `textoboton` (100), `colorboton` | Nombre completo, nombre corto, texto del tiquete/comanda, texto del botón. `colorboton` está vacío en todos [V]. |
| `tipo_producto` | `P` principal/pizza/combo, `D` especialidad, `A` adición, `G` bebida, `MC` con, `MS` sin, `O` otros [V]. |
| `tamano` | Tamaño del producto (PZ, MD, GD, XL) [D]. |
| `precio1` … `precio10` | Diez columnas de precio. **`precio1` es el precio de la línea principal.** Las demás son "precios alternos" que cobra una opción cuando una pregunta la apunta por nombre (`eleccion_forzada.precio`). `precio10` suele ser el recargo de la especialidad (casi siempre 0; The Works GD $5.000, Peperoni y Queso GD $3.500) [V]. |
| `precio_puntos` | Precio en Puntos Pizza (producto redimible) [V]. |
| `precio_pila` (binary(1) `'0'`/`'1'`) | `1`: el producto cobra su `precio1`. `0`: no tiene precio propio, cobra la columna que indique la pregunta que lo ofrece (85 de las bebidas `G`) [V]. |
| `no_venta` (binary(1)) | `'1'` = fuera de venta (no sale en el menú ni en las opciones) [V]. |
| `idpreguntaforzada1` … `10` | Preguntas del producto, en orden; 0 = sin pregunta. Hasta 5 antes del 12-nov-2026, 10 desde entonces [V]. |
| `modificadorcon`, `modificadorsin` (int) | Número asociado a los botones CON/SIN (las pizzas `P` traen 2 en `modificadorcon`); parece el máximo de modificadores por línea [D]. |
| `mod_con_pregunta` (binary) | Los CON se eligen por mitad (cantidad y precio por mitad) [V en lectura de código]. |
| `multiple`, `cantidad_con` | Cantidad múltiple / cantidad de ingredientes CON; sin uso verificado [D]. |
| `promocion` (`S`/`N`) | Es una promoción: exige código de validación al cliente en el POS [V]. |
| `empleado` (`S`/`N`) | Producto de empleado (exige huella en tienda) [V]. |
| `id_producto_depende` | Solo se puede vender si el pedido ya tiene ese producto [V]. |
| `control_comercial` (binary), `comision` | Control comercial y comisión (apagados en todas las tiendas desde la homologación) [V]. |
| `control_diario` (`S`/`N`) | Producto de control diario de porciones [V]. |
| `dev_inventario_siempre`, `genera_observacion` (`S`/`N`) | Devuelve inventario al anular siempre / agrega su nombre a la observación del pedido [V]. |
| `iddesecho`, `souvenir`, `impresion_comanda`, `imagen` (blob) | Producto de desecho asociado; souvenir; destino de impresión de comanda; imagen del botón (la de `producto_imagen` es aparte) [D]. |

## pregunta (PK `idpregunta`)

`titulopregunta` (nombre interno), `descripcion` (texto que ve la caja), `obliga_eleccion`, `numero_minimo_eleccion`, `numero_maximo_eleccion`, `permite_dividir` (`>= 2` = mitades), `estado` (1 activa). Hoy 61 preguntas [V].

## eleccion_forzada (PK `ideleccion_forzada`, autonumérico, distinto por tienda)

`idpregunta`, `idproducto` (la opción **es un producto**), `precio` (varchar: **nombre de la columna** de precio del producto opción: `precio1`…`precio10`), `estado` (1 activa). Cobros usados hoy: `precio10` 382, `precio1` 237, `precio2` 102, `precio4` 92, `precio5` 45, `precio6` 35, `precio3` 25, `precio8` 1 [V]. Una opción puede estar en varias preguntas con columnas distintas.

## producto_incluido (PK `idproducto_incluido`)

`idproductoincluido` = el producto que **se vende**, `idproductoincluye` = el producto que **se agrega**, `cantidad`, `precio` (nombre de columna, normalmente `precio1`). Ejemplo: vender `Deditos Americanos` (4) agrega `Arequipe` (248) y `Chocolate` (454) [V].

## producto_modificador_con / producto_modificador_sin

PK `(idproducto, idproductocon)` / `(idproducto, idproductosin)`. Cada fila dice "este producto admite este CON/SIN"; los modificadores son productos `MC`/`MS` [V]. Hoy 132 productos tienen CON.

## producto_pregunta_adicion (PK `idproducto`, `idpregunta`)

Marca qué preguntas de un producto son de adiciones (2 filas en `pos_central`: preguntas 3 y 7) [V].

## producto_horario (PK `idproducto`) y producto_horario_canal (PK `idproducto`, `canal`; solo central)

Por cada día (`lunes`, `martes`, `miercoles`, `jueves`, `viernes`, `sabado`, `domingo`) una bandera `S/N` y `hora_inicial_{l,m,mi,j,v,s,d}` / `hora_final_{…}` como texto `HH:mm`. Los horarios son **por día** (la tienda) y el canal puede sobreescribirlos [V]. Cuidado con el formato: un `2":00` mal escrito ya se halló y corrigió en las 11 tiendas.

## configuracion_menu (PK `idconfiguracionmenu`)

`canal` (`TIENDA`/`CONTACT`), `multimenu` (1..6), `menu` (casilla 1..36), `fila` (0..5), `columna` (0..5), `idproducto`. `menu = fila*6 + columna + 1`. `nombre_multimenu (idmultimenu, nombre)`: 1 Pizzas, 2 Gaseosas, 3 Descuentos, 4 Condimentos Otros, 5 Productos Nuevos, 6 Plataformas [V]. El multimenú 6 es con el que la caja teclea a mano un pedido de plataforma si no hay internet; usa los mismos productos "Plat" en que caen los pedidos automáticos.

## agrupador_menu

Agrupadores del menú de pantallas del POS (Pedidos, Clientes, Inventarios, Seguridad, Productos). No son categorías de producto [V].

## impuesto, impuesto_x_producto

`impuesto (idimpuesto, descripcion, valorporcentaje)`; `impuesto_x_producto (idimpuesto_producto, idproducto, idimpuesto)`. La **tienda** liquida los impuestos al finalizar el pedido; el central no los calcula [V].

## item_inventario, item_inventario_x_producto

El inventario de insumos y la receta de descarga por producto vendido (`iditem`, `idproducto`, `cantidad`). Los ids de ítems coinciden entre tiendas porque comparten el mismo AUTO_INCREMENT, no porque haya sincronización [V].

## Otras

- `descuentos_generales (iddescuento, idproducto, valor_porcentaje, valor_pesos, tipo_descuento, hora_inicio, hora_final)`: descuento automático por producto y franja. Tipos vistos en datos: `N`, `R`, `D` (el motor documenta P/I/D: verificar).
- `forma_pago`, `tipo_pedido` (1 Domicilio, 2 Punto de Venta, 3 Para Llevar, 4 Virtual Recoger), `motivo_descuento`, `motivo_anulacion_pedido`, `horario_dia` (apertura y cierre por día de la tienda), `producto_imagen (idproducto, imagen)`.

## Solo central (`pos_central`)

`equivalencia_producto`, `excepcion_tienda`, `comparacion`, `carga_log`, `producto_horario_canal`, `sombra_caso`, `sombra_resultado`, `sombra_vivo`, `sombra_pedido_canal`, y respaldos `bak_*`. Detalle en `SKILL.md` sección 2.

## Solo tienda (`tiendaamericana` de cada POS)

`producto_cambio_log` y `configuracion_cambio_log` (bitácoras que el POS crea solo, una fila por columna cambiada), `parametro_nota`, y las tablas de operación (pedido, caja, inventario…) que no son catálogo.
