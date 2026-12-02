<#
.SYNOPSIS
  Actualiza el archivo local de polígonos de zonas de ArcGIS (zonas_cobertura_arcgis.json) para ProyectoPizzaAmericana.

.DESCRIPTION
  Se conecta al FeatureServer oficial de ArcGIS de Pizza Americana, descarga las geometrías
  actualizadas de las tiendas físicas y valida que contengan 'features' válidas antes de sobrescribir.

.PARAMETER SoloEsteProyecto
  Si se especifica, solo actualiza el archivo dentro de ProyectoPizzaAmericana sin tocar servicios-pizzaamericana.

.EXAMPLE
  .\actualizar-zonas.ps1
  .\actualizar-zonas.ps1 -SoloEsteProyecto
#>

param(
    [switch]$SoloEsteProyecto
)

$ErrorActionPreference = "Stop"

$url = "https://services1.arcgis.com/PezsEKOq8AU6Mcbj/arcgis/rest/services/zonas/FeatureServer/0/query?where=1%3D1&outFields=*&f=json"

Write-Host "`n==> Conectando a ArcGIS FeatureServer de Pizza Americana..." -ForegroundColor Cyan
try {
    $response = Invoke-RestMethod -Uri $url -Method Get -TimeoutSec 30
} catch {
    Write-Host "❌ Error de conexión al consultar ArcGIS: $_" -ForegroundColor Red
    exit 1
}

if ($response.error) {
    Write-Host "❌ ArcGIS devolvió error: $($response.error.message)" -ForegroundColor Red
    exit 1
}

if (-not $response.features -or $response.features.Count -eq 0) {
    Write-Host "❌ La respuesta de ArcGIS no contiene 'features' válidas. Se aborta la actualización para no corromper el archivo local." -ForegroundColor Red
    exit 1
}

$cantidad = $response.features.Count
Write-Host "==> ✅ Se recibieron $cantidad polígonos/zonas de tiendas válidos desde ArcGIS." -ForegroundColor Green

# Convertir a JSON formateado
$jsonTexto = $response | ConvertTo-Json -Depth 10

# 1. Guardar en este proyecto (ProyectoPizzaAmericana)
$dest1 = "src\main\resources\zonas_cobertura_arcgis.json"
Set-Content -Path $dest1 -Value $jsonTexto -Encoding UTF8
Write-Host "==> Archivo actualizado en: $dest1" -ForegroundColor Green

# 2. Si no se especificó -SoloEsteProyecto y existe servicios-pizzaamericana al lado, sincronizarlo
if (-not $SoloEsteProyecto -and (Test-Path "..\servicios-pizzaamericana\src\main\resources")) {
    $dest2 = "..\servicios-pizzaamericana\src\main\resources\zonas_cobertura_arcgis.json"
    Set-Content -Path $dest2 -Value $jsonTexto -Encoding UTF8
    Write-Host "==> Archivo sincronizado también en servicios-pizzaamericana: $dest2" -ForegroundColor Green
}

Write-Host "`n¡Actualización completada exitosamente! Zonas locales de ProyectoPizzaAmericana al día.`n" -ForegroundColor Yellow
