/*
 * Envio de publicidad.
 *
 * Reemplaza a "Segmentacion Cliente" en lo que esa hacia mal: agrupaba por
 * correo, asi que quien tenia dos correos recibia dos veces y las 43.177
 * personas que compran sin correo no existian. Aqui el publico son PERSONAS, y
 * el canal decide por donde se les llega.
 *
 * ES5 -var y function-: convive con jQuery 1.11.
 */

var epCanal = 'C';
var epAlcance = null;
var epEnvio = 0;
var epReloj = null;
var epCampanas = [];
var epOfertas = [];
var epDatosCronograma = { programadas: [], eventos: [], hoy: '' };
var epDiaSeleccionado = '';

$(document).ready(function () {

	epCargarTiendas();
	epCargarSegmentos();
	epCargarFamilias();
	epCargarPlantillas();
	epCargarCampanas();
	epCargarOfertas();
	epCargarHistorial();
	epCargarCatalogos();
	epCargarProgramadas();
	epCargarCronogramaQuincenal();

	//Crear campana nueva o volver a la lista. Son dos modos y no dos campos
	//sueltos: con los dos a la vista, nadie sabe cual manda.
	$('#ep-nuevacampana').click(function (e) {
		e.preventDefault();
		epModoNueva(true);
	});
	$('#ep-volvercampana').click(function (e) {
		e.preventDefault();
		epModoNueva(false);
	});

	$('#ep-campana').change(epTraerCampana);

	$('#ep-masfiltros').click(function (e) {
		e.preventDefault();
		$('#ep-avanzados').slideToggle();
	});

	$('#ep-oferta').change(function () { epPintarCanal(); });

	$('#ep-canales').on('click', '.ep-canal', function () {
		//Con oferta hay DOS canales posibles, y los dos emiten el codigo de cada persona:
		//  correo directo  arma el correo de la oferta en Java; uno cada 30 s, tope 50
		//  Brevo correo    manda la plantilla con el codigo en {{ params.codigo }}; masivo
		//Por WhatsApp NO: esa plantilla no recibe el codigo por destinatario.
		if (epIdOferta() > 0 && $(this).data('canal') === 'W') { return; }
		$('#ep-canales .ep-canal').removeClass('sel');
		$(this).addClass('sel');
		epCanal = $(this).data('canal');
		epPintarCanal();
	});

	$('#ep-universo').change(function () {
		//El universo completo y los filtros se pelean: si estan los dos, nadie
		//sabe cual mando. Se apaga uno.
		$('#ep-filtros').toggle(!this.checked);
		epLimpiarAlcance();
	});

	//Atajo de campana de punto de venta: deja puestos los dos filtros que la definen y
	//dispara el conteo, para ver de una cuanta gente alcanza.
	$('#ep-atajo-pv').click(function () {
		$('#ep-canalventa').val('TIENDA');
		if ($('#ep-diastienda').val() === '') { $('#ep-diastienda').val(180); }
		epLimpiarAlcance();
		epContar();
	});

	$('#ep-contar').click(epContar);
	$('#ep-enviar').click(epEnviar);
	$('#ep-probar').click(epProbar);
	$('#ep-detener').click(epDetener);

	//El tope no cambia el publico, solo cuantos salen hoy: no invalida la
	//cuenta, se repinta y ya.
	$('#ep-tope').on('change keyup', epPintarAlcance);

	//Programar para despues: prender la casilla muestra la fecha y cambia el texto del boton.
	$('#ep-programar').change(function () {
		$('#ep-programar-campos').toggle(this.checked);
		if (this.checked) {
			if (!$('#ep-cuando').val()) { $('#ep-cuando').val(epSugerida()); }
			epCargarCronogramaQuincenal();
		}
		epPintarAlcance();
	});
	$('#ep-cuando').on('change keyup', epPintarAlcance);

	// Botones rápidos de hora para la programación
	$('#ep-btn-hora-almuerzo').click(function () { epFijarHora('11:30'); });
	$('#ep-btn-hora-cena').click(function () { epFijarHora('17:30'); });

	// Botones de vista en el Cronograma Quincenal
	$('#btn-vista-calendario-q').click(function () {
		$(this).addClass('active btn-primary').removeClass('btn-default');
		$('#btn-vista-lista-q').removeClass('active btn-primary').addClass('btn-default');
		$('#contenedor-vista-calendario-q').show();
		$('#contenedor-vista-lista-q').hide();
	});
	$('#btn-vista-lista-q').click(function () {
		$(this).addClass('active btn-primary').removeClass('btn-default');
		$('#btn-vista-calendario-q').removeClass('active btn-primary').addClass('btn-default');
		$('#contenedor-vista-lista-q').show();
		$('#contenedor-vista-calendario-q').hide();
	});

	$('#btn-refrescar-cronograma').click(function () {
		epCargarCronogramaQuincenal();
	});

	$('#btn-ir-programar-nuevo').click(function () {
		$('.nav-tabs a[href="#tab-campana"]').tab('show');
		if (!$('#ep-programar').is(':checked')) {
			$('#ep-programar').prop('checked', true).trigger('change');
		}
		$('html, body').animate({ scrollTop: $('#ep-programar-campos').offset().top - 80 }, 400);
	});

	$(document).on('click', '.ep-ir-a-cronograma', function (e) {
		e.preventDefault();
		$('.nav-tabs a[href="#tab-cronograma"]').tab('show');
	});

	$('a[href="#tab-cronograma"]').on('shown.bs.tab', function () {
		epCargarCronogramaQuincenal();
	});

	// Al hacer clic en un día del selector de quincena en la pestaña Campaña
	$('#ep-selector-quincena').on('click', '.q-card-dia-sel', function () {
		var f = $(this).data('fecha');
		if (f) { epSeleccionarDia(f); }
	});

	// Al hacer clic en "+ Programar" dentro de un día de la cuadrícula
	$('#rejilla-quincena').on('click', '.btn-programar-en-dia', function () {
		var f = $(this).data('fecha');
		$('.nav-tabs a[href="#tab-campana"]').tab('show');
		if (!$('#ep-programar').is(':checked')) {
			$('#ep-programar').prop('checked', true).trigger('change');
		}
		if (f) { epSeleccionarDia(f); }
		$('html, body').animate({ scrollTop: $('#ep-programar-campos').offset().top - 80 }, 400);
	});

	//Los programados cambian solos de estado (salen a su hora): se refrescan cada minuto.
	setInterval(function () {
		epCargarProgramadas();
		epCargarCronogramaQuincenal();
	}, 60000);

	//Cualquier cambio de filtro invalida la cuenta: no se puede enviar contra
	//un numero que ya no corresponde a lo que esta en pantalla.
	$('#ep-filtros').on('change', 'input,select', epLimpiarAlcance);

	//Los dos minimos del gusto solo se ven cuando hay familia escogida: sin
	//ella no quieren decir nada y solo estorban.
	$('#ep-familia').change(function () {
		$('#ep-gusto-detalle').toggle($(this).val() !== '');
	});

	//Las listas de seleccion multiple no traen forma obvia de desmarcar (hay que saber que es Ctrl+clic): un enlace debajo de cada una.
	$('#ep-filtros select[multiple]').each(function () {
		var lista = $(this);
		$('<a href="#" class="ep-quitar" style="font-size:11.5px;">Quitar selecci&oacute;n</a>').insertAfter(lista).click(function (e) {
			e.preventDefault();
			lista.val([]).trigger('change');
		});
	});

	epPintarCanal();
});

// ===========================================================================
// Plomeria
// ===========================================================================

function epEscapar(t) {
	return ($('<div/>').text(t === null || t === undefined ? '' : t).html());
}

function epMiles(n) {
	var texto = String(Math.round(Number(n) || 0));
	var salida = '';
	for (var i = 0; i < texto.length; i++) {
		if (i > 0 && (texto.length - i) % 3 === 0) { salida += '.'; }
		salida += texto.charAt(i);
	}
	return (salida);
}

function epPesos(v) { return ('$' + epMiles(v)); }

function epMensaje(clase, texto) {
	$('#ep-mensaje').html('<div class="ep-aviso ' + clase + '">' + texto + '</div>');
}

function epNombreCanal(c) {
	if (c === 'W') { return ('WhatsApp por Brevo'); }
	if (c === 'D') { return ('Correo directo'); }
	return ('Correo por Brevo');
}

/* Los filtros tal como los espera el servlet. */
function epFiltro() {
	var d = { accion: 'alcance' };
	if ($('#ep-universo').is(':checked')) {
		d.universo = 'S';
		return (d);
	}
	var segmentos = $('#ep-segmentos').val();
	if (segmentos && segmentos.length > 0) { d.segmentos = segmentos.join(','); }
	if ($('#ep-tienda').val()) { d.idtienda = $('#ep-tienda').val(); }
	if ($('#ep-pedidosmin').val()) { d.pedidosmin = $('#ep-pedidosmin').val(); }
	if ($('#ep-valormin').val()) { d.valormin = $('#ep-valormin').val(); }
	if ($('#ep-diasmin').val()) { d.diasmin = $('#ep-diasmin').val(); }
	if ($('#ep-diasmax').val()) { d.diasmax = $('#ep-diasmax').val(); }
	//OJO: "canal" aqui es POR DONDE COMPRA -mostrador o domicilio-, que es lo
	//que espera SegmentacionPersonaCtrl.filtroDe. El canal por el que sale la
	//campana va aparte, como canalenvio. Tuvieron el mismo nombre y el de envio
	//le pisaba el valor a este: el 2026-09-25 la pantalla conto 53 personas de
	//mostrador y mando a 3.135, porque al enviar el filtro de mostrador se
	//perdia.
	d.canal = $('#ep-canalventa').val();
	//Campana de punto de venta: ultima compra EN MOSTRADOR y en cual tienda.
	//Sin valor no viajan, y el servidor lo lee como "sin filtro".
	if ($('#ep-diastienda').val() !== '') { d.diastienda = $('#ep-diastienda').val(); }
	if ($('#ep-tiendamostrador').val()) { d.tiendamostrador = $('#ep-tiendamostrador').val(); }

	//El gusto. Los dos minimos solo viajan si hay familia escogida: sin ella
	//no quieren decir nada y dejarian por fuera a todo el que no tiene perfil.
	if ($('#ep-familia').val()) {
		d.familiafavorita = $('#ep-familia').val();
		if ($('#ep-fidelidadmin').val()) { d.fidelidadmin = $('#ep-fidelidadmin').val(); }
		if ($('#ep-pizzasmin').val()) { d.pizzasmin = $('#ep-pizzasmin').val(); }
	}

	//Los que venian de la pantalla anterior.
	if ($('#ep-diassinpublicidad').val()) { d.diassinpublicidad = $('#ep-diassinpublicidad').val(); }
	if ($('#ep-excluirplataformas').is(':checked')) { d.excluirplataformas = 'S'; }
	if ($('#ep-pedidosmax').val()) { d.pedidosmax = $('#ep-pedidosmax').val(); }
	if ($('#ep-puntosmin').val()) { d.puntosmin = $('#ep-puntosmin').val(); }
	if ($('#ep-soloclub').is(':checked')) { d.soloclub = 'S'; }
	if ($('#ep-correo').val()) { d.correo = $('#ep-correo').val(); }
	if ($('#ep-comprodesde').val()) { d.comprodesde = $('#ep-comprodesde').val(); }
	if ($('#ep-comprohasta').val()) { d.comprohasta = $('#ep-comprohasta').val(); }
	epLista(d, 'tiposcliente', '#ep-tiposcliente');
	//Gustos del cliente (hincha de Nacional, del Medellin...). Si no se escoge ninguno
	//no se filtra, que es como se comportaba la pantalla antes de que existieran.
	epLista(d, 'marcas', '#ep-marcas');
	epLista(d, 'productos', '#ep-productos');
	epLista(d, 'especialidades', '#ep-especialidades');
	epLista(d, 'promociones', '#ep-promociones');
	return (d);
}

/* Las listas van separadas por coma, como en el resto de la pantalla. */
function epLista(destino, campo, selector) {
	var v = $(selector).val();
	if (v && v.length > 0) { destino[campo] = v.join(','); }
}

// ===========================================================================
// Cargas iniciales
// ===========================================================================

function epCargarTiendas() {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'tiendas' }, function (d) {
		var html = '<option value="">Todas</option>';
		var lista = (d && d.tiendas) ? d.tiendas : [];
		for (var i = 0; i < lista.length; i++) {
			html += '<option value="' + lista[i].idtienda + '">' + epEscapar(lista[i].nombre) + '</option>';
		}
		$('#ep-tienda').html(html);
		$('#ep-tiendamostrador').html(html);
	}).fail(function () {
		$('#ep-tienda').html('<option value="">Todas</option>');
		$('#ep-tiendamostrador').html('<option value="">Todas</option>');
	});
}

/*
 * Las especialidades favoritas, para el filtro de gusto.
 *
 * Salen de los datos y no de una lista escrita aqui: el dia que entre una
 * especialidad nueva, aparece sola. Cada opcion dice a cuanta gente le gusta
 * de verdad -la que cumple el minimo- porque la lista pelada engana: hay
 * familias con tres personas, y escoger una de esas es armar una campana para
 * nadie.
 */
function epCargarFamilias() {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'familias' }, function (d) {
		var lista = (d && d.familias) ? d.familias : [];
		var html = '<option value="">Cualquiera</option>';
		for (var i = 0; i < lista.length; i++) {
			html += '<option value="' + epEscapar(lista[i].familia) + '">' +
				epEscapar(lista[i].familia) + ' (' + lista[i].claras + ')</option>';
		}
		$('#ep-familia').html(html);
	}).fail(function () {
		//Sin la lista el filtro no se puede usar, pero la pantalla sirve igual:
		//es un filtro mas, no el envio.
		$('#ep-familia').html('<option value="">Cualquiera</option>');
	});
}

/*
 * Los segmentos salen de crm.segmento_definicion, no de una lista escrita aqui.
 *
 * Estaban escritos a mano y la lista quedo vieja: faltaban ORO -el mejor
 * publico que hay- y CASI PERDIDO, y sobraba UNICA COMPRA, que no existe. Un
 * segmento que falta en el filtro no da error: simplemente no se puede escoger,
 * y nadie se entera. Por eso se leen.
 */
function epCargarSegmentos() {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'segmentos' }, function (d) {
		var lista = (d && d.segmentos) ? d.segmentos : [];
		var html = '';
		for (var i = 0; i < lista.length; i++) {
			html += '<option value="' + epEscapar(lista[i]) + '">' + epEscapar(lista[i]) + '</option>';
		}
		$('#ep-segmentos').html(html);
	}).fail(function () {
		//Sin la lista no se puede segmentar. Se dice, en vez de dejar un
		//desplegable vacio que parece un error de la pantalla.
		$('#ep-segmentos').html('');
		epMensaje('ep-aviso-mal', 'No se pudo cargar la lista de segmentos. ' +
			'Puede enviar marcando <b>Todo el CRM</b>, o recargue la pantalla.');
	});
}

/*
 * Productos, especialidades y promociones para los filtros avanzados.
 *
 * Cada carga va por su lado y falla sola: si un catalogo no responde, ese
 * filtro queda vacio pero la pantalla sirve igual. Son filtros opcionales y no
 * pueden tumbar el envio.
 */
function epCargarCatalogos() {
	epLlenarSelect('#ep-productos', 'GetTodosProductos',
		['idproducto', 'id'], ['descripcion', 'nombre', 'nombreproducto']);
	epLlenarSelect('#ep-especialidades', 'GetEspecialidades?idexcepcion=0&idproducto=0',
		['idespecialidad', 'id'], ['descripcion', 'nombre']);
	epLlenarSelect('#ep-promociones', 'getExcepcionesPrecio',
		['idexcepcion', 'id'], ['descripcion', 'nombre', 'nombre_excepcion']);
}

/*
 * Llena un desplegable de un servicio que no siempre devuelve lo mismo.
 *
 * Los servicios viejos del central responden a veces un arreglo pelado y a
 * veces un objeto con la lista adentro, y los nombres de campo cambian entre
 * uno y otro. En vez de averiguar cada caso, se prueban los nombres posibles:
 * es codigo de pantalla, no vale la pena tocar seis servicios que ya andan.
 */
function epLlenarSelect(selector, url, campoId, campoNombre) {
	$.getJSON(server + url, function (d) {
		var lista = d;
		if (!$.isArray(lista)) {
			for (var k in d) {
				if (d.hasOwnProperty(k) && $.isArray(d[k])) { lista = d[k]; break; }
			}
		}
		if (!$.isArray(lista)) { return; }
		var html = '';
		for (var i = 0; i < lista.length; i++) {
			var id = epPrimero(lista[i], campoId);
			var nom = epPrimero(lista[i], campoNombre);
			if (id) { html += '<option value="' + id + '">' + epEscapar(nom || id) + '</option>'; }
		}
		$(selector).html(html);
	}).fail(function () {
		//Sin catalogo, el filtro queda vacio. No se avisa: es opcional.
	});
}

function epPrimero(obj, nombres) {
	for (var i = 0; i < nombres.length; i++) {
		if (obj[nombres[i]] !== undefined && obj[nombres[i]] !== null) { return (obj[nombres[i]]); }
	}
	return ('');
}

/*
 * El maestro de campanas, para el desplegable.
 *
 * De paso trae los dias de descanso por defecto -el parametro
 * PUBLICIDADDIASMINIMOS- y lo deja puesto en el filtro. Que venga puesto es lo
 * que hace que el caso normal -no volverle a escribir al que acaba de recibir-
 * no dependa de que alguien se acuerde de escribirlo.
 */
function epCargarCampanas(seleccionar) {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'campanas' }, function (d) {
		epCampanas = (d && d.campanas) ? d.campanas : [];
		var html = '<option value="">-- escoja una campa&ntilde;a --</option>';
		for (var i = 0; i < epCampanas.length; i++) {
			var c = epCampanas[i];
			var detalle = c.envios > 0
				? (' (' + c.envios + (c.envios === 1 ? ' env&iacute;o' : ' env&iacute;os') + ')')
				: ' (sin enviar)';
			html += '<option value="' + c.idcampana + '">' + epEscapar(c.nombre) + detalle + '</option>';
		}
		$('#ep-campana').html(html);

		if ($('#ep-diassinpublicidad').val() === '') {
			$('#ep-diassinpublicidad').val(d && d.dias_defecto ? d.dias_defecto : 30);
		}
		//Recien creada una campana, se deja escogida: la tanda de manana sale
		//sin volver a escribir el nombre, que es de lo que se trata.
		if (seleccionar) {
			epModoNueva(false);
			$('#ep-campana').val(String(seleccionar));
			epTraerCampana();
		} else if (epCampanas.length === 0) {
			//Sin ninguna campana todavia, se arranca directo en modo nueva: no
			//tiene sentido mostrar una lista vacia y pedir que escoja de ella.
			epModoNueva(true);
		}
	}).fail(function () {
		$('#ep-campana').html('<option value="">No se pudieron cargar</option>');
		epModoNueva(true);
	});
}

/* Alterna entre escoger del maestro y crear una campana nueva. */
function epModoNueva(nueva) {
	$('#ep-caja-nombre').toggle(nueva);
	$('#ep-campana').closest('.ep-campo').toggle(!nueva);
	if (nueva) {
		$('#ep-campana').val('');
		$('#ep-nombre').focus();
	} else {
		$('#ep-nombre').val('');
	}
}

/*
 * Al escoger una campana, vuelve puesto lo de la vez pasada.
 *
 * Es lo que hace que reusar sea un clic y no volver a armarlo todo. Los filtros
 * NO se restauran: quedaron guardados como texto para poder leerlos, pero
 * reconstruirlos a medias seria peor que no hacerlo, porque nadie sabria cuales
 * quedaron puestos de verdad.
 */
function epTraerCampana() {
	var id = $('#ep-campana').val();
	if (!id) { return; }
	var c = null;
	for (var i = 0; i < epCampanas.length; i++) {
		if (String(epCampanas[i].idcampana) === String(id)) { c = epCampanas[i]; break; }
	}
	if (!c) { return; }

	if (c.canal) {
		epCanal = c.canal;
		$('#ep-canales .ep-canal').removeClass('sel');
		$('#ep-canales .ep-canal[data-canal="' + c.canal + '"]').addClass('sel');
		epPintarCanal();
	}
	if (c.idplantilla) { $('#ep-plantilla').val(c.idplantilla); }
	if (c.asunto) { $('#ep-asunto').val(c.asunto); }
	if (c.cuerpo) { $('#ep-cuerpo').val(c.cuerpo); }
	if (c.tope) { $('#ep-tope').val(c.tope); }
	if (c.dias_sin_publicidad) { $('#ep-diassinpublicidad').val(c.dias_sin_publicidad); }

	var nota = 'Es la tanda n&uacute;mero ' + (Number(c.envios) + 1) + ' de esta campa&ntilde;a.';
	if (c.filtros) {
		nota += ' La vez pasada se mand&oacute; con: <i>' + epEscapar(c.filtros) + '</i>.';
	}
	$('#ep-campana-nota').html(nota + ' <a href="#" id="ep-nuevacampana2">Crear otra campa&ntilde;a</a>.');
	$('#ep-nuevacampana2').click(function (e) { e.preventDefault(); epModoNueva(true); });

	//El publico cambia con el canal, asi que la cuenta anterior ya no vale.
	epLimpiarAlcance();
}

function epCargarPlantillas() {
	$.getJSON(server + 'ObtenerPlantillaBrevo', function (d) {
		var lista = d && d.plantillas ? d.plantillas : (d && d.length ? d : []);
		var html = '<option value="">Escoja la plantilla</option>';
		for (var i = 0; i < lista.length; i++) {
			var p = lista[i];
			var id = p.id || p.idplantilla || p.templateId;
			var nom = p.nombre || p.name || ('Plantilla ' + id);
			html += '<option value="' + id + '">' + epEscapar(nom) + '</option>';
		}
		$('#ep-plantilla').html(html);
	}).fail(function () {
		$('#ep-plantilla').html('<option value="">No se pudieron cargar</option>');
	});
}

// ===========================================================================
// El canal
// ===========================================================================

function epIdOferta() {
	return (parseInt($('#ep-oferta').val(), 10) || 0);
}

function epOfertaDe(id) {
	for (var i = 0; i < epOfertas.length; i++) {
		if (epOfertas[i].idoferta === id) { return epOfertas[i]; }
	}
	return null;
}

function epCargarOfertas() {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'ofertas' }, function (d) {
		epOfertas = d.ofertas || [];
		var s = $('#ep-oferta');
		for (var i = 0; i < epOfertas.length; i++) {
			var o = epOfertas[i];
			var beneficio = o.porcentaje > 0 ? (o.porcentaje + '%') : epPesos(o.valor);
			s.append($('<option>').val(o.idoferta).text(o.nombre + ' (' + beneficio + ', vence a ' + o.dias + ' d\u00edas)'));
		}
	});
}

function epPintarCanal() {
	var oferta = epOfertaDe(epIdOferta());
	if (oferta) {
		//Con oferta se puede por correo directo o por Brevo correo. WhatsApp no, porque esa
		//plantilla no recibe el codigo por destinatario: si estaba escogido, se pasa a Brevo.
		if (epCanal === 'W') { epCanal = 'C'; }
		$('#ep-canales .ep-canal').removeClass('sel')
			.filter('[data-canal="' + epCanal + '"]').addClass('sel');
		var cupo = oferta.max_emision > 0
			? (' Quedan ' + epMiles(Math.max(0, oferta.max_emision - oferta.emitidos)) + ' de ' + epMiles(oferta.max_emision) + ' c\u00f3digos por emitir.')
			: '';
		if (epCanal === 'D') {
			$('#ep-oferta-nota').html('Cada persona recibe <b>su propio c\u00f3digo de un solo uso</b>, que vence a los ' + oferta.dias +
				' d\u00edas, dentro del correo de la oferta. Sale por correo directo: ' + (epAlcance ? (epAlcance.tope_directo || 50) : 50) +
				' por tanda, uno cada 30 segundos.' + cupo);
		} else {
			//Por Brevo el codigo viaja en los params, asi que la plantilla TIENE que
			//mostrarlos. Si no los lleva, el correo sale sin codigo y el cliente llega
			//al mostrador con un descuento que nadie le puede aplicar.
			$('#ep-oferta-nota').html('Cada persona recibe <b>su propio c\u00f3digo de un solo uso</b>, que vence a los ' +
				oferta.dias + ' d\u00edas. Sale por Brevo, masivo y por lotes.' + cupo +
				'<br><b>La plantilla de Brevo tiene que mostrar</b> <code>{{ params.codigo }}</code>' +
				' y <code>{{ params.vence }}</code>; tambi\u00e9n puede usar <code>{{ params.nombre }}</code>.' +
				' Si la plantilla no los trae, el correo sale <b>sin c\u00f3digo</b>.');
		}
	} else {
		$('#ep-oferta-nota').html('Con una oferta, cada persona recibe <b>su propio c\u00f3digo de un solo uso</b>, que vence a los d\u00edas que tenga la oferta.');
	}
	var directo = (epCanal === 'D');
	$('#ep-caja-plantilla').toggle(!directo);
	$('#ep-caja-cuerpo').toggle(directo && !oferta);
	$('#ep-caja-asunto').toggle(!oferta);
	$('#ep-caja-prueba').toggle(!oferta);
	epPintarAlcance();
}

// ===========================================================================
// Contar el publico
// ===========================================================================

function epLimpiarAlcance() {
	epAlcance = null;
	$('#ep-enviar').prop('disabled', true);
	$('#ep-cifras').html('<p class="ep-nota" style="margin:0;">El filtro cambi&oacute;. ' +
		'Vuelva a contar antes de enviar.</p>');
	$('#ep-excluidos').html('');
}

function epContar() {
	$('#ep-mensaje').html('');
	$('#ep-contar').prop('disabled', true).text('Contando...');
	$.getJSON(server + 'EnvioPublicidad', epFiltro(), function (d) {
		$('#ep-contar').prop('disabled', false).text('Contar a cuántos le llega');
		if (d.error) { epMensaje('ep-aviso-mal', epEscapar(d.error)); return; }
		epAlcance = d;
		epPintarAlcance();
	}).fail(function () {
		$('#ep-contar').prop('disabled', false).text('Contar a cuántos le llega');
		epMensaje('ep-aviso-mal', 'No se pudo contar el p&uacute;blico.');
	});
}

function epPintarAlcance() {
	if (!epAlcance) { return; }
	var d = epAlcance;

	//Cuanta gente alcanza ESTE canal. Es el numero que importa: por correo no
	//se le llega a quien no tiene correo, por mas que cumpla el filtro.
	var alcanzables = (epCanal === 'W') ? d.con_celular : d.con_correo;
	var topeDirecto = d.tope_directo || 50;
	var alcanza = alcanzables;
	if (epCanal === 'D' && alcanza > topeDirecto) { alcanza = topeDirecto; }

	//El tope de la tanda: cuantos salen HOY de todos los que califican.
	var tope = parseInt($('#ep-tope').val(), 10);
	if (!(tope > 0)) { tope = 0; }
	if (epCanal === 'D' && (tope === 0 || tope > topeDirecto)) { tope = topeDirecto; }
	var quedan = 0;
	if (tope > 0 && alcanza > tope) {
		quedan = alcanza - tope;
		alcanza = tope;
	}

	$('#ep-det-c').html(epMiles(d.con_correo) + ' con correo');
	$('#ep-det-w').html(epMiles(d.con_celular) + ' con celular');
	$('#ep-det-d').html('m&aacute;ximo ' + topeDirecto + ', uno cada ' + (d.segundos_directo || 30) + ' segundos');

	var pie = 'El filtro encontr&oacute; ' + epMiles(d.personas) + ' personas en total.';
	if (quedan > 0) {
		//Se dice cuantos quedan para la proxima porque es justo lo que hace que
		//partir el envio en tandas se entienda: no es que se pierdan, es que
		//les toca despues.
		pie += '<br><b>' + epMiles(quedan) + '</b> quedan para las pr&oacute;ximas tandas.';
	}

	$('#ep-cifras').html(
		'<div class="ep-cifra"><div class="valor">' + epMiles(alcanza) + '</div>' +
		'<div class="rotulo">personas por ' + epNombreCanal(epCanal) + '</div></div>' +
		'<p class="ep-nota" style="text-align:center;margin:0;">' + pie + '</p>');

	var extra = '';
	if (d.sin_consentimiento > 0) {
		extra += '<div class="ep-cifra ep-excluidos"><div class="valor">' +
			epMiles(d.sin_consentimiento) + '</div>' +
			'<div class="rotulo">excluidas: no autorizaron</div></div>';
	}
	if (epCanal === 'D') {
		var minutos = Math.round(alcanza * (d.segundos_directo || 30) / 60);
		extra += '<div class="ep-peligro">El correo directo sale de la cuenta de la empresa. ' +
			'Se manda de a uno cada ' + (d.segundos_directo || 30) + ' segundos para no quemar la ' +
			'reputaci&oacute;n del dominio: estos ' + alcanza + ' se demoran unos <b>' + minutos +
			' minutos</b>. Lo hace el servidor, as&iacute; que puede cerrar esta pantalla.</div>';
	} else if (alcanza > 20000) {
		extra += '<div class="ep-peligro">Le va a escribir a m&aacute;s de ' + epMiles(alcanza) +
			' personas. Revise que el filtro sea el que quiere antes de enviar.</div>';
	}
	$('#ep-excluidos').html(extra);

	//Con la casilla de programar prendida el boton dice lo que de verdad va a hacer: no envia, deja
	//programado. Si ademas no hay fecha puesta, lo dice, para que no se oprima a ciegas.
	var textoBoton = 'Enviar a ' + epMiles(alcanza) + ' personas';
	if (epProgramando()) {
		textoBoton = 'Programar para el ' + epCuandoTexto() + ' a unas ' + epMiles(alcanza) + ' personas';
	}
	$('#ep-enviar').prop('disabled', alcanza === 0)
		.text(alcanza === 0 ? 'No hay a quién enviarle' : textoBoton);
}

// ===========================================================================
// Probar
// ===========================================================================

function epProbar() {
	var destino = $('#ep-prueba').val();
	if (!destino) { epMensaje('ep-aviso-mal', 'Escriba a d&oacute;nde quiere la prueba.'); return; }
	$('#ep-probar').prop('disabled', true).text('Enviando...');
	$.getJSON(server + 'EnvioPublicidad', {
		accion: 'probar', canalenvio: epCanal, destino: destino,
		idplantilla: $('#ep-plantilla').val(), asunto: $('#ep-asunto').val(),
		cuerpo: $('#ep-cuerpo').val()
	}, function (d) {
		$('#ep-probar').prop('disabled', false).text('Probar');
		if (d.error) { epMensaje('ep-aviso-mal', epEscapar(d.error)); return; }
		epMensaje(d.exito ? 'ep-aviso-ok' : 'ep-aviso-mal',
			d.exito ? 'Prueba enviada. Rev&iacute;sela antes de disparar la campa&ntilde;a.'
				: 'No sali&oacute;: ' + epEscapar(d.detalle));
	}).fail(function () {
		$('#ep-probar').prop('disabled', false).text('Probar');
		epMensaje('ep-aviso-mal', 'No se pudo enviar la prueba.');
	});
}

// ===========================================================================
// Enviar
// ===========================================================================

function epEnviar() {
	if (!epAlcance) { epMensaje('ep-aviso-mal', 'Cuente el p&uacute;blico primero.'); return; }

	var idCampana = $('#ep-campana').val();
	var nombre = $('#ep-nombre').val();
	if (!idCampana && !nombre) {
		epMensaje('ep-aviso-mal',
			'Escoja una campa&ntilde;a o p&oacute;ngale nombre a la nueva.');
		return;
	}
	var comoSeLlama = nombre || $('#ep-campana option:selected').text();
	var idOferta = epIdOferta();
	var programando = epProgramando();

	//Programar exige una fecha y hora futura: se dice aqui, antes de preguntar nada mas.
	if (programando) {
		if (!$('#ep-cuando').val()) {
			epMensaje('ep-aviso-mal', 'Escoja la fecha y la hora en que debe salir el env&iacute;o.');
			return;
		}
		if (new Date($('#ep-cuando').val()).getTime() < new Date().getTime() + 2 * 60000) {
			epMensaje('ep-aviso-mal', 'La hora tiene que ser futura: al menos dos minutos desde ahora. Si es para ya, quite la programaci&oacute;n y use Enviar.');
			return;
		}
	}

	var alcanza = (epCanal === 'W') ? epAlcance.con_celular : epAlcance.con_correo;
	var topeDirecto = epAlcance.tope_directo || 50;
	if (epCanal === 'D' && alcanza > topeDirecto) { alcanza = topeDirecto; }

	var tope = parseInt($('#ep-tope').val(), 10);
	if (!(tope > 0)) { tope = 0; }
	if (epCanal === 'D' && (tope === 0 || tope > topeDirecto)) { tope = topeDirecto; }
	if (tope > 0 && alcanza > tope) { alcanza = tope; }

	//Confirmacion con el numero escrito: que nadie pueda decir que no sabia a
	//cuanta gente le estaba escribiendo.
	var deOferta = idOferta > 0 ? ('\n\nCada persona recibe SU codigo de la oferta "' + epOfertaDe(idOferta).nombre + '".') : '';
	var pregunta;
	if (programando) {
		pregunta = 'Va a PROGRAMAR "' + comoSeLlama + '" por ' + epNombreCanal(epCanal) +
			' para el ' + epCuandoTexto() + ', a unas ' + epMiles(alcanza) + ' personas.' + deOferta +
			'\n\nEl público se arma a esa hora, con los datos de ese momento: la cifra puede variar un poco.' +
			' Si al llegar la hora el público creció de más, NO se envía nada.' +
			'\nPuede cancelarla antes desde la pestaña Campañas anteriores.\n\nContinuar?';
	} else {
		pregunta = 'Va a enviar "' + comoSeLlama + '" por ' + epNombreCanal(epCanal) +
			' a ' + epMiles(alcanza) + ' personas.' + deOferta + '\n\nEsto no se puede deshacer. Continuar?';
	}
	if (!confirm(pregunta)) {
		return;
	}

	var datos = epFiltro();
	datos.accion = programando ? 'programar' : 'enviar';
	if (programando) { datos.programar_para = $('#ep-cuando').val(); }
	datos.idcampana = idCampana || 0;
	datos.nombre = nombre || '';
	datos.canalenvio = epCanal;
	//Cuantos dijo la pantalla. El servidor NO envia si al cargar le salen mas:
	//es la red contra que un filtro se pierda por el camino y el envio se vaya
	//a mucha mas gente de la que uno aprobo.
	datos.esperados = alcanza;
	datos.tope = tope;
	datos.idplantilla = $('#ep-plantilla').val();
	datos.asunto = $('#ep-asunto').val();
	datos.cuerpo = $('#ep-cuerpo').val();
	datos.idoferta = idOferta;

	$('#ep-enviar').prop('disabled', true).text(programando ? 'Programando...' : 'Enviando...');
	$.post(server + 'EnvioPublicidad', datos, function (d) {
		if (d.error) {
			epMensaje('ep-aviso-mal', epEscapar(d.error));
			$('#ep-enviar').prop('disabled', false);
			epPintarAlcance();
			return;
		}
		if (programando) {
			//No hay avance que seguir: todavia no salio nada. Queda en la lista de programados.
			epMensaje('ep-aviso-ok', epEscapar(d.mensaje) +
				' Lo ve, y lo puede cancelar, en la pesta&ntilde;a Cronograma Quincenal.');
			$('#ep-enviar').prop('disabled', false);
			epPintarAlcance();
			epCargarProgramadas();
			epCargarCronogramaQuincenal();
			return;
		}
		epEnvio = d.idenvio;
		epMensaje('ep-aviso-ok', epEscapar(d.mensaje));
		$('#ep-avance').show();
		$('#ep-detener').toggle(epCanal === 'D');
		epSeguirAvance();
		epCargarHistorial();
		//La campana recien creada tiene que aparecer en el desplegable para
		//poder mandarle la segunda tanda manana sin volver a escribir el nombre.
		epCargarCampanas(d.idcampana);
	}, 'json').fail(function () {
		epMensaje('ep-aviso-mal', programando
			? 'No se pudo programar el env&iacute;o.' : 'No se pudo lanzar la campa&ntilde;a.');
		$('#ep-enviar').prop('disabled', false);
		epPintarAlcance();
	});
}

// ===========================================================================
// Programar para una fecha y hora futura
// ===========================================================================

function epProgramando() {
	return ($('#ep-programar').is(':checked'));
}

/* La hora escogida, como la entiende una persona: 12/10 8:30. */
function epCuandoTexto() {
	var v = $('#ep-cuando').val();
	if (!v) { return ('...'); }
	var m = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(v);
	return (m ? (m[3] + '/' + m[2] + '/' + m[1] + ' ' + m[4] + ':' + m[5]) : v);
}

/* Por defecto, mañana a las 8:00: es lo que casi siempre se quiere. */
function epSugerida() {
	var d = new Date();
	d.setDate(d.getDate() + 1);
	d.setHours(8, 0, 0, 0);
	function dos(n) { return ((n < 10 ? '0' : '') + n); }
	return (d.getFullYear() + '-' + dos(d.getMonth() + 1) + '-' + dos(d.getDate()) +
		'T' + dos(d.getHours()) + ':' + dos(d.getMinutes()));
}

function epNombreEstadoProgramada(estado) {
	if (estado === 'PROGRAMADA') { return ('Esperando su hora'); }
	if (estado === 'EJECUTANDO') { return ('Saliéndo'); }
	if (estado === 'ENVIADA') { return ('Enviada'); }
	if (estado === 'FALLIDA') { return ('No salió'); }
	if (estado === 'VENCIDA') { return ('Vencida: no se mandó'); }
	if (estado === 'CANCELADA') { return ('Cancelada'); }
	return (estado);
}

function epCargarProgramadas() {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'programadas' }, function (d) {
		var lista = d.programadas || [];
		var cuerpo = $('#ep-tabla-prog tbody');
		cuerpo.empty();
		if (lista.length === 0) {
			cuerpo.html('<tr><td colspan="10" class="ep-nota">No hay env&iacute;os programados.</td></tr>');
			return;
		}
		for (var i = 0; i < lista.length; i++) {
			var p = lista[i];
			var fila = $('<tr>');
			fila.append($('<td>').text(p.idprogramacion));
			fila.append($('<td>').html('<b>' + epEscapar(p.nombre) + '</b>'));
			fila.append($('<td>').html('<span class="badge" style="background:' + epColorCanal(p.canal) + ';">' + epNombreCanal(p.canal) + '</span>'));
			fila.append($('<td>').html('<span class="label label-info" style="font-size:11px;background:#102F6F;">' + epEscapar(p.segmentos || 'General') + '</span>'));
			fila.append($('<td>').text(String(p.ejecutar_en || '')));
			fila.append($('<td>').html('<span class="label ' + (p.estado === 'PROGRAMADA' ? 'label-success' : 'label-default') + '">' + epNombreEstadoProgramada(p.estado) + '</span>'));
			fila.append($('<td class="ep-num">').text(epMiles(p.esperados)));
			fila.append($('<td>').text(p.usuario));
			//Si ya salio, lleva a su tanda en el historial; si fallo o vencio, dice por que.
			var detalle = p.resultado || '';
			if (p.idenvio > 0) { detalle = 'Envío ' + p.idenvio + (detalle ? ': ' + detalle : ''); }
			fila.append($('<td>').text(detalle));
			var accion = $('<td>');
			if (p.estado === 'PROGRAMADA') {
				var boton = $('<button type="button" class="btn btn-default btn-xs">Cancelar</button>');
				boton.data('id', p.idprogramacion);
				boton.click(function () { epCancelarProgramada($(this).data('id')); });
				accion.append(boton);
			}
			fila.append(accion);
			cuerpo.append(fila);
		}
	});
}

function epCancelarProgramada(id) {
	if (!confirm('Cancelar el envío programado ' + id + '? No se mandará nada.')) { return; }
	$.post(server + 'EnvioPublicidad', { accion: 'cancelarprogramada', idprogramacion: id }, function (d) {
		alert(d.error ? d.error : d.mensaje);
		epCargarProgramadas();
		epCargarCronogramaQuincenal();
	}, 'json').fail(function () {
		alert('No se pudo cancelar. Intente de nuevo.');
	});
}

// ===========================================================================
// Planificador y Cronograma Quincenal de Publicidad (15 Días)
// ===========================================================================

var epNombresDias = ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'];
var epNombresDiasCortos = ['Dom', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb'];
var epNombresMeses = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic'];
var epNombresMesesLargos = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'];

function epFormatoFechaIso(d) {
	function dos(n) { return (n < 10 ? '0' : '') + n; }
	return d.getFullYear() + '-' + dos(d.getMonth() + 1) + '-' + dos(d.getDate());
}

function epColorCanal(canal) {
	if (canal === 'W') { return '#16A34A'; } // Verde WhatsApp
	if (canal === 'D') { return '#64748B'; } // Gris Directo
	return '#102F6F'; // Azul Brevo
}

function epCargarCronogramaQuincenal() {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'cronograma_quincenal' }, function (d) {
		epDatosCronograma = d || { programadas: [], eventos: [], hoy: '' };
		epRenderizarSelectorQuincena();
		epRenderizarCronogramaCompleto();
	});
}

function epRenderizarSelectorQuincena() {
	var contenedor = $('#ep-selector-quincena');
	if (contenedor.length === 0) { return; }
	contenedor.empty();

	var hoyStr = epDatosCronograma.hoy || epFormatoFechaIso(new Date());
	var partesHoy = hoyStr.split('-');
	var hoy = new Date(parseInt(partesHoy[0], 10), parseInt(partesHoy[1], 10) - 1, parseInt(partesHoy[2], 10));

	for (var i = 0; i < 15; i++) {
		var d = new Date(hoy.getTime() + (i * 24 * 60 * 60 * 1000));
		var fechaIso = epFormatoFechaIso(d);
		var diaSem = d.getDay();
		var diaNum = d.getDate();
		var mesCorto = epNombresMeses[d.getMonth()];
		var esHoy = (fechaIso === hoyStr);
		var esActivo = (fechaIso === epDiaSeleccionado);

		// Eventos de este día
		var eventosDia = [];
		if (epDatosCronograma.eventos) {
			for (var j = 0; j < epDatosCronograma.eventos.length; j++) {
				var ev = epDatosCronograma.eventos[j];
				if (ev.fecha === fechaIso) { eventosDia.push(ev); }
			}
		}

		// Envíos de este día
		var enviosDia = [];
		if (epDatosCronograma.programadas) {
			for (var k = 0; k < epDatosCronograma.programadas.length; k++) {
				var prog = epDatosCronograma.programadas[k];
				if (prog.ejecutar_en && prog.ejecutar_en.indexOf(fechaIso) === 0) {
					enviosDia.push(prog);
				}
			}
		}

		var card = $('<div>').addClass('q-card-dia-sel')
			.attr('data-fecha', fechaIso)
			.toggleClass('hoy', esHoy)
			.toggleClass('activo', esActivo);

		card.append($('<div>').addClass('q-nom-dia').text(esHoy ? 'Hoy (' + epNombresDiasCortos[diaSem] + ')' : epNombresDiasCortos[diaSem]));
		card.append($('<div>').addClass('q-num-dia').text(diaNum + ' ' + mesCorto));

		if (eventosDia.length > 0) {
			for (var eIdx = 0; eIdx < Math.min(2, eventosDia.length); eIdx++) {
				var evItem = eventosDia[eIdx];
				var ic = (evItem.categoria === 'FUTBOL' ? '⚽' : (evItem.categoria === 'FESTIVO' ? '🕯️' : '⭐'));
				card.append($('<div>').addClass('q-badge-evento').attr('title', evItem.titulo).text(ic + ' ' + evItem.titulo));
			}
		}

		if (enviosDia.length > 0) {
			for (var envIdx = 0; envIdx < Math.min(2, enviosDia.length); envIdx++) {
				var pItem = enviosDia[envIdx];
				var icCanal = (pItem.canal === 'W' ? '📱' : '✉️');
				card.append($('<div>').addClass('q-badge-envio')
					.attr('title', pItem.nombre + ' [' + (pItem.segmentos || 'General') + '] (' + epMiles(pItem.esperados) + ')')
					.text(icCanal + ' ' + pItem.nombre));
			}
			if (enviosDia.length > 2) {
				card.append($('<div style="font-size:9px;color:#102F6F;font-weight:bold;">').text('+' + (enviosDia.length - 2) + ' envíos'));
			}
		} else if (eventosDia.length === 0) {
			card.append($('<div style="color:#16A34A;font-size:9.5px;margin-top:4px;">').text('🟢 Libre'));
		}

		contenedor.append(card);
	}
}

function epSeleccionarDia(fechaIso) {
	epDiaSeleccionado = fechaIso;
	$('#ep-selector-quincena .q-card-dia-sel').removeClass('activo');
	$('#ep-selector-quincena .q-card-dia-sel[data-fecha="' + fechaIso + '"]').addClass('activo');

	var horaActual = '11:30';
	var valActual = $('#ep-cuando').val();
	if (valActual && valActual.indexOf('T') > 0) {
		horaActual = valActual.split('T')[1].substring(0, 5);
	}
	$('#ep-cuando').val(fechaIso + 'T' + horaActual);
	epPintarAlcance();

	// Mostrar info del día seleccionado
	var infoBox = $('#ep-dia-seleccionado-info');
	var partes = fechaIso.split('-');
	var d = new Date(parseInt(partes[0], 10), parseInt(partes[1], 10) - 1, parseInt(partes[2], 10));
	var diaSem = d.getDay();
	var diaNum = d.getDate();
	var mesLargo = epNombresMesesLargos[d.getMonth()];

	var html = '<div style="font-weight:bold;color:#102F6F;margin-bottom:4px;">' +
		'<i class="fas fa-calendar-check text-warning mr-1"></i> Día Seleccionado: ' +
		epNombresDias[diaSem] + ' ' + diaNum + ' de ' + mesLargo + ' ' + partes[0] + '</div>';

	// Eventos
	var eventosDia = [];
	if (epDatosCronograma.eventos) {
		for (var i = 0; i < epDatosCronograma.eventos.length; i++) {
			if (epDatosCronograma.eventos[i].fecha === fechaIso) {
				eventosDia.push(epDatosCronograma.eventos[i]);
			}
		}
	}
	if (eventosDia.length > 0) {
		html += '<div style="margin-bottom:4px;padding:3px 6px;background:#FFFBEB;border-left:3px solid #D97706;border-radius:3px;">';
		html += '<b>Eventos del día:</b> ';
		for (var j = 0; j < eventosDia.length; j++) {
			var ev = eventosDia[j];
			html += '<span style="color:#92400E;margin-right:8px;">★ ' + epEscapar(ev.titulo) +
				' (' + epEscapar(ev.categoria) + ' - Impacto ' + epEscapar(ev.impacto) + ')</span> ';
		}
		html += '</div>';
	}

	// Envíos ya agendados
	var enviosDia = [];
	if (epDatosCronograma.programadas) {
		for (var k = 0; k < epDatosCronograma.programadas.length; k++) {
			var p = epDatosCronograma.programadas[k];
			if (p.ejecutar_en && p.ejecutar_en.indexOf(fechaIso) === 0) {
				enviosDia.push(p);
			}
		}
	}
	if (enviosDia.length > 0) {
		html += '<div style="margin-top:4px;"><b>Envíos ya programados (' + enviosDia.length + '):</b><ul style="margin:2px 0 0 16px;padding:0;">';
		for (var m = 0; m < enviosDia.length; m++) {
			var prog = enviosDia[m];
			var hora = (prog.ejecutar_en && prog.ejecutar_en.indexOf(' ') > 0) ? prog.ejecutar_en.split(' ')[1] : '';
			html += '<li><b>' + epEscapar(prog.nombre) + '</b> [' + epNombreCanal(prog.canal) + '] - Segmento: <u>' +
				epEscapar(prog.segmentos || 'General') + '</u> (' + epMiles(prog.esperados) + ' personas) a las ' + hora + '</li>';
		}
		html += '</ul></div>';
	} else {
		html += '<div style="color:#16A34A;margin-top:2px;"><i class="fas fa-check-circle"></i> No hay envíos programados aún para este día. ¡Espacio óptimo!</div>';
	}

	infoBox.html(html).slideDown(200);
}

function epFijarHora(hora) {
	var val = $('#ep-cuando').val();
	var fecha = val && val.indexOf('T') > 0 ? val.split('T')[0] : epFormatoFechaIso(new Date());
	$('#ep-cuando').val(fecha + 'T' + hora);
	epPintarAlcance();
}

function epRenderizarCronogramaCompleto() {
	var hoyStr = epDatosCronograma.hoy || epFormatoFechaIso(new Date());
	var partesHoy = hoyStr.split('-');
	var hoy = new Date(parseInt(partesHoy[0], 10), parseInt(partesHoy[1], 10) - 1, parseInt(partesHoy[2], 10));

	var totalProg = 0;
	var totalPersonas = 0;
	var totalBrevo = 0;
	var totalWhatsapp = 0;
	var totalDirecto = 0;

	var programadas = epDatosCronograma.programadas || [];
	var eventos = epDatosCronograma.eventos || [];

	for (var i = 0; i < programadas.length; i++) {
		var p = programadas[i];
		totalProg++;
		totalPersonas += (p.esperados || 0);
		if (p.canal === 'C') { totalBrevo++; }
		else if (p.canal === 'W') { totalWhatsapp++; }
		else if (p.canal === 'D') { totalDirecto++; }
	}

	$('#kpi-q-total').text(epMiles(totalProg));
	$('#kpi-q-personas').text(epMiles(totalPersonas));
	$('#kpi-q-canales').text(totalBrevo + ' C / ' + totalWhatsapp + ' W');
	$('#kpi-q-eventos').text(eventos.length);

	// 1. Cuadrícula Quincenal (2 semanas de Lunes a Domingo)
	var lunesSemana1 = new Date(hoy);
	var diaSem = lunesSemana1.getDay();
	var diff = lunesSemana1.getDate() - diaSem + (diaSem === 0 ? -6 : 1);
	lunesSemana1.setDate(diff);
	lunesSemana1.setHours(0, 0, 0, 0);

	var rejilla = $('#rejilla-quincena');
	rejilla.empty();

	for (var s = 0; s < 2; s++) {
		var lunesSem = new Date(lunesSemana1.getTime() + (s * 7 * 24 * 60 * 60 * 1000));
		var domingoSem = new Date(lunesSem.getTime() + (6 * 24 * 60 * 60 * 1000));
		var titSemana = (s === 0 ? 'Esta Semana' : 'Próxima Semana') +
			' (Del ' + lunesSem.getDate() + ' ' + epNombresMeses[lunesSem.getMonth()] +
			' al ' + domingoSem.getDate() + ' ' + epNombresMeses[domingoSem.getMonth()] + ')';

		var panelSem = $('<div>').addClass('ep-panel').css({ 'margin-bottom': '12px', 'background': '#FAFAFA', 'border': '1px solid #E2E8F0', 'padding': '12px' });
		panelSem.append($('<div style="font-weight:bold;color:#102F6F;font-size:13px;margin-bottom:10px;">')
			.html('<i class="fas fa-calendar-week mr-1"></i> ' + titSemana));

		var filaSem = $('<div>').addClass('q-semana-fila');

		for (var dIdx = 0; dIdx < 7; dIdx++) {
			var diaActual = new Date(lunesSem.getTime() + (dIdx * 24 * 60 * 60 * 1000));
			var fechaIsoDia = epFormatoFechaIso(diaActual);
			var esHoyDia = (fechaIsoDia === hoyStr);
			var numDia = diaActual.getDate();
			var mesCortoDia = epNombresMeses[diaActual.getMonth()];
			var nomDia = epNombresDiasCortos[diaActual.getDay()];

			var colDia = $('<div>').addClass('q-col-dia').toggleClass('hoy', esHoyDia);
			var headerDia = $('<div>').addClass('q-dia-header');
			headerDia.append($('<span style="font-weight:bold;font-size:11px;color:#102F6F;text-transform:uppercase;">')
				.text(nomDia + ' ' + numDia + ' ' + mesCortoDia));
			if (esHoyDia) {
				headerDia.append($('<span class="label label-warning" style="font-size:9.5px;padding:2px 5px;">').text('HOY'));
			}
			colDia.append(headerDia);

			var cuerpoDia = $('<div>').addClass('q-dia-cuerpo');

			// Eventos especiales de este día
			for (var evI = 0; evI < eventos.length; evI++) {
				var evItem = eventos[evI];
				if (evItem.fecha === fechaIsoDia) {
					var ic = (evItem.categoria === 'FUTBOL' ? '⚽' : (evItem.categoria === 'FESTIVO' ? '🕯️' : '⭐'));
					var cardEv = $('<div>').addClass('q-card-evento')
						.html('<b>' + ic + ' ' + epEscapar(evItem.titulo) + '</b><div style="font-size:10.5px;color:#92400E;margin-top:2px;">' +
							(evItem.hora && evItem.hora !== '00:00' ? '<i class="far fa-clock"></i> ' + evItem.hora + ' &bull; ' : '') +
							'Impacto <b>' + epEscapar(evItem.impacto) + '</b></div>');
					cuerpoDia.append(cardEv);
				}
			}

			// Envíos de publicidad de este día
			var contEnvios = 0;
			for (var progI = 0; progI < programadas.length; progI++) {
				var progItem = programadas[progI];
				if (progItem.ejecutar_en && progItem.ejecutar_en.indexOf(fechaIsoDia) === 0) {
					contEnvios++;
					var horaP = (progItem.ejecutar_en.indexOf(' ') > 0) ? progItem.ejecutar_en.split(' ')[1] : '';
					var cardEnv = $('<div>').addClass('q-card-envio canal-' + progItem.canal);
					var encabezadoP = '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:3px;">' +
						'<span style="font-weight:bold;color:#102F6F;font-size:11px;"><i class="far fa-clock"></i> ' + horaP + '</span>' +
						'<span class="badge" style="background:' + epColorCanal(progItem.canal) + ';font-size:9.5px;">' +
						epNombreCanal(progItem.canal) + '</span></div>';

					var tituloP = '<div style="font-weight:bold;font-size:12px;color:#1E293B;margin-bottom:3px;">' +
						epEscapar(progItem.nombre) + '</div>';

					var segmentoP = '<div style="margin-bottom:3px;"><span class="label label-info" style="font-size:10px;background:#3B82F6;">' +
						'🏷️ ' + epEscapar(progItem.segmentos || 'General') + '</span></div>';

					var publicoP = '<div style="font-size:11px;color:#64748B;"><i class="fas fa-users"></i> ' +
						epMiles(progItem.esperados) + ' personas</div>';

					var botonCancelar = '';
					if (progItem.estado === 'PROGRAMADA') {
						botonCancelar = '<div style="margin-top:5px;text-align:right;">' +
							'<button type="button" class="btn btn-default btn-xs btn-cancelar-q" data-id="' + progItem.idprogramacion + '" style="font-size:10px;padding:1px 5px;color:#C21C1F;">' +
							'<i class="fas fa-times"></i> Cancelar</button></div>';
					} else {
						botonCancelar = '<div style="margin-top:4px;font-size:10px;color:#64748B;">Estado: <b>' +
							epNombreEstadoProgramada(progItem.estado) + '</b></div>';
					}

					cardEnv.html(encabezadoP + tituloP + segmentoP + publicoP + botonCancelar);
					cuerpoDia.append(cardEnv);
				}
			}

			if (contEnvios === 0) {
				var vacio = $('<div style="text-align:center;padding:12px 4px;color:#94A3B8;font-size:11px;border:1px dashed #CBD5E1;border-radius:6px;margin-top:auto;">')
					.html('<div>Libre</div><button type="button" class="btn btn-default btn-xs btn-programar-en-dia" data-fecha="' + fechaIsoDia + '" style="margin-top:6px;font-size:10.5px;">+ Programar</button>');
				cuerpoDia.append(vacio);
			}

			colDia.append(cuerpoDia);
			filaSem.append(colDia);
		}

		panelSem.append(filaSem);
		rejilla.append(panelSem);
	}

	// 2. Vista Lista Detallada
	var cuerpoTabla = $('#tabla-cronograma-detallado tbody');
	cuerpoTabla.empty();

	if (programadas.length === 0) {
		cuerpoTabla.html('<tr><td colspan="9" class="text-center text-muted" style="padding:20px;">No hay envíos programados en la quincena.</td></tr>');
	} else {
		for (var k = 0; k < programadas.length; k++) {
			var pItem = programadas[k];
			var fila = $('<tr>');
			fila.append($('<td>').html('<b>' + epEscapar(pItem.ejecutar_en) + '</b>'));
			fila.append($('<td>').html('<b>' + epEscapar(pItem.nombre) + '</b>'));
			fila.append($('<td>').html('<span class="badge" style="background:' + epColorCanal(pItem.canal) + ';">' + epNombreCanal(pItem.canal) + '</span>'));
			fila.append($('<td>').html('<span class="label label-info" style="font-size:11px;background:#102F6F;">' + epEscapar(pItem.segmentos || 'General') + '</span>'));
			fila.append($('<td class="ep-num">').text(epMiles(pItem.esperados)));

			// Coincidencia con evento
			var fechaP = pItem.ejecutar_en ? pItem.ejecutar_en.split(' ')[0] : '';
			var evCoincidente = '';
			for (var evIdx = 0; evIdx < eventos.length; evIdx++) {
				if (eventos[evIdx].fecha === fechaP) {
					evCoincidente += (evCoincidente ? ', ' : '') + eventos[evIdx].titulo;
				}
			}
			if (evCoincidente) {
				fila.append($('<td>').html('<span class="label label-warning" style="color:#92400E;background:#FEF3C7;border:1px solid #FCD34D;">⭐ ' + epEscapar(evCoincidente) + '</span>'));
			} else {
				fila.append($('<td>').html('<span class="text-muted">-</span>'));
			}

			fila.append($('<td>').text(pItem.usuario || ''));
			fila.append($('<td>').html('<span class="label ' + (pItem.estado === 'PROGRAMADA' ? 'label-success' : 'label-default') + '">' + epNombreEstadoProgramada(pItem.estado) + '</span>'));

			var celdaAccion = $('<td style="text-align:center;">');
			if (pItem.estado === 'PROGRAMADA') {
				var btnCanc = $('<button type="button" class="btn btn-default btn-xs btn-cancelar-q" data-id="' + pItem.idprogramacion + '">Cancelar</button>');
				celdaAccion.append(btnCanc);
			}
			fila.append(celdaAccion);

			cuerpoTabla.append(fila);
		}
	}

	// Manejo de cancelación desde cualquier botón del cronograma
	$('.btn-cancelar-q').off('click').on('click', function () {
		var idProg = $(this).data('id');
		if (idProg) { epCancelarProgramada(idProg); }
	});
}

function epSeguirAvance() {
	if (epReloj) { clearInterval(epReloj); }
	epReloj = setInterval(function () {
		$.getJSON(server + 'EnvioPublicidad', { accion: 'avance', idenvio: epEnvio },
			function (d) {
				if (d.error) { return; }
				var hechos = d.enviados + d.fallidos;
				var pct = d.publico > 0 ? Math.round(hechos * 100 / d.publico) : 0;
				$('#ep-barra-int').css('width', pct + '%');
				var texto = epMiles(d.enviados) + ' enviados de ' + epMiles(d.publico);
				if (d.fallidos > 0) { texto += ' &middot; ' + epMiles(d.fallidos) + ' fallidos'; }
				if (d.minutos_restantes) { texto += ' &middot; faltan unos ' + d.minutos_restantes + ' min'; }
				texto += ' &middot; ' + d.estado;
				$('#ep-avance-texto').html(texto);

				if (d.estado === 'TERMINADA' || d.estado === 'CANCELADA') {
					clearInterval(epReloj);
					epReloj = null;
					$('#ep-detener').hide();
					$('#ep-enviar').prop('disabled', false);
					epPintarAlcance();
					epCargarHistorial();
				}
			});
	}, 5000);
}

function epDetener() {
	if (!confirm('Detener el envío? Lo que ya salió no se puede devolver.')) { return; }
	$.getJSON(server + 'EnvioPublicidad', { accion: 'detener' }, function () {
		epMensaje('ep-aviso-info', 'Env&iacute;o detenido.');
	});
}

// ===========================================================================
// Historial y resultado
// ===========================================================================

function epCargarHistorial() {
	$.getJSON(server + 'EnvioPublicidad', { accion: 'ultimas', cuantas: 25 }, function (d) {
		var lista = d.campanas || [];
		var cuerpo = $('#ep-tabla tbody');
		cuerpo.empty();
		if (lista.length === 0) {
			cuerpo.html('<tr><td colspan="10" class="ep-nota">Todav&iacute;a no hay env&iacute;os.</td></tr>');
			return;
		}
		for (var i = 0; i < lista.length; i++) {
			var c = lista[i];
			var fila = $('<tr>').css('cursor', 'pointer');
			fila.append($('<td>').text(c.idenvio));

			//El nombre de la campana lleva a la medicion de TODAS sus tandas;
			//el resto del renglon, solo a la de esta.
			var enlace = $('<a href="#">').text(c.nombre).data('idc', c.idcampana);
			enlace.click(function (e) {
				e.preventDefault();
				e.stopPropagation();
				epVerResultado(0, $(this).data('idc'));
			});
			fila.append($('<td>').append(enlace));

			fila.append($('<td class="ep-num">').text(c.consecutivo));
			fila.append($('<td>').text(epNombreCanal(c.canal)));
			fila.append($('<td>').text(c.estado));
			fila.append($('<td class="ep-num">').text(epMiles(c.publico)));
			fila.append($('<td class="ep-num">').text(epMiles(c.enviados)));
			fila.append($('<td class="ep-num">').text(epMiles(c.fallidos)));
			var ofertaFila = c.idoferta > 0 ? (epOfertaDe(c.idoferta) ? epOfertaDe(c.idoferta).nombre : ('#' + c.idoferta)) : '';
			fila.append($('<td>').text(ofertaFila));
			fila.append($('<td>').text(String(c.creada_en || '').substring(0, 16)));
			fila.data('id', c.idenvio);
			fila.click(function () { epVerResultado($(this).data('id'), 0); });
			cuerpo.append(fila);
		}
	});
}

/* Con idEnvio mide una tanda; con idCampana, la campana completa. */
function epVerResultado(idEnvio, idCampana) {
	$('#ep-resultado').html('<p class="ep-nota">Midiendo...</p>');
	var titulo = idEnvio
		? ('Env&iacute;o ' + idEnvio)
		: ('Campa&ntilde;a completa, todas sus tandas');
	$.getJSON(server + 'EnvioPublicidad',
		{ accion: 'resultado', idenvio: idEnvio || 0, idcampana: idCampana || 0, horas: 24 },
		function (d) {
			if (d.error) { $('#ep-resultado').html(''); return; }
			$('#ep-resultado').html(
				'<div class="ep-panel" style="margin-top:14px;">' +
				'<div class="ep-titulo">' + titulo + ', primeras ' + d.horas + ' horas</div>' +
				'<div class="row">' +
				'<div class="col-md-3"><div class="ep-cifra"><div class="valor">' +
					epMiles(d.enviados) + '</div><div class="rotulo">recibieron</div></div></div>' +
				'<div class="col-md-3"><div class="ep-cifra"><div class="valor">' +
					epMiles(d.compraron) + '</div><div class="rotulo">compraron despu&eacute;s</div></div></div>' +
				'<div class="col-md-3"><div class="ep-cifra"><div class="valor">' +
					d.porcentaje + '%</div><div class="rotulo">de los que recibieron</div></div></div>' +
				'<div class="col-md-3"><div class="ep-cifra"><div class="valor">' +
					epPesos(d.valor) + '</div><div class="rotulo">vendido</div></div></div>' +
				'</div>' +
				'<p class="ep-nota">' + epEscapar(d.advertencia) + '</p></div>' + epEmbudo(d.embudo, idEnvio));
		});
}

/* El embudo de una tanda con oferta. A diferencia de las cifras de arriba, esto SI es causal: el codigo es unico por persona. */
function epEmbudo(b, idEnvio) {
	if (!b) { return (''); }
	var sinUsar = b.codigos - b.usados - b.anulados;
	return (
		'<div class="ep-panel" style="margin-top:14px;">' +
		'<div class="ep-titulo">Embudo de la oferta (env\u00edo ' + idEnvio + ')</div>' +
		'<div class="row">' +
		'<div class="col-md-2"><div class="ep-cifra"><div class="valor">' + epMiles(b.enviados) + '</div><div class="rotulo">correos entregados</div></div></div>' +
		'<div class="col-md-2"><div class="ep-cifra"><div class="valor">' + epMiles(b.codigos) + '</div><div class="rotulo">c\u00f3digos emitidos</div></div></div>' +
		'<div class="col-md-2"><div class="ep-cifra"><div class="valor">' + epMiles(b.usados) + '</div><div class="rotulo">c\u00f3digos usados (' + b.porcentaje_uso + '%)</div></div></div>' +
		'<div class="col-md-3"><div class="ep-cifra"><div class="valor">' + epPesos(b.ventas) + '</div><div class="rotulo">vendido con c\u00f3digo</div></div></div>' +
		'<div class="col-md-3"><div class="ep-cifra"><div class="valor">' + epPesos(b.descontado) + '</div><div class="rotulo">descontado</div></div></div>' +
		'</div>' +
		'<p class="ep-nota">' + epMiles(Math.max(0, sinUsar)) + ' c\u00f3digos siguen sin usar y ' + epMiles(b.anulados) + ' est\u00e1n anulados.</p>' +
		(sinUsar > 0 ? '<button type="button" class="btn btn-default btn-xs" onclick="epAnularCodigos(' + idEnvio + ')">Anular los c\u00f3digos sin usar de este env\u00edo</button>' : '') +
		'</div>');
}

function epAnularCodigos(idEnvio) {
	if (!confirm('Se anulan TODOS los c\u00f3digos sin usar del env\u00edo ' + idEnvio + '. Los que ya se usaron no se tocan.\n\nEsto no se puede deshacer. Continuar?')) {
		return;
	}
	$.getJSON(server + 'EnvioPublicidad', { accion: 'anularcodigos', idenvio: idEnvio }, function (d) {
		alert(d.error ? d.error : d.mensaje);
		epVerResultado(idEnvio, 0);
	});
}
