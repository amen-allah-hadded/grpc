# PrimeGrpcApp — Android gRPC Client

Android client for the `PrimeService` gRPC server (Python, port 50052).

## Project structure

```
PrimeGrpcApp/
├── build.gradle                          ← root Gradle config
├── settings.gradle
├── gradle.properties
└── app/
    ├── build.gradle                      ← gRPC + protobuf plugin config
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── proto/
        │   └── prime_service.proto       ← same proto as the Python server
        ├── java/com/example/primeclient/
        │   ├── GrpcClient.java           ← singleton channel + all RPC calls
        │   └── PrimeActivity.java        ← UI controller
        └── res/
            ├── layout/activity_prime.xml
            ├── drawable/edit_text_bg.xml
            └── values/
                ├── colors.xml
                ├── strings.xml
                └── themes.xml
```

## Quick start

### 1. Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 11+
- Python gRPC server running on your machine

### 2. Start the Python server
```bash
pip install grpcio grpcio-tools
python -m grpc_tools.protoc -I. --python_out=generated \
       --grpc_python_out=generated prime_service.proto
python server.py
# → Listening on [::]:50052
```

### 3. Open the project
File → Open → select the `PrimeGrpcApp` folder.

### 4. Server address
| Run target        | Address in GrpcClient.java |
|-------------------|---------------------------|
| Android Emulator  | `10.0.2.2`  ← default     |
| Physical device   | Your machine's LAN IP, e.g. `192.168.1.x` |

Edit `GrpcClient.java` line:
```java
instance = new GrpcClient("10.0.2.2", 50052);
```

### 5. Build & run
Click **Run ▶** — the Gradle sync will auto-generate Java classes from the proto.

## How it works

| RPC              | Type            | Class method                     |
|------------------|-----------------|----------------------------------|
| `CheckPrime`     | Unary           | `GrpcClient.checkPrime(long)`    |
| `GetFirstPrimes` | Unary           | `GrpcClient.getFirstPrimes(int)` |
| `GetPrimesInRange` | Server-stream | `GrpcClient.getPrimesInRange(long, long)` |

All network calls run on a background `ExecutorService`; results are posted back
to the main thread via `runOnUiThread()`.

## Notes
- `android:usesCleartextTraffic="true"` is set in the manifest because the Python
  server uses an insecure port. For production, use TLS and
  `grpc.SslCredentials` / `TlsChannelCredentials`.
- Range queries are capped at 1 000 000 in the UI to avoid timeouts.
