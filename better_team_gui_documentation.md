# BetterTeamGUI: Comprehensive Developer Documentation

Welcome to the BetterTeamGUI documentation! This guide covers every subsystem of the framework, from basic page layouts through to conditional logic, sound sequencing, font rendering, and the placeholder pipeline.

BetterTeamGUI uses a **data-driven, component-oriented** architecture. Presentation (what the player sees) is strictly separated from structure (where items go) and logic (what happens on click).

---

## 1. Core Directory Structure

All GUI files live under the `gui/` resource root. The six top-level directories are:

| Directory | Purpose |
|---|---|
| `pages/` | Visual layouts of chest GUIs — the 9×N grids |
| `component/` | Shared, reusable assets: actions, textures, sounds, fonts, placeholders, global items |
| `lang/` | All player-facing text — names, lore, titles, messages |
| `inputs/` | Anvil GUI configurations for text-input prompts |
| `data/` | Runtime data storage (empty by default) |
| `test/` | Test fixtures (empty by default) |

### Full File Map

```
gui/
├── component/
│   ├── actions.yml        # All click-action definitions
│   ├── font.yml           # Custom unicode font mappings per MC version
│   ├── item.yml           # Global reusable item definitions (Back, Home)
│   ├── placeholders.yml   # Placeholder-to-PAPI mappings + command prefixes
│   ├── sound.yml          # Named sound definitions with pitch/volume/delay
│   ├── texture.yml        # Base64 player-head textures, organized by namespace
│   └── variables.yml      # Custom variables (currently empty)
│
├── pages/
│   ├── admin/             # Server-admin GUIs
│   ├── dialog/            # Confirmation dialogs (leave, kick, disband, etc.)
│   ├── inbox/             # Ally requests & team invites inboxes
│   ├── pager/             # Paginated lists (teams, members, warps, levels, etc.)
│   ├── template/          # Reusable templates (background, border, nav, text_style)
│   ├── view/              # Read-only views (team info, members, allies)
│   ├── dashboard_view.yml
│   ├── setting_view.yml
│   ├── color_picker.yml
│   ├── members_management_view.yml
│   └── invited_players_view.yml
│
├── inputs/
│   ├── money/             # deposit.yml, withdraw.yml
│   ├── setting/           # description.yml, rename.yml, tag.yml, title.yml
│   ├── team/              # create.yml, search.yml
│   ├── template/          # text_style.yml (input-specific text styling)
│   └── warp/              # claim.yml, passward.yml
│
├── lang/
│   └── en_us.yml          # English language file (~875 lines)
│
├── data/                  # (empty — runtime data)
└── test/                  # (empty — test fixtures)
```

---

## 2. Beginner Concepts: Building a Basic Page

### The Layout Grid

Every page defines a grid `pattern` inside its `main` block. Think of this as drawing the GUI with single characters, separated by spaces.

```yaml
main:
  title: "lang.dashboard_title"
  rows: 4
  pattern:
    - ". . . . . . . . ."
    - ". I . H A M C . ."
    - ". D . W E T S . ."
    - ". . . . . . . . ."
```

- **`.`** — empty slot (filled by background template or left blank).
- **Letters** (e.g. `I`, `H`, `A`) — map to item definitions below the `main` block.
- Each row must have exactly **9 characters** (one per inventory column), separated by spaces.

### Defining an Item

Once a character is placed in the grid, you define the item beneath the `main` block at the top level of the same file:

```yaml
dashboard_leave:
  char: "L"                    # Maps to 'L' in the pattern
  material: PLAYER_HEAD        # The Minecraft item type
  texture: "dashboard.leave"   # Dot-path into component/texture.yml
  action: "dashboard.leave"    # Dot-path into component/actions.yml
```

#### Key Item Properties

| Property | Description |
|---|---|
| `char` | The single character this item maps to in the pattern |
| `material` | Minecraft material name (e.g. `PLAYER_HEAD`, `IRON_SWORD`, `ANVIL`) |
| `texture` | Dot-path reference to a Base64 skin in `component/texture.yml` |
| `action` | Dot-path reference to an action chain in `component/actions.yml` |
| `name` | Explicit `lang.*` reference for the display name |
| `lore` | Explicit `lang.*` reference(s) for lore lines |
| `display` | Alternative to `name`+`lore` — a single `lang.*` key containing both |
| `flags` | Item flags list, e.g. `[HIDE_ATTRIBUTES, HIDE_ADDITIONAL_TOOLTIP]` |
| `glow` | `true` / `false` — adds enchantment glow |
| `priority` | Integer for conditional item stacking (higher wins). See §6. |
| `view-requirement` | Conditions that must pass for this item to display. See §6. |
| `click-sound` | Shorthand — plays a sound on any click. Dot-path into `component/sound.yml` |
| `click` | Inline action list — executed on click (alternative to `action`). See §5. |
| `slot` | Absolute slot number override (0-53), bypasses the pattern grid |

### `display` vs `name` + `lore`

There are **two ways** to assign text to an item:

1. **`display: "lang.key"`** — a single lang key whose first line becomes the name and remaining lines become the lore.
2. **`name:` and `lore:`** — explicitly set them separately, allowing you to compose lore from multiple lang keys:

```yaml
dashboard_info_with_desc:
  name: "lang.team_name"
  char: "I"
  lore:
    - "lang.team_desc"
    - " "
    - "lang.team_common"
    - " "
    - "lang.team_self"
```

If **neither** `display`, `name`, nor `lore` is set, the framework performs **automatic key matching**: it looks for a key in `lang/en_us.yml` that matches the item's YAML key name (e.g. `dashboard_leave`).

---

## 3. The Language System (`lang/`)

All player-facing text lives in `lang/en_us.yml`. This enables full i18n without touching page layouts.

### Automatic Key Matching

```yaml
# In the page file — no name/lore defined:
dashboard_leave:
  char: "L"
  material: PLAYER_HEAD

# In lang/en_us.yml:
dashboard_leave:
  - "<b><gradient:#FF0000:#FF7878>Leave Team</gradient></b>"  # Line 1 = Name
  - "<gray>Leave your current team.</gray>"                    # Line 2+ = Lore
  - ""
  - "<red>Left-Click</red> <gray>to leave</gray>"
```

### Explicit References with `lang.`

Reference any lang key explicitly via the `lang.` prefix:

```yaml
name: "lang.team_name"       # Looks up 'team_name' in en_us.yml
lore:
  - "lang.team_desc"         # Looks up 'team_desc' in en_us.yml
```

### Lang-to-Lang References

Lang entries can reference other lang entries:

```yaml
# In en_us.yml
dashboard_chat_global:
  - "<b><gradient:#E0E300:#D5D676>Global Chat</gradient></b>"
  - "lang.dashboard_chat"    # Embeds the 'dashboard_chat' entry inline
```

### Parameterized Language Templates

Lang keys support **parameter injection** via `{lang:key|param=value}` syntax:

```yaml
# Template in en_us.yml
color_picker_name_template: "<{color}>{color}</{color}>"

# Usage in page file
name: "{lang:color_picker_name_template|color=aqua}"
# → Resolves to: "<aqua>aqua</aqua>"
```

### Messages Section

The lang file also defines chat messages used by the `[message]` action tag:

```yaml
messages:
  player-only: "{lang:prefix}<gradient:#f36262:#ff9494>Only players can execute this command.</gradient>"
  no-permission: "{lang:prefix}<gradient:#f36262:#ff9494>You don't have permission to do that.</gradient>"
```

These can self-reference the `prefix` key for consistent branding.

---

## 4. The Component System (`component/`)

Components are shared, centralized assets that prevent duplication across pages.

### 4.1 Actions (`component/actions.yml`)

All click behavior is defined here using dot-path namespacing. Actions are lists of **action tags** — special `[tag]` commands:

```yaml
# Simple action chain
home:
  - "[sound] click"
  - "[open] dashboard_view"

back:
  - "[sound] click"
  - "[back]"
```

#### Action Tags Reference

| Tag | Description | Example |
|---|---|---|
| `[open]` | Open a page file (relative to `pages/`) | `[open] pager/team_list` |
| `[back]` | Return to the previous page in the navigation stack | `[back]` |
| `[close]` | Close the GUI entirely | `[close]` |
| `[sound]` | Play a named sound from `component/sound.yml` | `[sound] click` |
| `[player]` | Execute a command as the player | `[player] team leave` |
| `[console]` | Execute a command from the server console | `[console] eco give %player_name% 500` |
| `[message]` | Send a chat message to the player | `[message] <green>Success!` |
| `[delay]` | Wait N ticks before the next action (20 ticks = 1 second) | `[delay] 10` |
| `[input]` | Open an anvil input GUI (relative to `inputs/`) | `[input] money/deposit` |
| `[action]` | Invoke another action by its dot-path | `[action] dialog.delay_back` |
| `[run]` | Execute a registered internal command | `[run] list_action_clear_search` |
| `[refresh]` | Refresh the current GUI page | `[refresh]` |
| `[condition]` | Evaluate a condition (in requirements context) | `[condition] '{team}' != ''` |
| `[permission]` | Check a permission node (in requirements context) | `[permission] team.use` |
| `[group]` | Check a permission group (in requirements context) | `[group] default` |

#### Click-Type Branching

Actions can branch by how the player clicks:

```yaml
dashboard.money:
  left-click:
    - "[sound] balance"
    - "[input] money/deposit"
  right-click:
    - "[sound] balance"
    - "[input] money/withdraw"
```

Supported click types: `click` (any), `left-click`, `right-click`, `shift-click`.

#### Conditional Sequences (`sequence`)

The `sequence` block implements **if / else-if / else** chains. Numbered nodes are evaluated top-down; the first whose `requirements` all pass fires:

```yaml
examples.claim_daily_reward:
  sequence:
    # Node 1: Checked first (Highest Priority)
    1:
      requirements:
        - "[permission] server.rank.vip"
        - "[condition] {vault_eco_balance} >= 1000"
      click:
        - "[message] <green>You claimed the VIP reward!"
        - "[console] eco give %player_name% 5000"
        - "[sound] entity_player_levelup"
        - "[close]"

    # Node 2: Checked only if Node 1 fails
    2:
      requirements:
        - "[group] default"
      left-click:
        - "[message] <yellow>Standard daily reward claimed!"
        - "[console] eco give %player_name% 500"

    # Fallback: Runs only if ALL numbered nodes fail
    else:
      click:
        - "[message] <red>You do not meet the requirements!"
        - "[sound] entity_villager_no"
```

> Numbered nodes can themselves branch by click type (`left-click`, `right-click`, etc.).

#### Value Switching (`when`)

The `when` block implements **switch/case** logic on a placeholder value:

```yaml
dashboard.home:
  right-click:
    when:
      value: "{team_has_home}"
      result:
        "true":
          - "[sound] light_click"
          - "[open] dialog/update_home"
        "false":
          - "[sound] teleport"
          - "[player] {cmd.team} sethome"
          - "[back]"
```

Use `"default"` (or `else`) as the catch-all case:

```yaml
examples.teleport_to_spawn:
  click:
    when:
      value: "{player_world}"
      result:
        "world_nether":
          - "[message] <red>Magic doesn't work in the Nether!"
        "world_the_end":
          - "[message] <red>You are trapped in the End."
        "default":
          - "[message] <green>Teleporting you to spawn!"
          - "[player] spawn"
          - "[close]"
```

#### Requirements + On-Deny (Page-Level)

Pages themselves can enforce requirements in the `main` block. On failure, `on-deny` actions run:

```yaml
main:
  requirement:
    condition:
      - "[condition] '{team}' != ''"
    on-deny:
      - "[open] pager/team_list"
```

### 4.2 Sounds (`component/sound.yml`)

Defines named sound aliases with optional pitch, volume, and delay modifiers.

**Syntax:** `<SOUND_NAME>, [pitch], [volume], [delay]`

Modifiers can use suffixes (`p` = pitch, `v` = volume, `d` = delay in ticks) or positional order:

```yaml
# Simple alias
click: UI.BUTTON.CLICK
light_click: click, 2.0              # References another sound, pitch override
teleport: ENTITY.ENDERMAN.TELEPORT

# Nested namespacing
chat:
  global: BLOCK.STONE_BUTTON.CLICK_OFF, 2.0
  team: BLOCK.STONE_BUTTON.CLICK_ON, 2.0

# Detailed GUI-specific sounds
gui:
  members-management:
    promote: yes-sound                # Cross-references another alias
    kick: ENTITY.VILLAGER.HURT, 2.0

# Anvil UI sounds
anvil-ui:
  cancel-sound: click, 2.0
  invalid-sound: BLOCK.BELL.USE, 0.1
  submit-sound: BLOCK.ANVIL.PLACE, 1.4
```

#### Sound Sequences

Define multi-step sound effects by listing multiple entries with delay offsets:

```yaml
my-sound:
  - click
  - click, 4d                 # Plays after 4 ticks
  - click, 10d                # Plays after 10 ticks

# Sequences can reference other sequences
my-sound3:
  - my-sound
  - my-sound2
  - my-sound, 12d             # Play entire pack after 12 ticks
  - my-sound2                 # Plays simultaneously with above
```

#### Using Sounds

- In actions: `[sound] click` or `[sound] gui.members-management.kick`
- As item shorthand: `click-sound: "gui.color-picker.select"`

### 4.3 Textures (`component/texture.yml`)

Centralizes all Base64 player-head skin textures with dot-path namespacing:

```yaml
core:
  home: "eyJ0ZXh0dXJlcyI..."
  back: "eyJ0ZXh0dXJlcyI..."
  prev: "eyJ0ZXh0dXJlcyI..."
  next: "eyJ0ZXh0dXJlcyI..."

dashboard:
  info: "eyJ0ZXh0dXJlcyI..."
  home: "eyJ0ZXh0dXJlcyI..."
  settings: "eyJ0ZXh0dXJlcyI..."

color:
  aqua: "eyJ0ZXh0dXJlcyI..."
  # ...16 colors defined
```

Referenced in items via `texture: "core.home"`. Some items use the `texture:` prefix syntax: `texture: "texture:core.home"` (both forms are valid).

Special: The `{player_uuid}` placeholder can be used as a texture value to dynamically render a player's head.

### 4.4 Placeholders (`component/placeholders.yml`)

Defines placeholders that are **automatically injected** into actions, lang, and conditions. Placeholders are resolved at runtime via PlaceholderAPI (PAPI).

```yaml
# Command prefix aliases
cmd:
  team: team
  admin: teamadmin

# PAPI placeholder mappings
rank: "%betterteams_rank%"
team: "%betterteams_name%"
team_size: "%betterteams_members%"
team_limit: "%betterteams_maxmembers%"
team_tag: "%betterteams_tag%"
team_level: "%betterteams_level%"
team_score: "%betterteams_score%"
team_online: "%betterteams_online%"
team_description: "%betterteams_description%"
team_money: "%betterteams_money%"
team_color: "%betterteams_colorname%"
team_pvp: "%betterteams_pvp%"
team_title: "%betterteams_title%"
team_has_home: "%betterteams_hasHome%"
team_open: "%betterteams_open%"
team_chat: "%betterteams_teamChat%"

# Custom values
color_delay: 2
```

Usage: reference via `{placeholder_name}` — e.g. `{cmd.team}` resolves to `team`, so `[player] {cmd.team} leave` becomes `[player] team leave`.

#### Internal Placeholders

Some placeholders are injected by the engine itself and are **not defined** in this file:

| Placeholder | Description |
|---|---|
| `{viewer}` | The name of the player viewing the GUI |
| `{viewer_rank}` | The rank of the viewer in their team |
| `{team_anchor}` | Whether the team has an anchor set |
| `{team_invites}` | Number of pending team invites |
| `{allies_request}` | Number of pending ally requests |
| `{input}` | The text entered in an anvil input GUI |
| `{player}` | Context-dependent — target player name |
| `{rank}` | Context-dependent — target player's rank |
| `{page}` | Current page number in paginated views |
| `{warp_name}` | Name of the warp in warp context |
| `{warp_locked}` | Whether the warp is password-locked |
| `{list_search}` | Current search query in team list |
| `{list_filter}` | Current filter mode in team list |
| `{list_sort_type}` | Current sort type in team list |
| `{list_sort_order}` | Current sort order in team list |
| `{list_dynamic_title}` | Dynamic title for the team list (with search/page info) |
| `{level}` | Level number in level-related contexts |

### 4.5 Fonts (`component/font.yml`)

Maps standard characters to custom Unicode glyphs, organized by Minecraft client version:

```yaml
'1_19':         # For MC 1.19+
  a: "ᴀ"
  b: "ʙ"
  # ...full alphabet plus numbers 0-9
  "0": "𝟬"
  "1": "𝟭"
  "@": "＠"

'1_16':         # For MC 1.16+
  a: "ᴀ"
  # ...
```

> Font mapping is currently **case-insensitive** — `'A'` and `'a'` map to the same glyph. If no version-specific mapping exists for the client, the default font is used.

Font rendering is controlled per-page or per-template via `font-title`, `font-name`, `font-lore` flags (see §5.2).

### 4.6 Global Items (`component/item.yml`)

Items used across many pages (like navigation buttons) are defined once here:

```yaml
buttons_back:
  char: "R"
  item: PLAYER_HEAD
  texture: "core.back"
  action: "actions.back"

buttons_home:
  char: "H"
  item: PLAYER_HEAD
  texture: "core.home"
  action: "actions.home"
```

These are inherited via templates (see §5.1) rather than being redefined on every page.

---

## 5. Templates & Inheritance (`pages/template/`)

Templates eliminate repetition. They provide reusable patterns, items, and text styling that pages can inherit.

### 5.1 Template Inheritance

A template is declared with `type: template` in its `main` block. Pages inherit templates via the `inherit` list:

```yaml
main:
  title: "lang.dashboard_title"
  rows: 4
  inherit:
    - template/background
    - template/nav
```

#### Inheritance with Arguments

Templates can accept arguments using `--` syntax to **exclude** specific characters from being inherited:

```yaml
inherit:
  - "template/nav --R"          # Inherit nav but exclude the 'R' (Back) button
  - "template/border --B --P --W"  # Exclude B, P, W chars from the border
```

This lets a page override specific slots while keeping the rest of the template.

#### Template Chaining

Templates can inherit other templates, forming a chain:

```
page → template/background → template/border → template/text_style
```

For example, `background.yml` inherits `border.yml`, which inherits `text_style.yml`.

### 5.2 Dynamic Pattern Templates

Templates can define **size-adaptive patterns** keyed by row count. The engine automatically selects the pattern matching the page's `rows` value:

```yaml
# template/nav.yml
main:
  type: template
  pattern:
    1:
      - ". . . . . . . R H"
    2:
      - ". . . . . . . . ."
      - ". . . . . . . R H"
    3:
      - ". . . . . . . . ."
      - ". . . . . . . . ."
      - ". . . . . . . R H"
    # ...up to 6
```

The `default` key can also be used for row-adaptive patterns:

```yaml
# template/background.yml
pattern:
  default:
    3:
      - ". . . . . . . . ."
      - ". B P B P B P B ."
      - ". . . . . . . . ."
    4:
      - ". . . . . . . . ."
      - ". B P B P B P B ."
      - ". P B P B P B P ."
      - ". . . . . . . . ."
    # ...up to 6
```

### 5.3 Available Templates

| Template | Purpose |
|---|---|
| `template/text_style` | Applies font rendering, bold names, gray lore prefix, auto-wrapping at 36 chars |
| `template/border` | Decorative border using colored glass panes (B=blue, P=purple, W=white). Inherits `text_style`. |
| `template/background` | Checkered inner background using glass panes. Inherits `border`. |
| `template/nav` | Adds Back (`R`) and Home (`H`) buttons in the bottom-right corner. Size-adaptive. |
| `template/dialog_background` | 3-row layout with Yes (`Y`) and No (`N`) slots. Inherits `background`. |

### 5.4 Text Style Template

The `text_style` template globally intercepts text rendering:

```yaml
main:
  type: template
  text:
    title:
      font: true           # Apply custom font to GUI title
      weight: [BOLD]
      prefix: "["
      suffix: "<reset>]"
    name:
      weight: [BOLD]
      case: UPPERCASE       # Force all item names to uppercase
    lore:
      font: true            # Apply custom font to lore
      prefix: "<gray>"      # Prefix all lore lines with gray
      wrap-length: 36       # Auto-wrap at 36 characters
```

Pages can override font behavior locally:

```yaml
main:
  font-title: false     # Disable font on title
  font-name: true       # Enable font on item names
  font-lore: true       # Enable font on lore
```

---

## 6. View Requirements & Priority System

When multiple items share the **same `char`**, the framework uses **view-requirements** and **priority** to determine which one to display.

### How It Works

1. All items sharing a `char` are collected.
2. They are sorted by `priority` (highest first).
3. The first item whose `view-requirement` conditions all pass is displayed.
4. If no item passes, a fallback (lowest priority, no requirements) is shown.

### Example: Conditional Chat Button

```yaml
# Shows "Global Chat" icon when chat mode is global
dashboard_chat_global:
  char: "T"
  texture: "dashboard.chat.global"
  action: "dashboard.chat.global"
  view-requirement:
    - "[condition] equals '{team_chat}' 'Global Chat'"

# Shows "Team Chat" icon when chat mode is team
dashboard_chat_team:
  char: "T"
  texture: "dashboard.chat.team"
  action: "dashboard.chat.team"
  view-requirement:
    - "[condition] equals '{team_chat}' 'Team Chat'"

# Shows "Ally Chat" icon when chat mode is ally
dashboard_chat_ally:
  char: "T"
  texture: "dashboard.chat.ally"
  action: "dashboard.chat.ally"
  view-requirement:
    - "[condition] equals '{team_chat}' 'Ally Chat'"
```

### Example: Permission-Based Fallbacks

From `members_management_view.yml` — buttons degrade to red glass when the viewer lacks permission:

```yaml
# Promote button (priority 10) — only visible to Owners
members_management_view_promote_owner:
  char: "E"
  priority: 10
  view-requirement:
    - "[condition] '{rank}' == 'Admin'"
    - "[condition] '{viewer_rank}' == 'Owner'"
  material: PLAYER_HEAD
  texture: "members.promote"
  action: "members.promote_owner"

# Fallback (priority 1) — no requirements, shown when all higher-priority items fail
no-permission-e:
  char: "E"
  priority: 1
  material: RED_STAINED_GLASS_PANE
  name: " "
```

---

## 7. Inline Click Handlers

Items can define actions **inline** without going through `component/actions.yml`. This is useful for page-specific behavior:

```yaml
# Inline click list
list_view_search:
  char: "S"
  material: OAK_SIGN
  click:
    - "[sound] light_click"
    - "[input] team/search"

# Inline with click-type branching (in dynamic_list templates)
allies-item:
  left-click:
    - "[sound] click"
    - "[player] {cmd.team} ally {team}"
    - "[delay] 4"
    - "[refresh]"
  right-click:
    - "[sound] click"
    - "[open] view/team"
  shift-click:
    - "[sound] click"
    - "[player] {cmd.team} neutral {team}"
    - "[delay] 4"
    - "[refresh]"
```

The `click` property and `action` property can coexist — `click` runs first, then `action`.

---

## 8. Dynamic Lists & Pagination (`dynamic_list`)

Pages in `pages/pager/` handle variable-length data sets (teams, members, warps, levels).

### Structure

```yaml
main:
  rows: 6
  pattern:
    - ". . . . . . . . ."
    - ". L L L L L L L ."     # 'L' slots for list items
    - ". L L L L L L L ."
    - ". L L L L L L L ."
    - ". L L L L L L L ."
    - ". . < . . . > . ."     # '<' and '>' for pagination

dynamic_list:
  char: "L"
  populator_id: "teams_list"       # Backend data provider ID
  buffer:
    render-limit: 28               # Max items to render at once
    margin: 5                      # Pre-load margin
    cleanup-margin: 40             # Off-screen cleanup threshold
  templates:
    team-item-with-description-in-team:
      name: "lang.team_name"
      lore:
        - "lang.team_desc"
        - " "
        - "lang.team_common"
        - ""
        - "lang.team_click"
      material: PLAYER_HEAD
      action: "view.team"
```

### Multiple Templates

The `templates` map allows **multiple visual variants** for list items. The backend (`populator_id`) decides which template to use for each data item:

```yaml
templates:
  # Teams with descriptions
  team-item-with-description-in-team:
    name: "lang.team_name"
    lore: [ "lang.team_desc", " ", "lang.team_common", "", "lang.team_click" ]

  # Teams without descriptions
  team-item-without-description-in-team:
    name: "lang.team_name"
    lore: [ "lang.team_common", "", "lang.team_click" ]

  # Teams the viewer can join
  team-item-with-description-no-team:
    name: "lang.team_name"
    lore: [ "lang.team_desc", " ", "lang.team_common", "", "lang.team_click", "lang.team_join" ]
```

### Buffer Configuration

| Property | Description |
|---|---|
| `render-limit` | Maximum items rendered per page |
| `margin` | Number of items to pre-load beyond the visible area |
| `cleanup-margin` | Distance from viewport before off-screen items are cleaned up |

### Pagination Buttons

Prev/Next buttons are defined as regular items using `<` and `>` characters:

```yaml
prev_page:
  display: "lang.buttons_prev"
  char: "<"
  priority: 10
  material: PLAYER_HEAD
  texture: "core.prev"
  click:
    - "[sound] prev"
  action: "_prev_page"       # Built-in action for page navigation
```

### List-Level Controls

The team list demonstrates advanced list controls — **search**, **filter**, and **sort** — using `[run]` actions tied to internal commands and conditional item stacking:

```yaml
# Filter buttons (same char 'F', different view-requirements)
list_view_filter_default:
  char: "F"
  material: HOPPER

list_view_filter_open:
  char: "F"
  priority: 10
  material: OAK_DOOR
  view-requirement:
    - "[condition] '{list_filter}' == 'OPEN_ONLY'"
```

---

## 9. Dialog Pages (`pages/dialog/`)

Confirmation dialogs follow a standardized pattern using `template/dialog_background`:

```yaml
# pages/dialog/leave.yml
main:
  title: "lang.dialog_leave_title"
  type: page
  inherit:
    - "template/dialog_background"
    - "template/nav"

confirm:
  char: "Y"
  name: "lang.dialog_confirm"
  lore: "lang.dialog_leave_confirm"
  material: LIME_WOOL
  action: "dialog.confirm_leave"

cancel:
  char: "N"
  name: "lang.dialog_cancel"
  lore: "lang.dialog_leave_cancel"
  material: RED_WOOL
  action: "dialog.cancel"
```

The `dialog_background` template provides the 3-row layout with `Y` and `N` slots pre-positioned. All dialog pages only need to define the confirm/cancel items and their actions.

**12 dialog pages** are provided: `leave`, `disband`, `kick`, `ban`, `delete_home`, `update_home`, `delete_warp`, `neutral`, `promote_admin`, `promote_owner`, `demote_admin`, `demote_default`.

---

## 10. Text Inputs — Anvil GUIs (`inputs/`)

When a player needs to type text (team name, search query, deposit amount), an anvil GUI is opened.

### Input File Structure

```yaml
# inputs/team/create.yml
main:
  title: "lang.list_view_create_title"
  label: "lang.label"                 # Pre-filled text in the anvil
  inherit:
    - "template/text_style"           # Input templates have their own text_style

list_view_create_input:
  type: LEFT                          # The left item in the anvil
  material: PLAYER_HEAD
  texture: list.create
  click:
    - "[action] back"                 # Clicking the input item goes back

list_view_create_output:
  type: OUTPUT                        # The output/result item
  material: PLAYER_HEAD
  texture: list.create
  click:
    - "[player] team create {input}"  # {input} = what the player typed
    - "[delay] 10"
    - "[action] input.verify_team_creation"  # Post-validation action
```

### Item Types

| Type | Slot | Description |
|---|---|---|
| `LEFT` | Left input slot | The initial item; clicking it typically goes back |
| `OUTPUT` | Result slot | The confirmation item; clicking it processes `{input}` |

### Input Actions in `actions.yml`

Post-input validation lives in the `input:` namespace of actions:

```yaml
input:
  verify_team_creation:
    sequence:
      1:
        requirements:
          - "[condition] '{team}' == ''"
        click:
          - "[message] <red>That team name is invalid or already taken!"
          - "[sound] block.anvil.place"
          - "[input] team/create"     # Re-opens the input on failure
      else:
        click:
          - "[message] <green>Team created successfully!"
          - "[sound] entity.player.levelup"
          - "[open] dashboard_view"
```

### Anvil-UI Co-Location

The `setting_view.yml` page uniquely co-locates its anvil UI definitions alongside the page layout:

```yaml
# In setting_view.yml (at the bottom)
anvil-ui:
  description:
    title: "lang.setting_view_anvil_desc_title"
    label: "lang.setting_view_anvil_label"
    input-item:
      name: "lang.setting_view_anvil_desc_input_name"
      material: PAPER
    output-item:
      name: "lang.setting_view_anvil_desc_output_name"
      material: PAPER
```

---

## 11. View Pages (`pages/view/`)

Read-only detail views for inspecting teams, their members, and allies. These pages use `view-requirement` and `priority` for conditional rendering (e.g. showing/hiding description):

```yaml
# pages/view/team.yml
team_viewer_info_with_description:
  char: "I"
  priority: 10
  view-requirement:
    - "[condition] '{team_description}' != ''"
  lore:
    - "lang.team_viewer_info_desc"
    - " "
    - "lang.team_viewer_info_lore_common"

team_viewer_info_without_description:
  char: "I"
  priority: 0
  lore:
    - "lang.team_viewer_info_lore_common"
```

---

## 12. Inbox Pages (`pages/inbox/`)

Ally request and team invite inboxes are paginated lists with **inline click-type branching** directly in the `dynamic_list` template:

```yaml
dynamic_list:
  templates:
    allies-item:
      name: "lang.allies_view_req_item_name"
      lore: ["lang.allies_view_req_item_lore"]
      material: PLAYER_HEAD
      left-click:                          # Accept ally
        - "[player] {cmd.team} ally {team}"
        - "[delay] 4"
        - "[refresh]"
      right-click:                         # View team info
        - "[open] view/team"
      shift-click:                         # Reject/neutralize
        - "[player] {cmd.team} neutral {team}"
        - "[delay] 4"
        - "[refresh]"
```

---

## 13. Putting It All Together — Common Workflows

### Adding a New Dashboard Button

1. **Pattern** — Add a character in `pages/dashboard_view.yml`:
   ```yaml
   pattern:
     - ". I . H A M C . ."
     - ". D . W E T S . X"  # Added 'X' in bottom-right
   ```

2. **Item** — Define the item below the `main` block:
   ```yaml
   dashboard_inbox:
     char: "X"
     material: PLAYER_HEAD
     texture: "dashboard.inbox"
     action: "inbox.allies_request"
   ```

3. **Texture** — Add the head texture in `component/texture.yml`:
   ```yaml
   dashboard:
     inbox: "eyJ0ZXh0dXJlcyI..."
   ```

4. **Action** — Define the click behavior in `component/actions.yml`:
   ```yaml
   inbox:
     allies_request:
       - "[sound] click"
       - "[open] inbox/allies_request_inbox"
   ```

5. **Language** — Add display text in `lang/en_us.yml`:
   ```yaml
   dashboard_inbox:
     - "<b><gradient:#C40067:#EC7FB8>Inbox</gradient></b>"
     - "<gray>View your pending requests.</gray>"
     - ""
     - "<yellow>Left-Click</yellow> <gray>to open inbox</gray>"
   ```

### Adding a New Confirmation Dialog

1. Create `pages/dialog/my_action.yml`:
   ```yaml
   main:
     title: "lang.dialog_my_action_title"
     type: page
     inherit:
       - "template/dialog_background"
       - "template/nav"

   confirm:
     char: "Y"
     name: "lang.dialog_confirm"
     lore: "lang.dialog_my_action_confirm"
     material: LIME_WOOL
     action: "dialog.confirm_my_action"

   cancel:
     char: "N"
     name: "lang.dialog_cancel"
     lore: "lang.dialog_my_action_cancel"
     material: RED_WOOL
     action: "dialog.cancel"
   ```

2. Add the confirm action in `component/actions.yml`:
   ```yaml
   dialog:
     confirm_my_action:
       - "[sound] click"
       - "[player] {cmd.team} mycommand"
       - "[action] dialog.delay_back"
   ```

3. Add lang keys in `lang/en_us.yml`.

### Adding a New Paginated List

1. Create `pages/pager/my_list.yml` with `dynamic_list` pointing to a `populator_id`.
2. Define item templates inside `templates:`.
3. Add prev/next page buttons with `_prev_page`/`_next_page` actions.
4. Add lang keys for the template names and lore.

---

> [!TIP]
> **Quick Reference — Item Property Cheat Sheet:**
> - `char` — pattern slot character
> - `material` — Minecraft item
> - `texture` — `component/texture.yml` dot-path
> - `action` — `component/actions.yml` dot-path
> - `click` — inline action list
> - `click-sound` — `component/sound.yml` dot-path (shorthand for on-click sound)
> - `display` — single lang key (name + lore combined)
> - `name` / `lore` — separate lang key references
> - `priority` — stacking priority (higher wins)
> - `view-requirement` — condition list for visibility
> - `flags` — item display flags
> - `glow` — enchantment glow toggle
> - `slot` — absolute slot override
> - `font-title` / `font-name` / `font-lore` — per-page font toggles
