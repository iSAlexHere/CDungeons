# CelestialDungeons - RPG Dungeon Plugin

**Version:** 2.0.0-CLEAN
**Author:** Celestial
**API Version:** 1.13+
**Minecraft Versions:** 1.13 - 1.20+

---

## 📋 Descripción

CelestialDungeons es un plugin completo de RPG para Minecraft que permite crear y gestionar dungeons/zonas con:

- ✨ Sistema de zonas/dungeons con múltiples etapas
- ⚔️ Sistema de combate personalizado con espadas custom
- 🎯 Encantamientos personalizados
- 📊 Sistema de nivelación y experiencia
- 💰 Múltiples sistemas de monedas
- 🚀 Boosters temporales (XP, Daño, Moneda)
- 💎 Sistema de cristales
- 🎨 Soporte para modelos 3D (ModelEngine)
- 📈 Barras de jefe, actionbar y barra de XP
- 🎮 Interfaces gráficas (GUIs)
- 🔌 API pública para otros plugins

---

## 📦 Características

### Sistema de Zonas
- Dungeons configurables con múltiples etapas
- Sesiones por zona con límite de jugadores
- Progresión automática de etapas
- Sistema de recompensas
- Teleportación automática

### Sistema de Combate
- Daño personalizado basado en espadas y nivel
- Probabilidad de golpes críticos
- Boss bars mostrando vida de mobs
- Encantamientos que se activan aleatoriamente

### Sistema de Progresión
- Niveles de jugador con XP
- Fórmula configurable de XP requerido
- Boosters de XP temporales
- Barra de XP visual

### Sistema de Economía
- Múltiples tipos de monedas
- Drops configurables por mob
- Boosters de moneda
- Sistema de cristales

### Managers Principales
- **ZoneManager** - Gestión de zonas/dungeons
- **MobManager** - Gestión de mobs custom
- **SwordManager** - Espadas personalizadas
- **EnchantManager** - Encantamientos custom
- **LevelingManager** - Sistema de XP y niveles
- **CurrencyManager** - Sistema de monedas
- **BoosterManager** - Multiplicadores temporales
- **GuiManager** - Interfaces gráficas
- **BossBarManager** - Barras de jefe
- **ModelManager** - Modelos 3D

---

## 🛠️ Instalación

1. Descarga el archivo JAR compilado
2. Coloca el archivo en la carpeta `plugins/` de tu servidor
3. Reinicia el servidor
4. Configura los archivos en `plugins/CelestialDungeons/`

### Dependencias

**Requeridas:**
- Spigot/Paper 1.13+
- Java 8+

**Opcionales:**
- PlaceholderAPI (para placeholders)
- ModelEngine (para modelos 3D)

---

## ⚙️ Configuración

### config.yml

```yaml
# Configuración general
general:
  debug: false
  language: "en"

# Base de datos
database:
  method: "h2"  # h2, mysql
  h2:
    file: "eddungeons_data"

# Zonas
zones:
  allow-multiple-sessions: false
  teleport-on-join: true
  auto-start: true

# Combate
combat:
  custom-damage: true
  damage-multiplier: 0.1
  critical-chance: 0.15
  critical-multiplier: 1.5

# Nivelación
leveling:
  starting-level: 1
  max-level: 100
  base-xp-per-level: 100
  xp-multiplier: 1.5
```

### zones.yml

```yaml
zones:
  example_dungeon:
    display-name: "&6&lExample Dungeon"
    description: "A challenging dungeon"
    max-players: 5
    enabled: true
    spawn-location:
      world: "world"
      x: 0
      y: 64
      z: 0
    stages:
      1:
        mobs:
          - zombie_warrior
          - skeleton_archer
        mob-count: 5
      2:
        mobs:
          - boss_zombie
        mob-count: 1
```

### mobs.yml

```yaml
mobs:
  zombie_warrior:
    display-name: "&cZombie Warrior"
    entity-type: "ZOMBIE"
    max-health: 200
    damage: 15
    defense: 5
    is-boss: false
    model-id: "zombie_warrior_model"
    drops:
      coins: 100
      xp: 50
```

### swords.yml

```yaml
swords:
  legendary_sword:
    display-name: "&6&lLegendary Sword"
    material: "DIAMOND_SWORD"
    base-damage: 50
    custom-model-data: 1001
    lore:
      - "&7A legendary weapon"
      - "&eBase Damage: &f50"
    enchantments:
      - "sharpness"
      - "fire_aspect"
```

### enchants.yml

```yaml
enchants:
  sharpness:
    display-name: "&cSharpness"
    description: "Increases damage"
    max-level: 10
    type: "COMBAT"
    base-chance: 0.1
    chance-per-level: 0.05
```

---

## 📝 Comandos

### Comandos Principales

| Comando | Descripción | Permiso |
|---------|-------------|---------|
| `/CelestialDungeons reload` | Recarga la configuración | `CelestialDungeons.admin` |
| `/CelestialDungeons debug` | Activa/desactiva modo debug | `CelestialDungeons.admin` |
| `/CelestialDungeons help` | Muestra ayuda | - |

### Comandos de Zonas

| Comando | Descripción | Permiso |
|---------|-------------|---------|
| `/zones` | Abre GUI de zonas | `CelestialDungeons.zones.use` |
| `/zones join <zona>` | Unirse a una zona | `CelestialDungeons.zones.use` |
| `/zones leave` | Salir de la zona actual | `CelestialDungeons.zones.use` |
| `/zones list` | Lista todas las zonas | `CelestialDungeons.zones.use` |
| `/zones info <zona>` | Información de una zona | `CelestialDungeons.zones.use` |

### Comandos de Boosters

| Comando | Descripción | Permiso |
|---------|-------------|---------|
| `/boosters` | Abre GUI de boosters | `CelestialDungeons.boosters.use` |
| `/boosters list` | Lista boosters activos | `CelestialDungeons.boosters.use` |
| `/boosters give <jugador> <tipo> <multiplicador> <duración>` | Dar booster | `CelestialDungeons.boosters.give` |
| `/boosters remove <jugador> <tipo>` | Quitar booster | `CelestialDungeons.boosters.give` |

**Tipos de boosters:** `XP`, `DAMAGE`, `CURRENCY`, `DROP_RATE`

### Comandos de Cristales

| Comando | Descripción | Permiso |
|---------|-------------|---------|
| `/crystals give <jugador> <tipo> <cantidad>` | Dar cristales | `CelestialDungeons.crystals.give` |
| `/crystals list [jugador]` | Lista cristales | `CelestialDungeons.crystals.use` |

---

## 🔌 API para Desarrolladores

### Maven

```xml
<dependency>
    <groupId>es.celestial</groupId>
    <artifactId>CelestialDungeons</artifactId>
    <version>2.0.0-CLEAN</version>
    <scope>provided</scope>
</dependency>
```

### Uso Básico

```java
// Obtener instancia del API
EdDungeonsAPI api = EdDungeonsAPI.getInstance();

// Zonas
api.joinZone(player, "dungeon_1");
api.leaveZone(player);
boolean inZone = api.isInZone(player.getUniqueId());

// Niveles y XP
int level = api.getPlayerLevel(player.getUniqueId());
api.addXP(player, 100.0);
api.setPlayerLevel(player.getUniqueId(), 50);

// Monedas
double coins = api.getCurrency(player.getUniqueId(), "coins");
api.addCurrency(player.getUniqueId(), "coins", 500);
api.removeCurrency(player.getUniqueId(), "coins", 100);

// Boosters
api.activateBooster(player.getUniqueId(), BoosterType.XP, 2.0, 3600);
boolean hasBooster = api.hasBooster(player.getUniqueId(), BoosterType.DAMAGE);

// Espadas
api.giveSword(player, "legendary_sword");
double damage = api.getPlayerSwordDamage(player);

// Encantamientos
int enchantLevel = api.getEnchantLevel(player.getUniqueId(), "sharpness");
api.addEnchantLevel(player.getUniqueId(), "sharpness", 1);

// Cristales
api.addCrystals(player.getUniqueId(), "attack", 10);
int crystals = api.getCrystals(player.getUniqueId(), "attack");
```

### Eventos Personalizados

```java
// Ejemplo de listener para eventos de zona
@EventHandler
public void onZoneJoin(PlayerJoinZoneEvent event) {
    Player player = event.getPlayer();
    Zone zone = event.getZone();
    // Tu código aquí
}
```

---

## 📊 Estructura del Proyecto

```
CelestialDungeons-FromScratch/
├── src/main/
│   ├── java/es/celestial/CelestialDungeons/
│   │   ├── CelestialDungeons.java (Clase principal)
│   │   ├── api/
│   │   │   └── EdDungeonsAPI.java
│   │   ├── command/
│   │   │   ├── MainCommand.java
│   │   │   ├── ZoneCommand.java
│   │   │   ├── BoosterCommand.java
│   │   │   └── CrystalCommand.java
│   │   ├── config/
│   │   │   └── ConfigManager.java
│   │   ├── database/
│   │   │   └── DatabaseManager.java
│   │   ├── listener/
│   │   │   ├── PlayerListener.java
│   │   │   ├── CombatListener.java
│   │   │   ├── ZoneListener.java
│   │   │   └── InventoryListener.java
│   │   ├── manager/
│   │   │   ├── ZoneManager.java
│   │   │   ├── MobManager.java
│   │   │   ├── SwordManager.java
│   │   │   ├── EnchantManager.java
│   │   │   ├── LevelingManager.java
│   │   │   ├── CurrencyManager.java
│   │   │   ├── BoosterManager.java
│   │   │   ├── CrystalManager.java
│   │   │   ├── GuiManager.java
│   │   │   ├── BossBarManager.java
│   │   │   ├── ActionbarManager.java
│   │   │   ├── XpBarManager.java
│   │   │   ├── ActionManager.java
│   │   │   ├── SummaryManager.java
│   │   │   └── ModelManager.java
│   │   ├── model/
│   │   │   ├── Zone.java
│   │   │   ├── ZoneSession.java
│   │   │   ├── DungeonMob.java
│   │   │   ├── MobInstance.java
│   │   │   ├── CustomSword.java
│   │   │   └── CustomEnchant.java
│   │   └── util/
│   │       ├── Logger.java
│   │       └── MessageUtil.java
│   └── resources/
│       ├── plugin.yml
│       ├── config.yml
│       └── messages.yml
└── pom.xml
```

---

## 🏗️ Compilación

```bash
# Compilar con Maven
mvn clean package

# El JAR se generará en target/CelestialDungeons-2.0.0-CLEAN.jar
```

---

## 🎯 Características Técnicas

### Base de Datos
- Soporte H2 (embebida) y MySQL
- Tablas: player_data, player_currency, zone_sessions, player_enchants, player_boosters, player_crystals
- Auto-save configurable
- Caché de datos en memoria

### Rendimiento
- Sistema de caché para datos de jugadores
- Tareas asíncronas para guardado
- Límite de mobs por zona
- Limpieza automática de entidades

### Integr aciones
- PlaceholderAPI (placeholders custom)
- ModelEngine (modelos 3D)
- Vault (próximamente)

---

## 📖 Ejemplos de Uso

### Crear una Zona Completa

1. **Editar zones.yml:**
```yaml
zones:
  fire_temple:
    display-name: "&c&lFire Temple"
    description: "A dangerous temple filled with fire creatures"
    max-players: 4
    enabled: true
    spawn-location:
      world: "world"
      x: 100
      y: 64
      z: 200
    stages:
      1:
        mobs: ["fire_zombie"]
        mob-count: 10
      2:
        mobs: ["fire_skeleton"]
        mob-count: 15
      3:
        mobs: ["fire_boss"]
        mob-count: 1
```

2. **Configurar Mobs en mobs.yml:**
```yaml
mobs:
  fire_zombie:
    display-name: "&cFire Zombie"
    entity-type: "ZOMBIE"
    max-health: 150
    damage: 20
    drops:
      coins: 50
      gems: 10
```

3. **Unirse a la zona:**
```
/zones join fire_temple
```

---

## 🐛 Solución de Problemas

### El plugin no carga
- Verifica que tienes Java 8+ instalado
- Revisa la consola para errores
- Asegúrate de que el archivo JAR esté en la carpeta plugins/

### Los mobs no aparecen
- Verifica que la zona tenga un spawn-location configurado
- Revisa que los mobs existan en mobs.yml
- Activa debug mode: `/CelestialDungeons debug`

### La base de datos no guarda
- Revisa los permisos de la carpeta de plugins
- Para MySQL, verifica credenciales en config.yml
- Revisa la consola para errores SQL

---

## 📜 Licencia

Este proyecto ha sido creado completamente desde cero como versión limpia (sin ofuscación) de CelestialDungeons.

---

## 💬 Soporte

Para reportar bugs o sugerir características:
- Abre un issue en GitHub
- Contacta al desarrollador

---

## ✨ Créditos

**Desarrollador Original:** Celestial
**Versión Limpia:** 2.0.0-CLEAN
**Fecha:** 2025

---

## 📝 Changelog

### v2.0.0-CLEAN (2025-01-11)
- ✨ Reescritura completa del código desde cero
- 🎯 Código 100% sin ofuscación
- 📚 Documentación completa
- 🔌 API pública para desarrolladores
- ⚡ Optimizaciones de rendimiento
- 🎨 Arquitectura limpia y mantenible

---

**¡Disfruta creando dungeons épicos con CelestialDungeons!** 🎮⚔️
