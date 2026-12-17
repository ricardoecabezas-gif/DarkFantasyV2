# Dark Realm 1.1 – Mod para Forge 1.20.1 (código fuente)

## Novedades de la 1.1

### 1. Misiones del Mago Errante
- **Clic derecho** al Mago Errante: te habla y aparecen botones en el chat: **[Comerciar] [Misión]**
  (con una misión activa: [Progreso] [Entregar] [Abandonar]). **Agachado + clic derecho** = comerciar directo.
- 14 misiones: cazar (zombis, esqueletos, arañas, esqueletos oscuros, caballeros oscuros, magos malignos,
  zombis congelados, magos esqueletos) o conseguir algo especial (Escarcha Eterna, lágrimas de ghast,
  rosa del wither, amatista, fragmento de eco y la legendaria **Corona del Rey Helado**).
- Recompensas buenas: diamantes, chatarra/lingote de netherita, tótem, manzana encantada, Mending, Protección IV,
  "Hoja del Errante" (espada Filo IV), "Arco del Vigía" (Poder IV), "Coraza del Errante"...
- `/darkrealm quest` muestra tu misión; `/darkrealm quest abandon` la abandona (el reino lo recuerda).

### 2. Diálogos por hora + rumores + la flor de la princesa
- Cada NPC (rey, reina, princesa, príncipe, caballero, mago) tiene frases distintas al **amanecer, día, atardecer y noche**.
- Rumores sobre un **castillo de hielo custodiado por un antiguo rey congelado**, la capilla maldita, la Ciudadela Caída...
- **Misión de la princesa:** a veces te pide una **flor azul** (aciano u orquídea azul) con botones [Te la traeré] / [No puedo].
  Haz clic derecho sobre ella con la flor en la mano: dice algo bonito y profundo (en pantalla y en el chat),
  pétalos, corazones, campanillas, te bendice (Regeneración, Suerte, Héroe de la Aldea) y te da un regalo.
  Cada princesa recuerda tu flor para siempre; si la rechazas, también lo recuerda.

### 4. Más castillos y estructuras (más raras, como las aldeas)
- El castillo ahora tiene 3 variantes: **normal**, **Castillo Carmesí** (piedra negra y tejados rojos) y
  **Ciudadela Caída** (en ruinas, habitada por caballeros oscuros y el **Caballero Caído**).
- Nuevas: **Atalaya en ruinas** (llanuras/bosques), **Capilla Maldita** con cementerio (bosque oscuro/pantano/taiga) y el
  **Castillo de Hielo en Ruinas** (biomas nevados).
- Separación tipo aldea: castillo 40/14, torre del mago 32/10, atalaya 34/11, capilla 38/12, castillo de hielo 48/16
  (`data/darkrealm/worldgen/structure_set/*.json`).

### 5. Jefe: el Rey Helado
- Duerme sentado en su trono. Al acercarte despierta con un **diálogo épico** de 5 líneas, nieve en espiral,
  temblor de cámara y luego un título "EL REY HELADO – Señor del Invierno Eterno" con onda expansiva y destello.
- Ataques: golpe congelante, **lanzas de hielo** bajo los pies (con aviso de círculo de escarcha), **aliento glacial**,
  e **invocación de la Legión Helada** estilo anime: círculos rúnicos girando, nieve que converge, pilares de luz,
  destello + temblor + zoom de cámara y los **Zombis Congelados** saliendo del suelo. Al 50% entra en **furia**.
- Si todos huyen, vuelve a su trono y se cura. Al morir: monólogo final, explosión de hielo y la **Corona del Rey Helado**.

### 6. IA y rutinas de los NPCs
- Cada NPC tiene un **hogar**: de día pasea más lejos, al atardecer se recoge, de noche los nobles descansan
  y los caballeros **patrullan** un radio mayor.
- Se juntan a **conversar** entre ellos de día.
- **Rara vez**, un NPC que te ve camina hacia ti para **saludarte, elogiarte o criticarte** (barro en las botas,
  sin armadura de noche, espada desenvainada, herido, héroe, criminal...).

### 7. Luna roja mejorada
- Luna nueva con cráteres + halo palpitante, **cielo teñido de carmesí**, niebla roja más densa,
  **iluminación roja del mundo** (la luz del cielo se vuelve roja; las antorchas casi no cambian),
  ceniza y gotas rojas en el aire, viñeta roja que late con latidos lejanos.

### 8. Dragón rojo en la luna roja (50/50)
- En cada luna de sangre hay un 50% de que un **dragón rojo muy oscuro** cruce el cielo batiendo las alas,
  alejándose hacia el horizonte mientras **ruge**. Es un efecto visual (no ataca ni rompe nada).

### 9. Invasiones
- Si estás en un **reino** (castillo con nobles/caballeros) o en una **aldea**, a veces llega una invasión
  de **magos esqueletos**, esqueletos oscuros y caballeros oscuros en **dos oleadas**, con cuerno de asalto,
  campanas, barra de jefe y portales de almas. Si ganas: fuegos artificiales, esmeraldas y Héroe de la Aldea.
- Probabilidad por minuto en un reino: 4% de día, 8% de noche, 22% en luna roja (con enfriamiento de 1,5 días).

### 10. Memoria de los NPCs
- Recuerdan: a quién ayudaron/les ayudó, quién les golpeó, misiones abandonadas, la flor de la princesa,
  si venciste al Rey Helado, si defendiste el reino, qué estructuras legendarias descubriste y si eres un criminal.
- Matar 3 habitantes te vuelve **proscrito**: los caballeros te atacan. Cumplir misiones te redime.

### Skins
Todas las skins de la carpeta están aplicadas, con variantes por entidad para que no todos se vean iguales
(dos princesas, dos reinas, dos reyes, dos príncipes, dos magos errantes, dos caballeros, 3 caballeros oscuros
incluyendo el Caballero Caído, 4 magos oscuros, esqueleto, mago esqueleto, zombi congelado y el Rey Helado).
Las skins de brazos finos (reina, princesas, mago oscuro 3) usan el modelo "slim".
Los caballeros ya no llevan armadura de objeto encima (tapaba la skin): su defensa viene del atributo de armadura.

## Comandos de prueba (op)
- `/bloodmoon start` · `/bloodmoon stop` · `/bloodmoon dragon`
- `/darkrealm admin invasion` (invasión donde estás) · `/darkrealm admin dragon`
- `/darkrealm admin memory` (ver tu memoria) · `/darkrealm admin reset` (borrarla)
- `/locate structure darkrealm:frozen_castle` (y castle, chapel, watchtower, wizard_tower)
- Huevos nuevos: Mago Esqueleto, Zombi Congelado y Rey Helado (en creativo, golpéalo para despertarlo).

## Cómo compilarlo
1. Descarga el **MDK de Forge 1.20.1 (47.3.0)** desde files.minecraftforge.net.
2. Descomprímelo, **borra su carpeta `src`** y copia dentro la carpeta `src` de este zip (y el `build.gradle`).
3. Abre la carpeta con **IntelliJ IDEA** (Java 17) y deja que Gradle sincronice.
4. Ejecuta la tarea Gradle `build` -> el .jar queda en `build/libs/`.

## Ajustes rápidos
- Luna roja / dragones: `BloodMoonHandler.java` (CHANCE_PER_NIGHT, DRAGON_CHANCE, SKY_DRAGON_CHANCE).
- Invasiones: `lore/InvasionManager.java` (probabilidades, enfriamiento, duración).
- Misiones y recompensas: `lore/Quests.java` (lista `ALL`).
- Textos: `assets/darkrealm/lang/es_es.json` (se copia también a es_mx, es_ar, etc.).
- `tools/generar_estructuras.py` regenera todos los NBT (requiere `pip install nbtlib`):
  `python tools/generar_estructuras.py` o solo algunas: `python tools/generar_estructuras.py <carpeta> frozen_castle chapel`.
