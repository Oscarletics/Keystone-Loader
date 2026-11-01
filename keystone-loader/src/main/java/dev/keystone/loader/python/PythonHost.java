package dev.keystone.loader.python;

import dev.keystone.api.ModContext;

import java.io.File;

/** Implemented by the keystone-python bridge, which is loaded in its own class loader with GraalPy. */
public interface PythonHost {
    /**
     * Imports the module and calls the function named by a {@code py:} entrypoint.
     * @param modId mod id
     * @param modJar the mod's jar (its {@code python/} folder holds the sources)
     * @param entry entrypoint without the {@code py:} prefix, e.g. {@code pythonberries.main:init}
     * @param ctx the mod's context, passed to the function
     * @throws Exception on Python errors ({@code PythonError} carries the traceback)
     */
    void run(String modId, File modJar, String entry, ModContext ctx) throws Exception;

    /**
     * Evaluates a Python expression in the shared context (tests and debugging).
     * @param expression Python expression
     * @return {@code str()} of the result
     */
    String eval(String expression);

    /** @return e.g. "GraalPy 24.2.2 (Python 3.11.7)" */
    String describe();
}
