"""Client entrypoint: runs only in the game client, after main.init."""
import keystone as ks

from . import main

last_status = None
# How often each rendering hook ran; the client smoke test checks every count is above zero.
render_stats = {"ber": 0, "entity": 0, "property": 0, "tint": 0, "block_tint": 0}


def init(mod: ks.Mod):
    @main.status.receiver
    def got_status(data, player):
        global last_status
        last_status = data
        player.send("[Python Berries] server says: %s (%d pies)" % (data["msg"], data["pies"]), ks.Color.AQUA)

    @mod.screen("info")
    def info(title):
        return ks.panel_screen(title, "The Python Jar stores one stack.", "Sneak-use the jar to toggle its light.")

    @mod.keybind("hiss", key="H")
    def on_hiss():
        main.stats["key_presses"] = main.stats.get("key_presses", 0) + 1

    @mod.hud
    def hud(ctx):
        ctx.fill(4, 24, 130, 42, 0x80101018)
        ctx.text(8, 28, "Python Berries", ks.Color.AQUA)

    @mod.render.block_entity("pythonberries:python_jar")
    def draw_jar(be, ctx):
        render_stats["ber"] += 1
        spin = (ctx.game_time % 360 + ctx.partial_tick) * 4
        ctx.push().translate(0.5, 0.45, 0.5).rotate_y(spin).item("pythonberries:python_pie").pop()
        ctx.push().translate(0.5, 1.25, 0.5).text("Python Jar", 0xFF2EC4B6).pop()

    @mod.render.entity("pythonberries:python_mite")
    def draw_mite(entity, ctx):
        render_stats["entity"] += 1
        ctx.push().translate(0, 0.9, 0).text("Python Mite", 0xFF7CFFB2).pop()

    @mod.render.item_property("venomous")
    def venomous(stack, holder):
        render_stats["property"] += 1
        return 1.0 if ks.Enchantments.level(stack, "pythonberries:venom_bite") > 0 else 0.0

    @mod.render.item_tint("pythonberries:python_hood")
    def hood_tint(stack, layer):
        render_stats["tint"] += 1
        return 0x7CFFB2

    @mod.render.block_tint("pythonberries:python_ore")
    def ore_tint(state, pos):
        render_stats["block_tint"] += 1
        return 0x2EC4B6 if pos is None else 0x2EC4B6 + (pos[1] & 15) * 0x000400

    mod.render.block_layer("pythonberries:python_jar", "cutout")

    mod.log.info("Python Berries client ready")
