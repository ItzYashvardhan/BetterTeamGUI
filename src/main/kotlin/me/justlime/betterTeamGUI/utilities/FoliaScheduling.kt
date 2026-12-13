package me.justlime.betterTeamGUI.utilities

import me.justlime.betterTeamGUI.foliaLib
import org.bukkit.Location
import org.bukkit.entity.Player

/**
 * Folia-safe scheduling helpers.
 *
 * On Folia every entity is owned by exactly one region thread, and only that thread may
 * touch the entity, its open inventory, its teleports or its command dispatch. The
 * methods of `foliaLib.scheduler` that do **not** mention an entity (`run`, `runLater`,
 * `runNextTick`, `runTimer`) are executed by the *global* region thread, which does not
 * own any player. Calling `player.performCommand(...)` (or opening/closing an inventory)
 * from there fails Folia's TickThread check:
 *
 * ```
 * Thread failed main thread check: Dispatching command async,
 * context=[thread=Folia Region Scheduler Thread #6, ..., region={null}]
 * ```
 *
 * So all player-bound work has to go through the entity scheduler below, which runs the
 * task on the thread ticking the player's region. On Paper/Spigot this simply maps back
 * to the main thread, so the same code path stays valid there.
 */

/**
 * Runs [block] on the thread ticking [this] player's region, on the player's next tick.
 *
 * Use it instead of `foliaLib.scheduler.runNextTick { ... }` whenever the task touches
 * the player.
 */
fun Player.runOnEntity(block: () -> Unit) {
    foliaLib.scheduler.runAtEntity(this) { block() }
}

/**
 * Runs [block] on the thread ticking [this] player's region, after [delayTicks] ticks.
 *
 * Use it instead of `foliaLib.scheduler.runLater(Runnable { ... }, delayTicks)` whenever
 * the task opens/closes an inventory, dispatches a command, teleports or otherwise
 * modifies the player.
 */
fun Player.runOnEntityLater(delayTicks: Long, block: () -> Unit) {
    foliaLib.scheduler.runAtEntityLater(this, Runnable { block() }, delayTicks)
}

/**
 * Folia-safe teleport. Cross-region moves have to be handed to the scheduler so the
 * destination chunk is loaded and ticked by its own region; a plain `Entity#teleport`
 * from a foreign thread fails Folia's TickThread check.
 */
fun Player.teleportFoliaSafe(location: Location) {
    foliaLib.scheduler.teleportAsync(this, location)
}
