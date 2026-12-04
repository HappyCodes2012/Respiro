package com.happy.codes.respiro.core.ui

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.designsystem.component.NumberInput
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroDimens
import com.happy.codes.respiro.core.designsystem.theme.RespiroShapes
import com.happy.codes.respiro.core.designsystem.theme.RespiroType

/** Square ± tile beside a weight field. */
@Composable
fun StepTile(icon: Int, description: String, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        containerColor = RespiroColors.Raised,
        contentColor = RespiroColors.Chalk,
        shape = RespiroShapes.Card,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .width(72.dp)
            .fillMaxHeight()
            .semantics { contentDescription = description },
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(30.dp))
    }
}

/** Big weight field with − and + tiles, as on the calculator and warm-up screens. */
@Composable
fun WeightStepper(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: WeightUnit,
    placeholder: String,
    invalid: Boolean,
    stepText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    /** Small chip at the top right of the field, such as "% of max". */
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(RespiroDimens.PlatesField),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepTile(DesignR.drawable.ic_minus, stringResource(R.string.plates_decrease_cd, stepText), onDecrease)
        RespiroCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            border = BorderStroke(2.dp, if (invalid) RespiroColors.Error else RespiroColors.Accent),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            // The label line keeps its own small height: an action chip hangs over it without
            // pushing the big number down, and the label ends with "…" before the chip instead
            // of running underneath it.
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    label.caps(),
                    style = RespiroType.Overline,
                    color = RespiroColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (action != null) {
                    Box(Modifier.wrapContentHeight(unbounded = true)) { action() }
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInput(
                    value = value,
                    onValueChange = { onValueChange(it.take(9)) },
                    style = RespiroType.Field,
                    placeholder = placeholder,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = label },
                )
                Text(
                    unitLabel(unit),
                    style = RespiroType.Unit.copy(fontSize = 22.sp),
                    color = RespiroColors.Muted,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        StepTile(DesignR.drawable.ic_plus, stringResource(R.string.plates_increase_cd, stepText), onIncrease)
    }
}
