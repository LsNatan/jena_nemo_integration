#!/bin/bash

# Test script for IncrementalReasoningDatasetGraph
# This script demonstrates how every SPARQL INSERT DATA operation automatically triggers the Nemo reasoner

echo "🧪 Testing IncrementalReasoningDatasetGraph"
echo "🎯 This will show how every INSERT DATA operation automatically triggers the reasoner"
echo ""

# Check if example files exist
if [ ! -f "examples/sample-data.ttl" ]; then
    echo "❌ Error: examples/sample-data.ttl not found"
    echo "Please ensure the example files exist"
    exit 1
fi

if [ ! -f "examples/sample-rules.rls" ]; then
    echo "❌ Error: examples/sample-rules.rls not found"
    echo "Please ensure the example files exist"
    exit 1
fi

echo "✅ Example files found"
echo ""

# Compile the project
echo "🔧 Compiling the project..."
mvn compile -q
if [ $? -ne 0 ]; then
    echo "❌ Compilation failed"
    exit 1
fi
echo "✅ Compilation successful"
echo ""

# Run the test
echo "🚀 Running IncrementalReasoningDatasetGraph test..."
echo "📋 This will:"
echo "   1. Load initial data from examples/sample-data.ttl"
echo "   2. Execute INSERT DATA operations"
echo "   3. Show that each INSERT DATA automatically triggers reasoning"
echo ""

java -cp target/classes:target/dependency/* org.apache.jena.reasoner.nemo.IncrementalReasoningDatasetGraphTest

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ Test completed successfully!"
    echo "🎯 Every SPARQL INSERT DATA operation automatically triggered the Nemo reasoner"
else
    echo ""
    echo "❌ Test failed"
    exit 1
fi
