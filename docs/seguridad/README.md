# Seguridad de acceso — Pizza Americana

Esta carpeta dice **cómo se maneja el acceso** a la información de Pizza Americana: quién entra a
cada base de datos, con qué usuario, dónde viven las claves y cómo se protegen. Es la referencia
para cualquier sistema nuevo y para cualquier cambio en los que ya existen.

| Documento | Qué tiene |
|---|---|
| [01_acceso_bases_de_datos.md](01_acceso_bases_de_datos.md) | Las reglas: usuarios por sistema, permisos mínimos, claves cifradas. Qué protege y qué no. |
| [03_plan_gradual.md](03_plan_gradual.md) | El plan por fases para sacar a root de todos los sistemas sin tumbar ninguna tienda. |
| [sql/](sql/) | Plantillas para crear los usuarios de MySQL en tienda y central. |

*(El número 02 era la guía del POS; se pasó al repositorio del POS, ver abajo.)*

## Dónde está la documentación de cada sistema

Es igual en todos los repositorios: lo de cada sistema va en el `docs/` de **su propio
repositorio**, con un `README.md` de índice, y lo de su seguridad en `docs/seguridad/`. Aquí, en el
central, quedan solo las reglas y planes que cruzan todos los sistemas.

| Sistema | Su documento de acceso | Estado |
|---|---|---|
| POS (`ProyectoTiendaAmericanaCliente`) | `docs/seguridad/ACCESO_BASES_DE_DATOS.md`: cómo funciona, cómo se configura un equipo, qué hacer si falla | fase 1 hecha |
| Servicios de la tienda (`ProyectoTiendaAmericana`) | `docs/seguridad/ACCESO_BASES_DE_DATOS.md` | se escribe al hacer su fase 2 |
| Servicios (procesos por lote) | `docs/seguridad/ACCESO_BASES_DE_DATOS.md` | se escribe al hacer su fase 2 |
| Central (`ProyectoPizzaAmericana`) | `docs/seguridad/` (esta carpeta) | fase 2 |

## Las cinco reglas

1. **Ningún programa entra a MySQL como `root`.** Root queda solo para administración humana.
2. **Un usuario por sistema, con lo mínimo.** El POS no necesita crear usuarios ni leer `mysql.*`;
   el central no necesita cambiar tablas de la tienda.
3. **Ninguna clave en el código.** El código se copia, se sube a git y queda en el historial para
   siempre. Las claves van en un archivo de configuración del equipo.
4. **Ninguna clave plana en archivos.** Van cifradas (AES-256-GCM) con una llave que vive en otro
   archivo y que no sale del equipo.
5. **Toda clave se puede cambiar sin recompilar.** Si una clave se filtra, se cambia en MySQL y en
   el archivo del equipo, y listo.

## Relacionado

- Control de acceso a los servicios web del central (`servicio_acceso`, filtro en LOG):
  carpeta de trabajo `SEGURIDAD SERVICIOS` en los manuales del Contact Center.
