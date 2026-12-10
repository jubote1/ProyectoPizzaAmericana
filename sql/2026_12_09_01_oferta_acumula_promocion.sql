-- Base: pizzaamericana (servidor central). Un campo nuevo en cada oferta:
-- si su codigo se puede combinar con promociones. Por defecto NO, en todas.
-- Se puede correr varias veces: si la columna ya existe, no hace nada.
-- No importa si se corre antes o despues del war: sin la columna la regla queda apagada.

SET @existe := (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = 'pizzaamericana' AND table_name = 'oferta' AND column_name = 'acumula_promocion');

SET @sql := IF(@existe = 0,
  'ALTER TABLE pizzaamericana.oferta ADD COLUMN acumula_promocion CHAR(1) NOT NULL DEFAULT ''N''',
  'SELECT ''acumula_promocion ya existe'' AS aviso');

PREPARE s FROM @sql;
EXECUTE s;
DEALLOCATE PREPARE s;

-- Para permitir que una oferta especifica SI se combine (por ejemplo un bono que es plata),
-- se cambia en la pantalla de Ofertas, o:
-- UPDATE pizzaamericana.oferta SET acumula_promocion = 'S' WHERE idoferta = 0;
