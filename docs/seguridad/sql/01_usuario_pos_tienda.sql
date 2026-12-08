-- =====================================================================
-- Usuario pos_tienda en el MySQL de UNA tienda.  Ver docs/seguridad/01 y, para el POS, ProyectoTiendaAmericanaCliente/docs/seguridad/ACCESO_BASES_DE_DATOS.md.
--
-- Correr como root en el MySQL de la tienda. No cambia nada de lo que ya funciona:
-- root sigue igual; esto solo agrega un usuario.
--
-- ANTES: reemplazar <CLAVE_POS_TIENDA> (la misma en las 11 tiendas; la guarda sistemas).
--        24 caracteres o mas, con mayuscula, minuscula, numero y simbolo (-_.!#*@): el central
--        tiene validate_password MEDIUM y rechaza claves sin simbolo. NO guardar este archivo con la clave puesta.
--
-- NO va en la carpeta sql/ del POS: esa carpeta la ejecuta el POS solo al arrancar.
-- =====================================================================

-- 0. Desde donde entra root (solo lectura). processlist muestra lo de este momento (correrlo en
--    hora de operacion); accounts, todo desde que arranco MySQL. Cada origen debe quedar cubierto.
SELECT SUBSTRING_INDEX(host, ':', 1) AS origen, db, COUNT(*) AS conexiones
FROM information_schema.processlist
WHERE user = 'root'
GROUP BY origen, db;
SELECT USER, HOST, TOTAL_CONNECTIONS FROM performance_schema.accounts WHERE USER = 'root';

-- 1. El usuario, desde el mismo equipo y desde la red de la tienda.
--    Medido en Bello (8-dic-2026, performance_schema.accounts): root entra solo desde localhost
--    (el POS del servidor), 192.168.2.17 (otro POS) y 192.168.2.254 (la puerta de la red: por ahi
--    llegan el central, Servicios y las otras tiendas, ya traducidos a la IP de la tienda).
--    Si en una tienda el paso 0 muestra origenes 172.19.x, agregar tambien 'pos_tienda'@'172.19.%'.
--    HECHO 8-dic-2026 en las 11: localhost + 192.168.% en America, Calasanz, Itagui, La Mota,
--    Envigado, Pilarica, San Antonio y Bello; localhost + 172.19.% en Manrique, Manrique Piloto y
--    Niquia (su red es 172.19.x); Bodega usa el MySQL del central: solo 172.19.% (sin localhost).
CREATE USER IF NOT EXISTS 'pos_tienda'@'localhost' IDENTIFIED BY '<CLAVE_POS_TIENDA>';
CREATE USER IF NOT EXISTS 'pos_tienda'@'192.168.%' IDENTIFIED BY '<CLAVE_POS_TIENDA>';

-- 2. tiendaamericana: todo DENTRO del esquema. Incluye CREATE/ALTER/DROP/INDEX y procedimientos
--    porque el POS corre sus migraciones al arrancar (MigradorBD) y cambia el AUTO_INCREMENT de
--    pedido. "ALL ON esquema.*" NO da privilegios globales (SUPER, FILE, PROCESS, CREATE USER) ni
--    GRANT OPTION.
GRANT ALL PRIVILEGES ON tiendaamericana.* TO 'pos_tienda'@'localhost';
GRANT ALL PRIVILEGES ON tiendaamericana.* TO 'pos_tienda'@'192.168.%';

-- 3. general e inventarioamericana locales: solo datos. (Si el esquema no existe en esta tienda,
--    el GRANT igual se acepta y no hace nada.)
GRANT SELECT, INSERT, UPDATE, DELETE ON general.*             TO 'pos_tienda'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON general.*             TO 'pos_tienda'@'192.168.%';
GRANT SELECT, INSERT, UPDATE, DELETE ON inventarioamericana.* TO 'pos_tienda'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON inventarioamericana.* TO 'pos_tienda'@'192.168.%';

-- 4. Verificar.
SHOW GRANTS FOR 'pos_tienda'@'192.168.%';
