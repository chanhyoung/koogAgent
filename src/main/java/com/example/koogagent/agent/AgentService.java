package com.example.koogagent.agent;

import ai.koog.agents.core.agent.AIAgent;
import ai.koog.prompt.executor.clients.anthropic.AnthropicClientSettings;
import ai.koog.prompt.executor.clients.anthropic.AnthropicLLMClient;
import ai.koog.prompt.executor.clients.anthropic.AnthropicModels;
import ai.koog.prompt.executor.llms.SingleLLMPromptExecutor;
import io.ktor.client.HttpClient;
import io.ktor.client.HttpClientConfig;
import io.ktor.client.engine.apache5.Apache5Engine;
import io.ktor.client.engine.apache5.Apache5EngineConfig;
import kotlin.Unit;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.impl.nio.PoolingAsyncClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.ClientTlsStrategyBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.FileInputStream;
import java.security.KeyStore;

@Slf4j
@Service
public class AgentService {

    private final AIAgent<String, String> agent;

    public AgentService(@Value("${anthropic.api-key}") String apiKey,
                        @Value("${ssl.truststore.path:D:/sandbox/koogAgent/truststore.jks}") String trustStorePath,
                        @Value("${ssl.truststore.password:changeit}") String trustStorePassword) throws Exception {

        SSLContext sslContext = buildSslContext(trustStorePath, trustStorePassword);
        log.info("Custom SSLContext ready (truststore: {})", trustStorePath);

        this.agent = AIAgent.builder()
                .promptExecutor(buildExecutor(apiKey, sslContext))
                .llmModel(AnthropicModels.Sonnet_4)
                .systemPrompt("""
                        You are a coding agent similar to Claude Code.
                        You help users with software engineering tasks:
                        writing code, debugging, refactoring, and explaining code.
                        Be concise and precise. When writing code, include only what's needed.
                        """)
                .maxIterations(10)
                .build();

        log.info("Koog Agent initialized with Anthropic Claude Sonnet 4");
    }

    public String run(String userInput) {
        log.info("Running agent with input: {}", userInput);
        String result = agent.run(userInput);
        log.info("Agent result: {}", result);
        return result;
    }

    private SingleLLMPromptExecutor buildExecutor(String apiKey, SSLContext sslContext) {
        Apache5EngineConfig engineConfig = new Apache5EngineConfig();

        var tlsStrategy = ClientTlsStrategyBuilder.create()
                .setSslContext(sslContext)
                .build();

        var connManager = PoolingAsyncClientConnectionManagerBuilder.create()
                .setTlsStrategy(tlsStrategy)
                .build();

        engineConfig.customizeClient(builder -> {
            builder.setConnectionManager(connManager);
            return Unit.INSTANCE;
        });

        HttpClient ktorClient = new HttpClient(new Apache5Engine(engineConfig), new HttpClientConfig<>());
        AnthropicLLMClient client = new AnthropicLLMClient(apiKey, new AnthropicClientSettings(), ktorClient);
        return new SingleLLMPromptExecutor(client);
    }

    private SSLContext buildSslContext(String trustStorePath, String trustStorePassword) throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
        try (FileInputStream fis = new FileInputStream(trustStorePath)) {
            keyStore.load(fis, trustStorePassword.toCharArray());
        }

        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(keyStore);

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, tmf.getTrustManagers(), null);
        return sslContext;
    }
}
