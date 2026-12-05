/*
 * Configuracion de la campana "15 minutos o gratis" en punto de venta.
 * Hoy solo se administra una campana (la primera que exista); si el usuario
 * quiere una segunda campana en el futuro, este mismo CRUD ya soporta
 * multiples filas, solo falta un selector en pantalla.
 *
 * El horario NO es uniforme entre semana: cada dia se guarda por separado
 * (campana_15min_horario_dia), "todo el dia" o con una franja horaria.
 */

var idCampanaActual = 0;

var NOMBRES_DIAS = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];

function cargarConfiguracion()
{
    $.getJSON(server + 'CRUDCampana15MinConfig?idoperacion=4', function(datos)
    {
        if(datos && datos.length > 0)
        {
            pintarConfiguracion(datos[0]);
            cargarExclusiones(datos[0].idcampana);
            cargarHorario(datos[0].idcampana);
        }
        else
        {
            pintarHorarioPorDefecto();
        }
    }).fail(function(xhr){
        if(xhr && xhr.status === 403)
        {
            window.location.href = 'Menu.html';
            return;
        }
        $.alert('No se pudo cargar la configuracion. Si acaba de iniciar sesion, recargue la pagina.');
    });
    cargarProyectadoHoy();
    cargarTiendasDesactivadas();
    if(!window._intervalo15MinConfig)
    {
        window._intervalo15MinConfig = setInterval(function()
        {
            cargarProyectadoHoy();
            cargarTiendasDesactivadas();
        }, 15000);
    }
}

function pintarConfiguracion(c)
{
    idCampanaActual = Number(c.idcampana);
    $('#idcampana').val(c.idcampana);
    $('#nombre').val(c.nombre);
    $('#activo').prop('checked', c.activo === 'S');
    $('#mensajeoperario').val(c.mensajeoperario);
    $('#mensajefactura').val(c.mensajefactura);
    $('#fechadesde').val(c.fechadesde || '');
    $('#fechahasta').val(c.fechahasta || '');
    $('#minutospromesa').val(c.minutospromesa);
    $('#porcentajeretencion').val(c.porcentajeretencionmediovirtual);
}

function guardarConfiguracion()
{
    var params = $.param({
        idoperacion: 1,
        idcampana: $('#idcampana').val(),
        nombre: $('#nombre').val(),
        activo: $('#activo').is(':checked') ? 'S' : 'N',
        mensajeoperario: $('#mensajeoperario').val(),
        mensajefactura: $('#mensajefactura').val(),
        fechadesde: $('#fechadesde').val(),
        fechahasta: $('#fechahasta').val(),
        minutospromesa: $('#minutospromesa').val(),
        porcentajeretencionmediovirtual: $('#porcentajeretencion').val()
    });

    $.getJSON(server + 'CRUDCampana15MinConfig?' + params, function(data)
    {
        if(data.respuesta === 'OK')
        {
            var esNueva = idCampanaActual <= 0;
            idCampanaActual = Number(data.idcampana);
            $('#idcampana').val(data.idcampana);
            $.alert({ title: 'Guardado', content: 'La configuracion quedo guardada.', type: 'green' });
            cargarExclusiones(idCampanaActual);
            if(esNueva)
            {
                pintarHorarioPorDefecto();
            }
        }
        else
        {
            $.alert('No se pudo guardar la configuracion.');
        }
    }).fail(function(){
        $.alert('No hubo respuesta del servidor al guardar.');
    });
}

function cargarHorario(idCampana)
{
    $.getJSON(server + 'CRUDCampana15MinHorario?idoperacion=4&idcampana=' + idCampana, function(datos)
    {
        if(datos && datos.length > 0)
        {
            pintarHorario(datos);
        }
        else
        {
            pintarHorarioPorDefecto();
        }
    });
}

function pintarHorarioPorDefecto()
{
    // Sin datos guardados todavia: todos los dias activos, todo el dia.
    var dias = [];
    for(var d = 1; d <= 7; d++)
    {
        dias.push({ diasemana: d, activo: 'S', todoeldia: 'S', horadesde: '', horahasta: '' });
    }
    pintarHorario(dias);
}

function pintarHorario(dias)
{
    var porDia = {};
    for(var i = 0; i < dias.length; i++)
    {
        porDia[Number(dias[i].diasemana)] = dias[i];
    }

    var filas = '';
    for(var d = 1; d <= 7; d++)
    {
        var h = porDia[d] || { activo: 'S', todoeldia: 'S', horadesde: '', horahasta: '' };
        var todoElDia = h.todoeldia === 'S';
        filas += '<tr data-dia="' + d + '">'
            + '<td><input type="checkbox" class="chk-dia-activo" ' + (h.activo === 'S' ? 'checked' : '') + '></td>'
            + '<td>' + NOMBRES_DIAS[d - 1] + '</td>'
            + '<td><input type="checkbox" class="chk-todo-el-dia" ' + (todoElDia ? 'checked' : '') + ' onchange="alternarHorasDia(this)"></td>'
            + '<td><input type="text" class="form-control input-sm txt-hora-desde" placeholder="hh:mm:ss" value="' + escaparTexto(h.horadesde || '') + '" ' + (todoElDia ? 'disabled' : '') + '></td>'
            + '<td><input type="text" class="form-control input-sm txt-hora-hasta" placeholder="hh:mm:ss" value="' + escaparTexto(h.horahasta || '') + '" ' + (todoElDia ? 'disabled' : '') + '></td>'
            + '</tr>';
    }
    $('#tablaHorario tbody').html(filas);
}

function alternarHorasDia(checkbox)
{
    var fila = $(checkbox).closest('tr');
    var deshabilitar = $(checkbox).is(':checked');
    fila.find('.txt-hora-desde, .txt-hora-hasta').prop('disabled', deshabilitar);
}

function guardarHorario()
{
    if(idCampanaActual <= 0)
    {
        $.alert('Guarde primero la configuracion antes del horario.');
        return;
    }

    var dias = [];
    $('#tablaHorario tbody tr').each(function(){
        var fila = $(this);
        dias.push({
            diasemana: Number(fila.data('dia')),
            activo: fila.find('.chk-dia-activo').is(':checked') ? 'S' : 'N',
            todoeldia: fila.find('.chk-todo-el-dia').is(':checked') ? 'S' : 'N',
            horadesde: fila.find('.txt-hora-desde').val(),
            horahasta: fila.find('.txt-hora-hasta').val()
        });
    });

    $.ajax({
        url: server + 'CRUDCampana15MinHorario?idcampana=' + idCampanaActual,
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify(dias),
        dataType: 'json',
        success: function(data){
            if(data.respuesta === 'OK')
            {
                $.alert({ title: 'Guardado', content: 'El horario quedo guardado.', type: 'green' });
            }
            else
            {
                $.alert('No se pudo guardar el horario.');
            }
        },
        error: function(){
            $.alert('No hubo respuesta del servidor al guardar el horario.');
        }
    });
}

var monitoreoTiendasCache = [];
var proyectadoHoyCache = [];

function cargarProyectadoHoy()
{
    $.getJSON(server + 'CRUDCampana15MinConfig?idoperacion=7', function(datos)
    {
        proyectadoHoyCache = datos || [];
        actualizarSelectorTiendasProy();
        pintarProyectadoHoy();
    }).fail(function(xhr)
    {
        if(xhr && xhr.status === 403)
        {
            window.location.href = 'Menu.html';
        }
    });
}

function actualizarSelectorTiendasProy()
{
    var sel = $('#filtroTiendaProy');
    var actual = sel.val() || '';
    var vistas = {};
    var opts = '<option value="">Todas las tiendas</option>';
    for(var i = 0; i < proyectadoHoyCache.length; i++)
    {
        var t = proyectadoHoyCache[i].tienda || '';
        if(t && !vistas[t])
        {
            vistas[t] = true;
            opts += '<option value="' + escaparTexto(t) + '">' + escaparTexto(t) + '</option>';
        }
    }
    sel.html(opts);
    if(actual && vistas[actual])
    {
        sel.val(actual);
    }
}

function pintarProyectadoHoy()
{
    var datos = proyectadoHoyCache || [];
    var enCocina = 0;
    var enPeligro = 0;
    var pendientes = 0;
    var entregados = 0;
    for(var i = 0; i < datos.length; i++)
    {
        var p = datos[i];
        if(p.estadocategoria === 'ENTREGADO')
        {
            entregados++;
        }
        else if(p.estadocategoria === 'PENDIENTE_ENTREGAR')
        {
            pendientes++;
        }
        else
        {
            enCocina++;
        }
        if(p.estadocategoria !== 'ENTREGADO' && (p.nivelalerta === 'PELIGRO' || p.nivelalerta === 'VENCIDO'))
        {
            enPeligro++;
        }
    }
    $('#cntProyCocina').text(enCocina);
    $('#cntProyPeligro').text(enPeligro);
    $('#cntProyPendiente').text(pendientes);
    $('#cntProyEntregado').text(entregados);

    var filtroTienda = $('#filtroTiendaProy').val() || '';
    var ocultarEntregados = $('#ocultarEntregadosProy').is(':checked');
    var filtrados = [];
    for(var k = 0; k < datos.length; k++)
    {
        var item = datos[k];
        if(filtroTienda && item.tienda !== filtroTienda)
        {
            continue;
        }
        if(ocultarEntregados && item.estadocategoria === 'ENTREGADO')
        {
            continue;
        }
        filtrados.push(item);
    }

    if(filtrados.length === 0)
    {
        $('#tablaProyectado tbody').html('');
        $('#sinProyectado').show();
        return;
    }
    $('#sinProyectado').hide();

    var filas = '';
    for(var m = 0; m < filtrados.length; m++)
    {
        var r = filtrados[m];
        var trClass = '';
        var semaforo = '<span class="label label-success">EN TIEMPO</span>';
        if(r.estadocategoria === 'ENTREGADO')
        {
            if(r.nivelalerta === 'VENCIDO')
            {
                trClass = ' class="warning"';
                semaforo = '<span class="label label-danger">ENTREGADO TARDE</span>';
            }
            else
            {
                trClass = ' class="success"';
                semaforo = '<span class="label label-success">ENTREGADO A TIEMPO</span>';
            }
        }
        else if(r.nivelalerta === 'VENCIDO')
        {
            trClass = ' class="danger"';
            semaforo = '<span class="label label-danger">VENCIDO / REVISAR</span>';
        }
        else if(r.nivelalerta === 'PELIGRO')
        {
            trClass = ' class="danger"';
            semaforo = '<span class="label label-danger">EN PELIGRO (' + (r.minutospromesa - r.minutosproyectados) + ' min)</span>';
        }
        else if(r.estadocategoria === 'PENDIENTE_ENTREGAR')
        {
            semaforo = '<span class="label label-warning">POR ENTREGAR</span>';
        }

        var estadoTxt = r.estadotienda ? r.estadotienda : (r.estadocategoria === 'SIN_CONEXION' ? 'Sin conexion tienda' : r.estadocategoria);
        var proyTxt = (r.minutoshorno > 0)
            ? ('<strong>' + r.minutosproyectados + ' min</strong> <small class="text-muted">(' + r.minutostranscurridos + ' + 8 horno)</small>')
            : ('<strong>' + r.minutosproyectados + ' min</strong>');

        filas += '<tr' + trClass + '>'
            + '<td><strong>' + escaparTexto(r.tienda) + '</strong></td>'
            + '<td>#' + escaparTexto(String(r.idpedidotienda)) + '</td>'
            + '<td>' + escaparTexto(r.tipopedido || 'PV / Llevar') + '</td>'
            + '<td>' + escaparTexto(r.cliente || '—') + '<br><small class="text-muted">' + escaparTexto(r.celular || '') + '</small></td>'
            + '<td>' + escaparTexto(r.horainicio) + '</td>'
            + '<td>' + escaparTexto(r.horalimite) + '</td>'
            + '<td>' + escaparTexto(estadoTxt) + '</td>'
            + '<td>' + r.minutostranscurridos + ' min</td>'
            + '<td>' + proyTxt + '</td>'
            + '<td>' + semaforo + '</td>'
            + '</tr>';
    }
    $('#tablaProyectado tbody').html(filas);
}

function cargarTiendasDesactivadas()
{
    $.getJSON(server + 'CRUDCampana15MinConfig?idoperacion=6', function(datos)
    {
        monitoreoTiendasCache = datos || [];
        pintarMonitoreoTiendas();
    });
}

function pintarMonitoreoTiendas()
{
    var datos = monitoreoTiendasCache || [];
    var prendidas = 0;
    var apagadas = 0;
    var pedidosHoy = 0;
    for(var j = 0; j < datos.length; j++)
    {
        if(datos[j].desactivada)
        {
            apagadas++;
        }
        else
        {
            prendidas++;
        }
        pedidosHoy += (parseInt(datos[j].pedidoshoy, 10) || 0);
    }
    $('#cntPrendidas').text(prendidas);
    $('#cntApagadas').text(apagadas);
    $('#cntPedidos15Hoy').text(pedidosHoy);

    var soloApagadas = $('#soloApagadas').is(':checked');
    var filtrados = [];
    for(var k = 0; k < datos.length; k++)
    {
        if(!soloApagadas || datos[k].desactivada)
        {
            filtrados.push(datos[k]);
        }
    }

    if(filtrados.length === 0)
    {
        $('#tablaDesactivadas tbody').html('');
        $('#sinDesactivadas').show();
        return;
    }
    $('#sinDesactivadas').hide();
    var filas = '';
    for(var i = 0; i < filtrados.length; i++)
    {
        var d = filtrados[i];
        var badge = d.desactivada
            ? '<span class="label label-danger">APAGADO</span>'
            : '<span class="label label-success">PRENDIDO</span>';
        var filaClass = d.desactivada ? ' class="danger"' : '';
        var pedTxt = (d.pedidoshoy > 0) ? ('<strong>' + d.pedidoshoy + '</strong>') : '0';
        var bloqueoTxt = '—';
        if(d.desactivada)
        {
            if(d.minutosbloqueo > 0)
            {
                bloqueoTxt = '<span class="label label-warning">Por ' + d.minutosbloqueo + ' min</span><br>'
                    + '<small>Faltan <strong>' + d.minutosrestantes + ' min</strong> (hasta ' + escaparTexto(d.horafin) + ')</small>';
            }
            else
            {
                bloqueoTxt = '<span class="label label-default">Todo el d&iacute;a</span>';
            }
        }
        filas += '<tr' + filaClass + '>'
            + '<td><strong>' + escaparTexto(d.tienda) + '</strong></td>'
            + '<td>' + badge + '</td>'
            + '<td>' + pedTxt + '</td>'
            + '<td>' + escaparTexto(d.ultimopedidohoy || '—') + '</td>'
            + '<td>' + escaparTexto(d.motivo || '—') + '</td>'
            + '<td>' + bloqueoTxt + '</td>'
            + '<td>' + escaparTexto(d.usuarioautoriza || '—') + '</td>'
            + '<td>' + escaparTexto(d.fechahoradesactivacion || '—') + '</td>'
            + '</tr>';
    }
    $('#tablaDesactivadas tbody').html(filas);
}

function cargarExclusiones(idCampana)
{
    $.getJSON(server + 'CRUDCampana15MinExclusion?idoperacion=4&idcampana=' + idCampana, function(datos)
    {
        pintarExclusiones(datos || []);
    });
}

function pintarExclusiones(datos)
{
    var html = '';
    if(datos.length === 0)
    {
        html = '<li class="text-muted">Sin exclusiones adicionales.</li>';
    }
    for(var i = 0; i < datos.length; i++)
    {
        var ex = datos[i];
        html += '<li>' + escaparTexto(ex.nombreproducto)
            + ' <button class="btn btn-default btn-xs" onclick="eliminarExclusion(' + ex.idexclusion + ')">Quitar</button></li>';
    }
    $('#listaExclusiones').html(html);
}

function agregarExclusion()
{
    if(idCampanaActual <= 0)
    {
        $.alert('Guarde primero la configuracion antes de agregar exclusiones.');
        return;
    }
    var nombre = $('#nuevaexclusion').val().trim();
    if(nombre === '')
    {
        $.alert('Escriba el nombre exacto de la especialidad o producto.');
        return;
    }
    $.getJSON(server + 'CRUDCampana15MinExclusion?idoperacion=1&idcampana=' + idCampanaActual
            + '&nombreproducto=' + encodeURIComponent(nombre), function(data)
    {
        if(data.respuesta === 'OK')
        {
            $('#nuevaexclusion').val('');
            cargarExclusiones(idCampanaActual);
        }
        else
        {
            $.alert('No se pudo agregar la exclusion.');
        }
    });
}

function eliminarExclusion(idExclusion)
{
    $.getJSON(server + 'CRUDCampana15MinExclusion?idoperacion=3&idexclusion=' + idExclusion, function(data)
    {
        cargarExclusiones(idCampanaActual);
    });
}

function escaparTexto(texto)
{
    return(String(texto === null || texto === undefined ? '' : texto)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;'));
}
