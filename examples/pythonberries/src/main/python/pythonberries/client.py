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

    mod.log.info("Python Berries client ready")
