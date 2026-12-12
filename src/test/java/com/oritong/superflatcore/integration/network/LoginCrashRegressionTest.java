package com.oritong.superflatcore.integration.network;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.*;

import java.io.InputStream;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipFile;

/** Executes compiled injection bodies with small fixtures, without opening a real save. */
public final class LoginCrashRegressionTest {
    private static final String MIXINS = "com/oritong/superflatcore/mixin/";
    private static final String PREFIX = Type.getInternalName(LoginCrashRegressionTest.class);
    private static final String REPLIES = "superflatcore$synchronizeLoginReplies";
    private static final String STOP = "superflatcore$stopServerBeforeJoining";
    private static final String DISCONNECT = "superflatcore$cleanUpFailedLocalLogin";

    public static void main(String[] args) throws Exception {
        verifyUpstreamHooks(readResource("net/minecraftforge/network/HandshakeHandler"));
        if (args.length > 0) {
            try (var jar = new ZipFile(args[0])) {
                verifyUpstreamHooks(read(jar.getInputStream(jar.getEntry(
                        "net/minecraftforge/network/HandshakeHandler.class"))));
            }
        }
        var minecraft = readResource("net/minecraft/client/Minecraft");
        var clear = minecraft.methods.stream().filter(m -> m.name.equals("clearLevel")
                && m.desc.equals("(Lnet/minecraft/client/gui/screens/Screen;)V")).findFirst().orElseThrow();
        long writes = 0;
        for (var insn : clear.instructions) {
            if (insn instanceof FieldInsnNode field && field.getOpcode() == Opcodes.PUTFIELD
                    && field.name.equals("singleplayerServer")) writes++;
        }
        require(writes == 1, "pending server hook must match exactly one reference clear");
        var listener = readResource("net/minecraft/client/multiplayer/ClientHandshakePacketListenerImpl");
        require(listener.methods.stream().anyMatch(m -> m.name.equals("onDisconnect")
                && m.desc.equals("(Lnet/minecraft/network/chat/Component;)V")), "login disconnect hook");

        var loader = new FixtureLoader();
        Class<?> listClass = loader.fixture(ListFixture.class, "ForgeHandshakeHandlerMixin", REPLIES);
        Class<?> minecraftClass = loader.fixture(MinecraftFixture.class, "client/MinecraftPendingServerMixin", STOP);
        Class<?> listenerClass = loader.fixture(ListenerFixture.class, "client/ClientHandshakePacketListenerMixin", DISCONNECT);
        verifyReplyRace(listClass);
        verifyFailedLoginCleanup(minecraftClass, listenerClass);
        System.out.println("Login crash regression passed: deterministic baseline race, 10,000 concurrent acknowledgements, "
                + "failed-login shutdown ordering, repeated loads and remote/established connection guards");
    }

    private static void verifyUpstreamHooks(ClassNode handler) {
        require(handler.fields.stream().anyMatch(f -> f.name.equals("sentMessages")
                && f.desc.equals("Ljava/util/List;") && (f.access & Opcodes.ACC_FINAL) == 0), "reply list shadow");
        for (var expected : Map.of("tickServer", "add", "handleIndexedMessage", "removeIf",
                "packetNeedsResponse", "contains").entrySet()) {
            var method = handler.methods.stream().filter(m -> m.name.equals(expected.getKey())).findFirst().orElseThrow();
            boolean found = false;
            for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.owner.equals("java/util/List")
                        && call.name.equals(expected.getValue())) found = true;
                require(!(insn instanceof MethodInsnNode call && call.owner.equals("java/util/List")
                        && Set.of("iterator", "listIterator", "stream", "parallelStream").contains(call.name)),
                        "upstream handshake must not iterate the synchronized reply list without a lock");
            }
            require(found, "upstream reply operation: " + expected);
        }
    }

    @SuppressWarnings("unchecked")
    private static void verifyReplyRace(Class<?> listClass) throws Exception {
        var workers = Executors.newFixedThreadPool(2);
        try {
            var unsafe = new ArrayList<Integer>(List.of(0));
            var removing = new CountDownLatch(1);
            var added = new CountDownLatch(1);
            Future<Boolean> baseline = workers.submit(() -> unsafe.removeIf(index -> {
                removing.countDown();
                await(added);
                return index == 0;
            }));
            await(removing);
            unsafe.add(1);
            added.countDown();
            try {
                baseline.get(5, TimeUnit.SECONDS);
                throw new AssertionError("unpatched ArrayList must reproduce the login race");
            } catch (ExecutionException expected) {
                require(expected.getCause() instanceof ConcurrentModificationException, "baseline exception");
            }

            Object fixture = listClass.getConstructor().newInstance();
            listClass.getField("sentMessages").set(fixture, new ArrayList<>(List.of(-1)));
            listClass.getMethod(REPLIES, Object.class).invoke(fixture, new Object[]{null});
            var replies = (List<Integer>) listClass.getField("sentMessages").get(fixture);
            require(replies.removeIf(index -> index == -1), "wrapping must preserve existing replies");
            int messages = 10_000;
            Future<?> sender = workers.submit(() -> {
                for (int index = 0; index < messages; index++) replies.add(index);
            });
            Future<?> receiver = workers.submit(() -> {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
                for (int index = 0; index < messages; index++) {
                    while (!replies.contains(index)) {
                        require(System.nanoTime() < deadline, "lost handshake index " + index);
                        Thread.yield();
                    }
                    int acknowledged = index;
                    require(replies.removeIf(i -> i == acknowledged), "acknowledgement must remove its index");
                }
            });
            sender.get(20, TimeUnit.SECONDS);
            receiver.get(20, TimeUnit.SECONDS);
            require(replies.isEmpty(), "all acknowledged indices must be removed");
        } finally {
            workers.shutdownNow();
        }
    }

    private static void verifyFailedLoginCleanup(Class<?> minecraftClass, Class<?> listenerClass) throws Exception {
        // Vanilla forgets a pre-join server without halting it, even when clearLevel is called.
        var baseline = new MinecraftFixture();
        var orphan = new ServerFixture();
        baseline.singleplayerServer = orphan;
        baseline.clearLevel();
        require(orphan.halts == 0 && baseline.isLocalServer, "baseline pending server leak");

        Object minecraft = minecraftClass.getConstructor().newInstance();
        Object listener = listenerClass.getConstructor().newInstance();
        listenerClass.getField("minecraft").set(listener, minecraft);
        var connection = new ConnectionFixture();
        listenerClass.getField("connection").set(listener, connection);
        Object reason = new Object();
        for (int attempt = 0; attempt < 2; attempt++) {
            var server = new ServerFixture();
            minecraftClass.getField("singleplayerServer").set(minecraft, server);
            minecraftClass.getField("isLocalServer").setBoolean(minecraft, true);
            listenerClass.getMethod("onDisconnect", Object.class).invoke(listener, reason);
            require(server.halts == 1 && server.stopped, "failed local login must finish stopping exactly once");
            require(server.events.equals(List.of("halt", "save", "stopped")), "save and stopped event order");
            require(minecraftClass.getField("singleplayerServer").get(minecraft) == null, "server reference cleared");
            require(!minecraftClass.getField("isLocalServer").getBoolean(minecraft), "local flag reset");
            require(minecraftClass.getField("stoppedBeforeClear").getBoolean(minecraft), "wait before forgetting server");
            require(listenerClass.getField("reason").get(listener) == reason, "original disconnect reason preserved");
        }
        int cleanups = minecraftClass.getField("clearCalls").getInt(minecraft);
        listenerClass.getMethod("onDisconnect", Object.class).invoke(listener, reason);
        require(minecraftClass.getField("clearCalls").getInt(minecraft) == cleanups, "no server requires no cleanup");

        var server = new ServerFixture();
        minecraftClass.getField("singleplayerServer").set(minecraft, server);
        connection.local = false;
        listenerClass.getMethod("onDisconnect", Object.class).invoke(listener, reason);
        require(server.halts == 0, "remote login must not halt a local server");
        connection.local = true;
        minecraftClass.getField("level").set(minecraft, new Object());
        listenerClass.getMethod("onDisconnect", Object.class).invoke(listener, reason);
        minecraftClass.getMethod(STOP, Object.class, Object.class).invoke(minecraft, null, null);
        require(server.halts == 0, "established worlds retain vanilla shutdown handling");
    }

    public static class ListFixture {
        public List<Integer> sentMessages;
    }

    public static class MinecraftFixture {
        public Object level;
        public ServerFixture singleplayerServer;
        public boolean isLocalServer = true;
        public boolean stoppedBeforeClear;
        public int clearCalls;

        public void superflatcore$stopServerBeforeJoining(Object screen, Object callback) {}
        public ServerFixture getSingleplayerServer() { return singleplayerServer; }
        public void clearLevel() {
            superflatcore$stopServerBeforeJoining(null, null);
            stoppedBeforeClear = singleplayerServer == null || singleplayerServer.stopped;
            singleplayerServer = null;
            clearCalls++;
        }
        public void managedBlock(BooleanSupplier finished) {
            for (int polls = 0; !finished.getAsBoolean(); polls++) {
                if (polls >= 10) throw new AssertionError("shutdown never completed");
            }
        }
    }

    public static class ServerFixture {
        public int halts;
        public int polls;
        public boolean stopped;
        public List<String> events = new ArrayList<>();
        public void halt(boolean join) {
            require(!join, "shutdown must keep processing client tasks via managedBlock");
            halts++;
            events.add("halt");
        }
        public boolean isShutdown() {
            if (++polls == 3) {
                events.add("save");
                events.add("stopped");
                stopped = true;
            }
            return stopped;
        }
    }

    public static class ConnectionFixture {
        public boolean local = true;
        public boolean isMemoryConnection() { return local; }
    }

    public static class ListenerFixture {
        public MinecraftFixture minecraft;
        public ConnectionFixture connection;
        public Object reason;
        public void superflatcore$cleanUpFailedLocalLogin(Object reason, Object callback) {}
        public void onDisconnect(Object message) {
            superflatcore$cleanUpFailedLocalLogin(message, null);
            reason = message;
        }
    }

    private static class FixtureLoader extends ClassLoader {
        FixtureLoader() { super(LoginCrashRegressionTest.class.getClassLoader()); }

        Class<?> fixture(Class<?> fixture, String mixin, String hook) throws Exception {
            String generated = Type.getInternalName(fixture).replace("Fixture", "Harness");
            var node = readResource(Type.getInternalName(fixture));
            node.nestHostClass = null;
            node.innerClasses.clear();
            node.methods.removeIf(m -> m.name.equals(hook));
            var body = readResource(MIXINS + mixin).methods.stream().filter(m -> m.name.equals(hook)).findFirst().orElseThrow();
            body.access = Opcodes.ACC_PUBLIC;
            body.visibleAnnotations = null;
            body.invisibleAnnotations = null;
            node.methods.add(body);
            var names = new HashMap<String, String>();
            for (String kind : List.of("List", "Minecraft", "Listener")) {
                names.put(PREFIX + "$" + kind + "Fixture", PREFIX + "$" + kind + "Harness");
            }
            names.put(MIXINS + mixin, generated);
            names.put("net/minecraft/client/Minecraft", PREFIX + "$MinecraftHarness");
            names.put("net/minecraft/client/server/IntegratedServer", Type.getInternalName(ServerFixture.class));
            names.put("net/minecraft/server/MinecraftServer", Type.getInternalName(ServerFixture.class));
            names.put("net/minecraft/network/Connection", Type.getInternalName(ConnectionFixture.class));
            for (String erased : List.of("net/minecraft/client/multiplayer/ClientLevel", "net/minecraft/client/gui/screens/Screen",
                    "net/minecraft/network/chat/Component", "org/spongepowered/asm/mixin/injection/callback/CallbackInfo")) {
                names.put(erased, "java/lang/Object");
            }
            var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(new ClassRemapper(writer, new SimpleRemapper(names)));
            byte[] bytes = writer.toByteArray();
            return defineClass(generated.replace('/', '.'), bytes, 0, bytes.length);
        }
    }

    private static ClassNode readResource(String name) throws Exception {
        return read(LoginCrashRegressionTest.class.getClassLoader().getResourceAsStream(name + ".class"));
    }
    private static ClassNode read(InputStream stream) throws Exception {
        require(stream != null, "missing class resource");
        try (stream) {
            var node = new ClassNode();
            new ClassReader(stream).accept(node, 0);
            return node;
        }
    }
    private static void await(CountDownLatch latch) {
        try {
            require(latch.await(5, TimeUnit.SECONDS), "thread coordination timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
