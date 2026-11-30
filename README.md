# météo24/24 🌬️🌊

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![MinSDK](https://img.shields.io/badge/Min%20SDK-24-blue)
![License](https://img.shields.io/badge/License-MIT-green)

**météo24/24** est une application Android moderne dédiée au suivi du **vent, de la météo, des vagues et des conditions orageuses** en temps réel, développée en **Kotlin** et **Jetpack Compose (Material Design 3)**.

---

## ✨ Fonctionnalités principales

- **Boussole des vents animée** : direction en degrés et rose des vents (16 points cardinaux), vitesse moyenne, rafales et particules de flux animées selon la vitesse du vent.
- **Échelle de Beaufort (0–12)** : jauge visuelle et description maritime/terrestre en français.
- **Heure & Date locales en direct** : heure exacte et date locale calculées selon le fuseau horaire de chaque spot.
- **Conditions complètes (Pluie, Orage, Ciel, Houle)** :
  - **Pluie** : cumul actuel (`mm`), probabilité de précipitations (`%`) et cumul journalier.
  - **Tonnerre & Orage** : analyse des codes orageux WMO et de l'énergie convective (**CAPE** en `J/kg`).
  - **Nuages** : nébulosité (`%`) et état du ciel.
  - **Vagues & Houle** : hauteur des vagues (`m`), période (`s`), direction et état de la mer via l'API Marine Open-Meteo.
  - **Visibilité & Humidité** : portée visuelle (`km`/`m`) et hygrométrie (`%`).
- **Graphique horaire 24h interactif** : courbes lissées vent soutenu & rafales + frise horaire sélectionnable.
- **Prévisions sur 7 jours** : plage thermique, direction dominante du vent, rafales max, indice UV, pluie et lever/coucher du soleil.
- **Carte géographique interactive (OpenStreetMap)** : touchez n'importe quel point du globe pour consulter ses conditions météo/vent/vagues en direct et l'ajouter à vos spots, avec filtre nocturne automatique en mode sombre.
- **Spots favoris, GPS & Mode hors ligne** : recherche mondiale de villes/côtes, géolocalisation (`ACCESS_COARSE_LOCATION`), cache local **Room** et préférences persistées via **DataStore** (`km/h`, `nds`, `m/s`, `°C`/`°F`).
- **Thème sombre nocturne** : interface conçue pour le confort visuel de nuit avec bascule rapide Sombre / Clair / Système.

---

## 🛠️ Stack technique & Architecture

- **Architecture** : MVVM (`ViewModel` + `StateFlow`) avec séparation claire `data` / `domain` / `ui`
- **UI** : Jetpack Compose, Material Design 3, Canvas personnalisés, Navigation Compose
- **Réseau** : Retrofit 2 + OkHttp + Moshi (`codegen` KSP)
- **Persistance locale** : Room (spots enregistrés et cache JSON hors ligne) + Jetpack DataStore Preferences
- **Cartographie** : `osmdroid` (OpenStreetMap)
- **Localisation** : Google Play Services Location (`FusedLocationProviderClient`) + `Geocoder`
- **Données météo (sans clé API requise)** :
  - [Open-Meteo Forecast API](https://open-meteo.com/)
  - [Open-Meteo Marine Weather API](https://open-meteo.com/en/docs/marine-weather-api)
  - [Open-Meteo Geocoding API](https://open-meteo.com/en/docs/geocoding-api)

---

## 📂 Structure du projet

```text
MeteoVent/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/android-ci.yml
├── app/
│   └── src/main/
│       ├── java/com/example/
│       │   ├── data/
│       │   │   ├── local/        # Room (DAO, Entity, DB) & DataStore Preferences
│       │   │   ├── location/     # Helper GPS & géocodage inverse
│       │   │   ├── remote/       # APIs Retrofit Open-Meteo (Forecast, Marine, Geocoding)
│       │   │   └── repository/   # MeteoRepository (réseau + fallback hors ligne)
│       │   ├── domain/           # Modèles métier, Beaufort, évaluation activités & WindUtils
│       │   └── ui/
│       │       ├── components/   # Boussole animée, graphique 24h, widgets atmosphériques
│       │       ├── screens/      # TodayScreen, ForecastScreen, MapScreen, SpotsSettingsScreen
│       │       └── theme/        # Thème sombre/clair, typographie locale (Outfit, Jakarta, JetBrains Mono)
│       └── res/                  # Ressources XML, polices locales (.ttf), icône adaptative et visuels
├── gradle/libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
├── LICENSE
└── README.md
```

---

## 🚀 Compilation & Exécution

### Prérequis
- **Android Studio** Ladybug / Meerkat ou plus récent
- **JDK 17** (ou JDK 11+)
- **Android SDK 36** (`minSdk = 24`)

### Étapes
1. Cloner le dépôt :
   ```bash
   git clone https://github.com/<votre-utilisateur>/MeteoVent.git
   cd MeteoVent
   ```
2. Ouvrir le dossier dans **Android Studio** et lancer la synchronisation Gradle.
3. Ou compiler en ligne de commande (avec Gradle 9.x) :
   ```bash
   gradle :app:assembleDebug
   ```
4. Lancer les tests unitaires :
   ```bash
   gradle :app:testDebugUnitTest
   ```

> Aucune clé API n'est requise : Open-Meteo et OpenStreetMap fonctionnent directement dès l'installation.

### Télécharger l'APK directement depuis GitHub
À chaque push sur `main`/`master` (ou via un lancement manuel), le workflow **Android CI** génère et publie l'APK :
1. Ouvrez l'onglet **Actions** de votre dépôt GitHub.
2. Cliquez sur la dernière exécution réussie (**Android CI**).
3. En bas de la page, dans la section **Artifacts**, téléchargez **`meteo24-24-debug-apk`** puis installez le fichier `.apk` sur votre téléphone Android.

---

## 📄 Licence

Ce projet est distribué sous licence **MIT**. Voir le fichier [LICENSE](LICENSE) pour plus de détails.
