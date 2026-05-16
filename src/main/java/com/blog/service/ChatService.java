package com.blog.service;

import com.blog.entity.*;

import java.util.List;
import java.util.Map;

public interface ChatService {

    /**
     * 获取用户的好友列表（包含用户信息）
     */
    List<Map<String, Object>> getFriendsList(Integer userId);

    /**
     * 获取两个用户之间的聊天记录
     */
    List<Map<String, Object>> getChatHistory(Integer userId, Integer otherUserId);

    /**
     * 获取用户的会话列表
     */
    List<Map<String, Object>> getSessionList(Integer userId);

    /**
     * 发送消息（保存到数据库）
     */
    ChatMessage sendMessage(Integer fromUserId, Integer toUserId, Integer msgType, String content);

    /**
     * 创建或获取两个用户之间的会话
     */
    ChatSession getOrCreateSession(Integer userId, Integer otherUserId);

    /**
     * 标记会话消息为已读
     */
    void markSessionAsRead(Integer userId, Integer otherUserId);

    /**
     * 发送好友申请
     */
    FriendApply sendFriendApply(Integer applicantId, Integer targetUserId, String applyMsg);

    /**
     * 处理好友申请
     */
    boolean handleFriendApply(Long applyId, Integer status);

    /**
     * 获取用户收到的好友申请列表
     */
    List<Map<String, Object>> getFriendApplyList(Integer userId);

    /**
     * 检查两个用户是否是好友
     */
    boolean areFriends(Integer userId, Integer otherUserId);

    /**
     * 删除好友
     */
    boolean deleteFriend(Integer userId, Integer friendUserId);

    /**
     * 获取未读消息总数
     */
    int getUnreadCount(Integer userId);

    /**
     * 根据account_id搜索用户
     */
    Map<String, Object> searchUserByAccountId(String accountId);
}
