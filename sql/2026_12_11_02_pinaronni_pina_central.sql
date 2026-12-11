-- =====================================================================
-- La Pinaronni en el catalogo de costeo del central. 11-dic-2026.
-- Gemelo de ProyectoTiendaAmericanaCliente/sql/
--          2026_12_11_02_pinaronni_pina_y_separador_tienda.sql
--
-- inventarioamericana.producto_catalogo / producto_insumo son una COPIA
-- que ComposicionProductoDAO.traerDeTienda se trae de una tienda; sirven
-- para costear, no para descontar inventario. La Pinaronni no estaba en
-- esa copia -ni el producto ni la formula-, asi que no se podia costear.
-- Aqui se pone al dia con lo que quedo en las 11 tiendas: pasta,
-- pepperoni y queso de Peperoni y Queso, mas la Pina Artesanal (142) con
-- los gramos de la Hawaiana Artesanal del mismo tamano. Sin jamon.
--
-- El separador de Las 4 Estaciones ya quedo en 2 en la migracion
-- 2026_12_11_01 de este mismo repo.
--
-- Deshacer: borrar las filas de 617..620 en las dos tablas.
-- =====================================================================

INSERT INTO inventarioamericana.producto_catalogo
       (idproducto, descripcion, tamano, tipo_producto, idtienda_origen)
SELECT p.idproducto, p.descripcion, p.tamano, p.tipo_producto, 11
  FROM pos_central.producto p
 WHERE p.idproducto IN (617,618,619,620)
    ON DUPLICATE KEY UPDATE descripcion = VALUES(descripcion),
       tamano = VALUES(tamano), tipo_producto = VALUES(tipo_producto);

INSERT INTO inventarioamericana.producto_insumo (idproducto, iditem, cantidad)
VALUES (617,26,100),(617,17,100),(617,28,440),(617,142,260),
       (618,26, 85),(618,17, 85),(618,28,340),(618,142,230),
       (619,26, 70),(619,17, 70),(619,28,230),(619,142,110),
       (620,26, 50),(620,17, 45),(620,28,105),(620,142, 60)
    ON DUPLICATE KEY UPDATE cantidad = VALUES(cantidad);

-- Comprobacion: las cuatro Pinaronni costeadas (gramos por kilo / 1000).
SELECT pc.idproducto, pc.descripcion,
       GROUP_CONCAT(CONCAT(i.nombre_insumo,' ',pi.cantidad) ORDER BY i.nombre_insumo SEPARATOR ' | ') receta,
       ROUND(SUM(CASE WHEN i.unidad_medida='gramos' THEN pi.cantidad*i.costo_unidad/1000
                      ELSE pi.cantidad*i.costo_unidad END)) costo
  FROM inventarioamericana.producto_catalogo pc
  JOIN inventarioamericana.producto_insumo pi ON pi.idproducto = pc.idproducto
  JOIN inventarioamericana.insumo i ON i.idinsumo = pi.iditem
 WHERE pc.idproducto IN (617,618,619,620)
 GROUP BY 1,2 ORDER BY 1;

-- Reversa
-- DELETE FROM inventarioamericana.producto_insumo WHERE idproducto IN (617,618,619,620);
-- DELETE FROM inventarioamericana.producto_catalogo WHERE idproducto IN (617,618,619,620);
