#!/bin/bash

# Définition du fichier JAR
applicationfile="target/project-2024.1.0.0-SNAPSHOT.jar"

# Vérifie si git-lfs est installé (Linux/macOS uniquement)
if [[ "$OSTYPE" == "linux-gnu"* || "$OSTYPE" == "darwin"* ]]; then
    if ! command -v git-lfs >/dev/null 2>&1; then
        echo "Erreur : git-lfs n'est pas installé. Veuillez l'installer avant de continuer."
        exit 1
    fi
fi

# Mise à jour du dépôt
echo "Mise à jour du dépôt avec git pull..."
git pull

# Compilation
echo "Compilation du projet avec Maven..."


# Analyse des arguments
case "$1" in
    --term)
        mvn package -DskipTests
        if [ $? -ne 0 ]; then
            echo "Échec de la compilation Maven."
            exit 1
        fi
        echo "Lancement en mode terminal..."
        java -jar "$applicationfile" --term
        ;;
    --test)
        echo "Lancement des tests avec mvn verify..."
        mvn verify
        ;;
    ""|--gui)
        mvn package -DskipTests
        if [ $? -ne 0 ]; then
            echo "Échec de la compilation Maven."
            exit 1
        fi
        echo "Lancement en mode graphique..."
        java -jar "$applicationfile" --gui
        ;;
    *)
        echo "Argument inconnu : $1"
        echo "Utilisation :"
        echo "  --gui      Lancer l'application en mode graphique (par défaut)"
        echo "  --term     Lancer l'application en mode terminal"
        echo "  --test     Compiler et exécuter les tests avec Maven"
        exit 1
        ;;
esac
