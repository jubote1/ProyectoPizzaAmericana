/*
 * Aviso de sesion vencida para todas las pantallas del central (2026-12-08).
 *
 * Lo carga cada fragmento de menu (Menu.html, MenuAdm.html, MenuPQRS.html, MenuCRM.html, MenuDinamico.html
 * y los Legacy), asi que queda en toda pantalla que pinte el menu. Se carga una sola vez por pagina.
 *
 * Que hace: cuando un servicio del MISMO servidor responde 401 (sin sesion), en vez de dejar la pantalla
 * en blanco o con un error raro, muestra un aviso: "Su sesion vencio". El boton abre la pantalla de
 * ingreso en OTRA pestana, para no perder lo que estaba escrito; al entrar alla, la sesion nueva sirve
 * tambien en esta pestana y basta con repetir lo que estaba haciendo.
 *
 * Cubre fetch() y las llamadas de jQuery ($.ajax, $.get, $.post, $.getJSON).
 */
(function () {
	if (window.__avisoSesionVencidaCargado) {
		return;
	}
	window.__avisoSesionVencidaCargado = true;

	var avisoVisible = false;

	function mismoServidor(url) {
		try {
			return new URL(url, window.location.href).origin === window.location.origin;
		} catch (e) {
			return true;
		}
	}

	function mostrarAviso() {
		if (avisoVisible) {
			return;
		}
		avisoVisible = true;
		var fondo = document.createElement('div');
		fondo.id = 'aviso-sesion-vencida';
		fondo.setAttribute('role', 'alertdialog');
		fondo.setAttribute('aria-modal', 'true');
		fondo.style.cssText = 'position:fixed;inset:0;z-index:2147483000;background:rgba(0,0,0,.55);' +
			'display:flex;align-items:center;justify-content:center;font-family:Arial,sans-serif;';
		fondo.innerHTML =
			'<div style="background:#fff;max-width:420px;width:90%;border-radius:8px;padding:24px;' +
			'box-shadow:0 8px 30px rgba(0,0,0,.35);text-align:center;">' +
			'<div style="font-size:20px;font-weight:bold;color:#E42528;margin-bottom:10px;">Su sesión venció</div>' +
			'<div style="font-size:15px;color:#333;margin-bottom:18px;">Lo último que hizo no se guardó. ' +
			'Entre de nuevo en la otra pestaña (no cierre esta, para no perder lo que tiene escrito) ' +
			'y luego repita la acción aquí.</div>' +
			'<button type="button" id="aviso-sesion-entrar" style="background:#E42528;color:#fff;border:0;' +
			'border-radius:4px;padding:10px 18px;font-size:15px;font-weight:bold;cursor:pointer;margin:4px;">' +
			'Entrar de nuevo</button>' +
			'<button type="button" id="aviso-sesion-listo" style="background:#eee;color:#333;border:0;' +
			'border-radius:4px;padding:10px 18px;font-size:15px;cursor:pointer;margin:4px;">Ya entré</button>' +
			'</div>';
		document.body.appendChild(fondo);
		document.getElementById('aviso-sesion-entrar').onclick = function () {
			window.open('Index.html', '_blank');
		};
		document.getElementById('aviso-sesion-listo').onclick = function () {
			avisoVisible = false;
			if (fondo.parentNode) {
				fondo.parentNode.removeChild(fondo);
			}
		};
	}

	// fetch
	if (window.fetch) {
		var fetchOriginal = window.fetch;
		window.fetch = function (recurso, opciones) {
			return fetchOriginal.apply(this, arguments).then(function (respuesta) {
				try {
					var url = (typeof recurso === 'string') ? recurso : (recurso && recurso.url);
					if (respuesta && respuesta.status === 401 && mismoServidor(url || respuesta.url)) {
						mostrarAviso();
					}
				} catch (e) {
					// El aviso nunca debe romper la llamada original.
				}
				return respuesta;
			});
		};
	}

	// jQuery
	function engancharJQuery() {
		if (!window.jQuery || window.__avisoSesionJQuery) {
			return;
		}
		window.__avisoSesionJQuery = true;
		window.jQuery(document).ajaxError(function (evento, jqXHR, ajustes) {
			if (jqXHR && jqXHR.status === 401 && mismoServidor(ajustes && ajustes.url)) {
				mostrarAviso();
			}
		});
	}
	engancharJQuery();
	if (!window.__avisoSesionJQuery) {
		document.addEventListener('DOMContentLoaded', engancharJQuery);
	}
})();
