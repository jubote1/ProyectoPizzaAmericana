-- ============================================================================
-- 2026_12_13_01_sincronizar_gaseosas_menu_contact.sql
--
-- Sincroniza en pos_central.configuracion_menu (canal = 'CONTACT') todas las
-- gaseosas y bebidas activas presentes en el menu de las tiendas (multimenu = 2,
-- canal = 'TIENDA'), incluyendo las presentaciones de $8.000 (1.5 Lts, etc.)
-- que puedan faltar en CONTACT. Respeta las exclusiones operativas de aguas
-- pequenas y sodas especiales en tiendas (506, 530, 531, 532, 533, 615).
--
-- Idempotente: puede ejecutarse multiples veces en el Central sin duplicar.
-- ============================================================================

INSERT IGNORE INTO pos_central.configuracion_menu (canal, multimenu, menu, fila, columna, idproducto)
SELECT 'CONTACT', t.multimenu, (t.fila * 6 + t.columna + 1), t.fila, t.columna, t.idproducto
  FROM pos_central.configuracion_menu t
  JOIN pos_central.producto p ON p.idproducto = t.idproducto
 WHERE t.canal = 'TIENDA'
   AND t.multimenu = 2
   AND (p.no_venta = 0 OR p.no_venta = '0' OR p.no_venta = 0x30)
   AND t.idproducto NOT IN (506, 530, 531, 532, 533, 615)
   AND NOT EXISTS (
       SELECT 1
         FROM pos_central.configuracion_menu c
        WHERE c.canal = 'CONTACT'
          AND c.multimenu = 2
          AND c.idproducto = t.idproducto
   );

-- Comprobacion: comparar multimenú 2 entre TIENDA y CONTACT
SELECT canal, COUNT(*) AS items_gaseosas
  FROM pos_central.configuracion_menu
 WHERE multimenu = 2
 GROUP BY canal;
