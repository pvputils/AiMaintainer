# Third-party notices

| Input JAR | SHA-256 | Attribution |
| --- | --- | --- |
| `depth-strider-leggings-1.0.0+mc1.21.4.jar` | `319294473e358ecd2de29b9179f90b012806cef88d035b1d36a90321d64d2c41` | Depth Strider Leggings Fix. The package is `com.blyson.depthstrider`. The manifest supplies no author or copyright notice. |
| `auto-clutch-2.0.1.jar` | `158a9d5243d8273698c3765be79afdceaf66465376ca7ef519f6d7cc997683ba` | Auto Clutch by Moe, credited in `fabric.mod.json`. |

Both input JARs declare MIT in `fabric.mod.json`. Neither archive includes a
license text, copyright line, source URL, or source files. Searches using the
mod names, identifiers, and author information did not locate an original
source repository or notice. The original copyright notices remain unknown.

The ports were recovered from the supplied archives using Tiny Remapper 0.15.0,
cached Minecraft 1.21.4 intermediary-to-Mojang mappings, Vineflower 1.11.2,
and JDK 25 `javap`. Both builds compile the adapted Java sources against 26.3
and have no dependency on the supplied archives.

Auto Clutch now uses named Minecraft enum constants in place of the original
ordinal-based `Refs` class. The original cooldown setting was persisted and
editable, but its counter was never consulted before placement. The 26.3 port
retains the setting and the original placement behavior.
