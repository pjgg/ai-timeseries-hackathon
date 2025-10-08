# Metrics Analyzer

A natural language-powered system metrics analyzer that allows you to query CPU temperature and usage data using conversational queries. Built with JBang, LangChain4j, InfluxDB, and support for both Gemini and Ollama LLMs.

## Prerequisites

- Docker and Docker Compose
- JBang (for running the CLI client)

## Getting Started

### 1. Start the Infrastructure

Start the Docker services (InfluxDB, Ollama, and the metrics collector):

```bash
docker compose up --build
```

This will start:
- **InfluxDB**: Time-series database for storing metrics (port 8086)
- **Ollama**: Local LLM server with llama3.2 model (port 11434)
- **Metrics Collector**: Service that collects system metrics and stores them in InfluxDB

### 2. Run the CLI Client

#### Option A: Using Gemini (Cloud-based)

To use Google's Gemini API, you need to set the `GEMINI_API_KEY` environment variable:

```bash
export GEMINI_API_KEY='your-api-key-here'
jbang metrics-analyzer/analysis/MetricsCli.java -i
```

#### Option B: Using Ollama (Local)

To use the local Ollama model (no API key required):

```bash
jbang metrics-analyzer/analysis/MetricsCli.java -i -o
```

## Usage

### Interactive Mode

Launch the CLI in interactive mode with the `-i` flag:

```bash
jbang metrics-analyzer/analysis/MetricsCli.java -i
```

Or with Ollama:

```bash
jbang metrics-analyzer/analysis/MetricsCli.java -i -o
```

### Example Queries

Once in interactive mode, you can ask questions like:

- "What is the current CPU temperature?"
- "Show me the average CPU usage in the last hour"
- "What was the maximum temperature today?"
- "Is the CPU temperature normal?"
- "Show CPU usage trends over the last 6 hours"
- "What was the peak CPU usage yesterday?"
- "Compare current temperature with the average"

### Exiting the CLI

Type `exit` or `quit` to leave the interactive session.

## Configuration

### Environment Variables

- `GEMINI_API_KEY`: API key for Google Gemini (required when not using Ollama)
- `OLLAMA_URL`: Ollama server URL (default: `http://localhost:11434`)

### InfluxDB Access

Default credentials (defined in docker-compose.yml):
- URL: http://localhost:8086
- Username: admin
- Password: admin123
- Organization: my_org
- Bucket: system_metrics
- Token: my-super-token

## Architecture

The system consists of three main components:

1. **Metrics Collector**: Continuously collects system metrics (CPU temperature and usage) and stores them in InfluxDB
2. **InfluxDB**: Time-series database that stores the collected metrics
3. **CLI Client**: Interactive interface that uses LLMs to translate natural language queries into InfluxDB queries and provide human-readable responses

## License

MIT
