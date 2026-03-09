# Keep gRPC generated classes
-keep class io.grpc.** { *; }
-keep class com.google.protobuf.** { *; }
-keep class com.example.primeclient.proto.** { *; }

# Keep generated stub methods
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}
