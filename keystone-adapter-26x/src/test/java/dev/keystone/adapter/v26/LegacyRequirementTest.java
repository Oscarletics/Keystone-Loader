package dev.keystone.adapter.v26;

import dev.keystone.compat.LegacyRequirement;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class LegacyRequirementTest {
    @Test void unknownSourceIsDenied() {
        LegacyRequirement req = new LegacyRequirement(source -> true);
        assertFalse(req.test(new Object()));
        assertFalse(req.test(null));
    }

    @Test void rememberedSourceIsDelegated() {
        AtomicReference<Object> seen = new AtomicReference<>();
        Object stack = new Object();
        LegacyRequirement req = new LegacyRequirement(source -> { seen.set(source); return source == stack; });
        Object context = new Object();
        assertFalse(req.test(context));
        LegacyRequirement.remember(context, stack);
        assertTrue(req.test(context));
        assertSame(stack, seen.get());
    }

    @Test void predicateExceptionIsDenied() {
        LegacyRequirement req = new LegacyRequirement(source -> { throw new IllegalStateException("nope"); });
        Object context = new Object();
        LegacyRequirement.remember(context, new Object());
        assertFalse(req.test(context));
    }

    @Test void unrelatedEntityIsDenied() {
        Object entity = new Object() {
            @SuppressWarnings("unused") public Object createCommandSourceStack() { return new Object(); }
        };
        Object context = new Object() {
            @SuppressWarnings("unused") public Object entity() { return entity; }
        };
        LegacyRequirement req = new LegacyRequirement(source -> true);
        assertFalse(req.test(context));
    }
}
