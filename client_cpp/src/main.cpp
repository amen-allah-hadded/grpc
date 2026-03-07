
#include <iostream>
#include <memory>
#include <string>
#include <grpcpp/grpcpp.h>
#include "prime_service.grpc.pb.h"

using grpc::Channel;
using grpc::ClientContext;
using grpc::Status;
using prime::PrimeService;
using prime::PrimeRequest;
using prime::PrimeResponse;
using prime::FirstPrimesRequest;
using prime::PrimesList;
using prime::RangeRequest;
using prime::PrimeNumber;

class PrimeClient {
public:
  PrimeClient(std::shared_ptr<Channel> channel)
    : stub_(PrimeService::NewStub(channel)) {}

  void CheckPrime(int64_t n) {
    PrimeRequest req;
    req.set_number(n);
    PrimeResponse resp;
    ClientContext ctx;
    Status status = stub_->CheckPrime(&ctx, req, &resp);
    if (status.ok()) {
      std::cout << n << (resp.is_prime() ? " est premier." : " n'est pas premier.") << std::endl;
      std::cout << "Factorisation: " << resp.factorization() << std::endl;
    } else {
      std::cerr << "RPC failed: " << status.error_message() << std::endl;
    }
  }

  void GetFirstPrimes(int count) {
    FirstPrimesRequest req;
    req.set_count(count);
    PrimesList resp;
    ClientContext ctx;
    Status status = stub_->GetFirstPrimes(&ctx, req, &resp);
    if (status.ok()) {
      std::cout << "Premiers nombres premiers: ";
      for (auto p : resp.primes()) std::cout << p << " ";
      std::cout << std::endl;
    } else {
      std::cerr << "RPC failed: " << status.error_message() << std::endl;
    }
  }

  void GetPrimesInRange(int64_t min, int64_t max) {
    RangeRequest req;
    req.set_min(min);
    req.set_max(max);
    ClientContext ctx;
    std::unique_ptr<grpc::ClientReader<PrimeNumber>> reader(
      stub_->GetPrimesInRange(&ctx, req));
    PrimeNumber number;
    std::cout << "Nombres premiers dans [" << min << ", " << max << "]: ";
    while (reader->Read(&number)) {
      std::cout << number.value() << " ";
    }
    std::cout << std::endl;
    Status status = reader->Finish();
    if (!status.ok()) {
      std::cerr << "RPC failed: " << status.error_message() << std::endl;
    }
  }

private:
  std::unique_ptr<PrimeService::Stub> stub_;
};

int main(int argc, char** argv) {
  int port;
  std::cout << "Entrez le port du serveur: ";
  std::cin >> port;
  const std::string address = "localhost:" + std::to_string(port);
  PrimeClient client(grpc::CreateChannel(address, grpc::InsecureChannelCredentials()));

  std::cout << "Choisissez une opération:\n";
  std::cout << "1. Vérifier si un nombre est premier\n";
  std::cout << "2. Obtenir les n premiers nombres premiers\n";
  std::cout << "3. Obtenir les nombres premiers dans un intervalle\n";
  int choix;
  std::cin >> choix;

  if (choix == 1) {
    int64_t n;
    std::cout << "Entrer le nombre: ";
    std::cin >> n;
    client.CheckPrime(n);
  } else if (choix == 2) {
    int n;
    std::cout << "Entrer combien de nombres premiers: ";
    std::cin >> n;
    client.GetFirstPrimes(n);
  } else if (choix == 3) {
    int64_t min, max;
    std::cout << "Entrer min: ";
    std::cin >> min;
    std::cout << "Entrer max: ";
    std::cin >> max;
    client.GetPrimesInRange(min, max);
  } else {
    std::cout << "Choix invalide." << std::endl;
  }
  return 0;
}
