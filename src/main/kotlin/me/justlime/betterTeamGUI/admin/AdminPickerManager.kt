package me.justlime.betterTeamGUI.admin

import com.booksaw.betterTeams.PlayerRank
import com.booksaw.betterTeams.Team
import com.booksaw.betterTeams.TeamPlayer
import com.booksaw.betterTeams.events.InventoryManagement
import me.justlime.betterTeamGUI.utilities.runOnEntity
import me.justlime.betterTeamGUI.utilities.teleportFoliaSafe
import net.justlime.limeframegui.manager.GuiManager
import net.justlime.limeframegui.registry.component.PlaceholderRegistry
import net.justlime.limeframegui.registry.gui.ListPopulatorRegistry
import org.bukkit.Bukkit
import org.bukkit.Sound
import org.bukkit.entity.Player
import java.util.UUID

enum class TeamPickerIntent {
    MANAGE,
    ECHEST,
    TELEPORT,
    DISBAND,
    SET_MONEY,
    ADD_MONEY,
    SET_SCORE,
    ADD_SCORE
}

object AdminPickerManager {

    val teamSearchQueries = mutableMapOf<UUID, String?>()
    val memberSearchQueries = mutableMapOf<UUID, String?>()

    val teamPickerIntents = mutableMapOf<UUID, TeamPickerIntent>()

    val selectedTeam = mutableMapOf<UUID, Team?>()
    val selectedMember = mutableMapOf<UUID, TeamPlayer?>()

    fun registerAll() {
        registerPopulators()
        registerActions()
        registerPlaceholders()
    }

    private fun registerPopulators() {
        // ----------------------------------------------------
        // TEAM PICKER POPULATOR
        // ----------------------------------------------------
        ListPopulatorRegistry.register("admin_teams_picker") { response ->
            val player = response.player
            val templatesMap = response.mask.templates
            val query = teamSearchQueries[player.uniqueId]

            var teams = Team.getTeamManager().loadedTeamListClone.values.toList()
            if (!query.isNullOrBlank()) {
                teams = teams.filter {
                    it.name.contains(query, ignoreCase = true) ||
                    (it.tag != null && it.tag.contains(query, ignoreCase = true))
                }
            }

            val template = templatesMap["team_item"] ?: return@register emptyList()

            teams.mapNotNull { team ->
                val ownerRank = team.members.getRank(PlayerRank.OWNER)
                val ownerPlayer = ownerRank.firstOrNull()?.player ?: Bukkit.getOfflinePlayer(team.id)

                val teamPlaceholders = mapOf(
                    "team" to team.name,
                    "team_color" to (team.color?.name?.lowercase() ?: "white"),
                    "team_tag" to (team.tag ?: "None"),
                    "team_size" to team.members.size().toString(),
                    "team_limit" to team.teamLimit.toString(),
                    "team_level" to team.level.toString(),
                    "team_score" to team.score.toString(),
                    "team_money" to team.balance,
                    "team_owner" to (ownerPlayer.name ?: "Unknown")
                )

                template.clone().apply {
                    this.style.offlinePlayer = ownerPlayer
                    this.style.placeholder.putAll(teamPlaceholders)
                    this.style.viewer = null
                    this.baseItem = this.baseItem.clone()
                }
            }
        }

        // ----------------------------------------------------
        // MEMBER PICKER POPULATOR
        // ----------------------------------------------------
        ListPopulatorRegistry.register("admin_members_picker") { response ->
            val player = response.player
            val templatesMap = response.mask.templates
            val query = memberSearchQueries[player.uniqueId]

            val allMembers = mutableListOf<Pair<Team, TeamPlayer>>()
            for (team in Team.getTeamManager().loadedTeamListClone.values) {
                val owners = team.members.getRank(PlayerRank.OWNER)
                val admins = team.members.getRank(PlayerRank.ADMIN)
                val defaults = team.members.getRank(PlayerRank.DEFAULT)
                for (tp in owners + admins + defaults) {
                    allMembers.add(Pair(team, tp))
                }
            }

            var filtered = allMembers.toList()
            if (!query.isNullOrBlank()) {
                filtered = filtered.filter { (team, tp) ->
                    (tp.player.name != null && tp.player.name!!.contains(query, ignoreCase = true)) ||
                    team.name.contains(query, ignoreCase = true)
                }
            }

            val template = templatesMap["member_item"] ?: return@register emptyList()

            filtered.map { (team, tp) ->
                val offlinePlayer = tp.player
                val playerName = offlinePlayer.name ?: "Unknown"
                val isOnline = offlinePlayer.isOnline

                val memberPlaceholders = mapOf(
                    "team_player" to playerName,
                    "team" to team.name,
                    "rank" to tp.rank.name,
                    "online_status" to if (isOnline) "<green>Online</green>" else "<gray>Offline</gray>"
                )

                template.clone().apply {
                    this.style.offlinePlayer = offlinePlayer
                    this.style.placeholder.putAll(memberPlaceholders)
                    this.style.viewer = null
                    this.baseItem = this.baseItem.clone()
                }
            }
        }
    }

    private fun registerActions() {
        // --- Intent Openers (Attaching Buttons Directly to Picker) ---
        SafeActionRegistry.register("admin_intent_team_manage") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.MANAGE
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        SafeActionRegistry.register("admin_intent_team_echest") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.ECHEST
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        SafeActionRegistry.register("admin_intent_team_teleport") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.TELEPORT
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        SafeActionRegistry.register("admin_intent_team_disband") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.DISBAND
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        SafeActionRegistry.register("admin_intent_team_money_set") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.SET_MONEY
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        SafeActionRegistry.register("admin_intent_team_money_add") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.ADD_MONEY
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        SafeActionRegistry.register("admin_intent_team_score_set") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.SET_SCORE
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        SafeActionRegistry.register("admin_intent_team_score_add") { resp ->
            teamPickerIntents[resp.player.uniqueId] = TeamPickerIntent.ADD_SCORE
            GuiManager.open(resp.player, "admin/team_picker_view")
        }

        // --- Team Picker Search Controls ---
        SafeActionRegistry.register("admin_action_search_team") { resp ->
            GuiManager.open(resp.player, "admin/search_team")
        }

        SafeActionRegistry.register("admin_action_clear_team_search") { resp ->
            teamSearchQueries[resp.player.uniqueId] = null
            try {
                resp.player.playSound(resp.player.location, Sound.UI_BUTTON_CLICK, 1.0f, 1.5f)
            } catch (_: Exception) {}
            GuiManager.open(resp.player, "admin/team_picker_view", recordHistory = false)
        }

        SafeActionRegistry.register("admin_apply_search_team") { resp ->
            val query = resp.context?.localPlaceholders?.get("input") ?: resp.payload
            teamSearchQueries[resp.player.uniqueId] = query.takeIf { it.isNotBlank() }
            GuiManager.open(resp.player, "admin/team_picker_view", recordHistory = false)
        }

        // --- Team Selection Execution ---
        SafeActionRegistry.register("admin_select_team_left") { resp ->
            val team = resolveTeam(resp) ?: return@register
            handleTeamSelection(resp.player, team)
        }

        SafeActionRegistry.register("admin_select_team_right") { resp ->
            val team = resolveTeam(resp) ?: return@register
            val intent = teamPickerIntents[resp.player.uniqueId] ?: TeamPickerIntent.MANAGE
            if (intent != TeamPickerIntent.MANAGE) {
                handleTeamSelection(resp.player, team)
            } else {
                if (team.teamHome != null) {
                    resp.player.teleportFoliaSafe(team.teamHome)
                    try {
                        resp.player.playSound(resp.player.location, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f)
                    } catch (_: Exception) {}
                } else {
                    resp.player.sendMessage("§cThis team does not have a team home set.")
                }
            }
        }

        SafeActionRegistry.register("admin_select_team_shift") { resp ->
            val team = resolveTeam(resp) ?: return@register
            val intent = teamPickerIntents[resp.player.uniqueId] ?: TeamPickerIntent.MANAGE
            if (intent != TeamPickerIntent.MANAGE) {
                handleTeamSelection(resp.player, team)
            } else {
                openTeamEchest(resp.player, team)
            }
        }

        SafeActionRegistry.register("admin_select_team") { resp ->
            val team = resolveTeam(resp) ?: return@register
            handleTeamSelection(resp.player, team)
        }

        // --- Team Action View Operations ---
        SafeActionRegistry.register("admin_team_action_tp") { resp ->
            val team = selectedTeam[resp.player.uniqueId]
            if (team?.teamHome != null) {
                resp.player.teleportFoliaSafe(team.teamHome)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f)
                } catch (_: Exception) {}
            } else {
                resp.player.sendMessage("§cThis team does not have a team home set.")
            }
        }

        SafeActionRegistry.register("admin_team_action_echest") { resp ->
            val team = selectedTeam[resp.player.uniqueId] ?: resolveTeam(resp)
            if (team != null) {
                openTeamEchest(resp.player, team)
            }
        }

        SafeActionRegistry.register("admin_inspect_echest") { resp ->
            val team = selectedTeam[resp.player.uniqueId] ?: resolveTeam(resp)
            if (team != null) {
                openTeamEchest(resp.player, team)
            }
        }

        SafeActionRegistry.register("admin_team_action_disband") { resp ->
            val team = selectedTeam[resp.player.uniqueId]
            if (team != null) {
                team.disband(resp.player)
                selectedTeam.remove(resp.player.uniqueId)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.2f)
                } catch (_: Exception) {}
                GuiManager.open(resp.player, "admin/team_picker_view", recordHistory = false)
            }
        }

        SafeActionRegistry.register("admin_team_action_view_members") { resp ->
            val team = selectedTeam[resp.player.uniqueId]
            if (team != null) {
                memberSearchQueries[resp.player.uniqueId] = team.name
                GuiManager.open(resp.player, "admin/member_picker_view", recordHistory = true)
            }
        }

        SafeActionRegistry.register("admin_prompt_team_money_set") { resp ->
            GuiManager.open(resp.player, "admin/team_money_set")
        }

        SafeActionRegistry.register("admin_apply_team_money_set") { resp ->
            val team = selectedTeam[resp.player.uniqueId]
            val inputStr = resp.context?.localPlaceholders?.get("input") ?: resp.payload
            val amount = inputStr.trim().toDoubleOrNull()
            if (team != null && amount != null) {
                team.setMoney(amount)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.8f)
                } catch (_: Exception) {}
            }
            GuiManager.open(resp.player, "admin/team_action_view", recordHistory = false)
        }

        SafeActionRegistry.register("admin_prompt_team_money_add") { resp ->
            GuiManager.open(resp.player, "admin/team_money_add")
        }

        SafeActionRegistry.register("admin_apply_team_money_add") { resp ->
            val team = selectedTeam[resp.player.uniqueId]
            val inputStr = resp.context?.localPlaceholders?.get("input") ?: resp.payload
            val amount = inputStr.trim().toDoubleOrNull()
            if (team != null && amount != null) {
                team.setMoney(team.money + amount)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.8f)
                } catch (_: Exception) {}
            }
            GuiManager.open(resp.player, "admin/team_action_view", recordHistory = false)
        }

        SafeActionRegistry.register("admin_prompt_team_score_set") { resp ->
            GuiManager.open(resp.player, "admin/team_score_set")
        }

        SafeActionRegistry.register("admin_apply_team_score_set") { resp ->
            val team = selectedTeam[resp.player.uniqueId]
            val inputStr = resp.context?.localPlaceholders?.get("input") ?: resp.payload
            val score = inputStr.trim().toIntOrNull()
            if (team != null && score != null) {
                team.setScore(score)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.8f)
                } catch (_: Exception) {}
            }
            GuiManager.open(resp.player, "admin/team_action_view", recordHistory = false)
        }

        SafeActionRegistry.register("admin_prompt_team_score_add") { resp ->
            GuiManager.open(resp.player, "admin/team_score_add")
        }

        SafeActionRegistry.register("admin_apply_team_score_add") { resp ->
            val team = selectedTeam[resp.player.uniqueId]
            val inputStr = resp.context?.localPlaceholders?.get("input") ?: resp.payload
            val score = inputStr.trim().toIntOrNull()
            if (team != null && score != null) {
                team.setScore(team.score + score)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.8f)
                } catch (_: Exception) {}
            }
            GuiManager.open(resp.player, "admin/team_action_view", recordHistory = false)
        }

        // --- Member Picker Search Controls ---
        SafeActionRegistry.register("admin_action_search_member") { resp ->
            GuiManager.open(resp.player, "admin/search_member")
        }

        SafeActionRegistry.register("admin_action_clear_member_search") { resp ->
            memberSearchQueries[resp.player.uniqueId] = null
            try {
                resp.player.playSound(resp.player.location, Sound.UI_BUTTON_CLICK, 1.0f, 1.5f)
            } catch (_: Exception) {}
            GuiManager.open(resp.player, "admin/member_picker_view", recordHistory = false)
        }

        SafeActionRegistry.register("admin_apply_search_member") { resp ->
            val query = resp.context?.localPlaceholders?.get("input") ?: resp.payload
            memberSearchQueries[resp.player.uniqueId] = query.takeIf { it.isNotBlank() }
            GuiManager.open(resp.player, "admin/member_picker_view", recordHistory = false)
        }

        // --- Member Selection Action ---
        SafeActionRegistry.register("admin_select_member") { resp ->
            val playerName = resp.context?.localPlaceholders?.get("team_player")
                ?: resp.item?.style?.placeholder?.get("team_player")
                ?: resp.item?.style?.offlinePlayer?.name
            @Suppress("DEPRECATION")
            val offlinePlayer = resp.item?.style?.offlinePlayer ?: Bukkit.getOfflinePlayer(playerName ?: "")
            val team = Team.getTeam(offlinePlayer)
            val tp = team?.getTeamPlayer(offlinePlayer)
            if (tp != null) {
                selectedMember[resp.player.uniqueId] = tp
                selectedTeam[resp.player.uniqueId] = team
                try {
                    resp.player.playSound(resp.player.location, Sound.UI_BUTTON_CLICK, 1.0f, 1.2f)
                } catch (_: Exception) {}
                GuiManager.open(resp.player, "admin/member_action_view", recordHistory = true)
            }
        }

        // --- Member Action Operations ---
        SafeActionRegistry.register("admin_member_action_tp") { resp ->
            val tp = selectedMember[resp.player.uniqueId]
            val onlineTarget = tp?.player?.player
            if (onlineTarget != null && onlineTarget.isOnline) {
                resp.player.teleportFoliaSafe(onlineTarget.location)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f)
                } catch (_: Exception) {}
            } else {
                resp.player.sendMessage("§cThat player is currently offline.")
            }
        }

        SafeActionRegistry.register("admin_member_action_promote") { resp ->
            val tp = selectedMember[resp.player.uniqueId]
            val team = selectedTeam[resp.player.uniqueId] ?: tp?.let { Team.getTeam(it.player) }
            if (team != null && tp != null) {
                team.promotePlayer(tp)
                try {
                    resp.player.playSound(resp.player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f)
                } catch (_: Exception) {}
                GuiManager.open(resp.player, "admin/member_action_view", recordHistory = false)
            }
        }

        SafeActionRegistry.register("admin_member_action_demote") { resp ->
            val tp = selectedMember[resp.player.uniqueId]
            val team = selectedTeam[resp.player.uniqueId] ?: tp?.let { Team.getTeam(it.player) }
            if (team != null && tp != null) {
                team.demotePlayer(tp)
                try {
                    resp.player.playSound(resp.player.location, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f)
                } catch (_: Exception) {}
                GuiManager.open(resp.player, "admin/member_action_view", recordHistory = false)
            }
        }

        SafeActionRegistry.register("admin_member_action_kick") { resp ->
            val tp = selectedMember[resp.player.uniqueId]
            val team = selectedTeam[resp.player.uniqueId] ?: tp?.let { Team.getTeam(it.player) }
            if (team != null && tp != null) {
                team.removePlayer(tp)
                selectedMember.remove(resp.player.uniqueId)
                try {
                    resp.player.playSound(resp.player.location, Sound.BLOCK_ANVIL_LAND, 0.7f, 1.2f)
                } catch (_: Exception) {}
                GuiManager.open(resp.player, "admin/member_picker_view", recordHistory = false)
            }
        }

        SafeActionRegistry.register("admin_member_action_ban") { resp ->
            val tp = selectedMember[resp.player.uniqueId]
            val team = selectedTeam[resp.player.uniqueId] ?: tp?.let { Team.getTeam(it.player) }
            if (team != null && tp != null) {
                team.banPlayer(tp.player)
                selectedMember.remove(resp.player.uniqueId)
                try {
                    resp.player.playSound(resp.player.location, Sound.BLOCK_ANVIL_LAND, 0.7f, 1.0f)
                } catch (_: Exception) {}
                GuiManager.open(resp.player, "admin/member_picker_view", recordHistory = false)
            }
        }
    }

    fun openTeamEchest(player: Player, team: Team) {
        player.closeInventory()
        player.runOnEntity {
            InventoryManagement.adminViewers[player] = team
            player.openInventory(team.echest)
            try {
                player.playSound(player.location, Sound.BLOCK_ENDER_CHEST_OPEN, 1.0f, 1.0f)
            } catch (_: Exception) {}
        }
    }

    private fun resolveTeam(resp: net.justlime.limeframegui.models.response.ActionTagRegistryResponse): Team? {
        val teamName = resp.context?.localPlaceholders?.get("team")
            ?: resp.item?.style?.placeholder?.get("team")
            ?: ""
        if (teamName.isNotBlank()) {
            val t = Team.getTeam(teamName)
            if (t != null) return t
        }
        val offlinePlayer = resp.item?.style?.offlinePlayer
        if (offlinePlayer != null) {
            val t = Team.getTeam(offlinePlayer)
            if (t != null) return t
        }
        return selectedTeam[resp.player.uniqueId]
    }

    private fun handleTeamSelection(player: Player, team: Team) {
        val intent = teamPickerIntents[player.uniqueId] ?: TeamPickerIntent.MANAGE
        when (intent) {
            TeamPickerIntent.ECHEST -> {
                openTeamEchest(player, team)
            }
            TeamPickerIntent.TELEPORT -> {
                if (team.teamHome != null) {
                    player.teleportFoliaSafe(team.teamHome)
                    try {
                        player.playSound(player.location, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f)
                    } catch (_: Exception) {}
                } else {
                    player.sendMessage("§cThis team does not have a team home set.")
                }
            }
            TeamPickerIntent.DISBAND -> {
                team.disband(player)
                selectedTeam.remove(player.uniqueId)
                try {
                    player.playSound(player.location, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.2f)
                } catch (_: Exception) {}
                player.sendMessage("§aTeam ${team.name} has been disbanded.")
                GuiManager.open(player, "admin/team_picker_view", recordHistory = false)
            }
            TeamPickerIntent.SET_MONEY -> {
                selectedTeam[player.uniqueId] = team
                GuiManager.open(player, "admin/team_money_set")
            }
            TeamPickerIntent.ADD_MONEY -> {
                selectedTeam[player.uniqueId] = team
                GuiManager.open(player, "admin/team_money_add")
            }
            TeamPickerIntent.SET_SCORE -> {
                selectedTeam[player.uniqueId] = team
                GuiManager.open(player, "admin/team_score_set")
            }
            TeamPickerIntent.ADD_SCORE -> {
                selectedTeam[player.uniqueId] = team
                GuiManager.open(player, "admin/team_score_add")
            }
            TeamPickerIntent.MANAGE -> {
                selectedTeam[player.uniqueId] = team
                try {
                    player.playSound(player.location, Sound.UI_BUTTON_CLICK, 1.0f, 1.2f)
                } catch (_: Exception) {}
                GuiManager.open(player, "admin/team_action_view", recordHistory = true)
            }
        }
    }

    private fun registerPlaceholders() {
        PlaceholderRegistry.register("admin_team_picker_dynamic_title") { player, _ ->
            val query = teamSearchQueries[player.uniqueId]
            val count = Team.getTeamManager().loadedTeamListClone.size
            if (!query.isNullOrBlank()) {
                "<bold><gradient:#00C9FF:#92FE9D>Teams matching: \"$query\" ($count)</gradient></bold>"
            } else {
                when (teamPickerIntents[player.uniqueId] ?: TeamPickerIntent.MANAGE) {
                    TeamPickerIntent.ECHEST -> "<bold><gradient:#7C4DFF:#B388FF>Select Team to Inspect Enderchest ($count)</gradient></bold>"
                    TeamPickerIntent.TELEPORT -> "<bold><gradient:#E040FB:#EA80FC>Select Team to Teleport Home ($count)</gradient></bold>"
                    TeamPickerIntent.DISBAND -> "<bold><gradient:#FF1744:#FF8A80>Select Team to Disband ($count)</gradient></bold>"
                    TeamPickerIntent.SET_MONEY -> "<bold><gradient:#FFD54F:#FFA000>Select Team to Set Bank Balance ($count)</gradient></bold>"
                    TeamPickerIntent.ADD_MONEY -> "<bold><gradient:#FFD54F:#FFA000>Select Team to Add Bank Balance ($count)</gradient></bold>"
                    TeamPickerIntent.SET_SCORE -> "<bold><gradient:#4FC3F7:#0288D1>Select Team to Set Score ($count)</gradient></bold>"
                    TeamPickerIntent.ADD_SCORE -> "<bold><gradient:#4FC3F7:#0288D1>Select Team to Add Score ($count)</gradient></bold>"
                    TeamPickerIntent.MANAGE -> "<bold><gradient:#00C9FF:#92FE9D>Team Picker Directory ($count)</gradient></bold>"
                }
            }
        }

        PlaceholderRegistry.register("admin_team_action_hint") { player, _ ->
            when (teamPickerIntents[player.uniqueId] ?: TeamPickerIntent.MANAGE) {
                TeamPickerIntent.ECHEST -> "<yellow>Click</yellow> <gray>to inspect team enderchest</gray>"
                TeamPickerIntent.TELEPORT -> "<yellow>Click</yellow> <gray>to teleport to team home</gray>"
                TeamPickerIntent.DISBAND -> "<red>Click</red> <gray>to permanently disband this team</gray>"
                TeamPickerIntent.SET_MONEY -> "<yellow>Click</yellow> <gray>to enter new bank balance</gray>"
                TeamPickerIntent.ADD_MONEY -> "<yellow>Click</yellow> <gray>to enter amount to deposit</gray>"
                TeamPickerIntent.SET_SCORE -> "<yellow>Click</yellow> <gray>to enter new team score</gray>"
                TeamPickerIntent.ADD_SCORE -> "<yellow>Click</yellow> <gray>to enter score to award</gray>"
                TeamPickerIntent.MANAGE -> "<yellow>Left</yellow> <gray>Manage</gray> <dark_gray>|</dark_gray> <aqua>Right</aqua> <gray>TP</gray> <dark_gray>|</dark_gray> <light_purple>Shift</light_purple> <gray>EChest</gray>"
            }
        }

        PlaceholderRegistry.register("admin_team_count") { player, _ ->
            val query = teamSearchQueries[player.uniqueId]
            val teams = Team.getTeamManager().loadedTeamListClone.values
            if (!query.isNullOrBlank()) {
                teams.count {
                    it.name.contains(query, ignoreCase = true) ||
                    (it.tag != null && it.tag.contains(query, ignoreCase = true))
                }.toString()
            } else {
                teams.size.toString()
            }
        }

        PlaceholderRegistry.register("admin_team_search") { player, _ ->
            teamSearchQueries[player.uniqueId] ?: "None"
        }

        PlaceholderRegistry.register("admin_member_count") { player, _ ->
            val query = memberSearchQueries[player.uniqueId]
            var count = 0
            for (team in Team.getTeamManager().loadedTeamListClone.values) {
                val members = team.members.getRank(PlayerRank.OWNER) +
                              team.members.getRank(PlayerRank.ADMIN) +
                              team.members.getRank(PlayerRank.DEFAULT)
                if (!query.isNullOrBlank()) {
                    count += members.count {
                        (it.player.name != null && it.player.name!!.contains(query, ignoreCase = true)) ||
                        team.name.contains(query, ignoreCase = true)
                    }
                } else {
                    count += members.size
                }
            }
            count.toString()
        }

        PlaceholderRegistry.register("admin_member_search") { player, _ ->
            memberSearchQueries[player.uniqueId] ?: "None"
        }

        // Selected Team Placeholders
        PlaceholderRegistry.register("admin_selected_team") { player, _ ->
            selectedTeam[player.uniqueId]?.name ?: "None"
        }

        PlaceholderRegistry.register("admin_selected_team_owner") { player, _ ->
            selectedTeam[player.uniqueId]?.members?.getRank(PlayerRank.OWNER)?.firstOrNull()?.player?.name ?: "Unknown"
        }

        PlaceholderRegistry.register("admin_selected_team_members") { player, _ ->
            selectedTeam[player.uniqueId]?.members?.size()?.toString() ?: "0"
        }

        PlaceholderRegistry.register("admin_selected_team_money") { player, _ ->
            selectedTeam[player.uniqueId]?.balance ?: "0"
        }

        PlaceholderRegistry.register("admin_selected_team_score") { player, _ ->
            selectedTeam[player.uniqueId]?.score?.toString() ?: "0"
        }

        PlaceholderRegistry.register("admin_selected_team_level") { player, _ ->
            selectedTeam[player.uniqueId]?.level?.toString() ?: "0"
        }

        // Selected Member Placeholders
        PlaceholderRegistry.register("admin_selected_member") { player, _ ->
            selectedMember[player.uniqueId]?.player?.name ?: "None"
        }

        PlaceholderRegistry.register("admin_selected_member_team") { player, _ ->
            val tp = selectedMember[player.uniqueId]
            (tp?.let { Team.getTeam(it.player)?.name }) ?: "None"
        }

        PlaceholderRegistry.register("admin_selected_member_rank") { player, _ ->
            selectedMember[player.uniqueId]?.rank?.name ?: "None"
        }

        PlaceholderRegistry.register("admin_selected_member_status") { player, _ ->
            val isOnline = selectedMember[player.uniqueId]?.player?.isOnline == true
            if (isOnline) "<green>Online</green>" else "<gray>Offline</gray>"
        }
    }
}
