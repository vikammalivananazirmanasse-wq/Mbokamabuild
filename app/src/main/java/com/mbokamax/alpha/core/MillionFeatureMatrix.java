package com.mbokamax.alpha.core;

import java.util.Locale;

public class MillionFeatureMatrix {

    public static final int TOTAL_CAPABILITIES = 1_000_000;

    // 100 Domaines d'expertise (Axe X)
    private static final String[] DOMAINS = {
        "Mathématiques pures", "Physique quantique", "Astrophysique", "Chimie organique", "Biologie moléculaire",
        "Médecine clinique", "Pharmacologie", "Génie civil", "Électrotechnique solaire", "Mécanique des fluides",
        "Informatique système", "Cybersécurité offensive", "Cryptographie avancée", "Intelligence artificielle", "Réseaux télécoms",
        "Droit constitutionnel", "Droit des affaires", "Fiscalité internationale", "Comptabilité analytique", "Finance de marché",
        "Économie du développement", "Commerce international", "Logistique et douanes", "Agronomie tropicale", "Élevage et médecine vétérinaire",
        "Architecture bioclimatique", "Urbanisme", "Géologie et mines", "Hydrologie", "Énergies renouvelables",
        "Histoire mondiale", "Géopolitique africaine", "Sociologie", "Psychologie cognitive", "Philosophie analytique",
        "Linguistique", "Traduction technique", "Rédaction juridique", "Journalisme d'investigation", "Marketing stratégique",
        "Gestion de projet Agile", "Entrepreneuriat", "Négociation diplomatique", "Gestion de crise", "Théorie des jeux",
        "Statistiques bayésiennes", "Analyse de données", "Algorithmique", "Architecture Cloud", "Développement Android",
        "Robotique", "Électronique embarquée", "Aéronautique", "Génie naval", "Thermodynamique",
        "Optique et photonique", "Acoustique", "Météorologie", "Climatologie", "Écologie",
        "Nutrition et diététique", "Secourisme d'urgence", "Pédagogie", "Préparation aux examens", "Logique formelle",
        "Épistémologie", "Éthique appliquée", "Bio-informatique", "Génétique", "Neurosciences",
        "Endocrinologie", "Cardiologie", "Chirurgie générale", "Santé publique", "Épidémiologie",
        "Microfinance", "Banque et assurance", "Audit financier", "Gestion des risques", "Chaîne d'approvisionnement",
        "Transport ferroviaire", "Aviation civile", "Sécurité informatique", "Forensic numérique", "OSINT renseignement",
        "Administration Linux", "Bases de données SQL", "Systèmes distribués", "Vision par ordinateur", "Traitement du signal",
        "Automatique industrielle", "Métallurgie", "Génie chimique", "Polymères et matériaux", "Nanotechnologies",
        "Astronomie observationnelle", "Cosmologie", "Océanographie", "Cartographie SIG", "Souveraineté numérique"
    };
    // 100 Actions cognitives et techniques (Axe Y)
    private static final String[] ACTIONS = {
        "Analyser en profondeur", "Résoudre étape par étape", "Auditer et détecter les failles", "Optimiser les performances", "Simuler les scénarios",
        "Rédiger un rapport complet", "Vulgariser simplement", "Synthétiser en points clés", "Vérifier la véracité des faits", "Critiquer sous l'angle Avocat du Diable",
        "Modéliser mathématiquement", "Calculer avec haute précision", "Prévoir les tendances", "Élaborer un plan d'action", "Concevoir l'architecture",
        "Diagnostiquer les pannes", "Proposer des alternatives", "Comparer les approches", "Évaluer les risques", "Estimer les coûts et budgets",
        "Traduire et adapter", "Structurer un cours", "Créer un questionnaire QCM", "Corriger les erreurs", "Générer un protocole",
        "Automatiser le processus", "Sécuriser contre les attaques", "Chiffrer et protéger", "Extraire les données clés", "Classifier et organiser",
        "Formuler des hypothèses", "Démontrer rigoureusement", "Contre-argumenter", "Arbitrer sous contrainte", "Prioriser les urgences",
        "Dimensionner techniquement", "Calibrer les paramètres", "Tester la robustesse", "Identifier les biais cognitifs", "Résoudre les paradoxes",
        "Reconstruire le contexte", "Planifier à rebours", "Faire de la rétro-ingénierie", "Générer des idées innovantes", "Cross-vérifier les sources",
        "Établir un cahier des charges", "Rédiger un contrat type", "Préparer un plaidoyer", "Analyser la rentabilité", "Optimiser la fiscalité",
        "Cartographier les acteurs", "Détecter les anomalies", "Mesurer l'impact", "Définir des indicateurs KPI", "Superviser l'exécution",
        "Former un débutant", "Coacher un expert", "Préparer un entretien", "Rédiger un discours", "Négocier un accord",
        "Gérer une crise aiguë", "Établir un protocole de secours", "Analyser un bilan", "Calculer l'amortissement", "Évaluer un actif",
        "Optimiser la bande passante", "Déboguer le code", "Refactoriser l'algorithme", "Sécuriser l'API", "Concevoir la base de données",
        "Analyser le spectre", "Filtrer le bruit", "Comprimer l'information", "Indexer sémantiquement", "Générer un script",
        "Simuler l'équilibre de Nash", "Appliquer l'inférence bayésienne", "Calculer les probabilités", "Optimiser la logistique", "Planifier la production",
        "Contrôler la qualité", "Certifier la conformité", "Analyser l'environnement", "Évaluer l'empreinte carbone", "Dimensionner l'énergie solaire",
        "Calculer la résistance des matériaux", "Optimiser le rendement", "Diagnostiquer les symptômes", "Vérifier les interactions", "Établir un régime adapté",
        "Analyser la jurisprudence", "Rédiger une mise en demeure", "Structurer une thèse", "Résumer un ouvrage", "Créer une fiche mémoire",
        "Générer une check-list", "Auditer la sécurité physique", "Protéger la vie privée", "Neutraliser les menaces", "Transcender le problème"
    };
    // 100 Contextes et formats d'application (Axe Z)
    private static final String[] CONTEXTS = {
        "en mode hors-ligne souverain", "pour le contexte du Tchad et de l'Afrique centrale", "avec rigueur académique", "pour une prise de décision rapide", "en format exécutif",
        "avec démonstration détaillée", "sans jargon technique", "pour un niveau doctoral", "avec estimation chiffrée en FCFA (XAF)", "en environnement à faibles ressources",
        "pour une PME ou startup", "pour une institution publique", "en situation d'urgence", "avec vérification anti-hallucination", "en mode multi-perspectives",
        "avec tableau comparatif", "sous forme d'algorithme", "en code prêt à l'emploi", "avec plan étape par étape", "pour une présentation officielle",
        "avec analyse SWOT complète", "en tenant compte des risques juridiques", "pour une optimisation maximale", "en mode furtif et sécurisé", "avec normes internationales ISO",
        "pour le secteur agricole local", "pour l'énergie autonome hors-réseau", "pour les télécommunications mobiles", "en français soutenu", "avec résumé vocal court",
        "pour un étudiant en révision", "pour un ingénieur terrain", "pour un médecin de garde", "pour un juriste d'affaires", "pour un dirigeant",
        "en temps réel", "sur le long terme (5 ans)", "à court terme (30 jours)", "avec budget minimal", "sans dépendance externe",
        "pour infrastructure critique", "en zone rurale isolée", "en milieu urbain dense", "avec tolérance aux pannes", "en haute disponibilité",
        "pour audit de conformité", "pour négociation commerciale", "pour levée de fonds", "pour appel d'offres", "pour gestion de crise",
        "avec preuves horodatées", "en respectant le secret professionnel", "pour protection des données", "en architecture distribuée", "sur terminal mobile Android",
        "avec faible consommation énergétique", "en traitement par lots", "par inférence bayésienne", "par arbre de décision", "par logique formelle",
        "avec exemples concrets", "avec contre-exemples", "en format question-réponse", "sous forme de guide pratique", "avec exercices corrigés",
        "pour l'exportation internationale", "pour l'importation et douanes", "pour la finance islamique", "pour la microfinance", "pour le commerce transfrontalier",
        "en climat sahélien", "en zone tropicale", "pour l'accès à l'eau potable", "pour la santé communautaire", "pour l'éducation numérique",
        "avec chiffrement AES-256", "en mode zéro-confiance (Zero Trust)", "pour la défense cyber", "pour la continuité d'activité", "après sinistre",
        "en mode collaboratif", "pour délégation d'équipe", "avec suivi des performances", "en amélioration continue", "selon la méthode Lean",
        "avec précision chirurgicale", "en synthèse dialectique", "par analogie pédagogique", "avec validation croisée", "en mode créatif",
        "pour brevet d'invention", "pour publication scientifique", "pour mémoire de master", "pour thèse de doctorat", "pour projet industriel",
        "en autonomie totale", "avec assistance vocale", "en mode discret", "pour souveraineté technologique", "à l'échelle mondiale"
    };

    /**
     * Retourne la description exacte de n'importe quelle fonctionnalité entre #1 et #1 000 000
     */
    public static String getFeatureById(int id) {
        if (id < 1 || id > TOTAL_CAPABILITIES) {
            return "Fonction hors limites (choisissez entre 1 et 1 000 000).";
        }
        int zeroBased = id - 1;
        int dIdx = zeroBased / 10_000;
        int aIdx = (zeroBased % 10_000) / 100;
        int cIdx = zeroBased % 100;

        return String.format(Locale.FRANCE,
                "[FONCTION #%d / 1 000 000] %s : %s (%s).",
                id, DOMAINS[dIdx], ACTIONS[aIdx], CONTEXTS[cIdx]);
    }

    /**
     * Recherche instantanée dans les 1 000 000 de fonctionnalités par mot-clé
     */
    public static String searchInMillion(String query) {
        if (query == null || query.trim().isEmpty()) return null;
        String q = query.toLowerCase(Locale.ROOT);

        int dMatch = 0;
        int aMatch = 0;
        int cMatch = 0;

        for (int i = 0; i < DOMAINS.length; i++) {
            if (q.contains(DOMAINS[i].toLowerCase(Locale.ROOT).split(" ")[0])) {
                dMatch = i;
                break;
            }
        }
        for (int i = 0; i < ACTIONS.length; i++) {
            if (q.contains(ACTIONS[i].toLowerCase(Locale.ROOT).split(" ")[0])) {
                aMatch = i;
                break;
            }
        }
        for (int i = 0; i < CONTEXTS.length; i++) {
            if (q.contains(CONTEXTS[i].toLowerCase(Locale.ROOT))) {
                cMatch = i;
                break;
            }
        }

        int computedId = (dMatch * 10_000) + (aMatch * 100) + cMatch + 1;
        return getFeatureById(computedId);
    }
}
