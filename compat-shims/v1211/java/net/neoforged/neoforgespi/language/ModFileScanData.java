package net.neoforged.neoforgespi.language;

import java.lang.annotation.ElementType;
import java.util.*;
import java.util.stream.Stream;
import org.objectweb.asm.Type;

/** The annotations found in one mod jar (Keystone scans the converted jar on first use). */
public class ModFileScanData {
    public record AnnotationData(Type annotationType, ElementType targetType, Type clazz, String memberName, Map<String, Object> annotationData) {}
    public record ClassData(Type clazz, Type parent, Set<Type> interfaces) {}

    private final Set<AnnotationData> annotations = new LinkedHashSet<>();
    private final Set<ClassData> classes = new LinkedHashSet<>();
    public ModFileScanData() {}
    public Set<AnnotationData> getAnnotations() { return annotations; }
    public Set<ClassData> getClasses() { return classes; }
    public Stream<AnnotationData> getAnnotatedBy(Class<? extends java.lang.annotation.Annotation> type, ElementType target) {
        Type t = Type.getType(type);
        return annotations.stream().filter(a -> a.targetType() == target && a.annotationType().equals(t));
    }
    public List<IModFileInfo> getIModInfoData() { return List.of(); }
}
