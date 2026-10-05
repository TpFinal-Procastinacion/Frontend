package com.launcher.antiadiccion.data.permissions

import com.launcher.antiadiccion.domain.permissions.CapabilityId
import com.launcher.antiadiccion.domain.permissions.EstadoPermiso

class FakeCapabilityRepository(
    var currentCapabilities: List<EstadoPermiso>,
    var grantActions: Map<CapabilityId, CapabilityGrantAction> = emptyMap(),
    var shouldFail: Boolean = false,
) : CapabilityRepository {
    override fun getCapabilities(): List<EstadoPermiso> {
        check(!shouldFail) { "Permission status unavailable" }
        return currentCapabilities
    }

    override fun getGrantAction(id: CapabilityId): CapabilityGrantAction? {
        check(!shouldFail) { "Permission action unavailable" }
        return grantActions[id]
    }
}
