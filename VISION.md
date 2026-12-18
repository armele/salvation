# Salvation and Trade Post

*Design notes and proposed features. The roadmap is a starting point for discussion. No release dates or balance values are committed.*

Salvation's refugees tell stories of colonies that ignored warnings, found purification fuel too expensive, or raised their beacons too late. What if the player could get a shipment of fuel to one of those colonies **before** its people had to flee?

The long-term goal is to let a colony grow from protecting its own citizens to helping other settlements survive. The Environmental Lab discovers what works. Trade Post's workers, markets, and transportation networks put that knowledge to use. The Wishing Well offers another way to intervene, raising questions about the barrier between worlds.

Three features best express that direction.

1. **Relief shipments** give the Station Master destinations whose fortunes change when supplies arrive.
2. **Environmental wishes** give a colony emergency options and a reason to investigate the power behind the well.
3. **Refugee hospitality** gives displaced people a place to recover, share what they know, and decide whether to stay.

## Where the mods already meet

At the time of review, Salvation used Trade Post CurseForge file `10103428` (`1.08.001-1.21.1`). The local Trade Post checkout was `1.08.002-1.21.1` at `c52d320c`. The pinned jar already exposed import and export operations through `ITradeEndpoint`. These findings come from source and jar inspection. Runtime compatibility and gameplay balance still need testing.

| Existing connection | What it does |
| --- | --- |
| [Green Recycling](src/main/java/com/deathfrog/salvationmod/core/colony/SalvationColonyHandler.java) | Salvation listens for completed recycling and credits purification after the colony researches Green Recycling. |
| [Environmental research](src/main/resources/data/salvation/researches/environmentalism) | Several projects require Trade Coins. Green Recycling also requires the Recycling Center. |
| [Trained pets](src/main/resources/data/salvation/tags/entity_type/corruption_kill_extreme.json) | Killing a trained pet falls in the same extreme corruption category as killing a citizen or visitor. |
| [Food](src/main/resources/data/salvation/tags/item/corruptable_items.json) and construction | Trade Post vegetables and stew ingredients can be corrupted. Trade Post building materials also participate in architectural corruption. |
| [Advancements](src/main/resources/data/salvation/advancement) and [Overlord loot](src/main/resources/data/salvation/loot_table/entities/voraxian_overlord.json) | Salvation connects to Trade Post's advancement tree and awards Trade Post currency through boss loot. |
| [Refugees](src/main/java/com/deathfrog/salvationmod/core/colony/buildings/modules/BuildingRefugeeModule.java) | Salvation already manages refugee arrivals and recruitment. Recruited refugees help researchers earn Research Credits. This gives Resort hospitality an existing system to build on. |

Everything below is a proposal unless identified as existing behavior.

## Relief and trade

### A first playable relief route

A survivor camp reports that its last beacon is running out of fuel. The player sees how much fuel the camp needs, how long its reserves will last, and what a delivery will accomplish. They enable the connection at a Trade Station and arrange a shipment. When the camp receives the fuel, its reserve rises. As the beacon consumes fuel, nearby conditions improve. The next report credits the colony and shows how long the camp can keep operating.

That single route would test the central idea. Can a player see a community in trouble, make a meaningful choice about scarce supplies, and see the effect of the Station Master's work? Start with one camp, one commodity, and one visible outcome before adding settlement simulation.

| Destination | What it needs | What changes when supplied |
| --- | --- | --- |
| Refugee camp | Food, beds, medicine | Survivors can stay safely for longer and share accounts or offer to join the colony. |
| Struggling settlement | Purification Fuel and filters | A beacon stays online. Local conditions improve and the settlement can resume trade. |
| Research expedition | Equipment and purified metals | Researchers offer soil samples, blightwood tissue, Voraxian remains, or recovered records for export. |
| Remote monitoring station | Replacement components | The colony receives updated regional corruption reports. |
| Quarantined settlement | Containment supplies | Residents can safely release rare materials and research specimens. |

Demand should be finite and visible. Leave open how a destitute camp pays for supplies. A funded relief contract or an explicit donation option could make sense. Check how each would fit Trade Post's payment rules before promising free shipments.

### Remote purification

Build on the portable Exploration Beacon with a permanent **Purification Depot** outside colony borders. The depot requests supplies, receives deliveries, consumes stock, and reports remaining operating time. A route through dangerous territory becomes valuable because it keeps a particular place habitable. Only consumed supplies should produce purification.

### Hazardous cargo and dimensional trade

Later, let the player choose whether to ship contaminated materials in protective packaging. Show any risk before dispatch. Apply a documented consequence once at delivery and preserve the shipment contents in transit.

An expedition in Exteritio could eventually exchange specimens and artifacts for equipment and containment supplies. The open portal already lets corruption bleed into the Overworld. Keeping a profitable route open would make the cost of that decision visible. First verify that Trade Post can discover and traverse Salvation's portal. General support for dimensional routes leaves that question open.

### Trade implementation notes

Trade Post's Station Master already manages physical shipments over routes that can combine road, rail, water, and dimensional transfers. The external endpoint API lets Salvation represent a destination with a server-side block entity without creating a full MineColonies building or colony.

- Consult Trade Post's `docs/trade-endpoint-api.md` and `com.deathfrog.mctradepost.api.trade.ITradeEndpoint` for the target version.
- Give each destination a stable dimension and position. Register on load, unregister on unload, and use withdrawal for permanent removal. Preserve the player's choice to enable a connection.
- Persist reserves, offers, and transaction outcomes. Multiple Stations may supply the same destination. Reserve against actual need and reconcile retries without crediting a delivery twice.
- Test unloading, server restarts, cancelled shipments, and removal during settlement. Distinguish temporary unavailability from a settlement being lost.
- Keep transport and payment in Trade Post. Let Salvation own the camp's condition, consumption, environmental effects, and story.

## Buildings and professions

### Resort — Guest Services and Bartender

**Refugee hospitality.** Staffed rooms could increase temporary capacity, extend recruitment opportunities, and help displaced visitors recover. Guest Services could introduce a former researcher who knows why a neighboring colony's mitigation failed. Keep refugee identity, arrival limits, recruitment, and post-Overlord behavior under Salvation's existing refugee module. A temporary room should not silently become permanent housing.

**Environmental tourism.** A clean district could attract guests while severe local corruption discourages visits. Cap the economic benefit so tourism can help fund purification without paying for every future intervention.

**Bartender remedies.** Try Clearwater Tonic for temporary exposure resistance, Blightroot Bitters for mild symptoms, Researcher's Cordial for a brief productivity benefit, or Refugee's Rest for recovery after displacement. Voraxian Absinthe could offer a stronger effect with an openly stated risk. Leave lasting treatment and prevention to the Lab.

### Recycling Center — Recycling Engineer

Offer a choice when corrupted goods fill the warehouse. The Environmental Lab can preserve valuable equipment, extract essence, and advance research. The Recycling Engineer can dismantle bulk surplus for a reduced return of ordinary materials.

- Recover fragments from tools and armor, usable materials from damaged construction blocks, and components from spent filters or broken purification equipment.
- Gate hazardous reclamation behind research. Consider contaminated residue where it creates a useful disposal decision.
- Evaluate Trade Post's `IOptionalRecyclingProvider` and `RecyclingPlan` for custom handling.
- Review Green Recycling first. The current credit uses `blocks.size()`, which counts output entries. Compare split stacks, total quantity, material value, and repeatable crafting loops before expanding eligible inputs. Avoid giving the same recovery both full purification credit and a profitable material return.

### Marketplace — Shopkeeper

**Changing demand.** As corruption spreads, buyers could pay more for fuel, filters, purified iron, and neutralized blightwood. Corrupted food could lose its market. Research institutions might accept limited quantities of hazardous specimens. Keep ordinary commerce viable and distinguish Marketplace prices in Tudarii from physical Trade Coin offerings.

**Responsible commerce.** Research could let the Shopkeeper earmark proceeds for supplies. Candidate projects include Responsible Commerce, Environmental Stewardship, Polluter Pays, and Sustainable Markets. Spending the proceeds on working equipment gives a clearer environmental result than crediting every sale.

**Thrift Shop discoveries.** Occasionally offer damaged journals, broken Voraxian Locators, abandoned filters, unusual samples, or a refugee's account of the first outbreak. These can hint at discoveries or provide alternate sources for noncritical items. A journal describing the same warning signs the player has just seen could be especially effective.

### Pet Shop — Animal Trainer

Start with a **Blight Hound** that becomes nervous near severe local corruption or alerts its handler to infected livestock. Give the behavior a recognizable sound or animation. A broad warning preserves the value of precise instruments such as the Voraxian Locator.

Later roles could include a Sentinel that warns of Voraxians, a Rescue Dog that locates endangered citizens, and a Purification Assistant that leads a Lab worker to treatment targets. Research could improve animal resistance. Protect the player's investment in training by providing warning and treatment before severe consequences.

### Cowboy and Kitchen — Dairyworker and Stewmelier

Trade Post adds these professions to existing MineColonies buildings. A **Food Security** research branch could unlock dairy screening, purified milk, protective livestock feed, emergency provisions, and stews made from safely reclaimed ingredients. Give food a preventative role and preserve the need to address contaminated farms and water.

### Outpost — Scout

Scouts could survey regional corruption, collect samples, locate survivors, recover abandoned research, and supply Exploration Beacons. Trade Post includes an Outpost deprecation tooltip alongside recent Outpost trade changes. Confirm the building's future before making it a prerequisite. A remote Station destination or Exploration Beacon could also host these activities.

## Wishing Wells and the dimensional barrier

Where does the power behind a wish come from? Perhaps the weakening barrier makes wishes possible. Perhaps wells are ancient devices for manipulating it. The Lab could also be mistaking coincidence for causation. Keep the answer open while researchers gather evidence.

Trade Post's Marketplace wells already accept companion items and Trade Coins. Existing rituals affect weather, enemies, crops, livestock, hunger, health, housing, sleep, knowledge, and even death. They also transform materials, summon raids, and establish Outpost claims.

### Proposed wishes

| Wish | Intended use | Limits and possible offerings |
| --- | --- | --- |
| **Revelation** | Reveal a regional corruption map, the direction of a severe concentration, or a warning of an approaching stage transition. | Start with one useful observation. Preserve the Lab's discoveries and the Locator's precision. |
| **Purification** | Reduce local corruption after a sudden incident. | Gold Trade Coins and a crafted purification offering. Limit radius and repeat use. Sustained beacon operation should be more efficient. |
| **Restoration** | Recover a limited number of affected plants, soil blocks, or animals. | A Gold Trade Coin, filter, and natural materials in a prepared offering. Leave equipment and structures to specialized tools. |
| **Sanctuary** | Temporarily reduce nearby blight spread, hostile replacements, or corruption bolts during reconstruction. | Show duration and boundaries. Choose a narrow effect before combining protections. |
| **Remembrance** | Recover a survivor account, research clue, or coordinates of an abandoned installation. | Offer a keepsake from a fallen settlement. Take inspiration from the authored book awarded by the Wish of Understanding. |
| **Containment** | Temporarily stabilize an open Exteritio breach during hazardous work. | Require late research and make the remaining safe interval visible. |
| **Desperation** | Save a district in a critical emergency at a serious delayed cost. | Examples include local recovery at the cost of global strain, or restored fields that draw Voraxian attention. Disclose the consequence before consuming the offering. |

### Reactions to existing wishes

The first resurrection could produce an unusual instrument reading, a research discovery, or a citizen's memory of an impossible place. Did the citizen return alone? Let the player investigate without imposing a hidden penalty for using a familiar ritual.

| Existing wish | Possible interaction |
| --- | --- |
| Health and Plenty | Relieve immediate suffering while an untreated source of exposure persists. |
| Sowing and Gathering | Let research improve crop survival in affected fields or reveal infected animals among a gathered herd. |
| Moon | Give researchers a clue when sleepless citizens cluster near an environmental disturbance. |
| Knowledge and Understanding | Offer an occasional environmental clue or a supplementary note on dimensional instability. |
| Weather | Temporarily influence local conditions affecting blight, with clear feedback. |

### Ritual implementation notes

Trade Post loads JSON definitions from `data/mctradepost/rituals`, but `WishingWellHandler` dispatches a fixed set of Java effects. A transformation can produce a Salvation item, such as a research note or an instrument that performs a survey when used. Check target validation before reusing the slay effect for any new enemy. A definition alone cannot introduce arbitrary chunk purification or barrier stabilization.

For custom behavior, consider an upstream extension point for namespaced effect processors, validation, effect descriptions, and successful completion events. Expose the Marketplace, colony, well position, and ritual definition. Trade Post should continue validating the well, recognizing offerings, consuming coins, and managing pending rituals. Salvation would handle effects such as `salvation:revelation` and `salvation:sanctuary`. A completion event alone may be enough for the first resurrection story.

## Research and progression

**Civil Resilience** could follow Environmental Science and connect existing projects to three optional paths. Use building levels and trained workers where they make sense. Green Recycling can remain in its present location and serve as a prerequisite.

| Sustainable Industry | Public Welfare | Barrier Studies |
| --- | --- | --- |
| Green Recycling | Food Security | Ritual Analysis |
| Hazardous Recovery | Refugee Support | Wish of Revelation |
| Responsible Trade | Medical Remedies | Wish of Purification |
| Relief Logistics | Safe Haven | Wish of Sanctuary |
| Remote Purification | | Dimensional Containment |

### Design principles

- Keep local recovery distinct from world progression. Wealth should never buy unlimited global purification. Defeating the Voraxian Overlord remains decisive.
- Reward delivery, consumption, and recovery where they happen. A sale, an idle route, or repeated transaction callbacks should never generate free mitigation.
- Preserve the Environmental Lab's scientific role and the value of maintained beacons. Wishes buy time, tools offer precision, and workers sustain the response.
- Make risks legible before the player commits. Avoid surprise cargo loss, routine penalties for wishing, and unavoidable loss of trained pets.
- Support different colony layouts. Players should be able to finish Salvation without constructing every Trade Post building.

## Suggested release sequence

Relief shipments are the highest-value long-term investment. Early releases can establish the story and test smaller interactions while the trade design takes shape.

| Phase | Candidate scope | Question to answer |
| --- | --- | --- |
| 1. Signs of Trouble | Revelation, first resurrection story, Thrift Shop journals, protective recipes, Green Recycling review | Can players recognize environmental danger and discover a useful response? |
| 2. A Society Responds | Resort hospitality, hazardous recycling, detection animals, Purification and Sanctuary | Do workers give the player meaningful choices during a local crisis? |
| 3. Beyond the Colony | One relief route, then expeditions, survivor settlements, and remote purification | Can players see how a shipment changed another community's prospects? |
| 4. The Other Side | Dimensional commerce, containment, dangerous wishes, and deeper well lore | Is keeping the portal open worth the cost, and does the player understand the stakes? |

The most important sign of success would be a survivor telling a different story. Their colony saw the same warning signs as the others. This time, the fuel arrived.
