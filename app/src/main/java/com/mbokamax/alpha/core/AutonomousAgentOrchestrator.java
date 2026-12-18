package com.mbokamax.alpha.core;

import java.util.Locale;

public class AutonomousAgentOrchestrator {

    private final LocalVectorRAG vectorRAG;
    private final DeepReasoningEngine reasoningEngine;
    private final SovereignMemoryDB memoryDB;

    public AutonomousAgentOrchestrator(LocalVectorRAG vectorRAG, DeepReasoningEngine reasoningEngine, SovereignMemoryDB memoryDB) {
        this.vectorRAG = vectorRAG;
        this.reasoningEngine = reasoningEngine;
        this.memoryDB = memoryDB;
    }

    public String executeAutonomousMission(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) return "";

        String ragHits = (vectorRAG != null) ? vectorRAG.searchRelevantContext(prompt, 3) : "";
        String memHits = (memoryDB != null) ? memoryDB.getRecentContext(3) : "";

        String lower = prompt.toLowerCase(Locale.ROOT);
        if (!ragHits.isEmpty()) {
            String localSynthesis = (reasoningEngine != null)
                    ? reasoningEngine.synthesizeWithChainOfThought(prompt, ragHits, memHits)
                    : "";
            if (!localSynthesis.isEmpty()) {
                return ragHits + "\n[SYNTHÈSE LOCALE] " + localSynthesis;
            }
            return ragHits;
        }

        if (lower.startsWith("souviens-toi") || lower.startsWith("rappelle-toi")) {
            String keyword = prompt.replaceFirst("(?i)(souviens-toi|rappelle-toi)\\s*(de|du|des|que)?\\s*", "").trim();
            if (!keyword.isEmpty() && memoryDB != null) {
                String found = memoryDB.searchKnowledge(keyword);
                if (!found.isEmpty()) {
                    return "[SOUVENIR SOUVERAIN RETROUVÉ] " + found;
                }
            }
        }

        return "";
    }
}
