#!/bin/bash

echo "Starting Fuseki with Nemo reasoner integration..."

# Compile if needed
mvn compile -q

# Run the simple launcher
mvn exec:java -Dexec.mainClass="SimpleFusekiLauncher"
