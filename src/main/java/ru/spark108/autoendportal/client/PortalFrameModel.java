package ru.spark108.autoendportal.client;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

/** The gate OBJ uses a single atlas and named groups of textured triangles. */
record PortalFrameModel(float[] frame, float[] surface, float[] active, float[] halo) {
    static PortalFrameModel read(BufferedReader input) throws IOException {
        FloatArrayList positions = new FloatArrayList();
        FloatArrayList texCoords = new FloatArrayList();
        Map<String, FloatArrayList> groups = Map.of("frame", new FloatArrayList(), "surface", new FloatArrayList(),
                "active", new FloatArrayList(), "halo", new FloatArrayList());
        FloatArrayList group = null;
        String line;
        while ((line = input.readLine()) != null) {
            String[] fields = line.strip().split("\\s+");
            switch (fields[0]) {
                case "v" -> {
                    positions.add(Float.parseFloat(fields[1]));
                    positions.add(Float.parseFloat(fields[2]));
                    positions.add(Float.parseFloat(fields[3]));
                }
                case "vt" -> {
                    texCoords.add(Float.parseFloat(fields[1]));
                    texCoords.add(1.0F - Float.parseFloat(fields[2]));
                }
                case "g" -> group = groups.get(fields[1]);
                case "f" -> {
                    if (group == null) {
                        continue;
                    }
                    // Triangulate a polygon fan. Keep the two windings of the vortex.
                    for (int i = 3; i < fields.length && !fields[i].startsWith("#"); i++) {
                        vertex(group, fields[1], positions, texCoords);
                        vertex(group, fields[i - 1], positions, texCoords);
                        vertex(group, fields[i], positions, texCoords);
                    }
                }
            }
        }
        for (var entry : groups.entrySet()) {
            if (entry.getValue().isEmpty()) {
                throw new IOException("Missing end_gate.obj group: " + entry.getKey());
            }
        }
        return new PortalFrameModel(groups.get("frame").toFloatArray(), groups.get("surface").toFloatArray(),
                groups.get("active").toFloatArray(), groups.get("halo").toFloatArray());
    }

    private static void vertex(FloatArrayList output, String vertex, FloatArrayList positions, FloatArrayList texCoords) {
        int slash = vertex.indexOf('/');
        int end = vertex.indexOf('/', slash + 1);
        int p = (Integer.parseInt(vertex, 0, slash, 10) - 1) * 3;
        int t = (Integer.parseInt(vertex, slash + 1, end < 0 ? vertex.length() : end, 10) - 1) * 2;
        output.add(positions.getFloat(p));
        output.add(positions.getFloat(p + 1));
        output.add(positions.getFloat(p + 2));
        output.add(texCoords.getFloat(t));
        output.add(texCoords.getFloat(t + 1));
    }
}
