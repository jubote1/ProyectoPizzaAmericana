/*
 * Semaforo de Rappi Cargo (pantalla ConsultaCARGO).
 *
 * Antes de crear la orden le pregunta al central (SemaforoRappiCargo) como está
 * Cargo. En verde se crea directo, como siempre. Si no, muestra por qué y deja
 * ofrecer propina al repartidor (la paga Pizza Americana). Nunca impide crear:
 * si el semáforo está apagado o no responde, se crea como antes.
 *
 * También avisa arriba de las órdenes que llevan varios minutos sin repartidor.
 */

function escaparSemaforo(texto) {
    return String(texto == null ? '' : texto)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function pesosSemaforo(valor) {
    return '$' + Number(valor || 0).toLocaleString('es-CO');
}

/**
 * @param datos  lo que identifica el pedido (idpedido, o idtienda + numposheader, y coordenadas)
 * @param crear  function(extra): crea la orden; extra trae propina, nivel y eta
 */
function semaforoRappiCargo(datos, crear) {
    Swal.fire({
        title: 'Consultando disponibilidad en Rappi Cargo...',
        allowOutsideClick: false,
        didOpen: () => { Swal.showLoading(); }
    });
    $.ajax({
        url: server + 'SemaforoRappiCargo',
        type: 'POST',
        dataType: 'json',
        timeout: 20000,
        data: $.extend({ accion: 'consultar' }, datos),
        success: function (s) {
            if (!s || !s.activo) {
                crear({});
            } else if (!s.preguntar) {
                crear({ nivel: s.nivel, eta: s.eta });
            } else {
                mostrarSemaforoRappiCargo(s, crear);
            }
        },
        error: function () {
            crear({});
        }
    });
}

function mostrarSemaforoRappiCargo(s, crear) {
    var colores = { ROJO: '#dc2626', AMARILLO: '#d97706', VERDE: '#16a34a', GRIS: '#64748b' };
    var titulos = {
        ROJO: 'Rappi Cargo está lento o saturado',
        AMARILLO: 'Rappi Cargo puede demorarse',
        VERDE: 'Rappi Cargo disponible',
        GRIS: 'No se pudo consultar a Rappi Cargo'
    };
    var maximo = Number(s.propinaMaxima || 0);
    var html = '<div style="text-align:left;font-size:14px;line-height:1.5">';
    html += '<div style="border-left:6px solid ' + (colores[s.nivel] || colores.GRIS)
          + ';background:#f8fafc;padding:8px 12px;border-radius:4px;margin-bottom:10px">';
    (s.motivos || []).forEach(function (m) {
        html += '<div>• ' + escaparSemaforo(m) + '</div>';
    });
    if (s.eta > 0) {
        html += '<div style="color:#475569;margin-top:4px">Entrega estimada: ' + s.etaMin + ' a ' + s.etaMax
              + ' min. Precio estimado: ' + pesosSemaforo(s.precio) + '</div>';
    }
    html += '</div>';
    if (maximo > 0) {
        var sugeridas = [0, 1000, 2000, 3000, 5000].filter(function (v) { return v <= maximo; });
        html += '<label for="propinaCargo" style="font-weight:700;margin-bottom:4px">'
              + 'Propina para el repartidor (la paga Pizza Americana)</label>';
        html += '<input id="propinaCargo" type="number" min="0" max="' + maximo + '" step="500" value="0" '
              + 'class="form-control" style="font-size:16px">';
        html += '<div style="margin-top:6px">';
        sugeridas.forEach(function (v) {
            html += '<button type="button" class="btn btn-default btn-sm chipPropina" data-valor="' + v
                  + '" style="margin-right:6px">' + (v === 0 ? 'Sin propina' : pesosSemaforo(v)) + '</button>';
        });
        html += '</div><div style="font-size:12px;color:#64748b;margin-top:4px">Máximo '
              + pesosSemaforo(maximo) + '.</div>';
    }
    html += '</div>';

    var dudosa = s.saturado || (s.rechazo && s.rechazo.length > 0);
    Swal.fire({
        icon: s.nivel === 'ROJO' ? 'warning' : 'question',
        title: titulos[s.nivel] || titulos.GRIS,
        html: html,
        showCancelButton: true,
        confirmButtonText: dudosa ? 'Intentar de todas formas' : 'Crear orden',
        cancelButtonText: 'Esperar',
        confirmButtonColor: '#2563eb',
        cancelButtonColor: '#6b7280',
        reverseButtons: true,
        didOpen: function () {
            $('.chipPropina').on('click', function () {
                $('#propinaCargo').val($(this).data('valor'));
            });
        },
        preConfirm: function () {
            if (maximo <= 0) {
                return 0;
            }
            var texto = String($('#propinaCargo').val() || '0').trim();
            var valor = Number(texto);
            if (!/^\d+$/.test(texto) || valor > maximo) {
                Swal.showValidationMessage('Escriba un valor entre 0 y ' + pesosSemaforo(maximo));
                return false;
            }
            return valor;
        }
    }).then(function (result) {
        if (result.isConfirmed) {
            crear({ propina: Number(result.value) || 0, nivel: s.nivel, eta: s.eta });
        }
    });
}

/* Aviso de órdenes sin repartidor, se refresca cada minuto. */
function revisarCargoSinRepartidor() {
    if (typeof server === 'undefined' || !server) {
        return;
    }
    var idtienda = parseInt($('#ListTiendas option:selected').attr('id'), 10) || 0;
    $.ajax({
        url: server + 'SemaforoRappiCargo',
        type: 'POST',
        dataType: 'json',
        data: { accion: 'esperando', idtienda: idtienda },
        success: function (r) {
            var caja = $('#alertaCargoSinRepartidor');
            if (!caja.length) {
                caja = $('<div id="alertaCargoSinRepartidor" class="alert alert-danger" style="margin:8px 0"></div>');
                $('ul.nav.nav-tabs').first().before(caja);
            }
            if (!r || !r.ordenes || r.ordenes.length === 0) {
                caja.hide();
                return;
            }
            var html = '<b>Sin repartidor de Rappi Cargo hace más de ' + r.minutos + ' minutos:</b> ';
            html += r.ordenes.map(function (o) {
                var numero = o.numposheader > 0 ? o.numposheader : o.idpedido;
                return escaparSemaforo(o.tienda) + ' pedido ' + numero + ' (' + o.minutos + ' min)';
            }).join(' · ');
            html += '. Decida si sigue esperando o lo envía con domiciliario propio.';
            caja.html(html).show();
        }
    });
}

$(function () {
    setTimeout(revisarCargoSinRepartidor, 1500);
    setInterval(revisarCargoSinRepartidor, 60000);
    $(document).on('change', '#ListTiendas', revisarCargoSinRepartidor);
});
