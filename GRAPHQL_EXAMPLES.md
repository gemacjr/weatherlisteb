# GraphQL API Examples

## Quick Reference

**Endpoints:**
- GraphQL API: `http://localhost:8080/graphql`
- GraphiQL UI: `http://localhost:8080/graphiql`

---

## Single City Query

```graphql
query GetWeather {
  weather(city: "London", units: "metric") {
    name
    main {
      temp
      feelsLike
      humidity
      pressure
    }
    weather {
      main
      description
    }
    wind {
      speed
      deg
    }
    source
    cachedAt
  }
}
```

**Response:**
```json
{
  "data": {
    "weather": {
      "name": "London",
      "main": {
        "temp": 15.5,
        "feelsLike": 14.2,
        "humidity": 72,
        "pressure": 1013
      },
      "weather": [
        {
          "main": "Clouds",
          "description": "overcast clouds"
        }
      ],
      "wind": {
        "speed": 5.2,
        "deg": 230
      },
      "source": "L1 Cache",
      "cachedAt": "2025-10-30T14:30:00Z"
    }
  }
}
```

---

## Batch Multiple Cities (KEY OPTIMIZATION)

```graphql
query GetMultipleCities {
  weatherBatch(
    cities: ["London", "Paris", "Tokyo", "New York", "Sydney"]
    units: "metric"
  ) {
    name
    main {
      temp
      humidity
    }
    source
  }
}
```

**Benefits:**
- **Single HTTP request** instead of 5
- **5x lower latency** (one round trip vs five)
- **80% less overhead** (one set of headers)

**Response:**
```json
{
  "data": {
    "weatherBatch": [
      {
        "name": "London",
        "main": { "temp": 15.5, "humidity": 72 },
        "source": "L1 Cache"
      },
      {
        "name": "Paris",
        "main": { "temp": 18.2, "humidity": 65 },
        "source": "L1 Cache"
      },
      {
        "name": "Tokyo",
        "main": { "temp": 22.1, "humidity": 58 },
        "source": "L2 Cache"
      },
      {
        "name": "New York",
        "main": { "temp": 12.8, "humidity": 81 },
        "source": "L2 Cache"
      },
      {
        "name": "Sydney",
        "main": { "temp": 25.3, "humidity": 55 },
        "source": "OpenWeatherMap"
      }
    ]
  }
}
```

---

## Weather by Coordinates

```graphql
query GetWeatherByCoords {
  weatherByCoordinates(
    lat: 51.5074
    lon: -0.1278
    units: "metric"
  ) {
    name
    coord {
      lat
      lon
    }
    main {
      temp
    }
  }
}
```

---

## Batch Multiple Coordinates

```graphql
query GetMultipleCoordinates {
  weatherBatchByCoordinates(
    coordinates: [
      { lat: 51.5074, lon: -0.1278 }  # London
      { lat: 48.8566, lon: 2.3522 }   # Paris
      { lat: 35.6762, lon: 139.6503 } # Tokyo
    ]
    units: "metric"
  ) {
    name
    coord {
      lat
      lon
    }
    main {
      temp
    }
    source
  }
}
```

---

## Using with curl

### Single Query
```bash
curl -X POST http://localhost:8080/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query": "query { weather(city: \"London\", units: \"metric\") { name main { temp } source } }"
  }'
```

### Batch Query
```bash
curl -X POST http://localhost:8080/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query": "query { weatherBatch(cities: [\"London\", \"Paris\", \"Tokyo\"], units: \"metric\") { name main { temp } source } }"
  }'
```

---

## Advanced: Query with Variables

```graphql
query GetWeatherWithVars($city: String!, $units: String) {
  weather(city: $city, units: $units) {
    name
    main {
      temp
      humidity
    }
  }
}
```

**Variables:**
```json
{
  "city": "London",
  "units": "metric"
}
```

**Using curl:**
```bash
curl -X POST http://localhost:8080/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query": "query GetWeatherWithVars($city: String!, $units: String) { weather(city: $city, units: $units) { name main { temp } } }",
    "variables": {
      "city": "London",
      "units": "metric"
    }
  }'
```

---

## Schema Introspection

Query the schema to see all available types and fields:

```graphql
query IntrospectSchema {
  __schema {
    queryType {
      name
      fields {
        name
        description
      }
    }
  }
}
```

Get type information:

```graphql
query GetWeatherType {
  __type(name: "Weather") {
    name
    fields {
      name
      type {
        name
        kind
      }
    }
  }
}
```

---

## Performance Tips

1. **Always use batching for multiple cities** instead of separate requests
2. **Request only the fields you need** to minimize payload size
3. **Use variables** for cleaner, reusable queries
4. **Leverage the cache source field** to monitor cache performance
5. **Use GraphiQL UI** during development for autocomplete and documentation

---

## Interactive Testing

Visit `http://localhost:8080/graphiql` in your browser for:
- ✅ Autocomplete
- ✅ Schema documentation
- ✅ Query history
- ✅ Syntax highlighting
- ✅ Error highlighting
