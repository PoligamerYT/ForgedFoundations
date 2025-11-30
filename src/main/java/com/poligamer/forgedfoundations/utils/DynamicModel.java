package com.poligamer.forgedfoundations.utils;

import com.poligamer.forgedfoundations.ForgedFoundations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

public class DynamicModel {
    // CPU-side arrays
    public float[] positions; // x,y,z * vertexCount
    public float[] normals;   // x,y,z * vertexCount
    public float[] texcoords; // u,v * vertexCount
    public float[] colors;    // r,g,b,a * vertexCount (alpha drives reveal)
    public int[]   indices;   // triangle indices

    // GL buffer ids
    private int vboPos = 0;
    private int vboNormal = 0;
    private int vboTex = 0;
    private int vboColor = 0;
    private int ebo = 0;
    private int vertexCount = 0;
    private int indexCount = 0;

    // Layering / adjacency
    public int layers = 4; // default number of layers
    private int[] vertexLayer; // layer index per vertex
    private List<List<Integer>> neighbors; // adjacency list per vertex
    private int currentUnlockedLayer = 0;
    private float layerCompletionThreshold = 0.85f; // require 85% revealed to unlock next
    private float revealAlphaThreshold = 0.5f; // alpha considered "revealed"
    private boolean[] layerUnlocked; // bool per layer

    public DynamicModel() {
    }

    public void createBuffers() {
        vertexCount = (positions != null) ? positions.length / 3 : 0;
        indexCount = (indices != null) ? indices.length : 0;

        vboPos = GL15.glGenBuffers();
        vboNormal = GL15.glGenBuffers();
        vboTex = GL15.glGenBuffers();
        vboColor = GL15.glGenBuffers();
        ebo = GL15.glGenBuffers();

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboPos);
        FloatBuffer posBuf = BufferUtils.createFloatBuffer(positions.length);
        posBuf.put(positions).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, posBuf, GL15.GL_STATIC_DRAW);

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboNormal);
        FloatBuffer nBuf = BufferUtils.createFloatBuffer(normals.length);
        nBuf.put(normals).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, nBuf, GL15.GL_STATIC_DRAW);

        if (texcoords != null && texcoords.length > 0) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboTex);
            FloatBuffer tBuf = BufferUtils.createFloatBuffer(texcoords.length);
            tBuf.put(texcoords).flip();
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, tBuf, GL15.GL_STATIC_DRAW);
        } else {
            vboTex = 0;
        }

        colors = new float[vertexCount * 4];
        for (int i = 0; i < vertexCount; i++) {
            int coff = i * 4;
            colors[coff] = 1f;
            colors[coff + 1] = 1f;
            colors[coff + 2] = 1f;
            colors[coff + 3] = 0f;
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboColor);
        FloatBuffer cBuf = BufferUtils.createFloatBuffer(colors.length);
        cBuf.put(colors).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, cBuf, GL15.GL_DYNAMIC_DRAW);

        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);
        IntBuffer iBuf = BufferUtils.createIntBuffer(indices.length);
        iBuf.put(indices).flip();
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, iBuf, GL15.GL_STATIC_DRAW);

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);

        buildAdjacency();
        setupLayers(this.layers, this.layerCompletionThreshold);

        ForgedFoundations.LOG.info("DynamicModel.createBuffers: vcount=" + vertexCount + " icount=" + indexCount);
    }

    public void deleteBuffers() {
        try {
            if (vboPos != 0) GL15.glDeleteBuffers(vboPos);
            if (vboNormal != 0) GL15.glDeleteBuffers(vboNormal);
            if (vboTex != 0) GL15.glDeleteBuffers(vboTex);
            if (vboColor != 0) GL15.glDeleteBuffers(vboColor);
            if (ebo != 0) GL15.glDeleteBuffers(ebo);
        } catch (Exception e) {
            ForgedFoundations.LOG.warn("Error deleting VBOs", e);
        }
    }

    public void render() {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboPos);
        GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
        GL11.glVertexPointer(3, GL11.GL_FLOAT, 0, 0L);

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboNormal);
        GL11.glEnableClientState(GL11.GL_NORMAL_ARRAY);
        GL11.glNormalPointer(GL11.GL_FLOAT, 0, 0L);

        if (vboTex != 0) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboTex);
            GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
            GL11.glTexCoordPointer(2, GL11.GL_FLOAT, 0, 0L);
        }

        if (vboColor != 0) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboColor);
            GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
            GL11.glColorPointer(4, GL11.GL_FLOAT, 0, 0L);
        }

        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);

        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.01f);

        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);
        GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L);

        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
        GL11.glDisableClientState(GL11.GL_NORMAL_ARRAY);
        if (vboTex != 0) GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
        if (vboColor != 0) GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);

        GL11.glDisable(GL11.GL_ALPHA_TEST);

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    public void uploadColorBufferOnly() {
        if (vboColor == 0 || colors == null) {
            return;
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboColor);
        FloatBuffer cBuf = BufferUtils.createFloatBuffer(colors.length);
        cBuf.put(colors).flip();
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, cBuf);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private void buildAdjacency() {
        neighbors = new ArrayList<>();
        for (int i = 0; i < vertexCount; i++) neighbors.add(new ArrayList<Integer>());

        for (int i = 0; i < indices.length; i += 3) {
            int a = indices[i], b = indices[i+1], c = indices[i+2];
            addNeighbor(a, b); addNeighbor(a, c);
            addNeighbor(b, a); addNeighbor(b, c);
            addNeighbor(c, a); addNeighbor(c, b);
        }
    }

    private void addNeighbor(int v, int n) {
        List<Integer> list = neighbors.get(v);
        if (!list.contains(n)) list.add(n);
    }

    public void setupLayers(int layers, float completionThreshold) {
        if (positions == null) return;
        this.layers = Math.max(1, layers);
        this.layerCompletionThreshold = completionThreshold;
        vertexLayer = new int[vertexCount];
        layerUnlocked = new boolean[this.layers];

        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < vertexCount; i++) {
            float y = positions[i*3 + 1];
            if (y < minY) minY = y;
            if (y > maxY) maxY = y;
        }
        if (maxY <= minY) maxY = minY + 1e-3f;
        float band = (maxY - minY) / (float)this.layers;

        for (int i = 0; i < vertexCount; i++) {
            float y = positions[i*3 + 1];
            int li = (int)((y - minY) / band);
            if (li < 0) li = 0;
            if (li >= this.layers) li = this.layers - 1;
            vertexLayer[i] = li;
        }

        for (int i = 0; i < this.layers; i++) layerUnlocked[i] = false;
        currentUnlockedLayer = 0;
        layerUnlocked[0] = true;

        ForgedFoundations.LOG.info("setupLayers: layers=" + this.layers + " minY=" + minY + " maxY=" + maxY);
    }

    public void unlockNextLayer() {
        if (currentUnlockedLayer < layers - 1) {
            currentUnlockedLayer++;
            layerUnlocked[currentUnlockedLayer] = true;
            ForgedFoundations.LOG.info("Layer unlocked: " + currentUnlockedLayer);
        }
    }

    private float computeLayerCompletion(int layerIndex) {
        int total = 0, revealed = 0;
        for (int i = 0; i < vertexCount; i++) {
            if (vertexLayer[i] == layerIndex) {
                total++;
                int coff = i*4;
                if (colors[coff+3] >= revealAlphaThreshold) revealed++;
            }
        }
        return total > 0 ? (float)revealed / (float)total : 0f;
    }

    public void applyImpact(float ix, float iy, float iz, float radius, float revealStrength) {
        if (colors == null || positions == null || vertexLayer == null) return;
        int affected = 0;

        for (int i = 0; i < vertexCount; i++) {
            int vLayer = vertexLayer[i];
            if (!layerUnlocked[vLayer]) continue;
            if (vLayer != currentUnlockedLayer) continue;

            int coff = i * 4;
            int poff = i * 3;
            float vx = positions[poff], vy = positions[poff+1], vz = positions[poff+2];
            float dx = vx - ix, dy = vy - iy, dz = vz - iz;
            float dist = (float)Math.sqrt(dx*dx + dy*dy + dz*dz);
            if (dist < radius) {
                float t = 1.0f - (dist / radius);
                float fall = t * t * (3.0f - 2.0f * t);
                float revealAmount = Math.min(1.0f, colors[coff+3] + fall * revealStrength);
                colors[coff+3] = Math.max(colors[coff+3], revealAmount);
                affected++;
            }
        }

        propagateReveal(currentUnlockedLayer, 3, 0.5f);

        uploadColorBufferOnly();

        float comp = computeLayerCompletion(currentUnlockedLayer);

        if (comp >= layerCompletionThreshold) {
            if (currentUnlockedLayer < layers - 1) {
                currentUnlockedLayer++;
                layerUnlocked[currentUnlockedLayer] = true;

                preRevealNewLayerBorder(currentUnlockedLayer, 0.15f);
                uploadColorBufferOnly();
            }
        }
    }

    private void propagateReveal(int layerIndex, int iterations, float edgeInfluence) {
        if (neighbors == null || colors == null) return;
        float[] temp = new float[vertexCount];
        for (int iter = 0; iter < iterations; iter++) {
            for (int v = 0; v < vertexCount; v++) {
                if (vertexLayer[v] != layerIndex) {
                    temp[v] = colors[v*4 + 3];
                    continue;
                }
                List<Integer> neigh = neighbors.get(v);
                if (neigh.isEmpty()) {
                    temp[v] = colors[v*4 + 3];
                    continue;
                }
                float sum = 0f;
                int count = 0;
                for (int n : neigh) {
                    if (vertexLayer[n] == layerIndex) {
                        sum += colors[n*4 + 3];
                        count++;
                    }
                }
                if (count == 0) {
                    temp[v] = colors[v*4 + 3];
                } else {
                    float avg = sum / (float)count;
                    float newAlpha = Math.max(colors[v*4 + 3], avg * edgeInfluence);
                    temp[v] = newAlpha;
                }
            }
            for (int v = 0; v < vertexCount; v++) {
                colors[v*4 + 3] = temp[v];
            }
        }
    }

    private void preRevealNewLayerBorder(int newLayerIndex, float initialAlpha) {
        if (neighbors == null) return;
        for (int v = 0; v < vertexCount; v++) {
            if (vertexLayer[v] != newLayerIndex) continue;
            List<Integer> neigh = neighbors.get(v);
            for (int n : neigh) {
                if (vertexLayer[n] == newLayerIndex - 1) {
                    if (colors[n*4 + 3] >= revealAlphaThreshold) {
                        int coff = v*4;
                        colors[coff+3] = Math.max(colors[coff+3], initialAlpha);
                        break;
                    }
                }
            }
        }
    }

    public static DynamicModel loadOBJ(ResourceLocation resourceLocation) throws Exception {
        InputStream in = null;
        IResourceManager rm = Minecraft.getMinecraft().getResourceManager();
        try {
            IResource res = rm.getResource(resourceLocation);
            in = res.getInputStream();
        } catch (IOException e) {
            throw new RuntimeException("OBJ not found via ResourceLocation: " + resourceLocation, e);
        }

        BufferedReader br = new BufferedReader(new InputStreamReader(in));

        List<float[]> rawPositions = new ArrayList<>();
        List<float[]> rawTex = new ArrayList<>();
        List<float[]> rawNorm = new ArrayList<>();
        List<int[]> faceTriples = new ArrayList<>();

        String line;
        while ((line = br.readLine()) != null) {
            line = line.trim();
            if (line.startsWith("v ")) {
                String[] s = line.split("\\s+");
                rawPositions.add(new float[]{
                    Float.parseFloat(s[1]),
                    Float.parseFloat(s[2]),
                    Float.parseFloat(s[3])
                });
            } else if (line.startsWith("vt ")) {
                String[] s = line.split("\\s+");
                float u = Float.parseFloat(s[1]);
                float v = Float.parseFloat(s[2]);
                rawTex.add(new float[]{u, 1.0f - v});
            } else if (line.startsWith("vn ")) {
                String[] s = line.split("\\s+");
                rawNorm.add(new float[]{Float.parseFloat(s[1]), Float.parseFloat(s[2]), Float.parseFloat(s[3])});
            } else if (line.startsWith("f ")) {
                String[] s = line.substring(2).trim().split("\\s+");
                if (s.length != 3) throw new RuntimeException("Non-triangle face not supported: " + line);
                for (int i = 0; i < 3; i++) {
                    String[] parts = s[i].split("/");
                    int pv = Integer.parseInt(parts[0]) - 1;
                    int tv = parts.length > 1 && parts[1].length() > 0 ? Integer.parseInt(parts[1]) - 1 : -1;
                    int nv = parts.length > 2 ? Integer.parseInt(parts[2]) - 1 : -1;
                    faceTriples.add(new int[]{pv, tv, nv});
                }
            }
        }
        br.close();

        java.util.Map<String, Integer> map = new java.util.HashMap<>();
        List<Float> positions = new ArrayList<>();
        List<Float> normals = new ArrayList<>();
        List<Float> texcoords = new ArrayList<>();
        List<Integer> indices = new ArrayList<>();

        for (int[] triple : faceTriples) {
            String key = triple[0] + "/" + triple[1] + "/" + triple[2];
            Integer idx = map.get(key);
            if (idx == null) {
                idx = map.size();
                map.put(key, idx);

                float[] p = rawPositions.get(triple[0]);
                positions.add(p[0]); positions.add(p[1]); positions.add(p[2]);

                if (triple[2] >= 0 && triple[2] < rawNorm.size()) {
                    float[] n = rawNorm.get(triple[2]);
                    normals.add(n[0]); normals.add(n[1]); normals.add(n[2]);
                } else { normals.add(0f); normals.add(0f); normals.add(0f); }

                if (triple[1] >= 0 && triple[1] < rawTex.size()) {
                    float[] t = rawTex.get(triple[1]);
                    texcoords.add(t[0]); texcoords.add(t[1]);
                } else { texcoords.add(0f); texcoords.add(0f); }
            }
            indices.add(idx);
        }

        DynamicModel dm = new DynamicModel();

        dm.positions = new float[positions.size()];
        for (int i = 0; i < positions.size(); i++) dm.positions[i] = positions.get(i);

        dm.normals = new float[normals.size()];
        for (int i = 0; i < normals.size(); i++) dm.normals[i] = normals.get(i);

        dm.texcoords = new float[texcoords.size()];
        for (int i = 0; i < texcoords.size(); i++) dm.texcoords[i] = texcoords.get(i);

        dm.indices = new int[indices.size()];
        for (int i = 0; i < indices.size(); i++) dm.indices[i] = indices.get(i);

        dm.createBuffers();
        return dm;
    }

}
