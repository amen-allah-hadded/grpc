
import java.util.Iterator;
import java.util.Scanner;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import prime.PrimeServiceGrpc;
import prime.PrimeServiceOuterClass.*;
import prime.PrimeServiceOuterClass.FirstPrimesRequest;
import prime.PrimeServiceOuterClass.PrimeNumber;
import prime.PrimeServiceOuterClass.PrimeRequest;
import prime.PrimeServiceOuterClass.PrimeResponse;
import prime.PrimeServiceOuterClass.PrimesList;
import prime.PrimeServiceOuterClass.RangeRequest;

public class PrimeClient {

    private final ManagedChannel channel;
    private final PrimeServiceGrpc.PrimeServiceBlockingStub blockingStub;

    public PrimeClient(String host, int port) {
        channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        blockingStub = PrimeServiceGrpc.newBlockingStub(channel);
    }

    public void shutdown() {
        channel.shutdown();
    }

    public void checkPrime(long number) {
        PrimeRequest request = PrimeRequest.newBuilder()
                .setNumber(number)
                .build();

        PrimeResponse response = blockingStub.checkPrime(request);

        if (response.getIsPrime()) {
            System.out.println(number + " est premier!");
        } else {
            System.out.println(number + " n'est pas premier.");
            System.out.println("Factorisation: " + response.getFactorization());
        }
    }

    public void getFirstPrimes(int count) {
        FirstPrimesRequest request = FirstPrimesRequest.newBuilder()
                .setCount(count)
                .build();

        PrimesList response = blockingStub.getFirstPrimes(request);
        System.out.println("Les " + count + " premiers nombres premiers:");
        System.out.println(response.getPrimesList());
    }

    public void getPrimesInRange(long min, long max) {
        RangeRequest request = RangeRequest.newBuilder()
                .setMin(min)
                .setMax(max)
                .build();

        Iterator<PrimeNumber> primes = blockingStub.getPrimesInRange(request);
        System.out.println("Nombres premiers entre " + min + " et " + max + ":");
        while (primes.hasNext()) {
            PrimeNumber prime = primes.next();
            System.out.print(prime.getValue() + " ");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        PrimeClient client = new PrimeClient("localhost", 50052);
        Scanner scanner = new Scanner(System.in);

        try {
            while (true) {
                System.out.println("\n=== MENU DES SERVICES PREMIERS ===");
                System.out.println("1. Vérifier si un nombre est premier");
                System.out.println("2. Obtenir les n premiers nombres premiers");
                System.out.println("3. Obtenir les nombres premiers dans un intervalle");
                System.out.println("4. Quitter");
                System.out.print("Votre choix: ");

                int choix = scanner.nextInt();

                switch (choix) {
                    case 1:
                        System.out.print("Entrez un nombre: ");
                        long n = scanner.nextLong();
                        client.checkPrime(n);
                        break;
                    case 2:
                        System.out.print("Combien de nombres premiers? ");
                        int count = scanner.nextInt();
                        client.getFirstPrimes(count);
                        break;
                    case 3:
                        System.out.print("Entrez la valeur minimale: ");
                        long min = scanner.nextLong();
                        System.out.print("Entrez la valeur maximale: ");
                        long max = scanner.nextLong();
                        client.getPrimesInRange(min, max);
                        break;
                    case 4:
                        System.out.println("Au revoir!");
                        return;
                    default:
                        System.out.println("Choix invalide!");
                }
            }
        } finally {
            client.shutdown();
            scanner.close();
        }
    }
}
