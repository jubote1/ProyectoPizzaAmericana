/*
 * Autogestión de pedidos: qué pasó con un pedido de HOY, sin llamar al contact center.
 *
 * Todo lo que viene del servidor se pinta con texto (nunca como HTML): trae nombres,
 * direcciones y notas que escribió un cliente.
 */
$(document).ready(function () {
	var url = server + 'AutogestionPedidos';
	var pesos = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 });
	var actual = null;          // {idtienda, numero, datos}
	var turno = 0;              // descarta respuestas de una consulta anterior
	var urlAudio = null;

	var ICONOS = { rojo: 'fa-ban', verde: 'fa-check-circle', azul: 'fa-motorcycle',
		amarillo: 'fa-fire', gris: 'fa-question-circle' };

	function el(etiqueta, clase, texto) {
		var e = $(document.createElement(etiqueta));
		if (clase) { e.addClass(clase); }
		if (texto !== undefined && texto !== null) { e.text(texto); }
		return e;
	}

	function icono(nombre) { return el('i', 'fas ' + nombre); }

	function plata(valor) { return '$' + pesos.format(Math.round(valor || 0)); }

	function ocultar(selector, si) { $(selector).prop('hidden', !!si); }

	function mensaje(texto, tipo) {
		var m = $('#ag-mensaje').empty().attr('class', 'ag-mensaje ag-mensaje-' + (tipo || 'info'));
		if (tipo === 'cargando') { m.append(icono('fa-circle-notch fa-spin')); }
		m.append(el('span', null, ' ' + texto));
		ocultar('#ag-mensaje', false);
	}

	function errorDe(xhr) {
		if (xhr.status === 401) { return 'Su sesión se venció. Vuelva a ingresar.'; }
		if (xhr.responseJSON && xhr.responseJSON.error) { return xhr.responseJSON.error; }
		try { return JSON.parse(xhr.responseText).error; } catch (e) { }
		return 'No se pudo hacer la consulta. Revise la conexión e intente de nuevo.';
	}

	function pedir(parametros) {
		return $.ajax({ url: url, data: parametros, dataType: 'json', cache: false, timeout: 60000 });
	}

	// ------------------------------------------------------------------ ayuda

	function panelAyuda(abrir) {
		ocultar('#ag-panel', !abrir);
		ocultar('#ag-panel-fondo', !abrir);
		(abrir ? $('#ag-ayuda-cerrar') : $('#ag-ayuda-abrir')).focus();
	}

	$('#ag-ayuda-abrir').on('click', function () { panelAyuda(true); });
	$('#ag-ayuda-cerrar, #ag-panel-fondo').on('click', function () { panelAyuda(false); });
	$(document).on('keydown', function (e) {
		if (e.which === 27 && !$('#ag-panel').prop('hidden')) { panelAyuda(false); }
	});

	// ------------------------------------------------------------------ arranque

	pedir({ accion: 'contexto' }).done(function (c) {
		$('#ag-fecha').text(c.fecha);
		var lista = $('#ag-tienda').empty();
		if (c.tiendas.length !== 1) {
			lista.append(el('option', null, 'Seleccione la tienda').val(''));
		}
		$.each(c.tiendas, function (i, t) { lista.append(el('option', null, t.nombre).val(t.idtienda)); });
		if (c.tiendaSugerida > 0) { lista.val(String(c.tiendaSugerida)); }
		if (c.tiendas.length === 0) {
			mensaje('No se pudo cargar la lista de tiendas. Recargue la página.', 'error');
			$('#ag-consultar').prop('disabled', true);
		} else {
			$('#ag-numero').focus();
		}
	}).fail(function (xhr) {
		mensaje(errorDe(xhr), 'error');
		$('#ag-consultar').prop('disabled', true);
	});

	$('#ag-numero').on('input', function () {
		this.value = this.value.replace(/[^0-9]/g, '');
	});

	$('#ag-buscar').on('submit', function (e) {
		e.preventDefault();
		var idtienda = $('#ag-tienda').val();
		var numero = $('#ag-numero').val();
		if (!idtienda) { mensaje('Seleccione la tienda.', 'error'); return; }
		if (!numero) { mensaje('Escriba el número del pedido.', 'error'); return; }
		consultar(idtienda, numero);
	});

	$('#ag-actualizar').on('click', function () {
		if (actual) { consultar(actual.idtienda, actual.numero); }
	});

	function consultar(idtienda, numero) {
		var miTurno = ++turno;
		soltarAudio();
		ocultar('#ag-resultado', true);
		mensaje('Consultando el pedido ' + numero + ' en el sistema y en la tienda…', 'cargando');
		$('#ag-consultar').prop('disabled', true);
		pedir({ accion: 'pedido', idtienda: idtienda, numero: numero }).done(function (d) {
			if (miTurno !== turno) { return; }
			if (!d.encontrado) { mensaje(d.mensaje, 'error'); return; }
			actual = { idtienda: idtienda, numero: numero, datos: d };
			ocultar('#ag-mensaje', true);
			pintar(d);
			ocultar('#ag-resultado', false);
			ocultar('#ag-guia', true);
			if (d.consultaPlataforma) { preguntarPlataforma(); }
		}).fail(function (xhr) {
			if (miTurno === turno) { mensaje(errorDe(xhr), 'error'); }
		}).always(function () {
			if (miTurno === turno) { $('#ag-consultar').prop('disabled', false); }
		});
	}

	// ------------------------------------------------------------------ pintar

	function veredicto(nivel, titulo, detalle) {
		$('#ag-veredicto').attr('class', 'ag-veredicto ag-' + nivel);
		$('#ag-veredicto-icono').attr('class', 'fas ' + (ICONOS[nivel] || ICONOS.gris));
		$('#ag-veredicto-titulo').text(titulo);
		$('#ag-veredicto-detalle').text(detalle);
	}

	function pintar(d) {
		veredicto(d.veredicto.nivel, d.veredicto.titulo, d.veredicto.detalle);
		$('#ag-veredicto-pedido').text('Pedido ' + d.numero + ' · ' + d.tienda);
		$('#ag-canal').attr('class', 'ag-canal ag-canal-' + d.canal.codigo).text(d.canal.nombre)
			.attr('title', d.canal.detalle);
		$('#ag-consultado').text('Consultado a las ' + d.consultadoA);

		var avisos = $('#ag-avisos').empty();
		$.each(d.avisos, function (i, a) {
			avisos.append(el('div', 'ag-aviso').append(icono('fa-exclamation-triangle')).append(el('span', null, a)));
		});

		var cobro = d.resumen.cobro;
		ocultar('#ag-cobro', !cobro.texto || d.veredicto.nivel === 'rojo');
		$('#ag-cobro').attr('class', 'ag-cobro ag-cobro-' + cobro.nivel).empty()
			.append(icono('fa-money-bill-wave')).append(el('span', null, cobro.texto));

		pintarResumen(d);
		pintarRecorrido(d);
		pintarCliente(d);
		pintarComparacion(d);
		pintarComanda(d);

		ocultar('#ag-plataforma', !d.consultaPlataforma);
		ocultar('#ag-llamadas', d.telefonos.length === 0);
		$('#ag-llamadas-telefono').text('Teléfono del pedido: ' + d.telefonos.join(' y ')
			+ (d.esTelefonico ? '. Este pedido lo tomó el Contact Center.' : ''));
		$('#ag-llamadas-lista').empty();
		$('#ag-llamadas-boton').prop('disabled', false);
	}

	function pintarResumen(d) {
		var r = d.resumen;
		var caja = $('#ag-resumen').empty();
		function dato(rotulo, valor, nota) {
			if (!valor) { return; }
			var c = el('div', 'ag-dato');
			c.append(el('span', null, rotulo)).append(el('strong', null, valor));
			if (nota) { c.append(el('small', null, nota)); }
			caja.append(c);
		}
		dato('Por dónde llegó', d.canal.nombre, d.canal.detalle);
		dato('Hora de ingreso', r.horaIngreso, r.programado ? 'Programado para ' + r.programado : null);
		dato('Tiempo prometido', r.minutosPrometidos > 0 ? r.minutosPrometidos + ' min' : '', horaMas(r));
		var distinto = r.totalTienda !== null && r.totalTienda !== undefined && d.registrado
			&& Math.abs(r.totalTienda - r.total) > 100;
		dato('Total', plata(r.total), distinto ? 'En la tienda figura ' + plata(r.totalTienda) : null);
		dato('Forma de pago', r.pago);
		dato('Tipo', r.tipo);
	}

	function horaMas(r) {
		var m = /^(\d\d):(\d\d)$/.exec(r.horaIngreso || '');
		if (!m || !(r.minutosPrometidos > 0) || r.programado) { return null; }
		var total = parseInt(m[1], 10) * 60 + parseInt(m[2], 10) + r.minutosPrometidos;
		var h = Math.floor(total / 60) % 24, min = total % 60;
		return 'Para las ' + (h < 10 ? '0' : '') + h + ':' + (min < 10 ? '0' : '') + min;
	}

	function pintarRecorrido(d) {
		var lista = $('#ag-recorrido').empty();
		if (d.recorrido.length === 0) {
			lista.append(el('li', 'ag-suave', 'No hay movimientos registrados.'));
			return;
		}
		$.each(d.recorrido, function (i, p) {
			var li = el('li', p.grave ? 'ag-grave' : null);
			li.append(el('time', null, p.hora));
			var cuerpo = el('div');
			cuerpo.append(el('span', 'ag-quien ag-quien-' + (p.quien === 'Tienda' ? 'tienda'
				: p.quien === 'Sistema' ? 'sistema' : 'canal'), p.quien));
			cuerpo.append(el('span', null, p.texto));
			lista.append(li.append(cuerpo));
		});
	}

	function pintarCliente(d) {
		var c = d.cliente;
		var lista = $('#ag-cliente').empty();
		function dato(rotulo, valor) {
			if (!valor) { return; }
			lista.append(el('dt', null, rotulo)).append(el('dd', null, valor));
		}
		dato('Nombre', c.nombre);
		dato('Teléfono', d.telefonos.join(' / '));
		dato('Dirección', c.direccion);
		dato('Barrio / zona', c.barrio);
		dato('Observación del cliente', c.observacion);
		dato('Nota de la tienda virtual', c.observacionVirtual);
		dato('Observación del pedido', c.observacionPedido);
		dato('Domiciliario', c.domiciliario);
		dato('Nota del domiciliario', c.obsDomiciliario);
		if (lista.children().length === 0) { lista.append(el('dd', 'ag-suave', 'Sin datos del cliente.')); }
	}

	function tablaProductos(titulo, productos, vacio) {
		var caja = el('div');
		caja.append(el('h3', null, titulo));
		if (!productos || productos.length === 0) {
			return caja.append(el('p', 'ag-suave', vacio));
		}
		var ul = el('ul', 'ag-productos');
		$.each(productos, function (i, p) {
			var li = el('li', (p.anulado ? 'ag-anulado' : '') + (p.adicional ? ' ag-adicional' : ''));
			var linea = el('div', 'ag-linea');
			linea.append(el('b', null, p.cantidad + ' ×'));
			linea.append(el('span', null, p.nombre + (p.anulado ? ' (anulado)' : '')));
			linea.append(el('em', null, p.valor ? plata(p.valor) : ''));
			li.append(linea);
			$.each(p.partes || [], function (j, parte) { li.append(el('div', 'ag-parte', parte)); });
			if (p.nota) { li.append(el('div', 'ag-nota', 'Nota: ' + p.nota)); }
			ul.append(li);
		});
		return caja.append(ul);
	}

	function pintarComparacion(d) {
		var o = d.original;
		var hayOriginal = o && o.disponible;
		$('#ag-comparacion-titulo').text(hayOriginal
			? 'Cómo llegó (' + o.fuente + ') y cómo quedó en el sistema'
			: 'Lo que quedó registrado');

		var contraste = $('#ag-contraste').empty();
		if (hayOriginal && d.contraste.length > 0) {
			var tabla = el('table', 'table ag-contraste');
			var cabeza = el('tr');
			$.each(['', 'Como llegó', 'En el sistema', ''], function (i, t) { cabeza.append(el('th', null, t)); });
			tabla.append(el('thead').append(cabeza));
			var cuerpo = el('tbody');
			$.each(d.contraste, function (i, f) {
				var tr = el('tr', f.coincide ? null : 'ag-difiere');
				tr.append(el('td', null, f.campo)).append(el('td', null, f.canal)).append(el('td', null, f.sistema));
				tr.append(el('td', null).append(icono(f.coincide ? 'fa-check' : 'fa-exclamation-circle'))
					.append(el('span', null, f.coincide ? ' Coincide' : ' Revisar')));
				cuerpo.append(tr);
			});
			contraste.append(tabla.append(cuerpo));
		}

		var izquierda = $('#ag-original').empty();
		if (hayOriginal) {
			if (o.productos.length > 0) {
				izquierda.append(tablaProductos('Como llegó de ' + o.fuente, o.productos, ''));
			} else {
				izquierda.append(el('h3', null, 'Como llegó de ' + o.fuente));
			}
			if (o.datos.length > 0) {
				var dl = el('dl', 'ag-datos');
				$.each(o.datos, function (i, x) {
					dl.append(el('dt', null, x.etiqueta)).append(el('dd', null, x.valor));
				});
				izquierda.append(dl);
			}
		} else if (o) {
			izquierda.append(el('h3', null, 'Como llegó de ' + o.fuente))
				.append(el('p', 'ag-suave', 'No encontramos el mensaje original de este pedido.'));
		}
		$('#ag-sistema').empty().append(tablaProductos('Como quedó en el sistema', d.productosSistema,
			d.registrado ? 'El pedido no tiene productos en el sistema.' : 'No pasó por el sistema central.'));
	}

	function pintarComanda(d) {
		ocultar('#ag-comanda', d.productosTienda.length === 0);
		$('#ag-comanda').prop('open', !d.registrado);
		$('#ag-comanda-cuerpo').empty().append(tablaProductos('', d.productosTienda, ''));
	}

	// ------------------------------------------------------------------ plataforma

	$('#ag-plataforma-boton').on('click', preguntarPlataforma);

	function preguntarPlataforma() {
		var miTurno = turno;
		var d = actual.datos;
		var nombre = d.canal.nombre;
		$('#ag-plataforma-titulo').text('Cómo va en ' + nombre + ' ahora');
		$('#ag-plataforma-cuerpo').empty().append(el('p', 'ag-suave')
			.append(icono('fa-circle-notch fa-spin')).append(el('span', null, ' Preguntando a ' + nombre + '…')));
		$('#ag-plataforma-boton').prop('disabled', true);
		pedir({ accion: 'plataforma', idtienda: actual.idtienda, numero: actual.numero }).done(function (p) {
			if (miTurno !== turno) { return; }
			var cuerpo = $('#ag-plataforma-cuerpo').empty();
			var estado = el('div', 'ag-estado-plataforma '
				+ (p.cancelado ? 'ag-t-rojo' : p.entregado ? 'ag-t-verde' : ''), p.descripcion);
			cuerpo.append(estado);
			cuerpo.append(el('p', 'ag-suave', 'Número de orden en ' + nombre + ': ' + (p.orden || d.ordenPlataforma)
				+ (p.consultadoA ? ' · consultado a las ' + p.consultadoA : '')));
			if (p.avisos && p.avisos.length > 0) {
				var ul = el('ul', 'ag-avisos-plataforma');
				$.each(p.avisos, function (i, a) {
					ul.append(el('li', a.grave ? 'ag-t-rojo' : null, a.hora + '  ' + a.texto));
				});
				cuerpo.append(ul);
			}
			if (p.cancelado) {
				veredicto('rojo', 'CANCELADO en ' + nombre, p.descripcion + '. ' + d.consejoCancelado);
				ocultar('#ag-cobro', true);
			} else if (p.consultaOk && d.veredicto.titulo === 'CANCELADO') {
				cuerpo.append(el('div', 'ag-aviso').append(icono('fa-exclamation-triangle')).append(el('span', null,
					'El sistema lo tiene CANCELADO, pero ' + nombre + ' no lo reporta así. Confírmelo antes de actuar.')));
			}
		}).fail(function (xhr) {
			if (miTurno !== turno) { return; }
			$('#ag-plataforma-cuerpo').empty().append(el('p', 'ag-t-rojo', errorDe(xhr)));
		}).always(function () {
			if (miTurno === turno) { $('#ag-plataforma-boton').prop('disabled', false); }
		});
	}

	// ------------------------------------------------------------------ llamadas

	function soltarAudio() {
		$('#ag-reproductor').empty();
		if (urlAudio) { window.URL.revokeObjectURL(urlAudio); urlAudio = null; }
	}

	function duracion(segundos) {
		var m = Math.floor(segundos / 60), s = segundos % 60;
		return m + ':' + (s < 10 ? '0' : '') + s;
	}

	$('#ag-llamadas-boton').on('click', function () {
		var miTurno = turno;
		var boton = $(this).prop('disabled', true);
		var caja = $('#ag-llamadas-lista').empty().append(el('p', 'ag-suave')
			.append(icono('fa-circle-notch fa-spin')).append(el('span', null, ' Buscando en la central…')));
		pedir({ accion: 'llamadas', idtienda: actual.idtienda, numero: actual.numero }).done(function (r) {
			if (miTurno !== turno) { return; }
			caja.empty();
			if (r.aviso) { caja.append(el('p', 'ag-suave', r.aviso)); }
			$.each(r.llamadas, function (i, l) {
				var fila = el('div', 'ag-llamada');
				fila.append(el('time', null, l.hora));
				fila.append(el('span', 'ag-llamada-sentido').append(icono(l.entrante ? 'fa-arrow-down' : 'fa-arrow-up'))
					.append(el('span', null, l.entrante ? ' El cliente llamó' : ' Se le llamó')));
				fila.append(el('span', null, l.telefono));
				fila.append(el('span', null, l.contestada ? 'Contestada · ' + duracion(l.segundos) : 'No contestada'));
				if (l.id) {
					fila.append(el('button', 'btn ag-boton-claro').attr('type', 'button')
						.append(icono('fa-play')).append(el('span', null, ' Escuchar'))
						.on('click', function () { escuchar(l, $(this)); }));
				} else {
					fila.append(el('span', 'ag-suave', 'Sin grabación'));
				}
				caja.append(fila);
			});
		}).fail(function (xhr) {
			if (miTurno === turno) { caja.empty().append(el('p', 'ag-t-rojo', errorDe(xhr))); }
		}).always(function () {
			if (miTurno === turno) { boton.prop('disabled', false); }
		});
	});

	// jQuery 1.11 no sabe recibir binarios: la grabación se baja con XMLHttpRequest.
	function escuchar(llamada, boton) {
		var miTurno = turno;
		boton.prop('disabled', true);
		soltarAudio();
		$('#ag-reproductor').append(el('p', 'ag-suave', 'Trayendo la grabación…'));
		var x = new XMLHttpRequest();
		x.open('GET', url + '?' + $.param({ accion: 'audio', idtienda: actual.idtienda, numero: actual.numero,
			telefono: llamada.telefono, id: llamada.id }));
		x.responseType = 'blob';
		x.timeout = 60000;
		function fallo() {
			boton.prop('disabled', false);
			$('#ag-reproductor').empty().append(el('p', 'ag-t-rojo', 'No se pudo traer la grabación.'));
		}
		x.onload = function () {
			if (miTurno !== turno) { return; }
			if (x.status !== 200) { fallo(); return; }
			boton.prop('disabled', false);
			soltarAudio();
			urlAudio = window.URL.createObjectURL(x.response);
			$('#ag-reproductor').append(el('p', 'ag-suave', 'Grabación de las ' + llamada.hora))
				.append(el('audio').attr({ controls: 'controls', autoplay: 'autoplay', src: urlAudio }));
		};
		x.onerror = fallo;
		x.ontimeout = fallo;
		x.send();
	}
});
