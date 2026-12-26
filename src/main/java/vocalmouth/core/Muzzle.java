package vocalmouth.core;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;

/**
 * Model moncong: daftar kubus yang bisa diedit, dibaca dan ditulis sebagai .bbmodel Blockbench.
 * Koordinat kubus sama dengan halaman uji (pixel kepala, y ke atas, wajah z = +4).
 * Koordinat Quad = ruang kepala Minecraft: y ke bawah, dagu y = 0, wajah z = -4.
 */
public final class Muzzle {
    /** group: 1 = atas, 2 = bawah. points = 4 sudut x,y,z. */
    public record Quad(int group, float[] points, float[] normal, int argb) {}

    /** Urutan sisi pada Cube.faces. */
    public static final String[] SIDES = {"depan", "belakang", "kanan", "kiri", "atas", "bawah"};
    private static final String[] BB = {"north", "south", "west", "east", "up", "down"};
    private static final float HINGE_Y = -1, HINGE_Z = -4;

    public static final class Cube {
        public final String name;
        public final int group;
        public double x, y, z, w, h, d;
        /** Rotasi Blockbench (derajat) dan titik putarnya, relatif terhadap tengah kubus, ruang Blockbench. */
        public double rx, ry, rz, px, py, pz;
        /** Pixel ARGB per sisi, 0 = transparan; dilihat dari luar, baris atas dulu. */
        public final int[][] faces = new int[6][];

        public Cube(String name, int group, double x, double y, double z, double w, double h, double d) {
            this.name = name;
            this.group = group;
            this.x = x;
            this.y = y;
            this.z = z;
            this.w = w;
            this.h = h;
            this.d = d;
            for (int side = 0; side < 6; side++) faces[side] = new int[columns(side) * rows(side)];
        }

        public boolean rotated() { return rx != 0 || ry != 0 || rz != 0; }

        public int columns(int side) { return pixels(side == 2 || side == 3 ? d : w); }

        public int rows(int side) { return pixels(side >= 4 ? d : h); }

        private static int pixels(double size) { return (int) Math.max(1, Math.min(32, Math.round(size * 2))); }

        /** Mengubah ukuran tanpa membuang lukisan. */
        public void resize(double nw, double nh, double nd) {
            int[] oldColumns = new int[6], oldRows = new int[6];
            for (int s = 0; s < 6; s++) {
                oldColumns[s] = columns(s);
                oldRows[s] = rows(s);
            }
            w = nw;
            h = nh;
            d = nd;
            for (int s = 0; s < 6; s++) {
                int[] out = new int[columns(s) * rows(s)];
                for (int r = 0; r < rows(s); r++) {
                    for (int c = 0; c < columns(s); c++) {
                        out[r * columns(s) + c] = faces[s][r * oldRows[s] / rows(s) * oldColumns[s] + c * oldColumns[s] / columns(s)];
                    }
                }
                faces[s] = out;
            }
        }
    }

    private record Texture(BufferedImage image, double width, double height, String uuid) {}

    private Muzzle() {}

    public static List<Quad> read(String bbmodel) {
        return quads(load(bbmodel));
    }

    public static List<Cube> load(String bbmodel) {
        Map<?, ?> root = map(Json.parse(bbmodel));
        Map<?, ?> resolution = map(root.get("resolution"));
        List<Texture> textures = new ArrayList<>();
        for (Object o : list(root.get("textures"))) textures.add(texture(map(o), resolution));
        Map<Object, Map<?, ?>> elements = new HashMap<>();
        for (Object o : list(root.get("elements"))) elements.put(map(o).get("uuid"), map(o));
        Map<Object, Object> groupNames = new HashMap<>();
        for (Object o : list(root.get("groups"))) groupNames.put(map(o).get("uuid"), map(o).get("name"));

        List<Cube> out = new ArrayList<>();
        for (Object node : list(root.get("outliner"))) walk(node, 0, elements, groupNames, textures, out);
        if (out.isEmpty()) throw new IllegalArgumentException("Tidak ada kubus di grup1 atau grup2");
        return out;
    }

    private static void walk(Object node, int group, Map<Object, Map<?, ?>> elements, Map<Object, Object> groupNames,
            List<Texture> textures, List<Cube> out) {
        if (node instanceof String id) {
            Map<?, ?> element = elements.get(id);
            // mesh, locator, dan tipe lain tidak punya from/to, jadi dilewati
            if (group != 0 && element != null && element.get("from") != null && element.get("to") != null && out.size() < 128) {
                out.add(cube(element, group, textures));
            }
            return;
        }
        Map<?, ?> folder = map(node);
        Object name = folder.get("name") != null ? folder.get("name") : groupNames.get(folder.get("uuid"));
        int next = "grup1".equalsIgnoreCase(String.valueOf(name)) ? 1
                : "grup2".equalsIgnoreCase(String.valueOf(name)) ? 2 : group;
        for (Object child : list(folder.get("children"))) walk(child, next, elements, groupNames, textures, out);
    }

    private static Cube cube(Map<?, ?> element, int group, List<Texture> textures) {
        double[] a = numbers(element.get("from"), 3), b = numbers(element.get("to"), 3);
        String name = String.valueOf(element.get("name")).replaceAll("[^\\w -]", "");
        Cube cube = new Cube(name.isEmpty() ? "kubus" : name, group,
                -Math.max(a[0], b[0]), Math.min(a[1], b[1]) - 28, -Math.max(a[2], b[2]),
                Math.max(.1, Math.abs(b[0] - a[0])), Math.max(.1, Math.abs(b[1] - a[1])), Math.max(.1, Math.abs(b[2] - a[2])));
        if (element.get("rotation") != null) {
            double[] turn = numbers(element.get("rotation"), 3);
            double[] origin = element.get("origin") != null ? numbers(element.get("origin"), 3) : new double[3];
            cube.rx = turn[0];
            cube.ry = turn[1];
            cube.rz = turn[2];
            if (cube.rotated()) {
                cube.px = origin[0] - (a[0] + b[0]) / 2;
                cube.py = origin[1] - (a[1] + b[1]) / 2;
                cube.pz = origin[2] - (a[2] + b[2]) / 2;
            }
        }
        Map<?, ?> faces = map(element.get("faces"));
        for (int side = 0; side < 6; side++) {
            Map<?, ?> face = map(faces.get(BB[side]));
            Texture t = find(textures, face.get("texture"));
            if (t == null || face.get("uv") == null) continue;
            double[] uv = numbers(face.get("uv"), 4);
            double kx = t.image.getWidth() / t.width, ky = t.image.getHeight() / t.height;
            int columns = cube.columns(side), rows = cube.rows(side);
            // putaran tekstur per sisi di Blockbench (searah jarum jam)
            int spin = face.get("rotation") instanceof Double r ? Math.floorMod(r.intValue(), 360) : 0;
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    double u = (column + .5) / columns, v = (row + .5) / rows;
                    double s = spin == 90 ? v : spin == 180 ? 1 - u : spin == 270 ? 1 - v : u;
                    double q = spin == 90 ? 1 - u : spin == 180 ? 1 - v : spin == 270 ? u : v;
                    int tx = pixel((uv[0] + (uv[2] - uv[0]) * s) * kx, t.image.getWidth());
                    int ty = pixel((uv[1] + (uv[3] - uv[1]) * q) * ky, t.image.getHeight());
                    int argb = t.image.getRGB(tx, ty);
                    int index = row * columns + column;
                    // sisi atas/bawah di Blockbench terputar 180 derajat terhadap halaman uji
                    if (side >= 4) index = rows * columns - 1 - index;
                    cube.faces[side][index] = (argb >>> 24) < 128 ? 0 : argb | 0xFF000000;
                }
            }
        }
        return cube;
    }

    private static int[] turned(Cube cube, int side) {
        int[] px = cube.faces[side];
        if (side < 4) return px;
        int[] out = new int[px.length];
        for (int i = 0; i < px.length; i++) out[i] = px[px.length - 1 - i];
        return out;
    }

    public static List<Quad> quads(List<Cube> cubes) {
        List<Quad> out = new ArrayList<>();
        for (Cube cube : cubes) {
            double x1 = -(cube.x + cube.w), x2 = -cube.x, y1 = cube.y + 28, y2 = y1 + cube.h;
            double z1 = -(cube.z + cube.d), z2 = -cube.z;
            for (int side = 0; side < 6; side++) {
                // sudut kiri-atas, arah kanan, arah bawah, normal (ruang Blockbench, dilihat dari luar)
                double[][] p = switch (side) {
                    case 0 -> new double[][] {{x2, y2, z1}, {x1 - x2, 0, 0}, {0, y1 - y2, 0}, {0, 0, -1}};
                    case 1 -> new double[][] {{x1, y2, z2}, {x2 - x1, 0, 0}, {0, y1 - y2, 0}, {0, 0, 1}};
                    case 2 -> new double[][] {{x1, y2, z1}, {0, 0, z2 - z1}, {0, y1 - y2, 0}, {-1, 0, 0}};
                    case 3 -> new double[][] {{x2, y2, z2}, {0, 0, z1 - z2}, {0, y1 - y2, 0}, {1, 0, 0}};
                    case 4 -> new double[][] {{x1, y2, z1}, {x2 - x1, 0, 0}, {0, 0, z2 - z1}, {0, 1, 0}};
                    default -> new double[][] {{x1, y1, z2}, {x2 - x1, 0, 0}, {0, 0, z1 - z2}, {0, -1, 0}};
                };
                int[] px = turned(cube, side);
                int columns = cube.columns(side), rows = cube.rows(side);
                double[] n = rotate(cube, p[3][0], p[3][1], p[3][2]);
                float[] normal = {(float) -n[0], (float) -n[1], (float) n[2]};
                double[] pivot = {(x1 + x2) / 2 + cube.px, (y1 + y2) / 2 + cube.py, (z1 + z2) / 2 + cube.pz};
                for (int i = 0; i < px.length; i++) {
                    if (px[i] == 0) continue;
                    float[] points = new float[12];
                    int[][] corners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
                    for (int c = 0; c < 4; c++) {
                        double u = (i % columns + corners[c][0]) / (double) columns;
                        double v = (i / columns + corners[c][1]) / (double) rows;
                        double[] q = new double[3];
                        for (int k = 0; k < 3; k++) q[k] = p[0][k] + p[1][k] * u + p[2][k] * v;
                        if (cube.rotated()) {
                            double[] r = rotate(cube, q[0] - pivot[0], q[1] - pivot[1], q[2] - pivot[2]);
                            for (int k = 0; k < 3; k++) q[k] = pivot[k] + r[k];
                        }
                        points[c * 3] = (float) -q[0];
                        points[c * 3 + 1] = (float) (24 - q[1]);
                        points[c * 3 + 2] = (float) q[2];
                    }
                    out.add(new Quad(cube.group, points, normal, px[i]));
                }
            }
        }
        return out;
    }

    /** Urutan Blockbench: putar X dulu, lalu Y, lalu Z. */
    private static double[] rotate(Cube cube, double x, double y, double z) {
        if (!cube.rotated()) return new double[] {x, y, z};
        double a = Math.toRadians(cube.rx), b = Math.toRadians(cube.ry), c = Math.toRadians(cube.rz);
        double y1 = y * Math.cos(a) - z * Math.sin(a), z1 = y * Math.sin(a) + z * Math.cos(a);
        double x2 = x * Math.cos(b) + z1 * Math.sin(b), z2 = z1 * Math.cos(b) - x * Math.sin(b);
        return new double[] {x2 * Math.cos(c) - y1 * Math.sin(c), x2 * Math.sin(c) + y1 * Math.cos(c), z2};
    }

    /** true kalau ada folder yang diputar: rotasi folder tidak dibaca. */
    public static boolean rotatedFolder(String bbmodel) {
        Map<?, ?> root = map(Json.parse(bbmodel));
        List<Object> nodes = new ArrayList<>(list(root.get("outliner")));
        nodes.addAll(list(root.get("groups")));
        for (int i = 0; i < nodes.size() && i < 2000; i++) {
            Map<?, ?> folder = map(nodes.get(i));
            for (Object angle : list(folder.get("rotation"))) if (angle instanceof Double d && d != 0) return true;
            nodes.addAll(list(folder.get("children")));
        }
        return false;
    }

    /** Menulis .bbmodel yang bisa dibuka di Blockbench. Rotasi kubus ikut disimpan. */
    public static String save(List<Cube> cubes) {
        int width = 128, x = 0, y = 0, tall = 0;
        List<int[]> spots = new ArrayList<>();
        for (Cube cube : cubes) {
            for (int side = 0; side < 6; side++) {
                if (x + cube.columns(side) > width) {
                    x = 0;
                    y += tall;
                    tall = 0;
                }
                spots.add(new int[] {x, y});
                x += cube.columns(side);
                tall = Math.max(tall, cube.rows(side));
            }
        }
        int height = Math.max(16, y + tall);
        BufferedImage atlas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        StringBuilder elements = new StringBuilder();
        StringBuilder[] children = {new StringBuilder(), new StringBuilder()};
        int spot = 0;
        for (Cube cube : cubes) {
            String id = UUID.randomUUID().toString();
            StringBuilder faces = new StringBuilder();
            for (int side = 0; side < 6; side++) {
                int[] at = spots.get(spot++), px = turned(cube, side);
                int columns = cube.columns(side), rows = cube.rows(side);
                atlas.setRGB(at[0], at[1], columns, rows, px, 0, columns);
                join(faces).append('"').append(BB[side]).append("\":{\"uv\":[")
                        .append(at[0]).append(',').append(at[1]).append(',')
                        .append(at[0] + columns).append(',').append(at[1] + rows).append("],\"texture\":0}");
            }
            join(elements).append("{\"name\":\"").append(cube.name).append("\",\"type\":\"cube\",\"uuid\":\"").append(id)
                    .append("\",\"box_uv\":false,\"autouv\":0,\"origin\":").append(origin(cube))
                    .append(",\"rotation\":").append(Arrays.toString(new double[] {round(cube.rx), round(cube.ry), round(cube.rz)}))
                    .append(",\"from\":")
                    .append(Arrays.toString(new double[] {round(-(cube.x + cube.w)), round(cube.y + 28), round(-(cube.z + cube.d))}))
                    .append(",\"to\":")
                    .append(Arrays.toString(new double[] {round(-cube.x), round(cube.y + cube.h + 28), round(-cube.z)}))
                    .append(",\"faces\":{").append(faces).append("}}");
            join(children[cube.group - 1]).append('"').append(id).append('"');
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        try {
            ImageIO.write(atlas, "png", png);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        StringBuilder groups = new StringBuilder();
        for (int g = 0; g < 2; g++) {
            join(groups).append("{\"name\":\"grup").append(g + 1).append("\",\"uuid\":\"").append(UUID.randomUUID())
                    .append("\",\"origin\":[0,25,-4],\"isOpen\":true,\"export\":true,\"children\":[").append(children[g]).append("]}");
        }
        return "{\"meta\":{\"format_version\":\"4.5\",\"model_format\":\"free\",\"box_uv\":false},\"name\":\"moncong\","
                + "\"resolution\":{\"width\":" + width + ",\"height\":" + height + "},\"elements\":[" + elements
                + "],\"outliner\":[" + groups + "],\"textures\":[{\"name\":\"moncong.png\",\"id\":\"0\",\"uuid\":\""
                + UUID.randomUUID() + "\",\"width\":" + width + ",\"height\":" + height + ",\"uv_width\":" + width
                + ",\"uv_height\":" + height + ",\"source\":\"data:image/png;base64,"
                + Base64.getEncoder().encodeToString(png.toByteArray()) + "\"}]}";
    }

    private static String origin(Cube c) {
        if (!c.rotated()) return "[0,25,-4]";
        return Arrays.toString(new double[] {round(-(c.x + c.w / 2) + c.px), round(c.y + c.h / 2 + 28 + c.py), round(-(c.z + c.d / 2) + c.pz)});
    }

    private static StringBuilder join(StringBuilder b) { return b.length() == 0 ? b : b.append(','); }

    private static double round(double v) { return Math.round(v * 1000) / 1000.0; }

    /** Posisi sudut setelah mulut membuka. z1/z2 positif = maju. */
    public static float[] move(int group, float x, float y, float z, MuzzlePose pose, float z1, float z2) {
        double angle = Math.toRadians(group == 1 ? -pose.upperDeg() : pose.lowerDeg());
        float sx = group == 1 ? pose.upperScaleX() : pose.lowerScaleX();
        float sz = group == 1 ? 1 : pose.lowerScaleZ();
        double dy = y - HINGE_Y, dz = (z - HINGE_Z) * sz;
        return new float[] {
            x * sx,
            (float) (HINGE_Y + dy * Math.cos(angle) - dz * Math.sin(angle)),
            (float) (HINGE_Z + dy * Math.sin(angle) + dz * Math.cos(angle) - (group == 1 ? z1 : z2))
        };
    }

    private static Texture texture(Map<?, ?> t, Map<?, ?> resolution) {
        String source = String.valueOf(t.get("source"));
        int comma = source.indexOf(',');
        if (!source.startsWith("data:image/png;base64") || comma < 0) return null;
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(source.substring(comma + 1))));
            if (image == null) return null;
            Object w = t.get("uv_width") != null ? t.get("uv_width") : resolution.get("width");
            Object h = t.get("uv_height") != null ? t.get("uv_height") : resolution.get("height");
            return new Texture(image, w instanceof Double d ? d : image.getWidth(), h instanceof Double e ? e : image.getHeight(),
                    String.valueOf(t.get("uuid")));
        } catch (IOException e) {
            return null;
        }
    }

    private static Texture find(List<Texture> textures, Object ref) {
        if (ref instanceof Double d) {
            int n = d.intValue();
            return n >= 0 && n < textures.size() ? textures.get(n) : null;
        }
        for (Texture t : textures) if (t != null && t.uuid.equals(ref)) return t;
        return null;
    }

    private static int pixel(double v, int size) { return (int) Math.max(0, Math.min(size - 1, Math.floor(v))); }

    private static Map<?, ?> map(Object o) { return o instanceof Map<?, ?> m ? m : Map.of(); }

    private static List<?> list(Object o) { return o instanceof List<?> l ? l : List.of(); }

    private static double[] numbers(Object o, int count) {
        List<?> l = list(o);
        double[] out = new double[count];
        for (int k = 0; k < count; k++) out[k] = (Double) l.get(k);
        return out;
    }
}
