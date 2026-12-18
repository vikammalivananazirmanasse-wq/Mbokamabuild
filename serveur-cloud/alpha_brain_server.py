import base64
import binascii
import os
import re
import asyncio
from collections import Counter
from typing import Optional

import httpx
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

app = FastAPI(
    title="Mbokama X Alpha API",
    version="4.1",
    description="Moteur cloud Mbokama X Alpha : orchestration, mémoire contextuelle et synthèse. La clé fournisseur reste côté serveur.",
)

OPENROUTER_API_URL = "https://openrouter.ai/api/v1/chat/completions"
ALPHA_SYSTEM_PROMPT = (
    "Tu es Mbokama X Alpha, un assistant IA original doté d'une identité, d'un style et "
    "d'une orchestration propres. Tu aides à apprendre, créer, analyser et résoudre des problèmes. "
    "Réponds dans la langue de l'utilisateur, avec clarté et précision. Distingue les faits, "
    "les hypothèses et les incertitudes. N'invente jamais une recherche, une source, un résultat, "
    "une capacité ou une action exécutée. Tu peux utiliser un fournisseur de modèle externe, "
    "mais tu ne prétends pas être un modèle entraîné intégralement par Mbokama. "
    "Respecte la sécurité, la vie privée et les lois applicables."
)
OPENROUTER_API_KEY = os.getenv("OPENROUTER_API_KEY", "").strip()

# Registre des modèles d'origine conservé. Le conseil actif se configure côté Render.
OPENROUTER_MODELS = {
    "GEMINI": "google/gemini-2.0-flash-exp:free",
    "LLAMA": "meta-llama/llama-3.3-70b-instruct:free",
    "MISTRAL": "mistralai/mistral-small-3.1-24b-instruct:free",
    "DEEPSEEK": "deepseek/deepseek-chat-v3-0324:free",
    "QWEN": "qwen/qwen-2.5-72b-instruct:free",
    "NEMOTRON": "nvidia/llama-3.1-nemotron-70b-instruct:free",
    "OPENAI": "openai/gpt-4o-mini",
    "CLAUDE": "anthropic/claude-3-haiku",
    "GROK": "x-ai/grok-2-1212",
    "PERPLEXITY": "perplexity/llama-3.1-sonar-small-128k-online",
    "COHERE": "cohere/command-r",
    "NOVA": "amazon/nova-micro-v1",
}
# Une seule requête par défaut évite les appels simultanés payants ou limités.
# Pour activer un conseil multi-modèles, configurez OPENROUTER_COUNCIL dans Render.
_council_names = os.getenv("OPENROUTER_COUNCIL", "GEMINI").upper().replace(" ", "").split(",")
ACTIVE_COUNCIL = [name for name in _council_names if name in OPENROUTER_MODELS] or ["GEMINI"]
JUDGE_NAME = os.getenv("OPENROUTER_JUDGE", ACTIVE_COUNCIL[0]).upper()
if JUDGE_NAME not in OPENROUTER_MODELS:
    JUDGE_NAME = ACTIVE_COUNCIL[0]


class AlphaQuery(BaseModel):
    prompt: str = Field(min_length=1, max_length=12000)
    mode: str = Field(default="CONSENSUS_ALL", max_length=40)
    context_memory: str = Field(default="", max_length=6000)
    dimension_axis: str = Field(default="GENERAL", max_length=80)
    image_base64: Optional[str] = Field(default=None, max_length=7_000_000)


class SemanticVectorMemory:
    """Mémoire sémantique légère en RAM (non persistante entre redémarrages)."""

    def __init__(self):
        self.documents = []

    def _embed(self, text: str) -> Counter:
        return Counter(re.findall(r"\w+", text.lower()))

    def add_knowledge(self, text: str):
        self.documents.append((text[:12000], self._embed(text[:12000])))
        if len(self.documents) > 200:
            self.documents.pop(0)

    def search_semantic(self, query: str, top_k: int = 3) -> str:
        if not self.documents:
            return ""
        q_vec = self._embed(query)
        scored = []
        norm_q = sum(v * v for v in q_vec.values()) ** 0.5
        for doc_text, d_vec in self.documents:
            common = q_vec.keys() & d_vec.keys()
            dot = sum(q_vec[w] * d_vec[w] for w in common)
            norm_d = sum(v * v for v in d_vec.values()) ** 0.5
            score = dot / (norm_q * norm_d) if norm_q and norm_d else 0.0
            scored.append((score, doc_text))
        scored.sort(key=lambda item: item[0], reverse=True)
        return " | ".join(doc for score, doc in scored[:top_k] if score > 0.1)


memory = SemanticVectorMemory()


@app.get("/v1/alpha/capabilities")
async def capabilities():
    """Expose les fonctions réellement disponibles, sans annoncer les fonctions simulées."""
    return {
        "product": "Mbokama X Alpha",
        "identity": "Assistant IA original avec orchestration cloud propriétaire",
        "cloud_ai": bool(OPENROUTER_API_KEY),
        "vision": bool(OPENROUTER_API_KEY),
        "image_generation": False,
        "multi_model_council": len(ACTIVE_COUNCIL) > 1,
        "offline_model": "optionnel côté Android",
        "features": ["conversation", "contextual_memory", "document_rag", "cloud_orchestration", "vision_when_configured"],
    }


@app.get("/health")
async def health():
    return {
        "status": "ok",
        "service": "Mbokama X Alpha",
        "openrouter_configured": bool(OPENROUTER_API_KEY),
        "active_council": ACTIVE_COUNCIL,
    }


def validate_image(image_data: Optional[str]) -> Optional[str]:
    if not image_data:
        return None
    raw = image_data.split(",", 1)[1] if image_data.startswith("data:") and "," in image_data else image_data
    try:
        decoded = base64.b64decode(raw, validate=True)
    except (binascii.Error, ValueError):
        raise HTTPException(status_code=422, detail="image_base64 n'est pas un encodage base64 valide.")
    if not decoded or len(decoded) > 5 * 1024 * 1024:
        raise HTTPException(status_code=413, detail="Image vide ou supérieure à 5 Mo.")
    return raw


async def query_provider(
    client: httpx.AsyncClient,
    name: str,
    prompt: str,
    image_base64: Optional[str] = None,
):
    if not OPENROUTER_API_KEY:
        return {"model": name, "output": "[STANDBY] Clé OpenRouter absente."}
    model_id = OPENROUTER_MODELS[name]
    if image_base64 and name != "GEMINI":
        return {"model": name, "output": "[IGNORÉ] Le mode vision est routé uniquement vers GEMINI."}

    content = prompt
    if image_base64:
        content = [
            {"type": "text", "text": prompt},
            {"type": "image_url", "image_url": {"url": f"data:image/jpeg;base64,{image_base64}"}},
        ]
    payload = {
        "model": model_id,
        "messages": [
            {
                "role": "system",
                "content": ALPHA_SYSTEM_PROMPT,
            },
            {"role": "user", "content": content},
        ],
        "temperature": 0.4,
    }
    headers = {
        "Authorization": f"Bearer {OPENROUTER_API_KEY}",
        "Content-Type": "application/json",
        "HTTP-Referer": os.getenv("APP_PUBLIC_URL", "https://mbokama-x.app"),
        "X-Title": "Mbokama X Alpha",
    }
    try:
        response = await client.post(OPENROUTER_API_URL, json=payload, headers=headers)
        response.raise_for_status()
        data = response.json()
        choices = data.get("choices") or []
        if not choices:
            return {"model": name, "output": "[FALLBACK] Réponse vide du fournisseur."}
        answer = choices[0].get("message", {}).get("content", "")
        if not isinstance(answer, str) or not answer.strip():
            return {"model": name, "output": "[FALLBACK] Aucun texte retourné."}
        return {"model": name, "output": answer}
    except httpx.HTTPStatusError as exc:
        return {"model": name, "output": f"[FALLBACK] Fournisseur HTTP {exc.response.status_code}."}
    except (httpx.TimeoutException, httpx.RequestError):
        return {"model": name, "output": "[FALLBACK] Fournisseur temporairement inaccessible."}


@app.post("/v1/alpha/transcend")
async def transcend(req: AlphaQuery):
    prompt = req.prompt.strip()
    if not prompt:
        raise HTTPException(status_code=422, detail="Le prompt ne peut pas être vide.")
    if req.mode == "CODE_SANDBOX":
        raise HTTPException(
            status_code=403,
            detail="L'exécution de code arbitraire est désactivée pour protéger le serveur.",
        )
    if not OPENROUTER_API_KEY:
        return {
            "status": "API_KEY_MISSING",
            "consensus_response": "Le service cloud n'est pas configuré. Ajoutez OPENROUTER_API_KEY dans les variables d'environnement du serveur Render.",
            "council": [],
        }

    image = validate_image(req.image_base64)
    memory.add_knowledge(prompt)
    rag_context = memory.search_semantic(prompt)
    enriched = (
        f"[DIMENSION:{req.dimension_axis}][RAG:{rag_context}]\n"
        f"[MEMOIRE:{req.context_memory}]\nDemande : {prompt}"
    )

    async with httpx.AsyncClient(timeout=httpx.Timeout(45.0, connect=15.0)) as client:
        names = ["GEMINI"] if image else ACTIVE_COUNCIL
        council = await asyncio.gather(
            *[query_provider(client, name, enriched, image) for name in names]
        )
        valid = [item for item in council if not item["output"].startswith(("[FALLBACK]", "[STANDBY]", "[IGNORÉ]"))]
        if not valid:
            return {
                "status": "PROVIDER_UNAVAILABLE",
                "consensus_response": "Aucun modèle configuré n'a répondu. Vérifiez le modèle et les quotas OpenRouter.",
                "council": council,
            }
        if len(valid) == 1:
            return {
                "status": "SINGLE_FRONTIER_OK",
                "consensus_response": valid[0]["output"],
                "council": council,
            }

        judge_prompt = (
            f"Demande initiale : {prompt}\n\n"
            + "\n\n".join(f"--- AVIS {item['model']} ---\n{item['output']}" for item in valid)
            + "\n\nCompare les avis, signale les incertitudes et rédige une synthèse utile."
        )
        verdict = await query_provider(client, JUDGE_NAME, judge_prompt)
        if verdict["output"].startswith("[FALLBACK]"):
            return {
                "status": "MULTI_MODEL_SYNTHESIS_FALLBACK",
                "consensus_response": valid[0]["output"],
                "council": council,
            }
        return {
            "status": "MOA_SYNTHESIS_OK",
            "consensus_response": verdict["output"],
            "council": council,
        }


@app.post("/v1/alpha/imagine")
async def imagine():
    raise HTTPException(
        status_code=501,
        detail="La génération d'images nécessite un fournisseur d'images configuré. Aucun fournisseur n'est actuellement relié.",
    )


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=int(os.getenv("PORT", "8000")))
