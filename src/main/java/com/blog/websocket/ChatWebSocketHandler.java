package com.blog.websocket;

import com.blog.entity.ChatMessage;
import com.blog.entity.FriendApply;
import com.blog.entity.User;
import com.blog.mapper.FriendApplyMapper;
import com.blog.service.ChatService;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ChatService chatService;
    private final FriendApplyMapper friendApplyMapper;
    private final Gson gson = new Gson();

    // 存储用户ID到WebSocket会话的映射
    private static final Map<Integer, WebSocketSession> onlineUsers = new ConcurrentHashMap<>();

    // 存储WebSocket会话ID到用户ID的映射
    private static final Map<String, Integer> sessionUserMap = new ConcurrentHashMap<>();

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 从URL参数中获取用户ID
        String query = session.getUri().getQuery();
        if (query != null && query.startsWith("userId=")) {
            Integer userId = Integer.parseInt(query.substring(7));
            onlineUsers.put(userId, session);
            sessionUserMap.put(session.getId(), userId);
            log.info("用户 {} 已连接WebSocket", userId);

            // 通知所有好友该用户上线
            notifyFriendsOnlineStatus(userId, true);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        try {
            JsonObject json = gson.fromJson(payload, JsonObject.class);
            String type = json.get("type").getAsString();

            Integer senderId = sessionUserMap.get(session.getId());
            if (senderId == null) {
                return;
            }

            switch (type) {
                case "chat":
                    handleChatMessage(senderId, json);
                    break;
                case "read":
                    handleReadMessage(senderId, json);
                    break;
                case "apply":
                    handleFriendApply(senderId, json);
                    break;
                case "accept":
                    handleAcceptApply(senderId, json);
                    break;
                case "reject":
                    handleRejectApply(senderId, json);
                    break;
                case "ping":
                    handlePing(session);
                    break;
                default:
                    log.warn("未知消息类型: {}", type);
            }
        } catch (Exception e) {
            log.error("处理WebSocket消息失败: {}", e.getMessage(), e);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        Integer userId = sessionUserMap.remove(session.getId());
        if (userId != null) {
            onlineUsers.remove(userId);
            log.info("用户 {} 已断开WebSocket", userId);

            // 通知所有好友该用户下线
            notifyFriendsOnlineStatus(userId, false);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket传输错误: {}", exception.getMessage());
        session.close();
    }

    /**
     * 处理聊天消息
     */
    private void handleChatMessage(Integer senderId, JsonObject json) {
        Integer toUserId = json.get("toUserId").getAsInt();
        Integer msgType = json.get("msgType").getAsInt();
        String content = json.get("content").getAsString();

        log.info("用户 {} 发送消息给用户 {}, 类型: {}, 内容长度: {}", senderId, toUserId, msgType, content.length());

        // 保存消息到数据库
        ChatMessage savedMsg = chatService.sendMessage(senderId, toUserId, msgType, content);

        // 获取时间，如果为空则使用当前时间
        String timeStr = savedMsg.getCreateTime() != null 
            ? savedMsg.getCreateTime().format(TIME_FORMATTER)
            : LocalDateTime.now().format(TIME_FORMATTER);

        // 构建响应消息
        JsonObject response = new JsonObject();
        response.addProperty("type", "chat");
        response.addProperty("msgId", savedMsg.getMsgId());
        response.addProperty("fromUserId", senderId);
        response.addProperty("toUserId", toUserId);
        response.addProperty("msgType", msgType);
        response.addProperty("content", content);
        response.addProperty("time", timeStr);

        // 发送给接收者（如果在线）
        WebSocketSession receiverSession = onlineUsers.get(toUserId);
        if (receiverSession != null && receiverSession.isOpen()) {
            try {
                receiverSession.sendMessage(new TextMessage(gson.toJson(response)));
                log.info("消息已发送给用户 {}", toUserId);
            } catch (IOException e) {
                log.error("发送消息给用户 {} 失败: {}", toUserId, e.getMessage());
            }
        } else {
            log.warn("用户 {} 不在线或会话已关闭", toUserId);
        }

        // 发送回执给发送者
        JsonObject receipt = new JsonObject();
        receipt.addProperty("type", "receipt");
        receipt.addProperty("msgId", savedMsg.getMsgId());
        receipt.addProperty("status", 1);
        receipt.addProperty("time", timeStr);

        WebSocketSession senderSession = onlineUsers.get(senderId);
        if (senderSession != null && senderSession.isOpen()) {
            try {
                senderSession.sendMessage(new TextMessage(gson.toJson(receipt)));
            } catch (IOException e) {
                log.error("发送回执给用户 {} 失败: {}", senderId, e.getMessage());
            }
        }
    }

    /**
     * 处理已读消息
     */
    private void handleReadMessage(Integer userId, JsonObject json) {
        Integer otherUserId = json.get("otherUserId").getAsInt();
        chatService.markSessionAsRead(userId, otherUserId);

        // 通知对方消息已读
        JsonObject response = new JsonObject();
        response.addProperty("type", "read");
        response.addProperty("readerId", userId);

        WebSocketSession otherSession = onlineUsers.get(otherUserId);
        if (otherSession != null && otherSession.isOpen()) {
            try {
                otherSession.sendMessage(new TextMessage(gson.toJson(response)));
            } catch (IOException e) {
                log.error("发送已读通知给用户 {} 失败: {}", otherUserId, e.getMessage());
            }
        }
    }

    /**
     * 处理好友申请
     */
    private void handleFriendApply(Integer applicantId, JsonObject json) {
        Integer targetUserId = json.get("targetUserId").getAsInt();
        String applyMsg = json.has("applyMsg") ? json.get("applyMsg").getAsString() : "";

        chatService.sendFriendApply(applicantId, targetUserId, applyMsg);

        // 通知被申请人
        JsonObject response = new JsonObject();
        response.addProperty("type", "apply");
        response.addProperty("applicantId", applicantId);

        WebSocketSession targetSession = onlineUsers.get(targetUserId);
        if (targetSession != null && targetSession.isOpen()) {
            try {
                targetSession.sendMessage(new TextMessage(gson.toJson(response)));
            } catch (IOException e) {
                log.error("发送好友申请通知给用户 {} 失败: {}", targetUserId, e.getMessage());
            }
        }
    }

    /**
     * 处理同意好友申请 - 只通知申请人刷新好友列表
     */
    private void handleAcceptApply(Integer userId, JsonObject json) {
        Long applyId = json.get("applyId").getAsLong();
        
        // 查询申请人的ID
        FriendApply apply = friendApplyMapper.selectById(applyId);
        if (apply == null) {
            return;
        }
        
        Integer applicantId = apply.getApplicantId();
        
        // 通知申请人刷新好友列表
        JsonObject response = new JsonObject();
        response.addProperty("type", "accept");
        response.addProperty("fromUserId", userId);
        
        WebSocketSession applicantSession = onlineUsers.get(applicantId);
        if (applicantSession != null && applicantSession.isOpen()) {
            try {
                applicantSession.sendMessage(new TextMessage(gson.toJson(response)));
                log.info("通知用户 {} 刷新好友列表", applicantId);
            } catch (IOException e) {
                log.error("发送accept通知给用户 {} 失败: {}", applicantId, e.getMessage());
            }
        }
    }

    /**
     * 处理拒绝好友申请
     */
    private void handleRejectApply(Integer userId, JsonObject json) {
        Long applyId = json.get("applyId").getAsLong();
        chatService.handleFriendApply(applyId, 2);
    }

    /**
     * 处理心跳
     */
    private void handlePing(WebSocketSession session) {
        try {
            JsonObject pong = new JsonObject();
            pong.addProperty("type", "pong");
            session.sendMessage(new TextMessage(gson.toJson(pong)));
        } catch (IOException e) {
            log.error("发送pong失败: {}", e.getMessage());
        }
    }

    /**
     * 通知好友上下线状态
     */
    private void notifyFriendsOnlineStatus(Integer userId, boolean online) {
        // 这里简化处理，实际应该查询好友列表并通知
        JsonObject statusMsg = new JsonObject();
        statusMsg.addProperty("type", "status");
        statusMsg.addProperty("userId", userId);
        statusMsg.addProperty("online", online);

        // 广播给所有在线用户（实际应该只广播给好友）
        for (Map.Entry<Integer, WebSocketSession> entry : onlineUsers.entrySet()) {
            if (!entry.getKey().equals(userId)) {
                WebSocketSession s = entry.getValue();
                if (s.isOpen()) {
                    try {
                        s.sendMessage(new TextMessage(gson.toJson(statusMsg)));
                    } catch (IOException e) {
                        log.error("发送状态通知失败: {}", e.getMessage());
                    }
                }
            }
        }
    }

    /**
     * 广播好友列表更新
     */
    private void broadcastFriendListUpdate() {
        JsonObject msg = new JsonObject();
        msg.addProperty("type", "refreshFriends");

        for (WebSocketSession s : onlineUsers.values()) {
            if (s.isOpen()) {
                try {
                    s.sendMessage(new TextMessage(gson.toJson(msg)));
                } catch (IOException e) {
                    log.error("广播好友列表更新失败: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * 检查用户是否在线
     */
    public boolean isUserOnline(Integer userId) {
        WebSocketSession session = onlineUsers.get(userId);
        return session != null && session.isOpen();
    }
}
