-- =====================================================================
-- Quien puede ver la pantalla de Estado de Datafonos
-- 2026-12-09
--
-- POR QUE
-- La pantalla existe (idpantalla 27, modulo Monitoreo) y esta activa, pero
-- solo la tienen tres roles: Operario, Lider Administrativo y
-- Superadministrador. El ADMINISTRADOR DE TIENDA no la ve, y es justo quien
-- esta parado en la tienda cuando alguien pregunta si hay datafono libre.
-- Monitoreo Operativo tampoco, y su trabajo es exactamente mirar esto.
--
-- Es una pantalla de SOLO LECTURA: muestra cuales datafonos estan libres y
-- cuales salieron. No deja mover nada.
--
-- Administrador de Tienda ve solo su tienda; eso ya lo resuelve el filtro de
-- tiendas de la pantalla, no esta tabla.
--
-- Idempotente. Para devolverlo:
--   delete from rol_pantalla where idpantalla = 27 and idrol in (4, 11);
-- =====================================================================

insert into rol_pantalla (idrol, idpantalla)
select 4, 27 from dual
where not exists (select 1 from rol_pantalla where idrol = 4 and idpantalla = 27);

insert into rol_pantalla (idrol, idpantalla)
select 11, 27 from dual
where not exists (select 1 from rol_pantalla where idrol = 11 and idpantalla = 27);

-- Verificacion
select r.idrol, r.nombre as rol
  from rol r join rol_pantalla rp on rp.idrol = r.idrol
 where rp.idpantalla = 27
 order by r.idrol;
