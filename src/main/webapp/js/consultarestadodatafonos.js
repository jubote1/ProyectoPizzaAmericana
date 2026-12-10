var server;
var tiendas;
var urlTienda = "";
var relojAuto = null;

$(function () {
	var loc = window.location;
	var pathName = loc.pathname.substring(0, loc.pathname.lastIndexOf('/') + 1);
	server = loc.href.substring(0, loc.href.length - ((loc.pathname + loc.search + loc.hash).length - pathName.length));
	getListaTiendas();
	setInterval('validarVigenciaLogueo()', 600000);

	// Actualizar solo. Se apaga al salir de la pagina para no dejar un reloj
	// pegandole a la tienda cuando ya nadie esta mirando.
	$('#chkAuto').change(function () {
		if (relojAuto !== null) {
			clearInterval(relojAuto);
			relojAuto = null;
		}
		if ($(this).is(':checked')) {
			relojAuto = setInterval(consultarEstadoDatafonos, 30000);
		}
	});
	$(window).on('beforeunload', function () {
		if (relojAuto !== null) { clearInterval(relojAuto); }
	});
});

function validarVigenciaLogueo() {
	var respuesta = '';
	$.ajax({
		url: server + 'ValidarUsuarioAplicacion',
		dataType: 'json',
		type: 'post',
		async: false,
		success: function (data) { respuesta = data[0].respuesta; }
	});
	if (respuesta !== 'OK' && respuesta !== 'OKA') {
		location.href = server + "Index.html";
	}
}

function getListaTiendas() {
	$.getJSON(server + 'GetTiendas', function (data) {
		tiendas = data;
		var str = '';
		for (var i = 0; i < data.length; i++) {
			var cadaTienda = data[i];
			str += '<option value="' + cadaTienda.nombre + '" id ="' + cadaTienda.id + '">' + cadaTienda.nombre + '</option>';
		}
		$('#selectTiendas').html(str);
	});
}

function plata(valor) {
	var n = Math.round(Number(valor) || 0);
	return ('$ ' + n.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.'));
}

function textoRato(minutos) {
	var m = Number(minutos) || 0;
	if (m < 60) { return (m + ' min'); }
	var h = Math.floor(m / 60);
	var r = m % 60;
	return (h + ' h ' + (r < 10 ? '0' : '') + r + ' min');
}

/**
 * Consulta el estado de los datafonos de la tienda escogida.
 *
 * La pantalla anterior mostraba dos listas sueltas -los datafonos por un lado
 * y los pedidos afuera por el otro- y dejaba el cruce de cuenta de quien
 * mirara. Ahora el servicio de la tienda ya devuelve el cruce hecho, en la
 * clave "estado", y aqui solo se pinta.
 *
 * El servicio viejo no traia esa clave. Si una tienda todavia no tiene el POS
 * nuevo, se avisa en vez de mostrar una tabla vacia que parece "no hay nada".
 */
function consultarEstadoDatafonos() {
	var tienda = $('#selectTiendas option:selected').attr('id');
	if (tienda === '' || tienda === null || typeof tienda === 'undefined') {
		alert('La tienda no puede estar vacía');
		return;
	}
	$.ajax({
		url: server + 'ObtenerUrlTienda?idtienda=' + tienda,
		dataType: 'json',
		async: false,
		success: function (data2) { urlTienda = data2[0].urltienda; }
	});

	$.getJSON(urlTienda + 'ConsultarEstadoDatafonos')
		.done(function (data) { pintarEstado(data); })
		.fail(function () {
			$('#zonaResultado').show();
			$('#txtResumen').text('No se pudo consultar la tienda').css('color', '#b00020');
			$('#txtDetalle').text('La tienda no respondió. Puede estar apagada o sin red.');
			$('#cuerpoEstado').empty();
			$('#avisoDemorados').hide();
			$('#avisoSinSalir').hide();
		});
}

function pintarEstado(data) {
	$('#zonaResultado').show();

	var estado = data.estado;
	if (typeof estado === 'string') {
		try { estado = JSON.parse(estado); } catch (e) { estado = null; }
	}
	if (!estado) {
		$('#txtResumen').text('Esta tienda todavía tiene el POS anterior').css('color', '#b05c00');
		$('#txtDetalle').text('El detalle por datáfono llega cuando se le instale la versión nueva.');
		$('#txtActualizado').text('');
		$('#cuerpoEstado').empty();
		$('#avisoDemorados').hide();
		$('#avisoSinSalir').hide();
		return;
	}

	var libres = Number(data.libres) || 0;
	var total = Number(data.total) || 0;
	var afuera = Number(data.afuera) || 0;
	var demorados = Number(data.demorados) || 0;
	var danados = Number(data.danados) || 0;

	var color = '#006e32';
	if (libres === 0) { color = '#b00020'; } else if (libres === 1) { color = '#b05c00'; }
	$('#txtResumen').text(data.resumen || '').css('color', color);

	var detalle = total + ' datáfonos en total · ' + afuera + ' afuera';
	if (danados > 0) { detalle += ' · ' + danados + ' reportados dañados'; }
	$('#txtDetalle').text(detalle);
	$('#txtActualizado').text('Consultado ' + new Date().toLocaleTimeString());

	if (demorados > 0) {
		$('#avisoDemorados').show().text(
			demorados + (demorados === 1 ? ' datáfono lleva' : ' datáfonos llevan')
			+ ' más de ' + data.alertamin + ' minutos afuera.');
	} else {
		$('#avisoDemorados').hide();
	}

	var filas = '';
	for (var i = 0; i < estado.length; i++) {
		var d = estado[i];
		var clase = '';
		var etiqueta = '';
		if (d.estado === 'LIBRE') {
			clase = 'success';
			etiqueta = '<span class="label label-success">LIBRE</span>';
		} else if (d.estado === 'DANADO') {
			clase = 'active';
			etiqueta = '<span class="label label-default">DAÑADO</span>';
		} else if (d.demorado === 'S') {
			clase = 'danger';
			etiqueta = '<span class="label label-danger">AFUERA — DEMORADO</span>';
		} else {
			clase = 'warning';
			etiqueta = '<span class="label label-warning">AFUERA</span>';
		}
		filas += '<tr class="' + clase + '">'
			+ '<td><strong>' + d.datafono + '</strong></td>'
			+ '<td>' + etiqueta + '</td>'
			+ '<td>' + (d.idpedido > 0 ? d.idpedido : '') + '</td>'
			+ '<td>' + (d.domiciliario || '') + '</td>'
			+ '<td>' + (d.estado === 'AFUERA' ? textoRato(d.minutos) : '') + '</td>'
			+ '<td>' + (d.estado === 'AFUERA' ? plata(d.valor) : '') + '</td>'
			+ '</tr>';
	}
	$('#cuerpoEstado').html(filas);

	var sinSalir = Number(data.cantpeddatinsalir) || 0;
	if (sinSalir > 0) {
		$('#avisoSinSalir').show().text(
			'Hay ' + sinSalir + (sinSalir === 1 ? ' pedido' : ' pedidos')
			+ ' con forma de pago datáfono todavía en la tienda, esperando salir.');
	} else {
		$('#avisoSinSalir').hide();
	}
}
