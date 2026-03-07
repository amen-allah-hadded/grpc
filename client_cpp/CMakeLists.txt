cmake_minimum_required(VERSION 3.15)
project(client_cpp LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(PROTO_FILE "${CMAKE_CURRENT_SOURCE_DIR}/proto/prime_service.proto")

find_package(Protobuf REQUIRED)
find_package(gRPC CONFIG QUIET)

if(gRPC_FOUND)
  # Windows / vcpkg : gRPC trouvé via CMake config
  set(GRPC_PLUGIN $<TARGET_FILE:gRPC::grpc_cpp_plugin>)
  set(GRPC_LIBS gRPC::grpc++ protobuf::libprotobuf)
else()
  # Linux : utiliser pkg-config
  find_package(PkgConfig REQUIRED)
  pkg_check_modules(GRPC REQUIRED grpc++ grpc)
  find_program(GRPC_CPP_PLUGIN grpc_cpp_plugin REQUIRED)
  set(GRPC_PLUGIN ${GRPC_CPP_PLUGIN})
endif()

set(GEN_CPP "${CMAKE_CURRENT_BINARY_DIR}/prime_service.pb.cc")
set(GEN_H   "${CMAKE_CURRENT_BINARY_DIR}/prime_service.pb.h")
set(GEN_GRPC_CPP "${CMAKE_CURRENT_BINARY_DIR}/prime_service.grpc.pb.cc")
set(GEN_GRPC_H   "${CMAKE_CURRENT_BINARY_DIR}/prime_service.grpc.pb.h")

add_custom_command(
  OUTPUT ${GEN_CPP} ${GEN_H} ${GEN_GRPC_CPP} ${GEN_GRPC_H}
  COMMAND ${Protobuf_PROTOC_EXECUTABLE}
          --proto_path=${CMAKE_CURRENT_SOURCE_DIR}/proto
          --cpp_out=${CMAKE_CURRENT_BINARY_DIR}
          --grpc_out=${CMAKE_CURRENT_BINARY_DIR}
          --plugin=protoc-gen-grpc=${GRPC_PLUGIN}
          ${PROTO_FILE}
  DEPENDS ${PROTO_FILE}
)

add_executable(client_cpp
  src/main.cpp
  ${GEN_CPP} ${GEN_GRPC_CPP}
)

target_include_directories(client_cpp PRIVATE ${CMAKE_CURRENT_BINARY_DIR})

if(gRPC_FOUND)
  target_link_libraries(client_cpp PRIVATE ${GRPC_LIBS})
else()
  target_include_directories(client_cpp PRIVATE ${GRPC_INCLUDE_DIRS})
  target_link_libraries(client_cpp PRIVATE ${GRPC_LIBRARIES} ${Protobuf_LIBRARIES})
endif()
