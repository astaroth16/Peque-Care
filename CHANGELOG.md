# Registro de Cambios (Changelog) - PequeCare

Todos los cambios notables en este proyecto serán documentados en este archivo.

### Convención de Versionado
- **Actualización menor (`X.Y`):** Incrementa el decimal (ej: `2.0` → `2.1` → `2.2`) para mejoras, correcciones o ajustes menores.
- **Actualización mayor (`X.0`):** Incrementa el número principal (ej: `1.x` → `2.0`, `2.x` → `3.0`) para rediseños completos o cambios arquitectónicos importantes.

---

## [2.1] - 2026-12-02
### Corregido
- **Respaldo Familiar en Google Drive (`0 perfiles`):** Se corrigió la sobrescritura automática que ocurría al iniciar sesión en un dispositivo nuevo sin perfiles. Ahora `BackupWorker` respeta un retraso inicial (`setInitialDelay`) y bloquea estrictamente cualquier subida desde una base de datos vacía.
- **Integridad de Restauración:** Se agregó sanitización anti-nulos para respaldos legacy, filtrado referencial estricto (`PRAGMA foreign_keys = ON`) y `@Upsert` en tratamientos para proteger `dose_logs`.

### Mejorado
- **Recuperación automática en dispositivo nuevo:** Al iniciar sesión con Google en un equipo vacío, PequeCare detecta automáticamente tus respaldos cifrados en Drive y ofrece restaurarlos en un toque.
- **Confirmación detallada de copias:** Al respaldar se muestra la cantidad exacta verificada de perfiles y registros guardados, y el selector de restauración advierte si algún archivo antiguo tiene `0 perfiles`.

---

## [2.0] - 2026-12-01
### Añadido
- **Actualizador OTA desde GitHub:** Verificación automática y manual de nuevas versiones desde GitHub Releases (con respaldo en `releases/version.json`), descarga con barra de progreso e instalación directa desde la app.
- **Respaldos Cifrados de Extremo a Extremo (E2EE):** Cifrado `AES-256-GCM` + compresión `GZIP` para todas las copias en Google Drive, con opción de Clave Maestra Personal (Zero-Knowledge).
- **Servicio Persistente de Sueño en Segundo Plano:** Cronómetro de sueño con `ForegroundService`, controles interactivos (Pausar/Reanudar/Detener) directamente en la notificación persistente y guía de exclusión de ahorro de batería.
- **Estándares Oficiales de Crecimiento (SAP / Ministerio de Salud Argentina):** Recálculo automático de percentiles y Z-Scores según curvas pediátricas oficiales.

### Modificado
- **Rediseño Integral de Interfaz Pediátrica:** Nueva estética clínica minimalista en tonos `PediatricTeal`, mejor legibilidad, jerarquía visual y experiencia optimizada en todas las pantallas.
- **Nuevo Informe Pediátrico Clínico A4:** Rediseño completo del PDF y resumen para WhatsApp/Correo eliminando rutinas diarias para enfocarse exclusivamente en antropometría, tratamientos, control térmico y consultas médicas.
- **Optimización de Base de Datos Room v3:** Índices compuestos, modo WAL (Write-Ahead Logging) y migración segura `MIGRATION_2_3`.

---

## [1.4.0] - 2026-11-04
### Añadido
- **Sistema de Versionado y Changelog:** Seguimiento integrado de versiones y visor interactivo de registro de cambios dentro de la app (Ajustes > Acerca de PequeCare > Novedades y Changelog).
- **Compatibilidad Dual SQLite & JSON en Google Drive:** Detección automática por encabezado magic bytes de respaldos binarios nativos (`SQLite format 3`) y paquetes JSON estructurados (`FamilyBackupPackage` / `ChildBackupPackage`), permitiendo restaurar sin pérdidas cualquier copia previa o moderna.
- **Gestión Avanzada de Perfiles:**
  - Edición en caliente de información del niño (nombre, apellido, pediatra, clínica, teléfono, seguro) sin reiniciar ni vaciar la base de datos.
  - Opción de clonación de perfil para facilitar el registro de gemelos/múltiples.
  - Eliminación profunda con borrado en cascada de todos los datos asociados (crecimiento, tomas, turnos, rutinas).

### Modificado
- **Optimización de Pantalla Resumen:**
  - Eliminación de redundancias en el saludo y tarjetas duplicadas de niños.
  - Transformación del botón de registro en *Crecimiento y Métricas* a un botón de acción rápida circular compacto con ícono `+`.
- **Nuevo Ícono de Aplicación:**
  - Ícono adaptativo y minimalista vectorizado que representa cuidado infantil y familia, optimizado para Material Design 3.

---

## [1.3.0] - 2026-11-03
### Añadido
- **Soporte Multi-Peque (Familia):**
  - Registro y gestión de múltiples niños en la misma instalación.
  - Selector superior y pestañas para alternar rápidamente entre perfiles conservando estados activos.
  - Respaldo selectivo en Google Drive: opción de subir/restaurar la base familiar completa o la ficha médica individual de un niño.
- **Sincronización en la Nube con Google Drive REST API:**
  - Vinculación segura de cuenta de Google.
  - Detección y listado interactivo de copias de seguridad en la nube.

### Corregido
- **Reorganización en Consultas Médicas:**
  - Reestructuración de campos en tarjetas de turnos médicos para evitar estiramientos o distorsión de filas en pantallas compactas y teléfonos plegables (Flip).

---

## [1.2.0] - 2026-11-02
### Añadido
- **Recordatorios y Notificaciones Pediátricas:**
  - Integración de `AlarmManager` con notificaciones exactas para tomas de medicamentos y turnos médicos programados.
- **Exportación de Informes Pediátricos:**
  - Generador de reportes médicos filtrados por fecha con exportación a PDF nativo.
  - Compartición directa a través de WhatsApp o Correo Electrónico.
- **Personalización Visual:**
  - Soporte completo para Modo Oscuro y Modo Claro adaptativo con paleta de colores pasteles relajantes.

---

## [1.1.0] - 2026-11-01
### Añadido
- **Métricas y Curvas de Crecimiento:**
  - Registro de peso, talla, perímetro cefálico e IMC con cálculo automático de percentiles y puntuaciones Z.
- **Módulo de Salud:**
  - Control de tratamientos farmacológicos, posología, horarios, duración y registro histórico de tomas administradas.
  - Registro de temperaturas corporales y síntomas febriles.
- **Rutina Diaria del Peque:**
  - Monitoreo de ciclos de sueño (siestas y noche).
  - Registro de tomas de lactancia, comidas y vasos de agua.
  - Seguimiento de actividades recreativas, educativas y motrices.

---

## [1.0.0] - 2026-10-31
### Añadido
- **Lanzamiento Inicial de PequeCare:**
  - Arquitectura moderna en Kotlin con Jetpack Compose y Material 3.
  - Base de datos local segura con Room SQLite.
  - Ficha médica base del niño/a.
