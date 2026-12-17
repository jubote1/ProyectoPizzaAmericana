(function (global) {
    "use strict";

    var state = {
        activo: false,
        validado: false,
        idPedidoOrigen: 0,
        valorValidado: 0,
        tiendaOrigen: "",
        clienteOrigen: "",
        idLinkOrigen: "",
        motivo: "Tienda equivocada",
        mensaje: ""
    };

    function baseServer() {
        return (typeof global.server !== "undefined" && global.server) ? global.server : "";
    }

    function totalPedidoActual() {
        if (typeof global.totalpedido !== "undefined" && parseFloat(global.totalpedido) > 0) {
            return parseFloat(global.totalpedido) || 0;
        }
        var raw = $("#totalpedido").val() || "0";
        return parseFloat(String(raw).replace(/[^\d.]/g, "")) || 0;
    }

    function reset(mantenerCheck) {
        if (!mantenerCheck) {
            $("#chkReemplazoPagoVirtualLegacy").prop("checked", false);
            $("#panelReemplazoPagoVirtualLegacy").hide();
            $("#txtIdPedidoOrigenLegacy").val("");
        }
        state.activo = $("#chkReemplazoPagoVirtualLegacy").is(":checked");
        state.validado = false;
        state.idPedidoOrigen = 0;
        state.valorValidado = 0;
        state.tiendaOrigen = "";
        state.clienteOrigen = "";
        state.idLinkOrigen = "";
        state.mensaje = "";
        if (!mantenerCheck) {
            $("#resValidacionReemplazoLegacy").hide().empty();
        }
    }

    function mostrarResultado(esOk, html) {
        $("#resValidacionReemplazoLegacy")
            .removeClass("text-success text-danger")
            .addClass(esOk ? "text-success" : "text-danger")
            .css({ "font-weight": "700", "font-size": "12px", "margin-top": "6px" })
            .html(html)
            .show();
    }

    function validarSincrono(idPedOrig, totalAct) {
        var resultado = { valido: false, mensaje: "No fue posible validar el pedido origen." };
        $.ajax({
            url: baseServer() + "ValidarReemplazoPagoVirtual?idpedidoorigen=" + idPedOrig + "&monto=" + totalAct,
            dataType: "json",
            async: false,
            success: function (r) {
                if (r) {
                    resultado = r;
                }
            },
            error: function () {
                resultado = { valido: false, mensaje: "Error de comunicación al validar el pedido origen." };
            }
        });
        return resultado;
    }

    function validarUI() {
        var idPedOrig = parseInt(($("#txtIdPedidoOrigenLegacy").val() || "").replace(/\D/g, ""), 10) || 0;
        if (idPedOrig <= 0) {
            alert("Digite un número de pedido origen válido.");
            $("#txtIdPedidoOrigenLegacy").focus();
            return false;
        }
        var totalAct = totalPedidoActual();
        if (totalAct <= 0) {
            alert("Primero agregue productos al pedido para validar el monto exacto.");
            return false;
        }
        var r = validarSincrono(idPedOrig, totalAct);
        if (r && r.valido) {
            state.activo = true;
            state.validado = true;
            state.idPedidoOrigen = r.idPedidoOrigen || idPedOrig;
            state.valorValidado = r.valorOrigen || totalAct;
            state.tiendaOrigen = r.tiendaOrigen || "";
            state.clienteOrigen = r.clienteOrigen || "";
            state.idLinkOrigen = r.idLinkOrigen || "";
            state.motivo = $("#selMotivoReemplazoLegacy").val() || "Tienda equivocada";
            state.mensaje = r.mensaje || "";
            mostrarResultado(true, "✓ " + r.mensaje);
            return true;
        }
        reset(true);
        mostrarResultado(false, "✗ " + (r && r.mensaje ? r.mensaje : "No fue posible validar."));
        return false;
    }

    function ensureUI() {
        if ($("#cajaReemplazoPagoVirtualLegacy").length > 0) {
            bindEventos();
            return;
        }
        var $selFP = $("#selectformapago");
        if ($selFP.length === 0) {
            return;
        }
        var html = ''
            + '<div id="cajaReemplazoPagoVirtualLegacy" style="display:none; margin:10px 0; padding:10px 12px; border:1px solid #0284c7; border-left:4px solid #0284c7; border-radius:6px; background:#f0f9ff; text-align:left;">'
            + '  <label style="display:flex; align-items:center; gap:6px; margin:0; font-weight:700; color:#0369a1; cursor:pointer; font-size:13px;">'
            + '    <input type="checkbox" id="chkReemplazoPagoVirtualLegacy" style="width:16px; height:16px; margin:0;"> '
            + '    ¿Ya pagado en otro pedido? (Tienda errada / Reemplazo)'
            + '  </label>'
            + '  <div id="panelReemplazoPagoVirtualLegacy" style="display:none; margin-top:8px; padding-top:8px; border-top:1px solid #bae6fd;">'
            + '    <div style="display:flex; gap:6px; align-items:center; flex-wrap:wrap;">'
            + '      <input type="text" id="txtIdPedidoOrigenLegacy" class="form-control input-sm" style="width:170px; display:inline-block; font-weight:700;" placeholder="N° pedido ya pagado">'
            + '      <button type="button" id="btnValidarReemplazoLegacy" class="btn btn-info btn-sm" style="font-weight:700;">Validar</button>'
            + '      <select id="selMotivoReemplazoLegacy" class="form-control input-sm" style="width:210px; display:inline-block;">'
            + '        <option value="Tienda equivocada">Motivo: Tienda equivocada</option>'
            + '        <option value="Cambio de productos / dirección">Motivo: Cambio productos / dirección</option>'
            + '        <option value="Otro reemplazo autorizado">Motivo: Otro reemplazo autorizado</option>'
            + '      </select>'
            + '    </div>'
            + '    <div id="resValidacionReemplazoLegacy" style="display:none;"></div>'
            + '  </div>'
            + '</div>';

        var $rowGrid = $selFP.closest(".cierre-grid-row");
        if ($rowGrid.length > 0) {
            $rowGrid.after(html);
        } else {
            var $tbl = $selFP.closest("table");
            if ($tbl.length > 0) {
                $tbl.after(html);
            } else {
                $selFP.after(html);
            }
        }
        bindEventos();
    }

    function bindEventos() {
        $("#chkReemplazoPagoVirtualLegacy").off("change.reemp").on("change.reemp", function () {
            if ($(this).is(":checked")) {
                state.activo = true;
                $("#panelReemplazoPagoVirtualLegacy").slideDown(150);
                $("#txtIdPedidoOrigenLegacy").focus();
            } else {
                reset(false);
            }
        });
        $("#txtIdPedidoOrigenLegacy").off("input.reemp").on("input.reemp", function () {
            this.value = this.value.replace(/\D/g, "");
            if (state.validado) {
                reset(true);
                mostrarResultado(false, "Cambió el número de pedido; presione Validar nuevamente.");
            }
        });
        $("#selMotivoReemplazoLegacy").off("change.reemp").on("change.reemp", function () {
            state.motivo = $(this).val() || "Tienda equivocada";
        });
        $("#btnValidarReemplazoLegacy").off("click.reemp").on("click.reemp", function () {
            validarUI();
        });
    }

    function toggle(esVirtual) {
        ensureUI();
        if (esVirtual) {
            $("#cajaReemplazoPagoVirtualLegacy").slideDown(150);
        } else {
            $("#cajaReemplazoPagoVirtualLegacy").slideUp(150);
            reset(false);
        }
    }

    function verificarAntesDeConfirmar(totalAct) {
        ensureUI();
        if (!$("#chkReemplazoPagoVirtualLegacy").is(":checked")) {
            return { bloqueado: false, activo: false, idPedidoOrigen: 0, motivo: "" };
        }
        var monto = parseFloat(totalAct) || totalPedidoActual();
        if (!state.validado || state.idPedidoOrigen <= 0 || Math.abs(state.valorValidado - monto) > 0.01) {
            if (!validarUI()) {
                return { bloqueado: true, activo: true, idPedidoOrigen: 0, motivo: "" };
            }
        }
        return {
            bloqueado: false,
            activo: true,
            idPedidoOrigen: state.idPedidoOrigen,
            motivo: $("#selMotivoReemplazoLegacy").val() || "Tienda equivocada",
            tiendaOrigen: state.tiendaOrigen,
            idLinkOrigen: state.idLinkOrigen
        };
    }

    global.ReemplazoPagoVirtualLegacy = {
        ensureUI: ensureUI,
        toggle: toggle,
        reset: reset,
        validarUI: validarUI,
        verificarAntesDeConfirmar: verificarAntesDeConfirmar
    };

    global.ReemplazoPagoVirtualReenvio = {
        resolverAntesDeReenviar: function (serverUrl, idPedido, resExp) {
            var usarReemplazo = global.confirm(
                "Este pedido tiene Pago Virtual y todavía no registra el pago.\n\n"
                + "¿Este pedido REEMPLAZA otro pedido que el cliente YA PAGÓ en otra tienda (ej. tienda equivocada)?\n\n"
                + "• Aceptar = Sí, ingresar N° de pedido ya pagado\n"
                + "• Cancelar = No, escribir explicación manual del reenvío"
            );
            if (usarReemplazo) {
                var idOrigStr = global.prompt("Ingrese el N° de pedido YA PAGADO por el cliente (debe ser del mismo valor exacto):", "");
                if (idOrigStr === null) {
                    return { cancelar: true };
                }
                var idOrig = parseInt(String(idOrigStr).replace(/\D/g, ""), 10) || 0;
                if (idOrig <= 0) {
                    global.alert("El pedido NO se reenvió: debe ingresar un N° de pedido origen válido.");
                    return { cancelar: true };
                }
                var monto = (resExp && resExp.valor) ? resExp.valor : 0;
                var valRes = { valido: false, mensaje: "No se pudo validar el pedido origen." };
                $.ajax({
                    url: (serverUrl || "") + "ValidarReemplazoPagoVirtual?idpedidoorigen=" + idOrig + "&monto=" + monto + "&idpedido=" + idPedido,
                    dataType: "json",
                    async: false,
                    success: function (r) {
                        if (r) {
                            valRes = r;
                        }
                    },
                    error: function () {
                        valRes = { valido: false, mensaje: "Error de comunicación al validar el pedido origen." };
                    }
                });
                if (!valRes.valido) {
                    global.alert("El pedido NO se reenvió:\n\n" + valRes.mensaje);
                    return { cancelar: true };
                }
                var motivo = global.prompt("Confirmado: " + valRes.mensaje + "\n\nMotivo del traslado:", "Tienda equivocada");
                if (motivo === null) {
                    return { cancelar: true };
                }
                motivo = $.trim(motivo) || "Tienda equivocada";
                return {
                    cancelar: false,
                    idPedidoOrigen: valRes.idPedidoOrigen || idOrig,
                    motivoReemplazo: motivo,
                    explicacion: "PAGO VIRTUAL HEREDADO PEDIDO #" + (valRes.idPedidoOrigen || idOrig) + " - " + motivo
                };
            }

            var textoExplicacion = global.prompt(resExp.mensaje, "");
            if (textoExplicacion == null || $.trim(textoExplicacion) === "") {
                global.alert("El pedido NO se reenvio. Para enviarlo a la tienda hay que escribir la explicacion.");
                return { cancelar: true };
            }
            return {
                cancelar: false,
                idPedidoOrigen: 0,
                motivoReemplazo: "",
                explicacion: $.trim(textoExplicacion)
            };
        }
    };
})(window);
