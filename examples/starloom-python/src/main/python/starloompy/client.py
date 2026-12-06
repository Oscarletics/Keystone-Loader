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
        player.send("[Starloom (Python)] %s" % data["msg"], ks.Color.AQUA)

    @mod.screen("notes")
    def notes(title):
        return ks.panel_screen(
            title,
            "Feed a Star Shard to the loom to keep it weaving.",
            "Sneak-use the loom to toggle its glow. Press K to weave.",
        )

    @mod.keybind("weave", key="K")
    def on_weave():
        main.stats["key_presses"] = main.stats.get("key_presses", 0) + 1

    @mod.hud
    def hud(ctx):
        main.stats["hud_frames"] = main.stats.get("hud_frames", 0) + 1
        ctx.fill(4, 66, 150, 84, 0x80101828)
        ctx.text(8, 70, "Starloom (Python)", ks.Color.AQUA)

    # Rendering: a turning shard and label over the loom, a name tag over mites, a glowing needle with Star Edge,
    # a cool tint on the circlet and a shimmer across the ore.
    @mod.render.block_entity("starloompy:star_loom")
    def draw_loom(be, ctx):
        render_stats["ber"] += 1
        spin = (ctx.game_time % 120 + ctx.partial_tick) * 3
        ctx.push().translate(0.5, 1.25, 0.5).rotate_y(spin).item("starloompy:star_shard").pop()
        ctx.push().translate(0.5, 1.7, 0.5).text("Starloom (Python)", 0xFF7CE8E0).pop()

    @mod.render.entity("starloompy:star_mite")
    def draw_mite(entity, ctx):
        render_stats["entity"] += 1
        ctx.push().translate(0, 0.85, 0).text("Star Mite (Python)", 0xFFB4F0FF).pop()

    @mod.render.item_property("woven")
    def woven(stack, holder):
        render_stats["property"] += 1
        return 1.0 if ks.Enchantments.level(stack, "starloompy:star_edge") > 0 else 0.0

    @mod.render.item_tint("starloompy:star_circlet")
    def circlet_tint(stack, layer):
        render_stats["tint"] += 1
        return 0xB8FFF0

    @mod.render.block_tint("starloompy:star_ore")
    def ore_tint(state, pos):
        render_stats["block_tint"] += 1
        return 0x7CE8E0 if pos is None else 0x70D0E0 + (pos[1] & 15) * 0x000500

    mod.render.block_layer("starloompy:star_loom", "cutout")

    mod.log.info("Starloom (Python) client ready")
