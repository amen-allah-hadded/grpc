# gRPC Multi-Client Prime Service

Application gRPC distribuée avec un serveur Python et trois clients (Java, C++ et Android).

## Structure du Projet

```
grpc-main/
├── proto/                   # Définition Protobuf partagée
│   └── prime_service.proto
├── server_python/           # Serveur gRPC (Python)
│   ├── server.py
│   ├── requirements.txt
│   └── generated/           # Code généré par protoc
├── client_java/             # Client Java (Maven)
│   ├── pom.xml
│   └── src/main/java/com/client/PrimeClient.java
├── client_cpp/              # Client C++ (CMake)
│   ├── CMakeLists.txt
│   ├── proto/prime_service.proto
│   └── src/main.cpp
├── client_android/          # Client Android (Gradle)
│   └── PrimeGrpcApp/
│       ├── build.gradle
│       └── app/src/main/
│           ├── proto/prime_service.proto
│           └── java/com/example/primeclient/
│               ├── GrpcClient.java
│               └── PrimeActivity.java
├── vcpkg/                   # Gestionnaire de dépendances C++
└── README.md
```

## Prérequis

| Composant          | Dépendances                                                        |
| ------------------ | ------------------------------------------------------------------ |
| **Serveur Python** | Python 3.7+, `grpcio`, `grpcio-tools`                              |
| **Client Java**    | Java 11+, Maven                                                    |
| **Client C++**     | CMake 3.15+, compilateur C++17 (MSVC), gRPC & Protobuf (via vcpkg) |
| **Client Android** | Android Studio Hedgehog+, JDK 11+                                  |

## Définition du Service (Protobuf)

Le service `PrimeService` expose 3 RPCs :

| RPC                | Type             | Entrée                                  | Sortie                                                  |
| ------------------ | ---------------- | --------------------------------------- | ------------------------------------------------------- |
| `CheckPrime`       | Unaire           | `PrimeRequest { int64 number }`         | `PrimeResponse { bool is_prime, string factorization }` |
| `GetFirstPrimes`   | Unaire           | `FirstPrimesRequest { int32 count }`    | `PrimesList { repeated int64 primes }`                  |
| `GetPrimesInRange` | Server streaming | `RangeRequest { int64 min, int64 max }` | `stream PrimeNumber { int64 value }`                    |

## Installation & Exécution

### 1. Serveur Python

```bash
cd server_python
pip install -r requirements.txt
python server.py
```

Le serveur démarre sur le port **50052**.

### 2. Client Java

```bash
cd client_java
mvn clean compile exec:java
```

### 3. Client C++

#### Installation des dépendances (si pas déjà fait)

```bash
cd vcpkg
.\bootstrap-vcpkg.bat
.\vcpkg install grpc:x64-windows protobuf:x64-windows
```

#### Build

```bash
cd client_cpp
cmake -S . -B build -DCMAKE_TOOLCHAIN_FILE=../vcpkg/scripts/buildsystems/vcpkg.cmake
cmake --build build --config Release
```

#### Exécution

```bash
.\build\Release\client_cpp.exe
```

### 4. Client Android

1. Ouvrir le dossier `client_android/PrimeGrpcApp` dans **Android Studio**.
2. Modifier l'adresse du serveur dans `GrpcClient.java` :
   - Émulateur : `10.0.2.2` (par défaut)
   - Appareil physique : l'IP LAN de votre machine (ex: `192.168.1.x`)
3. Cliquer sur **Run ▶** — Gradle génère automatiquement les classes Java depuis le proto.

> **Note :** `android:usesCleartextTraffic="true"` est activé dans le manifest car le serveur utilise un port non sécurisé. En production, utilisez TLS.

## Utilisation

Les trois clients proposent un menu interactif :

1. **Vérifier si un nombre est premier** — retourne si le nombre est premier + sa factorisation
2. **Obtenir les n premiers nombres premiers** — retourne la liste des n premiers premiers
3. **Obtenir les premiers dans un intervalle [min, max]** — streaming des nombres premiers dans l'intervalle

## Pousser les modifications sur GitHub

```bash
# Se placer à la racine du projet
cd grpc-main

# Initialiser git (si pas déjà fait)
git init
git remote add origin https://github.com/<votre-utilisateur>/<votre-repo>.git

# Ajouter tous les fichiers modifiés
git add .

# Créer un commit
git commit -m "Ajout du client Android + mise à jour README"

# Pousser sur la branche principale
git push -u origin main
```

> Remplacez `<votre-utilisateur>` et `<votre-repo>` par vos identifiants GitHub.
