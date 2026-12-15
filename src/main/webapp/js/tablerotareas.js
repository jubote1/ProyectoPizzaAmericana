// Tablero de tareas del equipo: columnas, arrastrar entre ellas y anotaciones.
//
// Todo lo que alguien escribio entra a la pantalla con .text(), nunca con
// .html(): un titulo de tarea es texto, y si se pinta como HTML cualquiera
// puede meter un <script> en una tarjeta que despues abre otro.
var TableroTareas = (function () {

    var estados = [];
    var personas = [];
    var tareas = [];

    // ------------------------------------------------------------------
    // Menu y avisos, igual que el resto de pantallas del central.
    // ------------------------------------------------------------------
    function cargarMenu() {
        $.ajax({
            url: "ValidarUsuarioAplicacion", dataType: "json", type: "post",
            success: function (data) {
                var respuesta = data[0].respuesta;
                if (respuesta !== "OK" && respuesta !== "OKA") {
                    location.href = "Index.html";
                    return;
                }
                $("#cargarMenu").load(respuesta === "OKA" ? "MenuAdm.html" : "Menu.html", function () {
                    $("#cargarMenu").find("#usuariologin").text(data[0].nombreusuario);
                });
            }
        });
    }

    function aviso(caja, texto, bien) {
        $(caja).removeClass("alert-success alert-danger")
            .addClass(bien ? "alert-success" : "alert-danger").text(texto).show();
        if (bien) {
            setTimeout(function () { $(caja).fadeOut(); }, 2500);
        }
    }

    function fallo(caja, xhr) {
        var texto = "No hubo respuesta del servidor. Intente de nuevo.";
        if (xhr && xhr.responseJSON && xhr.responseJSON.error) {
            texto = xhr.responseJSON.error;
        }
        aviso(caja, texto, false);
    }

    // ------------------------------------------------------------------
    // Fechas
    // ------------------------------------------------------------------
    function hoyISO() {
        var f = new Date();
        return f.getFullYear() + "-" + ("0" + (f.getMonth() + 1)).slice(-2) + "-" + ("0" + f.getDate()).slice(-2);
    }

    function diasHasta(iso) {
        var p = iso.split("-");
        var destino = new Date(+p[0], +p[1] - 1, +p[2]);
        var hoy = new Date();
        hoy = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate());
        return Math.round((destino - hoy) / 86400000);
    }

    function textoFecha(iso) {
        var dias = diasHasta(iso);
        if (dias === 0) { return "Hoy"; }
        if (dias === 1) { return "Mañana"; }
        if (dias === -1) { return "Ayer"; }
        if (dias < 0) { return "Hace " + (-dias) + " días"; }
        var p = iso.split("-");
        return p[2] + "/" + p[1];
    }

    function claseFecha(iso) {
        var dias = diasHasta(iso);
        if (dias < 0) { return "vencido"; }
        if (dias <= 1) { return "pronto"; }
        return "lejos";
    }

    // ------------------------------------------------------------------
    // Pintar el tablero
    // ------------------------------------------------------------------
    function tarjeta(t) {
        var li = $("<li>").addClass("tarjeta").attr("data-id", t.idtarea);
        if (!t.idpersona) {
            li.addClass("sin-asignar");
        } else if (t.area === "Mercadeo") {
            li.addClass("mercadeo");
        }
        li.append($("<div>").addClass("tarjeta-titulo").text(t.titulo));

        var pie = $("<div>").addClass("tarjeta-pie");
        pie.append($("<span>").addClass("quien" + (t.idpersona ? "" : " sin"))
            .text(t.persona ? t.persona : "Sin asignar"));
        if (t.compromiso) {
            pie.append($("<span>").addClass("compromiso " + claseFecha(t.compromiso))
                .text(textoFecha(t.compromiso)));
        }
        if (t.solicitante) {
            pie.append($("<span>").text("pidió: " + t.solicitante));
        }
        if (t.notas > 0) {
            pie.append($("<span>").addClass("notas-marca").text("✎ " + t.notas));
        }
        li.append(pie);
        return li;
    }

    // Una tarea filtrada se ESCONDE, no se saca del DOM. Si se sacara, al
    // soltar una tarjeta la lista de ids que se manda al servidor no tendria
    // las escondidas y el orden de la columna quedaria revuelto para todos.
    function pasaElFiltro(t) {
        var persona = $("#filtroPersona").val();
        if (persona && String(t.idpersona) !== persona) {
            return false;
        }
        if ($("#filtroVencidas").is(":checked")) {
            if (!t.compromiso || diasHasta(t.compromiso) >= 0) {
                return false;
            }
        }
        var texto = $.trim($("#filtroTexto").val()).toLowerCase();
        if (texto) {
            var donde = [t.titulo, t.descripcion, t.solicitante, t.persona].join(" ").toLowerCase();
            if (donde.indexOf(texto) < 0) {
                return false;
            }
        }
        return true;
    }

    function pintar() {
        var tablero = $("#tablero").empty();

        $.each(estados, function (i, e) {
            var columna = $("<div>").addClass("columna").attr("data-id", e.id);
            if (e.detalle === "S") {
                columna.addClass("final");
            }
            var cuenta = $("<span>").addClass("cuenta");
            columna.append($("<div>").addClass("columna-titulo")
                .append($("<span>").text(e.nombre)).append(cuenta));

            var lista = $("<ul>").addClass("lista").attr("data-id", e.id);
            var visibles = 0;
            $.each(tareas, function (j, t) {
                if (t.idestado !== e.id) { return; }
                var li = tarjeta(t);
                if (pasaElFiltro(t)) {
                    visibles++;
                } else {
                    li.hide();
                }
                lista.append(li);
            });
            cuenta.text(visibles);
            if (visibles === 0) {
                lista.append($("<li>").addClass("vacio").text("Nada por aquí").attr("data-vacio", "1"));
            }
            columna.append(lista);
            tablero.append(columna);
        });

        $(".lista").sortable({
            connectWith: ".lista",
            placeholder: "hueco",
            items: "> .tarjeta",
            tolerance: "pointer",
            // Sin distance, un clic cuenta como arrastre: se abriria el detalle
            // Y se mandaria un movimiento al servidor por el mismo gesto.
            distance: 5,
            start: function () {
                $("[data-vacio]").hide();
            },
            // Se guarda en stop y no en update a proposito: update se dispara
            // en las DOS listas cuando una tarjeta cambia de columna, y stop
            // una sola vez, en la lista donde empezo el arrastre. Como la
            // columna destino se deduce de donde quedo la tarjeta, con una vez
            // basta.
            stop: function (evento, ui) {
                $("[data-vacio]").each(function () {
                    var lista = $(this).closest(".lista");
                    $(this).toggle(lista.find(".tarjeta:visible").length === 0);
                });
                soltar(ui.item);
            }
        });
    }

    function soltar(item) {
        var lista = item.closest(".lista");
        var idEstado = parseInt(lista.attr("data-id"), 10);
        var ids = lista.find("> .tarjeta").map(function () { return $(this).attr("data-id"); }).get();

        $.post("TableroTareas", {
            accion: "mover",
            idtarea: item.attr("data-id"),
            idestado: idEstado,
            orden: ids.join(",")
        }, null, "json").done(function (r) {
            if (!r.ok) {
                aviso("#aviso", r.mensaje, false);
            }
            cargar();
        }).fail(function (xhr) {
            fallo("#aviso", xhr);
            cargar();
        });
    }

    // ------------------------------------------------------------------
    // Traer el tablero
    // ------------------------------------------------------------------
    function cargar() {
        $.getJSON("TableroTareas").done(function (datos) {
            estados = datos.estados || [];
            personas = datos.personas || [];
            tareas = datos.tareas || [];
            llenarSelectores();
            pintar();
        }).fail(function (xhr) { fallo("#aviso", xhr); });
    }

    function llenarSelectores() {
        var antes = $("#filtroPersona").val();
        var filtro = $("#filtroPersona").empty().append($("<option>").val("").text("Todos"));
        var modal = $("#idpersona").empty().append($("<option>").val("0").text("Sin asignar"));
        $.each(personas, function (i, p) {
            filtro.append($("<option>").val(p.id).text(p.nombre + " (" + p.detalle + ")"));
            modal.append($("<option>").val(p.id).text(p.nombre + " (" + p.detalle + ")"));
        });
        if (antes) { filtro.val(antes); }

        var columnas = $("#idestado").empty();
        $.each(estados, function (i, e) {
            columnas.append($("<option>").val(e.id).text(e.nombre));
        });

        // Los nombres que ya se han usado como solicitante se ofrecen al
        // escribir, para que "Ana" no termine como Ana, ANA y ana.
        var vistos = {};
        var sugerencias = $("#solicitantes").empty();
        $.each(tareas, function (i, t) {
            if (t.solicitante && !vistos[t.solicitante]) {
                vistos[t.solicitante] = true;
                sugerencias.append($("<option>").attr("value", t.solicitante));
            }
        });
    }

    // ------------------------------------------------------------------
    // El modal
    // ------------------------------------------------------------------
    function abrirNueva() {
        $("#tituloModal").text("Nueva tarea");
        $("#idtarea").val("");
        $("#titulo").val("");
        $("#descripcion").val("");
        $("#idpersona").val("0");
        $("#solicitante").val("");
        $("#compromiso").val("");
        $("#idestado").val(estados.length ? estados[0].id : "");
        $("#cajaEstado").show();
        $("#zonaNotas").hide();
        $("#borrar").hide();
        $("#avisoModal").hide();
        $("#modalTarea").modal("show");
    }

    function abrirTarea(idTarea) {
        var tarea = null;
        $.each(tareas, function (i, t) { if (t.idtarea === idTarea) { tarea = t; } });
        if (!tarea) { return; }

        $("#tituloModal").text("Tarea " + tarea.idtarea + " · " + tarea.estado);
        $("#idtarea").val(tarea.idtarea);
        $("#titulo").val(tarea.titulo);
        $("#descripcion").val(tarea.descripcion || "");
        $("#idpersona").val(tarea.idpersona || 0);
        $("#solicitante").val(tarea.solicitante || "");
        $("#compromiso").val(tarea.compromiso || "");
        // La columna se cambia arrastrando, no desde aqui: si se pudiera por
        // los dos lados habria que decidir cual gana y no hace falta.
        $("#cajaEstado").hide();
        $("#zonaNotas").show();
        $("#borrar").show();
        $("#avisoModal").hide();
        $("#textoNota").val("");
        cargarNotas(tarea.idtarea);
        $("#modalTarea").modal("show");
    }

    function cargarNotas(idTarea) {
        var caja = $("#notas").empty().append($("<div>").addClass("vacio").text("Cargando..."));
        $.getJSON("TableroTareas", { accion: "notas", idtarea: idTarea }).done(function (lista) {
            caja.empty();
            if (!lista.length) {
                caja.append($("<div>").addClass("vacio").text("Todavía no hay anotaciones."));
                return;
            }
            $.each(lista, function (i, n) {
                caja.append($("<div>").addClass("nota")
                    .append($("<div>").text(n.texto))
                    .append($("<div>").addClass("nota-quien").text(n.autor + " · " + n.creado)));
            });
        }).fail(function () {
            caja.empty().append($("<div>").addClass("vacio").text("No se pudieron traer las anotaciones."));
        });
    }

    function guardar() {
        var datos = {
            idtarea: $("#idtarea").val(),
            titulo: $("#titulo").val(),
            descripcion: $("#descripcion").val(),
            idpersona: $("#idpersona").val(),
            solicitante: $("#solicitante").val(),
            compromiso: $("#compromiso").val()
        };
        if (!$("#idtarea").val()) {
            datos.idestado = $("#idestado").val();
        }
        $("#guardar").prop("disabled", true);
        $.post("TableroTareas", datos, null, "json").done(function (r) {
            if (!r.ok) {
                aviso("#avisoModal", r.mensaje, false);
                return;
            }
            $("#modalTarea").modal("hide");
            aviso("#aviso", "Tarea guardada.", true);
            cargar();
        }).fail(function (xhr) {
            fallo("#avisoModal", xhr);
        }).always(function () {
            $("#guardar").prop("disabled", false);
        });
    }

    function agregarNota() {
        var texto = $.trim($("#textoNota").val());
        if (!texto) { return; }
        $("#agregarNota").prop("disabled", true);
        $.post("TableroTareas", { accion: "nota", idtarea: $("#idtarea").val(), texto: texto }, null, "json")
            .done(function (r) {
                if (!r.ok) {
                    aviso("#avisoModal", r.mensaje, false);
                    return;
                }
                $("#textoNota").val("");
                cargarNotas(parseInt($("#idtarea").val(), 10));
                cargar();
            }).fail(function (xhr) {
                fallo("#avisoModal", xhr);
            }).always(function () {
                $("#agregarNota").prop("disabled", false);
            });
    }

    function borrar() {
        if (!confirm("¿Borrar esta tarea y todas sus anotaciones? No se puede deshacer.")) {
            return;
        }
        $.post("TableroTareas", { accion: "borrar", idtarea: $("#idtarea").val() }, null, "json")
            .done(function (r) {
                if (!r.ok) {
                    aviso("#avisoModal", r.mensaje, false);
                    return;
                }
                $("#modalTarea").modal("hide");
                aviso("#aviso", "Tarea borrada.", true);
                cargar();
            }).fail(function (xhr) { fallo("#avisoModal", xhr); });
    }

    function iniciar() {
        cargarMenu();
        cargar();

        $("#nueva").on("click", abrirNueva);
        $("#guardar").on("click", guardar);
        $("#borrar").on("click", borrar);
        $("#agregarNota").on("click", agregarNota);
        $("#textoNota").on("keypress", function (e) { if (e.which === 13) { agregarNota(); } });
        $("#filtroPersona, #filtroVencidas").on("change", pintar);
        $("#filtroTexto").on("keyup", pintar);
        $("#tablero").on("click", ".tarjeta", function () {
            abrirTarea(parseInt($(this).attr("data-id"), 10));
        });
    }

    return { iniciar: iniciar, hoyISO: hoyISO };
})();

$(document).ready(TableroTareas.iniciar);
