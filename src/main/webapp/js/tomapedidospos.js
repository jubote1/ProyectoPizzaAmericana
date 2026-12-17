/**
 * Controlador de la Nueva Pantalla de Toma de Pedidos POS (Etapa 3 - Piloto Manrique).
 * Pizza Americana - Integracion directa con el Motor de Pedido Central.
 */

var catalogoMenu = null;
var ultimoMenuIdTienda = null;
var bloqueadosTiendaIds = [];
var productoEnEdicion = null;
var indiceLineaEnEdicion = -1; // -1 = agregando producto nuevo; >= 0 = editando item existente en draftLineas
var cacheProductosDetalle = {}; // Cache de ficha de productos (?accion=producto) para edicion rapida y atajos de gaseosa
var opcionesModalPendiente = null; // Opciones al abrir modal (ej. { enfocarGaseosa: true, columnaPrecio: "precio2" })
var draftLineas = []; // [{ idproducto, cantidad, columnaPrecio, selecciones: [{idpregunta, mitad, idproductoOpcion, cantidad}], modificadores: [], observacion }]
var resultadoMotor = null;
var clienteUbicado = false;
var leafletMap = null;
var leafletMarker = null;
var zonasLayerGroup = null;
var tiendasLayerGroup = null;
var cachePoligonosZonas = null;
var tiendasMapaPuntos = [];
var listaNomenclaturasDir = [];
var coberturaTemporal = null;
var usuarioActualSesion = ""; // Usuario autenticado en sesión HTTP
var esAdministrador = false; // Rol verificado con ValidarUsuarioAplicacion (solo líderes y admin aplican descuentos manuales)
var tiempoEstimadoTienda = 30; // Tiempo promesa configurado en la tienda seleccionada
var idPedidoCentralActivo = 0; // Control de ID de pedido si se asigna previo al despacho definitivo

// Control de Tienda vs Cobertura de Georreferenciación
var tiendaCoberturaCliente = null; // { id: number, nombre: string }
var contingenciaTiendaForzada = false; // true si el asesor forzó el despacho a una tienda diferente a la cobertura
var tiendaPendienteConfirmacion = null; // { id: number, nombre: string } almacena temporalmente la tienda a la que se desea forzar por contingencia
var idClienteSeleccionadoTabla = 0; // Fila activa en tabla de clientes encontrados
var direccionUltimaUbicada = ""; // Ultima direccion confirmada por mapa/GPS para detectar cambios sin reubicar
var municipioUltimoUbicado = "";

// Marcaciones / Plataformas Externas (Rappi, DiDi, Bot, convenios)
var marcacionActiva = null; // { idmarcacion, nombremarcacion, observacion, marketplace, descuento, descuentoAsumido }
var catalogoMarcaciones = [];

// Formas de Pago Paramétricas (tabla pizzaamericana.forma_pago: virtual = 'S'/'N')
var catalogoFormasPago = [];

// Beneficio Precio Empleado (Colaboradores de Nómina con verificación OTP)
var empleadoPrecioEmpleadoValidado = null; // { id: number, cedula: string, nombre: string, email: string, emailEnmascarado: string, codigo: string }
var productoEmpleadoPendienteId = null;
var timerBusquedaEmpleado = null;
var empleadoSeleccionadoTemporal = null;

// Gestión de Redención y Reversa de Puntos Pizza
var idsRedencionPedido = [];
var puntosRedimidos = 0;

// Control de Exoneración de Cobro de Domicilio con Auditoría
var domicilioExonerado = {
    activo: false,
    motivo: "",
    justificacion: "",
    valorExonerado: 5000.0
};

// Objeto de control de Descuentos & Cupones
var descuentoAplicado = {
    tipo: "", // "CUPON" o "MANUAL"
    codigoPromocional: "",
    descuentoManual: 0.0,
    motivoDescuento: "",
    justificacion: ""
};

// Pedidos ya registrados hoy para este cliente / teléfono (control de duplicidad)
var pedidosClienteHoy = [];

// Control de horarios por producto (pos_central.producto_horario)
var productosFueraHorarioActual = [];
var offsetRelojServidorMs = 0;
var timerHorariosMenu = null;

// Validaciones Operativas y Campañas Promocionales (Paridad POS Central)
var tiendasBloqueadasPOS = [];
var montoFacturaUVT = 0;
var avisoMontoFacturaDado = false;
var pilotoDomicilioTercerizadoPOS = "N";
var ventaEmpresarialConfirmada = null; // null = pendiente de preguntar si total > 200000, true/false = respondido
var campanaPromoRespuestaPOS = null; // { aplico: bool, key: string, idcampana, nombre, correo, solicito, observacion }
var timerValidacionSesionPOS = null;

function sincronizarRelojServidor(servidorFechaHora) {
    if (!servidorFechaHora || typeof servidorFechaHora !== "string") return;
    var m = servidorFechaHora.trim().match(/^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2}):(\d{2})/);
    if (!m) return;
    // Interpretamos servidorFechaHora como America/Bogota (UTC-5 fijo, sin DST)
    var utcMs = Date.UTC(parseInt(m[1], 10), parseInt(m[2], 10) - 1, parseInt(m[3], 10),
        parseInt(m[4], 10) + 5, parseInt(m[5], 10), parseInt(m[6], 10));
    offsetRelojServidorMs = utcMs - Date.now();
}

function obtenerFechaHoraColombiaObj() {
    // Colombia (America/Bogota) es UTC-5 fijo todo el año
    var bogotaMs = Date.now() + offsetRelojServidorMs - (5 * 3600 * 1000);
    var d = new Date(bogotaMs);
    var pad = function (n) { return (n < 10 ? "0" : "") + n; };
    var yyyy = d.getUTCFullYear();
    var mm = pad(d.getUTCMonth() + 1);
    var dd = pad(d.getUTCDate());
    var hh = pad(d.getUTCHours());
    var mi = pad(d.getUTCMinutes());
    var ss = pad(d.getUTCSeconds());
    return {
        diaCalendar: d.getUTCDay() + 1, // 1=Domingo .. 7=Sabado (Calendar.DAY_OF_WEEK)
        horaHHmm: hh + ":" + mi,
        fechaHoraStr: yyyy + "-" + mm + "-" + dd + " " + hh + ":" + mi + ":" + ss
    };
}

function obtenerFechaHoraColombiaISO() {
    return obtenerFechaHoraColombiaObj().fechaHoraStr;
}

function evaluarHorarioProducto(horario) {
    if (!horario) {
        return { enHorario: true, tieneRestriccion: false, mensajeHoy: "" };
    }
    var ahora = obtenerFechaHoraColombiaObj();
    var dias = horario.dias || {};
    var infoDia = dias[String(ahora.diaCalendar)];
    if (!infoDia) {
        return {
            enHorario: horario.enHorario !== false,
            tieneRestriccion: !!horario.tieneRestriccion,
            mensajeHoy: horario.mensajeHoy || ""
        };
    }
    var msg = "";
    var activo = !!infoDia.activo;
    var ini = (infoDia.inicio || "").trim();
    var fin = (infoDia.fin || "").trim();
    var todoElDia = !ini || !fin || (ini === "00:00" && (fin === "23:59" || fin === "00:00"));
    if (!activo) {
        msg = "No disponible hoy (" + (infoDia.nombre || "") + ")";
        return { enHorario: false, tieneRestriccion: !!horario.tieneRestriccion, mensajeHoy: msg };
    }
    if (todoElDia) {
        msg = (infoDia.nombre || "Hoy") + " todo el día";
        return { enHorario: true, tieneRestriccion: !!horario.tieneRestriccion, mensajeHoy: msg };
    }
    msg = (infoDia.nombre || "Hoy") + " de " + ini + " a " + fin;
    var enRango = (ahora.horaHHmm >= ini && ahora.horaHHmm <= fin);
    return { enHorario: enRango, tieneRestriccion: !!horario.tieneRestriccion, mensajeHoy: msg };
}

function construirMensajeBloqueoHorario(nombreProducto, horario, mensajeServidor) {
    var estado = evaluarHorarioProducto(horario);
    var msg = "⛔ PRODUCTO FUERA DE HORARIO\n\n";
    msg += "\"" + (nombreProducto || "El producto seleccionado") + "\" no está disponible en este momento.\n";
    if (estado.mensajeHoy) {
        msg += "Horario configurado hoy: " + estado.mensajeHoy + ".\n";
    }
    if (mensajeServidor) {
        msg += "\nDetalle: " + mensajeServidor;
    }
    return msg;
}

function buscarItemMenuCatalogo(idProducto) {
    if (!catalogoMenu || !catalogoMenu.multimenus) return null;
    for (var i = 0; i < catalogoMenu.multimenus.length; i++) {
        var items = catalogoMenu.multimenus[i].items || [];
        for (var j = 0; j < items.length; j++) {
            if (items[j].idproducto === idProducto) {
                return items[j];
            }
        }
    }
    return null;
}

function actualizarEstadoVisualHorariosMenu() {
    $(".card-prod").each(function () {
        var $card = $(this);
        var horario = $card.data("horario");
        if (!horario) return;
        var estado = evaluarHorarioProducto(horario);
        $card.find(".badge-horario-fuera, .badge-horario-limite").remove();
        if (!estado.enHorario) {
            $card.addClass("card-prod-fuera-horario");
            $card.attr("title", estado.mensajeHoy || "Producto fuera de horario");
            $card.append("<span class='badge-horario-fuera'><i class='fas fa-clock mr-1'></i>FUERA DE HORARIO</span>");
        } else {
            $card.removeClass("card-prod-fuera-horario");
            $card.removeAttr("title");
            if (estado.tieneRestriccion && estado.mensajeHoy) {
                $card.append("<span class='badge-horario-limite'><i class='fas fa-clock mr-1'></i>" + estado.mensajeHoy + "</span>");
            }
        }
    });
}

var clienteActual = {
    idcliente: 0,
    memcode: 0,
    nombres: "Cliente Mostrador",
    apellidos: "",
    telefono: "3000000000",
    direccion: "Mostrador Directo",
    idmunicipio: 1,
    municipio: "Medellin",
    zona: "",
    email: "",
    observacion: "",
    latitud: 0.0,
    longitud: 0.0,
    distanciatienda: 0.0,
    nombreTienda: "",
    fueraDeZonaPermitida: false,
    idnomenclatura: 0,
    nomenclatura: "",
    numnomenclatura1: "",
    numnomenclatura2: "",
    num3: "",
    fechanacimiento: "",
    politicaDatos: "S",
    // Facturación Electrónica DIAN
    emailfact: "",
    clientesiniden: "S",
    idtipopersona: 2,
    identificacion: "222222222222",
    nombrecompania: ""
};

$(document).ready(function () {
    verificarRolUsuario();
    cargarParametrosOperativosPOS();
    obtenerTiendasBloqueadasPOS();
    if (!timerValidacionSesionPOS) {
        timerValidacionSesionPOS = setInterval(validarVigenciaLogueoSilencioso, 600000);
    }
    cargarTiendas();
    cargarTiposPedidoParametricos();
    cargarMunicipiosParametricos();
    cargarNomenclaturasDireccion();
    cargarMenuPOS();
    consultarTiempoTienda();
    cargarCatalogoMarcaciones();
    initValidacionPrecioEmpleado();
    initGestionPuntosPizza();
    initGestionExoneracionDomicilio();

var reemplazoPagoVirtualState = {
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

function resetReemplazoPagoVirtual(mantenerCheck) {
    if (!mantenerCheck) {
        $("#chkReemplazoPagoVirtual").prop("checked", false);
        $("#panelReemplazoPagoVirtual").hide();
        $("#txtIdPedidoOrigenPago").val("");
    }
    reemplazoPagoVirtualState.activo = $("#chkReemplazoPagoVirtual").is(":checked");
    reemplazoPagoVirtualState.validado = false;
    reemplazoPagoVirtualState.idPedidoOrigen = 0;
    reemplazoPagoVirtualState.valorValidado = 0;
    reemplazoPagoVirtualState.tiendaOrigen = "";
    reemplazoPagoVirtualState.clienteOrigen = "";
    reemplazoPagoVirtualState.idLinkOrigen = "";
    reemplazoPagoVirtualState.mensaje = "";
    if (!mantenerCheck) {
        $("#resValidacionReemplazoPago").hide().empty();
    }
}

function validarReemplazoPagoVirtualUI() {
    var idPedOrig = parseInt(($("#txtIdPedidoOrigenPago").val() || "").replace(/\D/g, ""), 10) || 0;
    if (idPedOrig <= 0) {
        alert("Digite un número de pedido origen válido.");
        $("#txtIdPedidoOrigenPago").focus();
        return;
    }
    var totalAct = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
    if (totalAct <= 0) {
        alert("Primero arme el pedido para conocer el valor total exacto a validar.");
        return;
    }
    var $btn = $("#btnValidarReemplazoPago");
    $btn.prop("disabled", true).html("<i class='fas fa-spinner fa-spin'></i>");
    $.getJSON("ValidarReemplazoPagoVirtual?idpedidoorigen=" + idPedOrig + "&monto=" + totalAct, function (r) {
        $btn.prop("disabled", false).html("<i class='fas fa-search mr-1'></i> Validar");
        if (r && r.valido) {
            reemplazoPagoVirtualState.activo = true;
            reemplazoPagoVirtualState.validado = true;
            reemplazoPagoVirtualState.idPedidoOrigen = r.idPedidoOrigen || idPedOrig;
            reemplazoPagoVirtualState.valorValidado = r.valorOrigen || totalAct;
            reemplazoPagoVirtualState.tiendaOrigen = r.tiendaOrigen || "";
            reemplazoPagoVirtualState.clienteOrigen = r.clienteOrigen || "";
            reemplazoPagoVirtualState.idLinkOrigen = r.idLinkOrigen || "";
            reemplazoPagoVirtualState.motivo = $("#selMotivoReemplazoPago").val() || "Tienda equivocada";
            reemplazoPagoVirtualState.mensaje = r.mensaje || "";
            $("#resValidacionReemplazoPago")
                .removeClass("text-danger").addClass("text-success font-weight-bold")
                .html("<i class='fas fa-check-circle mr-1'></i> " + r.mensaje)
                .show();
        } else {
            resetReemplazoPagoVirtual(true);
            var msg = (r && r.mensaje) ? r.mensaje : "No fue posible validar el pedido origen.";
            $("#resValidacionReemplazoPago")
                .removeClass("text-success").addClass("text-danger font-weight-bold")
                .html("<i class='fas fa-times-circle mr-1'></i> " + msg)
                .show();
        }
    }).fail(function () {
        $btn.prop("disabled", false).html("<i class='fas fa-search mr-1'></i> Validar");
        resetReemplazoPagoVirtual(true);
        $("#resValidacionReemplazoPago")
            .removeClass("text-success").addClass("text-danger font-weight-bold")
            .html("<i class='fas fa-times-circle mr-1'></i> Error de comunicación al validar el pedido origen.")
            .show();
    });
}

    // Eventos de Búsqueda de Cliente
    $("#btnBuscarTelefono").on("click", function () {
        ejecutarBusquedaCliente();
    });

    $("#telcelular").on("input", function () {
        var limpio = $(this).val().replace(/\D/g, "").slice(0, 10);
        if ($(this).val() !== limpio) {
            $(this).val(limpio);
        }
        clienteActual.telefono = limpio || "3000000000";
    });

    $("#telcelular").on("keypress", function (e) {
        if (e.which === 13) {
            e.preventDefault();
            ejecutarBusquedaCliente();
        }
    });

    $("#telcelular").on("change", function () {
        var tel = $(this).val().replace(/\D/g, "").slice(0, 10);
        $(this).val(tel);
        if (tel.length > 0 && tel.length !== 10) {
            alert("⚠️ El teléfono debe tener exactamente 10 dígitos numéricos (ej: 3001234567 o 604xxxxxxx). Actualmente tiene " + tel.length + " dígito(s).");
            return;
        }
        if (tel.length === 10) {
            ejecutarBusquedaCliente();
        }
    });

    // Facturación Electrónica DIAN
    $("#chkFacturaElectronica").on("change", function () {
        if ($(this).is(":checked")) {
            $("#seccionFacturaElectronica").slideDown(180);
            $("#badgeEstadoFactura").removeClass("badge-light text-muted").addClass("badge-primary text-white").html("<i class='fas fa-file-invoice-dollar mr-1'></i>Factura Electrónica (DIAN)");
            if (!$("#cliEmailFacturacion").val().trim() && $("#cliEmail").val().trim()) {
                $("#cliEmailFacturacion").val($("#cliEmail").val().trim());
            }
        } else {
            $("#seccionFacturaElectronica").slideUp(180);
            $("#badgeEstadoFactura").removeClass("badge-primary text-white").addClass("badge-light text-muted").html("<i class='fas fa-user-tag mr-1'></i>Consumidor Final (Sin Identificación)");
        }
        sugerirRazonSocial();
        sincronizarDatosCliente();
    });

    $("#btnCopiarEmailCliente").on("click", function () {
        var em = $("#cliEmail").val().trim();
        if (em) {
            $("#cliEmailFacturacion").val(em);
            sincronizarDatosCliente();
        } else {
            alert("El correo principal de contacto aún no ha sido ingresado.");
            $("#cliEmail").focus();
        }
    });

    // Fidelización: Al digitar o modificar el correo electrónico
    $("#cliEmail").on("change blur", function () {
        var em = $(this).val().trim();
        consultarFidelizacionCliente(em);
    });

    // Eventos de Marcaciones / Plataformas Externas (Rappi, DiDi, Bot, convenios)
    $("#btnAbrirModalMarcacionPlataforma").on("click", function () {
        abrirModalMarcacionPlataforma();
    });

    $("#selectMarcacionPlataforma").on("change", function () {
        var idm = parseInt($(this).val()) || 0;
        if (idm > 0) {
            var sel = catalogoMarcaciones.find(function (m) { return m.idmarcacion === idm; });
            $("#grupoDetalleMarcacion").slideDown(150);
            if (sel && sel.marketplace === "S") {
                $("#chkMarketplaceMarcacion").prop("checked", true);
            } else {
                $("#chkMarketplaceMarcacion").prop("checked", false);
            }
        } else {
            $("#grupoDetalleMarcacion").slideUp(150);
        }
    });

    $("#btnGuardarMarcacionPlataforma").on("click", function () {
        guardarMarcacionPlataforma();
    });

    $("#btnRemoverMarcacion").on("click", function () {
        removerMarcacionPlataforma();
    });

    // Eventos de Dirección Estructurada (Tipo de vía / Nomenclatura vs Dirección Libre)
    $("#chkModoDirNomenclatura").on("change", function () {
        aplicarModoNomenclaturaUI();
        if ($(this).is(":checked")) {
            construirDireccionDesdeNomenclatura();
        } else {
            $("#cliDireccion").focus();
        }
        sincronizarDatosCliente();
        verificarRevalidacionPorCambioDireccion();
    });

    $("#cliNomenclatura, #cliNumNomen1, #cliNumNomen2, #cliNumNomen3").on("input change", function () {
        if ($("#chkModoDirNomenclatura").is(":checked")) {
            construirDireccionDesdeNomenclatura();
        }
        sincronizarDatosCliente();
        verificarRevalidacionPorCambioDireccion();
    });

    // El nombre de la factura se va llenando con el del cliente mientras nadie lo escriba a mano
    $("#cliNombres, #cliApellidos, #cliTipoPersona").on("input change", function () {
        sugerirRazonSocial();
        sincronizarDatosCliente();
    });
    $("#cliNombreCompania").on("input change", function () {
        $(this).data("escrito", $(this).val().trim() !== "");
        sincronizarDatosCliente();
    });

    $("#cliDireccion, #cliMunicipio").on("input change", function () {
        sincronizarDatosCliente();
        verificarRevalidacionPorCambioDireccion();
    });

    // Sincronizar inputs del cliente con el estado y la comanda
    $("#cliNombres, #cliApellidos, #cliZona, #cliObservacion, #cliEmail, #cliFechaNacimiento, #cliTipoPersona, #cliIdentificacion, #cliEmailFacturacion").on("input change", function () {
        sincronizarDatosCliente();
    });

    // Botones de confirmación de Venta Empresarial (> $200.000)
    $("#btnVentaEmpresarialSiPOS").on("click", function () {
        ventaEmpresarialConfirmada = true;
        $("#modalVentaEmpresarialPOS").modal("hide");
        abrirModalConfirmacionPedido();
    });
    $("#btnVentaEmpresarialNoPOS").on("click", function () {
        ventaEmpresarialConfirmada = false;
        $("#modalVentaEmpresarialPOS").modal("hide");
        abrirModalConfirmacionPedido();
    });

    // Eventos de Georreferenciación y Mapa Desacoplado
    $("#btnAbrirModalMapa, #btnOverlayAbrirMapa").on("click", function () {
        abrirModalMapa();
    });

    $("#btnEjecutarGeocodificacion").on("click", function () {
        ejecutarGeocodificacionMapa();
    });

    $("#mapaBusqDireccion").on("keypress", function (e) {
        if (e.which === 13) {
            e.preventDefault();
            ejecutarGeocodificacionMapa();
        }
    });

    $("#mapaSelectTiendaManual").on("change", function () {
        actualizarHabilitadoBotonConfirmarMapa();
    });

    $("#btnConfirmarUbicacionMapa").on("click", function () {
        confirmarUbicacionDesdeMapa();
    });

    $("#modalProductoConfig").on("hidden.bs.modal", function () {
        indiceLineaEnEdicion = -1;
        opcionesModalPendiente = null;
        productoEnEdicion = null;
    });

    // Eventos de Contexto
    $("#tipoPedidoSelect").on("change", function () {
        var tipo = obtenerTipoPedidoActual();
        if (tipo !== 1) {
            // Virtual Recoger (4): Solo requiere telefono y nombre; sin mapa/direccion y solo pago virtual
            clienteUbicado = true;
            contingenciaTiendaForzada = false;
        } else {
            // Domicilio (1): Requiere ubicacion en mapa para cobertura y valida sincronizacion
            clienteUbicado = (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001);
            if (tiendaCoberturaCliente && tiendaCoberturaCliente.id > 0) {
                var tiendaActualSel = parseInt($("#tiendaSelect").val()) || 0;
                if (tiendaActualSel > 0 && tiendaActualSel !== tiendaCoberturaCliente.id) {
                    contingenciaTiendaForzada = true;
                } else if (tiendaActualSel <= 0) {
                    $("#tiendaSelect").val(tiendaCoberturaCliente.id);
                    contingenciaTiendaForzada = false;
                    verificarTiendaPiloto();
                    consultarTiempoTienda(tiendaCoberturaCliente.id);
                    actualizarCatalogoPorTienda();
                }
            }
        }
        cargarFormasPagoParametricas(obtenerTipoPagoActual());
        actualizarEstadoUbicacionUI();
        cotizarEnVivo();
    });

    $("#tiendaSelect").on("change", function () {
        var nuevoIdTienda = parseInt($(this).val()) || 0;
        var nuevaTiendaNom = $("#tiendaSelect option:selected").text().replace(/\[.*?\]/g, "").trim();
        var tipoPedido = parseInt($("#tipoPedidoSelect").val()) || 1;

        if (nuevoIdTienda <= 0) {
            contingenciaTiendaForzada = false;
            actualizarEstadoUbicacionUI();
            actualizarCatalogoPorTienda();
            return;
        }

        var blqTienda = obtenerBloqueoTienda(nuevoIdTienda);
        if (blqTienda) {
            alert(
                "⛔ TIENDA TEMPORALMENTE BLOQUEADA\n\n" +
                "La tienda «" + (nuevaTiendaNom || blqTienda.nombre || nuevoIdTienda) + "» se encuentra bloqueada para Contact Center.\n" +
                (blqTienda.comentario ? ("Motivo/Observación: " + blqTienda.comentario + "\n") : "") +
                "\nPor favor seleccione otra tienda habilitada."
            );
            $(this).val("");
            contingenciaTiendaForzada = false;
            verificarTiendaPiloto();
            consultarTiempoTienda(0);
            actualizarEstadoUbicacionUI();
            actualizarCatalogoPorTienda();
            cotizarEnVivo();
            return;
        }

        // Control de Cobertura vs Despacho en Domicilios (Propuesta A):
        // Si el cliente tiene una tienda de cobertura asignada diferente a la seleccionada
        if (tipoPedido === 1 && tiendaCoberturaCliente && tiendaCoberturaCliente.id > 0
            && nuevoIdTienda !== tiendaCoberturaCliente.id) {

            var dirTxt = clienteActual.zona || clienteActual.direccion || "Prado Centro";
            var tiendaOficialNom = tiendaCoberturaCliente.nombre;

            // Poblar textos en el modal de advertencia de contingencia
            $("#lblDiscrepanciaDireccion").text(dirTxt);
            $("#lblDiscrepanciaTiendaOficialTxt").text(tiendaOficialNom);
            $("#lblDiscrepanciaTiendaOficial").text(tiendaOficialNom);
            $("#lblDiscrepanciaTiendaDestino").text(nuevaTiendaNom);
            $("#lblBtnMantenerTienda").text(tiendaOficialNom);
            $("#lblBtnRedirigirTienda").text(nuevaTiendaNom);

            tiendaPendienteConfirmacion = {
                id: nuevoIdTienda,
                nombre: nuevaTiendaNom
            };

            // Mostrar el modal de alerta inmediata
            $("#modalDiscrepanciaCobertura").modal("show");
            return;
        }

        contingenciaTiendaForzada = false;
        verificarTiendaPiloto();
        consultarTiempoTienda(nuevoIdTienda);
        actualizarCatalogoPorTienda();
        actualizarEstadoUbicacionUI();
        cotizarEnVivo();
    });

    // Botones del Modal de Discrepancia de Cobertura
    $("#btnDiscrepanciaCancelar").on("click", function () {
        $("#modalDiscrepanciaCobertura").modal("hide");
        if (tiendaCoberturaCliente && tiendaCoberturaCliente.id > 0) {
            $("#tiendaSelect").val(tiendaCoberturaCliente.id);
            contingenciaTiendaForzada = false;
            tiendaPendienteConfirmacion = null;
            verificarTiendaPiloto();
            consultarTiempoTienda(tiendaCoberturaCliente.id);
            actualizarCatalogoPorTienda();
            actualizarEstadoUbicacionUI();
            cotizarEnVivo();
        }
    });

    $("#btnDiscrepanciaConfirmar").on("click", function () {
        $("#modalDiscrepanciaCobertura").modal("hide");
        if (tiendaPendienteConfirmacion) {
            $("#tiendaSelect").val(tiendaPendienteConfirmacion.id);
            contingenciaTiendaForzada = true;
            verificarTiendaPiloto();
            consultarTiempoTienda(tiendaPendienteConfirmacion.id);
            actualizarCatalogoPorTienda();
            actualizarEstadoUbicacionUI();
            cotizarEnVivo();
        }
    });

    // Eventos de Descuentos & Cupones
    $("#btnAplicarCupon").on("click", function () {
        aplicarCodigoCupon();
    });

    $("#txtCodigoCupon").on("keypress", function (e) {
        if (e.which === 13) {
            e.preventDefault();
            aplicarCodigoCupon();
        }
    });

    $("#btnAbrirModalDescuentoManual").on("click", function () {
        abrirModalDescuentoManual();
    });

    $("input[name='rdTipoDesc']").on("change", function () {
        var tipo = $("input[name='rdTipoDesc']:checked").val();
        if (tipo === "VALOR") {
            $("#addonSimboloDesc").text("$");
            $("#txtValorDescuentoManual").attr("placeholder", "Ej: 5000");
        } else {
            $("#addonSimboloDesc").text("%");
            $("#txtValorDescuentoManual").attr("placeholder", "Ej: 10");
        }
    });

    $("#btnGuardarDescuentoManual").on("click", function () {
        guardarDescuentoManualModal();
    });

    $("#btnRemoverDescuento").on("click", function () {
        removerDescuentoActivo();
    });

    // Evento Política de Datos (Habeas Data)
    $("#chkPoliticaDatos").on("change", function () {
        var marcado = $(this).is(":checked");
        var idFormaActual = parseInt($("#formaPagoSelect").val()) || 1;

        // Regla Paramétrica: Si la forma de pago activa es virtual (virtual = 'S'), la política es OBLIGATORIA
        if (!marcado && esFormaPagoVirtual(idFormaActual)) {
            $(this).prop("checked", true);
            clienteActual.politicaDatos = "S";
            alert(
                "⚠️ CONDICIONAL OBLIGATORIO: PAGO VIRTUAL\n\n" +
                "No es posible desmarcar la Política de Tratamiento de Datos mientras esté seleccionada una forma de Pago Virtual (se enviará enlace de pago vía WhatsApp / Correo).\n\n" +
                "Si el cliente no autoriza la política de tratamiento de datos, cambie primero la forma de pago a Efectivo o Datáfono."
            );
            return;
        }

        clienteActual.politicaDatos = marcado ? "S" : "N";
    });

    // Eventos de Pago y Cálculo de Devuelta
    $("#formaPagoSelect").on("change", function () {
        var idForma = parseInt($(this).val()) || 1;
        var esVirtual = esFormaPagoVirtual(idForma);

        // Regla Paramétrica: Si se selecciona pago virtual, exigir aceptación de política de datos y celular
        if (esVirtual) {
            var polAceptada = $("#chkPoliticaDatos").is(":checked") && (clienteActual.politicaDatos === "S");
            var telCelular = ($("#telcelular").val() || clienteActual.telefono || "").trim();

            if (!polAceptada) {
                var autoriza = confirm(
                    "⚠️ AUTORIZACIÓN POLÍTICA DE DATOS REQUERIDA\n\n" +
                    "La forma de pago seleccionada es VIRTUAL y requiere obligatoriamente que el cliente acepte la Política de Tratamiento de Datos (Habeas Data) para enviarle el link de pago por WhatsApp y correo electrónico.\n\n" +
                    "¿El cliente autoriza expresamente el tratamiento de sus datos personales?"
                );

                if (autoriza) {
                    $("#chkPoliticaDatos").prop("checked", true);
                    clienteActual.politicaDatos = "S";
                } else {
                    alert("CUIDADO: Si la forma de pago es virtual debe aceptar la política de manejo de datos. Se restablece la forma de pago a Efectivo.");
                    $(this).val("1");
                    ajustarFormaPagoUI();
                    return;
                }
            }

            if (!/^\d{10}$/.test(telCelular) || telCelular === "3000000000") {
                alert("¡Atención! Para formas de pago virtual debe registrar un número de teléfono válido de 10 dígitos para enviar el enlace de pago.");
                $("#telcelular").focus();
            }
        }

        ajustarFormaPagoUI();
    });

    $("#chkReemplazoPagoVirtual").on("change", function () {
        if ($(this).is(":checked")) {
            reemplazoPagoVirtualState.activo = true;
            $("#panelReemplazoPagoVirtual").slideDown(150);
            $("#txtIdPedidoOrigenPago").focus();
        } else {
            resetReemplazoPagoVirtual(false);
        }
    });

    $("#txtIdPedidoOrigenPago").on("input", function () {
        this.value = this.value.replace(/\D/g, "");
        if (reemplazoPagoVirtualState.validado) {
            resetReemplazoPagoVirtual(true);
            $("#resValidacionReemplazoPago")
                .removeClass("text-success").addClass("text-danger font-weight-bold")
                .html("<i class='fas fa-info-circle mr-1'></i> Cambió el número de pedido; presione <b>Validar</b> nuevamente.")
                .show();
        }
    });

    $("#selMotivoReemplazoPago").on("change", function () {
        reemplazoPagoVirtualState.motivo = $(this).val() || "Tienda equivocada";
    });

    $("#btnValidarReemplazoPago").on("click", function () {
        validarReemplazoPagoVirtualUI();
    });

    $("input[name='radioModoPagoEfectivo']").on("change", function () {
        var modo = $(this).val();
        if (modo === "exacto") {
            if (resultadoMotor && resultadoMotor.total) {
                $("#txtValorPago").val(formatearPesos(resultadoMotor.total));
                $("#txtValorDevuelta").val("0");
            }
            calcularDevuelta("exacto");
        } else {
            $("#txtValorDevuelta").focus();
            calcularDevuelta("pago");
        }
    });

    $("#txtValorPago").on("input change", function () {
        calcularDevuelta("pago");
    });

    $("#txtValorDevuelta").on("input change", function () {
        calcularDevuelta("devuelta");
    });

    $(".btn-set-billete").on("click", function () {
        var monto = parseInt($(this).attr("data-monto")) || 0;
        $("#optPagoDevuelta").prop("checked", true);
        $("#lblModoPagoDevuelta").addClass("active").siblings().removeClass("active");
        $("#txtValorPago").val(formatearPesos(monto));
        calcularDevuelta("pago");
    });

    $(".btn-set-devuelta").on("click", function () {
        var dev = parseInt($(this).attr("data-dev")) || 0;
        $("#optPagoDevuelta").prop("checked", true);
        $("#lblModoPagoDevuelta").addClass("active").siblings().removeClass("active");
        $("#txtValorDevuelta").val(formatearPesos(dev));
        calcularDevuelta("devuelta");
    });

    $("#badgeSiguienteRedondeo").on("click", function () {
        if (resultadoMotor && resultadoMotor.total > 0) {
            var total = resultadoMotor.total;
            var redondeo = Math.ceil((total + 1) / 10000) * 10000;
            $("#optPagoDevuelta").prop("checked", true);
            $("#lblModoPagoDevuelta").addClass("active").siblings().removeClass("active");
            $("#txtValorPago").val(formatearPesos(redondeo));
            calcularDevuelta("pago");
        }
    });

    // Eventos de Pedido Programado
    $("#chkPedidoProgramado").on("change", function () {
        if ($(this).is(":checked")) {
            cargarHorariosProgramados();
            $("#wrapperHoraProgramada").fadeIn(150);
        } else {
            $("#wrapperHoraProgramada").fadeOut(150);
        }
        cotizarEnVivo();
    });

    $("#selectHoraProgramada").on("change", function () {
        cotizarEnVivo();
    });

    // Confirmación y Despacho
    $("#btnConfirmarPedido").on("click", function () {
        abrirModalConfirmacionPedido();
    });

    $("#btnDespacharPedidoDefinitivo").on("click", function () {
        ejecutarDespachoTiendaDefinitivo();
    });

    // Manual de Usuario
    $("#btnAbrirManualUsuario").on("click", function () {
        $("#modalManualUsuario").modal("show");
    });

    $("#btnAgregarProductoModal").on("click", function () {
        guardarProductoDesdeModal();
    });

    $("#btnAgregarTodosCondimentos").on("click", function () {
        agregarTodosLosCondimentosRapido();
    });

    // Eventos de Reinicio de Pedido con Autenticación
    $("#btnReiniciarPedidoPOS, .btn-trigger-reiniciar-pedido").on("click", function () {
        solicitarReinicioPedidoPOS();
    });

    $("#btnConfirmarReinicioDefinitivo").on("click", function () {
        ejecutarReinicioPedidoPOS();
    });

    $("#formConfirmarReinicioPOS").on("submit", function (e) {
        e.preventDefault();
        ejecutarReinicioPedidoPOS();
    });

    // Eventos del Nuevo Modal Post-Despacho Visual y Monitoreo de No Enviados
    $("#btnDespachoSiguientePedido, #btnWompiSiguientePedido, #btnCerrarFalloContinuar").on("click", function () {
        $("#modalResultadoDespacho").modal("hide");
        limpiarPantallaTrasDespacho();
        consultarPedidosNoEnviadosHoy();
    });

    $("#btnReintentarDespachoModal").on("click", function () {
        ejecutarReintentoDespachoModal();
    });

    $("#btnCopiarLinkWompiResultado").on("click", function () {
        copiarLinkWompiResultado();
    });

    $("#btnBadgeNoEnviados, #btnRefrescarNoEnviadosHoy").on("click", function () {
        abrirModalPedidosNoEnviadosHoy();
    });

    $(document).on("click", ".btn-reintentar-fila-no-enviado", function () {
        var idPed = parseInt($(this).data("id")) || 0;
        var idTien = parseInt($(this).data("tienda")) || 0;
        ejecutarReintentoFilaNoEnviado(idPed, idTien, $(this));
    });

    // Iniciar sondeo de pedidos no enviados hoy (al abrir y cada 60s)
    consultarPedidosNoEnviadosHoy();
    setInterval(consultarPedidosNoEnviadosHoy, 60000);

    // Estado inicial de ubicación y bloqueo de menú
    actualizarEstadoUbicacionUI();
    ajustarFormaPagoUI();
});

/* =========================================================================
   GESTIÓN DE CLIENTES (Muy de la mano de la pantalla actual)
   ========================================================================= */
function ejecutarBusquedaCliente() {
    var telRaw = $("#telcelular").val().trim();
    var tel = telRaw.replace(/\D/g, "").slice(0, 10);
    if (tel !== telRaw) {
        $("#telcelular").val(tel);
    }
    if (!/^\d{10}$/.test(tel)) {
        alert("⚠️ Teléfono inválido: debe ingresar exactamente 10 dígitos numéricos (ej: 3001234567 o 604xxxxxxx). Actualmente tiene " + tel.length + " dígito(s).");
        $("#telcelular").focus();
        return;
    }

    $("#btnBuscarTelefono").html("<i class='fas fa-spinner fa-spin'></i>");

    // Consultar alertas y marcas de seguridad / fraude asociadas a este teléfono
    consultarAlertaCliente(tel);

    $.ajax({
        type: "GET",
        url: "GetClienteTodos?telefono=" + encodeURIComponent(tel),
        dataType: "json",
        success: function (data) {
            $("#btnBuscarTelefono").html("<i class='fas fa-search'></i>");

            if (data && data.length > 0) {
                avisoMontoFacturaDado = false;
                ventaEmpresarialConfirmada = null;
                campanaPromoRespuestaPOS = null;
                renderizarClientesEncontrados(data);
                // Autoseleccionar el primer cliente
                seleccionarClienteDeTabla(data[0]);
            } else {
                avisoMontoFacturaDado = false;
                ventaEmpresarialConfirmada = null;
                campanaPromoRespuestaPOS = null;
                $("#contenedorTablaClientes").hide();
                // Cliente nuevo con este teléfono
                clienteActual.idcliente = 0;
                clienteActual.memcode = 0;
                clienteActual.telefono = tel;
                clienteActual.nombres = "";
                clienteActual.apellidos = "";
                clienteActual.direccion = "";
                clienteActual.fechanacimiento = "";
                clienteActual.latitud = 0.0;
                clienteActual.longitud = 0.0;
                clienteActual.nombreTienda = "";
                clienteActual.fueraDeZonaPermitida = false;
                idClienteSeleccionadoTabla = 0;
                direccionUltimaUbicada = "";
                municipioUltimoUbicado = "";
                clienteUbicado = (obtenerTipoPedidoActual() !== 1);
                $("#cliNombres").val("").focus();
                $("#cliApellidos").val("");
                $("#cliFechaNacimiento").val("");
                $("#resumenMercadeoClienteComanda").hide().empty();
                limpiarCamposNomenclaturaUI();
                $("#chkModoDirNomenclatura").prop("checked", true);
                aplicarModoNomenclaturaUI();
                $("#cliDireccion").val("");
                actualizarEstadoUbicacionUI();
                actualizarResumenClienteComanda();
                consultarFidelizacionCliente("");
                consultarPedidosDuplicadosHoy(tel, 0, "CONSULTA");
                consultarMercadeoClientePOS("");
            }
        },
        error: function () {
            $("#btnBuscarTelefono").html("<i class='fas fa-search'></i>");
            $("#contenedorTablaClientes").hide();
        }
    });
}

function actualizarResaltadoTablaClientes() {
    $("#tbodyClientesEncontrados tr").each(function () {
        var rowId = parseInt($(this).attr("data-idcliente")) || 0;
        var activo = (idClienteSeleccionadoTabla > 0 && rowId === idClienteSeleccionadoTabla);
        $(this).toggleClass("table-primary font-weight-bold", activo);
        var $btn = $(this).find("button.btn-elegir-cliente");
        if ($btn.length) {
            if (activo) {
                $btn.removeClass("btn-outline-primary").addClass("btn-success").html("<i class='fas fa-check mr-1'></i>Marcada");
            } else {
                $btn.removeClass("btn-success").addClass("btn-outline-primary").text("Usar dirección");
            }
        }
    });
}

function renderizarClientesEncontrados(lista) {
    var $tbody = $("#tbodyClientesEncontrados");
    $tbody.empty();

    if (lista.length > 1) {
        $("#contenedorTablaClientes").show();
    } else {
        $("#contenedorTablaClientes").hide();
    }

    $.each(lista, function (i, cli) {
        var $tr = $("<tr></tr>").attr("data-idcliente", cli.idCliente || 0).css("cursor", "pointer");
        var badgeReciente = (lista.length > 1 && i === 0) ? " <span class='badge badge-warning text-dark ml-1' style='font-size:0.68rem;'>Último pedido</span>" : "";
        $tr.append("<td>" + (cli.nombre || "") + " " + (cli.apellido || "") + badgeReciente + "</td>");
        $tr.append("<td>" + (cli.direccion || "") + "</td>");
        $tr.append("<td>" + (cli.zona || "") + "</td>");
        $tr.append("<td>" + (cli.municipio || "Medellin") + "</td>");
        $tr.append("<td><span class='badge badge-info'>" + (cli.tienda || "General") + "</span></td>");

        var $btn = $("<button class='btn btn-xs btn-outline-primary py-0 px-2 btn-elegir-cliente' type='button'>Usar dirección</button>");
        $btn.on("click", function (e) {
            e.stopPropagation();
            seleccionarClienteDeTabla(cli);
        });

        $tr.on("click", function () {
            seleccionarClienteDeTabla(cli);
        });

        $tr.append($("<td></td>").append($btn));
        $tbody.append($tr);
    });
    actualizarResaltadoTablaClientes();
}

function seleccionarClienteDeTabla(cli) {
    idClienteSeleccionadoTabla = cli.idCliente || 0;
    actualizarResaltadoTablaClientes();
    clienteActual.idcliente = cli.idCliente || 0;
    clienteActual.memcode = cli.memcode || 0;
    clienteActual.nombres = cli.nombre || "";
    clienteActual.apellidos = cli.apellido || "";
    clienteActual.telefono = cli.telefono || $("#telcelular").val().trim();
    clienteActual.direccion = cli.direccion || "";
    clienteActual.zona = cli.zona || "";
    clienteActual.municipio = cli.municipio || "Medellin";
    clienteActual.email = cli.email || "";
    clienteActual.observacion = cli.observacion || "";
    clienteActual.nombreTienda = cli.tienda || "";
    clienteActual.fechanacimiento = formatearFechaInputDatePOS(cli.fechanacimiento || cli.fechaNacimiento || "");

    $("#cliNombres").val(clienteActual.nombres);
    $("#cliApellidos").val(clienteActual.apellidos);
    cargarDatosNomenclaturaCliente(cli);
    if ($("#chkModoDirNomenclatura").is(":checked") && $("#cliDireccion").val().trim() !== "") {
        clienteActual.direccion = $("#cliDireccion").val().trim();
    } else {
        $("#cliDireccion").val(clienteActual.direccion);
    }
    $("#cliZona").val(clienteActual.zona);
    asignarMunicipioSelect("#cliMunicipio", clienteActual.municipio);
    $("#cliEmail").val(clienteActual.email);
    $("#cliFechaNacimiento").val(clienteActual.fechanacimiento);
    $("#cliObservacion").val(clienteActual.observacion);
    $("#telcelular").val(clienteActual.telefono);
    clienteActual.fueraDeZonaPermitida = false;

    // Consultar alertas de seguridad, pedidos duplicados hoy, mercadeo comercial y fidelización
    consultarAlertaCliente(clienteActual.telefono);
    consultarPedidosDuplicadosHoy(clienteActual.telefono, clienteActual.idcliente, "CONSULTA");
    consultarMercadeoClientePOS(clienteActual.telefono);
    consultarFidelizacionCliente(clienteActual.email);
    cargarContextoHistoricoYOfertasCliente(clienteActual.idcliente);

    // Política de Tratamiento de Datos (Habeas Data)
    var tienePol = (cli.politicadatos === "S" || cli.politica_datos === "S" || cli.politicadatos === undefined);
    clienteActual.politicaDatos = tienePol ? "S" : "N";
    $("#chkPoliticaDatos").prop("checked", tienePol);

    // Si el cliente no autoriza política y actualmente está seleccionada una forma de pago virtual en Domicilio, revertir a Efectivo
    if (obtenerTipoPedidoActual() === 1 && !tienePol && esFormaPagoVirtual()) {
        $("#formaPagoSelect").val("1");
        ajustarFormaPagoUI();
    }

    // Facturación Electrónica DIAN (automatica si el cliente tiene facturar_sin='N' o identificacion real guardada)
    var idenCli = (cli.identificacion || "").trim();
    var sinIdenCli = (cli.clientesiniden || "").toUpperCase();
    var usaFacturaElectronica = (sinIdenCli === "N") || (idenCli !== "" && idenCli !== "222222222222");
    if (usaFacturaElectronica) {
        var tipoPersCli = cli.idtipopersona || cli.idTipoPersona || 2;
        var emailFactCli = cli.emailfact || cli.emailFacturacion || cli.emailFact || cli.email || "";
        $("#cliTipoPersona").val(tipoPersCli);
        $("#cliIdentificacion").val(idenCli !== "222222222222" ? idenCli : "");
        $("#cliEmailFacturacion").val(emailFactCli);
        ponerRazonSocial(cli.nombrecompania);
        $("#chkFacturaElectronica").prop("checked", true).trigger("change");
    } else {
        $("#cliIdentificacion").val("");
        $("#cliEmailFacturacion").val("");
        ponerRazonSocial(cli.nombrecompania);
        $("#chkFacturaElectronica").prop("checked", false).trigger("change");
    }

    // Sincronización Automática de Tienda de Cobertura (Propuesta A)
    if (cli.tienda || cli.idtienda) {
        sincronizarTiendaConCobertura(cli.tienda, cli.idtienda);
    }

    // Verificar si ya cuenta con coordenadas GPS válidas
    var latVal = parseFloat(cli.latitud);
    var lngVal = parseFloat(cli.longitud);
    if (obtenerTipoPedidoActual() !== 1) {
        clienteUbicado = true;
        direccionUltimaUbicada = "";
        municipioUltimoUbicado = "";
    } else if (!isNaN(latVal) && !isNaN(lngVal) && Math.abs(latVal) > 0.001) {
        clienteActual.latitud = latVal;
        clienteActual.longitud = lngVal;
        clienteActual.distanciatienda = parseFloat(cli.distanciatienda || 0.0);
        clienteUbicado = true;
        direccionUltimaUbicada = (clienteActual.direccion || "").trim();
        municipioUltimoUbicado = (clienteActual.municipio || "").trim();
    } else {
        clienteActual.latitud = 0.0;
        clienteActual.longitud = 0.0;
        clienteUbicado = false;
        direccionUltimaUbicada = "";
        municipioUltimoUbicado = "";
    }

    actualizarEstadoUbicacionUI();
    actualizarResumenClienteComanda();
    cotizarEnVivo();
}

function establecerClienteGenerico() {
    clienteActual = {
        idcliente: 0,
        memcode: 0,
        nombres: "Cliente Mostrador",
        apellidos: "",
        telefono: "3000000000",
        direccion: "Mostrador Directo",
        idmunicipio: 1,
        municipio: "Medellin",
        zona: "Mostrador",
        email: "",
        observacion: "",
        latitud: 0.0,
        longitud: 0.0,
        distanciatienda: 0.0,
        nombreTienda: "Mostrador",
        fechanacimiento: "",
        politicaDatos: "S",
        emailfact: "",
        clientesiniden: "S",
        idtipopersona: 2,
        identificacion: "222222222222",
        nombrecompania: ""
    };
    clienteUbicado = true;
    avisoMontoFacturaDado = false;
    ventaEmpresarialConfirmada = null;
    campanaPromoRespuestaPOS = null;
    idClienteSeleccionadoTabla = 0;
    direccionUltimaUbicada = "";
    municipioUltimoUbicado = "";
    $("#chkPoliticaDatos").prop("checked", true);
    $("#telcelular").val("3000000000");
    $("#cliNombres").val("Cliente Mostrador");
    $("#cliApellidos").val("");
    limpiarCamposNomenclaturaUI();
    $("#cliDireccion").val("Mostrador Directo");
    $("#cliZona").val("Mostrador");
    $("#cliMunicipio").val("Medellin");
    $("#cliEmail").val("");
    $("#cliFechaNacimiento").val("");
    $("#resumenMercadeoClienteComanda").hide().empty();
    $("#cliObservacion").val("");
    ponerRazonSocial("");
    $("#chkFacturaElectronica").prop("checked", false).trigger("change");
    $("#contenedorTablaClientes").hide();
    limpiarContextoHistoricoYOfertasCliente();
    actualizarEstadoUbicacionUI();
    actualizarResumenClienteComanda();
    cotizarEnVivo();
}

/* =========================================================================
   GEORREFERENCIACIÓN Y COBERTURA EN MAPA (DESACOPLADO EN MODAL)
   ========================================================================= */
function actualizarEstadoUbicacionUI() {
    var tipo = obtenerTipoPedidoActual();
    if (tipo !== 1) {
        // Virtual Recoger (4): Pedido para llevar en tienda — interfaz light (solo telefono y nombre) y pago virtual
        $("#filaDireccionEntrega").hide();
        $("#btnAbrirModalMapa").hide();
        $("#infoCoordenadasCliente").hide();
        $("#bloqueoMenuCliente").fadeOut(250);
        var tNom = idTiendaSeleccionada() ? $("#tiendaSelect option:selected").text().replace(/\[.*?\]/g, "").trim() : "tienda sin seleccionar";
        var tipoNom = ($("#tipoPedidoSelect option:selected").text() || "Virtual Recoger").trim();
        $("#badgeEstadoUbicacion").removeClass("badge-ubicacion-pendiente badge-warning font-weight-bold").addClass("badge-ubicacion-ok").html(
            "<i class='fas fa-store mr-1 text-success'></i><span><b>" + tipoNom + "</b> (Recoge en: <b>" + tNom + "</b>) · Solo Teléfono, Nombre y Pago Virtual</span>"
        );
        return;
    }

    $("#filaDireccionEntrega").show();
    $("#btnAbrirModalMapa").show();

    if (clienteUbicado) {
        $("#bloqueoMenuCliente").fadeOut(250);
        var tNom = clienteActual.nombreTienda || (idTiendaSeleccionada() ? $("#tiendaSelect option:selected").text().trim() : "tienda sin seleccionar");
        var coordsTxt = (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001) ? " (" + clienteActual.latitud.toFixed(4) + ", " + clienteActual.longitud.toFixed(4) + ")" : "";

        if (contingenciaTiendaForzada && tiendaCoberturaCliente) {
            var tDespacho = $("#tiendaSelect option:selected").text().replace(/\[.*?\]/g, "").trim();
            $("#badgeEstadoUbicacion").removeClass("badge-ubicacion-pendiente badge-ubicacion-ok").addClass("badge-warning text-dark font-weight-bold").html(
                "<i class='fas fa-exclamation-triangle mr-1 text-danger'></i><span>Ubicado en Mapa: <b>" + tiendaCoberturaCliente.nombre + "</b> ⚠️ (Redireccionado a: <b>" + tDespacho + "</b>)</span>"
            );
        } else if (clienteActual.fueraDeZonaPermitida) {
            var tDespachoFuera = idTiendaSeleccionada() ? $("#tiendaSelect option:selected").text().replace(/\[.*?\]/g, "").trim() : tNom;
            $("#badgeEstadoUbicacion").removeClass("badge-ubicacion-pendiente badge-ubicacion-ok").addClass("badge-warning text-dark font-weight-bold").html(
                "<i class='fas fa-map-pin mr-1 text-danger'></i><span>Fuera de Polígono (Área Permitida) · Tienda: <b>" + tDespachoFuera + "</b>" + coordsTxt + "</span>"
            );
        } else {
            var tOficial = (tiendaCoberturaCliente && tiendaCoberturaCliente.nombre) ? tiendaCoberturaCliente.nombre : tNom;
            $("#badgeEstadoUbicacion").removeClass("badge-ubicacion-pendiente badge-warning font-weight-bold").addClass("badge-ubicacion-ok").html(
                "<i class='fas fa-check-circle mr-1 text-success'></i><span>Ubicado en Mapa: <b>" + tOficial + "</b>" + coordsTxt + "</span>"
            );
        }
        $("#btnAbrirModalMapa").removeClass("btn-pulsing-map btn-danger").addClass("btn-outline-primary").html("<i class='fas fa-map-marker-alt mr-1'></i> Reubicar / Ver Mapa");
        if (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001) {
            $("#infoCoordenadasCliente").show();
            $("#txtCoordsClienteResumen").text("Lat: " + clienteActual.latitud.toFixed(6) + ", Lng: " + clienteActual.longitud.toFixed(6));
        } else {
            $("#infoCoordenadasCliente").hide();
        }
    } else {
        $("#bloqueoMenuCliente").fadeIn(250);
        $("#badgeEstadoUbicacion").removeClass("badge-ubicacion-ok").addClass("badge-ubicacion-pendiente").html(
            "<i class='fas fa-exclamation-triangle mr-1 text-warning'></i><span>Cliente no ubicado en mapa (Requerido para tomar pedido)</span>"
        );
        $("#btnAbrirModalMapa").removeClass("btn-outline-primary").addClass("btn-danger btn-pulsing-map").html("<i class='fas fa-map-marked-alt mr-1'></i> Ubicar en Mapa / Validar Cobertura");
        $("#infoCoordenadasCliente").hide();
    }
}

function cargarMunicipiosParametricos() {
    $.getJSON("CRUDMunicipio?idoperacion=5", function (data) {
        if (!Array.isArray(data) || data.length === 0) return;
        var selPrincipal = $("#cliMunicipio").val() || (clienteActual ? clienteActual.municipio : "Medellin") || "Medellin";
        var selMapa = $("#mapaBusqMunicipio").val() || selPrincipal;

        var $combos = $("#cliMunicipio, #mapaBusqMunicipio");
        $combos.empty();
        $.each(data, function (i, m) {
            if (!m || !m.nombre) return;
            var opt = $("<option></option>").val(m.nombre).text(m.nombre);
            if (m.idmunicipio) {
                opt.attr("data-idmunicipio", m.idmunicipio);
            }
            $combos.append(opt);
        });

        asignarMunicipioSelect("#cliMunicipio", selPrincipal);
        asignarMunicipioSelect("#mapaBusqMunicipio", selMapa);
    });
}

function asignarMunicipioSelect(selector, mun) {
    var $sel = $(selector);
    if (!$sel.length) return;
    var val = (mun || "Medellin").trim();
    var norm = val.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
    var encontrado = "";
    $sel.find("option").each(function () {
        var optVal = $(this).val();
        var optNorm = optVal.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
        if (optNorm === norm) {
            encontrado = optVal;
            return false;
        }
        if ((norm === "san antonio de prado" || norm === "san antonio prado") &&
            (optNorm === "san antonio de prado" || optNorm === "san antonio prado")) {
            encontrado = optVal;
            return false;
        }
    });
    if (encontrado) {
        $sel.val(encontrado);
    } else {
        $sel.val(val);
        if (!$sel.val()) {
            $sel.find("option").each(function () {
                var optNorm = $(this).val().toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
                if (optNorm === "medellin") {
                    $sel.val($(this).val());
                    return false;
                }
            });
        }
    }
}

/* =========================================================================
   NOMENCLATURAS DE DIRECCIÓN (CALLE, CARRERA, AVENIDA, DIAGONAL...)
   ========================================================================= */
function cargarNomenclaturasDireccion() {
    $.getJSON("GetNomenclaturasDireccion", function (data) {
        if (!Array.isArray(data)) return;
        listaNomenclaturasDir = data;
        var $sel = $("#cliNomenclatura");
        if (!$sel.length) return;
        var valActual = $sel.val() || "";
        $sel.empty().append($("<option></option>").val("").attr("data-id", "0").text("-- Vía --"));
        $.each(data, function (i, n) {
            if (!n || !n.nomenclatura) return;
            $sel.append(
                $("<option></option>")
                    .val(n.nomenclatura)
                    .attr("data-id", n.idnomenclatura || 0)
                    .text(n.nomenclatura)
            );
        });
        if (valActual) {
            seleccionarNomenclaturaPorValor(valActual);
        } else if (clienteActual && (clienteActual.nomenclatura || clienteActual.idnomenclatura)) {
            cargarDatosNomenclaturaCliente(clienteActual);
        }
        aplicarModoNomenclaturaUI();
    });
}

function seleccionarNomenclaturaPorValor(nombreNom, idNom) {
    var $sel = $("#cliNomenclatura");
    if (!$sel.length) return false;
    var targetNom = (nombreNom || "").trim().toUpperCase();
    var targetId = parseInt(idNom) || 0;
    var matchedVal = "";
    $sel.find("option").each(function () {
        var optVal = ($(this).val() || "").trim();
        var optId = parseInt($(this).attr("data-id")) || 0;
        if (targetId > 0 && optId === targetId) {
            matchedVal = optVal;
            return false;
        }
        if (targetNom && optVal.toUpperCase() === targetNom) {
            matchedVal = optVal;
            return false;
        }
    });
    $sel.val(matchedVal);
    return matchedVal !== "";
}

function aplicarModoNomenclaturaUI() {
    var activo = $("#chkModoDirNomenclatura").is(":checked");
    if (activo) {
        $("#boxDirNomenclatura").show();
        $("#cliDireccion")
            .prop("readonly", true)
            .addClass("bg-light")
            .attr("placeholder", "Dirección armada automáticamente desde las casillas");
        $("#lblHintModoDir").text("(desmarcar = texto libre)");
    } else {
        $("#boxDirNomenclatura").hide();
        $("#cliDireccion")
            .prop("readonly", false)
            .removeClass("bg-light")
            .attr("placeholder", "Escriba dirección completa libre (ej: Urb. Los Pinos Apto 301)");
        $("#lblHintModoDir").text("(texto libre activo · marcar = casillas)");
    }
}

function limpiarCamposNomenclaturaUI() {
    $("#cliNomenclatura").val("");
    $("#cliNumNomen1, #cliNumNomen2, #cliNumNomen3").val("");
    clienteActual.idnomenclatura = 0;
    clienteActual.nomenclatura = "";
    clienteActual.numnomenclatura1 = "";
    clienteActual.numnomenclatura2 = "";
    clienteActual.num3 = "";
}

function construirTextoNomenclaturaActual() {
    var via = ($("#cliNomenclatura").val() || "").trim();
    var n1 = ($("#cliNumNomen1").val() || "").trim();
    var n2 = ($("#cliNumNomen2").val() || "").trim();
    var n3 = ($("#cliNumNomen3").val() || "").trim();
    if (!via && !n1 && !n2 && !n3) {
        return "";
    }
    var texto = via;
    if (n1) texto += (texto ? " " : "") + n1;
    if (n2) texto += " # " + n2;
    if (n3) texto += " - " + n3;
    return texto.trim();
}

function construirDireccionDesdeNomenclatura() {
    var texto = construirTextoNomenclaturaActual();
    if (!texto) {
        return;
    }
    $("#cliDireccion").val(texto);
}

function verificarRevalidacionPorCambioDireccion() {
    if (obtenerTipoPedidoActual() !== 1) return;
    var dirActual = ($("#cliDireccion").val() || "").trim();
    var munActual = ($("#cliMunicipio").val() || "").trim().toLowerCase();
    var dirBase = (direccionUltimaUbicada || "").trim();
    var munBase = (municipioUltimoUbicado || "").trim().toLowerCase();
    if (dirActual === dirBase && munActual === munBase) {
        return;
    }
    if (clienteUbicado || (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001)) {
        clienteUbicado = false;
        clienteActual.latitud = 0.0;
        clienteActual.longitud = 0.0;
        coberturaTemporal = null;
        clienteActual.fueraDeZonaPermitida = false;
        tiendaCoberturaCliente = null;
        contingenciaTiendaForzada = false;
        actualizarEstadoUbicacionUI();
    }
}

function cargarDatosNomenclaturaCliente(cli) {
    var nom = (cli && cli.nomenclatura) ? String(cli.nomenclatura).trim() : "";
    var idNom = (cli && cli.idnomenclatura) ? (parseInt(cli.idnomenclatura) || 0) : 0;
    var n1 = (cli && cli.numnomenclatura1) ? String(cli.numnomenclatura1).trim() : "";
    var n2 = (cli && cli.numnomenclatura2) ? String(cli.numnomenclatura2).trim() : "";
    var n3 = (cli && cli.num3) ? String(cli.num3).trim() : "";

    clienteActual.idnomenclatura = idNom;
    clienteActual.nomenclatura = nom;
    clienteActual.numnomenclatura1 = n1;
    clienteActual.numnomenclatura2 = n2;
    clienteActual.num3 = n3;

    var nomCompleta = Boolean(nom && n1 && n2 && n3);
    if (nomCompleta && seleccionarNomenclaturaPorValor(nom, idNom)) {
        $("#chkModoDirNomenclatura").prop("checked", true);
        $("#cliNumNomen1").val(n1);
        $("#cliNumNomen2").val(n2);
        $("#cliNumNomen3").val(n3);
        construirDireccionDesdeNomenclatura();
    } else {
        $("#cliNomenclatura").val("");
        $("#cliNumNomen1").val("");
        $("#cliNumNomen2").val("");
        $("#cliNumNomen3").val("");
        var dirTxt = (cli && cli.direccion) ? String(cli.direccion).trim() : "";
        $("#chkModoDirNomenclatura").prop("checked", dirTxt === "");
    }
    aplicarModoNomenclaturaUI();
}

/* =========================================================================
   ZONAS DE COBERTURA EN MAPA (COLORES OFICIALES + LÍMITES + ÁREA PERMITIDA)
   ========================================================================= */
function coordenadasEnAreaDeServicioMapa(lat, lng) {
    var la = Number(lat);
    var ln = Number(lng);
    if (!isFinite(la) || !isFinite(ln)) return false;
    return la >= 5.9 && la <= 6.6 && ln >= -75.9 && ln <= -75.2;
}

function obtenerColorZonaMapa(nombre) {
    if (!nombre) return [65, 105, 225, 0.35];
    var n = String(nombre).toLowerCase().trim();
    if (n.indexOf("zonaroja") !== -1) return [220, 53, 69, 0.12];
    if (n.indexOf("bello") !== -1 || n.indexOf("cabaña") !== -1 || n.indexOf("cabana") !== -1) return [249, 168, 37, 0.35];
    if (n.indexOf("niquia") !== -1 || n.indexOf("niquía") !== -1) return [2, 136, 209, 0.35];
    if (n.indexOf("calasanz") !== -1) return [0, 96, 100, 0.35];
    if (n.indexOf("mota") !== -1) return [2, 136, 209, 0.35];
    if (n.indexOf("america") !== -1 || n.indexOf("américa") !== -1) return [230, 81, 0, 0.35];
    if (n.indexOf("envigado") !== -1) return [129, 119, 23, 0.35];
    if (n.indexOf("pilarica") !== -1) return [156, 39, 176, 0.35];
    if (n.indexOf("san antonio") !== -1 || n.indexOf("san_antonio") !== -1) return [26, 35, 126, 0.35];
    if (n.indexOf("itagui") !== -1 || n.indexOf("itaguí") !== -1) return [255, 82, 82, 0.35];
    if (n.indexOf("piloto") !== -1) return [57, 73, 171, 0.35];
    if (n.indexOf("manrique") !== -1) return [165, 39, 20, 0.35];
    if (n.indexOf("poblado") !== -1) return [159, 5, 63, 0.35];
    return [65, 105, 225, 0.35];
}

function rgbArrayAHex(col) {
    var r = Math.max(0, Math.min(255, parseInt(col[0], 10) || 0));
    var g = Math.max(0, Math.min(255, parseInt(col[1], 10) || 0));
    var b = Math.max(0, Math.min(255, parseInt(col[2], 10) || 0));
    return "#" + ((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1);
}

function pintarPoligonosZonasEnMapa() {
    if (!leafletMap || !zonasLayerGroup) return;
    zonasLayerGroup.clearLayers();

    function renderizarLeyendaZonas(zonasMap) {
        var $ley = $("#mapaLeyendaZonas");
        if (!$ley.length) return;
        $ley.empty();
        var keys = Object.keys(zonasMap);
        if (keys.length === 0) {
            $ley.hide();
            return;
        }
        keys.sort();
        $.each(keys, function (_, nom) {
            var hex = zonasMap[nom];
            $ley.append(
                "<span class='leyenda-zona-item'><span class='leyenda-zona-color' style='background:" + hex + ";'></span>" + nom + "</span>"
            );
        });
        $ley.show();
    }

    function aplicarDatosLocalesPoligonos(arr) {
        if (!Array.isArray(arr) || !zonasLayerGroup) return;
        var zonasLey = {};
        $.each(arr, function (_, z) {
            if (!z || !Array.isArray(z.coordinates) || z.coordinates.length < 3) return;
            var idZ = String(z.id || "Zona");
            var nombreBonito = idZ.replace(/_id$/i, "").replace(/_/g, " ").replace(/\b\w/g, function (c) { return c.toUpperCase(); });
            var esZonaRoja = (idZ.toLowerCase().indexOf("zonaroja") !== -1);
            var col = (Array.isArray(z.color) && !esZonaRoja && z.color[3] > 0) ? z.color : obtenerColorZonaMapa(idZ);
            var hex = esZonaRoja ? "#dc3545" : rgbArrayAHex(col);
            var latLngs = $.map(z.coordinates, function (pt) {
                if (!Array.isArray(pt) || pt.length < 2) return null;
                return [[pt[1], pt[0]]];
            });
            if (latLngs.length >= 3) {
                var poly = L.polygon(latLngs, {
                    color: hex,
                    weight: esZonaRoja ? 2 : 1.8,
                    opacity: 0.92,
                    dashArray: esZonaRoja ? "5, 5" : null,
                    fillColor: hex,
                    fillOpacity: esZonaRoja ? 0.08 : (col[3] !== undefined ? col[3] : 0.35),
                    interactive: false
                });
                poly.addTo(zonasLayerGroup);
                if (!esZonaRoja) {
                    zonasLey[nombreBonito] = hex;
                }
            }
        });
        renderizarLeyendaZonas(zonasLey);
    }

    function aplicarGeoJsonPoligonos(geojson) {
        if (!geojson || !Array.isArray(geojson.features) || !zonasLayerGroup) return;
        var zonasLey = {};
        L.geoJSON(geojson, {
            interactive: false,
            style: function (feature) {
                var nombre = (feature && feature.properties && feature.properties.nombre) ? feature.properties.nombre : "";
                var col = obtenerColorZonaMapa(nombre);
                var hex = rgbArrayAHex(col);
                if (nombre) zonasLey[nombre] = hex;
                return {
                    color: hex,
                    weight: 1.8,
                    opacity: 0.95,
                    fillColor: hex,
                    fillOpacity: (col[3] !== undefined ? col[3] : 0.35)
                };
            }
        }).addTo(zonasLayerGroup);
        renderizarLeyendaZonas(zonasLey);
    }

    if (cachePoligonosZonas) {
        if (cachePoligonosZonas.tipo === "geojson") aplicarGeoJsonPoligonos(cachePoligonosZonas.data);
        else aplicarDatosLocalesPoligonos(cachePoligonosZonas.data);
        return;
    }

    var arcgisGeoUrl = "https://services1.arcgis.com/PezsEKOq8AU6Mcbj/arcgis/rest/services/zonas/FeatureServer/0/query?where=1%3D1&outFields=nombre&returnGeometry=true&outSR=4326&f=geojson";
    $.ajax({
        url: arcgisGeoUrl,
        dataType: "json",
        timeout: 4500,
        success: function (geojson) {
            if (geojson && Array.isArray(geojson.features) && geojson.features.length > 0) {
                cachePoligonosZonas = { tipo: "geojson", data: geojson };
                aplicarGeoJsonPoligonos(geojson);
            } else {
                cargarPoligonosFallbackLocal();
            }
        },
        error: function () {
            cargarPoligonosFallbackLocal();
        }
    });

    function cargarPoligonosFallbackLocal() {
        $.getJSON("poligonos2.json", function (arr) {
            if (Array.isArray(arr) && arr.length > 0) {
                cachePoligonosZonas = { tipo: "local", data: arr };
                aplicarDatosLocalesPoligonos(arr);
            }
        });
    }
}

function pintarTiendasEnMapa() {
    if (!leafletMap || !tiendasLayerGroup) return;

    function dibujar(lista) {
        tiendasLayerGroup.clearLayers();
        $.each(lista, function (_, t) {
            if (!t || !t.coordinates || typeof t.coordinates.lat !== "number" || typeof t.coordinates.lng !== "number") return;
            var nom = t.title || t.zona || "Tienda";
            var col = obtenerColorZonaMapa(nom);
            var hex = rgbArrayAHex(col);
            var iconHtml = "<div style='width:22px;height:22px;border-radius:50%;background:" + hex + ";border:2px solid #fff;box-shadow:0 1px 4px rgba(0,0,0,0.45);display:flex;align-items:center;justify-content:center;color:#fff;font-size:10px;font-weight:bold;'><i class=\"fas fa-store\"></i></div>";
            var markerIcon = L.divIcon({
                className: "pa-store-pin",
                html: iconHtml,
                iconSize: [22, 22],
                iconAnchor: [11, 11]
            });
            L.marker([t.coordinates.lat, t.coordinates.lng], {
                icon: markerIcon,
                interactive: true,
                keyboard: false
            }).bindTooltip("Tienda: " + nom, { direction: "top", offset: [0, -8] }).addTo(tiendasLayerGroup);
        });
    }

    if (tiendasMapaPuntos && tiendasMapaPuntos.length > 0) {
        dibujar(tiendasMapaPuntos);
        return;
    }
    $.getJSON("tiendas.json", function (lista) {
        if (Array.isArray(lista)) {
            tiendasMapaPuntos = lista;
            dibujar(lista);
        }
    });
}

function buscarTiendaMasCercanaMapa(lat, lng) {
    if (!tiendasMapaPuntos || tiendasMapaPuntos.length === 0) return null;
    var mejor = null;
    var menorDist = Infinity;
    $.each(tiendasMapaPuntos, function (_, t) {
        if (!t || !t.coordinates) return;
        var dLat = (lat - t.coordinates.lat) * 111.0;
        var dLng = (lng - t.coordinates.lng) * 111.0 * Math.cos(lat * Math.PI / 180.0);
        var distKm = Math.sqrt(dLat * dLat + dLng * dLng);
        if (distKm < menorDist) {
            menorDist = distKm;
            mejor = { nombre: t.title || t.zona || "", distanciaKm: distKm };
        }
    });
    return mejor;
}

function poblarSelectTiendaManualMapa(nombreSugerido) {
    var $selMapa = $("#mapaSelectTiendaManual");
    if (!$selMapa.length) return;
    var valPrev = $selMapa.val();
    $selMapa.empty();
    $("#tiendaSelect option").each(function () {
        $selMapa.append($("<option></option>").val($(this).val()).text($(this).text()));
    });

    if (nombreSugerido) {
        var nomBusq = nombreSugerido.trim().toUpperCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
        var idEncontrado = "";
        $selMapa.find("option").each(function () {
            var optVal = $(this).val();
            if (!optVal) return;
            var optTxt = $(this).text().replace(/\[.*?\]/g, "").trim().toUpperCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
            if (optTxt === nomBusq || optTxt.indexOf(nomBusq) !== -1 || nomBusq.indexOf(optTxt) !== -1) {
                idEncontrado = optVal;
                return false;
            }
        });
        if (idEncontrado) {
            $selMapa.val(idEncontrado);
            return;
        }
    }

    var idMain = $("#tiendaSelect").val();
    if (idMain) {
        $selMapa.val(idMain);
    } else if (valPrev) {
        $selMapa.val(valPrev);
    }
}

function actualizarHabilitadoBotonConfirmarMapa() {
    if (!coberturaTemporal || !coberturaTemporal.latitud || Math.abs(coberturaTemporal.latitud) < 0.001) {
        $("#btnConfirmarUbicacionMapa").prop("disabled", true);
        return;
    }
    var idTiendaCob = coberturaTemporal.idtienda || coberturaTemporal.idTienda || 0;
    if (idTiendaCob > 0) {
        $("#btnConfirmarUbicacionMapa").prop("disabled", false);
        return;
    }
    if (coordenadasEnAreaDeServicioMapa(coberturaTemporal.latitud, coberturaTemporal.longitud)) {
        var idSelManual = parseInt($("#mapaSelectTiendaManual").val()) || 0;
        $("#btnConfirmarUbicacionMapa").prop("disabled", idSelManual <= 0);
    } else {
        $("#btnConfirmarUbicacionMapa").prop("disabled", true);
    }
}

function abrirModalMapa() {
    if ($("#chkModoDirNomenclatura").is(":checked")) {
        construirDireccionDesdeNomenclatura();
    }
    var dir = $("#cliDireccion").val().trim();
    var mun = $("#cliMunicipio").val();
    var barrio = $("#cliZona").val().trim();

    $("#mapaBusqDireccion").val(dir);
    asignarMunicipioSelect("#mapaBusqMunicipio", mun || "Medellin");
    $("#mapaBusqBarrio").val(barrio);

    $("#modalMapaCliente").modal("show");
    inicializarMapaLeaflet();

    var initLat = (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001) ? clienteActual.latitud : 6.25184;
    var initLng = (clienteActual.longitud && Math.abs(clienteActual.longitud) > 0.001) ? clienteActual.longitud : -75.56359;
    colocarMarcadorMapa(initLat, initLng);
    if (leafletMap) {
        leafletMap.setView([initLat, initLng], (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001) ? 16 : 13);
    }

    if (dir && dir.length >= 4) {
        ejecutarGeocodificacionMapa(dir, mun, barrio);
    }
}

function colocarMarcadorMapa(lat, lng) {
    if (!leafletMap) return;
    if (leafletMarker) {
        leafletMarker.setLatLng([lat, lng]);
    } else {
        leafletMarker = L.marker([lat, lng], { draggable: true, zIndexOffset: 1000 }).addTo(leafletMap);
        leafletMarker.on("dragend", function () {
            var newPos = leafletMarker.getLatLng();
            $("#txtCoordsEnVivo").text("Ajustado a Lat: " + newPos.lat.toFixed(6) + ", Lng: " + newPos.lng.toFixed(6));
            var dirActual = $("#mapaBusqDireccion").val().trim();
            var munActual = $("#mapaBusqMunicipio").val();
            var barActual = $("#mapaBusqBarrio").val().trim();
            ejecutarGeocodificacionMapa(dirActual, munActual, barActual, newPos.lat, newPos.lng);
        });
    }
    if (leafletMarker.setZIndexOffset) {
        leafletMarker.setZIndexOffset(1000);
    }
}

function inicializarMapaLeaflet() {
    if (leafletMap !== null) {
        setTimeout(function () {
            leafletMap.invalidateSize();
        }, 300);
        return;
    }

    var centerLat = (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001) ? clienteActual.latitud : 6.25184;
    var centerLng = (clienteActual.longitud && Math.abs(clienteActual.longitud) > 0.001) ? clienteActual.longitud : -75.56359;

    var capaCalles = L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; OpenStreetMap'
    });
    var capaSatelite = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
        maxZoom: 19,
        attribution: 'Tiles &copy; Esri'
    });

    leafletMap = L.map('mapaLeaflet', {
        center: [centerLat, centerLng],
        zoom: 13,
        layers: [capaCalles]
    });

    L.control.layers({
        "Mapa Calles": capaCalles,
        "Vista Satélite": capaSatelite
    }, null, { position: "topright" }).addTo(leafletMap);

    zonasLayerGroup = L.layerGroup().addTo(leafletMap);
    tiendasLayerGroup = L.layerGroup().addTo(leafletMap);

    pintarPoligonosZonasEnMapa();
    pintarTiendasEnMapa();
    colocarMarcadorMapa(centerLat, centerLng);

    // Permitir clic en el mapa para mover el pin directamente a la posición deseada
    leafletMap.on('click', function (e) {
        var clickLat = e.latlng.lat;
        var clickLng = e.latlng.lng;
        colocarMarcadorMapa(clickLat, clickLng);
        $("#txtCoordsEnVivo").text("Ajustado a Lat: " + clickLat.toFixed(6) + ", Lng: " + clickLng.toFixed(6));
        var dirActual = $("#mapaBusqDireccion").val().trim();
        var munActual = $("#mapaBusqMunicipio").val();
        var barActual = $("#mapaBusqBarrio").val().trim();
        ejecutarGeocodificacionMapa(dirActual, munActual, barActual, clickLat, clickLng);
    });

    $('#modalMapaCliente').on('shown.bs.modal', function () {
        if (leafletMap) {
            leafletMap.invalidateSize();
        }
    });
}

function ejecutarGeocodificacionMapa(dir, mun, barrio, lat, lng) {
    dir = (dir !== undefined ? dir : $("#mapaBusqDireccion").val()).trim();
    mun = mun || $("#mapaBusqMunicipio").val() || "Medellin";
    barrio = (barrio !== undefined ? barrio : $("#mapaBusqBarrio").val()).trim();

    var tieneCoordsManuales = (lat && lng && Math.abs(lat) > 0.001 && Math.abs(lng) > 0.001);
    if (!tieneCoordsManuales && (!dir || dir.length < 3)) {
        alert("Por favor ingrese una dirección para ubicar en el mapa, o haga clic directo sobre el mapa para posicionar el marcador.");
        $("#mapaBusqDireccion").focus();
        return;
    }

    $("#mapaLoaderOverlay").css("display", "flex");
    $("#btnConfirmarUbicacionMapa").prop("disabled", true);
    $("#boxTiendaManualFueraZona").hide();

    var reqPayload = {
        direccion: dir || "Ubicación manual en mapa",
        municipio: mun,
        barrio: barrio,
        idcliente: clienteActual.idcliente || 0,
        canal: "POS"
    };
    if (tieneCoordsManuales) {
        reqPayload.latitud = lat;
        reqPayload.longitud = lng;
    }

    $.ajax({
        type: "POST",
        url: "ValidacionCobertura",
        contentType: "application/json;charset=UTF-8",
        data: JSON.stringify(reqPayload),
        success: function (resp) {
            $("#mapaLoaderOverlay").hide();

            if (!resp || !resp.latitud || Math.abs(resp.latitud) < 0.001) {
                inicializarMapaLeaflet();
                var fallbackLat = (clienteActual.latitud && Math.abs(clienteActual.latitud) > 0.001) ? clienteActual.latitud : 6.25184;
                var fallbackLng = (clienteActual.longitud && Math.abs(clienteActual.longitud) > 0.001) ? clienteActual.longitud : -75.56359;
                colocarMarcadorMapa(fallbackLat, fallbackLng);
                $("#panelResultadoCobertura").removeClass("alert-success alert-info").addClass("alert-warning").show();
                $("#txtResTiendaCobertura").html("<i class='fas fa-exclamation-triangle text-danger mr-1'></i>Dirección No Encontrada Automáticamente");
                $("#badgeEstadoTienda").text("UBICAR EN MAPA").removeClass("badge-success badge-danger").addClass("badge-warning text-dark");
                $("#txtResCoordenadas").text("Lat: 0.000000, Lng: 0.000000");
                $("#txtResDireccionEstandarizada").text("Haga clic directo en el mapa o arrastre el pin rojo hasta la ubicación del cliente para continuar.");
                $("#txtResMensajeServidor").text(resp ? (resp.resultado || "") : "");
                coberturaTemporal = null;
                return;
            }

            coberturaTemporal = resp;
            var cLat = resp.latitud;
            var cLng = resp.longitud;

            inicializarMapaLeaflet();
            colocarMarcadorMapa(cLat, cLng);

            if (tieneCoordsManuales) {
                leafletMap.panTo([cLat, cLng]);
            } else {
                leafletMap.setView([cLat, cLng], 16);
            }
            setTimeout(function () {
                if (leafletMap) leafletMap.invalidateSize();
            }, 250);

            var idTiendaResp = resp.idtienda || resp.idTienda || 0;
            var tieneCoberturaTienda = idTiendaResp > 0;
            var enAreaPermitida = coordenadasEnAreaDeServicioMapa(cLat, cLng);

            if (tieneCoberturaTienda) {
                $("#panelResultadoCobertura").removeClass("alert-warning alert-info").addClass("alert-success").show();
                var tiendaNom = resp.infoAdicional || "Tienda Asignada";
                $("#txtResTiendaCobertura").html("<i class='fas fa-store mr-1 text-success'></i>Tienda Asignada: <b>" + tiendaNom + "</b>");
                var estadoT = resp.estadoTienda || "DISPONIBLE";
                $("#badgeEstadoTienda").text(estadoT).removeClass("badge-danger badge-warning text-dark").addClass("badge-success");
                $("#txtResCoordenadas").text("Lat: " + cLat.toFixed(6) + ", Lng: " + cLng.toFixed(6));
                $("#txtResDireccionEstandarizada").text("Dirección estandarizada: " + (resp.direccionCorregida || resp.direccion || dir));
                $("#txtResMensajeServidor").text(resp.resultado || "");
                $("#boxTiendaManualFueraZona").hide();
                $("#btnConfirmarUbicacionMapa").prop("disabled", false);
            } else if (enAreaPermitida) {
                $("#panelResultadoCobertura").removeClass("alert-success alert-info").addClass("alert-warning").show();
                $("#txtResTiendaCobertura").html("<i class='fas fa-exclamation-triangle text-warning mr-1'></i>Punto Fuera de Polígono (Dentro del Área Metropolitana Permitida)");
                $("#badgeEstadoTienda").text("FUERA DE ZONA · PERMITIDO").removeClass("badge-success badge-danger").addClass("badge-warning text-dark");
                $("#txtResCoordenadas").text("Lat: " + cLat.toFixed(6) + ", Lng: " + cLng.toFixed(6));
                $("#txtResDireccionEstandarizada").text("Dirección ubicada: " + (resp.direccionCorregida || resp.direccion || dir || "Pin manual en mapa"));
                $("#txtResMensajeServidor").text("El punto está fuera del límite exacto de los polígonos, pero puedes seleccionar la tienda más cercana para continuar con el pedido.");

                var cercana = buscarTiendaMasCercanaMapa(cLat, cLng);
                poblarSelectTiendaManualMapa(cercana ? cercana.nombre : "");
                if (cercana) {
                    $("#txtSugerenciaTiendaCercana").html(
                        "<i class='fas fa-route text-primary mr-1'></i>Tienda más cercana de referencia: <b>" + cercana.nombre + "</b> (~" + cercana.distanciaKm.toFixed(1) + " km en línea recta). Puedes cambiarla si corresponde a otra sede."
                    );
                } else {
                    $("#txtSugerenciaTiendaCercana").text("Seleccione la tienda que atenderá este pedido.");
                }
                $("#boxTiendaManualFueraZona").slideDown(150);
                actualizarHabilitadoBotonConfirmarMapa();
            } else {
                $("#panelResultadoCobertura").removeClass("alert-success alert-info").addClass("alert-warning").show();
                $("#txtResTiendaCobertura").html("<i class='fas fa-exclamation-triangle text-danger mr-1'></i>Punto Fuera del Área Metropolitana Permitida");
                $("#badgeEstadoTienda").text("FUERA DE ÁREA").removeClass("badge-success badge-warning text-dark").addClass("badge-danger");
                $("#txtResCoordenadas").text("Lat: " + cLat.toFixed(6) + ", Lng: " + cLng.toFixed(6));
                $("#txtResDireccionEstandarizada").text("El punto seleccionado está fuera del área de servicio (Valle de Aburrá). Ajuste el pin en el mapa.");
                $("#txtResMensajeServidor").text(resp.resultado || "Fuera del área de servicio");
                $("#boxTiendaManualFueraZona").hide();
                $("#btnConfirmarUbicacionMapa").prop("disabled", true);
            }
        },
        error: function (xhr) {
            $("#mapaLoaderOverlay").hide();
            alert("Error consultando el servicio de cobertura: " + (xhr.responseText || "Error de red"));
        }
    });
}

function confirmarUbicacionDesdeMapa() {
    if (!coberturaTemporal || !coberturaTemporal.latitud) {
        alert("Debe validar la cobertura en el mapa antes de confirmar.");
        return;
    }

    var idTiendaCob = coberturaTemporal.idtienda || coberturaTemporal.idTienda || 0;
    var idTiendaManual = 0;
    var nomTiendaManual = "";

    if (!(idTiendaCob > 0)) {
        if (!coordenadasEnAreaDeServicioMapa(coberturaTemporal.latitud, coberturaTemporal.longitud)) {
            alert("El punto está fuera del área de servicio permitida. Mueva el marcador al área metropolitana.");
            return;
        }
        idTiendaManual = parseInt($("#mapaSelectTiendaManual").val()) || 0;
        if (idTiendaManual <= 0) {
            alert("Seleccione la tienda que despachará este pedido fuera de polígono.");
            $("#mapaSelectTiendaManual").focus();
            return;
        }
        nomTiendaManual = $("#mapaSelectTiendaManual option:selected").text().replace(/\[.*?\]/g, "").trim();
    }

    var dirBusqVal = $("#mapaBusqDireccion").val().trim();
    var dirFormNom = $("#chkModoDirNomenclatura").is(":checked") ? construirTextoNomenclaturaActual() : "";
    var dirFinal = (dirBusqVal && dirBusqVal !== "Ubicación manual en mapa")
        ? dirBusqVal
        : (dirFormNom || coberturaTemporal.direccionCorregida || coberturaTemporal.direccion || $("#cliDireccion").val().trim());

    clienteUbicado = true;
    clienteActual.latitud = coberturaTemporal.latitud;
    clienteActual.longitud = coberturaTemporal.longitud;
    if (dirFinal) {
        if ($("#chkModoDirNomenclatura").is(":checked")
                && dirFormNom
                && dirFinal.trim().toLowerCase() !== dirFormNom.trim().toLowerCase()) {
            limpiarCamposNomenclaturaUI();
            $("#chkModoDirNomenclatura").prop("checked", false);
            aplicarModoNomenclaturaUI();
        }
        clienteActual.direccion = dirFinal;
        $("#cliDireccion").val(dirFinal);
    }
    clienteActual.municipio = coberturaTemporal.municipioCorregido || $("#mapaBusqMunicipio").val();
    clienteActual.zona = coberturaTemporal.barrio || $("#mapaBusqBarrio").val().trim();

    asignarMunicipioSelect("#cliMunicipio", clienteActual.municipio);
    $("#cliZona").val(clienteActual.zona);
    sincronizarCamposNomenclaturaEnEstado();
    direccionUltimaUbicada = (clienteActual.direccion || "").trim();
    municipioUltimoUbicado = (clienteActual.municipio || "").trim();

    // Persistir la nueva dirección y coordenadas en la base de datos si el cliente ya existe
    if (clienteActual.idcliente && clienteActual.idcliente > 0) {
        $.ajax({
            url: "ActualizarClienteDireccion",
            type: "POST",
            data: {
                idcliente: clienteActual.idcliente,
                direccion: clienteActual.direccion,
                municipio: clienteActual.municipio,
                zona: clienteActual.zona || "",
                latitud: clienteActual.latitud,
                longitud: clienteActual.longitud,
                observacion: $("#cliObservacion").val() || clienteActual.observacion || "",
                idnomenclatura: clienteActual.idnomenclatura || 0,
                numnomenclatura1: clienteActual.numnomenclatura1 || "",
                numnomenclatura2: clienteActual.numnomenclatura2 || "",
                num3: clienteActual.num3 || ""
            },
            success: function (res) {
                console.log("[Mapa] Dirección y coordenadas persistidas en BD para cliente " + clienteActual.idcliente, res);
            },
            error: function (err) {
                console.warn("[Mapa] No se pudo persistir dirección en BD:", err);
            }
        });
    }

    if (idTiendaCob > 0) {
        clienteActual.fueraDeZonaPermitida = false;
        clienteActual.nombreTienda = coberturaTemporal.infoAdicional || "";
        sincronizarTiendaConCobertura(coberturaTemporal.infoAdicional, idTiendaCob);
    } else {
        clienteActual.fueraDeZonaPermitida = true;
        clienteActual.nombreTienda = nomTiendaManual;
        tiendaCoberturaCliente = null;
        contingenciaTiendaForzada = false;
        $("#tiendaSelect").val(idTiendaManual);
        verificarTiendaPiloto();
        consultarTiempoTienda(idTiendaManual);
        actualizarCatalogoPorTienda();
    }

    actualizarResumenClienteComanda();
    actualizarEstadoUbicacionUI();

    $("#modalMapaCliente").modal("hide");

    if (draftLineas.length > 0) {
        cotizarEnVivo();
    }
}

function sincronizarCamposNomenclaturaEnEstado() {
    if ($("#chkModoDirNomenclatura").is(":checked")) {
        var $optVia = $("#cliNomenclatura option:selected");
        clienteActual.idnomenclatura = parseInt($optVia.attr("data-id")) || 0;
        clienteActual.nomenclatura = ($optVia.val() || "").trim();
        clienteActual.numnomenclatura1 = ($("#cliNumNomen1").val() || "").trim();
        clienteActual.numnomenclatura2 = ($("#cliNumNomen2").val() || "").trim();
        clienteActual.num3 = ($("#cliNumNomen3").val() || "").trim();
    } else {
        clienteActual.idnomenclatura = 0;
        clienteActual.nomenclatura = "";
        clienteActual.numnomenclatura1 = "";
        clienteActual.numnomenclatura2 = "";
        clienteActual.num3 = "";
    }
}

// El que ya tiene el cliente guardado manda; si no tiene, queda libre para sugerirlo.
function ponerRazonSocial(valor) {
    var texto = (valor || "").trim();
    $("#cliNombreCompania").val(texto).data("escrito", texto !== "");
}

// Persona natural: nombre y apellido. A una empresa no se le adivina la razón social.
function sugerirRazonSocial() {
    var $campo = $("#cliNombreCompania");
    if (!$("#chkFacturaElectronica").is(":checked") || $campo.data("escrito")) {
        return;
    }
    var nombre = "";
    if ((parseInt($("#cliTipoPersona").val()) || 2) === 2) {
        nombre = ($("#cliNombres").val().trim() + " " + $("#cliApellidos").val().trim()).trim();
        if (nombre.toLowerCase() === "cliente mostrador") {
            nombre = "";
        }
    }
    $campo.val(nombre.substring(0, 100));
}

function sincronizarDatosCliente() {
    clienteActual.nombres = $("#cliNombres").val().trim() || "Cliente Mostrador";
    clienteActual.apellidos = $("#cliApellidos").val().trim();
    clienteActual.telefono = $("#telcelular").val().trim() || "3000000000";
    clienteActual.direccion = $("#cliDireccion").val().trim() || "Mostrador Directo";
    clienteActual.zona = $("#cliZona").val().trim();
    clienteActual.municipio = $("#cliMunicipio").val();
    clienteActual.email = $("#cliEmail").val().trim();
    clienteActual.fechanacimiento = ($("#cliFechaNacimiento").val() || "").trim();
    clienteActual.observacion = $("#cliObservacion").val().trim();
    sincronizarCamposNomenclaturaEnEstado();

    // Facturación Electrónica DIAN
    if ($("#chkFacturaElectronica").is(":checked")) {
        clienteActual.clientesiniden = "N";
        clienteActual.idtipopersona = parseInt($("#cliTipoPersona").val()) || 2;
        clienteActual.identificacion = $("#cliIdentificacion").val().trim();
        clienteActual.emailfact = $("#cliEmailFacturacion").val().trim();
        clienteActual.nombrecompania = $("#cliNombreCompania").val().trim();
    } else {
        clienteActual.clientesiniden = "S";
        clienteActual.idtipopersona = 2;
        clienteActual.identificacion = "222222222222";
        clienteActual.emailfact = "";
        clienteActual.nombrecompania = "";
    }

    actualizarResumenClienteComanda();
}

function actualizarResumenClienteComanda() {
    var nomCompleto = clienteActual.nombres + (clienteActual.apellidos ? " " + clienteActual.apellidos : "");
    $("#lblClienteComanda").text(nomCompleto);
    $("#lblTelComanda").html("<i class='fas fa-phone mr-1'></i>" + clienteActual.telefono);
    $("#lblDirComanda").html("<i class='fas fa-map-pin mr-1'></i>" + clienteActual.direccion + (clienteActual.zona ? " (" + clienteActual.zona + ")" : ""));
}

/* =========================================================================
   TIENDAS Y MENÚ POS
   ========================================================================= */
function cargarTiendas() {
    $.getJSON("api/motor/catalogo?accion=tiendas", function (data) {
        if (data && data.tiendas) {
            var $sel = $("#tiendaSelect");
            $sel.empty();
            // La tienda NO viene marcada: quien toma el pedido debe escogerla (o la
            // fija la busqueda del cliente). Asi un pedido no sale a la tienda de otro.
            $sel.append($("<option></option>").val("").text("-- Seleccione la tienda --"));
            $.each(data.tiendas, function (i, t) {
                var isPiloto = (t.idtienda === 11); // 11 = Manrique Piloto
                var label = t.nombre + (isPiloto ? " [PILOTO DIRECTO]" : "");
                $sel.append($("<option></option>").val(t.idtienda).text(label));
            });
            $sel.val("");
            verificarTiendaPiloto();
            consultarTiempoTienda(parseInt($("#tiendaSelect").val()));

            // Si el cliente ya estaba cargado con tienda de cobertura, sincronizarla
            if (clienteActual && (clienteActual.nombreTienda || tiendaCoberturaCliente)) {
                sincronizarTiendaConCobertura(clienteActual.nombreTienda || (tiendaCoberturaCliente ? tiendaCoberturaCliente.nombre : ""),
                                              tiendaCoberturaCliente ? tiendaCoberturaCliente.id : 0);
            }
        }
    });
}

function sincronizarTiendaConCobertura(nombreTienda, idTienda) {
    if (!nombreTienda && !idTienda) return false;
    var matchExacto = null;
    var matchParcial = null;
    var nomBusq = (nombreTienda || "").trim().toUpperCase();

    $("#tiendaSelect option").each(function () {
        var valId = parseInt($(this).val()) || 0;
        if (valId <= 0) return;
        var txtLimpio = $(this).text().replace(/\[.*?\]/g, "").trim().toUpperCase();

        if (idTienda && valId === parseInt(idTienda)) {
            matchExacto = $(this);
            return false;
        }
        if (nomBusq && txtLimpio === nomBusq) {
            matchExacto = $(this);
            return false;
        }
        if (nomBusq && (txtLimpio.indexOf(nomBusq) !== -1 || nomBusq.indexOf(txtLimpio) !== -1) && !matchParcial) {
            matchParcial = $(this);
        }
    });

    var $opt = matchExacto || matchParcial;
    if ($opt && $opt.length > 0) {
        var idSel = parseInt($opt.val()) || 0;
        var nombreLimpio = $opt.text().replace(/\[.*?\]/g, "").trim();

        var blqAuto = obtenerBloqueoTienda(idSel);
        if (blqAuto) {
            alert(
                "⛔ TIENDA DE COBERTURA BLOQUEADA\n\n" +
                "La tienda asignada («" + nombreLimpio + "») se encuentra temporalmente bloqueada para Contact Center.\n" +
                (blqAuto.comentario ? ("Motivo/Observación: " + blqAuto.comentario + "\n") : "") +
                "\nPor favor seleccione manualmente otra tienda habilitada antes de confirmar."
            );
            tiendaCoberturaCliente = null;
            contingenciaTiendaForzada = false;
            $("#tiendaSelect").val("");
            verificarTiendaPiloto();
            consultarTiempoTienda(0);
            actualizarCatalogoPorTienda();
            actualizarEstadoUbicacionUI();
            return false;
        }

        tiendaCoberturaCliente = {
            id: idSel,
            nombre: nombreLimpio,
            textoOpcion: $opt.text().trim()
        };
        contingenciaTiendaForzada = false;
        $("#tiendaSelect").val(idSel);
        verificarTiendaPiloto();
        consultarTiempoTienda(idSel);
        actualizarCatalogoPorTienda();
        actualizarEstadoUbicacionUI();
        return true;
    }
    return false;
}

function verificarTiendaPiloto() {
    var id = parseInt($("#tiendaSelect").val());
    if (id === 11 || id === 1) {
        $("#badgePiloto").show();
    } else {
        $("#badgePiloto").hide();
    }
}

function actualizarCatalogoPorTienda() {
    var idT = idTiendaSeleccionada();
    if (ultimoMenuIdTienda !== idT) {
        cacheProductosDetalle = {};
        cargarMenuPOS(idT);
    }
}

function alertarProductosBloqueadosEnDraft() {
    if (!bloqueadosTiendaIds || bloqueadosTiendaIds.length === 0 || !draftLineas || draftLineas.length === 0) {
        return;
    }
    var bloqueadosSet = {};
    $.each(bloqueadosTiendaIds, function (_, idB) { bloqueadosSet[idB] = true; });
    var conflictos = [];
    $.each(draftLineas, function (_, l) {
        if (bloqueadosSet[l.idproducto]) {
            var it = buscarItemMenuCatalogo(l.idproducto);
            conflictos.push((it && it.descripcion) ? it.descripcion : ("Producto #" + l.idproducto));
        }
        if (l.selecciones) {
            $.each(l.selecciones, function (__, s) {
                if (bloqueadosSet[s.idproductoOpcion]) {
                    conflictos.push(s.nombre || ("Opción #" + s.idproductoOpcion));
                }
            });
        }
    });
    if (conflictos.length > 0) {
        alert("⚠️ Atención: Al cambiar a esta tienda, los siguientes productos ya agregados a la comanda aparecen bloqueados (no disponibles en tienda):\n\n• " + conflictos.join("\n• ") + "\n\nPor favor revisa o reemplaza esos productos antes de enviar el pedido.");
    }
}

function cargarMenuPOS(idTiendaForzada) {
    var idTienda = (idTiendaForzada !== undefined) ? (parseInt(idTiendaForzada) || 0) : idTiendaSeleccionada();
    ultimoMenuIdTienda = idTienda;
    var tabActivaId = $("#pills-tab-pos a.nav-link.active").attr("id") || "";

    $("#pills-tab-pos").empty();
    $("#pills-tabContent-pos").html("<div class='text-center p-4'><i class='fas fa-spinner fa-spin fa-2x text-danger'></i><p class='mt-2 text-muted'>Cargando catalogo unificado del POS...</p></div>");

    var urlMenu = "api/motor/catalogo?accion=menu" + (idTienda > 0 ? ("&idtienda=" + idTienda) : "");
    $.getJSON(urlMenu, function (data) {
        catalogoMenu = data;
        bloqueadosTiendaIds = (data && data.bloqueadosPos) ? data.bloqueadosPos : [];
        if (data && data.servidorFechaHora) {
            sincronizarRelojServidor(data.servidorFechaHora);
        }
        if (!data || !data.multimenus || data.multimenus.length === 0) {
            $("#pills-tabContent-pos").html("<div class='alert alert-warning p-3 m-3'>No se encontraron categorias de menu configuradas en pos_central.</div>");
            return;
        }

        $("#pills-tabContent-pos").empty();

        $.each(data.multimenus, function (idx, multi) {
            var tabId = "tab-multi-" + multi.idmultimenu;
            var isActive = (idx === 0) ? "active" : "";

            // Botón de pestaña
            var $navItem = $("<li></li>").addClass("nav-item");
            var $link = $("<a></a>")
                .addClass("nav-link " + isActive)
                .attr("id", "pill-" + tabId)
                .attr("data-toggle", "pill")
                .attr("href", "#" + tabId)
                .attr("role", "tab")
                .html("<i class='fas " + obtenerIconoMenu(multi.nombre) + " mr-1'></i>" + multi.nombre);
            $navItem.append($link);
            $("#pills-tab-pos").append($navItem);

            // Contenedor de la pestaña con la grilla de productos
            var $tabPane = $("<div></div>")
                .addClass("tab-pane fade " + (isActive ? "show active" : ""))
                .attr("id", tabId)
                .attr("role", "tabpanel");

            var $grid = $("<div></div>").addClass("grid-productos");

            if (multi.items && multi.items.length > 0) {
                $.each(multi.items, function (j, item) {
                    var $card = $("<div></div>")
                        .addClass("card-prod")
                        .attr("data-idproducto", item.idproducto)
                        .data("horario", item.horario || null)
                        .data("nombre", item.descripcion || "")
                        .on("click", function () {
                            abrirModalProducto(item.idproducto, item.empleado === "S", item.precioPuntos || 0);
                        });

                    if (item.promocion && item.promocion === "S") {
                        $card.append("<span class='badge-promo'>PROMO</span>");
                    }
                    if (item.empleado && item.empleado === "S") {
                        $card.append("<span class='badge-promo' style='background: #0d6efd;'>🔒 EMPLEADO</span>");
                    }
                    if (item.precioPuntos && item.precioPuntos > 0) {
                        $card.append("<span class='badge-promo' style='background: #ffc107; color: #212529;'><i class='fas fa-gift mr-1'></i>" + Math.round(item.precioPuntos) + " PTS</span>");
                    }

                    var $title = $("<div></div>").addClass("prod-title").text(item.descripcion);
                    var precioTexto = (item.precioPuntos && item.precioPuntos > 0) ? (Math.round(item.precioPuntos) + " Puntos") : ("$ " + formatearPesos(item.precio));
                    var $precio = $("<div></div>").addClass("prod-precio").text(precioTexto);

                    $card.append($title).append($precio);
                    if (!(item.precioPuntos && item.precioPuntos > 0) && item.precio2 > 0 && Math.abs(item.precio2 - item.precio) > 0.5) {
                        $card.append("<div class='prod-precio-alterno'>Con pizza: $ " + formatearPesos(item.precio2) + "</div>");
                    }
                    $grid.append($card);
                });
            } else {
                $grid.html("<p class='text-muted p-3'>Sin productos configurados en esta seccion.</p>");
            }

            $tabPane.append($grid);
            $("#pills-tabContent-pos").append($tabPane);
        });

        actualizarEstadoVisualHorariosMenu();
        if (!timerHorariosMenu) {
            timerHorariosMenu = setInterval(actualizarEstadoVisualHorariosMenu, 60000);
        }
        if (tabActivaId && $("#" + tabActivaId).length > 0) {
            $("#" + tabActivaId).tab("show");
        }
        alertarProductosBloqueadosEnDraft();
    }).fail(function (xhr) {
        $("#pills-tabContent-pos").html("<div class='alert alert-danger m-3'>Error al cargar menu: " + xhr.responseText + "</div>");
    });
}

function obtenerIconoMenu(nombre) {
    if (!nombre) return "fa-utensils";
    var n = nombre.toLowerCase();
    if (n.indexOf("pizza") !== -1) return "fa-pizza-slice";
    if (n.indexOf("gaseosa") !== -1 || n.indexOf("bebida") !== -1) return "fa-wine-bottle";
    if (n.indexOf("descuento") !== -1 || n.indexOf("promo") !== -1) return "fa-tag";
    if (n.indexOf("combo") !== -1) return "fa-box-open";
    return "fa-concierge-bell";
}

/* =========================================================================
   CONFIGURADOR DE PRODUCTO (MODAL CON PREGUNTAS FORZADAS Y MITADES)
   ========================================================================= */
function abrirModalProducto(idProducto, esEmpleadoHint, precioPuntosHint, opcionesExtra) {
    if (!clienteUbicado) {
        alert("¡Atención! Es obligatorio ingresar los datos del cliente y ubicar su dirección en el mapa antes de tomar el pedido.");
        abrirModalMapa();
        return;
    }

    var itemMenu = buscarItemMenuCatalogo(idProducto);
    if (itemMenu && itemMenu.horario && !evaluarHorarioProducto(itemMenu.horario).enHorario) {
        actualizarEstadoVisualHorariosMenu();
        alert(construirMensajeBloqueoHorario(itemMenu.descripcion, itemMenu.horario));
        return;
    }

    // Intercepción preventiva inmediata sin abrir el modal de personalización
    if (esEmpleadoHint) {
        var yaTiene = draftLineas.some(function (l) { return l.esEmpleado; });
        if (yaTiene) {
            alert("⚠️ Límite del beneficio: Solo se permite una (1) pizza a Precio Empleado por pedido.");
            return;
        }
        if (!empleadoPrecioEmpleadoValidado) {
            productoEmpleadoPendienteId = idProducto;
            abrirModalValidacionPrecioEmpleado();
            return;
        }
    }

    indiceLineaEnEdicion = -1;
    opcionesModalPendiente = opcionesExtra || null;

    function abrirConDetalle(prod) {
        if (prod && prod.bloqueadoTienda) {
            alert("⚠️ El producto '" + (prod.descripcion || ("#" + idProducto)) + "' se encuentra bloqueado actualmente para la tienda seleccionada.");
            return;
        }
        cacheProductosDetalle[prod.idproducto] = prod;
        if (prod && prod.servidorFechaHora) {
            sincronizarRelojServidor(prod.servidorFechaHora);
        }
        if (prod && (prod.enHorario === false || (prod.horario && !evaluarHorarioProducto(prod.horario).enHorario))) {
            if (itemMenu && prod.horario) {
                itemMenu.horario = prod.horario;
                $(".card-prod[data-idproducto='" + idProducto + "']").data("horario", prod.horario);
            }
            actualizarEstadoVisualHorariosMenu();
            alert(construirMensajeBloqueoHorario(prod.descripcion, prod.horario));
            return;
        }

        prod.precioPuntos = prod.precioPuntos || precioPuntosHint || 0;

        // Intercepción: Beneficio de Precio Empleado
        if (prod.empleado === "S") {
            var yaTieneEmpleadoEnComanda = draftLineas.some(function (l) { return l.esEmpleado; });
            if (yaTieneEmpleadoEnComanda) {
                alert("⚠️ Límite del beneficio: Solo se permite una (1) pizza a Precio Empleado por pedido.");
                return;
            }

            if (!empleadoPrecioEmpleadoValidado) {
                productoEmpleadoPendienteId = idProducto;
                abrirModalValidacionPrecioEmpleado();
                return;
            }
        }

        productoEnEdicion = prod;
        renderizarModalProducto(prod, null);
        $("#modalProductoConfig").modal("show");
    }

    var idTiendaAct = idTiendaSeleccionada();
    var urlProdDet = "api/motor/catalogo?accion=producto&id=" + idProducto + "&canal=CONTACT" + (idTiendaAct > 0 ? ("&idtienda=" + idTiendaAct) : "");
    $.getJSON(urlProdDet, function (prod) {
        abrirConDetalle(prod);
    }).fail(function (xhr) {
        alert("Error al cargar opciones del producto: " + (xhr.responseText || xhr.statusText));
    });
}

function esPreguntaDeGaseosa(preg) {
    if (!preg) return false;
    var txt = ((preg.titulo || "") + " " + (preg.descripcion || "")).toLowerCase();
    if (txt.indexOf("gaseosa") !== -1 || txt.indexOf("bebida") !== -1 || txt.indexOf("liquido") !== -1) {
        return true;
    }
    if (preg.opciones && preg.opciones.length > 0) {
        for (var i = 0; i < preg.opciones.length; i++) {
            var op = preg.opciones[i];
            if (op.idproducto === 437 || (op.descripcion && op.descripcion.toLowerCase().indexOf("no desea gaseosa") !== -1)) {
                return true;
            }
        }
    }
    return false;
}

function productoTienePreguntaGaseosa(idProducto, hijasLinea) {
    var cached = cacheProductosDetalle[idProducto];
    if (cached && cached.preguntas) {
        for (var i = 0; i < cached.preguntas.length; i++) {
            if (esPreguntaDeGaseosa(cached.preguntas[i])) {
                return true;
            }
        }
    }
    if (hijasLinea && hijasLinea.length > 0) {
        for (var j = 0; j < hijasLinea.length; j++) {
            var d = (hijasLinea[j].descripcion || "").toLowerCase();
            if (hijasLinea[j].idproducto === 437 || d.indexOf("no desea gaseosa") !== -1 ||
                d.indexOf("1.5 lts") !== -1 || d.indexOf("p400") !== -1 || d.indexOf("gaseosa") !== -1) {
                return true;
            }
        }
    }
    return false;
}

function enfocarPreguntaGaseosaEnModal() {
    setTimeout(function () {
        var $gasSec = $("#modalProductoBody .pregunta-seccion[data-es-gaseosa='1']").first();
        if ($gasSec.length > 0) {
            $gasSec.addClass("pregunta-enfocada-gaseosa");
            var $body = $("#modalProductoConfig .modal-body");
            if ($body.length > 0) {
                var topPos = $gasSec.position() ? ($body.scrollTop() + $gasSec.position().top - 10) : 0;
                $body.animate({ scrollTop: Math.max(0, topPos) }, 250);
            }
        }
    }, 280);
}

function abrirModalEdicionItemDraft(idx, opciones) {
    if (idx < 0 || idx >= draftLineas.length) return;
    var draftItem = draftLineas[idx];
    var idProducto = draftItem.idproducto;
    opcionesModalPendiente = opciones || null;

    function iniciarEdicionConDetalle(prod) {
        cacheProductosDetalle[prod.idproducto] = prod;
        indiceLineaEnEdicion = idx;
        productoEnEdicion = prod;
        prod.precioPuntos = prod.precioPuntos || draftItem.precioPuntos || 0;
        renderizarModalProducto(prod, draftItem);
        $("#modalProductoConfig").modal("show");
        if (opciones && opciones.enfocarGaseosa) {
            enfocarPreguntaGaseosaEnModal();
        }
    }

    if (cacheProductosDetalle[idProducto]) {
        iniciarEdicionConDetalle(cacheProductosDetalle[idProducto]);
    } else {
        var idTiendaEd = idTiendaSeleccionada();
        var urlProdEd = "api/motor/catalogo?accion=producto&id=" + idProducto + "&canal=CONTACT" + (idTiendaEd > 0 ? ("&idtienda=" + idTiendaEd) : "");
        $.getJSON(urlProdEd, function (prod) {
            iniciarEdicionConDetalle(prod);
        }).fail(function (xhr) {
            alert("Error al cargar el producto para editar: " + (xhr.responseText || xhr.statusText));
        });
    }
}

/* =========================================================================
   MODIFICADORES CON Y SIN Y ARMA TU PIZZA (ESTILO TIENDA POS)
   ========================================================================= */
var cacheModificadores = {};
var modificadoresSeleccionadosModal = []; // [{ mitad: 0|1|2, tipo: 'CON'|'SIN', idproducto, nombre, precio, sobreProducto, sobreNombre }]
var modTargetMitadActual = 0; // 0 = Toda la pizza, 1 = Mitad 1, 2 = Mitad 2

function obtenerModificadores(idProducto, callback) {
    if (!idProducto || idProducto <= 0) {
        if (callback) callback(null);
        return;
    }
    if (cacheModificadores[idProducto]) {
        if (callback) callback(cacheModificadores[idProducto]);
        return;
    }
    $.getJSON("api/motor/catalogo?accion=modificadores&id=" + idProducto, function (data) {
        cacheModificadores[idProducto] = data;
        if (callback) callback(data);
    }).fail(function () {
        if (callback) callback(null);
    });
}

function renderizarArmaTuPizzaBox($boxContainer, idSabor, mitadNum, estadoPrevio) {
    $boxContainer.empty();
    if (!idSabor || idSabor <= 0) {
        $boxContainer.hide();
        return;
    }
    obtenerModificadores(idSabor, function (data) {
        if (!data || !data.modificadoresCon || data.modificadoresCon.length === 0) {
            $boxContainer.hide();
            return;
        }
        var esArma = (data.modificadorcon > 0) || (data.modConPregunta === 1) || (data.descripcion && data.descripcion.toLowerCase().indexOf("arma") !== -1);
        if (!esArma) {
            $boxContainer.hide();
            return;
        }

        var maxIng = data.modificadorcon > 0 ? data.modificadorcon : 3;
        $boxContainer.attr("data-sabor-id", idSabor);
        $boxContainer.attr("data-mitad", mitadNum);
        $boxContainer.attr("data-max-ing", maxIng);

        var mitadTxt = mitadNum === 1 ? " (Mitad 1)" : (mitadNum === 2 ? " (Mitad 2)" : " (Toda la Pizza)");
        var $head = $("<div class='d-flex justify-content-between align-items-center mb-2'></div>");
        $head.append("<span class='font-weight-bold text-dark' style='font-size:0.83rem;'><i class='fas fa-pizza-slice text-warning mr-1'></i>Ingredientes Arma tu Pizza" + mitadTxt + ": <span class='badge badge-dark ing-badge-counter'>0/" + maxIng + "</span></span>");
        $head.append("<small class='text-muted'>Elige hasta " + maxIng + " incluidos</small>");
        $boxContainer.append($head);

        var $grid = $("<div class='d-flex flex-wrap' style='gap:5px;'></div>");
        // Orden alfabético
        data.modificadoresCon.sort(function (a, b) {
            return (a.descripcion || "").localeCompare(b.descripcion || "", 'es', { sensitivity: 'base' });
        });

        function actualizarContador() {
            var selCount = $grid.find(".btn-arma-ing.selected").length;
            $boxContainer.find(".ing-badge-counter").text(selCount + "/" + maxIng);
            if (selCount === maxIng) {
                $boxContainer.find(".ing-badge-counter").removeClass("badge-dark").addClass("badge-success");
            } else {
                $boxContainer.find(".ing-badge-counter").removeClass("badge-success").addClass("badge-dark");
            }
        }

        $.each(data.modificadoresCon, function (k, ing) {
            var nomLimpio = ing.descripcion.replace(/^con\s+/i, "").trim();
            var $btnIng = $("<button type='button' class='btn btn-xs btn-outline-secondary py-1 px-2 btn-arma-ing'></button>")
                .attr("data-id", ing.idproducto)
                .attr("data-nombre", ing.descripcion)
                .attr("title", ing.descripcion)
                .text("+ " + nomLimpio);

            if (ing.precio > 0) {
                $btnIng.append(" <small class='text-danger font-weight-bold'>+$" + formatearPesos(ing.precio) + "</small>");
            }

            if (estadoPrevio && estadoPrevio.indexOf(ing.idproducto) !== -1) {
                $btnIng.removeClass("btn-outline-secondary").addClass("btn-success font-weight-bold text-white selected");
                $btnIng.prepend("<i class='fas fa-check mr-1'></i>");
            }

            $btnIng.on("click", function (e) {
                e.preventDefault();
                var curSel = $grid.find(".btn-arma-ing.selected").length;
                if ($(this).hasClass("selected")) {
                    $(this).removeClass("btn-success font-weight-bold text-white selected").addClass("btn-outline-secondary");
                    $(this).find("i.fa-check").remove();
                } else {
                    if (curSel >= maxIng) {
                        alert("Solo puedes seleccionar hasta " + maxIng + " ingredientes para Arma tu Pizza.");
                        return;
                    }
                    $(this).removeClass("btn-outline-secondary").addClass("btn-success font-weight-bold text-white selected");
                    $(this).prepend("<i class='fas fa-check mr-1'></i>");
                }
                actualizarContador();
            });

            $grid.append($btnIng);
        });

        $boxContainer.append($grid);
        actualizarContador();
        $boxContainer.slideDown(150);
    });
}

function obtenerContextoSaboresModal() {
    var $pBox = $("#modalProductoBody .pregunta-seccion[data-permite-dividir='2']:not([data-es-adicion-divisible='1'])").first();
    if ($pBox.length > 0) {
        var modo = $pBox.attr("data-modo-activo") || "entera";
        if (modo === "mitad") {
            var $m1 = $pBox.find(".opcion-btn[data-mitad='1'].selected").first();
            var $m2 = $pBox.find(".opcion-btn[data-mitad='2'].selected").first();
            return {
                esMitades: true,
                mitad1: {
                    id: $m1.length ? parseInt($m1.attr("data-idopcion")) : 0,
                    nombre: $m1.length ? $m1.find("span").first().text().trim() : "Mitad 1"
                },
                mitad2: {
                    id: $m2.length ? parseInt($m2.attr("data-idopcion")) : 0,
                    nombre: $m2.length ? $m2.find("span").first().text().trim() : "Mitad 2"
                }
            };
        } else {
            var $ent = $pBox.find(".opcion-btn[data-mitad='0'].selected").first();
            return {
                esMitades: false,
                entera: {
                    id: $ent.length ? parseInt($ent.attr("data-idopcion")) : 0,
                    nombre: $ent.length ? $ent.find("span").first().text().trim() : (productoEnEdicion ? productoEnEdicion.descripcion : "")
                }
            };
        }
    }
    var $pSimple = $("#modalProductoBody .pregunta-seccion[data-es-sabor-simple='1']").first();
    if ($pSimple.length > 0) {
        var $entSimple = $pSimple.find(".opcion-btn.selected").first();
        return {
            esMitades: false,
            entera: {
                id: $entSimple.length ? parseInt($entSimple.attr("data-idopcion")) : 0,
                nombre: $entSimple.length ? $entSimple.find("span").first().text().trim() : (productoEnEdicion ? productoEnEdicion.descripcion : "")
            }
        };
    }
    return {
        esMitades: false,
        entera: {
            id: productoEnEdicion ? productoEnEdicion.idproducto : 0,
            nombre: productoEnEdicion ? productoEnEdicion.descripcion : ""
        }
    };
}

function renderizarResumenModificadoresModal() {
    var $res = $("#resumenModificadoresModal");
    if ($res.length === 0) return;
    $res.empty();

    if (modificadoresSeleccionadosModal.length === 0) {
        $res.hide();
        return;
    }
    $res.show();

    $.each(modificadoresSeleccionadosModal, function (idx, item) {
        var prefijo = (item.mitad === 1)
            ? ("Mitad 1 · " + (item.sobreNombre || ""))
            : ((item.mitad === 2) ? ("Mitad 2 · " + (item.sobreNombre || "")) : "Toda la Pizza");
        var cls = (item.tipo === "SIN") ? "badge-danger" : "badge-success";
        var $pill = $("<span class='badge " + cls + " mr-1 mb-1 py-1 px-2' style='font-size:0.78rem;'></span>")
            .text("[" + prefijo + "] " + item.tipo + " " + item.nombre + " ");
        var $x = $("<i class='fas fa-times ml-1' style='cursor:pointer;' title='Quitar'></i>").on("click", function () {
            modificadoresSeleccionadosModal.splice(idx, 1);
            sincronizarChipsModificadoresActivos();
            renderizarResumenModificadoresModal();
        });
        $pill.append($x);
        $res.append($pill);
    });
}

function sincronizarChipsModificadoresActivos() {
    var cntCon = 0;
    var cntSin = 0;
    $.each(modificadoresSeleccionadosModal, function (i, item) {
        if (item.tipo === "CON") cntCon++;
        else if (item.tipo === "SIN") cntSin++;
    });
    if (cntCon > 0) $("#badgeCountModCon").text(cntCon).show(); else $("#badgeCountModCon").hide().text("0");
    if (cntSin > 0) $("#badgeCountModSin").text(cntSin).show(); else $("#badgeCountModSin").hide().text("0");

    $("#gridModCon .chip-mod-con").each(function () {
        var idP = parseInt($(this).attr("data-id"));
        var sel = modificadoresSeleccionadosModal.some(function (m) {
            return m.mitad === modTargetMitadActual && m.tipo === "CON" && m.idproducto === idP;
        });
        $(this).toggleClass("selected btn-success text-white font-weight-bold", sel)
               .toggleClass("btn-outline-secondary", !sel);
    });

    $("#gridModSin .chip-mod-sin").each(function () {
        var idP = parseInt($(this).attr("data-id"));
        var sel = modificadoresSeleccionadosModal.some(function (m) {
            return m.mitad === modTargetMitadActual && m.tipo === "SIN" && m.idproducto === idP;
        });
        $(this).toggleClass("selected btn-danger text-white font-weight-bold", sel)
               .toggleClass("btn-outline-secondary", !sel);
    });
}

function limpiarModificadoresPorCambioSabor(mitadChanged, nuevoIdSabor) {
    modificadoresSeleccionadosModal = modificadoresSeleccionadosModal.filter(function (m) {
        if (m.mitad === mitadChanged && m.sobreProducto !== nuevoIdSabor) {
            return false;
        }
        return true;
    });
    renderizarResumenModificadoresModal();
}

function actualizarModificadoresTienda(idSabor, mitadForzada) {
    var $sec = $("#seccionModificadoresTienda");
    if ($sec.length === 0) return;

    var ctx = obtenerContextoSaboresModal();
    var $barra = $("#barraObjetivoModificadores");

    if (ctx.esMitades) {
        $barra.show();
        $("#btnModTargetM1").html("<i class='fas fa-adjust mr-1'></i> Mitad 1: <b>" + (ctx.mitad1.nombre || "Sin elegir") + "</b>");
        $("#btnModTargetM2").html("<i class='fas fa-adjust mr-1'></i> Mitad 2: <b>" + (ctx.mitad2.nombre || "Sin elegir") + "</b>");

        if (mitadForzada === 0 || mitadForzada === 1 || mitadForzada === 2) {
            modTargetMitadActual = mitadForzada;
        } else if (modTargetMitadActual !== 0 && modTargetMitadActual !== 1 && modTargetMitadActual !== 2) {
            modTargetMitadActual = 1;
        }
        // Si las dos mitades son distintas y venia en 0 por cambio de modo, enfocar la mitad correspondiente si fue forzada
        $("#btnModTargetToda").toggleClass("active btn-dark text-white", modTargetMitadActual === 0).toggleClass("btn-outline-dark", modTargetMitadActual !== 0);
        $("#btnModTargetM1").toggleClass("active btn-danger text-white", modTargetMitadActual === 1).toggleClass("btn-outline-danger", modTargetMitadActual !== 1);
        $("#btnModTargetM2").toggleClass("active btn-primary text-white", modTargetMitadActual === 2).toggleClass("btn-outline-primary", modTargetMitadActual !== 2);

        if (!idSabor || idSabor <= 0) {
            if (modTargetMitadActual === 2) idSabor = ctx.mitad2.id;
            else idSabor = ctx.mitad1.id || ctx.mitad2.id;
        }
    } else {
        $barra.hide();
        modTargetMitadActual = 0;
        if (!idSabor || idSabor <= 0) {
            idSabor = ctx.entera.id;
        }
    }

    if (!idSabor || idSabor <= 0) {
        $sec.hide();
        return;
    }
    $sec.show();
    $sec.attr("data-sabor-id", idSabor);

    function renderizarDataModificadores(data) {
        if (!data) return;

        var $gridCon = $("#gridModCon").empty();
        var $gridSin = $("#gridModSin").empty();

        var sobreNombreActual = "Toda la Pizza";
        if (ctx.esMitades) {
            if (modTargetMitadActual === 1) sobreNombreActual = ctx.mitad1.nombre;
            else if (modTargetMitadActual === 2) sobreNombreActual = ctx.mitad2.nombre;
        } else {
            sobreNombreActual = ctx.entera.nombre;
        }

        // Modificadores CON
        if (data.modificadoresCon && data.modificadoresCon.length > 0) {
            data.modificadoresCon.sort(function (a, b) {
                return (a.descripcion || "").localeCompare(b.descripcion || "", 'es', { sensitivity: 'base' });
            });
            $.each(data.modificadoresCon, function (i, c) {
                var nom = c.descripcion.replace(/^con\s+/i, "").trim();
                var $b = $("<button type='button' class='btn btn-xs btn-outline-secondary py-1 px-2 chip-mod-con'></button>")
                    .attr("data-id", c.idproducto)
                    .attr("data-nombre", c.descripcion)
                    .text("+ " + nom);
                if (c.precio > 0) {
                    $b.append(" <small class='text-danger font-weight-bold'>+$" + formatearPesos(c.precio) + "</small>");
                }
                $b.on("click", function () {
                    var idxExist = -1;
                    for (var k = 0; k < modificadoresSeleccionadosModal.length; k++) {
                        var m = modificadoresSeleccionadosModal[k];
                        if (m.mitad === modTargetMitadActual && m.tipo === "CON" && m.idproducto === c.idproducto) {
                            idxExist = k;
                            break;
                        }
                    }
                    if (idxExist >= 0) {
                        modificadoresSeleccionadosModal.splice(idxExist, 1);
                    } else {
                        modificadoresSeleccionadosModal.push({
                            mitad: modTargetMitadActual,
                            tipo: "CON",
                            idproducto: c.idproducto,
                            nombre: nom,
                            precio: c.precio || 0,
                            sobreProducto: idSabor,
                            sobreNombre: sobreNombreActual
                        });
                    }
                    sincronizarChipsModificadoresActivos();
                    renderizarResumenModificadoresModal();
                });
                $gridCon.append($b);
            });
        } else {
            $gridCon.html("<small class='text-muted'>No hay modificadores CON disponibles para este sabor.</small>");
        }

        // Modificadores SIN
        if (data.modificadoresSin && data.modificadoresSin.length > 0) {
            data.modificadoresSin.sort(function (a, b) {
                return (a.descripcion || "").localeCompare(b.descripcion || "", 'es', { sensitivity: 'base' });
            });
            $.each(data.modificadoresSin, function (i, s) {
                var nom = s.descripcion.replace(/^sin\s+/i, "").trim();
                var $b = $("<button type='button' class='btn btn-xs btn-outline-secondary py-1 px-2 chip-mod-sin'></button>")
                    .attr("data-id", s.idproducto)
                    .attr("data-nombre", s.descripcion)
                    .text("SIN " + nom);
                $b.on("click", function () {
                    var idxExist = -1;
                    for (var k = 0; k < modificadoresSeleccionadosModal.length; k++) {
                        var m = modificadoresSeleccionadosModal[k];
                        if (m.mitad === modTargetMitadActual && m.tipo === "SIN" && m.idproducto === s.idproducto) {
                            idxExist = k;
                            break;
                        }
                    }
                    if (idxExist >= 0) {
                        modificadoresSeleccionadosModal.splice(idxExist, 1);
                    } else {
                        modificadoresSeleccionadosModal.push({
                            mitad: modTargetMitadActual,
                            tipo: "SIN",
                            idproducto: s.idproducto,
                            nombre: nom,
                            precio: 0.0,
                            sobreProducto: idSabor,
                            sobreNombre: sobreNombreActual
                        });
                    }
                    sincronizarChipsModificadoresActivos();
                    renderizarResumenModificadoresModal();
                });
                $gridSin.append($b);
            });
        } else {
            $gridSin.html("<small class='text-muted'>No hay modificadores SIN disponibles para este sabor.</small>");
        }

        sincronizarChipsModificadoresActivos();
        renderizarResumenModificadoresModal();
    }

    if (ctx.esMitades && modTargetMitadActual === 0 && ctx.mitad1.id > 0 && ctx.mitad2.id > 0 && ctx.mitad1.id !== ctx.mitad2.id) {
        obtenerModificadores(ctx.mitad1.id, function (d1) {
            obtenerModificadores(ctx.mitad2.id, function (d2) {
                var vistosCon = {};
                var vistosSin = {};
                var conMerged = [];
                var sinMerged = [];
                $.each([d1, d2], function (_, dx) {
                    if (!dx) return;
                    $.each(dx.modificadoresCon || [], function (__, item) {
                        if (!vistosCon[item.idproducto]) {
                            vistosCon[item.idproducto] = true;
                            conMerged.push(item);
                        }
                    });
                    $.each(dx.modificadoresSin || [], function (__, item) {
                        if (!vistosSin[item.idproducto]) {
                            vistosSin[item.idproducto] = true;
                            sinMerged.push(item);
                        }
                    });
                });
                renderizarDataModificadores({
                    idproducto: ctx.mitad1.id,
                    modificadoresCon: conMerged,
                    modificadoresSin: sinMerged
                });
            });
        });
    } else {
        obtenerModificadores(idSabor, renderizarDataModificadores);
    }
}

function renderizarModalProducto(prod, draftExistente) {
    modificadoresSeleccionadosModal = [];
    modTargetMitadActual = 0;
    var esEdicionItem = Boolean(draftExistente);
    var $c = $("<div></div>");

    var colPrecioInicial = (esEdicionItem && draftExistente.columnaPrecio)
        ? draftExistente.columnaPrecio
        : ((opcionesModalPendiente && opcionesModalPendiente.columnaPrecio) ? opcionesModalPendiente.columnaPrecio : "precio1");
    var precioCabecera = (colPrecioInicial === "precio2" && prod.precio2 > 0) ? prod.precio2 : prod.precio1;

    var $cab = $("<div></div>").addClass("mb-2 d-flex justify-content-between align-items-center p-2 rounded bg-light border");
    $cab.append(
        "<div><h5 class='mb-0 font-weight-bold text-dark'>" +
        (esEdicionItem ? "<span class='badge badge-primary mr-2' style='font-size:0.72rem;'>EDITANDO</span>" : "") +
        prod.descripcion + "</h5><small class='text-muted'>" + (prod.tipo === "P" ? "Pizza" : (prod.tipo === "G" ? "Bebida / Gaseosa" : "Producto")) + "</small></div>"
    );
    var precTxt = (prod.precioPuntos && prod.precioPuntos > 0) ? (Math.round(prod.precioPuntos) + " Pts") : ("$ " + formatearPesos(precioCabecera));
    $cab.append("<div class='h4 text-danger font-weight-bold mb-0' id='lblPrecioCabeceraModal'>" + precTxt + "</div>");
    $c.append($cab);

    // Banner de Beneficio Precio Empleado si aplica
    if (prod.empleado === "S") {
        var empNom = empleadoPrecioEmpleadoValidado ? empleadoPrecioEmpleadoValidado.nombre : "Colaborador de Nómina";
        var empCod = empleadoPrecioEmpleadoValidado ? empleadoPrecioEmpleadoValidado.codigo : "";
        $c.append("<div class='alert alert-primary py-1 px-3 mb-2' style='font-size:0.83rem;'><i class='fas fa-user-shield mr-1'></i> <b>Beneficio Precio Empleado Autorizado:</b> " + empNom + " (Cód: " + empCod + ") - Máx. 1 unidad</div>");
    }

    // Banner de Redención Puntos Pizza si aplica
    if (prod.precioPuntos && prod.precioPuntos > 0) {
        $c.append("<div class='alert alert-warning py-1 px-3 mb-2' style='font-size:0.83rem;'><i class='fas fa-gift mr-1'></i> <b>Producto de Fidelización:</b> Requiere <b>" + Math.round(prod.precioPuntos) + " Puntos Pizza</b> para redimir.</div>");
    }

    // Productos incluidos automáticos ($0)
    if (prod.incluidos && prod.incluidos.length > 0) {
        var $incBox = $("<div></div>").addClass("alert alert-success py-1 px-3 mb-2");
        $incBox.append("<small class='font-weight-bold d-block'><i class='fas fa-check-circle mr-1'></i>Incluye sin costo adicional:</small>");
        var incTxt = [];
        $.each(prod.incluidos, function (i, inc) {
            incTxt.push(inc.descripcion + " ($0)");
        });
        $incBox.append("<small>" + incTxt.join(", ") + "</small>");
        $c.append($incBox);
    }

    // Preguntas forzadas
    if (prod.preguntas && prod.preguntas.length > 0) {
        $.each(prod.preguntas, function (idx, preg) {
            // Ordenar alfabéticamente las opciones de la pregunta
            if (preg.opciones && preg.opciones.length > 1) {
                preg.opciones.sort(function (a, b) {
                    var na = (a.descripcion || "").trim();
                    var nb = (b.descripcion || "").trim();
                    return na.localeCompare(nb, 'es', { sensitivity: 'base' });
                });
            }

            var $pBox = $("<div></div>").addClass("pregunta-seccion").attr("data-idpregunta", preg.idpregunta);
            if (esPreguntaDeGaseosa(preg)) {
                $pBox.attr("data-es-gaseosa", "1");
            }
            var tituloPreg = preg.titulo || preg.descripcion || ("Pregunta " + (idx + 1));
            var descPreg = (preg.descripcion && preg.descripcion !== preg.titulo) ? " - " + preg.descripcion : "";
            var minMaxTxt = (preg.minimo > 0 || preg.maximo > 1) ? " (Min: " + preg.minimo + " / Max: " + preg.maximo + ")" : "";

            $pBox.append("<div class='pregunta-titulo'><i class='fas fa-question-circle text-primary mr-1'></i>" + tituloPreg + "<small class='text-muted ml-1'>" + descPreg + minMaxTxt + "</small></div>");

            // Caso A: Pregunta que permite dividir en dos (Mitad y Mitad para Pizzas)
            if (preg.permiteDividir >= 2 && preg.maximo === 1) {
                $pBox.attr("data-permite-dividir", "2");

                var idPreg = preg.idpregunta;
                var $switchModo = $("<div class='selector-modo-mitad btn-group btn-group-toggle w-100 mb-2' data-toggle='buttons'></div>");
                var $btnEntera = $("<label class='btn btn-outline-danger btn-sm active' style='cursor:pointer;'><input type='radio' name='modo_preg_" + idPreg + "' value='entera' checked> <i class='fas fa-pizza-slice mr-1'></i> 1 Sabor Completo (100%)</label>");
                var $btnMitad = $("<label class='btn btn-outline-danger btn-sm' style='cursor:pointer;'><input type='radio' name='modo_preg_" + idPreg + "' value='mitad'> <i class='fas fa-adjust mr-1'></i> Mitad y Mitad (50% / 50%)</label>");
                $switchModo.append($btnEntera).append($btnMitad);
                $pBox.append($switchModo);

                // Contenedor 1: Entera (1 Sabor)
                var $boxEntera = $("<div></div>").addClass("box-entera").attr("id", "box-entera-" + idPreg);
                var $gridEntera = $("<div></div>").addClass("opciones-grid");
                var $armaBoxEntera = $("<div class='box-arma-tu-pizza p-2 mt-2 bg-light border border-warning rounded' id='arma-box-entera' style='display:none;' data-mitad='0'></div>");

                $.each(preg.opciones, function (j, op) {
                    var $btn = $("<div></div>")
                        .addClass("opcion-btn")
                        .attr("data-idopcion", op.idproducto)
                        .attr("data-mitad", "0")
                        .html("<span>" + op.descripcion + "</span>" + (op.precio > 0 ? "<span class='opcion-precio text-danger'>+$ " + formatearPesos(op.precio) + "</span>" : ""));
                    $btn.on("click", function () {
                        $gridEntera.find(".opcion-btn").removeClass("selected");
                        $(this).addClass("selected");
                        renderizarArmaTuPizzaBox($armaBoxEntera, op.idproducto, 0);
                        actualizarModificadoresTienda(op.idproducto);
                    });
                    if (!esEdicionItem && preg.obligaEleccion === 1 && j === 0) {
                        $btn.addClass("selected");
                        renderizarArmaTuPizzaBox($armaBoxEntera, op.idproducto, 0);
                        actualizarModificadoresTienda(op.idproducto);
                    }
                    $gridEntera.append($btn);
                });
                $boxEntera.append($gridEntera);
                $boxEntera.append($armaBoxEntera);
                $pBox.append($boxEntera);

                // Contenedor 2: Mitades (Mitad 1 y Mitad 2)
                var $boxMitades = $("<div></div>").addClass("contenedor-mitades").attr("id", "box-mitades-" + idPreg).hide();

                // Columna Mitad 1
                var $colM1 = $("<div></div>").addClass("col-mitad");
                var $titM1 = $("<div class='col-mitad-tit'></div>");
                $titM1.append("<span><i class='fas fa-adjust text-danger mr-1'></i> Mitad 1</span>");
                var $btnClonarM1 = $("<button type='button' class='btn btn-xs btn-outline-warning ml-auto py-0 px-2' style='font-size:0.75rem; font-weight:700;' title='Copiar sabor a Mitad 2 (Toda la Pizza)'><i class='fas fa-clone mr-1'></i>Toda la Pizza</button>");
                $titM1.append($btnClonarM1);
                $titM1.append("<span class='badge badge-light border ml-1'>50%</span>");
                $colM1.append($titM1);

                var $gridM1 = $("<div></div>").addClass("opciones-grid");
                var $gridM2 = $("<div></div>").addClass("opciones-grid");
                var $armaBoxM1 = $("<div class='box-arma-tu-pizza p-2 mt-2 bg-light border border-warning rounded' id='arma-box-m1' style='display:none;' data-mitad='1'></div>");
                var $armaBoxM2 = $("<div class='box-arma-tu-pizza p-2 mt-2 bg-light border border-warning rounded' id='arma-box-m2' style='display:none;' data-mitad='2'></div>");

                function clonarM1aM2() {
                    var $selM1 = $gridM1.find(".opcion-btn.selected");
                    if ($selM1.length > 0) {
                        var idSel = parseInt($selM1.attr("data-idopcion"));
                        $gridM2.find(".opcion-btn").removeClass("selected");
                        var $m2Target = $gridM2.find(".opcion-btn[data-idopcion='" + idSel + "']");
                        if ($m2Target.length > 0) {
                            $m2Target.addClass("selected");
                            var prevIngs = [];
                            $armaBoxM1.find(".btn-arma-ing.selected").each(function () {
                                prevIngs.push(parseInt($(this).attr("data-id")));
                            });
                            renderizarArmaTuPizzaBox($armaBoxM2, idSel, 2, prevIngs);
                            actualizarModificadoresTienda(idSel, modTargetMitadActual);
                            $btnClonarM1.removeClass("btn-outline-warning").addClass("btn-success").html("<i class='fas fa-check mr-1'></i>Copiado a Mitad 2");
                            setTimeout(function () {
                                $btnClonarM1.removeClass("btn-success").addClass("btn-outline-warning").html("<i class='fas fa-clone mr-1'></i>Toda la Pizza");
                            }, 1800);
                        }
                    } else {
                        var $primero = $gridM1.find(".opcion-btn").first();
                        if ($primero.length > 0) {
                            $primero.addClass("selected");
                            clonarM1aM2();
                        }
                    }
                }

                $btnClonarM1.on("click", function (e) {
                    e.preventDefault();
                    clonarM1aM2();
                });

                $.each(preg.opciones, function (j, op) {
                    var $btn = $("<div></div>")
                        .addClass("opcion-btn")
                        .attr("data-idopcion", op.idproducto)
                        .attr("data-mitad", "1")
                        .html("<span>" + op.descripcion + "</span>" + (op.precio > 0 ? "<span class='opcion-precio text-danger'>+$ " + formatearPesos(op.precio / 2) + "</span>" : ""));
                    $btn.on("click", function () {
                        $gridM1.find(".opcion-btn").removeClass("selected");
                        $(this).addClass("selected");
                        limpiarModificadoresPorCambioSabor(1, op.idproducto);
                        renderizarArmaTuPizzaBox($armaBoxM1, op.idproducto, 1);
                        actualizarModificadoresTienda(op.idproducto, 1);
                    });
                    $btn.on("dblclick", function () {
                        $gridM1.find(".opcion-btn").removeClass("selected");
                        $(this).addClass("selected");
                        clonarM1aM2();
                    });
                    if (!esEdicionItem && preg.obligaEleccion === 1 && j === 0) {
                        $btn.addClass("selected");
                    }
                    $gridM1.append($btn);
                });
                $colM1.append($gridM1);
                $colM1.append($armaBoxM1);

                // Columna Mitad 2
                var $colM2 = $("<div></div>").addClass("col-mitad");
                $colM2.append("<div class='col-mitad-tit'><span><i class='fas fa-adjust text-primary mr-1'></i> Mitad 2</span><span class='badge badge-light border'>50%</span></div>");
                $.each(preg.opciones, function (j, op) {
                    var $btn = $("<div></div>")
                        .addClass("opcion-btn")
                        .attr("data-idopcion", op.idproducto)
                        .attr("data-mitad", "2")
                        .html("<span>" + op.descripcion + "</span>" + (op.precio > 0 ? "<span class='opcion-precio text-danger'>+$ " + formatearPesos(op.precio / 2) + "</span>" : ""));
                    $btn.on("click", function () {
                        $gridM2.find(".opcion-btn").removeClass("selected");
                        $(this).addClass("selected");
                        limpiarModificadoresPorCambioSabor(2, op.idproducto);
                        renderizarArmaTuPizzaBox($armaBoxM2, op.idproducto, 2);
                        actualizarModificadoresTienda(op.idproducto, 2);
                    });
                    if (!esEdicionItem && preg.obligaEleccion === 1 && j === 1) {
                        $btn.addClass("selected");
                    } else if (!esEdicionItem && preg.obligaEleccion === 1 && preg.opciones.length === 1 && j === 0) {
                        $btn.addClass("selected");
                    }
                    $gridM2.append($btn);
                });
                $colM2.append($gridM2);
                $colM2.append($armaBoxM2);

                $boxMitades.append($colM1).append($colM2);
                $pBox.append($boxMitades);

                // Toggle click con sincronizacion bidireccional
                $btnEntera.on("click", function () {
                    $boxEntera.show();
                    $boxMitades.hide();
                    $pBox.attr("data-modo-activo", "entera");
                    var $selM1 = $gridM1.find(".opcion-btn.selected");
                    if ($selM1.length > 0) {
                        var idM1 = parseInt($selM1.attr("data-idopcion"));
                        var nomM1 = $selM1.find("span").first().text().trim();
                        $gridEntera.find(".opcion-btn").removeClass("selected");
                        $gridEntera.find(".opcion-btn[data-idopcion='" + idM1 + "']").addClass("selected");
                        modificadoresSeleccionadosModal = $.grep(modificadoresSeleccionadosModal, function (m) {
                            return m.mitad !== 2;
                        });
                        $.each(modificadoresSeleccionadosModal, function (_, m) {
                            m.mitad = 0;
                            m.sobreProducto = idM1;
                            m.sobreNombre = nomM1 || "Toda la Pizza";
                        });
                        renderizarArmaTuPizzaBox($armaBoxEntera, idM1, 0);
                        actualizarModificadoresTienda(idM1, 0);
                    }
                });
                $btnMitad.on("click", function () {
                    $boxEntera.hide();
                    $boxMitades.show();
                    $pBox.attr("data-modo-activo", "mitad");
                    var $selEnt = $gridEntera.find(".opcion-btn.selected");
                    if ($selEnt.length > 0) {
                        var idEnt = parseInt($selEnt.attr("data-idopcion"));
                        $gridM1.find(".opcion-btn").removeClass("selected");
                        $gridM1.find(".opcion-btn[data-idopcion='" + idEnt + "']").addClass("selected");
                        renderizarArmaTuPizzaBox($armaBoxM1, idEnt, 1);
                        actualizarModificadoresTienda(idEnt, 1);
                    } else {
                        actualizarModificadoresTienda(0, 1);
                    }
                });
                $pBox.attr("data-modo-activo", "entera");

            } else if (preg.permiteDividir >= 2 && (preg.maximo > 1 || preg.maximo === 0)) {
                // Caso B: Adiciones divisibles de Pizza (Permite elegir Toda la Pizza, Mitad 1 o Mitad 2)
                $pBox.attr("data-permite-dividir", "2");
                $pBox.attr("data-es-adicion-divisible", "1");

                var $adicionesGrid = $("<div></div>").addClass("adiciones-divisibles-grid");

                $.each(preg.opciones, function (j, op) {
                    var $card = $("<div></div>")
                        .addClass("opcion-adicion-card")
                        .attr("data-idopcion", op.idproducto)
                        .attr("data-idpregunta", preg.idpregunta)
                        .attr("data-precio-base", op.precio)
                        .attr("data-porcion", "none");

                    var $head = $("<div class='adicion-card-head d-flex justify-content-between align-items-center'></div>");
                    $head.append("<span class='adicion-titulo font-weight-bold text-dark'>" + op.descripcion + "</span>");
                    var $badgePrecio = $("<span class='opcion-precio text-danger font-weight-bold'>+$ " + formatearPesos(op.precio) + "</span>");
                    $head.append($badgePrecio);
                    $card.append($head);

                    var $btnGroup = $("<div class='btn-group btn-group-toggle w-100 mt-1 adicion-portion-btns'></div>");
                    var $btnToda = $("<button type='button' class='btn btn-xs btn-outline-secondary py-0 flex-fill' data-val='entera' title='Adición en toda la pizza (100%)'>Toda (1.0)</button>");
                    var $btnM1 = $("<button type='button' class='btn btn-xs btn-outline-danger py-0 flex-fill' data-val='m1' title='Adición solo en Mitad 1 (50%)'>Mitad 1 (0.5)</button>");
                    var $btnM2 = $("<button type='button' class='btn btn-xs btn-outline-primary py-0 flex-fill' data-val='m2' title='Adición solo en Mitad 2 (50%)'>Mitad 2 (0.5)</button>");

                    $btnGroup.append($btnToda).append($btnM1).append($btnM2);
                    $card.append($btnGroup);

                    function actualizarEstadoCard(modo) {
                        $card.attr("data-porcion", modo);
                        $btnToda.removeClass("active btn-dark").addClass("btn-outline-secondary");
                        $btnM1.removeClass("active btn-danger").addClass("btn-outline-danger");
                        $btnM2.removeClass("active btn-primary").addClass("btn-outline-primary");
                        $card.removeClass("selected-entera selected-m1 selected-m2");

                        if (modo === "entera") {
                            $btnToda.removeClass("btn-outline-secondary").addClass("active btn-dark font-weight-bold");
                            $card.addClass("selected-entera");
                            $badgePrecio.html("+$ " + formatearPesos(op.precio) + " <small class='badge badge-dark'>Toda (100%)</small>");
                        } else if (modo === "m1") {
                            $btnM1.removeClass("btn-outline-danger").addClass("active btn-danger font-weight-bold");
                            $card.addClass("selected-m1");
                            $badgePrecio.html("+$ " + formatearPesos(op.precio / 2) + " <small class='badge badge-danger'>Mitad 1 (50%)</small>");
                        } else if (modo === "m2") {
                            $btnM2.removeClass("btn-outline-primary").addClass("active btn-primary font-weight-bold");
                            $card.addClass("selected-m2");
                            $badgePrecio.html("+$ " + formatearPesos(op.precio / 2) + " <small class='badge badge-primary'>Mitad 2 (50%)</small>");
                        } else {
                            $badgePrecio.html("+$ " + formatearPesos(op.precio));
                        }
                    }

                    $btnToda.on("click", function (e) {
                        e.stopPropagation();
                        if ($card.attr("data-porcion") === "entera") {
                            actualizarEstadoCard("none");
                        } else {
                            actualizarEstadoCard("entera");
                        }
                    });

                    $btnM1.on("click", function (e) {
                        e.stopPropagation();
                        if ($card.attr("data-porcion") === "m1") {
                            actualizarEstadoCard("none");
                        } else {
                            actualizarEstadoCard("m1");
                        }
                    });

                    $btnM2.on("click", function (e) {
                        e.stopPropagation();
                        if ($card.attr("data-porcion") === "m2") {
                            actualizarEstadoCard("none");
                        } else {
                            actualizarEstadoCard("m2");
                        }
                    });

                    $card.data("setPorcion", actualizarEstadoCard);

                    $card.on("click", function (e) {
                        if ($(e.target).closest(".adicion-portion-btns").length > 0) return;
                        if ($card.attr("data-porcion") === "entera") {
                            actualizarEstadoCard("none");
                        } else {
                            actualizarEstadoCard("entera");
                        }
                    });

                    $adicionesGrid.append($card);
                });

                $pBox.append($adicionesGrid);
            } else {
                // Caso C: Pregunta estándar no divisible (Gaseosas, Bebidas, Acompañantes, Estofadas o Salsas)
                $pBox.attr("data-permite-dividir", "0");
                var esPregSaborSimple = (preg.maximo === 1 && !esPreguntaDeGaseosa(preg) && preg.opciones && preg.opciones.some(function (opChk) {
                    return opChk.tipo === "D" || opChk.modificadorsin > 0 || opChk.modificadorcon > 0 || opChk.tieneModificadores;
                }));
                if (esPregSaborSimple) {
                    $pBox.attr("data-es-sabor-simple", "1");
                }
                var $opGrid = $("<div></div>").addClass("opciones-grid");
                var esRadio = (preg.maximo === 1);

                $.each(preg.opciones, function (j, op) {
                    var $btn = $("<div></div>")
                        .addClass("opcion-btn")
                        .attr("data-idopcion", op.idproducto)
                        .attr("data-idpregunta", preg.idpregunta)
                        .attr("data-mitad", "0")
                        .html("<span>" + op.descripcion + "</span>" + (op.precio > 0 ? "<span class='opcion-precio text-danger'>+$ " + formatearPesos(op.precio) + "</span>" : ""));

                    $btn.on("click", function () {
                        if (esRadio) {
                            var esPreguntaOpcional = (preg.obligaEleccion === 0 && preg.minimo === 0);
                            if ($(this).hasClass("selected") && esPreguntaOpcional) {
                                // Si la pregunta es opcional (obligaEleccion === 0 y minimo === 0), permite deseleccionar con otro clic
                                $(this).removeClass("selected");
                                if (esPregSaborSimple) {
                                    actualizarModificadoresTienda(0, 0);
                                }
                            } else {
                                $opGrid.find(".opcion-btn").removeClass("selected");
                                $(this).addClass("selected");
                                if (esPregSaborSimple) {
                                    limpiarModificadoresPorCambioSabor(0, op.idproducto);
                                    actualizarModificadoresTienda(op.idproducto, 0);
                                }
                            }
                        } else {
                            var totalSel = $opGrid.find(".opcion-btn.selected").length;
                            if ($(this).hasClass("selected")) {
                                $(this).removeClass("selected");
                            } else {
                                if (preg.maximo > 0 && totalSel >= preg.maximo) {
                                    alert("Solo puedes elegir maximo " + preg.maximo + " opciones para: " + tituloPreg);
                                    return;
                                }
                                $(this).addClass("selected");
                            }
                        }
                    });

                    // Preseleccionar opción SOLO si es producto nuevo y la elección es obligatoria (obligaEleccion === 1 o minimo > 0)
                    // y NUNCA preseleccionar opciones opcionales (minimo === 0) ni que cobren valor extra
                    var minReq = (preg.obligaEleccion === 1) ? Math.max(1, preg.minimo) : preg.minimo;
                    if (minReq === 0 && (prod.tipo === "G" || (prod.descripcion && prod.descripcion.toUpperCase().indexOf("GASEOSA") >= 0)) && preg.maximo === 1) {
                        minReq = 1;
                    }
                    if (!esEdicionItem && esRadio && minReq > 0 && j === 0 && op.precio === 0) {
                        $btn.addClass("selected");
                        if (esPregSaborSimple) {
                            actualizarModificadoresTienda(op.idproducto, 0);
                        }
                    }

                    $opGrid.append($btn);
                });

                $pBox.append($opGrid);
            }

            $c.append($pBox);
        });
    }

    // Sección de Modificadores CON y SIN Estilo Tienda POS
    var $modSec = $("<div id='seccionModificadoresTienda' class='mt-3 p-2 border rounded bg-white' style='display:none;'>"
        + "<div class='d-flex align-items-center justify-content-between mb-2'>"
        + "  <span class='font-weight-bold text-dark' style='font-size:0.85rem;'><i class='fas fa-sliders-h text-primary mr-1'></i>MODIFICADORES DE LA PIZZA</span>"
        + "  <small class='text-muted'>Estilo Tienda POS</small>"
        + "</div>"
        + "<div id='barraObjetivoModificadores' class='mb-2 p-2 bg-light border rounded' style='display:none;'>"
        + "  <div class='small font-weight-bold text-dark mb-1'><i class='fas fa-bullseye text-danger mr-1'></i>¿Para cuál parte de la pizza aplica el CON / SIN?</div>"
        + "  <div class='btn-group btn-group-sm d-flex' role='group' style='gap:4px;'>"
        + "    <button type='button' class='btn btn-outline-dark flex-fill font-weight-bold' id='btnModTargetToda'><i class='fas fa-pizza-slice mr-1'></i> Toda la Pizza</button>"
        + "    <button type='button' class='btn btn-danger flex-fill font-weight-bold active' id='btnModTargetM1'><i class='fas fa-adjust mr-1'></i> Mitad 1</button>"
        + "    <button type='button' class='btn btn-outline-primary flex-fill font-weight-bold' id='btnModTargetM2'><i class='fas fa-adjust mr-1'></i> Mitad 2</button>"
        + "  </div>"
        + "</div>"
        + "<div class='row no-gutters' style='gap:6px;'>"
        + "  <div class='col pr-1'>"
        + "    <button type='button' class='btn btn-outline-success btn-block font-weight-bold py-2 position-relative' id='btnToggleModCon'>"
        + "      <i class='fas fa-thumbs-up mr-1'></i>PRODUCTO CON"
        + "      <span class='badge badge-success ml-1' id='badgeCountModCon' style='display:none;'>0</span>"
        + "    </button>"
        + "  </div>"
        + "  <div class='col pl-1'>"
        + "    <button type='button' class='btn btn-outline-warning text-dark btn-block font-weight-bold py-2 position-relative' id='btnToggleModSin'>"
        + "      <i class='fas fa-thumbs-down mr-1'></i>PRODUCTO SIN"
        + "      <span class='badge badge-danger ml-1' id='badgeCountModSin' style='display:none;'>0</span>"
        + "    </button>"
        + "  </div>"
        + "</div>"
        + "<div id='resumenModificadoresModal' class='mt-2 p-2 border rounded bg-light' style='display:none;'></div>"
        + "<div id='panelModCon' class='mt-2 p-2 border rounded bg-light' style='display:none; max-height:160px; overflow-y:auto;'>"
        + "  <div class='d-flex justify-content-between align-items-center mb-1'>"
        + "    <small class='font-weight-bold text-success'><i class='fas fa-plus-circle mr-1'></i>Ingredientes adicionales (CON):</small>"
        + "    <button type='button' class='btn btn-xs btn-outline-secondary py-0' id='btnCerrarModCon'><i class='fas fa-times'></i></button>"
        + "  </div>"
        + "  <div id='gridModCon' class='d-flex flex-wrap' style='gap:5px;'></div>"
        + "</div>"
        + "<div id='panelModSin' class='mt-2 p-2 border rounded bg-light' style='display:none; max-height:160px; overflow-y:auto;'>"
        + "  <div class='d-flex justify-content-between align-items-center mb-1'>"
        + "    <small class='font-weight-bold text-warning text-dark'><i class='fas fa-minus-circle mr-1'></i>Retirar ingredientes (SIN):</small>"
        + "    <button type='button' class='btn btn-xs btn-outline-secondary py-0' id='btnCerrarModSin'><i class='fas fa-times'></i></button>"
        + "  </div>"
        + "  <div id='gridModSin' class='d-flex flex-wrap' style='gap:5px;'></div>"
        + "</div>"
        + "</div>");
    $c.append($modSec);

    // Selector de Tarifa de Bebida ($8.000 precio normal vs $6.000 con pizza) cuando aplica
    var tieneTarifaAlterna = (!(prod.precioPuntos && prod.precioPuntos > 0) && prod.precio2 > 0 && Math.abs(prod.precio2 - prod.precio1) > 0.5 &&
        (prod.tipo === "G" || (prod.descripcion && /gaseosa|coca|premio|quatro|sprite|1\.5|p400|agua/i.test(prod.descripcion))));
    if (tieneTarifaAlterna) {
        var $tarifaBox = $("<div id='boxTarifaBebida' class='mt-2 p-2 border border-info rounded bg-light' data-col-precio='" + colPrecioInicial + "'></div>");
        $tarifaBox.append("<div class='small font-weight-bold text-dark mb-1'><i class='fas fa-wine-bottle text-info mr-1'></i>Precio / Tarifa de Gaseosa:</div>");
        var $grpTarifa = $("<div class='btn-group btn-group-sm d-flex' role='group' style='gap:6px;'></div>");
        var $btnP1 = $("<button type='button' class='btn flex-fill font-weight-bold btn-tarifa-bebida' data-col='precio1'></button>")
            .html("<i class='fas fa-tag mr-1'></i>Precio Menú ($ " + formatearPesos(prod.precio1) + ")");
        var $btnP2 = $("<button type='button' class='btn flex-fill font-weight-bold btn-tarifa-bebida' data-col='precio2'></button>")
            .html("<i class='fas fa-pizza-slice mr-1'></i>Tarifa Con Pizza ($ " + formatearPesos(prod.precio2) + ")");

        function actualizarVisualTarifa(col) {
            $tarifaBox.attr("data-col-precio", col);
            $btnP1.toggleClass("btn-primary active text-white", col === "precio1").toggleClass("btn-outline-primary", col !== "precio1");
            $btnP2.toggleClass("btn-success active text-white", col === "precio2").toggleClass("btn-outline-success", col !== "precio2");
            var valCab = (col === "precio2") ? prod.precio2 : prod.precio1;
            $("#lblPrecioCabeceraModal").text("$ " + formatearPesos(valCab));
        }

        $btnP1.on("click", function () { actualizarVisualTarifa("precio1"); });
        $btnP2.on("click", function () { actualizarVisualTarifa("precio2"); });
        actualizarVisualTarifa(colPrecioInicial);
        $grpTarifa.append($btnP1).append($btnP2);
        $tarifaBox.append($grpTarifa);
        $c.append($tarifaBox);
    }

    // Selector de cantidad con entrada numérica manual habilitada (min 1, max 99)
    var $cantBox = $("<div></div>").addClass("mt-2 d-flex align-items-center justify-content-between p-2 bg-light rounded border");
    $cantBox.append("<span class='font-weight-bold'>Cantidad:</span>");
    var $cantControl = $("<div class='d-flex align-items-center' style='gap:6px;'>"
        + "<button class='btn btn-sm btn-outline-secondary' type='button' id='btnMenosModal' title='Restar 1'><i class='fas fa-minus'></i></button>"
        + "<input type='number' id='cantModal' value='1' min='1' max='99' class='form-control form-control-sm text-center font-weight-bold' style='width:65px;' title='Ingrese cantidad numérica manual (1 a 99)'>"
        + "<button class='btn btn-sm btn-outline-secondary' type='button' id='btnMasModal' title='Sumar 1'><i class='fas fa-plus'></i></button>"
        + "</div>");
    $cantBox.append($cantControl);
    $c.append($cantBox);

    $("#modalProductoBody").html($c);

    // Ajustar texto del botón principal según si es creación o edición
    if (esEdicionItem) {
        $("#btnAgregarProductoModal")
            .removeClass("btn-danger").addClass("btn-primary")
            .html("<i class='fas fa-save mr-1'></i> Guardar Cambios");
    } else {
        $("#btnAgregarProductoModal")
            .removeClass("btn-primary").addClass("btn-danger")
            .html("<i class='fas fa-check mr-1'></i> Agregar a Comanda");
    }

    // Si estamos editando un ítem ya presente en la comanda, restaurar todas sus elecciones previas;
    // si es ítem nuevo, inicializar modificadores del sabor preseleccionado una vez montado el DOM.
    if (esEdicionItem) {
        restaurarEstadoDraftEnModal(prod, draftExistente);
    } else {
        var ctxIni = obtenerContextoSaboresModal();
        var idSabIni = ctxIni.esMitades ? (ctxIni.mitad1.id || ctxIni.mitad2.id) : ctxIni.entera.id;
        if (idSabIni > 0) {
            actualizarModificadoresTienda(idSabIni, ctxIni.esMitades ? 1 : 0);
        }
    }

    // Eventos de botones y paneles de modificadores CON y SIN estilo tienda
    $("#btnModTargetToda").on("click", function () {
        actualizarModificadoresTienda(0, 0);
    });
    $("#btnModTargetM1").on("click", function () {
        var ctx = obtenerContextoSaboresModal();
        actualizarModificadoresTienda(ctx.esMitades ? ctx.mitad1.id : 0, 1);
    });
    $("#btnModTargetM2").on("click", function () {
        var ctx = obtenerContextoSaboresModal();
        actualizarModificadoresTienda(ctx.esMitades ? ctx.mitad2.id : 0, 2);
    });
    $("#btnToggleModCon").on("click", function () {
        $("#panelModSin").hide();
        $("#panelModCon").slideToggle(150);
    });
    $("#btnToggleModSin").on("click", function () {
        $("#panelModCon").hide();
        $("#panelModSin").slideToggle(150);
    });
    $("#btnCerrarModCon").on("click", function () {
        $("#panelModCon").slideUp(150);
    });
    $("#btnCerrarModSin").on("click", function () {
        $("#panelModSin").slideUp(150);
    });

    // Control de cantidad numérica manual y botones +/-
    $("#btnMenosModal").on("click", function () {
        var v = parseInt($("#cantModal").val()) || 1;
        if (v > 1) { $("#cantModal").val(v - 1); }
    });
    $("#btnMasModal").on("click", function () {
        var v = parseInt($("#cantModal").val()) || 1;
        if (v < 99) { $("#cantModal").val(v + 1); }
    });
    $("#cantModal").on("input change blur", function (e) {
        var v = parseInt($(this).val());
        if (isNaN(v) || v < 1) {
            if (e.type === "blur") { $(this).val(1); }
        } else if (v > 99) {
            $(this).val(99);
        }
    });

    if (prod.empleado === "S") {
        $("#btnMenosModal, #btnMasModal").prop("disabled", true);
        $("#cantModal").val(1).prop("disabled", true);
    }
}

function restaurarEstadoDraftEnModal(prod, draft) {
    if (!prod || !draft) return;

    $("#cantModal").val(draft.cantidad || 1);

    var selecciones = draft.selecciones || [];
    var mods = draft.modificadores || [];

    // 1. Restaurar respuestas de preguntas forzadas
    if (prod.preguntas && prod.preguntas.length > 0) {
        $.each(prod.preguntas, function (_, preg) {
            var $pBox = $("#modalProductoBody .pregunta-seccion[data-idpregunta='" + preg.idpregunta + "']");
            if (!$pBox.length) return;

            // Emparejar selecciones de esta pregunta (por idpregunta o por pertenencia de opción si idpregunta == 0)
            var selsPreg = $.grep(selecciones, function (s) {
                if (s.idpregunta && s.idpregunta === preg.idpregunta) return true;
                if (!s.idpregunta && preg.opciones) {
                    return preg.opciones.some(function (op) { return op.idproducto === s.idproductoOpcion; });
                }
                return false;
            });

            var permiteDividir = (preg.permiteDividir >= 2 && preg.maximo === 1);
            if (permiteDividir) {
                var esMitad = selsPreg.some(function (s) { return s.mitad === 1 || s.mitad === 2; });
                var $boxEntera = $pBox.find("#box-entera-" + preg.idpregunta);
                var $boxMitades = $pBox.find("#box-mitades-" + preg.idpregunta);

                if (esMitad) {
                    $pBox.attr("data-modo-activo", "mitad");
                    $pBox.find(".selector-modo-mitad label").removeClass("active").find("input").prop("checked", false);
                    $pBox.find(".selector-modo-mitad input[value='mitad']").prop("checked", true).closest("label").addClass("active");
                    $boxEntera.hide();
                    $boxMitades.show();

                    var $gridM1 = $boxMitades.find(".col-mitad:first .opciones-grid");
                    var $gridM2 = $boxMitades.find(".col-mitad:last .opciones-grid");
                    $gridM1.find(".opcion-btn").removeClass("selected");
                    $gridM2.find(".opcion-btn").removeClass("selected");

                    $.each(selsPreg, function (__, s) {
                        if (s.mitad === 1) {
                            $gridM1.find(".opcion-btn[data-idopcion='" + s.idproductoOpcion + "']").addClass("selected");
                            var ingsM1 = $.map($.grep(mods, function (m) {
                                return m.tipo === "ARMA" && m.sobreProducto === s.idproductoOpcion && (m.mitad === 1 || m.mitad === undefined);
                            }), function (m) { return m.idproducto; });
                            renderizarArmaTuPizzaBox($("#arma-box-m1"), s.idproductoOpcion, 1, ingsM1);
                            actualizarModificadoresTienda(s.idproductoOpcion, 1);
                        } else if (s.mitad === 2) {
                            $gridM2.find(".opcion-btn[data-idopcion='" + s.idproductoOpcion + "']").addClass("selected");
                            var ingsM2 = $.map($.grep(mods, function (m) {
                                return m.tipo === "ARMA" && m.sobreProducto === s.idproductoOpcion && (m.mitad === 2 || m.mitad === undefined);
                            }), function (m) { return m.idproducto; });
                            renderizarArmaTuPizzaBox($("#arma-box-m2"), s.idproductoOpcion, 2, ingsM2);
                        }
                    });
                } else {
                    $pBox.attr("data-modo-activo", "entera");
                    var $gridEntera = $boxEntera.find(".opciones-grid");
                    $gridEntera.find(".opcion-btn").removeClass("selected");
                    if (selsPreg.length > 0) {
                        var idEnt = selsPreg[0].idproductoOpcion;
                        $gridEntera.find(".opcion-btn[data-idopcion='" + idEnt + "']").addClass("selected");
                        var ingsEnt = $.map($.grep(mods, function (m) {
                            return m.tipo === "ARMA";
                        }), function (m) { return m.idproducto; });
                        renderizarArmaTuPizzaBox($("#arma-box-entera"), idEnt, 0, ingsEnt);
                        actualizarModificadoresTienda(idEnt, 0);
                    }
                }
            } else if (preg.permiteDividir >= 2 && (preg.maximo > 1 || preg.maximo === 0)) {
                $.each(selsPreg, function (__, s) {
                    var $card = $pBox.find(".opcion-adicion-card[data-idopcion='" + s.idproductoOpcion + "']").first();
                    var fnPorcion = $card.data("setPorcion");
                    if (typeof fnPorcion === "function") {
                        var modoPorcion = (s.mitad === 1 || s.porcion === "m1") ? "m1" : ((s.mitad === 2 || s.porcion === "m2") ? "m2" : "entera");
                        fnPorcion(modoPorcion);
                    }
                });
            } else {
                var $gridReg = $pBox.find(".opciones-grid");
                $gridReg.find(".opcion-btn").removeClass("selected");
                $.each(selsPreg, function (__, s) {
                    $gridReg.find(".opcion-btn[data-idopcion='" + s.idproductoOpcion + "']").addClass("selected");
                });
            }
        });
    }

    // 2. Restaurar modificadores CON y SIN y asegurar panel activo si aplica sabor
    var modsConSin = $.grep(mods, function (m) { return m.tipo === "CON" || m.tipo === "SIN"; });
    var ctxRest = obtenerContextoSaboresModal();
    if (modsConSin.length > 0) {
        modificadoresSeleccionadosModal = $.map(modsConSin, function (m) {
            return {
                mitad: m.mitad || 0,
                tipo: m.tipo,
                idproducto: m.idproducto,
                nombre: m.nombre || ("Opción #" + m.idproducto),
                precio: m.precio >= 0 ? m.precio : 0,
                sobreProducto: m.sobreProducto || 0,
                sobreNombre: m.sobreNombre || (m.mitad === 1 ? "Mitad 1" : (m.mitad === 2 ? "Mitad 2" : "Toda la Pizza"))
            };
        });
        var primerMitad = modificadoresSeleccionadosModal[0].mitad || 0;
        var targetInit = ctxRest.esMitades ? (primerMitad === 2 ? 2 : (primerMitad === 1 ? 1 : 0)) : 0;
        var idSabMod = ctxRest.esMitades
            ? (targetInit === 2 ? (ctxRest.mitad2.id || ctxRest.mitad1.id) : (ctxRest.mitad1.id || ctxRest.mitad2.id))
            : ctxRest.entera.id;
        if (idSabMod > 0) {
            actualizarModificadoresTienda(idSabMod, targetInit);
        }
        renderizarResumenModificadoresModal();
    } else if (ctxRest.esMitades) {
        var idSabDef = ctxRest.mitad1.id || ctxRest.mitad2.id;
        if (idSabDef > 0) {
            actualizarModificadoresTienda(idSabDef, 1);
        }
    } else if (ctxRest.entera && ctxRest.entera.id > 0) {
        actualizarModificadoresTienda(ctxRest.entera.id, 0);
    }
}

function guardarProductoDesdeModal() {
    if (!productoEnEdicion) return;

    var prod = productoEnEdicion;
    if (prod.horario && !evaluarHorarioProducto(prod.horario).enHorario) {
        actualizarEstadoVisualHorariosMenu();
        $("#modalProductoConfig").modal("hide");
        alert(construirMensajeBloqueoHorario(prod.descripcion, prod.horario));
        return;
    }
    var selecciones = [];
    var errorValidacion = null;

    if (productoEnEdicion.preguntas) {
        $.each(productoEnEdicion.preguntas, function (i, preg) {
            if (errorValidacion) return false;

            var $pBox = $(".pregunta-seccion[data-idpregunta='" + preg.idpregunta + "']");
            var permiteDividir = (preg.permiteDividir >= 2 && preg.maximo === 1);
            var tituloPreg = preg.titulo || preg.descripcion || ("Pregunta " + (i + 1));

            if (permiteDividir) {
                var modo = $pBox.attr("data-modo-activo") || "entera";
                if (modo === "entera") {
                    var $selEntera = $pBox.find("#box-entera-" + preg.idpregunta + " .opcion-btn.selected");
                    if (preg.obligaEleccion === 1 && $selEntera.length === 0) {
                        errorValidacion = "Debes seleccionar un sabor completo para: " + tituloPreg;
                        return false;
                    }
                    $selEntera.each(function () {
                        selecciones.push({
                            idpregunta: preg.idpregunta,
                            mitad: 0,
                            idproductoOpcion: parseInt($(this).attr("data-idopcion")),
                            cantidad: 1.0
                        });
                    });
                } else {
                    // Modo mitad y mitad
                    var $selM1 = $pBox.find("#box-mitades-" + preg.idpregunta + " .col-mitad:first .opcion-btn.selected");
                    var $selM2 = $pBox.find("#box-mitades-" + preg.idpregunta + " .col-mitad:last .opcion-btn.selected");

                    if (preg.obligaEleccion === 1) {
                        if ($selM1.length === 0) {
                            errorValidacion = "Debes seleccionar el sabor de la Mitad 1 para: " + tituloPreg;
                            return false;
                        }
                        if ($selM2.length === 0) {
                            errorValidacion = "Debes seleccionar el sabor de la Mitad 2 para: " + tituloPreg;
                            return false;
                        }
                    }

                    if ($selM1.length > 0) {
                        selecciones.push({
                            idpregunta: preg.idpregunta,
                            mitad: 1,
                            idproductoOpcion: parseInt($selM1.attr("data-idopcion")),
                            cantidad: 0.5
                        });
                    }
                    if ($selM2.length > 0) {
                        selecciones.push({
                            idpregunta: preg.idpregunta,
                            mitad: 2,
                            idproductoOpcion: parseInt($selM2.attr("data-idopcion")),
                            cantidad: 0.5
                        });
                    }
                }
            } else if (preg.permiteDividir >= 2 && (preg.maximo > 1 || preg.maximo === 0)) {
                // Adiciones divisibles de Pizza (Entera 100%, Mitad 1 50% o Mitad 2 50%)
                var $adCards = $pBox.find(".opcion-adicion-card");
                var totalSelAd = 0;
                $adCards.each(function () {
                    var porcion = $(this).attr("data-porcion");
                    var idOpcion = parseInt($(this).attr("data-idopcion"));
                    var opDesc = $(this).find(".adicion-titulo").text().trim();
                    if (porcion === "entera") {
                        selecciones.push({
                            idpregunta: preg.idpregunta,
                            mitad: 0,
                            idproductoOpcion: idOpcion,
                            cantidad: 1.0,
                            esAdicion: true,
                            descripcion: opDesc,
                            porcion: "entera"
                        });
                        totalSelAd++;
                    } else if (porcion === "m1") {
                        selecciones.push({
                            idpregunta: preg.idpregunta,
                            mitad: 1,
                            idproductoOpcion: idOpcion,
                            cantidad: 0.5,
                            esAdicion: true,
                            descripcion: opDesc,
                            porcion: "m1"
                        });
                        totalSelAd++;
                    } else if (porcion === "m2") {
                        selecciones.push({
                            idpregunta: preg.idpregunta,
                            mitad: 2,
                            idproductoOpcion: idOpcion,
                            cantidad: 0.5,
                            esAdicion: true,
                            descripcion: opDesc,
                            porcion: "m2"
                        });
                        totalSelAd++;
                    }
                });

                if (preg.obligaEleccion === 1 && preg.minimo > 0 && totalSelAd < preg.minimo) {
                    errorValidacion = "Debes seleccionar al menos " + preg.minimo + " adicion(es) para: " + tituloPreg;
                    return false;
                }
            } else {
                // Pregunta regular o adiciones no divisibles
                var $selReg = $pBox.find(".opciones-grid .opcion-btn.selected");
                var minReqValidar = (preg.obligaEleccion === 1) ? Math.max(1, preg.minimo) : preg.minimo;
                if (minReqValidar === 0 && (prod.tipo === "G" || (prod.descripcion && prod.descripcion.toUpperCase().indexOf("GASEOSA") >= 0)) && preg.maximo === 1) {
                    minReqValidar = 1;
                }
                if (minReqValidar > 0 && $selReg.length < minReqValidar) {
                    errorValidacion = "Debes seleccionar al menos " + minReqValidar + " opcion(es) para: " + tituloPreg;
                    return false;
                }
                $selReg.each(function () {
                    selecciones.push({
                        idpregunta: preg.idpregunta,
                        mitad: 0,
                        idproductoOpcion: parseInt($(this).attr("data-idopcion")),
                        cantidad: 1.0
                    });
                });
            }
        });
    }

    if (errorValidacion) {
        alert(errorValidacion);
        return;
    }

    var cant = parseInt($("#cantModal").val()) || 1;
    var esEmp = (productoEnEdicion.empleado === "S");
    if (esEmp && cant > 1) {
        cant = 1;
    }

    // Recopilar modificadores (Arma tu Pizza $0 y Modificadores Tienda CON/SIN)
    var modificadores = [];

    // 1. Modificadores de Arma tu Pizza (Ingredientes incluidos $0)
    var modoMitadActivo = $(".pregunta-seccion[data-permite-dividir='2']").attr("data-modo-activo") || "entera";
    if (modoMitadActivo === "entera") {
        var $armaEntera = $("#arma-box-entera");
        if ($armaEntera.length > 0 && $armaEntera.is(":visible")) {
            var idSaborEntera = parseInt($armaEntera.attr("data-sabor-id")) || productoEnEdicion.idproducto;
            var ingsSelEnt = $armaEntera.find(".btn-arma-ing.selected");
            if (ingsSelEnt.length === 0) {
                alert("Debes seleccionar al menos 1 ingrediente para Arma tu Pizza.");
                return;
            }
            ingsSelEnt.each(function () {
                modificadores.push({
                    tipo: "ARMA",
                    idproducto: parseInt($(this).attr("data-id")),
                    cantidad: 1.0,
                    sobreProducto: idSaborEntera,
                    mitad: 0,
                    precio: -1
                });
            });
        }
    } else {
        // Mitad 1
        var $armaM1 = $("#arma-box-m1");
        if ($armaM1.length > 0 && $armaM1.is(":visible")) {
            var idSaborM1 = parseInt($armaM1.attr("data-sabor-id")) || productoEnEdicion.idproducto;
            var ingsSelM1 = $armaM1.find(".btn-arma-ing.selected");
            if (ingsSelM1.length === 0) {
                alert("Debes seleccionar al menos 1 ingrediente para Arma tu Pizza en la Mitad 1.");
                return;
            }
            ingsSelM1.each(function () {
                modificadores.push({
                    tipo: "ARMA",
                    idproducto: parseInt($(this).attr("data-id")),
                    cantidad: 0.5,
                    sobreProducto: idSaborM1,
                    mitad: 1,
                    precio: -1
                });
            });
        }
        // Mitad 2
        var $armaM2 = $("#arma-box-m2");
        if ($armaM2.length > 0 && $armaM2.is(":visible")) {
            var idSaborM2 = parseInt($armaM2.attr("data-sabor-id")) || productoEnEdicion.idproducto;
            var ingsSelM2 = $armaM2.find(".btn-arma-ing.selected");
            if (ingsSelM2.length === 0) {
                alert("Debes seleccionar al menos 1 ingrediente para Arma tu Pizza en la Mitad 2.");
                return;
            }
            ingsSelM2.each(function () {
                modificadores.push({
                    tipo: "ARMA",
                    idproducto: parseInt($(this).attr("data-id")),
                    cantidad: 0.5,
                    sobreProducto: idSaborM2,
                    mitad: 2,
                    precio: -1
                });
            });
        }
    }

    // 2. Modificadores Tienda CON y SIN (con mitad exacta: 0 = Toda, 1 = Mitad 1, 2 = Mitad 2)
    if (modificadoresSeleccionadosModal && modificadoresSeleccionadosModal.length > 0) {
        $.each(modificadoresSeleccionadosModal, function (i, m) {
            var cantMod = (modoMitadActivo === "mitad" && (m.mitad === 1 || m.mitad === 2)) ? 0.5 : 1.0;
            modificadores.push({
                tipo: m.tipo,
                idproducto: m.idproducto,
                nombre: m.nombre,
                sobreNombre: m.sobreNombre,
                cantidad: cantMod,
                sobreProducto: m.sobreProducto,
                mitad: (modoMitadActivo === "mitad") ? m.mitad : 0,
                precio: (m.tipo === "SIN") ? 0.0 : -1
            });
        });
    }

    var colPrecioLinea = $("#boxTarifaBebida").length > 0 ? ($("#boxTarifaBebida").attr("data-col-precio") || "precio1") : "precio1";

    var lineaConstruida = {
        idproducto: productoEnEdicion.idproducto,
        cantidad: cant,
        columnaPrecio: colPrecioLinea,
        selecciones: selecciones,
        modificadores: modificadores,
        observacion: (esEmp && empleadoPrecioEmpleadoValidado)
            ? ("[PRECIO EMPLEADO: " + empleadoPrecioEmpleadoValidado.nombre + " (Cód: " + empleadoPrecioEmpleadoValidado.codigo + ")]")
            : "",
        esEmpleado: esEmp,
        precioPuntos: (productoEnEdicion && productoEnEdicion.precioPuntos) ? productoEnEdicion.precioPuntos : 0
    };

    if (indiceLineaEnEdicion >= 0 && indiceLineaEnEdicion < draftLineas.length) {
        draftLineas[indiceLineaEnEdicion] = lineaConstruida;
    } else {
        draftLineas.push(lineaConstruida);
    }
    indiceLineaEnEdicion = -1;
    opcionesModalPendiente = null;

    actualizarBadgePrecioEmpleado();

    $("#modalProductoConfig").modal("hide");
    productoEnEdicion = null;

    cotizarEnVivo();
}

function agregarTodosLosCondimentosRapido() {
    if (!clienteUbicado) {
        alert("¡Atención! Es obligatorio ingresar los datos del cliente y ubicar su dirección en el mapa antes de tomar el pedido.");
        abrirModalMapa();
        return;
    }

    var idCond = 554;
    if (catalogoMenu && catalogoMenu.multimenus) {
        for (var i = 0; i < catalogoMenu.multimenus.length; i++) {
            var items = catalogoMenu.multimenus[i].items || [];
            for (var j = 0; j < items.length; j++) {
                var desc = (items[j].descripcion || "").toLowerCase();
                if (desc.indexOf("todos los condimentos") !== -1) {
                    idCond = items[j].idproducto;
                    break;
                }
            }
        }
    }

    draftLineas.push({
        idproducto: idCond,
        cantidad: 1,
        selecciones: [],
        modificadores: [],
        observacion: "",
        esEmpleado: false,
        precioPuntos: 0
    });
    cotizarEnVivo();
}

/* =========================================================================
   GESTIÓN DE DESCUENTOS Y CUPONES
   ========================================================================= */
function aplicarCodigoCupon() {
    var cupon = $("#txtCodigoCupon").val().trim().toUpperCase();
    if (!cupon) {
        alert("Por favor ingrese un código de cupón o promoción.");
        $("#txtCodigoCupon").focus();
        return;
    }

    $("#btnAplicarCupon").prop("disabled", true).html("<i class='fas fa-spinner fa-spin'></i>");

    $.ajax({
        url: "GetValidarCodigoPromocional?codigopromocional=" + encodeURIComponent(cupon) + "&canal=C"
            + "&productos=" + $.map(draftLineas, function (l) { return l.idproducto; }).join(","),
        dataType: "json",
        type: "GET",
        success: function (data) {
            $("#btnAplicarCupon").prop("disabled", false).html("<i class='fas fa-check'></i> Aplicar");
            if (data && data.respuesta === "OK") {
                if (data.utilizado === "S") {
                    alert("El código promocional '" + cupon + "' YA FUE UTILIZADO.");
                    return;
                }
                descuentoAplicado.tipo = "CUPON";
                descuentoAplicado.codigoPromocional = cupon;
                descuentoAplicado.descuentoPorcentaje = parseFloat(data.descuentoporcentaje) || 0;
                descuentoAplicado.descuentoFijoValor = parseFloat(data.descuentovalor) || 0;
                descuentoAplicado.topeDescuento = parseFloat(data.topedescuento) || 0;
                descuentoAplicado.montoMinimo = parseFloat(data.montominimo) || 0;
                descuentoAplicado.descuentoManual = 0.0;
                descuentoAplicado.motivoDescuento = "CUPÓN: " + cupon + (data.observacion ? (" - " + data.observacion) : (data.nombreoferta ? (" - " + data.nombreoferta) : ""));
                descuentoAplicado.justificacion = "";

                cotizarEnVivo();
                alert("¡Código promocional '" + cupon + "' validado y aplicado con éxito!"
                    + (descuentoAplicado.montoMinimo > 0 ? "\n\nDescuenta a partir de un pedido de $ " + formatearPesos(descuentoAplicado.montoMinimo) + "." : ""));
            } else {
                var motivoError = (data && data.motivo) ? data.motivo : ((data && data.mensaje) ? data.mensaje : "Código promocional no existe o expiró.");
                alert("No es posible aplicar el código: " + motivoError);
            }
        },
        error: function () {
            $("#btnAplicarCupon").prop("disabled", false).html("<i class='fas fa-check'></i> Aplicar");
            // Un código que no se pudo validar no se aplica.
            alert("No fue posible validar el código. Revise la conexión e intente de nuevo.");
        }
    });
}

function verificarRolUsuario() {
    $.ajax({
        url: "ValidarUsuarioAplicacion",
        dataType: "json",
        type: "POST",
        async: false,
        success: function (data) {
            if (data && data.length > 0) {
                var resp = data[0].respuesta;
                usuarioActualSesion = (data[0].nombreusuario || "").trim();

                if (resp === "OKA") {
                    esAdministrador = true;
                    $("#btnAbrirModalDescuentoManual").show();
                    $("#cargarMenu").load("MenuAdm.html", function () {
                        if (usuarioActualSesion) {
                            $("#usuariologin").text(usuarioActualSesion);
                        }
                    });
                } else if (resp === "OK") {
                    esAdministrador = false;
                    $("#btnAbrirModalDescuentoManual").hide();
                    $("#cargarMenu").load("Menu.html", function () {
                        if (usuarioActualSesion) {
                            $("#usuariologin").text(usuarioActualSesion);
                        }
                    });
                } else {
                    // Sesión no válida, expirada o ventana de incógnito sin login (NOK)
                    alert("⚠️ No tiene una sesión de usuario activa en el sistema.\n\nPor favor inicie sesión para tomar pedidos.");
                    window.location.href = "Index.html";
                    return;
                }

                if (usuarioActualSesion) {
                    $("#txtNombreUsuarioSesion").text(usuarioActualSesion);
                    $("#boxUsuarioSesion").css("display", "flex");
                }
            } else {
                alert("⚠️ No fue posible verificar la sesión. Inicie sesión para continuar.");
                window.location.href = "Index.html";
            }
        },
        error: function () {
            alert("⚠️ Error de conexión al validar la sesión del usuario. Redirigiendo a inicio de sesión.");
            window.location.href = "Index.html";
        }
    });
}

function validarVigenciaLogueoSilencioso() {
    $.ajax({
        url: "ValidarUsuarioAplicacion",
        dataType: "json",
        type: "POST",
        success: function (data) {
            var resp = (data && data.length > 0) ? (data[0].respuesta || "") : "";
            if (resp !== "OK" && resp !== "OKA") {
                alert("⚠️ Su sesión ha caducado o ya no es válida en el sistema. Será redirigido al inicio de sesión.");
                window.location.href = "Index.html";
            }
        }
    });
}

function cargarParametrosOperativosPOS() {
    $.getJSON("GetParametro?parametro=MONTOFACTURA", function (data) {
        if (data && data.valornumerico !== undefined) {
            montoFacturaUVT = parseFloat(data.valornumerico) || 0;
        }
    });
    $.getJSON("GetParametro?parametro=PILOTODOMICILIOTERCERIZADO", function (data) {
        if (data && data.valortexto) {
            pilotoDomicilioTercerizadoPOS = String(data.valortexto).trim().toUpperCase();
        }
    });
}

function obtenerTiendasBloqueadasPOS() {
    if (esAdministrador) {
        tiendasBloqueadasPOS = [];
        return;
    }
    $.getJSON("CRUDTiendaBloqueada?idoperacion=5", function (data) {
        tiendasBloqueadasPOS = Array.isArray(data) ? data : [];
    }).fail(function () {
        tiendasBloqueadasPOS = [];
    });
}

function obtenerBloqueoTienda(idTienda) {
    if (esAdministrador || !idTienda || !Array.isArray(tiendasBloqueadasPOS)) {
        return null;
    }
    var idNum = parseInt(idTienda, 10) || 0;
    for (var i = 0; i < tiendasBloqueadasPOS.length; i++) {
        var b = tiendasBloqueadasPOS[i];
        if (!b || (parseInt(b.idtienda, 10) || 0) !== idNum) continue;
        var canalStr = (b.canal || "TODOS").toUpperCase().trim();
        if (!canalStr || canalStr === "TODOS") return b;
        var tokens = canalStr.split(",");
        for (var j = 0; j < tokens.length; j++) {
            var tk = tokens[j].trim();
            if (tk === "C" || tk === "TODOS") return b;
        }
    }
    return null;
}

function esCorreoBasicoValido(correo) {
    if (!correo) return false;
    var limpio = String(correo).trim();
    if (!limpio || /\s/.test(limpio)) return false;
    var arroba = limpio.indexOf("@");
    var ultimoArroba = limpio.lastIndexOf("@");
    if (arroba <= 0 || arroba !== ultimoArroba) return false;
    var punto = limpio.indexOf(".", arroba);
    return (punto > arroba + 1 && !limpio.endsWith("."));
}

function formatearFechaInputDatePOS(raw) {
    if (!raw) return "";
    var txt = String(raw).trim();
    if (!txt || txt.indexOf("1900-01-01") === 0 || txt.indexOf("0000-00-00") === 0) return "";
    var mIso = txt.match(/^(\d{4}-\d{2}-\d{2})/);
    if (mIso) return mIso[1];
    var mLat = txt.match(/^(\d{2})\/(\d{2})\/(\d{4})$/);
    if (mLat) return mLat[3] + "-" + mLat[2] + "-" + mLat[1];
    return "";
}

function consultarMercadeoClientePOS(telefono) {
    var tel = (telefono || "").replace(/\D/g, "");
    var $box = $("#resumenMercadeoClienteComanda");
    if (!/^\d{10}$/.test(tel) || tel === "3000000000") {
        $box.hide().empty();
        return;
    }
    $.getJSON("ObtenerMercadeoCliente?telefono=" + encodeURIComponent(tel), function (data) {
        if (!data || typeof data !== "object") {
            $box.hide().empty();
            return;
        }
        var p30 = parseInt(data.cantidadpedidos30, 10) || 0;
        var p90 = parseInt(data.cantidadpedidos90, 10) || 0;
        var p180 = parseInt(data.cantidadpedidos180, 10) || 0;
        var pqrs = parseInt(data.cantidadpqrs, 10) || 0;
        var ult = (data.fechaultimopedido || "").trim();
        var esp = (data.especialidades || "").trim();
        if (!ult && p30 === 0 && p90 === 0 && p180 === 0 && pqrs === 0 && !esp) {
            $box.hide().empty();
            return;
        }
        var html = "<div class='p-1 rounded border bg-white'>";
        html += "<div class='d-flex flex-wrap align-items-center' style='gap:4px;'>";
        html += "<span class='badge badge-light border text-dark'>30d: <b>" + p30 + "</b></span>";
        html += "<span class='badge badge-light border text-dark'>90d: <b>" + p90 + "</b></span>";
        html += "<span class='badge badge-light border text-dark'>180d: <b>" + p180 + "</b></span>";
        html += "<span class='badge " + (pqrs > 0 ? "badge-danger" : "badge-light border text-muted") + "'>PQRS: <b>" + pqrs + "</b></span>";
        if (ult) {
            html += "<span class='text-muted ml-1'>Últ: <b>" + escHtmlClientePOS(ult) + "</b></span>";
        }
        html += "</div>";
        if (esp) {
            html += "<div class='text-truncate text-secondary mt-1' title='" + escHtmlClientePOS(esp) + "'>"
                + "<i class='fas fa-pizza-slice text-warning mr-1'></i>" + escHtmlClientePOS(esp.replace(/\n+/g, " · "))
                + "</div>";
        }
        html += "</div>";
        $box.html(html).show();
    }).fail(function () {
        $box.hide().empty();
    });
}

function evaluarModalCampanaPromoPOS() {
    var idTienda = idTiendaSeleccionada();
    var productosCsv = $.map(draftLineas || [], function (l) { return l.idproducto; }).join(",");
    var correoCli = ($("#cliEmail").val() || clienteActual.email || "").trim();
    var politicaCli = ($("#chkPoliticaDatos").is(":checked") && clienteActual.politicaDatos === "S") ? "S" : "N";
    var snapKey = [idTienda, clienteActual.idcliente || 0, correoCli, politicaCli, productosCsv].join("|");

    if (campanaPromoRespuestaPOS && campanaPromoRespuestaPOS.key === snapKey) {
        return "PROCEED";
    }

    var respCamp = null;
    $.ajax({
        type: "GET",
        url: "CRUDCampanaPromo",
        data: {
            idoperacion: 14,
            idtienda: idTienda,
            idcliente: clienteActual.idcliente || 0,
            correo: correoCli,
            politica: politicaCli,
            productos: productosCsv
        },
        dataType: "json",
        async: false,
        success: function (data) {
            respCamp = data;
        }
    });

    if (!respCamp || respCamp.aplica !== true) {
        campanaPromoRespuestaPOS = { aplico: false, key: snapKey };
        return "PROCEED";
    }

    var idCamp = parseInt(respCamp.idcampana, 10) || 0;
    var nomCamp = respCamp.nombre || "Campaña Promocional Activa";
    var pregCamp = respCamp.pregunta || "¿El cliente desea participar en esta campaña promocional?";
    var puede = (respCamp.puede === "S");
    var correoEfectivo = (respCamp.correo || correoCli || "").trim();
    var falta = (respCamp.falta || "").trim();

    $("#titModalCampanaPromoPOS").html("<i class='fas fa-ticket-alt mr-2 text-warning'></i>" + escHtmlClientePOS(nomCamp));

    var cuerpoHtml = "<p class='font-weight-bold text-dark mb-2'>" + escHtmlClientePOS(pregCamp) + "</p>";
    if (puede) {
        cuerpoHtml += "<div class='alert alert-success py-2 mb-0 small'>"
            + "<i class='fas fa-envelope-open-text mr-1'></i>El premio/boleta se enviará al correo: <b>" + escHtmlClientePOS(correoEfectivo) + "</b>"
            + "</div>";
        $("#cuerpoModalCampanaPromoPOS").html(cuerpoHtml);
        $("#footerModalCampanaPromoPOS").html(
            "<button type='button' class='btn btn-outline-secondary btn-sm font-weight-bold' id='btnCampanaPromoNoPOS'>No la quiere</button>" +
            "<button type='button' class='btn btn-info btn-sm font-weight-bold px-3' id='btnCampanaPromoSiPOS'><i class='fas fa-check mr-1'></i>Sí la quiere</button>"
        );
        $("#btnCampanaPromoSiPOS").off("click").on("click", function () {
            campanaPromoRespuestaPOS = {
                aplico: true,
                key: snapKey,
                idcampana: idCamp,
                nombre: nomCamp,
                correo: correoEfectivo,
                solicito: "S",
                observacion: ""
            };
            $("#modalCampanaPromoPOS").modal("hide");
            abrirModalConfirmacionPedido();
        });
        $("#btnCampanaPromoNoPOS").off("click").on("click", function () {
            campanaPromoRespuestaPOS = {
                aplico: true,
                key: snapKey,
                idcampana: idCamp,
                nombre: nomCamp,
                correo: correoEfectivo,
                solicito: "N",
                observacion: ""
            };
            $("#modalCampanaPromoPOS").modal("hide");
            abrirModalConfirmacionPedido();
        });
    } else {
        cuerpoHtml += "<div class='alert alert-warning py-2 mb-0 small'>"
            + "<i class='fas fa-exclamation-triangle mr-1'></i><b>No cumple aún para envío automático:</b> "
            + escHtmlClientePOS(falta || "Falta correo electrónico válido o aceptación de política de datos.")
            + "</div>";
        $("#cuerpoModalCampanaPromoPOS").html(cuerpoHtml);
        $("#footerModalCampanaPromoPOS").html(
            "<button type='button' class='btn btn-outline-primary btn-sm font-weight-bold' id='btnCampanaCompletarDatosPOS'><i class='fas fa-edit mr-1'></i>Completar correo / política</button>" +
            "<button type='button' class='btn btn-secondary btn-sm font-weight-bold' id='btnCampanaContinuarSinPremioPOS'>Continuar sin premio</button>"
        );
        $("#btnCampanaCompletarDatosPOS").off("click").on("click", function () {
            campanaPromoRespuestaPOS = null;
            $("#modalCampanaPromoPOS").modal("hide");
            $("#cliEmail").focus();
        });
        $("#btnCampanaContinuarSinPremioPOS").off("click").on("click", function () {
            campanaPromoRespuestaPOS = {
                aplico: true,
                key: snapKey,
                idcampana: idCamp,
                nombre: nomCamp,
                correo: correoEfectivo,
                solicito: "N",
                observacion: falta
            };
            $("#modalCampanaPromoPOS").modal("hide");
            abrirModalConfirmacionPedido();
        });
    }

    $("#modalCampanaPromoPOS").modal("show");
    return "MODAL_SHOWN";
}

/** Id de la tienda marcada, o 0 si no hay ninguna (ya no se asume la 11). */
function idTiendaSeleccionada() {
    return parseInt($("#tiendaSelect").val()) || 0;
}

function consultarTiempoTienda(idTienda) {
    if (!idTienda) {
        idTienda = idTiendaSeleccionada();
    }
    if (!idTienda) {
        tiempoEstimadoTienda = 30;
        $("#txtTiempoTiendaFijo").val("");
        $("#txtModalTiempoEntrega").text("-");
        return;
    }
    $.ajax({
        url: "CRUDTiempoPedido?idoperacion=3&idtienda=" + idTienda + "&canal=POS",
        dataType: "json",
        type: "GET",
        success: function (data) {
            var t = 30;
            if (data && data.tiempopedido && !isNaN(parseInt(data.tiempopedido))) {
                t = parseInt(data.tiempopedido);
            }
            if (t <= 0) t = 30;
            tiempoEstimadoTienda = t;
            $("#txtTiempoTiendaFijo").val(t + " min");
            $("#txtModalTiempoEntrega").text(t + " minutos");
        },
        error: function () {
            tiempoEstimadoTienda = 30;
            $("#txtTiempoTiendaFijo").val("30 min");
            $("#txtModalTiempoEntrega").text("30 minutos");
        }
    });
}

function cargarHorariosProgramados() {
    var $sel = $("#selectHoraProgramada");
    $sel.empty();

    var horaInicio = 11;
    var minInicio = 30;
    var horaFin = 23;
    var minFin = 0;

    var ahora = new Date();
    var minActuales = ahora.getHours() * 60 + ahora.getMinutes();

    // Regla Contact Center: Se requieren al menos 60 minutos de anticipación hacia adelante.
    // Ej: Si son las 5:05 PM (17:05 = 1025 min), 6:00 PM (18:00 = 1080 min) queda excluida (faltan solo 55 min).
    // La primera franja programable disponible será 6:30 PM (18:30 = 1110 min >= 1085 min).
    var minMinimosProgramables = minActuales + 60;

    var hayOpciones = false;
    for (var m = (horaInicio * 60 + minInicio); m <= (horaFin * 60 + minFin); m += 30) {
        if (m >= minMinimosProgramables) {
            var hh = Math.floor(m / 60);
            var mm = m % 60;
            var hhStr = (hh < 10 ? "0" : "") + hh;
            var mmStr = (mm < 10 ? "0" : "") + mm;
            var val24 = hhStr + ":" + mmStr;

            var sufijo = hh >= 12 ? "PM" : "AM";
            var hh12 = hh % 12;
            if (hh12 === 0) hh12 = 12;
            var hh12Str = (hh12 < 10 ? "0" : "") + hh12;
            var texto12 = hh12Str + ":" + mmStr + " " + sufijo;

            $sel.append('<option value="' + val24 + '">' + texto12 + '</option>');
            hayOpciones = true;
        }
    }

    if (!hayOpciones) {
        $sel.append('<option value="">Sin franjas disponibles hoy</option>');
    }
}

function abrirModalDescuentoManual() {
    if (!esAdministrador) {
        alert("Los descuentos manuales solo están autorizados para líderes y administradores. Los asesores deben aplicar cupones u ofertas autorizadas.");
        return;
    }
    if (!resultadoMotor || draftLineas.length === 0) {
        alert("Debe agregar al menos un producto a la comanda antes de aplicar un descuento.");
        return;
    }
    $("#txtValorDescuentoManual").val("");
    $("#txtJustificacionDescuento").val("");
    $("#modalDescuentoManual").modal("show");
}

function guardarDescuentoManualModal() {
    var valDesc = parseFloat($("#txtValorDescuentoManual").val());
    if (isNaN(valDesc) || valDesc <= 0) {
        alert("Debe ingresar un valor de descuento válido mayor a cero.");
        $("#txtValorDescuentoManual").focus();
        return;
    }

    var tipo = $("input[name='rdTipoDesc']:checked").val();
    var motivo = $("#selectMotivoDescuento").val();
    var just = $("#txtJustificacionDescuento").val().trim();

    if (motivo === "Otro" && !just) {
        alert("Para la opción 'Otro Motivo' es obligatorio indicar la justificación.");
        $("#txtJustificacionDescuento").focus();
        return;
    }

    var subtotalActual = (resultadoMotor && resultadoMotor.subtotal) ? resultadoMotor.subtotal : 0;
    var valorPesos = 0;

    if (tipo === "VALOR") {
        valorPesos = valDesc;
    } else {
        // Porcentaje
        if (valDesc > 100) {
            alert("El porcentaje de descuento no puede ser superior al 100%.");
            return;
        }
        valorPesos = (subtotalActual * (valDesc / 100.0));
    }

    if (subtotalActual > 0 && valorPesos > subtotalActual) {
        alert(
            "⚠️ DESCUENTO EXCEDE EL TOTAL\n\n" +
            "El descuento calculado ($ " + formatearPesos(valorPesos) + ") no puede ser superior al subtotal de los productos ($ " + formatearPesos(subtotalActual) + ")."
        );
        $("#txtValorDescuentoManual").focus();
        return;
    }

    descuentoAplicado.tipo = "MANUAL";
    descuentoAplicado.codigoPromocional = "";
    descuentoAplicado.descuentoManual = valorPesos;
    descuentoAplicado.motivoDescuento = motivo + (just ? " (" + just + ")" : "");
    descuentoAplicado.justificacion = just;

    $("#modalDescuentoManual").modal("hide");
    cotizarEnVivo();
}

function removerDescuentoActivo() {
    descuentoAplicado.tipo = "";
    descuentoAplicado.codigoPromocional = "";
    descuentoAplicado.descuentoManual = 0.0;
    descuentoAplicado.descuentoPorcentaje = 0;
    descuentoAplicado.descuentoFijoValor = 0;
    descuentoAplicado.topeDescuento = 0;
    descuentoAplicado.montoMinimo = 0;
    descuentoAplicado.motivoDescuento = "";
    descuentoAplicado.justificacion = "";
    $("#txtCodigoCupon").val("");
    $("#contenedorDescuentoActivo").hide();
    cotizarEnVivo();
}

/* =========================================================================
   TIPOS DE PEDIDO Y FORMAS DE PAGO (Paramétrico BD Contact Center)
   ========================================================================= */
function obtenerTipoPedidoActual() {
    return parseInt($("#tipoPedidoSelect").val()) || 1;
}

function obtenerTipoPagoActual() {
    var $opt = $("#tipoPedidoSelect option:selected");
    var tp = ($opt.attr("data-tipopago") || "").toUpperCase();
    if (tp) return tp;
    return (obtenerTipoPedidoActual() === 4) ? "PV" : "T";
}

function cargarTiposPedidoParametricos() {
    $.getJSON("CRUDTipoPedido?idoperacion=5", function (data) {
        if (Array.isArray(data) && data.length > 0) {
            var $sel = $("#tipoPedidoSelect");
            var valActual = $sel.val() || "1";
            $sel.empty();
            $.each(data, function (i, t) {
                var id = t.idtipopedido || 1;
                var nom = t.nombre || (id === 4 ? "Virtual Recoger" : "Domicilio");
                var tp = (t.tipopago || (id === 4 ? "PV" : "T")).toUpperCase();
                var vd = (t.validadir || (id === 1 ? "S" : "N")).toUpperCase();
                $("<option></option>")
                    .val(id)
                    .attr("data-tipopago", tp)
                    .attr("data-validadir", vd)
                    .text(id + " - " + nom)
                    .appendTo($sel);
            });
            if ($sel.find("option[value='" + valActual + "']").length > 0) {
                $sel.val(valActual);
            }
        }
        cargarFormasPagoParametricas(obtenerTipoPagoActual());
        actualizarEstadoUbicacionUI();
    }).fail(function () {
        cargarFormasPagoParametricas(obtenerTipoPagoActual());
        actualizarEstadoUbicacionUI();
    });
}

function cargarFormasPagoParametricas(tipoPago) {
    var tp = (tipoPago || obtenerTipoPagoActual() || "T").toUpperCase();
    $.getJSON("CRUDFormaPago?idoperacion=6&tipopago=" + encodeURIComponent(tp), function (data) {
        if (data && data.length > 0) {
            catalogoFormasPago = data;
            var $sel = $("#formaPagoSelect");
            var valorActual = $sel.val() || "1";
            $sel.empty();

            $.each(catalogoFormasPago, function (i, fp) {
                var etiqueta = fp.idformapago + " - " + fp.nombre;
                if (fp.idformapago === 2 && !fp.nombre.toLowerCase().includes("datáfono") && !fp.nombre.toLowerCase().includes("datafono")) {
                    etiqueta = fp.idformapago + " - Datáfono (" + fp.nombre + ")";
                } else if (fp.idformapago === 4 && !fp.nombre.toLowerCase().includes("wompi")) {
                    etiqueta = fp.idformapago + " - " + fp.nombre + " (Wompi)";
                }
                var $opt = $("<option></option>")
                    .val(fp.idformapago)
                    .attr("data-virtual", fp.virtual || "N")
                    .attr("data-tipo", fp.tipoformapago || "")
                    .text(etiqueta);
                $sel.append($opt);
            });

            if (tp === "PV") {
                // En Virtual Recoger solo se permite pago virtual (Wompi)
                $sel.val(catalogoFormasPago[0].idformapago);
            } else if ($sel.find("option[value='" + valorActual + "']").length > 0) {
                $sel.val(valorActual);
            } else {
                $sel.val("1");
            }
            ajustarFormaPagoUI();
        }
    }).fail(function (err) {
        console.warn("CRUDFormaPago no disponible dinámicamente, se conserva catálogo base:", err);
    });
}

function esFormaPagoVirtual(idForma) {
    idForma = parseInt(idForma) || parseInt($("#formaPagoSelect").val()) || 1;
    if (catalogoFormasPago && catalogoFormasPago.length > 0) {
        var encontrada = catalogoFormasPago.find(function (f) {
            return (parseInt(f.idformapago) === idForma);
        });
        if (encontrada && encontrada.virtual) {
            return (encontrada.virtual.toUpperCase() === "S");
        }
    }
    var $opt = $("#formaPagoSelect option[value='" + idForma + "']");
    if ($opt.length && $opt.attr("data-virtual")) {
        return ($opt.attr("data-virtual").toUpperCase() === "S");
    }
    return (idForma === 4);
}

function ajustarFormaPagoUI() {
    var idForma = parseInt($("#formaPagoSelect").val()) || 1;
    var esVirtual = esFormaPagoVirtual(idForma);
    if (esVirtual) {
        $("#cajaReemplazoPagoVirtual").slideDown(150);
    } else {
        $("#cajaReemplazoPagoVirtual").slideUp(150);
        resetReemplazoPagoVirtual(false);
    }
    if (idForma === 1 && !esVirtual) {
        // Efectivo: habilita control de pago exacto o con devuelta
        $("#cajaDevueltaComanda").slideDown(150);
        calcularDevuelta();
    } else {
        // Pago virtual / Wompi / transferencia / datáfono: automáticamente pago completo y sin devuelta
        $("input[name='radioModoPagoEfectivo'][value='exacto']").prop("checked", true);
        $("#cajaDevueltaComanda").slideUp(150);
        var total = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
        $("#txtValorPago").val(formatearPesos(total)).prop("disabled", true);
        $("#txtValorDevuelta").val("0").prop("disabled", true);
        $("#lblValorDevuelta").removeClass("text-danger").addClass("text-success").text("Pago Completo ($ " + formatearPesos(total) + ")");
    }
}

function calcularDevuelta(origen) {
    if (!resultadoMotor) return;

    var idForma = parseInt($("#formaPagoSelect").val()) || 1;
    if (idForma !== 1 || esFormaPagoVirtual(idForma)) {
        var totalNoEfectivo = resultadoMotor.total || 0;
        $("input[name='radioModoPagoEfectivo'][value='exacto']").prop("checked", true);
        $("#txtValorPago").val(formatearPesos(totalNoEfectivo)).prop("disabled", true);
        $("#txtValorDevuelta").val("0").prop("disabled", true);
        $("#lblValorDevuelta").removeClass("text-danger").addClass("text-success").text("Pago Completo ($ " + formatearPesos(totalNoEfectivo) + ")");
        return;
    }

    var total = resultadoMotor.total || 0;
    var esModoExacto = $("input[name='radioModoPagoEfectivo']:checked").val() === "exacto";

    if (esModoExacto || origen === "exacto") {
        $("#txtValorPago").val(formatearPesos(total)).prop("disabled", true);
        $("#txtValorDevuelta").val("0").prop("disabled", true);
        $("#lblValorDevuelta").removeClass("text-danger").addClass("text-success").text("Pago Exacto ($ " + formatearPesos(total) + ")");
        return;
    }

    $("#txtValorPago").prop("disabled", false);
    $("#txtValorDevuelta").prop("disabled", false);

    if (origen === "devuelta") {
        // El usuario digitó directamente la devuelta que desea llevar
        var devStr = ($("#txtValorDevuelta").val() || "").toString().replace(/\D/g, "");
        var devVal = parseFloat(devStr) || 0;
        var pagaCon = total + devVal;
        $("#txtValorPago").val(formatearPesos(pagaCon));
        $("#lblValorDevuelta").removeClass("text-danger").addClass("text-success").text("Llevar devuelta de $ " + formatearPesos(devVal));
    } else {
        // El usuario digitó el monto con el que paga el cliente o usó atajo de billete
        var valPagoStr = ($("#txtValorPago").val() || "").toString().replace(/\D/g, "");
        var valPago = parseFloat(valPagoStr) || 0;

        if (valPago >= total) {
            var dev = valPago - total;
            $("#txtValorDevuelta").val(formatearPesos(dev));
            $("#lblValorDevuelta").removeClass("text-danger").addClass("text-success").text("Devuelta: $ " + formatearPesos(dev));
        } else {
            var falta = total - valPago;
            $("#txtValorDevuelta").val("0");
            $("#lblValorDevuelta").removeClass("text-success").addClass("text-danger").text("Faltan $ " + formatearPesos(falta));
        }
    }
}

/* =========================================================================
   COTIZADOR EN VIVO (MOTOR DE PEDIDO SERVER-SIDE)
   ========================================================================= */
/** Cuánto descuenta el cupón aplicado sobre lo que hoy lleva la comanda (sin el domicilio). */
function calcularDescuentoCupon() {
    if (descuentoAplicado.tipo !== "CUPON" || !descuentoAplicado.codigoPromocional) {
        return 0.0;
    }
    var subtotal = 0;
    if (resultadoMotor && resultadoMotor.lineas) {
        $.each(resultadoMotor.lineas, function (i, l) {
            if (l.origen !== "DOMICILIO") {
                subtotal += l.valorTotal;
            }
        });
    }
    var descuento = 0.0;
    if (subtotal >= (descuentoAplicado.montoMinimo || 0)) {
        if (descuentoAplicado.descuentoPorcentaje > 0) {
            descuento = subtotal * (descuentoAplicado.descuentoPorcentaje / 100.0);
        } else if (descuentoAplicado.descuentoFijoValor > 0) {
            descuento = descuentoAplicado.descuentoFijoValor;
        }
        if (descuentoAplicado.topeDescuento > 0 && descuento > descuentoAplicado.topeDescuento) {
            descuento = descuentoAplicado.topeDescuento;
        }
        if (descuento > subtotal) {
            descuento = subtotal;
        }
    }
    return descuento;
}

function cotizarEnVivo() {
    $("#badgeItemCount").text(draftLineas.length + " item(s)");

    if (draftLineas.length === 0) {
        productosFueraHorarioActual = [];
        $("#alertaFueraHorarioComanda").hide().empty();
        $("#listaComanda").html("<p class='text-muted text-center py-4'>La comanda está vacía.<br><small>Selecciona productos en el menú.</small></p>");
        $("#subtotalTxt").text("$ 0");
        $("#descuentoTxt").text("-$ 0");
        $("#domicilioTxt").text("$ 0");
        $("#totalTxt").text("$ 0");
        $("#contenedorDescuentoActivo").hide();
        actualizarCajaPuntosComanda(0);
        $("#btnConfirmarPedido").prop("disabled", true);
        return;
    }

    var idTienda = idTiendaSeleccionada();
    if (!idTienda) {
        // Sin tienda no hay precios ni cobertura que cotizar
        $("#listaComanda").html("<p class='text-danger text-center py-4 font-weight-bold'><i class='fas fa-store mr-1'></i>Seleccione la tienda para cotizar el pedido.</p>");
        $("#btnConfirmarPedido").prop("disabled", true);
        return;
    }
    var idTipoPedido = parseInt($("#tipoPedidoSelect").val()) || 1; // 1 = Domicilio
    var esProg = $("#chkPedidoProgramado").is(":checked");
    var horaProg = esProg ? ($("#selectHoraProgramada").val() || "") : "";

    var descCuponCalculado = calcularDescuentoCupon();

    var solicitud = {
        contexto: {
            idtienda: idTienda,
            canal: "C", // C = Contact Center
            idtipopedido: idTipoPedido,
            programado: esProg,
            horaProgramado: horaProg,
            fechaHora: obtenerFechaHoraColombiaISO()
        },
        cliente: {
            idcliente: clienteActual.idcliente,
            telefono: clienteActual.telefono,
            direccion: clienteActual.direccion
        },
        domicilio: {
            idproducto: (idTipoPedido === 1 && !domicilioExonerado.activo ? 412 : 0),
            valor: 5000.0,
            exonerado: (idTipoPedido === 1 && domicilioExonerado.activo),
            motivo: domicilioExonerado.motivo || "",
            justificacion: domicilioExonerado.justificacion || ""
        },
        descuentos: {
            codigoPromocional: descuentoAplicado.codigoPromocional || "",
            descuentoCupon: descCuponCalculado,
            redimirPuntos: false,
            descuentoManual: descuentoAplicado.descuentoManual || 0.0,
            motivoDescuento: descuentoAplicado.motivoDescuento || ""
        },
        lineas: draftLineas
    };

    $.ajax({
        type: "POST",
        url: "api/motor/cotizar",
        contentType: "application/json;charset=UTF-8",
        data: JSON.stringify(solicitud),
        success: function (res) {
            resultadoMotor = res;
            // El cupón se calcula sobre el subtotal: si acaba de cambiar, se cotiza otra vez con el valor correcto.
            if (Math.abs(calcularDescuentoCupon() - descCuponCalculado) > 0.5) {
                cotizarEnVivo();
                return;
            }
            renderizarComanda(res);
            $("#btnConfirmarPedido").prop("disabled", productosFueraHorarioActual.length > 0);
        },
        error: function (xhr) {
            console.error("Error cotizando pedido:", xhr.responseText);
            $("#btnConfirmarPedido").prop("disabled", true);
        }
    });
}

/**
 * Normaliza y clasifica cada línea hija (sabor, adición, bebida o incluido)
 * para garantizar una visualización clara, destacada y diferenciada en la comanda.
 */
function formatearLineaHijaComanda(h, draftItem) {
    var isInc = (h.origen === "INCLUIDO");
    var descH = (h.descripcion || ("Opción #" + h.idproducto)).trim();

    // 0. Modificadores CON y SIN estilo tienda (origen === "MODIFICADOR")
    if (h.origen === "MODIFICADOR") {
        var isSin = (descH.toUpperCase().indexOf("SIN ") === 0);
        var labelMod = isSin ? "SIN" : "CON";
        var badgeColor = isSin ? "badge-danger" : "badge-success";
        var nombreLimpio = descH.replace(/^(con|sin)\s+/i, "").trim();
        var porcionMod = "Toda";
        if (h.mitad === 1) {
            porcionMod = "Mitad 1";
        } else if (h.mitad === 2) {
            porcionMod = "Mitad 2";
        } else if (h.cantidad < 1.0) {
            porcionMod = "Mitad";
        }
        return {
            tipo: "MODIFICADOR",
            esAdicion: false,
            nombre: (isSin ? "SIN " : "CON ") + nombreLimpio,
            porcion: porcionMod,
            badgeColor: badgeColor,
            precio: h.valorTotal
        };
    }

    // 1. Buscar en selecciones del draft original para rescatar la porción exacta elegida por el asesor
    var metaDraft = null;
    if (draftItem && draftItem.selecciones && draftItem.selecciones.length > 0) {
        // Coincidencia exacta por idproducto Y mitad (si h.mitad está definida)
        for (var k = 0; k < draftItem.selecciones.length; k++) {
            var sel = draftItem.selecciones[k];
            if (sel.idproductoOpcion === h.idproducto) {
                if (h.mitad > 0 && sel.mitad === h.mitad) {
                    metaDraft = sel;
                    break;
                } else if (h.mitad === 0 && (!sel.mitad || sel.mitad === 0)) {
                    metaDraft = sel;
                    break;
                }
            }
        }
        if (!metaDraft) {
            for (var k = 0; k < draftItem.selecciones.length; k++) {
                var sel = draftItem.selecciones[k];
                if (sel.idproductoOpcion === h.idproducto) {
                    metaDraft = sel;
                    break;
                }
            }
        }
    }

    var esAdicion = (metaDraft && metaDraft.esAdicion)
        || h.esAdicion
        || (descH.toLowerCase().indexOf("adici") !== -1)
        || (h.valorTotal > 0 && !isInc);

    if (esAdicion) {
        var porcionVal = (metaDraft && metaDraft.porcion) ? metaDraft.porcion : null;
        var mitadVal = (h.mitad !== undefined && h.mitad > 0)
            ? h.mitad
            : ((metaDraft && metaDraft.mitad !== undefined && metaDraft.mitad > 0) ? metaDraft.mitad : 0);
        var porcionLabel = "Toda (100%)";
        var badgeColor = "badge-dark";

        if (porcionVal === "m1" || mitadVal === 1) {
            porcionLabel = "Mitad 1 (50%)";
            badgeColor = "badge-danger";
        } else if (porcionVal === "m2" || mitadVal === 2) {
            porcionLabel = "Mitad 2 (50%)";
            badgeColor = "badge-primary";
        } else if (porcionVal === "entera" || mitadVal === 0) {
            porcionLabel = "Toda (100%)";
            badgeColor = "badge-dark";
        } else if (h.cantidad < 1.0) {
            porcionLabel = "Mitad (50%)";
            badgeColor = "badge-danger";
        }

        // Limpiar prefijo 'Adición' repetido para que quede limpio junto al badge
        var nombreLimpio = descH.replace(/^adici[oó]n\s+/i, "").trim();

        return {
            tipo: "ADICION",
            esAdicion: true,
            nombre: nombreLimpio,
            porcion: porcionLabel,
            badgeColor: badgeColor,
            precio: h.valorTotal
        };
    } else if (isInc) {
        return {
            tipo: "INCLUIDO",
            esAdicion: false,
            nombre: descH,
            porcion: "",
            badgeColor: "badge-success",
            precio: 0
        };
    } else {
        // Sabor o Bebida regular
        var mitadVal = (h.mitad !== undefined && h.mitad > 0)
            ? h.mitad
            : ((metaDraft && metaDraft.mitad !== undefined && metaDraft.mitad > 0) ? metaDraft.mitad : 0);
        var porcionLabel = "";
        var badgeColor = "";
        if (mitadVal === 1) {
            porcionLabel = "Mitad 1";
            badgeColor = "badge-danger";
        } else if (mitadVal === 2) {
            porcionLabel = "Mitad 2";
            badgeColor = "badge-primary";
        } else if (h.cantidad === 0.5) {
            porcionLabel = "Mitad";
            badgeColor = "badge-secondary";
        }
        return {
            tipo: "OPCION",
            esAdicion: false,
            nombre: descH,
            porcion: porcionLabel,
            badgeColor: badgeColor,
            precio: h.valorTotal
        };
    }
}

function renderizarComanda(res) {
    var $box = $("#listaComanda");
    $box.empty();

    if (!res || !res.lineas) return;

    var hijasMap = {};
    $.each(res.lineas, function (i, l) {
        if (l.refMaster > 0) {
            if (!hijasMap[l.refMaster]) hijasMap[l.refMaster] = [];
            hijasMap[l.refMaster].push(l);
        }
    });

    var draftIdx = 0;
    $.each(res.lineas, function (i, l) {
        if (l.refMaster === 0 && l.origen !== "DOMICILIO") {
            var itemDraftIdx = draftIdx++;
            var $item = $("<div></div>").addClass("item-comanda");
            var hijasDeLinea = hijasMap[l.ref] || [];
            var draftItemActual = draftLineas[itemDraftIdx];

            var $m = $("<div></div>").addClass("item-comanda-maestro");
            var $izqTitulo = $("<span class='d-flex align-items-center flex-wrap' style='gap:4px;'></span>")
                .append("<span>" + l.cantidad + "x " + (l.descripcion || ("Producto #" + l.idproducto)) + "</span>");

            // Atajo rápido directo a la pregunta de Gaseosa ($6.000 / sabor) sin eliminar ni re-ingresar toda la pizza
            if (productoTienePreguntaGaseosa(l.idproducto, hijasDeLinea)) {
                var sinGaseosa = hijasDeLinea.some(function (h) {
                    return h.idproducto === 437 || (h.descripcion || "").toLowerCase().indexOf("no desea gaseosa") !== -1;
                }) || hijasDeLinea.every(function (h) {
                    var d = (h.descripcion || "").toLowerCase();
                    return d.indexOf("1.5") === -1 && d.indexOf("gaseosa") === -1 && d.indexOf("coca") === -1 && d.indexOf("premio") === -1 && d.indexOf("quatro") === -1 && d.indexOf("sprite") === -1;
                });
                var $btnGas = $("<button type='button' class='btn btn-xs btn-gaseosa-rapida " +
                    (sinGaseosa ? "btn-outline-warning text-dark" : "btn-outline-info") +
                    "' title='Ir directo a la pregunta de Gaseosa sin borrar este producto'></button>")
                    .html("<i class='fas fa-wine-bottle mr-1'></i>" + (sinGaseosa ? "+ Gaseosa $6k" : "Gaseosa"))
                    .on("click", function (e) {
                        e.stopPropagation();
                        abrirModalEdicionItemDraft(itemDraftIdx, { enfocarGaseosa: true });
                    });
                $izqTitulo.append($btnGas);
            } else if (draftItemActual && draftItemActual.columnaPrecio === "precio2") {
                $izqTitulo.append("<span class='badge badge-success' style='font-size:0.68rem;'>Tarifa Con Pizza</span>");
            }

            $m.append($izqTitulo);

            var $der = $("<span class='d-inline-flex align-items-center flex-nowrap'></span>")
                .append("<span>$ " + formatearPesos(l.valorTotal) + "</span>");
            var $edit = $("<i class='fas fa-edit btn-editar-item ml-2' title='Editar opciones, gaseosa, precio o cantidad sin eliminar el producto'></i>").on("click", function () {
                abrirModalEdicionItemDraft(itemDraftIdx);
            });
            var $del = $("<i class='fas fa-trash-alt btn-eliminar-item ml-2' title='Quitar producto'></i>").on("click", function () {
                eliminarItemDraft(itemDraftIdx);
            });
            $der.append($edit).append($del);
            $m.append($der);
            $item.append($m);

            if (hijasMap[l.ref]) {
                var draftItem = draftLineas[itemDraftIdx];
                $.each(hijasMap[l.ref], function (j, h) {
                    var info = formatearLineaHijaComanda(h, draftItem);
                    if (info.tipo === "ADICION") {
                        var $h = $("<div></div>").addClass("item-comanda-adicion");
                        var $izq = $("<div></div>").addClass("d-flex align-items-center flex-wrap");
                        $izq.append("<span class='badge badge-warning text-dark mr-1 font-weight-bold' style='font-size:0.70rem;'><i class='fas fa-plus-circle text-danger mr-1'></i>Adición</span>");
                        $izq.append("<span class='badge " + info.badgeColor + " mr-1' style='font-size:0.68rem;'>" + info.porcion + "</span>");
                        $izq.append("<b class='text-dark'>" + info.nombre + "</b>");
                        $h.append($izq);
                        $h.append("<span class='text-danger font-weight-bold ml-auto'>+$ " + formatearPesos(info.precio) + "</span>");
                        $item.append($h);
                    } else if (info.tipo === "INCLUIDO") {
                        var $h = $("<div></div>").addClass("item-comanda-incluido");
                        $h.append("<span><span class='badge badge-success mr-1' style='font-size:0.68rem;'><i class='fas fa-check mr-1'></i>Incluye</span> " + info.nombre + "</span>");
                        $h.append("<span>$ 0</span>");
                        $item.append($h);
                    } else if (info.tipo === "MODIFICADOR") {
                        var $h = $("<div></div>").addClass("item-comanda-hija");
                        var isSin = (info.nombre.indexOf("SIN ") === 0);
                        var badgeIcon = isSin ? "<i class='fas fa-thumbs-down mr-1'></i>" : "<i class='fas fa-thumbs-up mr-1'></i>";
                        var prefBadge = "<span class='badge " + info.badgeColor + " mr-1' style='font-size:0.68rem;'>" + badgeIcon + (isSin ? "SIN" : "CON") + "</span> ";
                        if (info.porcion && info.porcion !== "Toda") {
                            prefBadge += "<span class='badge badge-secondary mr-1' style='font-size:0.65rem;'>" + info.porcion + "</span> ";
                        }
                        $h.append("<span>" + prefBadge + "<span class='text-dark font-weight-bold'>" + info.nombre + "</span></span>");
                        $h.append("<span>" + (info.precio > 0 ? "+$ " + formatearPesos(info.precio) : "$ 0") + "</span>");
                        $item.append($h);
                    } else {
                        var $h = $("<div></div>").addClass("item-comanda-hija");
                        var prefBadge = info.porcion ? ("<span class='badge " + info.badgeColor + " mr-1' style='font-size:0.68rem;'>" + info.porcion + "</span>") : "<span class='text-muted mr-1'>•</span> ";
                        $h.append("<span>" + prefBadge + "<span class='text-dark font-weight-bold'>" + info.nombre + "</span></span>");
                        $h.append("<span>" + (info.precio > 0 ? "+$ " + formatearPesos(info.precio) : "$ 0") + "</span>");
                        $item.append($h);
                    }
                });
            }

            $box.append($item);
        }
    });

    var domVal = 0;
    $.each(res.lineas, function (i, l) {
        if (l.origen === "DOMICILIO") domVal += l.valorTotal;
    });

    $("#subtotalTxt").text("$ " + formatearPesos(res.subtotal - domVal));
    var idTipoPedActual = parseInt($("#tipoPedidoSelect").val()) || 1;
    if (idTipoPedActual === 1) {
        if (domicilioExonerado.activo) {
            $("#badgeDomicilioExonerado").show();
            $("#btnExonerarDomicilio").hide();
            $("#btnRestaurarDomicilio").show();
            $("#domicilioTxt").html("<span class='text-muted mr-1' style='text-decoration:line-through; font-size: 0.82rem;'>$ 5.000</span><span class='text-success font-weight-bold'>$ 0</span>");
        } else {
            $("#badgeDomicilioExonerado").hide();
            $("#btnExonerarDomicilio").show();
            $("#btnRestaurarDomicilio").hide();
            $("#domicilioTxt").text("$ " + formatearPesos(domVal > 0 ? domVal : 5000));
        }
    } else {
        $("#badgeDomicilioExonerado").hide();
        $("#btnExonerarDomicilio").hide();
        $("#btnRestaurarDomicilio").hide();
        $("#domicilioTxt").text("$ 0");
    }
    $("#descuentoTxt").text("-$ " + formatearPesos(res.descuento));
    $("#totalTxt").text("$ " + formatearPesos(res.total));

    if (reemplazoPagoVirtualState.validado && Math.abs(reemplazoPagoVirtualState.valorValidado - res.total) > 0.01) {
        resetReemplazoPagoVirtual(true);
        $("#resValidacionReemplazoPago")
            .removeClass("text-success").addClass("text-danger font-weight-bold")
            .html("<i class='fas fa-exclamation-triangle mr-1'></i> El total cambió a $" + formatearPesos(res.total) + "; vuelva a validar el pedido origen.")
            .show();
    }

    // Estado visual del Descuento activo
    if (res.descuento > 0) {
        var textoDesc = "Descuento aplicado: -$ " + formatearPesos(res.descuento);
        if (descuentoAplicado.tipo === "CUPON") {
            textoDesc = "Cupón " + descuentoAplicado.codigoPromocional + ": -$ " + formatearPesos(res.descuento);
        } else if (descuentoAplicado.tipo === "MANUAL") {
            textoDesc = "Descuento manual: -$ " + formatearPesos(res.descuento) + " (" + (descuentoAplicado.motivoDescuento || "Auditoría") + ")";
        }
        $("#lblDetalleDescuentoActivo").html("<i class='fas fa-tag mr-1'></i>" + textoDesc);
        $("#contenedorDescuentoActivo").css("display", "flex");
    } else {
        $("#contenedorDescuentoActivo").hide();
    }

    // Advertencias específicas de cupones o motor
    productosFueraHorarioActual = [];
    if (res.advertencias && res.advertencias.length > 0) {
        $.each(res.advertencias, function (idx, adv) {
            if (adv.codigo === "CUPON_RECHAZADO") {
                alert("⚠️ AVISO DEL CUPÓN:\n" + adv.mensaje);
            } else if (adv.codigo === "FUERA_DE_HORARIO") {
                productosFueraHorarioActual.push(adv.mensaje || ("Producto #" + adv.idproducto + " fuera de horario."));
            }
        });
    }
    if (productosFueraHorarioActual.length > 0) {
        $("#alertaFueraHorarioComanda")
            .html("<i class='fas fa-ban mr-1'></i>Pedido bloqueado por horario: retire el producto fuera de horario.<br><small>"
                + productosFueraHorarioActual.join("<br>") + "</small>")
            .show();
    } else {
        $("#alertaFueraHorarioComanda").hide().empty();
    }

    // Actualizar valor pago por defecto si está vacío
    var valPagoStr = ($("#txtValorPago").val() || "").toString().replace(/\D/g, "");
    if (!valPagoStr || parseFloat(valPagoStr) === 0) {
        $("#txtValorPago").val(formatearPesos(res.total));
    }
    calcularDevuelta();

    // Actualizar estado de Puntos Pizza en Comanda
    var totalPtsReq = calcularPuntosRequeridosComanda();
    actualizarCajaPuntosComanda(totalPtsReq);
}

function eliminarItemDraft(index) {
    if (index >= 0 && index < draftLineas.length) {
        draftLineas.splice(index, 1);
        var quedanEmpleados = draftLineas.some(function (l) { return l.esEmpleado; });
        if (!quedanEmpleados) {
            empleadoPrecioEmpleadoValidado = null;
        }
        actualizarBadgePrecioEmpleado();
        var totalPtsReq = calcularPuntosRequeridosComanda();
        actualizarCajaPuntosComanda(totalPtsReq);
        cotizarEnVivo();
    }
}

/* =========================================================================
   MODAL DE RESUMEN Y CONFIRMACIÓN DE PEDIDO (Reemplaza confirm simple)
   ========================================================================= */
function abrirModalConfirmacionPedido() {
    if (!idTiendaSeleccionada()) {
        alert("Seleccione la tienda a la que va el pedido.");
        $("#tiendaSelect").focus();
        return;
    }

    var blqTiendaConfirm = obtenerBloqueoTienda(idTiendaSeleccionada());
    if (blqTiendaConfirm) {
        alert(
            "⛔ TIENDA TEMPORALMENTE BLOQUEADA\n\n" +
            "La tienda seleccionada («" + ($("#tiendaSelect option:selected").text() || blqTiendaConfirm.nombre || idTiendaSeleccionada()) + "») está bloqueada para Contact Center.\n" +
            (blqTiendaConfirm.comentario ? ("Motivo/Observación: " + blqTiendaConfirm.comentario + "\n") : "") +
            "\nSeleccione otra tienda habilitada antes de despachar."
        );
        $("#tiendaSelect").focus();
        return;
    }

    if (marcacionActiva && marcacionActiva.idmarcacion > 0 && (!marcacionActiva.observacion || !String(marcacionActiva.observacion).trim())) {
        alert("⚠️ OBSERVACIÓN OBLIGATORIA DE MARCACIÓN\n\nDebe ingresar el ID de orden externa u observación para la plataforma «" + (marcacionActiva.nombremarcacion || "Externa") + "».");
        abrirModalMarcacionPlataforma();
        return;
    }

    if (!clienteUbicado) {
        alert("¡Atención! Debe ubicar al cliente en el mapa antes de despachar el pedido.");
        abrirModalMapa();
        return;
    }

    if (!resultadoMotor || draftLineas.length === 0) {
        alert("La comanda no tiene productos para despachar.");
        return;
    }

    if (productosFueraHorarioActual.length > 0) {
        alert("⛔ PRODUCTO FUERA DE HORARIO\n\nNo es posible confirmar ni despachar el pedido mientras contenga productos fuera de su horario permitido:\n\n• "
            + productosFueraHorarioActual.join("\n• "));
        return;
    }

    // Regla de Puntos Pizza: validación obligatoria antes de confirmar
    var totalPtsReq = calcularPuntosRequeridosComanda();
    if (totalPtsReq > 0 && puntosRedimidos < totalPtsReq) {
        alert("⚠️ CONDICIONAL OBLIGATORIO: REDENCIÓN DE PUNTOS PIZZA\n\n"
            + "El pedido contiene productos que requieren " + totalPtsReq + " puntos de fidelización.\n"
            + "Puntos redimidos hasta el momento: " + puntosRedimidos + " pts.\n\n"
            + "Por favor realice la redención de puntos con el código enviado al cliente antes de continuar.");
        abrirModalRedencionPuntos();
        return;
    }

    sincronizarDatosCliente();

    // Regla obligatoria Contact Center: el teléfono debe tener exactamente 10 dígitos numéricos
    var telConfirm = ($("#telcelular").val() || "").replace(/\D/g, "").slice(0, 10);
    $("#telcelular").val(telConfirm);
    clienteActual.telefono = telConfirm;
    if (!/^\d{10}$/.test(telConfirm) || telConfirm === "3000000000") {
        alert("⚠️ TELÉFONO INVÁLIDO O INCOMPLETO\n\nEl número de teléfono del cliente es obligatorio y debe tener exactamente 10 dígitos numéricos (ej: 3001234567 o 604xxxxxxx). Actualmente tiene " + telConfirm.length + " dígito(s).\n\nPor favor corríjalo antes de continuar.");
        $("#telcelular").focus();
        return;
    }

    // Validación #2: Nombre real del cliente obligatorio (para todos los tipos de pedido)
    var nomClienteConfirm = ($("#cliNombres").val() || "").trim();
    if (!nomClienteConfirm || nomClienteConfirm.toLowerCase() === "cliente mostrador") {
        alert("⚠️ NOMBRE DEL CLIENTE OBLIGATORIO\n\nPor favor ingrese el nombre del cliente antes de confirmar el pedido.");
        $("#cliNombres").focus();
        return;
    }

    // Regla Light para Virtual Recoger (4) vs Validación #3 de Dirección y Municipio en Domicilio (1)
    var tipoPedConf = obtenerTipoPedidoActual();
    var idFormaSel = parseInt($("#formaPagoSelect").val()) || 1;
    if (tipoPedConf === 1) {
        if ($("#chkModoDirNomenclatura").is(":checked")) {
            var $optNom = $("#cliNomenclatura option:selected");
            var viaNom = ($("#cliNomenclatura").val() || "").trim();
            var idNom = parseInt($optNom.attr("data-id")) || 0;
            var tieneVia = (idNom > 0 || viaNom !== "");
            var n1 = ($("#cliNumNomen1").val() || "").trim();
            var n2 = ($("#cliNumNomen2").val() || "").trim();
            var n3 = ($("#cliNumNomen3").val() || "").trim();
            if (!tieneVia || !n1 || !n2 || !n3) {
                var faltantes = [];
                if (!tieneVia) faltantes.push("Vía (Calle / Carrera)");
                if (!n1) faltantes.push("Número principal");
                if (!n2) faltantes.push("Cruce (#)");
                if (!n3) faltantes.push("Placa (-)");
                alert(
                    "⚠️ NOMENCLATURA DE DIRECCIÓN INCOMPLETA\n\n" +
                    "Falta diligenciar: " + faltantes.join(", ") + ".\n\n" +
                    "• Si la dirección usa formato Calle/Carrera # Cruce - Placa, complete la casilla faltante.\n" +
                    "• Si es conjunto, vereda, centro comercial o dirección especial, desmarque la casilla «Armar por casillas» para escribirla en texto libre."
                );
                if (!tieneVia) { $("#cliNomenclatura").focus(); }
                else if (!n1) { $("#cliNumNomen1").focus(); }
                else if (!n2) { $("#cliNumNomen2").focus(); }
                else { $("#cliNumNomen3").focus(); }
                return;
            }
        } else {
            var dirLibre = ($("#cliDireccion").val() || "").trim();
            if (!dirLibre || dirLibre === "Mostrador Directo" || dirLibre === "Recoger en Tienda") {
                alert("⚠️ DIRECCIÓN OBLIGATORIA\n\nPara pedidos a Domicilio debe ingresar la dirección completa de entrega.");
                $("#cliDireccion").focus();
                return;
            }
        }
        var munSel = ($("#cliMunicipio").val() || "").trim();
        if (!munSel) {
            alert("⚠️ MUNICIPIO OBLIGATORIO\n\nPor favor seleccione el municipio de entrega.");
            $("#cliMunicipio").focus();
            return;
        }
    } else {
        if (!esFormaPagoVirtual(idFormaSel)) {
            alert("⚠️ FORMA DE PAGO INVÁLIDA\n\nPara pedidos de tipo Virtual Recoger (Para Llevar) únicamente se permite Pago Virtual (Link de Pago Wompi).");
            cargarFormasPagoParametricas("PV");
            return;
        }
    }

    // Validación #8: Tope de descuento vs total/subtotal de productos
    var subtotalProductosConf = 0;
    if (resultadoMotor && resultadoMotor.lineas) {
        $.each(resultadoMotor.lineas, function (i, l) {
            if (l.origen !== "DOMICILIO") {
                subtotalProductosConf += (parseFloat(l.valorTotal) || 0);
            }
        });
    }
    if (descuentoAplicado.tipo === "MANUAL" && subtotalProductosConf > 0 && (parseFloat(descuentoAplicado.descuentoManual) || 0) > subtotalProductosConf) {
        alert(
            "⚠️ DESCUENTO MANUAL EXCEDE EL SUBTOTAL\n\n" +
            "El descuento manual aplicado ($ " + formatearPesos(descuentoAplicado.descuentoManual) + ") es mayor al subtotal de los productos ($ " + formatearPesos(subtotalProductosConf) + ").\n\n" +
            "Por favor ajuste o retire el descuento antes de confirmar."
        );
        return;
    }
    if (descuentoAplicado.tipo === "CUPON" && subtotalProductosConf > 0 && descuentoAplicado.descuentoFijoValor > subtotalProductosConf) {
        var sobranteCupon = parseFloat(descuentoAplicado.descuentoFijoValor) - subtotalProductosConf;
        alert(
            "ℹ️ AVISO SALDO DE CUPÓN / OFERTA\n\n" +
            "El valor del bono ($ " + formatearPesos(descuentoAplicado.descuentoFijoValor) + ") supera el subtotal de los productos ($ " + formatearPesos(subtotalProductosConf) + ").\n" +
            "Se aplicarán $ " + formatearPesos(subtotalProductosConf) + " y quedará un saldo remanente de $ " + formatearPesos(sobranteCupon) + "."
        );
    }

    // Validar paramétricamente Formas de Pago Virtuales (Wompi, etc.: virtual = 'S')
    if (esFormaPagoVirtual(idFormaSel)) {
        var polAceptada = $("#chkPoliticaDatos").is(":checked") && (clienteActual.politicaDatos === "S");
        if (!polAceptada) {
            alert(
                "⚠️ CONDICIONAL OBLIGATORIO: PAGO VIRTUAL\n\n" +
                "La forma de pago seleccionada es VIRTUAL y requiere obligatoriamente que el cliente acepte la Política de Tratamiento de Datos (Habeas Data) para enviarle el link de pago por WhatsApp y correo electrónico.\n\n" +
                "Por favor active la casilla «Acepta Política de Datos» antes de confirmar."
            );
            $("#chkPoliticaDatos").focus();
            return;
        }
        var telCel = telConfirm;
        if (!/^\d{10}$/.test(telCel)) {
            alert("⚠️ CUIDADO: Para formas de pago virtual debe diligenciar un número de teléfono celular válido de 10 dígitos para enviar el enlace de pago.");
            $("#telcelular").focus();
            return;
        }
    } else if (idFormaSel === 1) {
        // Efectivo: si es "Con Devuelta", el valor con el que paga debe ser >= total del pedido
        var totalPed = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
        var esModoExacto = $("input[name='radioModoPagoEfectivo']:checked").val() === "exacto";
        if (!esModoExacto) {
            var valPagoStr = ($("#txtValorPago").val() || "").toString().replace(/\D/g, "");
            var valPago = parseFloat(valPagoStr) || 0;
            if (valPago < totalPed) {
                alert(
                    "⚠️ VALOR DE PAGO INSUFICIENTE\n\n" +
                    "El monto con el que paga el cliente ($ " + formatearPesos(valPago) + ") debe ser mayor o igual al total del pedido ($ " + formatearPesos(totalPed) + ").\n\n" +
                    "Ajuste el valor en «Paga con», indique la devuelta o seleccione «Paga Exacto»."
                );
                $("#txtValorPago").focus();
                return;
            }
        }
    }

    // Validar facturación electrónica si fue solicitada
    if (clienteActual.clientesiniden === "N") {
        if (!clienteActual.identificacion || clienteActual.identificacion === "222222222222") {
            alert("Para factura electrónica DIAN debe ingresar el número de identificación (Cédula o NIT).");
            $("#cliIdentificacion").focus();
            return;
        }
        // La DIAN la rechaza con puntos, guiones o espacios; las letras sí valen (pasaportes).
        if (!/^[A-Za-z0-9]+$/.test(clienteActual.identificacion)) {
            alert("La identificación para factura electrónica va sin puntos, guiones ni espacios: solo números (o letras y números si es pasaporte).");
            $("#cliIdentificacion").focus();
            return;
        }
        if (!clienteActual.nombrecompania) {
            alert("Para factura electrónica DIAN debe ingresar el nombre o la razón social.");
            $("#cliNombreCompania").focus();
            return;
        }
        if (!clienteActual.emailfact) {
            alert("Para factura electrónica DIAN debe ingresar el correo electrónico de facturación.");
            $("#cliEmailFacturacion").focus();
            return;
        }
        if (!esCorreoBasicoValido(clienteActual.emailfact)) {
            alert("⚠️ CORREO DE FACTURACIÓN INVÁLIDO\n\nPor favor verifique que el correo electrónico de facturación tenga formato válido (ej: nombre@dominio.com).");
            $("#cliEmailFacturacion").focus();
            return;
        }
        if (clienteActual.idtipopersona === 1 && clienteActual.identificacion.length !== 9) {
            var seguirNit = confirm(
                "⚠️ VERIFICAR NIT DE PERSONA JURÍDICA\n\n" +
                "La identificación ingresada («" + clienteActual.identificacion + "») corresponde a Persona Jurídica y tiene " +
                clienteActual.identificacion.length + " caracteres (lo habitual en Colombia es NIT de 9 dígitos sin dígito de verificación).\n\n" +
                "¿Desea continuar de todas formas?"
            );
            if (!seguirNit) {
                $("#cliIdentificacion").focus();
                return;
            }
        }
    }

    // Validación #6: Avisos de monto — 5 UVT (MONTOFACTURA) y Venta Empresarial (> $200.000)
    var totalConfirmarMonto = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
    if (montoFacturaUVT > 0 && totalConfirmarMonto > montoFacturaUVT && !avisoMontoFacturaDado) {
        avisoMontoFacturaDado = true;
        alert(
            "📄 AVISO FACTURA ELECTRÓNICA (SUPERIOR A 5 UVT)\n\n" +
            "El pedido ($ " + formatearPesos(totalConfirmarMonto) + ") supera el monto parametrizado de 5 UVT ($ " + formatearPesos(montoFacturaUVT) + "), por lo tanto se deberá generar factura electrónica.\n\n" +
            "Si el cliente requiere factura a su nombre, active la casilla «Factura Electrónica (DIAN)»."
        );
    }

    if (totalConfirmarMonto > 200000 && ventaEmpresarialConfirmada === null) {
        $("#txtMontoVentaEmpresarialPOS").text("$ " + formatearPesos(totalConfirmarMonto));
        $("#modalVentaEmpresarialPOS").modal("show");
        return;
    }

    // Validación #9: Campaña Promocional Activa (pregunta antes de despachar si lleva producto de campaña)
    if (evaluarModalCampanaPromoPOS() === "MODAL_SHOWN") {
        return;
    }

    // 1. Cabecera y Tienda
    var nombreTiendaSel = $("#tiendaSelect option:selected").text();
    $("#txtModalTiendaDestino").html("<i class='fas fa-store mr-1'></i>" + nombreTiendaSel);

    // 2. Datos del Cliente y Entrega
    if (contingenciaTiendaForzada && tiendaCoberturaCliente) {
        $("#bannerAlertaContingenciaTienda").html(
            "<i class='fas fa-exclamation-triangle mr-2 text-warning'></i>" +
            "<span><b>Atención Contingencia:</b> Este pedido a domicilio será despachado desde <b>" +
            nombreTiendaSel + "</b>, aunque la dirección pertenece a la cobertura de <b>" +
            tiendaCoberturaCliente.nombre + "</b>.</span>"
        ).show();
    } else {
        $("#bannerAlertaContingenciaTienda").hide();
    }

    // Alerta de Pedidos Duplicados Hoy en Modal de Confirmación
    if (pedidosClienteHoy && pedidosClienteHoy.length > 0) {
        var htmlDupl = "<div class='d-flex align-items-center mb-1'>" +
            "<i class='fas fa-exclamation-triangle mr-2 text-danger' style='font-size: 1.2rem;'></i>" +
            "<div>" +
            "<strong class='text-danger'>¡ADVERTENCIA! EL CLIENTE YA REGISTRA " + pedidosClienteHoy.length + " PEDIDO(S) HOY:</strong>" +
            "</div></div><div class='pl-3'>";
        $.each(pedidosClienteHoy, function(i, p) {
            htmlDupl += "<div class='small text-dark font-weight-bold'>&bull; Pedido #" + p.idpedido + " (" + (p.hora || "") + ") &middot; $" + formatearPesos(p.total) + " &middot; " + (p.tienda || "") + " [" + (p.estado || "") + "]</div>";
        });
        htmlDupl += "</div><div class='mt-1 small text-danger font-italic'>Por favor confirme que no sea un pedido duplicado antes de despachar.</div>";
        $("#bannerAlertaPedidoDuplicadoModal").html(htmlDupl).show();
    } else {
        $("#bannerAlertaPedidoDuplicadoModal").hide().empty();
    }

    var nomCompleto = clienteActual.nombres + (clienteActual.apellidos ? " " + clienteActual.apellidos : "");
    $("#txtModalClienteNombre").text(nomCompleto);
    $("#txtModalClienteTel").text(clienteActual.telefono);
    $("#txtModalClienteDir").text(clienteActual.direccion);
    $("#txtModalClienteMun").text(clienteActual.municipio || "Medellín");
    $("#txtModalClienteBarrio").text(clienteActual.zona || "No especificado");
    $("#txtModalClienteObs").text(clienteActual.observacion || "Sin observaciones especiales");
    $("#txtModalCoords").text(clienteActual.latitud.toFixed(6) + ", " + clienteActual.longitud.toFixed(6));
    $("#txtModalDistancia").text(clienteActual.distanciatienda ? clienteActual.distanciatienda.toFixed(1) + " km" : "-");

    // 3. Facturación Electrónica DIAN
    if (clienteActual.clientesiniden === "N") {
        $("#badgeModalFacturaTipo").removeClass("badge-info").addClass("badge-primary").text("Factura Electrónica (DIAN)");
        $("#txtModalFactTipoPersona").text(clienteActual.idtipopersona === 1 ? "1 - Persona Jurídica (NIT)" : "2 - Persona Natural (Cédula)");
        $("#txtModalFactIdentificacion").text(clienteActual.identificacion);
        $("#txtModalFactNombre").text(clienteActual.nombrecompania);
        $("#txtModalFactEmail").text(clienteActual.emailfact);
        $("#bodyModalFactura").show();
    } else {
        $("#badgeModalFacturaTipo").removeClass("badge-primary").addClass("badge-secondary").text("Consumidor Final (Sin Identificación)");
        $("#txtModalFactTipoPersona").text("No aplica");
        $("#txtModalFactIdentificacion").text("222222222222");
        $("#txtModalFactNombre").text("No aplica");
        $("#txtModalFactEmail").text("No registrado (Consumidor Final)");
    }

    // 4. Condiciones Operativas
    var tipoPedTxt = $("#tipoPedidoSelect option:selected").text();
    $("#txtModalTipoPedido").text(tipoPedTxt);
    $("#txtModalTiempoEntrega").text(tiempoEstimadoTienda + " minutos");

    var esProg = $("#chkPedidoProgramado").is(":checked");
    if (esProg) {
        var hProg = $("#selectHoraProgramada option:selected").text() || "Hora no definida";
        $("#txtModalProgramacion").removeClass("badge-success").addClass("badge-warning text-dark").html("<i class='far fa-clock mr-1'></i>Programado para: <b>" + hProg + "</b>");
    } else {
        $("#txtModalProgramacion").removeClass("badge-warning text-dark").addClass("badge-success").html("<i class='fas fa-bolt mr-1'></i>Para Inmediato (Ya)");
    }

    // 5. Tabla de Comanda Detallada
    if (empleadoPrecioEmpleadoValidado) {
        $("#txtModalBeneficiarioEmpleado").text(
            empleadoPrecioEmpleadoValidado.nombre + " (CC: " + empleadoPrecioEmpleadoValidado.cedula + ") - Código: " + empleadoPrecioEmpleadoValidado.codigo
        );
        $("#boxModalPrecioEmpleado").show();
    } else {
        $("#boxModalPrecioEmpleado").hide();
    }

    var $tbody = $("#tbodyModalComanda");
    $tbody.empty();

    var hijasMap = {};
    $.each(resultadoMotor.lineas, function (i, l) {
        if (l.refMaster > 0) {
            if (!hijasMap[l.refMaster]) hijasMap[l.refMaster] = [];
            hijasMap[l.refMaster].push(l);
        }
    });

    var totalItemsCount = 0;
    $.each(resultadoMotor.lineas, function (i, l) {
        if (l.refMaster === 0 && l.origen !== "DOMICILIO") {
            totalItemsCount++;
            var $tr = $("<tr></tr>");
            $tr.append("<td class='font-weight-bold text-center'>" + l.cantidad + "x</td>");

            var $tdDesc = $("<td></td>");
            $tdDesc.append("<div class='font-weight-bold text-dark'>" + (l.descripcion || ("Producto #" + l.idproducto)) + "</div>");

            if (hijasMap[l.ref]) {
                var draftItem = (totalItemsCount - 1 < draftLineas.length) ? draftLineas[totalItemsCount - 1] : null;
                var $subList = $("<div class='pl-2 small mt-1'></div>");
                $.each(hijasMap[l.ref], function (j, h) {
                    var info = formatearLineaHijaComanda(h, draftItem);
                    if (info.tipo === "ADICION") {
                        var $rowAdi = $("<div class='my-1 p-1 rounded bg-light border-left border-warning d-flex justify-content-between align-items-center' style='border-left: 3px solid #f59e0b !important;'></div>");
                        var $izq = $("<div></div>").append("<span class='badge badge-warning text-dark mr-1 font-weight-bold' style='font-size:0.70rem;'><i class='fas fa-plus-circle text-danger mr-1'></i>Adición</span>")
                            .append("<span class='badge " + info.badgeColor + " mr-1' style='font-size:0.68rem;'>" + info.porcion + "</span>")
                            .append("<b class='text-dark'>" + info.nombre + "</b>");
                        $rowAdi.append($izq);
                        $rowAdi.append("<b class='text-danger'>+$ " + formatearPesos(info.precio) + "</b>");
                        $subList.append($rowAdi);
                    } else if (info.tipo === "INCLUIDO") {
                        $subList.append("<div class='text-success'><span class='badge badge-success mr-1' style='font-size:0.68rem;'><i class='fas fa-check mr-1'></i>Incluye</span>" + info.nombre + " ($0)</div>");
                    } else if (info.tipo === "MODIFICADOR") {
                        var isSin = (info.nombre.indexOf("SIN ") === 0);
                        var badgeIcon = isSin ? "<i class='fas fa-thumbs-down mr-1'></i>" : "<i class='fas fa-thumbs-up mr-1'></i>";
                        var prefBadge = "<span class='badge " + info.badgeColor + " mr-1' style='font-size:0.68rem;'>" + badgeIcon + (isSin ? "SIN" : "CON") + "</span> ";
                        if (info.porcion && info.porcion !== "Toda") {
                            prefBadge += "<span class='badge badge-secondary mr-1' style='font-size:0.65rem;'>" + info.porcion + "</span> ";
                        }
                        $subList.append("<div class='text-dark'>" + prefBadge + "<b>" + info.nombre + "</b>" + (info.precio > 0 ? " (+$ " + formatearPesos(info.precio) + ")" : " ($0)") + "</div>");
                    } else {
                        var prefBadge = info.porcion ? ("<span class='badge " + info.badgeColor + " mr-1' style='font-size:0.68rem;'>" + info.porcion + "</span>") : "• ";
                        var precioExtra = info.precio > 0 ? " (+$" + formatearPesos(info.precio) + ")" : "";
                        $subList.append("<div class='text-muted'>" + prefBadge + "<span class='text-dark'>" + info.nombre + "</span>" + precioExtra + "</div>");
                    }
                });
                $tdDesc.append($subList);
            }
            $tr.append($tdDesc);
            $tr.append("<td class='text-right font-weight-bold'>$" + formatearPesos(l.valorTotal) + "</td>");
            $tbody.append($tr);
        }
    });

    $("#badgeModalTotalItems").text(totalItemsCount + " item(s)");

    // 6. Totales Financieros
    var domVal = 0;
    $.each(resultadoMotor.lineas, function (i, l) {
        if (l.origen === "DOMICILIO") domVal += l.valorTotal;
    });

    $("#txtModalSubtotal").text("$ " + formatearPesos(resultadoMotor.subtotal - domVal));
    if (domicilioExonerado.activo) {
        $("#badgeModalDomicilioExonerado").show();
        $("#txtModalDomicilio").html("<span class='text-muted mr-1' style='text-decoration:line-through;'>$ 5.000</span> <span class='text-success font-weight-bold'>$ 0</span>");
    } else {
        $("#badgeModalDomicilioExonerado").hide();
        $("#txtModalDomicilio").text("$ " + formatearPesos(domVal));
    }
    $("#txtModalDescuento").text("-$ " + formatearPesos(resultadoMotor.descuento));
    if (descuentoAplicado.motivoDescuento) {
        $("#lblModalDescLabel").text("Descuento (" + descuentoAplicado.motivoDescuento + "):");
    } else {
        $("#lblModalDescLabel").text("Descuento:");
    }
    $("#txtModalGranTotal").text("$ " + formatearPesos(resultadoMotor.total));

    // 7. Pago y Devuelta
    var formaPagoId = parseInt($("#formaPagoSelect").val()) || 1;
    var esVirtualConfirm = esFormaPagoVirtual(formaPagoId);
    var esReemplazoConfirm = esVirtualConfirm && $("#chkReemplazoPagoVirtual").is(":checked");
    if (esReemplazoConfirm) {
        var totChk = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
        if (!reemplazoPagoVirtualState.validado || reemplazoPagoVirtualState.idPedidoOrigen <= 0
                || Math.abs(reemplazoPagoVirtualState.valorValidado - totChk) > 0.01) {
            alert("⚠️ VALIDACIÓN REQUERIDA DE PAGO VIRTUAL HEREDADO\n\nMarcó que el pedido ya fue pagado en otro pedido, pero falta validar el N° de pedido origen con el valor exacto ($" + formatearPesos(totChk) + ").\n\nPresione el botón 'Validar' junto al número de pedido origen.");
            $("#txtIdPedidoOrigenPago").focus();
            return;
        }
    }
    var formaPagoNom = $("#formaPagoSelect option:selected").text();
    if (esVirtualConfirm) {
        formaPagoNom += " [Habeas Data OK ✓]";
    }
    $("#txtModalFormaPago").text(formaPagoNom);

    var valPagoStr = ($("#txtValorPago").val() || "").toString().replace(/\D/g, "");
    var totalFinal = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
    var valPago = totalFinal;
    if (formaPagoId === 1 && !esVirtualConfirm) {
        var esModoExactoConfirm = $("input[name='radioModoPagoEfectivo']:checked").val() === "exacto";
        if (!esModoExactoConfirm) {
            valPago = parseFloat(valPagoStr) || totalFinal;
        }
    }

    if (formaPagoId === 1 && !esVirtualConfirm) {
        // Efectivo
        $("#filaModalEfectivoDevuelta").show();
        $("#txtModalPagaCon").text("$ " + formatearPesos(valPago));
        var dev = (valPago >= resultadoMotor.total) ? (valPago - resultadoMotor.total) : 0;
        $("#txtModalDevuelta").text("$ " + formatearPesos(dev));
    } else {
        $("#filaModalEfectivoDevuelta").hide();
    }

    if (esVirtualConfirm && esReemplazoConfirm) {
        $("#avisoModalPagoVirtual").hide();
        $("#txtAvisoModalReemplazo").html(
            "<b>Pago Virtual heredado del pedido #" + reemplazoPagoVirtualState.idPedidoOrigen
            + " (" + reemplazoPagoVirtualState.tiendaOrigen + "):</b> NO genera link Wompi nuevo; despacha directo a tienda y deja nota en el pedido origen."
        );
        $("#avisoModalPagoVirtualReemplazo").show();
        $("#btnDespacharPedidoDefinitivo")
            .removeClass("btn-warning text-dark").addClass("btn-success")
            .prop("disabled", false)
            .html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar (Pago Heredado)");
    } else if (esVirtualConfirm) {
        $("#avisoModalPagoVirtualReemplazo").hide();
        $("#avisoModalPagoVirtual").show();
        $("#btnDespacharPedidoDefinitivo")
            .removeClass("btn-success").addClass("btn-warning text-dark")
            .prop("disabled", false)
            .html("<i class='fas fa-link mr-2'></i>Confirmar y Enviar Link de Pago");
    } else {
        $("#avisoModalPagoVirtualReemplazo").hide();
        $("#avisoModalPagoVirtual").hide();
        $("#btnDespacharPedidoDefinitivo")
            .removeClass("btn-warning text-dark").addClass("btn-success")
            .prop("disabled", false)
            .html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar a Tienda");
    }

    $("#modalConfirmarPedido").modal("show");
}

function ejecutarDespachoTiendaDefinitivo() {
    if (!usuarioActualSesion) {
        alert("⚠️ No tiene una sesión de usuario activa en el sistema. Debe iniciar sesión para poder despachar pedidos.");
        window.location.href = "Index.html";
        return;
    }

    var idTienda = idTiendaSeleccionada();
    if (!idTienda) {
        alert("Seleccione la tienda a la que va el pedido.");
        return;
    }
    var telDesp = ($("#telcelular").val() || clienteActual.telefono || "").replace(/\D/g, "");
    if (!/^\d{10}$/.test(telDesp) || telDesp === "3000000000") {
        alert("⚠️ TELÉFONO INVÁLIDO O INCOMPLETO\n\nEl número de teléfono del cliente debe tener exactamente 10 dígitos numéricos antes de despachar.");
        $("#modalConfirmarPedido").modal("hide");
        $("#telcelular").focus();
        return;
    }
    clienteActual.telefono = telDesp;
    var idTipoPedido = obtenerTipoPedidoActual();
    var idFormaPago = parseInt($("#formaPagoSelect").val()) || 1;

    if (idTipoPedido !== 1 && !esFormaPagoVirtual(idFormaPago)) {
        alert("⚠️ ERROR: Los pedidos de tipo Virtual Recoger únicamente permiten Pago Virtual (Link de Pago Wompi).");
        $("#btnDespacharPedidoDefinitivo").prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar a Tienda");
        return;
    }

    // Regla Paramétrica: Bloqueo de seguridad si la forma de pago es virtual sin autorización de política de datos
    if (esFormaPagoVirtual(idFormaPago)) {
        var polAceptada = (clienteActual.politicaDatos === "S");
        if (!polAceptada) {
            alert("⚠️ ERROR: No es posible despachar el pedido con forma de pago virtual si el cliente no ha autorizado la Política de Tratamiento de Datos (Habeas Data).");
            $("#btnDespacharPedidoDefinitivo").prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar a Tienda");
            return;
        }
    }

    // Regla de Puntos Pizza: validación obligatoria antes de despachar
    var totalPtsReq = calcularPuntosRequeridosComanda();
    if (totalPtsReq > 0 && puntosRedimidos < totalPtsReq) {
        alert("⚠️ ERROR: El pedido requiere " + totalPtsReq + " puntos pero solo se han redimido " + puntosRedimidos + " puntos.\n\nPor favor realice la redención de puntos antes de despachar a la tienda.");
        $("#btnDespacharPedidoDefinitivo").prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar a Tienda");
        abrirModalRedencionPuntos();
        return;
    }

    if (productosFueraHorarioActual.length > 0) {
        alert("⛔ PRODUCTO FUERA DE HORARIO\n\nNo es posible despachar el pedido:\n\n• " + productosFueraHorarioActual.join("\n• "));
        return;
    }

    var tiempoPed = tiempoEstimadoTienda || 30;
    var esProg = $("#chkPedidoProgramado").is(":checked");
    var horaProg = esProg ? ($("#selectHoraProgramada").val() || "") : "";

    var esVirtualEnvio = esFormaPagoVirtual(idFormaPago);
    var esReemplazoEnvio = esVirtualEnvio && $("#chkReemplazoPagoVirtual").is(":checked");
    if (esReemplazoEnvio) {
        var totalFinalChk = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
        if (!reemplazoPagoVirtualState.validado || reemplazoPagoVirtualState.idPedidoOrigen <= 0
                || Math.abs(reemplazoPagoVirtualState.valorValidado - totalFinalChk) > 0.01) {
            alert("⚠️ ERROR: Debe validar el N° de pedido origen pagado con el monto exacto antes de despachar.");
            $("#btnDespacharPedidoDefinitivo").prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar a Tienda");
            return;
        }
    }
    var valPagoStr = ($("#txtValorPago").val() || "").toString().replace(/\D/g, "");
    var totalFinal = (resultadoMotor && resultadoMotor.total) ? resultadoMotor.total : 0;
    var valPago = totalFinal;
    if (idFormaPago === 1 && !esVirtualEnvio) {
        var esModoExactoEnvio = $("input[name='radioModoPagoEfectivo']:checked").val() === "exacto";
        if (!esModoExactoEnvio) {
            valPago = parseFloat(valPagoStr) || 0;
            if (valPago < totalFinal) {
                alert("⚠️ ERROR: El valor con el que paga el cliente ($ " + formatearPesos(valPago) + ") es menor al total del pedido ($ " + formatearPesos(totalFinal) + ").");
                $("#modalConfirmarPedido").modal("hide");
                $("#txtValorPago").focus();
                return;
            }
        }
    }

    // Regla de Seguridad: Confirmación ante Pedidos Duplicados Hoy al despachar
    if (pedidosClienteHoy && pedidosClienteHoy.length > 0) {
        var resumenPeds = pedidosClienteHoy.map(function(p) {
            return "• Pedido #" + p.idpedido + " (" + (p.hora || "") + ") - $" + formatearPesos(p.total) + " - Tienda: " + (p.tienda || "") + " [" + (p.estado || "") + "]";
        }).join("\n");
        var respConfirmacion = confirm(
            "⚠️ ¡ADVERTENCIA: CLIENTE CON PEDIDOS REGISTRADOS HOY!\n\n" +
            "Este cliente/teléfono YA TIENE " + pedidosClienteHoy.length + " pedido(s) tomado(s) hoy:\n\n" +
            resumenPeds + "\n\n" +
            "¿Está seguro de enviar este NUEVO pedido a la tienda?"
        );
        if (!respConfirmacion) {
            return;
        }
    }

    $("#btnDespacharPedidoDefinitivo").prop("disabled", true).html(
        esReemplazoEnvio
            ? "<i class='fas fa-spinner fa-spin mr-2'></i>Despachando a Tienda (Pago Heredado)..."
            : (esVirtualEnvio
                ? "<i class='fas fa-spinner fa-spin mr-2'></i>Generando Link de Pago Wompi..."
                : "<i class='fas fa-spinner fa-spin mr-2'></i>Despachando a Tienda...")
    );

    var payload = {
        idTienda: idTienda,
        idCliente: clienteActual.idcliente,
        usuario: usuarioActualSesion,
        idFormaPagoTienda: idFormaPago,
        valorFormaPago: (idFormaPago === 1) ? valPago : resultadoMotor.total,
        idPedidoOrigenPago: esReemplazoEnvio ? reemplazoPagoVirtualState.idPedidoOrigen : 0,
        motivoReemplazoPago: esReemplazoEnvio ? ($("#selMotivoReemplazoPago").val() || "Tienda equivocada") : "",
        tiempoPedido: tiempoPed,
        origen: (marcacionActiva && marcacionActiva.codigo && marcacionActiva.codigo.trim().length <= 3) ? marcacionActiva.codigo.trim() : "C",
        fuentepedido: "CC-NUEVO",
        idPedidoAlt: (marcacionActiva && marcacionActiva.observacion) ? marcacionActiva.observacion.trim() : "",
        plataforma: (marcacionActiva && marcacionActiva.nombremarcacion) ? marcacionActiva.nombremarcacion.trim() : "",
        idEmpleadoPrecioEmpleado: empleadoPrecioEmpleadoValidado ? empleadoPrecioEmpleadoValidado.id : 0,
        codigoPrecioEmpleado: empleadoPrecioEmpleadoValidado ? empleadoPrecioEmpleadoValidado.codigo : "",
        idsRedencion: idsRedencionPedido,
        puntosRedimidos: puntosRedimidos,
        ventaEmpresarial: (ventaEmpresarialConfirmada === true),
        marcacion: (marcacionActiva && marcacionActiva.idmarcacion > 0) ? {
            idmarcacion: marcacionActiva.idmarcacion,
            nombremarcacion: marcacionActiva.nombremarcacion,
            observacion: marcacionActiva.observacion || "",
            domiciliopropio: marcacionActiva.domiciliopropio || "S"
        } : null,
        contingenciaTienda: contingenciaTiendaForzada ? {
            tiendaCoberturaOriginal: tiendaCoberturaCliente ? tiendaCoberturaCliente.nombre : ""
        } : null,
        cliente: {
            idcliente: clienteActual.idcliente,
            nombres: clienteActual.nombres,
            apellidos: clienteActual.apellidos,
            telefono: clienteActual.telefono,
            direccion: (idTipoPedido !== 1)
                ? (clienteActual.idcliente > 0 ? "" : "Recoger en Tienda")
                : clienteActual.direccion,
            municipio: clienteActual.municipio,
            idmunicipio: clienteActual.idmunicipio || 1,
            zona: clienteActual.zona,
            observacion: clienteActual.observacion || "",
            latitud: clienteActual.latitud,
            longitud: clienteActual.longitud,
            distanciatienda: clienteActual.distanciatienda,
            idnomenclatura: clienteActual.idnomenclatura || 0,
            nomenclatura: clienteActual.nomenclatura || "",
            numnomenclatura1: clienteActual.numnomenclatura1 || "",
            numnomenclatura2: clienteActual.numnomenclatura2 || "",
            num3: clienteActual.num3 || "",
            email: clienteActual.email,
            fechanacimiento: clienteActual.fechanacimiento || "",
            emailfact: clienteActual.emailfact,
            clientesiniden: clienteActual.clientesiniden,
            idtipopersona: clienteActual.idtipopersona,
            identificacion: clienteActual.identificacion,
            nombrecompania: clienteActual.nombrecompania || "",
            politicadatos: clienteActual.politicaDatos || "S"
        },
        solicitud: {
            contexto: {
                idtienda: idTienda,
                canal: "C", // C = Contact Center
                idtipopedido: idTipoPedido,
                programado: esProg,
                horaProgramado: horaProg,
                fechaHora: obtenerFechaHoraColombiaISO()
            },
            cliente: {
                idcliente: clienteActual.idcliente,
                telefono: clienteActual.telefono,
                direccion: clienteActual.direccion
            },
            domicilio: {
                idproducto: (idTipoPedido === 1 && !domicilioExonerado.activo ? 412 : 0),
                valor: 5000.0,
                exonerado: (idTipoPedido === 1 && domicilioExonerado.activo),
                motivo: domicilioExonerado.motivo || "",
                justificacion: domicilioExonerado.justificacion || ""
            },
            descuentos: {
                codigoPromocional: descuentoAplicado.codigoPromocional || "",
                descuentoCupon: calcularDescuentoCupon(),
                redimirPuntos: false,
                descuentoManual: descuentoAplicado.descuentoManual || 0.0,
                motivoDescuento: descuentoAplicado.motivoDescuento || ""
            },
            lineas: draftLineas
        }
    };

    $.ajax({
        type: "POST",
        url: "api/motor/finalizar-pedido",
        contentType: "application/json;charset=UTF-8",
        data: JSON.stringify(payload),
        success: function (resp) {
            $("#btnDespacharPedidoDefinitivo").prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar a Tienda");
            $("#modalConfirmarPedido").modal("hide");

            if (resp.exito) {
                // La redencion ya quedo asociada al pedido finalizado: limpiar inmediatamente
                // para evitar que limpiarPantallaTrasDespacho o cualquier recotizacion la reverse.
                idsRedencionPedido = [];
                puntosRedimidos = 0;

                // Si hay marcación de plataforma activa (Rappi, DiDi, Bot, convenios), asociarla al pedido
                if (marcacionActiva && marcacionActiva.idmarcacion > 0) {
                    registrarMarcacionPedido(resp.idPedido, marcacionActiva);
                }

                // Si aplicó Campaña Promocional Activa, registrar respuesta del cliente en pedido_campana_promo
                if (campanaPromoRespuestaPOS && campanaPromoRespuestaPOS.aplico && campanaPromoRespuestaPOS.idcampana > 0 && resp.idPedido > 0) {
                    var idPedTiendaCamp = (resp.despachoTienda && resp.despachoTienda.numeroFactura) ? (parseInt(resp.despachoTienda.numeroFactura, 10) || 0) : 0;
                    $.post("CRUDCampanaPromo", {
                        idoperacion: 11,
                        idcampana: campanaPromoRespuestaPOS.idcampana,
                        idtienda: payload.idTienda,
                        idpedido: resp.idPedido,
                        idpedidotienda: idPedTiendaCamp,
                        idcliente: (resp.idCliente || clienteActual.idcliente || 0),
                        correo: campanaPromoRespuestaPOS.correo || "",
                        solicito: campanaPromoRespuestaPOS.solicito || "N",
                        observacion: campanaPromoRespuestaPOS.observacion || ""
                    });
                }

                // Aviso Piloto Domicilio Tercerizado + Bloqueo Rappi Cargo
                if (resp.pilotoDomicilioTercerizado === "S" && resp.bloqueoRappiCargo) {
                    alert(
                        "ℹ️ CLIENTE BLOQUEADO PARA DOMICILIO TERCERIZADO (RAPPI CARGO)\n\n" +
                        "Este cliente cuenta con una marca activa y NO se enviará por Rappi Cargo; se gestiona como domicilio normal de tienda.\n\n" +
                        "Motivo: " + resp.bloqueoRappiCargo
                    );
                }

                // Mostrar el nuevo Modal Visual Post-Despacho (Éxito / Wompi / Fallo de Comunicación)
                mostrarModalResultadoDespacho(resp, payload);
            } else {
                alert("Error al finalizar el pedido: " + (resp.mensaje || "Error desconocido"));
            }
        },
        error: function (xhr) {
            $("#btnDespacharPedidoDefinitivo").prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i>Confirmar y Despachar a Tienda");
            if (xhr.status === 401) {
                var errObj = {};
                try { errObj = JSON.parse(xhr.responseText); } catch (e) {}
                alert("⚠️ " + (errObj.mensaje || "Sesión no válida o expirada. Debe iniciar sesión en el sistema para despachar pedidos."));
                window.location.href = "Index.html";
                return;
            }
            if (xhr.status === 400) {
                var errBad = {};
                try { errBad = JSON.parse(xhr.responseText); } catch (e) {}
                if (errBad && errBad.mensaje) {
                    alert("⛔ " + errBad.mensaje);
                    if (errBad.codigo === "CODIGO_NO_ACUMULA") {
                        $("#modalConfirmarPedido").modal("hide");
                    }
                    if (errBad.codigo === "FUERA_DE_HORARIO") {
                        cotizarEnVivo();
                    }
                    return;
                }
            }
            alert("Error en el servidor al enviar pedido: " + (xhr.responseText || "Error de red"));
            consultarPedidosNoEnviadosHoy();
        }
    });
}

/**
 * Deja la pantalla como recien abierta para tomar el pedido SIGUIENTE.
 *
 * Antes solo se vaciaba la comanda, el descuento y el programado: el cliente
 * (con su idcliente), la direccion, la ubicacion en el mapa, la forma de pago y
 * el valor pagado se quedaban del pedido anterior. Con la comanda ya vacia y el
 * menu desbloqueado, un pedido nuevo salia a nombre del cliente anterior.
 *
 * Se conservan a proposito la tienda y el tipo de pedido: son el contexto de
 * trabajo de quien toma pedidos, no datos del cliente.
 */
function limpiarPantallaTrasDespacho() {
    // 1. Limpiar referencias de redencion ANTES de vaciar draftLineas/descuentos,
    //    porque removerDescuentoActivo() dispara cotizarEnVivo() -> actualizarCajaPuntosComanda(0).
    idsRedencionPedido = [];
    puntosRedimidos = 0;

    // 2. Comanda, descuento, programado, puntos pizza y marcaciones de plataforma
    resetReemplazoPagoVirtual(false);
    $("#cajaReemplazoPagoVirtual").hide();
    draftLineas = [];
    resultadoMotor = null;
    productosFueraHorarioActual = [];
    $("#alertaFueraHorarioComanda").hide().empty();
    idPedidoCentralActivo = 0;
    removerDescuentoActivo();
    removerMarcacionPlataforma();
    empleadoPrecioEmpleadoValidado = null;
    productoEmpleadoPendienteId = null;
    actualizarBadgePrecioEmpleado();
    actualizarCajaPuntosComanda(0);
    domicilioExonerado = {
        activo: false,
        motivo: "",
        justificacion: "",
        valorExonerado: 5000.0
    };
    $("#badgeDomicilioExonerado").hide();
    $("#btnExonerarDomicilio").hide();
    $("#btnRestaurarDomicilio").hide();
    $("#txtValorDescuentoManual, #txtJustificacionDescuento").val("");
    $("#selectMotivoDescuento").prop("selectedIndex", 0);
    $("#chkPedidoProgramado").prop("checked", false);
    $("#wrapperHoraProgramada").hide();

    // 2. El cliente: objeto, casillas, ubicacion y resultados de la busqueda
    clienteActual = {
        idcliente: 0,
        memcode: 0,
        nombres: "Cliente Mostrador",
        apellidos: "",
        telefono: "3000000000",
        direccion: "Mostrador Directo",
        idmunicipio: 1,
        municipio: "Medellin",
        zona: "",
        email: "",
        observacion: "",
        latitud: 0.0,
        longitud: 0.0,
        distanciatienda: 0.0,
        nombreTienda: "",
        fueraDeZonaPermitida: false,
        idnomenclatura: 0,
        nomenclatura: "",
        numnomenclatura1: "",
        numnomenclatura2: "",
        num3: "",
        fechanacimiento: "",
        politicaDatos: "S",
        emailfact: "",
        clientesiniden: "S",
        idtipopersona: 2,
        identificacion: "222222222222",
        nombrecompania: ""
    };
    clienteUbicado = (obtenerTipoPedidoActual() !== 1);
    avisoMontoFacturaDado = false;
    ventaEmpresarialConfirmada = null;
    campanaPromoRespuestaPOS = null;
    idClienteSeleccionadoTabla = 0;
    direccionUltimaUbicada = "";
    municipioUltimoUbicado = "";
    indiceLineaEnEdicion = -1;
    opcionesModalPendiente = null;
    coberturaTemporal = null;
    tiendaCoberturaCliente = null;
    contingenciaTiendaForzada = false;

    $("#telcelular, #cliNombres, #cliApellidos, #cliEmail, #cliFechaNacimiento, #cliDireccion, #cliZona, #cliObservacion").val("");
    $("#resumenMercadeoClienteComanda").hide().empty();
    limpiarCamposNomenclaturaUI();
    $("#chkModoDirNomenclatura").prop("checked", true);
    aplicarModoNomenclaturaUI();
    $("#cliIdentificacion, #cliEmailFacturacion").val("");
    ponerRazonSocial("");
    $("#cliMunicipio, #cliTipoPersona").prop("selectedIndex", 0);
    $("#mapaBusqDireccion, #mapaBusqBarrio").val("");
    $("#chkFacturaElectronica").prop("checked", false).trigger("change");
    $("#tbodyClientesEncontrados").empty();
    $("#contenedorTablaClientes").hide();

    // Alertas y Fidelización
    $("#bannerAlertaCliente").hide();
    $("#contenidoAlertaCliente").empty();
    $("#franjaFidelizacion").hide().empty();
    pedidosClienteHoy = [];
    ultimoTelConsultadoDuplicado = "";
    ultimoIdCliConsultadoDuplicado = -1;
    ultimoTimestampDuplicado = 0;
    $("#bannerPedidoDuplicadoHoy").hide();
    $("#contenidoPedidoDuplicadoHoy").empty();
    $("#bannerAlertaPedidoDuplicadoModal").hide().empty();

    // 2b. La tienda vuelve a "sin marcar": la fija la busqueda del cliente o quien toma el pedido
    $("#tiendaSelect").val("");
    verificarTiendaPiloto();
    consultarTiempoTienda(0);
    actualizarCatalogoPorTienda();
    obtenerTiendasBloqueadasPOS();

    // 3. El pago (filtrando segun tipo de pedido actual: Domicilio vs Virtual Recoger)
    $("#txtValorPago").val("");
    $("#lblValorDevuelta").removeClass("text-danger").addClass("text-success").text("$ 0");
    cargarFormasPagoParametricas(obtenerTipoPagoActual());

    // 4. Repintar: sin ubicar el menu se bloquea hasta buscar al cliente nuevo
    actualizarResumenClienteComanda();
    actualizarEstadoUbicacionUI();
    cotizarEnVivo();
    $("#telcelular").focus();
}

/* =========================================================================
   NUEVO MODAL VISUAL POST-DESPACHO & MONITOREO DE NO ENVIADOS HOY
   ========================================================================= */

var ultimoDespachoRealizado = null;

var DIRECTORIO_TIENDAS_TELEFONO = {
    1: "6044444553", // Manrique
    2: "6044444553", // Bello
    3: "6044444553", // La América
    4: "6044444553", // La 80
    5: "6044444553", // Itagüí
    7: "6044444553", // La Mota
    8: "6044444553", // Envigado
    9: "6044444553", // Robledo Pilarica
    10: "6044444553", // Estrella - San Antonio
    11: "6044444553", // Manrique Piloto
    13: "6044444553"  // Niquía
};

function obtenerTelefonoTienda(idTienda) {
    if (DIRECTORIO_TIENDAS_TELEFONO[idTienda]) {
        return DIRECTORIO_TIENDAS_TELEFONO[idTienda];
    }
    return "6044444553";
}

function mostrarModalResultadoDespacho(resp, payload) {
    var idTiendaSel = parseInt($("#tiendaSelect").val()) || (resp.despachoTienda ? resp.despachoTienda.idtienda : 1);
    var nomTienda = ($("#tiendaSelect option:selected").text() || "").replace(/\[PILOTO.*\]/g, "").replace(/-- Seleccione.*/g, "").trim();
    if (!nomTienda && tiendaCoberturaCliente) {
        nomTienda = tiendaCoberturaCliente.nombre || "Tienda";
    }
    if (!nomTienda) nomTienda = "Tienda Destino";

    var tiempo = tiempoEstimadoTienda || 30;
    var totalNeto = resp.total || (resp.resultadoMotor ? resp.resultadoMotor.total : (resultadoMotor ? resultadoMotor.total : 0));

    ultimoDespachoRealizado = {
        resp: resp,
        payload: payload,
        idTienda: idTiendaSel,
        nombreTienda: nomTienda,
        tiempo: tiempo,
        totalNeto: totalNeto
    };

    // Ocultar las 3 vistas primero
    $("#vistaDespachoExito, #vistaDespachoWompi, #vistaDespachoFallo").hide();
    $("#alertaExitoReemplazoPago").hide();

    // CASO 2: Pago Virtual Pendiente (Wompi) - solo si NO es reemplazo con pago heredado
    if (resp.pagoVirtual && !resp.pagoVirtualReemplazado) {
        $("#resWompiIdCentral").text(resp.idPedido);
        if (resp.wompiSuccess && resp.urlPago) {
            $("#txtWompiLinkResultado").val(resp.urlPago);
            $("#btnCopiarLinkWompiResultado").prop("disabled", false).html("<i class='fas fa-copy mr-1'></i> Copiar");
        } else {
            $("#txtWompiLinkResultado").val(resp.mensaje || "Pendiente gestión en Monitoreo Wompi");
            $("#btnCopiarLinkWompiResultado").prop("disabled", true);
        }
        $("#vistaDespachoWompi").show();
        $("#modalResultadoDespacho").modal("show");
        consultarPedidosNoEnviadosHoy();
        return;
    }

    // CASO 1: Éxito Total (Llegó a Tienda con comanda generada)
    if (resp.despachoTienda && resp.despachoTienda.exito && resp.despachoTienda.numeroFactura > 0) {
        $("#resDespachoNumComanda").text(resp.despachoTienda.numeroFactura);
        $("#resDespachoNombreTienda").text(nomTienda);
        $("#resDespachoTiempo").text(tiempo);
        $("#resDespachoIdCentral").text(resp.idPedido);
        $("#resDespachoTotal").text(formatearPesos(totalNeto));
        if (resp.pagoVirtualReemplazado && resp.idPedidoOrigenPago) {
            $("#txtAlertaExitoReemplazoPago").html(
                "<b>Pago Virtual heredado del pedido #" + resp.idPedidoOrigenPago
                + (resp.tiendaOrigenReemplazo ? " (" + resp.tiendaOrigenReemplazo + ")" : "")
                + (resp.idLink ? " · Link: " + resp.idLink : "")
                + ".</b> Recuerde anular el pedido #" + resp.idPedidoOrigenPago + " en la tienda anterior si no fue despachado."
            );
            $("#alertaExitoReemplazoPago").show();
        }
        $("#vistaDespachoExito").show();
        $("#modalResultadoDespacho").modal("show");
        consultarPedidosNoEnviadosHoy();
        return;
    }

    // CASO 3: Fallo de Comunicación con Tienda (Quedó en Central, enviadopixel = 0)
    var motivoFallo = (resp.despachoTienda && resp.despachoTienda.mensaje)
        ? resp.despachoTienda.mensaje
        : (resp.mensaje || "Error de conexión o timeout al comunicarse con la tienda.");

    var telTienda = obtenerTelefonoTienda(idTiendaSel);

    $("#resFalloIdCentral").text(resp.idPedido);
    $("#resFalloNombreTienda").text(nomTienda);
    $("#resFalloMotivo").html("<i class='fas fa-exclamation-circle text-danger mr-1'></i> " + motivoFallo);
    $("#resFalloTelTienda").text(telTienda);
    $("#btnLlamarTiendaModal").attr("href", "tel:" + telTienda);
    $("#btnReintentarDespachoModal").prop("disabled", false).html("<i class='fas fa-sync-alt mr-2'></i> 🔄 Reintentar Envío a Tienda Ahora");

    $("#vistaDespachoFallo").show();
    $("#modalResultadoDespacho").modal("show");
    consultarPedidosNoEnviadosHoy();
}

function ejecutarReintentoDespachoModal() {
    if (!ultimoDespachoRealizado || !ultimoDespachoRealizado.resp || !ultimoDespachoRealizado.resp.idPedido) {
        alert("No hay información suficiente para reintentar el despacho.");
        return;
    }

    $("#btnReintentarDespachoModal").prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-2'></i> Conectando con Tienda...");

    var postData = {
        idPedido: ultimoDespachoRealizado.resp.idPedido,
        idPedidoPos: ultimoDespachoRealizado.resp.idPedidoPos || 0,
        idTienda: ultimoDespachoRealizado.idTienda,
        payload: ultimoDespachoRealizado.payload,
        resultadoMotor: ultimoDespachoRealizado.resp.resultadoMotor
    };

    $.ajax({
        type: "POST",
        url: "api/motor/reintentar-despacho",
        contentType: "application/json;charset=UTF-8",
        data: JSON.stringify(postData),
        success: function (r) {
            if (r.exito && r.numeroFactura > 0) {
                // Éxito: transformar modal al Caso 1 (Verde)
                $("#vistaDespachoFallo").hide();
                $("#vistaDespachoWompi").hide();
                $("#resDespachoNumComanda").text(r.numeroFactura);
                $("#resDespachoNombreTienda").text(ultimoDespachoRealizado.nombreTienda);
                $("#resDespachoTiempo").text(ultimoDespachoRealizado.tiempo);
                $("#resDespachoIdCentral").text(r.idPedido || ultimoDespachoRealizado.resp.idPedido);
                $("#resDespachoTotal").text(formatearPesos(ultimoDespachoRealizado.totalNeto));
                $("#vistaDespachoExito").fadeIn(200);
                consultarPedidosNoEnviadosHoy();
            } else {
                $("#btnReintentarDespachoModal").prop("disabled", false).html("<i class='fas fa-sync-alt mr-2'></i> 🔄 Reintentar Envío a Tienda Ahora");
                var errorDet = r.mensaje || "La tienda no generó número de comanda.";
                $("#resFalloMotivo").html("<i class='fas fa-exclamation-triangle text-danger mr-1'></i> <b>Fallo en reintento:</b> " + errorDet);
                consultarPedidosNoEnviadosHoy();
            }
        },
        error: function (xhr) {
            $("#btnReintentarDespachoModal").prop("disabled", false).html("<i class='fas fa-sync-alt mr-2'></i> 🔄 Reintentar Envío a Tienda Ahora");
            var msjErr = xhr.responseText || "Error de red al reintentar envío.";
            $("#resFalloMotivo").html("<i class='fas fa-times-circle text-danger mr-1'></i> <b>Error de comunicación:</b> " + msjErr);
        }
    });
}

function copiarLinkWompiResultado() {
    var link = $("#txtWompiLinkResultado").val();
    if (!link) return;
    if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(link).then(function () {
            $("#btnCopiarLinkWompiResultado").html("<i class='fas fa-check mr-1'></i> ¡Copiado!");
            setTimeout(function () {
                $("#btnCopiarLinkWompiResultado").html("<i class='fas fa-copy mr-1'></i> Copiar");
            }, 2500);
        });
    } else {
        $("#txtWompiLinkResultado").select();
        document.execCommand("copy");
        $("#btnCopiarLinkWompiResultado").html("<i class='fas fa-check mr-1'></i> ¡Copiado!");
        setTimeout(function () {
            $("#btnCopiarLinkWompiResultado").html("<i class='fas fa-copy mr-1'></i> Copiar");
        }, 2500);
    }
}

function consultarPedidosNoEnviadosHoy() {
    $.getJSON("api/motor/reintentar-despacho?accion=no-enviados-hoy", function (resp) {
        if (resp && resp.exito) {
            var total = resp.total || 0;
            $("#cantNoEnviadosHoy").text(total);
            if (total > 0) {
                $("#btnBadgeNoEnviados").fadeIn(200);
            } else {
                $("#btnBadgeNoEnviados").hide();
            }
            if ($("#modalPedidosNoEnviadosHoy").is(":visible")) {
                renderTablaPedidosNoEnviadosHoy(resp.pedidos || []);
            }
        }
    }).fail(function () {
        // Silencioso ante fallos temporales de sondeo
    });
}

function abrirModalPedidosNoEnviadosHoy() {
    $("#modalPedidosNoEnviadosHoy").modal("show");
    $("#tbodyPedidosNoEnviadosHoy").html("<tr><td colspan='7' class='text-center py-3 text-muted'><i class='fas fa-spinner fa-spin mr-2'></i>Consultando pedidos pendientes del día...</td></tr>");
    $("#tablaPedidosNoEnviadosHoy").show();
    $("#emptyPedidosNoEnviadosHoy").hide();

    $.getJSON("api/motor/reintentar-despacho?accion=no-enviados-hoy", function (resp) {
        if (resp && resp.exito) {
            renderTablaPedidosNoEnviadosHoy(resp.pedidos || []);
        } else {
            $("#tbodyPedidosNoEnviadosHoy").html("<tr><td colspan='7' class='text-center text-danger py-3'>Error al consultar pedidos no enviados.</td></tr>");
        }
    }).fail(function () {
        $("#tbodyPedidosNoEnviadosHoy").html("<tr><td colspan='7' class='text-center text-danger py-3'>Error de conexión al consultar pedidos no enviados.</td></tr>");
    });
}

function renderTablaPedidosNoEnviadosHoy(pedidos) {
    var $tbody = $("#tbodyPedidosNoEnviadosHoy");
    $tbody.empty();

    if (!pedidos || pedidos.length === 0) {
        $("#tablaPedidosNoEnviadosHoy").hide();
        $("#emptyPedidosNoEnviadosHoy").show();
        $("#cantNoEnviadosHoy").text("0");
        $("#btnBadgeNoEnviados").hide();
        return;
    }

    $("#tablaPedidosNoEnviadosHoy").show();
    $("#emptyPedidosNoEnviadosHoy").hide();
    $("#cantNoEnviadosHoy").text(pedidos.length);
    $("#btnBadgeNoEnviados").show();

    $.each(pedidos, function (i, p) {
        var hora = (p.fechaInsercion || "").substring(11, 16) || (p.fechaPedido || "");
        var telTienda = obtenerTelefonoTienda(p.idTienda);
        var $tr = $("<tr></tr>");
        $tr.append($("<td class='text-center font-weight-bold'></td>").text("#" + p.idPedido));
        $tr.append($("<td class='text-center text-muted'></td>").text(hora));
        $tr.append($("<td class='font-weight-bold text-dark'></td>").text(p.nombreTienda || ("Tienda " + p.idTienda)));
        $tr.append($("<td></td>").text(p.nombreCliente || "Cliente Mostrador"));
        $tr.append($("<td class='small text-muted'></td>").html("<b>" + (p.telefonoCliente || "") + "</b><br>" + (p.direccionCliente || "")));
        $tr.append($("<td class='text-right font-weight-bold text-success'></td>").text("$" + formatearPesos(p.totalNeto || 0)));

        var $acciones = $("<td class='text-center' style='white-space: nowrap;'></td>");
        var $btnReint = $("<button type='button' class='btn btn-success btn-sm btn-reintentar-fila-no-enviado font-weight-bold px-2 py-1 mr-1'></button>")
            .attr("data-id", p.idPedido)
            .attr("data-tienda", p.idTienda)
            .html("<i class='fas fa-sync-alt mr-1'></i> Reintentar");
        var $btnLlam = $("<a class='btn btn-outline-info btn-sm font-weight-bold px-2 py-1' target='_blank'></a>")
            .attr("href", "tel:" + telTienda)
            .attr("title", "Llamar a " + p.nombreTienda + " (" + telTienda + ")")
            .html("<i class='fas fa-phone-alt'></i>");

        $acciones.append($btnReint).append($btnLlam);
        $tr.append($acciones);
        $tbody.append($tr);
    });
}

function ejecutarReintentoFilaNoEnviado(idPedido, idTienda, $btn) {
    $btn.prop("disabled", true).html("<i class='fas fa-spinner fa-spin'></i> Reintentando...");

    $.ajax({
        type: "POST",
        url: "api/motor/reintentar-despacho",
        contentType: "application/json;charset=UTF-8",
        data: JSON.stringify({ idPedido: idPedido, idTienda: idTienda }),
        success: function (r) {
            if (r.exito && r.numeroFactura > 0) {
                $btn.closest("td").html("<span class='badge badge-success px-2 py-1 font-weight-bold'><i class='fas fa-check mr-1'></i> Enviado #" + r.numeroFactura + "</span>");
                consultarPedidosNoEnviadosHoy();
            } else {
                $btn.prop("disabled", false).html("<i class='fas fa-sync-alt mr-1'></i> Reintentar");
                alert("Fallo al reintentar pedido #" + idPedido + ": " + (r.mensaje || "La tienda no generó comanda."));
                consultarPedidosNoEnviadosHoy();
            }
        },
        error: function (xhr) {
            $btn.prop("disabled", false).html("<i class='fas fa-sync-alt mr-1'></i> Reintentar");
            alert("Error de red al reintentar pedido #" + idPedido + ": " + (xhr.responseText || "No se pudo conectar"));
        }
    });
}

/**
 * Solicita confirmación con usuario y clave para reiniciar/cancelar el pedido en curso.
 * Similar al flujo histórico en pedidos.js:3112 (GetIngresarAplicacion).
 */
function solicitarReinicioPedidoPOS() {
    var hayDatosCliente = (clienteActual && clienteActual.idcliente > 0) || ($("#telcelular").val() && $("#telcelular").val().trim() !== "");
    var hayLineas = (draftLineas && draftLineas.length > 0);
    if (!hayDatosCliente && !hayLineas) {
        alert("La pantalla ya está limpia y no hay ningún pedido en curso.");
        return;
    }

    $("#txtUsuarioReinicio").val("");
    $("#txtPasswordReinicio").val("");
    $("#alertaErrorReinicioPOS").hide().text("");
    $("#modalReiniciarPedidoPOS").modal("show");
    setTimeout(function () {
        $("#txtUsuarioReinicio").focus();
    }, 400);
}

/**
 * Valida usuario y contraseña con el servicio GetIngresarAplicacion.
 * Si las credenciales son correctas, descarta el idPedido central si existía,
 * y blanquea completamente la pantalla para iniciar un nuevo cliente.
 */
function ejecutarReinicioPedidoPOS() {
    var usuario = $("#txtUsuarioReinicio").val().trim();
    var password = $("#txtPasswordReinicio").val().trim();
    if (!usuario || !password) {
        $("#alertaErrorReinicioPOS").html("<i class='fas fa-exclamation-circle mr-1'></i> Ingrese usuario y contraseña para continuar.").show();
        return;
    }

    $("#btnConfirmarReinicioDefinitivo").prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-1'></i> Validando...");
    $("#alertaErrorReinicioPOS").hide();

    $.ajax({
        url: "GetIngresarAplicacion",
        type: "POST",
        dataType: "text",
        data: {
            "txtUsuario": usuario,
            "txtPassword": password
        },
        success: function (data) {
            $("#btnConfirmarReinicioDefinitivo").prop("disabled", false).html("<i class='fas fa-undo-alt mr-1'></i> Confirmar Reinicio");
            var resultado = (data || "").trim();
            if (resultado === "OK") {
                $("#modalReiniciarPedidoPOS").modal("hide");

                // Si se generó un pedido preliminar en el backend, se descarta
                if (typeof idPedidoCentralActivo !== "undefined" && idPedidoCentralActivo > 0) {
                    $.ajax({
                        url: "EliminarPedidoSinConfirmar?idpedido=" + idPedidoCentralActivo,
                        dataType: "json",
                        type: "GET"
                    });
                    idPedidoCentralActivo = 0;
                }

                // Reversar automáticamente redenciones de puntos si el pedido no se finalizó
                var cantRev = (idsRedencionPedido && idsRedencionPedido.length > 0) ? idsRedencionPedido.length : 0;
                reversarRedencionesActivas("Pedido cancelado o reiniciado por el usuario");

                limpiarPantallaTrasDespacho();
                var extraMsg = cantRev > 0 ? " Los puntos redimidos fueron devueltos automáticamente al cliente." : "";
                alert("✅ Pedido reiniciado exitosamente. Toda la comanda y datos del cliente han sido descartados." + extraMsg);
            } else {
                $("#alertaErrorReinicioPOS").html("<i class='fas fa-times-circle mr-1'></i> Usuario o contraseña incorrectos.").show();
                $("#txtPasswordReinicio").val("").focus();
            }
        },
        error: function (xhr) {
            $("#btnConfirmarReinicioDefinitivo").prop("disabled", false).html("<i class='fas fa-undo-alt mr-1'></i> Confirmar Reinicio");
            $("#alertaErrorReinicioPOS").html("<i class='fas fa-exclamation-triangle mr-1'></i> Error al validar credenciales: " + (xhr.statusText || "Error de red")).show();
        }
    });
}

function formatearPesos(val) {
    if (!val || isNaN(val)) return "0";
    return Math.round(val).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ".");
}

/* =========================================================================
   MARCACIONES Y PLATAFORMAS EXTERNAS (Rappi, DiDi, Bot, Convenios)
   ========================================================================= */
function cargarCatalogoMarcaciones() {
    $.getJSON("ObtenerMarcaciones?adm=S", function (data) {
        if (data && data.length > 0) {
            catalogoMarcaciones = data;
            var $sel = $("#selectMarcacionPlataforma");
            $sel.empty().append("<option value='0'>-- Ninguna (Pedido Directo Tienda / Contact Center) --</option>");
            $.each(catalogoMarcaciones, function (i, m) {
                var tag = (m.marketplace === "S") ? " [Marketplace]" : "";
                $sel.append("<option value='" + m.idmarcacion + "'>" + m.nombremarcacion + tag + "</option>");
            });
        }
    }).fail(function () {
        console.warn("No se pudo cargar el catálogo de marcaciones.");
    });
}

function abrirModalMarcacionPlataforma() {
    if (marcacionActiva && marcacionActiva.idmarcacion > 0) {
        $("#selectMarcacionPlataforma").val(marcacionActiva.idmarcacion).trigger("change");
        $("#txtObsMarcacionPlataforma").val(marcacionActiva.observacion || "");
        $("#chkMarketplaceMarcacion").prop("checked", marcacionActiva.marketplace === "S");
        $("#txtDescuentoMarcacion").val(marcacionActiva.descuento || "");
    } else {
        $("#selectMarcacionPlataforma").val("0").trigger("change");
        $("#txtObsMarcacionPlataforma").val("");
        $("#chkMarketplaceMarcacion").prop("checked", true);
        $("#txtDescuentoMarcacion").val("");
    }
    $("#modalMarcacionPlataforma").modal("show");
}

function guardarMarcacionPlataforma() {
    var idm = parseInt($("#selectMarcacionPlataforma").val()) || 0;
    if (idm === 0) {
        removerMarcacionPlataforma();
        $("#modalMarcacionPlataforma").modal("hide");
        return;
    }
    var sel = catalogoMarcaciones.find(function (m) { return m.idmarcacion === idm; });
    var obs = $("#txtObsMarcacionPlataforma").val().trim();
    if (!obs) {
        alert("⚠️ OBSERVACIÓN OBLIGATORIA\n\nCuando el pedido corresponde a una marcación externa (" + (sel ? sel.nombremarcacion : "Plataforma") + "), debe ingresar obligatoriamente la observación o ID de la orden externa.");
        $("#txtObsMarcacionPlataforma").focus();
        return;
    }
    var domiPropio = $("#chkMarketplaceMarcacion").is(":checked") ? "S" : "N";
    var desc = parseFloat($("#txtDescuentoMarcacion").val()) || 0;

    marcacionActiva = {
        idmarcacion: idm,
        nombremarcacion: sel ? sel.nombremarcacion : ("Marcación #" + idm),
        observacion: obs,
        marketplace: domiPropio,
        descuento: desc,
        descuentoAsumido: (desc > 0 ? 1 : 0)
    };

    var modoDomi = (domiPropio === "S") ? "Domi Propio" : "Repartidor Plataforma";
    var txtBadge = marcacionActiva.nombremarcacion + (obs ? " (#" + obs + ")" : "") + " &middot; " + modoDomi;
    $("#txtDetalleMarcacionActiva").html(txtBadge);
    $("#badgeMarcacionActiva").css("display", "flex").hide().slideDown(150);
    $("#btnAbrirModalMarcacionPlataforma").removeClass("btn-outline-light").addClass("btn-warning text-dark");
    $("#modalMarcacionPlataforma").modal("hide");
}

function removerMarcacionPlataforma() {
    marcacionActiva = null;
    $("#selectMarcacionPlataforma").val("0");
    $("#txtObsMarcacionPlataforma").val("");
    $("#txtDescuentoMarcacion").val("");
    $("#grupoDetalleMarcacion").hide();
    $("#badgeMarcacionActiva").slideUp(150, function() {
        $(this).css("display", "none");
    });
    $("#btnAbrirModalMarcacionPlataforma").removeClass("btn-warning text-dark").addClass("btn-outline-light");
}

function registrarMarcacionPedido(idPedido, m) {
    if (!idPedido || !m || !m.idmarcacion) return;
    var obs = m.observacion || "";
    var desc = m.descuento || 0;
    var motivo = "";
    var mkt = m.marketplace || "S";
    var descAsumido = m.descuentoAsumido || 0;

    $.getJSON("InsertarMarcacionPedido?idpedido=" + idPedido +
        "&idmarcacion=" + m.idmarcacion +
        "&observacion=" + encodeURIComponent(obs) +
        "&descuento=" + desc +
        "&motivo=" + encodeURIComponent(motivo) +
        "&marketplace=" + mkt +
        "&descuentoasumido=" + descAsumido, function (res) {
            console.log("Marcación asociada con éxito al pedido #" + idPedido, res);
        }).fail(function (err) {
            console.error("Error al asociar marcación al pedido #" + idPedido, err);
        });
}

/* =========================================================================
   ALERTAS Y MARCAS DE SEGURIDAD / FRAUDE DEL CLIENTE
   ========================================================================= */
function consultarAlertaCliente(telefono) {
    if (!telefono || telefono.length < 7) {
        $("#bannerAlertaCliente").slideUp(150);
        $("#contenidoAlertaCliente").empty();
        return;
    }

    $.getJSON("ObtenerClienteAlerta?telefono=" + encodeURIComponent(telefono), function (data) {
        if (!data || !data.mensaje) {
            $("#bannerAlertaCliente").slideUp(150);
            $("#contenidoAlertaCliente").empty();
            return;
        }

        var marcas = data.marcas || [];
        var negativa = (data.tipo_alerta === "ALERTA_NEGATIVA");
        var positiva = (data.tipo_alerta === "ALERTA_POSITIVA");
        var texto = (typeof data.texto === "string") ? data.texto : data.mensaje;

        var html = construirHtmlAlertaCliente(marcas, texto, negativa);
        $("#contenidoAlertaCliente").html(html);

        $("#bannerAlertaCliente").removeClass("alert-danger alert-warning alert-success");
        if (negativa) {
            $("#bannerAlertaCliente").addClass("alert-danger");
        } else if (positiva) {
            $("#bannerAlertaCliente").addClass("alert-success");
        } else {
            $("#bannerAlertaCliente").addClass("alert-warning");
        }
        $("#bannerAlertaCliente").slideDown(150);
    }).fail(function () {
        $("#bannerAlertaCliente").slideUp(150);
    });
}

function construirHtmlAlertaCliente(marcas, texto, negativa) {
    function esc(t) { return String(t == null ? '' : t).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'); }
    var html = '<div class="d-flex align-items-center flex-wrap" style="gap:6px;">';
    html += '<strong class="mr-1"><i class="fas fa-shield-alt mr-1"></i>' + (negativa ? 'ALERTA DE SEGURIDAD / FRAUDE:' : 'OBSERVACIÓN DEL CLIENTE:') + '</strong>';

    if (marcas && marcas.length > 0) {
        for (var i = 0; i < marcas.length; i++) {
            var m = marcas[i];
            var badgeClass = (m.severidad === 'N') ? 'badge-danger' : ((m.severidad === 'P') ? 'badge-success' : 'badge-warning text-dark');
            html += '<span class="badge ' + badgeClass + ' p-1 px-2" style="font-size:0.8rem;">'
                + esc(m.nombre) + (m.bloquea_cargo ? ' &middot; Bloquea Cargo' : '') + '</span>';
        }
    }
    if (texto) {
        html += '<span class="ml-1 text-dark font-weight-bold" style="font-size:0.83rem;">&ndash; ' + esc(texto) + '</span>';
    }
    html += '</div>';
    return html;
}

/* =========================================================================
   CONTROL DE PEDIDOS DUPLICADOS HOY (Alerta al consultar y antes de enviar)
   ========================================================================= */
var ultimoTelConsultadoDuplicado = "";
var ultimoIdCliConsultadoDuplicado = -1;
var ultimoTimestampDuplicado = 0;

function consultarPedidosDuplicadosHoy(telefono, idCliente, origen, callback) {
    if (!telefono || telefono.length < 7) {
        pedidosClienteHoy = [];
        $("#bannerPedidoDuplicadoHoy").slideUp(150);
        $("#contenidoPedidoDuplicadoHoy").empty();
        if (typeof callback === "function") callback(0, []);
        return;
    }

    var idCli = parseInt(idCliente) || 0;
    var ahora = Date.now();
    // Cache de 3 segundos para evitar doble llamada inmediata entre búsqueda y selección
    if (telefono === ultimoTelConsultadoDuplicado && idCli === ultimoIdCliConsultadoDuplicado && (ahora - ultimoTimestampDuplicado < 3000) && origen !== "DESPACHO") {
        if (typeof callback === "function") callback(pedidosClienteHoy.length, pedidosClienteHoy);
        return;
    }

    ultimoTelConsultadoDuplicado = telefono;
    ultimoIdCliConsultadoDuplicado = idCli;
    ultimoTimestampDuplicado = ahora;

    var url = "api/motor/pedidos-duplicados?telefono=" + encodeURIComponent(telefono);
    if (idCli > 0) {
        url += "&idcliente=" + encodeURIComponent(idCli);
    }

    $.getJSON(url, function (data) {
        var cant = (data && data.cantidad) ? parseInt(data.cantidad) : 0;
        pedidosClienteHoy = (data && data.pedidos) ? data.pedidos : [];

        if (cant > 0) {
            // Renderizar banner persistente en la sección del cliente
            var html = '<div class="d-flex align-items-center flex-wrap" style="gap:6px;">' +
                '<strong class="mr-1 text-dark"><i class="fas fa-exclamation-triangle text-danger mr-1"></i>¡ALERTA! EL CLIENTE YA REGISTRA ' + cant + ' PEDIDO(S) HOY:</strong>';
            $.each(pedidosClienteHoy, function (i, p) {
                var tiendaNom = p.tienda || "Central";
                var estadoNom = p.estado || "En curso";
                var totalFormateado = "$" + formatearPesos(p.total);
                html += '<span class="badge badge-warning text-dark border border-secondary py-1 px-2" style="font-size:0.8rem;">' +
                    '#' + p.idpedido + ' (' + (p.hora || '') + ') &middot; ' + totalFormateado + ' &middot; ' + tiendaNom + ' [' + estadoNom + ']' +
                    '</span>';
            });
            html += '</div>';
            $("#contenidoPedidoDuplicadoHoy").html(html);
            $("#bannerPedidoDuplicadoHoy").slideDown(150);

            // Si es origen "CONSULTA", lanzar la alerta modal al operador
            if (origen === "CONSULTA") {
                mostrarAlertaPedidosDuplicadosModal(cant, pedidosClienteHoy);
            }
        } else {
            $("#bannerPedidoDuplicadoHoy").slideUp(150);
            $("#contenidoPedidoDuplicadoHoy").empty();
        }

        if (typeof callback === "function") callback(cant, pedidosClienteHoy);
    }).fail(function () {
        if (typeof callback === "function") callback(0, []);
    });
}

function mostrarAlertaPedidosDuplicadosModal(cant, lista) {
    $("#txtMsgAlertaDuplicado").html(
        "⚠️ <b>¡OJO! CON ESTE NÚMERO TELEFÓNICO / CLIENTE:</b><br>" +
        "Con este cliente/teléfono ya hay <b>" + cant + " pedido(s) registrado(s) para hoy</b>. Por favor verifique muy bien la situación para evitar duplicidad de pedidos:"
    );

    var $tbody = $("#tbodyPedidosDuplicadosHoy");
    $tbody.empty();
    $.each(lista, function(i, p) {
        var $tr = $("<tr></tr>");
        $tr.append("<td class='font-weight-bold text-danger'>#" + p.idpedido + "</td>");
        $tr.append("<td>" + (p.hora || '-') + "</td>");
        $tr.append("<td class='font-weight-bold'>$" + formatearPesos(p.total) + "</td>");
        $tr.append("<td><span class='badge badge-info'>" + (p.tienda || 'Central') + "</span></td>");
        $tr.append("<td><span class='badge badge-secondary'>" + (p.estado || 'En curso') + "</span></td>");
        $tbody.append($tr);
    });

    $("#modalAlertaPedidoDuplicado").modal("show");
}

/* =========================================================================
   PROGRAMA DE FIDELIZACIÓN (PUNTOS PIZZA)
   ========================================================================= */
function consultarFidelizacionCliente(correo) {
    if (!correo || correo.indexOf("@") === -1) {
        $("#franjaFidelizacion").slideUp(150).empty();
        return;
    }

    $.getJSON("ServiciosClienteFidelizacion?idoperacion=1&correo=" + encodeURIComponent(correo), function (data) {
        if (data && data.respuesta) {
            // El cliente está inscrito en el plan: consultar saldo y puntos por vencer
            $.getJSON("ServiciosClienteFidelizacion?idoperacion=10&correo=" + encodeURIComponent(correo), function (r) {
                var puntos = Math.round((r && r.puntos) || 0);
                var porVencer = Math.round((r && r.porvencer) || 0);
                var dias = (r && r.dias) || 60;
                var venceStr = (r && r.vence) ? fechaVenceLegible(r.vence) : "";

                var html = '<div class="d-flex align-items-center justify-content-between flex-wrap" style="gap: 8px;">';
                html += '<div>';
                html += '<span class="badge badge-warning text-dark mr-2"><i class="fas fa-coins mr-1"></i>Puntos Pizza</span>';
                html += '<span>Tiene <b>' + puntos + '</b> puntos disponibles</span>';
                if (porVencer > 0) {
                    html += '<span class="badge badge-danger ml-2"><i class="fas fa-exclamation-triangle mr-1"></i>' + porVencer + ' vencen en ' + dias + ' días' + (venceStr ? ' (desde ' + venceStr + ')' : '') + '</span>';
                }
                html += '</div>';
                html += '<div>';
                html += '<span class="badge badge-success"><i class="fas fa-check-circle mr-1"></i>Cliente Fidelizado</span>';
                html += '</div>';
                html += '</div>';

                $("#franjaFidelizacion").html(html).removeClass("border-danger border-info border-secondary").addClass("border-primary").slideDown(150);
            });
        } else {
            // No está en el plan: verificar si el cliente manifestó no desear pertenecer
            $.getJSON("ServiciosClienteFidelizacion?idoperacion=9&correo=" + encodeURIComponent(correo), function (data2) {
                if (data2 && data2.respuesta) {
                    var htmlRechazo = '<div class="d-flex align-items-center justify-content-between flex-wrap text-danger font-weight-bold" style="gap: 8px;">';
                    htmlRechazo += '<span><i class="fas fa-ban mr-1"></i> Cliente manifestó <u>NO querer pertenecer</u> al plan de fidelización.</span>';
                    htmlRechazo += '<span class="badge badge-danger">No Desea Fidelización</span>';
                    htmlRechazo += '</div>';
                    $("#franjaFidelizacion").html(htmlRechazo).removeClass("border-primary border-info border-secondary").addClass("border-danger").slideDown(150);
                } else {
                    // Cliente no inscrito: mostrar invitación y botón de vinculación
                    var htmlInscribir = '<div class="d-flex align-items-center justify-content-between flex-wrap" style="gap: 8px;">';
                    htmlInscribir += '<span><i class="fas fa-gift text-warning mr-1"></i> El cliente <b>no está vinculado</b> al programa de fidelización Puntos Pizza.</span>';
                    htmlInscribir += '<button type="button" class="btn btn-xs btn-primary font-weight-bold py-1 px-3 shadow-sm" id="btnInscribirFidelizacion"><i class="fas fa-user-plus mr-1"></i> [ + Vincular a Puntos Pizza ]</button>';
                    htmlInscribir += '</div>';
                    $("#franjaFidelizacion").html(htmlInscribir).removeClass("border-primary border-danger border-secondary").addClass("border-info").slideDown(150);

                    $("#btnInscribirFidelizacion").off("click").on("click", function () {
                        inscribirClienteFidelizacion(correo);
                    });
                }
            });
        }
    }).fail(function () {
        $("#franjaFidelizacion").slideUp(150);
    });
}

function inscribirClienteFidelizacion(correo) {
    if (!correo) return;
    $("#btnInscribirFidelizacion").prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-1'></i> Vinculando...");
    $.getJSON("ServiciosClienteFidelizacion?idoperacion=2&correo=" + encodeURIComponent(correo) + "&canal=POS", function (resp) {
        if (resp && resp.respuesta) {
            alert("🎉 ¡El cliente fue ingresado exitosamente al programa de fidelización Puntos Pizza!");
            consultarFidelizacionCliente(correo);
        } else {
            alert("No fue posible vincular al cliente al programa de fidelización. Verifique el correo ingresado.");
            $("#btnInscribirFidelizacion").prop("disabled", false).html("<i class='fas fa-user-plus mr-1'></i> [ + Vincular a Puntos Pizza ]");
        }
    }).fail(function () {
        alert("Error de conexión al intentar vincular al cliente a fidelización.");
        $("#btnInscribirFidelizacion").prop("disabled", false).html("<i class='fas fa-user-plus mr-1'></i> [ + Vincular a Puntos Pizza ]");
    });
}

function fechaVenceLegible(fecha) {
    if (!fecha || fecha.length < 10) return '';
    var meses = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
    var mes = parseInt(fecha.substring(5, 7), 10);
    var dia = parseInt(fecha.substring(8, 10), 10);
    if (isNaN(mes) || isNaN(dia) || mes < 1 || mes > 12) return '';
    return dia + ' de ' + meses[mes - 1];
}

/* =========================================================================
   CONTROL DE BENEFICIO - PRECIO EMPLEADO (NÓMINA & VERIFICACIÓN OTP)
   ========================================================================= */
function initValidacionPrecioEmpleado() {
    $("#btnRemoverPrecioEmpleado").on("click", function (e) {
        e.preventDefault();
        if (confirm("¿Desea quitar el beneficio de Precio Empleado de este pedido? Se removerán los productos a precio empleado de la comanda.")) {
            draftLineas = draftLineas.filter(function (l) { return !l.esEmpleado; });
            empleadoPrecioEmpleadoValidado = null;
            actualizarBadgePrecioEmpleado();
            cotizarEnVivo();
        }
    });

    $("#txtBuscarEmpleadoPrecioEmp").on("input keyup", function () {
        var q = $(this).val().trim();
        if (timerBusquedaEmpleado) clearTimeout(timerBusquedaEmpleado);
        if (q.length < 2) {
            $("#listaResultadosEmpleados").hide().empty();
            return;
        }
        timerBusquedaEmpleado = setTimeout(function () {
            buscarEmpleadosNomina(q);
        }, 280);
    });

    $("#btnCambiarEmpleadoPrecioEmp").on("click", function () {
        empleadoSeleccionadoTemporal = null;
        $("#tarjetaEmpleadoSeleccionado").hide();
        $("#seccionEnvioCodigoPrecioEmp").hide();
        $("#seccionValidarCodigoPrecioEmp").hide();
        $("#alertaPrecioEmpleado").hide().empty();
        $("#seccionBusquedaEmpleado").show();
        $("#txtBuscarEmpleadoPrecioEmp").val("").focus();
    });

    $("#btnEnviarCodigoPrecioEmp, #linkReenviarCodigoPrecioEmp").on("click", function (e) {
        e.preventDefault();
        enviarCodigoPrecioEmpleado();
    });

    $("#btnValidarCodigoPrecioEmp").on("click", function () {
        validarCodigoPrecioEmpleado();
    });

    $("#txtCodigoVerifPrecioEmp").on("keypress", function (e) {
        if (e.which === 13) {
            validarCodigoPrecioEmpleado();
        }
    });

    $("#modalValidacionPrecioEmpleado").on("hidden.bs.modal", function () {
        if (!empleadoPrecioEmpleadoValidado) {
            productoEmpleadoPendienteId = null;
        }
    });
}

function actualizarBadgePrecioEmpleado() {
    if (empleadoPrecioEmpleadoValidado) {
        $("#txtDetallePrecioEmpleadoActivo").text(
            "Precio Empleado: " + empleadoPrecioEmpleadoValidado.nombre + " (CC: " + empleadoPrecioEmpleadoValidado.cedula + ") | Cód: " + empleadoPrecioEmpleadoValidado.codigo
        );
        $("#badgePrecioEmpleadoActivo").css("display", "flex");
    } else {
        $("#badgePrecioEmpleadoActivo").hide();
    }
}

function abrirModalValidacionPrecioEmpleado() {
    empleadoSeleccionadoTemporal = null;
    $("#txtBuscarEmpleadoPrecioEmp").val("");
    $("#listaResultadosEmpleados").hide().empty();
    $("#tarjetaEmpleadoSeleccionado").hide();
    $("#seccionEnvioCodigoPrecioEmp").hide();
    $("#seccionValidarCodigoPrecioEmp").hide();
    $("#txtCodigoVerifPrecioEmp").val("");
    $("#alertaPrecioEmpleado").hide().empty();
    $("#seccionBusquedaEmpleado").show();
    $("#modalValidacionPrecioEmpleado").modal("show");
    setTimeout(function () {
        $("#txtBuscarEmpleadoPrecioEmp").focus();
    }, 400);
}

function buscarEmpleadosNomina(q) {
    $("#listaResultadosEmpleados").html("<div class='p-2 text-center text-muted small'><i class='fas fa-spinner fa-spin mr-1'></i> Buscando en nómina activa...</div>").show();
    $.getJSON("BuscarEmpleadosPrecioEmpleado?q=" + encodeURIComponent(q), function (empleados) {
        var $l = $("#listaResultadosEmpleados");
        $l.empty();
        if (!empleados || empleados.length === 0) {
            $l.html("<div class='p-2 text-muted small text-center'><i class='fas fa-info-circle mr-1'></i> No se encontraron colaboradores activos con ese criterio.</div>");
            return;
        }
        $.each(empleados, function (i, emp) {
            var $item = $("<a href='javascript:void(0)' class='list-group-item list-group-item-action py-2 px-3'></a>");
            $item.append("<div class='d-flex justify-content-between align-items-center'><strong class='text-dark'>" + emp.nombre + "</strong><span class='badge badge-secondary'>CC: " + emp.cedula + "</span></div>");
            var emailTxt = emp.tieneEmail
                ? ("<span class='text-muted small'><i class='fas fa-envelope mr-1 text-primary'></i>" + emp.emailEnmascarado + "</span>")
                : "<span class='text-danger small font-weight-bold'><i class='fas fa-exclamation-triangle mr-1'></i>Sin correo registrado en nómina</span>";
            $item.append("<div>" + emailTxt + "</div>");
            $item.on("click", function () {
                seleccionarEmpleadoNomina(emp);
            });
            $l.append($item);
        });
    }).fail(function () {
        $("#listaResultadosEmpleados").html("<div class='p-2 text-danger small text-center'><i class='fas fa-exclamation-triangle mr-1'></i> Error al consultar base de nómina.</div>");
    });
}

function seleccionarEmpleadoNomina(emp) {
    empleadoSeleccionadoTemporal = emp;
    $("#listaResultadosEmpleados").hide().empty();
    $("#seccionBusquedaEmpleado").hide();
    $("#txtNombreEmpleadoSel").text(emp.nombre);
    $("#txtCedulaEmpleadoSel").text(emp.cedula);
    $("#txtEmailEmpleadoSel").text(emp.emailEnmascarado || "Sin correo");
    $("#badgeEstadoSemanaEmpleado").html("<span class='text-muted small'><i class='fas fa-spinner fa-spin mr-1'></i> Verificando frecuencia semanal...</span>");
    $("#tarjetaEmpleadoSeleccionado").show();
    $("#alertaPrecioEmpleado").hide().empty();

    // Validar frecuencia semanal de lunes a domingo
    $.getJSON("api/precio-empleado?accion=frecuencia&idempleado=" + emp.id, function (resp) {
        if (resp.exito) {
            if (resp.yaPidio) {
                $("#badgeEstadoSemanaEmpleado").html("<span class='badge badge-danger p-1'><i class='fas fa-ban mr-1'></i> Límite semanal alcanzado: Ya redimió esta semana</span>");
                $("#seccionEnvioCodigoPrecioEmp").hide();
                mostrarAlertaPrecioEmp("danger", "⛔ <b>No es posible redimir:</b> El colaborador <b>" + emp.nombre + "</b> ya pidió su pizza de precio empleado esta semana (límite: 1 pizza por semana).");
            } else {
                $("#badgeEstadoSemanaEmpleado").html("<span class='badge badge-success p-1'><i class='fas fa-check-circle mr-1'></i> Habilitado para redimir esta semana</span>");
                if (!emp.tieneEmail) {
                    $("#seccionEnvioCodigoPrecioEmp").hide();
                    mostrarAlertaPrecioEmp("warning", "⚠️ <b>Atención:</b> Este colaborador no tiene correo electrónico registrado en nómina. Para redimir el beneficio a través del Contact Center, Talento Humano debe registrar su correo en nómina.");
                } else {
                    $("#seccionEnvioCodigoPrecioEmp").show();
                    $("#alertaPrecioEmpleado").hide();
                }
            }
        } else {
            $("#badgeEstadoSemanaEmpleado").html("<span class='badge badge-warning p-1'>Error verificando frecuencia</span>");
        }
    }).fail(function () {
        $("#badgeEstadoSemanaEmpleado").html("<span class='badge badge-danger p-1'>Error de conexión</span>");
    });
}

function enviarCodigoPrecioEmpleado() {
    if (!empleadoSeleccionadoTemporal) return;
    var $btn = $("#btnEnviarCodigoPrecioEmp");
    $btn.prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-1'></i> Generando y enviando código OTP...");
    $("#alertaPrecioEmpleado").hide();

    var tiendaId = idTiendaSeleccionada() || 1;

    $.ajax({
        type: "POST",
        url: "api/precio-empleado",
        data: {
            accion: "enviar",
            idempleado: empleadoSeleccionadoTemporal.id,
            idtienda: tiendaId,
            valor: 0
        },
        dataType: "json",
        success: function (resp) {
            $btn.prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo de Nómina");
            if (resp.exito) {
                mostrarAlertaPrecioEmp("success", "📨 <b>¡Código generado y enviado!</b> Se envió un correo a <u>" + (resp.emailEnmascarado || empleadoSeleccionadoTemporal.emailEnmascarado) + "</u>. Pídele al colaborador que revise su buzón y te brinde el código.");
                $("#seccionValidarCodigoPrecioEmp").show();
                $("#txtCodigoVerifPrecioEmp").val("").focus();
            } else {
                mostrarAlertaPrecioEmp("danger", "❌ Error: " + (resp.mensaje || "No fue posible enviar el código."));
            }
        },
        error: function (xhr) {
            $btn.prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo de Nómina");
            mostrarAlertaPrecioEmp("danger", "❌ Error de conexión al generar código: " + (xhr.statusText || "Error de red"));
        }
    });
}

function validarCodigoPrecioEmpleado() {
    if (!empleadoSeleccionadoTemporal) return;
    var codigo = ($("#txtCodigoVerifPrecioEmp").val() || "").trim().toUpperCase();
    if (!codigo) {
        mostrarAlertaPrecioEmp("warning", "Por favor ingresa el código de verificación dictado por el colaborador.");
        $("#txtCodigoVerifPrecioEmp").focus();
        return;
    }

    var $btn = $("#btnValidarCodigoPrecioEmp");
    $btn.prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-1'></i> Validando código...");

    $.ajax({
        type: "POST",
        url: "api/precio-empleado",
        data: {
            accion: "validar",
            idempleado: empleadoSeleccionadoTemporal.id,
            codigo: codigo
        },
        dataType: "json",
        success: function (resp) {
            $btn.prop("disabled", false).html("<i class='fas fa-check-circle mr-1'></i> Validar Código y Autorizar");
            if (resp.exito && resp.valido) {
                empleadoPrecioEmpleadoValidado = {
                    id: empleadoSeleccionadoTemporal.id,
                    cedula: empleadoSeleccionadoTemporal.cedula,
                    nombre: empleadoSeleccionadoTemporal.nombre,
                    email: empleadoSeleccionadoTemporal.email,
                    emailEnmascarado: empleadoSeleccionadoTemporal.emailEnmascarado,
                    codigo: resp.codigo
                };

                actualizarBadgePrecioEmpleado();

                $("#modalValidacionPrecioEmpleado").one("hidden.bs.modal", function () {
                    alert("🎉 ¡Código validado exitosamente!\n\nBeneficiario: " + empleadoPrecioEmpleadoValidado.nombre + "\nCédula: " + empleadoPrecioEmpleadoValidado.cedula + "\n\nAhora puedes personalizar la pizza del colaborador.");

                    if (productoEmpleadoPendienteId) {
                        var pid = productoEmpleadoPendienteId;
                        productoEmpleadoPendienteId = null;
                        abrirModalProducto(pid);
                    }
                });

                $("#modalValidacionPrecioEmpleado").modal("hide");
            } else {
                mostrarAlertaPrecioEmp("danger", "❌ " + (resp.mensaje || "Código inválido."));
                $("#txtCodigoVerifPrecioEmp").focus();
            }
        },
        error: function (xhr) {
            $btn.prop("disabled", false).html("<i class='fas fa-check-circle mr-1'></i> Validar Código y Autorizar");
            mostrarAlertaPrecioEmp("danger", "❌ Error al validar código: " + (xhr.statusText || "Error de red"));
        }
    });
}

function mostrarAlertaPrecioEmp(tipo, html) {
    var $a = $("#alertaPrecioEmpleado");
    $a.removeClass("alert-info alert-success alert-danger alert-warning")
        .addClass("alert-" + tipo)
        .html(html)
        .show();
}

/* =========================================================================
   GESTIÓN DE REDENCIÓN Y REVERSA DE PUNTOS PIZZA (FIDELIZACIÓN)
   ========================================================================= */
function initGestionPuntosPizza() {
    $("#btnTriggerRedimirPuntos").on("click", function (e) {
        e.preventDefault();
        abrirModalRedencionPuntos();
    });

    $("#btnEnviarCodigoRedencionPuntos").on("click", function (e) {
        e.preventDefault();
        enviarCodigoRedencionPuntos();
    });

    $("#btnValidarYConfirmarCodigoPuntos").on("click", function (e) {
        e.preventDefault();
        validarYConfirmarCodigoRedencionPuntos();
    });

    $("#linkReenviarCodigoPuntos").on("click", function (e) {
        e.preventDefault();
        enviarCodigoRedencionPuntos();
    });

    $("#txtCodigoVerifPuntos").on("keypress", function (e) {
        if (e.which === 13) {
            e.preventDefault();
            validarYConfirmarCodigoRedencionPuntos();
        }
    });
}

function calcularPuntosRequeridosComanda() {
    var pts = 0;
    if (draftLineas && draftLineas.length > 0) {
        for (var i = 0; i < draftLineas.length; i++) {
            pts += ((draftLineas[i].precioPuntos || 0) * (draftLineas[i].cantidad || 1));
        }
    }
    return Math.round(pts);
}

function actualizarCajaPuntosComanda(totalPuntosReq) {
    if (totalPuntosReq > 0) {
        $("#boxPuntosPizzaComanda").show();
        var faltantes = Math.max(0, totalPuntosReq - puntosRedimidos);
        if (puntosRedimidos >= totalPuntosReq) {
            $("#badgePuntosRequeridosComanda")
                .removeClass("badge-warning")
                .addClass("badge-success")
                .html("<i class='fas fa-check mr-1'></i>" + totalPuntosReq + " pts (Redimidos)");
            $("#txtEstadoPuntosComanda").html(
                "<span class='text-success font-weight-bold'><i class='fas fa-check-circle mr-1'></i> Redención confirmada en BD (" + puntosRedimidos + " pts)</span>"
            );
            $("#btnTriggerRedimirPuntos")
                .removeClass("btn-warning")
                .addClass("btn-outline-success")
                .html("<i class='fas fa-check mr-1'></i> Redimido");
        } else {
            $("#badgePuntosRequeridosComanda")
                .removeClass("badge-success")
                .addClass("badge-warning")
                .text(totalPuntosReq + " pts");
            $("#txtEstadoPuntosComanda").html(
                "<span class='text-danger font-weight-bold'><i class='fas fa-exclamation-triangle mr-1'></i> Pendiente (" + faltantes + " pts por redimir)</span>"
            );
            $("#btnTriggerRedimirPuntos")
                .removeClass("btn-outline-success")
                .addClass("btn-warning")
                .html("<i class='fas fa-coins mr-1'></i> Redimir Puntos");
        }
    } else {
        $("#boxPuntosPizzaComanda").hide();
        // Si no quedan productos de puntos pero se habían redimido puntos, reversarlos automáticamente
        if (idsRedencionPedido && idsRedencionPedido.length > 0) {
            reversarRedencionesActivas("Se eliminaron los productos de puntos de la comanda");
            alert("ℹ️ Se eliminaron los productos de puntos de la comanda. Los puntos redimidos fueron devueltos automáticamente al saldo del cliente.");
        }
    }
}

function abrirModalRedencionPuntos() {
    var totalReq = calcularPuntosRequeridosComanda();
    if (totalReq <= 0) {
        alert("La comanda actual no contiene productos que requieran redención de Puntos Pizza.");
        return;
    }

    var emailCli = (clienteActual && clienteActual.email ? clienteActual.email.trim() : "") || ($("#cliEmail").val() || "").trim();
    if (!emailCli) {
        alert("⚠️ ATENCIÓN: El cliente debe tener un correo electrónico registrado para enviarle el código de verificación de puntos.\n\nPor favor digite el correo en la casilla 'Correo Electrónico' del cliente.");
        $("#cliEmail").focus();
        return;
    }

    var pendientes = Math.max(0, totalReq - puntosRedimidos);
    $("#lblPuntosReqModal").text(totalReq + " pts");
    $("#lblPuntosYaRedimidosModal").text(puntosRedimidos + " pts");
    $("#lblPuntosPendientesModal").text(pendientes + " pts");
    $("#txtCorreoRedencionPuntos").val(emailCli);
    $("#txtCodigoVerifPuntos").val("");
    $("#seccionValidarCodigoPuntos").hide();
    $("#seccionEnvioCodigoPuntos").show();
    $("#alertaRedencionPuntosModal").hide().empty();
    $("#lblPuntosDisponiblesModal").html("<i class='fas fa-spinner fa-spin mr-1'></i> Consultando...");
    $("#btnEnviarCodigoRedencionPuntos").prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo");

    // Consultar saldo actual del cliente
    $.getJSON("ValidarRedencionPuntos?correo=" + encodeURIComponent(emailCli), function (data) {
        if (data && data.respuesta === "OK") {
            var saldo = Math.round(parseFloat(data.puntos) || 0);
            $("#lblPuntosDisponiblesModal").text(saldo + " pts");
            if (saldo < pendientes) {
                mostrarAlertaPuntosModal("danger", "⛔ <b>Saldo insuficiente:</b> El cliente tiene <b>" + saldo + " pts</b> y el pedido requiere redimir <b>" + pendientes + " pts</b>.");
                $("#btnEnviarCodigoRedencionPuntos").prop("disabled", true);
            }
        } else {
            $("#lblPuntosDisponiblesModal").text("No vinculado");
            mostrarAlertaPuntosModal("warning", "⚠️ <b>Cliente no vinculado:</b> Este correo no se encuentra registrado en el programa de Puntos Pizza. Utilice el botón «[ + Vincular a Puntos Pizza ]» en la franja superior.");
            $("#btnEnviarCodigoRedencionPuntos").prop("disabled", true);
        }
    }).fail(function () {
        $("#lblPuntosDisponiblesModal").text("Error consultando saldo");
    });

    $("#modalRedimirPuntosPOS").modal("show");
}

function enviarCodigoRedencionPuntos() {
    var emailCli = $("#txtCorreoRedencionPuntos").val().trim();
    if (!emailCli) {
        mostrarAlertaPuntosModal("danger", "Ingrese un correo electrónico válido.");
        return;
    }

    var totalReq = calcularPuntosRequeridosComanda();
    var puntosARedimir = Math.max(0, totalReq - puntosRedimidos);
    if (puntosARedimir <= 0) {
        mostrarAlertaPuntosModal("info", "Todos los puntos de este pedido ya han sido redimidos.");
        return;
    }

    var $btn = $("#btnEnviarCodigoRedencionPuntos");
    $btn.prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-2'></i> Enviando código...");
    $("#alertaRedencionPuntosModal").hide();

    // 1. Validar saldo
    $.getJSON("ValidarRedencionPuntos?correo=" + encodeURIComponent(emailCli), function (data1) {
        if (!data1 || data1.respuesta !== "OK") {
            $btn.prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo");
            mostrarAlertaPuntosModal("danger", "El cliente no está registrado en el programa de fidelización.");
            return;
        }

        var saldo = Math.round(parseFloat(data1.puntos) || 0);
        if (saldo < puntosARedimir) {
            $btn.prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo");
            mostrarAlertaPuntosModal("danger", "Saldo insuficiente: el cliente tiene " + saldo + " pts y requiere " + puntosARedimir + " pts.");
            return;
        }

        // 2. Generar y enviar OTP al correo
        var fechaBD = obtenerFechaFormatoBD();
        var idTienda = idTiendaSeleccionada() || 1;
        $.getJSON("CrearCodigoValidarRedencionPuntos?correo=" + encodeURIComponent(emailCli)
            + "&puntosredimir=" + puntosARedimir
            + "&fechasistema=" + encodeURIComponent(fechaBD)
            + "&idtienda=" + idTienda, function (data2) {
                if (data2) {
                    mostrarAlertaPuntosModal("success", "✅ <b>Código enviado:</b> Se ha enviado el código de verificación al correo <b>" + emailCli + "</b>. Solicítelo al cliente e ingréselo a continuación.");
                    $("#seccionValidarCodigoPuntos").slideDown();
                    $("#txtCodigoVerifPuntos").val("").focus();
                    $btn.html("<i class='fas fa-check mr-2'></i> Código Despachado");
                } else {
                    $btn.prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo");
                    mostrarAlertaPuntosModal("danger", "No se pudo generar el código de verificación. Intente nuevamente.");
                }
            }).fail(function (xhr) {
                $btn.prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo");
                mostrarAlertaPuntosModal("danger", "Error de comunicación al generar código: " + (xhr.statusText || "Error de red"));
            });
    }).fail(function (xhr) {
        $btn.prop("disabled", false).html("<i class='fas fa-paper-plane mr-2'></i> Generar y Enviar Código al Correo");
        mostrarAlertaPuntosModal("danger", "Error validando saldo del cliente: " + (xhr.statusText || "Error de red"));
    });
}

function validarYConfirmarCodigoRedencionPuntos() {
    var codigo = $("#txtCodigoVerifPuntos").val().trim();
    if (!codigo) {
        mostrarAlertaPuntosModal("warning", "Debe ingresar el código de verificación para continuar.");
        $("#txtCodigoVerifPuntos").focus();
        return;
    }

    var emailCli = $("#txtCorreoRedencionPuntos").val().trim();
    var fechaBD = obtenerFechaFormatoBD();
    var idTienda = idTiendaSeleccionada() || 1;
    var totalReq = calcularPuntosRequeridosComanda();
    var puntosARedimir = Math.max(0, totalReq - puntosRedimidos);

    var $btn = $("#btnValidarYConfirmarCodigoPuntos");
    $btn.prop("disabled", true).html("<i class='fas fa-spinner fa-spin mr-1'></i> Validando código...");
    $("#alertaRedencionPuntosModal").hide();

    // 1. Validar existencia del código
    $.getJSON("ValidarExistenciaCodigoRedencion?correo=" + encodeURIComponent(emailCli)
        + "&codigo=" + encodeURIComponent(codigo)
        + "&fechasistema=" + encodeURIComponent(fechaBD), function (data1) {
            if (data1 && data1.respuesta) {
                // Código válido: realizar la redención en base de datos
                $btn.html("<i class='fas fa-spinner fa-spin mr-1'></i> Confirmando redención...");
                $.getJSON("RealizarRedencionPuntos?correo=" + encodeURIComponent(emailCli)
                    + "&codigo=" + encodeURIComponent(codigo)
                    + "&puntosredimir=" + puntosARedimir
                    + "&idtienda=" + idTienda
                    + "&idpedido=0", function (data2) {
                        $btn.prop("disabled", false).html("<i class='fas fa-check-circle mr-1'></i> Validar Código y Confirmar Redención");
                        if (data2 && data2.respuesta === "OK") {
                            idsRedencionPedido.push(data2.idredencion);
                            puntosRedimidos += puntosARedimir;

                            $("#modalRedimirPuntosPOS").modal("hide");
                            var ptsRest = (data2.puntosrestantes != null) ? Math.round(data2.puntosrestantes) : "-";
                            alert("🎉 ¡REDENCIÓN DE PUNTOS EXITOSA!\n\n"
                                + "• Puntos redimidos: " + puntosARedimir + " pts\n"
                                + "• ID Transacción: #" + data2.idredencion + "\n"
                                + "• Saldo restante del cliente: " + ptsRest + " pts\n\n"
                                + "Ya puede continuar con el despacho del pedido.");

                            actualizarCajaPuntosComanda(calcularPuntosRequeridosComanda());
                            cotizarEnVivo();
                        } else {
                            var det = (data2 && data2.detalle) ? ("<br>" + data2.detalle) : "";
                            mostrarAlertaPuntosModal("danger", "⛔ No se pudo finalizar la redención: " + det);
                        }
                    }).fail(function (xhr) {
                        $btn.prop("disabled", false).html("<i class='fas fa-check-circle mr-1'></i> Validar Código y Confirmar Redención");
                        mostrarAlertaPuntosModal("danger", "Error de red al aplicar redención: " + (xhr.statusText || "Error"));
                    });
            } else {
                $btn.prop("disabled", false).html("<i class='fas fa-check-circle mr-1'></i> Validar Código y Confirmar Redención");
                mostrarAlertaPuntosModal("danger", "❌ Código de verificación incorrecto, ya usado o vencido.");
                $("#txtCodigoVerifPuntos").focus();
            }
        }).fail(function (xhr) {
            $btn.prop("disabled", false).html("<i class='fas fa-check-circle mr-1'></i> Validar Código y Confirmar Redención");
            mostrarAlertaPuntosModal("danger", "Error al comprobar código de verificación: " + (xhr.statusText || "Error"));
        });
}

function reversarRedencionesActivas(motivo) {
    if (!idsRedencionPedido || idsRedencionPedido.length === 0) return;
    var mot = motivo || "Pedido cancelado o reiniciado";
    for (var i = 0; i < idsRedencionPedido.length; i++) {
        $.ajax({
            url: "ReversarRedencionPedido?idredencion=" + idsRedencionPedido[i] + "&puntos=0&motivo=" + encodeURIComponent(mot),
            dataType: "json",
            async: false,
            success: function (d) {
                console.log("Redención #" + idsRedencionPedido[i] + " reversada exitosamente:", d);
            },
            error: function (e) {
                console.error("Error reversando redención #" + idsRedencionPedido[i] + ":", e);
            }
        });
    }
    idsRedencionPedido = [];
    puntosRedimidos = 0;
}

function mostrarAlertaPuntosModal(tipo, html) {
    var $a = $("#alertaRedencionPuntosModal");
    $a.removeClass("alert-info alert-success alert-danger alert-warning")
        .addClass("alert-" + tipo)
        .html(html)
        .show();
}

function obtenerFechaFormatoBD() {
    var date = new Date();
    var year = date.getFullYear();
    var month = String(date.getMonth() + 1).padStart(2, '0');
    var day = String(date.getDate()).padStart(2, '0');
    return (year + "/" + month + "/" + day);
}

/* =========================================================================
   GESTIÓN DE EXONERACIÓN DE COBRO DE DOMICILIO CON AUDITORÍA
   ========================================================================= */
function initGestionExoneracionDomicilio() {
    $("#btnExonerarDomicilio").on("click", function () {
        $("#cboMotivoExoneracionDomicilio").val("");
        $("#txtJustificacionExoneracionDomicilio").val("");
        $("#modalExonerarDomicilio").modal("show");
    });

    $("#btnConfirmarExonerarDomicilio").on("click", function () {
        var motivo = $("#cboMotivoExoneracionDomicilio").val();
        var just = $("#txtJustificacionExoneracionDomicilio").val().trim();

        if (!motivo) {
            alert("⚠️ Debe seleccionar un motivo formal para exonerar el cobro de domicilio.");
            $("#cboMotivoExoneracionDomicilio").focus();
            return;
        }

        if (motivo === "OTRO" && just.length < 5) {
            alert("⚠️ Al seleccionar 'Otro', es obligatorio ingresar una justificación detallada (mínimo 5 caracteres) para auditoría.");
            $("#txtJustificacionExoneracionDomicilio").focus();
            return;
        }

        domicilioExonerado.activo = true;
        domicilioExonerado.motivo = motivo;
        domicilioExonerado.justificacion = just;

        $("#modalExonerarDomicilio").modal("hide");
        cotizarEnVivo();
    });

    $("#btnRestaurarDomicilio").on("click", function () {
        domicilioExonerado.activo = false;
        domicilioExonerado.motivo = "";
        domicilioExonerado.justificacion = "";
        cotizarEnVivo();
    });
}

/* =========================================================================
   HISTORIAL DE PEDIDOS, NOTIFICACIONES Y OFERTAS VIGENTES DEL CLIENTE
   ========================================================================= */
var contextoClientePOS = {
    idcliente: 0,
    ofertas: [],
    notificaciones: null,
    ultimosPedidos: [],
    detallesPorPedido: {},
    cargando: false
};

function escHtmlClientePOS(txt) {
    return String(txt === null || txt === undefined ? "" : txt)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function limpiarContextoHistoricoYOfertasCliente() {
    contextoClientePOS = {
        idcliente: 0,
        ofertas: [],
        notificaciones: null,
        ultimosPedidos: [],
        detallesPorPedido: {},
        cargando: false
    };
    $("#resumenUltimoPedidoComanda").empty();
    $("#badgesClienteComanda").empty();
    $("#boxInfoClienteComanda").hide();
}

function cargarContextoHistoricoYOfertasCliente(idCliente) {
    var idNum = parseInt(idCliente, 10) || 0;
    if (idNum <= 0) {
        limpiarContextoHistoricoYOfertasCliente();
        return;
    }

    contextoClientePOS = {
        idcliente: idNum,
        ofertas: [],
        notificaciones: null,
        ultimosPedidos: [],
        detallesPorPedido: {},
        cargando: true
    };

    $("#resumenUltimoPedidoComanda").html("<span class='text-muted'><i class='fas fa-spinner fa-spin mr-1'></i>Consultando historial y ofertas...</span>");
    $("#badgesClienteComanda").empty();
    $("#boxInfoClienteComanda").show();

    var reqOfertas = $.ajax({
        url: "CRUDOfertaCliente?idoperacion=6&idcliente=" + idNum,
        type: "GET",
        dataType: "json"
    });

    var reqNotif = $.ajax({
        url: "ObtenerNotificacionesCliente?idcliente=" + idNum,
        type: "GET",
        dataType: "json"
    });

    var reqPedidos = $.ajax({
        url: "ConsultaUltimosPedidosCliente?idcliente=" + idNum,
        type: "GET",
        dataType: "json"
    });

    $.when(reqOfertas, reqNotif, reqPedidos).always(function (resOfertas, resNotif, resPedidos) {
        if (contextoClientePOS.idcliente !== idNum) return;

        var ofertas = (resOfertas && Array.isArray(resOfertas[0])) ? resOfertas[0] : (Array.isArray(resOfertas) ? resOfertas : []);
        var notif = (resNotif && resNotif[0] && typeof resNotif[0] === "object" && !Array.isArray(resNotif[0]) && resNotif[1] === "success")
            ? resNotif[0]
            : ((resNotif && !Array.isArray(resNotif) && resNotif.ultimopedido !== undefined) ? resNotif : null);
        var pedidos = (resPedidos && Array.isArray(resPedidos[0])) ? resPedidos[0] : (Array.isArray(resPedidos) ? resPedidos : []);

        contextoClientePOS.ofertas = ofertas;
        contextoClientePOS.notificaciones = notif;
        contextoClientePOS.ultimosPedidos = pedidos;

        if (!pedidos || pedidos.length === 0) {
            contextoClientePOS.cargando = false;
            renderResumenComandaClientePOS();
            return;
        }

        var promesasDetalle = [];
        $.each(pedidos, function (_, ped) {
            if (!ped || !ped.idpedido) return;
            var pDet = $.ajax({
                url: "ConsultarDetallePedido?numeropedido=" + ped.idpedido,
                type: "GET",
                dataType: "json"
            }).done(function (detData) {
                if (contextoClientePOS.idcliente === idNum) {
                    contextoClientePOS.detallesPorPedido[ped.idpedido] = Array.isArray(detData) ? detData : [];
                }
            }).fail(function () {
                if (contextoClientePOS.idcliente === idNum) {
                    contextoClientePOS.detallesPorPedido[ped.idpedido] = [];
                }
            });
            promesasDetalle.push(pDet);
        });

        $.when.apply($, promesasDetalle).always(function () {
            if (contextoClientePOS.idcliente !== idNum) return;
            contextoClientePOS.cargando = false;
            renderResumenComandaClientePOS();
        });
    });
}

function formatearLineaDetalleHistorialPOS(d) {
    var cant = d.cantidad ? (d.cantidad + "x ") : "";
    var prod = escHtmlClientePOS(d.nombreproducto || "Producto");
    var esp = [];
    if (d.especialidad1) esp.push(escHtmlClientePOS(d.especialidad1) + (d.modespecialidad1 ? " (" + escHtmlClientePOS(d.modespecialidad1) + ")" : ""));
    if (d.especialidad2) esp.push(escHtmlClientePOS(d.especialidad2) + (d.modespecialidad2 ? " (" + escHtmlClientePOS(d.modespecialidad2) + ")" : ""));
    var desc = cant + prod + (esp.length > 0 ? " [" + esp.join(" / ") + "]" : "");
    if (d.observacion && String(d.observacion).trim() !== "") {
        desc += " <span class='text-muted'>(" + escHtmlClientePOS(d.observacion) + ")</span>";
    }
    return desc;
}

function renderResumenComandaClientePOS() {
    var pedidos = contextoClientePOS.ultimosPedidos || [];
    var ofertas = contextoClientePOS.ofertas || [];
    var notif = contextoClientePOS.notificaciones || {};

    var htmlResumen = "";
    if (pedidos.length > 0) {
        var ultimo = pedidos[0];
        var fechaTexto = ultimo.fechainsercion || notif.ultimopedido || "Reciente";
        var tiendaTexto = ultimo.tienda || "Tienda";
        var pagoTexto = ultimo.formapago || notif.formapago || "";
        var totalTexto = ultimo.totalneto ? ("$" + formatearPesos(ultimo.totalneto)) : "";
        htmlResumen += "<div><i class='fas fa-receipt text-info mr-1'></i><b>Último pedido:</b> #" + escHtmlClientePOS(ultimo.idpedido)
            + " · " + escHtmlClientePOS(fechaTexto) + " · " + escHtmlClientePOS(tiendaTexto)
            + (totalTexto ? " · <b>" + escHtmlClientePOS(totalTexto) + "</b>" : "")
            + (pagoTexto ? " (" + escHtmlClientePOS(pagoTexto) + ")" : "")
            + "</div>";
        if (ultimo.direccion && String(ultimo.direccion).trim() !== "") {
            htmlResumen += "<div class='text-dark text-truncate mt-1' title='" + escHtmlClientePOS(ultimo.direccion) + "'>"
                + "<i class='fas fa-map-marker-alt text-danger mr-1'></i><b>Dir:</b> " + escHtmlClientePOS(ultimo.direccion)
                + "</div>";
        }

        var detalles = contextoClientePOS.detallesPorPedido[ultimo.idpedido] || [];
        if (detalles.length > 0) {
            var itemsTxt = [];
            $.each(detalles.slice(0, 3), function (_, d) {
                itemsTxt.push(formatearLineaDetalleHistorialPOS(d));
            });
            if (detalles.length > 3) {
                itemsTxt.push("+" + (detalles.length - 3) + " más");
            }
            htmlResumen += "<div class='text-muted text-truncate mt-1' title='Ver detalle completo en historial'>"
                + "<i class='fas fa-pizza-slice mr-1'></i>" + itemsTxt.join(" · ")
                + "</div>";
        }
    } else if (notif && notif.ultimopedido) {
        htmlResumen += "<div><i class='fas fa-clock text-info mr-1'></i><b>Último pedido:</b> "
            + escHtmlClientePOS(notif.ultimopedido)
            + (notif.formapago ? " (" + escHtmlClientePOS(notif.formapago) + ")" : "")
            + "</div>";
    } else {
        htmlResumen += "<div class='text-muted'><i class='fas fa-info-circle mr-1'></i>Cliente sin pedidos recientes registrados.</div>";
    }

    var badgesHtml = "";
    if (ofertas.length > 0) {
        badgesHtml += "<span class='badge badge-success px-2 py-1' style='cursor:pointer;' onclick='abrirModalHistorialClientePOS()'>"
            + "<i class='fas fa-gift mr-1'></i>" + ofertas.length + " oferta" + (ofertas.length === 1 ? "" : "s") + " vigente" + (ofertas.length === 1 ? "" : "s")
            + "</span>";
    } else {
        badgesHtml += "<span class='badge badge-light border text-muted px-2 py-1'>Sin ofertas vigentes</span>";
    }

    if (notif && notif.pqrs && String(notif.pqrs).trim() !== "" && String(notif.pqrs).toUpperCase() !== "NO") {
        badgesHtml += "<span class='badge badge-warning px-2 py-1'><i class='fas fa-exclamation-triangle mr-1'></i>PQRS: " + escHtmlClientePOS(notif.pqrs) + "</span>";
    }

    $("#resumenUltimoPedidoComanda").html(htmlResumen);
    $("#badgesClienteComanda").html(badgesHtml);
    $("#boxInfoClienteComanda").show();
}

function aplicarCodigoOfertaDesdeModalPOS(codigo) {
    if (!codigo) return;
    $("#txtCodigoCupon").val(codigo);
    $("#modalHistorialClientePOS").modal("hide");
    if (typeof aplicarCodigoCupon === "function") {
        aplicarCodigoCupon();
    }
}

function usarDireccionDesdePedidoHistorial(idPed) {
    var pedidos = contextoClientePOS.ultimosPedidos || [];
    var target = null;
    for (var i = 0; i < pedidos.length; i++) {
        if (pedidos[i] && parseInt(pedidos[i].idpedido, 10) === parseInt(idPed, 10)) {
            target = pedidos[i];
            break;
        }
    }
    if (!target || !target.direccion) return;
    limpiarCamposNomenclaturaUI();
    $("#chkModoDirNomenclatura").prop("checked", false);
    aplicarModoNomenclaturaUI();
    $("#cliDireccion").val(target.direccion);
    clienteActual.direccion = target.direccion;
    sincronizarDatosCliente();
    verificarRevalidacionPorCambioDireccion();
    actualizarResumenClienteComanda();
    $("#modalHistorialClientePOS").modal("hide");
    if (obtenerTipoPedidoActual() === 1) {
        abrirModalMapa();
    }
}

function abrirModalHistorialClientePOS() {
    var ofertas = contextoClientePOS.ofertas || [];
    var pedidos = contextoClientePOS.ultimosPedidos || [];
    var notif = contextoClientePOS.notificaciones || {};

    var html = "";

    // Sección 1: Resumen / Notificaciones del cliente
    html += "<div class='alert alert-light border py-2 mb-3'>";
    html += "<div class='d-flex flex-wrap justify-content-between align-items-center' style='gap:8px;'>";
    html += "<div><b><i class='fas fa-user mr-1 text-primary'></i>" + escHtmlClientePOS(clienteActual.nombres || "Cliente") + "</b>"
        + (clienteActual.telefono ? " · Tel: " + escHtmlClientePOS(clienteActual.telefono) : "") + "</div>";
    if (notif && (notif.ultimopedido || notif.tiempopedido)) {
        html += "<div class='text-muted small'>Último pedido: <b>" + escHtmlClientePOS(notif.ultimopedido || "-") + "</b>"
            + (notif.tiempopedido ? " · Tiempo: " + escHtmlClientePOS(notif.tiempopedido) + " min" : "") + "</div>";
    }
    html += "</div>";
    if (notif && notif.pqrs && String(notif.pqrs).trim() !== "" && String(notif.pqrs).toUpperCase() !== "NO") {
        html += "<div class='mt-2 text-warning font-weight-bold'><i class='fas fa-exclamation-triangle mr-1'></i>PQRS registrado: " + escHtmlClientePOS(notif.pqrs) + "</div>";
    }
    html += "</div>";

    // Sección 2: Ofertas vigentes
    html += "<h6 class='font-weight-bold mb-2'><i class='fas fa-gift text-success mr-1'></i>Ofertas vigentes (" + ofertas.length + ")</h6>";
    if (ofertas.length === 0) {
        html += "<p class='text-muted small mb-3'>Este cliente no tiene ofertas vigentes pendientes por utilizar.</p>";
    } else {
        html += "<div class='list-group mb-3'>";
        $.each(ofertas, function (_, of) {
            var cod = of.codigopromocion ? String(of.codigopromocion).trim() : "";
            var obs = of.observacion ? String(of.observacion).trim() : "";
            var vence = of.fechacaducidad ? String(of.fechacaducidad).trim() : "";
            var saldo = parseFloat(of.saldo) || 0;

            html += "<div class='list-group-item py-2 d-flex justify-content-between align-items-center flex-wrap' style='gap:8px;'>";
            html += "<div>";
            html += "<div class='font-weight-bold text-dark'>" + escHtmlClientePOS(of.nombreoferta || "Oferta") + "</div>";
            html += "<div class='small text-muted'>";
            if (cod) html += "<span class='badge badge-info mr-1'>Cód: " + escHtmlClientePOS(cod) + "</span>";
            if (vence) html += "<span class='mr-2'>Vence: " + escHtmlClientePOS(vence) + "</span>";
            if (saldo > 0) html += "<span class='mr-2'>Saldo: $" + formatearPesos(saldo) + "</span>";
            if (obs) html += "<span>" + escHtmlClientePOS(obs) + "</span>";
            html += "</div></div>";
            if (cod) {
                html += "<button type='button' class='btn btn-sm btn-outline-success' onclick=\"aplicarCodigoOfertaDesdeModalPOS('" + escHtmlClientePOS(cod) + "')\">"
                    + "<i class='fas fa-tag mr-1'></i>Aplicar código</button>";
            }
            html += "</div>";
        });
        html += "</div>";
    }

    // Sección 3: Últimos pedidos y qué pidió
    html += "<h6 class='font-weight-bold mb-2'><i class='fas fa-history text-primary mr-1'></i>Últimos pedidos (" + pedidos.length + ")</h6>";
    if (pedidos.length === 0) {
        html += "<p class='text-muted small mb-0'>No se encontraron pedidos anteriores para este cliente.</p>";
    } else {
        $.each(pedidos, function (_, ped) {
            var detalles = contextoClientePOS.detallesPorPedido[ped.idpedido] || [];
            html += "<div class='card mb-2 border'>";
            html += "<div class='card-header py-1 px-2 bg-light d-flex justify-content-between align-items-center flex-wrap' style='gap:6px;'>";
            html += "<span><b>Pedido #" + escHtmlClientePOS(ped.idpedido) + "</b> · " + escHtmlClientePOS(ped.fechainsercion || "") + " · " + escHtmlClientePOS(ped.tienda || "")
                + (ped.estadoenviotienda ? " <span class='badge " + (ped.enviadopixel === 1 ? "badge-success" : "badge-warning text-dark") + " ml-1'>" + escHtmlClientePOS(ped.estadoenviotienda) + "</span>" : "") + "</span>";
            html += "<span><span class='badge badge-secondary mr-1'>" + escHtmlClientePOS(ped.formapago || "") + "</span>"
                + "<b class='text-success'>$" + formatearPesos(ped.totalneto || 0) + "</b></span>";
            html += "</div>";
            html += "<div class='card-body py-2 px-3'>";
            if (ped.direccion && String(ped.direccion).trim() !== "") {
                html += "<div class='d-flex justify-content-between align-items-center mb-1 pb-1 border-bottom small flex-wrap' style='gap:6px;'>"
                    + "<span><i class='fas fa-map-marker-alt text-danger mr-1'></i><b>Dirección:</b> " + escHtmlClientePOS(ped.direccion) + "</span>"
                    + "<button type='button' class='btn btn-xs btn-outline-primary py-0 px-2' onclick='usarDireccionDesdePedidoHistorial(" + (parseInt(ped.idpedido, 10) || 0) + ")'><i class='fas fa-check mr-1'></i>Usar esta dirección</button>"
                    + "</div>";
            }
            if (detalles.length > 0) {
                html += "<ul class='mb-0 pl-3 small'>";
                $.each(detalles, function (_, d) {
                    var valTxt = d.valortotal ? (" — <b>$" + formatearPesos(d.valortotal) + "</b>") : "";
                    html += "<li>" + formatearLineaDetalleHistorialPOS(d) + valTxt + "</li>";
                });
                html += "</ul>";
            } else {
                html += "<span class='text-muted small'>Sin detalle de productos disponible.</span>";
            }
            html += "</div></div>";
        });
    }

    $("#cuerpoModalHistorialClientePOS").html(html);
    $("#modalHistorialClientePOS").modal("show");
}
