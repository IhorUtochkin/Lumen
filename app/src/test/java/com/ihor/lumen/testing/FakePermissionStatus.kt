package com.ihor.lumen.testing

import com.ihor.lumen.data.sensors.PermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow

class FakePermissionStatus(granted: Boolean = true) : PermissionStatus {

    override val granted = MutableStateFlow(granted)

    var grantOnRefresh: Boolean = granted

    override fun refresh() {
        granted.value = grantOnRefresh
    }
}
