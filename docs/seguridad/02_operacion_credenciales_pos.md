# 02 · Dejar un equipo POS sin root (paso a paso)

Para soporte, en la tienda o por AnyDesk. Unos 10 minutos por equipo. **No interrumpe la venta:**
mientras el equipo no esté configurado, el POS sigue entrando como antes.

## Antes, una sola vez por tienda (lo hace sistemas)

1. **Ver desde dónde entra hoy root**, en el MySQL de la tienda (solo lectura):
   ```sql
   SELECT SUBSTRING_INDEX(host, ':', 1) AS origen, db, COUNT(*) AS conexiones
   FROM information_schema.processlist WHERE user = 'root' GROUP BY origen, db;
   ```
   Cada origen que aparezca tiene que quedar cubierto por los `host` del usuario nuevo.
2. **Crear `pos_tienda`** con [sql/01_usuario_pos_tienda.sql](sql/01_usuario_pos_tienda.sql).
   La clave es la misma en todas las tiendas (ver el doc 01) y la guarda sistemas, no la tienda.
3. **Crear `pos_central` en el central**, solo la primera vez:
   [sql/02_usuario_pos_central.sql](sql/02_usuario_pos_central.sql).

Crear el usuario no cambia nada en la tienda: root sigue funcionando igual.

## En cada equipo POS

Requisito: el jar del POS de diciembre de 2026 o posterior (trae `CifradoCredenciales`).

1. Copiar `scripts\credenciales_bd.bat` del repositorio del POS a la carpeta del jar
   (`C:\Program Files\POSPM\`).
2. Correrlo **como administrador**. El script:
   - crea la llave del equipo en `C:\ProgramData\POSPM\pospm.llave` (si ya existe, no la toca) y le
     ajusta los permisos;
   - pide la clave de `pos_tienda` y la de `pos_central` dos veces cada una, **sin mostrarlas**;
   - muestra las 4 líneas que hay que pegar en `pospm.properties`.
3. Pegar las 4 líneas al final de `C:\Program Files\POSPM\pospm.properties` y guardar. El Bloc de
   notas tiene que estar abierto como administrador.
4. Volver al script y presionar una tecla. Prueba las dos conexiones y tiene que decir:
   ```
   == TIENDA  jdbc:mysql://192.168.2.20/tiendaamericana
      credencial: archivo:pos_tienda
      OK, entro como pos_tienda@192.168.%
   == CENTRAL  jdbc:mysql://172.19.0.25/pizzaamericana
      credencial: archivo:pos_central
      OK, entro como pos_central@172.19.%
   ```
5. Cerrar y abrir el POS. En la traza del día, la línea `INICIO` tiene que decir
   `cred tienda=archivo:pos_tienda central=archivo:pos_central`.

Si no se puede usar el `.bat`, los mismos pasos a mano:

```bat
java -cp PizzaAmericanaCliente-windows.jar capaConexionPOS.CifradoCredenciales llave
java -cp PizzaAmericanaCliente-windows.jar capaConexionPOS.CifradoCredenciales cifrar
java -cp PizzaAmericanaCliente-windows.jar capaConexionPOS.CifradoCredenciales probar
```

## Si algo sale mal

| Síntoma | Qué hacer |
|---|---|
| `probar` dice `Access denied for user 'pos_tienda'` | La clave no es la misma con que se creó el usuario, o el `host` del equipo no está cubierto. Ver el paso 1 de "Antes". |
| `probar` entra pero el POS falla al guardar algo | Falta un permiso. El POS sigue funcionando con root si se borran las 4 líneas. Anotar el error y avisar a sistemas. |
| `no se pudo descifrar` | Se copió el `ENC:` de otro equipo. Cada equipo cifra con su propia llave: volver a correr el `.bat` en ese equipo. |
| Se borró o dañó la llave | Correr el `.bat` otra vez: crea llave nueva y se cifra de nuevo. |

**Deshacer en un equipo:** borrar las 4 líneas de `pospm.properties` y reiniciar el POS. Vuelve a
entrar como antes. Esto sirve solo mientras dure la fase 1 del [plan](03_plan_gradual.md).

## Cambiar la clave (rotación)

1. Sistemas cambia la clave en MySQL: `ALTER USER 'pos_tienda'@'192.168.%' IDENTIFIED BY '...'`,
   y lo mismo para cada `host`.
2. En cada equipo se vuelve a cifrar (paso 2, solo la clave que cambió) y se reemplaza la línea.

Mientras se hace, los equipos que todavía tengan la clave vieja no entran. Por eso se rota de noche,
o con un usuario nuevo en paralelo (`pos_tienda2`) que se activa equipo por equipo.
