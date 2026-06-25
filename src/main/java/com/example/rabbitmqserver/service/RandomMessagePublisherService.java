package com.example.rabbitmqserver.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.example.rabbitmqserver.config.RabbitMqConfig;

import jakarta.annotation.PreDestroy;

@Service
public class RandomMessagePublisherService {

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz";
    private static final int MAX_MESSAGE_HISTORY = 200;

    private final RabbitTemplate rabbitTemplate;
    private final SecureRandom random = new SecureRandom();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong sequence = new AtomicLong(0);
    private final Deque<PublishedMessage> messageHistory = new ArrayDeque<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private ScheduledFuture<?> task;

    public RandomMessagePublisherService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public synchronized String start() {
        if (running.get()) {
            return "already running";
        }

        task = scheduler.scheduleAtFixedRate(() -> {
            String message = randomEnglishString(8, 20);
            rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE_NAME, RabbitMqConfig.ROUTING_KEY, message);
            addToHistory(message);
        }, 0, 1, TimeUnit.SECONDS);

        running.set(true);
        return "started";
    }

    public synchronized String stop() {
        if (!running.get()) {
            return "already stopped";
        }

        if (task != null) {
            task.cancel(false);
            task = null;
        }

        running.set(false);
        return "stopped";
    }

    public boolean isRunning() {
        return running.get();
    }

    public List<PublishedMessage> getRecentMessages() {
        synchronized (messageHistory) {
            return new ArrayList<>(messageHistory);
        }
    }

    @PreDestroy
    public void shutdown() {
        if (task != null) {
            task.cancel(false);
        }
        scheduler.shutdownNow();
    }

    private String randomEnglishString(int minLength, int maxLength) {
        int length = random.nextInt(minLength, maxLength + 1);
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int index = random.nextInt(ALPHABET.length());
            builder.append(ALPHABET.charAt(index));
        }
        return builder.toString();
    }

    private void addToHistory(String message) {
        PublishedMessage published = new PublishedMessage(sequence.incrementAndGet(), message, Instant.now());
        synchronized (messageHistory) {
            messageHistory.addFirst(published);
            while (messageHistory.size() > MAX_MESSAGE_HISTORY) {
                messageHistory.removeLast();
            }
        }
    }

    public record PublishedMessage(long id, String content, Instant publishedAt) {
    }
}
