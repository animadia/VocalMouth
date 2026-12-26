package vocalmouth.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/** Tampilan mulut satu pemain, dikirim ke pemain lain lewat server. */
public final class Look {
    public static final int MAX_BYTES = 30000;
    private static final int VERSION = 1, VERSION_ROTATED = 2, SHAPE_PIXELS = 96, MAX_ITEMS = 40, MAX_CUBES = 32;

    public boolean furry, front = true;
    public int x, y, size = 100, upper = 8, lower = 30, z1, z2, ie = 5, uo = 4, m = 4, ng = 3;
    public float offsetX, offsetY;
    public Map<String, int[]> shapes = new HashMap<>();
    public Set<String> words = new HashSet<>();
    public List<Muzzle.Cube> cubes = new ArrayList<>();
    /** Diisi setelah decode; tidak ikut dikirim. */
    public List<Muzzle.Quad> quads = List.of();

    /** Kalau terlalu besar, model moncong tidak disertakan (penerima memakai model bawaan). */
    public byte[] encode() {
        byte[] data = encode(furry);
        return data.length <= MAX_BYTES ? data : encode(false);
    }

    private byte[] encode(boolean withCubes) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(new DeflaterOutputStream(bytes))) {
            // versi 2 hanya dipakai kalau ada kubus berputar, supaya mod versi lama tetap bisa membaca sisanya
            boolean turned = withCubes && cubes.stream().limit(MAX_CUBES).anyMatch(Muzzle.Cube::rotated);
            out.writeByte(turned ? VERSION_ROTATED : VERSION);
            out.writeBoolean(furry);
            out.writeBoolean(front);
            for (int v : new int[] {x, y, size, upper, lower, z1, z2, ie, uo, m, ng}) out.writeShort(v);
            out.writeFloat(offsetX);
            out.writeFloat(offsetY);
            var sorted = new TreeMap<String, int[]>(shapes);
            sorted.entrySet().removeIf(e -> e.getValue().length != SHAPE_PIXELS || e.getKey().length() > 8);
            int count = Math.min(MAX_ITEMS, sorted.size());
            out.writeByte(count);
            for (var entry : sorted.entrySet()) {
                if (count-- == 0) break;
                out.writeUTF(entry.getKey());
                for (int pixel : entry.getValue()) out.writeInt(pixel);
            }
            var names = new TreeSet<String>(words);
            names.removeIf(word -> word.length() > 8);
            int left = Math.min(MAX_ITEMS, names.size());
            out.writeByte(left);
            for (String word : names) {
                if (left-- == 0) break;
                out.writeUTF(word);
            }
            int boxes = withCubes ? Math.min(MAX_CUBES, cubes.size()) : 0;
            out.writeByte(boxes);
            for (int i = 0; i < boxes; i++) {
                Muzzle.Cube c = cubes.get(i);
                out.writeUTF(c.name.length() > 32 ? c.name.substring(0, 32) : c.name);
                out.writeByte(c.group);
                for (double v : new double[] {c.x, c.y, c.z, c.w, c.h, c.d}) out.writeFloat((float) v);
                if (turned) {
                    for (double v : new double[] {c.rx, c.ry, c.rz, c.px, c.py, c.pz}) out.writeFloat((float) v);
                }
                for (int[] face : c.faces) {
                    for (int pixel : face) out.writeInt(pixel);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** Data berasal dari pemain lain: semua angka dibatasi, data rusak melempar IOException. */
    public static Look decode(byte[] data) throws IOException {
        if (data.length > MAX_BYTES) throw new IOException("terlalu besar");
        var in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(data)));
        int version = in.readByte();
        if (version != VERSION && version != VERSION_ROTATED) throw new IOException("versi tidak dikenal");
        var look = new Look();
        look.furry = in.readBoolean();
        look.front = in.readBoolean();
        look.x = clamp(in.readShort(), -8, 8);
        look.y = clamp(in.readShort(), -8, 8);
        look.size = clamp(in.readShort(), 30, 150);
        look.upper = clamp(in.readShort(), 0, 12);
        look.lower = clamp(in.readShort(), 0, 90);
        look.z1 = clamp(in.readShort(), -8, 8);
        look.z2 = clamp(in.readShort(), -8, 8);
        look.ie = clamp(in.readShort(), 0, 40);
        look.uo = clamp(in.readShort(), 0, 40);
        look.m = clamp(in.readShort(), 0, 40);
        look.ng = clamp(in.readShort(), 0, 40);
        look.offsetX = (float) number(in.readFloat(), -8, 8);
        look.offsetY = (float) number(in.readFloat(), -8, 8);
        for (int i = count(in, MAX_ITEMS); i > 0; i--) {
            String name = in.readUTF();
            int[] px = new int[SHAPE_PIXELS];
            for (int p = 0; p < px.length; p++) px[p] = in.readInt();
            look.shapes.put(name, px);
        }
        for (int i = count(in, MAX_ITEMS); i > 0; i--) look.words.add(in.readUTF());
        for (int i = count(in, MAX_CUBES); i > 0; i--) {
            String name = in.readUTF();
            int group = in.readByte() == 2 ? 2 : 1;
            var cube = new Muzzle.Cube(name, group,
                    number(in.readFloat(), -16, 16), number(in.readFloat(), -16, 16), number(in.readFloat(), -16, 16),
                    number(in.readFloat(), 0, 16), number(in.readFloat(), 0, 16), number(in.readFloat(), 0, 16));
            if (version == VERSION_ROTATED) {
                cube.rx = number(in.readFloat(), -360, 360);
                cube.ry = number(in.readFloat(), -360, 360);
                cube.rz = number(in.readFloat(), -360, 360);
                cube.px = number(in.readFloat(), -32, 32);
                cube.py = number(in.readFloat(), -32, 32);
                cube.pz = number(in.readFloat(), -32, 32);
            }
            for (int[] face : cube.faces) {
                for (int p = 0; p < face.length; p++) face[p] = in.readInt();
            }
            look.cubes.add(cube);
        }
        look.quads = Muzzle.quads(look.cubes);
        return look;
    }

    private static int count(DataInputStream in, int max) throws IOException {
        int n = in.readUnsignedByte();
        if (n > max) throw new IOException("jumlah tidak wajar");
        return n;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static double number(double v, double min, double max) {
        return Double.isNaN(v) ? 0 : Math.max(min, Math.min(max, v));
    }
}
