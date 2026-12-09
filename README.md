# CAR-HMS · Livrable 3

Système de gestion des randonnées du Club de randonnée Cairn, groupe 13.

[Rapport du livrable 3](docs/rapport-livrable3.md)

## Construire et lancer

Avec Docker et Docker Compose, exécuter à la racine du dépôt `docker compose up --build`. Ensuite, `docker compose up` suffit. L’application est accessible sur [localhost:4200](http://localhost:4200) et les courriels de test sont consultables dans [Mailpit](http://localhost:8025).

La base de données chiffrée et ses identifiants sont conservés dans deux volumes distincts. Au premier démarrage, le conteneur génère ses identifiants locaux. Si les variables `CAR_DB_CIPHER_PASSWORD` et `CAR_DB_PASSWORD` sont fournies, elles doivent rester les mêmes pour rouvrir la base. Les comptes ci-dessous sont des données fictives du mode de démonstration, activé par défaut dans Compose.

| Rôle | Courriel |
| --- | --- |
| Administratrice | `admin@cairn.example` |
| Organisateur | `organisateur@cairn.example` |
| Randonneur | `randonneur@cairn.example` |

Mot de passe des trois comptes de test **Cairn-Local-2026!**. Les codes d’invitation sont `CAIRN-2026` et `SENTIER-2026`.

## Tester la fermeture et les rappels

1. Créer une randonnée à venir comme organisateur. Le Sentier de la Sucrerie (`ccn-667`) est classé « toute l’année » dans le catalogue. Confirmer une inscription avec le compte randonneur.
2. Ouvrir **Gestion des randonnées** comme administratrice. **Déclencher la fermeture** simule l’arrivée à la date limite. **Déclencher le rappel** exécute le traitement prévu 24 h avant le départ. Ces actions appellent les mêmes traitements que le planificateur.
3. Vérifier la fermeture dans l’application et le courriel dans Mailpit. Pour simuler une panne météo, relancer le conteneur du backend avec `CAR_WEATHER_URL=http://127.0.0.1:9/forecast`, puis déclencher un rappel pour une randonnée dont au moins un randonneur confirmé n’a encore reçu aucun rappel.

```bash
CAR_WEATHER_URL=http://127.0.0.1:9/forecast docker compose up -d --force-recreate backend frontend
```

```powershell
$env:CAR_WEATHER_URL = 'http://127.0.0.1:9/forecast'
docker compose up -d --force-recreate backend frontend
```

## Compiler et vérifier hors des conteneurs

- **Backend** avec un JDK 21 et `JAVA_HOME` configuré, utiliser `./gradlew test bootJar`. Sous Windows, utiliser `.\gradlew.bat test bootJar`. Le rapport de tests est dans `build/reports/tests/test/index.html`.
- **Frontend** avec Node.js 22 (à partir de 22.12), exécuter `npm ci` puis `npm run build` dans `frontend`.
- **Exécution locale** pour démarrer le backend avec `./gradlew bootRun`, définir des valeurs différentes pour `CAR_DB_CIPHER_PASSWORD` et `CAR_DB_PASSWORD`, sans espaces dans la clé de chiffrement, ainsi que `CAR_DEMO_ENABLED=true` pour charger les données de test. Exécuter `npm start` dans `frontend` pour lancer Angular avec le proxy vers le backend sur le port 8080. Le backend utilise un SMTP local au port 1025 par défaut.

## Équipe

| Nom | GitHub |
| --- | --- |
| Raphaelle Ghanem | [raphgh](https://github.com/raphgh) |
| Xavier Lermusieaux | [Egzavyer](https://github.com/Egzavyer) |

