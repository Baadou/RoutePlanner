# Projet de GLA

Version 2024

## Description

Ceci est l'archetype de projet de Génie Logiciel Avancé (GLA).

Il s'agit d'un projet Java. Ce dépôt définit un système de build et une application simple. Il est nécéssaire de consulter le fichier [CONTRIBUTING.md](CONTRIBUTING.md) pour utiliser ce dépôt.

## Lancement du programme

Ce projet utilise [maven](https://maven.apache.org/) de Apache pour la gestion de construction.

Afin de compiler et lancer les tests, éxecutez simplement

```
mvn verify
```

Dans sa version initiale, le programme fournit est un simple code qui se lance en terminal ou en application graphique.
Une fois le programme compilé, vous trouverez un jar executable dans le dossier target. Au nom de jar près (version changeante), vous pourrez l'exécuter avec:

```
java -jar target/project-2024.1.0.0-SNAPSHOT.jar
```

L'option de lancement `--info` causera l'affichage dans la console d'informations de l'application.

L'option de lancement `--gui` lancera l'affichage de l'interface graphique de l'application.

L'option de lancement `--term` lancera la simulation de l'application dans le terminal.

## Autre façon de lancer le programme

Executer une fois : chmod u+x start.sh
Puis exécuter le script start.sh avec les options suivantes :

```
./start.sh --info
./start.sh --gui
./start.sh --term
```
