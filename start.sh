#!/bin/bash

# Vérifier si un argument est fourni
if [ -z "$1" ]; then
    echo "Usage: $0 <mode>"
    echo "Exemples :"
    echo "  $0 dev    # Mode développement"
    echo "  $0 prod   # Mode production"
    exit 1
fi

# Définition du fichier JAR
applicationfile="target/project-2024.1.0.0-SNAPSHOT.jar"

# Compilation et vérification avec Maven
mvn verify || { echo "Échec du build Maven."; exit 1; }

# Exécution en fonction du mode
case "$1" in
    term)
        echo "Lancement en mode développement..."
        java -jar "$applicationfile" --term
        ;;
    info)
        echo "Lancement en mode production..."
        java -jar "$applicationfile" --info
        ;;
    gui)
        echo "Lancement en mode test..."
        java -jar "$applicationfile" --gui
        ;;
    *)
        echo "Mode inconnu : $1"
        echo "Modes disponibles : term, gui, info"
        exit 1
        ;;
esac
