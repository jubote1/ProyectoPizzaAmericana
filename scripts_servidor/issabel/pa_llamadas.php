<?php
/*
 * Llamadas de un numero en un dia, para la pantalla de Autogestion del central.
 *
 * SE INSTALA EN LA CENTRAL TELEFONICA (Issabel), en /var/www/html/pa_llamadas/index.php.
 * Escrito para PHP 5.4, que es el que trae Issabel.
 *
 * ES DE SOLO LECTURA: consulta asteriskcdrdb.cdr y lee archivos de grabacion. No borra,
 * no cambia configuracion y no toca la base.
 *
 * QUIEN PUEDE LLAMARLO
 *   - solo las IP de "ip_permitida" en /etc/pa_llamadas.conf (el servidor central)
 *   - y solo con la clave "token" del mismo archivo, en el encabezado X-PA-Token
 * El archivo de configuracion no va en el repositorio. Ver docs/AUTOGESTION.md.
 *
 *   ?accion=listar&telefono=3001234567&fecha=2026-12-14
 *   ?accion=audio&telefono=3001234567&fecha=2026-12-14&id=<nombre de la grabacion>
 */

define('CONFIGURACION', '/etc/pa_llamadas.conf');
define('GRABACIONES', '/var/spool/asterisk/monitor');

error_reporting(0);
ini_set('display_errors', '0');

function salir($codigo, $mensaje)
{
    header('HTTP/1.1 ' . $codigo);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(array('error' => $mensaje));
    exit;
}

function iguales($a, $b)
{
    if (strlen($a) !== strlen($b)) {
        return false;
    }
    $diferencia = 0;
    for ($i = 0; $i < strlen($a); $i++) {
        $diferencia |= ord($a[$i]) ^ ord($b[$i]);
    }
    return $diferencia === 0;
}

$conf = is_readable(CONFIGURACION) ? parse_ini_file(CONFIGURACION) : false;
if (!$conf || empty($conf['token']) || strlen($conf['token']) < 32 || empty($conf['ip_permitida'])) {
    salir('503 Service Unavailable', 'Sin configurar');
}
$permitidas = array_map('trim', explode(',', $conf['ip_permitida']));
if (!in_array($_SERVER['REMOTE_ADDR'], $permitidas, true)) {
    salir('403 Forbidden', 'No autorizado');
}
$clave = isset($_SERVER['HTTP_X_PA_TOKEN']) ? $_SERVER['HTTP_X_PA_TOKEN'] : '';
if (!iguales($conf['token'], $clave)) {
    salir('403 Forbidden', 'No autorizado');
}

$accion = isset($_GET['accion']) ? $_GET['accion'] : '';
$telefono = isset($_GET['telefono']) ? $_GET['telefono'] : '';
$fecha = isset($_GET['fecha']) ? $_GET['fecha'] : '';
if (!preg_match('/^[0-9]{10}$/', $telefono) || !preg_match('/^(\d{4})-(\d{2})-(\d{2})$/', $fecha, $f)) {
    salir('400 Bad Request', 'Parametros');
}
$carpeta = GRABACIONES . '/' . $f[1] . '/' . $f[2] . '/' . $f[3];

/* Usuario de la base: el mismo que usa la central, leido de su propia configuracion. */
function credenciales()
{
    $c = array('AMPDBHOST' => 'localhost', 'AMPDBUSER' => '', 'AMPDBPASS' => '');
    foreach (array('/etc/amportal.conf', '/etc/issabelpbx.conf') as $archivo) {
        if (!is_readable($archivo)) {
            continue;
        }
        foreach (file($archivo) as $linea) {
            if (preg_match('/^\s*(?:\$amp_conf\[[\'"])?(AMPDB(?:HOST|USER|PASS))(?:[\'"]\])?\s*=\s*[\'"]?([^\'";\r\n]*)/', $linea, $m)) {
                $c[$m[1]] = trim($m[2]);
            }
        }
        if ($c['AMPDBUSER'] !== '') {
            break;
        }
    }
    return $c;
}

/* Las filas del registro de llamadas en las que aparece el numero, ese dia. */
function filas_cdr($telefono, $fecha)
{
    $c = credenciales();
    $bd = @new mysqli($c['AMPDBHOST'], $c['AMPDBUSER'], $c['AMPDBPASS'], 'asteriskcdrdb');
    if ($bd->connect_errno) {
        return null;
    }
    $columnas = array();
    $r = $bd->query('SHOW COLUMNS FROM cdr');
    while ($r && ($x = $r->fetch_assoc())) {
        $columnas[] = $x['Field'];
    }
    $quiero = array_intersect(array('calldate', 'clid', 'src', 'dst', 'duration', 'billsec',
        'disposition', 'uniqueid', 'recordingfile', 'dstchannel', 'lastapp'), $columnas);
    $t = $bd->real_escape_string($telefono);
    $f = $bd->real_escape_string($fecha);
    $sql = 'SELECT ' . implode(',', $quiero) . " FROM cdr WHERE calldate BETWEEN '$f 00:00:00' AND '$f 23:59:59'"
        . " AND (src LIKE '%$t' OR dst LIKE '%$t' OR clid LIKE '%$t%') ORDER BY calldate LIMIT 300";
    $r = $bd->query($sql);
    $filas = array();
    while ($r && ($x = $r->fetch_assoc())) {
        $filas[] = $x;
    }
    $bd->close();
    return $filas;
}

/* La ruta real de una grabacion, siempre dentro de la carpeta de grabaciones. */
function ruta_grabacion($nombre, $carpeta)
{
    if ($nombre === '') {
        return '';
    }
    $ruta = $nombre[0] === '/' ? $nombre : $carpeta . '/' . $nombre;
    $real = realpath($ruta);
    if ($real === false || strpos($real, GRABACIONES . '/') !== 0 || !is_file($real) || filesize($real) <= 44) {
        return '';
    }
    return $real;
}

/* Todas las llamadas del numero ese dia, con su grabacion cuando la hay. */
function llamadas($telefono, $fecha, $carpeta)
{
    $filas = filas_cdr($telefono, $fecha);
    $lista = array();
    $usadas = array();
    foreach ((array) $filas as $x) {
        $archivo = ruta_grabacion(isset($x['recordingfile']) ? $x['recordingfile'] : '', $carpeta);
        if ($archivo === '' && !empty($x['uniqueid'])) {
            $hallados = glob($carpeta . '/*' . str_replace(array('*', '?', '['), '', $x['uniqueid']) . '*');
            $archivo = $hallados ? ruta_grabacion($hallados[0], $carpeta) : '';
        }
        // Una llamada de cola deja una fila por cada agente que timbra: se juntan.
        $llave = $archivo !== '' ? basename($archivo) : (isset($x['uniqueid']) ? $x['uniqueid'] : $x['calldate']);
        $segundos = (int) (isset($x['billsec']) ? $x['billsec'] : 0);
        $contestada = isset($x['disposition']) && $x['disposition'] === 'ANSWERED';
        $entrante = isset($x['dst']) && substr($x['dst'], -10) !== $telefono;
        if (!isset($lista[$llave])) {
            $lista[$llave] = array('hora' => substr($x['calldate'], 11, 5), 'entrante' => $entrante,
                'destino' => isset($x['dst']) ? $x['dst'] : '', 'segundos' => 0, 'contestada' => false, 'id' => '');
        }
        $lista[$llave]['segundos'] = max($lista[$llave]['segundos'], $segundos);
        $lista[$llave]['contestada'] = $lista[$llave]['contestada'] || $contestada;
        if ($archivo !== '') {
            $lista[$llave]['id'] = basename($archivo);
            $usadas[basename($archivo)] = true;
        }
    }
    // Grabaciones con el numero en el nombre que el registro no enlaza.
    foreach ((array) glob($carpeta . '/*' . $telefono . '*') as $suelta) {
        $real = ruta_grabacion($suelta, $carpeta);
        if ($real === '' || isset($usadas[basename($real)])) {
            continue;
        }
        $lista[basename($real)] = array('hora' => date('H:i', filemtime($real)), 'entrante' => true,
            'destino' => '', 'segundos' => 0, 'contestada' => true, 'id' => basename($real));
    }
    $lista = array_values($lista);
    usort($lista, function ($a, $b) {
        return strcmp($a['hora'], $b['hora']);
    });
    return array('llamadas' => $lista, 'registro' => $filas !== null);
}

$resultado = llamadas($telefono, $fecha, $carpeta);

if ($accion === 'listar') {
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($resultado);
    exit;
}
if ($accion !== 'audio') {
    salir('400 Bad Request', 'Accion');
}

/* Solo se entrega una grabacion que salga en la lista de ese numero y ese dia. */
$id = isset($_GET['id']) ? $_GET['id'] : '';
$ruta = '';
foreach ($resultado['llamadas'] as $l) {
    if ($id !== '' && $l['id'] === $id) {
        $ruta = ruta_grabacion($id, $carpeta);
    }
}
if ($ruta === '') {
    salir('404 Not Found', 'No existe');
}

/* El navegador no entiende GSM ni WAV49: se convierte a PCM con sox, que Issabel ya trae. */
function es_pcm($ruta)
{
    $h = @fopen($ruta, 'rb');
    if (!$h) {
        return false;
    }
    $inicio = fread($h, 22);
    fclose($h);
    return strlen($inicio) === 22 && substr($inicio, 0, 4) === 'RIFF' && ord($inicio[20]) === 1;
}

$temporal = '';
if (!es_pcm($ruta)) {
    $temporal = tempnam(sys_get_temp_dir(), 'pa_');
    exec('sox ' . escapeshellarg($ruta) . ' -t wav -e signed-integer -b 16 ' . escapeshellarg($temporal), $salida, $mal);
    if ($mal !== 0 || filesize($temporal) <= 44) {
        @unlink($temporal);
        salir('500 Internal Server Error', 'No se pudo convertir');
    }
    $ruta = $temporal;
}
header('Content-Type: audio/wav');
header('Content-Length: ' . filesize($ruta));
readfile($ruta);
if ($temporal !== '') {
    @unlink($temporal);
}
