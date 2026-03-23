package com.siemapp.controller;

import com.siemapp.model.LogEntry;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class LogWSController {

    private final SimpMessagingTemplate messagingTemplate;

    public LogWSController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void sendLog(LogEntry log) {
        messagingTemplate.convertAndSend("/topic/logs", log);
    }
}
