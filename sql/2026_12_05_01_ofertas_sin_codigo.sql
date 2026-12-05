-- ---------------------------------------------------------------------------
-- Anula las filas de oferta_cliente que no tienen codigo promocional.
--
-- EL PROBLEMA. GetValidarCodigoPromocional buscaba el codigo tal cual llegara.
-- Con el campo en blanco, la consulta encontraba estas filas -que tienen
-- codigo_promocion = ''- y respondia OK con la oferta de OTRO cliente.
-- Comprobado el 2026-12-05 contra el servicio en vivo: pedirle un codigo vacio
-- devolvia idofertacliente 136869 del cliente 614719.
--
-- Ya esta cerrado en el codigo (PromocionesCtrl rechaza el codigo en blanco
-- antes de consultar, central bdb78fa y siguiente). Esto cierra tambien el lado
-- de los datos, que es mas barato que confiar en que ningun otro camino repita
-- el descuido.
--
-- SON CINCO Y ESTAN VACIAS: las cinco tienen idoferta = 0 -o sea que no apuntan
-- a ninguna oferta-, sin fecha de caducidad y sin observacion, de tres clientes,
-- creadas entre enero de 2025 y julio de 2026. No le quitan nada a nadie.
--
-- NO SE BORRAN, se marcan anulada = 'S': asi quedan fuera de toda consulta y la
-- fila se conserva. Para devolverlas, poner 'N' con el respaldo de abajo.
--
-- Idempotente.
-- ---------------------------------------------------------------------------

create table if not exists pizzaamericana.respaldo_oferta_sin_codigo_20261205 (
  idofertacliente int primary key,
  idoferta        int,
  idcliente       int,
  anulada         char(1),
  fecha_respaldo  timestamp default current_timestamp
);

insert ignore into pizzaamericana.respaldo_oferta_sin_codigo_20261205
       (idofertacliente, idoferta, idcliente, anulada)
select idofertacliente, idoferta, idcliente, anulada
  from pizzaamericana.oferta_cliente
 where ifnull(codigo_promocion,'') = '';

update pizzaamericana.oferta_cliente
   set anulada = 'S'
 where ifnull(codigo_promocion,'') = ''
   and anulada <> 'S';

-- Verificacion: no debe quedar ninguna disponible sin codigo.
select count(*) as 'filas sin codigo',
       sum(anulada = 'S') as 'anuladas',
       sum(anulada <> 'S') as 'debe dar cero'
  from pizzaamericana.oferta_cliente
 where ifnull(codigo_promocion,'') = '';

select count(*) as respaldadas from pizzaamericana.respaldo_oferta_sin_codigo_20261205;
