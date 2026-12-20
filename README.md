\# Plot Map



Application de bureau permettant de convertir des données géographiques

issues de fichiers Excel (.xls et .xlsx) en fichiers KML personnalisés.



\## Contexte



Projet de fin de cours de programmation Java.

UATM GASA FORMATION — Année académique 2026-2027.



\## Fonctionnalités prévues



\- Importation de fichiers Excel.

\- Extraction et validation des données géographiques.

\- Personnalisation des marqueurs et des étiquettes.

\- Association des styles selon le type et le genre.

\- Sauvegarde des préférences.

\- Génération de fichiers KML.

\- Visualisation des résultats dans Google Earth.



\## Technologies



| Technologie | Version |

|-------------|---------|

| Java | 21 LTS |

| Maven | 3.10.3 |

| JavaFX | 21.0.11 |

| Apache POI | 5.5.1 |

| Java API for KML | 3.0.11 |

| Gson | 2.13.1 |

| JUnit Jupiter | 5.13.4 |



\## Architecture



Le projet repose sur une architecture orientée objet avec séparation

des modèles, contrôleurs, services et ressources graphiques.



\## Équipe de développement



| Membre | Responsabilité |

|--------|----------------|

| Francisco | Lecture Excel et modèle PointData |

| Pierrette | Interface graphique JavaFX |

| Ousnan | Gestion et persistance des styles |

| Audias | Génération des fichiers KML |



\## Prérequis



\- JDK 21

\- Apache Maven

\- Git

\- Google Earth Pro pour la validation cartographique finale



\## Compilation



```bash

mvn clean compile

```



\## Tests



```bash

mvn clean test

```



\## Exécution



```bash

mvn javafx:run

```



\## État du projet



Version de développement : 0.1.0



\- \[x] Configuration de l'environnement

\- \[x] Initialisation Maven

\- \[x] Organisation des packages

\- \[x] Configuration des dépendances

\- \[x] Initialisation JavaFX

\- \[x] Tests de compatibilité technique

\- \[ ] Modélisation UML détaillée

\- \[ ] Lecture Excel

\- \[ ] Gestion des styles

\- \[ ] Génération KML

\- \[ ] Interface graphique définitive

\- \[ ] Intégration des modules

\- \[ ] Validation finale

