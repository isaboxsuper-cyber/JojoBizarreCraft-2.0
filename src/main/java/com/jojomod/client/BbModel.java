package com.jojomod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Le um .bbmodel do Blockbench (cubos + malhas) direto do JAR e gera os quads para renderizar.
 * Coordenadas ficam nas mesmas unidades do Blockbench (1/16 de bloco).
 */
public final class BbModel {
    public static final class Quad {
        public final float[] x = new float[4], y = new float[4], z = new float[4], u = new float[4], v = new float[4];
        public float nx, ny, nz;
        public int tex = 0;
    }

    public static final class Element {
        public float ox, oy, oz, rx, ry, rz;
        public final List<Quad> quads = new ArrayList<>();
    }

    public static final class Node {
        public final String key;
        public float ox, oy, oz, rx, ry, rz;
        public final List<Node> children = new ArrayList<>();
        public final List<Element> elements = new ArrayList<>();
        Node(String key) { this.key = key; }
    }

    public final Node root = new Node("root");
    private float texW = 64, texH = 64;
    private final List<float[]> texSize = new ArrayList<>();
    public int textureCount = 1;
    private final Map<String, JsonObject> elementsById = new HashMap<>();
    private final Map<String, JsonObject> groupsById = new HashMap<>();

    public static BbModel load(String standId) {
        try (InputStream in = BbModel.class.getResourceAsStream("/assets/jojomod/stands/" + standId + ".json")) {
            if (in == null) return null;
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            BbModel m = new BbModel();
            m.parse(o);
            return m;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void parse(JsonObject o) {
        if (o.has("resolution")) {
            JsonObject r = o.getAsJsonObject("resolution");
            texW = r.get("width").getAsFloat();
            texH = r.get("height").getAsFloat();
        }
        if (o.has("textures")) {
            for (JsonElement te : o.getAsJsonArray("textures")) {
                JsonObject t = te.getAsJsonObject();
                float w = t.has("uv_width") && !t.get("uv_width").isJsonNull() ? t.get("uv_width").getAsFloat() : texW;
                float h = t.has("uv_height") && !t.get("uv_height").isJsonNull() ? t.get("uv_height").getAsFloat() : texH;
                texSize.add(new float[]{w, h});
            }
            textureCount = Math.max(1, texSize.size());
        }
        for (JsonElement e : o.getAsJsonArray("elements")) {
            JsonObject eo = e.getAsJsonObject();
            elementsById.put(eo.get("uuid").getAsString(), eo);
        }
        if (o.has("groups")) {
            for (JsonElement g : o.getAsJsonArray("groups")) {
                if (g.isJsonObject()) groupsById.put(g.getAsJsonObject().get("uuid").getAsString(), g.getAsJsonObject());
            }
        }
        walk(root, o.getAsJsonArray("outliner"));
    }

    private float uvW(int tex) { return tex >= 0 && tex < texSize.size() ? texSize.get(tex)[0] : texW; }
    private float uvH(int tex) { return tex >= 0 && tex < texSize.size() ? texSize.get(tex)[1] : texH; }

    private static String keyOf(String name) {
        return name.toLowerCase().replace(' ', '_');
    }

    private void walk(Node parent, JsonArray children) {
        for (JsonElement c : children) {
            if (c.isJsonPrimitive()) {
                JsonObject eo = elementsById.get(c.getAsString());
                if (eo != null) addElement(parent, eo);
            } else if (c.isJsonObject()) {
                JsonObject go = c.getAsJsonObject();
                JsonObject info = groupsById.get(go.get("uuid").getAsString());
                String name = info != null && info.has("name") ? info.get("name").getAsString() : "group";
                Node n = new Node(keyOf(name));
                if (info != null) {
                    float[] org = arr(info, "origin");
                    float[] rot = arr(info, "rotation");
                    n.ox = org[0]; n.oy = org[1]; n.oz = org[2];
                    n.rx = rot[0]; n.ry = rot[1]; n.rz = rot[2];
                }
                parent.children.add(n);
                walk(n, go.getAsJsonArray("children"));
            }
        }
    }

    private static float[] arr(JsonObject o, String key) {
        float[] r = new float[3];
        if (o.has(key) && o.get(key).isJsonArray()) {
            JsonArray a = o.getAsJsonArray(key);
            for (int i = 0; i < 3 && i < a.size(); i++) r[i] = a.get(i).getAsFloat();
        }
        return r;
    }

    private void addElement(Node parent, JsonObject eo) {
        if (eo.has("visibility") && !eo.get("visibility").getAsBoolean()) return;
        if (eo.has("export") && !eo.get("export").getAsBoolean()) return;
        String type = eo.get("type").getAsString();
        Element el = new Element();
        float[] org = arr(eo, "origin");
        float[] rot = arr(eo, "rotation");
        el.ox = org[0]; el.oy = org[1]; el.oz = org[2];
        el.rx = rot[0]; el.ry = rot[1]; el.rz = rot[2];

        if (type.equals("cube")) buildCube(el, eo);
        else if (type.equals("mesh")) buildMesh(el, eo);
        else return;
        if (!el.quads.isEmpty()) parent.elements.add(el);
    }

    private void buildCube(Element el, JsonObject eo) {
        float[] from = arr(eo, "from");
        float[] to = arr(eo, "to");
        float inf = eo.has("inflate") && !eo.get("inflate").isJsonNull() ? eo.get("inflate").getAsFloat() : 0F;
        float x0 = from[0] - inf, y0 = from[1] - inf, z0 = from[2] - inf;
        float x1 = to[0] + inf, y1 = to[1] + inf, z1 = to[2] + inf;
        JsonObject faces = eo.getAsJsonObject("faces");
        if (faces == null) return;

        for (String name : new String[]{"north", "south", "east", "west", "up", "down"}) {
            if (!faces.has(name)) continue;
            JsonObject f = faces.getAsJsonObject(name);
            if (!f.has("texture") || f.get("texture").isJsonNull() || !f.has("uv")) continue;
            JsonArray uv = f.getAsJsonArray("uv");
            int ti = f.get("texture").getAsInt();
            float u1 = uv.get(0).getAsFloat() / uvW(ti), v1 = uv.get(1).getAsFloat() / uvH(ti);
            float u2 = uv.get(2).getAsFloat() / uvW(ti), v2 = uv.get(3).getAsFloat() / uvH(ti);

            Quad q = new Quad();
            q.tex = ti;
            // cantos: superior-esquerdo, inferior-esquerdo, inferior-direito, superior-direito (visto de fora)
            switch (name) {
                case "north" -> { set(q, 0, x1, y1, z0); set(q, 1, x1, y0, z0); set(q, 2, x0, y0, z0); set(q, 3, x0, y1, z0); q.nz = -1; }
                case "south" -> { set(q, 0, x0, y1, z1); set(q, 1, x0, y0, z1); set(q, 2, x1, y0, z1); set(q, 3, x1, y1, z1); q.nz = 1; }
                case "east" -> { set(q, 0, x1, y1, z1); set(q, 1, x1, y0, z1); set(q, 2, x1, y0, z0); set(q, 3, x1, y1, z0); q.nx = 1; }
                case "west" -> { set(q, 0, x0, y1, z0); set(q, 1, x0, y0, z0); set(q, 2, x0, y0, z1); set(q, 3, x0, y1, z1); q.nx = -1; }
                case "up" -> { set(q, 0, x0, y1, z0); set(q, 1, x0, y1, z1); set(q, 2, x1, y1, z1); set(q, 3, x1, y1, z0); q.ny = 1; }
                default -> { set(q, 0, x0, y0, z1); set(q, 1, x0, y0, z0); set(q, 2, x1, y0, z0); set(q, 3, x1, y0, z1); q.ny = -1; }
            }
            q.u[0] = u1; q.v[0] = v1;
            q.u[1] = u1; q.v[1] = v2;
            q.u[2] = u2; q.v[2] = v2;
            q.u[3] = u2; q.v[3] = v1;
            el.quads.add(q);
        }
    }

    private static void set(Quad q, int i, float x, float y, float z) {
        q.x[i] = x; q.y[i] = y; q.z[i] = z;
    }

    private void buildMesh(Element el, JsonObject eo) {
        JsonObject verts = eo.getAsJsonObject("vertices");
        JsonObject faces = eo.getAsJsonObject("faces");
        if (verts == null || faces == null) return;

        for (Map.Entry<String, JsonElement> fe : faces.entrySet()) {
            JsonObject f = fe.getValue().getAsJsonObject();
            if (!f.has("texture") || f.get("texture").isJsonNull()) continue;
            JsonArray keys = f.getAsJsonArray("vertices");
            JsonObject uvs = f.getAsJsonObject("uv");
            int n = keys.size();
            if (n < 3) continue;

            Quad q = new Quad();
            int ti = f.get("texture").getAsInt();
            q.tex = ti;
            for (int i = 0; i < 4; i++) {
                String k = keys.get(Math.min(i, n - 1)).getAsString();
                JsonArray p = verts.getAsJsonArray(k);
                JsonArray uv = uvs.getAsJsonArray(k);
                q.x[i] = el.ox + p.get(0).getAsFloat();
                q.y[i] = el.oy + p.get(1).getAsFloat();
                q.z[i] = el.oz + p.get(2).getAsFloat();
                q.u[i] = uv.get(0).getAsFloat() / uvW(ti);
                q.v[i] = uv.get(1).getAsFloat() / uvH(ti);
            }
            // normal pelo produto vetorial
            float ax = q.x[1] - q.x[0], ay = q.y[1] - q.y[0], az = q.z[1] - q.z[0];
            float bx = q.x[2] - q.x[0], by = q.y[2] - q.y[0], bz = q.z[2] - q.z[0];
            float cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx;
            float len = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
            if (len > 1e-5F) { q.nx = cx / len; q.ny = cy / len; q.nz = cz / len; } else { q.ny = 1; }
            el.quads.add(q);
        }
    }
}
