# libs/

Compile-time dependencies live here. They are **not** committed (see `.gitignore`)
because they are third-party mods. Drop your own copies in before building:

| File | Purpose |
| --- | --- |
| `Botania-1.12.2-r1.10-364.4.jar` | Botania 1.12.2. Required at compile time **and** at runtime. |
| `jei_1.12.2-4.24.0.1043.jar` | Just Enough Items. Optional: only used for the JEI plugin. |

`build.gradle` pulls both with `compileOnly`, so nothing from them is bundled into
the output jar.
