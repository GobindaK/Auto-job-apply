FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates && rm -rf /var/lib/apt/lists/*
ARG MINILM_REVISION=08a308f628bc9d6774b7922f319eb1b65afa1a82
RUN mkdir -p /workspace/model \
 && curl -fL --retry 3 "https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/${MINILM_REVISION}/onnx/model_quantized.onnx" -o /workspace/model/all-MiniLM-L6-v2-int8.onnx \
 && curl -fL --retry 3 "https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/${MINILM_REVISION}/vocab.txt" -o /workspace/model/vocab.txt \
 && test "$(stat -c%s /workspace/model/all-MiniLM-L6-v2-int8.onnx)" -gt 10000000 \
 && echo '2f9a2cd8a5955f62908d5087be47516e9d91849f50579c3e47c73fd2c563b224  /workspace/model/all-MiniLM-L6-v2-int8.onnx' | sha256sum -c - \
 && test "$(stat -c%s /workspace/model/vocab.txt)" -gt 100000
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
RUN apt-get update && apt-get install -y --no-install-recommends tesseract-ocr tesseract-ocr-eng \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/target/careerpilot-ai-backend-1.0.0.jar app.jar
COPY --from=build /workspace/model /app/model
ENV CAREERPILOT_MODEL_DIR=/app/model
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app/app.jar"]
