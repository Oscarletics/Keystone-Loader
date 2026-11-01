import keystone as ks


def ok(mod):
    mod.log.info("hello from %s", mod.id)
    assert ks.Text("x", ks.Color.GOLD).plain() == "x"
    assert ks.Food(6, 0.6).nutrition() == 6


def broken(mod):
    helper()


def helper():
    return undefined_name
