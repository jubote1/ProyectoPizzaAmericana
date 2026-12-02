-- ---------------------------------------------------------------------------
-- Quita las marcas SOSPECHOSO por IP + navegador que siguio creando el
-- vigilante del servidor, sin actualizar, despues del 29-nov-2026.
--
-- La pagina web le pega al central desde una sola IP, asi que esas marcas caen
-- sobre clientes normales: de las 32 que habia el 2-dic, ninguna venia de un
-- telefono repetido. No toca las marcas por TELEFONO ni por CANAL, ni los
-- premios bloqueados a mano.
--
-- Autorizado por Juan David el 2-dic-2026.
-- Reversible: las filas quedan en el respaldo. Idempotente.
-- ---------------------------------------------------------------------------

create table if not exists pizzaamericana.respaldo_sospechoso_navegador_20261202 (
  idresultado int primary key,
  regla       varchar(20),
  motivo      varchar(200),
  fecha_marca timestamp null
);

insert ignore into pizzaamericana.respaldo_sospechoso_navegador_20261202
       (idresultado, regla, motivo, fecha_marca)
select idresultado, regla, motivo, fecha_marca
  from pizzaamericana.premio_sospechoso where regla = 'NAVEGADOR';

-- Solo se borra lo que ya quedo respaldado.
delete s
  from pizzaamericana.premio_sospechoso s
  join pizzaamericana.respaldo_sospechoso_navegador_20261202 b on b.idresultado = s.idresultado
 where s.regla = 'NAVEGADOR';

-- Verificacion.
select (select count(*) from pizzaamericana.respaldo_sospechoso_navegador_20261202) as respaldadas,
       (select count(*) from pizzaamericana.premio_sospechoso where regla = 'NAVEGADOR') as quedan_por_ip,
       (select count(*) from pizzaamericana.premio_sospechoso where regla <> 'NAVEGADOR') as otras_marcas;
