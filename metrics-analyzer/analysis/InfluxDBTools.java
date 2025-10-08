///usr/bin/env jbang "$0" "$@" ; exit $?

package tools;

import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.InfluxDBClientFactory;
import com.influxdb.client.InfluxDBClientOptions;
import com.influxdb.query.FluxRecord;
import com.influxdb.query.FluxTable;
import dev.langchain4j.agent.tool.Tool;
import okhttp3.OkHttpClient;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class InfluxDBTools {

    private static final String INFLUX_URL = getEnv("INFLUX_URL", "http://localhost:8086");
    private static final String INFLUX_TOKEN = getEnv("INFLUX_TOKEN", "my-super-token");
    private static final String INFLUX_ORG = getEnv("INFLUX_ORG", "my_org");
    private static final String INFLUX_BUCKET = getEnv("INFLUX_BUCKET", "system_metrics");

    @Tool("Get the maximum CPU temperature from the last 24 hours")
    public String getMaxTemperature() {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_temperature\" and r._field == \"temperature\") |> max()",
            INFLUX_BUCKET
        );
        return executeQuery(query);
    }

    @Tool("Get the minimum CPU temperature from the last 24 hours")
    public String getMinTemperature() {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_temperature\" and r._field == \"temperature\") |> min()",
            INFLUX_BUCKET
        );
        return executeQuery(query);
    }

    @Tool("Get the average CPU temperature from the last 24 hours")
    public String getAverageTemperature() {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_temperature\" and r._field == \"temperature\") |> mean()",
            INFLUX_BUCKET
        );
        return executeQuery(query);
    }

    @Tool("Get the maximum CPU usage percentage from the last 24 hours")
    public String getMaxCpuUsage() {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_usage\" and r._field == \"usage_percent\") |> max()",
            INFLUX_BUCKET
        );
        return executeQuery(query);
    }

    @Tool("Get the minimum CPU usage percentage from the last 24 hours")
    public String getMinCpuUsage() {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_usage\" and r._field == \"usage_percent\") |> min()",
            INFLUX_BUCKET
        );
        return executeQuery(query);
    }

    @Tool("Get the average CPU usage percentage from the last 24 hours")
    public String getAverageCpuUsage() {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_usage\" and r._field == \"usage_percent\") |> mean()",
            INFLUX_BUCKET
        );
        return executeQuery(query);
    }

    @Tool("Count how many times CPU usage exceeded a specific threshold percentage in the last 24 hours")
    public String countCpuUsageAboveThreshold(double threshold) {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_usage\" and r._field == \"usage_percent\" and r._value > %.1f) |> count()",
            INFLUX_BUCKET, threshold
        );
        return executeQuery(query);
    }

    @Tool("Count how many times temperature exceeded a specific threshold in Celsius in the last 24 hours")
    public String countTemperatureAboveThreshold(double threshold) {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_temperature\" and r._field == \"temperature\" and r._value > %.1f) |> count()",
            INFLUX_BUCKET, threshold
        );
        return executeQuery(query);
    }

    @Tool("Get recent CPU metrics samples (temperature and usage) with a specified limit")
    public String getRecentMetricsSample(int limit) {
        String query = String.format(
            "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => (r._measurement == \"cpu_temperature\" and r._field == \"temperature\") or (r._measurement == \"cpu_usage\" and r._field == \"usage_percent\")) |> limit(n: %d)",
            INFLUX_BUCKET, limit
        );
        return executeQuery(query);
    }

    @Tool("Calculate the Pearson correlation coefficient between CPU temperature and usage over the last 24 hours")
    public String calculateCorrelation() {
        // Create OkHttpClient with custom timeouts (5 minutes)
        OkHttpClient.Builder okHttpBuilder = new OkHttpClient.Builder()
            .readTimeout(5, TimeUnit.MINUTES)
            .writeTimeout(5, TimeUnit.MINUTES)
            .connectTimeout(5, TimeUnit.MINUTES);

        InfluxDBClientOptions options = InfluxDBClientOptions.builder()
            .url(INFLUX_URL)
            .authenticateToken(INFLUX_TOKEN.toCharArray())
            .okHttpClient(okHttpBuilder)
            .build();

        try (InfluxDBClient client = InfluxDBClientFactory.create(options)) {
            // Get temperature data
            String tempQuery = String.format(
                "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_temperature\" and r._field == \"temperature\") |> sort(columns: [\"_time\"])",
                INFLUX_BUCKET
            );

            // Get usage data
            String usageQuery = String.format(
                "from(bucket: \"%s\") |> range(start: -1d) |> filter(fn: (r) => r._measurement == \"cpu_usage\" and r._field == \"usage_percent\") |> sort(columns: [\"_time\"])",
                INFLUX_BUCKET
            );

            List<FluxTable> tempTables = client.getQueryApi().query(tempQuery, INFLUX_ORG);
            List<FluxTable> usageTables = client.getQueryApi().query(usageQuery, INFLUX_ORG);

            // Extract temperature values
            java.util.List<Double> temps = new java.util.ArrayList<>();
            for (FluxTable table : tempTables) {
                for (FluxRecord record : table.getRecords()) {
                    Object val = record.getValue();
                    if (val != null) {
                        temps.add(((Number) val).doubleValue());
                    }
                }
            }

            // Extract usage values
            java.util.List<Double> usages = new java.util.ArrayList<>();
            for (FluxTable table : usageTables) {
                for (FluxRecord record : table.getRecords()) {
                    Object val = record.getValue();
                    if (val != null) {
                        usages.add(((Number) val).doubleValue());
                    }
                }
            }

            // Use the minimum size to ensure pairing
            int minSize = Math.min(temps.size(), usages.size());
            if (minSize > 0) {
                temps = temps.subList(0, minSize);
                usages = usages.subList(0, minSize);
            }

            if (temps.size() < 2 || usages.size() < 2) {
                return String.format("Not enough data points to calculate correlation (minimum 2 required). Found: %d temperature points, %d usage points", temps.size(), usages.size());
            }

            double correlation = calculatePearsonCorrelation(temps, usages);

            return String.format(
                "Correlation Analysis:\n" +
                "- Pearson Correlation Coefficient: %.4f\n" +
                "- Data points analyzed: %d\n" +
                "- Interpretation: %s\n" +
                "- Relationship: %s",
                correlation,
                temps.size(),
                interpretCorrelation(correlation),
                correlation > 0 ? "Positive (higher CPU usage tends to correlate with higher temperature)" :
                correlation < 0 ? "Negative (higher CPU usage tends to correlate with lower temperature)" :
                "No correlation"
            );

        } catch (Exception e) {
            return "Error calculating correlation: " + e.getMessage();
        }
    }

    @Tool("Execute a custom Flux query on the metrics database")
    public String executeCustomQuery(String fluxQuery) {
        return executeQuery(fluxQuery);
    }

    private double calculatePearsonCorrelation(java.util.List<Double> x, java.util.List<Double> y) {
        int n = x.size();

        // Calculate means
        double meanX = x.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double meanY = y.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        // Calculate correlation
        double numerator = 0.0;
        double denomX = 0.0;
        double denomY = 0.0;

        for (int i = 0; i < n; i++) {
            double diffX = x.get(i) - meanX;
            double diffY = y.get(i) - meanY;
            numerator += diffX * diffY;
            denomX += diffX * diffX;
            denomY += diffY * diffY;
        }

        if (denomX == 0 || denomY == 0) {
            return 0.0;
        }

        return numerator / Math.sqrt(denomX * denomY);
    }

    private String interpretCorrelation(double r) {
        double abs = Math.abs(r);
        if (abs >= 0.9) return "Very strong correlation";
        if (abs >= 0.7) return "Strong correlation";
        if (abs >= 0.5) return "Moderate correlation";
        if (abs >= 0.3) return "Weak correlation";
        return "Very weak or no correlation";
    }

    private String executeQuery(String query) {
        // Create OkHttpClient with custom timeouts (5 minutes)
        OkHttpClient.Builder okHttpBuilder = new OkHttpClient.Builder()
            .readTimeout(5, TimeUnit.MINUTES)
            .writeTimeout(5, TimeUnit.MINUTES)
            .connectTimeout(5, TimeUnit.MINUTES);

        InfluxDBClientOptions options = InfluxDBClientOptions.builder()
            .url(INFLUX_URL)
            .authenticateToken(INFLUX_TOKEN.toCharArray())
            .okHttpClient(okHttpBuilder)
            .build();

        try (InfluxDBClient client = InfluxDBClientFactory.create(options)) {
            List<FluxTable> tables = client.getQueryApi().query(query, INFLUX_ORG);
            StringBuilder result = new StringBuilder();

            for (FluxTable table : tables) {
                for (FluxRecord record : table.getRecords()) {
                    result.append(String.format("Time: %s, Measurement: %s, Value: %s\n",
                            record.getTime(),
                            record.getMeasurement(),
                            record.getValue()));
                }
            }

            return result.length() > 0 ? result.toString() : "No data found";
        } catch (Exception e) {
            return "Error executing query: " + e.getMessage();
        }
    }

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return value != null ? value : defaultValue;
    }
}
