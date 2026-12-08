# 01 · Acceso a las bases de datos

## Cómo estaba (hasta diciembre de 2026)

Todos los sistemas entraban a MySQL como **`root`**, con la clave **escrita en el código**:

| Sistema | Archivo | Bases |
|---|---|---|
| POS (`ProyectoTiendaAmericanaCliente`) | `capaConexionPOS/ConexionBaseDatos.java` | tienda, central, otras tiendas |
| Servicios de la tienda (`ProyectoTiendaAmericana`) | `capaConexion/ConexionBaseDatos.java` | tienda, central, general |
| Servicios (procesos por lote) | `ConexionSer/ConexionBaseDatos.java` y **las clases del POS** | central y las 11 tiendas |
| Central (`ProyectoPizzaAmericana`) | `conexionCC/ConexionBaseDatos.java` | central |
| Scripts Node del servidor | `scripts_servidor/server.js`, `consumidor.js` | central |

**Por qué es grave:** cualquiera con el jar, con el código o con acceso al repositorio tiene la
clave de root de todas las bases. Con root se puede borrar todo, leer los datos de los clientes,
crear usuarios y apagar el servidor. Y como la clave está en el historial de git, **quitarla del
código no basta: hay que cambiarla** (fase 4 del [plan](03_plan_gradual.md)).

## Cómo queda

### 1. Un usuario por sistema, con lo mínimo

| Usuario | Dónde existe | Desde dónde | Permisos |
|---|---|---|---|
| `pos_tienda` | MySQL de cada tienda | `localhost`, la red de la tienda (`192.168.%`) y la VPN (`172.19.%`) | `tiendaamericana`: todo **dentro del esquema** (incluye crear y modificar tablas, porque el POS corre sus migraciones al arrancar). `general` e `inventarioamericana` locales: leer y escribir datos. **Nada global**: ni `SUPER`, ni `FILE`, ni `GRANT`, ni `mysql.*`. |
| `pos_central` | MySQL del central | la VPN (`172.19.%`) | `pizzaamericana`, `general`, `inventarioamericana`: leer y escribir datos. **No puede cambiar tablas.** |
| `svc_servicios` *(fase 2)* | central y tiendas | el servidor de Servicios | lo que usen los procesos por lote |
| `app_central` *(fase 2)* | central | el servidor del central | lo que use el central |

Plantillas: [sql/01_usuario_pos_tienda.sql](sql/01_usuario_pos_tienda.sql) y
[sql/02_usuario_pos_central.sql](sql/02_usuario_pos_central.sql).

**Por qué `pos_tienda` puede cambiar tablas de la tienda:** el POS aplica solo las migraciones de
`sql/` al arrancar (`MigradorBD`), que crean y borran tablas y procedimientos, y además hace
`ALTER TABLE pedido AUTO_INCREMENT` al cambiar la numeración. Quitarle eso rompe las
actualizaciones. Separar un usuario solo para migraciones es una mejora posible más adelante.

**Por qué la clave de `pos_tienda` es la misma en las 11 tiendas, por ahora:** Servicios y el POS
consultan otras tiendas (`obtenerConexionBDTiendaRemota`) con una sola credencial. Tener una clave
por tienda exige que Servicios sepa cuál usar con cada una. Queda para después (fase 5).

### 2. La clave nunca va en el código

El usuario y la clave van en el archivo de configuración del equipo:

```properties
# C:\Program Files\POSPM\pospm.properties
bd.tienda.usuario=pos_tienda
bd.tienda.clave=ENC:v1:mlSNE8PgHtm4O...
bd.central.usuario=pos_central
bd.central.clave=ENC:v1:Q1x0hT9Z2b...
```

Si el sistema corre en un servidor (Servicios), se le indica otro archivo con
`-Dpospm.credenciales=<ruta>` o la variable `POSPM_CREDENCIALES`.

### 3. La clave va cifrada

- **Algoritmo:** AES-256-GCM, con un vector distinto cada vez. Cifrar dos veces la misma clave da
  dos textos distintos, y si alguien le cambia un solo carácter al texto ya no descifra.
- **La llave** son 32 bytes al azar en un archivo aparte, uno por equipo:
  `C:\ProgramData\POSPM\pospm.llave` en Windows y `~/.pospm/pospm.llave` en Linux. Se crea una sola
  vez y **nunca se sobrescribe**. Si se pierde, se generan una llave y un cifrado nuevos.
- **Permisos de la llave (Windows):** pueden leerla SYSTEM, Administradores y Usuarios del equipo;
  modificarla, solo SYSTEM y Administradores. El `.bat` de soporte los deja así.
- **Una clave plana en el archivo se ignora a propósito.** El POS la rechaza y lo deja anotado en la
  traza.
- **El código:** `capaConexionPOS.CifradoCredenciales` (cifra, descifra y es la herramienta de
  consola) y `capaConexionPOS.CredencialesBD` (lee el archivo y arma la conexión).

### Qué protege esto y qué no

**Protege contra lo que de verdad pasa:**
- Que el `pospm.properties` circule por WhatsApp, por correo, en un kit de instalación, en una foto
  o en un respaldo. Sin la llave de ese equipo, el texto cifrado no sirve.
- Que alguien copie los archivos a otro equipo: la llave es de cada equipo.
- Que alguien saque la clave del jar o del repositorio: ya no está ahí.
- Y si una clave se filtra igual, ya no es root. Con ella no se pueden borrar esquemas ni crear
  usuarios, ni tocar otras bases.

**No protege contra:** alguien con control de administrador del equipo de la tienda. El POS
tiene que poder descifrar la clave para conectarse, así que quien controle el equipo también puede.
Ningún programa de escritorio que se conecte directo a MySQL lo puede evitar. Para eso están el
permiso mínimo, las direcciones permitidas en MySQL y el cambio periódico de clave.

## Cómo se ve si un equipo ya quedó bien

La línea `INICIO` de la traza del POS (`~/.pospm/log/traza-AAAA-MM-DD.log`) dice de dónde salió
cada credencial:

```
INICIO | tienda=2 host=192.168.2.20 ... cred tienda=archivo:pos_tienda central=archivo:pos_central
```

| Dice | Significa |
|---|---|
| `archivo:pos_tienda` | Bien: usuario propio, clave cifrada. |
| `heredada(sin configurar)` | Todavía no se configuró este equipo; sigue entrando como root. |
| `heredada(...plana y se ignora)` | Alguien puso la clave sin cifrar. Volver a cifrarla. |
| `heredada(no se pudo descifrar...)` | La llave no es la de este equipo, o el texto está dañado. |
| `NINGUNA (...)` | Está puesto `bd.heredada=NO` y falta configurar: el POS no entra. |
