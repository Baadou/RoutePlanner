#!/bin/bash

applicationfile="target/project-2024.1.0.0-SNAPSHOT.jar"

mvn verify

java -jar $applicationfile --gui

