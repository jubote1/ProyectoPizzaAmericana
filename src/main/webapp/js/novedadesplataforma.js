/*
 * Pantalla de novedades de plataforma.
 *
 * Muestra los pedidos de DiDi y Rappi que la tienda tuvo que avanzar a mano, y -cuando se
 * pide- lo que dice la plataforma de cada uno.
 *
 * DOS BOTONES A PROPOSITO
 *
 * "Consultar" trae lo que ya tenemos en casa y es inmediato. "Preguntarle a la plataforma"
 * sale a internet UNA VEZ POR PEDIDO: con un dia son dos o tres llamadas y no se nota, con un
 * mes son ochenta y se demora. Separarlos deja mover el filtro sin castigar a nadie.
 */

var pesos = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 });

$(document).ready(function () {
	$("#fechaDesde").datepicker($.datepicker.regional["es"]);
	$("#fechaHasta").datepicker($.datepicker.regional["es"]);
	$("#fechaDesde").datepicker("option", "dateFormat", "yy-mm-dd");
	$("#fechaHasta").datepicker("option", "dateFormat", "yy-mm-dd");

	//Arranca en los ultimos 7 dias y no en el mes: el rango corto carga rapido y es el que se
	//mira todos los dias. Quien necesite mas, lo amplia.
	var hoy = new Date();
	var hace7 = new Date();
	hace7.setDate(hoy.getDate() - 7);
	$("#fechaHasta").datepicker('setDate', hoy);
	$("#fechaDesde").datepicker('setDate', hace7);

	cargarTiendas();
	buscarNovedades(false);
});

function cargarTiendas() {
	$("#selectTiendas").append('<option value="0">Todas las tiendas</option>');
	$.getJSON(server + 'CRUDTienda?idoperacion=6', function (data) {
		for (var i = 0; i < data.length; i++) {
			$("#selectTiendas").append('<option value="' + data[i].idtienda + '">' + data[i].nombre + '</option>');
		}
	});
}

function buscarNovedades(consultarApi) {
	var desde = $("#fechaDesde").val();
	var hasta = $("#fechaHasta").val();
	if (!desde || !hasta) {
		alert("Hay que indicar las dos fechas.");
		return;
	}
	if (desde > hasta) {
		alert("La fecha 'desde' no puede ser posterior a la fecha 'hasta'.");
		return;
	}

	var cuerpo = $("#tablaNovedades tbody");
	cuerpo.empty();
	cuerpo.append('<tr><td colspan="12">' +
		(consultarApi ? 'Preguntandole a la plataforma por cada pedido, esto puede demorar...' : 'Consultando...') +
		'</td></tr>');
	$("#btnApi").prop("disabled", true);

	$.ajax({
		url: server + 'NovedadesPlataforma',
		type: 'get',
		dataType: 'json',
		data: {
			fechaDesde: desde,
			fechaHasta: hasta,
			idtienda: $("#selectTiendas").val(),
			plataforma: $("#selectPlataforma").val(),
			consultarApi: consultarApi ? 'true' : 'false'
		},
		success: function (data) {
			$("#btnApi").prop("disabled", false);
			if (data.error) {
				cuerpo.empty();
				cuerpo.append('<tr><td colspan="12">' + data.error + '</td></tr>');
				$("#resumen").empty();
				return;
			}
			pintarAvisoTiendas(data.tiendasSinRespuesta);
			pintarResumen(data.resumen, consultarApi);
			pintarFilas(data.novedades, consultarApi);
		},
		error: function () {
			$("#btnApi").prop("disabled", false);
			cuerpo.empty();
			cuerpo.append('<tr><td colspan="12">No se pudo consultar. Intente de nuevo.</td></tr>');
		}
	});
}

/*
 * Una tienda apagada NO es lo mismo que una tienda sin novedades, y si no se dice se leen
 * igual. Por eso el aviso es explicito.
 */
function pintarAvisoTiendas(tiendas) {
	var aviso = $("#avisoTiendas");
	if (!tiendas || tiendas.length === 0) {
		aviso.hide();
		return;
	}
	aviso.html('<b>Ojo:</b> no contestaron ' + tiendas.length + ' tienda(s): <b>' + tiendas.join(', ') +
		'</b>. Lo que se ve abajo NO las incluye, asi que puede haber novedades que no aparecen aqui.');
	aviso.show();
}

function pintarResumen(r, consultarApi) {
	if (!r) {
		$("#resumen").empty();
		return;
	}
	var html = '';
	html += tarjeta(r.total, 'Novedades', false);
	if (consultarApi) {
		html += tarjeta(r.cancelados, 'Canceladas en la plataforma', r.cancelados > 0);
		html += tarjeta(r.entregados, 'Entregadas en la plataforma', false);
		html += tarjeta(r.abiertos, 'Siguen abiertas', false);
		html += '<div class="col-md-3"><div class="tarjeta-resumen' + (r.porConciliar > 0 ? ' grave' : '') + '">' +
			'<span class="numero">$' + pesos.format(r.porConciliar) + '</span>' +
			'<span class="rotulo">Cobrado aca y cancelado alla</span></div></div>';
	} else {
		html += '<div class="col-md-9"><div class="tarjeta-resumen">' +
			'<span class="rotulo">Para saber como quedo cada pedido en DiDi o Rappi, ' +
			'use el boton <b>Preguntarle a la plataforma</b>.</span></div></div>';
	}
	$("#resumen").html(html);

	if (r.seAlcanzoElTope) {
		$("#avisoTiendas").append('<br><b>Ojo:</b> se consultaron solo los primeros pedidos del rango. ' +
			'Para verlos todos, consulte por rangos mas cortos.');
		$("#avisoTiendas").show();
	}
}

function tarjeta(numero, rotulo, grave) {
	return '<div class="col-md-2"><div class="tarjeta-resumen' + (grave ? ' grave' : '') + '">' +
		'<span class="numero">' + (numero === undefined ? 0 : numero) + '</span>' +
		'<span class="rotulo">' + rotulo + '</span></div></div>';
}

function pintarFilas(filas, consultarApi) {
	var cuerpo = $("#tablaNovedades tbody");
	cuerpo.empty();
	if (!filas || filas.length === 0) {
		cuerpo.append('<tr><td colspan="12">No hubo novedades en el rango seleccionado.</td></tr>');
		return;
	}
	for (var i = 0; i < filas.length; i++) {
		var f = filas[i];
		var clase = f.cancelado ? 'caso-cancelado' : (f.entregado ? 'caso-entregado' : '');
		var queDice = f.consultada
			? (f.queDiceLaPlataforma || '-')
			: '<span style="color:#999;">sin consultar</span>';

		var fila = '<tr class="' + clase + '">' +
			'<td>' + (f.fecha || '') + '</td>' +
			'<td>' + f.tienda + '</td>' +
			'<td>' + f.pedido + '</td>' +
			'<td>' + f.plataforma + '</td>' +
			'<td>' + f.novedad + '</td>' +
			'<td>' + (f.estadoEnTienda || '') + '</td>' +
			'<td>' + (f.eventos || '') + (f.falloEnvio ? ' <b>(no le llego a la tienda)</b>' : '') + '</td>' +
			'<td>' + queDice + '</td>' +
			'<td>' + (f.cierreEnLaPlataforma || '') + '</td>' +
			'<td style="text-align:right;">' + pesos.format(f.total) + '</td>' +
			'<td style="text-align:right;">' + (f.porConciliar > 0 ? '<b>' + pesos.format(f.porConciliar) + '</b>' : '') + '</td>' +
			'<td style="font-size:11px;">' + (f.idOrdenComercio || '<i>sin numero de orden</i>') + '</td>' +
			'</tr>';
		cuerpo.append(fila);

		//La lectura del caso va en su propia fila debajo, no en una columna mas: es una frase
		//y en una columna quedaria ilegible. Solo se muestra cuando ya se consulto, porque
		//antes de eso no dice nada que la fila no diga.
		if (consultarApi && f.consultada) {
			cuerpo.append('<tr class="' + clase + '"><td colspan="12" style="font-size:12px;' +
				(f.cancelado ? 'color:#B70000;font-weight:bold;' : 'color:#555;') +
				'">' + f.lectura + '</td></tr>');
		}
	}
}
