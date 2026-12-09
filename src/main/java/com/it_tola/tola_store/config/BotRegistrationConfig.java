package com.it_tola.tola_store.config;

import com.it_tola.tola_store.telegram.ProductTelegramBot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Configuration
@ConditionalOnProperty(prefix = "telegram.bot", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BotRegistrationConfig {

    private static final Logger log = LoggerFactory.getLogger(BotRegistrationConfig.class);
    private static final int MAX_ATTEMPTS = 5;
    private static final long INITIAL_DELAY_SECONDS = 5;

    @Bean
    public CommandLineRunner registerBot(ProductTelegramBot productTelegramBot) {
        return args -> {
            ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
            scheduler.execute(() -> attemptRegistration(productTelegramBot, scheduler, 1));
        };
    }

    private void attemptRegistration(ProductTelegramBot bot, ScheduledExecutorService scheduler, int attempt) {
        try {
            TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);
            telegramBotsApi.registerBot(bot);
            log.info("Telegram bot registered and polling for updates.");
            scheduler.shutdown();
        } catch (TelegramApiException e) {
            if (attempt >= MAX_ATTEMPTS) {
                log.error("Failed to register Telegram bot after {} attempts. Giving up.", attempt, e);
                scheduler.shutdown();
                return;
            }
            long delay = INITIAL_DELAY_SECONDS * (1L << (attempt - 1));
            log.warn("Failed to register Telegram bot (attempt {}/{}): {}. Retrying in {}s.",
                    attempt, MAX_ATTEMPTS, e.getMessage(), delay);
            scheduler.schedule(() -> attemptRegistration(bot, scheduler, attempt + 1), delay, TimeUnit.SECONDS);
        }
    }
}