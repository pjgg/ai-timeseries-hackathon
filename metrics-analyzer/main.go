package main

import (
    "context"
    "fmt"
    "math"
    "math/rand"
    "os"
    "time"

    influxdb2 "github.com/influxdata/influxdb-client-go/v2"
)

func main() {
    url := getenv("INFLUX_URL", "http://localhost:8086")
    token := getenv("INFLUX_TOKEN", "my-super-token")
    org := getenv("INFLUX_ORG", "my_org")
    bucket := getenv("INFLUX_BUCKET", "system_metrics")

    client := influxdb2.NewClient(url, token)
    writeAPI := client.WriteAPIBlocking(org, bucket)
    fmt.Println("Started metrics collector with simulated data...")

    // Initialize random seed
    rand.Seed(time.Now().UnixNano())

    // State for simulation
    spikeMode := false
    spikeCounter := 0

    for {
        // 30% chance to enter spike mode
        if !spikeMode && rand.Float64() < 0.3 {
            spikeMode = true
            spikeCounter = rand.Intn(5) + 3 // Spike lasts 3-7 seconds
        }

        var cpuUsage, temp float64

        if spikeMode {
            // High CPU spike
            cpuUsage = 70.0 + rand.Float64()*20 // 70-90%
            spikeCounter--
            if spikeCounter <= 0 {
                spikeMode = false
            }
        } else {
            // Normal operation: lower CPU
            cpuUsage = 15.0 + rand.Float64()*35 // 15-50%
        }

        // Add small random variations to CPU
        cpuUsage += rand.Float64()*5 - 2.5

        // Clamp CPU values
        if cpuUsage < 10 {
            cpuUsage = 10
        }
        if cpuUsage > 95 {
            cpuUsage = 95
        }

        // Temperature is highly correlated with CPU usage
        // Formula: temp = 35 + (cpuUsage * 0.6) + small_random_noise
        // This creates a strong positive correlation (0.9+)
        temp = 35.0 + (cpuUsage * 0.6) + (rand.Float64()*4 - 2)

        // Clamp temperature values
        if temp < 40 {
            temp = 40
        }
        if temp > 90 {
            temp = 90
        }

        // Write CPU usage
        pUsage := influxdb2.NewPoint(
            "cpu_usage",
            map[string]string{"host": "local"},
            map[string]interface{}{"usage_percent": math.Round(cpuUsage*10) / 10},
            time.Now(),
        )

        err := writeAPI.WritePoint(context.Background(), pUsage)
        if err != nil {
            fmt.Println("Error writing usage:", err)
        }

        // Write temperature
        pTemp := influxdb2.NewPoint(
            "cpu_temperature",
            map[string]string{"host": "local"},
            map[string]interface{}{"temperature": math.Round(temp*10) / 10, "unit": "C"},
            time.Now(),
        )

        err = writeAPI.WritePoint(context.Background(), pTemp)
        if err != nil {
            fmt.Println("Error writing temperature:", err)
        }

        fmt.Printf("[%s] CPU Usage: %.1f%%, Temp: %.1f°C\n", time.Now().Format(time.RFC3339), cpuUsage, temp)

        time.Sleep(1 * time.Second)
    }
}

func getenv(key, fallback string) string {
    if val := os.Getenv(key); val != "" {
        return val
    }
    return fallback
}

