"""Client entrypoint: runs only in the game client, after main.init."""
import keystone as ks

from . import main

last_status = None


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

    mod.log.info("Starloom (Python) client ready")
