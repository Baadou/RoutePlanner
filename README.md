# Projet de GLA

Version 2024/2025

## Description

Ceci est le projet de Génie Logiciel Avancé (GLA).

Il s'agit d'un projet Java. Ce dépôt définit un système de build et une application simple. Il est nécéssaire de consulter le fichier [CONTRIBUTING.md](CONTRIBUTING.md) pour utiliser ce dépôt.

## Présentation

Une vidéo explicative de l'application est disponible à l'adresse suivante : [https://youtu.be/IO-fnVfWXN4](https://youtu.be/IO-fnVfWXN4)

## Lancement du programme

Ce projet utilise [maven](https://maven.apache.org/) de Apache pour la gestion de construction.

Il existe un fichier start.sh qui permet de lancer le projet. Vous pouvez l'exécuter en suivant l'une des façons suivantes :

- `./start.sh` ou `./start.sh --gui` : Lancer le projet avec l'interface graphique sans run les tests
- `./start.sh --term` : Lancer le projet dans un terminal sans run les tests
- `./start.sh --test` : Lancer les tests unitaires

Alternativement, vous pouvez exécuter les commandes suivantes :

```bash
mvn clean verify
java -jar "$target/project-2024.1.0.0-SNAPSHOT.jar" --option
```

Avec les option --gui ou --term
