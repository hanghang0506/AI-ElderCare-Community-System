package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.MessageDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.MessageMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberMessageServiceTest {

    @Mock
    private MessageMapper messageMapper;

    @Test
    void memberCanMarkOwnedMessageReadIdempotently() {
        MemberMessageService service = new MemberMessageService(messageMapper);
        MessageDTO message = new MessageDTO();
        message.setId(11L);
        when(messageMapper.selectOwnedById(2L, 11L)).thenReturn(message);

        assertTrue(service.markRead(member(2L), 11L));

        verify(messageMapper).markRead(2L, 11L);
    }

    @Test
    void otherUsersMessageIsReportedAsNotFound() {
        MemberMessageService service = new MemberMessageService(messageMapper);
        when(messageMapper.selectOwnedById(2L, 99L)).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> service.detail(member(2L), 99L));

        assertEquals(404, exception.getCode());
        assertEquals("消息不存在", exception.getMessage());
    }

    @Test
    void adminCannotPretendToBeMemberWhenReadingPersonalMailbox() {
        MemberMessageService service = new MemberMessageService(messageMapper);
        User admin = new User();
        admin.setId(1L);
        admin.setRole("ADMIN");

        BizException exception = assertThrows(BizException.class,
                () -> service.unreadCount(admin));

        assertEquals(403, exception.getCode());
    }

    private User member(Long id) {
        User member = new User();
        member.setId(id);
        member.setRole("MEMBER");
        return member;
    }
}
