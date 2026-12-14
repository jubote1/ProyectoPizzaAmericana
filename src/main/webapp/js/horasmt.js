// Lo comun a las pantallas de horas de medio tiempo: menu, formatos y avisos.
var HorasMT = (function () {
    var DIAS = ["domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"];

    function cargarMenu() {
        $.ajax({ url: "ValidarUsuarioAplicacion", dataType: "json", type: "post",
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

    function aFecha(iso) {
        var p = iso.split("-");
        return new Date(+p[0], +p[1] - 1, +p[2]);
    }

    function iso(fecha) {
        return fecha.getFullYear() + "-" + ("0" + (fecha.getMonth() + 1)).slice(-2) + "-" + ("0" + fecha.getDate()).slice(-2);
    }

    function dia(texto) {
        var f = aFecha(texto);
        return DIAS[f.getDay()] + " " + f.getDate() + "/" + (f.getMonth() + 1);
    }

    // "17:00" -> "5:00 p. m."
    function hora(texto) {
        var p = texto.split(":"), h = +p[0];
        return (h % 12 || 12) + ":" + p[1] + (h < 12 ? " a. m." : " p. m.");
    }

    function tiempo(minutos) {
        return Math.floor(minutos / 60) + " h " + (minutos % 60) + " min (" + (minutos / 60).toFixed(2).replace(".", ",") + ")";
    }

    function etiqueta(estado) {
        var clase = estado === "APROBADO" ? "label-success" : (estado === "RECHAZADO" ? "label-danger" : "label-warning");
        return $("<span>").addClass("label " + clase).text(estado === "PENDIENTE" ? "Sin aprobar" : estado.charAt(0) + estado.slice(1).toLowerCase());
    }

    // Todo lo escrito por alguien entra como texto, nunca como HTML.
    function fila(celdas) {
        var tr = $("<tr>");
        $.each(celdas, function (i, c) {
            var td = $("<td>");
            if (c !== null && typeof c === "object") {
                td.append(c);
            } else {
                td.text(c === null || c === undefined ? "" : c);
            }
            tr.append(td);
        });
        return tr;
    }

    function aviso(texto, bien) {
        $("#aviso").removeClass("alert-success alert-danger").addClass(bien ? "alert-success" : "alert-danger").text(texto).show();
    }

    function fallo(xhr) {
        var texto = "No hubo respuesta del servidor. Intente de nuevo.";
        if (xhr.responseJSON && xhr.responseJSON.error) {
            texto = xhr.responseJSON.error;
        }
        aviso(texto, false);
    }

    return { cargarMenu: cargarMenu, aFecha: aFecha, iso: iso, dia: dia, hora: hora, tiempo: tiempo, etiqueta: etiqueta, fila: fila, aviso: aviso, fallo: fallo };
})();
