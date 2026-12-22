package com.oritong.superflatcore.client;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Verifies the ModelDataManager.refreshAt iterator snapshot fix against the Forge jar and concurrency stress. */
public final class ModelDataManagerMixinTest {
    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            verifyForgeTarget(args[0]);
        }
        verifyMixinBytecode();
        verifyConcurrentSnapshot();
        System.out.println("ModelDataManagerMixinTest passed.");
    }

    private static void verifyForgeTarget(String forgeJarPath) throws Exception {
        try (ZipFile jar = new ZipFile(forgeJarPath)) {
            var entry = jar.getEntry("net/minecraftforge/client/model/data/ModelDataManager.class");
            check(entry != null, "ModelDataManager.class missing from Forge jar");
            ClassNode node = read(jar.getInputStream(entry));
            MethodNode refreshAt = node.methods.stream()
                    .filter(m -> m.name.equals("refreshAt") && m.desc.equals("(Lnet/minecraft/world/level/ChunkPos;)V"))
                    .findFirst()
                    .orElseThrow();
            int iteratorCalls = 0;
            for (var insn : refreshAt.instructions) {
                if (insn instanceof MethodInsnNode call
                        && call.owner.equals("java/util/Set")
                        && call.name.equals("iterator")
                        && call.desc.equals("()Ljava/util/Iterator;")) {
                    iteratorCalls++;
                }
            }
            check(iteratorCalls == 1, "Expected exactly 1 Set.iterator() call in refreshAt, found " + iteratorCalls);
        }
    }

    private static void verifyMixinBytecode() throws Exception {
        String resource = "com/oritong/superflatcore/mixin/client/ModelDataManagerMixin.class";
        try (InputStream stream = ModelDataManagerMixinTest.class.getClassLoader().getResourceAsStream(resource)) {
            check(stream != null, "ModelDataManagerMixin.class not found on test classpath");
            ClassNode node = read(stream);
            MethodNode redirect = node.methods.stream()
                    .filter(m -> m.name.equals("superflatcore$snapshotRefreshSet")
                            && m.desc.equals("(Ljava/util/Set;)Ljava/util/Iterator;"))
                    .findFirst()
                    .orElseThrow();
            boolean delegatesToHelper = false;
            for (var insn : redirect.instructions) {
                if (insn instanceof MethodInsnNode call
                        && call.owner.equals("com/oritong/superflatcore/mixin/client/ModelDataManagerMixin")
                        && call.name.equals("superflatcore$copyAndIterate")
                        && call.desc.equals("(Ljava/util/Set;)Ljava/util/Iterator;")) {
                    delegatesToHelper = true;
                }
            }
            check(delegatesToHelper, "snapshot redirect must delegate to superflatcore$copyAndIterate");
            MethodNode helper = node.methods.stream()
                    .filter(m -> m.name.equals("superflatcore$copyAndIterate")
                            && m.desc.equals("(Ljava/util/Set;)Ljava/util/Iterator;"))
                    .findFirst()
                    .orElseThrow();
            boolean hasMonitorEnter = false;
            boolean hasMonitorExit = false;
            boolean copiesToArrayList = false;
            for (var insn : helper.instructions) {
                if (insn.getOpcode() == Opcodes.MONITORENTER) hasMonitorEnter = true;
                if (insn.getOpcode() == Opcodes.MONITOREXIT) hasMonitorExit = true;
                if (insn instanceof MethodInsnNode call
                        && call.owner.equals("java/util/ArrayList")
                        && call.name.equals("<init>")
                        && call.desc.equals("(Ljava/util/Collection;)V")) {
                    copiesToArrayList = true;
                }
            }
            check(hasMonitorEnter && hasMonitorExit, "snapshot helper must synchronize on the set");
            check(copiesToArrayList, "snapshot helper must copy into an ArrayList before releasing the monitor");
        }
    }

    @SuppressWarnings("unchecked")
    private static void verifyConcurrentSnapshot() throws Exception {
        Class<?> mixinClass = Class.forName("com.oritong.superflatcore.mixin.client.ModelDataManagerMixin");
        Method snapshot = mixinClass.getDeclaredMethod("superflatcore$copyAndIterate", Set.class);
        snapshot.setAccessible(true);

        Set<Integer> shared = Collections.synchronizedSet(new HashSet<>());
        for (int i = 0; i < 128; i++) shared.add(i);

        AtomicBoolean running = new AtomicBoolean(true);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch ready = new CountDownLatch(1);

        Thread writer = new Thread(() -> {
            ready.countDown();
            int n = 128;
            while (running.get()) {
                shared.add(n++);
                if (n > 2000) {
                    shared.clear();
                    n = 0;
                }
            }
        });
        writer.start();
        ready.await();

        try {
            for (int i = 0; i < 5000; i++) {
                Iterator<Integer> it = (Iterator<Integer>) snapshot.invoke(null, shared);
                while (it.hasNext()) {
                    it.next();
                }
            }
        } catch (Throwable t) {
            failure.set(t);
        } finally {
            running.set(false);
            writer.join();
        }
        check(failure.get() == null, "Concurrent snapshot iteration failed: " + failure.get());
    }

    private static ClassNode read(InputStream stream) throws Exception {
        try (stream) {
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, 0);
            return node;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
