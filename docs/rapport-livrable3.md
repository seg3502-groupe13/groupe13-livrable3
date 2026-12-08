# Livrable 3 · Infrastructure et système complet

**CAR-HMS — Système de gestion des événements de randonnée du Club de randonnée Cairn**

**Groupe 13**

SEG 3502 — Architecture et conception de logiciels

Professeur Kalonji Kalala

30 novembre 2026

| Membre | GitHub | Numéro d’étudiant |
| --- | --- | --- |
| Raphaelle Ghanem | `raphgh` | 300355381 |
| Xavier Lermusieaux | `Egzavyer` | 300152646 |

## 2. Résumé

Ce rapport présente au correcteur et à l’équipe de maintenance l’architecture qui relie l’interface Web, les règles métier et les services du CAR-HMS. Il explique les décisions liées à la sécurité, à la persistance et aux pannes, puis illustre les principaux parcours dans l’interface.

## 3. Équipe et rôles

| Membre | Lot de revue et de validation proposé |
| --- | --- |
| Raphaelle Ghanem | Catalogue et création de randonnées, données CCN, gestion des randonnées, planification des fermetures et des rappels, courriels et dégradation du service météo. |
| Xavier Lermusieaux | Enregistrement et session, profil et administration des membres, inscriptions et liste d’attente, rapport d’utilisation, persistance et contrôle des accès. |

Cette répartition proposée vise une charge égale. Chaque lot comprend les parcours Web, les règles et la validation de bout en bout. Les contributions effectivement réalisées et les heures restent à renseigner par les membres.

## 4. Hypothèses et modifications de conception

- **Périmètre.** Le MVP s’exécute sur le poste local, conformément à CAR-Req-01 §1.4. Les comptes et les invitations fournis servent aux essais. La gestion du processus d’invitation par le club reste hors périmètre.
- **Accès public.** Seules les randonnées encore ouvertes aux inscriptions sont publiques. La connexion et l’enregistrement sur invitation sont accessibles sans session afin qu’un visiteur puisse commencer ces parcours. Une randonnée complète reste ouverte aux inscriptions en liste d’attente jusqu’à l’échéance. Cette règle et le maximum d’un niveau au-dessus de l’habileté suivent les contrats des deux livrables précédents.
- **Identité et profil.** Le compte porte désormais le rôle d’administrateur et la façade d’identité permet la recherche par courriel normalisé. Les commandes de connexion et de déconnexion passent par les ports de vérification des mots de passe et de gestion de la session. L’enregistrement et la connexion limitent le mot de passe à 4 096 caractères pour borner le coût de son traitement. Le dépôt des randonneurs fournit la liste utilisée par l’administration. Les lectures applicatives préremplissent les formulaires et limitent les données au rôle de la session.
- **Lectures de randonnée et d’inscription.** La façade des sentiers expose le catalogue et le dépôt d’inscriptions permet une recherche par randonneur. Les lectures applicatives fournissent les choix de sentiers, les inscriptions du compte courant et les randonnées que la session est autorisée à gérer. Les contrats des commandes existantes continuent d’utiliser les dépôts en mémoire des tests.
- **Rapport.** Une commande applicative réservée aux administrateurs relie le formulaire au calcul du domaine `ReportingFacade`. Les deux dates civiles sont inclusives. Le total des randonnées comprend les annulations et le total des participants compte les inscriptions confirmées aux randonnées non annulées. Le résultat mesure les inscriptions, puisque le club ne suit pas la présence réelle.
- **Horloge et tâches.** Les échéances se comparent sur des instants et les dates civiles utilisent `America/Toronto`. La couche applicative sélectionne les randonnées admissibles. Le planificateur vérifie les échéances toutes les 30 secondes par défaut. Il consigne la fermeture à la date limite, même lors d’un passage tardif. Une annulation après l’échéance conserve aussi cette transition. Le rappel est dû 24 heures avant le début et n’est envoyé qu’avant le départ. En mode démonstration, un administrateur peut déclencher ces commandes sur une randonnée future avec une horloge simulée propre à l’exécution.
- **Livraison des notifications.** La façade des notifications permet de différer la livraison des messages ordinaires jusqu’à la fin de la transaction métier. Les rappels consultent le statut de livraison avant de solliciter la météo. Les tentatives suivantes reprennent les rappels encore dus après vérification des destinataires.
- **Sentiers de la CCN.** La copie locale de la couche publique `NCC_Paths_and_Trails` contient 788 segments sur lesquels la randonnée est permise et dont la saison, la difficulté et les coordonnées sont renseignées. L’identifiant `OBJECTID` distingue les segments. Le premier sommet publié sert de point de départ représentatif. Pour le segment `ccn-667`, le lieu indiqué est le Centre des visiteurs du parc de la Gatineau. La couche décrit les saisons par catégorie. Pour le MVP, l’été va du 15 avril au 30 novembre et l’hiver du 1ᵉʳ décembre au 14 avril. La catégorie « toute l’année » couvre toutes les dates.
- **Météo et courriel.** L’API Open-Meteo fournit les prévisions pour la date locale de la randonnée aux coordonnées du départ. Un cumul quotidien positif de pluie, d’averses ou de neige déclenche l’avertissement. Le service SMTP de démonstration livre les messages dans la boîte locale Mailpit.

## 5. Justification architecturale

### Attributs de qualité

| Attribut de CAR-Req-01 | Mécanisme |
| --- | --- |
| Authentification et autorisation | Spring Security maintient une session serveur. L’identifiant de session se renouvelle à la connexion, expire après inactivité et est invalidé à la déconnexion. Le navigateur le transporte dans un cookie `HttpOnly`. Le jeton anti-CSRF est vérifié sur les requêtes de modification. Les commandes vérifient les permissions et la propriété des données. Le niveau de certification d’un organisateur et sa validité à la date de départ restent vérifiés par le domaine. |
| Confidentialité des renseignements | Les mots de passe sont vérifiés par PBKDF2-HMAC-SHA256 avec un sel aléatoire par compte. H2 utilise un fichier chiffré par AES. Docker génère par défaut un secret de chiffrement et un mot de passe JDBC indépendants, puis les conserve dans un volume distinct du fichier de données. Seul le processus backend accède à ce fichier. Les réponses du catalogue public limitent les données d’organisateur au nom affiché. Les vues privées sont filtrées selon la session. Les interfaces de démonstration sont accessibles depuis le poste local. |
| Indisponibilité des services externes | La copie locale de la CCN permet de créer et consulter les randonnées sans dépendre d’une requête au fournisseur. L’adaptateur météo borne l’attente. En cas de panne ou de prévision manquante, le rappel part sans avertissement. Une panne SMTP laisse les messages en attente pour une reprise. Les rappels en attente sont revérifiés avant livraison en fonction de la randonnée et de l’inscription. |

### Concurrence et déploiement

Angular fournit une application monopage. Le navigateur gère la navigation et les formulaires, et le backend décide des droits et des transitions métier pour tous les utilisateurs. Les actions du navigateur et du planificateur utilisent les mêmes commandes. Une transaction par modification et une sérialisation des écritures dans l’unique instance backend préservent notamment la capacité, l’ordre de la liste d’attente et la cohérence entre inscriptions et randonnée. Les notifications sont persistées avant leur livraison SMTP afin qu’une panne de courriel n’annule pas l’opération métier.

Les dépendances pointent vers le domaine et la couche applicative. Les contrôleurs appellent les cas d’utilisation. Spring injecte les adaptateurs qui implémentent les interfaces des dépôts, des fabriques et des services. L’adaptateur d’événements publie les événements du domaine après la validation de la transaction. H2 réside dans le processus backend et le volume de données conserve son fichier entre les redémarrages. Nginx sert Angular et relaie les appels `/api` sous la même origine.

```mermaid
flowchart LR
    browser["Navigateur<br/>Angular"]
    weather["Open-Meteo"]
    subgraph compose["Docker Compose"]
        frontend["frontend<br/>Nginx"]
        backend["backend<br/>Spring Boot · API et planificateur"]
        mail["Mailpit<br/>SMTP et boîte de test"]
        db[("Volume local<br/>Fichier H2 chiffré")]
        keys[("Volume local<br/>Secrets H2")]
        frontend -->|"HTTP /api"| backend
        backend -->|"JDBC embarqué"| db
        backend -->|"Lecture au démarrage"| keys
        backend -->|"SMTP"| mail
    end
    browser -->|"HTTP local"| frontend
    browser -->|"HTTP local · consultation des courriels de test"| mail
    backend -->|"HTTPS · prévisions par coordonnées"| weather
```

## 6. Conception de l’expérience utilisateur

### Maquette filaire de la page Randonnées

La maquette montre l’écran d’un organisateur connecté. L’en-tête donne accès aux vues disponibles pour la session. La liste indique les places restantes et les renseignements nécessaires à la décision d’inscription. Sur un écran étroit, les cartes se placent sur une seule colonne.

```text
┌──────────────────────────────────────────────────────────────────────────────────────────────────────┐
│ Club de randonnée Cairn                                               Organisation  [Se déconnecter] │
│ [Randonnées] [Mes inscriptions] [Mon profil] [Créer une randonnée] [Gestion des randonnées]          │
├──────────────────────────────────────────────────────────────────────────────────────────────────────┤
│ Randonnées ouvertes                                                                                  │
│ [Nom du sentier       ] [Date        ] [Difficulté    ▾] [Rechercher]                                │
│                                                                                                      │
│ ┌───────────────────────────────────────────────┐ ┌───────────────────────────────────────────────┐  │
│ │ Titre                            [Ouverte]    │ │ Titre                           [Complète]    │  │
│ │ Sentier · Difficulté                          │ │ Sentier · Difficulté                          │  │
│ │ Description                                   │ │ Description                                   │  │
│ │ Départ · Date et heure                        │ │ Départ · Date et heure                        │  │
│ │ Rendez-vous · Durée · Échéance                │ │ Rendez-vous · Durée · Échéance                │  │
│ │ Places libres · Organisateur                  │ │ 0 place libre · Organisateur                  │  │
│ │ Correspond à votre niveau.                    │ │ Correspond à votre niveau.                    │  │
│ │ [S’inscrire]                                  │ │ [S’inscrire]                                  │  │
│ └───────────────────────────────────────────────┘ └───────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────────────────────────────────────┘
```

### Storyboard · Connexion

```mermaid
flowchart LR
    A["Randonnées · visiteur"] -->|"Se connecter"| B["Connexion<br/>Courriel et mot de passe"]
    B -->|"Se connecter"| C{"Identifiants valides ?"}
    C -->|"Oui"| D["Randonnées<br/>Navigation adaptée au rôle"]
    C -->|"Non"| E["Connexion<br/>Message d’erreur"]
    E -->|"Corriger la saisie"| B
```

### Storyboard · Déconnexion

```mermaid
flowchart LR
    A["Vue avec une session active"] -->|"Se déconnecter"| B["Fin de la session"]
    B --> C["Randonnées · visiteur<br/>Se connecter et Créer un compte"]
```

### Storyboard · Créer une randonnée

```mermaid
flowchart LR
    A["Navigation de l’organisateur"] -->|"Créer une randonnée"| B["Formulaire<br/>Sentier, titre, description, date, durée, échéance et capacité"]
    B -->|"Créer la randonnée"| C{"Données et certification valides ?"}
    C -->|"Oui"| D["Randonnées<br/>Confirmation et nouvelle randonnée ouverte"]
    C -->|"Non"| E["Formulaire<br/>Message d’erreur"]
    E -->|"Corriger les données"| B
```

### Storyboard · S’inscrire à une randonnée

```mermaid
flowchart LR
    A["Randonnées · randonneur connecté"] -->|"S’inscrire"| B["Carte de la randonnée<br/>Confirmer l’inscription ou Retour"]
    B -->|"Confirmer l’inscription"| C{"Résultat de l’inscription"}
    B -->|"Retour"| A
    C -->|"Place libre"| D["Confirmation<br/>Inscription confirmée"]
    C -->|"Randonnée complète"| E["Confirmation<br/>Position dans la liste d’attente"]
    C -->|"Inscription refusée"| F["Randonnées<br/>Motif affiché"]
    D --> G["Mes inscriptions"]
    E --> G
```

## 7. Déclaration relative à l’IA générative

Aucun outil d'intelligence artificielle n'a été utilisé.

## 8. Démonstration

La vidéo sous-titrée montre les cas d’utilisation avec les comptes de test et se termine par le rappel reçu pendant la panne météo.

## 9. Références

- Kalonji Kalala, *CAR-Req-01 — Document des exigences initiales du CAR-HMS*, Université d’Ottawa, automne 2026, §§1.4, 2.2 et 3.2.
- Kalonji Kalala, *Livrable 3 — Infrastructure et système complet*, SEG 3502, automne 2026, §§1 à 3.
- Groupe 13, rapports des livrables [1](rapport-livrable1.md) et [2](rapport-livrable2.md).
- Commission de la capitale nationale, *Sentiers et pistes récréatifs de la CCN*, Licence du gouvernement ouvert – Canada. [Portail du gouvernement ouvert](https://open.canada.ca/data/en/dataset/bbe5770e-a82c-4a8f-a344-0e895f3e2c40) et [couche ArcGIS de la CCN](https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/NCC_Paths_and_Trails/FeatureServer/1)
- [Documentation de l’API de prévisions Open-Meteo](https://open-meteo.com/en/docs)
- [H2 — Chiffrement des fichiers de base de données](https://h2database.com/html/features.html#database_file_encryption)
- [Documentation de Mailpit](https://mailpit.axllent.org/docs/)
- [Syntaxe des diagrammes Mermaid](https://mermaid.js.org/syntax/flowchart.html)