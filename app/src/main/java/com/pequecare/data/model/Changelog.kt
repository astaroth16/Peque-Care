package com.pequecare.data.model

data class ChangelogEntry(
    val version: String,
    val date: String,
    val isLatest: Boolean = false,
    val highlights: String,
    val changes: List<ChangeItem>
)

data class ChangeItem(
    val type: ChangeType,
    val description: String
)

enum class ChangeType(val label: String, val emoji: String) {
    FEATURE("Novedad", "✨"),
    IMPROVEMENT("Mejora", "⚡"),
    FIX("Corrección", "🐛"),
    DESIGN("Diseño", "🎨"),
    SECURITY("Seguridad", "🔒")
}

object ChangelogProvider {
    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "3.0",
            date = "09 de Diciembre, 2026",
            isLatest = true,
            highlights = "Carnet Nacional de Vacunación (Argentina 2026), sección completa de Seguimiento de Bebés (0–2 años) con activación automática, Room v4 + Drive E2EE y migración a Gradle 9.9.3.",
            changes = listOf(
                ChangeItem(ChangeType.FEATURE, "Carnet de Vacunación oficial de Argentina (actualización 2026) con progreso, alertas por edad, vacunas adicionales e integración en el Informe Pediátrico PDF/WhatsApp."),
                ChangeItem(ChangeType.FEATURE, "Seguimiento de Bebés (0–2 años): lactancia materna con cronómetro dual, fórmula/leches en ml, Banco de Leche Materna con vencimientos automáticos SAP y registro de pañales/cuidados del recién nacido."),
                ChangeItem(ChangeType.DESIGN, "Modo Bebé oculto por defecto: se activa automáticamente al registrar un bebé de 0 a 24 meses para no recargar la interfaz de niños más grandes."),
                ChangeItem(ChangeType.SECURITY, "Base de datos Room v4 (MIGRATION_3_4) y respaldo cifrado AES-256-GCM en Google Drive con soporte para vacunas y cuidados del bebé."),
                ChangeItem(ChangeType.IMPROVEMENT, "Migración completa del motor de compilación a Gradle 9.9.3, AGP 9.5.3, Kotlin 2.5.0, KSP 2.3.15 y Room 2.8.5.")
            )
        ),
        ChangelogEntry(
            version = "2.1",
            date = "02 de Diciembre, 2026",
            isLatest = false,
            highlights = "Corrección crítica en respaldos de Google Drive, protección anti-sobrescritura vacía y detección automática de copias en dispositivos nuevos.",
            changes = listOf(
                ChangeItem(ChangeType.FIX, "Corregido el problema de copias con 0 perfiles al iniciar sesión en un dispositivo nuevo (protección en BackupWorker y repositorio Drive)."),
                ChangeItem(ChangeType.SECURITY, "Bloqueo estricto contra sobrescritura de respaldos en la nube desde bases vacías y validación de integridad antes de subir."),
                ChangeItem(ChangeType.FEATURE, "Detección automática de copias existentes en Google Drive al iniciar sesión en un teléfono nuevo."),
                ChangeItem(ChangeType.IMPROVEMENT, "Sanitización de respaldos legacy, integridad referencial estricta y confirmación con conteo real de perfiles y registros.")
            )
        ),
        ChangelogEntry(
            version = "2.0",
            date = "01 de Diciembre, 2026",
            isLatest = false,
            highlights = "Rediseño pediátrico integral, respaldos cifrados E2EE AES-256 en Google Drive, informe clínico A4 renovado, cronómetro persistente de sueño y actualizaciones OTA desde GitHub.",
            changes = listOf(
                ChangeItem(ChangeType.FEATURE, "Actualizaciones directas desde GitHub: revisa, descarga e instala nuevas versiones desde Ajustes."),
                ChangeItem(ChangeType.SECURITY, "Respaldos en Google Drive cifrados E2EE (AES-256-GCM + GZIP) con opción de Clave Maestra Personal."),
                ChangeItem(ChangeType.DESIGN, "Rediseño integral minimalista en paleta clínica PediatricTeal con mejor legibilidad y fluidez."),
                ChangeItem(ChangeType.DESIGN, "Nuevo Informe Pediátrico Clínico A4 (PDF y WhatsApp) enfocado en crecimiento, tratamientos, fiebre y consultas."),
                ChangeItem(ChangeType.FEATURE, "Cronómetro de sueño persistente en segundo plano con botones de Pausa/Detener en la notificación."),
                ChangeItem(ChangeType.IMPROVEMENT, "Base de datos Room v3 optimizada con índices compuestos, modo WAL y curvas oficiales SAP/Argentina.")
            )
        ),
        ChangelogEntry(
            version = "1.4.0",
            date = "04 de Noviembre, 2026",
            isLatest = false,
            highlights = "Compatibilidad dual en respaldos de Google Drive, clonación y edición de perfiles, y nuevo visor de registro de cambios.",
            changes = listOf(
                ChangeItem(ChangeType.FEATURE, "Sistema de Versionado y Changelog integrado en la aplicación."),
                ChangeItem(ChangeType.FEATURE, "Compatibilidad dual en Google Drive: reconoce bases de datos SQLite (.db) y respaldos JSON."),
                ChangeItem(ChangeType.FEATURE, "Edición de perfil del niño sin reinicios ni pérdida de base de datos."),
                ChangeItem(ChangeType.FEATURE, "Opción para clonar perfil (gemelos/múltiples) y eliminación profunda con cascada."),
                ChangeItem(ChangeType.DESIGN, "Optimización de pantalla Resumen: limpieza de redundancias y botón '+' compacto."),
                ChangeItem(ChangeType.DESIGN, "Nuevo ícono de la aplicación minimalista y moderno.")
            )
        ),
        ChangelogEntry(
            version = "1.3.0",
            date = "03 de Noviembre, 2026",
            highlights = "Soporte Multi-Peque con pestañas de cambio de perfil y respaldo selectivo en la nube.",
            changes = listOf(
                ChangeItem(ChangeType.FEATURE, "Soporte Multi-Peque: gestiona múltiples niños en una sola app."),
                ChangeItem(ChangeType.FEATURE, "Pestañas y selector de peques con transición fluida sin pérdida de estado."),
                ChangeItem(ChangeType.FEATURE, "Respaldo en Google Drive individual por niño o base completa familiar."),
                ChangeItem(ChangeType.FIX, "Reorganización de campos en Consultas Médicas para evitar distorsión en pantallas compactas.")
            )
        ),
        ChangelogEntry(
            version = "1.2.0",
            date = "02 de Noviembre, 2026",
            highlights = "Alarmas de tomas y citas, informes pediátricos para WhatsApp/PDF y personalización visual.",
            changes = listOf(
                ChangeItem(ChangeType.FEATURE, "Recordatorios y notificaciones precisas con AlarmManager para dosis y citas."),
                ChangeItem(ChangeType.FEATURE, "Generador de Informes Pediátricos con exportación a PDF y texto para WhatsApp."),
                ChangeItem(ChangeType.DESIGN, "Soporte completo para Modo Oscuro y Modo Claro con tonos pasteles.")
            )
        ),
        ChangelogEntry(
            version = "1.1.0",
            date = "01 de Noviembre, 2026",
            highlights = "Métricas de percentiles pediátricos, tratamientos farmacológicos y rutinas diarias.",
            changes = listOf(
                ChangeItem(ChangeType.FEATURE, "Curvas de crecimiento con percentiles pediátricos de peso, talla e IMC."),
                ChangeItem(ChangeType.FEATURE, "Módulo de salud con tomas de medicamentos, dosis y registro de fiebre."),
                ChangeItem(ChangeType.FEATURE, "Registro de rutinas: sueño, comidas y actividades.")
            )
        ),
        ChangelogEntry(
            version = "1.0.0",
            date = "31 de Octubre, 2026",
            highlights = "Lanzamiento oficial de PequeCare.",
            changes = listOf(
                ChangeItem(ChangeType.FEATURE, "Lanzamiento inicial con Jetpack Compose Material 3 y Room SQLite local.")
            )
        )
    )
}
