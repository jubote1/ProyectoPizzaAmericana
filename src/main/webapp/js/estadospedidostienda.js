	

var server;
var tiendas;
var dtestadopedido ;

var urlTienda ="";

$(document).ready(function() {

	//Obtenemos el valor de la variable server
	var loc = window.location;
	var pathName = loc.pathname.substring(0, loc.pathname.lastIndexOf('/') + 1);
	server = loc.href.substring(0, loc.href.length - ((loc.pathname + loc.search + loc.hash).length - pathName.length));
	

	//Definimos el datatable en el cual recibiremos la información de los estados pedido de la tineda
	//Definimos los colores de la fila de acuerdo al valor del campo estatus.
    dtestadopedido = $('#grid-pedidostienda').DataTable( {
    		"iDisplayLength": 25,
    		"aaSorting": [],
    		"oLanguage": {
    			"sSearch": "Buscar (nombre, teléfono, dirección, tienda):"
    		},
    		"aoColumns": [
    		{ "mData": "tienda", "sDefaultContent": "" },
    		{ "mData": "domiciliario", "sDefaultContent": "" },
            {
                "mData": "estatus",
                // Un pedido que se lleva Rappi Cargo sale sin domiciliario y queda en
                // "Esperando": desde el central se ve igual que uno colgado, y operaciones
                // termina llamando a la tienda a preguntar por algo que ya va en camino.
                // El chip es para que se distinga de un vistazo, sin abrir nada.
                "mRender": function (data, type, row) {
                    if (type !== 'display') { return data; }
                    if (row.tercerizado !== 'S') { return data; }
                    var quien = (row.empresatercerizada && row.empresatercerizada.length > 0)
                                ? row.empresatercerizada : 'RAPPI CARGO';
                    return data + ' <span style="display:inline-block;background:#FF6B00;color:#fff;'
                         + 'font-size:10px;font-weight:bold;letter-spacing:.5px;padding:2px 7px;'
                         + 'border-radius:9px;white-space:nowrap;margin-left:4px;">' + quien + '</span>';
                }
            },
            { "mData": "transaccion" },
            { "mData": "horapedido" },
            { "mData": "tiempoenruta" },
            { "mData": "tiempototal" },
            { "mData": "tomadordepedido" },
            { "mData": "direccion" },
            { "mData": "telefono" },
            { "mData": "nombrecompleto" },
            { "mData": "formapago" }
        ],
                	"fnRowCallback": function( nRow, aData, iDisplayIndex ) {
        		// Los de Cargo se pintan aparte y se sale: el color por estatus diria
        		// "Esperando" en amarillo, que es justo la lectura equivocada.
        		if (aData.tercerizado === 'S') {
        			$(nRow).css('background-color', '#FFE0C2');
        			return;
        		}
        		switch(aData.estatus){
		            case "Esperando":
		                $(nRow).css('background-color', '#FFCD3A')
		                break;
		            case "En Cocina":
		                $(nRow).css('background-color', '#CD853F')
		                break;
		            case "Programado":
		                $(nRow).css('background-color', '#FF0000')
		                break;
		            case "Finalizado":
		                $(nRow).css('background-color', '#9EA1F6')
		                break;
		            case "En Ruta":
		                $(nRow).css('background-color', '#36EE6E')
		                break;
		            
		        }
    		}

    	} );

    
	} );


$(function(){
	
	// Al momento del cargue de la página se consultan las tiendas y con estas se llena el seledt correspondiente.
	getListaTiendas();
	setInterval('validarVigenciaLogueo()',600000);
});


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
// Función que consume el servicio para obtener las tiendas funcionales y llenar el select,
// incluyendo la opción consolidada para consultar todas las tiendas activas a la vez.
function getListaTiendas(){
	$.getJSON(server + 'GetTiendasFuncionales', function(data){
		tiendas = data;
		var str = '<option value="TODAS" id="0" selected>-- TODAS LAS TIENDAS --</option>';
		for(var i = 0; i < data.length; i++){
			var cadaTienda = data[i];
			if (parseInt(cadaTienda.id, 10) === 12) {
				continue;
			}
			str += '<option value="' + cadaTienda.nombre + '" id="' + cadaTienda.id + '">' + cadaTienda.nombre + '</option>';
		}
		$('#selectTiendas').html(str);
	});
}

function escapeHtml(texto) {
	if (texto === null || texto === undefined) return '';
	return String(texto)
		.replace(/&/g, '&amp;')
		.replace(/</g, '&lt;')
		.replace(/>/g, '&gt;');
}

function setEstadoConsulta(loading, tipoAlerta, mensaje) {
	var $btn = $('#btnConsultarEstados');
	var $estado = $('#estadoConsultaTiendas');
	if (loading) {
		$btn.prop('disabled', true).val('Consultando...');
	} else {
		$btn.prop('disabled', false).val('Estados Pedidos Tienda');
	}
	if (!mensaje) {
		$estado.html('');
	} else {
		$estado.html('<div class="alert alert-' + tipoAlerta + '" style="margin-bottom:0;padding:8px 12px;">' + mensaje + '</div>');
	}
}

// Método para consultar los estados de pedidos: si selecciona Todas (id=0) consulta en paralelo
// desde el servidor central; si selecciona una tienda puntual consulta esa tienda.
function consultarEstadosPedido() 
{
	var $sel = $('#selectTiendas option:selected');
	var tienda = $sel.attr('id');
	var nombreTienda = $sel.val();
	if (tienda == '' || tienda == null)
	{
		alert('La tienda no puede estar vacía');
		return;
	}

	var table = $('#grid-pedidostienda').DataTable();

	if (String(tienda) === '0') {
		setEstadoConsulta(true, 'info', 'Consultando todas las tiendas activas en paralelo...');
		$.ajax({
			url: server + 'ConsultarEstadosPedidoTienda?idtienda=0',
			dataType: 'json',
			timeout: 15000,
			success: function(resp) {
				var pedidos = (resp && $.isArray(resp.pedidos)) ? resp.pedidos : [];
				table.clear().rows.add(pedidos).draw();

				var ok = resp && resp.tiendas_ok != null ? resp.tiendas_ok : 0;
				var total = resp && resp.tiendas_total != null ? resp.tiendas_total : 0;
				var errores = (resp && $.isArray(resp.tiendas_error)) ? resp.tiendas_error : [];

				if (errores.length > 0) {
					setEstadoConsulta(false, 'warning',
						'Consultadas <strong>' + ok + ' de ' + total + '</strong> tiendas (' + pedidos.length + ' pedidos). Sin respuesta: <strong>' + escapeHtml(errores.join(', ')) + '</strong>.');
				} else {
					setEstadoConsulta(false, 'info',
						'Consultadas <strong>' + ok + ' de ' + total + '</strong> tiendas activas &mdash; <strong>' + pedidos.length + '</strong> pedidos encontrados.');
				}
			},
			error: function() {
				setEstadoConsulta(false, 'danger', 'Error consultando las tiendas en paralelo. Intente nuevamente.');
			}
		});
		return;
	}

	setEstadoConsulta(true, 'info', 'Consultando ' + escapeHtml(nombreTienda) + '...');
	$.ajax({
		url: server + 'ObtenerUrlTienda?idtienda=' + tienda,
		dataType: 'json',
		timeout: 8000,
		success: function(data2) {
			if (!data2 || !data2.length) {
				setEstadoConsulta(false, 'danger', 'No se encontró configuración para la tienda seleccionada.');
				return;
			}
			urlTienda = data2[0].urltienda;
			var dsnodbc = data2[0].dsnodbc;
			var pos = data2[0].pos;

			$.ajax({
				url: urlTienda + 'ConsultarEstadosPedidoTienda?dsnodbc=' + encodeURIComponent(dsnodbc) + '&pos=' + pos,
				dataType: 'json',
				timeout: 10000,
				success: function(data1) {
					var filas = $.isArray(data1) ? data1 : [];
					for (var i = 0; i < filas.length; i++) {
						if (!filas[i].tienda) {
							filas[i].tienda = nombreTienda;
						}
					}
					table.clear().rows.add(filas).draw();
					setEstadoConsulta(false, 'info',
						'<strong>' + escapeHtml(nombreTienda) + '</strong>: <strong>' + filas.length + '</strong> pedidos encontrados.');
				},
				error: function() {
					setEstadoConsulta(false, 'danger', 'No fue posible conectar con la tienda <strong>' + escapeHtml(nombreTienda) + '</strong>.');
				}
			});
		},
		error: function() {
			setEstadoConsulta(false, 'danger', 'Error consultando la URL de la tienda seleccionada.');
		}
	});
}
