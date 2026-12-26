package com.electromart.controller;

import com.electromart.dto.ChatTurn;
import com.electromart.dto.ChatbotReply;
import com.electromart.service.AI.OllamaService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/chatbot")
@RequiredArgsConstructor
public class ChatbotController {

    private static final String HISTORY_SESSION_KEY = "electromart.chat.history";
    private static final int MAX_HISTORY_MESSAGES = 12;

    private final OllamaService ollamaService;

    @PostMapping
    public ChatbotReply chat(
            @Valid @RequestBody ChatbotRequest request,
            HttpSession session) {

        List<ChatTurn> history = readHistory(session);
        ChatbotReply reply = ollamaService.chat(request.message(), history);

        history.add(new ChatTurn("user", request.message().trim()));
        String assistantHistory = reply.answer();
        if (!reply.products().isEmpty()) {
            String suggestedNames = reply.products().stream()
                    .map(product -> product.name())
                    .reduce((left, right) -> left + " | " + right)
                    .orElse("");
            assistantHistory += "\n[Sản phẩm đã gợi ý: " + suggestedNames + "]";
        }
        history.add(new ChatTurn("assistant", assistantHistory));
        while (history.size() > MAX_HISTORY_MESSAGES) {
            history.remove(0);
        }
        session.setAttribute(HISTORY_SESSION_KEY, history);

        return reply;
    }

    @DeleteMapping
    public ResponseEntity<Void> clearChat(HttpSession session) {
        session.removeAttribute(HISTORY_SESSION_KEY);
        return ResponseEntity.noContent().build();
    }

    private List<ChatTurn> readHistory(HttpSession session) {
        Object stored = session.getAttribute(HISTORY_SESSION_KEY);
        if (!(stored instanceof List<?> turns)) return new ArrayList<>();

        List<ChatTurn> history = new ArrayList<>();
        for (Object turn : turns) {
            if (turn instanceof ChatTurn chatTurn
                    && ("user".equals(chatTurn.role()) || "assistant".equals(chatTurn.role()))
                    && chatTurn.content() != null) {
                history.add(chatTurn);
            }
        }
        return history;
    }

    public record ChatbotRequest(
            @NotBlank(message = "Vui lòng nhập câu hỏi.")
            @Size(max = 1500, message = "Câu hỏi không được dài quá 1500 ký tự.")
            String message
    ) {
    }
}
