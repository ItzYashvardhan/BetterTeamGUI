package me.justlime.betterTeamGUI.admin

import net.justlime.limeframegui.models.response.ActionTagRegistryResponse
import net.justlime.limeframegui.registry.gui.ActionRegistry

/**
 * Ensures actions are registered both with and without leading underscores
 * into LimeFrameGUI's internal ActionRegistry and codeActions cache,
 * eliminating "Warning: Button clicked with unknown action ID" issues.
 */
object SafeActionRegistry {
    private val codeActionsMap: MutableMap<String, (ActionTagRegistryResponse) -> Unit>? = try {
        val field = ActionRegistry::class.java.getDeclaredField("codeActions")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        field.get(null) as? MutableMap<String, (ActionTagRegistryResponse) -> Unit>
    } catch (_: Exception) {
        null
    }

    fun register(id: String, handler: (ActionTagRegistryResponse) -> Unit) {
        val raw = if (id.startsWith('_')) id.substring(1) else id
        val underscored = "_$raw"

        ActionRegistry.register(raw, handler)
        ActionRegistry.register(underscored, handler)

        codeActionsMap?.put(raw, handler)
        codeActionsMap?.put(underscored, handler)
    }
}
