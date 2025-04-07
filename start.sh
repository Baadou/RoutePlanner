#!/bin/bash

# Définition du fichier JAR
applicationfile="target/project-2024.1.0.0-SNAPSHOT.jar"

# Compilation et vérification avec Maven
mvn verify
if [ $? -ne 0 ]; then
    echo "La compilation Maven a échoué."
    exit 1
fi

# Exécution en fonction du mode
case "$1" in
    term)
        echo "Lancement en mode terminal..."
        java -jar "$applicationfile" --term
        ;;
    info)
        echo "Lancement en mode information..."
        java -jar "$applicationfile" --info
        ;;
    gui)
        echo "Lancement en mode graphique..."
        java -jar "$applicationfile" --gui
        ;;
    *)
        echo "Mode inconnu : $1"
        echo "Modes disponibles : term, gui, info"
        exit 1
        ;;
esac
