package com.bearbones.kumalift.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun KumaLottie(
    asset: KumaLottieAsset,
    modifier: Modifier,
    isPlaying: Boolean,
    loop: Boolean,
    restartKey: Any?,
    contentDescription: String?,
    onComplete: (() -> Unit)?
) {
    if (asset == KumaLottieAsset.LOADING && contentDescription != null) {
        StaticBarbellEmblem(
            modifier = modifier.kumaLottieSemantics(contentDescription),
            colors = KumaTheme.colors
        )
        return
    }
    KumaLottieFallback(
        asset = asset,
        modifier = modifier,
        contentDescription = contentDescription
    )
}
