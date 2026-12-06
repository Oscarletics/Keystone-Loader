"""Keystone's Python modding API.

A Pythonic layer over the same stable Java API that Java mods use, so a Python mod is a normal
Keystone mod jar that runs on every supported Minecraft version (1.20.1, 1.21.1, 26.3).

    import keystone as ks

    def init(mod: ks.Mod):
        pie = mod.items.register("python_pie", food=ks.Food(6, 0.6), tab=ks.tabs.FOOD)

        @mod.on(ks.events.BLOCK_BREAK)
        def broke(e):
            e.player.send("You broke " + e.state.id)

See docs/PYTHON_MODS.md for the whole API.
"""
import json as _json
import traceback as _traceback

import java as _java

__all__ = ["Mod", "Food", "Text", "Color", "Bool", "Int", "Str", "events", "tabs", "materials",
           "Player", "World", "Data", "BlockState", "ItemRef", "BlockRef", "MenuRef", "CommandSource", "item", "block", "menus",
           "BooleanProperty", "IntProperty", "BlockEntityDef", "Interaction", "panel_screen", "Sound", "Particles", "ParticleRef", "EntityRef", "Entities", "Entity"]

_J = _java.type
_Identifier = _J("dev.keystone.api.Identifier")
_Registries = _J("dev.keystone.api.registry.Registries")
_ItemDefinition = _J("dev.keystone.api.item.ItemDefinition")
_BlockDefinition = _J("dev.keystone.api.block.BlockDefinition")
_Material = _J("dev.keystone.api.block.BlockDefinition$Material")
_BooleanProperty = _J("dev.keystone.api.block.BooleanProperty")
_IntProperty = _J("dev.keystone.api.block.IntProperty")
_BlockEntityDefinition = _J("dev.keystone.api.block.BlockEntityDefinition")
_Interaction = _J("dev.keystone.api.world.Interaction")
_WorldEvents = _J("dev.keystone.api.event.WorldEvents")
_JFood = _J("dev.keystone.api.item.Food")
_CreativeTabs = _J("dev.keystone.api.item.CreativeTabs")
_JText = _J("dev.keystone.api.text.Text")
_JColor = _J("dev.keystone.api.text.Color")
_ConfigSpec = _J("dev.keystone.api.config.ConfigSpec")
_ConfigScreens = _J("dev.keystone.api.config.ConfigScreens")
_PlayerEvents = _J("dev.keystone.api.event.PlayerEvents")
_LifecycleEvents = _J("dev.keystone.api.event.LifecycleEvents")
_Priority = _J("dev.keystone.api.event.Priority")
_Direction = _J("dev.keystone.api.network.Networking$Direction")
_BlockPos = _J("dev.keystone.api.world.BlockPos")
_MenuDefinition = _J("dev.keystone.api.gui.MenuDefinition")
_MenuHandler = _J("dev.keystone.api.gui.MenuHandler")
_Gui = _J("dev.keystone.api.gui.Gui")
_SimpleScreen = _J("dev.keystone.api.gui.SimpleScreen")
_SoundDefinition = _J("dev.keystone.api.sound.SoundDefinition")
_ParticleDefinition = _J("dev.keystone.api.particle.ParticleDefinition")
_Sound = _J("dev.keystone.api.sound.Sound")
_Particles = _J("dev.keystone.api.particle.Particles")
_MobEffectDefinition = _J("dev.keystone.api.effect.MobEffectDefinition")
_EntityDefinition = _J("dev.keystone.api.entity.EntityDefinition")
_EntityAttributes = _J("dev.keystone.api.entity.EntityAttributes")
_EntityAi = _J("dev.keystone.api.entity.EntityAi")
_EntityCategory = _J("dev.keystone.api.entity.EntityCategory")
_Entities = _J("dev.keystone.api.entity.Entities")
_EntityBehaviours = _J("dev.keystone.api.entity.EntityBehaviours")
_MobModel = _J("dev.keystone.api.entity.MobModel")
_EntityEvents = _J("dev.keystone.api.event.EntityEvents")
_ToolType = _J("dev.keystone.api.item.ToolType")
_ToolTier = _J("dev.keystone.api.item.ToolTier")
_ArmorSlot = _J("dev.keystone.api.item.ArmorSlot")
_ArmorMaterial = _J("dev.keystone.api.item.ArmorMaterial")
_KeyEvents = _J("dev.keystone.api.event.KeyEvents")
_KeyBinding = _J("dev.keystone.api.client.KeyBinding")
_PyPackets = _J("dev.keystone.python.PyPackets")


def _id(value, default_ns="minecraft"):
    """'stone' -> minecraft:stone; accepts Identifier, ItemRef/BlockRef or 'ns:path'."""
    if isinstance(value, (ItemRef, BlockRef, EntityRef)):
        return value._ref.id()
    if not isinstance(value, str):
        return value
    return _Identifier.parse(value if ":" in value else default_ns + ":" + value)


# ---------------------------------------------------------------- text

class Color:
    """Chat colours: Color.GOLD or Color.rgb(0x33AAFF)."""
    WHITE = 0xFFFFFF
    GOLD = 0xFFAA00
    RED = 0xFF5555
    GREEN = 0x55FF55
    AQUA = 0x55FFFF
    YELLOW = 0xFFFF55
    GRAY = 0xAAAAAA

    @staticmethod
    def rgb(value):
        return int(value)


def Text(text, color=None, bold=False, translate=False):
    """Builds a Java Text. color: int 0xRRGGBB (see Color)."""
    t = _JText.translatable(text) if translate else _JText.literal(str(text))
    if color is not None:
        t = t.color(_JColor.rgb(int(color)))
    if bold:
        t = t.bold()
    return t


def _text(msg, color=None):
    if isinstance(msg, str) or color is not None:
        return Text(msg, color)
    return msg


# ---------------------------------------------------------------- items & blocks

def Food(nutrition, saturation, always_edible=False):
    """Food values for items: Food(6, 0.6)."""
    f = _JFood.of(int(nutrition), float(saturation))
    return f.alwaysEdible() if always_edible else f


class tabs:
    """Creative tabs."""
    BUILDING = _CreativeTabs.BUILDING
    FOOD = _CreativeTabs.FOOD
    TOOLS = _CreativeTabs.TOOLS
    COMBAT = _CreativeTabs.COMBAT
    MISC = _CreativeTabs.MISC


class materials:
    """Block materials (sound, tool, map colour)."""
    STONE = "STONE"
    WOOD = "WOOD"
    GLASS = "GLASS"
    METAL = "METAL"
    PLANT = "PLANT"
    SOIL = "SOIL"


class ItemRef:
    """A registered item. Usable once the game has bound registries (i.e. in handlers)."""

    def __init__(self, ref):
        self._ref = ref

    @property
    def id(self):
        return str(self._ref.id())

    @property
    def java(self):
        return self._ref.get()

    def stack(self, count=1):
        return self._ref.get().stack(int(count))

    def __repr__(self):
        return "ItemRef(%s)" % self.id


class BlockRef(ItemRef):
    """A registered block."""

    def default_state(self):
        return self._ref.get().defaultState()

    def __repr__(self):
        return "BlockRef(%s)" % self.id


class _Items:
    def register(self, path, *, food=None, tab=None, max_stack=None, durability=None, tool=None, tier=None, armor=None, material=None):
        """Registers <modid>:<path>. Returns an ItemRef.
        tool: 'sword'|'pickaxe'|'axe'|'shovel'|'hoe' with tier (default iron).
        armor: 'head'|'chest'|'legs'|'feet' with material (default iron)."""
        b = _ItemDefinition.builder()
        if max_stack is not None:
            b = b.maxStack(int(max_stack))
        if food is not None:
            b = b.food(food)
            if tab is None:
                tab = tabs.FOOD
        if durability is not None:
            b = b.durability(int(durability))
        if tool is not None:
            b = b.tool(_ToolType.valueOf(str(tool).upper()), _ToolTier.of(str(tier or "iron")))
            if tab is None:
                tab = tabs.COMBAT if str(tool).lower() == "sword" else tabs.TOOLS
        if armor is not None:
            slot = {"head": "HEAD", "helmet": "HEAD", "chest": "CHEST", "chestplate": "CHEST",
                    "legs": "LEGS", "leggings": "LEGS", "feet": "FEET", "boots": "FEET"}[str(armor).lower()]
            b = b.armor(_ArmorSlot.valueOf(slot), _ArmorMaterial.of(str(material or "iron")))
            if tab is None:
                tab = tabs.COMBAT
        if tab is not None:
            b = b.tab(_id(tab, "keystone"))
        return ItemRef(_Registries.items().register(path, b.build()))

    def get(self, item_id):
        """Any item by id ('minecraft:apple'), or None."""
        o = _Registries.items().get(_id(item_id))
        return o.get() if o.isPresent() else None


class _Blocks:
    def register(self, path, *, material=materials.STONE, strength=None, light=0, item=True, requires_tool=False,
                 properties=None, on_use=None, block_entity=None):
        """Registers <modid>:<path> (and its block item unless item=False). Returns a BlockRef."""
        b = _BlockDefinition.builder().material(_Material.valueOf(str(material).upper())).light(int(light))
        if strength is not None:
            b = b.strength(*[float(x) for x in strength]) if isinstance(strength, (tuple, list)) else b.strength(float(strength))
        if item:
            b = b.withItem()
        if requires_tool:
            b = b.requiresTool()
        if properties:
            for prop in properties:
                b = b.property(prop)
        if on_use is not None:
            def _use(world, pos, state, player, hand, stack):
                r = on_use(World(world), (int(pos.x()), int(pos.y()), int(pos.z())), BlockState(state),
                           Player(player), hand, stack)
                if r is None:
                    return _Interaction.SUCCESS
                return r
            b = b.onUse(_use)
        if block_entity is not None:
            b = b.blockEntity(block_entity)
        return BlockRef(_Registries.blocks().register(path, b.build()))

    def get(self, block_id):
        o = _Registries.blocks().get(_id(block_id))
        return o.get() if o.isPresent() else None


item = _Items()
block = _Blocks()

class MenuRef:
    """A registered container menu type."""

    def __init__(self, ref):
        self._ref = ref

    @property
    def id(self):
        return str(self._ref.id())

    @property
    def java(self):
        return self._ref

    def __repr__(self):
        return "MenuRef(%s)" % self.id


class _Menus:
    def register(self, path, *, slots=1, player_inventory=True, on_open=None, on_close=None):
        """Registers <modid>:<path>. Returns a MenuRef."""
        b = _MenuDefinition.builder().slots(int(slots)).playerInventory(bool(player_inventory))
        if on_open is not None or on_close is not None:
            b = b.handler(_MenuHandler.of(on_open, on_close))
        return MenuRef(_Registries.menus().register(path, b.build()))


menus = _Menus()



class SoundRef:
    def __init__(self, ref):
        self._ref = ref

    @property
    def id(self):
        return str(self._ref.id())

    def __repr__(self):
        return "SoundRef(%s)" % self.id


class EffectRef:
    def __init__(self, ref):
        self._ref = ref

    @property
    def id(self):
        return str(self._ref.id())

    def __repr__(self):
        return "EffectRef(%s)" % self.id


class _Sounds:
    def register(self, path):
        """Registers <modid>:<path>. Wire samples in assets/<mod>/sounds.json."""
        return SoundRef(_Registries.sounds().register(path, _SoundDefinition.of()))


class _Effects:
    def register(self, path, *, color=0xFFFFFF, beneficial=True, on_tick=None):
        """Registers a custom mob effect. on_tick(entity, amplifier) is optional."""
        b = _MobEffectDefinition.builder().color(int(color)).beneficial(bool(beneficial))
        if on_tick is not None:
            cb = on_tick
            b = b.onTick(lambda entity, amplifier: cb(Entity(entity), amplifier))
        return EffectRef(_Registries.effects().register(path, b.build()))


class Sound:
    """Play a registered or vanilla sound."""

    @staticmethod
    def play(target, sound, volume=1.0, pitch=1.0, x=None, y=None, z=None):
        """target is a Player (heard only by them) or a World (x,y,z required)."""
        sid = _id(sound)
        if isinstance(target, Player):
            _Sound.play(target.java, sid, float(volume), float(pitch))
        elif isinstance(target, World):
            _Sound.play(target.java, float(x), float(y), float(z), sid, float(volume), float(pitch))
        else:
            raise TypeError("Sound.play target must be a Player or World")


class ParticleRef:
    def __init__(self, ref):
        self._ref = ref

    @property
    def id(self):
        return str(self._ref.id())

    def __repr__(self):
        return "ParticleRef(%s)" % self.id


class _ParticlesReg:
    def register(self, path):
        """Registers <modid>:<path>. List sprites in assets/<mod>/particles/<path>.json."""
        return ParticleRef(_Registries.particles().register(path, _ParticleDefinition.of()))


class Particles:
    """Spawn vanilla or custom-registered particles."""

    @staticmethod
    def spawn(world, typ, x, y, z, count=8):
        _Particles.spawn(world.java if isinstance(world, World) else world, _id(typ), float(x), float(y), float(z), int(count))


sounds = _Sounds()
effects = _Effects()
particles = _ParticlesReg()

class EntityRef:
    def __init__(self, ref):
        self._ref = ref

    @property
    def id(self):
        return str(self._ref.id())

    def __repr__(self):
        return "EntityRef(%s)" % self.id


class _EntitiesReg:
    def register(self, path, *, kind="mob", width=0.6, height=0.6, category=None,
                 health=None, movement_speed=None, follow_range=None, attack_damage=None, armor=None,
                 ai="peaceful", spawn_egg=None, natural_spawn=None, fire_immune=False,
                 projectile_item=None, on_tick=None, model=None):
        """Registers <modid>:<path>. Mobs may take attributes, AI (including ks.Behaviours /
        ks.Ai custom goals), a spawn egg, a custom ks.MobModel and natural spawning.
        natural_spawn is (weight, min, max) or (weight, min, max, biome, ...). An empty biome
        list means every biome of the category. Projectiles need kind='projectile' and
        projectile_item=... Put the mob texture in assets/<mod>/textures/entity/<path>.png;
        spawn eggs use <path>_spawn_egg."""
        if kind == "projectile":
            b = _EntityDefinition.projectile()
        else:
            b = _EntityDefinition.mob()
        b = b.size(float(width), float(height))
        if category is not None:
            b = b.category(getattr(_EntityCategory, str(category).upper()))
        if any(v is not None for v in (health, movement_speed, follow_range, attack_damage, armor)):
            ab = _EntityAttributes.builder()
            if health is not None:
                ab = ab.health(float(health))
            if movement_speed is not None:
                ab = ab.movementSpeed(float(movement_speed))
            if follow_range is not None:
                ab = ab.followRange(float(follow_range))
            if attack_damage is not None:
                ab = ab.attackDamage(float(attack_damage))
            if armor is not None:
                ab = ab.armor(float(armor))
            b = b.attributes(ab.build())
        if kind != "projectile" and ai is not None:
            b = b.ai(_EntityAi.peaceful() if ai == "peaceful" else ai)
        if model is not None:
            b = b.model(model)
        if spawn_egg is not None:
            b = b.spawnEgg(int(spawn_egg[0]), int(spawn_egg[1]))
        if natural_spawn is not None:
            weight, mn, mx, *biomes = natural_spawn
            if biomes:
                b = b.naturalSpawn(int(weight), int(mn), int(mx), *[_id(x) for x in biomes])
            else:
                b = b.naturalSpawn(int(weight), int(mn), int(mx))
        if fire_immune:
            b = b.fireImmune()
        if projectile_item is not None:
            b = b.projectileItem(_id(projectile_item))
        if on_tick is not None:
            cb = on_tick
            b = b.onTick(lambda entity: cb(Entity(entity)))
        return EntityRef(_Registries.entities().register(path, b.build()))


class Entities:
    """Spawn a registered or vanilla entity on the server."""

    @staticmethod
    def spawn(world, typ, x, y, z):
        w = world.java if isinstance(world, World) else world
        spawned = _Entities.spawn(w, _id(typ), float(x), float(y), float(z))
        return Entity(spawned) if spawned is not None else None

    @staticmethod
    def shoot(player, typ, speed=1.5):
        """Throw typ from the player's look direction. Server-side only."""
        p = player.java if hasattr(player, "java") else player
        spawned = _Entities.shoot(p, _id(typ), float(speed))
        return Entity(spawned) if spawned is not None else None


class Behaviours:
    """Custom AI behaviours for ks.Ai.builder().custom(...)."""

    @staticmethod
    def ticking(fn):
        return _EntityBehaviours.ticking(lambda e: fn(Entity(e)))

    @staticmethod
    def of(can_start=None, can_continue=None, start=None, stop=None, tick=None):
        def pred(fn, default):
            return (lambda e: bool(fn(Entity(e)))) if fn is not None else (lambda e: default)
        def cons(fn):
            return (lambda e: fn(Entity(e))) if fn is not None else (lambda e: None)
        return _EntityBehaviours.of(pred(can_start, True), pred(can_continue, True), cons(start), cons(stop), cons(tick))


class Ai:
    """Built-in and custom mob AI. Pass the built object as ai= to entities.register."""

    @staticmethod
    def peaceful():
        return _EntityAi.peaceful()

    @staticmethod
    def builder():
        return _EntityAi.builder()


class MobModel:
    """Box-and-pivot model for a custom mob. Texture is still assets/<mod>/textures/entity/<path>.png."""
    Swing = _MobModel.Swing

    @staticmethod
    def mite():
        return _MobModel.mite()

    @staticmethod
    def builder():
        return _MobModel.builder()


entities = _EntitiesReg()



def panel_screen(title, *lines):
    """A simple centred text panel; a click closes it. title/lines may be str or Text."""
    jlines = [_text(line) for line in lines]
    return _SimpleScreen.panel(_text(title), *jlines)


def _jint(v):
    """Python int to signed Java int (ARGB literals like 0x80101018 overflow otherwise)."""
    v = int(v) & 0xFFFFFFFF
    return v - 0x100000000 if v >= 0x80000000 else v


class _HudCtx:
    def __init__(self, j):
        self.java = j

    width = property(lambda self: int(self.java.width()))
    height = property(lambda self: int(self.java.height()))

    def fill(self, x1, y1, x2, y2, argb):
        self.java.fill(_jint(x1), _jint(y1), _jint(x2), _jint(y2), _jint(argb))

    def text(self, x, y, message, color=None):
        if color is None:
            self.java.text(int(x), int(y), _text(message))
        else:
            self.java.text(_jint(x), _jint(y), _text(message), _jint(color if color > 0xFFFFFF else (0xFF000000 | int(color))))





class BooleanProperty:
    """A boolean block-state property, e.g. BooleanProperty.of('lit')."""
    @staticmethod
    def of(name):
        return _BooleanProperty.of(str(name))


class IntProperty:
    """An integer block-state property (inclusive range)."""
    @staticmethod
    def of(name, minimum, maximum):
        return _IntProperty.of(str(name), int(minimum), int(maximum))


class BlockEntityDef:
    """Block-entity definition. Pass ticking=fn to run fn(block_entity) each tick."""
    def __new__(cls, ticking=None):
        b = _BlockEntityDefinition.builder()
        if ticking is not None:
            b = b.ticking(ticking)
        return b.build()


class Interaction:
    """Return values for block on_use handlers."""
    PASS = _Interaction.PASS
    SUCCESS = _Interaction.SUCCESS
    FAIL = _Interaction.FAIL
    CONSUME = _Interaction.CONSUME


# ---------------------------------------------------------------- game objects

class BlockState:
    def __init__(self, j):
        self.java = j

    @property
    def id(self):
        return str(self.java.block().id())

    @property
    def is_air(self):
        return bool(self.java.isAir())

    def is_(self, block_id):
        return bool(self.java.block().id().equals(_id(block_id)))

    def get(self, property):
        """Value of a BooleanProperty / IntProperty on this state."""
        return self.java.get(property)

    def with_(self, property, value):
        """A copy of this state with the property changed."""
        return BlockState(getattr(self.java, 'with')(property, value))

    def has(self, property):
        return bool(self.java.has(property))

    def __repr__(self):
        return "BlockState(%s)" % self.id


class Data:
    """Persistent key-value store on a world, player, entity or block entity."""

    def __init__(self, j):
        self.java = j

    def get_int(self, key, default=0):
        return int(self.java.getInt(str(key), int(default)))

    def put_int(self, key, value):
        self.java.putInt(str(key), int(value))

    def get_str(self, key, default=""):
        return str(self.java.getString(str(key), str(default)))

    def put_str(self, key, value):
        self.java.putString(str(key), str(value))

    def get_bool(self, key, default=False):
        return bool(self.java.getBoolean(str(key), bool(default)))

    def put_bool(self, key, value):
        self.java.putBoolean(str(key), bool(value))

    def contains(self, key):
        return bool(self.java.contains(str(key)))

    def remove(self, key):
        self.java.remove(str(key))

    def clear(self):
        self.java.clear()

    def __repr__(self):
        return "Data()"


class Entity:
    def __init__(self, j):
        self.java = j

    uuid = property(lambda self: str(self.java.uuid()))
    x = property(lambda self: float(self.java.x()))
    y = property(lambda self: float(self.java.y()))
    z = property(lambda self: float(self.java.z()))
    type_id = property(lambda self: str(self.java.typeId()))
    yaw = property(lambda self: float(self.java.yaw()))
    pitch = property(lambda self: float(self.java.pitch()))

    def push(self, x, y, z):
        self.java.push(float(x), float(y), float(z))

    @property
    def world(self):
        w = self.java.world()
        return World(w) if w is not None else None

    @property
    def health(self):
        if hasattr(self.java, "health"):
            return float(self.java.health())
        return None

    def discard(self):
        self.java.discard()

    @property
    def data(self):
        d = self.java.data()
        return Data(d) if d is not None else None

    def __repr__(self):
        return "Entity(%s)" % self.type_id


class World:
    def __init__(self, j):
        self.java = j

    @property
    def dimension(self):
        return str(self.java.dimension())

    @property
    def is_client(self):
        return bool(self.java.isClient())

    @property
    def time(self):
        return int(self.java.time())

    def block_at(self, x, y, z):
        return BlockState(self.java.getBlock(_BlockPos(int(x), int(y), int(z))))

    def set_block(self, x, y, z, block_id):
        """Places a block's default state; block_id: 'minecraft:stone' or a BlockRef."""
        st = block_id.default_state() if isinstance(block_id, BlockRef) else _Registries.blocks().get(_id(block_id)).get().defaultState()
        return bool(self.java.setBlock(_BlockPos(int(x), int(y), int(z)), st))

    def set_state(self, pos, state):
        """Places a BlockState. pos is (x,y,z) or a Java BlockPos."""
        if isinstance(pos, (tuple, list)):
            bp = _BlockPos(int(pos[0]), int(pos[1]), int(pos[2]))
        else:
            bp = pos
        st = state.java if isinstance(state, BlockState) else state
        return bool(self.java.setBlock(bp, st))

    def block_entity_at(self, x, y, z):
        """The Keystone block entity at the position, or None."""
        be = self.java.getBlockEntity(_BlockPos(int(x), int(y), int(z)))
        return be

    def play_sound(self, sound, x, y, z, volume=1.0, pitch=1.0):
        Sound.play(self, sound, volume, pitch, x, y, z)

    def spawn_particles(self, typ, x, y, z, count=8):
        Particles.spawn(self, typ, x, y, z, count)

    def spawn_entity(self, typ, x, y, z):
        """Spawn a registered or vanilla entity. Server-side only."""
        return Entities.spawn(self, typ, x, y, z)

    @property
    def data(self):
        """Persistent per-dimension data (saved with the world, synced to clients)."""
        d = self.java.data()
        return Data(d) if d is not None else None


class Player:
    def __init__(self, j):
        self.java = j

    name = property(lambda self: str(self.java.name()))
    uuid = property(lambda self: str(self.java.uuid()))
    x = property(lambda self: float(self.java.x()))
    y = property(lambda self: float(self.java.y()))
    z = property(lambda self: float(self.java.z()))
    world = property(lambda self: World(self.java.world()))
    health = property(lambda self: float(self.java.health()))
    max_health = property(lambda self: float(self.java.maxHealth()))

    @property
    def pos(self):
        return (self.x, self.y, self.z)

    def send(self, message, color=None):
        """Chat message: a str (optionally coloured) or a Text."""
        self.java.sendMessage(_text(message, color))

    @property
    def data(self):
        d = self.java.data()
        return Data(d) if d is not None else None

    def give(self, what, count=1):
        """what: ItemRef, 'namespace:item' or a Java ItemStack."""
        if isinstance(what, ItemRef):
            stack = what.stack(count)
        elif isinstance(what, str):
            stack = item.get(what).stack(int(count))
        else:
            stack = what
        self.java.give(stack)

    sneaking = property(lambda self: bool(self.java.sneaking()))

    def open_menu(self, menu, title, pos=None):
        """Open a registered container menu. pos is (x, y, z), a BlockPos, or omitted."""
        ref = menu.java if isinstance(menu, MenuRef) else menu
        if pos is None:
            self.java.openMenu(ref, _text(title))
            return
        if isinstance(pos, (tuple, list)):
            bp = _BlockPos(int(pos[0]), int(pos[1]), int(pos[2]))
        elif hasattr(pos, 'x') and not hasattr(pos, 'getX'):
            bp = _BlockPos(int(pos.x()), int(pos.y()), int(pos.z())) if callable(getattr(pos, 'x', None)) else _BlockPos(int(pos.x), int(pos.y), int(pos.z))
        else:
            bp = pos
        self.java.openMenu(ref, _text(title), bp)

    def open_screen(self, screen_id, title):
        """Ask this player's client to open a registered simple screen."""
        self.java.openSimpleScreen(_id(screen_id), _text(title))

    def play_sound(self, sound, volume=1.0, pitch=1.0):
        """Play a sound only this player can hear."""
        Sound.play(self, sound, volume, pitch)

    def add_effect(self, effect, duration_ticks, amplifier=0):
        """Apply a mob effect (vanilla or registered). amplifier 0 = level I."""
        self.java.addEffect(_id(effect), int(duration_ticks), int(amplifier))

    def has_effect(self, effect):
        return bool(self.java.hasEffect(_id(effect)))

    def __eq__(self, other):
        return isinstance(other, Player) and self.uuid == other.uuid

    def __hash__(self):
        return hash(self.uuid)

    def __repr__(self):
        return "Player(%s)" % self.name


def _player(j):
    return None if j is None else Player(j)


class CommandSource:
    def __init__(self, j):
        self.java = j

    @property
    def player(self):
        """The player who ran it, or None for the console."""
        return _player(self.java.player())

    def reply(self, message, color=None):
        self.java.reply(_text(message, color))

    def has_permission(self, level):
        return bool(self.java.hasPermission(int(level)))


# ---------------------------------------------------------------- events

class _Event:
    def __init__(self, j):
        self.java = j


class BlockBreakEvent(_Event):
    player = property(lambda self: Player(self.java.player()))
    world = property(lambda self: World(self.java.world()))
    health = property(lambda self: float(self.java.health()))
    max_health = property(lambda self: float(self.java.maxHealth()))
    state = property(lambda self: BlockState(self.java.state()))

    @property
    def pos(self):
        p = self.java.pos()
        return (int(p.x()), int(p.y()), int(p.z()))

    @property
    def cancelled(self):
        return bool(self.java.isCancelled())

    def cancel(self):
        self.java.setCancelled(True)


class JoinEvent(_Event):
    player = property(lambda self: Player(self.java.player()))


class ServerTickEvent(_Event):
    tick = property(lambda self: int(self.java.tick()))


class ServerStartedEvent(_Event):
    pass


class ClientTickEvent(_Event):
    tick = property(lambda self: int(self.java.tick()))


class _Cancellable(_Event):
    @property
    def cancelled(self):
        return bool(self.java.isCancelled())

    def cancel(self):
        self.java.setCancelled(True)


class UseItemEvent(_Cancellable):
    player = property(lambda self: Player(self.java.player()))
    world = property(lambda self: World(self.java.world()))
    stack = property(lambda self: self.java.stack())
    hand = property(lambda self: self.java.hand())


class BlockInteractEvent(_Cancellable):
    player = property(lambda self: Player(self.java.player()))
    world = property(lambda self: World(self.java.world()))
    state = property(lambda self: BlockState(self.java.state()))
    stack = property(lambda self: self.java.stack())
    hand = property(lambda self: self.java.hand())

    @property
    def pos(self):
        p = self.java.pos()
        return (int(p.x()), int(p.y()), int(p.z()))


class EntityInteractEvent(_Cancellable):
    player = property(lambda self: Player(self.java.player()))
    world = property(lambda self: World(self.java.world()))
    target = property(lambda self: Entity(self.java.target()) if self.java.target() is not None else None)
    stack = property(lambda self: self.java.stack())
    hand = property(lambda self: self.java.hand())


class DamageEvent(_Cancellable):
    entity = property(lambda self: Entity(self.java.entity()) if self.java.entity() is not None else None)
    source = property(lambda self: self.java.source())
    amount = property(lambda self: float(self.java.amount()))

    def set_amount(self, value):
        self.java.setAmount(float(value))


class DeathEvent(_Event):
    entity = property(lambda self: Entity(self.java.entity()) if self.java.entity() is not None else None)
    source = property(lambda self: self.java.source())


class ChatEvent(_Cancellable):
    player = property(lambda self: Player(self.java.player()))
    message = property(lambda self: str(self.java.message()))

    def set_message(self, value):
        self.java.setMessage(str(value))


class CraftEvent(_Event):
    player = property(lambda self: Player(self.java.player()))
    result = property(lambda self: self.java.result())


class ChunkLoadEvent(_Event):
    world = property(lambda self: World(self.java.world()))
    chunk_x = property(lambda self: int(self.java.chunkX()))
    chunk_z = property(lambda self: int(self.java.chunkZ()))


class _EventType:
    def __init__(self, key, wrapper, name):
        self.key, self.wrapper, self.name = key, wrapper, name

    def __repr__(self):
        return "events." + self.name


class EntitySpawnEvent(_Event):
    world = property(lambda self: World(self.java.world()))
    entity = property(lambda self: Entity(self.java.entity()))


class KeyInputEvent(_Event):
    key = property(lambda self: str(self.java.key()))
    key_code = property(lambda self: int(self.java.keyCode()))
    pressed = property(lambda self: bool(self.java.pressed()))
    released = property(lambda self: bool(self.java.released()))
    repeat = property(lambda self: bool(self.java.repeat()))
    shift = property(lambda self: bool(self.java.shift()))
    ctrl = property(lambda self: bool(self.java.ctrl()))
    alt = property(lambda self: bool(self.java.alt()))


class events:
    """Event types for @mod.on(...)."""
    BLOCK_BREAK = _EventType(_PlayerEvents.BLOCK_BREAK, BlockBreakEvent, "BLOCK_BREAK")
    PLAYER_JOIN = _EventType(_PlayerEvents.JOIN, JoinEvent, "PLAYER_JOIN")
    PLAYER_LEAVE = _EventType(_PlayerEvents.LEAVE, JoinEvent, "PLAYER_LEAVE")
    SERVER_TICK = _EventType(_LifecycleEvents.SERVER_TICK, ServerTickEvent, "SERVER_TICK")
    SERVER_STARTED = _EventType(_LifecycleEvents.SERVER_STARTED, ServerStartedEvent, "SERVER_STARTED")
    CLIENT_TICK = _EventType(_LifecycleEvents.CLIENT_TICK, ClientTickEvent, "CLIENT_TICK")
    USE_ITEM = _EventType(_PlayerEvents.USE_ITEM, UseItemEvent, "USE_ITEM")
    BLOCK_INTERACT = _EventType(_PlayerEvents.BLOCK_INTERACT, BlockInteractEvent, "BLOCK_INTERACT")
    ENTITY_INTERACT = _EventType(_PlayerEvents.ENTITY_INTERACT, EntityInteractEvent, "ENTITY_INTERACT")
    DAMAGE = _EventType(_PlayerEvents.DAMAGE, DamageEvent, "DAMAGE")
    DEATH = _EventType(_PlayerEvents.DEATH, DeathEvent, "DEATH")
    CHAT = _EventType(_PlayerEvents.CHAT, ChatEvent, "CHAT")
    CRAFT = _EventType(_PlayerEvents.CRAFT, CraftEvent, "CRAFT")
    CHUNK_LOAD = _EventType(_WorldEvents.CHUNK_LOAD, ChunkLoadEvent, "CHUNK_LOAD")
    CHUNK_UNLOAD = _EventType(_WorldEvents.CHUNK_UNLOAD, ChunkLoadEvent, "CHUNK_UNLOAD")
    KEY = _EventType(_KeyEvents.KEY, KeyInputEvent, "KEY")
    ENTITY_SPAWN = _EventType(_EntityEvents.SPAWN, EntitySpawnEvent, "ENTITY_SPAWN")


# ---------------------------------------------------------------- config

class _Key:
    def __init__(self, default, comment):
        self.default, self.comment = default, comment


class Bool(_Key):
    def __init__(self, default, comment=""):
        super().__init__(bool(default), comment)


class Int(_Key):
    def __init__(self, default, min=-2147483648, max=2147483647, comment=""):
        super().__init__(int(default), comment)
        self.min, self.max = int(min), int(max)


class Str(_Key):
    def __init__(self, default, comment=""):
        super().__init__(str(default), comment)


class Config:
    """config/<modid>.toml. Read values as attributes or items: cfg.pies, cfg['pies']."""

    def __init__(self, jctx, keys, sync_to_clients=False):
        spec = _ConfigSpec()
        self._keys = {}
        for name, k in keys.items():
            if isinstance(k, Bool):
                self._keys[name] = (spec.bool(name, k.default, k.comment), bool)
            elif isinstance(k, Int):
                self._keys[name] = (spec.integer(name, k.default, k.min, k.max, k.comment), int)
            elif isinstance(k, Str):
                self._keys[name] = (spec.string(name, k.default, k.comment), str)
            else:
                raise TypeError("config key %r must be keystone.Bool, Int or Str" % name)
        if sync_to_clients:
            spec.syncToClients()
        object.__setattr__(self, "_java", jctx.config(spec))

    def __getitem__(self, name):
        key, conv = self._keys[name]
        return conv(self._java.get(key))

    def __setitem__(self, name, value):
        key, conv = self._keys[name]
        self._java.set(key, conv(value))

    def __getattr__(self, name):
        if name.startswith("_"):
            raise AttributeError(name)
        try:
            return self[name]
        except KeyError:
            raise AttributeError(name) from None

    def __setattr__(self, name, value):
        if name.startswith("_"):
            object.__setattr__(self, name, value)
        else:
            self[name] = value


# ---------------------------------------------------------------- networking

class Channel:
    """A packet channel carrying JSON-compatible data (dicts, lists, str, numbers, bools).
    Create it on both sides with mod.channel(); add the receiving side's handler with @channel.receiver."""

    def __init__(self, mod, name, to):
        if to not in ("client", "server"):
            raise ValueError("to must be 'client' or 'server'")
        self._mod, self.name, self.to = mod, name, to
        self._type = _PyPackets.type(mod.id + ":" + name)
        self._receiver = None
        direction = _Direction.TO_CLIENT if to == "client" else _Direction.TO_SERVER
        mod.java.network().register(name, self._type, direction, _PyPackets.codec(self._type),
                                    mod._guard("packet handler for %s" % name, self._dispatch))

    def _dispatch(self, pkt, player):
        if self._receiver is not None:
            self._receiver(_json.loads(str(pkt.json)), _player(player))

    def receiver(self, fn):
        """Decorator: fn(data, player) runs on the receiving side's game thread
        (player = the sender on the server, the local player on the client)."""
        self._receiver = fn
        return fn

    def _packet(self, data):
        return _PyPackets.create(self._type, _json.dumps(data))

    def send(self, player, data):
        """Server -> one client (channels with to='client')."""
        self._mod.java.network().sendTo(player.java if isinstance(player, Player) else player, self._packet(data))

    def send_to_server(self, data):
        """Client -> server (channels with to='server')."""
        self._mod.java.network().sendToServer(self._packet(data))


# ---------------------------------------------------------------- the mod

class _Log:
    def __init__(self, j):
        self.java = j

    def info(self, msg, *args):
        self.java.info(str(msg) % args if args else str(msg))

    def warn(self, msg, *args):
        self.java.warn(str(msg) % args if args else str(msg))

    def error(self, msg, *args):
        self.java.error(str(msg) % args if args else str(msg))

    def debug(self, msg, *args):
        self.java.debug(str(msg) % args if args else str(msg))


class Mod:
    """Passed to your entrypoint function: everything scoped to your mod."""

    items = item
    blocks = block
    menus = menus
    sounds = sounds
    effects = effects
    particles = particles
    entities = entities

    def __init__(self, jctx, mod_id):
        self.java = jctx
        self.id = mod_id
        self.log = _Log(jctx.logger())

    name = property(lambda self: str(self.java.info().name()))
    version = property(lambda self: str(self.java.info().version()))
    game_version = property(lambda self: str(self.java.features().gameVersion()))

    @property
    def side(self):
        """'client' (game client, may host a world) or 'server' (dedicated server)."""
        return str(self.java.side()).lower()

    @property
    def is_client(self):
        return self.side == "client"

    def ident(self, path):
        """'<modid>:<path>'"""
        return self.id + ":" + path

    def _guard(self, what, fn, on_error=None):
        def call(*args):
            try:
                return fn(*args)
            except Exception:
                self.log.error("Python error in %s of mod %s:\n%s", what, self.id, _traceback.format_exc())
                return on_error
        call.__name__ = getattr(fn, "__name__", "handler")
        return call

    def on(self, event, priority="normal", receive_cancelled=False):
        """Decorator: @mod.on(keystone.events.BLOCK_BREAK) def handler(event): ..."""
        def deco(fn):
            safe = self._guard("event handler %s for %s" % (fn.__name__, event), lambda j: fn(event.wrapper(j)))
            self.java.events().on(event.key, _Priority.valueOf(priority.upper()), bool(receive_cancelled), safe)
            return fn
        return deco

    def command(self, name):
        """Decorator: @mod.command("hello") def hello(source, args): ... (return an int or None)."""
        def deco(fn):
            def run(jsource, jargs):
                src = CommandSource(jsource)
                try:
                    r = fn(src, [str(a) for a in jargs])
                    return 1 if r is None else int(r)
                except Exception as e:
                    self.log.error("Python error in /%s of mod %s:\n%s", name, self.id, _traceback.format_exc())
                    src.reply("/%s failed: %s: %s" % (name, type(e).__name__, e), Color.RED)
                    return 0
            self.java.commands().register(name, run)
            return fn
        return deco

    def config(self, sync_to_clients=False, **keys):
        """cfg = mod.config(pies=keystone.Int(1, 1, 64, "Pies per /cmd"), chat=keystone.Bool(True), sync_to_clients=True)"""
        return Config(self.java, keys, sync_to_clients=sync_to_clients)

    def open_config(self, player):
        """Open this mod's in-game config screen for the player."""
        _ConfigScreens.open(player.java if isinstance(player, Player) else player, self.id)

    def hud(self, fn=None):
        """Decorator or call: @mod.hud def draw(ctx): ctx.text(8, 8, 'Hi')."""
        def deco(f):
            safe = self._guard("HUD overlay", lambda ctx: f(_HudCtx(ctx)))
            _Gui.hud(safe)
            return f
        return deco if fn is None else deco(fn)

    def keybind(self, path, key="G", category=None):
        """Decorator: @mod.keybind('chime', key='G') def on_press(): ... (client only)."""
        def deco(fn):
            safe = self._guard("key binding " + path, lambda: fn())
            _KeyBinding.register(_Identifier.of(self.id, path), str(key), category or self.id, safe)
            return fn
        return deco

    def screen(self, path):
        """Decorator: @mod.screen('info') def factory(title): return ks.panel_screen(title, 'Hi')."""
        def deco(factory):
            def java_factory(title):
                return factory(title)
            _Gui.registerScreen(_Identifier.of(self.id, path), self._guard("simple screen " + path, java_factory))
            return factory
        return deco

    def channel(self, name, to):
        """Declares a packet channel (call it on both sides, e.g. in the main entrypoint);
        to='client' or 'server'. Returns a Channel: .send(player, data), .send_to_server(data), @.receiver."""
        return Channel(self, name, to)

    def __repr__(self):
        return "Mod(%s)" % self.id
