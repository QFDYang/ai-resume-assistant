package com.airesume.service.ai;

import com.airesume.domain.entity.ApiConfig;
import com.airesume.domain.enums.TaskType;
import com.airesume.mapper.ApiConfigMapper;
import com.airesume.service.CryptoService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ModelRouter {
    private final ChatClient.Builder chatClientBuilder;
    private final ApiConfigMapper apiConfigMapper;
    private final CryptoService cryptoService;

    public ChatClient client(TaskType taskType) {
        return chatClientBuilder
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(taskType.getModel())
                        .build())
                .build();
    }

    public ChatClient client(TaskType taskType, Long userId) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(taskType.getModel())
                .build();

        ApiConfig config = apiConfigMapper.selectOne(
                new LambdaQueryWrapper<ApiConfig>().eq(ApiConfig::getUserId, userId));
        if (config != null && config.getCipherText() != null) {
            try {
                String apiKey = cryptoService.decrypt(config.getCipherText());
                OpenAiApi.Builder apiBuilder = OpenAiApi.builder().apiKey(apiKey);
                if (config.getBaseUrl() != null && !config.getBaseUrl().isBlank()) {
                    apiBuilder.baseUrl(config.getBaseUrl());
                }
                OpenAiApi openAiApi = apiBuilder.build();
                OpenAiChatModel chatModel = OpenAiChatModel.builder()
                        .openAiApi(openAiApi)
                        .defaultOptions(options)
                        .build();
                return ChatClient.builder(chatModel).build();
            } catch (Exception e) {
                log.warn("解密用户API Key失败, 回退到默认配置, userId={}", userId, e);
            }
        }

        return chatClientBuilder
                .defaultOptions(options)
                .build();
    }
}