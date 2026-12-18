package com.fabian.mifz150.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.fabian.mifz150.domain.MotoPart

val MotoPart.icon: ImageVector
    get() = when (this) {
        MotoPart.FRONT_WHEEL, MotoPart.REAR_WHEEL -> Icons.Rounded.TireRepair
        MotoPart.ENGINE -> Icons.Rounded.Settings
        MotoPart.CHAIN -> Icons.Rounded.Link
        MotoPart.BATTERY -> Icons.Rounded.BatteryChargingFull
        MotoPart.TANK -> Icons.Rounded.LocalGasStation
        MotoPart.FRONT_END -> Icons.Rounded.Tune
        MotoPart.LIGHTS -> Icons.Rounded.Highlight
        MotoPart.EXHAUST -> Icons.Rounded.Air
        MotoPart.GENERAL -> Icons.Rounded.TwoWheeler
    }

val GenericBuildIcon: ImageVector = Icons.Rounded.Build
