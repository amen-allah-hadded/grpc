package com.example.primeclient;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import com.example.primeclient.proto.PrimeServiceOuterClass.*;
import com.example.primeclient.proto.PrimeServiceGrpc;

/**
 * Singleton gRPC client.
 * Holds a single ManagedChannel and blocking stub, shared across the app.
 * Call GrpcClient.get() to obtain the instance; call shutdown() in onDestroy.
 */
public class GrpcClient {

    // ── Singleton ────────────────────────────────────────────────
    private static GrpcClient instance;

    public static synchronized GrpcClient get() {
        if (instance == null) {
            instance = new GrpcClient("10.0.2.2", 50052);
            // NOTE:
            //   10.0.2.2  → host machine from the Android emulator
            //   Replace with your server's real IP when running on a physical device.
        }
        return instance;
    }

    // ── Fields ────────────────────────────────────────────────────
    private final ManagedChannel channel;
    private final PrimeServiceGrpc.PrimeServiceBlockingStub stub;

    // ── Constructor ───────────────────────────────────────────────
    private GrpcClient(String host, int port) {
        channel = ManagedChannelBuilder
                .forAddress(host, port)
                .usePlaintext()             // matches Python server's insecure port
                .build();
        stub = PrimeServiceGrpc.newBlockingStub(channel);
    }

    // ── RPC: CheckPrime ───────────────────────────────────────────
    /**
     * Unary call. Returns a CheckPrimeResult with isPrime flag and factorization string.
     */
    public CheckPrimeResult checkPrime(long number) {
        PrimeRequest req = PrimeRequest.newBuilder()
                .setNumber(number)
                .build();

        PrimeResponse resp = stub
                .withDeadlineAfter(5, TimeUnit.SECONDS)
                .checkPrime(req);

        return new CheckPrimeResult(resp.getIsPrime(), resp.getFactorization());
    }

    // ── RPC: GetFirstPrimes ───────────────────────────────────────
    /**
     * Unary call. Returns a list of the first {@code count} prime numbers.
     */
    public List<Long> getFirstPrimes(int count) {
        FirstPrimesRequest req = FirstPrimesRequest.newBuilder()
                .setCount(count)
                .build();

        PrimesList resp = stub
                .withDeadlineAfter(10, TimeUnit.SECONDS)
                .getFirstPrimes(req);

        return resp.getPrimesList();
    }

    // ── RPC: GetPrimesInRange ─────────────────────────────────────
    /**
     * Server-streaming call. Collects all streamed PrimeNumber messages into a list.
     */
    public List<Long> getPrimesInRange(long min, long max) {
        RangeRequest req = RangeRequest.newBuilder()
                .setMin(min)
                .setMax(max)
                .build();

        Iterator<PrimeNumber> iter = stub
                .withDeadlineAfter(15, TimeUnit.SECONDS)
                .getPrimesInRange(req);

        List<Long> result = new ArrayList<>();
        while (iter.hasNext()) {
            result.add(iter.next().getValue());
        }
        return result;
    }

    // ── Lifecycle ─────────────────────────────────────────────────
    public void shutdown() {
        if (!channel.isShutdown()) {
            channel.shutdown();
        }
    }

    // ── Inner result type ─────────────────────────────────────────
    public static class CheckPrimeResult {
        public final boolean isPrime;
        public final String factorization;

        CheckPrimeResult(boolean isPrime, String factorization) {
            this.isPrime       = isPrime;
            this.factorization = factorization;
        }
    }
}
