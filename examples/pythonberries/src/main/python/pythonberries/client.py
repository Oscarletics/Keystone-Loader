"""Client entrypoint: runs only in the game client, after main.init."""
import keystone as ks

from . import main

last_status = None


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

    mod.log.info("Python Berries client ready")
