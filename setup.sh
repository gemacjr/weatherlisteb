#!/bin/bash

# Setup script for Weather API Service

echo "==================================="
echo "Weather API Service Setup"
echo "==================================="
echo ""

# Check if .env exists
if [ ! -f .env ]; then
    echo "Creating .env file from template..."
    cp .env.example .env
    echo "✓ .env file created"
    echo ""
    echo "⚠️  IMPORTANT: Edit .env and add your OpenWeatherMap API key!"
    echo "   Get a free API key at: https://openweathermap.org/api"
    echo ""
else
    echo "✓ .env file already exists"
    echo ""
fi

# Check if Docker is installed
if ! command -v docker &> /dev/null; then
    echo "❌ Docker is not installed"
    echo "   Please install Docker from: https://docs.docker.com/get-docker/"
    exit 1
fi

echo "✓ Docker is installed"
echo ""

# Check if API key is set
if grep -q "your-openweathermap-api-key-here" .env; then
    echo "⚠️  Warning: OpenWeatherMap API key is not set in .env"
    echo "   The application will not work without a valid API key"
    echo ""
fi

echo "Starting Redis..."
docker-compose up -d redis

echo ""
echo "Waiting for Redis to be ready..."
sleep 3

echo ""
echo "==================================="
echo "Setup Complete!"
echo "==================================="
echo ""
echo "Next steps:"
echo ""
echo "1. Edit .env and add your OpenWeatherMap API key"
echo ""
echo "2. Run the application:"
echo "   export WEATHER_API_KEY=your-key-here"
echo "   ./gradlew bootRun"
echo ""
echo "3. Or run everything with Docker:"
echo "   docker-compose up -d"
echo ""
echo "4. Test the API:"
echo "   curl 'http://localhost:8080/api/v1/weather/current?city=London&units=metric'"
echo ""
echo "5. View metrics:"
echo "   http://localhost:8080/actuator/health"
echo "   http://localhost:9090 (Prometheus)"
echo "   http://localhost:3000 (Grafana - admin/admin)"
echo ""
