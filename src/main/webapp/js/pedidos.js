	

// Se definen las variables globales.
// Definición de variables
var loc = window.location;
var pathName = loc.pathname.substring(0, loc.pathname.lastIndexOf('/') + 1);
var server = loc.href.substring(0, loc.href.length - ((loc.pathname + loc.search + loc.hash).length - pathName.length));
var respuesta = '';
var usuario = "";
var plataforma = "";
var tiendas;
var tiposPedido;
var tiendasBloqueadas;
var marcaciones;
var productosIncluidos;
var table;
var dtpedido;
var dtEncabezadoPedido;
var dtDetallePedido;
var dtOferta;
var productos;
var gaseosas;
var excepciones;
var idPedido = 0;
var idPedidoEmpresarial = 0;
var memcode = 0;
var insertado = 0;
var idCliente = 0;
var idClienteHistorico = 0;
var idEstadoPedido = 0;
var longitud = 0;
var latitud = 0;
var marcadorAdiciones = 0;
var marcadorAdicionales = 0;
var marcadorGaseosas = 0;
var marcardorProductoCon = 0;
var marcardorProductoSin = 0;
var cacheModConKey = "";
var cacheModSinKey = "";
var cacheAdicionesKey = "";
var canvas;
var ctx;
var totalpedido = 0;
//Variable que almacenará el total de puntos que vale el pedido
var totalpuntospedido = 0;
var puntosredimidos = 0;
var puntosProcesoRedencion = 0;
//idredencion de cada redencion que devolvio el central. Es lista porque el
//asesor puede redimir dos veces en el mismo pedido: CONTINUAR se rehabilita
//cada vez que se valida un codigo nuevo.
var idsRedencionPedido = [];
//Tendremos una variable total general 
var totalpedidogeneral = 0;
var radioEsp1Ant= 0;
var radioEsp1 = 0;
var radioEsp2Ant= 0;
var radioEsp2 = 0;
var contadorItem = 1;
var controlaCantidadIngredientes = "N";
var controlarEspecialidades = "N";
var idExcepcionSeleccionada = 0;
var cantidadIngredientes = 0;
var excepcionSeleccionada = null;
var gaseosaHomologadaTienda;
var productoGaseosaHomologadaTienda;
var formas;
var idOfertaCliente;
var administrador = "N";
//Manejaremos una variable global para saber el valor de los descuentos
var descuentoPedido = 0;
var motivoDescuento = "";
//Variable donde será almacaneda la distancia del cliente a la tienda en caso de que se pueda calcular
var distanciaTienda = 0;
//Variable que almacenara la notificacion cuando se selecciona un cliente existente
var notif
//Variable donde se almacena la zona del cliente
var zonaCliente = "";
//Variables que almacenaran parámetros para funcionamiento de página
var apiGoogle = "";
var ubicacionMapa = "";
var wompiClavePublica = "";
var wompiAmbiente = "";
var wompiEndPoint = "";
//Variables que se manejarán para el tema de descuentos
var descuentoPesos = 0;
var descuentoPorcentaje = 0;
var idOfertaClienteActual = 0;
var codigoPromocionAplicado = "";
var idExcepcionOferta = 0;
var montoFactura = 0;
var pilotoDomicilioTercerizado = "N";

// Validar usuario
$.ajax({
	url: server + 'ValidarUsuarioAplicacion',
	dataType: 'json',
	type: 'post',
	async: false,
	success: function(data) {
		respuesta = data[0].respuesta;
		usuario = data[0].nombreusuario;
		plataforma = data[0].plataforma;
	}
});


function actualizarNombreUsuario(u) {
	if (!u) {
		u = $('#cargarMenu #usuariologin').text().trim() || $('#usuariologin').text().trim() || usuario;
	}
	if (!u) return;
	usuario = u;
	$('#usuarioenpantalla, #usuariologintopbar, #usuariologin, .user-chip b, label#usuariologin').html(u);
	$('#cargarMenu').find('#usuariologin').html(u);
	var topbarUser = document.getElementById('usuarioenpantalla') || document.getElementById('usuariologintopbar');
	if (topbarUser) topbarUser.textContent = u;
	var userChips = document.querySelectorAll('.user-chip b');
	for (var i = 0; i < userChips.length; i++) {
		userChips[i].textContent = u;
	}
}

switch (respuesta) {
	case 'OK':

		$('#cargarMenu').load("Menu.html", function () {
			mostrarUsuarioEnPantalla(usuario);

		});
		break;

	case 'OKA':
		$('#cargarMenu').load("MenuAdm.html", function () {

			mostrarUsuarioEnPantalla(usuario);

		});
		break;

	case 'OKP':
		$('#cargarMenu').load("MenuPQRS.html", function() {
			actualizarNombreUsuario(usuario);
		});
		location.href = server +"ConsultaPQRS.html";
		break;

	default:
		location.href = server + "Index.html";
		break;
}
actualizarNombreUsuario(usuario);

function limpiarValorFormulario(valor) {
	if (
		valor === null ||
		valor === undefined ||
		valor === "null" ||
		valor === "undefined"
	) {
		return "";
	}

	return String(valor).replace(/\s+/g, " ").trim();
}


// A continuación  la ejecucion luego de cargada la pagina
$(document).ready(function() {
	actualizarNombreUsuario(usuario);
	setTimeout(function() { actualizarNombreUsuario(usuario); }, 300);
	setTimeout(function() { actualizarNombreUsuario(usuario); }, 1000);
	setTimeout(function() { actualizarNombreUsuario(usuario); }, 2500);

	// Cierre garantizado para botones de cerrar y cancelar en todos los modales
	$(document).on('click', '[data-dismiss="modal"]', function(e) {
		var $modal = $(this).closest('.modal');
		if ($modal.length) {
			$modal.modal('hide');
		}
	});

	// Sincronización y marcado instantáneo en modal de agregar domicilio
	$(document).on('click', '.radio-card-domicilio', function(e) {
		seleccionarOpcionDomicilio(this, e);
	});

	$(document).on('change', 'input[name="costodomicilio"]', function() {
		$('.radio-card-domicilio').removeClass('active');
		if (this.checked) {
			$(this).closest('.radio-card-domicilio').addClass('active');
		}
	});

	$('#modalCostoDomicilio').on('show.bs.modal shown.bs.modal', function() {
		$('#modalCostoDomicilio .radio-card-domicilio').each(function() {
			var isChecked = $(this).find('input[type="radio"]').is(':checked');
			$(this).toggleClass('active', isChecked);
		});
	});

			

//validamos el contenido del campo fecha del pedido y el evento que lo controlará
$("#fechapedido").change(function(){
    var fechaped = $("#fechapedido").val();
    if(existeFecha(fechaped))
	{
	}
	else
	{
		alert ('La fecha del Pedido no es correcta');
		$("#fechapedido").datepicker('setDate', new Date());
		return;
	}

	if(validarFechaMenorActual(fechaped))
	{
	}
	else
	{
		alert ('La fecha del pedido es menor a la fecha actual, favor corregir');
		$("#fechapedido").datepicker('setDate', new Date());
		return;
	}
});


	//Se invoca servicio para traerse la información de los productos disponibles en el sistema
	// En resumen se invocan todos servicios que se encargan de llenar la data del formulario.
	//getTodosProductos();
	
    //Vamos a validar si es un admnistrador o no quien se está logueando
    if(respuesta == 'OKA')
    {
        administrador = 'S';
    }else if(respuesta == 'OK')
    {
        administrador = 'N';
    }

    //Obtenemos parametros generales
    obtenerParametrosGenerales();
	getListaTiendas();
    getTiposPedido();
    obtenerHorarios();
	//Obtenemos las homologaciones para los liquidos
	getHomologacionGaseosaTienda();
	getListaMunicipios();
	getExcepcionesPrecios();
	//getFormasPago();
	getMarcaciones();
	obtenerProductosIncluidos();
	getListaNomenclaturas();
	setInterval('validarVigenciaLogueo()',600000);
	obtenerTiendasBloqueadas();
	//setInterval('obtenerTiendasBloqueadas',300000);
	$('#descDireccion').attr('disabled', true);
	//Deshabilitamos el botón de transferir cliente
	$('#transferircliente').attr('disabled', true);
	// Llevamos a cero los campos cálculos de los totales
	$("#totalpedido").val('0');
    $("#totalpuntospedido").val('0');
	$("#valorpago").val('0');
	$("#valordevolver").val('0');
	$('input:radio[name=adicion]')[1].checked = true;
	$('#ultimospedidos').attr('disabled', true);
	// Se define evento para campo valor a devolver.
	$("#valorpago").change(function(){
			$("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
            
	});

	// Sincronización en tiempo real entre Teléfono Celular y el campo tradicional
	$('#telcelular').on('input change', function() {
		$('#telefono').val($(this).val());
	});

	// Se realiza la creación del DATATABLE DE CLIENTES
    table = $('#grid-clientes').DataTable( {
    		"aoColumns": [
            { "mData": "idCliente" },
            { "mData": "tienda" },
            { "mData": "nombre" },
            { "mData": "apellido" },
            { "mData": "nombrecompania" },
            { "mData": "direccion" },
            { "mData": "zona" },
            { "mData": "observacion" },
            { "mData": "telefono" },
            { "mData": "telefonocelular" , "visible": false },
            { "mData": "email" , "visible": false },
            { "mData": "politicadatos" , "visible": false },
            { "mData": "latitud" , "visible": false },
            { "mData": "longitud" , "visible": false },
            { "mData": "distanciatienda"  , "visible": false },
            { "mData": "memcode"  , "visible": false },
            { "mData": "fechanacimiento"  , "visible": false },
            { "mData": "clientesiniden"  , "visible": false },
            { "mData": "emailfact"  , "visible": false },
            { "mData": "idtipopersona"  , "visible": false },
            { "mData": "identificacion"  , "visible": false }
        ]
    	} );

    // Se realiza la creación del DATATABLE DE OFERTAS
    dtOferta = $('#grid-oferta').DataTable( {
            "aoColumns": [
            { "mData": "idofertacliente" },
            { "mData": "codigopromocion" },
            { "mData": "nombreoferta" },
            { "mData": "nombrecliente" },
        ]
        } );


    // Se realiza la creación del datatable detalle de pedido

    dtpedido = $('#grid-pedido').DataTable( {
    		"aoColumns": [
    		{ "mData": "iddetallepedido" },
    		{ "mData": "numitem" , "visible": false },
            { "mData": "pizza" },
            { "mData": "otroprod" },
            { "mData": "cantidad" },
            { "mData": "especialidad1" },
            { "mData": "especialidad2" },
            { "mData": "liquido" },
            { "mData": "adicion" },
            { "mData": "observacion" },
            { "mData": "valorunitario" },
            { "mData": "valortotal" },
            {
                "mData": "accion",
                className: "center",
                "bSortable": false,
                "orderable": false,
                defaultContent: '<input type="button" class="btn btn-default btn-xs" onclick="eliminarDetallePedido()" value="Eliminar"></button>'
            },
            {
                "mData": "accion2",
                className: "center",
                "bSortable": false,
                "orderable": false,
                defaultContent: '<input type="button" class="btn btn-default btn-xs" onclick="duplicarDetallePedido()" value="Duplicar"></button>'
            }
        ],
        	"order": [[ 0, "desc" ]],
        	"fnRowCallback": function( nRow, aData, iDisplayIndex ) {
        		switch(aData.numitem){
		            case 1:
		                $(nRow).css('background-color', '#FF974D')
		                break;
		            case 2:
		                $(nRow).css('background-color', '#C7F94C')
		                break;
		            case 3:
		                $(nRow).css('background-color', '#FF974D')
		                break;
		            case 4:
		                $(nRow).css('background-color', '#C7F94C')
		                break;
		            case 5:
		                $(nRow).css('background-color', '#FF974D')
		                break;
		            case 6:
		                $(nRow).css('background-color', '#C7F94C')
		                break;
		            case 7:
		                $(nRow).css('background-color', '#FF974D')
		                break;
		            case 8:
		                $(nRow).css('background-color', '#C7F94C')
		                break;
		            case 9:
		                $(nRow).css('background-color', '#FF974D')
		                break;
		            case 10:
		                $(nRow).css('background-color', '#C7F94C')
		                break;
		        }
    		}

    	} );

    //Inicializamos los DataTables para historia de pedidos cliente
    dtDetallePedido = $('#grid-detallepedido').DataTable( {
    		"aoColumns": [
    		{ "mData": "iddetallepedido" },
            { "mData": "nombreproducto" },
            { "mData": "cantidad" },
            { "mData": "especialidad1" },
            { "mData": "especialidad2" },
            { "mData": "valorunitario" , "visible": false},
            { "mData": "valortotal" },
            { "mData": "adicion" },
            { "mData": "observacion" },
            { "mData": "liquido" },
            { "mData": "excepcion" }
            
            
        ]
    	} );

    dtEncabezadoPedido = $('#grid-encabezadopedido').DataTable( {
    		"aoColumns": [
    		{ "mData": "idpedido" },
            { "mData": "tienda" },
            { "mData": "fechainsercion" },
            { "mData": "cliente" },
            { "mData": "direccion" },
            { "mData": "telefono" },
            { "mData": "totalneto" , "visible": false},
            { "mData": "estadopedido" , "visible": false },
            { "mData": "usuariopedido" , "visible": false },
            { "mData": "enviadopixel"  , "visible": false },
            { "mData": "estadoenviotienda" , "visible": false },
            { "mData": "numposheader" , "visible": false  },
            { "mData": "formapago" , "visible": false  },
            { "mData": "tiempopedido" , "visible": false },
            { "mData": "idtienda", "visible": false },
            { "mData": "urltienda", "visible": false },
            { "mData": "stringpixel", "visible": false }
        ]
    	} );

     

    // Lo anterior permite el cambio de color en cada item de pedido


    // A continuación definimos el evento para cuando se de clic en el datatable de pedidos, se deberán desplegar los valores en los campos
    // de cliente y adicionalmente la variale glogal de idcliente se capturara, adicionalmente se consumirá la API de google para buscar la
    //dirección. 

    $('#grid-clientes tbody').on('click', 'tr', function () {
        // Resaltar visualmente la fila seleccionada para saber cuál cliente se escogió
        $('#grid-clientes tbody tr').removeClass('cliente-fila-activa');
        $(this).addClass('cliente-fila-activa');
        window._ultimaConsultaTiendaDiscrepante = null;
        var tblGridClientes = $('#grid-clientes').DataTable();
        datos = tblGridClientes.row( this ).data();
        var tiendaCliente = (datos.tienda || '').trim();
        $("#selectTiendas").val(tiendaCliente);
        var idtien = $("#selectTiendas option:selected").attr('id');
        for(var i = 0; i < tiendasBloqueadas.length;i++){
    		var idtienBloq = tiendasBloqueadas[i].idtienda;
    		if(idtien == idtienBloq)
    		{
    			$.alert('La tienda elegida esta deshabilitada en este momento ' + tiendasBloqueadas[i].comentario );
    			$("#selectTiendas").val('');
    			return;
    		}

    	}
        // Mantenemos el select de tienda habilitado para permitir cambiarla si el cliente actualiza su dirección
        $('#selectTiendas').attr('disabled', false);
        $('#nombres').val(datos.nombre);
        $('#apellidos').val(datos.apellido);
        $('#nombreCompania').val(datos.nombrecompania);
        $('#direccion').val(datos.direccion);
        $('#zona').val(datos.zona);
        $('#observacionDir').val(datos.observacion);
        // Para evitar que modifiquen la tienda
		$("#selectNomenclaturas").val(limpiarValorFormulario(datos.nomenclatura));
		$("#selectMunicipio").val(limpiarValorFormulario(datos.municipio));
		$('#numNomen').val(limpiarValorFormulario(datos.numnomenclatura1));
		$('#numNomen2').val(limpiarValorFormulario(datos.numnomenclatura2));
		$('#num3').val(limpiarValorFormulario(datos.num3));
        var celCliente = datos.telefonocelular || datos.telefono || '';
        $('#telcelular').val(celCliente);
        $('#telefono').val(celCliente);
        $('#email').val(datos.email);
        //Toda la revision de fidelizacion, en una sola funcion y asincrona: antes
        //eran dos consultas al central anidadas y las dos con async:false, o sea
        //dos esperas seguidas con el navegador congelado cada vez que se escoge un
        //cliente. Nada de lo que sigue depende de su resultado.
        revisarFidelizacionCliente(datos.email);
        //Agregamos los campos de facturación electronica
        if(datos.clientesiniden == 'N')
        {
            $('#clientesinidentificar').prop('checked', false);
            $('#emailfact').val(datos.emailfact);
            $('#selectTipoPersona').val(datos.idtipopersona);
            $('#identificacion').val(datos.identificacion);
            $('#emailfact').attr('disabled', false);
            $('#selectTipoPersona').attr('disabled', false);
            $('#identificacion').attr('disabled', false);
        }else
        {
            $('#clientesinidentificar').prop('checked', true);
            $('#emailfact').attr('disabled', true);
            $('#selectTipoPersona').attr('disabled', true);
            $('#identificacion').attr('disabled', true);
        }
        validate();
        //Validamos fecha de nacimiento
        if(datos.fechanacimiento == "")
        {
            $("#fechanaci").val("");
        }else{
            var dateNaci = new Date(datos.fechanacimiento + " 12:00:00 GMT-0500");
            console.log(dateNaci);
            $("#fechanaci").datepicker('setDate', dateNaci);
        }
        if(datos.politicadatos == 'S')
        {
            $('#politicadatos').prop('checked', true);
        }else
        {
            $('#politicadatos').prop('checked', false);
        }
        // Asignamos la zona del cliente
        zonaCliente = datos.zonatienda;
        var selMunicipio = $("#selectMunicipio").val();
        if (selMunicipio == '' || selMunicipio == null || selMunicipio == 'null')
        {
        	selMunicipio = '';
        }
		
        $('#descDireccion').val(formarDireccionEstructurada(true));

        // Auto-seleccionar modo de dirección (Libre vs Nomenclatura) según los datos del cliente
        var tieneNomenclaturaCompleta = Boolean(
            limpiarValorFormulario(datos.nomenclatura) &&
            limpiarValorFormulario(datos.numnomenclatura1) &&
            limpiarValorFormulario(datos.numnomenclatura2) &&
            limpiarValorFormulario(datos.num3)
        );

        if (tieneNomenclaturaCompleta) {
            $('#validaDir').prop('checked', true);
            if (typeof descripcionDireccion === 'function') {
                descripcionDireccion();
            }
        } else {
            $('#validaDir').prop('checked', false);
            if (!$("#direccion").val() && datos.direccion) {
                $("#direccion").val(datos.direccion);
            }
        }

        // Asegurar que tanto #direccion como #descDireccion tengan la información para que nunca se vean vacíos
        if (!$("#direccion").val() && $("#descDireccion").val()) {
            $("#direccion").val($("#descDireccion").val());
        }
        if (!$("#descDireccion").val() && $("#direccion").val()) {
            $("#descDireccion").val($("#direccion").val());
        }

        if (typeof actualizarModoDireccionUI === 'function') {
            actualizarModoDireccionUI();
        }

        getProductosTienda(idtien);
        //Traemos las gaseosas homologadas y disponibles para la tienda
        obtenerHomologacionProductoGaseosa(idtien);
        memcode = datos.memcode;
        idCliente = datos.idCliente;
        idClienteHistorico = datos.idCliente;
        //Validaremos si el cliente seleccionado tiene ofertas vigentes
        $.getJSON(server + 'CRUDOfertaCliente?idoperacion=6&idcliente=' + idCliente, function(data1){
        	if(data1.length > 0)
        	{
        		var mensajeOferta = "<br>";
        		var obs = "";
        		for(var i = 0; i < data1.length;i++){
        			obs = (data1[i].observacion && data1[i].observacion !== 'null') ? $.trim(data1[i].observacion) : "";
        			var cod = (data1[i].codigopromocion && data1[i].codigopromocion !== 'null') ? $.trim(data1[i].codigopromocion) : "";
        			var cad = (data1[i].fechacaducidad && data1[i].fechacaducidad !== 'null') ? $.trim(data1[i].fechacaducidad) : "";
        			var linea = "<b>" + data1[i].nombreoferta + "</b>";
        			if(cod !== "") { linea += " [C&oacute;d: " + cod + "]"; }
        			if(obs !== "") { linea += " (" + obs + ")"; }
        			if(cad !== "") { linea += " <small class='text-muted'>- Vence: " + cad + "</small>"; }
        			mensajeOferta += linea + "<br>";
        		}
        			$.confirm(
        			{
							'title'		: 'El cliente tiene ofertas pendientes',
							'content'	: 'El cliente tiene varias ofertas pendientes: ' + mensajeOferta + '.',
							'buttons'	: {
								'Enterado'	: {
									'class'	: 'blue',
									'action': function()
									{
									}
								}
							}
					});
        	}
        });
        var municipio = datos.municipio;
        //Traemos los valores de la latitud y longitud 
        var latCliente = datos.latitud;
        var lonCliente = datos.longitud;
        if(datos.nomenclatura == '' || datos.nomenclatura == null || datos.numnomenclatura1 == '' || datos.numnomenclatura1 == null || datos.numnomenclatura2 == '' || datos.numnomenclatura2 == null )
        {
        	if ((latCliente == 0) && (lonCliente == 0))
        	{
        		if(($('#direccion').val() != null) && ($('#direccion').val() != '') && ($("#selectMunicipio").val() != null) && ($("#selectMunicipio").val() != ''))
	        	{
	        		//buscarMapaDigitado();
	        	}

        	}
        	else
        	{
        		//Llamar método  que geolocalizar dado latitud y longitud
        		//geocodeSinServicio(latCliente, lonCliente);
        	}

        }
        else
        {
        	if ((latCliente == 0) && (lonCliente == 0))
        	{
        		//buscarMapaDigitado1();
        	}
        	else
        	{
        		//Llamar método  que geolocalizar dado latitud y longitud
        		//geocodeSinServicio(latCliente, lonCliente);
        	}
        }

        //Vamos a revisar la distancia entre dos puntos si la tiene el cliente
        distanciaTienda = datos.distanciatienda;


        /*
        var coordenadaCliente = new google.maps.LatLng(datos.latitud, datos.longitud);
        //Validamos si la distancia a la tienda almacenada es cero, en cuyo caso se recalcula
        if(distanciaTienda == 0)
        {
            //Definimos las coordenadas de cada tienda
            var coorManrique = new google.maps.LatLng(6.27016,-75.554695);
            var coorBello = new google.maps.LatLng(6.313582,-75.559738);
            var coorAmerica = new google.maps.LatLng(6.248635,-75.604294);
            var coorColores = new google.maps.LatLng(6.264574,-75.59654);
            var coorItagui = new google.maps.LatLng(6.165916,-75.621144);
            var coorPoblado = new google.maps.LatLng(6.206544,-75.560035);
            var coorLaMota = new google.maps.LatLng(6.210901,-75.595363);
            var coorEnvigado = new google.maps.LatLng(6.1670374,-75.5852606);
            if(datos.tienda == "Manrique")
            {
                distanciaTienda = getDistance(coordenadaCliente, coorManrique);
            }else if(datos.tienda == "America")
            {coordenadaCliente
                distanciaTienda = getDistance(coordenadaCliente, coorAmerica);
            }else if(datos.tienda == "Itagui")
            {
                distanciaTienda = getDistance(coordenadaCliente, coorItagui);
            }else if(datos.tienda == "Bello")
            {
                distanciaTienda = getDistance(coordenadaCliente, coorBello);
            }else if(datos.tienda == "Colores")
            {
                distanciaTienda = getDistance(coordenadaCliente, coorColores);
            }else if(datos.tienda == "La Mota")
            {
                distanciaTienda = getDistance(coordenadaCliente, coorLaMota);
            }else if(datos.tienda == "Poblado")
            {
                distanciaTienda = getDistance(coordenadaCliente, coorPoblado);
            }else if(datos.tienda == "Envigado")
            {
                distanciaTienda = getDistance(coordenadaCliente, coorEnvigado);
            }
        }
        */
        if (idCliente && idCliente > 0) {
            findAddress(idCliente, false);
        } else {
            findAddress(null, false);
        }
        //ubicarClienteExistente(datos.latitud, datos.longitud);


        //En este punto luego de buscar la direccion del cliente, buscaremos si este tiene pedidos
        $('#ultimospedidos').attr('disabled', false);
        $('#transferircliente').attr('disabled', false);

        //Intervendremos el momento en que se selecciona el cliente y crearemos un servicio que retornará un JSON con la información
        switch (Notification.permission) {
            case "granted":
                //Colocamos la alerta que deseamos
                    $.getJSON(server + 'ObtenerNotificacionesCliente?idcliente=' + idCliente , function(data2){
                        var quejas;
                        var ultimoPedido;
                        var formaPago;
                        var tiempoPedido;
                        if(data2.pqrs == "NO")
                        {
                            quejas = "No ha radicado PQRS."
                        }else{
                            quejas = data2.pqrs;
                        }
                        if(data2.ultimopedido == undefined)
                        {
                            ultimoPedido = "";
                        }
                        else
                        {
                            ultimoPedido = "Último pedido: " + data2.ultimopedido + "\n ";
                        }
                        //
                        if(data2.formapago == undefined)
                        {
                            formaPago = "";
                        }
                        else
                        {
                            formaPago = "Forma pago: " + data2.formapago + "\n ";
                        }
                        //
                        if(data2.tiempopedido == undefined)
                        {
                            tiempoPedido = "";
                        }
                        else
                        {
                            tiempoPedido = "Tiempo Pedido: " + data2.tiempopedido;
                        }
                        var options = {
                                body: quejas + "\n " + ultimoPedido + formaPago  + tiempoPedido ,
                                icon: "images/LogoPizzaAmericana.jpg",
                                tag: "cliente"
                        };
                             
                        notif = new Notification("Información Cliente", options);
                        setTimeout(notif.close.bind(notif), 20000);
                        notif.onclick = function(event) 
                        {
                            event.preventDefault(); // prevent the browser from focusing the Notification's tab
                            window.open('http://www.mozilla.org', '_blank');
                        }
                    });
                    break;
            case "denied":
                    //alert("¡No tenemos permiso para enviar notificaciones, por favor habilitar para poder tenerlas!");
                    Notification.requestPermission( function(status) {
                        if (status == "granted")
                        {

                        }
                    }); 
                    break;
            default:
                    Notification.requestPermission( function(status) {
                        if (status == "granted")
                        {

                        }
                    });
                    break;
        }

     } );


    $("#selectTiendas").change(function(){
    	//Este podría ser el punto transversal donde intervenidos para validar si la tienda está bbloqueada
    	var idtien = $("#selectTiendas option:selected").attr('id');
    	for(var i = 0; i < tiendasBloqueadas.length;i++){
    		var idtienBloq = tiendasBloqueadas[i].idtienda;
    		if(idtien == idtienBloq)
    		{
    			$.alert('La tienda elegida esta deshabilitada en este momento ' + tiendasBloqueadas[i].comentario );
    			$("#selectTiendas").val('');
    			return;
    		}

    	}
        getProductosTienda(idtien);
        //Traemos las gaseosas homologadas y disponibles para la tienda
        obtenerHomologacionProductoGaseosa(idtien);

        // Si ya hay un pedido en curso en base de datos, sincronizamos inmediatamente la tienda del pedido en BD
        if (typeof idPedido !== 'undefined' && idPedido && idPedido > 0 && idtien && idtien !== "0") {
            var idCliActual = (typeof idCliente !== 'undefined' && idCliente > 0) ? idCliente : ($('#IdCliente').val() || 0);
            $.ajax({
                url: server + 'RealizarCambiosPedido?idtienda=' + idtien + '&idpedido=' + idPedido + '&idcliente=' + idCliActual,
                dataType: 'json',
                async: false,
                success: function(resp) {
                    console.log("Tienda de pedido " + idPedido + " sincronizada a:", idtien);
                }
            });
        }
    });

     $('#clientesinidentificar').change(function() {
        if(this.checked) 
        {
            $('#emailfact').attr('disabled', true);
            $('#selectTipoPersona').attr('disabled', true);
            $('#identificacion').attr('disabled', true);
            $("#emailfact").val('');
            $("#tipoPersona").val('');
            $("#identificacion").val('');
        }else
        {
            $('#emailfact').attr('disabled', false);
            $('#selectTipoPersona').attr('disabled', false);
            $('#identificacion').attr('disabled', false);
        }
    });

     $('#copiarEmail').change(function() {
        if(this.checked) 
        {
           if($("#email").val()!='')
           {
                $("#emailfact").val($("#email").val());
           }
        }else
        {
            if($("#email").val() == $("#emailfact").val())
           {
                $("#emailfact").val('');
           }
        }
    });

    //Adicionamos el evento ante cambios
     $("#selectTipoPedido").change(function()
    {
        recuperarFormasDePago();
    });


    //Incluimos acción para el cambio la forma de pago
    $("#selectformapago").change(function(){
        cambioFormaPago();
    });

 	
    //Implementamos acción cuando se selecciona que la forma de pago es tarjeta para que se deje automaticamente pago completo
 	
    // Se definen los eventos para para cuando demos clic sobre los botones de forma pizza de pizza entera o pizza mitad
 	$("input[name=formapizza]:radio").click(function() { 
			marcardorProductoCon = 0;
			marcardorProductoSin = 0;
			marcadorAdiciones = 0;
			cacheModConKey = "";
			cacheModSinKey = "";
			cacheAdicionesKey = "";
			$('.radio-card-division').removeClass('active');
			$(this).closest('.radio-card-division').addClass('active');

 			//Validamos si hay una excepcíón de precio seleccionada y si esta controla cantidad de ingredientes en cuyo caso no debe de pintar especialidades
 			if(controlaCantidadIngredientes == 'N')
 			{
                if($(this).val() == 'mitad') {
                		
                		if($("input[name=tamanoPizza]:radio").is(':checked')) {
                				getEspecilidadesMitad();
                        	}
                        	else
                        	{
                        		alert("Debe seleccionar el tamaño de la pizza");
                        		$("input[name=formapizza]:radio").prop('checked', false);
								$('.radio-card-division').removeClass('active');
                        		
                        	}	
                } else if($(this).val() == 'entera') {
                		if($("input[name=tamanoPizza]:radio").is(':checked')) {
                				getEspecilidadesEntera();
                        	}
                        	else
                        	{
                        		alert("Debe seleccionar el tamaño de la pizza");
                        		$("input[name=formapizza]:radio").prop('checked', false);
								$('.radio-card-division').removeClass('active');
                        	}	

                } 
             }   
        });
 	

 	//Cuando se inicia la página
 	$('input:radio[name=requiereDevuelta]:nth(1)').attr('checked',true);
	$('#valorpago').attr('disabled', false);
 	//Definimos evento de click para el radio button de la forma de pago si completo o con devuelta
 	$("input[name=requiereDevuelta]:radio").click(function() { 

 		if($(this).val() == 'completo') {
 			$("#valorpago").val($("#totalpedido").val());
			$('#valorpago').attr('disabled', true);
			
 		}else  if($(this).val() == 'devuelta') {
 			$('#valorpago').attr('disabled', false);
 			$("#valorpago").val('0');
 		}
 		$("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
 	});

     	//Pintar las adiciones
		$("input[name=adicion]:radio").click(function() { 
	                if($(this).val() == 'siadicion') {
	                		
	                		if($("input[name=adicion]:radio").is(':checked')) {
	                			//Tenemos que validar si la adición aplica para el producto
	                			if($("input[name=tamanoPizza]:radio").is(':checked')) {
	                				if($('input:radio[name=tamanoPizza]:checked').val() != 'otros')
	                				{
	                					getAdicionProductos();	
	                				}
	                				else
	                				{
	                					alert("Solo las pizzas tendrán adiciones");
	                					$('input:radio[name=adicion]')[1].checked = true;
	                				}
	                				
	                			}
	                			else
	                			{
	                				alert("Para seleccionar la adición debes primero seleccionar el tamaño de pizza");
	                				$('input:radio[name=adicion]')[1].checked = true;
	                			}
	                			
	                				
	                        }
	                        else
	                        {
	                        	str='';
	                        	$('#pintarAdiciones').html(str);
	                        		
	                        }	
	                }else{
	                	str='';
	                    $('#pintarAdiciones').html(str);
	                }
	               
	        });

	} );

function validarVigenciaLogueo()
{
	var d = new Date();
	
	var respuesta ='';
	$.ajax({ 
	   	url: server + 'ValidarUsuarioAplicacion', 
	   	dataType: 'json',
	   	type: 'post', 
	   	async: false, 
	   	success: function(data){
			    respuesta =  data[0].respuesta;		
		} 
	});
	switch(respuesta)
	{
		case 'OK':
				break;
		case 'OKA':
				break;	
		default:
				location.href = server +"Index.html";
		    	break;
	}
		    		
}


function limpiarTextoDireccion(valor) {
	if (
		valor === null ||
		valor === undefined ||
		valor === "null" ||
		valor === "undefined"
	) {
		return "";
	}

	return String(valor).replace(/\s+/g, " ").trim();
}

function formarDireccionEstructurada(incluirMunicipio) {
	var nomenclatura = limpiarTextoDireccion($("#selectNomenclaturas").val());
	var num1 = limpiarTextoDireccion($("#numNomen").val());
	var num2 = limpiarTextoDireccion($("#numNomen2").val());
	var num3Valor = limpiarTextoDireccion($("#num3").val());
	var municipio = limpiarTextoDireccion($("#selectMunicipio").val());

	if (!nomenclatura || !num1 || !num2 || !num3Valor) {
		return "";
	}

	var direccion = nomenclatura + " " + num1 + " # " + num2 + " - " + num3Valor;

	if (incluirMunicipio && municipio) {
		direccion += " " + municipio;
	}

	return limpiarTextoDireccion(direccion);
}

function direccionEstructuradaCompleta() {
	return Boolean(
		limpiarTextoDireccion($("#selectNomenclaturas").val()) &&
		limpiarTextoDireccion($("#numNomen").val()) &&
		limpiarTextoDireccion($("#numNomen2").val()) &&
		limpiarTextoDireccion($("#num3").val()) &&
		limpiarTextoDireccion($("#selectMunicipio").val())
	);
}

function marcarDireccionEstructuradaIncompleta() {
	if ($('#validaDir').is(':checked') && !direccionEstructuradaCompleta()) {
		$('#descDireccion')
			.val('')
			.attr('placeholder', 'Dirección estructurada incompleta')
			.addClass('is-invalid');

		return;
	}

	$('#descDireccion')
		.attr('placeholder', 'Descripción Dirección')
		.removeClass('is-invalid');
}

function descripcionDireccion() {
	$('#descDireccion').val(formarDireccionEstructurada(true));
	marcarDireccionEstructuradaIncompleta();
}
// Método que se encarga luego de introducido un teléfono en el campo de teléfono del cliente llamar al servicio
function validarTelefono(){

	var existCliente = false;
	//Incluimos validación del logueo dado que es un punto crítico para retomar los pedidos
	validarVigenciaLogueo();
	// Validamos el teléfono celular ingresado y sincronizamos el campo tradicional
	var telVal = ($("#telcelular").val() || $("#telefono").val() || "").trim();
	$("#telcelular").val(telVal);
	$("#telefono").val(telVal);

	var lngTel = telVal.length;
	if (lngTel < 10)
	{
		alert("Tenga precaución el teléfono celular tiene una longitud menor a 10");
	}

	if (!/^([0-9])*$/.test(telVal))
	{
		alert("El valor " + telVal + " no es un número");
	}
	// Validamos que sean solo números
	if ( $.fn.dataTable.isDataTable( '#grid-clientes' ) ) {
    	table = $('#grid-clientes').DataTable();
    }
	
	$.getJSON(server + 'GetCliente?telefono=' + telVal, function(data1){
			table.clear().draw();
			for(var i = 0; i < data1.length;i++){
				existCliente = true;
				var cadaCliente  = data1[i];
				table.row.add(data1[i]).draw();
			}
		});
    //Realizar validacion posibles pedidos
    $.getJSON(server + 'ObtenerMercadeoCliente?telefono=' + telVal, function(data2){
            if(existCliente)
            {
                var espTexto = (data2.especialidades || '').trim();
                var mensajeComercial = '<div class="info-comercial-modal">';
                mensajeComercial += '<div class="info-comercial-row"><span class="ic-lbl"><i class="fas fa-calendar-check text-primary"></i> Último Pedido:</span> <span class="ic-val">' + (data2.fechaultimopedido || 'Ninguno') + '</span></div>';
                mensajeComercial += '<div class="info-comercial-grid">';
                mensajeComercial += '  <div class="ic-chip"><span class="ic-chip-lbl">30 DÍAS</span><span class="ic-chip-val">' + (data2.cantidadpedidos30 || 0) + '</span></div>';
                mensajeComercial += '  <div class="ic-chip"><span class="ic-chip-lbl">90 DÍAS</span><span class="ic-chip-val">' + (data2.cantidadpedidos90 || 0) + '</span></div>';
                mensajeComercial += '  <div class="ic-chip"><span class="ic-chip-lbl">180 DÍAS</span><span class="ic-chip-val">' + (data2.cantidadpedidos180 || 0) + '</span></div>';
                mensajeComercial += '  <div class="ic-chip ' + (Number(data2.cantidadpqrs) > 0 ? 'ic-chip-pqrs' : '') + '"><span class="ic-chip-lbl">PQRS</span><span class="ic-chip-val">' + (data2.cantidadpqrs || 0) + '</span></div>';
                mensajeComercial += '</div>';
                if(espTexto) {
                    mensajeComercial += '<div class="info-comercial-row" style="margin-top: 10px; margin-bottom: 4px;"><span class="ic-lbl"><i class="fas fa-pizza-slice text-warning"></i> Especialidades que pide:</span></div>';
                    mensajeComercial += '<div class="info-comercial-esp">' + espTexto.replace(/\n/g, '<br>') + '</div>';
                }
                mensajeComercial += '</div>';

                $.confirm({
                    'title'     : '<i class="fas fa-user-tag text-primary"></i> Datos comerciales del CLIENTE',
                    'content'   : mensajeComercial,
                    'buttons'   : {
                        'Enterado'  : {
                            'class' : 'blue',
                            'action': function()
                            {
                            }
                        }
                    }
                });
            }
        });

    //Realizamos la validación del teléfono para ver si hay pedidos registrados con este número y alertar
    validarTelefonoPedidos(telVal);
    obtenerClienteAlerta(telVal);
		
}


// Función que se encarga de implementar la lógica para la eliminación de un detalle  pedido.
function eliminarDetallePedido(iddetallepedido)
{
	
	$.confirm({
			'title'		: 'Confirmacion Eliminación del Detalle Pedido',
			'content'	: 'Desea confirmar la eliminación del Detalle Pedido ' + iddetallepedido+ '.',
			'buttons'	: {
				'Si'	: {
					'class'	: 'blue',
					'action': function(){
					
						var resultado
						$.ajax({ 
	    				url: server + 'EliminarDetallePedido?iddetallepedido=' + iddetallepedido, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
	    						//console.log(data);
	    						var cadaDetalle;
	    						if (data.length > 0)
								{

									if ( $.fn.dataTable.isDataTable( '#grid-pedido' ) ) {
							    		table = $('#grid-pedido').DataTable();
							    		
							    		for(var i = 0; i < data.length;i++)
							    		{
								    		cadaDetalle = data[i];
								    		table.rows().nodes().each(function(a,b) {
								    			// eq(0) nos permite buscar en la primera fila
									            if($(a).children().eq(0).text() == cadaDetalle.iddetallepedido){
									               table.rows(a).remove();
									            }
								         	} );
								          	table.rows().invalidate();
								          	table.draw();
								    		//table.rows().remove().draw();
								    	}
								    	$.getJSON(server + 'ObtenerTotalPedido?idpedido=' + idPedido, function(data){
											var valorTotalDespues = data[0];
											totalpedidogeneral = valorTotalDespues.valortotal;
											validarDescuentoOferta();
										});
										contadorItem = contadorItem - 1;
							    	}
								}
								else
								{
									alert("No fue posible eliminar la informacion del pedido. Por favor comunicarse con el administrador");
								}

								

								//

								
							} 
						});
						


					}
				},
				'No'	: {
					'class'	: 'gray',
					'action': function(){}	// Nothing to do in this case. You can as well omit the action property.
				}
			}
		});
}

function duplicarDetallePedido(iddetallepedido)
{
	var table;
	$.confirm({
			'title'		: 'Confirmacion Duplicar Detalle Pedido',
			'content'	: 'Desea duplicar el Detalle Pedido ' + iddetallepedido+ '.',
			'buttons'	: {
				'Si'	: {
					'class'	: 'blue',
					'action': function(){
					
						var resultado
						$.ajax({ 
	    				url: server + 'DuplicarDetallePedido?iddetallepedido=' + iddetallepedido +"&idpedido=" + idPedido, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
	    						//console.log(data);
	    						var cadaDetalle;
	    						if (data.length > 0)
								{
									table = $('#grid-pedido').DataTable();
									for(var i = 0; i < data.length;i++)
							    	{
							    		cadaDetalle = data[i];
							    		var pizza;
							    		var otroprod;
							    		var especialidad1;
							    		var especialidad2;
							    		var accion2;
							    		var adicion;
							    		if(cadaDetalle.tipo == "PIZZA")
							    		{
							    			pizza = cadaDetalle.pizza;
							    			otroprod = '';
							    		}else
							    		{
							    			pizza = '';
							    			otroprod = cadaDetalle.otroprod;
							    		}
							    		if(cadaDetalle.especialidad1 == null || cadaDetalle.especialidad1 == '')
							    		{
							    			especialidad1 = '';
							    		}else
							    		{
							    			especialidad1 = cadaDetalle.especialidad1;
							    		}
							    		if(cadaDetalle.especialidad2 == null || cadaDetalle.especialidad2 == '')
							    		{
							    			especialidad2 = '';
							    		}else
							    		{
							    			especialidad2 = cadaDetalle.especialidad2;
							    		}
							    		// Para controlar la adición del botón de duplicacion, contralamos que no sea ni adicion, ni modificadores y adicionalmente que no sea un producto incluido con el valor en el campo de observacion.
							    		if((cadaDetalle.tipo != "ADICION") && (cadaDetalle.tipo != "MODIFICADOR CON") && (cadaDetalle.tipo != "MODIFICADOR SIN") && (cadaDetalle.observacion.substring(0,18) != 'Producto Incluido-' ))
							    		{
							    			accion2 = '<button type="button" class="btn btn-warning btn-xs" onclick="duplicarDetallePedido(' + cadaDetalle.iddetallepedido + ')"><i class="fas fa-copy fa-2x"></i></button>';
							    			adicion = cadaDetalle.adicion;
							    		}else
							    		{
							    			accion2 = '';
							    			adicion = '';
							    		}
							    		table.row.add( {
										"iddetallepedido": cadaDetalle.iddetallepedido,
										"numitem": contadorItem,
								        "pizza":       pizza,
								        "otroprod":   otroprod,
								        "cantidad":    cadaDetalle.cantidad,
								        "especialidad1": especialidad1,
								        "especialidad2": especialidad2,
								        "liquido": cadaDetalle.liquido,
								        "observacion": cadaDetalle.observacion,
								        "adicion": adicion,
								        "valorunitario": cadaDetalle.valorunitario,
								        "valortotal": cadaDetalle.valortotal,
								        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + cadaDetalle.iddetallepedido + ')"><i class="fas fa-trash-alt fa-2x"></i></button>',
								        "accion2": accion2
								    	}).draw();
							    	}
									$.getJSON(server + 'ObtenerTotalPedido?idpedido=' + idPedido, function(data){
											var valorTotalDespues = data[0];
											totalpedidogeneral = valorTotalDespues.valortotal;
                                            validarDescuentoOferta();
									});
							    	contadorItem = contadorItem + 1;
								}
								else
								{
									alert("No fue posible duplicar el pedido");
								}
							} 
						});
					}
				},
				'No'	: {
					'class'	: 'gray',
					'action': function(){}	// Nothing to do in this case. You can as well omit the action property.
				}
			}
		});

}

//Método para traer los parámetros generales para el funcionamiento de la página
function obtenerParametrosGenerales()
{
    $.getJSON(server + 'GetParametro?parametro=MONTOFACTURA' , function(data){
        montoFactura = data.valornumerico;
    });

    $.getJSON(server + 'GetParametro?parametro=UBICAMAPA' , function(data){
        ubicacionMapa = data.valortexto;
    });

    $.getJSON(server + 'GetParametro?parametro=CLAVEAPIGOOGLE' , function(data1){
        apiGoogle = data1.valortexto;
    });
	
	$.getJSON(server + 'GetParametro?parametro=PILOTODOMICILIOTERCERIZADO' , function(data6){
	        pilotoDomicilioTercerizado = data6.valortexto;
    });

    $.getJSON(server + 'GetParametro?parametro=WOMPIAMBIENTE' , function(data2){
        wompiAmbiente = data2.valortexto;
        if(wompiAmbiente == 'P')
        {
            $.getJSON(server + 'GetParametro?parametro=WOMPIPRODUCCIONPUB' , function(data3){
                wompiClavePublica = data3.valortexto;
            });

            $.getJSON(server + 'GetParametro?parametro=WOMPIENDPOINTP' , function(data5){
                wompiEndPoint = data5.valortexto;
            });




        }else if(wompiAmbiente == 'C')
        {
            $.getJSON(server + 'GetParametro?parametro=WOMPISANDBOXPUB' , function(data3){
                wompiClavePublica = data3.valortexto;
            });

            $.getJSON(server + 'GetParametro?parametro=WOMPIENDPOINTC' , function(data5){
                wompiEndPoint = data5.valortexto;
            });
        }
    });

}

// Método que invoca el servicio para listar las tiendas donde se pondrán tomar domicilios.
function getListaTiendas(){
	$.getJSON(server + 'GetTiendasFuncionales', function(data){
		tiendas = data;
		var str = '';
		for(var i = 0; i < data.length;i++){
			var cadaTienda  = data[i];
			str +='<option value="'+ cadaTienda.nombre +'" id ="'+ cadaTienda.id +'">' + cadaTienda.nombre +'</option>';
		}
		$('#selectTiendas').html(str);
		var strTrasladar = '<option value="" id="0">Definir en formulario / por mapa</option>' + str;
		$('#selectTiendasTrasladar').html(strTrasladar);
		// Realizamos cambio para que la tienda no esté seleccionada por defecto
		$("#selectTiendas").val('');
		$("#selectTiendasTrasladar").val('');
	});
}

// Método que invoca el servicio para listar las tiendas donde se pondrán tomar domicilios.
function getTiposPedido(){
    $.getJSON(server + 'CRUDTipoPedido?idoperacion=5', function(data){
        tiposPedido = data;
        var str = '';
        for(var i = 0; i < data.length;i++)
        {
            var cadaTipo  = data[i];
            if(i == 0)
            {
                str +='<option value="'+ cadaTipo.nombre +'" id ="'+ cadaTipo.idtipopedido +'" selected="selected">' + cadaTipo.nombre +'</option>';
            }else
            {
                str +='<option value="'+ cadaTipo.nombre +'" id ="'+ cadaTipo.idtipopedido +'">' + cadaTipo.nombre +'</option>';
            }             
        }
        $('#selectTipoPedido').html(str);
        $("#selectTipoPedido").prop("selectedIndex", 0).val();
        recuperarFormasDePago();
    });
}

//Método que se encargará de obtener los horarios para programación de Pizzas
function obtenerHorarios()
{
    $.getJSON(server + 'ObtenerHorarioProgramacionPizza', function(data){
        var str = '';
        str +='<option value="AHORA" id ="AHORA">AHORA</option>'
        for(var i = 0; i < data.length;i++){
            var cadaHorario  = data[i];
            str +='<option value="'+ cadaHorario.hora +'" id ="'+ cadaHorario.hora +'">' + cadaHorario.hora +'</option>';
        }
        $('#selectHoraPedido').html(str);
        $('#selectHoraPedido').val("AHORA");
    });
}


function obtenerTiendasBloqueadas(){
    if(administrador == 'N')
    {
        $.getJSON(server + 'CRUDTiendaBloqueada?idoperacion=5', function(data){
        tiendasBloqueadas = data;
        });
    }else
    {
        tiendasBloqueadas = {};
    }
	
}

function getListaNomenclaturas(){
	$.getJSON(server + 'GetNomenclaturasDireccion', function(data){
		var nomenclaturas = data;
		var str = '';
		for(var i = 0; i < data.length;i++){
			var cadaNomen = data[i];
			str +='<option value="'+ cadaNomen.nomenclatura +'" id ="'+ cadaNomen.idnomenclatura +'">' + cadaNomen.nomenclatura +'</option>';
		}
		$('#selectNomenclaturas').html(str);
		// Realizamos cambio para que la tienda no esté seleccionada por defecto
		$("#selectNomenclaturas").val('');
	});
}


// Método que invoca servicio en el que obtiene para las tiendas que gaseosas están homologadas como tipo de gaseosa incluido
function getHomologacionGaseosaTienda(){
	$.getJSON(server + 'ObtenerHomologaGaseosaIncluida', function(data){
		gaseosaHomologadaTienda = data;
	});
}

function obtenerHomologacionProductoGaseosa(idtie){
	$.getJSON(server + 'ObtenerHomologacionProductoGaseosa?idtienda='+ idtie, function(data){
		productoGaseosaHomologadaTienda = data;
	});
}

// Método que se encarga de obtener todos los productos incluidos mediante la invocación del servicio correspondiente
function obtenerProductosIncluidos(){
	$.getJSON(server + 'ObtenerProductosIncluidos', function(data){
		productosIncluidos = data;
		
	});
}


//Método que invoca servicio para obtener las formas de pago parametrizados en el sistema.
function getFormasPago(tipPag){
    //Modificaremos la lógica para que varie si la persona es o no administradora
    var idOperacion = 5;
     if(administrador == 'S')
    {
        idOperacion = 5;
    }else
    {
        idOperacion = 6;
    }
	$.getJSON(server + 'CRUDFormaPago?idoperacion=' + idOperacion +"&tipopago=" + tipPag, function(data){
		formas = data;
		var str = '';
		for(var i = 0; i < data.length;i++){
			var cadaForma  = data[i];
			str +='<option value="'+ cadaForma.idformapago +'" id ="'+ cadaForma.idformapago +'">' + cadaForma.nombre +'</option>';
		}
		$('#selectformapago').html(str);
		//Fijamos las cosas cuando esto se haga
        cambioFormaPago();
	});
}

//Método que invoca el servicio para obtener lista de municipios parametrizados en el sistema
function getListaMunicipios(){

	$.getJSON(server + 'CRUDMunicipio?idoperacion=5', function(data){
		
		var str = '';
		for(var i = 0; i < data.length;i++){
			var cadaMunicipio  = data[i];
			str +='<option value="'+ cadaMunicipio.nombre +'" id ="'+ cadaMunicipio.idmunicipio +'">' + cadaMunicipio.nombre +'</option>';
		}
		$('#selectMunicipio').html(str);
		$("#selectMunicipio").val('');
	});

}

//Método que invoca el servicio para obtener lista de municipios parametrizados en el sistema
function getMarcaciones(){

    //En este punto vamos a validar si se es o no administrador con el fin de pintar o no este bloqueo
    var adm = "N";
    if(administrador == 'S')
    {
        adm = "S";
    }
        $.getJSON(server + 'ObtenerMarcaciones?adm=' + adm, function(data){
            marcaciones = data;
            var str = '<h2>Marcaciones Pedido</h2>';
            str += '<table class="table table-bordered">';
            str += '<tbody>';
            for(var i = 0; i < data.length;i++){
                var cadaMarcacion  = marcaciones[i];
                str +='<tr> ';
                str +='<td> ';
                str += '<label class="lbl-marcacion"><input type="radio" aria-label="..." value="'+ cadaMarcacion.nombremarcacion + '" id="checkMarca' + cadaMarcacion.idmarcacion + '" name="checkMarca"> <span>' + cadaMarcacion.nombremarcacion + '</span></label>';
                str += '</td>';
                str +='<td> ';
                str += '<label class="lbl-marcacion"><input type="text" class="form-control input-obs-marcacion" id="txtObsMarcacion' + cadaMarcacion.idmarcacion + '" name="txtObsMarcacion' + cadaMarcacion.idmarcacion +'" maxlength="50" placeholder="Observación"></label>';
                str += '</td>';
                //Agregaremos dos columnas con el fin tener el descuento
                str +='<td> ';
                str += '<label class="lbl-marcacion"><span>Descuento</span> <input type="text" class="form-control input-descuento-marcacion" id="txtDescuento' + cadaMarcacion.idmarcacion + '" onchange="validarDescuento(this.value);" name="txtDescuento' + cadaMarcacion.idmarcacion +'" maxlength="7" placeholder="$0"></label>';
                str += '</td>';
                str +='<td> ';
                str += '<label class="lbl-marcacion"><input type="checkbox" aria-label="..." value="'+ cadaMarcacion.idmarcacion + '" id="checkDescuentoAsumido' + cadaMarcacion.idmarcacion + '" name="checkDescuentoAsumido' + cadaMarcacion.idmarcacion  +'"> <span>Descuento Asumido</span></label>';
                str += '</td>';
                if(cadaMarcacion.marketplace == "S")
                {
                    str +='<td> ';
                    str += '<label class="lbl-marcacion"><input type="checkbox" aria-label="..." value="'+ cadaMarcacion.nombremarcacion + '" id="checkMarcaMarketplace' + cadaMarcacion.idmarcacion + '" name="checkMarcaMarketplace' + cadaMarcacion.idmarcacion  +'" checked> <span>Domi Propio</span></label>';
                    str += '</td>';
                }else
                {
                    str +='<td> ';
                    str += '<label class="lbl-marcacion"><input type="checkbox" aria-label="..." value="'+ cadaMarcacion.nombremarcacion + '" id="checkMarcaMarketplace' + cadaMarcacion.idmarcacion + '" name="checkMarcaMarketplace' + cadaMarcacion.idmarcacion  +'"> <span>Domi Propio</span></label>';
                    str += '</td>';
                }
                str += '</tr>';
            }
            $('#frmMarcaciones').html(str);
        });
    
}


function validarDescuento( descuentoIng)
{
    if (!/^([0-9])*$/.test( descuentoIng))
    {
        $.alert("El valor Descuento  " + descuentoIng + " no es un número, se asumirá un valor de cero");
        return;
    }
    //Realizamos validación que el total del descuento no sobrepase el total del pedido
    if (descuentoIng > totalpedidogeneral)
    {
        $.alert("El valor del descuento  " + descuentoIng + " no puede sobrepasar el total del pedido " + totalpedidogeneral);
        return;
    }
    descuentoPedido = descuentoIng;
    //Realizamos recalculo del totalPedido
    //Debemos de recorrer todos los descuentos
    var descTemp = 0;
    totalpedido = totalpedidogeneral;
    for(var i = 0; i < marcaciones.length;i++)
    {
        var cadaMarcacion = marcaciones[i];
        descTemp = $('#txtDescuento'+cadaMarcacion.idmarcacion).val();
        totalpedido = totalpedido - descTemp;
    }

    $('#totalpedido').val(totalpedido);
    if ($("input:radio[name=requiereDevuelta]:checked").val() == "completo")
    {
        $("#valorpago").val(totalpedido);
    }
    $("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
}

function validarDescuentoOferta()
{
    if(descuentoPesos >  0)
    {
        descuentoPedido = descuentoPesos;
    }else if(descuentoPorcentaje > 0)
    {
        descuentoPedido = (totalpedidogeneral*descuentoPorcentaje)/100;
    }
    //console.log(descuentoPesos + " " + descuentoPedido);
    totalpedido = totalpedidogeneral;
    totalpedido = totalpedido - descuentoPedido; 
    $('#totalpedido').val(totalpedido);
    if ($("input:radio[name=requiereDevuelta]:checked").val() == "completo")
    {
        $("#valorpago").val(totalpedido);
    }
    $("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
}

function validarDescuentosGenerales()
{
    totalpedido = totalpedidogeneral;
    totalpedido = totalpedido - descuentoPedido; 
    $('#totalpedido').val(totalpedido);
    if ($("input:radio[name=requiereDevuelta]:checked").val() == "completo")
    {
        $("#valorpago").val(totalpedido);
    }
    $("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
}

function validarMotivoDescuento( motivoDesc)
{
    motivoDescuento = $('option:selected', motivoDesc).val();
}

function procesarMarcaciones(idPedMarcado){
	for(var i = 0; i < marcaciones.length; i++)
	{
		var cadaMarcacion  = marcaciones[i];
		//if($('input:checkbox[name=checkMarca'+cadaMarcacion.idmarcacion+']').is(':checked'))
        if ($("input:radio[name=checkMarca]:checked").val() == cadaMarcacion.nombremarcacion)
		{
			var observacion = "";
            var descuento = 0;
            var motivo = "";
            var marketplace = "";
            var descuentoAsumido = "";
			observacion = $("#txtObsMarcacion"+cadaMarcacion.idmarcacion).val();
            descuento = $("#txtDescuento"+cadaMarcacion.idmarcacion).val();
            if($('input:checkbox[name=checkMarcaMarketplace'+cadaMarcacion.idmarcacion+']').is(':checked'))
            {
                marketplace = "S";
            }else
            {
                marketplace = "N";
            }
            if($('input:checkbox[name=checkDescuentoAsumido'+cadaMarcacion.idmarcacion+']').is(':checked'))
            {
                descuentoAsumido = "S";
            }else
            {
                descuentoAsumido = "N";
            }
            if (descuento == '' || descuento == null)
            {
                descuento = 0;
            }
            //motivo = $("#selectMotivo"+cadaMarcacion.idmarcacion).val();
            motivo = "";
			$.getJSON(server + 'InsertarMarcacionPedido?idpedido='+idPedMarcado+"&idmarcacion=" + cadaMarcacion.idmarcacion + "&observacion=" + observacion + "&descuento=" + descuento + "&motivo=" + motivo + "&marketplace=" + marketplace + "&descuentoasumido=" + descuentoAsumido, function(data){
				$("#txtObsMarcacion"+cadaMarcacion.idmarcacion).val('');
                $("#txtDescuento"+cadaMarcacion.idmarcacion).val('');
                $('input:checkbox[name=checkDescuentoAsumido'+cadaMarcacion.idmarcacion+']').prop('checked',false);
                //$("#selectMotivo"+cadaMarcacion.idmarcacion).val("vacio");
                if(cadaMarcacion.marketplace == 'S')
                {
                     $('input:checkbox[name=checkMarcaMarketplace'+cadaMarcacion.idmarcacion+']').prop('checked',true);
                }else{
                     $('input:checkbox[name=checkMarcaMarketplace'+cadaMarcacion.idmarcacion+']').prop('checked',false);
                }
			});
		}
	}
}

function limpiarMarcaciones()
{
    for(var i = 0; i < marcaciones.length; i++)
    {
        var cadaMarcacion  = marcaciones[i];
        $("#txtObsMarcacion"+cadaMarcacion.idmarcacion).val('');
        $("#txtDescuento"+cadaMarcacion.idmarcacion).val('');
        //$("#selectMotivo"+cadaMarcacion.idmarcacion).val("vacio");
        if(cadaMarcacion.marketplace == 'S')
        {
             $('input:checkbox[name=checkMarcaMarketplace'+cadaMarcacion.idmarcacion+']').prop('checked',true);
        }else{
             $('input:checkbox[name=checkMarcaMarketplace'+cadaMarcacion.idmarcacion+']').prop('checked',false);
        }
        //$('input:checkbox[name=checkMarca'+cadaMarcacion.idmarcacion+']').attr('checked',false);
        $('input:radio[name=checkMarca]')[i].checked = false;
    }

}

function validarMarcaciones()
{
    var observacion = "";
    var desc = "";
    var motDesc = "";
	for(var i = 0; i < marcaciones.length; i++)
	{
		var cadaMarcacion  = marcaciones[i];
        if ($("input:radio[name=checkMarca]:checked").val() == cadaMarcacion.nombremarcacion)
		{
			observacion = $("#txtObsMarcacion"+cadaMarcacion.idmarcacion).val();
			if(observacion == '' || observacion == null)
			{
				return(false);
			}
            //Validamos si el descuento es mayor a cero en cuyo deberá tener algo seleccionado en el motivo del descuento
            desc = $("#txtDescuento"+cadaMarcacion.idmarcacion).val();
            if(desc == '' || desc == null)
            {

            }else
            {
                //motDesc = $("#selectMotivo"+cadaMarcacion.idmarcacion).val();
                //if(motDesc == 'vacio')
                //{
                //    return(false);
                //}
            }
		}
	}
	return(true);
}

//Método que invoca el servicio para obtener las excepciones de precio parametrizadas en el sistema
function getExcepcionesPrecios(){
	$.getJSON(server + 'getExcepcionesPrecio', function(data){
		excepciones = data;
		var str = '';
		str += '<option value="vacio">Sin Excepcion</option>';
		for(var i = 0; i < excepciones.length;i++){
			var cadaExcepcion  = data[i];
			str +='<option value="'+ cadaExcepcion.idexcepcion +'" id ="' + cadaExcepcion.idproducto +'">' + cadaExcepcion.descripcion + "       $" + cadaExcepcion.precio +'</option>';
		}
		$('#selectExcepcion').html(str);

	});
	var selExcepcion;
	var idSelExcepcion;
	var selCodigoProducto;
	controlaCantidadIngredientes = "N";
    controlarEspecialidades= "N";
    idExcepcionSeleccionada = 0;
	cantidadIngredientes = 0;
	excepcionSeleccionada;
	// Se realiza el control de cuando se cambia el valor de la excepción, se valida que el producto seleccionado, corresponda con la excepción
	//del precio.
	$('#selectExcepcion').bind('change', function()
	{
        //Unificamos las acciones para el control de los cambios en excepciones de precio
        var idExc = $("#selectExcepcion option:selected").val();
        var fueraHora = false;
        for(var i = 0; i < excepciones.length;i++)
        {
            var cadaExc = excepciones[i];
            if(cadaExc.idexcepcion == idExc)
            {
                //Realizamos validación de días
                    //Recuperamos la fecha actual
                    var fechaActual = new Date();
                    //Definimos arreglos con los días de la semana
                    var diasSemana = new Array("domingo","lunes","martes","miercoles","jueves","viernes","sabado");
                    //Realizamos la validacion primero que todo del diá de la promoción
                    var diaSemana = diasSemana[fechaActual.getDay()];
                    var idProductoDepende = cadaExc.idproductodepende;
                    if(idProductoDepende > 0)
                    {
                        $.getJSON(server + 'ValidarExistenciaProductoPedido?idpedido=' + idPedido + "&idproducto=" + idProductoDepende, function(data2){
                            var respuesta2 = data2;
                            if(!respuesta2.respuesta)
                            {
                                $.alert('Recuerde que esta promoción exige que se lleve otro producto dentro del pedido, como no se ha agregado dicho producto, NO SE PUEDE SELECCIONAR ESTA PROMO.');
                                // Limpiamos la selección de la promoción
                                $("#selectExcepcion").val("vacio");
                                return;
                            }
                        });
                        
                    }
                    if((diaSemana == "domingo")&&(cadaExc.domingo == "N"))
                    {
                        fueraHora = true;
                        break;
                    }else if((diaSemana == "lunes")&&(cadaExc.lunes == "N"))
                    {
                        fueraHora = true;
                        break;
                    }else if((diaSemana == "martes")&&(cadaExc.martes == "N"))
                    {
                        fueraHora = true;
                        break;
                    }else if((diaSemana == "miercoles")&&(cadaExc.miercoles == "N"))
                    {
                        fueraHora = true;
                        break;
                    }else if((diaSemana == "jueves")&&(cadaExc.jueves == "N"))
                    {
                        fueraHora = true;
                        break;
                    }else if((diaSemana == "viernes")&&(cadaExc.viernes == "N"))
                    {
                        fueraHora = true;
                        break;
                    }else if((diaSemana == "sabado")&&(cadaExc.sabado == "N"))
                    {
                        fueraHora = true;
                        break;
                    }               
                //Realizmos validación de horas
                if((cadaExc.horafinal == null) && (cadaExc.horaInicial ==  null))
                {

                }else
                {

                    //Tomamos la hora de promocion
                    var horIniPromo = parseInt(cadaExc.horainicial.substring(0,2));
                    var minIniPromo = parseInt(cadaExc.horainicial.substring(3,5));
                    var horFinPromo = parseInt(cadaExc.horafinal.substring(0,2));
                    var minFinPromo = parseInt(cadaExc.horafinal.substring(3,5));
                    var horaAct = fechaActual.getHours();
                    var minAct = fechaActual.getMinutes();
                    if((horaAct < horIniPromo) || (horaAct > horFinPromo))
                    {
                        fueraHora = true;
                        break;
                    }
                    if (horaAct == horIniPromo)
                    {
                        if(minAct < minIniPromo)
                        {
                            fueraHora = true;
                            break;
                        }
                    }
                    if (horaAct == horFinPromo)
                    {
                        if(minAct > minFinPromo)
                        {
                            fueraHora = true;
                            break;
                        }
                    }
                }
                //Al momento de seleccionar la excepción e identificarla vamos a validar si maneja oferta
                if(cadaExc.manejaoferta == 'S')
                {
                    //En caso de que la excepción maneje oferta tenemos que validar que la excepción seleccionada si corresponda
                    //con la de la oferta
                    //console.log(" excepción de la oferta " + idExcepcionOferta + " idExc " + idExc);
                    if(idExcepcionOferta == 0)
                    {
                        //Alertamos de la situación de la promoción
                        $.alert('La promoción seleccionada debe ir con una oferta, sin embargo al parecer o no ha seleccionado oferta o la oferta ingresada no tiene que ver con la promoción');
                        // Limpiamos la selección de la promoción
                        $("#selectExcepcion").val("vacio");
                        return;
                    }else if(idExcepcionOferta != idExc)
                    {
                        $.alert('La promoción seleccionada debe estar asociada  a una oferta, al parecer la oferta seleccionada no tiene que ver con esta promoción.');
                        // Limpiamos la selección de la promoción
                        $("#selectExcepcion").val("vacio");
                        return;
                    }
                }
            }
        }
        if(fueraHora)
        {
            //Alertamos de la situación de la promoción
            $.alert('La promoción seleccionada está fuera de horario o de día de la semana.');
            // Limpiamos la selección de la promoción
            $("#selectExcepcion").val("vacio");
            return;
        }
        //Cuando se cambia la excepcion de precio se deberia de borrar la secciones correspondiente
		var strClr = "";
	    $('#otrosproductos').html(strClr);
	    $('#especialidades').html(strClr);
	    $('#pintarAdiciones').html(strClr);
	    $('#pintarSin').html(strClr);
	    $('#pintarCon').html(strClr);
	    $('#frmgaseosas').html(strClr);
	    //$('input:text[name=cantidad]').val('');
	    //Se reinician valores por defecto
	    $('input:radio[name=adicion]:nth(1)').attr('checked',true);
	    $('input:radio[name=formapizza]').attr('checked',false);
	    $('input:radio[name=liquido]').attr('checked',false);
		//	
		selExcepcion = $(this).val();
		idSelExcepcion = $(this).children(":selected").attr("id");
		selCodigoProducto = $("input:radio[name=tamanoPizza]:checked").val();
		if($(this).val()=="vacio")
		{
			excepcionSeleccionada = null;
			controlaCantidadIngredientes = 'N';
            controlarEspecialidades= 'N'
            idExcepcionSeleccionada = 0;
			cantidadIngredientes = 0;
			return;
		}
		var idtien = $("#selectTiendas option:selected").attr('id');
		if (idtien > 0)
		{

		}
		else
		{
			alert("Debe seleccionar una Tienda.");
			return;
		}
		if (selCodigoProducto != 'otros')
		{

			//Recorremos el arreglo de excepciones para traerla
			for(var i = 0; i < excepciones.length;i++){
				var cadaExcepcion  = excepciones[i];
				if (cadaExcepcion.idexcepcion == selExcepcion)
				{
					excepcionSeleccionada = cadaExcepcion;
					controlaCantidadIngredientes = excepcionSeleccionada.controlacantidadingredientes;
                    controlarEspecialidades = excepcionSeleccionada.controlaespecialidades;
                    idExcepcionSeleccionada = excepcionSeleccionada.idexcepcion;
					cantidadIngredientes = excepcionSeleccionada.cantidadingredientes;
					break;
				}
			}


			if (selCodigoProducto != idSelExcepcion)
			{
				alert("La excepción no está relacionada con el producto seleccionado, por favor corrija su elección");
				$("#selectExcepcion").val("vacio");
				$('input:radio[name=tamanoPizza]').attr('checked',false);
				return;
			}
			else
			{
                //En esta parte agregamos la validación de si la oferta es abierta seguimos tal cual en caso de que no, vendrá el cambio en comportamiento.
                if(excepcionSeleccionada.ofertaabierta == 'N')
                {   
    				$.confirm({
                                'title'     : 'Excepción de precio requiere validación.',
                                'content'   : '' +
                                                    '<form action="" class="formuExcepcion" id="formuExcepcion">' +
                                                    '<div class="form-group">' +
                                                    '<label>Ingrese Código</label>' +
                                                    '<input type="text" placeholder="Código" id="codigocerrado" name="codigocerrado" class="usuario form-control" required />' +
                                                    '</div>' +
                                                    '</form>',
                                buttons: {
                                    formSubmit: {
                                        text: 'Confirmar',
                                        btnClass: 'btn-blue',
                                        action: function () {
                                            var codigoCerrado = $('#codigocerrado').val();
                                            $.ajax({ 
                                                url: server + 'GetValidarExcepcionCerrada?codigo='+ codigoCerrado + "&idexcepcion=" + excepcionSeleccionada.idexcepcion, 
                                                dataType: 'json',
                                                type: 'get', 
                                                async: false, 
                                                success: function(data){ 
                                                        resultado = data;
                                                        if(resultado.nombre == '')
                                                        {
                                                            $.alert('El código ingresado no corresponde para la excepcion de Precio.');
                                                            $("#selectExcepcion").val("vacio");
                                                            $('input:radio[name=tamanoPizza]').attr('checked',false);
                                                            return;
                                                        }else
                                                        {
                                                            $.alert('El código ingresado si corresponde a ' + resultado.nombre);
                                                        }
                                                    } 
                                                });
                                        }
                                    },
                                    cancel: function () {
                                        $("#selectExcepcion").val("vacio");
                                        $('input:radio[name=tamanoPizza]').attr('checked',false);
                                        return;
                                    },
                                },
                                onContentReady: function () {
                                    // bind to events
                                    var jc = this;
                                    this.$content.find('formuExcepcion').on('submit', function (e) {
                                        // if the user submits the form by pressing enter in the field.
                                        e.preventDefault();
                                        jc.$$formSubmit.trigger('click'); // reference the button and click it
                                    });
                                }
                    });
                }
                $.getJSON(server + 'GetSaboresLiquidoExcepcion?idExcepcion=' + selExcepcion +"&idtienda=" + idtien, function(data1){             
                    renderGaseosasIncluidas(data1);
                });
			}
		}
		else
		{

			var selOtrosProductos = $("input:radio[name=otros]:checked").val();
			if(selOtrosProductos == '')
			{
				alert("Antes de seleccionar la Excepción de precio, debe terminar de seleccionar el producto");
				$("#selectExcepcion").val("vacio");
				return;
			}
			else
			{
				if (selOtrosProductos != idSelExcepcion)
				{
					alert("La excepción no está relacionada con el producto seleccionado, por favor corrija su elección");
					$("#selectExcepcion").val("vacio");
					$('input:radio[name=tamanoPizza]').attr('checked',false);
					return;
				}
				else
				{
					$.getJSON(server + 'GetSaboresLiquidoExcepcion?idExcepcion=' + selExcepcion + "&idtienda=" + idtien, function(data1){
						renderGaseosasIncluidas(data1);
					});
				}
			}
		}
		
	});
}

//Método para obtener y pintar las especilaidades cuando se elige en la forma de mitad y mitad
function getEspecilidadesMitad(){
    var obtEspecialidades = "";
    if(controlarEspecialidades == 'S')
    {
        if(idExcepcionSeleccionada > 0)
        {
            obtEspecialidades = server + 'GetEspecialidades?idexcepcion=' + idExcepcionSeleccionada;
        }else
        {
            var tamanoPizza = $("input:radio[name=tamanoPizza]:checked").val();
            obtEspecialidades = server + 'GetEspecialidades?idproducto=' + tamanoPizza;
        }
        
    }else
    {
        obtEspecialidades = server + 'GetEspecialidades';
    }
	$.getJSON(obtEspecialidades, function(data){
		if (data && data.length) {
			data.sort(function(a, b){
				return (a.nombre || '').localeCompare(b.nombre || '', 'es', { sensitivity: 'base' });
			});
		}
		especialidades = data;
		marcardorProductoCon = 0;
		marcardorProductoSin = 0;
		marcadorAdiciones = 0;
		cacheModConKey = "";
		cacheModSinKey = "";
		cacheAdicionesKey = "";
		var str = '';
		str += '<table class="table table-bordered">';
		str += '<thead><tr><th>MITAD 1</th><th>MITAD 2</th></tr></thead>';
		str += "<tbody>";
		for(var i = 0; i < data.length;i++){
			var cadaEspe  = data[i];
			str +='<tr> ';
			str +='<td onclick="cambiaColorCeldaEspMitad1(this, event);"> ';
			str += '<label><input type="radio" aria-label="..." value="'+ cadaEspe.idespecialidad + '" id="' + cadaEspe.nombre + '" name="mitad1"> <span>' + cadaEspe.nombre + '</span></label>';
			str += '</td>';
			str += '<td onclick="cambiaColorCeldaEspMitad2(this, event);">';
			str += '<label><input type="radio" aria-label="..." value="'+ cadaEspe.idespecialidad + '" id="' + cadaEspe.nombre + '" name="mitad2"> <span>' + cadaEspe.nombre + '</span></label>';
			str += '</td> </tr>';

		}
		str += "</tbody> </table>";
		$('#especialidades').html(str);
	});


}

// Método que se encarga de pintar las especialidad cuando se elige que la pizza será de un solo sabor.
function getEspecilidadesEntera(){
    var obtEspecialidades = "";
    if(controlarEspecialidades == 'S')
    {
        if(idExcepcionSeleccionada > 0)
        {
            obtEspecialidades = server + 'GetEspecialidades?idexcepcion=' + idExcepcionSeleccionada;
        }else
        {
            var tamanoPizza = $("input:radio[name=tamanoPizza]:checked").val();
            obtEspecialidades = server + 'GetEspecialidades?idproducto=' + tamanoPizza;
        }
    }else
    {
        obtEspecialidades = server + 'GetEspecialidades';
    }
	$.getJSON(obtEspecialidades , function(data){
		if (data && data.length) {
			data.sort(function(a, b){
				return (a.nombre || '').localeCompare(b.nombre || '', 'es', { sensitivity: 'base' });
			});
		}
		especialidades = data;
		marcardorProductoCon = 0;
		marcardorProductoSin = 0;
		marcadorAdiciones = 0;
		cacheModConKey = "";
		cacheModSinKey = "";
		cacheAdicionesKey = "";
		var str = '';
		str += '<table class="table table-bordered">';
		str += '<thead><tr><th colspan="2">PIZZA ENTERA</th></tr></thead>';
		str += "<tbody>";
		for(var i = 0; i < data.length; i += 2){
			var cadaEspe1  = data[i];
			str +='<tr>';
			str +='<td onclick="cambiaColorCeldaEspMitad1(this, event);">';
			str += '<label><input type="radio" aria-label="..." value="'+ cadaEspe1.idespecialidad + '" id="' + cadaEspe1.nombre + '" name="mitad1"> <span>' + cadaEspe1.nombre + '</span></label>';
			str += '</td>';
			if(i + 1 < data.length){
				var cadaEspe2  = data[i + 1];
				str +='<td onclick="cambiaColorCeldaEspMitad1(this, event);">';
				str += '<label><input type="radio" aria-label="..." value="'+ cadaEspe2.idespecialidad + '" id="' + cadaEspe2.nombre + '" name="mitad1"> <span>' + cadaEspe2.nombre + '</span></label>';
				str += '</td>';
			} else {
				str +='<td style="border:none;"></td>';
			}
			str += '</tr>';
		}
		str += "</tbody> </table>";
		$('#especialidades').html(str);
	});
	
}

// Función para renderizar las gaseosas incluidas de forma moderna y en 2 columnas alfabéticas
function renderGaseosasIncluidas(data1) {
    gaseosas = data1;
    var idTiendaSel = $("#selectTiendas option:selected").attr('id');
    var validGaseosas = [];
    if (data1 && data1.length && typeof gaseosaHomologadaTienda !== 'undefined' && gaseosaHomologadaTienda.length) {
        for(var i = 0; i < data1.length; i++){
            var cadaLiq = data1[i];
            for(var j = 0; j < gaseosaHomologadaTienda.length; j++){
                if(gaseosaHomologadaTienda[j].idtienda == idTiendaSel && gaseosaHomologadaTienda[j].idsabortipoliquido == cadaLiq.idSaborTipoLiquido){
                    validGaseosas.push(cadaLiq);
                    break;
                }
            }
        }
    }
    if(!validGaseosas || validGaseosas.length === 0){
        $('#frmgaseosas').html('').hide();
        return;
    }
    validGaseosas.sort(function(a, b){
        return (a.descripcionSabor || '').localeCompare(b.descripcionSabor || '', 'es', { sensitivity: 'base' });
    });
    var strGas = '<div class="gaseosa-box-header"><i class="fas fa-wine-bottle" style="color: #0284c7; margin-right: 6px;"></i> Gaseosa Incluida</div>';
    strGas += '<table class="table table-bordered"><tbody>';
    for(var k = 0; k < validGaseosas.length; k += 2){
        var g1 = validGaseosas[k];
        strGas += '<tr><td>';
        strGas += '<label><input type="radio" aria-label="..." value="'+ g1.idSaborTipoLiquido + '" id="' + g1.descripcionSabor + '" name="liquido">' + g1.descripcionSabor + '</label>';
        strGas += '</td>';
        if(k + 1 < validGaseosas.length){
            var g2 = validGaseosas[k+1];
            strGas += '<td>';
            strGas += '<label><input type="radio" aria-label="..." value="'+ g2.idSaborTipoLiquido + '" id="' + g2.descripcionSabor + '" name="liquido">' + g2.descripcionSabor + '</label>';
            strGas += '</td>';
        } else {
            strGas += '<td style="border:none;"></td>';
        }
        strGas += '</tr>';
    }
    strGas += '</tbody></table>';
    $('#frmgaseosas').html(strGas).show();
}

//Métodos para obtener todos los productos y con esto se realizan todas las validaciones de producto dentro de la capa de presentación.
function getTodosProductos()
{
	$.getJSON(server + 'GetTodosProductos', function(data){
		productos = data;
		getPizzas();
	});
}

function getProductosTienda(idtienda)
{
    console.log("VALOR PLATAFORMA " + plataforma);
	$.getJSON(server + 'GetProductosTienda?idtienda='+ idtienda + "&plataforma=" + plataforma, function(data){
		productos = data;
		getPizzas();
	});
}

//Método que se encarga de pintar los productos tipo pizza.
function getPizzas()
{

	var strPizza = '';
	var contadorFila = 1;
	strPizza += '<table class="table table-bordered">';
	for(var i = 0; i < productos.length;i++){
			var cadaProdu  = productos[i];
			if (cadaProdu.tipo == "PIZZA" )
			{
				if (contadorFila == 1)
				{
					strPizza +='<tr>';
					strPizza +='<td> ';
					strPizza += '<label><input type="radio" aria-label="..."' + '  value="'+ cadaProdu.idproducto + '" id="' + cadaProdu.idproducto + '" name="tamanoPizza">' + cadaProdu.nombre +'</label>';
					
					
				}
				if (contadorFila == 2)
				{
					strPizza +='<td>';
					strPizza += '<label><input type="radio" aria-label="..."' + '  value="'+ cadaProdu.idproducto + '" id="' + cadaProdu.idproducto + '" name="tamanoPizza">' + cadaProdu.nombre +'</label>';
					strPizza += '</td>';
					strPizza +='</tr>';
				}
				contadorFila = contadorFila + 1;
				if (contadorFila == 3)
				{
					contadorFila = 1;
				}
			}
			
	}
	strPizza +='<tr>';
	strPizza +='<td> ';
	strPizza += ' <label><input type="radio" aria-label="..." value="otros" id="otros" name="tamanoPizza">Otros Productos</label>';					    
	strPizza += '</td>';
	strPizza +='<td> ';
	strPizza += ' <label><input type="radio" aria-label="..." value="otrosgaseosa" id="otrosgaseosa" name="tamanoPizza">Otros Gaseosa</label>';					    
	strPizza += '</td>';
	strPizza +='</tr>';
	strPizza +='<tr>';
	strPizza +='<td> ';
	strPizza += ' <label><input type="radio" aria-label="..." value="otrosadicionales" id="otrosadicionales" name="tamanoPizza">Otros Adicionales</label>';					    
	strPizza += '</td>';
	strPizza +='<tr>';		
	strPizza += '</table>';
	$('#FormTamanoPizza').html(strPizza);
	var idtien = $("#selectTiendas option:selected").attr('id');
	$("input[name=tamanoPizza]:radio").click(function() { 

			//Validamos que la tienda este seleccionada, esto con el objetivo de controlar el desppliegue de productos como gaseosas, otros y adicionales.
			if($("#selectTiendas").val() == null ||  $("#selectTiendas").val() == '')
			{
				alert('Debe tener seleccionada la tienda del pedido');
				return;
			}

				var tamanoPizza = $("input:radio[name=tamanoPizza]:checked").val();
				marcardorProductoCon = 0;
				marcardorProductoSin = 0;
				marcadorAdiciones = 0;
				cacheModConKey = "";
				cacheModSinKey = "";
				cacheAdicionesKey = "";
				
				switch($(this).val())
				{
					case 'otros':
						if($("input[name=tamanoPizza]:radio").is(':checked')) {
                				getOtrosProductos();
                				var str='';
                				$('#especialidades').html(str);
                				$('#frmgaseosas').html(str);
                        	}
                        	else
                        	{
                        		str='';
                        		$('#otrosproductos').html(str);
                        		
                        	}	
                        break;
                    case 'otrosgaseosa':
                    	$('#otrosproductos').html('');
                    	$('#especialidades').html('');
                    	$('#frmgaseosas').html('');
                    	getOtrosGaseosa();
                    	break;
                    case 'otrosadicionales':
                    	$('#otrosproductos').html('');
                    	$('#especialidades').html('');
                    	$('#frmgaseosas').html('');
                    	getOtrosAdicionales();
                    	break;
                    default:
                        //En este punto deberemos de validar si el producto controla o no especialidades
                        //Para lo cual recorremos todos los productos
                        for(var i = 0; i < productos.length;i++)
                        {
                            var cadaProdu  = productos[i];
                            if(cadaProdu.idproducto == tamanoPizza)
                            {
                                controlarEspecialidades = cadaProdu.controlaespecialidades;
                                break;
                            }
                        }
                    	$('#otrosproductos').html('');
	                	$.getJSON(server + 'GetSaboresLiquidoProducto?idProducto=' + tamanoPizza + "&idtienda=" + idtien, function(data1){
	                		renderGaseosasIncluidas(data1);
						});
						// Si ya se habia seleccionado forma de pizza (mitad o entera), refrescar las especialidades segun el nuevo tamano
						if($("input[name=formapizza]:radio").is(':checked') && controlaCantidadIngredientes == 'N') {
							var formaPizzaSel = $("input:radio[name=formapizza]:checked").val();
							if(formaPizzaSel == 'mitad') {
								getEspecilidadesMitad();
							} else if(formaPizzaSel == 'entera') {
								getEspecilidadesEntera();
							}
						}
                    	break;
				}

        });
}

function seleccionarOtroProducto(td, e) {
	if (!td) return;
	var evt = e || window.event;
	var radio = td.querySelector('input[type="radio"]');
	if (!radio) return;
	if (evt && evt.target !== radio) {
		if (evt.preventDefault) evt.preventDefault();
		radio.checked = true;
	}
	$('#otrosproductos td').removeClass('celda-activa').css('background-color', '');
	$('#otrosproductos label').removeClass('activa');
	$(td).addClass('celda-activa');
	$(td).find('label').addClass('activa');
	$(radio).trigger('click');
}

// Método que se encarga de pintar otros productos cuando es seleccionado.
function getOtrosProductos()
{
	var str = '';
	var indfila = 1;
	str += '<table class="table table-bordered">';
    str += '<tbody>';
    var idtien = $("#selectTiendas option:selected").attr('id');
	for(var i = 0; i < productos.length; i++){
		var cadaProdu  = productos[i];
		if (cadaProdu.tipo == "OTROS" )
		{
			if(indfila == 1)
			{
				str +='<tr> ';
				str +='<td onclick="seleccionarOtroProducto(this, event);" class="td-otro-producto">';
				str += '<label><input type="radio" aria-label="..." value="'+ cadaProdu.nombre +'" id="' + cadaProdu.idproducto + '" name="otros"> <span>' + cadaProdu.nombre +'</span></label>';
				str += '</td>';
				indfila = 2;
			}
			else
			{
				str +='<td onclick="seleccionarOtroProducto(this, event);" class="td-otro-producto">';
				str += '<label><input type="radio" aria-label="..." value="'+ cadaProdu.nombre +'" id="' + cadaProdu.idproducto + '" name="otros"> <span>' + cadaProdu.nombre +'</span></label>';
				str += '</td> </tr>';
				indfila = 1;
			}
		}
	}
	if (indfila == 2) {
		str += '<td style="border:none; width:50%;"></td></tr>';
	}
	str += '</tbody> </table>';
	$('#otrosproductos').html(str);
	$("input[name=otros]:radio").click(function(e) { 
		var idProductoOtros = $("input:radio[name=otros]:checked").attr('id');
		var td = $(this).closest('td')[0];
		if (td) {
			$('#otrosproductos td').removeClass('celda-activa').css('background-color', '');
			$('#otrosproductos label').removeClass('activa');
			$(td).addClass('celda-activa');
			$(td).find('label').addClass('activa');
		}
		$.getJSON(server + 'GetSaboresLiquidoProducto?idProducto=' + idProductoOtros + "&idtienda=" + idtien, function(data1){
			renderGaseosasIncluidas(data1);
		});
	});
}

//Método qeu se encarga de responder al evento de selección de MODIFICADORES CON
function ProductoCon()
{
	if ($("input[name=tamanoPizza]:radio").is(':checked'))
	{
		var resValidacionEsp = validaSeleccionEspecilidad();
		if ((resValidacionEsp == 1 )|| (controlaCantidadIngredientes == "S"))
		{
			var tamapizza = $("input:radio[name=tamanoPizza]:checked").val() || "";
			var formaPizzaVal = $("input:radio[name=formapizza]:checked").val();
			var tieneMitad2 = ($("input:radio[name=mitad2]:checked").length > 0) || ($('#especialidades input[name="mitad2"]').length > 0);
			var esMitad = (formaPizzaVal === 'mitad') || (formaPizzaVal !== 'entera' && tieneMitad2) || ($("input:radio[name=mitad2]:checked").val() !== undefined && $("input:radio[name=mitad2]:checked").val() !== "");

			var especialidad1 = $("input:radio[name=mitad1]:checked").attr('id') || "";
			var especialidad2 = $("input:radio[name=mitad2]:checked").attr('id') || "";

			var currentKey = tamapizza + "|" + (esMitad ? "mitad" : "entera") + "|" + especialidad1 + "|" + especialidad2;

			if(marcardorProductoCon == 0 || cacheModConKey !== currentKey)
			{
				var str = '<div class="modal-table-scroll">';
				var marcadorMitad = 0;
				str += '<table class="table table-bordered">';
				if (esMitad)
				{
					marcadorMitad = 1;
					str += '<thead><tr><td><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> MITAD 1: <span>'+ especialidad1 +'</span></div></td><td><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> MITAD 2: <span>' + especialidad2 +  '</span></div></td></tr></thead>';
				}
				else
				{
					str += '<thead><tr><td colspan="2"><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> PIZZA ENTERA: <span>' + especialidad1 +'</span></div></td></tr></thead>';
				}
				var indfila = 1;
				
			    str += '<tbody>';
				for(var i = 0; i < productos.length;i++){
						var cadaModificador  = productos[i];
						
						if ((cadaModificador.tipo == "MODIFICADOR CON") && (cadaModificador.productoasociaadicion == tamapizza ))
						{
							if (marcadorMitad == 1)
							{
								str +='<tr> ';
								str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
								str += '<div class="adicion-card-inner"> ';
								str += '<label class="adicion-card-label"><input type="checkbox" value="' + cadaModificador.nombre + '" name="mitmodcon1' + cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
								str += '</div>';
								str += '</td>';
								str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
								str += '<div class="adicion-card-inner"> ';
								str += '<label class="adicion-card-label"><input type="checkbox" value="' + cadaModificador.nombre + '" name="mitmodcon2' + cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
								str += '</div>';
								str += '</td> </tr>';
							}
							else
							{
								if (indfila == 1)
								{
									str +='<tr> ';
									str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
									str += '<div class="adicion-card-inner"> ';
									str += '<label class="adicion-card-label"><input type="checkbox" value="' + cadaModificador.nombre + '" name="mitmodcon1' + cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
									str += '</div>';
									str += '</td>';
								}
								else
								{
									str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
									str += '<div class="adicion-card-inner"> ';
									str += '<label class="adicion-card-label"><input type="checkbox" value="'+ cadaModificador.nombre + '" name="mitmodcon1' +  cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
									str += '</div>';
									str += '</td> </tr>';
								}
								indfila = indfila +1;
								if(indfila ==3)
								{
									indfila = 1;
								}
							}
						}	
					}
					if (marcadorMitad == 0 && indfila == 2) {
						str += '<td style="border:none; background:transparent;"></td></tr>';
					}
					str += '</tbody> </table>';
					str += '</div>';
					str += '<div class="modal-footer">';
					str += '<button type="button" onClick="cerrarModalModCon()" class="btn btn-default" data-dismiss="modal">Eliminar lo Seleccionado</button>';
					str += '<button type="button" onClick="ocultarModalModCon()" data-dismiss="modal" class="btn btn-primary">Guardar Modificadores Con</button>';
					str += '</div>	';
					$('#pintarCon').html(str);
					$('#conProducto').modal('show');
					marcardorProductoCon = 1;
					cacheModConKey = currentKey;
			}
			else
			{
				$('#conProducto').modal('show');
			}
		}else
		{
			alert("Primero debe seleccionar la especialidad u Otro producto");
		}
	}
	else
	{
		alert("Para seleccionar la adición debes primero seleccionar el tamaño de pizza/otro producto");
		return;
	}
}

function cerrarModalModCon()
{
	marcardorProductoCon = 0;
	cacheModConKey = "";
	$('#pintarCon input[type="checkbox"]').prop('checked', false);
	$('#pintarCon td').removeClass('celda-activa').css('background-color', '');
	$('#conProducto').modal('hide');
}

function ocultarModalModCon()
{
	$('#conProducto').modal('hide');
}

function ProductoSin()
{
	if ($("input[name=tamanoPizza]:radio").is(':checked'))
	{	
		if (controlaCantidadIngredientes == "S")
		{
			alert("Se tiene marcada el producto/Excepción como que controla ingredientes, por lo tanto no de berían de agregarse productos SIN");
			return;
		}
		var resValidacionEsp = validaSeleccionEspecilidad();
		if (resValidacionEsp == 1)
		{
			var tamapizza = $("input:radio[name=tamanoPizza]:checked").val() || "";
			var formaPizzaVal = $("input:radio[name=formapizza]:checked").val();
			var tieneMitad2 = ($("input:radio[name=mitad2]:checked").length > 0) || ($('#especialidades input[name="mitad2"]').length > 0);
			var esMitad = (formaPizzaVal === 'mitad') || (formaPizzaVal !== 'entera' && tieneMitad2) || ($("input:radio[name=mitad2]:checked").val() !== undefined && $("input:radio[name=mitad2]:checked").val() !== "");

			var especialidad1 = $("input:radio[name=mitad1]:checked").attr('id') || "";
			var especialidad2 = $("input:radio[name=mitad2]:checked").attr('id') || "";

			var currentKey = tamapizza + "|" + (esMitad ? "mitad" : "entera") + "|" + especialidad1 + "|" + especialidad2;

			if(marcardorProductoSin == 0 || cacheModSinKey !== currentKey)
			{
				var str = '<div class="modal-table-scroll">';
				var marcadorMitad = 0;
				str += '<table class="table table-bordered">';
				if (esMitad)
				{
					marcadorMitad = 1;
					str += '<thead><tr><td><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> MITAD 1: <span>'+ especialidad1 +'</span></div></td><td><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> MITAD 2: <span>' + especialidad2 +  '</span></div></td></tr></thead>';
				}
				else
				{
					str += '<thead><tr><td colspan="2"><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> PIZZA ENTERA: <span>' + especialidad1 +'</span></div></td></tr></thead>';
				}
				var indfila =1;
				
			    str += '<tbody>';
				for(var i = 0; i < productos.length;i++){
						var cadaModificador  = productos[i];
						
						if ((cadaModificador.tipo == "MODIFICADOR SIN") && (cadaModificador.productoasociaadicion == tamapizza ))
						{
							if (marcadorMitad == 1)
							{
								str +='<tr> ';
								str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
								str += '<div class="adicion-card-inner"> ';
								str += '<label class="adicion-card-label"><input type="checkbox" value="' + cadaModificador.nombre + '" name="mitmodsin1' + cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
								str += '</div>';
								str += '</td>';
								str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
								str += '<div class="adicion-card-inner"> ';
								str += '<label class="adicion-card-label"><input type="checkbox" value="' + cadaModificador.nombre + '" name="mitmodsin2' + cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
								str += '</div>';
								str += '</td> </tr>';
							}
							else
							{
								if (indfila == 1)
								{
									str +='<tr> ';
									str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
									str += '<div class="adicion-card-inner"> ';
									str += '<label class="adicion-card-label"><input type="checkbox" value="' + cadaModificador.nombre + '" name="mitmodsin1' + cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
									str += '</div>';
									str += '</td>';
								}
								else
								{
									str +='<td onclick="cambiaColorCeldaModSin(this, event);" class="td-adicion-card"> ';
									str += '<div class="adicion-card-inner"> ';
									str += '<label class="adicion-card-label"><input type="checkbox" value="'+ cadaModificador.nombre + '" name="mitmodsin1' +  cadaModificador.idproducto + '" onclick="revisarMarcacionModSin(this, event);"> <span>' + cadaModificador.nombre + '</span></label>';
									str += '</div>';
									str += '</td> </tr>';
								}
								indfila = indfila +1;
								if(indfila ==3)
								{
									indfila = 1;
								}
							}
						}	
					}
					if (marcadorMitad == 0 && indfila == 2) {
						str += '<td style="border:none; background:transparent;"></td></tr>';
					}
					str += '</tbody> </table>';
					str += '</div>';
					str += '<div class="modal-footer">';
					str += '<button type="button" onClick="cerrarModalModSin()" class="btn btn-default" data-dismiss="modal">Eliminar lo Seleccionado</button>';
					str += '<button type="button" onClick="ocultarModalModSin()" data-dismiss="modal" class="btn btn-primary">Guardar Modificadores Sin</button>';
					str += '</div>	';
					$('#pintarSin').html(str);
					$('#sinProducto').modal('show');
					marcardorProductoSin = 1;
					cacheModSinKey = currentKey;
			}
			else
			{
				$('#sinProducto').modal('show');
			}
		}else
		{
			alert("Primero debe seleccionar la especialidad u Otro producto");
		}
	}
	else
	{
		alert("Para seleccionar la adición debes primero seleccionar el tamaño de pizza/otro producto");
		return;
	}
}

function cerrarModalModSin()
{
	marcardorProductoSin = 0;
	cacheModSinKey = "";
	$('#pintarSin input[type="checkbox"]').prop('checked', false);
	$('#pintarSin td').removeClass('celda-activa').css('background-color', '');
	$('#sinProducto').modal('hide');
}

function ocultarModalModSin()
{
	$('#sinProducto').modal('hide');
}

function getOtrosGaseosa()
{
	if (marcadorGaseosas == 0)
	{
		var str = '<div class="modal-table-scroll">';
		
		str += '<table class="table table-bordered">';
		var indfila =1;
		
		if (productoGaseosaHomologadaTienda && productoGaseosaHomologadaTienda.length) {
			productoGaseosaHomologadaTienda.sort(function(a, b){
				return (a.nombre || '').localeCompare(b.nombre || '', 'es', { sensitivity: 'base' });
			});
		}
	    str += '<tbody>';
		for(var i = 0; i < productoGaseosaHomologadaTienda.length;i++){
				var cadaGaseosa  = productoGaseosaHomologadaTienda[i];
                //Validamos si tenemos que saltar iteración
				if(cadaGaseosa.nombre.includes("DIDI") && plataforma == 'N')
                {
                    continue;
                }

				var cellClass = "";
				if(cadaGaseosa.nombre.includes("DIDI")) {
					cellClass = "celda-didi";
				} else if(cadaGaseosa.nombre.includes("MIT")) {
					cellClass = "celda-mit";
				} else if(cadaGaseosa.nombre.includes("Puntos")) {
					cellClass = "celda-puntos";
				}

				if (indfila == 1)
				{
					str +='<tr> ';
					str +='<td class="' + cellClass + '" onclick="cambiaColorCelda(this);"> ';
					str += '<label><input type="checkbox" value="GA' + cadaGaseosa.idproducto + '-' + cadaGaseosa.nombre +'" name="GA' + cadaGaseosa.idproducto + '" onclick="revisarMarcacion(this)"> <span>' + cadaGaseosa.nombre + ' <strong>$' + cadaGaseosa.preciogeneral +'</strong></span></label>';
					str += '</td>';
				}
				else
				{
					str +='<td class="' + cellClass + '" onclick="cambiaColorCelda(this);"> ';
					str += '<label><input type="checkbox" value="GA' + cadaGaseosa.idproducto + '-' + cadaGaseosa.nombre +'" name="GA' + cadaGaseosa.idproducto + '" onclick="revisarMarcacion(this)"> <span>' + cadaGaseosa.nombre + ' <strong>$' + cadaGaseosa.preciogeneral +'</strong></span></label>';
					str += '</td> </tr>';
				}
				indfila = indfila +1;
				if(indfila ==3)
				{
					indfila = 1;
				}
			}
			str += '</tbody> </table>';
			str += '</div>';
			str += '<div class="modal-footer">';
			str += '<button type="button" onClick="cerrarModalGaseosa()" class="btn btn-default" data-dismiss="modal">Eliminar lo Seleccionado</button>';
			str += '<button type="button" onClick="agregarGaseosa()" data-dismiss="modal" class="btn btn-primary"><i class="fas fa-plus"></i> Agregar Gaseosas</button>';
			str += '</div>	';
			$('#pintarGaseosa').html(str);
			$('#addGaseosa').modal('show');
			//marcadorGaseosas = 1;
	}
	else
	{
		$('#addGaseosa').modal('show');
	}
}

function cerrarModalGaseosa()
{
	marcadorGaseosa = 0;
	$('#addGaseosa').modal('hide');
}

function agregarGaseosa()
{
	//OJOOOO VER COMO SE COMPORTA SI NO SE SELECCIONA NINGUNA PRODUCTO ADICIONAL
	var valida = ValidacionesDatosNoPizzas();
	if (valida != 1)
	{
		return;
	}
	agregarEncabezadoPedido();
	var tamanoPizza;
	var pizza;
	var otroProd;
	var cantidad;
	var especialidad1;
	var especial1;
	var especialidad2;
	var especial2;
	var codprod;
	var valorunitario = 0;
	var valortotal = 0;
	var observacion = '';
	var liquido = '';
	var idsabortipoliquido= 0;
	table = $('#grid-pedido').DataTable();
	var observacion = '';
	var excepcionPrecio = 0;
	var adiciones = '';
	var adicion = '';
	var idDetallePedido = 0;
	for(var i = 0; i < productos.length;i++)
	{
		var cadaProdu  = productos[i];
		if (cadaProdu.tipo == "GASEOSA" )
		{
			if ($('input:checkbox[name='+'GA'+cadaProdu.idproducto+']').is(':checked'))
			{
				pizza = '--';
				codprod = cadaProdu.idproducto;
				cantidad = 1;
				especialidad1 = '--';
				especial1 = '--';
				especialidad2 = '--';
				especial2 = '--';
				liquido = '--';
				valorunitario = cadaProdu.preciogeneral;
				valortotal= cadaProdu.preciogeneral * cantidad;
				totalpedido = totalpedido + valortotal; 
                totalpedidogeneral = totalpedidogeneral + valortotal;
                totalpuntospedido = totalpuntospedido + cadaProdu.preciopuntos;
                //console.log("puntos del producto " + cadaProdu.preciopuntos + " total puntos acumulados " + totalpuntospedido);
                //console.log("lo que tiene cadaproduc " +  cadaProdu);
				otroProd = cadaProdu.idproducto+'-'+cadaProdu.nombre;
				adicion = '';
				adiciones = '';
				adicionarDetalleProducto(codprod,especialidad1,cantidad,especialidad2,valorunitario, valortotal,adicion, observacion,idsabortipoliquido,excepcionPrecio,pizza,otroProd,especial1,especial2,liquido,'S','S');
			}
		}
	}
	contadorItem = contadorItem + 1;
	$('#totalpedido').val(totalpedido);
    $('#totalpuntos').val(totalpuntospedido);
	if ($("input:radio[name=requiereDevuelta]:checked").val() == "completo")
	{
		$("#valorpago").val(totalpedido);
	}
	$("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
	marcadorGaseosas = 0;
	$('#addGaseosa').modal('hide');
    validarDescuentoOferta();
}

function getOtrosAdicionales()
{
	if (marcadorAdicionales == 0)
	{
		var str = '<div class="modal-table-scroll">';
		
		str += '<table class="table table-bordered">';
		var indfila = 1;
		
	    str += '<tbody>';
		for(var i = 0; i < productos.length; i++){
				var cadaAdicional  = productos[i];
								
				if (cadaAdicional.tipo == "ADICIONALES")
				{
						if (indfila == 1)
						{
							str +='<tr> ';
							str +='<td onclick="cambiaColorCelda(this, event);" class="td-adicion-card td-adicional-card"> ';
							str += '<div class="adicion-card-inner"> ';
							str += '<label class="adicion-card-label"><input type="checkbox" value="'+ "ADI" +cadaAdicional.idproducto + '-' + cadaAdicional.nombre +'" name="' + "ADI" + cadaAdicional.idproducto + '" onclick="revisarMarcacion(this, event);">';
							str += '<span class="adicional-nombre">' + cadaAdicional.nombre + '</span>';
							str += '<span class="adicional-precio">$' + cadaAdicional.preciogeneral + '</span>';
							str += '</label>';
							str += '<div class="adicion-card-portion">';
							if (cadaAdicional.manejacantidad == 'S')
							{
								str += '<input type="text" value="1" name="'+ "CADI" + cadaAdicional.idproducto +'" class="form-control select-porcion input-cantidad-adicional" maxlength="4" size="4" onclick="event.stopPropagation();" onfocus="this.select();">';
							} else {
								str += '<input type="text" value="1" name="'+ "CADI" + cadaAdicional.idproducto +'" class="form-control select-porcion input-cantidad-adicional" maxlength="4" size="4" onclick="event.stopPropagation();" onfocus="this.select();">';
							}
							str += '</div>';
							str += '</div>';
							str += '</td>';
						}
						else
						{
							str +='<td onclick="cambiaColorCelda(this, event);" class="td-adicion-card td-adicional-card"> ';
							str += '<div class="adicion-card-inner"> ';
							str += '<label class="adicion-card-label"><input type="checkbox" value="'+ "ADI" +cadaAdicional.idproducto + '-' + cadaAdicional.nombre +'" name="' + "ADI" + cadaAdicional.idproducto + '" onclick="revisarMarcacion(this, event);">';
							str += '<span class="adicional-nombre">' + cadaAdicional.nombre + '</span>';
							str += '<span class="adicional-precio">$' + cadaAdicional.preciogeneral + '</span>';
							str += '</label>';
							str += '<div class="adicion-card-portion">';
							if (cadaAdicional.manejacantidad == 'S')
							{
								str += '<input type="text" value="1" name="'+ "CADI" + cadaAdicional.idproducto +'" class="form-control select-porcion input-cantidad-adicional" maxlength="4" size="4" onclick="event.stopPropagation();" onfocus="this.select();">';
							} else {
								str += '<input type="text" value="1" name="'+ "CADI" + cadaAdicional.idproducto +'" class="form-control select-porcion input-cantidad-adicional" maxlength="4" size="4" onclick="event.stopPropagation();" onfocus="this.select();">';
							}
							str += '</div>';
							str += '</div>';
							str += '</td> </tr>';
						}
						indfila = indfila + 1;
						if(indfila == 3)
						{
							indfila = 1;
						}
				}	
			}
			if (indfila == 2) {
				str += '<td style="border:none; background:transparent;"></td></tr>';
			}
			str += '</tbody> </table>';
			str += '</div>';
			str += '<div class="modal-footer">';
			str += '<button type="button" onClick="cerrarModalAdicionales()" class="btn btn-default" data-dismiss="modal">Eliminar lo Seleccionado</button>';
			str += '<button type="button" onClick="AgregarAdicionales()" data-dismiss="modal" class="btn btn-primary">Agregar Adicionales</button>';
			str += '</div>	';
			$('#pintarAdicionales').html(str);
			$('#addAdicionales').modal('show');
			marcadorAdicionales = 1;
	}
	else
	{
		$('#addAdicionales').modal('show');
	}
}

function cerrarModalAdicionales()
{
	marcadorAdicionales = 0;
	$('#pintarAdicionales input[type="checkbox"]').prop('checked', false);
	$('#pintarAdicionales td').removeClass('celda-activa').css('background-color', '');
	$('#addAdicionales').modal('hide');
}

function AgregarAdicionales()
{
	//OJOOOO VER COMO SE COMPORTA SI NO SE SELECCIONA NINGUNA PRODUCTO ADICIONAL
	var valida = ValidacionesDatosNoPizzas();
	if (valida != 1)
	{
		return;
	}
	agregarEncabezadoPedido();
	var tamanoPizza;
	var pizza;
	var otroProd;
	var cantidad;
	var especialidad1;
	var especial1;
	var especialidad2;
	var especial2;
	var codprod;
	var valorunitario = 0;
	var valortotal = 0;
	var observacion = '';
	var liquido = '';
	var idsabortipoliquido= 0;
	table = $('#grid-pedido').DataTable();
	var observacion = '';
	var excepcionPrecio = 0;
	var adiciones = '';
	var adicion = '';
	var idDetallePedido = 0;
	for(var i = 0; i < productos.length;i++)
	{
		var cadaProdu  = productos[i];
		if (cadaProdu.tipo == "ADICIONALES" )
		{
			if ($('input:checkbox[name='+'ADI'+cadaProdu.idproducto+']').is(':checked'))
			{
				pizza = '--';
				codprod = cadaProdu.idproducto;
				cantidad = 1;
				// Validamos si el producto maneja cantidades para cambiar el valor de cantidad
				if(cadaProdu.manejacantidad = "S")
				{
					cantidad = $('input:text[name='+'CADI'+cadaProdu.idproducto+']').val();
					if (!/^([0-9])*$/.test(cantidad))
					{
				    	cantidad = 1;
					}
					if (cantidad == "" || cantidad == null)
					{
						cantidad = 1;
					}
				}
				especialidad1 = '--';
				especial1 = '--';
				especialidad2 = '--';
				especial2 = '--';
				liquido = '--';
				valorunitario = cadaProdu.preciogeneral;
				valortotal= cadaProdu.preciogeneral * cantidad;
				totalpedido = totalpedido + valortotal; 
                totalpedidogeneral = totalpedidogeneral + valortotal; 
				otroProd = cadaProdu.idproducto+'-'+cadaProdu.nombre;
				adicion = '';
				adiciones = '';
				adicionarDetalleProducto(codprod,especialidad1,cantidad,especialidad2,valorunitario, valortotal,adicion, observacion,idsabortipoliquido,excepcionPrecio,pizza,otroProd,especial1,especial2,liquido,'S','S');
			}
		}
	}
	contadorItem = contadorItem + 1;
	$('#totalpedido').val(totalpedido);
	if ($("input:radio[name=requiereDevuelta]:checked").val() == "completo")
	{
		$("#valorpago").val(totalpedido);
	}
	$("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
	marcadorAdicionales = 0;
	$('#addAdicionales').modal('hide');
    validarDescuentoOferta();
}

function adicionarDetalleProducto(codprod,especialidad1,cantidad,especialidad2,valorunitario, valortotal,adicion, observacion,idsabortipoliquido,excepcionPrecio,pizza,otroProd,especial1,especial2,liquido, indDup, indAvanz)
{
	var idDetallePedido = 0;
	$.ajax({ 
	    		url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 + "&cantidad=" + cantidad +"&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adicion + "&observacion=" + observacion + "&idsabortipoliquido=" + idsabortipoliquido + "&idexcepcion=" + excepcionPrecio, 
	    		dataType: 'json', 
	    		async: false, 
	    		success: function(data){ 
					respuesta = data[0];
					idDetallePedido = respuesta.iddetallepedido;
				} 
			});
			var accion2;
			if (idDetallePedido > 0)
			{
				if(indDup == 'S')
				{
					accion2 = '<button type="button" class="btn btn-warning btn-xs" onclick="duplicarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-copy fa-2x"></i></button>';
				}else{
					accion2 = '';
				}
				table.row.add( {
					"iddetallepedido": idDetallePedido,
					"numitem": contadorItem,
					"pizza":       pizza,
					"otroprod":   otroProd,
					"cantidad":    cantidad,
					"especialidad1": especial1,
					"especialidad2": especial2,
					"liquido": liquido,
					"observacion": observacion,
					"adicion": '--',
					"valorunitario": valorunitario,
					"valortotal": valortotal,
					"accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')""><i class="fas fa-trash-alt fa-2x"></i></button>',
					"accion2": accion2
				} ).draw();
				if (indAvanz == 'S')
				{
					contadorItem = contadorItem + 1;
				}
			}else
			{
				alert("Se presentó error en la inserción del Detalle de Pedido");	
				return;
			}
}

function getAdicionProductos()
{
	
	if (marcadorAdiciones == 0)
	{
		var str = '<div class="modal-table-scroll">';
		var marcadorMitad = 0;
		var excepcionPrecio = $("#selectExcepcion option:selected").val();
		str += '<table class="table table-bordered">';
		if ($("input:radio[name=formapizza]:checked").val() == 'mitad')
		{
			var especialidad1 = $("input:radio[name=mitad1]:checked").attr('id');
			var especialidad2 = $("input:radio[name=mitad2]:checked").attr('id');
			if (((especialidad1 == undefined)||(especialidad2 == undefined))&&(excepcionPrecio == 'vacio'))
			{
				alert("Debe seleccionar ambas especialidades para poder definir las adiciones");
				return;
			}
			marcadorMitad = 1;
			str += '<thead><tr><td><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> MITAD 1: <span>'+ especialidad1 +'</span></div></td><td><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> MITAD 2: <span>' + especialidad2 +  '</span></div></td></tr></thead>';
		}
		else if ($("input:radio[name=formapizza]:checked").val() == 'entera')
		{
			
			var especialidad1 = $("input:radio[name=mitad1]:checked").attr('id');
			if ((especialidad1 == undefined) &&(excepcionPrecio == 'vacio'))
			{
				alert("Debe seleccionar primero la especialidad");
				return;
			}
			str += '<thead><tr><td colspan="2"><div class="adicion-header-badge"><i class="fas fa-pizza-slice"></i> PIZZA ENTERA: <span>' + especialidad1 +'</span></div></td></tr></thead>';
		} else
		{
			alert("Debe seleccionar primero entre mitad y mitad / entera");
			return;
		}
		var indfila =1;
		
	    str += '<tbody>';
		for(var i = 0; i < productos.length;i++){
				var cadaAdicion  = productos[i];
				var tamapizza = $("input:radio[name=tamanoPizza]:checked").val();
				
				if ((cadaAdicion.tipo == "ADICION") && (cadaAdicion.productoasociaadicion == tamapizza ))
				{
					if (marcadorMitad == 1)
					{
						str +='<tr> ';
						str +='<td onclick="cambiaColorCelda(this);" class="td-adicion-card"> ';
						str += '<div class="adicion-card-inner"> ';
						str += '<label class="adicion-card-label"><input type="checkbox"' + '  value="'+ cadaAdicion.idproducto + '-' + cadaAdicion.nombre +'" name="' +'mit1' + cadaAdicion.idproducto + '" onclick="revisarMarcacion(this)"> <span>' + cadaAdicion.nombre +'</span></label>';
						str += '<div class="adicion-card-portion"><select name="'+ 'c1' + cadaAdicion.idproducto +'" class="form-control select-porcion" onclick="event.stopPropagation();">';
						str += '<option selected value="0.5" id ="medio">0.5</option> <option value="1" id ="entero">1.0</option> </select></div>';
						str += '</div>';
						str += '</td>';
						str +='<td onclick="cambiaColorCelda(this);" class="td-adicion-card"> ';
						str += '<div class="adicion-card-inner"> ';
						str += '<label class="adicion-card-label"><input type="checkbox"' + '  value="'+ cadaAdicion.idproducto + '-' + cadaAdicion.nombre +'" name="' +'mit2' + cadaAdicion.idproducto + '" onclick="revisarMarcacion(this)"> <span>' + cadaAdicion.nombre +'</span></label>';
						str += '<div class="adicion-card-portion"><select name="'+ 'c2' + cadaAdicion.idproducto +'" class="form-control select-porcion" onclick="event.stopPropagation();">';
						str += '<option selected value="0.5" id ="medio">0.5</option> <option value="1" id ="entero">1.0</option> </select></div>';
						str += '</div>';
						str += '</td> </tr>';
					}
					else
					{
						if (indfila == 1)
						{
							str +='<tr> ';
							str +='<td onclick="cambiaColorCelda(this);" class="td-adicion-card"> ';
							str += '<div class="adicion-card-inner"> ';
							str += '<label class="adicion-card-label"><input type="checkbox"' + '  value="'+ cadaAdicion.idproducto + '-' + cadaAdicion.nombre +'" name="' +'mit1' + cadaAdicion.idproducto + '" onclick="revisarMarcacion(this)"> <span>' + cadaAdicion.nombre +'</span></label>';
							str += '<div class="adicion-card-portion"><select name="'+ 'c1' + cadaAdicion.idproducto +'" class="form-control select-porcion" onclick="event.stopPropagation();">';
							str += '<option value="0.5" id ="medio">0.5</option> <option selected value="1" id ="entero">1.0</option> </select></div>';
							str += '</div>';
							str += '</td>';
						}
						else
						{
							str +='<td onclick="cambiaColorCelda(this);" class="td-adicion-card"> ';
							str += '<div class="adicion-card-inner"> ';
							str += '<label class="adicion-card-label"><input type="checkbox"' + '  value="'+ cadaAdicion.idproducto + '-' + cadaAdicion.nombre +'" name="' +'mit1' +  cadaAdicion.idproducto + '" onclick="revisarMarcacion(this)"> <span>' + cadaAdicion.nombre +'</span></label>';
							str += '<div class="adicion-card-portion"><select name="'+ 'c1' + cadaAdicion.idproducto +'" class="form-control select-porcion" onclick="event.stopPropagation();">';
							str += '<option value="0.5" id ="medio">0.5</option> <option selected value="1" id ="1">1.0</option> </select></div>';
							str += '</div>';
							str += '</td> </tr>';
						}
						indfila = indfila +1;
						if(indfila ==3)
						{
							indfila = 1;
						}
					}
				}	
			}
			str += '</tbody> </table>';
			str += '</div>';
			str += '<div class="modal-footer">';
			str += '<button type="button" onClick="cerrarModalAdiciones()" class="btn btn-default" data-dismiss="modal">Eliminar lo Seleccionado</button>';
			str += '<button type="button" onClick="ocultarModalAdiciones()" data-dismiss="modal" class="btn btn-primary">Guardar Adiciones</button>';
			str += '</div>	';
			$('#pintarAdiciones').html(str);
			$('#addAdicion').modal('show');
			marcadorAdiciones = 1;
	}
	else
	{
		$('#addAdicion').modal('show');
	}
}

function cerrarModalAdiciones()
{
	marcadorAdiciones = 0;
	$('#addAdicion').modal('hide');
}

function cerrarModalUltimosPedidos()
{
	$('#ultimosPedidosCliente').modal('hide');
}

function ocultarModalAdiciones()
{
	$('#addAdicion').modal('hide');
}


function ReiniciarPedido()
{
	//Pedido nuevo, pregunta nueva.
	campanaPromoPreguntada = false;
	var resultado;
	$.confirm({
				'title'		: 'Confirmacion para Cancelar Pedido',
				'content'	: '<h4> <p style="color:#FF0000";> Desea confirmar la Cancelación del pedido? </p> </h4>',
				'autoClose': 'No|8000',
				'buttons'	: {
					'Si'	: {
						'class'	: 'blue',
						'action': function(){
							
							//Agregamos el ingreso de la clave del usuario para confirmar el logueo
							$.confirm({
							    title: 'Confirmar reinicio de Pedido',
							    content: '' +
							    '<form action="" class="formuConfirmarReinicio" id="formuConfirmarReinicio">' +
							    '<div class="form-group">' +
							    '<label>Ingrese Usuario</label>' +
							    '<input type="text" placeholder="Usuario" name="usuario" class="usuario form-control" required />' +
							    '<label>Ingrese Clave</label>' +
							    '<input type="password" placeholder="Clave" name="clave" class="clave form-control" required />' +
							    '</div>' +
							    '</form>',
							    buttons: {
							        formSubmit: {
							            text: 'Confirmar',
							            btnClass: 'btn-blue',
							            action: function () {
							                var usuario = this.$content.find('.usuario').val();
											var password = this.$content.find('.clave').val();
											$.ajax({ 
							    				url: server + 'GetIngresarAplicacion', 
							    				dataType: 'text',
							    				type: 'post', 
							    				data: {'txtUsuario' : usuario , 'txtPassword' : password }, 
							    				async: false, 
							    				success: function(data){ 
							    						resultado = data;
							    						if (resultado == 'OK')
														{
															if (idPedido != 0)
															{
																//Es porque ya hemos realizado la inserción de algún item por lo tanto consumimos servicio para eliminar lo agregado del pedido
									//Las redenciones se reversan ANTES de borrar el pedido. Despues de
									//EliminarPedidoSinConfirmar se limpia idPedido y ya no queda con
									//que ubicarlas. Este pedido nunca se finalizo, asi que no hubo
									//entrega y la devolucion es automatica, sin pasar por aprobacion.
									for (var iRev = 0; iRev < idsRedencionPedido.length; iRev++)
									{
										$.ajax({
											url: server + 'ReversarRedencionPedido?idredencion=' + idsRedencionPedido[iRev]
												+ '&puntos=0&motivo=' + encodeURIComponent('Pedido cancelado sin finalizar'),
											dataType: 'json',
											async: false,
											success: function(dataRev){
												if (dataRev.respuesta != 'OK')
												{
													alert('No se pudieron devolver los puntos redimidos. Avise a tecnologia. ' + (dataRev.detalle || ''));
												}
											},
											error: function(){
												alert('No hubo respuesta al devolver los puntos redimidos. Avise a tecnologia.');
											}
										});
									}
									idsRedencionPedido = [];
									puntosredimidos = 0;
																$.ajax({ 
												    				url: server + 'EliminarPedidoSinConfirmar?idpedido=' + idPedido , 
												    				dataType: 'json', 
												    				async: false, 
												    				success: function(data){
												    					var resul =  data[0];
												    					if (resul.respuesta == "true")
												    					{

												    					}
												    				},
																	error: function(){
																	    alert('Se produjo un error en la Eliminación del pedido');
																	 } 

																});
															}
																	//Limpieza de las variables y campos del formulario												
																	var strClr = "";
																	idPedido = 0;
																	memcode = 0;
																	idCliente = 0;
																	contadorItem = 1;
																    $('#otrosproductos').html(strClr);
																    $('#especialidades').html(strClr);
																    $('#pintarAdiciones').html(strClr);
																    //$('input:text[name=cantidad]').val('');
																    //Se reinician valores por defecto
																    $('input:radio[name=adicion]:nth(1)').attr('checked',true);
																    $('input:radio[name=tamanoPizza]').attr('checked',false);
																    $('input:radio[name=formapizza]').attr('checked',false);
																    $('input:radio[name=liquido]').attr('checked',false);
																    $('input:radio[name=requiereDevuelta]')[1].checked = true;
																    $('#valorpago').attr('disabled', false);
                                                                    $('#nodeseafidelizacion').attr('disabled', true);
																    $("#selectExcepcion").val('vacio');
																    $('#observacionDir').val('');
																    $('#observacion').val('');
																    //Adicional al clareo de todo el pedido
																    $("#NumPedido").val('');
																	$("#IdCliente").val('');
																	$("#estadopedido").val('');
																	$('#telefono').val('');
                                                                    $('#telcelular').val('');
                                                                    $('#email').val('');
                                                                    //La franja de fidelizacion hablaba del cliente anterior: se limpia con el.
                                                                    pintarAvisoFidelizacion('');
                                                                    $('#email').css("background-color","#FFFFFF");
                                                                    $('#clientesinidentificar').prop('checked', true);
                                                                    $('#emailfact').val('');
                                                                    $('#selectTipoPersona').val('');
                                                                    $('#identificacion').val('');
                                                                    $('#copiarEmail').prop('checked', false);
                                                                    $('#emailfact').attr('disabled', true);
                                                                    $('#selectTipoPersona').attr('disabled', true);
                                                                    $('#identificacion').attr('disabled', true);
                                                                    $('#politicadatos').prop('checked', false);
																	$('#nombres').val('');
																	$('#apellidos').val('');
                                                                    $("#fechanaci").val('');
																	$('#nombreCompania').val('');
															        $('#direccion').val('');
															        $('#zona').val('');
															        $('#observacionDir').val('');
															        $("#selectTiendas").val('');
															        $("#selectNomenclaturas").val('');
															        $('#numNomen').val("");
															        $('#numNomen2').val("");
															        $('#num3').val(""); "";
                                                                    zonaCliente = "";
															        $('#descDireccion').val("");
															        $("#selectMunicipio").val("");
															        //reiniciamos el arreglo de productos
															        productos = "";
															        $('#FormTamanoPizza').html('');
															        $('#otrosproductos').html('');
																    $('#especialidades').html('');
																    $('#pintarAdiciones').html('');

															        $("#selectformapago").val(1);
															        if ( $.fn.dataTable.isDataTable( '#grid-clientes' ) ) {
															    		table = $('#grid-clientes').DataTable();
															    		table.clear().draw();
															    	}

															    	if ( $.fn.dataTable.isDataTable( '#grid-pedido' ) ) {
															    		table = $('#grid-pedido').DataTable();
															    		table.clear().draw();
															    	}

                                                                    if ( $.fn.dataTable.isDataTable( '#grid-oferta' ) ) {
                                                                        table = $('#grid-oferta').DataTable();
                                                                        table.clear().draw();
                                                                    }
                                                                    descuentoPesos = 0;
                                                                    descuentoPorcentaje = 0;
                                                                    idOfertaClienteActual = 0;
                                                                    idExcepcionOferta = 0;

															    	$('input:radio[name=adicion]')[1].checked = true;
															    	totalpedido = 0;
                                                                    totalpuntospedido = 0;
                                                                    puntosredimidos = 0;
                                                                    idsRedencionPedido = [];
                                                                    totalpedidogeneral = 0;
                                                                    descuentoPedido = 0;
                                                                    motivoDescuento = "";
                                                                    $("#verDescuentoPedido").val('');
                                                                    $("#verMotivoDescuento").val('');
                                                                    distanciaTienda = 0;
															    	$("#totalpedido").val('0');
                                                                    $("#totalpuntos").val('0');
																	$("#valorpago").val('0');
																	$("#valordevolver").val('0');
                                                                    $("#selectTipoPedido").prop("selectedIndex", 0).val();
                                                                    recuperarFormasDePago();
																	marcadorAdiciones = 0;
																	marcardorProductoCon = 0;
																	marcardorProductoSin = 0;
																	marcadorAdicionales = 0;
																	marcadorGaseosas = 0;
                                                                    //En reiniciar pedido debemos de limpiar estas variables
                                                                    controlaCantidadIngredientes = "N";
                                                                    controlarEspecialidades = "N";
                                                                    idExcepcionSeleccionada = 0;
                                                                    cantidadIngredientes = 0;
                                                                    excepcionSeleccionada = null;
																	//Volvemos a habilitar el select de tienda
																	$('#selectTiendas').attr('disabled', false);
                                                                    $('#selectTipoPedido').attr('disabled', false);
                                                                    $('#selectHoraPedido').attr('disabled', false);
                                                                    $('#selectHoraPedido').val("AHORA");
																	$('#limpiar').attr('disabled', false);
																	$('#ultimospedidos').attr('disabled', true);
																	$('#transferircliente').attr('disabled', true);
																	$('#validaDir').prop('checked', true);
                                                                    //Se limpian las marcaciones de pedido en caso de que se tengan
                                                                    limpiarMarcaciones();
                                                                    obtenerTiendasBloqueadas();
                                                                    clarearMapa();
														}
														else
														{
															$.alert('No se elimino el pedido debido a que el usuario y clave es incorrecta');
														}
													} 
												});
							            }
							        },
							        cancel: function () {
							            //close
							        },
							    },
							    onContentReady: function () {
							        // bind to events
							        var jc = this;
							        this.$content.find('formuConfirmarReinicio').on('submit', function (e) {
							            // if the user submits the form by pressing enter in the field.
							            e.preventDefault();
							            jc.$$formSubmit.trigger('click'); // reference the button and click it
							        });
							    }
							});

							//Validamos que el logueo sea exitoso para eliminar el pedido
							
						}
					},
					'No'	: {
						'class'	: 'gray',
						'action': function(){

							$.alert('La acción de Reinicio de pedido fue cancelada');
						}	// Nothing to do in this case. You can as well omit the action property.
					}
				}
			});

}

function ConfirmarPedido()
{
    //Validamos que no se tengan pedidos
    validarTelefonoPedidos(telefono.value);
	//Antes de finalizar el pedido validamos que si estén correctas las marcaciones
    var validaMarcaciones = validarMarcaciones();
    if(validaMarcaciones == false)
    {
        $.alert('Una o unas de las marcaciones de pedido no tienen observación o tiene descuento y no tiene el motivo de descuento');
        return;
    }
    if(idPedido == 0 )
	{
		$.alert("Para confirmar el pedido debe tener por lo menos un item agregado");
		return;
	}
	if(dtpedido.data().count() == 0)
	{
		$.alert('Debe agregar por lo menos un item al pedido para poderlo finalizar');
		return;
	}
    //Un código promocional no se combina con promociones (salvo que su oferta lo permita). Se revisa
    //aquí porque la promoción se puede haber agregado después de aplicar el código.
    if(dtOferta.data().count() > 0 && !codigoPermiteElPedido(codigoPromocionAplicado))
    {
        return;
    }
    //En este punto vamos a realizar una revisión del descuento si es mayor al valor del pedido general
    var descuentoSobrante = 0;
    if(descuentoPedido > totalpedidogeneral)
    {
        descuentoSobrante = descuentoPedido - totalpedidogeneral;
        descuentoPesos = totalpedidogeneral;
        validarDescuentoOferta();
        if(descuentoSobrante > 0)
        {
            $.alert('El bono queda con un saldo pendiente de $' + descuentoSobrante);
        }
    }

    //Adicionamos una validacion para que el total del pedido sea mayor igual al descuento
    if(descuentoPedido > totalpedidogeneral)
    {
        $.alert('El descuento del pedido no puede ser mayor al total general del pedido.');
        return;
    }
    //Incluimos la validacion de si hay puntos para redimir y no se han redimido
    if(totalpuntospedido > 0)
    {
        if(totalpuntospedido > puntosredimidos)
        {
            $.alert('Debe redimir el total de los puntos del pedido.');
            return;
        }
    }

    //Incluimos mensaje para validación de factura electrónica
    if($("#totalpedido").val() > montoFactura)
    {
        $.alert('El pedido excelente el monto de 5 UVT es decir ' + montoFactura + " por lo tanto se deberá generar factura electrónica, si desea indicar los datos para esta generación, por favor crear la solicitud de factura luego de tomado el pedido.");
    }
    //Incluimos validacion de si es pedido o no empresarial
    if($("#totalpedido").val() > 200000)
    {
        //Realizamos inclusión para mostrar modal de agregar domicilio
        idPedidoEmpresarial = idPedido;
        $('#modalVentaEmpresarial').modal('show');    
    }
	//Campanas de promocion: si lo que lleva el pedido dispara una, se le
	//pregunta al cliente ANTES de finalizar.
	//
	//La pregunta abre un dialogo, que es asincrono, y todo lo que sigue en esta
	//funcion es sincrono. Por eso preguntarCampanaPromo() devuelve true cuando
	//alcanzo a abrir el dialogo y aqui se corta: el dialogo vuelve a llamar a
	//ConfirmarPedido() con la bandera puesta, y esa segunda vez pasa de largo.
	//
	//Va aqui y no mas arriba a proposito: ya pasaron todas las validaciones que
	//cortan el pedido, asi que no se le pregunta por una boleta a un cliente
	//cuyo pedido no se va a poder finalizar.
	if(preguntarCampanaPromo())
	{
		return;
	}

	var valordevolver =  $("#valordevolver").val();
	if(valordevolver >= 0)
	{  
		// Se realiza llamado de servicio en sistema contact con el fin de obtener el tiempo actual de la tienda
		var tiempopedido;
		var idtien = $("#selectTiendas option:selected").attr('id');
		$.ajax({ 
			url: server + 'CRUDTiempoPedido?idoperacion=3&idtienda=' + idtien + '&canal=CALL_CENTER', 
			dataType: 'json',
			type: 'get', 
			async: false, 
			success: function(data2){
				tiempopedido = data2.tiempopedido;			    
			} 
		});
		if (tiempopedido == '' || tiempopedido == null || tiempopedido == undefined || tiempopedido == 0)
		{
			tiempopedido = 'No hay tiempo definido para la tienda';
		}
		var selMunicipio = $("#selectMunicipio").val();
		var dir = formarDireccionEstructurada(true);
		var programado = $("#selectHoraPedido option:selected").val();
		var infoReemplazoPago = window.ReemplazoPagoVirtualLegacy
			? ReemplazoPagoVirtualLegacy.verificarAntesDeConfirmar(totalpedido)
			: { bloqueado: false, activo: false, idPedidoOrigen: 0, motivo: "" };
		if (infoReemplazoPago.bloqueado)
		{
			return;
		}
		var confirmandoPedido = false;
        $.confirm({
				'title'		: 'Confirmacion de Creación de Pedido',
				'content'	: 'Desea confirmar el Pedido Número ' + idPedido + '<br> El Pedido pasará a estado  Finalizado?'+
				'Con la siguiente información: <br>' +
				'CLIENTE: ' + $('#nombres').val() + ' ' + $('#apellidos').val() + '<br>' +
				'DIRECCION ' +  dir + '<br>' +
				'TOTAL PEDIDO ' + ($("#totalpedido").val()) + '<br>' +
                'DESCUENTO DEL PEDIDO: ' + (descuentoPedido) + '<br>' +
				'CAMBIO ' + ($("#valorpago").val() - $("#totalpedido").val() ) + '<br>' +
				'TIENDA DEL PEDIDO ' +  '<h1>' + $("#selectTiendas").val().toUpperCase() + '</h1> <br>' +
				'<h5> Tiempo Aproximado Pedido :  ' + tiempopedido  + ' Minutos. <br> Pedido Para: ' + programado + ' </h5>',
				'type': 'dark',
   				'typeAnimated': true,
				'buttons'	: {
					'Si'	: {
						'class'	: 'blue',
						'action': function(){
							if (confirmandoPedido || !idPedido || idPedido <= 0) {
								return;
							}
							confirmandoPedido = true;
							//Antes de confirmar pedido se realiza actualización cliente
							var tempTienda =  $("#selectTiendas option:selected").val();
							var tempMunicipio = $("#selectMunicipio option:selected").val();
							var idClienteTemporal;
							var nombresEncode = encodeURIComponent(nombres.value);
							var apellidosEncode = encodeURIComponent(apellidos.value);
                            var fechanaci = $("#fechanaci").val();
							var nombreCompaniaEncode = encodeURIComponent(nombreCompania.value);;
							var direccionEncode;
							var validaDir = 'S';
							if($('#validaDir').is(':checked'))
							{
								direccionEncode = encodeURIComponent(formarDireccionEstructurada(false));
							}else
							{
								validaDir = 'N';
								direccionEncode = encodeURIComponent(direccion.value);
							}
							var zonaEncode = encodeURIComponent(zona.value); 
							var observacionDirEncode = encodeURIComponent(observacionDir.value);
							var nomenclatura = limpiarValorFormulario($("#selectNomenclaturas option:selected").attr('id'));
							var numNomenclatura1 = encodeURIComponent(limpiarTextoDireccion($("#numNomen").val()));
							var numNomenclatura2 = encodeURIComponent(limpiarTextoDireccion($("#numNomen2").val()));
							var num3 = encodeURIComponent(limpiarTextoDireccion($("#num3").val()));
							var telCelular = ($("#telcelular").val() || $("#telefono").val() || "").trim();
							$("#telefono").val(telCelular);
                            var email = $("#email").val();
                            var politicaDatos = "N";
                            if($('#politicadatos').is(':checked'))
                            {
                                politicaDatos = "S";
                            }
                            //Procesamos los datos de Facturación
                            var clienteSinIden = "N";
                            var emailFact = "";
                            var idTipoPersona = 0;
                            var identificacion = "";
                            if($('#clientesinidentificar').is(':checked'))
                            {
                                clienteSinIden = "S";
                            }
                            if(clienteSinIden == "N")
                            {
                                emailFact = $("#emailfact").val();
                                idTipoPersona = $("#selectTipoPersona option:selected").val();
                                identificacion = $("#identificacion").val();
                            }
                                                //En la confirmación del pedido deberemos de hacer la validación del telefono celular para enviarlo
							$.ajax({ 
					    				url: server + 'ActualizarCliente?telefono=' + telefono.value + "&nombres=" + nombresEncode + "&apellidos=" + apellidosEncode + "&nombreCompania=" + nombreCompaniaEncode +  "&direccion="  + direccionEncode  + "&tienda=" + tempTienda +  "&zona=" + zonaEncode + "&observacion=" + observacionDirEncode + "&municipio=" + tempMunicipio + "&longitud=" + longitud + "&latitud=" + latitud + "&distanciatienda=" + distanciaTienda + "&memcode=" + memcode + "&idcliente=" + idCliente + "&idnomenclatura=" + nomenclatura + "&numnomenclatura1=" + numNomenclatura1 + "&numnomenclatura2=" + numNomenclatura2 +  "&num3=" + num3 + "&telefonocelular=" + telCelular + "&email=" + email + "&politicadatos=" + politicaDatos + "&fechanacimiento=" + fechanaci + "&clientesiniden=" + clienteSinIden + "&emailfact=" + emailFact + "&idtipopersona=" + idTipoPersona + "&identificacion=" + identificacion, 
					    				dataType: 'json', 
					    				async: false, 
					    				success: function(data){ 
											idClienteTemporal = data;
										} 
							});
							//finalizar actualizar cliente
							var resultado;
							var idformapago =  $("#selectformapago").val();
							var valorformapago =  $("#valorpago").val();
                            //Tendremos un indicador que nos dirá si la forma del pago es virtual
                            var pagoEsVirtual = false;
                            //Incluimos validación de procesar marcaciones solo si se es administrador, sino no aplicaría
                            procesarMarcaciones(idPedido);
							var aplicaDomiTerce = false;
							$.ajax({ 
		    				url: server + 'FinalizarPedido?idpedido=' + idPedido + "&idformapago=" + idformapago + "&valortotal=" + totalpedido + "&valorformapago=" + valorformapago + "&idcliente=" + idCliente + "&insertado=" + insertado + "&tiempopedido=" + tiempopedido +"&validadir=" + validaDir + "&descuento=" + descuentoPedido + "&motivodescuento=" + motivoDescuento + "&programado=" + programado + (infoReemplazoPago && infoReemplazoPago.activo ? "&idpedidoorigen=" + infoReemplazoPago.idPedidoOrigen + "&motivoreemplazo=" + encodeURIComponent(infoReemplazoPago.motivo) : ""), 
		    				dataType: 'json', 
		    				async: false, 
		    				success: function(data){
		    						//En este punto realizamos la inserción de los marcadores
                                    resultado = data[0];
                                    if (resultado && resultado.bloqueado)
                                    {
                                        alert(resultado.mensaje || "No fue posible finalizar el pedido.");
                                        confirmandoPedido = false;
                                        return;
                                    }
									var resJSON = JSON.stringify(resultado);
									var urlTienda = resultado.url;
									if(pilotoDomicilioTercerizado == "S")
									{
										//Se realiza modificación para hacer validación de DOMICILIOS TERCERIZADO
										$.ajax({
										    url: server + 'ConsultarAplicabilidadDeUnPedidoRAPPICARGO?idpedido=' + idPedido,
										    dataType: 'json',
										    async: false,
										    success: function(dataTerce) {								
	
												if (dataTerce.resultado) {
													
													var esPagoVirtual =
													    Number(dataTerce.idformapago) === 4 ||
													    (
													        dataTerce.formapago &&
													        dataTerce.formapago.trim().toLowerCase() === "pago virtual"
													    );
	
													var pagoConfirmado = !!(
														    dataTerce.fechapagovirtual &&
														    dataTerce.fechapagovirtual.toString().trim() !== ""
														);
	
													if (esPagoVirtual && !pagoConfirmado) {
	
													    aplicaDomiTerce = true;
	
													    Swal.fire({
													        icon: 'info',
													        title: 'Pedido pendiente de pago',
													        html: `
													            <div style="
													                margin-top:10px;
													                text-align:left;
													                font-size:15px;">
	
													                Este pedido <b>cumple las condiciones para Domicilio Tercerizado</b>,
													                pero su forma de pago es <b>Pago Virtual</b> y el pago aún no ha sido confirmado.
	
													                <br><br>
	
													                <b>Una vez se confirme el pago, el pedido podrá enviarse a Rappi Cargo.</b>
	
													            </div>
													        `,
													        confirmButtonText: 'Entendido',
													        confirmButtonColor: '#2563eb'
													    });
	
													    return;
													}
	
												    var esAdvertencia = !dataTerce.validacionDistancia;
	
												    var icono = esAdvertencia ? "warning" : "info";
												    var colorBoton = esAdvertencia ? "#f59e0b" : "#2563eb";
	
												    var htmlMensaje = "";
	
												    if (esAdvertencia) {
	
												        htmlMensaje = `
												            <div style="
												                margin-top:10px;
												                padding:12px;
												                border-left:5px solid #f59e0b;
												                background:#fff8e1;
												                color:#8a5700;
												                border-radius:4px;
												                text-align:left;
												                font-size:15px;">
	
												                <i class="fa fa-exclamation-triangle"></i>
												                <b> Advertencia</b>
	
												                <br><br>
	
												                ${dataTerce.mensaje}
	
												                <br><br>
	
												                <b>Antes de continuar, verifica esta condición con el cliente.</b>
	
												            </div>
												        `;
	
												    } else {
	
												        htmlMensaje = `
												            <div style="
												                margin-top:10px;
												                text-align:left;
												                font-size:15px;">
	
												                ${dataTerce.mensaje}
	
												            </div>
												        `;
	
												    }
	
												    Swal.fire({
												        icon: icono,
												        title: 'Pedido apto para Domicilio Tercerizado',
												        html: htmlMensaje,
												        confirmButtonText: 'Entendido',
												        confirmButtonColor: colorBoton
												    });
	
												    aplicaDomiTerce = true;
												} else if (dataTerce.bloqueadoPorMarca) {

													//El cliente fue marcado como que NO desea Rappi Cargo: se le dice a quien toma el pedido
													Swal.fire({
													    icon: 'info',
													    title: 'Cliente marcado: no se envía por Rappi Cargo',
													    html: '<div style="text-align:left;font-size:15px;line-height:1.5">' +
													          String(dataTerce.mensaje || '').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;') +
													          '<br><br><b>El pedido sigue con el domicilio normal de la tienda.</b></div>',
													    confirmButtonText: 'Entendido',
													    confirmButtonColor: '#2563eb'
													});

												} else {

										            console.log(dataTerce.mensaje || 'El pedido no aplica para Rappi Cargo por filtros base.');

										        }
										    },
										    error: function(dataErrorTerce) {
	
										        Swal.fire({
										            icon: 'error',
										            title: 'Error',
										            text: 'Se produjo un error validando Domicilios Tercerizados.',
										            confirmButtonText: 'Entendido'
										        });
	
										        console.log(dataErrorTerce);
										    }
										});
									}
                                    //En este punto realizaremos la verficación para consumir el servicio de creación de link de pagos
                                    //Se realizaría una vez se insertó el pedido en el contact center
                                    for(var i = 0; i < formas.length;i++)
                                    {
                                        var cadaForma  = formas[i];
                                        if(idformapago == cadaForma.idformapago)
                                        {
                                            if(cadaForma.virtual == 'S')
                                            {
                                                if (resultado && resultado.pagoVirtualReemplazado)
                                                {
                                                    pagoEsVirtual = false;
                                                }
                                                else
                                                {
                                                    pagoEsVirtual = true;
                                                    //El link lo crea el SERVIDOR (RecrearLinkPagoWompi): la clave privada de Wompi ya no sale al navegador
                                                    //y el monto se lee de la base, no de la reja de la pantalla.
                                                    $.ajax({
                                                            url: server + 'RecrearLinkPagoWompi?idpedido=' + idPedido,
                                                            dataType: 'json',
                                                            type: 'get',
                                                            async: false,
                                                            success: function(dataRec){
                                                                if(dataRec.resultado != 'OK')
                                                                {
                                                                    alert('No se pudo crear el link de pago del pedido ' + idPedido + ': ' + dataRec.mensaje + ' Puede recrearlo desde la consulta del pedido.');
                                                                }
                                                            },
                                                            error: function(dataLinkError){
                                                                alert('SE PRODUJO UN ERROR creando el link de pago del pedido ' + idPedido);
                                                                console.log(dataLinkError);
                                                            }
                                                    });
                                                }
                                            }
                                        }
                                    }
									//Mandamos todos los párametros para la inserción de la tienda
									//Ejecutamos el servicio para insertar en Pixel

									//OJO CAMBIOS PARA EL SERVICIO CON LOS PARÁMETROS Y NO SERÁ AJAX SINO JSON ES DECIR ASINCRONO
                                    //Si el pago no es virtual, el pedido se envia inmediatamente
                                    if(!pagoEsVirtual && !aplicaDomiTerce)
                                    {
    									//La URL de la tienda puede venir vacia: obtenerTiendaPedido devuelve una Tienda en
    									//blanco cuando no encuentra el pedido, y entonces esto armaba
    									//"undefinedFinalizarPedidoPixel", daba 404 y el pedido NO llegaba a la tienda sin
    									//que nadie se enterara. Mejor no enviar y decirlo.
    									if (!urlTienda) {
    										alert('No se pudo enviar el pedido a la tienda: el sistema no devolvio la direccion de la tienda.\n\nEl pedido NO quedo enviado. Avise a tecnologia.');
    										return;
    									}
$.ajax({ 
    							    				url: urlTienda + 'FinalizarPedidoPixel' , 
    							    				dataType: 'json', 
    							    				type: 'post', 
    	    										data: {'datos' : resJSON }, 
    							    				async: false, 
    							    				error: function(){
    							    					//Antes esta llamada no tenia manejo de error: si la tienda estaba apagada o sin
    							    					//red, la pantalla se quedaba callada y el pedido no llegaba.
    							    					alert('No se pudo enviar el pedido a la tienda.\n\nEl pedido NO quedo enviado: confirme con la tienda antes de reintentar.');
    							    				},
    							    			success: function(data1){ 
    												var resPedPixel = data1[0];
    												if(resPedPixel.numerofactura > 0)
    						    					{
                                                        //Revisamos si hay código promocional para marcarlo como utilizado
                                                        if(idOfertaClienteActual != 0)
                                                        {
                                                            $.getJSON(server + 'GetUsarCodigoPromocional?idofertacliente='+ idOfertaClienteActual + "&descuentosobrante=" + descuentoSobrante + "&descuento=" + descuentoPedido , function(data2){

                                                            });
                                                        }
    						    						//Debemos de insertar el número de pedido Pixel y cambiamos el estado del pedido a enviado
    						    						$.getJSON(server + 'ActualizarNumeroPedidoPixel?idpedido=' + resPedPixel.idpedido + '&numpedidopixel=' + resPedPixel.numerofactura +  '&creacliente=' + resPedPixel.creacliente +  '&membercode=' + resPedPixel.membercode + '&idcliente=' + resPedPixel.idcliente, function(data2){

    						    						});
    						    					}
    						    					else if(resPedPixel.numerofactura == -1)
    						    					{
    						    						$.alert('No se ha iniciado el día de facturación en la tienda ' + tempTienda + ', por favor comuniquese con la misma, el pedido en cuestión no fue enviado' );
    						    					}
    												
    											} 
    									});
                                    }else{

                                        //La idea es actualizar el estado del pedido pixel para ponerlo en un estado 2 que significa PENDIENTE PAGO VIRTUAL, esto realmente se hara en el método que actualizó el idlink en el pedido en la parte
                                        //superior cuando se realizo la generación del idlink
                                    }
                                    if (resultado && resultado.pagoVirtualReemplazado && resultado.idPedidoOrigen)
                                    {
                                        $.alert("Pago Virtual heredado del pedido #" + resultado.idPedidoOrigen + (resultado.tiendaOrigenReemplazo ? " (" + resultado.tiendaOrigenReemplazo + ")" : "") + ". El pedido se envió directo a la tienda sin generar nuevo link. Recuerde verificar/anular el pedido origen en la tienda equivocada.");
                                    }
                                    if (window.ReemplazoPagoVirtualLegacy) { ReemplazoPagoVirtualLegacy.toggle(false); }
									var strClr = "";
									idPedido = 0;
									memcode = 0;
									idCliente = 0;
									contadorItem = 1;
								    $('#otrosproductos').html(strClr);
								    $('#especialidades').html(strClr);
								    $('#pintarAdiciones').html(strClr);
								    //$('input:text[name=cantidad]').val('');
								    //Se reinician valores por defecto
								    $('input:radio[name=adicion]:nth(1)').attr('checked',true);
								    $('input:radio[name=tamanoPizza]').attr('checked',false);
								    $('input:radio[name=formapizza]').attr('checked',false);
								    $('input:radio[name=liquido]').attr('checked',false);
								    $('input:radio[name=requiereDevuelta]')[1].checked = true;
								    $('#valorpago').attr('disabled', false);
                                    $('#nodeseafidelizacion').attr('disabled', true);
								    $("#selectExcepcion").val('vacio');
								    $('#observacionDir').val('');
								    $('#observacion').val('');
								    //Adicional al clareo de todo el pedido
								    $("#NumPedido").val('');
									$("#IdCliente").val('');
									$("#estadopedido").val('');
									$('#telefono').val('');
                                    $('#telcelular').val('');
                                    $('#email').val('');
                                    //La franja de fidelizacion hablaba del cliente anterior: se limpia con el.
                                    pintarAvisoFidelizacion('');
                                    $('#email').css("background-color","#FFFFFF");
                                    $('#clientesinidentificar').prop('checked', true);
                                    $('#emailfact').val('');
                                    $('#selectTipoPersona').val('');
                                    $('#identificacion').val('');
                                    $('#emailfact').attr('disabled', true);
                                    $('#selectTipoPersona').attr('disabled', true);
                                    $('#identificacion').attr('disabled', true);
                                    $('#copiarEmail').prop('checked', false);
                                    $('#politicadatos').prop('checked', false);
									$('#nombres').val('');
									$('#apellidos').val('');
                                    $("#fechanaci").val('');
									$('#nombreCompania').val('');
							        $('#direccion').val('');
							        $('#zona').val('');
							        $('#observacionDir').val('');
							        $("#selectTiendas").val('');
							        $("#selectNomenclaturas").val('');
							        $('#numNomen').val("");
							        $('#numNomen2').val("");
							        $('#num3').val("");
                                    zonaCliente = "";
							        $('#descDireccion').val("");
							        $("#selectMunicipio").val("");
							        //reiniciamos el arreglo de productos
							        productos = "";
							        $('#FormTamanoPizza').html('');
							        $('#otrosproductos').html('');
								    $('#especialidades').html('');
								    $('#pintarAdiciones').html('');

							        $("#selectformapago").val(1);
							          if ( $.fn.dataTable.isDataTable( '#grid-clientes' ) ) {
							    		table = $('#grid-clientes').DataTable();
							    		table.clear().draw();
							    	}

							    	if ( $.fn.dataTable.isDataTable( '#grid-pedido' ) ) {
							    		table = $('#grid-pedido').DataTable();
							    		table.clear().draw();
							    	}

                                    if ( $.fn.dataTable.isDataTable( '#grid-oferta' ) ) {
                                        table = $('#grid-oferta').DataTable();
                                        table.clear().draw();
                                    }
                                    descuentoPesos = 0;
                                    descuentoPorcentaje = 0;
                                    idOfertaClienteActual = 0;
                                    idExcepcionOferta = 0;
							    	$('input:radio[name=adicion]')[1].checked = true;
							    	totalpedido = 0;
                                    totalpuntospedido = 0;
                                    puntosredimidos = 0;
                                    idsRedencionPedido = [];
                                    totalpedidogeneral = 0;
                                    descuentoPedido = 0;
                                    motivoDescuento = "";
                                    $("#verDescuentoPedido").val('');
                                    $("#verMotivoDescuento").val('');
                                    distanciaTienda = 0;
							    	$("#totalpedido").val('0');
                                    $("#totalpuntos").val('0');
									$("#valorpago").val('0');
									$("#valordevolver").val('0');
                                    $("#selectTipoPedido").prop("selectedIndex", 0).val();
                                    recuperarFormasDePago();
									//Volvemos a habilitar el select de tienda
									$('#selectTiendas').attr('disabled', false);
                                    $('#selectTipoPedido').attr('disabled', false);
                                    $('#selectHoraPedido').attr('disabled', false);
                                    $('#selectHoraPedido').val("AHORA");
									$('#limpiar').attr('disabled', false);
									$('#validaDir').prop('checked', true);
									$('#ultimospedidos').attr('disabled', true);
                                    limpiarMarcaciones();
                                    obtenerTiendasBloqueadas();
                                    clarearMapa();
								},
								error: function(){
								    alert('Se produjo un error en la inserción del Pedido, favor revisar logs y reintentar');
								 } 

							});
							


						}
					},
					'No'	: {
						'class'	: 'gray',
						'action': function(){}	// Nothing to do in this case. You can as well omit the action property.
					}
				}
			});

    }
    else
    {
    	alert("El valor de pago debe ser mínimo el valor total");
    }

    
}

function ValidacionesDatosNoPizzas()
{
	//validamos campo de telefono celular
	var tele = ($("#telcelular").val() || $("#telefono").val() || "").trim();
	$("#telefono").val(tele);
	$("#telcelular").val(tele);
	if (tele == '' || tele == null)
	{
		alert ('Debe ingresar un teléfono celular para el cliente');
		return;
	}


	if (!/^([0-9])*$/.test(tele))
	{
      alert("El valor " + tele + " no es un número");
      return;
	}

	//validamos campo Nombres
	var nomb = nombres.value;
	if (nomb == '' || nomb == null)
	{
		alert ('Debe ingresar los nombres del Cliente');
		return;
	}

    //Definimos como es la validación de la dirección
    var idTipPed = $("#selectTipoPedido option:selected").attr('id');
    var validaDireccion= "";
    for(var i = 0; i < tiposPedido.length;i++)
    {
        var cadaId = tiposPedido[i].idtipopedido;
        if(idTipPed == cadaId)
        {
            validaDireccion = tiposPedido[i].validadir;
            break;
        }
    }
    //Revisamos si se valida dirección
    if(validaDireccion == 'S')
    {
        //validamos campo Direccion
        var dir = direccion.value;
        //if (dir == '' || dir == null)
        //{
        //  alert ('Debe ingresar la dirección del cliente');
        //  return;
        //}
		var nomenclatura = limpiarTextoDireccion($("#selectNomenclaturas option:selected").val());
		var numNomen1 = limpiarTextoDireccion($("#numNomen").val());
		var numNomen2 = limpiarTextoDireccion($("#numNomen2").val());
		var num3 = limpiarTextoDireccion($("#num3").val());
        if($('#validaDir').is(':checked'))
        {
            if (nomenclatura == '' || nomenclatura == null || numNomen1== '' || numNomen1 == null || numNomen1 == 'null' || numNomen2== '' || numNomen2 == null || numNomen2  == 'null' || num3== '' || num3 == null || num3 == 'null')
            {
                alert ('Faltan datos de la dirección, por favor completelos');
                return;
            }
        }
        else
        {
            if (dir == '' || dir == null)
            {
                alert ('Aunque tiene definido no validar dirección, debe por lo menos ingresar la indicación del sitio');
                return;
            }
        }
        var muni = $("#selectMunicipio option:selected").val();
        if (muni == '' || muni == null|| muni == undefined)
        {
            alert ('Debe ingresar el Municipio del Cliente');
            return;
        }
    }
	
	var tien = $("#selectTiendas option:selected").val();
	if (tien == '' || tien == null || tien == undefined)
	{
		alert ('Debe ingresar la tienda del pedido');
		return;
	}
    //Agregamos validación para los datos de factura electrónica
    if(!$('#clientesinidentificar').is(':checked'))
    {
        var emailFact = $("#emailfact").val();
        var identificacion = $("#identificacion").val();
        var nombreCompania = $("#nombreCompania").val();
        var idTipoPersona = $("#selectTipoPersona option:selected").val()
        if(idTipoPersona == '' || idTipoPersona == null)
        {
            idTipoPersona = 0;
        }
        if(emailFact == '' || identificacion == '' || nombreCompania == '' || idTipoPersona  == 0 )
        {
            alert ('Recuerda que cuando se solicita facturación los campos correo facturación, identificación, tipo de persona y nombre Compañia son obligatorios.');
            return;
        }
        if (!/^([0-9])*$/.test($("#identificacion").val()))
        {
          alert("El valor " + $("#identificacion").val() + " tiene caracteres que no son digitos.");
          return;
        }
        if(idTipoPersona == 1)
        {
            var lngIden = $("#identificacion").val().length;
            if(lngIden != 9)
            {
                $.alert("Ten Cuidado!! la identificación " + $("#identificacion").val() + " es de tipo PERSONA JURÍDICA y no tiene 9 carácteres, puedes continuar si lo deseas.");
            }
        }
    }
	return(1);
}

function ValidacionesDatos()
{
	//validamos campo de telefono celular
	var tele = ($("#telcelular").val() || $("#telefono").val() || "").trim();
	$("#telefono").val(tele);
	$("#telcelular").val(tele);
	if (tele == '' || tele == null)
	{
		alert ('Debe ingresar un teléfono celular para el cliente');
		return;
	}


	if (!/^([0-9])*$/.test(tele))
	{
      alert("El valor " + tele + " no es un número");
      return;
	}

	//validamos campo Nombres
	var nomb = nombres.value;
	if (nomb == '' || nomb == null)
	{
		alert ('Debe ingresar los nombres del Cliente');
		return;
	}
    //Definimos como es la validación de la dirección
    var idTipPed = $("#selectTipoPedido option:selected").attr('id');
    var validaDireccion= "";
    for(var i = 0; i < tiposPedido.length;i++)
    {
        var cadaId = tiposPedido[i].idtipopedido;
        if(idTipPed == cadaId)
        {
            validaDireccion = tiposPedido[i].validadir;
            break;
        }
    }
    //Revisamos si se valida dirección
    if(validaDireccion == 'S')
    {
            //validamos campo Direccion
        var dir = direccion.value;
        //if (dir == '' || dir == null)
        //{
        //  alert ('Debe ingresar la dirección del cliente');
        //  return;
        //}
		var nomenclatura = limpiarTextoDireccion($("#selectNomenclaturas option:selected").val());
		var numNomen1 = limpiarTextoDireccion($("#numNomen").val());
		var numNomen2 = limpiarTextoDireccion($("#numNomen2").val());
		var num3 = limpiarTextoDireccion($("#num3").val());
        if($('#validaDir').is(':checked'))
        {
            if (nomenclatura == '' || nomenclatura == null || numNomen1== '' || numNomen1 == null || numNomen1 == 'null' || numNomen2== '' || numNomen2 == null || numNomen2  == 'null' || num3== '' || num3 == null || num3 == 'null')
            {
                alert ('Faltan datos de la dirección, por favor completarlos');
                return;
            }
        }
        else
        {
            if (dir == '' || dir == null)
            {
                alert ('Aunque tiene definido no validar dirección, debe por lo menos ingresar la indicación del sitio');
                return;
            }
        }
        var muni = $("#selectMunicipio option:selected").val();
        if (muni == '' || muni == null|| muni == undefined)
        {
            alert ('Debe ingresar el Municipio del Cliente');
            return;
        }
    }


	
	var tien = $("#selectTiendas option:selected").val();
	if (tien == '' || tien == null || tien == undefined)
	{
		alert ('Debe ingresar la tienda del pedido');
		return;
	}
    //Agregamos validación para los datos de factura electrónica
    if(!$('#clientesinidentificar').is(':checked'))
    {
        var emailFact = $("#emailfact").val();
        var identificacion = $("#identificacion").val();
        var nombreCompania = $("#nombreCompania").val();
        var idTipoPersona = $("#selectTipoPersona option:selected").val()
        if(idTipoPersona == '' || idTipoPersona == null)
        {
            idTipoPersona = 0;
        }
        if(emailFact == '' || identificacion == '' || nombreCompania == '' || idTipoPersona  == 0 )
        {
            alert ('Recuerda que cuando se solicita facturación los campos correo facturación, identificación, tipo de persona y nombre Compañia son obligatorios.');
            return;
        }
        if (!/^([0-9])*$/.test($("#identificacion").val()))
        {
          alert("El valor " + $("#identificacion").val() + " tiene caracteres que no son digitos.");
          return;
        }
        if(idTipoPersona == 1)
        {
            var lngIden = $("#identificacion").val().length;
            if(lngIden != 9)
            {
                $.alert("Ten Cuidado!! la identificación " + $("#identificacion").val() + " es de tipo PERSONA JURÍDICA y no tiene 9 carácteres, puedes continuar si lo deseas.");
            }
        }
    }
	
	var tamapizza = $("input:radio[name=tamanoPizza]:checked").val();
	if (tamapizza == '' || tamapizza == null)
	{
		alert ('Debe seleccionar entre Pizza u otros productos');
		return;
	}
	//Realizamos validaciones del CON en caso de controlacantidadingredientes
	if(controlaCantidadIngredientes == 'S')
	{
		var cantidadConMitad1 = 0;
		var cantidadConMitad2 = 0;
		for(var i = 0; i < productos.length;i++)
		{
			var cadaProdu  = productos[i];
			if (cadaProdu.tipo == "MODIFICADOR CON")
			{
				if ($("input:radio[name=formapizza]:checked").val() == 'mitad')
				{
					if ($('input:checkbox[name='+'mitmodcon1'+cadaProdu.idproducto+']').is(':checked'))
					{
						cantidadConMitad1 = cantidadConMitad1 + 1;
					}

					if ($('input:checkbox[name='+'mitmodcon2'+cadaProdu.idproducto+']').is(':checked'))
					{
						cantidadConMitad2 = cantidadConMitad2 + 1;
					}
				}
				else
				{
					if ($('input:checkbox[name='+'mitmodcon1'+cadaProdu.idproducto+']').is(':checked'))
					{
						cantidadConMitad1 = cantidadConMitad1 + 1;
					}	
				}
			}
		}
		if ($("input:radio[name=formapizza]:checked").val() == 'mitad')
		{
			if((cantidadConMitad1 > cantidadIngredientes) || (cantidadConMitad2 > cantidadIngredientes))
			{
				alert("La excepción de precio es de " + cantidadIngredientes  + " ingredientes, y se están agregando " + cantidadConMitad1 + " ingredientes en la mitad 1 y " + cantidadConMitad2 + " ingredientes en la mitad 2, FAVOR CORREGIR");
				return;
			}
			if((cantidadConMitad1 == 0)||(cantidadConMitad2 == 0))
			{
				alert("La pizza es con control de ingredientes y al menos una de las dos mitades no tiene ingredientes");
				return;
			}
		}else
		{
			if((cantidadConMitad1 > cantidadIngredientes))
			{
				alert("La excepción de precio es de " + cantidadIngredientes  + " ingredientes, y se están agregando " + cantidadConMitad1 + " ingredientes,  FAVOR CORREGIR");
				return;
			}
			if(cantidadConMitad1 == 0)
			{
				alert("La pizza es con control de ingredientes no tiene ingredientes seleccionados");
				return;
			}
		}

	}

	if (tamapizza == 'otros'){
		var otros = $("input:radio[name=otros]:checked").val();
		if (otros == '' || otros == null || otros == undefined)
		{
			alert ('Usted seleccionó otros productos, por favor seleccione un producto de la categoría otros productos');
			return;	
		}
	}else{

		if ($("input:radio[name=formapizza]:checked").val() == 'mitad'){
			var especial1 =  $("input:radio[name=mitad1]:checked").val();
			if ((especial1 == '' || especial1 == null || especial1 == undefined) && (controlaCantidadIngredientes == 'N'))
			{
				alert ('Usted seleccionó Pizza mitad/mitad, por favor seleccione el sabor de la primera mitad');
				return;	
			}
			var especial2 =  $("input:radio[name=mitad2]:checked").val();
			if ((especial2 == '' || especial2 == null || especial2 == undefined) && (controlaCantidadIngredientes == 'N'))
			{
				alert ('Usted seleccionó Pizza mitad/mitad, por favor seleccione el sabor de la segunda mitad');
				return;	
			}
		}else if ($("input:radio[name=formapizza]:checked").val() == 'entera'){
		
			var especial1 =  $("input:radio[name=mitad1]:checked").val();
			if ((especial1 == '' || especial1 == null || especial1 == undefined) && (controlaCantidadIngredientes == 'N'))
			{
				alert ('Usted seleccionó Pizza de un solo sabor, por favor seleccione el sabor de la Pizza');
				return;	
			}
		}else if ($("input:radio[name=formapizza]:checked").val() == '' || $("input:radio[name=formapizza]:checked").val() ==  null || $("input:radio[name=formapizza]:checked").val() == undefined )
		{
			alert ('Debe seleccionar entre pizza Mitad/Mitad o entera');
			return;	
		}

	}
	
	//var cant  = cantidad.value;
	//if (cant == '' || cant == null)
	//	{
	//		alert ('Por favor seleccione la cantidad del producto que desea ordenar');
	//		return;	
	//	}
		return(1);
}

function validaSeleccionEspecilidad()
{
	//Retorna 0 si no pasa la validación o 1 si pasa la validación
	var tamapizza = $("input:radio[name=tamanoPizza]:checked").val();
	if (tamapizza == undefined)
	{
		
		return(0);
	}
	
	if (tamapizza == 'otros'){
		var otros = $("input:radio[name=otros]:checked").val();
		if (otros == '' || otros == null)
		{
			
			return(0);	
		}
		return(1);
	}else{
		var formapizza = $("input:radio[name=formapizza]:checked").val();
		if(formapizza == undefined)
		{
			return(0);
		}
		if ( formapizza == 'mitad'){
			var especial1 =  $("input:radio[name=mitad1]:checked").val();
			if (especial1 == '' || especial1 == null)
			{
				
				return(0);	
			}
			var especial2 =  $("input:radio[name=mitad2]:checked").val();
			if (especial2 == '' || especial2 == null)
			{
				return(0);	
			}
		}
		if ($("input:radio[name=formapizza]:checked").val() == 'entera'){
		
			var especial1 =  $("input:radio[name=mitad1]:checked").val();
			if (especial1 == '' || especial1 == null)
			{
				return(0);	
			}
		}

	}
	return(1);

}

function agregarEncabezadoPedido()
{
	if (idPedido == 0)
	{
		var tempTienda =  $("#selectTiendas option:selected").val();
		var tempMunicipio = $("#selectMunicipio option:selected").val();
		var respuesta;
		var idClienteTemporal;
		var fechapedido = $("#fechapedido").val();
		var nombresEncode = encodeURIComponent(nombres.value);
		var apellidosEncode = encodeURIComponent(apellidos.value);
        var fechanaci = $("#fechanaci").val();
		var nombreCompaniaEncode = encodeURIComponent(nombreCompania.value);
		if($('#validaDir').is(':checked'))
		{
			direccionEncode = encodeURIComponent(formarDireccionEstructurada(false));
		}else
		{
			direccionEncode = encodeURIComponent(direccion.value);
		}
        var zonaEncode = encodeURIComponent(zona.value); 
		var observacionDirEncode = encodeURIComponent(observacionDir.value);
		var nomenclatura = limpiarValorFormulario($("#selectNomenclaturas option:selected").attr('id'));
		var numNomenclatura1 = encodeURIComponent(limpiarTextoDireccion($("#numNomen").val()));
		var numNomenclatura2 = encodeURIComponent(limpiarTextoDireccion($("#numNomen2").val()));
		var num3 = encodeURIComponent(limpiarTextoDireccion($("#num3").val()));
        var telCelular = ($("#telcelular").val() || $("#telefono").val() || "").trim();
        $("#telefono").val(telCelular);
        var email = $("#email").val();
        var politicaDatos = "N";
        //Validamos los campos relacionados con la programación del pedido
        var programado = $("#selectHoraPedido option:selected").val();
        if($('#politicadatos').is(':checked'))
        {
            politicaDatos = "S";
        }
        //Procesamos los datos de Facturación
        var clienteSinIden = "N";
        var emailFact = "";
        var idTipoPersona = 0;
        var identificacion = "";
        if($('#clientesinidentificar').is(':checked'))
        {
            clienteSinIden = "S";
        }
        if(clienteSinIden == "N")
        {
            emailFact = $("#emailfact").val();
            idTipoPersona = $("#selectTipoPersona option:selected").val();
            identificacion = $("#identificacion").val();
        }
        //Tomamos el tipo pedido
        var idTipPed = $("#selectTipoPedido option:selected").attr('id');
		$.ajax({ 
    				url: server + 'InsertarClienteEncabezadoPedido?telefono=' + telefono.value + "&nombres=" + nombresEncode + "&apellidos=" + apellidosEncode + "&nombreCompania=" + nombreCompaniaEncode +  "&direccion="  + direccionEncode  + "&tienda=" + tempTienda +  "&zona=" + zonaEncode + "&observacion=" + observacionDirEncode + "&municipio=" + tempMunicipio + "&longitud=" + longitud + "&latitud=" + latitud + "&distanciatienda=" + distanciaTienda + "&memcode=" + memcode + "&idcliente=" + idCliente + "&fechapedido=" + fechapedido + "&idnomenclatura=" + nomenclatura + "&numnomenclatura1=" + numNomenclatura1 + "&numnomenclatura2=" + numNomenclatura2 +  "&num3=" + num3 + "&telefonocelular=" + telCelular + "&email=" + email + "&politicadatos=" + politicaDatos + "&programado=" + programado + "&idtipopedido=" + idTipPed + "&fechanacimiento=" + fechanaci + "&clientesiniden=" + clienteSinIden + "&emailfact=" + emailFact + "&idtipopersona=" + idTipoPersona + "&identificacion=" + identificacion, 
    				dataType: 'json', 
    				async: false, 
    				success: function(data){ 
						respuesta = data[0];
						idClienteTemporal = respuesta.idcliente;
						if (idClienteTemporal != 0)
						{
							idPedido = respuesta.idpedido;
							idEstadoPedido = respuesta.idestadopedido;
							$("#estadopedido").val(respuesta.descripcionestadopedido);
						}
						else
						{
							alert("Se tuvieron inconvenientes al momento de insertar el cliente");
							return;
						}
						
											} 
		});

        //En este punto realizaremos la inserción de la nueva lógica para la validación de la zona de tiendas
        var idtien = $("#selectTiendas option:selected").attr('id');
        var manejaZonas = 'N';
        //Recorremos las tiendas para saber si la seleccionada maneja o no zonas
        for(var j = 0; j < tiendas.length; j++)
        {
            var cadaTienda = tiendas[j];
            if(cadaTienda.idtienda == idtien)
            {
                manejaZonas = cadaTienda.manejazonas;
                break;
            }
        }
        //Validamos el resultado de si maneja zonas
        if(manejaZonas == 'S')
        {
            //Validamos que el cliente no tenga asignada zona, en cuyo caso si deberíamos de buscar.
            if(zonaCliente == '')
            {

                //En este punto deberíamos de realizar la ubicación del punto.
            }
        }

		$("#NumPedido").val(idPedido);
		$("#IdCliente").val(idClienteTemporal);
		if ((idCliente > 0 ) && (idCliente == idClienteTemporal))
		{
			insertado = 0;
		}
		if ((idCliente == 0 ) && (idClienteTemporal  > 0))
		{
			insertado = 1;
			idCliente = idClienteTemporal;
		}
		// Mantenemos selectTiendas y transferircliente habilitados para permitir cambiar de dirección/tienda
		$('#selectTiendas').attr('disabled', false);
        $('#selectTipoPedido').attr('disabled', true);
		$('#limpiar').attr('disabled', true);
		$('#transferircliente').attr('disabled', false);
		//		
	}
}

function agregarProducto()
{
    //Variable que nos permitirá controlar si es la primera ejecución para preguntar el tema de costo domicilio.
    var idPedidoAntes = idPedido;
	var valida = ValidacionesDatos();
	var modespecialidad1= "";
	var modespecialidad2= "";
	var arregloAdiciones = [];
	var arregloModificadores = [];
	var ingredienteConMitad1="";
	var ingredienteConMitad2="";
	var ingredienteSinMitad1="";
	var ingredienteSinMitad2="";
	if (valida != 1)
	{
		return;
	}
	//Invocamos método para insertar EncabezadoPedido, en caso del que la variable global idPedido sea igual a cero
	agregarEncabezadoPedido();
	
	var tamanoPizza;
	var pizza;
	var otroProd;
	var cantidad;
	var especialidad1;
	var especial1;
	var especialidad2;
	var especial2;
	var codprod;
	var valorunitario = 0;
	var valortotal = 0;
	var observacion = '';
	var liquido = '';
	var idsabortipoliquido= 0;
	observacion = $("textarea#observacion").val();
	// Datatable que se manejará para el pedido
	table = $('#grid-pedido').DataTable();
	var excepcionPrecio;
	var adiciones = '';
	var adicion = '';
	var idDetallePedido = 0;
	// Manejo de las adiciones por producto
	//Hacemos validación de la excepción de precio
			excepcionPrecio = $("#selectExcepcion option:selected").val();
			var partiradiciones = "";
			if (excepcionPrecio != 'vacio')
			{
				codprod = tamanoPizza = $("input:radio[name=tamanoPizza]:checked").val();
				for(var j = 0; j < excepciones.length; j++)
				{
					var cadaExcepcion = excepciones[j];
					if(cadaExcepcion.idexcepcion == excepcionPrecio)
					{
						if(cadaExcepcion.idproducto == codprod )
						{
							partiradiciones = cadaExcepcion.partiradiciones;
						}
					}
				}
				// Si es excepción de precio en producto nos aparecerá la descripción de la excepción
				
			}

	if($("input:radio[name=adicion]:checked").val()=='noadicion')
	{
		adiciones = '--';
	}
	else
	{
		for(var i = 0; i < productos.length;i++)
		{
			var cadaProdu  = productos[i];
			if (cadaProdu.tipo == "ADICION" )
			{
				if ($("input:radio[name=formapizza]:checked").val() == 'mitad')
				{
					if ($('input:checkbox[name='+'mit1'+cadaProdu.idproducto+']').is(':checked'))
					{
						//console.log(cadaProdu.nombre);
						pizza = '--';
						codprod = cadaProdu.idproducto;
						cantidad = $('select[name='+'c1'+cadaProdu.idproducto+']').val();
						especialidad1 = '--';
						especial1 = '--';
						especialidad2 = '--';
						especial2 = '--';
						liquido = '--';
						valorunitario = cadaProdu.preciogeneral;
						valortotal= cadaProdu.preciogeneral * cantidad;
						totalpedido = totalpedido + valortotal; 
                        totalpedidogeneral = totalpedidogeneral + valortotal; 
						otroProd = cadaProdu.idproducto+'-'+cadaProdu.nombre;
						adicion = cadaProdu.idproducto + '-' + cadaProdu.nombre;
						adiciones = adiciones + cadaProdu.idproducto + '-' + cadaProdu.nombre + "-MIT1" + '/';
						
						//Primero deberíamos hacer la validación que se pueda insertar en la tabla  de base de datos y de allí si lanzar 
						
						$.ajax({ 
	    				url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 + "&cantidad=" + cantidad +"&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adicion + "&observacion=" + observacion + "&idsabortipoliquido=" + idsabortipoliquido + "&idexcepcion=" + excepcionPrecio, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
							respuesta = data[0];
							idDetallePedido = respuesta.iddetallepedido;
							
						} 
						});

						if (idDetallePedido > 0)
						{
							
							table.row.add( {
								"iddetallepedido": idDetallePedido,
								"numitem": contadorItem,
						        "pizza":       pizza,
						        "otroprod":   otroProd,
						        "cantidad":    cantidad,
						        "especialidad1": especial1,
						        "especialidad2": especial2,
						        "liquido": liquido,
						        "observacion": observacion,
						        "adicion": '--',
						        "valorunitario": valorunitario,
						        "valortotal": valortotal,
						        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-trash-alt fa-2x"></i></button>',
						        "accion2":''
						    } ).draw();
						    var adi = new adicionDetallePedido(0,idDetallePedido,$("input:radio[name=mitad1]:checked").val(),cantidad, 0,0);
							arregloAdiciones.push(adi);
						}else
						{
							alert("Se presentó error en la inserción del Detalle de Pedido");	
							return;
						}
					}

					// Validamos si la otra mitad tiene la adición 
					if ($('input:checkbox[name='+'mit2'+cadaProdu.idproducto+']').is(':checked'))
					{
						//console.log(cadaProdu.nombre);
						pizza = '--';
						codprod = cadaProdu.idproducto;
						cantidad = $('select[name='+'c2'+cadaProdu.idproducto+']').val();
						especialidad1 = '--';
						especial1 = '--';
						especialidad2 = '--';
						especial2 = '--';
						liquido = '--';
						valorunitario = cadaProdu.preciogeneral;
						valortotal= cadaProdu.preciogeneral * cantidad;
						totalpedido = totalpedido + valortotal;
                        totalpedidogeneral = totalpedidogeneral + valortotal; 
						otroProd = cadaProdu.idproducto+'-'+cadaProdu.nombre;
						adicion = cadaProdu.idproducto + '-' + cadaProdu.nombre;
						adiciones = adiciones + cadaProdu.idproducto + '-' + cadaProdu.nombre + "-MIT2" + '/';
						//Primero deberíamos hacer la validación que se pueda insertar en la tabla  de base de datos y de allí si lanzar 
						
						$.ajax({ 
	    				url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 + "&cantidad=" + cantidad +"&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adicion + "&observacion=" + observacion + "&idsabortipoliquido=" + idsabortipoliquido + "&idexcepcion=" + excepcionPrecio, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
							respuesta = data[0];
							idDetallePedido = respuesta.iddetallepedido;
							
						} 
						});

						if (idDetallePedido > 0)
						{
							
							table.row.add( {
								"iddetallepedido": idDetallePedido,
								"numitem": contadorItem,
						        "pizza":       pizza,
						        "otroprod":   otroProd,
						        "cantidad":    cantidad,
						        "especialidad1": especial1,
						        "especialidad2": especial2,
						        "liquido": liquido,
						        "observacion": observacion,
						        "adicion": '--',
						        "valorunitario": valorunitario,
						        "valortotal": valortotal,
						        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')" value="Eliminar"><i class="fas fa-trash-alt fa-2x"></i></button>',
						        "accion2":'' 
						    } ).draw();
						    var adi = new adicionDetallePedido(0,idDetallePedido, 0,0,$("input:radio[name=mitad2]:checked").val(),cantidad);
							arregloAdiciones.push(adi);
						}else
						{
							alert("Se presentó error en la inserción del Detalle de Pedido");	
							return;
						}
					}
				}
				else
				{
					if ($('input:checkbox[name='+'mit1'+cadaProdu.idproducto+']').is(':checked'))
					{
						//console.log(cadaProdu.nombre);
						pizza = '--';
						codprod = cadaProdu.idproducto;
						cantidad = $('select[name='+'c1'+cadaProdu.idproducto+']').val();
						especialidad1 = '--';
						especial1 = '--';
						especialidad2 = '--';
						especial2 = '--';
						liquido = '--';
						valorunitario = cadaProdu.preciogeneral;
						valortotal= cadaProdu.preciogeneral * cantidad;
						totalpedido  = totalpedido + valortotal;
                        totalpedidogeneral = totalpedidogeneral + valortotal; 
						otroProd = cadaProdu.idproducto+'-'+cadaProdu.nombre;
						adicion = cadaProdu.idproducto + '-' + cadaProdu.nombre;
						adiciones = adiciones + cadaProdu.idproducto + '-' + cadaProdu.nombre + "-MIT1" + '/';
						//Primero deberíamos hacer la validación que se pueda insertar en la tabla  de base de datos y de allí si lanzar 
						
						$.ajax({ 
	    				url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 + "&cantidad=" + cantidad +"&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adicion + "&observacion=" + observacion + "&idsabortipoliquido=" + idsabortipoliquido + "&idexcepcion=" + excepcionPrecio, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
							respuesta = data[0];
							idDetallePedido = respuesta.iddetallepedido;
							
						} 
						});

						if (idDetallePedido > 0)
						{
							
							table.row.add( {
								"iddetallepedido": idDetallePedido,
								"numitem": contadorItem,
						        "pizza":       pizza,
						        "otroprod":   otroProd,
						        "cantidad":    cantidad,
						        "especialidad1": especial1,
						        "especialidad2": especial2,
						        "liquido": liquido,
						        "observacion": observacion,
						        "adicion": '--',
						        "valorunitario": valorunitario,
						        "valortotal": valortotal,
						        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-trash-alt fa-2x"></i></button>',
						        "accion2":'' 
						    } ).draw();
							if(cantidad == 1)
							{
								if( partiradiciones == "" || partiradiciones == 'S')
								{
									var adi = new adicionDetallePedido(0,idDetallePedido, $("input:radio[name=mitad1]:checked").val(),0.5,0,0);
									arregloAdiciones.push(adi);
									adi = new adicionDetallePedido(0,idDetallePedido,0,0, $("input:radio[name=mitad1]:checked").val(),0.5);
									arregloAdiciones.push(adi);
								}
								else
								{
									var adi = new adicionDetallePedido(0,idDetallePedido, $("input:radio[name=mitad1]:checked").val(),1,0,0);
									arregloAdiciones.push(adi);
								}
								
							}
							else
							{
								var adi = new adicionDetallePedido(0,idDetallePedido, $("input:radio[name=mitad1]:checked").val(),0.5,0,0);
								arregloAdiciones.push(adi);
							}
							
						}else
						{
							alert("Se presentó error en la inserción del Detalle de Pedido");	
							return;
						}
					}
				}
				
				
			}
		}
	}
	
	// Se realiza un recorrido para tomar la informacion de los modificadores con y SIN
	for(var i = 0; i < productos.length;i++)
	{
		var cadaProdu  = productos[i];
		if (cadaProdu.tipo == "MODIFICADOR CON")
		{
			if ($("input:radio[name=formapizza]:checked").val() == 'mitad')
			{
				if ($('input:checkbox[name='+'mitmodcon1'+cadaProdu.idproducto+']').is(':checked'))
				{
					modespecialidad1 += cadaProdu.descripcion + " / ";
					ingredienteConMitad1 = ingredienteConMitad1 + " " + $('input:checkbox[name='+'mitmodcon1'+cadaProdu.idproducto+']').val();
					if (cadaProdu.preciogeneral > 0)
					{
						pizza = '--';
						codprod = cadaProdu.idproducto;
						cantidad = 0.5;
						especialidad1 = '--';
						especial1 = '--';
						especialidad2 = '--';
						especial2 = '--';
						liquido = '--';
						valorunitario = cadaProdu.preciogeneral;
						valortotal= cadaProdu.preciogeneral * cantidad;
						totalpedido = totalpedido + valortotal;
                        totalpedidogeneral = totalpedidogeneral + valortotal; 
						otroProd = cadaProdu.nombre;
						$.ajax({ 
	    				url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 + "&cantidad=" + cantidad +"&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adicion + "&observacion=" + observacion + "&idsabortipoliquido=" + idsabortipoliquido + "&idexcepcion=" + excepcionPrecio, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
							respuesta = data[0];
							idDetallePedido = respuesta.iddetallepedido;
							
						} 
						});
						
						if (idDetallePedido > 0)
						{
							
							table.row.add( {
								"iddetallepedido": idDetallePedido,
								"numitem": contadorItem,
						        "pizza":       pizza,
						        "otroprod":   otroProd,
						        "cantidad":    cantidad,
						        "especialidad1": especial1,
						        "especialidad2": especial2,
						        "liquido": liquido,
						        "observacion": observacion,
						        "adicion": '--',
						        "valorunitario": valorunitario,
						        "valortotal": valortotal,
						        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-trash-alt fa-2x"></i></button>',
						        "accion2":''
						    } ).draw();
						    
						}else
						{
							alert("Se presentó error en la inserción del Detalle de Pedido");	
							return;
						}
					}
					var mod = new modificadorDetallePedido(0,cadaProdu.idproducto,0,1,idDetallePedido);
					arregloModificadores.push(mod);
					idDetallePedido = 0;
				}

				if ($('input:checkbox[name='+'mitmodcon2'+cadaProdu.idproducto+']').is(':checked'))
				{
					modespecialidad2 += cadaProdu.descripcion + " / ";
					ingredienteConMitad2 = ingredienteConMitad2 + " " + $('input:checkbox[name='+'mitmodcon2'+cadaProdu.idproducto+']').val();
					if (cadaProdu.preciogeneral > 0)
					{
						pizza = '--';
						codprod = cadaProdu.idproducto;
						cantidad = 0.5;
						especialidad1 = '--';
						especial1 = '--';
						especialidad2 = '--';
						especial2 = '--';
						liquido = '--';
						valorunitario = cadaProdu.preciogeneral;
						valortotal= cadaProdu.preciogeneral * cantidad;
						totalpedido = totalpedido + valortotal;
                        totalpedidogeneral = totalpedidogeneral + valortotal; 
						otroProd = cadaProdu.nombre;
						$.ajax({ 
	    				url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 + "&cantidad=" + cantidad +"&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adicion + "&observacion=" + observacion + "&idsabortipoliquido=" + idsabortipoliquido + "&idexcepcion=" + excepcionPrecio, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
							respuesta = data[0];
							idDetallePedido = respuesta.iddetallepedido;
							
						} 
						});
						if (idDetallePedido > 0)
						{
							
							table.row.add( {
								"iddetallepedido": idDetallePedido,
								"numitem": contadorItem,
						        "pizza":       pizza,
						        "otroprod":   otroProd,
						        "cantidad":    cantidad,
						        "especialidad1": especial1,
						        "especialidad2": especial2,
						        "liquido": liquido,
						        "observacion": observacion,
						        "adicion": '--',
						        "valorunitario": valorunitario,
						        "valortotal": valortotal,
						        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-trash-alt fa-2x"></i></button>' ,
						        "accion2":''
						    } ).draw();
						    
						}else
						{
							alert("Se presentó error en la inserción del Detalle de Pedido");	
							return;
						}
					}
					var mod = new modificadorDetallePedido(0,0,cadaProdu.idproducto,1,idDetallePedido);
					arregloModificadores.push(mod);
					idDetallePedido = 0;
 				}
			}
			else
			{
				if ($('input:checkbox[name='+'mitmodcon1'+cadaProdu.idproducto+']').is(':checked'))
				{
					modespecialidad1 += cadaProdu.descripcion + " / ";
					ingredienteConMitad1 = ingredienteConMitad1 + " " + $('input:checkbox[name='+'mitmodcon1'+cadaProdu.idproducto+']').val();
					if (cadaProdu.preciogeneral > 0)
					{
						pizza = '--';
						codprod = cadaProdu.idproducto;
						cantidad = 1;
						especialidad1 = '--';
						especial1 = '--';
						especialidad2 = '--';
						especial2 = '--';
						liquido = '--';
						valorunitario = cadaProdu.preciogeneral;
						valortotal= cadaProdu.preciogeneral * cantidad;
						totalpedido = totalpedido + valortotal;
                        totalpedidogeneral = totalpedidogeneral + valortotal; 
						otroProd = cadaProdu.nombre;
						$.ajax({ 
	    				url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 + "&cantidad=" + cantidad +"&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adicion + "&observacion=" + observacion + "&idsabortipoliquido=" + idsabortipoliquido + "&idexcepcion=" + excepcionPrecio, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
							respuesta = data[0];
							idDetallePedido = respuesta.iddetallepedido;
							
						} 
						});
						
						if (idDetallePedido > 0)
						{
							
							table.row.add( {
								"iddetallepedido": idDetallePedido,
								"numitem": contadorItem,
						        "pizza":       pizza,
						        "otroprod":   otroProd,
						        "cantidad":    cantidad,
						        "especialidad1": especial1,
						        "especialidad2": especial2,
						        "liquido": liquido,
						        "observacion": observacion,
						        "adicion": '--',
						        "valorunitario": valorunitario,
						        "valortotal": valortotal,
						        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-trash-alt fa-2x"></i></button>' ,
						        "accion2":''
						    } ).draw();
						    
						}else
						{
							alert("Se presentó error en la inserción del Detalle de Pedido");	
							return;
						}
					}
					var mod = new modificadorDetallePedido(0,cadaProdu.idproducto,0,1,idDetallePedido);
					arregloModificadores.push(mod);
					idDetallePedido = 0;
				}	
			}
		}
		else if(cadaProdu.tipo == "MODIFICADOR SIN")
		{
			if ($("input:radio[name=formapizza]:checked").val() == 'mitad')
			{
				if ($('input:checkbox[name='+'mitmodsin1'+cadaProdu.idproducto+']').is(':checked'))
				{
					modespecialidad1 += cadaProdu.descripcion + " / ";
					var mod = new modificadorDetallePedido(0,cadaProdu.idproducto,0,1,0);
					arregloModificadores.push(mod);
					ingredienteSinMitad1 = ingredienteSinMitad1 + " " +  $('input:checkbox[name='+'mitmodsin1'+cadaProdu.idproducto+']').val();
				}

				if ($('input:checkbox[name='+'mitmodsin2'+cadaProdu.idproducto+']').is(':checked'))
				{
					modespecialidad2 += cadaProdu.descripcion + " / ";
					var mod = new modificadorDetallePedido(0,0,cadaProdu.idproducto,1,0);
					arregloModificadores.push(mod);
					ingredienteSinMitad2 = ingredienteSinMitad2 + " " +  $('input:checkbox[name='+'mitmodsin2'+cadaProdu.idproducto+']').val();
				}
			}
			else
			{
				if ($('input:checkbox[name='+'mitmodsin1'+cadaProdu.idproducto+']').is(':checked'))
				{
					modespecialidad1 += cadaProdu.descripcion + " / ";
					var mod = new modificadorDetallePedido(0,cadaProdu.idproducto,0,1,0);
					arregloModificadores.push(mod);
					ingredienteSinMitad1 = ingredienteSinMitad1 + " " +  $('input:checkbox[name='+'mitmodsin1'+cadaProdu.idproducto+']').val();
				}
			}
		}
        //Realizamos la validación para ver si se debería prender la validación del domicilio
        if((idPedido > 0) && (idPedidoAntes == 0))
        {
            //Realizamos inclusión para mostrar modal de agregar domicilio
            $('#modalCostoDomicilio').modal('show');    
        }
}



	excepcionPrecio = $("#selectExcepcion option:selected").val();


	tamanoPizza = $("input:radio[name=tamanoPizza]:checked").val();
	//cantidad = $('input:text[name=cantidad]').val();
    var tempVal = $("input:radio[name=liquido]:checked").val();
    var valorAdiGas = 0;
    if (tempVal > 0 ) {
            liquido = $("input:radio[name=liquido]:checked").attr('id');
            idsabortipoliquido = $("input:radio[name=liquido]:checked").val();
            var cadaGaseosa;
            for(var z = 0; z < gaseosas.length;z++)
            {
                cadaGaseosa = gaseosas[z];
                if(cadaGaseosa.idSaborTipoLiquido == idsabortipoliquido)
                {
                    valorAdiGas = cadaGaseosa.valorAdicional;
                    break;
                }
            }
    }	
	cantidad = 1;
	if (tamanoPizza == 'otros'){
		pizza = '--';
		especialidad1 = '--';
		especial1 = '--';
		especialidad2 = '--';
		especial2 = '--';
		otroProd = $("input:radio[name=otros]:checked").val();
		if (otroProd == null){
			alert ("Debe Seleccionar el producto diferente a pizza");
			return;
		}
		codprod = $("input:radio[name=otros]:checked").attr('id');
		for(var i = 0; i < productos.length;i++){
			var cadaProdu  = productos[i];
			if (cadaProdu.idproducto == codprod )
			{
				valorunitario = cadaProdu.preciogeneral + valorAdiGas;
				valortotal = valorunitario * cantidad;
                totalpuntospedido = totalpuntospedido + cadaProdu.preciopuntos;
				//totalpedido  = totalpedido + valortotal; 
			}
		}
		if (excepcionPrecio != 'vacio')
		{
			for(var j = 0; j < excepciones.length; j++)
			{
				var cadaExcepcion = excepciones[j];
				if(cadaExcepcion.idexcepcion == excepcionPrecio)
				{
					if(cadaExcepcion.idproducto == codprod )
					{
						valorunitario = cadaExcepcion.precio + valorAdiGas;
						valortotal = valorunitario * cantidad;
						//totalpedido  = totalpedido + valortotal; 
					}
					else{
						alert("La Excepcion de precio no esta asociada al producto seleccionado por favor corrija su elección");
						return;
					}
				}
			}
		}
		//En este punto sacamos el valor total con el fin de no sumarlo dos veces
		totalpedido  = totalpedido + valortotal;
        totalpedidogeneral = totalpedidogeneral + valortotal; 
	}else{
			
			pizza = tamanoPizza.toLowerCase();
			
			for(var i = 0; i < productos.length;i++){
				var cadaProdu  = productos[i];
				if (cadaProdu.idproducto == pizza )
				{
					codprod = cadaProdu.idproducto;
					pizza = cadaProdu.nombre;
					valorunitario = cadaProdu.preciogeneral + valorAdiGas;
					valortotal = valorunitario * cantidad;
					//totalpedido  = totalpedido + valortotal; 
					break;
				}
			}
			//
			
			if (excepcionPrecio != 'vacio')
			{
				for(var j = 0; j < excepciones.length; j++)
				{
					var cadaExcepcion = excepciones[j];
					if(cadaExcepcion.idexcepcion == excepcionPrecio)
					{
						if(cadaExcepcion.idproducto == codprod )
						{
							valorunitario = cadaExcepcion.precio + valorAdiGas;
							valortotal = valorunitario * cantidad;
							totalpuntospedido = totalpuntospedido + cadaExcepcion.preciopuntos;
							//totalpedido  = totalpedido + valortotal; 
						}
						else{
							alert("La Excepcion de precio no esta asociada al producto seleccionado por favor corrija su elección");
							return;
						}
					}
				}
				// Si es excepción de precio en producto nos aparecerá la descripción de la excepción
				pizza = excepcionSeleccionada.descripcion;
			}
			//En este punto sacamos el valor total con el fin de no sumarlo dos veces
			totalpedido  = totalpedido + valortotal;
            totalpedidogeneral = totalpedidogeneral + valortotal; 
			otroProd = '--';
			if ($("input:radio[name=formapizza]:checked").val() == 'mitad'){
				especialidad1 =  $("input:radio[name=mitad1]:checked").val();
				if (especialidad1 == undefined)
				{
					especial1 = "--" + " " + ingredienteConMitad1 + " " + ingredienteSinMitad1;
				}
				else
				{	
					var precioAdicional = 0;
					$.ajax({ 
			    		url: server + 'ObtenerExcepcionEspecialidad?idproducto=' + codprod + "&idespecialidad=" + especialidad1 , 
			    		dataType: 'json', 
			    		async: false, 
			    		success: function(data){ 
			    			var temporal;
							temporal = data[0];
							precioAdicional = temporal.precio*0.5;
						}
					});
					valorunitario = valorunitario + precioAdicional;
					valortotal = valortotal + precioAdicional*cantidad;
					totalpedido = totalpedido + precioAdicional;
                    totalpedidogeneral = totalpedidogeneral + precioAdicional;
					especial1 =  $("input:radio[name=mitad1]:checked").attr('id') + " " + ingredienteConMitad1 + " " + ingredienteSinMitad1;
				}
				
				especialidad2 =  $("input:radio[name=mitad2]:checked").val();
				if (especialidad2 == undefined)
				{
					especial2 = "--" + " " + ingredienteConMitad2 + " " + ingredienteSinMitad2;
				}
				else
				{
					$.ajax({ 
			    		url: server + 'ObtenerExcepcionEspecialidad?idproducto=' + codprod + "&idespecialidad=" + especialidad2 , 
			    		dataType: 'json', 
			    		async: false, 
			    		success: function(data){ 
			    			var temporal;
							temporal = data[0];
							precioAdicional = temporal.precio*0.5;
						}
					});
					valorunitario = valorunitario + precioAdicional;
					valortotal = valortotal + precioAdicional*cantidad;
					totalpedido = totalpedido + precioAdicional; 
                    totalpedidogeneral = totalpedidogeneral+ precioAdicional; 
					especial2 = $("input:radio[name=mitad2]:checked").attr('id')+ " " + ingredienteConMitad2 + " " + ingredienteSinMitad2;
				}
				
			}else if ($("input:radio[name=formapizza]:checked").val() == 'entera'){
					especialidad1 =  $("input:radio[name=mitad1]:checked").val();
					if (especialidad1 == undefined)
					{
						especial1 = "--" + " " + ingredienteConMitad1 + " " + ingredienteSinMitad1;
						especial2 = "--";
					}
					else
					{	
						var precioAdicional = 0;
						$.ajax({ 
				    		url: server + 'ObtenerExcepcionEspecialidad?idproducto=' + codprod + "&idespecialidad=" + especialidad1 , 
				    		dataType: 'json', 
				    		async: false, 
				    		success: function(data){ 
				    			var temporal;
								temporal = data[0];
								precioAdicional = temporal.precio;
							}
						});
						valorunitario = valorunitario + precioAdicional;
						valortotal = valortotal + precioAdicional*cantidad;
						totalpedido = totalpedido + precioAdicional; 
                        totalpedidogeneral = totalpedidogeneral + precioAdicional;
						especial1 = $("input:radio[name=mitad1]:checked").attr('id') + " " + ingredienteConMitad1 + " " + ingredienteSinMitad1;
						especialidad2 = "--";
						especial2 = '--';
					}
					
			}
	}
	
		if (cantidad == 0  || cantidad ==''){
			alert ('Debe ingresar la cantidad del Producto que va a ordenar');
		}
	var idDetallePedido = 0;
	
	$.ajax({ 
    				url: server + 'InsertarDetallePedido?idproducto=' + codprod + "&idpedido=" + idPedido +"&especialidad1=" + especialidad1 +  "&cantidad=" + cantidad + "&especialidad2=" + especialidad2 + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + adiciones + "&observacion=" + observacion+"&idsabortipoliquido=" +idsabortipoliquido +"&idexcepcion=" + excepcionPrecio + "&modespecialidad1=" + modespecialidad1 + "&modespecialidad2=" + modespecialidad2, 
    				dataType: 'json', 
    				async: false, 
    				success: function(data){ 
						respuesta = data[0];
						idDetallePedido = respuesta.iddetallepedido;
						
					} 
		});

	if (idDetallePedido > 0 )
	{
		table.row.add( {
			"iddetallepedido": idDetallePedido,
			"numitem": contadorItem,
	        "pizza":       pizza,
	        "otroprod":   otroProd,
	        "cantidad":    cantidad,
	        "especialidad1": especial1,
	        "especialidad2": especial2,
	        "liquido": liquido,
	        "observacion": observacion,
	        "adicion": adiciones,
	        "valorunitario": valorunitario,
	        "valortotal": valortotal,
	        "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-trash-alt fa-2x"></i></button>',
	        "accion2":'<button type="button" class="btn btn-warning btn-xs" onclick="duplicarDetallePedido(' + idDetallePedido + ')"><i class="fas fa-copy fa-2x"></i></button>'
	    } ).draw();
	    //Ya se creó el iddetallepedido del producto grueso
	    
	    // En este punto vamos a verificar si el producto adicionado tiene productos adicionales configurados de ser así se agregan tambien
	    for (var j = 0; j<productosIncluidos.length;j++)
	    {
	    	prodInc = productosIncluidos[j];
	    	if(prodInc.idproductopadre == codprod)
	    	{
	    		adicionarDetalleProducto(prodInc.idproductohijo,'',prodInc.cantidad,'',prodInc.preciogeneral, prodInc.preciogeneral*prodInc.cantidad ,'', 'Producto Incluido-'+idDetallePedido,'','','',prodInc.nombre,'','','','N','N');
	    		// En caso tal de que el producto a agregar tenga un precio diferente a cero debremos agregar este valor al total pedido
	    		if(prodInc.preciogeneral > 0)
	    		{
	    			totalpedido = totalpedido + prodInc.preciogeneral*prodInc.cantidad;
                    totalpedidogeneral = totalpedidogeneral + prodInc.preciogeneral*prodInc.cantidad; 
	    		}
	    	}
	    }

	    // Comenzamos la inserción de los detalles de la adiciones en la tabla adicional de adiciones
	    var idadicion = 0;
	    for (var i = 0; i<arregloAdiciones.length;i++)
	    {
	    	//La idea es tener aqui un tema para detallar las adiciones y realizar las inserciones.
	    	$.ajax({ 
    				url: server + 'InsertarDetalleAdicion?iddetallepedidopadre=' + idDetallePedido+ "&iddetallepedidoadicion=" + arregloAdiciones[i].idDetallePedidoAdicion +"&idespecialidad1=" + arregloAdiciones[i].idEspecialidad1 +  "&idespecialidad2=" + arregloAdiciones[i].idEspecialidad2 + "&cantidad1=" + arregloAdiciones[i].cantidad1 + "&cantidad2=" + arregloAdiciones[i].cantidad2, 
    				dataType: 'json', 
    				async: false, 
    				success: function(data){ 
						respuesta = data[0];
						idAdicion = respuesta.idadicion;
						
					} 
			});
	    }
	    

	    //En este punto realizamos la inserción de los modificadore con y sin de los productos
	    var idModificador = 0;
	    for (var i = 0; i<arregloModificadores.length;i++)
	    {
	    	//La idea es tener aqui un tema para detallar las adiciones y realizar las inserciones.
	    	$.ajax({ 
    				url: server + 'InsertarModificadorDetallePedido?iddetallepedidopadre=' + idDetallePedido +"&idproductoespecialidad1=" + arregloModificadores[i].idProductoEspecialidad1 +  "&idproductoespecialidad2=" + arregloModificadores[i].idProductoEspecialidad2 + "&cantidad=" + arregloModificadores[i].cantidad + "&iddetallepedido=" + arregloModificadores[i].idDetallePedidoAsociado , 
    				dataType: 'json', 
    				async: false, 
    				success: function(data){ 
						respuesta = data[0];
						idModificador = respuesta.idmodificador;
						
					} 
			});
	    }


	    //Se requiere clarear la información de cada item
	    arregloAdiciones = [];
	    arregloModificadores = [];
	    marcadorAdiciones = 0;
	    marcardorProductoCon = 0;
		marcardorProductoSin = 0;
		marcadorAdicionales = 0;
		marcadorGaseosas = 0;
		contadorItem = contadorItem + 1;
	    var strClr = "";
	    $('#otrosproductos').html(strClr);
	    $('#especialidades').html(strClr);
	    $('#pintarAdiciones').html(strClr);
	    $('#pintarSin').html(strClr);
	    $('#pintarCon').html(strClr);
	    //$('input:text[name=cantidad]').val('');
	    //Se reinician valores por defecto
	    $('input:radio[name=adicion]:nth(1)').attr('checked',true);
	    $('input:radio[name=tamanoPizza]').attr('checked',false);
	    $('input:radio[name=formapizza]').attr('checked',false);
	    $('input:radio[name=liquido]').attr('checked',false);
	    $("#selectExcepcion").val('vacio');
	    $('#observacion').val('');
	    $('input:radio[name=adicion]')[1].checked = true;
	    $('#totalpedido').val(totalpedido);
        $('#totalpuntos').val(totalpuntospedido);
	    if ($("input:radio[name=requiereDevuelta]:checked").val() == "completo")
		{
			$("#valorpago").val(totalpedido);
		}
	    $("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
	    controlaCantidadIngredientes = "N";
        controlarEspecialidades = "N";
        idExcepcionSeleccionada = 0;
		cantidadIngredientes = 0;
		excepcionSeleccionada = null;

	}else
	{
		alert("Se presentó error en la inserción del Detalle de Pedido");
	}

// PARA LOS BOTONES DE CAMBIAR CANTIDADES
    validarDescuentoOferta();



}



function changeQuantity(qty) 
{
	var resultado = Number($('#cantidad').val())+Number(qty);
	if (resultado < 0 )
	{
			alert("La Cantidad no puede ser menor a cero");
	}
	else
	{


			$('#cantidad').val(Number($('#cantidad').val())+Number(qty));
	}
    //document.cart_quantity['quantity'].value = Number(document.cart_quantity['quantity'].value)+Number(qty);
    
}



function initMap() {
		

		
		var map = new google.maps.Map(document.getElementById("mapas"), {
          zoom: 13,
          scrollwheel: false,
          center: {lat: 6.29139, lng: -75.53611}
        });

       
      }



// Evento para cuando se da  CLICK EN EL BOTÓN BUSCAR
function buscarMapaDigitado() {

    // Obtenemos la dirección y la asignamos a una variable
    var direccion = $('#direccion').val();
    var municipio = $("#selectMunicipio").val();
    municipio = municipio.toLowerCase();
    direccion = direccion + " " + municipio + " Antioquia Colombia";
    var resultado;
    
    $.ajax({ 
	    				url:'https://maps.googleapis.com/maps/api/geocode/json?components=administrative_area:Medellin|country:Colombia&address=' + direccion +'&key=' + apiGoogle , 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
								resultado = data;
								
							} 
						});
    // Creamos el Objeto Geocoder
    var geocoder = new google.maps.Geocoder();
    // Hacemos la petición indicando la dirección e invocamos la función
    // geocodeResult enviando todo el resultado obtenido
    geocoder.geocode({ 'address': direccion}, geocodeResult);
    //geocodeResult(resultado.results,resultado.status);
}

// Método para el nuevo esquema de direcciones
function buscarMapaDigitado1() {

	//Se valida si es el esquema viejo de direcciones
	if($("#selectNomenclaturas").val() == '' || $("#selectNomenclaturas").val() == null || $("#numNomen").val() == '' || $("#numNomen").val() == null || $("#numNomen2").val() == '' || $("#numNomen2").val() == null )
        {
        	if(($('#direccion').val() != null) && ($('#direccion').val() != '') && ($("#selectMunicipio").val() != null) && ($("#selectMunicipio").val() != ''))
        	{
        		buscarMapaDigitado();
        	}
        	return;
        }

        
    // Obtenemos la dirección y la asignamos a una variable
    var direccion = $("#selectNomenclaturas").val() +  " "  + $("#numNomen").val() + " # " + $("#numNomen2").val() ;
    var municipio = $("#selectMunicipio").val();
    if(municipio == '' || municipio== null)
    {
    	$.alert('Debe ingresar el municipio para buscar la dirección.');
    	return;
    }
    municipio = municipio.toLowerCase();
    direccion = direccion + " " + municipio + " Antioquia Colombia";
    var resultado;
    
    $.ajax({ 
	    				url:'https://maps.googleapis.com/maps/api/geocode/json?components=administrative_area:Medellin|country:Colombia&address=' + direccion +'&key=' + apiGoogle, 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
								resultado = data;
								
							} 
						});
    // Creamos el Objeto Geocoder
    var geocoder = new google.maps.Geocoder();
    // Hacemos la petición indicando la dirección e invocamos la función
    // geocodeResult enviando todo el resultado obtenido
    geocoder.geocode({ 'address': direccion}, geocodeResult);
    //geocodeResult(resultado.results,resultado.status);
}

//Georeferenciación de la dirección

function buscarMapa(dir) {

    // Obtenemos la dirección y la asignamos a una variable
    var direccion = dir + " Antioquia Colombia" ; 
    var resultado;
    
    $.ajax({ 
	    				url:'https://maps.googleapis.com/maps/api/geocode/json?components=administrative_area:Medellin|country:Colombia&address=' + direccion +'&key=' + apiGoogle , 
	    				dataType: 'json', 
	    				async: false, 
	    				success: function(data){ 
								resultado = data;
								
							} 
						});
    // Creamos el Objeto Geocoder
    var geocoder = new google.maps.Geocoder();
    // Hacemos la petición indicando la dirección e invocamos la función
    // geocodeResult enviando todo el resultado obtenido
    geocoder.geocode({ 'address': direccion}, geocodeResult);
    //geocodeResult(resultado.results,resultado.status);
}

function geocodeResult(results, status) {
    // Verificamos el estatus
    if (status == 'OK') {
        // Si hay resultados encontrados, centramos y repintamos el mapa
        // esto para eliminar cualquier pin antes puesto
        var mapOptions = {
            center: results[0].geometry.location,
            mapTypeId: google.maps.MapTypeId.ROADMAP
        };
        longitud = results[0].geometry.location.lng();
        latitud = results[0].geometry.location.lat();
        map = new google.maps.Map($("#mapas").get(0), mapOptions);
        // fitBounds acercará el mapa con el zoom adecuado de acuerdo a lo buscado
        map.fitBounds(results[0].geometry.viewport);
        // Dibujamos un marcador con la ubicación del primer resultado obtenido
        //url: 'https://raw.githubusercontent.com/Andres-FA/KMLZonasDeReparto/master/ZonasDeRepartoTotales.kml',
        var ctaLayer = new google.maps.KmlLayer({
          url: ubicacionMapa,
          map: map,
          scrollwheel: false,
          zoom: 17
        });
        
        var markerOptions = { position: results[0].geometry.location }
        var marker = new google.maps.Marker(markerOptions);
        marker.setMap(map);
        //Luego de la ubicación en el mapa trataremos de ejecutar una función asincrona para ubicar dentro del mapa y ubicar la tienda
        distanciaTienda = ubicarTienda(latitud , longitud , map);
        
    } else {
        // En caso de no haber resultados o que haya ocurrido un error
        // lanzamos un mensaje con el error
        alert("La Geolocalización no tuvo éxito debido a: " + status);
    }
}

function geocodeSinServicio(lat, long) 
{
    longitud = long;
    latitud = lat;
    var map = new google.maps.Map($("#mapas").get(0), {
		zoom: 7,
		center: new google.maps.LatLng(6.22339, -75.6281),
		mapTypeId: google.maps.MapTypeId.ROADMAP
	});

    var ctaLayer = new google.maps.KmlLayer({
		url: ubicacionMapa,
		map: map,
		scrollwheel: false,
		zoom: 17
	});
    var infowindow = new google.maps.InfoWindow();
	var marker, i;
    marker = new google.maps.Marker({
	   	position: new google.maps.LatLng(latitud, longitud),
	   	map: map,
	   	icon: 'http://maps.google.com/mapfiles/ms/icons/green-dot.png'
	});
}

function sincronizarCeldaCard(td, isChecked) {
	if (!td) return;
	if (isChecked) {
		$(td).addClass("celda-activa");
		td.style.backgroundColor = "teal";
		var lbl = td.querySelector("label");
		if (lbl) lbl.style.backgroundColor = "transparent";
	} else {
		$(td).removeClass("celda-activa");
		td.style.backgroundColor = td.getAttribute('data-bg-orig') || "";
		var lbl = td.querySelector("label");
		if (lbl) lbl.style.backgroundColor = "transparent";
	}
}

function toggleCardCheckbox(td, e) {
	if (!td) return;
	var evt = e || window.event;
	if (evt && evt.target) {
		var tag = evt.target.tagName.toLowerCase();
		if (tag === 'select' || tag === 'option' || (tag === 'input' && evt.target.type !== 'checkbox' && evt.target.type !== 'radio')) {
			return;
		}
	}

	var chk = td.querySelector('input[type="checkbox"], input[type="radio"]');
	if (!chk) return;

	if (evt && evt.target === chk) {
		sincronizarCeldaCard(td, chk.checked);
		if (evt.stopPropagation) evt.stopPropagation();
		return;
	}

	if (evt && evt.preventDefault) {
		evt.preventDefault();
	}
	chk.checked = !chk.checked;
	sincronizarCeldaCard(td, chk.checked);
	$(chk).trigger('change');
}

function cambiaColorCelda(elemento, e)
{
	toggleCardCheckbox(elemento, e);
}

function cambiaColorCeldaModSin(elemento, e)
{
	toggleCardCheckbox(elemento, e);
}

function revisarMarcacionModSin(check, e)
{
	var evt = e || window.event;
	if (evt && evt.stopPropagation) evt.stopPropagation();
	var td = $(check).closest('td')[0];
	if (td) {
		sincronizarCeldaCard(td, check.checked);
	}
}

function revisarMarcacion(check, e)
{
	var evt = e || window.event;
	if (evt && evt.stopPropagation) evt.stopPropagation();
	var td = $(check).closest('td')[0];
	if (td) {
		sincronizarCeldaCard(td, check.checked);
	}
}

function cambiaColorCeldaEspMitad1(elemento, e)
{
	var evt = e || window.event;
	var radio = elemento.querySelector('input[type="radio"]');
	if (!radio) return;
	if (evt && evt.target === radio) {
		// Click directo en el radio
	} else if (evt) {
		evt.preventDefault();
		radio.checked = true;
	} else {
		radio.checked = true;
	}
	$('#especialidades input[name="mitad1"]').each(function() {
		var td = $(this).closest('td')[0];
		if (this.checked) {
			if (td) {
				td.style.backgroundColor = "teal";
				$(td).addClass("celda-activa");
			}
		} else {
			if (td) {
				td.style.backgroundColor = "white";
				$(td).removeClass("celda-activa");
			}
		}
	});
	radioEsp1 = radio;
	marcardorProductoCon = 0;
	marcardorProductoSin = 0;
	marcadorAdiciones = 0;
	cacheModConKey = "";
	cacheModSinKey = "";
	cacheAdicionesKey = "";
}

function cambiaColorCeldaEspMitad2(elemento, e)
{
	var evt = e || window.event;
	var radio = elemento.querySelector('input[type="radio"]');
	if (!radio) return;
	if (evt && evt.target === radio) {
		// Click directo en el radio
	} else if (evt) {
		evt.preventDefault();
		radio.checked = true;
	} else {
		radio.checked = true;
	}
	$('#especialidades input[name="mitad2"]').each(function() {
		var td = $(this).closest('td')[0];
		if (this.checked) {
			if (td) {
				td.style.backgroundColor = "teal";
				$(td).addClass("celda-activa");
			}
		} else {
			if (td) {
				td.style.backgroundColor = "white";
				$(td).removeClass("celda-activa");
			}
		}
	});
	radioEsp2 = radio;
	marcardorProductoCon = 0;
	marcardorProductoSin = 0;
	marcadorAdiciones = 0;
	cacheModConKey = "";
	cacheModSinKey = "";
	cacheAdicionesKey = "";
}


function adicionDetallePedido (idDetallePedidoPadre,idDetallePedidoAdicion, idEspecialidad1, cantidad1, idEspecialidad2, cantidad2)
{
	
	this.idDetallePedidoPadre = idDetallePedidoPadre;
	this.idDetallePedidoAdicion = idDetallePedidoAdicion;
	this.idEspecialidad1 = idEspecialidad1;
	this.cantidad1 = cantidad1;
	this.idEspecialidad2 = idEspecialidad2;
	this.cantidad2 = cantidad2;
}

function modificadorDetallePedido (idDetallePedidoPadre,idProductoEspecialidad1, idProductoEspecialidad2, cantidad, iddetallepedidoasociado)
{
	
	this.idDetallePedidoPadre = idDetallePedidoPadre;
	this.idProductoEspecialidad1 = idProductoEspecialidad1;
	this.idProductoEspecialidad2 = idProductoEspecialidad2;
	this.cantidad = cantidad;
	this.idDetallePedidoAsociado  = iddetallepedidoasociado;
}

function limpiarSeleccionCliente()
{
		$('#telefono').val("");
        $('#telcelular').val('');
        $('#email').val('');
        //La franja de fidelizacion hablaba del cliente anterior: se limpia con el.
        pintarAvisoFidelizacion('');
        $('#email').css("background-color","#FFFFFF");
        $('#clientesinidentificar').prop('checked', true);
        $('#emailfact').val('');
        $('#selectTipoPersona').val('');
        $('#identificacion').val('');
        $('#copiarEmail').prop('checked', false);
        $('#emailfact').attr('disabled', true);
        $('#selectTipoPersona').attr('disabled', true);
        $('#identificacion').attr('disabled', true);
        $('#politicadatos').prop('checked', false);
		$('#nombres').val("");
        $('#apellidos').val("");
        $('#nombreCompania').val("");
        $('#direccion').val("");
        $('#zona').val("");
        $('#observacionDir').val("");
        $("#selectTiendas").val("");
        $("#selectNomenclaturas").val('');
        $('#numNomen').val("");
        $('#numNomen2').val("");
        $('#num3').val("");
        zonaCliente = "";
        $('#descDireccion').val("");
        //reiniciamos el arreglo de productos
		productos = "";
		$('#FormTamanoPizza').html('');
		$('#otrosproductos').html('');
		$('#especialidades').html('');
		$('#pintarAdiciones').html('');

        //Volvemos  a habiliar el select de tiendas si es qúe está deshabilitado
        $('#selectTiendas').attr('disabled', false);
        $('#selectTipoPedido').attr('disabled', false);
        $('#selectHoraPedido').attr('disabled', false);
        $('#selectHoraPedido').val("AHORA");
        $("#selectMunicipio").val("");
        $('#validaDir').prop('checked', true);
        $('#ultimospedidos').attr('disabled', true);
        $('#transferircliente').attr('disabled', true);
        //$("#validaDir input[type=checkbox]").prop('checked', true);
        memcode = 0;
        idCliente = 0;
        idClienteHistorico = 0;
        if ( $.fn.dataTable.isDataTable( '#grid-clientes' ) ) 
        {
			table = $('#grid-clientes').DataTable();
			table.clear().draw();
		}
        $('#grid-clientes tbody tr').removeClass('cliente-fila-activa');
}

function existeFecha(fecha){
      var fechaf = fecha.split("/");
      var day = fechaf[0];
      var month = fechaf[1];
      var year = fechaf[2];
      var date = new Date(year,month,'0');
      if((day-0)>(date.getDate()-0)){
            return false;
      }
      return true;
}

function validarFechaMenorActual(date1){
      	var hoy = new Date();
		var dd = hoy.getDate();
		var mm = hoy.getMonth()+1; //January is 0!

		var yyyy = hoy.getFullYear();
		if(dd<10){
		    dd='0'+dd;
		} 
		if(mm<10){
		    mm='0'+mm;
		} 
		var date2 = dd+'/'+mm+'/'+yyyy;
      var fechaPedido = new Date();
      var fechaActual = new Date();
      var fecha1 = date1.split("/");
      var fecha2 = date2.split("/");
      fechaPedido.setFullYear(fecha1[2],fecha1[1]-1,fecha1[0]);
      fechaActual.setFullYear(fecha2[2],fecha2[1]-1,fecha2[0]);
      
      if (fechaPedido >= fechaActual)
      {
        return true;
   	  }
      else
      {
        return false;
      }
}

function consultarUltimosPedidos()
{
		limpiarModalOtrosPedidos();
    	$('#grid-encabezadopedido').on('click', 'tr', function () {
    	var datosPedidoClick = dtEncabezadoPedido.row( this ).data();
        $('#NumPedidoClick').val(datosPedidoClick.idpedido);
        $('#ClienteClick').val(datosPedidoClick.cliente);
        $('#estadopedidoClick').val(datosPedidoClick.estadopedido);
        var tempEstadoPedidoPixel = datosPedidoClick.enviadopixel;
        if (tempEstadoPedidoPixel == 0)
        {
        	$('#estadotiendaClick').val("PENDIENTE TIENDA");
        	$("#estadotiendaClick").attr("disabled", true).css("background-color","#FF0000");
        }
        else
        {
        	$('#estadotiendaClick').val("ENVIADO A TIENDA");
        	$("#estadotiendaClick").attr("disabled", true).css("background-color","#00FF00");
        }
        $('#numpedidotiendaClick').val(datosPedidoClick.numposheader);
        // La idea es tomar el id pedido seleccionado y con esto ir a buscar la información.
        
        $.getJSON(server + 'GetClientePorID?idcliente=' + datosPedidoClick.idcliente, function(data1){
	                		
	                		$('#telefonoClick').val(data1[0].telefono);
	                		$('#nombresClick').val(data1[0].nombrecliente);
	                		$('#direccionClick').val(data1[0].direccion);
	                		$('#municipioClick').val(data1[0].nombremunicipio);
	                		$('#zonaClick').val(data1[0].zona);
	                		$('#observacionDirClick').val(data1[0].observacion);
	                		$('#tiendaClick').val(data1[0].nombretienda);

							
					});
        if ( $.fn.dataTable.isDataTable( '#grid-detallepedido' ) ) {
    		dtDetallePedido = $('#grid-detallepedido').DataTable();
    	}
        $.getJSON(server + 'ConsultarDetallePedido?numeropedido=' + datosPedidoClick.idpedido, function(data1){
	                		dtDetallePedido.clear().draw();
	                		for(var i = 0; i < data1.length;i++){
								dtDetallePedido.row.add(data1[i]).draw();
							}
	                		
							
					});

        //Obtenemos la forma de pago
        $.getJSON(server + 'ObtenerFormaPagoPedido?idpedido=' + datosPedidoClick.idpedido, function(data2){
	                		$('#totalpedidoClick').val(data2[0].valortotal);
	                		$('#valorpagoClick').val(data2[0].valorformapago);
	                		var valorDevolver =  data2[0].valorformapago - data2[0].valortotal;
	                		$('#valordevolverClick').val(valorDevolver);
	                		$('#formapagoClick').val(data2[0].nombre);
	                });
     

     } );
	var idConsulta = (typeof idClienteHistorico !== 'undefined' && idClienteHistorico && idClienteHistorico != 0) ? idClienteHistorico : idCliente;
	$.getJSON(server + 'ConsultaUltimosPedidosCliente?idcliente=' + idConsulta, function(data1){
	                		
	                		dtEncabezadoPedido.clear().draw();
							for(var i = 0; i < data1.length;i++){
								dtEncabezadoPedido.row.add(data1[i]).draw();
							}
							
					});
	$('#ultimosPedidosCliente').modal('show');
}

function mostrarNotificaciones()
{
    var idConsulta = (typeof idClienteHistorico !== 'undefined' && idClienteHistorico && idClienteHistorico != 0) ? idClienteHistorico : idCliente;
    $.getJSON(server + 'ObtenerNotificacionesCliente?idcliente=' + idConsulta , function(data2){
        if(data2.pqrs == "NO")
        {

        }else
        {
            $('#pqrscliente').val(data2.pqrs);
            $('#ultimopedidocliente').val(data2.ultimopedido);
            $('#idultimopedido').val(data2.idpedido);
            $('#formapagoultpedido').val(data2.formapago);
        }
    });
    $('#modalNotificaciones').modal('show');
}

/**
 * Función modular para limpiar la información de ubicación y tienda al duplicar cliente:
 * - Limpia dirección, nomenclatura, municipio, zona, notas y coordenadas para la nueva ubicación.
 * - Desbloquea la tienda para que el asesor o el mapa asignen la correspondiente.
 * - Conserva productos del pedido, datos personales y de facturación.
 * - CONSERVA el historial de pedidos y PQRS porque pertenecen a la misma persona.
 */
function limpiarDatosClienteTraslado(nuevaTienda)
{
    $('#direccion').val('');
    $('#descDireccion').val('');
    $('#numNomen').val('');
    $('#numNomen2').val('');
    $('#num3').val('');
    $('#selectNomenclaturas').val('');
    $('#selectMunicipio').val('');
    $('#zona').val('');
    $('#observacionDir').val('');
    zonaCliente = '';
    longitud = 0;
    latitud = 0;
    distanciaTienda = 0;

    // Se desbloquea el select de tiendas para permitir cambiarla
    if (nuevaTienda) {
        $('#selectTiendas').val(nuevaTienda);
    } else {
        $('#selectTiendas').val('');
    }
    $('#selectTiendas').attr('disabled', false);

    // Resetear marcador y textos del mapa
    if (typeof clarearMapa === 'function') {
        clarearMapa();
    }
    $('#mapaTxtTiendaCobertura').text(nuevaTienda || '-');
    $('#mapaTxtDireccionRegistrada').text('Sin dirección especificada');

    // Mantenemos habilitados los botones de historial y notificaciones
    $('#ultimospedidos').attr('disabled', false);
    $('#notificaciones').attr('disabled', false);
}

function transferirCliente()
{
	var telef = ($("#telcelular").val() || $("#telefono").val() || telefono.value || "").trim();
    $("#telefono").val(telef);
    var idClienteAnterior = idCliente;
	var tempTienda = $("#selectTiendasTrasladar option:selected").val() || "";
    // Variable en la que alojamos el id de la tienda destino (opcional)
    var tienda = $("#selectTiendasTrasladar option:selected").attr('id') || "0";
    var idMunicipio = $("#selectMunicipio option:selected").attr('id') || "0";

    var tempMunicipio = "";
    var idClienteCreado = 0;
    var idClienteTienda = 0;
    var nombresEncode = encodeURIComponent(nombres.value || "");
    var apellidosEncode = encodeURIComponent(apellidos.value || "");
    var nombreCompaniaEncode = encodeURIComponent(nombreCompania.value || "");

    // Dejar la dirección completamente vacía para que se registre la nueva
    var direccionEncode = "";
    var zonaEncode = ""; 
    var observacionDirEncode = "";
    var nomenclatura = "";
	var numNomenclatura1 = "";
	var numNomenclatura2 = "";
	var num3 = "";
    var telCelular = telef;
    var email = $("#email").val() || "";
    var politicaDatos = $('#politicadatos').is(':checked') ? "S" : "N";

    // Procesamos los datos de Facturación
    var clienteSinIden = $('#clientesinidentificar').is(':checked') ? "S" : "N";
    var emailFact = "";
    var idTipoPersona = 0;
    var identificacion = "";
    if(clienteSinIden == "N")
    {
        emailFact = $("#emailfact").val() || "";
        idTipoPersona = $("#selectTipoPersona option:selected").val() || 0;
        identificacion = $("#identificacion").val() || "";
    }

    // 1. Crear el nuevo registro del cliente duplicado en el servidor central (DB MySQL)
    $.ajax({ 
        url: server + 'ActualizarCliente?telefono=' + telef + "&nombres=" + nombresEncode + "&apellidos=" + apellidosEncode + "&nombreCompania=" + nombreCompaniaEncode +  "&direccion="  + direccionEncode  + "&tienda=" + encodeURIComponent(tempTienda) +  "&zona=" + zonaEncode + "&observacion=" + observacionDirEncode + "&municipio=" + tempMunicipio + "&longitud=0&latitud=0&distanciatienda=0&memcode=0&idcliente=0&idnomenclatura=0&numnomenclatura1=&numnomenclatura2=&num3=&telefonocelular=" + telCelular + "&email=" + encodeURIComponent(email) + "&politicadatos=" + politicaDatos + "&clientesiniden=" + clienteSinIden + "&emailfact=" + encodeURIComponent(emailFact) + "&idtipopersona=" + idTipoPersona + "&identificacion=" + encodeURIComponent(identificacion), 
        dataType: 'json', 
        async: false, 
        success: function(data){
            if (data && data.length > 0 && data[0].idcliente) {
                idClienteCreado = data[0].idcliente;
                idCliente = idClienteCreado;
                if (idClienteAnterior && idClienteAnterior !== 0) {
                    idClienteHistorico = idClienteAnterior;
                }
            }
        },
        error: function(xhr, status, error) {
            console.error("Error creando cliente duplicado en central:", error);
        }
    });

    if (!idClienteCreado || idClienteCreado === 0) {
        if (typeof Swal !== 'undefined') {
            Swal.fire({
                position: 'center',
                icon: 'error',
                title: 'Error al duplicar cliente',
                text: 'No se pudo crear el registro duplicado en la base de datos central.',
                confirmButtonColor: '#e11d48'
            });
        } else {
            alert('No se pudo crear el registro duplicado en la base de datos.');
        }
        return;
    }

    // 2. Si ya existe un pedido en curso en base de datos (# PEDIDO > 0), reasignarlo en BD al nuevo cliente duplicado
    if (typeof idPedido !== 'undefined' && idPedido && idPedido > 0 && idClienteCreado > 0) {
        var idTienDest = "0";
        if (tienda && tienda !== "0" && !isNaN(tienda)) {
            idTienDest = String(tienda);
        } else {
            var idOpt = $("#selectTiendas option:selected").attr('id');
            if (idOpt && !isNaN(idOpt)) {
                idTienDest = String(idOpt);
            }
        }
        $.ajax({
            url: server + 'RealizarCambiosPedido?idtienda=' + idTienDest + '&idpedido=' + idPedido + '&idcliente=' + idClienteCreado,
            dataType: 'json',
            async: false,
            success: function(rCambio) {
                console.log("Pedido " + idPedido + " reasignado a nuevo cliente " + idClienteCreado, rCambio);
            },
            error: function(err) {
                console.warn("Aviso en RealizarCambiosPedido:", err);
            }
        });
        $('#IdCliente').val(idClienteCreado);
    }

    // 3. Limpieza selectiva: limpia dirección/tienda/mapa pero conserva productos, identidad e historial
    limpiarDatosClienteTraslado(tempTienda);

    // 4. Cerrar inmediatamente el modal y forzar remoción de cualquier backdrop para evitar pantalla bloqueada
    $('#transCliente').modal('hide');
    $('body').removeClass('modal-open');
    $('.modal-backdrop').remove();
    $("#selectTiendasTrasladar").val('');
    $('#transferircliente').attr('disabled', false);

    // 5. Refrescar el DataTable de clientes, paginar hasta el nuevo cliente y seleccionarlo automáticamente
    if ($.fn.dataTable.isDataTable('#grid-clientes')) {
        var tblClientes = $('#grid-clientes').DataTable();
        $.getJSON(server + 'GetCliente?telefono=' + telef, function(data1) {
            if (data1 && Array.isArray(data1)) {
                tblClientes.clear();
                for(var i = 0; i < data1.length; i++){
                    tblClientes.row.add(data1[i]);
                }
                tblClientes.draw();

                // Buscar el nuevo cliente duplicado en la lista recibida
                var nuevoClienteObj = null;
                var nuevoClienteIdx = -1;
                for (var i = 0; i < data1.length; i++) {
                    if (data1[i].idCliente == idClienteCreado) {
                        nuevoClienteObj = data1[i];
                        nuevoClienteIdx = i;
                        break;
                    }
                }
                // Si no coincidió exactamente por ID, tomar el que tenga dirección vacía o el último
                if (!nuevoClienteObj && data1.length > 0) {
                    for (var j = data1.length - 1; j >= 0; j--) {
                        if (!data1[j].direccion || data1[j].direccion.trim() === "") {
                            nuevoClienteObj = data1[j];
                            nuevoClienteIdx = j;
                            break;
                        }
                    }
                }

                // Navegar en la paginación de la tabla hasta la página donde quedó el nuevo cliente
                if (nuevoClienteIdx >= 0) {
                    var pageLen = tblClientes.page.len() || 10;
                    var targetPage = Math.floor(nuevoClienteIdx / pageLen);
                    tblClientes.page(targetPage).draw(false);

                    // Resaltar visualmente la fila en la página visible
                    $('#grid-clientes tbody tr').removeClass('cliente-fila-activa');
                    tblClientes.rows({ page: 'current' }).every(function() {
                        var d = this.data();
                        if (d && nuevoClienteObj && d.idCliente == nuevoClienteObj.idCliente) {
                            $(this.node()).addClass('cliente-fila-activa');
                        }
                    });
                }

                // Pasar automáticamente los datos del nuevo cliente al formulario
                if (nuevoClienteObj) {
                    idCliente = nuevoClienteObj.idCliente;
                    $('#IdCliente').val(idCliente);
                    if (idClienteAnterior && idClienteAnterior !== 0) {
                        idClienteHistorico = idClienteAnterior;
                    }

                    // Datos personales del cliente
                    $('#nombres').val(nuevoClienteObj.nombre || '');
                    $('#apellidos').val(nuevoClienteObj.apellido || '');
                    $('#nombreCompania').val(nuevoClienteObj.nombrecompania || '');
                    var celCliente = nuevoClienteObj.telefonocelular || nuevoClienteObj.telefono || telef;
                    $('#telcelular').val(celCliente);
                    $('#telefono').val(celCliente);
                    $('#email').val(nuevoClienteObj.email || '');

                    // Facturación electrónica
                    if (nuevoClienteObj.clientesiniden == 'N') {
                        $('#clientesinidentificar').prop('checked', false);
                        $('#emailfact').val(nuevoClienteObj.emailfact || '').attr('disabled', false);
                        $('#selectTipoPersona').val(nuevoClienteObj.idtipopersona || 0).attr('disabled', false);
                        $('#identificacion').val(nuevoClienteObj.identificacion || '').attr('disabled', false);
                    } else {
                        $('#clientesinidentificar').prop('checked', true);
                        $('#emailfact').val('').attr('disabled', true);
                        $('#selectTipoPersona').val(0).attr('disabled', true);
                        $('#identificacion').val('').attr('disabled', true);
                    }

                    // Política de datos
                    if (nuevoClienteObj.politicadatos == 'S') {
                        $('#politicadatos').prop('checked', true);
                    } else {
                        $('#politicadatos').prop('checked', false);
                    }

                    // Fecha de nacimiento
                    if (nuevoClienteObj.fechanacimiento) {
                        var dateNaci = new Date(nuevoClienteObj.fechanacimiento + " 12:00:00 GMT-0500");
                        $("#fechanaci").datepicker('setDate', dateNaci);
                    } else {
                        $("#fechanaci").val("");
                    }

                    // Asignar tienda destino si fue seleccionada, y habilitar el selector
                    var tiendaDest = (nuevoClienteObj.tienda || tempTienda || '').trim();
                    if (tiendaDest) {
                        $("#selectTiendas").val(tiendaDest);
                    } else {
                        $("#selectTiendas").val('');
                    }
                    $('#selectTiendas').attr('disabled', false);

                    // Dejar dirección limpia y lista para captura de la nueva ubicación
                    $('#direccion').val('');
                    $('#descDireccion').val('');
                    $('#numNomen').val('');
                    $('#numNomen2').val('');
                    $('#num3').val('');
                    $('#selectNomenclaturas').val('');
                    $('#selectMunicipio').val('');
                    $('#zona').val('');
                    $('#observacionDir').val('');
                    zonaCliente = '';
                    longitud = 0;
                    latitud = 0;
                    distanciaTienda = 0;

                    // Resetear vista del mapa ArcGIS
                    if (typeof clarearMapa === 'function') {
                        clarearMapa();
                    }
                    $('#mapaTxtTiendaCobertura').text(tiendaDest || '-');
                    $('#mapaTxtDireccionRegistrada').text('Sin dirección especificada');
                    $('#validaDir').prop('checked', false);
                    if (typeof actualizarModoDireccionUI === 'function') {
                        actualizarModoDireccionUI();
                    }
                }
            }
        });
    }

    // 6. Si hay un pedido en curso, refrescar su detalle para asegurar que la tabla del carrito esté intacta
    if (typeof idPedido !== 'undefined' && idPedido && idPedido > 0 && typeof consultarDetallePedido === 'function') {
        consultarDetallePedido(idPedido);
    }

    // 7. Notificación elegante de confirmación
    if (typeof Swal !== 'undefined') {
        Swal.fire({
            position: 'center',
            icon: 'success',
            title: 'Cliente Duplicado y Seleccionado',
            html: '<p style="font-size:14px;color:#334155;margin:0 0 8px;">Se creó el nuevo registro (ID: <b>' + idClienteCreado + '</b>) y se seleccionó automáticamente en el formulario.</p><p style="font-size:13px;color:#2563eb;font-weight:600;margin:0;">Por favor ingresa la nueva dirección de entrega y tienda.</p>',
            confirmButtonText: 'Continuar',
            confirmButtonColor: '#2563eb',
            allowOutsideClick: false
        }).then(function() {
            $('body').removeClass('modal-open');
            $('.modal-backdrop').remove();
            $('#direccion').focus();
        });
    } else {
        alert('Cliente duplicado y seleccionado correctamente (ID: ' + idClienteCreado + '). Por favor ingresa la nueva dirección de entrega.');
        $('body').removeClass('modal-open');
        $('.modal-backdrop').remove();
        $('#direccion').focus();
    }
}

function mostrarTransferirCliente()
{
    $('body').removeClass('modal-open');
    $('.modal-backdrop').remove();
    $('#transCliente').off('hidden.bs.modal').on('hidden.bs.modal', function () {
        $('body').removeClass('modal-open');
        $('.modal-backdrop').remove();
    });
    $('#transCliente').modal('show');
}

//Método que se encarga de limpiar la información de los pedidos clientes cada vez que se da sobre el botón consultar
function limpiarModalOtrosPedidos()
{
	$('#NumPedidoClick').val('');
    $('#ClienteClick').val('');
    $('#estadopedidoClick').val('');
    $('#estadotiendaClick').val('');
    $('#numpedidotiendaClick').val('');
    $('#telefonoClick').val('');
	$('#nombresClick').val('');
	$('#direccionClick').val('');
	$('#municipioClick').val('');
	$('#zonaClick').val('');
	$('#observacionDirClick').val('');
	$('#tiendaClick').val('');
	dtDetallePedido.clear().draw();
	$('#totalpedidoClick').val('');
	$('#valorpagoClick').val('');
	$('#valordevolverClick').val('');
	$('#formapagoClick').val('');
}

function ingresarCodigoPromocion()
{
    if(dtOferta.data().count() > 0)
    {
        $.alert('No se puede tener más de una oferta para un mismo pedido, si desea puede borrar la actual y seleccionar una nueva.');
        return;
    }
    $('#registrarOferta').modal('show');
}


function salirCodigoPromocion()
{
    $('#registrarOferta').modal('hide');
}

function validarCodigoPromocion()
{
    //Realizamos un limpiado de los campos
    limpiarCamposOfertaInc();
    //Capturamos el código promocional que vamos a validar
    var codigoPromocional = $('#codigopromocional').val();
    $.ajax({ 
                url: server + 'GetValidarCodigoPromocional?codigopromocional='+ encodeURIComponent(codigoPromocional) + '&canal=C&idpedido=' + idPedido , 
                dataType: 'json',
                type: 'get', 
                async: false, 
                success: function(data2)
                {
                    if(data2.respuesta == 'OK')
                    {
                        if(data2.utilizado == 'N')
                        {
                            $('#estadocodigo').val('CÓDIGO PROMOCIONAL DISPONIBLE');
                            $('#usarcodigo').attr('disabled', false);

                        } else if(data2.utilizado == 'S')
                        {
                            $('#estadocodigo').val('CÓDIGO PROMOCIONAL YA UTILIZADO');
                            $('#usarcodigo').attr('disabled', true);
                        }
                        $('#ingresooferta').val(data2.ingresooferta);
                        $('#usooferta').val(data2.usooferta);
                        $('#redparcial').val(data2.redparcial);
                        $('#saldo').val(data2.saldo);
                    }
                    else if(data2.respuesta == 'NOK')
                    {
                        $('#estadocodigo').val(data2.motivo ? data2.motivo : (data2.mensaje ? data2.mensaje : 'CÓDIGO PROMOCIONAL NO EXISTE'));
                        $('#usarcodigo').attr('disabled', true);
                    }else if(data2.respuesta == 'VEN')
                    {
                        $('#estadocodigo').val(data2.motivo ? data2.motivo : 'CÓDIGO PROMOCIONAL ESTA VENCIDO');
                        $('#ingresooferta').val(data2.ingresooferta);
                        $('#usooferta').val(data2.usooferta);
                        $('#fechacaducidad').val(data2.fechacaducidad);
                        $('#usarcodigo').attr('disabled', true);
                    }else if(data2.respuesta == 'NOAPLICA')
                    {
                        $('#estadocodigo').val('NO SE PUEDE COMBINAR CON PROMOCIONES');
                        $('#usarcodigo').attr('disabled', true);
                        $.alert(data2.motivo);
                    }
                } 
            });
}

function limpiarCamposOferta()
{
    $('#estadocodigo').val('');
    $('#ingresooferta').val('');
    $('#usooferta').val('');
    $('#codigopromocional').val('');
    $('#fechacaducidad').val('');                           
}

function limpiarCamposOfertaInc()
{
    $('#estadocodigo').val('');
    $('#ingresooferta').val('');
    $('#usooferta').val('');                                    
}

function incluirCodigo()
{
    //Capturamos el código promocional que vamos a validar
    var codigoPromocional = $('#codigopromocional').val();
    $.ajax({ 
                url: server + 'GetValidarCodigoPromocional?codigopromocional='+ encodeURIComponent(codigoPromocional) + '&canal=C&idpedido=' + idPedido, 
                dataType: 'json',
                type: 'get', 
                async: false, 
                success: function(data2)
                {
                    if(data2.respuesta == 'OK')
                    {
                        if(data2.utilizado == 'N')
                        {
                            codigoPromocionAplicado = codigoPromocional;
                            if(data2.tipooferta == 'C')
                            {
                                //En este punto realizaríamos la inclusión de la oferta pero necesitamos recuperar la inforamción de dicha oferta
                                idOfertaClienteActual = data2.idofertacliente;
                                motivoDescuento = "Uso de código promocional " + codigoPromocional;
                                 $.ajax({ 
                                    url: server + 'GetCodigoPromocional?idofertacliente='+ data2.idofertacliente , 
                                    dataType: 'json',
                                    type: 'get', 
                                    async: false, 
                                    success: function(data3)
                                    {
                                        var ofertaCliente = data3[0];
                                        dtOferta.row.add({
                                            "idofertacliente": ofertaCliente.idofertacliente,
                                            "codigopromocion": ofertaCliente.codigopromocion,
                                            "nombreoferta": ofertaCliente.nombreoferta,
                                            "nombrecliente": ofertaCliente.nombrecliente
                                        }).draw();
                                        //En este punto vamos a realizar el llenado del descuento de acuerdo a la oferta
                                        $.ajax({ 
                                                url: server + 'CRUDOferta?idoperacion=4&idoferta='+ ofertaCliente.idoferta , 
                                                dataType: 'json',
                                                type: 'get', 
                                                async: false, 
                                                success: function(data4)
                                                {
                                                   //Fijamos el valor de la Excepcion asociada a la oferta
                                                   var oferta = data4[0];
                                                   idExcepcionOferta = oferta.idexcepcion;
                                                   if(ofertaCliente.redparcial == 'S')
                                                   {
                                                        descuentoPesos = ofertaCliente.saldo;
                                                   }else
                                                   {
                                                        descuentoPesos = oferta.descuentofijovalor;
                                                   }
                                                   descuentoPorcentaje = oferta.descuentofijoporcentaje;
                                                   validarDescuentoOferta();
                                                   limpiarCamposOferta();
                                                   $('#usarcodigo').attr('disabled', true);
                                                } 
                                            });
                                        
                                    } 
                                });
                            }else if(data2.tipooferta == 'A')
                            {
                                 dtOferta.row.add({
                                    "idofertacliente": "0",
                                    "codigopromocion": codigoPromocional,
                                    "nombreoferta": "OFERTA ABIERTA",
                                    "nombrecliente": "OFERTA ABIERTA"
                                }).draw();
                                //En este punto vamos a realizar el llenado del descuento de acuerdo a la oferta
                                $.ajax({ 
                                        url: server + 'CRUDOferta?idoperacion=4&idoferta='+ data2.idoferta , 
                                        dataType: 'json',
                                        type: 'get', 
                                        async: false, 
                                        success: function(data4)
                                        {
                                           //Fijamos el valor de la Excepcion asociada a la oferta
                                           var oferta = data4[0];
                                           idExcepcionOferta = oferta.idexcepcion;
                                           descuentoPesos = oferta.descuentofijovalor;
                                           descuentoPorcentaje = oferta.descuentofijoporcentaje;
                                           validarDescuentoOferta();
                                           limpiarCamposOferta();
                                           $('#usarcodigo').attr('disabled', true);
                                        } 
                                });
                            }
                        } else if(data2.utilizado == 'S')
                        {
                            
                        }
                        
                        
                    }
                    else if(data2.respuesta == 'NOK')
                    {
                        $('#estadocodigo').val(data2.motivo ? data2.motivo : (data2.mensaje ? data2.mensaje : 'CÓDIGO PROMOCIONAL NO EXISTE'));
                        
                    }
                    else if(data2.respuesta == 'NOAPLICA')
                    {
                        $.alert(data2.motivo);
                    }
                    $('#registrarOferta').modal('hide');
                }

    });
}

//¿El código aplicado se puede combinar con lo que hoy lleva el pedido? Si no, avisa por qué.
function codigoPermiteElPedido(codigo)
{
    var permite = false;
    $.ajax({
        url: server + 'GetValidarCodigoPromocional?accion=acumulacion&codigopromocional=' + encodeURIComponent(codigo) + '&idpedido=' + idPedido,
        dataType: 'json',
        type: 'get',
        async: false,
        success: function(data)
        {
            if(data.respuesta == 'OK')
            {
                permite = true;
            }else
            {
                $.alert(data.motivo ? data.motivo : 'No fue posible validar el código promocional.');
            }
        },
        error: function()
        {
            $.alert('No fue posible validar el código promocional. Intente de nuevo o quite la oferta.');
        }
    });
    return permite;
}

function eliminarCodigoPromocion()
{
    if(dtOferta.data().count() > 0)
    {
        if ( $.fn.dataTable.isDataTable( '#grid-oferta' ) ) {
            table = $('#grid-oferta').DataTable();
            table.clear().draw();
            descuentoPesos = 0;
            descuentoPorcentaje = 0;
            idOfertaClienteActual = 0;
            idExcepcionOferta = 0;
        }
    }else
    {
        $.alert('No hay ofertas ingresadas para eliminar.');
    }
}

//Método que una vez creado
function enviarNotificacionWompi(idLink, idCliNoti, linkPago, idFormaPago, idPed)
{
    $.getJSON(server + 'RealizarNotificacionWompi?idlink='+ idLink +'&idcliente='+ idCliNoti + '&linkpago=' + linkPago + '&idformapago=' + idFormaPago + '&idpedido=' + idPed , function(data1){
        var respuesta = data1[0].respuesta;
    });
}


//Este método tendrá como objetivo realizar cambios en el contenido para prevenir posibles fallas en la búsqueda de la dirección
function validarNumNomen()
{
    var nuevoValor = "";
    //Para nuestra división geográfica puede ser una letra o letras o la palabra sur
    var numNom= jQuery("#numNomen").val();
    var arraySep = numNom.split(' ');
    var strTemp = "";
    var strTemp2 = "";
    var strTemp3 = "";
    if(arraySep.length > 0)
    {
        strTemp = arraySep[0];
        if(arraySep.length == 1)
        {
            //Si todo está junto no tenemos problema a excepción de que la palabra sur este pegada
            //Si el valor retornado es -1 es porque no tiene la palabra sur
            strTemp = strTemp.toUpperCase();
            var encSur = strTemp.indexOf('SUR');
            if(encSur == -1)
            {
                nuevoValor = strTemp;
            }else
            {
                //Si tiene la palabra sur pegada, debemos de separarla
                nuevoValor = strTemp.substring(0,encSur) + " " + "SUR";
            }
        }else if(arraySep.length > 1 && arraySep.length <=3)
        {
            strTemp2 = arraySep[1];
            strTemp2 = strTemp2.toUpperCase();
            var encSur2 = strTemp2.indexOf('SUR');
            if(arraySep.length == 2)
            {
                if(encSur2 >= 0)
                {
                    nuevoValor = strTemp + strTemp.substring(0 , encSur2) + " " + "SUR";
                }else
                {
                    nuevoValor = strTemp + strTemp2;
                }
                
            }else if(arraySep.length == 3)
            {
                strTemp3 = arraySep[2];
                strTemp3 = strTemp3.toUpperCase();
                var encSur3 = strTemp3.indexOf('SUR');
                if(encSur2 >= 0)
                {
                    alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 SUR, 78B SUR ");
                    return;
                }
                if(encSur3 >= 0)
                {
                    nuevoValor = strTemp + strTemp2 + " " + strTemp3;
                }else
                {
                    alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 SUR, 78B SUR ");
                    return;
                }
            }
        }else if(array.length > 3)
        {
            alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 SUR, 78B SUR ");
            return;
        }
   }else
   {
       alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 sur, 78B sur ");
       return;
   }
   jQuery("#numNomen").val(nuevoValor);
}



function salirPagina()
{
     $.ajax({ 
        url: server + 'SalirUsuarioAplicacion', 
        dataType: 'json',
        type: 'post', 
        async: false, 
        success: function(data){   
        } 
    });
    location.href = server +"Index.html";
}

//Este método tendrá como objetivo realizar cambios en el contenido para prevenir posibles fallas en la búsqueda de la dirección
function validarNumNomen2()
{
    var nuevoValor = "";
    //Para nuestra división geográfica puede ser una letra o letras o la palabra sur
    var numNom= jQuery("#numNomen2").val();
    var arraySep = numNom.split(' ');
    var strTemp = "";
    var strTemp2 = "";
    var strTemp3 = "";
    if(arraySep.length > 0)
    {
        strTemp = arraySep[0];
        if(arraySep.length == 1)
        {
            //Si todo está junto no tenemos problema a excepción de que la palabra sur este pegada
            //Si el valor retornado es -1 es porque no tiene la palabra sur
            strTemp = strTemp.toUpperCase();
            var encSur = strTemp.indexOf('SUR');
            if(encSur == -1)
            {
                nuevoValor = strTemp;
            }else
            {
                //Si tiene la palabra sur pegada, debemos de separarla
                nuevoValor = strTemp.substring(0,encSur) + " " + "SUR";
            }
        }else if(arraySep.length > 1 && arraySep.length <=3)
        {
            strTemp2 = arraySep[1];
            strTemp2 = strTemp2.toUpperCase();
            var encSur2 = strTemp2.indexOf('SUR');
            if(arraySep.length == 2)
            {
                if(encSur2 >= 0)
                {
                    nuevoValor = strTemp + strTemp.substring(0 , encSur2) + " " + "SUR";
                }else
                {
                    nuevoValor = strTemp + strTemp2;
                }
                
            }else if(arraySep.length == 3)
            {
                strTemp3 = arraySep[2];
                strTemp3 = strTemp3.toUpperCase();
                var encSur3 = strTemp3.indexOf('SUR');
                if(encSur2 >= 0)
                {
                    alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 SUR, 78B SUR ");
                    return;
                }
                if(encSur3 >= 0)
                {
                    nuevoValor = strTemp + strTemp2 + " " + strTemp3;
                }else
                {
                    alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 SUR, 78B SUR ");
                    return;
                }
            }
        }else if(array.length > 3)
        {
            alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 SUR, 78B SUR ");
            return;
        }
   }else
   {
       alert("Valor incorrecto, esperamos valores por ejemplo como 46 , 67A , 78 sur, 78B sur ");
       return;
   }
   //console.log(nuevoValor);
   jQuery("#numNomen2").val(nuevoValor);
}

//Función que permite validar que se ingrese 
function validarNum3()
{
    var numero3 = jQuery("#num3").val();
    var arraySep = numero3.split(' ');
    if(arraySep.length > 0)
    {
         if(arraySep.length > 1)
        {
            alert("Valor incorrecto, esperamos valores como 46 , 103 , 02. Si deseas colocar un complemento de la dirección más adelante lo podrás hacer.");
            jQuery("#num3").val(arraySep[0]);
            return;
        }else if(arraySep.length == 1)
        {
            if(isNaN(numero3))
            {
                alert("Valor incorrecto, esperamos valores como 46 , 103 , 57 ");
                jQuery("#num3").val('');
                return;
            }
        }
    }
    else
    { 
        alert("Valor incorrecto, esperamos valores como 46 , 103 , 02 ");
        return;
    }
}

function validarTelefonoPedidos( telef)
{
     $.getJSON(server + 'ValidarTelefono?telefono=' + telef, function(data2){
        var cantidadPedTel = data2.cantidad;
        //Si la cantidad de pedidos para el teléfono es mayor a cero  lanzaremos la alerta
        if(cantidadPedTel > 0)
        {
            $.confirm(
            {
                    'title'     : 'OJO! CON ESTE NÚMERO TELÉFONICO',
                    'content'   : 'Con este número telefónico ya hay ' + cantidadPedTel + ' pedidos registrados para hoy, por favor verifique muy bien la situación.',
                    'buttons'   : {
                        'Enterado'  : {
                            'class' : 'blue',
                            'action': function()
                            {
                            }
                        }
                    }
            });
        }
    });
}


function  obtenerClienteAlerta( telef)
{
     $.getJSON(server + 'ObtenerClienteAlerta?telefono=' + telef, function(data2){
        var mensaje = data2.mensaje;
        //Si la cantidad de pedidos para el teléfono es mayor a cero  lanzaremos la alerta
        if(mensaje != '')
        {
            //Las marcas (No desea Rappi Cargo, Posible fraude...) llegan en data2.marcas; el texto
            //libre, en data2.texto. Un servidor viejo solo manda mensaje: se muestra igual.
            var marcas = data2.marcas || [];
            var negativa = (data2.tipo_alerta == 'ALERTA_NEGATIVA');
            var positiva = (data2.tipo_alerta == 'ALERTA_POSITIVA');
            var texto = (typeof data2.texto === 'string') ? data2.texto : data2.mensaje;
            $.confirm(
            {
                    'title'     : negativa ? 'OJO! CLIENTE CON ALERTA' : 'REVISAR INFORMACIÓN DE ESTE CLIENTE',
                    'type'      : negativa ? 'red' : (positiva ? 'green' : 'blue'),
                    'typeAnimated' : true,
                    'columnClass'  : 'medium',
                    'content'   : construirHtmlAlertaCliente(marcas, texto, negativa),
                    'buttons'   : {
                        'Enterado'  : {
                            'class' : 'blue',
                            'action': function()
                            {
                            }
                        }
                    }
            });
        }
    });
}

/**
 * El cuerpo del aviso que se muestra al elegir un cliente con alerta: una etiqueta de color por
 * cada marca, lo que significa cada una, y la nota que dejó quien lo marcó. Todo el texto se
 * escapa: es texto escrito por una persona.
 */
function construirHtmlAlertaCliente(marcas, texto, negativa)
{
    function esc(t){ return String(t == null ? '' : t).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
    var colores = { N: ['#fdecea','#b71c1c'], P: ['#e6f4ea','#1e6b3a'], I: ['#e8f0fe','#1a4fa0'] };
    var html = '<div style="font-size:15px;line-height:1.5">';
    if(marcas.length > 0)
    {
        html += '<div style="margin-bottom:10px">';
        for(var i = 0; i < marcas.length; i++)
        {
            var c = colores[marcas[i].severidad] || colores.I;
            html += '<span style="display:inline-block;margin:0 6px 6px 0;padding:4px 12px;border-radius:14px;font-weight:700;background:'
                + c[0] + ';color:' + c[1] + ';border:1px solid ' + c[1] + '">' + esc(marcas[i].nombre)
                + (marcas[i].bloquea_cargo ? ' &middot; sin Rappi Cargo' : '') + '</span>';
        }
        html += '</div><ul style="margin:0 0 10px 18px;padding:0;color:#444;font-size:13px">';
        for(var j = 0; j < marcas.length; j++)
        {
            if(marcas[j].descripcion) { html += '<li>' + esc(marcas[j].descripcion) + '</li>'; }
        }
        html += '</ul>';
    }
    if(texto)
    {
        html += '<div style="padding:10px 12px;background:#f7f7f7;border-left:4px solid ' + (negativa ? '#b71c1c' : '#1a4fa0')
            + ';border-radius:3px"><b>Nota:</b> ' + esc(texto) + '</div>';
    }
    return html + '</div>';
}

//Definimos el método de aplicar Descuentos del día
function AplicarDescuentos()
{
    //Como primer paso validamos que no se tengan ofertas asignadas
    if(dtOferta.data().count() > 0)
    {
        $.alert('No se pueden aplicar descuentos ya que el pedido tiene ofertas asignadas');
        return;
    }
    //Validamos que la variable de descuento no tenga otro valor
    if(descuentoPedido > 0 )
    {
        $.alert('Al parecer ya hay un descuento solicitado, no se pueden solicitar más descuentos');
        return;
    }
    //Llamamos el servicio para realizar el cálculo del descuento que le aplica al pedido
    $.getJSON(server + 'ObtenerDescuentoDiarioPedido?idpedido=' + idPedido, function(data2){
        descuentoPedido = data2.descuento;
        motivoDescuento = data2.motivodescuento;
        validarDescuentosGenerales();
        $("#verDescuentoPedido").val(descuentoPedido);
        $("#verMotivoDescuento").val(motivoDescuento);
    });
}

function recuperarFormasDePago()
{
    var idTipPed = $("#selectTipoPedido option:selected").attr('id');
    var tipoPago = "";
    for(var i = 0; i < tiposPedido.length;i++)
    {
        var cadaId = tiposPedido[i].idtipopedido;
        if(idTipPed == cadaId)
        {
            tipoPago = tiposPedido[i].tipopago;
            break;
        }
    }
    //Posteriormente realizamos la obtención de las formas de pago
    getFormasPago(tipoPago);
    
}

//Método que define las acciones cuando hay un cambio en la forma de pago para tenerla en el change y en cualquier otra parte
function cambioFormaPago()
{
    //Tomamos el idformapago seleccionado
    var idformapago =  $("#selectformapago").val();
    var tipoForma = "";
    //console.log(formas);
    if(formas != undefined)
    {
        for(var i = 0; i < formas.length;i++)
        {
            var cadaForma  = formas[i];
            if(idformapago == cadaForma.idformapago)
            {
                //Realizmos primero la validacion de si se tienen los datos para una forma de pago virtual
                if(cadaForma.virtual == 'S')
                {
                    //Validaremos que se haya ingresado el telefono celular y el correo electrónico
                    var telCelular = $("#telcelular").val();
                    //var email = $("#email").val();
                    var politicaDatos = "N";
                    if($('#politicadatos').is(':checked'))
                    {
                        politicaDatos = "S";
                    }
                    if((telCelular == '') || (politicaDatos == 'N'))
                    {
                        $("#selectformapago").val(1);
                        if (window.ReemplazoPagoVirtualLegacy) { ReemplazoPagoVirtualLegacy.toggle(false); }
                        $.alert("CUIDADO! Si la forma de pago es virtual debe tener diligenciado el teléfono celular y aceptar nuestra política de manejo de datos.");
                        return;
                    }
                }
                if (window.ReemplazoPagoVirtualLegacy)
                {
                    ReemplazoPagoVirtualLegacy.toggle(cadaForma.virtual == 'S');
                }
                if(cadaForma.tipoformapago == 'TRANSFERENCIA' || cadaForma.tipoformapago == 'PAGO-ONLINE')
                {
                    $("#valorpago").val($("#totalpedido").val());
                    $("#valordevolver").val("0");
                    $('input:radio[name=requiereDevuelta]')[0].checked = true;
                    $('#valorpago').attr('disabled', true);
                    $('input:radio[name=requiereDevuelta]').attr('disabled', true);
                }
                else
                {
                    $('#valorpago').attr('disabled', false);
                    $('input:radio[name=requiereDevuelta]').attr('disabled', false);
                }
                break;
            }
            
        }
    }
}


function fijarCoordenadasManualmente(lat, lon)
{
    latitud = lat;
    longitud = lon;
}

function seleccionarOpcionDomicilio(el, e) {
    if (!el) return;
    var radio = el.querySelector('input[type="radio"]');
    if (!radio) return;

    var evt = e || window.event;
    if (evt && evt.target === radio) {
        // el radio ya fue marcado por clic directo
    } else {
        radio.checked = true;
    }

    var form = el.closest('form') || el.parentNode;
    if (form) {
        var cards = form.querySelectorAll('.radio-card-domicilio');
        for (var i = 0; i < cards.length; i++) {
            cards[i].classList.remove('active');
        }
    }
    el.classList.add('active');
    $(radio).trigger('change');
}

function validarCostoDomicilio()
{
    var valorSeleccionado = $("input:radio[name=costodomicilio]:checked").val();
    if (valorSeleccionado === undefined || valorSeleccionado === null || valorSeleccionado === "")
    {
        alert("Por favor seleccione una opción de domicilio (o 'No agregar') para continuar.");
        return;
    }

    var indicador = false;
    var codProdDomi = 0;
    var idDetallePedDomi = 0;
    if (valorSeleccionado == "0")
    {
        $('#modalCostoDomicilio').modal('hide');
    }else if (valorSeleccionado == "246")
    {
        indicador = true;
        codProdDomi = 246;
    }else if (valorSeleccionado == "247")
    {
        indicador = true;
        codProdDomi = 247;
    }
    if(indicador)
    {
        //Sacamos los valores de pedido
        var valorunitario;
        var valortotal;
        var nombreProdDomi = "";
        for(var i = 0; i < productos.length;i++){
            var cadaProdu  = productos[i];
            if (cadaProdu.idproducto == codProdDomi )
            {
                valorunitario = cadaProdu.preciogeneral;
                valortotal = valorunitario;
                nombreProdDomi = cadaProdu.nombre;
            }
        }

        var respuesta;
        $.ajax({ 
                    url: server + 'InsertarDetallePedido?idproducto=' + codProdDomi + "&idpedido=" + idPedido +"&especialidad1=" + "" +  "&cantidad=1"  + "&especialidad2=" + "" + "&valorunitario=" + valorunitario + "&valortotal=" + valortotal + "&adicion=" + "" + "&observacion=" + ""+"&idsabortipoliquido=0" +"&idexcepcion=0" + "&modespecialidad1=" + "&modespecialidad2=", 
                    dataType: 'json', 
                    async: false, 
                    success: function(data){ 
                        respuesta = data[0];
                        idDetallePedDomi = respuesta.iddetallepedido;
                        
                    } 
        });

        table = $('#grid-pedido').DataTable();

        if (idDetallePedDomi > 0 )
        {
            table.row.add( {
                "iddetallepedido": idDetallePedDomi,
                "numitem": contadorItem,
                "pizza":       "",
                "otroprod":   nombreProdDomi,
                "cantidad":    1,
                "especialidad1": "",
                "especialidad2": "",
                "liquido": "",
                "observacion": "",
                "adicion": "",
                "valorunitario": valorunitario,
                "valortotal": valortotal,
                "accion":'<button type="button" class="btn btn-danger btn-xs" onclick="eliminarDetallePedido(' + idDetallePedDomi + ')"><i class="fas fa-trash-alt fa-2x"></i></button>',
                "accion2":'<button type="button" class="btn btn-warning btn-xs" onclick="duplicarDetallePedido(' + idDetallePedDomi + ')"><i class="fas fa-copy fa-2x"></i></button>'
            } ).draw();
        }
        contadorItem = contadorItem + 1;
        //En este punto sacamos el valor total con el fin de no sumarlo dos veces
        totalpedido  = totalpedido + valortotal;
        totalpedidogeneral = totalpedidogeneral + valortotal;
        $('#totalpedido').val(totalpedido);
        if ($("input:radio[name=requiereDevuelta]:checked").val() == "completo")
        {
            $("#valorpago").val(totalpedido);
        }
        $("#valordevolver").val($("#valorpago").val() - $("#totalpedido").val() );
        $('#modalCostoDomicilio').modal('hide');
    }
}

function validarVentaEmpresarial()
{
    $.getJSON(server + 'MarcarPedidoEmpresarial?idpedido=' + idPedidoEmpresarial, function(data1){
        idPedidoEmpresarial = 0;
    });
    $('#modalVentaEmpresarial').modal('hide');
}

function validarVentaNoEmpresarial()
{
    idPedidoEmpresarial = 0;
    $('#modalVentaEmpresarial').modal('hide');
}


//Código incluido para la validación del email
const validateEmail = (email) => {
  return email.match(
    /^(([^<>()[\]\\.,;:\s@\"]+(\.[^<>()[\]\\.,;:\s@\"]+)*)|(\".+\"))@((\[[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\])|(([a-zA-Z\-0-9]+\.)+[a-zA-Z]{2,}))$/
  );
};

const validate = () => {
  const $result = $('#resultemail');
  const email = $('#email').val();
  $result.text('');

  if(validateEmail(email)){
    $result.text(email + ' ES VÁLIDO.');
    $result.css('color', 'green');
  } else{
    $result.text(email + ' ES INVÁLIDO.');
    $result.css('color', 'red');
  }
  return false;
}

function validarIdentificacion()
{

    if(!$('#clientesinidentificar').is(':checked'))
    {
        var identificacion = $("#identificacion").val();
        var idTipoPersona = $("#selectTipoPersona option:selected").val();
        if (!/^([0-9])*$/.test($("#identificacion").val()))
        {
          $.alert("El valor " + $("#identificacion").val() + " tiene caracteres que no son digitos, por favor corregir.");
        }
        if(idTipoPersona == 1)
        {
            var lngIden = $("#identificacion").val().length;
            if(lngIden != 9)
            {
                $.alert("Ten Cuidado!! la identificación " + $("#identificacion").val() + " es de tipo PERSONA JURÍDICA y no tiene 9 carácteres, puedes continuar si lo deseas.");
            }
        }
    }
}

//Método creado para la validación de la inclusión al plan de fidelización Club Pizza Americana
function incluirFidelizacion()
{
    //Validamos que el cliente ya tiene que estar creado para poder ser incluido en el programado
    if(idCliente == 0)
    {
        $.alert('Para incluir al cliente en el CLUB Pizza Americana, el cliente debe existir en la base de datos, Si el cliente es NUEVO debes primero tomar los datos del cliente y agregar por lo menos un producto al pedido!');
    }else
    {
        //Tomaremos validaremos los valores que requerimos para la creación en el Sales Manago e inclusión en programa de fidelización
        if ((($("#email").val()=='') || ($("#apellidos").val()=='') || ($("#nombres").val()=='') || ($("#direccion").val()=='') || ($("#telcelular").val()=='')))
        {
            $.alert('Para ser incluido en el programa debe tener: nombres, apellidos, dirección, telefono celular y correo.');
        }else 
        {
            //Se realiza llamado a servicio para inclusión en programa de fidelización
            var nombresEncode = encodeURIComponent($("#nombres").val());
            var apellidosEncode = encodeURIComponent($("#apellidos").val());
            var direccionEncode = encodeURIComponent($("#direccion").val());
            $.ajax({ 
                        url: server + 'IncluirFidelizacionSalesManago?telefonocelular=' + $("#telcelular").val() + "&nombres=" + nombresEncode + "&apellidos=" + apellidosEncode + "&direccion="  + direccionEncode   + "&email=" + $("#email").val(), 
                        dataType: 'json', 
                        async: false, 
                        success: function(data){ 

                        } 
            });
            //
            $.ajax({ 
                        url: server + 'ServiciosClienteFidelizacion?idoperacion=1&correo='+ $("#email").val(), 
                        dataType: 'json', 
                        async: false, 
                        success: function(data){ 
                            if(data.respuesta)
                            {
                                $.alert('El cliente ya existe en el programa de fidelizacion.');
                                return;
                            }
                            else 
                            {
                                $.ajax({ 
                                            url: server + 'ServiciosClienteFidelizacion?idoperacion=2&correo='+ $("#email").val() +'&canal=CONTACT', 
                                            dataType: 'json', 
                                            async: false, 
                                            success: function(data){ 
                                                if(data.respuesta)
                                                {
                                                    $.alert('El cliente FUE INGRESADO al programa de fidelización.');
                                                    return;
                                                }
                                                else 
                                                {
                                                    $.alert('HUBO UN ERROR y el cliente no fue ingresado al programa de fidelización.');
                                                }
                                                
                                            } 
                                });
                            }
                            
                        } 
            });
        }
    }
}

function RedimirPuntos()
{
    if((totalpuntospedido - puntosredimidos) > 0)
    {
        if($("#email").val() == '')
        {
            $.alert('El cliente debe tener un correo en sus datos para poder realizar la redención.');
            return;
        }else 
        {
            $('#modalRedimirPuntosPrograma').modal('show');
            $('#correoclienteprograma').val($("#email").val());
            $('#puntosaredimir').val(totalpuntospedido - puntosredimidos);
            $('#continuarredencion').attr('disabled', true);

        }
        
    }else{
        $.alert('No hay puntos pendientes por redimir.');
    }
    
}

function salirRedencion()
{
    $('#modalRedimirPuntosPrograma').modal('hide');
}

//Método que se encarga de validar si el cliente tiene puntos suficientes y de enviar al cliente los puntos correspondientes
function enviarCodigoRedencion()
{
    puntosProcesoRedencion = totalpuntospedido - puntosredimidos;
    $.getJSON(server + 'ValidarRedencionPuntos?correo=' + $('#correoclienteprograma').val() +'&puntosredimir=' + puntosProcesoRedencion, function(data1){
            respuesta = data1;
            if(respuesta.respuesta == 'NOK')
            {
                $.alert('El cliente no existe en el plan de fidelización.');
                return;
            }
            var puntosCliente = Math.round(parseFloat(respuesta.puntos) || 0);
            if(puntosCliente < puntosProcesoRedencion)
            {
                $.alert('El cliente tiene ' + respuesta.puntos + " y requiere redimir " + puntosProcesoRedencion  + " por lo tanto no tiene puntos suficientes.");
                return;
            }
            //En este punto sino ha retornado se podrá enviar el código de redención y se avisará que fue enviado y se espera la respuesta del cliente
            var fechaSistema = obtenerFechaFormatoBD();
            $.getJSON(server + 'CrearCodigoValidarRedencionPuntos?correo=' + $('#correoclienteprograma').val() +'&puntosredimir=' + puntosProcesoRedencion + '&fechasistema=' + fechaSistema, function(data2){
                    var respuesta2 = data2;
                    if(respuesta2 != '')
                    {
                         $.alert('Se ha enviado el código para la redención al correo electrónico del cliente por favor, solicitarlo y escribirlo para validación.');
                         $('#validarcodigoverificacion').attr('disabled', false);
                         $('#enviarcodigoredencion').attr('disabled', true);
                    }

            });

    });

}

function validarCodigoVerificacion()
{
    var codigoValidar = $('#codigoverificacion').val();
    if(codigoValidar == '')
    {
         $.alert('Debe ingresar el código para validar si es posible o no realizar la redención de puntos.');
         return;
    }
    var fechaSistema = obtenerFechaFormatoBD();
    $.getJSON(server + 'ValidarExistenciaCodigoRedencion?correo=' + $('#correoclienteprograma').val() +'&codigo=' + codigoValidar + '&fechasistema=' + fechaSistema, function(data1){
            var respuesta1 = data1;
            if(respuesta1.respuesta)
            {
                $('#continuarredencion').attr('disabled', false);
                //Al acertar no decia nada y el boton parecia muerto: solo habilitaba
                //CONTINUAR en silencio. El mensaje evita que se le siga dando clic.
                $.alert('Codigo correcto. Ya puede presionar CONTINUAR para aplicar la redencion.');
            }else 
            {
                $.alert('La validación del código fue incorrecta.');
            }

    });
}

function continuarRedencion()
{
    //Hacemos la redención de los puntos y si todo termina bien continuamos el proceso del pedido
    var fechaSistema = obtenerFechaFormatoBD();
    var codigoValidar = $('#codigoverificacion').val();
    var idtienReden = $("#selectTiendas option:selected").attr('id');
    //El cierre del modal y la suma de los puntos redimidos van DENTRO del
    //callback. Estaban afuera, y como el return de la rama de error solo sale
    //de la funcion del callback y no de continuarRedencion, se sumaban los
    //puntos y se cerraba el modal incluso cuando la redencion habia fallado:
    //el asesor veia la alerta de error pero el pedido seguia como si el
    //cliente hubiera pagado con puntos.
    $.getJSON(server + "RealizarRedencionPuntos?correo=" + $('#correoclienteprograma').val() + "&codigo=" + codigoValidar + "&puntosredimir=" + puntosProcesoRedencion + "&idtienda=" + idtienReden + "&idpedido=" + idPedido, function(data1){
            var respuesta1 = data1;
            if(respuesta1.respuesta == 'OK')
            {
                 idsRedencionPedido.push(respuesta1.idredencion);
                 puntosredimidos = puntosredimidos + puntosProcesoRedencion;
                 $('#continuarredencion').attr('disabled', true);
                 $('#codigoverificacion').val('');
                 $('#modalRedimirPuntosPrograma').modal('hide');
                 $.alert('Finalizó correctamente el proceso de REDENCIÓN!');
            }else
            {
                var detalleError = respuesta1.detalle ? '<br><br>' + respuesta1.detalle : '';
                $.alert('No se pudo finalizar la redención, comunicar al área de tecnologia!' + detalleError);
            }

    });
}

function obtenerFechaFormatoBD()
{
    const date = new Date(); // Or any other Date object
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0'); // Month is 0-indexed, so add 1
    const day = String(date.getDate()).padStart(2, '0');
    return(`${year}/${month}/${day}`);
}

function noDeseaFidelizacion()
{
    //Validamos que el cliente ya tiene que estar creado para poder ser incluido en el programado
    if(idCliente == 0)
    {
        $.alert('Para marcar el cliente como que no desea pertenecer al plan de fidelizacion, el cliente debe existir en la base de datos, Si el cliente es NUEVO debes primero tomar los datos del cliente y agregar por lo menos un producto al pedido!');
    }else
    {
        //Tomaremos validaremos los valores que requerimos para la creación en el Sales Manago e inclusión en programa de fidelización
        if ((($("#email").val()=='') || ($("#apellidos").val()=='') || ($("#nombres").val()=='') || ($("#direccion").val()=='') || ($("#telcelular").val()=='')))
        {
            $.alert('Para ser marcado como que NO DESEA PERTENECER AL PLAN DE FIDELIZACIÓN debe tener: nombres, apellidos, dirección, telefono celular y correo.');
        }else 
        {
            $.ajax({ 
                        url: server + 'ServiciosClienteFidelizacion?idoperacion=9&correo='+ $("#email").val(), 
                        dataType: 'json', 
                        async: false, 
                        success: function(data){ 
                            if(data.respuesta)
                            {
                                $.alert('El cliente ya esta marcado PARA NO PERTENECER AL PLAN DE FIDELIZACION.');
                                $('#nodeseafidelizacion').attr('disabled', true);
                                return;
                            }
                            else 
                            {
                                $.ajax({ 
                                            url: server + 'ServiciosClienteFidelizacion?idoperacion=8&correo='+ $("#email").val(), 
                                            dataType: 'json', 
                                            async: false, 
                                            success: function(data){ 
                                                if(data.respuesta)
                                                {
                                                    $.alert('El cliente FUE MARCADO como que no desea pertenecer al plan de fidelizacion');
                                                    $('#nodeseafidelizacion').attr('disabled', true);
                                                    return;
                                                }
                                                else 
                                                {
                                                    $.alert('HUBO UN ERROR y el cliente no fue marcado.');
                                                }
                                                
                                            } 
                                });
                            }
                            
                        } 
            });
        }
    }
}

$('#email').on('input', validate);

/**
 * Pinta la franja de fidelizacion del cliente.
 *
 * Una sola franja para las dos cosas que se le pueden decir a quien atiende
 * -los puntos, o la advertencia de que el cliente no quiere el plan-, porque
 * son excluyentes: o esta en el plan o no esta.
 */
function pintarAvisoFidelizacion(texto, fondo, color) {
    var aviso = $('#avisoPuntos');
    if (!texto) {
        aviso.hide();
        if (aviso.is('input')) {
            aviso.val('');
        }
        return;
    }
    if (aviso.is('input')) {
        aviso.val($('<div>').html(texto).text());
    } else {
        aviso.html(texto);
    }
    aviso.css({ 'background-color': fondo, 'color': color });
    aviso.show();
}

/**
 * Revisa la situacion del cliente en el plan de fidelizacion.
 *
 * Va asincrona. Antes eran dos consultas al central anidadas, las dos con
 * async:false, asi que el navegador se congelaba dos veces seguidas cada vez
 * que alguien escogia un cliente. Nada de lo que sigue en la pantalla depende
 * del resultado, asi que no hay razon para hacer esperar a quien esta tomando
 * el pedido.
 *
 * El correo se recibe por parametro y no se lee de la variable global datos:
 * con la consulta asincrona, para cuando responde el central el usuario ya
 * pudo haber escogido otro cliente, y el aviso quedaria hablando del anterior.
 */
function revisarFidelizacionCliente(correo) {
    pintarAvisoFidelizacion('');
    if (!correo) {
        $('#email').css('background-color', '#FFFFFF');
        return;
    }
    $.ajax({
        url: server + 'ServiciosClienteFidelizacion?idoperacion=1&correo=' + encodeURIComponent(correo),
        dataType: 'json',
        success: function (dataResp) {
            if (dataResp && dataResp.respuesta) {
                //Esta en el plan: se le muestran los puntos y los que se le vencen.
                $('#email').css('background-color', '#00FF00');
                mostrarAvisoPuntos(correo);
                return;
            }
            $('#email').css('background-color', '#FFFFFF');
            //No esta en el plan: hay que ver si fue porque dijo que no queria.
            $.ajax({
                url: server + 'ServiciosClienteFidelizacion?idoperacion=9&correo=' + encodeURIComponent(correo),
                dataType: 'json',
                success: function (dataResp2) {
                    if (dataResp2 && dataResp2.respuesta) {
                        var msgCuidado = 'CUIDADO: el cliente manifestó NO querer pertenecer al plan de fidelización.';
                        pintarAvisoFidelizacion(
                            '<i class="fas fa-exclamation-triangle" style="margin-right:6px;"></i> ' + msgCuidado,
                            '#FDE3E3', '#C21C1F');
                        if (typeof $.alert === 'function') {
                            $.alert({
                                title: 'Plan de Fidelización',
                                content: msgCuidado,
                                type: 'red',
                                buttons: {
                                    entendido: {
                                        text: 'Enterado',
                                        btnClass: 'btn-danger'
                                    }
                                }
                            });
                        }
                    } else {
                        $('#nodeseafidelizacion').attr('disabled', false);
                    }
                }
            });
        }
    });
}

/**
 * Muestra los puntos del cliente y cuales se le vencen pronto.
 *
 * Los clientes se quejan de que se enteran de que tenian puntos cuando ya se
 * les vencieron. Este aviso se lo pone delante a quien lo esta atendiendo, en
 * el momento en que trae la ficha, que es cuando se lo puede decir.
 */
function mostrarAvisoPuntos(correo) {
    if (!correo) {
        return;
    }
    $.ajax({
        url: server + 'ServiciosClienteFidelizacion?idoperacion=10&correo=' + encodeURIComponent(correo),
        dataType: 'json',
        success: function (r) {
            if (!r || !r.respuesta) {
                return;
            }
            var puntos = Math.round(r.puntos || 0);
            var porVencer = Math.round(r.porvencer || 0);
            var dias = r.dias || 60;
            if (puntos <= 0) {
                return;
            }
            if (porVencer > 0) {
                //Lo urgente primero: es lo que hay que alcanzar a decirle antes
                //de que cuelgue.
                var textoVence = 'Tiene ' + puntos + ' puntos, y ' + porVencer
                        + ' se le vencen en los proximos ' + dias + ' dias'
                        + (r.vence ? ' (desde el ' + fechaVenceLegible(r.vence) + ')' : '');
                pintarAvisoFidelizacion(
                        '<i class="fas fa-exclamation-circle" style="margin-right:6px;"></i> ' + textoVence,
                        '#FDC806', '#3A2C00');
                if (typeof $.alert === 'function') {
                    $.alert({
                        title: 'Puntos de Fidelización por Vencer',
                        content: textoVence + '.<br><br><b>¡Recuérdale al cliente que puede redimirlos en este pedido!</b>',
                        type: 'orange',
                        buttons: {
                            entendido: {
                                text: 'Enterado',
                                btnClass: 'btn-warning'
                            }
                        }
                    });
                }
            } else {
                var textoDisp = 'Tiene ' + puntos + ' puntos disponibles';
                pintarAvisoFidelizacion(
                        '<i class="fas fa-check-circle" style="margin-right:6px;"></i> ' + textoDisp,
                        '#E4F1EB', '#14714E');
            }
        }
    });
}

/** De "2026-11-20" saca "20 de noviembre". */
function fechaVenceLegible(fecha) {
    if (!fecha || fecha.length < 10) {
        return '';
    }
    var meses = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio',
                 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
    var mes = parseInt(fecha.substring(5, 7), 10);
    var dia = parseInt(fecha.substring(8, 10), 10);
    if (isNaN(mes) || isNaN(dia) || mes < 1 || mes > 12) {
        return '';
    }
    return dia + ' de ' + meses[mes - 1];
}

/**
 * Pone el nombre del usuario donde va.
 *
 * Son dos sitios: el de la barra del menu -que Menu.html trae con
 * id usuariologin- y el de la barra de esta pantalla. Antes los dos usaban el
 * MISMO id, asi que jQuery solo llenaba el primero que encontraba y el otro
 * quedaba vacio; ahora el de la pantalla es usuarioenpantalla.
 *
 * Se llama desde el callback del load y no antes: el menu entra de forma
 * asincrona, y llenarlo antes de que exista era lo que dejaba el nombre por
 * fuera de la barra en el resto de las pantallas.
 */
function mostrarUsuarioEnPantalla(nombre) {
    $('#cargarMenu').find('#usuariologin').html(nombre);
    $('#usuarioenpantalla').html(nombre);
}


/*
 * CAMPANAS DE PROMOCION
 *
 * "Por la compra del producto X, en estas tiendas, estos dias, preguntarle al
 * cliente si quiere el premio." La configuracion vive en el central
 * (campana_promo), no aqui: esta pantalla solo pregunta y registra lo que
 * conteste.
 *
 * El premio NO lo manda el sistema. Las boletas son imagenes con codigo de
 * barras unico que se envian a mano desde la pantalla de Campanas de
 * Promocion; por eso aqui no se emite ningun codigo.
 */

//Para no volver a preguntar cuando el dialogo llama otra vez a ConfirmarPedido.
var campanaPromoPreguntada = false;

/**
 * Pregunta si hace falta. Devuelve true si abrio el dialogo -y entonces
 * ConfirmarPedido tiene que cortar- o false si no habia nada que preguntar.
 */
function preguntarCampanaPromo()
{
	if(campanaPromoPreguntada)
	{
		return false;
	}
	var campana = null;
	$.ajax({
		url: server + 'CRUDCampanaPromo?idoperacion=10&idpedido=' + idPedido,
		dataType: 'json',
		async: false,
		success: function(data){ campana = data; },
		//Si el central no contesta NO se pregunta y el pedido sigue. Una
		//promocion que no se ofrecio se ofrece manana; un pedido que no se pudo
		//finalizar es un cliente esperando.
		error: function(){ campana = null; }
	});
	if(campana == null || campana.aplica !== true)
	{
		campanaPromoPreguntada = true;
		return false;
	}

	/*
	 * El correo NO se vuelve a digitar.
	 *
	 * Si el cliente ya lo tiene y acepto la politica de manejo de datos, se le
	 * muestra a quien atiende para que lo confirme en voz alta, pero bloqueado:
	 * hacerlo teclear un correo que ya esta es perder tiempo en la caja y es una
	 * oportunidad de equivocarse con algo que ya era correcto.
	 *
	 * Si le falta alguna de las dos, NO se captura aqui. Se avisa que falta y
	 * que hay que tomarselo en la ficha del cliente, que es donde vive. Un correo
	 * escrito solo para esta promocion se perderia para todo lo demas, y la
	 * politica de datos no se puede dar por aceptada de oficio: vamos a mandarle
	 * informacion por correo.
	 */
	var puede = (campana.puede === 'S');
	var correoActual = (campana.correo || '').replace(/"/g, '&quot;');
	var contenido = '<p style="font-size:15px">' + $('<div>').text(campana.pregunta).html() + '</p>';

	if (puede) {
		contenido += '<label>Se le envia a este correo</label>'
			+ '<input type="text" class="form-control" value="' + correoActual + '" readonly '
			+ 'style="background:#F4F4F6;font-weight:bold">'
			+ '<span style="font-size:12px;color:#6C7482">Confirmele el correo al cliente.</span>';
	} else {
		contenido += '<div style="background:#FFF6DC;border:1px solid #8a6d3b;border-radius:4px;'
			+ 'padding:10px 12px"><b style="color:#8a6d3b">No se le puede enviar la boleta:</b> este cliente '
			+ $('<div>').text(campana.falta || 'no tiene los datos completos').html() + '.<br><br>'
			+ 'Para que aplique, t&oacute;mele esos datos en la ficha del cliente y vuelva a intentarlo.</div>';
	}

	if (!puede) {
		//Sin los datos no hay nada que preguntar: se deja constancia de que no se
		//pudo -que es distinto de que no la quisiera- y el pedido sigue.
		$.confirm({
			title: campana.nombre,
			content: contenido,
			closeIcon: false,
			backgroundDismiss: false,
			buttons: {
				entendido: {
					text: 'ENTENDIDO',
					btnClass: 'btn-blue',
					action: function(){
						registrarCampanaPromo(campana, 'N', '', campana.falta || 'datos incompletos');
					}
				}
			}
		});
		return true;
	}

	$.confirm({
		title: campana.nombre,
		content: contenido,
		closeIcon: false,
		backgroundDismiss: false,
		buttons: {
			si: {
				text: 'SI la quiere',
				btnClass: 'btn-blue',
				action: function(){
					registrarCampanaPromo(campana, 'S', campana.correo || '', '');
				}
			},
			no: {
				text: 'No la quiere',
				action: function(){
					//El NO tambien se guarda: sin eso no se puede distinguir
					//"no la quisieron" de "nadie pregunto".
					registrarCampanaPromo(campana, 'N', '', '');
				}
			}
		}
	});
	return true;
}

function registrarCampanaPromo(campana, solicito, correo, observacion)
{
	$.ajax({
		url: server + 'CRUDCampanaPromo',
		data: {
			idoperacion: 11,
			idcampana: campana.idcampana,
			idtienda: campana.idtienda,
			idpedido: idPedido,
			idcliente: campana.idcliente,
			correo: correo,
			solicito: solicito,
			observacion: observacion || ""
		},
		dataType: 'json',
		async: false
	});
	//Pase lo que pase con el registro, el pedido se finaliza. Perder la marca de
	//una boleta es molesto; dejar un pedido a medio finalizar es peor.
	campanaPromoPreguntada = true;
	ConfirmarPedido();
}
