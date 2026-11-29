# MANUAL OPERATIVO: PLANIFICADOR DE EVENTOS Y CRONOGRAMA QUINCENAL DE PUBLICIDAD
**PIZZA AMERICANA &middot; SISTEMA DE GESTIÓN CENTRAL Y CRM**  
*Fecha: Noviembre 2026 | Versión: 1.0 | Autor: Equipo de Desarrollo y Mercadeo*

---

## 1. INTRODUCCIÓN Y PROPÓSITO ESTRATÉGICO

Este manual describe el funcionamiento y la rutina operativa de dos nuevas herramientas integradas en el CRM de Pizza Americana:

1. **El Planificador Quincenal de Publicidad (15 Días Vista):** Ubicado en `EnvioPublicidad.html`, permite al área de mercadeo y dirección sentarse cada lunes a visualizar, balancear y agendar todas las campañas de publicidad que se enviarán en las dos semanas siguientes, evitando sobreexposición de los clientes y maximizando las ventas.
2. **El Planificador de Fechas Especiales y Eventos del Negocio:** Ubicado en `CalendarioEventos.html`, permite a la **Dirección General**, **Líderes de Zona**, **Contact Center / PQRS** y **CRM** registrar con antelación los hitos comerciales, partidos de fútbol, fechas festivas, conciertos y promociones que impactan la demanda operativa de las tiendas.

### ¿Por qué esta integración?
Hasta hoy, la programación de publicidad se realizaba de forma aislada día por día. Con este desarrollo, el responsable de mercadeo puede ver en una misma cuadrícula qué eventos comerciales vienen (por ejemplo, *Partido Nacional vs. Santa Fe*, *Día de Velitas*, *Quincena y Prima Navideña*) y colocar exactamente el envío adecuado en el día óptimo, con el segmento correcto y a la hora de mayor conversión (almuerzo o cena).

---

## 2. LA RUTINA DE LOS LUNES: GUÍA PASO A PASO PARA PROGRAMAR LA QUINCENA

A partir de esta actualización, el responsable de publicidad ejecutará el siguiente procedimiento cada lunes a primera hora:

```mermaid
flowchart TD
    A["Lunes 8:00 AM: Entrar a EnvioPublicidad.html"] --> B["Abrir Pestaña 'Cronograma Quincenal'"]
    B --> C["Analizar KPIs y Fechas Clave (Partidos/Festivos)"]
    C --> D["Identificar Días Libres o Espacios Óptimos"]
    D --> E["Ir a Pestaña 'Campaña' y Configurar Segmento"]
    E --> F["Marcar 'Programar' y Seleccionar Día en Cuadrícula"]
    F --> G["Elegir Atajo de Hora: 11:30 AM o 05:30 PM"]
    G --> H["Confirmar Programación"]
    H --> I["Repetir para los próximos 15 días"]
```

### Paso 1: Entrar a Envíos de Publicidad y abrir "Cronograma Quincenal"
1. Ingrese al CRM con su usuario autorizado y seleccione **Envío de Publicidad** en el menú.
2. En la parte superior, haga clic en la nueva pestaña **`📅 Cronograma Quincenal`**.
3. Revise los 4 indicadores ejecutivos (KPIs) en la cabecera:
   - **Envíos Programados:** Total de tandas que ya están agendadas para los próximos 15 días.
   - **Público Estimado Total:** Suma proyectada de personas a las que les llegará publicidad.
   - **Balance de Canales:** Cuántas tandas van por Correo Masivo (Brevo) vs. WhatsApp (Brevo) vs. Correo Directo.
   - **Fechas / Eventos Clave:** Cantidad de hitos comerciales detectados en la quincena.

### Paso 2: Analizar la Cuadrícula Semanal
1. La cuadrícula muestra dos bloques claros: **Esta Semana** (Lunes a Domingo) y **Próxima Semana** (Lunes a Domingo).
2. Identifique las tarjetas doradas (**Eventos del Negocio**):
   - *Ejemplo:* Si el jueves 3 de diciembre hay `⚽ Partido Nacional vs Santa Fe (Impacto ALTO)`, este día amerita una campaña de "Combo Futbolero" o "Pizzas de Partido" a las 05:30 PM.
   - *Ejemplo:* Si el lunes 7 y martes 8 es `🕯️ Día de las Velitas (Impacto ALTO)`, se debe agendar con antelación la promoción familiar de Velitas.
3. Observe qué días tienen el indicador `🟢 Libre` o tienen pocas tandas agendadas.

### Paso 3: Configurar la Campaña en la Pestaña "Campaña"
1. Haga clic en la pestaña **`Campaña`** (o pulse el botón verde `+ Programar Envío` desde cualquier día libre de la cuadrícula).
2. **Seleccione la Campaña:** Escoja una campaña existente del desplegable (ej. *25 Años*, *15 Minutos Gratis*, *Combo Futbolero*) o cree una nueva.
3. **Escoja el Canal:**
   - **Correo por Brevo:** Canal masivo para públicos amplios (hasta cientos de miles de clientes).
   - **WhatsApp por Brevo:** Mayor tasa de apertura y lectura inmediata (ideal para promociones del mismo día o fines de semana).
   - **Correo Directo:** Solo para grupos reducidos o emergencias operativas (tope 50).
4. **Defina el Segmento Objetivo:**
   - Seleccione los segmentos en la lista (ej. `FIEL`, `ORO`, `PLATINO`, `DORMIDO`).
   - Aplique filtros de fidelidad, especialidad favorita o tienda si corresponde.
   - **Importante:** Respete el filtro de descanso: *"No escribirle si ya recibió hace menos de 15 días"*. Esto protege a los clientes de recibir spam.
5. **Pulse "Contar a cuántos le llega":** Verifique la cifra del público alcanzado.

### Paso 4: Programar con el Selector Quincenal Interactivo
1. Marque la casilla: **`☑ Programarlo para una fecha y hora futura`**.
2. De inmediato se desplegará el **Selector de Quincena (15 Días)**:
   - Verá una tira de tarjetas día por día.
   - Cada tarjeta le muestra las campañas que ya están agendadas para ese día con su nombre, segmento y cantidad esperada de clientes.
   - Si ese día tiene un partido o evento especial, verá el badge dorado correspondiente.
3. **Haga clic en el día deseado:**
   - La tarjeta se resaltará en azul y aparecerá el cuadro de detalle del día.
   - La fecha se actualizará automáticamente en el campo de salida.
4. **Fije la Hora con 1 Clic:**
   - Pulse `☀️ 11:30 AM` para que salga antes del almuerzo.
   - Pulse `🌙 05:30 PM` para que salga antes del horario de cena.
   - O digite una hora personalizada si el evento lo amerita (ej. 2 horas antes de un partido).

### Paso 5: Confirmar y Aprobar
1. Pulse el botón **`Programar para el [Fecha y Hora]`**.
2. Confirme el mensaje de seguridad en pantalla.
3. El sistema guardará la programación en estado `PROGRAMADA`. A esa hora exacta, el reloj del servidor (`ProgramadorPublicidad`) armará el público con los clientes autorizados de ese instante y disparará el envío automáticamente.
4. Repita este proceso para los demás días hasta completar el cronograma de los 15 días.

---

## 3. GESTIÓN Y CANCELACIÓN DE ENVÍOS PROGRAMADOS

Si por razones comerciales u operativas (por ejemplo, aplazamiento de un partido o cambio de promoción) se requiere cancelar o modificar un envío:

1. Vaya a la pestaña **`📅 Cronograma Quincenal`**.
2. En la tarjeta del día (o en la vista de lista), localice el envío en estado `PROGRAMADA`.
3. Pulse el botón rojo **`✕ Cancelar`**.
4. Confirme la cancelación. El sistema cambiará el estado a `CANCELADA` y no se emitirá ningún mensaje ni se consumirá cupo de WhatsApp/correo.

---

## 4. PLANIFICADOR DE FECHAS ESPECIALES Y EVENTOS (`CalendarioEventos.html`)

### 4.1 ¿Quiénes tienen acceso a esta pantalla?
El planificador está disponible en los menús de navegación con permisos completos de visualización y edición para:
- **Líderes de Zona (Rol 2):** Registran eventos locales de sus tiendas (ferias municipales, obras viales, cierres o festividades de sector).
- **Líder de Contact Center / PQRS (Rol 3):** Registran días de alta afluencia telefónica o incidencias de servicio.
- **Dirección General / Gerencia (Rol 5):** Registran hitos corporativos, campañas macro y directrices de demanda.
- **Superadministrador (Rol 6):** Administración global del sistema.

### 4.2 Cómo Registrar una Fecha Especial
1. Ingrese a **Planificador de Eventos** desde el menú principal o menú CRM.
2. Pulse el botón azul superior **`+ Nuevo Evento / Fecha Especial`**.
3. Diligencie los campos del formulario modal:
   - **Título del Evento:** Nombre claro y conciso (ej. *Partido Nacional vs. Santa Fe*, *Concierto Estadio Atanasio*, *Día de la Madre*).
   - **Categoría:**
     - `⚽ Partidos de Fútbol` (FUTBOL).
     - `🕯️ Festivos y Fechas Patrias/Religiosas` (FESTIVO).
     - `🎤 Conciertos y Eventos de Ciudad` (CIUDAD_CONCIERTO).
     - `🍕 Promociones Internas` (PROMO_INTERNA).
     - `💰 Hitos Comerciales (Quincenas, Primas, Black Friday)` (COMERCIAL).
     - `⭐ Otros Eventos` (OTRO).
   - **Impacto Esperado en Ventas:**
     - `🔴 ALTO:` Incremento masivo de demanda (requiere refuerzo de personal en tiendas y preparación de masa).
     - `🟡 MEDIO:` Incremento moderado focalizado.
     - `🟢 NORMAL:` Hito de seguimiento operativo regular.
   - **Fecha y Hora:** Día del evento y hora estimada (para partidos o conciertos).
   - **Tiendas Afectadas:** Indicar si aplica a `TODAS` las tiendas o listar tiendas puntuales (ej. *Estadio, Laureles, Poblado*).
   - **Descripción y Estrategia:** Notas operativas de apoyo.
4. Pulse **`Guardar Evento`**. El evento quedará visible de inmediato en la cuadrícula mensual y en el panel lateral de próximos 15 días, y se sincronizará automáticamente con el módulo de Envíos de Publicidad.

---

## 5. TABLA RESUMEN DE ROLES Y RESPONSABILIDADES

| Rol / Cargo | Responsabilidad en la Plataforma | Pantalla Principal |
| :--- | :--- | :--- |
| **Mercadeo / CRM** | Sentarse los lunes a programar las 2 semanas de publicidad en Correo y WhatsApp, coordinando los envíos con los eventos comerciales. | `EnvioPublicidad.html` (Cronograma Quincenal) |
| **Líderes de Zona** | Registrar eventos locales (conciertos de zona, partidos, festividades de barrio) e indicar qué tiendas de su zona se verán impactadas. | `CalendarioEventos.html` |
| **Líder Contact Center / PQRS** | Consultar el calendario para dimensionar la cantidad de asesores en línea en días de alta demanda e ingresar alertas de servicio. | `CalendarioEventos.html` |
| **Dirección General / Gerencia** | Supervisar el cronograma publicitario quincenal, evaluar la cobertura de clientes y validar los hitos comerciales del año. | `EnvioPublicidad.html` y `CalendarioEventos.html` |

---

## 6. GUÍA TÉCNICA DE DESPLIEGUE Y MIGRACIÓN

Para el equipo de sistemas y desarrollo:

1. **Migración de Base de Datos:**
   - Script ejecutado: `sql/2026_11_29_01_calendario_eventos_y_fechas_especiales.sql`.
   - Crea la tabla `pizzaamericana.calendario_evento`.
   - Registra la pantalla ID 105 en `pizzaamericana.pantalla` bajo el módulo 10 ("Eventos Especiales").
   - Otorga permisos en `pizzaamericana.rol_pantalla` a los roles 1, 2, 3, 5 y 6.
2. **Servicios Backend Java:**
   - `capaServicioCC.ConsultarCalendarioEventos` (`GET`)
   - `capaServicioCC.GuardarCalendarioEvento` (`POST`)
   - `capaServicioCC.EliminarCalendarioEvento` (`POST`)
   - `capaServicioCC.EnvioPublicidad?accion=cronograma_quincenal` (`GET`)
3. **Compilación en Eclipse:**
   - La rama de trabajo es **`JuanDavidClaude`**.
   - Al abrir Eclipse, realizar *Refresh* del proyecto `ProyectoPizzaAmericana` y compilar/desplegar en Tomcat como de costumbre.
