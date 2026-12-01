package com.aetherianartificer.abouttime.api;

import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Constant-pool isolation test for {@code com.aetherianartificer.abouttime.api.v1}.
 * Ensures the frozen public API never leaks internal About Time or mod-loader classes.
 */
class ApiV1IsolationTest {

    @Test
    void apiV1ImportsOnlyJavaMinecraftAndSelf() throws IOException {
        String classesProp = System.getProperty("abouttime.classes", "");
        assertTrue(!classesProp.isBlank(), "abouttime.classes system property must be set");

        List<String> violations = new ArrayList<>();
        int scanned = 0;

        for (String dirStr : classesProp.split(File.pathSeparator)) {
            Path apiRoot = Path.of(dirStr, "com", "aetherianartificer", "abouttime", "api", "v1");
            if (!Files.isDirectory(apiRoot)) continue;
            try (Stream<Path> walk = Files.walk(apiRoot)) {
                List<Path> classFiles = walk.filter(p -> p.toString().endsWith(".class")).toList();
                for (Path cf : classFiles) {
                    scanned++;
                    for (String ref : readClassRefs(cf)) {
                        if (ref.startsWith("[")) continue;
                        if (isAllowed(ref)) continue;
                        violations.add(cf.getFileName() + " -> " + ref);
                    }
                }
            }
        }

        assertTrue(scanned > 0, "Expected to scan at least one api.v1 class file");
        assertTrue(violations.isEmpty(), "Leaked internal references in api.v1:\n" + String.join("\n", violations));
    }

    private static boolean isAllowed(String internalName) {
        return internalName.startsWith("java/")
                || internalName.startsWith("net/minecraft/")
                || internalName.startsWith("com/aetherianartificer/abouttime/api/v1/")
                || internalName.startsWith("org/jetbrains/annotations/");
    }

    /** Minimal JVM classfile constant-pool Class_info reader (zero external deps). */
    private static List<String> readClassRefs(Path classFile) throws IOException {
        try (DataInputStream in = new DataInputStream(new FileInputStream(classFile.toFile()))) {
            int magic = in.readInt();
            if (magic != 0xCAFEBABE) return List.of();
            in.readUnsignedShort(); // minor
            in.readUnsignedShort(); // major
            int count = in.readUnsignedShort();
            String[] utf8 = new String[count];
            int[] classNameIndices = new int[count];
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> utf8[i] = in.readUTF();
                    case 3, 4 -> in.readInt();
                    case 5, 6 -> { in.readLong(); i++; }
                    case 7 -> classNameIndices[i] = in.readUnsignedShort();
                    case 8, 16, 19, 20 -> in.readUnsignedShort();
                    case 9, 10, 11, 12, 17, 18 -> { in.readUnsignedShort(); in.readUnsignedShort(); }
                    case 15 -> { in.readUnsignedByte(); in.readUnsignedShort(); }
                    default -> throw new IOException("Unknown constant pool tag " + tag);
                }
            }
            List<String> refs = new ArrayList<>();
            for (int idx : classNameIndices) {
                if (idx > 0 && idx < utf8.length && utf8[idx] != null) {
                    refs.add(utf8[idx]);
                }
            }
            return refs;
        }
    }
}
