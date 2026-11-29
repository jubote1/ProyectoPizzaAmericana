-- ---------------------------------------------------------------------------
-- Apaga la regla NAVEGADOR y borra los 11 falsos positivos que dejo.
--
-- QUE PASO. La regla agrupaba por IP + navegador suponiendo que el visitante
-- le pega al central desde su propio celular. NO ES ASI: la pagina de
-- pizzaamericana.co llama al central de servidor a servidor. Medido el
-- 29-nov-2026 sobre las primeras 321 filas de encuesta_origen:
--
--   ip                      172.19.0.254, UNA sola, en las 321
--   X-Forwarded-For         viene en las 321, pero con UN solo valor
--   User-Agent              viene, con UN solo valor
--   Referer                 no viene nunca
--
-- O sea que hoy el central NO PUEDE distinguir un visitante de otro. Con una
-- sola llave para todo el mundo, la regla junta a todos los clientes de una
-- tienda en un dia y, al pasar de 5, marca sus premios como si fueran una
-- tanda. Fue exactamente lo que ocurrio: 11 premios marcados en 6 tiendas, con
-- 11 telefonos distintos, repartidos entre 136 y 526 minutos. Son clientes
-- normales.
--
-- No hubo plata retenida -marcar no bloquea- pero la pantalla de dispersion
-- mostraba sospecha donde no la hay, que es justo lo que le quita valor a la
-- marca.
--
-- QUE SE HACE. Se borra lo marcado por NAVEGADOR y se apaga la regla con un
-- parametro. Las otras dos siguen: TELEFONO -la que encontro los 16 casos
-- reales- y CANAL.
--
-- CUANDO SE VUELVE A PRENDER: cuando la pagina reenvie la IP real del visitante
-- en X-Forwarded-For. Es el mismo pendiente de la firma del QR. Ahi esta regla
-- pasa a ser la mas dificil de esquivar, porque cambiar el telefono en el
-- formulario es gratis y cambiar de equipo no.
--
-- Reversible: las filas borradas se guardan en el respaldo de abajo.
-- Idempotente.
-- ---------------------------------------------------------------------------

create table if not exists pizzaamericana.respaldo_sospechoso_navegador_20261129 (
  idresultado int primary key,
  regla       varchar(20),
  motivo      varchar(200),
  fecha_marca timestamp null
);

insert ignore into pizzaamericana.respaldo_sospechoso_navegador_20261129
       (idresultado, regla, motivo, fecha_marca)
select idresultado, regla, motivo, fecha_marca
  from pizzaamericana.premio_sospechoso where regla = 'NAVEGADOR';

delete from pizzaamericana.premio_sospechoso where regla = 'NAVEGADOR';

-- El interruptor. 'N' = no usar la regla por IP + navegador. Lo lee
-- PremioSospechosoDAO y el proceso por lote; con 'N' ni siquiera consultan.
insert into general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
select 'VIGILANTEENCUESTA_NAVEGADOR', 0, 'N', 0
 where not exists (select 1 from general.parametros
                    where valorparametro = 'VIGILANTEENCUESTA_NAVEGADOR');

update general.parametros set valortexto = 'N'
 where valorparametro = 'VIGILANTEENCUESTA_NAVEGADOR' and valortexto <> 'N';

-- Verificacion.
select regla, count(*) as premios_marcados
  from pizzaamericana.premio_sospechoso group by regla;

select valorparametro, valortexto,
       case when valortexto = 'N' then 'regla por navegador APAGADA'
            else 'PRENDIDA' end as estado
  from general.parametros where valorparametro = 'VIGILANTEENCUESTA_NAVEGADOR';

select count(*) as respaldados from pizzaamericana.respaldo_sospechoso_navegador_20261129;
