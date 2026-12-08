-- =====================================================================
-- Usuario pos_tienda en el MySQL de UNA tienda.  Ver docs/seguridad/01 y, para el POS, ProyectoTiendaAmericanaCliente/docs/seguridad/ACCESO_BASES_DE_DATOS.md.
--
-- Correr como root en el MySQL de la tienda. No cambia nada de lo que ya funciona:
-- root sigue igual; esto solo agrega un usuario.
--
-- ANTES: reemplazar <CLAVE_POS_TIENDA> (la misma en las 11 tiendas; la guarda sistemas).
--        24 caracteres o mas, letras y numeros. NO guardar este archivo con la clave puesta.
--
-- NO va en la carpeta sql/ del POS: esa carpeta la ejecuta el POS solo al arrancar.
-- =====================================================================

-- 0. Desde donde entra hoy root (solo lectura). Cada origen debe quedar cubierto abajo.
SELECT SUBSTRING_INDEX(host, ':', 1) AS origen, db, COUNT(*) AS conexiones
FROM information_schema.processlist
WHERE user = 'root'
GROUP BY origen, db;

-- 1. El usuario, desde los tres sitios por donde se llega a la tienda:
--    el mismo equipo, la red de la tienda y la VPN (Servicios, el central y las otras tiendas).
CREATE USER IF NOT EXISTS 'pos_tienda'@'localhost' IDENTIFIED BY '<CLAVE_POS_TIENDA>';
CREATE USER IF NOT EXISTS 'pos_tienda'@'192.168.%' IDENTIFIED BY '<CLAVE_POS_TIENDA>';
CREATE USER IF NOT EXISTS 'pos_tienda'@'172.19.%'  IDENTIFIED BY '<CLAVE_POS_TIENDA>';

-- 2. tiendaamericana: todo DENTRO del esquema. Incluye CREATE/ALTER/DROP/INDEX y procedimientos
--    porque el POS corre sus migraciones al arrancar (MigradorBD) y cambia el AUTO_INCREMENT de
--    pedido. "ALL ON esquema.*" NO da privilegios globales (SUPER, FILE, PROCESS, CREATE USER) ni
--    GRANT OPTION.
GRANT ALL PRIVILEGES ON tiendaamericana.* TO 'pos_tienda'@'localhost';
GRANT ALL PRIVILEGES ON tiendaamericana.* TO 'pos_tienda'@'192.168.%';
GRANT ALL PRIVILEGES ON tiendaamericana.* TO 'pos_tienda'@'172.19.%';

-- 3. general e inventarioamericana locales: solo datos. (Si el esquema no existe en esta tienda,
--    el GRANT igual se acepta y no hace nada.)
GRANT SELECT, INSERT, UPDATE, DELETE ON general.*             TO 'pos_tienda'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON general.*             TO 'pos_tienda'@'192.168.%';
GRANT SELECT, INSERT, UPDATE, DELETE ON general.*             TO 'pos_tienda'@'172.19.%';
GRANT SELECT, INSERT, UPDATE, DELETE ON inventarioamericana.* TO 'pos_tienda'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON inventarioamericana.* TO 'pos_tienda'@'192.168.%';
GRANT SELECT, INSERT, UPDATE, DELETE ON inventarioamericana.* TO 'pos_tienda'@'172.19.%';

-- 4. Verificar.
SHOW GRANTS FOR 'pos_tienda'@'192.168.%';
