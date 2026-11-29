package com.careerpilot.ai.service;

import ai.onnxruntime.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.LongBuffer;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;

@Component
public class LocalMiniLmEncoder {
    private static final int MAX_TOKENS = 128;
    private static final String MODEL_URL =
        "https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/08a308f628bc9d6774b7922f319eb1b65afa1a82/onnx/model_quantized.onnx";
    private static final String VOCAB_URL =
        "https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/08a308f628bc9d6774b7922f319eb1b65afa1a82/vocab.txt";

    private final Path modelPath;
    private final Path vocabPath;
    private volatile OrtEnvironment environment;
    private volatile OrtSession session;
    private volatile Map<String, Integer> vocabulary;

    public LocalMiniLmEncoder(@Value("${CAREERPILOT_MODEL_DIR:/tmp/careerpilot-model}") String modelDir) {
        Path directory = Paths.get(modelDir);
        this.modelPath = directory.resolve("all-MiniLM-L6-v2-int8.onnx");
        this.vocabPath = directory.resolve("vocab.txt");
    }

    public double similarity(String left, String right) {
        try {
            float[] a = embed(left);
            float[] b = embed(right);
            return cosine(a, b);
        } catch (Exception e) {
            throw new IllegalStateException("Local semantic model is unavailable", e);
        }
    }

    private float[] embed(String text) throws Exception {
        ensureLoaded();
        List<Integer> ids = tokenize(text);
        if (ids.size() > MAX_TOKENS) ids = ids.subList(0, MAX_TOKENS);
        long[] inputIds = ids.stream().mapToLong(Integer::longValue).toArray();
        long[] mask = new long[inputIds.length];
        Arrays.fill(mask, 1L);
        long[] types = new long[inputIds.length];

        Map<String, OnnxTensor> inputs = new HashMap<>();
        try {
            inputs.put("input_ids", OnnxTensor.createTensor(environment, LongBuffer.wrap(inputIds), new long[]{1, inputIds.length}));
            if (session.getInputNames().contains("attention_mask")) {
                inputs.put("attention_mask", OnnxTensor.createTensor(environment, LongBuffer.wrap(mask), new long[]{1, mask.length}));
            }
            if (session.getInputNames().contains("token_type_ids")) {
                inputs.put("token_type_ids", OnnxTensor.createTensor(environment, LongBuffer.wrap(types), new long[]{1, types.length}));
            }
            try (OrtSession.Result result = session.run(inputs)) {
                Object output = result.get(0).getValue();
                if (output instanceof float[][][] values) {
                    int dimensions = values[0][0].length;
                    float[] pooled = new float[dimensions];
                    for (int token = 0; token < Math.min(values[0].length, mask.length); token++) {
                        if (mask[token] == 0) continue;
                        for (int d = 0; d < dimensions; d++) pooled[d] += values[0][token][d];
                    }
                    for (int d = 0; d < dimensions; d++) pooled[d] /= Math.max(1, mask.length);
                    return pooled;
                }
                if (output instanceof float[][] values) return values[0];
                throw new IllegalStateException("Unexpected embedding output: " + output.getClass().getName());
            }
        } finally {
            for (OnnxTensor tensor : inputs.values()) tensor.close();
        }
    }

    private synchronized void ensureLoaded() throws Exception {
        if (session != null) return;
        Files.createDirectories(modelPath.getParent());
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();
        downloadIfMissing(http, MODEL_URL, modelPath);
        downloadIfMissing(http, VOCAB_URL, vocabPath);
        Map<String, Integer> words = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(vocabPath)) {
            String line;
            int index = 0;
            while ((line = reader.readLine()) != null) words.put(line.trim(), index++);
        }
        if (!words.containsKey("[CLS]") || !words.containsKey("[SEP]") || !words.containsKey("[UNK]")) {
            throw new IOException("Downloaded tokenizer vocabulary is invalid");
        }
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions options = new OrtSession.SessionOptions();
        options.setIntraOpNumThreads(1);
        options.setInterOpNumThreads(1);
        this.session = env.createSession(modelPath.toString(), options);
        this.environment = env;
        this.vocabulary = Collections.unmodifiableMap(words);
    }

    private void downloadIfMissing(HttpClient http, String url, Path target) throws Exception {
        if (Files.exists(target) && Files.size(target) > 1024) return;
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(3)).GET().build();
        HttpResponse<Path> response = http.send(request, HttpResponse.BodyHandlers.ofFile(target));
        if (response.statusCode() < 200 || response.statusCode() >= 300 || Files.size(target) < 1024) {
            Files.deleteIfExists(target);
            throw new IOException("Could not download local sentence model (HTTP " + response.statusCode() + ")");
        }
    }

    private List<Integer> tokenize(String input) {
        Map<String, Integer> vocab = vocabulary;
        List<Integer> result = new ArrayList<>();
        result.add(vocab.get("[CLS]"));
        Matcher matcher = Pattern.compile("[a-z0-9]+|[^\\s\\w]", Pattern.CASE_INSENSITIVE).matcher(input.toLowerCase(Locale.ROOT));
        while (matcher.find() && result.size() < MAX_TOKENS - 1) {
            String token = matcher.group();
            if (vocab.containsKey(token)) {
                result.add(vocab.get(token));
                continue;
            }
            int start = 0;
            List<Integer> pieces = new ArrayList<>();
            boolean failed = false;
            while (start < token.length()) {
                int end = token.length();
                Integer found = null;
                while (start < end) {
                    String piece = (start == 0 ? "" : "##") + token.substring(start, end);
                    found = vocab.get(piece);
                    if (found != null) break;
                    end--;
                }
                if (found == null) { failed = true; break; }
                pieces.add(found);
                start = end;
            }
            if (failed) result.add(vocab.get("[UNK]")); else result.addAll(pieces);
        }
        result.add(vocab.get("[SEP]"));
        return result;
    }

    private double cosine(float[] a, float[] b) {
        if (a.length != b.length) return 0;
        double dot = 0, aa = 0, bb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            aa += a[i] * a[i];
            bb += b[i] * b[i];
        }
        if (aa == 0 || bb == 0) return 0;
        return Math.max(0, Math.min(1, dot / (Math.sqrt(aa) * Math.sqrt(bb))));
    }
}
