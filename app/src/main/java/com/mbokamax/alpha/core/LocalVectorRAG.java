package com.mbokamax.alpha.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LocalVectorRAG {

    private static class VectorChunk {
        final String title;
        final String text;
        final Map<String, Integer> termFreq;
        final double norm;

        VectorChunk(String title, String text) {
            this.title = title;
            this.text = text;
            this.termFreq = computeFreq(text);
            double sumSq = 0.0;
            for (int v : termFreq.values()) {
                sumSq += (double) v * v;
            }
            this.norm = Math.sqrt(sumSq);
        }

        private static Map<String, Integer> computeFreq(String input) {
            Map<String, Integer> map = new HashMap<>();
            if (input == null) return map;
            String[] words = input.toLowerCase(Locale.ROOT).split("[^a-zA-Z0-9àâäéèêëïîôöùûüç]+");
            for (String w : words) {
                if (w.length() > 2) {
                    map.put(w, map.getOrDefault(w, 0) + 1);
                }
            }
            return map;
        }
    }

    private final List<VectorChunk> knowledgeBase = new ArrayList<>();

    public synchronized void ingestDocument(String title, String content) {
        if (content == null || content.trim().isEmpty()) return;
        String safeTitle = (title != null && !title.trim().isEmpty()) ? title.trim() : "Document_Souverain";
        int chunkSize = 600;
        for (int i = 0; i < content.length(); i += chunkSize) {
            int end = Math.min(content.length(), i + chunkSize);
            String segment = content.substring(i, end).trim();
            if (!segment.isEmpty()) {
                knowledgeBase.add(new VectorChunk(safeTitle, segment));
            }
        }
    }

    public synchronized String searchRelevantContext(String query, int topK) {
        if (knowledgeBase.isEmpty() || query == null || query.trim().isEmpty()) return "";
        VectorChunk qVec = new VectorChunk("QUERY", query);
        if (qVec.norm == 0.0) return "";

        List<Map.Entry<Double, VectorChunk>> scored = new ArrayList<>();
        for (VectorChunk chunk : knowledgeBase) {
            if (chunk.norm == 0.0) continue;
            double dot = 0.0;
            for (Map.Entry<String, Integer> e : qVec.termFreq.entrySet()) {
                Integer cVal = chunk.termFreq.get(e.getKey());
                if (cVal != null) {
                    dot += e.getValue() * cVal;
                }
            }
            double similarity = dot / (qVec.norm * chunk.norm);
            if (similarity > 0.08) {
                scored.add(new java.util.AbstractMap.SimpleEntry<>(similarity, chunk));
            }
        }

        scored.sort((a, b) -> Double.compare(b.getKey(), a.getKey()));
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(topK, scored.size());
        for (int i = 0; i < limit; i++) {
            VectorChunk c = scored.get(i).getValue();
            sb.append("[SOURCE RAG: ").append(c.title).append("] ").append(c.text).append("\n");
        }
        return sb.toString().trim();
    }

    public synchronized int getIndexedChunkCount() {
        return knowledgeBase.size();
    }
}
