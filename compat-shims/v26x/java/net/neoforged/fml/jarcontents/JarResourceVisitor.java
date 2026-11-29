package net.neoforged.fml.jarcontents;

@FunctionalInterface
public interface JarResourceVisitor {
    void visit(String relativePath, JarResource resource);
}
