package io.github.acxxcxx.zecwear.watch

import io.github.acxxcxx.zecwear.shared.TxDirection
import io.github.acxxcxx.zecwear.shared.Zatoshi

/** A transaction reduced to what the watch may see, plus whether it can still matter. */
data class TxRow(
    val direction: TxDirection,
    val amount: Zatoshi,
    val minedHeight: Long?,
    val expired: Boolean,
)
