# ClientAssist (Fabric, client-only, Minecraft 26.1.2)

Status: **niet gecompileerd en niet in-game getest** (geschreven zonder JDK of toegang tot de Minecraft-jar).
De CI-workflow (`.github/workflows/build.yml`) bouwt met JDK 25 + Gradle 9.8.2; dat is de eerste echte
compilatie-check tegen de Loom-API van 26.1.

## Bouwen

Vereist: JDK 25 en Gradle 9.8.2 (of de wrapper uit de FabricMC/fabric-example-mod branch `26.1`:
kopieer `gradlew`, `gradlew.bat` en `gradle/wrapper/` naar deze map).

```powershell
gradle build
```

Resultaat: `build/libs/clientassist-0.2.0.jar` (de `-sources.jar` niet gebruiken).
Minecraft 26.1 is unobfuscated, dus er is geen remap-stap.

## In je modpack

Het is een eigen jar, niet via Modrinth gepubliceerd. In een `.mrpack` zet je hem in
`overrides/mods/` of `client-overrides/mods/` (alleen clientkant). Vereist Fabric Loader >= 0.20.1 en Fabric API.
Litematica is optioneel; zonder Litematica blijft Printer/AutoBuild wachten.

## Bediening

RIGHT SHIFT opent de GUI. Linksklik op een module = aan/uit, rechtsklik = instellingen
(sliders slepen, tekstvelden typen, `Bind` koppelt een toets, Esc wist de bind).
Config: `config/clientassist.json`.

## Modules

### Building
| Module | Wat het doet |
|---|---|
| FastPlace | zet `Minecraft.rightClickDelay` op 0 (instelbaar) |
| Printer | plaatst het geladen Litematica-schematic binnen bereik, met juiste facing/half/axis/slab-type |
| AutoBuild | loopt door het schematic en bouwt het, plaatst wat binnen bereik is |
| Scaffold | legt blokken onder je voeten terwijl je loopt (bridgen zonder te richten) |

### Mining
| Module | Wat het doet |
|---|---|
| FastBreak | geen break-delay; `Boost` of `Instant` versnelt de client-voortgang |
| AutoTool | kiest de snelste hotbar-tool |
| Xray | typ blocknamen (`diamond_ore,ancient_debris`, substring), boxes door muren + tracer |
| AutoMiner | `Goals` = `blocknaam:aantal`; loopt/graaft er heen en mijnt |
| AutoFarm | oogst volgroeide gewassen in bereik en herplant zaden (nuker-style) |
| Nuker | breekt elke gekozen block in bereik automatisch (AutoTool optioneel) |

### Movement
| Module | Wat het doet |
|---|---|
| ElytraBoost | vlieg snel zonder vuurwerk: vooruit = versnellen, sneak = remmen |
| Flight | creative-vlucht via velocity |
| Speed | sneller lopen op de grond |
| Sprint | sprint automatisch vooruit |
| Jesus | loop op water |
| Step | stap automatisch blokken op |
| Spider | klim muren als een ladder |
| NoFallDamage | spoof een grounded packet zodat valschade nooit optelt |

### Combat
| Module | Wat het doet |
|---|---|
| KillAura | valt de dichtstbijzijnde entiteit aan, richt erop, respecteert attack-cooldown |
| Reach | insane reach: hit/plaats/breek van ver (mixin op de interactie-ranges) |
| AutoClicker | links/rechts klikken op een ingestelde CPS |
| Criticals | spoof jump-packets zodat je handmatige hits altijd critten |
| AutoTotem | houdt een totem of undying in je offhand |
| AutoArmor | trekt de beste armor uit je inventory aan |

### Player
| Module | Wat het doet |
|---|---|
| AutoEat | eet automatisch wanneer je honger hebt |
| AutoRespawn | respawnt direct na de dood |
| AntiAFK | swing + sprong zodat de server je niet kickt voor idlen |

### Render
| Module | Wat het doet |
|---|---|
| Fullbright | permanent nachtzicht (client-side) |
| EntityESP | boxes + naam/hp/afstand voor spelers en mobs door muren |
| Tracers | lijnen van je crosshair naar spelers/mobs |
| StorageESP | omlijnt kisten, barrels en shulker boxes |
| HUD | watermerk + lijst van ingeschakelde modules |

## Mixins

Deze client is grotendeels reflection-only, maar er is één kleine mixin-set (`clientassist.mixins.json`)
voor Reach, omdat de interactie-ranges (`Player.getEntityInteractionRange` / `getBlockInteractionRange`)
niet via reflectie te veranderen zijn. Verder geen access transformers; de mod laadt gewoon naast andere mods.

Nog bewust weggelaten (mixin nodig, niet toegevoegd):

- **Velocity (AntiKnockback)** / **NoSlow** / **Timer** / **Freecam** — patchen vanilla velden of de
  knockback/tick-logica die alleen via een mixin te onderscheppen zijn.
- **CrystalAura** / **BowAimbot** — vragen projectiel-predictie + interaction-priority die niet passen bij
  het util-karakter van de client.

## Server-kant voor Reach / FastBreak

Reach en Instant-FastBreak zijn client-side. Of de server ze accepteert hangt af van de server-software:

- **Vanilla / Fabric-server**: laat veel slack toe, breektijden worden grotendeels vertrouwd. Reach tot
  enkele tientallen blokken werkt meestal.
- **Paper/Spigot**: stel in `paper-world-defaults.yml` → `misc.` / anti-cheat de
  `max-interact-distance` en instant-break-controles bij, of zet je anti-cheat plugin uit voor deze test.
- **Anti-cheat plugins (Grim, Vulcan, ...)**: zet reach/instant-break checks uit of whitelist jezelf.

## Bekende beperkingen

- Xray is een overlay (HUD-projectie), geen see-through terrein.
- Printer: blok moet in de hotbar zitten; dubbele slabs, stair-hoekvormen en waterlogging worden niet afgedwongen.
- AutoMiner: raapt drops niet op, eet niet, vecht niet, bouwt geen bruggen, pillart niet.
- Jesus/Step/Spider/Flight/Speed/FastBreak/ElytraBoost zijn client-side; een server met eigen
  beweging/break-tijd-controles kan ze flaggen of terugdraaien.
- Scaffold plaatst alleen wat je in de hand houdt; het schakelt niet vanzelf naar een ander bloktype.
