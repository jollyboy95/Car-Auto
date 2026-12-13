package com.carauto.prototype

enum class DashboardStyle { CLASSIC_GRID, CLASSIC_SPLIT, HORIZON, STUDIO, EXECUTIVE, MINIMAL }
enum class Appearance { AUTOMATIC, LIGHT, DARK }
enum class DockPosition { LEFT, RIGHT, BOTTOM }

data class ThemePreferences(
    val style: DashboardStyle = DashboardStyle.HORIZON,
    val appearance: Appearance = Appearance.AUTOMATIC,
    val accentArgb: Long = 0xFFA78BFA,
    val dock: DockPosition = DockPosition.RIGHT,
    val cornerDp: Int = 16,
    val panelOpacity: Float = 0.95f,
    val iconDp: Int = 48,
    val spacingDp: Int = 12
) {
    init {
        require(accentArgb in 0xFF000000L..0xFFFFFFFFL)
        require(cornerDp in 0..24)
        require(panelOpacity in 0.75f..1f)
        require(iconDp in 48..72)
        require(spacingDp in 8..24)
    }
    fun isDark(vehicleNight: Boolean): Boolean = when (appearance) {
        Appearance.AUTOMATIC -> vehicleNight
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
}

object ThemePresets {
    fun forStyle(style: DashboardStyle): ThemePreferences = when (style) {
        DashboardStyle.CLASSIC_GRID -> ThemePreferences(style, accentArgb = 0xFF60A5FA, cornerDp = 20)
        DashboardStyle.CLASSIC_SPLIT -> ThemePreferences(style, accentArgb = 0xFF80CBC4, cornerDp = 12)
        DashboardStyle.HORIZON -> ThemePreferences(style)
        DashboardStyle.STUDIO -> ThemePreferences(style, accentArgb = 0xFF2DD4BF, spacingDp = 16)
        DashboardStyle.EXECUTIVE -> ThemePreferences(style, accentArgb = 0xFFD4B483, cornerDp = 8)
        DashboardStyle.MINIMAL -> ThemePreferences(style, cornerDp = 16, iconDp = 56)
    }
}
data class ThemeProfile(val name: String, val preferences: ThemePreferences) {
    init { require(name.isNotBlank()) }
}
