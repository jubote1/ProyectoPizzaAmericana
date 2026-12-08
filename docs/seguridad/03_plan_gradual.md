# 03 · Plan gradual: sacar a root de todos los sistemas

Dos condiciones: **ninguna tienda se cae** y **no se demora meses**. Cada fase tiene una
condición de salida que se puede medir, y la red de seguridad (la credencial heredada) solo se quita
cuando todo dice que ya no se usa.

## Fase 1 — El POS lee credenciales cifradas *(hecho en el código, 8-dic-2026)*

- `CredencialesBD` + `CifradoCredenciales` en el POS (rama `pruebaClaude`).
- Si un equipo **no** tiene las líneas nuevas, el POS entra como antes (root) y lo anota en la traza:
  `cred tienda=heredada(sin configurar)`.
- **Este jar se puede repartir a las 11 tiendas ya.** No cambia nada en un equipo hasta que se
  configure.

**Despliegue, en este orden:**

| Paso | Dónde | Impacto |
|---|---|---|
| 1. Crear `pos_central` en el central | central | ninguno |
| 2. Crear `pos_tienda` en **Bello** y configurar sus equipos (`ProyectoTiendaAmericanaCliente/docs/seguridad/ACCESO_BASES_DE_DATOS.md`) | Bello | ninguno si `probar` da OK |
| 3. Dejar Bello 2 o 3 días en operación normal | — | — |
| 4. Revisar la traza de Bello: `cred ...=archivo` y ningún error de permisos | — | — |
| 5. Las otras 10 tiendas, 3 o 4 por día | tiendas | ninguno |

**Salida de la fase 1:** las 11 tiendas, en todos sus equipos, dicen
`cred tienda=archivo:pos_tienda central=archivo:pos_central`.

**Probar la fase 3 antes de tiempo, equipo por equipo:** con `bd.heredada=NO` en el
`pospm.properties`, ese equipo ya no puede volver a root. Si algo falta, se nota ahí, y se quita la
línea.

## Fase 2 — Los otros sistemas *(en paralelo con la fase 1)*

Mismo esquema: credencial fuera del código, cifrada, con un usuario propio.

| Sistema | Qué tiene hoy | Qué se hace | Ojo con |
|---|---|---|---|
| **Servicios** (procesos por lote) | root en `ConexionSer/ConexionBaseDatos.java`, **y usa las clases del POS** para conectarse a las tiendas | 1) arrancar con `-Dpospm.credenciales=<archivo>` y `-Dpospm.llave=<llave>` del servidor; con eso las clases del POS que usa toman `pos_tienda`. 2) Su propia conexión al central pasa a `svc_servicios`. | Corre las migraciones en las 12 tiendas (`AplicarScriptTiendas`): ese proceso sí necesita permisos de tablas en `tiendaamericana`. |
| **ProyectoTiendaAmericana** (servicios web de la tienda: SONO QR, tercerizados, envío de pedidos desde el central) | root en `capaConexion/ConexionBaseDatos.java`: `localhost/tiendaamericana`, `172.19.0.25/pizzaamericana` y `192.168.0.25/general` (IP vieja del central) | Se copian `CredencialesBD` y `CifradoCredenciales` a `capaConexion` y se leen del mismo `pospm.properties` y de la misma llave del equipo donde corre. Usa `pos_tienda` y `pos_central`. | Corre como servicio de Windows (Tomcat): hay que confirmar con qué cuenta, para que pueda leer la llave. Corregir de paso la IP `192.168.0.25`. |
| **Central** (`ProyectoPizzaAmericana`) | root en `conexionCC/ConexionBaseDatos.java` | Usuario `app_central`. La credencial va en la configuración de Tomcat o en un archivo fuera del `.war`, con el mismo cifrado. | Servicios compila el central como proyecto: el cambio le llega a los dos. |
| **Scripts Node** (`scripts_servidor/server.js`, `consumidor.js`) | root en el código | Variables de entorno del servicio, con un usuario propio de solo lo que usan. | Tienen copias `.bak` con la clave: borrarlas del repositorio. |

**Salida de la fase 2:** ningún sistema tiene la clave en el código, y en el central
`information_schema.processlist` ya no muestra conexiones de `root` que no sean de una persona.

## Fase 3 — Quitar la red de seguridad

- Se borran `HEREDADA_USUARIO` y `HEREDADA_CLAVE` de `CredencialesBD` (están marcadas
  `// FASE 3`). Desde ahí, un equipo sin configurar **no entra**, y lo dice.
- Lo mismo en los demás sistemas.

**Entra cuando:** las fases 1 y 2 tienen su condición de salida cumplida.

## Fase 4 — Cambiar la clave de root

Root sigue igual hasta aquí a propósito: si se cambiara antes, se caería todo lo que aún no migró.
Como la clave vieja quedó en el historial de git de cuatro repositorios, **esta fase no es
opcional**.

1. Clave nueva y larga para root, que la guarda solo sistemas.
2. Root solo desde `localhost` (y desde el equipo de administración, si hace falta):
   `DROP USER 'root'@'%'` donde exista, después de confirmar en `processlist` que nadie lo usa.
3. En las 11 tiendas y en el central.

## Fase 5 — Ajustar (sin prisa)

- `pos_central`: pasar de permisos por esquema a permisos por tabla, con la lista de lo que
  realmente usa (sale de la traza SQL del POS y de `performance_schema`).
- Clave distinta de `pos_tienda` por tienda (Servicios con una credencial por tienda).
- Usuario aparte solo para las migraciones, para que el día a día del POS no pueda cambiar tablas.
- Rotación programada de claves: cada 6 meses, o de inmediato si sale un empleado de sistemas.

## Seguimiento

| Fase | Estado | Fecha |
|---|---|---|
| 1. POS con credenciales cifradas | código listo en `pruebaClaude`; `pos_central` en el central y `pos_tienda` en las 11 tiendas, creados y probados (8-dic); Bello: primer equipo configurado | 8-dic-2026 |
| 2. Servicios, ProyectoTiendaAmericana, central, Node | pendiente | |
| 3. Quitar la heredada | pendiente | |
| 4. Cambiar la clave de root | pendiente | |
| 5. Ajustes | pendiente | |
