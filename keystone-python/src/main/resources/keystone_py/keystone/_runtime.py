"""Called by the Java bridge (GraalPyHost). Not part of the mod API."""
import importlib
import sys
import traceback

_mods = {}


def _format(mod_id, src_dir, exc):
    tb_obj = exc.__traceback__.tb_next or exc.__traceback__  # drop run_entry's own frame
    tb = "".join(traceback.format_exception(type(exc), exc, tb_obj))
    tb = tb.replace(src_dir.rstrip("/\\") + "/", mod_id + ".jar!/python/").replace(src_dir.rstrip("/\\") + "\\", mod_id + ".jar!/python/")
    where = ""
    for frame in reversed(traceback.extract_tb(tb_obj)):
        if frame.filename.startswith(src_dir):
            where = " (at %s:%d)" % (frame.filename[len(src_dir):].lstrip("/\\").replace("\\", "/"), frame.lineno)
            break
    summary = "".join(traceback.format_exception_only(type(exc), exc)).strip().splitlines()[-1] + where
    return summary, tb


def run_entry(mod_id, src_dir, entry, jctx):
    """Imports module:function from the mod's python/ folder and calls it with a keystone.Mod.
    Returns None, or [summary, traceback] if it raised."""
    from keystone import Mod
    try:
        if src_dir not in sys.path:
            sys.path.append(src_dir)
        module, func = entry.split(":")
        fn = getattr(importlib.import_module(module), func)
        mod = Mod(jctx, mod_id)
        _mods[mod_id] = mod
        fn(mod)
        return None
    except BaseException as e:  # report everything, including SystemExit
        return list(_format(mod_id, src_dir, e))
