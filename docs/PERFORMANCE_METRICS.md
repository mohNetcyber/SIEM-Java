# 📊 Graphique de Performance - Traitement des Logs

## Vue d'ensemble

Le graphique de performance du SIEM permet de surveiller en temps réel l'efficacité du système dans le traitement des logs de sécurité. Ces métriques sont essentielles pour :

- Détecter les goulots d'étranglement
- Planifier la capacité du système
- Identifier les anomalies de performance
- Garantir la fiabilité du SIEM

---

## 📈 Métriques Principales (KPIs)

### 1. Logs Traités (`totalLogsProcessed`)

**Description :**  
Nombre total de logs qui ont été reçus et traités par le système SIEM depuis son démarrage ou depuis la dernière réinitialisation.

**Source des données :**  
Comptage direct depuis la base de données (`SELECT COUNT(*) FROM logs`)

**Interprétation :**
| Valeur | Signification |
|--------|---------------|
| Croissance constante | Système fonctionnel, logs reçus normalement |
| Stagnation | Aucun nouveau log reçu (vérifier les sources) |
| Valeur très élevée | Prévoir l'archivage ou la purge des anciens logs |

**Exemple :** `1,234,567` logs traités

---

### 2. Logs/Seconde (`throughputPerSecond`)

**Description :**  
Débit moyen de traitement des logs, exprimé en nombre de logs traités par seconde. Calculé sur les 5 dernières minutes pour lisser les variations.

**Formule :**
```
throughputPerSecond = (logs reçus dans les 5 dernières minutes) / 300 secondes
```

**Interprétation :**
| Valeur | Signification |
|--------|---------------|
| 0 - 1 | Faible activité (période calme ou problème) |
| 1 - 10 | Activité normale pour un petit réseau |
| 10 - 100 | Activité modérée, infrastructure moyenne |
| 100+ | Forte activité, surveiller les ressources |

**Seuils d'alerte recommandés :**
- ⚠️ **Warning** : > 80% de la capacité maximale testée
- 🔴 **Critique** : > 95% de la capacité maximale

---

### 3. Temps Moyen de Traitement (`avgProcessingTimeMs`)

**Description :**  
Temps moyen nécessaire pour traiter un log, mesuré en millisecondes. Ce temps inclut :
- Réception de la requête HTTP
- Validation des données
- Sauvegarde en base de données
- Analyse par le moteur de détection
- Envoi via WebSocket

**Formule :**
```
avgProcessingTimeMs = moyenne(temps de traitement des 1000 derniers logs) en ms
```

**Interprétation :**
| Valeur (ms) | Performance | Action recommandée |
|-------------|-------------|-------------------|
| < 5 ms | 🟢 Excellente | Aucune |
| 5 - 20 ms | 🟡 Bonne | Surveillance normale |
| 20 - 100 ms | 🟠 Acceptable | Investiguer les causes |
| > 100 ms | 🔴 Dégradée | Optimisation urgente |

**Facteurs affectant le temps de traitement :**
- Performance de la base de données
- Complexité des règles de détection
- Charge CPU/Mémoire du serveur
- Latence réseau

---

### 4. Taux d'Erreur (`errorRatePercent`)

**Description :**  
Pourcentage de logs dont le traitement a échoué par rapport au nombre total de logs reçus.

**Formule :**
```
errorRatePercent = (nombre d'erreurs / total logs traités) × 100
```

**Interprétation :**
| Valeur | Signification | Action |
|--------|---------------|--------|
| 0% | 🟢 Parfait | Aucune |
| < 0.1% | 🟢 Normal | Surveiller les logs d'erreur |
| 0.1% - 1% | 🟡 Attention | Analyser les erreurs récurrentes |
| > 1% | 🔴 Problème | Investigation immédiate requise |

**Causes courantes d'erreurs :**
- Format de log invalide
- Device non reconnu ou offline
- Base de données indisponible
- Timeout de connexion

---

## 📉 Percentiles de Temps de Traitement

Les percentiles permettent de comprendre la distribution des temps de traitement, au-delà de la simple moyenne.

### P50 (Médiane) - `p50ProcessingTimeMs`

**Description :**  
50% des logs sont traités en moins de cette valeur. C'est le temps de traitement "typique".

**Interprétation :**
- Représente l'expérience de traitement normale
- Plus fiable que la moyenne car non affecté par les valeurs extrêmes

**Exemple :** P50 = 3.5 ms → La moitié des logs sont traités en moins de 3.5 ms

---

### P95 - `p95ProcessingTimeMs`

**Description :**  
95% des logs sont traités en moins de cette valeur. Seuls 5% des logs prennent plus longtemps.

**Interprétation :**
- Indicateur de la performance dans les cas "difficiles"
- Utile pour définir les SLA (Service Level Agreement)
- Écart important avec P50 = présence de cas lents à investiguer

**Exemple :** P95 = 15 ms → 95% des logs sont traités en moins de 15 ms

**Règle pratique :**
```
Si P95 > 3 × P50 → Investiguer les logs lents
```

---

### P99 - `p99ProcessingTimeMs`

**Description :**  
99% des logs sont traités en moins de cette valeur. Représente les cas les plus extrêmes (1% restant).

**Interprétation :**
- Révèle les pics de latence occasionnels
- Important pour les systèmes critiques temps-réel
- Valeur élevée = présence d'opérations bloquantes

**Exemple :** P99 = 50 ms → Seulement 1% des logs prennent plus de 50 ms

**Comparaison des percentiles :**
```
Système sain :      P50 ≈ 3ms   P95 ≈ 10ms   P99 ≈ 25ms
Système dégradé :   P50 ≈ 3ms   P95 ≈ 50ms   P99 ≈ 200ms
                    ↑ Moyenne OK mais pics de latence
```

---

## 📊 Graphiques Historiques

### Graphique "Débit (logs/minute)"

**Description :**  
Affiche le nombre de logs reçus par minute sur la période sélectionnée (15, 30 ou 60 minutes).

**Axes :**
- **X (horizontal)** : Temps (format HH:mm)
- **Y (vertical)** : Nombre de logs par minute

**Lecture du graphique :**

| Pattern | Signification |
|---------|---------------|
| 📈 Ligne stable | Flux de logs constant, fonctionnement normal |
| 📈 Pics réguliers | Activité périodique (scans, sauvegardes, etc.) |
| 📈 Pic soudain | Possible attaque ou incident |
| 📉 Chute brutale | Perte de connectivité avec une source |
| 📉 Ligne à zéro | Aucun log reçu (problème critique) |

**Cas d'usage :**
- Détecter les attaques DDoS (pic massif de logs)
- Identifier les heures de pointe
- Vérifier que toutes les sources envoient des logs

---

### Graphique "Temps de traitement (ms)"

**Description :**  
Affiche le temps moyen de traitement des logs pour chaque minute de la période sélectionnée.

**Axes :**
- **X (horizontal)** : Temps (format HH:mm)
- **Y (vertical)** : Temps de traitement en millisecondes

**Lecture du graphique :**

| Pattern | Signification |
|---------|---------------|
| Ligne plate basse | Performance stable et excellente |
| Pics occasionnels | Opérations lourdes ponctuelles |
| Tendance croissante | Dégradation progressive (surcharge) |
| Pic prolongé | Problème de performance à investiguer |

**Corrélation avec le débit :**
```
↑ Débit + ↑ Temps de traitement = Système saturé
↑ Débit + → Temps de traitement = Système capable de monter en charge
→ Débit + ↑ Temps de traitement = Problème externe (BDD, réseau)
```

---

## ⏱️ Sélecteur de Période

### Options disponibles

| Période | Utilisation recommandée |
|---------|------------------------|
| **15 min** | Surveillance temps-réel, incidents en cours |
| **30 min** | Vue d'ensemble récente, analyse courante |
| **60 min** | Tendances horaires, patterns d'activité |

---

## 🔄 Rafraîchissement des Données

- **Automatique** : Toutes les 30 secondes
- **Manuel** : Bouton "🔄 Actualiser"

---

## 📋 Tableau Récapitulatif

| Métrique | Unité | Source | Fréquence MAJ |
|----------|-------|--------|---------------|
| Logs traités | nombre | BDD | Temps réel |
| Logs/seconde | logs/s | BDD (5 min) | 30 sec |
| Temps moyen | ms | Mémoire (1000 derniers) | Temps réel |
| Taux d'erreur | % | Compteur mémoire | Temps réel |
| P50/P95/P99 | ms | Mémoire (1000 derniers) | Temps réel |
| Historique débit | logs/min | BDD par minute | 30 sec |
| Historique temps | ms/min | Mémoire | 30 sec |

---

## 🎯 Bonnes Pratiques de Surveillance

### Checks quotidiens
1. Vérifier que le throughput correspond aux attentes
2. S'assurer que le taux d'erreur reste < 0.1%
3. Confirmer que P99 < 100ms

### Alertes recommandées
```
⚠️ WARNING si :
   - throughput = 0 pendant > 5 minutes
   - errorRate > 0.5%
   - P95 > 50ms

🔴 CRITICAL si :
   - throughput = 0 pendant > 15 minutes
   - errorRate > 2%
   - P99 > 200ms
```

### Actions correctives

| Symptôme | Cause probable | Action |
|----------|----------------|--------|
| Temps de traitement élevé | BDD lente | Optimiser les index, augmenter ressources |
| Taux d'erreur élevé | Logs malformés | Vérifier les sources, valider le format |
| Throughput = 0 | Connectivité | Vérifier réseau, status des devices |
| P99 très élevé | Opérations bloquantes | Profiler le code, async processing |

---

## 📚 Glossaire

| Terme | Définition |
|-------|------------|
| **Throughput** | Débit de traitement (quantité par unité de temps) |
| **Latence** | Temps de réponse pour une opération |
| **Percentile** | Valeur en dessous de laquelle se trouve un certain % des données |
| **P50 (Médiane)** | 50% des valeurs sont inférieures |
| **P95** | 95% des valeurs sont inférieures |
| **P99** | 99% des valeurs sont inférieures |
| **SLA** | Service Level Agreement - engagement de niveau de service |
| **KPI** | Key Performance Indicator - indicateur clé de performance |

---

*Document généré pour le projet SIEM - Version 1.0*
