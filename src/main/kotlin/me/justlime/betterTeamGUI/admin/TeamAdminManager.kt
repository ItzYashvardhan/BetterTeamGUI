package me.justlime.betterTeamGUI.admin

import com.booksaw.betterTeams.Main
import com.booksaw.betterTeams.Team
import com.booksaw.betterTeams.events.ChestManagement
import me.justlime.betterTeamGUI.BetterTeamGUI
import me.justlime.betterTeamGUI.foliaLib
import net.justlime.limeframegui.manager.GuiManager
import net.justlime.limeframegui.registry.component.PlaceholderRegistry
import net.justlime.limeframegui.registry.gui.ActionRegistry
import net.justlime.limeframegui.registry.gui.PageRegistry
import org.bukkit.Sound
import org.bukkit.entity.Player

object TeamAdminManager {

    fun registerAll() {
        registerPlaceholders()
        registerActions()
        registerPageAliases()
    }

    private fun registerPageAliases() {
        // Ensure "teamadmin_view" and "admin/teamadmin_view" both resolve seamlessly
        foliaLib.scheduler.runLater(Runnable {
            val adminPage = PageRegistry.get("admin/teamadmin_view")
            if (adminPage != null) {
                @Suppress("UNCHECKED_CAST")
                (PageRegistry.getPages() as? MutableMap<String, Any>)?.put("teamadmin_view", adminPage)
            }
        }, 5)
    }

    private fun registerPlaceholders() {
        // Chat spy status
        PlaceholderRegistry.register("admin_chatspy") { player, _ ->
            val chatManagement = Main.plugin.chatManagement
            if (chatManagement != null && chatManagement.spy.contains(player)) "true" else "false"
        }

        // Chest claims server-wide status
        PlaceholderRegistry.register("admin_chest_claims") { _, _ ->
            if (ChestManagement.enableClaims) "true" else "false"
        }

        // Statistics
        PlaceholderRegistry.register("admin_total_teams") { _, _ ->
            try {
                Team.getTeamManager().loadedTeamListClone.size.toString()
            } catch (_: Exception) {
                "0"
            }
        }

        PlaceholderRegistry.register("admin_total_players") { _, _ ->
            try {
                var count = 0
                for (team in Team.getTeamManager().loadedTeamListClone.values) {
                    count += team.members.size()
                }
                count.toString()
            } catch (_: Exception) {
                "0"
            }
        }

        // Boolean configurations
        val boolKeys = listOf(
            "disableCombat",
            "disablePotions",
            "playerDamageSelf",
            "collide",
            "canSeeFriendlyInvisibles",
            "privateDeath",
            "privateName",
            "colorTeamName",
            "logTeamChat",
            "allowToggleTeamChat",
            "announceTeamJoin",
            "announceTeamLeave",
            "announceTeamDisband",
            "singleOwner",
            "enforceTag",
            "allowPassword",
            "allowAllyChests",
            "noTeleport",
            "useVault",
            "useShortMoney"
        )

        for (key in boolKeys) {
            PlaceholderRegistry.register("admin_cfg_$key") { _, _ ->
                Main.plugin.config.getBoolean(key).toString()
            }
        }

        // Nested booleans
        PlaceholderRegistry.register("admin_cfg_anchor_enable") { _, _ ->
            Main.plugin.config.getBoolean("anchor.enable").toString()
        }
        PlaceholderRegistry.register("admin_cfg_anchor_checkAnchoredPlayer") { _, _ ->
            Main.plugin.config.getBoolean("anchor.checkAnchoredPlayer").toString()
        }

        // Numeric & string configurations
        val intKeys = listOf(
            "maxTeamLength",
            "minTeamLength",
            "maxTagLength",
            "maxTitleLength",
            "allyLimit",
            "invite",
            "tpDelay"
        )

        for (key in intKeys) {
            PlaceholderRegistry.register("admin_cfg_$key") { _, _ ->
                Main.plugin.config.getInt(key).toString()
            }
        }

        PlaceholderRegistry.register("admin_cfg_displayTeamName") { _, _ ->
            Main.plugin.config.getString("displayTeamName") ?: "prefix"
        }
    }

    private fun toggleConfig(player: Player, path: String, pageToRefresh: String) {
        val current = Main.plugin.config.getBoolean(path)
        val newValue = !current
        Main.plugin.config.set(path, newValue)
        Main.plugin.saveConfig()

        try {
            val sound = if (newValue) Sound.BLOCK_NOTE_BLOCK_PLING else Sound.BLOCK_NOTE_BLOCK_BASS
            val pitch = if (newValue) 2.0f else 1.0f
            player.playSound(player.location, sound, 1.0f, pitch)
        } catch (_: Exception) {}

        GuiManager.open(player, pageToRefresh, recordHistory = false)
    }

    private fun registerActions() {
        // Combat Toggles
        SafeActionRegistry.register("admin_toggle_combat") { resp ->
            toggleConfig(resp.player, "disableCombat", "admin/config_combat")
        }
        SafeActionRegistry.register("admin_toggle_potions") { resp ->
            toggleConfig(resp.player, "disablePotions", "admin/config_combat")
        }
        SafeActionRegistry.register("admin_toggle_self_damage") { resp ->
            toggleConfig(resp.player, "playerDamageSelf", "admin/config_combat")
        }
        SafeActionRegistry.register("admin_toggle_collide") { resp ->
            toggleConfig(resp.player, "collide", "admin/config_combat")
        }
        SafeActionRegistry.register("admin_toggle_invisibles") { resp ->
            toggleConfig(resp.player, "canSeeFriendlyInvisibles", "admin/config_combat")
        }

        // Chat & Social Toggles
        SafeActionRegistry.register("admin_toggle_color_team_name") { resp ->
            toggleConfig(resp.player, "colorTeamName", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_toggle_log_team_chat") { resp ->
            toggleConfig(resp.player, "logTeamChat", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_toggle_toggle_chat") { resp ->
            toggleConfig(resp.player, "allowToggleTeamChat", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_toggle_announce_join") { resp ->
            toggleConfig(resp.player, "announceTeamJoin", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_toggle_announce_leave") { resp ->
            toggleConfig(resp.player, "announceTeamLeave", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_toggle_announce_disband") { resp ->
            toggleConfig(resp.player, "announceTeamDisband", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_toggle_private_death") { resp ->
            toggleConfig(resp.player, "privateDeath", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_toggle_private_name") { resp ->
            toggleConfig(resp.player, "privateName", "admin/config_chat")
        }
        SafeActionRegistry.register("admin_cycle_display_name") { resp ->
            val current = Main.plugin.config.getString("displayTeamName") ?: "prefix"
            val next = when (current.lowercase()) {
                "prefix" -> "suffix"
                "suffix" -> "false"
                else -> "prefix"
            }
            Main.plugin.config.set("displayTeamName", next)
            Main.plugin.saveConfig()
            try {
                resp.player.playSound(resp.player.location, Sound.UI_BUTTON_CLICK, 1.0f, 1.5f)
            } catch (_: Exception) {}
            GuiManager.open(resp.player, "admin/config_chat", recordHistory = false)
        }

        // General & Mechanics Toggles
        SafeActionRegistry.register("admin_toggle_single_owner") { resp ->
            toggleConfig(resp.player, "singleOwner", "admin/config_general")
        }
        SafeActionRegistry.register("admin_toggle_enforce_tag") { resp ->
            toggleConfig(resp.player, "enforceTag", "admin/config_general")
        }
        SafeActionRegistry.register("admin_toggle_allow_password") { resp ->
            toggleConfig(resp.player, "allowPassword", "admin/config_general")
        }
        SafeActionRegistry.register("admin_toggle_ally_chests") { resp ->
            toggleConfig(resp.player, "allowAllyChests", "admin/config_general")
        }
        SafeActionRegistry.register("admin_toggle_no_teleport") { resp ->
            toggleConfig(resp.player, "noTeleport", "admin/config_general")
        }
        SafeActionRegistry.register("admin_toggle_anchor_enable") { resp ->
            toggleConfig(resp.player, "anchor.enable", "admin/config_general")
        }
        SafeActionRegistry.register("admin_toggle_anchor_check") { resp ->
            toggleConfig(resp.player, "anchor.checkAnchoredPlayer", "admin/config_general")
        }

        // Economy Toggles
        SafeActionRegistry.register("admin_toggle_vault") { resp ->
            toggleConfig(resp.player, "useVault", "admin/config_economy")
        }
        SafeActionRegistry.register("admin_toggle_short_money") { resp ->
            toggleConfig(resp.player, "useShortMoney", "admin/config_economy")
        }

        // Chat Spy Toggle
        SafeActionRegistry.register("admin_toggle_chatspy") { resp ->
            val chatManagement = Main.plugin.chatManagement
            if (chatManagement != null) {
                if (chatManagement.spy.contains(resp.player)) {
                    chatManagement.spy.remove(resp.player)
                } else {
                    chatManagement.spy.add(resp.player)
                }
            }
            try {
                resp.player.playSound(resp.player.location, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.6f)
            } catch (_: Exception) {}
            GuiManager.open(resp.player, "admin/teamadmin_view", recordHistory = false)
        }

        // Chest Claims Toggle
        SafeActionRegistry.register("admin_toggle_chest_claims") { resp ->
            ChestManagement.enableClaims = !ChestManagement.enableClaims
            try {
                resp.player.playSound(resp.player.location, Sound.BLOCK_CHEST_LOCKED, 1.0f, 1.2f)
            } catch (_: Exception) {}
            GuiManager.open(resp.player, "admin/teamadmin_view", recordHistory = false)
        }

        // BetterTeams Reload
        SafeActionRegistry.register("admin_reload_betterteams") { resp ->
            Main.plugin.reload()
            try {
                resp.player.playSound(resp.player.location, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f)
            } catch (_: Exception) {}
            GuiManager.open(resp.player, "admin/teamadmin_view", recordHistory = false)
        }

        // Numeric Setters from Anvil Inputs
        registerAnvilIntSetter("admin_set_max_team_length", "maxTeamLength", "admin/config_general")
        registerAnvilIntSetter("admin_set_min_team_length", "minTeamLength", "admin/config_general")
        registerAnvilIntSetter("admin_set_max_tag_length", "maxTagLength", "admin/config_general")
        registerAnvilIntSetter("admin_set_max_title_length", "maxTitleLength", "admin/config_general")
        registerAnvilIntSetter("admin_set_ally_limit", "allyLimit", "admin/config_general")
        registerAnvilIntSetter("admin_set_invite_expiry", "invite", "admin/config_general")
        registerAnvilIntSetter("admin_set_tp_delay", "tpDelay", "admin/config_general")
    }

    private fun registerAnvilIntSetter(actionId: String, configPath: String, returnPage: String) {
        SafeActionRegistry.register(actionId) { resp ->
            val inputStr = resp.context?.localPlaceholders?.get("input") ?: resp.payload
            val number = inputStr.trim().toIntOrNull()
            if (number != null) {
                Main.plugin.config.set(configPath, number)
                Main.plugin.saveConfig()
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.8f)
                } catch (_: Exception) {}
            }
            GuiManager.open(resp.player, returnPage, recordHistory = false)
        }
    }
}
