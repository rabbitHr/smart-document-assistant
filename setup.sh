#!/bin/bash

# Smart Document Assistant Setup Script
echo "🤖 Smart Document Assistant Setup"
echo "=================================="

# Create docs directory
echo "📁 Creating docs directory..."
mkdir -p /Users/$(whoami)/Desktop/docs

# Create sample document
echo "📄 Creating sample document..."
cat > /Users/$(whoami)/Desktop/docs/welcome.md << 'EOF'
# Welcome to Smart Document Assistant

This is a sample document to test the AI-powered document chat functionality.

## Features
- Upload and chat with your documents
- AI-powered responses based on document content
- Real-time streaming responses using Google Gemini
- Cost-effective alternative to OpenAI

## Getting Started
1. Get your free Gemini API key from: https://makersuite.google.com/app/apikey
2. Set the GEMINI_API_KEY environment variable
3. Start asking questions about your documents!

## Cost Comparison
- Gemini: $0.075 per 1M tokens (Free tier: 1M tokens/day)
- OpenAI: $5.00 per 1M tokens
- Local Ollama: Free but requires powerful hardware

Happy chatting! 🚀
EOF

echo "✅ Setup complete!"
echo ""
echo "Next steps:"
echo "1. Get your free Gemini API key: https://makersuite.google.com/app/apikey"
echo "2. Export your API key: export GEMINI_API_KEY=your_key_here"
echo "3. Run the app: ./mvnw spring-boot:run"
echo "4. Open: http://localhost:8080"
echo ""
echo "Sample document created at: /Users/$(whoami)/Desktop/docs/welcome.md"
