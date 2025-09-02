#!/bin/bash

echo "🚀 Starting Fuseki Server with IncrementalReasoningDatasetGraph..."

# Check if the JAR file exists
if [ ! -f "target/jena-nemo-integration-1.0.0-SNAPSHOT.jar" ]; then
    echo "❌ JAR file not found! Please run ./compile_package.sh first."
    exit 1
fi

# Stop any existing Fuseki server
echo "🛑 Stopping any existing Fuseki server..."
pkill -f "IncrementalFusekiLauncher" || echo "No running server found"
sleep 2

# Start the Fuseki server
echo "🔧 Starting Fuseki server..."
java -cp target/jena-nemo-integration-1.0.0-SNAPSHOT.jar org.apache.jena.reasoner.nemo.IncrementalFusekiLauncher

echo "✅ Fuseki server stopped."
