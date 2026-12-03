/**
 * Dashboard de Monitoreo Operativo Central - Pizza Americana
 * Visualización en tiempo real de conexión, pedidos prioritarios, estado de cocina y pagos virtuales.
 */

var DashboardMonitoreo = (function () {
    var loc = window.location;
    var pathName = loc.pathname.substring(0, loc.pathname.lastIndexOf('/') + 1);
    var server = loc.href.substring(0, loc.href.length - ((loc.pathname + loc.search + loc.hash).length - pathName.length));

    var timerRefresh = null;
    var intervaloSegundos = 15;
    var consultando = false;

    function init() {
        vincularEventos();
        cargarDatos(false);
        iniciarTemporizador();
    }

    function vincularEventos() {
        // Selector de intervalo
        $('#selIntervalo').on('change', function () {
            intervaloSegundos = parseInt($(this).val(), 10);
            iniciarTemporizador();
        });

        // Botón manual de actualizar (fuerza lectura fresca en servidor)
        $('#btnRefrescar').on('click', function () {
            cargarDatos(true);
            iniciarTemporizador();
        });

        // Botón pantalla completa
        $('#btnFullscreen').on('click', function () {
            togglePantallaCompleta();
        });

        // Escuchar cambio de pantalla completa para alternar icono/texto
        document.addEventListener('fullscreenchange', function () {
            if (document.fullscreenElement) {
                $('#btnFullscreen').html('<i class="fas fa-compress mr-1"></i> Salir Completa');
            } else {
                $('#btnFullscreen').html('<i class="fas fa-expand mr-1"></i> Pantalla Completa');
            }
        });
    }

    function togglePantallaCompleta() {
        if (!document.fullscreenElement) {
            document.documentElement.requestFullscreen().catch(function (err) {
                console.error("Error al intentar activar pantalla completa: ", err);
            });
        } else {
            if (document.exitFullscreen) {
                document.exitFullscreen();
            }
        }
    }

    function iniciarTemporizador() {
        if (timerRefresh) clearInterval(timerRefresh);

        if (intervaloSegundos <= 0) {
            return; // Pausado
        }

        timerRefresh = setInterval(function () {
            cargarDatos(false);
        }, intervaloSegundos * 1000);
    }

    function cargarDatos(forzar) {
        if (consultando) return;
        consultando = true;

        $('#icoSync').addClass('fa-spin');
        if (forzar) {
            $('#lblUltimaActualizacion').html('<i class="fas fa-spinner fa-spin mr-1"></i> Actualizando...');
        }

        var urlConsulta = server + 'DashboardMonitoreo' + (forzar ? '?force=1' : '');

        $.ajax({
            url: urlConsulta,
            type: 'GET',
            dataType: 'json',
            timeout: 12000,
            success: function (data) {
                try {
                    renderizarDashboard(data);
                    var ahora = new Date();
                    var horaFmt = ahora.toLocaleTimeString();
                    $('#lblUltimaActualizacion').html('<i class="fas fa-check-circle text-success mr-1"></i> ' + horaFmt);
                } catch (err) {
                    console.error("Error al renderizar dashboard:", err);
                    $('#lblUltimaActualizacion').html('<i class="fas fa-exclamation-triangle text-warning mr-1"></i> Error render');
                }
            },
            error: function (xhr, status, error) {
                console.error("Error al obtener datos del DashboardMonitoreo:", status, error);
                if (xhr && xhr.status === 401) {
                    $('#lblUltimaActualizacion').html('<i class="fas fa-lock text-danger mr-1"></i> Sesion requerida');
                    location.href = server + "Index.html";
                    return;
                }
                if (xhr && xhr.status === 403) {
                    if (timerRefresh) clearInterval(timerRefresh);
                    $('#lblUltimaActualizacion').html('<i class="fas fa-ban text-danger mr-1"></i> Acceso restringido');
                    $('#bodyTiendas').html('<tr><td colspan="10" class="text-center text-danger py-4"><i class="fas fa-ban mr-2"></i>No tiene permiso para acceder al Dashboard de Monitoreo.</td></tr>');
                    return;
                }
                $('#lblUltimaActualizacion').html('<i class="fas fa-exclamation-triangle text-danger mr-1"></i> Error al conectar');
            },
            complete: function () {
                consultando = false;
                $('#icoSync').removeClass('fa-spin');
            }
        });
    }

    function renderizarDashboard(data) {
        if (!data) return;

        // 1. Render KPIs
        $('#kpiTotalCocina').text(data.total_cocina || 0);
        $('#kpiPendientesSalir').text(data.total_pendientes || data.total_pendientes_salir || 0);
        $('#kpiTotalDomiciliarios').text(data.total_domiciliarios || 0);
        $('#kpiTotalEnRuta').text(data.total_en_ruta || 0);
        var totalPagos = data.total_pagos_virtuales !== undefined ? data.total_pagos_virtuales : (Array.isArray(data.pagos_virtuales) ? data.pagos_virtuales.length : 0);
        $('#kpiTotalPagosVirtuales').text(totalPagos);

        // Alerta Crítica Global
        var tieneAlertas = (data.alertas_activas && data.alertas_activas > 0) || data.alerta_critica_cadena;
        if (tieneAlertas) {
            $('#bannerAlertaCritica').slideDown();
            $('#badgeEstadoTiendas').removeClass('badge-success').addClass('badge-danger').text('¡Revisar pendientes!');
        } else {
            $('#bannerAlertaCritica').slideUp();
            $('#badgeEstadoTiendas').removeClass('badge-danger').addClass('badge-success').text('Operación Estable');
        }

        // 2. Render Barra de Conexión de Tiendas
        var activas = data.tiendas_activas !== undefined ? data.tiendas_activas : (data.tiendas_conectadas || 0);
        var totalTiendas = data.tiendas ? data.tiendas.length : (data.total_tiendas || 0);
        renderizarBarraTiendas(data.tiendas, activas, totalTiendas);

        // 3. Render Prioridad de Pedidos
        renderizarPrioridadPedidos(data.tiendas);

        // 4. Render Estado de Cocina por Tienda
        renderizarEstadoCocina(data.tiendas);

        // 5. Render Pagos Virtuales
        renderizarPagosVirtuales(data.pagos_virtuales);

        // 6. Render PQRS Pendientes
        var listaPqrs = data.pqrs || data.pqrs_pendientes || [];
        renderizarPqrs(listaPqrs, listaPqrs.length);
    }

    function renderizarBarraTiendas(tiendas, conectadas, total) {
        $('#lblTiendasConectadas').text((conectadas || 0) + ' / ' + (total || (tiendas ? tiendas.length : 0)) + ' en línea');

        if (!tiendas || tiendas.length === 0) {
            $('#contenedorTiendasChips').html('<div class="text-muted small py-2 px-3">No hay tiendas registradas</div>');
            return;
        }

        var html = '';
        tiendas.forEach(function (t) {
            var isOnline = t.conexion === true;
            var wifiClass = isOnline ? 'wifi-online' : 'wifi-offline';
            var estadoStr = (t.estado || 'DISPONIBLE').toUpperCase();
            
            var badgeClass = 'badge-disponible';
            if (estadoStr.indexOf('BLOQUEADA') !== -1) {
                badgeClass = 'badge-bloqueada';
            } else if (estadoStr.indexOf('CANALES') !== -1 || (t.canales_bloqueados && t.canales_bloqueados.trim() !== '')) {
                badgeClass = 'badge-parcial';
            }

            html += '<div class="tienda-chip">';
            html += '  <div class="wifi-icon ' + wifiClass + '">';
            html += '    <i class="fa fa-wifi"></i>';
            html += '  </div>';
            html += '  <div class="chip-name" title="' + escapeHtml(t.nombre) + '">' + escapeHtml(t.nombre ? t.nombre.toUpperCase() : '') + '</div>';
            html += '  <div><span class="chip-badge ' + badgeClass + '">' + escapeHtml(estadoStr) + '</span></div>';
            if (t.canales_bloqueados && t.canales_bloqueados.trim() !== '') {
                html += '  <div class="text-muted" style="font-size:9px; margin-top:2px;" title="' + escapeHtml(t.canales_bloqueados) + '">Canales</div>';
            }
            html += '</div>';
        });

        $('#contenedorTiendasChips').html(html);
    }

    function renderizarPrioridadPedidos(tiendas) {
        if (!tiendas || tiendas.length === 0) {
            $('#contenedorPrioridadPedidos').html('<div class="text-center text-muted py-4">No hay información de tiendas</div>');
            $('#lblCountPrioridad').text('0 tiendas');
            return;
        }

        var html = '';
        var totalConPrioridad = 0;

        tiendas.forEach(function (t) {
            var pedidosValidos = [];
            if (Array.isArray(t.prioridad)) {
                pedidosValidos = t.prioridad.filter(function (p) {
                    return p && p.idpedidotienda && p.idpedidotienda > 0;
                });
            } else if (t.prioridad && typeof t.prioridad === 'object' && t.prioridad.idpedidotienda && t.prioridad.idpedidotienda > 0) {
                pedidosValidos = [t.prioridad];
            }

            if (pedidosValidos.length > 0) {
                totalConPrioridad++;
                pedidosValidos.forEach(function (p) {
                    var tiempoStr = (p.tiempo != null) ? String(p.tiempo) : '';
                    var tiempoNum = parseInt(tiempoStr, 10);
                    var esAlerta = (!isNaN(tiempoNum) && tiempoNum >= 30);
                    var itemClass = esAlerta ? 'prioridad-item alerta' : 'prioridad-item';

                    html += '<div class="' + itemClass + '">';
                    html += '  <div class="prio-top">';
                    html += '    <div class="prio-tienda"><i class="fas fa-store mr-1"></i>' + escapeHtml(t.nombre ? t.nombre.toUpperCase() : '') + '</div>';
                    html += '    <div class="prio-pedido">Pedido #' + escapeHtml(p.idpedidotienda) + '</div>';
                    if (tiempoStr !== '') {
                        var labelTiempo = escapeHtml(tiempoStr);
                        if (!labelTiempo.toLowerCase().includes('min') && !isNaN(tiempoNum)) {
                            labelTiempo += ' min';
                        }
                        html += '    <div class="prio-tiempo"><i class="fas fa-clock mr-1"></i>' + labelTiempo + '</div>';
                    }
                    html += '  </div>';

                    html += '  <div class="prio-detalles">';
                    if (p.nombrecliente) {
                        html += '    <div><strong>Cliente:</strong> ' + escapeHtml(p.nombrecliente) + '</div>';
                    }
                    if (p.direccion) {
                        html += '    <div><strong>Dirección:</strong> ' + escapeHtml(p.direccion) + '</div>';
                    }
                    if (p.estado) {
                        html += '    <div><strong>Estado:</strong> <span class="badge badge-light border">' + escapeHtml(p.estado) + '</span></div>';
                    }
                    if (p.programado && p.programado.trim() !== '' && p.programado.toUpperCase() !== 'AHORA') {
                        html += '    <div><strong>Programado:</strong> <span class="badge badge-warning">' + escapeHtml(p.programado) + '</span></div>';
                    }

                    // Domiciliario y Badge Rappi Cargo
                    if (p.domiciliario && p.domiciliario.trim() !== '') {
                        var domLower = p.domiciliario.toLowerCase();
                        var esCargo = domLower.indexOf('cargo') !== -1 || (p.estado && p.estado.toLowerCase().indexOf('cargo') !== -1);
                        
                        html += '    <div class="mt-1">';
                        html += '      <strong>Domiciliario:</strong> ';
                        if (esCargo) {
                            html += '<span class="badge-cargo-chip mr-1"><i class="fas fa-motorcycle mr-1"></i>RAPPI CARGO</span> ';
                        }
                        html += '<span class="text-dark font-weight-bold">' + escapeHtml(p.domiciliario) + '</span>';
                        html += '    </div>';
                    }
                    html += '  </div>'; // prio-detalles
                    html += '</div>'; // prioridad-item
                });
            }
        });

        if (html === '') {
            html = '<div class="text-center text-muted py-4"><i class="fas fa-check-circle fa-2x text-success mb-2"></i><p class="mb-0">No hay pedidos prioritarios en espera en este momento.</p></div>';
        }

        $('#contenedorPrioridadPedidos').html(html);
        $('#lblCountPrioridad').text(totalConPrioridad + ' tiendas');
    }

    function renderizarEstadoCocina(tiendas) {
        if (!tiendas || tiendas.length === 0) {
            $('#contenedorEstadoCocina').html('<div class="text-center text-muted py-4 w-100" style="grid-column: 1 / -1;">No hay datos de tiendas</div>');
            return;
        }

        var html = '';
        tiendas.forEach(function (t) {
            var esAlerta = t.alerta_pendientes === true;
            var cardClass = esAlerta ? 'tienda-cocina-card alerta-critica' : 'tienda-cocina-card';
            var filaAlertaClass = esAlerta ? 'class="fila-alerta-pendientes"' : '';

            html += '<div class="' + cardClass + '">';
            html += '  <div class="tienda-cocina-header">';
            html += '    <h5><i class="fas fa-store mr-1"></i>' + escapeHtml(t.nombre ? t.nombre.toUpperCase() : '') + '</h5>';
            if (esAlerta) {
                html += '    <span class="badge badge-danger">¡ALERTA!</span>';
            } else if (!t.conexion) {
                html += '    <span class="badge badge-secondary">Desconectada</span>';
            }
            html += '  </div>';

            if (!t.conexion) {
                html += '  <div class="p-3 text-center text-muted small"><i class="fas fa-exclamation-circle text-danger mr-1"></i> Sin conexión o tiempo de espera agotado</div>';
            } else {
                html += '  <table class="tienda-cocina-table">';
                html += '    <tbody>';
                html += '      <tr><td>Total pedidos en cocina:</td><td class="val">' + (t.pedidoscocina || 0) + '</td></tr>';
                html += '      <tr><td>En cocina - Punto de venta:</td><td class="val">' + (t.pedidoscocinapv || 0) + '</td></tr>';
                html += '      <tr><td>En cocina - Didi:</td><td class="val">' + (t.pedidoscocinadidi || 0) + '</td></tr>';
                html += '      <tr><td>En cocina - Rappi:</td><td class="val">' + (t.pedidoscocinarappi || 0) + '</td></tr>';
                html += '      <tr><td>En cocina - Domicilio:</td><td class="val">' + (t.pedidoscocinadomicilio || 0) + '</td></tr>';
                html += '      <tr ' + filaAlertaClass + '><td>Pendientes a salir:</td><td class="val">' + (t.pedidospendientesalir || 0) + '</td></tr>';
                html += '      <tr><td>Total Domiciliarios:</td><td class="val">' + (t.domiciliarios || 0) + '</td></tr>';
                html += '      <tr><td>En ruta:</td><td class="val">' + (t.pedidosenruta || 0) + '</td></tr>';
                html += '      <tr><td><span style="font-size:16px;">👨‍🍳</span> Artesanos:</td><td class="val">' + (t.artesanos || 0) + '</td></tr>';
                html += '    </tbody>';
                html += '  </table>';
            }
            html += '</div>';
        });

        $('#contenedorEstadoCocina').html(html);
    }

    function renderizarPagosVirtuales(pagos) {
        var listaPagos = [];
        if (Array.isArray(pagos)) {
            listaPagos = pagos;
        } else if (pagos && Array.isArray(pagos.pedidos)) {
            listaPagos = pagos.pedidos;
        }

        var count = listaPagos.length;
        $('#badgePagosCount').text(count + ' pendientes');
        $('#kpiTotalPagosVirtuales').text(count);

        if (count === 0) {
            $('#bodyPagosVirtuales').html('<tr><td colspan="9" class="text-center text-muted py-4"><i class="fas fa-check-circle text-success mr-2"></i>No hay pagos virtuales pendientes de confirmación</td></tr>');
            return;
        }

        var html = '';
        listaPagos.forEach(function (p, index) {
            var min = parseInt(p.minutos, 10) || 0;
            var semaforoClass = 'tiempo-pago-verde';
            if (min >= 15) {
                semaforoClass = 'tiempo-pago-rojo';
            } else if (min >= 7) {
                semaforoClass = 'tiempo-pago-amarillo';
            }

            html += '<tr>';
            html += '  <td>' + (index + 1) + '</td>';
            html += '  <td><strong>#' + escapeHtml(p.idpedido) + '</strong></td>';
            html += '  <td>' + escapeHtml(p.tienda) + '</td>';
            html += '  <td>' + escapeHtml(p.nombre) + '</td>';
            html += '  <td>' + escapeHtml(p.telefono || '-') + '</td>';
            html += '  <td>' + escapeHtml(p.telefonocelular || '-') + '</td>';
            html += '  <td>' + escapeHtml(p.email || '-') + '</td>';
            html += '  <td><small>' + escapeHtml(p.fechainsercion || '-') + '</small></td>';
            html += '  <td><span class="tiempo-pago-badge ' + semaforoClass + '"><i class="fas fa-stopwatch mr-1"></i>' + min + ' min</span></td>';
            html += '</tr>';
        });

        $('#bodyPagosVirtuales').html(html);
    }

    function renderizarPqrs(pqrs, total) {
        var count = total || (pqrs ? pqrs.length : 0);
        if (count > 0) {
            $('#badgePqrsCount').text(count).show();
        } else {
            $('#badgePqrsCount').hide();
        }

        if (!pqrs || pqrs.length === 0) {
            $('#modalPqrsContenido').html('<div class="text-center text-muted py-4"><i class="fas fa-check-circle fa-2x text-success mb-2"></i><p>No hay solicitudes PQRS pendientes en este momento.</p></div>');
            return;
        }

        var html = '<div class="list-group">';
        pqrs.forEach(function (item) {
            html += '<div class="list-group-item list-group-item-action flex-column align-items-start">';
            html += '  <div class="d-flex w-100 justify-content-between">';
            html += '    <h6 class="mb-1 text-danger font-weight-bold"><i class="fas fa-exclamation-circle mr-1"></i>PQRS #' + escapeHtml(item.idsolicitud) + ' - ' + escapeHtml(item.tiposolicitud || 'Solicitud') + '</h6>';
            html += '    <small class="text-muted">' + escapeHtml(item.fecharegistro || '') + '</small>';
            html += '  </div>';
            html += '  <p class="mb-1 text-dark">' + escapeHtml(item.descripcion || 'Sin descripción detallada') + '</p>';
            html += '  <small class="text-muted"><strong>Cliente:</strong> ' + escapeHtml(item.nombres || 'No especificado') + ' &middot; <strong>Origen:</strong> ' + escapeHtml(item.nombre_origen || '-') + '</small>';
            html += '</div>';
        });
        html += '</div>';

        $('#modalPqrsContenido').html(html);
    }

    function escapeHtml(text) {
        if (!text) return '';
        return String(text)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#039;');
    }

    return {
        init: init,
        cargarDatos: cargarDatos
    };
})();

$(document).ready(function () {
    DashboardMonitoreo.init();
});
