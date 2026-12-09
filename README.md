# ClientAssist (Fabric, client-only, Minecraft 26.1.2)

Status: **niet gecompileerd en niet in-game getest** (geschreven zonder JDK of toegang tot de Minecraft-jar).

## Bouwen

Vereist: JDK 25 en Gradle 9.8.2 (of de wrapper uit de FabricMC/fabric-example-mod branch `26.1`:
kopieer `gradlew`, `gradlew.bat` en `gradle/wrapper/` naar deze map).

```powershell
gradle build
```

Resultaat: `build/libs/clientassist-0.1.0.jar` (de `-sources.jar` niet gebruiken).
Minecraft 26.1 is unobfuscated, dus er is geen remap-stap.

## In je modpack

Het is een eigen jar, niet via Modrinth gepubliceerd. In een `.mrpack` zet je hem in
`overrides/mods/` of `client-overrides/mods/` (alleen clientkant). Vereist Fabric Loader >= 0.20.1 en Fabric API.
Litematica is optioneel; zonder Litematica blijft de Printer wachten.

## Bediening

RIGHT SHIFT opent de GUI. Linksklik op een module = aan/uit, rechtsklik = instellingen
(sliders slepen, tekstvelden typen, `Bind` koppelt een toets, Esc wist de bind).
Config: `config/clientassist.json`.

| Module | Wat het doet |
|---|---|
| FastPlace | zet `Minecraft.rightClickDelay` op 0 (instelbaar) |
| Printer | plaatst het geladen Litematica-schematic binnen bereik, met juiste facing/half/axis/slab-type |
| FastBreak | geen break-delay; `Boost` of `Instant` versnelt de client-voortgang |
| AutoTool | kiest de snelste hotbar-tool |
| Xray | typ blocknamen (`diamond_ore,ancient_debris`, substring), boxes door muren + tracer naar de dichtstbijzijnde |
| AutoMiner | `Goals` = `blocknaam:aantal`, bv. `diamond_ore:5,iron_ore:16`; loopt/graaft er heen en mijnt |
| ElytraBoost | vlieg snel zonder vuurwerk: vooruit = versnellen tot `Speed` b/s, sneak = remmen |
| Flight, Speed, Sprint, Fullbright, EntityESP, HUD | standaard extra's |

## Bekende beperkingen

- Xray is een overlay (HUD-projectie), geen see-through terrein.
- Printer: blok moet in de hotbar zitten; dubbele slabs, stair-hoekvormen en waterlogging worden niet afgedwongen.
- AutoMiner: raapt drops niet op, eet niet, vecht niet, bouwt geen bruggen, pillart niet.
- FastBreak/ElytraBoost/Flight/Speed moeten door je servercontroles komen (vanilla controleert o.a. breektijd en vliegen).
