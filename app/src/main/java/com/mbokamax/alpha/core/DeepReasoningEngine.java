package com.mbokamax.alpha.core;

public class DeepReasoningEngine {

    private final LocalGGUFEngine localGGUFEngine;

    public DeepReasoningEngine(LocalGGUFEngine localGGUFEngine) {
        this.localGGUFEngine = localGGUFEngine;
    }

    public String synthesizeWithChainOfThought(String userPrompt, String ragContext, String memoryContext) {
        StringBuilder enrichedPrompt = new StringBuilder();
        enrichedPrompt.append("Analyse méthodiquement la demande suivante.\n");

        if (ragContext != null && !ragContext.isEmpty()) {
            enrichedPrompt.append("Documents de référence :\n").append(ragContext).append("\n");
        }
        if (memoryContext != null && !memoryContext.isEmpty()) {
            enrichedPrompt.append("Contexte récent :\n").append(memoryContext).append("\n");
        }
        enrichedPrompt.append("Question du Maître : ").append(userPrompt);

        if (localGGUFEngine != null && localGGUFEngine.isModelReady()) {
            return localGGUFEngine.inferOffline(enrichedPrompt.toString());
        }
        return "";
    }
}
