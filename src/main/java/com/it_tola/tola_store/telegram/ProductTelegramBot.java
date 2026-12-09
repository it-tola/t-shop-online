package com.it_tola.tola_store.telegram;

import com.it_tola.tola_store.config.property.TelegramBotProperties;
import com.it_tola.tola_store.dto.ProductDto;
import com.it_tola.tola_store.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty; // <-- ADD THIS IMPORT
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "telegram.bot", name = "enabled", havingValue = "true") // <-- ADD THIS
public class ProductTelegramBot extends TelegramLongPollingBot {

    private static final Logger log = LoggerFactory.getLogger(ProductTelegramBot.class);

    private final ProductService productService;
    private final TelegramBotProperties telegramBotProperties;

    public ProductTelegramBot(TelegramBotProperties telegramBotProperties, ProductService productService) {
        super(telegramBotProperties.getToken());
        this.telegramBotProperties = telegramBotProperties;
        this.productService = productService;
    }

    @Override
    public String getBotUsername() {
        return telegramBotProperties.getUsername();
    }

    @Override
    public void onUpdateReceived(Update update) {
        try {
            if (update.hasMessage() && update.getMessage().hasText()) {
                handleTextMessage(update);
            } else if (update.hasCallbackQuery()) {
                handleCallbackQuery(update.getCallbackQuery());
            }
        } catch (TelegramApiException e) {
            log.error("Failed to handle update", e);
        }
    }

    private void handleTextMessage(Update update) throws TelegramApiException {
        String text = update.getMessage().getText().trim();
        long chatId = update.getMessage().getChatId();

        switch (text) {
            case "/start" -> execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(" Welcome to SkinCare Store! Here are our products:")
                    .replyMarkup(listKeyboard())
                    .build());
            case "/list" -> execute(SendMessage.builder()
                    .chatId(chatId)
                    .text("Here are our products:")
                    .replyMarkup(listKeyboard())
                    .build());
            default -> execute(SendMessage.builder()
                    .chatId(chatId)
                    .text("Unknown command. Try /start or /list.")
                    .build());
        }
    }

    private void handleCallbackQuery(CallbackQuery callbackQuery) throws TelegramApiException {
        String data = callbackQuery.getData();
        long chatId = callbackQuery.getMessage().getChatId();
        int messageId = callbackQuery.getMessage().getMessageId();

        execute(new AnswerCallbackQuery(callbackQuery.getId()));

        if ("list".equals(data)) {
            showList(chatId, messageId);
            return;
        }

        if (data.startsWith("view:")) {
            UUID productId = UUID.fromString(data.substring("view:".length()));
            showProductDetail(chatId, messageId, productId);
        }
    }

    private void showList(long chatId, int messageId) throws TelegramApiException {
        try {
            execute(EditMessageText.builder()
                    .chatId(chatId)
                    .messageId(messageId)
                    .text("Here are our products:")
                    .replyMarkup(listKeyboard())
                    .build());
        } catch (TelegramApiException e) {
            deleteQuietly(chatId, messageId);
            execute(SendMessage.builder()
                    .chatId(chatId)
                    .text("Here are our products:")
                    .replyMarkup(listKeyboard())
                    .build());
        }
    }

    private void showProductDetail(long chatId, int messageId, UUID productId) throws TelegramApiException {
        ProductDto product;
        try {
            product = productService.getProductById(productId);
        } catch (RuntimeException e) {
            execute(EditMessageText.builder()
                    .chatId(chatId)
                    .messageId(messageId)
                    .text("Product not found.")
                    .replyMarkup(singleButtonKeyboard())
                    .build());
            return;
        }

        String caption = formatProductDetail(product);
        InlineKeyboardMarkup backButton = singleButtonKeyboard();
        String thumbnail = product.getThumbnail();

        if (isValidImageUrl(thumbnail)) {
            deleteQuietly(chatId, messageId);
            try {
                execute(SendPhoto.builder()
                        .chatId(chatId)
                        .photo(new InputFile(thumbnail))
                        .caption(caption)
                        .parseMode("Markdown")
                        .replyMarkup(backButton)
                        .build());
                return;
            } catch (TelegramApiException e) {
                log.warn("Failed to send photo for product {} (thumbnail='{}'), falling back to text",
                        productId, thumbnail, e);
                execute(SendMessage.builder()
                        .chatId(chatId)
                        .text(caption)
                        .parseMode("Markdown")
                        .replyMarkup(backButton)
                        .build());
                return;
            }
        }
        execute(EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(caption)
                .parseMode("Markdown")
                .replyMarkup(backButton)
                .build());
    }

    private boolean isValidImageUrl(String url) {
        return url != null
                && !url.isBlank()
                && (url.startsWith("http://") || url.startsWith("https://"));
    }

    private void deleteQuietly(long chatId, int messageId) {
        try {
            execute(DeleteMessage.builder()
                    .chatId(chatId)
                    .messageId(messageId)
                    .build());
        } catch (TelegramApiException e) {
            log.warn("Could not delete message {} in chat {}: {}", messageId, chatId, e.getMessage());
        }
    }

    private String formatProductDetail(ProductDto product) {
        return String.format(
                "*%s*%n" +
                        "Brand: %s%n" +
                        "Category: %s%n" +
                        "Price: $%s%n" +
                        "Stock: %s%n%n" +
                        "%s",
                escapeMarkdown(product.getName()),
                escapeMarkdown(product.getBrandName() != null ? product.getBrandName() : "N/A"),
                escapeMarkdown(product.getCategoryName() != null ? product.getCategoryName() : "N/A"),
                product.getSalePrice(),
                product.getAvailableStock(),
                escapeMarkdown(product.getDescription())
        );
    }

    private String escapeMarkdown(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace("_", "\\_")
                .replace("*", "\\*")
                .replace("`", "\\`")
                .replace("[", "\\[");
    }

    private InlineKeyboardMarkup listKeyboard() {
        List<ProductDto> products = productService.getAllProducts();

        List<List<InlineKeyboardButton>> rows = products.stream()
                .map(product -> List.of(InlineKeyboardButton.builder()
                        .text(product.getName())
                        .callbackData("view:" + product.getId())
                        .build()))
                .toList();

        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    private InlineKeyboardMarkup singleButtonKeyboard() {
        InlineKeyboardButton button = InlineKeyboardButton.builder()
                .text("« Back to list")
                .callbackData("list")
                .build();
        return InlineKeyboardMarkup.builder().keyboardRow(List.of(button)).build();
    }
}