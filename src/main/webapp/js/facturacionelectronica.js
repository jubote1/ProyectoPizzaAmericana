/*
 * Reporte mensual de facturacion electronica: facturado, notas credito y neto por tienda.
 *
 * Todo en ES5 -var y function, nada de arrow ni let-: la pantalla convive con jQuery 1.11.
 */

$(document).ready(function () {

	//Por defecto el mes pasado: es el que se concilia con la contabilidad.
	var hoy = new Date();
	var anterior = new Date(hoy.getFullYear(), hoy.getMonth() - 1, 1);
	$('#feMes').val(feMesISO(anterior));

	$('#feConsultar').click(feConsultar);
	$('#feCsv').click(function () {
		var mes = $('#feMes').val();
		if (!mes) {
			$('#feMensaje').html('<div class="alert alert-warning">Elija un mes.</div>');
			return;
		}
		window.location = server + 'ConsultarFacturacionElectronica?formato=csv&mes=' + encodeURIComponent(mes) +
			'&dia=' + feDiaCorte();
	});
	$('#feContador').click(function () {
		feExcelContador($('#feMes').val(), 0, feDiaCorte());
	});
	$('#feTotalExcel').click(function () {
		feExcelContador(feMesErrores, 0, feCorteErrores);
	});
	//El enlace de cada tienda usa el mes que se consulto, no el que haya quedado escrito arriba.
	$('#feTabla').on('click', '.fe-excel', function (e) {
		e.preventDefault();
		feExcelContador($(this).attr('data-mes'), $(this).attr('data-tienda'), $(this).attr('data-dia'));
	});
});

/** El dia de corte escrito, o 0 para el mes completo. */
function feDiaCorte() {
	var dia = parseInt($('#feCorte').val(), 10);
	return dia >= 1 && dia <= 31 ? dia : 0;
}

/** Descarga el Excel de ventas para el contador; idtienda 0 trae todas las tiendas. */
function feExcelContador(mes, idtienda, dia) {
	if (!mes) {
		$('#feMensaje').html('<div class="alert alert-warning">Elija un mes.</div>');
		return;
	}
	window.location = server + 'ConsultarFacturacionElectronica?formato=contador&mes=' + encodeURIComponent(mes) +
		'&idtienda=' + encodeURIComponent(idtienda) + '&dia=' + (Number(dia) || 0);
}

function feMesISO(fecha) {
	var mes = fecha.getMonth() + 1;
	return fecha.getFullYear() + '-' + (mes < 10 ? '0' : '') + mes;
}

function feEscapar(texto) {
	return ($('<div/>').text(texto === null || texto === undefined ? '' : texto).html());
}

function fePesos(valor) {
	var n = Math.round(Number(valor) || 0);
	var texto = Math.abs(n).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
	return (n < 0 ? '-$ ' : '$ ') + texto;
}

function feConsultar() {
	var mes = $('#feMes').val();
	var dia = feDiaCorte();
	$('#feMensaje').empty();
	if (!mes) {
		$('#feMensaje').html('<div class="alert alert-warning">Elija un mes.</div>');
		return;
	}
	$('#feResultado').hide();
	$('#feCargando').show();
	$.ajax({
		url: server + 'ConsultarFacturacionElectronica',
		dataType: 'json',
		type: 'get',
		data: { mes: mes, dia: dia },
		success: function (d) {
			$('#feCargando').hide();
			if (d.error) {
				$('#feMensaje').html('<div class="alert alert-danger">' + feEscapar(d.error) + '</div>');
				return;
			}
			feResumenMes = d;
			feCorteErrores = dia;
			fePintar(d);
			feErrores(mes);
		},
		error: function () {
			$('#feCargando').hide();
			$('#feMensaje').html('<div class="alert alert-danger">No se pudo consultar el reporte.</div>');
		}
	});
}

function feKpi(valor, rotulo, apoyo, clase) {
	return '<div class="col-md-3 col-sm-6"><div class="fe-kpi"><div class="valor ' + (clase || '') + '">' + valor +
		'</div><div class="rotulo">' + rotulo + '</div><div class="apoyo">' + (apoyo || '&nbsp;') + '</div></div></div>';
}

function fePintar(d) {
	var t = d.totales;

	//Aviso de cobertura: un mes que parece completo y no lo es seria peor que no tener reporte.
	var aviso = '';
	if (d.tiendas_sin_cobertura_completa > 0) {
		aviso = '<div class="alert alert-warning">La réplica al datamart no tiene copiados todos los días del mes en ' +
			d.tiendas_sin_cobertura_completa + ' tienda(s) (columna Alertas). Las cifras de esas tiendas pueden estar ' +
			'incompletas: corra la réplica histórica para traer los días que faltan y vuelva a consultar.</div>';
	}
	var sinValor = t.facturas.sin_valor + t.notas.sin_valor;
	if (sinValor > 0) {
		aviso += '<div class="alert alert-warning">' + sinValor + ' documento(s) no tienen valor guardado ni pedido en el ' +
			'datamart para valorarlos: no están sumados.</div>';
	}
	$('#feAviso').html(aviso);

	$('#feKpis').html(
		feKpi(fePesos(t.facturas.total), 'Facturado', t.facturas.cantidad + ' factura(s)') +
		feKpi(fePesos(t.facturas.total - t.otros_meses.total), 'Facturado de ventas del mes', (t.facturas.cantidad - t.otros_meses.cantidad) + ' factura(s)') +
		feKpi(fePesos(t.otros_meses.total), 'Facturado de ventas de otros meses', t.otros_meses.cantidad + ' factura(s) emitidas este mes (reprocesos)', t.otros_meses.cantidad > 0 ? 'fe-menos' : '') +
		feKpi((t.notas.total > 0 ? '-' : '') + fePesos(t.notas.total), 'Notas crédito', t.notas.cantidad + ' nota(s)', 'fe-menos') +
		feKpi(fePesos(t.neto_total), 'Neto facturado', 'con impuestos', 'fe-neto') +
		feKpi(fePesos(t.neto_base), 'Neto sin impuestos', 'impuesto neto ' + fePesos(t.neto_impuesto))
	);

	var cuerpo = '';
	for (var i = 0; i < d.tiendas.length; i++) {
		var f = d.tiendas[i];
		var alertas = [];
		if (f.dias_faltantes && f.dias_faltantes.length > 0) {
			// Se nombran los días (dd): saber cuál falta es lo que permite corregirlo.
			var dd = [];
			for (var k = 0; k < f.dias_faltantes.length && k < 8; k++) {
				dd.push(f.dias_faltantes[k].substring(8));
			}
			alertas.push('sin datos el día ' + dd.join(', ') + (f.dias_faltantes.length > 8 ? '…' : ''));
		}
		if (f.despues_cierre_cantidad > 0) {
			alertas.push(f.despues_cierre_cantidad + ' factura(s) de ventas del ' + feDia(f.despues_cierre_desde) + ' al ' + feDia(f.despues_cierre_hasta) + ' se emitieron después del ' + feDia(d.hasta) + ' (' + fePesos(f.despues_cierre_total) + '): no están en este neto');
		}
		if (f.atrasadas_cantidad > 0) {
			alertas.push(f.atrasadas_cantidad + ' factura(s) emitidas días después de la venta (' + fePesos(f.atrasadas_total) + ', ventas del ' + feDia(f.atrasadas_desde) + ' al ' + feDia(f.atrasadas_hasta) + ')');
		}
		if (f.facturas_no_aceptadas > 0) {
			alertas.push(f.facturas_no_aceptadas + ' factura(s) no aceptada(s) por la DIAN');
		}
		if (f.notas_no_aceptadas > 0) {
			alertas.push(f.notas_no_aceptadas + ' nota(s) no aceptada(s)');
		}
		if (f.facturas.sin_valor + f.notas.sin_valor > 0) {
			alertas.push((f.facturas.sin_valor + f.notas.sin_valor) + ' sin valor');
		}
		var excel = (f.facturas.cantidad + f.notas.cantidad) > 0 ?
			'<br><a href="#" class="fe-excel small" data-mes="' + feEscapar(d.mes) + '" data-dia="' + Number(String(d.hasta).substring(8)) + '" data-tienda="' + Number(f.idtienda) + '">Excel</a>' : '';
		cuerpo += '<tr><td>' + feEscapar(f.nombre) + excel + '</td>' +
			'<td class="fe-der">' + f.facturas.cantidad + '</td>' +
			'<td class="fe-der">' + fePesos(f.facturas.total) + '</td>' +
			'<td class="fe-der">' + (f.otros_meses.cantidad > 0 ? fePesos(f.otros_meses.total) + ' <small>(' + f.otros_meses.cantidad + ')</small>' : '$ 0') + '</td>' +
			'<td class="fe-der">' + f.notas.cantidad + '</td>' +
			'<td class="fe-der ' + (f.notas.total > 0 ? 'fe-menos' : '') + '">' + (f.notas.total > 0 ? '-' : '') + fePesos(f.notas.total) + '</td>' +
			'<td class="fe-der fe-neto">' + fePesos(f.neto_total) + '</td>' +
			'<td class="fe-der">' + fePesos(f.neto_impuesto) + '</td>' +
			'<td class="fe-alerta">' + feEscapar(alertas.join(' · ')) + '</td></tr>';
	}
	$('#feTabla tbody').html(cuerpo);
	$('#feTabla tfoot').html('<tr><td>TOTAL</td>' +
		'<td class="fe-der">' + t.facturas.cantidad + '</td>' +
		'<td class="fe-der">' + fePesos(t.facturas.total) + '</td>' +
		'<td class="fe-der">' + fePesos(t.otros_meses.total) + ' <small>(' + t.otros_meses.cantidad + ')</small></td>' +
		'<td class="fe-der">' + t.notas.cantidad + '</td>' +
		'<td class="fe-der fe-menos">' + (t.notas.total > 0 ? '-' : '') + fePesos(t.notas.total) + '</td>' +
		'<td class="fe-der">' + fePesos(t.neto_total) + '</td>' +
		'<td class="fe-der">' + fePesos(t.neto_impuesto) + '</td><td></td></tr>');

	var filas = '';
	for (var j = 0; j < d.notas_detalle.length; j++) {
		var n = d.notas_detalle[j];
		filas += '<tr' + (n.factura_de_otro_mes ? ' style="color:#ef6c00;font-weight:bold;"' : '') + '>' +
			'<td>' + feEscapar(n.fecha) + '</td>' +
			'<td>' + feEscapar(n.tienda) + '</td>' +
			'<td>' + feEscapar(n.nota) + '</td>' +
			'<td>' + feEscapar(n.factura) + '</td>' +
			'<td>' + feEscapar(n.fecha_factura || 'no está en el datamart') + '</td>' +
			'<td>' + n.pedido + '</td>' +
			'<td>' + feEscapar(n.motivo) + '</td>' +
			'<td class="fe-der">' + fePesos(n.total) + '</td></tr>';
	}
	if (filas === '') {
		filas = '<tr><td colspan="8" class="text-center text-muted">No hubo notas crédito en el mes.</td></tr>';
	}
	$('#feNotas tbody').html(filas);

	$('#feResultado').show();
}

/** "2026-10-31" -> "31/10" para los mensajes de alerta. */
function feDia(fecha) {
	if (!fecha || fecha.length < 10) {
		return '?';
	}
	return fecha.substring(8, 10) + '/' + fecha.substring(5, 7);
}

/* ------------------------------------------------------------------------------------------------
 * CRUCE CON LA DIAN Y ERRORES POR TRAMITAR
 * ------------------------------------------------------------------------------------------------ */

var feListaErrores = [];
var feMesErrores = '';
var feCorteErrores = 0;
var feResumenMes = null;
//El control empieza en una fecha (FACTELECDESDE): lo anterior ya se concilió a mano.
var feConciliado = '';
var FE_MAXIMO_FILAS = 200;
var FE_MAXIMO_REFACTURAR = 100;
var FE_TIPOS = {
	SIN_FACTURA: 'Pedido sin factura',
	FALTA_EN_SISTEMA: 'Está en la DIAN y no en el sistema',
	NO_ACEPTADA: 'Aceptada en la DIAN, rechazada en el sistema',
	SOBRA_EN_SISTEMA: 'Está en el sistema y no en la DIAN',
	VALOR_DISTINTO: 'Valor distinto'
};
var FE_ESTADOS = [['PENDIENTE', 'Pendiente'], ['EN_TRAMITE', 'En trámite'], ['RESUELTO', 'Resuelto'],
	['NO_APLICA', 'No se tramita']];

$(document).ready(function () {
	$('#feCargarDian').click(feCargarDian);
	$('#feContadorDian').click(function () {
		window.location = server + 'ConsultarFacturacionElectronica?formato=contador&fuente=dian&mes=' +
			encodeURIComponent(feMesErrores) + '&dia=' + feCorteErrores;
	});
	$('#feAnteriores').change(function () {
		if (feMesErrores) {
			feErrores(feMesErrores);
		}
	});
	$('#feFiltroTienda, #feFiltroTipo, #feFiltroEstado').change(fePintarErrores);
	$('#feMasivoGuardar').click(function () {
		var errores = feFiltrados();
		if (errores.length === 0) {
			return;
		}
		if (!window.confirm('Se va a cambiar el trámite de ' + errores.length + ' error(es). ¿Continuar?')) {
			return;
		}
		var claves = [];
		for (var i = 0; i < errores.length; i++) {
			claves.push(errores[i].clave);
		}
		feGuardarTramite(claves, $('#feMasivoEstado').val(), $('#feMasivoNota').val());
	});
	$('#feMasivoFacturar').click(function () {
		var pedidos = [];
		var total = 0;
		var errores = feFiltrados();
		for (var i = 0; i < errores.length && pedidos.length < FE_MAXIMO_REFACTURAR; i++) {
			if (errores[i].reintentable && errores[i].estado === 'PENDIENTE') {
				pedidos.push(errores[i]);
				total += Number(errores[i].valor_sistema) || 0;
			}
		}
		if (pedidos.length === 0) {
			feAvisoErrores('warning', 'Entre los filtrados no hay pedidos pendientes que se puedan facturar de nuevo.');
			return;
		}
		if (!window.confirm('Se van a facturar de nuevo ' + pedidos.length + ' pedido(s) por ' + fePesos(total) +
				'.\nLas facturas saldrán con la fecha de HOY. Confirme con el contador antes de continuar.')) {
			return;
		}
		feRefacturar(pedidos, 0, 0, []);
	});
});

function feCargarDian() {
	var archivo = document.getElementById('feArchivoDian').files[0];
	if (!archivo) {
		$('#feDianMensaje').html('<div class="alert alert-warning">Elija el archivo de la DIAN.</div>');
		return;
	}
	var datos = new FormData();
	datos.append('archivo', archivo);
	$('#feDianMensaje').html('<div class="alert alert-info">Leyendo el archivo, puede tardar un minuto...</div>');
	$('#feCargarDian').prop('disabled', true);
	$.ajax({
		url: server + 'CargarArchivoDian',
		type: 'post',
		data: datos,
		processData: false,
		contentType: false,
		dataType: 'json',
		success: function (d) {
			$('#feCargarDian').prop('disabled', false);
			if (d.error) {
				$('#feDianMensaje').html('<div class="alert alert-danger">' + feEscapar(d.error) + '</div>');
				return;
			}
			$('#feDianMensaje').html('<div class="alert alert-success">Cargadas ' + Number(d.facturas) +
				' factura(s) y ' + Number(d.notas) + ' nota(s) crédito, del ' + feDia(d.desde) + ' al ' +
				feDia(d.hasta) + '.</div>');
			$('#feMes').val(String(d.hasta).substring(0, 7));
			feConsultar();
		},
		error: function () {
			$('#feCargarDian').prop('disabled', false);
			$('#feDianMensaje').html('<div class="alert alert-danger">No se pudo cargar el archivo.</div>');
		}
	});
}

function feErrores(mes) {
	feMesErrores = mes;
	$('#feErroresMensaje').empty();
	$('#feDianResultado, #feErroresPanel, #feTotalPanel').hide();
	$.ajax({
		url: server + 'ConsultarErroresFacturacion',
		dataType: 'json',
		type: 'get',
		data: { mes: mes, dia: feCorteErrores, anteriores: $('#feAnteriores').is(':checked') ? 'S' : 'N' },
		success: function (d) {
			$('#feErroresPanel').show();
			if (d.error) {
				feListaErrores = [];
				$('#feErroresTabla tbody').empty();
				feAvisoErrores('danger', d.error);
				return;
			}
			fePintarDian(d.dian);
			feConciliado = d.conciliado ? 'Este mes ya se concilió a mano con el contador: no hay errores por decidir. ' +
				'El control empieza el ' + feDia(d.control_desde) + '/' + String(d.control_desde).substring(0, 4) + '.' : '';
			feListaErrores = d.errores;
			feLlenarFiltros();
			fePintarErrores();
			fePintarTotal();
		}
	});
}

function fePintarDian(dian) {
	if (!dian.cargado) {
		return;
	}
	var cuerpo = '';
	var total = { fs: 0, fd: 0, ns: 0, nd: 0 };
	for (var i = 0; i < dian.tiendas.length; i++) {
		var t = dian.tiendas[i];
		var diferencia = t.neto_dian - t.neto_sistema;
		total.fs += t.facturas_sistema;
		total.fd += t.facturas_dian;
		total.ns += t.neto_sistema;
		total.nd += t.neto_dian;
		cuerpo += '<tr><td>' + feEscapar(t.nombre) + '</td><td class="fe-der">' + t.facturas_sistema +
			'</td><td class="fe-der">' + t.facturas_dian + '</td><td class="fe-der">' + fePesos(t.neto_sistema) +
			'</td><td class="fe-der">' + fePesos(t.neto_dian) + '</td><td class="fe-der ' +
			(Math.abs(diferencia) >= 1 ? 'fe-alerta' : '') + '">' + fePesos(diferencia) + '</td></tr>';
	}
	$('#feDianTabla tbody').html(cuerpo);
	$('#feDianTabla tfoot').html('<tr><td>TOTAL (del ' + feDia(dian.desde) + ' al ' + feDia(dian.hasta) +
		')</td><td class="fe-der">' + total.fs + '</td><td class="fe-der">' + total.fd + '</td><td class="fe-der">' +
		fePesos(total.ns) + '</td><td class="fe-der">' + fePesos(total.nd) + '</td><td class="fe-der">' +
		fePesos(total.nd - total.ns) + '</td></tr>');
	$('#feDianResultado').show();
}

/** Llena un filtro conservando lo que estaba elegido. */
function feLlenarFiltro(selector, opciones) {
	var elegido = $(selector).val();
	var lista = $(selector).empty().append($('<option/>').val('').text('Todos'));
	$.each(opciones, function (valor, texto) {
		lista.append($('<option/>').val(valor).text(texto));
	});
	lista.val(elegido && opciones[elegido] !== undefined ? elegido : '');
}

function feLlenarFiltros() {
	var tiendas = {};
	var tipos = {};
	for (var i = 0; i < feListaErrores.length; i++) {
		var e = feListaErrores[i];
		tiendas[e.idtienda] = e.tienda || 'Sin tienda identificada';
		tipos[e.tipo] = FE_TIPOS[e.tipo] || e.tipo;
	}
	feLlenarFiltro('#feFiltroTienda', tiendas);
	feLlenarFiltro('#feFiltroTipo', tipos);
}

function feFiltrados() {
	var tienda = $('#feFiltroTienda').val();
	var tipo = $('#feFiltroTipo').val();
	var estado = $('#feFiltroEstado').val();
	var lista = [];
	for (var i = 0; i < feListaErrores.length; i++) {
		var e = feListaErrores[i];
		if (tienda !== '' && String(e.idtienda) !== tienda) {
			continue;
		}
		if (tipo !== '' && e.tipo !== tipo) {
			continue;
		}
		if (estado === 'ABIERTOS' && (e.estado === 'RESUELTO' || e.estado === 'NO_APLICA')) {
			continue;
		}
		if (estado !== '' && estado !== 'ABIERTOS' && e.estado !== estado) {
			continue;
		}
		lista.push(e);
	}
	return lista;
}

function fePintarErrores() {
	var errores = feFiltrados();
	var total = 0;
	for (var i = 0; i < errores.length; i++) {
		total += Number(errores[i].valor_dian !== null && errores[i].valor_dian !== undefined ?
			errores[i].valor_dian : errores[i].valor_sistema) || 0;
	}
	$('#feErroresResumen').text(feConciliado || errores.length + ' error(es) filtrados, por ' + fePesos(total) +
		(errores.length > FE_MAXIMO_FILAS ? '. Se muestran los primeros ' + FE_MAXIMO_FILAS +
			'; use los filtros para ver los demás.' : '.'));
	var cuerpo = $('#feErroresTabla tbody').empty();
	for (var j = 0; j < errores.length && j < FE_MAXIMO_FILAS; j++) {
		cuerpo.append(feFilaError(errores[j]));
	}
}

function feFilaError(e) {
	var valor = function (v) {
		return v === null || v === undefined ? '' : fePesos(v);
	};
	var fila = $('<tr/>');
	fila.append($('<td/>').text(e.tienda || '?'));
	fila.append($('<td/>').text(e.fecha));
	fila.append($('<td/>').text(e.referencia));
	fila.append($('<td class="fe-der"/>').text(valor(e.valor_sistema)));
	fila.append($('<td class="fe-der"/>').text(valor(e.valor_dian)));
	fila.append($('<td/>').append($('<strong/>').text(FE_TIPOS[e.tipo] || e.tipo), '<br/>',
		$('<span class="small text-muted"/>').text(e.detalle)));

	var estado = $('<select class="form-control input-sm"/>').css({ display: 'inline-block', width: '110px' });
	$.each(FE_ESTADOS, function (i, opcion) {
		estado.append($('<option/>').val(opcion[0]).text(opcion[1]));
	});
	estado.val(e.estado);
	var nota = $('<input type="text" class="form-control input-sm" maxlength="500" placeholder="Nota"/>')
		.css({ display: 'inline-block', width: '190px' }).val(e.nota);
	var guardar = $('<button type="button" class="btn btn-default btn-sm">Guardar</button>').click(function () {
		feGuardarTramite([e.clave], estado.val(), nota.val());
	});
	var celda = $('<td/>').append(estado, ' ', nota, ' ', guardar);
	if (e.reintentable && (e.estado === 'PENDIENTE' || e.estado === 'EN_TRAMITE')) {
		celda.append(' ', $('<button type="button" class="btn btn-warning btn-sm">Facturar de nuevo</button>')
			.click(function () {
				if (window.confirm('El ' + e.referencia.toLowerCase() + ' de ' + e.tienda +
						' se va a facturar con la fecha de HOY. ¿Continuar?')) {
					feRefacturar([e], 0, 0, []);
				}
			}));
	}
	if (e.usuario) {
		celda.append($('<div class="small text-muted"/>').text('Último cambio: ' + e.usuario));
	}
	return fila.append(celda);
}

function feAvisoErrores(clase, texto) {
	$('#feErroresMensaje').empty().append($('<div class="alert alert-' + clase + '"/>').text(texto));
}

function feGuardarTramite(claves, estado, nota) {
	$.ajax({
		url: server + 'GestionarErrorFacturacion',
		type: 'post',
		dataType: 'json',
		traditional: true,
		data: { accion: 'guardar', clave: claves, estado: estado, nota: nota },
		success: function (d) {
			if (d.error) {
				feAvisoErrores('danger', d.error);
				return;
			}
			feErrores(feMesErrores);
		},
		error: function () {
			feAvisoErrores('danger', 'No se pudo guardar.');
		}
	});
}

/** Manda los pedidos uno por uno a la cola de su tienda y al final cuenta como le fue. */
function feRefacturar(pedidos, indice, hechos, fallos) {
	if (indice >= pedidos.length) {
		var texto = hechos + ' pedido(s) quedaron en la cola de facturación de su tienda.';
		if (fallos.length > 0) {
			texto += ' No se pudieron ' + fallos.length + ': ' + fallos.slice(0, 5).join(' | ');
		}
		feErrores(feMesErrores);
		//El refresco limpia el mensaje, por eso se avisa aparte.
		window.alert(texto);
		return;
	}
	var e = pedidos[indice];
	feAvisoErrores('info', 'Enviando ' + (indice + 1) + ' de ' + pedidos.length + '...');
	$.ajax({
		url: server + 'GestionarErrorFacturacion',
		type: 'post',
		dataType: 'json',
		data: { accion: 'reintentar', idtienda: e.idtienda, pedido: e.pedido },
		success: function (d) {
			if (d.error) {
				fallos.push(e.tienda + ' ' + e.pedido + ': ' + d.error);
			} else {
				hechos++;
			}
			feRefacturar(pedidos, indice + 1, hechos, fallos);
		},
		error: function () {
			fallos.push(e.tienda + ' ' + e.pedido + ': no respondió');
			feRefacturar(pedidos, indice + 1, hechos, fallos);
		}
	});
}

/** El total del mes, tienda por tienda, como se le entrega al contador, y lo que falta por decidir. */
function fePintarTotal() {
	var d = feResumenMes;
	if (!d || d.mes !== feMesErrores) {
		return;
	}
	var desde = d.mes + '-01';
	var sinDecidir = {};
	var cuantos = 0;
	var cuanto = 0;
	for (var i = 0; i < feListaErrores.length; i++) {
		var e = feListaErrores[i];
		//Solo lo de este mes y lo que nadie ha decidido: en tramite ya tiene dueno, y lo demas esta cerrado.
		if (e.estado !== 'PENDIENTE' || e.fecha < desde) {
			continue;
		}
		var valor = Number(e.valor_dian !== null && e.valor_dian !== undefined ? e.valor_dian : e.valor_sistema) || 0;
		if (!sinDecidir[e.idtienda]) {
			sinDecidir[e.idtienda] = { cantidad: 0, valor: 0 };
		}
		sinDecidir[e.idtienda].cantidad++;
		sinDecidir[e.idtienda].valor += valor;
		cuantos++;
		cuanto += valor;
	}

	var tiendas = d.tiendas.slice().sort(function (a, b) {
		return a.orden - b.orden;
	});
	var cuerpo = '';
	var total = 0;
	for (var j = 0; j < tiendas.length; j++) {
		var t = tiendas[j];
		var pendiente = sinDecidir[t.idtienda] || { cantidad: 0, valor: 0 };
		if (t.facturas.cantidad === 0 && t.notas.cantidad === 0 && pendiente.cantidad === 0) {
			continue;
		}
		total += t.neto_total;
		cuerpo += feFilaTotal('Pizza Americana ' + t.nombre_contador, t.neto_total, pendiente);
	}
	if (sinDecidir[0]) {
		cuerpo += feFilaTotal('Sin tienda identificada', 0, sinDecidir[0]);
	}
	$('#feTotalTabla tbody').html(cuerpo);
	$('#feTotalTabla tfoot').html(feFilaTotal('TOTAL', total, { cantidad: cuantos, valor: cuanto }));
	$('#feTotalTitulo').text('Total del mes: del ' + feDia(d.desde) + ' al ' + feDia(d.hasta) + ' de ' +
		d.mes.substring(0, 4));
	$('#feTotalEstado').html(cuantos > 0 ?
		'<div class="alert alert-warning">Todavía hay ' + cuantos + ' error(es) sin decidir, por ' + fePesos(cuanto) +
			'. Márquelos arriba como en trámite, resueltos o que no se tramitan.</div>' :
		'<div class="alert alert-success">' + (feConciliado || 'No quedan errores sin decidir en este periodo.') + '</div>');
	$('#feTotalPanel').show();
}

function feFilaTotal(nombre, neto, pendiente) {
	//Igual que el archivo del contador: la base sale de dividir el total por 1.08.
	var base = neto / 1.08;
	return '<tr><td>' + feEscapar(nombre) + '</td><td class="fe-der">' + fePesos(base) + '</td><td class="fe-der">' +
		fePesos(base * 0.08) + '</td><td class="fe-der fe-neto">' + fePesos(neto) + '</td><td class="fe-der ' +
		(pendiente.cantidad > 0 ? 'fe-alerta' : '') + '">' + pendiente.cantidad + '</td><td class="fe-der ' +
		(pendiente.cantidad > 0 ? 'fe-alerta' : '') + '">' + fePesos(pendiente.valor) + '</td></tr>';
}
