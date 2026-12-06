package dev.keystone.api.gui;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MenuDefinitionTest {
    @Test void defaultsAndAccessors() {
        MenuDefinition d = MenuDefinition.builder().build();
        assertEquals(1, d.containerSlots());
        assertTrue(d.playerInventory());
        assertSame(MenuHandler.NONE, d.handler());
    }

    @Test void slotsAndInventory() {
        MenuDefinition d = MenuDefinition.builder().slots(9).playerInventory(false).build();
        assertEquals(9, d.containerSlots());
        assertFalse(d.playerInventory());
    }

    @Test void rejectsOutOfRangeSlots() {
        assertThrows(IllegalArgumentException.class, () -> MenuDefinition.builder().slots(0));
        assertThrows(IllegalArgumentException.class, () -> MenuDefinition.builder().slots(55));
        assertDoesNotThrow(() -> MenuDefinition.builder().slots(1).slots(54).build());
    }

    @Test void handlerCallbacks() {
        AtomicInteger opened = new AtomicInteger();
        AtomicInteger closed = new AtomicInteger();
        MenuHandler h = MenuHandler.of(m -> opened.incrementAndGet(), m -> closed.incrementAndGet());
        MenuDefinition d = MenuDefinition.builder().handler(h).build();
        d.handler().opened(null);
        d.handler().closed(null);
        assertEquals(1, opened.get());
        assertEquals(1, closed.get());
    }

    @Test void panelScreenDrawsAndCloses() {
        SimpleScreen s = SimpleScreen.panel(dev.keystone.api.text.Text.literal("Hello"), dev.keystone.api.text.Text.literal("Line"));
        assertEquals("Hello", s.title().plain());
        FakeCtx ctx = new FakeCtx();
        s.render(ctx);
        assertTrue(ctx.fills > 0);
        assertTrue(ctx.texts > 0);
        assertTrue(s.mouseClicked(ctx, 0, 0, 0));
        assertTrue(ctx.closed);
    }

    private static final class FakeCtx implements ScreenContext {
        int fills, texts;
        boolean closed;
        public int width() { return 400; }
        public int height() { return 240; }
        public int mouseX() { return 0; }
        public int mouseY() { return 0; }
        public void fill(int x1, int y1, int x2, int y2, int argb) { fills++; }
        public void text(int x, int y, dev.keystone.api.text.Text text) { texts++; }
        public void text(int x, int y, dev.keystone.api.text.Text text, int argb) { texts++; }
        public void centeredText(int x, int y, dev.keystone.api.text.Text text) { texts++; }
        public void centeredText(int x, int y, dev.keystone.api.text.Text text, int argb) { texts++; }
        public void close() { closed = true; }
    }
}
