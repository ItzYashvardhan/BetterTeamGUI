package me.justlime.betterTeamGUI.commands

import me.justlime.betterTeamGUI.BetterTeamGUI
import me.justlime.betterTeamGUI.utilities.ConsoleMessage
import me.justlime.betterTeamGUI.utilities.TeamService
import me.justlime.betterTeamGUI.utilities.runOnEntity
import net.justlime.limeframegui.enums.AnsiColor
import net.justlime.limeframegui.manager.GuiManager
import net.justlime.limeframegui.registry.component.SoundRegistry
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandMap
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import java.lang.reflect.Field

//Note: Generated from Gemini Model 3.0
/**
 * Acts as a middle-man between Bukkit and the original BetterTeams command.
 * It intercepts the main command to open the GUI, but passes everything else through.
 */
class TeamaCommandProxy(name: String, private val originalCommand: Command) :
    Command(name, originalCommand.description, originalCommand.usage, originalCommand.aliases) {

    override fun execute(sender: CommandSender, label: String, args: Array<out String>): Boolean {
        // If it's a player running "/teama" or "/teamadmin" with no arguments
        if (args.isEmpty() && sender is Player) {
            sender.runOnEntity {
                GuiManager.open(sender, "admin/teamadmin_view")
            }
            return true
        }

        return originalCommand.execute(sender, label, args)
    }

    override fun tabComplete(sender: CommandSender, alias: String, args: Array<out String>): MutableList<String> {
        return originalCommand.tabComplete(sender, alias, args)
    }

    companion object {
        fun inject() {
            try {
                val server = Bukkit.getServer()
                val commandMapField: Field = server.javaClass.getDeclaredField("commandMap")
                commandMapField.isAccessible = true
                val commandMap = commandMapField.get(server) as CommandMap

                val commandsToHook = listOf("teama", "teamadmin")
                for (cmdName in commandsToHook) {
                    val prefixed = "betterteams:$cmdName"
                    val originalCommand = commandMap.getCommand(prefixed) ?: commandMap.getCommand(cmdName)

                    if (originalCommand != null) {
                        if (unregisterCommand(commandMap, originalCommand)) {
                            val proxy = TeamaCommandProxy(cmdName, originalCommand)
                            commandMap.register(cmdName, proxy)
                            ConsoleMessage.printStep(
                                "Successfully hooked into \"/$cmdName\" via CommandMap injection!",
                                AnsiColor.GREEN
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                ConsoleMessage.printStep("Failed to inject TeamaCommandProxy!", AnsiColor.RED)
            }
        }

        /**
         * Safely unregisters a command from the CommandMap by reflecting on the map itself.
         * This targets the 'knownCommands' map using the standardized Bukkit class structure.
         */
        private fun unregisterCommand(commandMap: CommandMap, command: Command): Boolean {
            try {
                // 1. Find the 'knownCommands' field by walking up the class hierarchy
                // This is required because getDeclaredField doesn't check superclasses (SimpleCommandMap)
                var knownCommandsField: Field? = null
                var clazz: Class<*>? = commandMap.javaClass

                while (clazz != null && clazz != Object::class.java) {
                    try {
                        knownCommandsField = clazz.getDeclaredField("knownCommands")
                        break // Found it!
                    } catch (_: NoSuchFieldException) {
                        clazz = clazz.superclass // Try parent class
                    }
                }

                if (knownCommandsField == null) {
                    BetterTeamGUI.INSTANCE.logger.warning("Could not find 'knownCommands' field in CommandMap hierarchy.")
                    return false
                }

                knownCommandsField.isAccessible = true
                @Suppress("UNCHECKED_CAST") val knownCommands =
                    knownCommandsField.get(commandMap) as MutableMap<String, Command>

                // 2. Collect all keys associated with this command instance to avoid concurrent modification
                // This covers name, aliases, and fallback prefixes (e.g. "betterteams:team")
                val keysToRemove = mutableListOf<String>()

                for ((key, value) in knownCommands) {
                    if (value === command) {
                        keysToRemove.add(key)
                    }
                }

                // 3. Remove all identified keys
                for (key in keysToRemove) {
                    knownCommands.remove(key)
                }

                // 4. Try public unregister method as a final cleanup step
                command.unregister(commandMap)

                return true

            } catch (e: Exception) {
                BetterTeamGUI.INSTANCE.logger.severe("Error during command unregistration fallback.")
                e.printStackTrace()
                return false
            }
        }
    }
}
