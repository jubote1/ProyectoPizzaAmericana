$(function () {
    HorasMT.cargarMenu();
    var hoy = new Date(), desde = new Date();
    desde.setDate(hoy.getDate() - 7);
    $("#fecha").val(HorasMT.iso(hoy)).attr("max", HorasMT.iso(hoy)).attr("min", HorasMT.iso(desde));

    function pintar() {
        $.getJSON("RegistroHorasMT").done(function (turnos) {
            var cuerpo = $("#turnos").empty();
            if (!turnos.length) {
                cuerpo.append($("<tr>").append($("<td colspan='7'>").text("Todavía no ha registrado turnos.")));
            }
            $.each(turnos, function (i, t) {
                var borrar = "";
                if (t.estado === "PENDIENTE") {
                    borrar = $("<button type='button' class='btn btn-default btn-xs'>").text("Borrar").on("click", function () {
                        if (confirm("¿Borrar el turno del " + HorasMT.dia(t.fecha) + "?")) {
                            enviar({ accion: "borrar", idregistro: t.idregistro }, "Turno borrado.");
                        }
                    });
                }
                var nota = t.observacion || "";
                if (t.estado === "RECHAZADO") {
                    nota = "Rechazado: " + (t.motivo || "") + (nota ? ". " + nota : "");
                }
                cuerpo.append(HorasMT.fila([HorasMT.dia(t.fecha), HorasMT.hora(t.ingreso), HorasMT.hora(t.salida),
                    HorasMT.tiempo(t.minutos), HorasMT.etiqueta(t.estado), nota, borrar]));
            });
        }).fail(HorasMT.fallo);
    }

    function enviar(datos, mensaje, alGuardar) {
        $("#guardar").prop("disabled", true);
        $.post("RegistroHorasMT", datos, null, "json").done(function (r) {
            HorasMT.aviso(r.ok ? mensaje : r.mensaje, r.ok);
            if (r.ok) {
                if (alGuardar) {
                    alGuardar();
                }
                pintar();
            }
        }).fail(HorasMT.fallo).always(function () {
            $("#guardar").prop("disabled", false);
        });
    }

    $("#formTurno").on("submit", function (e) {
        e.preventDefault();
        var d = { fecha: $("#fecha").val(), ingreso: $("#ingreso").val(), salida: $("#salida").val(), observacion: $("#observacion").val() };
        if (!d.fecha || !d.ingreso || !d.salida) {
            HorasMT.aviso("Escriba el día, la hora de ingreso y la de salida.", false);
            return;
        }
        // Que se vea si quedo en la manana o en la noche antes de guardar.
        if (!confirm("¿Guardar el turno del " + HorasMT.dia(d.fecha) + ", de " + HorasMT.hora(d.ingreso) + " a " + HorasMT.hora(d.salida) + "?")) {
            return;
        }
        enviar(d, "Turno guardado. Queda por aprobar.", function () {
            $("#ingreso, #salida, #observacion").val("");
        });
    });

    pintar();
});
