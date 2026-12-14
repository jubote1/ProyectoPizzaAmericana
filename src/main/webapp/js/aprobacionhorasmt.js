$(function () {
    HorasMT.cargarMenu();
    var lunes = "";

    function pintar() {
        $.getJSON("AprobacionHorasMT", { lunes: lunes }).done(function (r) {
            lunes = r.lunes;
            var domingo = HorasMT.aFecha(lunes);
            domingo.setDate(domingo.getDate() + 6);
            $("#titulosemana").text("Del " + HorasMT.dia(lunes) + " al " + HorasMT.dia(HorasMT.iso(domingo)));
            $("#todos").prop("checked", false);

            var porAprobar = $("#pendientes").empty();
            if (!r.pendientes.length) {
                porAprobar.append($("<tr>").append($("<td colspan='7'>").text("No hay turnos por aprobar.")));
            }
            $.each(r.pendientes, function (i, t) {
                var marca = $("<input type='checkbox' class='marca'>").val(t.idregistro);
                porAprobar.append(HorasMT.fila([marca, t.persona, HorasMT.dia(t.fecha), HorasMT.hora(t.ingreso),
                    HorasMT.hora(t.salida), HorasMT.tiempo(t.minutos), t.observacion]));
            });

            var cuerpo = $("#semana").empty(), totales = {};
            if (!r.semana.length) {
                cuerpo.append($("<tr>").append($("<td colspan='9'>").text("No hay turnos en esta semana.")));
            }
            $.each(r.semana, function (i, t) {
                totales[t.persona] = totales[t.persona] || { APROBADO: 0, PENDIENTE: 0, RECHAZADO: 0 };
                totales[t.persona][t.estado] += t.minutos;
                var corregir = "";
                if (t.estado !== "PENDIENTE") {
                    var otro = t.estado === "APROBADO" ? "RECHAZADO" : "APROBADO";
                    corregir = $("<button type='button' class='btn btn-default btn-xs'>").text(otro === "APROBADO" ? "Aprobar" : "Rechazar")
                        .on("click", function () { decidir([t.idregistro], otro); });
                }
                var nota = t.observacion || "";
                if (t.estado === "RECHAZADO") {
                    nota = "Rechazado: " + (t.motivo || "") + (nota ? ". " + nota : "");
                }
                cuerpo.append(HorasMT.fila([t.persona, HorasMT.dia(t.fecha), HorasMT.hora(t.ingreso), HorasMT.hora(t.salida),
                    HorasMT.tiempo(t.minutos), HorasMT.etiqueta(t.estado), t.revisa, nota, corregir]));
            });

            var resumen = $("#totales").empty();
            $.each(totales, function (persona, m) {
                resumen.append($("<div>").text(persona + ": aprobadas " + HorasMT.tiempo(m.APROBADO) + " · sin aprobar "
                    + HorasMT.tiempo(m.PENDIENTE) + " · rechazadas " + HorasMT.tiempo(m.RECHAZADO)));
            });
        }).fail(HorasMT.fallo);
    }

    function decidir(ids, estado) {
        if (!ids.length) {
            HorasMT.aviso("Marque al menos un turno.", false);
            return;
        }
        var motivo = "";
        if (estado === "RECHAZADO") {
            motivo = prompt("¿Por qué se rechaza?");
            if (motivo === null) {
                return;
            }
        }
        $.post("AprobacionHorasMT", { ids: ids.join(","), estado: estado, motivo: motivo }, null, "json").done(function (r) {
            HorasMT.aviso(r.ok ? r.cambiados + (estado === "APROBADO" ? " turno(s) aprobado(s)." : " turno(s) rechazado(s).") : r.mensaje, r.ok);
            pintar();
        }).fail(HorasMT.fallo);
    }

    function marcados() {
        return $(".marca:checked").map(function () { return this.value; }).get();
    }

    function mover(dias) {
        var f = HorasMT.aFecha(lunes);
        f.setDate(f.getDate() + dias);
        lunes = HorasMT.iso(f);
        pintar();
    }

    $("#todos").on("change", function () { $(".marca").prop("checked", this.checked); });
    $("#aprobar").on("click", function () { decidir(marcados(), "APROBADO"); });
    $("#rechazar").on("click", function () { decidir(marcados(), "RECHAZADO"); });
    $("#anterior").on("click", function () { mover(-7); });
    $("#siguiente").on("click", function () { mover(7); });

    pintar();
});
