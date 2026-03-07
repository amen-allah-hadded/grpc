import grpc
import concurrent.futures
import math
from generated import prime_service_pb2, prime_service_pb2_grpc
import threading
from datetime import datetime

class PrimeServicer(prime_service_pb2_grpc.PrimeServiceServicer):
    # Dictionnaire pour stocker l'état des clients
    clients = set()
    lock = threading.Lock()
    
    def is_prime(self, n):
        """Vérifie si un nombre est premier"""
        if n < 2:
            return False
        for i in range(2, int(math.sqrt(n)) + 1):
            if n % i == 0:
                return False
        return True
    
    def factorize(self, n):
        """Factorise un nombre en facteurs premiers"""
        factors = []
        temp = n
        i = 2
        while i * i <= temp:
            while temp % i == 0:
                factors.append(i)
                temp //= i
            i += 1
        if temp > 1:
            factors.append(temp)
        return factors
    
    def get_first_n_primes(self, n):
        """Retourne les n premiers nombres premiers"""
        primes = []
        num = 2
        while len(primes) < n:
            if self.is_prime(num):
                primes.append(num)
            num += 1
        return primes
    
    # Implémentation des méthodes RPC
    def CheckPrime(self, request, context):
        client_addr = context.peer()
        with self.lock:
            if client_addr not in self.clients:
                self.clients.add(client_addr)
                print(f"[{datetime.now().strftime('%H:%M:%S')}] Nouveau client connecté : {client_addr}")
            else:
                print(f"[{datetime.now().strftime('%H:%M:%S')}] Requête de client existant : {client_addr}")
        number = request.number
        is_prime = self.is_prime(number)
        
        response = prime_service_pb2.PrimeResponse()
        response.is_prime = is_prime
        
        if not is_prime:
            factors = self.factorize(number)
            response.factorization = '*'.join(str(f) for f in factors)
        else:
            response.factorization = f"{number} est premier"
            
        return response
    
    def GetFirstPrimes(self, request, context):
        client_addr = context.peer()
        with self.lock:
            if client_addr not in self.clients:
                self.clients.add(client_addr)
                print(f"[{datetime.now().strftime('%H:%M:%S')}] Nouveau client connecté : {client_addr}")
            else:
                print(f"[{datetime.now().strftime('%H:%M:%S')}] Requête de client existant : {client_addr}")
        count = request.count
        primes = self.get_first_n_primes(count)
        
        response = prime_service_pb2.PrimesList()
        response.primes.extend(primes)
        return response
    
    def GetPrimesInRange(self, request, context):
        client_addr = context.peer()
        with self.lock:
            if client_addr not in self.clients:
                self.clients.add(client_addr)
                print(f"[{datetime.now().strftime('%H:%M:%S')}] Nouveau client connecté : {client_addr}")
            else:
                print(f"[{datetime.now().strftime('%H:%M:%S')}] Requête de client existant : {client_addr}")
        min_val = request.min
        max_val = request.max
        
        for num in range(max(2, min_val), max_val + 1):
            if self.is_prime(num):
                yield prime_service_pb2.PrimeNumber(value=num)

def serve():
    server = grpc.server(concurrent.futures.ThreadPoolExecutor(max_workers=10))
    prime_service_pb2_grpc.add_PrimeServiceServicer_to_server(PrimeServicer(), server)
    server.add_insecure_port('[::]:50052')
    print("Serveur Python démarré sur le port 50052...")
    server.start()
    server.wait_for_termination()

if __name__ == '__main__':
    serve()