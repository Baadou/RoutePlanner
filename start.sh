#!/bin/bash

# Définition du fichier JAR
applicationfile="target/project-2024.1.0.0-SNAPSHOT.jar"

# Compilation et vérification avec Maven
mvn verify 

# Exécution en fonction du mode
case "$1" in
    term
        echo "Lancement en mode développement..."
        java -jar "$applicationfile" --term
        ;;
    info
        echo "Lancement en mode production..."
        java -jar "$applicationfile" --info
        ;;
    gui
        echo "Lancement en mode test..."
        java -jar "$applicationfile" --gui
        ;;
    *
        echo "Mode inconnu : $1"
        echo "Modes disponibles : term, gui, info"
        exit 1
        ;;
esac
