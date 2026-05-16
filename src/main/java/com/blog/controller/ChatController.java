package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.User;
import com.blog.service.ChatService;
import com.blog.websocket.ChatWebSocketHandler;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ChatWebSocketHandler webSocketHandler;

    /**
     * 聊天页面（需要登录）
     */
    @GetMapping("/chat")
    public String chatPage(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/blog/login";
        }
        model.addAttribute("chatUser", user);
        return "chat";
    }

    /**
     * 获取好友列表
     */
    @GetMapping("/api/chat/friends")
    @ResponseBody
    public Result<?> getFriends(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        List<Map<String, Object>> friends = chatService.getFriendsList(user.getId().intValue());
        // 更新在线状态
        for (Map<String, Object> friend : friends) {
            Integer friendId = (Integer) friend.get("id");
            friend.put("online", webSocketHandler.isUserOnline(friendId));
        }
        return Result.success(friends);
    }

    /**
     * 获取聊天记录
     */
    @GetMapping("/api/chat/messages/{otherUserId}")
    @ResponseBody
    public Result<?> getMessages(HttpSession session, @PathVariable Integer otherUserId) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        List<Map<String, Object>> messages = chatService.getChatHistory(user.getId().intValue(), otherUserId);
        return Result.success(messages);
    }

    /**
     * 获取会话列表
     */
    @GetMapping("/api/chat/sessions")
    @ResponseBody
    public Result<?> getSessions(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        List<Map<String, Object>> sessions = chatService.getSessionList(user.getId().intValue());
        return Result.success(sessions);
    }

    /**
     * 发送好友申请
     */
    @PostMapping("/api/chat/apply")
    @ResponseBody
    public Result<?> sendFriendApply(HttpSession session,
                                      @RequestParam Integer targetUserId,
                                      @RequestParam(required = false) String applyMsg) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        var apply = chatService.sendFriendApply(user.getId().intValue(), targetUserId, applyMsg);
        if (apply == null) {
            return Result.error("已经是好友或已有待处理申请");
        }
        return Result.success("申请已发送");
    }

    /**
     * 处理好友申请
     */
    @PostMapping("/api/chat/handle-apply")
    @ResponseBody
    public Result<?> handleFriendApply(HttpSession session,
                                        @RequestParam Long applyId,
                                        @RequestParam Integer status) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        boolean success = chatService.handleFriendApply(applyId, status);
        if (!success) {
            return Result.error("处理失败");
        }
        return Result.success("处理成功");
    }

    /**
     * 获取好友申请列表
     */
    @GetMapping("/api/chat/applies")
    @ResponseBody
    public Result<?> getFriendApplies(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        List<Map<String, Object>> applies = chatService.getFriendApplyList(user.getId().intValue());
        return Result.success(applies);
    }

    /**
     * 删除好友
     */
    @PostMapping("/api/chat/delete-friend")
    @ResponseBody
    public Result<?> deleteFriend(HttpSession session, @RequestParam Integer friendUserId) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        chatService.deleteFriend(user.getId().intValue(), friendUserId);
        return Result.success("删除成功");
    }

    /**
     * 标记已读
     */
    @PostMapping("/api/chat/mark-read")
    @ResponseBody
    public Result<?> markAsRead(HttpSession session, @RequestParam Integer otherUserId) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        chatService.markSessionAsRead(user.getId().intValue(), otherUserId);
        return Result.success("已标记已读");
    }

    /**
     * 获取未读消息总数
     */
    @GetMapping("/api/chat/unread-count")
    @ResponseBody
    public Result<?> getUnreadCount(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        int count = chatService.getUnreadCount(user.getId().intValue());
        return Result.success(count);
    }

    /**
     * 根据account_id搜索用户
     */
    @GetMapping("/api/chat/search-user")
    @ResponseBody
    public Result<?> searchUser(HttpSession session, @RequestParam String accountId) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return Result.error("NOT_AUTHENTICATED");
        }
        Map<String, Object> result = chatService.searchUserByAccountId(accountId);
        if (result == null) {
            return Result.error("未找到该用户");
        }
        // 不能添加自己
        if (((Integer) result.get("id")).equals(user.getId().intValue())) {
            return Result.error("不能添加自己为好友");
        }
        return Result.success(result);
    }
}
