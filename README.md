# KwekBounty

Player bounties with a GUI board for **Paper 1.21 – 26.x** (KwekNation style).

## Commands
| Command | Description | Permission |
|---|---|---|
| `/bounty <player> <amount>` | Put money on a player's head (`5000`, `250k`, `1.5m`) | `kwekbounty.use` (default: everyone) |
| `/bounty list` | Open the bounty board GUI | `kwekbounty.use` |
| `/bounty check <player>` | See a player's bounty | `kwekbounty.use` |
| `/bounty remove <player>` | Remove a bounty and refund everyone | `kwekbounty.admin` |
| `/bounty reload` | Reload config.yml | `kwekbounty.admin` |

## How it works
- Many players can add to the same bounty; it stacks up.
- Whoever kills the target takes the whole bounty (optional server tax in config).
- Killer also gets the victim's head as a trophy (toggle in config).
- Bounties are saved in `plugins/KwekBounty/bounties.yml` and survive restarts.

## Requirements
- Paper 1.21+ (works on 26.x), Java 21+
- [Vault](https://www.spigotmc.org/resources/vault.34315/) + any economy plugin (EssentialsX, CMI, ...)

## Building
`mvn package` -> `target/KwekBounty.jar` (GitHub Actions does this automatically).
