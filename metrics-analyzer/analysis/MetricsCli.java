///usr/bin/env jbang "$0" "$@" ; exit $?
//DEPS dev.langchain4j:langchain4j:0.36.2
//DEPS dev.langchain4j:langchain4j-google-ai-gemini:0.36.2
//DEPS dev.langchain4j:langchain4j-ollama:0.36.2
//DEPS com.influxdb:influxdb-client-java:7.2.0
//DEPS com.squareup.okhttp3:okhttp:4.12.0
//DEPS com.fasterxml.jackson.core:jackson-databind:2.17.0
//DEPS com.fasterxml.jackson.core:jackson-core:2.17.0
//DEPS com.fasterxml.jackson.core:jackson-annotations:2.17.0
//DEPS info.picocli:picocli:4.7.5
//DEPS org.slf4j:slf4j-simple:2.0.9
//JAVAC_OPTIONS -parameters
//SOURCES InfluxDBTools.java
//SOURCES MetricsQueryService.java

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.service.AiServices;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import service.MetricsQueryService;
import tools.InfluxDBTools;

import java.time.Duration;
import java.util.Scanner;
import java.util.concurrent.Callable;

@Command(name = "metrics-cli", mixinStandardHelpOptions = true, version = "1.0",
        description = "Interactive CLI to query CPU metrics using natural language")
public class MetricsCli implements Callable<Integer> {

    @Option(names = {"-i", "--interactive"}, description = "Start in interactive mode")
    private boolean interactive = false;

    @Option(names = {"-o", "--ollama"}, description = "Use Ollama (local) instead of Gemini (default)")
    private boolean useOllama = false;

    @Parameters(index = "0..*", description = "Natural language query", arity = "0..*")
    private String[] query;

    // Configuration
    private static final String GEMINI_API_KEY = getEnv("GEMINI_API_KEY", "");
    private static final String OLLAMA_URL = getEnv("OLLAMA_URL", "http://localhost:11434");

    public static void main(String[] args) {
        int exitCode = new CommandLine(new MetricsCli()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() throws Exception {
        ChatLanguageModel model;

        if (useOllama) {
            // Use Ollama (local, free, no API key needed)
            System.out.println("=== CPU Metrics Query CLI (Powered by Ollama - llama3.2) ===\n");

            model = OllamaChatModel.builder()
                    .baseUrl(OLLAMA_URL)
                    .modelName("llama3.2")
                    .timeout(Duration.ofMinutes(15))
                    .temperature(0.3)
                    .build();
        } else {
            // Use Gemini (cloud, requires API key, faster)
            System.out.println("=== CPU Metrics Query CLI (Powered by Gemini 2.5 Flash) ===\n");

            if (GEMINI_API_KEY.isEmpty()) {
                System.err.println("❌ Error: GEMINI_API_KEY environment variable is not set");
                System.err.println("Please set it with: export GEMINI_API_KEY='your-api-key'");
                System.err.println("\nAlternatively, use the -o flag to use Ollama locally:");
                System.err.println("  jbang MetricsCli.java -o -i");
                return 1;
            }

            model = GoogleAiGeminiChatModel.builder()
                    .apiKey(GEMINI_API_KEY)
                    .modelName("gemini-2.0-flash-exp")
                    .temperature(0.3)
                    .build();
        }

        InfluxDBTools tools = new InfluxDBTools();

        MetricsQueryService queryService = AiServices.builder(MetricsQueryService.class)
                .chatLanguageModel(model)
                .tools(tools)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(20))
                .build();

        if (interactive || (query == null || query.length == 0)) {
            runInteractiveMode(queryService);
        } else {
            String userQuery = String.join(" ", query);
            executeQuery(queryService, userQuery);
        }

        return 0;
    }

    private void runInteractiveMode(MetricsQueryService queryService) {
        System.out.println("Interactive mode - Ask questions about CPU metrics!");
        System.out.println("Available data: CPU temperature and usage from the last 24 hours");
        System.out.println("Type 'exit' or 'quit' to leave\n");

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("You: ");
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("exit") || input.equalsIgnoreCase("quit")) {
                System.out.println("\nGoodbye!");
                break;
            }

            if (input.isEmpty()) {
                continue;
            }

            executeQuery(queryService, input);
            System.out.println();
        }

        scanner.close();
    }

    private void executeQuery(MetricsQueryService queryService, String userQuery) {
        System.out.println("\n🔍 Processing your query...\n");

        try {
            String response = queryService.answerQuestion(userQuery);
            System.out.println("📊 Answer:\n");
            System.out.println(response);
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
        }
    }

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return value != null ? value : defaultValue;
    }
}
