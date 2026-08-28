package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.DTO.MessageDTO;
import com.example.oldcaresys.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 会员站内消息数据访问。 */
@Mapper
public interface MessageMapper {

    List<MessageDTO> selectByUser(@Param("userId") Long userId,
                                  @Param("type") String type,
                                  @Param("isRead") Integer isRead);

    MessageDTO selectOwnedById(@Param("userId") Long userId,
                               @Param("messageId") Long messageId);

    int markRead(@Param("userId") Long userId, @Param("messageId") Long messageId);

    int markAllRead(@Param("userId") Long userId);

    long countUnread(@Param("userId") Long userId);

    int insert(Message message);
}
