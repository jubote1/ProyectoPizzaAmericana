-- =====================================================================
-- Tu año en Pizza Americana - perfil de gusto por persona
-- 2026-12-09
--
-- Deja en crm.ano_gusto los dos sabores que mas pidio cada persona en el
-- año y su bebida favorita. Idempotente: se puede correr las veces que sea.
--
-- POR QUE ES UN PROCESO POR LOTE Y NO UNA CONSULTA AL VUELO
-- Son mas de 2 millones de renglones de detalle en un año. Esto no se
-- calcula mientras alguien espera un correo.
--
-- LAS DOS PUNTAS GUARDAN EL SABOR DISTINTO -- OJO CON ESTO
--   * TIENDA (datamart): el sabor es un PRODUCTO tipo 'D' del catalogo
--     pos_central ("Hawaiana Artesanal XL"). Hay que quitarle el tamaño:
--     XL / GD / MD / PZ son EL MISMO SABOR. Sin eso, a quien pidio la
--     Hawaiana en tres tamaños se le parte el favorito en tres y gana otro.
--   * CENTRAL (pizzaamericana): el sabor va en detalle_pedido.idespecialidad1
--     y idespecialidad2 (son dos por las mitades), contra la tabla
--     especialidad. El idproducto de la linea es la PIZZA, no el sabor.
--
-- LA MISMA GASEOSA APARECE CON VARIOS NOMBRES -- VERIFICADO 2026-12-09
-- "Coca Cola Zero 1.5 Lts" y "Coca Cola Zero 1.5 Lts(ESP)" son la MISMA
-- bebida. Sin normalizar eran 13.993 renglones partidos en dos, y a quien
-- tomo 4 de una y 3 de la otra le salia 4 en vez de 7 -- o peor, le ganaba
-- otra bebida el puesto de favorita. Por eso a las bebidas se les quita lo
-- que va del parentesis en adelante y el sufijo de plataforma (DIDI/RAPPI).
-- Los SABORES no tienen ese problema: ni uno solo trae parentesis.
--
-- LOS DOS CATALOGOS DE PRODUCTO NO SON EL MISMO -- VERIFICADO 2026-12-09
-- El idproducto del central es de pizzaamericana.producto; el de la tienda
-- es de pos_central.producto. El id 302 es "GD Un Ingrediente Volante" en
-- uno y "Platano maduro Promo" en el otro. Cruzar la punta equivocada NO
-- da error: da el producto que no es.
--
-- Los 132 productos tipo 'D' emparejan uno a uno con especialidad por
-- nombre exacto, asi que los dos caminos producen la misma etiqueta.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. La tabla destino
-- ---------------------------------------------------------------------
create table if not exists crm.ano_gusto (
  idpersona          bigint      not null,
  anio               int         not null,
  sabor_1            varchar(60) null,
  veces_sabor_1      int         null,
  sabor_2            varchar(60) null,
  veces_sabor_2      int         null,
  bebida             varchar(60) null,
  veces_bebida       int         null,
  sabores_distintos  int         not null default 0,
  pizzas_ano         int         not null default 0,
  calculado_en       datetime    not null,
  primary key (idpersona),
  key ix_anio (anio)
) engine=InnoDB default charset=latin1
  comment='Sabores y bebida favoritos del año. Lo llena crm.pr_calcular_gusto_ano';

-- ---------------------------------------------------------------------
-- 2. El calculo
-- ---------------------------------------------------------------------
drop procedure if exists crm.pr_calcular_gusto_ano;

delimiter //
create procedure crm.pr_calcular_gusto_ano(in p_anio int)
begin
  declare v_desde date;
  declare v_hasta date;

  set v_desde = makedate(p_anio, 1);
  set v_hasta = date_add(makedate(p_anio + 1, 1), interval -1 day);

  -- A quien le calculamos: el que compro en el año. No tiene sentido
  -- recorrer 463 mil personas para resolver 51 mil.
  drop table if exists crm.gusto_persona_tmp;
  create table crm.gusto_persona_tmp (
    idpersona bigint not null,
    celular   varchar(10) null,
    primary key (idpersona),
    key ix_cel (celular)
  ) engine=InnoDB
  as select r.idpersona, r.celular
       from crm.persona_resumen r
      where r.ultimo_pedido >= v_desde;

  -- El conteo crudo: una fila por (persona, clase, nombre).
  -- clase 'S' = sabor, 'B' = bebida. Las dos puntas suman sobre la misma
  -- fila gracias al on duplicate key.
  drop table if exists crm.gusto_conteo_tmp;
  create table crm.gusto_conteo_tmp (
    idpersona bigint      not null,
    clase     char(1)     not null,
    nombre    varchar(60) not null,
    veces     int         not null,
    primary key (idpersona, clase, nombre)
  ) engine=InnoDB default charset=latin1;

  -- 2.1 SABORES DE TIENDA (tipos 2 Punto de Venta y 3 Para Llevar)
  insert into crm.gusto_conteo_tmp (idpersona, clase, nombre, veces)
  select sc.idpersona,
         'S',
         trim(left(pr.descripcion,
              length(pr.descripcion) - length(substring_index(pr.descripcion, ' ', -1)) - 1)),
         sum(ifnull(dd.cantidad, 1))
    from crm.gusto_persona_tmp gp
    join crm.stage_cliente_tienda sc on sc.idpersona = gp.idpersona
    join datamart.pedido dp          on dp.idtienda = sc.idtienda
                                    and dp.idcliente = sc.idcliente
                                    and dp.fechapedido between v_desde and v_hasta
                                    and ifnull(dp.idmotivoanulacion, 0) = 0
    join datamart.detalle_pedido dd  on dd.idtienda = dp.idtienda
                                    and dd.idpedidotienda = dp.idpedidotienda
                                    and ifnull(dd.idmotivoanulacion, 0) = 0
    join pos_central.producto pr     on pr.idproducto = dd.idproducto
                                    and pr.tipo_producto = 'D'
   group by 1, 2, 3
  on duplicate key update veces = veces + values(veces);

  -- 2.2 BEBIDAS DE TIENDA
  insert into crm.gusto_conteo_tmp (idpersona, clase, nombre, veces)
  select sc.idpersona, 'B', trim(replace(replace(case when instr(pr.descripcion,'(')>0 then left(pr.descripcion, instr(pr.descripcion,'(')-1) else pr.descripcion end,' DIDI',''),' RAPPI','')), sum(ifnull(dd.cantidad, 1))
    from crm.gusto_persona_tmp gp
    join crm.stage_cliente_tienda sc on sc.idpersona = gp.idpersona
    join datamart.pedido dp          on dp.idtienda = sc.idtienda
                                    and dp.idcliente = sc.idcliente
                                    and dp.fechapedido between v_desde and v_hasta
                                    and ifnull(dp.idmotivoanulacion, 0) = 0
    join datamart.detalle_pedido dd  on dd.idtienda = dp.idtienda
                                    and dd.idpedidotienda = dp.idpedidotienda
                                    and ifnull(dd.idmotivoanulacion, 0) = 0
    join pos_central.producto pr     on pr.idproducto = dd.idproducto
                                    and pr.tipo_producto = 'G'
   group by 1, 2, 3
  on duplicate key update veces = veces + values(veces);

  -- 2.3 SABORES DEL CENTRAL, primera mitad (tipos 1 Domicilio y 4 Virtual)
  --     idestadopedido 4 = Cancelado.
  insert into crm.gusto_conteo_tmp (idpersona, clase, nombre, veces)
  select gp.idpersona, 'S', es.nombre, sum(ifnull(dd.cantidad, 1))
    from crm.gusto_persona_tmp gp
    join pizzaamericana.cliente cl        on cl.telefono = gp.celular
    join pizzaamericana.pedido pd         on pd.idcliente = cl.idcliente
                                         and pd.fechapedido between v_desde and v_hasta
                                         and ifnull(pd.idestadopedido, 0) <> 4
    join pizzaamericana.detalle_pedido dd on dd.idpedido = pd.idpedido
    join pizzaamericana.especialidad es   on es.idespecialidad = dd.idespecialidad1
   where ifnull(dd.idespecialidad1, 0) > 0
   group by 1, 2, 3
  on duplicate key update veces = veces + values(veces);

  -- 2.4 SABORES DEL CENTRAL, segunda mitad (pizza mitad y mitad)
  insert into crm.gusto_conteo_tmp (idpersona, clase, nombre, veces)
  select gp.idpersona, 'S', es.nombre, sum(ifnull(dd.cantidad, 1))
    from crm.gusto_persona_tmp gp
    join pizzaamericana.cliente cl        on cl.telefono = gp.celular
    join pizzaamericana.pedido pd         on pd.idcliente = cl.idcliente
                                         and pd.fechapedido between v_desde and v_hasta
                                         and ifnull(pd.idestadopedido, 0) <> 4
    join pizzaamericana.detalle_pedido dd on dd.idpedido = pd.idpedido
    join pizzaamericana.especialidad es   on es.idespecialidad = dd.idespecialidad2
   where ifnull(dd.idespecialidad2, 0) > 0
     and ifnull(dd.idespecialidad2, 0) <> ifnull(dd.idespecialidad1, 0)
   group by 1, 2, 3
  on duplicate key update veces = veces + values(veces);

  -- 2.5 BEBIDAS DEL CENTRAL
  insert into crm.gusto_conteo_tmp (idpersona, clase, nombre, veces)
  select gp.idpersona, 'B', trim(replace(replace(case when instr(pr.nombre,'(')>0 then left(pr.nombre, instr(pr.nombre,'(')-1) else pr.nombre end,' DIDI',''),' RAPPI','')), sum(ifnull(dd.cantidad, 1))
    from crm.gusto_persona_tmp gp
    join pizzaamericana.cliente cl        on cl.telefono = gp.celular
    join pizzaamericana.pedido pd         on pd.idcliente = cl.idcliente
                                         and pd.fechapedido between v_desde and v_hasta
                                         and ifnull(pd.idestadopedido, 0) <> 4
    join pizzaamericana.detalle_pedido dd on dd.idpedido = pd.idpedido
    join pizzaamericana.producto pr       on pr.idproducto = dd.idproducto
                                         and pr.tipo = 'GASEOSA'
   group by 1, 2, 3
  on duplicate key update veces = veces + values(veces);

  -- ---------------------------------------------------------------
  -- 3. De los conteos a una fila por persona
  --    Se arma aparte y al final RENAME, que es atomico: nadie alcanza
  --    a leer la tabla a medias. Mismo patron de crm.persona_resumen.
  -- ---------------------------------------------------------------
  drop table if exists crm.ano_gusto_nueva;
  create table crm.ano_gusto_nueva like crm.ano_gusto;

  insert into crm.ano_gusto_nueva
    (idpersona, anio, sabor_1, veces_sabor_1, sabor_2, veces_sabor_2,
     bebida, veces_bebida, sabores_distintos, pizzas_ano, calculado_en)
  select z.idpersona,
         p_anio,
         max(case when z.clase = 'S' and z.rn = 1 then z.nombre end),
         max(case when z.clase = 'S' and z.rn = 1 then z.veces  end),
         max(case when z.clase = 'S' and z.rn = 2 then z.nombre end),
         max(case when z.clase = 'S' and z.rn = 2 then z.veces  end),
         max(case when z.clase = 'B' and z.rn = 1 then z.nombre end),
         max(case when z.clase = 'B' and z.rn = 1 then z.veces  end),
         max(z.sabores),
         max(z.pizzas),
         now()
    from (
      select c.idpersona, c.clase, c.nombre, c.veces,
             row_number() over (partition by c.idpersona, c.clase
                                    order by c.veces desc, c.nombre) rn,
             sum(case when c.clase = 'S' then 1 else 0 end)
                 over (partition by c.idpersona) sabores,
             sum(case when c.clase = 'S' then c.veces else 0 end)
                 over (partition by c.idpersona) pizzas
        from crm.gusto_conteo_tmp c
    ) z
   where z.rn <= 2
   group by z.idpersona;

  drop table if exists crm.ano_gusto_vieja;
  rename table crm.ano_gusto       to crm.ano_gusto_vieja,
               crm.ano_gusto_nueva to crm.ano_gusto;
  drop table if exists crm.ano_gusto_vieja;

  -- Los conteos crudos se dejan: sirven para auditar por que a alguien le
  -- salio tal sabor, y para el bloque de sugeridos mas adelante.
end //
delimiter ;
