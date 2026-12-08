-- =====================================================================
-- Usuario pos_central en el MySQL del CENTRAL (172.19.0.25).  Ver docs/seguridad/01 y, para el POS, ProyectoTiendaAmericanaCliente/docs/seguridad/ACCESO_BASES_DE_DATOS.md.
--
-- Es el usuario con que el POS de las tiendas entra al central. Correr como root, una sola vez.
-- No cambia nada de lo que ya funciona: root sigue igual.
--
-- ANTES: reemplazar <CLAVE_POS_CENTRAL> (distinta de la de pos_tienda; la guarda sistemas).
--        Con mayuscula, minuscula, numero y simbolo: validate_password MEDIUM la exige.
--        NO guardar este archivo con la clave puesta.
-- HECHO el 8-dic-2026 (clave en el archivo del escritorio de Juan David, para su gestor de claves).
-- =====================================================================

-- 0. Desde donde entra hoy root (solo lectura). Las tiendas llegan todas por la direccion de la
--    puerta de la VPN, por eso no se puede distinguir una tienda de otra por IP.
SELECT SUBSTRING_INDEX(host, ':', 1) AS origen, db, COUNT(*) AS conexiones
FROM information_schema.processlist
WHERE user = 'root'
GROUP BY origen, db;
SELECT USER, HOST, TOTAL_CONNECTIONS FROM performance_schema.accounts WHERE USER = 'root';

-- 1. Medido el 8-dic-2026 (performance_schema.accounts): root llega desde _gateway = 172.19.0.254
--    (la puerta de la VPN: todas las tiendas), localhost y 172.19.0.25 (procesos del mismo servidor).
--    Las tiendas quedan cubiertas con 172.19.%.
-- 1. El usuario, solo desde la VPN.  Si el paso 0 muestra a las tiendas entrando por otra red,
--    agregar ese host tambien.
CREATE USER IF NOT EXISTS 'pos_central'@'172.19.%' IDENTIFIED BY '<CLAVE_POS_CENTRAL>';

-- 2. Solo datos, en los tres esquemas que usa el POS. NO puede crear, cambiar ni borrar tablas.
--    Fase 5: bajar a permisos por tabla con la lista de lo que realmente usa.
GRANT SELECT, INSERT, UPDATE, DELETE ON pizzaamericana.*      TO 'pos_central'@'172.19.%';
GRANT SELECT, INSERT, UPDATE, DELETE ON general.*             TO 'pos_central'@'172.19.%';
GRANT SELECT, INSERT, UPDATE, DELETE ON inventarioamericana.* TO 'pos_central'@'172.19.%';

-- 3. Verificar.
SHOW GRANTS FOR 'pos_central'@'172.19.%';
