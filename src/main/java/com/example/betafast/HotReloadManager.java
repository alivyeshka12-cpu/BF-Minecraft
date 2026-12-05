package com.example.betafast;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class HotReloadManager {
    public static final Logger LOGGER = LoggerFactory.getLogger("BetaFAST");
    private static URLClassLoader activeLoader = null;

    public static Path getHotFolder() {
        Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods");
        try {
            Files.createDirectories(modsDir);
        } catch (Exception e) {
            LOGGER.error("Failed to create mods directory", e);
        }
        return modsDir;
    }

    public static int reloadHotJars() {
        try {
            if (activeLoader != null) {
                activeLoader.close();
                activeLoader = null;
                System.gc();
            }

            Path targetDir = getHotFolder();
            File folder = targetDir.toFile();
            File[] jars = folder.listFiles((dir, name) ->
                name.endsWith(".jar")
                && !name.startsWith(".temp_")
                && !name.startsWith("beta-fast")
                && !name.startsWith("fabric-api")
            );

            if (jars == null || jars.length == 0) {
                return 0;
            }

            Path tempDir = FabricLoader.getInstance().getGameDir().resolve(".betafast_cache");
            Files.createDirectories(tempDir);

            List<URL> urls = new ArrayList<>();
            int loadedCount = 0;

            for (File jar : jars) {
                Path tempJar = tempDir.resolve(".temp_" + System.currentTimeMillis() + "_" + jar.getName());
                Files.copy(jar.toPath(), tempJar, StandardCopyOption.REPLACE_EXISTING);
                tempJar.toFile().deleteOnExit();
                urls.add(tempJar.toUri().toURL());
                loadedCount++;
            }

            // Используем child-first загрузчик, чтобы свежие классы из .jar перекрывали старые из mods!
            activeLoader = new ChildFirstClassLoader(urls.toArray(URL[]::new), HotReloadManager.class.getClassLoader());
            LOGGER.info("[BetaFAST] Hot-swapped {} mod(s) from {}!", loadedCount, targetDir);
            return loadedCount;
        } catch (Exception e) {
            LOGGER.error("[BetaFAST] Error during hot reload", e);
            return -1;
        }
    }

    public static Object createHotInstance(String className) throws Exception {
        if (activeLoader == null) {
            reloadHotJars();
        }
        Class<?> clazz = Class.forName(className, true, activeLoader);
        return clazz.getDeclaredConstructor().newInstance();
    }

    public static void invokeEntry(String className, String methodName) {
        if (activeLoader == null) return;
        try {
            Class<?> clazz = Class.forName(className, true, activeLoader);
            Method method = clazz.getMethod(methodName);
            method.invoke(null);
        } catch (Exception e) {
            LOGGER.error("[BetaFAST] Failed to invoke {}.{}", className, methodName, e);
        }
    }

    // Загрузчик, который сначала ищет обновлённый класс в свежем .jar, а системные классы берёт из игры
    private static class ChildFirstClassLoader extends URLClassLoader {
        public ChildFirstClassLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c == null && (name.startsWith("com.example.phone.") || name.startsWith("com.example.fabricplayerentity."))) {
                    try {
                        c = findClass(name);
                    } catch (ClassNotFoundException ignored) {
                    }
                }
                if (c == null) {
                    c = super.loadClass(name, resolve);
                } else if (resolve) {
                    resolveClass(c);
                }
                return c;
            }
        }
    }
}