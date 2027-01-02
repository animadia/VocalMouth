import java.lang.classfile.*;
import java.lang.classfile.constantpool.*;
import java.lang.classfile.instruction.*;
import java.lang.constant.*;
import java.lang.reflect.AccessFlag;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;

/**
 * Memeriksa apakah jar yang dikompilasi untuk satu versi masih cocok di versi lain:
 * semua class, method, dan field yang dipakai harus ada, dan override tidak boleh putus diam-diam.
 *
 * java tools/Check.java jar loader classpath-asal.txt classpath-tujuan.txt
 */
public class Check {
    /** Sengaja hanya ada di sebagian versi; dipanggil hanya di versi yang memilikinya. */
    static final Set<String> ALLOWED = Set.of(
            // cadangan untuk 26.1 dan 26.2, di versi baru diganti Blaze3D.openPath
            "vocalmouth/client/Compat openPath",
            // cara gambar layar 26.1-26.3; 26.4 memakai yang satu parameter
            "vocalmouth/client/VmScreen extractRenderState");

    static final class Classpath {
        final List<JarFile> jars = new ArrayList<>();
        final List<Path> folders = new ArrayList<>();
        final Map<String, Optional<ClassModel>> cache = new HashMap<>();

        ClassModel find(String name) {
            return cache.computeIfAbsent(name, n -> {
                try {
                    for (JarFile jar : jars) {
                        var entry = jar.getEntry(n + ".class");
                        if (entry == null) continue;
                        try (var in = jar.getInputStream(entry)) {
                            return Optional.of(ClassFile.of().parse(in.readAllBytes()));
                        }
                    }
                    for (Path folder : folders) {
                        Path file = folder.resolve(n + ".class");
                        if (Files.exists(file)) return Optional.of(ClassFile.of().parse(Files.readAllBytes(file)));
                    }
                    try (var in = ClassLoader.getSystemResourceAsStream(n + ".class")) {
                        return in == null ? Optional.empty() : Optional.of(ClassFile.of().parse(in.readAllBytes()));
                    }
                } catch (Exception e) {
                    throw new IllegalStateException(n, e);
                }
            }).orElse(null);
        }
    }

    static final Map<String, ClassModel> OURS = new TreeMap<>();
    static final Set<String> problems = new TreeSet<>();
    static int checked;

    public static void main(String[] args) throws Exception {
        String loader = args[1];
        try (JarFile jar = new JarFile(args[0])) {
            for (var entry : Collections.list(jar.entries())) {
                String name = entry.getName();
                if (!name.endsWith(".class")) continue;
                // bagian milik loader lain tidak pernah dimuat
                boolean other = List.of("fabric", "neoforge", "forge").stream()
                        .anyMatch(l -> !l.equals(loader) && name.startsWith("vocalmouth/" + l + "/"));
                if (other) continue;
                try (var in = jar.getInputStream(entry)) {
                    OURS.put(name.substring(0, name.length() - 6), ClassFile.of().parse(in.readAllBytes()));
                }
            }
        }
        Classpath base = classpath(args[2]), target = classpath(args[3]);
        for (var ours : OURS.entrySet()) {
            references(ours.getKey(), ours.getValue(), target);
            overrides(ours.getKey(), ours.getValue(), base, target);
            abstracts(ours.getKey(), ours.getValue(), target);
        }
        System.out.println(OURS.size() + " class, " + checked + " rujukan diperiksa");
        problems.forEach(p -> System.out.println("TIDAK COCOK: " + p));
        if (OURS.isEmpty() || checked == 0 || !problems.isEmpty()) System.exit(1);
    }

    static Classpath classpath(String list) throws Exception {
        Classpath out = new Classpath();
        for (String line : Files.readAllLines(Path.of(list))) {
            Path path = Path.of(line);
            if (Files.isDirectory(path)) out.folders.add(path);
            else if (line.endsWith(".jar") && Files.exists(path)) out.jars.add(new JarFile(line));
        }
        return out;
    }

    static ClassModel model(String name, Classpath cp) {
        ClassModel own = OURS.get(name);
        return own != null ? own : cp.find(name);
    }

    /** Nama class ini beserta semua induk dan interface-nya. */
    static List<ClassModel> hierarchy(ClassModel start, Classpath cp) {
        List<ClassModel> out = new ArrayList<>();
        Deque<ClassModel> queue = new ArrayDeque<>(List.of(start));
        Set<String> seen = new HashSet<>();
        while (!queue.isEmpty()) {
            ClassModel c = queue.poll();
            if (!seen.add(c.thisClass().asInternalName())) continue;
            out.add(c);
            List<ClassEntry> parents = new ArrayList<>(c.interfaces());
            c.superclass().ifPresent(s -> parents.add(0, s));
            for (ClassEntry parent : parents) {
                ClassModel m = model(parent.asInternalName(), cp);
                if (m == null) problems.add("class hilang: " + parent.asInternalName());
                else queue.add(m);
            }
        }
        return out;
    }

    static void type(String where, ClassDesc desc, Classpath cp) {
        while (desc.isArray()) desc = desc.componentType();
        if (desc.isPrimitive()) return;
        String d = desc.descriptorString();
        String name = d.substring(1, d.length() - 1);
        if (model(name, cp) == null) problems.add(where + ": class hilang " + name);
    }

    static void member(String where, String owner, String name, String desc, boolean field, Boolean isStatic, Classpath cp) {
        if (owner.startsWith("[")) return;
        checked++;
        boolean allowed = ALLOWED.contains(where + " " + name);
        ClassModel start = model(owner, cp);
        if (start == null) {
            if (!allowed) problems.add(where + ": class hilang " + owner);
            return;
        }
        // MethodHandle.invoke menerima tanda tangan apa pun
        if (owner.equals("java/lang/invoke/MethodHandle") || owner.equals("java/lang/invoke/VarHandle")) return;
        for (ClassModel c : hierarchy(start, cp)) {
            List<? extends ClassFileElement> members = field ? c.fields() : c.methods();
            for (var m : members) {
                String n;
                String d;
                java.lang.classfile.AccessFlags flags;
                if (m instanceof MethodModel method) {
                    n = method.methodName().stringValue();
                    d = method.methodType().stringValue();
                    flags = method.flags();
                } else {
                    FieldModel f = (FieldModel) m;
                    n = f.fieldName().stringValue();
                    d = f.fieldType().stringValue();
                    flags = f.flags();
                }
                if (!n.equals(name) || !d.equals(desc)) continue;
                boolean own = OURS.containsKey(c.thisClass().asInternalName());
                if (!own && flags.has(AccessFlag.PRIVATE)) problems.add(where + ": jadi private " + owner + "." + name);
                if (!own && !flags.has(AccessFlag.PUBLIC) && !flags.has(AccessFlag.PROTECTED) && !flags.has(AccessFlag.PRIVATE))
                    problems.add(where + ": bukan public " + owner + "." + name);
                if (isStatic != null && flags.has(AccessFlag.STATIC) != isStatic)
                    problems.add(where + ": static berubah " + owner + "." + name);
                return;
            }
        }
        if (!allowed) problems.add(where + ": tidak ada " + owner + "." + name + " " + desc);
    }

    static void references(String name, ClassModel model, Classpath cp) {
        String where = name.contains("$") ? name.substring(0, name.indexOf('$')) : name;
        for (PoolEntry entry : model.constantPool()) {
            if (entry instanceof ClassEntry c) type(where, c.asSymbol(), cp);
            if (entry instanceof MethodHandleEntry h) {
                var ref = h.reference();
                boolean field = ref instanceof FieldRefEntry;
                member(where, ref.owner().asInternalName(), ref.name().stringValue(), ref.type().stringValue(), field, null, cp);
            }
            // lambda untuk interface Minecraft: method interface-nya harus masih sama
            if (entry instanceof InvokeDynamicEntry indy) {
                var symbol = indy.asSymbol();
                if (!((DirectMethodHandleDesc) symbol.bootstrapMethod()).owner().displayName().equals("LambdaMetafactory")) continue;
                String face = symbol.invocationType().returnType().descriptorString();
                var shape = (MethodTypeDesc) symbol.bootstrapArgs()[0];
                member(where, face.substring(1, face.length() - 1), symbol.invocationName(), shape.descriptorString(),
                        false, false, cp);
            }
        }
        for (MethodModel method : model.methods()) {
            method.methodTypeSymbol().parameterList().forEach(p -> type(where, p, cp));
            type(where, method.methodTypeSymbol().returnType(), cp);
            method.code().ifPresent(code -> {
                for (CodeElement element : code) {
                    if (element instanceof InvokeInstruction i) {
                        member(where, i.owner().asInternalName(), i.name().stringValue(), i.type().stringValue(), false,
                                i.opcode() == Opcode.INVOKESTATIC, cp);
                        ClassModel owner = model(i.owner().asInternalName(), cp);
                        if (owner != null && owner.flags().has(AccessFlag.INTERFACE) != i.isInterface())
                            problems.add(where + ": class/interface berubah " + i.owner().asInternalName());
                    } else if (element instanceof FieldInstruction f) {
                        member(where, f.owner().asInternalName(), f.name().stringValue(), f.type().stringValue(), true,
                                f.opcode() == Opcode.GETSTATIC || f.opcode() == Opcode.PUTSTATIC, cp);
                    }
                }
            });
        }
    }

    static boolean overridden(ClassModel model, MethodModel method, Classpath cp) {
        for (ClassModel c : hierarchy(model, cp)) {
            if (c == model) continue;
            for (MethodModel m : c.methods()) {
                if (m.methodName().equalsString(method.methodName().stringValue())
                        && m.methodType().equalsString(method.methodType().stringValue())
                        && !m.flags().has(AccessFlag.PRIVATE) && !m.flags().has(AccessFlag.STATIC)) return true;
            }
        }
        return false;
    }

    static void overrides(String name, ClassModel model, Classpath base, Classpath target) {
        for (MethodModel method : model.methods()) {
            String n = method.methodName().stringValue();
            if (n.startsWith("<") || method.flags().has(AccessFlag.PRIVATE) || method.flags().has(AccessFlag.STATIC)) continue;
            if (ALLOWED.contains(name + " " + n)) continue;
            if (overridden(model, method, base) && !overridden(model, method, target))
                problems.add(name + ": override putus " + n + method.methodType().stringValue());
        }
    }

    static void abstracts(String name, ClassModel model, Classpath cp) {
        if (model.flags().has(AccessFlag.ABSTRACT) || model.flags().has(AccessFlag.INTERFACE)) return;
        var chain = hierarchy(model, cp);
        Set<String> done = new HashSet<>();
        for (ClassModel c : chain)
            for (MethodModel m : c.methods())
                if (!m.flags().has(AccessFlag.ABSTRACT)) done.add(m.methodName().stringValue() + m.methodType().stringValue());
        for (ClassModel c : chain)
            for (MethodModel m : c.methods()) {
                String key = m.methodName().stringValue() + m.methodType().stringValue();
                if (m.flags().has(AccessFlag.ABSTRACT) && !done.contains(key)) problems.add(name + ": belum ada " + key);
            }
    }
}
