/**
 * Lógica del Calendario y Planificador de Fechas Especiales y Eventos del Negocio
 * Pizza Americana - 2026
 */

var fechaVista = new Date(); // Mes y año en visualización
var eventosMes = [];
var eventosProximos = [];
var usuarioActual = "";

var NOMBRES_MESES = [
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
];

var ICONOS_CAT = {
    "FUTBOL": "⚽",
    "FESTIVO": "🕯️",
    "PROMO_INTERNA": "🍕",
    "CIUDAD_CONCIERTO": "🎪",
    "COMERCIAL": "💼",
    "OTRO": "📌"
};

$(document).ready(function () {
    // Si la fecha actual es noviembre o diciembre 2026, arrancar en noviembre/diciembre
    usuarioActual = $("#usuariologin").text().trim() || "jdbotero";
    $("#label-usuario").text(usuarioActual);

    // Navegación de meses
    $("#btn-mes-ant").on("click", function () {
        fechaVista.setMonth(fechaVista.getMonth() - 1);
        cargarCalendarioMes();
    });

    $("#btn-mes-sig").on("click", function () {
        fechaVista.setMonth(fechaVista.getMonth() + 1);
        cargarCalendarioMes();
    });

    $("#btn-hoy").on("click", function () {
        fechaVista = new Date();
        cargarCalendarioMes();
    });

    // Filtros
    $("#filtro-categoria").on("change", function () {
        cargarCalendarioMes();
    });

    $("#filtro-texto").on("keyup", function (e) {
        if (e.which === 13) {
            cargarCalendarioMes();
        }
    });

    $("#btn-limpiar-filtro").on("click", function () {
        $("#filtro-texto").val("");
        $("#filtro-categoria").val("TODAS");
        cargarCalendarioMes();
    });

    // Modal nuevo evento
    $("#btn-nuevo-evento").on("click", function () {
        abrirModalNuevoEvento();
    });

    // Checkbox todo el dia en modal
    $("#ev-todo-el-dia").on("change", function () {
        if ($(this).is(":checked")) {
            $("#ev-hora").val("00:00").prop("disabled", true);
        } else {
            $("#ev-hora").prop("disabled", false);
            if ($("#ev-hora").val() === "00:00") {
                $("#ev-hora").val("19:00");
            }
        }
    });

    // Guardar evento
    $("#btn-guardar-evento").on("click", function () {
        guardarEvento();
    });

    // Eliminar evento
    $("#btn-eliminar-evento").on("click", function () {
        eliminarEvento();
    });

    // Carga inicial
    cargarCalendarioMes();
    cargarProximos15Dias();
});

/**
 * Carga los eventos del mes visualizado y pinta la cuadrícula
 */
function cargarCalendarioMes() {
    var anio = fechaVista.getFullYear();
    var mes = fechaVista.getMonth(); // 0 a 11

    $("#titulo-mes").html(NOMBRES_MESES[mes] + " " + anio);

    // Primer y último día del mes
    var primerDiaMes = new Date(anio, mes, 1);
    var ultimoDiaMes = new Date(anio, mes + 1, 0);

    var strDesde = formatearFechaISO(primerDiaMes);
    var strHasta = formatearFechaISO(ultimoDiaMes);

    var cat = $("#filtro-categoria").val();
    var txt = $("#filtro-texto").val();

    $.ajax({
        url: server + "ConsultarCalendarioEventos",
        type: "GET",
        dataType: "json",
        data: {
            fecha_desde: strDesde,
            fecha_hasta: strHasta,
            categoria: cat,
            filtro: txt
        },
        success: function (data) {
            if (data && data.resultado === "OK") {
                eventosMes = data.eventos || [];
            } else {
                eventosMes = [];
            }
            renderizarGridMes(anio, mes, eventosMes);
            actualizarKpisMes(eventosMes);
        },
        error: function () {
            eventosMes = [];
            renderizarGridMes(anio, mes, []);
        }
    });
}

/**
 * Pinta la cuadrícula tipo calendario lunes a domingo
 */
function renderizarGridMes(anio, mes, listaEventos) {
    var $grid = $("#grid-dias");
    $grid.empty();

    var primerDiaMes = new Date(anio, mes, 1);
    var ultimoDiaMes = new Date(anio, mes + 1, 0);
    var totalDias = ultimoDiaMes.getDate();

    // En JS getDay(): 0 = Domingo, 1 = Lunes, ..., 6 = Sábado
    // Queremos que la semana arranque en Lunes (0) a Domingo (6)
    var diaSemanaInicio = primerDiaMes.getDay();
    var offsetLunes = (diaSemanaInicio === 0) ? 6 : diaSemanaInicio - 1;

    // Organizar eventos por fecha "YYYY-MM-DD"
    var mapaEventos = {};
    for (var i = 0; i < listaEventos.length; i++) {
        var ev = listaEventos[i];
        if (!mapaEventos[ev.fecha]) {
            mapaEventos[ev.fecha] = [];
        }
        mapaEventos[ev.fecha].push(ev);
    }

    var hoy = new Date();
    var strHoy = formatearFechaISO(hoy);

    var diaContador = 1;
    var semanas = Math.ceil((offsetLunes + totalDias) / 7);

    for (var s = 0; s < semanas; s++) {
        var $tr = $("<tr></tr>");
        for (var col = 0; col < 7; col++) {
            var indiceCasilla = s * 7 + col;

            if (indiceCasilla < offsetLunes || diaContador > totalDias) {
                // Casilla vacía fuera del mes
                $tr.append("<td class='dia vacio'></td>");
            } else {
                // Día real del mes
                var fechaDia = new Date(anio, mes, diaContador);
                var strFechaDia = formatearFechaISO(fechaDia);
                var esHoy = (strFechaDia === strHoy);
                var esDomingo = (col === 6);

                var clasesDia = "dia" + (esHoy ? " hoy" : "") + (esDomingo ? " domingo" : "");
                var $td = $("<td></td>").addClass(clasesDia).attr("data-fecha", strFechaDia);

                // Cabecera del día
                var $boxNum = $("<div class='num-dia-box'></div>");
                var $num = $("<span class='num-dia'></span>").text(diaContador);
                if (esHoy) {
                    $num.append(" <small class='badge badge-danger ml-1' style='font-size:9px;'>HOY</small>");
                }
                var $btnAdd = $("<span class='btn-add-evento' title='Agregar evento a este día'><i class='fas fa-plus-circle'></i></span>");
                $btnAdd.on("click", (function (f) {
                    return function (e) {
                        e.stopPropagation();
                        abrirModalNuevoEvento(f);
                    };
                })(strFechaDia));

                $boxNum.append($num).append($btnAdd);
                $td.append($boxNum);

                // Eventos de este día
                var evs = mapaEventos[strFechaDia] || [];
                for (var e = 0; e < evs.length; e++) {
                    var item = evs[e];
                    var icono = ICONOS_CAT[item.categoria] || "📌";
                    var horaStr = (item.hora && item.hora !== "00:00") ? item.hora + " " : "";

                    var $chip = $("<div class='chip-ev'></div>")
                        .addClass("cat-" + item.categoria)
                        .attr("title", item.titulo + " (" + item.categoria + ")\n" + (item.descripcion || ""))
                        .html("<span>" + icono + " </span><span class='hora'>" + horaStr + "</span>" + epEscaparHtml(item.titulo));

                    $chip.on("click", (function (evObj) {
                        return function (ev) {
                            ev.stopPropagation();
                            abrirModalEditarEvento(evObj);
                        };
                    })(item));

                    $td.append($chip);
                }

                // Clic en toda la casilla para nuevo evento
                $td.on("click", (function (f) {
                    return function () {
                        abrirModalNuevoEvento(f);
                    };
                })(strFechaDia));

                $tr.append($td);
                diaContador++;
            }
        }
        $grid.append($tr);
    }
}

/**
 * Actualiza tarjetas KPI del mes
 */
function actualizarKpisMes(lista) {
    var futbol = 0;
    var festivos = 0;
    var alto = 0;

    for (var i = 0; i < lista.length; i++) {
        var it = lista[i];
        if (it.categoria === "FUTBOL") futbol++;
        if (it.categoria === "FESTIVO") festivos++;
        if (it.impacto_esperado === "ALTO") alto++;
    }

    $("#kpi-total-mes").text(lista.length);
    $("#kpi-futbol-mes").text(futbol);
    $("#kpi-festivos-mes").text(festivos);
    $("#kpi-alto-impacto").text(alto);
}

/**
 * Carga y renderiza el panel de Próximos 15 Días
 */
function cargarProximos15Dias() {
    $.ajax({
        url: server + "ConsultarCalendarioEventos",
        type: "GET",
        dataType: "json",
        data: { proximos_dias: 15 },
        success: function (data) {
            var $lista = $("#lista-proximos-15");
            $lista.empty();

            var eventos = (data && data.eventos) ? data.eventos : [];
            $("#badge-total-proximos").text(eventos.length + " evento" + (eventos.length === 1 ? "" : "s"));

            if (eventos.length === 0) {
                $lista.html("<div class='p-3 text-center text-muted'>No hay eventos especiales ni partidos programados en los próximos 15 días.</div>");
                return;
            }

            var hoy = new Date();
            hoy.setHours(0, 0, 0, 0);

            for (var i = 0; i < eventos.length; i++) {
                var ev = eventos[i];
                var icono = ICONOS_CAT[ev.categoria] || "📌";

                // Calcular diferencia de días
                var partes = ev.fecha.split("-");
                var fechaEv = new Date(parseInt(partes[0]), parseInt(partes[1]) - 1, parseInt(partes[2]));
                fechaEv.setHours(0, 0, 0, 0);
                var diffMs = fechaEv.getTime() - hoy.getTime();
                var diffDias = Math.round(diffMs / (1000 * 60 * 60 * 24));

                var badgeDias = "";
                if (diffDias === 0) {
                    badgeDias = "<span class='badge badge-danger'>HOY</span>";
                } else if (diffDias === 1) {
                    badgeDias = "<span class='badge badge-warning text-dark'>MAÑANA</span>";
                } else {
                    badgeDias = "<span class='badge badge-light border'>En " + diffDias + " días</span>";
                }

                var horaBadge = (ev.hora && ev.hora !== "00:00") ? "<span class='badge badge-secondary ml-1'><i class='fas fa-clock mr-1'></i>" + ev.hora + "</span>" : "";
                var impactoBadge = "<span class='badge-impacto-" + ev.impacto_esperado + " ml-1'>" + ev.impacto_esperado + "</span>";

                var $item = $("<div class='proximo-item'></div>");

                var $colFecha = $("<div class='proximo-fecha'></div>")
                    .html("<i class='fas fa-calendar-day mr-1 text-primary'></i>" + partes[2] + " " + NOMBRES_MESES[parseInt(partes[1]) - 1].substring(0, 3) + "<br>" + badgeDias);

                var $colDesc = $("<div class='proximo-desc'></div>")
                    .html("<div class='proximo-titulo'>" + icono + " " + epEscaparHtml(ev.titulo) + horaBadge + impactoBadge + "</div>" +
                          "<div class='proximo-sub'>" + (ev.descripcion ? epEscaparHtml(ev.descripcion) : "Evento registrado para la operación") + 
                          " &middot; <span class='text-dark font-weight-bold'><i class='fas fa-store mr-1'></i>" + epEscaparHtml(ev.tiendas_afectadas) + "</span></div>");

                var $btnVer = $("<button type='button' class='btn btn-outline-primary btn-sm'><i class='fas fa-edit'></i></button>");
                $btnVer.on("click", (function (evObj) {
                    return function () {
                        abrirModalEditarEvento(evObj);
                    };
                })(ev));

                $item.append($colFecha).append($colDesc).append($btnVer);
                $lista.append($item);
            }
        }
    });
}

/**
 * Modal para registrar un nuevo evento
 */
function abrirModalNuevoEvento(fechaPredeterminada) {
    $("#modalEventoLabel").html("<i class='fas fa-calendar-plus text-warning mr-1'></i> Programar Fecha Especial o Evento");
    $("#ev-idevento").val("0");

    var f = fechaPredeterminada || formatearFechaISO(new Date());
    $("#ev-fecha").val(f);
    $("#ev-hora").val("00:00").prop("disabled", true);
    $("#ev-todo-el-dia").prop("checked", true);
    $("#ev-titulo").val("");
    $("#ev-categoria").val("FESTIVO");
    $("#ev-impacto").val("ALTO");
    $("#ev-tiendas").val("TODAS");
    $("#ev-descripcion").val("");

    $("#btn-eliminar-evento").hide();
    $("#modalEvento").modal("show");
}

/**
 * Modal para editar evento existente
 */
function abrirModalEditarEvento(ev) {
    $("#modalEventoLabel").html("<i class='fas fa-edit text-warning mr-1'></i> Modificar Evento #" + ev.idevento);
    $("#ev-idevento").val(ev.idevento);
    $("#ev-fecha").val(ev.fecha);

    var tieneHora = (ev.hora && ev.hora !== "00:00");
    $("#ev-todo-el-dia").prop("checked", !tieneHora);
    $("#ev-hora").val(tieneHora ? ev.hora : "00:00").prop("disabled", !tieneHora);

    $("#ev-titulo").val(ev.titulo);
    $("#ev-categoria").val(ev.categoria || "FESTIVO");
    $("#ev-impacto").val(ev.impacto_esperado || "ALTO");
    $("#ev-tiendas").val(ev.tiendas_afectadas || "TODAS");
    $("#ev-descripcion").val(ev.descripcion || "");

    $("#btn-eliminar-evento").show();
    $("#modalEvento").modal("show");
}

/**
 * Guarda o actualiza un evento
 */
function guardarEvento() {
    var idevento = parseInt($("#ev-idevento").val()) || 0;
    var fecha = $("#ev-fecha").val();
    var titulo = $("#ev-titulo").val().trim();

    if (!fecha) {
        alert("Seleccione la fecha del evento.");
        return;
    }
    if (!titulo) {
        alert("Escriba el título o nombre del evento / partido.");
        return;
    }

    var todoElDia = $("#ev-todo-el-dia").is(":checked");
    var hora = todoElDia ? "00:00" : ($("#ev-hora").val() || "00:00");

    var payload = {
        idevento: idevento,
        fecha: fecha,
        hora: hora,
        titulo: titulo,
        categoria: $("#ev-categoria").val(),
        impacto_esperado: $("#ev-impacto").val(),
        tiendas_afectadas: $("#ev-tiendas").val() || "TODAS",
        descripcion: $("#ev-descripcion").val(),
        usuario: usuarioActual
    };

    $("#btn-guardar-evento").prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-1'></i> Guardando...");

    $.ajax({
        url: server + "GuardarCalendarioEvento",
        type: "POST",
        dataType: "json",
        data: payload,
        success: function (resp) {
            $("#btn-guardar-evento").prop("disabled", false).html("<i class='fas fa-save mr-1'></i> Guardar en Calendario");
            if (resp && resp.resultado === "OK") {
                $("#modalEvento").modal("hide");
                cargarCalendarioMes();
                cargarProximos15Dias();
            } else {
                alert("Error al guardar: " + (resp ? resp.mensaje : "Error desconocido"));
            }
        },
        error: function () {
            $("#btn-guardar-evento").prop("disabled", false).html("<i class='fas fa-save mr-1'></i> Guardar en Calendario");
            alert("No se pudo conectar con el servidor.");
        }
    });
}

/**
 * Elimina lógicamente un evento
 */
function eliminarEvento() {
    var idevento = parseInt($("#ev-idevento").val()) || 0;
    if (idevento <= 0) return;

    if (!confirm("¿Está seguro de eliminar este evento del calendario?")) {
        return;
    }

    $.ajax({
        url: server + "EliminarCalendarioEvento",
        type: "POST",
        dataType: "json",
        data: {
            idevento: idevento,
            usuario: usuarioActual
        },
        success: function (resp) {
            if (resp && resp.resultado === "OK") {
                $("#modalEvento").modal("hide");
                cargarCalendarioMes();
                cargarProximos15Dias();
            } else {
                alert("Error al eliminar: " + (resp ? resp.mensaje : "Error desconocido"));
            }
        },
        error: function () {
            alert("Error de comunicación al intentar eliminar.");
        }
    });
}

function formatearFechaISO(d) {
    var anio = d.getFullYear();
    var mes = (d.getMonth() + 1);
    var dia = d.getDate();
    return anio + "-" + (mes < 10 ? "0" + mes : mes) + "-" + (dia < 10 ? "0" + dia : dia);
}

function epEscaparHtml(t) {
    return $("<div/>").text(t === null || t === undefined ? "" : t).html();
}
