package moe.yumeyuka.yumehub.ui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.glasmioGroupedListBackground

/** Rounds only the outer corners of a group whose rows are separate lazy items. */
@Composable
fun LazyGroupedRow(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val top = if (index == 0) 26.dp else 0.dp
    val bottom = if (index == count - 1) 26.dp else 0.dp
    GlasmioGroupedList(
        modifier =
            modifier.glasmioGroupedListBackground(
                ContinuousRoundedRectangle(
                    topStart = top,
                    topEnd = top,
                    bottomStart = bottom,
                    bottomEnd = bottom,
                ),
            ),
        framed = false,
        content = content,
    )
}
