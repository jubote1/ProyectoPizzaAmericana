/*
 * Pantalla "Sesiones de las apps".
 *
 * Lista los tokens de la app de domiciliarios y deja revocar uno. El token en si NUNCA
 * llega al navegador: el servicio no lo manda, ni siquiera su huella.
 *
 * Escrito el 2026-12-09.
 */

//El servidor ya quedo calculado en la pagina (variable server).

function tkEscapar(texto) {
	if (texto === null || texto === undefined) {
		return '';
	}
	return String(texto)
		.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
		.replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function tkEtiquetaEstado(estado) {
	if (estado === 'VIVO') {
		return '<span class="etq etq-vivo">Activa</span>';
	}
	if (estado === 'REVOCADO') {
		return '<span class="etq etq-revocado">Revocada</span>';
	}
	return '<span class="etq etq-vencido">Vencida</span>';
}

function tkEtiquetaApp(aplicacion) {
	if (aplicacion === 'OPERACIONES') {
		return '<span class="etq etq-ope">Operaciones</span>';
	}
	return '<span class="etq etq-dom">Domiciliarios</span>';
}

function tkPersona(fila) {
	var nombre = fila.nombre && fila.nombre.length > 0 ? fila.nombre : '(sin nombre)';
	var detalle = '';
	if (fila.idempleado > 0) {
		detalle = ' <span style="color:#6C7482; font-size:11.5px;">#' + fila.idempleado + '</span>';
	} else {
		//Los temporales y los usuarios creados solo en la tienda no estan en el maestro
		//del central: la tienda es quien los valido.
		detalle = ' <span style="color:#6C7482; font-size:11.5px;">usuario de tienda</span>';
	}
	return tkEscapar(nombre) + detalle;
}

function tkMensaje(texto, malo) {
	$('#tkEstado').removeClass('ok mal').addClass('tk-msj').addClass(malo ? 'mal' : 'ok').text(texto);
}

function tkPintar(datos) {
	var resumen = datos.resumen || {};
	$('#tkVivos').text(resumen.vivos !== undefined ? resumen.vivos : 0);
	$('#tkDom').text(resumen.domiciliarios !== undefined ? resumen.domiciliarios : 0);
	$('#tkOpe').text(resumen.operaciones !== undefined ? resumen.operaciones : 0);

	var filas = datos.tokens || [];
	if (filas.length === 0) {
		$('#tkCuerpo').html('<tr><td colspan="11" class="tk-vacio">No hay sesiones todavía. '
			+ 'Aparecerán aquí cuando la app nueva empiece a entrar por AppLogin.</td></tr>');
		return;
	}

	var html = '';
	for (var i = 0; i < filas.length; i++) {
		var f = filas[i];
		html += '<tr>'
			+ '<td class="nowrap">' + tkEtiquetaEstado(f.estado) + '</td>'
			+ '<td class="nowrap">' + tkEtiquetaApp(f.aplicacion) + '</td>'
			+ '<td>' + tkPersona(f) + '</td>'
			+ '<td class="nowrap">' + tkEscapar(f.tienda) + '</td>'
			+ '<td class="nowrap">' + tkEscapar(f.emitido) + '</td>'
			+ '<td class="nowrap">' + tkEscapar(f.vence) + '</td>'
			+ '<td class="nowrap">' + (f.ultimo_uso ? tkEscapar(f.ultimo_uso) : '—') + '</td>'
			+ '<td class="num">' + (f.usos || 0) + '</td>'
			+ '<td class="nowrap">' + (f.version ? tkEscapar(f.version) : '—') + '</td>'
			+ '<td class="nowrap" style="color:#6C7482;">' + tkEscapar(f.ip) + '</td>'
			+ '<td class="cen nowrap">';
		if (f.estado === 'VIVO') {
			html += '<button class="btn btn-danger btn-xs tk-btn-rev" data-id="' + f.idtoken
				+ '" data-nombre="' + tkEscapar(f.nombre) + '">Revocar</button>';
		} else if (f.estado === 'REVOCADO' && f.revocado_por) {
			html += '<span style="color:#6C7482; font-size:11.5px;">por ' + tkEscapar(f.revocado_por) + '</span>';
		}
		html += '</td></tr>';
	}
	$('#tkCuerpo').html(html);
}

function tkCargar() {
	tkMensaje('Consultando…', false);
	$.ajax({
		url: server + 'ConsultarTokensApp',
		type: 'post',
		dataType: 'json',
		data: { historico: $('#tkHistorico').is(':checked') ? 'S' : 'N' },
		success: function (datos) {
			if (!datos || datos.resultado !== 'ok') {
				$('#tkCuerpo').html('<tr><td colspan="11" class="tk-vacio">'
					+ tkEscapar(datos && datos.mensaje ? datos.mensaje : 'No se pudo consultar.')
					+ '</td></tr>');
				tkMensaje('', false);
				return;
			}
			tkPintar(datos);
			tkMensaje('Actualizado ' + new Date().toLocaleTimeString(), false);
		},
		error: function (xhr) {
			if (xhr && xhr.status === 401) {
				//La sesion se vencio: el aviso comun de todas las pantallas.
				location.href = server + 'Index.html';
				return;
			}
			$('#tkCuerpo').html('<tr><td colspan="11" class="tk-vacio">No se pudo consultar. '
				+ 'Intente de nuevo.</td></tr>');
			tkMensaje('Falló la consulta', true);
		}
	});
}

function tkRevocar(idToken, nombre) {
	$.ajax({
		url: server + 'RevocarTokenApp',
		type: 'post',
		dataType: 'json',
		data: { idtoken: idToken },
		success: function (datos) {
			if (datos && datos.resultado === 'ok') {
				tkMensaje(datos.mensaje, false);
				tkCargar();
			} else {
				tkMensaje(datos && datos.mensaje ? datos.mensaje : 'No se pudo revocar.', true);
			}
		},
		error: function () {
			tkMensaje('No se pudo revocar. Intente de nuevo.', true);
		}
	});
}

$(document).ready(function () {
	$('#tkRefrescar').on('click', tkCargar);
	$('#tkHistorico').on('change', tkCargar);

	//El boton se dibuja con la tabla, asi que el evento va en el cuerpo.
	$('#tkCuerpo').on('click', '.tk-btn-rev', function () {
		var idToken = $(this).data('id');
		var nombre = $(this).data('nombre') || 'esta persona';
		if (window.confirm('¿Revocar la sesión de ' + nombre + '?\n\n'
				+ 'Deja de responderle en menos de un minuto. Puede volver a entrar '
				+ 'con su clave, salvo que también se la hayan quitado.')) {
			tkRevocar(idToken, nombre);
		}
	});

	tkCargar();
});
