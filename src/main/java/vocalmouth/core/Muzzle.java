package vocalmouth.core;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Model moncong dari file .bbmodel Blockbench, dipecah menjadi kotak warna.
 * Koordinat keluaran = ruang kepala Minecraft dalam pixel: y ke bawah, dagu y = 0, wajah z = -4.
 */
public final class Muzzle {
    /** group: 1 = atas, 2 = bawah. points = 4 sudut x,y,z. */
    public record Quad(int group, float[] points, float[] normal, int argb) {}

    private static final String[] FACES = {"north", "south", "east", "west", "up", "down"};
    private static final float HINGE_Y = -1, HINGE_Z = -4;

    private record Texture(BufferedImage image, double width, double height, String uuid) {}

    private Muzzle() {}

    public static List<Quad> read(String bbmodel) {
        Map<?, ?> root = (Map<?, ?>) Json.parse(bbmodel);
        Map<?, ?> resolution = map(root.get("resolution"));
        List<Texture> textures = new ArrayList<>();
        for (Object o : list(root.get("textures"))) textures.add(texture(map(o), resolution));
        Map<Object, Map<?, ?>> elements = new HashMap<>();
        for (Object o : list(root.get("elements"))) elements.put(map(o).get("uuid"), map(o));
        Map<Object, Object> groupNames = new HashMap<>();
        for (Object o : list(root.get("groups"))) groupNames.put(map(o).get("uuid"), map(o).get("name"));

        List<Quad> out = new ArrayList<>();
        int[] cubes = {0};
        for (Object node : list(root.get("outliner"))) walk(node, 0, elements, groupNames, textures, out, cubes);
        if (out.isEmpty()) throw new IllegalArgumentException("Tidak ada kubus bertekstur di grup1 atau grup2");
        return out;
    }

    private static void walk(Object node, int group, Map<Object, Map<?, ?>> elements, Map<Object, Object> groupNames,
            List<Texture> textures, List<Quad> out, int[] cubes) {
        if (node instanceof String id) {
            Map<?, ?> element = elements.get(id);
            if (group != 0 && element != null && cubes[0]++ < 128) cube(element, group, textures, out);
            return;
        }
        Map<?, ?> folder = map(node);
        Object name = folder.get("name") != null ? folder.get("name") : groupNames.get(folder.get("uuid"));
        int next = "grup1".equalsIgnoreCase(String.valueOf(name)) ? 1
                : "grup2".equalsIgnoreCase(String.valueOf(name)) ? 2 : group;
        for (Object child : list(folder.get("children"))) walk(child, next, elements, groupNames, textures, out, cubes);
    }

    private static void cube(Map<?, ?> element, int group, List<Texture> textures, List<Quad> out) {
        double[] a = numbers(element.get("from"), 3), b = numbers(element.get("to"), 3);
        double x1 = Math.min(a[0], b[0]), y1 = Math.min(a[1], b[1]), z1 = Math.min(a[2], b[2]);
        double x2 = Math.max(a[0], b[0]), y2 = Math.max(a[1], b[1]), z2 = Math.max(a[2], b[2]);
        Map<?, ?> faces = map(element.get("faces"));
        for (String name : FACES) {
            Map<?, ?> face = map(faces.get(name));
            Texture t = find(textures, face.get("texture"));
            if (t == null || face.get("uv") == null) continue;
            // sudut kiri-atas, arah kanan, arah bawah (dilihat dari luar kubus)
            double[][] p = switch (name) {
                case "north" -> new double[][] {{x2, y2, z1}, {x1 - x2, 0, 0}, {0, y1 - y2, 0}, {0, 0, -1}};
                case "south" -> new double[][] {{x1, y2, z2}, {x2 - x1, 0, 0}, {0, y1 - y2, 0}, {0, 0, 1}};
                case "east" -> new double[][] {{x2, y2, z2}, {0, 0, z1 - z2}, {0, y1 - y2, 0}, {1, 0, 0}};
                case "west" -> new double[][] {{x1, y2, z1}, {0, 0, z2 - z1}, {0, y1 - y2, 0}, {-1, 0, 0}};
                case "up" -> new double[][] {{x1, y2, z1}, {x2 - x1, 0, 0}, {0, 0, z2 - z1}, {0, 1, 0}};
                default -> new double[][] {{x1, y1, z2}, {x2 - x1, 0, 0}, {0, 0, z1 - z2}, {0, -1, 0}};
            };
            double[] uv = numbers(face.get("uv"), 4);
            double kx = t.image.getWidth() / t.width, ky = t.image.getHeight() / t.height;
            int columns = cells((uv[2] - uv[0]) * kx), rows = cells((uv[3] - uv[1]) * ky);
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    int tx = pixel((uv[0] + (uv[2] - uv[0]) * (column + .5) / columns) * kx, t.image.getWidth());
                    int ty = pixel((uv[1] + (uv[3] - uv[1]) * (row + .5) / rows) * ky, t.image.getHeight());
                    int argb = t.image.getRGB(tx, ty);
                    if ((argb >>> 24) < 128) continue;
                    float[] points = new float[12];
                    int[][] corners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
                    for (int c = 0; c < 4; c++) {
                        double u = (column + corners[c][0]) / (double) columns, v = (row + corners[c][1]) / (double) rows;
                        double[] q = new double[3];
                        for (int k = 0; k < 3; k++) q[k] = p[0][k] + p[1][k] * u + p[2][k] * v;
                        // Blockbench (kepala y 24..32) ke ruang kepala game
                        points[c * 3] = (float) -q[0];
                        points[c * 3 + 1] = (float) (24 - q[1]);
                        points[c * 3 + 2] = (float) q[2];
                    }
                    float[] normal = {(float) -p[3][0], (float) -p[3][1], (float) p[3][2]};
                    out.add(new Quad(group, points, normal, argb | 0xFF000000));
                }
            }
        }
    }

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

    private static int cells(double size) { return (int) Math.max(1, Math.min(32, Math.round(Math.abs(size)))); }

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
