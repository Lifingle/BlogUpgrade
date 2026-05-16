package com.blog.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.entity.*;
import com.blog.mapper.*;
import com.blog.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ChatMessageMapper chatMessageMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final FriendApplyMapper friendApplyMapper;
    private final UserFriendMapper userFriendMapper;
    private final UserMapper userMapper;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public List<Map<String, Object>> getFriendsList(Integer userId) {
        // 查询好友关系
        List<UserFriend> friends = userFriendMapper.selectFriendsByUserId(userId);
        if (friends.isEmpty()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (UserFriend uf : friends) {
            User friend = userMapper.selectById(uf.getFriendUserId());
            if (friend != null) {
                Map<String, Object> friendInfo = new HashMap<>();
                // 转换为int类型，确保前端类型一致
                friendInfo.put("id", friend.getId().intValue());
                // 优先显示好友备注，否则显示用户名
                String displayName = uf.getFriendRemark() != null && !uf.getFriendRemark().isEmpty() 
                    ? uf.getFriendRemark() : friend.getName();
                friendInfo.put("name", displayName);
                friendInfo.put("avatar", friend.getImages() != null ? friend.getImages() : "");
                friendInfo.put("online", false);
                // 不再显示hobby作为签名
                friendInfo.put("signature", "");
                result.add(friendInfo);
            }
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getChatHistory(Integer userId, Integer otherUserId) {
        List<ChatMessage> messages = chatMessageMapper.selectMessagesBetweenUsers(userId, otherUserId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (ChatMessage msg : messages) {
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("id", msg.getMsgId());
            msgMap.put("fromMe", msg.getFromUserId().equals(userId));
            msgMap.put("msgType", msg.getMsgType());
            msgMap.put("text", msg.getMsgContent());
            msgMap.put("time", msg.getCreateTime() != null ? msg.getCreateTime().format(TIME_FORMATTER) : "");
            msgMap.put("status", msg.getMsgStatus());
            result.add(msgMap);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getSessionList(Integer userId) {
        List<ChatSession> sessions = chatSessionMapper.selectSessionsByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (ChatSession session : sessions) {
            User otherUser = userMapper.selectById(session.getOtherUserId());
            if (otherUser != null) {
                Map<String, Object> sessionMap = new HashMap<>();
                sessionMap.put("sessionId", session.getSessionId());
                sessionMap.put("otherUserId", session.getOtherUserId());
                sessionMap.put("otherUserName", otherUser.getName());
                sessionMap.put("otherUserAvatar", otherUser.getImages() != null ? otherUser.getImages() : "");
                sessionMap.put("lastMsgContent", session.getLastMsgContent());
                sessionMap.put("lastMsgTime", session.getLastMsgTime() != null ? session.getLastMsgTime().format(TIME_FORMATTER) : "");
                sessionMap.put("unreadCount", session.getUnreadCount());
                result.add(sessionMap);
            }
        }
        return result;
    }

    @Override
    @Transactional
    public ChatMessage sendMessage(Integer fromUserId, Integer toUserId, Integer msgType, String content) {
        // 获取或创建会话
        ChatSession session = getOrCreateSession(fromUserId, toUserId);

        // 创建消息
        ChatMessage message = new ChatMessage();
        message.setSessionId(session.getSessionId());
        message.setFromUserId(fromUserId);
        message.setToUserId(toUserId);
        message.setMsgType(msgType);
        message.setMsgContent(content);
        message.setMsgStatus(1); // 已发送
        message.setIsDeleted(0);
        message.setCreateTime(LocalDateTime.now()); // 手动设置创建时间
        chatMessageMapper.insert(message);

        // 更新会话的最后消息信息
        String summary = content;
        if (msgType == 2) {
            summary = "[图片]";
        } else if (msgType == 3) {
            summary = "[表情]";
        } else if (msgType == 4) {
            summary = "[语音]";
        }
        chatSessionMapper.updateLastMsg(session.getSessionId(), message.getMsgId(), summary, message.getCreateTime());

        // 增加对方的未读消息数
        ChatSession otherSession = chatSessionMapper.selectSessionBetweenUsers(toUserId, fromUserId);
        if (otherSession != null) {
            chatSessionMapper.incrementUnreadCount(otherSession.getSessionId());
        }

        return message;
    }

    @Override
    @Transactional
    public ChatSession getOrCreateSession(Integer userId, Integer otherUserId) {
        // 查询用户A的会话
        ChatSession session = chatSessionMapper.selectSessionBetweenUsers(userId, otherUserId);
        if (session != null) {
            return session;
        }

        // 创建用户A的会话
        session = new ChatSession();
        session.setUserId(userId);
        session.setOtherUserId(otherUserId);
        session.setUnreadCount(0);
        session.setIsDeleted(0);
        chatSessionMapper.insert(session);

        // 同时创建用户B的会话（如果不存在）
        ChatSession otherSession = chatSessionMapper.selectSessionBetweenUsers(otherUserId, userId);
        if (otherSession == null) {
            otherSession = new ChatSession();
            otherSession.setUserId(otherUserId);
            otherSession.setOtherUserId(userId);
            otherSession.setUnreadCount(0);
            otherSession.setIsDeleted(0);
            chatSessionMapper.insert(otherSession);
        }

        return session;
    }

    @Override
    public void markSessionAsRead(Integer userId, Integer otherUserId) {
        ChatSession session = chatSessionMapper.selectSessionBetweenUsers(userId, otherUserId);
        if (session != null && session.getUnreadCount() > 0) {
            chatSessionMapper.clearUnreadCount(session.getSessionId());
        }
    }

    @Override
    @Transactional
    public FriendApply sendFriendApply(Integer applicantId, Integer targetUserId, String applyMsg) {
        // 检查是否已经是好友
        if (areFriends(applicantId, targetUserId)) {
            return null;
        }

        // 检查是否已有申请
        FriendApply existingApply = friendApplyMapper.selectApplyBetweenUsers(applicantId, targetUserId);
        if (existingApply != null && existingApply.getApplyStatus() == 0) {
            return null; // 已有待处理申请
        }

        FriendApply apply = new FriendApply();
        apply.setApplicantId(applicantId);
        apply.setTargetUserId(targetUserId);
        apply.setApplyMsg(applyMsg);
        apply.setApplyStatus(0);
        apply.setIsDeleted(0);
        friendApplyMapper.insert(apply);
        return apply;
    }

    @Override
    @Transactional
    public boolean handleFriendApply(Long applyId, Integer status) {
        FriendApply apply = friendApplyMapper.selectById(applyId);
        if (apply == null || apply.getApplyStatus() != 0) {
            return false;
        }

        // 更新申请状态
        friendApplyMapper.updateApplyStatus(applyId, status, LocalDateTime.now());

        // 如果同意，建立双向好友关系
        if (status == 1) {
            // 用户A -> 用户B
            UserFriend friend1 = new UserFriend();
            friend1.setUserId(apply.getApplicantId());
            friend1.setFriendUserId(apply.getTargetUserId());
            friend1.setIsBlack(0);
            friend1.setIsDeleted(0);
            userFriendMapper.insert(friend1);

            // 用户B -> 用户A
            UserFriend friend2 = new UserFriend();
            friend2.setUserId(apply.getTargetUserId());
            friend2.setFriendUserId(apply.getApplicantId());
            friend2.setIsBlack(0);
            friend2.setIsDeleted(0);
            userFriendMapper.insert(friend2);
        }
        return true;
    }

    @Override
    public List<Map<String, Object>> getFriendApplyList(Integer userId) {
        List<FriendApply> applies = friendApplyMapper.selectPendingApplies(userId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (FriendApply apply : applies) {
            User applicant = userMapper.selectById(apply.getApplicantId());
            if (applicant != null) {
                Map<String, Object> applyMap = new HashMap<>();
                applyMap.put("applyId", apply.getApplyId());
                applyMap.put("applicantId", apply.getApplicantId());
                applyMap.put("applicantAccountId", applicant.getAccountId());
                applyMap.put("applicantName", applicant.getName());
                applyMap.put("applicantAvatar", applicant.getImages() != null ? applicant.getImages() : "");
                applyMap.put("applyMsg", apply.getApplyMsg());
                applyMap.put("createTime", apply.getCreateTime() != null ? apply.getCreateTime().format(TIME_FORMATTER) : "");
                result.add(applyMap);
            }
        }
        return result;
    }

    @Override
    public boolean areFriends(Integer userId, Integer otherUserId) {
        UserFriend relation = userFriendMapper.selectFriendRelation(userId, otherUserId);
        return relation != null && relation.getIsDeleted() == 0;
    }

    @Override
    @Transactional
    public boolean deleteFriend(Integer userId, Integer friendUserId) {
        UserFriend relation1 = userFriendMapper.selectFriendRelation(userId, friendUserId);
        UserFriend relation2 = userFriendMapper.selectFriendRelation(friendUserId, userId);

        if (relation1 != null) {
            relation1.setIsDeleted(1);
            userFriendMapper.updateById(relation1);
        }
        if (relation2 != null) {
            relation2.setIsDeleted(1);
            userFriendMapper.updateById(relation2);
        }
        return true;
    }

    @Override
    public int getUnreadCount(Integer userId) {
        List<ChatSession> sessions = chatSessionMapper.selectSessionsByUserId(userId);
        int totalUnread = 0;
        for (ChatSession session : sessions) {
            totalUnread += session.getUnreadCount();
        }
        return totalUnread;
    }

    @Override
    public Map<String, Object> searchUserByAccountId(String accountId) {
        User user = userMapper.selectByAccountId(accountId);
        if (user == null) {
            return null;
        }
        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId().intValue());
        result.put("accountId", user.getAccountId());
        result.put("name", user.getName());
        result.put("avatar", user.getImages() != null ? user.getImages() : "");
        return result;
    }
}
