package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.MessageType;
import com.example.oldcaresys.entity.DTO.MessageDTO;
import com.example.oldcaresys.entity.DTO.UnreadCountDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.MessageMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 会员站内消息查询和已读状态服务。 */
@Service
public class MemberMessageService {

    private final MessageMapper messageMapper;

    public MemberMessageService(MessageMapper messageMapper) {
        this.messageMapper = messageMapper;
    }

    public PageInfo<MessageDTO> list(User current, String type, Integer isRead,
                                     int pageNum, int pageSize) {
        Long userId = requireMember(current);
        validateQuery(type, isRead, pageNum, pageSize);
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(messageMapper.selectByUser(userId, normalize(type), isRead));
    }

    public MessageDTO detail(User current, Long messageId) {
        Long userId = requireMember(current);
        MessageDTO message = messageMapper.selectOwnedById(userId, messageId);
        if (message == null) {
            // 不区分“不存在”和“不属于本人”，避免泄露别人的消息 ID。
            throw new BizException("消息不存在", 404);
        }
        return message;
    }

    @Transactional
    public boolean markRead(User current, Long messageId) {
        Long userId = requireMember(current);
        if (messageMapper.selectOwnedById(userId, messageId) == null) {
            throw new BizException("消息不存在", 404);
        }
        // 已读消息再次调用仍返回成功，适合前端重复点击或网络重试。
        messageMapper.markRead(userId, messageId);
        return true;
    }

    @Transactional
    public int markAllRead(User current) {
        return messageMapper.markAllRead(requireMember(current));
    }

    public UnreadCountDTO unreadCount(User current) {
        return new UnreadCountDTO(messageMapper.countUnread(requireMember(current)));
    }

    private void validateQuery(String type, Integer isRead, int pageNum, int pageSize) {
        if (type != null && !type.isBlank() && !MessageType.isSupported(type.trim().toUpperCase())) {
            throw new BizException("不支持的消息类型", 400);
        }
        if (isRead != null && isRead != 0 && isRead != 1) {
            throw new BizException("isRead只能是0或1", 400);
        }
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BizException("分页参数不合法，pageSize范围为1-100", 400);
        }
    }

    private String normalize(String type) {
        return type == null || type.isBlank() ? null : type.trim().toUpperCase();
    }

    private Long requireMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以访问自己的站内消息", 403);
        }
        return current.getId();
    }
}
