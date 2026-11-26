package com.pixelguard.applock.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.RoundedPolygon

/**
 * Full 8-tier Material 3 1.5.0 shape scale for Pixel Guard.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val PixelGuardShapes = Shapes(
    extraSmall = ShapeDefaults.ExtraSmall,
    small = ShapeDefaults.Small,
    medium = ShapeDefaults.Medium,
    large = ShapeDefaults.Large,
    extraLarge = ShapeDefaults.ExtraLarge,
    largeIncreased = ShapeDefaults.LargeIncreased,
    extraLargeIncreased = ShapeDefaults.ExtraLargeIncreased,
    extraExtraLarge = ShapeDefaults.ExtraExtraLarge
)

/**
 * Semantic Material 3 1.5.0 Expressive polygon shapes from [MaterialShapes].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object PixelExpressiveShapes {
    val SecurityCrest: RoundedPolygon
        get() = MaterialShapes.Cookie9Sided

    val ShieldSoftBurst: RoundedPolygon
        get() = MaterialShapes.SoftBurst

    val ActionCluster: RoundedPolygon
        get() = MaterialShapes.Clover4Leaf

    val RecoveryGem: RoundedPolygon
        get() = MaterialShapes.Gem

    val KeyBadge: RoundedPolygon
        get() = MaterialShapes.Pill

    val StatusBannerSlant: RoundedPolygon
        get() = MaterialShapes.Slanted

    val LoadingPolygons: List<RoundedPolygon>
        get() = listOf(
            MaterialShapes.SoftBurst,
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Pill,
            MaterialShapes.Gem
        )

    @Composable
    fun securityCrestShape(): Shape = SecurityCrest.toShape()

    @Composable
    fun shieldSoftBurstShape(): Shape = ShieldSoftBurst.toShape()

    @Composable
    fun actionClusterShape(): Shape = ActionCluster.toShape()

    @Composable
    fun recoveryGemShape(): Shape = RecoveryGem.toShape()
}
