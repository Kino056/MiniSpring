package edu.whu.minispring.core.scan;

import edu.whu.minispring.core.annotation.Component;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Finds directly annotated components in ordinary classpath output directories.
 */
public final class ComponentScanner {

    public List<Class<?>> scan(String basePackage) {
        String packageName = requirePackageName(basePackage);
        String packagePath = packageName.replace('.', '/');
        ClassLoader classLoader = contextClassLoader();
        Set<String> classNames = new LinkedHashSet<>();

        try {
            Enumeration<URL> resources = classLoader.getResources(packagePath);
            while (resources.hasMoreElements()) {
                URL resource = resources.nextElement();
                if ("file".equalsIgnoreCase(resource.getProtocol())) {
                    collectClassNames(Path.of(resource.toURI()), packageName, classNames);
                }
            }
        } catch (IOException | URISyntaxException exception) {
            throw new IllegalStateException("Failed to scan package " + packageName, exception);
        }

        List<Class<?>> components = new ArrayList<>();
        for (String className : classNames.stream().sorted().toList()) {
            Class<?> candidate = loadWithoutInitialization(className, classLoader);
            if (isConcreteComponent(candidate)) {
                components.add(candidate);
            }
        }
        return List.copyOf(components);
    }

    public String beanName(Class<?> componentType) {
        Objects.requireNonNull(componentType, "Component type must not be null");
        String simpleName = componentType.getSimpleName();
        if (simpleName.isEmpty()) {
            throw new IllegalArgumentException("Component must have a simple class name: "
                    + componentType.getName());
        }
        return Character.toLowerCase(simpleName.charAt(0)) + simpleName.substring(1);
    }

    private static void collectClassNames(Path root, String packageName, Set<String> classNames)
            throws IOException {
        if (!Files.isDirectory(root)) {
            return;
        }
        try (var paths = Files.walk(root)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".class"))
                    .map(root::relativize)
                    .map(Path::toString)
                    .map(relative -> relative.substring(0, relative.length() - ".class".length()))
                    .map(relative -> relative.replace('/', '.').replace('\\', '.'))
                    .map(relative -> packageName + "." + relative)
                    .forEach(classNames::add);
        }
    }

    private static Class<?> loadWithoutInitialization(String className, ClassLoader classLoader) {
        try {
            return Class.forName(className, false, classLoader);
        } catch (ClassNotFoundException | LinkageError exception) {
            throw new IllegalStateException("Failed to inspect component candidate " + className, exception);
        }
    }

    private static boolean isConcreteComponent(Class<?> candidate) {
        int modifiers = candidate.getModifiers();
        return candidate.isAnnotationPresent(Component.class)
                && !candidate.isAnnotation()
                && !candidate.isInterface()
                && !candidate.isEnum()
                && !Modifier.isAbstract(modifiers)
                && !candidate.isAnonymousClass()
                && !candidate.isLocalClass()
                && (!candidate.isMemberClass() || Modifier.isStatic(modifiers));
    }

    private static String requirePackageName(String basePackage) {
        String packageName = Objects.requireNonNull(basePackage, "Base package must not be null").trim();
        if (packageName.isEmpty()) {
            throw new IllegalArgumentException("Base package must not be blank");
        }
        return packageName;
    }

    private static ClassLoader contextClassLoader() {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        return classLoader == null ? ComponentScanner.class.getClassLoader() : classLoader;
    }
}
